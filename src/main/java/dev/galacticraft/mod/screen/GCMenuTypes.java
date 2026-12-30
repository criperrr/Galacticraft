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

package dev.galacticraft.mod.screen;

import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.menu.RecipeMachineMenu;
import dev.galacticraft.machinelib.api.menu.SynchronizedMenuType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.machine.*;
import dev.galacticraft.mod.recipe.CompressingRecipe;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.*;

public class GCMenuTypes {
    public static final MenuType<CoalGeneratorMenu> COAL_GENERATOR = SynchronizedMenuType.create(CoalGeneratorMenu::new);
    public static final MenuType<GeothermalGeneratorMenu> GEOTHERMAL_GENERATOR = SynchronizedMenuType.create(GeothermalGeneratorMenu::new);
    public static final MenuType<SolarPanelMenu<BasicSolarPanelBlockEntity>> BASIC_SOLAR_PANEL = SynchronizedMenuType.create(SolarPanelMenu::new);
    public static final MenuType<SolarPanelMenu<AdvancedSolarPanelBlockEntity>> ADVANCED_SOLAR_PANEL = SynchronizedMenuType.create(SolarPanelMenu::new);

    public static final MenuType<CircuitFabricatorMenu> CIRCUIT_FABRICATOR = SynchronizedMenuType.create(CircuitFabricatorMenu::new);
    public static final MenuType<CompressorMenu> COMPRESSOR = SynchronizedMenuType.create(CompressorMenu::new);

    public static final MenuType<RecipeMachineMenu<CraftingInput, CompressingRecipe, ElectricCompressorBlockEntity>> ELECTRIC_COMPRESSOR = SynchronizedMenuType.create(RecipeMachineMenu::new, 32, 114);
    public static final MenuType<RecipeMachineMenu<SingleRecipeInput, SmeltingRecipe, ElectricFurnaceBlockEntity>> ELECTRIC_FURNACE = SynchronizedMenuType.create(RecipeMachineMenu::new, 21, 114);
    public static final MenuType<RecipeMachineMenu<SingleRecipeInput, BlastingRecipe, ElectricArcFurnaceBlockEntity>> ELECTRIC_ARC_FURNACE = SynchronizedMenuType.create(RecipeMachineMenu::new, 21, 114);
    public static final MenuType<IndustrialArcFurnaceMenu> INDUSTRIAL_ARC_FURNACE = SynchronizedMenuType.create(IndustrialArcFurnaceMenu::new);
    public static final MenuType<IndustrialRollingPressMenu> INDUSTRIAL_ROLLING_PRESS = SynchronizedMenuType.create(IndustrialRollingPressMenu::new);

