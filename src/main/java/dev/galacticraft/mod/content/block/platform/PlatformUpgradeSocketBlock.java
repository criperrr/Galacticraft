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

import com.mojang.serialization.MapCodec;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.PlatformUpgradeSocketBlockEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Industrial upgrade mounting pedestal placed along a platform's separated Upgrade Wing
 * to anchor modular rocket assembly and launch pad upgrades with exclusive physical I/O.
 */
public class PlatformUpgradeSocketBlock extends BaseEntityBlock {
    public static final MapCodec<PlatformUpgradeSocketBlock> CODEC = simpleCodec(PlatformUpgradeSocketBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public PlatformUpgradeSocketBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlatformUpgradeSocketBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (stack.getItem() instanceof PlatformUpgradeItem) {
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            if (level.getBlockEntity(pos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
                HangarTerminalBlockEntity master = socketBe.resolveMaster();
                if (master != null && master.isFormed()) {
                    int idx = socketBe.getSocketIndex() >= 0 ? socketBe.getSocketIndex() : master.findSocketIndex(pos);
                    if (idx >= 0 && master.tryInstallUpgrade(idx, stack, player instanceof ServerPlayer sp ? sp : null)) {
                        return ItemInteractionResult.CONSUME;
                    }
                    return ItemInteractionResult.SUCCESS;
                }
                player.displayClientMessage(
                        Component.literal("[UPGRADE] Forme a plataforma no Terminal antes de instalar módulos.")
                                .withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
            return ItemInteractionResult.SUCCESS;
        }

        if (stack.is(GCItems.STANDARD_WRENCH) || stack.is(GCItems.VEHICLE_WRENCH)) {
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            if (level.getBlockEntity(pos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
                HangarTerminalBlockEntity master = socketBe.resolveMaster();
                if (master != null && master.isFormed()) {
                    int idx = socketBe.getSocketIndex() >= 0 ? socketBe.getSocketIndex() : master.findSocketIndex(pos);
                    if (idx >= 0) {
                        master.tryRemoveOrCancelUpgrade(idx, player instanceof ServerPlayer sp ? sp : null);
                        return ItemInteractionResult.CONSUME;
                    }
                }
            }
            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult
    ) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
            HangarTerminalBlockEntity master = socketBe.resolveMaster();
            if (master == null || !master.isFormed()) {
                player.displayClientMessage(
                        Component.literal("[SOCKET] Não conectado a uma plataforma formada.")
                                .withStyle(ChatFormatting.GRAY),
                        true
                );
                return InteractionResult.CONSUME;
            }
            int idx = socketBe.getSocketIndex() >= 0 ? socketBe.getSocketIndex() : master.findSocketIndex(pos);
            if (idx < 0) {
                return InteractionResult.PASS;
            }
            if (player.isShiftKeyDown()) {
                master.tryRemoveOrCancelUpgrade(idx, player instanceof ServerPlayer sp ? sp : null);
                return InteractionResult.CONSUME;
            }
            PlatformUpgradeSlotState slot = master.getUpgradeSlot(idx);
            if (slot == null || slot.isEmpty()) {
                player.displayClientMessage(
                        Component.literal("[SOCKET #" + (idx + 1) + "] Vazio · Máx "
                                + dev.galacticraft.api.platform.PlatformUpgradeTier.byLevel(master.getPlatformSize().maxUpgradeTier()).displayLabel()
                                + " (clique com módulo para instalar)")
                                .withStyle(ChatFormatting.AQUA),
                        true
                );
            } else if (slot.isWorkInProgress()) {
                int pct = Math.round(slot.workFraction() * 100.0F);
                int remainingSec = Math.max(0, (slot.workTotalTicks() - slot.workProgressTicks() + 19) / 20);
                String verb = slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING ? "Instalando" : "Removendo";
                player.displayClientMessage(
                        Component.literal("[SOCKET #" + (idx + 1) + "] " + verb + " "
                                + slot.family().getSerializedName() + " " + slot.tier().displayLabel()
                                + " (" + pct + "%, " + remainingSec + "s · Shift+Clique para cancelar)")
                                .withStyle(ChatFormatting.YELLOW),
                        true
                );
            } else {
                player.displayClientMessage(
                        Component.literal("[SOCKET #" + (idx + 1) + "] Ativo: "
                                + slot.family().getSerializedName() + " " + slot.tier().displayLabel()
                                + " (Shift+Clique ou Chave para remover)")
                                .withStyle(ChatFormatting.GREEN),
                        true
                );
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public @NotNull BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
            HangarTerminalBlockEntity master = socketBe.resolveMaster();
            if (master != null && master.isFormed()) {
                master.onProxyBroken(level, pos, player, !player.isCreative());
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockPos masterPos = MultiblockLinkManager.getMasterPos(level, pos);
            if (masterPos != null && level.isLoaded(masterPos)
                    && level.getBlockEntity(masterPos) instanceof HangarTerminalBlockEntity master
                    && master.isFormed()) {
                master.onProxyBroken(level, pos, null, false);
            }
            MultiblockLinkManager.unlink(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
