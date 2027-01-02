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

package dev.galacticraft.mod.compat.rei.client;

import dev.galacticraft.machinelib.api.menu.RecipeMachineMenu;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.block.entity.PipeColor;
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
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessKind;
import dev.galacticraft.mod.compat.rei.client.category.AerospaceProcessCategory;
import dev.galacticraft.mod.compat.rei.client.category.DefaultCanningCategory;
import dev.galacticraft.mod.compat.rei.client.category.DefaultCompressingCategory;
import dev.galacticraft.mod.compat.rei.client.category.DefaultFabricationCategory;
import dev.galacticraft.mod.compat.rei.client.category.ElectricArcFurnaceCategory;
import dev.galacticraft.mod.compat.rei.client.category.ElectricCompressingCategory;
import dev.galacticraft.mod.compat.rei.client.category.ElectricFurnaceCategory;
import dev.galacticraft.mod.compat.rei.client.display.CompressingDisplayVisibilityPredicate;
import dev.galacticraft.mod.compat.rei.client.filler.EmergencyKitRecipeFiller;
import dev.galacticraft.mod.compat.rei.client.filler.RcsRefillRecipeFiller;
import dev.galacticraft.mod.compat.rei.common.GalacticraftREIServerPlugin;
import dev.galacticraft.mod.compat.rei.common.display.AerospaceProcessDisplay;
import dev.galacticraft.mod.compat.rei.common.display.CanningDisplayGenerator;
import dev.galacticraft.mod.compat.rei.common.display.DefaultFabricationDisplay;
import dev.galacticraft.mod.compat.rei.common.display.DefaultShapedCompressingDisplay;
import dev.galacticraft.mod.compat.rei.common.display.DefaultShapelessCompressingDisplay;
import dev.galacticraft.mod.compat.rei.common.display.ElectricArcFurnaceDisplay;
import dev.galacticraft.mod.compat.rei.common.display.ElectricFurnaceDisplay;
import dev.galacticraft.mod.compat.rei.common.display.ElectricShapedCompressingDisplay;
import dev.galacticraft.mod.compat.rei.common.display.ElectricShapelessCompressingDisplay;
import dev.galacticraft.mod.compat.rei.common.display.FlagDisplayGenerator;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.CompressorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectricArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectricCompressorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectricFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.FoodCannerBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem;
import dev.galacticraft.mod.recipe.CentrifugeRecipe;
import dev.galacticraft.mod.recipe.ChemicalLeachingRecipe;
import dev.galacticraft.mod.recipe.CompositeAutoclaveRecipe;
import dev.galacticraft.mod.recipe.ElectrolyticRecipe;
import dev.galacticraft.mod.recipe.FabricationRecipe;
import dev.galacticraft.mod.recipe.FusionCellRecipe;
import dev.galacticraft.mod.recipe.FusionReactorRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.recipe.MetallurgicInfusingRecipe;
import dev.galacticraft.mod.recipe.PartAssemblerRecipe;
import dev.galacticraft.mod.recipe.SabatierRecipe;
import dev.galacticraft.mod.recipe.ShapedCompressingRecipe;
import dev.galacticraft.mod.recipe.ShapelessCompressingRecipe;
import dev.galacticraft.mod.recipe.TelemetryAnalysisRecipe;
import dev.galacticraft.mod.recipe.ThermalDesorptionRecipe;
import dev.galacticraft.mod.screen.FoodCannerMenu;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.CollapsibleEntryRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.plugin.client.categories.crafting.filler.CraftingRecipeFiller;
import me.shedaniel.rei.plugin.common.BuiltinPlugin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class GalacticraftREIClientPlugin implements REIClientPlugin {
    private static final CraftingRecipeFiller<?>[] CRAFTING_RECIPE_FILLERS = new CraftingRecipeFiller[]{
            new EmergencyKitRecipeFiller(),
            new RcsRefillRecipeFiller(),
    };

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new DefaultFabricationCategory());
        registry.add(new DefaultCompressingCategory());
        registry.add(new ElectricCompressingCategory());
        registry.add(new ElectricFurnaceCategory());
        registry.add(new ElectricArcFurnaceCategory());
        registry.add(new DefaultCanningCategory());

        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.THERMAL_DESORPTION, ProcessKind.THERMAL_DESORPTION));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION, ProcessKind.ISOTOPIC_CENTRIFUGE));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.MHD_FUSION, ProcessKind.FUSION_REACTOR));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.FUSION_CELL_SYNTHESIS, ProcessKind.FUSION_CELL_SYNTHESIS));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.METALLURGIC_INFUSING, ProcessKind.METALLURGIC_INFUSING));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.CHEMICAL_LEACHING, ProcessKind.CHEMICAL_LEACHING));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.COMPOSITE_AUTOCLAVE, ProcessKind.COMPOSITE_AUTOCLAVE));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.ELECTROLYTIC, ProcessKind.ELECTROLYTIC));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.SABATIER, ProcessKind.SABATIER));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.GAS_PRESSURIZATION, ProcessKind.GAS_PRESSURIZATION));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.REFINING, ProcessKind.REFINING));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.WATER_PURIFICATION, ProcessKind.WATER_PURIFICATION));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.ATMOSPHERIC_FRACTIONATION, ProcessKind.ATMOSPHERIC_FRACTIONATION));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.PART_ASSEMBLER, ProcessKind.PART_ASSEMBLER));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.TELEMETRY_ANALYSIS, ProcessKind.TELEMETRY_ANALYSIS));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.VEHICLE_FABRICATOR, ProcessKind.VEHICLE_FABRICATOR));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.AERO_REFURBISHMENT, ProcessKind.AERO_REFURBISHMENT));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.ZERO_G_RESEARCH, ProcessKind.ZERO_G_RESEARCH));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.MULTIBLOCK_ASSEMBLY, ProcessKind.MULTIBLOCK_ASSEMBLY));
        registry.add(new AerospaceProcessCategory(GalacticraftREIServerPlugin.ALLOY_SMELTING, ProcessKind.ALLOY_SMELTING));

        registry.addWorkstations(GalacticraftREIServerPlugin.FABRICATION, EntryStacks.of(GCBlocks.CIRCUIT_FABRICATOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.COMPRESSING, EntryStacks.of(GCBlocks.COMPRESSOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTRIC_COMPRESSING, EntryStacks.of(GCBlocks.ELECTRIC_COMPRESSOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.CANNING, EntryStacks.of(GCBlocks.FOOD_CANNER));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTRIC_SMELTING, EntryStacks.of(GCBlocks.ELECTRIC_FURNACE));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTRIC_BLASTING, EntryStacks.of(GCBlocks.ELECTRIC_ARC_FURNACE));
        registry.addWorkstations(GalacticraftREIServerPlugin.THERMAL_DESORPTION,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID)),
                EntryStacks.of(GCBlocks.METALLURGY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION, EntryStacks.of(GCBlocks.ISOTOPIC_CENTRIFUGE));
        registry.addWorkstations(GalacticraftREIServerPlugin.MHD_FUSION, EntryStacks.of(GCBlocks.HELIUM3_FUSION_REACTOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.FUSION_CELL_SYNTHESIS, EntryStacks.of(GCBlocks.FUSION_CELL_SYNTHESIZER));
        registry.addWorkstations(GalacticraftREIServerPlugin.METALLURGIC_INFUSING,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID)),
                EntryStacks.of(GCBlocks.METALLURGY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.CHEMICAL_LEACHING,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CHEMICAL_LEACHING_PLANT_ID)),
                EntryStacks.of(GCBlocks.CHEMISTRY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.COMPOSITE_AUTOCLAVE,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID)),
                EntryStacks.of(GCBlocks.METALLURGY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTROLYTIC, EntryStacks.of(GCBlocks.ELECTROLYTIC_SEPARATOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.SABATIER,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID)),
                EntryStacks.of(GCBlocks.CHEMISTRY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.GAS_PRESSURIZATION,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID)),
                EntryStacks.of(GCBlocks.CHEMISTRY_CORE),
                EntryStacks.of(GCBlocks.OXYGEN_COMPRESSOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.REFINING,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REFINERY_ID)),
                EntryStacks.of(GCBlocks.CHEMISTRY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.WATER_PURIFICATION, EntryStacks.of(GCBlocks.WATER_PURIFIER));
        registry.addWorkstations(GalacticraftREIServerPlugin.ATMOSPHERIC_FRACTIONATION,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID)),
                EntryStacks.of(GCBlocks.CHEMISTRY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.ALLOY_SMELTING,
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID)),
                EntryStacks.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID)),
                EntryStacks.of(GCBlocks.METALLURGY_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.MULTIBLOCK_ASSEMBLY,
                EntryStacks.of(GCItems.STANDARD_WRENCH),
                EntryStacks.of(GCBlocks.METALLURGY_CORE),
                EntryStacks.of(GCBlocks.CHEMISTRY_CORE),
                EntryStacks.of(GCBlocks.MACHINING_CORE),
                EntryStacks.of(GCBlocks.PROPULSION_CORE),
                EntryStacks.of(GCBlocks.SCIENCE_CORE));
        registry.addWorkstations(GalacticraftREIServerPlugin.PART_ASSEMBLER, EntryStacks.of(GCBlocks.ROCKET_WORKBENCH));
        registry.addWorkstations(GalacticraftREIServerPlugin.TELEMETRY_ANALYSIS, EntryStacks.of(GCBlocks.TELEMETRY_ANALYZER));
        registry.addWorkstations(GalacticraftREIServerPlugin.VEHICLE_FABRICATOR,
                EntryStacks.of(GCBlocks.CHASSIS_BENCH),
                EntryStacks.of(GCBlocks.ELECTRIC_MOTOR_BENCH),
                EntryStacks.of(GCBlocks.WHEEL_LOCOMOTION_BENCH),
                EntryStacks.of(GCBlocks.VEHICLE_ACCESSORIES_BENCH),
                EntryStacks.of(GCBlocks.VEHICLE_PART_FABRICATOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.AERO_REFURBISHMENT, EntryStacks.of(GCBlocks.AERO_REFURBISHMENT_BENCH));
        registry.addWorkstations(GalacticraftREIServerPlugin.ZERO_G_RESEARCH, EntryStacks.of(GCBlocks.ZERO_G_RESEARCH_CHAMBER));
        registry.addWorkstations(BuiltinPlugin.FUEL, EntryStacks.of(GCBlocks.COMPRESSOR), EntryStacks.of(GCBlocks.COAL_GENERATOR));

        for (CraftingRecipeFiller<?> filler : CRAFTING_RECIPE_FILLERS) {
            filler.registerCategories(registry);
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        registry.registerRecipeFiller(FabricationRecipe.class, GCRecipes.FABRICATION_TYPE, DefaultFabricationDisplay::new);
        registry.registerRecipeFiller(ShapedCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, DefaultShapedCompressingDisplay::new);
        registry.registerRecipeFiller(ShapelessCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, DefaultShapelessCompressingDisplay::new);
        registry.registerRecipeFiller(ShapedCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, ElectricShapedCompressingDisplay::new);
        registry.registerRecipeFiller(ShapelessCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, ElectricShapelessCompressingDisplay::new);
        registry.registerRecipeFiller(SmeltingRecipe.class, RecipeType.SMELTING, ElectricFurnaceDisplay::new);
        registry.registerRecipeFiller(BlastingRecipe.class, RecipeType.BLASTING, ElectricArcFurnaceDisplay::new);

        registry.registerRecipeFiller(ThermalDesorptionRecipe.class, GCRecipes.THERMAL_DESORPTION_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.THERMAL_DESORPTION, AerospaceRecipeCatalog.fromThermalDesorption(h.id(), h.value())));
        registry.registerRecipeFiller(CentrifugeRecipe.class, GCRecipes.CENTRIFUGE_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION, AerospaceRecipeCatalog.fromCentrifuge(h.id(), h.value())));
        registry.registerRecipeFiller(FusionReactorRecipe.class, GCRecipes.FUSION_REACTOR_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.MHD_FUSION, AerospaceRecipeCatalog.fromFusionReactor(h.id(), h.value())));
        registry.registerRecipeFiller(FusionCellRecipe.class, GCRecipes.FUSION_CELL_SYNTHESIS_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.FUSION_CELL_SYNTHESIS, AerospaceRecipeCatalog.fromFusionCellSynthesis(h.id(), h.value())));
        registry.registerRecipeFiller(MetallurgicInfusingRecipe.class, GCRecipes.METALLURGIC_INFUSING_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.METALLURGIC_INFUSING, AerospaceRecipeCatalog.fromMetallurgicInfusing(h.id(), h.value())));
        registry.registerRecipeFiller(ChemicalLeachingRecipe.class, GCRecipes.CHEMICAL_LEACHING_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.CHEMICAL_LEACHING, AerospaceRecipeCatalog.fromChemicalLeaching(h.id(), h.value())));
        registry.registerRecipeFiller(CompositeAutoclaveRecipe.class, GCRecipes.COMPOSITE_AUTOCLAVE_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.COMPOSITE_AUTOCLAVE, AerospaceRecipeCatalog.fromCompositeAutoclave(h.id(), h.value())));
        registry.registerRecipeFiller(ElectrolyticRecipe.class, GCRecipes.ELECTROLYTIC_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.ELECTROLYTIC, AerospaceRecipeCatalog.fromElectrolytic(h.id(), h.value())));
        registry.registerRecipeFiller(SabatierRecipe.class, GCRecipes.SABATIER_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.SABATIER, AerospaceRecipeCatalog.fromSabatier(h.id(), h.value())));
        registry.registerRecipeFiller(PartAssemblerRecipe.class, GCRecipes.PART_ASSEMBLER_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.PART_ASSEMBLER, AerospaceRecipeCatalog.fromPartAssembler(h.id(), h.value())));
        registry.registerRecipeFiller(TelemetryAnalysisRecipe.class, GCRecipes.TELEMETRY_ANALYSIS_TYPE,
                h -> new AerospaceProcessDisplay(GalacticraftREIServerPlugin.TELEMETRY_ANALYSIS, AerospaceRecipeCatalog.fromTelemetryAnalysis(h.id(), h.value())));

        // Built-in Aerospace process entries (single source of truth)
        registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION, AerospaceRecipeCatalog.isotopicGasSplitEntry()));
        for (ProcessEntry entry : AerospaceRecipeCatalog.gasPressurizationEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.GAS_PRESSURIZATION, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.refineryEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.REFINING, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.waterPurificationEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.WATER_PURIFICATION, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.atmosphericFractionationEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.ATMOSPHERIC_FRACTIONATION, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.vehicleFabricatorEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.VEHICLE_FABRICATOR, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.aeroRefurbishmentEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.AERO_REFURBISHMENT, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.zeroGResearchEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.ZERO_G_RESEARCH, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.multiblockAssemblyEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.MULTIBLOCK_ASSEMBLY, entry));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.alloySmeltingEntries()) {
            registry.add(new AerospaceProcessDisplay(GalacticraftREIServerPlugin.ALLOY_SMELTING, entry));
        }

        registry.registerDisplayGenerator(GalacticraftREIServerPlugin.CANNING, new CanningDisplayGenerator());
        registry.registerDisplayGenerator(BuiltinPlugin.CRAFTING, new FlagDisplayGenerator());
        registry.add(me.shedaniel.rei.plugin.common.displays.DefaultInformationDisplay.createFromEntries(
                me.shedaniel.rei.api.common.util.EntryIngredients.ofItems(java.util.List.of(
                        GCBlocks.METALLURGY_CORE.asItem(),
                        GCBlocks.INDUSTRIAL_ROLLING_PRESS.asItem(),
                        GCItems.STEEL_INGOT,
                        GCItems.BRONZE_INGOT
                )),
                Component.translatable("jei.galacticraft.alloy_formulation_guide.title")
        ).lines(java.util.List.of(Component.translatable("jei.galacticraft.alloy_formulation_guide"))));

        for (CraftingRecipeFiller<?> filler : CRAFTING_RECIPE_FILLERS) {
            filler.registerDisplays(registry);
        }

        registry.registerVisibilityPredicate(new CompressingDisplayVisibilityPredicate());
    }

    @Override
    public void registerEntries(EntryRegistry registry) {
        for (ItemLike item : GCItems.HIDDEN_ITEMS) {
            registry.removeEntry(EntryStacks.of(item));
        }
        for (ItemStack preview : IndustrialMultiblockPreviewItem.allStacks()) {
            registry.addEntry(EntryStacks.of(preview));
        }
    }

    @Override
    @SuppressWarnings("UnstableApiUsage")
    public void registerCollapsibleEntries(CollapsibleEntryRegistry registry) {
        registry.group(Constant.id(Constant.Item.CANNED_FOOD), Component.translatable(GCItems.CANNED_FOOD.getDescriptionId()),
                stack -> stack.getType() == VanillaEntryTypes.ITEM && stack.<ItemStack>castValue().is(GCItems.CANNED_FOOD));

        for (Map<PipeColor, Block> family : PipeColorVariants.FAMILIES) {
            Block clear = family.get(PipeColor.CLEAR);
            Set<Item> items = family.values().stream().map(Block::asItem).collect(Collectors.toSet());
            registry.group(BuiltInRegistries.BLOCK.getKey(clear), Component.translatable(clear.getDescriptionId()),
                    stack -> stack.getType() == VanillaEntryTypes.ITEM && items.contains(stack.<ItemStack>castValue().getItem()));
        }
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        // Exact Aerospace V4 progress bar / telemetry OLED click areas (zero slot overlap)
        registry.registerContainerClickArea(new Rectangle(60, 82, 76, 14), CircuitFabricatorScreen.class, GalacticraftREIServerPlugin.FABRICATION);
        registry.registerContainerClickArea(new Rectangle(74, 96, 104, 10), CompressorScreen.class, GalacticraftREIServerPlugin.COMPRESSING);
        registry.registerContainerClickArea(new Rectangle(88, 96, 98, 10), ElectricCompressorScreen.class, GalacticraftREIServerPlugin.ELECTRIC_COMPRESSING);
        registry.registerContainerClickArea(new Rectangle(38, 96, 76, 10), ElectricFurnaceScreen.class, GalacticraftREIServerPlugin.ELECTRIC_SMELTING);
        registry.registerContainerClickArea(new Rectangle(38, 96, 68, 10), ElectricArcFurnaceScreen.class, GalacticraftREIServerPlugin.ELECTRIC_BLASTING);
        registry.registerContainerClickArea(new Rectangle(52, 92, 114, 14), IndustrialArcFurnaceScreen.class, GalacticraftREIServerPlugin.ALLOY_SMELTING);
        registry.registerContainerClickArea(new Rectangle(148, 96, 52, 16), FoodCannerScreen.class, GalacticraftREIServerPlugin.CANNING);
        registry.registerContainerClickArea(new Rectangle(31, 97, 120, 10), RegolithThermalDesorberScreen.class, GalacticraftREIServerPlugin.THERMAL_DESORPTION);
        registry.registerContainerClickArea(new Rectangle(106, 97, 50, 16), IsotopicCentrifugeScreen.class, GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION);
        registry.registerContainerClickArea(new Rectangle(68, 96, 126, 12), Helium3FusionReactorScreen.class, GalacticraftREIServerPlugin.MHD_FUSION);
        registry.registerContainerClickArea(new Rectangle(68, 84, 116, 16), FusionCellSynthesizerScreen.class, GalacticraftREIServerPlugin.FUSION_CELL_SYNTHESIS);
        registry.registerContainerClickArea(new Rectangle(52, 96, 130, 10), VacuumMetallurgicInfuserScreen.class, GalacticraftREIServerPlugin.METALLURGIC_INFUSING);
        registry.registerContainerClickArea(new Rectangle(54, 97, 126, 10), ChemicalLeachingPlantScreen.class, GalacticraftREIServerPlugin.CHEMICAL_LEACHING);
        registry.registerContainerClickArea(new Rectangle(76, 96, 106, 10), CompositeAutoclaveScreen.class, GalacticraftREIServerPlugin.COMPOSITE_AUTOCLAVE);
        registry.registerContainerClickArea(new Rectangle(66, 100, 78, 10), ElectrolyticSeparatorScreen.class, GalacticraftREIServerPlugin.ELECTROLYTIC);
        registry.registerContainerClickArea(new Rectangle(66, 42, 106, 50), SabatierChemicalReactorScreen.class, GalacticraftREIServerPlugin.SABATIER);
        registry.registerContainerClickArea(new Rectangle(52, 20, 94, 88), RefineryScreen.class, GalacticraftREIServerPlugin.REFINING);
        registry.registerContainerClickArea(new Rectangle(46, 98, 146, 12), WaterPurifierScreen.class, GalacticraftREIServerPlugin.WATER_PURIFICATION);
        registry.registerContainerClickArea(new Rectangle(46, 20, 78, 58), CryogenicGasPlantScreen.class, GalacticraftREIServerPlugin.ATMOSPHERIC_FRACTIONATION, GalacticraftREIServerPlugin.GAS_PRESSURIZATION);
        registry.registerContainerClickArea(new Rectangle(143, 44, 28, 10), PartAssemblerScreen.class, GalacticraftREIServerPlugin.PART_ASSEMBLER);
        registry.registerContainerClickArea(new Rectangle(34, 98, 148, 12), TelemetryAnalyzerScreen.class, GalacticraftREIServerPlugin.TELEMETRY_ANALYSIS);
        registry.registerContainerClickArea(new Rectangle(34, 100, 148, 12), AeroRefurbishmentBenchScreen.class, GalacticraftREIServerPlugin.AERO_REFURBISHMENT);
        registry.registerContainerClickArea(new Rectangle(60, 98, 110, 12), ZeroGResearchChamberScreen.class, GalacticraftREIServerPlugin.ZERO_G_RESEARCH);
    }

    @Override
    @SuppressWarnings("UnstableApiUsage")
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(SimpleTransferHandler.create(RecipeMachineMenu.class, GalacticraftREIServerPlugin.FABRICATION,
                new SimpleTransferHandler.IntRange(1, 6)
        ));
        registry.register(SimpleTransferHandler.create(RecipeMachineMenu.class, GalacticraftREIServerPlugin.COMPRESSING,
                new SimpleTransferHandler.IntRange(
                        CompressorBlockEntity.INPUT_SLOTS,
                        CompressorBlockEntity.INPUT_SLOTS + CompressorBlockEntity.INPUT_LENGTH
                )
        ));
        registry.register(SimpleTransferHandler.create(RecipeMachineMenu.class, GalacticraftREIServerPlugin.ELECTRIC_COMPRESSING,
                new SimpleTransferHandler.IntRange(
                        ElectricCompressorBlockEntity.INPUT_SLOTS,
                        ElectricCompressorBlockEntity.INPUT_SLOTS + ElectricCompressorBlockEntity.INPUT_LENGTH
                )
        ));
        registry.register(SimpleTransferHandler.create(RecipeMachineMenu.class, GalacticraftREIServerPlugin.ELECTRIC_SMELTING,
                new SimpleTransferHandler.IntRange(
                        ElectricFurnaceBlockEntity.INPUT_SLOT,
                        ElectricFurnaceBlockEntity.INPUT_SLOT + 1
                )
        ));
        registry.register(SimpleTransferHandler.create(RecipeMachineMenu.class, GalacticraftREIServerPlugin.ELECTRIC_BLASTING,
                new SimpleTransferHandler.IntRange(
                        ElectricArcFurnaceBlockEntity.INPUT_SLOT,
                        ElectricArcFurnaceBlockEntity.INPUT_SLOT + 1
                )
        ));
        registry.register(SimpleTransferHandler.create(FoodCannerMenu.class, GalacticraftREIServerPlugin.CANNING,
                new SimpleTransferHandler.IntRange(
                        FoodCannerBlockEntity.INPUT_SLOT,
                        FoodCannerBlockEntity.INPUT_SLOT + FoodCannerBlockEntity.INPUT_LENGTH
                )
        ));
    }
}
