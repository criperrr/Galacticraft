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

package dev.galacticraft.mod.data;

import dev.galacticraft.mod.content.GCBlockRegistry.DecorationSet;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.decoration.FlagBlock;
import dev.galacticraft.mod.content.block.special.ParachestBlock;
import dev.galacticraft.mod.content.block.special.launchpad.AbstractLaunchPad;
import dev.galacticraft.mod.content.item.GCItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.concurrent.CompletableFuture;

public class GCBlockLootTableProvider extends FabricBlockLootTableProvider {
    protected GCBlockLootTableProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(output, registryLookup);
    }

    @Override
    public void generate() {
        HolderLookup.RegistryLookup<Enchantment> enchantments = this.registries.lookupOrThrow(Registries.ENCHANTMENT);

        this.dropSelf(GCBlocks.GLOWSTONE_TORCH);
        this.dropSelf(GCBlocks.UNLIT_TORCH);
        this.dropSelf(GCBlocks.UNLIT_SOUL_TORCH);

        this.dropSelf(GCBlocks.GLOWSTONE_LANTERN);
        this.dropSelf(GCBlocks.UNLIT_LANTERN);
        this.dropSelf(GCBlocks.UNLIT_SOUL_LANTERN);

        for (DecorationSet decorationSet : GCBlocks.BLOCKS.getDecorations()) {
            this.dropSelf(decorationSet.block());
            this.dropSelf(decorationSet.stairs());
            this.dropSelf(decorationSet.slab());
            this.dropSelf(decorationSet.wall());
            this.dropSelf(decorationSet.detailedBlock());
            this.dropSelf(decorationSet.detailedStairs());
            this.dropSelf(decorationSet.detailedSlab());
            this.dropSelf(decorationSet.detailedWall());
        }

        this.dropSelf(GCBlocks.MOON_TURF);
        this.dropSelf(GCBlocks.MOON_DIRT);
        this.dropOther(GCBlocks.MOON_DIRT_PATH, GCBlocks.MOON_DIRT);

        this.dropSelf(GCBlocks.MOON_SURFACE_ROCK);
        this.dropSelf(GCBlocks.MOON_SURFACE_ROCK_SLAB);
        this.dropSelf(GCBlocks.MOON_SURFACE_ROCK_STAIRS);
        this.dropSelf(GCBlocks.MOON_SURFACE_ROCK_WALL);

        this.add(GCBlocks.MOON_ROCK, this.createSingleItemTableWithSilkTouch(GCBlocks.MOON_ROCK, GCBlocks.COBBLED_MOON_ROCK));
        this.dropSelf(GCBlocks.MOON_ROCK_SLAB);
        this.dropSelf(GCBlocks.MOON_ROCK_STAIRS);
        this.dropSelf(GCBlocks.MOON_ROCK_WALL);

        this.dropSelf(GCBlocks.MOON_ROCK_BRICK);
        this.dropSelf(GCBlocks.MOON_ROCK_BRICK_SLAB);
        this.dropSelf(GCBlocks.MOON_ROCK_BRICK_STAIRS);
        this.dropSelf(GCBlocks.MOON_ROCK_BRICK_WALL);

        this.dropSelf(GCBlocks.CRACKED_MOON_ROCK_BRICK);
        this.dropSelf(GCBlocks.CRACKED_MOON_ROCK_BRICK_SLAB);
        this.dropSelf(GCBlocks.CRACKED_MOON_ROCK_BRICK_STAIRS);
        this.dropSelf(GCBlocks.CRACKED_MOON_ROCK_BRICK_WALL);

        this.dropSelf(GCBlocks.CHISELED_MOON_ROCK_BRICK);
        this.dropSelf(GCBlocks.MOON_ROCK_PILLAR);

        this.dropSelf(GCBlocks.POLISHED_MOON_ROCK);
        this.dropSelf(GCBlocks.POLISHED_MOON_ROCK_SLAB);
        this.dropSelf(GCBlocks.POLISHED_MOON_ROCK_STAIRS);
        this.dropSelf(GCBlocks.POLISHED_MOON_ROCK_WALL);

        this.dropSelf(GCBlocks.COBBLED_MOON_ROCK);
        this.dropSelf(GCBlocks.COBBLED_MOON_ROCK_SLAB);
        this.dropSelf(GCBlocks.COBBLED_MOON_ROCK_STAIRS);
        this.dropSelf(GCBlocks.COBBLED_MOON_ROCK_WALL);

        this.add(GCBlocks.LUNASLATE, this.createSingleItemTableWithSilkTouch(GCBlocks.LUNASLATE, GCBlocks.COBBLED_LUNASLATE));
        this.dropSelf(GCBlocks.LUNASLATE_SLAB);
        this.dropSelf(GCBlocks.LUNASLATE_STAIRS);
        this.dropSelf(GCBlocks.LUNASLATE_WALL);

        this.dropSelf(GCBlocks.COBBLED_LUNASLATE);
        this.dropSelf(GCBlocks.COBBLED_LUNASLATE_SLAB);
        this.dropSelf(GCBlocks.COBBLED_LUNASLATE_STAIRS);
        this.dropSelf(GCBlocks.COBBLED_LUNASLATE_WALL);

        this.dropSelf(GCBlocks.MOON_BASALT);
        this.dropSelf(GCBlocks.MOON_BASALT_SLAB);
        this.dropSelf(GCBlocks.MOON_BASALT_STAIRS);
        this.dropSelf(GCBlocks.MOON_BASALT_WALL);

        this.dropSelf(GCBlocks.MOON_BASALT_BRICK);
        this.dropSelf(GCBlocks.MOON_BASALT_BRICK_SLAB);
        this.dropSelf(GCBlocks.MOON_BASALT_BRICK_STAIRS);
        this.dropSelf(GCBlocks.MOON_BASALT_BRICK_WALL);

        this.dropSelf(GCBlocks.CRACKED_MOON_BASALT_BRICK);
        this.dropSelf(GCBlocks.CRACKED_MOON_BASALT_BRICK_SLAB);
        this.dropSelf(GCBlocks.CRACKED_MOON_BASALT_BRICK_STAIRS);
        this.dropSelf(GCBlocks.CRACKED_MOON_BASALT_BRICK_WALL);

        // MOON PLANTS

        this.dropSelf(GCBlocks.MOON_WEED);
        this.dropSelf(GCBlocks.MOON_SHRUBS);
        this.dropSelf(GCBlocks.MOON_MOSS);
        this.dropSelf(GCBlocks.MOON_TANGLE);

        this.dropSelf(GCBlocks.MARS_SURFACE_ROCK);
        this.dropSelf(GCBlocks.MARS_SUB_SURFACE_ROCK);

        this.add(GCBlocks.MARS_STONE, this.createSingleItemTableWithSilkTouch(GCBlocks.MARS_STONE, GCBlocks.MARS_COBBLESTONE));
        this.dropSelf(GCBlocks.MARS_STONE_SLAB);
        this.dropSelf(GCBlocks.MARS_STONE_STAIRS);
        this.dropSelf(GCBlocks.MARS_STONE_WALL);

        this.dropSelf(GCBlocks.MARS_COBBLESTONE);
        this.dropSelf(GCBlocks.MARS_COBBLESTONE_SLAB);
        this.dropSelf(GCBlocks.MARS_COBBLESTONE_STAIRS);
        this.dropSelf(GCBlocks.MARS_COBBLESTONE_WALL);
        this.dropSelf(GCBlocks.MARS_BASALT);
        this.dropSelf(GCBlocks.MARS_SILTSTONE);
        this.dropSelf(GCBlocks.MARS_BRECCIA);
        this.dropSelf(GCBlocks.MARS_BASALTIC_SAND);
        this.dropSelf(GCBlocks.MARS_FROST_REGOLITH);
        this.dropSelf(GCBlocks.MARS_DEEP_STONE);

        this.dropSelf(GCBlocks.ASTEROID_ROCK);
        this.dropSelf(GCBlocks.ASTEROID_ROCK_1);
        this.dropSelf(GCBlocks.ASTEROID_ROCK_2);
        this.dropSelf(GCBlocks.DENSE_ICE);

        this.dropSelf(GCBlocks.SOFT_VENUS_ROCK);
        this.dropSelf(GCBlocks.HARD_VENUS_ROCK);
        this.dropSelf(GCBlocks.SCORCHED_VENUS_ROCK);
        this.add(GCBlocks.VOLCANIC_ROCK, this.createSilkTouchOnlyTable(GCBlocks.VOLCANIC_ROCK));

        // MERCURY
        this.dropSelf(GCBlocks.MERCURY_REGOLITH);
        this.dropSelf(GCBlocks.MERCURY_COMPACTED_REGOLITH);
        this.dropSelf(GCBlocks.MERCURY_FROST_REGOLITH);
        this.dropSelf(GCBlocks.MERCURY_HOLLOW_DEPOSIT);
        this.dropSelf(GCBlocks.MERCURY_BASALT);
        this.dropSelf(GCBlocks.MERCURY_SHOCK_BRECCIA);
        this.dropSelf(GCBlocks.MERCURY_GRAPHITE_ROCK);
        this.dropSelf(GCBlocks.MERCURY_BASALT_BRICK);

        this.dropSelf(GCBlocks.MERCURY_ALUMINUM_ORE);
        this.dropSelf(GCBlocks.MERCURY_COPPER_ORE);
        this.dropSelf(GCBlocks.MERCURY_TITANIUM_ORE);
        this.dropSelf(GCBlocks.MERCURY_NATIVE_IRON_ORE);
        this.dropSelf(GCBlocks.MERCURY_GRAPHITE_ORE);
        this.dropSelf(GCBlocks.MERCURY_SULFIDE_ORE);
        this.add(GCBlocks.MERCURY_NIOBIUM_ORE, this.createOreDrop(GCBlocks.MERCURY_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.MERCURY_GOLD_ORE, this.createOreDrop(GCBlocks.MERCURY_GOLD_ORE, Items.RAW_GOLD));
        this.add(GCBlocks.MERCURY_LEAD_ORE, this.createOreDrop(GCBlocks.MERCURY_LEAD_ORE, GCItems.RAW_LEAD));

        // JUPITER HYPERBARIC CORE
        this.add(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK, this.createOreDrop(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK, GCItems.METALLIC_HYDROGEN_CELL));
        this.dropSelf(GCBlocks.JUPITER_CORE_BRECCIA);
        this.add(GCBlocks.JUPITER_PALLADIUM_ORE, this.createOreDrop(GCBlocks.JUPITER_PALLADIUM_ORE, GCItems.RAW_PALLADIUM));

        // SATURN HYPERBARIC CORE
        this.dropSelf(GCBlocks.SATURN_HELIUM_MANTLE_ROCK);
        this.add(GCBlocks.SATURN_MAGNESIUM_ORE, this.createOreDrop(GCBlocks.SATURN_MAGNESIUM_ORE, GCItems.RAW_MAGNESIUM));

        // URANUS HYPERBARIC CORE
        this.dropSelf(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK);
        this.add(GCBlocks.URANUS_DIAMOND_BEARING_ROCK, this.createOreDrop(GCBlocks.URANUS_DIAMOND_BEARING_ROCK, GCItems.LONSDALEITE_GEM));
        this.add(GCBlocks.URANUS_URANIUM_ORE, this.createOreDrop(GCBlocks.URANUS_URANIUM_ORE, GCItems.RAW_URANIUM));

        // NEPTUNE HYPERBARIC CORE
        this.add(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK, this.createOreDrop(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK, GCItems.SUPERIONIC_ICE_CRYSTAL));

        // INNER & JOVIAN MOONS (PHASE 3)
        this.dropSelf(GCBlocks.PHOBOS_REGOLITH);
        this.dropSelf(GCBlocks.PHOBOS_ROCK);
        this.dropSelf(GCBlocks.PHOBOS_BRECCIA);
        this.dropSelf(GCBlocks.PHOBOS_SLATE);
        this.add(GCBlocks.PHOBOS_GRAPHITE_ORE, this.createOreDrop(GCBlocks.PHOBOS_GRAPHITE_ORE, GCItems.CARBON_FRAGMENTS, 2.0F, 4.0F));
        this.add(GCBlocks.PHOBOS_IRON_ORE, this.createOreDrop(GCBlocks.PHOBOS_IRON_ORE, Items.RAW_IRON));

        this.dropSelf(GCBlocks.DEIMOS_REGOLITH);
        this.dropSelf(GCBlocks.DEIMOS_ROCK);
        this.dropSelf(GCBlocks.DEIMOS_SLATE);
        this.add(GCBlocks.DEIMOS_SILICON_ORE, this.createOreDrop(GCBlocks.DEIMOS_SILICON_ORE, GCItems.SILICON, 2.0F, 4.0F));
        this.add(GCBlocks.DEIMOS_ALUMINUM_ORE, this.createOreDrop(GCBlocks.DEIMOS_ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        this.add(GCBlocks.DEIMOS_IRON_ORE, this.createOreDrop(GCBlocks.DEIMOS_IRON_ORE, Items.RAW_IRON));

        this.dropSelf(GCBlocks.IO_SULFUR_CRUST);
        this.dropSelf(GCBlocks.IO_VOLCANIC_ROCK);
        this.dropSelf(GCBlocks.IO_SILICATE_BASALT);
        this.dropSelf(GCBlocks.IO_MAGMA_CRUST);
        this.add(GCBlocks.IO_PALLADIUM_ORE, this.createOreDrop(GCBlocks.IO_PALLADIUM_ORE, GCItems.RAW_PALLADIUM));
        this.dropSelf(GCBlocks.IO_SULFUR_ORE);
        this.add(GCBlocks.IO_TITANIUM_ORE, this.createOreDrop(GCBlocks.IO_TITANIUM_ORE, GCItems.RAW_TITANIUM));

        this.dropSelf(GCBlocks.EUROPA_ICE_CRUST);
        this.dropSelf(GCBlocks.EUROPA_LINEAE_ICE);
        this.dropSelf(GCBlocks.EUROPA_SEABED_ROCK);
        this.add(GCBlocks.EUROPA_NIOBIUM_ORE, this.createOreDrop(GCBlocks.EUROPA_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.EUROPA_IRON_ORE, this.createOreDrop(GCBlocks.EUROPA_IRON_ORE, Items.RAW_IRON));

        this.dropSelf(GCBlocks.GANYMEDE_SULCI_ROCK);
        this.dropSelf(GCBlocks.GANYMEDE_REGIO_ROCK);
        this.dropSelf(GCBlocks.GANYMEDE_SLATE);
        this.add(GCBlocks.GANYMEDE_NIOBIUM_ORE, this.createOreDrop(GCBlocks.GANYMEDE_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.GANYMEDE_TITANIUM_ORE, this.createOreDrop(GCBlocks.GANYMEDE_TITANIUM_ORE, GCItems.RAW_TITANIUM));
        this.add(GCBlocks.GANYMEDE_PALLADIUM_ORE, this.createOreDrop(GCBlocks.GANYMEDE_PALLADIUM_ORE, GCItems.RAW_PALLADIUM));

        this.dropSelf(GCBlocks.CALLISTO_CRUST);
        this.dropSelf(GCBlocks.CALLISTO_ROCK);
        this.dropSelf(GCBlocks.CALLISTO_VALHALLA_BRECCIA);
        this.add(GCBlocks.CALLISTO_IRON_ORE, this.createOreDrop(GCBlocks.CALLISTO_IRON_ORE, Items.RAW_IRON));
        this.add(GCBlocks.CALLISTO_ALUMINUM_ORE, this.createOreDrop(GCBlocks.CALLISTO_ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        this.add(GCBlocks.CALLISTO_NIOBIUM_ORE, this.createOreDrop(GCBlocks.CALLISTO_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        // PHASE 4 OUTER MOONS
        this.dropSelf(GCBlocks.TITAN_THOLIN_SAND);
        this.dropSelf(GCBlocks.TITAN_HYDROCARBON_CRUST);
        this.dropSelf(GCBlocks.TITAN_WATER_ICE_ROCK);
        this.add(GCBlocks.TITAN_MAGNESIUM_ORE, this.createOreDrop(GCBlocks.TITAN_MAGNESIUM_ORE, GCItems.RAW_MAGNESIUM));
        this.add(GCBlocks.TITAN_IRON_ORE, this.createOreDrop(GCBlocks.TITAN_IRON_ORE, Items.RAW_IRON));
        this.add(GCBlocks.TITAN_SILICON_ORE, this.createOreDrop(GCBlocks.TITAN_SILICON_ORE, GCItems.SILICON, 4.0F, 6.0F));

        this.dropSelf(GCBlocks.ENCELADUS_ICE_CRUST);
        this.dropSelf(GCBlocks.ENCELADUS_TIGER_STRIPE_ICE);
        this.dropSelf(GCBlocks.ENCELADUS_SEABED_ROCK);
        this.add(GCBlocks.ENCELADUS_MAGNESIUM_ORE, this.createOreDrop(GCBlocks.ENCELADUS_MAGNESIUM_ORE, GCItems.RAW_MAGNESIUM));
        this.add(GCBlocks.ENCELADUS_NIOBIUM_ORE, this.createOreDrop(GCBlocks.ENCELADUS_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));

        this.dropSelf(GCBlocks.TITANIA_ICE_SILICATE);
        this.dropSelf(GCBlocks.TITANIA_FROST_CRUST);
        this.dropSelf(GCBlocks.TITANIA_CHASM_SLATE);
        this.add(GCBlocks.TITANIA_URANIUM_ORE, this.createOreDrop(GCBlocks.TITANIA_URANIUM_ORE, GCItems.RAW_URANIUM));
        this.add(GCBlocks.TITANIA_LONSDALEITE_ORE, this.createOreDrop(GCBlocks.TITANIA_LONSDALEITE_ORE, GCItems.LONSDALEITE_GEM));
        this.add(GCBlocks.TITANIA_TITANIUM_ORE, this.createOreDrop(GCBlocks.TITANIA_TITANIUM_ORE, GCItems.RAW_TITANIUM));

        this.dropSelf(GCBlocks.OBERON_DARK_ROCK);
        this.dropSelf(GCBlocks.OBERON_REDDISH_REGOLITH);
        this.dropSelf(GCBlocks.OBERON_IMPACT_BRECCIA);
        this.add(GCBlocks.OBERON_URANIUM_ORE, this.createOreDrop(GCBlocks.OBERON_URANIUM_ORE, GCItems.RAW_URANIUM));
        this.add(GCBlocks.OBERON_NIOBIUM_ORE, this.createOreDrop(GCBlocks.OBERON_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));

        this.dropSelf(GCBlocks.TRITON_NITROGEN_ICE);
        this.dropSelf(GCBlocks.TRITON_CANTALOUPE_CRUST);
        this.dropSelf(GCBlocks.TRITON_CRYO_BASALT);
        this.add(GCBlocks.TRITON_SUPERIONIC_ORE, this.createOreDrop(GCBlocks.TRITON_SUPERIONIC_ORE, GCItems.SUPERIONIC_ICE_CRYSTAL));
        this.dropSelf(GCBlocks.TRITON_XENON_CLATHRATE_ORE);
        this.dropSelf(GCBlocks.PUMICE);
        this.add(GCBlocks.VAPOR_SPOUT, this.createSingleItemTableWithSilkTouch(GCBlocks.VAPOR_SPOUT, GCBlocks.SOFT_VENUS_ROCK));
        this.add(GCBlocks.CRASHED_PROBE, this.createSilkTouchOnlyTable(GCBlocks.CRASHED_PROBE));

        this.dropSelf(GCBlocks.WALKWAY);
        this.dropSelf(GCBlocks.FLUID_PIPE_WALKWAY);
        this.dropSelf(GCBlocks.WIRE_WALKWAY);
        this.dropSelf(GCBlocks.HEAVY_WIRE_WALKWAY);
        this.dropSelf(GCBlocks.TIN_LADDER);
        this.dropSelf(GCBlocks.IRON_GRATING);
        this.dropSelf(GCBlocks.METEORIC_IRON_DOOR);

        this.add(GCBlocks.CANNED_FOOD, LootTable.lootTable());

        // Only drop from the bottom section of a flag, and copy a few components (same ones that banner loot tables copy)
        for (Block flag : GCBlocks.FLAGS.colorMap().values()) {
            this.add(
                flag,
                LootTable.lootTable().withPool(
                    this.applyExplosionCondition(
                        flag,
                        LootPool.lootPool()
                            .setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(flag)
                                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(flag)
                                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(FlagBlock.SECTION, FlagBlock.Section.BOTTOM)))
                                    .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                            .include(DataComponents.CUSTOM_NAME)
                                            .include(DataComponents.ITEM_NAME)
                                            .include(DataComponents.HIDE_ADDITIONAL_TOOLTIP)
                                            .include(DataComponents.BANNER_PATTERNS)))
                    )
                )
            );
        }

        this.dropSelf(GCBlocks.ALUMINUM_WIRE);
        this.dropSelf(GCBlocks.HEAVY_ALUMINUM_WIRE);
        this.dropSelf(GCBlocks.SEALABLE_ALUMINUM_WIRE);
        this.dropSelf(GCBlocks.HEAVY_SEALABLE_ALUMINUM_WIRE);
        for (Block pipe : GCBlocks.SEALABLE_FLUID_PIPES.values()) {
            this.dropSelf(pipe);
        }

        for (Block pipe : GCBlocks.GLASS_FLUID_PIPES.values()) {
            this.dropSelf(pipe);
        }

        this.dropSelf(GCBlocks.VACUUM_GLASS);
        this.dropSelf(GCBlocks.CLEAR_VACUUM_GLASS);
        this.dropSelf(GCBlocks.STRONG_VACUUM_GLASS);

        // MOON GLASSES

        this.dropSelf(GCBlocks.OLIVINE_GLASS);
        this.dropSelf(GCBlocks.OLIVINE_GLASS_PANE);
        this.dropSelf(GCBlocks.MOON_GLASS);
        this.dropSelf(GCBlocks.MOON_GLASS_PANE);

        // --ORES-- (alphabetical)
        //ALUMINUM
        this.add(GCBlocks.ALUMINUM_ORE, this.createOreDrop(GCBlocks.ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        this.add(GCBlocks.DEEPSLATE_ALUMINUM_ORE, this.createOreDrop(GCBlocks.DEEPSLATE_ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        this.add(GCBlocks.MOON_ALUMINUM_ORE, this.createOreDrop(GCBlocks.MOON_ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        this.add(GCBlocks.MARS_ALUMINUM_ORE, this.createOreDrop(GCBlocks.MARS_ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        this.add(GCBlocks.ASTEROID_ALUMINUM_ORE, this.createOreDrop(GCBlocks.ASTEROID_ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        this.add(GCBlocks.VENUS_ALUMINUM_ORE, this.createOreDrop(GCBlocks.VENUS_ALUMINUM_ORE, GCItems.RAW_ALUMINUM));
        //CHEESE
        this.add(GCBlocks.MOON_CHEESE_ORE, this.createOreDrop(GCBlocks.MOON_CHEESE_ORE, GCItems.MOON_CHEESE_CURD, 2.0F, 6.0F));
        //COPPER
        this.add(GCBlocks.MOON_COPPER_ORE, this.createCopperOreDrops(GCBlocks.MOON_COPPER_ORE));
        this.add(GCBlocks.LUNASLATE_COPPER_ORE, this.createCopperOreDrops(GCBlocks.LUNASLATE_COPPER_ORE));
        this.add(GCBlocks.MARS_COPPER_ORE, this.createCopperOreDrops(GCBlocks.MARS_COPPER_ORE));
        this.add(GCBlocks.ASTEROID_COPPER_ORE, this.createCopperOreDrops(GCBlocks.ASTEROID_COPPER_ORE));
        this.add(GCBlocks.VENUS_COPPER_ORE, this.createCopperOreDrops(GCBlocks.VENUS_COPPER_ORE));
        //DESH
        this.add(GCBlocks.DESH_ORE, this.createOreDrop(GCBlocks.DESH_ORE, GCItems.RAW_DESH));
        //GALENA
        this.add(GCBlocks.GALENA_ORE, this.createOreDrop(GCBlocks.GALENA_ORE, GCItems.RAW_LEAD));
        //GOLD
        this.add(GCBlocks.MOON_GOLD_ORE, this.createOreDrop(GCBlocks.MOON_GOLD_ORE, Items.RAW_GOLD));
        this.add(GCBlocks.MARS_GOLD_ORE, this.createOreDrop(GCBlocks.MARS_GOLD_ORE, Items.RAW_GOLD));
        this.add(GCBlocks.ASTEROID_GOLD_ORE, this.createOreDrop(GCBlocks.ASTEROID_GOLD_ORE, Items.RAW_GOLD));
        this.add(GCBlocks.VENUS_GOLD_ORE, this.createOreDrop(GCBlocks.VENUS_GOLD_ORE, Items.RAW_GOLD));
        //GRAPHITE
        this.add(GCBlocks.MARS_GRAPHITE_ORE, this.createOreDrop(GCBlocks.MARS_GRAPHITE_ORE, GCItems.CARBON_FRAGMENTS, 2.0F, 4.0F));
        this.add(GCBlocks.ASTEROID_GRAPHITE_ORE, this.createOreDrop(GCBlocks.ASTEROID_GRAPHITE_ORE, GCItems.CARBON_FRAGMENTS, 2.0F, 4.0F));
        //ILMENITE / TITANIUM
        this.add(GCBlocks.ILMENITE_ORE, this.createOreDrop(GCBlocks.ILMENITE_ORE, GCItems.RAW_TITANIUM));
        this.add(GCBlocks.MOON_ILMENITE_ORE, this.createOreDrop(GCBlocks.MOON_ILMENITE_ORE, GCItems.RAW_TITANIUM));
        this.add(GCBlocks.MARS_TITANIUM_ORE, this.createOreDrop(GCBlocks.MARS_TITANIUM_ORE, GCItems.RAW_TITANIUM));
        this.add(GCBlocks.VENUS_TITANIUM_ORE, this.createOreDrop(GCBlocks.VENUS_TITANIUM_ORE, GCItems.RAW_TITANIUM));
        //IRON
        this.add(GCBlocks.MOON_IRON_ORE, this.createOreDrop(GCBlocks.MOON_IRON_ORE, Items.RAW_IRON));
        this.add(GCBlocks.MARS_IRON_ORE, this.createOreDrop(GCBlocks.MARS_IRON_ORE, Items.RAW_IRON));
        this.add(GCBlocks.ASTEROID_IRON_ORE, this.createOreDrop(GCBlocks.ASTEROID_IRON_ORE, Items.RAW_IRON));
        this.add(GCBlocks.VENUS_IRON_ORE, this.createOreDrop(GCBlocks.VENUS_IRON_ORE, Items.RAW_IRON));
        //NIOBIUM
        this.add(GCBlocks.NIOBIUM_ORE, this.createOreDrop(GCBlocks.NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.DEEPSLATE_NIOBIUM_ORE, this.createOreDrop(GCBlocks.DEEPSLATE_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.MOON_NIOBIUM_ORE, this.createOreDrop(GCBlocks.MOON_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.MARS_NIOBIUM_ORE, this.createOreDrop(GCBlocks.MARS_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.ASTEROID_NIOBIUM_ORE, this.createOreDrop(GCBlocks.ASTEROID_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        this.add(GCBlocks.VENUS_NIOBIUM_ORE, this.createOreDrop(GCBlocks.VENUS_NIOBIUM_ORE, GCItems.RAW_NIOBIUM));
        //REDSTONE
        this.add(GCBlocks.MOON_REDSTONE_ORE, this.createRedstoneOreDrops(GCBlocks.MOON_REDSTONE_ORE));
        this.add(GCBlocks.MARS_REDSTONE_ORE, this.createRedstoneOreDrops(GCBlocks.MARS_REDSTONE_ORE));
        this.add(GCBlocks.ASTEROID_REDSTONE_ORE, this.createRedstoneOreDrops(GCBlocks.ASTEROID_REDSTONE_ORE));
        this.add(GCBlocks.VENUS_REDSTONE_ORE, this.createRedstoneOreDrops(GCBlocks.VENUS_REDSTONE_ORE));
        //SAPPHIRE
        this.add(GCBlocks.LUNAR_SAPPHIRE_ORE, this.createOreDrop(GCBlocks.LUNAR_SAPPHIRE_ORE, GCItems.LUNAR_SAPPHIRE));
        //SILICON
        this.add(GCBlocks.SILICON_ORE, this.createOreDrop(GCBlocks.SILICON_ORE, GCItems.SILICON, 4.0F, 6.0F));
        this.add(GCBlocks.DEEPSLATE_SILICON_ORE, this.createOreDrop(GCBlocks.DEEPSLATE_SILICON_ORE, GCItems.SILICON, 4.0F, 6.0F));
        this.add(GCBlocks.MOON_SILICON_ORE, this.createOreDrop(GCBlocks.MOON_SILICON_ORE, GCItems.SILICON, 4.0F, 6.0F));
        this.add(GCBlocks.MARS_SILICON_ORE, this.createOreDrop(GCBlocks.MARS_SILICON_ORE, GCItems.SILICON, 4.0F, 6.0F));
        this.add(GCBlocks.ASTEROID_SILICON_ORE, this.createOreDrop(GCBlocks.ASTEROID_SILICON_ORE, GCItems.SILICON, 4.0F, 6.0F));
        this.add(GCBlocks.VENUS_SILICON_ORE, this.createOreDrop(GCBlocks.VENUS_SILICON_ORE, GCItems.SILICON, 4.0F, 6.0F));
        //SOLAR
        this.add(GCBlocks.SOLAR_ORE, this.createOreDrop(GCBlocks.SOLAR_ORE, GCItems.SOLAR_DUST));
        //TIN
        this.add(GCBlocks.TIN_ORE, this.createOreDrop(GCBlocks.TIN_ORE, GCItems.RAW_TIN, 2.0F, 5.0F));
        this.add(GCBlocks.DEEPSLATE_TIN_ORE, this.createOreDrop(GCBlocks.DEEPSLATE_TIN_ORE, GCItems.RAW_TIN, 2.0F, 5.0F));
        this.add(GCBlocks.MOON_TIN_ORE, this.createOreDrop(GCBlocks.MOON_TIN_ORE, GCItems.RAW_TIN, 2.0F, 5.0F));
        this.add(GCBlocks.LUNASLATE_TIN_ORE, this.createOreDrop(GCBlocks.LUNASLATE_TIN_ORE, GCItems.RAW_TIN, 2.0F, 5.0F));
        this.add(GCBlocks.MARS_TIN_ORE, this.createOreDrop(GCBlocks.MARS_TIN_ORE, GCItems.RAW_TIN, 2.0F, 5.0F));
        this.add(GCBlocks.VENUS_TIN_ORE, this.createOreDrop(GCBlocks.VENUS_TIN_ORE, GCItems.RAW_TIN, 2.0F, 5.0F));

        this.add(GCBlocks.OLIVINE_CLUSTER, this.createCrystalClusterDrop(GCBlocks.OLIVINE_CLUSTER, GCItems.OLIVINE_SHARD));
        this.add(GCBlocks.OLIVINE_BASALT, this.createOreDrop(GCBlocks.OLIVINE_BASALT, GCItems.OLIVINE_SHARD, 1.0F, 2.0F));
        this.add(GCBlocks.RICH_OLIVINE_BASALT, this.createOreDrop(GCBlocks.RICH_OLIVINE_BASALT, GCItems.OLIVINE_SHARD, 3.0F, 4.0F));

        this.add(GCBlocks.FALLEN_METEOR, this.createOreDrop(GCBlocks.FALLEN_METEOR, GCItems.RAW_METEORIC_IRON, 1.0f, 2.0f));

        this.dropSelf(GCBlocks.SILICON_BLOCK);
        this.dropSelf(GCBlocks.METEORIC_IRON_BLOCK);
        this.dropSelf(GCBlocks.DESH_BLOCK);
        this.dropSelf(GCBlocks.ALUMINUM_BLOCK);
        this.dropSelf(GCBlocks.TIN_BLOCK);
        this.dropSelf(GCBlocks.TITANIUM_BLOCK);
        this.dropSelf(GCBlocks.LEAD_BLOCK);
        this.dropSelf(GCBlocks.NIOBIUM_BLOCK);
        this.dropSelf(GCBlocks.FERRONIOBIUM_BLOCK);
        this.dropSelf(GCBlocks.PALLADIUM_BLOCK);
        this.dropSelf(GCBlocks.MAGNESIUM_BLOCK);
        this.dropSelf(GCBlocks.URANIUM_BLOCK);
        this.dropSelf(GCBlocks.LONSDALEITE_BLOCK);
        this.dropSelf(GCBlocks.LUNAR_SAPPHIRE_BLOCK);
        this.dropSelf(GCBlocks.OLIVINE_BLOCK);
        this.dropSelf(GCBlocks.BUDDING_OLIVINE);
        this.dropSelf(GCBlocks.RAW_METEORIC_IRON_BLOCK);
        this.dropSelf(GCBlocks.RAW_DESH_BLOCK);
        this.dropSelf(GCBlocks.RAW_ALUMINUM_BLOCK);
        this.dropSelf(GCBlocks.RAW_TIN_BLOCK);
        this.dropSelf(GCBlocks.RAW_TITANIUM_BLOCK);
        this.dropSelf(GCBlocks.RAW_LEAD_BLOCK);
        this.dropSelf(GCBlocks.RAW_NIOBIUM_BLOCK);
        this.dropSelf(GCBlocks.RAW_PALLADIUM_BLOCK);
        this.dropSelf(GCBlocks.RAW_MAGNESIUM_BLOCK);
        this.dropSelf(GCBlocks.RAW_URANIUM_BLOCK);

        this.dropSelf(GCBlocks.MOON_CHEESE_BLOCK);
        this.dropSelf(GCBlocks.MOON_CHEESE_LOG);
        this.dropSelf(GCBlocks.MOON_CHEESE_LEAVES);

        this.add(GCBlocks.MOON_CHEESE_WHEEL, noDrop());
        this.add(GCBlocks.CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.CANDLE));
        this.add(GCBlocks.WHITE_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.WHITE_CANDLE));
        this.add(GCBlocks.ORANGE_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.ORANGE_CANDLE));
        this.add(GCBlocks.MAGENTA_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.MAGENTA_CANDLE));
        this.add(GCBlocks.LIGHT_BLUE_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.LIGHT_BLUE_CANDLE));
        this.add(GCBlocks.YELLOW_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.YELLOW_CANDLE));
        this.add(GCBlocks.LIME_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.LIME_CANDLE));
        this.add(GCBlocks.PINK_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.PINK_CANDLE));
        this.add(GCBlocks.GRAY_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.GRAY_CANDLE));
        this.add(GCBlocks.LIGHT_GRAY_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.LIGHT_GRAY_CANDLE));
        this.add(GCBlocks.CYAN_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.CYAN_CANDLE));
        this.add(GCBlocks.PURPLE_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.PURPLE_CANDLE));
        this.add(GCBlocks.BLUE_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.BLUE_CANDLE));
        this.add(GCBlocks.BROWN_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.BROWN_CANDLE));
        this.add(GCBlocks.GREEN_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.GREEN_CANDLE));
        this.add(GCBlocks.RED_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.RED_CANDLE));
        this.add(GCBlocks.BLACK_CANDLE_MOON_CHEESE_WHEEL, createCandleCakeDrops(Blocks.BLACK_CANDLE));

        this.dropSelf(GCBlocks.LUNAR_CARTOGRAPHY_TABLE);

        this.add(GCBlocks.CAVERNOUS_VINES, BlockLootSubProvider::createShearsOnlyDrop);

        this.add(GCBlocks.ROCKET_LAUNCH_PAD, this::createLaunchPadTable);
        this.dropSelf(GCBlocks.REINFORCED_LAUNCH_PAD);
        this.dropSelf(GCBlocks.GANTRY_TRUSS);
        this.dropSelf(GCBlocks.GANTRY_CRANE_RAIL);
        this.dropSelf(GCBlocks.PLATFORM_UPGRADE_SOCKET);
        this.dropSelf(GCBlocks.HANGAR_TERMINAL);
        this.dropSelf(GCBlocks.VEHICLE_PART_FABRICATOR);
        this.add(GCBlocks.CHASSIS_BENCH, b -> this.createSinglePropConditionTable(b, net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        this.add(GCBlocks.ELECTRIC_MOTOR_BENCH, b -> this.createSinglePropConditionTable(b, net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        this.add(GCBlocks.WHEEL_LOCOMOTION_BENCH, b -> this.createSinglePropConditionTable(b, net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        this.add(GCBlocks.VEHICLE_ACCESSORIES_BENCH, b -> this.createSinglePropConditionTable(b, net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        this.dropSelf(GCBlocks.ASTRO_MINER_BASE);
        this.dropSelf(GCBlocks.SHORT_RANGE_TELEPAD);
        this.dropSelf(GCBlocks.AIR_LOCK_CONTROLLER);
        this.dropSelf(GCBlocks.AIR_LOCK_FRAME);
        this.dropSelf(GCBlocks.CRYOGENIC_CHAMBER);
        this.dropSelf(GCBlocks.CIRCUIT_FABRICATOR);
        this.dropSelf(GCBlocks.COMPRESSOR);
        this.dropSelf(GCBlocks.ELECTRIC_COMPRESSOR);
        this.dropSelf(GCBlocks.COAL_GENERATOR);
        this.dropSelf(GCBlocks.BASIC_SOLAR_PANEL);
        this.dropSelf(GCBlocks.ADVANCED_SOLAR_PANEL);
        this.dropSelf(GCBlocks.GEOTHERMAL_GENERATOR);
        this.dropSelf(GCBlocks.ENERGY_STORAGE_MODULE);
        this.dropSelf(GCBlocks.ELECTRIC_FURNACE);
        this.dropSelf(GCBlocks.ELECTRIC_ARC_FURNACE);
        this.dropSelf(GCBlocks.METALLURGY_CORE);
        this.dropSelf(GCBlocks.CHEMISTRY_CORE);
        this.dropSelf(GCBlocks.MACHINING_CORE);
        this.dropSelf(GCBlocks.PROPULSION_CORE);
        this.dropSelf(GCBlocks.SCIENCE_CORE);
        this.dropSelf(GCBlocks.AEROSPACE_CHASSIS);
        this.dropSelf(GCBlocks.HEAVY_ENGINEERING_BLOCK);
        this.dropSelf(GCBlocks.UNIVERSAL_IO_PORT);
        this.dropSelf(GCBlocks.ENERGY_IO_PORT);
        this.dropSelf(GCBlocks.FLUID_IO_PORT);
        this.dropSelf(GCBlocks.ITEM_IO_PORT);
        this.dropSelf(GCBlocks.REINFORCED_CHAMBER_GLASS);
        this.dropSelf(GCBlocks.REFINERY);
        this.dropSelf(GCBlocks.REGOLITH_THERMAL_DESORBER);
        this.dropSelf(GCBlocks.ISOTOPIC_CENTRIFUGE);
        this.dropSelf(GCBlocks.HELIUM3_FUSION_REACTOR);
        this.dropSelf(GCBlocks.FUSION_CELL_SYNTHESIZER);
        this.dropSelf(GCBlocks.VACUUM_METALLURGIC_INFUSER);
        this.dropSelf(GCBlocks.CHEMICAL_LEACHING_PLANT);
        this.dropSelf(GCBlocks.COMPOSITE_AUTOCLAVE);
        this.dropSelf(GCBlocks.ELECTROLYTIC_SEPARATOR);
        this.dropSelf(GCBlocks.WATER_PURIFIER);
        this.dropSelf(GCBlocks.STATION_WATER_MONITOR);
        this.dropSelf(GCBlocks.WATER_TANK);
        this.dropSelf(GCBlocks.BEAM_RECEIVER);
        this.dropSelf(GCBlocks.BEAM_REFLECTOR);
        this.dropSelf(GCBlocks.ATMOSPHERIC_FRACTIONATOR);
        this.dropSelf(GCBlocks.SABATIER_CHEMICAL_REACTOR);
        this.dropSelf(GCBlocks.FUSION_REACTOR_CASING);
        this.dropSelf(GCBlocks.FUSION_MAGNET_COIL);
        this.dropSelf(GCBlocks.FUSION_PLASMA_GLASS);
        this.dropSelf(GCBlocks.OXYGEN_COLLECTOR);
        this.dropSelf(GCBlocks.OXYGEN_DETECTOR);
        this.dropSelf(GCBlocks.PRESSURE_GAUGE);
        this.dropSelf(GCBlocks.KLAXON_ALARM);
        this.add(GCBlocks.BULKHEAD_DOOR, this::createDoorTable);
        this.dropSelf(GCBlocks.METEOR_DEFLECTOR);
        this.add(GCBlocks.TEMPORARY_SEALANT, noDrop());
        this.dropSelf(GCBlocks.OXYGEN_SEALER);
        this.dropSelf(GCBlocks.GRAVITY_NORMALIZER);
        this.dropSelf(GCBlocks.STATION_CONTROLLER);
        this.dropSelf(GCBlocks.DOCKING_PORT);
        this.dropSelf(GCBlocks.OXYGEN_DECOMPRESSOR);
        this.dropSelf(GCBlocks.OXYGEN_COMPRESSOR);
        this.dropSelf(GCBlocks.GAS_COMPRESSOR);
        this.dropSelf(GCBlocks.OXYGEN_STORAGE_MODULE);
        this.dropSelf(GCBlocks.FUEL_LOADER);
        this.dropSelf(GCBlocks.CARGO_LOADER);
        this.dropSelf(GCBlocks.CARGO_UNLOADER);
        this.dropSelf(GCBlocks.LAUNCH_CONTROLLER);
        this.dropSelf(GCBlocks.LANDING_PAD_TERMINAL);
        this.dropSelf(GCBlocks.VEHICLE_PAD_TERMINAL);
        this.dropSelf(GCBlocks.FOOD_CANNER);

        this.dropSelf(GCBlocks.PLAYER_TRANSPORT_TUBE);
        this.dropSelf(GCBlocks.ROCKET_WORKBENCH);
        this.dropSelf(GCBlocks.AERO_REFURBISHMENT_BENCH);
        this.dropSelf(GCBlocks.RESEARCH_WORKBENCH);
        this.dropSelf(GCBlocks.OBSERVATORY_TELESCOPE);
        this.dropSelf(GCBlocks.GEOLOGICAL_ANALYZER);
        this.dropSelf(GCBlocks.ENVIRONMENTAL_TEST_CHAMBER);
        this.dropSelf(GCBlocks.ZERO_G_RESEARCH_CHAMBER);
        this.dropSelf(GCBlocks.AEROSPACE_RD_TERMINAL);
        this.dropSelf(GCBlocks.RESEARCH_DATA_LINK);
        this.dropSelf(GCBlocks.TELEMETRY_ANALYZER);

        this.add(GCBlocks.AIR_LOCK_SEAL, noDrop());

        this.add(GCBlocks.PARACHEST, createParachestDrop(GCBlocks.PARACHEST));
    }

    private LootTable.Builder createLaunchPadTable(Block block) {
        return LootTable.lootTable().withPool(this.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(block)
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(AbstractLaunchPad.PART, AbstractLaunchPad.Part.NONE))))))
                .withPool(this.applyExplosionCondition(block, LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(9.0F))
                        .add(LootItem.lootTableItem(block)
                                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(AbstractLaunchPad.PART, AbstractLaunchPad.Part.CENTER))))));
    }

    public LootTable.Builder createOreDrop(Block block, Item item, float min, float max) {
        return createSilkTouchDispatchTable(
                block,
                this.applyExplosionDecay(
                        block,
                        LootItem.lootTableItem(item)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)))
                                .apply(ApplyBonusCount.addOreBonusCount(this.registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE)))
                )
        );
    }

    public LootTable.Builder createCrystalClusterDrop(Block block, Item item) {
        return createSilkTouchDispatchTable(
                block,
                (LootItem.lootTableItem(item)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(4.0F)))
                        .apply(ApplyBonusCount.addOreBonusCount(this.registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE)))
                        .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(ItemTags.CLUSTER_MAX_HARVESTABLES)))
                )
                        .otherwise(
                                this.applyExplosionDecay(block, LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F))))
                        )
        );
    }

    private LootTable.Builder createParachestDrop(Block block) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
        for (DyeColor color : DyeColor.values()) {
            pool.add(LootItem.lootTableItem(block)
                    .apply(SetComponentsFunction.setComponent(DataComponents.BASE_COLOR, color))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(ParachestBlock.COLOR, color)
            )));
        }
        return LootTable.lootTable().withPool(this.applyExplosionCondition(block, pool));
    }
}
