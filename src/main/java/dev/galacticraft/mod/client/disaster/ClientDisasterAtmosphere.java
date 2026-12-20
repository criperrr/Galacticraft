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
import dev.galacticraft.mod.client.environment.ClientEnvironmentState;
import dev.galacticraft.mod.client.environment.ClientRoomAtmosphereState;
import dev.galacticraft.mod.client.sounds.ClientDisasterAudioController;
import dev.galacticraft.mod.network.s2c.DisasterEventVfxPayload;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import dev.galacticraft.mod.network.s2c.RoomStateSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Authoritative client-side planetary disaster atmosphere coordinator driving smooth intensity
 * transitions, synchronized wind &amp; gust modulation, shelter/indoor occlusion, and electrostatic flashes.
 */
@Environment(EnvType.CLIENT)
public final class ClientDisasterAtmosphere {
    private static final BlockPos.MutableBlockPos SCRATCH_POS = new BlockPos.MutableBlockPos();

    private static @Nullable DisasterSyncPayload latest;
    private static DisasterVisualProfile activeProfile = DisasterVisualProfile.NONE;
    private static DisasterPhase lastPhase = DisasterPhase.NONE;

    private static float smoothedIntensity = 0.0F;
    private static float shelterFactor = 0.0F;
    private static float targetShelterFactor = 0.0F;
    private static float windAngleRad = 0.0F;
    private static float windStrength = 0.0F;
    private static float gustFactor = 1.0F;
    private static float flashBrightness = 0.0F;
    private static double surfaceAnchorY = 72.0D;
    private static int tickCounter = 0;

    private ClientDisasterAtmosphere() {
    }

    public static void onSync(@NotNull DisasterSyncPayload payload) {
        DisasterPhase incomingPhase = payload.hasDisaster()
                ? DisasterPhase.byId(payload.phaseOrdinal())
                : DisasterPhase.NONE;

        if (incomingPhase == DisasterPhase.WARNING && lastPhase != DisasterPhase.WARNING) {
            ClientDisasterAudioController.playWarningSiren();
        }
        lastPhase = incomingPhase;

        if (payload.hasDisaster()) {
            latest = payload;
            activeProfile = DisasterVisualProfile.resolve(payload.disasterId(), payload.skyEffectId());
            windAngleRad = payload.windAngleRad();
            windStrength = payload.windStrength();
        } else {
            latest = null;
        }
    }

