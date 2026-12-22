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
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.data.EmiDefaultRecipeProvider;
import dev.galacticraft.mod.recipe.EmergencyKitRecipe;
import dev.galacticraft.mod.recipe.RcsRefillRecipe;
import dev.galacticraft.mod.tag.GCItemTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.ItemLike;

import java.util.concurrent.CompletableFuture;

/**
 * Intermediate crafting materials and food recipes.
 */
public class GCMiscRecipeProvider extends FabricRecipeProvider {
    public GCMiscRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    public void buildRecipes(RecipeOutput output) {
        // Gear
        // Specialized Aerospace Vehicle Benches (Immersive Vehicles style)
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.CHASSIS_BENCH)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('W', GCItems.BASIC_WAFER)
                .define('C', Items.CRAFTING_TABLE)
                .pattern("AAA")
                .pattern("WCW")
                .pattern("S S")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.ELECTRIC_MOTOR_BENCH)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('C', Items.COPPER_INGOT)
                .define('B', GCItems.BATTERY)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('R', Items.REDSTONE_BLOCK)
                .pattern("CWC")
                .pattern("SBS")
                .pattern("SRS")
                .unlockedBy(getHasName(GCItems.BATTERY), has(GCItems.BATTERY))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.WHEEL_LOCOMOTION_BENCH)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('I', GCItems.COMPRESSED_IRON)
                .define('P', Items.PISTON)
                .define('W', GCItems.BASIC_WAFER)
                .define('C', Items.COAL_BLOCK)
                .pattern("PWS")
                .pattern("ICI")
                .pattern("S S")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.VEHICLE_ACCESSORIES_BENCH)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('G', ConventionalItemTags.GLASS_PANES_COLORLESS)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('R', Items.REDSTONE)
                .define('L', Items.LEATHER)
                .pattern("GGG")
                .pattern("AWA")
                .pattern("RLR")
                .unlockedBy(getHasName(GCItems.ADVANCED_WAFER), has(GCItems.ADVANCED_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.VEHICLE_WRENCH)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .pattern(" S ")
                .pattern(" AS")
                .pattern("A  ")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.DRONE_REMOTE_CONTROLLER)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('G', ConventionalItemTags.GLASS_PANES_COLORLESS)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('R', Items.REDSTONE)
                .define('F', GCItems.FREQUENCY_MODULE)
                .pattern("A A")
                .pattern("FGF")
                .pattern("RWR")
                .unlockedBy(getHasName(GCItems.FREQUENCY_MODULE), has(GCItems.FREQUENCY_MODULE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.VEHICLE_PART_FABRICATOR)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('B', GCBlocks.CHASSIS_BENCH)
                .pattern("TWT")
                .pattern("DBD")
                .pattern("TWT")
                .unlockedBy(getHasName(GCItems.COMPRESSED_TITANIUM), has(GCItems.COMPRESSED_TITANIUM))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.AI_CORE_MODULE)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('F', GCItems.FREQUENCY_MODULE)
                .define('G', Items.DIAMOND)
                .pattern("DWD")
                .pattern("GFG")
                .pattern("DWD")
                .unlockedBy(getHasName(GCItems.ADVANCED_WAFER), has(GCItems.ADVANCED_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.ASTRO_MINER_BASE)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('C', Items.CHEST)
                .pattern("TWT")
                .pattern("SCS")
                .pattern("TWT")
                .unlockedBy(getHasName(GCItems.COMPRESSED_TITANIUM), has(GCItems.COMPRESSED_TITANIUM))
                .emiDefaultRecipe(true)
                .save(output);
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.OXYGEN_MASK)
                .define('G', ConventionalItemTags.GLASS_PANES_COLORLESS)
                .define('H', Items.IRON_HELMET)
                .pattern("GGG")
                .pattern("GHG")
                .pattern("GGG")
                .unlockedBy(getHasName(Items.GLASS_PANE), has(ConventionalItemTags.GLASS_PANES_COLORLESS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.OXYGEN_GEAR)
                .define('Y', GCItemTags.GLASS_FLUID_PIPES)
                .define('X', GCItems.OXYGEN_CONCENTRATOR)
                .pattern(" Y ")
                .pattern("YXY")
                .pattern("Y Y")
                .unlockedBy(getHasName(GCBlocks.GLASS_FLUID_PIPE), has(GCBlocks.GLASS_FLUID_PIPE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.OXYGEN_CONCENTRATOR)
                .define('Z', GCItems.COMPRESSED_STEEL)
                .define('W', GCItems.COMPRESSED_TIN)
                .define('Y', GCItemTags.TIN_CANISTERS)
                .define('X', GCItems.OXYGEN_VENT)
                .pattern("ZWZ")
                .pattern("WYW")
                .pattern("ZXZ")
                .unlockedBy(getHasName(GCItems.OXYGEN_VENT), has(GCItems.OXYGEN_VENT))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SMALL_OXYGEN_TANK)
                .define('W', Items.LIME_WOOL)
                .define('T', GCItemTags.TIN_CANISTERS)
                .define('C', GCItems.COMPRESSED_TIN)
                .pattern("W")
                .pattern("T")
                .pattern("C")
                .unlockedBy(getHasName(GCItems.TIN_CANISTER), has(GCItemTags.TIN_CANISTERS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.MEDIUM_OXYGEN_TANK)
                .define('W', Items.ORANGE_WOOL)
                .define('T', GCItemTags.TIN_CANISTERS)
                .define('C', GCItems.COMPRESSED_METEORIC_IRON)
                .pattern("WW")
                .pattern("TT")
                .pattern("CC")
                .unlockedBy(getHasName(GCItems.COMPRESSED_METEORIC_IRON), has(GCItems.COMPRESSED_METEORIC_IRON))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.LARGE_OXYGEN_TANK)
                .define('W', Items.RED_WOOL)
                .define('T', GCItemTags.TIN_CANISTERS)
                .define('C', GCItems.COMPRESSED_DESH)
                .pattern("WWW")
                .pattern("TTT")
                .pattern("CCC")
                .unlockedBy(getHasName(GCItems.COMPRESSED_DESH), has(GCItems.COMPRESSED_DESH))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PARACHUTE)
                .define('S', ConventionalItemTags.STRINGS)
                .define('C', GCItems.CANVAS)
                .pattern("CCC")
                .pattern("S S")
                .pattern(" S ")
                .unlockedBy(getHasName(GCItems.CANVAS), has(GCItems.CANVAS))
                .emiDefaultRecipe(true)
                .save(output);
        GCRecipeHelper.dyeColoring(output, RecipeCategory.MISC, GCItems.PARACHUTE, GCItems.DYED_PARACHUTES, true);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.FREQUENCY_MODULE)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('I', GCItems.COMPRESSED_IRON)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .define('P', Items.REPEATER)
                .define('W', GCItems.BASIC_WAFER)
                .pattern(" A ")
                .pattern("IPI")
                .pattern("RWR")
                .unlockedBy(getHasName(GCItems.COMPRESSED_ALUMINUM), has(GCItems.COMPRESSED_ALUMINUM))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SHIELD_CONTROLLER)
                .define('L', GCItemTags.LEAD_INGOTS)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('B', GCItems.BEAM_CORE)
                .define('S', GCItemTags.LUNAR_SAPPHIRES)
                .define('A', GCItems.ATOMIC_BATTERY)
                .pattern("LLL")
                .pattern("TBT")
                .pattern("SAS")
                .unlockedBy(getHasName(GCItems.ATOMIC_BATTERY), has(GCItems.ATOMIC_BATTERY))
                .emiDefaultRecipe(true)
                .save(output);

        SpecialRecipeBuilder.special(EmergencyKitRecipe::new).save(output, Constant.Item.EMERGENCY_KIT);
        EmiDefaultRecipeProvider.add(Constant.id("/" + Constant.Recipe.Serializer.EMERGENCY_KIT));
        SpecialRecipeBuilder.special(RcsRefillRecipe::new).save(output, "rcs_refill");


        // Misc crafting materials
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.DESH_STICK, 4)
                .define('D', GCItems.DESH_INGOT)
                .pattern("D")
                .pattern("D")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.CARBON_FRAGMENTS, 3)
                .requires(ItemTags.COALS)
                .unlockedBy("has_coal", has(ItemTags.COALS))
                .save(output);

        GCCookingRecipeBuilder.generic(Ingredient.of(ItemTags.PLANKS), RecipeCategory.MISC, GCItems.CARBON_FRAGMENTS, 0.1f, 200, RecipeSerializer.SMELTING_RECIPE, SmeltingRecipe::new)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output, getSmeltingRecipeName(GCItems.CARBON_FRAGMENTS));

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.CANVAS)
                .define('S', ConventionalItemTags.STRINGS)
                .define('I', ConventionalItemTags.WOODEN_RODS)
                .pattern("SSI")
                .pattern("SSS")
                .pattern("ISS")
                .unlockedBy(getHasName(Items.STRING), has(ConventionalItemTags.STRINGS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.FLUID_MANIPULATOR)
                .define('M', GCItems.COMPRESSED_METEORIC_IRON)
                .define('S', ConventionalItemTags.SLIME_BALLS)
                .define('F', GCItems.OXYGEN_FAN)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern("MFM")
                .pattern("SWS")
                .pattern("MFM")
                .unlockedBy(getHasName(GCItems.METEORIC_IRON_INGOT), has(GCItems.COMPRESSED_METEORIC_IRON))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SENSOR_LENS)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .define('P', ConventionalItemTags.GLASS_PANES)
                .define('S', GCItemTags.LUNAR_SAPPHIRES)
                .define('F', GCItems.COMPRESSED_METEORIC_IRON)
                .pattern("RSR")
                .pattern("PFP")
                .pattern("RSR")
                .unlockedBy(getHasName(GCItems.LUNAR_SAPPHIRE), has(GCItemTags.LUNAR_SAPPHIRES))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SINGLE_SOLAR_MODULE, 2)
                .define('G', ConventionalItemTags.GLASS_BLOCKS)
                .define('S', GCItems.BLUE_SOLAR_WAFER)
                .define('W', GCBlocks.ALUMINUM_WIRE)
                .pattern("GGG")
                .pattern("SSS")
                .pattern("WWW")
                .unlockedBy(getHasName(GCItems.BLUE_SOLAR_WAFER), has(GCItems.BLUE_SOLAR_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.FULL_SOLAR_PANEL)
                .define('M', GCItems.SINGLE_SOLAR_MODULE)
                .define('W', GCBlocks.ALUMINUM_WIRE)
                .pattern("MMM")
                .pattern("WWW")
                .pattern("MMM")
                .unlockedBy(getHasName(GCItems.SINGLE_SOLAR_MODULE), has(GCItems.SINGLE_SOLAR_MODULE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SOLAR_ARRAY_PANEL, 3)
                .define('G', ConventionalItemTags.GLASS_BLOCKS)
                .define('S', GCItems.SOLAR_ARRAY_WAFER)
                .define('W', GCBlocks.ALUMINUM_WIRE)
                .pattern("GGG")
                .pattern("SSS")
                .pattern("WWW")
                .unlockedBy(getHasName(GCItems.SOLAR_ARRAY_WAFER), has(GCItems.SOLAR_ARRAY_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.STEEL_POLE)
                .define('I', GCItems.COMPRESSED_STEEL)
                .pattern("I")
                .pattern("I")
                .pattern("I")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.THERMAL_CLOTH)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .define('W', ItemTags.WOOL)
                .pattern(" W ")
                .pattern("WRW")
                .pattern(" W ")
                .unlockedBy("has_wool", has(ItemTags.WOOL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.BATTERY)
                .define('P', GCItems.COMPRESSED_COPPER)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .define('C', ItemTags.COALS)
                .pattern(" P ")
                .pattern("ARA")
                .pattern("ACA")
                .unlockedBy(getHasName(GCItems.COMPRESSED_ALUMINUM), has(GCItems.COMPRESSED_ALUMINUM))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.RADIOISOTOPE_CORE)
                .define('L', GCItemTags.LEAD_INGOTS)
                .define('C', GCItems.CARBON_FRAGMENTS)
                .define('S', GCItemTags.SOLAR_DUSTS)
                .define('A', GCItemTags.LUNAR_SAPPHIRES)
                .pattern("LCL")
                .pattern("SAS")
                .pattern("LCL")
                .unlockedBy(getHasName(GCItems.LEAD_INGOT), has(GCItemTags.LEAD_INGOTS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.RADIOISOTOPE_CORE, 2)
                .define('L', GCItemTags.LEAD_INGOTS)
                .define('C', GCItems.CARBON_FRAGMENTS)
                .define('U', GCItemTags.URANIUM_INGOTS)
                .define('A', GCItemTags.LUNAR_SAPPHIRES)
                .pattern("LCL")
                .pattern("UAU")
                .pattern("LCL")
                .unlockedBy(getHasName(GCItems.URANIUM_INGOT), has(GCItemTags.URANIUM_INGOTS))
                .save(output, Constant.id("radioisotope_core_from_uranium"));

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.ATOMIC_BATTERY)
                .define('L', GCItems.LEAD_INGOT)
                .define('C', GCItems.RADIOISOTOPE_CORE)
                .pattern("LLL")
                .pattern("LCL")
                .pattern("LLL")
                .unlockedBy(getHasName(GCItems.RADIOISOTOPE_CORE), has(GCItems.RADIOISOTOPE_CORE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.AMBIENT_THERMAL_CONTROLLER)
                .define('B', GCItems.COMPRESSED_BRONZE)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .define('W', GCItems.BASIC_WAFER)
                .define('V', GCItems.OXYGEN_VENT)
                .pattern("RVR")
                .pattern("BSB")
                .pattern("BWB")
                .unlockedBy(getHasName(GCItems.OXYGEN_VENT), has(GCItems.OXYGEN_VENT))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.THERMAL_HEATING_COIL, 2)
                .define('C', GCItems.COMPRESSED_COPPER)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .pattern(" S ")
                .pattern("CRC")
                .pattern(" S ")
                .unlockedBy(getHasName(GCItems.COMPRESSED_COPPER), has(GCItems.COMPRESSED_COPPER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.ACTUATOR_MODULE, 2)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('P', Items.PISTON)
                .define('W', GCItems.BASIC_WAFER)
                .pattern(" A ")
                .pattern("SPW")
                .pattern(" A ")
                .unlockedBy(getHasName(GCItems.BASIC_WAFER), has(GCItems.BASIC_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.AEROSPACE_REPAIR_KIT)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('W', GCItems.STANDARD_WRENCH)
                .define('C', GCItems.COMPRESSED_COPPER)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .pattern("ASA")
                .pattern("CWC")
                .pattern("ARA")
                .unlockedBy(getHasName(GCItems.STANDARD_WRENCH), has(GCItems.STANDARD_WRENCH))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.LEAK_DETECTOR)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('W', GCItems.BASIC_WAFER)
                .define('G', ConventionalItemTags.GLASS_PANES)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .pattern("AGA")
                .pattern("AWA")
                .pattern(" R ")
                .unlockedBy(getHasName(GCItems.BASIC_WAFER), has(GCItems.BASIC_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TOOLS, GCItems.EMERGENCY_SEALANT, 4)
                .define('T', GCItems.TIN_CANISTER)
                .define('S', Items.SLIME_BALL)
                .define('R', GCItemTags.SILICONS)
                .pattern(" R ")
                .pattern("STS")
                .pattern(" R ")
                .unlockedBy(getHasName(GCItems.TIN_CANISTER), has(GCItems.TIN_CANISTER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.REDSTONE, GCBlocks.PRESSURE_GAUGE)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('G', ConventionalItemTags.GLASS_PANES)
                .define('C', Items.COMPARATOR)
                .define('V', GCItems.OXYGEN_VENT)
                .pattern("AGA")
                .pattern("ACA")
                .pattern("AVA")
                .unlockedBy(getHasName(GCItems.OXYGEN_VENT), has(GCItems.OXYGEN_VENT))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.REDSTONE, GCBlocks.KLAXON_ALARM)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('R', Items.REDSTONE_LAMP)
                .define('N', Items.NOTE_BLOCK)
                .define('W', GCItems.BASIC_WAFER)
                .pattern("ARA")
                .pattern("ANA")
                .pattern("AWA")
                .unlockedBy(getHasName(GCItems.BASIC_WAFER), has(GCItems.BASIC_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.EM_SHIELDING_UPGRADE)
                .define('L', GCItems.LEAD_INGOT)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('C', Items.COPPER_INGOT)
                .pattern("LCL")
                .pattern("TWT")
                .pattern("LCL")
                .unlockedBy(getHasName(GCItems.ADVANCED_WAFER), has(GCItems.ADVANCED_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.BUILDING_BLOCKS, GCBlocks.BULKHEAD_DOOR)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('G', GCBlocks.VACUUM_GLASS)
                .define('W', GCItems.BASIC_WAFER)
                .pattern("SGS")
                .pattern("SWS")
                .pattern("SAS")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.ATMOSPHERIC_VALVE)
                .define('D', GCItems.DESH_INGOT)
                .define('V', GCItems.OXYGEN_VENT)
                .pattern("DVD")
                .pattern(" D ")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.ISOTHERMAL_FABRIC)
                .define('D', GCItems.DESH_INGOT)
                .define('T', GCItems.THERMAL_CLOTH)
                .pattern("TDT")
                .unlockedBy(getHasName(GCItems.DESH_INGOT), has(GCItems.DESH_INGOT))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.TIN_CANISTER, 2)
                .define('X', GCItemTags.TIN_INGOTS)
                .pattern("X X")
                .pattern("X X")
                .pattern("XXX")
                .unlockedBy(getHasName(GCItems.TIN_INGOT), has(GCItemTags.TIN_INGOTS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.COPPER_CANISTER, 2)
                .define('X', ConventionalItemTags.COPPER_INGOTS)
                .pattern("X X")
                .pattern("X X")
                .pattern("XXX")
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(ConventionalItemTags.COPPER_INGOTS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.EMPTY_CAN, 2)
                .define('X', GCItemTags.ALUMINUM_INGOTS)
                .pattern("X X")
                .pattern("X X")
                .pattern("XXX")
                .unlockedBy(getHasName(GCItems.ALUMINUM_INGOT), has(GCItemTags.ALUMINUM_INGOTS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TRANSPORTATION, GCBlocks.ROCKET_LAUNCH_PAD, 9)
                .define('C', GCItems.COMPRESSED_IRON)
                .define('I', ConventionalItemTags.STORAGE_BLOCKS_IRON)
                .pattern("CCC")
                .pattern("III")
                .unlockedBy(getHasName(Items.IRON_BLOCK), has(ConventionalItemTags.STORAGE_BLOCKS_IRON))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.SUPERCONDUCTING_COIL)
                .define('N', GCItemTags.NIOBIUM_INGOTS)
                .define('W', GCBlocks.HEAVY_ALUMINUM_WIRE)
                .define('T', GCItemTags.TIN_INGOTS)
                .pattern("NNN")
                .pattern("WWW")
                .pattern("TTT")
                .unlockedBy(getHasName(GCItems.NIOBIUM_INGOT), has(GCItemTags.NIOBIUM_INGOTS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TRANSPORTATION, GCBlocks.SHORT_RANGE_TELEPAD)
                .define('W', GCItems.BEAM_CORE)
                .define('X', GCItems.COMPRESSED_TITANIUM)
                .define('C', GCItems.SUPERCONDUCTING_COIL)
                .define('Z', ConventionalItemTags.ENDER_PEARLS)
                .pattern("XWX")
                .pattern("ZCZ")
                .pattern("XXX")
                .unlockedBy(getHasName(GCItems.SUPERCONDUCTING_COIL), has(GCItems.SUPERCONDUCTING_COIL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.TRANSPORTATION, GCBlocks.PLAYER_TRANSPORT_TUBE, 4)
                .define('G', GCBlocks.CLEAR_VACUUM_GLASS)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('F', GCItems.OXYGEN_FAN)
                .pattern("GAG")
                .pattern("GFG")
                .pattern("GAG")
                .unlockedBy(getHasName(GCBlocks.CLEAR_VACUUM_GLASS), has(GCBlocks.CLEAR_VACUUM_GLASS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.OXYGEN_FAN)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('W', GCItems.BASIC_WAFER)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .pattern("S S")
                .pattern(" W ")
                .pattern("SRS")
                .unlockedBy(getHasName(GCItems.BASIC_WAFER), has(GCItems.BASIC_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.OXYGEN_VENT)
                .define('T', GCItems.COMPRESSED_TIN)
                .define('S', GCItems.COMPRESSED_STEEL)
                .pattern("TT")
                .pattern("TS")
                .unlockedBy(getHasName(GCItems.COMPRESSED_TIN), has(GCItems.COMPRESSED_TIN))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.BEAM_CORE)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .define('I', GCItems.COMPRESSED_IRON)
                .define('G', ConventionalItemTags.GLASS_PANES)
                .pattern("RIR")
                .pattern("IGI")
                .pattern("RIR")
                .unlockedBy(getHasName(GCItems.COMPRESSED_IRON), has(GCItems.COMPRESSED_IRON))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.BEAM_CORE, 2)
                .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                .define('I', GCItems.COMPRESSED_IRON)
                .define('S', GCItemTags.LUNAR_SAPPHIRES)
                .pattern("RIR")
                .pattern("ISI")
                .pattern("RIR")
                .unlockedBy(getHasName(GCItems.LUNAR_SAPPHIRE), has(GCItemTags.LUNAR_SAPPHIRES))
                .save(output, Constant.id("beam_core_sapphire"));

        // Food
        cookingRecipes(output, GCItems.GROUND_BEEF, GCItems.BEEF_PATTY, 0.35F, 100, true);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.FOOD, GCItems.CHEESE_CRACKER)
                .requires(GCItems.CRACKER)
                .requires(GCItems.MOON_CHEESE_SLICE)
                .unlockedBy(getHasName(GCItems.CRACKER), has(GCItems.CRACKER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.FOOD, GCItems.BURGER_BUN, 2)
                .requires(ConventionalItemTags.WHEAT_CROPS)
                .requires(ConventionalItemTags.WHEAT_CROPS)
                .requires(ConventionalItemTags.EGGS)
                .requires(ConventionalItemTags.MILK_BUCKETS)
                .requires(GCItemTags.BURGER_BUN_SEEDS)
                .unlockedBy(getHasName(Items.EGG), has(ConventionalItemTags.EGGS))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.FOOD, GCItems.GROUND_BEEF, 2)
                .requires(Items.BEEF)
                .unlockedBy(getHasName(Items.BEEF), has(Items.BEEF))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.FOOD, GCItems.CHEESEBURGER)
                .requires(GCItems.MOON_CHEESE_SLICE)
                .requires(GCItems.BEEF_PATTY)
                .requires(GCItems.BURGER_BUN)
                .unlockedBy(getHasName(GCItems.GROUND_BEEF), has(GCItems.GROUND_BEEF))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.FOOD, GCItems.MOON_CHEESE_SLICE, 6)
                .requires(GCBlocks.MOON_CHEESE_WHEEL)
                .unlockedBy(getHasName(GCBlocks.MOON_CHEESE_WHEEL), has(GCBlocks.MOON_CHEESE_WHEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.FOOD, GCBlocks.MOON_CHEESE_WHEEL)
                .define('C', GCItems.MOON_CHEESE_CURD)
                .define('M', ConventionalItemTags.MILK_BUCKETS)
                .pattern("CCC")
                .pattern("CMC")
                .pattern("CCC")
                .unlockedBy(getHasName(GCItems.MOON_CHEESE_CURD), has(GCItems.MOON_CHEESE_CURD))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.FOOD, GCBlocks.MOON_CHEESE_LOG)
                .define('C', GCItems.MOON_CHEESE_WHEEL)
                .pattern("C")
                .pattern("C")
                .unlockedBy(getHasName(GCItems.MOON_CHEESE_WHEEL), has(GCItems.MOON_CHEESE_WHEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.PARACHEST)
                .requires(ConventionalItemTags.CHESTS)
                .requires(GCItemTags.PARACHUTES)
                .unlockedBy("has_parachute", has(GCItemTags.PARACHUTES))
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.AEROSPACE_MANUAL)
                .requires(Items.BOOK)
                .requires(GCItems.RAW_NIOBIUM)
                .unlockedBy(getHasName(Items.BOOK), has(Items.BOOK))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapelessRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.AEROSPACE_MANUAL)
                .requires(Items.BOOK)
                .requires(GCItemTags.ALUMINUM_INGOTS)
                .unlockedBy(getHasName(GCItems.ALUMINUM_INGOT), has(GCItemTags.ALUMINUM_INGOTS))
                .save(output, Constant.id("aerospace_manual_from_aluminum"));
    }

    @Override
    public String getName() {
        return "Misc Recipes";
    }

    private static void cookingRecipes(RecipeOutput output, ItemLike input, ItemLike result, float experience, int cookingTime, boolean emiDefaultRecipe) {
        Ingredient ingredient = Ingredient.of(input);
        String hasName = getHasName(input);
        var criterion = has(input);
        String itemName = getItemName(result);

        GCCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, result, experience, cookingTime * 2)
                .unlockedBy(hasName, criterion)
                .emiDefaultRecipe(emiDefaultRecipe)
                .save(output, itemName + "_from_smelting");
        GCCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, result, experience, cookingTime)
                .unlockedBy(hasName, criterion)
                .save(output, itemName + "_from_smoking");
        GCCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, result, experience, cookingTime * 6)
                .unlockedBy(hasName, criterion)
                .save(output, itemName + "_from_campfire_cooking");
    }
}
