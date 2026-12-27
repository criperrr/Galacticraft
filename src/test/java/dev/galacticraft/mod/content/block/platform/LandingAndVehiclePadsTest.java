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

import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit tests verifying Phase 5 rules for {@link LandingPadTerminalBlockEntity} and
 * {@link VehiclePadTerminalBlockEntity}: allowed upgrade families, strict tier caps (including
 * hard {@code Mk II} cap on Vehicle Pads), lateral I/O port layouts, and Phase 1 collision maps
 * excluding outward I/O connection cells.
 */
class LandingAndVehiclePadsTest {
    @Test
    void landingPadEnforcesAllowedFamiliesAndSizeTierCaps() {
        assertTrue(LandingPadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.PROPELLANT));
        assertTrue(LandingPadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.TELEMETRY));
        assertTrue(LandingPadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.SAFETY));

        assertFalse(LandingPadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.ASSEMBLY));
        assertFalse(LandingPadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.MAINTENANCE));
        assertFalse(LandingPadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.POWER_LOGISTICS));

        assertEquals(PlatformUpgradeTier.MK1, LandingPadTerminalBlockEntity.maxUpgradeTierForSize(PlatformSize.SIZE_1X1));
        assertEquals(PlatformUpgradeTier.MK1, LandingPadTerminalBlockEntity.maxUpgradeTierForSize(PlatformSize.SIZE_3X3));
        assertEquals(PlatformUpgradeTier.MK2, LandingPadTerminalBlockEntity.maxUpgradeTierForSize(PlatformSize.SIZE_5X5));
        assertEquals(PlatformUpgradeTier.MK3, LandingPadTerminalBlockEntity.maxUpgradeTierForSize(PlatformSize.SIZE_7X7));
        assertEquals(PlatformUpgradeTier.MK3, LandingPadTerminalBlockEntity.maxUpgradeTierForSize(PlatformSize.SIZE_9X9));
        assertEquals(PlatformUpgradeTier.MK3, LandingPadTerminalBlockEntity.maxUpgradeTierForSize(PlatformSize.SIZE_11X11));
        assertEquals(2, LandingPadTerminalBlockEntity.MAX_UPGRADE_SLOTS);
    }

    @Test
    void vehiclePadEnforcesAllowedFamiliesAndHardMk2Cap() {
        assertTrue(VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.POWER_LOGISTICS));
        assertTrue(VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.MAINTENANCE));

        assertFalse(VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.ASSEMBLY));
        assertFalse(VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.PROPELLANT));
        assertFalse(VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.SAFETY));
        assertFalse(VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(PlatformUpgradeFamily.TELEMETRY));

        assertEquals(3, VehiclePadSize.SIZE_3X3.deckWidth());
        assertEquals(PlatformUpgradeTier.MK1, VehiclePadTerminalBlockEntity.maxUpgradeTierForSize(VehiclePadSize.SIZE_3X3));
        assertEquals(5, VehiclePadSize.SIZE_5X5.deckWidth());
        assertEquals(PlatformUpgradeTier.MK2, VehiclePadTerminalBlockEntity.maxUpgradeTierForSize(VehiclePadSize.SIZE_5X5));
        assertEquals(2, VehiclePadTerminalBlockEntity.MAX_UPGRADE_SLOTS);
    }

    @Test
    void landingPadAndVehiclePadCollisionMapsLoadAndExcludeOutwardIoCells() {
        for (PlatformSize size : List.of(PlatformSize.SIZE_3X3, PlatformSize.SIZE_5X5, PlatformSize.SIZE_7X7)) {
            String key = "landing_pad_" + size.getSerializedName();
            List<PlatformBlueprint.IoPort> ports = LandingPadTerminalBlockEntity.computeIoPortsForSize(size);
            assertEquals(4, ports.size(), "LandingPad must define 4 lateral I/O ports");

            List<PlatformCollisionRegistry.CollisionVoxel> voxels = PlatformCollisionRegistry.getByModelKey(key, ports);
            assertFalse(voxels.isEmpty(), "Expected pre-baked collision map for " + key);

            Set<BlockPos> voxelPositions = new HashSet<>();
            for (PlatformCollisionRegistry.CollisionVoxel v : voxels) {
                voxelPositions.add(v.localPos());
            }
            for (PlatformBlueprint.IoPort port : ports) {
                BlockPos outward = port.localPos().relative(port.localOutwardFacing());
                assertFalse(voxelPositions.contains(outward),
                        "Outward I/O cell " + outward + " must remain free of collision proxies on " + key);
            }
        }

        for (VehiclePadSize size : VehiclePadSize.values()) {
            List<PlatformBlueprint.IoPort> ports = VehiclePadTerminalBlockEntity.computeIoPortsForSize(size);
            assertEquals(2, ports.size(), "VehiclePad must define ENERGY + CARGO lateral I/O ports");
            assertEquals(PlatformIoPortType.ENERGY, ports.get(0).portType());
            assertEquals(PlatformIoPortType.CARGO, ports.get(1).portType());

            List<PlatformCollisionRegistry.CollisionVoxel> voxels = PlatformCollisionRegistry.getByModelKey(size.modelKey(), ports);
            assertFalse(voxels.isEmpty(), "Expected pre-baked collision map for " + size.modelKey());

            Set<BlockPos> voxelPositions = new HashSet<>();
            for (PlatformCollisionRegistry.CollisionVoxel v : voxels) {
                voxelPositions.add(v.localPos());
            }
            for (PlatformBlueprint.IoPort port : ports) {
                BlockPos outward = port.localPos().relative(port.localOutwardFacing());
                assertFalse(voxelPositions.contains(outward),
                        "Outward I/O cell " + outward + " must remain free of collision proxies on " + size.modelKey());
            }
        }
    }
}
