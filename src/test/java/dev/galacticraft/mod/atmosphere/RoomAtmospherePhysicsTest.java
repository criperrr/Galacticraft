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

package dev.galacticraft.mod.atmosphere;

import dev.galacticraft.api.atmosphere.AtmosphereState;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.config.ConfigImpl;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomAtmospherePhysicsTest {
    @Test
    void calibration600Blocks2Breaches2SealersNormalHitsHypoxiaAround7Seconds() {
        double secondsNormal = simulateSecondsToHypoxia(600, 2.0, 2, GCModDifficulty.NORMAL);
        double secondsEasy = simulateSecondsToHypoxia(600, 2.0, 2, GCModDifficulty.EASY);
        double secondsHardcore = simulateSecondsToHypoxia(600, 2.0, 2, GCModDifficulty.HARDCORE);

        assertTrue(secondsNormal >= 6.0 && secondsNormal <= 8.0,
                "Expected NORMAL 600/2/2 hypoxia in 7.0s +/- 1.0s, got " + secondsNormal);
        assertTrue(secondsEasy > secondsNormal + 3.0,
                "EASY should leak significantly slower than NORMAL (" + secondsEasy + " vs " + secondsNormal + ")");
        assertTrue(secondsHardcore < secondsNormal - 1.5,
                "HARDCORE should leak faster than NORMAL (" + secondsHardcore + " vs " + secondsNormal + ")");
    }

    private static double simulateSecondsToHypoxia(int volume, double breachArea, int sealers, GCModDifficulty difficulty) {
        double n = volume;
        double dt = RoomRegistry.PHYSICS_DT_SECONDS;
        double supply = sealers * RoomAtmospherePhysics.DEFAULT_R_COMP;
        for (int step = 1; step <= 400; step++) {
            RoomAtmospherePhysics.VacuumSealerStep res = RoomAtmospherePhysics.stepVacuumAndSealers(
                    n, volume, breachArea, supply, difficulty.leakRateScale(), RoomAtmospherePhysics.DEFAULT_K_LEAK, dt
            );
            n = res.nextAirUnits();
            if ((n / volume) <= RoomAtmospherePhysics.HYPOXIA_PRESSURE) {
                return step * dt;
            }
        }
        return -1.0;
    }

    @Test
    void tinyCabinMonotonicConvergenceWithoutBounce() {
        int volume = 4;
        double n = 4.0;
        double expectedEq = volume * Math.pow(RoomAtmospherePhysics.DEFAULT_R_COMP / RoomAtmospherePhysics.DEFAULT_K_LEAK, 2);

        double prev = n;
        for (int i = 0; i < 40; i++) {
            RoomAtmospherePhysics.VacuumSealerStep res = RoomAtmospherePhysics.stepVacuumAndSealers(
                    n, volume, 1.0, RoomAtmospherePhysics.DEFAULT_R_COMP, 1.0, RoomAtmospherePhysics.DEFAULT_K_LEAK, 0.25
            );
            n = res.nextAirUnits();
            assertTrue(n >= 0.0, "Air mass must never go negative");
            assertTrue(n <= prev + 1e-9, "4-block cabin must decay monotonically without bounce (prev=" + prev + ", now=" + n + ")");
            assertTrue(n >= expectedEq - 1e-6, "4-block cabin must not undershoot equilibrium (" + n + " < " + expectedEq + ")");
            prev = n;
        }
        assertEquals(expectedEq, n, 1e-3);
    }

    @Test
    void roomToRoomEqualizationConservesMassWithoutOscillation() {
        double nA = 0.0;
        int vA = 4;
        double fA = 0.5;
        double nB = 10.0;
        int vB = 10;
        double fB = 1.0;
        double totalInitial = nA + nB;

        double prevDiff = Math.abs((nA / vA) - (nB / vB));
        for (int i = 0; i < 20; i++) {
            RoomAtmospherePhysics.EqualizationStep eq = RoomAtmospherePhysics.stepRoomEqualization(
                    nA, vA, fA, nB, vB, fB, 1.0, RoomAtmospherePhysics.DEFAULT_K_LEAK, 0.25
            );
            nA = eq.nextAirA();
            fA = eq.nextFracA();
            nB = eq.nextAirB();
            fB = eq.nextFracB();

            assertEquals(totalInitial, nA + nB, 1e-6, "Total air mass must be conserved");
            double diff = Math.abs((nA / vA) - (nB / vB));
            assertTrue(diff <= prevDiff + 1e-9, "Pressure difference must converge monotonically without sloshing");
            prevDiff = diff;
        }
        assertEquals(nA / vA, nB / vB, 1e-4);
        assertEquals(1.0, fA, 1e-4);
    }

    @Test
    void venusInfluxContaminatesRoomAndClampsOverpressure() {
        double n = 100.0;
        double f = 1.0;
        for (int i = 0; i < 20; i++) {
            RoomAtmospherePhysics.PlanetExchangeStep step = RoomAtmospherePhysics.stepPlanetExchange(
                    n, 100, f, 92.0, 0.0, 1.0, 1.0, RoomAtmospherePhysics.DEFAULT_K_LEAK, 0.25
            );
            n = step.nextAirUnits();
            f = step.nextBreathableFraction();
        }
        assertTrue(f < RoomAtmospherePhysics.CONTAMINATED_FRACTION, "Venus influx must contaminate room breathableFraction: " + f);
        assertTrue((n / 100.0) <= RoomAtmospherePhysics.MAX_INTERIOR_OVERPRESSURE + 1e-6);
    }

    @Test
    void bitSetHysteresisPreventsFlapping() {
        assertTrue(RoomAtmospherePhysics.updateBreathableHysteresis(true, 0.36, 1.0));
        assertFalse(RoomAtmospherePhysics.updateBreathableHysteresis(true, 0.35, 1.0));
        assertFalse(RoomAtmospherePhysics.updateBreathableHysteresis(false, 0.38, 1.0));
        assertTrue(RoomAtmospherePhysics.updateBreathableHysteresis(false, 0.40, 1.0));
    }

    @Test
    void oxygenEconomyReconciledRefillMoreExpensiveThanSealedMaintenance(@TempDir Path tempDir) {
        ConfigImpl config = new ConfigImpl(tempDir.resolve("o2_config.json").toFile());
        long sealedPerSec = config.oxygenSealerOxygenConsumptionRate() * 20L;
        long refillPerSec = Math.round(config.roomSealerFillRate() * config.roomO2DropletsPerAu());
        long full1024Cost = 1024L * config.roomO2DropletsPerAu();

        assertTrue(refillPerSec > sealedPerSec,
                "Active repressurization (" + refillPerSec + "/s) must cost more O2 than sealed maintenance (" + sealedPerSec + "/s)");
        assertTrue(full1024Cost < OxygenSealerBlockEntity.MAX_OXYGEN,
                "Refilling a 1024-block room (" + full1024Cost + ") must fit inside one sealer tank (" + OxygenSealerBlockEntity.MAX_OXYGEN + ")");
    }

    @Test
    void roomRecordNbtRoundTripPreservesPartialPressureWithoutRepressurizing() {
        RoomRecord original = new RoomRecord(7);
        original.interior.add(BlockPos.asLong(10, 64, 10));
        original.interior.add(BlockPos.asLong(11, 64, 10));
        original.shell.add(BlockPos.asLong(9, 64, 10));
        original.sealers.add(BlockPos.asLong(10, 63, 10));
        original.recomputeBounds();
        original.airUnits = 0.65;
        original.breathableFraction = 0.42;
        original.state = AtmosphereState.LEAKING;
        original.bitSetBreathable = false;
        original.breaches.put(BlockPos.asLong(9, 64, 10),
                new BreachInfo(BlockPos.asLong(9, 64, 10), Direction.EAST, BreachKind.VACUUM, -1, 1.0F, 123L));

        CompoundTag saved = original.save(1024);
        RoomRecord loaded = RoomRecord.load(saved);

        assertEquals(original.id, loaded.id);
        assertEquals(original.volume, loaded.volume);
        assertEquals(0.65, loaded.airUnits, 1e-6);
        assertEquals(0.42, loaded.breathableFraction, 1e-6);
        assertEquals(AtmosphereState.LEAKING, loaded.state);
        assertFalse(loaded.bitSetBreathable);
        assertEquals(1, loaded.breaches.size());
    }
}
