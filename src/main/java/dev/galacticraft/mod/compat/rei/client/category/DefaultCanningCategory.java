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

package dev.galacticraft.mod.compat.rei.client.category;

import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.compat.rei.common.GalacticraftREIServerPlugin;
import dev.galacticraft.mod.compat.rei.common.display.DefaultCanningDisplay;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.util.Translations;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public class DefaultCanningCategory implements DisplayCategory<DefaultCanningDisplay> {
    @Override
    public CategoryIdentifier<? extends DefaultCanningDisplay> getCategoryIdentifier() {
        return GalacticraftREIServerPlugin.CANNING;
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(GCBlocks.FOOD_CANNER.asItem().getDefaultInstance());
    }

    @Override
    public Component getTitle() {
        return Component.translatable(Translations.RecipeCategory.CANNING);
    }

    @Override
    public @NotNull List<Widget> setupDisplay(DefaultCanningDisplay recipeDisplay, Rectangle bounds) {
        List<EntryIngredient> ingredients = recipeDisplay.getInputEntries();
        final int n = Math.max(0, ingredients.size() - 1);
        Component title = this.getTitle();

        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawFoodCannerCard(graphics, bounds.x, bounds.y, title)
        ));

        // Empty can input
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.CAN_EMPTY_X, bounds.y + AerospaceRecipeCard.CAN_EMPTY_Y))
                .disableBackground().markInput().entries(ingredients.getFirst()));

        // 4x4 Food grid
        for (int i = 0; i < 16; i++) {
            Slot slot = Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.CAN_GRID_X + 18 * (i % 4), bounds.y + AerospaceRecipeCard.CAN_GRID_Y + 18 * (i / 4)))
                    .disableBackground().markInput();
            if (i < n) {
                slot.entries(ingredients.get(i + 1));
            }
            widgets.add(slot);
        }

        // Cycling can filling preview slot (empty can -> sealed canned food)
        EntryIngredient previewEntries = EntryIngredient.builder()
                .add(EntryStacks.of(GCItems.EMPTY_CAN))
                .addAll(recipeDisplay.getOutputEntries().getFirst())
                .build();
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.CAN_PREVIEW_X, bounds.y + AerospaceRecipeCard.CAN_PREVIEW_Y))
                .disableBackground().entries(previewEntries));

        // Output canned food
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.CAN_OUT_X, bounds.y + AerospaceRecipeCard.CAN_OUT_Y))
                .disableBackground().markOutput().entries(recipeDisplay.getOutputEntries().getFirst()));

        return widgets;
    }

    @Override
    public int getDisplayWidth(DefaultCanningDisplay display) {
        return AerospaceRecipeCard.CAN_W;
    }

    @Override
    public int getDisplayHeight() {
        return AerospaceRecipeCard.CAN_H;
    }
}
