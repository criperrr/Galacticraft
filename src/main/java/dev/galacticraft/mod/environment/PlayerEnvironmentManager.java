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

package dev.galacticraft.mod.environment;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.environment.EnvironmentSubject;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.api.suit.AcidProtection;
import dev.galacticraft.api.suit.SpaceSuitModule;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.suit.SuitProtectionProfile;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.attachments.PlayerEnvironmentAttachment;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberPart;
import dev.galacticraft.mod.content.entity.damage.GCDamageTypes;
import dev.galacticraft.mod.content.entity.vehicle.LanderEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.events.GCGasGiantAtmosphereHandler;
import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import dev.galacticraft.mod.world.gen.noise.DensityCellular2D;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative unified planetary survival engine evaluating temperature,
 * barometric pressure (vacuum and hyperbaric), and ionizing radiation across Earth,
 * Space Stations, and all 20 non-Earth Solar System bodies.
 * <p>
 * Runs at 2 Hz per player via staggered ticking ({@code (gameTime + player.getId()) % 10 == 0})
 * with zero per-tick {@link BlockPos} allocations and delta-synced client telemetry.
 */
@SuppressWarnings("UnstableApiUsage")
public final class PlayerEnvironmentManager {
    public static final int TICK_INTERVAL = 10; // 2 Hz (0.5 s)
    public static final float RADIOISOTOPE_CORE_RAD_MSV_H = 12.0F;
    public static final float BASE_COMFORT_MIN_C = 0.0F;
    public static final float BASE_COMFORT_MAX_C = 42.0F;
    public static final float RAD_DEBUFF_THRESHOLD_MSV = 500.0F;
    public static final float RAD_DAMAGE_THRESHOLD_NORMAL_MSV = 800.0F;
    public static final float RAD_DAMAGE_THRESHOLD_HARDCORE_MSV = 700.0F;

    private static final ResourceLocation RADIATION_MAX_HEALTH_MODIFIER_ID = Constant.id("radiation_sickness");
    private static final AttributeModifier RADIATION_MAX_HEALTH_MODIFIER = new AttributeModifier(
            RADIATION_MAX_HEALTH_MODIFIER_ID, -6.0D, AttributeModifier.Operation.ADD_VALUE
    );
    public static final ResourceLocation SUIT_WEIGHT_MODIFIER_ID = Constant.id("suit_weight_penalty");

    private static final Map<UUID, PlayerEnvironmentSyncPayload> LAST_SYNCED = new ConcurrentHashMap<>();
    private static final ThreadLocal<BlockPos.MutableBlockPos> SCRATCH_POS = ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    private PlayerEnvironmentManager() {
    }

