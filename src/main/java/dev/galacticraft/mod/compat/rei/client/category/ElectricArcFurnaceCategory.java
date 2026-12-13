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

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.compat.rei.common.GalacticraftREIServerPlugin;
import dev.galacticraft.mod.compat.rei.common.display.ElectricArcFurnaceDisplay;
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
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static dev.galacticraft.mod.content.GCBlocks.ELECTRIC_ARC_FURNACE;

@Environment(EnvType.CLIENT)
public class ElectricArcFurnaceCategory implements DisplayCategory<ElectricArcFurnaceDisplay> {
    @Override
    public CategoryIdentifier<? extends ElectricArcFurnaceDisplay> getCategoryIdentifier() {
        return GalacticraftREIServerPlugin.ELECTRIC_BLASTING;
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(new ItemStack(ELECTRIC_ARC_FURNACE));
    }

    @Override
    public Component getTitle() {
        return Component.translatable(Translations.RecipeCategory.ELECTRIC_ARC_FURNACE);
    }

    @Override
    public @NotNull List<Widget> setupDisplay(ElectricArcFurnaceDisplay recipeDisplay, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        int ticks = recipeDisplay.getProcessingTime();
        float xp = recipeDisplay.getXp();
        float bonusChance = Galacticraft.CONFIG.electricArcFurnaceBonusChance();
        int bonusPct = Math.round(bonusChance * 100.0F);
        Component title = this.getTitle();
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawElectricFurnaceCard(graphics, bounds.x, bounds.y, title, ticks, xp, true, bonusPct)
        ));

        var inputs = recipeDisplay.getInputEntries();
        if (!inputs.isEmpty()) {
            widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.FURN_IN_X, bounds.y + AerospaceRecipeCard.FURN_IN_Y))
                    .disableBackground().markInput().entries(inputs.getFirst()));
        }

        var outputs = recipeDisplay.getOutputEntries();
        if (!outputs.isEmpty()) {
            EntryIngredient entryIngredient = outputs.getFirst();
            widgets.add(Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.ARC_OUT1_X, bounds.y + AerospaceRecipeCard.ARC_OUT1_Y))
                    .disableBackground().markOutput().entries(entryIngredient));

            Slot bonusSlot = Widgets.createSlot(new Point(bounds.x + AerospaceRecipeCard.ARC_OUT2_X, bounds.y + AerospaceRecipeCard.ARC_OUT2_Y))
                    .disableBackground().markOutput();
            if (bonusChance > 0.0F) {
                Component component = Component.translatable(Translations.RecipeCategory.ELECTRIC_ARC_FURNACE_BONUS_CHANCE, bonusPct)
                        .setStyle(Constant.Text.GOLD_STYLE);
                bonusSlot.entries(entryIngredient.<ItemStack>castAsList().stream().map(
                        entry -> EntryStacks.of(entry.getValue().copyWithCount(1)).tooltip(component)
                ).toList());
            }
            widgets.add(bonusSlot);
        }
        return widgets;
    }

    @Override
    public int getDisplayWidth(ElectricArcFurnaceDisplay display) {
        return AerospaceRecipeCard.FURN_W;
    }

    @Override
    public int getDisplayHeight() {
        return AerospaceRecipeCard.FURN_H;
    }
}
