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

package dev.galacticraft.mod.compat.emi;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.recipe.FabricationRecipe;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

public class FabricationEmiRecipe extends BasicEmiRecipe {
    public final int processingTime;

    public FabricationEmiRecipe(RecipeHolder<FabricationRecipe> holder) {
        super(GalacticraftEmiPlugin.FABRICATION, holder.id(), AerospaceRecipeCard.FAB_W, AerospaceRecipeCard.FAB_H);
        FabricationRecipe recipe = holder.value();
        for (Ingredient ingredient : recipe.getIngredients()) {
            this.inputs.add(EmiIngredient.of(ingredient));
        }
        this.outputs.add(EmiStack.of(recipe.getResultItem(null)));
        this.processingTime = recipe.getProcessingTime();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        Component title = Component.translatable(RecipeCategory.CIRCUIT_FABRICATOR);
        widgets.addDrawable(0, 0, this.width, this.height, (graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawCircuitFabricatorCard(graphics, 0, 0, title, this.processingTime)
        );

        widgets.addSlot(this.inputs.get(0), AerospaceRecipeCard.FAB_DIAMOND_X - 1, AerospaceRecipeCard.FAB_DIAMOND_Y - 1).drawBack(false);
        widgets.addSlot(this.inputs.get(1), AerospaceRecipeCard.FAB_SILICON1_X - 1, AerospaceRecipeCard.FAB_SILICON1_Y - 1).drawBack(false);
        widgets.addSlot(this.inputs.get(2), AerospaceRecipeCard.FAB_SILICON2_X - 1, AerospaceRecipeCard.FAB_SILICON2_Y - 1).drawBack(false);
        widgets.addSlot(this.inputs.get(3), AerospaceRecipeCard.FAB_REDSTONE_X - 1, AerospaceRecipeCard.FAB_REDSTONE_Y - 1).drawBack(false);
        widgets.addSlot(this.inputs.get(4), AerospaceRecipeCard.FAB_EXTRA_X - 1, AerospaceRecipeCard.FAB_EXTRA_Y - 1).drawBack(false);

        widgets.addSlot(this.outputs.getFirst(), AerospaceRecipeCard.FAB_OUT_X - 1, AerospaceRecipeCard.FAB_OUT_Y - 1).drawBack(false).recipeContext(this);
    }
}
