/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.galacticraft.mod.disaster;

import com.mojang.authlib.GameProfile;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.disaster.DisasterBlockDamageMode;
import dev.galacticraft.api.disaster.DisasterEvents;
import dev.galacticraft.api.wear.WearableBlock;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.environment.FallenMeteorBlock;
import dev.galacticraft.mod.content.entity.FallingMeteorEntity;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.network.s2c.DisasterEventVfxPayload;
import dev.galacticraft.mod.tag.GCBlockTags;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import eu.pb4.common.protection.api.CommonProtection;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Unified, multiplayer-safe block damage pipeline shared by all planetary disasters and
 * {@link FallingMeteorEntity}. Enforces ADR-005 ordering with blast-resistance physics:
 * <ol>
 *   <li>{@code gcDisasterBlockDamage} enum gamerule ({@code OFF | GLASS_ONLY | TERRAIN_AND_GLASS | FULL}),
 *       resistant block tags, and optional kinetic blast-resistance threshold.</li>
 *   <li>Patbox {@link CommonProtection} API with deterministic non-null {@link #DISASTER_PROFILE}.</li>
 *   <li>Phased Fabric event {@link DisasterEvents#BLOCK_IMPACT} ({@code defense -> default -> post}).</li>
 *   <li>Absolute protection of all {@link BlockEntity} blocks (machines converted to {@link WearableBlock} wear).</li>
 *   <li>Block removal automatically notifying {@code RoomRegistry} via {@code LevelChunk#setBlockState}.</li>
 * </ol>
 */
public final class DisasterDamagePipeline {
    public static final ResourceLocation NATURAL_METEOR_ID = Constant.id("natural_meteor");
    public static final GameProfile DISASTER_PROFILE = new GameProfile(
            UUID.nameUUIDFromBytes("galacticraft:planetary_disaster".getBytes(StandardCharsets.UTF_8)),
            "[GalacticraftDisaster]"
    );

    public enum ImpactOutcome {
        BLOCKED_BY_GAMERULE,
        BLOCKED_BY_RESISTANCE,
        BLOCKED_BY_PROTECTION,
        INTERCEPTED_BY_DEFENSE,
        CONVERTED_TO_WEAR,
        PROTECTED_BLOCK_ENTITY,
        DESTROYED,
        NO_OP
    }

    private DisasterDamagePipeline() {
    }

    /**
     * Evaluates and applies a single block impact through the complete ADR-005 safety pipeline
     * with unlimited kinetic pressure and standard break event emission.
     */
    public static @NotNull ImpactOutcome evaluateBlockImpact(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull ResourceLocation disasterId,
            @NotNull String impactKind,
            float severityScale,
            @Nullable Explosion explosion
    ) {
        return evaluateBlockImpact(level, pos, disasterId, impactKind, severityScale, explosion, Float.POSITIVE_INFINITY, true, true);
    }

    /**
     * Evaluates and applies a single block impact with explicit blast-resistance penetration pressure,
     * optional silent block removal (preventing 350x break-sound packet storms inside craters), and
     * optional point-defense check (already performed once at the projectile level for meteors).
     */
    public static @NotNull ImpactOutcome evaluateBlockImpact(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull ResourceLocation disasterId,
            @NotNull String impactKind,
            float severityScale,
            @Nullable Explosion explosion,
            float maxPenetrationPressure,
            boolean emitBreakEvent,
            boolean runDefenseEvent
    ) {
        if (!level.isLoaded(pos) || pos.getY() <= level.getMinBuildHeight()) {
            return ImpactOutcome.NO_OP;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F || !state.getFluidState().isEmpty()) {
            return ImpactOutcome.NO_OP;
        }

        // 1. Gamerule, resistant material tags, and real block blast resistance
        DisasterBlockDamageMode mode = DisasterGameRules.getBlockDamageMode(level);
        if (mode == DisasterBlockDamageMode.OFF) {
            return ImpactOutcome.BLOCKED_BY_GAMERULE;
        }
        if ("corrosion".equals(impactKind)) {
            if (state.is(GCBlockTags.CORROSION_RESISTANT)) {
                return ImpactOutcome.BLOCKED_BY_RESISTANCE;
            }
        } else if (state.is(GCBlockTags.METEOR_RESISTANT)) {
            return ImpactOutcome.BLOCKED_BY_RESISTANCE;
        }
        if (mode == DisasterBlockDamageMode.GLASS_ONLY && !isFragileGlass(level, pos, state)) {
            return ImpactOutcome.BLOCKED_BY_GAMERULE;
        }
        if (mode == DisasterBlockDamageMode.TERRAIN_AND_GLASS
                && !isCarvableNaturalTerrain(state)
                && !isFragileGlass(level, pos, state)) {
            return ImpactOutcome.BLOCKED_BY_GAMERULE;
        }

        if (Float.isFinite(maxPenetrationPressure)) {
            float effectiveResistance = getEffectiveBlastResistance(level, pos, state);
            if (effectiveResistance > maxPenetrationPressure) {
                return ImpactOutcome.BLOCKED_BY_RESISTANCE;
            }
        }

        // 2. Common Protection API (Flan / FTB Chunks / Land claims)
        if (!CommonProtection.canBreakBlock(level, pos, DISASTER_PROFILE, null)) {
            return ImpactOutcome.BLOCKED_BY_PROTECTION;
        }
        if (explosion != null && !CommonProtection.canExplodeBlock(level, pos, explosion, DISASTER_PROFILE, null)) {
            return ImpactOutcome.BLOCKED_BY_PROTECTION;
        }

        // 3. Phased Fabric defense event (Meteor Deflector, shields, addon defenses)
        if (runDefenseEvent) {
            InteractionResult eventResult = DisasterEvents.BLOCK_IMPACT.invoker().onBlockImpact(
                    level, pos, disasterId, impactKind, severityScale
            );
            if (eventResult == InteractionResult.FAIL) {
                return ImpactOutcome.INTERCEPTED_BY_DEFENSE;
            }
        }

        // 4. Absolute BlockEntity protection: never delete any BE (machines convert to wear)
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
            WearableBlock wearable = WearableBlock.LOOKUP.find(level, pos, state, be, null);
            if (wearable != null) {
                wearable.applyWear(Math.max(1.5F, 6.0F * severityScale), difficulty);
                return ImpactOutcome.CONVERTED_TO_WEAR;
            }
            return ImpactOutcome.PROTECTED_BLOCK_ENTITY;
        }

        // 5. Remove block (LevelChunkMixin#setBlockState automatically registers breaches in RoomRegistry)
        if (emitBreakEvent) {
            level.destroyBlock(pos, false);
        } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return ImpactOutcome.DESTROYED;
    }

    /**
     * Effective structural resistance combining Minecraft explosion resistance and hardness floor.
     */
    public static float getEffectiveBlastResistance(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state) {
        float blastRes = Math.max(0.0F, state.getBlock().getExplosionResistance());
        float destroySpeed = state.getDestroySpeed(level, pos);
        if (destroySpeed < 0.0F) {
            return Float.POSITIVE_INFINITY;
        }
        return Math.max(blastRes, destroySpeed * 1.5F);
    }

    public static boolean isCarvableNaturalTerrain(@NotNull BlockState state) {
        return state.is(GCBlockTags.DISASTER_CARVABLE_TERRAIN);
    }

    /**
     * Unified safe impact handler for {@link FallingMeteorEntity#fallTo(Position)} with size-scaled
     * parabolic terraced craters, blast-resistance attenuation, raised ejecta rim, and single-shot
     * Meteor Deflector interception.
     */
    public static void handleMeteorImpact(
            @NotNull ServerLevel level,
            @NotNull FallingMeteorEntity meteor,
            @NotNull Position position,
            int size,
            @NotNull ResourceLocation sourceDisasterId
    ) {
        int clampedSize = Mth.clamp(size, 1, 7);
        BlockPos rawImpact = BlockPos.containing(position);
        // ProjectileUtil hits the top face of ground blocks at y = groundY + 1.0 (air block above ground);
        // anchor crater center onto the actual struck surface block so dy=0 receives full P0 shockwave pressure.
        BlockPos impactCenter = (level.isLoaded(rawImpact)
                && level.getBlockState(rawImpact).isAir()
                && rawImpact.getY() > level.getMinBuildHeight() + 1
                && !level.getBlockState(rawImpact.below()).isAir())
                ? rawImpact.below()
                : rawImpact;
        float severityScale = DifficultyProfileSavedData.get(level).getDifficulty().disasterSeverityScale();
        int craterRadius = DisasterWaveMath.computeMeteorCraterRadius(clampedSize);

        // 1. Single-shot point-defense interception covering the entire crater footprint
        if (MeteorDeflectorRegistry.tryInterceptWithin(level, impactCenter, "meteor", craterRadius)
                || PlatformDefenseRegistry.tryInterceptWithin(level, impactCenter, "meteor", craterRadius)) {
            meteor.discard();
            return;
        }
        InteractionResult defenseResult = DisasterEvents.BLOCK_IMPACT.invoker().onBlockImpact(
                level, impactCenter, sourceDisasterId, "meteor", severityScale
        );
        if (defenseResult == InteractionResult.FAIL) {
            meteor.discard();
            return;
        }

        // 2. Sample original surface block BEFORE carving for accurate client ejecta BlockParticleOption & rim material
        BlockState sampledSurface = sampleLocalSurfaceState(level, impactCenter);
        int surfaceBlockId = sampledSurface != null ? Block.getId(sampledSurface) : 0;

        float explosionRadius = Mth.clamp(1.8F + clampedSize * 0.85F, 2.2F, 8.0F);
        // Entity knockback/damage without bypassing block protection
        Explosion explosion = level.explode(
                meteor,
                position.x(), position.y(), position.z(),
                explosionRadius,
                false,
                Level.ExplosionInteraction.NONE
        );

        level.playSound(
                null,
                position.x(), position.y(), position.z(),
                SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.WEATHER,
                Mth.clamp(3.2F + clampedSize * 0.65F, 3.2F, 7.5F),
                Mth.clamp(0.75F - clampedSize * 0.06F + level.random.nextFloat() * 0.14F, 0.35F, 0.90F)
        );

        DisasterEventVfxPayload shockwave = new DisasterEventVfxPayload(
                DisasterEventVfxPayload.KIND_METEOR_SHOCKWAVE,
                position.x(), position.y() + 0.35D, position.z(),
                position.x(), position.y() + 0.35D, position.z(),
                (float) clampedSize,
                surfaceBlockId
        );
        double viewBlocks = level.getServer().getPlayerList().getViewDistance() * 16.0D;
        double vfxRange = Math.max(192.0D + clampedSize * 16.0D, viewBlocks * 1.25D);
        for (ServerPlayer player : PlayerLookup.around(level, impactCenter, vfxRange)) {
            ServerPlayNetworking.send(player, shockwave);
        }

        DisasterBlockDamageMode mode = DisasterGameRules.getBlockDamageMode(level);
        BlockState rimMaterial = pickEjectaRimMaterial(sampledSurface);
        int carvedCount = 0;

        if (mode != DisasterBlockDamageMode.OFF && impactCenter.getY() > level.getMinBuildHeight() + 2) {
            carvedCount = carveParabolicCrater(
                    level,
                    impactCenter,
                    clampedSize,
                    craterRadius,
                    sourceDisasterId,
                    severityScale,
                    explosion
            );

            if ((mode == DisasterBlockDamageMode.TERRAIN_AND_GLASS || mode == DisasterBlockDamageMode.FULL) && carvedCount > 0) {
                if (rimMaterial != null && clampedSize >= 2) {
                    placeSafeEjectaRim(level, impactCenter, craterRadius, rimMaterial, level.random);
                }
                decorateImpactCraterSafely(level, impactCenter, clampedSize, craterRadius, mode, level.random);
            }
        }

        // 3. Embed glowing FallenMeteorBlock reward at the local crater floor (bounded vertical scan, safe over void)
        BlockPos meteorFloor = findLocalCraterFloor(level, impactCenter, craterRadius + 3);
        if (meteorFloor != null
                && meteorFloor.getY() > level.getMinBuildHeight() + 1
                && CommonProtection.canPlaceBlock(level, meteorFloor, DISASTER_PROFILE, null)
                && level.isEmptyBlock(meteorFloor)
                && level.getBlockEntity(meteorFloor) == null) {
            level.setBlock(
                    meteorFloor,
                    GCBlocks.FALLEN_METEOR.defaultBlockState().setValue(FallenMeteorBlock.HEAT, 5),
                    Block.UPDATE_ALL
            );
        }

        meteor.discard();
    }

    /**
     * Carves an authentic Melosh parabolic terraced impact bowl where each block's blast resistance
     * is evaluated against radially decaying shockwave pressure. Soft regolith excavates wider than
     * underlying dense bedrock, creating realistic stepped lunar/Martian craters.
     */
    private static int carveParabolicCrater(
            @NotNull ServerLevel level,
            @NotNull BlockPos center,
            int size,
            int radius,
            @NotNull ResourceLocation sourceDisasterId,
            float severityScale,
            @NotNull Explosion explosion
    ) {
        int maxDepth = DisasterWaveMath.computeMeteorCraterDepth(size);
        int maxUp = Math.min(3, 1 + size / 3);
        int carved = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double horizDistSq = dx * dx + dz * dz;
                double maxRSq = (double) radius * (double) radius + 0.35D;
                if (horizDistSq > maxRSq) {
                    continue;
                }
                float horizDist = (float) Math.sqrt(horizDistSq);
                float uHoriz = horizDist / Math.max(1.0F, (float) radius);

                // Deterministic micro-roughness so craters feel geological rather than mathematically sterile
                float jitter = hashJitter01(center.getX() + dx, center.getZ() + dz, size);
                int colDepth = Math.max(1, Math.round(maxDepth * (1.0F - uHoriz * uHoriz) + (jitter - 0.5F) * 0.85F));

                for (int dy = maxUp; dy >= -colDepth; dy--) {
                    int y = center.getY() + dy;
                    if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight()) {
                        continue;
                    }
                    cursor.set(center.getX() + dx, y, center.getZ() + dz);
                    // Combined 3D normalized distance weakens penetration deeper into bedrock
                    float depthFrac = dy < 0 ? (-dy / Math.max(1.0F, (float) (maxDepth + 1))) : 0.0F;
                    float u3d = Mth.clamp((float) Math.sqrt(uHoriz * uHoriz * 0.85F + depthFrac * depthFrac * 0.45F), 0.0F, 1.0F);
                    float localPressure = DisasterWaveMath.computeMeteorLocalPressure(size, u3d, jitter);

                    ImpactOutcome out = evaluateBlockImpact(
                            level,
                            cursor,
                            sourceDisasterId,
                            "meteor",
                            severityScale,
                            explosion,
                            localPressure,
                            false,
                            false
                    );
                    if (out == ImpactOutcome.DESTROYED) {
                        carved++;
                    }
                }
            }
        }
        return carved;
    }

    /**
     * Raises a natural ejecta rim ring around the crater edge using the excavated natural regolith/rock,
     * never burying entities, block entities, sealed rooms, or non-air utility blocks.
     */
    private static void placeSafeEjectaRim(
            @NotNull ServerLevel level,
            @NotNull BlockPos center,
            int radius,
            @NotNull BlockState rimMaterial,
            @NotNull RandomSource random
    ) {
        RoomRegistry roomRegistry = level.galacticraft$getSealerManager().getRoomRegistry();
        int outerR = radius + 1;
        double minDistSq = Math.max(1.0D, (radius - 0.35D) * (radius - 0.35D));
        double maxDistSq = (radius + 1.35D) * (radius + 1.35D);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -outerR; dx <= outerR; dx++) {
            for (int dz = -outerR; dz <= outerR; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq < minDistSq || distSq > maxDistSq) {
                    continue;
                }
                if (random.nextFloat() > 0.52F) {
                    continue;
                }
                int bx = center.getX() + dx;
                int bz = center.getZ() + dz;
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }

                // Local vertical scan around impact Y (never jumps to a roof 20 blocks above!)
                BlockPos rimPos = findLocalOpenSurface(level, bx, center.getY(), bz, 2, 4);
                if (rimPos == null || rimPos.getY() <= level.getMinBuildHeight() + 1) {
                    continue;
                }
                BlockPos belowPos = rimPos.below();
                BlockState belowState = level.getBlockState(belowPos);
                if (!belowState.isFaceSturdy(level, belowPos, Direction.UP)
                        || level.getBlockEntity(belowPos) != null
                        || !isCarvableNaturalTerrain(belowState)) {
                    continue;
                }
                if (roomRegistry != null && (roomRegistry.getRoomAt(rimPos) != null || isPartOfAnyRoomShell(roomRegistry, belowPos))) {
                    continue;
                }
                if (!CommonProtection.canPlaceBlock(level, rimPos, DISASTER_PROFILE, null)) {
                    continue;
                }
                // Never bury players, mobs, vehicles, or dropped items
                if (!level.getEntities((Entity) null, new AABB(rimPos), e -> !e.isSpectator()).isEmpty()) {
                    continue;
                }
                cursor.set(rimPos);
                level.setBlock(cursor, rimMaterial, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void decorateImpactCraterSafely(
            @NotNull ServerLevel level,
            @NotNull BlockPos center,
            int size,
            int radius,
            @NotNull DisasterBlockDamageMode mode,
            @NotNull RandomSource random
    ) {
        boolean isVenus = level.dimension().equals(GCDimensions.VENUS);
        int scorchRadius = Math.max(1, radius - 1);
        int scanRange = DisasterWaveMath.computeMeteorCraterDepth(size) + 3;

        for (int dx = -scorchRadius; dx <= scorchRadius; dx++) {
            for (int dz = -scorchRadius; dz <= scorchRadius; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > (double) (scorchRadius * scorchRadius) + 0.25D) {
                    continue;
                }
                int bx = center.getX() + dx;
                int bz = center.getZ() + dz;
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                BlockPos floorAir = findLocalOpenSurface(level, bx, center.getY(), bz, 2, scanRange);
                if (floorAir == null) {
                    continue;
                }
                BlockPos topPos = floorAir.below();
                BlockState existing = level.getBlockState(topPos);
                if (existing.isAir()
                        || existing.getDestroySpeed(level, topPos) < 0.0F
                        || existing.is(GCBlocks.FALLEN_METEOR)
                        || existing.is(GCBlockTags.METEOR_RESISTANT)
                        || level.getBlockEntity(topPos) != null
                        || !CommonProtection.canBreakBlock(level, topPos, DISASTER_PROFILE, null)) {
                    continue;
                }
                if (mode == DisasterBlockDamageMode.TERRAIN_AND_GLASS && !isCarvableNaturalTerrain(existing)) {
                    continue;
                }

                float roll = random.nextFloat();
                double coreRadiusSq = size >= 6 ? 5.5D : (size >= 4 ? 3.5D : 2.2D);
                if (distSq <= coreRadiusSq && size >= 3 && roll < (size >= 5 ? 0.42F : 0.30F)) {
                    level.setBlock(topPos, pickMeteorImpactOre(random), Block.UPDATE_CLIENTS);
                } else if (roll < 0.48F) {
                    BlockState scorched = roll < 0.16F
                            ? Blocks.MAGMA_BLOCK.defaultBlockState()
                            : (roll < 0.28F
                                    ? Blocks.OBSIDIAN.defaultBlockState()
                                    : (isVenus ? GCBlocks.SCORCHED_VENUS_ROCK.defaultBlockState() : Blocks.BASALT.defaultBlockState()));
                    level.setBlock(topPos, scorched, Block.UPDATE_CLIENTS);
                }
            }
        }

        if (size >= 3) {
            BlockPos centerAir = findLocalCraterFloor(level, center, scanRange);
            if (centerAir != null) {
                BlockPos corePos = centerAir.below();
                BlockState coreState = level.getBlockState(corePos);
                if (!coreState.isAir()
                        && coreState.getDestroySpeed(level, corePos) >= 0.0F
                        && !coreState.is(GCBlockTags.METEOR_RESISTANT)
                        && level.getBlockEntity(corePos) == null
                        && (mode == DisasterBlockDamageMode.FULL || isCarvableNaturalTerrain(coreState))
                        && CommonProtection.canBreakBlock(level, corePos, DISASTER_PROFILE, null)) {
                    level.setBlock(corePos, pickMeteorImpactOre(random), Block.UPDATE_ALL);
                }
            }
        }
    }

    private static @Nullable BlockState sampleLocalSurfaceState(@NotNull ServerLevel level, @NotNull BlockPos center) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = 1; dy >= -3; dy--) {
            int y = center.getY() + dy;
            if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
                continue;
            }
            cursor.set(center.getX(), y, center.getZ());
            if (!level.isLoaded(cursor)) {
                continue;
            }
            BlockState st = level.getBlockState(cursor);
            if (!st.isAir() && st.getFluidState().isEmpty()) {
                return st;
            }
        }
        return null;
    }

    private static @Nullable BlockState pickEjectaRimMaterial(@Nullable BlockState sampled) {
        if (sampled == null || !isCarvableNaturalTerrain(sampled)) {
            return null;
        }
        if (sampled.getBlock() instanceof FallingBlock || !sampled.canOcclude()) {
            return null;
        }
        return sampled;
    }

    /**
     * Finds an open air position directly above a solid block by scanning downward from
     * {@code refY + maxUp} to {@code refY - maxDown}. Never jumps up onto overhangs, bridges,
     * or high ceilings above the impact plane.
     */
    private static @Nullable BlockPos findLocalOpenSurface(
            @NotNull ServerLevel level,
            int x,
            int refY,
            int z,
            int maxUp,
            int maxDown
    ) {
        int minY = Math.max(level.getMinBuildHeight() + 1, refY - maxDown);
        int maxY = Math.min(level.getMaxBuildHeight() - 2, refY + maxUp);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        // Start from the highest air cell at or below maxY so we never snap onto the top of an overhang
        int startY = maxY;
        while (startY >= minY && !level.getBlockState(cursor.set(x, startY, z)).isAir()) {
            startY--;
        }
        for (int y = startY; y >= minY; y--) {
            cursor.set(x, y, z);
            if (!level.getBlockState(cursor).isAir()) {
                BlockPos above = cursor.above();
                if (level.getBlockState(above).isAir()) {
                    return above.immutable();
                }
                return null;
            }
        }
        return null;
    }

    private static @Nullable BlockPos findLocalCraterFloor(@NotNull ServerLevel level, @NotNull BlockPos center, int maxScan) {
        return findLocalOpenSurface(level, center.getX(), center.getY(), center.getZ(), 1, maxScan);
    }

    private static boolean isPartOfAnyRoomShell(@NotNull RoomRegistry registry, @NotNull BlockPos pos) {
        long packed = pos.asLong();
        for (RoomRecord room : registry.getAllRooms()) {
            if (room.shell.contains(packed)) {
                return true;
            }
        }
        return false;
    }

    private static float hashJitter01(int x, int z, int seed) {
        long h = x * 341873128712L + z * 132897987541L + seed * 42317861L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 27);
        return ((h >>> 40) & 0xFFFFFFL) / (float) 0x1000000L;
    }

    private static @NotNull BlockState pickMeteorImpactOre(@NotNull RandomSource random) {
        float roll = random.nextFloat();
        if (roll < 0.25F) return GCBlocks.RAW_METEORIC_IRON_BLOCK.defaultBlockState();
        if (roll < 0.45F) return GCBlocks.GALENA_ORE.defaultBlockState();
        if (roll < 0.62F) return GCBlocks.ILMENITE_ORE.defaultBlockState();
        if (roll < 0.78F) return GCBlocks.SOLAR_ORE.defaultBlockState();
        if (roll < 0.90F) return Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState();
        return Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState();
    }

    public static boolean isFragileGlass(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state) {
        if (state.is(GCBlockTags.METEOR_RESISTANT)) {
            return false;
        }
        // Vacuum Glass (2.5F) and Strong Vacuum Glass are engineered pressure glazing; only weak regular glass fractures
        if (state.getDestroySpeed(level, pos) > 1.2F) {
            return false;
        }
        return state.is(ConventionalBlockTags.GLASS_BLOCKS)
                || state.is(ConventionalBlockTags.GLASS_PANES)
                || state.getBlock() instanceof TransparentBlock;
    }
}
