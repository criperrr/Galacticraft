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

package dev.galacticraft.mod.content.block.entity.machine;

import dev.galacticraft.mod.content.item.WaterFilterCartridgeItem;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract &amp; physics verification tests for the 3-tier Water Purifier filter cartridges
 * and Wireless Laser Power optical wavelength physics (Beer-Lambert + Rayleigh scattering + thermal dwell).
 */
class WaterPurifierAndBeamPowerTest {

    @Test
    void filterCartridgeTiersScaleMonotonically() {
        WaterFilterCartridgeItem.Tier t1 = WaterFilterCartridgeItem.Tier.CARBON;
        WaterFilterCartridgeItem.Tier t2 = WaterFilterCartridgeItem.Tier.COMPOSITE_RO;
        WaterFilterCartridgeItem.Tier t3 = WaterFilterCartridgeItem.Tier.ADVANCED_CERAMIC;

        // Compound durability scaling
        assertTrue(t1.getDurability() < t2.getDurability());
        assertTrue(t2.getDurability() < t3.getDurability());
        assertEquals(128, t1.getDurability());
        assertEquals(512, t2.getDurability());
        assertEquals(2048, t3.getDurability());

        // Speed & energy efficiency scaling
        assertTrue(t1.getSpeedMultiplier() < t2.getSpeedMultiplier());
        assertTrue(t2.getSpeedMultiplier() < t3.getSpeedMultiplier());
        assertTrue(t1.getEnergyMultiplier() > t2.getEnergyMultiplier());
        assertTrue(t2.getEnergyMultiplier() > t3.getEnergyMultiplier());

        // Output water purity (lower TDS = purer water) & acid resistance
        assertTrue(t1.getOutputTdsDeciPpm() > t2.getOutputTdsDeciPpm());
        assertTrue(t2.getOutputTdsDeciPpm() > t3.getOutputTdsDeciPpm());
        assertTrue(t1.getAcidWearMultiplier() > t2.getAcidWearMultiplier());
        assertTrue(t2.getAcidWearMultiplier() > t3.getAcidWearMultiplier());
    }

    @Test
    void laserWavelengthColorGovernsPowerOverheadAndRayleighScatter() {
        LaserWavelength red = LaserWavelength.RED_780NM;
        LaserWavelength green = LaserWavelength.GREEN_532NM;
        LaserWavelength indigo = LaserWavelength.INDIGO_405NM;

        // Shorter wavelengths carry higher peak flux and draw more excitation overhead
        assertTrue(red.getMaxPowerPerTick() < green.getMaxPowerPerTick());
        assertTrue(green.getMaxPowerPerTick() < indigo.getMaxPowerPerTick());
        assertTrue(red.getExcitationDrawMultiplier() < green.getExcitationDrawMultiplier());
        assertTrue(green.getExcitationDrawMultiplier() < indigo.getExcitationDrawMultiplier());

        // Rayleigh scattering increases steeply at shorter wavelengths
        assertTrue(red.getRayleighScatterFactor() < green.getRayleighScatterFactor());
        assertTrue(green.getRayleighScatterFactor() < indigo.getRayleighScatterFactor());

        // Vacuum favors Indigo UV-A for range & flux
        OpticalBeamPhysics.EnvironmentProfile vacuum = new OpticalBeamPhysics.EnvironmentProfile("Vacuum", 0.0F, 0.00025D, 1.0D);
        assertTrue(OpticalBeamPhysics.computeMaxRange(vacuum, indigo) > OpticalBeamPhysics.computeMaxRange(vacuum, red));

        // Dense atmospheres (Earth & Venus) strongly favor Red 780nm for penetration distance & efficiency
        OpticalBeamPhysics.EnvironmentProfile earth = new OpticalBeamPhysics.EnvironmentProfile("Earth", 1.0F, 0.0028D, 1.0D);
        OpticalBeamPhysics.EnvironmentProfile venus = new OpticalBeamPhysics.EnvironmentProfile("Venus", 92.0F, 0.0110D, 1.0D);

        assertTrue(OpticalBeamPhysics.computeMaxRange(earth, red) > OpticalBeamPhysics.computeMaxRange(earth, indigo));
        assertTrue(OpticalBeamPhysics.computeMaxRange(venus, red) > OpticalBeamPhysics.computeMaxRange(venus, indigo));

        double redEffEarth30m = OpticalBeamPhysics.computeHopEfficiency(earth, red, 30.0D, 0, false);
        double indigoEffEarth30m = OpticalBeamPhysics.computeHopEfficiency(earth, indigo, 30.0D, 0, false);
        assertTrue(redEffEarth30m > indigoEffEarth30m, "780nm red must suffer less atmospheric extinction than 405nm indigo on Earth");
    }

