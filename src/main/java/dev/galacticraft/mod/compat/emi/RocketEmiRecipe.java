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
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.recipe.RocketRecipe;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

import static dev.galacticraft.mod.Constant.RocketWorkbench.*;

public class RocketEmiRecipe extends BasicEmiRecipe {
    private static final int SHIFT_X = 17 - RECIPE_VIEWER_X;
    private static final int SHIFT_Y = 18 - RECIPE_VIEWER_Y;
    private static final int PREVIEW_REL_X = 101;
    private static final int PREVIEW_REL_Y = 20;
    private static final int PREVIEW_W = 66;
    private static final int PREVIEW_H = 92;

    private final int bodyHeight;
    private final boolean hasBoosters;
    private static final EmiIngredient EMPTY = EmiIngredient.of(Ingredient.EMPTY);

    public RocketEmiRecipe(RecipeHolder<RocketRecipe> holder) {
        super(GalacticraftEmiPlugin.ROCKET, holder.id(), AerospaceRecipeCard.ROCKET_W, AerospaceRecipeCard.ROCKET_H);
        RocketRecipe recipe = holder.value();
        for (Ingredient ingredient : recipe.getIngredients()) {
            this.inputs.add(EmiIngredient.of(ingredient));
        }
        this.outputs.add(EmiStack.of(recipe.getResultItem(null)));
        this.bodyHeight = recipe.bodyHeight();
        this.hasBoosters = !recipe.boosters().isEmpty();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        Component title = Component.translatable(RecipeCategory.ROCKET_WORKBENCH);
        List<RocketRecipe.RocketSlotData> slotData = RocketRecipe.slotData(this.bodyHeight, this.hasBoosters);

        widgets.addDrawable(0, 0, this.width, this.height, (graphics, mouseX, mouseY, delta) -> {
            AerospaceRecipeCard.drawRocketWorkbenchChrome(graphics, 0, 0, title, PREVIEW_REL_X, PREVIEW_REL_Y, PREVIEW_W, PREVIEW_H);
            for (RocketRecipe.RocketSlotData data : slotData) {
                AerospaceRecipeCard.drawSlot(graphics, data.x() + SHIFT_X, data.y() + SHIFT_Y, GCGuiTheme.SlotRole.INPUT);
            }
            AerospaceRecipeCard.drawSlot(graphics, CHEST_X + SHIFT_X, CHEST_Y + SHIFT_Y, GCGuiTheme.SlotRole.UPGRADE);
            AerospaceRecipeCard.drawSlot(graphics, OUTPUT_X + SHIFT_X, OUTPUT_Y + SHIFT_Y, GCGuiTheme.SlotRole.OUTPUT);
        });

        int slot = 0;
        for (RocketRecipe.RocketSlotData data : slotData) {
            EmiIngredient ing = slot < this.inputs.size() ? this.inputs.get(slot++) : EMPTY;
            if (data.mirror()) {
                widgets.add(new MirroredSlotWidget(ing, data.x() + SHIFT_X - 1, data.y() + SHIFT_Y - 1).drawBack(false));
            } else {
                widgets.addSlot(ing, data.x() + SHIFT_X - 1, data.y() + SHIFT_Y - 1).drawBack(false);
            }
        }

        int chestSlotX = CHEST_X + SHIFT_X - 1;
        int chestSlotY = CHEST_Y + SHIFT_Y - 1;
        if (slot < this.inputs.size()) {
            widgets.addSlot(this.inputs.get(slot), chestSlotX, chestSlotY).drawBack(false);
        } else {
            widgets.addSlot(EMPTY, chestSlotX, chestSlotY).drawBack(false);
        }

        widgets.addSlot(this.outputs.getFirst(), OUTPUT_X + SHIFT_X - 1, OUTPUT_Y + SHIFT_Y - 1).drawBack(false).recipeContext(this);

        widgets.add(new RocketPreviewEmiWidget(new Bounds(
                PREVIEW_REL_X + PREVIEW_W / 2,
                PREVIEW_REL_Y + PREVIEW_H - 16,
                PREVIEW_W,
                PREVIEW_H
        )));
    }
}
