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

import dev.galacticraft.api.suit.AcidProtection;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.suit.SpaceSuitTier;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Dual-line 3D space suit armor piece (IVA Flight/Atmospheric or EVA Orbital/Cryo/Hyperbaric/Mk.IV).
 */
public class SpaceSuitArmorItem extends ArmorItem implements SpaceSuitPiece {
    private final SpaceSuitTier suitTier;

    public SpaceSuitArmorItem(
            @NotNull SpaceSuitTier suitTier,
            @NotNull Holder<ArmorMaterial> material,
            @NotNull Type type,
            int durabilityMultiplier,
            @NotNull Properties properties
    ) {
        super(material, type, properties.durability(type.getDurability(durabilityMultiplier)));
        this.suitTier = suitTier;
    }

    @Override
    public @NotNull SpaceSuitTier getSuitTier() {
        return this.suitTier;
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);

        Component classBadge = this.suitTier.isIva()
                ? Component.translatable(Translations.Suit.CLASS_IVA).withStyle(ChatFormatting.GREEN)
                : Component.translatable(Translations.Suit.CLASS_EVA).withStyle(ChatFormatting.AQUA);
        tooltip.add(classBadge);

        tooltip.add(Component.translatable(
                Translations.Suit.TOOLTIP_TEMP,
                String.format(Locale.ROOT, "%+.0f\u00B0C", this.suitTier.minTempC()),
                String.format(Locale.ROOT, "%+.0f\u00B0C", this.suitTier.maxTempC())
        ).withStyle(ChatFormatting.GRAY));

        if (this.suitTier.vacuumRated()) {
            tooltip.add(Component.translatable(
                    Translations.Suit.TOOLTIP_PRESSURE_VACUUM,
                    String.format(Locale.ROOT, "%.0f atm", this.suitTier.maxPressureAtm())
            ).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable(
                    Translations.Suit.TOOLTIP_PRESSURE_IVA,
                    String.format(Locale.ROOT, "%.2f", this.suitTier.minPressureAtm()),
                    String.format(Locale.ROOT, "%.1f", this.suitTier.maxPressureAtm()),
                    this.suitTier.vacuumBailoutMultiplier()
            ).withStyle(ChatFormatting.YELLOW));
        }

        tooltip.add(Component.translatable(
                Translations.Suit.TOOLTIP_RADIATION,
                Math.round(this.suitTier.radiationShielding() * 100.0F)
        ).withStyle(ChatFormatting.LIGHT_PURPLE));

        if (this.suitTier.acidProtection() != AcidProtection.NONE) {
            String key = this.suitTier.acidProtection() == AcidProtection.FULL
                    ? Translations.Suit.TOOLTIP_ACID_FULL
                    : Translations.Suit.TOOLTIP_ACID_PARTIAL;
            tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GOLD));
        }

        if (this.suitTier.weightPenaltyAt1G() > 0.0F) {
            tooltip.add(Component.translatable(
                    Translations.Suit.TOOLTIP_WEIGHT_EVA,
                    Math.round(this.suitTier.weightPenaltyAt1G() * 100.0F)
            ).withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable(Translations.Suit.TOOLTIP_WEIGHT_IVA).withStyle(ChatFormatting.DARK_GREEN));
        }

        PartWearService.appendWearTooltip(stack, tooltip, false);

        if (this.type == Type.HELMET) {
            tooltip.add(Component.translatable(Translations.Suit.TOOLTIP_VISOR_HINT).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
