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

import dev.galacticraft.api.data.TranslationProvider;
import dev.galacticraft.api.rocket.part.RocketPart;
import dev.galacticraft.mod.api.block.entity.PipeColor;
import dev.galacticraft.mod.content.GCBlockRegistry.DecorationSet;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.GCRocketParts;
import dev.galacticraft.mod.content.GCStats;
import dev.galacticraft.mod.content.entity.damage.GCDamageTypes;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.tag.GCFluidTags;
import dev.galacticraft.mod.tag.GCItemTags;
import dev.galacticraft.mod.world.biome.GCBiomes;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.galacticraft.mod.Constant.Cape;
import static dev.galacticraft.mod.util.Translations.*;

public class GCTranslationProvider extends TranslationProvider {
    public GCTranslationProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void generateTranslations(HolderLookup.@NotNull Provider registries) {
        this.generateBlockTranslations();
        this.generateItemTranslations();
        this.generateItemTagTranslations();
        this.generateFluidTagTranslations();
        this.generateGasTranslations();
        this.generateEntityTranslations();
        this.generateBannerPatternTranslations();
        this.generateCelestialBodyTranslations();
        this.generateBiomeTranslations();
        this.generateChatTranslations();
        this.generateRocketPartTranslations();
        this.generateSmithingTranslations();
        this.generateSubtitleTranslations();
        this.generateTooltipTranslations();
        this.generateConfigTranslations();
        this.generateSpaceRaceTranslations();
        this.generateSolarPanelTranslations();
        this.generateMachineStatusTranslations();
        this.generateCelestialSelectionTranslations();
        this.generateUiTranslations();
        this.generateWailaTranslations();
        this.generateStatsTranslations();
        this.generateAdvancementsTranslations();
        this.generateManualTranslations();

        // Tabs in the creative inventory
        this.add(ItemGroup.BLOCKS, "Galacticraft Blocks");
        this.add(ItemGroup.ITEMS, "Galacticraft Items");
        this.add(ItemGroup.MACHINES, "Galacticraft Machines");
        this.add(ItemGroup.CANNED_FOOD, "Canned Food");

        this.add(RecipeCategory.CIRCUIT_FABRICATOR, "Circuit Fabrication");
        this.add(RecipeCategory.COMPRESSOR, "Compressing");
        this.add(RecipeCategory.ELECTRIC_COMPRESSOR, "Electric Compressing");
        this.add(RecipeCategory.ELECTRIC_FURNACE, "Electric Smelting");
        this.add(RecipeCategory.ELECTRIC_ARC_FURNACE, "Electric Blasting");
        this.add(RecipeCategory.CANNING, "Food Canning");
        this.add(RecipeCategory.ROCKET_WORKBENCH, "Rocket Crafting");
        this.add(RecipeCategory.METALLURGIC_INFUSING, "Metallurgic Infusing");
        this.add(RecipeCategory.CHEMICAL_LEACHING, "Chemical Acid Leaching");
        this.add(RecipeCategory.COMPOSITE_AUTOCLAVE, "Composite Autoclave");
        this.add(RecipeCategory.ELECTROLYTIC, "Electrolytic Separation");
        this.add(RecipeCategory.SABATIER, "Sabatier Synthesis");
        this.add(RecipeCategory.CENTRIFUGE, "Isotopic Centrifugation");
        this.add(RecipeCategory.THERMAL_DESORPTION, "Thermal Desorption");
        this.add(RecipeCategory.FUSION_REACTOR, "Helium-3 Fusion");
        this.add(RecipeCategory.FUSION_CELL_SYNTHESIS, "Fusion Cell Synthesis");
        this.add(RecipeCategory.GAS_PRESSURIZATION, "Gas Pressurization");
        this.add(RecipeCategory.REFINING, "Fuel Refining");
        this.add(RecipeCategory.WATER_PURIFICATION, "Water Purification");
        this.add(RecipeCategory.ATMOSPHERIC_FRACTIONATION, "Atmospheric Fractionation");
        this.add(RecipeCategory.PART_ASSEMBLER, "Part Assembly");
        this.add(RecipeCategory.TELEMETRY_ANALYSIS, "Telemetry Analysis");
        this.add(RecipeCategory.VEHICLE_FABRICATOR, "Vehicle Fabrication");
        this.add(RecipeCategory.AERO_REFURBISHMENT, "Aero Refurbishment");
        this.add(RecipeCategory.ZERO_G_RESEARCH, "Zero-G Synthesis");
        this.add(RecipeCategory.ELECTRIC_ARC_FURNACE_BONUS_CHANCE, "%s%% Chance");

        // Part Assembler UI
        this.add("ui.galacticraft.part_assembler.title", "AEROSPACE ASSEMBLER");
        this.add("ui.galacticraft.part_assembler.title_category", "ASSEMBLER // %s");
        this.add("ui.galacticraft.part_assembler.category.command", "CAPSULE");
        this.add("ui.galacticraft.part_assembler.category.engine", "ENGINE");
        this.add("ui.galacticraft.part_assembler.category.tank", "TANK");
        this.add("ui.galacticraft.part_assembler.category.adapter", "ADAPTER");
        this.add("ui.galacticraft.part_assembler.category.payload", "PAYLOAD");
        this.add("ui.galacticraft.part_assembler.category.utility", "UTILITY");
        this.add("ui.galacticraft.part_assembler.reset_camera", "Reset 3D Camera");
        this.add("ui.galacticraft.part_assembler.pause_anim", "Pause 3D Animation");
        this.add("ui.galacticraft.part_assembler.test_anim", "Preview 3D Animation");
        this.add("ui.galacticraft.part_assembler.no_anim", "No animation on part");
        this.add("ui.galacticraft.part_assembler.livery_prefix", "Livery: ");
        this.add("ui.galacticraft.part_assembler.variant_single", "%s variant");
        this.add("ui.galacticraft.part_assembler.variants_plural", "%s parametric variants");
        this.add("ui.galacticraft.part_assembler.base_qty", "Base quantity: ");
        this.add("ui.galacticraft.part_assembler.accepted_materials", "%s accepted materials (see Compendium)");
        this.add("ui.galacticraft.part_assembler.parts_header", "PARTS: %s");
        this.add("ui.galacticraft.part_assembler.incompatible_material", "Incompatible material!");
        this.add("ui.galacticraft.part_assembler.ready_count", "\u2713 READY (%s/%s)");
        this.add("ui.galacticraft.part_assembler.slots_ready", "Slots: %s/%s ready");
        this.add("ui.galacticraft.part_assembler.no_3d_model", "No 3D Model");
        this.add("ui.galacticraft.part_assembler.assembling_pct", "ASSEMBLING %s%%");
        this.add("ui.galacticraft.part_assembler.drag_scroll", "Drag/Scroll");
        this.add("ui.galacticraft.part_assembler.diam", "Diam:");
        this.add("ui.galacticraft.part_assembler.top", "Top:");
        this.add("ui.galacticraft.part_assembler.height", "Height:");
        this.add("ui.galacticraft.part_assembler.fixed_dims", "Fixed Dimensions");
        this.add("ui.galacticraft.part_assembler.walkable_interior", "Walkable Interior");
        this.add("ui.galacticraft.part_assembler.radial_mount", "Radial Mount");
        this.add("ui.galacticraft.part_assembler.telemetry_live", "Live Material Telemetry Preview");
        this.add("ui.galacticraft.part_assembler.telemetry_base", "Baseline Part Telemetry");
        this.add("ui.galacticraft.part_assembler.active_traits", "Active Engineering Traits:");
        this.add("ui.galacticraft.part_assembler.place_materials_hint", "Place materials in the grid to preview stats");
        this.add("ui.galacticraft.part_assembler.slot_schematic", "PLAN");
        this.add("ui.galacticraft.part_assembler.slot_part", "PART");
        this.add("ui.galacticraft.part_assembler.slot_scrap", "SCRAP");
        this.add("ui.galacticraft.part_assembler.inventory", "INVENTORY");
        this.add("ui.galacticraft.part_assembler.insert_schematic", "Insert a BLUEPRINT \u2192");
        this.add("ui.galacticraft.part_assembler.or_recipe_3x3", "or 3x3 recipe");

        // Aerospace V4 Recipe Viewer Telemetry
        this.add("ui.galacticraft.recipe.solid_fuel", "Solid Fuel");
        this.add("ui.galacticraft.recipe.time_energy", "%ss | %s GJ/t");
        this.add("ui.galacticraft.recipe.time_fuel", "%ss | Solid Fuel");
        this.add("ui.galacticraft.recipe.time_xp_energy", "%ss | %s XP | %s GJ/t");
        this.add("ui.galacticraft.recipe.time_xp_bonus", "%ss | %s XP | +%s%% Bonus");
        this.add("ui.galacticraft.recipe.canning_footer", "Seals food into pressurized cans");
        this.add("ui.galacticraft.recipe.rocket_footer", "Tiered Modular Rocket Assembly");
        this.add("ui.galacticraft.recipe.fusion_footer", "%s GJ/t | 3x3x3 Torus | %s MK");
        this.add("ui.galacticraft.recipe.centrifuge_gas_footer", "40k RPM | 20mB He-3 + 30mB He-4");
        this.add("ui.galacticraft.recipe.gas_rcs_n2", "Gas Compressor | N2 100%% Isp");
        this.add("ui.galacticraft.recipe.gas_n2_tank", "Gas Compressor | 224 bar N2");
        this.add("ui.galacticraft.recipe.gas_rcs_o2", "Gas / O2 Compressor | O2 70%% Isp");
        this.add("ui.galacticraft.recipe.refinery_footer", "1000mB Oil -> 1000mB Fuel | 60 GJ/t");
        this.add("ui.galacticraft.recipe.water_ice_footer", "%smB H2O | %s GJ/t | Filter: %s");
        this.add("ui.galacticraft.recipe.water_acid_footer", "1000mB Acid -> 500mB H2O | 60 GJ/t");
        this.add("ui.galacticraft.recipe.atmo_footer", "%s | %s atm | 100 GJ/t");
        this.add("ui.galacticraft.recipe.part_assembler_footer", "%ss | Aerospace CAD Blueprint");
        this.add("ui.galacticraft.recipe.telemetry_footer", "+%s SP | +%s Domain | %ss");
        this.add("ui.galacticraft.recipe.vehicle_footer", "%s | Aerospace Vehicle Bench");
        this.add("ui.galacticraft.recipe.refurb_footer", "%s | 100%% Integrity | 50 GJ/t");
        this.add("ui.galacticraft.recipe.zerog_footer", "<= 0.01g | +%s SP | 110 GJ/t");
        this.add("ui.galacticraft.recipe.filter_required", "Required");
        this.add("ui.galacticraft.recipe.filter_optional", "Optional");
        this.add("ui.galacticraft.recipe.cad_spec", "CAD SPEC");
        this.add("ui.galacticraft.recipe.cad_bench", "BENCH");
        this.add("ui.galacticraft.recipe.cad_materials", "PARTS: %s");
        this.add("ui.galacticraft.recipe.cad_time", "TIME: %ss");
        this.add("ui.galacticraft.recipe.coating.lead", "Lead Radiation & Acid Shield");
        this.add("ui.galacticraft.recipe.coating.tps", "Ablative Thermal Protection");
        this.add("ui.galacticraft.recipe.coating.sofi", "SOFI Cryogenic Insulation");
        this.add("ui.galacticraft.recipe.coating.lonsdaleite", "Lonsdaleite Hyperbaric Armor");
        this.add("ui.galacticraft.recipe.coating.niobium", "C-103 High-Temp Alloy Coat");
    }

    protected void generateBlockTranslations() {
        // TORCHES
        this.block(GCBlocks.GLOWSTONE_TORCH, "Glowstone Torch");
        this.block(GCBlocks.GLOWSTONE_WALL_TORCH, "Glowstone Torch");
        this.block(GCBlocks.UNLIT_TORCH, "Unlit Torch");
        this.block(GCBlocks.UNLIT_WALL_TORCH, "Unlit Torch");
        this.block(GCBlocks.UNLIT_SOUL_TORCH, "Unlit Soul Torch");
        this.block(GCBlocks.UNLIT_SOUL_WALL_TORCH, "Unlit Soul Torch");

        // LANTERNS
        this.block(GCBlocks.GLOWSTONE_LANTERN, "Glowstone Lantern");
        this.block(GCBlocks.UNLIT_LANTERN, "Unlit Lantern");
        this.block(GCBlocks.UNLIT_SOUL_LANTERN, "Unlit Soul Lantern");

        // FLUIDS
        this.block(GCBlocks.CRUDE_OIL, "Crude Oil");
        this.block(GCBlocks.FUEL, "Fuel");
        this.block(GCBlocks.SULFURIC_ACID, "Sulfuric Acid");
        this.block(GCBlocks.LIQUID_OXYGEN, "Liquid Oxygen");
        this.block(GCBlocks.LIQUID_HYDROGEN, "Liquid Hydrogen");
        this.block(GCBlocks.LIQUID_METHANE, "Liquid Methane");
        this.block(GCBlocks.MONOPROPELLANT, "Monopropellant (Hydrazine)");
        this.block(GCBlocks.LIQUID_XENON, "Liquid Xenon");
        this.block(GCBlocks.PROPELLANT_GAS, "Propellant Vapor");

        // DECORATION BLOCKS
        this.decorationSet(GCBlocks.ALUMINUM_DECORATION, "Aluminum Decoration");
        this.decorationSet(GCBlocks.BRONZE_DECORATION, "Bronze Decoration");
        this.decorationSet(GCBlocks.COPPER_DECORATION, "Copper Decoration");
        this.decorationSet(GCBlocks.IRON_DECORATION, "Iron Decoration");
        this.decorationSet(GCBlocks.METEORIC_IRON_DECORATION, "Meteoric Iron Decoration");
        this.decorationSet(GCBlocks.STEEL_DECORATION, "Steel Decoration");
        this.decorationSet(GCBlocks.TIN_DECORATION, "Tin Decoration");
        this.decorationSet(GCBlocks.TITANIUM_DECORATION, "Titanium Decoration");
        this.decorationSet(GCBlocks.DARK_DECORATION, "Dark Decoration");

        // MOON NATURAL
        this.block(GCBlocks.MOON_TURF, "Moon Turf");
        this.block(GCBlocks.MOON_DIRT, "Moon Dirt");
        this.block(GCBlocks.MOON_DIRT_PATH, "Moon Dirt Path");

        this.block(GCBlocks.MOON_SURFACE_ROCK, "Moon Surface Rock");
        this.block(GCBlocks.MOON_SURFACE_ROCK_SLAB, "Moon Surface Rock Slab");
        this.block(GCBlocks.MOON_SURFACE_ROCK_STAIRS, "Moon Surface Rock Stairs");
        this.block(GCBlocks.MOON_SURFACE_ROCK_WALL, "Moon Surface Rock Wall");

        this.block(GCBlocks.MOON_ROCK, "Moon Rock");
        this.block(GCBlocks.MOON_ROCK_SLAB, "Moon Rock Slab");
        this.block(GCBlocks.MOON_ROCK_STAIRS, "Moon Rock Stairs");
        this.block(GCBlocks.MOON_ROCK_WALL, "Moon Rock Wall");

        this.block(GCBlocks.MOON_ROCK_BRICK, "Moon Rock Brick");
        this.block(GCBlocks.MOON_ROCK_BRICK_SLAB, "Moon Rock Brick Slab");
        this.block(GCBlocks.MOON_ROCK_BRICK_STAIRS, "Moon Rock Brick Stairs");
        this.block(GCBlocks.MOON_ROCK_BRICK_WALL, "Moon Rock Brick Wall");

        this.block(GCBlocks.CRACKED_MOON_ROCK_BRICK, "Cracked Moon Rock Brick");
        this.block(GCBlocks.CRACKED_MOON_ROCK_BRICK_SLAB, "Cracked Moon Rock Brick Slab");
        this.block(GCBlocks.CRACKED_MOON_ROCK_BRICK_STAIRS, "Cracked Moon Rock Brick Stairs");
        this.block(GCBlocks.CRACKED_MOON_ROCK_BRICK_WALL, "Cracked Moon Rock Brick Wall");

        this.block(GCBlocks.POLISHED_MOON_ROCK, "Polished Moon Rock");
        this.block(GCBlocks.POLISHED_MOON_ROCK_SLAB, "Polished Moon Rock Slab");
        this.block(GCBlocks.POLISHED_MOON_ROCK_STAIRS, "Polished Moon Rock Stairs");
        this.block(GCBlocks.POLISHED_MOON_ROCK_WALL, "Polished Moon Rock Wall");

        this.block(GCBlocks.CHISELED_MOON_ROCK_BRICK, "Chiseled Moon Rock Brick");
        this.block(GCBlocks.MOON_ROCK_PILLAR, "Moon Rock Pillar");

        this.block(GCBlocks.COBBLED_MOON_ROCK, "Cobbled Moon Rock");
        this.block(GCBlocks.COBBLED_MOON_ROCK_SLAB, "Cobbled Moon Rock Slab");
        this.block(GCBlocks.COBBLED_MOON_ROCK_STAIRS, "Cobbled Moon Rock Stairs");
        this.block(GCBlocks.COBBLED_MOON_ROCK_WALL, "Cobbled Moon Rock Wall");

        this.block(GCBlocks.LUNASLATE, "Lunaslate");
        this.block(GCBlocks.LUNASLATE_SLAB, "Lunaslate Slab");
        this.block(GCBlocks.LUNASLATE_STAIRS, "Lunaslate Stairs");
        this.block(GCBlocks.LUNASLATE_WALL, "Lunaslate Wall");

        this.block(GCBlocks.COBBLED_LUNASLATE, "Cobbled Lunaslate");
        this.block(GCBlocks.COBBLED_LUNASLATE_SLAB, "Cobbled Lunaslate Slab");
        this.block(GCBlocks.COBBLED_LUNASLATE_STAIRS, "Cobbled Lunaslate Stairs");
        this.block(GCBlocks.COBBLED_LUNASLATE_WALL, "Cobbled Lunaslate Wall");

        this.block(GCBlocks.MOON_BASALT, "Moon Basalt");
        this.block(GCBlocks.MOON_BASALT_SLAB, "Moon Basalt Slab");
        this.block(GCBlocks.MOON_BASALT_STAIRS, "Moon Basalt Stairs");
        this.block(GCBlocks.MOON_BASALT_WALL, "Moon Basalt Wall");

        this.block(GCBlocks.MOON_BASALT_BRICK, "Moon Basalt Brick");
        this.block(GCBlocks.MOON_BASALT_BRICK_SLAB, "Moon Basalt Brick Slab");
        this.block(GCBlocks.MOON_BASALT_BRICK_STAIRS, "Moon Basalt Brick Stairs");
        this.block(GCBlocks.MOON_BASALT_BRICK_WALL, "Moon Basalt Brick Wall");

        this.block(GCBlocks.CRACKED_MOON_BASALT_BRICK, "Cracked Moon Basalt Brick");
        this.block(GCBlocks.CRACKED_MOON_BASALT_BRICK_SLAB, "Cracked Moon Basalt Brick Slab");
        this.block(GCBlocks.CRACKED_MOON_BASALT_BRICK_STAIRS, "Cracked Moon Basalt Brick Stairs");
        this.block(GCBlocks.CRACKED_MOON_BASALT_BRICK_WALL, "Cracked Moon Basalt Brick Wall");

        // MOON PLANTS

        this.block(GCBlocks.MOON_WEED, "Moon Weed");
        this.block(GCBlocks.MOON_SHRUBS, "Moon Shrubs");
        this.block(GCBlocks.MOON_MOSS, "Moon Moss");
        this.block(GCBlocks.MOON_TANGLE, "Moon Tangle");

        this.block(GCBlocks.FALLEN_METEOR, "Fallen Meteor");

        // MARS NATURAL
        this.block(GCBlocks.MARS_SURFACE_ROCK, "Mars Surface Rock");
        this.block(GCBlocks.MARS_SUB_SURFACE_ROCK, "Mars Sub-Surface Rock");

        this.block(GCBlocks.MARS_STONE, "Mars Stone");
        this.block(GCBlocks.MARS_STONE_SLAB, "Mars Stone Slab");
        this.block(GCBlocks.MARS_STONE_STAIRS, "Mars Stone Stairs");
        this.block(GCBlocks.MARS_STONE_WALL, "Mars Stone Wall");

        this.block(GCBlocks.MARS_COBBLESTONE, "Mars Cobblestone");
        this.block(GCBlocks.MARS_COBBLESTONE_SLAB, "Mars Cobblestone Slab");
        this.block(GCBlocks.MARS_COBBLESTONE_STAIRS, "Mars Cobblestone Stairs");
        this.block(GCBlocks.MARS_COBBLESTONE_WALL, "Mars Cobblestone Wall");
        this.block(GCBlocks.MARS_BASALT, "Mars Basalt");
        this.block(GCBlocks.MARS_SILTSTONE, "Mars Siltstone");
        this.block(GCBlocks.MARS_BRECCIA, "Mars Breccia");
        this.block(GCBlocks.MARS_BASALTIC_SAND, "Mars Basaltic Sand");
        this.block(GCBlocks.MARS_FROST_REGOLITH, "Mars Frost Regolith");
        this.block(GCBlocks.MARS_DEEP_STONE, "Mars Deep Stone");

        // ASTEROID NATURAL
        this.block(GCBlocks.ASTEROID_ROCK, "Asteroid Rock");
        this.block(GCBlocks.ASTEROID_ROCK_1, "Asteroid Rock");
        this.block(GCBlocks.ASTEROID_ROCK_2, "Asteroid Rock");

        // VENUS NATURAL
        this.block(GCBlocks.SOFT_VENUS_ROCK, "Soft Venus Rock");
        this.block(GCBlocks.HARD_VENUS_ROCK, "Hard Venus Rock");
        this.block(GCBlocks.SCORCHED_VENUS_ROCK, "Scorched Venus Rock");
        this.block(GCBlocks.VOLCANIC_ROCK, "Volcanic Rock");
        this.block(GCBlocks.PUMICE, "Pumice");
        this.block(GCBlocks.VAPOR_SPOUT, "Vapor Spout");
        this.block(GCBlocks.CRASHED_PROBE, "Crashed Probe");

        // GAS & ICE GIANT HYPERBARIC CORE FORMATIONS & EXOTIC ORES
        this.block(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK, "Jupiter Metallic Hydrogen Rock");
        this.block(GCBlocks.JUPITER_CORE_BRECCIA, "Jupiter Core Breccia");
        this.block(GCBlocks.JUPITER_PALLADIUM_ORE, "Jupiter Palladium Ore");

        // INNER & JOVIAN MOONS NATURAL & ORES
        this.block(GCBlocks.PHOBOS_REGOLITH, "Phobos Regolith");
        this.block(GCBlocks.PHOBOS_ROCK, "Phobos Rock");
        this.block(GCBlocks.PHOBOS_BRECCIA, "Phobos Shock Breccia");
        this.block(GCBlocks.PHOBOS_SLATE, "Phobos Slate");
        this.block(GCBlocks.PHOBOS_GRAPHITE_ORE, "Phobos Graphite Ore");
        this.block(GCBlocks.PHOBOS_IRON_ORE, "Phobos Iron Ore");

        this.block(GCBlocks.DEIMOS_REGOLITH, "Deimos Regolith");
        this.block(GCBlocks.DEIMOS_ROCK, "Deimos Rock");
        this.block(GCBlocks.DEIMOS_SLATE, "Deimos Slate");
        this.block(GCBlocks.DEIMOS_SILICON_ORE, "Deimos Silicon Ore");
        this.block(GCBlocks.DEIMOS_ALUMINUM_ORE, "Deimos Aluminum Ore");
        this.block(GCBlocks.DEIMOS_IRON_ORE, "Deimos Iron Ore");

        this.block(GCBlocks.IO_SULFUR_CRUST, "Io Sulfur Crust");
        this.block(GCBlocks.IO_VOLCANIC_ROCK, "Io Volcanic Rock");
        this.block(GCBlocks.IO_SILICATE_BASALT, "Io Silicate Basalt");
        this.block(GCBlocks.IO_MAGMA_CRUST, "Io Magma Crust");
        this.block(GCBlocks.IO_PALLADIUM_ORE, "Io Palladium Ore");
        this.block(GCBlocks.IO_SULFUR_ORE, "Io Sulfur Ore");
        this.block(GCBlocks.IO_TITANIUM_ORE, "Io Titanium Ore");

        this.block(GCBlocks.EUROPA_ICE_CRUST, "Europa Ice Crust");
        this.block(GCBlocks.EUROPA_LINEAE_ICE, "Europa Lineae Ice");
        this.block(GCBlocks.EUROPA_SEABED_ROCK, "Europa Seabed Rock");
        this.block(GCBlocks.EUROPA_NIOBIUM_ORE, "Europa Niobium Ore");
        this.block(GCBlocks.EUROPA_IRON_ORE, "Europa Iron Ore");

        this.block(GCBlocks.GANYMEDE_SULCI_ROCK, "Ganymede Sulci Rock");
        this.block(GCBlocks.GANYMEDE_REGIO_ROCK, "Ganymede Regio Rock");
        this.block(GCBlocks.GANYMEDE_SLATE, "Ganymede Slate");
        this.block(GCBlocks.GANYMEDE_NIOBIUM_ORE, "Ganymede Niobium Ore");
        this.block(GCBlocks.GANYMEDE_TITANIUM_ORE, "Ganymede Titanium Ore");
        this.block(GCBlocks.GANYMEDE_PALLADIUM_ORE, "Ganymede Palladium Ore");

        this.block(GCBlocks.CALLISTO_CRUST, "Callisto Crust");
        this.block(GCBlocks.CALLISTO_ROCK, "Callisto Rock");
        this.block(GCBlocks.CALLISTO_VALHALLA_BRECCIA, "Callisto Valhalla Breccia");
        this.block(GCBlocks.CALLISTO_IRON_ORE, "Callisto Iron Ore");
        this.block(GCBlocks.CALLISTO_ALUMINUM_ORE, "Callisto Aluminum Ore");
        this.block(GCBlocks.CALLISTO_NIOBIUM_ORE, "Callisto Niobium Ore");

        this.block(GCBlocks.SATURN_HELIUM_MANTLE_ROCK, "Saturn Helium Mantle Rock");
        this.block(GCBlocks.SATURN_MAGNESIUM_ORE, "Saturn Magnesium Ore");

        this.block(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK, "Uranus Superionic Mantle Rock");
        this.block(GCBlocks.URANUS_DIAMOND_BEARING_ROCK, "Uranus Diamond-Bearing Rock");
        this.block(GCBlocks.URANUS_URANIUM_ORE, "Uranus Uranium Ore");

        this.block(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK, "Neptune Abyssal Mantle Rock");

        // PHASE 4 OUTER MOONS
        this.block(GCBlocks.TITAN_THOLIN_SAND, "Titan Tholin Sand");
        this.block(GCBlocks.TITAN_HYDROCARBON_CRUST, "Titan Hydrocarbon Crust");
        this.block(GCBlocks.TITAN_WATER_ICE_ROCK, "Titan Water-Ice Rock");
        this.block(GCBlocks.TITAN_MAGNESIUM_ORE, "Titan Magnesium Ore");
        this.block(GCBlocks.TITAN_IRON_ORE, "Titan Iron Ore");
        this.block(GCBlocks.TITAN_SILICON_ORE, "Titan Silicon Ore");

        this.block(GCBlocks.ENCELADUS_ICE_CRUST, "Enceladus Ice Crust");
        this.block(GCBlocks.ENCELADUS_TIGER_STRIPE_ICE, "Enceladus Tiger Stripe Ice");
        this.block(GCBlocks.ENCELADUS_SEABED_ROCK, "Enceladus Seabed Rock");
        this.block(GCBlocks.ENCELADUS_MAGNESIUM_ORE, "Enceladus Magnesium Ore");
        this.block(GCBlocks.ENCELADUS_NIOBIUM_ORE, "Enceladus Niobium Ore");

        this.block(GCBlocks.TITANIA_ICE_SILICATE, "Titania Ice-Silicate Rock");
        this.block(GCBlocks.TITANIA_FROST_CRUST, "Titania Frost Crust");
        this.block(GCBlocks.TITANIA_CHASM_SLATE, "Titania Chasm Slate");
        this.block(GCBlocks.TITANIA_URANIUM_ORE, "Titania Uranium Ore");
        this.block(GCBlocks.TITANIA_LONSDALEITE_ORE, "Titania Lonsdaleite Ore");
        this.block(GCBlocks.TITANIA_TITANIUM_ORE, "Titania Titanium Ore");

        this.block(GCBlocks.OBERON_DARK_ROCK, "Oberon Dark Rock");
        this.block(GCBlocks.OBERON_REDDISH_REGOLITH, "Oberon Reddish Regolith");
        this.block(GCBlocks.OBERON_IMPACT_BRECCIA, "Oberon Impact Breccia");
        this.block(GCBlocks.OBERON_URANIUM_ORE, "Oberon Uranium Ore");
        this.block(GCBlocks.OBERON_NIOBIUM_ORE, "Oberon Niobium Ore");

        this.block(GCBlocks.TRITON_NITROGEN_ICE, "Triton Nitrogen Ice");
        this.block(GCBlocks.TRITON_CANTALOUPE_CRUST, "Triton Cantaloupe Crust");
        this.block(GCBlocks.TRITON_CRYO_BASALT, "Triton Cryo-Basalt");
        this.block(GCBlocks.TRITON_SUPERIONIC_ORE, "Triton Superionic Ore");
        this.block(GCBlocks.TRITON_XENON_CLATHRATE_ORE, "Triton Xenon Clathrate Ore");

        // MISC DECOR
        this.block(GCBlocks.WALKWAY, "Walkway");
        this.block(GCBlocks.FLUID_PIPE_WALKWAY, "Fluid Pipe Walkway");
        this.block(GCBlocks.WIRE_WALKWAY, "Wire Walkway");
        this.block(GCBlocks.HEAVY_WIRE_WALKWAY, "Heavy Wire Walkway");
        this.block(GCBlocks.TIN_LADDER, "Tin Ladder");
        this.block(GCBlocks.IRON_GRATING, "Iron Grating");
        this.block(GCBlocks.METEORIC_IRON_DOOR, "Meteoric Iron Door");

        // SPECIAL
        this.block(GCBlocks.ALUMINUM_WIRE, "Aluminum Wire");
        this.block(GCBlocks.HEAVY_ALUMINUM_WIRE, "Heavy Aluminum Wire");
        this.block(GCBlocks.SEALABLE_ALUMINUM_WIRE, "Sealable Aluminum Wire");
        this.block(GCBlocks.HEAVY_SEALABLE_ALUMINUM_WIRE, "Heavy Sealable Aluminum Wire");
        for (Map.Entry<PipeColor, Block> entry : GCBlocks.SEALABLE_FLUID_PIPES.entrySet()) {
            PipeColor color = entry.getKey();
            this.block(entry.getValue(), color == PipeColor.CLEAR ? "Sealable Fluid Pipe" : TranslationProvider.normalizeName(color.getName()) + " Sealable Fluid Pipe");
        }
        this.block(GCBlocks.GLASS_FLUID_PIPE, "Glass Fluid Pipe");
        this.block(GCBlocks.ROCKET_LAUNCH_PAD, "Rocket Launch Pad");
        this.block(GCBlocks.REINFORCED_LAUNCH_PAD, "Reinforced Launch Pad");
        this.block(GCBlocks.GANTRY_TRUSS, "Gantry Truss");
        this.block(GCBlocks.GANTRY_CRANE_RAIL, "Gantry Crane Rail");
        this.block(GCBlocks.PLATFORM_UPGRADE_SOCKET, "Platform Upgrade Socket");
        this.block(GCBlocks.HANGAR_TERMINAL, "Hangar Terminal");
        this.block(GCBlocks.VEHICLE_PART_FABRICATOR, "Universal Vehicle Fabricator");
        this.block(GCBlocks.CHASSIS_BENCH, "Chassis Assembly Bench");
        this.block(GCBlocks.ELECTRIC_MOTOR_BENCH, "Electric Propulsion Bench");
        this.block(GCBlocks.WHEEL_LOCOMOTION_BENCH, "Wheel & Suspension Bench");
        this.block(GCBlocks.VEHICLE_ACCESSORIES_BENCH, "Avionics & Accessories Bench");
        this.block(GCBlocks.ASTRO_MINER_BASE, "Astro Miner Docking Base");
        this.block(GCBlocks.ASTRO_MINER_BASE_PART, "Astro Miner Docking Base");
        this.add("ui.galacticraft.astro_miner_base.deploy", "Deploy");
        this.add("ui.galacticraft.astro_miner_base.pause", "Pause");
        this.add("ui.galacticraft.astro_miner_base.recall", "Recall");
        this.add("ui.galacticraft.astro_miner_base.unlinked", "Right-Click w/ Miner Crate");
        this.add("message.galacticraft.astro_miner_base.incomplete_miner", "Astro Miner is missing required parts or AI Core!");
        this.add("message.galacticraft.astro_miner_base.already_linked", "This Docking Base already has a linked Astro Miner.");
        this.add("message.galacticraft.astro_miner_base.linked_success", "Astro Miner linked to Docking Base! Open console to deploy.");
        this.add("vehicle.galacticraft.chassis.astro_miner", "Autonomous Astro Miner Chassis");
        this.add("vehicle.galacticraft.role.asteroid_miner", "Asteroid Miner (0g)");
        this.add("message.galacticraft.asteroids.zero_g_arrival", "Zero-G Asteroid Belt arrival — Shift to EVA, Space to depart.");
        this.add("gui.galacticraft.vehicle_bench.category.chassis", "CHASSIS");
        this.add("gui.galacticraft.vehicle_bench.category.powerplant", "ELECTRIC");
        this.add("gui.galacticraft.vehicle_bench.category.locomotion", "WHEELS");
        this.add("gui.galacticraft.vehicle_bench.category.accessories", "AVIONICS");
        this.add("gui.galacticraft.vehicle_bench.category.universal", "ALL");
        this.add("message.galacticraft.vehicle.aim_at_part", "Aim directly at an installed part to remove it");
        this.add("message.galacticraft.vehicle.missing_gauge_item", "Missing instrument in inventory: %s");
        this.add("key.categories.galacticraft", "Galacticraft");
        this.add("key.galacticraft.cycle_rocket_symmetry", "Cycle Rocket Radial Symmetry (Shift+Key)");
        this.add("key.galacticraft.rocket_les_abort", "Rocket LES Emergency Abort");
        this.add("key.galacticraft.rocket_landing_gear", "Toggle Rocket Landing Gear");
        this.add("key.galacticraft.rocket_engine_cutoff", "Rocket Engine Cutoff (MECO)");
        this.add("key.galacticraft.rocket_deploy_payload", "Deploy Rocket Payload / Satellite (Vacuum)");
        this.add("ui.galacticraft.rocket_cargo.deploy_payload", "Deploy Payload");
        this.add("message.galacticraft.payload.vacuum_only", "Payload deployment requires vacuum or orbital conditions (< 0.05 atm).");
        this.add("message.galacticraft.payload.satellite_deployed", "Orbital payload deployed (%s modules) into 0g!");
        this.add("message.galacticraft.payload.vehicle_deployed", "Vehicle deployed into vacuum: %s");
        this.add("message.galacticraft.payload.astro_miner_outpost_deployed", "Orbital Mining Depot built at (%s, %s, %s) — Astro Miner linked & launched!");
        this.add("message.galacticraft.payload.cargo_released", "Released %sx %s into zero-g space.");
        this.add("message.galacticraft.payload.none", "No deployable cargo or satellite found on this rocket.");
        this.add("message.galacticraft.payload.orbit_status", "Deployed Orbital Satellite (%s modules) — Shift+Right-Click to recover.");
        this.add("message.galacticraft.payload.recovered", "Orbital payload recovered to inventory.");
        this.add("key.galacticraft.vehicle_panel", "Vehicle Cockpit Panel");
        this.add("key.galacticraft.aircraft_throttle_up", "Aircraft Throttle Up");
        this.add("key.galacticraft.aircraft_throttle_down", "Aircraft Throttle Down");
        this.add("key.galacticraft.aircraft_throttle_cutoff", "Aircraft Throttle Cutoff (0%)");
        this.add("key.galacticraft.transporter_dock", "Rocket Transporter Dock / Erect");
        this.add("key.galacticraft.transporter_tilt", "Rocket Transporter: Raise / Lower Boom");
        this.add("key.galacticraft.vehicle_ignition", "Toggle Vehicle Ignition");
        this.add("key.galacticraft.vehicle_brake", "Toggle Vehicle Parking Brake");
        this.add("key.galacticraft.vehicle_headlights", "Toggle Vehicle Headlights");
        this.add("key.galacticraft.vehicle_zoom_in", "Vehicle Camera Zoom In");
        this.add("key.galacticraft.vehicle_zoom_out", "Vehicle Camera Zoom Out");
        this.item(GCItems.VEHICLE_CRATE, "Vehicle Shipping Crate");
        this.item(GCItems.VEHICLE_WRENCH, "Vehicle Assembly Wrench");
        this.item(GCItems.DRONE_REMOTE_CONTROLLER, "Drone Remote Flight Controller");
        this.item(GCItems.SCOUT_ROVER_CHASSIS, "Apollo LRV / LTV Chassis (Small)");
        this.item(GCItems.UTILITY_BUGGY_CHASSIS, "NASA SEV Pressurized Cruiser Chassis (Medium)");
        this.item(GCItems.HEAVY_HAULER_CHASSIS, "NASA Mars 6x6 Habitat Chassis (Large)");
        this.item(GCItems.ROCKET_TRANSPORTER_CHASSIS, "Rocket Transporter-Erector Chassis (Large)");
        this.item(GCItems.MICRO_DRONE_CHASSIS, "Ingenuity Micro-Drone Quadcopter Chassis (Small)");
        this.item(GCItems.LIGHT_HELICOPTER_CHASSIS, "NASA Atmospheric Scout Helicopter Chassis (Medium)");
        this.item(GCItems.HEAVY_VTOL_CHASSIS, "Dragonfly Heavy Cargo VTOL Chassis (Large)");
        this.item(GCItems.LIGHT_AIRPLANE_CHASSIS, "NASA Electric Bush Plane Chassis (Medium)");
        this.item(GCItems.CARGO_AIRPLANE_CHASSIS, "NASA Planetary Electric Cargo Plane Chassis (Large)");
        this.item(GCItems.ASTRO_MINER_CHASSIS, "Autonomous Astro Miner Chassis (Medium)");
        this.item(GCItems.ION_THRUSTER_POD, "0g Ion Thruster Pod");
        this.item(GCItems.MINING_LASER_MK1, "Asteroid Mining Laser Mk1");
        this.item(GCItems.PLASMA_MINING_LASER, "Plasma Asteroid Mining Laser");
        this.item(GCItems.ORE_HOPPER_BAY, "Vacuum Ore Hopper Bay");
        this.item(GCItems.STANDARD_WHEEL_SET, "Lunar Mesh Wheel");
        this.item(GCItems.HEAVY_TRACKS, "Heavy Planetary Track Pod");
        this.item(GCItems.ROCKER_BOGIE_6X6, "Heavy Mars Bogie Wheel");
        this.item(GCItems.COAXIAL_MARS_ROTOR, "High-RPM Coaxial Mars Rotor");
        this.item(GCItems.HEAVY_LIFT_ROTOR, "Heavy Atmospheric Lift Rotor");
        this.item(GCItems.VTOL_THRUSTER, "Electric Vacuum VTOL Thruster");
        this.item(GCItems.STANDARD_AIRPLANE_WING, "Composite Airfoil Wing");
        this.item(GCItems.HIGH_ASPECT_MARS_WING, "High-Aspect Ultralight Mars Wing");
        this.item(GCItems.HEAVY_CARGO_WING, "Reinforced Heavy Cargo Wing");
        this.item(GCItems.ELECTRIC_PROPELLER, "Brushless Electric Propeller");
        this.item(GCItems.HIGH_SPEED_DUCTED_FAN, "Electric Ducted Prop-Fan");
        this.item(GCItems.RETRACTABLE_LANDING_GEAR, "Retractable Oleopneumatic Landing Gear");
        this.item(GCItems.BATTERY_BANK, "Vehicle Battery Bank");
        this.item(GCItems.SOLAR_ARRAY_MODULE, "Solar Array Module");
        this.item(GCItems.RTG_CORE_MODULE, "RTG Nuclear Core");
        this.item(GCItems.LOX_FUEL_ENGINE, "High-Output Electric Traction Motor");
        this.add("gui.galacticraft.vehicle_panel.title", "Vehicle Control & Instrument Panel");
        this.add("gui.galacticraft.vehicle_ai.title", "AI Core Autonomous Mission Console");
        this.add("message.galacticraft.vehicle.ai.stuck_aborted", "Autonomous vehicle stuck after 3 recovery attempts — mission paused");
        this.add("message.galacticraft.vehicle.ai.taxi_arrived", "Autonomous Taxi arrived at Station #%s");
        this.item(GCItems.PILOT_COCKPIT_SEAT, "Pilot Cockpit Seat");
        this.item(GCItems.PASSENGER_SEAT, "Passenger Seat");
        this.item(GCItems.CREW_BENCH_SEAT, "NPC Crew Bench");
        this.item(GCItems.CARGO_RACK_BAY, "Cargo Rack Bay");
        this.item(GCItems.HEAVY_CARGO_CONTAINER, "Heavy Cargo Container");
        this.item(GCItems.CAMERA_MAST_360, "360 Camera Mast");
        this.item(GCItems.GEOLOGICAL_DRILL_ARM, "Geological Drill Arm");
        this.item(GCItems.AI_CORE_MODULE, "AI Core Module");
        this.item(GCItems.GAUGE_SPEEDOMETER, "Dashboard Speedometer Screen");
        this.item(GCItems.GAUGE_BATTERY_FUEL, "Dashboard Power & Fuel Monitor");
        this.item(GCItems.GAUGE_ATMOSPHERE_O2, "Dashboard Atmosphere & O2 Monitor");
        this.item(GCItems.GAUGE_COMPASS_NAV, "Dashboard Compass & GPS Screen");
        this.item(GCItems.GAUGE_HORIZON_RADAR, "Dashboard Horizon & Steering Display");
        this.add("vehicle.galacticraft.chassis.scout_rover", "Apollo LRV / LTV (Open)");
        this.add("vehicle.galacticraft.chassis.utility_buggy", "NASA SEV Lunar Cruiser (Pressurized)");
        this.add("vehicle.galacticraft.chassis.heavy_hauler", "NASA Mars 6x6 Habitat (Pressurized)");
        this.add("vehicle.galacticraft.chassis.rocket_transporter", "Heavy Tracked Rocket Transporter-Erector (Pressurized)");
        this.add("vehicle.galacticraft.chassis.micro_drone", "Ingenuity Micro-Drone (Remote Quadcopter)");
        this.add("vehicle.galacticraft.chassis.light_helicopter", "NASA Scout Helicopter (Pressurized)");
        this.add("vehicle.galacticraft.chassis.heavy_vtol", "Dragonfly Heavy Cargo VTOL (Pressurized)");
        this.add("vehicle.galacticraft.chassis.light_airplane", "NASA Electric Bush Plane (Pressurized)");
        this.add("vehicle.galacticraft.chassis.cargo_airplane", "NASA Planetary Cargo Plane (Pressurized)");
        this.add("tooltip.galacticraft.drone_remote.linked", "Radio Link Paired: [%s]");
        this.add("tooltip.galacticraft.drone_remote.unlinked", "Not Paired to Any Drone");
        this.add("tooltip.galacticraft.drone_remote.pair_hint", "Right-click a Small Micro-Drone to pair");

        // ADAPTIVE PLATFORM UPGRADES (6 FAMILIES x MK I-III)
        this.item(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK1, "Platform Assembly & Welding Module (Mk I)");
        this.item(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK2, "Platform Assembly & Welding Module (Mk II)");
        this.item(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK3, "Platform Assembly & Welding Module (Mk III)");
        this.item(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK1, "Platform Propellant & Cryogenics Module (Mk I)");
        this.item(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK2, "Platform Propellant & Cryogenics Module (Mk II)");
        this.item(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK3, "Platform Propellant & Cryogenics Module (Mk III)");
        this.item(GCItems.PLATFORM_UPGRADE_SAFETY_MK1, "Platform Safety & Defense Module (Mk I)");
        this.item(GCItems.PLATFORM_UPGRADE_SAFETY_MK2, "Platform Safety & Defense Module (Mk II)");
        this.item(GCItems.PLATFORM_UPGRADE_SAFETY_MK3, "Platform Safety & Defense Module (Mk III)");
        this.item(GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK1, "Platform Maintenance & NDT Module (Mk I)");
        this.item(GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK2, "Platform Maintenance & NDT Module (Mk II)");
        this.item(GCItems.PLATFORM_UPGRADE_MAINTENANCE_MK3, "Platform Maintenance & NDT Module (Mk III)");
        this.item(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1, "Platform Telemetry & Command Module (Mk I)");
        this.item(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK2, "Platform Telemetry & Command Module (Mk II)");
        this.item(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK3, "Platform Telemetry & Command Module (Mk III)");
        this.item(GCItems.PLATFORM_UPGRADE_POWER_MK1, "Platform Power & Logistics Module (Mk I)");
        this.item(GCItems.PLATFORM_UPGRADE_POWER_MK2, "Platform Power & Logistics Module (Mk II)");
        this.item(GCItems.PLATFORM_UPGRADE_POWER_MK3, "Platform Power & Logistics Module (Mk III)");
        this.add("tooltip.galacticraft.platform_upgrade.family.assembly", "Family: Assembly & Welding");
        this.add("tooltip.galacticraft.platform_upgrade.family.propellant", "Family: Propellant & Cryogenics");
        this.add("tooltip.galacticraft.platform_upgrade.family.safety", "Family: Safety & Defense");
        this.add("tooltip.galacticraft.platform_upgrade.family.maintenance", "Family: Maintenance, NDT & GSE");
        this.add("tooltip.galacticraft.platform_upgrade.family.telemetry", "Family: Telemetry & Command");
        this.add("tooltip.galacticraft.platform_upgrade.family.power_logistics", "Family: TRE Power & Logistics");
        this.add("tooltip.galacticraft.platform_upgrade.min_size", "Minimum Platform Size: %s");
        this.add("tooltip.galacticraft.platform_upgrade.build_time", "Base Construction Time: %ss");
        this.add("tooltip.galacticraft.platform_upgrade.interlock.blocks", "Work Interlock: Blocks T-0 Launch");
        this.add("tooltip.galacticraft.platform_upgrade.interlock.allows", "Work Interlock: Allows T-0 Launch");

        // AEROSPACE DATAPAD OS ANTENNA MODULES & FLIGHT OPS
        this.item(GCItems.DATAPAD_ANTENNA_MK1, "DataPad Telemetry Antenna (Mk I)");
        this.item(GCItems.DATAPAD_ANTENNA_MK2, "DataPad Planetary CommNet Antenna (Mk II)");
        this.item(GCItems.DATAPAD_ANTENNA_MK3, "DataPad Deep-Space Antenna (Mk III)");
        this.add("tooltip.galacticraft.datapad_antenna.range.mk1", "Range: 512 blocks (same dimension)");
        this.add("tooltip.galacticraft.datapad_antenna.range.mk2", "Range: Entire current dimension");
        this.add("tooltip.galacticraft.datapad_antenna.range.mk3", "Range: Interplanetary (cross-dimension)");
        this.add("tooltip.galacticraft.datapad_antenna.effective_rule", "Effective Link = min(DataPad Antenna, Platform Telemetry)");
        this.add("tooltip.galacticraft.datapad_antenna.install_hint", "Install inside Aerospace DataPad OS (Flight Ops / Settings)");
        this.add("tooltip.galacticraft.aerospace_manual.flight_ops_summary", "Flight Ops: Antenna %s • %s Paired Terminal(s)");
        this.add("gui.galacticraft.terminal.tab.operations", "OPERATIONS");
        this.add("gui.galacticraft.terminal.tab.service", "SERVICE");
        this.add("gui.galacticraft.terminal.tab.upgrades", "UPGRADES & DIAG");
        this.add("message.galacticraft.flight_ops.paired", "[Flight Ops] Paired: %s (Freq #%s)");
        this.add("message.galacticraft.flight_ops.unpaired", "[Flight Ops] Unpaired: %s");
        this.add("message.galacticraft.flight_ops.locked", "[Flight Ops] Endgame research required (Quantum Telemetry & Archive Cores)");
        this.add("message.galacticraft.flight_ops.chunk_unloaded", "[Flight Ops] Remote platform chunk is currently unloaded");
        this.add("message.galacticraft.flight_ops.out_of_range", "[Flight Ops] Platform out of effective antenna/telemetry range");
        this.add("message.galacticraft.flight_ops.horizontal_blocked", "[Flight Ops] Horizontal hangar blocks launch in Survival (transport via TEL)");
        this.add("tooltip.galacticraft.drone_remote.fly_hint", "Right-click air to fly (V: FPV/3rd Person, X: Exit)");
        this.add("message.galacticraft.drone_remote.linked", "Drone Remote Controller paired to Micro-Drone!");
        this.add("message.galacticraft.drone_remote.not_linked", "Right-click a Micro-Drone first to pair this controller");
        this.add("message.galacticraft.drone_remote.out_of_range", "Paired Micro-Drone is out of radio range (128m max) or unloaded");
        this.add("message.galacticraft.drone_remote.only_small_drone", "Remote Controller can only pair with Small unmanned Micro-Drones");
        this.add("message.galacticraft.vehicle.drone_use_remote", "Unmanned Micro-Drone: pair and fly with a Drone Remote Controller");
        this.add("message.galacticraft.vehicle.vacuum_rotor_blocked", "No atmosphere! Install Electric VTOL Thrusters to fly in vacuum");
        this.add("message.galacticraft.vehicle.vacuum_fixed_wing_blocked", "NO ATMOSPHERE — aerodynamic flight disabled! Install Electric VTOL Thrusters");
        this.add("message.galacticraft.vehicle.thin_atmosphere_wings", "Atmosphere too thin for standard wings — install Mars High-Aspect Wings or VTOL Thrusters");
        this.add("message.galacticraft.vehicle.stall_warning", "STALL! Pitch nose down and increase throttle [W] to recover airspeed");
        this.add("message.galacticraft.vehicle.insufficient_twr", "Insufficient rotor lift (TWR %s) — install Mars Coaxial Rotors or VTOL Thrusters");
        this.add("message.galacticraft.vehicle.no_battery", "Battery depleted (0%) — install a Battery Bank, Solar Array, or RTG Core");
        this.add("message.galacticraft.vehicle.engine_off", "Motor is OFF — press [M] (drone) or [P] (cockpit panel) to start");
        this.add("tooltip.galacticraft.vehicle.pressurized", "Pressurized Cabin (Zero O2 Consumption)");
        this.add("tooltip.galacticraft.vehicle_crate.ai_core", "Autopilot: AI Core Installed");
        this.add("container.galacticraft.rocket_cargo", "Cargo Bay");
        this.add("container.galacticraft.vehicle_cargo", "Vehicle Cargo");
        this.add("gui.galacticraft.vehicle_fabricator.craft", "Craft");
        this.add("tooltip.galacticraft.vehicle_crate.chassis", "Chassis: %s");
        this.add("tooltip.galacticraft.vehicle_crate.footprint", "Rocket Cargo Footprint: %sx%s slots");
        this.add("tooltip.galacticraft.vehicle_crate.parts", "Installed Parts: %s/%s");
        this.add("tooltip.galacticraft.vehicle_crate.mass", "Mass: %s kg");
        this.add("tooltip.galacticraft.vehicle_chassis.hint", "Place on ground to assemble parts physically");
        this.add("tooltip.galacticraft.vehicle_part.type", "Hardpoint: %s");
        this.add("tooltip.galacticraft.vehicle_part.size", "Size Class: %s");
        this.add("tooltip.galacticraft.vehicle_wrench.detach", "Right-click vehicle: Detach last part");
        this.add("tooltip.galacticraft.vehicle_wrench.pack", "Shift + Right-click: Pack into Shipping Crate");
        this.add("message.galacticraft.vehicle.part_installed", "Installed %s onto [%s]");
        this.add("message.galacticraft.vehicle.part_removed", "Detached module from [%s]");
        this.add("message.galacticraft.vehicle.no_matching_hardpoint", "No compatible empty hardpoint available");
        this.add("message.galacticraft.vehicle.empty_chassis", "Chassis has no installed modules");
        this.add("message.galacticraft.vehicle.cannot_pack_occupied", "Dismount all passengers before crating vehicle");
        this.add("message.galacticraft.vehicle.packed_crate", "Vehicle packed into %sx%s Shipping Crate");
        this.add("message.galacticraft.vehicle.no_seat_installed", "Install a Pilot Seat before driving");
        this.add("message.galacticraft.vehicle.missing_parts", "Missing required parts: %s");
        this.block(GCBlocks.PLATFORM_PROXY, "Platform Structure");
        this.block(GCBlocks.ROCKET_PART_COMMAND, "Modular Command Module");
        this.block(GCBlocks.ROCKET_PART_ENGINE, "Modular Rocket Engine");
        this.block(GCBlocks.ROCKET_PART_TANK, "Modular Propellant Tank");
        this.block(GCBlocks.ROCKET_PART_ADAPTER, "Modular Structural Adapter");
        this.block(GCBlocks.ROCKET_PART_PAYLOAD, "Modular Payload Bay");
        this.block(GCBlocks.ROCKET_PART_UTILITY, "Modular Utility Component");
        this.block(GCBlocks.ROCKET_PART_BOUNDS, "Rocket Part Structure");
        this.block(GCBlocks.SHORT_RANGE_TELEPAD, "Short Range Telepad");
        this.block(GCBlocks.ROCKET_WORKBENCH, "Rocket Workbench");
        this.block(GCBlocks.PARACHEST, "Parachest");

        for (Map.Entry<PipeColor, Block> entry : GCBlocks.GLASS_FLUID_PIPES.entrySet()) {
            PipeColor color = entry.getKey();
            if (color != PipeColor.CLEAR) {
                this.block(entry.getValue(), TranslationProvider.normalizeName(color.getName()) + " Stained Glass Fluid Pipe");
            }
        }

        // VACUUM GLASS
        this.block(GCBlocks.VACUUM_GLASS, "Vacuum Glass");
        this.block(GCBlocks.CLEAR_VACUUM_GLASS, "Vacuum Glass (Clear)");
        this.block(GCBlocks.STRONG_VACUUM_GLASS, "Vacuum Glass (Strong)");

        // MOON GLASSES
        this.block(GCBlocks.OLIVINE_GLASS, "Olivine Glass");
        this.block(GCBlocks.OLIVINE_GLASS_PANE, "Olivine Glass Pane");
        this.block(GCBlocks.MOON_GLASS, "Moon Glass");
        this.block(GCBlocks.MOON_GLASS_PANE, "Moon Glass Pane");

        // ORES
        this.block(GCBlocks.MOON_IRON_ORE, "Moon Iron Ore");
        this.block(GCBlocks.MARS_IRON_ORE, "Mars Iron Ore");
        this.block(GCBlocks.ASTEROID_IRON_ORE, "Asteroid Iron Ore");
        this.block(GCBlocks.VENUS_IRON_ORE, "Venus Iron Ore");

        this.block(GCBlocks.MOON_COPPER_ORE, "Moon Copper Ore");
        this.block(GCBlocks.LUNASLATE_COPPER_ORE, "Lunaslate Copper Ore");
        this.block(GCBlocks.MARS_COPPER_ORE, "Mars Copper Ore");
        this.block(GCBlocks.ASTEROID_COPPER_ORE, "Asteroid Copper Ore");
        this.block(GCBlocks.VENUS_COPPER_ORE, "Venus Copper Ore");

        this.block(GCBlocks.SILICON_ORE, "Silicon Ore");
        this.block(GCBlocks.DEEPSLATE_SILICON_ORE, "Deepslate Silicon Ore");
        this.block(GCBlocks.MOON_SILICON_ORE, "Moon Silicon Ore");
        this.block(GCBlocks.MARS_SILICON_ORE, "Mars Silicon Ore");
        this.block(GCBlocks.VENUS_SILICON_ORE, "Venus Silicon Ore");

        this.block(GCBlocks.TIN_ORE, "Tin Ore");
        this.block(GCBlocks.DEEPSLATE_TIN_ORE, "Deepslate Tin Ore");
        this.block(GCBlocks.MOON_TIN_ORE, "Moon Tin Ore");
        this.block(GCBlocks.LUNASLATE_TIN_ORE, "Lunaslate Tin Ore");
        this.block(GCBlocks.MARS_TIN_ORE, "Mars Tin Ore");
        this.block(GCBlocks.VENUS_TIN_ORE, "Venus Tin Ore");

        this.block(GCBlocks.ALUMINUM_ORE, "Aluminum Ore");
        this.block(GCBlocks.DEEPSLATE_ALUMINUM_ORE, "Deepslate Aluminum Ore");
        this.block(GCBlocks.MOON_ALUMINUM_ORE, "Moon Aluminum Ore");
        this.block(GCBlocks.MARS_ALUMINUM_ORE, "Mars Aluminum Ore");
        this.block(GCBlocks.ASTEROID_ALUMINUM_ORE, "Asteroid Aluminum Ore");
        this.block(GCBlocks.VENUS_ALUMINUM_ORE, "Venus Aluminum Ore");

        this.block(GCBlocks.NIOBIUM_ORE, "Niobium Ore");
        this.block(GCBlocks.DEEPSLATE_NIOBIUM_ORE, "Deepslate Niobium Ore");
        this.block(GCBlocks.MOON_NIOBIUM_ORE, "Moon Niobium Ore");
        this.block(GCBlocks.MARS_NIOBIUM_ORE, "Mars Niobium Ore");
        this.block(GCBlocks.ASTEROID_NIOBIUM_ORE, "Asteroid Niobium Ore");
        this.block(GCBlocks.MERCURY_NIOBIUM_ORE, "Mercury Niobium Ore");
        this.block(GCBlocks.VENUS_NIOBIUM_ORE, "Venus Niobium Ore");

        this.block(GCBlocks.MOON_GOLD_ORE, "Moon Gold Ore");
        this.block(GCBlocks.MARS_GOLD_ORE, "Mars Gold Ore");
        this.block(GCBlocks.ASTEROID_GOLD_ORE, "Asteroid Gold Ore");
        this.block(GCBlocks.MERCURY_GOLD_ORE, "Mercury Gold Ore");
        this.block(GCBlocks.VENUS_GOLD_ORE, "Venus Gold Ore");

        this.block(GCBlocks.MOON_REDSTONE_ORE, "Moon Redstone Ore");
        this.block(GCBlocks.MARS_REDSTONE_ORE, "Mars Redstone Ore");
        this.block(GCBlocks.ASTEROID_REDSTONE_ORE, "Asteroid Redstone Ore");
        this.block(GCBlocks.VENUS_REDSTONE_ORE, "Venus Redstone Ore");

        this.block(GCBlocks.MARS_GRAPHITE_ORE, "Mars Graphite Ore");
        this.block(GCBlocks.ASTEROID_GRAPHITE_ORE, "Asteroid Graphite Ore");

        this.block(GCBlocks.MERCURY_LEAD_ORE, "Mercury Lead Ore");

        this.block(GCBlocks.MOON_CHEESE_ORE, "Moon Cheese Ore");

        this.block(GCBlocks.LUNAR_SAPPHIRE_ORE, "Lunar Sapphire Ore");

        this.block(GCBlocks.DESH_ORE, "Desh Ore");

        this.block(GCBlocks.ILMENITE_ORE, "Ilmenite Ore");
        this.block(GCBlocks.MOON_ILMENITE_ORE, "Moon Ilmenite Ore");
        this.block(GCBlocks.MARS_TITANIUM_ORE, "Mars Titanium Ore");
        this.block(GCBlocks.VENUS_TITANIUM_ORE, "Venus Titanium Ore");

        this.block(GCBlocks.GALENA_ORE, "Galena Ore");

        this.block(GCBlocks.SOLAR_ORE, "Solar Ore");

        this.block(GCBlocks.OLIVINE_CLUSTER, "Olivine Cluster");
        this.block(GCBlocks.OLIVINE_BASALT, "Olivine Basalt");
        this.block(GCBlocks.RICH_OLIVINE_BASALT, "Rich Olivine Basalt");

        // COMPACT MINERAL BLOCKS
        this.block(GCBlocks.SILICON_BLOCK, "Block of Silicon");
        this.block(GCBlocks.METEORIC_IRON_BLOCK, "Block of Meteoric Iron");
        this.block(GCBlocks.DESH_BLOCK, "Block of Desh");
        this.block(GCBlocks.ALUMINUM_BLOCK, "Block of Aluminum");
        this.block(GCBlocks.TIN_BLOCK, "Block of Tin");
        this.block(GCBlocks.TITANIUM_BLOCK, "Block of Titanium");
        this.block(GCBlocks.LEAD_BLOCK, "Block of Lead");
        this.block(GCBlocks.NIOBIUM_BLOCK, "Block of Niobium");
        this.block(GCBlocks.FERRONIOBIUM_BLOCK, "Block of Ferroniobium");
        this.block(GCBlocks.PALLADIUM_BLOCK, "Block of Palladium");
        this.block(GCBlocks.MAGNESIUM_BLOCK, "Block of Magnesium");
        this.block(GCBlocks.URANIUM_BLOCK, "Block of Uranium");
        this.block(GCBlocks.LONSDALEITE_BLOCK, "Block of Lonsdaleite");
        this.block(GCBlocks.LUNAR_SAPPHIRE_BLOCK, "Block of Lunar Sapphire");
        this.block(GCBlocks.OLIVINE_BLOCK, "Block of Olivine");
        this.block(GCBlocks.BUDDING_OLIVINE, "Budding Olivine");
        this.block(GCBlocks.RAW_METEORIC_IRON_BLOCK, "Block of Raw Meteoric Iron");
        this.block(GCBlocks.RAW_DESH_BLOCK, "Block of Raw Desh");
        this.block(GCBlocks.RAW_ALUMINUM_BLOCK, "Block of Raw Aluminum");
        this.block(GCBlocks.RAW_TIN_BLOCK, "Block of Raw Tin");
        this.block(GCBlocks.RAW_TITANIUM_BLOCK, "Block of Raw Titanium");
        this.block(GCBlocks.RAW_LEAD_BLOCK, "Block of Raw Lead");
        this.block(GCBlocks.RAW_NIOBIUM_BLOCK, "Block of Raw Niobium");
        this.block(GCBlocks.RAW_PALLADIUM_BLOCK, "Block of Raw Palladium");
        this.block(GCBlocks.RAW_MAGNESIUM_BLOCK, "Block of Raw Magnesium");
        this.block(GCBlocks.RAW_URANIUM_BLOCK, "Block of Raw Uranium");

        // CHEESE BLOCKS
        this.block(GCBlocks.MOON_CHEESE_BLOCK, "Moon Cheese Block");
        this.block(GCBlocks.MOON_CHEESE_LOG, "Moon Cheese Log");
        this.block(GCBlocks.MOON_CHEESE_LEAVES, "Moon Cheese Leaves");

        this.block(GCBlocks.MOON_CHEESE_WHEEL, "Moon Cheese Wheel");
        this.block(GCBlocks.CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Candle");
        this.block(GCBlocks.WHITE_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with White Candle");
        this.block(GCBlocks.ORANGE_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Orange Candle");
        this.block(GCBlocks.MAGENTA_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Magenta Candle");
        this.block(GCBlocks.LIGHT_BLUE_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Light Blue Candle");
        this.block(GCBlocks.YELLOW_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Yellow Candle");
        this.block(GCBlocks.LIME_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Lime Candle");
        this.block(GCBlocks.PINK_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Pink Candle");
        this.block(GCBlocks.GRAY_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Gray Candle");
        this.block(GCBlocks.LIGHT_GRAY_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Light Gray Candle");
        this.block(GCBlocks.CYAN_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Cyan Candle");
        this.block(GCBlocks.PURPLE_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Purple Candle");
        this.block(GCBlocks.BLUE_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Blue Candle");
        this.block(GCBlocks.BROWN_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Brown Candle");
        this.block(GCBlocks.GREEN_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Green Candle");
        this.block(GCBlocks.RED_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Red Candle");
        this.block(GCBlocks.BLACK_CANDLE_MOON_CHEESE_WHEEL, "Moon Cheese Wheel with Black Candle");

        // MOON VILLAGER SPECIAL
        this.block(GCBlocks.LUNAR_CARTOGRAPHY_TABLE, "Lunar Cartography Table");

        // MISC WORLD GEN
        this.block(GCBlocks.CAVERNOUS_VINES, "Cavernous Vines");
        this.block(GCBlocks.CAVERNOUS_VINES_PLANT, "Cavernous Vines Plant");

        // MULTIBLOCK PARTS
        this.block(GCBlocks.SOLAR_PANEL_PART, "Solar Panel");
        this.block(GCBlocks.CRYOGENIC_CHAMBER_PART, "Cryogenic Chamber");

        // MISC MACHINES
        this.block(GCBlocks.CRYOGENIC_CHAMBER, "Cryogenic Chamber");
        this.block(GCBlocks.PLAYER_TRANSPORT_TUBE, "Player Transport Tube");

        // MACHINES
        this.block(GCBlocks.CIRCUIT_FABRICATOR, "Circuit Fabricator");
        this.block(GCBlocks.COMPRESSOR, "Compressor");
        this.block(GCBlocks.ELECTRIC_COMPRESSOR, "Electric Compressor");
        this.block(GCBlocks.COAL_GENERATOR, "Coal Generator");
        this.block(GCBlocks.BASIC_SOLAR_PANEL, "Basic Solar Panel");
        this.block(GCBlocks.ADVANCED_SOLAR_PANEL, "Advanced Solar Panel");
        this.block(GCBlocks.GEOTHERMAL_GENERATOR, "Geothermal Generator");
        this.block(GCBlocks.ENERGY_STORAGE_MODULE, "Energy Storage Module");
        this.block(GCBlocks.ELECTRIC_FURNACE, "Electric Furnace");
        this.block(GCBlocks.ELECTRIC_ARC_FURNACE, "Electric Arc Furnace");
        this.block(GCBlocks.REFINERY, "Distillation Refinery");
        this.block(GCBlocks.REGOLITH_THERMAL_DESORBER, "Regolith Thermal Desorber");
        this.block(GCBlocks.ISOTOPIC_CENTRIFUGE, "Isotopic Centrifuge");
        this.block(GCBlocks.HELIUM3_FUSION_REACTOR, "Helium-3 Fusion Reactor");
        this.block(GCBlocks.FUSION_CELL_SYNTHESIZER, "Fusion Cell Synthesizer");
        this.block(GCBlocks.VACUUM_METALLURGIC_INFUSER, "Vacuum Metallurgic Infuser");
        this.block(GCBlocks.CHEMICAL_LEACHING_PLANT, "Chemical Leaching Plant");
        this.block(GCBlocks.COMPOSITE_AUTOCLAVE, "Composite Autoclave");
        this.block(GCBlocks.ELECTROLYTIC_SEPARATOR, "Electrolytic Separator");
        this.block(GCBlocks.WATER_PURIFIER, "Water Purifier");
        this.block(GCBlocks.STATION_WATER_MONITOR, "Station Water Reservoir & Monitor");
        this.block(GCBlocks.WATER_TANK, "Modular Water Tank");
        this.block(GCBlocks.BEAM_RECEIVER, "Optical Beam Transceiver");
        this.block(GCBlocks.BEAM_REFLECTOR, "Optical Beam Reflector");
        this.block(GCBlocks.CRYOGENIC_GAS_PLANT, "Cryogenic Gas Plant");
        this.block(GCBlocks.SABATIER_CHEMICAL_REACTOR, "Sabatier Chemical Reactor");
        this.block(GCBlocks.AERO_REFURBISHMENT_BENCH, "Aerospace Refurbishment Bench");
        this.block(GCBlocks.RESEARCH_WORKBENCH, "Research & Prototyping Workbench");
        this.block(GCBlocks.OBSERVATORY_TELESCOPE, "Planetary Observatory Telescope");
        this.block(GCBlocks.GEOLOGICAL_ANALYZER, "Geological & Chemical Analyzer");
        this.block(GCBlocks.ENVIRONMENTAL_TEST_CHAMBER, "Environmental Test Chamber");
        this.block(GCBlocks.ZERO_G_RESEARCH_CHAMBER, "Zero-G Research Chamber");
        this.block(GCBlocks.AEROSPACE_RD_TERMINAL, "Aerospace R&D Terminal");
        this.block(GCBlocks.RESEARCH_DATA_LINK, "Interplanetary Research Data Link");
        this.block(GCBlocks.TELEMETRY_ANALYZER, "Flight Telemetry Analyzer");
        this.block(GCBlocks.FUSION_REACTOR_CASING, "MHD Fusion Casing");
        this.block(GCBlocks.FUSION_MAGNET_COIL, "Superconducting Toroid Coil");
        this.block(GCBlocks.FUSION_PLASMA_GLASS, "MHD Plasma Containment Glass");
        this.block(GCBlocks.OXYGEN_COLLECTOR, "Oxygen Collector");
        this.block(GCBlocks.OXYGEN_DETECTOR, "Oxygen Detector");
        this.block(GCBlocks.OXYGEN_SEALER, "Oxygen Sealer");
        this.block(GCBlocks.GRAVITY_NORMALIZER, "Gravity Normalizer");
        this.block(GCBlocks.STATION_CONTROLLER, "Station Controller");
        this.block(GCBlocks.DOCKING_PORT, "Orbital Docking Port");
        this.block(GCBlocks.OXYGEN_DECOMPRESSOR, "Oxygen Decompressor");
        this.block(GCBlocks.OXYGEN_COMPRESSOR, "Oxygen Compressor");
        this.block(GCBlocks.OXYGEN_STORAGE_MODULE, "Oxygen Storage Module");
        this.block(GCBlocks.FUEL_LOADER, "Fuel Loader");
        this.block(GCBlocks.CARGO_LOADER, "Cargo Loader");
        this.block(GCBlocks.CARGO_UNLOADER, "Cargo Unloader");
        this.block(GCBlocks.LAUNCH_CONTROLLER, "Launch Controller");
        this.block(GCBlocks.LANDING_PAD_TERMINAL, "Landing Pad Terminal");
        this.block(GCBlocks.VEHICLE_PAD_TERMINAL, "Vehicle Service Pad Terminal");

        this.block(GCBlocks.AIR_LOCK_CONTROLLER, "Airlock Controller");
        this.block(GCBlocks.AIR_LOCK_FRAME, "Airlock Frame");
        this.block(GCBlocks.AIR_LOCK_SEAL, "Airlock Seal");
    }

    protected void generateItemTranslations() {
        // MATERIALS
        this.item(GCItems.SILICON, "Silicon");
        this.item(GCItems.STATION_CORE_MODULE, "Space Station Core Module");

        this.item(GCItems.RAW_METEORIC_IRON, "Raw Meteoric Iron");
        this.item(GCItems.METEORIC_IRON_INGOT, "Meteoric Iron Ingot");
        this.item(GCItems.METEORIC_IRON_NUGGET, "Meteoric Iron Nugget");
        this.item(GCItems.COMPRESSED_METEORIC_IRON, "Compressed Meteoric Iron");

        this.item(GCItems.OLIVINE_SHARD, "Olivine Shard");

        this.item(GCItems.RAW_DESH, "Raw Desh");
        this.item(GCItems.DESH_INGOT, "Desh Ingot");
        this.item(GCItems.DESH_NUGGET, "Desh Nugget");
        this.item(GCItems.COMPRESSED_DESH, "Compressed Desh");

        this.item(GCItems.RAW_LEAD, "Raw Lead");
        this.item(GCItems.LEAD_INGOT, "Lead Ingot");
        this.item(GCItems.LEAD_NUGGET, "Lead Nugget");

        this.item(GCItems.RAW_NIOBIUM, "Raw Niobium");
        this.item(GCItems.NIOBIUM_OXIDE, "Niobium Oxide");
        this.item(GCItems.FERRONIOBIUM_INGOT, "Ferroniobium Ingot");
        this.item(GCItems.COMPRESSED_FERRONIOBIUM, "Compressed Ferroniobium");
        this.item(GCItems.NIOBIUM_INGOT, "Niobium Ingot");
        this.item(GCItems.NIOBIUM_NUGGET, "Niobium Nugget");
        this.item(GCItems.COMPRESSED_NIOBIUM, "Compressed Niobium");
        this.item(GCItems.SUPERCONDUCTING_COIL, "Superconducting Coil");

        // BENCH-SPECIFIC LABORATORY UPGRADES
        this.item(GCItems.OPTICAL_ACHROMAT_LENS, "Optical Achromat Lens");
        this.item(GCItems.SAPPHIRE_CASSEGRAIN_MIRROR, "Sapphire Cassegrain Mirror");
        this.item(GCItems.LONSDALEITE_PRIMARY_MIRROR, "Lonsdaleite Primary Mirror");
        this.item(GCItems.EQUATORIAL_SIDEREAL_DRIVE, "Equatorial Sidereal Drive");
        this.item(GCItems.ADAPTIVE_OPTICS_ACTUATOR, "Adaptive Optics Actuator");
        this.item(GCItems.INFRARED_BOLOMETER_ARRAY, "Infrared Bolometer Array");

        this.item(GCItems.PRECISION_VERNIER_CALIPER, "Precision Vernier Caliper");
        this.item(GCItems.OPTICAL_BLUEPRINT_PROJECTOR, "Optical Blueprint Projector");
        this.item(GCItems.CAD_HOLOGRAPHIC_STYLUS, "CAD Holographic Stylus");

        this.item(GCItems.TUNABLE_DIODE_LASER, "Tunable Diode Laser");
        this.item(GCItems.UV_EXCIMER_LASER, "UV Excimer Laser");
        this.item(GCItems.DIFFRACTION_GRATING_PRISM, "Diffraction Grating Prism");
        this.item(GCItems.QUADRUPOLE_MASS_FILTER, "Quadrupole Mass Filter");

        this.item(GCItems.TURBOMOLECULAR_VACUUM_PUMP, "Turbomolecular Vacuum Pump");
        this.item(GCItems.HYPERBARIC_PISTON_MANIFOLD, "Hyperbaric Piston Manifold");
        this.item(GCItems.REGENERATIVE_THERMAL_EXCHANGER, "Regenerative Thermal Exchanger");
        this.item(GCItems.ABLATIVE_ACID_LINER, "Ablative Acid Liner");

        this.item(GCItems.ELECTROMAGNETIC_STABILIZER_RING, "Electromagnetic Stabilizer Ring");
        this.item(GCItems.SUPERCONDUCTING_CONFINEMENT_COIL, "Superconducting Confinement Coil");
        this.item(GCItems.GYROSCOPIC_DAMPENING_GIMBAL, "Gyroscopic Dampening Gimbal");
        this.item(GCItems.HELIUM_DILUTION_CRYOSTAT, "Helium Dilution Cryostat");

        this.item(GCItems.LOW_NOISE_RF_AMPLIFIER, "Low-Noise RF Amplifier");
        this.item(GCItems.DEEP_SPACE_KA_BAND_FEED, "Deep-Space Ka-Band Feed");
        this.item(GCItems.PHASE_LOCKED_LOOP_MODULE, "Phase-Locked Loop Module");
        this.item(GCItems.LASER_COMM_TRANSPONDER, "Laser Comm Transponder");

        this.item(GCItems.TELEMETRY_COPROCESSOR_CARD, "Telemetry Coprocessor Card");
        this.item(GCItems.QUANTUM_ARCHIVE_CORE, "Quantum Archive Core");
        this.item(GCItems.BLANK_DATA_DRIVE, "Blank Data Drive");
        this.item(GCItems.RECORDED_DATA_DRIVE, "Recorded Data Drive");
        this.item(GCItems.BLANK_SCHEMATIC_DISC, "Blank Schematic Disc");
        this.item(GCItems.ORBITAL_SURVEY_MAP, "Orbital Survey Map");

        this.item(GCItems.RAW_PALLADIUM, "Raw Palladium");
        this.item(GCItems.PALLADIUM_INGOT, "Palladium Ingot");
        this.item(GCItems.COMPRESSED_PALLADIUM, "Compressed Palladium");
        this.item(GCItems.METALLIC_HYDROGEN_CELL, "Metallic Hydrogen Cell");

        this.item(GCItems.RAW_MAGNESIUM, "Raw Magnesium");
        this.item(GCItems.MAGNESIUM_INGOT, "Magnesium Ingot");
        this.item(GCItems.COMPRESSED_MAGNESIUM, "Compressed Magnesium");
        this.item(GCItems.HELIUM3_CELL, "Helium-3 Cell");
        this.item(GCItems.HELIUM3_FUSION_CELL, "Helium-3 Fusion Cell");

        this.item(GCItems.LONSDALEITE_GEM, "Lonsdaleite Gem");
        this.item(GCItems.RAW_URANIUM, "Raw Uranium");
        this.item(GCItems.URANIUM_INGOT, "Uranium Ingot");

        this.item(GCItems.SUPERIONIC_ICE_CRYSTAL, "Superionic Ice Crystal");

        this.item(GCItems.RAW_ALUMINUM, "Raw Aluminum");
        this.item(GCItems.ALUMINUM_INGOT, "Aluminum Ingot");
        this.item(GCItems.ALUMINUM_NUGGET, "Aluminum Nugget");
        this.item(GCItems.COMPRESSED_ALUMINUM, "Compressed Aluminum");

        this.item(GCItems.RAW_TIN, "Raw Tin");
        this.item(GCItems.TIN_INGOT, "Tin Ingot");
        this.item(GCItems.TIN_NUGGET, "Tin Nugget");
        this.item(GCItems.COMPRESSED_TIN, "Compressed Tin");

        this.item(GCItems.RAW_TITANIUM, "Raw Titanium");
        this.item(GCItems.TITANIUM_INGOT, "Titanium Ingot");
        this.item(GCItems.TITANIUM_NUGGET, "Titanium Nugget");
        this.item(GCItems.COMPRESSED_TITANIUM, "Compressed Titanium");

        this.item(GCItems.COMPRESSED_BRONZE, "Compressed Bronze");
        this.item(GCItems.COMPRESSED_COPPER, "Compressed Copper");
        this.item(GCItems.COMPRESSED_IRON, "Compressed Iron");
        this.item(GCItems.COMPRESSED_STEEL, "Compressed Steel");

        this.item(GCItems.LUNAR_SAPPHIRE, "Lunar Sapphire");
        this.item(GCItems.DESH_STICK, "Desh Stick");
        this.item(GCItems.CARBON_FRAGMENTS, "Carbon Fragments");
        this.item(GCItems.CARBON_FIBER_PLATE, "Carbon Fiber Plate");
        this.item(GCItems.ABLATIVE_HEAT_TILE, "Ablative Heat Tile");
        this.item(GCItems.SOFI_INSULATION, "SOFI Cryogenic Insulation");
        this.item(GCItems.SOLAR_DUST, "Solar Dust");
        this.item(GCItems.BASIC_WAFER, "Basic Wafer");
        this.item(GCItems.ADVANCED_WAFER, "Advanced Wafer");
        this.item(GCItems.BEAM_CORE, "Beam Core");
        this.item(GCItems.CARBON_WATER_FILTER, "Activated Carbon Water Filter (T1)");
        this.item(GCItems.COMPOSITE_RO_FILTER, "Composite RO Membrane Filter (T2)");
        this.item(GCItems.ADVANCED_CERAMIC_FILTER, "Niobium-Sapphire Ceramic Filter (T3)");
        this.item(GCItems.CANVAS, "Canvas");

        this.item(GCItems.FLUID_MANIPULATOR, "Fluid Manipulator");
        this.item(GCItems.OXYGEN_CONCENTRATOR, "Oxygen Concentrator");
        this.item(GCItems.OXYGEN_FAN, "Oxygen Fan");
        this.item(GCItems.OXYGEN_VENT, "Oxygen Vent");
        this.item(GCItems.SENSOR_LENS, "Sensor Lens");
        this.item(GCItems.BLUE_SOLAR_WAFER, "Blue Solar Wafer");
        this.item(GCItems.SINGLE_SOLAR_MODULE, "Single Solar Module");
        this.item(GCItems.FULL_SOLAR_PANEL, "Full Solar Panel");
        this.item(GCItems.SOLAR_ARRAY_WAFER, "Solar Array Wafer");
        this.item(GCItems.SOLAR_ARRAY_PANEL, "Solar Array Panel");
        this.item(GCItems.STEEL_POLE, "Steel Pole");
        this.item(GCItems.COPPER_CANISTER, "Copper Canister");
        this.item(GCItems.TIN_CANISTER, "Tin Canister");
        this.item(GCItems.THERMAL_CLOTH, "Thermal Cloth");
        this.item(GCItems.ISOTHERMAL_FABRIC, "Isothermal Fabric");
        this.item(GCItems.ATMOSPHERIC_VALVE, "Atmospheric Valve");
        this.item(GCItems.AMBIENT_THERMAL_CONTROLLER, "Ambient Thermal Controller");
        this.item(GCItems.RADIOISOTOPE_CORE, "Radioisotope Core");

        // FOOD
        this.add(Items.CANNED_FOOD_TEMPLATE, "Canned %s");
        this.item(GCItems.CANNED_FOOD, "Canned Food");
        this.item(GCItems.EMPTY_CAN, "Empty Can");

        this.item(GCItems.MOON_CHEESE_CURD, "Moon Cheese Curd");
        this.item(GCItems.MOON_CHEESE_SLICE, "Moon Cheese Slice");

        this.item(GCItems.CRACKER, "Cracker");
        this.item(GCItems.CHEESE_CRACKER, "Cracker with Moon Cheese");

        this.item(GCItems.BURGER_BUN, "Burger Bun");
        this.item(GCItems.GROUND_BEEF, "Raw Beef Patty");
        this.item(GCItems.BEEF_PATTY, "Cooked Beef Patty");
        this.item(GCItems.CHEESEBURGER, "Cheeseburger");
        this.item(GCItems.MOON_TANGLE_FRUIT, "Moon Tangle Fruit");

        // ROCKET PLATES
        this.item(GCItems.TIER_1_HEAVY_DUTY_PLATE, "Heavy Plating");
        this.item(GCItems.TIER_2_HEAVY_DUTY_PLATE, "Thick Heavy Plating");
        this.item(GCItems.TIER_3_HEAVY_DUTY_PLATE, "Reinforced Heavy Plating");

        // THROWABLE METEOR CHUNKS
        this.item(GCItems.THROWABLE_METEOR_CHUNK, "Throwable Meteor Chunk");
        this.item(GCItems.HOT_THROWABLE_METEOR_CHUNK, "Hot Throwable Meteor Chunk");

        // ARMOR
        this.item(GCItems.HEAVY_DUTY_HELMET, "Heavy Duty Helmet");
        this.item(GCItems.HEAVY_DUTY_CHESTPLATE, "Heavy Duty Chestplate");
        this.item(GCItems.HEAVY_DUTY_LEGGINGS, "Heavy Duty Leggings");
        this.item(GCItems.HEAVY_DUTY_BOOTS, "Heavy Duty Boots");

        this.item(GCItems.DESH_HELMET, "Desh Helmet");
        this.item(GCItems.DESH_CHESTPLATE, "Desh Chestplate");
        this.item(GCItems.DESH_LEGGINGS, "Desh Leggings");
        this.item(GCItems.DESH_BOOTS, "Desh Boots");

        this.item(GCItems.TITANIUM_HELMET, "Titanium Helmet");
        this.item(GCItems.TITANIUM_CHESTPLATE, "Titanium Chestplate");
        this.item(GCItems.TITANIUM_LEGGINGS, "Titanium Leggings");
        this.item(GCItems.TITANIUM_BOOTS, "Titanium Boots");

        this.item(GCItems.SENSOR_GLASSES, "Sensor Glasses");

        // TOOLS + WEAPONS
        this.item(GCItems.HEAVY_DUTY_SWORD, "Heavy Duty Sword");
        this.item(GCItems.HEAVY_DUTY_SHOVEL, "Heavy Duty Shovel");
        this.item(GCItems.HEAVY_DUTY_PICKAXE, "Heavy Duty Pickaxe");
        this.item(GCItems.HEAVY_DUTY_AXE, "Heavy Duty Axe");
        this.item(GCItems.HEAVY_DUTY_HOE, "Heavy Duty Hoe");

        this.item(GCItems.DESH_SWORD, "Desh Sword");
        this.item(GCItems.DESH_SHOVEL, "Desh Shovel");
        this.item(GCItems.DESH_PICKAXE, "Desh Pickaxe");
        this.item(GCItems.DESH_AXE, "Desh Axe");
        this.item(GCItems.DESH_HOE, "Desh Hoe");

        this.item(GCItems.TITANIUM_SWORD, "Titanium Sword");
        this.item(GCItems.TITANIUM_SHOVEL, "Titanium Shovel");
        this.item(GCItems.TITANIUM_PICKAXE, "Titanium Pickaxe");
        this.item(GCItems.TITANIUM_AXE, "Titanium Axe");
        this.item(GCItems.TITANIUM_HOE, "Titanium Hoe");

        this.item(GCItems.STANDARD_WRENCH, "Standard Wrench");
        this.item(GCItems.GRAPPLE_HOOK, "Grapple Hook");

        this.item(GCItems.FLUID_CANISTER, "Empty Canister");
        this.add(Items.FLUID_CANISTER_FILLED, "%s Canister");

        // SMITHING TEMPLATES
        this.item(GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE, "Smithing Template");

        // BATTERIES
        this.item(GCItems.BATTERY, "Battery");
        this.item(GCItems.INFINITE_BATTERY, "Infinite Battery");
        this.item(GCItems.ATOMIC_BATTERY, "Atomic Battery");

        // FLUID BUCKETS
        this.item(GCItems.CRUDE_OIL_BUCKET, "Oil Bucket");
        this.item(GCItems.FUEL_BUCKET, "Fuel Bucket");
        this.item(GCItems.SULFURIC_ACID_BUCKET, "Sulfuric Acid Bucket");
        this.item(GCItems.LIQUID_OXYGEN_BUCKET, "Liquid Oxygen Bucket");
        this.item(GCItems.LIQUID_HYDROGEN_BUCKET, "Liquid Hydrogen Bucket");
        this.item(GCItems.LIQUID_METHANE_BUCKET, "Liquid Methane Bucket");
        this.item(GCItems.MONOPROPELLANT_BUCKET, "Monopropellant Bucket");
        this.item(GCItems.LIQUID_XENON_BUCKET, "Liquid Xenon Bucket");
        this.item(GCItems.LIQUID_N2O4_BUCKET, "Dinitrogen Tetroxide (N2O4) Bucket");
        this.item(GCItems.LIQUID_NITROGEN_BUCKET, "Liquid Nitrogen (LN2) Bucket");
        this.item(GCItems.LIQUID_HELIUM_BUCKET, "Liquid Helium (LHe) Bucket");
        this.item(GCItems.LIQUID_ARGON_BUCKET, "Liquid Argon (LAr) Bucket");
        this.item(GCItems.LIQUID_KRYPTON_BUCKET, "Liquid Krypton (LKr) Bucket");
        this.item(GCItems.SULFUR, "Sulfur");
        this.item(GCItems.POLYMER_RESIN, "Polymer Resin");
        this.item(GCItems.SRB_PROPELLANT_GRAIN, "SRB Composite Propellant Grain");

        // GALACTICRAFT INVENTORY
        this.item(GCItems.PARACHUTE, "Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.WHITE), "White Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.ORANGE), "Orange Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.MAGENTA), "Magenta Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.LIGHT_BLUE), "Light Blue Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.YELLOW), "Yellow Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.LIME), "Lime Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.PINK), "Pink Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.GRAY), "Gray Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.LIGHT_GRAY), "Light Gray Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.CYAN), "Cyan Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.PURPLE), "Purple Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.BLUE), "Blue Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.BROWN), "Brown Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.GREEN), "Green Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.RED), "Red Parachute");
        this.item(GCItems.DYED_PARACHUTES.get(DyeColor.BLACK), "Black Parachute");

        this.item(GCItems.OXYGEN_MASK, "Oxygen Mask");
        this.item(GCItems.OXYGEN_GEAR, "Oxygen Gear");

        this.item(GCItems.SMALL_OXYGEN_TANK, "Small Oxygen Tank");
        this.item(GCItems.MEDIUM_OXYGEN_TANK, "Medium Oxygen Tank");
        this.item(GCItems.LARGE_OXYGEN_TANK, "Large Oxygen Tank");
        this.item(GCItems.INFINITE_OXYGEN_TANK, "Infinite Oxygen Tank");

        this.item(GCItems.SHIELD_CONTROLLER, "Shield Controller");
        this.item(GCItems.FREQUENCY_MODULE, "Frequency Module");

        this.item(GCItems.THERMAL_PADDING_HELMET, "Thermal Padding Helm");
        this.item(GCItems.THERMAL_PADDING_CHESTPIECE, "Thermal Padding Chestpiece");
        this.item(GCItems.THERMAL_PADDING_LEGGINGS, "Thermal Padding Leggings");
        this.item(GCItems.THERMAL_PADDING_BOOTS, "Thermal Padding Boots");

        this.item(GCItems.ISOTHERMAL_PADDING_HELMET, "Isothermal Padding Helm");
        this.item(GCItems.ISOTHERMAL_PADDING_CHESTPIECE, "Isothermal Padding Chestpiece");
        this.item(GCItems.ISOTHERMAL_PADDING_LEGGINGS, "Isothermal Padding Leggings");
        this.item(GCItems.ISOTHERMAL_PADDING_BOOTS, "Isothermal Padding Boots");

        // SCHEMATICS
        this.item(GCItems.PART_SCHEMATIC_COMMAND, "Command Part Schematic");
        this.item(GCItems.PART_SCHEMATIC_ENGINE, "Engine Part Schematic");
        this.item(GCItems.PART_SCHEMATIC_TANK, "Propellant Tank Part Schematic");
        this.item(GCItems.PART_SCHEMATIC_ADAPTER, "Adapter Part Schematic");
        this.item(GCItems.PART_SCHEMATIC_PAYLOAD, "Payload Part Schematic");
        this.item(GCItems.PART_SCHEMATIC_UTILITY, "Utility Part Schematic");
        this.item(GCItems.ASTRO_MINER_SCHEMATIC, "Astro Miner Schematic");

        // LEGACY_MUSIC_DISCS
        this.musicDisc(GCItems.LEGACY_MUSIC_DISC_MARS, "Legacy Music Disc", "Jackson Cordes - Mars");
        this.add(JukeboxSong.LEGACY_MARS, "Jackson Cordes - Mars");
        this.musicDisc(GCItems.LEGACY_MUSIC_DISC_MIMAS, "Legacy Music Disc", "Jackson Cordes - Mimas");
        this.add(JukeboxSong.LEGACY_MIMAS, "Jackson Cordes - Mimas");
        this.musicDisc(GCItems.LEGACY_MUSIC_DISC_ORBIT, "Legacy Music Disc", "Jackson Cordes - Orbit");
        this.add(JukeboxSong.LEGACY_ORBIT, "Jackson Cordes - Orbit");
        this.musicDisc(GCItems.LEGACY_MUSIC_DISC_SPACERACE, "Legacy Music Disc", "Jackson Cordes - Space Race");
        this.add(JukeboxSong.LEGACY_SPACERACE, "Jackson Cordes - Space Race");

        // SPAWN EGGS
        this.item(GCItems.MOON_VILLAGER_SPAWN_EGG, "Moon Villager Spawn Egg");
        this.item(GCItems.EVOLVED_ZOMBIE_SPAWN_EGG, "Evolved Zombie Spawn Egg");
        this.item(GCItems.EVOLVED_CREEPER_SPAWN_EGG, "Evolved Creeper Spawn Egg");
        this.item(GCItems.EVOLVED_SKELETON_SPAWN_EGG, "Evolved Skeleton Spawn Egg");
        this.item(GCItems.EVOLVED_SPIDER_SPAWN_EGG, "Evolved Spider Spawn Egg");
        this.item(GCItems.EVOLVED_ENDERMAN_SPAWN_EGG, "Evolved Enderman Spawn Egg");
        this.item(GCItems.EVOLVED_WITCH_SPAWN_EGG, "Evolved Witch Spawn Egg");
        this.item(GCItems.EVOLVED_PILLAGER_SPAWN_EGG, "Evolved Pillager Spawn Egg");
        this.item(GCItems.EVOLVED_EVOKER_SPAWN_EGG, "Evolved Evoker Spawn Egg");
        this.item(GCItems.EVOLVED_VINDICATOR_SPAWN_EGG, "Evolved Vindicator Spawn Egg");
        this.item(GCItems.GAZER_SPAWN_EGG, "Gazer Spawn Egg");
        this.item(GCItems.RUMBLER_SPAWN_EGG, "Rumbler Spawn Egg");
        this.item(GCItems.COMET_CUBE_SPAWN_EGG, "Comet Cube Spawn Egg");
        this.item(GCItems.OLI_GRUB_SPAWN_EGG, "Oli Grub Spawn Egg");
        this.item(GCItems.GREY_SPAWN_EGG, "Grey Spawn Egg");
        this.item(GCItems.ARCH_GREY_SPAWN_EGG, "Arch Grey Spawn Egg");
        this.item(GCItems.SLIMELING_SPAWN_EGG, "Slimeling Spawn Egg");
    }

    protected void generateItemTagTranslations() {
        this.tag(GCItemTags.WRENCHES, "Wrenches");
        this.tag(GCItemTags.CUTS_CHEESE, "Cuts Cheese");

        this.tag(GCItemTags.THERMAL_HEAD, "Thermal Padding Helmets");
        this.tag(GCItemTags.THERMAL_CHEST, "Thermal Padding Chestpieces");
        this.tag(GCItemTags.THERMAL_PANTS, "Thermal Padding Pants");
        this.tag(GCItemTags.THERMAL_BOOTS, "Thermal Padding Boots");
        this.tag(GCItemTags.OXYGEN_MASKS, "Oxygen Masks");
        this.tag(GCItemTags.OXYGEN_GEAR, "Oxygen Gear");
        this.tag(GCItemTags.OXYGEN_TANKS, "Oxygen Tanks");
        this.tag(GCItemTags.ACCESSORIES, "Galacticraft Accessories");
        this.tag(GCItemTags.PARACHUTES, "Parachutes");
        this.tag(GCItemTags.FREQUENCY_MODULES, "Frequency Modules");
        this.tag(GCItemTags.SHIELD_CONTROLLERS, "Shield Controllers");

        this.tag(GCItemTags.ACID_RESISTANT, "Sulfuric Acid Resistant Items");

        this.tag(GCItemTags.GLASS_FLUID_PIPES, "Glass Fluid Pipes");
        this.tag(GCItemTags.STAINED_GLASS_FLUID_PIPES, "Stained Glass Fluid Pipes");
        this.tag(GCItemTags.SEALABLE_FLUID_PIPES, "Sealable Fluid Pipes");
        this.tag(GCItemTags.STAINED_SEALABLE_FLUID_PIPES, "Stained Sealable Fluid Pipes");

        this.tag(GCItemTags.FLAGS, "Flags");

        this.tag(GCItemTags.BATTERIES, "Batteries");

        this.tag(GCItemTags.SILICONS, "Silicon");
        this.tag(GCItemTags.OLIVINE_SHARDS, "Olivine Shards");
        this.tag(GCItemTags.LUNAR_SAPPHIRES, "Lunar Sapphires");

        this.tag(GCItemTags.ORE_BEARING_GROUND_MOON_ROCK, "Moon Rock Ore Bearing Ground");
        this.tag(GCItemTags.ORE_BEARING_GROUND_MOON_BASALT, "Moon Basalt Ore Bearing Ground");
        this.tag(GCItemTags.ORE_BEARING_GROUND_LUNASLATE, "Lunaslate Ore Bearing Ground");
        this.tag(GCItemTags.ORE_BEARING_GROUND_MARS_STONE, "Mars Stone Ore Bearing Ground");
        this.tag(GCItemTags.ORE_BEARING_GROUND_ASTEROID_ROCK, "Asteroid Rock Ore Bearing Ground");
        this.tag(GCItemTags.ORE_BEARING_GROUND_SOFT_VENUS_ROCK, "Soft Venus Rock Ore Bearing Ground");
        this.tag(GCItemTags.ORE_BEARING_GROUND_HARD_VENUS_ROCK, "Hard Venus Rock Ore Bearing Ground");

        this.tag(GCItemTags.ORES_IN_GROUND_MOON_ROCK, "Moon Rock Ores In Ground");
        this.tag(GCItemTags.ORES_IN_GROUND_MOON_BASALT, "Moon Basalt Ores In Ground");
        this.tag(GCItemTags.ORES_IN_GROUND_LUNASLATE, "Lunaslate Ores In Ground");
        this.tag(GCItemTags.ORES_IN_GROUND_MARS_STONE, "Mars Stone Ores In Ground");
        this.tag(GCItemTags.ORES_IN_GROUND_ASTEROID_ROCK, "Asteroid Rock Ores In Ground");
        this.tag(GCItemTags.ORES_IN_GROUND_SOFT_VENUS_ROCK, "Soft Venus Rock Ores In Ground");
        this.tag(GCItemTags.ORES_IN_GROUND_HARD_VENUS_ROCK, "Hard Venus Rock Ores In Ground");

        this.tag(GCItemTags.ALUMINUM_ORES, "Aluminum Ores");
        this.tag(GCItemTags.CHEESE_ORES, "Cheese Ores");
        this.tag(GCItemTags.DESH_ORES, "Desh Ores");
        this.tag(GCItemTags.LEAD_ORES, "Lead Ores");
        this.tag(GCItemTags.LUNAR_SAPPHIRE_ORES, "Lunar Sapphire Ores");
        this.tag(GCItemTags.METEORIC_IRON_ORES, "Meteoric Iron Ores");
        this.tag(GCItemTags.NIOBIUM_ORES, "Niobium Ores");
        this.tag(GCItemTags.OLIVINE_ORES, "Olivine Ores");
        this.tag(GCItemTags.SILICON_ORES, "Silicon Ores");
        this.tag(GCItemTags.SOLAR_ORES, "Solar Dust Ores");
        this.tag(GCItemTags.TIN_ORES, "Tin Ores");
        this.tag(GCItemTags.TITANIUM_ORES, "Titanium Ores");

        this.tag(GCItemTags.ALUMINUM_BLOCKS, "Aluminum Blocks");
        this.tag(GCItemTags.DESH_BLOCKS, "Desh Blocks");
        this.tag(GCItemTags.FERRONIOBIUM_BLOCKS, "Ferroniobium Blocks");
        this.tag(GCItemTags.LEAD_BLOCKS, "Lead Blocks");
        this.tag(GCItemTags.METEORIC_IRON_BLOCKS, "Meteoric Iron Blocks");
        this.tag(GCItemTags.NIOBIUM_BLOCKS, "Niobium Blocks");
        this.tag(GCItemTags.TIN_BLOCKS, "Tin Blocks");
        this.tag(GCItemTags.TITANIUM_BLOCKS, "Titanium Blocks");

        this.tag(GCItemTags.SILICON_BLOCKS, "Silicon Blocks");
        this.tag(GCItemTags.CHEESE_BLOCKS, "Cheese Blocks");
        this.tag(GCItemTags.LUNAR_SAPPHIRE_BLOCKS, "Lunar Sapphire Blocks");
        this.tag(GCItemTags.OLIVINE_BLOCKS, "Olivine Blocks");

        this.tag(GCItemTags.RAW_ALUMINUM_BLOCKS, "Raw Aluminum Blocks");
        this.tag(GCItemTags.RAW_DESH_BLOCKS, "Raw Desh Blocks");
        this.tag(GCItemTags.RAW_LEAD_BLOCKS, "Raw Lead Blocks");
        this.tag(GCItemTags.RAW_METEORIC_IRON_BLOCKS, "Raw Meteoric Iron Blocks");
        this.tag(GCItemTags.RAW_NIOBIUM_BLOCKS, "Raw Niobium Blocks");
        this.tag(GCItemTags.RAW_TIN_BLOCKS, "Raw Tin Blocks");
        this.tag(GCItemTags.RAW_TITANIUM_BLOCKS, "Raw Titanium Blocks");

        this.tag(GCItemTags.ALUMINUM_INGOTS, "Aluminum Ingots");
        this.tag(GCItemTags.BRONZE_INGOTS, "Bronze Ingots");
        this.tag(GCItemTags.DESH_INGOTS, "Desh Ingots");
        this.tag(GCItemTags.FERRONIOBIUM_INGOTS, "Ferroniobium Ingots");
        this.tag(GCItemTags.LEAD_INGOTS, "Lead Ingots");
        this.tag(GCItemTags.METEORIC_IRON_INGOTS, "Meteoric Iron Ingots");
        this.tag(GCItemTags.NIOBIUM_INGOTS, "Niobium Ingots");
        this.tag(GCItemTags.STEEL_INGOTS, "Steel Ingots");
        this.tag(GCItemTags.TIN_INGOTS, "Tin Ingots");
        this.tag(GCItemTags.TITANIUM_INGOTS, "Titanium Ingots");

        this.tag(GCItemTags.ALUMINUM_RAW_MATERIALS, "Raw Aluminum");
        this.tag(GCItemTags.DESH_RAW_MATERIALS, "Raw Desh");
        this.tag(GCItemTags.LEAD_RAW_MATERIALS, "Raw Lead");
        this.tag(GCItemTags.METEORIC_IRON_RAW_MATERIALS, "Raw Meteoric Iron");
        this.tag(GCItemTags.NIOBIUM_RAW_MATERIALS, "Raw Niobium");
        this.tag(GCItemTags.TIN_RAW_MATERIALS, "Raw Tin");
        this.tag(GCItemTags.TITANIUM_RAW_MATERIALS, "Raw Titanium");

        this.tag(GCItemTags.ALUMINUM_NUGGETS, "Aluminum Nuggets");
        this.tag(GCItemTags.DESH_NUGGETS, "Desh Nuggets");
        this.tag(GCItemTags.LEAD_NUGGETS, "Lead Nuggets");
        this.tag(GCItemTags.METEORIC_IRON_NUGGETS, "Meteoric Iron Nuggets");
        this.tag(GCItemTags.NIOBIUM_NUGGETS, "Niobium Nuggets");
        this.tag(GCItemTags.TIN_NUGGETS, "Tin Nuggets");
        this.tag(GCItemTags.TITANIUM_NUGGETS, "Titanium Nuggets");

        this.tag(GCItemTags.PLATES, "Metal Plates");
        this.tag(GCItemTags.ALUMINUM_PLATES, "Compressed Aluminum");
        this.tag(GCItemTags.BRONZE_PLATES, "Compressed Bronze");
        this.tag(GCItemTags.COPPER_PLATES, "Compressed Copper");
        this.tag(GCItemTags.DESH_PLATES, "Compressed Desh");
        this.tag(GCItemTags.FERRONIOBIUM_PLATES, "Compressed Ferroniobium");
        this.tag(GCItemTags.IRON_PLATES, "Compressed Iron");
        this.tag(GCItemTags.METEORIC_IRON_PLATES, "Compressed Meteoric Iron");
        this.tag(GCItemTags.NIOBIUM_PLATES, "Compressed Niobium");
        this.tag(GCItemTags.STEEL_PLATES, "Compressed Steel");
        this.tag(GCItemTags.TIN_PLATES, "Compressed Tin");
        this.tag(GCItemTags.TITANIUM_PLATES, "Compressed Titanium");
        this.tag(GCItemTags.HEAVY_DUTY_PLATES, "Heavy Duty Plates");
        this.tag(GCItemTags.TIER_1_HEAVY_DUTY_PLATES, "Tier 1 Heavy Duty Plates");
        this.tag(GCItemTags.TIER_2_HEAVY_DUTY_PLATES, "Tier 2 Heavy Duty Plates");
        this.tag(GCItemTags.TIER_3_HEAVY_DUTY_PLATES, "Tier 3 Heavy Duty Plates");

        this.tag(GCItemTags.DESH_RODS, "Desh Rods");
        this.tag(GCItemTags.STEEL_RODS, "Steel Rods");

        this.tag(GCItemTags.CANISTERS, "Canisters");
        this.tag(GCItemTags.COPPER_CANISTERS, "Copper Canisters");
        this.tag(GCItemTags.TIN_CANISTERS, "Tin Canisters");

        this.tag(GCItemTags.SOLAR_DUSTS, "Solar Dusts");
        this.tag(GCItemTags.NIOBIUM_OXIDE_DUSTS, "Niobium Oxide Dusts");

        this.tag(GCItemTags.CHEESE_FOODS, "Cheese Foods");
        this.tag(GCItemTags.CANNED_FOODS, "Canned Foods");
        this.tag(GCItemTags.UNCANNABLE_FOODS, "Uncannable Foods");

        this.tag(GCItemTags.BURGER_BUN_SEEDS, "Burger Bun Seeds");

        this.tag(GCItemTags.ROCKET_STORAGE_UPGRADE_ITEMS, "Rocket Storage Upgrade Items");

        this.tag(GCItemTags.EVOLVED_CREEPER_DROP_MUSIC_DISCS, "Evolved Creeper Music Disc Drops");

        this.tag(GCItemTags.SLABS, "Galacticraft Slabs");
        this.tag(GCItemTags.STAIRS, "Galacticraft Stairs");
        this.tag(GCItemTags.WALLS, "Galacticraft Walls");

        this.tag(GCItemTags.MOON_COBBLESTONES, "Moon Cobblestones");
        this.tag(GCItemTags.LUNASLATE_COBBLESTONES, "Lunaslate Cobblestones");
        this.tag(GCItemTags.MARS_COBBLESTONES, "Mars Cobblestones");

        this.tag(GCItemTags.ASTEROID_ROCKS, "Asteroid Rocks");

        this.tag(GCItemTags.DECORATION_BLOCKS, "Decoration Blocks");
        this.tag(GCItemTags.ALUMINUM_DECORATION_BLOCKS, "Aluminum Decoration Blocks");
        this.tag(GCItemTags.BRONZE_DECORATION_BLOCKS, "Bronze Decoration Blocks");
        this.tag(GCItemTags.COPPER_DECORATION_BLOCKS, "Copper Decoration Blocks");
        this.tag(GCItemTags.DARK_DECORATION_BLOCKS, "Dark Decoration Blocks");
        this.tag(GCItemTags.IRON_DECORATION_BLOCKS, "Iron Decoration Blocks");
        this.tag(GCItemTags.METEORIC_IRON_DECORATION_BLOCKS, "Meteoric Iron Decoration Blocks");
        this.tag(GCItemTags.STEEL_DECORATION_BLOCKS, "Steel Decoration Blocks");
        this.tag(GCItemTags.TIN_DECORATION_BLOCKS, "Tin Decoration Blocks");
        this.tag(GCItemTags.TITANIUM_DECORATION_BLOCKS, "Titanium Decoration Blocks");

        this.tag(GCItemTags.OIL_BUCKETS, "Oil Buckets");
        this.tag(GCItemTags.FUEL_BUCKETS, "Fuel Buckets");
        this.tag(GCItemTags.SULFURIC_ACID_BUCKETS, "Sulfuric Acid Buckets");
    }

    protected void generateFluidTagTranslations() {
        this.tag(GCFluidTags.OIL, "Galacticraft Oil");
        this.tag(GCFluidTags.OIL_COMMON, "Oil");
        this.tag(GCFluidTags.FUEL, "Galacticraft Fuel");
        this.tag(GCFluidTags.FUEL_COMMON, "Fuel");
        this.tag(GCFluidTags.SULFURIC_ACID, "Galacticraft Sulfuric Acid");
        this.tag(GCFluidTags.SULFURIC_ACID_COMMON, "Sulfuric Acid");
        this.tag(GCFluidTags.LIQUID_OXYGEN, "Liquid Oxygen");
        this.tag(GCFluidTags.LIQUID_HYDROGEN, "Galacticraft Liquid Hydrogen");
        this.tag(GCFluidTags.LIQUID_HYDROGEN_COMMON, "Liquid Hydrogen");
        this.tag(GCFluidTags.LIQUID_METHANE, "Galacticraft Liquid Methane");
        this.tag(GCFluidTags.LIQUID_METHANE_COMMON, "Liquid Methane");
        this.tag(GCFluidTags.MONOPROPELLANT, "Galacticraft Monopropellant");
        this.tag(GCFluidTags.MONOPROPELLANT_COMMON, "Monopropellant");
        this.tag(GCFluidTags.LIQUID_XENON, "Galacticraft Liquid Xenon");
        this.tag(GCFluidTags.LIQUID_XENON_COMMON, "Liquid Xenon");
        this.tag(GCFluidTags.OXYGEN, "Oxygen");
        this.tag(GCFluidTags.NON_BREATHABLE, "Non-Breathable Fluids");
        this.tag(GCFluidTags.FLUID_CANISTER_EXCLUSIONS, "Excluded from Fluid Canisters");
    }

    protected void generateGasTranslations() {
        this.add(Gas.ARGON, "Argon");
        this.add(Gas.CARBON_DIOXIDE, "Carbon Dioxide");
        this.add(Gas.CARBON_MONOXIDE, "Carbon Monoxide");
        this.add(Gas.DEUTERIUM, "Deuterium");
        this.add(Gas.HELIUM, "Helium");
        this.add(Gas.HELIUM_3, "Helium-3");
        this.add(Gas.HYDROGEN, "Hydrogen");
        this.add(Gas.HYDROGEN_DEUTERIUM_OXIDE, "Hydrogen Deuterium Oxide");
        this.add(Gas.IODINE, "Iodine");
        this.add(Gas.KRYPTON, "Krypton");
        this.add(Gas.METHANE, "Methane");
        this.add(Gas.NEON, "Neon");
        this.add(Gas.NITRIC_OXIDE, "Nitric Oxide");
        this.add(Gas.NITROGEN, "Nitrogen");
        this.add(Gas.NITROGEN_DIOXIDE, "Nitrogen Dioxide");
        this.add(Gas.NITROUS_OXIDE, "Nitrous Oxide");
        this.add(Gas.OXYGEN, "Oxygen");
        this.add(Gas.OZONE, "Ozone");
        this.add(Gas.SOLAR_VOLATILE_GAS, "Solar Volatile Gas");
        this.add(Gas.WATER_VAPOR, "Water Vapor");
        this.add(Gas.XENON, "Xenon");
    }

    protected void generateEntityTranslations() {
        this.entity(GCEntityTypes.ARCH_GREY, "Arch Grey");
        this.entity(GCEntityTypes.COMET_CUBE, "Comet Cube");
        this.entity(GCEntityTypes.EVOLVED_CREEPER, "Evolved Creeper");
        this.entity(GCEntityTypes.EVOLVED_ENDERMAN, "Evolved Enderman");
        this.entity(GCEntityTypes.EVOLVED_EVOKER, "Evolved Evoker");
        this.entity(GCEntityTypes.EVOLVED_PILLAGER, "Evolved Pillager");
        this.entity(GCEntityTypes.EVOLVED_SKELETON, "Evolved Skeleton");
        this.entity(GCEntityTypes.EVOLVED_SPIDER, "Evolved Spider");
        this.entity(GCEntityTypes.EVOLVED_VINDICATOR, "Evolved Vindicator");
        this.entity(GCEntityTypes.EVOLVED_WITCH, "Evolved Witch");
        this.entity(GCEntityTypes.EVOLVED_ZOMBIE, "Evolved Zombie");
        this.entity(GCEntityTypes.GAZER, "Gazer");
        this.entity(GCEntityTypes.GREY, "Grey");
        this.entity(GCEntityTypes.LANDER, "Lander");
        this.entity(GCEntityTypes.MOON_VILLAGER, "Moon Villager");
        this.add(GCEntityTypes.MOON_VILLAGER.getDescriptionId() + ".none", "Moon Villager");
        this.entity(GCEntityTypes.OLI_GRUB, "Oli Grub");
        this.entity(GCEntityTypes.PARACHEST, "Parachest");
        this.entity(GCEntityTypes.RUMBLER, "Rumbler");
        this.entity(GCEntityTypes.SLIMELING, "Slimeling");
        this.entity(GCEntityTypes.GRAPPLE, "Grapple Hook");
        this.entity(GCEntityTypes.THROWABLE_METEOR_CHUNK, "Meteor Chunk");
        this.add("chat.galacticraft.telepad.target", "Telepad Target: %s");
        this.add("chat.galacticraft.telepad.no_target", "Telepad has no target set.");
    }

    protected void generateBannerPatternTranslations() {
        for (DyeColor color : DyeColor.values()) {
            String normalized = TranslationProvider.normalizeName(color.getName());
            this.add(BannerPattern.ROCKET + "." + color.getName(), normalized + " Rocket");
            this.add(BannerPattern.ROCKET_INVERTED + "." + color.getName(), normalized + " Rocket Inverted");
            this.add(BannerPattern.ROCKET_SINISTER + "." + color.getName(), normalized + " Rocket Sinister");
            this.add(BannerPattern.ROCKET_SINISTER_INVERTED + "." + color.getName(), normalized + " Rocket Sinister Inverted");

            this.add(BannerPattern.CREEPER_SIDEWAYS + "." + color.getName(), normalized + " Sideways Creeper Charge");
            this.add(BannerPattern.FLOW_SIDEWAYS + "." + color.getName(), normalized + " Sideways Flow");
            this.add(BannerPattern.FLOWER_SIDEWAYS + "." + color.getName(), normalized + " Sideways Flower");
            this.add(BannerPattern.GLOBE_SIDEWAYS + "." + color.getName(), normalized + " Sideways Globe");
            this.add(BannerPattern.GUSTER_SIDEWAYS + "." + color.getName(), normalized + " Sideways Guster");
            this.add(BannerPattern.MOJANG_SIDEWAYS + "." + color.getName(), normalized + " Sideways Thing");
            this.add(BannerPattern.PIGLIN_SIDEWAYS + "." + color.getName(), normalized + " Sideways Snout");
            this.add(BannerPattern.SKULL_SIDEWAYS + "." + color.getName(), normalized + " Sideways Skull Charge");
        }
    }

    protected void generateCelestialBodyTranslations() {
        this.add(Galaxy.MILKY_WAY, "Milky Way");
        this.add(Galaxy.MILKY_WAY_DESCRIPTION, "");
        this.add(CelestialBody.SOL, "Sol");
        this.add(CelestialBody.SOL_DESC, "");
        this.add(CelestialBody.ASTEROID, "Asteroids");
        this.add(CelestialBody.ASTEROID_DESC, "");
        this.add(CelestialBody.EARTH, "Earth");
        this.add(CelestialBody.EARTH_DESC, "The Overworld");
        this.add(CelestialBody.JUPITER, "Jupiter");
        this.add(CelestialBody.JUPITER_DESC, "The undisputed titan of the Solar System, Jupiter is a colossal gas giant comprising over 317 Earth masses (1.898 x 10^27 kg). Rotating rapidly in just 9 hours and 55 minutes, its violent equatorial winds and ferocious Coriolis forces generate massive banded storm belts and anticyclonic vortices like the centuries-old Great Red Spot. Despite its vast volume, Jupiter exhibits an effective equatorial surface gravity of 2.36 g. Beneath a hyperbaric atmosphere of molecular hydrogen (89.8%) and helium (10.2%) laced with trace methane and ammonia, supercritical fluids transition under multi-megabar pressures into an immense liquid metallic hydrogen mantle. This superconducting sea powers a planetary dynamo 14 times stronger than Earth's, trapping lethal relativistic radiation belts above a diffuse, dissolved heavy-element core.");
        this.add(CelestialBody.MARS, "Mars");
        this.add(CelestialBody.MARS_DESC, "");
        this.add(CelestialBody.MERCURY, "Mercury");
        this.add(CelestialBody.MERCURY_DESC, "");
        this.add(CelestialBody.MOON, "Moon");
        this.add(CelestialBody.MOON_DESC, "");
        this.add(CelestialBody.NEPTUNE, "Neptune");
        this.add(CelestialBody.NEPTUNE_DESC, "The outermost major planet of the Solar System, Neptune is a dense, vivid ultramarine ice giant holding 17.1 Earth masses (1.024 x 10^26 kg) in a compact volume, resulting in an effective surface gravity of 1.14 g. Rotating once every 16 hours and 6 minutes, Neptune receives minimal solar irradiance yet radiates 2.6 times more internal heat than it absorbs from the Sun. This intense thermal engine fuels the most violent meteorology in the planetary system, driving supersonic retrograde winds exceeding 2,160 km/h and spawning massive anticyclonic Dark Spots across an atmosphere of hydrogen (80.0%), helium (19.0%), and methane (1.5%). In the abyss beneath high-altitude methane cirrus and frozen nitrogen ice lies a turbulent superionic volatile mantle, subject to extreme pyrolysis where carbon crystallizes into diamond hailstorms sinking toward a dense silicate-metal core.");
        this.add(CelestialBody.SATURN, "Saturn");
        this.add(CelestialBody.SATURN_DESC, "Crowned by an awe-inspiring ring system spanning thousands of kilometers of micronized water ice, Saturn is the Solar System's second-largest gas giant with a mass of 95.2 Earth masses (5.683 x 10^26 kg). Possessing the lowest mean density of any planet (0.687 g/cm^3), its rapid 10-hour and 33-minute rotation causes severe oblateness, reducing its effective equatorial surface gravity to a comfortable 0.916 g. Saturn's golden atmosphere consists primarily of molecular hydrogen (96.3%) and helium (3.3%), with upper layers depleted by deep helium phase separation. Within its interior, condensed helium droplets precipitate as continuous 'helium rain' through liquid metallic hydrogen, releasing gravitational potential energy that powers the planet's vast internal heat flux and drives perpetual jet streams, including the famous northern polar hexagon.");
        this.add(CelestialBody.URANUS, "Uranus");
        this.add(CelestialBody.URANUS_DESC, "A pale cyan ice giant rolling on its side with an extreme axial tilt of 97.8 degrees, Uranus revolves through 84-year orbital cycles while completing a retrograde sidereal rotation every 17 hours and 14 minutes. With a mass of 14.5 Earth masses (8.681 x 10^25 kg) and an effective equatorial gravity of 0.886 g, it harbors the coldest planetary atmosphere in the Solar System, plunging to a cryogenic 49 Kelvin (-224°C). Its atmosphere of molecular hydrogen (82.5%), helium (15.2%), and methane (2.3%) selectively absorbs red light to produce its serene aquamarine hue. Beneath toxic clouds of hydrogen sulfide ice lies a scalding, hyper-pressurized mantle of superionic water (Ice XVIII), where oxygen lattices and flowing protons generate an off-axis multipolar magnetic field, while thermal pyrolysis of methane generates torrential downpours of solid diamond rain.");
        this.add(CelestialBody.VENUS, "Venus");
        this.add(CelestialBody.VENUS_DESC, "");
        this.add(CelestialBody.PHOBOS, "Phobos");
        this.add(CelestialBody.PHOBOS_DESC, "The larger and innermost moon of Mars, Phobos skims just 6,000 km above the Martian surface, completing an orbit in 7 hours and 39 minutes. Scarred by the colossal Stickney impact basin and parallel tidal stress grooves, its low-gravity carbonaceous rubble-pile crust is rich in meteoric iron and primordial graphite.");
        this.add(CelestialBody.DEIMOS, "Deimos");
        this.add(CelestialBody.DEIMOS_DESC, "The smaller outer moon of Mars, Deimos orbits in a tranquil 30-hour cycle with microgravity of 0.012 g. Blanketed in smooth, dust-filled craters and fine silicate regolith, it serves as an ideal low-delta-V staging outpost rich in silicon and aluminum.");
        this.add(CelestialBody.IO, "Io");
        this.add(CelestialBody.IO_DESC, "The most volcanically active world in the Solar System, Io is relentlessly kneaded by Jupiter's immense tidal forces in a 1:2:4 orbital resonance with Europa and Ganymede. Yellow sulfur plains, active silicate calderas, and subterranean magma tubes yield rare palladium, sulfur, and titanium beneath a towering Jovian sky.");
        this.add(CelestialBody.EUROPA, "Europa");
        this.add(CelestialBody.EUROPA_DESC, "Encased in a fractured water-ice shell criss-crossed by reddish mineral lineae and jumbled chaos terrain, Europa hides a global salty liquid ocean beneath Y = 24 warmed by Jovian tidal flexing. Its dense cryogenic ice provides abundant deuterium feedstocks alongside deep silicate seabed minerals.");
        this.add(CelestialBody.GANYMEDE, "Ganymede");
        this.add(CelestialBody.GANYMEDE_DESC, "The largest moon in the Solar System and the only satellite known to generate its own intrinsic magnetosphere. Bright grooved sulci ridges, ancient dark cratered regions, and polar frost caps shimmer beneath magnetic auroras, concealing rich veins of niobium, titanium, and palladium.");
        this.add(CelestialBody.CALLISTO, "Callisto");
        this.add(CelestialBody.CALLISTO_DESC, "Orbiting outside Jupiter's fiercest radiation belts, Callisto is an ancient, heavily cratered ice-rock world dominated by the multi-ring Valhalla impact basin and towering ice peaks. Its low-radiation environment and abundant iron, aluminum, niobium, and water ice make it the premier staging base for the outer Solar System.");
        this.add(CelestialBody.TITAN, "Titan");
        this.add(CelestialBody.TITAN_DESC, "Saturn's largest moon and the only natural satellite in the Solar System with a dense 1.45-bar atmosphere of nitrogen (94.2%) and methane (5.65%). Under thick amber tholin haze at -179C, liquid methane seas carve channels across cryogenic water-ice bedrock and organic hydrocarbon dunes.");
        this.add(CelestialBody.ENCELADUS, "Enceladus");
        this.add(CelestialBody.ENCELADUS_DESC, "A brilliant, high-albedo icy moon of Saturn scarred by glowing south-polar Tiger Stripes cryovolcanic rifts that vent plumes from a warm, mineral-rich hydrothermal subsurface ocean.");
        this.add(CelestialBody.TITANIA, "Titania");
        this.add(CelestialBody.TITANIA_DESC, "Uranus's largest moon, riven by colossal Messina Chasmata tectonic fault canyons carved through frozen ice-silicate strata rich in Uranium and hexagonal Lonsdaleite.");
        this.add(CelestialBody.OBERON, "Oberon");
        this.add(CelestialBody.OBERON_DESC, "Uranus's outermost major moon, an ancient heavily cratered dark reddish world with towering impact breccia peaks and deep Uranium and Niobium veins.");
        this.add(CelestialBody.TRITON, "Triton");
        this.add(CelestialBody.TRITON_DESC, "Neptune's retrograde captured Kuiper Belt world at -235C, covered in dimpled cantaloupe terrain, nitrogen cryogeysers, Superionic Ice veins, and Xenon Clathrates.");
        this.add(CelestialBody.SATELLITE, "Satellite");
        this.add(CelestialBody.SATELLITES, "Satellites");
        this.add(CelestialBody.SATELLITE_DESC, "");
    }

    protected void generateBiomeTranslations() {
        this.add(GCBiomes.Moon.BASALTIC_MARE, "Basaltic Mare");
        this.add(GCBiomes.Moon.COMET_TUNDRA, "Comet Tundra");
        this.add(GCBiomes.Moon.LUNAR_HIGHLANDS, "Lunar Highlands");
        this.add(GCBiomes.Moon.LUNAR_LOWLANDS, "Lunar Lowlands");
        this.add(GCBiomes.SPACE, "Space");
        this.add(GCBiomes.Mars.MARS_FLAT, "Mars Flat");
        this.add(GCBiomes.Mars.MARS_CANYON, "Mars Canyon");
        this.add(GCBiomes.Mars.MARS_HIGHLANDS, "Mars Highlands");
        this.add(GCBiomes.Mars.MARS_IMPACT_BASIN, "Mars Impact Basin");
        this.add(GCBiomes.Mars.MARS_DUNE_SEA, "Mars Dune Sea");
        this.add(GCBiomes.Mars.MARS_THARSIS, "Mars Tharsis Volcanic Province");
        this.add(GCBiomes.Mars.MARS_POLAR_ICE_CAP, "Mars Polar Ice Cap");
        this.add(GCBiomes.Mars.MARS_LAVA_TUBES, "Mars Lava Tubes");
        this.add(GCBiomes.Mars.MARS_DEEP_CAVERNS, "Mars Deep Caverns");
        this.add(GCBiomes.Mars.MARS_ICE_CAVERNS, "Mars Subglacial Ice Caverns");
        this.add(GCBiomes.Venus.VENUS_FLAT, "Venus Flat");
        this.add(GCBiomes.Venus.VENUS_MOUNTAIN, "Venus Mountain");
        this.add(GCBiomes.Venus.VENUS_VALLEY, "Venus Valley");

        this.add(GCBiomes.Mercury.INTER_CRATER_PLAINS, "Inter-Crater Plains");
        this.add(GCBiomes.Mercury.SMOOTH_LAVA_PLAINS, "Smooth Lava Plains");
        this.add(GCBiomes.Mercury.CALORIS_BASIN, "Caloris Basin");
        this.add(GCBiomes.Mercury.CHAOTIC_TERRAIN, "Chaotic Terrain");
        this.add(GCBiomes.Mercury.POLAR_DARK_CRATERS, "Permanently Shadowed Polar Craters");

        this.add(GCBiomes.Mercury.COLOSSAL_LAVA_TUBES, "Colossal Lava Tubes");
        this.add(GCBiomes.Mercury.MEGABRECCIA_CAVERNS, "Megabreccia Caverns");
        this.add(GCBiomes.Mercury.TECTONIC_CHASMS, "Tectonic Chasms");
        this.add(GCBiomes.Mercury.MAGMA_DEPTHS, "Magma Depths");
        this.add(GCBiomes.Mercury.HOLLOW_LABYRINTH, "Volatile Hollow Labyrinth");

        this.add(GCBiomes.Jupiter.AMMONIA_PLAINS, "Ammonia Cloud Plains");
        this.add(GCBiomes.Jupiter.GREAT_RED_SPOT, "Great Red Spot Vortex");
        this.add(GCBiomes.Jupiter.SULFURIC_BELTS, "Sulfuric Storm Belts");
        this.add(GCBiomes.Jupiter.METALLIC_RIDGES, "Metallic Hydrogen Ridges");
        this.add(GCBiomes.Jupiter.POLAR_AURORA_CRATERS, "Polar Aurora Craters");
        this.add(GCBiomes.Jupiter.METALLIC_HYDROGEN_CAVERNS, "Metallic Hydrogen Caverns");
        this.add(GCBiomes.Jupiter.CYCLONIC_RIFTS, "Cyclonic Rifts");
        this.add(GCBiomes.Jupiter.CORE_MAGMA_DEPTHS, "Core Magma Depths");

        this.add(GCBiomes.Saturn.GOLDEN_HAZE_PLAINS, "Golden Haze Plains");
        this.add(GCBiomes.Saturn.HYDROCARBON_SEAS, "Hydrocarbon Seas");
        this.add(GCBiomes.Saturn.RING_SHADOW_HIGHLANDS, "Ring Shadow Highlands");
        this.add(GCBiomes.Saturn.AMMONIA_STORM_BANDS, "Ammonia Storm Bands");
        this.add(GCBiomes.Saturn.HEXAGON_POLAR_VORTEX, "Hexagon Polar Vortex");
        this.add(GCBiomes.Saturn.HELIUM_RAIN_CAVERNS, "Helium Rain Caverns");
        this.add(GCBiomes.Saturn.CRYSTALLINE_RING_TUBES, "Crystalline Ring Tubes");
        this.add(GCBiomes.Saturn.MANTLE_CORE_ABYSS, "Mantle Core Abyss");

        this.add(GCBiomes.Uranus.FROZEN_METHANE_PLAINS, "Frozen Methane Plains");
        this.add(GCBiomes.Uranus.MIRANDA_VERONA_CLIFFS, "Miranda Verona Cliffs");
        this.add(GCBiomes.Uranus.CRYO_GEYSER_BASIN, "Cryo-Geyser Basin");
        this.add(GCBiomes.Uranus.TILTED_POLAR_CAPS, "Tilted Polar Caps");
        this.add(GCBiomes.Uranus.RING_DEBRIS_BADLANDS, "Ring Debris Badlands");
        this.add(GCBiomes.Uranus.DIAMOND_MANTLE_CAVERNS, "Diamond Mantle Caverns");
        this.add(GCBiomes.Uranus.GLACIAL_FAULT_CHASMS, "Glacial Fault Chasms");
        this.add(GCBiomes.Uranus.SUPERIONIC_ICE_DEPTHS, "Superionic Ice Depths");

        this.add(GCBiomes.Neptune.AZURE_METHANE_PLAINS, "Azure Methane Plains");
        this.add(GCBiomes.Neptune.GREAT_DARK_SPOT, "Great Dark Spot");
        this.add(GCBiomes.Neptune.TRITON_NITROGEN_GEYSERS, "Triton Nitrogen Geysers");
        this.add(GCBiomes.Neptune.SUPERSONIC_WIND_RIDGES, "Supersonic Wind Ridges");
        this.add(GCBiomes.Neptune.CRYOGENIC_POLAR_ABYSS, "Cryogenic Polar Abyss");
        this.add(GCBiomes.Neptune.DIAMOND_RAIN_CAVERNS, "Diamond Rain Caverns");
        this.add(GCBiomes.Neptune.CRYO_MAGMA_TUBES, "Cryo-Magma Tubes");
        this.add(GCBiomes.Neptune.ABYSSAL_MANTLE_DEPTHS, "Abyssal Mantle Depths");

        this.add(GCBiomes.Phobos.STICKNEY_BASIN, "Stickney Basin");
        this.add(GCBiomes.Phobos.TIDAL_GROOVES, "Tidal Grooves");
        this.add(GCBiomes.Phobos.REGOLITH_HIGHLANDS, "Regolith Highlands");
        this.add(GCBiomes.Phobos.FRACTURE_CAVERNS, "Fracture Caverns");

        this.add(GCBiomes.Deimos.SMOOTH_PLAINS, "Smooth Plains");
        this.add(GCBiomes.Deimos.CRATER_SLOPES, "Crater Slopes");
        this.add(GCBiomes.Deimos.CORE_CAVERNS, "Core Caverns");

        this.add(GCBiomes.Io.SULFUR_PLAINS, "Sulfur Plains");
        this.add(GCBiomes.Io.VOLCANIC_CALDERA, "Volcanic Caldera");
        this.add(GCBiomes.Io.SILICATE_FLOWS, "Silicate Flows");
        this.add(GCBiomes.Io.MAGMA_TUBES, "Magma Tubes");

        this.add(GCBiomes.Europa.ICE_PLAINS, "Ice Plains");
        this.add(GCBiomes.Europa.LINEAE_RIDGES, "Lineae Ridges");
        this.add(GCBiomes.Europa.CHAOS_TERRAIN, "Chaos Terrain");
        this.add(GCBiomes.Europa.SUBSURFACE_OCEAN, "Subsurface Ocean");

        this.add(GCBiomes.Ganymede.SULCI_RIDGES, "Sulci Ridges");
        this.add(GCBiomes.Ganymede.DARK_REGIO, "Dark Regio");
        this.add(GCBiomes.Ganymede.POLAR_FROST, "Polar Frost");
        this.add(GCBiomes.Ganymede.ICE_CAVERNS, "Ice Caverns");

        this.add(GCBiomes.Callisto.CRATERED_PLAINS, "Cratered Plains");
        this.add(GCBiomes.Callisto.VALHALLA_RINGS, "Valhalla Rings");
        this.add(GCBiomes.Callisto.ICE_PEAKS, "Ice Peaks");
        this.add(GCBiomes.Callisto.ANCIENT_CAVERNS, "Ancient Caverns");
        this.add(GCBiomes.Titan.METHANE_SEAS, "Kraken Methane Seas");
        this.add(GCBiomes.Titan.THOLIN_DUNES, "Tholin Hydrocarbon Dunes");
        this.add(GCBiomes.Titan.ICE_HIGHLANDS, "Xanadu Ice Highlands");
        this.add(GCBiomes.Titan.CRYO_CAVERNS, "Titan Cryo-Caverns");

        this.add(GCBiomes.Enceladus.SNOW_PLAINS, "High-Albedo Snow Plains");
        this.add(GCBiomes.Enceladus.TIGER_STRIPES, "Tiger Stripes Cryovolcanic Rifts");
        this.add(GCBiomes.Enceladus.CRATERED_RIDGES, "Cratered Ice Ridges");
        this.add(GCBiomes.Enceladus.HYDROTHERMAL_OCEAN, "Enceladus Hydrothermal Ocean");

        this.add(GCBiomes.Titania.MESSINA_CHASMATA, "Messina Chasmata Canyons");
        this.add(GCBiomes.Titania.FROST_PLAINS, "Titania Frost Plains");
        this.add(GCBiomes.Titania.SCARP_HIGHLANDS, "Scarp Highlands");
        this.add(GCBiomes.Titania.FAULT_CAVERNS, "Tectonic Fault Caverns");

        this.add(GCBiomes.Oberon.RED_PLAINS, "Reddish Cratered Plains");
        this.add(GCBiomes.Oberon.IMPACT_PEAKS, "Oberon Impact Peaks");
        this.add(GCBiomes.Oberon.DARK_BASINS, "Carbon-Dark Basins");
        this.add(GCBiomes.Oberon.ANCIENT_CAVERNS, "Ancient Impact Caverns");

        this.add(GCBiomes.Triton.CANTALOUPE_TERRAIN, "Cantaloupe Terrain");
        this.add(GCBiomes.Triton.NITROGEN_GEYSERS, "Nitrogen Cryogeyser Fields");
        this.add(GCBiomes.Triton.POLAR_ICE_CAP, "Triton Nitrogen Polar Cap");
        this.add(GCBiomes.Triton.SUPERIONIC_CAVERNS, "Superionic Cryo-Caverns");
    }

    protected void generateChatTranslations() {
        this.add(Chat.BED_FAIL, "Uh oh, what if the oxygen runs out when I am asleep? I'll need a Cryogenic Chamber to sleep in space!");
        this.add(Chat.CHAMBER_HOT, "The chamber is way too hot right now! It needs %s seconds to cool down before I sleep again.");
        this.add(Chat.CHAMBER_OBSTRUCTED, "This cryogenic chamber is obstructed");
        this.add(Chat.CHAMBER_OCCUPIED, "This cryogenic chamber is occupied");
        this.add(Chat.CHAMBER_TOO_FAR_AWAY, "You may not rest now; the cryogenic chamber is too far away");
        this.add(Chat.ROCKET_WARNING, "Press again to launch.");

        this.add(Chat.CANNOT_EAT_IN_NO_ATMOSPHERE, "You can't eat that while holding your breath.");
        this.add(Chat.CANNOT_EAT_WITH_MASK, "You can't eat that while wearing a mask.");
        this.add(Chat.CANNOT_FEED_IN_NO_ATMOSPHERE, "You can't feed a pet that is holding its breath.");
        this.add(Chat.CANNOT_FEED_WITH_MASK, "You can't feed that to your pet while it is wearing a mask.");

        this.add(RegistryDebug.DUMP, "Dumped: %s");
        this.add(RegistryDebug.ID, "%s - %s: %s");

        this.add(SetOxygen.SUCCESS_MULTIPLE, "Set oxygen at blocks");
        this.add(SetOxygen.SUCCESS_SINGLE, "Set oxygen at block");
        this.add(SetOxygen.OXYGEN_EXISTS, "Oxygen exists at block");
        this.add(SetOxygen.NO_OXYGEN_EXISTS, "No oxygen at block");
        this.add(SetOxygen.FULL_OXYGEN, "Area is filled with oxygen");
        this.add(SetOxygen.PARTIAL_OXYGEN, "Area partially contains oxygen");
        this.add(SetOxygen.EMPTY_OXYGEN, "Area contains no oxygen");

        this.add(DimensionTp.SUCCESS_MULTIPLE, "Teleported %s entities to %s");
        this.add(DimensionTp.SUCCESS_SINGLE, "Teleported to %s");
        this.add(DimensionTp.INVALID_PACKET, "Invalid planet teleport packet received.");

        this.add(GcHouston.IN_OTHER_DIMENSION, "We cannot locate your signal! Are you sure you're in space?");
        this.add(GcHouston.CONFIRMATION, "Er, Houston, we have a problem... (Run this command again to confirm teleport)");
        this.add(GcHouston.IN_OVERWORLD, "I don't need to be rescued!");
        this.add(GcHouston.SUCCESS, "You have been rescued. Better luck next time...");

        this.deathBy(GCDamageTypes.CRASH_LANDING, "%s came in too hot");
        this.deathBy(GCDamageTypes.METEOR_STRIKE, "%s was struck by a meteor",
                "%s was struck by a meteor hurled by %s");
        this.deathBy(GCDamageTypes.OIL_BOOM, "%s tried to put out fire with a very flammable material",
                "%s tried to put out fire with a very flammable material while trying to escape %s");
        this.deathBy(GCDamageTypes.SUFFOCATION, "%s died from lack of oxygen",
                "%s ran out of oxygen while trying to escape %s");
        this.deathBy(GCDamageTypes.SULFURIC_ACID, "%s was dissolved by sulfuric acid",
                "%s was dissolved by sulfuric acid while trying to escape %s");
        this.deathBy(GCDamageTypes.VINE_POISON, "%s succumbed to the poison of some vines",
                "%s succumbed to the poison of some vines while trying to escape %s");
        this.deathBy(GCDamageTypes.HYPOTHERMIA, "%s froze in extreme planetary cold",
                "%s froze in extreme planetary cold while trying to escape %s");
        this.deathBy(GCDamageTypes.HYPERTHERMIA, "%s succumbed to extreme planetary heat",
                "%s succumbed to extreme planetary heat while trying to escape %s");
        this.deathBy(GCDamageTypes.DECOMPRESSION, "%s suffered explosive decompression in vacuum",
                "%s suffered explosive decompression while trying to escape %s");
        this.deathBy(GCDamageTypes.HYPERBARIC_CRUSH, "%s was crushed by hyperbaric atmospheric pressure",
                "%s was crushed by hyperbaric pressure while trying to escape %s");
        this.deathBy(GCDamageTypes.RADIATION, "%s received a lethal dose of ionizing radiation",
                "%s received a lethal dose of radiation while trying to escape %s");

    }

    protected void generateRocketPartTranslations() {
        this.rocketPart(GCRocketParts.TIER_1_BODY, "Basic Body");
        this.rocketPart(GCRocketParts.ADVANCED_CONE, "Advanced Cone");
        this.rocketPart(GCRocketParts.SLOPED_CONE, "Sloped Cone");
        this.rocketPart(GCRocketParts.TIER_1_CONE, "Basic Cone");
        this.rocketPart(GCRocketParts.TIER_1_ENGINE, "Basic Engine");
        this.rocketPart(GCRocketParts.TIER_1_FIN, "Basic Fins");
        this.rocketPart(GCRocketParts.STORAGE_UPGRADE, "Storage Upgrade");
        this.rocketPart(GCRocketParts.EXPLOSIVE_UPGRADE, "Explosive Upgrade");
    }

    protected void generateSmithingTranslations() {
        this.add(Misc.UPGRADE_TITANIUM_ADDITIONS_SLOT_DESCRIPTON, "Add Compressed Titanium");
        this.add(Misc.UPGRADE_TITANIUM_APPLIES_TO, "Desh Equipment");
        this.add(Misc.UPGRADE_TITANIUM_BASE_SLOT_DESCRIPTION, "Add desh armor, weapon, or tool");
        this.add(Misc.UPGRADE_TITANIUM_DESCRIPTION, "Titanium Upgrade");
        this.add(Misc.UPGRADE_TITANIUM_INGREDIENTS, "Compressed Titanium");
    }

    protected void generateSubtitleTranslations() {
        this.add(Subtitles.AIRLOCK_CLOSE, "Airlock closes");
        this.add(Subtitles.AIRLOCK_OPEN, "Airlock opens");
        this.add(Subtitles.AMBIENT_SCARYSCAPE, "Eerie noise");
        this.add(Subtitles.AMBIENT_SINGLE_DRIP, "Liquid drips");
        this.add(Subtitles.ASTROMINER, "Astrominer flies");
        this.add(Subtitles.CHEST_UNLOCK, "Chest unlocks");
        this.add(Subtitles.CIRCUIT_SCRITCH, "Circuit Fabricator scritches");
        this.add(Subtitles.MACHINE_BUZZ, "Machine buzzes");
        this.add(Subtitles.MACHINE_WHIR, "Machine whirs");
        this.add(Subtitles.METEOR_THROW, "Meteor Chunk flies");
        this.add(Subtitles.OXYGEN_FAN, "Oxygen Fan hums");
        this.add(Subtitles.PARACHUTE, "Parachute opens");
        this.add(Subtitles.ROCKET_IGNITE, "Rocket ignites");
        this.add(Subtitles.SLIMELING_DEATH, "Slimeling dies");
    }

    protected void generateTooltipTranslations() {
        // Block Descriptions
        this.blockDesc(GCBlocks.ADVANCED_SOLAR_PANEL, "A more efficient solar panel that rotates to face the sun.");
        this.blockDesc(GCBlocks.BASIC_SOLAR_PANEL, "Converts energy from the sun into electricity. Most effective at noon.");
        this.blockDesc(GCBlocks.CIRCUIT_FABRICATOR, "Fabricates the silicon wafers needed for more advanced machines.");
        this.blockDesc(GCBlocks.COAL_GENERATOR, "Burns coal and charcoal to generate electricity.");
        this.blockDesc(GCBlocks.COMPRESSOR, "Compresses ingots to create stronger materials. Requires furnace fuel to run.");
        this.blockDesc(GCBlocks.ELECTRIC_COMPRESSOR, "Compresses ingots to create stronger materials.");
        this.blockDesc(GCBlocks.ELECTRIC_FURNACE, "Uses electricity instead of fuel to smelt items.");
        this.blockDesc(GCBlocks.ELECTRIC_ARC_FURNACE, "A faster, electric blast furnace for smelting ores.");
        this.blockDesc(GCBlocks.ENERGY_STORAGE_MODULE, "Stores a large amount of energy.");
        this.blockDesc(GCBlocks.FOOD_CANNER, "Compresses several food items into a single can. Canned foods can be eaten while wearing an oxygen mask.");
        this.blockDesc(GCBlocks.FUEL_LOADER, "Loads fuel into a rocket placed on an adjacent launch pad.");
        this.blockDesc(GCBlocks.CARGO_LOADER, "Loads items into a rocket docked on an adjacent launch pad.");
        this.blockDesc(GCBlocks.CARGO_UNLOADER, "Unloads items from a rocket docked on an adjacent launch pad.");
        this.blockDesc(GCBlocks.LAUNCH_CONTROLLER, "Automates unmanned interplanetary rocket launches between linked launch pad frequencies with optional chunkloading.");
        this.blockDesc(GCBlocks.LANDING_PAD_TERMINAL, "Forms a standalone flat reinforced landing pad separate from the rocket assembly hangar, supporting named routing, refueling, cargo transfer, and re-launches.");
        this.blockDesc(GCBlocks.VEHICLE_PAD_TERMINAL, "Forms an automated 3x3 or 5x5 Vehicle Service & Charging Pad that recharges TRE batteries, unloads cargo, and repairs parked vehicles and Astro Miners to 100% integrity.");
        this.blockDesc(GCBlocks.GLOWSTONE_LANTERN, "Provides light, even in areas without oxygen.");
        this.blockDesc(GCBlocks.GLOWSTONE_TORCH, "Provides light, even in areas without oxygen.");
        this.blockDesc(GCBlocks.MOON_CHEESE_WHEEL, "Can be placed and eaten like a cake. Made with all-natural Moon cheese.");
        this.blockDesc(GCBlocks.OXYGEN_DECOMPRESSOR, "Empties oxygen tanks.");
        this.blockDesc(GCBlocks.OXYGEN_COLLECTOR, "Collects oxygen from nearby crops and trees.");
        this.blockDesc(GCBlocks.OXYGEN_DETECTOR, "Will emit a redstone signal when surrounded by oxygen.");
        this.blockDesc(GCBlocks.OXYGEN_COMPRESSOR, "Fills oxygen tanks.");
        this.blockDesc(GCBlocks.CRYOGENIC_GAS_PLANT, "3x2x2 Cryogenic Gas Plant. Extracts planetary atmospheres, liquefies gases into cryogenic rocket propellants & coolants (LOX, LH2, LCH4, LN2, LHe, LAr, LKr, LXe, N2O4), and fills pressurized gas tanks.");
        this.blockDesc(GCBlocks.OXYGEN_SEALER, "Fills an airtight room with oxygen to make it breathable.");
        this.blockDesc(GCBlocks.GRAVITY_NORMALIZER, "Generates an adjustable artificial gravity field (0.16g-2.00g) in Approximate Radius or Sealed Room mode with radius inversely proportional to gravity strength.");
        this.blockDesc(GCBlocks.STATION_CONTROLLER, "Orbital station command terminal for telemetry (orbit time, power, oxygen), station naming, team permissions, and public/private visibility.");
        this.blockDesc(GCBlocks.DOCKING_PORT, "Horizontal orbital docking collar for modular rockets with alignment beacons and corridor validation.");
        this.blockDesc(GCBlocks.OXYGEN_STORAGE_MODULE, "Stores a large amount of oxygen.");
        this.blockDesc(GCBlocks.PARACHEST, "Falls from the sky when you travel to certain planets, carrying your rocket, fuel, and cargo.");
        this.blockDesc(GCBlocks.REFINERY, "Refines crude oil into fuel used by rockets and vehicles.");
        this.blockDesc(GCBlocks.CRASHED_PROBE, "A damaged probe that landed on Venus. Salvageable for radioisotope parts.");
        this.blockDesc(GCBlocks.GEOTHERMAL_GENERATOR, "Harnesses geothermal energy from vapor spouts to generate electricity.");
        this.blockDesc(GCBlocks.REGOLITH_THERMAL_DESORBER, "Heats lunar and mercurian regolith above 700°C in vacuum to desorb solar volatile gases and recover titanium and silicon.");
        this.blockDesc(GCBlocks.ISOTOPIC_CENTRIFUGE, "Magnetically separates Helium-3 from solar volatile gas and enriched planetary ores using a superconducting coil.");
        this.blockDesc(GCBlocks.HELIUM3_FUSION_REACTOR, "3x3x3 multiblock aneutronic D-3He MHD fusion reactor controller generating 2,500-5,000 GJ/t cleanly with zero radiation.");
        this.blockDesc(GCBlocks.FUSION_CELL_SYNTHESIZER, "High-energy magnetic containment synthesizer that assembles sealed Helium-3 Fusion Cells.");
        this.blockDesc(GCBlocks.FUSION_REACTOR_CASING, "Niobium-titanium structural containment casing for the 3x3x3 Helium-3 Fusion Reactor torus.");
        this.blockDesc(GCBlocks.FUSION_MAGNET_COIL, "Nb3Sn superconducting toroidal field magnet required at the 4 corners and top/bottom core of the Helium-3 Fusion Reactor.");
        this.blockDesc(GCBlocks.FUSION_PLASMA_GLASS, "Sapphire-reinforced vacuum window for viewing the live MHD plasma core inside the Helium-3 Fusion Reactor.");

        this.add(Tooltip.CREATIVE_ONLY, "Creative Only");
        this.add(Tooltip.ENERGY_REMAINING, "Energy Remaining: %s");
        this.add(Tooltip.INFINITE, "Infinite");
        this.add(Tooltip.OXYGEN_REMAINING, "Oxygen Remaining: %s");
        this.add(Tooltip.PRESS_SHIFT, "Press LSHIFT for more information");
        this.add(Tooltip.STANDARD_WRENCH, "Rotates and configures various Galacticraft blocks.");
        this.add(Tooltip.TIME_UNTIL_COOL, "Time Until Cool: %s");
        this.add(Tooltip.SECONDS_UNIT, "%ss");
        this.add(Tooltip.INCORRECT_NUMBER_OF_SLOTS, "Incorrect number of slots in the workstation for this recipe.");

        this.add(Tooltip.FLUID_CANISTER_EMPTY, "Empty");
        this.add(Tooltip.FLUID_CANISTER_FLUID_INFO, "%s: %s");
        this.add(Tooltip.FLUID_CANISTER_LOX, "LOX");
        this.add(Tooltip.ATOMIC_BATTERY_OUTPUT, "Infinite Output: %s EU/t");
        this.add("tooltip.galacticraft.open_aerospace_manual", "Press [%s] to open in Aerospace Manual");
    }

    protected void generateConfigTranslations() {
        this.add(Config.TITLE, "Galacticraft Config");
        this.add(Config.RESET, "Reset");

        this.add(Config.CLIENT, "Client");
        this.add(Config.SQUARE_CANNED_FOOD, "Square Canned Food");
        this.add(Config.FLUID_CANISTER_CAPACITY, "Fluid Canister Capacity");
        this.add(Config.SKYBOX, "Skybox");
        this.add(Config.PLAYER, "Player");

        this.add(Config.COMMANDS, "Commands");
        this.add(Config.ENABLE_GC_HOUSTON, "Enable /gchouston");
        this.add(Config.MISC, "Misc");
        this.add(Config.CREATIVE, "Creative");
        this.add(Config.ENABLE_CREATIVE_GEARINV, "Enable Creative Gear Inventory");
        this.add(Config.DEBUG, "Debug");
        this.add(Config.DEBUG_LOGGING, "Debug Logging");
        this.add(Config.HIDE_ALPHA_WARNING, "Hide Alpha Warning");

        this.add(Config.ENERGY, "Energy");

        this.add(Config.WIRES, "Wires");
        this.add(Config.WIRE_ENERGY_TRANSFER_LIMIT, "Wire Transfer Limit/t");
        this.add(Config.HEAVY_WIRE_ENERGY_TRANSFER_LIMIT, "Heavy Wire Transfer Limit/t");

        this.add(Config.MACHINES, "Machines");
        this.add(Config.ENERGY_STORAGE_SIZE, "Default Machine Energy Storage Size");
        this.add(Config.ENERGY_STORAGE_MODULE_STORAGE_SIZE, "Energy Storage Module Energy Storage Size");
        this.add(Config.COAL_GENERATOR_ENERGY_PRODUCTION_RATE, "Coal Generator Energy Production Rate/t");
        this.add(Config.SOLAR_PANEL_ENERGY_PRODUCTION_RATE, "Solar Panel Energy Production Rate/t");
        this.add(Config.CIRCUIT_FABRICATOR_ENERGY_CONSUMPTION_RATE, "Circuit Fabricator Energy Consumption Rate/t");
        this.add(Config.ELECTRIC_COMPRESSOR_ENERGY_CONSUMPTION_RATE, "Electric Compressor Energy Consumption Rate/t");
        this.add(Config.ELECTRIC_FURNACE_ENERGY_CONSUMPTION_RATE, "Electric Furnace Energy Consumption Rate/t");
        this.add(Config.ELECTRIC_ARC_FURNACE_ENERGY_CONSUMPTION_RATE, "Electric Arc Furnace Energy Consumption Rate/t");
        this.add(Config.ELECTRIC_ARC_FURNACE_BONUS_CHANCE, "Electric Arc Furnace Bonus Chance");
        this.add(Config.OXYGEN_COLLECTOR_ENERGY_CONSUMPTION_RATE, "Oxygen Collector Energy Consumption Rate/t");
        this.add(Config.OXYGEN_COLLECTOR_PRODUCTION_LIMIT, "Oxygen Collector Production Limit/t");
        this.add(Config.OXYGEN_COMPRESSOR_ENERGY_CONSUMPTION_RATE, "Oxygen Compressor Energy Consumption Rate/t");
        this.add(Config.OXYGEN_DECOMPRESSOR_ENERGY_CONSUMPTION_RATE, "Oxygen Decompressor Energy Consumption Rate/t");
        this.add(Config.OXYGEN_SEALER_ENERGY_CONSUMPTION_RATE, "Oxygen Sealer Energy Consumption Rate/t");
        this.add(Config.OXYGEN_SEALER_OXYGEN_CONSUMPTION_RATE, "Oxygen Sealer Oxygen Consumption Rate/t");
        this.add(Config.MAX_SEALING_POWER, "Maximum Sealing Power");
        this.add(Config.REFINERY_ENERGY_CONSUMPTION_RATE, "Refinery Energy Consumption Rate/t");
        this.add(Config.FUEL_LOADER_ENERGY_CONSUMPTION_RATE, "Fuel Loader Energy Consumption Rate/t");
        this.add(Config.FOOD_CANNER_ENERGY_CONSUMPTION_RATE, "Food Canner Energy Consumption Rate/t");

        this.add(Config.LIFE_SUPPORT, "Life Support");
        this.add(Config.SMALL_OXYGEN_TANK_CAPACITY, "Small Oxygen Tank Capacity");
        this.add(Config.MEDIUM_OXYGEN_TANK_CAPACITY, "Medium Oxygen Tank Capacity");
        this.add(Config.LARGE_OXYGEN_TANK_CAPACITY, "Large Oxygen Tank Capacity");
        this.add(Config.PLAYER_OXYGEN_CONSUMPTION_RATE, "Player Oxygen Consumption Rate/t");
        this.add(Config.WOLF_OXYGEN_CONSUMPTION_RATE, "Wolf Oxygen Consumption Rate/t");
        this.add(Config.CAT_OXYGEN_CONSUMPTION_RATE, "Cat Oxygen Consumption Rate/t");
        this.add(Config.PARROT_OXYGEN_CONSUMPTION_RATE, "Parrot Oxygen Consumption Rate/t");
        this.add(Config.CANNOT_EAT_IN_NO_ATMOSPHERE, "Cannot Eat In No Atmosphere");
        this.add(Config.CANNOT_EAT_WITH_MASK, "Cannot Eat With Mask Except From Cans");

        this.add(Config.DIFFICULTY, "Difficulty");
        this.add(Config.DEFAULT_WORLD_DIFFICULTY, "Default World Difficulty");
        this.add(Config.DEFAULT_WORLD_DIFFICULTY_DESC, "Fallback Galacticraft survival profile (Easy, Normal, Hardcore) for newly created worlds.");
        this.add(Config.SHOW_DIFFICULTY_PROMPT, "Show Difficulty Prompt on New World");
        this.add(Config.SHOW_DIFFICULTY_PROMPT_DESC, "Automatically displays the Difficulty Selection screen the first time you join a new world.");
        this.add(Config.METEOR_SPAWN_MULTIPLIER, "Meteor Spawn Multiplier");
        this.add(Config.ENABLE_SPACE_STATION_CREATION, "Enable Space Station Creation");

        this.add(Config.DISABLED_DIMENSIONS, "Disabled Dimensions");
        this.add(Config.DISABLED_DIMENSIONS_DESC,
                "Dimensions listed here will not be loaded or generated when the world starts. " +
                        "Use IDs such as galacticraft:moon or galacticraft:venus. " +
                        "A server/world restart is required after changing this setting."
        );
        this.add(Config.DISABLED_CELESTIAL_SCREEN_DIMENSIONS, "Disabled Celestial Screen Dimensions");
        this.add(Config.DISABLED_CELESTIAL_SCREEN_DIMENSIONS_DESC,
                "Dimensions listed here will not be accessible via the celestial screen. " +
                        "Use IDs such as galacticraft:moon or galacticraft:venus. " +
                        "A server/world restart is required after changing this setting."
        );

        this.add(Config.SERVER, "Server");
        this.add(Config.SERVER_SIDE_DIMENSION, "Server Side Dimension Config");

        this.add(Keybindings.ROCKET_INVENTORY, "Open Rocket Inventory");
        this.add(Keybindings.OPEN_CELESTIAL_SCREEN, "Open Celestial Map");
    }

    protected void generateSpaceRaceTranslations() {
        this.add(SpaceRace.SPACE_RACE_MANAGER, "Space Race Manager");
        this.add(SpaceRace.ADD_PLAYERS, "Add Player(s)");
        this.add(SpaceRace.BACK, "Back");
        this.add(SpaceRace.BUTTON, "Space Race");
        this.add(SpaceRace.BUTTON_2, "Manager");
        this.add(SpaceRace.COMING_SOON, "Coming Soon™");
        this.add(SpaceRace.EXIT, "Exit");
        this.add(SpaceRace.GLOBAL_STATS, "Global Statistics");
        this.add(SpaceRace.REMOVE_PLAYERS, "Remove Player(s)");
        this.add(SpaceRace.SERVER_STATS, "Server Statistics");
        this.add(SpaceRace.FLAG_CONFIRM, "Use this team flag?");
        this.add(SpaceRace.FLAG_CONFIRM_MESSAGE, "");
        this.add(SpaceRace.CUSTOMIZE_FLAG, "Customize Flag");
        this.add(SpaceRace.DRAG_AND_DROP_FLAG, "Drag and drop an image to use as a flag");
        this.add(SpaceRace.TEAM_COLOR_1, "Change");
        this.add(SpaceRace.TEAM_COLOR_2, "Team");
        this.add(SpaceRace.TEAM_COLOR_3, "Color");
        this.add(SpaceRace.RED, "Red");
        this.add(SpaceRace.GREEN, "Green");
        this.add(SpaceRace.BLUE, "Blue");
    }

    protected void generateSolarPanelTranslations() {
        this.add(SolarPanel.ATMOSPHERIC_INTERFERENCE, "Atmospheric Interference: %s");
        this.add(SolarPanel.BLOCKED, "Blocked");
        this.add(SolarPanel.DAY, "Day");
        this.add(SolarPanel.MISSING_SOURCE, "Missing Light Source");
        this.add(SolarPanel.NIGHT, "Night");
        this.add(SolarPanel.OVERCAST, "Overcast");
        this.add(SolarPanel.LIGHT_SOURCE, "Light Source: ");
        this.add(SolarPanel.LIGHT_SOURCE_MOON, "Moon");
        this.add(SolarPanel.LIGHT_SOURCE_EARTH, "Earth");
        this.add(SolarPanel.LIGHT_SOURCE_NONE, "Unknown");
        this.add(SolarPanel.LIGHT_SOURCE_RAIN, "Sun (Overcast)");
        this.add(SolarPanel.LIGHT_SOURCE_SUN, "Sun");
        this.add(SolarPanel.LIGHT_SOURCE_THUNDER, "Sun (Stormy)");
        this.add(SolarPanel.STATUS, "Status: ");
        this.add(SolarPanel.STORMY, "Stormy");
        this.add(SolarPanel.STRENGTH, "Strength: %s");
    }

    protected void generateMachineStatusTranslations() {
        this.add(MachineStatus.GENERATING, "Generating");
        this.add(MachineStatus.NO_FUEL, "No Fuel");
        this.add(MachineStatus.WARMING_UP, "Warming Up");
        this.add(MachineStatus.COOLING_DOWN, "Cooling Down");
        this.add(MachineStatus.PARTIALLY_GENERATING, "Partially Generating");
        this.add(MachineStatus.NOT_GENERATING, "Not Generating");
        this.add(MachineStatus.BLOCKED, "Blocked");
        this.add(MachineStatus.FABRICATING, "Fabricating");
        this.add(MachineStatus.COMPRESSING, "Compressing");
        this.add(MachineStatus.SMELTING, "Smelting");
        this.add(MachineStatus.NOT_ENOUGH_OXYGEN, "Not Enough Oxygen");
        this.add(MachineStatus.COLLECTING, "Collecting");
        this.add(MachineStatus.COMPRESSING_OXYGEN, "Compressing");
        this.add(MachineStatus.COMPRESSING_GAS, "Compressing Gas");
        this.add(MachineStatus.NOT_ENOUGH_GAS, "Not Enough Gas");
        this.add(MachineStatus.MISSING_GAS_TANK, "Missing Gas Tank");
        this.add(MachineStatus.INCOMPATIBLE_GAS, "Incompatible Gas");
        this.add(MachineStatus.DECOMPRESSING, "Decompressing");
        this.add(MachineStatus.OXYGEN_DETECTED, "Oxygen Detected");
        this.add(MachineStatus.NO_OXYGEN_DETECTED, "No Oxygen Detected");
        this.add(MachineStatus.MISSING_OXYGEN_TANK, "Missing Oxygen Tank");
        this.add(MachineStatus.OXYGEN_TANK_FULL, "Oxygen Tank Full");
        this.add(MachineStatus.EMPTY_OXYGEN_TANK, "Empty Oxygen Tank");
        this.add(MachineStatus.ALREADY_SEALED, "Already Sealed");
        this.add(MachineStatus.AREA_TOO_LARGE, "Area Too Large");
        this.add(MachineStatus.SEALED, "Sealed");
        this.add(MachineStatus.REPRESSURIZING, "Repressurizing");
        this.add(MachineStatus.SEAL_LEAKING, "Hull Breach");
        this.add(MachineStatus.SEAL_CONTAMINATED, "Contaminated");
        this.add(MachineStatus.REFINING, "Refining");
        this.add(MachineStatus.MISSING_OIL, "Missing Oil");
        this.add(MachineStatus.FUEL_TANK_FULL, "Fuel Tank Full");
        this.add(MachineStatus.PREPARING, "Preparing");
        this.add(MachineStatus.LOADING, "Loading");
        this.add(MachineStatus.NOT_ENOUGH_FUEL, "Not Enough Fuel");
        this.add(MachineStatus.NO_ROCKET, "No Rocket");
        this.add(MachineStatus.ROCKET_IS_FULL, "Rocket Is Full");
        this.add(MachineStatus.LOADING_CARGO, "Loading Cargo");
        this.add(MachineStatus.UNLOADING_CARGO, "Unloading Cargo");
        this.add(MachineStatus.NO_ITEMS, "No Items");
        this.add(MachineStatus.INVENTORY_FULL, "Inventory Full");
        this.add(MachineStatus.ROCKET_EMPTY, "Rocket Empty");
        this.add(MachineStatus.LAUNCH_CONTROLLER_READY, "Ready");
        this.add(MachineStatus.LAUNCH_CONTROLLER_LAUNCHING, "Launching");
        this.add(MachineStatus.NO_LAUNCH_PAD, "No Launch Pad");
        this.add(MachineStatus.FREQUENCY_CONFLICT, "Frequency Conflict");
        this.add(MachineStatus.INVALID_DESTINATION, "Invalid Destination");
        this.add(MachineStatus.CANNING, "Canning");
        this.add(MachineStatus.TRANSFERRING_CAN, "Transferring Can");
        this.add(MachineStatus.NO_FOOD, "No Food");
        this.add(MachineStatus.MISSING_EMPTY_CAN, "Missing Empty Can");
        this.add(MachineStatus.DESORBING, "Desorbing Volatiles");
        this.add(MachineStatus.SEPARATING, "Separating Isotopes");
        this.add(MachineStatus.FUSING, "MHD Fusion Active");
        this.add(MachineStatus.FUSING_CRYO, "MHD Fusion (<2K Cryo)");
        this.add(MachineStatus.SYNTHESIZING_FUSION_CELL, "Synthesizing Fusion Cell");
        this.add(MachineStatus.MISSING_COIL, "Missing Superconducting Coil");
        this.add(MachineStatus.MISSING_FUSION_FUEL, "Missing D / 3He Gas");
        this.add(MachineStatus.GAS_TANK_FULL, "Gas Tank Full");
        this.add(MachineStatus.MAGNETIC_QUENCH_SAFE, "Quench-Safe Shutdown");
        this.add(MachineStatus.MULTIBLOCK_INCOMPLETE, "Torus Structure Incomplete");
        this.add(MachineStatus.SPINNING_UP, "Spinning Up Rotor");
        this.add(MachineStatus.IGNITING_PLASMA, "Igniting MHD Plasma");
        this.add(MachineStatus.EVACUATING_CHAMBER, "Evacuating Vacuum Chamber");
        this.add(MachineStatus.INFUSING, "Metallurgic Infusing");
        this.add(MachineStatus.MISSING_INFUSION_AGENT, "Missing Infusion Agent");
        this.add(MachineStatus.LEACHING, "Acid Leaching Ore");
        this.add(MachineStatus.MISSING_LEACHING_FLUID, "Missing Leaching Fluid");
        this.add(MachineStatus.PRESSURIZING, "Pressurizing Autoclave");
        this.add(MachineStatus.CURING, "Curing Aerospace Composite");
        this.add(MachineStatus.ELECTROLYZING, "Electrolyzing Propellants");
        this.add(MachineStatus.PURIFYING, "Purifying Water (ECLSS)");
        this.add(MachineStatus.MISSING_FILTER, "Filter Cartridge Required");
        this.add(MachineStatus.WATER_TANK_FULL, "Pure Water Tank Full");
        this.add(MachineStatus.NO_FEEDSTOCK, "No Ice or Fluid Feedstock");
        this.add(MachineStatus.MISSING_FEEDSTOCK, "Missing Water / Ice");
        this.add(MachineStatus.FRACTIONATING, "Fractionating Atmosphere");
        this.add(MachineStatus.NO_ATMOSPHERE, "No Atmosphere (Vacuum)");
        this.add(MachineStatus.HEATING_CATALYST, "Heating Catalyst Bed");
        this.add(MachineStatus.SYNTHESIZING, "Synthesizing Propellant");
        this.add(MachineStatus.MISSING_CATALYST, "Missing Nb / Pd Catalyst");
        this.add(MachineStatus.REFURBISHING, "Refurbishing Rocket Part");
        this.add(MachineStatus.APPLYING_COATING, "Applying Protective Coating");
        this.add(MachineStatus.PART_ALREADY_NOMINAL, "Part Already 100% Nominal");
        this.add(MachineStatus.RESEARCHING, "Prototyping & Researching");
        this.add(MachineStatus.MISSING_SPECIMEN, "Insert Research Specimen");
        this.add(MachineStatus.OBSERVING_SKY, "Tracking Orbital Ephemeris");
        this.add(MachineStatus.SKY_OBSTRUCTED, "Sky View Obstructed");
        this.add(MachineStatus.WAITING_FOR_NIGHT, "Waiting for Night Sky");
        this.add(MachineStatus.ATMOSPHERE_TOO_DENSE, "Atmosphere Too Dense");
        this.add(MachineStatus.ANALYZING_SPECIMEN, "Running Mass Spectroscopy");
        this.add(MachineStatus.RUNNING_ENV_TEST, "Running Environmental Stress Test");
        this.add(MachineStatus.MICROGRAVITY_SYNTHESIS, "Microgravity Synthesis (0.0G)");
        this.add(MachineStatus.GRAVITY_TOO_HIGH, "Gravity Too High (Requires 0.0G)");
        this.add(MachineStatus.UPLINK_ACTIVE, "Interplanetary Uplink Active");
        this.add(MachineStatus.MISSING_FREQUENCY_MODULE, "Missing Frequency Module");
    }

    protected void generateCelestialSelectionTranslations() {
        this.add(CelestialSelection.BACK, "Back");
        this.add(CelestialSelection.CANCEL, "Cancel");
        this.add(CelestialSelection.CATALOG, "Catalog");
        this.add(CelestialSelection.LAUNCH, "Launch");
        this.add(CelestialSelection.RENAME, "Rename");
        this.add(CelestialSelection.TIER, "Tier %s");
        this.add(CelestialSelection.ASSIGN_NAME, "Assign Name");
        this.add(CelestialSelection.APPLY, "Apply");
        this.add(CelestialSelection.EXIT, "Exit");
        this.add(CelestialSelection.SELECT_SS, "Select Space Station");
        this.add(CelestialSelection.SS_OWNER, "Space Station Owner");
        this.add(CelestialSelection.CAN_CREATE_SPACE_STATION, "A Space Station can be created here!");
        this.add(CelestialSelection.CANNOT_CREATE_SPACE_STATION, "Cannot Create Space Station");
        this.add(CelestialSelection.CREATE_SPACE_STATION, "Create");
        this.add(CelestialSelection.SPACE_STATION_LIMIT_REACHED, "Orbital limit reached (%s/%s)");
        this.add(CelestialSelection.SPACE_STATION_LIMIT_MAX, "Limit: %s/%s");
        this.add(CelestialSelection.DAY_NIGHT_CYCLE, "Day/Night Cycle");
        this.add(CelestialSelection.SURFACE_GRAVITY, "Surface Gravity");
        this.add(CelestialSelection.SURFACE_COMPOSITION, "Surface Composition");
        this.add(CelestialSelection.ATMOSPHERE, "Atmosphere");
        this.add(CelestialSelection.MEAN_SURFACE_TEMP, "Mean Surface Temp.");
        this.add(CelestialSelection.CLICK_AGAIN, "Click again to zoom");
        this.add(CelestialSelection.CLICK_AGAIN_MOONS, "Click again to zoom (view moons)");
        this.add(CelestialSelection.CLICK_AGAIN_SATELLITES, "Click again to zoom (view satellites)");
        this.add(CelestialSelection.CLICK_AGAIN_MOONS_AND_SATELLITES, "Click again to zoom (view moons & satellites)");
        this.add(CelestialSelection.DISABLED, "Disabled");
    }

    protected void generateUiTranslations() {
        this.add(Ui.CONE, "Cone");
        this.add(Ui.BODY, "Body");
        this.add(Ui.FINS, "Fins");
        this.add(Ui.BOOSTER, "Booster");
        this.add(Ui.ENGINE, "Engine");
        this.add(Ui.UPGRADE, "Upgrade");
        this.add(Ui.COLOR, "Color");

        this.add(Ui.AIRLOCK_REDSTONE_SIGNAL, "Opens on Redstone Signal");
        this.add(Ui.AIRLOCK_OWNER, "%s's Airlock Controller");
        this.add(Ui.ALPHA_WARNING_1, "Galacticraft is currently in ALPHA.");
        this.add(Ui.ALPHA_WARNING_2, "Please report all issues you find.");
        this.add(Ui.ALPHA_WARNING_3, "Press [ESC] or click to continue.");
        this.add(Ui.ALPHA_WARNING_HEADER, "WARNING");

        this.add(Ui.COLLECTING, "Collecting: %s/t");
        this.add(Ui.CURRENT_OXYGEN, "Oxygen: %s");
        this.add(Ui.GJT, "%s gJ/t");
        this.add(Ui.MILLIBUCKETS, "mB");
        this.add(Ui.MAX_OXYGEN, "Maximum Oxygen: %s");
        this.add(Ui.DETECTOR_MODE, "Current Mode: %s");
        this.add(Ui.DETECTOR_AND, "AND");
        this.add(Ui.DETECTOR_OR, "OR");
        this.add(Ui.UPGRADE_PCB_TITLE, "Upgrades");
        this.add(Ui.UPGRADE_BAY_SPEED, "Speed");
        this.add(Ui.UPGRADE_BAY_EFFICIENCY, "Efficiency");
        this.add(Ui.UPGRADE_BAY_CAPACITY, "Capacity");
        this.add(Ui.UPGRADE_BAY_STABILIZER, "Stabilizer");
        this.add(Ui.UPGRADE_BAY_EMPTY, "ZIF Expansion Socket (Empty)");
        this.add(Ui.OUTPUT_LABEL, "OUT");
        this.add(Ui.SOLAR_TRACKER_MPPT, "MPPT");
        this.add(Ui.SOLAR_TRACKER_FIXED, "FIXED");
        this.add(Ui.REFINERY_REFINING, "REFINING");
        this.add(Ui.REFINERY_IDLE, "IDLE");
        this.add(Ui.FUSION_SYNTH_PROGRESS, "CONFINING %s%% • %s gJ/t");
        this.add(Ui.FUSION_SYNTH_STANDBY, "CONFINEMENT STANDBY");
        this.add("ui.galacticraft.part_assembler.locked_part_admin", "[R&D] Part family '%s' is locked by server administration.");
        this.add("commands.galacticraft.admin.research.unknown_node", "Unknown research node: %s");
        this.add("commands.galacticraft.admin.research.unlocked_node", "Unlocked research node: %s");
        this.add("commands.galacticraft.admin.research.locked_node", "Locked research node: %s");
        this.add("commands.galacticraft.admin.research.unlocked_all", "Unlocked all research nodes (%s updated).");
        this.add("commands.galacticraft.admin.research.locked_all", "Locked all research nodes (%s updated).");
        this.add("commands.galacticraft.admin.research.unlocked_era", "Unlocked Era 1-%s research nodes (%s updated).");
        this.add("commands.galacticraft.admin.research.locked_era", "Locked Era %s-6 research nodes (%s updated).");
        this.add("commands.galacticraft.admin.research.status", "R&D Status: %s/%s nodes | SP: %s | Domains: %s | Part Overrides (+%s / -%s)");
        this.add("commands.galacticraft.admin.part.unknown_family", "Unknown rocket part family: %s");
        this.add("commands.galacticraft.admin.part.unlocked", "Unlocked rocket part family: %s");
        this.add("commands.galacticraft.admin.part.locked", "Locked rocket part family: %s");
        this.add("commands.galacticraft.admin.part.unlocked_all", "Unlocked all rocket part families (%s updated).");
        this.add("commands.galacticraft.admin.part.locked_all", "Locked all rocket part families (%s updated).");
        this.add("commands.galacticraft.admin.science.unknown_pool", "Unknown science pool: %s (expected sp, all, thermodynamics, cryogenics, structures, electromagnetism, or nuclear_plasma)");
        this.add("commands.galacticraft.admin.science.added_sp", "Added +%s SP (total: %s SP).");
        this.add("commands.galacticraft.admin.science.added_domain", "Added +%s %s points (total: %s).");
        this.add("commands.galacticraft.admin.science.added_all", "Added +%s SP and +%s points to all 5 scientific domains.");
        this.add("ui.galacticraft.rd_terminal.cost", "Cost: %s");
        this.add("ui.galacticraft.rd_terminal.milestone", "Milestone: %s");
        this.add("ui.galacticraft.rd_terminal.zoom_hint", "%s NODES • ZOOM %s%% • DRAG / SCROLL");
        this.add("ui.galacticraft.rd_terminal.no_archives", "No scientific reports recorded yet.");
        this.add("ui.galacticraft.rd_terminal.no_archives_hint", "Complete experiments in Telescope, Bench, Geo, Env, or 0G labs.");
        this.add("ui.galacticraft.rd_terminal.atlas_captures", "OBSERVATORY TELESCOPE CAPTURES (%s DISCOVERIES)");
        this.add("ui.galacticraft.rd_terminal.gravity", "GRAVITY");
        this.add("ui.galacticraft.rd_terminal.temp", "TEMP.");
        this.add("ui.galacticraft.rd_terminal.solar_day", "SOLAR DAY");
        this.add("ui.galacticraft.rd_terminal.atmosphere", "ATMOSPHERE");
        this.add("ui.galacticraft.rd_terminal.signal_lat", "SIGNAL / LAT.");
        this.add("ui.galacticraft.rd_terminal.active_relays", "ACTIVE RELAYS");
        this.add("ui.galacticraft.rd_terminal.science_label", "SCIENCE: %s");
        this.add("ui.galacticraft.rd_terminal.sync_data", "SYNC DATA");
        this.add("ui.galacticraft.rd_terminal.status_unlocked", "✓ UNLOCKED");
        this.add("ui.galacticraft.rd_terminal.status_ready", "● READY TO RESEARCH");
        this.add("ui.galacticraft.rd_terminal.status_locked", "LOCKED");
        this.add("ui.galacticraft.rd_terminal.unlocks_header", "UNLOCKS:");
        this.add("ui.galacticraft.rd_terminal.btn_researched", "RESEARCHED ✓");
        this.add("ui.galacticraft.rd_terminal.btn_research", "RESEARCH NODE");
        this.add("ui.galacticraft.rd_terminal.btn_requirements", "REQUIREMENTS");
        this.add("ui.galacticraft.rd_terminal.btn_etch", "ETCH SCHEMATIC");
        this.add("research.galacticraft.milestone.none", "None");
        for (var entry : dev.galacticraft.mod.research.ResearchMilestone.allDefaultLabels().entrySet()) {
            this.add(dev.galacticraft.mod.research.ResearchMilestone.translationKey(entry.getKey()), entry.getValue());
        }
        for (var node : dev.galacticraft.mod.research.ResearchCatalog.allNodes()) {
            this.add(node.titleTranslationKey(), node.title());
            this.add(node.summaryTranslationKey(), node.summary());
        }
        this.add(Ui.LAUNCH_CONTROLLER_LOCAL_FREQ, "Loc:");
        this.add(Ui.LAUNCH_CONTROLLER_DEST_FREQ, "Dst:");
        this.add(Ui.LAUNCH_CONTROLLER_AUTO_LAUNCH, "Auto: %s");
        this.add(Ui.LAUNCH_CONTROLLER_CHUNK_LOAD, "Chunk: %s");
        this.add(Ui.LAUNCH_CONTROLLER_LAUNCH_NOW, "LAUNCH");
        this.add(Ui.LAUNCH_CONTROLLER_FREQ_CONFLICT, "FREQ CONFLICT");
        this.add(Ui.LAUNCH_CONTROLLER_DEST_OK, "DEST #%s OK");
        this.add(Ui.LAUNCH_CONTROLLER_DEST_MISSING, "NO DEST #%s");
        this.add(Ui.LAUNCH_CONTROLLER_ORBIT_HOLD, "SET DEST FREQ");
        this.add(Ui.LAUNCH_MODE_INSTANT, "Instant");
        this.add(Ui.LAUNCH_MODE_CARGO_UNLOADED, "Cargo Empty");
        this.add(Ui.LAUNCH_MODE_CARGO_FULL, "Cargo Full");
        this.add(Ui.LAUNCH_MODE_ROCKET_FUELED, "Rocket Fueled");
        this.add(Ui.LAUNCH_MODE_TEN_SECOND_DELAY, "10s Delay");
        this.add(Ui.LAUNCH_MODE_THIRTY_SECOND_DELAY, "30s Delay");
        this.add(Ui.LAUNCH_MODE_ONE_MINUTE_DELAY, "1m Delay");
        this.add(Ui.LAUNCH_MODE_FIVE_MINUTE_DELAY, "5m Delay");
        this.add(Ui.LAUNCH_MODE_CUSTOM_DELAY, "Timer: %s");
        this.add(Ui.LAUNCH_MODE_REDSTONE_SIGNAL, "Redstone");
        this.add(Ui.LANDING_PAD_NAME, "Name:");
        this.add(Ui.LANDING_PAD_FORM, "Form Pad");
        this.add(Ui.LANDING_PAD_DISASSEMBLE, "Unlink Pad");
        this.add(Ui.LANDING_PAD_WAITING, "Landing pad ready — awaiting rocket");
        this.add(Ui.LANDING_PAD_UNFORMED_HINT, "Pick size & click Form Pad");
        this.add(Ui.MACHINE_STATUS, "Status: %s");
        this.add(Ui.OXYGEN_TANK_1_LEVEL, "Oxygen Tank 1: %s");
        this.add(Ui.OXYGEN_TANK_2_LEVEL, "Oxygen Tank 2: %s");
        this.add(Ui.OXYGEN_WARNING, "WARNING");
        this.add("ui.galacticraft.orbital_boundary_warning", "Approaching orbital station perimeter — stay within 160m");
        this.add("ui.galacticraft.orbital_boundary_return", "Orbital safety tether active — returning toward station core");
        this.add("ui.galacticraft.gravity_normalizer.mode.approximate_radius", "Approx. Radius");
        this.add("ui.galacticraft.gravity_normalizer.mode.sealed_flood_fill", "Sealed Room");
        this.add("ui.galacticraft.gravity_normalizer.preview_on", "Grid: ON");
        this.add("ui.galacticraft.gravity_normalizer.preview_off", "Grid: OFF");
        this.add("ui.galacticraft.station_core_required", "Launch a Space Station Core Module in your rocket cargo bay to deploy a station!");
        this.add("ui.galacticraft.station_limit_reached", "Orbital limit reached: maximum %s space stations per celestial body!");
        this.add("ui.galacticraft.docking_port.ready", "Docking Port (%s): Ready — Approach corridor clear");
        this.add("ui.galacticraft.docking_port.approaching", "Docking Port (%s): Spacecraft on approach");
        this.add("ui.galacticraft.docking_port.docked", "Docking Port (%s): Hard capture confirmed");
        this.add("ui.galacticraft.docking_port.obstructed", "Docking Port (%s): Approach corridor obstructed!");
        this.add("ui.galacticraft.docking_port.boarded", "[DOCKED] Boarded spacecraft — press U / Space to undock or Shift to disembark");
        this.add("ui.galacticraft.docking_port.rocket_full", "Docked spacecraft has no free crew seats!");
        this.add("ui.galacticraft.station_controller.locked", "TERMINAL LOCKED");
        this.add("ui.galacticraft.station_controller.no_power", "No Power");
        this.add("ui.galacticraft.station_controller.insert_battery", "Insert Battery or Wire");
        this.add("ui.galacticraft.station_controller.not_in_station", "Not in Orbital Station");
        this.add("ui.galacticraft.station_controller.no_permission", "Only station owner or team members can modify settings!");
        this.add("ui.galacticraft.station_controller.player_not_found", "Player '%s' not found!");
        this.add("ui.galacticraft.station_controller.tab.info", "INFO");
        this.add("ui.galacticraft.station_controller.tab.config", "CONFIG");
        this.add("ui.galacticraft.station_controller.tab.team", "TEAM");
        this.add("ui.galacticraft.station_controller.orbit_time", "Orbit: %s");
        this.add("ui.galacticraft.station_controller.owner", "Owner: %s");
        this.add("ui.galacticraft.station_controller.save", "Save");
        this.add("ui.galacticraft.station_controller.visibility_public", "Visibility: PUBLIC");
        this.add("ui.galacticraft.station_controller.visibility_private", "Visibility: PRIVATE");
        this.add("ui.galacticraft.station_controller.read_only", "Read-only access");
        this.add("ui.galacticraft.station_controller.player_hint", "Player name...");
        this.add("ui.galacticraft.station_controller.no_team", "No trusted players");
        this.add("ui.galacticraft.station_controller.team_count", "Team members: %s");
        this.add("ui.galacticraft.station_controller.destroy", "Destroy Station");
        this.add("ui.galacticraft.station_controller.destroy_title", "DESTROY STATION?");
        this.add("ui.galacticraft.station_controller.destroy_warning", "Permanent! Cannot be undone.");
        this.add("ui.galacticraft.station_controller.destroy_hold", "Hold 5s to Confirm");
        this.add("ui.galacticraft.station_controller.destroy_holding", "Confirming... %ss");
        this.add("ui.galacticraft.station_controller.cancel", "Cancel");
        this.add("ui.galacticraft.station_controller.destroyed_evacuated", "Space station decommissioned. Evacuated to safety.");
        this.add("ui.galacticraft.docking.auto_enabled", "[AUTO-DOCK] Guidance engaged — aligning with docking collar");
        this.add("ui.galacticraft.docking.manual_enabled", "[MANUAL RCS] Pilot control active — WASD / Space-Shift / Q-E");
        this.add("ui.galacticraft.docking.captured", "[HARD CAPTURE] Docked to station — press Shift to disembark or U to undock");
        this.add("ui.galacticraft.docking.misaligned_bounce", "[DOCKING BOUNCE] Misaligned contact — align dX/dY <= 0.35m, Roll <= 5 deg, V <= 0.65m/s or press G");
        this.add("ui.galacticraft.docking.undocking", "[UNDOCK] Reverse RCS separation initiated (3.0s)");
        this.add("ui.galacticraft.docking.no_port_hover", "[ORBITAL HOLD] No free docking port found — holding safely 32m off station");
        this.add("tooltip.galacticraft.station_module.footprint", "Rocket Cargo Footprint: %sx%s slots");
        this.add("tooltip.galacticraft.station_module.core", "Launch in a rocket cargo bay to deploy a new 0g orbital space station core.");
        this.add(Ui.OXYGEN_SETUP_INVALID, "Oxygen Setup is Invalid!");
        this.add(Ui.ROCKET_FUEL, "Fuel:");
        this.add(Ui.ROCKET_FULL, "% full");
        this.add(Ui.ROCKET_NO_FUEL, "No fuel");
        this.add(Ui.LANDER_WARNING, "WARNING");
        this.add(Ui.LANDER_CONTROLS, "Hold \"%s\" to slow down!");
        this.add(Ui.LANDER_VELOCITY, "Entry Velocity: %s m/s");
        this.add(Ui.SMALL_STEP, "Taking one small step");
        this.add(Ui.GIANT_LEAP, "Taking one giant leap");
        this.add(Ui.PREPARE_FOR_ENTRY, "Prepare for entry!");
        this.add(Ui.TRAVELING_TO, "Traveling to: %s");

        this.add(Ui.TOTAL_NUTRITION, "Total Nutrition: %s");
        this.add(Ui.SPACE_STATION_NAME, "%s's Space Station");

        this.add(Ui.CAPE_BUTTON, "Cape");
        this.add(Ui.CAPES_TITLE, "Capes");
        this.add(Ui.CAPES_STATE + "vanilla", "Vanilla");
        this.add(Ui.CAPES_STATE + "gc", "Galacticraft");
        this.add(Ui.CAPES_STATE + "off", "Off");

        this.cape(Cape.EARTH, "Earth");
        this.cape(Cape.JUPITER, "Jupiter");
        this.cape(Cape.MARS, "Mars");
        this.cape(Cape.MERCURY, "Mercury");
        this.cape(Cape.MOON, "Moon");
        this.cape(Cape.NEPTUNE, "Neptune");
        this.cape(Cape.PLAIN, "Plain");
        this.cape(Cape.SPACE_STATION, "Space Station");
        this.cape(Cape.SUN, "Sun");
        this.cape(Cape.URANUS, "Uranus");
        this.cape(Cape.VENUS, "Venus");
        this.cape(Cape.DEVELOPER, "Developer");
        this.cape(Cape.REWOVEN, "Rewoven");
        this.cape(Cape.DEVELOPER_RED, "Developer Red");
    }

    protected void generateWailaTranslations() {
        this.add(Waila.PLUGIN_GALACTICRAFT, "Galacticraft");
        this.add(Waila.SHOW_OXYGEN_LEVEL, "Show Oxygen Tank Levels");
        this.add(Waila.OXYGEN_TANK_LABEL, "O₂ Tank %s");
    }

    protected void generateStatsTranslations() {
        this.stat(GCStats.CLEAN_PARACHUTE, "Parachutes Cleaned");
        this.stat(GCStats.OPEN_PARACHEST, "Parachests Opened");
        this.stat(GCStats.INTERACT_WITH_ROCKET_WORKBENCH, "Interactions with Rocket Workbench");
        this.stat(GCStats.LAUNCH_ROCKET, "Rockets Launched");
        this.stat(GCStats.CRASH_LANDING, "Crash Landings");
        this.stat(GCStats.SAFE_LANDING, "Safe Landings");
        this.stat(GCStats.EAT_CHEESE_WHEEL_SLICE, "Cheese Wheel Slices Eaten");
        this.stat(GCStats.CHEESE_SLICED, "Cheese Wheels Sliced");
    }

    protected void generateAdvancementsTranslations() {
        this.advancement(Advancements.ROOT, "Galacticraft", "Explore the Moon... and beyond!");
        this.advancement(Advancements.COAL_GENERATOR, "Coal Power", "Craft a Coal Generator");
        this.advancement(Advancements.CIRCUIT_FABRICATOR, "Fabricated", "Craft a Circuit Fabricator to make Wafers");
        this.advancement(Advancements.BASIC_WAFER, "Tasty Wafers", "Craft a Basic Wafer (it's Silicon so please don't eat it!)");
        this.advancement(Advancements.ADVANCED_WAFER, "Golden Wafers", "Craft an Advanced Wafer (you still can't eat it!)");
        this.advancement(Advancements.BASIC_SOLAR_PANEL, "Free Energy", "Craft a Basic Solar Panel");
        this.advancement(Advancements.ADVANCED_SOLAR_PANEL, "Fast + Efficient", "Craft an Advanced Solar Panel");
        this.advancement(Advancements.COMPRESSOR, "Compressed", "Craft a Compressor");
        this.advancement(Advancements.ELECTRIC_COMPRESSOR, "Electrical Upgrade", "Craft an Electric Compressor");
        this.advancement(Advancements.OIL, "Sticky Stuff", "Fall into some Oil");
        this.advancement(Advancements.REFINERY, "Time to Refine", "Craft a Refinery");
        this.advancement(Advancements.FUEL, "Rocket Fuel", "Refine Oil in the Refinery");
        this.advancement(Advancements.OXYGEN_COLLECTOR, "Oxygen Not Included", "Craft an Oxygen Collector");
        this.advancement(Advancements.OXYGEN_COMPRESSOR, "Compress the Air", "Craft an Oxygen Compressor");
        this.advancement(Advancements.FILL_TANK, "Air 2 Go", "Fill up an Oxygen Tank");
        this.advancement(Advancements.FILL_ALL_TANKS, "Oxygen Stockpile", "Fill up every kind of Oxygen Tank");
        this.advancement(Advancements.OXYGEN_GEAR, "All Set", "Create everything you need to breathe in space");
        this.advancement(Advancements.ROCKET_WORKBENCH, "Space Engineer", "Craft a Rocket Workbench");
        this.advancement(Advancements.ROCKET, "We Have a Rocket!", "Weld a Rocket together");
        this.advancement(Advancements.FUEL_LOADER, "Fill Her Up!", "Craft a Fuel Loader");
        this.advancement(Advancements.LEAVE_ROCKET_DURING_COUNTDOWN, "We've Forgotten the Crackers!", "Leave a Rocket during the countdown");
        this.advancement(Advancements.LAUNCH_ROCKET, "We Have Liftoff", "Launch your first Rocket");
        this.advancement(Advancements.MOON, "The Moon!", "Land on the Moon");
        this.advancement(Advancements.PARROT_LANDING, "The Parrot has Landed", "Land on the Moon with a Parrot on your shoulder");
        this.advancement(Advancements.EAT_MOON_CHEESE_CURD, "Wensleydale? Stilton?", "Eat Moon Cheese Curd");
        this.advancement(Advancements.CHEESE_AND_CRACKERS, "It's Like No Cheese I've Ever Tasted...", "Eat cheese and crackers");
        this.advancement(Advancements.CHEESE_TAX, "Cheese Tax", "Give Cheese to a pet Wolf");
        this.advancement(Advancements.THROW_METEOR_CHUNK, "Nice to Meteor You", "Hit a mob with a Throwable Meteor Chunk");
        this.advancement(Advancements.SPACE_STATION, "Space Station", "Create your own Space Station!");
        this.advancement(Advancements.BUGGY_SCHEMATIC, "Glitchy Schematic", "Obtain a Moon Buggy Schematic");
        this.advancement(Advancements.BUGGY, "Buggy", "Weld a Moon Buggy together");
    }

    protected void generateManualTranslations() {
        this.item(GCItems.AEROSPACE_MANUAL, "Aerospace Engineering Manual");
        this.add("item.galacticraft.aerospace_manual.desc1", "Interactive progressive flight compendium & mission planner.");
        this.add("item.galacticraft.aerospace_manual.desc2", "Right-click or press [G] to open. Unlocks entries as you research.");
        this.add(Keybindings.OPEN_AEROSPACE_MANUAL, "Open Aerospace Manual");

        this.add("manual.galacticraft.title", "Aerospace Engineering Manual");
        this.add("manual.galacticraft.header", "AEROSPACE MANUAL  •  ERA %s");
        this.add("manual.galacticraft.search", "Search");
        this.add("manual.galacticraft.search_hint", "Search...");

        this.add("manual.galacticraft.tab.mission", "Mission");
        this.add("manual.galacticraft.tab.materials", "Materials");
        this.add("manual.galacticraft.tab.machines", "Machines");
        this.add("manual.galacticraft.tab.atlas", "Atlas");
        this.add("manual.galacticraft.tab.lab_log", "Labs");
        this.add("manual.galacticraft.tab.index", "Index");

        this.add("manual.galacticraft.toast.unlocked_header", "New Compendium Entry");
        this.add("manual.galacticraft.toast.open_hint", "Press [%s] to inspect");

        this.add("manual.galacticraft.advisor.headline", "Mission Control — What's My Next Step? (Era %s)");
        this.add("manual.galacticraft.advisor.complete", "All 55 Aerospace R&D technologies mastered! You command the Solar System.");

        this.add("manual.galacticraft.locked.banner", "LOCKED HYPOTHESIS — RESEARCH REQUIRED");
        this.add("manual.galacticraft.hint.default", "Build a Research Workbench and Aerospace R&D Terminal to begin unlocking Era 1 technologies.");
        this.add("manual.galacticraft.hint.era1_rocketry", "Research Orbital RP-1 Launch Architecture at your Research Workbench after mapping the Moon.");
        this.add("manual.galacticraft.hint.ferroniobium", "Prototype Raw Niobium and Aluminum at the Research Workbench to unlock Ferroniobium Aluminothermy.");
        this.add("manual.galacticraft.hint.vacuum_sealing", "Run a pump-down vacuum trial inside an Environmental Test Chamber to certify airlocks and seals.");
        this.add("manual.galacticraft.hint.early_solar", "Complete Base Industrial Prototyping and research Silicon Photovoltaics at the Research Workbench.");
        this.add("manual.galacticraft.hint.lunar_deep_sky", "Place an Observatory Telescope on the Moon (natural vacuum) to map Mars, Venus, Mercury, and Asteroids.");
        this.add("manual.galacticraft.hint.lunar_vacuum", "Operate an Environmental Test Chamber in natural vacuum (Moon) to unlock Vacuum Arc Metallurgy & C-103.");
        this.add("manual.galacticraft.hint.lunar_electrolysis", "Analyze lunar polar Dense Ice in a Geological Analyzer to unlock Polar Ice Electrolysis & Cryogenics.");
        this.add("manual.galacticraft.hint.martian_sabatier", "Build a Geological Analyzer on Mars (95% CO2) or launch an Atmospheric Spectrometer probe to unlock Sabatier ISRU.");
        this.add("manual.galacticraft.hint.venus_leaching", "Analyze Venusian sulfuric acid chemistry in a hyperbaric lab (>=50 atm) to unlock Chemical Acid Leaching.");
        this.add("manual.galacticraft.hint.venus_hyperbaric", "Run a live 92 atm hyperbaric trial in an Environmental Test Chamber on Venus to certify lead & T2 suits.");
        this.add("manual.galacticraft.hint.helium3_fusion", "Research Aneutronic D-3He MHD Fusion in a 0.0G Research Chamber after mastering Mercurian Isotopes.");
        this.add("manual.galacticraft.hint.outer_ephemeris", "Build an Observatory Telescope on Mars, Orbit, or Asteroids to chart Jupiter, Saturn, Uranus, and Neptune.");
        this.add("manual.galacticraft.hint.outer_exotic", "Analyze Jovian Palladium and outer-system superionic crystals in situ to unlock Era 5-6 exotic alloys.");
        this.add("manual.galacticraft.hint.moon_ephemeris", "Use an Observatory Telescope on Earth at night to lock Earth-Moon Orbital Ephemeris.");

        this.add("manual.galacticraft.multiblock.drag_hint", "Drag to rotate 3D • Use [-][+][ALL] for layers");
        this.add("manual.galacticraft.multiblock.pin", "+ Pin Materials to HUD");
        this.add("manual.galacticraft.atlas.drag_hint", "Drag to rotate 3D planet");
        this.add("manual.galacticraft.recipe.unavailable", "Recipe unavailable in current datapack: %s");
        this.add("manual.galacticraft.sim.title", "Planetary Flight Viability Calculator (Live Physics)");
        this.add("manual.galacticraft.atlas.surveyed", "SURVEYED");
        this.add("manual.galacticraft.atlas.unmapped", "UNMAPPED (Use Telescope/Probe)");
        this.add("manual.galacticraft.precision.estimated", "ESTIMATED (%s%%)");
        this.add("manual.galacticraft.precision.optical", "OPTICAL (%s%%)");
        this.add("manual.galacticraft.precision.telemetry", "TELEMETRY (%s%%)");
        this.add("manual.galacticraft.precision.verified", "VERIFIED (%s%%)");
        this.add("manual.galacticraft.precision.hint.telescope", "Improve: Observe with Observatory Telescope to narrow ranges.");
        this.add("manual.galacticraft.precision.hint.probe_or_geo", "Improve: Send Science Probe or use Geological/Env Analyzer.");
        this.add("manual.galacticraft.precision.hint.insitu", "Improve: Complete 2 in-situ lab assays/researches for 100% exact data.");
        this.add("manual.galacticraft.precision.hint.complete", "Full astrophysical & geological precision verified.");

        // Aerospace Pad OS Tablet UI, AstroCam, Progression Map & Settings
        this.add("manual.galacticraft.back", "< Back");
        this.add("manual.galacticraft.app.home", "Home");
        this.add("manual.galacticraft.app.progression", "Progression");
        this.add("manual.galacticraft.app.atlas", "Atlas");
        this.add("manual.galacticraft.app.machines", "Machines");
        this.add("manual.galacticraft.app.workshop", "Workshop 3D");
        this.add("manual.galacticraft.machines.filter.all", "All");
        this.add("manual.galacticraft.machines.filter.industrial", "Holo");
        this.add("manual.galacticraft.machines.filter.multiblocks", "3D");
        this.add("manual.galacticraft.machines.filter.chains", "Flows");
        this.add("manual.galacticraft.workshop.filter.all", "All");
        this.add("manual.galacticraft.workshop.filter.multiblocks", "3D");
        this.add("manual.galacticraft.workshop.filter.machines", "Mach.");
        this.add("manual.galacticraft.workshop.filter.alloys", "Alloys");
        this.add("manual.galacticraft.app.flight_ops", "Flight Ops");
        this.add("manual.galacticraft.flight_ops.sync", "SYNC");
        this.add("manual.galacticraft.flight_ops.locked_title", "FLIGHT OPS LOCKED — ENDGAME RESEARCH REQUIRED");
        this.add("manual.galacticraft.flight_ops.locked_desc", "Unlock Era 5 Quantum Telemetry to enable live pad telemetry & remote launches.");
        this.add("manual.galacticraft.flight_ops.open_research", "Open Research Tree");
        this.add("manual.galacticraft.flight_ops.no_paired", "No paired terminals");
        this.add("manual.galacticraft.flight_ops.pair_hint", "Click any Terminal with the DataPad to pair");
        this.add("manual.galacticraft.flight_ops.pair_hint_sub", "Supports unlimited Hangars, Landing Pads & Vehicle Pads (Shift+Click unpairs)");
        this.add("manual.galacticraft.flight_ops.remote_launch", "REMOTE LAUNCH");
        this.add("manual.galacticraft.flight_ops.abort_launch", "ABORT LAUNCH");
        this.add("manual.galacticraft.flight_ops.unpair", "UNPAIR");
        this.add("manual.galacticraft.settings.antenna", "Antenna");
        this.add("manual.galacticraft.settings.antenna_header", "DEDICATED DATAPAD ANTENNA SLOT (FLIGHT OPS)");
        this.add("manual.galacticraft.app.camera", "Photos");
        this.add("manual.galacticraft.app.research", "Research");
        this.add("manual.galacticraft.app.settings", "Settings");
        this.add("manual.galacticraft.home.here", "HERE");
        this.add("manual.galacticraft.home.open_atlas_3d", "Open 3D Inspector & Ores >");
        this.add("manual.galacticraft.atlas.inspector_title", "3D Planetary Inspector");
        this.add("manual.galacticraft.prog.hint_closed", "Click any planet to open its mission Tech Tree");
        this.add("manual.galacticraft.prog.hint_open", "Click another planet to switch trees");
        this.add("manual.galacticraft.lab.unlock_at_terminal", "Unlock at R&D Terminal");
        this.add("manual.galacticraft.search.btn", "Search");
        this.add("manual.galacticraft.search.placeholder", "Search planets, missions, machines, research, photos...");
        this.add("manual.galacticraft.search.empty", "No matching entries found.");
        this.add("manual.galacticraft.camera.title", "AstroCam Optical Viewfinder");
        this.add("manual.galacticraft.camera.tab_camera", "Camera");
        this.add("manual.galacticraft.camera.tab_gallery", "Gallery");
        this.add("manual.galacticraft.camera.ready_hint", "Ready — Launch fullscreen optical viewfinder");
        this.add("manual.galacticraft.camera.filter", "Optical Lens Filter");
        this.add("manual.galacticraft.camera.grid", "3x3 Framing Grid");
        this.add("manual.galacticraft.camera.stamp", "NASA Telemetry Stamp (XYZ)");
        this.add("manual.galacticraft.camera.selfie", "Selfie Mode (3rd Person)");
        this.add("manual.galacticraft.camera.launch_btn", "OPEN CAMERA VIEWFINDER");
        this.add("manual.galacticraft.camera.all_photos", "< All Photos");
        this.add("manual.galacticraft.camera.set_wp", "Set as Tablet Wallpaper");
        this.add("manual.galacticraft.camera.wp_active", "Active Tablet Wallpaper");
        this.add("manual.galacticraft.camera.folder", "Folder");
        this.add("manual.galacticraft.camera.delete", "Delete");
        this.add("manual.galacticraft.camera.empty_gallery", "No photos yet. Open the Camera to capture your expedition!");
        this.add("manual.galacticraft.settings.appearance", "Appearance");
        this.add("manual.galacticraft.settings.hud", "HUD & Controls");
        this.add("manual.galacticraft.settings.about", "About Tablet");
        this.add("manual.galacticraft.settings.wallpapers", "Tablet Wallpapers (8 Themes)");
        this.add("manual.galacticraft.settings.accent", "Accent Color");
        this.add("manual.galacticraft.settings.compact", "Compact Layout (4x Scale)");
        this.add("manual.galacticraft.settings.pinned_hud", "Show Pinned Mission HUD");
        this.add("manual.galacticraft.settings.tooltip_hint", "Show [G] Manual Hint on Tooltips");
        this.add("manual.galacticraft.settings.ui_sounds", "Tactile Tablet UI Sounds");
        this.add("manual.galacticraft.wp.moon", "Lunar Orbit");
        this.add("manual.galacticraft.wp.earth", "Earth Horizon");
        this.add("manual.galacticraft.wp.mars", "Mars Dusk");
        this.add("manual.galacticraft.wp.deep", "Deep Space");
        this.add("manual.galacticraft.wp.saturn", "Saturn Rings");
        this.add("manual.galacticraft.wp.neptune", "Neptune Aurora");
        this.add("manual.galacticraft.wp.venus", "Venus Storm");
        this.add("manual.galacticraft.wp.station", "0G Station");
        this.add("manual.galacticraft.precision.hazards.unknown", "Surface hazards unconfirmed — observe with Telescope or send a Probe.");
        this.add("manual.galacticraft.precision.hazards.partial", "Atmosphere detected — send Spectrometer Probe or Env Chamber for hazards.");
        this.add("manual.galacticraft.precision.unknown_mineral", "Unknown Mineral");
        this.add("manual.galacticraft.lablog.header", "In-Situ Laboratory Research Checklist by Location");
        this.add("manual.galacticraft.index.header", "Global Compendium Index (%s entries)");
        this.add("manual.galacticraft.index.no_results", "No matching entries found.");

        // Entries & Pages
        this.add("manual.galacticraft.entry.getting_started.title", "Agency Briefing & Era 1");
        this.add("manual.galacticraft.entry.getting_started.h1", "Welcome to Galacticraft 5 Aerospace R&D");
        this.add("manual.galacticraft.entry.getting_started.body1", "Your space program advances through 6 Eras across real planetary environments. Start on Earth with a Research Workbench, Coal Generator, Compressor, Circuit Fabricator, and Aerospace R&D Terminal. Every planet unlocks unique metallurgy, chemistry, and rocket materials.");
        this.add("manual.galacticraft.entry.getting_started.tip1", "Tip: Hover any Galacticraft item in your inventory and press [G] to jump straight to its manual entry!");
        this.add("manual.galacticraft.entry.getting_started.craft_manual", "Crafting the Aerospace Manual");
        this.add("manual.galacticraft.entry.getting_started.craft_manual_cap", "Shapeless: Book + Raw Niobium (or Aluminum Ingot).");

        this.add("manual.galacticraft.entry.lunar_checklist.title", "Lunar Pre-Launch Checklist");
        this.add("manual.galacticraft.entry.lunar_checklist.h1", "Before Your First Moon Liftoff");
        this.add("manual.galacticraft.entry.lunar_checklist.body1", "The Moon has 0.0 atm vacuum and 0.166G gravity. Without pressurized oxygen gear you will suffocate immediately, and without a Parachute you cannot survive Earth return re-entry.");
        this.add("manual.galacticraft.entry.lunar_checklist.warn1", "Always pack return fuel and a Launch Pad + Fuel Loader when departing for a new world!");
        this.add("manual.galacticraft.entry.lunar_checklist.check_title", "Moon Mission Live Inventory Check");

        this.add("manual.galacticraft.entry.mars_checklist.title", "Mars Expedition Checklist");
        this.add("manual.galacticraft.entry.mars_checklist.check_title", "Mars Mission Live Inventory Check");
        this.add("manual.galacticraft.entry.venus_checklist.title", "Venus 92 atm Checklist");
        this.add("manual.galacticraft.entry.venus_checklist.check_title", "Venus Hyperbaric Acid Check");

        this.add("manual.galacticraft.check.oxygen_mask", "Oxygen Mask (GC Accessory)");
        this.add("manual.galacticraft.check.oxygen_gear", "Oxygen Gear (GC Accessory)");
        this.add("manual.galacticraft.check.oxygen_tank", "Pressurized Oxygen Tank");
        this.add("manual.galacticraft.check.parachute", "Atmospheric Parachute");
        this.add("manual.galacticraft.check.return_fuel", "Return Propellant (Fuel / Canister)");
        this.add("manual.galacticraft.check.thermal_suit", "EVA/IVA Space Suit (Orbital / Cryo-Thermal)");
        this.add("manual.galacticraft.check.isothermal_t2", "EVA Hyperbaric / Deep-Space Suit (T3-T4)");
        this.add("manual.galacticraft.check.lead_shielding", "Lead / Lonsdaleite Anti-Acid Hull");
        this.add("manual.galacticraft.check.data_drive", "Blank Data Drive (Flight Telemetry)");

        this.add("manual.galacticraft.entry.flight_simulator.title", "Flight Viability Simulator");
        this.add("manual.galacticraft.entry.flight_simulator.h1", "Emergent Physics — No Artificial Tiers");
        this.add("manual.galacticraft.entry.flight_simulator.body1", "Rockets are validated by true physics: Thrust-to-Weight (T/W > 1.0), Tsiolkovsky Delta-V, thermal survival (K), hyperbaric pressure (atm), sulfuric acid immunity, 1/r^2 solar power dropoff, and cryogenic boil-off.");
        this.add("manual.galacticraft.entry.flight_simulator.info1", "Click any parameter below (Left-click next / Right-click previous) to simulate a flight before building!");
        this.add("manual.galacticraft.entry.flight_simulator.calc_title", "Interactive Simulator");

        this.add("manual.galacticraft.entry.early_alloys.title", "Era 1-2 Structural Alloys");
        this.add("manual.galacticraft.entry.early_alloys.list_title", "Aluminum, Bronze, Steel, Ferroniobium & Meteoric Iron");
        this.add("manual.galacticraft.entry.advanced_composites.title", "Era 3-4 Alloys & Composites");
        this.add("manual.galacticraft.entry.advanced_composites.list_title", "Desh, Titanium, Lead, Carbon Fiber & Niobium C-103");
        this.add("manual.galacticraft.entry.exotic_outer.title", "Era 5-6 Exotic Materials");
        this.add("manual.galacticraft.entry.exotic_outer.list_title", "Palladium-Niobium, Mg-Li, Lonsdaleite & Superionic Ice");

        this.add("manual.galacticraft.entry.launch_pad_3d.title", "3D: Launch Pad & Fueling");
        this.add("manual.galacticraft.entry.launch_pad_3d.mb_title", "3x3 Rocket Launch Pad + Fuel Loader");
        this.add("manual.galacticraft.entry.launch_pad_3d.caption", "Place a flat 3x3 pad; attach a Fuel Loader adjacent to the rim.");
        this.add("manual.galacticraft.entry.launch_pad_3d.recipe", "Rocket Launch Pad Recipe");
        this.add("manual.galacticraft.entry.launch_pad_3d.recipe_cap", "Crafts 9 pads — exact count for a 3x3 platform.");

        this.add("manual.galacticraft.entry.airlock_3d.title", "3D: Pressurized Airlock");
        this.add("manual.galacticraft.entry.airlock_3d.mb_title", "Sealed Airlock Frame & Controller");
        this.add("manual.galacticraft.entry.airlock_3d.caption", "Closed rectangular ring of Airlock Frames with 1 Airlock Controller.");
        this.add("manual.galacticraft.entry.airlock_3d.h1", "Hermetic Room Sealing");
        this.add("manual.galacticraft.entry.airlock_3d.body1", "Pair Airlocks with Vacuum Glass and an Oxygen Sealer to maintain breathable pressure in vacuum or toxic atmospheres.");
        this.add("manual.galacticraft.entry.airlock_3d.tip1", "Right-click the Airlock Controller to configure automatic player proximity opening.");

        this.add("manual.galacticraft.entry.solar_panel_3d.title", "3D: Solar Power Array");
        this.add("manual.galacticraft.entry.solar_panel_3d.mb_title", "Solar Panel + Aluminum Wire + Storage");
        this.add("manual.galacticraft.entry.solar_panel_3d.caption", "Keep sky clear above the collector; output scales by 1/r^2 with heliocentric distance.");
        this.add("manual.galacticraft.entry.solar_panel_3d.h1", "Inverse-Square Solar Dropoff (1/r^2)");
        this.add("manual.galacticraft.entry.solar_panel_3d.body1", "Solar irradiance is 6.67x on Mercury and 1.0x on Earth/Moon, but drops to 0.43x on Mars and 0.037x on Jupiter.");
        this.add("manual.galacticraft.entry.solar_panel_3d.warn1", "Beyond Mars, transition to Radioisotope RTGs, Atomic Batteries, or Helium-3 MHD Fusion!");

        this.add("manual.galacticraft.entry.cryo_3d.title", "3D: Cryogenic Chamber");
        this.add("manual.galacticraft.entry.cryo_3d.mb_title", "Cryogenic Chamber (1x3 Vertical Tower)");
        this.add("manual.galacticraft.entry.cryo_3d.caption", "3-block tall stasis chamber allowing off-world sleep and fast-forwarding planetary nights.");

        this.add("manual.galacticraft.entry.modular_hangar_3d.title", "3D: Modular Rocket Hangar");
        this.add("manual.galacticraft.entry.modular_hangar_3d.mb_title", "Reinforced Launch Pad + Hangar Terminal");
        this.add("manual.galacticraft.entry.modular_hangar_3d.caption", "Place a flat deck of Reinforced Launch Pads (3x3 up to 15x15) with a Hangar Terminal adjacent to the edge.");
        this.add("manual.galacticraft.entry.modular_hangar_3d.recipe", "Hangar Terminal Crafting");
        this.add("manual.galacticraft.entry.modular_hangar_3d.recipe_cap", "Detects the connected pad deck, manages rocket staging, fueling, cargo, and launches.");

        this.add("manual.galacticraft.entry.landing_pad_3d.title", "3D: Autonomous Landing Pad");
        this.add("manual.galacticraft.entry.landing_pad_3d.mb_title", "Reinforced Pad + Landing Pad Terminal");
        this.add("manual.galacticraft.entry.landing_pad_3d.caption", "Place a Reinforced Launch Pad deck (min 3x3) with a Landing Pad Terminal adjacent to enable beacon-guided touchdowns.");
        this.add("manual.galacticraft.entry.landing_pad_3d.recipe", "Landing Pad Terminal Crafting");
        this.add("manual.galacticraft.entry.landing_pad_3d.recipe_cap", "Broadcasts a precision landing beacon for reusable rockets and cargo landers.");

        this.add("manual.galacticraft.entry.fusion_reactor_3d.title", "3D: Helium-3 Fusion Reactor");
        this.add("manual.galacticraft.entry.fusion_reactor_3d.mb_title", "3x3x3 Toroidal D-3He Tokamak (26 Blocks)");
        this.add("manual.galacticraft.entry.fusion_reactor_3d.caption", "Hollow 3x3x3 torus (keep center Y=1 block AIR!): 16 Casings, 6 Magnet Coils, 3 Plasma Glass, 1 Controller.");
        this.add("manual.galacticraft.entry.fusion_reactor_3d.h1", "Aneutronic D-3He Plasma Confinement");
        this.add("manual.galacticraft.entry.fusion_reactor_3d.body1", "Build the 3x3x3 toroidal shell leaving the central core block empty. Bottom and top layers use 8 Fusion Reactor Casings around 1 central Fusion Magnet Coil; the middle ring places 4 Magnet Coils at the corners, 3 Plasma Glass walls, and the Helium-3 Fusion Reactor controller in front.");
        this.add("manual.galacticraft.entry.fusion_reactor_3d.tip1", "Once all 26 blocks are placed, the shell transforms into a unified 3D Tokamak generating 2,500–5,000 gJ/t from Helium-3 Fusion Cells.");
        this.add("manual.galacticraft.entry.fusion_reactor_3d.recipe", "Fusion Reactor Controller Crafting");
        this.add("manual.galacticraft.entry.fusion_reactor_3d.recipe_cap", "Requires Nb3Sn Superconducting Coils and high-tier composites.");

        this.add("manual.galacticraft.entry.circuit_fabricator.title", "Circuit Fabricator");
        this.add("manual.galacticraft.entry.circuit_fabricator.h1", "Silicon Wafer Photolithography");
        this.add("manual.galacticraft.entry.circuit_fabricator.body1", "The Circuit Fabricator transforms Diamond, Raw Silicon, Redstone, and specialty catalysts into Basic, Advanced, and Solar Array Wafers required across all machines and avionics.");
        this.add("manual.galacticraft.entry.circuit_fabricator.tip1", "Connect a Coal Generator or Basic Solar Panel via Aluminum Wire to keep fabrication continuous.");
        this.add("manual.galacticraft.entry.circuit_fabricator.recipe", "Basic Wafer Fabrication");
        this.add("manual.galacticraft.entry.circuit_fabricator.recipe_cap", "Used in Solar Panels, Oxygen Fans, Avionics, and Frequency Modules.");

        this.add("manual.galacticraft.entry.niobium_chain.title", "Flow: Niobium Metallurgy");
        this.add("manual.galacticraft.entry.niobium_chain.flow_title", "Pyrochlore Niobium -> Ferroniobium -> C-103 -> Nb3Sn");
        this.add("manual.galacticraft.entry.niobium_chain.caption", "Earth pyrochlore feeds Era 1 HSLA Ferroniobium and scales up to Era 5 Nb3Sn superconducting coils.");
        this.add("manual.galacticraft.entry.niobium_chain.infuser_title", "Vacuum Metallurgic Infusion");
        this.add("manual.galacticraft.entry.niobium_chain.infuser_note", "Aluminothermic reduction yields high-strength aerospace Ferroniobium.");
        this.add("manual.galacticraft.flow.nb.s1", "1. Mine Raw Niobium (Pyrochlore)");
        this.add("manual.galacticraft.flow.nb.d1", "Found deep in Overworld (Y -56..16) and outer planets.");
        this.add("manual.galacticraft.flow.nb.s2", "2. Roast to Niobium Oxide (Nb2O5)");
        this.add("manual.galacticraft.flow.nb.d2", "Smelt or leach with H2SO4 on Venus for 3x oxide yield.");
        this.add("manual.galacticraft.flow.nb.s3", "3. Aluminothermy -> Ferroniobium");
        this.add("manual.galacticraft.flow.nb.d3", "Combine with Aluminum for Era 1 HSLA aerospace hulls.");
        this.add("manual.galacticraft.flow.nb.s4", "4. Vacuum Arc -> Pure Niobium & C-103");
        this.add("manual.galacticraft.flow.nb.d4", "Electric Arc Furnace unlocks +1400K refractory nozzles.");
        this.add("manual.galacticraft.flow.nb.s5", "5. 0G Coiling -> Nb3Sn Superconductor");
        this.add("manual.galacticraft.flow.nb.d5", "Powers Telepads, Fusion Confinement, and Magnetoplasma.");

        this.add("manual.galacticraft.entry.sabatier_chain.title", "Flow: Martian Sabatier ISRU");
        this.add("manual.galacticraft.entry.sabatier_chain.flow_title", "CO2 + 4H2 -> CH4 (Liquid Methane) + 2H2O");
        this.add("manual.galacticraft.entry.sabatier_chain.caption", "Refuel Methalox Raptor/BE-4 rockets directly from Martian air and subsurface ice.");
        this.add("manual.galacticraft.entry.sabatier_chain.reactor_title", "Sabatier Chemical Reactor");
        this.add("manual.galacticraft.entry.sabatier_chain.reactor_note", "Requires Martian CO2 intake + Liquid Hydrogen from Electrolytic Separator.");
        this.add("manual.galacticraft.flow.sab.s1", "1. Capture 95.3% CO2 on Mars");
        this.add("manual.galacticraft.flow.sab.d1", "Atmospheric Fractionator condenses thin Martian air.");
        this.add("manual.galacticraft.flow.sab.s2", "2. Electrolyze Ice into LOX + LH2");
        this.add("manual.galacticraft.flow.sab.d2", "Electrolytic Separator splits water/ice into oxidizer & H2.");
        this.add("manual.galacticraft.flow.sab.s3", "3. Catalyze Sabatier Reaction");
        this.add("manual.galacticraft.flow.sab.d3", "Exothermic synthesis outputs Methane + recycled water.");
        this.add("manual.galacticraft.flow.sab.s4", "4. Load Methalox Return Rocket");
        this.add("manual.galacticraft.flow.sab.d4", "High Isp propellant for Asteroid Belt & beyond.");

        this.add("manual.galacticraft.entry.acid_leaching.title", "Flow: Venus Acid Leaching");
        this.add("manual.galacticraft.entry.acid_leaching.flow_title", "H2SO4 Ore Tripling Chemistry");
        this.add("manual.galacticraft.entry.acid_leaching.caption", "Harvest Venusian sulfuric acid to multiply Niobium and Titanium output.");
        this.add("manual.galacticraft.flow.acid.s1", "1. Pump Venusian Sulfuric Acid");
        this.add("manual.galacticraft.flow.acid.d1", "Requires Lead-lined tanks and T2 Isothermal suit.");
        this.add("manual.galacticraft.flow.acid.s2", "2. Chemical Leaching Plant");
        this.add("manual.galacticraft.flow.acid.d2", "Dissolves refractory gangue rock under heat.");
        this.add("manual.galacticraft.flow.acid.s3", "3. 3x Oxide & Purified Metals");
        this.add("manual.galacticraft.flow.acid.d3", "Feeds large-scale 5x5-11x11 fleet construction.");

        this.add("manual.galacticraft.entry.helium3_fusion.title", "Flow: Helium-3 MHD Fusion");
        this.add("manual.galacticraft.entry.helium3_fusion.flow_title", "Regolith -> 3He Isotope -> Aneutronic MHD Power");
        this.add("manual.galacticraft.entry.helium3_fusion.caption", "Clean 2,500-5,000 GJ/t power and sub-2K zero-boiloff superfluid cryogenics.");
        this.add("manual.galacticraft.flow.he3.s1", "1. Thermal Desorb Lunar/Mercurian Regolith");
        this.add("manual.galacticraft.flow.he3.d1", "Heats ilmenite >700C to liberate Solar Volatile Gas.");
        this.add("manual.galacticraft.flow.he3.s2", "2. Isotopic Centrifuge Enrichment");
        this.add("manual.galacticraft.flow.he3.d2", "Separates pure Helium-3 using Nb3Sn magnets.");
        this.add("manual.galacticraft.flow.he3.s3", "3. Pressurize Helium-3 Fusion Cells");
        this.add("manual.galacticraft.flow.he3.d3", "Pair with Deuterium for D-3He fuel & <2K cryo tanks.");
        this.add("manual.galacticraft.flow.he3.s4", "4. Ignite 3x3x3 MHD Fusion Reactor");
        this.add("manual.galacticraft.flow.he3.d4", "Powers outer-system megabases & Direct Fusion Drives.");

        // Atlas sheets (10 bodies)
        this.add("manual.galacticraft.atlas.earth.title", "Earth (Overworld)");
        this.add("manual.galacticraft.atlas.earth.hazards", "Nominal 1.0G / 1.0 atm breathable N2-O2. Deep pyrochlore Niobium veins.");
        this.add("manual.galacticraft.atlas.moon.title", "The Moon");
        this.add("manual.galacticraft.atlas.moon.hazards", "Vacuum (0 atm), 0.166G, meteor falls. Rich in Ilmenite (3He), Sapphire, Olivine.");
        this.add("manual.galacticraft.atlas.mars.title", "Mars");
        this.add("manual.galacticraft.atlas.mars.hazards", "95.3% CO2 (0.006 atm), 0.38G, cold nights (-100C). Native Desh & Sabatier ISRU.");
        this.add("manual.galacticraft.atlas.asteroids.title", "Asteroid Belt");
        this.add("manual.galacticraft.atlas.asteroids.hazards", "0.0G microgravity, vacuum, -180C natural cryo. Peak Ilmenite Titanium & Dense Ice.");
        this.add("manual.galacticraft.atlas.mercury.title", "Mercury");
        this.add("manual.galacticraft.atlas.mercury.hazards", "6.67x solar flux, +430C day / -180C night, radiation. Sulfide Thorium & 3x 3He.");
        this.add("manual.galacticraft.atlas.venus.title", "Venus");
        this.add("manual.galacticraft.atlas.venus.hazards", "CRITICAL: 92.0 atm crushing pressure, +462C, H2SO4 acid rain. Lead & Solar Ore.");
        this.add("manual.galacticraft.atlas.jupiter.title", "Jupiter");
        this.add("manual.galacticraft.atlas.jupiter.hazards", "CRITICAL: 2.36G gravity, 12 atm, intense radiation, 0.037x solar. Palladium & Metallic H2.");
        this.add("manual.galacticraft.atlas.saturn.title", "Saturn");
        this.add("manual.galacticraft.atlas.saturn.hazards", "0.92G, 8.5 atm, cryogenic rings, 0.011x solar. Magnesium-Lithium & 3.5x Helium-3.");
        this.add("manual.galacticraft.atlas.uranus.title", "Uranus");
        this.add("manual.galacticraft.atlas.uranus.hazards", "Abyssal cold (49K / -224C), diamond hail, 0.003x solar. Uranium & Lonsdaleite.");
        this.add("manual.galacticraft.atlas.neptune.title", "Neptune");
        this.add("manual.galacticraft.atlas.neptune.hazards", "Supersonic winds, 58K cryo, 0.001x solar. Aerostatic arrival at Y=216; abyssal core at Y=-64..-20. Superionic Ice & Xenon.");
        this.add("manual.galacticraft.atlas.phobos.title", "Phobos (Mars Moon)");
        this.add("manual.galacticraft.atlas.phobos.hazards", "Microgravity (0.015G), vacuum, Stickney Basin & tidal grooves. Rich in Meteoric Iron & Graphite.");
        this.add("manual.galacticraft.atlas.deimos.title", "Deimos (Mars Moon)");
        this.add("manual.galacticraft.atlas.deimos.hazards", "Ultra-low gravity (0.012G), smooth regolith slopes, vacuum. Silicon & Aluminum.");
        this.add("manual.galacticraft.atlas.io.title", "Io (Jupiter Moon)");
        this.add("manual.galacticraft.atlas.io.hazards", "Intense Jovian radiation & active sulfur volcanism (0.183G). Primary moon source of Palladium, Sulfur & Titanium.");
        this.add("manual.galacticraft.atlas.europa.title", "Europa (Jupiter Moon)");
        this.add("manual.galacticraft.atlas.europa.hazards", "Cryogenic ice shell (-220C) over global subsurface ocean (Y<24). Dense Ice, Deuterium & Niobium.");
        this.add("manual.galacticraft.atlas.ganymede.title", "Ganymede (Jupiter Moon)");
        this.add("manual.galacticraft.atlas.ganymede.hazards", "Magnetospheric auroras, grooved sulci ridges (0.146G). Niobium, Titanium & Palladium.");
        this.add("manual.galacticraft.atlas.callisto.title", "Callisto (Jupiter Moon)");
        this.add("manual.galacticraft.atlas.callisto.hazards", "Lowest Jovian radiation belt, ancient Valhalla impact rings. Safe outpost with Iron, Aluminum, Niobium & Dense Ice.");
        this.add("manual.galacticraft.atlas.titan.title", "Titan (Saturn Moon)");
        this.add("manual.galacticraft.atlas.titan.hazards", "1.45 bar dense orange N2/CH4 atmosphere (-180C), liquid methane seas & tholin dunes. Direct CH4/N2 Fractionator ISRU & Magnesium.");
        this.add("manual.galacticraft.atlas.enceladus.title", "Enceladus (Saturn Moon)");
        this.add("manual.galacticraft.atlas.enceladus.hazards", "0.012G, high-albedo snow, glowing Tiger Stripes vents over hydrothermal ocean (Y<20). Dense Ice, Magnesium & Niobium.");
        this.add("manual.galacticraft.atlas.titania.title", "Titania (Uranus Moon)");
        this.add("manual.galacticraft.atlas.titania.hazards", "Deep Messina Chasmata tectonic canyons (-213C), 0.039G. Primary lunar source of Uranium & Hexagonal Lonsdaleite.");
        this.add("manual.galacticraft.atlas.oberon.title", "Oberon (Uranus Moon)");
        this.add("manual.galacticraft.atlas.oberon.hazards", "Dark reddish cratered plains & towering impact peaks (-203C), 0.035G. Rich in Uranium & Niobium.");
        this.add("manual.galacticraft.atlas.triton.title", "Triton (Neptune Moon)");
        this.add("manual.galacticraft.atlas.triton.hazards", "Retrograde world at -238C, dimpled cantaloupe terrain & nitrogen geysers. Superionic Ice & Xenon Clathrates.");

        this.add("manual.galacticraft.entry.asteroid_taxonomy.title", "Asteroid Belt Spectral Taxonomy");
        this.add("manual.galacticraft.entry.asteroid_taxonomy.h1", "C-Type, S-Type, M-Type & Kirkwood Gap");
        this.add("manual.galacticraft.entry.asteroid_taxonomy.body1", "The Asteroid Belt is partitioned into four spectral biomes: Carbonaceous C-Type (dark rock, graphite, dense ice), Silicate S-Type (iron, aluminum, silicon, copper), Metallic M-Type (meteoric iron, ilmenite, niobium, gold), and the sparse Kirkwood Resonance Gap rich in micro-debris and abandoned stations.");
        this.add("manual.galacticraft.entry.asteroid_taxonomy.tip1", "Watch for rubble-pile ellipsoids, contact-binary bilobed asteroids, and icy comet fragments.");

        this.add("manual.galacticraft.entry.aerostatic_giants.title", "Gas Giant Aerostatic Engineering");
        this.add("manual.galacticraft.entry.aerostatic_giants.h1", "Floating Platforms (Y=180-260) & Hyperbaric Cores");
        this.add("manual.galacticraft.entry.aerostatic_giants.body1", "Jupiter, Saturn, Uranus and Neptune have no rocky surface. Rockets deploy an automated 7x7 Aerostatic Platform at Y=216 in the safe 0.5-2.5 bar upper atmosphere. Descending below Y=175 triggers exponential hyperbaric pressure and zonal jet streams; Atmospheric Fractionators gain up to 2.5x gas yield at pressurized depths.");
        this.add("manual.galacticraft.entry.aerostatic_giants.warn1", "Reaching the sparse Abyssal Core (Y=-64..-20) under 80-200+ bar requires Shield Controller + Isothermal Padding T2 — or mine equivalent exotic ores on the moons!");

        this.add("manual.galacticraft.entry.in_situ_labs.title", "In-Situ Laboratory Guide");
        this.add("manual.galacticraft.entry.in_situ_labs.h1", "Research Where the Physics Happen");
        this.add("manual.galacticraft.entry.in_situ_labs.body1", "Instead of grinding rockets blindly, build specialized laboratories on each world: Observatory Telescopes in vacuum, Geological Analyzers on planetary crusts, Environmental Chambers in 92 atm Venus, and Zero-G Chambers in orbit.");
        this.add("manual.galacticraft.entry.in_situ_labs.info1", "Use the location filter above to see every research node available at your current outpost!");

        this.add("manual.galacticraft.entry.flight_telemetry.title", "Flight Telemetry & Probes");
        this.add("manual.galacticraft.entry.flight_telemetry.h1", "8 Science Payload Modules & Data Drives");
        this.add("manual.galacticraft.entry.flight_telemetry.body1", "Load Blank Data Drives into science_* payload modules before launch. Flight Recorders earn +200% disaster data on thermal failure; Atmospheric Spectrometers sample gas composition remotely; Multispectral Cameras generate Orbital Survey Maps.");
        this.add("manual.galacticraft.entry.flight_telemetry.tip1", "Process Recorded Data Drives in a Telemetry Analyzer to feed SP & Domain points into your R&D Terminal.");

        // Phase 5: Modular Vehicles, Shipping Crates, Planetary Aerodynamics & AI_CORE Manual Pages
        this.add("manual.galacticraft.entry.vehicles_assembly.title", "Modular Electric Vehicles");
        this.add("manual.galacticraft.entry.vehicles_assembly.h1", "Part-by-Part Physical Assembly");
        this.add("manual.galacticraft.entry.vehicles_assembly.body1", "All planetary vehicles in Galacticraft 5 are 100% electric and assembled physically in-world. Craft chassis and modules across the 4 specialized 2x1 NASA Workshop Benches (Chassis, Electric Propulsion, Wheel/Locomotion, and Avionics/Accessories), place the chassis on the ground, and bolt each wheel, rotor, wing, motor, battery, seat, and gauge directly onto its 3D hardpoint.");
        this.add("manual.galacticraft.entry.vehicles_assembly.tip1", "Press [P] while seated (or Shift+Right-Click the hull) to open the blur-free Cockpit Console. Aim directly at any installed part with the Vehicle Wrench to remove only that exact part.");
        this.add("manual.galacticraft.entry.vehicles_assembly.flow_title", "4-Step Vehicle Assembly Workflow");
        this.add("manual.galacticraft.flow.vehicle.s1", "1. Fabricate & Place Chassis");
        this.add("manual.galacticraft.flow.vehicle.d1", "Build an Apollo LRV, Pressurized SEV, Mars 6x6, Helicopter, VTOL, or Airplane chassis.");
        this.add("manual.galacticraft.flow.vehicle.s2", "2. Bolt Locomotion / Lift Hardware");
        this.add("manual.galacticraft.flow.vehicle.d2", "Install wheels hub-by-hub, or rotors, wings, propellers, and retractable landing gear.");
        this.add("manual.galacticraft.flow.vehicle.s3", "3. Install Electric Motor & Powerplant");
        this.add("manual.galacticraft.flow.vehicle.d3", "Every vehicle needs an Electric Traction Motor plus Battery Bank, Solar Array, or RTG Core.");
        this.add("manual.galacticraft.flow.vehicle.s4", "4. Mount Seats, Gauges & Cabin Doors");
        this.add("manual.galacticraft.flow.vehicle.d4", "Snap analog gauges into dashboard sockets; pressurized cabins (SEV, 6x6, Aircraft) protect riders with zero suit O2 drain.");
        this.add("manual.galacticraft.entry.vehicles_assembly.flow_cap", "Aim at cabin doors or rear ramps with an empty hand + Shift+Right-Click to toggle them in-world.");
        this.add("manual.galacticraft.entry.vehicles_assembly.craft_bench", "Chassis Assembly Bench");
        this.add("manual.galacticraft.entry.vehicles_assembly.craft_bench_cap", "2x1 NASA blueprint drafting table for fabricating vehicle chassis.");
        this.add("manual.galacticraft.entry.vehicles_assembly.craft_wrench", "Vehicle Assembly Wrench");
        this.add("manual.galacticraft.entry.vehicles_assembly.craft_wrench_cap", "Highlights exact 3D hardpoints, detaches parts, and packs vehicles into Shipping Crates.");

        this.add("manual.galacticraft.entry.vehicles_crates.title", "Vehicle Crates & Rocket Cargo");
        this.add("manual.galacticraft.entry.vehicles_crates.h1", "Multi-Slot 2D Rocket Cargo Grid");
        this.add("manual.galacticraft.entry.vehicles_crates.body1", "Shift+Right-Click any assembled vehicle's chassis with a Vehicle Assembly Wrench to pack it into a portable Vehicle Shipping Crate. All installed parts, stored energy, AI configuration, and cargo are preserved inside DataComponents. Load the crate into your Rocket's 2D cargo grid to deploy vehicles on any planet or moon!");
        this.add("manual.galacticraft.entry.vehicles_crates.info1", "Crate Grid Footprints: SMALL (Apollo LRV, Micro-Drone) = 2x2 slots | MEDIUM (NASA SEV, Light Helicopter, Bush Plane) = 3x2 slots | LARGE (Mars 6x6, Heavy VTOL, Cargo Plane) = 4x3 slots.");

        this.add("manual.galacticraft.entry.vehicles_aero.title", "Planetary Aerodynamics & VTOL");
        this.add("manual.galacticraft.entry.vehicles_aero.h1", "Gravity, Atmosphere & Vacuum Propulsion");
        this.add("manual.galacticraft.entry.vehicles_aero.body1", "Vehicle physics couple directly to each world's real gravity and atmospheric pressure. Ground traction scales with sqrt(g), kicking up higher ballistic regolith arcs on the Moon (0.166G). Rotorcraft lift follows actuator-disc physics T ~ (P * R^2 * rho)^(1/3): Earth and Titan support Heavy Lift Rotors, thin Mars (0.006 atm) favors High-RPM Coaxial Mars Rotors, and airless worlds (Moon, Asteroids, Mercury) require Electric Vacuum VTOL Thrusters.");
        this.add("manual.galacticraft.entry.vehicles_aero.warn1", "Aerodynamic rotors and fixed-wing airplanes cannot generate lift in vacuum (pressure < 0.005 atm)! Install Electric VTOL Thrusters on rotorcraft or hybrid-VTOL wing pods before flying on airless moons.");
        this.add("manual.galacticraft.entry.vehicles_aero.h2", "Fixed-Wing Lift, Stall & Drone FPV");
        this.add("manual.galacticraft.entry.vehicles_aero.body2", "Airplanes compute real aerodynamic lift L = 0.5 * rho * V^2 * S * CL and stall speed V_stall. Use Up/Down Arrow keys (or cockpit levers) for Throttle, retract landing gear after liftoff, and equip High-Aspect Mars Wings for ultra-low stall speeds in thin CO2 air. Micro-Drones can also be piloted remotely in 1st-person FPV using the Drone Remote Controller.");
        this.add("manual.galacticraft.entry.vehicles_aero.tip2", "Tip: In dense atmospheres (Earth, Titan, Venus), high-speed flight forms wingtip condensation trails and propeller slipstream vortices.");

        this.add("manual.galacticraft.entry.vehicles_ai.title", "Autonomous AI Core Programming");
        this.add("manual.galacticraft.entry.vehicles_ai.h1", "Server-Authoritative 2.5D & 3D Autonomy");
        this.add("manual.galacticraft.entry.vehicles_ai.body1", "Install an AI Core Module into any vehicle's ai_core_slot and open the AI Mission Terminal from the Cockpit Console to automate planetary operations. Ground rovers run a NASA JPL ENav-inspired 2.5D costmap with crater-rim cliff sensors, parked-vehicle avoidance, and stuck recovery. Rotorcraft and airplanes execute 3D coarse-grid takeoff, cruise, glide-slope landing, and automatic go-around.");
        this.add("manual.galacticraft.entry.vehicles_ai.tip1", "When battery drops below 20% or cargo bays fill up, autonomous vehicles automatically enter RETURN_TO_BASE to recharge at their home pad and release moving chunk tickets cleanly.");
        this.add("manual.galacticraft.entry.vehicles_ai.flow_title", "4 Autonomous Mission Roles");
        this.add("manual.galacticraft.flow.ai.s1", "1. Science Explorer");
        this.add("manual.galacticraft.flow.ai.d1", "Patrols waypoints, triggers terrain scanning & geological drilling animations, and stores samples.");
        this.add("manual.galacticraft.flow.ai.s2", "2. Cargo Shuttle");
        this.add("manual.galacticraft.flow.ai.d2", "Shuttles items between Origin and Destination pads, lowering boarding ramps for Fabric Transfer API loading.");
        this.add("manual.galacticraft.flow.ai.s3", "3. Passenger Taxi");
        this.add("manual.galacticraft.flow.ai.d3", "Safely ferries Players and Moon Villagers between stations while keeping AI navigation active.");
        this.add("manual.galacticraft.flow.ai.s4", "4. Escort Patrol");
        this.add("manual.galacticraft.flow.ai.d4", "Tracks the owner at a safe ground convoy or overhead drone/helicopter escort offset.");
        this.add("manual.galacticraft.entry.vehicles_ai.flow_cap", "AI vehicles never hijack manual controls when switched back to Manual Mode in the Cockpit Console.");

        this.add("manual.galacticraft.entry.launch_logistics.title", "Interplanetary Cargo & Launch Automation");
        this.add("manual.galacticraft.entry.launch_logistics.h1", "Pad-to-Pad Autonomous Rocket Flights");
        this.add("manual.galacticraft.entry.launch_logistics.body1", "Pair a Launch Controller with a Cargo Loader, Cargo Unloader, and Fuel Loader adjacent to any formed Hangar Terminal launchpad. Assign a unique Local Frequency to each pad and set Destination Frequency to the target pad (even across planets or moons). Enable Auto-Launch and pick one of 7 triggers: Instant, Cargo Empty, Cargo Full, Rocket Fueled, 10s Delay, 30s Delay, or Redstone Signal.");
        this.add("manual.galacticraft.entry.launch_logistics.tip1", "Enable Chunkloading on energized Launch Controllers to keep remote pads loaded safely. If a destination pad is occupied or destroyed while a rocket is in transit, the rocket automatically returns to its origin pad without losing any cargo.");
        this.add("manual.galacticraft.entry.launch_logistics.flow_title", "Automated Interplanetary Supply Loop");
        this.add("manual.galacticraft.flow.launch.s1", "1. Cargo & Fuel Loading");
        this.add("manual.galacticraft.flow.launch.d1", "Cargo Loader and Fuel Loader fill the docked modular rocket's cargo bays and propellant tanks.");
        this.add("manual.galacticraft.flow.launch.s2", "2. Frequency Trigger");
        this.add("manual.galacticraft.flow.launch.d2", "Launch Controller detects the configured condition and initiates unmanned liftoff to Destination Frequency.");
        this.add("manual.galacticraft.flow.launch.s3", "3. Autonomous Transfer");
        this.add("manual.galacticraft.flow.launch.d3", "At Y >= 1200 the rocket resolves the global frequency index, transfers dimensions, and lands propulsively on the target pad.");
        this.add("manual.galacticraft.flow.launch.s4", "4. Unloading & Return");
        this.add("manual.galacticraft.flow.launch.d4", "Cargo Unloader empties the rocket into base storage; set the destination controller to Cargo Empty to send the rocket back!");
        this.add("manual.galacticraft.entry.launch_logistics.flow_cap", "Frequencies are globally unique across all dimensions and are automatically freed when a Launch Controller is broken.");

        this.add("subtitles.galacticraft.entity.vehicle.electric_motor", "Electric vehicle motor hums");
        this.add("subtitles.galacticraft.entity.vehicle.rotor_blades", "Rotor blades spin");
        this.add("subtitles.galacticraft.entity.vehicle.propeller", "Electric propeller whirs");
        this.add("subtitles.galacticraft.entity.vehicle.vtol_thruster", "Electric VTOL thruster fires");
        this.add("subtitles.galacticraft.entity.vehicle.gear_hydraulics", "Landing gear hydraulics actuate");

        this.add("manual.galacticraft.entry.recipe_index.title", "Global Search & EMI/REI");
        this.add("manual.galacticraft.entry.recipe_index.h1", "Cross-Linked Aerospace Index");
        this.add("manual.galacticraft.entry.recipe_index.body1", "Type in the top-right search bar to filter every chapter, machine, alloy, and planet instantaneously (accent-insensitive). Click any item icon anywhere in the manual to jump to its chapter, or use the EMI/REI button to inspect full crafting trees.");
        this.add("manual.galacticraft.entry.recipe_index.tip1", "Press [Shift + G] in-game to collapse or expand your Pinned Mission HUD card.");

        // Difficulty profiles, selection screen, command & environmental HUD
        this.add(Difficulty.EASY, "EASY");
        this.add(Difficulty.NORMAL, "NORMAL");
        this.add(Difficulty.HARDCORE, "HARDCORE");
        this.add(Difficulty.SCREEN_TITLE, "SELECT SURVIVAL DIFFICULTY");
        this.add(Difficulty.SCREEN_SUBTITLE, "Applies to all dimensions. Change via /galacticraft difficulty");
        this.add(Difficulty.SCREEN_FOOTER_HINT, "HUD adapts automatically to profile");
        this.add(Difficulty.SCREEN_CONFIRM, "CONFIRM PROFILE");
        this.add(Difficulty.SCREEN_SELECT, "SELECT");
        this.add(Difficulty.SCREEN_SELECTED, "[ SELECTED ]");
        this.add(Difficulty.METRIC_TEMPERATURE, "TEMPERATURE");
        this.add(Difficulty.METRIC_PRESSURE, "PRESSURE");
        this.add(Difficulty.METRIC_RADIATION, "RADIATION");
        this.add(Difficulty.METRIC_WEAR, "PART WEAR");
        this.add(Difficulty.EASY_ROLE, "Explorer / Arcade");
        this.add(Difficulty.EASY_TEMP, "0.25x - Mild");
        this.add(Difficulty.EASY_PRESSURE, "10s grace, 0.35x");
        this.add(Difficulty.EASY_RAD, "0.35x, fast decay");
        this.add(Difficulty.EASY_WEAR, "OFF (0.0x)");
        this.add(Difficulty.NORMAL_ROLE, "Recommended");
        this.add(Difficulty.NORMAL_TEMP, "1.0x - Realistic");
        this.add(Difficulty.NORMAL_PRESSURE, "8s grace, 1.0x");
        this.add(Difficulty.NORMAL_RAD, "1.0x, slow decay");
        this.add(Difficulty.NORMAL_WEAR, "1.0x (1x module)");
        this.add(Difficulty.HARDCORE_ROLE, "Aerospace Sim");
        this.add(Difficulty.HARDCORE_TEMP, "2.0x - Extreme");
        this.add(Difficulty.HARDCORE_PRESSURE, "2s grace, 2.0x");
        this.add(Difficulty.HARDCORE_RAD, "1.6x, persistent");
        this.add(Difficulty.HARDCORE_WEAR, "1.75x (manual)");
        this.add(Difficulty.COMMAND_CURRENT, "Current Galacticraft difficulty: %s");
        this.add(Difficulty.COMMAND_SET, "Galacticraft difficulty set to %s");
        this.add(Difficulty.COMMAND_INVALID, "Invalid difficulty '%s'. Use easy, normal, or hardcore.");

        this.add(Environment.HUD_TITLE, "ENV TELEMETRY");
        this.add(Environment.HUD_SEALED, "SEALED");
        this.add(Environment.HUD_EXPOSED, "EXPOSED");
        this.add(Environment.HUD_SAFE, "SAFE");
        this.add(Environment.HUD_ALERT, "ALERT");
        this.add(Environment.HUD_DANGER, "DANGER");
        this.add(Environment.HUD_TEMP_SHORT, "TEMP");
        this.add(Environment.HUD_PRES_SHORT, "PRES");
        this.add(Environment.HUD_RAD_SHORT, "RAD");
        this.add(Environment.HUD_DOSE, "DOSE");
        this.add(Environment.HUD_BREACH_IN, "BREACH IN %s");
        this.add(Environment.HUD_BREACH_ACTIVE, "BREACH ACTIVE");
        this.add(Environment.HUD_BODY_SHORT, "BODY %s");
        this.add(Environment.HUD_VACUUM, "VACUUM");
        this.add(Environment.HUD_HYPERBARIC, "HYPERB.");
        this.add(Environment.HUD_NOMINAL, "NOMINAL");

        // Space Suits (Dual-Line: 2 IVA + 4 EVA)
        this.item(GCItems.IVA_FLIGHT_HELMET, "IVA Flight Helmet");
        this.item(GCItems.IVA_FLIGHT_CHESTPLATE, "IVA Flight Suit Torso");
        this.item(GCItems.IVA_FLIGHT_LEGGINGS, "IVA Flight Trousers");
        this.item(GCItems.IVA_FLIGHT_BOOTS, "IVA Flight Boots");
        this.item(GCItems.IVA_ATMOS_HELMET, "IVA Atmospheric Helmet");
        this.item(GCItems.IVA_ATMOS_CHESTPLATE, "IVA Atmospheric Torso");
        this.item(GCItems.IVA_ATMOS_LEGGINGS, "IVA Atmospheric Leggings");
        this.item(GCItems.IVA_ATMOS_BOOTS, "IVA Atmospheric Boots");
        this.item(GCItems.EVA_ORBITAL_HELMET, "EVA Orbital Helmet");
        this.item(GCItems.EVA_ORBITAL_CHESTPLATE, "EVA Orbital Torso (PLSS)");
        this.item(GCItems.EVA_ORBITAL_LEGGINGS, "EVA Orbital Leggings");
        this.item(GCItems.EVA_ORBITAL_BOOTS, "EVA Orbital Boots");
        this.item(GCItems.CRYO_THERMAL_HELMET, "Cryo-Thermal EVA Helmet");
        this.item(GCItems.CRYO_THERMAL_CHESTPLATE, "Cryo-Thermal EVA Torso");
        this.item(GCItems.CRYO_THERMAL_LEGGINGS, "Cryo-Thermal EVA Leggings");
        this.item(GCItems.CRYO_THERMAL_BOOTS, "Cryo-Thermal EVA Boots");
        this.item(GCItems.HYPERBARIC_HAZARD_HELMET, "Hyperbaric Hazard Helmet");
        this.item(GCItems.HYPERBARIC_HAZARD_CHESTPLATE, "Hyperbaric Hazard Hard-Shell");
        this.item(GCItems.HYPERBARIC_HAZARD_LEGGINGS, "Hyperbaric Hazard Leggings");
        this.item(GCItems.HYPERBARIC_HAZARD_BOOTS, "Hyperbaric Hazard Boots");
        this.item(GCItems.MK4_DEEP_SPACE_HELMET, "Mk.IV Deep-Space Helmet");
        this.item(GCItems.MK4_DEEP_SPACE_CHESTPLATE, "Mk.IV Deep-Space Rig");
        this.item(GCItems.MK4_DEEP_SPACE_LEGGINGS, "Mk.IV Deep-Space Leggings");
        this.item(GCItems.MK4_DEEP_SPACE_BOOTS, "Mk.IV Deep-Space Boots");

        this.item(GCItems.PRESSURE_SEAL_MK1, "Pressure Seal Module Mk.I");
        this.item(GCItems.PRESSURE_SEAL_MK2, "Pressure Seal Module Mk.II");
        this.item(GCItems.THERMAL_REGULATOR_MK1, "Thermal Regulator Mk.I");
        this.item(GCItems.THERMAL_REGULATOR_MK2, "Thermal Regulator Mk.II");
        this.item(GCItems.CRYO_HEATER_MODULE, "Cryogenic Heater Module");
        this.item(GCItems.RADIATION_SHIELD_MK1, "Radiation Shield Liner Mk.I");
        this.item(GCItems.RADIATION_SHIELD_MK2, "Radiation Shield Liner Mk.II");
        this.item(GCItems.ACID_NEUTRALIZER_MODULE, "Acid Neutralizer Module");
        this.item(GCItems.SUIT_CAPACITOR_MODULE, "Suit Capacitor Module");
        this.item(GCItems.ANTI_RADIATION_PILL, "Anti-Radiation Pill");
        this.item(GCItems.RAD_AWAY_INJECTOR, "Rad-Away Injector");

        this.tag(GCItemTags.SUIT_MODULES_PRESSURE, "Suit Pressure Modules");
        this.tag(GCItemTags.SUIT_MODULES_THERMAL, "Suit Thermal Modules");
        this.tag(GCItemTags.SUIT_MODULES_RADIATION, "Suit Radiation Modules");
        this.tag(GCItemTags.SUIT_MODULES_AUXILIARY, "Suit Auxiliary Modules");

        this.add("key.galacticraft.toggle_suit_visor", "Toggle Suit Visor (Shift: Auto)");
        this.add(Suit.CLASS_IVA, "[IVA] Flight & Atmospheric Pressure Suit");
        this.add(Suit.CLASS_EVA, "[EVA] Pressurized Vacuum Exploration Suit");
        this.add(Suit.TOOLTIP_TEMP, "Thermal Envelope: %s to %s");
        this.add(Suit.TOOLTIP_PRESSURE_VACUUM, "Pressure Rating: Vacuum (0.0 atm) to %s");
        this.add(Suit.TOOLTIP_PRESSURE_IVA, "Pressure: %s-%s atm (Vacuum Bailout %sx)");
        this.add(Suit.TOOLTIP_RADIATION, "Radiation Shielding: %s%%");
        this.add(Suit.TOOLTIP_ACID_PARTIAL, "Acid Resistance: Partial (Upper Clouds)");
        this.add(Suit.TOOLTIP_ACID_FULL, "Acid Resistance: Full (Sulfuric Surface)");
        this.add(Suit.TOOLTIP_WEIGHT_IVA, "Mobility: 100% Speed (Zero Weight Penalty)");
        this.add(Suit.TOOLTIP_WEIGHT_EVA, "Weight Penalty: -%s%% at 1.0g (0%% in 0g)");
        this.add(Suit.TOOLTIP_VISOR_HINT, "Press [V] to Open/Close Visor (Shift+V: Auto)");
        this.add(Suit.MODULE_BAY_PRESSURE, "Suit Bay: Pressure Seal (Slot 1)");
        this.add(Suit.MODULE_BAY_THERMAL, "Suit Bay: Thermal Regulator (Slot 2)");
        this.add(Suit.MODULE_BAY_RADIATION, "Suit Bay: Radiation Shield (Slot 3)");
        this.add(Suit.MODULE_BAY_AUXILIARY, "Suit Bay: Auxiliary Systems (Slot 4)");
        this.add(Suit.MODULE_BONUS_PRESSURE, "Max Pressure: %s");
        this.add(Suit.MODULE_BONUS_BAILOUT, "IVA Vacuum Bailout: %s");
        this.add(Suit.MODULE_BONUS_THERMAL_BOTH, "Thermal Range: %s / %s");
        this.add(Suit.MODULE_BONUS_COLD, "Cryo Cold Protection: %s");
        this.add(Suit.MODULE_BONUS_RADIATION, "Radiation Attenuation: +%s%%");
        this.add(Suit.MODULE_BONUS_ACID, "Upgrades Sulfuric Acid Protection (+1 Stage)");
        this.add(Suit.MODULE_BONUS_WEAR, "Suit Wear Reduction: -%s%%");
        this.add(Suit.TOOLTIP_RAD_REDUCTION, "Removes up to %s mSv radiation dose");
        this.add(Suit.TOOLTIP_RAD_CLEAR_DEBUFFS, "Purges radiation sickness debuffs");
        this.add(Suit.VISOR_OPENED, "[SUIT] Helmet Visor OPEN (Unsealed)");
        this.add(Suit.VISOR_CLOSED, "[SUIT] Helmet Visor CLOSED (Hermetic)");
        this.add(Suit.VISOR_AUTO_ON, "[SUIT] Auto-Visor ENABLED");
        this.add(Suit.VISOR_AUTO_OFF, "[SUIT] Auto-Visor DISABLED");
        this.add(Suit.RAD_TREATED, "[MED] Radiation purged %s (Dose: %s)");
        this.add(Suit.GUI_TITLE, "EVA / IVA SUIT RIG");
        this.add(Suit.GUI_MODULES, "MODULES");
        this.add(Suit.GUI_LIFE_SUPPORT, "O2 / RIG");
        this.add(Suit.GUI_ACCESSORIES, "GEAR");
        this.add(Suit.GUI_TELEMETRY, "SUIT TELEMETRY");
        this.add(Suit.GUI_VISOR_SEALED, "VISOR: SEALED");
        this.add(Suit.GUI_VISOR_OPEN, "VISOR: OPEN");
        this.add(Suit.GUI_NO_SUIT, "NO SUIT");
        this.add(Suit.GUI_SEAL_HERMETIC, "HERMETIC");
        this.add(Suit.GUI_SEAL_BAILOUT, "BAILOUT %sx");
        this.add(Suit.GUI_SEAL_BREACHED, "UNSEALED");
        this.add(Suit.GUI_WEIGHT, "WT: -%s%% (1g)");

        // Phase 3: Unified Part Wear, Replaceable Machine Components & Repair
        this.item(GCItems.THERMAL_HEATING_COIL, "Thermal Heating Coil");
        this.item(GCItems.ACTUATOR_MODULE, "Servo Actuator Module");
        this.item(GCItems.AEROSPACE_REPAIR_KIT, "Aerospace Field Repair Kit");
        this.item(GCItems.LEAK_DETECTOR, "Atmospheric Leak Detector");
        this.item(GCItems.EMERGENCY_SEALANT, "Emergency Hull Sealant");
        this.block(GCBlocks.PRESSURE_GAUGE, "Room Pressure Gauge");
        this.block(GCBlocks.KLAXON_ALARM, "Habitat Klaxon Alarm");
        this.block(GCBlocks.BULKHEAD_DOOR, "Airtight Bulkhead Door");
        this.block(GCBlocks.METEOR_DEFLECTOR, "Meteor Deflector");
        this.block(GCBlocks.TEMPORARY_SEALANT, "Temporary Sealant Foam");
        this.item(GCItems.EM_SHIELDING_UPGRADE, "EM Grid Shielding Upgrade");
        this.add("gamerule.gcDisasterBlockDamage", "Galacticraft Disaster Block Damage");
        this.add("message.galacticraft.meteor_deflector.status", "Meteor Deflector: %s/%s gJ | Radius: %sm | Intercepted: %s");
        this.add("message.galacticraft.em_shielding.installed", "EM Shielding Upgrade installed: machine is now immune to grid surges.");
        this.add("message.galacticraft.em_shielding.already_installed", "This machine already has EM Shielding installed.");
        this.add("message.galacticraft.disaster.warning", "[ALERT] Incoming %s detected! Impact in %ss.");
        this.add("message.galacticraft.disaster.warning.notimer", "[ALERT] Incoming %s detected!");
        this.add("message.galacticraft.disaster.started", "[DISASTER] %s is now ACTIVE! Estimated duration: %ss.");
        this.add("message.galacticraft.disaster.started.notimer", "[DISASTER] %s is now ACTIVE!");
        this.add("message.galacticraft.disaster.escalated", "[ESCALATION] %s intensified to %s!");
        this.add("message.galacticraft.disaster.subsiding", "[UPDATE] %s is weakening to %s.");
        this.add("message.galacticraft.disaster.ended", "[ALL CLEAR] %s has subsided.");
        this.add("hud.galacticraft.disaster.warning", "WARNING: %s (%ss)");
        this.add("hud.galacticraft.disaster.warning.notimer", "WARNING: %s");
        this.add("hud.galacticraft.disaster.active", "ACTIVE: %s (%ss)");
        this.add("hud.galacticraft.disaster.active.notimer", "ACTIVE: %s");
        this.add("hud.galacticraft.disaster.sat", "SAT");
        this.add("hud.galacticraft.disaster.local", "LOC");
        this.add("disaster.galacticraft.dust_electrostatic_storm", "Electrostatic Dust Storm");
        this.add("disaster.galacticraft.meteor_shower", "Meteor Shower");
        this.add("disaster.galacticraft.solar_cme_storm", "Solar CME Storm");
        this.add("disaster.galacticraft.cryogenic_cold_wave", "Cryogenic Cold Wave");
        this.add("disaster.galacticraft.planetary_quake", "Planetary Tectonic Quake");
        this.add("disaster.galacticraft.acid_rain_corrosive_fog", "Acid Rain & Corrosive Fog");
        this.add("subtitles.galacticraft.disaster.dust_wind", "Dust storm howls");
        this.add("subtitles.galacticraft.disaster.cryo_wind", "Cryogenic wind whistles");
        this.add("subtitles.galacticraft.disaster.quake_rumble", "Ground rumbles");
        this.add("subtitles.galacticraft.disaster.cme_hum", "Geomagnetic static hums");
        this.add("subtitles.galacticraft.disaster.acid_sizzle", "Sulfuric acid sizzles");
        this.add("subtitles.galacticraft.disaster.deflector_beam", "Meteor deflector fires");
        this.add("subtitles.galacticraft.disaster.warning_siren", "Planetary disaster alert");
        this.add("subtitles.galacticraft.disaster.impact_thud", "Seismic meteor impact");
        this.add("subtitles.galacticraft.disaster.em_arc", "Electrostatic arc discharge");
        this.add("subtitles.galacticraft.disaster.distant_thunder", "Sulfuric atmospheric thunder");
        this.add("disaster.galacticraft.category.1", "CAT I — Mild");
        this.add("disaster.galacticraft.category.2", "CAT II — Moderate");
        this.add("disaster.galacticraft.category.3", "CAT III — Severe");
        this.add("disaster.galacticraft.category.4", "CAT IV — Extreme");
        this.add("manual.galacticraft.entry.planetary_disasters.title", "Planetary Disasters");
        this.add("manual.galacticraft.entry.planetary_disasters.h1", "Planetary & Orbital Event Engine");
        this.add("manual.galacticraft.entry.planetary_disasters.body1", "Each celestial body experiences dynamic planetary hazards after an initial landing grace period: electrostatic dust storms on Mars, meteor showers on airless worlds and stations, solar CME storms, cryogenic cold waves, tectonic moonquakes/marsquakes, and sulfuric acid storms on Venus. The Telemetry Analyzer doubles warning lead time when linked with an orbital survey or station.");
        this.add("manual.galacticraft.entry.planetary_disasters.tip1", "All impacts respect world claims, the gcDisasterBlockDamage gamerule, and never delete chests or powered machines (converting hits into repairable wear instead).");
        this.add("manual.galacticraft.entry.meteor_deflector.title", "Meteor Deflector & EM Shielding");
        this.add("manual.galacticraft.entry.meteor_deflector.h1", "Base Defense & Hardening");
        this.add("manual.galacticraft.entry.meteor_deflector.body1", "Power a Tier-2 Meteor Deflector with TRE energy to automatically vaporize incoming meteors within a 32-block radius. Right-click machines with an EM Grid Shielding Upgrade to immunize them against solar CME grid surges. Reinforce base windows with Strong Vacuum Glass.");
        this.add("manual.galacticraft.entry.meteor_deflector.tip1", "Disasters also yield rare opportunities: meteor showers drop meteoric iron and CME storms grant a +35% Telemetry Analyzer science bonus.");
        this.add("manual.galacticraft.hint.quantum_flight_ops", "Research Quantum Supercomputing Cores (Era 5) to unlock the Flight Ops app and Mk III deep-space telemetry.");
        this.add("manual.galacticraft.entry.modular_hangar_3d.h1", "Horizontal vs. Vertical Pads & Perimeter I/O");
        this.add("manual.galacticraft.entry.modular_hangar_3d.body1", "Horizontal Hangars (H1x1, H3x3) specialize in integration and maintenance: 1.5x assembly speed, higher initial build quality, and 2x repair speed, but Survival launches are locked (roll rockets to a Vertical or Landing Pad with a TEL Crawler; Creative bypasses the lock). Vertical Complexes (V1x1-V11x11) launch rockets directly and inflict baseline T-0 engine wear unless cooled by the Water Deluge buffer. Terminals accept zero direct pipes or cables: connect conduits to the 4 automatic color-coded perimeter ports (Blue = Water, Orange = Propellant/O2, Yellow = TRE Energy, Green = Cargo).");
        this.add("manual.galacticraft.entry.modular_hangar_3d.tip1", "Launching a Vertical pad with an empty Water Deluge tank displays a yellow dry-launch warning without blocking T-0, but applies full thermal wear to stage-0 engines.");
        this.add("manual.galacticraft.entry.landing_pad_3d.h1", "3D Beacon Deck & Secondary Upgrade Slots");
        this.add("manual.galacticraft.entry.landing_pad_3d.body1", "Landing Pads (3x3 up to 15x15) render a full 3D drainage deck with corner anti-collision beacons and automatic color-coded perimeter I/O ports. Open the Terminal's Upgrades & Diagnostics tab to install up to 2 adaptive modules from Propellant & Cryogenics, Safety & Defense, or Telemetry & Command (tier cap: 3x3 = Mk I, 5x5 = Mk II, 7x7+ = Mk III).");
        this.add("manual.galacticraft.entry.landing_pad_3d.tip1", "Landing Pads operate out of the box with 0 upgrades installed and can be paired directly with the Aerospace DataPad Flight Ops app.");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.title", "3D: Vehicle Service & Charging Pad");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.mb_title", "Reinforced Pad + Vehicle Pad Terminal");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.caption", "Assemble a flat 3x3 (rovers, drones, Astro Miner) or 5x5 (VTOL, airplanes, TEL) deck of Reinforced Launch Pads with a Vehicle Pad Terminal on the edge.");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.recipe", "Vehicle Pad Terminal Crafting");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.recipe_cap", "Automatically detects parked modular vehicles and Astro Miners to recharge TRE, unload cargo, and restore 100% hardpoint integrity.");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.h1", "Automated Fleet Servicing & Mk II Hard Cap");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.body1", "Connect TRE power to the Yellow perimeter port and item logistics to the Green perimeter port (the Terminal itself accepts zero direct inputs). Parked Modular Vehicles and Astro Miners automatically recharge, offload cargo, and repair PartWear all the way to 100% using animated service arms. The Upgrades tab exposes 2 internal slots restricted to TRE Power & Logistics and Maintenance, NDT & GSE (3x3 = Mk I, 5x5 = Mk II hard cap).");
        this.add("manual.galacticraft.entry.vehicle_pad_3d.tip1", "Use Vehicle Service Pads at mining outposts so autonomous rovers and Astro Miners continuously recharge, dump ore, and refurbish worn drills without manual repair kits.");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.title", "Adaptive Platform Upgrades & Deluge");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.h1", "6 Adaptive Families (Mk I -> Mk II -> Mk III)");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.body1", "All platforms use 6 unified adaptive upgrade families (1 module per family) installed directly inside the Terminal's Upgrades & Diagnostics tab: (1) Assembly & Welding (+35%/+75%/+140% speed & build quality), (2) Propellant & Cryogenics (2x/4x/8x flow & -50%/-90%/-100% zero boil-off), (3) Safety & Defense (-35%/-65%/-90% T-0 wear & Cat I-IV lightning/meteor defense), (4) Maintenance, NDT & GSE (Weibull report, 90%/100% repair, engine swap & -20% wear), (5) Telemetry & Command (512b / Dimension / Interplanetary link & -3%/-7%/-12% fuel), and (6) TRE Power & Logistics (100k/500k/2M GJ buffer & 2x/4x/8x cargo). Internal slot counts and tier locks scale with deck size: 1x1=2 (Mk I), 3x3=3 (Mk I), 5x5=4 (Mk II), 7x7=5 (Mk II), 9x9/11x11=6 (Mk III).");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.tip1", "Workbench substitution: remove a Mk I module from your pad to craft Mk II, and craft Mk III directly from Mk II. Breaking a formed platform safely drops all installed upgrades.");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.h2", "Timed Construction & Safety Interlocks");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.body2", "Installing or removing an upgrade runs a timed construction cycle saved in NBT: Mk I = 10s, Mk II = 25s, Mk III = 60s (scaled by difficulty: Easy 0.5x, Normal 1.0x, Hard 2.0x, Hardcore 3.0x, Creative 0s). While Families 1-4 are under construction, the proximity interlock blocks T-0 launches; Families 5-6 allow launches during work. Installing or removing any upgrade is strictly blocked whenever the staged rocket contains propellant (> 0 mB) or is in countdown/assembly.");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.tip2", "Drain propellant before servicing platform upgrades, and stock the Blue perimeter port with water so Vertical complexes mitigate T-0 thermal wear via the Water Deluge system.");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe1", "Assembly & Welding Upgrade (Mk I)");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe1_cap", "Accelerates rocket assembly (+35%) and boosts horizontal build quality; upgrades into Mk II and Mk III at the crafting table.");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe2", "Safety & Defense Upgrade (Mk I)");
        this.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe2_cap", "Activates Water Deluge mitigation (-35% T-0 wear) and Cat I-II hazard protection; upgrades into lightning and meteor defense at Mk II/III.");
        this.add("manual.galacticraft.entry.flight_ops_datapad.title", "Flight Ops & DataPad Antennas");
        this.add("manual.galacticraft.entry.flight_ops_datapad.h1", "Remote Multi-Pad Telemetry & Dispatch");
        this.add("manual.galacticraft.entry.flight_ops_datapad.body1", "Unlock Quantum Supercomputing Cores (Era 5) to activate the Flight Ops app inside your Aerospace DataPad OS (always unlocked in Creative). Right-click any formed Hangar, Landing, or Vehicle Terminal with the DataPad to pair an unlimited number of pads. Install a DataPad Antenna Module inside the DataPad Settings/Flight Ops slot: Mk I reaches 512 blocks, Mk II reaches across the same dimension, and Mk III reaches interplanetary distances. Effective link range is always min(DataPad Antenna Tier, Platform Telemetry Upgrade Tier).");
        this.add("manual.galacticraft.entry.flight_ops_datapad.tip1", "Flight Ops streams live 64-bit TRE energy, propellant, deluge water, vehicle repair status, Cat I-IV planetary disaster forecasts, and remote launch/abort controls across your entire space program.");
        this.add("manual.galacticraft.entry.flight_ops_datapad.recipe1", "DataPad Antenna Module (Mk I)");
        this.add("manual.galacticraft.entry.flight_ops_datapad.recipe1_cap", "Short-range 512-block Flight Ops transceiver; requires Telemetry Mk I+ on the paired platform.");
        this.add("manual.galacticraft.entry.flight_ops_datapad.recipe2", "DataPad Antenna Module (Mk II)");
        this.add("manual.galacticraft.entry.flight_ops_datapad.recipe2_cap", "Dimension-wide Flight Ops transceiver crafted from Mk I; requires Telemetry Mk II+ on the paired platform.");
        this.add("manual.galacticraft.entry.flight_ops_datapad.recipe3", "DataPad Antenna Module (Mk III)");
        this.add("manual.galacticraft.entry.flight_ops_datapad.recipe3_cap", "Interplanetary deep-space Ka-band/laser Flight Ops transceiver crafted from Mk II; requires Telemetry Mk III on the paired platform.");
        this.add("message.galacticraft.bulkhead.auto_on", "Bulkhead Auto-Containment: ENABLED");
        this.add("message.galacticraft.bulkhead.auto_off", "Bulkhead Auto-Containment: MANUAL");
        this.add("message.galacticraft.bulkhead.override", "Bulkhead Emergency Override active (3s)");
        this.add("message.galacticraft.leak_detector.leaks_found", "Leak Detector: %s breach/leak point(s) highlighted (10s)");
        this.add("message.galacticraft.leak_detector.sealed", "Leak Detector: Room sealed (%s kPa, %s blocks)");
        this.add("message.galacticraft.leak_detector.no_room", "Leak Detector: No pressurized enclosure detected");
        this.add("message.galacticraft.pressure_gauge.reading", "Room #%s | %s kPa | O2 %s%% | %s | Breaches: %s");
        this.add("message.galacticraft.pressure_gauge.unsealed", "Pressure Gauge: Unsealed / Vacuum");
        this.add(MachineStatus.MISSING_COMPONENTS, "Missing Internal Parts");
        this.add("wear.galacticraft.state.nominal", "Nominal");
        this.add("wear.galacticraft.state.worn", "Worn");
        this.add("wear.galacticraft.state.critical", "Critical");
        this.add("tooltip.galacticraft.part_wear", "Integrity: %s%% (%s)");
        this.add("tooltip.galacticraft.repair_kit.charges", "Field Charges: %s/%s");
        this.add("tooltip.galacticraft.repair_kit.desc", "Restores +%s%% integrity in the field (max %s%%)");
        this.add("message.galacticraft.repair_kit.repaired", "[REPAIR] %s restored: %s%% -> %s%%");
        this.add("message.galacticraft.repair_kit.repaired_vehicle", "[REPAIR] Vehicle hardpoint '%s': %s%% -> %s%%");
        this.add("message.galacticraft.repair_kit.cap_reached", "[REPAIR] Field repair cap (%s%%) reached - use Aerospace Refurbishment Bench for 100%%");
        this.add("message.galacticraft.repair_kit.nothing_to_repair", "[REPAIR] No worn gear or parts below 85%% found");
        this.add("message.galacticraft.maintenance.installed", "[PARTS] Installed %s (Slot %s/%s)");
        this.add("message.galacticraft.maintenance.swapped", "[PARTS] Swapped %s (Slot %s/%s)");
        this.add("ui.galacticraft.maintenance.title", "PARTS");
        this.add("ui.galacticraft.maintenance.tooltip_title", "Internal Components & Wear");
        this.add("ui.galacticraft.maintenance.tooltip_integrity", "Avg Integrity: %s%%");
        this.add("ui.galacticraft.maintenance.tooltip_eff", "Efficiency: %s%%");
        this.add("ui.galacticraft.maintenance.slot_empty", "Empty - Not Installed (0%)");
        this.add("ui.galacticraft.maintenance.click_install", "Click with part or empty hand to install");
        this.add("ui.galacticraft.maintenance.click_swap", "Click: pick up / swap | Shift/Right-click: quick extract");
        this.add("ui.galacticraft.maintenance.swap_all", "SWAP ALL");
        this.add("ui.galacticraft.maintenance.all_short", "ALL");
        this.add("ui.galacticraft.maintenance.swap_all_tip", "Install missing parts & replace worn components from inventory");
        this.add("ui.galacticraft.maintenance.easy_mode", "EASY (0x WEAR)");

        // Phase 4: EVA RCS (SAFER), Realistic Accessories, Diegetic Audio Subtitles, Sensor Glasses & Manual Entries
        this.item(GCItems.EVA_RCS_TANK, "EVA RCS Thruster Pack (SAFER)");
        this.item(GCItems.INFINITE_RCS_TANK, "Infinite EVA RCS Pack");
        this.item(GCItems.NITROGEN_TANK, "Auxiliary Nitrogen Tank (N2)");
        this.add("tooltip.galacticraft.nitrogen_tank.amount", "Nitrogen (N2): %s (%s/%s bar)");
        this.add("tooltip.galacticraft.nitrogen_tank.usage", "Equip in Accessory slots (4-7) alongside EVA RCS Pack for extra 100% Isp N2 reserve");
        this.add("tooltip.galacticraft.nitrogen_tank.refill", "Refill in Gas Compressor, Atmospheric Fractionator, or Crafting Table with Nitrogen Canister");
        this.add("category.galacticraft.gas_pressurization", "Gas Pressurization");
        this.add("jei.galacticraft.rcs_refill_info", "Use the Gas Compressor (insert any gas via pipes or a Fluid Canister, then place your tank in the fill slot) to pressurize EVA RCS Packs (N2 100% Isp / O2 70% Isp), Auxiliary Nitrogen Tanks, Oxygen Tanks, or future gas cylinders. You can also refill in a Crafting Table with a filled N2/O2 canister.");
        this.add("key.galacticraft.toggle_eva_rcs", "Toggle EVA RCS Thrusters");
        this.add("key.galacticraft.rcs_stabilize", "EVA RCS Inertial Brake");
        this.add("tooltip.galacticraft.rcs.propellant", "Propellant: %s");
        this.add("tooltip.galacticraft.rcs.pressure_gas", "Pressure: %s/%s bar [%s]");
        this.add("tooltip.galacticraft.rcs.usage_hint", "Accessory slot + EVA Chestplate | [H] Toggle | 0g 6-DOF & Low-G (<=0.45g) Space boost | [Z] Brake");
        this.add("message.galacticraft.rcs.missing_hardware", "EVA RCS requires an EVA Chestplate and an EVA RCS Pack in Accessory slots (4-7).");
        this.add("message.galacticraft.rcs.disabled", "EVA RCS: STANDBY [Press H to activate]");
        this.add("message.galacticraft.rcs.enabled_zerog", "EVA RCS: ACTIVE [0g 6-DOF | WASD + Space/Shift | Z Brake]");
        this.add("message.galacticraft.rcs.enabled_lowg", "EVA RCS: ACTIVE [Low-G Thrusters | Hold Space airborne | Z Cushion]");
        this.add("message.galacticraft.rcs.enabled_highg", "EVA RCS: ARMED [High gravity >0.45g — operates in 0g and low-gravity worlds]");
        this.add("ui.galacticraft.suit.tab_gear", "SUIT GEAR");
        this.add("ui.galacticraft.suit.tab_plss", "PLSS BOARD %s/4");
        this.add("ui.galacticraft.suit.rotate_hint", "Flip Front / Back (or drag preview to rotate 360)");
        this.add("ui.galacticraft.suit.creative_btn", "EVA / PLSS");
        this.add("ui.galacticraft.tank.dump_short", "DUMP");
        this.add("ui.galacticraft.tank.dump_title", "Dump Tank");
        this.add("ui.galacticraft.tank.dump_hint", "Click to empty this tank");
        this.add("ui.galacticraft.tank.dump_empty", "Tank is already empty");
        this.add("tooltip.galacticraft.shield_controller.depleted", "Status: DEPLETED (Recharge in Energy Storage Module)");
        this.add("tooltip.galacticraft.shield_controller.active_bonuses", "Active Field: -60/+120°C | +100 atm | +25% Rad | +1 Acid");
        this.add("tooltip.galacticraft.shield_controller.requires_suit", "Supplements equipped Space Suit (0 gJ standby; drains only under hazard)");
        this.add("message.galacticraft.shield_controller.collapsed", "[SHIELD] Active field collapsed (0 gJ) - recharge Shield Controller!");
        this.add("tooltip.galacticraft.frequency_module.channel", "UHF Radio Channel: %s");
        this.add("tooltip.galacticraft.frequency_module.desc", "Restores full external audio in vacuum via acoustic relay sensors");
        this.add("tooltip.galacticraft.frequency_module.scan_hint", "Shift + Right-Click: Cycle channel & sweep nearby beacons (256-512m)");
        this.add("message.galacticraft.frequency_module.beacon_locked", "[UHF %s] Beacon Locked: %s - %sm %s");
        this.add("message.galacticraft.frequency_module.no_beacon", "[UHF %s] No beacons detected within %sm");
        this.add("tooltip.galacticraft.oxygen_mask.role", "Facial breathing seal for IVA or unarmored exploration");
        this.add("tooltip.galacticraft.oxygen_mask.suit_note", "Optional with a closed Space Suit helmet (integrated visor seal)");
        this.add("tooltip.galacticraft.oxygen_gear.role", "PLSS oxygen routing manifold (required for IVA / unarmored)");
        this.add("tooltip.galacticraft.oxygen_gear.eva_scrubber", "EVA Upgrade: Closed-Loop CO2 Scrubber (-30% O2 burn)");
        this.add("tooltip.galacticraft.oxygen_tank.pressure_duration", "Pressure: %s/%s bar | Est. EVA: ~%s");
        this.add("tooltip.galacticraft.oxygen_tank.mass_1g", "1.0g Mass Penalty: -%s%% speed (0%% in 0g / Easy)");
        this.add("tooltip.galacticraft.oxygen_tank.hud_bar_time", "%s bar (~%s remaining)");
        this.add("tooltip.galacticraft.sensor_glasses.inspect", "Aerospace Engineer's HUD: inspect live power, fluid & wear on look");
        this.add("tooltip.galacticraft.sensor_glasses.hardcore", "Hardcore Visor Upgrade: unlocks numeric temp/pressure/rad HUD");
        this.add("tooltip.galacticraft.sensor_glasses.slot_hint", "Fits Helmet slot or Gear Accessory slots (4-7)");
        this.add("tooltip.galacticraft.infinite", "INFINITE");
        this.add("tooltip.galacticraft.suit.visor_button.toggle", "Click: Toggle Visor (V)");
        this.add("tooltip.galacticraft.suit.visor_button.auto_on", "Shift+Click: Auto-Visor [ON]");
        this.add("tooltip.galacticraft.suit.visor_button.auto_off", "Shift+Click: Auto-Visor [OFF]");
        this.add("ui.galacticraft.suit.visor_none", "VISOR --");
        this.add("ui.galacticraft.suit.telemetry_rad", "RAD: %s%%");
        this.add("ui.galacticraft.suit.acid_full", "ACID: FULL");
        this.add("ui.galacticraft.suit.acid_part", "ACID: PART.");
        this.add("ui.galacticraft.suit.acid_none", "ACID: NONE");
        this.add("tooltip.galacticraft.refurbish.part_input.title", "Aerospace Part Input (4 Domains)");
        this.add("tooltip.galacticraft.refurbish.part_input.desc", "Insert worn Space Suits, Modules, Vehicle Parts, Machine Parts, or Rockets");
        this.add("tooltip.galacticraft.refurbish.mat_input.title", "Repair Material or Coating");
        this.add("tooltip.galacticraft.refurbish.mat_input.repair", "Repair: Aluminum/Steel/Titanium Plates, Niobium, Ablative Tile");
        this.add("tooltip.galacticraft.refurbish.mat_input.coat", "Rocket Coat: Lead, Ablative Tile, SOFI, Lonsdaleite, C-103");
        this.add("message.galacticraft.antirad.no_dose", "[MED] Radiation dose is already nominal (0 mSv)");
        this.add("message.galacticraft.rocket.landing_gear.deployed", "[LANDING GEAR] Deployed");
        this.add("message.galacticraft.rocket.landing_gear.retracted", "[LANDING GEAR] Retracted");
        this.add("message.galacticraft.rocket.landing_gear.missing", "[LANDING GEAR] No landing_gear module equipped on this rocket.");

        // Diegetic Suit Audio Subtitles
        this.add("subtitles.galacticraft.suit.geiger_click", "Geiger counter clicks");
        this.add("subtitles.galacticraft.suit.decompression_alarm", "Suit decompression alarm");
        this.add("subtitles.galacticraft.suit.thermal_alert", "Suit thermal caution chime");
        this.add("subtitles.galacticraft.suit.repair_tool", "Aerospace repair tool whirs");
        this.add("subtitles.galacticraft.suit.visor_seal", "Helmet visor seals");
        this.add("subtitles.galacticraft.suit.rcs_thruster", "EVA RCS cold-gas thrusters fire");
        this.add("subtitles.galacticraft.suit.oxygen_low", "Suit low-oxygen alert");
        this.add("subtitles.galacticraft.suit.shield_overload", "Active shield field collapses");

        // Manual 3D — Phase 4 Entries (Difficulty, Planetary Hazards, Space Suits/RCS/Accessories, Unified Part Wear)
        this.add("manual.galacticraft.entry.difficulty_profiles.title", "Difficulty Profiles (Easy / Normal / Hardcore)");
        this.add("manual.galacticraft.entry.difficulty_profiles.h1", "Choose Your Aerospace Simulation Depth");
        this.add("manual.galacticraft.entry.difficulty_profiles.body1", "Galacticraft 5 adapts planetary survival, HUD telemetry, metabolic oxygen burn, and part wear across three world profiles changeable anytime via /galacticraft difficulty: EASY (guided HUD, 0x wear, gentle hazards), NORMAL (clean telemetry, balanced realistic survival, 1x pre-installed machine parts), and HARDCORE (minimal icon HUD unlocked with Sensor Glasses, persistent radiation dose, 3x3 manual machine cell assembly, and 1.75x wear).");
        this.add("manual.galacticraft.entry.difficulty_profiles.info1", "Tip: Equip Sensor Glasses in an Accessory slot during Hardcore to inspect live machine metrics and restore numeric environmental telemetry.");

        this.add("manual.galacticraft.entry.planetary_hazards.title", "Planetary Hazards & Radiation Medicine");
        this.add("manual.galacticraft.entry.planetary_hazards.h1", "Temperature, Pressure & Ionizing Radiation");
        this.add("manual.galacticraft.entry.planetary_hazards.body1", "Every celestial body tracks real NASA/JPL day-night temperatures (locked 1:1 with the planetary sun angle), barometric pressure (vacuum 0 atm vs Venus 92 atm and Gas Giant abyssal cores up to 211+ atm), and ionizing radiation (up to 500 mSv/h on Io and 225 mSv/h on Europa, while Callisto sits safely outside Jupiter's radiation belts!). Sealed habitats, pressurized rovers, rockets, and solid cavern ceilings neutralize hazards.");
        this.add("manual.galacticraft.entry.planetary_hazards.warn1", "Watch your body temperature (37C nominal) and accumulated radiation dose (0-1000 mSv). Carrying an unshielded Radioisotope Core adds +12 mSv/h locally.");
        this.add("manual.galacticraft.entry.planetary_hazards.h2", "Countermeasures & Decontamination");
        this.add("manual.galacticraft.entry.planetary_hazards.body2", "In Normal mode, low radiation doses decay slowly inside shelter; in Hardcore, accumulated dose is persistent and requires medical treatment. Keep Anti-Radiation Pills (-250 mSv) and Rad-Away Injectors (-600 mSv + debuff purge) ready before Jovian expeditions.");
        this.add("manual.galacticraft.entry.planetary_hazards.tip2", "Listen for diegetic helmet alerts: Geiger click frequency scales logarithmically with mSv/h, and subtle visor frost/heat/static vignettes warn you before damage begins.");

        this.add("manual.galacticraft.entry.spacesuits_and_gear.title", "Dual-Line 3D Space Suits, EVA RCS & Gear");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.h1", "IVA Flight vs. EVA Vacuum Suits & Visor Seal");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.body1", "Space suits span 2 lightweight IVA tiers (0% weight penalty, 3x-4x emergency vacuum bailout) and 4 heavy EVA tiers (Orbital, Cryo-Thermal, Hyperbaric Hazard, Mk.IV Deep-Space) with full 3D PLSS backpacks and animated visors (press V; Shift+V toggles Auto-Visor). Closed helmets integrate facial sealing, EVA chestplates integrate basic PLSS routing, and slots 8-11 house 4 modular upgrade cards (Pressure, Thermal, Radiation, Auxiliary).");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.tip1", "Protection scales with equipped pieces (1/4=20%, 2/4=45%, 3/4=70%, 4/4=100% hermetic). Opening your visor lets you eat, but breaks vacuum sealing!");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.flow_title", "Space Suit Progression");
        this.add("manual.galacticraft.flow.suit.s1", "IVA Flight / Atmos");
        this.add("manual.galacticraft.flow.suit.d1", "0% weight, pressurized cabins, Titan & Venus cloud decks");
        this.add("manual.galacticraft.flow.suit.s2", "Tier 1: EVA Orbital");
        this.add("manual.galacticraft.flow.suit.d2", "Vacuum rated (-120..+120C), Moon, Mars, Orbit & Asteroids");
        this.add("manual.galacticraft.flow.suit.s3", "Tier 2: Cryo-Thermal");
        this.add("manual.galacticraft.flow.suit.d3", "-220..+280C, 55% Rad, Mercury, Callisto, Enceladus & Titan");
        this.add("manual.galacticraft.flow.suit.s4", "Tier 3: Hyperbaric");
        this.add("manual.galacticraft.flow.suit.d4", "250 atm + Full Acid, -250..+520C, Venus Surface & Saturn");
        this.add("manual.galacticraft.flow.suit.s5", "Tier 4: Mk.IV Deep-Space");
        this.add("manual.galacticraft.flow.suit.d5", "500 atm, 98% Rad, -270..+700C, Io, Europa & Gas Giant Cores");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.flow_cap", "Combine any tier with Pressure Seal, Thermal Regulator, Radiation Shield, and Acid Neutralizer modules.");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.h2", "SAFER EVA RCS, Active Shield & Life-Support Gear");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.body2", "Equip the EVA RCS Thruster Pack in an Accessory slot (4-7) with any EVA chestplate to maneuver freely in 0g open vacuum (WASD + Space/Shift; hold Z for inertial brake). Refill it with Nitrogen N2 (100% Isp) or Oxygen O2 (70% Isp in the Oxygen Compressor). Oxygen Gear acts as a -30% closed-loop CO2 scrubber on EVA suits; Shield Controller (120k gJ) adds active thermal/barometric/radiation boosting only under hazard; Frequency Module restores vacuum audio and scans beacons (Shift+Right-Click); Sensor Glasses provide an Engineer's inspection HUD.");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.info2", "Oxygen tanks (150/220/300 bar COPV) scale burn slightly with exertion and automatically chime when switching from Primary Tank 1 to Secondary Oxygen Pack (SOP) Tank 2.");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.craft_rcs", "EVA RCS Thruster Pack (SAFER)");
        this.add("manual.galacticraft.entry.spacesuits_and_gear.craft_rcs_cap", "Craft with Compressed Aluminum, Atmospheric Valves, Small Oxygen Tanks, and a Basic Wafer.");

        this.add("manual.galacticraft.entry.part_wear.title", "Unified Part Wear & Aerospace Maintenance");
        this.add("manual.galacticraft.entry.part_wear.h1", "4 Domains, Zero Permanent Destruction");
        this.add("manual.galacticraft.entry.part_wear.body1", "Suits & modules, modular vehicle hardpoints, replaceable machine components, and rocket stages share a single 0-100% integrity scale (NOMINAL 50-100%, WORN 15-49%, CRITICAL 0-14%). Parts NEVER vanish at 0%: they lose efficiency until repaired. In Normal, machines arrive with 1 pre-installed module; in Hardcore, newly placed machines start empty (0/N) and accept individual cells (e.g., 9 Blue Solar Wafers in a 3x3 Solar Panel grid) via right-click hot-swap or the lateral PARTS drawer.");
        this.add("manual.galacticraft.entry.part_wear.tip1", "Use the Aerospace Repair Kit in the field (+40% up to 85% cap) and restore any worn part from all 4 domains back to 100% NOMINAL on the Aerospace Refurbishment Bench.");
        this.add("manual.galacticraft.entry.part_wear.craft_kit", "Aerospace Repair Kit");
        this.add("manual.galacticraft.entry.part_wear.craft_kit_cap", "8 field charges, rechargeable on an anvil with Compressed Aluminum, Steel, or Tin.");

        // Interactive Tower Elevator Floor Selector (V5x5..V11x11)
        this.add("ui.galacticraft.elevator.title", "Elevator Control");
        this.add("ui.galacticraft.elevator.status.ready", "READY");
        this.add("ui.galacticraft.elevator.status.moving", "IN TRANSIT");
        this.add("ui.galacticraft.elevator.at_floor", "Docked: %s");
        this.add("ui.galacticraft.elevator.heading_to", "Heading to: %s");
        this.add("ui.galacticraft.elevator.calling", "Calling elevator to %s...");
        this.add("ui.galacticraft.elevator.here", "[YOU]");
        this.add("ui.galacticraft.elevator.capsule_tag", "[CAPSULE]");
        this.add("ui.galacticraft.elevator.hint", "1-9 Hotkey | Shift+Click Quick Call");
        this.add("ui.galacticraft.elevator.floor.capsule_access", "Capsule Access");
        this.add("ui.galacticraft.elevator.floor.ground", "Ground Deck");
        this.add("ui.galacticraft.elevator.floor.lower_tower", "Lower Tower");
        this.add("ui.galacticraft.elevator.floor.mid_catwalk", "Mid Catwalk");
        this.add("ui.galacticraft.elevator.floor.upper_catwalk", "Upper Catwalk");
        this.add("ui.galacticraft.elevator.floor.lower_service", "Lower Service Deck");
        this.add("ui.galacticraft.elevator.floor.mid_umbilical", "Mid Umbilical Deck");
        this.add("ui.galacticraft.elevator.floor.upper_umbilical", "Upper Umbilical Deck");
        this.add("ui.galacticraft.elevator.floor.crew_access", "Crew Access Arm");
        this.add("ui.galacticraft.elevator.floor.olm_deck", "OLM Launch Table");
        this.add("ui.galacticraft.elevator.floor.booster_stage", "Booster Stage Deck");
        this.add("ui.galacticraft.elevator.floor.qd_umbilical", "QD Umbilical Deck");
        this.add("ui.galacticraft.elevator.floor.upper_stage", "Upper Stage Deck");
        this.add("ui.galacticraft.elevator.floor.chopsticks_deck", "Chopsticks Catch Deck");
        this.add("ui.galacticraft.elevator.floor.booster_deck", "Booster Integration");
        this.add("ui.galacticraft.elevator.floor.core_stage", "Core Stage Deck");
        this.add("ui.galacticraft.elevator.floor.sky_crane_deck", "Sky-Crane Crown Deck");

        // Campus Laboratories (vertical_11x11 Endgame)
        this.add("campus_lab.galacticraft.ne_engineering", "Engineering Annex (NE)");
        this.add("campus_lab.galacticraft.nw_cleanroom", "Cleanroom Payload Lab (NW)");
        this.add("campus_lab.galacticraft.se_propellant", "Propellant Control Bunker (SE)");
        this.add("campus_lab.galacticraft.sw_crawler", "Crawler & GSE Bay (SW)");
        this.add("campus_lab.galacticraft.workbench.ne_characterization", "Characterization & Testing Bench");
        this.add("campus_lab.galacticraft.workbench.ne_tuning", "Tuning & Overclock Console");
        this.add("campus_lab.galacticraft.workbench.ne_weibull", "Weibull & FEA Simulation Station");
        this.add("campus_lab.galacticraft.workbench.nw_optical", "Optical & Satellite Metrology Bench");
        this.add("campus_lab.galacticraft.workbench.nw_tvac", "Thermal Vacuum (TVAC) Chamber");
        this.add("campus_lab.galacticraft.workbench.nw_astrobiology", "Astrobiology & Hydroponics Rack");
        this.add("campus_lab.galacticraft.workbench.se_propellant_mixer", "Free Propellant Mixing Console");
        this.add("campus_lab.galacticraft.workbench.se_gcms_static_fire", "Static Fire & GC/MS Bench");
        this.add("campus_lab.galacticraft.workbench.se_subcooling", "2K Cryogenic Subcooling Manifold");
        this.add("campus_lab.galacticraft.workbench.sw_hover_rd", "Hovercraft & Vehicle R&D Bench");
        this.add("campus_lab.galacticraft.workbench.sw_cnc", "5-Axis CNC & Overhaul Center");
        this.add("campus_lab.galacticraft.workbench.sw_hydraulic_pit", "Hydraulic Fatigue Press & Pit");
        this.add("ui.galacticraft.campus_lab.workbench_preview", "[%s] %s — Station online");
        this.add("ui.galacticraft.campus_lab.cleanroom_door.opened", "Cleanroom Hermetic Gate — OPEN");
        this.add("ui.galacticraft.campus_lab.cleanroom_door.closed", "Cleanroom Hermetic Gate — SEALED");
        this.add("ui.galacticraft.lighting.title", "Lighting Breaker Panel");
        this.add("ui.galacticraft.lighting.badge.auto_night", "AUTO · NIGHT");
        this.add("ui.galacticraft.lighting.badge.auto_day", "AUTO · DAY");
        this.add("ui.galacticraft.lighting.btn.all_on", "All ON");
        this.add("ui.galacticraft.lighting.btn.all_off", "All OFF");
        this.add("ui.galacticraft.lighting.btn.auto_on", "Auto: ON");
        this.add("ui.galacticraft.lighting.btn.auto_off", "Auto: OFF");
        this.add("ui.galacticraft.lighting.state.on", "ON");
        this.add("ui.galacticraft.lighting.state.off", "OFF");
        this.add("ui.galacticraft.lighting.state.standby_day", "DAY STANDBY");
        this.add("ui.galacticraft.lighting.zone.deck", "Deck & Perimeter");
        this.add("ui.galacticraft.lighting.zone.tower", "Tower & Gantry");
        this.add("ui.galacticraft.lighting.zone.lab_ne", "NE Engineering Lab");
        this.add("ui.galacticraft.lighting.zone.lab_nw", "NW Cleanroom Lab");
        this.add("ui.galacticraft.lighting.zone.lab_se", "SE Propellant Bunker");
        this.add("ui.galacticraft.lighting.zone.lab_sw", "SW Crawler & GSE Bay");
        this.add("ui.galacticraft.lighting.zone_on", "Lighting [%s] — ON");
        this.add("ui.galacticraft.lighting.zone_off", "Lighting [%s] — OFF");
        this.add("ui.galacticraft.lighting.all_on", "Platform Lighting — ALL ON");
        this.add("ui.galacticraft.lighting.all_off", "Platform Lighting — ALL OFF");
        this.add("ui.galacticraft.lighting.auto_on", "Exterior Photocell Auto-Night — ENABLED");
        this.add("ui.galacticraft.lighting.auto_off", "Exterior Photocell Auto-Night — MANUAL");
        this.add("ui.galacticraft.lighting.hint", "1-6: Zone · A: Auto · ESC: Close");
        this.add("commands.galacticraft.admin.platform.no_v11", "No formed Vertical 11x11 launch platform found within 96 blocks");
        this.add("commands.galacticraft.admin.platform.unknown_lab", "Unknown campus lab '%s' (expected ne, nw, se, sw, or all)");
        this.add("commands.galacticraft.admin.platform.lab_installed", "Installed Campus Lab upgrade: %s");
        this.add("commands.galacticraft.admin.platform.lab_removed", "Removed Campus Lab upgrade: %s");
        this.add("commands.galacticraft.admin.platform.lab_status", "Installed Campus Labs: %s (%s/%s)");
        this.add("ui.galacticraft.elevator.floor.top_deck", "Top Deck");

        // Campus Lab Construction Kits (11x11 Endgame Infrastructure)
        this.item(GCItems.CAMPUS_LAB_KIT_NE_ENGINEERING, "Campus Lab Kit: Engineering Annex (NE)");
        this.item(GCItems.CAMPUS_LAB_KIT_NW_CLEANROOM, "Campus Lab Kit: Cleanroom Payload (NW)");
        this.item(GCItems.CAMPUS_LAB_KIT_SE_PROPELLANT, "Campus Lab Kit: Propellant Bunker (SE)");
        this.item(GCItems.CAMPUS_LAB_KIT_SW_CRAWLER, "Campus Lab Kit: Crawler & GSE Bay (SW)");
        this.add("tooltip.galacticraft.campus_lab_kit.requires_11x11", "Requires formed Vertical 11x11 Platform");
        this.add("tooltip.galacticraft.campus_lab_kit.build_time", "Base build time: %ss (scaled by difficulty)");
        this.add("tooltip.galacticraft.campus_lab_kit.non_blocking", "Interdicts Lab bay only — central pad stays open");

        // Phase 1B: Aerospace Visor, IE Multiblocks & Pilot Industrial Arc Furnace
        this.item(GCItems.AEROSPACE_VISOR, "Aerospace Visor");
        this.add("tooltip.galacticraft.aerospace_visor.hud", "Displays diegetic 3D sub-zone telemetry and click actions.");
        this.add("tooltip.galacticraft.aerospace_visor.suit_integrated", "Equip in Helmet or Accessory slot (auto-integrated into Space Helmets).");

        this.block(GCBlocks.METALLURGY_CORE, "Metallurgy Core");
        this.block(GCBlocks.CHEMISTRY_CORE, "Chemistry Core");
        this.block(GCBlocks.MACHINING_CORE, "Machining Core");
        this.block(GCBlocks.PROPULSION_CORE, "Propulsion Core");
        this.block(GCBlocks.SCIENCE_CORE, "Science Core");
        this.block(GCBlocks.AEROSPACE_CHASSIS, "Aerospace Chassis");
        this.block(GCBlocks.HEAVY_ENGINEERING_BLOCK, "Heavy Engineering Block");
        this.block(GCBlocks.UNIVERSAL_IO_PORT, "Universal I/O Port");
        this.block(GCBlocks.ENERGY_IO_PORT, "Energy I/O Port");
        this.block(GCBlocks.FLUID_IO_PORT, "Fluid I/O Port");
        this.block(GCBlocks.ITEM_IO_PORT, "Item I/O Port");
        this.block(GCBlocks.REINFORCED_CHAMBER_GLASS, "Reinforced Chamber Glass");
        this.block(GCBlocks.INDUSTRIAL_ARC_FURNACE, "Industrial Arc Furnace");
        this.block(GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY, "Industrial Multiblock Structure");

        this.add("tooltip.galacticraft.core.wrench_hint", "Right-click with Standard Wrench once built to assemble.");
        this.add("tooltip.galacticraft.hold_shift_multiblocks", "Hold [Shift] to list multiblocks in this category.");
        this.add("tooltip.galacticraft.core.metallurgy.list", "Multiblocks: Industrial Arc Furnace (3x2x2), Vacuum Infuser, Autoclave, Regolith Desorber");
        this.add("tooltip.galacticraft.core.chemistry.list", "Multiblocks: Distillation Refinery, Cryogenic Gas Plant, Sabatier Reactor, Acid Leaching");
        this.add("tooltip.galacticraft.core.machining.list", "Multiblocks: Aerospace CNC Lathe, Rocket Workbench, Vehicle Assembly Bay");
        this.add("tooltip.galacticraft.core.propulsion.list", "Multiblocks: Base Static Fire Test Stand");
        this.add("tooltip.galacticraft.core.science.list", "Multiblocks: R&D Terminal, Data Link Antenna, Orbital Zero-G Chamber");

        this.add("tooltip.galacticraft.structural.chassis", "Shared industrial multiblock structural frame.");
        this.add("tooltip.galacticraft.structural.heavy_engineering", "Heavy load-bearing industrial transformer and drive block.");
        this.add("tooltip.galacticraft.structural.universal_io", "Universal I/O Port (accepted in Easy and Normal difficulties).");
        this.add("tooltip.galacticraft.structural.energy_io", "Dedicated Energy I/O Port (required for power ports in Hardcore).");
        this.add("tooltip.galacticraft.structural.fluid_io", "Dedicated Fluid I/O Port (required for fluid ports in Hardcore).");
        this.add("tooltip.galacticraft.structural.item_io", "Dedicated Item I/O Port (required for item ports in Hardcore).");
        this.add("tooltip.galacticraft.structural.chamber_glass", "Reinforced borosilicate observation glass for industrial chambers.");

        this.add("alloy.galacticraft.treatment.none", "Standard");
        this.add("alloy.galacticraft.treatment.annealed", "Annealed");
        this.add("alloy.galacticraft.treatment.tempered", "Tempered");
        this.add("alloy.galacticraft.treatment.refractory", "Refractory");
        this.add("tooltip.galacticraft.alloy_formulation.summary", "Alloy Formulation: %s | %s");
        this.add("tooltip.galacticraft.alloy_formulation.stats", "Mass %s%% | Pressure %s%% | Thermal +%s K");

        this.add("subzone.galacticraft.arc_furnace.crucible", "Crucible");
        this.add("subzone.galacticraft.arc_furnace.crucible.hint", "Click with metal/dopant to load, or empty hand to take output");
        this.add("subzone.galacticraft.arc_furnace.lever", "Arc Lever");
        this.add("subzone.galacticraft.arc_furnace.lever.hint", "Click to toggle Arc Ignition");
        this.add("subzone.galacticraft.arc_furnace.quench", "Quench Drawer");
        this.add("subzone.galacticraft.arc_furnace.quench.hint", "Click to cycle Annealed / Tempered quench");
        this.add("subzone.galacticraft.arc_furnace.panel", "Control Panel");
        this.add("subzone.galacticraft.arc_furnace.panel.hint", "Click to open Industrial GUI");

        this.add("gui.galacticraft.arc_furnace.ratio", "%s");
        this.add("gui.galacticraft.arc_furnace.arc_on", "ARC");
        this.add("gui.galacticraft.arc_furnace.arc_off", "OFF");
        this.add("gui.galacticraft.arc_furnace.io_map", "I/O Map");
        this.add("gui.galacticraft.io_floorplan.title", "Multiblock I/O");
        this.add("gui.galacticraft.io_floorplan.hint", "LMB/RMB: change mode");
        this.add("gui.galacticraft.io_port.disabled", "Disabled");
        this.add("gui.galacticraft.io_port.energy", "Energy");
        this.add("gui.galacticraft.io_port.item_in", "Item In");
        this.add("gui.galacticraft.io_port.item_out", "Item Out");
        this.add("gui.galacticraft.io_port.item_both", "Item I/O");
        this.add("gui.galacticraft.io_port.fluid_in", "Fluid In");
        this.add("gui.galacticraft.io_port.fluid_out", "Fluid Out");
        this.add("tooltip.galacticraft.io_port.cycle_hint", "Left-click: next mode | Right-click: previous");
        this.add("tooltip.galacticraft.arc_furnace.thermal", "Crucible Temperature: %s K");
        this.add("tooltip.galacticraft.arc_furnace.ratio_hint", "Mix %s: consumes %s Base + %s Dopant -> %s Alloys (click to cycle)");
        this.add("tooltip.galacticraft.arc_furnace.treatment_hint", "Click to cycle quench treatment (Standard, Annealed -mass, Tempered +pressure)");
        this.add("tooltip.galacticraft.arc_furnace.arc_hint", "Toggle electric arc ignition");

        this.add("manual.galacticraft.multiblock.project_hologram", "Project Hologram in World");
        this.add("manual.galacticraft.multiblock.mode_3d", "3D Design");
        this.add("manual.galacticraft.multiblock.mode_blocks", "Build Blocks");
        this.add("manual.galacticraft.multiblock.drag_hint_3d", "Drag to rotate formed 3D machine");
        this.add("tooltip.galacticraft.waila.assembling", "Assembling: %s%%");
        this.add("tooltip.galacticraft.waila.status_active", "Status: Active (%s%%)");
        this.add("tooltip.galacticraft.waila.status_idle", "Status: Standby");
        this.add("tooltip.galacticraft.waila.energy", "Energy: %s / %s");
        this.add("message.galacticraft.hologram.projected", "Hologram projected: %s (DataPad: re-anchor / Shift: layer | Creative Shift+Wrench: build)");
        this.add("message.galacticraft.hologram.anchored", "Multiblock hologram anchored at %s");
        this.add("message.galacticraft.hologram.layer", "Hologram layer %s / %s");
        this.add("message.galacticraft.hologram.cleared", "Multiblock hologram cleared");

        this.add("manual.galacticraft.entry.industrial_arc_furnace.title", "Industrial Arc Furnace (3x2x2)");
        this.add("manual.galacticraft.entry.industrial_arc_furnace.mb_title", "Industrial Arc Furnace 3x2x2");
        this.add("manual.galacticraft.entry.industrial_arc_furnace.caption", "Right-click the Metallurgy Core with a Standard Wrench to run 4-stage mechanical assembly.");
        this.add("manual.galacticraft.entry.industrial_arc_furnace.h1", "3D Sub-Zones & Alloy Formulation");
        this.add("manual.galacticraft.entry.industrial_arc_furnace.body1", "Load base metals and dopants directly into the open front crucible (or click with an empty hand to take finished ingots), and click the left Control Panel to open the Industrial GUI. Open the Multiblock I/O side tab to freely configure each physical port (#1-#3) between Energy, Item In, Item Out, Item I/O, or Disabled. Equip the Aerospace Visor (or any Space Helmet) for live diegetic telemetry.");
        this.add("manual.galacticraft.entry.industrial_arc_furnace.tip1", "In Hardcore mode, replace Universal I/O Ports with dedicated Energy (#1) and Item (#2/#3) ports before assembly.");

        // Phase 2A — Semi-Custom Alloys, Metallurgy Multiblocks, Rolling Press & Classic GUI Localization
        this.item(GCItems.STEEL_INGOT, "Steel Ingot");
        this.item(GCItems.BRONZE_INGOT, "Bronze Ingot");
        this.item(GCItems.COMPRESSED_LEAD, "Compressed Lead");
        this.block(GCBlocks.INDUSTRIAL_ROLLING_PRESS, "Industrial Rolling Press");

        this.add("alloy.galacticraft.form.ingot", "Ingot");
        this.add("alloy.galacticraft.form.sheet", "Sheet");
        this.add("alloy.galacticraft.form.plate", "Plate");
        this.add("alloy.galacticraft.form.profile", "Profile");

        this.add("alloy.galacticraft.canonical.carbon_steel", "Carbon Steel");
        this.add("alloy.galacticraft.canonical.naval_bronze", "Naval Bronze");
        this.add("alloy.galacticraft.canonical.al_si_light", "Al-Si Lightweight Alloy");
        this.add("alloy.galacticraft.canonical.duralumin", "Duralumin (Al-Cu)");
        this.add("alloy.galacticraft.canonical.meteoric_steel", "Meteoric Steel");
        this.add("alloy.galacticraft.canonical.ferroniobium_hsla", "Ferroniobium HSLA");
        this.add("alloy.galacticraft.canonical.desh_silicon", "Desh-Silicon Alloy");
        this.add("alloy.galacticraft.canonical.armored_desh", "Armored Desh");
        this.add("alloy.galacticraft.canonical.copv_composite", "COPV Carbon Composite");
        this.add("alloy.galacticraft.canonical.ti_6al_4v", "Aerospace Titanium (Ti-6Al-4V)");
        this.add("alloy.galacticraft.canonical.niobium_c103", "Niobium C-103 Superalloy");
        this.add("alloy.galacticraft.canonical.palladium_niobium_superalloy", "Palladium-Niobium Superalloy");
        this.add("alloy.galacticraft.canonical.al_mg_ultralight", "Al-Mg Ultralight Alloy");

        this.add("tooltip.galacticraft.alloy_formulation.summary_formed", "Alloy: %s | %s | %s");
        this.add("tooltip.galacticraft.alloy_formulation.pillars", "Integrity %s%% | Rad %s Sv/h | Acid %s%% | Micro %s%%");
        this.add("tooltip.galacticraft.alloy_formulation.chamber", "Chamber / Nozzle Bonus: +%s%%");

        this.add("jei.galacticraft.alloy_formulation_guide.title", "Aerospace Alloy Formulation Guide");
        this.add("jei.galacticraft.alloy_formulation_guide", "Smelt Base Metal + Dopant in the Industrial Arc Furnace (T1-T2) or Vacuum Metallurgical Infuser (T3-T4 & Refractory) at 80/20 (4:1), 70/30 (7:3), or 60/40 (3:2). Non-metallic dopants yield 1:1; metallic dopants conserve total mass. Roll formulated ingots 1:1 in the Industrial Rolling Press preserving 100% of AlloyFormulation.");

        this.add("gui.galacticraft.io_port.fluid", "Fluid");
        this.add("gui.galacticraft.vacuum_infuser.pump_on", "VAC ON");
        this.add("gui.galacticraft.vacuum_infuser.pump_off", "VENT");
        this.add("gui.galacticraft.autoclave.press_on", "PRESS");
        this.add("gui.galacticraft.autoclave.press_off", "VENT");
        this.add("gui.galacticraft.leaching.agit_on", "AGIT");
        this.add("gui.galacticraft.leaching.agit_off", "STOP");
        this.add("gui.galacticraft.rolling_press.on", "ROLL");
        this.add("gui.galacticraft.rolling_press.off", "STOP");
        this.add("gui.galacticraft.machine.idle", "IDLE");

        this.add("gui.galacticraft.fuel_loader.rocket", "ROCKET");
        this.add("gui.galacticraft.fuel_loader.pumping", "PUMPING");
        this.add("gui.galacticraft.fuel_loader.docked", "DOCKED");
        this.add("gui.galacticraft.fuel_loader.no_pad", "NO PAD");
        this.add("gui.galacticraft.fuel_loader.umbilical_locked", "UMBILICAL LOCKED • ZERO LEAK");
        this.add("gui.galacticraft.fuel_loader.awaiting_rocket", "AWAITING ROCKET ON LAUNCH PAD");

        this.add("gui.galacticraft.cargo_loader.rocket_ok", "ROCKET OK");
        this.add("gui.galacticraft.cargo_loader.pad_ready", "PAD READY");
        this.add("gui.galacticraft.cargo_loader.no_pad", "NO PAD");
        this.add("gui.galacticraft.cargo_loader.cargo_bay", "CARGO BAY");
        this.add("gui.galacticraft.cargo_loader.loading", "LOADING >>");
        this.add("gui.galacticraft.cargo_loader.staging", "STAGING");

        this.add("subzone.galacticraft.vacuum_infuser.chamber", "Vacuum Chamber");
        this.add("subzone.galacticraft.vacuum_infuser.chamber.hint", "Click with metal/dopant to load or empty hand to extract");
        this.add("subzone.galacticraft.vacuum_infuser.valve", "Vacuum Valve");
        this.add("subzone.galacticraft.vacuum_infuser.valve.hint", "Click to toggle vacuum evacuation pump");
        this.add("subzone.galacticraft.vacuum_infuser.panel", "Control Panel");
        this.add("subzone.galacticraft.vacuum_infuser.panel.hint", "Click to open Vacuum Infuser GUI");

        this.add("subzone.galacticraft.autoclave.hatch", "Pressure Hatch");
        this.add("subzone.galacticraft.autoclave.hatch.hint", "Click with fiber/resin to load or empty hand to extract");
        this.add("subzone.galacticraft.autoclave.valve", "Pressure Valve");
        this.add("subzone.galacticraft.autoclave.valve.hint", "Click to toggle chamber pressurization");
        this.add("subzone.galacticraft.autoclave.panel", "Control Panel");
        this.add("subzone.galacticraft.autoclave.panel.hint", "Click to open Composite Autoclave GUI");

        this.add("subzone.galacticraft.chemical_leaching.hopper", "Acid Vat & Hopper");
        this.add("subzone.galacticraft.chemical_leaching.hopper.hint", "Click with raw ore to load or empty hand to extract");
        this.add("subzone.galacticraft.chemical_leaching.valve", "Agitator Valve");
        this.add("subzone.galacticraft.chemical_leaching.valve.hint", "Click to toggle acid agitation");
        this.add("subzone.galacticraft.chemical_leaching.panel", "Control Panel");
        this.add("subzone.galacticraft.chemical_leaching.panel.hint", "Click to open Chemical Leaching GUI");

        this.add("subzone.galacticraft.desorber.drum", "Rotary Kiln Drum");
        this.add("subzone.galacticraft.desorber.drum.hint", "Click with regolith to load or empty hand to extract slag");
        this.add("subzone.galacticraft.desorber.heater", "Kiln Heater");
        this.add("subzone.galacticraft.desorber.heater.hint", "Click to toggle thermal desorption heater");
        this.add("subzone.galacticraft.desorber.panel", "Control Panel");
        this.add("subzone.galacticraft.desorber.panel.hint", "Click to open Thermal Desorber GUI");

        this.add("subzone.galacticraft.rolling_press.rollers", "Rolling Table");
        this.add("subzone.galacticraft.rolling_press.rollers.hint", "Click with alloy ingot to feed or empty hand to take plate");
        this.add("subzone.galacticraft.rolling_press.mode", "Die Selector");
        this.add("subzone.galacticraft.rolling_press.mode.hint", "Click to cycle Sheet / Plate / Profile die");
        this.add("subzone.galacticraft.rolling_press.panel", "Control Panel");
        this.add("subzone.galacticraft.rolling_press.panel.hint", "Click to open Rolling Press GUI");

        this.add("manual.galacticraft.entry.vacuum_infuser.title", "Vacuum Metallurgical Infuser (3x2x2)");
        this.add("manual.galacticraft.entry.vacuum_infuser.mb_title", "Vacuum Metallurgical Infuser 3x2x2");
        this.add("manual.galacticraft.entry.vacuum_infuser.caption", "Assemble on a Metallurgy Core with Standard Wrench to smelt reactive T3-T4 superalloys under 5 Pa vacuum.");
        this.add("manual.galacticraft.entry.vacuum_infuser.h1", "Reactive Superalloys & Refractory Treatment");
        this.add("manual.galacticraft.entry.vacuum_infuser.body1", "Required for Titanium, Niobium, Palladium, Magnesium, Lonsdaleite, Superionic Ice, noble dopants, and Refractory (+300 K) heat treatment. Also supports legacy metallurgic infusing recipes such as Superconducting Coils.");
        this.add("manual.galacticraft.entry.vacuum_infuser.tip1", "Add Ice, Water, or Nitrogen Tank to the optional Quench slot for -25% time and -20% energy.");

        this.add("manual.galacticraft.entry.composite_autoclave.title", "Composite Autoclave (3x2x2)");
        this.add("manual.galacticraft.entry.composite_autoclave.mb_title", "Composite Autoclave 3x2x2");
        this.add("manual.galacticraft.entry.composite_autoclave.caption", "Heavy pressurized vessel built around a Metallurgy Core for curing COPV carbon plates, TPS tiles, and SOFI.");
        this.add("manual.galacticraft.entry.composite_autoclave.h1", "Pressurized Curing & COPV Formulation");
        this.add("manual.galacticraft.entry.composite_autoclave.body1", "Load carbon/fiber precursors into the 2x2 bay. Cured Carbon Fiber Plates receive the COPV AlloyFormulation automatically (-52% mass, 2.20x pressure, +20% tank capacity). Supply Crude Oil, Fuel, or Water catalyst to speed curing by 25%.");
        this.add("manual.galacticraft.entry.composite_autoclave.tip1", "COPV excels for pressurized propellant tanks but has low thermal and acid tolerance.");

        this.add("manual.galacticraft.entry.chemical_leaching.title", "Chemical Leaching Plant (3x2x2)");
        this.add("manual.galacticraft.entry.chemical_leaching.mb_title", "Chemical Leaching Plant 3x2x2");
        this.add("manual.galacticraft.entry.chemical_leaching.caption", "Built around a Chemistry Core for wet sulfuric-acid ore purification and byproduct recovery.");
        this.add("manual.galacticraft.entry.chemical_leaching.h1", "Wet Acid Ore Multiplication");
        this.add("manual.galacticraft.entry.chemical_leaching.body1", "Feed Sulfuric Acid or Water into Fluid Port #1 and raw refractory ores into Item Port #3 to yield 2x-3x purified metals plus valuable chemical byproducts such as Niobium Oxide and Raw Uranium.");
        this.add("manual.galacticraft.entry.chemical_leaching.tip1", "Configure ports #1-#4 live from the Multiblock I/O floor-plan tab.");

        this.add("manual.galacticraft.entry.regolith_desorber.title", "Regolith Thermal Desorber (3x2x2)");
        this.add("manual.galacticraft.entry.regolith_desorber.mb_title", "Regolith Thermal Desorber 3x2x2");
        this.add("manual.galacticraft.entry.regolith_desorber.caption", "Rotary kiln multiblock on a Metallurgy Core extracting Solar Volatile Gas and trace Helium-3 from planetary regolith.");
        this.add("manual.galacticraft.entry.regolith_desorber.h1", "Dual Gas Condenser & Dry Volatiles");
        this.add("manual.galacticraft.entry.regolith_desorber.body1", "Feed lunar or mercurian regolith through the top hopper to heat above 700C under vacuum. Solar Volatile Gas exits Fluid Port #3 while trace Helium-3 condenses in Fluid Port #5 alongside solid silicon/titanium slag.");
        this.add("manual.galacticraft.entry.regolith_desorber.tip1", "Lunar Ilmenite Ore yields 10x more solar volatiles than standard lunar turf.");

        this.add("manual.galacticraft.entry.rolling_press.title", "Industrial Rolling Press (2x1x1)");
        this.add("manual.galacticraft.entry.rolling_press.h1", "1:1 Formulated Alloy Rolling");
        this.add("manual.galacticraft.entry.rolling_press.body1", "Compact 2x1x1 hydraulic rolling mill converting pure or formulated alloy ingots 1:1 into Sheet, Plate, or Profile stock while preserving 100% of their AlloyFormulation metadata for Rocket Workbench fabrication.");
        this.add("manual.galacticraft.entry.rolling_press.tip1", "Click the upper Die Selector directly in 3D or inside the GUI to switch between Sheet, Plate, and Profile.");
        this.add("manual.galacticraft.entry.rolling_press.recipe", "Industrial Rolling Press");
        this.add("manual.galacticraft.entry.rolling_press.recipe_cap", "Craft early in T1-T2 to roll formulated Arc Furnace ingots 1:1.");

        // Phase 2B: Propellant Chemistry, Fluids, Sub-zones & Chemical Multiblocks
        this.block(GCBlocks.LIQUID_N2O4, "Dinitrogen Tetroxide (N2O4)");
        this.block(GCBlocks.LIQUID_NITROGEN, "Liquid Nitrogen (LN2)");
        this.block(GCBlocks.LIQUID_HELIUM, "Liquid Helium (LHe)");
        this.block(GCBlocks.LIQUID_ARGON, "Liquid Argon (LAr)");
        this.block(GCBlocks.LIQUID_KRYPTON, "Liquid Krypton (LKr)");

        this.add("subzone.galacticraft.refinery.column", "Glass Distillation Column");
        this.add("subzone.galacticraft.refinery.column.hint", "Right-click with buckets to fill Crude Oil or extract RP-1");
        this.add("subzone.galacticraft.refinery.valve", "Cut-Off Valve");
        this.add("subzone.galacticraft.refinery.valve.hint", "Click to open or close distillation flow");
        this.add("subzone.galacticraft.refinery.byproduct", "Byproduct Tray (Sulfur / Polymer)");
        this.add("subzone.galacticraft.refinery.byproduct.hint", "Click to collect byproduct or cycle Sulfur / Polymer cut");
        this.add("subzone.galacticraft.refinery.panel", "Distillation Console");
        this.add("subzone.galacticraft.refinery.panel.hint", "Click to open Distillation Refinery GUI");
        this.add("gui.galacticraft.refinery.valve_on", "VALVE ON");
        this.add("gui.galacticraft.refinery.valve_off", "VALVE OFF");
        this.add("gui.galacticraft.refinery.cut_sulfur", "SULFUR");
        this.add("gui.galacticraft.refinery.cut_polymer", "POLYMER");
        this.add("gui.galacticraft.refinery.byproduct_tag", "BYP");
        this.add("tooltip.galacticraft.refinery.boiler_temp", "Reboiler Temperature: %s C");
        this.add("tooltip.galacticraft.refinery.valve_hint", "Toggle Crude Oil feed cut-off valve");
        this.add("tooltip.galacticraft.refinery.cut_hint", "Switch solid fractionation cut: Sulfur (SRB) or Polymer Resin (SOFI)");
        this.add("tooltip.galacticraft.refinery.io_map_hint", "Open 2x3x2 multiblock floor-plan I/O port mapper");

        this.add("subzone.galacticraft.electrolytic_separator.cells", "Dual Electrolysis Glass Cells");
        this.add("subzone.galacticraft.electrolytic_separator.cells.hint", "Right-click with Water or empty buckets for direct transfer");
        this.add("subzone.galacticraft.electrolytic_separator.switch", "Current & Phase Switch");
        this.add("subzone.galacticraft.electrolytic_separator.switch.hint", "Click to toggle current; Shift-click to toggle Cryo/Gas phase");
        this.add("subzone.galacticraft.electrolytic_separator.panel", "Electrolysis Panel");
        this.add("subzone.galacticraft.electrolytic_separator.panel.hint", "Click to open Electrolytic Separator GUI");
        this.add("gui.galacticraft.electrolytic_separator.phase_gas", "GAS");
        this.add("gui.galacticraft.electrolytic_separator.phase_cryo", "CRYO");
        this.add("gui.galacticraft.electrolytic_separator.power_on", "ON");
        this.add("gui.galacticraft.electrolytic_separator.power_off", "OFF");
        this.add("tooltip.galacticraft.electrolytic_separator.stack_telemetry", "PEM Stack: %s A @ %s mV");
        this.add("tooltip.galacticraft.electrolytic_separator.phase_hint", "Switch output phase: Cryo Liquid (LH2/LOX) or Compressed Gas (H2/O2)");
        this.add("tooltip.galacticraft.electrolytic_separator.power_hint", "Toggle DC rectifier current breaker");
        this.item(GCItems.MULTIBLOCK_PREVIEW, "Industrial Multiblock Blueprint");
        this.add(RecipeCategory.MULTIBLOCK_ASSEMBLY, "Industrial Multiblock Assembly");
        this.add(RecipeCategory.ALLOY_SMELTING, "Aerospace Alloy Smelting");
        this.add("tooltip.galacticraft.multiblock_blueprint.generic", "Industrial Multiblock Blueprint");
        this.add("tooltip.galacticraft.multiblock_blueprint.size", "Structure: %sx%sx%s | Core: %s");
        this.add("tooltip.galacticraft.multiblock_blueprint.assemble_hint", "Assemble in-world with Standard Wrench (R = blocks, U = recipes)");
        this.add("ui.galacticraft.recipe.mb_size", "Size: %sx%sx%s");
        this.add("ui.galacticraft.recipe.mb_core", "Core: %s");
        this.add("ui.galacticraft.recipe.mb_ports", "I/O Ports: %s");
        this.add("ui.galacticraft.recipe.mb_wrench", "Assemble: Standard Wrench");
        this.add("ui.galacticraft.recipe.mb_footer", "%sx%sx%s Multiblock | %s");
        this.add("ui.galacticraft.recipe.alloy_footer", "%s | %s | %s");

        this.add("subzone.galacticraft.cryogenic_gas_plant.turbine", "Atmospheric Intake Turbine");
        this.add("subzone.galacticraft.cryogenic_gas_plant.turbine.hint", "Draws planetary atmosphere in Extract mode");
        this.add("subzone.galacticraft.cryogenic_gas_plant.mode_lever", "Mode Selector Lever");
        this.add("subzone.galacticraft.cryogenic_gas_plant.mode_lever.hint", "Click to switch Extract Atmosphere / Liquefy Gas");
        this.add("subzone.galacticraft.cryogenic_gas_plant.cryo_tanks", "Cryogenic Sight Dewars");
        this.add("subzone.galacticraft.cryogenic_gas_plant.cryo_tanks.hint", "Right-click with buckets or canisters to fill/extract");
        this.add("subzone.galacticraft.cryogenic_gas_plant.purge_valve", "Gas Purge Valve");
        this.add("subzone.galacticraft.cryogenic_gas_plant.purge_valve.hint", "Click to vent residual gas from the intake buffer");
        this.add("subzone.galacticraft.cryogenic_gas_plant.panel", "Cryogenic Control Console");
        this.add("subzone.galacticraft.cryogenic_gas_plant.panel.hint", "Click to open Cryogenic Gas Plant GUI");
        this.add("gui.galacticraft.industrial.io_button", "I/O");
        this.add("tooltip.galacticraft.industrial.io_hint", "Open 3D Multiblock I/O Port Floor-Plan Drawer");
        this.add("gui.galacticraft.cryogenic_gas_plant.mode_atmo", "ATMO");
        this.add("gui.galacticraft.cryogenic_gas_plant.mode_liq", "LIQ");
        this.add("tooltip.galacticraft.cryogenic_gas_plant.telemetry_atmo", "Atmosphere Extraction: %s (%s atm)");
        this.add("tooltip.galacticraft.cryogenic_gas_plant.telemetry_liq", "Cryogenic Liquefaction: -183 C (%s)");
        this.add("tooltip.galacticraft.cryogenic_gas_plant.mode_hint", "Toggle Extract Atmosphere / Liquefy Gas");

        this.add("subzone.galacticraft.sabatier.vessel", "Catalytic Reactor Vessel");
        this.add("subzone.galacticraft.sabatier.vessel.hint", "Right-click with buckets/canisters for direct fluid transfer");
        this.add("subzone.galacticraft.sabatier.catalyst", "Catalyst Bed (Nb / Pd)");
        this.add("subzone.galacticraft.sabatier.catalyst.hint", "Click with Niobium or Palladium ingot to load catalyst");
        this.add("subzone.galacticraft.sabatier.valves", "Reagent Manifold Valves");
        this.add("subzone.galacticraft.sabatier.valves.hint", "Feeds dual reagent streams into the catalytic chamber");
        this.add("subzone.galacticraft.sabatier.button", "Reaction Switch");
        this.add("subzone.galacticraft.sabatier.button.hint", "Click to start or halt catalytic synthesis");
        this.add("subzone.galacticraft.sabatier.panel", "Sabatier Control Panel");
        this.add("subzone.galacticraft.sabatier.panel.hint", "Click to open Sabatier Reactor GUI");
        this.add("gui.galacticraft.sabatier_chemical_reactor.power_on", "ON");
        this.add("gui.galacticraft.sabatier_chemical_reactor.power_off", "OFF");
        this.add("tooltip.galacticraft.sabatier_chemical_reactor.telemetry", "Pathway: %s | Bed: %s / %s C");
        this.add("tooltip.galacticraft.sabatier_chemical_reactor.power_hint", "Toggle Catalytic Reactor Synthesis Breaker");

        this.add("manual.galacticraft.entry.refinery_3d.title", "Distillation Refinery (2x3x2)");
        this.add("manual.galacticraft.entry.refinery_3d.mb_title", "Distillation Refinery 2x3x2");
        this.add("manual.galacticraft.entry.refinery_3d.caption", "Tall 2x3x2 distillation column anchored on a Chemistry Core. Converts Crude Oil into RP-1 Fuel plus Sulfur or Polymer Resin.");
        this.add("manual.galacticraft.entry.refinery_3d.h1", "Fractional Distillation & Petrochemical Cuts");
        this.add("manual.galacticraft.entry.refinery_3d.body1", "Feed Crude Oil via Port #1 or right-click directly with oil buckets. Produces RP-1 Rocket Fuel plus solid Sulfur or Polymer Resin byproducts for SRB grains and SOFI cryo insulation.");
        this.add("manual.galacticraft.entry.refinery_3d.tip1", "Click the Byproduct Tray or GUI Cut button to switch between Sulfur and Polymer Resin output.");

        this.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.title", "Cryogenic Gas Plant (3x2x2)");
        this.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.mb_title", "Cryogenic Gas Plant 3x2x2");
        this.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.caption", "3x2x2 Chemistry Core multiblock uniting atmospheric harvesting, cryogenic liquefaction, and high-pressure gas tank compression.");
        this.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.h1", "Dual Mode: Extract Atmosphere & Liquefy Gas");
        this.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.body1", "In Atmosphere Mode, extracts real planetary gas fractions (CO2 on Mars, CH4 on Titan, He-3 & Xe on Gas Giants). Flip the Mode Lever to Liquefy Gas to condense LOX, LH2, LCH4, LN2, LHe, LAr, LKr, LXe, and N2O4.");
        this.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.tip1", "Place Oxygen, Nitrogen, or EVA RCS tanks in the Tank Fill slot to pressurize them directly from the intake gas buffer.");

        this.add("manual.galacticraft.entry.sabatier_reactor_3d.title", "Sabatier Chemical Reactor (3x2x2)");
        this.add("manual.galacticraft.entry.sabatier_reactor_3d.mb_title", "Sabatier Chemical Reactor 3x2x2");
        this.add("manual.galacticraft.entry.sabatier_reactor_3d.caption", "3x2x2 Chemistry Core catalytic reactor for ISRU Methalox, Hydrazine, N2O4 oxidizer, Sulfuric Acid, and SRB solid propellant grains.");
        this.add("manual.galacticraft.entry.sabatier_reactor_3d.h1", "Catalytic Synthesis & Solid SRB Grains");
        this.add("manual.galacticraft.entry.sabatier_reactor_3d.body1", "Load a non-consumed Niobium (1.0x) or Palladium (1.5x) ingot into the Catalyst Bed. Synthesizes LCH4, N2H4, N2O4, H2SO4, or casts SRB Composite Propellant Grains from Sulfur/Polymer Resin + LOX/N2O4.");
        this.add("manual.galacticraft.entry.sabatier_reactor_3d.tip1", "Right-click the physical Catalyst Bed on the front vessel with a Niobium or Palladium ingot to swap catalysts without opening the GUI.");
    }

    protected void decorationSet(DecorationSet decoSet, String translation) {
        this.block(decoSet.block(), translation);
        this.block(decoSet.stairs(), translation + " Stairs");
        this.block(decoSet.slab(), translation + " Slab");
        this.block(decoSet.wall(), translation + " Wall");
        this.block(decoSet.detailedBlock(), "Detailed " + translation);
        this.block(decoSet.detailedStairs(), "Detailed " + translation + " Stairs");
        this.block(decoSet.detailedSlab(), "Detailed " + translation + " Slab");
        this.block(decoSet.detailedWall(), "Detailed " + translation + " Wall");
    }

    protected void blockDesc(Block block, String translation) {
        this.add(block.getDescriptionId() + ".description", translation);
    }

    protected void musicDisc(Item item, String translation, String description) {
        this.item(item, translation);
        this.add(item.getDescriptionId() + ".desc", description);
    }

    protected void deathBy(ResourceKey<DamageType> key, String translation) {
        if (!translation.contains("%s")) throw new IllegalArgumentException("Death message must contain %s");
        this.add("death.attack." + key.location().getPath(), translation);
    }

    protected void deathBy(ResourceKey<DamageType> key, String translation, String playerTranslation) {
        this.deathBy(key, translation);
        Matcher matcher = Pattern.compile("%s").matcher(playerTranslation);
        if (matcher.results().count() < 2)
            throw new IllegalArgumentException(".player death message must contain two instances of %s");
        this.add("death.attack." + key.location().getPath() + ".player", playerTranslation);
    }

    protected void rocketPart(ResourceKey<? extends RocketPart<?, ?>> key, String translation) {
        this.add(RocketPart.getKey(key), translation);
    }

    protected void advancement(String translationKey, String title, String description) {
        this.add(translationKey + ".title", title);
        this.add(translationKey + ".description", description);
    }

    protected void cape(String key, String translation) {
        this.add(Ui.CAPE + key, translation);
    }

    @Override
    public @NotNull String getName() {
        return "Translations";
    }
}
