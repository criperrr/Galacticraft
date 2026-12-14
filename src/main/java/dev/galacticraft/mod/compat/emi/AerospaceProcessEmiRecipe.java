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
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.ProcessLayout;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.SlotPos;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.TankRect;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.FluidAmount;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Unified Aerospace V4 EMI recipe rendering all 17 modern Galacticraft 5 process categories
 * with brushed titanium chassis, Dark-OLED hardware sprites, animated conduits, glass tanks,
 * and zero-overflow localized telemetry.
 */
public class AerospaceProcessEmiRecipe extends BasicEmiRecipe {
    private final ProcessEntry entry;
    private final List<EmiIngredient> itemInputs;
    private final List<EmiStack> fluidInputs;
    private final List<EmiIngredient> catalystSlots;
    private final List<EmiStack> itemOutputs;
    private final List<EmiStack> fluidOutputs;

    public AerospaceProcessEmiRecipe(
            @NotNull EmiRecipeCategory category,
            @NotNull ProcessEntry entry,
            boolean syntheticId
    ) {
        super(
                category,
                syntheticId ? ensureSyntheticId(entry.recipeId()) : entry.recipeId(),
                entry.kind().width,
                entry.kind().height
        );
        this.entry = entry;

        this.itemInputs = new ArrayList<>(entry.itemInputs().size());
        for (int i = 0; i < entry.itemInputs().size(); i++) {
            Ingredient ing = entry.itemInputs().get(i);
            int count = entry.inputCount(i);
            EmiIngredient emiIng;
            if (ing.isEmpty()) {
                emiIng = EmiStack.EMPTY;
            } else if (count > 1) {
                emiIng = EmiIngredient.of(
                        AerospaceRecipeCatalog.stacksWithCount(ing, count).stream().map(EmiStack::of).toList(),
                        count
                );
            } else {
                emiIng = EmiIngredient.of(ing);
            }
            this.itemInputs.add(emiIng);
            if (!emiIng.isEmpty()) {
                this.inputs.add(emiIng);
            }
        }

        this.fluidInputs = new ArrayList<>(entry.fluidInputs().size());
        for (FluidAmount fa : entry.fluidInputs()) {
            EmiStack stack = fa.isEmpty() ? EmiStack.EMPTY : EmiStack.of(fa.fluid(), fa.droplets());
            this.fluidInputs.add(stack);
            if (!stack.isEmpty()) {
                this.inputs.add(stack);
            }
        }

        this.catalystSlots = new ArrayList<>(entry.catalysts().size());
        for (Ingredient ing : entry.catalysts()) {
            EmiIngredient emiIng = ing.isEmpty() ? EmiStack.EMPTY : EmiIngredient.of(ing);
            this.catalystSlots.add(emiIng);
            if (!emiIng.isEmpty()) {
                this.catalysts.add(emiIng);
            }
        }

        this.itemOutputs = new ArrayList<>(entry.itemOutputs().size());
        for (ItemStack out : entry.itemOutputs()) {
            EmiStack stack = out.isEmpty() ? EmiStack.EMPTY : EmiStack.of(out);
            this.itemOutputs.add(stack);
            if (!stack.isEmpty()) {
                this.outputs.add(stack);
            }
        }

        this.fluidOutputs = new ArrayList<>(entry.fluidOutputs().size());
        for (FluidAmount fa : entry.fluidOutputs()) {
            EmiStack stack = fa.isEmpty() ? EmiStack.EMPTY : EmiStack.of(fa.fluid(), fa.droplets());
            this.fluidOutputs.add(stack);
            if (!stack.isEmpty()) {
                this.outputs.add(stack);
            }
        }
    }

    private static ResourceLocation ensureSyntheticId(ResourceLocation id) {
        return id.getPath().startsWith("/") ? id : id.withPrefix("/");
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        ProcessLayout layout = AerospaceRecipeCard.layoutFor(this.entry);

        widgets.addDrawable(0, 0, this.width, this.height, (graphics, mouseX, mouseY, delta) ->
                AerospaceRecipeCard.drawProcessCard(graphics, 0, 0, this.entry, layout)
        );

        // Item inputs
        for (int i = 0; i < layout.itemInputs().size() && i < this.itemInputs.size(); i++) {
            EmiIngredient ing = this.itemInputs.get(i);
            if (!ing.isEmpty()) {
                SlotPos sp = layout.itemInputs().get(i);
                widgets.addSlot(ing, sp.x() - 1, sp.y() - 1).drawBack(false);
            }
        }

        // Catalysts / schematics / filters
        for (int i = 0; i < layout.catalysts().size() && i < this.catalystSlots.size(); i++) {
            EmiIngredient ing = this.catalystSlots.get(i);
            if (!ing.isEmpty()) {
                SlotPos sp = layout.catalysts().get(i);
                widgets.addSlot(ing, sp.x() - 1, sp.y() - 1).drawBack(false).catalyst(true);
            }
        }

        // Fluid / gas input tanks
        for (int i = 0; i < layout.fluidInputs().size() && i < this.fluidInputs.size(); i++) {
            EmiStack stack = this.fluidInputs.get(i);
            if (!stack.isEmpty()) {
                TankRect tr = layout.fluidInputs().get(i);
                int cap = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, stack.getAmount()));
                widgets.addTank(stack, tr.x() - 1, tr.y() - 1, tr.w() + 2, tr.h() + 2, cap).drawBack(false);
            }
        }

        // Item outputs
        for (int i = 0; i < layout.itemOutputs().size() && i < this.itemOutputs.size(); i++) {
            EmiStack out = this.itemOutputs.get(i);
            if (!out.isEmpty()) {
                SlotPos sp = layout.itemOutputs().get(i);
                widgets.addSlot(out, sp.x() - 1, sp.y() - 1).drawBack(false).recipeContext(this);
            }
        }

        // Fluid / gas output tanks
        for (int i = 0; i < layout.fluidOutputs().size() && i < this.fluidOutputs.size(); i++) {
            EmiStack out = this.fluidOutputs.get(i);
            if (!out.isEmpty()) {
                TankRect tr = layout.fluidOutputs().get(i);
                int cap = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, out.getAmount()));
                widgets.addTank(out, tr.x() - 1, tr.y() - 1, tr.w() + 2, tr.h() + 2, cap).drawBack(false).recipeContext(this);
            }
        }

        // Glass specular reflections & calibration ticks over fluid tanks
        if (!this.entry.fluidInputs().isEmpty() || !this.entry.fluidOutputs().isEmpty()) {
            widgets.addDrawable(0, 0, this.width, this.height, (graphics, mouseX, mouseY, delta) ->
                    AerospaceRecipeCard.drawProcessTankOverlays(graphics, 0, 0, this.entry, layout)
            );
        }
    }
}
