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

import dev.galacticraft.mod.api.data.recipe.GCShapedRecipeBuilder;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public class GCRocketRecipes extends FabricRecipeProvider {
    public GCRocketRecipes(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    public void buildRecipes(RecipeOutput output) {
        GCShapedRecipeBuilder.crafting(RecipeCategory.DECORATIONS, GCBlocks.ROCKET_WORKBENCH)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('C', ConventionalItemTags.PLAYER_WORKSTATIONS_CRAFTING_TABLES)
                .define('L', Items.LEVER)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('R', Items.REDSTONE_TORCH)
                .pattern("SCS")
                .pattern("LWL")
                .pattern("SRS")
                .unlockedBy(getHasName(GCItems.ADVANCED_WAFER), has(GCItems.ADVANCED_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        // Modular Platform Blocks
        GCShapedRecipeBuilder.crafting(RecipeCategory.BUILDING_BLOCKS, GCBlocks.REINFORCED_LAUNCH_PAD, 4)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('F', GCItems.COMPRESSED_FERRONIOBIUM)
                .define('I', GCItems.COMPRESSED_IRON)
                .pattern("PPP")
                .pattern("FFF")
                .pattern("III")
                .unlockedBy(getHasName(GCItems.COMPRESSED_FERRONIOBIUM), has(GCItems.COMPRESSED_FERRONIOBIUM))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.BUILDING_BLOCKS, GCBlocks.GANTRY_TRUSS, 6)
                .define('F', GCItems.COMPRESSED_FERRONIOBIUM)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .pattern("F F")
                .pattern(" A ")
                .pattern("F F")
                .unlockedBy(getHasName(GCItems.COMPRESSED_FERRONIOBIUM), has(GCItems.COMPRESSED_FERRONIOBIUM))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.BUILDING_BLOCKS, GCBlocks.GANTRY_CRANE_RAIL, 4)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .pattern("SSS")
                .pattern("PAP")
                .pattern("SSS")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.PLATFORM_UPGRADE_SOCKET)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('W', GCItems.BASIC_WAFER)
                .define('I', Items.IRON_BLOCK)
                .pattern("SAS")
                .pattern("PWP")
                .pattern("SIS")
                .unlockedBy(getHasName(GCItems.BASIC_WAFER), has(GCItems.BASIC_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCBlocks.HANGAR_TERMINAL)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('G', GCBlocks.VACUUM_GLASS)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('R', Items.REDSTONE_BLOCK)
                .pattern("SGS")
                .pattern("PWP")
                .pattern("SRS")
                .unlockedBy(getHasName(GCItems.ADVANCED_WAFER), has(GCItems.ADVANCED_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        // Modular Part Category Schematics
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PART_SCHEMATIC_COMMAND)
                .define('P', Items.PAPER)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern("PAP")
                .pattern("AWA")
                .pattern("PAP")
                .unlockedBy(getHasName(GCItems.ADVANCED_WAFER), has(GCItems.ADVANCED_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PART_SCHEMATIC_ENGINE)
                .define('P', Items.PAPER)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('C', GCItems.COMPRESSED_COPPER)
                .pattern("PSP")
                .pattern("SCS")
                .pattern("PSP")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PART_SCHEMATIC_TANK)
                .define('P', Items.PAPER)
                .define('T', GCItems.COMPRESSED_TIN)
                .define('C', GCItems.TIN_CANISTER)
                .pattern("PTP")
                .pattern("TCT")
                .pattern("PTP")
                .unlockedBy(getHasName(GCItems.TIN_CANISTER), has(GCItems.TIN_CANISTER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PART_SCHEMATIC_ADAPTER)
                .define('P', Items.PAPER)
                .define('I', GCItems.COMPRESSED_IRON)
                .define('S', GCItems.COMPRESSED_STEEL)
                .pattern("PIP")
                .pattern("ISI")
                .pattern("PIP")
                .unlockedBy(getHasName(GCItems.COMPRESSED_STEEL), has(GCItems.COMPRESSED_STEEL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PART_SCHEMATIC_PAYLOAD)
                .define('P', Items.PAPER)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('C', ConventionalItemTags.WOODEN_CHESTS)
                .pattern("PAP")
                .pattern("ACA")
                .pattern("PAP")
                .unlockedBy(getHasName(GCItems.COMPRESSED_ALUMINUM), has(GCItems.COMPRESSED_ALUMINUM))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PART_SCHEMATIC_UTILITY)
                .define('P', Items.PAPER)
                .define('I', GCItems.COMPRESSED_IRON)
                .define('W', GCItems.BASIC_WAFER)
                .pattern("PIP")
                .pattern("IWI")
                .pattern("PIP")
                .unlockedBy(getHasName(GCItems.BASIC_WAFER), has(GCItems.BASIC_WAFER))
                .emiDefaultRecipe(true)
                .save(output);

        // Era 4 survival route for Astro Miner Schematic (also obtainable from Venus Crashed Probes)
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.ASTRO_MINER_SCHEMATIC)
                .define('P', Items.PAPER)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('B', GCItems.BEAM_CORE)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern("PTP")
                .pattern("BWB")
                .pattern("PTP")
                .unlockedBy(getHasName(GCItems.BEAM_CORE), has(GCItems.BEAM_CORE))
                .emiDefaultRecipe(true)
                .save(output);
    }

    @Override
    public @NotNull String getName() {
        return "Rocket Recipes";
    }
}
