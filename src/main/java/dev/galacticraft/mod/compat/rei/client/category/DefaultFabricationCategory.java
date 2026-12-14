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
import dev.galacticraft.mod.compat.rei.common.display.DefaultFabricationDisplay;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public class DefaultFabricationCategory implements DisplayCategory<DefaultFabricationDisplay> {
    @Override
    public CategoryIdentifier<? extends DefaultFabricationDisplay> getCategoryIdentifier() {
        return GalacticraftREIServerPlugin.FABRICATION;
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(new ItemStack(GCBlocks.CIRCUIT_FABRICATOR));
    }

    @Override
    public Component getTitle() {
        return Component.translatable(RecipeCategory.CIRCUIT_FABRICATOR);
    }

    @Override
    public @NotNull List<Widget> setupDisplay(DefaultFabricationDisplay recipeDisplay, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        int ticks = recipeDisplay.getProcessingTime();
        Component title = this.getTitle();
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawCircuitFabricatorCard(graphics, bounds.x, bounds.y, title, ticks)
        ));

        var inputs = recipeDisplay.getInputEntries();
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.FAB_DIAMOND_X, bounds.y + AerospaceRecipeCard.FAB_DIAMOND_Y))
                .disableBackground().markInput().entries(inputs.getFirst()));
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.FAB_SILICON1_X, bounds.y + AerospaceRecipeCard.FAB_SILICON1_Y))
                .disableBackground().markInput().entries(inputs.get(1)));
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.FAB_SILICON2_X, bounds.y + AerospaceRecipeCard.FAB_SILICON2_Y))
                .disableBackground().markInput().entries(inputs.get(2)));
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.FAB_REDSTONE_X, bounds.y + AerospaceRecipeCard.FAB_REDSTONE_Y))
                .disableBackground().markInput().entries(inputs.get(3)));
        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.FAB_EXTRA_X, bounds.y + AerospaceRecipeCard.FAB_EXTRA_Y))
                .disableBackground().markInput().entries(inputs.get(4)));

        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.FAB_OUT_X, bounds.y + AerospaceRecipeCard.FAB_OUT_Y))
                .disableBackground().markOutput().entries(recipeDisplay.getOutputEntries().getFirst()));
        return widgets;
    }

    @Override
    public int getDisplayWidth(DefaultFabricationDisplay display) {
        return AerospaceRecipeCard.FAB_W;
    }

    @Override
    public int getDisplayHeight() {
        return AerospaceRecipeCard.FAB_H;
    }
}
