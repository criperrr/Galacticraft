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
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.fluid.FluidData;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.util.TooltipUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * NASA SAFER-inspired cold-gas Reaction Control System (RCS) propellant pack mounted to
 * any EVA space suit chestplate via {@code GearInventory} accessory slots (4 to 7).
 * <p>
 * Accepts gaseous Nitrogen ({@code N2}, 100% specific impulse) or emergency Oxygen
 * ({@code O2}, 70% specific impulse, directly refillable in the Oxygen Compressor).
 */
public class EvaRcsTankItem extends AccessoryItem {
    public static final long DEFAULT_CAPACITY = 2L * FluidConstants.BUCKET; // 2,000 mB (162,000 droplets)
    public static final int MAX_PRESSURE_BAR = 224; // NASA SAFER 224 bar (3,250 psi) GN2 COPV
    public static final long BASE_BURN_PER_PULSE_N2 = 160L; // droplets per 4-tick thrust pulse (~1000 pulses / ~67s continuous)
    public static final float O2_ISP_EFFICIENCY = 0.70F;

    private final long capacity;
    private final boolean infinite;

    public EvaRcsTankItem(@NotNull Properties properties, long capacity, boolean infinite) {
        super(properties, SoundEvents.ARMOR_EQUIP_IRON);
        this.capacity = capacity;
        this.infinite = infinite;
    }

    public long getCapacity() {
        return this.capacity;
    }

    public boolean isInfinite() {
        return this.infinite;
    }

    public static @NotNull ItemStack createFilledTank(@NotNull Item item, @NotNull Fluid gas) {
        ItemStack stack = new ItemStack(item);
        if (item instanceof EvaRcsTankItem rcs && !rcs.isInfinite()) {
            stack.set(GCDataComponents.FLUID_DATA, new FluidData(FluidVariant.of(gas), rcs.getCapacity()));
        }
        return stack;
    }

    public static @NotNull ItemStack findEquippedRcsTank(@NotNull LivingEntity entity) {
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories == null) {
            return ItemStack.EMPTY;
        }
        for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
            ItemStack stack = accessories.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof EvaRcsTankItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isWearingEvaChestplate(@NotNull LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return !chest.isEmpty() && chest.getItem() instanceof SpaceSuitPiece piece && piece.getSuitTier().isEva();
    }

