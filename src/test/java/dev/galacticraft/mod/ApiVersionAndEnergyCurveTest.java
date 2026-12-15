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

import dev.galacticraft.api.GalacticraftApi;
import dev.galacticraft.mod.config.ConfigImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiVersionAndEnergyCurveTest {
    @Test
    void apiSemanticVersionAndCompatibility() {
        assertEquals(5, GalacticraftApi.MAJOR);
        assertTrue(GalacticraftApi.VERSION.startsWith(GalacticraftApi.MAJOR + "." + GalacticraftApi.MINOR + "." + GalacticraftApi.PATCH));
        assertTrue(GalacticraftApi.isCompatible(GalacticraftApi.MAJOR, 0));
        assertTrue(GalacticraftApi.isCompatible(GalacticraftApi.MAJOR, GalacticraftApi.MINOR));
        assertFalse(GalacticraftApi.isCompatible(GalacticraftApi.MAJOR + 1, 0));
        assertFalse(GalacticraftApi.isCompatible(GalacticraftApi.MAJOR, GalacticraftApi.MINOR + 1));
    }

    @Test
    void energyCurveIsGeometricAndAlignedWithGridDefaults(@TempDir Path tempDir) {
        long t1 = Constant.Energy.T1_MACHINE_ENERGY_USAGE;
        long t2 = Constant.Energy.T2_MACHINE_ENERGY_USAGE;
        long t3 = Constant.Energy.T3_MACHINE_ENERGY_USAGE;
        long t4 = Constant.Energy.T4_MACHINE_ENERGY_USAGE;

        assertEquals(60L, t1);
        assertEquals(120L, t2);
        assertEquals(240L, t3);
        assertEquals(480L, t4);

        ConfigImpl defaults = new ConfigImpl(tempDir.resolve("defaults.json").toFile());
        // A single coal generator (120 gJ/t) powers 2x T1 machines or 1x T2 machine
        assertTrue(defaults.coalGeneratorEnergyProductionRate() >= t1 * 2,
                "Coal generator should power at least two T1 machines");
        assertTrue(defaults.coalGeneratorEnergyProductionRate() >= t2,
                "Coal generator should power a single T2 machine");
        // Standard wire (128 gJ/t) carries T1 & T2; heavy wire (256 gJ/t) carries T3
        assertTrue(defaults.wireTransferLimit() >= t2,
                "Standard wire transfer limit must support T2 machines");
        assertTrue(defaults.heavyWireTransferLimit() >= t3,
                "Heavy wire transfer limit must support T3 machines");
        // Default machine config rates pick up the calibrated T1/T2 constants
        assertEquals(t1, defaults.oxygenSealerEnergyConsumptionRate());
        assertEquals(t1, defaults.circuitFabricatorEnergyConsumptionRate());
        assertEquals(t2, defaults.refineryEnergyConsumptionRate());
        assertEquals(t2, defaults.electricCompressorEnergyConsumptionRate());
    }
}
