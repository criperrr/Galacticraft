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

package dev.galacticraft.mod.util;

public interface Translations {

    interface Advancements {
        String ROOT = "advancement.galacticraft.root";
        String COAL_GENERATOR = "advancement.galacticraft.coal_generator";
        String CIRCUIT_FABRICATOR = "advancement.galacticraft.circuit_fabricator";
        String BASIC_WAFER = "advancement.galacticraft.basic_wafer";
        String ADVANCED_WAFER = "advancement.galacticraft.advanced_wafer";
        String BASIC_SOLAR_PANEL = "advancement.galacticraft.basic_solar_panel";
        String ADVANCED_SOLAR_PANEL = "advancement.galacticraft.advanced_solar_panel";
        String COMPRESSOR = "advancement.galacticraft.compressor";
        String ELECTRIC_COMPRESSOR = "advancement.galacticraft.electric_compressor";
        String OIL = "advancement.galacticraft.oil";
        String REFINERY = "advancement.galacticraft.refinery";
        String FUEL = "advancement.galacticraft.fuel";
        String OXYGEN_COLLECTOR = "advancement.galacticraft.oxygen_collector";
        String OXYGEN_COMPRESSOR = "advancement.galacticraft.oxygen_compressor";
        String FILL_TANK = "advancement.galacticraft.fill_tank";
        String FILL_ALL_TANKS = "advancement.galacticraft.fill_all_tanks";
        String OXYGEN_GEAR = "advancement.galacticraft.oxygen_gear";
        String ROCKET_WORKBENCH = "advancement.galacticraft.rocket_workbench";
        String ROCKET = "advancement.galacticraft.rocket";
        String FUEL_LOADER = "advancement.galacticraft.fuel_loader";
        String LEAVE_ROCKET_DURING_COUNTDOWN = "advancement.galacticraft.leave_rocket_during_countdown";
        String LAUNCH_ROCKET = "advancement.galacticraft.launch_rocket";
        String MOON = "advancement.galacticraft.moon";
        String PARROT_LANDING = "advancement.galacticraft.parrot_landing";
        String EAT_MOON_CHEESE_CURD = "advancement.galacticraft.eat_moon_cheese_curd";
        String CHEESE_AND_CRACKERS = "advancement.galacticraft.cheese_and_crackers";
        String CHEESE_TAX = "advancement.galacticraft.cheese_tax";
        String THROW_METEOR_CHUNK = "advancement.galacticraft.throw_meteor_chunk";
        String SPACE_STATION = "advancement.galacticraft.space_station";
        String BUGGY_SCHEMATIC = "advancement.galacticraft.buggy_schematic";
        String BUGGY = "advancement.galacticraft.buggy";
    }

    interface ItemGroup {
        String ITEMS = "itemGroup.galacticraft.items";
        String BLOCKS = "itemGroup.galacticraft.blocks";
        String MACHINES = "itemGroup.galacticraft.machines";
        String CANNED_FOOD = "itemGroup.galacticraft.canned_food";
    }

    interface RecipeCategory {
        String PREFIX = "category.recipe_viewer.";
        String CIRCUIT_FABRICATOR = PREFIX + "fabrication";
        String COMPRESSOR = PREFIX + "compressing";
        String ELECTRIC_COMPRESSOR = PREFIX + "compressing.electric";
        String ELECTRIC_FURNACE = PREFIX + "smelting.electric";
        String ELECTRIC_ARC_FURNACE = PREFIX + "blasting.electric";
        String CANNING = PREFIX + "canning";
        String ROCKET_WORKBENCH = PREFIX + "rocket";
        String METALLURGIC_INFUSING = PREFIX + "metallurgic_infusing";
        String CHEMICAL_LEACHING = PREFIX + "chemical_leaching";
        String COMPOSITE_AUTOCLAVE = PREFIX + "composite_autoclave";
        String ELECTROLYTIC = PREFIX + "electrolytic";
        String SABATIER = PREFIX + "sabatier";
        String CENTRIFUGE = PREFIX + "centrifuge";
        String THERMAL_DESORPTION = PREFIX + "thermal_desorption";
        String FUSION_REACTOR = PREFIX + "fusion_reactor";
        String FUSION_CELL_SYNTHESIS = PREFIX + "fusion_cell_synthesis";
        String GAS_PRESSURIZATION = PREFIX + "gas_pressurization";
        String REFINING = PREFIX + "refining";
        String WATER_PURIFICATION = PREFIX + "water_purification";
        String ATMOSPHERIC_FRACTIONATION = PREFIX + "atmospheric_fractionation";
        String PART_ASSEMBLER = PREFIX + "part_assembler";
        String TELEMETRY_ANALYSIS = PREFIX + "telemetry_analysis";
        String VEHICLE_FABRICATOR = PREFIX + "vehicle_fabricator";
        String MULTIBLOCK_ASSEMBLY = PREFIX + "multiblock_assembly";
        String ALLOY_SMELTING = PREFIX + "alloy_smelting";
        String AERO_REFURBISHMENT = PREFIX + "aero_refurbishment";
        String ZERO_G_RESEARCH = PREFIX + "zero_g_research";

        String REI_TIME = "category.rei.campfire.time";
        String REI_TIME_AND_XP = "category.rei.cooking.time&xp";
        String JEI_TIME = "gui.jei.category.smelting.time.seconds";
        String JEI_XP = "gui.jei.category.smelting.experience";
        String EMI_TIME = "emi.cooking.time";
        String EMI_XP = "emi.cooking.experience";
        String ELECTRIC_ARC_FURNACE_BONUS_CHANCE = ELECTRIC_ARC_FURNACE + ".bonus_chance";
    }

    interface Waila {
        String OXYGEN_TANK_LABEL = "tooltip.galacticraft.waila_oxygen_tank";
        String PLUGIN_GALACTICRAFT = "config.waila.plugin_galacticraft";
        String SHOW_OXYGEN_LEVEL = "config.waila.plugin_galacticraft.oxygen_level.enabled";
    }

    interface BannerPattern {
        String ROCKET = "block.galacticraft.banner.rocket";
        String ROCKET_INVERTED = "block.galacticraft.banner.rocket_inverted";
        String ROCKET_SINISTER = "block.galacticraft.banner.rocket_sinister";
        String ROCKET_SINISTER_INVERTED = "block.galacticraft.banner.rocket_sinister_inverted";

        String CREEPER_SIDEWAYS = "block.galacticraft.banner.creeper_sideways";
        String FLOW_SIDEWAYS = "block.galacticraft.banner.flow_sideways";
        String FLOWER_SIDEWAYS = "block.galacticraft.banner.flower_sideways";
        String GLOBE_SIDEWAYS = "block.galacticraft.banner.globe_sideways";
        String GUSTER_SIDEWAYS = "block.galacticraft.banner.guster_sideways";
        String MOJANG_SIDEWAYS = "block.galacticraft.banner.mojang_sideways";
        String PIGLIN_SIDEWAYS = "block.galacticraft.banner.piglin_sideways";
        String SKULL_SIDEWAYS = "block.galacticraft.banner.skull_sideways";
    }

