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

package dev.galacticraft.mod.content.block.platform;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Pure numeric curves and operational rules for the 6 adaptive platform upgrade families
 * ({@code Mk I-III}), Horizontal vs Vertical archetype specialization, and Vertical T-0 Water Deluge.
 */
public final class PlatformUpgradeBonuses {
    /** Natural assembly speed multiplier on Horizontal integration hangars. */
    public static final double HORIZONTAL_ASSEMBLY_SPEED_MULTIPLIER = 1.50;
    /** Natural initial build quality bonus (+5%) on Horizontal integration hangars. */
    public static final double HORIZONTAL_BASE_QUALITY_BONUS = 0.05;
    /** Natural repair speed multiplier on Horizontal integration hangars. */
    public static final double HORIZONTAL_REPAIR_SPEED_MULTIPLIER = 2.00;
    /** Minimum welding duration (ticks) per progressive assembly step after speed bonuses. */
    public static final int MIN_ASSEMBLY_STEP_TICKS = 4;
    /** Base T-0 acoustic/thermal wear mitigation granted by a wet Vertical pad with no Safety upgrade. */
    public static final double BASE_WET_DELUGE_MITIGATION = 0.20;
    /** TRE cost drawn from the platform buffer when Safety Mk III intercepts an incoming meteor. */
    public static final long METEOR_INTERCEPT_ENERGY_COST = 2_500L;
    /** Surge energy harvested into the TRE buffer when Safety Mk II+ grounds a lightning bolt. */
    public static final long LIGHTNING_HARVEST_ENERGY = 500L;
    /** Fallback capacitor cooldown (ticks) when Safety Mk III intercepts a meteor without TRE buffer energy. */
    public static final int UNPOWERED_METEOR_DEFLECTOR_COOLDOWN_TICKS = 100;

    private PlatformUpgradeBonuses() {
    }

    // --- 1. Assembly & Welding (Family 1) + Horizontal Archetype ---

    /**
     * Additive assembly speed bonus from operational {@code ASSEMBLY} upgrade ({@code +35% / +75% / +140%}).
     */
    public static double assemblySpeedBonus(@Nullable PlatformUpgradeTier tier) {
        if (tier == null) {
            return 0.0;
        }
        return switch (tier) {
            case MK1 -> 0.35;
            case MK2 -> 0.75;
            case MK3 -> 1.40;
        };
    }

    /**
     * Combined assembly speed multiplier stacking Horizontal hangar bonus ({@code 1.5x}) with {@code ASSEMBLY}.
     */
    public static double totalAssemblySpeedMultiplier(@Nullable PlatformType type, @Nullable PlatformUpgradeTier assemblyTier) {
        double archetypeMult = type == PlatformType.HORIZONTAL ? HORIZONTAL_ASSEMBLY_SPEED_MULTIPLIER : 1.0;
        return archetypeMult * (1.0 + assemblySpeedBonus(assemblyTier));
    }

    /**
     * Scales a base progressive assembly step duration by archetype and {@code ASSEMBLY} upgrade speed.
     */
    public static int scaleAssemblyStepTicks(
            int baseTicks,
            @Nullable PlatformType type,
            @Nullable PlatformUpgradeTier assemblyTier
    ) {
        int clampedBase = Math.max(1, baseTicks);
        double speedMult = totalAssemblySpeedMultiplier(type, assemblyTier);
        return Math.max(MIN_ASSEMBLY_STEP_TICKS, (int) Math.round(clampedBase / speedMult));
    }

    /**
     * Additive Horizontal initial build quality bonus from {@code ASSEMBLY} ({@code +2% / +5% / +10%}).
     */
    public static double assemblyHorizontalQualityBonus(@Nullable PlatformUpgradeTier assemblyTier) {
        if (assemblyTier == null) {
            return 0.0;
        }
        return switch (assemblyTier) {
            case MK1 -> 0.02;
            case MK2 -> 0.05;
            case MK3 -> 0.10;
        };
    }

