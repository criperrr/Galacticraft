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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.content.block.platform.CampusLabType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Endgame T4 construction kit item for assembling one of the four walkable Campus Laboratories
 * on the cardinal apron bays of a formed {@code vertical_11x11} launch platform.
 */
public class CampusLabKitItem extends Item {
    public static final int BASE_CONSTRUCTION_TICKS = 2400; // 120s base

    private final CampusLabType labType;

    public CampusLabKitItem(@NotNull CampusLabType labType) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
        this.labType = labType;
    }

    public @NotNull CampusLabType getLabType() {
        return this.labType;
    }

    public static int scaledConstructionTicks(@NotNull GCModDifficulty difficulty, boolean creativeInstant) {
        if (creativeInstant) {
            return 0;
        }
        return Math.max(1, Math.round(BASE_CONSTRUCTION_TICKS * difficulty.platformConstructionScale()));
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(this.labType.translationKey()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.campus_lab_kit.requires_11x11").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.galacticraft.campus_lab_kit.build_time", BASE_CONSTRUCTION_TICKS / 20).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.galacticraft.campus_lab_kit.non_blocking").withStyle(ChatFormatting.GREEN));
    }
}