    interface JukeboxSong {
        String LEGACY_MARS = "jukebox_song.galacticraft.legacy_mars";
        String LEGACY_MIMAS = "jukebox_song.galacticraft.legacy_mimas";
        String LEGACY_ORBIT = "jukebox_song.galacticraft.legacy_orbit";
        String LEGACY_SPACERACE = "jukebox_song.galacticraft.legacy_spacerace";
    }

    interface Chat {
        String BED_FAIL = "chat.galacticraft.bed_fail";
        String CHAMBER_HOT = "chat.galacticraft.chamber_hot";
        String CHAMBER_OBSTRUCTED = "chat.galacticraft.chamber_obstructed";
        String CHAMBER_OCCUPIED = "chat.galacticraft.chamber_occupied";
        String CHAMBER_TOO_FAR_AWAY = "chat.galacticraft.chamber_too_far_away";
        String ROCKET_WARNING = "chat.galacticraft.rocket.warning";
        String CANNOT_EAT_IN_NO_ATMOSPHERE = "chat.galacticraft.cannot_eat_in_no_atmosphere";
        String CANNOT_EAT_WITH_MASK = "chat.galacticraft.cannot_eat_with_mask";
        String CANNOT_FEED_IN_NO_ATMOSPHERE = "chat.galacticraft.cannot_feed_in_no_atmosphere";
        String CANNOT_FEED_WITH_MASK = "chat.galacticraft.cannot_feed_with_mask";
    }

    interface Subtitles {
        String AIRLOCK_CLOSE = "subtitles.galacticraft.machine.airlock.close";
        String AIRLOCK_OPEN = "subtitles.galacticraft.machine.airlock.open";
        String AMBIENT_SCARYSCAPE = "subtitles.galacticraft.ambient.scaryscape";
        String AMBIENT_SINGLE_DRIP = "subtitles.galacticraft.ambient.single_drip";
        String ASTROMINER = "subtitles.galacticraft.entity.astrominer";
        String CHEST_UNLOCK = "subtitles.galacticraft.player.chest.unlock";
        String CIRCUIT_SCRITCH = "subtitles.galacticraft.machine.circuit.scritch";
        String MACHINE_BUZZ = "subtitles.galacticraft.machine.buzz";
        String MACHINE_WHIR = "subtitles.galacticraft.machine.whir";
        String METEOR_THROW = "subtitles.galacticraft.entity.meteor_chunk.throw";
        String OXYGEN_FAN = "subtitles.galacticraft.machine.oxygen.fan";
        String PARACHUTE = "subtitles.galacticraft.player.parachute";
        String ROCKET_IGNITE = "subtitles.galacticraft.entity.rocket.ignite";
        String SLIMELING_DEATH = "subtitles.galacticraft.entity.slimeling.death";
    }

    interface RegistryDebug {
        String DUMP = "commands.galacticraft.debug.registry.dump";
        String ID = "commands.galacticraft.debug.registry.id";
    }

    interface SetOxygen {
        String SUCCESS_SINGLE = "commands.galacticraft.oxygen.set.single";
        String SUCCESS_MULTIPLE = "commands.galacticraft.oxygen.set.multiple";
        String OXYGEN_EXISTS = "commands.galacticraft.oxygen.get.single.oxygen";
        String NO_OXYGEN_EXISTS = "commands.galacticraft.oxygen.get.single.no_oxygen";
        String FULL_OXYGEN = "commands.galacticraft.oxygen.get.area.full";
        String PARTIAL_OXYGEN = "commands.galacticraft.oxygen.get.area.partial";
        String EMPTY_OXYGEN = "commands.galacticraft.oxygen.get.area.none";
    }

    interface DimensionTp {
        String SUCCESS_MULTIPLE = "commands.galacticraft.dimensiontp.success.multiple";
        String SUCCESS_SINGLE = "commands.galacticraft.dimensiontp.success.single";
        String INVALID_PACKET = "disconnect.galacticraft.dimensiontp.invalidPacket";
    }

    interface GcHouston {
        String IN_OTHER_DIMENSION = "commands.galacticraft.gchouston.cannot_detect_signal";
        String CONFIRMATION = "commands.galacticraft.gchouston.confirm";
        String IN_OVERWORLD = "commands.galacticraft.gchouston.on_earth_already";
        String SUCCESS = "commands.galacticraft.gchouston.success";
    }

    interface Config {
        String TITLE = "config.galacticraft.title";
        String RESET = "config.galacticraft.reset";

        String CLIENT = "config.galacticraft.client";
        String SQUARE_CANNED_FOOD = "config.galacticraft.client.square_canned_food";
        String FLUID_CANISTER_CAPACITY = "config.galacticraft.misc.fluid_canister_capacity";
        String SKYBOX = "config.galacticraft.client.skybox";
        String PLAYER = "config.galacticraft.player";

        String COMMANDS = "config.galacticraft.commands";
        String ENABLE_GC_HOUSTON = "config.galacticraft.commands.enable_gc_houston";

        String MISC = "config.galacticraft.misc";
        String CREATIVE = "config.galacticraft.misc.creative";
        String ENABLE_CREATIVE_GEARINV = "config.galacticraft.misc.creative.enable_gearinv";

        String DEBUG = "config.galacticraft.debug";
        String DEBUG_LOGGING = "config.galacticraft.debug.logging";
        String HIDE_ALPHA_WARNING = "config.galacticraft.debug.hide_alpha_warning";

        String ENERGY = "config.galacticraft.energy";

        String WIRES = "config.galacticraft.energy.wires";
        String WIRE_ENERGY_TRANSFER_LIMIT = "config.galacticraft.energy.wires.transfer_limit";
        String HEAVY_WIRE_ENERGY_TRANSFER_LIMIT = "config.galacticraft.energy.wires.heavy_transfer_limit";