    @Test
    void beerLambertEfficiencyScalesWithAtmosphereGlassAndReflectors() {
        OpticalBeamPhysics.EnvironmentProfile vacuum = new OpticalBeamPhysics.EnvironmentProfile("Vacuum", 0.0F, 0.00025D, 1.0D);
        OpticalBeamPhysics.EnvironmentProfile earthClear = new OpticalBeamPhysics.EnvironmentProfile("Earth", 1.0F, 0.0028D, 1.0D);
        OpticalBeamPhysics.EnvironmentProfile earthStorm = new OpticalBeamPhysics.EnvironmentProfile("Earth Storm", 1.0F, 0.0028D, 1.9D);

        double vacEff = OpticalBeamPhysics.computeHopEfficiency(vacuum, LaserWavelength.CYAN_488NM, 40.0D, 0, false);
        double earthEff = OpticalBeamPhysics.computeHopEfficiency(earthClear, LaserWavelength.CYAN_488NM, 40.0D, 0, false);
        double stormEff = OpticalBeamPhysics.computeHopEfficiency(earthStorm, LaserWavelength.CYAN_488NM, 40.0D, 0, false);

        assertTrue(vacEff > 0.96D, "Vacuum laser efficiency at 40m should remain > 96%");
        assertTrue(vacEff > earthEff);
        assertTrue(earthEff > stormEff);

        // Passing through standard glass and bouncing off a reflector introduce small physical losses
        double withGlass = OpticalBeamPhysics.computeHopEfficiency(vacuum, LaserWavelength.CYAN_488NM, 40.0D, 2, false);
        double withMirror = OpticalBeamPhysics.computeHopEfficiency(vacuum, LaserWavelength.CYAN_488NM, 40.0D, 0, true);
        assertTrue(withGlass < vacEff);
        assertTrue(withMirror < vacEff);

        // Exceeding effective max range drops efficiency to 0
        assertEquals(0.0D, OpticalBeamPhysics.computeHopEfficiency(vacuum, LaserWavelength.CYAN_488NM, 200.0D, 0, false));
    }

    @Test
    void thermalDwellGeometryAndGracePeriodGuardQuickCrossing() {
        assertEquals(30, OpticalBeamPhysics.THERMAL_GRACE_TICKS, "Grace period must be 1.5s (30 ticks) so crossing quickly causes zero damage");
        Vec3 a = new Vec3(0.0, 64.0, 0.0);
        Vec3 b = new Vec3(20.0, 64.0, 0.0);

        // Point directly on beam center
        assertEquals(0.0D, OpticalBeamPhysics.distancePointToSegmentSq(new Vec3(10.0, 64.0, 0.0), a, b), 1.0E-6D);
        // Point 2 blocks away from beam
        assertEquals(4.0D, OpticalBeamPhysics.distancePointToSegmentSq(new Vec3(10.0, 66.0, 0.0), a, b), 1.0E-6D);
    }

    @Test
    void stationWaterStrictlyConservesMassAndPreventsInfiniteFarming() {
        dev.galacticraft.mod.world.station.StationWaterSavedData data =
                new dev.galacticraft.mod.world.station.StationWaterSavedData();

        // Empty station cannot recycle water out of thin air
        assertEquals(0L, data.recycleDirtyWater(500L, 0.98D, true));
        assertEquals(0L, data.getTotalWaterMb());

        // Deposit 4,000 mB clean water
        assertEquals(4_000L, data.insertUsableWater(4_000L));
        assertEquals(4_000L, data.getTotalWaterMb());
        assertEquals(4_000L, data.getUsableWaterMb());
        assertEquals(0L, data.getDirtyWaterMb());

        // Crew life support consumes 1,000 mB usable -> converts 96% to dirty (960 mB) with 4% loss
        assertEquals(1_000L, data.consumeForLifeSupport(1_000L));
        assertEquals(3_000L, data.getUsableWaterMb());
        assertEquals(960L, data.getDirtyWaterMb());
        assertTrue(data.getTotalWaterMb() <= 4_000L, "Life support usage must never create water");

        // Water Purifier recycles dirty water with 98% T3 filter efficiency
        long beforeTotal = data.getTotalWaterMb();
        long recycled = data.recycleDirtyWater(1_000L, 0.98D, true);
        assertTrue(recycled > 0L && recycled <= 960L);
        assertEquals(0L, data.getDirtyWaterMb());
        assertTrue(data.getTotalWaterMb() <= beforeTotal, "Recycling must strictly conserve or lose mass, never gain");
    }

    @Test
    void modularWaterTankScalesUpTo3x3x7AndClampsBounds() {
        assertEquals(8_000L, WaterTankBlockEntity.computeCapacityMb(1, 1, 1));
        assertEquals(32_000L, WaterTankBlockEntity.computeCapacityMb(2, 2, 1));
        assertEquals(504_000L, WaterTankBlockEntity.computeCapacityMb(3, 3, 7));
        // Exceeding 3x3x7 strictly clamps to 3x3x7 = 504,000 mB
        assertEquals(504_000L, WaterTankBlockEntity.computeCapacityMb(5, 5, 12));
    }
}
