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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.rocket.part.data.RocketPartStats;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.data.recipe.PartAssemblerRecipeBuilder;
import dev.galacticraft.mod.content.item.GCItems;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Part Assembler DataGen Adversarial & Stress Test Suite")
class PartAssemblerDataGenAdversarialTest {

    private static RegistryAccess registryAccess;
    private static RegistryOps<JsonElement> registryOps;
    private static final Path GENERATED_RECIPES_DIR = resolveProjectPath("src/main/generated/data/galacticraft/recipe/part_assembler");
    private static final Path GENERATED_TAGS_DIR = resolveProjectPath("src/main/generated/data/galacticraft/tags/item");

    private static Path resolveProjectPath(String relativePath) {
        Path direct = Paths.get(relativePath);
        if (Files.exists(direct)) {
            return direct;
        }
        Path parentRelative = Paths.get("..").resolve(relativePath).normalize();
        return Files.exists(parentRelative) ? parentRelative : direct;
    }

    @BeforeAll
    static void setupMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        GCDataComponents.init();
        registryAccess = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        registryOps = registryAccess.createSerializationContext(JsonOps.INSTANCE);
    }

    @Nested
    @DisplayName("Adversarial Builder Input Stress Tests")
    class BuilderStressTests {

        @Test
        @DisplayName("Building with null schematic ingredient throws IllegalStateException")
        void nullSchematic_throwsIllegalStateException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic((Ingredient) null)
                    .pattern(" R ")
                    .define('R', Items.REDSTONE_TORCH);

            IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                    builder.createRecipe(Constant.id("test_null_schematic")));
            assertTrue(ex.getMessage().contains("has no schematic defined"));
        }

        @Test
        @DisplayName("Building with empty schematic ingredient throws IllegalStateException")
        void emptySchematic_throwsIllegalStateException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(Ingredient.EMPTY)
                    .pattern(" R ")
                    .define('R', Items.REDSTONE_TORCH);

            IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                    builder.createRecipe(Constant.id("test_empty_schematic")));
            assertTrue(ex.getMessage().contains("has no schematic defined"));
        }

        @Test
        @DisplayName("Building without any pattern rows throws IllegalStateException")
        void emptyPatternRows_throwsIllegalStateException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND);

            IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                    builder.createRecipe(Constant.id("test_no_pattern")));
            assertTrue(ex.getMessage().contains("No pattern is defined"));
        }

        @Test
        @DisplayName("Jagged pattern rows with different lengths throw IllegalArgumentException")
        void jaggedPatternRows_throwsIllegalArgumentException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND);
            builder.pattern("RR");

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    builder.pattern("R"));
            assertTrue(ex.getMessage().contains("same width on every line"));
        }

        @Test
        @DisplayName("Empty pattern row throws IllegalArgumentException during pattern validation")
        void emptyPatternRow_throwsIllegalArgumentException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                    .pattern("");

            assertThrows(IllegalArgumentException.class, () ->
                    builder.createRecipe(Constant.id("test_empty_row")));
        }

        @Test
        @DisplayName("Pattern row exceeding 3 columns throws IllegalArgumentException")
        void patternWidthExceeding3_throwsIllegalArgumentException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                    .define('R', Items.REDSTONE_TORCH)
                    .pattern("RRRR");

            assertThrows(IllegalArgumentException.class, () ->
                    builder.createRecipe(Constant.id("test_width_4")));
        }

        @Test
        @DisplayName("Pattern with more than 3 rows throws IllegalArgumentException")
        void patternHeightExceeding3_throwsIllegalArgumentException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                    .define('R', Items.REDSTONE_TORCH)
                    .pattern("R")
                    .pattern("R")
                    .pattern("R")
                    .pattern("R");

            assertThrows(IllegalArgumentException.class, () ->
                    builder.createRecipe(Constant.id("test_height_4")));
        }

        @Test
        @DisplayName("Pattern referencing undefined symbol throws IllegalArgumentException")
        void undefinedSymbolInPattern_throwsIllegalArgumentException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                    .define('R', Items.REDSTONE_TORCH)
                    .pattern("RX"); // 'X' is undefined!

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    builder.createRecipe(Constant.id("test_undefined_symbol")));
            assertTrue(ex.getMessage().contains("Pattern references symbol 'X' but it's not defined in the key"));
        }

        @Test
        @DisplayName("Key defining symbol unused in pattern throws IllegalArgumentException")
        void unusedDefinedSymbol_throwsIllegalArgumentException() {
            PartAssemblerRecipeBuilder builder = PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                    .define('R', Items.REDSTONE_TORCH)
                    .define('U', Items.IRON_INGOT) // 'U' is never used in pattern!
                    .pattern("R");

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    builder.createRecipe(Constant.id("test_unused_symbol")));
            assertTrue(ex.getMessage().contains("Key defines symbol 'U' that is not used in any pattern rows"));
        }

        @Test
        @DisplayName("Null scrap byproduct defaults safely to ItemStack.EMPTY without NPE")
        void nullScrapByproduct_defaultsToEmpty() {
            PartAssemblerRecipe recipe = (PartAssemblerRecipe) PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                    .define('R', Items.REDSTONE_TORCH)
                    .pattern("R")
                    .scrapByproduct((ItemStack) null)
                    .createRecipe(Constant.id("test_null_scrap"));

            assertNotNull(recipe.getScrapByproduct());
            assertTrue(recipe.getScrapByproduct().isEmpty());
        }

        @Test
        @DisplayName("Null part stats defaults to Optional.empty() without NPE")
        void nullPartStats_defaultsToEmptyOptional() {
            PartAssemblerRecipe recipe = (PartAssemblerRecipe) PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                    .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                    .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                    .define('R', Items.REDSTONE_TORCH)
                    .pattern("R")
                    .partStats(null)
                    .createRecipe(Constant.id("test_null_stats"));

            assertNotNull(recipe.getPartStats());
            assertTrue(recipe.getPartStats().isEmpty());
        }

        @Test
        @DisplayName("Assembly time <= 0 is clamped to >= 1")
        void nonPositiveAssemblyTime_clampedToAtLeastOne() {
            int[] testTimes = {-1000, -1, 0};
            for (int time : testTimes) {
                PartAssemblerRecipe recipe = (PartAssemblerRecipe) PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_COMMAND)
                        .unlockedBy("has_plate", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                        .schematic(GCItems.PART_SCHEMATIC_COMMAND)
                        .define('R', Items.REDSTONE_TORCH)
                        .pattern("R")
                        .assemblyTime(time)
                        .createRecipe(Constant.id("test_clamp_" + Math.abs(time)));

                assertEquals(1, recipe.getAssemblyTime(), "Assembly time should be clamped to 1 for input: " + time);
            }
        }
    }

    @Nested
    @DisplayName("Generated Recipe JSON Cleanup & Codec Round-Trip Fidelity")
    class GeneratedRecipeRoundTrip {

        private static final String[] REMOVED_LEGACY_RECIPE_FILES = {
                "nose_cone.json",
                "heavy_nose_cone.json",
                "rocket_fin.json",
                "heavy_rocket_fin.json",
                "heavy_rocket_fin_alt.json",
                "rocket_engine.json",
                "heavy_rocket_engine.json",
                "rocket_booster.json"
        };

        @Test
        @DisplayName("Legacy flat rocket part PartAssembler recipe JSONs have been removed")
        void legacyFlatPartRecipesRemoved() {
            for (String file : REMOVED_LEGACY_RECIPE_FILES) {
                Path p = GENERATED_RECIPES_DIR.resolve(file);
                assertFalse(Files.exists(p), "Legacy dead PartAssembler recipe should be removed: " + file);
            }
        }

        @Test
        @DisplayName("Builder-created PartAssemblerRecipe round-trips with 100% fidelity via CODEC")
        void testBuilderRecipe_roundTripFidelity() {
            RocketPartStats stats = new RocketPartStats(1800.0, 1100.0, 405000L, 4.0, 2600.0);
            PartAssemblerRecipe original = (PartAssemblerRecipe) PartAssemblerRecipeBuilder.create(GCItems.ROCKET_PART_ENGINE)
                    .schematic(GCItems.PART_SCHEMATIC_ENGINE)
                    .define('M', GCItems.COMPRESSED_METEORIC_IRON)
                    .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                    .pattern(" M ")
                    .pattern("PMP")
                    .pattern("P P")
                    .scrapByproduct(GCItems.COMPRESSED_IRON, 2)
                    .assemblyTime(350)
                    .partStats(stats)
                    .unlockedBy("has_schematic", InventoryChangeTrigger.TriggerInstance.hasItems(GCItems.PART_SCHEMATIC_ENGINE))
                    .createRecipe(Constant.id("test_modular_engine_roundtrip"));

            JsonElement encoded = PartAssemblerRecipe.Serializer.CODEC.codec()
                    .encodeStart(registryOps, original)
                    .getOrThrow(err -> new AssertionError("Failed to encode: " + err));
            PartAssemblerRecipe decoded = PartAssemblerRecipe.Serializer.CODEC.codec()
                    .parse(registryOps, encoded)
                    .getOrThrow(err -> new AssertionError("Failed to decode: " + err));

            assertEquals(original.getAssemblyTime(), decoded.getAssemblyTime());
            assertEquals(original.getPartStats(), decoded.getPartStats());
            assertEquals(original.getScrapByproduct().getItem(), decoded.getScrapByproduct().getItem());
            assertEquals(original.getScrapByproduct().getCount(), decoded.getScrapByproduct().getCount());
            assertEquals(GCItems.ROCKET_PART_ENGINE, decoded.getResultItem(registryAccess).getItem());
        }
    }

    @Nested
    @DisplayName("Generated Tags Validation")
    class TagsAndStatsValidation {

        @Test
        @DisplayName("rocket_schematics.json tag contains only the 7 active schematics (6 modular + Astro Miner)")
        void rocketSchematicsTag_containsAllSchematics() throws Exception {
            Path tagPath = GENERATED_TAGS_DIR.resolve("rocket_schematics.json");
            assertTrue(Files.exists(tagPath), "Missing rocket_schematics.json tag file at " + tagPath);

            JsonElement tagJson;
            try (Reader reader = Files.newBufferedReader(tagPath)) {
                tagJson = JsonParser.parseReader(reader);
            }
            assertTrue(tagJson.isJsonObject());
            JsonArray values = tagJson.getAsJsonObject().getAsJsonArray("values");
            assertNotNull(values, "Tag must have 'values' array");
            assertEquals(7, values.size(), "Tag must contain only the 7 active schematics (6 modular + Astro Miner)");

            List<String> schematicIds = new ArrayList<>();
            values.forEach(v -> schematicIds.add(v.getAsString()));

            assertTrue(schematicIds.contains("galacticraft:astro_miner_schematic"));
            assertTrue(schematicIds.contains("galacticraft:part_schematic_command"));
            assertTrue(schematicIds.contains("galacticraft:part_schematic_engine"));
            assertTrue(schematicIds.contains("galacticraft:part_schematic_tank"));
            assertTrue(schematicIds.contains("galacticraft:part_schematic_adapter"));
            assertTrue(schematicIds.contains("galacticraft:part_schematic_payload"));
            assertTrue(schematicIds.contains("galacticraft:part_schematic_utility"));

            assertFalse(schematicIds.contains("galacticraft:basic_rocket_cone_schematic"));
            assertFalse(schematicIds.contains("galacticraft:tier_2_rocket_schematic"));
            assertFalse(schematicIds.contains("galacticraft:moon_buggy_schematic"));
        }
    }
}
