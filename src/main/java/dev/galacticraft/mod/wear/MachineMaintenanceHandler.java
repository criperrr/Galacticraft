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

package dev.galacticraft.mod.wear;

import dev.galacticraft.api.wear.MachineMaintenanceSpec;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.block.entity.MachinePartBlockEntity;
import dev.galacticraft.mod.content.block.entity.SolarPanelPartBlockEntity;
import dev.galacticraft.mod.content.item.AerospaceRepairKitItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Handles direct in-world component installation, hot-swapping, and {@link AerospaceRepairKitItem}
 * field repairs on any maintained {@link MachineBlockEntity} (including multiblock proxy voxels
 * such as {@link SolarPanelPartBlockEntity} and {@link MachinePartBlockEntity}).
 */
public final class MachineMaintenanceHandler {
    private MachineMaintenanceHandler() {
    }

    public static @NotNull InteractionResult onUseBlock(
            @NotNull Player player,
            @NotNull Level level,
            @NotNull InteractionHand hand,
            @NotNull BlockHitResult hitResult
    ) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            return InteractionResult.PASS;
        }

        if (held.is(GCItems.EM_SHIELDING_UPGRADE)) {
            MachineBlockEntity machine = resolveMachine(level, hitResult.getBlockPos());
            if (machine == null || !(machine instanceof MachineMaintenanceHost host)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                if (!machine.getSecurity().hasAccess(player)) {
                    return InteractionResult.PASS;
                }
                if (host.gc$isEmShielded()) {
                    player.displayClientMessage(
                            Component.translatable("message.galacticraft.em_shielding.already_installed").withStyle(ChatFormatting.YELLOW),
                            true
                    );
                    return InteractionResult.CONSUME;
                }
                host.gc$setEmShielded(true);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                BlockPos targetPos = machine.getBlockPos();
                serverLevel.playSound(null, targetPos, GCSounds.SUIT_REPAIR_TOOL, SoundSource.BLOCKS, 0.7F, 1.35F);
                serverLevel.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        targetPos.getX() + 0.5D, targetPos.getY() + 0.9D, targetPos.getZ() + 0.5D,
                        10, 0.3D, 0.25D, 0.3D, 0.05D
                );
                player.displayClientMessage(
                        Component.translatable("message.galacticraft.em_shielding.installed").withStyle(ChatFormatting.AQUA),
                        true
                );
                return InteractionResult.CONSUME;
            }
            return InteractionResult.SUCCESS;
        }

        boolean isRepairKit = held.getItem() instanceof AerospaceRepairKitItem;
        if (!isRepairKit && !MachineMaintenanceRegistry.isRegisteredMachinePart(held.getItem())) {
            return InteractionResult.PASS;
        }

        MachineBlockEntity machine = resolveMachine(level, hitResult.getBlockPos());
        if (machine == null || !(machine instanceof MachineMaintenanceHost host)) {
            return InteractionResult.PASS;
        }
        MachineMaintenanceSpec spec = host.gc$getMaintenanceSpec();
        if (spec == null) {
            return InteractionResult.PASS;
        }

        if (isRepairKit) {
            if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                if (!machine.getSecurity().hasAccess(player)) {
                    return InteractionResult.PASS;
                }
                host.gc$ensureComponentsInitialized(DifficultyProfileSavedData.get(serverLevel).getDifficulty());
                if (host.gc$tryFieldRepairComponent(player)) {
                    AerospaceRepairKitItem.consumeCharge(player, hand, held);
                }
                // Consume even when cap/empty message is shown so the machine GUI does not pop open over the feedback
                return InteractionResult.CONSUME;
            }
            return InteractionResult.SUCCESS;
        }

        // Held item is a registered machine component — check if it matches this machine
        if (!spec.referencesItem(held.getItem())) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            // Check client visual cells if available; let server authoritatively decide if swap occurs
            return InteractionResult.SUCCESS;
        }

        if (level instanceof ServerLevel serverLevel) {
            if (!machine.getSecurity().hasAccess(player)) {
                return InteractionResult.PASS;
            }
            host.gc$ensureComponentsInitialized(DifficultyProfileSavedData.get(serverLevel).getDifficulty());
            if (!spec.acceptsAnyItem(held.getItem(), host.gc$isHardcoreComponentLayout())) {
                return InteractionResult.PASS;
            }
            if (host.gc$tryHotSwapComponent(player, held, -1)) {
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    public static @Nullable MachineBlockEntity resolveMachine(@NotNull Level level, @NotNull BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachineBlockEntity machine) {
            return machine;
        }
        if (be instanceof SolarPanelPartBlockEntity solarPart && solarPart.basePos != null) {
            BlockEntity base = level.getBlockEntity(solarPart.basePos);
            if (base instanceof MachineBlockEntity machine) {
                return machine;
            }
        }
        if (be instanceof MachinePartBlockEntity part && part.basePos != null) {
            BlockEntity base = level.getBlockEntity(part.basePos);
            if (base instanceof MachineBlockEntity machine) {
                return machine;
            }
        }
        return null;
    }
}
