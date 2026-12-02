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
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Master controller block at the {@code (0, 0, 0)} corner of the {@code 2x2x2} Astro Miner Docking Base.
 * Handles power storage, 72-slot ore unloading, vehicle linking/deployment/recall, and telemetry UI.
 */
public class AstroMinerBaseBlock extends BaseEntityBlock {
    public static final MapCodec<AstroMinerBaseBlock> CODEC = simpleCodec(AstroMinerBaseBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public AstroMinerBaseBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return AstroMinerBasePartBlock.getBayCellShape(0, 0, 0, state.getValue(FACING));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@NotNull BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos origin = ctx.getClickedPos();
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = 0; dz <= 1; dz++) {
                    BlockPos check = origin.offset(dx, dy, dz);
                    if (!level.isInWorldBounds(check) || !level.getBlockState(check).canBeReplaced(ctx)) {
                        return null;
                    }
                }
            }
        }
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            @Nullable LivingEntity placer,
            @NotNull ItemStack stack
    ) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) {
            return;
        }
        Direction facing = state.getValue(FACING);
        BlockState partBase = GCBlocks.ASTRO_MINER_BASE_PART.defaultBlockState()
                .setValue(AstroMinerBasePartBlock.FACING, facing);
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = 0; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos target = pos.offset(dx, dy, dz);
                    level.setBlock(
                            target,
                            partBase
                                    .setValue(AstroMinerBasePartBlock.OFFSET_X, dx)
                                    .setValue(AstroMinerBasePartBlock.OFFSET_Y, dy)
                                    .setValue(AstroMinerBasePartBlock.OFFSET_Z, dz),
                            Block.UPDATE_ALL
                    );
                }
            }
        }
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof AstroMinerBaseBlockEntity baseBe) {
                Containers.dropContents(level, pos, baseBe.getInventory());
                Containers.dropContents(level, pos, baseBe.getBatteryInventory());
                if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                    var data = dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.get(serverLevel);
                    for (ItemStack pending : data.drainPendingBaseDeposits(pos)) {
                        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, pending);
                    }
                    var linkedId = baseBe.getLinkedMinerId();
                    if (linkedId != null) {
                        var rec = data.getMiner(linkedId);
                        if (rec != null) {
                            if (rec.materialized) {
                                dev.galacticraft.mod.content.vehicle.mining.AstroMinerSimulationManager.dematerializeMiner(serverLevel, data, rec);
                            }
                            for (ItemStack cargo : rec.onboardCargo) {
                                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, cargo);
                            }
                            ItemStack crate = dev.galacticraft.mod.content.item.VehicleCrateItem.createCrate(
                                    rec.configuration.withStoredEnergy(rec.energyStored)
                            );
                            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, crate);
                            data.removeMiner(linkedId);
                        }
                    }
                }
            }
            if (!level.isClientSide) {
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dy = 0; dy <= 1; dy++) {
                        for (int dz = 0; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) {
                                continue;
                            }
                            BlockPos partPos = pos.offset(dx, dy, dz);
                            if (level.getBlockState(partPos).is(GCBlocks.ASTRO_MINER_BASE_PART)) {
                                level.setBlock(partPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                            }
                        }
                    }
                }
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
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
        if (this.tryHandleCrateLink(stack, level, pos, player)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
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
        return this.openBaseMenu(level, pos, player);
    }

    /**
     * Forwarded entry point called by {@link AstroMinerBasePartBlock} proxy blocks so clicking
     * any of the 8 blocks of the {@code 2x2x2} docking base opens the UI or links a Vehicle Crate.
     */
    public @NotNull InteractionResult onProxyUse(
            @NotNull Level level,
            @NotNull BlockPos masterPos,
            @NotNull Player player,
            @NotNull InteractionHand hand
    ) {
        ItemStack held = player.getItemInHand(hand);
        if (this.tryHandleCrateLink(held, level, masterPos, player)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return this.openBaseMenu(level, masterPos, player);
    }

    private boolean tryHandleCrateLink(@NotNull ItemStack stack, @NotNull Level level, @NotNull BlockPos masterPos, @NotNull Player player) {
        if (level.getBlockEntity(masterPos) instanceof AstroMinerBaseBlockEntity baseBe) {
            return baseBe.tryLinkVehicleCrate(stack, player);
        }
        return false;
    }

    private @NotNull InteractionResult openBaseMenu(@NotNull Level level, @NotNull BlockPos masterPos, @NotNull Player player) {
        if (!level.isClientSide && level.getBlockEntity(masterPos) instanceof AstroMinerBaseBlockEntity baseBe) {
            player.openMenu(baseBe);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new AstroMinerBaseBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            @NotNull Level level,
            @NotNull BlockState state,
            @NotNull BlockEntityType<T> type
    ) {
        return level.isClientSide ? null : createTickerHelper(
                type, GCBlockEntityTypes.ASTRO_MINER_BASE, AstroMinerBaseBlockEntity::serverTick
        );
    }
}
