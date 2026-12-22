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

package dev.galacticraft.mod.client.sounds;

import dev.galacticraft.mod.client.disaster.DisasterVisualProfile;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Client planetary disaster audio controller using {@link DiegeticSuitSound} implementations
 * so {@code SoundEngineMixin} never inverts outdoor/indoor attenuation on Mars or silences
 * ground/hull-conducted seismic &amp; CME helmet-radio audio in vacuum.
 */
@Environment(EnvType.CLIENT)
public final class ClientDisasterAudioController {
    private static @Nullable DisasterLoopSound activeLoop;
    private static DisasterVisualProfile.AudioLoopKind activeKind = DisasterVisualProfile.AudioLoopKind.NONE;

    private ClientDisasterAudioController() {
    }

    public static void reset() {
        stopActiveLoop();
    }

    private static void stopActiveLoop() {
        if (activeLoop != null) {
            activeLoop.forceStop();
            Minecraft mc = Minecraft.getInstance();
            if (mc.getSoundManager() != null) {
                mc.getSoundManager().stop(activeLoop);
            }
            activeLoop = null;
        }
        activeKind = DisasterVisualProfile.AudioLoopKind.NONE;
    }

    public static void playWarningSiren() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(new OneShotDisasterSound(GCSounds.DISASTER_WARNING_SIREN, 0.55F, 1.0F));
        }
    }

    public static void playDeflectorBeam(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSoundManager() == null) {
            return;
        }
        double dist = mc.player.distanceToSqr(x, y, z);
        if (dist > 144.0D * 144.0D) {
            return;
        }
        float atten = (float) Mth.clamp(1.0D - Math.sqrt(dist) / 144.0D, 0.12D, 1.0D);
        mc.getSoundManager().play(new OneShotDisasterSound(GCSounds.DISASTER_DEFLECTOR_BEAM, 0.72F * atten, 1.0F));
    }

    public static void playImpactThud(double x, double y, double z, float scale) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSoundManager() == null) {
            return;
        }
        double maxAudioDist = 148.0D + scale * 16.0D; // Up to ~260m for giant size-7 meteors!
        double dist = mc.player.distanceToSqr(x, y, z);
        if (dist > maxAudioDist * maxAudioDist) {
            return;
        }
        float atten = (float) Mth.clamp(1.0D - Math.sqrt(dist) / maxAudioDist, 0.14D, 1.0D);
        float vol = Mth.clamp((0.55F + scale * 0.09F) * atten, 0.12F, 0.98F);
        float pitch = Mth.clamp(1.08F - scale * 0.075F, 0.55F, 1.12F);
        mc.getSoundManager().play(new OneShotDisasterSound(GCSounds.DISASTER_IMPACT_THUD, vol, pitch));
    }

    public static void playEmArc(double x, double y, double z, float scale) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSoundManager() == null) {
            return;
        }
        double dist = mc.player.distanceToSqr(x, y, z);
        if (dist > 110.0D * 110.0D) {
            return;
        }
        float atten = (float) Mth.clamp(1.0D - Math.sqrt(dist) / 110.0D, 0.12D, 1.0D);
        float vol = Mth.clamp(0.52F * Mth.clamp(scale, 0.6F, 1.5F) * atten, 0.08F, 0.85F);
        float pitch = 0.88F + (mc.level != null ? mc.level.random.nextFloat() * 0.24F : 0.12F);
        mc.getSoundManager().play(new OneShotDisasterSound(GCSounds.DISASTER_EM_ARC, vol, pitch));
    }

    public static void playDistantThunder(double x, double y, double z, float scale) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSoundManager() == null) {
            return;
        }
        double dist = mc.player.distanceToSqr(x, y, z);
        if (dist > 160.0D * 160.0D) {
            return;
        }
        float atten = (float) Mth.clamp(1.0D - Math.sqrt(dist) / 160.0D, 0.18D, 1.0D);
        float vol = Mth.clamp(0.60F * Mth.clamp(scale, 0.7F, 1.5F) * atten, 0.14F, 0.92F);
        float pitch = 0.78F + (mc.level != null ? mc.level.random.nextFloat() * 0.18F : 0.08F);
        mc.getSoundManager().play(new OneShotDisasterSound(GCSounds.DISASTER_DISTANT_THUNDER, vol, pitch));
    }

    public static void clientTick(
            @NotNull Minecraft mc,
            @Nullable DisasterSyncPayload data,
            @NotNull DisasterVisualProfile profile,
            float intensity,
            float intensityScale,
            float shelterFactor,
            float gustFactor
    ) {
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused() || intensity <= 0.015F || profile.audioKind() == DisasterVisualProfile.AudioLoopKind.NONE) {
            stopActiveLoop();
            return;
        }

        DisasterVisualProfile.AudioLoopKind desiredKind = profile.audioKind();
        boolean isActive = data != null && data.hasDisaster()
                && dev.galacticraft.api.disaster.DisasterPhase.byId(data.phaseOrdinal()) == dev.galacticraft.api.disaster.DisasterPhase.ACTIVE;
        // Never drone earthquake rumble or acid sizzle during WARNING before arrival!
        if (!isActive && (desiredKind == DisasterVisualProfile.AudioLoopKind.QUAKE_RUMBLE
                || desiredKind == DisasterVisualProfile.AudioLoopKind.ACID_SIZZLE)) {
            stopActiveLoop();
            return;
        }

        if (activeLoop == null || activeKind != desiredKind || !mc.getSoundManager().isActive(activeLoop)) {
            stopActiveLoop();
            SoundEvent sound = soundForKind(desiredKind);
            if (sound == null) {
                return;
            }
            activeKind = desiredKind;
            activeLoop = new DisasterLoopSound(sound, player);
            mc.getSoundManager().play(activeLoop);
        }

        // Explicit acoustic curve:
        // - Atmospheric wind/acid sounds muffle smoothly to 22% volume & lower pitch inside sealed habitats
        // - Structural/EM sounds (quake, CME radio hum) conduct through boots/hull/helmet even in vacuum
        float shelterGain = profile.audioStructuralConduction()
                ? Mth.lerp(shelterFactor, 1.0F, 0.68F)
                : Mth.lerp(shelterFactor, 1.0F, 0.22F);

        float baseGain = switch (desiredKind) {
            case DUST_WIND -> 0.72F;
            case CRYO_WIND -> 0.66F;
            case QUAKE_RUMBLE -> 0.84F;
            case CME_HUM -> 0.54F;
            case ACID_SIZZLE -> 0.68F;
            default -> 0.0F;
        };

        float norm = Mth.clamp((intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        // Wide dynamic range: CAT I soft whisper (~0.34x) -> CAT IV roaring superstorm (~1.24x) with gust headroom
        float catGain = Mth.lerp((float) Math.pow(norm, 1.25D), 0.34F, 1.24F);
        float targetVol;
        float targetPitch;
        if (desiredKind == DisasterVisualProfile.AudioLoopKind.QUAKE_RUMBLE) {
            // Phase-lock earthquake audio directly to the seismic P/S-wave envelope (never wind gusts!)
            float seismic = dev.galacticraft.mod.disaster.DisasterWaveMath.computeSeismicWaveEnvelope(
                    dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.getLocalElapsedActiveTicks(),
                    data != null ? data.shakeIntensity() : 0.8F
            );
            float waveMod = 0.25F + 0.90F * seismic;
            targetVol = Mth.clamp(baseGain * catGain * intensity * shelterGain * waveMod, 0.01F, 0.98F);
            // Deeper sub-bass rumble as earthquake escalates from CAT I -> CAT IV
            targetPitch = Mth.clamp(Mth.lerp(norm, 0.96F, 0.70F) + seismic * 0.08F, 0.64F, 1.06F);
        } else {
            float gustMod = desiredKind == DisasterVisualProfile.AudioLoopKind.CME_HUM
                    ? (0.88F + 0.22F * Mth.sin((mc.level != null ? mc.level.getGameTime() : 0L) * 0.08F))
                    : Mth.clamp(gustFactor, 0.70F, 1.32F);
            targetVol = Mth.clamp(baseGain * catGain * intensity * shelterGain * gustMod, 0.01F, 0.98F);
            targetPitch = profile.audioStructuralConduction()
                    ? Mth.clamp(0.84F + intensity * 0.14F + norm * 0.16F, 0.74F, 1.22F)
                    : Mth.clamp(Mth.lerp(shelterFactor, 0.86F + (gustFactor - 1.0F) * 0.30F + norm * 0.18F, 0.70F), 0.62F, 1.36F);
        }
        activeLoop.updateTargets(targetVol, targetPitch);
    }

    private static @Nullable SoundEvent soundForKind(@NotNull DisasterVisualProfile.AudioLoopKind kind) {
        return switch (kind) {
            case DUST_WIND -> GCSounds.DISASTER_DUST_WIND;
            case CRYO_WIND -> GCSounds.DISASTER_CRYO_WIND;
            case QUAKE_RUMBLE -> GCSounds.DISASTER_QUAKE_RUMBLE;
            case CME_HUM -> GCSounds.DISASTER_CME_HUM;
            case ACID_SIZZLE -> GCSounds.DISASTER_ACID_SIZZLE;
            case NONE -> null;
        };
    }

    private static final class DisasterLoopSound extends AbstractTickableSoundInstance implements DiegeticSuitSound {
        private final LocalPlayer player;
        private float targetVol = 0.01F;
        private float targetPitch = 1.0F;

        DisasterLoopSound(@NotNull SoundEvent event, @NotNull LocalPlayer player) {
            super(event, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            this.player = player;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.01F;
            this.pitch = 1.0F;
        }

        void updateTargets(float vol, float pitch) {
            this.targetVol = vol;
            this.targetPitch = pitch;
        }

        void forceStop() {
            this.stop();
        }

        @Override
        public void tick() {
            if (!this.player.isAlive() || this.player.isRemoved()) {
                this.stop();
                return;
            }
            this.volume = Mth.lerp(0.18F, this.volume, this.targetVol);
            this.pitch = Mth.lerp(0.18F, this.pitch, this.targetPitch);
        }
    }

    private static final class OneShotDisasterSound extends SimpleSoundInstance implements DiegeticSuitSound {
        OneShotDisasterSound(@NotNull SoundEvent event, float volume, float pitch) {
            super(
                    event.getLocation(),
                    SoundSource.WEATHER,
                    volume,
                    pitch,
                    SoundInstance.createUnseededRandom(),
                    false,
                    0,
                    Attenuation.NONE,
                    0.0D, 0.0D, 0.0D,
                    true
            );
        }
    }
}