    public static long getPropellantAmount(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof EvaRcsTankItem rcs)) {
            return 0L;
        }
        if (rcs.isInfinite()) {
            return rcs.getCapacity();
        }
        FluidData data = stack.get(GCDataComponents.FLUID_DATA);
        return data != null ? Math.max(0L, data.amount()) : 0L;
    }

    public static float getPropellantFraction(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof EvaRcsTankItem rcs)) {
            return 0.0F;
        }
        if (rcs.isInfinite()) {
            return 1.0F;
        }
        long cap = Math.max(1L, rcs.getCapacity());
        return Mth.clamp((float) getPropellantAmount(stack) / (float) cap, 0.0F, 1.0F);
    }

    public static boolean isUsingNitrogen(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof EvaRcsTankItem rcs)) {
            return false;
        }
        if (rcs.isInfinite()) {
            return true;
        }
        FluidData data = stack.get(GCDataComponents.FLUID_DATA);
        return data != null && data.variant().isOf(Gases.NITROGEN);
    }

    public static @NotNull ItemStack findFilledAuxiliaryNitrogenTank(@NotNull LivingEntity entity) {
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories == null) {
            return ItemStack.EMPTY;
        }
        for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
            ItemStack stack = accessories.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof NitrogenTankItem && NitrogenTankItem.getNitrogenAmount(stack) > 0L) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static int countAuxiliaryNitrogenTanks(@NotNull LivingEntity entity) {
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
            ItemStack stack = accessories.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof NitrogenTankItem) {
                count++;
            }
        }
        return count;
    }

    public static float getCombinedPropellantFraction(@NotNull LivingEntity entity) {
        ItemStack rcsStack = findEquippedRcsTank(entity);
        if (rcsStack.isEmpty() || !(rcsStack.getItem() instanceof EvaRcsTankItem rcs)) {
            return 0.0F;
        }
        if (rcs.isInfinite()) {
            return 1.0F;
        }
        long totalAmt = getPropellantAmount(rcsStack);
        long totalCap = Math.max(1L, rcs.getCapacity());
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories != null) {
            for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
                ItemStack stack = accessories.getItem(i);
                if (!stack.isEmpty() && stack.getItem() instanceof NitrogenTankItem n2Tank) {
                    totalAmt += NitrogenTankItem.getNitrogenAmount(stack);
                    totalCap += n2Tank.getCapacity();
                }
            }
        }
        return Mth.clamp((float) totalAmt / (float) totalCap, 0.0F, 1.0F);
    }

    public static boolean canOperate(@NotNull LivingEntity entity, @NotNull GCModDifficulty difficulty) {
        if (!isWearingEvaChestplate(entity)) {
            return false;
        }
        ItemStack stack = findEquippedRcsTank(entity);
        if (stack.isEmpty() || !(stack.getItem() instanceof EvaRcsTankItem rcs)) {
            return false;
        }
        if (difficulty == GCModDifficulty.HARDCORE && !rcs.isInfinite() && PartWearService.getState(stack) == WearState.CRITICAL) {
            return false;
        }
        return rcs.isInfinite()
                || getPropellantAmount(stack) > 0L
                || !findFilledAuxiliaryNitrogenTank(entity).isEmpty();
    }

    /**
     * Consumes cold-gas propellant from auxiliary {@link NitrogenTankItem} reserves first (100% N2 Isp),
     * then falls back to the primary {@link EvaRcsTankItem} pack.
     *
     * @return true if thrust was powered (propellant consumed or infinite)
     */
    public static boolean consumePropellant(
            @NotNull LivingEntity entity,
            float intensity,
            boolean stabilizing,
            @NotNull GCModDifficulty difficulty
    ) {
        ItemStack stack = findEquippedRcsTank(entity);
        if (stack.isEmpty() || !(stack.getItem() instanceof EvaRcsTankItem rcs)) {
            return false;
        }
        if (rcs.isInfinite()) {
            return true;
        }
        if (difficulty == GCModDifficulty.HARDCORE && PartWearService.getState(stack) == WearState.CRITICAL) {
            return false;
        }
        float diffScale = switch (difficulty) {
            case EASY -> 0.50F;
            case NORMAL -> 1.00F;
            case HARDCORE -> 1.25F;
        };
        float modeMult = stabilizing ? 1.20F : 1.0F;

        // 1. Drain equipped auxiliary Nitrogen Tank reserve first (pure N2 = 100% Isp)
        ItemStack auxN2 = findFilledAuxiliaryNitrogenTank(entity);
        if (!auxN2.isEmpty()) {
            FluidData auxData = auxN2.get(GCDataComponents.FLUID_DATA);
            if (auxData != null && auxData.amount() > 0L) {
                long burn = Math.max(1L, Math.round(BASE_BURN_PER_PULSE_N2 * Mth.clamp(intensity, 0.25F, 1.5F) * diffScale * modeMult));
                long remaining = Math.max(0L, auxData.amount() - burn);
                if (remaining <= 0L) {
                    auxN2.remove(GCDataComponents.FLUID_DATA);
                } else {
                    auxN2.set(GCDataComponents.FLUID_DATA, new FluidData(auxData.variant(), remaining));
                }
                entity.galacticraft$getGearInv().setChanged();
                return true;
            }
        }

        // 2. Fall back to main SAFER RCS pack
        FluidData data = stack.get(GCDataComponents.FLUID_DATA);
        if (data == null || data.amount() <= 0L) {
            return false;
        }
        float gasPenalty = data.variant().isOf(Gases.NITROGEN) ? 1.0F : (1.0F / O2_ISP_EFFICIENCY);
        long burn = Math.max(1L, Math.round(BASE_BURN_PER_PULSE_N2 * Mth.clamp(intensity, 0.25F, 1.5F) * diffScale * gasPenalty * modeMult));

        long remaining = Math.max(0L, data.amount() - burn);
        if (remaining <= 0L) {
            stack.remove(GCDataComponents.FLUID_DATA);
        } else {
            stack.set(GCDataComponents.FLUID_DATA, new FluidData(data.variant(), remaining));
        }
        entity.galacticraft$getGearInv().setChanged();
        return true;
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return !this.infinite;
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return Math.round(13.0F * getPropellantFraction(stack));
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return isUsingNitrogen(stack) ? 0xFF60B5FF : Constant.Text.getStorageLevelColor(1.0D - getPropellantFraction(stack));
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return this.infinite;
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
        if (this.infinite) {
            TooltipUtil.appendInfiniteCapacityTooltip("tooltip.galacticraft.rcs.propellant", tooltip);
            TooltipUtil.appendCreativeTooltip(tooltip, Constant.Text.LIGHT_PURPLE_STYLE);
        } else {
            long amt = getPropellantAmount(stack);
            int pressureBar = Math.round(getPropellantFraction(stack) * MAX_PRESSURE_BAR);
            FluidData data = stack.get(GCDataComponents.FLUID_DATA);
            String gasLabel = (data == null || data.amount() <= 0L)
                    ? "---"
                    : (data.variant().isOf(Gases.NITROGEN) ? "N2 (100% Isp)" : "O2 (70% Isp)");
            tooltip.add(Component.translatable(
                    "tooltip.galacticraft.rcs.propellant",
                    String.format(Locale.ROOT, "%d/%d mB", amt / 81L, this.capacity / 81L)
            ).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable(
                    "tooltip.galacticraft.rcs.pressure_gas",
                    pressureBar, MAX_PRESSURE_BAR, gasLabel
            ).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.galacticraft.rcs.usage_hint").withStyle(ChatFormatting.DARK_AQUA));
        if (!this.infinite) {
            PartWearService.appendWearTooltip(stack, tooltip, false);
        }
        super.appendHoverText(stack, context, tooltip, type);
    }
}
