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
import dev.galacticraft.mod.recipe.CompressingRecipe;
import dev.galacticraft.mod.recipe.ShapedCompressingRecipe;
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
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

public class JEIElectricCompressingCategory implements IRecipeCategory<CompressingRecipe> {
    private final IDrawable icon;

    public JEIElectricCompressingCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(GCBlocks.ELECTRIC_COMPRESSOR));
    }

    @Override
    public RecipeType<CompressingRecipe> getRecipeType() {
        return GCJEIRecipeTypes.ELECTRIC_COMPRESSING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(RecipeCategory.ELECTRIC_COMPRESSOR);
    }

    @Override
    public int getWidth() {
        return AerospaceRecipeCard.ECOMP_W;
    }

    @Override
    public int getHeight() {
        return AerospaceRecipeCard.ECOMP_H;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CompressingRecipe recipe, IFocusGroup focuses) {
        List<Ingredient> ingredients = recipe.getIngredients();
        int width = 3;
        if (recipe instanceof ShapedCompressingRecipe shaped) {
            width = Math.max(1, shaped.getWidth());
        } else {
            builder.setShapeless(AerospaceRecipeCard.ECOMP_W - 18, 22);
        }

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                var slot = builder.addInputSlot(
                        AerospaceRecipeCard.ECOMP_GRID_X + c * 18,
                        AerospaceRecipeCard.ECOMP_GRID_Y + r * 18
                );
                int idx = r * width + c;
                if (c < width && idx < ingredients.size() && !ingredients.get(idx).isEmpty()) {
                    slot.addIngredients(ingredients.get(idx));
                }
            }
        }

        builder.addOutputSlot(AerospaceRecipeCard.ECOMP_OUT1_X, AerospaceRecipeCard.ECOMP_OUT1_Y)
                .addItemStack(recipe.getResultItem(null));
        builder.addOutputSlot(AerospaceRecipeCard.ECOMP_OUT2_X, AerospaceRecipeCard.ECOMP_OUT2_Y);
    }

    @Override
    public void draw(CompressingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        int ticks = Math.max(1, (int) (recipe.getTime() / 1.5F));
        AerospaceRecipeCard.drawElectricCompressorCard(graphics, 0, 0, this.getTitle(), ticks);
    }
}
