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

package dev.galacticraft.mod.content.item;

import dev.galacticraft.api.component.DataPadFlightOpsData;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.mod.content.block.platform.FlightOpsPairingHelper;
import dev.galacticraft.mod.manual.ManualClientBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Physical item for the interactive, progressive Galacticraft 5 Aerospace Manual ({@code AEROSPACE_MANUAL}).
 * Opens the client-side {@code AerospaceManualScreen} with zero menu/packet overhead and supports
 * frequency pairing when clicked on any platform terminal ({@code Hangar}, {@code LandingPad},
 * or {@code VehiclePad}).
 */
public class AerospaceManualItem extends Item {
    public AerospaceManualItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        ItemInteractionResult res = FlightOpsPairingHelper.tryInteractWithTerminal(
                context.getLevel(),
                context.getClickedPos(),
                player,
                context.getItemInHand()
        );
        if (res.consumesAction()) {
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }
        if (context.getLevel().isClientSide
                && dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialHologramClientBridge.handleDataPadClient(context)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.85F, 1.05F);
            ManualClientBridge.openManual(null);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.galacticraft.aerospace_manual.desc1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.galacticraft.aerospace_manual.desc2").withStyle(ChatFormatting.GRAY));
        DataPadFlightOpsData ops = stack.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        if (ops.antennaTier() > 0 || !ops.pairedTerminals().isEmpty()) {
            String antLabel = ops.antennaTier() > 0 ? ("Mk " + "I".repeat(ops.antennaTier())) : "Nenhuma";
            tooltip.add(Component.translatable("tooltip.galacticraft.aerospace_manual.flight_ops_summary", antLabel, ops.pairedTerminals().size())
                    .withStyle(ChatFormatting.GREEN));
        }
    }
}
