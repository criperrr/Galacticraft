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

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessKind;
import dev.galacticraft.mod.recipe.CompressingRecipe;
import dev.galacticraft.mod.recipe.FabricationRecipe;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public interface GCJEIRecipeTypes {
    RecipeType<FabricationRecipe> FABRICATION = RecipeType.create(Constant.MOD_ID, Constant.Recipe.FABRICATION, FabricationRecipe.class);
    RecipeType<CompressingRecipe> COMPRESSING = RecipeType.create(Constant.MOD_ID, Constant.Recipe.COMPRESSING, CompressingRecipe.class);
    RecipeType<CompressingRecipe> ELECTRIC_COMPRESSING = RecipeType.create(Constant.MOD_ID, Constant.Recipe.ELECTRIC_COMPRESSING, CompressingRecipe.class);
    RecipeType<SmeltingRecipe> ELECTRIC_SMELTING = RecipeType.create(Constant.MOD_ID, Constant.Recipe.ELECTRIC_SMELTING, SmeltingRecipe.class);
    RecipeType<BlastingRecipe> ELECTRIC_BLASTING = RecipeType.create(Constant.MOD_ID, Constant.Recipe.ELECTRIC_BLASTING, BlastingRecipe.class);
    RecipeType<CanningRecipe> CANNING = RecipeType.create(Constant.MOD_ID, Constant.Recipe.CANNING, CanningRecipe.class);

    RecipeType<ProcessEntry> THERMAL_DESORPTION = processType(ProcessKind.THERMAL_DESORPTION);
    RecipeType<ProcessEntry> ISOTOPIC_CENTRIFUGE = processType(ProcessKind.ISOTOPIC_CENTRIFUGE);
    RecipeType<ProcessEntry> FUSION_REACTOR = processType(ProcessKind.FUSION_REACTOR);
    RecipeType<ProcessEntry> FUSION_CELL_SYNTHESIS = processType(ProcessKind.FUSION_CELL_SYNTHESIS);
    RecipeType<ProcessEntry> METALLURGIC_INFUSING = processType(ProcessKind.METALLURGIC_INFUSING);
    RecipeType<ProcessEntry> CHEMICAL_LEACHING = processType(ProcessKind.CHEMICAL_LEACHING);
    RecipeType<ProcessEntry> COMPOSITE_AUTOCLAVE = processType(ProcessKind.COMPOSITE_AUTOCLAVE);
    RecipeType<ProcessEntry> ELECTROLYTIC = processType(ProcessKind.ELECTROLYTIC);
    RecipeType<ProcessEntry> SABATIER = processType(ProcessKind.SABATIER);
    RecipeType<ProcessEntry> GAS_PRESSURIZATION = processType(ProcessKind.GAS_PRESSURIZATION);
    RecipeType<ProcessEntry> REFINING = processType(ProcessKind.REFINING);
    RecipeType<ProcessEntry> WATER_PURIFICATION = processType(ProcessKind.WATER_PURIFICATION);
    RecipeType<ProcessEntry> ATMOSPHERIC_FRACTIONATION = processType(ProcessKind.ATMOSPHERIC_FRACTIONATION);
    RecipeType<ProcessEntry> PART_ASSEMBLER = processType(ProcessKind.PART_ASSEMBLER);
    RecipeType<ProcessEntry> TELEMETRY_ANALYSIS = processType(ProcessKind.TELEMETRY_ANALYSIS);
    RecipeType<ProcessEntry> VEHICLE_FABRICATOR = processType(ProcessKind.VEHICLE_FABRICATOR);
    RecipeType<ProcessEntry> AERO_REFURBISHMENT = processType(ProcessKind.AERO_REFURBISHMENT);
    RecipeType<ProcessEntry> ZERO_G_RESEARCH = processType(ProcessKind.ZERO_G_RESEARCH);
    RecipeType<ProcessEntry> MULTIBLOCK_ASSEMBLY = processType(ProcessKind.MULTIBLOCK_ASSEMBLY);
    RecipeType<ProcessEntry> ALLOY_SMELTING = processType(ProcessKind.ALLOY_SMELTING);

    private static RecipeType<ProcessEntry> processType(ProcessKind kind) {
        return RecipeType.create(Constant.MOD_ID, kind.idPath, ProcessEntry.class);
    }
}
