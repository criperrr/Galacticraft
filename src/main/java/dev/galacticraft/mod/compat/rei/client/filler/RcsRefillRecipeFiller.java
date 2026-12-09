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

package dev.galacticraft.mod.compat.rei.client.filler;

import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.NitrogenTankItem;
import dev.galacticraft.mod.recipe.RcsRefillRecipe;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.plugin.client.categories.crafting.filler.CraftingRecipeFiller;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCustomShapelessDisplay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.Collection;
import java.util.List;

/**
 * Exposes all 4 shapeless EVA RCS &amp; Nitrogen Tank refill crafting recipes in REI.
 */
public class RcsRefillRecipeFiller implements CraftingRecipeFiller<RcsRefillRecipe> {
    @Override
    public Collection<Display> apply(RecipeHolder<RcsRefillRecipe> recipe) {
        ItemStack emptyRcs = new ItemStack(GCItems.EVA_RCS_TANK);
        ItemStack emptyN2 = new ItemStack(GCItems.NITROGEN_TANK);
        ItemStack fullN2 = NitrogenTankItem.createFilled();
        ItemStack n2Canister = RcsRefillRecipe.filledNitrogenCanister();
        ItemStack o2Canister = RcsRefillRecipe.filledOxygenCanister();
        ItemStack fullRcsN2 = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.NITROGEN);
        ItemStack fullRcsO2 = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.OXYGEN);

        return List.of(
                new DefaultCustomShapelessDisplay(recipe,
                        List.of(EntryIngredients.of(emptyRcs), EntryIngredients.of(n2Canister)),
                        List.of(EntryIngredients.of(fullRcsN2))),
                new DefaultCustomShapelessDisplay(recipe,
                        List.of(EntryIngredients.of(emptyRcs), EntryIngredients.of(fullN2)),
                        List.of(EntryIngredients.of(fullRcsN2))),
                new DefaultCustomShapelessDisplay(recipe,
                        List.of(EntryIngredients.of(emptyRcs), EntryIngredients.of(o2Canister)),
                        List.of(EntryIngredients.of(fullRcsO2))),
                new DefaultCustomShapelessDisplay(recipe,
                        List.of(EntryIngredients.of(emptyN2), EntryIngredients.of(n2Canister)),
                        List.of(EntryIngredients.of(fullN2)))
        );
    }

    @Override
    public Class<RcsRefillRecipe> getRecipeClass() {
        return RcsRefillRecipe.class;
    }
}