    public static final MenuType<MachineMenu<RefineryBlockEntity>> REFINERY = SynchronizedMenuType.create(MachineMenu::new, 8, 98);
    public static final MenuType<RegolithThermalDesorberMenu> REGOLITH_THERMAL_DESORBER = SynchronizedMenuType.create(RegolithThermalDesorberMenu::new);
    public static final MenuType<IsotopicCentrifugeMenu> ISOTOPIC_CENTRIFUGE = SynchronizedMenuType.create(IsotopicCentrifugeMenu::new);
    public static final MenuType<Helium3FusionReactorMenu> HELIUM3_FUSION_REACTOR = SynchronizedMenuType.create(Helium3FusionReactorMenu::new);
    public static final MenuType<FusionCellSynthesizerMenu> FUSION_CELL_SYNTHESIZER = SynchronizedMenuType.create(FusionCellSynthesizerMenu::new);
    public static final MenuType<VacuumMetallurgicInfuserMenu> VACUUM_METALLURGIC_INFUSER = SynchronizedMenuType.create(VacuumMetallurgicInfuserMenu::new);
    public static final MenuType<ChemicalLeachingPlantMenu> CHEMICAL_LEACHING_PLANT = SynchronizedMenuType.create(ChemicalLeachingPlantMenu::new);
    public static final MenuType<CompositeAutoclaveMenu> COMPOSITE_AUTOCLAVE = SynchronizedMenuType.create(CompositeAutoclaveMenu::new);
    public static final MenuType<ElectrolyticSeparatorMenu> ELECTROLYTIC_SEPARATOR = SynchronizedMenuType.create(ElectrolyticSeparatorMenu::new);
    public static final MenuType<WaterPurifierMenu> WATER_PURIFIER = SynchronizedMenuType.create(WaterPurifierMenu::new);
    public static final MenuType<StationWaterMonitorMenu> STATION_WATER_MONITOR = new ExtendedScreenHandlerType<>(StationWaterMonitorMenu::new, BlockPos.STREAM_CODEC);
    public static final MenuType<BeamNodeMenu> BEAM_RECEIVER = new ExtendedScreenHandlerType<>(BeamNodeMenu::new, BlockPos.STREAM_CODEC);
    public static final MenuType<AtmosphericFractionatorMenu> ATMOSPHERIC_FRACTIONATOR = SynchronizedMenuType.create(AtmosphericFractionatorMenu::new);
    public static final MenuType<SabatierChemicalReactorMenu> SABATIER_CHEMICAL_REACTOR = SynchronizedMenuType.create(SabatierChemicalReactorMenu::new);
    public static final MenuType<AeroRefurbishmentBenchMenu> AERO_REFURBISHMENT_BENCH = SynchronizedMenuType.create(AeroRefurbishmentBenchMenu::new);
    public static final MenuType<ResearchWorkbenchMenu> RESEARCH_WORKBENCH = SynchronizedMenuType.create(ResearchWorkbenchMenu::new);
    public static final MenuType<ObservatoryTelescopeMenu> OBSERVATORY_TELESCOPE = SynchronizedMenuType.create(ObservatoryTelescopeMenu::new);
    public static final MenuType<GeologicalAnalyzerMenu> GEOLOGICAL_ANALYZER = SynchronizedMenuType.create(GeologicalAnalyzerMenu::new);
    public static final MenuType<EnvironmentalTestChamberMenu> ENVIRONMENTAL_TEST_CHAMBER = SynchronizedMenuType.create(EnvironmentalTestChamberMenu::new);
    public static final MenuType<ZeroGResearchChamberMenu> ZERO_G_RESEARCH_CHAMBER = SynchronizedMenuType.create(ZeroGResearchChamberMenu::new);
    public static final MenuType<AerospaceRdTerminalMenu> AEROSPACE_RD_TERMINAL = SynchronizedMenuType.create(AerospaceRdTerminalMenu::new);
    public static final MenuType<ResearchDataLinkMenu> RESEARCH_DATA_LINK = SynchronizedMenuType.create(ResearchDataLinkMenu::new);
    public static final MenuType<TelemetryAnalyzerMenu> TELEMETRY_ANALYZER = SynchronizedMenuType.create(TelemetryAnalyzerMenu::new);

    public static final MenuType<OxygenCollectorMenu> OXYGEN_COLLECTOR = SynchronizedMenuType.create(OxygenCollectorMenu::new);
    public static final MenuType<OxygenDetectorMenu> OXYGEN_DETECTOR = SynchronizedMenuType.create(OxygenDetectorMenu::new);

    public static final MenuType<MachineMenu<OxygenCompressorBlockEntity>> OXYGEN_COMPRESSOR = SynchronizedMenuType.create(MachineMenu::new, 8, 110);
    public static final MenuType<MachineMenu<GasCompressorBlockEntity>> GAS_COMPRESSOR = SynchronizedMenuType.create(MachineMenu::new, 8, 110);
    public static final MenuType<MachineMenu<OxygenDecompressorBlockEntity>> OXYGEN_DECOMPRESSOR = SynchronizedMenuType.create(MachineMenu::new, 8, 110);
    public static final MenuType<OxygenSealerMenu> OXYGEN_SEALER = SynchronizedMenuType.create(OxygenSealerMenu::new);
    public static final MenuType<GravityNormalizerMenu> GRAVITY_NORMALIZER = SynchronizedMenuType.create(GravityNormalizerMenu::new);
    public static final MenuType<StationControllerMenu> STATION_CONTROLLER = SynchronizedMenuType.create(StationControllerMenu::new);

    public static final MenuType<MachineMenu<OxygenStorageModuleBlockEntity>> OXYGEN_STORAGE_MODULE = SynchronizedMenuType.create(MachineMenu::new, 8, 110);
    public static final MenuType<MachineMenu<EnergyStorageModuleBlockEntity>> ENERGY_STORAGE_MODULE = SynchronizedMenuType.create(MachineMenu::new, 8, 110);

