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

import dev.galacticraft.api.suit.SpaceSuitModule;
import dev.galacticraft.api.suit.SuitModuleType;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Modular upgrade card inserted into {@code GearInventory} slots 8 to 11 to enhance
 * an equipped space suit's barometric, thermal, radiation, acid, or wear performance.
 */
public class SuitModuleItem extends AccessoryItem implements SpaceSuitModule {
    private final SuitModuleType moduleType;
    private final float extraColdC;
    private final float extraHeatC;
    private final float extraMaxPressureAtm;
    private final float extraVacuumBailoutBonus;
    private final float extraRadiationShielding;
    private final boolean upgradesAcid;
    private final float wearReductionFactor;

    public SuitModuleItem(
            @NotNull Properties properties,
            @NotNull SuitModuleType moduleType,
            float extraColdC,
            float extraHeatC,
            float extraMaxPressureAtm,
            float extraVacuumBailoutBonus,
            float extraRadiationShielding,
            boolean upgradesAcid,
            float wearReductionFactor
    ) {
        super(properties.stacksTo(1), SoundEvents.ARMOR_EQUIP_IRON);
        this.moduleType = moduleType;
        this.extraColdC = extraColdC;
        this.extraHeatC = extraHeatC;
        this.extraMaxPressureAtm = extraMaxPressureAtm;
        this.extraVacuumBailoutBonus = extraVacuumBailoutBonus;
        this.extraRadiationShielding = extraRadiationShielding;
        this.upgradesAcid = upgradesAcid;
        this.wearReductionFactor = wearReductionFactor;
    }

    @Override
    public @NotNull SuitModuleType getModuleType() {
        return this.moduleType;
    }

    @Override
    public float getExtraColdProtectionC() {
        return this.extraColdC;
    }

    @Override
    public float getExtraHeatProtectionC() {
        return this.extraHeatC;
    }

    @Override
    public float getExtraMaxPressureAtm() {
        return this.extraMaxPressureAtm;
    }

    @Override
    public float getExtraVacuumBailoutBonus() {
        return this.extraVacuumBailoutBonus;
    }

    @Override
    public float getExtraRadiationShielding() {
        return this.extraRadiationShielding;
    }

    @Override
    public boolean upgradesAcidProtection() {
        return this.upgradesAcid;
    }

    @Override
    public float getWearReductionFactor() {
        return this.wearReductionFactor;
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);
        String bayKey = switch (this.moduleType) {
            case PRESSURE_SEAL -> Translations.Suit.MODULE_BAY_PRESSURE;
            case THERMAL_REGULATOR -> Translations.Suit.MODULE_BAY_THERMAL;
            case RADIATION_SHIELD -> Translations.Suit.MODULE_BAY_RADIATION;
            case AUXILIARY -> Translations.Suit.MODULE_BAY_AUXILIARY;
        };
        tooltip.add(Component.translatable(bayKey).withStyle(ChatFormatting.AQUA));

        if (this.extraMaxPressureAtm > 0.0F) {
            tooltip.add(Component.translatable(
                    Translations.Suit.MODULE_BONUS_PRESSURE,
                    String.format(Locale.ROOT, "+%.0f atm", this.extraMaxPressureAtm)
            ).withStyle(ChatFormatting.GRAY));
        }
        if (this.extraVacuumBailoutBonus > 0.0F) {
            tooltip.add(Component.translatable(
                    Translations.Suit.MODULE_BONUS_BAILOUT,
                    String.format(Locale.ROOT, "+%.1fx", this.extraVacuumBailoutBonus)
            ).withStyle(ChatFormatting.YELLOW));
        }
        if (this.extraColdC > 0.0F && this.extraHeatC > 0.0F) {
            tooltip.add(Component.translatable(
                    Translations.Suit.MODULE_BONUS_THERMAL_BOTH,
                    String.format(Locale.ROOT, "-%.0f\u00B0C", this.extraColdC),
                    String.format(Locale.ROOT, "+%.0f\u00B0C", this.extraHeatC)
            ).withStyle(ChatFormatting.GRAY));
        } else if (this.extraColdC > 0.0F) {
            tooltip.add(Component.translatable(
                    Translations.Suit.MODULE_BONUS_COLD,
                    String.format(Locale.ROOT, "-%.0f\u00B0C", this.extraColdC)
            ).withStyle(ChatFormatting.BLUE));
        }
        if (this.extraRadiationShielding > 0.0F) {
            tooltip.add(Component.translatable(
                    Translations.Suit.MODULE_BONUS_RADIATION,
                    Math.round(this.extraRadiationShielding * 100.0F)
            ).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (this.upgradesAcid) {
            tooltip.add(Component.translatable(Translations.Suit.MODULE_BONUS_ACID).withStyle(ChatFormatting.GOLD));
        }
        if (this.wearReductionFactor < 1.0F) {
            tooltip.add(Component.translatable(
                    Translations.Suit.MODULE_BONUS_WEAR,
                    Math.round((1.0F - this.wearReductionFactor) * 100.0F)
            ).withStyle(ChatFormatting.GREEN));
        }
        PartWearService.appendWearTooltip(stack, tooltip, false);
    }
}
