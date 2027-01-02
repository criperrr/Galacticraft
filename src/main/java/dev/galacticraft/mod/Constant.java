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

package dev.galacticraft.mod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

public interface Constant {
    String MOD_ID = "galacticraft";
    String COMMON_NAMESPACE = "c";
    Logger LOGGER = LogManager.getLogger("Galacticraft");

    double RADIANS_TO_DEGREES = 180.0 / Math.PI;

    int ATMOSPHERE_FADE_START = 400;
    int ATMOSPHERE_FOG_START = 450;
    int ATMOSPHERE_EXIT_START = 500;
    int ATMOSPHERE_EXIT_END = 700;
    int OVERWORLD_SKYPROVIDER_STARTHEIGHT = ATMOSPHERE_FADE_START;
    int CLOUD_HEIGHT = 200;
    int CLOUD_LIMIT = CLOUD_HEIGHT + 50;
    int SPACE_HEIGHT = ATMOSPHERE_EXIT_END;
    int REENTRY_HEIGHT = 1100;
    int ESCAPE_HEIGHT = 1200;

    @Contract(value = "_ -> new", pure = true)
    static @NotNull ResourceLocation id(String id) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, id);
    }

    @Contract(value = "_, _ -> new", pure = true)
    static @NotNull <T> ResourceKey<T> key(ResourceKey<Registry<T>> registry, String id) {
        return ResourceKey.create(registry, Constant.id(id));
    }

    String CAPES = "https://raw.githubusercontent.com/TeamGalacticraft/Galacticraft/main/capes_roles.json";

    interface Cape {
        String EARTH = "earth";
        String JUPITER = "jupiter";
        String MARS = "mars";
        String MERCURY = "mercury";
        String MOON = "moon";
        String NEPTUNE = "neptune";
        String PLAIN = "plain";
        String SPACE_STATION = "space_station";
        String SUN = "sun";
        String URANUS = "uranus";
        String VENUS = "venus";
        String DEVELOPER = "developer";
        String REWOVEN = "rewoven";
        String DEVELOPER_RED = "developer_red";
    }

    interface Block {
        String ITEM_GROUP_BLOCKS = "blocks";
        String ITEM_GROUP_MACHINES = "machines";

        // Natural
        String MOON_TURF = "moon_turf";
        String MOON_SURFACE_ROCK = "moon_surface_rock";
        String MOON_SURFACE_ROCK_STAIRS = "moon_surface_rock_stairs";
        String MOON_SURFACE_ROCK_SLAB = "moon_surface_rock_slab";
        String MOON_SURFACE_ROCK_WALL = "moon_surface_rock_wall";

        String MOON_ROCK = "moon_rock";
        String MOON_ROCK_SLAB = "moon_rock_slab";
        String MOON_ROCK_STAIRS = "moon_rock_stairs";
        String MOON_ROCK_WALL = "moon_rock_wall";

        String MOON_ROCK_BRICK = "moon_rock_brick";
        String MOON_ROCK_BRICK_SLAB = "moon_rock_brick_slab";
        String MOON_ROCK_BRICK_STAIRS = "moon_rock_brick_stairs";
        String MOON_ROCK_BRICK_WALL = "moon_rock_brick_wall";

        String CRACKED_MOON_ROCK_BRICK = "cracked_moon_rock_brick";
        String CRACKED_MOON_ROCK_BRICK_SLAB = "cracked_moon_rock_brick_slab";
        String CRACKED_MOON_ROCK_BRICK_STAIRS = "cracked_moon_rock_brick_stairs";
        String CRACKED_MOON_ROCK_BRICK_WALL = "cracked_moon_rock_brick_wall";

        String POLISHED_MOON_ROCK = "polished_moon_rock";
        String POLISHED_MOON_ROCK_SLAB = "polished_moon_rock_slab";
        String POLISHED_MOON_ROCK_STAIRS = "polished_moon_rock_stairs";
        String POLISHED_MOON_ROCK_WALL = "polished_moon_rock_wall";

        String CHISELED_MOON_ROCK_BRICK = "chiseled_moon_rock_brick";
        String MOON_ROCK_PILLAR = "moon_rock_pillar";

        String COBBLED_MOON_ROCK = "cobbled_moon_rock";
        String COBBLED_MOON_ROCK_SLAB = "cobbled_moon_rock_slab";
        String COBBLED_MOON_ROCK_STAIRS = "cobbled_moon_rock_stairs";
        String COBBLED_MOON_ROCK_WALL = "cobbled_moon_rock_wall";

        String LUNASLATE = "lunaslate";
        String LUNASLATE_SLAB = "lunaslate_slab";
        String LUNASLATE_STAIRS = "lunaslate_stairs";
        String LUNASLATE_WALL = "lunaslate_wall";

        String COBBLED_LUNASLATE = "cobbled_lunaslate";
        String COBBLED_LUNASLATE_SLAB = "cobbled_lunaslate_slab";
        String COBBLED_LUNASLATE_STAIRS = "cobbled_lunaslate_stairs";
        String COBBLED_LUNASLATE_WALL = "cobbled_lunaslate_wall";

        String MOON_BASALT = "moon_basalt";
        String MOON_BASALT_SLAB = "moon_basalt_slab";
        String MOON_BASALT_STAIRS = "moon_basalt_stairs";
        String MOON_BASALT_WALL = "moon_basalt_wall";

        String MOON_BASALT_BRICK = "moon_basalt_brick";
        String MOON_BASALT_BRICK_SLAB = "moon_basalt_brick_slab";
        String MOON_BASALT_BRICK_STAIRS = "moon_basalt_brick_stairs";
        String MOON_BASALT_BRICK_WALL = "moon_basalt_brick_wall";

        String CRACKED_MOON_BASALT_BRICK = "cracked_moon_basalt_brick";
        String CRACKED_MOON_BASALT_BRICK_SLAB = "cracked_moon_basalt_brick_slab";
        String CRACKED_MOON_BASALT_BRICK_STAIRS = "cracked_moon_basalt_brick_stairs";
        String CRACKED_MOON_BASALT_BRICK_WALL = "cracked_moon_basalt_brick_wall";

        String OLIVINE_CLUSTER = "olivine_cluster";
        String OLIVINE_BASALT = "olivine_basalt";
        String RICH_OLIVINE_BASALT = "rich_olivine_basalt";

        String MOON_DIRT = "moon_dirt";
        String MARS_SURFACE_ROCK = "mars_surface_rock";
        String MARS_SUB_SURFACE_ROCK = "mars_sub_surface_rock";
        String MARS_STONE = "mars_stone";
        String MARS_STONE_SLAB = "mars_stone_slab";
        String MARS_STONE_STAIRS = "mars_stone_stairs";
        String MARS_STONE_WALL = "mars_stone_wall";
        String MARS_COBBLESTONE = "mars_cobblestone";
        String MARS_COBBLESTONE_SLAB = "mars_cobblestone_slab";
        String MARS_COBBLESTONE_STAIRS = "mars_cobblestone_stairs";
        String MARS_COBBLESTONE_WALL = "mars_cobblestone_wall";
        String MARS_BASALT = "mars_basalt";
        String MARS_SILTSTONE = "mars_siltstone";
        String MARS_BRECCIA = "mars_breccia";
        String MARS_BASALTIC_SAND = "mars_basaltic_sand";
        String MARS_FROST_REGOLITH = "mars_frost_regolith";
        String MARS_DEEP_STONE = "mars_deep_stone";

        String ASTEROID_ROCK = "asteroid_rock";
        String ASTEROID_ROCK_1 = "asteroid_rock_block_1";
        String ASTEROID_ROCK_2 = "asteroid_rock_block_2";
        String DENSE_ICE = "dense_ice";

        String SOFT_VENUS_ROCK = "soft_venus_rock";
        String HARD_VENUS_ROCK = "hard_venus_rock";
        String SCORCHED_VENUS_ROCK = "scorched_venus_rock";
        String VOLCANIC_ROCK = "volcanic_rock";
        String PUMICE = "pumice";
        String VAPOR_SPOUT = "vapor_spout";

        // Mercury Natural
        String MERCURY_REGOLITH = "mercury_regolith";
        String MERCURY_COMPACTED_REGOLITH = "mercury_compacted_regolith";
        String MERCURY_FROST_REGOLITH = "mercury_frost_regolith";
        String MERCURY_HOLLOW_DEPOSIT = "mercury_hollow_deposit";
        String MERCURY_BASALT = "mercury_basalt";
        String MERCURY_SHOCK_BRECCIA = "mercury_shock_breccia";
        String MERCURY_GRAPHITE_ROCK = "mercury_graphite_rock";
        String MERCURY_BASALT_BRICK = "mercury_basalt_brick";

        // Mercury Ore
        String MERCURY_ALUMINUM_ORE = "mercury_aluminum_ore";
        String MERCURY_COPPER_ORE = "mercury_copper_ore";
        String MERCURY_TITANIUM_ORE = "mercury_titanium_ore";
        String MERCURY_NATIVE_IRON_ORE = "mercury_native_iron_ore";
        String MERCURY_GRAPHITE_ORE = "mercury_graphite_ore";
        String MERCURY_SULFIDE_ORE = "mercury_sulfide_ore";

        // Jupiter Hyperbaric Core & Exotic Ore
        String JUPITER_METALLIC_HYDROGEN_ROCK = "jupiter_metallic_hydrogen_rock";
        String JUPITER_CORE_BRECCIA = "jupiter_core_breccia";
        String JUPITER_PALLADIUM_ORE = "jupiter_palladium_ore";

        // Saturn Hyperbaric Core & Exotic Ore
        String SATURN_HELIUM_MANTLE_ROCK = "saturn_helium_mantle_rock";
        String SATURN_MAGNESIUM_ORE = "saturn_magnesium_ore";

        // Uranus Hyperbaric Core & Exotic Ore
        String URANUS_SUPERIONIC_MANTLE_ROCK = "uranus_superionic_mantle_rock";
        String URANUS_DIAMOND_BEARING_ROCK = "uranus_diamond_bearing_rock";
        String URANUS_URANIUM_ORE = "uranus_uranium_ore";

        // Neptune Hyperbaric Core
        String NEPTUNE_ABYSSAL_MANTLE_ROCK = "neptune_abyssal_mantle_rock";

        // Inner & Jovian Moons Natural & Ores (Phase 3)
        String PHOBOS_REGOLITH = "phobos_regolith";
        String PHOBOS_ROCK = "phobos_rock";
        String PHOBOS_BRECCIA = "phobos_breccia";
        String PHOBOS_SLATE = "phobos_slate";
        String PHOBOS_GRAPHITE_ORE = "phobos_graphite_ore";
        String PHOBOS_IRON_ORE = "phobos_iron_ore";

        String DEIMOS_REGOLITH = "deimos_regolith";
        String DEIMOS_ROCK = "deimos_rock";
        String DEIMOS_SLATE = "deimos_slate";
        String DEIMOS_SILICON_ORE = "deimos_silicon_ore";
        String DEIMOS_ALUMINUM_ORE = "deimos_aluminum_ore";
        String DEIMOS_IRON_ORE = "deimos_iron_ore";

        String IO_SULFUR_CRUST = "io_sulfur_crust";
        String IO_VOLCANIC_ROCK = "io_volcanic_rock";
        String IO_SILICATE_BASALT = "io_silicate_basalt";
        String IO_MAGMA_CRUST = "io_magma_crust";
        String IO_PALLADIUM_ORE = "io_palladium_ore";
        String IO_SULFUR_ORE = "io_sulfur_ore";
        String IO_TITANIUM_ORE = "io_titanium_ore";

        String EUROPA_ICE_CRUST = "europa_ice_crust";
        String EUROPA_LINEAE_ICE = "europa_lineae_ice";
        String EUROPA_SEABED_ROCK = "europa_seabed_rock";
        String EUROPA_NIOBIUM_ORE = "europa_niobium_ore";
        String EUROPA_IRON_ORE = "europa_iron_ore";

        String GANYMEDE_SULCI_ROCK = "ganymede_sulci_rock";
        String GANYMEDE_REGIO_ROCK = "ganymede_regio_rock";
        String GANYMEDE_SLATE = "ganymede_slate";
        String GANYMEDE_NIOBIUM_ORE = "ganymede_niobium_ore";
        String GANYMEDE_TITANIUM_ORE = "ganymede_titanium_ore";
        String GANYMEDE_PALLADIUM_ORE = "ganymede_palladium_ore";

        String CALLISTO_CRUST = "callisto_crust";
        String CALLISTO_ROCK = "callisto_rock";
        String CALLISTO_VALHALLA_BRECCIA = "callisto_valhalla_breccia";
        String CALLISTO_IRON_ORE = "callisto_iron_ore";
        String CALLISTO_ALUMINUM_ORE = "callisto_aluminum_ore";
        String CALLISTO_NIOBIUM_ORE = "callisto_niobium_ore";
        // Phase 4 Outer Moons: Titan, Enceladus, Titania, Oberon, Triton
        String TITAN_THOLIN_SAND = "titan_tholin_sand";
        String TITAN_HYDROCARBON_CRUST = "titan_hydrocarbon_crust";
        String TITAN_WATER_ICE_ROCK = "titan_water_ice_rock";
        String TITAN_MAGNESIUM_ORE = "titan_magnesium_ore";
        String TITAN_IRON_ORE = "titan_iron_ore";
        String TITAN_SILICON_ORE = "titan_silicon_ore";

        String ENCELADUS_ICE_CRUST = "enceladus_ice_crust";
        String ENCELADUS_TIGER_STRIPE_ICE = "enceladus_tiger_stripe_ice";
        String ENCELADUS_SEABED_ROCK = "enceladus_seabed_rock";
        String ENCELADUS_MAGNESIUM_ORE = "enceladus_magnesium_ore";
        String ENCELADUS_NIOBIUM_ORE = "enceladus_niobium_ore";

        String TITANIA_ICE_SILICATE = "titania_ice_silicate";
        String TITANIA_FROST_CRUST = "titania_frost_crust";
        String TITANIA_CHASM_SLATE = "titania_chasm_slate";
        String TITANIA_URANIUM_ORE = "titania_uranium_ore";
        String TITANIA_LONSDALEITE_ORE = "titania_lonsdaleite_ore";
        String TITANIA_TITANIUM_ORE = "titania_titanium_ore";

        String OBERON_DARK_ROCK = "oberon_dark_rock";
        String OBERON_REDDISH_REGOLITH = "oberon_reddish_regolith";
        String OBERON_IMPACT_BRECCIA = "oberon_impact_breccia";
        String OBERON_URANIUM_ORE = "oberon_uranium_ore";
        String OBERON_NIOBIUM_ORE = "oberon_niobium_ore";

        String TRITON_NITROGEN_ICE = "triton_nitrogen_ice";
        String TRITON_CANTALOUPE_CRUST = "triton_cantaloupe_crust";
        String TRITON_CRYO_BASALT = "triton_cryo_basalt";
        String TRITON_SUPERIONIC_ORE = "triton_superionic_ore";
        String TRITON_XENON_CLATHRATE_ORE = "triton_xenon_clathrate_ore";

        // Ore
        String MARS_IRON_ORE = "mars_iron_ore";
        String MARS_TIN_ORE = "mars_tin_ore";
        String MARS_COPPER_ORE = "mars_copper_ore";
        String MARS_SILICON_ORE = "mars_silicon_ore";
        String MARS_ALUMINUM_ORE = "mars_aluminum_ore";
        String MARS_NIOBIUM_ORE = "mars_niobium_ore";
        String MARS_GOLD_ORE = "mars_gold_ore";
        String MARS_REDSTONE_ORE = "mars_redstone_ore";
        String MARS_TITANIUM_ORE = "mars_titanium_ore";
        String MARS_GRAPHITE_ORE = "mars_graphite_ore";
        String ASTEROID_IRON_ORE = "asteroid_iron_ore";
        String ASTEROID_NIOBIUM_ORE = "asteroid_niobium_ore";
        String ASTEROID_GOLD_ORE = "asteroid_gold_ore";
        String ASTEROID_GRAPHITE_ORE = "asteroid_graphite_ore";
        String ASTEROID_COPPER_ORE = "asteroid_copper_ore";
        String ASTEROID_REDSTONE_ORE = "asteroid_redstone_ore";
        String MOON_COPPER_ORE = "moon_copper_ore";
        String LUNASLATE_COPPER_ORE = "lunaslate_copper_ore";
        String MOON_ALUMINUM_ORE = "moon_aluminum_ore";
        String MOON_SILICON_ORE = "moon_silicon_ore";
        String MOON_ILMENITE_ORE = "moon_ilmenite_ore";
        String MOON_NIOBIUM_ORE = "moon_niobium_ore";
        String MOON_GOLD_ORE = "moon_gold_ore";
        String MOON_REDSTONE_ORE = "moon_redstone_ore";
        String MOON_IRON_ORE = "moon_iron_ore";
        String VENUS_COPPER_ORE = "venus_copper_ore";
        String VENUS_IRON_ORE = "venus_iron_ore";
        String VENUS_NIOBIUM_ORE = "venus_niobium_ore";
        String VENUS_GOLD_ORE = "venus_gold_ore";
        String VENUS_REDSTONE_ORE = "venus_redstone_ore";
        String VENUS_SILICON_ORE = "venus_silicon_ore";
        String VENUS_TITANIUM_ORE = "venus_titanium_ore";
        String MERCURY_NIOBIUM_ORE = "mercury_niobium_ore";
        String MERCURY_GOLD_ORE = "mercury_gold_ore";
        String MERCURY_LEAD_ORE = "mercury_lead_ore";
        String SILICON_ORE = "silicon_ore";
        String DEEPSLATE_SILICON_ORE = "deepslate_silicon_ore";
        String TIN_ORE = "tin_ore";
        String DEEPSLATE_TIN_ORE = "deepslate_tin_ore";
        String MOON_TIN_ORE = "moon_tin_ore";
        String LUNASLATE_TIN_ORE = "lunaslate_tin_ore";
        String ASTEROID_ALUMINUM_ORE = "asteroid_aluminum_ore";
        String ASTEROID_SILICON_ORE = "asteroid_silicon_ore";
        String VENUS_TIN_ORE = "venus_tin_ore";
        String ALUMINUM_ORE = "aluminum_ore";
        String DEEPSLATE_ALUMINUM_ORE = "deepslate_aluminum_ore";
        String NIOBIUM_ORE = "niobium_ore";
        String DEEPSLATE_NIOBIUM_ORE = "deepslate_niobium_ore";
        String VENUS_ALUMINUM_ORE = "venus_aluminum_ore";
        String MOON_CHEESE_ORE = "moon_cheese_ore";
        String LUNAR_SAPPHIRE_ORE = "lunar_sapphire_ore";
        String DESH_ORE = "desh_ore";
        String ILMENITE_ORE = "ilmenite_ore";
        String GALENA_ORE = "galena_ore";
        String SOLAR_ORE = "solar_ore";

        // Solid Blocks
        String SILICON_BLOCK = "silicon_block";
        String METEORIC_IRON_BLOCK = "meteoric_iron_block";
        String DESH_BLOCK = "desh_block";
        String ALUMINUM_BLOCK = "aluminum_block";
        String TIN_BLOCK = "tin_block";
        String TITANIUM_BLOCK = "titanium_block";
        String LEAD_BLOCK = "lead_block";
        String NIOBIUM_BLOCK = "niobium_block";
        String FERRONIOBIUM_BLOCK = "ferroniobium_block";
        String PALLADIUM_BLOCK = "palladium_block";
        String MAGNESIUM_BLOCK = "magnesium_block";
        String URANIUM_BLOCK = "uranium_block";
        String LONSDALEITE_BLOCK = "lonsdaleite_block";
        String LUNAR_SAPPHIRE_BLOCK = "lunar_sapphire_block";
        String OLIVINE_BLOCK = "olivine_block";
        String RAW_METEORIC_IRON_BLOCK = "raw_meteoric_iron_block";
        String RAW_DESH_BLOCK = "raw_desh_block";
        String RAW_ALUMINUM_BLOCK = "raw_aluminum_block";
        String RAW_TIN_BLOCK = "raw_tin_block";
        String RAW_TITANIUM_BLOCK = "raw_titanium_block";
        String RAW_LEAD_BLOCK = "raw_lead_block";
        String RAW_NIOBIUM_BLOCK = "raw_niobium_block";
        String RAW_PALLADIUM_BLOCK = "raw_palladium_block";
        String RAW_MAGNESIUM_BLOCK = "raw_magnesium_block";
        String RAW_URANIUM_BLOCK = "raw_uranium_block";

        // Decorative BLocks
        String ALUMINUM_DECORATION = "aluminum_decoration";
        String BRONZE_DECORATION = "bronze_decoration";
        String COPPER_DECORATION = "copper_decoration";
        String IRON_DECORATION = "iron_decoration";
        String METEORIC_IRON_DECORATION = "meteoric_iron_decoration";
        String STEEL_DECORATION = "steel_decoration";
        String TIN_DECORATION = "tin_decoration";
        String TITANIUM_DECORATION = "titanium_decoration";
        String DARK_DECORATION = "dark_decoration";

        String IRON_GRATING = "iron_grating";
        String TIN_LADDER = "tin_ladder";
        String VACUUM_GLASS = "vacuum_glass";
        String CLEAR_VACUUM_GLASS = "vacuum_glass_clear";
        String STRONG_VACUUM_GLASS = "vacuum_glass_strong";
        String WALKWAY = "walkway";
        String WIRE_WALKWAY = "wire_walkway";
        String HEAVY_WIRE_WALKWAY = "heavy_wire_walkway";
        String FLUID_PIPE_WALKWAY = "fluid_pipe_walkway";

        String OLIVINE_GLASS = "olivine_glass";
        String OLIVINE_GLASS_PANE = "olivine_glass_pane";
        String MOON_GLASS = "moon_glass";
        String MOON_GLASS_PANE = "moon_glass_pane";

        String FLAG = "flag";

        //  Environment
        String GLOWSTONE_TORCH = "glowstone_torch";
        String GLOWSTONE_WALL_TORCH = "glowstone_wall_torch";
        String GLOWSTONE_LANTERN = "glowstone_lantern";
        String UNLIT_TORCH = "unlit_torch";
        String UNLIT_WALL_TORCH = "unlit_wall_torch";
        String UNLIT_LANTERN = "unlit_lantern";
        String UNLIT_SOUL_TORCH = "unlit_soul_torch";
        String UNLIT_SOUL_WALL_TORCH = "unlit_soul_wall_torch";
        String UNLIT_SOUL_LANTERN = "unlit_soul_lantern";
        String CAVERNOUS_VINES = "cavernous_vines";
        String CAVERNOUS_VINES_PLANT = "cavernous_vines_plant";
        String WEB_TORCH = "web_torch";
        String FALLEN_METEOR = "fallen_meteor";
        String SLIMELING_EGG = "slimeling_egg";
        String CREEPER_EGG = "creeper_egg";

        // Special
        String PARACHEST = "parachest";
        String SPACE_STATION_ARRIVAL = "space_station_arrival";
        String TREASURE_CHEST_TIER_1 = "treasure_chest_tier_1";
        String TREASURE_CHEST_TIER_2 = "treasure_chest_tier_2";
        String TREASURE_CHEST_TIER_3 = "treasure_chest_tier_3";
        String CRASHED_PROBE_BLOCK = "crashed_probe";

        // Moon Cheese
        String MOON_CHEESE_BLOCK = "moon_cheese_block";
        String MOON_CHEESE_LOG = "moon_cheese_log";
        String MOON_CHEESE_LEAVES = "moon_cheese_leaves";

        String MOON_CHEESE_WHEEL = "moon_cheese_wheel";
        String CANDLE_MOON_CHEESE_WHEEL = "candle_moon_cheese_wheel";
        String WHITE_CANDLE_MOON_CHEESE_WHEEL = "white_candle_moon_cheese_wheel";
        String ORANGE_CANDLE_MOON_CHEESE_WHEEL = "orange_candle_moon_cheese_wheel";
        String MAGENTA_CANDLE_MOON_CHEESE_WHEEL = "magenta_candle_moon_cheese_wheel";
        String LIGHT_BLUE_CANDLE_MOON_CHEESE_WHEEL = "light_blue_candle_moon_cheese_wheel";
        String YELLOW_CANDLE_MOON_CHEESE_WHEEL = "yellow_candle_moon_cheese_wheel";
        String LIME_CANDLE_MOON_CHEESE_WHEEL = "lime_candle_moon_cheese_wheel";
        String PINK_CANDLE_MOON_CHEESE_WHEEL = "pink_candle_moon_cheese_wheel";
        String GRAY_CANDLE_MOON_CHEESE_WHEEL = "gray_candle_moon_cheese_wheel";
        String LIGHT_GRAY_CANDLE_MOON_CHEESE_WHEEL = "light_gray_candle_moon_cheese_wheel";
        String CYAN_CANDLE_MOON_CHEESE_WHEEL = "cyan_candle_moon_cheese_wheel";
        String PURPLE_CANDLE_MOON_CHEESE_WHEEL = "purple_candle_moon_cheese_wheel";
        String BLUE_CANDLE_MOON_CHEESE_WHEEL = "blue_candle_moon_cheese_wheel";
        String BROWN_CANDLE_MOON_CHEESE_WHEEL = "brown_candle_moon_cheese_wheel";
        String GREEN_CANDLE_MOON_CHEESE_WHEEL = "green_candle_moon_cheese_wheel";
        String RED_CANDLE_MOON_CHEESE_WHEEL = "red_candle_moon_cheese_wheel";
        String BLACK_CANDLE_MOON_CHEESE_WHEEL = "black_candle_moon_cheese_wheel";

        // Liquids
        String FUEL = "fuel";
        String CRUDE_OIL = "crude_oil";
        String SULFURIC_ACID = "sulfuric_acid";
        String LIQUID_OXYGEN = "liquid_oxygen";
        String LIQUID_HYDROGEN = "liquid_hydrogen";
        String LIQUID_METHANE = "liquid_methane";
        String MONOPROPELLANT = "monopropellant";
        String LIQUID_XENON = "liquid_xenon";
        String LIQUID_N2O4 = "liquid_n2o4";
        String LIQUID_NITROGEN = "liquid_nitrogen";
        String LIQUID_HELIUM = "liquid_helium";
        String LIQUID_ARGON = "liquid_argon";
        String LIQUID_KRYPTON = "liquid_krypton";
        String PROPELLANT_GAS = "propellant_gas";

        // Machines
        String CIRCUIT_FABRICATOR = "circuit_fabricator";
        String COMPRESSOR = "compressor";
        String ELECTRIC_COMPRESSOR = "electric_compressor";
        String ELECTRIC_FURNACE = "electric_furnace";
        String ELECTRIC_ARC_FURNACE = "electric_arc_furnace";
        String INDUSTRIAL_ARC_FURNACE = "industrial_arc_furnace";
        String INDUSTRIAL_ROLLING_PRESS = "industrial_rolling_press";
        String INDUSTRIAL_MULTIBLOCK_PROXY = "industrial_multiblock_proxy";
        String METALLURGY_CORE = "metallurgy_core";
        String CHEMISTRY_CORE = "chemistry_core";
        String MACHINING_CORE = "machining_core";
        String PROPULSION_CORE = "propulsion_core";
        String SCIENCE_CORE = "science_core";
        String AEROSPACE_CHASSIS = "aerospace_chassis";
        String HEAVY_ENGINEERING_BLOCK = "heavy_engineering_block";
        String UNIVERSAL_IO_PORT = "universal_io_port";
        String ENERGY_IO_PORT = "energy_io_port";
        String FLUID_IO_PORT = "fluid_io_port";
        String ITEM_IO_PORT = "item_io_port";
        String REINFORCED_CHAMBER_GLASS = "reinforced_chamber_glass";
        String OXYGEN_COLLECTOR = "oxygen_collector";
        String OXYGEN_COMPRESSOR = "oxygen_compressor";
        String FOOD_CANNER = "food_canner";
        String OXYGEN_DECOMPRESSOR = "oxygen_decompressor";
        String OXYGEN_DETECTOR = "oxygen_detector";
        String OXYGEN_SEALER = "oxygen_sealer";
        String PRESSURE_GAUGE = "pressure_gauge";
        String KLAXON_ALARM = "klaxon_alarm";
        String TEMPORARY_SEALANT = "temporary_sealant";
        String BULKHEAD_DOOR = "bulkhead_door";
        String METEOR_DEFLECTOR = "meteor_deflector";
        String GRAVITY_NORMALIZER = "gravity_normalizer";
        String STATION_CONTROLLER = "station_controller";
        String DOCKING_PORT = "docking_port";
        String FLUID_PIPE = "fluid_pipe";
        String REFINERY = "refinery";
        String TERRAFORMER = "terraformer";
        String DECONSTRUCTOR = "deconstructor";
        String WATER_ELECTROLYZER = "water_electrolyzer";
        String METHANE_SYNTHESIZIER = "methane_synthesizer";
        String GAS_LIQUEFIER = "gas_liquefier";

        // Glass fluid pipes
        String GLASS_FLUID_PIPE = "glass_fluid_pipe";
        String WHITE_GLASS_FLUID_PIPE = "white_glass_fluid_pipe";
        String ORANGE_GLASS_FLUID_PIPE = "orange_glass_fluid_pipe";
        String MAGENTA_GLASS_FLUID_PIPE = "magenta_glass_fluid_pipe";
        String LIGHT_BLUE_GLASS_FLUID_PIPE = "light_blue_glass_fluid_pipe";
        String YELLOW_GLASS_FLUID_PIPE = "yellow_glass_fluid_pipe";
        String LIME_GLASS_FLUID_PIPE = "lime_glass_fluid_pipe";
        String PINK_GLASS_FLUID_PIPE = "pink_glass_fluid_pipe";
        String GRAY_GLASS_FLUID_PIPE = "gray_glass_fluid_pipe";
        String LIGHT_GRAY_GLASS_FLUID_PIPE = "light_gray_glass_fluid_pipe";
        String CYAN_GLASS_FLUID_PIPE = "cyan_glass_fluid_pipe";
        String PURPLE_GLASS_FLUID_PIPE = "purple_glass_fluid_pipe";
        String BLUE_GLASS_FLUID_PIPE = "blue_glass_fluid_pipe";
        String BROWN_GLASS_FLUID_PIPE = "brown_glass_fluid_pipe";
        String GREEN_GLASS_FLUID_PIPE = "green_glass_fluid_pipe";
        String RED_GLASS_FLUID_PIPE = "red_glass_fluid_pipe";
        String BLACK_GLASS_FLUID_PIPE = "black_glass_fluid_pipe";
        String SEALABLE_FLUID_PIPE = "sealable_fluid_pipe";
        String WHITE_SEALABLE_FLUID_PIPE = "white_sealable_fluid_pipe";
        String ORANGE_SEALABLE_FLUID_PIPE = "orange_sealable_fluid_pipe";
        String MAGENTA_SEALABLE_FLUID_PIPE = "magenta_sealable_fluid_pipe";
        String LIGHT_BLUE_SEALABLE_FLUID_PIPE = "light_blue_sealable_fluid_pipe";
        String YELLOW_SEALABLE_FLUID_PIPE = "yellow_sealable_fluid_pipe";
        String LIME_SEALABLE_FLUID_PIPE = "lime_sealable_fluid_pipe";
        String PINK_SEALABLE_FLUID_PIPE = "pink_sealable_fluid_pipe";
        String GRAY_SEALABLE_FLUID_PIPE = "gray_sealable_fluid_pipe";
        String LIGHT_GRAY_SEALABLE_FLUID_PIPE = "light_gray_sealable_fluid_pipe";
        String CYAN_SEALABLE_FLUID_PIPE = "cyan_sealable_fluid_pipe";
        String PURPLE_SEALABLE_FLUID_PIPE = "purple_sealable_fluid_pipe";
        String BLUE_SEALABLE_FLUID_PIPE = "blue_sealable_fluid_pipe";
        String BROWN_SEALABLE_FLUID_PIPE = "brown_sealable_fluid_pipe";
        String GREEN_SEALABLE_FLUID_PIPE = "green_sealable_fluid_pipe";
        String RED_SEALABLE_FLUID_PIPE = "red_sealable_fluid_pipe";
        String BLACK_SEALABLE_FLUID_PIPE = "black_sealable_fluid_pipe";

        // Pad Blocks
        String ROCKET_LAUNCH_PAD = "rocket_launch_pad";
        String REINFORCED_LAUNCH_PAD = "reinforced_launch_pad";
        String GANTRY_TRUSS = "gantry_truss";
        String GANTRY_CRANE_RAIL = "gantry_crane_rail";
        String PLATFORM_UPGRADE_SOCKET = "platform_upgrade_socket";
        String HANGAR_TERMINAL = "hangar_terminal";
        String PLATFORM_PROXY = "platform_proxy";
        String ROCKET_PART_COMMAND = "rocket_part_command";
        String ROCKET_PART_ENGINE = "rocket_part_engine";
        String ROCKET_PART_TANK = "rocket_part_tank";
        String ROCKET_PART_ADAPTER = "rocket_part_adapter";
        String ROCKET_PART_PAYLOAD = "rocket_part_payload";
        String ROCKET_PART_UTILITY = "rocket_part_utility";
        String ROCKET_PART_BOUNDS = "rocket_part_bounds";
        String FUEL_LOADER = "fuel_loader";
        String CARGO_LOADER = "cargo_loader";
        String CARGO_UNLOADER = "cargo_unloader";
        String LAUNCH_CONTROLLER = "launch_controller";
        String LANDING_PAD_TERMINAL = "landing_pad_terminal";
        String VEHICLE_PAD_TERMINAL = "vehicle_pad_terminal";

        // Space Base
        String HYDRAULIC_PLATFORM = "hydraulic_platform";
        String MAGNETIC_CRAFTING_TABLE = "magnetic_crafting_table";
        String ROCKET_WORKBENCH = "rocket_workbench";
        String AIR_LOCK_FRAME = "air_lock_frame";
        String AIR_LOCK_CONTROLLER = "air_lock_controller";
        String AIR_LOCK_SEAL = "air_lock_seal";
        String CHROMATIC_APPLICATOR = "chromatic_applicator";
        String DISPLAY_SCREEN = "display_screen";
        String TELEMETRY_UNIT = "telemetry_unit";
        String COMMUNICATIONS_DISH = "communications_dish";
        String ARC_LAMP = "arc_lamp";
        String SPIN_THRUSTER = "spin_thruster";
        String CRYOGENIC_CHAMBER = "cryogenic_chamber";
        String CRYOGENIC_CHAMBER_PART = "cryogenic_chamber_part";
        String ASTRO_MINER_BASE = "astro_miner_base";
        String SHORT_RANGE_TELEPAD = "short_range_telepad";
        String PLAYER_TRANSPORT_TUBE = "player_transport_tube";
        String HYPERLOOP = "hyperloop";

        // Power
        String BASIC_SOLAR_PANEL = "basic_solar_panel";
        String SOLAR_PANEL_PART = "solar_panel_part";
        String ADVANCED_SOLAR_PANEL = "advanced_solar_panel";
        String COAL_GENERATOR = "coal_generator";
        String GEOTHERMAL_GENERATOR = "geothermal_generator";
        String REGOLITH_THERMAL_DESORBER = "regolith_thermal_desorber";
        String ISOTOPIC_CENTRIFUGE = "isotopic_centrifuge";
        String HELIUM3_FUSION_REACTOR = "helium3_fusion_reactor";
        String FUSION_CELL_SYNTHESIZER = "fusion_cell_synthesizer";
        String VACUUM_METALLURGIC_INFUSER = "vacuum_metallurgic_infuser";
        String CHEMICAL_LEACHING_PLANT = "chemical_leaching_plant";
        String COMPOSITE_AUTOCLAVE = "composite_autoclave";
        String ELECTROLYTIC_SEPARATOR = "electrolytic_separator";
        String WATER_PURIFIER = "water_purifier";
        String STATION_WATER_MONITOR = "station_water_monitor";
        String WATER_TANK = "water_tank";
        String CRYOGENIC_GAS_PLANT = "cryogenic_gas_plant";
        String SABATIER_CHEMICAL_REACTOR = "sabatier_chemical_reactor";
        String AERO_REFURBISHMENT_BENCH = "aero_refurbishment_bench";
        String RESEARCH_WORKBENCH = "research_workbench";
        String OBSERVATORY_TELESCOPE = "observatory_telescope";
        String GEOLOGICAL_ANALYZER = "geological_analyzer";
        String ENVIRONMENTAL_TEST_CHAMBER = "environmental_test_chamber";
        String ZERO_G_RESEARCH_CHAMBER = "zero_g_research_chamber";
        String AEROSPACE_RD_TERMINAL = "aerospace_rd_terminal";
        String RESEARCH_DATA_LINK = "research_data_link";
        String TELEMETRY_ANALYZER = "telemetry_analyzer";
        String FUSION_REACTOR_CASING = "fusion_reactor_casing";
        String FUSION_MAGNET_COIL = "fusion_magnet_coil";
        String FUSION_PLASMA_GLASS = "fusion_plasma_glass";
        String ENERGY_STORAGE_MODULE = "energy_storage_module";
        String ENERGY_STORAGE_CLUSTER = "energy_storage_cluster";
        String ALUMINUM_WIRE = "aluminum_wire";
        String HEAVY_ALUMINUM_WIRE = "heavy_aluminum_wire";
        String SWITCHABLE_ALUMINUM_WIRE = "switchable_aluminum_wire";
        String SEALABLE_ALUMINUM_WIRE = "sealable_aluminum_wire";
        String HEAVY_SEALABLE_ALUMINUM_WIRE = "heavy_sealable_aluminum_wire";
        String BEAM_REFLECTOR = "beam_reflector";
        String BEAM_RECEIVER = "beam_receiver";
        String SOLAR_ARRAY_MODULE = "solar_array_module";
        String OXYGEN_DISTRIBUTOR_BUBBLE_DUMMY_BLOCK = "oxygen_distributor_bubble_dummy_block";
        String LUNAR_CARTOGRAPHY_TABLE = "lunar_cartography_table";
        String OXYGEN_STORAGE_MODULE = "oxygen_storage_module";
        String MOON_DIRT_PATH = "moon_dirt_path";
        String CANNED_FOOD = "canned_food";

        String MOON_WEED = "moon_weed";
        String MOON_SHRUBS = "moon_shrubs";
        String MOON_MOSS = "moon_moss";
        String MOON_TANGLE = "moon_tangle";
        String METEORIC_IRON_DOOR = "meteoric_iron_door";
        String BUDDING_OLIVINE = "budding_olivine";
    }

    interface Fluid {
        String CRUDE_OIL_FLOWING = "crude_oil_flowing";
        String CRUDE_OIL_STILL = "crude_oil_still";
        String FUEL_FLOWING = "fuel_flowing";
        String FUEL_STILL = "fuel_still";
        String BACTERIAL_ACID_FLOWING = "bacterial_acid_flowing";
        String BACTERIAL_ACID_STILL = "bacterial_acid_still";
        String SULFURIC_ACID_FLOWING = "sulfuric_acid_flowing";
        String SULFURIC_ACID_STILL = "sulfuric_acid_still";
        String LIQUID_OXYGEN_FLOWING = "liquid_oxygen_flowing";
        String LIQUID_OXYGEN_STILL = "liquid_oxygen_still";
        String LIQUID_HYDROGEN_FLOWING = "liquid_hydrogen_flowing";
        String LIQUID_HYDROGEN_STILL = "liquid_hydrogen_still";
        String LIQUID_METHANE_FLOWING = "liquid_methane_flowing";
        String LIQUID_METHANE_STILL = "liquid_methane_still";
        String MONOPROPELLANT_FLOWING = "monopropellant_flowing";
        String MONOPROPELLANT_STILL = "monopropellant_still";
        String LIQUID_XENON_FLOWING = "liquid_xenon_flowing";
        String LIQUID_XENON_STILL = "liquid_xenon_still";
        String LIQUID_N2O4_FLOWING = "liquid_n2o4_flowing";
        String LIQUID_N2O4_STILL = "liquid_n2o4_still";
        String LIQUID_NITROGEN_FLOWING = "liquid_nitrogen_flowing";
        String LIQUID_NITROGEN_STILL = "liquid_nitrogen_still";
        String LIQUID_HELIUM_FLOWING = "liquid_helium_flowing";
        String LIQUID_HELIUM_STILL = "liquid_helium_still";
        String LIQUID_ARGON_FLOWING = "liquid_argon_flowing";
        String LIQUID_ARGON_STILL = "liquid_argon_still";
        String LIQUID_KRYPTON_FLOWING = "liquid_krypton_flowing";
        String LIQUID_KRYPTON_STILL = "liquid_krypton_still";
        String OXYGEN_GAS = "oxygen_gas";
        String LIQUID_OXYGEN = "liquid_oxygen";

        static ResourceLocation fluidId(String s) {
            return Constant.id("block/fluid/" + s);
        }
    }

    interface Item {
        String ITEM_GROUP_CANS = "cans";
        String ITEM_GROUP = "items";
        String SILICON = "silicon";
        String EMPTY_CAN = "empty_can";
        String CANNED_FOOD = "canned_food";
        String CANNED_FOOD_LABEL = "canned_food_label";
        String RAW_SILICON = "raw_silicon";
        String RAW_METEORIC_IRON = "raw_meteoric_iron";
        String METEORIC_IRON_INGOT = "meteoric_iron_ingot";
        String METEORIC_IRON_NUGGET = "meteoric_iron_nugget";
        String RAW_DESH = "raw_desh";
        String DESH_INGOT = "desh_ingot";
        String DESH_NUGGET = "desh_nugget";
        String RAW_LEAD = "raw_lead";
        String LEAD_INGOT = "lead_ingot";
        String LEAD_NUGGET = "lead_nugget";
        String RAW_ALUMINUM = "raw_aluminum";
        String ALUMINUM_INGOT = "aluminum_ingot";
        String ALUMINUM_NUGGET = "aluminum_nugget";
        String RAW_TIN = "raw_tin";
        String TIN_INGOT = "tin_ingot";
        String TIN_NUGGET = "tin_nugget";
        String RAW_TITANIUM = "raw_titanium";
        String TITANIUM_INGOT = "titanium_ingot";
        String TITANIUM_NUGGET = "titanium_nugget";
        String RAW_NIOBIUM = "raw_niobium";
        String NIOBIUM_OXIDE = "niobium_oxide";
        String FERRONIOBIUM_INGOT = "ferroniobium_ingot";
        String NIOBIUM_INGOT = "niobium_ingot";
        String NIOBIUM_NUGGET = "niobium_nugget";
        String STEEL_INGOT = "steel_ingot";
        String BRONZE_INGOT = "bronze_ingot";
        String LUNAR_SAPPHIRE = "lunar_sapphire";
        String OLIVINE_SHARD = "olivine_shard";
        String DESH_STICK = "desh_stick";
        String CARBON_FRAGMENTS = "carbon_fragments";
        String SOLAR_DUST = "solar_dust";
        String BASIC_WAFER = "basic_wafer";
        String ADVANCED_WAFER = "advanced_wafer";
        String BEAM_CORE = "beam_core";
        String CARBON_WATER_FILTER = "carbon_water_filter";
        String COMPOSITE_RO_FILTER = "composite_ro_filter";
        String ADVANCED_CERAMIC_FILTER = "advanced_ceramic_filter";
        String CANVAS = "canvas";
        String COMPRESSED_ALUMINUM = "compressed_aluminum";
        String COMPRESSED_COPPER = "compressed_copper";
        String COMPRESSED_TIN = "compressed_tin";
        String COMPRESSED_BRONZE = "compressed_bronze";
        String COMPRESSED_IRON = "compressed_iron";
        String COMPRESSED_STEEL = "compressed_steel";
        String COMPRESSED_METEORIC_IRON = "compressed_meteoric_iron";
        String COMPRESSED_DESH = "compressed_desh";
        String COMPRESSED_LEAD = "compressed_lead";
        String COMPRESSED_TITANIUM = "compressed_titanium";
        String COMPRESSED_FERRONIOBIUM = "compressed_ferroniobium";
        String COMPRESSED_NIOBIUM = "compressed_niobium";
        String SUPERCONDUCTING_COIL = "superconducting_coil";
        String RAW_PALLADIUM = "raw_palladium";
        String PALLADIUM_INGOT = "palladium_ingot";
        String COMPRESSED_PALLADIUM = "compressed_palladium";
        String METALLIC_HYDROGEN_CELL = "metallic_hydrogen_cell";
        String RAW_MAGNESIUM = "raw_magnesium";
        String MAGNESIUM_INGOT = "magnesium_ingot";
        String COMPRESSED_MAGNESIUM = "compressed_magnesium";
        String HELIUM3_CELL = "helium3_cell";
        String HELIUM3_FUSION_CELL = "helium3_fusion_cell";
        String LONSDALEITE_GEM = "lonsdaleite_gem";
        String RAW_URANIUM = "raw_uranium";
        String URANIUM_INGOT = "uranium_ingot";
        String SUPERIONIC_ICE_CRYSTAL = "superionic_ice_crystal";
        String CARBON_FIBER_PLATE = "carbon_fiber_plate";
        String ABLATIVE_HEAT_TILE = "ablative_heat_tile";
        String SOFI_INSULATION = "sofi_insulation";
        String FLUID_MANIPULATOR = "fluid_manipulator";
        String OXYGEN_CONCENTRATOR = "oxygen_concentrator";
        String OXYGEN_FAN = "oxygen_fan";
        String OXYGEN_VENT = "oxygen_vent";
        String SENSOR_LENS = "sensor_lens";
        String BLUE_SOLAR_WAFER = "blue_solar_wafer";
        String SINGLE_SOLAR_MODULE = "single_solar_module";
        String FULL_SOLAR_PANEL = "full_solar_panel";
        String SOLAR_ARRAY_WAFER = "solar_array_wafer";
        String SOLAR_ARRAY_PANEL = "solar_array_panel";
        String STEEL_POLE = "steel_pole";
        String COPPER_CANISTER = "copper_canister";
        String TIN_CANISTER = "tin_canister";
        String THERMAL_CLOTH = "thermal_cloth";
        String ISOTHERMAL_FABRIC = "isothermal_fabric";
        String ATMOSPHERIC_VALVE = "atmospheric_valve";
        String AMBIENT_THERMAL_CONTROLLER = "ambient_thermal_controller";
        String THERMAL_HEATING_COIL = "thermal_heating_coil";
        String ACTUATOR_MODULE = "actuator_module";
        String AEROSPACE_REPAIR_KIT = "aerospace_repair_kit";
        String LEAK_DETECTOR = "leak_detector";
        String EMERGENCY_SEALANT = "emergency_sealant";
        String EM_SHIELDING_UPGRADE = "em_shielding_upgrade";
        String LIQUID_CANISTER = "liquid_canister";
        //FOOD
        String MOON_CHEESE_WHEEL = "moon_cheese_wheel";
        String MOON_CHEESE_CURD = "moon_cheese_curd";
        String MOON_CHEESE_SLICE = "moon_cheese_slice";
        String CRACKER = "cracker";
        String CHEESE_CRACKER = "cheese_cracker";
        String BURGER_BUN = "burger_bun";
        String GROUND_BEEF = "ground_beef";
        String BEEF_PATTY = "beef_patty";
        String CHEESEBURGER = "cheeseburger";
        //ROCKET PARTS
        String TIER_1_HEAVY_DUTY_PLATE = "heavy_plating";
        String TIER_2_HEAVY_DUTY_PLATE = "heavy_plating_t2";
        String TIER_3_HEAVY_DUTY_PLATE = "heavy_plating_t3";
        //THROWABLE METEOR CHUNKS
        String THROWABLE_METEOR_CHUNK = "throwable_meteor_chunk";
        String HOT_THROWABLE_METEOR_CHUNK = "hot_throwable_meteor_chunk";
        //ARMOR
        String HEAVY_DUTY_HELMET = "heavy_duty_helmet";
        String HEAVY_DUTY_CHESTPLATE = "heavy_duty_chestplate";
        String HEAVY_DUTY_LEGGINGS = "heavy_duty_leggings";
        String HEAVY_DUTY_BOOTS = "heavy_duty_boots";
        String DESH_HELMET = "desh_helmet";
        String DESH_CHESTPLATE = "desh_chestplate";
        String DESH_LEGGINGS = "desh_leggings";
        String DESH_BOOTS = "desh_boots";
        String TITANIUM_HELMET = "titanium_helmet";
        String TITANIUM_CHESTPLATE = "titanium_chestplate";
        String TITANIUM_LEGGINGS = "titanium_leggings";
        String TITANIUM_BOOTS = "titanium_boots";
        String SENSOR_GLASSES = "sensor_glasses";
        String AEROSPACE_VISOR = "aerospace_visor";
        // SPACE SUITS (DUAL-LINE: 2 IVA + 4 EVA)
        String IVA_FLIGHT_HELMET = "iva_flight_helmet";
        String IVA_FLIGHT_CHESTPLATE = "iva_flight_chestplate";
        String IVA_FLIGHT_LEGGINGS = "iva_flight_leggings";
        String IVA_FLIGHT_BOOTS = "iva_flight_boots";
        String IVA_ATMOS_HELMET = "iva_atmos_helmet";
        String IVA_ATMOS_CHESTPLATE = "iva_atmos_chestplate";
        String IVA_ATMOS_LEGGINGS = "iva_atmos_leggings";
        String IVA_ATMOS_BOOTS = "iva_atmos_boots";
        String EVA_ORBITAL_HELMET = "eva_orbital_helmet";
        String EVA_ORBITAL_CHESTPLATE = "eva_orbital_chestplate";
        String EVA_ORBITAL_LEGGINGS = "eva_orbital_leggings";
        String EVA_ORBITAL_BOOTS = "eva_orbital_boots";
        String CRYO_THERMAL_HELMET = "cryo_thermal_helmet";
        String CRYO_THERMAL_CHESTPLATE = "cryo_thermal_chestplate";
        String CRYO_THERMAL_LEGGINGS = "cryo_thermal_leggings";
        String CRYO_THERMAL_BOOTS = "cryo_thermal_boots";
        String HYPERBARIC_HAZARD_HELMET = "hyperbaric_hazard_helmet";
        String HYPERBARIC_HAZARD_CHESTPLATE = "hyperbaric_hazard_chestplate";
        String HYPERBARIC_HAZARD_LEGGINGS = "hyperbaric_hazard_leggings";
        String HYPERBARIC_HAZARD_BOOTS = "hyperbaric_hazard_boots";
        String MK4_DEEP_SPACE_HELMET = "mk4_deep_space_helmet";
        String MK4_DEEP_SPACE_CHESTPLATE = "mk4_deep_space_chestplate";
        String MK4_DEEP_SPACE_LEGGINGS = "mk4_deep_space_leggings";
        String MK4_DEEP_SPACE_BOOTS = "mk4_deep_space_boots";
        // SPACE SUIT MODULES (GEAR INVENTORY SLOTS 8..11)
        String PRESSURE_SEAL_MK1 = "pressure_seal_mk1";
        String PRESSURE_SEAL_MK2 = "pressure_seal_mk2";
        String THERMAL_REGULATOR_MK1 = "thermal_regulator_mk1";
        String THERMAL_REGULATOR_MK2 = "thermal_regulator_mk2";
        String CRYO_HEATER_MODULE = "cryo_heater_module";
        String RADIATION_SHIELD_MK1 = "radiation_shield_mk1";
        String RADIATION_SHIELD_MK2 = "radiation_shield_mk2";
        String ACID_NEUTRALIZER_MODULE = "acid_neutralizer_module";
        String SUIT_CAPACITOR_MODULE = "suit_capacitor_module";
        // ANTI-RADIATION MEDICAL CONSUMABLES
        String ANTI_RADIATION_PILL = "anti_radiation_pill";
        String RAD_AWAY_INJECTOR = "rad_away_injector";
        //TOOLS + WEAPONS
        String HEAVY_DUTY_SWORD = "heavy_duty_sword";
        String HEAVY_DUTY_SHOVEL = "heavy_duty_shovel";
        String HEAVY_DUTY_PICKAXE = "heavy_duty_pickaxe";
        String HEAVY_DUTY_AXE = "heavy_duty_axe";
        String HEAVY_DUTY_HOE = "heavy_duty_hoe";

        String DESH_SWORD = "desh_sword";
        String DESH_SHOVEL = "desh_shovel";
        String DESH_PICKAXE = "desh_pickaxe";
        String DESH_AXE = "desh_axe";
        String DESH_HOE = "desh_hoe";

        String TITANIUM_SWORD = "titanium_sword";
        String TITANIUM_SHOVEL = "titanium_shovel";
        String TITANIUM_PICKAXE = "titanium_pickaxe";
        String TITANIUM_AXE = "titanium_axe";
        String TITANIUM_HOE = "titanium_hoe";

        String STANDARD_WRENCH = "standard_wrench";
        String TITANTIUM_UPGRADE_SMITHING_TEMPLATE = "titanium_upgrade_smithing_template";
        String BATTERY = "battery";
        String INFINITE_BATTERY = "infinite_battery";
        String ATOMIC_BATTERY = "atomic_battery";
        String RADIOISOTOPE_CORE = "radioisotope_core";
        String INFINITE_INDICATOR = "infinite_indicator";
        String FLUID_CANISTER = "fluid_canister";

        //Fluid buckets
        String CRUDE_OIL_BUCKET = "crude_oil_bucket";
        String FUEL_BUCKET = "fuel_bucket";
        String SULFURIC_ACID_BUCKET = "sulfuric_acid_bucket";
        String LIQUID_OXYGEN_BUCKET = "liquid_oxygen_bucket";
        String LIQUID_HYDROGEN_BUCKET = "liquid_hydrogen_bucket";
        String LIQUID_METHANE_BUCKET = "liquid_methane_bucket";
        String MONOPROPELLANT_BUCKET = "monopropellant_bucket";
        String LIQUID_XENON_BUCKET = "liquid_xenon_bucket";
        String LIQUID_N2O4_BUCKET = "liquid_n2o4_bucket";
        String LIQUID_NITROGEN_BUCKET = "liquid_nitrogen_bucket";
        String LIQUID_HELIUM_BUCKET = "liquid_helium_bucket";
        String LIQUID_ARGON_BUCKET = "liquid_argon_bucket";
        String LIQUID_KRYPTON_BUCKET = "liquid_krypton_bucket";

        // Chemical propellant feedstocks
        String SULFUR = "sulfur";
        String POLYMER_RESIN = "polymer_resin";
        String SRB_PROPELLANT_GRAIN = "srb_propellant_grain";

        //GC INVENTORY
        String PARACHUTE = "parachute";

        String OXYGEN_MASK = "oxygen_mask";
        String OXYGEN_GEAR = "oxygen_gear";

        String SHIELD_CONTROLLER = "shield_controller";
        String FREQUENCY_MODULE = "frequency_module";

        String SMALL_OXYGEN_TANK = "small_oxygen_tank";
        String MEDIUM_OXYGEN_TANK = "medium_oxygen_tank";
        String LARGE_OXYGEN_TANK = "large_oxygen_tank";
        String INFINITE_OXYGEN_TANK = "infinite_oxygen_tank";
        String EVA_RCS_TANK = "eva_rcs_tank";
        String INFINITE_RCS_TANK = "infinite_rcs_tank";
        String NITROGEN_TANK = "nitrogen_tank";

        String EMERGENCY_KIT = "emergency_kit";

        String THERMAL_PADDING_HELMET = "thermal_padding_helmet";
        String THERMAL_PADDING_CHESTPIECE = "thermal_padding_chestpiece";
        String THERMAL_PADDING_LEGGINGS = "thermal_padding_leggings";
        String THERMAL_PADDING_BOOTS = "thermal_padding_boots";

        String ISOTHERMAL_PADDING_HELMET = "isothermal_padding_helmet";
        String ISOTHERMAL_PADDING_CHESTPIECE = "isothermal_padding_chestpiece";
        String ISOTHERMAL_PADDING_LEGGINGS = "isothermal_padding_leggings";
        String ISOTHERMAL_PADDING_BOOTS = "isothermal_padding_boots";

        String ASTRO_MINER_SCHEMATIC = "astro_miner_schematic";

        String LEGACY_MUSIC_DISC_MARS = "legacy_music_disc_mars";
        String LEGACY_MUSIC_DISC_MIMAS = "legacy_music_disc_mimas";
        String LEGACY_MUSIC_DISC_ORBIT = "legacy_music_disc_orbit";
        String LEGACY_MUSIC_DISC_SPACERACE = "legacy_music_disc_spacerace";

        String STATION_CORE_MODULE = "station_core_module";
        String PART_SCHEMATIC_COMMAND = "part_schematic_command";
        String PART_SCHEMATIC_ENGINE = "part_schematic_engine";
        String PART_SCHEMATIC_TANK = "part_schematic_tank";
        String PART_SCHEMATIC_ADAPTER = "part_schematic_adapter";
        String PART_SCHEMATIC_PAYLOAD = "part_schematic_payload";
        String PART_SCHEMATIC_UTILITY = "part_schematic_utility";
        String MOON_TANGLE_FRUIT = "moon_tangle_fruit";
        String GRAPPLE_HOOK = "grapple_hook";

        // LABORATORY BENCH-SPECIFIC UPGRADES (ZERO OVERLAP)
        String OPTICAL_ACHROMAT_LENS = "optical_achromat_lens";
        String SAPPHIRE_CASSEGRAIN_MIRROR = "sapphire_cassegrain_mirror";
        String LONSDALEITE_PRIMARY_MIRROR = "lonsdaleite_primary_mirror";
        String EQUATORIAL_SIDEREAL_DRIVE = "equatorial_sidereal_drive";
        String ADAPTIVE_OPTICS_ACTUATOR = "adaptive_optics_actuator";
        String INFRARED_BOLOMETER_ARRAY = "infrared_bolometer_array";

        String PRECISION_VERNIER_CALIPER = "precision_vernier_caliper";
        String OPTICAL_BLUEPRINT_PROJECTOR = "optical_blueprint_projector";
        String CAD_HOLOGRAPHIC_STYLUS = "cad_holographic_stylus";

        String TUNABLE_DIODE_LASER = "tunable_diode_laser";
        String UV_EXCIMER_LASER = "uv_excimer_laser";
        String DIFFRACTION_GRATING_PRISM = "diffraction_grating_prism";
        String QUADRUPOLE_MASS_FILTER = "quadrupole_mass_filter";

        String TURBOMOLECULAR_VACUUM_PUMP = "turbomolecular_vacuum_pump";
        String HYPERBARIC_PISTON_MANIFOLD = "hyperbaric_piston_manifold";
        String REGENERATIVE_THERMAL_EXCHANGER = "regenerative_thermal_exchanger";
        String ABLATIVE_ACID_LINER = "ablative_acid_liner";

        String ELECTROMAGNETIC_STABILIZER_RING = "electromagnetic_stabilizer_ring";
        String SUPERCONDUCTING_CONFINEMENT_COIL = "superconducting_confinement_coil";
        String GYROSCOPIC_DAMPENING_GIMBAL = "gyroscopic_dampening_gimbal";
        String HELIUM_DILUTION_CRYOSTAT = "helium_dilution_cryostat";

        String LOW_NOISE_RF_AMPLIFIER = "low_noise_rf_amplifier";
        String DEEP_SPACE_KA_BAND_FEED = "deep_space_ka_band_feed";
        String PHASE_LOCKED_LOOP_MODULE = "phase_locked_loop_module";
        String LASER_COMM_TRANSPONDER = "laser_comm_transponder";

        String TELEMETRY_COPROCESSOR_CARD = "telemetry_coprocessor_card";
        String QUANTUM_ARCHIVE_CORE = "quantum_archive_core";

        String BLANK_DATA_DRIVE = "blank_data_drive";
        String RECORDED_DATA_DRIVE = "recorded_data_drive";
        String BLANK_SCHEMATIC_DISC = "blank_schematic_disc";
        String ORBITAL_SURVEY_MAP = "orbital_survey_map";
        String AEROSPACE_MANUAL = "aerospace_manual";
        String MULTIBLOCK_PREVIEW = "multiblock_blueprint";
    }

    interface Particle {
        String DRIPPING_CRUDE_OIL = "dripping_crude_oil";
        String FALLING_CRUDE_OIL = "falling_crude_oil";
        String DRIPPING_FUEL = "dripping_fuel";
        String FALLING_FUEL = "falling_fuel";
        String DRIPPING_SULFURIC_ACID = "dripping_sulfuric_acid";
        String FALLING_SULFURIC_ACID = "falling_sulfuric_acid";

        String CRYOGENIC_PARTICLE = "cryogenic_particle";
        String LANDER_FLAME = "lander_flame_particle";
        String SPARK = "spark";
        String LAUNCH_SMOKE = "launch_smoke";
        String LAUNCH_FLAME = "launch_flame";
        String LAUNCH_FLAME_LAUNCHED = "launch_flame_launched";
        String ACID_VAPOR_PARTICLE = "acid_vapor";
        String SPLASH_VENUS = "splash_venus";
        String DUST_STORM_MOTE = "dust_storm_mote";
        String CRYO_SQUALL_CRYSTAL = "cryo_squall_crystal";
        String ACID_RAIN_STREAK = "acid_rain_streak";
        String PLASMA_SPARK = "plasma_spark";
        String CEILING_DUST = "ceiling_dust";
    }

    interface ScreenTexture {
        ResourceLocation COAL_GENERATOR_SCREEN = id("textures/gui/coal_generator_screen.png");
        ResourceLocation GEOTHERMAL_GENERATOR_SCREEN = id("textures/gui/coal_generator_screen.png");
        ResourceLocation SOLAR_PANEL_SCREEN = id("textures/gui/solar_panel_screen.png");
        ResourceLocation REFINERY_SCREEN = id("textures/gui/refinery_screen.png");
        ResourceLocation REGOLITH_THERMAL_DESORBER_SCREEN = id("textures/gui/regolith_thermal_desorber_screen.png");
        ResourceLocation ISOTOPIC_CENTRIFUGE_SCREEN = id("textures/gui/isotopic_centrifuge_screen.png");
        ResourceLocation HELIUM3_FUSION_REACTOR_SCREEN = id("textures/gui/helium3_fusion_reactor_screen.png");
        ResourceLocation VACUUM_METALLURGIC_INFUSER_SCREEN = id("textures/gui/vacuum_metallurgic_infuser_screen.png");
        ResourceLocation CHEMICAL_LEACHING_PLANT_SCREEN = id("textures/gui/chemical_leaching_plant_screen.png");
        ResourceLocation COMPOSITE_AUTOCLAVE_SCREEN = id("textures/gui/composite_autoclave_screen.png");
        ResourceLocation ELECTROLYTIC_SEPARATOR_SCREEN = id("textures/gui/electrolytic_separator_screen.png");
        ResourceLocation SABATIER_CHEMICAL_REACTOR_SCREEN = id("textures/gui/sabatier_chemical_reactor_screen.png");
        ResourceLocation AERO_REFURBISHMENT_BENCH_SCREEN = id("textures/gui/aero_refurbishment_bench_screen.png");
        ResourceLocation RESEARCH_WORKBENCH_SCREEN = id("textures/gui/research_workbench_screen.png");
        ResourceLocation OBSERVATORY_TELESCOPE_SCREEN = id("textures/gui/observatory_telescope_screen.png");
        ResourceLocation GEOLOGICAL_ANALYZER_SCREEN = id("textures/gui/geological_analyzer_screen.png");
        ResourceLocation ENVIRONMENTAL_TEST_CHAMBER_SCREEN = id("textures/gui/environmental_test_chamber_screen.png");
        ResourceLocation ZERO_G_RESEARCH_CHAMBER_SCREEN = id("textures/gui/zero_g_research_chamber_screen.png");
        ResourceLocation AEROSPACE_RD_TERMINAL_SCREEN = id("textures/gui/aerospace_rd_terminal_screen.png");
        ResourceLocation RESEARCH_DATA_LINK_SCREEN = id("textures/gui/research_data_link_screen.png");
        ResourceLocation TELEMETRY_ANALYZER_SCREEN = id("textures/gui/telemetry_analyzer_screen.png");
        ResourceLocation ENERGY_STORAGE_MODULE_SCREEN = id("textures/gui/energy_storage_module_screen.png");
        ResourceLocation OXYGEN_COLLECTOR_SCREEN = id("textures/gui/oxygen_collector_screen.png");
        ResourceLocation ROCKET_SELECTION = id("textures/gui/rocket_part_selection.png");

        ResourceLocation PLAYER_INVENTORY_SCREEN = id("textures/gui/player_inventory_screen.png");
        ResourceLocation PET_INVENTORY_SCREEN = id("textures/gui/pet_inventory_screen.png");
        ResourceLocation ROCKET_INVENTORY = id("textures/gui/rocket.png");
        ResourceLocation WARNING_SIGN = id("textures/gui/warning.png");

        ResourceLocation OXYGEN_COMPRESSOR_SCREEN = id("textures/gui/oxygen_compressor_screen.png");
        ResourceLocation OXYGEN_DETECTOR_SCREEN = id("textures/gui/oxygen_detector_screen.png");
        ResourceLocation OXYGEN_STORAGE_MODULE_SCREEN = id("textures/gui/oxygen_storage_module_screen.png");
        ResourceLocation OXYGEN_SEALER_SCREEN = id("textures/gui/oxygen_sealer_screen.png");
        ResourceLocation FUEL_LOADER_SCREEN = id("textures/gui/fuel_loader_screen.png");
        ResourceLocation CARGO_LOADER_SCREEN = id("textures/gui/cargo_loader_screen.png");
        ResourceLocation CARGO_UNLOADER_SCREEN = id("textures/gui/cargo_unloader_screen.png");
        ResourceLocation LAUNCH_CONTROLLER_SCREEN = id("textures/gui/launch_controller_screen.png");
        ResourceLocation SOLAR_PANEL_DAY = id("textures/gui/solar_panel/day.png");
        ResourceLocation SOLAR_PANEL_NIGHT = id("textures/gui/solar_panel/night.png");
        ResourceLocation SOLAR_PANEL_BLOCKED = id("textures/gui/solar_panel/blocked.png");

        int OXYGEN_TANK_WIDTH = 16;
        int OXYGEN_TANK_HEIGHT = 48;
    }

    interface CircuitFabricator {
        ResourceLocation SCREEN_TEXTURE = id("textures/gui/circuit_fabricator_screen.png");

        int DIAMOND_X = 38;
        int DIAMOND_Y = 29;
        int SILICON_X_1 = 38;
        int SILICON_Y_1 = 52;
        int SILICON_X_2 = 91;
        int SILICON_Y_2 = 27;
        int REDSTONE_X = 38;
        int REDSTONE_Y = 75;
        int INGREDIENT_X = 142;
        int INGREDIENT_Y = 29;
        int OUTPUT_X = 178;
        int OUTPUT_Y = 52;

        int PROGRESS_X = 48;
        int PROGRESS_Y = 23;
        int PROGRESS_WIDTH = 113;
        int PROGRESS_HEIGHT = 51;
        int PROGRESS_BACKGROUND_U = 128;
        int PROGRESS_BACKGROUND_V = 180;

        int RECIPE_VIEWER_X = 30;
        int RECIPE_VIEWER_Y = 16;
        int RECIPE_VIEWER_WIDTH = 139;
        int RECIPE_VIEWER_HEIGHT = 73;
    }

    interface Compressor {
        ResourceLocation SCREEN_TEXTURE = id("textures/gui/compressor_screen.png");

        int GRID_X = 17;
        int GRID_Y = 17;
        int OUTPUT_X = 143;
        int OUTPUT_Y = 36;

        int PROGRESS_X = 82;
        int PROGRESS_Y = 26;
        int PROGRESS_U = 178;
        int PROGRESS_V = 0;
        int PROGRESS_WIDTH = 52;
        int PROGRESS_HEIGHT = 24;
        int PROGRESS_BACKGROUND_U = PROGRESS_U;
        int PROGRESS_BACKGROUND_V = PROGRESS_HEIGHT + 1;

        int FIRE_X = 83;
        int FIRE_Y = 25;
        int FIRE_U = 242;
        int FIRE_V = 0;
        int FIRE_WIDTH = 14;
        int FIRE_HEIGHT = 14;

        int FUEL_X = FIRE_X;
        int FUEL_Y = FIRE_Y + 22;

        int RECIPE_VIEWER_X = 16;
        int RECIPE_VIEWER_Y = 16;
        int RECIPE_VIEWER_WIDTH = 148;
        int RECIPE_VIEWER_HEIGHT = 54;
    }

    interface ElectricCompressor {
        ResourceLocation SCREEN_TEXTURE = id("textures/gui/electric_compressor_screen.png");

        int GRID_X = 30;
        int GRID_Y = 17;
        int OUTPUT_X_1 = 148;
        int OUTPUT_Y_1 = 22;
        int OUTPUT_X_2 = 148;
        int OUTPUT_Y_2 = 48;

        int PROGRESS_X = 87;
        int PROGRESS_Y = 27;
        int PROGRESS_U = 204;
        int PROGRESS_V = 0;
        int PROGRESS_WIDTH = 52;
        int PROGRESS_HEIGHT = 25;
        int PROGRESS_BACKGROUND_U = PROGRESS_U;
        int PROGRESS_BACKGROUND_V = PROGRESS_HEIGHT + 1;

        int RECIPE_VIEWER_X = 29;
        int RECIPE_VIEWER_Y = 16;
        int RECIPE_VIEWER_WIDTH = 140;
        int RECIPE_VIEWER_HEIGHT = 54;
    }

    interface ElectricFurnace {
        ResourceLocation SCREEN_TEXTURE = id("textures/gui/electric_furnace_screen.png");

        int INPUT_X = 52;
        int INPUT_Y = 35;
        int OUTPUT_X = 113;
        int OUTPUT_Y = 35;

        int PROGRESS_X = 74;
        int PROGRESS_Y = 34;
        int PROGRESS_U = 177;
        int PROGRESS_V = 0;
        int PROGRESS_WIDTH = 30;
        int PROGRESS_HEIGHT = 16;
        int PROGRESS_BACKGROUND_U = 208;
        int PROGRESS_BACKGROUND_V = 0;

        int REI_X = 51;
        int REI_Y = 21;
        int REI_WIDTH = 83;
        int REI_HEIGHT = 39;

        int JEI_X = 51;
        int JEI_Y = 26;
        int JEI_WIDTH = 83;
        int JEI_HEIGHT = 34;

        int EMI_X = 51;
        int EMI_Y = 30;
        int EMI_WIDTH = 83;
        int EMI_HEIGHT = 38;
    }

    interface ElectricArcFurnace {
        ResourceLocation SCREEN_TEXTURE = id("textures/gui/electric_arc_furnace_screen.png");

        int INPUT_X = 44;
        int INPUT_Y = 35;
        int OUTPUT_X_1 = 108;
        int OUTPUT_Y_1 = 35;
        int OUTPUT_X_2 = 134;
        int OUTPUT_Y_2 = 35;

        int PROGRESS_X = 68;
        int PROGRESS_Y = 34;
        int PROGRESS_U = 177;
        int PROGRESS_V = 0;
        int PROGRESS_WIDTH = 26;
        int PROGRESS_HEIGHT = 16;
        int PROGRESS_BACKGROUND_U = 204;
        int PROGRESS_BACKGROUND_V = 0;

        int REI_X = 43;
        int REI_Y = 21;
        int REI_WIDTH = 112;
        int REI_HEIGHT = 39;

        int JEI_X = 43;
        int JEI_Y = 26;
        int JEI_WIDTH = 112;
        int JEI_HEIGHT = 34;

        int EMI_X = 43;
        int EMI_Y = 30;
        int EMI_WIDTH = 112;
        int EMI_HEIGHT = 38;
    }

    interface FoodCanner {
        ResourceLocation SCREEN_TEXTURE = id("textures/gui/food_canner_screen.png");

        int INPUT_X = 62;
        int INPUT_Y = 13;
        int CURRENT_X = 62;
        int CURRENT_Y = 40;
        int OUTPUT_X = 62;
        int OUTPUT_Y = 67;
        int GRID_X = 98;
        int GRID_Y = 13;

        int PROGRESS_X = 68;
        int PROGRESS_Y = 19;
        int PROGRESS_WIDTH = 29;
        int PROGRESS_HEIGHT = 57;
        int PROGRESS_BACKGROUND_U = 180;
        int PROGRESS_BACKGROUND_V = 80;

        int TRANSFER_INPUT = 9;
        int START_ROW_1 = TRANSFER_INPUT + 1;
        int START_ROW_2 = START_ROW_1 + 28;
        int SKIP_ROW_2 = START_ROW_2 + 9;
        int START_ROW_4 = START_ROW_2 + 21;
        int START_ROW_3 = START_ROW_4 + 27;
        int SKIP_ROW_3 = START_ROW_3 + 8;
        int FINAL_PROGRESS = START_ROW_3 + 21;
        int TRANSFER_OUTPUT = FINAL_PROGRESS + 7;
        int MAX_PROGRESS = TRANSFER_OUTPUT + 9;

        int[] ROW_ORDER = {0, 1, 3, 2};
        int[] ROW_PROGRESS = {START_ROW_1, START_ROW_2, START_ROW_3, START_ROW_4};

        int RECIPE_VIEWER_X = 61;
        int RECIPE_VIEWER_Y = 12;
        int RECIPE_VIEWER_WIDTH = 108;
        int RECIPE_VIEWER_HEIGHT = 72;
    }

    interface RocketWorkbench {
        ResourceLocation SCREEN_TEXTURE = id("textures/gui/rocket_workbench.png");

        int CENTER_X = 53;

        int SLOT_U = 200;
        int SLOT_V = 0;
        int SLOT_WIDTH = 18;
        int SLOT_HEIGHT = 18;

        int CHEST_X = 44;
        int CHEST_Y = 140;
        int CHEST_U = 178;
        int CHEST_V = 0;
        int CHEST_WIDTH = 20;
        int CHEST_HEIGHT = 20;

        int OUTPUT_X = 125;
        int OUTPUT_Y = 135;
        int OUTPUT_X_OFFSET = 9;
        int OUTPUT_Y_OFFSET = 9;
        int OUTPUT_U = 178;
        int OUTPUT_V = 126;
        int OUTPUT_WIDTH = 34;
        int OUTPUT_HEIGHT = 34;
        int OUTPUT_INNER_WIDTH = 24;
        int OUTPUT_INNER_HEIGHT = 24;

        int ROCKET_X = 133;
        int ROCKET_Y = 104;

        int PREVIEW_X = 100;
        int PREVIEW_Y = 26;
        int PREVIEW_U = 100;
        int PREVIEW_V = 26;
        int PREVIEW_WIDTH = 65;
        int PREVIEW_HEIGHT = 94;

        int PREVIEW_DARK_U = 178;
        int PREVIEW_DARK_V = 26;

        int RECIPE_VIEWER_X = 16;
        int RECIPE_VIEWER_Y = 26;
        int RECIPE_VIEWER_WIDTH = 149;
        int RECIPE_VIEWER_HEIGHT = 134;
    }

    interface CelestialScreen {
        ResourceLocation CELESTIAL_SELECTION = id("textures/gui/celestial_selection.png");
        ResourceLocation CELESTIAL_SELECTION_1 = id("textures/gui/celestial_selection_1.png");
        ResourceLocation SELECTION_CURSOR = id("textures/gui/selection_cursor.png");
        ResourceLocation CELESTIAL_SPACE_BG = id("textures/gui/celestial_space_bg.png");
        ResourceLocation CELESTIAL_SOLAR_CORONA = id("textures/gui/celestial_solar_corona.png");

        ResourceLocation SOL = id("sol");

        // String colours
        int BLACK = FastColor.ARGB32.color(255, 0, 0, 0);
        int GREY3 = FastColor.ARGB32.color(255, 120, 120, 120);
        int GREY4 = FastColor.ARGB32.color(255, 140, 140, 140);
        int GREY5 = FastColor.ARGB32.color(255, 150, 150, 150);
        int GREY6 = FastColor.ARGB32.color(255, 165, 165, 165);
        int WHITE = FastColor.ARGB32.color(255, 255, 255, 255);
        int RED = FastColor.ARGB32.color(255, 255, 0, 0);
        int RED3 = FastColor.ARGB32.color(255, 255, 100, 100);
        int GREEN = FastColor.ARGB32.color(255, 0, 255, 0);
        int GREEN1 = FastColor.ARGB32.color(255, 0, 255, 25);
        int BLUE = FastColor.ARGB32.color(255, 0, 153, 255);
        int YELLOW = FastColor.ARGB32.color(255, 255, 255, 0);

        int BORDER_EDGE_TOP_LEFT = FastColor.ARGB32.color(255, 40, 40, 40);
        int BORDER_EDGE_BOTTOM_RIGHT = FastColor.ARGB32.color(255, 80, 80, 80);
        int BORDER_GREY = FastColor.ARGB32.color(255, 100, 100, 100);
        int BORDER_Z = 799; // Just below text in toasts to prevent clipping

        int MAX_SPACE_STATION_NAME_LENGTH = 32;

        int SELECTION_CURSOR_U = 0;
        int SELECTION_CURSOR_V = 0;
        int SELECTION_CURSOR_SIZE = 64;

        int SIDE_PANEL_U = 0;
        int SIDE_PANEL_V = 0;
        int SIDE_PANEL_WIDTH = 95;
        int SIDE_PANEL_HEIGHT = 137;

        int CATALOG_U = 0;
        int CATALOG_V = 197;
        int CATALOG_WIDTH = 74;
        int CATALOG_HEIGHT = 11;

        int CATALOG_BACKING_U = 0;
        int CATALOG_BACKING_V = 221;
        int CATALOG_BACKING_WIDTH = 83;
        int CATALOG_BACKING_HEIGHT = 12;

        int ZOOM_INFO_TAB_U = 134;
        int ZOOM_INFO_TAB_V = 67;
        int ZOOM_INFO_TAB_WIDTH = 83;
        int ZOOM_INFO_TAB_HEIGHT = 38;

        int PROFILE_UPPER_TAB_U = 134;
        int PROFILE_UPPER_TAB_V = 0;
        int PROFILE_UPPER_TAB_WIDTH = 86;
        int PROFILE_UPPER_TAB_HEIGHT = 15;

        int PARENT_LABEL_U = 134;
        int PARENT_LABEL_V = 151;
        int PARENT_LABEL_WIDTH = 95;
        int PARENT_LABEL_HEIGHT = 41;

        int GRANDPARENT_LABEL_U = 134;
        int GRANDPARENT_LABEL_V = 193;
        int GRANDPARENT_LABEL_WIDTH = 93;
        int GRANDPARENT_LABEL_HEIGHT = 17;

        int SIDE_BUTTON_U = 134;
        int SIDE_BUTTON_V = 223;
        int SIDE_BUTTON_WIDTH = 92;
        int SIDE_BUTTON_HEIGHT = 12;

        int SIDE_BUTTON_GRADIENT_U = 0;
        int SIDE_BUTTON_GRADIENT_V = 234;
        int SIDE_BUTTON_GRADIENT_WIDTH = 86;
        int SIDE_BUTTON_GRADIENTn_HEIGHT = 20;

        int TOP_RIGHT_ACTION_BUTTON_U = 134;
        int TOP_RIGHT_ACTION_BUTTON_V = 211;
        int TOP_RIGHT_ACTION_BUTTON_WIDTH = 74;
        int TOP_RIGHT_ACTION_BUTTON_HEIGHT = 11;

        int TOPBAR_U = 134;
        int TOPBAR_V = 138;
        int TOPBAR_WIDTH = 94;
        int TOPBAR_HEIGHT = 12;

        int TOPBAR_SUB_U = 0;
        int TOPBAR_SUB_V = 209;
        int TOPBAR_SUB_WIDTH = 94;
        int TOPBAR_SUB_HEIGHT = 11;

        int CREATE_SS_PANEL_U = 0;
        int CREATE_SS_PANEL_V = 137;
        int CREATE_SS_PANEL_WIDTH = 93;
        int CREATE_SS_PANEL_HEIGHT = 47;
        int CREATE_SS_PANEL_CAP_U = 0;
        int CREATE_SS_PANEL_CAP_V = 185;
        int CREATE_SS_PANEL_CAP_WIDTH = 61;
        int CREATE_SS_PANEL_CAP_HEIGHT = 4;
        int CREATE_SS_PANEL_BUTTON_U = 134;
        int CREATE_SS_PANEL_BUTTON_V = 236;
        int CREATE_SS_PANEL_BUTTON_WIDTH = 93;
        int CREATE_SS_PANEL_BUTTON_HEIGHT = 12;
    }

    interface CelestialBody {
        ResourceLocation SOL = id("textures/gui/celestialbodies/sol.png");
        ResourceLocation SOL_OVERCAST = id("textures/gui/celestialbodies/sol_overcast.png");
        ResourceLocation SOL_FROM_MOON = id("textures/gui/celestialbodies/sol_from_moon.png");
        ResourceLocation MERCURY = id("textures/gui/celestialbodies/mercury.png");
        ResourceLocation VENUS = id("textures/gui/celestialbodies/venus.png");
        ResourceLocation EARTH = id("textures/gui/celestialbodies/earth.png");
        ResourceLocation SPACE_STATION = id("textures/gui/celestialbodies/space_station.png");
        ResourceLocation MOON = id("textures/gui/celestialbodies/moon.png");
        ResourceLocation MARS = id("textures/gui/celestialbodies/mars.png");
        ResourceLocation ASTEROID = id("textures/gui/celestialbodies/asteroid.png");
        ResourceLocation SATURN = id("textures/gui/celestialbodies/saturn.png");
        ResourceLocation SATURN_RINGS = id("textures/gui/celestialbodies/saturn_rings.png");
        ResourceLocation JUPITER = id("textures/gui/celestialbodies/jupiter.png");
        ResourceLocation CALLISTO = id("textures/gui/celestialbodies/callisto.png");
        ResourceLocation EUROPA = id("textures/gui/celestialbodies/europa.png");
        ResourceLocation GANYMEDE = id("textures/gui/celestialbodies/ganymede.png");
        ResourceLocation IO = id("textures/gui/celestialbodies/io.png");
        ResourceLocation URANUS = id("textures/gui/celestialbodies/uranus.png");
        ResourceLocation URANUS_RINGS = id("textures/gui/celestialbodies/uranus_rings.png");
        ResourceLocation NEPTUNE = id("textures/gui/celestialbodies/neptune.png");
        ResourceLocation PHOBOS = id("textures/gui/celestialbodies/phobos.png");
        ResourceLocation DEIMOS = id("textures/gui/celestialbodies/deimos.png");
        ResourceLocation CERES = id("textures/gui/celestialbodies/ceres.png");
        ResourceLocation PLUTO = id("textures/gui/celestialbodies/pluto.png");
        ResourceLocation CHARON = id("textures/gui/celestialbodies/charon.png");
        ResourceLocation ERIS = id("textures/gui/celestialbodies/eris.png");
        ResourceLocation HAUMEA = id("textures/gui/celestialbodies/haumea.png");
        ResourceLocation MAKEMAKE = id("textures/gui/celestialbodies/makemake.png");
        ResourceLocation KUIPER_BELT = id("textures/gui/celestialbodies/kuiper_belt.png");
        ResourceLocation HAUMEA_RINGS = id("textures/gui/celestialbodies/haumea_rings.png");
        ResourceLocation TITAN = id("textures/gui/celestialbodies/titan.png");
        ResourceLocation TRITON = id("textures/gui/celestialbodies/triton.png");
        ResourceLocation ENCELADUS = id("textures/gui/celestialbodies/enceladus.png");
        ResourceLocation OBERON = id("textures/gui/celestialbodies/oberon.png");
        ResourceLocation TITANIA = id("textures/gui/celestialbodies/titania.png");
        ResourceLocation RHEA = id("textures/gui/celestialbodies/rhea.png");
        ResourceLocation IAPETUS = id("textures/gui/celestialbodies/iapetus.png");
        ResourceLocation CHALOS = id("textures/gui/celestialbodies/chalos.png");
        ResourceLocation DIONA = id("textures/gui/celestialbodies/diona.png");
        ResourceLocation FRONOS = id("textures/gui/celestialbodies/fronos.png");
        ResourceLocation KOENTUS = id("textures/gui/celestialbodies/koentus.png");
        ResourceLocation LAZENDUS = id("textures/gui/celestialbodies/lazendus.png");
        ResourceLocation NIBIRU = id("textures/gui/celestialbodies/nibiru.png");
        ResourceLocation ASGARD = id("textures/gui/celestialbodies/asgard.png");
        ResourceLocation ASTROS = id("textures/gui/celestialbodies/astros.png");
        ResourceLocation ATHEON = id("textures/gui/celestialbodies/atheon.png");
        ResourceLocation CANDORA = id("textures/gui/celestialbodies/candora.png");
        ResourceLocation EDEN = id("textures/gui/celestialbodies/eden.png");
        ResourceLocation EXODUS = id("textures/gui/celestialbodies/exodus.png");
        ResourceLocation KRIFFUS = id("textures/gui/celestialbodies/kriffus.png");
        ResourceLocation NOVA = id("textures/gui/celestialbodies/nova.png");
        ResourceLocation OASIS = id("textures/gui/celestialbodies/oasis.png");
        ResourceLocation OLYMPUS = id("textures/gui/celestialbodies/olympus.png");
        ResourceLocation PANTHEON = id("textures/gui/celestialbodies/pantheon.png");
        ResourceLocation PRAEDYTH = id("textures/gui/celestialbodies/praedyth.png");
        ResourceLocation PSION6 = id("textures/gui/celestialbodies/psion6.png");
        ResourceLocation PURGOT = id("textures/gui/celestialbodies/purgot.png");
        ResourceLocation SOL_2 = id("textures/gui/celestialbodies/sol-2.png");
        ResourceLocation VEGA = id("textures/gui/celestialbodies/vega.png");
        ResourceLocation XANTHEON = id("textures/gui/celestialbodies/xantheon.png");
        ResourceLocation XATHIUS = id("textures/gui/celestialbodies/xathius.png");
        ResourceLocation ZOLLUS = id("textures/gui/celestialbodies/zollus.png");
    }

    interface CelestialOverlay {
        ResourceLocation EARTH = Constant.id("textures/gui/rocket/overworld_rocket_gui.png");
        ResourceLocation MOON = Constant.id("textures/gui/rocket/moon_rocket_gui.png");
        ResourceLocation MARS = Constant.id("textures/gui/rocket/mars_rocket_gui.png");
        ResourceLocation VENUS = Constant.id("textures/gui/rocket/venus_rocket_gui.png");
    }

    interface Skybox {
        ResourceLocation MOON_PHASES = ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");
        ResourceLocation SUN = ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
        ResourceLocation SUN_MOON = id("textures/environment/sun_moon.png");
        ResourceLocation SUN_VENUS = id("textures/environment/sun_venus.png");
        ResourceLocation SUN_ORBITAL = id("textures/gui/planets/orbitalsun.png");
        ResourceLocation SUN_ATMOSPHERIC = id("textures/gui/planets/atmosphericsun.png");
        ResourceLocation GALAXY = id("textures/gui/planets/galaxy.png");
        ResourceLocation EARTH = id("textures/environment/earth.png");
        ResourceLocation CLOUDS = id("textures/environment/clouds.png");
        ResourceLocation ATMOSPHERE = id("textures/environment/atmosphere.png");
    }

    interface SlotSprite {
        ResourceLocation ENERGY = id("slot/energy");
        ResourceLocation BUCKET = id("slot/bucket");
        ResourceLocation DIAMOND = ResourceLocation.withDefaultNamespace("item/empty_slot_diamond");
        ResourceLocation DUST = ResourceLocation.withDefaultNamespace("item/empty_slot_redstone_dust");
        ResourceLocation SILICON = id("slot/silicon");

        ResourceLocation OXYGEN_MASK = id("slot/oxygen_mask");
        ResourceLocation OXYGEN_GEAR = id("slot/oxygen_gear");
        ResourceLocation OXYGEN_TANK = id("slot/oxygen_tank");
        ResourceLocation FREQUENCY_MODULE = id("slot/frequency_module");
        ResourceLocation PARACHUTE = id("slot/parachute");
        ResourceLocation SHIELD_CONTROLLER = id("slot/shield_controller");
        ResourceLocation GENERIC_ACCESSORY = null;
        ResourceLocation THERMAL_HEAD = id("slot/thermal_helmet");
        ResourceLocation THERMAL_CHEST = id("slot/thermal_chestpiece");
        ResourceLocation THERMAL_PANTS = id("slot/thermal_leggings");
        ResourceLocation THERMAL_BOOTS = id("slot/thermal_boots");
        ResourceLocation SUIT_MODULE_PRESSURE = id("slot/suit_module_pressure");
        ResourceLocation SUIT_MODULE_THERMAL = id("slot/suit_module_thermal");
        ResourceLocation SUIT_MODULE_RADIATION = id("slot/suit_module_radiation");
        ResourceLocation SUIT_MODULE_AUXILIARY = id("slot/suit_module_auxiliary");
        ResourceLocation WOLF_ARMOR = id("slot/wolf_armor");

        ResourceLocation ROCKET_CONE = id("slot/rocket_cone");
        ResourceLocation ROCKET_PLATING = id("slot/rocket_plating");
        ResourceLocation ROCKET_BOOSTER = id("slot/rocket_booster");
        ResourceLocation ROCKET_FIN_LEFT = id("slot/rocket_fin_left");
        ResourceLocation ROCKET_FIN_RIGHT = id("slot/rocket_fin_right");
        ResourceLocation ROCKET_ENGINE = id("slot/rocket_engine");
        ResourceLocation CHEST = id("slot/chest");
        ResourceLocation FOOD_CAN = id("slot/food_can");
    }

    interface Entity {
        String MOON_VILLAGER = "moon_villager";
        String EVOLVED_ZOMBIE = "evolved_zombie";
        String EVOLVED_CREEPER = "evolved_creeper";
        String EVOLVED_SKELETON = "evolved_skeleton";
        String EVOLVED_SPIDER = "evolved_spider";
        String EVOLVED_ENDERMAN = "evolved_enderman";
        String EVOLVED_WITCH = "evolved_witch";
        String EVOLVED_PILLAGER = "evolved_pillager";
        String EVOLVED_EVOKER = "evolved_evoker";
        String EVOLVED_VINDICATOR = "evolved_vindicator";
        String T1_ROCKET = "t1_rocket";
        String ROCKET = "rocket";
        String LANDER = "lander";
        String BUGGY = "buggy";
        String PARACHEST = "parachest";
        String BUBBLE = "bubble";
        String GREY = "grey";
        String ARCH_GREY = "arch_grey";
        String RUMBLER = "rumbler";
        String OLI_GRUB = "oli_grub";
        String COMET_CUBE = "comet_cube";
        String GAZER = "gazer";
        String FALLING_METEOR = "falling_meteor";
        String SLIMELING = "slimeling";
        String GRAPPLE = "grapple";
        String MODULAR_ROCKET_FLIGHT = "modular_rocket_flight";
        String DETACHED_STAGE = "detached_stage";
    }

    interface SpawnEgg {
        String MOON_VILLAGER = "moon_villager_spawn_egg";
        String EVOLVED_ZOMBIE = "evolved_zombie_spawn_egg";
        String EVOLVED_CREEPER = "evolved_creeper_spawn_egg";
        String EVOLVED_SKELETON = "evolved_skeleton_spawn_egg";
        String EVOLVED_SPIDER = "evolved_spider_spawn_egg";
        String EVOLVED_ENDERMAN = "evolved_enderman_spawn_egg";
        String EVOLVED_WITCH = "evolved_witch_spawn_egg";
        String EVOLVED_PILLAGER = "evolved_pillager_spawn_egg";
        String EVOLVED_EVOKER = "evolved_evoker_spawn_egg";
        String EVOLVED_VINDICATOR = "evolved_vindicator_spawn_egg";
        String GREY = "grey_spawn_egg";
        String ARCH_GREY = "arch_grey_spawn_egg";
        String RUMBLER = "rumbler_spawn_egg";
        String OLI_GRUB = "oli_grub_spawn_egg";
        String COMET_CUBE = "comet_cube_spawn_egg";
        String GAZER = "gazer_spawn_egg";
        String SLIMELING = "slimeling_spawn_egg";
    }

    interface EntityTexture {
        String EVOLVED_SPIDER = "textures/entity/evolved/spider.png";
        String EVOLVED_SPIDER_EYES = "textures/entity/evolved/spider_eyes.png";
        String MOON_VILLAGER = "textures/entity/villager/moon_villager.png";
        String GREY = "textures/entity/grey.png";
        String ARCH_GREY = "textures/entity/arch_grey.png";
        String RUMBLER = "textures/entity/rumbler.png";
        String OLI_GRUB = "textures/entity/oli_grub.png";
        String COMET_CUBE = "textures/entity/comet_cube.png";
        String GAZER = "textures/entity/gazer.png";
        String LANDER = "textures/entity/lander.png";
        String SLIMELING = "textures/entity/slimeling.png";
    }

    interface GearTexture {
        String OXYGEN_TANKS = "textures/entity/gear/oxygen_tanks.png";
        String OXYGEN_GEAR = "textures/entity/gear/oxygen_gear.png";
        String PET_GEAR = "textures/entity/gear/pet_gear.png";
        String PARROT_GEAR = "textures/entity/gear/parrot_gear.png";
        String SPIDER_GEAR = "textures/entity/gear/spider_gear.png";
        String WITCH_GEAR = "textures/entity/gear/witch_gear.png";
        String ILLAGER_GEAR = "textures/entity/gear/illager_gear.png";
    }

    interface Menu {
        String COAL_GENERATOR_MENU = "coal_generator_menu";
        String GEOTHERMAL_GENERATOR_MENU = "geothermal_generator_menu";
        String BASIC_SOLAR_PANEL_MENU = "basic_solar_panel_menu";
        String ADVANCED_SOLAR_PANEL_MENU = "advanced_solar_panel_menu";
        String CIRCUIT_FABRICATOR_MENU = "circuit_fabricator_menu";
        String COMPRESSOR_MENU = "compressor_menu";
        String ELECTRIC_COMPRESSOR_MENU = "electric_compressor_menu";
        String PLAYER_INVENTORY_MENU = "player_inventory_menu";
        String PET_INVENTORY_MENU = "pet_inventory_menu";
        String ENERGY_STORAGE_MODULE_MENU = "energy_storage_module_menu";
        String REFINERY_MENU = "refinery_menu";
        String REGOLITH_THERMAL_DESORBER_MENU = "regolith_thermal_desorber_menu";
        String ISOTOPIC_CENTRIFUGE_MENU = "isotopic_centrifuge_menu";
        String HELIUM3_FUSION_REACTOR_MENU = "helium3_fusion_reactor_menu";
        String FUSION_CELL_SYNTHESIZER_MENU = "fusion_cell_synthesizer_menu";
        String VACUUM_METALLURGIC_INFUSER_MENU = "vacuum_metallurgic_infuser_menu";
        String CHEMICAL_LEACHING_PLANT_MENU = "chemical_leaching_plant_menu";
        String COMPOSITE_AUTOCLAVE_MENU = "composite_autoclave_menu";
        String ELECTROLYTIC_SEPARATOR_MENU = "electrolytic_separator_menu";
        String WATER_PURIFIER_MENU = "water_purifier_menu";
        String STATION_WATER_MONITOR_MENU = "station_water_monitor_menu";
        String BEAM_RECEIVER_MENU = "beam_receiver_menu";
        String CRYOGENIC_GAS_PLANT_MENU = "cryogenic_gas_plant_menu";
        String SABATIER_CHEMICAL_REACTOR_MENU = "sabatier_chemical_reactor_menu";
        String AERO_REFURBISHMENT_BENCH_MENU = "aero_refurbishment_bench_menu";
        String RESEARCH_WORKBENCH_MENU = "research_workbench_menu";
        String OBSERVATORY_TELESCOPE_MENU = "observatory_telescope_menu";
        String GEOLOGICAL_ANALYZER_MENU = "geological_analyzer_menu";
        String ENVIRONMENTAL_TEST_CHAMBER_MENU = "environmental_test_chamber_menu";
        String ZERO_G_RESEARCH_CHAMBER_MENU = "zero_g_research_chamber_menu";
        String AEROSPACE_RD_TERMINAL_MENU = "aerospace_rd_terminal_menu";
        String RESEARCH_DATA_LINK_MENU = "research_data_link_menu";
        String TELEMETRY_ANALYZER_MENU = "telemetry_analyzer_menu";
        String ELECTRIC_FURNACE_MENU = "electric_furnace_menu";
        String ELECTRIC_ARC_FURNACE_MENU = "electric_arc_furnace_menu";
        String INDUSTRIAL_ARC_FURNACE_MENU = "industrial_arc_furnace_menu";
        String INDUSTRIAL_ROLLING_PRESS_MENU = "industrial_rolling_press_menu";
        String OXYGEN_COLLECTOR_MENU = "oxygen_collector_menu";
        String OXYGEN_DETECTOR_MENU = "oxygen_detector_menu";
        String BUBBLE_DISTRIBUTOR_MENU = "bubble_distributor_menu";
        String OXYGEN_COMPRESSOR_MENU = "oxygen_compressor_menu";
        String FOOD_CANNER_MENU = "food_canner_menu";
        String OXYGEN_DECOMPRESSOR_MENU = "oxygen_decompressor_menu";
        String OXYGEN_STORAGE_MODULE_MENU = "oxygen_storage_module_menu";
        String OXYGEN_SEALER_MENU = "oxygen_sealer_menu";
        String GRAVITY_NORMALIZER_MENU = "gravity_normalizer_menu";
        String STATION_CONTROLLER_MENU = "station_controller_menu";
        String FUEL_LOADER_MENU = "fuel_loader_menu";
        String CARGO_LOADER_MENU = "cargo_loader_menu";
        String CARGO_UNLOADER_MENU = "cargo_unloader_menu";
        String LAUNCH_CONTROLLER_MENU = "launch_controller_menu";
        String LANDING_PAD_TERMINAL_MENU = "landing_pad_terminal_menu";
        String VEHICLE_PAD_TERMINAL_MENU = "vehicle_pad_terminal_menu";
        String AIR_LOCK_CONTROLLER_MENU = "air_lock_menu";
        String ROCKET_WORKBENCH_MENU = "rocket_workbench_menu";
        String HANGAR_TERMINAL_MENU = "hangar_terminal_menu";
        String ROCKET_CARGO_MENU = "rocket_cargo_menu";
        String ROCKET = "rocket";
        String PARACHEST = "parachest";
        String BUGGY_BENCH = "buggy_bench";
        String TIER_1_ROCKET = "tier_1_rocket";
    }

    interface LootTable {
        String CRASHED_PROBE = "chests/crashed_probe";
    }

    interface Text {
        Style DARK_GRAY_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_GRAY);
        Style GOLD_STYLE = Style.EMPTY.withColor(ChatFormatting.GOLD);
        Style GREEN_STYLE = Style.EMPTY.withColor(ChatFormatting.GREEN);
        Style RED_STYLE = Style.EMPTY.withColor(ChatFormatting.RED);
        Style BLUE_STYLE = Style.EMPTY.withColor(ChatFormatting.BLUE);
        Style AQUA_STYLE = Style.EMPTY.withColor(ChatFormatting.AQUA);
        Style GRAY_STYLE = Style.EMPTY.withColor(ChatFormatting.GRAY);
        Style DARK_RED_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_RED);
        Style LIGHT_PURPLE_STYLE = Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE);
        Style YELLOW_STYLE = Style.EMPTY.withColor(ChatFormatting.YELLOW);
        Style WHITE_STYLE = Style.EMPTY.withColor(ChatFormatting.WHITE);
        Style DARK_BLUE_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_BLUE);

        static int getStorageLevelColor(double scale) {
            return ((int) (255 * scale) << 16) + (((int) (255 * (1.0 - scale))) << 8);
        }

        static Style getStorageLevelStyle(double scale) {
            return Style.EMPTY.withColor(TextColor.fromRgb(getStorageLevelColor(scale)));
        }

        static int getCoolingColor(double scale) {
            return (255 << 16) + (((int) (255 * 0.75 * (1.0 - scale))) << 8);
        }

        static Style getCoolingStyle(double scale) {
            return Style.EMPTY.withColor(TextColor.fromRgb(getCoolingColor(scale)));
        }
    }

    interface Nbt {
        String GC_API = "GCApi";
        String CHANGE_COUNT = "Modified";
        String OXYGEN = "Inversion";
        String GEAR_INV = "GearInv";
        String HAS_MASK = "HasMask";
        String HAS_GEAR = "HasGear";
        String OXYGEN_TANK_1 = "OxygenTank1";
        String OXYGEN_TANK_2 = "OxygenTank2";
        String BLOCK_ENTITY_TAG = "BlockEntityTag";
        String NO_DROP = "NoDrop";
        String OWNER = "Owner";
        String PROGRESS = "Progress";
        String RECIPES_USED = "RecipesUsed";
        String TRANSFERRING_CAN = "TransferringCan";
        String TRANSFERRING_FOOD = "TransferringFood";
        String STORAGE = "StorageStack";
        String SIZE = "Size";
        String MAX_SIZE = "MaxSize";
        String VISIBLE = "Visible";
        String FUEL_TIME = "FuelTime";
        String FUEL_LENGTH = "FuelLength";
        String TEAM = "Team";
        String ACCESSIBILITY = "Accessibility";
        String SECURITY = "Security";
        String CONFIGURATION = "Configuration";
        String VALUE = "Value";
        String ENERGY = "Energy";
        String AUTOMATION_TYPE = "AutomationType";
        String BABY = "Baby";
        String DIRECTION = "Direction";
        String REDSTONE_INTERACTION_TYPE = "RedstoneInteraction";
        String MATCH = "Match";
        String IS_SLOT_ID = "IsSlotId";
        String MAX_PROGRESS = "MaxProgress";
        String COLOR = "Color";
        String PULL = "Pull";
        String HEAT = "Heat";
        String INPUTS = "Inputs";
        String OUTPUTS = "Outputs";
        String SHAPELESS = "Shapeless";
        String PROCESSING_TIME = "ProcessingTime";
        String XP = "xp";
        String ITEMS = "Items";
        String GASES = "Gases";
        String CRYOGENIC_COOLDOWN = "CryogenicCooldown";
        String DOCKED_UUID = "DockedUuid";
        String CAN_CONTENTS = "CanContents";
        String CAN_COUNT = "CanCount";
    }

    interface Chunk {
        int WIDTH = 16;
        int SECTION_HEIGHT = 16;
        int CHUNK_SECTION_AREA = WIDTH * WIDTH * SECTION_HEIGHT;
    }

    interface Energy {
        long T1_MACHINE_ENERGY_USAGE = 60;
        long T2_MACHINE_ENERGY_USAGE = 120;
        long T3_MACHINE_ENERGY_USAGE = 240;
        long T4_MACHINE_ENERGY_USAGE = 480;
    }

    interface Landing {
        double SAFE_VELOCITY = 1.0D; // meters per tick (~1/20 second)
        double EXPLOSION_SCALE = 4.0D;
    }

    @ApiStatus.Internal
    interface Misc {
        ResourceLocation INVALID = Constant.id("invalid");
        ResourceLocation EMPTY = ResourceLocation.withDefaultNamespace("empty");
        Direction[] DIRECTIONS = Direction.values();
        Direction[] HORIZONTALS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        Direction[] VERTICALS = {Direction.UP, Direction.DOWN};
        String LOGGER_PREFIX = "[Galacticraft] ";
        boolean DEBUG = false;
        int MAX_STRING_READ = 32767;
    }

    interface Recipe {
        String FABRICATION = "fabrication";
        String FLAG = "flag";
        String COMPRESSING = "compressing";
        String ELECTRIC_COMPRESSING = "electric_compressing";
        String ELECTRIC_SMELTING = "electric_smelting";
        String ELECTRIC_BLASTING = "electric_blasting";
        String CANNING = "canning";
        String ROCKET = "rocket";
        String PART_ASSEMBLER = "part_assembler";
        String THERMAL_DESORPTION = "thermal_desorption";
        String FUSION_REACTOR = "fusion_reactor";
        String FUSION_CELL_SYNTHESIS = "fusion_cell_synthesis";
        String METALLURGIC_INFUSING = "metallurgic_infusing";
        String CHEMICAL_LEACHING = "chemical_leaching";
        String COMPOSITE_AUTOCLAVE = "composite_autoclave";
        String ELECTROLYTIC = "electrolytic";
        String SABATIER = "sabatier";
        String CENTRIFUGE = "centrifuge";
        String TELEMETRY_ANALYSIS = "telemetry_analysis";

        interface Serializer {
            String FABRICATION = "fabrication";
            String FLAG = "flag";
            String COMPRESSING_SHAPELESS = "compressing_shapeless";
            String COMPRESSING_SHAPED = "compressing_shaped";
            String CANNING = "canning";
            String ROCKET = "rocket";
            String PART_ASSEMBLER = "part_assembler";
            String THERMAL_DESORPTION = "thermal_desorption";
            String FUSION_REACTOR = "fusion_reactor";
            String FUSION_CELL_SYNTHESIS = "fusion_cell_synthesis";
            String METALLURGIC_INFUSING = "metallurgic_infusing";
            String CHEMICAL_LEACHING = "chemical_leaching";
            String COMPOSITE_AUTOCLAVE = "composite_autoclave";
            String ELECTROLYTIC = "electrolytic";
            String SABATIER = "sabatier";
            String CENTRIFUGE = "centrifuge";
            String TELEMETRY_ANALYSIS = "telemetry_analysis";
            String EMERGENCY_KIT = "crafting_special_emergencykit";
            String RCS_REFILL = "crafting_special_rcs_refill";
        }
    }

    @Environment(EnvType.CLIENT)
    interface ModelPartName {
        String OXYGEN_MASK = "oxygen_mask";
        String REAL_OXYGEN_MASK = "real_oxygen_mask";
        String OXYGEN_PIPE = "oxygen_pipe";
        String OXYGEN_PIPE_SITTING = "oxygen_pipe_sitting";
        String OXYGEN_TANK = "oxygen_tank";
        String ILLAGER_NOSE_COMPARTMENT = "illager_nose_compartment";
        String MOON_VILLAGER_BRAIN = "moon_villager_brain";
        String SOLAR_PANEL_POLE = "solar_panel_pole";
        String SOLAR_PANEL_PANEL = "solar_panel_panel";
        String SOLAR_PANEL_PANEL_HORIZONTAL_1 = "solar_panel_panel_horizontal_1";
        String SOLAR_PANEL_PANEL_HORIZONTAL_2 = "solar_panel_panel_horizontal_2";
        String SOLAR_PANEL_PANEL_HORIZONTAL_3 = "solar_panel_panel_horizontal_3";
        String SOLAR_PANEL_PANEL_HORIZONTAL_4 = "solar_panel_panel_horizontal_4";
        String SOLAR_PANEL_PANEL_VERTICAL_1 = "solar_panel_panel_vertical_1";
        String SOLAR_PANEL_PANEL_VERTICAL_2 = "solar_panel_panel_vertical_2";
        String SOLAR_PANEL_PANEL_VERTICAL_3 = "solar_panel_panel_vertical_3";
        String ROCKET_WORKBENCH_TOP = "rocket_workbench_top";
        String ROCKET_WORKBENCH_PLIER_TOOL = "rocket_workbench_plier_tool";
        String ROCKET_WORKBENCH_PLIER_TOOL_ARM = "rocket_workbench_plier_tool_arm";
        String ROCKET_WORKBENCH_PLIER_TOOL_SMALL_ARM = "rocket_workbench_plier_tool_small_arm";
        String ROCKET_WORKBENCH_PLIER_TOOL_PLIERS = "rocket_workbench_plier_tool_pliers";
        String ROCKET_WORKBENCH_DRILL_TOOL = "rocket_workbench_drill_tool";
        String ROCKET_WORKBENCH_DRILL_TOOL_SMALL_ARM = "rocket_workbench_drill_tool_small_arm";
        String ROCKET_WORKBENCH_DRILL_TOOL_DRILL = "rocket_workbench_drill_tool_drill";
        String ROCKET_WORKBENCH_DRILL_TOOL_DRILL_BIT = "rocket_workbench_drill_tool_drill_bit";
        String ROCKET_WORKBENCH_FLASHLIGHT = "rocket_workbench_flashlight";
        String ROCKET_WORKBENCH_FLASHLIGHT_LIGHT = "rocket_workbench_flashlight_light";
        String ROCKET_WORKBENCH_FLASHLIGHT_HANDLE = "rocket_workbench_flashlight_handle";
        String ROCKET_WORKBENCH_FLASHLIGHT_HOLDER = "rocket_workbench_flashlight_holder";
        String ROCKET_WORKBENCH_DISPLAY = "rocket_workbench_display";
    }

    // Used in Data Generator
    interface BakedModel {
        ResourceLocation WALKWAY_CONNECTOR_MARKER = id("autogenerated/walkway_connector");
        ResourceLocation WALKWAY_CENTER_MARKER = id("autogenerated/walkway_center");
        ResourceLocation GLASS_FLUID_PIPE_MARKER = id("autogenerated/glass_fluid_pipe");
        ResourceLocation FLUID_PIPE_WALKWAY_MARKER = id("autogenerated/fluid_pipe_walkway");
        ResourceLocation PIPE_WALKWAY_CENTER_MARKER = id("autogenerated/glass_fluid_pipe_walkway_center");
        ResourceLocation WIRE_MARKER = id("autogenerated/aluminum_wire");
        ResourceLocation WIRE_WALKWAY_MARKER = id("autogenerated/wire_walkway");
        ResourceLocation WIRE_WALKWAY_CENTER_MARKER = id("autogenerated/aluminum_wire_walkway_center");
        ResourceLocation HEAVY_WIRE_WALKWAY_MARKER = id("autogenerated/heavy_wire_walkway");
        ResourceLocation HEAVY_WIRE_WALKWAY_CENTER_MARKER = id("autogenerated/heavy_aluminum_wire_walkway_center");
        ResourceLocation VACUUM_GLASS_MODEL = id("vacuum_glass");
        ResourceLocation CANNED_FOOD = id("block/canned_food");
    }

    interface Carver {
        String MOON_CANYON_CARVER = "moon_canyon_carver";
        String MOON_CRATER_CARVER = "moon_crater_carver";
        String MOON_HIGHLANDS_CAVE_CARVER = "moon_highlands_cave_carver";
        String MOON_MARE_CAVE_CARVER = "moon_mare_cave_carver";
        String MARS_CANYON_CARVER = "mars_canyon_carver";
        String MARS_CRATER_CARVER = "mars_crater_carver";
        String MARS_CAVE_CARVER = "mars_cave_carver";
        String MARS_CAVERN_CARVER = "mars_cavern_carver";
        String VENUS_CAVE_CARVER = "venus_cave_carver";
        String VENUS_CANYON_CARVER = "venus_canyon_carver";
        String MERCURY_COLLAPSED_RILLES_CARVER = "mercury_collapsed_rilles_carver";
        String MERCURY_SCARP_PORTAL_CARVER = "mercury_scarp_portal_carver";
        String MERCURY_TECTONIC_FISSURE_CARVER = "mercury_tectonic_fissure_carver";
        String MERCURY_SKYLIGHT_CARVER = "mercury_skylight_carver";
        String MERCURY_SUBLIMATION_FUNNEL_CARVER = "mercury_sublimation_funnel_carver";
        String MERCURY_CAVE_CARVER = "mercury_cave_carver";
        String JUPITER_CAVE_CARVER = "jupiter_cave_carver";
        String JUPITER_CANYON_CARVER = "jupiter_canyon_carver";
        String SATURN_CAVE_CARVER = "saturn_cave_carver";
        String SATURN_CANYON_CARVER = "saturn_canyon_carver";
        String URANUS_CAVE_CARVER = "uranus_cave_carver";
        String URANUS_CANYON_CARVER = "uranus_canyon_carver";
        String NEPTUNE_CAVE_CARVER = "neptune_cave_carver";
        String NEPTUNE_CANYON_CARVER = "neptune_canyon_carver";
        String PHOBOS_CAVE_CARVER = "phobos_cave_carver";
        String DEIMOS_CAVE_CARVER = "deimos_cave_carver";
        String IO_CAVE_CARVER = "io_cave_carver";
        String IO_CANYON_CARVER = "io_canyon_carver";
        String EUROPA_CAVE_CARVER = "europa_cave_carver";
        String GANYMEDE_CAVE_CARVER = "ganymede_cave_carver";
        String CALLISTO_CAVE_CARVER = "callisto_cave_carver";
        String TITAN_CAVE_CARVER = "titan_cave_carver";
        String ENCELADUS_CAVE_CARVER = "enceladus_cave_carver";
        String TITANIA_CAVE_CARVER = "titania_cave_carver";
        String TITANIA_CANYON_CARVER = "titania_canyon_carver";
        String TITANIA_CRATER_CARVER = "titania_crater_carver";
        String OBERON_CAVE_CARVER = "oberon_cave_carver";
        String OBERON_CRATER_CARVER = "oberon_crater_carver";
        String TRITON_CAVE_CARVER = "triton_cave_carver";
    }

    interface Packet {
        ResourceLocation STREAM_CODECBUBBLE_SIZE = id("bubble_size");
        ResourceLocation BUBBLE_MAX = id("bubble_max");
        ResourceLocation BUBBLE_VISIBLE = id("bubble_visible");
        ResourceLocation OPEN_GC_INVENTORY = id("open_gc_inv");
        ResourceLocation OPEN_GC_ROCKET = id("open_gc_rocket");
        ResourceLocation CREATE_SATELLITE = id("create_satellite");
        ResourceLocation OPEN_SCREEN = id("open_screen");
        ResourceLocation PLANET_MENU_PACKET = id("planet_menu_open");
        ResourceLocation SELECT_PART = id("select_part");

        ResourceLocation CONTROLLABLE_ENTITY = id("controllable_entity");
        ResourceLocation PLANET_TP = id("planet_tp");
        ResourceLocation ROCKET_SPAWN = id("rocket_spawn");
        ResourceLocation FOOTPRINT = id("footprint");
        ResourceLocation FOOTPRINT_REMOVED = id("footprint_removed");
        ResourceLocation RESET_THIRD_PERSON = id("reset_camera_type");
    }

    interface Structure {
        ResourceLocation SPACE_STATION = id("space_station");
    }

    interface Command {
        String HOUSTON = "gchouston";
        String DIMENSION_TP = "dimensiontp";
        String DIMTP = "dimtp";
        String OPEN_CELESTIAL_SCREEN = "opencelestialscreen";
    }

    interface Attachments {
        String SERVER_PLAYER = "server_player";
        String CLIENT_PLAYER = "client_player";
        String MULTIBLOCK_LINKS = "multiblock_links";
        String MANUAL_READER = "manual_reader";
        String GRAVITY_FIELDS = "gravity_fields";
        String PLAYER_ENVIRONMENT = "player_environment";
        String PLAYER_VISOR = "player_visor";
    }

    interface Teleporters {
        String LANDER = "lander";
        String OVERWORLD = "overworld";
        String AEROSTATIC = "aerostatic";
    }

    interface Triggers {
        String LEAVE_ROCKET_DURING_COUNTDOWN = "leave_rocket_during_countdown";
        String ROCKET_LAUNCH = "launch_rocket";
        String SAFE_LANDING = "safe_landing";
        String CREATE_SPACE_STATION = "create_space_station";
    }
}
