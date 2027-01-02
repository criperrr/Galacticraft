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

package dev.galacticraft.mod.compat.recipe;

import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.vehicle.VehicleBenchCategory;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.alloy.AlloyBaseSpec;
import dev.galacticraft.mod.alloy.AlloyDopantSpec;
import dev.galacticraft.mod.alloy.AlloyRegistry;
import dev.galacticraft.mod.alloy.CanonicalAlloySpec;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.machine.AeroRefurbishmentBenchBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.WaterPurifierBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ZeroGResearchChamberBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem;
import dev.galacticraft.mod.content.item.NitrogenTankItem;
import dev.galacticraft.mod.content.vehicle.VehicleFabricatorRecipes;
import dev.galacticraft.mod.recipe.CentrifugeRecipe;
import dev.galacticraft.mod.recipe.ChemicalLeachingRecipe;
import dev.galacticraft.mod.recipe.CompositeAutoclaveRecipe;
import dev.galacticraft.mod.recipe.ElectrolyticRecipe;
import dev.galacticraft.mod.recipe.FusionCellRecipe;
import dev.galacticraft.mod.recipe.FusionReactorRecipe;
import dev.galacticraft.mod.recipe.MetallurgicInfusingRecipe;
import dev.galacticraft.mod.recipe.PartAssemblerRecipe;
import dev.galacticraft.mod.recipe.SabatierRecipe;
import dev.galacticraft.mod.recipe.TelemetryAnalysisRecipe;
import dev.galacticraft.mod.recipe.ThermalDesorptionRecipe;
import dev.galacticraft.mod.util.FluidUtil;
import dev.galacticraft.mod.util.Translations.RecipeCategory;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Common, server-safe single source of truth for all Galacticraft 5 machine processes displayed across
 * REI, JEI, and EMI. Contains zero client-only imports so dedicated servers can safely reference category
 * definitions and process descriptors.
 */
