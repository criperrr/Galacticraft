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

package dev.galacticraft.mod.data.tag;

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.block.entity.PipeColor;
import dev.galacticraft.mod.content.GCBlockRegistry;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCRegistry;
import dev.galacticraft.mod.tag.GCBlockTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class GCBlockTagProvider extends FabricTagProvider.BlockTagProvider {
    public GCBlockTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    public static final Map<DyeColor, TagKey<Block>> DYED_BLOCK_TAGS = Util.make(new EnumMap<>(DyeColor.class), map -> {
        map.put(DyeColor.WHITE, ConventionalBlockTags.WHITE_DYED);
        map.put(DyeColor.ORANGE, ConventionalBlockTags.ORANGE_DYED);
        map.put(DyeColor.MAGENTA, ConventionalBlockTags.MAGENTA_DYED);
        map.put(DyeColor.LIGHT_BLUE, ConventionalBlockTags.LIGHT_BLUE_DYED);
        map.put(DyeColor.YELLOW, ConventionalBlockTags.YELLOW_DYED);
        map.put(DyeColor.LIME, ConventionalBlockTags.LIME_DYED);
        map.put(DyeColor.PINK, ConventionalBlockTags.PINK_DYED);
        map.put(DyeColor.GRAY, ConventionalBlockTags.GRAY_DYED);
        map.put(DyeColor.LIGHT_GRAY, ConventionalBlockTags.LIGHT_GRAY_DYED);
        map.put(DyeColor.CYAN, ConventionalBlockTags.CYAN_DYED);
        map.put(DyeColor.PURPLE, ConventionalBlockTags.PURPLE_DYED);
        map.put(DyeColor.BLUE, ConventionalBlockTags.BLUE_DYED);
        map.put(DyeColor.BROWN, ConventionalBlockTags.BROWN_DYED);
        map.put(DyeColor.GREEN, ConventionalBlockTags.GREEN_DYED);
        map.put(DyeColor.RED, ConventionalBlockTags.RED_DYED);
        map.put(DyeColor.BLACK, ConventionalBlockTags.BLACK_DYED);
    });

    protected<T extends Block> void addColorSet(GCRegistry.ColorSet<T> set, @Nullable TagKey<Block> blockTag) {
        for (Map.Entry<DyeColor, TagKey<Block>> entry : DYED_BLOCK_TAGS.entrySet()) {
            this.tag(entry.getValue()).add(set.get(entry.getKey()));
            if (blockTag != null) {
                this.tag(blockTag).add(set.get(entry.getKey()));
            }
        }
    }

    protected<T extends Block> void addColorSet(GCRegistry.ColorSet<T> set) {
        this.addColorSet(set, null);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        this.tag(GCBlockTags.SEALABLE)
                .add(GCBlocks.AIR_LOCK_SEAL)
                .add(GCBlocks.ROCKET_WORKBENCH)
                .add(GCBlocks.CRYOGENIC_CHAMBER)
                .add(GCBlocks.CRYOGENIC_CHAMBER_PART)
                .add(GCBlocks.VACUUM_GLASS)
                .add(GCBlocks.CLEAR_VACUUM_GLASS)
                .add(GCBlocks.STRONG_VACUUM_GLASS)
                .add(GCBlocks.TEMPORARY_SEALANT)
                .add(GCBlocks.METEOR_DEFLECTOR);
        this.tag(GCBlockTags.METEOR_RESISTANT)
                .add(Blocks.OBSIDIAN)
                .add(Blocks.CRYING_OBSIDIAN)
                .add(Blocks.REINFORCED_DEEPSLATE)
                .add(Blocks.NETHERITE_BLOCK)
                .add(GCBlocks.STRONG_VACUUM_GLASS)
                .add(GCBlocks.BULKHEAD_DOOR)
                .add(GCBlocks.AIR_LOCK_FRAME)
                .add(GCBlocks.AIR_LOCK_CONTROLLER)
                .add(GCBlocks.AIR_LOCK_SEAL)
                .add(GCBlocks.METEOR_DEFLECTOR)
                .add(GCBlocks.FALLEN_METEOR)
                .add(GCBlocks.TITANIUM_BLOCK)
                .add(GCBlocks.METEORIC_IRON_BLOCK)
                .add(GCBlocks.DESH_BLOCK)
                .add(GCBlocks.LEAD_BLOCK)
                .add(GCBlocks.NIOBIUM_BLOCK);
        this.tag(GCBlockTags.CORROSION_RESISTANT)
                .add(Blocks.OBSIDIAN)
                .add(Blocks.CRYING_OBSIDIAN)
                .add(Blocks.NETHERITE_BLOCK)
                .add(GCBlocks.VACUUM_GLASS)
                .add(GCBlocks.CLEAR_VACUUM_GLASS)
                .add(GCBlocks.STRONG_VACUUM_GLASS)
                .add(GCBlocks.BULKHEAD_DOOR)
                .add(GCBlocks.AIR_LOCK_FRAME)
                .add(GCBlocks.AIR_LOCK_CONTROLLER)
                .add(GCBlocks.AIR_LOCK_SEAL)
                .add(GCBlocks.METEOR_DEFLECTOR)
                .add(GCBlocks.TITANIUM_BLOCK)
                .add(GCBlocks.LEAD_BLOCK)
                .add(GCBlocks.NIOBIUM_BLOCK)
                .add(GCBlocks.SCORCHED_VENUS_ROCK)
                .add(GCBlocks.SOFT_VENUS_ROCK)
                .add(GCBlocks.HARD_VENUS_ROCK)
                .add(GCBlocks.VOLCANIC_ROCK)
                .add(GCBlocks.PUMICE);
        this.tag(GCBlockTags.DISASTER_CARVABLE_TERRAIN)
                .forceAddTag(GCBlockTags.MOON_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.MARS_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.VENUS_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.MERCURY_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.DEIMOS_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.IO_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.EUROPA_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.GANYMEDE_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.CALLISTO_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.TITAN_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.ENCELADUS_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.TITANIA_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.OBERON_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.TRITON_CARVER_REPLACEABLES)
                .forceAddTag(GCBlockTags.ASTEROID_MINABLE_NATURAL)
                .forceAddTag(GCBlockTags.ORES_IN_GROUND_MOON_ROCK)
                .forceAddTag(GCBlockTags.ORES_IN_GROUND_MOON_BASALT)
                .forceAddTag(GCBlockTags.ORES_IN_GROUND_LUNASLATE)
                .forceAddTag(GCBlockTags.ORES_IN_GROUND_MARS_STONE)
                .forceAddTag(GCBlockTags.ORES_IN_GROUND_SOFT_VENUS_ROCK)
                .forceAddTag(GCBlockTags.ORES_IN_GROUND_HARD_VENUS_ROCK)
                .add(GCBlocks.PHOBOS_REGOLITH)
                .add(GCBlocks.PHOBOS_ROCK)
                .add(GCBlocks.PHOBOS_BRECCIA)
                .add(GCBlocks.PHOBOS_SLATE)
                .add(GCBlocks.PHOBOS_GRAPHITE_ORE)
                .add(GCBlocks.PHOBOS_IRON_ORE)
                .add(GCBlocks.COBBLED_MOON_ROCK)
                .add(GCBlocks.COBBLED_LUNASLATE)
                .add(GCBlocks.MOON_DIRT_PATH)
                .forceAddTag(BlockTags.BASE_STONE_OVERWORLD)
                .forceAddTag(BlockTags.DIRT)
                .forceAddTag(BlockTags.SAND)
                .add(Blocks.GRAVEL)
                .add(Blocks.ICE)
                .add(Blocks.PACKED_ICE)
                .add(Blocks.BLUE_ICE)
                .add(Blocks.SNOW_BLOCK)
                .add(Blocks.SNOW)
                .add(Blocks.BASALT)
                .add(Blocks.BLACKSTONE)
                .add(Blocks.MAGMA_BLOCK);
        this.tag(GCBlockTags.UNSEALABLE)
                .forceAddTag(BlockTags.LEAVES)
                .add(Blocks.MANGROVE_ROOTS)
                .add(Blocks.COPPER_GRATE)
                .add(Blocks.EXPOSED_COPPER_GRATE)
                .add(Blocks.WEATHERED_COPPER_GRATE)
                .add(Blocks.OXIDIZED_COPPER_GRATE)
                .add(Blocks.WAXED_COPPER_GRATE)
                .add(Blocks.WAXED_EXPOSED_COPPER_GRATE)
                .add(Blocks.WAXED_WEATHERED_COPPER_GRATE)
                .add(Blocks.WAXED_OXIDIZED_COPPER_GRATE)
                .add(Blocks.SPAWNER)
                .add(Blocks.TRIAL_SPAWNER)
                .add(Blocks.VAULT)
                .add(GCBlocks.MOON_CHEESE_LEAVES);

        this.tag(GCBlockTags.FOOTPRINTS)
                .add(GCBlocks.MOON_TURF)
                .add(GCBlocks.MARS_SURFACE_ROCK)
                .add(GCBlocks.MARS_BASALTIC_SAND)
                .add(GCBlocks.MARS_FROST_REGOLITH);

        this.tag(GCBlockTags.INFINIBURN_MOON)
                .add(GCBlocks.MOON_BASALT_BRICK);
        this.tag(GCBlockTags.INFINIBURN_MARS)
                .add(GCBlocks.MARS_COBBLESTONE);
        this.tag(GCBlockTags.INFINIBURN_VENUS)
                .add(GCBlocks.SCORCHED_VENUS_ROCK)
                .add(GCBlocks.VOLCANIC_ROCK);
        this.tag(GCBlockTags.INFINIBURN_ASTEROID)
                .add(GCBlocks.ASTEROID_ROCK);
        this.tag(GCBlockTags.INFINIBURN_SATELLITE)
                .add(GCBlocks.TIN_DECORATION.block());
        this.tag(GCBlockTags.INFINIBURN_MERCURY)
                .add(GCBlocks.MERCURY_BASALT_BRICK);
        this.tag(GCBlockTags.INFINIBURN_JUPITER)
                .add(GCBlocks.JUPITER_CORE_BRECCIA)
                .add(Blocks.MAGMA_BLOCK);
        this.tag(GCBlockTags.INFINIBURN_SATURN)
                .add(GCBlocks.SATURN_HELIUM_MANTLE_ROCK)
                .add(Blocks.MAGMA_BLOCK);
        this.tag(GCBlockTags.INFINIBURN_URANUS)
                .add(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.INFINIBURN_NEPTUNE)
                .add(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.INFINIBURN_PHOBOS)
                .add(GCBlocks.PHOBOS_ROCK)
                .add(GCBlocks.PHOBOS_BRECCIA);
        this.tag(GCBlockTags.INFINIBURN_DEIMOS)
                .add(GCBlocks.DEIMOS_ROCK)
                .add(GCBlocks.DEIMOS_SLATE);
        this.tag(GCBlockTags.INFINIBURN_IO)
                .add(GCBlocks.IO_VOLCANIC_ROCK)
                .add(GCBlocks.IO_MAGMA_CRUST)
                .add(Blocks.MAGMA_BLOCK);
        this.tag(GCBlockTags.INFINIBURN_EUROPA)
                .add(GCBlocks.EUROPA_ICE_CRUST)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.INFINIBURN_GANYMEDE)
                .add(GCBlocks.GANYMEDE_SLATE)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.INFINIBURN_CALLISTO)
                .add(GCBlocks.CALLISTO_ROCK)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.INFINIBURN_TITAN)
                .add(GCBlocks.TITAN_HYDROCARBON_CRUST)
                .add(GCBlocks.TITAN_WATER_ICE_ROCK);
        this.tag(GCBlockTags.INFINIBURN_ENCELADUS)
                .add(GCBlocks.ENCELADUS_TIGER_STRIPE_ICE)
                .add(GCBlocks.ENCELADUS_SEABED_ROCK);
        this.tag(GCBlockTags.INFINIBURN_TITANIA)
                .add(GCBlocks.TITANIA_CHASM_SLATE)
                .add(GCBlocks.TITANIA_ICE_SILICATE);
        this.tag(GCBlockTags.INFINIBURN_OBERON)
                .add(GCBlocks.OBERON_DARK_ROCK)
                .add(GCBlocks.OBERON_IMPACT_BRECCIA);
        this.tag(GCBlockTags.INFINIBURN_TRITON)
                .add(GCBlocks.TRITON_CRYO_BASALT)
                .add(GCBlocks.TRITON_NITROGEN_ICE);
        this.tag(GCBlockTags.BASE_STONE_MOON)
                .add(GCBlocks.MOON_ROCK);
        this.tag(GCBlockTags.BASE_STONE_MARS)
                .add(GCBlocks.MARS_STONE);
        this.tag(GCBlockTags.MOON_CARVER_REPLACEABLES)
                .add(GCBlocks.MOON_ROCK)
                .add(GCBlocks.MOON_SURFACE_ROCK)
                .add(GCBlocks.MOON_BASALT)
                .add(GCBlocks.OLIVINE_BASALT)
                .add(GCBlocks.RICH_OLIVINE_BASALT)
                .add(GCBlocks.MOON_DIRT)
                .add(GCBlocks.MOON_TURF)
                .add(GCBlocks.DENSE_ICE)
                .add(GCBlocks.LUNASLATE);
        this.tag(GCBlockTags.MARS_CARVER_REPLACEABLES)
                .add(GCBlocks.MARS_STONE)
                .add(GCBlocks.MARS_SUB_SURFACE_ROCK)
                .add(GCBlocks.MARS_SURFACE_ROCK)
                .add(GCBlocks.MARS_BASALT)
                .add(GCBlocks.MARS_SILTSTONE)
                .add(GCBlocks.MARS_BRECCIA)
                .add(GCBlocks.MARS_BASALTIC_SAND)
                .add(GCBlocks.MARS_FROST_REGOLITH)
                .add(GCBlocks.MARS_DEEP_STONE)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.VENUS_CARVER_REPLACEABLES)
                .add(GCBlocks.SOFT_VENUS_ROCK)
                .add(GCBlocks.HARD_VENUS_ROCK)
                .add(GCBlocks.SCORCHED_VENUS_ROCK)
                .add(GCBlocks.VOLCANIC_ROCK)
                .add(GCBlocks.PUMICE);
        this.tag(GCBlockTags.MERCURY_CARVER_REPLACEABLES)
                .add(GCBlocks.MERCURY_REGOLITH)
                .add(GCBlocks.MERCURY_COMPACTED_REGOLITH)
                .add(GCBlocks.MERCURY_FROST_REGOLITH)
                .add(GCBlocks.MERCURY_HOLLOW_DEPOSIT)
                .add(GCBlocks.MERCURY_BASALT)
                .add(GCBlocks.MERCURY_SHOCK_BRECCIA)
                .add(GCBlocks.MERCURY_GRAPHITE_ROCK)
                .add(GCBlocks.MERCURY_ALUMINUM_ORE)
                .add(GCBlocks.MERCURY_COPPER_ORE)
                .add(GCBlocks.MERCURY_TITANIUM_ORE)
                .add(GCBlocks.MERCURY_NATIVE_IRON_ORE)
                .add(GCBlocks.MERCURY_GRAPHITE_ORE)
                .add(GCBlocks.MERCURY_SULFIDE_ORE)
                .add(GCBlocks.MERCURY_NIOBIUM_ORE)
                .add(GCBlocks.MERCURY_GOLD_ORE)
                .add(GCBlocks.MERCURY_LEAD_ORE)
                .add(net.minecraft.world.level.block.Blocks.PACKED_ICE);
        this.tag(GCBlockTags.JUPITER_CARVER_REPLACEABLES)
                .add(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK)
                .add(GCBlocks.JUPITER_CORE_BRECCIA)
                .add(GCBlocks.JUPITER_PALLADIUM_ORE);
        this.tag(GCBlockTags.SATURN_CARVER_REPLACEABLES)
                .add(GCBlocks.SATURN_HELIUM_MANTLE_ROCK)
                .add(GCBlocks.SATURN_MAGNESIUM_ORE);
        this.tag(GCBlockTags.URANUS_CARVER_REPLACEABLES)
                .add(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK)
                .add(GCBlocks.URANUS_DIAMOND_BEARING_ROCK)
                .add(GCBlocks.URANUS_URANIUM_ORE);
        this.tag(GCBlockTags.NEPTUNE_CARVER_REPLACEABLES)
                .add(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK);
        this.tag(GCBlockTags.PHOBOS_CARVER_REPLACEABLES)
                .add(GCBlocks.PHOBOS_REGOLITH)
                .add(GCBlocks.PHOBOS_ROCK)
                .add(GCBlocks.PHOBOS_BRECCIA)
                .add(GCBlocks.PHOBOS_SLATE)
                .add(GCBlocks.RAW_METEORIC_IRON_BLOCK)
                .add(GCBlocks.PHOBOS_GRAPHITE_ORE)
                .add(GCBlocks.PHOBOS_IRON_ORE);
        this.tag(GCBlockTags.DEIMOS_CARVER_REPLACEABLES)
                .add(GCBlocks.DEIMOS_REGOLITH)
                .add(GCBlocks.DEIMOS_ROCK)
                .add(GCBlocks.DEIMOS_SLATE)
                .add(GCBlocks.DEIMOS_SILICON_ORE)
                .add(GCBlocks.DEIMOS_ALUMINUM_ORE)
                .add(GCBlocks.DEIMOS_IRON_ORE);
        this.tag(GCBlockTags.IO_CARVER_REPLACEABLES)
                .add(GCBlocks.IO_SULFUR_CRUST)
                .add(GCBlocks.IO_VOLCANIC_ROCK)
                .add(GCBlocks.IO_SILICATE_BASALT)
                .add(GCBlocks.IO_MAGMA_CRUST)
                .add(Blocks.MAGMA_BLOCK)
                .add(GCBlocks.IO_PALLADIUM_ORE)
                .add(GCBlocks.IO_SULFUR_ORE)
                .add(GCBlocks.IO_TITANIUM_ORE);
        this.tag(GCBlockTags.EUROPA_CARVER_REPLACEABLES)
                .add(GCBlocks.EUROPA_ICE_CRUST)
                .add(GCBlocks.EUROPA_LINEAE_ICE)
                .add(GCBlocks.EUROPA_SEABED_ROCK)
                .add(GCBlocks.DENSE_ICE)
                .add(Blocks.PACKED_ICE)
                .add(Blocks.BLUE_ICE)
                .add(Blocks.SNOW_BLOCK)
                .add(GCBlocks.EUROPA_NIOBIUM_ORE)
                .add(GCBlocks.EUROPA_IRON_ORE);
        this.tag(GCBlockTags.GANYMEDE_CARVER_REPLACEABLES)
                .add(GCBlocks.GANYMEDE_SULCI_ROCK)
                .add(GCBlocks.GANYMEDE_REGIO_ROCK)
                .add(GCBlocks.GANYMEDE_SLATE)
                .add(GCBlocks.DENSE_ICE)
                .add(Blocks.PACKED_ICE)
                .add(Blocks.SNOW_BLOCK)
                .add(GCBlocks.GANYMEDE_NIOBIUM_ORE)
                .add(GCBlocks.GANYMEDE_TITANIUM_ORE)
                .add(GCBlocks.GANYMEDE_PALLADIUM_ORE);
        this.tag(GCBlockTags.CALLISTO_CARVER_REPLACEABLES)
                .add(GCBlocks.CALLISTO_CRUST)
                .add(GCBlocks.CALLISTO_ROCK)
                .add(GCBlocks.CALLISTO_VALHALLA_BRECCIA)
                .add(GCBlocks.DENSE_ICE)
                .add(Blocks.PACKED_ICE)
                .add(GCBlocks.CALLISTO_IRON_ORE)
                .add(GCBlocks.CALLISTO_ALUMINUM_ORE)
                .add(GCBlocks.CALLISTO_NIOBIUM_ORE);
        this.tag(GCBlockTags.OLIVINE_CAVE_REPLACEABLES)
                .add(GCBlocks.LUNASLATE)
                .add(GCBlocks.MOON_ROCK);
        this.tag(GCBlockTags.OLIVINE_CAVE_INTERNALS)
                .add(GCBlocks.OLIVINE_BLOCK)
                .add(GCBlocks.OLIVINE_CLUSTER)
                .add(GCBlocks.BUDDING_OLIVINE);
        this.tag(GCBlockTags.MOON_CRATER_CARVER_REPLACEABLES)
                .add(GCBlocks.MOON_ROCK)
                .add(GCBlocks.MOON_SURFACE_ROCK)
                .add(GCBlocks.MOON_BASALT)
                .add(GCBlocks.OLIVINE_BASALT)
                .add(GCBlocks.RICH_OLIVINE_BASALT)
                .add(GCBlocks.MOON_DIRT)
                .add(GCBlocks.MOON_TURF)
                .add(GCBlocks.DENSE_ICE)
                .add(GCBlocks.LUNASLATE);
        this.tag(GCBlockTags.MARS_CRATER_CARVER_REPLACEABLES)
                .add(GCBlocks.MARS_STONE)
                .add(GCBlocks.MARS_SUB_SURFACE_ROCK)
                .add(GCBlocks.MARS_SURFACE_ROCK)
                .add(GCBlocks.MARS_BASALT)
                .add(GCBlocks.MARS_SILTSTONE)
                .add(GCBlocks.MARS_BRECCIA)
                .add(GCBlocks.MARS_BASALTIC_SAND)
                .add(GCBlocks.MARS_FROST_REGOLITH)
                .add(GCBlocks.MARS_DEEP_STONE)
                .add(GCBlocks.DENSE_ICE);

        this.tag(GCBlockTags.MOON_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.MOON_ROCK);
        this.tag(GCBlockTags.LUNASLATE_ORE_REPLACEABLES)
                .add(GCBlocks.LUNASLATE);
        this.tag(GCBlockTags.MOON_BASALT_ORE_REPLACEABLES)
                .add(GCBlocks.MOON_BASALT);
        this.tag(GCBlockTags.MARS_STONE_ORE_REPLACEABLES)
                .add(GCBlocks.MARS_STONE)
                .add(GCBlocks.MARS_SUB_SURFACE_ROCK)
                .add(GCBlocks.MARS_BASALT)
                .add(GCBlocks.MARS_SILTSTONE)
                .add(GCBlocks.MARS_BRECCIA)
                .add(GCBlocks.MARS_DEEP_STONE);
        this.tag(GCBlockTags.ASTEROID_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.ASTEROID_ROCK)
                .add(GCBlocks.ASTEROID_ROCK_1)
                .add(GCBlocks.ASTEROID_ROCK_2);
        this.tag(GCBlockTags.ASTEROID_MINABLE_NATURAL)
                .add(GCBlocks.ASTEROID_ROCK)
                .add(GCBlocks.ASTEROID_ROCK_1)
                .add(GCBlocks.ASTEROID_ROCK_2)
                .add(GCBlocks.DENSE_ICE)
                .add(GCBlocks.ASTEROID_GRAPHITE_ORE)
                .add(GCBlocks.ASTEROID_SILICON_ORE)
                .add(GCBlocks.ASTEROID_REDSTONE_ORE)
                .add(GCBlocks.ASTEROID_IRON_ORE)
                .add(GCBlocks.ASTEROID_ALUMINUM_ORE)
                .add(GCBlocks.ASTEROID_COPPER_ORE)
                .add(GCBlocks.ILMENITE_ORE)
                .add(GCBlocks.ASTEROID_NIOBIUM_ORE)
                .add(GCBlocks.ASTEROID_GOLD_ORE)
                .add(Blocks.DEEPSLATE_DIAMOND_ORE)
                .add(GCBlocks.JUPITER_PALLADIUM_ORE);
        this.tag(GCBlockTags.SOFT_VENUS_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.SOFT_VENUS_ROCK);
        this.tag(GCBlockTags.HARD_VENUS_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.HARD_VENUS_ROCK);
        this.tag(GCBlockTags.JUPITER_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK)
                .add(GCBlocks.JUPITER_CORE_BRECCIA);
        this.tag(GCBlockTags.SATURN_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.SATURN_HELIUM_MANTLE_ROCK);
        this.tag(GCBlockTags.URANUS_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK)
                .add(GCBlocks.URANUS_DIAMOND_BEARING_ROCK);
        this.tag(GCBlockTags.NEPTUNE_ROCK_ORE_REPLACEABLES)
                .add(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK);
        this.tag(GCBlockTags.TITAN_CARVER_REPLACEABLES)
                .add(GCBlocks.TITAN_THOLIN_SAND)
                .add(GCBlocks.TITAN_HYDROCARBON_CRUST)
                .add(GCBlocks.TITAN_WATER_ICE_ROCK)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.ENCELADUS_CARVER_REPLACEABLES)
                .add(GCBlocks.ENCELADUS_ICE_CRUST)
                .add(GCBlocks.ENCELADUS_TIGER_STRIPE_ICE)
                .add(GCBlocks.ENCELADUS_SEABED_ROCK)
                .add(GCBlocks.DENSE_ICE)
                .add(Blocks.PACKED_ICE)
                .add(Blocks.BLUE_ICE)
                .add(Blocks.SNOW_BLOCK);
        this.tag(GCBlockTags.TITANIA_CARVER_REPLACEABLES)
                .add(GCBlocks.TITANIA_ICE_SILICATE)
                .add(GCBlocks.TITANIA_FROST_CRUST)
                .add(GCBlocks.TITANIA_CHASM_SLATE)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.OBERON_CARVER_REPLACEABLES)
                .add(GCBlocks.OBERON_DARK_ROCK)
                .add(GCBlocks.OBERON_REDDISH_REGOLITH)
                .add(GCBlocks.OBERON_IMPACT_BRECCIA)
                .add(GCBlocks.DENSE_ICE);
        this.tag(GCBlockTags.TRITON_CARVER_REPLACEABLES)
                .add(GCBlocks.TRITON_NITROGEN_ICE)
                .add(GCBlocks.TRITON_CANTALOUPE_CRUST)
                .add(GCBlocks.TRITON_CRYO_BASALT)
                .add(GCBlocks.DENSE_ICE)
                .add(Blocks.PACKED_ICE);

        this.tag(GCBlockTags.ORE_BEARING_GROUND_MOON_ROCK)
                .add(GCBlocks.MOON_ROCK);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_LUNASLATE)
                .add(GCBlocks.LUNASLATE);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_MOON_BASALT)
                .add(GCBlocks.MOON_BASALT);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_MARS_STONE)
                .add(GCBlocks.MARS_STONE);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_ASTEROID_ROCK)
                .add(GCBlocks.ASTEROID_ROCK);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_SOFT_VENUS_ROCK)
                .add(GCBlocks.SOFT_VENUS_ROCK);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_HARD_VENUS_ROCK)
                .add(GCBlocks.HARD_VENUS_ROCK);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_MERCURY_BASALT)
                .add(GCBlocks.MERCURY_BASALT);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_JUPITER_STONE)
                .add(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK)
                .add(GCBlocks.JUPITER_CORE_BRECCIA);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_SATURN_STONE)
                .add(GCBlocks.SATURN_HELIUM_MANTLE_ROCK);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_URANUS_STONE)
                .add(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK);
        this.tag(GCBlockTags.ORE_BEARING_GROUND_NEPTUNE_STONE)
                .add(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK);

        this.tag(ConventionalBlockTags.ORES_IN_GROUND_STONE)
                .add(GCBlocks.SILICON_ORE)
                .add(GCBlocks.TIN_ORE)
                .add(GCBlocks.ALUMINUM_ORE)
                .add(GCBlocks.NIOBIUM_ORE);
        this.tag(ConventionalBlockTags.ORES_IN_GROUND_DEEPSLATE)
                .add(GCBlocks.DEEPSLATE_SILICON_ORE)
                .add(GCBlocks.DEEPSLATE_TIN_ORE)
                .add(GCBlocks.DEEPSLATE_ALUMINUM_ORE)
                .add(GCBlocks.DEEPSLATE_NIOBIUM_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_MOON_ROCK)
                .add(GCBlocks.MOON_COPPER_ORE)
                .add(GCBlocks.MOON_TIN_ORE)
                .add(GCBlocks.MOON_ALUMINUM_ORE)
                .add(GCBlocks.MOON_SILICON_ORE)
                .add(GCBlocks.MOON_NIOBIUM_ORE)
                .add(GCBlocks.MOON_GOLD_ORE)
                .add(GCBlocks.MOON_REDSTONE_ORE)
                .add(GCBlocks.MOON_IRON_ORE)
                .add(GCBlocks.MOON_CHEESE_ORE)
                .add(GCBlocks.LUNAR_SAPPHIRE_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_LUNASLATE)
                .add(GCBlocks.LUNASLATE_COPPER_ORE)
                .add(GCBlocks.LUNASLATE_TIN_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_MOON_BASALT)
                .add(GCBlocks.MOON_ILMENITE_ORE)
                .add(GCBlocks.OLIVINE_BASALT)
                .add(GCBlocks.RICH_OLIVINE_BASALT);
        this.tag(GCBlockTags.ORES_IN_GROUND_MARS_STONE)
                .add(GCBlocks.MARS_IRON_ORE)
                .add(GCBlocks.MARS_COPPER_ORE)
                .add(GCBlocks.MARS_TIN_ORE)
                .add(GCBlocks.MARS_SILICON_ORE)
                .add(GCBlocks.MARS_ALUMINUM_ORE)
                .add(GCBlocks.MARS_NIOBIUM_ORE)
                .add(GCBlocks.MARS_GOLD_ORE)
                .add(GCBlocks.MARS_REDSTONE_ORE)
                .add(GCBlocks.MARS_TITANIUM_ORE)
                .add(GCBlocks.MARS_GRAPHITE_ORE)
                .add(GCBlocks.DESH_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_ASTEROID_ROCK)
                .add(GCBlocks.ASTEROID_IRON_ORE)
                .add(GCBlocks.ASTEROID_SILICON_ORE)
                .add(GCBlocks.ASTEROID_ALUMINUM_ORE)
                .add(GCBlocks.ASTEROID_NIOBIUM_ORE)
                .add(GCBlocks.ASTEROID_GOLD_ORE)
                .add(GCBlocks.ASTEROID_GRAPHITE_ORE)
                .add(GCBlocks.ASTEROID_COPPER_ORE)
                .add(GCBlocks.ASTEROID_REDSTONE_ORE)
                .add(GCBlocks.ILMENITE_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_SOFT_VENUS_ROCK)
                .add(GCBlocks.VENUS_COPPER_ORE)
                .add(GCBlocks.VENUS_TIN_ORE)
                .add(GCBlocks.VENUS_ALUMINUM_ORE)
                .add(GCBlocks.VENUS_IRON_ORE)
                .add(GCBlocks.VENUS_GOLD_ORE)
                .add(GCBlocks.VENUS_REDSTONE_ORE)
                .add(GCBlocks.VENUS_SILICON_ORE)
                .add(GCBlocks.SOLAR_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_HARD_VENUS_ROCK)
                .add(GCBlocks.VENUS_NIOBIUM_ORE)
                .add(GCBlocks.VENUS_TITANIUM_ORE)
                .add(GCBlocks.GALENA_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_MERCURY_BASALT)
                .add(GCBlocks.MERCURY_ALUMINUM_ORE)
                .add(GCBlocks.MERCURY_COPPER_ORE)
                .add(GCBlocks.MERCURY_TITANIUM_ORE)
                .add(GCBlocks.MERCURY_NATIVE_IRON_ORE)
                .add(GCBlocks.MERCURY_GRAPHITE_ORE)
                .add(GCBlocks.MERCURY_SULFIDE_ORE)
                .add(GCBlocks.MERCURY_NIOBIUM_ORE)
                .add(GCBlocks.MERCURY_GOLD_ORE)
                .add(GCBlocks.MERCURY_LEAD_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_JUPITER_STONE)
                .add(GCBlocks.JUPITER_PALLADIUM_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_SATURN_STONE)
                .add(GCBlocks.SATURN_MAGNESIUM_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_URANUS_STONE)
                .add(GCBlocks.URANUS_URANIUM_ORE);
        this.tag(GCBlockTags.ORES_IN_GROUND_NEPTUNE_STONE);

        // Ores that drop more than one item on average without fortune
        this.tag(ConventionalBlockTags.ORE_RATES_DENSE)
                .add(GCBlocks.MOON_COPPER_ORE)
                .add(GCBlocks.LUNASLATE_COPPER_ORE)
                .add(GCBlocks.MARS_COPPER_ORE)
                .add(GCBlocks.ASTEROID_COPPER_ORE)
                .add(GCBlocks.VENUS_COPPER_ORE)
                .add(GCBlocks.SILICON_ORE)
                .add(GCBlocks.DEEPSLATE_SILICON_ORE)
                .add(GCBlocks.MOON_SILICON_ORE)
                .add(GCBlocks.MARS_SILICON_ORE)
                .add(GCBlocks.ASTEROID_SILICON_ORE)
                .add(GCBlocks.VENUS_SILICON_ORE)
                .add(GCBlocks.MOON_REDSTONE_ORE)
                .add(GCBlocks.MARS_REDSTONE_ORE)
                .add(GCBlocks.ASTEROID_REDSTONE_ORE)
                .add(GCBlocks.VENUS_REDSTONE_ORE)
                .add(GCBlocks.MARS_GRAPHITE_ORE)
                .add(GCBlocks.ASTEROID_GRAPHITE_ORE)
                .add(GCBlocks.TIN_ORE)
                .add(GCBlocks.DEEPSLATE_TIN_ORE)
                .add(GCBlocks.MOON_TIN_ORE)
                .add(GCBlocks.LUNASLATE_TIN_ORE)
                .add(GCBlocks.MARS_TIN_ORE)
                .add(GCBlocks.VENUS_TIN_ORE)
                .add(GCBlocks.MOON_CHEESE_ORE)
                .add(GCBlocks.OLIVINE_BASALT)
                .add(GCBlocks.MERCURY_COPPER_ORE)
                .add(GCBlocks.MERCURY_GRAPHITE_ORE)
                .add(GCBlocks.MERCURY_SULFIDE_ORE);

        // Ores that drop one item on average without fortune
        this.tag(ConventionalBlockTags.ORE_RATES_SINGULAR)
                .add(GCBlocks.MOON_IRON_ORE)
                .add(GCBlocks.MARS_IRON_ORE)
                .add(GCBlocks.ASTEROID_IRON_ORE)
                .add(GCBlocks.VENUS_IRON_ORE)
                .add(GCBlocks.ALUMINUM_ORE)
                .add(GCBlocks.DEEPSLATE_ALUMINUM_ORE)
                .add(GCBlocks.MOON_ALUMINUM_ORE)
                .add(GCBlocks.MARS_ALUMINUM_ORE)
                .add(GCBlocks.NIOBIUM_ORE)
                .add(GCBlocks.DEEPSLATE_NIOBIUM_ORE)
                .add(GCBlocks.MOON_NIOBIUM_ORE)
                .add(GCBlocks.MARS_NIOBIUM_ORE)
                .add(GCBlocks.ASTEROID_NIOBIUM_ORE)
                .add(GCBlocks.MERCURY_NIOBIUM_ORE)
                .add(GCBlocks.VENUS_NIOBIUM_ORE)
                .add(GCBlocks.MOON_GOLD_ORE)
                .add(GCBlocks.MARS_GOLD_ORE)
                .add(GCBlocks.ASTEROID_GOLD_ORE)
                .add(GCBlocks.MERCURY_GOLD_ORE)
                .add(GCBlocks.VENUS_GOLD_ORE)
                .add(GCBlocks.ASTEROID_ALUMINUM_ORE)
                .add(GCBlocks.VENUS_ALUMINUM_ORE)
                .add(GCBlocks.LUNAR_SAPPHIRE_ORE)
                .add(GCBlocks.RICH_OLIVINE_BASALT)
                .add(GCBlocks.FALLEN_METEOR)
                .add(GCBlocks.DESH_ORE)
                .add(GCBlocks.ILMENITE_ORE)
                .add(GCBlocks.MOON_ILMENITE_ORE)
                .add(GCBlocks.MARS_TITANIUM_ORE)
                .add(GCBlocks.VENUS_TITANIUM_ORE)
                .add(GCBlocks.GALENA_ORE)
                .add(GCBlocks.MERCURY_LEAD_ORE)
                .add(GCBlocks.SOLAR_ORE)
                .add(GCBlocks.MERCURY_ALUMINUM_ORE)
                .add(GCBlocks.MERCURY_TITANIUM_ORE)
                .add(GCBlocks.MERCURY_NATIVE_IRON_ORE)
                .add(GCBlocks.JUPITER_PALLADIUM_ORE)
                .add(GCBlocks.SATURN_MAGNESIUM_ORE)
                .add(GCBlocks.URANUS_URANIUM_ORE);

        // ORE TAGS
        this.tag(BlockTags.IRON_ORES)
                .add(GCBlocks.MOON_IRON_ORE)
                .add(GCBlocks.MARS_IRON_ORE)
                .add(GCBlocks.ASTEROID_IRON_ORE)
                .add(GCBlocks.VENUS_IRON_ORE)
                .add(GCBlocks.MERCURY_NATIVE_IRON_ORE);
        this.tag(BlockTags.COPPER_ORES)
                .add(GCBlocks.MOON_COPPER_ORE)
                .add(GCBlocks.LUNASLATE_COPPER_ORE)
                .add(GCBlocks.MARS_COPPER_ORE)
                .add(GCBlocks.ASTEROID_COPPER_ORE)
                .add(GCBlocks.VENUS_COPPER_ORE)
                .add(GCBlocks.MERCURY_COPPER_ORE);
        this.tag(BlockTags.GOLD_ORES)
                .add(GCBlocks.MOON_GOLD_ORE)
                .add(GCBlocks.MARS_GOLD_ORE)
                .add(GCBlocks.ASTEROID_GOLD_ORE)
                .add(GCBlocks.MERCURY_GOLD_ORE)
                .add(GCBlocks.VENUS_GOLD_ORE);
        this.tag(BlockTags.REDSTONE_ORES)
                .add(GCBlocks.MOON_REDSTONE_ORE)
                .add(GCBlocks.MARS_REDSTONE_ORE)
                .add(GCBlocks.ASTEROID_REDSTONE_ORE)
                .add(GCBlocks.VENUS_REDSTONE_ORE);
        this.tag(GCBlockTags.SILICON_ORES)
                .add(GCBlocks.SILICON_ORE)
                .add(GCBlocks.DEEPSLATE_SILICON_ORE)
                .add(GCBlocks.MOON_SILICON_ORE)
                .add(GCBlocks.MARS_SILICON_ORE)
                .add(GCBlocks.ASTEROID_SILICON_ORE)
                .add(GCBlocks.VENUS_SILICON_ORE);
        this.tag(GCBlockTags.TIN_ORES)
                .add(GCBlocks.TIN_ORE)
                .add(GCBlocks.DEEPSLATE_TIN_ORE)
                .add(GCBlocks.MOON_TIN_ORE)
                .add(GCBlocks.LUNASLATE_TIN_ORE)
                .add(GCBlocks.MARS_TIN_ORE)
                .add(GCBlocks.VENUS_TIN_ORE);
        this.tag(GCBlockTags.ALUMINUM_ORES)
                .add(GCBlocks.ALUMINUM_ORE)
                .add(GCBlocks.DEEPSLATE_ALUMINUM_ORE)
                .add(GCBlocks.MOON_ALUMINUM_ORE)
                .add(GCBlocks.MARS_ALUMINUM_ORE)
                .add(GCBlocks.ASTEROID_ALUMINUM_ORE)
                .add(GCBlocks.VENUS_ALUMINUM_ORE)
                .add(GCBlocks.MERCURY_ALUMINUM_ORE);
        this.tag(GCBlockTags.CHEESE_ORES)
                .add(GCBlocks.MOON_CHEESE_ORE);
        this.tag(GCBlockTags.LUNAR_SAPPHIRE_ORES)
                .add(GCBlocks.LUNAR_SAPPHIRE_ORE);
        this.tag(GCBlockTags.OLIVINE_ORES)
                .add(GCBlocks.OLIVINE_BASALT)
                .add(GCBlocks.RICH_OLIVINE_BASALT);
        this.tag(GCBlockTags.METEORIC_IRON_ORES)
                .add(GCBlocks.FALLEN_METEOR);
        this.tag(GCBlockTags.DESH_ORES)
                .add(GCBlocks.DESH_ORE);
        this.tag(GCBlockTags.TITANIUM_ORES)
                .add(GCBlocks.ILMENITE_ORE)
                .add(GCBlocks.MOON_ILMENITE_ORE)
                .add(GCBlocks.MARS_TITANIUM_ORE)
                .add(GCBlocks.VENUS_TITANIUM_ORE)
                .add(GCBlocks.MERCURY_TITANIUM_ORE);
        this.tag(GCBlockTags.LEAD_ORES)
                .add(GCBlocks.GALENA_ORE)
                .add(GCBlocks.MERCURY_LEAD_ORE);
        this.tag(GCBlockTags.SOLAR_ORES)
                .add(GCBlocks.SOLAR_ORE);
        this.tag(GCBlockTags.NIOBIUM_ORES)
                .add(GCBlocks.NIOBIUM_ORE)
                .add(GCBlocks.DEEPSLATE_NIOBIUM_ORE)
                .add(GCBlocks.MOON_NIOBIUM_ORE)
                .add(GCBlocks.MARS_NIOBIUM_ORE)
                .add(GCBlocks.ASTEROID_NIOBIUM_ORE)
                .add(GCBlocks.MERCURY_NIOBIUM_ORE)
                .add(GCBlocks.VENUS_NIOBIUM_ORE)
                .add(GCBlocks.ENCELADUS_NIOBIUM_ORE)
                .add(GCBlocks.OBERON_NIOBIUM_ORE);
        this.tag(GCBlockTags.PALLADIUM_ORES)
                .add(GCBlocks.JUPITER_PALLADIUM_ORE);
        this.tag(GCBlockTags.MAGNESIUM_ORES)
                .add(GCBlocks.SATURN_MAGNESIUM_ORE)
                .add(GCBlocks.TITAN_MAGNESIUM_ORE)
                .add(GCBlocks.ENCELADUS_MAGNESIUM_ORE);
        this.tag(GCBlockTags.URANIUM_ORES)
                .add(GCBlocks.URANUS_URANIUM_ORE)
                .add(GCBlocks.TITANIA_URANIUM_ORE)
                .add(GCBlocks.OBERON_URANIUM_ORE);
        this.tag(ConventionalBlockTags.ORES)
                .addTag(BlockTags.IRON_ORES)
                .addTag(BlockTags.COPPER_ORES)
                .addTag(BlockTags.GOLD_ORES)
                .addTag(BlockTags.REDSTONE_ORES)
                .addTag(GCBlockTags.SILICON_ORES)
                .addTag(GCBlockTags.TIN_ORES)
                .addTag(GCBlockTags.ALUMINUM_ORES)
                .addTag(GCBlockTags.NIOBIUM_ORES)
                .addTag(GCBlockTags.PALLADIUM_ORES)
                .addTag(GCBlockTags.MAGNESIUM_ORES)
                .addTag(GCBlockTags.URANIUM_ORES)
                .addTag(GCBlockTags.CHEESE_ORES)
                .addTag(GCBlockTags.LUNAR_SAPPHIRE_ORES)
                .addTag(GCBlockTags.OLIVINE_ORES)
                .addTag(GCBlockTags.METEORIC_IRON_ORES)
                .addTag(GCBlockTags.DESH_ORES)
                .addTag(GCBlockTags.TITANIUM_ORES)
                .addTag(GCBlockTags.LEAD_ORES)
                .addTag(GCBlockTags.SOLAR_ORES)
                .add(GCBlocks.MERCURY_GRAPHITE_ORE)
                .add(GCBlocks.MARS_GRAPHITE_ORE)
                .add(GCBlocks.ASTEROID_GRAPHITE_ORE)
                .add(GCBlocks.MERCURY_SULFIDE_ORE);

        // STORAGE BLOCK TAGS
        this.tag(GCBlockTags.TIN_BLOCKS)
                .add(GCBlocks.TIN_BLOCK);
        this.tag(GCBlockTags.ALUMINUM_BLOCKS)
                .add(GCBlocks.ALUMINUM_BLOCK);
        this.tag(GCBlockTags.METEORIC_IRON_BLOCKS)
                .add(GCBlocks.METEORIC_IRON_BLOCK);
        this.tag(GCBlockTags.DESH_BLOCKS)
                .add(GCBlocks.DESH_BLOCK);
        this.tag(GCBlockTags.TITANIUM_BLOCKS)
                .add(GCBlocks.TITANIUM_BLOCK);
        this.tag(GCBlockTags.LEAD_BLOCKS)
                .add(GCBlocks.LEAD_BLOCK);
        this.tag(GCBlockTags.NIOBIUM_BLOCKS)
                .add(GCBlocks.NIOBIUM_BLOCK);
        this.tag(GCBlockTags.FERRONIOBIUM_BLOCKS)
                .add(GCBlocks.FERRONIOBIUM_BLOCK);
        this.tag(GCBlockTags.PALLADIUM_BLOCKS)
                .add(GCBlocks.PALLADIUM_BLOCK);
        this.tag(GCBlockTags.MAGNESIUM_BLOCKS)
                .add(GCBlocks.MAGNESIUM_BLOCK);
        this.tag(GCBlockTags.URANIUM_BLOCKS)
                .add(GCBlocks.URANIUM_BLOCK);
        this.tag(GCBlockTags.LONSDALEITE_BLOCKS)
                .add(GCBlocks.LONSDALEITE_BLOCK);

        this.tag(GCBlockTags.SILICON_BLOCKS)
                .add(GCBlocks.SILICON_BLOCK);
        this.tag(GCBlockTags.CHEESE_BLOCKS)
                .add(GCBlocks.MOON_CHEESE_BLOCK);
        this.tag(GCBlockTags.LUNAR_SAPPHIRE_BLOCKS)
                .add(GCBlocks.LUNAR_SAPPHIRE_BLOCK);
        this.tag(GCBlockTags.OLIVINE_BLOCKS)
                .add(GCBlocks.OLIVINE_BLOCK)
                .add(GCBlocks.BUDDING_OLIVINE);

        this.tag(GCBlockTags.RAW_TIN_BLOCKS)
                .add(GCBlocks.RAW_TIN_BLOCK);
        this.tag(GCBlockTags.RAW_ALUMINUM_BLOCKS)
                .add(GCBlocks.RAW_ALUMINUM_BLOCK);
        this.tag(GCBlockTags.RAW_METEORIC_IRON_BLOCKS)
                .add(GCBlocks.RAW_METEORIC_IRON_BLOCK);
        this.tag(GCBlockTags.RAW_DESH_BLOCKS)
                .add(GCBlocks.RAW_DESH_BLOCK);
        this.tag(GCBlockTags.RAW_TITANIUM_BLOCKS)
                .add(GCBlocks.RAW_TITANIUM_BLOCK);
        this.tag(GCBlockTags.RAW_LEAD_BLOCKS)
                .add(GCBlocks.RAW_LEAD_BLOCK);
        this.tag(GCBlockTags.RAW_NIOBIUM_BLOCKS)
                .add(GCBlocks.RAW_NIOBIUM_BLOCK);
        this.tag(GCBlockTags.RAW_PALLADIUM_BLOCKS)
                .add(GCBlocks.RAW_PALLADIUM_BLOCK);
        this.tag(GCBlockTags.RAW_MAGNESIUM_BLOCKS)
                .add(GCBlocks.RAW_MAGNESIUM_BLOCK);
        this.tag(GCBlockTags.RAW_URANIUM_BLOCKS)
                .add(GCBlocks.RAW_URANIUM_BLOCK);

        this.tag(ConventionalBlockTags.STORAGE_BLOCKS)
                .addTag(GCBlockTags.TIN_BLOCKS)
                .addTag(GCBlockTags.ALUMINUM_BLOCKS)
                .addTag(GCBlockTags.METEORIC_IRON_BLOCKS)
                .addTag(GCBlockTags.DESH_BLOCKS)
                .addTag(GCBlockTags.TITANIUM_BLOCKS)
                .addTag(GCBlockTags.LEAD_BLOCKS)
                .addTag(GCBlockTags.NIOBIUM_BLOCKS)
                .addTag(GCBlockTags.FERRONIOBIUM_BLOCKS)
                .addTag(GCBlockTags.PALLADIUM_BLOCKS)
                .addTag(GCBlockTags.MAGNESIUM_BLOCKS)
                .addTag(GCBlockTags.URANIUM_BLOCKS)
                .addTag(GCBlockTags.LONSDALEITE_BLOCKS)
                .addTag(GCBlockTags.SILICON_BLOCKS)
                .addTag(GCBlockTags.CHEESE_BLOCKS)
                .addTag(GCBlockTags.LUNAR_SAPPHIRE_BLOCKS)
                .addTag(GCBlockTags.OLIVINE_BLOCKS)
                .addTag(GCBlockTags.RAW_TIN_BLOCKS)
                .addTag(GCBlockTags.RAW_ALUMINUM_BLOCKS)
                .addTag(GCBlockTags.RAW_METEORIC_IRON_BLOCKS)
                .addTag(GCBlockTags.RAW_DESH_BLOCKS)
                .addTag(GCBlockTags.RAW_TITANIUM_BLOCKS)
                .addTag(GCBlockTags.RAW_LEAD_BLOCKS)
                .addTag(GCBlockTags.RAW_NIOBIUM_BLOCKS)
                .addTag(GCBlockTags.RAW_PALLADIUM_BLOCKS)
                .addTag(GCBlockTags.RAW_MAGNESIUM_BLOCKS)
                .addTag(GCBlockTags.RAW_URANIUM_BLOCKS);

        this.tag(ConventionalBlockTags.STONES)
                .add(GCBlocks.MOON_SURFACE_ROCK)
                .add(GCBlocks.MOON_ROCK)
                .add(GCBlocks.MOON_BASALT)
                .add(GCBlocks.POLISHED_MOON_ROCK)
                .add(GCBlocks.CHISELED_MOON_ROCK_BRICK)
                .add(GCBlocks.MOON_ROCK_PILLAR)
                .add(GCBlocks.LUNASLATE)
                .add(GCBlocks.MARS_SURFACE_ROCK)
                .add(GCBlocks.MARS_SUB_SURFACE_ROCK)
                .add(GCBlocks.MARS_STONE)
                .add(GCBlocks.MARS_BASALT)
                .add(GCBlocks.MARS_SILTSTONE)
                .add(GCBlocks.MARS_BRECCIA)
                .add(GCBlocks.MARS_DEEP_STONE)
                .add(GCBlocks.SOFT_VENUS_ROCK)
                .add(GCBlocks.HARD_VENUS_ROCK)
                .add(GCBlocks.SCORCHED_VENUS_ROCK)
                .add(GCBlocks.VOLCANIC_ROCK)
                .add(GCBlocks.PUMICE)
                .add(GCBlocks.MERCURY_BASALT)
                .add(GCBlocks.MERCURY_SHOCK_BRECCIA)
                .add(GCBlocks.MERCURY_GRAPHITE_ROCK)
                .add(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK)
                .add(GCBlocks.JUPITER_CORE_BRECCIA)
                .add(GCBlocks.SATURN_HELIUM_MANTLE_ROCK)
                .add(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK)
                .add(GCBlocks.URANUS_DIAMOND_BEARING_ROCK)
                .add(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK);

        this.tag(GCBlockTags.MOON_COBBLESTONES)
                .add(GCBlocks.COBBLED_MOON_ROCK);
        this.tag(GCBlockTags.LUNASLATE_COBBLESTONES)
                .add(GCBlocks.COBBLED_LUNASLATE);
        this.tag(GCBlockTags.MARS_COBBLESTONES)
                .add(GCBlocks.MARS_COBBLESTONE);
        this.tag(ConventionalBlockTags.COBBLESTONES)
                .addTag(GCBlockTags.MOON_COBBLESTONES)
                .addTag(GCBlockTags.LUNASLATE_COBBLESTONES)
                .addTag(GCBlockTags.MARS_COBBLESTONES);

        this.tag(GCBlockTags.ASTEROID_ROCKS)
                .add(GCBlocks.ASTEROID_ROCK)
                .add(GCBlocks.ASTEROID_ROCK_1)
                .add(GCBlocks.ASTEROID_ROCK_2);

        this.tag(BlockTags.ICE)
                .add(GCBlocks.DENSE_ICE);

        this.tag(ConventionalBlockTags.CLUSTERS)
                .add(GCBlocks.OLIVINE_CLUSTER);

        this.tag(ConventionalBlockTags.BUDDING_BLOCKS)
                .add(GCBlocks.BUDDING_OLIVINE);
        this.tag(ConventionalBlockTags.BUDS)
                .add(GCBlocks.OLIVINE_CLUSTER);

        this.tag(BlockTags.DIRT)
                .add(GCBlocks.MOON_DIRT)
                .add(GCBlocks.MOON_TURF)
                .add(GCBlocks.MOON_DIRT_PATH);

        this.tag(BlockTags.SAND)
                .add(GCBlocks.MERCURY_REGOLITH)
                .add(GCBlocks.MERCURY_FROST_REGOLITH);

        this.tag(BlockTags.SMELTS_TO_GLASS)
                .add(GCBlocks.MERCURY_REGOLITH)
                .add(GCBlocks.MERCURY_FROST_REGOLITH)
                .add(GCBlocks.MOON_TURF);

        this.tag(BlockTags.LEAVES)
                .add(GCBlocks.MOON_CHEESE_LEAVES);

        this.tag(BlockTags.LOGS)
                .add(GCBlocks.MOON_CHEESE_LOG);

        this.tag(BlockTags.STONE_BRICKS)
                .add(GCBlocks.MOON_ROCK_BRICK)
                .add(GCBlocks.CRACKED_MOON_ROCK_BRICK)
                .add(GCBlocks.CHISELED_MOON_ROCK_BRICK)
                .add(GCBlocks.MOON_BASALT_BRICK)
                .add(GCBlocks.CRACKED_MOON_BASALT_BRICK)
                .add(GCBlocks.MERCURY_BASALT_BRICK);

        this.tag(BlockTags.BEACON_BASE_BLOCKS)
                .add(GCBlocks.TIN_BLOCK)
                .add(GCBlocks.ALUMINUM_BLOCK)
                .add(GCBlocks.METEORIC_IRON_BLOCK)
                .add(GCBlocks.DESH_BLOCK)
                .add(GCBlocks.TITANIUM_BLOCK)
                .add(GCBlocks.LEAD_BLOCK)
                .add(GCBlocks.NIOBIUM_BLOCK)
                .add(GCBlocks.FERRONIOBIUM_BLOCK)
                .add(GCBlocks.STEEL_DECORATION.block())
                .add(GCBlocks.BRONZE_DECORATION.block())
                .add(GCBlocks.COPPER_DECORATION.block())
                .add(GCBlocks.IRON_DECORATION.block())
                .add(GCBlocks.TIN_DECORATION.block())
                .add(GCBlocks.ALUMINUM_DECORATION.block())
                .add(GCBlocks.METEORIC_IRON_DECORATION.block())
                .add(GCBlocks.TITANIUM_DECORATION.block());

        this.tag(ConventionalBlockTags.CHESTS)
                .add(GCBlocks.PARACHEST);
        this.tag(ConventionalBlockTags.WOODEN_CHESTS)
                .add(GCBlocks.PARACHEST);

        this.tag(ConventionalBlockTags.PLAYER_WORKSTATIONS_FURNACES)
                .add(GCBlocks.ELECTRIC_FURNACE)
                .add(GCBlocks.ELECTRIC_ARC_FURNACE);
        this.tag(ConventionalBlockTags.PLAYER_WORKSTATIONS_CRAFTING_TABLES)
                .add(GCBlocks.ROCKET_WORKBENCH)
                .add(GCBlocks.CIRCUIT_FABRICATOR)
                .add(GCBlocks.COMPRESSOR)
                .add(GCBlocks.ELECTRIC_COMPRESSOR);

        this.tag(GCBlockTags.TORCHES)
                .add(GCBlocks.GLOWSTONE_TORCH)
                .add(GCBlocks.UNLIT_TORCH)
                .add(GCBlocks.UNLIT_SOUL_TORCH)
                .add(GCBlocks.GLOWSTONE_WALL_TORCH)
                .add(GCBlocks.UNLIT_WALL_TORCH)
                .add(GCBlocks.UNLIT_SOUL_WALL_TORCH);
        this.tag(GCBlockTags.WALL_TORCHES)
                .add(GCBlocks.GLOWSTONE_WALL_TORCH)
                .add(GCBlocks.UNLIT_WALL_TORCH)
                .add(GCBlocks.UNLIT_SOUL_WALL_TORCH);
        this.tag(GCBlockTags.LANTERNS)
                .add(GCBlocks.GLOWSTONE_LANTERN)
                .add(GCBlocks.UNLIT_LANTERN)
                .add(GCBlocks.UNLIT_SOUL_LANTERN);

        this.tag(GCBlockTags.MACHINES).add(
                GCBlocks.CIRCUIT_FABRICATOR,
                GCBlocks.COMPRESSOR,
                GCBlocks.ELECTRIC_COMPRESSOR,
                GCBlocks.COAL_GENERATOR,
                GCBlocks.GEOTHERMAL_GENERATOR,
                GCBlocks.BASIC_SOLAR_PANEL,
                GCBlocks.ADVANCED_SOLAR_PANEL,
                GCBlocks.ENERGY_STORAGE_MODULE,
                GCBlocks.ELECTRIC_FURNACE,
                GCBlocks.ELECTRIC_ARC_FURNACE,
                GCBlocks.INDUSTRIAL_ARC_FURNACE,
                GCBlocks.INDUSTRIAL_ROLLING_PRESS,
                GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY,
                GCBlocks.METALLURGY_CORE,
                GCBlocks.CHEMISTRY_CORE,
                GCBlocks.MACHINING_CORE,
                GCBlocks.PROPULSION_CORE,
                GCBlocks.SCIENCE_CORE,
                GCBlocks.AEROSPACE_CHASSIS,
                GCBlocks.HEAVY_ENGINEERING_BLOCK,
                GCBlocks.UNIVERSAL_IO_PORT,
                GCBlocks.ENERGY_IO_PORT,
                GCBlocks.FLUID_IO_PORT,
                GCBlocks.ITEM_IO_PORT,
                GCBlocks.REINFORCED_CHAMBER_GLASS,
                GCBlocks.REFINERY,
                GCBlocks.REGOLITH_THERMAL_DESORBER,
                GCBlocks.ISOTOPIC_CENTRIFUGE,
                GCBlocks.HELIUM3_FUSION_REACTOR,
                GCBlocks.FUSION_CELL_SYNTHESIZER,
                GCBlocks.VACUUM_METALLURGIC_INFUSER,
                GCBlocks.CHEMICAL_LEACHING_PLANT,
                GCBlocks.COMPOSITE_AUTOCLAVE,
                GCBlocks.ELECTROLYTIC_SEPARATOR,
                GCBlocks.WATER_PURIFIER,
                GCBlocks.STATION_WATER_MONITOR,
                GCBlocks.WATER_TANK,
                GCBlocks.BEAM_RECEIVER,
                GCBlocks.BEAM_REFLECTOR,
                GCBlocks.ATMOSPHERIC_FRACTIONATOR,
                GCBlocks.SABATIER_CHEMICAL_REACTOR,
                GCBlocks.AERO_REFURBISHMENT_BENCH,
                GCBlocks.RESEARCH_WORKBENCH,
                GCBlocks.OBSERVATORY_TELESCOPE,
                GCBlocks.GEOLOGICAL_ANALYZER,
                GCBlocks.ENVIRONMENTAL_TEST_CHAMBER,
                GCBlocks.ZERO_G_RESEARCH_CHAMBER,
                GCBlocks.AEROSPACE_RD_TERMINAL,
                GCBlocks.RESEARCH_DATA_LINK,
                GCBlocks.TELEMETRY_ANALYZER,
                GCBlocks.FUSION_REACTOR_CASING,
                GCBlocks.FUSION_MAGNET_COIL,
                GCBlocks.FUSION_PLASMA_GLASS,
                GCBlocks.FUEL_LOADER,
                GCBlocks.CARGO_LOADER,
                GCBlocks.CARGO_UNLOADER,
                GCBlocks.LAUNCH_CONTROLLER,
                GCBlocks.LANDING_PAD_TERMINAL,
                GCBlocks.VEHICLE_PAD_TERMINAL,
                GCBlocks.OXYGEN_COLLECTOR,
                GCBlocks.OXYGEN_SEALER,
                GCBlocks.GRAVITY_NORMALIZER,
                GCBlocks.STATION_CONTROLLER,
                GCBlocks.DOCKING_PORT,
                GCBlocks.OXYGEN_DECOMPRESSOR,
                GCBlocks.OXYGEN_DETECTOR,
                GCBlocks.PRESSURE_GAUGE,
                GCBlocks.KLAXON_ALARM,
                GCBlocks.OXYGEN_COMPRESSOR,
                GCBlocks.GAS_COMPRESSOR,
                GCBlocks.OXYGEN_STORAGE_MODULE,
                GCBlocks.FOOD_CANNER,
                GCBlocks.ROCKET_WORKBENCH
        );

        this.tag(GCBlockTags.GLASS_FLUID_PIPES).add(GCBlocks.GLASS_FLUID_PIPE).addTag(GCBlockTags.STAINED_GLASS_FLUID_PIPES);
        this.tag(GCBlockTags.SEALABLE_FLUID_PIPES).add(GCBlocks.SEALABLE_FLUID_PIPE).addTag(GCBlockTags.STAINED_SEALABLE_FLUID_PIPES);
        for (Map.Entry<DyeColor, TagKey<Block>> entry : DYED_BLOCK_TAGS.entrySet()) {
            PipeColor color = PipeColor.fromDye(entry.getKey());
            Block glassPipe = GCBlocks.GLASS_FLUID_PIPES.get(color);
            Block sealablePipe = GCBlocks.SEALABLE_FLUID_PIPES.get(color);
            this.tag(entry.getValue()).add(glassPipe, sealablePipe);
            this.tag(GCBlockTags.STAINED_GLASS_FLUID_PIPES).add(glassPipe);
            this.tag(GCBlockTags.STAINED_SEALABLE_FLUID_PIPES).add(sealablePipe);
        }

        this.addColorSet(GCBlocks.FLAGS, GCBlockTags.FLAGS);

        this.tag(ConventionalBlockTags.VILLAGER_JOB_SITES)
                .add(GCBlocks.LUNAR_CARTOGRAPHY_TABLE);

        this.tag(BlockTags.CLIMBABLE)
                .add(GCBlocks.TIN_LADDER)
                .add(GCBlocks.CAVERNOUS_VINES)
                .add(GCBlocks.CAVERNOUS_VINES_PLANT);

        this.tag(BlockTags.WALL_POST_OVERRIDE)
                .add(GCBlocks.GLOWSTONE_TORCH)
                .add(GCBlocks.UNLIT_TORCH)
                .add(GCBlocks.UNLIT_SOUL_TORCH);

        this.tag(BlockTags.DRAGON_IMMUNE)
                .add(GCBlocks.AIR_LOCK_SEAL);

        this.tag(BlockTags.WITHER_IMMUNE)
                .add(GCBlocks.AIR_LOCK_SEAL);

        this.tag(BlockTags.DOORS)
                .add(GCBlocks.METEORIC_IRON_DOOR);

        this.tag(ConventionalBlockTags.GLASS_BLOCKS)
                .add(GCBlocks.VACUUM_GLASS)
                .add(GCBlocks.CLEAR_VACUUM_GLASS)
                .add(GCBlocks.STRONG_VACUUM_GLASS)
                .add(GCBlocks.MOON_GLASS)
                .add(GCBlocks.OLIVINE_GLASS);

        this.tag(ConventionalBlockTags.GLASS_BLOCKS_COLORLESS)
                .add(GCBlocks.CLEAR_VACUUM_GLASS)
                .add(GCBlocks.MOON_GLASS);

        this.tag(ConventionalBlockTags.GLASS_BLOCKS_TINTED)
                .add(GCBlocks.VACUUM_GLASS)
                .add(GCBlocks.STRONG_VACUUM_GLASS);

        this.tag(ConventionalBlockTags.GLASS_PANES)
                .add(GCBlocks.MOON_GLASS_PANE)
                .add(GCBlocks.OLIVINE_GLASS_PANE);

        this.tag(ConventionalBlockTags.GLASS_PANES_COLORLESS)
                .add(GCBlocks.MOON_GLASS_PANE);

        this.tag(BlockTags.IMPERMEABLE)
                .add(GCBlocks.VACUUM_GLASS)
                .add(GCBlocks.CLEAR_VACUUM_GLASS)
                .add(GCBlocks.STRONG_VACUUM_GLASS)
                .add(GCBlocks.MOON_GLASS)
                .add(GCBlocks.OLIVINE_GLASS);

        this.tag(BlockTags.ENDERMAN_HOLDABLE)
                .add(GCBlocks.MOON_TURF)
                .add(GCBlocks.FALLEN_METEOR);

        // Cheese Candle Tags
        this.tag(BlockTags.CANDLE_CAKES).add(
                GCBlocks.CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.WHITE_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.ORANGE_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.MAGENTA_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.LIGHT_BLUE_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.YELLOW_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.LIME_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.PINK_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.GRAY_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.LIGHT_GRAY_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.CYAN_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.PURPLE_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.BLUE_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.BROWN_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.GREEN_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.RED_CANDLE_MOON_CHEESE_WHEEL,
                GCBlocks.BLACK_CANDLE_MOON_CHEESE_WHEEL
        );

        var stairs = new Block[] {
                GCBlocks.MOON_SURFACE_ROCK_STAIRS,
                GCBlocks.MOON_ROCK_STAIRS,
                GCBlocks.MOON_ROCK_BRICK_STAIRS,
                GCBlocks.CRACKED_MOON_ROCK_BRICK_STAIRS,
                GCBlocks.POLISHED_MOON_ROCK_STAIRS,
                GCBlocks.LUNASLATE_STAIRS,
                GCBlocks.COBBLED_MOON_ROCK_STAIRS,
                GCBlocks.COBBLED_LUNASLATE_STAIRS,
                GCBlocks.MOON_BASALT_STAIRS,
                GCBlocks.MOON_BASALT_BRICK_STAIRS,
                GCBlocks.CRACKED_MOON_BASALT_BRICK_STAIRS,
                GCBlocks.MARS_STONE_STAIRS,
                GCBlocks.MARS_COBBLESTONE_STAIRS
        };

        var slabs = new Block[] {
                GCBlocks.MOON_SURFACE_ROCK_SLAB,
                GCBlocks.MOON_ROCK_SLAB,
                GCBlocks.MOON_ROCK_BRICK_SLAB,
                GCBlocks.CRACKED_MOON_ROCK_BRICK_SLAB,
                GCBlocks.POLISHED_MOON_ROCK_SLAB,
                GCBlocks.LUNASLATE_SLAB,
                GCBlocks.COBBLED_MOON_ROCK_SLAB,
                GCBlocks.COBBLED_LUNASLATE_SLAB,
                GCBlocks.MOON_BASALT_SLAB,
                GCBlocks.MOON_BASALT_BRICK_SLAB,
                GCBlocks.CRACKED_MOON_BASALT_BRICK_SLAB,
                GCBlocks.MARS_STONE_SLAB,
                GCBlocks.MARS_COBBLESTONE_SLAB
        };

        var walls = new Block[] {
                GCBlocks.MOON_SURFACE_ROCK_WALL,
                GCBlocks.MOON_ROCK_WALL,
                GCBlocks.MOON_ROCK_BRICK_WALL,
                GCBlocks.CRACKED_MOON_ROCK_BRICK_WALL,
                GCBlocks.POLISHED_MOON_ROCK_WALL,
                GCBlocks.LUNASLATE_WALL,
                GCBlocks.COBBLED_MOON_ROCK_WALL,
                GCBlocks.COBBLED_LUNASLATE_WALL,
                GCBlocks.MOON_BASALT_WALL,
                GCBlocks.MOON_BASALT_BRICK_WALL,
                GCBlocks.CRACKED_MOON_BASALT_BRICK_WALL,
                GCBlocks.MARS_STONE_WALL,
                GCBlocks.MARS_COBBLESTONE_WALL
        };

        List<GCBlockRegistry.DecorationSet> decorations = GCBlocks.BLOCKS.getDecorations();

        Map<String, TagKey<Block>> decoTags = new HashMap<>();

        decoTags.put("aluminum_decoration", GCBlockTags.ALUMINUM_DECORATION_BLOCKS);
        decoTags.put("bronze_decoration", GCBlockTags.BRONZE_DECORATION_BLOCKS);
        decoTags.put("copper_decoration", GCBlockTags.COPPER_DECORATION_BLOCKS);
        decoTags.put("iron_decoration", GCBlockTags.IRON_DECORATION_BLOCKS);
        decoTags.put("meteoric_iron_decoration", GCBlockTags.METEORIC_IRON_DECORATION_BLOCKS);
        decoTags.put("steel_decoration", GCBlockTags.STEEL_DECORATION_BLOCKS);
        decoTags.put("tin_decoration", GCBlockTags.TIN_DECORATION_BLOCKS);
        decoTags.put("titanium_decoration", GCBlockTags.TITANIUM_DECORATION_BLOCKS);
        decoTags.put("dark_decoration", GCBlockTags.DARK_DECORATION_BLOCKS);

        var stairsBuilder = this.tag(GCBlockTags.STAIRS).add(stairs);
        var slabBuilder = this.tag(GCBlockTags.SLABS).add(slabs);
        var wallBuilder = this.tag(GCBlockTags.WALLS).add(walls);

        String decoSetId;
        for (GCBlockRegistry.DecorationSet decorationSet : decorations) {
            stairsBuilder.add(decorationSet.stairs(), decorationSet.detailedStairs());
            slabBuilder.add(decorationSet.slab(), decorationSet.detailedSlab());
            wallBuilder.add(decorationSet.wall(), decorationSet.detailedWall());

            decoSetId = decorationSet.block().getDescriptionId();
            decoSetId = decoSetId.substring(decoSetId.lastIndexOf(".") + 1);
            this.tag(decoTags.get(decoSetId))
                    .add(decorationSet.block(), decorationSet.stairs(), decorationSet.slab(), decorationSet.wall())
                    .add(decorationSet.detailedBlock(), decorationSet.detailedStairs(), decorationSet.detailedSlab(), decorationSet.detailedWall());
        }

        this.tag(BlockTags.STAIRS).addTag(GCBlockTags.STAIRS);
        this.tag(BlockTags.SLABS).addTag(GCBlockTags.SLABS);
        this.tag(BlockTags.WALLS).addTag(GCBlockTags.WALLS);

        this.tag(GCBlockTags.DECORATION_BLOCKS)
                .addTag(GCBlockTags.ALUMINUM_DECORATION_BLOCKS)
                .addTag(GCBlockTags.BRONZE_DECORATION_BLOCKS)
                .addTag(GCBlockTags.COPPER_DECORATION_BLOCKS)
                .addTag(GCBlockTags.IRON_DECORATION_BLOCKS)
                .addTag(GCBlockTags.METEORIC_IRON_DECORATION_BLOCKS)
                .addTag(GCBlockTags.STEEL_DECORATION_BLOCKS)
                .addTag(GCBlockTags.TIN_DECORATION_BLOCKS)
                .addTag(GCBlockTags.TITANIUM_DECORATION_BLOCKS)
                .addTag(GCBlockTags.DARK_DECORATION_BLOCKS);

        this.tag(GCBlockTags.METEORIC_IRON_DECORATION_BLOCKS)
                .add(GCBlocks.METEORIC_IRON_DOOR);

        this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .forceAddTag(GCBlockTags.MACHINES)
                .forceAddTag(GCBlockTags.STAIRS)
                .forceAddTag(GCBlockTags.SLABS)
                .forceAddTag(GCBlockTags.WALLS)
                .add(stairs)
                .add(slabs)
                .add(walls)
                .add(Arrays.stream(PipeColor.byRainbowOrder()).map(GCBlocks.GLASS_FLUID_PIPES::get).toArray(Block[]::new))
                .add(Arrays.stream(PipeColor.byRainbowOrder()).map(GCBlocks.SEALABLE_FLUID_PIPES::get).toArray(Block[]::new))
                .add(GCBlocks.FLAGS.colorMap().values().toArray(Block[]::new))
                .add(
                        GCBlocks.MOON_IRON_ORE,
                        GCBlocks.MARS_IRON_ORE,
                        GCBlocks.ASTEROID_IRON_ORE,
                        GCBlocks.VENUS_IRON_ORE,
                        GCBlocks.MOON_COPPER_ORE,
                        GCBlocks.LUNASLATE_COPPER_ORE,
                        GCBlocks.MARS_COPPER_ORE,
                        GCBlocks.ASTEROID_COPPER_ORE,
                        GCBlocks.VENUS_COPPER_ORE,
                        GCBlocks.SILICON_ORE,
                        GCBlocks.DEEPSLATE_SILICON_ORE,
                        GCBlocks.MOON_SILICON_ORE,
                        GCBlocks.MARS_SILICON_ORE,
                        GCBlocks.ASTEROID_SILICON_ORE,
                        GCBlocks.VENUS_SILICON_ORE,
                        GCBlocks.TIN_ORE,
                        GCBlocks.DEEPSLATE_TIN_ORE,
                        GCBlocks.MOON_TIN_ORE,
                        GCBlocks.LUNASLATE_TIN_ORE,
                        GCBlocks.MARS_TIN_ORE, GCBlocks.VENUS_TIN_ORE,
                        GCBlocks.ALUMINUM_ORE,
                        GCBlocks.DEEPSLATE_ALUMINUM_ORE,
                        GCBlocks.MOON_ALUMINUM_ORE,
                        GCBlocks.MARS_ALUMINUM_ORE,
                        GCBlocks.NIOBIUM_ORE,
                        GCBlocks.DEEPSLATE_NIOBIUM_ORE,
                        GCBlocks.MOON_NIOBIUM_ORE,
                        GCBlocks.MARS_NIOBIUM_ORE,
                        GCBlocks.ASTEROID_NIOBIUM_ORE,
                        GCBlocks.MERCURY_NIOBIUM_ORE,
                        GCBlocks.VENUS_NIOBIUM_ORE,
                        GCBlocks.MOON_GOLD_ORE,
                        GCBlocks.MARS_GOLD_ORE,
                        GCBlocks.ASTEROID_GOLD_ORE,
                        GCBlocks.MERCURY_GOLD_ORE,
                        GCBlocks.VENUS_GOLD_ORE,
                        GCBlocks.MOON_REDSTONE_ORE,
                        GCBlocks.MARS_REDSTONE_ORE,
                        GCBlocks.ASTEROID_REDSTONE_ORE,
                        GCBlocks.VENUS_REDSTONE_ORE,
                        GCBlocks.MARS_GRAPHITE_ORE,
                        GCBlocks.ASTEROID_GRAPHITE_ORE,
                        GCBlocks.MERCURY_LEAD_ORE,
                        GCBlocks.ASTEROID_ALUMINUM_ORE,
                        GCBlocks.VENUS_ALUMINUM_ORE,
                        GCBlocks.MOON_CHEESE_ORE,
                        GCBlocks.LUNAR_SAPPHIRE_ORE,
                        GCBlocks.OLIVINE_BASALT,
                        GCBlocks.RICH_OLIVINE_BASALT,
                        GCBlocks.FALLEN_METEOR,
                        GCBlocks.DESH_ORE,
                        GCBlocks.ILMENITE_ORE,
                        GCBlocks.MOON_ILMENITE_ORE,
                        GCBlocks.MARS_TITANIUM_ORE,
                        GCBlocks.VENUS_TITANIUM_ORE,
                        GCBlocks.GALENA_ORE,
                        GCBlocks.SOLAR_ORE,

                        GCBlocks.OLIVINE_CLUSTER,
                        GCBlocks.TIN_LADDER,
                        GCBlocks.ROCKET_LAUNCH_PAD,
                        GCBlocks.REINFORCED_LAUNCH_PAD,
                        GCBlocks.GANTRY_TRUSS,
                        GCBlocks.GANTRY_CRANE_RAIL,
                        GCBlocks.PLATFORM_UPGRADE_SOCKET,
                        GCBlocks.HANGAR_TERMINAL,
                        GCBlocks.ROCKET_PART_COMMAND,
                        GCBlocks.ROCKET_PART_ENGINE,
                        GCBlocks.ROCKET_PART_TANK,
                        GCBlocks.ROCKET_PART_ADAPTER,
                        GCBlocks.ROCKET_PART_PAYLOAD,
                        GCBlocks.ROCKET_PART_UTILITY,
                        GCBlocks.ROCKET_PART_BOUNDS,
                        GCBlocks.SHORT_RANGE_TELEPAD,
                        GCBlocks.GLOWSTONE_LANTERN,
                        GCBlocks.UNLIT_LANTERN,
                        GCBlocks.UNLIT_SOUL_LANTERN,
                        GCBlocks.IRON_GRATING,
                        GCBlocks.WALKWAY,
                        GCBlocks.WIRE_WALKWAY,
                        GCBlocks.HEAVY_WIRE_WALKWAY,
                        GCBlocks.FLUID_PIPE_WALKWAY,
                        GCBlocks.CRYOGENIC_CHAMBER,
                        GCBlocks.CRYOGENIC_CHAMBER_PART,
                        GCBlocks.SOLAR_PANEL_PART,
                GCBlocks.MACHINE_PART,
                        GCBlocks.AIR_LOCK_FRAME,
                        GCBlocks.AIR_LOCK_CONTROLLER,
                        GCBlocks.BULKHEAD_DOOR,
                        GCBlocks.METEOR_DEFLECTOR,
                        GCBlocks.DOCKING_PORT,
                        GCBlocks.GRAVITY_NORMALIZER,
                        GCBlocks.STATION_CONTROLLER,
                        GCBlocks.ALUMINUM_WIRE,
                        GCBlocks.HEAVY_ALUMINUM_WIRE,
                        GCBlocks.SEALABLE_ALUMINUM_WIRE,
                        GCBlocks.HEAVY_SEALABLE_ALUMINUM_WIRE,

                        GCBlocks.SILICON_BLOCK,
                        GCBlocks.METEORIC_IRON_BLOCK,
                        GCBlocks.DESH_BLOCK,
                        GCBlocks.ALUMINUM_BLOCK,
                        GCBlocks.TIN_BLOCK,
                        GCBlocks.TITANIUM_BLOCK,
                        GCBlocks.LEAD_BLOCK,
                        GCBlocks.NIOBIUM_BLOCK,
                        GCBlocks.FERRONIOBIUM_BLOCK,
                        GCBlocks.LUNAR_SAPPHIRE_BLOCK,
                        GCBlocks.OLIVINE_BLOCK,
                        GCBlocks.BUDDING_OLIVINE,
                        GCBlocks.RAW_METEORIC_IRON_BLOCK,
                        GCBlocks.RAW_DESH_BLOCK,
                        GCBlocks.RAW_ALUMINUM_BLOCK,
                        GCBlocks.RAW_TIN_BLOCK,
                        GCBlocks.RAW_TITANIUM_BLOCK,
                        GCBlocks.RAW_LEAD_BLOCK,
                        GCBlocks.RAW_NIOBIUM_BLOCK,

                        GCBlocks.MOON_TURF,
                        GCBlocks.MOON_DIRT,
                        GCBlocks.MOON_DIRT_PATH,
                        GCBlocks.MOON_SURFACE_ROCK,
                        GCBlocks.MARS_SURFACE_ROCK,
                        GCBlocks.MARS_SUB_SURFACE_ROCK,
                        GCBlocks.MARS_BASALT,
                        GCBlocks.MARS_SILTSTONE,
                        GCBlocks.MARS_BRECCIA,
                        GCBlocks.MARS_DEEP_STONE,
                        GCBlocks.SOFT_VENUS_ROCK,
                        GCBlocks.HARD_VENUS_ROCK,
                        GCBlocks.SCORCHED_VENUS_ROCK,
                        GCBlocks.VOLCANIC_ROCK,
                        GCBlocks.PUMICE,
                        GCBlocks.VAPOR_SPOUT,
                        GCBlocks.ASTEROID_ROCK,
                        GCBlocks.ASTEROID_ROCK_1,
                        GCBlocks.ASTEROID_ROCK_2,
                        GCBlocks.DENSE_ICE,

                        GCBlocks.TIN_DECORATION.block(),
                        GCBlocks.COPPER_DECORATION.block(),
                        GCBlocks.BRONZE_DECORATION.block(),
                        GCBlocks.STEEL_DECORATION.block(),
                        GCBlocks.TITANIUM_DECORATION.block(),
                        GCBlocks.IRON_DECORATION.block(),
                        GCBlocks.ALUMINUM_DECORATION.block(),
                        GCBlocks.DARK_DECORATION.block(),
                        GCBlocks.METEORIC_IRON_DECORATION.block(),
                        GCBlocks.TIN_DECORATION.detailedBlock(),
                        GCBlocks.COPPER_DECORATION.detailedBlock(),
                        GCBlocks.BRONZE_DECORATION.detailedBlock(),
                        GCBlocks.STEEL_DECORATION.detailedBlock(),
                        GCBlocks.TITANIUM_DECORATION.detailedBlock(),
                        GCBlocks.IRON_DECORATION.detailedBlock(),
                        GCBlocks.ALUMINUM_DECORATION.detailedBlock(),
                        GCBlocks.METEORIC_IRON_DECORATION.detailedBlock(),
                        GCBlocks.DARK_DECORATION.detailedBlock(),
                        GCBlocks.MOON_ROCK,
                        GCBlocks.MOON_ROCK_BRICK,
                        GCBlocks.CRACKED_MOON_ROCK_BRICK,
                        GCBlocks.POLISHED_MOON_ROCK,
                        GCBlocks.CHISELED_MOON_ROCK_BRICK,
                        GCBlocks.MOON_ROCK_PILLAR,
                        GCBlocks.LUNASLATE,
                        GCBlocks.COBBLED_MOON_ROCK,
                        GCBlocks.COBBLED_LUNASLATE,
                        GCBlocks.MOON_BASALT,
                        GCBlocks.MOON_BASALT_BRICK,
                        GCBlocks.CRACKED_MOON_BASALT_BRICK,
                        GCBlocks.MARS_STONE,
                        GCBlocks.MARS_COBBLESTONE,

                        GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK,
                        GCBlocks.JUPITER_CORE_BRECCIA,
                        GCBlocks.JUPITER_PALLADIUM_ORE,
                        GCBlocks.SATURN_HELIUM_MANTLE_ROCK,
                        GCBlocks.SATURN_MAGNESIUM_ORE,
                        GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK,
                        GCBlocks.URANUS_DIAMOND_BEARING_ROCK,
                        GCBlocks.URANUS_URANIUM_ORE,
                        GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK,
                        GCBlocks.PHOBOS_ROCK,
                        GCBlocks.PHOBOS_BRECCIA,
                        GCBlocks.PHOBOS_SLATE,
                        GCBlocks.PHOBOS_GRAPHITE_ORE,
                        GCBlocks.PHOBOS_IRON_ORE,
                        GCBlocks.DEIMOS_ROCK,
                        GCBlocks.DEIMOS_SLATE,
                        GCBlocks.DEIMOS_SILICON_ORE,
                        GCBlocks.DEIMOS_ALUMINUM_ORE,
                        GCBlocks.DEIMOS_IRON_ORE,
                        GCBlocks.IO_SULFUR_CRUST,
                        GCBlocks.IO_VOLCANIC_ROCK,
                        GCBlocks.IO_SILICATE_BASALT,
                        GCBlocks.IO_MAGMA_CRUST,
                        GCBlocks.IO_PALLADIUM_ORE,
                        GCBlocks.IO_SULFUR_ORE,
                        GCBlocks.IO_TITANIUM_ORE,
                        GCBlocks.EUROPA_ICE_CRUST,
                        GCBlocks.EUROPA_LINEAE_ICE,
                        GCBlocks.EUROPA_SEABED_ROCK,
                        GCBlocks.EUROPA_NIOBIUM_ORE,
                        GCBlocks.EUROPA_IRON_ORE,
                        GCBlocks.GANYMEDE_SULCI_ROCK,
                        GCBlocks.GANYMEDE_REGIO_ROCK,
                        GCBlocks.GANYMEDE_SLATE,
                        GCBlocks.GANYMEDE_NIOBIUM_ORE,
                        GCBlocks.GANYMEDE_TITANIUM_ORE,
                        GCBlocks.GANYMEDE_PALLADIUM_ORE,
                        GCBlocks.CALLISTO_CRUST,
                        GCBlocks.CALLISTO_ROCK,
                        GCBlocks.CALLISTO_VALHALLA_BRECCIA,
                        GCBlocks.CALLISTO_IRON_ORE,
                        GCBlocks.CALLISTO_ALUMINUM_ORE,
                        GCBlocks.CALLISTO_NIOBIUM_ORE,
                        GCBlocks.TITAN_HYDROCARBON_CRUST,
                        GCBlocks.TITAN_WATER_ICE_ROCK,
                        GCBlocks.TITAN_MAGNESIUM_ORE,
                        GCBlocks.TITAN_IRON_ORE,
                        GCBlocks.TITAN_SILICON_ORE,
                        GCBlocks.ENCELADUS_ICE_CRUST,
                        GCBlocks.ENCELADUS_TIGER_STRIPE_ICE,
                        GCBlocks.ENCELADUS_SEABED_ROCK,
                        GCBlocks.ENCELADUS_MAGNESIUM_ORE,
                        GCBlocks.ENCELADUS_NIOBIUM_ORE,
                        GCBlocks.TITANIA_ICE_SILICATE,
                        GCBlocks.TITANIA_FROST_CRUST,
                        GCBlocks.TITANIA_CHASM_SLATE,
                        GCBlocks.TITANIA_URANIUM_ORE,
                        GCBlocks.TITANIA_LONSDALEITE_ORE,
                        GCBlocks.TITANIA_TITANIUM_ORE,
                        GCBlocks.OBERON_DARK_ROCK,
                        GCBlocks.OBERON_REDDISH_REGOLITH,
                        GCBlocks.OBERON_IMPACT_BRECCIA,
                        GCBlocks.OBERON_URANIUM_ORE,
                        GCBlocks.OBERON_NIOBIUM_ORE,
                        GCBlocks.TRITON_NITROGEN_ICE,
                        GCBlocks.TRITON_CANTALOUPE_CRUST,
                        GCBlocks.TRITON_CRYO_BASALT,
                        GCBlocks.TRITON_SUPERIONIC_ORE,
                        GCBlocks.TRITON_XENON_CLATHRATE_ORE,
                        GCBlocks.PALLADIUM_BLOCK,
                        GCBlocks.MAGNESIUM_BLOCK,
                        GCBlocks.URANIUM_BLOCK,
                        GCBlocks.LONSDALEITE_BLOCK,
                        GCBlocks.RAW_PALLADIUM_BLOCK,
                        GCBlocks.RAW_MAGNESIUM_BLOCK,
                        GCBlocks.RAW_URANIUM_BLOCK,

                        GCBlocks.MERCURY_COMPACTED_REGOLITH,
                        GCBlocks.MERCURY_HOLLOW_DEPOSIT,
                        GCBlocks.MERCURY_BASALT,
                        GCBlocks.MERCURY_SHOCK_BRECCIA,
                        GCBlocks.MERCURY_GRAPHITE_ROCK,
                        GCBlocks.MERCURY_BASALT_BRICK,
                        GCBlocks.MERCURY_ALUMINUM_ORE,
                        GCBlocks.MERCURY_COPPER_ORE,
                        GCBlocks.MERCURY_TITANIUM_ORE,
                        GCBlocks.MERCURY_NATIVE_IRON_ORE,
                        GCBlocks.MERCURY_GRAPHITE_ORE,
                        GCBlocks.MERCURY_SULFIDE_ORE,

                        GCBlocks.CRASHED_PROBE,
                        GCBlocks.METEORIC_IRON_DOOR,
                        GCBlocks.PLAYER_TRANSPORT_TUBE,
                        GCBlocks.CANNED_FOOD,
                        GCBlocks.VACUUM_GLASS,
                        GCBlocks.CLEAR_VACUUM_GLASS,
                        GCBlocks.STRONG_VACUUM_GLASS,
                        GCBlocks.OLIVINE_GLASS,
                        GCBlocks.OLIVINE_GLASS_PANE
                );

        this.tag(BlockTags.MINEABLE_WITH_AXE)
                .add(GCBlocks.MOON_CHEESE_BLOCK)
                .add(GCBlocks.MOON_CHEESE_WHEEL)
                .add(GCBlocks.MOON_CHEESE_LOG)
                .add(GCBlocks.LUNAR_CARTOGRAPHY_TABLE)
                .add(GCBlocks.PARACHEST);

        this.tag(BlockTags.MINEABLE_WITH_SHOVEL)
                .add(GCBlocks.MOON_TURF)
                .add(GCBlocks.MOON_DIRT)
                .add(GCBlocks.PHOBOS_REGOLITH)
                .add(GCBlocks.DEIMOS_REGOLITH)
                .add(GCBlocks.MOON_DIRT_PATH)
                .add(GCBlocks.MERCURY_REGOLITH)
                .add(GCBlocks.MERCURY_FROST_REGOLITH)
                .add(GCBlocks.MERCURY_COMPACTED_REGOLITH);

        this.tag(BlockTags.MINEABLE_WITH_HOE)
                .add(GCBlocks.MOON_CHEESE_LEAVES)
                .add(GCBlocks.CAVERNOUS_VINES)
                .add(GCBlocks.CAVERNOUS_VINES_PLANT)
                .add(GCBlocks.MOON_MOSS)
                .add(GCBlocks.MOON_WEED)
                .add(GCBlocks.MOON_SHRUBS)
                .add(GCBlocks.MOON_TANGLE);

        this.tag(BlockTags.SWORD_EFFICIENT)
                .add(GCBlocks.CAVERNOUS_VINES)
                .add(GCBlocks.CAVERNOUS_VINES_PLANT)
                .add(GCBlocks.MOON_WEED)
                .add(GCBlocks.MOON_SHRUBS)
                .add(GCBlocks.MOON_TANGLE);

        this.tag(BlockTags.NEEDS_STONE_TOOL)
                .forceAddTag(GCBlockTags.MACHINES)
                .add(
                        GCBlocks.IRON_GRATING,
                        GCBlocks.WALKWAY,
                        GCBlocks.WIRE_WALKWAY,
                        GCBlocks.HEAVY_WIRE_WALKWAY,
                        GCBlocks.FLUID_PIPE_WALKWAY,
                        GCBlocks.MOON_IRON_ORE,
                        GCBlocks.MARS_IRON_ORE,
                        GCBlocks.ASTEROID_IRON_ORE,
                        GCBlocks.VENUS_IRON_ORE,
                        GCBlocks.MOON_COPPER_ORE,
                        GCBlocks.LUNASLATE_COPPER_ORE,
                        GCBlocks.MARS_COPPER_ORE,
                        GCBlocks.ASTEROID_COPPER_ORE,
                        GCBlocks.VENUS_COPPER_ORE,
                        GCBlocks.TIN_ORE,
                        GCBlocks.DEEPSLATE_TIN_ORE,
                        GCBlocks.MOON_TIN_ORE,
                        GCBlocks.LUNASLATE_TIN_ORE,
                        GCBlocks.MARS_TIN_ORE,
                        GCBlocks.VENUS_TIN_ORE,
                        GCBlocks.ALUMINUM_ORE,
                        GCBlocks.DEEPSLATE_ALUMINUM_ORE,
                        GCBlocks.MOON_ALUMINUM_ORE,
                        GCBlocks.MARS_ALUMINUM_ORE,
                        GCBlocks.ASTEROID_ALUMINUM_ORE,
                        GCBlocks.VENUS_ALUMINUM_ORE,
                        GCBlocks.MARS_GRAPHITE_ORE,
                        GCBlocks.ASTEROID_GRAPHITE_ORE,
                        GCBlocks.MERCURY_LEAD_ORE,
                        GCBlocks.MOON_CHEESE_ORE,
                        GCBlocks.GALENA_ORE,
                        GCBlocks.SOLAR_ORE,
                        GCBlocks.RAW_TIN_BLOCK,
                        GCBlocks.TIN_BLOCK,
                        GCBlocks.RAW_ALUMINUM_BLOCK,
                        GCBlocks.ALUMINUM_BLOCK,
                        GCBlocks.RAW_LEAD_BLOCK,
                        GCBlocks.LEAD_BLOCK,
                        GCBlocks.RAW_METEORIC_IRON_BLOCK,
                        GCBlocks.METEORIC_IRON_BLOCK,

                        GCBlocks.MERCURY_COMPACTED_REGOLITH,
                        GCBlocks.MERCURY_HOLLOW_DEPOSIT,
                        GCBlocks.MERCURY_BASALT,
                        GCBlocks.MERCURY_GRAPHITE_ROCK,
                        GCBlocks.MERCURY_BASALT_BRICK,
                        GCBlocks.MERCURY_ALUMINUM_ORE,
                        GCBlocks.MERCURY_COPPER_ORE,
                        GCBlocks.MERCURY_NATIVE_IRON_ORE,
                        GCBlocks.MERCURY_GRAPHITE_ORE,
                        GCBlocks.MERCURY_SULFIDE_ORE,
                        GCBlocks.METEORIC_IRON_DOOR,
                        GCBlocks.OLIVINE_BLOCK
                );

        this.tag(BlockTags.NEEDS_IRON_TOOL).add(
                GCBlocks.STRONG_VACUUM_GLASS,
                GCBlocks.REINFORCED_LAUNCH_PAD,
                GCBlocks.GANTRY_TRUSS,
                GCBlocks.GANTRY_CRANE_RAIL,
                GCBlocks.PLATFORM_UPGRADE_SOCKET,
                GCBlocks.HANGAR_TERMINAL,
                GCBlocks.SILICON_ORE,
                GCBlocks.DEEPSLATE_SILICON_ORE,
                GCBlocks.MOON_SILICON_ORE,
                GCBlocks.MARS_SILICON_ORE,
                GCBlocks.VENUS_SILICON_ORE,
                GCBlocks.NIOBIUM_ORE,
                GCBlocks.DEEPSLATE_NIOBIUM_ORE,
                GCBlocks.MOON_NIOBIUM_ORE,
                GCBlocks.MARS_NIOBIUM_ORE,
                GCBlocks.ASTEROID_NIOBIUM_ORE,
                GCBlocks.MERCURY_NIOBIUM_ORE,
                GCBlocks.VENUS_NIOBIUM_ORE,
                GCBlocks.MOON_GOLD_ORE,
                GCBlocks.MARS_GOLD_ORE,
                GCBlocks.ASTEROID_GOLD_ORE,
                GCBlocks.MERCURY_GOLD_ORE,
                GCBlocks.VENUS_GOLD_ORE,
                GCBlocks.MOON_REDSTONE_ORE,
                GCBlocks.MARS_REDSTONE_ORE,
                GCBlocks.ASTEROID_REDSTONE_ORE,
                GCBlocks.VENUS_REDSTONE_ORE,
                GCBlocks.RAW_NIOBIUM_BLOCK,
                GCBlocks.NIOBIUM_BLOCK,
                GCBlocks.FERRONIOBIUM_BLOCK,
                GCBlocks.ASTEROID_SILICON_ORE,
                GCBlocks.FALLEN_METEOR,
                GCBlocks.LUNAR_SAPPHIRE_ORE,
                GCBlocks.SILICON_BLOCK,
                GCBlocks.LUNAR_SAPPHIRE_BLOCK,
                GCBlocks.MERCURY_SHOCK_BRECCIA,
                GCBlocks.JUPITER_CORE_BRECCIA,
                GCBlocks.SATURN_MAGNESIUM_ORE,
                GCBlocks.MAGNESIUM_BLOCK,
                GCBlocks.RAW_MAGNESIUM_BLOCK,
                GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK
        );

        this.tag(BlockTags.NEEDS_DIAMOND_TOOL).add(
                GCBlocks.DESH_ORE,
                GCBlocks.ILMENITE_ORE,
                GCBlocks.MOON_ILMENITE_ORE,
                GCBlocks.MARS_TITANIUM_ORE,
                GCBlocks.VENUS_TITANIUM_ORE,
                GCBlocks.MERCURY_TITANIUM_ORE,
                GCBlocks.JUPITER_PALLADIUM_ORE,
                GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK,
                GCBlocks.SATURN_HELIUM_MANTLE_ROCK,
                GCBlocks.URANUS_URANIUM_ORE,
                GCBlocks.URANUS_DIAMOND_BEARING_ROCK,
                GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK,
                GCBlocks.RAW_DESH_BLOCK,
                GCBlocks.DESH_BLOCK,
                GCBlocks.RAW_TITANIUM_BLOCK,
                GCBlocks.TITANIUM_BLOCK,
                GCBlocks.RAW_PALLADIUM_BLOCK,
                GCBlocks.PALLADIUM_BLOCK,
                GCBlocks.RAW_URANIUM_BLOCK,
                GCBlocks.URANIUM_BLOCK,
                GCBlocks.LONSDALEITE_BLOCK,
                GCBlocks.OLIVINE_GLASS
        );

        var replaceableTagAppender = this.tag(BlockTags.REPLACEABLE);
        provider.lookupOrThrow(Registries.BLOCK)
                .filterElements(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Constant.MOD_ID) && block.defaultBlockState().canBeReplaced())
                .listElementIds()
                .forEach(replaceableTagAppender::add);
    }

    protected FabricTagProvider<Block>.@NotNull FabricTagBuilder tag(TagKey<Block> tag) {
        return this.getOrCreateTagBuilder(tag);
    }
}