    /**
     * Total initial build quality multiplier applied when mounting a part on the pad.
     * Vertical pads return {@code 1.0}; Horizontal hangars grant {@code 1.05 + assemblyHorizontalQualityBonus}.
     */
    public static double initialBuildQualityMultiplier(
            @Nullable PlatformType type,
            @Nullable PlatformUpgradeTier assemblyTier
    ) {
        if (type != PlatformType.HORIZONTAL) {
            return 1.0;
        }
        return 1.0 + HORIZONTAL_BASE_QUALITY_BONUS + assemblyHorizontalQualityBonus(assemblyTier);
    }

    /**
     * Applies Horizontal initial build quality bonus idempotently to a part's {@link PartIntegrity}.
     * Never degrades an already superior or worn part.
     */
    public static @Nullable PartIntegrity applyBuildQualityBonus(
            @Nullable PartIntegrity existing,
            @Nullable PlatformType type,
            @Nullable PlatformUpgradeTier assemblyTier
    ) {
        double mult = initialBuildQualityMultiplier(type, assemblyTier);
        if (mult <= 1.0001) {
            return existing;
        }
        double targetMax = PartIntegrity.DEFAULT_MAX_INTEGRITY * mult;
        if (existing == null) {
            return PartIntegrity.pristine(targetMax);
        }
        double nextMax = Math.max(existing.maxIntegrity(), targetMax);
        double gain = Math.max(0.0, nextMax - existing.maxIntegrity());
        double nextCurrent = Math.min(nextMax, existing.currentIntegrity() + gain);
        return new PartIntegrity(nextCurrent, nextMax, null);
    }

    // --- 2. Propellant & Cryogenics (Family 2) ---

    /**
     * Propellant transfer throughput multiplier ({@code 1x / 2x / 4x / 8x}).
     */
    public static int fuelFlowMultiplier(@Nullable PlatformUpgradeTier propellantTier) {
        if (propellantTier == null) {
            return 1;
        }
        return switch (propellantTier) {
            case MK1 -> 2;
            case MK2 -> 4;
            case MK3 -> 8;
        };
    }

    /**
     * Remaining cryogenic boil-off fraction after {@code PROPELLANT} mitigation
     * ({@code 1.0} none, {@code 0.50} Mk I, {@code 0.10} Mk II, {@code 0.00} Mk III zero-loss).
     */
    public static double boilOffRemainingMultiplier(@Nullable PlatformUpgradeTier propellantTier) {
        if (propellantTier == null) {
            return 1.0;
        }
        return switch (propellantTier) {
            case MK1 -> 0.50;
            case MK2 -> 0.10;
            case MK3 -> 0.00;
        };
    }

    // --- 3. Safety, Defense & Vertical T-0 Water Deluge (Family 3) ---

    /**
     * Water buckets consumed by a wet Vertical launch deluge ({@code 4..24} buckets scaled by pad size).
     */
    public static int delugeWaterCostBuckets(@NotNull PlatformSize size) {
        return switch (size) {
            case SIZE_1X1 -> 4;
            case SIZE_3X3 -> 8;
            case SIZE_5X5 -> 12;
            case SIZE_7X7 -> 16;
            case SIZE_9X9 -> 20;
            case SIZE_11X11 -> 24;
        };
    }

    /**
     * Water droplets consumed by a wet Vertical launch deluge.
     */
    public static long delugeWaterCostDroplets(@NotNull PlatformSize size) {
        return (long) delugeWaterCostBuckets(size) * FluidConstants.BUCKET;
    }

    /**
     * Base T-0 acoustic/thermal integrity wear (percentage points on a 100-point scale) inflicted on
     * Stage 0 engines on a dry Vertical pad at Normal difficulty ({@code 6.0 .. 10.0}).
     */
    public static double baseVerticalT0EngineWear(@NotNull PlatformSize size) {
        return switch (size) {
            case SIZE_1X1 -> 6.0;
            case SIZE_3X3 -> 6.8;
            case SIZE_5X5 -> 7.6;
            case SIZE_7X7 -> 8.4;
            case SIZE_9X9 -> 9.2;
            case SIZE_11X11 -> 10.0;
        };
    }