public final class AerospaceRecipeCatalog {
    private static final ThreadLocal<DecimalFormat> DEC_1 =
            ThreadLocal.withInitial(() -> new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT)));

    private AerospaceRecipeCatalog() {
    }

    /**
     * Canonical layout and machine archetype for modern Galacticraft 5 process categories.
     */
    public enum ProcessKind {
        THERMAL_DESORPTION(Constant.Recipe.THERMAL_DESORPTION, RecipeCategory.THERMAL_DESORPTION, 208, 112),
        ISOTOPIC_CENTRIFUGE(Constant.Recipe.CENTRIFUGE, RecipeCategory.CENTRIFUGE, 208, 112),
        FUSION_REACTOR(Constant.Recipe.FUSION_REACTOR, RecipeCategory.FUSION_REACTOR, 208, 112),
        FUSION_CELL_SYNTHESIS(Constant.Recipe.FUSION_CELL_SYNTHESIS, RecipeCategory.FUSION_CELL_SYNTHESIS, 206, 112),
        METALLURGIC_INFUSING(Constant.Recipe.METALLURGIC_INFUSING, RecipeCategory.METALLURGIC_INFUSING, 206, 112),
        CHEMICAL_LEACHING(Constant.Recipe.CHEMICAL_LEACHING, RecipeCategory.CHEMICAL_LEACHING, 206, 112),
        COMPOSITE_AUTOCLAVE(Constant.Recipe.COMPOSITE_AUTOCLAVE, RecipeCategory.COMPOSITE_AUTOCLAVE, 206, 112),
        ELECTROLYTIC(Constant.Recipe.ELECTROLYTIC, RecipeCategory.ELECTROLYTIC, 208, 112),
        SABATIER(Constant.Recipe.SABATIER, RecipeCategory.SABATIER, 208, 112),
        GAS_PRESSURIZATION("gas_pressurization", RecipeCategory.GAS_PRESSURIZATION, 192, 112),
        REFINING("refining", RecipeCategory.REFINING, 188, 112),
        WATER_PURIFICATION("water_purification", RecipeCategory.WATER_PURIFICATION, 204, 112),
        ATMOSPHERIC_FRACTIONATION("atmospheric_fractionation", RecipeCategory.ATMOSPHERIC_FRACTIONATION, 208, 112),
        PART_ASSEMBLER("part_assembler", RecipeCategory.PART_ASSEMBLER, 208, 112),
        TELEMETRY_ANALYSIS("telemetry_analysis", RecipeCategory.TELEMETRY_ANALYSIS, 206, 112),
        VEHICLE_FABRICATOR("vehicle_fabricator", RecipeCategory.VEHICLE_FABRICATOR, 208, 112),
        AERO_REFURBISHMENT("aero_refurbishment", RecipeCategory.AERO_REFURBISHMENT, 206, 112),
        ZERO_G_RESEARCH("zero_g_research", RecipeCategory.ZERO_G_RESEARCH, 206, 112),
        MULTIBLOCK_ASSEMBLY("multiblock_assembly", RecipeCategory.MULTIBLOCK_ASSEMBLY, 210, 112),
        ALLOY_SMELTING("alloy_smelting", RecipeCategory.ALLOY_SMELTING, 206, 112);

        public final String idPath;
        public final String titleKey;
        public final int width;
        public final int height;

        ProcessKind(String idPath, String titleKey, int width, int height) {
            this.idPath = idPath;
            this.titleKey = titleKey;
            this.width = width;
            this.height = height;
        }

        public @NotNull ResourceLocation id() {
            return Constant.id(this.idPath);
        }

        public @NotNull Component title() {
            return Component.translatable(this.titleKey);
        }

        public @NotNull Block iconBlock() {
            return switch (this) {
                case THERMAL_DESORPTION -> GCBlocks.METALLURGY_CORE;
                case ISOTOPIC_CENTRIFUGE -> GCBlocks.ISOTOPIC_CENTRIFUGE;
                case FUSION_REACTOR -> GCBlocks.HELIUM3_FUSION_REACTOR;
                case FUSION_CELL_SYNTHESIS -> GCBlocks.FUSION_CELL_SYNTHESIZER;
                case METALLURGIC_INFUSING -> GCBlocks.METALLURGY_CORE;
                case CHEMICAL_LEACHING -> GCBlocks.CHEMISTRY_CORE;
                case COMPOSITE_AUTOCLAVE -> GCBlocks.METALLURGY_CORE;
                case ELECTROLYTIC -> GCBlocks.ELECTROLYTIC_SEPARATOR;
                case SABATIER -> GCBlocks.CHEMISTRY_CORE;
                case GAS_PRESSURIZATION -> GCBlocks.CHEMISTRY_CORE;
                case REFINING -> GCBlocks.CHEMISTRY_CORE;
                case WATER_PURIFICATION -> GCBlocks.WATER_PURIFIER;
                case ATMOSPHERIC_FRACTIONATION -> GCBlocks.CHEMISTRY_CORE;
                case PART_ASSEMBLER -> GCBlocks.ROCKET_WORKBENCH;
                case TELEMETRY_ANALYSIS -> GCBlocks.TELEMETRY_ANALYZER;
                case VEHICLE_FABRICATOR -> GCBlocks.CHASSIS_BENCH;
                case AERO_REFURBISHMENT -> GCBlocks.AERO_REFURBISHMENT_BENCH;
                case ZERO_G_RESEARCH -> GCBlocks.ZERO_G_RESEARCH_CHAMBER;
                case MULTIBLOCK_ASSEMBLY -> GCBlocks.METALLURGY_CORE;
                case ALLOY_SMELTING -> GCBlocks.METALLURGY_CORE;
            };
        }

        /**
         * Returns the exact icon {@link ItemStack} for category tabs in JEI, REI, and EMI.
         * Multiblock process categories return their dedicated 3D miniature blueprint stack so each
         * tab is immediately recognizable instead of repeating a generic Core block icon.
         */
        public @NotNull ItemStack iconStack() {
            return switch (this) {
                case THERMAL_DESORPTION -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID);
                case METALLURGIC_INFUSING -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID);
                case CHEMICAL_LEACHING -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CHEMICAL_LEACHING_PLANT_ID);
                case COMPOSITE_AUTOCLAVE -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID);
                case SABATIER -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID);
                case REFINING -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.REFINERY_ID);
                case GAS_PRESSURIZATION, ATMOSPHERIC_FRACTIONATION -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID);
                case ALLOY_SMELTING -> IndustrialMultiblockPreviewItem.createStack(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
                case MULTIBLOCK_ASSEMBLY -> new ItemStack(GCItems.STANDARD_WRENCH);
                default -> new ItemStack(this.iconBlock());
            };
        }
    }

    /**
     * Fluid quantity in millibuckets (mB) and Fabric droplets.
     */
    public record FluidAmount(@NotNull Fluid fluid, long mb) {
        public long droplets() {
            return Math.max(1L, this.mb * FluidUtil.MILLIBUCKET);
        }

        public boolean isEmpty() {
            return this.fluid == Fluids.EMPTY || this.mb <= 0L;
        }
    }

    /**
     * Universal immutable recipe model shared by REI, JEI, and EMI for all 17 modern aerospace process
     * categories. Every viewer places slots/tanks at the exact positions defined by {@link ProcessKind}.
     */
    public record ProcessEntry(
            @NotNull ProcessKind kind,
            @NotNull ResourceLocation recipeId,
            @NotNull List<Ingredient> itemInputs,
            @NotNull List<Integer> itemInputCounts,
            @NotNull List<FluidAmount> fluidInputs,
            @NotNull List<Ingredient> catalysts,
            @NotNull List<ItemStack> itemOutputs,
            @NotNull List<FluidAmount> fluidOutputs,
            int processingTicks,
            @NotNull Component footer,
            @NotNull List<Component> cadLines,
            int gridWidth,
            int gridHeight
    ) {
        public int inputCount(int index) {
            return index >= 0 && index < this.itemInputCounts.size() ? Math.max(1, this.itemInputCounts.get(index)) : 1;
        }
    }

    public static @NotNull String formatSeconds(int ticks) {
        return DEC_1.get().format(Math.max(0.05D, ticks / 20.0D));
    }

    public static @NotNull String formatNumber(double value) {
        return DEC_1.get().format(value);
    }

    // -------------------------------------------------------------------------
    // Converters from RecipeManager recipes
    // -------------------------------------------------------------------------

    public static @NotNull ProcessEntry fromThermalDesorption(@NotNull ResourceLocation id, @NotNull ThermalDesorptionRecipe recipe) {
        List<ItemStack> outItems = new ArrayList<>(2);
        if (!recipe.getPrimaryByproduct().isEmpty()) {
            outItems.add(recipe.getPrimaryByproduct().copy());
        }
        if (!recipe.getSecondaryByproduct().isEmpty()) {
            outItems.add(recipe.getSecondaryByproduct().copy());
        }
        Component footer = Component.literal(">700\u00B0C | " + recipe.getGasAmountMb() + " mB SV | " + formatSeconds(recipe.getProcessingTime()) + "s");
        return new ProcessEntry(
                ProcessKind.THERMAL_DESORPTION,
                id,
                List.of(recipe.getIngredient()),
                List.of(1),
                List.of(),
                List.of(),
                outItems,
                List.of(new FluidAmount(Gases.SOLAR_VOLATILE_GAS, recipe.getGasAmountMb())),
                recipe.getProcessingTime(),
                footer,
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromCentrifuge(@NotNull ResourceLocation id, @NotNull CentrifugeRecipe recipe) {
        List<FluidAmount> outFluids = new ArrayList<>(1);
        Fluid gas = recipe.getOutputGas();
        if (gas != null && gas != Fluids.EMPTY && recipe.getOutputGasMb() > 0L) {
            outFluids.add(new FluidAmount(gas, recipe.getOutputGasMb()));
        }
        List<ItemStack> outItems = new ArrayList<>(1);
        if (!recipe.getOutputItem().isEmpty()) {
            outItems.add(recipe.getOutputItem().copy());
        }
        Component footer = !outFluids.isEmpty()
                ? Component.literal("40k RPM | " + recipe.getOutputGasMb() + "mB | " + formatSeconds(recipe.getProcessingTime()) + "s")
                : Component.literal("40k RPM | " + formatSeconds(recipe.getProcessingTime()) + "s | 120 GJ/t");
        return new ProcessEntry(
                ProcessKind.ISOTOPIC_CENTRIFUGE,
                id,
                List.of(recipe.getIngredient()),
                List.of(1),
                List.of(),
                List.of(Ingredient.of(GCItems.SUPERCONDUCTING_COIL)),
                outItems,
                outFluids,
                recipe.getProcessingTime(),
                footer,
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry isotopicGasSplitEntry() {
        return new ProcessEntry(
                ProcessKind.ISOTOPIC_CENTRIFUGE,
                Constant.id("isotopic_centrifuge/solar_volatile_split"),
                List.of(),
                List.of(),
                List.of(new FluidAmount(Gases.SOLAR_VOLATILE_GAS, 50L)),
                List.of(Ingredient.of(GCItems.SUPERCONDUCTING_COIL)),
                List.of(),
                List.of(new FluidAmount(Gases.HELIUM_3, 20L), new FluidAmount(Gases.HELIUM, 30L)),
                80,
                Component.translatable("ui.galacticraft.recipe.centrifuge_gas_footer"),
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromFusionReactor(@NotNull ResourceLocation id, @NotNull FusionReactorRecipe recipe) {
        List<FluidAmount> inFluids = new ArrayList<>(2);
        if (recipe.getPrimaryGas() != Fluids.EMPTY && recipe.getPrimaryGasMb() > 0L) {
            inFluids.add(new FluidAmount(recipe.getPrimaryGas(), recipe.getPrimaryGasMb()));
        }
        if (recipe.getSecondaryGas() != Fluids.EMPTY && recipe.getSecondaryGasMb() > 0L) {
            inFluids.add(new FluidAmount(recipe.getSecondaryGas(), recipe.getSecondaryGasMb()));
        }
        ItemStack outCell = recipe.getResultItem(null);
        List<ItemStack> outItems = outCell.isEmpty() ? List.of() : List.of(outCell.copy());
        Component footer = Component.translatable(
                "ui.galacticraft.recipe.fusion_footer",
                recipe.getEnergyPerTick() + "-" + (recipe.getEnergyPerTick() * 2L),
                350
        );
        return new ProcessEntry(
                ProcessKind.FUSION_REACTOR,
                id,
                List.of(),
                List.of(),
                inFluids,
                List.of(Ingredient.of(GCItems.SUPERCONDUCTING_COIL)),
                outItems,
                List.of(),
                Math.max(40, recipe.getCycleTicks()),
                footer,
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromFusionCellSynthesis(@NotNull ResourceLocation id, @NotNull FusionCellRecipe recipe) {
        List<Ingredient> ingredients = recipe.getIngredients();
        List<Integer> counts = new ArrayList<>(ingredients.size());
        for (int i = 0; i < ingredients.size(); i++) {
            counts.add(1);
        }
        Component footer = Component.literal(recipe.getEnergyPerTick() + " gJ/t | " + formatSeconds(recipe.getProcessingTime()) + "s");
        return new ProcessEntry(
                ProcessKind.FUSION_CELL_SYNTHESIS,
                id,
                ingredients,
                counts,
                List.of(),
                List.of(),
                List.of(recipe.getResult().copy()),
                List.of(),
                recipe.getProcessingTime(),
                footer,
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromMetallurgicInfusing(@NotNull ResourceLocation id, @NotNull MetallurgicInfusingRecipe recipe) {
        Ingredient agent = Ingredient.of(VacuumMetallurgicInfuserBlockEntity.representativeAgentItem(recipe.getInfusionType()));
        String agentLabel = VacuumMetallurgicInfuserBlockEntity.idToDisplayName(
                VacuumMetallurgicInfuserBlockEntity.typeToId(recipe.getInfusionType()));
        Component footer = Component.literal(agentLabel + " " + recipe.getInfusionAmount() + "u | 60 GJ/t | " + formatSeconds(recipe.getProcessingTime()) + "s");
        return new ProcessEntry(
                ProcessKind.METALLURGIC_INFUSING,
                id,
                List.of(agent, recipe.getBaseIngredient()),
                List.of(1, 1),
                List.of(),
                List.of(),
                List.of(recipe.getResult().copy()),
                List.of(),
                recipe.getProcessingTime(),
                footer,
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromChemicalLeaching(@NotNull ResourceLocation id, @NotNull ChemicalLeachingRecipe recipe) {
        List<ItemStack> outItems = new ArrayList<>(2);
        outItems.add(recipe.getPrimaryOutput().copy());
        if (!recipe.getByproductOutput().isEmpty()) {
            outItems.add(recipe.getByproductOutput().copy());
        }
        String bonus = recipe.getByproductOutput().isEmpty()
                ? ""
                : (" | +" + Math.round(recipe.getByproductChance() * 100.0F) + "%");
        Component footer = Component.literal(recipe.getFluidAmountMb() + "mB | 90 GJ/t" + bonus);
        return new ProcessEntry(
                ProcessKind.CHEMICAL_LEACHING,
                id,
                List.of(recipe.getOreIngredient()),
                List.of(1),
                List.of(new FluidAmount(recipe.getFluid(), recipe.getFluidAmountMb())),
                List.of(),
                outItems,
                List.of(),
                recipe.getProcessingTime(),
                footer,
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromCompositeAutoclave(@NotNull ResourceLocation id, @NotNull CompositeAutoclaveRecipe recipe) {
        List<Ingredient> inputs = new ArrayList<>(recipe.getIngredients());
        List<Integer> counts = new ArrayList<>(inputs.size());
        for (int i = 0; i < inputs.size(); i++) {
            counts.add(1);
        }
        Component footer = Component.literal(recipe.getTargetTemperature() + "\u00B0C | " + recipe.getTargetPressureBar() + " bar | 80 GJ/t");
        return new ProcessEntry(
                ProcessKind.COMPOSITE_AUTOCLAVE,
                id,
                inputs,
                counts,
                List.of(),
                List.of(),
                List.of(recipe.getResult().copy()),
                List.of(),
                recipe.getProcessingTime(),
                footer,
                List.of(),
                2,
                2
        );
    }

    public static @NotNull ProcessEntry fromElectrolytic(@NotNull ResourceLocation id, @NotNull ElectrolyticRecipe recipe) {
        List<Ingredient> itemInputs = new ArrayList<>(1);
        List<Integer> counts = new ArrayList<>(1);
        List<FluidAmount> fluidInputs = new ArrayList<>(1);
        if (recipe.usesSolidInput()) {
            itemInputs.add(recipe.getSolidInput());
            counts.add(1);
        } else if (recipe.getInputFluid() != null && recipe.getInputFluid() != Fluids.EMPTY) {
            fluidInputs.add(new FluidAmount(recipe.getInputFluid(), recipe.getInputFluidMb()));
        }

        List<FluidAmount> fluidOutputs = new ArrayList<>(3);
        fluidOutputs.add(new FluidAmount(recipe.getPrimaryOutputFluid(), recipe.getPrimaryOutputMb()));
        fluidOutputs.add(new FluidAmount(recipe.getSecondaryOutputFluid(), recipe.getSecondaryOutputMb()));
        Fluid trace = recipe.getTraceGasFluid();
        if (trace != null && trace != Fluids.EMPTY && recipe.getTraceGasMb() > 0L) {
            fluidOutputs.add(new FluidAmount(trace, recipe.getTraceGasMb()));
        }

        String label = recipe.getPrimaryOutputMb() + "mB + " + recipe.getSecondaryOutputMb() + "mB"
                + (recipe.getTraceGasMb() > 0L ? " + " + recipe.getTraceGasMb() + "mB" : "")
                + " | " + recipe.getEnergyPerTick() + " GJ/t";
        return new ProcessEntry(
                ProcessKind.ELECTROLYTIC,
                id,
                itemInputs,
                counts,
                fluidInputs,
                List.of(),
                List.of(),
                fluidOutputs,
                recipe.getProcessingTime(),
                Component.literal(label),
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromSabatier(@NotNull ResourceLocation id, @NotNull SabatierRecipe recipe) {
        List<FluidAmount> fluidInputs = new ArrayList<>(2);
        fluidInputs.add(new FluidAmount(recipe.getReagentA(), recipe.getReagentAMb()));
        Fluid reagentB = recipe.getReagentB();
        if (reagentB != null && reagentB != Fluids.EMPTY && recipe.getReagentBMb() > 0L) {
            fluidInputs.add(new FluidAmount(reagentB, recipe.getReagentBMb()));
        }
        List<Ingredient> itemInputs = new ArrayList<>(1);
        List<Integer> counts = new ArrayList<>(1);
        if (!recipe.getSolidReagent().isEmpty()) {
            itemInputs.add(recipe.getSolidReagent());
            counts.add(1);
        }
        List<Ingredient> catalysts = recipe.getCatalyst().isEmpty() ? List.of() : List.of(recipe.getCatalyst());

        List<FluidAmount> fluidOutputs = new ArrayList<>(2);
        fluidOutputs.add(new FluidAmount(recipe.getProductA(), recipe.getProductAMb()));
        Fluid productB = recipe.getProductB();
        if (productB != null && productB != Fluids.EMPTY && recipe.getProductBMb() > 0L) {
            fluidOutputs.add(new FluidAmount(productB, recipe.getProductBMb()));
        }

        String label = recipe.getFormulaLabel().isBlank()
                ? (recipe.getTargetTempC() + "\u00B0C | " + recipe.getEnergyPerTick() + " GJ/t")
                : (recipe.getFormulaLabel().replace(" -> ", "\u2192") + " | " + recipe.getTargetTempC() + "\u00B0C");
        return new ProcessEntry(
                ProcessKind.SABATIER,
                id,
                itemInputs,
                counts,
                fluidInputs,
                catalysts,
                List.of(),
                fluidOutputs,
                recipe.getProcessingTime(),
                Component.literal(label),
                List.of(),
                0,
                0
        );
    }

    public static @NotNull ProcessEntry fromPartAssembler(@NotNull ResourceLocation id, @NotNull PartAssemblerRecipe recipe) {
        ShapedRecipePattern pattern = recipe.getPattern();
        List<Ingredient> gridIngredients = new ArrayList<>(9);
        List<Integer> counts = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            gridIngredients.add(Ingredient.EMPTY);
            counts.add(1);
        }
        int nonEmpty = 0;
        for (int r = 0; r < pattern.height() && r < 3; r++) {
            for (int c = 0; c < pattern.width() && c < 3; c++) {
                Ingredient ing = pattern.ingredients().get(r * pattern.width() + c);
                gridIngredients.set(r * 3 + c, ing);
                if (!ing.isEmpty()) {
                    nonEmpty++;
                }
            }
        }
        List<ItemStack> outputs = new ArrayList<>(2);
        outputs.add(recipe.getResultItem(null));
        if (!recipe.getScrapByproduct().isEmpty()) {
            outputs.add(recipe.getScrapByproduct());
        }
        List<Component> cadLines = List.of(
                Component.translatable("ui.galacticraft.recipe.cad_materials", nonEmpty),
                Component.translatable("ui.galacticraft.recipe.cad_time", formatSeconds(recipe.getAssemblyTime()))
        );
        return new ProcessEntry(
                ProcessKind.PART_ASSEMBLER,
                id,
                gridIngredients,
                counts,
                List.of(),
                List.of(recipe.getSchematic()),
                outputs,
                List.of(),
                recipe.getAssemblyTime(),
                Component.translatable("ui.galacticraft.recipe.part_assembler_footer", formatSeconds(recipe.getAssemblyTime())),
                cadLines,
                3,
                3
        );
    }

    public static @NotNull ProcessEntry fromTelemetryAnalysis(@NotNull ResourceLocation id, @NotNull TelemetryAnalysisRecipe recipe) {
        List<Ingredient> inputs = List.of(
                Ingredient.of(GCItems.RECORDED_DATA_DRIVE),
                recipe.getSample(),
                recipe.getReagent()
        );
        List<ItemStack> outputs = recipe.getOutputItem().isEmpty()
                ? List.of()
                : List.of(recipe.getOutputItem().copy());
        Component footer = Component.translatable(
                "ui.galacticraft.recipe.telemetry_footer",
                recipe.getBonusSp(),
                recipe.getBonusDomainPoints(),
                formatSeconds(recipe.getProcessingTime())
        );
        return new ProcessEntry(
                ProcessKind.TELEMETRY_ANALYSIS,
                id,
                inputs,
                List.of(1, 1, 1),
                List.of(),
                List.of(),
                outputs,
                List.of(),
                recipe.getProcessingTime(),
                footer,
                List.of(),
                0,
                0
        );
    }

    // -------------------------------------------------------------------------
    // Built-in Machine Process Entries (Single Source of Truth)
    // -------------------------------------------------------------------------

    public static @NotNull List<ProcessEntry> refineryEntries() {
        return List.of(new ProcessEntry(
                ProcessKind.REFINING,
                Constant.id("refinery/crude_oil_to_fuel"),
                List.of(),
                List.of(),
                List.of(new FluidAmount(GCFluids.CRUDE_OIL, 1000L)),
                List.of(),
                List.of(),
                List.of(new FluidAmount(GCFluids.FUEL, 1000L)),
                100,
                Component.translatable("ui.galacticraft.recipe.refinery_footer"),
                List.of(),
                0,
                0
        ));
    }

    public static @NotNull List<ProcessEntry> gasPressurizationEntries() {
        return List.of(
                new ProcessEntry(
                        ProcessKind.GAS_PRESSURIZATION,
                        Constant.id("gas_pressurization/eva_rcs_nitrogen"),
                        List.of(Ingredient.of(GCItems.EVA_RCS_TANK)),
                        List.of(1),
                        List.of(new FluidAmount(Gases.NITROGEN, 2000L)),
                        List.of(),
                        List.of(EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.NITROGEN)),
                        List.of(),
                        80,
                        Component.translatable("ui.galacticraft.recipe.gas_rcs_n2"),
                        List.of(),
                        0,
                        0
                ),
                new ProcessEntry(
                        ProcessKind.GAS_PRESSURIZATION,
                        Constant.id("gas_pressurization/nitrogen_tank"),
                        List.of(Ingredient.of(GCItems.NITROGEN_TANK)),
                        List.of(1),
                        List.of(new FluidAmount(Gases.NITROGEN, 2000L)),
                        List.of(),
                        List.of(NitrogenTankItem.createFilled()),
                        List.of(),
                        80,
                        Component.translatable("ui.galacticraft.recipe.gas_n2_tank"),
                        List.of(),
                        0,
                        0
                ),
                new ProcessEntry(
                        ProcessKind.GAS_PRESSURIZATION,
                        Constant.id("gas_pressurization/eva_rcs_oxygen"),
                        List.of(Ingredient.of(GCItems.EVA_RCS_TANK)),
                        List.of(1),
                        List.of(new FluidAmount(Gases.OXYGEN, 2000L)),
                        List.of(),
                        List.of(EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.OXYGEN)),
                        List.of(),
                        80,
                        Component.translatable("ui.galacticraft.recipe.gas_rcs_o2"),
                        List.of(),
                        0,
                        0
                )
        );
    }

    public static @NotNull List<ProcessEntry> waterPurificationEntries() {
        List<ProcessEntry> entries = new ArrayList<>();
        Map<Item, WaterPurifierBlockEntity.IceFeedstock> table = WaterPurifierBlockEntity.getFeedstockTable();
        int idx = 0;
        for (Map.Entry<Item, WaterPurifierBlockEntity.IceFeedstock> entry : table.entrySet()) {
            Item item = entry.getKey();
            WaterPurifierBlockEntity.IceFeedstock spec = entry.getValue();
            long waterMb = Math.max(1L, spec.waterDroplets() / FluidUtil.MILLIBUCKET);
            List<ItemStack> outItems = spec.byproduct() != null ? List.of(new ItemStack(spec.byproduct())) : List.of();
            List<Ingredient> catalysts = spec.requiresFilter()
                    ? List.of(Ingredient.of(GCItems.CARBON_WATER_FILTER, GCItems.COMPOSITE_RO_FILTER, GCItems.ADVANCED_CERAMIC_FILTER))
                    : List.of();
            Component filterState = Component.translatable(spec.requiresFilter()
                    ? "ui.galacticraft.recipe.filter_required"
                    : "ui.galacticraft.recipe.filter_optional");
            entries.add(new ProcessEntry(
                    ProcessKind.WATER_PURIFICATION,
                    Constant.id("water_purification/ice_" + (idx++)),
                    List.of(Ingredient.of(item)),
                    List.of(1),
                    List.of(),
                    catalysts,
                    outItems,
                    List.of(new FluidAmount(Fluids.WATER, waterMb)),
                    spec.baseTicks(),
                    Component.translatable("ui.galacticraft.recipe.water_ice_footer", waterMb, spec.baseEnergyPerTick(), filterState),
                    List.of(),
                    0,
                    0
            ));
        }

        // Sulfuric Acid distillation mode
        entries.add(new ProcessEntry(
                ProcessKind.WATER_PURIFICATION,
                Constant.id("water_purification/sulfuric_acid_distillation"),
                List.of(),
                List.of(),
                List.of(new FluidAmount(GCFluids.SULFURIC_ACID, 1000L)),
                List.of(Ingredient.of(GCItems.CARBON_WATER_FILTER, GCItems.COMPOSITE_RO_FILTER, GCItems.ADVANCED_CERAMIC_FILTER)),
                List.of(),
                List.of(new FluidAmount(Fluids.WATER, 500L)),
                100,
                Component.translatable("ui.galacticraft.recipe.water_acid_footer"),
                List.of(),
                0,
                0
        ));
        return entries;
    }

    public static @NotNull List<ProcessEntry> atmosphericFractionationEntries() {
        record PlanetTarget(String slug, String nameKey, ResourceKey<Level> dim) {
        }
        List<PlanetTarget> targets = List.of(
                new PlanetTarget("earth", "planet.galacticraft.earth", Level.OVERWORLD),
                new PlanetTarget("mars", "planet.galacticraft.mars", GCDimensions.MARS),
                new PlanetTarget("venus", "planet.galacticraft.venus", GCDimensions.VENUS),
                new PlanetTarget("jupiter", "planet.galacticraft.jupiter", GCDimensions.JUPITER),
                new PlanetTarget("saturn", "planet.galacticraft.saturn", GCDimensions.SATURN),
                new PlanetTarget("uranus", "planet.galacticraft.uranus", GCDimensions.URANUS),
                new PlanetTarget("neptune", "planet.galacticraft.neptune", GCDimensions.NEPTUNE),
                new PlanetTarget("titan", "planet.galacticraft.titan", GCDimensions.TITAN)
        );

        List<ProcessEntry> entries = new ArrayList<>(targets.size());
        for (PlanetTarget target : targets) {
            CryogenicGasPlantBlockEntity.AtmosphereProfile profile =
                    CryogenicGasPlantBlockEntity.resolveAtmosphereProfile(target.dim(), null);
            List<FluidAmount> outputs = new ArrayList<>(4);
            for (CryogenicGasPlantBlockEntity.GasChannel ch : profile.channels()) {
                long mb = Math.max(1L, ch.mbPerCycle());
                outputs.add(new FluidAmount(ch.fluid(), mb));
            }
            if (outputs.isEmpty()) {
                continue;
            }
            String atmText = formatNumber(profile.pressureMilliAtm() / 1000.0D);
            Component bodyName = Component.translatable(target.nameKey());
            entries.add(new ProcessEntry(
                    ProcessKind.ATMOSPHERIC_FRACTIONATION,
                    Constant.id("atmospheric_fractionation/" + target.slug()),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    outputs,
                    CryogenicGasPlantBlockEntity.CYCLE_TICKS,
                    Component.translatable("ui.galacticraft.recipe.atmo_footer", bodyName, atmText),
                    List.of(bodyName),
                    0,
                    0
            ));
        }
        return entries;
    }

    public static @NotNull List<ProcessEntry> vehicleFabricatorEntries() {
        List<ProcessEntry> entries = new ArrayList<>(VehicleFabricatorRecipes.ALL.size());
        for (VehicleFabricatorRecipes.Blueprint bp : VehicleFabricatorRecipes.ALL) {
            List<Ingredient> inputs = new ArrayList<>(bp.costs().size());
            List<Integer> counts = new ArrayList<>(bp.costs().size());
            for (VehicleFabricatorRecipes.IngredientCost cost : bp.costs()) {
                inputs.add(Ingredient.of(cost.item()));
                counts.add(cost.count());
            }
            Block bench = benchBlockFor(bp.category());
            Component benchName = Component.translatable(bench.getDescriptionId());
            ItemStack result = bp.resultSupplier().get();
            entries.add(new ProcessEntry(
                    ProcessKind.VEHICLE_FABRICATOR,
                    Constant.id("vehicle_fabricator/" + bp.id().getPath()),
                    inputs,
                    counts,
                    List.of(),
                    List.of(),
                    List.of(result),
                    List.of(),
                    60,
                    Component.translatable("ui.galacticraft.recipe.vehicle_footer", benchName),
                    List.of(
                            Component.translatable("ui.galacticraft.recipe.cad_bench"),
                            benchName,
                            Component.translatable("ui.galacticraft.recipe.cad_materials", bp.costs().size())
                    ),
                    2,
                    2
            ));
        }
        return entries;
    }

    public static @NotNull Block benchBlockFor(@NotNull VehicleBenchCategory category) {
        return switch (category) {
            case CHASSIS -> GCBlocks.CHASSIS_BENCH;
            case POWERPLANT -> GCBlocks.ELECTRIC_MOTOR_BENCH;
            case LOCOMOTION -> GCBlocks.WHEEL_LOCOMOTION_BENCH;
            case ACCESSORIES -> GCBlocks.VEHICLE_ACCESSORIES_BENCH;
            case UNIVERSAL -> GCBlocks.VEHICLE_PART_FABRICATOR;
        };
    }

    public static @NotNull List<ProcessEntry> aeroRefurbishmentEntries() {
        record CoatingSpec(String slug, Item material, String labelKey) {
        }
        List<CoatingSpec> coatings = List.of(
                new CoatingSpec("lead", GCItems.LEAD_INGOT, "ui.galacticraft.recipe.coating.lead"),
                new CoatingSpec("tps", GCItems.ABLATIVE_HEAT_TILE, "ui.galacticraft.recipe.coating.tps"),
                new CoatingSpec("sofi", GCItems.SOFI_INSULATION, "ui.galacticraft.recipe.coating.sofi"),
                new CoatingSpec("lonsdaleite", GCItems.LONSDALEITE_GEM, "ui.galacticraft.recipe.coating.lonsdaleite"),
                new CoatingSpec("niobium", GCItems.COMPRESSED_NIOBIUM, "ui.galacticraft.recipe.coating.niobium")
        );

        Ingredient rocketParts = Ingredient.of(
                GCBlocks.ROCKET_PART_COMMAND,
                GCBlocks.ROCKET_PART_TANK,
                GCBlocks.ROCKET_PART_ENGINE,
                GCBlocks.ROCKET_PART_ADAPTER,
                GCBlocks.ROCKET_PART_PAYLOAD,
                GCBlocks.ROCKET_PART_UTILITY
        );

        List<ProcessEntry> entries = new ArrayList<>(coatings.size());
        for (CoatingSpec spec : coatings) {
            Component coatLabel = Component.translatable(spec.labelKey());
            entries.add(new ProcessEntry(
                    ProcessKind.AERO_REFURBISHMENT,
                    Constant.id("aero_refurbishment/" + spec.slug()),
                    List.of(rocketParts, Ingredient.of(spec.material())),
                    List.of(1, 1),
                    List.of(),
                    List.of(),
                    List.of(new ItemStack(GCBlocks.ROCKET_PART_TANK)),
                    List.of(),
                    AeroRefurbishmentBenchBlockEntity.COATING_TICKS,
                    Component.translatable("ui.galacticraft.recipe.refurb_footer", coatLabel),
                    List.of(),
                    0,
                    0
            ));
        }
        return entries;
    }

    public static @NotNull List<ProcessEntry> zeroGResearchEntries() {
        List<ProcessEntry> entries = new ArrayList<>(ZeroGResearchChamberBlockEntity.EXPERIMENTS.size());
        for (ZeroGResearchChamberBlockEntity.ZeroGExperiment exp : ZeroGResearchChamberBlockEntity.EXPERIMENTS) {
            List<Ingredient> inputs = new ArrayList<>(2);
            List<Integer> counts = new ArrayList<>(2);
            inputs.add(Ingredient.of(exp.materialA()));
            counts.add(1);
            if (exp.materialB() != null) {
                inputs.add(Ingredient.of(exp.materialB()));
                counts.add(1);
            }
            ItemStack output = new ItemStack(exp.outputItem(), Math.max(1, exp.outputCount()));
            entries.add(new ProcessEntry(
                    ProcessKind.ZERO_G_RESEARCH,
                    Constant.id("zero_g_research/experiment_" + exp.id()),
                    inputs,
                    counts,
                    List.of(),
                    List.of(),
                    List.of(output),
                    List.of(),
                    ZeroGResearchChamberBlockEntity.EXPERIMENT_TICKS,
                    Component.translatable("ui.galacticraft.recipe.zerog_footer", exp.points()),
                    List.of(),
                    0,
                    0
            ));
        }
        return entries;
    }

    /**
     * Generates one universal assembly recipe per industrial multiblock registered in
     * {@link IndustrialMultiblockRegistry}, listing the exact structural blocks and Standard Wrench
     * required to build it so pressing {@code R} on any multiblock in JEI/REI/EMI shows how to build it.
     */
    public static @NotNull List<ProcessEntry> multiblockAssemblyEntries() {
        List<ProcessEntry> entries = new ArrayList<>();
        for (IndustrialMultiblockBlueprint bp : IndustrialMultiblockRegistry.all()) {
            Map<Block, Integer> bom = IndustrialMultiblockPreviewItem.billOfMaterials(bp);
            List<Ingredient> inputs = new ArrayList<>(bom.size());
            List<Integer> counts = new ArrayList<>(bom.size());
            for (Map.Entry<Block, Integer> e : bom.entrySet()) {
                inputs.add(Ingredient.of(e.getKey()));
                counts.add(e.getValue());
            }
            Block core = IndustrialMultiblockRegistry.coreBlockFor(bp.category());
            Component dimsLine = Component.translatable("ui.galacticraft.recipe.mb_size", bp.sizeX(), bp.sizeY(), bp.sizeZ());
            Component coreLine = Component.translatable("ui.galacticraft.recipe.mb_core", core.getName());
            Component portsLine = Component.translatable("ui.galacticraft.recipe.mb_ports", bp.ioPorts().size());
            Component wrenchLine = Component.translatable("ui.galacticraft.recipe.mb_wrench");
            entries.add(new ProcessEntry(
                    ProcessKind.MULTIBLOCK_ASSEMBLY,
                    Constant.id("multiblock_assembly/" + bp.id().getPath()),
                    inputs,
                    counts,
                    List.of(),
                    List.of(Ingredient.of(GCItems.STANDARD_WRENCH)),
                    List.of(IndustrialMultiblockPreviewItem.createStack(bp.id())),
                    List.of(),
                    80,
                    Component.translatable("ui.galacticraft.recipe.mb_footer", bp.sizeX(), bp.sizeY(), bp.sizeZ(), core.getName()),
                    List.of(dimsLine, coreLine, portsLine, wrenchLine),
                    0,
                    0
            ));
        }
        return entries;
    }

    /**
     * Generates canonical aerospace alloy smelting recipes from {@link AlloyRegistry} for the
     * {@code 3x2x2} Industrial Arc Furnace and {@code 2x3x2} Vacuum Metallurgic Infuser.
     */
    public static @NotNull List<ProcessEntry> alloySmeltingEntries() {
        List<ProcessEntry> entries = new ArrayList<>();
        for (CanonicalAlloySpec canonical : AlloyRegistry.allCanonicals()) {
            AlloyBaseSpec base = AlloyRegistry.getBase(canonical.baseMetal());
            if (base == null || canonical.dopantIds().isEmpty()) {
                continue;
            }
            String dopantId = canonical.dopantIds().get(0);
            AlloyDopantSpec dopant = AlloyRegistry.getDopant(dopantId);
            if (dopant == null || dopant.itemIds().isEmpty()) {
                continue;
            }
            Item baseItem = BuiltInRegistries.ITEM.get(base.inputItemId());
            Item dopantItem = BuiltInRegistries.ITEM.get(dopant.itemIds().get(0));
            if (baseItem == Items.AIR || dopantItem == Items.AIR) {
                continue;
            }
            ResourceLocation outId = canonical.overrideOutputIngot().orElse(base.formulatedIngotId());
            Item outItem = BuiltInRegistries.ITEM.get(outId);
            if (outItem == Items.AIR) {
                continue;
            }
            boolean needsVacuum = base.requiresVacuumInfuser() || dopant.requiresVacuumForBase(base.id());
            AlloyFormulation.Ratio ratio = AlloyFormulation.Ratio.R80_20;
            ItemStack outStack = new ItemStack(outItem, ratio.baseCost());
            outStack.set(GCDataComponents.ALLOY_FORMULATION, new AlloyFormulation(
                    base.id(),
                    dopant.id(),
                    ratio,
                    needsVacuum ? AlloyFormulation.Treatment.REFRACTORY : AlloyFormulation.Treatment.TEMPERED,
                    AlloyFormulation.RollForm.INGOT
            ));
            Component machineTag = Component.translatable(needsVacuum
                    ? "block.galacticraft.vacuum_metallurgic_infuser"
                    : "block.galacticraft.industrial_arc_furnace");
            entries.add(new ProcessEntry(
                    ProcessKind.ALLOY_SMELTING,
                    Constant.id("alloy_smelting/" + canonical.id()),
                    List.of(Ingredient.of(baseItem), Ingredient.of(dopantItem)),
                    List.of(ratio.baseCost(), ratio.dopantCost()),
                    List.of(),
                    List.of(),
                    List.of(outStack),
                    List.of(),
                    160,
                    Component.translatable("ui.galacticraft.recipe.alloy_footer", canonical.tierBadge(), ratio.displayLabel(), machineTag),
                    List.of(),
                    0,
                    0
            ));
        }
        return entries;
    }

    /**
     * Builds the stacked ingredient display stacks preserving explicit item counts (used by Vehicle Fabricator).
     */
    public static @NotNull List<ItemStack> stacksWithCount(@NotNull Ingredient ingredient, int count) {
        ItemStack[] raw = ingredient.getItems();
        if (raw.length == 0) {
            return List.of();
        }
        int qty = Math.max(1, count);
        List<ItemStack> out = new ArrayList<>(raw.length);
        for (ItemStack stack : raw) {
            ItemStack copy = stack.copy();
            copy.setCount(qty);
            out.add(copy);
        }
        return out;
    }
}
