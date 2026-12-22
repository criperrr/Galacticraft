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

package dev.galacticraft.mod.tag;

import dev.galacticraft.mod.Constant;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public class GCBlockTags {
    public static final TagKey<Block> SEALABLE = galacticraftTag("sealable");
    public static final TagKey<Block> UNSEALABLE = galacticraftTag("unsealable");
    public static final TagKey<Block> METEOR_RESISTANT = galacticraftTag("meteor_resistant");
    public static final TagKey<Block> CORROSION_RESISTANT = galacticraftTag("corrosion_resistant");
    public static final TagKey<Block> DISASTER_CARVABLE_TERRAIN = galacticraftTag("disaster_carvable_terrain");

    public static final TagKey<Block> FOOTPRINTS = galacticraftTag("footprints");

    public static final TagKey<Block> INFINIBURN_MOON = galacticraftTag("infiniburn_moon");
    public static final TagKey<Block> INFINIBURN_MARS = galacticraftTag("infiniburn_mars");
    public static final TagKey<Block> INFINIBURN_VENUS = galacticraftTag("infiniburn_venus");
    public static final TagKey<Block> INFINIBURN_ASTEROID = galacticraftTag("infiniburn_asteroid");
    public static final TagKey<Block> INFINIBURN_SATELLITE = galacticraftTag("infiniburn_satellite");
    public static final TagKey<Block> INFINIBURN_MERCURY = galacticraftTag("infiniburn_mercury");
    public static final TagKey<Block> INFINIBURN_JUPITER = galacticraftTag("infiniburn_jupiter");
    public static final TagKey<Block> INFINIBURN_SATURN = galacticraftTag("infiniburn_saturn");
    public static final TagKey<Block> INFINIBURN_URANUS = galacticraftTag("infiniburn_uranus");
    public static final TagKey<Block> INFINIBURN_NEPTUNE = galacticraftTag("infiniburn_neptune");
    public static final TagKey<Block> INFINIBURN_PHOBOS = galacticraftTag("infiniburn_phobos");
    public static final TagKey<Block> INFINIBURN_DEIMOS = galacticraftTag("infiniburn_deimos");
    public static final TagKey<Block> INFINIBURN_IO = galacticraftTag("infiniburn_io");
    public static final TagKey<Block> INFINIBURN_EUROPA = galacticraftTag("infiniburn_europa");
    public static final TagKey<Block> INFINIBURN_GANYMEDE = galacticraftTag("infiniburn_ganymede");
    public static final TagKey<Block> INFINIBURN_CALLISTO = galacticraftTag("infiniburn_callisto");
    public static final TagKey<Block> INFINIBURN_TITAN = galacticraftTag("infiniburn_titan");
    public static final TagKey<Block> INFINIBURN_ENCELADUS = galacticraftTag("infiniburn_enceladus");
    public static final TagKey<Block> INFINIBURN_TITANIA = galacticraftTag("infiniburn_titania");
    public static final TagKey<Block> INFINIBURN_OBERON = galacticraftTag("infiniburn_oberon");
    public static final TagKey<Block> INFINIBURN_TRITON = galacticraftTag("infiniburn_triton");

    public static final TagKey<Block> BASE_STONE_MOON = galacticraftTag("base_stone_moon");
    public static final TagKey<Block> BASE_STONE_MARS = galacticraftTag("base_stone_mars");
    public static final TagKey<Block> MOON_CARVER_REPLACEABLES = galacticraftTag("moon_carver_replaceables");
    public static final TagKey<Block> MOON_CRATER_CARVER_REPLACEABLES = galacticraftTag("moon_crater_carver_replaceables");
    public static final TagKey<Block> MARS_CARVER_REPLACEABLES = galacticraftTag("mars_carver_replaceables");
    public static final TagKey<Block> MARS_CRATER_CARVER_REPLACEABLES = galacticraftTag("mars_crater_carver_replaceables");
    public static final TagKey<Block> VENUS_CARVER_REPLACEABLES = galacticraftTag("venus_carver_replaceables");
    public static final TagKey<Block> MERCURY_CARVER_REPLACEABLES = galacticraftTag("mercury_carver_replaceables");
    public static final TagKey<Block> JUPITER_CARVER_REPLACEABLES = galacticraftTag("jupiter_carver_replaceables");
    public static final TagKey<Block> SATURN_CARVER_REPLACEABLES = galacticraftTag("saturn_carver_replaceables");
    public static final TagKey<Block> URANUS_CARVER_REPLACEABLES = galacticraftTag("uranus_carver_replaceables");
    public static final TagKey<Block> NEPTUNE_CARVER_REPLACEABLES = galacticraftTag("neptune_carver_replaceables");
    public static final TagKey<Block> PHOBOS_CARVER_REPLACEABLES = galacticraftTag("phobos_carver_replaceables");
    public static final TagKey<Block> DEIMOS_CARVER_REPLACEABLES = galacticraftTag("deimos_carver_replaceables");
    public static final TagKey<Block> IO_CARVER_REPLACEABLES = galacticraftTag("io_carver_replaceables");
    public static final TagKey<Block> EUROPA_CARVER_REPLACEABLES = galacticraftTag("europa_carver_replaceables");
    public static final TagKey<Block> GANYMEDE_CARVER_REPLACEABLES = galacticraftTag("ganymede_carver_replaceables");
    public static final TagKey<Block> CALLISTO_CARVER_REPLACEABLES = galacticraftTag("callisto_carver_replaceables");
    public static final TagKey<Block> TITAN_CARVER_REPLACEABLES = galacticraftTag("titan_carver_replaceables");
    public static final TagKey<Block> ENCELADUS_CARVER_REPLACEABLES = galacticraftTag("enceladus_carver_replaceables");
    public static final TagKey<Block> TITANIA_CARVER_REPLACEABLES = galacticraftTag("titania_carver_replaceables");
    public static final TagKey<Block> OBERON_CARVER_REPLACEABLES = galacticraftTag("oberon_carver_replaceables");
    public static final TagKey<Block> TRITON_CARVER_REPLACEABLES = galacticraftTag("triton_carver_replaceables");

    public static final TagKey<Block> MOON_ROCK_ORE_REPLACEABLES = galacticraftTag("moon_rock_ore_replaceables");
    public static final TagKey<Block> MOON_BASALT_ORE_REPLACEABLES = galacticraftTag("moon_basalt_ore_replaceables");
    public static final TagKey<Block> LUNASLATE_ORE_REPLACEABLES = galacticraftTag("lunaslate_ore_replaceables");
    public static final TagKey<Block> MARS_STONE_ORE_REPLACEABLES = galacticraftTag("mars_stone_ore_replaceables");
    public static final TagKey<Block> ASTEROID_ROCK_ORE_REPLACEABLES = galacticraftTag("asteroid_rock_ore_replaceables");
    public static final TagKey<Block> ASTEROID_MINABLE_NATURAL = galacticraftTag("asteroid_minable_natural");
    public static final TagKey<Block> SOFT_VENUS_ROCK_ORE_REPLACEABLES = galacticraftTag("soft_venus_rock_ore_replaceables");
    public static final TagKey<Block> HARD_VENUS_ROCK_ORE_REPLACEABLES = galacticraftTag("hard_venus_rock_ore_replaceables");
    public static final TagKey<Block> JUPITER_ROCK_ORE_REPLACEABLES = galacticraftTag("jupiter_rock_ore_replaceables");
    public static final TagKey<Block> SATURN_ROCK_ORE_REPLACEABLES = galacticraftTag("saturn_rock_ore_replaceables");
    public static final TagKey<Block> URANUS_ROCK_ORE_REPLACEABLES = galacticraftTag("uranus_rock_ore_replaceables");
    public static final TagKey<Block> NEPTUNE_ROCK_ORE_REPLACEABLES = galacticraftTag("neptune_rock_ore_replaceables");

    public static final TagKey<Block> ORE_BEARING_GROUND_MOON_ROCK = commonTag("ore_bearing_ground/moon_rock");
    public static final TagKey<Block> ORE_BEARING_GROUND_MOON_BASALT = commonTag("ore_bearing_ground/moon_basalt");
    public static final TagKey<Block> ORE_BEARING_GROUND_LUNASLATE = commonTag("ore_bearing_ground/lunaslate");
    public static final TagKey<Block> ORE_BEARING_GROUND_MARS_STONE = commonTag("ore_bearing_ground/mars_stone");
    public static final TagKey<Block> ORE_BEARING_GROUND_ASTEROID_ROCK = commonTag("ore_bearing_ground/asteroid_rock");
    public static final TagKey<Block> ORE_BEARING_GROUND_SOFT_VENUS_ROCK = commonTag("ore_bearing_ground/soft_venus_rock");
    public static final TagKey<Block> ORE_BEARING_GROUND_HARD_VENUS_ROCK = commonTag("ore_bearing_ground/hard_venus_rock");
    public static final TagKey<Block> ORE_BEARING_GROUND_MERCURY_BASALT = commonTag("ore_bearing_ground/mercury_basalt");
    public static final TagKey<Block> ORE_BEARING_GROUND_JUPITER_STONE = commonTag("ore_bearing_ground/jupiter_stone");
    public static final TagKey<Block> ORE_BEARING_GROUND_SATURN_STONE = commonTag("ore_bearing_ground/saturn_stone");
    public static final TagKey<Block> ORE_BEARING_GROUND_URANUS_STONE = commonTag("ore_bearing_ground/uranus_stone");
    public static final TagKey<Block> ORE_BEARING_GROUND_NEPTUNE_STONE = commonTag("ore_bearing_ground/neptune_stone");

    public static final TagKey<Block> ORES_IN_GROUND_MOON_ROCK = commonTag("ores_in_ground/moon_rock");
    public static final TagKey<Block> ORES_IN_GROUND_MOON_BASALT = commonTag("ores_in_ground/moon_basalt");
    public static final TagKey<Block> ORES_IN_GROUND_LUNASLATE = commonTag("ores_in_ground/lunaslate");
    public static final TagKey<Block> ORES_IN_GROUND_MARS_STONE = commonTag("ores_in_ground/mars_stone");
    public static final TagKey<Block> ORES_IN_GROUND_ASTEROID_ROCK = commonTag("ores_in_ground/asteroid_rock");
    public static final TagKey<Block> ORES_IN_GROUND_SOFT_VENUS_ROCK = commonTag("ores_in_ground/soft_venus_rock");
    public static final TagKey<Block> ORES_IN_GROUND_HARD_VENUS_ROCK = commonTag("ores_in_ground/hard_venus_rock");
    public static final TagKey<Block> ORES_IN_GROUND_MERCURY_BASALT = commonTag("ores_in_ground/mercury_basalt");
    public static final TagKey<Block> ORES_IN_GROUND_JUPITER_STONE = commonTag("ores_in_ground/jupiter_stone");
    public static final TagKey<Block> ORES_IN_GROUND_SATURN_STONE = commonTag("ores_in_ground/saturn_stone");
    public static final TagKey<Block> ORES_IN_GROUND_URANUS_STONE = commonTag("ores_in_ground/uranus_stone");
    public static final TagKey<Block> ORES_IN_GROUND_NEPTUNE_STONE = commonTag("ores_in_ground/neptune_stone");

    public static final TagKey<Block> ALUMINUM_ORES = commonTag("ores/aluminum");
    public static final TagKey<Block> CHEESE_ORES = commonTag("ores/cheese");
    public static final TagKey<Block> DESH_ORES = commonTag("ores/desh");
    public static final TagKey<Block> LEAD_ORES = commonTag("ores/lead");
    public static final TagKey<Block> LUNAR_SAPPHIRE_ORES = commonTag("ores/lunar_sapphire");
    public static final TagKey<Block> MAGNESIUM_ORES = commonTag("ores/magnesium");
    public static final TagKey<Block> METEORIC_IRON_ORES = commonTag("ores/meteoric_iron");
    public static final TagKey<Block> NIOBIUM_ORES = commonTag("ores/niobium");
    public static final TagKey<Block> OLIVINE_ORES = commonTag("ores/olivine");
    public static final TagKey<Block> PALLADIUM_ORES = commonTag("ores/palladium");
    public static final TagKey<Block> SILICON_ORES = commonTag("ores/silicon");
    public static final TagKey<Block> SOLAR_ORES = commonTag("ores/solar_dust");
    public static final TagKey<Block> TIN_ORES = commonTag("ores/tin");
    public static final TagKey<Block> TITANIUM_ORES = commonTag("ores/titanium");
    public static final TagKey<Block> URANIUM_ORES = commonTag("ores/uranium");

    public static final TagKey<Block> ALUMINUM_BLOCKS = commonTag("storage_blocks/aluminum");
    public static final TagKey<Block> CHEESE_BLOCKS = commonTag("storage_blocks/cheese");
    public static final TagKey<Block> DESH_BLOCKS = commonTag("storage_blocks/desh");
    public static final TagKey<Block> FERRONIOBIUM_BLOCKS = commonTag("storage_blocks/ferroniobium");
    public static final TagKey<Block> LEAD_BLOCKS = commonTag("storage_blocks/lead");
    public static final TagKey<Block> LONSDALEITE_BLOCKS = commonTag("storage_blocks/lonsdaleite");
    public static final TagKey<Block> LUNAR_SAPPHIRE_BLOCKS = commonTag("storage_blocks/lunar_sapphire");
    public static final TagKey<Block> MAGNESIUM_BLOCKS = commonTag("storage_blocks/magnesium");
    public static final TagKey<Block> METEORIC_IRON_BLOCKS = commonTag("storage_blocks/meteoric_iron");
    public static final TagKey<Block> NIOBIUM_BLOCKS = commonTag("storage_blocks/niobium");
    public static final TagKey<Block> OLIVINE_BLOCKS = commonTag("storage_blocks/olivine");
    public static final TagKey<Block> PALLADIUM_BLOCKS = commonTag("storage_blocks/palladium");
    public static final TagKey<Block> SILICON_BLOCKS = commonTag("storage_blocks/silicon");
    public static final TagKey<Block> TIN_BLOCKS = commonTag("storage_blocks/tin");
    public static final TagKey<Block> TITANIUM_BLOCKS = commonTag("storage_blocks/titanium");
    public static final TagKey<Block> URANIUM_BLOCKS = commonTag("storage_blocks/uranium");

    public static final TagKey<Block> RAW_ALUMINUM_BLOCKS = commonTag("storage_blocks/raw_aluminum");
    public static final TagKey<Block> RAW_DESH_BLOCKS = commonTag("storage_blocks/raw_desh");
    public static final TagKey<Block> RAW_LEAD_BLOCKS = commonTag("storage_blocks/raw_lead");
    public static final TagKey<Block> RAW_MAGNESIUM_BLOCKS = commonTag("storage_blocks/raw_magnesium");
    public static final TagKey<Block> RAW_METEORIC_IRON_BLOCKS = commonTag("storage_blocks/raw_meteoric_iron");
    public static final TagKey<Block> RAW_NIOBIUM_BLOCKS = commonTag("storage_blocks/raw_niobium");
    public static final TagKey<Block> RAW_PALLADIUM_BLOCKS = commonTag("storage_blocks/raw_palladium");
    public static final TagKey<Block> RAW_TIN_BLOCKS = commonTag("storage_blocks/raw_tin");
    public static final TagKey<Block> RAW_TITANIUM_BLOCKS = commonTag("storage_blocks/raw_titanium");
    public static final TagKey<Block> RAW_URANIUM_BLOCKS = commonTag("storage_blocks/raw_uranium");

    public static final TagKey<Block> MACHINES = galacticraftTag("machines");
    public static final TagKey<Block> GLASS_FLUID_PIPES = galacticraftTag("glass_fluid_pipes");
    public static final TagKey<Block> STAINED_GLASS_FLUID_PIPES = galacticraftTag("glass_fluid_pipes/stained");
    public static final TagKey<Block> SEALABLE_FLUID_PIPES = galacticraftTag("sealable_fluid_pipes");
    public static final TagKey<Block> STAINED_SEALABLE_FLUID_PIPES = galacticraftTag("sealable_fluid_pipes/stained");

    public static final TagKey<Block> FLAGS = galacticraftTag("flags");

    public static final TagKey<Block> SLABS = galacticraftTag("slabs");
    public static final TagKey<Block> STAIRS = galacticraftTag("stairs");
    public static final TagKey<Block> WALLS = galacticraftTag("walls");

    public static final TagKey<Block> MOON_COBBLESTONES = commonTag("cobblestones/moon");
    public static final TagKey<Block> LUNASLATE_COBBLESTONES = commonTag("cobblestones/lunaslate");
    public static final TagKey<Block> MARS_COBBLESTONES = commonTag("cobblestones/mars");

    public static final TagKey<Block> ASTEROID_ROCKS = galacticraftTag("asteroid_rocks");

    public static final TagKey<Block> OLIVINE_CAVE_REPLACEABLES = galacticraftTag("olivine_cave_replaceables");
    public static final TagKey<Block> OLIVINE_CAVE_INTERNALS = galacticraftTag("olivine_cave_internals");

    public static final TagKey<Block> DECORATION_BLOCKS = galacticraftTag("decoration_blocks");
    public static final TagKey<Block> ALUMINUM_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/aluminum");
    public static final TagKey<Block> BRONZE_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/bronze");
    public static final TagKey<Block> COPPER_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/copper");
    public static final TagKey<Block> DARK_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/dark");
    public static final TagKey<Block> IRON_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/iron");
    public static final TagKey<Block> METEORIC_IRON_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/meteoric_iron");
    public static final TagKey<Block> STEEL_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/steel");
    public static final TagKey<Block> TIN_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/tin");
    public static final TagKey<Block> TITANIUM_DECORATION_BLOCKS = galacticraftTag("decoration_blocks/titanium");

    public static final TagKey<Block> TORCHES = commonTag("torches");
    public static final TagKey<Block> WALL_TORCHES = commonTag("wall_torches");
    public static final TagKey<Block> LANTERNS = commonTag("lanterns");

    public static TagKey<Block> commonTag(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Constant.COMMON_NAMESPACE, path));
    }

    public static TagKey<Block> galacticraftTag(String path) {
        return TagKey.create(Registries.BLOCK, Constant.id(path));
    }

    public static void register() {
    }
}
