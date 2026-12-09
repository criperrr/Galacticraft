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

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.fluid.FluidData;
import dev.galacticraft.api.gas.Gases;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Pressurized Cold-Gas Nitrogen ({@code N2}) auxiliary cylinder ({@code 2,000 mB}, {@code 224 bar}).
 * <ul>
 *   <li>Equips in {@code GearInventory} Accessory slots (4 to 7) alongside an {@link EvaRcsTankItem}
 *       as an extra propellant reserve (draining first at 100% N2 specific impulse).</li>
 *   <li>Refills directly inside the {@code Atmospheric Fractionator} or in any Crafting Table
 *       with a Nitrogen Fluid Canister, and can also recharge an {@link EvaRcsTankItem} in crafting.</li>
 * </ul>
 */
public class NitrogenTankItem extends AccessoryItem {
    public static final long DEFAULT_CAPACITY = 2L * FluidConstants.BUCKET; // 2,000 mB (162,000 droplets)
    public static final int MAX_PRESSURE_BAR = 224;

    private final long capacity;

    public NitrogenTankItem(@NotNull Properties properties, long capacity) {
        super(properties, SoundEvents.ARMOR_EQUIP_IRON);
        this.capacity = capacity;
    }

    public long getCapacity() {
        return this.capacity;
    }

    public static @NotNull ItemStack createFilled() {
        ItemStack stack = new ItemStack(GCItems.NITROGEN_TANK);
        stack.set(GCDataComponents.FLUID_DATA, new FluidData(FluidVariant.of(Gases.NITROGEN), DEFAULT_CAPACITY));
        return stack;
    }

    public static long getNitrogenAmount(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof NitrogenTankItem)) {
            return 0L;
        }
        FluidData data = stack.get(GCDataComponents.FLUID_DATA);
        return (data != null && data.variant().isOf(Gases.NITROGEN)) ? Math.max(0L, data.amount()) : 0L;
    }

    public static float getNitrogenFraction(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof NitrogenTankItem tank)) {
            return 0.0F;
        }
        return Mth.clamp((float) getNitrogenAmount(stack) / (float) Math.max(1L, tank.getCapacity()), 0.0F, 1.0F);
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return Math.round(13.0F * getNitrogenFraction(stack));
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return 0xFF60B5FF;
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag type
    ) {
        long amt = getNitrogenAmount(stack);
        int bar = Math.round(getNitrogenFraction(stack) * MAX_PRESSURE_BAR);
        tooltip.add(Component.translatable(
                "tooltip.galacticraft.nitrogen_tank.amount",
                String.format(Locale.ROOT, "%d/%d mB", amt / 81L, this.capacity / 81L),
                bar, MAX_PRESSURE_BAR
        ).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.nitrogen_tank.usage").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.galacticraft.nitrogen_tank.refill").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, context, tooltip, type);
    }
}