    /**
     * Fractional T-0 wear mitigation provided by wet Water Deluge + {@code SAFETY} upgrade:
     * dry launch returns {@code 0.0}; wet base returns {@code 0.20}; wet {@code Mk I/II/III} return
     * {@code 0.35 / 0.65 / 0.90}.
     */
    public static double t0DelugeWearMitigation(boolean wetDelugeActive, @Nullable PlatformUpgradeTier safetyTier) {
        if (!wetDelugeActive) {
            return 0.0;
        }
        if (safetyTier == null) {
            return BASE_WET_DELUGE_MITIGATION;
        }
        return switch (safetyTier) {
            case MK1 -> 0.35;
            case MK2 -> 0.65;
            case MK3 -> 0.90;
        };
    }

    /**
     * Computes actual integrity points deducted from each Stage 0 engine at Vertical T-0 liftoff.
     * Returns {@code 0.0} on Easy difficulty ({@code partWearMultiplier == 0}) or Horizontal pads.
     */
    public static double computeEffectiveT0EngineWear(
            @NotNull PlatformType type,
            @NotNull PlatformSize size,
            @NotNull GCModDifficulty difficulty,
            boolean wetDelugeActive,
            @Nullable PlatformUpgradeTier safetyTier
    ) {
        if (type != PlatformType.VERTICAL) {
            return 0.0;
        }
        float diffMult = difficulty.partWearMultiplier();
        if (diffMult <= 0.0F) {
            return 0.0;
        }
        double base = baseVerticalT0EngineWear(size) * diffMult;
        double mitigation = t0DelugeWearMitigation(wetDelugeActive, safetyTier);
        return Math.max(0.0, base * (1.0 - mitigation));
    }

    /**
     * Remaining ambient planetary/disaster environmental wear fraction on a docked rocket protected by {@code SAFETY}
     * ({@code 1.0} none, {@code 0.50} Mk I Cat I-II, {@code 0.25} Mk II Cat III, {@code 0.05} Mk III Cat IV).
     */
    public static double environmentalWearRemainingMultiplier(@Nullable PlatformUpgradeTier safetyTier) {
        if (safetyTier == null) {
            return 1.0;
        }
        return switch (safetyTier) {
            case MK1 -> 0.50;
            case MK2 -> 0.25;
            case MK3 -> 0.05;
        };
    }

    /**
     * Maximum disaster intensity category shielded by {@code SAFETY} ({@code 0, 2, 3, 4}).
     */
    public static int maxShieldedDisasterCategory(@Nullable PlatformUpgradeTier safetyTier) {
        if (safetyTier == null) {
            return 0;
        }
        return switch (safetyTier) {
            case MK1 -> 2;
            case MK2 -> 3;
            case MK3 -> 4;
        };
    }

    public static boolean hasLightningRod(@Nullable PlatformUpgradeTier safetyTier) {
        return safetyTier != null && safetyTier.level() >= PlatformUpgradeTier.MK2.level();
    }

    public static boolean hasMeteorDeflector(@Nullable PlatformUpgradeTier safetyTier) {
        return safetyTier == PlatformUpgradeTier.MK3;
    }

    // --- 4. Maintenance, NDT & GSE (Family 4) ---

    /**
     * Maximum structural integrity ratio achievable by automatic on-pad maintenance
     * ({@code 0.0} none, {@code 0.90} Mk I, {@code 1.00} Mk II/III).
     */
    public static double repairCeilingFraction(@Nullable PlatformUpgradeTier maintenanceTier) {
        if (maintenanceTier == null) {
            return 0.0;
        }
        return maintenanceTier == PlatformUpgradeTier.MK1 ? 0.90 : 1.00;
    }

    /**
     * Integrity points restored per second per assembled rocket part
     * (Vertical: {@code 1.0 / 1.5 / 3.0}; Horizontal {@code 2x}: {@code 2.0 / 3.0 / 6.0}).
     */
    public static double repairRatePerSecond(
            @Nullable PlatformType type,
            @Nullable PlatformUpgradeTier maintenanceTier
    ) {
        if (maintenanceTier == null) {
            return 0.0;
        }
        double base = switch (maintenanceTier) {
            case MK1 -> 1.0;
            case MK2 -> 1.5;
            case MK3 -> 3.0;
        };
        return type == PlatformType.HORIZONTAL ? base * HORIZONTAL_REPAIR_SPEED_MULTIPLIER : base;
    }

    public static boolean supportsInPlaceEngineSwap(@Nullable PlatformUpgradeTier maintenanceTier) {
        return maintenanceTier != null && maintenanceTier.level() >= PlatformUpgradeTier.MK2.level();
    }