        String MACHINES = "config.galacticraft.energy.machines";
        String ENERGY_STORAGE_SIZE = "config.galacticraft.energy.machines.energy_storage_size";
        String ENERGY_STORAGE_MODULE_STORAGE_SIZE = "config.galacticraft.energy.machines.energy_storage_module_storage_size";
        String COAL_GENERATOR_ENERGY_PRODUCTION_RATE = "config.galacticraft.energy.machines.coal_generator_energy_production_rate";
        String SOLAR_PANEL_ENERGY_PRODUCTION_RATE = "config.galacticraft.energy.machines.solar_panel_energy_production_rate";
        String CIRCUIT_FABRICATOR_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.circuit_fabricator_energy_consumption_rate";
        String ELECTRIC_COMPRESSOR_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.electric_compressor_energy_consumption_rate";
        String ELECTRIC_FURNACE_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.electric_furnace_energy_consumption_rate";
        String ELECTRIC_ARC_FURNACE_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.electric_arc_furnace_energy_consumption_rate";
        String ELECTRIC_ARC_FURNACE_BONUS_CHANCE = "config.galacticraft.energy.machines.electric_arc_furnace_bonus_chance";
        String OXYGEN_COLLECTOR_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.oxygen_collector_energy_consumption_rate";
        String OXYGEN_COLLECTOR_PRODUCTION_LIMIT = "config.galacticraft.energy.machines.oxygen_collector_production_limit";
        String OXYGEN_COMPRESSOR_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.oxygen_compressor_energy_consumption_rate";
        String OXYGEN_DECOMPRESSOR_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.oxygen_decompressor_energy_consumption_rate";
        String OXYGEN_SEALER_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.oxygen_sealer_energy_consumption_rate";
        String OXYGEN_SEALER_OXYGEN_CONSUMPTION_RATE = "config.galacticraft.energy.machines.oxygen_sealer_oxygen_consumption_rate";
        String MAX_SEALING_POWER = "config.galacticraft.machines.max_sealing_power";
        String REFINERY_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.refinery_energy_consumption_rate";
        String FUEL_LOADER_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.fuel_loader_energy_consumption_rate";
        String FOOD_CANNER_ENERGY_CONSUMPTION_RATE = "config.galacticraft.energy.machines.food_canner_energy_consumption_rate";

        String LIFE_SUPPORT = "config.galacticraft.lifesupport";
        String SMALL_OXYGEN_TANK_CAPACITY = "config.galacticraft.lifesupport.oxygen_tank_capacity.small";
        String MEDIUM_OXYGEN_TANK_CAPACITY = "config.galacticraft.lifesupport.oxygen_tank_capacity.medium";
        String LARGE_OXYGEN_TANK_CAPACITY = "config.galacticraft.lifesupport.oxygen_tank_capacity.large";
        String PLAYER_OXYGEN_CONSUMPTION_RATE = "config.galacticraft.lifesupport.oxygen_consumption_rate.player";
        String WOLF_OXYGEN_CONSUMPTION_RATE = "config.galacticraft.lifesupport.oxygen_consumption_rate.wolf";
        String CAT_OXYGEN_CONSUMPTION_RATE = "config.galacticraft.lifesupport.oxygen_consumption_rate.cat";
        String PARROT_OXYGEN_CONSUMPTION_RATE = "config.galacticraft.lifesupport.oxygen_consumption_rate.parrot";
        String CANNOT_EAT_IN_NO_ATMOSPHERE = "config.galacticraft.lifesupport.cannot_eat_in_no_atmosphere";
        String CANNOT_EAT_WITH_MASK = "config.galacticraft.lifesupport.cannot_eat_with_mask";

        String DIFFICULTY = "config.galacticraft.difficulty";
        String DEFAULT_WORLD_DIFFICULTY = "config.galacticraft.difficulty.default_world_difficulty";
        String DEFAULT_WORLD_DIFFICULTY_DESC = "config.galacticraft.difficulty.default_world_difficulty.desc";
        String SHOW_DIFFICULTY_PROMPT = "config.galacticraft.difficulty.show_prompt_on_new_world";
        String SHOW_DIFFICULTY_PROMPT_DESC = "config.galacticraft.difficulty.show_prompt_on_new_world.desc";
        String METEOR_SPAWN_MULTIPLIER = "config.galacticraft.difficulty.meteor_spawn_multiplier";
        String ENABLE_SPACE_STATION_CREATION = "config.galacticraft.enable_space_station_creation";

        String DISABLED_DIMENSIONS = "config.galacticraft.disabled_dimensions";
        String DISABLED_DIMENSIONS_DESC = "config.galacticraft.disabled_dimensions.desc";
        String DISABLED_CELESTIAL_SCREEN_DIMENSIONS = "config.galacticraft.disabled_celestial_screen_dimensions";
        String DISABLED_CELESTIAL_SCREEN_DIMENSIONS_DESC = "config.galacticraft.disabled_celestial_screen_dimensions.desc";
        String SERVER = "config.galacticraft.server";
        String SERVER_SIDE_DIMENSION = "config.galacticraft.server_side_dimension";
    }

    interface Galaxy {
        String MILKY_WAY = "galaxy.galacticraft.milky_way.name";
        String MILKY_WAY_DESCRIPTION = "galaxy.galacticraft.milky_way.description";
    }

    interface Keybindings {
        String ROCKET_INVENTORY = "key.galacticraft.rocket.inventory";
        String OPEN_CELESTIAL_SCREEN = "key.galacticraft.open_celestial_screen";
        String OPEN_AEROSPACE_MANUAL = "key.galacticraft.open_aerospace_manual";
    }

    interface Items {
        String EMPTY_CAN = "item.galacticraft.empty_can";
        String CANNED_FOOD_TEMPLATE = "item.galacticraft.canned_food.template";

        String FLUID_CANISTER_FILLED = "item.galacticraft.fluid_canister.filled";
    }

    interface CelestialBody {
        String SOL_DESC = "star.galacticraft.sol.description";
        String SOL = "star.galacticraft.sol";

        String ASTEROID_DESC = "planet.galacticraft.asteroid.description";
        String ASTEROID = "planet.galacticraft.asteroid";
        String EARTH_DESC = "planet.galacticraft.earth.description";
        String EARTH = "planet.galacticraft.earth";
        String JUPITER_DESC = "planet.galacticraft.jupiter.description";
        String JUPITER = "planet.galacticraft.jupiter";
        String MARS_DESC = "planet.galacticraft.mars.description";
        String MARS = "planet.galacticraft.mars";
        String MERCURY_DESC = "planet.galacticraft.mercury.description";
        String MERCURY = "planet.galacticraft.mercury";
        String MOON_DESC = "planet.galacticraft.moon.description";
        String MOON = "planet.galacticraft.moon";
        String NEPTUNE_DESC = "planet.galacticraft.neptune.description";
        String NEPTUNE = "planet.galacticraft.neptune";
        String TITAN_DESC = "planet.galacticraft.titan.description";
        String TITAN = "planet.galacticraft.titan";
        String ENCELADUS_DESC = "planet.galacticraft.enceladus.description";
        String ENCELADUS = "planet.galacticraft.enceladus";
        String TITANIA_DESC = "planet.galacticraft.titania.description";
        String TITANIA = "planet.galacticraft.titania";
        String OBERON_DESC = "planet.galacticraft.oberon.description";
        String OBERON = "planet.galacticraft.oberon";
        String TRITON_DESC = "planet.galacticraft.triton.description";
        String TRITON = "planet.galacticraft.triton";
        String SATURN_DESC = "planet.galacticraft.saturn.description";
        String SATURN = "planet.galacticraft.saturn";
        String URANUS_DESC = "planet.galacticraft.uranus.description";
        String URANUS = "planet.galacticraft.uranus";
        String VENUS_DESC = "planet.galacticraft.venus.description";
        String VENUS = "planet.galacticraft.venus";
        String PHOBOS_DESC = "moon.galacticraft.phobos.description";
        String PHOBOS = "moon.galacticraft.phobos";
        String DEIMOS_DESC = "moon.galacticraft.deimos.description";
        String DEIMOS = "moon.galacticraft.deimos";
        String IO_DESC = "moon.galacticraft.io.description";
        String IO = "moon.galacticraft.io";
        String EUROPA_DESC = "moon.galacticraft.europa.description";
        String EUROPA = "moon.galacticraft.europa";
        String GANYMEDE_DESC = "moon.galacticraft.ganymede.description";
        String GANYMEDE = "moon.galacticraft.ganymede";
        String CALLISTO_DESC = "moon.galacticraft.callisto.description";
        String CALLISTO = "moon.galacticraft.callisto";
        String SATELLITE = "ui.galacticraft.satellite";
        String SATELLITES = "ui.galacticraft.satellites";
        String SATELLITE_DESC = "ui.galacticraft.satellite.description";
    }

