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

import dev.galacticraft.mod.client.gui.screen.ingame.RocketWorkbenchScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.compat.jei.GCJEIRecipeTypes;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.entity.vehicle.RocketEntity;
import dev.galacticraft.mod.recipe.RocketRecipe;
import dev.galacticraft.mod.util.Translations;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import static dev.galacticraft.mod.Constant.RocketWorkbench.*;

public class JEIRocketCategory implements IRecipeCategory<RocketRecipe> {
    private static final int SHIFT_X = 17 - RECIPE_VIEWER_X;
    private static final int SHIFT_Y = 18 - RECIPE_VIEWER_Y;
    private static final int PREVIEW_REL_X = 101;
    private static final int PREVIEW_REL_Y = 20;
    private static final int PREVIEW_W = 66;
    private static final int PREVIEW_H = 92;

    private final IDrawable icon;
    private final IDrawable chestSprite;

    public JEIRocketCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(GCBlocks.ROCKET_WORKBENCH));
        this.chestSprite = helper.createDrawable(SCREEN_TEXTURE, CHEST_U + 2, CHEST_V + 2, 16, 16);
    }

    @Override
    public RecipeType<RocketRecipe> getRecipeType() {
        return GCJEIRecipeTypes.ROCKET;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(Translations.RecipeCategory.ROCKET_WORKBENCH);
    }

    @Override
    public int getWidth() {
        return AerospaceRecipeCard.ROCKET_W;
    }

    @Override
    public int getHeight() {
        return AerospaceRecipeCard.ROCKET_H;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RocketRecipe recipe, IFocusGroup focuses) {
        for (RocketRecipe.RocketSlotData data : RocketRecipe.slotData(recipe.bodyHeight(), !recipe.boosters().isEmpty())) {
            Ingredient ingredient = switch (data.partType()) {
                case CONE -> recipe.cone();
                case BODY -> recipe.body();
                case BOOSTER -> recipe.boosters();
                case FIN -> recipe.fins();
                case ENGINE -> recipe.engine();
                default -> Ingredient.EMPTY;
            };

            IRecipeSlotBuilder slotBuilder = builder
                    .addInputSlot(data.x() + SHIFT_X, data.y() + SHIFT_Y)
                    .addIngredients(ingredient);

            if (data.mirror()) {
                slotBuilder.setCustomRenderer(VanillaTypes.ITEM_STACK, MirroredIngredientRenderer.INSTANCE);
            }
        }

        IRecipeSlotBuilder storageSlot = builder.addInputSlot(CHEST_X + SHIFT_X, CHEST_Y + SHIFT_Y)
                .addIngredients(recipe.storage());
        if (recipe.storage() == Ingredient.EMPTY) {
            storageSlot.setBackground(this.chestSprite, 0, 0);
        }

        builder.addOutputSlot(OUTPUT_X + SHIFT_X, OUTPUT_Y + SHIFT_Y)
                .addItemStack(recipe.getResultItem(null));
    }

    @Override
    public void draw(RocketRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        AerospaceRecipeCard.drawRocketWorkbenchChrome(graphics, 0, 0, this.getTitle(), PREVIEW_REL_X, PREVIEW_REL_Y, PREVIEW_W, PREVIEW_H);
        for (RocketRecipe.RocketSlotData data : RocketRecipe.slotData(recipe.bodyHeight(), !recipe.boosters().isEmpty())) {
            AerospaceRecipeCard.drawSlot(graphics, data.x() + SHIFT_X, data.y() + SHIFT_Y, GCGuiTheme.SlotRole.INPUT);
        }
        AerospaceRecipeCard.drawSlot(graphics, CHEST_X + SHIFT_X, CHEST_Y + SHIFT_Y, GCGuiTheme.SlotRole.UPGRADE);
        AerospaceRecipeCard.drawSlot(graphics, OUTPUT_X + SHIFT_X, OUTPUT_Y + SHIFT_Y, GCGuiTheme.SlotRole.OUTPUT);

        RocketEntity rocket = AerospaceRecipeCard.getPreviewRocketEntity();
        if (rocket != null) {
            rocket.setYRot((AerospaceRecipeCard.calmSeconds() * 35.0F) % 360.0F);
            RocketWorkbenchScreen.renderEntityInInventory(
                    graphics,
                    PREVIEW_REL_X + PREVIEW_W / 2,
                    PREVIEW_REL_Y + PREVIEW_H - 16,
                    15,
                    SmithingScreen.ARMOR_STAND_ANGLE,
                    null,
                    rocket
            );
        }
    }
}
