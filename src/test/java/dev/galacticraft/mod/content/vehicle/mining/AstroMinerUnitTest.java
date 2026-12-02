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

package dev.galacticraft.mod.content.vehicle.mining;

import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleDerivedStats;
import dev.galacticraft.api.vehicle.VehicleDomain;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.api.vehicle.ai.VehicleMissionRole;
import dev.galacticraft.mod.world.gen.custom.AsteroidChunkGenerator;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure JUnit 5 verification tests for the Modular Astro Miner API, required AI Core / optional
 * pilot seat hardpoint validation, mining laser derived stats, and 3D cell key packing.
 */
class AstroMinerUnitTest {

    @Test
    void astroMinerPresetComputesValidSpaceMinerStats() {
        VehicleConfiguration preset = VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_ASTRO_MINER);
        VehicleDerivedStats stats = VehicleRegistry.computeStats(preset);

        assertEquals(VehicleDomain.SPACE_MINER, stats.domain());
        assertTrue(stats.isSpaceMiner());
        assertTrue(stats.isDrivable(), "Complete Astro Miner preset must be drivable");
        assertTrue(stats.hasAiCore(), "Astro Miner requires AI Core");
        assertTrue(stats.hasMiningTool(), "Astro Miner requires Mining Laser");
        assertTrue(stats.hasPilotSeat(), "Preset includes optional pilot seat");
        assertTrue(stats.totalVacuumThrustN() >= 16_000.0, "4x Ion Thrusters should provide >= 16 kN thrust");
        assertEquals(18.0, stats.miningBlocksPerSecond(), 0.01);
        assertEquals(14.0, stats.miningLaserRange(), 0.01);
        assertEquals(4, stats.totalCargoSlots(), "2x Ore Hopper Bays should provide 4 compact cargo slots by default");
        assertTrue(stats.missingRequiredHardpoints().isEmpty());
    }

    @Test
    void astroMinerRequiresAiCoreButPilotSeatIsOptional() {
        VehicleConfiguration preset = VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_ASTRO_MINER);

        // Removing optional pilot seat must STILL be drivable (autonomous-only build)
        Map<String, net.minecraft.resources.ResourceLocation> noSeatParts = new LinkedHashMap<>(preset.installedParts());
        noSeatParts.remove("seat_pilot");
        VehicleDerivedStats noSeatStats = VehicleRegistry.computeStats(
                new VehicleConfiguration(preset.chassisId(), noSeatParts, preset.paintColor(), preset.storedEnergy(), 0L)
        );
        assertTrue(noSeatStats.isDrivable(), "Astro Miner must be drivable without optional pilot seat");
        assertFalse(noSeatStats.hasPilotSeat());
        assertTrue(noSeatStats.hasAiCore());

        // Removing required AI Core must make it non-drivable
        Map<String, net.minecraft.resources.ResourceLocation> noAiParts = new LinkedHashMap<>(preset.installedParts());
        noAiParts.remove("ai_core_slot");
        VehicleDerivedStats noAiStats = VehicleRegistry.computeStats(
                new VehicleConfiguration(preset.chassisId(), noAiParts, preset.paintColor(), preset.storedEnergy(), 0L)
        );
        assertFalse(noAiStats.isDrivable(), "Astro Miner must NOT be drivable without required AI Core");
        assertTrue(noAiStats.missingRequiredHardpoints().contains("ai_core_slot"));

        // Upgrading to Plasma Mining Laser boosts mining speed & range
        Map<String, net.minecraft.resources.ResourceLocation> plasmaParts = new LinkedHashMap<>(preset.installedParts());
        plasmaParts.put("mining_laser", VehicleRegistry.PART_PLASMA_MINING_LASER);
        VehicleDerivedStats plasmaStats = VehicleRegistry.computeStats(
                new VehicleConfiguration(preset.chassisId(), plasmaParts, preset.paintColor(), preset.storedEnergy(), 0L)
        );
        assertEquals(38.0, plasmaStats.miningBlocksPerSecond(), 0.01);
        assertEquals(18.0, plasmaStats.miningLaserRange(), 0.01);
    }

    @Test
    void asteroidCellKeyPackUnpackRoundTripsSignedCoordinates() {
        int[][] coords = {
                {0, 0, 0},
                {1234, 5, -9876},
                {-500_000, -12, 500_000},
                {8_000_000, 32000, -8_000_000},
                {-1, -1, -1}
        };
        for (int[] c : coords) {
            long packed = AsteroidChunkGenerator.packCellKey(c[0], c[1], c[2]);
            assertEquals(c[0], AsteroidChunkGenerator.unpackCellX(packed));
            assertEquals(c[1], AsteroidChunkGenerator.unpackCellY(packed));
            assertEquals(c[2], AsteroidChunkGenerator.unpackCellZ(packed));
        }
        assertEquals("asteroid_miner", VehicleMissionRole.ASTEROID_MINER.getSerializedName());
    }

    @Test
    void allVehicleBenchRecipesFitInFourInputSlotsAndAiCoreIsVisibleFirst() {
        var all = dev.galacticraft.mod.content.vehicle.VehicleFabricatorRecipes.ALL;
        assertFalse(all.isEmpty());
        for (var bp : all) {
            assertTrue(bp.costs().size() <= 4,
                    "Blueprint " + bp.id() + " has " + bp.costs().size() + " ingredients, exceeding 4 input slots");
        }
        var accessories = dev.galacticraft.mod.content.vehicle.VehicleFabricatorRecipes.forCategory(
                dev.galacticraft.api.vehicle.VehicleBenchCategory.ACCESSORIES
        );
        assertFalse(accessories.isEmpty());
        assertEquals(VehicleRegistry.PART_AI_CORE, accessories.getFirst().id(),
                "AI Core Module must be immediately visible at top of Avionics & Accessories bench");
    }
}
