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
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Formed Master block for the {@code 3x2x2} Industrial Arc Furnace IE multiblock.
 *
 * <p>Uses {@link RenderShape#ENTITYBLOCK_ANIMATED} during the 4-stage mechanical assembly sequence
 * ({@link #ASSEMBLING} = {@code true}) and switches to {@link RenderShape#MODEL} once assembled so
 * Sodium bakes the entire static {@code 3x2x2} {@code machine_v5/} hull into chunk VBOs.
 */
public class IndustrialArcFurnaceBlock extends MachineBlock implements dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockMasterBlock {
    public static final MapCodec<IndustrialArcFurnaceBlock> CODEC = simpleCodec(IndustrialArcFurnaceBlock::new);
    public static final BooleanProperty ASSEMBLING = BooleanProperty.create("assembling");

    /**
     * Canonical {@link Direction#NORTH}-facing {@link VoxelShape} for the master cell {@code (1, 0, 0)},
     * fitted to the open crucible hearth, pouring spout, and side refractory cheeks.
     */
    public static final VoxelShape MASTER_NORTH_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 3.5, 16.0),
            Block.box(0.5, 3.5, 2.5, 15.5, 9.5, 16.0),
            Block.box(4.2, 6.0, 0.3, 11.8, 9.4, 2.5),
            Block.box(0.0, 3.5, 4.2, 1.5, 14.6, 16.0),
            Block.box(14.5, 3.5, 4.2, 16.0, 14.6, 16.0)
    ).optimize();

    private static final VoxelShape[] MASTER_SHAPES = IndustrialMultiblockBlueprint.buildHorizontalShapes(MASTER_NORTH_SHAPE);

    public IndustrialArcFurnaceBlock(@NotNull Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState().setValue(ASSEMBLING, false));
    }

    @Override
    protected @NotNull MapCodec<? extends IndustrialArcFurnaceBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ASSEMBLING);
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        return MASTER_SHAPES[IndustrialMultiblockBlueprint.horizontalIndex(facing)];
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return state.getValue(ASSEMBLING) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    @Override
    protected float getShadeBrightness(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return true;
    }

    @Override
    public @Nullable MachineBlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new IndustrialArcFurnaceBlockEntity(pos, state);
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
        if (level.getBlockEntity(pos) instanceof IndustrialArcFurnaceBlockEntity be) {
            SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, be.getSubZoneOrigin(), be.getSubZoneFacing(), hit, be.getSubZones());
            if (zone != null) {
                InteractionResult res = be.interactSubZone(player, hand, zone, hit);
                if (res.consumesAction()) {
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
            }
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
        if (level.getBlockEntity(pos) instanceof IndustrialArcFurnaceBlockEntity be) {
            SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, be.getSubZoneOrigin(), be.getSubZoneFacing(), hit, be.getSubZones());
            if (zone != null) {
                InteractionResult res = be.interactSubZone(player, InteractionHand.MAIN_HAND, zone, hit);
                if (res.consumesAction()) {
                    return res;
                }
            }
            if (!level.isClientSide && !be.isAssembling()) {
                be.openMachineMenu(player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull net.minecraft.world.level.LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new ItemStack(dev.galacticraft.mod.content.GCBlocks.METALLURGY_CORE);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof IndustrialArcFurnaceBlockEntity be) {
            be.disassemble(pos, !player.isCreative());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof IndustrialArcFurnaceBlockEntity be) {
            // Safety net for explosions (onExplosionHit removes BE before wasExploded) and non-player removals (/setblock)
            be.disassemble(pos, true);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void wasExploded(@NotNull Level level, @NotNull BlockPos pos, @NotNull Explosion explosion) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof IndustrialArcFurnaceBlockEntity be) {
            be.disassemble(pos, true);
        }
        super.wasExploded(level, pos, explosion);
    }
}
