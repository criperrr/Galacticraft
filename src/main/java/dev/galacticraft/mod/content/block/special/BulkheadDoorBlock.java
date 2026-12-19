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

package dev.galacticraft.mod.content.block.special;

import com.mojang.serialization.MapCodec;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.block.entity.BulkheadDoorBlockEntity;
import dev.galacticraft.mod.content.item.GCItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 1x2 airtight industrial bulkhead door with automatic breach containment (40-tick close,
 * safe entity eviction toward higher pressure, 60-tick emergency Shift+Use override,
 * wrench-toggled auto/manual mode, and redstone comparator output).
 */
public class BulkheadDoorBlock extends BaseEntityBlock {
    public static final MapCodec<BulkheadDoorBlock> CODEC = simpleCodec(BulkheadDoorBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty AUTO_MODE = BooleanProperty.create("auto_mode");
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    // Closed shapes: 4px thick reinforced leaf flush with FACING -> Block.isFaceFull(shape, FACING) == true (100% airtight!)
    private static final VoxelShape CLOSED_NORTH = Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 4.0);
    private static final VoxelShape CLOSED_SOUTH = Block.box(0.0, 0.0, 12.0, 16.0, 16.0, 16.0);
    private static final VoxelShape CLOSED_WEST = Block.box(0.0, 0.0, 0.0, 4.0, 16.0, 16.0);
    private static final VoxelShape CLOSED_EAST = Block.box(12.0, 0.0, 0.0, 16.0, 16.0, 16.0);

    // Open outline shapes (side rails only; collision is empty for smooth entity & vehicle traversal)
    private static final VoxelShape OPEN_NS = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 2.0, 16.0, 16.0),
            Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0)
    );
    private static final VoxelShape OPEN_EW = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 2.0),
            Block.box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0)
    );

    public BulkheadDoorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false)
                .setValue(AUTO_MODE, true)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(@NotNull StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, AUTO_MODE, HALF);
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(OPEN)) {
            return facing.getAxis() == Direction.Axis.Z ? OPEN_NS : OPEN_EW;
        }
        return closedShape(facing);
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        if (state.getValue(OPEN)) {
            return Shapes.empty();
        }
        return closedShape(state.getValue(FACING));
    }

    private static @NotNull VoxelShape closedShape(@NotNull Direction facing) {
        return switch (facing) {
            case SOUTH -> CLOSED_SOUTH;
            case WEST -> CLOSED_WEST;
            case EAST -> CLOSED_EAST;
            default -> CLOSED_NORTH;
        };
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(context)) {
            return this.defaultBlockState()
                    .setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(OPEN, false)
                    .setValue(AUTO_MODE, true)
                    .setValue(HALF, DoubleBlockHalf.LOWER);
        }
        return null;
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    protected @NotNull BlockState updateShape(@NotNull BlockState state, @NotNull Direction direction, @NotNull BlockState neighborState, @NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && ((half == DoubleBlockHalf.LOWER) == (direction == Direction.UP))) {
            if (!neighborState.is(this) || neighborState.getValue(HALF) == half) {
                return Blocks.AIR.defaultBlockState();
            }
            return state.setValue(FACING, neighborState.getValue(FACING))
                    .setValue(OPEN, neighborState.getValue(OPEN))
                    .setValue(AUTO_MODE, neighborState.getValue(AUTO_MODE));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide) {
            DoubleBlockHalf half = state.getValue(HALF);
            BlockPos otherPos = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(otherPos);
            if (otherState.is(this) && otherState.getValue(HALF) != half) {
                level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
        if (stack.is(GCItems.STANDARD_WRENCH)) {
            if (!level.isClientSide) {
                BlockPos basePos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
                boolean nextAuto = !state.getValue(AUTO_MODE);
                setAutoMode(level, basePos, nextAuto);
                player.displayClientMessage(
                        Component.translatable(nextAuto ? "message.galacticraft.bulkhead.auto_on" : "message.galacticraft.bulkhead.auto_off")
                                .withStyle(nextAuto ? ChatFormatting.AQUA : ChatFormatting.GOLD),
                        true
                );
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hitResult) {
        if (!level.isClientSide) {
            BlockPos basePos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
            BlockState baseState = level.getBlockState(basePos);
            if (!baseState.is(this)) {
                return InteractionResult.PASS;
            }
            boolean currentlyOpen = baseState.getValue(OPEN);
            if (player.isShiftKeyDown() && !currentlyOpen) {
                // Emergency override: open for 60 ticks then auto-reclose if leak persists
                setOpen(level, basePos, true);
                if (level.getBlockEntity(basePos) instanceof BulkheadDoorBlockEntity bulkhead) {
                    bulkhead.activateEmergencyOverride();
                }
                player.displayClientMessage(
                        Component.translatable("message.galacticraft.bulkhead.override").withStyle(ChatFormatting.GOLD),
                        true
                );
            } else {
                setOpen(level, basePos, !currentlyOpen);
                if (level.getBlockEntity(basePos) instanceof BulkheadDoorBlockEntity bulkhead) {
                    bulkhead.clearScheduledClose();
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void setOpen(@NotNull Level level, @NotNull BlockPos lowerPos, boolean open) {
        BlockState lower = level.getBlockState(lowerPos);
        if (!(lower.getBlock() instanceof BulkheadDoorBlock)) {
            return;
        }
        if (lower.getValue(OPEN) != open) {
            level.setBlock(lowerPos, lower.setValue(OPEN, open), Block.UPDATE_ALL);
            BlockPos upperPos = lowerPos.above();
            BlockState upper = level.getBlockState(upperPos);
            if (upper.is(lower.getBlock()) && upper.getValue(HALF) == DoubleBlockHalf.UPPER) {
                level.setBlock(upperPos, upper.setValue(OPEN, open), Block.UPDATE_ALL);
            }
            level.playSound(null, lowerPos, open ? GCSounds.AIRLOCK_OPEN : GCSounds.AIRLOCK_CLOSE, SoundSource.BLOCKS, 0.9F, 1.0F);
            level.updateNeighbourForOutputSignal(lowerPos, lower.getBlock());
            level.updateNeighbourForOutputSignal(upperPos, lower.getBlock());
        }
    }

    public static void setAutoMode(@NotNull Level level, @NotNull BlockPos lowerPos, boolean autoMode) {
        BlockState lower = level.getBlockState(lowerPos);
        if (!(lower.getBlock() instanceof BulkheadDoorBlock)) {
            return;
        }
        level.setBlock(lowerPos, lower.setValue(AUTO_MODE, autoMode), Block.UPDATE_ALL);
        BlockPos upperPos = lowerPos.above();
        BlockState upper = level.getBlockState(upperPos);
        if (upper.is(lower.getBlock()) && upper.getValue(HALF) == DoubleBlockHalf.UPPER) {
            level.setBlock(upperPos, upper.setValue(AUTO_MODE, autoMode), Block.UPDATE_ALL);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(@NotNull BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos) {
        return state.getValue(OPEN) ? 0 : 15;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new BulkheadDoorBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return null;
        }
        return createTickerHelper(type, GCBlockEntityTypes.BULKHEAD_DOOR, BulkheadDoorBlockEntity::serverTick);
    }
}
