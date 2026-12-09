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

import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.storage.PlaceholderItemStorage;
import dev.galacticraft.mod.util.TooltipUtil;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Locale;

public class OxygenTankItem extends AccessoryItem {
    public static final int PRESSURE_SMALL_BAR = 150;
    public static final int PRESSURE_MEDIUM_BAR = 220;
    public static final int PRESSURE_LARGE_BAR = 300;

    public final long capacity;
    public final int maxPressureBar;
    public final float weightPenaltyAt1G;

    public static StorageView<FluidVariant> getStorage(ItemStack stack) {
        StorageView<FluidVariant> storage = (StorageView<FluidVariant>) ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
        assert storage != null;
        return storage;
    }

    public static ItemStack getFullTank(Item item) {
        try (Transaction t = Transaction.openOuter()) {
            PlaceholderItemStorage itemStorage = new PlaceholderItemStorage();
            ContainerItemContext context = ContainerItemContext.ofSingleSlot(itemStorage);

            OxygenTankItem tankItem = (OxygenTankItem) item.asItem();
            itemStorage.setItem(tankItem);
            long capacity = tankItem.capacity;
            long inserted;

            do {
                inserted = context.find(FluidStorage.ITEM).insert(FluidVariant.of(Gases.OXYGEN), capacity, t);
            } while (inserted > 0 && capacity > 0);

            return itemStorage.variant.toStack();
        }
    }

    public OxygenTankItem(Properties settings, long capacity) {
        this(settings, capacity, PRESSURE_MEDIUM_BAR, 0.0F);
    }

    public OxygenTankItem(Properties settings, long capacity, int maxPressureBar, float weightPenaltyAt1G) {
        super(settings);
        this.capacity = capacity;
        this.maxPressureBar = maxPressureBar;
        this.weightPenaltyAt1G = weightPenaltyAt1G;
    }

    public static int getCurrentPressureBar(ItemStack stack, long amount, long capacity) {
        if (stack.getItem() instanceof OxygenTankItem tank && tank.maxPressureBar > 0 && capacity > 0L) {
            return Math.round(Mth.clamp((float) amount / (float) capacity, 0.0F, 1.0F) * tank.maxPressureBar);
        }
        return 0;
    }

    public static String formatEstimatedDuration(long amountDroplets) {
        long ratePerTick = Math.max(1L, Galacticraft.CONFIG.playerOxygenConsumptionRate());
        long totalSeconds = Math.max(0L, amountDroplets / (ratePerTick * 20L));
        long mins = totalSeconds / 60L;
        long secs = totalSeconds % 60L;
        return String.format(Locale.ROOT, "%d:%02d", mins, secs);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        StorageView<FluidVariant> storage = OxygenTankItem.getStorage(stack);
        return Math.round(13.0F * ((float) storage.getAmount() / (float) storage.getCapacity()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        StorageView<FluidVariant> storage = OxygenTankItem.getStorage(stack);
        double scale = 1.0F - ((double) storage.getAmount() / (double) storage.getCapacity());
        return Constant.Text.getStorageLevelColor(scale);
    }

    @Override
    public int getEnchantmentValue() {
        return -1;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return this.capacity <= 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag type) {
        this.appendOxygenTankTooltip(stack, context, tooltip, type);
        super.appendHoverText(stack, context, tooltip, type);
    }

    protected void appendOxygenTankTooltip(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag type) {
        StorageView<FluidVariant> storage = OxygenTankItem.getStorage(stack);
        long amount = storage.getAmount();
        long cap = storage.getCapacity();
        TooltipUtil.appendFluidRemainingTooltip(Translations.Tooltip.OXYGEN_REMAINING, amount, cap, tooltip);
        if (this.maxPressureBar > 0) {
            int bar = getCurrentPressureBar(stack, amount, cap);
            tooltip.add(Component.translatable(
                    "tooltip.galacticraft.oxygen_tank.pressure_duration",
                    bar, this.maxPressureBar, formatEstimatedDuration(amount)
            ).withStyle(ChatFormatting.GRAY));
        }
        if (this.weightPenaltyAt1G > 0.0001F) {
            tooltip.add(Component.translatable(
                    "tooltip.galacticraft.oxygen_tank.mass_1g",
                    String.format(Locale.ROOT, "%.1f", this.weightPenaltyAt1G * 100.0F)
            ).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

}
