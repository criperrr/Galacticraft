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
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.recipe.CompressingRecipe;
import dev.galacticraft.mod.recipe.ShapedCompressingRecipe;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

public class CompressingEmiRecipe extends BasicEmiRecipe {
    public final boolean shapeless;
    public final int gridWidth;
    public final int gridHeight;
    public final int time;
    private static final EmiIngredient EMPTY = EmiIngredient.of(Ingredient.EMPTY);

    public CompressingEmiRecipe(RecipeHolder<CompressingRecipe> holder) {
        super(GalacticraftEmiPlugin.COMPRESSING, holder.id(), AerospaceRecipeCard.COMP_W, AerospaceRecipeCard.COMP_H);
        CompressingRecipe recipe = holder.value();
        for (Ingredient ingredient : recipe.getIngredients()) {
            this.inputs.add(EmiIngredient.of(ingredient));
        }
        this.outputs.add(EmiStack.of(recipe.getResultItem(null)));
        if (recipe instanceof ShapedCompressingRecipe shapedRecipe) {
            this.shapeless = false;
            this.gridWidth = shapedRecipe.getWidth();
            this.gridHeight = shapedRecipe.getHeight();
        } else {
            this.shapeless = true;
            this.gridWidth = 3;
            this.gridHeight = 3;
        }
        this.time = recipe.getTime();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        Component title = Component.translatable(RecipeCategory.COMPRESSOR);
        widgets.addDrawable(0, 0, this.width, this.height, (graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawCompressorCard(graphics, 0, 0, title, this.time)
        );

        if (this.shapeless) {
            widgets.addTexture(EmiTexture.SHAPELESS, AerospaceRecipeCard.COMP_W - 18, 22);
        }

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                int i = x + this.gridWidth * y;
                EmiIngredient ingredient = (x < this.gridWidth && y < this.gridHeight && i < this.inputs.size()) ? this.inputs.get(i) : EMPTY;
                widgets.addSlot(ingredient, AerospaceRecipeCard.COMP_GRID_X - 1 + (x * 18), AerospaceRecipeCard.COMP_GRID_Y - 1 + (y * 18)).drawBack(false);
            }
        }

        EmiIngredient fuels = EmiIngredient.of(
                AbstractFurnaceBlockEntity.getFuel().keySet().stream().map(EmiStack::of).toList()
        );
        widgets.addSlot(fuels, AerospaceRecipeCard.COMP_FUEL_X - 1, AerospaceRecipeCard.COMP_FUEL_Y - 1).drawBack(false);

        widgets.addSlot(this.outputs.getFirst(), AerospaceRecipeCard.COMP_OUT_X - 1, AerospaceRecipeCard.COMP_OUT_Y - 1).drawBack(false).recipeContext(this);
    }
}
