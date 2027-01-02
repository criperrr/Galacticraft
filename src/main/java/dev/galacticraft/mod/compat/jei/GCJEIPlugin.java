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

package dev.galacticraft.mod.compat.jei;

import dev.galacticraft.machinelib.api.menu.RecipeMachineMenu;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.gui.screen.ingame.AeroRefurbishmentBenchScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ChemicalLeachingPlantScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.CircuitFabricatorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.CompositeAutoclaveScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.CompressorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.CryogenicGasPlantScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectricArcFurnaceScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectricCompressorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectricFurnaceScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectrolyticSeparatorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.FoodCannerScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.FusionCellSynthesizerScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.Helium3FusionReactorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.IndustrialArcFurnaceScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.IsotopicCentrifugeScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.PartAssemblerScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.RefineryScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.RegolithThermalDesorberScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.SabatierChemicalReactorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.TelemetryAnalyzerScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.VacuumMetallurgicInfuserScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.WaterPurifierScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ZeroGResearchChamberScreen;
import dev.galacticraft.mod.compat.PipeColorVariants;
import dev.galacticraft.mod.compat.jei.category.JEIAerospaceProcessCategory;
import dev.galacticraft.mod.compat.jei.category.JEICanningCategory;
import dev.galacticraft.mod.compat.jei.category.JEICompressingCategory;
import dev.galacticraft.mod.compat.jei.category.JEIElectricArcFurnaceCategory;
import dev.galacticraft.mod.compat.jei.category.JEIElectricCompressingCategory;
import dev.galacticraft.mod.compat.jei.category.JEIElectricFurnaceCategory;
import dev.galacticraft.mod.compat.jei.category.JEIFabricationCategory;
import dev.galacticraft.mod.compat.jei.replacers.EmergencyKitRecipeMaker;
import dev.galacticraft.mod.compat.jei.replacers.RcsRefillRecipeMaker;
import dev.galacticraft.mod.compat.jei.subtypes.BatterySubtypeInterpreter;
import dev.galacticraft.mod.compat.jei.subtypes.CannedFoodSubtypeInterpreter;
import dev.galacticraft.mod.compat.jei.subtypes.ModularRocketPartSubtypeInterpreter;
import dev.galacticraft.mod.compat.jei.subtypes.MultiblockBlueprintSubtypeInterpreter;
import dev.galacticraft.mod.compat.jei.subtypes.OxygenTankSubtypeInterpreter;
import dev.galacticraft.mod.compat.jei.subtypes.ParachestSubtypeInterpreter;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessKind;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.CircuitFabricatorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CompressorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectricArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectricCompressorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectricFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.FoodCannerBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem;
import dev.galacticraft.mod.recipe.CompressingRecipe;
import dev.galacticraft.mod.recipe.EmergencyKitRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.recipe.RcsRefillRecipe;
import dev.galacticraft.mod.screen.CompressorMenu;
import dev.galacticraft.mod.screen.FoodCannerMenu;
import dev.galacticraft.mod.screen.GCMenuTypes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

