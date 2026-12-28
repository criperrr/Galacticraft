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
import dev.galacticraft.mod.content.block.platform.CampusLabSlotState;
import dev.galacticraft.mod.content.block.platform.CampusLabType;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.content.item.CampusLabKitItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit tests for the kept Campus Lab 11x11 infrastructure:
 * difficulty-scaled 120s construction durations, {@link CampusLabSlotState} lifecycle and NBT
 * roundtrips, and O(1) external wall I/O port resolution across all facings.
 */
class CampusLabInfraUnitTest {
    private static final BlockPos PAD_CENTER = new BlockPos(100, 64, -200);

    @Test
    void constructionDurationAndSlotLifecycleRoundtripNbt() {
        assertEquals(1200, CampusLabKitItem.scaledConstructionTicks(GCModDifficulty.EASY, false));
        assertEquals(2400, CampusLabKitItem.scaledConstructionTicks(GCModDifficulty.NORMAL, false));
        assertEquals(7200, CampusLabKitItem.scaledConstructionTicks(GCModDifficulty.HARDCORE, false));
        assertEquals(0, CampusLabKitItem.scaledConstructionTicks(GCModDifficulty.HARDCORE, true));

        CampusLabSlotState state = new CampusLabSlotState();
        assertTrue(state.isEmpty());
        assertFalse(state.isOperational());

        state.beginInstall(4);
        assertTrue(state.isWorkInProgress());
        assertFalse(state.isOperational());
        assertFalse(state.tickWork());
        assertFalse(state.tickWork());

        CompoundTag savedInstalling = state.save();
        CampusLabSlotState restored = new CampusLabSlotState();
        restored.load(savedInstalling);
        assertEquals(CampusLabSlotState.WorkState.INSTALLING, restored.workState());
        assertEquals(2, restored.workProgressTicks());
        assertEquals(4, restored.workTotalTicks());

        assertFalse(restored.tickWork());
        assertTrue(restored.tickWork());

        restored.setInstalled();
        assertTrue(restored.isOperational());
        assertFalse(restored.isWorkInProgress());

        restored.beginRemove(10);
        assertEquals(CampusLabSlotState.WorkState.REMOVING, restored.workState());
        assertFalse(restored.isOperational());
        restored.restoreInstalled();
        assertTrue(restored.isOperational());
    }

    @Test
    void externalIoPortsResolveInConstantTimeAcrossAllLabsAndFacings() {
        int totalPorts = 0;
        for (CampusLabType lab : CampusLabType.values()) {
            PlatformCollisionRegistry.CampusLabCollisionMap map = PlatformCollisionRegistry.getCampusLab(lab);
            assertFalse(map.ioPorts().isEmpty(), "Expected external I/O ports for " + lab);
            for (PlatformCollisionRegistry.CampusLabIoPortSpec port : map.ioPorts()) {
                totalPorts++;
                for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                    BlockPos worldPort = PlatformBlueprint.toWorldPos(PAD_CENTER, facing, port.localPos());
                    PlatformCollisionRegistry.ResolvedCampusLabIoPort resolved =
                            PlatformCollisionRegistry.resolveCampusLabIoPort(facing, PAD_CENTER, worldPort, lab.bitMask());
                    assertNotNull(resolved, "External I/O port failed to resolve: " + lab + "/" + port.portType() + " facing " + facing);
                    assertEquals(lab, resolved.lab());
                    assertEquals(port.portType(), resolved.spec().portType());
                }
            }
        }
        assertEquals(12, totalPorts, "Expected 3 external I/O ports (energy/fluid/item) per each of the 4 Campus Labs");
    }
}
