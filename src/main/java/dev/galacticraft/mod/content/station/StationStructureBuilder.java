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

import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.station.DockingPortBlock;
import dev.galacticraft.mod.content.block.station.StationExpansionTerminalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Constructs the upgraded ISS-style orbital starter hub (pressurized core, Gravity Normalizer,
 * Oxygen Sealer, Station Expansion Terminal, solar truss wings, airlock, and horizontal Docking Port)
 * and prefabricated expansion modules.
 */
public final class StationStructureBuilder {
    public static final BlockPos DEFAULT_ORIGIN = new BlockPos(5, 60, 1);
    public static final BlockPos DEFAULT_SPAWN = new BlockPos(10, 62, 6);
    public static final BlockPos DEFAULT_DOCKING_PORT = new BlockPos(16, 63, 6);

    private static final Direction[] CARDINALS = new Direction[]{
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private StationStructureBuilder() {
    }

    /**
     * Places the upgraded ISS starter station core with center floor at {@code (10, 61, 6)}
     * and horizontal docking collar facing EAST at {@code (16, 63, 6)}.
     */
    public static void placeStarterCore(LevelWriter level, BlockPos origin) {
        BlockState hull = GCBlocks.TIN_DECORATION.block().defaultBlockState();
        BlockState trim = GCBlocks.TIN_DECORATION.detailedBlock().defaultBlockState();
        BlockState glass = GCBlocks.VACUUM_GLASS.defaultBlockState();
        BlockState light = GCBlocks.GLOWSTONE_LANTERN.defaultBlockState();
        BlockState wire = GCBlocks.ALUMINUM_WIRE.defaultBlockState();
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
                        boolean isWindow = !edgeY && dy == 3 && ((edgeX && dz >= 3 && dz <= 7) || (edgeZ && dx >= 3 && dx <= 7));
                        boolean isSkylight = dy == 5 && dx >= 4 && dx <= 6 && dz >= 4 && dz <= 6;
                        if (isWindow || isSkylight) {
                            level.setBlock(cursor, glass, Block.UPDATE_CLIENTS);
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

        // 2. Interior utilities: Gravity Normalizer, Oxygen Sealer, Station Expansion Terminal, Lights
        level.setBlock(origin.offset(3, 2, 3), GCBlocks.GRAVITY_NORMALIZER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 2, 7), GCBlocks.OXYGEN_SEALER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(
                origin.offset(5, 2, 2),
                GCBlocks.STATION_EXPANSION_TERMINAL.defaultBlockState().setValue(StationExpansionTerminalBlock.FACING, Direction.SOUTH),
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

        // 4. East Horizontal Docking Collar (x=11, y=2..4, z=4..6) + DockingPortBlock at (11, 3, 5) facing EAST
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

        // 5. North & South Solar Truss Wings (clean exterior girder + power conduits)
        for (int side : new int[]{-1, 1}) {
            int baseZ = side < 0 ? -1 : 11;
            for (int dist = 0; dist < 5; dist++) {
                int z = baseZ + side * dist;
                level.setBlock(origin.offset(5, 2, z), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(5, 3, z), wire, Block.UPDATE_CLIENTS);
            }
            // Wing cross-bar with energy modules
            int panelZ = baseZ + side * 4;
            for (int dx = 3; dx <= 7; dx++) {
                level.setBlock(origin.offset(dx, 2, panelZ), trim, Block.UPDATE_CLIENTS);
            }
            level.setBlock(origin.offset(3, 3, panelZ), GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(7, 3, panelZ), GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Attaches a prefabricated expansion module along the first clear horizontal direction
     * starting from {@code preferredDir}.
     */
    public static @Nullable BlockPos placeExpansionModule(
            ServerLevel level,
            BlockPos terminalPos,
            Direction preferredDir,
            StationModuleType type
    ) {
        Direction[] order = new Direction[]{
                preferredDir.getAxis().isHorizontal() ? preferredDir : Direction.NORTH,
                CARDINALS[0], CARDINALS[1], CARDINALS[2], CARDINALS[3]
        };

        for (Direction dir : order) {
            BlockPos anchor = terminalPos.relative(dir, 10);
            if (!isVolumeClear(level, anchor, 3, 2, 3)) {
                continue;
            }
            switch (type) {
                case HABITAT -> buildHabitatModule(level, anchor, dir);
                case DOCKING_NODE -> buildDockingNode(level, anchor, dir);
                case SOLAR_ARRAY -> buildSolarArray(level, anchor, dir);
                default -> {
                    return null;
                }
            }
            return anchor;
        }
        return null;
    }

    private static boolean isVolumeClear(ServerLevel level, BlockPos center, int rx, int ry, int rz) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dy = -ry; dy <= ry; dy++) {
                for (int dz = -rz; dz <= rz; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.getBlockState(cursor).isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static void buildHabitatModule(ServerLevel level, BlockPos center, Direction outward) {
        BlockState hull = GCBlocks.TIN_DECORATION.block().defaultBlockState();
        BlockState glass = GCBlocks.VACUUM_GLASS.defaultBlockState();
        BlockState light = GCBlocks.GLOWSTONE_LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean edge = Math.abs(dx) == 3 || dy == -1 || dy == 3 || Math.abs(dz) == 3;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (edge) {
                        boolean win = dy == 1 && ((Math.abs(dx) == 3 && Math.abs(dz) <= 1) || (Math.abs(dz) == 3 && Math.abs(dx) <= 1));
                        level.setBlock(pos, win ? glass : hull, Block.UPDATE_ALL);
                    } else {
                        level.setBlock(pos, air, Block.UPDATE_ALL);
                    }
                }
            }
        }
        level.setBlock(center.offset(0, 2, 0), light, Block.UPDATE_ALL);
        buildConnectingWalkway(level, center.relative(outward.getOpposite(), 4), outward.getOpposite(), 4);
    }

    private static void buildDockingNode(ServerLevel level, BlockPos center, Direction outward) {
        BlockState trim = GCBlocks.TIN_DECORATION.detailedBlock().defaultBlockState();
        BlockState hull = GCBlocks.TIN_DECORATION.block().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean edge = Math.abs(dx) == 2 || dy == -1 || dy == 3 || Math.abs(dz) == 2;
                    level.setBlock(center.offset(dx, dy, dz), edge ? hull : air, Block.UPDATE_ALL);
                }
            }
        }
        BlockPos collar = center.relative(outward, 2).above(1);
        level.setBlock(collar, GCBlocks.DOCKING_PORT.defaultBlockState().setValue(DockingPortBlock.FACING, outward), Block.UPDATE_ALL);
        level.setBlock(collar.above(), trim, Block.UPDATE_ALL);
        level.setBlock(collar.below(), trim, Block.UPDATE_ALL);
        buildConnectingWalkway(level, center.relative(outward.getOpposite(), 3), outward.getOpposite(), 5);
    }

    private static void buildSolarArray(ServerLevel level, BlockPos center, Direction outward) {
        BlockState trim = GCBlocks.TIN_DECORATION.detailedBlock().defaultBlockState();
        BlockState wire = GCBlocks.ALUMINUM_WIRE.defaultBlockState();
        Direction side = outward.getClockWise();

        for (int i = -3; i <= 3; i++) {
            BlockPos girder = center.relative(side, i);
            level.setBlock(girder, trim, Block.UPDATE_ALL);
            level.setBlock(girder.above(), wire, Block.UPDATE_ALL);
        }
        level.setBlock(center.relative(side, -3).above(), GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(center.relative(side, 3).above(), GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState(), Block.UPDATE_ALL);
        buildConnectingWalkway(level, center.relative(outward.getOpposite(), 1), outward.getOpposite(), 6);
    }

    private static void buildConnectingWalkway(ServerLevel level, BlockPos start, Direction towardCore, int steps) {
        BlockState trim = GCBlocks.TIN_DECORATION.detailedBlock().defaultBlockState();
        for (int i = 0; i < steps; i++) {
            BlockPos p = start.relative(towardCore, i);
            if (level.getBlockState(p.below()).isAir()) {
                level.setBlock(p.below(), trim, Block.UPDATE_ALL);
            }
        }
    }
}