@JeiPlugin
public class GCJEIPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Constant.id("jei_plugin");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(GCItems.BATTERY, BatterySubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCItems.SMALL_OXYGEN_TANK, OxygenTankSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCItems.MEDIUM_OXYGEN_TANK, OxygenTankSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCItems.LARGE_OXYGEN_TANK, OxygenTankSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCItems.CANNED_FOOD, CannedFoodSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCBlocks.PARACHEST.asItem(), ParachestSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCBlocks.ROCKET_PART_COMMAND.asItem(), ModularRocketPartSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCBlocks.ROCKET_PART_ENGINE.asItem(), ModularRocketPartSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCBlocks.ROCKET_PART_TANK.asItem(), ModularRocketPartSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCBlocks.ROCKET_PART_ADAPTER.asItem(), ModularRocketPartSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCBlocks.ROCKET_PART_PAYLOAD.asItem(), ModularRocketPartSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCBlocks.ROCKET_PART_UTILITY.asItem(), ModularRocketPartSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(GCItems.MULTIBLOCK_PREVIEW, MultiblockBlueprintSubtypeInterpreter.INSTANCE);
        for (var item : List.of(
                GCItems.STEEL_INGOT, GCItems.BRONZE_INGOT, GCItems.ALUMINUM_INGOT, GCItems.METEORIC_IRON_INGOT,
                GCItems.DESH_INGOT, GCItems.LEAD_INGOT, GCItems.TITANIUM_INGOT, GCItems.NIOBIUM_INGOT,
                GCItems.FERRONIOBIUM_INGOT, GCItems.PALLADIUM_INGOT, GCItems.MAGNESIUM_INGOT,
                GCItems.COMPRESSED_STEEL, GCItems.COMPRESSED_BRONZE, GCItems.COMPRESSED_ALUMINUM,
                GCItems.COMPRESSED_METEORIC_IRON, GCItems.COMPRESSED_DESH, GCItems.COMPRESSED_LEAD,
                GCItems.COMPRESSED_TITANIUM, GCItems.COMPRESSED_NIOBIUM, GCItems.COMPRESSED_FERRONIOBIUM,
                GCItems.COMPRESSED_PALLADIUM, GCItems.COMPRESSED_MAGNESIUM, GCItems.CARBON_FIBER_PLATE
        )) {
            registration.registerSubtypeInterpreter(item, dev.galacticraft.mod.compat.jei.subtypes.AlloyFormulationSubtypeInterpreter.INSTANCE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // Exact Aerospace V4 progress bar / telemetry OLED click areas (zero slot overlap)
        registration.addRecipeClickArea(CircuitFabricatorScreen.class, 60, 82, 76, 14, GCJEIRecipeTypes.FABRICATION);
        registration.addRecipeClickArea(CompressorScreen.class, 74, 96, 104, 10, GCJEIRecipeTypes.COMPRESSING);
        registration.addRecipeClickArea(ElectricCompressorScreen.class, 88, 96, 98, 10, GCJEIRecipeTypes.ELECTRIC_COMPRESSING);
        registration.addRecipeClickArea(ElectricFurnaceScreen.class, 38, 96, 76, 10, GCJEIRecipeTypes.ELECTRIC_SMELTING);
        registration.addRecipeClickArea(ElectricArcFurnaceScreen.class, 38, 96, 68, 10, GCJEIRecipeTypes.ELECTRIC_BLASTING);
        registration.addRecipeClickArea(IndustrialArcFurnaceScreen.class, 52, 92, 114, 14, GCJEIRecipeTypes.ALLOY_SMELTING);
        registration.addRecipeClickArea(FoodCannerScreen.class, 148, 96, 52, 16, GCJEIRecipeTypes.CANNING);
        registration.addRecipeClickArea(RegolithThermalDesorberScreen.class, 31, 97, 120, 10, GCJEIRecipeTypes.THERMAL_DESORPTION);
        registration.addRecipeClickArea(IsotopicCentrifugeScreen.class, 106, 97, 50, 16, GCJEIRecipeTypes.ISOTOPIC_CENTRIFUGE);
        registration.addRecipeClickArea(Helium3FusionReactorScreen.class, 68, 96, 126, 12, GCJEIRecipeTypes.FUSION_REACTOR);
        registration.addRecipeClickArea(FusionCellSynthesizerScreen.class, 68, 84, 116, 16, GCJEIRecipeTypes.FUSION_CELL_SYNTHESIS);
        registration.addRecipeClickArea(VacuumMetallurgicInfuserScreen.class, 52, 96, 130, 10, GCJEIRecipeTypes.METALLURGIC_INFUSING);
        registration.addRecipeClickArea(ChemicalLeachingPlantScreen.class, 54, 97, 126, 10, GCJEIRecipeTypes.CHEMICAL_LEACHING);
        registration.addRecipeClickArea(CompositeAutoclaveScreen.class, 76, 96, 106, 10, GCJEIRecipeTypes.COMPOSITE_AUTOCLAVE);
        registration.addRecipeClickArea(ElectrolyticSeparatorScreen.class, 66, 100, 78, 10, GCJEIRecipeTypes.ELECTROLYTIC);
        registration.addRecipeClickArea(SabatierChemicalReactorScreen.class, 66, 42, 106, 50, GCJEIRecipeTypes.SABATIER);
        registration.addRecipeClickArea(RefineryScreen.class, 52, 20, 94, 88, GCJEIRecipeTypes.REFINING);
        registration.addRecipeClickArea(WaterPurifierScreen.class, 46, 98, 146, 12, GCJEIRecipeTypes.WATER_PURIFICATION);
        registration.addRecipeClickArea(CryogenicGasPlantScreen.class, 46, 20, 78, 58, GCJEIRecipeTypes.ATMOSPHERIC_FRACTIONATION, GCJEIRecipeTypes.GAS_PRESSURIZATION);
        registration.addRecipeClickArea(PartAssemblerScreen.class, 143, 44, 28, 10, GCJEIRecipeTypes.PART_ASSEMBLER);
        registration.addRecipeClickArea(TelemetryAnalyzerScreen.class, 34, 98, 148, 12, GCJEIRecipeTypes.TELEMETRY_ANALYSIS);
        registration.addRecipeClickArea(AeroRefurbishmentBenchScreen.class, 34, 100, 148, 12, GCJEIRecipeTypes.AERO_REFURBISHMENT);
        registration.addRecipeClickArea(ZeroGResearchChamberScreen.class, 60, 98, 110, 12, GCJEIRecipeTypes.ZERO_G_RESEARCH);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(RecipeMachineMenu.class, null, GCJEIRecipeTypes.FABRICATION,
                CircuitFabricatorBlockEntity.DIAMOND_SLOT, 5, CircuitFabricatorBlockEntity.OUTPUT_SLOT + 1, 36);
        registration.addRecipeTransferHandler(CompressorMenu.class, GCMenuTypes.COMPRESSOR, GCJEIRecipeTypes.COMPRESSING,
                CompressorBlockEntity.INPUT_SLOTS, CompressorBlockEntity.INPUT_LENGTH, CompressorBlockEntity.OUTPUT_SLOT + 1, 36);
        registration.addRecipeTransferHandler(RecipeMachineMenu.class, null, GCJEIRecipeTypes.ELECTRIC_COMPRESSING,
                ElectricCompressorBlockEntity.INPUT_SLOTS, ElectricCompressorBlockEntity.INPUT_LENGTH,
                ElectricCompressorBlockEntity.OUTPUT_SLOTS + ElectricCompressorBlockEntity.OUTPUT_LENGTH, 36);
        registration.addRecipeTransferHandler(RecipeMachineMenu.class, null, GCJEIRecipeTypes.ELECTRIC_SMELTING,
                ElectricFurnaceBlockEntity.INPUT_SLOT, 1, ElectricFurnaceBlockEntity.OUTPUT_SLOT + 1, 36);
        registration.addRecipeTransferHandler(RecipeMachineMenu.class, null, GCJEIRecipeTypes.ELECTRIC_BLASTING,
                ElectricArcFurnaceBlockEntity.INPUT_SLOT, 1, ElectricArcFurnaceBlockEntity.OUTPUT_SLOTS + ElectricArcFurnaceBlockEntity.OUTPUT_LENGTH, 36);
        registration.addRecipeTransferHandler(FoodCannerMenu.class, null, GCJEIRecipeTypes.CANNING,
                FoodCannerBlockEntity.INPUT_SLOT, FoodCannerBlockEntity.INPUT_LENGTH, FoodCannerBlockEntity.OUTPUT_SLOT + 1, 36);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CIRCUIT_FABRICATOR), GCJEIRecipeTypes.FABRICATION);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.COMPRESSOR), GCJEIRecipeTypes.COMPRESSING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ELECTRIC_COMPRESSOR), GCJEIRecipeTypes.ELECTRIC_COMPRESSING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ELECTRIC_ARC_FURNACE), GCJEIRecipeTypes.ELECTRIC_BLASTING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ELECTRIC_FURNACE), GCJEIRecipeTypes.ELECTRIC_SMELTING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.FOOD_CANNER), GCJEIRecipeTypes.CANNING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.COMPRESSOR), RecipeTypes.FUELING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.COAL_GENERATOR), RecipeTypes.FUELING);

        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID), GCJEIRecipeTypes.THERMAL_DESORPTION);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.METALLURGY_CORE), GCJEIRecipeTypes.THERMAL_DESORPTION);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ISOTOPIC_CENTRIFUGE), GCJEIRecipeTypes.ISOTOPIC_CENTRIFUGE);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.HELIUM3_FUSION_REACTOR), GCJEIRecipeTypes.FUSION_REACTOR);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.FUSION_CELL_SYNTHESIZER), GCJEIRecipeTypes.FUSION_CELL_SYNTHESIS);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID), GCJEIRecipeTypes.METALLURGIC_INFUSING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.METALLURGY_CORE), GCJEIRecipeTypes.METALLURGIC_INFUSING);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CHEMICAL_LEACHING_PLANT_ID), GCJEIRecipeTypes.CHEMICAL_LEACHING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CHEMISTRY_CORE), GCJEIRecipeTypes.CHEMICAL_LEACHING);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID), GCJEIRecipeTypes.COMPOSITE_AUTOCLAVE);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.METALLURGY_CORE), GCJEIRecipeTypes.COMPOSITE_AUTOCLAVE);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ELECTROLYTIC_SEPARATOR), GCJEIRecipeTypes.ELECTROLYTIC);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID), GCJEIRecipeTypes.SABATIER);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CHEMISTRY_CORE), GCJEIRecipeTypes.SABATIER);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID), GCJEIRecipeTypes.GAS_PRESSURIZATION);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CHEMISTRY_CORE), GCJEIRecipeTypes.GAS_PRESSURIZATION);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.OXYGEN_COMPRESSOR), GCJEIRecipeTypes.GAS_PRESSURIZATION);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REFINERY_ID), GCJEIRecipeTypes.REFINING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CHEMISTRY_CORE), GCJEIRecipeTypes.REFINING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.WATER_PURIFIER), GCJEIRecipeTypes.WATER_PURIFICATION);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID), GCJEIRecipeTypes.ATMOSPHERIC_FRACTIONATION);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CHEMISTRY_CORE), GCJEIRecipeTypes.ATMOSPHERIC_FRACTIONATION);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID), GCJEIRecipeTypes.ALLOY_SMELTING);
        registration.addRecipeCatalyst(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID), GCJEIRecipeTypes.ALLOY_SMELTING);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.METALLURGY_CORE), GCJEIRecipeTypes.ALLOY_SMELTING);
        registration.addRecipeCatalyst(new ItemStack(GCItems.STANDARD_WRENCH), GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.METALLURGY_CORE), GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CHEMISTRY_CORE), GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.MACHINING_CORE), GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.PROPULSION_CORE), GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.SCIENCE_CORE), GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ROCKET_WORKBENCH), GCJEIRecipeTypes.PART_ASSEMBLER);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.TELEMETRY_ANALYZER), GCJEIRecipeTypes.TELEMETRY_ANALYSIS);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.CHASSIS_BENCH), GCJEIRecipeTypes.VEHICLE_FABRICATOR);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ELECTRIC_MOTOR_BENCH), GCJEIRecipeTypes.VEHICLE_FABRICATOR);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.WHEEL_LOCOMOTION_BENCH), GCJEIRecipeTypes.VEHICLE_FABRICATOR);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.VEHICLE_ACCESSORIES_BENCH), GCJEIRecipeTypes.VEHICLE_FABRICATOR);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.VEHICLE_PART_FABRICATOR), GCJEIRecipeTypes.VEHICLE_FABRICATOR);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.AERO_REFURBISHMENT_BENCH), GCJEIRecipeTypes.AERO_REFURBISHMENT);
        registration.addRecipeCatalyst(new ItemStack(GCBlocks.ZERO_G_RESEARCH_CHAMBER), GCJEIRecipeTypes.ZERO_G_RESEARCH);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new JEIFabricationCategory(helper),
                new JEICompressingCategory(helper),
                new JEIElectricCompressingCategory(helper),
                new JEIElectricFurnaceCategory(helper),
                new JEIElectricArcFurnaceCategory(helper),
                new JEICanningCategory(helper),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.THERMAL_DESORPTION, ProcessKind.THERMAL_DESORPTION),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.ISOTOPIC_CENTRIFUGE, ProcessKind.ISOTOPIC_CENTRIFUGE),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.FUSION_REACTOR, ProcessKind.FUSION_REACTOR),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.FUSION_CELL_SYNTHESIS, ProcessKind.FUSION_CELL_SYNTHESIS),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.METALLURGIC_INFUSING, ProcessKind.METALLURGIC_INFUSING),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.CHEMICAL_LEACHING, ProcessKind.CHEMICAL_LEACHING),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.COMPOSITE_AUTOCLAVE, ProcessKind.COMPOSITE_AUTOCLAVE),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.ELECTROLYTIC, ProcessKind.ELECTROLYTIC),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.SABATIER, ProcessKind.SABATIER),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.GAS_PRESSURIZATION, ProcessKind.GAS_PRESSURIZATION),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.REFINING, ProcessKind.REFINING),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.WATER_PURIFICATION, ProcessKind.WATER_PURIFICATION),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.ATMOSPHERIC_FRACTIONATION, ProcessKind.ATMOSPHERIC_FRACTIONATION),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.PART_ASSEMBLER, ProcessKind.PART_ASSEMBLER),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.TELEMETRY_ANALYSIS, ProcessKind.TELEMETRY_ANALYSIS),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.VEHICLE_FABRICATOR, ProcessKind.VEHICLE_FABRICATOR),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.AERO_REFURBISHMENT, ProcessKind.AERO_REFURBISHMENT),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.ZERO_G_RESEARCH, ProcessKind.ZERO_G_RESEARCH),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY, ProcessKind.MULTIBLOCK_ASSEMBLY),
                new JEIAerospaceProcessCategory(helper, GCJEIRecipeTypes.ALLOY_SMELTING, ProcessKind.ALLOY_SMELTING)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();

        List<CompressingRecipe> compressingRecipes = manager.getAllRecipesFor(GCRecipes.COMPRESSING_TYPE).stream().map(RecipeHolder::value)
                .filter(recipe -> recipe.getIngredients().stream().noneMatch(Ingredient::isEmpty)).toList();

        registration.addRecipes(GCJEIRecipeTypes.FABRICATION, manager.getAllRecipesFor(GCRecipes.FABRICATION_TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(GCJEIRecipeTypes.COMPRESSING, compressingRecipes);
        registration.addRecipes(GCJEIRecipeTypes.ELECTRIC_COMPRESSING, compressingRecipes);
        registration.addRecipes(GCJEIRecipeTypes.ELECTRIC_SMELTING, manager.getAllRecipesFor(RecipeType.SMELTING).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(GCJEIRecipeTypes.ELECTRIC_BLASTING, manager.getAllRecipesFor(RecipeType.BLASTING).stream().map(RecipeHolder::value).toList());

        registration.addRecipes(GCJEIRecipeTypes.THERMAL_DESORPTION,
                manager.getAllRecipesFor(GCRecipes.THERMAL_DESORPTION_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromThermalDesorption(h.id(), h.value())).toList());

        List<ProcessEntry> centrifugeEntries = new ArrayList<>();
        centrifugeEntries.add(AerospaceRecipeCatalog.isotopicGasSplitEntry());
        manager.getAllRecipesFor(GCRecipes.CENTRIFUGE_TYPE)
                .forEach(h -> centrifugeEntries.add(AerospaceRecipeCatalog.fromCentrifuge(h.id(), h.value())));
        registration.addRecipes(GCJEIRecipeTypes.ISOTOPIC_CENTRIFUGE, centrifugeEntries);

        registration.addRecipes(GCJEIRecipeTypes.FUSION_REACTOR,
                manager.getAllRecipesFor(GCRecipes.FUSION_REACTOR_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromFusionReactor(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.FUSION_CELL_SYNTHESIS,
                manager.getAllRecipesFor(GCRecipes.FUSION_CELL_SYNTHESIS_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromFusionCellSynthesis(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.METALLURGIC_INFUSING,
                manager.getAllRecipesFor(GCRecipes.METALLURGIC_INFUSING_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromMetallurgicInfusing(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.CHEMICAL_LEACHING,
                manager.getAllRecipesFor(GCRecipes.CHEMICAL_LEACHING_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromChemicalLeaching(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.COMPOSITE_AUTOCLAVE,
                manager.getAllRecipesFor(GCRecipes.COMPOSITE_AUTOCLAVE_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromCompositeAutoclave(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.ELECTROLYTIC,
                manager.getAllRecipesFor(GCRecipes.ELECTROLYTIC_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromElectrolytic(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.SABATIER,
                manager.getAllRecipesFor(GCRecipes.SABATIER_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromSabatier(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.PART_ASSEMBLER,
                manager.getAllRecipesFor(GCRecipes.PART_ASSEMBLER_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromPartAssembler(h.id(), h.value())).toList());
        registration.addRecipes(GCJEIRecipeTypes.TELEMETRY_ANALYSIS,
                manager.getAllRecipesFor(GCRecipes.TELEMETRY_ANALYSIS_TYPE).stream()
                        .map(h -> AerospaceRecipeCatalog.fromTelemetryAnalysis(h.id(), h.value())).toList());

        registration.addRecipes(GCJEIRecipeTypes.GAS_PRESSURIZATION, AerospaceRecipeCatalog.gasPressurizationEntries());
        registration.addRecipes(GCJEIRecipeTypes.REFINING, AerospaceRecipeCatalog.refineryEntries());
        registration.addRecipes(GCJEIRecipeTypes.WATER_PURIFICATION, AerospaceRecipeCatalog.waterPurificationEntries());
        registration.addRecipes(GCJEIRecipeTypes.ATMOSPHERIC_FRACTIONATION, AerospaceRecipeCatalog.atmosphericFractionationEntries());
        registration.addRecipes(GCJEIRecipeTypes.VEHICLE_FABRICATOR, AerospaceRecipeCatalog.vehicleFabricatorEntries());
        registration.addRecipes(GCJEIRecipeTypes.AERO_REFURBISHMENT, AerospaceRecipeCatalog.aeroRefurbishmentEntries());
        registration.addRecipes(GCJEIRecipeTypes.ZERO_G_RESEARCH, AerospaceRecipeCatalog.zeroGResearchEntries());
        registration.addRecipes(GCJEIRecipeTypes.MULTIBLOCK_ASSEMBLY, AerospaceRecipeCatalog.multiblockAssemblyEntries());
        registration.addRecipes(GCJEIRecipeTypes.ALLOY_SMELTING, AerospaceRecipeCatalog.alloySmeltingEntries());

        IJeiHelpers jeiHelpers = registration.getJeiHelpers();
        var craftingRecipes = manager.getAllRecipesFor(RecipeType.CRAFTING);
        var specialCraftingRecipes = replaceSpecialCraftingRecipes(craftingRecipes, jeiHelpers);
        registration.addRecipes(RecipeTypes.CRAFTING, specialCraftingRecipes);
        registration.addIngredientInfo(
                List.of(new ItemStack(GCBlocks.CHEMISTRY_CORE), new ItemStack(GCItems.EVA_RCS_TANK), new ItemStack(GCItems.NITROGEN_TANK)),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.galacticraft.rcs_refill_info")
        );
        registration.addIngredientInfo(
                List.of(
                        new ItemStack(GCBlocks.METALLURGY_CORE),
                        new ItemStack(GCBlocks.INDUSTRIAL_ROLLING_PRESS),
                        new ItemStack(GCItems.STEEL_INGOT),
                        new ItemStack(GCItems.BRONZE_INGOT)
                ),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.galacticraft.alloy_formulation_guide")
        );
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        // JEI can't group ingredients, so only show the clear variant of each colored pipe in the ingredient list
        jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
                PipeColorVariants.colored().stream().map(ItemStack::new).toList());
        // Expose every formed industrial multiblock as a searchable 3D miniature entry (R = assembly blocks, U = recipes)
        jeiRuntime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
                IndustrialMultiblockPreviewItem.allStacks());
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addTypedRecipeManagerPlugin(GCJEIRecipeTypes.CANNING, new CanningRecipeManagerPlugin());
        registration.addTypedRecipeManagerPlugin(RecipeTypes.CRAFTING, new FlagRecipeManagerPlugin());
    }

    private static List<RecipeHolder<CraftingRecipe>> replaceSpecialCraftingRecipes(List<RecipeHolder<CraftingRecipe>> unhandledCraftingRecipes, IJeiHelpers jeiHelpers) {
        Map<Class<? extends CraftingRecipe>, Supplier<List<RecipeHolder<CraftingRecipe>>>> replacers = new IdentityHashMap<>();
        replacers.put(EmergencyKitRecipe.class, EmergencyKitRecipeMaker::createRecipes);
        replacers.put(RcsRefillRecipe.class, RcsRefillRecipeMaker::createRecipes);

        return unhandledCraftingRecipes.stream()
                .map(RecipeHolder::value)
                .map(CraftingRecipe::getClass)
                .distinct()
                .filter(replacers::containsKey)
                .limit(replacers.size())
                .flatMap(recipeClass -> {
                    var supplier = replacers.get(recipeClass);
                    try {
                        return supplier.get().stream();
                    } catch (RuntimeException e) {
                        Constant.LOGGER.error("Failed to create JEI recipes for {}", recipeClass, e);
                        return Stream.of();
                    }
                })
                .toList();
    }
}
