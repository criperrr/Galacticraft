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

package dev.galacticraft.mod.data.recipes;

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.data.recipe.GCCookingRecipeBuilder;
import dev.galacticraft.mod.api.data.recipe.GCShapedRecipeBuilder;
import dev.galacticraft.mod.api.data.recipe.GCShapelessRecipeBuilder;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.data.EmiDefaultRecipeProvider;
import dev.galacticraft.mod.tag.GCItemTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.concurrent.CompletableFuture;

/**
 * Armor, tools, and other gear recipes
 */
public class GCGearRecipeProvider extends FabricRecipeProvider {
    public GCGearRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    public void buildRecipes(RecipeOutput output) {
        // Dual-Line Space Suits (2 IVA + 4 EVA)
        addSuitSetRecipes(output,
                GCItems.IVA_FLIGHT_HELMET, GCItems.IVA_FLIGHT_CHESTPLATE, GCItems.IVA_FLIGHT_LEGGINGS, GCItems.IVA_FLIGHT_BOOTS,
                GCItems.CANVAS, GCItems.COMPRESSED_ALUMINUM, GCItems.BASIC_WAFER, Items.GLASS_PANE);
        addSuitSetRecipes(output,
                GCItems.IVA_ATMOS_HELMET, GCItems.IVA_ATMOS_CHESTPLATE, GCItems.IVA_ATMOS_LEGGINGS, GCItems.IVA_ATMOS_BOOTS,
                GCItems.THERMAL_CLOTH, GCItems.COMPRESSED_STEEL, GCItems.ADVANCED_WAFER, Items.ORANGE_STAINED_GLASS_PANE);
        addSuitSetRecipes(output,
                GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE, GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS,
                GCItems.TIER_1_HEAVY_DUTY_PLATE, GCItems.COMPRESSED_ALUMINUM, GCItems.OXYGEN_VENT, Items.TINTED_GLASS);
        addSuitSetRecipes(output,
                GCItems.CRYO_THERMAL_HELMET, GCItems.CRYO_THERMAL_CHESTPLATE, GCItems.CRYO_THERMAL_LEGGINGS, GCItems.CRYO_THERMAL_BOOTS,
                GCItems.DESH_INGOT, GCItems.THERMAL_CLOTH, GCItems.ADVANCED_WAFER, Items.GOLD_INGOT);
        addSuitSetRecipes(output,
                GCItems.HYPERBARIC_HAZARD_HELMET, GCItems.HYPERBARIC_HAZARD_CHESTPLATE, GCItems.HYPERBARIC_HAZARD_LEGGINGS, GCItems.HYPERBARIC_HAZARD_BOOTS,
                GCItems.COMPRESSED_TITANIUM, GCItems.ISOTHERMAL_FABRIC, GCItems.ABLATIVE_HEAT_TILE, GCItems.LEAD_INGOT);
        addSuitSetRecipes(output,
                GCItems.MK4_DEEP_SPACE_HELMET, GCItems.MK4_DEEP_SPACE_CHESTPLATE, GCItems.MK4_DEEP_SPACE_LEGGINGS, GCItems.MK4_DEEP_SPACE_BOOTS,
                GCItems.CARBON_FIBER_PLATE, GCItems.COMPRESSED_TITANIUM, GCItems.SUPERCONDUCTING_COIL, GCItems.COMPRESSED_PALLADIUM);

        // Space Suit Upgrade Modules (Gear Inventory slots 8..11)
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PRESSURE_SEAL_MK1)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('V', GCItems.ATMOSPHERIC_VALVE)
                .define('W', GCItems.BASIC_WAFER)
                .pattern("AVA")
                .pattern("AWA")
                .pattern("AAA")
                .unlockedBy(getHasName(GCItems.ATMOSPHERIC_VALVE), has(GCItems.ATMOSPHERIC_VALVE))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.EVA_RCS_TANK)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('V', GCItems.ATMOSPHERIC_VALVE)
                .define('T', GCItems.SMALL_OXYGEN_TANK)
                .define('W', GCItems.BASIC_WAFER)
                .pattern("VAV")
                .pattern("TWT")
                .pattern("VAV")
                .unlockedBy(getHasName(GCItems.ATMOSPHERIC_VALVE), has(GCItems.ATMOSPHERIC_VALVE))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.NITROGEN_TANK)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('V', GCItems.ATMOSPHERIC_VALVE)
                .pattern(" V ")
                .pattern("ASA")
                .pattern("ASA")
                .unlockedBy(getHasName(GCItems.ATMOSPHERIC_VALVE), has(GCItems.ATMOSPHERIC_VALVE))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PRESSURE_SEAL_MK2)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('M', GCItems.PRESSURE_SEAL_MK1)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern("TWT")
                .pattern("TMT")
                .pattern("TTT")
                .unlockedBy(getHasName(GCItems.COMPRESSED_TITANIUM), has(GCItems.COMPRESSED_TITANIUM))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.THERMAL_REGULATOR_MK1)
                .define('C', GCItems.THERMAL_CLOTH)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('W', GCItems.BASIC_WAFER)
                .pattern("CSC")
                .pattern("CWC")
                .pattern("CSC")
                .unlockedBy(getHasName(GCItems.THERMAL_CLOTH), has(GCItems.THERMAL_CLOTH))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.THERMAL_REGULATOR_MK2)
                .define('I', GCItems.ISOTHERMAL_FABRIC)
                .define('M', GCItems.THERMAL_REGULATOR_MK1)
                .define('T', GCItems.AMBIENT_THERMAL_CONTROLLER)
                .pattern("ITI")
                .pattern("IMI")
                .pattern("III")
                .unlockedBy(getHasName(GCItems.ISOTHERMAL_FABRIC), has(GCItems.ISOTHERMAL_FABRIC))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.CRYO_HEATER_MODULE)
                .define('C', GCItems.THERMAL_CLOTH)
                .define('B', GCItems.BATTERY)
                .define('D', GCItems.COMPRESSED_DESH)
                .pattern("DCD")
                .pattern("CBC")
                .pattern("DCD")
                .unlockedBy(getHasName(GCItems.THERMAL_CLOTH), has(GCItems.THERMAL_CLOTH))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.RADIATION_SHIELD_MK1)
                .define('L', GCItems.LEAD_INGOT)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('W', GCItems.BASIC_WAFER)
                .pattern("LSL")
                .pattern("LWL")
                .pattern("LSL")
                .unlockedBy(getHasName(GCItems.LEAD_INGOT), has(GCItems.LEAD_INGOT))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.RADIATION_SHIELD_MK2)
                .define('L', GCItems.LEAD_INGOT)
                .define('M', GCItems.RADIATION_SHIELD_MK1)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .pattern("TLT")
                .pattern("LML")
                .pattern("TLT")
                .unlockedBy(getHasName(GCItems.COMPRESSED_TITANIUM), has(GCItems.COMPRESSED_TITANIUM))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.ACID_NEUTRALIZER_MODULE)
                .define('I', GCItems.ISOTHERMAL_FABRIC)
                .define('A', GCItems.ABLATIVE_HEAT_TILE)
                .define('V', GCItems.ATMOSPHERIC_VALVE)
                .pattern("AIA")
                .pattern("IVI")
                .pattern("AIA")
                .unlockedBy(getHasName(GCItems.ISOTHERMAL_FABRIC), has(GCItems.ISOTHERMAL_FABRIC))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SUIT_CAPACITOR_MODULE)
                .define('B', GCItems.BATTERY)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .pattern("AWA")
                .pattern("ABA")
                .pattern("AWA")
                .unlockedBy(getHasName(GCItems.ADVANCED_WAFER), has(GCItems.ADVANCED_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        // Anti-Radiation Medical Consumables
        GCShapelessRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.ANTI_RADIATION_PILL, 4)
                .requires(Items.KELP)
                .requires(Items.SUGAR)
                .requires(GCItems.SILICON)
                .unlockedBy(getHasName(GCItems.SILICON), has(GCItems.SILICON))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.RAD_AWAY_INJECTOR)
                .define('P', GCItems.ANTI_RADIATION_PILL)
                .define('G', Items.GOLDEN_APPLE)
                .define('C', GCItems.TIN_CANISTER)
                .pattern(" C ")
                .pattern("PGP")
                .pattern(" P ")
                .unlockedBy(getHasName(GCItems.ANTI_RADIATION_PILL), has(GCItems.ANTI_RADIATION_PILL))
                .emiDefaultRecipe(true)
                .save(output);

        // Optional Legacy Recycling Recipes (world-safe salvage for pre-Phase 2 armors and paddings)
        addRecycleRecipe(output, GCItems.HEAVY_DUTY_HELMET, GCItems.TIER_1_HEAVY_DUTY_PLATE, 3, "recycle_heavy_duty_helmet");
        addRecycleRecipe(output, GCItems.HEAVY_DUTY_CHESTPLATE, GCItems.TIER_1_HEAVY_DUTY_PLATE, 5, "recycle_heavy_duty_chestplate");
        addRecycleRecipe(output, GCItems.HEAVY_DUTY_LEGGINGS, GCItems.TIER_1_HEAVY_DUTY_PLATE, 4, "recycle_heavy_duty_leggings");
        addRecycleRecipe(output, GCItems.HEAVY_DUTY_BOOTS, GCItems.TIER_1_HEAVY_DUTY_PLATE, 2, "recycle_heavy_duty_boots");
        addRecycleRecipe(output, GCItems.DESH_HELMET, GCItems.DESH_INGOT, 3, "recycle_desh_helmet");
        addRecycleRecipe(output, GCItems.DESH_CHESTPLATE, GCItems.DESH_INGOT, 5, "recycle_desh_chestplate");
        addRecycleRecipe(output, GCItems.DESH_LEGGINGS, GCItems.DESH_INGOT, 4, "recycle_desh_leggings");
        addRecycleRecipe(output, GCItems.DESH_BOOTS, GCItems.DESH_INGOT, 2, "recycle_desh_boots");
        addRecycleRecipe(output, GCItems.TITANIUM_HELMET, GCItems.COMPRESSED_TITANIUM, 2, "recycle_titanium_helmet");
        addRecycleRecipe(output, GCItems.TITANIUM_CHESTPLATE, GCItems.COMPRESSED_TITANIUM, 3, "recycle_titanium_chestplate");
        addRecycleRecipe(output, GCItems.TITANIUM_LEGGINGS, GCItems.COMPRESSED_TITANIUM, 2, "recycle_titanium_leggings");
        addRecycleRecipe(output, GCItems.TITANIUM_BOOTS, GCItems.COMPRESSED_TITANIUM, 1, "recycle_titanium_boots");
        addRecycleRecipe(output, GCItems.THERMAL_PADDING_HELMET, GCItems.THERMAL_CLOTH, 3, "recycle_thermal_padding_helmet");
        addRecycleRecipe(output, GCItems.THERMAL_PADDING_CHESTPIECE, GCItems.THERMAL_CLOTH, 4, "recycle_thermal_padding_chestpiece");
        addRecycleRecipe(output, GCItems.THERMAL_PADDING_LEGGINGS, GCItems.THERMAL_CLOTH, 3, "recycle_thermal_padding_leggings");
        addRecycleRecipe(output, GCItems.THERMAL_PADDING_BOOTS, GCItems.THERMAL_CLOTH, 2, "recycle_thermal_padding_boots");
        addRecycleRecipe(output, GCItems.ISOTHERMAL_PADDING_HELMET, GCItems.ISOTHERMAL_FABRIC, 3, "recycle_isothermal_padding_helmet");
        addRecycleRecipe(output, GCItems.ISOTHERMAL_PADDING_CHESTPIECE, GCItems.ISOTHERMAL_FABRIC, 4, "recycle_isothermal_padding_chestpiece");
        addRecycleRecipe(output, GCItems.ISOTHERMAL_PADDING_LEGGINGS, GCItems.ISOTHERMAL_FABRIC, 3, "recycle_isothermal_padding_leggings");
        addRecycleRecipe(output, GCItems.ISOTHERMAL_PADDING_BOOTS, GCItems.ISOTHERMAL_FABRIC, 2, "recycle_isothermal_padding_boots");

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SENSOR_GLASSES)
                .define('D', ConventionalItemTags.DIAMOND_GEMS)
                .define('S', ConventionalItemTags.STRINGS)
                .define('L', GCItems.SENSOR_LENS)
                .define('M', GCItems.METEORIC_IRON_INGOT)
                .pattern("SDS")
                .pattern("S S")
                .pattern("LML")
                .unlockedBy(getHasName(GCItems.SENSOR_LENS), has(GCItems.SENSOR_LENS))
                .emiDefaultRecipe(true)
                .save(output);

        // Heavy-Duty Tools
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.HEAVY_DUTY_SHOVEL)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('S', ConventionalItemTags.WOODEN_RODS)
                .pattern("P")
                .pattern("S")
                .pattern("S")
                .unlockedBy(getHasName(GCItems.TIER_1_HEAVY_DUTY_PLATE), has(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.HEAVY_DUTY_PICKAXE)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('S', ConventionalItemTags.WOODEN_RODS)
                .pattern("PPP")
                .pattern(" S ")
                .pattern(" S ")
                .unlockedBy(getHasName(GCItems.TIER_1_HEAVY_DUTY_PLATE), has(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.HEAVY_DUTY_AXE)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('S', ConventionalItemTags.WOODEN_RODS)
                .pattern("PP")
                .pattern("PS")
                .pattern(" S")
                .unlockedBy(getHasName(GCItems.TIER_1_HEAVY_DUTY_PLATE), has(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.HEAVY_DUTY_HOE)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('S', ConventionalItemTags.WOODEN_RODS)
                .pattern("PP")
                .pattern(" S")
                .pattern(" S")
                .unlockedBy(getHasName(GCItems.TIER_1_HEAVY_DUTY_PLATE), has(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.COMBAT, GCItems.HEAVY_DUTY_SWORD)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('S', ConventionalItemTags.WOODEN_RODS)
                .pattern("P")
                .pattern("P")
                .pattern("S")
                .unlockedBy(getHasName(GCItems.TIER_1_HEAVY_DUTY_PLATE), has(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                .emiDefaultRecipe(true)
                .save(output);

        // Desh Tools
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.DESH_SHOVEL)
                .define('D', GCItems.DESH_INGOT)
                .define('S', GCItems.DESH_STICK)
                .pattern("D")
                .pattern("S")
                .pattern("S")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.DESH_PICKAXE)
                .define('D', GCItems.DESH_INGOT)
                .define('S', GCItems.DESH_STICK)
                .pattern("DDD")
                .pattern(" S ")
                .pattern(" S ")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.DESH_AXE)
                .define('D', GCItems.DESH_INGOT)
                .define('S', GCItems.DESH_STICK)
                .pattern("DD")
                .pattern("DS")
                .pattern(" S")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.DESH_HOE)
                .define('D', GCItems.DESH_INGOT)
                .define('S', GCItems.DESH_STICK)
                .pattern("DD")
                .pattern(" S")
                .pattern(" S")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.COMBAT, GCItems.DESH_SWORD)
                .define('D', GCItems.DESH_INGOT)
                .define('S', GCItems.DESH_STICK)
                .pattern("D")
                .pattern("D")
                .pattern("S")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);

        // Smithing Recipes (Tools only; legacy armor sets retired in favor of 3D Space Suits)
        titaniumSmithing(output, RecipeCategory.COMBAT, GCItems.DESH_SWORD, GCItems.TITANIUM_SWORD);
        titaniumSmithing(output, RecipeCategory.TOOLS, GCItems.DESH_AXE, GCItems.TITANIUM_AXE);
        titaniumSmithing(output, RecipeCategory.TOOLS, GCItems.DESH_PICKAXE, GCItems.TITANIUM_PICKAXE);
        titaniumSmithing(output, RecipeCategory.TOOLS, GCItems.DESH_HOE, GCItems.TITANIUM_HOE);
        titaniumSmithing(output, RecipeCategory.TOOLS, GCItems.DESH_SHOVEL, GCItems.TITANIUM_SHOVEL);

        // Initial Era 3 survival synthesis route (supplementing Crashed Probe salvage & duplication)
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE, 1)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('A', GCItemTags.ASTEROID_ROCKS)
                .pattern("TDT")
                .pattern("AWA")
                .pattern("TDT")
                .unlockedBy(getHasName(GCItems.COMPRESSED_TITANIUM), has(GCItems.COMPRESSED_TITANIUM))
                .emiDefaultRecipe(true)
                .save(output, Constant.id("titanium_upgrade_smithing_template_synthesis"));

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE, 2)
                .define('D', ConventionalItemTags.DIAMOND_GEMS)
                .define('T', GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE)
                .define('A', GCItemTags.ASTEROID_ROCKS)
                .pattern("DTD")
                .pattern("DAD")
                .pattern("DDD")
                .unlockedBy(getHasName(GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE), has(GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE))
                .save(output);

        // Other Items
        GCShapelessRecipeBuilder.crafting(RecipeCategory.COMBAT, GCItems.THROWABLE_METEOR_CHUNK, 3)
                .requires(GCItems.RAW_METEORIC_IRON)
                .unlockedBy(getHasName(GCItems.RAW_METEORIC_IRON), has(GCItems.RAW_METEORIC_IRON))
                .emiDefaultRecipe(true)
                .save(output);

        oreSmeltingAndBlasting(output, RecipeCategory.COMBAT, GCItems.THROWABLE_METEOR_CHUNK, GCItems.HOT_THROWABLE_METEOR_CHUNK, 0.1F, 100, true);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.STANDARD_WRENCH)
                .define('B', GCItems.COMPRESSED_BRONZE)
                .define('S', GCItems.COMPRESSED_STEEL)
                .pattern("  S")
                .pattern(" B ")
                .pattern("B  ")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.GRAPPLE_HOOK)
                .define('X', ConventionalItemTags.IRON_INGOTS)
                .define('Z', ConventionalItemTags.STRINGS)
                .pattern("  Z")
                .pattern("XZ ")
                .pattern("XX ")
                .unlockedBy("has_string", has(ConventionalItemTags.STRINGS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.FLUID_CANISTER)
                .define('T', GCItems.COMPRESSED_TIN)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('G', ConventionalItemTags.GLASS_BLOCKS_COLORLESS)
                .define('C', GCItemTags.TIN_CANISTERS)
                .pattern("TST")
                .pattern("TGT")
                .pattern("TCT")
                .unlockedBy(getHasName(GCItems.COMPRESSED_TIN), has(GCItems.COMPRESSED_TIN))
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .unlockedBy(getHasName(GCItems.TIN_CANISTER), has(GCItemTags.TIN_CANISTERS))
                .emiDefaultRecipe(true)
                .save(output);
    }

    private static void addSuitSetRecipes(
            RecipeOutput output,
            Item helmet,
            Item chestplate,
            Item leggings,
            Item boots,
            ItemLike shell,
            ItemLike liner,
            ItemLike core,
            ItemLike visor
    ) {
        GCShapedRecipeBuilder.crafting(RecipeCategory.COMBAT, helmet)
                .define('S', shell)
                .define('V', visor)
                .define('C', core)
                .pattern("SSS")
                .pattern("SVS")
                .pattern(" C ")
                .unlockedBy(getHasName(shell), has(shell))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.COMBAT, chestplate)
                .define('S', shell)
                .define('L', liner)
                .define('C', core)
                .pattern("S S")
                .pattern("LCL")
                .pattern("SLS")
                .unlockedBy(getHasName(shell), has(shell))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.COMBAT, leggings)
                .define('S', shell)
                .define('L', liner)
                .pattern("SLS")
                .pattern("S S")
                .pattern("L L")
                .unlockedBy(getHasName(shell), has(shell))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.COMBAT, boots)
                .define('S', shell)
                .define('L', liner)
                .pattern("L L")
                .pattern("S S")
                .unlockedBy(getHasName(shell), has(shell))
                .emiDefaultRecipe(true)
                .save(output);
    }

    private static void addRecycleRecipe(RecipeOutput output, Item legacyItem, ItemLike material, int count, String id) {
        GCShapelessRecipeBuilder.crafting(RecipeCategory.MISC, material, count)
                .requires(legacyItem)
                .unlockedBy(getHasName(legacyItem), has(legacyItem))
                .save(output, dev.galacticraft.mod.Constant.id(id));
    }

    private static void titaniumSmithing(RecipeOutput output, RecipeCategory category, Item input, Item result) {
        ResourceLocation resourceLocation = RecipeBuilder.getDefaultRecipeId(result).withSuffix("_smithing");

        SmithingTransformRecipeBuilder.smithing(
                        Ingredient.of(GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(input), Ingredient.of(GCItems.COMPRESSED_TITANIUM), category, result
                )
                .unlocks(getHasName(GCItems.COMPRESSED_TITANIUM), has(GCItems.COMPRESSED_TITANIUM))
                .save(output, resourceLocation);

        EmiDefaultRecipeProvider.add(resourceLocation);
    }

    private static void oreSmeltingAndBlasting(RecipeOutput output, RecipeCategory category, ItemLike input, ItemLike result, float experience, int cookingTime, boolean emiDefaultRecipe) {
        Ingredient ingredient = Ingredient.of(input);
        String hasName = getHasName(input);
        var criterion = has(input);

        GCCookingRecipeBuilder.smelting(ingredient, category, result, experience, cookingTime * 2)
                .unlockedBy(hasName, criterion)
                .emiDefaultRecipe(emiDefaultRecipe)
                .save(output, getSmeltingRecipeName(result));
        GCCookingRecipeBuilder.blasting(ingredient, category, result, experience, cookingTime)
                .unlockedBy(hasName, criterion)
                .save(output, getBlastingRecipeName(result));
    }

    @Override
    public String getName() {
        return "Gear Recipes";
    }
}
