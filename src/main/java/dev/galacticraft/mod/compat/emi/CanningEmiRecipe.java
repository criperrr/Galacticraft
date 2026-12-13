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
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.content.item.CannedFoodItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public class CanningEmiRecipe extends BasicEmiRecipe {
    private static final EmiIngredient EMPTY = EmiIngredient.of(Ingredient.EMPTY);

    public static ResourceLocation canningSyntheticId(ItemStack cannedFood) {
        return Constant.id("/canning/" + CannedFoodItem.getFirst(cannedFood).getItem().toString().replace(":", "_"));
    }

    public CanningEmiRecipe(ItemStack cannedFood) {
        super(GalacticraftEmiPlugin.CANNING, canningSyntheticId(cannedFood), AerospaceRecipeCard.CAN_W, AerospaceRecipeCard.CAN_H);
        this.inputs.add(EmiStack.of(GCItems.EMPTY_CAN.getDefaultInstance()));
        for (ItemStack itemStack : CannedFoodItem.getContents(cannedFood)) {
            this.inputs.add(EmiStack.of(itemStack));
        }
        this.outputs.add(EmiStack.of(cannedFood));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        Component title = Component.translatable(RecipeCategory.CANNING);
        widgets.addDrawable(0, 0, this.width, this.height, (graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawFoodCannerCard(graphics, 0, 0, title)
        );

        int n = Math.max(0, this.inputs.size() - 1);

        for (int i = 0; i < 16; i++) {
            widgets.addSlot(
                    i < n ? this.inputs.get(i + 1) : EMPTY,
                    AerospaceRecipeCard.CAN_GRID_X - 1 + 18 * (i % 4),
                    AerospaceRecipeCard.CAN_GRID_Y - 1 + 18 * (i / 4)
            ).drawBack(false);
        }

        widgets.addSlot(this.inputs.getFirst(), AerospaceRecipeCard.CAN_EMPTY_X - 1, AerospaceRecipeCard.CAN_EMPTY_Y - 1).drawBack(false);
        EmiIngredient previewCycle = EmiIngredient.of(java.util.List.of(EmiStack.of(GCItems.EMPTY_CAN), this.outputs.getFirst()));
        widgets.addSlot(previewCycle, AerospaceRecipeCard.CAN_PREVIEW_X - 1, AerospaceRecipeCard.CAN_PREVIEW_Y - 1).drawBack(false);
        widgets.addSlot(this.outputs.getFirst(), AerospaceRecipeCard.CAN_OUT_X - 1, AerospaceRecipeCard.CAN_OUT_Y - 1).drawBack(false).recipeContext(this);
    }
}
