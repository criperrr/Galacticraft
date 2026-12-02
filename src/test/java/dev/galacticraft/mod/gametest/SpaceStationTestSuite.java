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

package dev.galacticraft.mod.gametest;

import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity;
import dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity;
import dev.galacticraft.mod.content.block.station.DockingPortBlock;
import dev.galacticraft.mod.content.station.StationStructureBuilder;
import dev.galacticraft.mod.gravity.GravityFieldEntry;
import dev.galacticraft.mod.gravity.GravityFieldManager;
import dev.galacticraft.mod.gravity.GravityMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class SpaceStationTestSuite implements GalacticraftGameTest {

    @GameTest(template = EMPTY_STRUCTURE)
    public void gravityNormalizerInverseRadiusAndCleanupTest(GameTestHelper helper) {
        BlockPos relPos = new BlockPos(3, 2, 3);
        BlockPos absPos = helper.absolutePos(relPos);
        ServerLevel level = helper.getLevel();

        helper.setBlock(relPos, GCBlocks.GRAVITY_NORMALIZER);
        if (!(level.getBlockEntity(absPos) instanceof GravityNormalizerBlockEntity be)) {
            throw new GameTestAssertException("GravityNormalizerBlockEntity was not created!");
        }

        be.energyStorage().setEnergy(50_000L);
        be.applyConfiguration(GravityMode.APPROXIMATE_RADIUS.id(), 2.00F, 32.0F, true);

        helper.runAfterDelay(3, () -> {
            GravityFieldEntry highG = GravityFieldManager.getField(level, absPos);
            if (highG == null) {
                throw new GameTestAssertException("Expected active gravity field after ticking powered GravityNormalizer!");
            }
            if (Math.abs(highG.activeRadius() - 8.0F) > 0.05F) {
                throw new GameTestAssertException("Expected inverse max radius 8.0 at 2.00g, got: " + highG.activeRadius());
            }
            float sampled = GravityFieldLookup.getEffectiveGravity(level, absPos.getX() + 0.5, absPos.getY() + 1.5, absPos.getZ() + 0.5);
            if (Math.abs(sampled - 2.00F) > 0.05F) {
                throw new GameTestAssertException("Expected effective gravity 2.00g near generator, got: " + sampled);
            }

            // Switch to 0.50g -> max radius must expand inversely to 32.0
            be.applyConfiguration(GravityMode.APPROXIMATE_RADIUS.id(), 0.50F, 32.0F, false);
        });

        helper.runAfterDelay(6, () -> {
            GravityFieldEntry lowG = GravityFieldManager.getField(level, absPos);
            if (lowG == null || Math.abs(lowG.activeRadius() - 32.0F) > 0.05F) {
                throw new GameTestAssertException("Expected inverse max radius 32.0 at 0.50g, got: " + (lowG != null ? lowG.activeRadius() : "null"));
            }

            // Removing the block must unregister the field cleanly
            helper.setBlock(relPos, Blocks.AIR);
            if (GravityFieldManager.getField(level, absPos) != null) {
                throw new GameTestAssertException("Gravity field was not removed after breaking GravityNormalizer!");
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void dockingPortCorridorValidationTest(GameTestHelper helper) {
        // Place high above the ground-level GameTest batch layer so the 12-block corridor never touches sibling tests.
        BlockPos absPos = helper.absolutePos(new BlockPos(1, 30, 3));
        ServerLevel level = helper.getLevel();
        BlockPos blockInCorridor = absPos.relative(Direction.EAST, 4);

        try {
            level.setBlock(absPos, GCBlocks.DOCKING_PORT.defaultBlockState().setValue(DockingPortBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
            if (!(level.getBlockEntity(absPos) instanceof DockingPortBlockEntity port)) {
                throw new GameTestAssertException("DockingPortBlockEntity was not created!");
            }

            if (!port.isApproachCorridorClear(level, 3, 12)) {
                throw new GameTestAssertException("Empty approach corridor ahead of DockingPort reported obstructed!");
            }

            // Place an obstruction inside the 3x3x12 corridor
            level.setBlock(blockInCorridor, Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
            if (port.isApproachCorridorClear(level, 3, 12)) {
                throw new GameTestAssertException("Obstructed approach corridor ahead of DockingPort reported clear!");
            }

            // Clear obstruction and verify lookup discovers the port
            level.setBlock(blockInCorridor, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            DockingPortBlockEntity found = DockingPortBlockEntity.findAvailableDockingPort(level, absPos, 1);
            if (found == null || !found.getBlockPos().equals(absPos)) {
                throw new GameTestAssertException("findAvailableDockingPort failed to locate clear DockingPort!");
            }
            helper.succeed();
        } finally {
            level.setBlock(blockInCorridor, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(absPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void starterStationCorePlacementTest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Place well above ground-level GameTest boxes and clean up afterward so sibling tests are untouched.
        BlockPos origin = helper.absolutePos(new BlockPos(0, 60, 0));
        try {
            StationStructureBuilder.placeStarterCore(level, origin);
            StationStructureBuilder.refreshStarterCoreConnections(level, origin);

            if (!level.getBlockState(origin.offset(3, 2, 3)).is(GCBlocks.GRAVITY_NORMALIZER)) {
                throw new GameTestAssertException("Starter station core missing GravityNormalizer!");
            }
            if (!level.getBlockState(origin.offset(3, 2, 7)).is(GCBlocks.OXYGEN_SEALER)) {
                throw new GameTestAssertException("Starter station core missing OxygenSealer!");
            }
            if (!level.getBlockState(origin.offset(5, 3, 0)).is(GCBlocks.SEALABLE_ALUMINUM_WIRE)) {
                throw new GameTestAssertException("Starter station core missing North sealable power feedthrough!");
            }
            if (!(level.getBlockEntity(origin.offset(5, 3, -2)) instanceof dev.galacticraft.mod.content.block.entity.networked.WireBlockEntity wire)) {
                throw new GameTestAssertException("Starter station solar truss wire BlockEntity missing!");
            }
            boolean anyConnected = false;
            for (boolean conn : wire.getConnections()) {
                if (conn) {
                    anyConnected = true;
                    break;
                }
            }
            if (!anyConnected) {
                throw new GameTestAssertException("Starter station solar truss wire was not connected after refreshStarterCoreConnections!");
            }
            if (!level.getBlockState(origin.offset(11, 3, 5)).is(GCBlocks.DOCKING_PORT)) {
                throw new GameTestAssertException("Starter station core missing horizontal DockingPort!");
            }
            if (!level.getBlockState(origin.offset(5, 2, 2)).is(GCBlocks.STATION_CONTROLLER)) {
                throw new GameTestAssertException("Starter station core missing StationController!");
            }
            if (!(level.getBlockEntity(origin.offset(5, 2, 2)) instanceof dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity controller)) {
                throw new GameTestAssertException("StationControllerBlockEntity missing in starter core!");
            }
            var batterySlot = controller.itemStorage().slot(dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity.CHARGE_SLOT);
            if (batterySlot.isEmpty() || batterySlot.getResource() != dev.galacticraft.mod.content.item.GCItems.BATTERY) {
                throw new GameTestAssertException("Starter StationController must be pre-loaded with a full battery!");
            }
            if (controller.energyStorage().getAmount() <= 0L) {
                throw new GameTestAssertException("Starter StationController did not draw initial power from its pre-loaded full battery!");
            }

            // Verify Fabric EnergyStorage.SIDED is registered for GravityNormalizer, StationController, and Solar Panels
            BlockPos gravPos = origin.offset(3, 2, 3);
            BlockPos ctrlPos = origin.offset(5, 2, 2);
            BlockPos northSolarPos = origin.offset(3, 3, -5);
            if (team.reborn.energy.api.EnergyStorage.SIDED.find(level, gravPos, Direction.NORTH) == null) {
                throw new GameTestAssertException("GravityNormalizer did not expose EnergyStorage.SIDED on non-front face!");
            }
            if (team.reborn.energy.api.EnergyStorage.SIDED.find(level, ctrlPos, Direction.NORTH) == null) {
                throw new GameTestAssertException("StationController did not expose EnergyStorage.SIDED on non-front face!");
            }
            if (team.reborn.energy.api.EnergyStorage.SIDED.find(level, northSolarPos, Direction.EAST) == null) {
                throw new GameTestAssertException("Starter BasicSolarPanel did not expose EnergyStorage.SIDED toward truss wire!");
            }

            // Verify solar panel multiblock rod was created and wires physically connect to solar panel, GravityNormalizer, and StationController
            if (!level.getBlockState(northSolarPos.above()).is(GCBlocks.SOLAR_PANEL_PART)) {
                throw new GameTestAssertException("Starter BasicSolarPanel multiblock parts were not placed!");
            }
            if (!(level.getBlockEntity(origin.offset(4, 3, -5)) instanceof dev.galacticraft.mod.content.block.entity.networked.WireBlockEntity solarWire)
                    || !solarWire.getConnections()[Direction.WEST.get3DDataValue()]) {
                throw new GameTestAssertException("Solar truss wire at (4,3,-5) did not connect WEST to BasicSolarPanel!");
            }
            if (!(level.getBlockEntity(origin.offset(5, 2, 1)) instanceof dev.galacticraft.mod.content.block.entity.networked.WireBlockEntity ctrlWire)
                    || !ctrlWire.getConnections()[Direction.SOUTH.get3DDataValue()]) {
                throw new GameTestAssertException("Interior wire at (5,2,1) did not connect SOUTH to StationController!");
            }
            if (!(level.getBlockEntity(origin.offset(3, 2, 2)) instanceof dev.galacticraft.mod.content.block.entity.networked.WireBlockEntity gravWire)
                    || !gravWire.getConnections()[Direction.SOUTH.get3DDataValue()]) {
                throw new GameTestAssertException("Interior wire at (3,2,2) did not connect SOUTH to GravityNormalizer!");
            }
            helper.succeed();
        } finally {
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int dx = -3; dx <= 12; dx++) {
                for (int dy = 0; dy <= 6; dy++) {
                    for (int dz = -6; dz <= 16; dz++) {
                        cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        if (!level.getBlockState(cursor).isAir()) {
                            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void stationControllerPowerGatingTest(GameTestHelper helper) {
        BlockPos relPos = new BlockPos(3, 2, 3);
        BlockPos absPos = helper.absolutePos(relPos);
        ServerLevel level = helper.getLevel();

        helper.setBlock(relPos, GCBlocks.STATION_CONTROLLER);
        if (!(level.getBlockEntity(absPos) instanceof dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity controller)) {
            throw new GameTestAssertException("StationControllerBlockEntity was not created!");
        }

        // Unpowered controller must stay locked
        controller.energyStorage().setEnergy(0L);
        helper.runAfterDelay(2, () -> {
            if (controller.isPowered()) {
                throw new GameTestAssertException("StationController should remain locked (unpowered) with 0 energy!");
            }
            // Supply default full battery and verify it powers on
            controller.ensureDefaultFullBattery();
        });

        helper.runAfterDelay(5, () -> {
            if (!controller.isPowered()) {
                throw new GameTestAssertException("StationController did not power on after pre-loading full battery!");
            }
            helper.succeed();
        });
    }
}
