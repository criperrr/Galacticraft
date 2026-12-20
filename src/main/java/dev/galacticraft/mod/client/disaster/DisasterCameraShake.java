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

import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Pure rotational GDC Trauma-squared camera vibration controller injected at {@code CameraMixin#setup}.
 * <p>
 * Never mutates player aim ({@code player.setXRot/setYRot}), never calls {@code Camera#move} (zero
 * wall-clipping), respects {@code options.screenEffectScale()}, and models authentic Apollo/InSight
 * P-wave precursor + rolling S-wave seismic pulses.
 */
@Environment(EnvType.CLIENT)
public final class DisasterCameraShake {
    private static final float MAX_YAW_DEG = 2.6F;
    private static final float MAX_PITCH_DEG = 2.1F;

    private static float impulseTrauma = 0.0F;
    private static float sustainedTrauma = 0.0F;
    private static float tickTime = 0.0F;

    private DisasterCameraShake() {
    }

    public static void reset() {
        impulseTrauma = 0.0F;
        sustainedTrauma = 0.0F;
        tickTime = 0.0F;
    }

    public static void addTrauma(float amount) {
        if (amount > 0.0F) {
            impulseTrauma = Mth.clamp(impulseTrauma + amount, 0.0F, 1.0F);
        }
    }

    public static void addImpulseAt(
            double sx, double sy, double sz,
            double cx, double cy, double cz,
            float maxTrauma,
            double maxDistance
    ) {
        double dist = Math.sqrt((sx - cx) * (sx - cx) + (sy - cy) * (sy - cy) + (sz - cz) * (sz - cz));
        if (dist >= maxDistance) {
            return;
        }
        float falloff = (float) (1.0D - dist / maxDistance);
        addTrauma(maxTrauma * falloff * falloff);
    }

    /**
     * Computes realistic Apollo PSE / InSight SEIS seismic wave amplitude in {@code [0.0, 1.0]}:
     * brief sharp P-wave arrival followed by spaced rolling S-wave pulses (natural tension &amp; relief).
     */
    public static float computeSeismicWaveEnvelope(int elapsedActiveTicks, float baseShakeIntensity) {
        if (baseShakeIntensity <= 0.01F || elapsedActiveTicks < 0) {
            return 0.0F;
        }
        // P-wave: first 3 seconds (0..60t) crisp compressional arrival
        if (elapsedActiveTicks < 60) {
            float t = elapsedActiveTicks / 60.0F;
            return Mth.clamp(baseShakeIntensity * (0.28F + 0.34F * Mth.sin(t * Mth.PI)), 0.0F, 0.85F);
        }
        // S-wave: rolling 8.5s seismic swells with low floor between pulses so it feels geological, not jittery
        float cycleSec = (elapsedActiveTicks - 60) * 0.05F;
        float swell = 0.5F + 0.5F * Mth.sin(cycleSec * 0.74F);
        float pulse = swell * swell * swell; // Sharp rolling crest, calm trough
        return Mth.clamp(baseShakeIntensity * (0.14F + 0.62F * pulse), 0.0F, 0.85F);
    }

    public static void tickDisasterShake(
            @Nullable DisasterSyncPayload data,
            @NotNull DisasterVisualProfile profile,
            float smoothedIntensity,
            float shelterFactor,
            float gustFactor
    ) {
        float targetSustained = 0.0F;
        if (data != null && data.hasDisaster() && DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE) {
            if (data.shakeIntensity() > 0.01F) {
                targetSustained = computeSeismicWaveEnvelope(data.elapsedActiveTicks(), data.shakeIntensity()) * smoothedIntensity;
            } else if (shelterFactor < 0.75F && gustFactor > 1.15F
                    && (profile.audioKind() == DisasterVisualProfile.AudioLoopKind.DUST_WIND
                    || profile.audioKind() == DisasterVisualProfile.AudioLoopKind.CRYO_WIND)) {
                // Subtle tactile buffeting only during outdoor peak gusts
                targetSustained = (gustFactor - 1.15F) * 0.45F * smoothedIntensity * (1.0F - shelterFactor);
            }
        }
        sustainedTrauma = Mth.lerp(0.18F, sustainedTrauma, Mth.clamp(targetSustained, 0.0F, 0.85F));
    }

    public static void clientTick() {
        tickTime += 1.0F;
        if (impulseTrauma > 0.001F) {
            impulseTrauma = Math.max(0.0F, impulseTrauma - 0.065F);
        } else {
            impulseTrauma = 0.0F;
        }
        if (sustainedTrauma < 0.001F) {
            sustainedTrauma = 0.0F;
        }
    }

    public static boolean hasActiveShake() {
        return Math.max(impulseTrauma, sustainedTrauma) > 0.005F;
    }

    private static float effectiveShake() {
        float trauma = Mth.clamp(Math.max(impulseTrauma, sustainedTrauma), 0.0F, 1.0F);
        float scale = Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        return trauma * trauma * scale;
    }

    public static float getYawOffset(float partialTicks) {
        float s = effectiveShake();
        if (s <= 0.0001F) {
            return 0.0F;
        }
        float t = (tickTime + partialTicks) * 0.85F;
        float wave = 0.62F * Mth.sin(t * 2.17F) + 0.38F * Mth.cos(t * 3.73F + 1.1F);
        return wave * MAX_YAW_DEG * s;
    }

    public static float getPitchOffset(float partialTicks) {
        float s = effectiveShake();
        if (s <= 0.0001F) {
            return 0.0F;
        }
        float t = (tickTime + partialTicks) * 0.85F;
        float wave = 0.58F * Mth.cos(t * 2.63F + 0.4F) + 0.42F * Mth.sin(t * 4.19F + 2.3F);
        return wave * MAX_PITCH_DEG * s;
    }
}
