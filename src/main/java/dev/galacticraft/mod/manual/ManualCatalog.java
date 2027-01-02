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

package dev.galacticraft.mod.manual;

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCCelestialBodies;
import dev.galacticraft.mod.research.ResearchCatalog;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Canonical built-in entries for the Galacticraft 5 Aerospace Manual, exported as Codec JSON files
 * by {@code GCManualProvider} into {@code data/galacticraft/manual_entries/<tab>/<id>.json}.
 */
public final class ManualCatalog {
    public static final ResourceLocation ENTRY_MISSION_OVERVIEW = Constant.id("mission/getting_started");
    public static final ResourceLocation ENTRY_DIFFICULTY_PROFILES = Constant.id("mission/difficulty_profiles");
    public static final ResourceLocation ENTRY_PLANETARY_HAZARDS = Constant.id("mission/planetary_hazards");
    public static final ResourceLocation ENTRY_PLANETARY_DISASTERS = Constant.id("mission/planetary_disasters");
    public static final ResourceLocation ENTRY_MACHINE_METEOR_DEFLECTOR = Constant.id("machines/meteor_deflector");
    public static final ResourceLocation ENTRY_LAUNCH_CHECKLIST_MOON = Constant.id("mission/lunar_checklist");
    public static final ResourceLocation ENTRY_LAUNCH_CHECKLIST_MARS = Constant.id("mission/mars_checklist");
    public static final ResourceLocation ENTRY_LAUNCH_CHECKLIST_VENUS = Constant.id("mission/venus_checklist");

    public static final ResourceLocation ENTRY_MATERIALS_SIMULATOR = Constant.id("materials/flight_simulator");
    public static final ResourceLocation ENTRY_SPACESUITS_AND_GEAR = Constant.id("materials/spacesuits_and_gear");
    public static final ResourceLocation ENTRY_MATERIALS_EARLY_ALLOYS = Constant.id("materials/early_alloys");
    public static final ResourceLocation ENTRY_MATERIALS_ADVANCED_COMPOSITES = Constant.id("materials/advanced_composites");
    public static final ResourceLocation ENTRY_MATERIALS_EXOTIC_OUTER = Constant.id("materials/exotic_outer_alloys");

