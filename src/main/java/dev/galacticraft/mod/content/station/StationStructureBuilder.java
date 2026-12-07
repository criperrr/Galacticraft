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

package dev.galacticraft.mod.content.station;

import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.machine.configuration.IOFace;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.api.block.PipeShapedBlock;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.AbstractSolarPanelBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity;
import dev.galacticraft.mod.content.block.entity.networked.WireBlockEntity;
import dev.galacticraft.mod.content.block.machine.SimpleMultiBlockMachineBlock;
import dev.galacticraft.mod.content.block.station.DockingPortBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.ByteTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Constructs the upgraded ISS-style orbital starter hub (pressurized core, Gravity Normalizer,
 * Oxygen Sealer, connected solar power bus, full-block cupola skylight, airlock, and horizontal Docking Port).
 */
public final class StationStructureBuilder {
    public static final BlockPos DEFAULT_ORIGIN = new BlockPos(5, 60, 1);
    public static final BlockPos DEFAULT_SPAWN = new BlockPos(10, 62, 6);
    public static final BlockPos DEFAULT_DOCKING_PORT = new BlockPos(16, 63, 6);

    private StationStructureBuilder() {
    }

    /**
     * Places the upgraded ISS starter station core with center floor at {@code (10, 61, 6)}
     * and horizontal docking collar facing EAST at {@code (16, 63, 6)}.
     */
    public static void placeStarterCore(LevelWriter level, BlockPos origin) {
        BlockState hull = GCBlocks.TIN_DECORATION.block().defaultBlockState();
        BlockState trim = GCBlocks.TIN_DECORATION.detailedBlock().defaultBlockState();
        BlockState skylight = Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState();
        BlockState light = GCBlocks.GLOWSTONE_LANTERN.defaultBlockState();
        BlockState wire = GCBlocks.ALUMINUM_WIRE.defaultBlockState();
        BlockState sealableWire = GCBlocks.SEALABLE_ALUMINUM_WIRE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 1. Main pressurized hub shell: 11x5x11 (x: 0..10, y: 1..5, z: 0..10)
        for (int dx = 0; dx <= 10; dx++) {
            for (int dy = 1; dy <= 5; dy++) {
                for (int dz = 0; dz <= 10; dz++) {
                    boolean edgeX = dx == 0 || dx == 10;
                    boolean edgeY = dy == 1 || dy == 5;
                    boolean edgeZ = dz == 0 || dz == 10;
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);

                    if (edgeX || edgeY || edgeZ) {
                        boolean isWallWindowX = !edgeY && dy == 3 && edgeX && dz >= 3 && dz <= 7;
                        boolean isWallWindowZ = !edgeY && dy == 3 && edgeZ && dx >= 3 && dx <= 7 && dx != 5;
                        boolean isSkylight = dy == 5 && dx >= 4 && dx <= 6 && dz >= 4 && dz <= 6;
                        if (isSkylight) {
                            level.setBlock(cursor, skylight, Block.UPDATE_CLIENTS);
                        } else if (isWallWindowX) {
                            BlockState pane = GCBlocks.VACUUM_GLASS.defaultBlockState()
                                    .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z)
                                    .setValue(BlockStateProperties.NORTH, dz > 3)
                                    .setValue(BlockStateProperties.SOUTH, dz < 7);
                            level.setBlock(cursor, pane, Block.UPDATE_CLIENTS);
                        } else if (isWallWindowZ) {
                            BlockState pane = GCBlocks.VACUUM_GLASS.defaultBlockState()
                                    .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X)
                                    .setValue(BlockStateProperties.WEST, dx == 4 || dx == 7)
                                    .setValue(BlockStateProperties.EAST, dx == 3 || dx == 6);
                            level.setBlock(cursor, pane, Block.UPDATE_CLIENTS);
                        } else if ((edgeX && edgeZ) || (edgeY && (edgeX || edgeZ))) {
                            level.setBlock(cursor, trim, Block.UPDATE_CLIENTS);
                        } else {
                            level.setBlock(cursor, hull, Block.UPDATE_CLIENTS);
                        }
                    } else {
                        level.setBlock(cursor, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 2. Interior utilities: Gravity Normalizer, Oxygen Sealer, Station Controller, Lights
        level.setBlock(
                origin.offset(3, 2, 3),
                GCBlocks.GRAVITY_NORMALIZER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST),
                Block.UPDATE_CLIENTS
        );
        level.setBlock(
                origin.offset(3, 2, 7),
                GCBlocks.OXYGEN_SEALER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST),
                Block.UPDATE_CLIENTS
        );
        level.setBlock(
                origin.offset(5, 2, 2),
                GCBlocks.STATION_CONTROLLER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH),
                Block.UPDATE_CLIENTS
        );
        level.setBlock(origin.offset(2, 4, 2), light, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, 4, 2), light, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(2, 4, 8), light, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, 4, 8), light, Block.UPDATE_CLIENTS);

        // 3. West Airlock EVA egress frame (3x3 ring at x=0, y=2..4, z=4..6)
        for (int dy = 2; dy <= 4; dy++) {
            for (int dz = 4; dz <= 6; dz++) {
                boolean centerDoor = dy == 3 && dz == 5;
                BlockState airlockState = (dy == 4 && dz == 5)
                        ? GCBlocks.AIR_LOCK_CONTROLLER.defaultBlockState()
                        : (centerDoor ? air : GCBlocks.AIR_LOCK_FRAME.defaultBlockState());
                level.setBlock(origin.offset(0, dy, dz), airlockState, Block.UPDATE_CLIENTS);
            }
        }
        // Small exterior EVA porch at x=-2..-1
        for (int dx = -2; dx <= -1; dx++) {
            for (int dz = 4; dz <= 6; dz++) {
                level.setBlock(origin.offset(dx, 1, dz), trim, Block.UPDATE_CLIENTS);
            }
        }

        // 4. East Horizontal Docking Collar (x=10..11, y=2..4, z=4..6) + DockingPortBlock at (11, 3, 5) facing EAST
        for (int dy = 2; dy <= 4; dy++) {
            for (int dz = 4; dz <= 6; dz++) {
                level.setBlock(origin.offset(10, dy, dz), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(11, dy, dz), trim, Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(origin.offset(10, 3, 5), air, Block.UPDATE_CLIENTS);
        level.setBlock(
                origin.offset(11, 3, 5),
                GCBlocks.DOCKING_PORT.defaultBlockState().setValue(DockingPortBlock.FACING, Direction.EAST),
                Block.UPDATE_CLIENTS
        );

        // 5. North & South Solar Truss Wings with continuous power bus routed through sealable hull feedthroughs
        for (int side : new int[]{-1, 1}) {
            int wallZ = side < 0 ? 0 : 10;
            int baseZ = side < 0 ? -1 : 11;
            int panelZ = baseZ + side * 4;

            // Airtight wall feedthrough at (5, 3, wallZ)
            level.setBlock(origin.offset(5, 3, wallZ), sealableWire, Block.UPDATE_CLIENTS);

            // Truss spine & wire conduit out to solar cross-bar
            for (int dist = 0; dist < 5; dist++) {
                int z = baseZ + side * dist;
                level.setBlock(origin.offset(5, 2, z), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(5, 3, z), wire, Block.UPDATE_CLIENTS);
            }

            // Cross-bar supporting twin solar panels + connecting wire between both panels and spine
            for (int dx = 3; dx <= 7; dx++) {
                level.setBlock(origin.offset(dx, 2, panelZ), trim, Block.UPDATE_CLIENTS);
                if (dx >= 4 && dx <= 6) {
                    level.setBlock(origin.offset(dx, 3, panelZ), wire, Block.UPDATE_CLIENTS);
                }
            }
            level.setBlock(origin.offset(3, 3, panelZ), GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(7, 3, panelZ), GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        // 6. Interior power bus connecting North & South wall feedthroughs directly to GravityNormalizer & OxygenSealer
        // North branch: (5,3,1) -> (5,2,1) -> (4,2,1) -> (3,2,1) -> (3,2,2) -> GravityNormalizer (3,2,3)
        level.setBlock(origin.offset(5, 3, 1), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, 2, 1), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, 2, 1), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 2, 1), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 2, 2), wire, Block.UPDATE_CLIENTS);

        // South branch: (5,3,9) -> (5,2,9) -> (4,2,9) -> (3,2,9) -> (3,2,8) -> OxygenSealer (3,2,7)
        level.setBlock(origin.offset(5, 3, 9), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, 2, 9), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, 2, 9), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 2, 9), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 2, 8), wire, Block.UPDATE_CLIENTS);

        // Interior tie line linking GravityNormalizer (3,2,3) and OxygenSealer (3,2,7) into one grid
        level.setBlock(origin.offset(3, 2, 4), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 2, 5), wire, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 2, 6), wire, Block.UPDATE_CLIENTS);
    }

    /**
     * Refreshes all wire/conduit connections inside the starter core on a live {@link ServerLevel},
     * promotes chunkgen-pending station block entities (including the docking port), builds solar
     * panel multiblock parts, configures machine energy IO faces, ensures the starter
     * {@code StationController} has its pre-loaded full battery, and rebuilds live wire networks.
     */
    public static void refreshStarterCoreConnections(ServerLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // Pass 1: promote block entities, finish solar multiblocks, and configure machine IO faces BEFORE wiring.
        for (int dx = 0; dx <= 11; dx++) {
            for (int dy = 2; dy <= 4; dy++) {
                for (int dz = -5; dz <= 15; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (!state.hasBlockEntity() || state.getBlock() instanceof PipeShapedBlock<?>) {
                        continue;
                    }
                    BlockPos pos = cursor.immutable();
                    var be = level.getBlockEntity(pos);
                    if (be instanceof AbstractSolarPanelBlockEntity solar) {
                        if (state.getBlock() instanceof SimpleMultiBlockMachineBlock multi
                                && level.getBlockState(pos.above()).isAir()) {
                            multi.onMultiBlockPlaced(level, pos, state);
                        }
                        configureNonFrontFacesIfUnset(solar, ResourceType.ENERGY, ResourceFlow.OUTPUT, true);
                    } else if (be instanceof OxygenSealerBlockEntity sealer) {
                        configureNonFrontFacesIfUnset(sealer, ResourceType.ANY, ResourceFlow.INPUT, true);
                    } else if (be instanceof GravityNormalizerBlockEntity grav) {
                        configureNonFrontFacesIfUnset(grav, ResourceType.ENERGY, ResourceFlow.INPUT, true);
                    } else if (be instanceof StationControllerBlockEntity controller) {
                        if (state.getBlock() instanceof dev.galacticraft.mod.api.block.MultiBlockBase multi
                                && level.getBlockState(pos.above()).isAir()) {
                            multi.onMultiBlockPlaced(level, pos, state);
                        }
                        controller.ensureDefaultFullBattery();
                    }
                }
            }
        }

        // Pass 2: connect all aluminum & sealable wires and force live WireNetwork discovery.
        for (int dx = 0; dx <= 11; dx++) {
            for (int dy = 2; dy <= 4; dy++) {
                for (int dz = -5; dz <= 15; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (state.getBlock() instanceof PipeShapedBlock<?> pipe) {
                        BlockPos pos = cursor.immutable();
                        pipe.refreshConnections(level, pos, state);
                        if (level.getBlockEntity(pos) instanceof WireBlockEntity wire && wire.getNetwork() == null) {
                            wire.forceCreateNetwork();
                        }
                    }
                }
            }
        }
    }

    private static void configureNonFrontFacesIfUnset(
            MachineBlockEntity machine,
            ResourceType type,
            ResourceFlow flow,
            boolean skipTop
    ) {
        boolean anyConfigured = false;
        for (BlockFace face : BlockFace.values()) {
            if (machine.getIOConfig().get(face).getType() != ResourceType.NONE) {
                anyConfigured = true;
                break;
            }
        }
        if (anyConfigured) {
            return;
        }
        byte packed = IOFace.pack(type, flow);
        for (BlockFace face : BlockFace.values()) {
            if (face == BlockFace.FRONT || (skipTop && face == BlockFace.TOP)) {
                continue;
            }
            machine.getIOConfig().get(face).readTag(ByteTag.valueOf(packed));
        }
        machine.setChanged();
        if (machine.getLevel() != null) {
            BlockState st = machine.getBlockState();
            machine.getLevel().sendBlockUpdated(machine.getBlockPos(), st, st, Block.UPDATE_CLIENTS);
        }
    }
}
