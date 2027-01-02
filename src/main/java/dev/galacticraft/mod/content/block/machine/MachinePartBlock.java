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

import com.mojang.serialization.MapCodec;
import dev.galacticraft.mod.api.block.MultiBlockBase;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.MachinePartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Invisible collision and interaction proxy block occupying secondary voxels of 2x1 and 1x2
 * Galacticraft 5 multiblock machines ({@code coal_generator}, {@code compressor}, {@code fuel_loader},
 * {@code cargo_loader}, {@code cargo_unloader}).
 */
public class MachinePartBlock extends BaseEntityBlock {
    public static final MapCodec<MachinePartBlock> CODEC = simpleCodec(MachinePartBlock::new);
    private static final VoxelShape PART_SHAPE = Block.box(0.5D, 0.0D, 0.5D, 15.5D, 16.0D, 15.5D);

    public MachinePartBlock(Properties properties) {
        super(properties.pushReaction(PushReaction.BLOCK));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof MachinePartBlockEntity part && part.basePos != null) {
            BlockState baseState = level.getBlockState(part.basePos);
            net.minecraft.core.Direction facing = baseState.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                    ? baseState.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                    : net.minecraft.core.Direction.NORTH;
            if (baseState.is(GCBlocks.STATION_CONTROLLER)) {
                return GCMachineShapes.stationControllerUpperForFacing(facing);
            }
            if (baseState.is(GCBlocks.AEROSPACE_RD_TERMINAL)) {
                return GCMachineShapes.rdTerminalUpperForFacing(facing);
            }
            if (baseState.is(GCBlocks.HANGAR_TERMINAL)) {
                return GCMachineShapes.hangarTerminalUpperForFacing(facing);
            }
            if (baseState.is(GCBlocks.CARGO_LOADER) || baseState.is(GCBlocks.CARGO_UNLOADER)) {
                return GCMachineShapes.CARGO_UPPER_SHAPE;
            }
        }
        return PART_SHAPE;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachinePartBlockEntity(pos, state);
    }

    @Override
    protected @NotNull net.minecraft.world.ItemInteractionResult useItemOn(
            @NotNull ItemStack stack,
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull net.minecraft.world.InteractionHand hand,
            @NotNull BlockHitResult hit
    ) {
        net.minecraft.world.ItemInteractionResult paired = dev.galacticraft.mod.content.block.platform.FlightOpsPairingHelper.tryInteractWithTerminal(level, pos, player, stack);
        if (paired != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return paired;
        }
        if (level.getBlockEntity(pos) instanceof MachinePartBlockEntity part && part.basePos != null) {
            BlockState baseState = level.getBlockState(part.basePos);
            if (baseState.getBlock() instanceof MultiBlockBase multiBlock) {
                return multiBlock.multiBlockUseItemOn(stack, baseState, level, part.basePos, player, hand, hit);
            }
        }
        return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof MachinePartBlockEntity part && part.basePos != null) {
            BlockState baseState = level.getBlockState(part.basePos);
            if (baseState.getBlock() instanceof MultiBlockBase multiBlock) {
                if (level.isClientSide) {
                    return InteractionResult.SUCCESS;
                }
                return multiBlock.multiBlockUseWithoutItem(baseState, level, part.basePos, player);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public @NotNull BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachinePartBlockEntity part && part.basePos != null) {
            BlockPos basePos = part.basePos;
            BlockState baseState = level.getBlockState(basePos);
            if (baseState.getBlock() instanceof MultiBlockBase multiBlock) {
                // Trigger master's playerWillDestroy first so MachineBlock drops its internal inventory cleanly
                baseState.getBlock().playerWillDestroy(level, basePos, baseState, player);
                boolean shouldDrop = !player.isCreative() && player.hasCorrectToolForDrops(baseState);
                level.destroyBlock(basePos, shouldDrop);
                for (BlockPos other : multiBlock.getOtherParts(baseState)) {
                    BlockPos p = basePos.offset(other);
                    if (!p.equals(pos) && level.getBlockState(p).is(GCBlocks.MACHINE_PART)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> dropConsumer) {
        BlockPos capturedBase = null;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachinePartBlockEntity part) {
            capturedBase = part.basePos;
        }
        super.onExplosionHit(state, level, pos, explosion, dropConsumer);
        if (!level.isClientSide && capturedBase != null) {
            BlockState baseState = level.getBlockState(capturedBase);
            if (baseState.getBlock() instanceof MultiBlockBase multiBlock) {
                multiBlock.onPartExploded(level, baseState, capturedBase);
            }
        }
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof MachinePartBlockEntity part && part.basePos != null) {
            BlockState baseState = level.getBlockState(part.basePos);
            if (!baseState.isAir()) {
                return new ItemStack(baseState.getBlock());
            }
        }
        return new ItemStack(GCBlocks.COAL_GENERATOR);
    }

    public static boolean canPlaceAll(BlockPlaceContext ctx, List<BlockPos> offsets) {
        Level level = ctx.getLevel();
        BlockPos origin = ctx.getClickedPos();
        for (BlockPos offset : offsets) {
            BlockPos target = origin.offset(offset);
            if (!level.isInWorldBounds(target) || !level.getBlockState(target).canBeReplaced(ctx)) {
                return false;
            }
        }
        return true;
    }

    public static void placeAll(Level level, BlockPos origin, List<BlockPos> offsets) {
        if (level.isClientSide) {
            return;
        }
        BlockState partState = GCBlocks.MACHINE_PART.defaultBlockState();
        for (BlockPos offset : offsets) {
            BlockPos target = origin.offset(offset);
            level.setBlock(target, partState, Block.UPDATE_ALL);
            if (level.getBlockEntity(target) instanceof MachinePartBlockEntity partBe) {
                partBe.setBasePos(origin);
            }
        }
    }

    public static void removeAll(Level level, BlockPos origin, List<BlockPos> offsets) {
        if (level.isClientSide) {
            return;
        }
        for (BlockPos offset : offsets) {
            BlockPos target = origin.offset(offset);
            if (level.getBlockState(target).is(GCBlocks.MACHINE_PART)) {
                level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }
}
