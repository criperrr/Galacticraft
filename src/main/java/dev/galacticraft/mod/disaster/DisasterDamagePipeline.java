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
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Unified, multiplayer-safe block damage pipeline shared by all 14 planetary disasters and
 * {@link FallingMeteorEntity}. Enforces ADR-005 ordering:
 * <ol>
 *   <li>{@code gcDisasterBlockDamage} enum gamerule ({@code OFF | GLASS_ONLY | FULL}) and resistant block tags.</li>
 *   <li>Patbox {@link CommonProtection} API with deterministic non-null {@link #DISASTER_PROFILE}.</li>
 *   <li>Phased Fabric event {@link DisasterEvents#BLOCK_IMPACT} ({@code defense -> default -> post}).</li>
 *   <li>Absolute protection of {@link BlockEntity} containers/machines (converted to {@link WearableBlock} wear).</li>
 *   <li>Block destruction automatically notifying {@code RoomRegistry} via {@code LevelChunk#setBlockState}.</li>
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
     * Evaluates and applies a single block impact through the complete ADR-005 safety pipeline.
     */
    public static @NotNull ImpactOutcome evaluateBlockImpact(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull ResourceLocation disasterId,
            @NotNull String impactKind,
            float severityScale,
            @Nullable Explosion explosion
    ) {
        if (!level.isLoaded(pos)) {
            return ImpactOutcome.NO_OP;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
            return ImpactOutcome.NO_OP;
        }

        // 1. Gamerule & resistant material tags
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

        // 2. Common Protection API (Flan / FTB Chunks / Land claims)
        if (!CommonProtection.canBreakBlock(level, pos, DISASTER_PROFILE, null)) {
            return ImpactOutcome.BLOCKED_BY_PROTECTION;
        }
        if (explosion != null && !CommonProtection.canExplodeBlock(level, pos, explosion, DISASTER_PROFILE, null)) {
            return ImpactOutcome.BLOCKED_BY_PROTECTION;
        }

        // 3. Phased Fabric defense event (Meteor Deflector, shields, addon defenses)
        InteractionResult eventResult = DisasterEvents.BLOCK_IMPACT.invoker().onBlockImpact(
                level, pos, disasterId, impactKind, severityScale
        );
        if (eventResult == InteractionResult.FAIL) {
            return ImpactOutcome.INTERCEPTED_BY_DEFENSE;
        }

        // 4. Absolute BlockEntity protection: never delete containers/machines; convert to WearableBlock wear
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
            WearableBlock wearable = WearableBlock.LOOKUP.find(level, pos, state, be, null);
            if (wearable != null) {
                wearable.applyWear(Math.max(1.5F, 6.0F * severityScale), difficulty);
                return ImpactOutcome.CONVERTED_TO_WEAR;
            }
            if (isProtectedBlockEntity(level, pos, state, be)) {
                return ImpactOutcome.PROTECTED_BLOCK_ENTITY;
            }
        }

        // 5. Destroy block (LevelChunkMixin automatically registers breaches in RoomRegistry)
        level.destroyBlock(pos, false);
        return ImpactOutcome.DESTROYED;
    }

    /**
     * Unified safe impact handler for {@link FallingMeteorEntity#fallTo(Position)}.
     */
    public static void handleMeteorImpact(
            @NotNull ServerLevel level,
            @NotNull FallingMeteorEntity meteor,
            @NotNull Position position,
            int size,
            @NotNull ResourceLocation sourceDisasterId
    ) {
        BlockPos impactCenter = BlockPos.containing(position);
        float severityScale = DifficultyProfileSavedData.get(level).getDifficulty().disasterSeverityScale();

        // Check point-defense interception for the entire incoming projectile first
        InteractionResult defenseResult = DisasterEvents.BLOCK_IMPACT.invoker().onBlockImpact(
                level, impactCenter, sourceDisasterId, "meteor", severityScale
        );
        if (defenseResult == InteractionResult.FAIL) {
            meteor.discard();
            return;
        }

        float explosionRadius = Mth.clamp(1.6F + size * 0.65F, 2.0F, 6.0F);
        // Entity knockback/damage & explosion sound without bypassing block protection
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
                4.0F,
                0.55F + level.random.nextFloat() * 0.2F
        );

        DisasterEventVfxPayload shockwave = new DisasterEventVfxPayload(
                DisasterEventVfxPayload.KIND_METEOR_SHOCKWAVE,
                position.x(), position.y() + 0.3D, position.z(),
                position.x(), position.y() + 0.3D, position.z(),
                Math.max(1.0F, size)
        );
        for (ServerPlayer player : PlayerLookup.around(level, impactCenter, 192.0D)) {
            ServerPlayNetworking.send(player, shockwave);
        }

        DisasterBlockDamageMode mode = DisasterGameRules.getBlockDamageMode(level);
        int blockRadius = Mth.clamp(1 + size / 2, 1, 3);
        if (mode != DisasterBlockDamageMode.OFF) {
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int dx = -blockRadius; dx <= blockRadius; dx++) {
                for (int dy = -blockRadius; dy <= blockRadius; dy++) {
                    for (int dz = -blockRadius; dz <= blockRadius; dz++) {
                        double distSq = dx * dx + dy * dy + dz * dz;
                        if (distSq > (double) (blockRadius * blockRadius) + 0.5D) {
                            continue;
                        }
                        cursor.set(impactCenter.getX() + dx, impactCenter.getY() + dy, impactCenter.getZ() + dz);
                        evaluateBlockImpact(level, cursor, sourceDisasterId, "meteor", severityScale, explosion);
                    }
                }
            }
        }

        BlockPos surfaceCenter = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, impactCenter);
        if (mode == DisasterBlockDamageMode.FULL) {
            decorateImpactCraterSafely(level, surfaceCenter, size, level.random);
        }

        // Place FallenMeteorBlock reward safely if permitted by claim protection and space is clear
        BlockPos meteorPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, surfaceCenter);
        if (CommonProtection.canPlaceBlock(level, meteorPos, DISASTER_PROFILE, null)
                && (level.isEmptyBlock(meteorPos) || level.getBlockState(meteorPos).canBeReplaced())
                && level.getBlockEntity(meteorPos) == null) {
            BlockPos belowPos = meteorPos.below();
            if (mode == DisasterBlockDamageMode.FULL
                    && level.getBlockState(belowPos).isAir()
                    && CommonProtection.canPlaceBlock(level, belowPos, DISASTER_PROFILE, null)) {
                level.setBlock(belowPos, Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
            }
            level.setBlock(
                    meteorPos,
                    GCBlocks.FALLEN_METEOR.defaultBlockState().setValue(FallenMeteorBlock.HEAT, 5),
                    Block.UPDATE_ALL
            );
        }

        meteor.discard();
    }

    private static void decorateImpactCraterSafely(
            @NotNull ServerLevel level,
            @NotNull BlockPos center,
            int size,
            @NotNull RandomSource random
    ) {
        boolean isVenus = level.dimension().equals(GCDimensions.VENUS);
        int scorchRadius = Mth.clamp(1 + size / 2, 2, 4);

        for (int dx = -scorchRadius; dx <= scorchRadius; dx++) {
            for (int dz = -scorchRadius; dz <= scorchRadius; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > (double) (scorchRadius * scorchRadius)) {
                    continue;
                }
                BlockPos topPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.offset(dx, 0, dz)).below();
                BlockState existing = level.getBlockState(topPos);
                if (existing.isAir()
                        || existing.getDestroySpeed(level, topPos) < 0.0F
                        || existing.is(GCBlocks.FALLEN_METEOR)
                        || existing.is(GCBlockTags.METEOR_RESISTANT)
                        || level.getBlockEntity(topPos) != null
                        || !CommonProtection.canBreakBlock(level, topPos, DISASTER_PROFILE, null)) {
                    continue;
                }

                float roll = random.nextFloat();
                if (distSq <= 2.2D && size >= 3 && roll < 0.35F) {
                    level.setBlock(topPos, pickMeteorImpactOre(random), Block.UPDATE_CLIENTS);
                } else if (roll < 0.45F) {
                    BlockState scorched = roll < 0.14F
                            ? Blocks.MAGMA_BLOCK.defaultBlockState()
                            : (roll < 0.26F
                                    ? Blocks.OBSIDIAN.defaultBlockState()
                                    : (isVenus ? GCBlocks.SCORCHED_VENUS_ROCK.defaultBlockState() : Blocks.BASALT.defaultBlockState()));
                    level.setBlock(topPos, scorched, Block.UPDATE_CLIENTS);
                }
            }
        }

        if (size >= 3) {
            BlockPos corePos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center).below();
            BlockState coreState = level.getBlockState(corePos);
            if (!coreState.isAir()
                    && coreState.getDestroySpeed(level, corePos) >= 0.0F
                    && !coreState.is(GCBlockTags.METEOR_RESISTANT)
                    && level.getBlockEntity(corePos) == null
                    && CommonProtection.canBreakBlock(level, corePos, DISASTER_PROFILE, null)) {
                level.setBlock(corePos, pickMeteorImpactOre(random), Block.UPDATE_ALL);
            }
        }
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

    private static boolean isProtectedBlockEntity(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            @NotNull BlockEntity be
    ) {
        if (be instanceof Container || be instanceof WorldlyContainer) {
            return true;
        }
        return ItemStorage.SIDED.find(level, pos, state, be, null) != null
                || FluidStorage.SIDED.find(level, pos, state, be, null) != null;
    }
}
