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

import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Reinforced structural launch pad slab block that auto-connects with adjacent
 * {@link ReinforcedLaunchPadBlock} tiles into seamless center, perimeter side, and corner variants,
 * and transforms into a heavy Surviving-Mars-style multiblock deck when {@link #LANDING_PAD} is active.
 */
public class ReinforcedLaunchPadBlock extends Block {
    public static final EnumProperty<PadPart> PART = EnumProperty.create("part", PadPart.class);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LANDING_PAD = BooleanProperty.create("landing_pad");

    // Precomputed static VoxelShape table [formed: 0..1][part: 0..3][facing2D: 0..3]
    private static final VoxelShape[][][] SHAPES = new VoxelShape[2][PadPart.values().length][4];

    static {
        VoxelShape unformedBase = Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);
        VoxelShape formedBase = Block.box(0.0, 0.0, 0.0, 16.0, 7.0, 16.0);

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            int fIdx = dir.get2DDataValue() & 3;
            // Unformed (4px deck + 2px perimeter curbs)
            SHAPES[0][PadPart.STANDALONE.ordinal()][fIdx] = unformedBase;
            SHAPES[0][PadPart.CENTER.ordinal()][fIdx] = unformedBase;
            SHAPES[0][PadPart.SIDE.ordinal()][fIdx] = Shapes.or(
                    unformedBase,
                    rotateBox(0.0, 4.0, 0.0, 16.0, 6.0, 2.0, dir)
            );
            SHAPES[0][PadPart.CORNER.ordinal()][fIdx] = Shapes.or(
                    unformedBase,
                    rotateBox(0.0, 4.0, 0.0, 16.0, 6.0, 2.0, dir),
                    rotateBox(0.0, 4.0, 2.0, 2.0, 6.0, 16.0, dir)
            );

            // Formed landing pad (7px deck + 2px curbs + 3px corner pedestal)
            SHAPES[1][PadPart.STANDALONE.ordinal()][fIdx] = formedBase;
            SHAPES[1][PadPart.CENTER.ordinal()][fIdx] = formedBase;
            SHAPES[1][PadPart.SIDE.ordinal()][fIdx] = Shapes.or(
                    formedBase,
                    rotateBox(0.0, 7.0, 0.0, 16.0, 9.0, 3.0, dir)
            );
            SHAPES[1][PadPart.CORNER.ordinal()][fIdx] = Shapes.or(
                    formedBase,
                    rotateBox(0.0, 7.0, 0.0, 16.0, 9.0, 3.0, dir),
                    rotateBox(0.0, 7.0, 3.0, 3.0, 9.0, 16.0, dir),
                    rotateBox(0.0, 7.0, 0.0, 4.0, 10.0, 4.0, dir)
            );
        }
    }

    private static VoxelShape rotateBox(double x0, double y0, double z0, double x1, double y1, double z1, Direction dir) {
        return switch (dir) {
            case EAST -> Block.box(16.0 - z1, y0, x0, 16.0 - z0, y1, x1);
            case SOUTH -> Block.box(16.0 - x1, y0, 16.0 - z1, 16.0 - x0, y1, 16.0 - z0);
            case WEST -> Block.box(z0, y0, 16.0 - x1, z1, y1, 16.0 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    private static VoxelShape shapeFor(BlockState state) {
        int formed = state.getValue(LANDING_PAD) ? 1 : 0;
        int part = state.getValue(PART).ordinal();
        int facing = state.getValue(FACING).get2DDataValue() & 3;
        return SHAPES[formed][part][facing];
    }

    public ReinforcedLaunchPadBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(PART, PadPart.STANDALONE)
                .setValue(FACING, Direction.NORTH)
                .setValue(LANDING_PAD, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING, LANDING_PAD);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction defaultFacing = context.getHorizontalDirection().getOpposite();
        BlockState base = this.defaultBlockState().setValue(FACING, defaultFacing);
        return this.computeConnectedState(base, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction direction,
            BlockState neighborState,
            LevelAccessor level,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        if (direction.getAxis().isHorizontal()) {
            return this.computeConnectedState(state, level, pos);
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    private BlockState computeConnectedState(BlockState currentState, BlockGetter level, BlockPos pos) {
        boolean formed = currentState.getValue(LANDING_PAD);
        boolean n = isMatchingPad(level, pos.north(), formed);
        boolean e = isMatchingPad(level, pos.east(), formed);
        boolean s = isMatchingPad(level, pos.south(), formed);
        boolean w = isMatchingPad(level, pos.west(), formed);

        int count = (n ? 1 : 0) + (e ? 1 : 0) + (s ? 1 : 0) + (w ? 1 : 0);
        Direction currentFacing = currentState.getValue(FACING);

        if (count == 4) {
            return currentState.setValue(PART, PadPart.CENTER);
        }
        if (count == 3) {
            Direction exposedSide;
            if (!n) {
                exposedSide = Direction.NORTH;
            } else if (!e) {
                exposedSide = Direction.EAST;
            } else if (!s) {
                exposedSide = Direction.SOUTH;
            } else {
                exposedSide = Direction.WEST;
            }
            return currentState.setValue(PART, PadPart.SIDE).setValue(FACING, exposedSide);
        }
        if (count == 2) {
            if (s && e) {
                return currentState.setValue(PART, PadPart.CORNER).setValue(FACING, Direction.NORTH);
            }
            if (s && w) {
                return currentState.setValue(PART, PadPart.CORNER).setValue(FACING, Direction.EAST);
            }
            if (n && w) {
                return currentState.setValue(PART, PadPart.CORNER).setValue(FACING, Direction.SOUTH);
            }
            if (n && e) {
                return currentState.setValue(PART, PadPart.CORNER).setValue(FACING, Direction.WEST);
            }
            return currentState.setValue(PART, PadPart.CENTER).setValue(FACING, currentFacing);
        }
        return currentState.setValue(PART, PadPart.STANDALONE).setValue(FACING, currentFacing);
    }

    private static boolean isMatchingPad(BlockGetter level, BlockPos pos, boolean expectedLandingPad) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ReinforcedLaunchPadBlock
                && state.hasProperty(LANDING_PAD)
                && state.getValue(LANDING_PAD) == expectedLandingPad;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockPos masterPos = MultiblockLinkManager.getMasterPos(level, pos);
            if (masterPos != null
                    && level.isLoaded(masterPos)
                    && level.getBlockEntity(masterPos) instanceof LandingPadTerminalBlockEntity landingPad) {
                landingPad.onPadTileBroken(pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    public enum PadPart implements StringRepresentable {
        STANDALONE("standalone"),
        CENTER("center"),
        SIDE("side"),
        CORNER("corner");

        private final String serializedName;

        PadPart(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.serializedName;
        }
    }
}
