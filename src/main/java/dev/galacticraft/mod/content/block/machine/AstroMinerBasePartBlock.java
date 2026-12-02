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

import dev.galacticraft.mod.content.GCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Structural proxy block occupying the 7 non-origin cells of the {@code 2x2x2} Astro Miner Docking Base.
 * Forwards interactions, drops, and Fabric Transfer API lookups to the master {@link AstroMinerBaseBlock},
 * and exposes the recessed hangar bay {@link VoxelShape} so the Astro Miner can physically dock inside.
 */
public class AstroMinerBasePartBlock extends Block {
    public static final IntegerProperty OFFSET_X = IntegerProperty.create("ox", 0, 1);
    public static final IntegerProperty OFFSET_Y = IntegerProperty.create("oy", 0, 1);
    public static final IntegerProperty OFFSET_Z = IntegerProperty.create("oz", 0, 1);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape[] BAY_SHAPES = new VoxelShape[32];

    static {
        for (int ox = 0; ox <= 1; ox++) {
            for (int oy = 0; oy <= 1; oy++) {
                for (int oz = 0; oz <= 1; oz++) {
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        BAY_SHAPES[shapeIndex(ox, oy, oz, dir)] = buildBayCellShape(ox, oy, oz, dir);
                    }
                }
            }
        }
    }

    public AstroMinerBasePartBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(OFFSET_X, 1)
                .setValue(OFFSET_Y, 0)
                .setValue(OFFSET_Z, 0)
                .setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OFFSET_X, OFFSET_Y, OFFSET_Z, FACING);
    }

    private static int shapeIndex(int ox, int oy, int oz, @NotNull Direction dir) {
        return (((ox << 2) | (oy << 1) | oz) << 2) | (dir.get2DDataValue() & 3);
    }

    public static @NotNull VoxelShape getBayCellShape(int ox, int oy, int oz, @NotNull Direction facing) {
        return BAY_SHAPES[shapeIndex(ox & 1, oy & 1, oz & 1, facing.getAxis().isHorizontal() ? facing : Direction.NORTH)];
    }

    private static @NotNull VoxelShape buildBayCellShape(int ox, int oy, int oz, @NotNull Direction facing) {
        boolean isFront;
        boolean isRight;
        switch (facing) {
            case EAST -> {
                isFront = ox == 1;
                isRight = oz == 1;
            }
            case SOUTH -> {
                isFront = oz == 1;
                isRight = ox == 0;
            }
            case WEST -> {
                isFront = ox == 0;
                isRight = oz == 0;
            }
            default -> {
                isFront = oz == 0;
                isRight = ox == 1;
            }
        }

        VoxelShape shape = Shapes.empty();
        // Floor deck (oy == 0) or overhead gantry canopy (oy == 1)
        shape = Shapes.or(shape, rotatedBox(0, oy == 0 ? 0 : 12, 0, 16, oy == 0 ? 4 : 16, 16, facing));
        // Outer structural side pylon wall
        shape = Shapes.or(shape, rotatedBox(isRight ? 13 : 0, 0, 0, isRight ? 16 : 3, 16, 16, facing));
        // Thick rear charging core bulkhead (back row only)
        if (!isFront) {
            shape = Shapes.or(shape, rotatedBox(0, 0, 10, 16, 16, 16, facing));
        }
        return shape;
    }

    private static @NotNull VoxelShape rotatedBox(double x0, double y0, double z0, double x1, double y1, double z1, @NotNull Direction facing) {
        return switch (facing) {
            case EAST -> Block.box(16.0 - z1, y0, x0, 16.0 - z0, y1, x1);
            case SOUTH -> Block.box(16.0 - x1, y0, 16.0 - z1, 16.0 - x0, y1, 16.0 - z0);
            case WEST -> Block.box(z0, y0, 16.0 - x1, z1, y1, 16.0 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return getBayCellShape(
                state.getValue(OFFSET_X),
                state.getValue(OFFSET_Y),
                state.getValue(OFFSET_Z),
                state.getValue(FACING)
        );
    }

    public static @NotNull BlockPos getMasterPos(@NotNull BlockPos partPos, @NotNull BlockState state) {
        return partPos.offset(
                -state.getValue(OFFSET_X),
                -state.getValue(OFFSET_Y),
                -state.getValue(OFFSET_Z)
        );
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
            @NotNull ItemStack stack,
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull BlockHitResult hitResult
    ) {
        BlockPos masterPos = getMasterPos(pos, state);
        BlockState masterState = level.getBlockState(masterPos);
        if (masterState.getBlock() instanceof AstroMinerBaseBlock master) {
            InteractionResult res = master.onProxyUse(level, masterPos, player, hand);
            return res.consumesAction() ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull BlockHitResult hitResult
    ) {
        BlockPos masterPos = getMasterPos(pos, state);
        BlockState masterState = level.getBlockState(masterPos);
        if (masterState.getBlock() instanceof AstroMinerBaseBlock master) {
            return master.onProxyUse(level, masterPos, player, InteractionHand.MAIN_HAND);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockPos masterPos = getMasterPos(pos, state);
            if (level.getBlockState(masterPos).is(GCBlocks.ASTRO_MINER_BASE)) {
                level.destroyBlock(masterPos, true);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
