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

package dev.galacticraft.mod.compat.jei.replacers;

import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.NitrogenTankItem;
import dev.galacticraft.mod.recipe.RcsRefillRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.List;

/**
 * Exposes all 4 shapeless EVA RCS &amp; Nitrogen Tank refill crafting recipes in JEI.
 */
public final class RcsRefillRecipeMaker {
    private static final String GROUP = "jei.rcs_refill";

    private RcsRefillRecipeMaker() {
    }

    public static List<RecipeHolder<CraftingRecipe>> createRecipes() {
        ItemStack emptyRcs = new ItemStack(GCItems.EVA_RCS_TANK);
        ItemStack emptyN2 = new ItemStack(GCItems.NITROGEN_TANK);
        ItemStack fullN2 = NitrogenTankItem.createFilled();
        ItemStack n2Canister = RcsRefillRecipe.filledNitrogenCanister();
        ItemStack o2Canister = RcsRefillRecipe.filledOxygenCanister();
        ItemStack fullRcsN2 = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.NITROGEN);
        ItemStack fullRcsO2 = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.OXYGEN);

        return List.of(
                make("rcs_refill_n2_canister", emptyRcs, n2Canister, fullRcsN2),
                make("rcs_refill_n2_tank", emptyRcs, fullN2, fullRcsN2),
                make("rcs_refill_o2_canister", emptyRcs, o2Canister, fullRcsO2),
                make("nitrogen_tank_refill", emptyN2, n2Canister, fullN2)
        );
    }

    private static RecipeHolder<CraftingRecipe> make(String id, ItemStack a, ItemStack b, ItemStack out) {
        NonNullList<Ingredient> inputs = NonNullList.of(Ingredient.EMPTY, Ingredient.of(a), Ingredient.of(b));
        CraftingRecipe recipe = new ShapelessRecipe(GROUP, CraftingBookCategory.MISC, out, inputs);
        return new RecipeHolder<>(Constant.id(id), recipe);
    }
}
