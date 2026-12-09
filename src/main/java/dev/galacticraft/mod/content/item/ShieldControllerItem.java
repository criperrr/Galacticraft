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
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.util.TooltipUtil;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyItem;

import java.util.List;

/**
 * Powered active electromagnetic and thermal field deflector (120,000 gJ rechargeable).
 * <p>
 * Supplements an equipped space suit with active Lorentz radiation deflection (+25%, capped at 99.5%),
 * active thermal expansion (-60C / +120C), barometric bracing (+100 atm on sealed suits), and
 * electrostatic acid aerosol repulsion (+1 tier). Draws zero energy in standby and consumes energy
 * strictly when actively shielding beyond the suit's passive envelope.
 */
public class ShieldControllerItem extends AccessoryItem implements SimpleEnergyItem {
    public static final long CAPACITY = 120_000L;
    public static final long MAX_TRANSFER = 1_000L;

    public static final float EXTRA_COLD_C = 60.0F;
    public static final float EXTRA_HEAT_C = 120.0F;
    public static final float EXTRA_PRESSURE_ATM = 100.0F;
    public static final float EXTRA_RADIATION_SHIELDING = 0.25F;

    public ShieldControllerItem(@NotNull Properties settings) {
        super(settings, SoundEvents.ARMOR_EQUIP_DIAMOND);
        EnergyStorage.ITEM.registerForItems(
                (stack, context) -> SimpleEnergyItem.createStorage(
                        context, this.getEnergyCapacity(stack), this.getEnergyMaxInput(stack), this.getEnergyMaxOutput(stack)
                ),
                this
        );
    }

    public static @NotNull ItemStack createCharged() {
        ItemStack stack = new ItemStack(GCItems.SHIELD_CONTROLLER);
        if (stack.getItem() instanceof ShieldControllerItem controller) {
            controller.setStoredEnergy(stack, CAPACITY);
        }
        return stack;
    }

    public static @NotNull ItemStack findEquipped(@NotNull LivingEntity entity) {
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories == null) {
            return ItemStack.EMPTY;
        }
        for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
            ItemStack stack = accessories.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof ShieldControllerItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isPowered(@NotNull ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof ShieldControllerItem controller
                && controller.getStoredEnergy(stack) > 0L;
    }

    public static boolean hasPoweredShield(@NotNull LivingEntity entity) {
        return isPowered(findEquipped(entity));
    }

    /**
     * Drains active shielding energy from the equipped controller.
     *
     * @return true if the field collapsed to 0 gJ on this step
     */
    public static boolean drainActiveEnergy(
            @NotNull LivingEntity entity,
            long baseCostGj,
            @NotNull GCModDifficulty difficulty
    ) {
        ItemStack stack = findEquipped(entity);
        if (stack.isEmpty() || !(stack.getItem() instanceof ShieldControllerItem controller)) {
            return false;
        }
        long current = controller.getStoredEnergy(stack);
        if (current <= 0L) {
            return false;
        }
        float diffMult = switch (difficulty) {
            case EASY -> 0.50F;
            case NORMAL -> 1.00F;
            case HARDCORE -> 1.35F;
        };
        long draw = Math.max(1L, Math.round(baseCostGj * diffMult));
        long next = Math.max(0L, current - draw);
        controller.setStoredEnergy(stack, next);
        entity.galacticraft$getGearInv().setChanged();
        return next == 0L;
    }

    @Override
    public long getEnergyCapacity(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public long getEnergyMaxInput(ItemStack stack) {
        return MAX_TRANSFER;
    }

    @Override
    public long getEnergyMaxOutput(ItemStack stack) {
        return MAX_TRANSFER;
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return Math.round(13.0F * ((float) this.getStoredEnergy(stack) / (float) CAPACITY));
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        double frac = Math.max(0.0D, (double) this.getStoredEnergy(stack) / (double) CAPACITY);
        return frac > 0.25D ? 0xFF48D5FF : Constant.Text.getStorageLevelColor(1.0D - frac);
    }

    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag type
    ) {
        long energy = this.getStoredEnergy(stack);
        TooltipUtil.appendRemainingTooltip(Translations.Tooltip.ENERGY_REMAINING, energy, CAPACITY, tooltip);
        if (energy <= 0L) {
            tooltip.add(Component.translatable("tooltip.galacticraft.shield_controller.depleted").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("tooltip.galacticraft.shield_controller.active_bonuses").withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("tooltip.galacticraft.shield_controller.requires_suit").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, type);
    }
}