    interface Tooltip {
        String CREATIVE_ONLY = "tooltip.galacticraft.creative_only";
        String ENERGY_REMAINING = "tooltip.galacticraft.energy_remaining";
        String INFINITE = "tooltip.galacticraft.infinite";
        String OXYGEN_REMAINING = "tooltip.galacticraft.oxygen_remaining";
        String PRESS_SHIFT = "tooltip.galacticraft.press_shift";
        String STANDARD_WRENCH = "tooltip.galacticraft.standard_wrench";
        String TIME_UNTIL_COOL = "tooltip.galacticraft.time_until_cool";
        String SECONDS_UNIT = "tooltip.galacticraft.seconds_unit";
        String INCORRECT_NUMBER_OF_SLOTS = "tooltip.galacticraft.incorrect_number_of_slots";
        String JEI_NOT_INSTALLED_ON_SERVER = "jei.tooltip.error.recipe.transfer.no.server";

        String FLUID_CANISTER_EMPTY = "tooltip.galacticraft.fluid_canister.empty";
        String FLUID_CANISTER_FLUID_INFO = "tooltip.galacticraft.fluid_canister.fluid_info";
        String FLUID_CANISTER_LOX = "tooltip.galacticraft.fluid_canister.lox";
        String ATOMIC_BATTERY_OUTPUT = "tooltip.galacticraft.atomic_battery.output";
    }

    interface Gas {
        String ARGON = "gas.galacticraft.argon";
        String CARBON_DIOXIDE = "gas.galacticraft.carbon_dioxide";
        String CARBON_MONOXIDE = "gas.galacticraft.carbon_monoxide";
        String DEUTERIUM = "gas.galacticraft.deuterium";
        String HELIUM = "gas.galacticraft.helium";
        String HELIUM_3 = "gas.galacticraft.helium_3";
        String HYDROGEN = "gas.galacticraft.hydrogen";
        String HYDROGEN_DEUTERIUM_OXIDE = "gas.galacticraft.hydrogen_deuterium_oxide";
        String IODINE = "gas.galacticraft.iodine";
        String KRYPTON = "gas.galacticraft.krypton";
        String METHANE = "gas.galacticraft.methane";
        String NEON = "gas.galacticraft.neon";
        String NITRIC_OXIDE = "gas.galacticraft.nitric_oxide";
        String NITROGEN = "gas.galacticraft.nitrogen";
        String NITROGEN_DIOXIDE = "gas.galacticraft.nitrogen_dioxide";
        String NITROUS_OXIDE = "gas.galacticraft.nitrous_oxide";
        String OXYGEN = "gas.galacticraft.oxygen";
        String OZONE = "gas.galacticraft.ozone";
        String SOLAR_VOLATILE_GAS = "gas.galacticraft.solar_volatile_gas";
        String WATER_VAPOR = "gas.galacticraft.water_vapor";
        String XENON = "gas.galacticraft.xenon";
    }

    interface SpaceRace {
        String SPACE_RACE_MANAGER = "ui.galacticraft.space_race_manager";
        String ADD_PLAYERS = "ui.galacticraft.space_race_manager.add_players";
        String BACK = "ui.galacticraft.space_race_manager.back";
        String BUTTON = "ui.galacticraft.space_race_manager.button";
        String BUTTON_2 = "ui.galacticraft.space_race_manager.button_2";
        String COMING_SOON = "ui.galacticraft.space_race_manager.coming_soon";
        String EXIT = "ui.galacticraft.space_race_manager.exit";
        String GLOBAL_STATS = "ui.galacticraft.space_race_manager.global_stats";
        String REMOVE_PLAYERS = "ui.galacticraft.space_race_manager.remove_players";
        String SERVER_STATS = "ui.galacticraft.space_race_manager.server_stats";
        String FLAG_CONFIRM = "ui.galacticraft.space_race_manager.flag.confirm";
        String FLAG_CONFIRM_MESSAGE = "ui.galacticraft.space_race_manager.flag.confirm.message";
        String CUSTOMIZE_FLAG = "ui.galacticraft.space_race_manager.customize_flag";
        String DRAG_AND_DROP_FLAG = "ui.galacticraft.space_race_manager.drap_and_drop_flag";
        String TEAM_COLOR_1 = "ui.galacticraft.space_race_manager.team_color_1";
        String TEAM_COLOR_2 = "ui.galacticraft.space_race_manager.team_color_2";
        String TEAM_COLOR_3 = "ui.galacticraft.space_race_manager.team_color_3";
        String RED = "ui.galacticraft.space_race_manager.color.red";
        String GREEN = "ui.galacticraft.space_race_manager.color.green";
        String BLUE = "ui.galacticraft.space_race_manager.color.blue";
    }

    interface SolarPanel {
        String ATMOSPHERIC_INTERFERENCE = "ui.galacticraft.machine.solar_panel.atmospheric_interference";
        String BLOCKED = "ui.galacticraft.machine.solar_panel.blocked";
        String DAY = "ui.galacticraft.machine.solar_panel.day";
        String MISSING_SOURCE = "ui.galacticraft.machine.solar_panel.missing_source";
        String NIGHT = "ui.galacticraft.machine.solar_panel.night";
        String OVERCAST = "ui.galacticraft.machine.solar_panel.overcast";
        String STORMY = "ui.galacticraft.machine.solar_panel.stormy";
        String LIGHT_SOURCE = "ui.galacticraft.machine.solar_panel.source";
        String LIGHT_SOURCE_MOON = "ui.galacticraft.machine.solar_panel.source.moon";
        String LIGHT_SOURCE_EARTH = "ui.galacticraft.machine.solar_panel.source.earth";
        String LIGHT_SOURCE_NONE = "ui.galacticraft.machine.solar_panel.source.none";
        String LIGHT_SOURCE_RAIN = "ui.galacticraft.machine.solar_panel.source.rain";
        String LIGHT_SOURCE_THUNDER = "ui.galacticraft.machine.solar_panel.source.thunder";
        String LIGHT_SOURCE_SUN = "ui.galacticraft.machine.solar_panel.source.sun";
        String STATUS = "ui.galacticraft.machine.solar_panel.status";
        String STRENGTH = "ui.galacticraft.machine.solar_panel.strength";
    }

