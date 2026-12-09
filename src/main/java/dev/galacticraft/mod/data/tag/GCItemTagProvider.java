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

import dev.galacticraft.mod.api.block.entity.PipeColor;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCRegistry.ColorSet;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.tag.GCBlockTags;
import dev.galacticraft.mod.tag.GCItemTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class GCItemTagProvider extends FabricTagProvider.ItemTagProvider {
    public GCItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture, FabricTagProvider.BlockTagProvider blockTags) {
        super(output, completableFuture, blockTags);
    }

    public static final Map<DyeColor, TagKey<Item>> DYED_ITEM_TAGS = Util.make(new EnumMap<>(DyeColor.class), map -> {
        map.put(DyeColor.WHITE, ConventionalItemTags.WHITE_DYED);
        map.put(DyeColor.ORANGE, ConventionalItemTags.ORANGE_DYED);
        map.put(DyeColor.MAGENTA, ConventionalItemTags.MAGENTA_DYED);
        map.put(DyeColor.LIGHT_BLUE, ConventionalItemTags.LIGHT_BLUE_DYED);
        map.put(DyeColor.YELLOW, ConventionalItemTags.YELLOW_DYED);
        map.put(DyeColor.LIME, ConventionalItemTags.LIME_DYED);
        map.put(DyeColor.PINK, ConventionalItemTags.PINK_DYED);
        map.put(DyeColor.GRAY, ConventionalItemTags.GRAY_DYED);
        map.put(DyeColor.LIGHT_GRAY, ConventionalItemTags.LIGHT_GRAY_DYED);
        map.put(DyeColor.CYAN, ConventionalItemTags.CYAN_DYED);
        map.put(DyeColor.PURPLE, ConventionalItemTags.PURPLE_DYED);
        map.put(DyeColor.BLUE, ConventionalItemTags.BLUE_DYED);
        map.put(DyeColor.BROWN, ConventionalItemTags.BROWN_DYED);
        map.put(DyeColor.GREEN, ConventionalItemTags.GREEN_DYED);
        map.put(DyeColor.RED, ConventionalItemTags.RED_DYED);
        map.put(DyeColor.BLACK, ConventionalItemTags.BLACK_DYED);
    });

    protected<T extends ItemLike> void addColorSet(ColorSet<T> set, @Nullable TagKey<Item> itemTag) {
        for (Map.Entry<DyeColor, TagKey<Item>> entry : DYED_ITEM_TAGS.entrySet()) {
            this.tag(entry.getValue()).add(set.get(entry.getKey()).asItem());
            if (itemTag != null) {
                this.tag(itemTag).add(set.get(entry.getKey()).asItem());
            }
        }
    }

    protected<T extends ItemLike> void addColorSet(ColorSet<T> set) {
        this.addColorSet(set, null);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        this.tag(GCItemTags.WRENCHES)
                .add(GCItems.STANDARD_WRENCH);
        this.tag(GCItemTags.CUTS_CHEESE)
                .addTag(ItemTags.SWORDS)
                .addOptionalTag(GCItemTags.KNIVES);

        this.tag(ItemTags.AXES)
                .add(GCItems.HEAVY_DUTY_AXE)
                .add(GCItems.DESH_AXE)
                .add(GCItems.TITANIUM_AXE);
        this.tag(ItemTags.HOES)
                .add(GCItems.HEAVY_DUTY_HOE)
                .add(GCItems.DESH_HOE)
                .add(GCItems.TITANIUM_HOE);
        this.tag(ItemTags.PICKAXES)
                .add(GCItems.HEAVY_DUTY_PICKAXE)
                .add(GCItems.DESH_PICKAXE)
                .add(GCItems.TITANIUM_PICKAXE);
        this.tag(ItemTags.SHOVELS)
                .add(GCItems.HEAVY_DUTY_SHOVEL)
                .add(GCItems.DESH_SHOVEL)
                .add(GCItems.TITANIUM_SHOVEL);
        this.tag(ItemTags.SWORDS)
                .add(GCItems.HEAVY_DUTY_SWORD)
                .add(GCItems.DESH_SWORD)
                .add(GCItems.TITANIUM_SWORD);
        this.tag(ItemTags.CLUSTER_MAX_HARVESTABLES)
                .add(GCItems.HEAVY_DUTY_PICKAXE)
                .add(GCItems.DESH_PICKAXE)
                .add(GCItems.TITANIUM_PICKAXE);
        this.tag(ItemTags.HEAD_ARMOR)
                .add(GCItems.HEAVY_DUTY_HELMET)
                .add(GCItems.DESH_HELMET)
                .add(GCItems.TITANIUM_HELMET)
                .add(GCItems.IVA_FLIGHT_HELMET)
                .add(GCItems.IVA_ATMOS_HELMET)
                .add(GCItems.EVA_ORBITAL_HELMET)
                .add(GCItems.CRYO_THERMAL_HELMET)
                .add(GCItems.HYPERBARIC_HAZARD_HELMET)
                .add(GCItems.MK4_DEEP_SPACE_HELMET);
        this.tag(ItemTags.CHEST_ARMOR)
                .add(GCItems.HEAVY_DUTY_CHESTPLATE)
                .add(GCItems.DESH_CHESTPLATE)
                .add(GCItems.TITANIUM_CHESTPLATE)
                .add(GCItems.IVA_FLIGHT_CHESTPLATE)
                .add(GCItems.IVA_ATMOS_CHESTPLATE)
                .add(GCItems.EVA_ORBITAL_CHESTPLATE)
                .add(GCItems.CRYO_THERMAL_CHESTPLATE)
                .add(GCItems.HYPERBARIC_HAZARD_CHESTPLATE)
                .add(GCItems.MK4_DEEP_SPACE_CHESTPLATE);
        this.tag(ItemTags.LEG_ARMOR)
                .add(GCItems.HEAVY_DUTY_LEGGINGS)
                .add(GCItems.DESH_LEGGINGS)
                .add(GCItems.TITANIUM_LEGGINGS)
                .add(GCItems.IVA_FLIGHT_LEGGINGS)
                .add(GCItems.IVA_ATMOS_LEGGINGS)
                .add(GCItems.EVA_ORBITAL_LEGGINGS)
                .add(GCItems.CRYO_THERMAL_LEGGINGS)
                .add(GCItems.HYPERBARIC_HAZARD_LEGGINGS)
                .add(GCItems.MK4_DEEP_SPACE_LEGGINGS);
        this.tag(ItemTags.FOOT_ARMOR)
                .add(GCItems.HEAVY_DUTY_BOOTS)
                .add(GCItems.DESH_BOOTS)
                .add(GCItems.TITANIUM_BOOTS)
                .add(GCItems.IVA_FLIGHT_BOOTS)
                .add(GCItems.IVA_ATMOS_BOOTS)
                .add(GCItems.EVA_ORBITAL_BOOTS)
                .add(GCItems.CRYO_THERMAL_BOOTS)
                .add(GCItems.HYPERBARIC_HAZARD_BOOTS)
                .add(GCItems.MK4_DEEP_SPACE_BOOTS);

        this.tag(GCItemTags.ACID_RESISTANT)
                .add(Items.DIAMOND)
                .add(Items.DIAMOND_BLOCK)
                .add(Items.DIAMOND_AXE)
                .add(Items.DIAMOND_HOE)
                .add(Items.DIAMOND_PICKAXE)
                .add(Items.DIAMOND_SHOVEL)
                .add(Items.DIAMOND_SWORD)
                .add(Items.DIAMOND_HELMET)
                .add(Items.DIAMOND_CHESTPLATE)
                .add(Items.DIAMOND_LEGGINGS)
                .add(Items.DIAMOND_BOOTS)
                .add(Items.DIAMOND_HORSE_ARMOR)
                .add(GCItems.HYPERBARIC_HAZARD_HELMET)
                .add(GCItems.HYPERBARIC_HAZARD_CHESTPLATE)
                .add(GCItems.HYPERBARIC_HAZARD_LEGGINGS)
                .add(GCItems.HYPERBARIC_HAZARD_BOOTS)
                .add(GCItems.MK4_DEEP_SPACE_HELMET)
                .add(GCItems.MK4_DEEP_SPACE_CHESTPLATE)
                .add(GCItems.MK4_DEEP_SPACE_LEGGINGS)
                .add(GCItems.MK4_DEEP_SPACE_BOOTS);

        // Thermal armor & Space Suit Modules
        this.tag(ItemTags.FREEZE_IMMUNE_WEARABLES)
                .add(GCItems.THERMAL_PADDING_BOOTS)
                .add(GCItems.THERMAL_PADDING_LEGGINGS)
                .add(GCItems.THERMAL_PADDING_CHESTPIECE)
                .add(GCItems.THERMAL_PADDING_HELMET)
                .add(GCItems.ISOTHERMAL_PADDING_BOOTS)
                .add(GCItems.ISOTHERMAL_PADDING_LEGGINGS)
                .add(GCItems.ISOTHERMAL_PADDING_CHESTPIECE)
                .add(GCItems.ISOTHERMAL_PADDING_HELMET)
                .add(GCItems.THERMAL_REGULATOR_MK1)
                .add(GCItems.THERMAL_REGULATOR_MK2)
                .add(GCItems.CRYO_HEATER_MODULE)
                .add(GCItems.EVA_ORBITAL_CHESTPLATE)
                .add(GCItems.CRYO_THERMAL_CHESTPLATE)
                .add(GCItems.HYPERBARIC_HAZARD_CHESTPLATE)
                .add(GCItems.MK4_DEEP_SPACE_CHESTPLATE);
        this.tag(GCItemTags.SUIT_MODULES_PRESSURE)
                .add(GCItems.PRESSURE_SEAL_MK1)
                .add(GCItems.PRESSURE_SEAL_MK2)
                .addTag(GCItemTags.THERMAL_HEAD);
        this.tag(GCItemTags.SUIT_MODULES_THERMAL)
                .add(GCItems.THERMAL_REGULATOR_MK1)
                .add(GCItems.THERMAL_REGULATOR_MK2)
                .add(GCItems.CRYO_HEATER_MODULE)
                .addTag(GCItemTags.THERMAL_CHEST);
        this.tag(GCItemTags.SUIT_MODULES_RADIATION)
                .add(GCItems.RADIATION_SHIELD_MK1)
                .add(GCItems.RADIATION_SHIELD_MK2)
                .addTag(GCItemTags.THERMAL_PANTS);
        this.tag(GCItemTags.SUIT_MODULES_AUXILIARY)
                .add(GCItems.ACID_NEUTRALIZER_MODULE)
                .add(GCItems.SUIT_CAPACITOR_MODULE)
                .addTag(GCItemTags.THERMAL_BOOTS);
        this.tag(GCItemTags.THERMAL_HEAD)
                .add(GCItems.THERMAL_PADDING_HELMET)
                .add(GCItems.ISOTHERMAL_PADDING_HELMET);
        this.tag(GCItemTags.THERMAL_CHEST)
                .add(GCItems.THERMAL_PADDING_CHESTPIECE)
                .add(GCItems.ISOTHERMAL_PADDING_CHESTPIECE);
        this.tag(GCItemTags.THERMAL_PANTS)
                .add(GCItems.THERMAL_PADDING_LEGGINGS)
                .add(GCItems.ISOTHERMAL_PADDING_LEGGINGS);
        this.tag(GCItemTags.THERMAL_BOOTS)
                .add(GCItems.THERMAL_PADDING_BOOTS)
                .add(GCItems.ISOTHERMAL_PADDING_BOOTS);

        // Fluid pipes
        this.copy(GCBlockTags.GLASS_FLUID_PIPES, GCItemTags.GLASS_FLUID_PIPES);
        this.copy(GCBlockTags.STAINED_GLASS_FLUID_PIPES, GCItemTags.STAINED_GLASS_FLUID_PIPES);
        this.copy(GCBlockTags.SEALABLE_FLUID_PIPES, GCItemTags.SEALABLE_FLUID_PIPES);
        this.copy(GCBlockTags.STAINED_SEALABLE_FLUID_PIPES, GCItemTags.STAINED_SEALABLE_FLUID_PIPES);
        for (Map.Entry<DyeColor, TagKey<Item>> entry : DYED_ITEM_TAGS.entrySet()) {
            PipeColor color = PipeColor.fromDye(entry.getKey());
            this.tag(entry.getValue()).add(GCBlocks.GLASS_FLUID_PIPES.get(color).asItem(), GCBlocks.SEALABLE_FLUID_PIPES.get(color).asItem());
        }

        this.copy(GCBlockTags.FLAGS, GCItemTags.FLAGS);
        this.addColorSet(GCItems.FLAGS);

        // Oxygen equipment
        this.tag(GCItemTags.OXYGEN_MASKS)
                .add(GCItems.OXYGEN_MASK);
        this.tag(GCItemTags.OXYGEN_GEAR)
                .add(GCItems.OXYGEN_GEAR);
        this.tag(GCItemTags.OXYGEN_TANKS)
                .add(GCItems.SMALL_OXYGEN_TANK)
                .add(GCItems.MEDIUM_OXYGEN_TANK)
                .add(GCItems.LARGE_OXYGEN_TANK)
                .add(GCItems.INFINITE_OXYGEN_TANK);

        // Other accessories
        this.tag(GCItemTags.PARACHUTES)
                .add(GCItems.PARACHUTE);
        this.addColorSet(GCItems.DYED_PARACHUTES, GCItemTags.PARACHUTES);
        this.tag(GCItemTags.FREQUENCY_MODULES)
                .add(GCItems.FREQUENCY_MODULE);
        this.tag(GCItemTags.SHIELD_CONTROLLERS)
                .add(GCItems.SHIELD_CONTROLLER);
        this.tag(GCItemTags.ACCESSORIES)
                .addTag(GCItemTags.FREQUENCY_MODULES)
                .addTag(GCItemTags.PARACHUTES)
                .addTag(GCItemTags.SHIELD_CONTROLLERS)
                .add(GCItems.EVA_RCS_TANK)
                .add(GCItems.INFINITE_RCS_TANK)
                .add(GCItems.NITROGEN_TANK)
                .add(GCItems.SENSOR_GLASSES);

        this.tag(GCItemTags.BATTERIES)
                .add(GCItems.BATTERY)
                .add(GCItems.INFINITE_BATTERY)
                .add(GCItems.ATOMIC_BATTERY);

        // ORE TAGS
        this.copy(GCBlockTags.ORE_BEARING_GROUND_MOON_ROCK, GCItemTags.ORE_BEARING_GROUND_MOON_ROCK);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_MOON_BASALT, GCItemTags.ORE_BEARING_GROUND_MOON_BASALT);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_LUNASLATE, GCItemTags.ORE_BEARING_GROUND_LUNASLATE);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_MARS_STONE, GCItemTags.ORE_BEARING_GROUND_MARS_STONE);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_ASTEROID_ROCK, GCItemTags.ORE_BEARING_GROUND_ASTEROID_ROCK);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_SOFT_VENUS_ROCK, GCItemTags.ORE_BEARING_GROUND_SOFT_VENUS_ROCK);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_HARD_VENUS_ROCK, GCItemTags.ORE_BEARING_GROUND_HARD_VENUS_ROCK);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_MERCURY_BASALT, GCItemTags.ORE_BEARING_GROUND_MERCURY_BASALT);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_JUPITER_STONE, GCItemTags.ORE_BEARING_GROUND_JUPITER_STONE);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_SATURN_STONE, GCItemTags.ORE_BEARING_GROUND_SATURN_STONE);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_URANUS_STONE, GCItemTags.ORE_BEARING_GROUND_URANUS_STONE);
        this.copy(GCBlockTags.ORE_BEARING_GROUND_NEPTUNE_STONE, GCItemTags.ORE_BEARING_GROUND_NEPTUNE_STONE);

        this.copy(ConventionalBlockTags.ORES_IN_GROUND_STONE, ConventionalItemTags.ORES_IN_GROUND_STONE);
        this.copy(ConventionalBlockTags.ORES_IN_GROUND_DEEPSLATE, ConventionalItemTags.ORES_IN_GROUND_DEEPSLATE);
        this.copy(GCBlockTags.ORES_IN_GROUND_MOON_ROCK, GCItemTags.ORES_IN_GROUND_MOON_ROCK);
        this.copy(GCBlockTags.ORES_IN_GROUND_MOON_BASALT, GCItemTags.ORES_IN_GROUND_MOON_BASALT);
        this.copy(GCBlockTags.ORES_IN_GROUND_LUNASLATE, GCItemTags.ORES_IN_GROUND_LUNASLATE);
        this.copy(GCBlockTags.ORES_IN_GROUND_MARS_STONE, GCItemTags.ORES_IN_GROUND_MARS_STONE);
        this.copy(GCBlockTags.ORES_IN_GROUND_ASTEROID_ROCK, GCItemTags.ORES_IN_GROUND_ASTEROID_ROCK);
        this.copy(GCBlockTags.ORES_IN_GROUND_SOFT_VENUS_ROCK, GCItemTags.ORES_IN_GROUND_SOFT_VENUS_ROCK);
        this.copy(GCBlockTags.ORES_IN_GROUND_HARD_VENUS_ROCK, GCItemTags.ORES_IN_GROUND_HARD_VENUS_ROCK);
        this.copy(GCBlockTags.ORES_IN_GROUND_MERCURY_BASALT, GCItemTags.ORES_IN_GROUND_MERCURY_BASALT);
        this.copy(GCBlockTags.ORES_IN_GROUND_JUPITER_STONE, GCItemTags.ORES_IN_GROUND_JUPITER_STONE);
        this.copy(GCBlockTags.ORES_IN_GROUND_SATURN_STONE, GCItemTags.ORES_IN_GROUND_SATURN_STONE);
        this.copy(GCBlockTags.ORES_IN_GROUND_URANUS_STONE, GCItemTags.ORES_IN_GROUND_URANUS_STONE);
        this.copy(GCBlockTags.ORES_IN_GROUND_NEPTUNE_STONE, GCItemTags.ORES_IN_GROUND_NEPTUNE_STONE);

        this.copy(ConventionalBlockTags.ORE_RATES_DENSE, ConventionalItemTags.ORE_RATES_DENSE);
        this.copy(ConventionalBlockTags.ORE_RATES_SINGULAR, ConventionalItemTags.ORE_RATES_SINGULAR);

        this.copy(BlockTags.IRON_ORES, ItemTags.IRON_ORES);
        this.copy(BlockTags.COPPER_ORES, ItemTags.COPPER_ORES);
        this.copy(BlockTags.GOLD_ORES, ItemTags.GOLD_ORES);
        this.copy(BlockTags.REDSTONE_ORES, ItemTags.REDSTONE_ORES);
        this.copy(GCBlockTags.SILICON_ORES, GCItemTags.SILICON_ORES);
        this.copy(GCBlockTags.TIN_ORES, GCItemTags.TIN_ORES);
        this.copy(GCBlockTags.ALUMINUM_ORES, GCItemTags.ALUMINUM_ORES);
        this.copy(GCBlockTags.CHEESE_ORES, GCItemTags.CHEESE_ORES);
        this.copy(GCBlockTags.LUNAR_SAPPHIRE_ORES, GCItemTags.LUNAR_SAPPHIRE_ORES);
        this.copy(GCBlockTags.OLIVINE_ORES, GCItemTags.OLIVINE_ORES);
        this.copy(GCBlockTags.METEORIC_IRON_ORES, GCItemTags.METEORIC_IRON_ORES);
        this.copy(GCBlockTags.DESH_ORES, GCItemTags.DESH_ORES);
        this.copy(GCBlockTags.TITANIUM_ORES, GCItemTags.TITANIUM_ORES);
        this.copy(GCBlockTags.LEAD_ORES, GCItemTags.LEAD_ORES);
        this.copy(GCBlockTags.SOLAR_ORES, GCItemTags.SOLAR_ORES);
        this.copy(GCBlockTags.NIOBIUM_ORES, GCItemTags.NIOBIUM_ORES);
        this.copy(GCBlockTags.PALLADIUM_ORES, GCItemTags.PALLADIUM_ORES);
        this.copy(GCBlockTags.MAGNESIUM_ORES, GCItemTags.MAGNESIUM_ORES);
        this.copy(GCBlockTags.URANIUM_ORES, GCItemTags.URANIUM_ORES);

        this.copy(ConventionalBlockTags.ORES, ConventionalItemTags.ORES);

        // STORAGE BLOCK TAGS
        this.copy(GCBlockTags.TIN_BLOCKS, GCItemTags.TIN_BLOCKS);
        this.copy(GCBlockTags.ALUMINUM_BLOCKS, GCItemTags.ALUMINUM_BLOCKS);
        this.copy(GCBlockTags.METEORIC_IRON_BLOCKS, GCItemTags.METEORIC_IRON_BLOCKS);
        this.copy(GCBlockTags.DESH_BLOCKS, GCItemTags.DESH_BLOCKS);
        this.copy(GCBlockTags.TITANIUM_BLOCKS, GCItemTags.TITANIUM_BLOCKS);
        this.copy(GCBlockTags.LEAD_BLOCKS, GCItemTags.LEAD_BLOCKS);
        this.copy(GCBlockTags.NIOBIUM_BLOCKS, GCItemTags.NIOBIUM_BLOCKS);
        this.copy(GCBlockTags.FERRONIOBIUM_BLOCKS, GCItemTags.FERRONIOBIUM_BLOCKS);
        this.copy(GCBlockTags.PALLADIUM_BLOCKS, GCItemTags.PALLADIUM_BLOCKS);
        this.copy(GCBlockTags.MAGNESIUM_BLOCKS, GCItemTags.MAGNESIUM_BLOCKS);
        this.copy(GCBlockTags.URANIUM_BLOCKS, GCItemTags.URANIUM_BLOCKS);
        this.copy(GCBlockTags.LONSDALEITE_BLOCKS, GCItemTags.LONSDALEITE_BLOCKS);

        this.copy(GCBlockTags.SILICON_BLOCKS, GCItemTags.SILICON_BLOCKS);
        this.copy(GCBlockTags.CHEESE_BLOCKS, GCItemTags.CHEESE_BLOCKS);
        this.copy(GCBlockTags.LUNAR_SAPPHIRE_BLOCKS, GCItemTags.LUNAR_SAPPHIRE_BLOCKS);
        this.copy(GCBlockTags.OLIVINE_BLOCKS, GCItemTags.OLIVINE_BLOCKS);

        this.copy(GCBlockTags.RAW_TIN_BLOCKS, GCItemTags.RAW_TIN_BLOCKS);
        this.copy(GCBlockTags.RAW_ALUMINUM_BLOCKS, GCItemTags.RAW_ALUMINUM_BLOCKS);
        this.copy(GCBlockTags.RAW_METEORIC_IRON_BLOCKS, GCItemTags.RAW_METEORIC_IRON_BLOCKS);
        this.copy(GCBlockTags.RAW_DESH_BLOCKS, GCItemTags.RAW_DESH_BLOCKS);
        this.copy(GCBlockTags.RAW_TITANIUM_BLOCKS, GCItemTags.RAW_TITANIUM_BLOCKS);
        this.copy(GCBlockTags.RAW_LEAD_BLOCKS, GCItemTags.RAW_LEAD_BLOCKS);
        this.copy(GCBlockTags.RAW_NIOBIUM_BLOCKS, GCItemTags.RAW_NIOBIUM_BLOCKS);
        this.copy(GCBlockTags.RAW_PALLADIUM_BLOCKS, GCItemTags.RAW_PALLADIUM_BLOCKS);
        this.copy(GCBlockTags.RAW_MAGNESIUM_BLOCKS, GCItemTags.RAW_MAGNESIUM_BLOCKS);
        this.copy(GCBlockTags.RAW_URANIUM_BLOCKS, GCItemTags.RAW_URANIUM_BLOCKS);

        this.copy(ConventionalBlockTags.STORAGE_BLOCKS, ConventionalItemTags.STORAGE_BLOCKS);

        this.copy(ConventionalBlockTags.CLUSTERS, ConventionalItemTags.CLUSTERS);

        this.tag(GCItemTags.SILICONS)
                .add(GCItems.SILICON);

        this.tag(GCItemTags.LUNAR_SAPPHIRES)
                .add(GCItems.LUNAR_SAPPHIRE);
        this.tag(GCItemTags.OLIVINE_SHARDS)
                .add(GCItems.OLIVINE_SHARD);
        this.tag(GCItemTags.LONSDALEITE_GEMS)
                .add(GCItems.LONSDALEITE_GEM);
        this.tag(GCItemTags.SUPERIONIC_ICE_CRYSTALS)
                .add(GCItems.SUPERIONIC_ICE_CRYSTAL);
        this.tag(ConventionalItemTags.GEMS)
                .addTag(GCItemTags.LUNAR_SAPPHIRES)
                .addTag(GCItemTags.OLIVINE_SHARDS)
                .addTag(GCItemTags.LONSDALEITE_GEMS)
                .addTag(GCItemTags.SUPERIONIC_ICE_CRYSTALS);

        this.tag(GCItemTags.TIN_INGOTS)
                .add(GCItems.TIN_INGOT);
        this.tag(GCItemTags.ALUMINUM_INGOTS)
                .add(GCItems.ALUMINUM_INGOT);
        this.tag(GCItemTags.METEORIC_IRON_INGOTS)
                .add(GCItems.METEORIC_IRON_INGOT);
        this.tag(GCItemTags.DESH_INGOTS)
                .add(GCItems.DESH_INGOT);
        this.tag(GCItemTags.TITANIUM_INGOTS)
                .add(GCItems.TITANIUM_INGOT);
        this.tag(GCItemTags.LEAD_INGOTS)
                .add(GCItems.LEAD_INGOT);
        this.tag(GCItemTags.NIOBIUM_INGOTS)
                .add(GCItems.NIOBIUM_INGOT);
        this.tag(GCItemTags.FERRONIOBIUM_INGOTS)
                .add(GCItems.FERRONIOBIUM_INGOT);
        this.tag(GCItemTags.PALLADIUM_INGOTS)
                .add(GCItems.PALLADIUM_INGOT);
        this.tag(GCItemTags.MAGNESIUM_INGOTS)
                .add(GCItems.MAGNESIUM_INGOT);
        this.tag(GCItemTags.URANIUM_INGOTS)
                .add(GCItems.URANIUM_INGOT);
        this.tag(ConventionalItemTags.INGOTS)
                .addTag(GCItemTags.TIN_INGOTS)
                .addTag(GCItemTags.ALUMINUM_INGOTS)
                .addTag(GCItemTags.METEORIC_IRON_INGOTS)
                .addTag(GCItemTags.DESH_INGOTS)
                .addTag(GCItemTags.TITANIUM_INGOTS)
                .addTag(GCItemTags.LEAD_INGOTS)
                .addTag(GCItemTags.NIOBIUM_INGOTS)
                .addTag(GCItemTags.FERRONIOBIUM_INGOTS)
                .addTag(GCItemTags.PALLADIUM_INGOTS)
                .addTag(GCItemTags.MAGNESIUM_INGOTS)
                .addTag(GCItemTags.URANIUM_INGOTS);

        this.tag(GCItemTags.TIN_RAW_MATERIALS)
                .add(GCItems.RAW_TIN);
        this.tag(GCItemTags.ALUMINUM_RAW_MATERIALS)
                .add(GCItems.RAW_ALUMINUM);
        this.tag(GCItemTags.METEORIC_IRON_RAW_MATERIALS)
                .add(GCItems.RAW_METEORIC_IRON);
        this.tag(GCItemTags.DESH_RAW_MATERIALS)
                .add(GCItems.RAW_DESH);
        this.tag(GCItemTags.TITANIUM_RAW_MATERIALS)
                .add(GCItems.RAW_TITANIUM);
        this.tag(GCItemTags.LEAD_RAW_MATERIALS)
                .add(GCItems.RAW_LEAD);
        this.tag(GCItemTags.NIOBIUM_RAW_MATERIALS)
                .add(GCItems.RAW_NIOBIUM);
        this.tag(GCItemTags.PALLADIUM_RAW_MATERIALS)
                .add(GCItems.RAW_PALLADIUM);
        this.tag(GCItemTags.MAGNESIUM_RAW_MATERIALS)
                .add(GCItems.RAW_MAGNESIUM);
        this.tag(GCItemTags.URANIUM_RAW_MATERIALS)
                .add(GCItems.RAW_URANIUM);
        this.tag(ConventionalItemTags.RAW_MATERIALS)
                .addTag(GCItemTags.TIN_RAW_MATERIALS)
                .addTag(GCItemTags.ALUMINUM_RAW_MATERIALS)
                .addTag(GCItemTags.METEORIC_IRON_RAW_MATERIALS)
                .addTag(GCItemTags.DESH_RAW_MATERIALS)
                .addTag(GCItemTags.TITANIUM_RAW_MATERIALS)
                .addTag(GCItemTags.LEAD_RAW_MATERIALS)
                .addTag(GCItemTags.NIOBIUM_RAW_MATERIALS)
                .addTag(GCItemTags.PALLADIUM_RAW_MATERIALS)
                .addTag(GCItemTags.MAGNESIUM_RAW_MATERIALS)
                .addTag(GCItemTags.URANIUM_RAW_MATERIALS);

        this.tag(GCItemTags.TIN_NUGGETS)
                .add(GCItems.TIN_NUGGET);
        this.tag(GCItemTags.ALUMINUM_NUGGETS)
                .add(GCItems.ALUMINUM_NUGGET);
        this.tag(GCItemTags.METEORIC_IRON_NUGGETS)
                .add(GCItems.METEORIC_IRON_NUGGET);
        this.tag(GCItemTags.DESH_NUGGETS)
                .add(GCItems.DESH_NUGGET);
        this.tag(GCItemTags.TITANIUM_NUGGETS)
                .add(GCItems.TITANIUM_NUGGET);
        this.tag(GCItemTags.LEAD_NUGGETS)
                .add(GCItems.LEAD_NUGGET);
        this.tag(GCItemTags.NIOBIUM_NUGGETS)
                .add(GCItems.NIOBIUM_NUGGET);
        this.tag(ConventionalItemTags.NUGGETS)
                .addTag(GCItemTags.TIN_NUGGETS)
                .addTag(GCItemTags.ALUMINUM_NUGGETS)
                .addTag(GCItemTags.METEORIC_IRON_NUGGETS)
                .addTag(GCItemTags.DESH_NUGGETS)
                .addTag(GCItemTags.TITANIUM_NUGGETS)
                .addTag(GCItemTags.LEAD_NUGGETS)
                .addTag(GCItemTags.NIOBIUM_NUGGETS);

        this.tag(GCItemTags.COPPER_PLATES)
                .add(GCItems.COMPRESSED_COPPER);
        this.tag(GCItemTags.IRON_PLATES)
                .add(GCItems.COMPRESSED_IRON);
        this.tag(GCItemTags.TIN_PLATES)
                .add(GCItems.COMPRESSED_TIN);
        this.tag(GCItemTags.ALUMINUM_PLATES)
                .add(GCItems.COMPRESSED_ALUMINUM);
        this.tag(GCItemTags.BRONZE_PLATES)
                .add(GCItems.COMPRESSED_BRONZE);
        this.tag(GCItemTags.STEEL_PLATES)
                .add(GCItems.COMPRESSED_STEEL);
        this.tag(GCItemTags.FERRONIOBIUM_PLATES)
                .add(GCItems.COMPRESSED_FERRONIOBIUM);
        this.tag(GCItemTags.METEORIC_IRON_PLATES)
                .add(GCItems.COMPRESSED_METEORIC_IRON);
        this.tag(GCItemTags.DESH_PLATES)
                .add(GCItems.COMPRESSED_DESH);
        this.tag(GCItemTags.TITANIUM_PLATES)
                .add(GCItems.COMPRESSED_TITANIUM);
        this.tag(GCItemTags.NIOBIUM_PLATES)
                .add(GCItems.COMPRESSED_NIOBIUM);
        this.tag(GCItemTags.PALLADIUM_PLATES)
                .add(GCItems.COMPRESSED_PALLADIUM);
        this.tag(GCItemTags.MAGNESIUM_PLATES)
                .add(GCItems.COMPRESSED_MAGNESIUM);
        this.tag(GCItemTags.TIER_1_HEAVY_DUTY_PLATES)
                .add(GCItems.TIER_1_HEAVY_DUTY_PLATE);
        this.tag(GCItemTags.TIER_2_HEAVY_DUTY_PLATES)
                .add(GCItems.TIER_2_HEAVY_DUTY_PLATE);
        this.tag(GCItemTags.TIER_3_HEAVY_DUTY_PLATES)
                .add(GCItems.TIER_3_HEAVY_DUTY_PLATE);
        this.tag(GCItemTags.HEAVY_DUTY_PLATES)
                .addTag(GCItemTags.TIER_1_HEAVY_DUTY_PLATES)
                .addTag(GCItemTags.TIER_2_HEAVY_DUTY_PLATES)
                .addTag(GCItemTags.TIER_3_HEAVY_DUTY_PLATES);
        this.tag(GCItemTags.PLATES)
                .addTag(GCItemTags.COPPER_PLATES)
                .addTag(GCItemTags.IRON_PLATES)
                .addTag(GCItemTags.TIN_PLATES)
                .addTag(GCItemTags.ALUMINUM_PLATES)
                .addTag(GCItemTags.BRONZE_PLATES)
                .addTag(GCItemTags.STEEL_PLATES)
                .addTag(GCItemTags.FERRONIOBIUM_PLATES)
                .addTag(GCItemTags.METEORIC_IRON_PLATES)
                .addTag(GCItemTags.DESH_PLATES)
                .addTag(GCItemTags.TITANIUM_PLATES)
                .addTag(GCItemTags.NIOBIUM_PLATES)
                .addTag(GCItemTags.PALLADIUM_PLATES)
                .addTag(GCItemTags.MAGNESIUM_PLATES)
                .addTag(GCItemTags.HEAVY_DUTY_PLATES);

        this.tag(GCItemTags.STEEL_RODS)
                .add(GCItems.STEEL_POLE);
        this.tag(GCItemTags.DESH_RODS)
                .add(GCItems.DESH_STICK);
        this.tag(ConventionalItemTags.RODS)
                .addTag(GCItemTags.STEEL_RODS)
                .addTag(GCItemTags.DESH_RODS);

        this.tag(GCItemTags.TIN_CANISTERS)
                .add(GCItems.TIN_CANISTER);
        this.tag(GCItemTags.COPPER_CANISTERS)
                .add(GCItems.COPPER_CANISTER);
        this.tag(GCItemTags.CANISTERS)
                .addTag(GCItemTags.TIN_CANISTERS)
                .addTag(GCItemTags.COPPER_CANISTERS)
                .add(GCItems.FLUID_CANISTER);

        this.tag(GCItemTags.SOLAR_DUSTS)
                .add(GCItems.SOLAR_DUST);
        this.tag(GCItemTags.NIOBIUM_OXIDE_DUSTS)
                .add(GCItems.NIOBIUM_OXIDE);
        this.tag(ConventionalItemTags.DUSTS)
                .addTag(GCItemTags.SOLAR_DUSTS)
                .addTag(GCItemTags.NIOBIUM_OXIDE_DUSTS);

        this.tag(ItemTags.COALS)
                .add(GCItems.CARBON_FRAGMENTS);
        this.tag(ConventionalItemTags.COAL)
                .add(GCItems.CARBON_FRAGMENTS);

        this.tag(GCItemTags.WAFERS)
                .add(GCItems.BASIC_WAFER)
                .add(GCItems.ADVANCED_WAFER)
                .add(GCItems.BLUE_SOLAR_WAFER)
                .add(GCItems.SOLAR_ARRAY_WAFER);

        this.tag(GCItemTags.SCHEMATICS)
                .add(GCItems.BASIC_ROCKET_CONE_SCHEMATIC)
                .add(GCItems.BASIC_ROCKET_BODY_SCHEMATIC)
                .add(GCItems.BASIC_ROCKET_FINS_SCHEMATIC)
                .add(GCItems.BASIC_ROCKET_ENGINE_SCHEMATIC)
                .add(GCItems.TIER_2_ROCKET_SCHEMATIC)
                .add(GCItems.CARGO_ROCKET_SCHEMATIC)
                .add(GCItems.MOON_BUGGY_SCHEMATIC)
                .add(GCItems.TIER_3_ROCKET_SCHEMATIC)
                .add(GCItems.ASTRO_MINER_SCHEMATIC);

        this.tag(ConventionalItemTags.BREAD_FOODS)
                .add(GCItems.BURGER_BUN)
                .add(GCItems.CRACKER)
                .add(GCItems.CHEESE_CRACKER);
        this.tag(ConventionalItemTags.COOKIE_FOODS)
                .add(GCItems.CRACKER)
                .add(GCItems.CHEESE_CRACKER);
        this.tag(ItemTags.MEAT)
                .add(GCItems.GROUND_BEEF)
                .add(GCItems.BEEF_PATTY);
        this.tag(ConventionalItemTags.RAW_MEAT_FOODS)
                .add(GCItems.GROUND_BEEF);
        this.tag(ConventionalItemTags.COOKED_MEAT_FOODS)
                .add(GCItems.BEEF_PATTY);
        this.tag(ConventionalItemTags.EDIBLE_WHEN_PLACED_FOODS)
                .add(GCBlocks.MOON_CHEESE_WHEEL.asItem());
        this.tag(GCItemTags.CHEESE_FOODS)
                .add(GCItems.MOON_CHEESE_CURD)
                .add(GCItems.MOON_CHEESE_SLICE)
                .add(GCItems.CHEESE_CRACKER)
                .add(GCBlocks.MOON_CHEESE_WHEEL.asItem());
        this.tag(ConventionalItemTags.FRUITS_FOODS)
                .add(GCItems.MOON_TANGLE_FRUIT);
        this.tag(ConventionalItemTags.FOODS)
                .addTag(GCItemTags.CHEESE_FOODS)
                .addTag(GCItemTags.CANNED_FOODS)
                .add(GCItems.CHEESEBURGER)
                .add(GCItems.MOON_TANGLE_FRUIT)
                .add(GCItems.CRACKER)
                .add(GCItems.CHEESE_CRACKER);

        this.tag(GCItemTags.CANNED_FOODS)
                .add(GCItems.CANNED_FOOD);
        this.tag(GCItemTags.UNCANNABLE_FOODS)
                .forceAddTag(ConventionalItemTags.DRINKS);

        this.tag(GCItemTags.BURGER_BUN_SEEDS)
                .forceAddTag(ConventionalItemTags.PUMPKIN_SEEDS)
                .addOptionalTag(GCItemTags.SESAME_SEEDS)
                .addOptionalTag(GCItemTags.POPPY_SEEDS)
                .addOptionalTag(GCItemTags.SUNFLOWER_SEEDS)
                .addOptionalTag(GCItemTags.CHIA_SEEDS)
                .addOptionalTag(GCItemTags.FLAX_SEEDS);

        this.tag(ItemTags.WOLF_FOOD)
                .add(GCItems.MOON_CHEESE_CURD)
                .add(GCItems.MOON_CHEESE_SLICE);

        this.tag(GCItemTags.ROCKET_STORAGE_UPGRADE_ITEMS)
                .forceAddTag(ConventionalItemTags.WOODEN_CHESTS)
                .forceAddTag(ConventionalItemTags.WOODEN_BARRELS)
                .add(GCBlocks.PARACHEST.asItem());

        this.tag(ConventionalItemTags.MUSIC_DISCS)
                .add(GCItems.LEGACY_MUSIC_DISC_MARS)
                .add(GCItems.LEGACY_MUSIC_DISC_MIMAS)
                .add(GCItems.LEGACY_MUSIC_DISC_ORBIT)
                .add(GCItems.LEGACY_MUSIC_DISC_SPACERACE);
        this.tag(GCItemTags.EVOLVED_CREEPER_DROP_MUSIC_DISCS)
                .add(GCItems.LEGACY_MUSIC_DISC_MARS)
                .add(GCItems.LEGACY_MUSIC_DISC_MIMAS)
                .add(GCItems.LEGACY_MUSIC_DISC_ORBIT)
                .add(GCItems.LEGACY_MUSIC_DISC_SPACERACE);

        this.tag(GCItemTags.OIL_BUCKETS).add(GCItems.CRUDE_OIL_BUCKET);
        this.tag(GCItemTags.FUEL_BUCKETS).add(GCItems.FUEL_BUCKET);
        this.tag(GCItemTags.SULFURIC_ACID_BUCKETS).add(GCItems.SULFURIC_ACID_BUCKET);
        this.tag(ConventionalItemTags.BUCKETS)
                .addTag(GCItemTags.OIL_BUCKETS)
                .addTag(GCItemTags.FUEL_BUCKETS)
                .addTag(GCItemTags.SULFURIC_ACID_BUCKETS);

        this.copy(GCBlockTags.STAIRS, GCItemTags.STAIRS);
        this.copy(GCBlockTags.SLABS, GCItemTags.SLABS);
        this.copy(GCBlockTags.WALLS, GCItemTags.WALLS);
        this.tag(ItemTags.STAIRS).addTag(GCItemTags.STAIRS);
        this.tag(ItemTags.SLABS).addTag(GCItemTags.SLABS);
        this.tag(ItemTags.WALLS).addTag(GCItemTags.WALLS);

        this.copy(ConventionalBlockTags.STONES, ConventionalItemTags.STONES);

        this.copy(GCBlockTags.MOON_COBBLESTONES, GCItemTags.MOON_COBBLESTONES);
        this.copy(GCBlockTags.LUNASLATE_COBBLESTONES, GCItemTags.LUNASLATE_COBBLESTONES);
        this.copy(GCBlockTags.MARS_COBBLESTONES, GCItemTags.MARS_COBBLESTONES);
        this.copy(ConventionalBlockTags.COBBLESTONES, ConventionalItemTags.COBBLESTONES);

        this.copy(GCBlockTags.ASTEROID_ROCKS, GCItemTags.ASTEROID_ROCKS);

        this.copy(GCBlockTags.DECORATION_BLOCKS, GCItemTags.DECORATION_BLOCKS);
        this.copy(GCBlockTags.ALUMINUM_DECORATION_BLOCKS, GCItemTags.ALUMINUM_DECORATION_BLOCKS);
        this.copy(GCBlockTags.BRONZE_DECORATION_BLOCKS, GCItemTags.BRONZE_DECORATION_BLOCKS);
        this.copy(GCBlockTags.COPPER_DECORATION_BLOCKS, GCItemTags.COPPER_DECORATION_BLOCKS);
        this.copy(GCBlockTags.DARK_DECORATION_BLOCKS, GCItemTags.DARK_DECORATION_BLOCKS);
        this.copy(GCBlockTags.IRON_DECORATION_BLOCKS, GCItemTags.IRON_DECORATION_BLOCKS);
        this.copy(GCBlockTags.METEORIC_IRON_DECORATION_BLOCKS, GCItemTags.METEORIC_IRON_DECORATION_BLOCKS);
        this.copy(GCBlockTags.STEEL_DECORATION_BLOCKS, GCItemTags.STEEL_DECORATION_BLOCKS);
        this.copy(GCBlockTags.TIN_DECORATION_BLOCKS, GCItemTags.TIN_DECORATION_BLOCKS);
        this.copy(GCBlockTags.TITANIUM_DECORATION_BLOCKS, GCItemTags.TITANIUM_DECORATION_BLOCKS);

        this.tag(ItemTags.STONE_TOOL_MATERIALS)
                .add(GCBlocks.COBBLED_MOON_ROCK.asItem())
                .add(GCBlocks.COBBLED_LUNASLATE.asItem())
                .add(GCBlocks.MARS_COBBLESTONE.asItem())
                .add(GCBlocks.ASTEROID_ROCK.asItem())
                .add(GCBlocks.ASTEROID_ROCK_1.asItem())
                .add(GCBlocks.ASTEROID_ROCK_2.asItem())
                .add(GCBlocks.MERCURY_BASALT.asItem());
        this.tag(ItemTags.STONE_CRAFTING_MATERIALS)
                .add(GCBlocks.COBBLED_MOON_ROCK.asItem())
                .add(GCBlocks.COBBLED_LUNASLATE.asItem())
                .add(GCBlocks.MARS_COBBLESTONE.asItem())
                .add(GCBlocks.ASTEROID_ROCK.asItem())
                .add(GCBlocks.ASTEROID_ROCK_1.asItem())
                .add(GCBlocks.ASTEROID_ROCK_2.asItem())
                .add(GCBlocks.MERCURY_BASALT.asItem());

        this.tag(ItemTags.BEACON_PAYMENT_ITEMS)
                .add(GCItems.TIN_INGOT)
                .add(GCItems.ALUMINUM_INGOT)
                .add(GCItems.METEORIC_IRON_INGOT)
                .add(GCItems.DESH_INGOT)
                .add(GCItems.TITANIUM_INGOT)
                .add(GCItems.LEAD_INGOT)
                .add(GCItems.NIOBIUM_INGOT)
                .add(GCItems.FERRONIOBIUM_INGOT)
                .add(GCItems.LUNAR_SAPPHIRE);

        this.copy(ConventionalBlockTags.VILLAGER_JOB_SITES, ConventionalItemTags.VILLAGER_JOB_SITES);
        this.copy(BlockTags.DOORS, ItemTags.DOORS);
        this.copy(ConventionalBlockTags.GLASS_BLOCKS, ConventionalItemTags.GLASS_BLOCKS);
        this.copy(ConventionalBlockTags.GLASS_BLOCKS_COLORLESS, ConventionalItemTags.GLASS_BLOCKS_COLORLESS);
        this.copy(ConventionalBlockTags.GLASS_BLOCKS_TINTED, ConventionalItemTags.GLASS_BLOCKS_TINTED);
        this.copy(ConventionalBlockTags.GLASS_PANES, ConventionalItemTags.GLASS_PANES);
        this.copy(ConventionalBlockTags.GLASS_PANES_COLORLESS, ConventionalItemTags.GLASS_PANES_COLORLESS);
        this.copy(BlockTags.DIRT, ItemTags.DIRT);
        this.copy(BlockTags.SAND, ItemTags.SAND);
        this.copy(BlockTags.SMELTS_TO_GLASS, ItemTags.SMELTS_TO_GLASS);
        this.copy(BlockTags.LEAVES, ItemTags.LEAVES);
        this.copy(BlockTags.LOGS, ItemTags.LOGS);
        this.copy(BlockTags.STONE_BRICKS, ItemTags.STONE_BRICKS);
        this.copy(ConventionalBlockTags.BUDDING_BLOCKS, ConventionalItemTags.BUDDING_BLOCKS);
        this.copy(ConventionalBlockTags.BUDS, ConventionalItemTags.BUDS);
        this.copy(ConventionalBlockTags.CHESTS, ConventionalItemTags.CHESTS);
        this.copy(ConventionalBlockTags.WOODEN_CHESTS, ConventionalItemTags.WOODEN_CHESTS);
        this.copy(ConventionalBlockTags.PLAYER_WORKSTATIONS_FURNACES, ConventionalItemTags.PLAYER_WORKSTATIONS_FURNACES);
        this.copy(ConventionalBlockTags.PLAYER_WORKSTATIONS_CRAFTING_TABLES, ConventionalItemTags.PLAYER_WORKSTATIONS_CRAFTING_TABLES);
        this.tag(GCItemTags.TORCHES)
                .add(GCBlocks.GLOWSTONE_TORCH.asItem())
                .add(GCBlocks.UNLIT_TORCH.asItem())
                .add(GCBlocks.UNLIT_SOUL_TORCH.asItem());
        this.copy(GCBlockTags.LANTERNS, GCItemTags.LANTERNS);

        this.tag(GCItemTags.ROCKET_SCHEMATICS)
                .add(GCItems.BASIC_ROCKET_CONE_SCHEMATIC)
                .add(GCItems.BASIC_ROCKET_BODY_SCHEMATIC)
                .add(GCItems.BASIC_ROCKET_FINS_SCHEMATIC)
                .add(GCItems.BASIC_ROCKET_ENGINE_SCHEMATIC)
                .add(GCItems.PART_SCHEMATIC_COMMAND)
                .add(GCItems.PART_SCHEMATIC_ENGINE)
                .add(GCItems.PART_SCHEMATIC_TANK)
                .add(GCItems.PART_SCHEMATIC_ADAPTER)
                .add(GCItems.PART_SCHEMATIC_PAYLOAD)
                .add(GCItems.PART_SCHEMATIC_UTILITY)
                .add(GCItems.TIER_2_ROCKET_SCHEMATIC)
                .add(GCItems.TIER_3_ROCKET_SCHEMATIC)
                .add(GCItems.CARGO_ROCKET_SCHEMATIC)
                .add(GCItems.MOON_BUGGY_SCHEMATIC)
                .add(GCItems.ASTRO_MINER_SCHEMATIC);
    }

    protected FabricTagProvider<Item>.@NotNull FabricTagBuilder tag(TagKey<Item> tag) {
        return this.getOrCreateTagBuilder(tag);
    }
}
