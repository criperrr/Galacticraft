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

package dev.galacticraft.mod.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Recipe for the {@code FusionCellSynthesizer}: combines up to 3 containment/fuel
 * components under high-energy magnetic confinement to synthesize a fusion power cell.
 */
public class FusionCellRecipe implements Recipe<FusionCellRecipe.Input> {
    private final String group;
    private final NonNullList<Ingredient> ingredients;
    private final ItemStack result;
    private final int processingTime;
    private final long energyPerTick;

    public FusionCellRecipe(
            String group,
            List<Ingredient> ingredients,
            ItemStack result,
            int processingTime,
            long energyPerTick
    ) {
        this.group = group;
        this.ingredients = NonNullList.createWithCapacity(ingredients.size());
        this.ingredients.addAll(ingredients);
        this.result = result;
        this.processingTime = Math.max(1, processingTime);
        this.energyPerTick = Math.max(1L, energyPerTick);
    }

    /**
     * Finds a bijective assignment mapping each recipe ingredient to a distinct input slot,
     * requiring every non-empty input slot to match an ingredient (exact shapeless match).
     */
    public int @Nullable [] matchSlots(Input input) {
        int nonEmptyCount = 0;
        for (int i = 0; i < input.size(); i++) {
            if (!input.getItem(i).isEmpty()) {
                nonEmptyCount++;
            }
        }
        if (nonEmptyCount != this.ingredients.size()) {
            return null;
        }
        int[] assigned = new int[this.ingredients.size()];
        boolean[] used = new boolean[input.size()];
        if (assignRecursive(0, input, used, assigned)) {
            return assigned;
        }
        return null;
    }

    private boolean assignRecursive(int ingIdx, Input input, boolean[] used, int[] assigned) {
        if (ingIdx >= this.ingredients.size()) {
            return true;
        }
        Ingredient ingredient = this.ingredients.get(ingIdx);
        for (int slot = 0; slot < input.size(); slot++) {
            if (!used[slot]) {
                ItemStack stack = input.getItem(slot);
                if (!stack.isEmpty() && ingredient.test(stack)) {
                    used[slot] = true;
                    assigned[ingIdx] = slot;
                    if (assignRecursive(ingIdx + 1, input, used, assigned)) {
                        return true;
                    }
                    used[slot] = false;
                }
            }
        }
        return false;
    }

    @Override
    public boolean matches(Input input, Level level) {
        return this.matchSlots(input) != null;
    }

    @Override
    public @NotNull ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return this.result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= this.ingredients.size();
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result;
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        return this.ingredients;
    }

    public ItemStack getResult() {
        return this.result;
    }

    public int getProcessingTime() {
        return this.processingTime;
    }

    public long getEnergyPerTick() {
        return this.energyPerTick;
    }

    @Override
    public @NotNull String getGroup() {
        return this.group;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return GCRecipes.FUSION_CELL_SYNTHESIS_SERIALIZER;
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return GCRecipes.FUSION_CELL_SYNTHESIS_TYPE;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public record Input(List<ItemStack> items) implements RecipeInput {
        @Override
        public @NotNull ItemStack getItem(int index) {
            return index >= 0 && index < this.items.size() ? this.items.get(index) : ItemStack.EMPTY;
        }

        @Override
        public int size() {
            return this.items.size();
        }
    }

    public static class Serializer implements RecipeSerializer<FusionCellRecipe> {
        public static final Serializer INSTANCE = new Serializer();

        private static final Codec<List<Ingredient>> INGREDIENTS_CODEC = Ingredient.CODEC_NONEMPTY.listOf().flatXmap(
                list -> {
                    if (list.isEmpty()) {
                        return DataResult.error(() -> "No ingredients for fusion cell synthesis recipe");
                    }
                    if (list.size() > 3) {
                        return DataResult.error(() -> "Too many ingredients for fusion cell synthesis recipe (max 3)");
                    }
                    return DataResult.success(list);
                },
                DataResult::success
        );

        public static final MapCodec<FusionCellRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.group),
                INGREDIENTS_CODEC.fieldOf("ingredients").forGetter(r -> r.ingredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result),
                Codec.INT.optionalFieldOf("processing_time", 200).forGetter(r -> r.processingTime),
                Codec.LONG.optionalFieldOf("energy_per_tick", 250L).forGetter(r -> r.energyPerTick)
        ).apply(instance, FusionCellRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, FusionCellRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, r -> r.group,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.ingredients,
                ItemStack.STREAM_CODEC, r -> r.result,
                ByteBufCodecs.VAR_INT, r -> r.processingTime,
                ByteBufCodecs.VAR_LONG, r -> r.energyPerTick,
                FusionCellRecipe::new
        );

        @Override
        public @NotNull MapCodec<FusionCellRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, FusionCellRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