    /**
     * Weibull stress multiplier applied at T-0 ignition and in-flight checkpoints
     * ({@code 0.80} for Maintenance Mk III, {@code 1.00} otherwise).
     */
    public static float weibullStressMultiplier(@Nullable PlatformUpgradeTier maintenanceTier) {
        return maintenanceTier == PlatformUpgradeTier.MK3 ? 0.80F : 1.00F;
    }

    // --- 5. Telemetry & Command (Family 5) ---

    /**
     * Ascent propellant consumption multiplier ({@code 1.00 / 0.97 / 0.93 / 0.88} -> {@code -3% / -7% / -12%}).
     */
    public static float ascentFuelMultiplier(@Nullable PlatformUpgradeTier telemetryTier) {
        if (telemetryTier == null) {
            return 1.00F;
        }
        return switch (telemetryTier) {
            case MK1 -> 0.97F;
            case MK2 -> 0.93F;
            case MK3 -> 0.88F;
        };
    }

    /**
     * Telemetry remote uplink range in blocks ({@code 0} none, {@code 512} Mk I, {@code +inf} Mk II/III).
     */
    public static double telemetryLinkRangeBlocks(@Nullable PlatformUpgradeTier telemetryTier) {
        if (telemetryTier == null) {
            return 0.0;
        }
        return switch (telemetryTier) {
            case MK1 -> 512.0;
            case MK2, MK3 -> Double.POSITIVE_INFINITY;
        };
    }

    /**
     * Maximum planetary disaster category forecasted by {@code TELEMETRY}
     * ({@code 0} none/Mk I, {@code 2} Mk II Cat I-II, {@code 3} Mk III Cat I-III).
     */
    public static int maxForecastDisasterCategory(@Nullable PlatformUpgradeTier telemetryTier) {
        if (telemetryTier == null) {
            return 0;
        }
        return switch (telemetryTier) {
            case MK1 -> 0;
            case MK2 -> 2;
            case MK3 -> 3;
        };
    }

    // --- 6. Power TRE & Logistics (Family 6) ---

    /**
     * Platform TRE buffer capacity in GJ ({@code 0 / 100k / 500k / 2M}).
     */
    public static long powerBufferCapacityGj(@Nullable PlatformUpgradeTier powerTier) {
        if (powerTier == null) {
            return 0L;
        }
        return switch (powerTier) {
            case MK1 -> 100_000L;
            case MK2 -> 500_000L;
            case MK3 -> 2_000_000L;
        };
    }

    /**
     * Automatic TRE transfer rate from the platform buffer into a docked rocket in GJ/tick
     * ({@code 0 / 500 / 1500 / 4000}).
     */
    public static long powerTransferRatePerTick(@Nullable PlatformUpgradeTier powerTier) {
        if (powerTier == null) {
            return 0L;
        }
        return switch (powerTier) {
            case MK1 -> 500L;
            case MK2 -> 1_500L;
            case MK3 -> 4_000L;
        };
    }

    /**
     * Cargo loader and unloader throughput multiplier ({@code 1x / 2x / 4x / 8x}).
     */
    public static int cargoTransferMultiplier(@Nullable PlatformUpgradeTier powerTier) {
        if (powerTier == null) {
            return 1;
        }
        return switch (powerTier) {
            case MK1 -> 2;
            case MK2 -> 4;
            case MK3 -> 8;
        };
    }

    /**
     * Immutable Non-Destructive Testing (NDT) Weibull risk summary computed by {@code MAINTENANCE Mk I-III}.
     */
    public record NdtWeibullReport(
            boolean available,
            int inspectedPartCount,
            double lowestIntegrityPercent,
            @NotNull String weakestPartModelId,
            double t0FailureRiskPercent,
            double maxQFailureRiskPercent,
            double vacuumFailureRiskPercent,
            float weibullStressMultiplier,
            double repairCeilingPercent,
            double repairRatePerSecond,
            boolean engineSwapEnabled
    ) {
        public static final NdtWeibullReport UNAVAILABLE = new NdtWeibullReport(
                false, 0, 100.0, "", 0.0, 0.0, 0.0, 1.0F, 0.0, 0.0, false
        );
    }
}