    public static final MenuType<FuelLoaderMenu> FUEL_LOADER = SynchronizedMenuType.create(FuelLoaderMenu::new);
    public static final MenuType<CargoLoaderMenu> CARGO_LOADER = SynchronizedMenuType.create(CargoLoaderMenu::new);
    public static final MenuType<CargoUnloaderMenu> CARGO_UNLOADER = SynchronizedMenuType.create(CargoUnloaderMenu::new);
    public static final MenuType<LaunchControllerMenu> LAUNCH_CONTROLLER = SynchronizedMenuType.create(LaunchControllerMenu::new);

    public static final MenuType<FoodCannerMenu> FOOD_CANNER = SynchronizedMenuType.create(FoodCannerMenu::new);

    public static final MenuType<GCPlayerInventoryMenu> PLAYER_INV_GC = new MenuType<>(GCPlayerInventoryMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<GCPetInventoryMenu> PET_INV_GC = new ExtendedScreenHandlerType<>(GCPetInventoryMenu::new, ByteBufCodecs.INT);

    public static final MenuType<AirlockControllerMenu> AIRLOCK_CONTROLLER_MENU = new MenuType<>(AirlockControllerMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<HangarTerminalMenu> HANGAR_TERMINAL = new ExtendedScreenHandlerType<>(HangarTerminalMenu::new, HangarTerminalOpeningData.STREAM_CODEC);
    public static final MenuType<LandingPadTerminalMenu> LANDING_PAD_TERMINAL = new ExtendedScreenHandlerType<>(LandingPadTerminalMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC);
    public static final MenuType<VehiclePadTerminalMenu> VEHICLE_PAD_TERMINAL = new ExtendedScreenHandlerType<>(VehiclePadTerminalMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC);
    public static final MenuType<RocketCargoMenu> ROCKET_CARGO = new ExtendedScreenHandlerType<>(RocketCargoMenu::new, RocketCargoMenu.OpeningData.STREAM_CODEC);
    public static final MenuType<PartAssemblerMenu> PART_ASSEMBLER = SynchronizedMenuType.create(PartAssemblerMenu::new);
    public static final MenuType<ParachestMenu> PARACHEST = new ExtendedScreenHandlerType<>(ParachestMenu::new, ParachestMenu.OpeningData.STREAM_CODEC);
    public static final MenuType<VehiclePartFabricatorMenu> VEHICLE_PART_FABRICATOR = new ExtendedScreenHandlerType<>(VehiclePartFabricatorMenu::new, BlockPos.STREAM_CODEC);
    public static final MenuType<AstroMinerBaseMenu> ASTRO_MINER_BASE = new ExtendedScreenHandlerType<>(AstroMinerBaseMenu::new, BlockPos.STREAM_CODEC);
    public static final MenuType<VehicleCargoMenu> VEHICLE_CARGO = new ExtendedScreenHandlerType<>(VehicleCargoMenu::new, ByteBufCodecs.INT);

    public static void register() {
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.PLAYER_INVENTORY_MENU), PLAYER_INV_GC);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.PET_INVENTORY_MENU), PET_INV_GC);

        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.COAL_GENERATOR_MENU), COAL_GENERATOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.GEOTHERMAL_GENERATOR_MENU), GEOTHERMAL_GENERATOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.BASIC_SOLAR_PANEL_MENU), BASIC_SOLAR_PANEL);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ADVANCED_SOLAR_PANEL_MENU), ADVANCED_SOLAR_PANEL);

        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.CIRCUIT_FABRICATOR_MENU), CIRCUIT_FABRICATOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.COMPRESSOR_MENU), COMPRESSOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ELECTRIC_COMPRESSOR_MENU), ELECTRIC_COMPRESSOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ELECTRIC_FURNACE_MENU), ELECTRIC_FURNACE);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ELECTRIC_ARC_FURNACE_MENU), ELECTRIC_ARC_FURNACE);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.INDUSTRIAL_ARC_FURNACE_MENU), INDUSTRIAL_ARC_FURNACE);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.INDUSTRIAL_ROLLING_PRESS_MENU), INDUSTRIAL_ROLLING_PRESS);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.REFINERY_MENU), REFINERY);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.REGOLITH_THERMAL_DESORBER_MENU), REGOLITH_THERMAL_DESORBER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ISOTOPIC_CENTRIFUGE_MENU), ISOTOPIC_CENTRIFUGE);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.HELIUM3_FUSION_REACTOR_MENU), HELIUM3_FUSION_REACTOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.FUSION_CELL_SYNTHESIZER_MENU), FUSION_CELL_SYNTHESIZER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.VACUUM_METALLURGIC_INFUSER_MENU), VACUUM_METALLURGIC_INFUSER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.CHEMICAL_LEACHING_PLANT_MENU), CHEMICAL_LEACHING_PLANT);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.COMPOSITE_AUTOCLAVE_MENU), COMPOSITE_AUTOCLAVE);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ELECTROLYTIC_SEPARATOR_MENU), ELECTROLYTIC_SEPARATOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.WATER_PURIFIER_MENU), WATER_PURIFIER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.STATION_WATER_MONITOR_MENU), STATION_WATER_MONITOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.BEAM_RECEIVER_MENU), BEAM_RECEIVER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ATMOSPHERIC_FRACTIONATOR_MENU), ATMOSPHERIC_FRACTIONATOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.SABATIER_CHEMICAL_REACTOR_MENU), SABATIER_CHEMICAL_REACTOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.AERO_REFURBISHMENT_BENCH_MENU), AERO_REFURBISHMENT_BENCH);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.RESEARCH_WORKBENCH_MENU), RESEARCH_WORKBENCH);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.OBSERVATORY_TELESCOPE_MENU), OBSERVATORY_TELESCOPE);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.GEOLOGICAL_ANALYZER_MENU), GEOLOGICAL_ANALYZER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ENVIRONMENTAL_TEST_CHAMBER_MENU), ENVIRONMENTAL_TEST_CHAMBER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ZERO_G_RESEARCH_CHAMBER_MENU), ZERO_G_RESEARCH_CHAMBER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.AEROSPACE_RD_TERMINAL_MENU), AEROSPACE_RD_TERMINAL);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.RESEARCH_DATA_LINK_MENU), RESEARCH_DATA_LINK);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.TELEMETRY_ANALYZER_MENU), TELEMETRY_ANALYZER);

        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.OXYGEN_COLLECTOR_MENU), OXYGEN_COLLECTOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.OXYGEN_DETECTOR_MENU), OXYGEN_DETECTOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.OXYGEN_COMPRESSOR_MENU), OXYGEN_COMPRESSOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.GAS_COMPRESSOR_MENU), GAS_COMPRESSOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.OXYGEN_DECOMPRESSOR_MENU), OXYGEN_DECOMPRESSOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.OXYGEN_SEALER_MENU), OXYGEN_SEALER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.GRAVITY_NORMALIZER_MENU), GRAVITY_NORMALIZER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.STATION_CONTROLLER_MENU), STATION_CONTROLLER);

        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ENERGY_STORAGE_MODULE_MENU), ENERGY_STORAGE_MODULE);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.OXYGEN_STORAGE_MODULE_MENU), OXYGEN_STORAGE_MODULE);

        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.FUEL_LOADER_MENU), FUEL_LOADER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.CARGO_LOADER_MENU), CARGO_LOADER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.CARGO_UNLOADER_MENU), CARGO_UNLOADER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.LAUNCH_CONTROLLER_MENU), LAUNCH_CONTROLLER);

        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.FOOD_CANNER_MENU), FOOD_CANNER);

        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.AIR_LOCK_CONTROLLER_MENU), AIRLOCK_CONTROLLER_MENU);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.HANGAR_TERMINAL_MENU), HANGAR_TERMINAL);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.LANDING_PAD_TERMINAL_MENU), LANDING_PAD_TERMINAL);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.VEHICLE_PAD_TERMINAL_MENU), VEHICLE_PAD_TERMINAL);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.ROCKET_CARGO_MENU), ROCKET_CARGO);
        Registry.register(BuiltInRegistries.MENU, Constant.id("part_assembler_menu"), PART_ASSEMBLER);
        Registry.register(BuiltInRegistries.MENU, Constant.id(Constant.Menu.PARACHEST), PARACHEST);
        Registry.register(BuiltInRegistries.MENU, Constant.id("vehicle_part_fabricator_menu"), VEHICLE_PART_FABRICATOR);
        Registry.register(BuiltInRegistries.MENU, Constant.id("astro_miner_base_menu"), ASTRO_MINER_BASE);
        Registry.register(BuiltInRegistries.MENU, Constant.id("vehicle_cargo_menu"), VEHICLE_CARGO);
    }
}
