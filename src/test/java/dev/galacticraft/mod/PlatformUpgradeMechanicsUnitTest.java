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

package dev.galacticraft.mod;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.assembly.MountedPartNode;
import dev.galacticraft.api.rocket.assembly.RocketStageNode;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.data.RocketPartStats;
import dev.galacticraft.api.rocket.part.modular.RocketLivery;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeBonuses;
import dev.galacticraft.mod.content.rocket.physics.ModularFlightPhysics;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit tests validating all Phase 4 platform upgrade formulas:
 * 6 adaptive families (Mk I-III), Horizontal vs Vertical archetype bonuses,
 * Vertical T-0 Water Deluge consumption &amp; wear mitigation, and flight fuel economy.
 */
class PlatformUpgradeMechanicsUnitTest {
    @Test
    @DisplayName("Family 1 (Assembly) and Horizontal archetype speed and initial quality bonuses match spec")
    void assemblySpeedAndHorizontalQualityBonuses() {
        assertEquals(1.0, PlatformUpgradeBonuses.totalAssemblySpeedMultiplier(PlatformType.VERTICAL, null), 1e-6);
        assertEquals(1.35, PlatformUpgradeBonuses.totalAssemblySpeedMultiplier(PlatformType.VERTICAL, PlatformUpgradeTier.MK1), 1e-6);
        assertEquals(1.75, PlatformUpgradeBonuses.totalAssemblySpeedMultiplier(PlatformType.VERTICAL, PlatformUpgradeTier.MK2), 1e-6);
        assertEquals(2.40, PlatformUpgradeBonuses.totalAssemblySpeedMultiplier(PlatformType.VERTICAL, PlatformUpgradeTier.MK3), 1e-6);

        // Horizontal 1.5x natural bonus stacks with Assembly Mk I-III
        assertEquals(1.50, PlatformUpgradeBonuses.totalAssemblySpeedMultiplier(PlatformType.HORIZONTAL, null), 1e-6);
        assertEquals(2.025, PlatformUpgradeBonuses.totalAssemblySpeedMultiplier(PlatformType.HORIZONTAL, PlatformUpgradeTier.MK1), 1e-6);
        assertTrue(PlatformUpgradeBonuses.scaleAssemblyStepTicks(60, PlatformType.HORIZONTAL, PlatformUpgradeTier.MK1)
                < PlatformUpgradeBonuses.scaleAssemblyStepTicks(60, PlatformType.VERTICAL, PlatformUpgradeTier.MK1));

        // Initial build quality bonus: Vertical = 1.0, Horizontal = 1.05 + 0.02/0.05/0.10
        assertEquals(1.0, PlatformUpgradeBonuses.initialBuildQualityMultiplier(PlatformType.VERTICAL, PlatformUpgradeTier.MK3), 1e-6);
        assertEquals(1.05, PlatformUpgradeBonuses.initialBuildQualityMultiplier(PlatformType.HORIZONTAL, null), 1e-6);
        assertEquals(1.07, PlatformUpgradeBonuses.initialBuildQualityMultiplier(PlatformType.HORIZONTAL, PlatformUpgradeTier.MK1), 1e-6);
        assertEquals(1.10, PlatformUpgradeBonuses.initialBuildQualityMultiplier(PlatformType.HORIZONTAL, PlatformUpgradeTier.MK2), 1e-6);
        assertEquals(1.15, PlatformUpgradeBonuses.initialBuildQualityMultiplier(PlatformType.HORIZONTAL, PlatformUpgradeTier.MK3), 1e-6);

        PartIntegrity boosted = PlatformUpgradeBonuses.applyBuildQualityBonus(null, PlatformType.HORIZONTAL, PlatformUpgradeTier.MK1);
        assertNotNull(boosted);
        assertEquals(107.0, boosted.maxIntegrity(), 1e-6);
        assertEquals(107.0, boosted.currentIntegrity(), 1e-6);

        // Idempotent: re-applying on an already superior part must not degrade it
        PartIntegrity high = PartIntegrity.pristine(115.0);
        PartIntegrity reapplied = PlatformUpgradeBonuses.applyBuildQualityBonus(high, PlatformType.HORIZONTAL, PlatformUpgradeTier.MK1);
        assertNotNull(reapplied);
        assertEquals(115.0, reapplied.maxIntegrity(), 1e-6);
        assertEquals(115.0, reapplied.currentIntegrity(), 1e-6);
    }

