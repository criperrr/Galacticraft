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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Tiered Reverse-Osmosis / Activated-Carbon / Nanoporous Ceramic filter cartridge used inside
 * the {@link dev.galacticraft.mod.content.block.entity.machine.WaterPurifierBlockEntity}.
 * Higher tiers are crafted from advanced aerospace compounds, last significantly longer,
 * process faster with lower energy draw, resist sulfuric acid corrosion, and deliver lower TDS purity.
 */
public class WaterFilterCartridgeItem extends Item {
    public enum Tier {
        CARBON(1, 128, 1.5F, 1.00F, 3, 32, 0.00F, ChatFormatting.GRAY),
        COMPOSITE_RO(2, 512, 2.0F, 0.85F, 2, 8, 0.05F, ChatFormatting.AQUA),
        ADVANCED_CERAMIC(3, 2048, 3.0F, 0.70F, 1, 1, 0.15F, ChatFormatting.LIGHT_PURPLE);

        private final int tierLevel;
        private final int durability;
        private final float speedMultiplier;
        private final float energyMultiplier;
        private final int acidWearMultiplier;
        private final int outputTdsDeciPpm;
        private final float byproductBonusChance;
        private final ChatFormatting color;

        Tier(int tierLevel, int durability, float speedMultiplier, float energyMultiplier,
             int acidWearMultiplier, int outputTdsDeciPpm, float byproductBonusChance, ChatFormatting color) {
            this.tierLevel = tierLevel;
            this.durability = durability;
            this.speedMultiplier = speedMultiplier;
            this.energyMultiplier = energyMultiplier;
            this.acidWearMultiplier = acidWearMultiplier;
            this.outputTdsDeciPpm = outputTdsDeciPpm;
            this.byproductBonusChance = byproductBonusChance;
            this.color = color;
        }

        public int getTierLevel() {
            return this.tierLevel;
        }

        public int getDurability() {
            return this.durability;
        }

        public float getSpeedMultiplier() {
            return this.speedMultiplier;
        }

        public float getEnergyMultiplier() {
            return this.energyMultiplier;
        }

        public int getAcidWearMultiplier() {
            return this.acidWearMultiplier;
        }

        public int getOutputTdsDeciPpm() {
            return this.outputTdsDeciPpm;
        }

        public float getByproductBonusChance() {
            return this.byproductBonusChance;
        }

        public ChatFormatting getColor() {
            return this.color;
        }
    }

    private final Tier tier;

    public WaterFilterCartridgeItem(Tier tier, Properties properties) {
        super(properties.durability(tier.getDurability()).stacksTo(1));
        this.tier = tier;
    }

    public Tier getTier() {
        return this.tier;
    }

    public static int getIntegrityPercent(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
            return 0;
        }
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        return Math.round((remaining * 100.0F) / stack.getMaxDamage());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        int integrity = getIntegrityPercent(stack);
        int energySavingPct = Math.round((1.0F - this.tier.getEnergyMultiplier()) * 100.0F);
        tooltip.add(Component.literal(String.format("Tier %d • %.1fx Speed • TDS %.1f ppm",
                this.tier.getTierLevel(), this.tier.getSpeedMultiplier(), this.tier.getOutputTdsDeciPpm() / 10.0F))
                .withStyle(this.tier.getColor()));
        if (energySavingPct > 0) {
            tooltip.add(Component.literal(String.format("Energy: -%d%% • Acid Wear: %dx",
                    energySavingPct, this.tier.getAcidWearMultiplier()))
                    .withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.literal(String.format("Acid Wear: %dx", this.tier.getAcidWearMultiplier()))
                    .withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.literal(String.format("Membrane Integrity: %d%% (%d/%d)",
                integrity, Math.max(0, stack.getMaxDamage() - stack.getDamageValue()), stack.getMaxDamage()))
                .withStyle(integrity > 25 ? ChatFormatting.GRAY : ChatFormatting.RED));
    }
}
