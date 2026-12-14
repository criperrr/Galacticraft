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
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.ProcessLayout;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.SlotPos;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.TankRect;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessKind;
import dev.galacticraft.mod.compat.rei.common.display.AerospaceProcessDisplay;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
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

/**
 * Unified Aerospace V4 REI display category rendering all 17 modern Galacticraft 5 process machines
 * with brushed titanium chassis, Dark-OLED hardware sprites, animated flow conduits, glass tanks,
 * and zero-overlap localized headers/footers.
 */
@Environment(EnvType.CLIENT)
public class AerospaceProcessCategory implements DisplayCategory<AerospaceProcessDisplay> {
    private final CategoryIdentifier<AerospaceProcessDisplay> id;
    private final ProcessKind kind;

    public AerospaceProcessCategory(
            @NotNull CategoryIdentifier<AerospaceProcessDisplay> id,
            @NotNull ProcessKind kind
    ) {
        this.id = id;
        this.kind = kind;
    }

    @Override
    public CategoryIdentifier<? extends AerospaceProcessDisplay> getCategoryIdentifier() {
        return this.id;
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(this.kind.iconBlock());
    }

    @Override
    public Component getTitle() {
        return this.kind.title();
    }

    @Override
    public @NotNull List<Widget> setupDisplay(AerospaceProcessDisplay display, Rectangle bounds) {
        ProcessEntry entry = display.getEntry();
        ProcessLayout layout = AerospaceRecipeCard.layoutFor(entry);

        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawProcessCard(graphics, bounds.x, bounds.y, entry, layout)
        ));

        // Item inputs
        List<EntryIngredient> itemInputs = display.getItemInputEntries();
        for (int i = 0; i < layout.itemInputs().size() && i < itemInputs.size(); i++) {
            EntryIngredient ing = itemInputs.get(i);
            if (!ing.isEmpty()) {
                SlotPos sp = layout.itemInputs().get(i);
                widgets.add(Widgets.createSlot(new Point(bounds.x + sp.x(), bounds.y + sp.y()))
                        .disableBackground().markInput().entries(ing));
            }
        }

        // Catalyst / schematic / coil / filter slots
        List<EntryIngredient> catalysts = display.getCatalystEntries();
        for (int i = 0; i < layout.catalysts().size() && i < catalysts.size(); i++) {
            EntryIngredient ing = catalysts.get(i);
            if (!ing.isEmpty()) {
                SlotPos sp = layout.catalysts().get(i);
                widgets.add(Widgets.createSlot(new Point(bounds.x + sp.x(), bounds.y + sp.y()))
                        .disableBackground().markInput().entries(ing));
            }
        }

        // Fluid / gas input tanks
        List<EntryIngredient> fluidInputs = display.getFluidInputEntries();
        for (int i = 0; i < layout.fluidInputs().size() && i < fluidInputs.size(); i++) {
            EntryIngredient ing = fluidInputs.get(i);
            if (!ing.isEmpty()) {
                TankRect tr = layout.fluidInputs().get(i);
                widgets.add(Widgets.createSlot(new Rectangle(bounds.x + tr.x(), bounds.y + tr.y(), tr.w(), tr.h()))
                        .disableBackground().markInput().entries(ing));
            }
        }

        // Item outputs
        List<EntryIngredient> itemOutputs = display.getItemOutputEntries();
        for (int i = 0; i < layout.itemOutputs().size() && i < itemOutputs.size(); i++) {
            EntryIngredient ing = itemOutputs.get(i);
            if (!ing.isEmpty()) {
                SlotPos sp = layout.itemOutputs().get(i);
                widgets.add(Widgets.createSlot(new Point(bounds.x + sp.x(), bounds.y + sp.y()))
                        .disableBackground().markOutput().entries(ing));
            }
        }

        // Fluid / gas output tanks
        List<EntryIngredient> fluidOutputs = display.getFluidOutputEntries();
        for (int i = 0; i < layout.fluidOutputs().size() && i < fluidOutputs.size(); i++) {
            EntryIngredient ing = fluidOutputs.get(i);
            if (!ing.isEmpty()) {
                TankRect tr = layout.fluidOutputs().get(i);
                widgets.add(Widgets.createSlot(new Rectangle(bounds.x + tr.x(), bounds.y + tr.y(), tr.w(), tr.h()))
                        .disableBackground().markOutput().entries(ing));
            }
        }

        // Glass specular reflections & calibration ticks over fluid tanks
        if (!entry.fluidInputs().isEmpty() || !entry.fluidOutputs().isEmpty()) {
            widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) ->
                    AerospaceRecipeCard.drawProcessTankOverlays(graphics, bounds.x, bounds.y, entry, layout)
            ));
        }

        return widgets;
    }

    @Override
    public int getDisplayWidth(AerospaceProcessDisplay display) {
        return this.kind.width;
    }

    @Override
    public int getDisplayHeight() {
        return this.kind.height;
    }
}
