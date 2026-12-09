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

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Dual-role PLSS breathing regulator and closed-loop CO2 scrubber manifold:
 * <ul>
 *   <li>Required to route oxygen tanks when unarmored or wearing IVA suits.</li>
 *   <li>When worn alongside any EVA suit chestplate (which integrates basic PLSS routing),
 *       acts as a closed-loop CO2 scrubber cutting oxygen consumption by 30% (and reducing
 *       suit regulator wear by 20% in Hardcore).</li>
 * </ul>
 */
public class OxygenGearItem extends AccessoryItem {
    public static final float EVA_SCRUBBER_OXYGEN_MULTIPLIER = 0.70F;
    public static final float HARDCORE_SCRUBBER_WEAR_MULTIPLIER = 0.80F;

    public OxygenGearItem(@NotNull Properties settings) {
        super(settings, SoundEvents.ARMOR_EQUIP_IRON);
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag type
    ) {
        tooltip.add(Component.translatable("tooltip.galacticraft.oxygen_gear.role").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.oxygen_gear.eva_scrubber").withStyle(ChatFormatting.GREEN));
        super.appendHoverText(stack, context, tooltip, type);
    }
}
