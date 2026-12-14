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

package dev.galacticraft.mod.compat.rei.common.display;

import dev.architectury.fluid.FluidStack;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.FluidAmount;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Unified server-safe REI display wrapping an {@link AerospaceRecipeCatalog.ProcessEntry}
 * for all 17 modern Aerospace V4 machine categories.
 */
public class AerospaceProcessDisplay extends BasicDisplay {
    private final CategoryIdentifier<AerospaceProcessDisplay> category;
    private final ProcessEntry entry;
    private final List<EntryIngredient> itemInputEntries;
    private final List<EntryIngredient> fluidInputEntries;
    private final List<EntryIngredient> catalystEntries;
    private final List<EntryIngredient> itemOutputEntries;
    private final List<EntryIngredient> fluidOutputEntries;

    public AerospaceProcessDisplay(
            @NotNull CategoryIdentifier<AerospaceProcessDisplay> category,
            @NotNull ProcessEntry entry
    ) {
        this(
                category,
                entry,
                buildItemInputs(entry),
                buildFluids(entry.fluidInputs()),
                buildIngredients(entry.catalysts()),
                buildItemOutputs(entry.itemOutputs()),
                buildFluids(entry.fluidOutputs())
        );
    }

    private AerospaceProcessDisplay(
            CategoryIdentifier<AerospaceProcessDisplay> category,
            ProcessEntry entry,
            List<EntryIngredient> itemInputEntries,
            List<EntryIngredient> fluidInputEntries,
            List<EntryIngredient> catalystEntries,
            List<EntryIngredient> itemOutputEntries,
            List<EntryIngredient> fluidOutputEntries
    ) {
        super(
                concat(itemInputEntries, fluidInputEntries, catalystEntries),
                concat(itemOutputEntries, fluidOutputEntries, List.of()),
                Optional.of(entry.recipeId())
        );
        this.category = category;
        this.entry = entry;
        this.itemInputEntries = itemInputEntries;
        this.fluidInputEntries = fluidInputEntries;
        this.catalystEntries = catalystEntries;
        this.itemOutputEntries = itemOutputEntries;
        this.fluidOutputEntries = fluidOutputEntries;
    }

    private static List<EntryIngredient> buildItemInputs(ProcessEntry entry) {
        List<EntryIngredient> out = new ArrayList<>(entry.itemInputs().size());
        for (int i = 0; i < entry.itemInputs().size(); i++) {
            Ingredient ing = entry.itemInputs().get(i);
            int count = entry.inputCount(i);
            if (ing.isEmpty()) {
                out.add(EntryIngredient.empty());
            } else if (count > 1) {
                out.add(EntryIngredients.ofItemStacks(AerospaceRecipeCatalog.stacksWithCount(ing, count)));
            } else {
                out.add(EntryIngredients.ofIngredient(ing));
            }
        }
        return out;
    }

    private static List<EntryIngredient> buildIngredients(List<Ingredient> list) {
        List<EntryIngredient> out = new ArrayList<>(list.size());
        for (Ingredient ing : list) {
            out.add(ing.isEmpty() ? EntryIngredient.empty() : EntryIngredients.ofIngredient(ing));
        }
        return out;
    }

    private static List<EntryIngredient> buildItemOutputs(List<ItemStack> stacks) {
        List<EntryIngredient> out = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            out.add(stack.isEmpty() ? EntryIngredient.empty() : EntryIngredients.of(stack));
        }
        return out;
    }

    private static List<EntryIngredient> buildFluids(List<FluidAmount> fluids) {
        List<EntryIngredient> out = new ArrayList<>(fluids.size());
        for (FluidAmount fa : fluids) {
            if (fa.isEmpty()) {
                out.add(EntryIngredient.empty());
            } else {
                long archAmount = Math.max(1L, fa.mb() * FluidStack.bucketAmount() / 1000L);
                out.add(EntryIngredient.of(EntryStacks.of(FluidStack.create(fa.fluid(), archAmount))));
            }
        }
        return out;
    }

    private static List<EntryIngredient> concat(List<EntryIngredient> a, List<EntryIngredient> b, List<EntryIngredient> c) {
        List<EntryIngredient> combined = new ArrayList<>(a.size() + b.size() + c.size());
        for (EntryIngredient e : a) {
            if (!e.isEmpty()) {
                combined.add(e);
            }
        }
        for (EntryIngredient e : b) {
            if (!e.isEmpty()) {
                combined.add(e);
            }
        }
        for (EntryIngredient e : c) {
            if (!e.isEmpty()) {
                combined.add(e);
            }
        }
        return combined;
    }

    public @NotNull ProcessEntry getEntry() {
        return this.entry;
    }

    public @NotNull List<EntryIngredient> getItemInputEntries() {
        return this.itemInputEntries;
    }

    public @NotNull List<EntryIngredient> getFluidInputEntries() {
        return this.fluidInputEntries;
    }

    public @NotNull List<EntryIngredient> getCatalystEntries() {
        return this.catalystEntries;
    }

    public @NotNull List<EntryIngredient> getItemOutputEntries() {
        return this.itemOutputEntries;
    }

    public @NotNull List<EntryIngredient> getFluidOutputEntries() {
        return this.fluidOutputEntries;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return this.category;
    }
}
