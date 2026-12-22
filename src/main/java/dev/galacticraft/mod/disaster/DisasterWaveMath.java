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
     * Computes realistic Apollo PSE / InSight SEIS seismic wave amplitude in {@code [0.0, 0.98]}:
     * brief sharp P-wave arrival (0..60t) followed by multi-harmonic S-wave / surface-wave packets
     * that scale smoothly from mild {@code CAT I} tremors to violent {@code CAT IV} mainshocks
     * without flat-top clipping.
     */
    public static float computeSeismicWaveEnvelope(int elapsedActiveTicks, float baseShakeIntensity) {
        if (baseShakeIntensity <= 0.01F || elapsedActiveTicks < 0) {
            return 0.0F;
        }
        // Unclipped non-linear peak mapping: CAT I (~0.60) -> 0.36, CAT II (~1.00) -> 0.58,
        // CAT III (~1.25) -> 0.78, CAT IV (~1.65) -> 0.98 (trauma^2: 0.13 -> 0.34 -> 0.61 -> 0.96)
        float norm = Mth.clamp((baseShakeIntensity - 0.45F) / 1.20F, 0.0F, 1.0F);
        float peakAmp = Mth.lerp((float) Math.pow(norm, 1.08D), 0.30F, 0.98F);
        if (elapsedActiveTicks < 60) {
            float t = elapsedActiveTicks / 60.0F;
            return Mth.clamp(peakAmp * (0.26F + 0.38F * Mth.sin(t * Mth.PI)), 0.0F, 0.98F);
        }
        float cycleSec = (elapsedActiveTicks - 60) * 0.05F;
        // Dual-harmonic non-metronomic wave packet envelope
        float h1 = 0.5F + 0.5F * Mth.sin(cycleSec * 0.74F);
        float h2 = 0.5F + 0.5F * Mth.sin(cycleSec * 1.63F + 1.2F);
        float packet = 0.65F * h1 + 0.35F * h2;
        float pulse = packet * packet * (0.45F + 0.55F * packet);
        return Mth.clamp(peakAmp * (0.14F + 0.86F * pulse), 0.0F, 0.98F);
    }

    /**
     * Smooth non-repeating gust multiplier in {@code [0.56, 1.44]} driven by world gameTime.
     */
    public static float computeGustFactor(long gameTime) {
        double tSec = (Math.floorMod(gameTime, 72_000L)) * 0.05D;
        return (float) (1.0D + 0.28D * Math.sin(tSec * 0.55D) + 0.16D * Math.cos(tSec * 1.31D + 0.9D));
    }

    /**
     * Smooth continuous per-tick (20 Hz) horizontal aerodynamic wind acceleration shared by client
     * prediction and server entity drag. Uses a steep continuous power curve across
     * {@code intensityScale} ({@code 0.55..1.65}) so CAT I is a breeze, CAT III strongly carries
     * unbraced players downwind, and CAT IV sweeps them violently through the air.
     */
    public static double computeWindCarryAccel(
            float intensityScale,
            float gustFactor,
            boolean crouched,
            boolean windbreak,
            boolean onGround
    ) {
        float norm = Mth.clamp((intensityScale - DisasterIntensityCategory.MIN_SCALE) / 1.10F, 0.0F, 1.0F);
        // Continuous aerodynamic drag: CAT I ~0.012, CAT II ~0.044, CAT III ~0.105, CAT IV ~0.215
        double base = 0.010D + 0.205D * Math.pow(norm, 1.85D);
        // Non-linear gust surge: lull is calmer, peak gust sweeps hard
        double gustBoost = Math.pow(Mth.clamp(gustFactor, 0.55F, 1.45F), 1.35D);
        double accel = base * gustBoost;
        if (crouched) {
            accel *= 0.28D;
        }
        if (windbreak) {
            accel *= 0.16D;
        }
        if (!onGround) {
            // Keep strong horizontal wind carry while airborne in CAT III-IV so players truly fly downwind!
            double airRetention = Mth.lerp(norm, 0.45F, 0.84F);
            accel *= airRetention;
        }
        return Mth.clamp(accel, 0.0D, 0.30D);
    }

    /**
     * Continuous maximum safe horizontal wind-carried velocity per tick across {@code CAT I..IV}.
     */
    public static double computeWindMaxSpeed(float intensityScale) {
        float norm = Mth.clamp((intensityScale - DisasterIntensityCategory.MIN_SCALE) / 1.10F, 0.0F, 1.0F);
        return Mth.lerp((float) Math.pow(norm, 1.15D), 0.24F, 1.15F);
    }

    /**
     * Computes vertical aerodynamic lift impulse/acceleration in severe {@code CAT IV} superstorms
     * ({@code intensityScale >= 1.32}) so unbraced outdoor players and entities are physically lifted
     * and carried airborne across the landscape while staying safely below an altitude ceiling above
     * local terrain (never launching players to space).
     *
     * @param heightAboveSurface player height in blocks above local ground surface
     * @param effectiveGravity   local planetary gravity multiplier ({@code 1.0} Earth, {@code 0.38} Mars)
     * @return vertical velocity boost ({@code 0.0} when braced, sheltered, below CAT IV, or above ceiling)
     */
    public static double computeWindLift(
            float intensityScale,
            float gustFactor,
            boolean crouched,
            boolean windbreak,
            boolean onGround,
            double heightAboveSurface,
            float effectiveGravity
    ) {
        if (crouched || windbreak || intensityScale < 1.32F) {
            return 0.0D;
        }
        // Smooth ramp from 1.32 (upper CAT III threshold) -> 1.65 (peak CAT IV)
        float cat4Factor = Mth.clamp((intensityScale - 1.32F) / 0.33F, 0.0F, 1.0F);
        // Keep flight dramatic (4..14 blocks above terrain) without launching players to Y=400!
        double ceilingFactor = Mth.clamp((14.0D - heightAboveSurface) / 9.0D, 0.0D, 1.0D);
        if (ceilingFactor <= 0.01D) {
            return 0.0D;
        }
        // Gravity compensation: on Mars (0.38g) less raw Y impulse is needed than on Earth (1.0g)
        double gravScale = Mth.clamp(0.62D + 0.45D * Math.min(1.2F, effectiveGravity), 0.55D, 1.15D);
        if (onGround) {
            if (gustFactor < 0.92F) {
                return 0.0D;
            }
            float gustStrength = Mth.clamp((gustFactor - 0.88F) / 0.55F, 0.15F, 1.0F);
            // Decisive updraft launch off the ground into turbulent flight!
            return Mth.clamp((0.20D + 0.24D * cat4Factor) * gustStrength * gravScale, 0.0D, 0.46D);
        }
        // Sustained turbulent updraft while airborne during gusts so the player glides/flies downwind
        if (gustFactor < 0.96F) {
            return 0.0D;
        }
        float gustStrength = Mth.clamp((gustFactor - 0.92F) / 0.52F, 0.10F, 1.0F);
        return Mth.clamp((0.032D + 0.044D * cat4Factor) * gustStrength * ceilingFactor * gravScale, 0.0D, 0.085D);
    }

    /**
     * Pure Markov storm evolution step outcome: target intensity scale, whether the storm is now
     * in gravitational decay ({@code subsiding}), and whether a faint CAT I storm should dissipate early.
     */
    public record StormEvolutionStep(float nextTargetScale, boolean subsiding, boolean dissipateSoon) {
    }

    /**
     * Computes the next organic storm evolution step from the current tier ({@code 1..4}) and
     * difficulty severity multiplier ({@code ~0.65 Easy, 1.0 Normal, 1.35 Hardcore}).
     * <p>
     * Guarantees realistic planetary meteorology: storms begin at {@code CAT I} and step at most one
     * category per cycle (escalating, holding peak stasis, or subsiding/dissipating naturally).
     */
    public static @NotNull StormEvolutionStep rollNextStormEvolution(
            @NotNull RandomSource rng,
            float currentTargetScale,
            boolean currentlySubsiding,
            float difficultySeverityScale
    ) {
        int curTier = DisasterIntensityCategory.fromScale(currentTargetScale).tier();
        float diffBias = Mth.clamp(difficultySeverityScale, 0.55F, 1.50F);

        if (currentlySubsiding) {
            if (curTier <= 1) {
                return new StormEvolutionStep(DisasterIntensityCategory.MIN_SCALE, true, true);
            }
            float nextScale = DisasterIntensityCategory.sampleScaleForTier(rng, curTier - 1);
            return new StormEvolutionStep(nextScale, true, false);
        }

        float roll = rng.nextFloat();
        float escalateChance = switch (curTier) {
            case 1 -> Mth.clamp(0.54F * (0.82F + 0.18F * diffBias), 0.35F, 0.72F);
            case 2 -> Mth.clamp(0.44F * (0.76F + 0.24F * diffBias), 0.24F, 0.64F);
            case 3 -> Mth.clamp(0.32F * (0.68F + 0.32F * diffBias), 0.14F, 0.52F);
            default -> 0.0F;
        };
        float holdChance = switch (curTier) {
            case 1 -> 0.22F;
            case 2 -> 0.30F;
            case 3 -> 0.34F;
            default -> Mth.clamp(0.42F * (0.85F + 0.15F * diffBias), 0.30F, 0.55F);
        };

        if (roll < escalateChance && curTier < 4) {
            float nextScale = DisasterIntensityCategory.sampleScaleForTier(rng, curTier + 1);
            return new StormEvolutionStep(nextScale, false, false);
        }
        if (roll < escalateChance + holdChance) {
            // Subtle organic fluctuation inside the same category
            float drifted = DisasterIntensityCategory.sampleScaleForTier(rng, curTier);
            return new StormEvolutionStep(drifted, false, false);
        }
        // Begin subsiding (or fizzle out if still a weak CAT I squall)
        if (curTier <= 1) {
            return new StormEvolutionStep(DisasterIntensityCategory.MIN_SCALE, true, true);
        }
        float nextScale = DisasterIntensityCategory.sampleScaleForTier(rng, curTier - 1);
        return new StormEvolutionStep(nextScale, true, false);
    }

    /**
     * Horizontal crater radius in blocks for meteor size class {@code 1..7}.
     * {@code Size 1 -> R=2 (4m), Size 3 -> R=4 (8m), Size 5 -> R=6 (12m), Size 7 -> R=8 (16m)}.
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
