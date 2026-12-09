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

import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.machinelib.api.menu.RecipeMachineMenu;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.block.entity.PipeColor;
import dev.galacticraft.mod.client.gui.screen.ingame.ChemicalLeachingPlantScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.CircuitFabricatorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.CompositeAutoclaveScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.CompressorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectricArcFurnaceScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectricCompressorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectricFurnaceScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.ElectrolyticSeparatorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.Helium3FusionReactorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.IsotopicCentrifugeScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.RegolithThermalDesorberScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.SabatierChemicalReactorScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.VacuumMetallurgicInfuserScreen;
import dev.galacticraft.mod.compat.PipeColorVariants;
import dev.galacticraft.mod.compat.rei.client.category.DefaultCanningCategory;
import dev.galacticraft.mod.compat.rei.client.category.DefaultCompressingCategory;
import dev.galacticraft.mod.compat.rei.client.category.DefaultFabricationCategory;
import dev.galacticraft.mod.compat.rei.client.category.DefaultRocketCategory;
import dev.galacticraft.mod.compat.rei.client.category.ElectricArcFurnaceCategory;
import dev.galacticraft.mod.compat.rei.client.category.ElectricCompressingCategory;
import dev.galacticraft.mod.compat.rei.client.category.ElectricFurnaceCategory;
import dev.galacticraft.mod.compat.rei.client.category.Helium3ProcessCategory;
import dev.galacticraft.mod.compat.rei.client.category.IsruProcessCategory;
import dev.galacticraft.mod.compat.rei.client.category.MetallurgyProcessCategory;
import dev.galacticraft.mod.compat.rei.client.display.CompressingDisplayVisibilityPredicate;
import dev.galacticraft.mod.compat.rei.client.filler.EmergencyKitRecipeFiller;
import dev.galacticraft.mod.compat.rei.client.filler.RcsRefillRecipeFiller;
import dev.galacticraft.mod.compat.rei.common.GalacticraftREIServerPlugin;
import dev.galacticraft.mod.compat.rei.common.display.*;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.*;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.recipe.CentrifugeRecipe;
import dev.galacticraft.mod.recipe.ChemicalLeachingRecipe;
import dev.galacticraft.mod.recipe.CompositeAutoclaveRecipe;
import dev.galacticraft.mod.recipe.ElectrolyticRecipe;
import dev.galacticraft.mod.recipe.FabricationRecipe;
import dev.galacticraft.mod.recipe.FusionReactorRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.recipe.MetallurgicInfusingRecipe;
import dev.galacticraft.mod.recipe.RocketRecipe;
import dev.galacticraft.mod.recipe.SabatierRecipe;
import dev.galacticraft.mod.recipe.ShapedCompressingRecipe;
import dev.galacticraft.mod.recipe.ShapelessCompressingRecipe;
import dev.galacticraft.mod.recipe.ThermalDesorptionRecipe;
import dev.galacticraft.mod.screen.FoodCannerMenu;
import dev.galacticraft.mod.screen.RocketWorkbenchMenu;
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
import me.shedaniel.rei.api.common.util.EntryIngredients;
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
        registry.add(new DefaultRocketCategory());
        registry.add(new Helium3ProcessCategory(GalacticraftREIServerPlugin.THERMAL_DESORPTION, GCBlocks.REGOLITH_THERMAL_DESORBER, Component.translatable(GCBlocks.REGOLITH_THERMAL_DESORBER.getDescriptionId())));
        registry.add(new Helium3ProcessCategory(GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION, GCBlocks.ISOTOPIC_CENTRIFUGE, Component.translatable(GCBlocks.ISOTOPIC_CENTRIFUGE.getDescriptionId())));
        registry.add(new Helium3ProcessCategory(GalacticraftREIServerPlugin.MHD_FUSION, GCBlocks.HELIUM3_FUSION_REACTOR, Component.translatable(GCBlocks.HELIUM3_FUSION_REACTOR.getDescriptionId())));
        registry.add(new MetallurgyProcessCategory(GalacticraftREIServerPlugin.METALLURGIC_INFUSING, GCBlocks.VACUUM_METALLURGIC_INFUSER, Component.translatable(GCBlocks.VACUUM_METALLURGIC_INFUSER.getDescriptionId())));
        registry.add(new MetallurgyProcessCategory(GalacticraftREIServerPlugin.CHEMICAL_LEACHING, GCBlocks.CHEMICAL_LEACHING_PLANT, Component.translatable(GCBlocks.CHEMICAL_LEACHING_PLANT.getDescriptionId())));
        registry.add(new MetallurgyProcessCategory(GalacticraftREIServerPlugin.COMPOSITE_AUTOCLAVE, GCBlocks.COMPOSITE_AUTOCLAVE, Component.translatable(GCBlocks.COMPOSITE_AUTOCLAVE.getDescriptionId())));
        registry.add(new IsruProcessCategory(GalacticraftREIServerPlugin.ELECTROLYTIC, GCBlocks.ELECTROLYTIC_SEPARATOR, Component.translatable(GCBlocks.ELECTROLYTIC_SEPARATOR.getDescriptionId())));
        registry.add(new IsruProcessCategory(GalacticraftREIServerPlugin.SABATIER, GCBlocks.SABATIER_CHEMICAL_REACTOR, Component.translatable(GCBlocks.SABATIER_CHEMICAL_REACTOR.getDescriptionId())));
        registry.add(new IsruProcessCategory(GalacticraftREIServerPlugin.GAS_PRESSURIZATION, GCBlocks.ATMOSPHERIC_FRACTIONATOR, Component.translatable("category.galacticraft.gas_pressurization")));

        registry.addWorkstations(GalacticraftREIServerPlugin.FABRICATION, EntryStacks.of(GCBlocks.CIRCUIT_FABRICATOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.COMPRESSING, EntryStacks.of(GCBlocks.COMPRESSOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTRIC_COMPRESSING, EntryStacks.of(GCBlocks.ELECTRIC_COMPRESSOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.CANNING, EntryStacks.of(GCBlocks.FOOD_CANNER));
        registry.addWorkstations(GalacticraftREIServerPlugin.ROCKET, EntryStacks.of(GCBlocks.ROCKET_WORKBENCH));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTRIC_SMELTING, EntryStacks.of(GCBlocks.ELECTRIC_FURNACE));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTRIC_BLASTING, EntryStacks.of(GCBlocks.ELECTRIC_ARC_FURNACE));
        registry.addWorkstations(GalacticraftREIServerPlugin.THERMAL_DESORPTION, EntryStacks.of(GCBlocks.REGOLITH_THERMAL_DESORBER));
        registry.addWorkstations(GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION, EntryStacks.of(GCBlocks.ISOTOPIC_CENTRIFUGE));
        registry.addWorkstations(GalacticraftREIServerPlugin.MHD_FUSION, EntryStacks.of(GCBlocks.HELIUM3_FUSION_REACTOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.METALLURGIC_INFUSING, EntryStacks.of(GCBlocks.VACUUM_METALLURGIC_INFUSER));
        registry.addWorkstations(GalacticraftREIServerPlugin.CHEMICAL_LEACHING, EntryStacks.of(GCBlocks.CHEMICAL_LEACHING_PLANT));
        registry.addWorkstations(GalacticraftREIServerPlugin.COMPOSITE_AUTOCLAVE, EntryStacks.of(GCBlocks.COMPOSITE_AUTOCLAVE));
        registry.addWorkstations(GalacticraftREIServerPlugin.ELECTROLYTIC, EntryStacks.of(GCBlocks.ELECTROLYTIC_SEPARATOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.SABATIER, EntryStacks.of(GCBlocks.SABATIER_CHEMICAL_REACTOR));
        registry.addWorkstations(GalacticraftREIServerPlugin.GAS_PRESSURIZATION, EntryStacks.of(GCBlocks.GAS_COMPRESSOR), EntryStacks.of(GCBlocks.ATMOSPHERIC_FRACTIONATOR), EntryStacks.of(GCBlocks.OXYGEN_COMPRESSOR));
        registry.addWorkstations(BuiltinPlugin.FUEL, EntryStacks.of(GCBlocks.COMPRESSOR));

        for (CraftingRecipeFiller<?> filler : CRAFTING_RECIPE_FILLERS) {
            filler.registerCategories(registry);
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        /*
         * This will need to be changed from 1.21.2 onwards, see the following for more details:
         * https://hackmd.io/@shedaniel/rei17_primer#Recipe-Fillers
         * https://github.com/shedaniel/RoughlyEnoughItems/commit/ddb48e2032d1986709cad973067693eec3118504
         */
        registry.registerRecipeFiller(FabricationRecipe.class, GCRecipes.FABRICATION_TYPE, DefaultFabricationDisplay::new);
        registry.registerRecipeFiller(ShapedCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, DefaultShapedCompressingDisplay::new);
        registry.registerRecipeFiller(ShapelessCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, DefaultShapelessCompressingDisplay::new);
        registry.registerRecipeFiller(ShapedCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, ElectricShapedCompressingDisplay::new);
        registry.registerRecipeFiller(ShapelessCompressingRecipe.class, GCRecipes.COMPRESSING_TYPE, ElectricShapelessCompressingDisplay::new);
        registry.registerRecipeFiller(SmeltingRecipe.class, RecipeType.SMELTING, ElectricFurnaceDisplay::new);
        registry.registerRecipeFiller(BlastingRecipe.class, RecipeType.BLASTING, ElectricArcFurnaceDisplay::new);
        registry.registerRecipeFiller(RocketRecipe.class, GCRecipes.ROCKET_TYPE, DefaultRocketDisplay::new);
        registry.registerRecipeFiller(ThermalDesorptionRecipe.class, GCRecipes.THERMAL_DESORPTION_TYPE, Helium3ProcessDisplay::fromThermalDesorption);
        registry.registerRecipeFiller(FusionReactorRecipe.class, GCRecipes.FUSION_REACTOR_TYPE, Helium3ProcessDisplay::fromFusionReactor);
        registry.registerRecipeFiller(MetallurgicInfusingRecipe.class, GCRecipes.METALLURGIC_INFUSING_TYPE, MetallurgyProcessDisplay::fromInfusing);
        registry.registerRecipeFiller(ChemicalLeachingRecipe.class, GCRecipes.CHEMICAL_LEACHING_TYPE, MetallurgyProcessDisplay::fromLeaching);
        registry.registerRecipeFiller(CompositeAutoclaveRecipe.class, GCRecipes.COMPOSITE_AUTOCLAVE_TYPE, MetallurgyProcessDisplay::fromAutoclave);
        registry.registerRecipeFiller(ElectrolyticRecipe.class, GCRecipes.ELECTROLYTIC_TYPE, IsruProcessDisplay::fromElectrolytic);
        registry.registerRecipeFiller(SabatierRecipe.class, GCRecipes.SABATIER_TYPE, IsruProcessDisplay::fromSabatier);
        registry.registerRecipeFiller(CentrifugeRecipe.class, GCRecipes.CENTRIFUGE_TYPE, IsruProcessDisplay::toCentrifugeDisplay);

        // Gas-to-gas isotopic separation display (Solar Volatile Gas -> 3He + 4He)
        registry.add(new Helium3ProcessDisplay(
                GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION,
                java.util.List.of(Helium3ProcessDisplay.gasAndCanister(Gases.SOLAR_VOLATILE_GAS, 50L), EntryIngredients.of(GCItems.SUPERCONDUCTING_COIL)),
                java.util.List.of(Helium3ProcessDisplay.gasAndCanister(Gases.HELIUM_3, 20L), Helium3ProcessDisplay.gasAndCanister(Gases.HELIUM, 30L)),
                "40k RPM | 20mB 3He + 30mB 4He"
        ));

        // Direct machine gas pressurization displays for Gas Compressor, EVA RCS Pack & Auxiliary Nitrogen Tank
        registry.add(new IsruProcessDisplay(
                GalacticraftREIServerPlugin.GAS_PRESSURIZATION,
                java.util.List.of(EntryIngredients.of(GCItems.EVA_RCS_TANK), IsruProcessDisplay.pureFluid(Gases.NITROGEN, 2000L)),
                java.util.List.of(EntryIngredients.of(dev.galacticraft.mod.content.item.EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.NITROGEN))),
                "Gas Compressor | N2 100% Isp",
                false
        ));
        registry.add(new IsruProcessDisplay(
                GalacticraftREIServerPlugin.GAS_PRESSURIZATION,
                java.util.List.of(EntryIngredients.of(GCItems.NITROGEN_TANK), IsruProcessDisplay.pureFluid(Gases.NITROGEN, 2000L)),
                java.util.List.of(EntryIngredients.of(dev.galacticraft.mod.content.item.NitrogenTankItem.createFilled())),
                "Gas Compressor | 224 bar N2",
                false
        ));
        registry.add(new IsruProcessDisplay(
                GalacticraftREIServerPlugin.GAS_PRESSURIZATION,
                java.util.List.of(EntryIngredients.of(GCItems.EVA_RCS_TANK), IsruProcessDisplay.pureFluid(Gases.OXYGEN, 2000L)),
                java.util.List.of(EntryIngredients.of(dev.galacticraft.mod.content.item.EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.OXYGEN))),
                "Gas / O2 Compressor | O2 70% Isp",
                false
        ));

        registry.registerDisplayGenerator(GalacticraftREIServerPlugin.CANNING, new CanningDisplayGenerator());
        registry.registerDisplayGenerator(BuiltinPlugin.CRAFTING, new FlagDisplayGenerator());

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
        registry.registerContainerClickArea(
                new Rectangle(79, 50, 83, 20),
                CircuitFabricatorScreen.class,
                GalacticraftREIServerPlugin.FABRICATION
        );
        registry.registerContainerClickArea(
                new Rectangle(
                        Constant.Compressor.PROGRESS_X - 1,
                        Constant.Compressor.PROGRESS_Y - 3,
                        Constant.Compressor.PROGRESS_WIDTH + 2,
                        3 + Math.min(Constant.Compressor.PROGRESS_HEIGHT, Constant.Compressor.FUEL_Y - Constant.Compressor.PROGRESS_Y - 2)
                ),
                CompressorScreen.class,
                GalacticraftREIServerPlugin.COMPRESSING
        );
        registry.registerContainerClickArea(
                new Rectangle(
                        Constant.ElectricCompressor.PROGRESS_X - 1,
                        Constant.ElectricCompressor.PROGRESS_Y - 3,
                        Constant.ElectricCompressor.PROGRESS_WIDTH + 2,
                        Constant.ElectricCompressor.PROGRESS_HEIGHT + 6
                ),
                ElectricCompressorScreen.class,
                GalacticraftREIServerPlugin.ELECTRIC_COMPRESSING
        );
        registry.registerContainerClickArea(
                new Rectangle(
                        Constant.ElectricFurnace.PROGRESS_X - 1,
                        Constant.ElectricFurnace.PROGRESS_Y - 3,
                        Constant.ElectricFurnace.PROGRESS_WIDTH + 2,
                        Constant.ElectricFurnace.PROGRESS_HEIGHT + 6
                ),
                ElectricFurnaceScreen.class,
                GalacticraftREIServerPlugin.ELECTRIC_SMELTING
        );
        registry.registerContainerClickArea(
                new Rectangle(
                        Constant.ElectricArcFurnace.PROGRESS_X - 1,
                        Constant.ElectricArcFurnace.PROGRESS_Y - 3,
                        Constant.ElectricArcFurnace.PROGRESS_WIDTH + 2,
                        Constant.ElectricArcFurnace.PROGRESS_HEIGHT + 6
                ),
                ElectricArcFurnaceScreen.class,
                GalacticraftREIServerPlugin.ELECTRIC_BLASTING
        );
        registry.registerContainerClickArea(
                new Rectangle(58, 37, 44, 10),
                RegolithThermalDesorberScreen.class,
                GalacticraftREIServerPlugin.THERMAL_DESORPTION
        );
        registry.registerContainerClickArea(
                new Rectangle(90, 27, 28, 10),
                IsotopicCentrifugeScreen.class,
                GalacticraftREIServerPlugin.ISOTOPIC_SEPARATION
        );
        registry.registerContainerClickArea(
                new Rectangle(78, 73, 88, 10),
                Helium3FusionReactorScreen.class,
                GalacticraftREIServerPlugin.MHD_FUSION
        );
        registry.registerContainerClickArea(
                new Rectangle(96, 46, 34, 10),
                VacuumMetallurgicInfuserScreen.class,
                GalacticraftREIServerPlugin.METALLURGIC_INFUSING
        );
        registry.registerContainerClickArea(
                new Rectangle(88, 46, 34, 10),
                ChemicalLeachingPlantScreen.class,
                GalacticraftREIServerPlugin.CHEMICAL_LEACHING
        );
        registry.registerContainerClickArea(
                new Rectangle(82, 43, 44, 10),
                CompositeAutoclaveScreen.class,
                GalacticraftREIServerPlugin.COMPOSITE_AUTOCLAVE
        );
        registry.registerContainerClickArea(
                new Rectangle(52, 73, 46, 8),
                ElectrolyticSeparatorScreen.class,
                GalacticraftREIServerPlugin.ELECTROLYTIC
        );
        registry.registerContainerClickArea(
                new Rectangle(75, 74, 47, 7),
                SabatierChemicalReactorScreen.class,
                GalacticraftREIServerPlugin.SABATIER
        );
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
        registry.register(SimpleTransferHandler.create(RocketWorkbenchMenu.class, GalacticraftREIServerPlugin.ROCKET,
                new SimpleTransferHandler.IntRange(0, 15)
        ));
    }
}