    interface MachineStatus {
        String GENERATING = "ui.galacticraft.status.generating";
        String NO_FUEL = "ui.galacticraft.status.no_fuel";
        String WARMING_UP = "ui.galacticraft.status.warming_up";
        String COOLING_DOWN = "ui.galacticraft.status.cooling_down";
        String PARTIALLY_GENERATING = "ui.galacticraft.status.partially_generating";
        String NOT_GENERATING = "ui.galacticraft.status.not_generating";
        String BLOCKED = "ui.galacticraft.status.blocked";
        String FABRICATING = "ui.galacticraft.status.fabricating";
        String COMPRESSING = "ui.galacticraft.status.compressing";
        String SMELTING = "ui.galacticraft.status.smelting";
        String NOT_ENOUGH_OXYGEN = "ui.galacticraft.status.not_enough_oxygen";
        String COLLECTING = "ui.galacticraft.status.collecting";
        String COMPRESSING_OXYGEN = "ui.galacticraft.status.compressing_oxygen";
        String COMPRESSING_GAS = "ui.galacticraft.status.compressing_gas";
        String NOT_ENOUGH_GAS = "ui.galacticraft.status.not_enough_gas";
        String MISSING_GAS_TANK = "ui.galacticraft.status.missing_gas_tank";
        String INCOMPATIBLE_GAS = "ui.galacticraft.status.incompatible_gas";
        String DECOMPRESSING = "ui.galacticraft.status.decompressing";
        String OXYGEN_DETECTED = "ui.galacticraft.status.oxygen_detected";
        String NO_OXYGEN_DETECTED = "ui.galacticraft.status.no_oxygen_detected";
        String MISSING_OXYGEN_TANK = "ui.galacticraft.status.missing_oxygen_tank";
        String OXYGEN_TANK_FULL = "ui.galacticraft.status.oxygen_tank_full";
        String EMPTY_OXYGEN_TANK = "ui.galacticraft.status.empty_oxygen_tank";
        String ALREADY_SEALED = "ui.galacticraft.status.already_sealed";
        String AREA_TOO_LARGE = "ui.galacticraft.status.area_too_large";
        String SEALED = "ui.galacticraft.status.sealed";
        String REPRESSURIZING = "ui.galacticraft.status.repressurizing";
        String SEAL_LEAKING = "ui.galacticraft.status.seal_leaking";
        String SEAL_CONTAMINATED = "ui.galacticraft.status.seal_contaminated";
        String REFINING = "ui.galacticraft.status.refining";
        String MISSING_OIL = "ui.galacticraft.status.missing_oil";
        String FUEL_TANK_FULL = "ui.galacticraft.status.fuel_tank_full";
        String PREPARING = "ui.galacticraft.status.preparing";
        String LOADING = "ui.galacticraft.status.loading";
        String NOT_ENOUGH_FUEL = "ui.galacticraft.status.not_enough_fuel";
        String NO_ROCKET = "ui.galacticraft.status.no_rocket";
        String ROCKET_IS_FULL = "ui.galacticraft.status.rocket_is_full";
        String LOADING_CARGO = "ui.galacticraft.status.loading_cargo";
        String UNLOADING_CARGO = "ui.galacticraft.status.unloading_cargo";
        String NO_ITEMS = "ui.galacticraft.status.no_items";
        String INVENTORY_FULL = "ui.galacticraft.status.inventory_full";
        String ROCKET_EMPTY = "ui.galacticraft.status.rocket_empty";
        String LAUNCH_CONTROLLER_READY = "ui.galacticraft.status.launch_controller_ready";
        String LAUNCH_CONTROLLER_LAUNCHING = "ui.galacticraft.status.launch_controller_launching";
        String NO_LAUNCH_PAD = "ui.galacticraft.status.no_launch_pad";
        String FREQUENCY_CONFLICT = "ui.galacticraft.status.frequency_conflict";
        String INVALID_DESTINATION = "ui.galacticraft.status.invalid_destination";
        String CANNING = "ui.galacticraft.status.canning";
        String TRANSFERRING_CAN = "ui.galacticraft.status.transferring_can";
        String NO_FOOD = "ui.galacticraft.status.no_food";
        String MISSING_EMPTY_CAN = "ui.galacticraft.status.missing_empty_can";
        String DESORBING = "ui.galacticraft.status.desorbing";
        String SEPARATING = "ui.galacticraft.status.separating";
        String FUSING = "ui.galacticraft.status.fusing";
        String FUSING_CRYO = "ui.galacticraft.status.fusing_cryo";
        String SYNTHESIZING_FUSION_CELL = "ui.galacticraft.status.synthesizing_fusion_cell";
        String MISSING_COIL = "ui.galacticraft.status.missing_coil";
        String MISSING_FUSION_FUEL = "ui.galacticraft.status.missing_fusion_fuel";
        String GAS_TANK_FULL = "ui.galacticraft.status.gas_tank_full";
        String MAGNETIC_QUENCH_SAFE = "ui.galacticraft.status.magnetic_quench_safe";
        String MULTIBLOCK_INCOMPLETE = "ui.galacticraft.status.multiblock_incomplete";
        String SPINNING_UP = "ui.galacticraft.status.spinning_up";
        String IGNITING_PLASMA = "ui.galacticraft.status.igniting_plasma";
        String EVACUATING_CHAMBER = "ui.galacticraft.status.evacuating_chamber";
        String INFUSING = "ui.galacticraft.status.infusing";
        String MISSING_INFUSION_AGENT = "ui.galacticraft.status.missing_infusion_agent";
        String LEACHING = "ui.galacticraft.status.leaching";
        String MISSING_LEACHING_FLUID = "ui.galacticraft.status.missing_leaching_fluid";
        String PRESSURIZING = "ui.galacticraft.status.pressurizing";
        String CURING = "ui.galacticraft.status.curing";
        String ELECTROLYZING = "ui.galacticraft.status.electrolyzing";
        String PURIFYING = "ui.galacticraft.status.purifying";
        String MISSING_FILTER = "ui.galacticraft.status.missing_filter";
        String WATER_TANK_FULL = "ui.galacticraft.status.water_tank_full";
        String NO_FEEDSTOCK = "ui.galacticraft.status.no_feedstock";
        String MISSING_FEEDSTOCK = "ui.galacticraft.status.missing_feedstock";
        String FRACTIONATING = "ui.galacticraft.status.fractionating";
        String NO_ATMOSPHERE = "ui.galacticraft.status.no_atmosphere";
        String HEATING_CATALYST = "ui.galacticraft.status.heating_catalyst";
        String SYNTHESIZING = "ui.galacticraft.status.synthesizing";
        String MISSING_CATALYST = "ui.galacticraft.status.missing_catalyst";
        String REFURBISHING = "ui.galacticraft.status.refurbishing";
        String APPLYING_COATING = "ui.galacticraft.status.applying_coating";
        String PART_ALREADY_NOMINAL = "ui.galacticraft.status.part_already_nominal";
        String MISSING_COMPONENTS = "ui.galacticraft.status.missing_components";
        String RESEARCHING = "ui.galacticraft.status.researching";
        String MISSING_SPECIMEN = "ui.galacticraft.status.missing_specimen";
        String OBSERVING_SKY = "ui.galacticraft.status.observing_sky";
        String SKY_OBSTRUCTED = "ui.galacticraft.status.sky_obstructed";
        String WAITING_FOR_NIGHT = "ui.galacticraft.status.waiting_for_night";
        String ATMOSPHERE_TOO_DENSE = "ui.galacticraft.status.atmosphere_too_dense";
        String ANALYZING_SPECIMEN = "ui.galacticraft.status.analyzing_specimen";
        String RUNNING_ENV_TEST = "ui.galacticraft.status.running_env_test";
        String MICROGRAVITY_SYNTHESIS = "ui.galacticraft.status.microgravity_synthesis";
        String GRAVITY_TOO_HIGH = "ui.galacticraft.status.gravity_too_high";
        String UPLINK_ACTIVE = "ui.galacticraft.status.uplink_active";
        String MISSING_FREQUENCY_MODULE = "ui.galacticraft.status.missing_frequency_module";
    }