    public static void onEventVfx(@NotNull DisasterEventVfxPayload payload) {
        PlanetaryDisasterWorldRenderer.onEventVfx(payload);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (payload.eventKind() == DisasterEventVfxPayload.KIND_METEOR_SHOCKWAVE) {
                DisasterCameraShake.addImpulseAt(
                        payload.x1(), payload.y1(), payload.z1(),
                        mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(),
                        Mth.clamp(0.42F + payload.scale() * 0.14F, 0.45F, 0.95F),
                        84.0D
                );
                ClientDisasterAudioController.playImpactThud(payload.x1(), payload.y1(), payload.z1(), payload.scale());
            } else if (payload.eventKind() == DisasterEventVfxPayload.KIND_DEFLECTOR_BEAM) {
                DisasterCameraShake.addImpulseAt(
                        payload.x2(), payload.y2(), payload.z2(),
                        mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(),
                        0.28F,
                        48.0D
                );
                ClientDisasterAudioController.playDeflectorBeam(payload.x1(), payload.y1(), payload.z1());
            } else if (payload.eventKind() == DisasterEventVfxPayload.KIND_EM_ARC) {
                DisasterCameraShake.addImpulseAt(
                        payload.x1(), payload.y1(), payload.z1(),
                        mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(),
                        0.18F,
                        24.0D
                );
            }
        }
    }

    public static void reset() {
        latest = null;
        activeProfile = DisasterVisualProfile.NONE;
        lastPhase = DisasterPhase.NONE;
        smoothedIntensity = 0.0F;
        shelterFactor = 0.0F;
        targetShelterFactor = 0.0F;
        windAngleRad = 0.0F;
        windStrength = 0.0F;
        gustFactor = 1.0F;
        flashBrightness = 0.0F;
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
        smoothedIntensity = moveTowards(smoothedIntensity, targetIntensity, targetIntensity > smoothedIntensity ? 0.025F : 0.032F);
        if (smoothedIntensity <= 0.002F && targetIntensity <= 0.001F) {
            smoothedIntensity = 0.0F;
            activeProfile = DisasterVisualProfile.NONE;
        }

        // Smooth gust modulation (two incommensurate waves for natural non-repeating wind surges)
        double tSec = (level.getGameTime() % 72_000L) * 0.05D;
        gustFactor = (float) (1.0D + 0.28D * Math.sin(tSec * 0.55D) + 0.16D * Math.cos(tSec * 1.31D + 0.9D));

        // Decay brief electrostatic / lightning sheet flashes
        if (flashBrightness > 0.005F) {
            flashBrightness *= 0.72F;
        } else {
            flashBrightness = 0.0F;
        }

        // Update shelter factor & surface anchor at 4 Hz (zero allocations)
        if ((tickCounter % 5) == 0) {
            updateShelterFactor(level, player);
        }

        if (smoothedIntensity > 0.01F) {
            // Occasional subtle electrostatic flash in dust/acid/CME storms
            if (activeProfile.hasElectrostaticFlashes()
                    && data != null
                    && DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE
                    && level.random.nextFloat() < 0.008F * smoothedIntensity) {
                flashBrightness = 0.45F + level.random.nextFloat() * 0.40F;
            }

            // Seismic P-wave -> S-wave camera vibration & gust micro-tremor
            DisasterCameraShake.tickDisasterShake(data, activeProfile, smoothedIntensity, shelterFactor, gustFactor);

            // Spawn custom height-filtered weather/dust/ceiling particles
            DisasterParticleSpawner.tick(mc, level, player, data, activeProfile, smoothedIntensity, shelterFactor);
        }

        DisasterCameraShake.clientTick();
        PlanetaryDisasterWorldRenderer.clientTick(level, player, data, activeProfile, smoothedIntensity);
        ClientDisasterAudioController.clientTick(mc, data, activeProfile, smoothedIntensity, shelterFactor, gustFactor);
    }

    private static void updateShelterFactor(@NotNull ClientLevel level, @NotNull LocalPlayer player) {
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
                shelterFactor = moveTowards(shelterFactor, targetShelterFactor, 0.22F);
                return;
            }
        }
        PlayerEnvironmentSyncPayload env = ClientEnvironmentState.getLatest();
        if (env != null && env.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHELTERED)) {
            targetShelterFactor = 1.0F;
            shelterFactor = moveTowards(shelterFactor, targetShelterFactor, 0.22F);
            return;
        }

        // 2. Structural roof overhead (checks eye column + 4 surrounding columns +/- 2 blocks)
        SCRATCH_POS.set(px, py, pz);
        if (!level.canSeeSky(SCRATCH_POS)) {
            int covered = 1;
            int[][] offsets = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
            for (int[] off : offsets) {
                SCRATCH_POS.set(px + off[0], py, pz + off[1]);
                if (!level.canSeeSky(SCRATCH_POS)) {
                    covered++;
                }
            }
            targetShelterFactor = 0.55F + (covered / 5.0F) * 0.37F;
        } else {
            targetShelterFactor = 0.0F;
        }
        shelterFactor = moveTowards(shelterFactor, targetShelterFactor, 0.18F);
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
        return Mth.cos(windAngleRad) * Math.max(0.25F, windStrength) * gustFactor;
    }

    public static float getWindVelZ() {
        return Mth.sin(windAngleRad) * Math.max(0.25F, windStrength) * gustFactor;
    }

    public static float getFlashBrightness() {
        return flashBrightness;
    }

    public static double getSurfaceAnchorY() {
        return surfaceAnchorY;
    }
}
