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

import dev.galacticraft.api.platform.PlatformUpgradeTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Installable Antenna Module ({@code Mk I}, {@code Mk II}, or {@code Mk III}) for the dedicated
 * antenna slot inside the Aerospace DataPad OS {@code Flight Ops} app.
 */
public class DataPadAntennaItem extends Item {
    private final PlatformUpgradeTier tier;

    public DataPadAntennaItem(@NotNull PlatformUpgradeTier tier, @NotNull Properties properties) {
        super(properties.stacksTo(1).rarity(rarityFor(tier)));
        this.tier = tier;
    }

    public @NotNull PlatformUpgradeTier getTier() {
        return this.tier;
    }

    public int getTierLevel() {
        return this.tier.level();
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        String rangeKey = switch (this.tier) {
            case MK1 -> "tooltip.galacticraft.datapad_antenna.range.mk1";
            case MK2 -> "tooltip.galacticraft.datapad_antenna.range.mk2";
            case MK3 -> "tooltip.galacticraft.datapad_antenna.range.mk3";
        };
        tooltip.add(Component.translatable(rangeKey).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.datapad_antenna.effective_rule").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.galacticraft.datapad_antenna.install_hint").withStyle(ChatFormatting.YELLOW));
    }

    private static Rarity rarityFor(PlatformUpgradeTier tier) {
        return switch (tier) {
            case MK1 -> Rarity.COMMON;
            case MK2 -> Rarity.UNCOMMON;
            case MK3 -> Rarity.RARE;
        };
    }
}
