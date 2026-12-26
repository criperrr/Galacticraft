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

import dev.galacticraft.api.platform.PlatformUpgradeFamily;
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
 * Modular adaptive upgrade module installable into a formed rocket platform's
 * {@link dev.galacticraft.mod.content.block.platform.PlatformUpgradeSocketBlock}.
 */
public class PlatformUpgradeItem extends Item {
    private final PlatformUpgradeFamily family;
    private final PlatformUpgradeTier tier;

    public PlatformUpgradeItem(
            @NotNull PlatformUpgradeFamily family,
            @NotNull PlatformUpgradeTier tier
    ) {
        super(new Item.Properties().stacksTo(1).rarity(rarityFor(tier)));
        this.family = family;
        this.tier = tier;
    }

    public @NotNull PlatformUpgradeFamily getFamily() {
        return this.family;
    }

    public @NotNull PlatformUpgradeTier getTier() {
        return this.tier;
    }

    private static Rarity rarityFor(PlatformUpgradeTier tier) {
        return switch (tier) {
            case MK1 -> Rarity.COMMON;
            case MK2 -> Rarity.UNCOMMON;
            case MK3 -> Rarity.RARE;
        };
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.galacticraft.platform_upgrade.family." + this.family.getSerializedName())
                .withStyle(ChatFormatting.AQUA)
                .append(Component.literal(" · " + this.tier.displayLabel()).withStyle(ChatFormatting.GOLD)));
        tooltip.add(Component.translatable(
                "tooltip.galacticraft.platform_upgrade.min_size",
                this.tier.minimumPlatformSize().getSerializedName()
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.galacticraft.platform_upgrade.build_time",
                this.tier.baseConstructionTicks() / 20
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                this.family.blocksLaunchDuringWork()
                        ? "tooltip.galacticraft.platform_upgrade.interlock.blocks"
                        : "tooltip.galacticraft.platform_upgrade.interlock.allows"
        ).withStyle(this.family.blocksLaunchDuringWork() ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
    }
}
