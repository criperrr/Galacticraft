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

package dev.galacticraft.mod.content.block.decoration;

import dev.galacticraft.mod.Constant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class VacuumGlassBlock extends Block {
    private static final VoxelShape PANEL_EW = Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 12.0);
    private static final VoxelShape PANEL_NS = Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 16.0);
    private static final VoxelShape ARM_N = Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 4.0);
    private static final VoxelShape ARM_S = Block.box(4.0, 0.0, 12.0, 12.0, 16.0, 16.0);
    private static final VoxelShape ARM_W = Block.box(0.0, 0.0, 4.0, 4.0, 16.0, 12.0);
    private static final VoxelShape ARM_E = Block.box(12.0, 0.0, 4.0, 16.0, 16.0, 12.0);

    // 45-degree diagonal corner frames matching VacuumGlassBakedModel.emitCornerPane/emitCornerBasePlate
    private static final VoxelShape CORNER_NE = Shapes.or(
            Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 6.0),
            Block.box(7.0, 0.0, 1.0, 15.0, 16.0, 9.0),
            Block.box(10.0, 0.0, 4.0, 16.0, 16.0, 12.0)
    );
    private static final VoxelShape CORNER_NW = Shapes.or(
            Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 6.0),
            Block.box(1.0, 0.0, 1.0, 9.0, 16.0, 9.0),
            Block.box(0.0, 0.0, 4.0, 6.0, 16.0, 12.0)
    );
    private static final VoxelShape CORNER_SE = Shapes.or(
            Block.box(4.0, 0.0, 10.0, 12.0, 16.0, 16.0),
            Block.box(7.0, 0.0, 7.0, 15.0, 16.0, 15.0),
            Block.box(10.0, 0.0, 4.0, 16.0, 16.0, 12.0)
    );
    private static final VoxelShape CORNER_SW = Shapes.or(
            Block.box(4.0, 0.0, 10.0, 12.0, 16.0, 16.0),
            Block.box(1.0, 0.0, 7.0, 9.0, 16.0, 15.0),
            Block.box(0.0, 0.0, 4.0, 6.0, 16.0, 12.0)
    );
    private static final VoxelShape CROSS_SHAPE = Shapes.or(PANEL_EW, PANEL_NS);

    /**
     * Static lookup table indexed by {@code (axis == Z ? 16 : 0) | (N?1:0) | (E?2:0) | (S?4:0) | (W?8:0)}.
     */
    private static final VoxelShape[] SHAPES = new VoxelShape[32];

    static {
        for (int mask = 0; mask < 32; mask++) {
            boolean axisZ = (mask & 16) != 0;
            boolean n = (mask & 1) != 0;
            boolean e = (mask & 2) != 0;
            boolean s = (mask & 4) != 0;
            boolean w = (mask & 8) != 0;
            int count = (n ? 1 : 0) + (e ? 1 : 0) + (s ? 1 : 0) + (w ? 1 : 0);
            VoxelShape shape;
            if (count == 0) {
                shape = axisZ ? PANEL_NS : PANEL_EW;
            } else if (count == 1) {
                shape = (e || w) ? PANEL_EW : PANEL_NS;
            } else if (count == 2) {
                if (e && w) {
                    shape = PANEL_EW;
                } else if (n && s) {
                    shape = PANEL_NS;
                } else if (n && e) {
                    shape = CORNER_NE;
                } else if (n && w) {
                    shape = CORNER_NW;
                } else if (s && e) {
                    shape = CORNER_SE;
                } else {
                    shape = CORNER_SW;
                }
            } else if (count == 3) {
                if (!n) {
                    shape = Shapes.or(PANEL_EW, ARM_S);
                } else if (!s) {
                    shape = Shapes.or(PANEL_EW, ARM_N);
                } else if (!w) {
                    shape = Shapes.or(PANEL_NS, ARM_E);
                } else {
                    shape = Shapes.or(PANEL_NS, ARM_W);
                }
            } else {
                shape = CROSS_SHAPE;
            }
            SHAPES[mask] = shape;
        }
    }

    public VacuumGlassBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X)
                .setValue(BlockStateProperties.NORTH, false)
                .setValue(BlockStateProperties.EAST, false)
                .setValue(BlockStateProperties.SOUTH, false)
                .setValue(BlockStateProperties.WEST, false)
                .setValue(BlockStateProperties.UP, false)
                .setValue(BlockStateProperties.DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.HORIZONTAL_AXIS, BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        switch (rotation) {
            case CLOCKWISE_180: {
                return state.setValue(BlockStateProperties.NORTH, state.getValue(BlockStateProperties.SOUTH))
                        .setValue(BlockStateProperties.EAST, state.getValue(BlockStateProperties.WEST))
                        .setValue(BlockStateProperties.SOUTH, state.getValue(BlockStateProperties.NORTH))
                        .setValue(BlockStateProperties.WEST, state.getValue(BlockStateProperties.EAST));
            }
            case COUNTERCLOCKWISE_90: {
                return state.setValue(BlockStateProperties.HORIZONTAL_AXIS, state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X)
                        .setValue(BlockStateProperties.NORTH, state.getValue(BlockStateProperties.EAST))
                        .setValue(BlockStateProperties.EAST, state.getValue(BlockStateProperties.SOUTH))
                        .setValue(BlockStateProperties.SOUTH, state.getValue(BlockStateProperties.WEST))
                        .setValue(BlockStateProperties.WEST, state.getValue(BlockStateProperties.NORTH));
            }
            case CLOCKWISE_90: {
                return state.setValue(BlockStateProperties.HORIZONTAL_AXIS, state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X)
                        .setValue(BlockStateProperties.NORTH, state.getValue(BlockStateProperties.WEST))
                        .setValue(BlockStateProperties.EAST, state.getValue(BlockStateProperties.NORTH))
                        .setValue(BlockStateProperties.SOUTH, state.getValue(BlockStateProperties.EAST))
                        .setValue(BlockStateProperties.WEST, state.getValue(BlockStateProperties.SOUTH));
            }
        }
        return state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        switch (mirror) {
            case LEFT_RIGHT: {
                return state.setValue(BlockStateProperties.NORTH, state.getValue(BlockStateProperties.SOUTH))
                        .setValue(BlockStateProperties.SOUTH, state.getValue(BlockStateProperties.NORTH));
            }
            case FRONT_BACK: {
                return state.setValue(BlockStateProperties.EAST, state.getValue(BlockStateProperties.WEST))
                        .setValue(BlockStateProperties.WEST, state.getValue(BlockStateProperties.EAST));
            }
        }
        return super.mirror(state, mirror);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborChanged(state, level, pos, sourceBlock, sourcePos, notify);
        Direction direction = Direction.fromDelta(sourcePos.getX() - pos.getX(), sourcePos.getY() - pos.getY(), sourcePos.getZ() - pos.getZ());
        if (direction == null) {
            return;
        }
        BlockState neighbor = level.getBlockState(sourcePos);
        boolean connect = neighbor.getBlock() == this;
        if (connect && direction.getAxis().isVertical()) {
            connect = (neighbor.getValue(BlockStateProperties.NORTH) == state.getValue(BlockStateProperties.NORTH)
                    && neighbor.getValue(BlockStateProperties.EAST) == state.getValue(BlockStateProperties.EAST)
                    && neighbor.getValue(BlockStateProperties.SOUTH) == state.getValue(BlockStateProperties.SOUTH)
                    && neighbor.getValue(BlockStateProperties.WEST) == state.getValue(BlockStateProperties.WEST)) || (calculateAxis(state) != null && calculateAxis(state) == calculateAxis(neighbor));
        }

        BlockState state1 = state.setValue(propertyFromDirection(direction), connect);
        Direction.Axis axis = calculateAxis(state1);
        if (axis != null) {
            state1 = state1.setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
        }

        if (state1 != state) {
            level.setBlockAndUpdate(pos, state1);
        }
    }

    private static @Nullable Direction.Axis calculateAxis(BlockState neighbor) {
        if (neighbor.getValue(BlockStateProperties.NORTH) || neighbor.getValue(BlockStateProperties.SOUTH)) {
            if (!(neighbor.getValue(BlockStateProperties.EAST) || neighbor.getValue(BlockStateProperties.WEST))) {
                return Direction.Axis.Z;
            }
        } else if (neighbor.getValue(BlockStateProperties.EAST) || neighbor.getValue(BlockStateProperties.WEST)) {
            return Direction.Axis.X;
        } else {
            return neighbor.getValue(BlockStateProperties.HORIZONTAL_AXIS);
        }
        return null;
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        int mask = (state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.Z ? 16 : 0)
                | (state.getValue(BlockStateProperties.NORTH) ? 1 : 0)
                | (state.getValue(BlockStateProperties.EAST) ? 2 : 0)
                | (state.getValue(BlockStateProperties.SOUTH) ? 4 : 0)
                | (state.getValue(BlockStateProperties.WEST) ? 8 : 0);
        return SHAPES[mask];
    }

    @Override
    protected @NotNull VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState placed = super.getStateForPlacement(ctx);
        if (placed == null) {
            return null;
        }
        Direction.Axis defaultAxis = ctx.getHorizontalDirection().getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        placed = placed.setValue(BlockStateProperties.HORIZONTAL_AXIS, defaultAxis);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        Level level = ctx.getLevel();
        BlockPos origin = ctx.getClickedPos();
        for (Direction direction : Constant.Misc.HORIZONTALS) {
            BlockState neighbor = level.getBlockState(cursor.setWithOffset(origin, direction));
            if (neighbor.getBlock() == this) {
                placed = placed.setValue(propertyFromDirection(direction), true);
            }
        }
        Direction.Axis axis = calculateAxis(placed);
        if (axis != null) {
            placed = placed.setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
        }
        for (Direction vertical : new Direction[]{Direction.UP, Direction.DOWN}) {
            BlockState neighbor = level.getBlockState(cursor.setWithOffset(origin, vertical));
            if (neighbor.getBlock() == this) {
                boolean connectV = (neighbor.getValue(BlockStateProperties.NORTH) == placed.getValue(BlockStateProperties.NORTH)
                        && neighbor.getValue(BlockStateProperties.EAST) == placed.getValue(BlockStateProperties.EAST)
                        && neighbor.getValue(BlockStateProperties.SOUTH) == placed.getValue(BlockStateProperties.SOUTH)
                        && neighbor.getValue(BlockStateProperties.WEST) == placed.getValue(BlockStateProperties.WEST))
                        || (axis != null && axis == calculateAxis(neighbor));
                if (connectV) {
                    placed = placed.setValue(propertyFromDirection(vertical), true);
                }
            }
        }
        return placed;
    }

    private static BooleanProperty propertyFromDirection(@NotNull Direction direction) {
        return switch (direction) {
            case UP -> BlockStateProperties.UP;
            case DOWN -> BlockStateProperties.DOWN;
            case NORTH -> BlockStateProperties.NORTH;
            case EAST -> BlockStateProperties.EAST;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
        };
    }
}
