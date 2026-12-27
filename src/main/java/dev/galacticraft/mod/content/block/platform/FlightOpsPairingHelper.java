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

import dev.galacticraft.api.component.DataPadFlightOpsData;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.MachinePartBlockEntity;
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import dev.galacticraft.mod.content.item.AerospaceManualItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shared interaction helper for pairing / unpairing platform terminals ({@code Hangar},
 * {@code LandingPad}, {@code VehiclePad}) with an Aerospace DataPad ({@code AEROSPACE_MANUAL})
 * by clicking either the lower terminal block or its upper {@code MachinePartBlock} proxy.
 */
public final class FlightOpsPairingHelper {
    private FlightOpsPairingHelper() {
    }

    /**
     * Resolves {@code targetPos} (including upper {@code MachinePartBlock} proxies) to the master
     * terminal {@link BlockEntity}, if any.
     */
    public static @Nullable BlockEntity resolveTerminalEntity(@NotNull Level level, @NotNull BlockPos targetPos) {
        BlockEntity be = level.getBlockEntity(targetPos);
        if (be instanceof MachinePartBlockEntity part && part.basePos != null) {
            be = level.getBlockEntity(part.basePos);
        }
        if (be instanceof HangarTerminalBlockEntity
                || be instanceof LandingPadTerminalBlockEntity
                || be instanceof VehiclePadTerminalBlockEntity) {
            return be;
        }
        return null;
    }

    /**
     * Handles clicking a terminal block with an {@link AerospaceManualItem}:
     * <ul>
     *   <li>If not paired yet: pairs the terminal by frequency/pos and returns success.</li>
     *   <li>If already paired and player is crouching (Shift): unpairs it and returns success.</li>
     *   <li>If already paired and not crouching: refreshes cached label/frequency and passes through so the terminal GUI opens normally.</li>
     * </ul>
     */
    public static @NotNull ItemInteractionResult tryInteractWithTerminal(
            @NotNull Level level,
            @NotNull BlockPos clickedPos,
            @NotNull Player player,
            @NotNull ItemStack stack
    ) {
        if (!(stack.getItem() instanceof AerospaceManualItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockEntity terminal = resolveTerminalEntity(level, clickedPos);
        if (terminal == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        BlockPos basePos = terminal.getBlockPos().immutable();
        ResourceLocation dim = level.dimension().location();
        DataPadFlightOpsData data = stack.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        boolean alreadyPaired = data.isPaired(dim, basePos);

        if (alreadyPaired && !player.isShiftKeyDown()) {
            // Silently refresh cached name/frequency on server, then let normal terminal GUI open
            if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                DataPadFlightOpsData.PairedTerminal updated = buildPairedEntry(serverLevel, terminal);
                stack.set(GCDataComponents.DATAPAD_FLIGHT_OPS, data.withPaired(updated));
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }

        ServerLevel serverLevel = (ServerLevel) level;
        if (alreadyPaired) {
            String oldName = resolveTerminalLabel(terminal);
            stack.set(GCDataComponents.DATAPAD_FLIGHT_OPS, data.withoutPaired(dim, basePos));
            serverLevel.playSound(null, basePos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 0.72F);
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.flight_ops.unpaired", oldName).withStyle(ChatFormatting.YELLOW),
                    true
            );
            return ItemInteractionResult.SUCCESS;
        }

        DataPadFlightOpsData.PairedTerminal entry = buildPairedEntry(serverLevel, terminal);
        stack.set(GCDataComponents.DATAPAD_FLIGHT_OPS, data.withPaired(entry));
        serverLevel.playSound(null, basePos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.85F, 1.32F);
        player.displayClientMessage(
                Component.translatable("message.galacticraft.flight_ops.paired", entry.displayName(), entry.frequency())
                        .withStyle(ChatFormatting.AQUA),
                true
        );
        return ItemInteractionResult.SUCCESS;
    }

    public static @NotNull DataPadFlightOpsData.PairedTerminal buildPairedEntry(
            @NotNull ServerLevel level,
            @NotNull BlockEntity terminal
    ) {
        ResourceLocation dim = level.dimension().location();
        BlockPos pos = terminal.getBlockPos().immutable();
        if (terminal instanceof HangarTerminalBlockEntity hangar) {
            if (hangar.isFormed()) {
                hangar.ensurePadRegistered(level);
            }
            int freq = hangar.getPadFrequency();
            String label = hangar.getPadName();
            if (label == null || label.isBlank()) {
                label = freq > 0 ? ("Hangar #" + freq) : "Hangar";
            }
            return new DataPadFlightOpsData.PairedTerminal(freq, dim, pos, DataPadFlightOpsData.KIND_HANGAR, label);
        }
        if (terminal instanceof LandingPadTerminalBlockEntity landing) {
            if (landing.isPadFormed()) {
                landing.ensurePadRegistered(level);
            }
            int freq = landing.getPadFrequency();
            String label = landing.getPadName();
            if (label == null || label.isBlank()) {
                label = freq > 0 ? ("Landing #" + freq) : "Landing Pad";
            }
            return new DataPadFlightOpsData.PairedTerminal(freq, dim, pos, DataPadFlightOpsData.KIND_LANDING, label);
        }
        VehiclePadTerminalBlockEntity vehicle = (VehiclePadTerminalBlockEntity) terminal;
        int freq = vehicle.ensurePadFrequency();
        String label = vehicle.getPadName();
        if (label == null || label.isBlank()) {
            label = "Vehicle Pad #" + freq;
        }
        return new DataPadFlightOpsData.PairedTerminal(freq, dim, pos, DataPadFlightOpsData.KIND_VEHICLE, label);
    }

    private static @NotNull String resolveTerminalLabel(@NotNull BlockEntity terminal) {
        if (terminal instanceof HangarTerminalBlockEntity hangar) {
            return !hangar.getPadName().isBlank() ? hangar.getPadName() : ("Hangar #" + hangar.getPadFrequency());
        }
        if (terminal instanceof LandingPadTerminalBlockEntity landing) {
            return !landing.getPadName().isBlank() ? landing.getPadName() : ("Landing #" + landing.getPadFrequency());
        }
        VehiclePadTerminalBlockEntity vehicle = (VehiclePadTerminalBlockEntity) terminal;
        return !vehicle.getPadName().isBlank() ? vehicle.getPadName() : ("Vehicle Pad #" + vehicle.getPadFrequency());
    }
}
