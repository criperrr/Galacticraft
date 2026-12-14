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

import com.google.common.collect.Lists;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.compat.rei.common.GalacticraftREIServerPlugin;
import dev.galacticraft.mod.compat.rei.common.display.DefaultCompressingDisplay;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static dev.galacticraft.mod.content.GCBlocks.COMPRESSOR;

@Environment(EnvType.CLIENT)
public class DefaultCompressingCategory implements DisplayCategory<DefaultCompressingDisplay> {
    @Override
    public CategoryIdentifier<? extends DefaultCompressingDisplay> getCategoryIdentifier() {
        return GalacticraftREIServerPlugin.COMPRESSING;
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(new ItemStack(COMPRESSOR));
    }

    @Override
    public Component getTitle() {
        return Component.translatable(Translations.RecipeCategory.COMPRESSOR);
    }

    @Override
    public @NotNull List<Widget> setupDisplay(DefaultCompressingDisplay recipeDisplay, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        int ticks = recipeDisplay.getProcessingTime();
        Component title = this.getTitle();
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawCompressorCard(graphics, bounds.x, bounds.y, title, ticks)
        ));

        List<EntryIngredient> input = recipeDisplay.getInputEntries();
        List<Slot> slots = Lists.newArrayList();
        for (int r = 0; r < 3; ++r) {
            for (int c = 0; c < 3; ++c) {
                slots.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.COMP_GRID_X + (c * 18), bounds.y + AerospaceRecipeCard.COMP_GRID_Y + (r * 18)))
                        .disableBackground().markInput());
            }
        }
        for (int i = 0; i < input.size(); ++i) {
            if (!input.get(i).isEmpty()) {
                slots.get(this.getSlotWithSize(recipeDisplay, i)).entries(input.get(i));
            }
        }
        widgets.addAll(slots);

        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.COMP_OUT_X, bounds.y + AerospaceRecipeCard.COMP_OUT_Y))
                .disableBackground().markOutput().entries(recipeDisplay.getOutputEntries().getFirst()));

        widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.COMP_FUEL_X, bounds.y + AerospaceRecipeCard.COMP_FUEL_Y))
                .disableBackground().entries(AbstractFurnaceBlockEntity.getFuel().keySet().stream().map(EntryStacks::of).toList()));

        if (recipeDisplay.isShapeless()) {
            widgets.add(Widgets.createShapelessIcon(new Point(bounds.getMaxX() - 16, bounds.y + 22)));
        }
        return widgets;
    }

    private int getSlotWithSize(DefaultCompressingDisplay recipeDisplay, int num) {
        if (recipeDisplay.getWidth() == 1) {
            if (num == 1) {
                return 3;
            }
            if (num == 2) {
                return 6;
            }
        }
        if (recipeDisplay.getWidth() == 2) {
            if (num == 2) {
                return 3;
            }
            if (num == 3) {
                return 4;
            }
            if (num == 4) {
                return 6;
            }
            if (num == 5) {
                return 7;
            }
        }
        return num;
    }

    @Override
    public int getDisplayWidth(DefaultCompressingDisplay display) {
        return AerospaceRecipeCard.COMP_W;
    }

    @Override
    public int getDisplayHeight() {
        return AerospaceRecipeCard.COMP_H;
    }
}
