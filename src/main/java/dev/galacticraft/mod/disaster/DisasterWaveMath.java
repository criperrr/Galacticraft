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

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

/**
 * Pure, server-safe planetary disaster physics &amp; wave mathematics shared by both the server
 * simulation and client rendering/audio/camera systems so S-wave pulses, wind gusts, and meteor
 * blast-resistance attenuation remain strictly phase-locked across dedicated servers and clients.
 */
public final class DisasterWaveMath {
    private DisasterWaveMath() {
    }

    /**
     * Computes realistic Apollo PSE / InSight SEIS seismic wave amplitude in {@code [0.0, 1.0]}:
     * brief sharp P-wave arrival (0..60t) followed by rolling S-wave swells.
     */
    public static float computeSeismicWaveEnvelope(int elapsedActiveTicks, float baseShakeIntensity) {
        if (baseShakeIntensity <= 0.01F || elapsedActiveTicks < 0) {
            return 0.0F;
        }
        if (elapsedActiveTicks < 60) {
            float t = elapsedActiveTicks / 60.0F;
            return Mth.clamp(baseShakeIntensity * (0.28F + 0.36F * Mth.sin(t * Mth.PI)), 0.0F, 0.95F);
        }
        float cycleSec = (elapsedActiveTicks - 60) * 0.05F;
        float swell = 0.5F + 0.5F * Mth.sin(cycleSec * 0.74F);
        float pulse = swell * swell * swell;
        return Mth.clamp(baseShakeIntensity * (0.14F + 0.70F * pulse), 0.0F, 0.95F);
    }

    /**
     * Smooth non-repeating gust multiplier in {@code [0.56, 1.44]} driven by world gameTime.
     */
    public static float computeGustFactor(long gameTime) {
        double tSec = (Math.floorMod(gameTime, 72_000L)) * 0.05D;
        return (float) (1.0D + 0.28D * Math.sin(tSec * 0.55D) + 0.16D * Math.cos(tSec * 1.31D + 0.9D));
    }

    /**
     * Smooth per-tick (20 Hz) horizontal aerodynamic wind acceleration shared by client prediction
     * and server entity drag. Overcomes vanilla ground friction smoothly in CAT III..IV gusts so
     * strong storms physically slide and carry unbraced players downwind with zero rubberbanding.
     */
    public static double computeWindCarryAccel(
            float intensityScale,
            float gustFactor,
            boolean crouched,
            boolean windbreak,
            boolean onGround
    ) {
        DisasterIntensityCategory cat = DisasterIntensityCategory.fromScale(intensityScale);
        double base = switch (cat) {
            case CAT_IV -> 0.088D;
            case CAT_III -> 0.056D;
            case CAT_II -> 0.028D;
            case CAT_I -> 0.011D;
        };
        // Non-linear gust surge: lull is calmer, peak gust sweeps hard
        double gustBoost = Math.pow(Mth.clamp(gustFactor, 0.55F, 1.45F), 1.35D);
        double accel = base * gustBoost;
        if (crouched) {
            accel *= 0.35D;
        }
        if (windbreak) {
            accel *= 0.22D;
        }
        if (!onGround) {
            accel *= 0.46D;
        }
        return Mth.clamp(accel, 0.0D, 0.135D);
    }

    /**
     * Maximum safe horizontal wind-carried velocity per tick for {@code CAT I..IV}.
     */
    public static double computeWindMaxSpeed(float intensityScale) {
        return switch (DisasterIntensityCategory.fromScale(intensityScale)) {
            case CAT_IV -> 0.58D;
            case CAT_III -> 0.46D;
            case CAT_II -> 0.34D;
            case CAT_I -> 0.22D;
        };
    }

    /**
     * Horizontal crater radius in blocks for meteor size class {@code 1..7}.
     * Size 1 -> R=2 (4m), Size 3 -> R=4 (8m), Size 5 -> R=6 (12m), Size 7 -> R=8 (16m).
     */
    public static int computeMeteorCraterRadius(int size) {
        return Mth.clamp(1 + size, 2, 8);
    }

    /**
     * Maximum parabolic bowl depth in blocks for meteor size class {@code 1..7}.
     */
    public static int computeMeteorCraterDepth(int size) {
        int radius = computeMeteorCraterRadius(size);
        return Mth.clamp(Math.round(radius * 0.52F), 1, 5);
    }

    /**
     * Central kinetic shockwave penetration pressure {@code P0} calibrated against MC/GC5 block blast
     * resistances (Turf/Dirt=0.5, Wood=2.0, MoonRock/MarsStone/Stone/Iron=6.0, VacuumGlass=8.0,
     * StrongVacuumGlass=15.0, Obsidian=1200.0).
     */
    public static float computeMeteorPeakPressure(int size) {
        return switch (Mth.clamp(size, 1, 7)) {
            case 1 -> 3.2F;
            case 2 -> 7.5F;
            case 3 -> 11.0F;
            case 4 -> 15.0F;
            case 5 -> 20.0F;
            case 6 -> 28.0F;
            default -> 42.0F;
        };
    }

    /**
     * Local shockwave pressure at normalized radial distance {@code u} in {@code [0.0, 1.0]} with
     * deterministic geological jitter in {@code [0.90, 1.10]}.
     */
    public static float computeMeteorLocalPressure(int size, float normalizedDist, float jitter01) {
        float u = Mth.clamp(normalizedDist, 0.0F, 1.0F);
        float p0 = computeMeteorPeakPressure(size);
        float radialDecay = Math.max(0.08F, 1.0F - 0.88F * u * u);
        float noise = 0.90F + 0.20F * Mth.clamp(jitter01, 0.0F, 1.0F);
        return p0 * radialDecay * noise;
    }

    /**
     * Power-law meteor size class selector ({@code 1..7}) conditioned by the disaster's
     * {@code intensityScale} category ({@code CAT I..IV}) and capped by {@code maxSizeHint}.
     */
    public static int rollMeteorSize(@NotNull RandomSource rng, float intensityScale, int maxSizeHint) {
        DisasterIntensityCategory cat = DisasterIntensityCategory.fromScale(intensityScale);
        float r = rng.nextFloat();
        int rolled = switch (cat) {
            case CAT_I -> {
                if (r < 0.45F) yield 1;
                if (r < 0.85F) yield 2;
                yield 3;
            }
            case CAT_II -> {
                if (r < 0.20F) yield 1;
                if (r < 0.55F) yield 2;
                if (r < 0.86F) yield 3;
                yield 4;
            }
            case CAT_III -> {
                if (r < 0.22F) yield 2;
                if (r < 0.56F) yield 3;
                if (r < 0.84F) yield 4;
                yield 5;
            }
            case CAT_IV -> {
                if (r < 0.14F) yield 2;
                if (r < 0.38F) yield 3;
                if (r < 0.65F) yield 4;
                if (r < 0.84F) yield 5;
                if (r < 0.95F) yield 6;
                yield 7;
            }
        };
        int cap = Mth.clamp(Math.max(maxSizeHint, cat == DisasterIntensityCategory.CAT_IV ? 7 : 5), 1, 7);
        return Mth.clamp(rolled, 1, cap);
    }
}
