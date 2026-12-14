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

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.compat.jei.GCJEIRecipeTypes;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.content.GCBlocks;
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
import net.minecraft.world.item.crafting.BlastingRecipe;

public class JEIElectricArcFurnaceCategory implements IRecipeCategory<BlastingRecipe> {
    private final IDrawable icon;

    public JEIElectricArcFurnaceCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(GCBlocks.ELECTRIC_ARC_FURNACE));
    }

    @Override
    public RecipeType<BlastingRecipe> getRecipeType() {
        return GCJEIRecipeTypes.ELECTRIC_BLASTING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(RecipeCategory.ELECTRIC_ARC_FURNACE);
    }

    @Override
    public int getWidth() {
        return AerospaceRecipeCard.FURN_W;
    }

    @Override
    public int getHeight() {
        return AerospaceRecipeCard.FURN_H;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BlastingRecipe recipe, IFocusGroup focuses) {
        var ingredients = recipe.getIngredients();
        if (!ingredients.isEmpty()) {
            builder.addInputSlot(AerospaceRecipeCard.FURN_IN_X, AerospaceRecipeCard.FURN_IN_Y)
                    .addIngredients(ingredients.getFirst());
        }
        builder.addOutputSlot(AerospaceRecipeCard.ARC_OUT1_X, AerospaceRecipeCard.ARC_OUT1_Y)
                .addItemStack(recipe.getResultItem(null));
        float bonusChance = Galacticraft.CONFIG.electricArcFurnaceBonusChance();
        var bonusSlot = builder.addOutputSlot(AerospaceRecipeCard.ARC_OUT2_X, AerospaceRecipeCard.ARC_OUT2_Y);
        if (bonusChance > 0.0F) {
            int bonusPct = Math.round(bonusChance * 100.0F);
            bonusSlot.addItemStack(recipe.getResultItem(null).copyWithCount(1))
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable(RecipeCategory.ELECTRIC_ARC_FURNACE_BONUS_CHANCE, bonusPct)
                                    .setStyle(Constant.Text.GOLD_STYLE)));
        }
    }

    @Override
    public void draw(BlastingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        int ticks = Math.max(1, (int) (recipe.getCookingTime() / 1.5F));
        int bonusPct = Math.round(Galacticraft.CONFIG.electricArcFurnaceBonusChance() * 100.0F);
        AerospaceRecipeCard.drawElectricFurnaceCard(graphics, 0, 0, this.getTitle(), ticks, recipe.getExperience(), true, bonusPct);
    }
}
