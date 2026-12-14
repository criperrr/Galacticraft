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

import dev.galacticraft.mod.compat.jei.CanningRecipe;
import dev.galacticraft.mod.compat.jei.GCJEIRecipeTypes;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class JEICanningCategory implements IRecipeCategory<CanningRecipe> {
    private final IDrawable icon;

    public JEICanningCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(GCBlocks.FOOD_CANNER));
    }

    @Override
    public RecipeType<CanningRecipe> getRecipeType() {
        return GCJEIRecipeTypes.CANNING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(RecipeCategory.CANNING);
    }

    @Override
    public int getWidth() {
        return AerospaceRecipeCard.CAN_W;
    }

    @Override
    public int getHeight() {
        return AerospaceRecipeCard.CAN_H;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CanningRecipe recipe, IFocusGroup focuses) {
        List<ItemStack> ingredients = recipe.getContents();
        int n = ingredients.size();

        builder.addInputSlot(AerospaceRecipeCard.CAN_EMPTY_X, AerospaceRecipeCard.CAN_EMPTY_Y)
                .addItemStack(GCItems.EMPTY_CAN.getDefaultInstance());

        for (int i = 0; i < 16; i++) {
            builder.addInputSlot(AerospaceRecipeCard.CAN_GRID_X + 18 * (i % 4), AerospaceRecipeCard.CAN_GRID_Y + 18 * (i / 4))
                    .addItemStack(i < n ? ingredients.get(i) : ItemStack.EMPTY);
        }

        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, AerospaceRecipeCard.CAN_PREVIEW_X, AerospaceRecipeCard.CAN_PREVIEW_Y)
                .addItemStacks(List.of(GCItems.EMPTY_CAN.getDefaultInstance(), recipe.cannedFood()));

        builder.addOutputSlot(AerospaceRecipeCard.CAN_OUT_X, AerospaceRecipeCard.CAN_OUT_Y)
                .addItemStack(recipe.cannedFood());
    }

    @Override
    public void draw(CanningRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        AerospaceRecipeCard.drawFoodCannerCard(graphics, 0, 0, this.getTitle());
    }
}