    interface CelestialSelection {
        String BACK = "ui.galacticraft.celestialselection.back";
        String CANCEL = "ui.galacticraft.celestialselection.cancel";
        String CATALOG = "ui.galacticraft.celestialselection.catalog";
        String LAUNCH = "ui.galacticraft.celestialselection.launch";
        String RENAME = "ui.galacticraft.celestialselection.rename";
        String TIER = "ui.galacticraft.celestialselection.tier";
        String ASSIGN_NAME = "ui.galacticraft.celestialselection.assign_name";
        String APPLY = "ui.galacticraft.celestialselection.apply";
        String EXIT = "ui.galacticraft.celestialselection.exit";
        String SELECT_SS = "ui.galacticraft.celestialselection.select_ss";
        String SS_OWNER = "ui.galacticraft.celestialselection.ss_owner";
        String CAN_CREATE_SPACE_STATION = "ui.galacticraft.celestialselection.can_create_space_station";
        String CANNOT_CREATE_SPACE_STATION = "ui.galacticraft.celestialselection.cannot_create_space_station";
        String CREATE_SPACE_STATION = "ui.galacticraft.celestialselection.create_ss";
        String SPACE_STATION_LIMIT_REACHED = "ui.galacticraft.celestialselection.station_limit_reached";
        String SPACE_STATION_LIMIT_MAX = "ui.galacticraft.celestialselection.station_limit_max";
        String DAY_NIGHT_CYCLE = "ui.galacticraft.celestialselection.day_night_cycle";
        String SURFACE_GRAVITY = "ui.galacticraft.celestialselection.surface_gravity";
        String SURFACE_COMPOSITION = "ui.galacticraft.celestialselection.surface_composition";
        String ATMOSPHERE = "ui.galacticraft.celestialselection.atmosphere";
        String MEAN_SURFACE_TEMP = "ui.galacticraft.celestialselection.mean_surface_temp";
        String CLICK_AGAIN = "ui.galacticraft.celestialselection.click_again";
        String CLICK_AGAIN_MOONS = "ui.galacticraft.celestialselection.click_again.moons";
        String CLICK_AGAIN_SATELLITES = "ui.galacticraft.celestialselection.click_again.satellites";
        String CLICK_AGAIN_MOONS_AND_SATELLITES = "ui.galacticraft.celestialselection.click_again.moons_and_satellites";
        String DISABLED = "ui.galacticraft.celestialselection.disabled";

    }

    interface Ui {
        String CONE = "ui.galacticraft.cone";
        String BODY = "ui.galacticraft.body";
        String FINS = "ui.galacticraft.fins";
        String BOOSTER = "ui.galacticraft.booster";
        String ENGINE = "ui.galacticraft.engine";
        String UPGRADE = "ui.galacticraft.upgrade";
        String COLOR = "ui.galacticraft.color";

        String AIRLOCK_REDSTONE_SIGNAL = "ui.galacticraft.airlock.redstone_signal";
        String AIRLOCK_OWNER = "ui.galacticraft.airlock.owner";
        String ALPHA_WARNING_1 = "ui.galacticraft.alpha_warning.content1";
        String ALPHA_WARNING_2 = "ui.galacticraft.alpha_warning.content2";
        String ALPHA_WARNING_3 = "ui.galacticraft.alpha_warning.content3";
        String ALPHA_WARNING_HEADER = "ui.galacticraft.alpha_warning.header";