    public static final ResourceLocation ENTRY_MULTIBLOCK_LAUNCH_PAD = Constant.id("machines/launch_pad_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_MODULAR_HANGAR = Constant.id("machines/modular_hangar_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_LANDING_PAD = Constant.id("machines/landing_pad_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_VEHICLE_PAD = Constant.id("machines/vehicle_pad_3d");
    public static final ResourceLocation ENTRY_PLATFORM_ADAPTIVE_UPGRADES = Constant.id("machines/platform_adaptive_upgrades");
    public static final ResourceLocation ENTRY_FLIGHT_OPS_DATAPAD = Constant.id("lab_log/flight_ops_datapad");
    public static final ResourceLocation ENTRY_PART_WEAR_MAINTENANCE = Constant.id("machines/part_wear_maintenance");
    public static final ResourceLocation ENTRY_MULTIBLOCK_AIRLOCK = Constant.id("machines/airlock_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_SOLAR = Constant.id("machines/solar_panel_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_CRYO = Constant.id("machines/cryogenic_chamber_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_FUSION_REACTOR = Constant.id("machines/fusion_reactor_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_INDUSTRIAL_ARC_FURNACE = Constant.id("industrial_arc_furnace_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_VACUUM_INFUSER = Constant.id("machines/vacuum_metallurgic_infuser_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_COMPOSITE_AUTOCLAVE = Constant.id("machines/composite_autoclave_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_CHEMICAL_LEACHING = Constant.id("machines/chemical_leaching_plant_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_REGOLITH_DESORBER = Constant.id("machines/regolith_thermal_desorber_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_REFINERY = Constant.id("machines/refinery_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_CRYOGENIC_GAS_PLANT = Constant.id("machines/cryogenic_gas_plant_3d");
    public static final ResourceLocation ENTRY_MULTIBLOCK_SABATIER_REACTOR = Constant.id("machines/sabatier_chemical_reactor_3d");
    public static final ResourceLocation ENTRY_MACHINE_ROLLING_PRESS = Constant.id("machines/industrial_rolling_press");
    public static final ResourceLocation ENTRY_CHAIN_NIOBIUM = Constant.id("machines/niobium_metallurgy");
    public static final ResourceLocation ENTRY_CHAIN_SABATIER = Constant.id("machines/sabatier_isru");
    public static final ResourceLocation ENTRY_CHAIN_ACID_LEACHING = Constant.id("machines/venus_acid_leaching");
    public static final ResourceLocation ENTRY_CHAIN_HELIUM3_FUSION = Constant.id("machines/helium3_fusion");
    public static final ResourceLocation ENTRY_MACHINE_FABRICATOR = Constant.id("machines/circuit_fabricator");

    public static final ResourceLocation ENTRY_ATLAS_EARTH = Constant.id("atlas/earth");
    public static final ResourceLocation ENTRY_ATLAS_MOON = Constant.id("atlas/moon");
    public static final ResourceLocation ENTRY_ATLAS_MARS = Constant.id("atlas/mars");
    public static final ResourceLocation ENTRY_ATLAS_ASTEROIDS = Constant.id("atlas/asteroids");
    public static final ResourceLocation ENTRY_ATLAS_MERCURY = Constant.id("atlas/mercury");
    public static final ResourceLocation ENTRY_ATLAS_VENUS = Constant.id("atlas/venus");
    public static final ResourceLocation ENTRY_ATLAS_JUPITER = Constant.id("atlas/jupiter");
    public static final ResourceLocation ENTRY_ATLAS_SATURN = Constant.id("atlas/saturn");
    public static final ResourceLocation ENTRY_ATLAS_URANUS = Constant.id("atlas/uranus");
    public static final ResourceLocation ENTRY_ATLAS_NEPTUNE = Constant.id("atlas/neptune");
    public static final ResourceLocation ENTRY_ATLAS_PHOBOS = Constant.id("atlas/phobos");
    public static final ResourceLocation ENTRY_ATLAS_DEIMOS = Constant.id("atlas/deimos");
    public static final ResourceLocation ENTRY_ATLAS_IO = Constant.id("atlas/io");
    public static final ResourceLocation ENTRY_ATLAS_EUROPA = Constant.id("atlas/europa");
    public static final ResourceLocation ENTRY_ATLAS_GANYMEDE = Constant.id("atlas/ganymede");
    public static final ResourceLocation ENTRY_ATLAS_CALLISTO = Constant.id("atlas/callisto");
    public static final ResourceLocation ENTRY_ATLAS_TITAN = Constant.id("atlas/titan");
    public static final ResourceLocation ENTRY_ATLAS_ENCELADUS = Constant.id("atlas/enceladus");
    public static final ResourceLocation ENTRY_ATLAS_TITANIA = Constant.id("atlas/titania");
    public static final ResourceLocation ENTRY_ATLAS_OBERON = Constant.id("atlas/oberon");
    public static final ResourceLocation ENTRY_ATLAS_TRITON = Constant.id("atlas/triton");
    public static final ResourceLocation ENTRY_GUIDE_ASTEROID_TAXONOMY = Constant.id("mission/asteroid_taxonomy");
    public static final ResourceLocation ENTRY_GUIDE_AEROSTATIC_GIANTS = Constant.id("mission/aerostatic_giants");

    public static final ResourceLocation ENTRY_LAB_IN_SITU_GUIDE = Constant.id("lab_log/in_situ_labs");
    public static final ResourceLocation ENTRY_LAB_TELEMETRY_PROBES = Constant.id("lab_log/flight_telemetry");

    public static final ResourceLocation ENTRY_VEHICLES_ASSEMBLY = Constant.id("machines/modular_vehicles_assembly");
    public static final ResourceLocation ENTRY_VEHICLES_CRATES = Constant.id("mission/vehicle_cargo_crates");
    public static final ResourceLocation ENTRY_VEHICLES_AERODYNAMICS = Constant.id("materials/planetary_aerodynamics");
    public static final ResourceLocation ENTRY_VEHICLES_AI_CORE = Constant.id("lab_log/autonomous_ai_core");
    public static final ResourceLocation ENTRY_AUTOMATED_LAUNCH_LOGISTICS = Constant.id("machines/automated_launch_logistics");

    public static final ResourceLocation ENTRY_INDEX_GUIDE = Constant.id("index/recipe_index");

    private static final List<ManualEntry> BUILTIN = buildEntries();

    private ManualCatalog() {
    }

    public static @NotNull List<ManualEntry> builtInEntries() {
        return BUILTIN;
    }

    private static List<ManualEntry> buildEntries() {
        List<ManualEntry> list = new ArrayList<>();

        // =====================================================================
        // TAB 1: MISSION CONTROL & PRE-LAUNCH CHECKLISTS
        // =====================================================================
        list.add(new ManualEntry(
                ENTRY_MISSION_OVERVIEW,
                ManualTab.MISSION, 1, 10,
                "manual.galacticraft.entry.getting_started.title",
                Constant.id("aerospace_manual"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("aerospace_manual"), Constant.id("research_workbench"), Constant.id("aerospace_rd_terminal"), Constant.id("raw_niobium")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.getting_started.h1",
                                "manual.galacticraft.entry.getting_started.body1",
                                "tip",
                                "manual.galacticraft.entry.getting_started.tip1",
                                List.of(Constant.id("research_workbench"), Constant.id("compressor"), Constant.id("circuit_fabricator"), Constant.id("aerospace_rd_terminal")),
                                List.of(ENTRY_LAUNCH_CHECKLIST_MOON, ENTRY_CHAIN_NIOBIUM, ENTRY_MATERIALS_SIMULATOR)
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.getting_started.craft_manual",
                                Constant.id("aerospace_manual"),
                                "manual.galacticraft.entry.getting_started.craft_manual_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_DIFFICULTY_PROFILES,
                ManualTab.MISSION, 1, 12,
                "manual.galacticraft.entry.difficulty_profiles.title",
                Constant.id("sensor_glasses"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("sensor_glasses"), Constant.id("aerospace_repair_kit"), Constant.id("blue_solar_wafer")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.difficulty_profiles.h1",
                                "manual.galacticraft.entry.difficulty_profiles.body1",
                                "info",
                                "manual.galacticraft.entry.difficulty_profiles.info1",
                                List.of(Constant.id("sensor_glasses"), Constant.id("eva_orbital_helmet"), Constant.id("aerospace_repair_kit"), Constant.id("blue_solar_wafer")),
                                List.of(ENTRY_PLANETARY_HAZARDS, ENTRY_SPACESUITS_AND_GEAR, ENTRY_PART_WEAR_MAINTENANCE)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_PLANETARY_HAZARDS,
                ManualTab.MISSION, 1, 15,
                "manual.galacticraft.entry.planetary_hazards.title",
                Constant.id("rad_away_injector"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("anti_radiation_pill"), Constant.id("rad_away_injector"), Constant.id("radiation_shield_mk1"), Constant.id("thermal_regulator_mk1"), Constant.id("oxygen_sealer")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.planetary_hazards.h1",
                                "manual.galacticraft.entry.planetary_hazards.body1",
                                "warn",
                                "manual.galacticraft.entry.planetary_hazards.warn1",
                                List.of(Constant.id("oxygen_sealer"), Constant.id("anti_radiation_pill"), Constant.id("rad_away_injector"), Constant.id("radioisotope_core")),
                                List.of(ENTRY_SPACESUITS_AND_GEAR, ENTRY_ATLAS_MOON, ENTRY_ATLAS_VENUS, ENTRY_ATLAS_IO, ENTRY_ATLAS_CALLISTO)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.planetary_hazards.h2",
                                "manual.galacticraft.entry.planetary_hazards.body2",
                                "tip",
                                "manual.galacticraft.entry.planetary_hazards.tip2",
                                List.of(Constant.id("anti_radiation_pill"), Constant.id("rad_away_injector")),
                                List.of(ENTRY_DIFFICULTY_PROFILES)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_LAUNCH_CHECKLIST_MOON,
                ManualTab.MISSION, 1, 20,
                "manual.galacticraft.entry.lunar_checklist.title",
                Constant.id("rocket_launch_pad"),
                Optional.empty(),
                "manual.galacticraft.hint.era1_rocketry",
                List.of(Constant.id("oxygen_mask"), Constant.id("oxygen_gear"), Constant.id("small_oxygen_tank"), Constant.id("parachute"), Constant.id("fuel_bucket")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.lunar_checklist.h1",
                                "manual.galacticraft.entry.lunar_checklist.body1",
                                "warn",
                                "manual.galacticraft.entry.lunar_checklist.warn1",
                                List.of(Constant.id("oxygen_mask"), Constant.id("oxygen_gear"), Constant.id("small_oxygen_tank"), Constant.id("parachute")),
                                List.of(ENTRY_MULTIBLOCK_LAUNCH_PAD, ENTRY_ATLAS_MOON)
                        ),
                        new ManualPage.LaunchChecklistPage(
                                "manual.galacticraft.entry.lunar_checklist.check_title",
                                GCCelestialBodies.MOON.location(),
                                List.of(
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.oxygen_mask",
                                                List.of(Constant.id("oxygen_mask")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.oxygen_gear",
                                                List.of(Constant.id("oxygen_gear")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.oxygen_tank",
                                                List.of(Constant.id("small_oxygen_tank"), Constant.id("medium_oxygen_tank"), Constant.id("large_oxygen_tank"), Constant.id("infinite_oxygen_tank")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.parachute",
                                                List.of(Constant.id("parachute")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.return_fuel",
                                                List.of(Constant.id("fuel_bucket"), Constant.id("fluid_canister")), 1, false
                                        )
                                )
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_LAUNCH_CHECKLIST_MARS,
                ManualTab.MISSION, 2, 30,
                "manual.galacticraft.entry.mars_checklist.title",
                Constant.id("compressed_desh"),
                Optional.of(ResearchCatalog.LUNAR_DEEP_SKY_SURVEY),
                "manual.galacticraft.hint.lunar_deep_sky",
                List.of(Constant.id("eva_orbital_chestplate"), Constant.id("cryo_thermal_chestplate"), Constant.id("geological_analyzer"), Constant.id("blank_data_drive")),
                List.of(
                        new ManualPage.LaunchChecklistPage(
                                "manual.galacticraft.entry.mars_checklist.check_title",
                                GCCelestialBodies.MARS.location(),
                                List.of(
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.oxygen_mask",
                                                List.of(Constant.id("eva_orbital_helmet"), Constant.id("cryo_thermal_helmet"), Constant.id("hyperbaric_hazard_helmet"), Constant.id("mk4_deep_space_helmet"), Constant.id("oxygen_mask")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.oxygen_tank",
                                                List.of(Constant.id("medium_oxygen_tank"), Constant.id("large_oxygen_tank"), Constant.id("infinite_oxygen_tank")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.thermal_suit",
                                                List.of(Constant.id("eva_orbital_chestplate"), Constant.id("cryo_thermal_chestplate"), Constant.id("hyperbaric_hazard_chestplate"), Constant.id("mk4_deep_space_chestplate")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.data_drive",
                                                List.of(Constant.id("blank_data_drive")), 1, false
                                        )
                                )
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_LAUNCH_CHECKLIST_VENUS,
                ManualTab.MISSION, 4, 40,
                "manual.galacticraft.entry.venus_checklist.title",
                Constant.id("hyperbaric_hazard_chestplate"),
                Optional.of(ResearchCatalog.VENUS_HYPERBARIC_HULLS),
                "manual.galacticraft.hint.venus_hyperbaric",
                List.of(Constant.id("hyperbaric_hazard_chestplate"), Constant.id("acid_neutralizer_module"), Constant.id("lead_ingot"), Constant.id("shield_controller")),
                List.of(
                        new ManualPage.LaunchChecklistPage(
                                "manual.galacticraft.entry.venus_checklist.check_title",
                                GCCelestialBodies.VENUS.location(),
                                List.of(
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.isothermal_t2",
                                                List.of(Constant.id("hyperbaric_hazard_chestplate"), Constant.id("mk4_deep_space_chestplate")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.lead_shielding",
                                                List.of(Constant.id("lead_ingot"), Constant.id("lonsdaleite_gem")), 1, true
                                        ),
                                        new ManualPage.LaunchChecklistPage.ChecklistRequirement(
                                                "manual.galacticraft.check.oxygen_tank",
                                                List.of(Constant.id("large_oxygen_tank"), Constant.id("infinite_oxygen_tank")), 1, true
                                        )
                                )
                        )
                )
        ));

        // =====================================================================
        // TAB 2: TINKERS' AEROSPACE MATERIALS & FLIGHT VIABILITY SIMULATOR
        // =====================================================================
        list.add(new ManualEntry(
                ENTRY_MATERIALS_SIMULATOR,
                ManualTab.MATERIALS, 1, 10,
                "manual.galacticraft.entry.flight_simulator.title",
                Constant.id("rocket_workbench"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("rocket_workbench"), Constant.id("aero_refurbishment_bench")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.flight_simulator.h1",
                                "manual.galacticraft.entry.flight_simulator.body1",
                                "info",
                                "manual.galacticraft.entry.flight_simulator.info1",
                                List.of(Constant.id("rocket_workbench"), Constant.id("aero_refurbishment_bench")),
                                List.of(ENTRY_MATERIALS_EARLY_ALLOYS, ENTRY_MATERIALS_ADVANCED_COMPOSITES)
                        ),
                        new ManualPage.PartMaterialPage(
                                "manual.galacticraft.entry.flight_simulator.calc_title",
                                List.of(),
                                true
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_SPACESUITS_AND_GEAR,
                ManualTab.MATERIALS, 1, 15,
                "manual.galacticraft.entry.spacesuits_and_gear.title",
                Constant.id("eva_orbital_helmet"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(
                        Constant.id("iva_flight_chestplate"),
                        Constant.id("iva_atmos_chestplate"),
                        Constant.id("eva_orbital_chestplate"),
                        Constant.id("cryo_thermal_chestplate"),
                        Constant.id("hyperbaric_hazard_chestplate"),
                        Constant.id("mk4_deep_space_chestplate"),
                        Constant.id("eva_rcs_tank"),
                        Constant.id("nitrogen_tank"),
                        Constant.id("chemistry_core"),
                        Constant.id("shield_controller"),
                        Constant.id("frequency_module"),
                        Constant.id("sensor_glasses"),
                        Constant.id("oxygen_gear"),
                        Constant.id("large_oxygen_tank")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.spacesuits_and_gear.h1",
                                "manual.galacticraft.entry.spacesuits_and_gear.body1",
                                "tip",
                                "manual.galacticraft.entry.spacesuits_and_gear.tip1",
                                List.of(Constant.id("iva_flight_helmet"), Constant.id("eva_orbital_helmet"), Constant.id("cryo_thermal_helmet"), Constant.id("hyperbaric_hazard_helmet"), Constant.id("mk4_deep_space_helmet")),
                                List.of(ENTRY_PLANETARY_HAZARDS, ENTRY_PART_WEAR_MAINTENANCE)
                        ),
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.spacesuits_and_gear.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("iva_flight_chestplate"), "manual.galacticraft.flow.suit.s1", "manual.galacticraft.flow.suit.d1", 0xFF3AD984),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("eva_orbital_chestplate"), "manual.galacticraft.flow.suit.s2", "manual.galacticraft.flow.suit.d2", 0xFF38D9F5),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("cryo_thermal_chestplate"), "manual.galacticraft.flow.suit.s3", "manual.galacticraft.flow.suit.d3", 0xFFF5A623),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("hyperbaric_hazard_chestplate"), "manual.galacticraft.flow.suit.s4", "manual.galacticraft.flow.suit.d4", 0xFFE5A91A),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("mk4_deep_space_chestplate"), "manual.galacticraft.flow.suit.s5", "manual.galacticraft.flow.suit.d5", 0xFF8F82FF)
                                ),
                                "manual.galacticraft.entry.spacesuits_and_gear.flow_cap"
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.spacesuits_and_gear.h2",
                                "manual.galacticraft.entry.spacesuits_and_gear.body2",
                                "info",
                                "manual.galacticraft.entry.spacesuits_and_gear.info2",
                                List.of(Constant.id("eva_rcs_tank"), Constant.id("shield_controller"), Constant.id("frequency_module"), Constant.id("sensor_glasses"), Constant.id("oxygen_gear")),
                                List.of(ENTRY_DIFFICULTY_PROFILES)
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.spacesuits_and_gear.craft_rcs",
                                Constant.id("eva_rcs_tank"),
                                "manual.galacticraft.entry.spacesuits_and_gear.craft_rcs_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MATERIALS_EARLY_ALLOYS,
                ManualTab.MATERIALS, 1, 20,
                "manual.galacticraft.entry.early_alloys.title",
                Constant.id("compressed_ferroniobium"),
                Optional.empty(),
                "manual.galacticraft.hint.ferroniobium",
                List.of(Constant.id("compressed_aluminum"), Constant.id("compressed_bronze"), Constant.id("compressed_steel"), Constant.id("compressed_ferroniobium"), Constant.id("compressed_meteoric_iron")),
                List.of(
                        new ManualPage.PartMaterialPage(
                                "manual.galacticraft.entry.early_alloys.list_title",
                                List.of(
                                        Constant.id("compressed_aluminum"),
                                        Constant.id("compressed_bronze"),
                                        Constant.id("compressed_steel"),
                                        Constant.id("compressed_ferroniobium"),
                                        Constant.id("compressed_meteoric_iron")
                                ),
                                false
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MATERIALS_ADVANCED_COMPOSITES,
                ManualTab.MATERIALS, 3, 30,
                "manual.galacticraft.entry.advanced_composites.title",
                Constant.id("compressed_titanium"),
                Optional.of(ResearchCatalog.LUNAR_VACUUM_METALLURGY),
                "manual.galacticraft.hint.lunar_vacuum",
                List.of(Constant.id("compressed_desh"), Constant.id("compressed_titanium"), Constant.id("lead_ingot"), Constant.id("carbon_fiber_plate"), Constant.id("compressed_niobium")),
                List.of(
                        new ManualPage.PartMaterialPage(
                                "manual.galacticraft.entry.advanced_composites.list_title",
                                List.of(
                                        Constant.id("compressed_desh"),
                                        Constant.id("compressed_titanium"),
                                        Constant.id("lead_shielding"),
                                        Constant.id("carbon_composite"),
                                        Constant.id("compressed_niobium")
                                ),
                                false
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MATERIALS_EXOTIC_OUTER,
                ManualTab.MATERIALS, 5, 40,
                "manual.galacticraft.entry.exotic_outer.title",
                Constant.id("superionic_ice_crystal"),
                Optional.of(ResearchCatalog.JUPITER_PALLADIUM_CATALYSIS),
                "manual.galacticraft.hint.outer_exotic",
                List.of(Constant.id("compressed_palladium"), Constant.id("compressed_magnesium"), Constant.id("lonsdaleite_gem"), Constant.id("superionic_ice_crystal")),
                List.of(
                        new ManualPage.PartMaterialPage(
                                "manual.galacticraft.entry.exotic_outer.list_title",
                                List.of(
                                        Constant.id("palladium_niobium"),
                                        Constant.id("magnesium_lithium"),
                                        Constant.id("lonsdaleite_lattice"),
                                        Constant.id("superionic_ice_crystal")
                                ),
                                false
                        )
                )
        ));

        // =====================================================================
        // TAB 3: INDUSTRIAL ENGINEERING, 3D MULTIBLOCKS & FLOWCHARTS
        // =====================================================================
        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_LAUNCH_PAD,
                ManualTab.MACHINES, 1, 10,
                "manual.galacticraft.entry.launch_pad_3d.title",
                Constant.id("rocket_launch_pad"),
                Optional.empty(),
                "manual.galacticraft.hint.era1_rocketry",
                List.of(Constant.id("rocket_launch_pad"), Constant.id("fuel_loader"), Constant.id("reinforced_launch_pad")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.launch_pad_3d.mb_title",
                                "manual.galacticraft.entry.launch_pad_3d.caption",
                                List.of(
                                        List.of("PPP ", "PPPF", "PPP ")
                                ),
                                orderedPalette(
                                        "P", Constant.id("rocket_launch_pad"),
                                        "F", Constant.id("fuel_loader")
                                )
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.launch_pad_3d.recipe",
                                Constant.id("rocket_launch_pad"),
                                "manual.galacticraft.entry.launch_pad_3d.recipe_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_PART_WEAR_MAINTENANCE,
                ManualTab.MACHINES, 1, 15,
                "manual.galacticraft.entry.part_wear.title",
                Constant.id("aerospace_repair_kit"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("aerospace_repair_kit"), Constant.id("aero_refurbishment_bench"), Constant.id("blue_solar_wafer"), Constant.id("oxygen_fan"), Constant.id("thermal_heating_coil"), Constant.id("actuator_module")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.part_wear.h1",
                                "manual.galacticraft.entry.part_wear.body1",
                                "tip",
                                "manual.galacticraft.entry.part_wear.tip1",
                                List.of(Constant.id("aerospace_repair_kit"), Constant.id("aero_refurbishment_bench"), Constant.id("blue_solar_wafer"), Constant.id("thermal_heating_coil"), Constant.id("actuator_module")),
                                List.of(ENTRY_DIFFICULTY_PROFILES, ENTRY_SPACESUITS_AND_GEAR, ENTRY_MULTIBLOCK_SOLAR)
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.part_wear.craft_kit",
                                Constant.id("aerospace_repair_kit"),
                                "manual.galacticraft.entry.part_wear.craft_kit_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_AIRLOCK,
                ManualTab.MACHINES, 1, 20,
                "manual.galacticraft.entry.airlock_3d.title",
                Constant.id("air_lock_controller"),
                Optional.of(ResearchCatalog.EARTH_VACUUM_SEALING),
                "manual.galacticraft.hint.vacuum_sealing",
                List.of(Constant.id("air_lock_frame"), Constant.id("air_lock_controller"), Constant.id("oxygen_sealer"), Constant.id("vacuum_glass")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.airlock_3d.mb_title",
                                "manual.galacticraft.entry.airlock_3d.caption",
                                List.of(
                                        List.of("FFFF"),
                                        List.of("FSSF"),
                                        List.of("FSSF"),
                                        List.of("FCFF")
                                ),
                                orderedPalette(
                                        "F", Constant.id("air_lock_frame"),
                                        "C", Constant.id("air_lock_controller"),
                                        "S", Constant.id("air_lock_seal")
                                )
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.airlock_3d.h1",
                                "manual.galacticraft.entry.airlock_3d.body1",
                                "tip",
                                "manual.galacticraft.entry.airlock_3d.tip1",
                                List.of(Constant.id("air_lock_frame"), Constant.id("air_lock_controller"), Constant.id("oxygen_sealer")),
                                List.of(ENTRY_MULTIBLOCK_SOLAR)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_SOLAR,
                ManualTab.MACHINES, 1, 30,
                "manual.galacticraft.entry.solar_panel_3d.title",
                Constant.id("basic_solar_panel"),
                Optional.of(ResearchCatalog.EARLY_SOLAR_PHOTOVOLTAICS),
                "manual.galacticraft.hint.early_solar",
                List.of(Constant.id("basic_solar_panel"), Constant.id("advanced_solar_panel"), Constant.id("aluminum_wire"), Constant.id("energy_storage_module")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.solar_panel_3d.mb_title",
                                "manual.galacticraft.entry.solar_panel_3d.caption",
                                List.of(
                                        List.of("BWE")
                                ),
                                orderedPalette(
                                        "B", Constant.id("basic_solar_panel"),
                                        "W", Constant.id("aluminum_wire"),
                                        "E", Constant.id("energy_storage_module")
                                )
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.solar_panel_3d.h1",
                                "manual.galacticraft.entry.solar_panel_3d.body1",
                                "warn",
                                "manual.galacticraft.entry.solar_panel_3d.warn1",
                                List.of(Constant.id("basic_solar_panel"), Constant.id("advanced_solar_panel"), Constant.id("atomic_battery")),
                                List.of(ENTRY_MATERIALS_SIMULATOR)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_CRYO,
                ManualTab.MACHINES, 2, 35,
                "manual.galacticraft.entry.cryo_3d.title",
                Constant.id("cryogenic_chamber"),
                Optional.of(ResearchCatalog.LUNAR_POLAR_ELECTROLYSIS),
                "manual.galacticraft.hint.lunar_electrolysis",
                List.of(Constant.id("cryogenic_chamber"), Constant.id("electrolytic_separator"), Constant.id("oxygen_storage_module")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.cryo_3d.mb_title",
                                "manual.galacticraft.entry.cryo_3d.caption",
                                List.of(
                                        List.of("C"),
                                        List.of("P"),
                                        List.of("P")
                                ),
                                orderedPalette(
                                        "C", Constant.id("cryogenic_chamber"),
                                        "P", Constant.id("cryogenic_chamber_part")
                                )
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_MODULAR_HANGAR,
                ManualTab.MACHINES, 1, 12,
                "manual.galacticraft.entry.modular_hangar_3d.title",
                Constant.id("hangar_terminal"),
                Optional.empty(),
                "manual.galacticraft.hint.era1_rocketry",
                List.of(Constant.id("hangar_terminal"), Constant.id("reinforced_launch_pad")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.modular_hangar_3d.mb_title",
                                "manual.galacticraft.entry.modular_hangar_3d.caption",
                                List.of(
                                        List.of("PPP ", "PPPT", "PPP ")
                                ),
                                orderedPalette(
                                        "P", Constant.id("reinforced_launch_pad"),
                                        "T", Constant.id("hangar_terminal")
                                )
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.modular_hangar_3d.recipe",
                                Constant.id("hangar_terminal"),
                                "manual.galacticraft.entry.modular_hangar_3d.recipe_cap"
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.modular_hangar_3d.h1",
                                "manual.galacticraft.entry.modular_hangar_3d.body1",
                                "tip",
                                "manual.galacticraft.entry.modular_hangar_3d.tip1",
                                List.of(
                                        Constant.id("hangar_terminal"),
                                        Constant.id("reinforced_launch_pad"),
                                        Constant.id("platform_upgrade_assembly_mk1"),
                                        Constant.id("platform_upgrade_safety_mk1")
                                ),
                                List.of(
                                        ENTRY_PLATFORM_ADAPTIVE_UPGRADES,
                                        ENTRY_MULTIBLOCK_LANDING_PAD,
                                        ENTRY_MULTIBLOCK_VEHICLE_PAD,
                                        ENTRY_FLIGHT_OPS_DATAPAD
                                )
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_LANDING_PAD,
                ManualTab.MACHINES, 2, 14,
                "manual.galacticraft.entry.landing_pad_3d.title",
                Constant.id("landing_pad_terminal"),
                Optional.empty(),
                "manual.galacticraft.hint.era1_rocketry",
                List.of(Constant.id("landing_pad_terminal"), Constant.id("reinforced_launch_pad")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.landing_pad_3d.mb_title",
                                "manual.galacticraft.entry.landing_pad_3d.caption",
                                List.of(
                                        List.of("PPP ", "PPPL", "PPP ")
                                ),
                                orderedPalette(
                                        "P", Constant.id("reinforced_launch_pad"),
                                        "L", Constant.id("landing_pad_terminal")
                                )
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.landing_pad_3d.recipe",
                                Constant.id("landing_pad_terminal"),
                                "manual.galacticraft.entry.landing_pad_3d.recipe_cap"
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.landing_pad_3d.h1",
                                "manual.galacticraft.entry.landing_pad_3d.body1",
                                "info",
                                "manual.galacticraft.entry.landing_pad_3d.tip1",
                                List.of(
                                        Constant.id("landing_pad_terminal"),
                                        Constant.id("reinforced_launch_pad"),
                                        Constant.id("platform_upgrade_propellant_mk1"),
                                        Constant.id("platform_upgrade_telemetry_mk1")
                                ),
                                List.of(
                                        ENTRY_PLATFORM_ADAPTIVE_UPGRADES,
                                        ENTRY_MULTIBLOCK_MODULAR_HANGAR,
                                        ENTRY_FLIGHT_OPS_DATAPAD
                                )
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_VEHICLE_PAD,
                ManualTab.MACHINES, 2, 15,
                "manual.galacticraft.entry.vehicle_pad_3d.title",
                Constant.id("vehicle_pad_terminal"),
                Optional.empty(),
                "manual.galacticraft.hint.era1_rocketry",
                List.of(
                        Constant.id("vehicle_pad_terminal"),
                        Constant.id("reinforced_launch_pad")
                ),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.vehicle_pad_3d.mb_title",
                                "manual.galacticraft.entry.vehicle_pad_3d.caption",
                                List.of(
                                        List.of("PPP ", "PPPV", "PPP ")
                                ),
                                orderedPalette(
                                        "P", Constant.id("reinforced_launch_pad"),
                                        "V", Constant.id("vehicle_pad_terminal")
                                )
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.vehicle_pad_3d.recipe",
                                Constant.id("vehicle_pad_terminal"),
                                "manual.galacticraft.entry.vehicle_pad_3d.recipe_cap"
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.vehicle_pad_3d.h1",
                                "manual.galacticraft.entry.vehicle_pad_3d.body1",
                                "tip",
                                "manual.galacticraft.entry.vehicle_pad_3d.tip1",
                                List.of(
                                        Constant.id("vehicle_pad_terminal"),
                                        Constant.id("platform_upgrade_power_mk2"),
                                        Constant.id("platform_upgrade_maintenance_mk2"),
                                        Constant.id("aerospace_repair_kit")
                                ),
                                List.of(
                                        ENTRY_VEHICLES_ASSEMBLY,
                                        ENTRY_PLATFORM_ADAPTIVE_UPGRADES,
                                        ENTRY_FLIGHT_OPS_DATAPAD
                                )
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_PLATFORM_ADAPTIVE_UPGRADES,
                ManualTab.MACHINES, 1, 16,
                "manual.galacticraft.entry.platform_adaptive_upgrades.title",
                Constant.id("platform_upgrade_assembly_mk1"),
                Optional.empty(),
                "manual.galacticraft.hint.era1_rocketry",
                List.of(
                        Constant.id("platform_upgrade_assembly_mk1"),
                        Constant.id("platform_upgrade_assembly_mk2"),
                        Constant.id("platform_upgrade_assembly_mk3"),
                        Constant.id("platform_upgrade_propellant_mk1"),
                        Constant.id("platform_upgrade_propellant_mk2"),
                        Constant.id("platform_upgrade_propellant_mk3"),
                        Constant.id("platform_upgrade_safety_mk1"),
                        Constant.id("platform_upgrade_safety_mk2"),
                        Constant.id("platform_upgrade_safety_mk3"),
                        Constant.id("platform_upgrade_maintenance_mk1"),
                        Constant.id("platform_upgrade_maintenance_mk2"),
                        Constant.id("platform_upgrade_maintenance_mk3"),
                        Constant.id("platform_upgrade_telemetry_mk1"),
                        Constant.id("platform_upgrade_telemetry_mk2"),
                        Constant.id("platform_upgrade_telemetry_mk3"),
                        Constant.id("platform_upgrade_power_mk1"),
                        Constant.id("platform_upgrade_power_mk2"),
                        Constant.id("platform_upgrade_power_mk3")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.platform_adaptive_upgrades.h1",
                                "manual.galacticraft.entry.platform_adaptive_upgrades.body1",
                                "info",
                                "manual.galacticraft.entry.platform_adaptive_upgrades.tip1",
                                List.of(
                                        Constant.id("platform_upgrade_assembly_mk1"),
                                        Constant.id("platform_upgrade_propellant_mk1"),
                                        Constant.id("platform_upgrade_safety_mk1"),
                                        Constant.id("platform_upgrade_maintenance_mk1"),
                                        Constant.id("platform_upgrade_telemetry_mk1"),
                                        Constant.id("platform_upgrade_power_mk1")
                                ),
                                List.of(
                                        ENTRY_MULTIBLOCK_MODULAR_HANGAR,
                                        ENTRY_MULTIBLOCK_LANDING_PAD,
                                        ENTRY_MULTIBLOCK_VEHICLE_PAD
                                )
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.platform_adaptive_upgrades.h2",
                                "manual.galacticraft.entry.platform_adaptive_upgrades.body2",
                                "warn",
                                "manual.galacticraft.entry.platform_adaptive_upgrades.tip2",
                                List.of(
                                        Constant.id("platform_upgrade_assembly_mk3"),
                                        Constant.id("platform_upgrade_propellant_mk3"),
                                        Constant.id("platform_upgrade_safety_mk3"),
                                        Constant.id("platform_upgrade_telemetry_mk3")
                                ),
                                List.of(
                                        ENTRY_PLANETARY_DISASTERS,
                                        ENTRY_FLIGHT_OPS_DATAPAD
                                )
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.platform_adaptive_upgrades.recipe1",
                                Constant.id("platform_upgrade_assembly_mk1"),
                                "manual.galacticraft.entry.platform_adaptive_upgrades.recipe1_cap"
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.platform_adaptive_upgrades.recipe2",
                                Constant.id("platform_upgrade_safety_mk1"),
                                "manual.galacticraft.entry.platform_adaptive_upgrades.recipe2_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_FLIGHT_OPS_DATAPAD,
                ManualTab.LAB_LOG, 5, 30,
                "manual.galacticraft.entry.flight_ops_datapad.title",
                Constant.id("datapad_antenna_mk3"),
                Optional.of(ResearchCatalog.QUANTUM_SUPERCOMPUTING_CORES),
                "manual.galacticraft.hint.quantum_flight_ops",
                List.of(
                        Constant.id("datapad_antenna_mk1"),
                        Constant.id("datapad_antenna_mk2"),
                        Constant.id("datapad_antenna_mk3"),
                        Constant.id("aerospace_manual"),
                        Constant.id("platform_upgrade_telemetry_mk3")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.flight_ops_datapad.h1",
                                "manual.galacticraft.entry.flight_ops_datapad.body1",
                                "tip",
                                "manual.galacticraft.entry.flight_ops_datapad.tip1",
                                List.of(
                                        Constant.id("aerospace_manual"),
                                        Constant.id("datapad_antenna_mk1"),
                                        Constant.id("datapad_antenna_mk2"),
                                        Constant.id("datapad_antenna_mk3")
                                ),
                                List.of(
                                        ENTRY_PLATFORM_ADAPTIVE_UPGRADES,
                                        ENTRY_MULTIBLOCK_MODULAR_HANGAR,
                                        ENTRY_MULTIBLOCK_LANDING_PAD,
                                        ENTRY_MULTIBLOCK_VEHICLE_PAD
                                )
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.flight_ops_datapad.recipe1",
                                Constant.id("datapad_antenna_mk1"),
                                "manual.galacticraft.entry.flight_ops_datapad.recipe1_cap"
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.flight_ops_datapad.recipe2",
                                Constant.id("datapad_antenna_mk2"),
                                "manual.galacticraft.entry.flight_ops_datapad.recipe2_cap"
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.flight_ops_datapad.recipe3",
                                Constant.id("datapad_antenna_mk3"),
                                "manual.galacticraft.entry.flight_ops_datapad.recipe3_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_FUSION_REACTOR,
                ManualTab.MACHINES, 5, 36,
                "manual.galacticraft.entry.fusion_reactor_3d.title",
                Constant.id("helium3_fusion_reactor"),
                Optional.of(ResearchCatalog.ZERO_G_ANEUTRONIC_MHD_FUSION),
                "manual.galacticraft.hint.helium3_fusion",
                List.of(
                        Constant.id("helium3_fusion_reactor"),
                        Constant.id("fusion_reactor_casing"),
                        Constant.id("fusion_magnet_coil"),
                        Constant.id("fusion_plasma_glass"),
                        Constant.id("helium3_fusion_cell")
                ),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.fusion_reactor_3d.mb_title",
                                "manual.galacticraft.entry.fusion_reactor_3d.caption",
                                List.of(
                                        List.of("CCC", "CMC", "CCC"),
                                        List.of("MGM", "G G", "MRM"),
                                        List.of("CCC", "CMC", "CCC")
                                ),
                                orderedPalette(
                                        "C", Constant.id("fusion_reactor_casing"),
                                        "M", Constant.id("fusion_magnet_coil"),
                                        "G", Constant.id("fusion_plasma_glass"),
                                        "R", Constant.id("helium3_fusion_reactor")
                                )
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.fusion_reactor_3d.h1",
                                "manual.galacticraft.entry.fusion_reactor_3d.body1",
                                "tip",
                                "manual.galacticraft.entry.fusion_reactor_3d.tip1",
                                List.of(
                                        Constant.id("helium3_fusion_reactor"),
                                        Constant.id("fusion_reactor_casing"),
                                        Constant.id("fusion_magnet_coil"),
                                        Constant.id("fusion_plasma_glass")
                                ),
                                List.of(ENTRY_CHAIN_HELIUM3_FUSION)
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.fusion_reactor_3d.recipe",
                                Constant.id("helium3_fusion_reactor"),
                                "manual.galacticraft.entry.fusion_reactor_3d.recipe_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_INDUSTRIAL_ARC_FURNACE,
                ManualTab.MACHINES, 1, 5,
                "manual.galacticraft.entry.industrial_arc_furnace.title",
                Constant.id("metallurgy_core"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(
                        Constant.id("metallurgy_core"),
                        Constant.id("aerospace_chassis"),
                        Constant.id("heavy_engineering_block"),
                        Constant.id("universal_io_port"),
                        Constant.id("reinforced_chamber_glass"),
                        Constant.id("aerospace_visor")
                ),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.industrial_arc_furnace.mb_title",
                                "manual.galacticraft.entry.industrial_arc_furnace.caption",
                                List.of(
                                        List.of("HMI", "IHI"),
                                        List.of("CGC", "CHC")
                                ),
                                orderedPalette(
                                        "M", Constant.id("metallurgy_core"),
                                        "H", Constant.id("heavy_engineering_block"),
                                        "C", Constant.id("aerospace_chassis"),
                                        "I", Constant.id("universal_io_port"),
                                        "G", Constant.id("reinforced_chamber_glass")
                                ),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.industrial_arc_furnace.h1",
                                "manual.galacticraft.entry.industrial_arc_furnace.body1",
                                "tip",
                                "manual.galacticraft.entry.industrial_arc_furnace.tip1",
                                List.of(
                                        Constant.id("metallurgy_core"),
                                        Constant.id("standard_wrench"),
                                        Constant.id("aerospace_visor")
                                ),
                                List.of()
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_VACUUM_INFUSER,
                ManualTab.MACHINES, 2, 12,
                "manual.galacticraft.entry.vacuum_infuser.title",
                Constant.id("metallurgy_core"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("metallurgy_core"), Constant.id("reinforced_chamber_glass"), Constant.id("heavy_engineering_block"), Constant.id("universal_io_port"), Constant.id("titanium_ingot"), Constant.id("niobium_ingot")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.vacuum_infuser.mb_title",
                                "manual.galacticraft.entry.vacuum_infuser.caption",
                                List.of(List.of("CI", "II"), List.of("MG", "GG"), List.of("HH", "CC")),
                                orderedPalette("M", Constant.id("metallurgy_core"), "H", Constant.id("heavy_engineering_block"), "C", Constant.id("aerospace_chassis"), "I", Constant.id("universal_io_port"), "G", Constant.id("reinforced_chamber_glass")),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.vacuum_infuser.h1",
                                "manual.galacticraft.entry.vacuum_infuser.body1",
                                "tip",
                                "manual.galacticraft.entry.vacuum_infuser.tip1",
                                List.of(Constant.id("metallurgy_core"), Constant.id("titanium_ingot"), Constant.id("niobium_ingot")),
                                List.of(ENTRY_MULTIBLOCK_INDUSTRIAL_ARC_FURNACE)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_COMPOSITE_AUTOCLAVE,
                ManualTab.MACHINES, 2, 14,
                "manual.galacticraft.entry.composite_autoclave.title",
                Constant.id("carbon_fiber_plate"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("metallurgy_core"), Constant.id("heavy_engineering_block"), Constant.id("reinforced_chamber_glass"), Constant.id("universal_io_port"), Constant.id("carbon_fiber_plate")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.composite_autoclave.mb_title",
                                "manual.galacticraft.entry.composite_autoclave.caption",
                                List.of(List.of("HI", "MI", "II"), List.of("GG", "HH", "CC")),
                                orderedPalette("M", Constant.id("metallurgy_core"), "H", Constant.id("heavy_engineering_block"), "C", Constant.id("aerospace_chassis"), "I", Constant.id("universal_io_port"), "G", Constant.id("reinforced_chamber_glass")),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.composite_autoclave.h1",
                                "manual.galacticraft.entry.composite_autoclave.body1",
                                "tip",
                                "manual.galacticraft.entry.composite_autoclave.tip1",
                                List.of(Constant.id("carbon_fiber_plate"), Constant.id("ablative_heat_tile"), Constant.id("sofi_insulation")),
                                List.of()
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_CHEMICAL_LEACHING,
                ManualTab.MACHINES, 3, 16,
                "manual.galacticraft.entry.chemical_leaching.title",
                Constant.id("chemistry_core"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("chemistry_core"), Constant.id("reinforced_chamber_glass"), Constant.id("heavy_engineering_block"), Constant.id("universal_io_port"), Constant.id("sulfuric_acid_bucket")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.chemical_leaching.mb_title",
                                "manual.galacticraft.entry.chemical_leaching.caption",
                                List.of(List.of("IHI", "IHI"), List.of("GKG", "CGG"), List.of("CHH", "CHC")),
                                orderedPalette("K", Constant.id("chemistry_core"), "H", Constant.id("heavy_engineering_block"), "C", Constant.id("aerospace_chassis"), "I", Constant.id("universal_io_port"), "G", Constant.id("reinforced_chamber_glass")),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.CHEMICAL_LEACHING_PLANT_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.chemical_leaching.h1",
                                "manual.galacticraft.entry.chemical_leaching.body1",
                                "tip",
                                "manual.galacticraft.entry.chemical_leaching.tip1",
                                List.of(Constant.id("chemistry_core"), Constant.id("sulfuric_acid_bucket"), Constant.id("niobium_oxide")),
                                List.of(ENTRY_CHAIN_ACID_LEACHING)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_REGOLITH_DESORBER,
                ManualTab.MACHINES, 2, 18,
                "manual.galacticraft.entry.regolith_desorber.title",
                Constant.id("helium3_cell"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("metallurgy_core"), Constant.id("heavy_engineering_block"), Constant.id("aerospace_chassis"), Constant.id("reinforced_chamber_glass"), Constant.id("universal_io_port")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.regolith_desorber.mb_title",
                                "manual.galacticraft.entry.regolith_desorber.caption",
                                List.of(List.of("HMCC", "IHII"), List.of("IHHG", "CCCI")),
                                orderedPalette("M", Constant.id("metallurgy_core"), "H", Constant.id("heavy_engineering_block"), "C", Constant.id("aerospace_chassis"), "I", Constant.id("universal_io_port"), "G", Constant.id("reinforced_chamber_glass")),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.regolith_desorber.h1",
                                "manual.galacticraft.entry.regolith_desorber.body1",
                                "tip",
                                "manual.galacticraft.entry.regolith_desorber.tip1",
                                List.of(Constant.id("metallurgy_core"), Constant.id("helium3_cell"), Constant.id("silicon")),
                                List.of(ENTRY_CHAIN_HELIUM3_FUSION)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MACHINE_ROLLING_PRESS,
                ManualTab.MACHINES, 1, 20,
                "manual.galacticraft.entry.rolling_press.title",
                Constant.id("industrial_rolling_press"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("industrial_rolling_press"), Constant.id("steel_ingot"), Constant.id("bronze_ingot"), Constant.id("compressed_steel"), Constant.id("compressed_lead")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.rolling_press.h1",
                                "manual.galacticraft.entry.rolling_press.body1",
                                "tip",
                                "manual.galacticraft.entry.rolling_press.tip1",
                                List.of(Constant.id("industrial_rolling_press"), Constant.id("steel_ingot"), Constant.id("compressed_steel")),
                                List.of(ENTRY_MULTIBLOCK_INDUSTRIAL_ARC_FURNACE)
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.rolling_press.recipe",
                                Constant.id("industrial_rolling_press"),
                                "manual.galacticraft.entry.rolling_press.recipe_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_REFINERY,
                ManualTab.MACHINES, 1, 21,
                "manual.galacticraft.entry.refinery_3d.title",
                Constant.id("fuel_bucket"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("chemistry_core"), Constant.id("crude_oil_bucket"), Constant.id("fuel_bucket"), Constant.id("sulfur"), Constant.id("polymer_resin")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.refinery_3d.mb_title",
                                "manual.galacticraft.entry.refinery_3d.caption",
                                List.of(List.of("II", "II"), List.of("MG", "HG"), List.of("GG", "CC")),
                                orderedPalette("M", Constant.id("chemistry_core"), "H", Constant.id("heavy_engineering_block"), "C", Constant.id("aerospace_chassis"), "I", Constant.id("universal_io_port"), "G", Constant.id("reinforced_chamber_glass")),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.REFINERY_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.refinery_3d.h1",
                                "manual.galacticraft.entry.refinery_3d.body1",
                                "tip",
                                "manual.galacticraft.entry.refinery_3d.tip1",
                                List.of(Constant.id("chemistry_core"), Constant.id("crude_oil_bucket"), Constant.id("fuel_bucket"), Constant.id("sulfur"), Constant.id("polymer_resin")),
                                List.of(ENTRY_MULTIBLOCK_CRYOGENIC_GAS_PLANT)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_CRYOGENIC_GAS_PLANT,
                ManualTab.MACHINES, 2, 22,
                "manual.galacticraft.entry.cryogenic_gas_plant_3d.title",
                Constant.id("liquid_oxygen_bucket"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("chemistry_core"), Constant.id("liquid_oxygen_bucket"), Constant.id("liquid_nitrogen_bucket"), Constant.id("liquid_helium_bucket"), Constant.id("liquid_xenon_bucket")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.cryogenic_gas_plant_3d.mb_title",
                                "manual.galacticraft.entry.cryogenic_gas_plant_3d.caption",
                                List.of(List.of("IMI", "III"), List.of("HCG", "CHG")),
                                orderedPalette("M", Constant.id("chemistry_core"), "H", Constant.id("heavy_engineering_block"), "C", Constant.id("aerospace_chassis"), "I", Constant.id("universal_io_port"), "G", Constant.id("reinforced_chamber_glass")),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.cryogenic_gas_plant_3d.h1",
                                "manual.galacticraft.entry.cryogenic_gas_plant_3d.body1",
                                "tip",
                                "manual.galacticraft.entry.cryogenic_gas_plant_3d.tip1",
                                List.of(Constant.id("chemistry_core"), Constant.id("liquid_oxygen_bucket"), Constant.id("liquid_nitrogen_bucket"), Constant.id("liquid_argon_bucket")),
                                List.of(ENTRY_MULTIBLOCK_SABATIER_REACTOR, ENTRY_CHAIN_SABATIER)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MULTIBLOCK_SABATIER_REACTOR,
                ManualTab.MACHINES, 3, 23,
                "manual.galacticraft.entry.sabatier_reactor_3d.title",
                Constant.id("liquid_methane_bucket"),
                Optional.empty(),
                "manual.galacticraft.hint.martian_sabatier",
                List.of(Constant.id("chemistry_core"), Constant.id("liquid_methane_bucket"), Constant.id("liquid_n2o4_bucket"), Constant.id("srb_propellant_grain"), Constant.id("niobium_ingot")),
                List.of(
                        new ManualPage.Multiblock3DPage(
                                "manual.galacticraft.entry.sabatier_reactor_3d.mb_title",
                                "manual.galacticraft.entry.sabatier_reactor_3d.caption",
                                List.of(List.of("IMI", "III"), List.of("CGH", "HHC")),
                                orderedPalette("M", Constant.id("chemistry_core"), "H", Constant.id("heavy_engineering_block"), "C", Constant.id("aerospace_chassis"), "I", Constant.id("universal_io_port"), "G", Constant.id("reinforced_chamber_glass")),
                                Optional.of(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.sabatier_reactor_3d.h1",
                                "manual.galacticraft.entry.sabatier_reactor_3d.body1",
                                "tip",
                                "manual.galacticraft.entry.sabatier_reactor_3d.tip1",
                                List.of(Constant.id("chemistry_core"), Constant.id("niobium_ingot"), Constant.id("palladium_ingot"), Constant.id("srb_propellant_grain")),
                                List.of(ENTRY_CHAIN_SABATIER)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MACHINE_FABRICATOR,
                ManualTab.MACHINES, 1, 38,
                "manual.galacticraft.entry.circuit_fabricator.title",
                Constant.id("circuit_fabricator"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("circuit_fabricator"), Constant.id("basic_wafer"), Constant.id("advanced_wafer"), Constant.id("silicon")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.circuit_fabricator.h1",
                                "manual.galacticraft.entry.circuit_fabricator.body1",
                                "tip",
                                "manual.galacticraft.entry.circuit_fabricator.tip1",
                                List.of(Constant.id("circuit_fabricator"), Constant.id("basic_wafer"), Constant.id("advanced_wafer")),
                                List.of(ENTRY_CHAIN_NIOBIUM)
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.circuit_fabricator.recipe",
                                Constant.id("circuit_fabricator"),
                                "manual.galacticraft.entry.circuit_fabricator.recipe_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_CHAIN_NIOBIUM,
                ManualTab.MACHINES, 1, 40,
                "manual.galacticraft.entry.niobium_chain.title",
                Constant.id("ferroniobium_ingot"),
                Optional.of(ResearchCatalog.FERRONIOBIUM_ALUMINOTHERMY),
                "manual.galacticraft.hint.ferroniobium",
                List.of(Constant.id("raw_niobium"), Constant.id("niobium_oxide"), Constant.id("ferroniobium_ingot"), Constant.id("niobium_ingot"), Constant.id("compressed_niobium"), Constant.id("superconducting_coil")),
                List.of(
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.niobium_chain.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("raw_niobium"), "manual.galacticraft.flow.nb.s1", "manual.galacticraft.flow.nb.d1", 0xFF60A5FA),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("niobium_oxide"), "manual.galacticraft.flow.nb.s2", "manual.galacticraft.flow.nb.d2", 0xFF38BDF8),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("ferroniobium_ingot"), "manual.galacticraft.flow.nb.s3", "manual.galacticraft.flow.nb.d3", 0xFFF59E0B),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("niobium_ingot"), "manual.galacticraft.flow.nb.s4", "manual.galacticraft.flow.nb.d4", 0xFFA855F7),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("superconducting_coil"), "manual.galacticraft.flow.nb.s5", "manual.galacticraft.flow.nb.d5", 0xFF10B981)
                                ),
                                "manual.galacticraft.entry.niobium_chain.caption"
                        ),
                        new ManualPage.InfuserPage(
                                "manual.galacticraft.entry.niobium_chain.infuser_title",
                                Constant.id("metallurgic_infusing/ferroniobium_from_iron"),
                                "block.galacticraft.vacuum_metallurgic_infuser",
                                List.of(Constant.id("niobium_oxide"), ResourceLocation.withDefaultNamespace("iron_ingot")),
                                Constant.id("ferroniobium_ingot"),
                                "manual.galacticraft.entry.niobium_chain.infuser_note"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_CHAIN_SABATIER,
                ManualTab.MACHINES, 3, 50,
                "manual.galacticraft.entry.sabatier_chain.title",
                Constant.id("liquid_methane_bucket"),
                Optional.of(ResearchCatalog.MARTIAN_SABATIER_ISRU),
                "manual.galacticraft.hint.martian_sabatier",
                List.of(Constant.id("chemistry_core"), Constant.id("liquid_methane_bucket"), Constant.id("liquid_n2o4_bucket"), Constant.id("electrolytic_separator")),
                List.of(
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.sabatier_chain.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("chemistry_core"), "manual.galacticraft.flow.sab.s1", "manual.galacticraft.flow.sab.d1", 0xFFEF4444),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("electrolytic_separator"), "manual.galacticraft.flow.sab.s2", "manual.galacticraft.flow.sab.d2", 0xFF38BDF8),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("niobium_ingot"), "manual.galacticraft.flow.sab.s3", "manual.galacticraft.flow.sab.d3", 0xFF10B981),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("liquid_methane_bucket"), "manual.galacticraft.flow.sab.s4", "manual.galacticraft.flow.sab.d4", 0xFF34D399)
                                ),
                                "manual.galacticraft.entry.sabatier_chain.caption"
                        ),
                        new ManualPage.InfuserPage(
                                "manual.galacticraft.entry.sabatier_chain.reactor_title",
                                Constant.id("sabatier/sabatier_methalox_h2"),
                                "block.galacticraft.sabatier_chemical_reactor",
                                List.of(Constant.id("fluid_canister"), Constant.id("liquid_hydrogen_bucket")),
                                Constant.id("liquid_methane_bucket"),
                                "manual.galacticraft.entry.sabatier_chain.reactor_note"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_CHAIN_ACID_LEACHING,
                ManualTab.MACHINES, 4, 60,
                "manual.galacticraft.entry.acid_leaching.title",
                Constant.id("chemistry_core"),
                Optional.of(ResearchCatalog.VENUS_ACID_LEACHING),
                "manual.galacticraft.hint.venus_leaching",
                List.of(Constant.id("chemistry_core"), Constant.id("sulfuric_acid_bucket"), Constant.id("raw_niobium"), Constant.id("raw_titanium")),
                List.of(
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.acid_leaching.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("sulfuric_acid_bucket"), "manual.galacticraft.flow.acid.s1", "manual.galacticraft.flow.acid.d1", 0xFFEAB308),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("chemistry_core"), "manual.galacticraft.flow.acid.s2", "manual.galacticraft.flow.acid.d2", 0xFFF97316),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("niobium_oxide"), "manual.galacticraft.flow.acid.s3", "manual.galacticraft.flow.acid.d3", 0xFF10B981)
                                ),
                                "manual.galacticraft.entry.acid_leaching.caption"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_CHAIN_HELIUM3_FUSION,
                ManualTab.MACHINES, 5, 70,
                "manual.galacticraft.entry.helium3_fusion.title",
                Constant.id("helium3_fusion_reactor"),
                Optional.of(ResearchCatalog.ZERO_G_ANEUTRONIC_MHD_FUSION),
                "manual.galacticraft.hint.helium3_fusion",
                List.of(Constant.id("metallurgy_core"), Constant.id("isotopic_centrifuge"), Constant.id("helium3_cell"), Constant.id("helium3_fusion_cell"), Constant.id("helium3_fusion_reactor")),
                List.of(
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.helium3_fusion.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("metallurgy_core"), "manual.galacticraft.flow.he3.s1", "manual.galacticraft.flow.he3.d1", 0xFF38BDF8),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("isotopic_centrifuge"), "manual.galacticraft.flow.he3.s2", "manual.galacticraft.flow.he3.d2", 0xFFA855F7),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("helium3_fusion_cell"), "manual.galacticraft.flow.he3.s3", "manual.galacticraft.flow.he3.d3", 0xFF22D3EE),
                                        new ManualPage.FlowchartPage.FlowStep(Constant.id("helium3_fusion_reactor"), "manual.galacticraft.flow.he3.s4", "manual.galacticraft.flow.he3.d4", 0xFF10B981)
                                ),
                                "manual.galacticraft.entry.helium3_fusion.caption"
                        )
                )
        ));

        // =====================================================================
        // TAB 4: PLANETARY ATLAS & ORE STRATIGRAPHY (ALL 10 SOLAR SYSTEM BODIES)
        // =====================================================================
        list.add(planetEntry(ENTRY_ATLAS_EARTH, 1, 10, GCCelestialBodies.EARTH.location(), Constant.id("niobium_ore"), Optional.empty(), "manual.galacticraft.hint.default",
                "manual.galacticraft.atlas.earth.title", "manual.galacticraft.atlas.earth.hazards",
                List.of(
                        ore(Constant.id("aluminum_ore"), "block.galacticraft.aluminum_ore", -64, 32, 1.4, 0xFFD8E2EC),
                        ore(Constant.id("tin_ore"), "block.galacticraft.tin_ore", -16, 48, 1.3, 0xFFC0CBD6),
                        ore(Constant.id("silicon_ore"), "block.galacticraft.silicon_ore", -48, 24, 1.0, 0xFF7B8AA0),
                        ore(Constant.id("niobium_ore"), "block.galacticraft.niobium_ore", -56, 16, 0.8, 0xFF5FA8D3)
                )));

        list.add(planetEntry(ENTRY_ATLAS_MOON, 1, 20, GCCelestialBodies.MOON.location(), Constant.id("moon_turf"), Optional.empty(), "manual.galacticraft.hint.moon_ephemeris",
                "manual.galacticraft.atlas.moon.title", "manual.galacticraft.atlas.moon.hazards",
                List.of(
                        ore(Constant.id("moon_copper_ore"), "block.galacticraft.moon_copper_ore", 12, 72, 1.5, 0xFFD97742),
                        ore(Constant.id("moon_ilmenite_ore"), "block.galacticraft.moon_ilmenite_ore", -16, 44, 3.0, 0xFF60A5FA),
                        ore(Constant.id("lunar_sapphire_ore"), "block.galacticraft.lunar_sapphire_ore", 4, 36, 1.8, 0xFF3B82F6),
                        ore(Constant.id("olivine_basalt"), "block.galacticraft.olivine_basalt", -56, 20, 2.2, 0xFF84CC16)
                )));

        list.add(planetEntry(ENTRY_ATLAS_MARS, 2, 30, GCCelestialBodies.MARS.location(), Constant.id("desh_ore"), Optional.empty(), "manual.galacticraft.hint.lunar_deep_sky",
                "manual.galacticraft.atlas.mars.title", "manual.galacticraft.atlas.mars.hazards",
                List.of(
                        ore(Constant.id("mars_iron_ore"), "block.galacticraft.mars_iron_ore", 10, 72, 2.5, 0xFFD97757),
                        ore(Constant.id("desh_ore"), "block.galacticraft.desh_ore", -32, 36, 3.0, 0xFFE05A3F),
                        ore(Constant.id("mars_titanium_ore"), "block.galacticraft.mars_titanium_ore", -48, 12, 1.2, 0xFF93C5FD),
                        ore(Constant.id("mars_niobium_ore"), "block.galacticraft.mars_niobium_ore", -56, 8, 1.0, 0xFF60A5FA)
                )));

        list.add(planetEntry(ENTRY_ATLAS_ASTEROIDS, 3, 40, GCCelestialBodies.ASTEROID.location(), Constant.id("ilmenite_ore"), Optional.empty(), "manual.galacticraft.hint.lunar_deep_sky",
                "manual.galacticraft.atlas.asteroids.title", "manual.galacticraft.atlas.asteroids.hazards",
                List.of(
                        ore(Constant.id("dense_ice"), "block.galacticraft.dense_ice", 20, 110, 3.2, 0xFF7DD3FC),
                        ore(Constant.id("asteroid_iron_ore"), "block.galacticraft.asteroid_iron_ore", 10, 100, 3.5, 0xFFCBD5E1),
                        ore(Constant.id("ilmenite_ore"), "block.galacticraft.ilmenite_ore", 0, 96, 3.2, 0xFF38BDF8),
                        ore(Constant.id("asteroid_niobium_ore"), "block.galacticraft.asteroid_niobium_ore", 0, 80, 1.8, 0xFF818CF8)
                )));

        list.add(planetEntry(ENTRY_ATLAS_MERCURY, 4, 50, GCCelestialBodies.MERCURY.location(), Constant.id("mercury_sulfide_ore"), Optional.empty(), "manual.galacticraft.hint.lunar_deep_sky",
                "manual.galacticraft.atlas.mercury.title", "manual.galacticraft.atlas.mercury.hazards",
                List.of(
                        ore(Constant.id("mercury_hollow_deposit"), "block.galacticraft.mercury_hollow_deposit", 48, 96, 3.0, 0xFF38BDF8),
                        ore(Constant.id("mercury_native_iron_ore"), "block.galacticraft.mercury_native_iron_ore", -16, 60, 3.5, 0xFF94A3B8),
                        ore(Constant.id("mercury_graphite_ore"), "block.galacticraft.mercury_graphite_ore", -32, 32, 2.6, 0xFF475569),
                        ore(Constant.id("mercury_sulfide_ore"), "block.galacticraft.mercury_sulfide_ore", -56, 16, 2.4, 0xFFF59E0B)
                )));

        list.add(planetEntry(ENTRY_ATLAS_VENUS, 4, 60, GCCelestialBodies.VENUS.location(), Constant.id("galena_ore"), Optional.empty(), "manual.galacticraft.hint.lunar_deep_sky",
                "manual.galacticraft.atlas.venus.title", "manual.galacticraft.atlas.venus.hazards",
                List.of(
                        ore(Constant.id("venus_aluminum_ore"), "block.galacticraft.venus_aluminum_ore", 8, 64, 1.8, 0xFFD8E2EC),
                        ore(Constant.id("galena_ore"), "block.galacticraft.galena_ore", -24, 48, 3.2, 0xFF64748B),
                        ore(Constant.id("solar_ore"), "block.galacticraft.solar_ore", -48, 24, 2.8, 0xFFFACC15),
                        ore(Constant.id("venus_niobium_ore"), "block.galacticraft.venus_niobium_ore", -56, 12, 1.6, 0xFF60A5FA)
                )));

        list.add(planetEntry(ENTRY_ATLAS_JUPITER, 5, 70, GCCelestialBodies.JUPITER.location(), Constant.id("jupiter_palladium_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.jupiter.title", "manual.galacticraft.atlas.jupiter.hazards",
                List.of(
                        ore(Constant.id("jupiter_palladium_ore"), "block.galacticraft.jupiter_palladium_ore", -60, -20, 3.0, 0xFFFDE68A),
                        ore(Constant.id("jupiter_metallic_hydrogen_rock"), "block.galacticraft.jupiter_metallic_hydrogen_rock", -62, -20, 2.4, 0xFF38BDF8),
                        ore(Constant.id("jupiter_core_breccia"), "block.galacticraft.jupiter_core_breccia", -62, -20, 2.0, 0xFF60A5FA)
                )));

        list.add(planetEntry(ENTRY_ATLAS_SATURN, 5, 80, GCCelestialBodies.SATURN.location(), Constant.id("saturn_magnesium_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.saturn.title", "manual.galacticraft.atlas.saturn.hazards",
                List.of(
                        ore(Constant.id("saturn_magnesium_ore"), "block.galacticraft.saturn_magnesium_ore", -60, -20, 3.2, 0xFF86EFAC),
                        ore(Constant.id("saturn_helium_mantle_rock"), "block.galacticraft.saturn_helium_mantle_rock", -62, -20, 3.5, 0xFF22D3EE)
                )));

        list.add(planetEntry(ENTRY_ATLAS_URANUS, 6, 90, GCCelestialBodies.URANUS.location(), Constant.id("uranus_uranium_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.uranus.title", "manual.galacticraft.atlas.uranus.hazards",
                List.of(
                        ore(Constant.id("uranus_uranium_ore"), "block.galacticraft.uranus_uranium_ore", -60, -20, 3.2, 0xFF4ADE80),
                        ore(Constant.id("uranus_diamond_bearing_rock"), "block.galacticraft.uranus_diamond_bearing_rock", -62, -20, 2.5, 0xFF7FE8FF),
                        ore(Constant.id("uranus_superionic_mantle_rock"), "block.galacticraft.uranus_superionic_mantle_rock", -62, -20, 2.8, 0xFF67E8F9)
                )));

        list.add(planetEntry(ENTRY_ATLAS_NEPTUNE, 6, 100, GCCelestialBodies.NEPTUNE.location(), Constant.id("superionic_ice_crystal"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.neptune.title", "manual.galacticraft.atlas.neptune.hazards",
                List.of(
                        ore(Constant.id("neptune_abyssal_mantle_rock"), "block.galacticraft.neptune_abyssal_mantle_rock", -62, -20, 3.4, 0xFF38BDF8)
                )));

        // INNER & JOVIAN MOONS (6)
        list.add(planetEntry(ENTRY_ATLAS_PHOBOS, 2, 110, Constant.id("phobos"), Constant.id("meteoric_iron_block"), Optional.empty(), "manual.galacticraft.hint.lunar_deep_sky",
                "manual.galacticraft.atlas.phobos.title", "manual.galacticraft.atlas.phobos.hazards",
                List.of(
                        ore(Constant.id("meteoric_iron_block"), "block.galacticraft.meteoric_iron_block", -48, 72, 2.8, 0xFF94A3B8),
                        ore(Constant.id("asteroid_graphite_ore"), "block.galacticraft.asteroid_graphite_ore", -32, 64, 2.4, 0xFF475569)
                )));

        list.add(planetEntry(ENTRY_ATLAS_DEIMOS, 2, 120, Constant.id("deimos"), Constant.id("silicon_ore"), Optional.empty(), "manual.galacticraft.hint.lunar_deep_sky",
                "manual.galacticraft.atlas.deimos.title", "manual.galacticraft.atlas.deimos.hazards",
                List.of(
                        ore(Constant.id("silicon_ore"), "block.galacticraft.silicon_ore", -48, 64, 2.4, 0xFF7B8AA0),
                        ore(Constant.id("aluminum_ore"), "block.galacticraft.aluminum_ore", -32, 72, 2.2, 0xFFD8E2EC)
                )));

        list.add(planetEntry(ENTRY_ATLAS_IO, 4, 130, Constant.id("io"), Constant.id("compressed_palladium"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.io.title", "manual.galacticraft.atlas.io.hazards",
                List.of(
                        ore(Constant.id("jupiter_palladium_ore"), "block.galacticraft.jupiter_palladium_ore", -56, 36, 3.0, 0xFFFDE68A),
                        ore(Constant.id("mercury_sulfide_ore"), "block.galacticraft.mercury_sulfide_ore", -32, 80, 3.2, 0xFFFACC15),
                        ore(Constant.id("ilmenite_ore"), "block.galacticraft.ilmenite_ore", -48, 48, 2.2, 0xFF38BDF8)
                )));

        list.add(planetEntry(ENTRY_ATLAS_EUROPA, 4, 140, Constant.id("europa"), Constant.id("dense_ice"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.europa.title", "manual.galacticraft.atlas.europa.hazards",
                List.of(
                        ore(Constant.id("dense_ice"), "block.galacticraft.dense_ice", 24, 96, 3.8, 0xFF7DD3FC),
                        ore(Constant.id("niobium_ore"), "block.galacticraft.niobium_ore", -64, -28, 1.8, 0xFF60A5FA)
                )));

        list.add(planetEntry(ENTRY_ATLAS_GANYMEDE, 4, 150, Constant.id("ganymede"), Constant.id("niobium_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.ganymede.title", "manual.galacticraft.atlas.ganymede.hazards",
                List.of(
                        ore(Constant.id("niobium_ore"), "block.galacticraft.niobium_ore", -56, 64, 2.6, 0xFF60A5FA),
                        ore(Constant.id("ilmenite_ore"), "block.galacticraft.ilmenite_ore", -48, 48, 2.2, 0xFF38BDF8),
                        ore(Constant.id("jupiter_palladium_ore"), "block.galacticraft.jupiter_palladium_ore", -56, 20, 2.0, 0xFFFDE68A)
                )));

        list.add(planetEntry(ENTRY_ATLAS_CALLISTO, 4, 160, Constant.id("callisto"), Constant.id("dense_ice"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.callisto.title", "manual.galacticraft.atlas.callisto.hazards",
                List.of(
                        ore(Constant.id("dense_ice"), "block.galacticraft.dense_ice", -24, 88, 3.2, 0xFF7DD3FC),
                        ore(Constant.id("aluminum_ore"), "block.galacticraft.aluminum_ore", -32, 72, 2.5, 0xFFD8E2EC),
                        ore(Constant.id("niobium_ore"), "block.galacticraft.niobium_ore", -56, 48, 2.0, 0xFF60A5FA)
                )));

        // OUTER SYSTEM MOONS (5): TITAN, ENCELADUS, TITANIA, OBERON, TRITON
        list.add(planetEntry(ENTRY_ATLAS_TITAN, 5, 170, GCCelestialBodies.TITAN.location(), Constant.id("titan_magnesium_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.titan.title", "manual.galacticraft.atlas.titan.hazards",
                List.of(
                        ore(Constant.id("titan_magnesium_ore"), "block.galacticraft.titan_magnesium_ore", -64, 64, 3.0, 0xFF86EFAC),
                        ore(Constant.id("titan_iron_ore"), "block.galacticraft.titan_iron_ore", -64, 72, 2.6, 0xFFD97757),
                        ore(Constant.id("titan_silicon_ore"), "block.galacticraft.titan_silicon_ore", -64, 64, 2.2, 0xFF7B8AA0),
                        ore(Constant.id("dense_ice"), "block.galacticraft.dense_ice", -64, 80, 2.4, 0xFF7DD3FC)
                )));

        list.add(planetEntry(ENTRY_ATLAS_ENCELADUS, 5, 180, GCCelestialBodies.ENCELADUS.location(), Constant.id("enceladus_tiger_stripe_ice"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.enceladus.title", "manual.galacticraft.atlas.enceladus.hazards",
                List.of(
                        ore(Constant.id("dense_ice"), "block.galacticraft.dense_ice", 22, 92, 3.6, 0xFF7DD3FC),
                        ore(Constant.id("enceladus_magnesium_ore"), "block.galacticraft.enceladus_magnesium_ore", 22, 84, 2.8, 0xFF86EFAC),
                        ore(Constant.id("enceladus_niobium_ore"), "block.galacticraft.enceladus_niobium_ore", 22, 80, 2.2, 0xFF60A5FA)
                )));

        list.add(planetEntry(ENTRY_ATLAS_TITANIA, 6, 190, GCCelestialBodies.TITANIA.location(), Constant.id("titania_lonsdaleite_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.titania.title", "manual.galacticraft.atlas.titania.hazards",
                List.of(
                        ore(Constant.id("titania_uranium_ore"), "block.galacticraft.titania_uranium_ore", -64, 56, 2.8, 0xFF4ADE80),
                        ore(Constant.id("titania_lonsdaleite_ore"), "block.galacticraft.titania_lonsdaleite_ore", -64, 36, 2.4, 0xFF7FE8FF),
                        ore(Constant.id("titania_titanium_ore"), "block.galacticraft.titania_titanium_ore", -64, 68, 2.2, 0xFF93C5FD)
                )));

        list.add(planetEntry(ENTRY_ATLAS_OBERON, 6, 200, GCCelestialBodies.OBERON.location(), Constant.id("oberon_uranium_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.oberon.title", "manual.galacticraft.atlas.oberon.hazards",
                List.of(
                        ore(Constant.id("oberon_uranium_ore"), "block.galacticraft.oberon_uranium_ore", -64, 56, 3.0, 0xFF4ADE80),
                        ore(Constant.id("oberon_niobium_ore"), "block.galacticraft.oberon_niobium_ore", -64, 72, 2.6, 0xFF60A5FA),
                        ore(Constant.id("dense_ice"), "block.galacticraft.dense_ice", -64, 80, 2.0, 0xFF7DD3FC)
                )));

        list.add(planetEntry(ENTRY_ATLAS_TRITON, 6, 210, GCCelestialBodies.TRITON.location(), Constant.id("triton_superionic_ore"), Optional.empty(), "manual.galacticraft.hint.outer_ephemeris",
                "manual.galacticraft.atlas.triton.title", "manual.galacticraft.atlas.triton.hazards",
                List.of(
                        ore(Constant.id("triton_superionic_ore"), "block.galacticraft.triton_superionic_ore", -64, 48, 3.2, 0xFF38BDF8),
                        ore(Constant.id("triton_xenon_clathrate_ore"), "block.galacticraft.triton_xenon_clathrate_ore", -64, 72, 3.0, 0xFFA78BFA),
                        ore(Constant.id("dense_ice"), "block.galacticraft.dense_ice", -64, 88, 2.6, 0xFF7DD3FC)
                )));

        // SPECIALIZED FIELD GUIDES: ASTEROID TAXONOMY & GAS GIANT AEROSTATIC ENGINEERING
        list.add(new ManualEntry(
                ENTRY_GUIDE_ASTEROID_TAXONOMY,
                ManualTab.MISSION, 3, 50,
                "manual.galacticraft.entry.asteroid_taxonomy.title",
                Constant.id("ilmenite_ore"),
                Optional.empty(),
                "manual.galacticraft.hint.lunar_deep_sky",
                List.of(Constant.id("asteroid_rock_block_2"), Constant.id("asteroid_rock_block_1"), Constant.id("meteoric_iron_block"), Constant.id("ilmenite_ore"), Constant.id("dense_ice")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.asteroid_taxonomy.h1",
                                "manual.galacticraft.entry.asteroid_taxonomy.body1",
                                "info",
                                "manual.galacticraft.entry.asteroid_taxonomy.tip1",
                                List.of(Constant.id("asteroid_graphite_ore"), Constant.id("asteroid_iron_ore"), Constant.id("ilmenite_ore"), Constant.id("asteroid_niobium_ore")),
                                List.of(ENTRY_ATLAS_ASTEROIDS)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_GUIDE_AEROSTATIC_GIANTS,
                ManualTab.MISSION, 5, 60,
                "manual.galacticraft.entry.aerostatic_giants.title",
                Constant.id("chemistry_core"),
                Optional.empty(),
                "manual.galacticraft.hint.outer_ephemeris",
                List.of(Constant.id("chemistry_core"), Constant.id("shield_controller"), Constant.id("hyperbaric_hazard_chestplate"), Constant.id("mk4_deep_space_chestplate"), Constant.id("helium3_cell")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.aerostatic_giants.h1",
                                "manual.galacticraft.entry.aerostatic_giants.body1",
                                "warn",
                                "manual.galacticraft.entry.aerostatic_giants.warn1",
                                List.of(Constant.id("chemistry_core"), Constant.id("shield_controller"), Constant.id("jupiter_metallic_hydrogen_rock"), Constant.id("saturn_helium_mantle_rock")),
                                List.of(ENTRY_ATLAS_JUPITER, ENTRY_ATLAS_SATURN, ENTRY_ATLAS_URANUS, ENTRY_ATLAS_NEPTUNE, ENTRY_ATLAS_TITAN)
                        )
                )
        ));

        // =====================================================================
        // TAB 5: LABORATORY LOG BY LOCATION
        // =====================================================================
        list.add(new ManualEntry(
                ENTRY_LAB_IN_SITU_GUIDE,
                ManualTab.LAB_LOG, 1, 10,
                "manual.galacticraft.entry.in_situ_labs.title",
                Constant.id("geological_analyzer"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("research_workbench"), Constant.id("observatory_telescope"), Constant.id("geological_analyzer"), Constant.id("environmental_test_chamber"), Constant.id("zero_g_research_chamber"), Constant.id("research_data_link")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.in_situ_labs.h1",
                                "manual.galacticraft.entry.in_situ_labs.body1",
                                "info",
                                "manual.galacticraft.entry.in_situ_labs.info1",
                                List.of(Constant.id("research_workbench"), Constant.id("observatory_telescope"), Constant.id("geological_analyzer"), Constant.id("environmental_test_chamber"), Constant.id("zero_g_research_chamber")),
                                List.of(ENTRY_LAB_TELEMETRY_PROBES)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_LAB_TELEMETRY_PROBES,
                ManualTab.LAB_LOG, 2, 20,
                "manual.galacticraft.entry.flight_telemetry.title",
                Constant.id("recorded_data_drive"),
                Optional.of(ResearchCatalog.ERA1_ROCKETRY),
                "manual.galacticraft.hint.era1_rocketry",
                List.of(Constant.id("blank_data_drive"), Constant.id("recorded_data_drive"), Constant.id("telemetry_analyzer"), Constant.id("orbital_survey_map")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.flight_telemetry.h1",
                                "manual.galacticraft.entry.flight_telemetry.body1",
                                "tip",
                                "manual.galacticraft.entry.flight_telemetry.tip1",
                                List.of(Constant.id("blank_data_drive"), Constant.id("recorded_data_drive"), Constant.id("telemetry_analyzer"), Constant.id("orbital_survey_map")),
                                List.of(ENTRY_ATLAS_MARS, ENTRY_ATLAS_VENUS)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_VEHICLES_ASSEMBLY,
                ManualTab.MACHINES, 1, 90,
                "manual.galacticraft.entry.vehicles_assembly.title",
                Constant.id("chassis_bench"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(
                        Constant.id("chassis_bench"),
                        Constant.id("electric_motor_bench"),
                        Constant.id("wheel_locomotion_bench"),
                        Constant.id("vehicle_accessories_bench"),
                        Constant.id("vehicle_part_fabricator"),
                        Constant.id("vehicle_wrench"),
                        Constant.id("scout_rover_chassis"),
                        Constant.id("utility_buggy_chassis"),
                        Constant.id("heavy_hauler_chassis")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.vehicles_assembly.h1",
                                "manual.galacticraft.entry.vehicles_assembly.body1",
                                "tip",
                                "manual.galacticraft.entry.vehicles_assembly.tip1",
                                List.of(
                                        Constant.id("chassis_bench"),
                                        Constant.id("electric_motor_bench"),
                                        Constant.id("wheel_locomotion_bench"),
                                        Constant.id("vehicle_accessories_bench"),
                                        Constant.id("vehicle_wrench")
                                ),
                                List.of(ENTRY_VEHICLES_CRATES, ENTRY_VEHICLES_AERODYNAMICS, ENTRY_VEHICLES_AI_CORE)
                        ),
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.vehicles_assembly.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("chassis_bench"),
                                                "manual.galacticraft.flow.vehicle.s1",
                                                "manual.galacticraft.flow.vehicle.d1",
                                                0xFF38BDF8
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("standard_wheel_set"),
                                                "manual.galacticraft.flow.vehicle.s2",
                                                "manual.galacticraft.flow.vehicle.d2",
                                                0xFFF59E0B
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("battery_bank"),
                                                "manual.galacticraft.flow.vehicle.s3",
                                                "manual.galacticraft.flow.vehicle.d3",
                                                0xFF10B981
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("gauge_speedometer"),
                                                "manual.galacticraft.flow.vehicle.s4",
                                                "manual.galacticraft.flow.vehicle.d4",
                                                0xFFA855F7
                                        )
                                ),
                                "manual.galacticraft.entry.vehicles_assembly.flow_cap"
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.vehicles_assembly.craft_bench",
                                Constant.id("chassis_bench"),
                                "manual.galacticraft.entry.vehicles_assembly.craft_bench_cap"
                        ),
                        new ManualPage.CraftingPage(
                                "manual.galacticraft.entry.vehicles_assembly.craft_wrench",
                                Constant.id("vehicle_wrench"),
                                "manual.galacticraft.entry.vehicles_assembly.craft_wrench_cap"
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_VEHICLES_CRATES,
                ManualTab.MISSION, 1, 50,
                "manual.galacticraft.entry.vehicles_crates.title",
                Constant.id("vehicle_crate"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(
                        Constant.id("vehicle_crate"),
                        Constant.id("vehicle_wrench"),
                        Constant.id("scout_rover_chassis"),
                        Constant.id("light_helicopter_chassis"),
                        Constant.id("cargo_airplane_chassis")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.vehicles_crates.h1",
                                "manual.galacticraft.entry.vehicles_crates.body1",
                                "info",
                                "manual.galacticraft.entry.vehicles_crates.info1",
                                List.of(
                                        Constant.id("vehicle_wrench"),
                                        Constant.id("vehicle_crate"),
                                        Constant.id("scout_rover_chassis"),
                                        Constant.id("utility_buggy_chassis"),
                                        Constant.id("heavy_hauler_chassis")
                                ),
                                List.of(ENTRY_VEHICLES_ASSEMBLY, ENTRY_LAUNCH_CHECKLIST_MOON, ENTRY_LAUNCH_CHECKLIST_MARS)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_VEHICLES_AERODYNAMICS,
                ManualTab.MATERIALS, 2, 50,
                "manual.galacticraft.entry.vehicles_aero.title",
                Constant.id("high_aspect_mars_wing"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(
                        Constant.id("micro_drone_chassis"),
                        Constant.id("light_helicopter_chassis"),
                        Constant.id("heavy_vtol_chassis"),
                        Constant.id("light_airplane_chassis"),
                        Constant.id("cargo_airplane_chassis"),
                        Constant.id("coaxial_mars_rotor"),
                        Constant.id("heavy_lift_rotor"),
                        Constant.id("vtol_thruster"),
                        Constant.id("standard_airplane_wing"),
                        Constant.id("high_aspect_mars_wing"),
                        Constant.id("heavy_cargo_wing"),
                        Constant.id("electric_propeller"),
                        Constant.id("high_speed_ducted_fan"),
                        Constant.id("retractable_landing_gear"),
                        Constant.id("drone_remote_controller")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.vehicles_aero.h1",
                                "manual.galacticraft.entry.vehicles_aero.body1",
                                "warn",
                                "manual.galacticraft.entry.vehicles_aero.warn1",
                                List.of(
                                        Constant.id("coaxial_mars_rotor"),
                                        Constant.id("vtol_thruster"),
                                        Constant.id("high_aspect_mars_wing"),
                                        Constant.id("electric_propeller"),
                                        Constant.id("retractable_landing_gear")
                                ),
                                List.of(ENTRY_VEHICLES_ASSEMBLY, ENTRY_ATLAS_MOON, ENTRY_ATLAS_MARS, ENTRY_ATLAS_TITAN)
                        ),
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.vehicles_aero.h2",
                                "manual.galacticraft.entry.vehicles_aero.body2",
                                "tip",
                                "manual.galacticraft.entry.vehicles_aero.tip2",
                                List.of(
                                        Constant.id("light_airplane_chassis"),
                                        Constant.id("cargo_airplane_chassis"),
                                        Constant.id("drone_remote_controller")
                                ),
                                List.of(ENTRY_VEHICLES_AI_CORE)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_VEHICLES_AI_CORE,
                ManualTab.LAB_LOG, 2, 30,
                "manual.galacticraft.entry.vehicles_ai.title",
                Constant.id("ai_core_module"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(
                        Constant.id("ai_core_module"),
                        Constant.id("camera_mast_360"),
                        Constant.id("geological_drill_arm"),
                        Constant.id("cargo_rack_bay"),
                        Constant.id("heavy_cargo_container"),
                        Constant.id("crew_bench_seat")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.vehicles_ai.h1",
                                "manual.galacticraft.entry.vehicles_ai.body1",
                                "tip",
                                "manual.galacticraft.entry.vehicles_ai.tip1",
                                List.of(
                                        Constant.id("ai_core_module"),
                                        Constant.id("geological_drill_arm"),
                                        Constant.id("camera_mast_360"),
                                        Constant.id("heavy_cargo_container")
                                ),
                                List.of(ENTRY_VEHICLES_ASSEMBLY, ENTRY_VEHICLES_AERODYNAMICS, ENTRY_LAB_TELEMETRY_PROBES)
                        ),
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.vehicles_ai.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("ai_core_module"),
                                                "manual.galacticraft.flow.ai.s1",
                                                "manual.galacticraft.flow.ai.d1",
                                                0xFF38BDF8
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("geological_drill_arm"),
                                                "manual.galacticraft.flow.ai.s2",
                                                "manual.galacticraft.flow.ai.d2",
                                                0xFF10B981
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("cargo_rack_bay"),
                                                "manual.galacticraft.flow.ai.s3",
                                                "manual.galacticraft.flow.ai.d3",
                                                0xFFF59E0B
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("battery_bank"),
                                                "manual.galacticraft.flow.ai.s4",
                                                "manual.galacticraft.flow.ai.d4",
                                                0xFFEC4899
                                        )
                                ),
                                "manual.galacticraft.entry.vehicles_ai.flow_cap"
                        )
                )
        ));

        // =====================================================================
        // AUTOMATED INTERPLANETARY LAUNCH & CARGO LOGISTICS
        // =====================================================================
        list.add(new ManualEntry(
                ENTRY_AUTOMATED_LAUNCH_LOGISTICS,
                ManualTab.MACHINES, 2, 95,
                "manual.galacticraft.entry.launch_logistics.title",
                Constant.id("launch_controller"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(
                        Constant.id("launch_controller"),
                        Constant.id("landing_pad_terminal"),
                        Constant.id("cargo_loader"),
                        Constant.id("cargo_unloader"),
                        Constant.id("fuel_loader"),
                        Constant.id("hangar_terminal")
                ),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.launch_logistics.h1",
                                "manual.galacticraft.entry.launch_logistics.body1",
                                "tip",
                                "manual.galacticraft.entry.launch_logistics.tip1",
                                List.of(
                                        Constant.id("launch_controller"),
                                        Constant.id("cargo_loader"),
                                        Constant.id("cargo_unloader"),
                                        Constant.id("frequency_module")
                                ),
                                List.of(ENTRY_MULTIBLOCK_LAUNCH_PAD, ENTRY_VEHICLES_CRATES)
                        ),
                        new ManualPage.FlowchartPage(
                                "manual.galacticraft.entry.launch_logistics.flow_title",
                                List.of(
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("cargo_loader"),
                                                "manual.galacticraft.flow.launch.s1",
                                                "manual.galacticraft.flow.launch.d1",
                                                0xFF38BDF8
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("launch_controller"),
                                                "manual.galacticraft.flow.launch.s2",
                                                "manual.galacticraft.flow.launch.d2",
                                                0xFFF59E0B
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("hangar_terminal"),
                                                "manual.galacticraft.flow.launch.s3",
                                                "manual.galacticraft.flow.launch.d3",
                                                0xFF10B981
                                        ),
                                        new ManualPage.FlowchartPage.FlowStep(
                                                Constant.id("cargo_unloader"),
                                                "manual.galacticraft.flow.launch.s4",
                                                "manual.galacticraft.flow.launch.d4",
                                                0xFFA855F7
                                        )
                                ),
                                "manual.galacticraft.entry.launch_logistics.flow_cap"
                        )
                )
        ));

        // =====================================================================
        // TAB 6: GLOBAL INDEX & EMI/REI/JEI BRIDGE
        // =====================================================================
        list.add(new ManualEntry(
                ENTRY_INDEX_GUIDE,
                ManualTab.INDEX, 1, 10,
                "manual.galacticraft.entry.recipe_index.title",
                Constant.id("aerospace_rd_terminal"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("aerospace_manual"), Constant.id("aerospace_rd_terminal")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.recipe_index.h1",
                                "manual.galacticraft.entry.recipe_index.body1",
                                "tip",
                                "manual.galacticraft.entry.recipe_index.tip1",
                                List.of(Constant.id("compressor"), Constant.id("circuit_fabricator"), Constant.id("rocket_workbench"), Constant.id("telemetry_analyzer")),
                                List.of(ENTRY_MISSION_OVERVIEW, ENTRY_MATERIALS_SIMULATOR, ENTRY_MULTIBLOCK_LAUNCH_PAD)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_PLANETARY_DISASTERS,
                ManualTab.MISSION,
                2,
                35,
                "manual.galacticraft.entry.planetary_disasters.title",
                Constant.id("meteor_deflector"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("meteor_deflector"), Constant.id("em_shielding_upgrade"), Constant.id("telemetry_analyzer")),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.planetary_disasters.h1",
                                "manual.galacticraft.entry.planetary_disasters.body1",
                                "warning",
                                "manual.galacticraft.entry.planetary_disasters.tip1",
                                List.of(Constant.id("meteor_deflector"), Constant.id("em_shielding_upgrade"), Constant.id("bulkhead_door"), Constant.id("telemetry_analyzer")),
                                List.of(ENTRY_PLANETARY_HAZARDS, ENTRY_MACHINE_METEOR_DEFLECTOR)
                        )
                )
        ));

        list.add(new ManualEntry(
                ENTRY_MACHINE_METEOR_DEFLECTOR,
                ManualTab.MACHINES,
                2,
                85,
                "manual.galacticraft.entry.meteor_deflector.title",
                Constant.id("meteor_deflector"),
                Optional.empty(),
                "manual.galacticraft.hint.default",
                List.of(Constant.id("meteor_deflector"), Constant.id("em_shielding_upgrade"), Constant.id(Constant.Block.STRONG_VACUUM_GLASS)),
                List.of(
                        new ManualPage.TextPage(
                                "manual.galacticraft.entry.meteor_deflector.h1",
                                "manual.galacticraft.entry.meteor_deflector.body1",
                                "tip",
                                "manual.galacticraft.entry.meteor_deflector.tip1",
                                List.of(Constant.id("meteor_deflector"), Constant.id("em_shielding_upgrade"), Constant.id(Constant.Block.STRONG_VACUUM_GLASS)),
                                List.of(ENTRY_PLANETARY_DISASTERS, ENTRY_MULTIBLOCK_AIRLOCK)
                        )
                )
        ));

        return Collections.unmodifiableList(list);
    }

    private static ManualEntry planetEntry(
            ResourceLocation id,
            int era,
            int order,
            ResourceLocation bodyId,
            ResourceLocation iconItem,
            Optional<ResourceLocation> requiredResearch,
            String lockHintKey,
            String titleKey,
            String hazardsKey,
            List<ManualPage.PlanetStratigraphyPage.OreBand> ores
    ) {
        List<ResourceLocation> related = new ArrayList<>();
        related.add(iconItem);
        for (ManualPage.PlanetStratigraphyPage.OreBand ore : ores) {
            if (!related.contains(ore.oreItem())) {
                related.add(ore.oreItem());
            }
        }
        return new ManualEntry(
                id,
                ManualTab.ATLAS,
                era,
                order,
                titleKey,
                iconItem,
                requiredResearch,
                lockHintKey,
                List.copyOf(related),
                List.of(new ManualPage.PlanetStratigraphyPage(titleKey, bodyId, ores, hazardsKey))
        );
    }

    private static ManualPage.PlanetStratigraphyPage.OreBand ore(
            ResourceLocation item, String labelKey, int minY, int maxY, double rarity, int color
    ) {
        return new ManualPage.PlanetStratigraphyPage.OreBand(item, labelKey, minY, maxY, rarity, color);
    }

    private static Map<String, ResourceLocation> orderedPalette(Object... pairs) {
        Map<String, ResourceLocation> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put((String) pairs[i], (ResourceLocation) pairs[i + 1]);
        }
        return map;
    }
}
