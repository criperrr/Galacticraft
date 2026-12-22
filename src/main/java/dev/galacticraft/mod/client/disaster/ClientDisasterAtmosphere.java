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

package dev.galacticraft.mod.client.disaster;

import dev.galacticraft.api.atmosphere.AtmosphereState;
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.mod.client.environment.ClientEnvironmentState;
import dev.galacticraft.mod.client.environment.ClientRoomAtmosphereState;
import dev.galacticraft.mod.client.sounds.ClientDisasterAudioController;
import dev.galacticraft.mod.disaster.DisasterIntensityCategory;
import dev.galacticraft.mod.disaster.DisasterWaveMath;
import dev.galacticraft.mod.network.s2c.DisasterEventVfxPayload;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import dev.galacticraft.mod.network.s2c.RoomStateSyncPayload;
import dev.galacticraft.mod.particle.GCParticleTypes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Authoritative client-side planetary disaster atmosphere coordinator driving smooth ramp intensity,
 * {@code CAT I..IV} scaling, phase-locked local seismic timeline, gust modulation, shelter occlusion,
 * meteor impact ejecta bursts, and screen/electrostatic flashes.
 */
@Environment(EnvType.CLIENT)
public final class ClientDisasterAtmosphere {
    private static final BlockPos.MutableBlockPos SCRATCH_POS = new BlockPos.MutableBlockPos();
    private static final int[][] ROOF_SAMPLE_OFFSETS = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};

    private static @Nullable DisasterSyncPayload latest;
    private static DisasterVisualProfile activeProfile = DisasterVisualProfile.NONE;
    private static DisasterPhase lastPhase = DisasterPhase.NONE;

    private static float smoothedIntensity = 0.0F;
    private static float smoothedIntensityScale = 1.0F;
    private static float shelterFactor = 0.0F;
    private static float targetShelterFactor = 0.0F;
    private static float windAngleRad = 0.0F;
    private static float windStrength = 0.0F;
    private static float gustFactor = 1.0F;
    private static float flashBrightness = 0.0F;
    private static float impactFlashAlpha = 0.0F;
    private static float lastFogR = 0.5F;
    private static float lastFogG = 0.5F;
    private static float lastFogB = 0.5F;
    private static float lastDayLight = 1.0F;
    private static int localElapsedActiveTicks = 0;
    private static double surfaceAnchorY = 72.0D;
    private static int tickCounter = 0;

    private ClientDisasterAtmosphere() {
    }

    public static void onSync(@NotNull DisasterSyncPayload payload) {
        DisasterPhase incomingPhase = payload.hasDisaster()
                ? DisasterPhase.byId(payload.phaseOrdinal())
                : DisasterPhase.NONE;

        Minecraft mc = Minecraft.getInstance();
        boolean suppressHardcoreSiren = dev.galacticraft.mod.client.difficulty.ClientDifficultyState.getCurrentDifficulty()
                == dev.galacticraft.api.difficulty.GCModDifficulty.HARDCORE
                && (mc.player == null || !mc.player.isCreative());
        if (incomingPhase == DisasterPhase.WARNING && lastPhase != DisasterPhase.WARNING && !suppressHardcoreSiren) {
            ClientDisasterAudioController.playWarningSiren();
        }
        boolean phaseChanged = incomingPhase != lastPhase;
        lastPhase = incomingPhase;

        if (payload.hasDisaster()) {
            boolean freshStorm = (latest == null || !latest.hasDisaster()
                    || !latest.disasterId().equals(payload.disasterId())
                    || smoothedIntensity <= 0.015F);
            latest = payload;
            activeProfile = DisasterVisualProfile.resolve(payload.disasterId(), payload.skyEffectId());
            windAngleRad = payload.windAngleRad();
            windStrength = payload.windStrength();
            if (freshStorm) {
                smoothedIntensityScale = DisasterIntensityCategory.clampScale(payload.intensityScale());
            }
            // Smooth continuous local seismic clock: re-anchor only on phase transition or >3 tick drift
            if (incomingPhase == DisasterPhase.ACTIVE) {
                if (phaseChanged || Math.abs(localElapsedActiveTicks - payload.elapsedActiveTicks()) > 3) {
                    localElapsedActiveTicks = payload.elapsedActiveTicks();
                }
            } else {
                localElapsedActiveTicks = 0;
            }
        } else {
            latest = null;
            localElapsedActiveTicks = 0;
        }
    }

    public static void onEventVfx(@NotNull DisasterEventVfxPayload payload) {
        PlanetaryDisasterWorldRenderer.onEventVfx(payload);
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            return;
        }
        byte kind = payload.eventKind();
        if (kind == DisasterEventVfxPayload.KIND_METEOR_SHOCKWAVE) {
            float size = Mth.clamp(payload.scale(), 1.0F, 7.0F);
            double maxShakeDist = 96.0D + size * 10.0D;
            float maxTrauma = Mth.clamp(0.45F + size * 0.095F, 0.50F, 0.98F);
            DisasterCameraShake.addImpulseAt(
                    payload.x1(), payload.y1(), payload.z1(),
                    player.getX(), player.getEyeY(), player.getZ(),
                    maxTrauma,
                    maxShakeDist
            );
            ClientDisasterAudioController.playImpactThud(payload.x1(), payload.y1(), payload.z1(), size);

            // Distance-attenuated brief impact flash (visible even in clear vacuum!)
            double dist = Math.sqrt(player.distanceToSqr(payload.x1(), payload.y1(), payload.z1()));
            if (dist < maxShakeDist) {
                float falloff = (float) (1.0D - dist / maxShakeDist);
                float flash = Mth.clamp((0.28F + size * 0.08F) * falloff * falloff, 0.0F, 0.68F);
                impactFlashAlpha = Math.max(impactFlashAlpha, flash);
            }

            // Conical ejecta debris burst + rising smoke plume + fire sparks
            spawnMeteorEjectaParticles(mc, level, payload.x1(), payload.y1(), payload.z1(), size, payload.extraData());
        } else if (kind == DisasterEventVfxPayload.KIND_DEFLECTOR_BEAM) {
            DisasterCameraShake.addImpulseAt(
                    payload.x2(), payload.y2(), payload.z2(),
                    player.getX(), player.getEyeY(), player.getZ(),
                    0.30F,
                    54.0D
            );
            ClientDisasterAudioController.playDeflectorBeam(payload.x1(), payload.y1(), payload.z1());
        } else if (kind == DisasterEventVfxPayload.KIND_EM_ARC) {
            DisasterCameraShake.addImpulseAt(
                    payload.x1(), payload.y1(), payload.z1(),
                    player.getX(), player.getEyeY(), player.getZ(),
                    0.20F,
                    28.0D
            );
            ClientDisasterAudioController.playEmArc(payload.x1(), payload.y1(), payload.z1(), payload.scale());
            if (mc.options.particles().get() != ParticleStatus.MINIMAL) {
                for (int i = 0; i < 6; i++) {
                    level.addParticle(
                            GCParticleTypes.PLASMA_SPARK,
                            payload.x1(), payload.y1(), payload.z1(),
                            (level.random.nextDouble() - 0.5D) * 0.16D,
                            0.08D + level.random.nextDouble() * 0.14D,
                            (level.random.nextDouble() - 0.5D) * 0.16D
                    );
                }
            }
        } else if (kind == DisasterEventVfxPayload.KIND_DUST_LIGHTNING) {
            double dist = Math.sqrt(player.distanceToSqr(payload.x2(), payload.y2(), payload.z2()));
            float flashAtten = (float) Mth.clamp(1.0D - dist / 140.0D, 0.14D, 1.0D);
            flashBrightness = Math.max(flashBrightness, 0.78F * flashAtten);
            DisasterCameraShake.addImpulseAt(
                    payload.x2(), payload.y2(), payload.z2(),
                    player.getX(), player.getEyeY(), player.getZ(),
                    0.36F * Mth.clamp(payload.scale(), 0.7F, 1.5F),
                    72.0D
            );
            ClientDisasterAudioController.playEmArc(payload.x2(), payload.y2(), payload.z2(), payload.scale() * 1.15F);
            if (mc.options.particles().get() != ParticleStatus.MINIMAL) {
                for (int i = 0; i < 10; i++) {
                    level.addParticle(
                            GCParticleTypes.PLASMA_SPARK,
                            payload.x2(), payload.y2() + 0.3D, payload.z2(),
                            (level.random.nextDouble() - 0.5D) * 0.25D,
                            0.12D + level.random.nextDouble() * 0.22D,
                            (level.random.nextDouble() - 0.5D) * 0.25D
                    );
                }
            }
        } else if (kind == DisasterEventVfxPayload.KIND_ACID_LIGHTNING) {
            double dist = Math.sqrt(player.distanceToSqr(payload.x1(), payload.y1(), payload.z1()));
            float flashAtten = (float) Mth.clamp(1.0D - dist / 150.0D, 0.18D, 1.0D);
            flashBrightness = Math.max(flashBrightness, 0.72F * flashAtten);
            DisasterCameraShake.addImpulseAt(
                    payload.x1(), payload.y1(), payload.z1(),
                    player.getX(), player.getEyeY(), player.getZ(),
                    0.30F * Mth.clamp(payload.scale(), 0.7F, 1.5F),
                    84.0D
            );
            ClientDisasterAudioController.playDistantThunder(payload.x1(), payload.y1(), payload.z1(), payload.scale());
        }
    }

    private static void spawnMeteorEjectaParticles(
            @NotNull Minecraft mc,
            @NotNull ClientLevel level,
            double x, double y, double z,
            float size,
            int blockStateId
    ) {
        float budget = switch (mc.options.particles().get()) {
            case ALL -> 1.0F;
            case DECREASED -> 0.50F;
            case MINIMAL -> 0.20F;
        };
        BlockState debrisState = blockStateId != 0 ? Block.stateById(blockStateId) : Blocks.STONE.defaultBlockState();
        if (debrisState.isAir() || !debrisState.getFluidState().isEmpty()) {
            debrisState = Blocks.STONE.defaultBlockState();
        }
        BlockParticleOption rockParticle = new BlockParticleOption(ParticleTypes.BLOCK, debrisState);
        RandomSource rng = level.random;

        level.addAlwaysVisibleParticle(ParticleTypes.EXPLOSION_EMITTER, true, x, y + 0.5D, z, 0.0D, 0.0D, 0.0D);

        // Conical ballistic ejecta curtain of real surface regolith/rock
        int debrisCount = Math.max(8, Math.round((24.0F + size * 6.5F) * budget));
        double spreadSpeed = 0.22D + size * 0.085D;
        double loftSpeed = 0.28D + size * 0.09D;
        for (int i = 0; i < debrisCount; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0D;
            double spd = spreadSpeed * (0.45D + rng.nextDouble() * 0.85D);
            double vy = loftSpeed * (0.55D + rng.nextDouble() * 0.80D);
            level.addAlwaysVisibleParticle(
                    rockParticle,
                    true,
                    x + Math.cos(ang) * (0.4D + rng.nextDouble() * size * 0.35D),
                    y + 0.25D + rng.nextDouble() * 0.6D,
                    z + Math.sin(ang) * (0.4D + rng.nextDouble() * size * 0.35D),
                    Math.cos(ang) * spd,
                    vy,
                    Math.sin(ang) * spd
            );
        }

        // Rising incandescent smoke & magma sparks plume
        int plumeCount = Math.max(4, Math.round((10.0F + size * 3.0F) * budget));
        for (int i = 0; i < plumeCount; i++) {
            double ox = (rng.nextDouble() - 0.5D) * size * 0.7D;
            double oz = (rng.nextDouble() - 0.5D) * size * 0.7D;
            level.addAlwaysVisibleParticle(
                    ParticleTypes.CAMPFIRE_SIGNAL_SMOKE,
                    true,
                    x + ox, y + 0.5D + rng.nextDouble() * 1.2D, z + oz,
                    ox * 0.04D,
                    0.12D + rng.nextDouble() * (0.08D + size * 0.025D),
                    oz * 0.04D
            );
            if (i % 2 == 0) {
                level.addAlwaysVisibleParticle(
                        ParticleTypes.LAVA,
                        true,
                        x + ox * 0.6D, y + 0.4D, z + oz * 0.6D,
                        (rng.nextDouble() - 0.5D) * spreadSpeed * 1.1D,
                        0.16D + rng.nextDouble() * 0.24D,
                        (rng.nextDouble() - 0.5D) * spreadSpeed * 1.1D
                );
            }
        }
    }

    public static void reset() {
        latest = null;
        activeProfile = DisasterVisualProfile.NONE;
        lastPhase = DisasterPhase.NONE;
        smoothedIntensity = 0.0F;
        smoothedIntensityScale = 1.0F;
        shelterFactor = 0.0F;
        targetShelterFactor = 0.0F;
        windAngleRad = 0.0F;
        windStrength = 0.0F;
        gustFactor = 1.0F;
        flashBrightness = 0.0F;
        impactFlashAlpha = 0.0F;
        localElapsedActiveTicks = 0;
        surfaceAnchorY = 72.0D;
        tickCounter = 0;
        DisasterCameraShake.reset();
        PlanetaryDisasterWorldRenderer.reset();
        ClientDisasterAudioController.reset();
    }

    public static void clientTick(@NotNull Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null || mc.isPaused()) {
            return;
        }
        tickCounter++;

        DisasterSyncPayload data = latest;
        float targetIntensity = (data != null && data.hasDisaster()) ? Mth.clamp(data.intensity(), 0.0F, 1.0F) : 0.0F;
        smoothedIntensity = moveTowards(smoothedIntensity, targetIntensity, targetIntensity > smoothedIntensity ? 0.022F : 0.028F);
        if (data != null && data.hasDisaster()) {
            float targetScale = DisasterIntensityCategory.clampScale(data.intensityScale());
            // Smooth 20 Hz tracking of organic server evolution (zero sudden fog/particle snaps)
            smoothedIntensityScale = Mth.lerp(0.10F, smoothedIntensityScale, targetScale);
        }
        if (smoothedIntensity <= 0.002F && targetIntensity <= 0.001F) {
            smoothedIntensity = 0.0F;
            smoothedIntensityScale = 1.0F;
            activeProfile = DisasterVisualProfile.NONE;
        }

        if (data != null && data.hasDisaster() && DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE) {
            localElapsedActiveTicks++;
        }

        // Phase-locked server/client gust modulation
        gustFactor = DisasterWaveMath.computeGustFactor(level.getGameTime());

        // Decay brief electrostatic / lightning & meteor impact flashes
        if (flashBrightness > 0.005F) {
            flashBrightness *= 0.74F;
        } else {
            flashBrightness = 0.0F;
        }
        if (impactFlashAlpha > 0.004F) {
            impactFlashAlpha *= 0.78F;
        } else {
            impactFlashAlpha = 0.0F;
        }

        // Sample roof/room shelter target at 4 Hz (zero alloc) and smooth shelterFactor at 20 Hz (no airlock stutter!)
        if ((tickCounter % 5) == 0) {
            updateShelterTarget(level, player);
        }
        shelterFactor = moveTowards(shelterFactor, targetShelterFactor, 0.045F);

        if (smoothedIntensity > 0.01F) {
            // Subtle ambient electrostatic shimmer in dust/acid/CME storms scaled by intensityScale
            if (activeProfile.hasElectrostaticFlashes()
                    && data != null
                    && DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE
                    && level.random.nextFloat() < 0.008F * smoothedIntensity * smoothedIntensityScale) {
                flashBrightness = Math.max(flashBrightness, 0.35F + level.random.nextFloat() * 0.35F);
            }

            // Smooth 20 Hz aerodynamic wind carry on local player (zero server packet rubberbanding!)
            applySmoothClientWindCarry(level, player, data);

            // Seismic P-wave -> S-wave camera vibration & gust micro-tremor
            DisasterCameraShake.tickDisasterShake(data, activeProfile, smoothedIntensity, smoothedIntensityScale, shelterFactor, gustFactor);

            // Spawn custom height-filtered weather/dust/ceiling/seismic particles
            DisasterParticleSpawner.tick(mc, level, player, data, activeProfile, smoothedIntensity, smoothedIntensityScale, shelterFactor);
        }

        DisasterCameraShake.clientTick();
        PlanetaryDisasterWorldRenderer.clientTick(level, player, data, activeProfile, smoothedIntensity, smoothedIntensityScale);
        ClientDisasterAudioController.clientTick(mc, data, activeProfile, smoothedIntensity, smoothedIntensityScale, shelterFactor, gustFactor);
    }

    private static void applySmoothClientWindCarry(
            @NotNull ClientLevel level,
            @NotNull LocalPlayer player,
            @Nullable DisasterSyncPayload data
    ) {
        if (data == null || !data.hasDisaster() || DisasterPhase.byId(data.phaseOrdinal()) != DisasterPhase.ACTIVE) {
            return;
        }
        if (activeProfile.audioKind() != DisasterVisualProfile.AudioLoopKind.DUST_WIND
                && activeProfile.audioKind() != DisasterVisualProfile.AudioLoopKind.CRYO_WIND) {
            return;
        }
        if (windStrength <= 0.05F || shelterFactor >= 0.72F) {
            return;
        }
        if (player.isSpectator() || player.getAbilities().flying || player.isPassenger() || player.onClimbable() || player.isInWater()) {
            return;
        }

        double dirX = Math.cos(windAngleRad);
        double dirZ = Math.sin(windAngleRad);
        boolean windbreak = hasClientUpwindWindbreak(level, player, dirX, dirZ);
        double onset = Mth.clamp(localElapsedActiveTicks / 60.0D, 0.0D, 1.0D);
        double forceFactor = Mth.clamp(windStrength / Math.max(0.45F, smoothedIntensityScale * 0.70F), 0.72D, 1.30D);
        double exposure = Mth.clamp(1.0D - shelterFactor, 0.0D, 1.0D) * smoothedIntensity * onset;
        double accel = DisasterWaveMath.computeWindCarryAccel(
                smoothedIntensityScale,
                gustFactor,
                player.isShiftKeyDown(),
                windbreak,
                player.onGround()
        ) * exposure * forceFactor;
        if (accel <= 1.0E-4D) {
            return;
        }

        double maxSpeed = DisasterWaveMath.computeWindMaxSpeed(smoothedIntensityScale);
        var vel = player.getDeltaMovement();
        double nx = Mth.clamp(vel.x + dirX * accel, -maxSpeed, maxSpeed);
        double nz = Mth.clamp(vel.z + dirZ * accel, -maxSpeed, maxSpeed);
        double ny = vel.y;

        // CAT IV aerodynamic flight & updraft turbulence: physically lifts & sweeps unbraced outdoor players!
        if (exposure > 0.45D && smoothedIntensityScale >= 1.32F) {
            float grav = GravityFieldLookup.getEffectiveGravity(level, player.getX(), player.getY(), player.getZ());
            double heightAboveGround = Math.max(0.0D, player.getY() - surfaceAnchorY);
            double lift = DisasterWaveMath.computeWindLift(
                    smoothedIntensityScale,
                    gustFactor,
                    player.isShiftKeyDown(),
                    windbreak,
                    player.onGround(),
                    heightAboveGround,
                    grav
            ) * exposure;
            if (lift > 1.0E-4D) {
                if (player.onGround()) {
                    ny = Math.max(ny, lift);
                } else {
                    ny = Mth.clamp(ny + lift, -0.45D, 0.48D);
                }
            }
        }
        player.setDeltaMovement(nx, ny, nz);
    }

    private static boolean hasClientUpwindWindbreak(@NotNull ClientLevel level, @NotNull LocalPlayer player, double dirX, double dirZ) {
        int feetY = Mth.floor(player.getY());
        int ux1 = Mth.floor(player.getX() - dirX * 1.15D);
        int uz1 = Mth.floor(player.getZ() - dirZ * 1.15D);
        int ux2 = Mth.floor(player.getX() - dirX * 2.15D);
        int uz2 = Mth.floor(player.getZ() - dirZ * 2.15D);
        SCRATCH_POS.set(ux1, feetY + 1, uz1);
        if (level.hasChunk(ux1 >> 4, uz1 >> 4) && level.getBlockState(SCRATCH_POS).canOcclude()) {
            return true;
        }
        SCRATCH_POS.set(ux2, feetY + 1, uz2);
        return level.hasChunk(ux2 >> 4, uz2 >> 4) && level.getBlockState(SCRATCH_POS).canOcclude();
    }

    private static void updateShelterTarget(@NotNull ClientLevel level, @NotNull LocalPlayer player) {
        int px = Mth.floor(player.getX());
        int py = Mth.floor(player.getEyeY());
        int pz = Mth.floor(player.getZ());

        if (level.hasChunk(px >> 4, pz >> 4)) {
            int surf = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz);
            if (surf > level.getMinBuildHeight()) {
                surfaceAnchorY = Mth.lerp(0.15D, surfaceAnchorY, (double) surf);
            }
        }

        // 1. Sealed pressurized room or pressurized vehicle/lander/cryo cabin
        RoomStateSyncPayload room = ClientRoomAtmosphereState.getActiveRoom(level.getGameTime());
        if (room != null) {
            AtmosphereState state = AtmosphereState.byOrdinal(room.stateOrdinal());
            if (state == AtmosphereState.SEALED || state == AtmosphereState.REPRESSURIZING) {
                targetShelterFactor = 1.0F;
                return;
            }
        }
        PlayerEnvironmentSyncPayload env = ClientEnvironmentState.getLatest();
        if (env != null && env.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHELTERED)) {
            targetShelterFactor = 1.0F;
            return;
        }

        // 2. Structural roof overhead using MOTION_BLOCKING heightmap (recognizes Glass & Vacuum Glass roofs!)
        boolean eyeUnderRoof = level.hasChunk(px >> 4, pz >> 4)
                && py < level.getHeight(Heightmap.Types.MOTION_BLOCKING, px, pz);
        if (eyeUnderRoof) {
            int covered = 1;
            for (int[] off : ROOF_SAMPLE_OFFSETS) {
                int ox = px + off[0];
                int oz = pz + off[1];
                if (level.hasChunk(ox >> 4, oz >> 4) && py < level.getHeight(Heightmap.Types.MOTION_BLOCKING, ox, oz)) {
                    covered++;
                }
            }
            targetShelterFactor = 0.58F + (covered / 5.0F) * 0.36F;
        } else {
            SCRATCH_POS.set(px, py, pz);
            targetShelterFactor = !level.canSeeSky(SCRATCH_POS) ? 0.65F : 0.0F;
        }
    }

    /**
     * Computes render-distance-independent Beer-Lambert physical optical visibility (in blocks)
     * across {@code CAT I..IV}: mild {@code CAT I} stays expansive (~105-120m), while brutal
     * {@code CAT IV} closes tightly to ~13-21m (breathing down to ~11-15m on peak gusts),
     * identically on 8ch, 16ch, and 32ch render distances. Indoors, visibility stays bounded so
     * looking through base windows still reveals the storm outside instead of magically clearing it.
     */
    public static float computeStormFogEndBlocks(@NotNull DisasterVisualProfile profile, float effectiveEnd, float shelter) {
        float norm = Mth.clamp((smoothedIntensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        float catIBase;
        float catIVBase;
        if (profile == DisasterVisualProfile.CRYO_WAVE) {
            catIBase = 118.0F;
            catIVBase = 17.0F;
        } else if (profile == DisasterVisualProfile.ACID_STORM) {
            catIBase = 102.0F;
            catIVBase = 14.5F;
        } else {
            catIBase = 108.0F;
            catIVBase = 15.5F;
        }
        // Exponential Beer-Lambert decay (optical depth tau scales steeply in CAT III-IV)
        float ratio = catIVBase / catIBase;
        float baseVis = catIBase * (float) Math.pow(ratio, Math.pow(norm, 1.05D));
        float gustBreath = Mth.clamp(1.16F - 0.22F * gustFactor, 0.80F, 1.14F);
        float outdoorEnd = Mth.clamp(baseVis * gustBreath, 11.5F, Math.min(138.0F, effectiveEnd * 0.94F));
        // Inside a sealed habitat/glass dome: keep interiors clear while preserving the raging storm outside windows!
        float indoorWindowEnd = Math.min(effectiveEnd, Math.max(outdoorEnd * 1.75F, 44.0F));
        return Mth.lerp(shelter, outdoorEnd, indoorWindowEnd);
    }

    /**
     * Computes physical storm fog start distance (in blocks). Outdoors in CAT IV it closes right to
     * the visor (~0.25-1.2m), while indoors it opens to ~16m so habitat interiors remain 100% crisp.
     */
    public static float computeStormFogStartBlocks(@NotNull DisasterVisualProfile profile, float effectiveEnd, float shelter) {
        float outdoorEnd = computeStormFogEndBlocks(profile, effectiveEnd, 0.0F);
        float norm = Mth.clamp((smoothedIntensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        float outdoorStart = Mth.clamp(outdoorEnd * Mth.lerp(norm, 0.09F, 0.025F), 0.25F, 10.0F);
        float indoorStart = Math.min(effectiveEnd * 0.45F, Math.max(12.0F, outdoorEnd * 0.65F));
        return Mth.lerp(shelter, outdoorStart, indoorStart);
    }

    private static float moveTowards(float cur, float target, float step) {
        if (Math.abs(target - cur) <= step) {
            return target;
        }
        return cur + Math.signum(target - cur) * step;
    }

    public static @Nullable DisasterSyncPayload getLatest() {
        return latest;
    }

    public static @NotNull DisasterVisualProfile getProfile() {
        return activeProfile;
    }

    public static float getSmoothedIntensity() {
        return smoothedIntensity;
    }

    public static float getSmoothedIntensityScale() {
        return smoothedIntensityScale;
    }

    public static float getShelterFactor() {
        return shelterFactor;
    }

    public static float getWindAngleRad() {
        return windAngleRad;
    }

    public static float getWindStrength() {
        return windStrength;
    }

    public static float getGustFactor() {
        return gustFactor;
    }

    public static float getWindVelX() {
        return Mth.cos(windAngleRad) * Math.max(0.28F, windStrength) * gustFactor;
    }

    public static float getWindVelZ() {
        return Mth.sin(windAngleRad) * Math.max(0.28F, windStrength) * gustFactor;
    }

    public static float getFlashBrightness() {
        return flashBrightness;
    }

    public static float getImpactFlashAlpha() {
        return impactFlashAlpha;
    }

    public static int getLocalElapsedActiveTicks() {
        return localElapsedActiveTicks;
    }

    public static double getSurfaceAnchorY() {
        return surfaceAnchorY;
    }

    public static void setLastFogColor(float r, float g, float b) {
        lastFogR = r;
        lastFogG = g;
        lastFogB = b;
    }

    public static float getLastFogR() {
        return lastFogR;
    }

    public static float getLastFogG() {
        return lastFogG;
    }

    public static float getLastFogB() {
        return lastFogB;
    }

    public static void setLastDayLight(float dayLight) {
        lastDayLight = Mth.clamp(dayLight, 0.18F, 1.0F);
    }

    public static float getLastDayLight() {
        return lastDayLight;
    }
}