    @Test
    @DisplayName("Family 2 (Propellant) flow 2x/4x/8x and cryogenic boil-off -50%/-90%/-100% match spec")
    void propellantFlowAndBoilOffCurves() {
        assertEquals(1, PlatformUpgradeBonuses.fuelFlowMultiplier(null));
        assertEquals(2, PlatformUpgradeBonuses.fuelFlowMultiplier(PlatformUpgradeTier.MK1));
        assertEquals(4, PlatformUpgradeBonuses.fuelFlowMultiplier(PlatformUpgradeTier.MK2));
        assertEquals(8, PlatformUpgradeBonuses.fuelFlowMultiplier(PlatformUpgradeTier.MK3));

        assertEquals(1.0, PlatformUpgradeBonuses.boilOffRemainingMultiplier(null), 1e-6);
        assertEquals(0.50, PlatformUpgradeBonuses.boilOffRemainingMultiplier(PlatformUpgradeTier.MK1), 1e-6);
        assertEquals(0.10, PlatformUpgradeBonuses.boilOffRemainingMultiplier(PlatformUpgradeTier.MK2), 1e-6);
        assertEquals(0.0, PlatformUpgradeBonuses.boilOffRemainingMultiplier(PlatformUpgradeTier.MK3), 1e-6);
    }

