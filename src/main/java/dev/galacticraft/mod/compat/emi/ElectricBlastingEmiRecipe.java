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
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

public class ElectricBlastingEmiRecipe extends BasicEmiRecipe {
    public final int time;
    public final float experience;
    private static final EmiIngredient EMPTY = EmiIngredient.of(Ingredient.EMPTY);

    public ElectricBlastingEmiRecipe(RecipeHolder<BlastingRecipe> holder) {
        super(GalacticraftEmiPlugin.ELECTRIC_BLASTING, holder.id().withPrefix("/electric_"), AerospaceRecipeCard.FURN_W, AerospaceRecipeCard.FURN_H);
        BlastingRecipe recipe = holder.value();
        for (Ingredient ingredient : recipe.getIngredients()) {
            this.inputs.add(EmiIngredient.of(ingredient));
        }
        this.outputs.add(EmiStack.of(recipe.getResultItem(null)));
        float bonusChance = Galacticraft.CONFIG.electricArcFurnaceBonusChance();
        if (bonusChance > 0.0F) {
            this.outputs.add(EmiStack.of(recipe.getResultItem(null).copyWithCount(1)).setChance(bonusChance));
        }
        this.time = Math.max(1, (int) (recipe.getCookingTime() / 1.5F));
        this.experience = recipe.getExperience();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        Component title = Component.translatable(RecipeCategory.ELECTRIC_ARC_FURNACE);
        int bonusPct = Math.round(Galacticraft.CONFIG.electricArcFurnaceBonusChance() * 100.0F);
        widgets.addDrawable(0, 0, this.width, this.height, (graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawElectricFurnaceCard(graphics, 0, 0, title, this.time, this.experience, true, bonusPct)
        );

        widgets.addSlot(this.inputs.isEmpty() ? EMPTY : this.inputs.getFirst(), AerospaceRecipeCard.FURN_IN_X - 1, AerospaceRecipeCard.FURN_IN_Y - 1).drawBack(false);
        widgets.addSlot(this.outputs.isEmpty() ? EMPTY : this.outputs.getFirst(), AerospaceRecipeCard.ARC_OUT1_X - 1, AerospaceRecipeCard.ARC_OUT1_Y - 1).drawBack(false).recipeContext(this);
        widgets.addSlot(this.outputs.size() > 1 ? this.outputs.get(1) : EMPTY, AerospaceRecipeCard.ARC_OUT2_X - 1, AerospaceRecipeCard.ARC_OUT2_Y - 1).drawBack(false).recipeContext(this);
    }
}