        String COLLECTING = "ui.galacticraft.machine.collecting";
        String CURRENT_OXYGEN = "ui.galacticraft.machine.current_oxygen";
        String GJT = "ui.galacticraft.machine.gj_per_t";
        String MILLIBUCKETS = "ui.galacticraft.machine.millibuckets";
        String MAX_OXYGEN = "ui.galacticraft.machine.max_oxygen";
        String DETECTOR_MODE = "ui.galacticraft.machine.detector_mode";
        String DETECTOR_AND = "ui.galacticraft.machine.detector_and";
        String DETECTOR_OR = "ui.galacticraft.machine.detector_or";
        String LAUNCH_CONTROLLER_LOCAL_FREQ = "ui.galacticraft.launch_controller.local_freq";
        String LAUNCH_CONTROLLER_DEST_FREQ = "ui.galacticraft.launch_controller.dest_freq";
        String LAUNCH_CONTROLLER_AUTO_LAUNCH = "ui.galacticraft.launch_controller.auto_launch";
        String LAUNCH_CONTROLLER_CHUNK_LOAD = "ui.galacticraft.launch_controller.chunk_load";
        String LAUNCH_CONTROLLER_LAUNCH_NOW = "ui.galacticraft.launch_controller.launch_now";
        String LAUNCH_CONTROLLER_FREQ_CONFLICT = "ui.galacticraft.launch_controller.freq_conflict";
        String LAUNCH_CONTROLLER_DEST_OK = "ui.galacticraft.launch_controller.dest_ok";
        String LAUNCH_CONTROLLER_DEST_MISSING = "ui.galacticraft.launch_controller.dest_missing";
        String LAUNCH_CONTROLLER_ORBIT_HOLD = "ui.galacticraft.launch_controller.orbit_hold";
        String LAUNCH_MODE_INSTANT = "ui.galacticraft.launch_controller.mode.instant";
        String LAUNCH_MODE_CARGO_UNLOADED = "ui.galacticraft.launch_controller.mode.cargo_unloaded";
        String LAUNCH_MODE_CARGO_FULL = "ui.galacticraft.launch_controller.mode.cargo_full";
        String LAUNCH_MODE_ROCKET_FUELED = "ui.galacticraft.launch_controller.mode.rocket_fueled";
        String LAUNCH_MODE_TEN_SECOND_DELAY = "ui.galacticraft.launch_controller.mode.ten_second_delay";
        String LAUNCH_MODE_THIRTY_SECOND_DELAY = "ui.galacticraft.launch_controller.mode.thirty_second_delay";
        String LAUNCH_MODE_ONE_MINUTE_DELAY = "ui.galacticraft.launch_controller.mode.one_minute_delay";
        String LAUNCH_MODE_FIVE_MINUTE_DELAY = "ui.galacticraft.launch_controller.mode.five_minute_delay";
        String LAUNCH_MODE_CUSTOM_DELAY = "ui.galacticraft.launch_controller.mode.custom_delay";
        String LAUNCH_MODE_REDSTONE_SIGNAL = "ui.galacticraft.launch_controller.mode.redstone_signal";
        String LANDING_PAD_NAME = "ui.galacticraft.landing_pad.name";
        String LANDING_PAD_FORM = "ui.galacticraft.landing_pad.form";
        String LANDING_PAD_DISASSEMBLE = "ui.galacticraft.landing_pad.disassemble";
        String LANDING_PAD_WAITING = "ui.galacticraft.landing_pad.waiting";
        String LANDING_PAD_UNFORMED_HINT = "ui.galacticraft.landing_pad.unformed_hint";
        String MACHINE_STATUS = "ui.galacticraft.machine.status";
        String OXYGEN_TANK_1_LEVEL = "ui.galacticraft.player_inv_screen.oxygen_tank_1_level";
        String OXYGEN_TANK_2_LEVEL = "ui.galacticraft.player_inv_screen.oxygen_tank_2_level";
        String OXYGEN_WARNING = "ui.galacticraft.oxygen.warning";
        String OXYGEN_SETUP_INVALID = "ui.galacticraft.oxygen.invalid_setup";
        String ROCKET_FUEL = "ui.galacticraft.rocket.fuel";
        String ROCKET_FULL = "ui.galacticraft.rocket.full";
        String ROCKET_NO_FUEL = "ui.galacticraft.rocket.no_fuel";
        String LANDER_WARNING = "ui.galacticraft.lander.warning";
        String LANDER_CONTROLS = "ui.galacticraft.lander.controls";
        String LANDER_VELOCITY = "ui.galacticraft.lander.velocity";

        String SMALL_STEP = "ui.galacticraft.small_step";
        String GIANT_LEAP = "ui.galacticraft.giant_leap";
        String PREPARE_FOR_ENTRY = "ui.galacticraft.prepare_for_entry";
        String TRAVELING_TO = "ui.galacticraft.traveling_to";
        String TOTAL_NUTRITION = "ui.galacticraft.total_nutrition";
        String SPACE_STATION_NAME = "ui.galacticraft.space_station_name";

        String CAPE_BUTTON = "ui.options.cape";
        String CAPES_TITLE = "ui.capes.title";
        String CAPES_STATE = "galacticraft.capes.state.";
        String CAPE = "cape.galacticraft.";

        String UPGRADE_PCB_TITLE = "ui.galacticraft.machine.upgrade_pcb";
        String UPGRADE_BAY_SPEED = "ui.galacticraft.machine.upgrade_bay.speed";
        String UPGRADE_BAY_EFFICIENCY = "ui.galacticraft.machine.upgrade_bay.efficiency";
        String UPGRADE_BAY_CAPACITY = "ui.galacticraft.machine.upgrade_bay.capacity";
        String UPGRADE_BAY_STABILIZER = "ui.galacticraft.machine.upgrade_bay.stabilizer";
        String UPGRADE_BAY_EMPTY = "ui.galacticraft.machine.upgrade_bay.empty";
        String OUTPUT_LABEL = "ui.galacticraft.machine.output_short";
        String SOLAR_TRACKER_MPPT = "ui.galacticraft.solar.mppt";
        String SOLAR_TRACKER_FIXED = "ui.galacticraft.solar.fixed";
        String REFINERY_REFINING = "ui.galacticraft.refinery.refining";
        String REFINERY_IDLE = "ui.galacticraft.refinery.idle";
        String FUSION_SYNTH_PROGRESS = "ui.galacticraft.fusion_synth.progress";
        String FUSION_SYNTH_STANDBY = "ui.galacticraft.fusion_synth.standby";
    }

    interface Boss {
    }

    interface Misc {
        String UPGRADE_TITANIUM_APPLIES_TO = "smithing_template.galacticraft.titanium_upgrade.applies_to";
        String UPGRADE_TITANIUM_INGREDIENTS = "smithing_template.galacticraft.titanium_upgrade.ingredients";
        String UPGRADE_TITANIUM_DESCRIPTION = "smithing_template.galacticraft.titanium_upgrade.description";
        String UPGRADE_TITANIUM_BASE_SLOT_DESCRIPTION = "smithing_template.galacticraft.titanium_upgrade.base_slot_description";
        String UPGRADE_TITANIUM_ADDITIONS_SLOT_DESCRIPTON = "smithing_template.galacticraft.titanium_upgrade.additions_slot_description";
    }