    public static void onWorldTick(@NotNull ServerLevel level) {
        if (level.players().isEmpty()) {
            return;
        }
        long gameTime = level.getGameTime();
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) {
                continue;
            }
            if (((gameTime + player.getId()) % TICK_INTERVAL) != 0L) {
                continue;
            }
            if (!level.hasChunkAt(player.blockPosition())) {
                continue;
            }
            tickPlayer(level, player, difficulty, (gameTime / TICK_INTERVAL));
        }
    }

    public static void onPlayerJoin(@NotNull ServerPlayer player) {
        LAST_SYNCED.remove(player.getUUID());
        ServerLevel level = player.serverLevel();
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        EnvironmentSnapshot snapshot = evaluateEnvironment(level, player);
        PlayerEnvironmentAttachment state = getState(player);
        syncToClient(player, snapshot, state, difficulty, difficulty.pressureGraceTicks(), false, true);
    }

    public static void onPlayerChangeWorld(@NotNull ServerPlayer player) {
        LAST_SYNCED.remove(player.getUUID());
        ServerLevel level = player.serverLevel();
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        EnvironmentSnapshot snapshot = evaluateEnvironment(level, player);
        PlayerEnvironmentAttachment state = getState(player);
        syncToClient(player, snapshot, state, difficulty, difficulty.pressureGraceTicks(), false, true);
    }

    public static void onPlayerRespawn(@NotNull ServerPlayer player) {
        // Attachment has no copyOnDeath, explicitly ensure clean reset and remove hardcore rad penalty
        player.setAttached(GCAttachments.PLAYER_ENVIRONMENT, PlayerEnvironmentAttachment.DEFAULT);
        removeRadiationHealthPenalty(player);
        removeSuitWeightPenalty(player);
        LAST_SYNCED.remove(player.getUUID());
        SUIT_WEAR_ACCUMULATOR.remove(player.getUUID());
        ServerLevel level = player.serverLevel();
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        EnvironmentSnapshot snapshot = evaluateEnvironment(level, player);
        syncToClient(player, snapshot, PlayerEnvironmentAttachment.DEFAULT, difficulty, difficulty.pressureGraceTicks(), false, true);
    }

    public static void onPlayerDisconnect(@NotNull UUID playerId) {
        LAST_SYNCED.remove(playerId);
        SUIT_WEAR_ACCUMULATOR.remove(playerId);
    }

    public static void clearServerCaches() {
        LAST_SYNCED.clear();
        SUIT_WEAR_ACCUMULATOR.clear();
    }

    public static @NotNull PlayerEnvironmentAttachment getState(@NotNull ServerPlayer player) {
        PlayerEnvironmentAttachment attached = player.getAttached(GCAttachments.PLAYER_ENVIRONMENT);
        return attached != null ? attached : PlayerEnvironmentAttachment.DEFAULT;
    }

    /**
     * Evaluates planetary environment and suit protection for any {@link LivingEntity} with full
     * player-entity physics parity (backing {@link EnvironmentSubject#evaluate}).
     */
    public static @NotNull EnvironmentSubject.Evaluation evaluateEntity(
            @NotNull ServerLevel level,
            @NotNull LivingEntity entity
    ) {
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        EnvironmentSnapshot snapshot = evaluateEnvironmentForEntity(level, entity);
        SuitProtectionProfile suit = SuitProtectionCalculator.calculate(entity, level.dimension(), snapshot.ambientTempC(), difficulty);
        return new EnvironmentSubject.Evaluation(
                difficulty,
                snapshot.ambientTempC(),
                snapshot.pressureAtm(),
                snapshot.radiationMSvPerHour(),
                snapshot.sheltered(),
                snapshot.vacuum(),
                snapshot.hyperbaric(),
                suit.minSafeTempC(),
                suit.maxSafeTempC(),
                suit.isProtectedFromVacuum(),
                suit.maxSafePressureAtm(),
                suit.radiationShielding()
        );
    }

    /**
     * Evaluates the physical environment around the player, including shelter neutralization
     * (sealed habitats, pressurized vehicles, rockets, landers, cryo chambers), sky/cavern
     * radiation shielding, volcanic/lava heat, and unshielded radioisotope cores.
     */
    public static @NotNull EnvironmentSnapshot evaluateEnvironment(@NotNull ServerLevel level, @NotNull ServerPlayer player) {
        return evaluateEnvironmentForEntity(level, player);
    }

    public static @NotNull EnvironmentSnapshot evaluateEnvironmentForEntity(@NotNull ServerLevel level, @NotNull LivingEntity entity) {
        ResourceKey<Level> dimension = level.dimension();
        Holder<CelestialBody<?, ?>> bodyHolder = level.galacticraft$getCelestialBody();
        BlockPos.MutableBlockPos cursor = SCRATCH_POS.get();

        int eyeX = Mth.floor(entity.getX());
        int eyeY = Mth.floor(entity.getEyeY());
        int eyeZ = Mth.floor(entity.getZ());
        cursor.set(eyeX, eyeY, eyeZ);

        boolean canSeeSky = level.canSeeSky(cursor);
        float skyCoverFactor = computeSkyCoverFactor(level, eyeX, eyeY, eyeZ, canSeeSky, cursor);
        // Locked 1:1 to planetary celestial sun angle (same clock as AstroSkyRenderer & Solar Panels!)
        float sunAngle = level.getSunAngle(1.0F);
        float dayFactor = PlanetaryHazardProfiles.computeDayFactorFromSunAngle(sunAngle);

        boolean naturalSafeDim = level.getDefaultBreathable() && (bodyHolder == null || bodyHolder.value().atmosphere().breathable());
        // Use explicit coordinates instead of mutated cursor (computeSkyCoverFactor advances cursor upward)
        boolean sealedHabitat = !level.getDefaultBreathable() && level.isBreathable(eyeX, eyeY, eyeZ);
        boolean pressurizedCabin = isEntityInsidePressurizedCabin(entity);
        boolean sheltered = sealedHabitat || pressurizedCabin;

        float hotspotFactor = computeLocalHotspotFactor(level, dimension, eyeX, Mth.floor(entity.getY()), eyeZ, cursor);

        // On airless bodies, cast a short directional ray toward the visible Sun so standing in the shadow
        // of a crater rim, wall, or base overhang triggers the abrupt vacuum cryo-drop even when zenith sky is open.
        boolean directSunHit = canSeeSky;
        if (canSeeSky && !naturalSafeDim && !sheltered && dayFactor > 0.08F) {
            PlanetaryHazardProfiles.Profile baseProfile = PlanetaryHazardProfiles.resolve(dimension, bodyHolder);
            if (baseProfile.basePressureAtm() < 0.01F) {
                directSunHit = isDirectSunlightClear(level, entity.getX(), entity.getEyeY(), entity.getZ(), sunAngle, cursor);
            }
        }

        EnvironmentSnapshot raw = PlanetaryHazardProfiles.sample(
                dimension, bodyHolder, entity.getY(), dayFactor, directSunHit, skyCoverFactor, hotspotFactor
        );

        float ambientTempC = raw.ambientTempC();
        float pressureAtm = raw.pressureAtm();
        float radMSvH = raw.radiationMSvPerHour();

        // Local block heat sources (lava / magma / volcanic rock) and active planetary disasters outside sealed habitats
        if (!sheltered && !naturalSafeDim) {
            ambientTempC += computeLocalBlockHeatBonus(level, eyeX, Mth.floor(entity.getY()), eyeZ, cursor);
            ambientTempC += dev.galacticraft.mod.disaster.PlanetaryDisasterManager.getTemperatureOffsetC(level);
            float thermalLoad = dev.galacticraft.mod.disaster.PlanetaryDisasterManager.getThermalLoadMultiplier(level);
            if (thermalLoad > 1.01F) {
                ambientTempC = EnvironmentSnapshot.SHELTERED_TEMP_C
                        + (ambientTempC - EnvironmentSnapshot.SHELTERED_TEMP_C) * thermalLoad;
            }
            float addedRad = dev.galacticraft.mod.disaster.PlanetaryDisasterManager.getAddedRadiationMSvPerHour(level);
            if (addedRad > 0.0F) {
                radMSvH += addedRad * skyCoverFactor;
            }
        }

        // Shelter neutralization — incorporate live room pressure & external contamination (e.g. Venus influx)
        dev.galacticraft.mod.atmosphere.RoomRegistry roomRegistry = level.galacticraft$getSealerManager().getRoomRegistry();
        dev.galacticraft.mod.atmosphere.RoomRecord activeRoom = roomRegistry != null
                ? roomRegistry.getInteriorRoomAt(eyeX, eyeY, eyeZ)
                : null;
        if (activeRoom != null && !pressurizedCabin) {
            double roomP = activeRoom.pressure();
            double roomF = activeRoom.breathableFraction;
            if (activeRoom.state == dev.galacticraft.api.atmosphere.AtmosphereState.CONTAMINATED) {
                sheltered = false;
                pressureAtm = (float) Math.max(roomP, 1.0);
                // Toxic planetary gas (Venus) warms the breached room proportionally to contamination
                float blend = (float) Math.max(0.0, Math.min(1.0, 1.0 - roomF));
                ambientTempC = Mth.lerp(blend, EnvironmentSnapshot.SHELTERED_TEMP_C, raw.ambientTempC());
            } else if (sheltered) {
                ambientTempC = EnvironmentSnapshot.SHELTERED_TEMP_C;
                pressureAtm = (float) roomP;
                if (bodyHolder != null && bodyHolder.value().isSatellite()) {
                    radMSvH = 0.0F;
                }
            } else {
                pressureAtm = (float) roomP;
            }
        } else if (sheltered) {
            ambientTempC = EnvironmentSnapshot.SHELTERED_TEMP_C;
            pressureAtm = EnvironmentSnapshot.SHELTERED_PRESSURE_ATM;
            if (bodyHolder != null && bodyHolder.value().isSatellite()) {
                radMSvH = 0.0F;
            } else if (pressurizedCabin) {
                radMSvH = radMSvH < 0.1F ? 0.0F : radMSvH * 0.10F;
            }
        } else if (naturalSafeDim) {
            pressureAtm = 1.00F;
            radMSvH = 0.00F;
        }

        // Unshielded RADIOISOTOPE_CORE in inventory emits local ionizing radiation
        if (entity instanceof ServerPlayer serverPlayer && hasRadioisotopeCore(serverPlayer)) {
            radMSvH += RADIOISOTOPE_CORE_RAD_MSV_H;
        }

        boolean vacuum = pressureAtm < EnvironmentSnapshot.VACUUM_THRESHOLD_ATM;
        boolean hyperbaric = pressureAtm > EnvironmentSnapshot.HYPERBARIC_THRESHOLD_ATM;

        return new EnvironmentSnapshot(
                ambientTempC,
                pressureAtm,
                Math.max(0.0F, radMSvH),
                sheltered,
                vacuum,
                hyperbaric,
                !directSunHit,
                skyCoverFactor
        );
    }

    /**
     * Zero-allocation directional solar shadow raycast (6 blocks toward current sun vector) so crater walls
     * and overhangs cast sharp cryogenic shadows on airless worlds.
     */
    private static boolean isDirectSunlightClear(
            @NotNull ServerLevel level,
            double startX,
            double startY,
            double startZ,
            float sunAngleRad,
            @NotNull BlockPos.MutableBlockPos cursor
    ) {
        double sunDirX = -Math.sin(sunAngleRad);
        double sunDirY = Math.cos(sunAngleRad);
        if (sunDirY <= 0.05D) {
            return false;
        }
        for (int step = 1; step <= 6; step++) {
            int bx = Mth.floor(startX + sunDirX * step);
            int by = Mth.floor(startY + sunDirY * step);
            int bz = Mth.floor(startZ);
            if (by >= level.getMaxBuildHeight()) {
                return true;
            }
            cursor.set(bx, by, bz);
            if (level.getBlockState(cursor).canOcclude()) {
                return false;
            }
        }
        return true;
    }

    public static boolean isInsidePressurizedCabin(@NotNull ServerPlayer player) {
        return isEntityInsidePressurizedCabin(player);
    }

    public static boolean isEntityInsidePressurizedCabin(@NotNull LivingEntity entity) {
        if (entity instanceof ServerPlayer player && player.isInCryoSleep()) {
            return true;
        }
        Block inBlock = entity.getInBlockState().getBlock();
        if (inBlock instanceof CryogenicChamberBlock || inBlock instanceof CryogenicChamberPart) {
            return true;
        }
        Entity vehicle = entity.getVehicle();
        if (vehicle instanceof ModularVehicleEntity modularVehicle && modularVehicle.isPressurizedCabin()) {
            return true;
        }
        return vehicle instanceof ModularRocketFlightEntity || vehicle instanceof LanderEntity;
    }

    /**
     * Executes one 0.5-second (10-tick) environmental simulation step for the player.
     * Public so headless GameTests can invoke deterministic steps without waiting real seconds.
     */
    public static @NotNull PlayerEnvironmentAttachment tickPlayer(
            @NotNull ServerLevel level,
            @NotNull ServerPlayer player,
            @NotNull GCModDifficulty difficulty,
            long stepIndex
    ) {
        EnvironmentSnapshot snapshot = evaluateEnvironment(level, player);
        return applyStep(level, player, snapshot, difficulty, stepIndex);
    }

    /**
     * Applies a single 10-tick environmental step given an explicit {@link EnvironmentSnapshot}.
     */
    public static @NotNull PlayerEnvironmentAttachment applyStep(
            @NotNull ServerLevel level,
            @NotNull ServerPlayer player,
            @NotNull EnvironmentSnapshot snapshot,
            @NotNull GCModDifficulty difficulty,
            long stepIndex
    ) {
        PlayerEnvironmentAttachment prev = getState(player);
        if (!player.isAlive()) {
            return prev;
        }
        boolean immune = player.isCreative() || player.isSpectator();

        if (immune) {
            removeRadiationHealthPenalty(player);
            removeSuitWeightPenalty(player);
            if (!prev.equals(PlayerEnvironmentAttachment.DEFAULT)) {
                player.setAttached(GCAttachments.PLAYER_ENVIRONMENT, PlayerEnvironmentAttachment.DEFAULT);
            }
            syncToClient(player, snapshot, PlayerEnvironmentAttachment.DEFAULT, difficulty, difficulty.pressureGraceTicks(), false, false);
            return PlayerEnvironmentAttachment.DEFAULT;
        }

        // Auto-visor management: closes automatically in hazardous OR unbreathable zones, opens only when safe AND breathable
        updateAutoVisor(level, player, snapshot);

        SuitProtectionProfile protection = SuitProtectionCalculator.calculate(player, level.dimension(), player.getY(), difficulty);
        applySuitWeightPenalty(level, player, protection);
        applySuitEnvironmentalWear(player, level.dimension(), player.getY(), snapshot, protection, difficulty);

        // Active powered Shield Controller energy consumption strictly under active hazard load (0 gJ in standby)
        boolean shieldActive = false;
        if (protection.equippedSuitPieces() > 0 && !snapshot.sheltered()
                && dev.galacticraft.mod.content.item.ShieldControllerItem.hasPoweredShield(player)) {
            long shieldLoadGj = computeActiveShieldLoadGj(level.dimension(), snapshot);
            if (shieldLoadGj > 0L) {
                shieldActive = true;
                boolean collapsed = dev.galacticraft.mod.content.item.ShieldControllerItem.drainActiveEnergy(player, shieldLoadGj, difficulty);
                if (collapsed) {
                    shieldActive = false;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            dev.galacticraft.mod.content.GCSounds.SUIT_SHIELD_OVERLOAD,
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.75F, 1.0F);
                    player.displayClientMessage(
                            net.minecraft.network.chat.Component.translatable("message.galacticraft.shield_controller.collapsed")
                                    .withStyle(net.minecraft.ChatFormatting.RED),
                            true
                    );
                    protection = SuitProtectionCalculator.calculate(player, level.dimension(), player.getY(), difficulty);
                }
            }
        }

        // 1. Thermal simulation (direct bodyTempC tracking, independent of vanilla ticksFrozen)
        float bodyTempC = prev.bodyTempC();
        float ambientC = snapshot.ambientTempC();
        boolean tempProtected = snapshot.sheltered() || protection.isProtectedFromTemperature(ambientC);

        float vacuumThermalShock = snapshot.vacuum() ? 1.65F : 1.0F;
        if (tempProtected) {
            bodyTempC = moveTowards(bodyTempC, PlayerEnvironmentAttachment.NORMAL_BODY_TEMP_C, 0.35F);
        } else if (ambientC < protection.minSafeTempC()) {
            float excess = protection.minSafeTempC() - ambientC;
            float severity = Mth.clamp(excess / 120.0F, 0.25F, 2.00F);
            float delta = 0.45F * severity * vacuumThermalShock * (0.45F + 0.55F * difficulty.tempDamageScale());
            bodyTempC = Math.max(PlayerEnvironmentAttachment.MIN_BODY_TEMP_C, bodyTempC - delta);
        } else {
            float excess = ambientC - protection.maxSafeTempC();
            float severity = Mth.clamp(excess / 120.0F, 0.25F, 2.00F);
            float delta = 0.45F * severity * vacuumThermalShock * (0.45F + 0.55F * difficulty.tempDamageScale());
            bodyTempC = Math.min(PlayerEnvironmentAttachment.MAX_BODY_TEMP_C, bodyTempC + delta);
        }

        boolean hypothermic = bodyTempC <= 33.0F;
        boolean hyperthermic = bodyTempC >= 41.0F;
        boolean mildTempStress = bodyTempC <= 35.0F || bodyTempC >= 39.0F;

        if (mildTempStress) {
            int slowAmp = (hypothermic || hyperthermic) && difficulty != GCModDifficulty.EASY ? 1 : 0;
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, false, false, true));
            if (difficulty != GCModDifficulty.EASY) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, slowAmp, false, false, true));
            }
        }
        if (hypothermic || hyperthermic) {
            if (difficulty != GCModDifficulty.EASY) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false, true));
            }
            // Staggered phase 0 (mod 3, or mod 6 in Easy) so thermal/pressure/radiation hurt() ticks never collide
            int damageCadence = difficulty == GCModDifficulty.EASY ? 6 : 3;
            if (Math.floorMod(stepIndex, damageCadence) == 0) {
                float dmg = Math.max(0.5F, 1.5F * difficulty.tempDamageScale());
                var damageKey = hypothermic ? GCDamageTypes.HYPOTHERMIA : GCDamageTypes.HYPERTHERMIA;
                player.hurt(level.damageSources().source(damageKey), dmg);
            }
        }

        // 2. Barometric pressure simulation (vacuum decompression + IVA emergency bailout + hyperbaric crushing)
        int graceTicks = prev.pressureGraceTicks();
        boolean pressureHazard = !snapshot.sheltered() && (snapshot.vacuum() || snapshot.hyperbaric());
        boolean pressureProtected = !pressureHazard
                || (snapshot.hyperbaric() && protection.isProtectedFromHyperbaric(snapshot.pressureAtm()))
                || (snapshot.vacuum() && protection.isProtectedFromVacuum());

        int effectiveGraceMax = difficulty.pressureGraceTicks();
        if (snapshot.vacuum() && !pressureProtected && protection.vacuumBailoutMultiplier() > 1.0F) {
            effectiveGraceMax = Math.round(difficulty.pressureGraceTicks() * protection.vacuumBailoutMultiplier());
        }

        if (pressureProtected) {
            graceTicks = Math.max(0, graceTicks - 20);
        } else {
            graceTicks = Math.min(effectiveGraceMax + 40, graceTicks + TICK_INTERVAL);
            // Staggered phase 1 (mod 3) so pressure hurt() never collides with thermal (0) or radiation (2)
            if (graceTicks >= effectiveGraceMax && Math.floorMod(stepIndex, 3) == 1) {
                if (snapshot.vacuum()) {
                    float dmg = Math.max(0.5F, 2.0F * difficulty.pressureDamageScale());
                    player.hurt(level.damageSources().source(GCDamageTypes.DECOMPRESSION), dmg);
                    if (difficulty == GCModDifficulty.HARDCORE) {
                        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 50, 0, false, false, true));
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
                    }
                } else {
                    float baseDmg = Math.max(2.0F, GCGasGiantAtmosphereHandler.computeHyperbaricDamage(snapshot.pressureAtm()));
                    if (protection.partialAbyssalProtection()) {
                        baseDmg *= 0.5F;
                    }
                    float dmg = Math.max(0.5F, baseDmg * difficulty.pressureDamageScale());
                    player.hurt(level.damageSources().source(GCDamageTypes.HYPERBARIC_CRUSH), dmg);
                    int slowAmp = snapshot.pressureAtm() >= 80.0F ? 2 : (snapshot.pressureAtm() >= 15.0F ? 1 : 0);
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp, false, false, true));
                    if (snapshot.pressureAtm() >= 80.0F) {
                        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 1, false, false, true));
                    }
                }
            }
        }

        // 3. Ionizing radiation simulation (mSv/h -> dose in [0..1000 mSv])
        float effectiveRadMSvH = snapshot.radiationMSvPerHour() * (1.0F - protection.radiationShielding()) * difficulty.radiationScale();
        float doseMSv = prev.accumulatedDoseMSv();
        if (effectiveRadMSvH >= 0.5F) {
            // 1 MC hour = 50 s -> 0.5 s step = 0.01 MC hours
            doseMSv = Math.min(PlayerEnvironmentAttachment.MAX_DOSE_MSV, doseMSv + effectiveRadMSvH * 0.01F);
        } else if (doseMSv > 0.0F && difficulty.radiationDecayPerSec() > 0.0F) {
            doseMSv = Math.max(0.0F, doseMSv - difficulty.radiationDecayPerSec() * 0.5F);
        }

        if (doseMSv >= RAD_DEBUFF_THRESHOLD_MSV) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false, true));
            if (difficulty != GCModDifficulty.EASY) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false, true));
            }
        }

        boolean hardcoreRadPenalty = difficulty == GCModDifficulty.HARDCORE && doseMSv > RAD_DAMAGE_THRESHOLD_HARDCORE_MSV;
        if (hardcoreRadPenalty) {
            applyRadiationHealthPenalty(player);
        } else {
            removeRadiationHealthPenalty(player);
        }

        float radDamageThreshold = difficulty == GCModDifficulty.HARDCORE
                ? RAD_DAMAGE_THRESHOLD_HARDCORE_MSV
                : RAD_DAMAGE_THRESHOLD_NORMAL_MSV;
        // Staggered phase 2 (mod 3) so radiation hurt() never collides with thermal (0) or pressure (1)
        if (difficulty != GCModDifficulty.EASY && doseMSv > radDamageThreshold && Math.floorMod(stepIndex, 3) == 2) {
            float dmg = difficulty == GCModDifficulty.HARDCORE ? 2.5F : 1.5F;
            player.hurt(level.damageSources().source(GCDamageTypes.RADIATION), dmg);
        }

        PlayerEnvironmentAttachment next = PlayerEnvironmentAttachment.clamped(bodyTempC, graceTicks, doseMSv);
        if (!next.equals(prev)) {
            player.setAttached(GCAttachments.PLAYER_ENVIRONMENT, next);
        }
        syncToClient(player, snapshot, next, difficulty, effectiveGraceMax, shieldActive, protection, false);
        return next;
    }

    private static long computeActiveShieldLoadGj(@NotNull ResourceKey<Level> dimension, @NotNull EnvironmentSnapshot snapshot) {
        long load = 0L;
        if (snapshot.ambientTempC() < -120.0F || snapshot.ambientTempC() > 150.0F) {
            load += 22L;
        }
        if (snapshot.hyperbaric() && snapshot.pressureAtm() >= 10.0F) {
            load += snapshot.pressureAtm() >= 80.0F ? 45L : 20L;
        }
        if (snapshot.radiationMSvPerHour() >= 2.0F) {
            load += snapshot.radiationMSvPerHour() >= 50.0F ? 35L : 15L;
        }
        if (GCDimensions.VENUS.equals(dimension)) {
            load += 18L;
        }
        return load;
    }

    /**
     * Applies medical anti-radiation treatment (Anti-Radiation Pill or Rad-Away Injector),
     * reducing accumulated radiation dose and optionally purging radiation sickness debuffs.
     *
     * @return actual mSv dose removed
     */
    public static float applyRadiationTreatment(
            @NotNull ServerPlayer player,
            float doseReductionMSv,
            boolean clearDebuffs
    ) {
        PlayerEnvironmentAttachment prev = getState(player);
        float before = prev.accumulatedDoseMSv();
        float after = Math.max(0.0F, before - Math.max(0.0F, doseReductionMSv));
        float removed = before - after;
        PlayerEnvironmentAttachment next = PlayerEnvironmentAttachment.clamped(prev.bodyTempC(), prev.pressureGraceTicks(), after);
        if (!next.equals(prev)) {
            player.setAttached(GCAttachments.PLAYER_ENVIRONMENT, next);
        }
        if (removed > 0.01F && (clearDebuffs || after < RAD_DEBUFF_THRESHOLD_MSV)) {
            player.removeEffect(MobEffects.WEAKNESS);
            player.removeEffect(MobEffects.CONFUSION);
        }
        if (after <= RAD_DAMAGE_THRESHOLD_HARDCORE_MSV) {
            removeRadiationHealthPenalty(player);
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            GCModDifficulty diff = DifficultyProfileSavedData.get(serverLevel).getDifficulty();
            EnvironmentSnapshot snap = evaluateEnvironment(serverLevel, player);
            SuitProtectionProfile prof = SuitProtectionCalculator.calculate(player, serverLevel.dimension(), player.getY(), diff);
            int graceMax = diff.pressureGraceTicks();
            if (snap.vacuum() && !prof.isProtectedFromVacuum() && prof.vacuumBailoutMultiplier() > 1.0F) {
                graceMax = Math.round(diff.pressureGraceTicks() * prof.vacuumBailoutMultiplier());
            }
            syncToClient(player, snap, next, diff, graceMax, false, prof, true);
        }
        return removed;
    }

    private static void updateAutoVisor(@NotNull ServerLevel level, @NotNull ServerPlayer player, @NotNull EnvironmentSnapshot snapshot) {
        if (!(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem() instanceof SpaceSuitPiece)) {
            return;
        }
        PlayerVisorAttachment visor = PlayerVisorAttachment.get(player);
        if (!visor.autoVisor()) {
            return;
        }
        BlockPos.MutableBlockPos cursor = SCRATCH_POS.get();
        cursor.set(Mth.floor(player.getX()), Mth.floor(player.getEyeY()), Mth.floor(player.getZ()));
        boolean unbreathableHere = !snapshot.sheltered() && !level.getDefaultBreathable() && !level.isBreathable(cursor);
        boolean hazardous = unbreathableHere || (!snapshot.sheltered() && (
                snapshot.vacuum()
                        || snapshot.hyperbaric()
                        || snapshot.ambientTempC() < BASE_COMFORT_MIN_C
                        || snapshot.ambientTempC() > BASE_COMFORT_MAX_C
                        || snapshot.radiationMSvPerHour() >= 1.0F
        ));
        boolean shouldOpen = !hazardous;
        if (visor.visorOpen() != shouldOpen) {
            player.setAttached(GCAttachments.PLAYER_VISOR, visor.withVisorOpen(shouldOpen));
        }
    }

    private static void applySuitWeightPenalty(
            @NotNull ServerLevel level,
            @NotNull ServerPlayer player,
            @NotNull SuitProtectionProfile profile
    ) {
        AttributeInstance inst = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst == null) {
            return;
        }
        float basePenalty = profile.weightPenaltyAt1G();
        if (basePenalty <= 0.0001F) {
            if (inst.hasModifier(SUIT_WEIGHT_MODIFIER_ID)) {
                inst.removeModifier(SUIT_WEIGHT_MODIFIER_ID);
            }
            return;
        }
        float gravity = GravityFieldLookup.getEffectiveGravity(level, player.getX(), player.getY(), player.getZ());
        double scaledPenalty = -((double) basePenalty * Mth.clamp(gravity, 0.0F, 1.0F));
        if (Math.abs(scaledPenalty) < 0.001D) {
            if (inst.hasModifier(SUIT_WEIGHT_MODIFIER_ID)) {
                inst.removeModifier(SUIT_WEIGHT_MODIFIER_ID);
            }
            return;
        }
        AttributeModifier existing = inst.getModifier(SUIT_WEIGHT_MODIFIER_ID);
        if (existing != null && Math.abs(existing.amount() - scaledPenalty) < 0.002D) {
            return;
        }
        if (existing != null) {
            inst.removeModifier(SUIT_WEIGHT_MODIFIER_ID);
        }
        inst.addTransientModifier(new AttributeModifier(
                SUIT_WEIGHT_MODIFIER_ID,
                scaledPenalty,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        ));
    }

    private static void removeSuitWeightPenalty(@NotNull ServerPlayer player) {
        AttributeInstance inst = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst != null && inst.hasModifier(SUIT_WEIGHT_MODIFIER_ID)) {
            inst.removeModifier(SUIT_WEIGHT_MODIFIER_ID);
        }
    }

    private static void syncToClient(
            @NotNull ServerPlayer player,
            @NotNull EnvironmentSnapshot snapshot,
            @NotNull PlayerEnvironmentAttachment state,
            @NotNull GCModDifficulty difficulty,
            int effectiveGraceMax,
            boolean shieldActive,
            boolean force
    ) {
        syncToClient(player, snapshot, state, difficulty, effectiveGraceMax, shieldActive, null, force);
    }

    private static void syncToClient(
            @NotNull ServerPlayer player,
            @NotNull EnvironmentSnapshot snapshot,
            @NotNull PlayerEnvironmentAttachment state,
            @NotNull GCModDifficulty difficulty,
            int effectiveGraceMax,
            boolean shieldActive,
            @Nullable SuitProtectionProfile cachedProtection,
            boolean force
    ) {
        if (player.connection == null) {
            return;
        }
        int flags = computeStatusFlags(player, snapshot, state, difficulty, effectiveGraceMax, shieldActive, cachedProtection);
        PlayerEnvironmentSyncPayload payload = new PlayerEnvironmentSyncPayload(
                snapshot.ambientTempC(),
                state.bodyTempC(),
                snapshot.pressureAtm(),
                snapshot.radiationMSvPerHour(),
                state.accumulatedDoseMSv(),
                state.pressureGraceTicks(),
                effectiveGraceMax,
                flags
        );

        UUID uuid = player.getUUID();
        PlayerEnvironmentSyncPayload prev = LAST_SYNCED.get(uuid);
        if (force || prev == null || hasMeaningfulDelta(prev, payload)) {
            LAST_SYNCED.put(uuid, payload);
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static int computeStatusFlags(
            @NotNull ServerPlayer player,
            @NotNull EnvironmentSnapshot snapshot,
            @NotNull PlayerEnvironmentAttachment state,
            @NotNull GCModDifficulty difficulty,
            int effectiveGraceMax,
            boolean shieldActive,
            @Nullable SuitProtectionProfile cachedProtection
    ) {
        SuitProtectionProfile prot = cachedProtection != null
                ? cachedProtection
                : SuitProtectionCalculator.calculate(player, player.level().dimension(), player.getY(), difficulty);
        int flags = 0;
        if (snapshot.sheltered()) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_SHELTERED;
        }
        if (shieldActive) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_SHIELD_ACTIVE;
        }
        boolean tempProtected = snapshot.sheltered() || prot.isProtectedFromTemperature(snapshot.ambientTempC());
        if (state.bodyTempC() <= 33.0F || state.bodyTempC() >= 41.0F) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_TEMP_DANGER;
        } else if (state.bodyTempC() <= 35.5F || state.bodyTempC() >= 38.5F || !tempProtected) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_TEMP_ALERT;
        }

        boolean presHazard = !snapshot.sheltered() && (snapshot.vacuum() || snapshot.hyperbaric());
        boolean presProtected = !presHazard
                || (snapshot.vacuum() && prot.isProtectedFromVacuum())
                || (snapshot.hyperbaric() && prot.isProtectedFromHyperbaric(snapshot.pressureAtm()));
        if (state.pressureGraceTicks() >= effectiveGraceMax) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_PRES_DANGER;
        } else if (state.pressureGraceTicks() > 0 || !presProtected) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_PRES_ALERT;
        }

        float effectiveRad = snapshot.radiationMSvPerHour() * (1.0F - prot.radiationShielding()) * difficulty.radiationScale();
        if (state.accumulatedDoseMSv() >= RAD_DEBUFF_THRESHOLD_MSV || effectiveRad >= 20.0F) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_RAD_DANGER;
        } else if (state.accumulatedDoseMSv() >= 50.0F || effectiveRad >= 1.0F) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_RAD_ALERT;
        }

        Holder<CelestialBody<?, ?>> bodyHolder = player.level().galacticraft$getCelestialBody();
        boolean naturalSafeDim = player.level().getDefaultBreathable()
                && (bodyHolder == null || bodyHolder.value().atmosphere().breathable());
        boolean safeDim = naturalSafeDim
                && state.accumulatedDoseMSv() < 0.5F
                && snapshot.radiationMSvPerHour() < 0.5F
                && (flags & (PlayerEnvironmentSyncPayload.FLAG_TEMP_ALERT
                | PlayerEnvironmentSyncPayload.FLAG_TEMP_DANGER
                | PlayerEnvironmentSyncPayload.FLAG_PRES_ALERT
                | PlayerEnvironmentSyncPayload.FLAG_PRES_DANGER
                | PlayerEnvironmentSyncPayload.FLAG_RAD_ALERT
                | PlayerEnvironmentSyncPayload.FLAG_RAD_DANGER)) == 0;
        if (!safeDim) {
            flags |= PlayerEnvironmentSyncPayload.FLAG_SHOW_HUD;
        }
        return flags;
    }

    private static boolean hasMeaningfulDelta(PlayerEnvironmentSyncPayload a, PlayerEnvironmentSyncPayload b) {
        return a.statusFlags() != b.statusFlags()
                || a.pressureGraceTicks() != b.pressureGraceTicks()
                || a.pressureGraceMaxTicks() != b.pressureGraceMaxTicks()
                || Math.abs(a.ambientTempC() - b.ambientTempC()) >= 0.5F
                || Math.abs(a.bodyTempC() - b.bodyTempC()) >= 0.1F
                || Math.abs(a.pressureAtm() - b.pressureAtm()) >= 0.02F
                || Math.abs(a.radiationMSvPerHour() - b.radiationMSvPerHour()) >= 0.02F
                || Math.abs(a.accumulatedDoseMSv() - b.accumulatedDoseMSv()) >= 0.5F;
    }

    private static float computeSkyCoverFactor(
            ServerLevel level, int x, int eyeY, int z, boolean canSeeSky, BlockPos.MutableBlockPos cursor
    ) {
        if (canSeeSky) {
            return 1.0F;
        }
        int solidAbove = 0;
        int maxY = Math.min(level.getMaxBuildHeight() - 1, eyeY + 14);
        for (int y = eyeY + 1; y <= maxY; y++) {
            cursor.set(x, y, z);
            BlockState state = level.getBlockState(cursor);
            if (!state.isAir() && state.isSolidRender(level, cursor)) {
                solidAbove++;
                if (solidAbove >= 8) {
                    return 0.05F;
                }
            }
        }
        return 0.15F;
    }

    private static float computeLocalHotspotFactor(
            ServerLevel level, ResourceKey<Level> dimension, int x, int y, int z, BlockPos.MutableBlockPos cursor
    ) {
        if (!dimension.equals(GCDimensions.VENUS) && !dimension.equals(GCDimensions.IO)) {
            return 0.0F;
        }
        double noise = DensityCellular2D.sampleThermalHotspot(level.getSeed(), x, z);
        float factor = noise > 0.55D ? (float) Mth.clamp((noise - 0.55D) / 0.35D, 0.0D, 1.0D) : 0.0F;
        cursor.set(x, y - 1, z);
        BlockState below = level.getBlockState(cursor);
        if (below.is(Blocks.LAVA) || below.is(Blocks.MAGMA_BLOCK)
                || below.is(GCBlocks.SCORCHED_VENUS_ROCK) || below.is(GCBlocks.VOLCANIC_ROCK)) {
            factor = Math.max(factor, 0.85F);
        }
        return factor;
    }

    private static float computeLocalBlockHeatBonus(
            ServerLevel level, int x, int y, int z, BlockPos.MutableBlockPos cursor
    ) {
        float bonus = 0.0F;
        // Check directly below + 4 horizontal cardinal neighbors without allocating BlockPos
        for (int idx = 0; idx < 5; idx++) {
            switch (idx) {
                case 0 -> cursor.set(x, y - 1, z);
                case 1 -> cursor.set(x + 1, y, z);
                case 2 -> cursor.set(x - 1, y, z);
                case 3 -> cursor.set(x, y, z + 1);
                default -> cursor.set(x, y, z - 1);
            }
            BlockState state = level.getBlockState(cursor);
            if (state.is(Blocks.LAVA)) {
                bonus = Math.max(bonus, 85.0F);
            } else if (state.is(Blocks.MAGMA_BLOCK) || state.is(GCBlocks.SCORCHED_VENUS_ROCK) || state.is(GCBlocks.VOLCANIC_ROCK)) {
                bonus = Math.max(bonus, 35.0F);
            }
        }
        return bonus;
    }

    private static boolean hasRadioisotopeCore(@NotNull ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (inv.items.get(i).is(GCItems.RADIOISOTOPE_CORE)) {
                return true;
            }
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (inv.offhand.get(i).is(GCItems.RADIOISOTOPE_CORE)) {
                return true;
            }
        }
        return false;
    }

    private static void applyRadiationHealthPenalty(@NotNull ServerPlayer player) {
        AttributeInstance inst = player.getAttribute(Attributes.MAX_HEALTH);
        if (inst != null && !inst.hasModifier(RADIATION_MAX_HEALTH_MODIFIER_ID)) {
            inst.addTransientModifier(RADIATION_MAX_HEALTH_MODIFIER);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    private static void removeRadiationHealthPenalty(@NotNull ServerPlayer player) {
        AttributeInstance inst = player.getAttribute(Attributes.MAX_HEALTH);
        if (inst != null && inst.hasModifier(RADIATION_MAX_HEALTH_MODIFIER_ID)) {
            inst.removeModifier(RADIATION_MAX_HEALTH_MODIFIER_ID);
        }
    }

    private static final EquipmentSlot[] SUIT_ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Map<UUID, Float> SUIT_WEAR_ACCUMULATOR = new ConcurrentHashMap<>();

    /**
     * Applies slow, difficulty-scaled environmental wear to equipped {@link SpaceSuitPiece} armor and
     * active {@link SpaceSuitModule} bays strictly under active hazard exposure.
     * Accumulates fractional stress and commits whole {@code 1%} integer steps so suit/module components
     * never churn NBT on sub-percent ticks. Guaranteed zero wear on safe Earth, inside sheltered
     * habitats/pressurized vehicles, or in {@code EASY}.
     */
    public static float applySuitEnvironmentalWear(
            @NotNull LivingEntity entity,
            @Nullable ResourceKey<Level> dimension,
            double y,
            @NotNull EnvironmentSnapshot snapshot,
            @NotNull SuitProtectionProfile protection,
            @NotNull GCModDifficulty difficulty
    ) {
        if (snapshot.sheltered() || difficulty.partWearMultiplier() <= 0.0F || protection.equippedSuitPieces() <= 0) {
            return 0.0F;
        }
        float stress = 0.0F;

        // 1. Extreme thermal stress (below -80C or above +80C)
        float ambientC = snapshot.ambientTempC();
        if (ambientC < -200.0F || ambientC > 250.0F) {
            stress += 0.025F;
        } else if (ambientC < -80.0F || ambientC > 80.0F) {
            stress += 0.012F;
        }

        // 2. Barometric stress (vacuum or hyperbaric)
        if (snapshot.hyperbaric()) {
            stress += snapshot.pressureAtm() >= 50.0F ? 0.032F : 0.018F;
        } else if (snapshot.vacuum()) {
            stress += 0.005F;
        }

        // 3. Heavy ionizing radiation (Io, Europa, Ganymede, Jupiter, etc.)
        if (snapshot.radiationMSvPerHour() >= 1.0F) {
            stress += Mth.clamp(snapshot.radiationMSvPerHour() / 400.0F, 0.008F, 0.045F);
        }

        // 4. Venusian sulfuric acid surface/cloud exposure
        if (GCDimensions.VENUS.equals(dimension)) {
            float acidBase = y < 200.0D ? 0.045F : 0.014F;
            if (protection.acidProtection() == AcidProtection.FULL) {
                acidBase *= 0.35F;
            } else if (protection.acidProtection() == AcidProtection.PARTIAL) {
                acidBase *= 0.65F;
            }
            stress += acidBase;
        }

        if (stress <= 0.0F) {
            return 0.0F;
        }

        float stepWear = stress * protection.wearMultiplier() * difficulty.partWearMultiplier();
        if (difficulty == GCModDifficulty.HARDCORE
                && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SpaceSuitPiece chestPiece
                && chestPiece.getSuitTier().isEva()
                && entity.galacticraft$getGearInv().getItem(dev.galacticraft.mod.content.GCAccessorySlots.OXYGEN_GEAR_SLOT).is(GCItems.OXYGEN_GEAR)) {
            stepWear *= dev.galacticraft.mod.content.item.OxygenGearItem.HARDCORE_SCRUBBER_WEAR_MULTIPLIER;
        }
        UUID id = entity.getUUID();
        float total = SUIT_WEAR_ACCUMULATOR.getOrDefault(id, 0.0F) + stepWear;
        int wholePts = (int) Math.floor(total);
        SUIT_WEAR_ACCUMULATOR.put(id, total - wholePts);
        if (wholePts <= 0) {
            return stepWear;
        }

        for (EquipmentSlot slot : SUIT_ARMOR_SLOTS) {
            net.minecraft.world.item.ItemStack stack = entity.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof SpaceSuitPiece) {
                float next = Math.max(0.0F, PartWearService.getIntegrity(stack) - wholePts);
                PartWearService.setIntegrity(stack, next);
            }
        }

        Container modules = entity.galacticraft$getThermalArmor();
        if (modules != null) {
            int modulePts = Math.max(1, Math.round(wholePts * 0.65F));
            int size = Math.min(4, modules.getContainerSize());
            boolean anyModuleChanged = false;
            for (int i = 0; i < size; i++) {
                net.minecraft.world.item.ItemStack stack = modules.getItem(i);
                if (!stack.isEmpty() && stack.getItem() instanceof SpaceSuitModule) {
                    float next = Math.max(0.0F, PartWearService.getIntegrity(stack) - modulePts);
                    PartWearService.setIntegrity(stack, next);
                    anyModuleChanged = true;
                }
            }
            if (anyModuleChanged) {
                modules.setChanged();
            }
        }
        return stepWear;
    }

    private static float moveTowards(float current, float target, float maxDelta) {
        if (Math.abs(target - current) <= maxDelta) {
            return target;
        }
        return current + Math.signum(target - current) * maxDelta;
    }
}
