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

package dev.galacticraft.mod.content;

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.*;
import dev.galacticraft.mod.content.block.entity.decoration.CannedFoodBlockEntity;
import dev.galacticraft.mod.content.block.entity.decoration.FlagBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.*;
import dev.galacticraft.mod.content.block.entity.networked.GlassFluidPipeBlockEntity;
import dev.galacticraft.mod.content.block.entity.networked.WireBlockEntity;
import dev.galacticraft.mod.content.block.special.launchpad.LaunchPadBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class GCBlockEntityTypes {
    public static final GCRegistry<BlockEntityType<?>> BLOCK_ENTITIES = new GCRegistry<>(BuiltInRegistries.BLOCK_ENTITY_TYPE);
    // POWER GENERATION
    public static final BlockEntityType<CoalGeneratorBlockEntity> COAL_GENERATOR = register(Constant.Block.COAL_GENERATOR, CoalGeneratorBlockEntity::new, GCBlocks.COAL_GENERATOR);
    public static final BlockEntityType<GeothermalGeneratorBlockEntity> GEOTHERMAL_GENERATOR = register(Constant.Block.GEOTHERMAL_GENERATOR, GeothermalGeneratorBlockEntity::new, GCBlocks.GEOTHERMAL_GENERATOR);
    public static final BlockEntityType<BasicSolarPanelBlockEntity> BASIC_SOLAR_PANEL = register(Constant.Block.BASIC_SOLAR_PANEL, BasicSolarPanelBlockEntity::new, GCBlocks.BASIC_SOLAR_PANEL);
    public static final BlockEntityType<AdvancedSolarPanelBlockEntity> ADVANCED_SOLAR_PANEL = register(Constant.Block.ADVANCED_SOLAR_PANEL, AdvancedSolarPanelBlockEntity::new, GCBlocks.ADVANCED_SOLAR_PANEL);

    // WIRES, PIPES, WALKWAYS
    public static final BlockEntityType<WireBlockEntity> WIRE_T1 = register(Constant.Block.ALUMINUM_WIRE, (pos, state) -> WireBlockEntity.createT1(GCBlockEntityTypes.WIRE_T1, pos, state), GCBlocks.ALUMINUM_WIRE, GCBlocks.SEALABLE_ALUMINUM_WIRE, GCBlocks.WIRE_WALKWAY);
    public static final BlockEntityType<WireBlockEntity> WIRE_T2 = register(Constant.Block.HEAVY_ALUMINUM_WIRE, (pos, state) -> WireBlockEntity.createT2(GCBlockEntityTypes.WIRE_T2, pos, state), GCBlocks.HEAVY_ALUMINUM_WIRE, GCBlocks.HEAVY_SEALABLE_ALUMINUM_WIRE, GCBlocks.HEAVY_WIRE_WALKWAY);
    public static final BlockEntityType<GlassFluidPipeBlockEntity> GLASS_FLUID_PIPE = register(Constant.Block.GLASS_FLUID_PIPE, GlassFluidPipeBlockEntity::new, GlassFluidPipeBlockEntity.COMPATIBLE_BLOCKS.toArray(new Block[0]));
    public static final BlockEntityType<WalkwayBlockEntity> WALKWAY = register(Constant.Block.WALKWAY, WalkwayBlockEntity::new, GCBlocks.WALKWAY);

    // MACHINES
    public static final BlockEntityType<CircuitFabricatorBlockEntity> CIRCUIT_FABRICATOR = register(Constant.Block.CIRCUIT_FABRICATOR, CircuitFabricatorBlockEntity::new, GCBlocks.CIRCUIT_FABRICATOR);
    public static final BlockEntityType<CompressorBlockEntity> COMPRESSOR = register(Constant.Block.COMPRESSOR, CompressorBlockEntity::new, GCBlocks.COMPRESSOR);
    public static final BlockEntityType<ElectricCompressorBlockEntity> ELECTRIC_COMPRESSOR = register(Constant.Block.ELECTRIC_COMPRESSOR, ElectricCompressorBlockEntity::new, GCBlocks.ELECTRIC_COMPRESSOR);
    public static final BlockEntityType<ElectricFurnaceBlockEntity> ELECTRIC_FURNACE = register(Constant.Block.ELECTRIC_FURNACE, ElectricFurnaceBlockEntity::new, GCBlocks.ELECTRIC_FURNACE);
    public static final BlockEntityType<ElectricArcFurnaceBlockEntity> ELECTRIC_ARC_FURNACE = register(Constant.Block.ELECTRIC_ARC_FURNACE, ElectricArcFurnaceBlockEntity::new, GCBlocks.ELECTRIC_ARC_FURNACE);
    public static final BlockEntityType<IndustrialArcFurnaceBlockEntity> INDUSTRIAL_ARC_FURNACE = register(Constant.Block.INDUSTRIAL_ARC_FURNACE, IndustrialArcFurnaceBlockEntity::new, GCBlocks.INDUSTRIAL_ARC_FURNACE);
    public static final BlockEntityType<IndustrialRollingPressBlockEntity> INDUSTRIAL_ROLLING_PRESS = register(Constant.Block.INDUSTRIAL_ROLLING_PRESS, IndustrialRollingPressBlockEntity::new, GCBlocks.INDUSTRIAL_ROLLING_PRESS);
    public static final BlockEntityType<RefineryBlockEntity> REFINERY = register(Constant.Block.REFINERY, RefineryBlockEntity::new, GCBlocks.REFINERY);
    public static final BlockEntityType<RegolithThermalDesorberBlockEntity> REGOLITH_THERMAL_DESORBER = register(Constant.Block.REGOLITH_THERMAL_DESORBER, RegolithThermalDesorberBlockEntity::new, GCBlocks.REGOLITH_THERMAL_DESORBER);
    public static final BlockEntityType<IsotopicCentrifugeBlockEntity> ISOTOPIC_CENTRIFUGE = register(Constant.Block.ISOTOPIC_CENTRIFUGE, IsotopicCentrifugeBlockEntity::new, GCBlocks.ISOTOPIC_CENTRIFUGE);
    public static final BlockEntityType<Helium3FusionReactorBlockEntity> HELIUM3_FUSION_REACTOR = register(Constant.Block.HELIUM3_FUSION_REACTOR, Helium3FusionReactorBlockEntity::new, GCBlocks.HELIUM3_FUSION_REACTOR);
    public static final BlockEntityType<FusionCellSynthesizerBlockEntity> FUSION_CELL_SYNTHESIZER = register(Constant.Block.FUSION_CELL_SYNTHESIZER, FusionCellSynthesizerBlockEntity::new, GCBlocks.FUSION_CELL_SYNTHESIZER);
    public static final BlockEntityType<VacuumMetallurgicInfuserBlockEntity> VACUUM_METALLURGIC_INFUSER = register(Constant.Block.VACUUM_METALLURGIC_INFUSER, VacuumMetallurgicInfuserBlockEntity::new, GCBlocks.VACUUM_METALLURGIC_INFUSER);
    public static final BlockEntityType<ChemicalLeachingPlantBlockEntity> CHEMICAL_LEACHING_PLANT = register(Constant.Block.CHEMICAL_LEACHING_PLANT, ChemicalLeachingPlantBlockEntity::new, GCBlocks.CHEMICAL_LEACHING_PLANT);
    public static final BlockEntityType<CompositeAutoclaveBlockEntity> COMPOSITE_AUTOCLAVE = register(Constant.Block.COMPOSITE_AUTOCLAVE, CompositeAutoclaveBlockEntity::new, GCBlocks.COMPOSITE_AUTOCLAVE);
    public static final BlockEntityType<ElectrolyticSeparatorBlockEntity> ELECTROLYTIC_SEPARATOR = register(Constant.Block.ELECTROLYTIC_SEPARATOR, ElectrolyticSeparatorBlockEntity::new, GCBlocks.ELECTROLYTIC_SEPARATOR);
    public static final BlockEntityType<WaterPurifierBlockEntity> WATER_PURIFIER = register(Constant.Block.WATER_PURIFIER, WaterPurifierBlockEntity::new, GCBlocks.WATER_PURIFIER);
    public static final BlockEntityType<StationWaterMonitorBlockEntity> STATION_WATER_MONITOR = register(Constant.Block.STATION_WATER_MONITOR, StationWaterMonitorBlockEntity::new, GCBlocks.STATION_WATER_MONITOR);
    public static final BlockEntityType<WaterTankBlockEntity> WATER_TANK = register(Constant.Block.WATER_TANK, WaterTankBlockEntity::new, GCBlocks.WATER_TANK);
    public static final BlockEntityType<BeamReceiverBlockEntity> BEAM_RECEIVER = register(Constant.Block.BEAM_RECEIVER, BeamReceiverBlockEntity::new, GCBlocks.BEAM_RECEIVER);
    public static final BlockEntityType<BeamReflectorBlockEntity> BEAM_REFLECTOR = register(Constant.Block.BEAM_REFLECTOR, BeamReflectorBlockEntity::new, GCBlocks.BEAM_REFLECTOR);
    public static final BlockEntityType<AtmosphericFractionatorBlockEntity> ATMOSPHERIC_FRACTIONATOR = register(Constant.Block.ATMOSPHERIC_FRACTIONATOR, AtmosphericFractionatorBlockEntity::new, GCBlocks.ATMOSPHERIC_FRACTIONATOR);
    public static final BlockEntityType<SabatierChemicalReactorBlockEntity> SABATIER_CHEMICAL_REACTOR = register(Constant.Block.SABATIER_CHEMICAL_REACTOR, SabatierChemicalReactorBlockEntity::new, GCBlocks.SABATIER_CHEMICAL_REACTOR);
    public static final BlockEntityType<AeroRefurbishmentBenchBlockEntity> AERO_REFURBISHMENT_BENCH = register(Constant.Block.AERO_REFURBISHMENT_BENCH, AeroRefurbishmentBenchBlockEntity::new, GCBlocks.AERO_REFURBISHMENT_BENCH);
    public static final BlockEntityType<ResearchWorkbenchBlockEntity> RESEARCH_WORKBENCH = register(Constant.Block.RESEARCH_WORKBENCH, ResearchWorkbenchBlockEntity::new, GCBlocks.RESEARCH_WORKBENCH);
    public static final BlockEntityType<ObservatoryTelescopeBlockEntity> OBSERVATORY_TELESCOPE = register(Constant.Block.OBSERVATORY_TELESCOPE, ObservatoryTelescopeBlockEntity::new, GCBlocks.OBSERVATORY_TELESCOPE);
    public static final BlockEntityType<GeologicalAnalyzerBlockEntity> GEOLOGICAL_ANALYZER = register(Constant.Block.GEOLOGICAL_ANALYZER, GeologicalAnalyzerBlockEntity::new, GCBlocks.GEOLOGICAL_ANALYZER);
    public static final BlockEntityType<EnvironmentalTestChamberBlockEntity> ENVIRONMENTAL_TEST_CHAMBER = register(Constant.Block.ENVIRONMENTAL_TEST_CHAMBER, EnvironmentalTestChamberBlockEntity::new, GCBlocks.ENVIRONMENTAL_TEST_CHAMBER);
    public static final BlockEntityType<ZeroGResearchChamberBlockEntity> ZERO_G_RESEARCH_CHAMBER = register(Constant.Block.ZERO_G_RESEARCH_CHAMBER, ZeroGResearchChamberBlockEntity::new, GCBlocks.ZERO_G_RESEARCH_CHAMBER);
    public static final BlockEntityType<AerospaceRdTerminalBlockEntity> AEROSPACE_RD_TERMINAL = register(Constant.Block.AEROSPACE_RD_TERMINAL, AerospaceRdTerminalBlockEntity::new, GCBlocks.AEROSPACE_RD_TERMINAL);
    public static final BlockEntityType<ResearchDataLinkBlockEntity> RESEARCH_DATA_LINK = register(Constant.Block.RESEARCH_DATA_LINK, ResearchDataLinkBlockEntity::new, GCBlocks.RESEARCH_DATA_LINK);
    public static final BlockEntityType<TelemetryAnalyzerBlockEntity> TELEMETRY_ANALYZER = register(Constant.Block.TELEMETRY_ANALYZER, TelemetryAnalyzerBlockEntity::new, GCBlocks.TELEMETRY_ANALYZER);
    public static final BlockEntityType<FoodCannerBlockEntity> FOOD_CANNER = register(Constant.Block.FOOD_CANNER, FoodCannerBlockEntity::new, GCBlocks.FOOD_CANNER);

    // OXYGEN MACHINES
    public static final BlockEntityType<OxygenCollectorBlockEntity> OXYGEN_COLLECTOR = register(Constant.Block.OXYGEN_COLLECTOR, OxygenCollectorBlockEntity::new, GCBlocks.OXYGEN_COLLECTOR);
    public static final BlockEntityType<OxygenCompressorBlockEntity> OXYGEN_COMPRESSOR = register(Constant.Block.OXYGEN_COMPRESSOR, OxygenCompressorBlockEntity::new, GCBlocks.OXYGEN_COMPRESSOR);
    public static final BlockEntityType<GasCompressorBlockEntity> GAS_COMPRESSOR = register(Constant.Block.GAS_COMPRESSOR, GasCompressorBlockEntity::new, GCBlocks.GAS_COMPRESSOR);
    public static final BlockEntityType<OxygenDecompressorBlockEntity> OXYGEN_DECOMPRESSOR = register(Constant.Block.OXYGEN_DECOMPRESSOR, OxygenDecompressorBlockEntity::new, GCBlocks.OXYGEN_DECOMPRESSOR);
    public static final BlockEntityType<OxygenDetectorBlockEntity> OXYGEN_DETECTOR = register(Constant.Block.OXYGEN_DETECTOR, OxygenDetectorBlockEntity::new, GCBlocks.OXYGEN_DETECTOR);
    public static final BlockEntityType<OxygenSealerBlockEntity> OXYGEN_SEALER = register(Constant.Block.OXYGEN_SEALER, OxygenSealerBlockEntity::new, GCBlocks.OXYGEN_SEALER);
    public static final BlockEntityType<PressureGaugeBlockEntity> PRESSURE_GAUGE = register(Constant.Block.PRESSURE_GAUGE, PressureGaugeBlockEntity::new, GCBlocks.PRESSURE_GAUGE);
    public static final BlockEntityType<KlaxonAlarmBlockEntity> KLAXON_ALARM = register(Constant.Block.KLAXON_ALARM, KlaxonAlarmBlockEntity::new, GCBlocks.KLAXON_ALARM);
    public static final BlockEntityType<BulkheadDoorBlockEntity> BULKHEAD_DOOR = register(Constant.Block.BULKHEAD_DOOR, BulkheadDoorBlockEntity::new, GCBlocks.BULKHEAD_DOOR);
    public static final BlockEntityType<MeteorDeflectorBlockEntity> METEOR_DEFLECTOR = register(Constant.Block.METEOR_DEFLECTOR, MeteorDeflectorBlockEntity::new, GCBlocks.METEOR_DEFLECTOR);
    public static final BlockEntityType<GravityNormalizerBlockEntity> GRAVITY_NORMALIZER = register(Constant.Block.GRAVITY_NORMALIZER, GravityNormalizerBlockEntity::new, GCBlocks.GRAVITY_NORMALIZER);
    public static final BlockEntityType<StationControllerBlockEntity> STATION_CONTROLLER = register(Constant.Block.STATION_CONTROLLER, StationControllerBlockEntity::new, GCBlocks.STATION_CONTROLLER);
    public static final BlockEntityType<dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity> DOCKING_PORT = register(Constant.Block.DOCKING_PORT, dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity::new, GCBlocks.DOCKING_PORT);

    // RESOURCE STORAGE
    public static final BlockEntityType<EnergyStorageModuleBlockEntity> ENERGY_STORAGE_MODULE = register(Constant.Block.ENERGY_STORAGE_MODULE, EnergyStorageModuleBlockEntity::new, GCBlocks.ENERGY_STORAGE_MODULE);
    public static final BlockEntityType<OxygenStorageModuleBlockEntity> OXYGEN_STORAGE_MODULE = register(Constant.Block.OXYGEN_STORAGE_MODULE, OxygenStorageModuleBlockEntity::new, GCBlocks.OXYGEN_STORAGE_MODULE);

    // ROCKETS
    public static final BlockEntityType<LaunchPadBlockEntity> LAUNCH_PAD = register(Constant.Block.ROCKET_LAUNCH_PAD, LaunchPadBlockEntity::new, GCBlocks.ROCKET_LAUNCH_PAD);
    public static final BlockEntityType<FuelLoaderBlockEntity> FUEL_LOADER = register(Constant.Block.FUEL_LOADER, FuelLoaderBlockEntity::new, GCBlocks.FUEL_LOADER);
    public static final BlockEntityType<CargoLoaderBlockEntity> CARGO_LOADER = register(Constant.Block.CARGO_LOADER, CargoLoaderBlockEntity::new, GCBlocks.CARGO_LOADER);
    public static final BlockEntityType<CargoUnloaderBlockEntity> CARGO_UNLOADER = register(Constant.Block.CARGO_UNLOADER, CargoUnloaderBlockEntity::new, GCBlocks.CARGO_UNLOADER);
    public static final BlockEntityType<LaunchControllerBlockEntity> LAUNCH_CONTROLLER = register(Constant.Block.LAUNCH_CONTROLLER, LaunchControllerBlockEntity::new, GCBlocks.LAUNCH_CONTROLLER);
    public static final BlockEntityType<LandingPadTerminalBlockEntity> LANDING_PAD_TERMINAL = register(Constant.Block.LANDING_PAD_TERMINAL, LandingPadTerminalBlockEntity::new, GCBlocks.LANDING_PAD_TERMINAL);
    public static final BlockEntityType<VehiclePadTerminalBlockEntity> VEHICLE_PAD_TERMINAL = register(Constant.Block.VEHICLE_PAD_TERMINAL, VehiclePadTerminalBlockEntity::new, GCBlocks.VEHICLE_PAD_TERMINAL);
    public static final BlockEntityType<ParachestBlockEntity> PARACHEST = register(Constant.Block.PARACHEST, ParachestBlockEntity::new, GCBlocks.PARACHEST);
    public static final BlockEntityType<ShortRangeTelepadBlockEntity> SHORT_RANGE_TELEPAD = register(Constant.Block.SHORT_RANGE_TELEPAD, ShortRangeTelepadBlockEntity::new, GCBlocks.SHORT_RANGE_TELEPAD);
    public static final BlockEntityType<CrashedProbeBlockEntity> CRASHED_PROBE = register(Constant.Block.CRASHED_PROBE_BLOCK, CrashedProbeBlockEntity::new, GCBlocks.CRASHED_PROBE);

    // MISC
    public static final BlockEntityType<SolarPanelPartBlockEntity> SOLAR_PANEL_PART = register(Constant.Block.SOLAR_PANEL_PART, SolarPanelPartBlockEntity::new, GCBlocks.SOLAR_PANEL_PART);
    public static final BlockEntityType<MachinePartBlockEntity> MACHINE_PART = register("machine_part", MachinePartBlockEntity::new, GCBlocks.MACHINE_PART);
    public static final BlockEntityType<CryogenicChamberBlockEntity> CRYOGENIC_CHAMBER = register(Constant.Block.CRYOGENIC_CHAMBER, CryogenicChamberBlockEntity::new, GCBlocks.CRYOGENIC_CHAMBER);
    public static final BlockEntityType<CryogenicChamberPartBlockEntity> CRYOGENIC_CHAMBER_PART = register(Constant.Block.CRYOGENIC_CHAMBER_PART, CryogenicChamberPartBlockEntity::new, GCBlocks.CRYOGENIC_CHAMBER_PART);

    // DECORATION
    public static final BlockEntityType<CannedFoodBlockEntity> CANNED_FOOD = register(Constant.Block.CANNED_FOOD, CannedFoodBlockEntity::new, GCBlocks.CANNED_FOOD);
    public static final BlockEntityType<FlagBlockEntity> FLAG = register(Constant.Block.FLAG, FlagBlockEntity::new, GCBlocks.FLAGS.colorMap().values().toArray(new Block[0]));

    public static final BlockEntityType<AirlockControllerBlockEntity> AIRLOCK_CONTROLLER = register(Constant.Block.AIR_LOCK_CONTROLLER, AirlockControllerBlockEntity::new, GCBlocks.AIR_LOCK_CONTROLLER);
    public static final BlockEntityType<RocketWorkbenchBlockEntity> ROCKET_WORKBENCH = register(Constant.Block.ROCKET_WORKBENCH, RocketWorkbenchBlockEntity::new, GCBlocks.ROCKET_WORKBENCH);
    public static final BlockEntityType<HangarTerminalBlockEntity> HANGAR_TERMINAL = register(Constant.Block.HANGAR_TERMINAL, HangarTerminalBlockEntity::new, GCBlocks.HANGAR_TERMINAL);
    public static final BlockEntityType<PlatformUpgradeSocketBlockEntity> PLATFORM_UPGRADE_SOCKET = register(Constant.Block.PLATFORM_UPGRADE_SOCKET, PlatformUpgradeSocketBlockEntity::new, GCBlocks.PLATFORM_UPGRADE_SOCKET);
    public static final BlockEntityType<VehiclePartFabricatorBlockEntity> VEHICLE_PART_FABRICATOR = register(
            "vehicle_part_fabricator",
            VehiclePartFabricatorBlockEntity::new,
            GCBlocks.VEHICLE_PART_FABRICATOR,
            GCBlocks.CHASSIS_BENCH,
            GCBlocks.ELECTRIC_MOTOR_BENCH,
            GCBlocks.WHEEL_LOCOMOTION_BENCH,
            GCBlocks.VEHICLE_ACCESSORIES_BENCH
    );
    public static final BlockEntityType<AstroMinerBaseBlockEntity> ASTRO_MINER_BASE = register(
            "astro_miner_base",
            AstroMinerBaseBlockEntity::new,
            GCBlocks.ASTRO_MINER_BASE
    );
    public static final BlockEntityType<ModularRocketPartBlockEntity> MODULAR_ROCKET_PART = register(
            "modular_rocket_part",
            ModularRocketPartBlockEntity::new,
            GCBlocks.ROCKET_PART_COMMAND,
            GCBlocks.ROCKET_PART_ENGINE,
            GCBlocks.ROCKET_PART_TANK,
            GCBlocks.ROCKET_PART_ADAPTER,
            GCBlocks.ROCKET_PART_PAYLOAD,
            GCBlocks.ROCKET_PART_UTILITY
    );

    private static<T extends BlockEntity> BlockEntityType<T> register(String id, BlockEntityType.BlockEntitySupplier<T> supplier, Block... compatibleBlocks) {
        return BLOCK_ENTITIES.register(id, BlockEntityType.Builder.of(supplier, compatibleBlocks).build());
    }
}