    interface Difficulty {
        String EASY = "difficulty.galacticraft.easy";
        String NORMAL = "difficulty.galacticraft.normal";
        String HARDCORE = "difficulty.galacticraft.hardcore";
        String SCREEN_TITLE = "screen.galacticraft.difficulty.title";
        String SCREEN_SUBTITLE = "screen.galacticraft.difficulty.subtitle";
        String SCREEN_FOOTER_HINT = "screen.galacticraft.difficulty.footer_hint";
        String SCREEN_CONFIRM = "screen.galacticraft.difficulty.confirm";
        String SCREEN_SELECT = "screen.galacticraft.difficulty.select";
        String SCREEN_SELECTED = "screen.galacticraft.difficulty.selected";
        String METRIC_TEMPERATURE = "screen.galacticraft.difficulty.metric.temperature";
        String METRIC_PRESSURE = "screen.galacticraft.difficulty.metric.pressure";
        String METRIC_RADIATION = "screen.galacticraft.difficulty.metric.radiation";
        String METRIC_WEAR = "screen.galacticraft.difficulty.metric.wear";
        String EASY_ROLE = "screen.galacticraft.difficulty.easy.role";
        String EASY_TEMP = "screen.galacticraft.difficulty.easy.temp";
        String EASY_PRESSURE = "screen.galacticraft.difficulty.easy.pressure";
        String EASY_RAD = "screen.galacticraft.difficulty.easy.rad";
        String EASY_WEAR = "screen.galacticraft.difficulty.easy.wear";
        String NORMAL_ROLE = "screen.galacticraft.difficulty.normal.role";
        String NORMAL_TEMP = "screen.galacticraft.difficulty.normal.temp";
        String NORMAL_PRESSURE = "screen.galacticraft.difficulty.normal.pressure";
        String NORMAL_RAD = "screen.galacticraft.difficulty.normal.rad";
        String NORMAL_WEAR = "screen.galacticraft.difficulty.normal.wear";
        String HARDCORE_ROLE = "screen.galacticraft.difficulty.hardcore.role";
        String HARDCORE_TEMP = "screen.galacticraft.difficulty.hardcore.temp";
        String HARDCORE_PRESSURE = "screen.galacticraft.difficulty.hardcore.pressure";
        String HARDCORE_RAD = "screen.galacticraft.difficulty.hardcore.rad";
        String HARDCORE_WEAR = "screen.galacticraft.difficulty.hardcore.wear";
        String COMMAND_CURRENT = "commands.galacticraft.difficulty.current";
        String COMMAND_SET = "commands.galacticraft.difficulty.set";
        String COMMAND_INVALID = "commands.galacticraft.difficulty.invalid";
    }

    interface Environment {
        String HUD_TITLE = "hud.galacticraft.environment.title";
        String HUD_SEALED = "hud.galacticraft.environment.sealed";
        String HUD_EXPOSED = "hud.galacticraft.environment.exposed";
        String HUD_SAFE = "hud.galacticraft.environment.safe";
        String HUD_ALERT = "hud.galacticraft.environment.alert";
        String HUD_DANGER = "hud.galacticraft.environment.danger";
        String HUD_TEMP_SHORT = "hud.galacticraft.environment.temp_short";
        String HUD_PRES_SHORT = "hud.galacticraft.environment.pres_short";
        String HUD_RAD_SHORT = "hud.galacticraft.environment.rad_short";
        String HUD_DOSE = "hud.galacticraft.environment.dose";
        String HUD_BREACH_IN = "hud.galacticraft.environment.breach_in";
        String HUD_BREACH_ACTIVE = "hud.galacticraft.environment.breach_active";
        String HUD_BODY_SHORT = "hud.galacticraft.environment.body_short";
        String HUD_VACUUM = "hud.galacticraft.environment.vacuum";
        String HUD_HYPERBARIC = "hud.galacticraft.environment.hyperbaric";
        String HUD_NOMINAL = "hud.galacticraft.environment.nominal";
    }

    interface Suit {
        String CLASS_IVA = "tooltip.galacticraft.suit.class.iva";
        String CLASS_EVA = "tooltip.galacticraft.suit.class.eva";
        String TOOLTIP_TEMP = "tooltip.galacticraft.suit.temp";
        String TOOLTIP_PRESSURE_VACUUM = "tooltip.galacticraft.suit.pressure_vacuum";
        String TOOLTIP_PRESSURE_IVA = "tooltip.galacticraft.suit.pressure_iva";
        String TOOLTIP_RADIATION = "tooltip.galacticraft.suit.radiation";
        String TOOLTIP_ACID_PARTIAL = "tooltip.galacticraft.suit.acid_partial";
        String TOOLTIP_ACID_FULL = "tooltip.galacticraft.suit.acid_full";
        String TOOLTIP_WEIGHT_IVA = "tooltip.galacticraft.suit.weight_iva";
        String TOOLTIP_WEIGHT_EVA = "tooltip.galacticraft.suit.weight_eva";
        String TOOLTIP_VISOR_HINT = "tooltip.galacticraft.suit.visor_hint";
        String MODULE_BAY_PRESSURE = "tooltip.galacticraft.suit.module.bay_pressure";
        String MODULE_BAY_THERMAL = "tooltip.galacticraft.suit.module.bay_thermal";
        String MODULE_BAY_RADIATION = "tooltip.galacticraft.suit.module.bay_radiation";
        String MODULE_BAY_AUXILIARY = "tooltip.galacticraft.suit.module.bay_auxiliary";
        String MODULE_BONUS_PRESSURE = "tooltip.galacticraft.suit.module.bonus_pressure";
        String MODULE_BONUS_BAILOUT = "tooltip.galacticraft.suit.module.bonus_bailout";
        String MODULE_BONUS_THERMAL_BOTH = "tooltip.galacticraft.suit.module.bonus_thermal_both";
        String MODULE_BONUS_COLD = "tooltip.galacticraft.suit.module.bonus_cold";
        String MODULE_BONUS_RADIATION = "tooltip.galacticraft.suit.module.bonus_radiation";
        String MODULE_BONUS_ACID = "tooltip.galacticraft.suit.module.bonus_acid";
        String MODULE_BONUS_WEAR = "tooltip.galacticraft.suit.module.bonus_wear";
        String TOOLTIP_RAD_REDUCTION = "tooltip.galacticraft.suit.rad_reduction";
        String TOOLTIP_RAD_CLEAR_DEBUFFS = "tooltip.galacticraft.suit.rad_clear_debuffs";
        String VISOR_OPENED = "hud.galacticraft.suit.visor_opened";
        String VISOR_CLOSED = "hud.galacticraft.suit.visor_closed";
        String VISOR_AUTO_ON = "hud.galacticraft.suit.visor_auto_on";
        String VISOR_AUTO_OFF = "hud.galacticraft.suit.visor_auto_off";
        String RAD_TREATED = "hud.galacticraft.suit.rad_treated";
        String GUI_TITLE = "ui.galacticraft.suit_inventory.title";
        String GUI_MODULES = "ui.galacticraft.suit_inventory.modules";
        String GUI_LIFE_SUPPORT = "ui.galacticraft.suit_inventory.life_support";
        String GUI_ACCESSORIES = "ui.galacticraft.suit_inventory.accessories";
        String GUI_TELEMETRY = "ui.galacticraft.suit_inventory.telemetry";
        String GUI_VISOR_SEALED = "ui.galacticraft.suit_inventory.visor_sealed";
        String GUI_VISOR_OPEN = "ui.galacticraft.suit_inventory.visor_open";
        String GUI_NO_SUIT = "ui.galacticraft.suit_inventory.no_suit";
        String GUI_SEAL_HERMETIC = "ui.galacticraft.suit_inventory.seal_hermetic";
        String GUI_SEAL_BAILOUT = "ui.galacticraft.suit_inventory.seal_bailout";
        String GUI_SEAL_BREACHED = "ui.galacticraft.suit_inventory.seal_breached";
        String GUI_WEIGHT = "ui.galacticraft.suit_inventory.weight";
    }
}
