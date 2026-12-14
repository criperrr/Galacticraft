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

import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.ProcessLayout;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.SlotPos;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.TankRect;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.FluidAmount;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessKind;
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
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Unified Aerospace V4 JEI recipe category covering all 17 modern Galacticraft 5 process machines
 * with full Fabric fluid tank rendering, role-colored slot bezels, and localized headers/footers.
 */
public class JEIAerospaceProcessCategory implements IRecipeCategory<ProcessEntry> {
    private final RecipeType<ProcessEntry> recipeType;
    private final ProcessKind kind;
    private final IDrawable icon;

    public JEIAerospaceProcessCategory(
            @NotNull IGuiHelper helper,
            @NotNull RecipeType<ProcessEntry> recipeType,
            @NotNull ProcessKind kind
    ) {
        this.recipeType = recipeType;
        this.kind = kind;
        this.icon = helper.createDrawableItemStack(new ItemStack(kind.iconBlock()));
    }

    @Override
    public @NotNull RecipeType<ProcessEntry> getRecipeType() {
        return this.recipeType;
    }

    @Override
    public @NotNull Component getTitle() {
        return this.kind.title();
    }

    @Override
    public int getWidth() {
        return this.kind.width;
    }

    @Override
    public int getHeight() {
        return this.kind.height;
    }

    @Override
    public @NotNull IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ProcessEntry entry, IFocusGroup focuses) {
        ProcessLayout layout = AerospaceRecipeCard.layoutFor(entry);

        // Item inputs
        List<Ingredient> itemInputs = entry.itemInputs();
        for (int i = 0; i < layout.itemInputs().size() && i < itemInputs.size(); i++) {
            Ingredient ing = itemInputs.get(i);
            if (!ing.isEmpty()) {
                SlotPos sp = layout.itemInputs().get(i);
                int count = entry.inputCount(i);
                if (count > 1) {
                    builder.addInputSlot(sp.x(), sp.y())
                            .addItemStacks(AerospaceRecipeCatalog.stacksWithCount(ing, count));
                } else {
                    builder.addInputSlot(sp.x(), sp.y()).addIngredients(ing);
                }
            }
        }

        // Catalyst / schematic / filter slots
        List<Ingredient> catalysts = entry.catalysts();
        for (int i = 0; i < layout.catalysts().size() && i < catalysts.size(); i++) {
            Ingredient ing = catalysts.get(i);
            if (!ing.isEmpty()) {
                SlotPos sp = layout.catalysts().get(i);
                builder.addSlot(RecipeIngredientRole.CATALYST, sp.x(), sp.y()).addIngredients(ing);
            }
        }

        // Fluid / gas input tanks
        List<FluidAmount> fluidInputs = entry.fluidInputs();
        for (int i = 0; i < layout.fluidInputs().size() && i < fluidInputs.size(); i++) {
            FluidAmount fa = fluidInputs.get(i);
            if (!fa.isEmpty()) {
                TankRect tr = layout.fluidInputs().get(i);
                builder.addInputSlot(tr.x(), tr.y())
                        .addFluidStack(fa.fluid(), fa.droplets())
                        .setFluidRenderer(fa.droplets(), false, tr.w(), tr.h());
            }
        }

        // Item outputs
        List<ItemStack> itemOutputs = entry.itemOutputs();
        for (int i = 0; i < layout.itemOutputs().size() && i < itemOutputs.size(); i++) {
            ItemStack out = itemOutputs.get(i);
            if (!out.isEmpty()) {
                SlotPos sp = layout.itemOutputs().get(i);
                builder.addOutputSlot(sp.x(), sp.y()).addItemStack(out);
            }
        }

        // Fluid / gas output tanks
        List<FluidAmount> fluidOutputs = entry.fluidOutputs();
        for (int i = 0; i < layout.fluidOutputs().size() && i < fluidOutputs.size(); i++) {
            FluidAmount fa = fluidOutputs.get(i);
            if (!fa.isEmpty()) {
                TankRect tr = layout.fluidOutputs().get(i);
                builder.addOutputSlot(tr.x(), tr.y())
                        .addFluidStack(fa.fluid(), fa.droplets())
                        .setFluidRenderer(fa.droplets(), false, tr.w(), tr.h());
            }
        }
    }

    @Override
    public void draw(ProcessEntry entry, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        ProcessLayout layout = AerospaceRecipeCard.layoutFor(entry);
        AerospaceRecipeCard.drawProcessCard(graphics, 0, 0, entry, layout);
    }
}
