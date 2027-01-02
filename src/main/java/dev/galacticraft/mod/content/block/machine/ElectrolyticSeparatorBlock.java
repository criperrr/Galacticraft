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
import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialFluidBucketHelper;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockMasterBlock;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Compact {@code 2x1x1} Electrolytic Separator ({@code FOOT} left cell + {@code HEAD} right cell).
 *
 * <p>Splits Water or planetary Ice into stoichiometric Hydrogen &amp; Oxygen (cryogenic liquid or gas phase)
 * plus trace Deuterium from Dense Ice, with direct right-click bucket interaction and 3D sub-zones.
 */
public class ElectrolyticSeparatorBlock extends MachineBlock implements IndustrialMultiblockMasterBlock {
    public static final MapCodec<ElectrolyticSeparatorBlock> CODEC = simpleCodec(ElectrolyticSeparatorBlock::new);
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;

    private static final VoxelShape FOOT_NORTH_SHAPE = Shapes.or(
            Block.box(0.5, 0.0, 0.8, 16.0, 5.0, 15.2),
            Block.box(1.5, 5.0, 2.0, 16.0, 15.6, 14.4)
    );
    private static final VoxelShape HEAD_NORTH_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.8, 15.5, 5.0, 15.2),
            Block.box(0.0, 5.0, 2.0, 14.5, 15.6, 14.4)
    );
    private static final VoxelShape[] FOOT_SHAPES = IndustrialMultiblockBlueprint.buildHorizontalShapes(FOOT_NORTH_SHAPE);
    private static final VoxelShape[] HEAD_SHAPES = IndustrialMultiblockBlueprint.buildHorizontalShapes(HEAD_NORTH_SHAPE);

    public ElectrolyticSeparatorBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState().setValue(PART, BedPart.FOOT));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@NotNull BlockPlaceContext ctx) {
        BlockState base = super.getStateForPlacement(ctx);
        if (base == null) {
            return null;
        }
        Direction facing = base.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos rightPos = ctx.getClickedPos().relative(facing.getClockWise());
        Level level = ctx.getLevel();
        if (level.getBlockState(rightPos).canBeReplaced(ctx) && level.getWorldBorder().isWithinBounds(rightPos)) {
            return base.setValue(PART, BedPart.FOOT);
        }
        return null;
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && state.getValue(PART) == BedPart.FOOT) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos rightPos = pos.relative(facing.getClockWise());
            level.setBlock(rightPos, state.setValue(PART, BedPart.HEAD), Block.UPDATE_ALL);
        }
    }

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BedPart part = state.getValue(PART);
            BlockPos partnerPos = part == BedPart.FOOT
                    ? pos.relative(facing.getClockWise())
                    : pos.relative(facing.getCounterClockWise());
            BlockState partnerState = level.getBlockState(partnerPos);
            if (partnerState.is(this) && partnerState.getValue(PART) != part) {
                level.setBlock(partnerPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
                if (part == BedPart.HEAD && !player.isCreative()) {
                    Block.dropResources(partnerState, level, partnerPos, level.getBlockEntity(partnerPos), player, player.getMainHandItem());
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BedPart part = state.getValue(PART);
            BlockPos partnerPos = part == BedPart.FOOT
                    ? pos.relative(facing.getClockWise())
                    : pos.relative(facing.getCounterClockWise());
            BlockState partnerState = level.getBlockState(partnerPos);
            if (partnerState.is(this) && partnerState.getValue(PART) != part) {
                level.setBlock(partnerPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    public static @NotNull BlockPos resolveFootPos(@NotNull BlockPos pos, @NotNull BlockState state) {
        if (state.hasProperty(PART) && state.getValue(PART) == BedPart.HEAD
                && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise());
        }
        return pos;
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        int idx = IndustrialMultiblockBlueprint.horizontalIndex(facing);
        return state.getValue(PART) == BedPart.HEAD ? HEAD_SHAPES[idx] : FOOT_SHAPES[idx];
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    @Override
    public float getShadeBrightness(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return true;
    }

    @Override
    public @Nullable MachineBlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return state.getValue(PART) == BedPart.FOOT ? new ElectrolyticSeparatorBlockEntity(pos, state) : null;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
            @NotNull ItemStack stack,
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull BlockHitResult hit
    ) {
        BlockPos footPos = resolveFootPos(pos, state);
        if (level.getBlockEntity(footPos) instanceof ElectrolyticSeparatorBlockEntity be) {
            if (IndustrialFluidBucketHelper.tryInteract(level, pos, player, hand, be.fluidStorage(), be::syncImmediately)) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, be.getSubZoneOrigin(), be.getSubZoneFacing(), hit, be.getSubZones());
            if (zone != null) {
                InteractionResult res = be.interactSubZone(player, hand, zone, hit);
                if (res.consumesAction()) {
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
            }
            if (!level.isClientSide) {
                be.openMachineMenu(player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public @NotNull InteractionResult useWithoutItem(
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull BlockHitResult hit
    ) {
        BlockPos footPos = resolveFootPos(pos, state);
        if (level.getBlockEntity(footPos) instanceof ElectrolyticSeparatorBlockEntity be) {
            SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, be.getSubZoneOrigin(), be.getSubZoneFacing(), hit, be.getSubZones());
            if (zone != null) {
                InteractionResult res = be.interactSubZone(player, InteractionHand.MAIN_HAND, zone, hit);
                if (res.consumesAction()) {
                    return res;
                }
            }
            if (!level.isClientSide) {
                be.openMachineMenu(player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }
}