    @Test
    @DisplayName("Family 3 (Safety) and Vertical T-0 Water Deluge cost (4-24B) and wear mitigation match spec")
    void safetyDelugeAndT0WearCurves() {
        assertEquals(4, PlatformUpgradeBonuses.delugeWaterCostBuckets(PlatformSize.SIZE_1X1));
        assertEquals(8, PlatformUpgradeBonuses.delugeWaterCostBuckets(PlatformSize.SIZE_3X3));
        assertEquals(12, PlatformUpgradeBonuses.delugeWaterCostBuckets(PlatformSize.SIZE_5X5));
        assertEquals(16, PlatformUpgradeBonuses.delugeWaterCostBuckets(PlatformSize.SIZE_7X7));
        assertEquals(20, PlatformUpgradeBonuses.delugeWaterCostBuckets(PlatformSize.SIZE_9X9));
        assertEquals(24, PlatformUpgradeBonuses.delugeWaterCostBuckets(PlatformSize.SIZE_11X11));

        // Base T-0 wear 6..10% on Normal; 0% on Easy; 0% on Horizontal
        assertEquals(6.0, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_1X1, GCModDifficulty.NORMAL, false, null), 1e-6);
        assertEquals(10.0, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, GCModDifficulty.NORMAL, false, null), 1e-6);
        assertEquals(0.0, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, GCModDifficulty.EASY, false, null), 1e-6);
        assertEquals(0.0, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.HORIZONTAL, PlatformSize.SIZE_3X3, GCModDifficulty.NORMAL, false, null), 1e-6);

        // Dry launch gets 0% mitigation even with Safety Mk III
        assertEquals(10.0, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, GCModDifficulty.NORMAL, false, PlatformUpgradeTier.MK3), 1e-6);

        // Wet deluge mitigates -20% base, -35% Mk I, -65% Mk II, -90% Mk III
        assertEquals(8.0, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, GCModDifficulty.NORMAL, true, null), 1e-6);
        assertEquals(6.5, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, GCModDifficulty.NORMAL, true, PlatformUpgradeTier.MK1), 1e-6);
        assertEquals(3.5, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, GCModDifficulty.NORMAL, true, PlatformUpgradeTier.MK2), 1e-6);
        assertEquals(1.0, PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, GCModDifficulty.NORMAL, true, PlatformUpgradeTier.MK3), 1e-6);

        // Cat II/III/IV defense capabilities
        assertFalse(PlatformUpgradeBonuses.hasLightningRod(PlatformUpgradeTier.MK1));
        assertTrue(PlatformUpgradeBonuses.hasLightningRod(PlatformUpgradeTier.MK2));
        assertTrue(PlatformUpgradeBonuses.hasLightningRod(PlatformUpgradeTier.MK3));
        assertFalse(PlatformUpgradeBonuses.hasMeteorDeflector(PlatformUpgradeTier.MK2));
        assertTrue(PlatformUpgradeBonuses.hasMeteorDeflector(PlatformUpgradeTier.MK3));
    }

    @Test
    @DisplayName("Families 4-6 (Maintenance, Telemetry, Power/Logistics) curves and flight fuel economy match spec")
    void maintenanceTelemetryAndPowerLogisticsCurves() {
        // Family 4: Maintenance
        assertEquals(0.90, PlatformUpgradeBonuses.repairCeilingFraction(PlatformUpgradeTier.MK1), 1e-6);
        assertEquals(1.00, PlatformUpgradeBonuses.repairCeilingFraction(PlatformUpgradeTier.MK2), 1e-6);
        assertEquals(1.00, PlatformUpgradeBonuses.repairCeilingFraction(PlatformUpgradeTier.MK3), 1e-6);
        assertEquals(3.0, PlatformUpgradeBonuses.repairRatePerSecond(PlatformType.VERTICAL, PlatformUpgradeTier.MK3), 1e-6);
        assertEquals(6.0, PlatformUpgradeBonuses.repairRatePerSecond(PlatformType.HORIZONTAL, PlatformUpgradeTier.MK3), 1e-6);
        assertFalse(PlatformUpgradeBonuses.supportsInPlaceEngineSwap(PlatformUpgradeTier.MK1));
        assertTrue(PlatformUpgradeBonuses.supportsInPlaceEngineSwap(PlatformUpgradeTier.MK2));
        assertEquals(1.00F, PlatformUpgradeBonuses.weibullStressMultiplier(PlatformUpgradeTier.MK2), 1e-6F);
        assertEquals(0.80F, PlatformUpgradeBonuses.weibullStressMultiplier(PlatformUpgradeTier.MK3), 1e-6F);

        // Family 5: Telemetry
        assertEquals(512.0, PlatformUpgradeBonuses.telemetryLinkRangeBlocks(PlatformUpgradeTier.MK1), 1e-6);
        assertTrue(Double.isInfinite(PlatformUpgradeBonuses.telemetryLinkRangeBlocks(PlatformUpgradeTier.MK2)));
        assertEquals(0, PlatformUpgradeBonuses.maxForecastDisasterCategory(PlatformUpgradeTier.MK1));
        assertEquals(2, PlatformUpgradeBonuses.maxForecastDisasterCategory(PlatformUpgradeTier.MK2));
        assertEquals(3, PlatformUpgradeBonuses.maxForecastDisasterCategory(PlatformUpgradeTier.MK3));
        assertEquals(0.97F, PlatformUpgradeBonuses.ascentFuelMultiplier(PlatformUpgradeTier.MK1), 1e-6F);
        assertEquals(0.93F, PlatformUpgradeBonuses.ascentFuelMultiplier(PlatformUpgradeTier.MK2), 1e-6F);
        assertEquals(0.88F, PlatformUpgradeBonuses.ascentFuelMultiplier(PlatformUpgradeTier.MK3), 1e-6F);

        // Family 6: Power & Logistics
        assertEquals(100_000L, PlatformUpgradeBonuses.powerBufferCapacityGj(PlatformUpgradeTier.MK1));
        assertEquals(500_000L, PlatformUpgradeBonuses.powerBufferCapacityGj(PlatformUpgradeTier.MK2));
        assertEquals(2_000_000L, PlatformUpgradeBonuses.powerBufferCapacityGj(PlatformUpgradeTier.MK3));
        assertEquals(500L, PlatformUpgradeBonuses.powerTransferRatePerTick(PlatformUpgradeTier.MK1));
        assertEquals(1_500L, PlatformUpgradeBonuses.powerTransferRatePerTick(PlatformUpgradeTier.MK2));
        assertEquals(4_000L, PlatformUpgradeBonuses.powerTransferRatePerTick(PlatformUpgradeTier.MK3));
        assertEquals(2, PlatformUpgradeBonuses.cargoTransferMultiplier(PlatformUpgradeTier.MK1));
        assertEquals(4, PlatformUpgradeBonuses.cargoTransferMultiplier(PlatformUpgradeTier.MK2));
        assertEquals(8, PlatformUpgradeBonuses.cargoTransferMultiplier(PlatformUpgradeTier.MK3));

        // Verify Telemetry Mk III -12% fuel multiplier reduces actual ModularFlightPhysics consumption
        RocketPartConfig engCfg = new RocketPartConfig(
                "engine_falcon1d_3x3_2b", "engine_merlin_test", RocketPartCategory.ENGINE,
                3, 3, 2, RocketLivery.WHITE, false, false
        );
        RocketPartStats engStats = new RocketPartStats(1800.0, 1200.0, 0L, 10.0, 2200.0);
        MountedPartNode engNode = new MountedPartNode(
                BlockPos.ZERO, engCfg, engStats, PartIntegrity.pristine(), Optional.empty(), 0, false
        );
        RocketStageNode stage = new RocketStageNode(
                0, Optional.empty(), false, "rp1", 810_000L, 810_000L, List.of(engNode), List.of(), false
        );

        var baseline = ModularFlightPhysics.stepStagePropulsion(stage, 1.0, 1.0, false, 1.0);
        var mk3Telemetry = ModularFlightPhysics.stepStagePropulsion(stage, 1.0, 1.0, false,
                PlatformUpgradeBonuses.ascentFuelMultiplier(PlatformUpgradeTier.MK3));
        long baseBurn = stage.currentFuelDroplets() - baseline.updatedStage().currentFuelDroplets();
        long mk3Burn = stage.currentFuelDroplets() - mk3Telemetry.updatedStage().currentFuelDroplets();
        assertTrue(baseBurn > 0L && mk3Burn > 0L, "Expected positive propellant consumption");
        assertTrue(mk3Burn < baseBurn, "Telemetry Mk III must consume less propellant per tick (" + mk3Burn + " vs " + baseBurn + ")");
        double ratio = (double) mk3Burn / (double) baseBurn;
        assertEquals(0.88, ratio, 0.02, "Expected ~12% propellant savings at Telemetry Mk III");
    }
}
