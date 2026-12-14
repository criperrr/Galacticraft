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

package dev.galacticraft.mod.content.block.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Pre-computed static {@link VoxelShape} tables matching Galacticraft 5 v4 3D machine silhouettes
 * (zero per-call {@code Shapes.join} allocations).
 */
public final class GCMachineShapes {
    /** Standard sculpted 3D aerospace cabinet/chamber/turbine hull [0.3..15.7, 0..16, 0.2..15.8]. */
    public static final VoxelShape STANDARD_MACHINE = Block.box(0.3D, 0.0D, 0.2D, 15.7D, 16.0D, 15.8D);

    /** Angled aerospace control console [0.5..15.5, 0..16, 0.9..14.8] rotated per horizontal facing. */
    public static final VoxelShape[] CONSOLE_SHAPES = precomputeHorizontal(0.5D, 0.0D, 0.9D, 15.5D, 16.0D, 14.8D);

    /** Compact sensor / oxygen detector pedestal [1.2..15.2, 0..16, 1.4..14.6] (legacy static alias). */
    public static final VoxelShape DETECTOR_SHAPE = Block.box(1.2D, 0.0D, 1.4D, 15.2D, 16.0D, 14.6D);

    /** Facing-rotated sensor / oxygen detector pedestal [1.2..15.2, 0..16, 1.4..14.6]. */
    public static final VoxelShape[] DETECTOR_SHAPES = precomputeHorizontal(1.2D, 0.0D, 1.4D, 15.2D, 16.0D, 14.6D);

    /** Observatory telescope equatorial mount + rotated idle optical tube [0.3..15.7, 0..15.5, 0.2..15.8]. */
    public static final VoxelShape TELESCOPE_SHAPE = Block.box(0.3D, 0.0D, 0.2D, 15.7D, 15.5D, 15.8D);

    /** Upper proxy cell shapes for 1x2 standing consoles and tall logistics multiblocks. */
    public static final VoxelShape[] STATION_CONTROLLER_UPPER = precomputeHorizontal(0.5D, 0.0D, 5.0D, 15.5D, 10.5D, 15.0D);
    public static final VoxelShape[] RD_TERMINAL_UPPER = precomputeHorizontal(0.6D, 0.0D, 6.0D, 15.4D, 15.8D, 14.6D);
    public static final VoxelShape[] HANGAR_TERMINAL_UPPER = precomputeHorizontal(0.5D, 0.0D, 2.5D, 15.5D, 15.0D, 14.8D);
    public static final VoxelShape CARGO_UPPER_SHAPE = Block.box(0.5D, 0.0D, 0.5D, 15.5D, 14.5D, 15.5D);

    private GCMachineShapes() {
    }

    public static VoxelShape consoleForFacing(Direction facing) {
        return CONSOLE_SHAPES[facing.get2DDataValue() & 3];
    }

    public static VoxelShape detectorForFacing(Direction facing) {
        return DETECTOR_SHAPES[facing.get2DDataValue() & 3];
    }

    public static VoxelShape stationControllerUpperForFacing(Direction facing) {
        return STATION_CONTROLLER_UPPER[facing.get2DDataValue() & 3];
    }

    public static VoxelShape rdTerminalUpperForFacing(Direction facing) {
        return RD_TERMINAL_UPPER[facing.get2DDataValue() & 3];
    }

    public static VoxelShape hangarTerminalUpperForFacing(Direction facing) {
        return HANGAR_TERMINAL_UPPER[facing.get2DDataValue() & 3];
    }

    public static VoxelShape[] precomputeHorizontal(double x0, double y0, double z0, double x1, double y1, double z1) {
        VoxelShape[] table = new VoxelShape[4];
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            table[dir.get2DDataValue() & 3] = switch (dir) {
                case EAST -> Block.box(16.0D - z1, y0, x0, 16.0D - z0, y1, x1);
                case SOUTH -> Block.box(16.0D - x1, y0, 16.0D - z1, 16.0D - x0, y1, 16.0D - z0);
                case WEST -> Block.box(z0, y0, 16.0D - x1, z1, y1, 16.0D - x0);
                default -> Block.box(x0, y0, z0, x1, y1, z1);
            };
        }
        return table;
    }
}
