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

package dev.galacticraft.mod.recipe;

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.fluid.FluidData;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.FluidCanisterItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.NitrogenTankItem;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shapeless crafting recipe transferring pressurized Nitrogen ({@code N2}) or emergency Oxygen
 * ({@code O2}) from a {@link FluidCanisterItem} or auxiliary {@link NitrogenTankItem} into an
 * {@link EvaRcsTankItem} or {@link NitrogenTankItem}, leaving the drained donor container as
 * crafting remainder.
 */
public class RcsRefillRecipe extends CustomRecipe {
    public RcsRefillRecipe(CraftingBookCategory category) {
        super(category);
    }

    private record Match(int targetIdx, int donorIdx, FluidVariant gas, long transferAmount, long donorRemaining) {
    }

    private static @Nullable Match findMatch(@NotNull CraftingInput input) {
        int targetIdx = -1;
        int donorIdx = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isTargetCandidate(stack) && targetIdx == -1) {
                targetIdx = i;
            } else if (isDonorCandidate(stack) && donorIdx == -1) {
                donorIdx = i;
            } else if (isTargetCandidate(stack) && donorIdx == -1 && isDonorCandidate(input.getItem(targetIdx))) {
                // Swap if a filled NitrogenTank was encountered before an empty EVA_RCS_TANK
                donorIdx = targetIdx;
                targetIdx = i;
            } else {
                return null;
            }
        }
        if (targetIdx == -1 || donorIdx == -1) {
            return null;
        }
        ItemStack target = input.getItem(targetIdx);
        ItemStack donor = input.getItem(donorIdx);

        // If target is a filled NitrogenTank and donor is an EvaRcsTank, swap so EvaRcsTank is the receiver!
        if (target.getItem() instanceof NitrogenTankItem && donor.getItem() instanceof EvaRcsTankItem) {
            int tmp = targetIdx;
            targetIdx = donorIdx;
            donorIdx = tmp;
            target = input.getItem(targetIdx);
            donor = input.getItem(donorIdx);
        }

        FluidData donorData = donor.get(GCDataComponents.FLUID_DATA);
        if (donorData == null || donorData.amount() <= 0L || donorData.variant().isBlank()) {
            return null;
        }
        FluidVariant gas = donorData.variant();
        long targetCap;
        if (target.getItem() instanceof EvaRcsTankItem rcs) {
            if (rcs.isInfinite()) {
                return null;
            }
            if (!gas.isOf(Gases.NITROGEN) && !gas.isOf(Gases.OXYGEN)) {
                return null;
            }
            targetCap = rcs.getCapacity();
        } else if (target.getItem() instanceof NitrogenTankItem n2Tank) {
            if (!gas.isOf(Gases.NITROGEN)) {
                return null;
            }
            targetCap = n2Tank.getCapacity();
        } else {
            return null;
        }

        FluidData targetData = target.get(GCDataComponents.FLUID_DATA);
        long currentTargetAmt = 0L;
        if (targetData != null && targetData.amount() > 0L) {
            if (!targetData.variant().equals(gas)) {
                return null; // Cannot mix N2 and O2 in the same partially filled cylinder
            }
            currentTargetAmt = targetData.amount();
        }
        long space = targetCap - currentTargetAmt;
        if (space <= 0L) {
            return null;
        }
        long transfer = Math.min(space, donorData.amount());
        long donorRemaining = donorData.amount() - transfer;
        return new Match(targetIdx, donorIdx, gas, transfer, donorRemaining);
    }

    private static boolean isTargetCandidate(@NotNull ItemStack stack) {
        return (stack.getItem() instanceof EvaRcsTankItem rcs && !rcs.isInfinite())
                || stack.getItem() instanceof NitrogenTankItem;
    }

    private static boolean isDonorCandidate(@NotNull ItemStack stack) {
        if (!(stack.getItem() instanceof FluidCanisterItem) && !(stack.getItem() instanceof NitrogenTankItem)) {
            return false;
        }
        FluidData data = stack.get(GCDataComponents.FLUID_DATA);
        return data != null && data.amount() > 0L && (data.variant().isOf(Gases.NITROGEN) || data.variant().isOf(Gases.OXYGEN));
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        return findMatch(input) != null;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider lookup) {
        Match match = findMatch(input);
        if (match == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = input.getItem(match.targetIdx()).copyWithCount(1);
        FluidData existing = result.get(GCDataComponents.FLUID_DATA);
        long prevAmt = (existing != null && existing.variant().equals(match.gas())) ? existing.amount() : 0L;
        result.set(GCDataComponents.FLUID_DATA, new FluidData(match.gas(), prevAmt + match.transferAmount()));
        return result;
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        Match match = findMatch(input);
        if (match != null) {
            ItemStack donorCopy = input.getItem(match.donorIdx()).copyWithCount(1);
            if (match.donorRemaining() <= 0L) {
                donorCopy.remove(GCDataComponents.FLUID_DATA);
            } else {
                donorCopy.set(GCDataComponents.FLUID_DATA, new FluidData(match.gas(), match.donorRemaining()));
            }
            remaining.set(match.donorIdx(), donorCopy);
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return GCRecipes.RCS_REFILL_SERIALIZER;
    }

    public static @NotNull ItemStack filledNitrogenCanister() {
        return FluidCanisterItem.getFilledCanister(GCItems.FLUID_CANISTER, Gases.NITROGEN);
    }

    public static @NotNull ItemStack filledOxygenCanister() {
        return FluidCanisterItem.getFilledCanister(GCItems.FLUID_CANISTER, Gases.OXYGEN);
    }
}
