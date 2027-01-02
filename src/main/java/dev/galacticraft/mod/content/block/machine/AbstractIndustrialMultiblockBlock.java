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

import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.mod.content.block.entity.machine.AbstractIndustrialMultiblockBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockMasterBlock;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Shared base block for formed {@code 3x2x2} Immersive-Engineering-style industrial multiblock masters.
 *
 * <p>Uses precomputed {@code static final VoxelShape[]} arrays provided by subclasses (never calling
 * {@code IndustrialMultiblockRegistry.get(...)} inside {@link #getShape}), supports 4-stage mechanical
 * assembly via {@link #ASSEMBLING}, routes clickable 3D sub-zones, and guarantees lossless disassembly.
 */
public abstract class AbstractIndustrialMultiblockBlock extends MachineBlock implements IndustrialMultiblockMasterBlock {
    public static final BooleanProperty ASSEMBLING = BooleanProperty.create("assembling");

    protected AbstractIndustrialMultiblockBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState().setValue(ASSEMBLING, false));
    }

    protected abstract @NotNull VoxelShape[] getMasterShapes();

    protected abstract @NotNull Block getCloneCoreBlock();

    private static int horizontalIndex(@NotNull Direction facing) {
        return IndustrialMultiblockBlueprint.horizontalIndex(facing);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ASSEMBLING);
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        return this.getMasterShapes()[horizontalIndex(facing)];
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return state.getValue(ASSEMBLING) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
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
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new ItemStack(this.getCloneCoreBlock());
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
        if (level.getBlockEntity(pos) instanceof AbstractIndustrialMultiblockBlockEntity be) {
            if (be.isAssembling()) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (be.tryDirectBucketInteraction(level, pos, player, hand)) {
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
        if (level.getBlockEntity(pos) instanceof AbstractIndustrialMultiblockBlockEntity be) {
            if (be.isAssembling()) {
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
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

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AbstractIndustrialMultiblockBlockEntity be) {
            be.disassemble(pos, !player.isCreative());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AbstractIndustrialMultiblockBlockEntity be) {
            be.disassemble(pos, false);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void wasExploded(@NotNull Level level, @NotNull BlockPos pos, @NotNull Explosion explosion) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AbstractIndustrialMultiblockBlockEntity be) {
            be.disassemble(pos, true);
        }
        super.wasExploded(level, pos, explosion);
    }
}
