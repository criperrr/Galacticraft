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

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiWorldInteractionRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.block.entity.PipeColor;
import dev.galacticraft.mod.compat.PipeColorVariants;
import dev.galacticraft.mod.compat.emi.handler.MachineRecipeHandler;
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
import dev.galacticraft.mod.content.item.CannedFoodItem;
import dev.galacticraft.mod.content.item.EmergencyKitItem;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem;
import dev.galacticraft.mod.content.item.NitrogenTankItem;
import dev.galacticraft.mod.content.item.ParachuteItem;
import dev.galacticraft.mod.recipe.CentrifugeRecipe;
import dev.galacticraft.mod.recipe.ChemicalLeachingRecipe;
import dev.galacticraft.mod.recipe.CompositeAutoclaveRecipe;
import dev.galacticraft.mod.recipe.CompressingRecipe;
import dev.galacticraft.mod.recipe.ElectrolyticRecipe;
import dev.galacticraft.mod.recipe.FabricationRecipe;
import dev.galacticraft.mod.recipe.FusionCellRecipe;
import dev.galacticraft.mod.recipe.FusionReactorRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.recipe.MetallurgicInfusingRecipe;
import dev.galacticraft.mod.recipe.PartAssemblerRecipe;
import dev.galacticraft.mod.recipe.RcsRefillRecipe;
import dev.galacticraft.mod.recipe.SabatierRecipe;
import dev.galacticraft.mod.recipe.TelemetryAnalysisRecipe;
import dev.galacticraft.mod.recipe.ThermalDesorptionRecipe;
import dev.galacticraft.mod.screen.GCMenuTypes;
import dev.galacticraft.mod.tag.GCItemTags;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class GalacticraftEmiPlugin implements EmiPlugin {
    private static final ResourceLocation SIMPLIFIED_ICONS = Constant.id("textures/gui/simplified_icons_emi.png");

    // Workstations
    public static final EmiStack CIRCUIT_FABRICATOR = EmiStack.of(GCBlocks.CIRCUIT_FABRICATOR);
    public static final EmiStack COMPRESSOR = EmiStack.of(GCBlocks.COMPRESSOR);
    public static final EmiStack ELECTRIC_COMPRESSOR = EmiStack.of(GCBlocks.ELECTRIC_COMPRESSOR);
    public static final EmiStack ELECTRIC_FURNACE = EmiStack.of(GCBlocks.ELECTRIC_FURNACE);
    public static final EmiStack ELECTRIC_ARC_FURNACE = EmiStack.of(GCBlocks.ELECTRIC_ARC_FURNACE);
    public static final EmiStack FOOD_CANNER = EmiStack.of(GCBlocks.FOOD_CANNER);
    public static final EmiStack COAL_GENERATOR = EmiStack.of(GCBlocks.COAL_GENERATOR);
    public static final EmiStack REGOLITH_THERMAL_DESORBER = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID));
    public static final EmiStack ISOTOPIC_CENTRIFUGE = EmiStack.of(GCBlocks.ISOTOPIC_CENTRIFUGE);
    public static final EmiStack HELIUM3_FUSION_REACTOR = EmiStack.of(GCBlocks.HELIUM3_FUSION_REACTOR);
    public static final EmiStack FUSION_CELL_SYNTHESIZER = EmiStack.of(GCBlocks.FUSION_CELL_SYNTHESIZER);
    public static final EmiStack VACUUM_METALLURGIC_INFUSER = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID));
    public static final EmiStack CHEMICAL_LEACHING_PLANT = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CHEMICAL_LEACHING_PLANT_ID));
    public static final EmiStack COMPOSITE_AUTOCLAVE = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID));
    public static final EmiStack ELECTROLYTIC_SEPARATOR = EmiStack.of(GCBlocks.ELECTROLYTIC_SEPARATOR);
    public static final EmiStack SABATIER_CHEMICAL_REACTOR = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID));
    public static final EmiStack CRYOGENIC_GAS_PLANT = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID));
    public static final EmiStack OXYGEN_COMPRESSOR = EmiStack.of(GCBlocks.OXYGEN_COMPRESSOR);
    public static final EmiStack REFINERY = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REFINERY_ID));
    public static final EmiStack INDUSTRIAL_ARC_FURNACE = EmiStack.of(IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID));
    public static final EmiStack STANDARD_WRENCH = EmiStack.of(GCItems.STANDARD_WRENCH);
    public static final EmiStack METALLURGY_CORE = EmiStack.of(GCBlocks.METALLURGY_CORE);
    public static final EmiStack CHEMISTRY_CORE = EmiStack.of(GCBlocks.CHEMISTRY_CORE);
    public static final EmiStack WATER_PURIFIER = EmiStack.of(GCBlocks.WATER_PURIFIER);
    public static final EmiStack PART_ASSEMBLER = EmiStack.of(GCBlocks.ROCKET_WORKBENCH);
    public static final EmiStack TELEMETRY_ANALYZER = EmiStack.of(GCBlocks.TELEMETRY_ANALYZER);
    public static final EmiStack VEHICLE_CHASSIS_BENCH = EmiStack.of(GCBlocks.CHASSIS_BENCH);
    public static final EmiStack VEHICLE_PROPULSION_BENCH = EmiStack.of(GCBlocks.ELECTRIC_MOTOR_BENCH);
    public static final EmiStack VEHICLE_LOCOMOTION_BENCH = EmiStack.of(GCBlocks.WHEEL_LOCOMOTION_BENCH);
    public static final EmiStack VEHICLE_ACCESSORIES_BENCH = EmiStack.of(GCBlocks.VEHICLE_ACCESSORIES_BENCH);
    public static final EmiStack VEHICLE_PART_FABRICATOR = EmiStack.of(GCBlocks.VEHICLE_PART_FABRICATOR);
    public static final EmiStack AERO_REFURBISHMENT_BENCH = EmiStack.of(GCBlocks.AERO_REFURBISHMENT_BENCH);
    public static final EmiStack ZERO_G_RESEARCH_CHAMBER = EmiStack.of(GCBlocks.ZERO_G_RESEARCH_CHAMBER);

    // Simplified Icons
    public static final EmiRenderable FABRICATION_ICON = new EmiTexture(SIMPLIFIED_ICONS, 0, 16, 16, 16, 16, 16, 64, 64);
    public static final EmiRenderable COMPRESSING_ICON = new EmiTexture(SIMPLIFIED_ICONS, 0, 0, 16, 16, 16, 16, 64, 64);
    public static final EmiRenderable ELECTRIC_COMPRESSING_ICON = new EmiTexture(SIMPLIFIED_ICONS, 16, 0, 16, 16, 16, 16, 64, 64);
    public static final EmiRenderable ELECTRIC_SMELTING_ICON = new EmiTexture(SIMPLIFIED_ICONS, 32, 0, 16, 16, 16, 16, 64, 64);
    public static final EmiRenderable ELECTRIC_BLASTING_ICON = new EmiTexture(SIMPLIFIED_ICONS, 48, 0, 16, 16, 16, 16, 64, 64);
    public static final EmiRenderable CANNING_ICON = new EmiTexture(SIMPLIFIED_ICONS, 16, 16, 16, 16, 16, 16, 64, 64);

    // Categories (100% parity with REI & JEI)
    public static final EmiRecipeCategory FABRICATION = new GalacticraftEmiRecipeCategory(Constant.id(Constant.Recipe.FABRICATION), CIRCUIT_FABRICATOR, FABRICATION_ICON);
    public static final EmiRecipeCategory COMPRESSING = new GalacticraftEmiRecipeCategory(Constant.id(Constant.Recipe.COMPRESSING), COMPRESSOR, COMPRESSING_ICON);
    public static final EmiRecipeCategory ELECTRIC_COMPRESSING = new GalacticraftEmiRecipeCategory(Constant.id(Constant.Recipe.ELECTRIC_COMPRESSING), ELECTRIC_COMPRESSOR, ELECTRIC_COMPRESSING_ICON, RecipeCategory.ELECTRIC_COMPRESSOR);
    public static final EmiRecipeCategory ELECTRIC_SMELTING = new GalacticraftEmiRecipeCategory(Constant.id(Constant.Recipe.ELECTRIC_SMELTING), ELECTRIC_FURNACE, ELECTRIC_SMELTING_ICON, RecipeCategory.ELECTRIC_FURNACE);
    public static final EmiRecipeCategory ELECTRIC_BLASTING = new GalacticraftEmiRecipeCategory(Constant.id(Constant.Recipe.ELECTRIC_BLASTING), ELECTRIC_ARC_FURNACE, ELECTRIC_BLASTING_ICON, RecipeCategory.ELECTRIC_ARC_FURNACE);
    public static final EmiRecipeCategory CANNING = new GalacticraftEmiRecipeCategory(Constant.id(Constant.Recipe.CANNING), FOOD_CANNER, CANNING_ICON);

    public static final EmiRecipeCategory THERMAL_DESORPTION = processCategory(ProcessKind.THERMAL_DESORPTION, REGOLITH_THERMAL_DESORBER);
    public static final EmiRecipeCategory CENTRIFUGE = processCategory(ProcessKind.ISOTOPIC_CENTRIFUGE, ISOTOPIC_CENTRIFUGE);
    public static final EmiRecipeCategory FUSION_REACTOR = processCategory(ProcessKind.FUSION_REACTOR, HELIUM3_FUSION_REACTOR);
    public static final EmiRecipeCategory FUSION_CELL_SYNTHESIS = processCategory(ProcessKind.FUSION_CELL_SYNTHESIS, FUSION_CELL_SYNTHESIZER);
    public static final EmiRecipeCategory METALLURGIC_INFUSING = processCategory(ProcessKind.METALLURGIC_INFUSING, VACUUM_METALLURGIC_INFUSER);
    public static final EmiRecipeCategory CHEMICAL_LEACHING = processCategory(ProcessKind.CHEMICAL_LEACHING, CHEMICAL_LEACHING_PLANT);
    public static final EmiRecipeCategory COMPOSITE_AUTOCLAVE_CATEGORY = processCategory(ProcessKind.COMPOSITE_AUTOCLAVE, COMPOSITE_AUTOCLAVE);
    public static final EmiRecipeCategory ELECTROLYTIC = processCategory(ProcessKind.ELECTROLYTIC, ELECTROLYTIC_SEPARATOR);
    public static final EmiRecipeCategory SABATIER = processCategory(ProcessKind.SABATIER, SABATIER_CHEMICAL_REACTOR);
    public static final EmiRecipeCategory GAS_PRESSURIZATION = processCategory(ProcessKind.GAS_PRESSURIZATION, CRYOGENIC_GAS_PLANT);
    public static final EmiRecipeCategory REFINING = processCategory(ProcessKind.REFINING, REFINERY);
    public static final EmiRecipeCategory WATER_PURIFICATION = processCategory(ProcessKind.WATER_PURIFICATION, WATER_PURIFIER);
    public static final EmiRecipeCategory ATMOSPHERIC_FRACTIONATION = processCategory(ProcessKind.ATMOSPHERIC_FRACTIONATION, CRYOGENIC_GAS_PLANT);
    public static final EmiRecipeCategory PART_ASSEMBLER_CATEGORY = processCategory(ProcessKind.PART_ASSEMBLER, PART_ASSEMBLER);
    public static final EmiRecipeCategory TELEMETRY_ANALYSIS = processCategory(ProcessKind.TELEMETRY_ANALYSIS, TELEMETRY_ANALYZER);
    public static final EmiRecipeCategory VEHICLE_FABRICATOR = processCategory(ProcessKind.VEHICLE_FABRICATOR, VEHICLE_CHASSIS_BENCH);
    public static final EmiRecipeCategory AERO_REFURBISHMENT = processCategory(ProcessKind.AERO_REFURBISHMENT, AERO_REFURBISHMENT_BENCH);
    public static final EmiRecipeCategory ZERO_G_RESEARCH = processCategory(ProcessKind.ZERO_G_RESEARCH, ZERO_G_RESEARCH_CHAMBER);
    public static final EmiRecipeCategory MULTIBLOCK_ASSEMBLY = processCategory(ProcessKind.MULTIBLOCK_ASSEMBLY, STANDARD_WRENCH);
    public static final EmiRecipeCategory ALLOY_SMELTING = processCategory(ProcessKind.ALLOY_SMELTING, INDUSTRIAL_ARC_FURNACE);

    private static EmiRecipeCategory processCategory(ProcessKind kind, EmiStack icon) {
        return new GalacticraftEmiRecipeCategory(kind.id(), icon, kind.titleKey);
    }

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(FABRICATION);
        registry.addCategory(COMPRESSING);
        registry.addCategory(ELECTRIC_COMPRESSING);
        registry.addCategory(ELECTRIC_SMELTING);
        registry.addCategory(ELECTRIC_BLASTING);
        registry.addCategory(CANNING);
        registry.addCategory(THERMAL_DESORPTION);
        registry.addCategory(CENTRIFUGE);
        registry.addCategory(FUSION_REACTOR);
        registry.addCategory(FUSION_CELL_SYNTHESIS);
        registry.addCategory(METALLURGIC_INFUSING);
        registry.addCategory(CHEMICAL_LEACHING);
        registry.addCategory(COMPOSITE_AUTOCLAVE_CATEGORY);
        registry.addCategory(ELECTROLYTIC);
        registry.addCategory(SABATIER);
        registry.addCategory(GAS_PRESSURIZATION);
        registry.addCategory(REFINING);
        registry.addCategory(WATER_PURIFICATION);
        registry.addCategory(ATMOSPHERIC_FRACTIONATION);
        registry.addCategory(PART_ASSEMBLER_CATEGORY);
        registry.addCategory(TELEMETRY_ANALYSIS);
        registry.addCategory(VEHICLE_FABRICATOR);
        registry.addCategory(AERO_REFURBISHMENT);
        registry.addCategory(ZERO_G_RESEARCH);
        registry.addCategory(MULTIBLOCK_ASSEMBLY);
        registry.addCategory(ALLOY_SMELTING);

        registry.addWorkstation(FABRICATION, CIRCUIT_FABRICATOR);
        registry.addWorkstation(COMPRESSING, COMPRESSOR);
        registry.addWorkstation(ELECTRIC_COMPRESSING, ELECTRIC_COMPRESSOR);
        registry.addWorkstation(ELECTRIC_SMELTING, ELECTRIC_FURNACE);
        registry.addWorkstation(ELECTRIC_BLASTING, ELECTRIC_ARC_FURNACE);
        registry.addWorkstation(CANNING, FOOD_CANNER);
        registry.addWorkstation(VanillaEmiRecipeCategories.FUEL, COMPRESSOR);
        registry.addWorkstation(VanillaEmiRecipeCategories.FUEL, COAL_GENERATOR);

        registry.addWorkstation(THERMAL_DESORPTION, REGOLITH_THERMAL_DESORBER);
        registry.addWorkstation(THERMAL_DESORPTION, METALLURGY_CORE);
        registry.addWorkstation(CENTRIFUGE, ISOTOPIC_CENTRIFUGE);
        registry.addWorkstation(FUSION_REACTOR, HELIUM3_FUSION_REACTOR);
        registry.addWorkstation(FUSION_CELL_SYNTHESIS, FUSION_CELL_SYNTHESIZER);
        registry.addWorkstation(METALLURGIC_INFUSING, VACUUM_METALLURGIC_INFUSER);
        registry.addWorkstation(METALLURGIC_INFUSING, METALLURGY_CORE);
        registry.addWorkstation(CHEMICAL_LEACHING, CHEMICAL_LEACHING_PLANT);
        registry.addWorkstation(CHEMICAL_LEACHING, CHEMISTRY_CORE);
        registry.addWorkstation(COMPOSITE_AUTOCLAVE_CATEGORY, COMPOSITE_AUTOCLAVE);
        registry.addWorkstation(COMPOSITE_AUTOCLAVE_CATEGORY, METALLURGY_CORE);
        registry.addWorkstation(ELECTROLYTIC, ELECTROLYTIC_SEPARATOR);
        registry.addWorkstation(SABATIER, SABATIER_CHEMICAL_REACTOR);
        registry.addWorkstation(SABATIER, CHEMISTRY_CORE);
        registry.addWorkstation(GAS_PRESSURIZATION, CRYOGENIC_GAS_PLANT);
        registry.addWorkstation(GAS_PRESSURIZATION, CHEMISTRY_CORE);
        registry.addWorkstation(GAS_PRESSURIZATION, OXYGEN_COMPRESSOR);
        registry.addWorkstation(REFINING, REFINERY);
        registry.addWorkstation(REFINING, CHEMISTRY_CORE);
        registry.addWorkstation(WATER_PURIFICATION, WATER_PURIFIER);
        registry.addWorkstation(ATMOSPHERIC_FRACTIONATION, CRYOGENIC_GAS_PLANT);
        registry.addWorkstation(ATMOSPHERIC_FRACTIONATION, CHEMISTRY_CORE);
        registry.addWorkstation(ALLOY_SMELTING, INDUSTRIAL_ARC_FURNACE);
        registry.addWorkstation(ALLOY_SMELTING, VACUUM_METALLURGIC_INFUSER);
        registry.addWorkstation(ALLOY_SMELTING, METALLURGY_CORE);
        registry.addWorkstation(MULTIBLOCK_ASSEMBLY, STANDARD_WRENCH);
        registry.addWorkstation(MULTIBLOCK_ASSEMBLY, METALLURGY_CORE);
        registry.addWorkstation(MULTIBLOCK_ASSEMBLY, CHEMISTRY_CORE);
        registry.addWorkstation(MULTIBLOCK_ASSEMBLY, EmiStack.of(GCBlocks.MACHINING_CORE));
        registry.addWorkstation(MULTIBLOCK_ASSEMBLY, EmiStack.of(GCBlocks.PROPULSION_CORE));
        registry.addWorkstation(MULTIBLOCK_ASSEMBLY, EmiStack.of(GCBlocks.SCIENCE_CORE));
        registry.addWorkstation(PART_ASSEMBLER_CATEGORY, PART_ASSEMBLER);
        registry.addWorkstation(TELEMETRY_ANALYSIS, TELEMETRY_ANALYZER);
        registry.addWorkstation(VEHICLE_FABRICATOR, VEHICLE_CHASSIS_BENCH);
        registry.addWorkstation(VEHICLE_FABRICATOR, VEHICLE_PROPULSION_BENCH);
        registry.addWorkstation(VEHICLE_FABRICATOR, VEHICLE_LOCOMOTION_BENCH);
        registry.addWorkstation(VEHICLE_FABRICATOR, VEHICLE_ACCESSORIES_BENCH);
        registry.addWorkstation(VEHICLE_FABRICATOR, VEHICLE_PART_FABRICATOR);
        registry.addWorkstation(AERO_REFURBISHMENT, AERO_REFURBISHMENT_BENCH);
        registry.addWorkstation(ZERO_G_RESEARCH, ZERO_G_RESEARCH_CHAMBER);

        // EMI can't group stacks, so only show the clear variant of each colored pipe in the index
        for (Block block : PipeColorVariants.colored()) {
            registry.removeEmiStacks(EmiStack.of(block));
        }

        registry.setDefaultComparison(GCItems.MULTIBLOCK_PREVIEW,
                Comparison.compareData(stack -> stack.get(GCDataComponents.MULTIBLOCK_ID)));
        for (ItemStack preview : IndustrialMultiblockPreviewItem.allStacks()) {
            registry.addEmiStack(EmiStack.of(preview));
        }

        Comparison rocketPartComparison = Comparison.compareData(stack -> stack.get(GCDataComponents.ROCKET_PART_CONFIG));
        registry.setDefaultComparison(GCBlocks.ROCKET_PART_COMMAND.asItem(), rocketPartComparison);
        registry.setDefaultComparison(GCBlocks.ROCKET_PART_ENGINE.asItem(), rocketPartComparison);
        registry.setDefaultComparison(GCBlocks.ROCKET_PART_TANK.asItem(), rocketPartComparison);
        registry.setDefaultComparison(GCBlocks.ROCKET_PART_ADAPTER.asItem(), rocketPartComparison);
        registry.setDefaultComparison(GCBlocks.ROCKET_PART_PAYLOAD.asItem(), rocketPartComparison);
        registry.setDefaultComparison(GCBlocks.ROCKET_PART_UTILITY.asItem(), rocketPartComparison);

        Comparison alloyComparison = Comparison.compareData(stack -> stack.get(GCDataComponents.ALLOY_FORMULATION));
        for (var item : List.of(
                GCItems.STEEL_INGOT, GCItems.BRONZE_INGOT, GCItems.ALUMINUM_INGOT, GCItems.METEORIC_IRON_INGOT,
                GCItems.DESH_INGOT, GCItems.LEAD_INGOT, GCItems.TITANIUM_INGOT, GCItems.NIOBIUM_INGOT,
                GCItems.FERRONIOBIUM_INGOT, GCItems.PALLADIUM_INGOT, GCItems.MAGNESIUM_INGOT,
                GCItems.COMPRESSED_STEEL, GCItems.COMPRESSED_BRONZE, GCItems.COMPRESSED_ALUMINUM,
                GCItems.COMPRESSED_METEORIC_IRON, GCItems.COMPRESSED_DESH, GCItems.COMPRESSED_LEAD,
                GCItems.COMPRESSED_TITANIUM, GCItems.COMPRESSED_NIOBIUM, GCItems.COMPRESSED_FERRONIOBIUM,
                GCItems.COMPRESSED_PALLADIUM, GCItems.COMPRESSED_MAGNESIUM, GCItems.CARBON_FIBER_PLATE
        )) {
            registry.setDefaultComparison(item, alloyComparison);
        }
        registry.addRecipe(new dev.emi.emi.api.recipe.EmiInfoRecipe(
                List.of(
                        EmiStack.of(GCBlocks.METALLURGY_CORE),
                        EmiStack.of(GCBlocks.INDUSTRIAL_ROLLING_PRESS),
                        EmiStack.of(GCItems.STEEL_INGOT),
                        EmiStack.of(GCItems.BRONZE_INGOT)
                ),
                List.of(net.minecraft.network.chat.Component.translatable("jei.galacticraft.alloy_formulation_guide")),
                Constant.id("alloy_formulation_guide")
        ));

        registry.addRecipeHandler(GCMenuTypes.CIRCUIT_FABRICATOR,
                new MachineRecipeHandler<>(
                        FABRICATION,
                        new int[]{
                                CircuitFabricatorBlockEntity.DIAMOND_SLOT,
                                CircuitFabricatorBlockEntity.SILICON_SLOT_1,
                                CircuitFabricatorBlockEntity.SILICON_SLOT_2,
                                CircuitFabricatorBlockEntity.REDSTONE_SLOT,
                                CircuitFabricatorBlockEntity.INPUT_SLOT
                        },
                        CircuitFabricatorBlockEntity.OUTPUT_SLOT + 1
                )
        );
        registry.addRecipeHandler(GCMenuTypes.COMPRESSOR,
                new MachineRecipeHandler<>(
                        COMPRESSING,
                        IntStream.range(
                                CompressorBlockEntity.INPUT_SLOTS,
                                CompressorBlockEntity.INPUT_SLOTS + CompressorBlockEntity.INPUT_LENGTH
                        ).toArray(),
                        CompressorBlockEntity.OUTPUT_SLOT + 1
                )
        );
        registry.addRecipeHandler(GCMenuTypes.ELECTRIC_COMPRESSOR,
                new MachineRecipeHandler<>(
                        ELECTRIC_COMPRESSING,
                        IntStream.range(
                                ElectricCompressorBlockEntity.INPUT_SLOTS,
                                ElectricCompressorBlockEntity.INPUT_SLOTS + ElectricCompressorBlockEntity.INPUT_LENGTH
                        ).toArray(),
                        ElectricCompressorBlockEntity.OUTPUT_SLOTS + ElectricCompressorBlockEntity.OUTPUT_LENGTH
                )
        );
        registry.addRecipeHandler(GCMenuTypes.ELECTRIC_FURNACE,
                new MachineRecipeHandler<>(
                        ELECTRIC_SMELTING,
                        new int[]{ElectricFurnaceBlockEntity.INPUT_SLOT},
                        ElectricFurnaceBlockEntity.OUTPUT_SLOT + 1
                )
        );
        registry.addRecipeHandler(GCMenuTypes.ELECTRIC_ARC_FURNACE,
                new MachineRecipeHandler<>(
                        ELECTRIC_BLASTING,
                        new int[]{ElectricArcFurnaceBlockEntity.INPUT_SLOT},
                        ElectricArcFurnaceBlockEntity.OUTPUT_SLOTS + ElectricArcFurnaceBlockEntity.OUTPUT_LENGTH
                )
        );
        registry.addRecipeHandler(GCMenuTypes.FOOD_CANNER,
                new MachineRecipeHandler<>(
                        CANNING,
                        IntStream.range(
                                FoodCannerBlockEntity.INPUT_SLOT,
                                FoodCannerBlockEntity.INPUT_SLOT + FoodCannerBlockEntity.INPUT_LENGTH
                        ).toArray(),
                        FoodCannerBlockEntity.OUTPUT_SLOT + 1
                )
        );

        RecipeManager manager = registry.getRecipeManager();

        for (RecipeHolder<FabricationRecipe> recipe : manager.getAllRecipesFor(GCRecipes.FABRICATION_TYPE)) {
            registry.addRecipe(new FabricationEmiRecipe(recipe));
        }

        for (RecipeHolder<CompressingRecipe> recipe : manager.getAllRecipesFor(GCRecipes.COMPRESSING_TYPE)) {
            boolean nonEmpty = true;
            for (Ingredient ingredient : recipe.value().getIngredients()) {
                if (ingredient.isEmpty()) {
                    nonEmpty = false;
                    break;
                }
            }
            if (nonEmpty) {
                registry.addRecipe(new CompressingEmiRecipe(recipe));
                registry.addRecipe(new ElectricCompressingEmiRecipe(recipe));
            }
        }

        for (RecipeHolder<SmeltingRecipe> recipe : manager.getAllRecipesFor(RecipeType.SMELTING)) {
            registry.addRecipe(new ElectricSmeltingEmiRecipe(recipe));
        }

        for (RecipeHolder<BlastingRecipe> recipe : manager.getAllRecipesFor(RecipeType.BLASTING)) {
            registry.addRecipe(new ElectricBlastingEmiRecipe(recipe));
        }

        for (RecipeHolder<ThermalDesorptionRecipe> r : manager.getAllRecipesFor(GCRecipes.THERMAL_DESORPTION_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(THERMAL_DESORPTION, AerospaceRecipeCatalog.fromThermalDesorption(r.id(), r.value()), false));
        }
        registry.addRecipe(new AerospaceProcessEmiRecipe(CENTRIFUGE, AerospaceRecipeCatalog.isotopicGasSplitEntry(), true));
        for (RecipeHolder<CentrifugeRecipe> r : manager.getAllRecipesFor(GCRecipes.CENTRIFUGE_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(CENTRIFUGE, AerospaceRecipeCatalog.fromCentrifuge(r.id(), r.value()), false));
        }
        for (RecipeHolder<FusionReactorRecipe> r : manager.getAllRecipesFor(GCRecipes.FUSION_REACTOR_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(FUSION_REACTOR, AerospaceRecipeCatalog.fromFusionReactor(r.id(), r.value()), false));
        }
        for (RecipeHolder<FusionCellRecipe> r : manager.getAllRecipesFor(GCRecipes.FUSION_CELL_SYNTHESIS_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(FUSION_CELL_SYNTHESIS, AerospaceRecipeCatalog.fromFusionCellSynthesis(r.id(), r.value()), false));
        }
        for (RecipeHolder<MetallurgicInfusingRecipe> r : manager.getAllRecipesFor(GCRecipes.METALLURGIC_INFUSING_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(METALLURGIC_INFUSING, AerospaceRecipeCatalog.fromMetallurgicInfusing(r.id(), r.value()), false));
        }
        for (RecipeHolder<ChemicalLeachingRecipe> r : manager.getAllRecipesFor(GCRecipes.CHEMICAL_LEACHING_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(CHEMICAL_LEACHING, AerospaceRecipeCatalog.fromChemicalLeaching(r.id(), r.value()), false));
        }
        for (RecipeHolder<CompositeAutoclaveRecipe> r : manager.getAllRecipesFor(GCRecipes.COMPOSITE_AUTOCLAVE_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(COMPOSITE_AUTOCLAVE_CATEGORY, AerospaceRecipeCatalog.fromCompositeAutoclave(r.id(), r.value()), false));
        }
        for (RecipeHolder<ElectrolyticRecipe> r : manager.getAllRecipesFor(GCRecipes.ELECTROLYTIC_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(ELECTROLYTIC, AerospaceRecipeCatalog.fromElectrolytic(r.id(), r.value()), false));
        }
        for (RecipeHolder<SabatierRecipe> r : manager.getAllRecipesFor(GCRecipes.SABATIER_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(SABATIER, AerospaceRecipeCatalog.fromSabatier(r.id(), r.value()), false));
        }
        for (RecipeHolder<PartAssemblerRecipe> r : manager.getAllRecipesFor(GCRecipes.PART_ASSEMBLER_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(PART_ASSEMBLER_CATEGORY, AerospaceRecipeCatalog.fromPartAssembler(r.id(), r.value()), false));
        }
        for (RecipeHolder<TelemetryAnalysisRecipe> r : manager.getAllRecipesFor(GCRecipes.TELEMETRY_ANALYSIS_TYPE)) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(TELEMETRY_ANALYSIS, AerospaceRecipeCatalog.fromTelemetryAnalysis(r.id(), r.value()), false));
        }

        for (ProcessEntry entry : AerospaceRecipeCatalog.gasPressurizationEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(GAS_PRESSURIZATION, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.refineryEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(REFINING, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.waterPurificationEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(WATER_PURIFICATION, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.atmosphericFractionationEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(ATMOSPHERIC_FRACTIONATION, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.vehicleFabricatorEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(VEHICLE_FABRICATOR, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.aeroRefurbishmentEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(AERO_REFURBISHMENT, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.zeroGResearchEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(ZERO_G_RESEARCH, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.multiblockAssemblyEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(MULTIBLOCK_ASSEMBLY, entry, true));
        }
        for (ProcessEntry entry : AerospaceRecipeCatalog.alloySmeltingEntries()) {
            registry.addRecipe(new AerospaceProcessEmiRecipe(ALLOY_SMELTING, entry, true));
        }

        for (ItemStack cannedFood : CannedFoodItem.getDefaultCannedFoods()) {
            registry.addRecipe(new CanningEmiRecipe(cannedFood));
        }

        registry.addRecipe(new EmiCraftingRecipe(
                EmergencyKitItem.getContents(DyeColor.RED).stream()
                        .map(itemStack -> itemStack.getItem() instanceof ParachuteItem
                                ? EmiIngredient.of(GCItemTags.PARACHUTES)
                                : EmiStack.of(itemStack))
                        .collect(Collectors.toList()),
                EmiStack.of(GCItems.EMERGENCY_KIT),
                Constant.id("/" + Constant.Recipe.Serializer.EMERGENCY_KIT),
                true
        ));

        ItemStack emptyRcs = new ItemStack(GCItems.EVA_RCS_TANK);
        ItemStack emptyN2 = new ItemStack(GCItems.NITROGEN_TANK);
        ItemStack fullN2 = NitrogenTankItem.createFilled();
        ItemStack n2Can = RcsRefillRecipe.filledNitrogenCanister();
        ItemStack o2Can = RcsRefillRecipe.filledOxygenCanister();
        ItemStack fullRcsN2 = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.NITROGEN);
        ItemStack fullRcsO2 = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.OXYGEN);
        registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(emptyRcs), EmiStack.of(n2Can)), EmiStack.of(fullRcsN2), Constant.id("/rcs_refill_n2_canister"), true));
        registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(emptyRcs), EmiStack.of(fullN2)), EmiStack.of(fullRcsN2), Constant.id("/rcs_refill_n2_tank"), true));
        registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(emptyRcs), EmiStack.of(o2Can)), EmiStack.of(fullRcsO2), Constant.id("/rcs_refill_o2_canister"), true));
        registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(emptyN2), EmiStack.of(n2Can)), EmiStack.of(fullN2), Constant.id("/nitrogen_tank_refill"), true));

        for (DyeColor color : DyeColor.values()) {
            registry.addRecipe(new FlagEmiRecipe(color));
        }

        addWorldInteraction(registry);
    }

    private static void addWorldInteraction(EmiRegistry registry) {
        addPipeDyeing(registry, "glass_fluid_pipe", GCBlocks.GLASS_FLUID_PIPES);
        addPipeDyeing(registry, "sealable_fluid_pipe", GCBlocks.SEALABLE_FLUID_PIPES);

        registry.addRecipe(
                EmiWorldInteractionRecipe.builder()
                        .id(Constant.id("/world/cauldron_washing/parachute"))
                        .leftInput(EmiIngredient.of(Ingredient.of(GCItems.DYED_PARACHUTES.colorMap().values().stream().map(Item::getDefaultInstance))))
                        .rightInput(EmiStack.of(Items.CAULDRON), true)
                        .rightInput(EmiStack.of(Fluids.WATER, FluidConstants.BOTTLE), false)
                        .output(EmiStack.of(GCItems.PARACHUTE))
                        .supportsRecipeTree(false)
                        .build()
        );
    }

    /**
     * Shows dyeing a pipe of any color with a dye, and washing it back to clear with a wet sponge.
     */
    private static void addPipeDyeing(EmiRegistry registry, String name, Map<PipeColor, Block> pipes) {
        ResourceLocation pipeInteraction = Constant.id("/world/" + name + "/");
        pipes.forEach((pipeColor, block) -> {
            Ingredient dye = pipeColor.dye();
            Item pipe = block.asItem();
            registry.addRecipe(
                    EmiWorldInteractionRecipe.builder()
                            .id(pipeInteraction.withSuffix(pipeColor.getName()))
                            .leftInput(EmiIngredient.of(Ingredient.of(pipes.values().stream().filter(other -> other != block).map(ItemStack::new))))
                            .rightInput(dye != null ? EmiIngredient.of(dye) : EmiStack.of(Items.WET_SPONGE), dye == null)
                            .output(EmiStack.of(pipe))
                            .supportsRecipeTree(false)
                            .build()
            );
        });
    }
}
