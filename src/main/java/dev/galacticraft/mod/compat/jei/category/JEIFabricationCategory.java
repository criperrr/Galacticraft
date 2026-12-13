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

package dev.galacticraft.mod.compat.jei.category;

import dev.galacticraft.mod.compat.jei.GCJEIRecipeTypes;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.recipe.FabricationRecipe;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class JEIFabricationCategory implements IRecipeCategory<FabricationRecipe> {
    private final IDrawable icon;

    public JEIFabricationCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(GCBlocks.CIRCUIT_FABRICATOR));
    }

    @Override
    public RecipeType<FabricationRecipe> getRecipeType() {
        return GCJEIRecipeTypes.FABRICATION;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(RecipeCategory.CIRCUIT_FABRICATOR);
    }

    @Override
    public int getWidth() {
        return AerospaceRecipeCard.FAB_W;
    }

    @Override
    public int getHeight() {
        return AerospaceRecipeCard.FAB_H;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FabricationRecipe recipe, IFocusGroup focuses) {
        var ingredients = recipe.getIngredients();
        builder.addInputSlot(AerospaceRecipeCard.FAB_DIAMOND_X, AerospaceRecipeCard.FAB_DIAMOND_Y).addIngredients(ingredients.get(0));
        builder.addInputSlot(AerospaceRecipeCard.FAB_SILICON1_X, AerospaceRecipeCard.FAB_SILICON1_Y).addIngredients(ingredients.get(1));
        builder.addInputSlot(AerospaceRecipeCard.FAB_SILICON2_X, AerospaceRecipeCard.FAB_SILICON2_Y).addIngredients(ingredients.get(2));
        builder.addInputSlot(AerospaceRecipeCard.FAB_REDSTONE_X, AerospaceRecipeCard.FAB_REDSTONE_Y).addIngredients(ingredients.get(3));
        builder.addInputSlot(AerospaceRecipeCard.FAB_EXTRA_X, AerospaceRecipeCard.FAB_EXTRA_Y).addIngredients(ingredients.get(4));

        builder.addOutputSlot(AerospaceRecipeCard.FAB_OUT_X, AerospaceRecipeCard.FAB_OUT_Y).addItemStack(recipe.getResultItem(null));
    }

    @Override
    public void draw(FabricationRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        AerospaceRecipeCard.drawCircuitFabricatorCard(graphics, 0, 0, this.getTitle(), recipe.getProcessingTime());
    }
}
