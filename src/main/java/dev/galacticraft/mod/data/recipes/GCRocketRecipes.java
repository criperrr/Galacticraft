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

        // Adaptive Platform Upgrades — 6 Families x 3 Tiers (Mk I -> Mk II -> Mk III workbench substitution)
        buildPlatformUpgradeRecipes(output);

        // Aerospace DataPad OS Flight Ops Antenna Modules (Mk I -> Mk II -> Mk III)
        buildDataPadAntennaRecipes(output);

        // Endgame T4 Walkable Campus Lab Construction Kits (vertical_11x11 cardinal bays)
        buildCampusLabKitRecipes(output);
    }

    private static void buildPlatformUpgradeRecipes(RecipeOutput output) {
        // Family 1: Assembly & Welding
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK1)
                .define('G', GCBlocks.GANTRY_CRANE_RAIL)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('W', GCItems.BASIC_WAFER)
                .define('F', GCItems.COMPRESSED_FERRONIOBIUM)
                .pattern("GPG")
                .pattern("SWS")
                .pattern("FGF")
                .unlockedBy(getHasName(GCBlocks.GANTRY_CRANE_RAIL), has(GCBlocks.GANTRY_CRANE_RAIL))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK2)
                .define('P', GCItems.TIER_2_HEAVY_DUTY_PLATE)
                .define('A', GCItems.ACTUATOR_MODULE)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('U', GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK1)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern("PAP")
                .pattern("DUD")
                .pattern("PWP")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK1), has(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK1))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK3)
                .define('P', GCItems.TIER_3_HEAVY_DUTY_PLATE)
                .define('B', GCItems.BEAM_CORE)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('U', GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK2)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .pattern("PBP")
                .pattern("NUN")
                .pattern("PTP")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK2), has(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK2))
                .emiDefaultRecipe(true)
                .save(output);

        // Family 2: Propellant & Cryogenics
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_PROPELLANT_MK1)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('V', GCItems.OXYGEN_VENT)
                .define('C', GCItems.COPPER_CANISTER)
                .define('W', GCItems.BASIC_WAFER)
                .define('T', GCItems.TIN_CANISTER)
                .pattern("PVP")
                .pattern("CWC")
                .pattern("TTT")
                .unlockedBy(getHasName(GCItems.COPPER_CANISTER), has(GCItems.COPPER_CANISTER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_PROPELLANT_MK2)
                .define('I', GCItems.SOFI_INSULATION)
                .define('V', GCItems.ATMOSPHERIC_VALVE)
                .define('M', GCItems.FLUID_MANIPULATOR)
                .define('U', GCItems.PLATFORM_UPGRADE_PROPELLANT_MK1)
                .define('D', GCItems.COMPRESSED_DESH)
                .pattern("IVI")
                .pattern("MUM")
                .pattern("DDD")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK1), has(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK1))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_PROPELLANT_MK3)
                .define('P', GCItems.TIER_3_HEAVY_DUTY_PLATE)
                .define('C', GCItems.HELIUM_DILUTION_CRYOSTAT)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('U', GCItems.PLATFORM_UPGRADE_PROPELLANT_MK2)
                .define('T', GCItems.AMBIENT_THERMAL_CONTROLLER)
                .pattern("PCP")
                .pattern("NUN")
                .pattern("PTP")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK2), has(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK2))
                .emiDefaultRecipe(true)
                .save(output);

        // Family 3: Safety & Defense
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_SAFETY_MK1)
                .define('L', Items.LIGHTNING_ROD)
                .define('P', GCItems.TIER_1_HEAVY_DUTY_PLATE)
                .define('B', Items.BUCKET)
                .define('W', GCItems.BASIC_WAFER)
                .define('S', GCItems.COMPRESSED_STEEL)
                .pattern("LPL")
                .pattern("BWB")
                .pattern("SPS")
                .unlockedBy(getHasName(GCItems.TIER_1_HEAVY_DUTY_PLATE), has(GCItems.TIER_1_HEAVY_DUTY_PLATE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_SAFETY_MK2)
                .define('L', Items.LIGHTNING_ROD)
                .define('E', GCItems.EM_SHIELDING_UPGRADE)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('U', GCItems.PLATFORM_UPGRADE_SAFETY_MK1)
                .define('H', GCItems.ABLATIVE_HEAT_TILE)
                .pattern("LEL")
                .pattern("DUD")
                .pattern("HHH")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_SAFETY_MK1), has(GCItems.PLATFORM_UPGRADE_SAFETY_MK1))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_SAFETY_MK3)
                .define('A', GCItems.ABLATIVE_ACID_LINER)
                .define('M', GCBlocks.METEOR_DEFLECTOR)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('U', GCItems.PLATFORM_UPGRADE_SAFETY_MK2)
                .define('P', GCItems.TIER_3_HEAVY_DUTY_PLATE)
                .pattern("AMA")
                .pattern("NUN")
                .pattern("PPP")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_SAFETY_MK2), has(GCItems.PLATFORM_UPGRADE_SAFETY_MK2))
                .emiDefaultRecipe(true)
                .save(output);

        // Family 4: Maintenance, NDT & GSE
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK1)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('C', GCItems.PRECISION_VERNIER_CALIPER)
                .define('R', GCItems.AEROSPACE_REPAIR_KIT)
                .define('W', GCItems.BASIC_WAFER)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .pattern("SCS")
                .pattern("RWR")
                .pattern("AAA")
                .unlockedBy(getHasName(GCItems.AEROSPACE_REPAIR_KIT), has(GCItems.AEROSPACE_REPAIR_KIT))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK2)
                .define('R', GCItems.AEROSPACE_REPAIR_KIT)
                .define('A', GCItems.ACTUATOR_MODULE)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('U', GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK1)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern("RAR")
                .pattern("DUD")
                .pattern("DWD")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK1), has(GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK1))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK3)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('B', GCItems.BEAM_CORE)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('U', GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK2)
                .define('A', GCItems.ACTUATOR_MODULE)
                .pattern("TBT")
                .pattern("NUN")
                .pattern("TAT")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK2), has(GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK2))
                .emiDefaultRecipe(true)
                .save(output);

        // Family 5: Telemetry & Command
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('S', GCItems.SENSOR_LENS)
                .define('L', GCItems.LOW_NOISE_RF_AMPLIFIER)
                .define('W', GCItems.BASIC_WAFER)
                .define('F', GCItems.FREQUENCY_MODULE)
                .pattern("ASA")
                .pattern("LWL")
                .pattern("AFA")
                .unlockedBy(getHasName(GCItems.FREQUENCY_MODULE), has(GCItems.FREQUENCY_MODULE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_TELEMETRY_MK2)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('P', GCItems.PHASE_LOCKED_LOOP_MODULE)
                .define('T', GCItems.TELEMETRY_COPROCESSOR_CARD)
                .define('U', GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern("DPD")
                .pattern("TUT")
                .pattern("DWD")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1), has(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_TELEMETRY_MK3)
                .define('K', GCItems.DEEP_SPACE_KA_BAND_FEED)
                .define('Q', GCItems.QUANTUM_ARCHIVE_CORE)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('U', GCItems.PLATFORM_UPGRADE_TELEMETRY_MK2)
                .define('C', GCItems.LASER_COMM_TRANSPONDER)
                .pattern("KQK")
                .pattern("NUN")
                .pattern("CNC")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK2), has(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK2))
                .emiDefaultRecipe(true)
                .save(output);

        // Family 6: TRE Power & Logistics
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_POWER_MK1)
                .define('V', GCBlocks.ALUMINUM_WIRE)
                .define('E', GCBlocks.ENERGY_STORAGE_MODULE)
                .define('C', ConventionalItemTags.WOODEN_CHESTS)
                .define('W', GCItems.BASIC_WAFER)
                .define('S', GCItems.COMPRESSED_STEEL)
                .pattern("VEV")
                .pattern("CWC")
                .pattern("SSS")
                .unlockedBy(getHasName(GCBlocks.ENERGY_STORAGE_MODULE), has(GCBlocks.ENERGY_STORAGE_MODULE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_POWER_MK2)
                .define('H', GCBlocks.HEAVY_ALUMINUM_WIRE)
                .define('S', GCItems.SUPERCONDUCTING_COIL)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('U', GCItems.PLATFORM_UPGRADE_POWER_MK1)
                .define('W', GCItems.SOLAR_ARRAY_WAFER)
                .pattern("HSH")
                .pattern("DUD")
                .pattern("DWD")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_POWER_MK1), has(GCItems.PLATFORM_UPGRADE_POWER_MK1))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.PLATFORM_UPGRADE_POWER_MK3)
                .define('C', GCItems.SUPERCONDUCTING_CONFINEMENT_COIL)
                .define('B', GCItems.ATOMIC_BATTERY)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('U', GCItems.PLATFORM_UPGRADE_POWER_MK2)
                .define('R', GCItems.RADIOISOTOPE_CORE)
                .pattern("CBC")
                .pattern("NUN")
                .pattern("NRN")
                .unlockedBy(getHasName(GCItems.PLATFORM_UPGRADE_POWER_MK2), has(GCItems.PLATFORM_UPGRADE_POWER_MK2))
                .emiDefaultRecipe(true)
                .save(output);
    }

    private static void buildDataPadAntennaRecipes(RecipeOutput output) {
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.DATAPAD_ANTENNA_MK1)
                .define('P', GCItems.STEEL_POLE)
                .define('L', GCItems.LOW_NOISE_RF_AMPLIFIER)
                .define('F', GCItems.FREQUENCY_MODULE)
                .define('A', GCItems.COMPRESSED_ALUMINUM)
                .define('W', GCItems.BASIC_WAFER)
                .pattern(" P ")
                .pattern("LFL")
                .pattern("AWA")
                .unlockedBy(getHasName(GCItems.FREQUENCY_MODULE), has(GCItems.FREQUENCY_MODULE))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.DATAPAD_ANTENNA_MK2)
                .define('P', GCItems.PHASE_LOCKED_LOOP_MODULE)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('U', GCItems.DATAPAD_ANTENNA_MK1)
                .define('T', GCItems.TELEMETRY_COPROCESSOR_CARD)
                .define('W', GCItems.ADVANCED_WAFER)
                .pattern(" P ")
                .pattern("DUD")
                .pattern("TWT")
                .unlockedBy(getHasName(GCItems.DATAPAD_ANTENNA_MK1), has(GCItems.DATAPAD_ANTENNA_MK1))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.DATAPAD_ANTENNA_MK3)
                .define('K', GCItems.DEEP_SPACE_KA_BAND_FEED)
                .define('L', GCItems.LASER_COMM_TRANSPONDER)
                .define('U', GCItems.DATAPAD_ANTENNA_MK2)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('Q', GCItems.QUANTUM_ARCHIVE_CORE)
                .pattern(" K ")
                .pattern("LUL")
                .pattern("NQN")
                .unlockedBy(getHasName(GCItems.DATAPAD_ANTENNA_MK2), has(GCItems.DATAPAD_ANTENNA_MK2))
                .emiDefaultRecipe(true)
                .save(output);
    }

    private static void buildCampusLabKitRecipes(RecipeOutput output) {
        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.CAMPUS_LAB_KIT_NE_ENGINEERING)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('B', GCBlocks.ENVIRONMENTAL_TEST_CHAMBER)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('N', GCItems.COMPRESSED_NIOBIUM)
                .define('H', GCBlocks.REINFORCED_LAUNCH_PAD)
                .pattern("TWT")
                .pattern("NBN")
                .pattern("HHH")
                .unlockedBy(getHasName(GCBlocks.ENVIRONMENTAL_TEST_CHAMBER), has(GCBlocks.ENVIRONMENTAL_TEST_CHAMBER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.CAMPUS_LAB_KIT_NW_CLEANROOM)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('G', Items.GLASS)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('S', GCBlocks.OXYGEN_SEALER)
                .define('H', GCBlocks.REINFORCED_LAUNCH_PAD)
                .pattern("TGT")
                .pattern("WSW")
                .pattern("HHH")
                .unlockedBy(getHasName(GCBlocks.OXYGEN_SEALER), has(GCBlocks.OXYGEN_SEALER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.CAMPUS_LAB_KIT_SE_PROPELLANT)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('F', GCBlocks.FUEL_LOADER)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('D', GCItems.COMPRESSED_DESH)
                .define('H', GCBlocks.REINFORCED_LAUNCH_PAD)
                .pattern("TWT")
                .pattern("DFD")
                .pattern("HHH")
                .unlockedBy(getHasName(GCBlocks.FUEL_LOADER), has(GCBlocks.FUEL_LOADER))
                .emiDefaultRecipe(true)
                .save(output);

        GCShapedRecipeBuilder.crafting(RecipeCategory.MISC, GCItems.CAMPUS_LAB_KIT_SW_CRAWLER)
                .define('T', GCItems.COMPRESSED_TITANIUM)
                .define('V', GCBlocks.VEHICLE_PART_FABRICATOR)
                .define('W', GCItems.ADVANCED_WAFER)
                .define('S', GCItems.COMPRESSED_STEEL)
                .define('H', GCBlocks.REINFORCED_LAUNCH_PAD)
                .pattern("TWT")
                .pattern("SVS")
                .pattern("HHH")
                .unlockedBy(getHasName(GCBlocks.VEHICLE_PART_FABRICATOR), has(GCBlocks.VEHICLE_PART_FABRICATOR))
                .emiDefaultRecipe(true)
                .save(output);
    }

    @Override
    public @NotNull String getName() {
        return "Rocket Recipes";
    }
}
