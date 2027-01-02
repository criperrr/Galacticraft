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

package dev.galacticraft.mod.content.item;

import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.*;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("unused")
public class GCItems {
    public static final GCRegistry<Item> ITEMS = new GCRegistry<>(BuiltInRegistries.ITEM);
    public static final List<ItemLike> HIDDEN_ITEMS = new ArrayList<>(1);

    // TORCHES
    public static final Item GLOWSTONE_TORCH = ITEMS.register(Constant.Block.GLOWSTONE_TORCH, new StandingAndWallBlockItem(GCBlocks.GLOWSTONE_TORCH, GCBlocks.GLOWSTONE_WALL_TORCH, new Item.Properties(), Direction.DOWN));
    public static final Item UNLIT_TORCH = ITEMS.register(Constant.Block.UNLIT_TORCH, new StandingAndWallBlockItem(GCBlocks.UNLIT_TORCH, GCBlocks.UNLIT_WALL_TORCH, new Item.Properties(), Direction.DOWN));
    public static final Item UNLIT_SOUL_TORCH = ITEMS.register(Constant.Block.UNLIT_SOUL_TORCH, new StandingAndWallBlockItem(GCBlocks.UNLIT_SOUL_TORCH, GCBlocks.UNLIT_SOUL_WALL_TORCH, new Item.Properties(), Direction.DOWN));

    // LANTERNS
    public static final Item GLOWSTONE_LANTERN = ITEMS.register(Constant.Block.GLOWSTONE_LANTERN, new BlockItem(GCBlocks.GLOWSTONE_LANTERN, new Item.Properties()));
    public static final Item UNLIT_LANTERN = ITEMS.register(Constant.Block.UNLIT_LANTERN, new BlockItem(GCBlocks.UNLIT_LANTERN, new Item.Properties()));
    public static final Item UNLIT_SOUL_LANTERN = ITEMS.register(Constant.Block.UNLIT_SOUL_LANTERN, new BlockItem(GCBlocks.UNLIT_SOUL_LANTERN, new Item.Properties()));

    // DECORATION
    public static final GCRegistry.ColorSet<Item> FLAGS =  ITEMS.registerColored(Constant.Block.FLAG,
            color -> new FlagItem(GCBlocks.FLAGS.get(color), new Item.Properties().stacksTo(1).component(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY))
    );

    // MATERIALS
    public static final Item SILICON = registerGeneric(Constant.Item.SILICON);

    public static final Item LUNAR_SAPPHIRE = registerGeneric(Constant.Item.LUNAR_SAPPHIRE);

    public static final Item OLIVINE_SHARD = registerGeneric(Constant.Item.OLIVINE_SHARD);

    public static final Item RAW_TIN = registerGeneric(Constant.Item.RAW_TIN);
    public static final Item TIN_INGOT = registerGeneric(Constant.Item.TIN_INGOT);
    public static final Item TIN_NUGGET = registerGeneric(Constant.Item.TIN_NUGGET);
    public static final Item COMPRESSED_TIN = registerGeneric(Constant.Item.COMPRESSED_TIN);

    public static final Item RAW_ALUMINUM = registerGeneric(Constant.Item.RAW_ALUMINUM);
    public static final Item ALUMINUM_INGOT = registerGeneric(Constant.Item.ALUMINUM_INGOT);
    public static final Item ALUMINUM_NUGGET = registerGeneric(Constant.Item.ALUMINUM_NUGGET);
    public static final Item COMPRESSED_ALUMINUM = registerGeneric(Constant.Item.COMPRESSED_ALUMINUM);

    public static final Item RAW_METEORIC_IRON = registerGeneric(Constant.Item.RAW_METEORIC_IRON);
    public static final Item METEORIC_IRON_INGOT = registerGeneric(Constant.Item.METEORIC_IRON_INGOT);
    public static final Item METEORIC_IRON_NUGGET = registerGeneric(Constant.Item.METEORIC_IRON_NUGGET);
    public static final Item COMPRESSED_METEORIC_IRON = registerGeneric(Constant.Item.COMPRESSED_METEORIC_IRON);

    public static final Item RAW_DESH = registerGeneric(Constant.Item.RAW_DESH);
    public static final Item DESH_INGOT = registerGeneric(Constant.Item.DESH_INGOT);
    public static final Item DESH_NUGGET = registerGeneric(Constant.Item.DESH_NUGGET);
    public static final Item COMPRESSED_DESH = registerGeneric(Constant.Item.COMPRESSED_DESH);

    public static final Item RAW_TITANIUM = registerGeneric(Constant.Item.RAW_TITANIUM);
    public static final Item TITANIUM_INGOT = registerGeneric(Constant.Item.TITANIUM_INGOT);
    public static final Item TITANIUM_NUGGET = registerGeneric(Constant.Item.TITANIUM_NUGGET);
    public static final Item COMPRESSED_TITANIUM = registerGeneric(Constant.Item.COMPRESSED_TITANIUM);

    public static final Item RAW_LEAD = registerGeneric(Constant.Item.RAW_LEAD);
    public static final Item LEAD_INGOT = registerGeneric(Constant.Item.LEAD_INGOT);
    public static final Item LEAD_NUGGET = registerGeneric(Constant.Item.LEAD_NUGGET);
    public static final Item COMPRESSED_LEAD = registerGeneric(Constant.Item.COMPRESSED_LEAD);

    public static final Item RAW_NIOBIUM = registerGeneric(Constant.Item.RAW_NIOBIUM);
    public static final Item NIOBIUM_OXIDE = registerGeneric(Constant.Item.NIOBIUM_OXIDE);
    public static final Item FERRONIOBIUM_INGOT = registerGeneric(Constant.Item.FERRONIOBIUM_INGOT);
    public static final Item COMPRESSED_FERRONIOBIUM = registerGeneric(Constant.Item.COMPRESSED_FERRONIOBIUM);
    public static final Item NIOBIUM_INGOT = registerGeneric(Constant.Item.NIOBIUM_INGOT);
    public static final Item NIOBIUM_NUGGET = registerGeneric(Constant.Item.NIOBIUM_NUGGET);
    public static final Item COMPRESSED_NIOBIUM = registerGeneric(Constant.Item.COMPRESSED_NIOBIUM);
    public static final Item SUPERCONDUCTING_COIL = registerGeneric(Constant.Item.SUPERCONDUCTING_COIL);

    // OUTER PLANET EXOTIC MATERIALS & HELIUM-3 CHAIN
    public static final Item RAW_PALLADIUM = registerGeneric(Constant.Item.RAW_PALLADIUM);
    public static final Item PALLADIUM_INGOT = registerGeneric(Constant.Item.PALLADIUM_INGOT);
    public static final Item COMPRESSED_PALLADIUM = registerGeneric(Constant.Item.COMPRESSED_PALLADIUM);
    public static final Item METALLIC_HYDROGEN_CELL = ITEMS.register(Constant.Item.METALLIC_HYDROGEN_CELL, new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final Item RAW_MAGNESIUM = registerGeneric(Constant.Item.RAW_MAGNESIUM);
    public static final Item MAGNESIUM_INGOT = registerGeneric(Constant.Item.MAGNESIUM_INGOT);
    public static final Item COMPRESSED_MAGNESIUM = registerGeneric(Constant.Item.COMPRESSED_MAGNESIUM);
    public static final Item HELIUM3_CELL = ITEMS.register(Constant.Item.HELIUM3_CELL, new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final BatteryItem HELIUM3_FUSION_CELL = ITEMS.register(Constant.Item.HELIUM3_FUSION_CELL, new BatteryItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), 1_000_000L, 5_000L));

    public static final Item LONSDALEITE_GEM = ITEMS.register(Constant.Item.LONSDALEITE_GEM, new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final Item RAW_URANIUM = registerGeneric(Constant.Item.RAW_URANIUM);
    public static final Item URANIUM_INGOT = registerGeneric(Constant.Item.URANIUM_INGOT);

    public static final Item SUPERIONIC_ICE_CRYSTAL = ITEMS.register(Constant.Item.SUPERIONIC_ICE_CRYSTAL, new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final Item STEEL_INGOT = registerGeneric(Constant.Item.STEEL_INGOT);
    public static final Item BRONZE_INGOT = registerGeneric(Constant.Item.BRONZE_INGOT);
    public static final Item COMPRESSED_COPPER = registerGeneric(Constant.Item.COMPRESSED_COPPER);
    public static final Item COMPRESSED_BRONZE = registerGeneric(Constant.Item.COMPRESSED_BRONZE);
    public static final Item COMPRESSED_IRON = registerGeneric(Constant.Item.COMPRESSED_IRON);
    public static final Item COMPRESSED_STEEL = registerGeneric(Constant.Item.COMPRESSED_STEEL);

    // ROCKET PLATES
    public static final Item TIER_1_HEAVY_DUTY_PLATE = registerGeneric(Constant.Item.TIER_1_HEAVY_DUTY_PLATE);
    public static final Item TIER_2_HEAVY_DUTY_PLATE = registerGeneric(Constant.Item.TIER_2_HEAVY_DUTY_PLATE);
    public static final Item TIER_3_HEAVY_DUTY_PLATE = registerGeneric(Constant.Item.TIER_3_HEAVY_DUTY_PLATE);

    public static final Item STEEL_POLE = registerGeneric(Constant.Item.STEEL_POLE);
    public static final Item DESH_STICK = registerGeneric(Constant.Item.DESH_STICK);
    public static final Item COPPER_CANISTER = registerGeneric(Constant.Item.COPPER_CANISTER);
    public static final Item TIN_CANISTER = registerGeneric(Constant.Item.TIN_CANISTER);

    public static final Item BASIC_WAFER = registerGeneric(Constant.Item.BASIC_WAFER);
    public static final Item ADVANCED_WAFER = registerGeneric(Constant.Item.ADVANCED_WAFER);
    public static final Item BLUE_SOLAR_WAFER = registerGeneric(Constant.Item.BLUE_SOLAR_WAFER);
    public static final Item SINGLE_SOLAR_MODULE = registerGeneric(Constant.Item.SINGLE_SOLAR_MODULE);
    public static final Item FULL_SOLAR_PANEL = registerGeneric(Constant.Item.FULL_SOLAR_PANEL);
    public static final Item SOLAR_DUST = registerGeneric(Constant.Item.SOLAR_DUST);
    public static final Item SOLAR_ARRAY_WAFER = registerGeneric(Constant.Item.SOLAR_ARRAY_WAFER);
    public static final Item SOLAR_ARRAY_PANEL = registerGeneric(Constant.Item.SOLAR_ARRAY_PANEL);
    public static final Item RADIOISOTOPE_CORE = registerGeneric(Constant.Item.RADIOISOTOPE_CORE);

    public static final Item OXYGEN_CONCENTRATOR = registerGeneric(Constant.Item.OXYGEN_CONCENTRATOR);
    public static final Item OXYGEN_FAN = registerGeneric(Constant.Item.OXYGEN_FAN);
    public static final Item OXYGEN_VENT = registerGeneric(Constant.Item.OXYGEN_VENT);

    public static final Item CANVAS = registerGeneric(Constant.Item.CANVAS);
    public static final Item THERMAL_CLOTH = registerGeneric(Constant.Item.THERMAL_CLOTH);
    public static final Item ISOTHERMAL_FABRIC = registerGeneric(Constant.Item.ISOTHERMAL_FABRIC);
    public static final Item CARBON_FIBER_PLATE = registerGeneric(Constant.Item.CARBON_FIBER_PLATE);
    public static final Item ABLATIVE_HEAT_TILE = registerGeneric(Constant.Item.ABLATIVE_HEAT_TILE);
    public static final Item SOFI_INSULATION = registerGeneric(Constant.Item.SOFI_INSULATION);
    public static final Item SULFUR = registerGeneric(Constant.Item.SULFUR);
    public static final Item POLYMER_RESIN = registerGeneric(Constant.Item.POLYMER_RESIN);
    public static final Item SRB_PROPELLANT_GRAIN = registerGeneric(Constant.Item.SRB_PROPELLANT_GRAIN);

    public static final Item BEAM_CORE = registerGeneric(Constant.Item.BEAM_CORE);
    public static final Item CARBON_WATER_FILTER = ITEMS.register(Constant.Item.CARBON_WATER_FILTER, new WaterFilterCartridgeItem(WaterFilterCartridgeItem.Tier.CARBON, new Item.Properties()));
    public static final Item COMPOSITE_RO_FILTER = ITEMS.register(Constant.Item.COMPOSITE_RO_FILTER, new WaterFilterCartridgeItem(WaterFilterCartridgeItem.Tier.COMPOSITE_RO, new Item.Properties()));
    public static final Item ADVANCED_CERAMIC_FILTER = ITEMS.register(Constant.Item.ADVANCED_CERAMIC_FILTER, new WaterFilterCartridgeItem(WaterFilterCartridgeItem.Tier.ADVANCED_CERAMIC, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final Item SENSOR_LENS = registerGeneric(Constant.Item.SENSOR_LENS);
    public static final Item CARBON_FRAGMENTS = registerGeneric(Constant.Item.CARBON_FRAGMENTS);
    public static final Item ATMOSPHERIC_VALVE = registerGeneric(Constant.Item.ATMOSPHERIC_VALVE);
    public static final Item FLUID_MANIPULATOR = registerGeneric(Constant.Item.FLUID_MANIPULATOR);
    public static final Item AMBIENT_THERMAL_CONTROLLER = registerGeneric(Constant.Item.AMBIENT_THERMAL_CONTROLLER);
    public static final Item THERMAL_HEATING_COIL = registerGeneric(Constant.Item.THERMAL_HEATING_COIL);
    public static final Item ACTUATOR_MODULE = registerGeneric(Constant.Item.ACTUATOR_MODULE);
    public static final AerospaceRepairKitItem AEROSPACE_REPAIR_KIT = ITEMS.register(
            Constant.Item.AEROSPACE_REPAIR_KIT,
            new AerospaceRepairKitItem(new Item.Properties().rarity(Rarity.UNCOMMON))
    );
    public static final LeakDetectorItem LEAK_DETECTOR = ITEMS.register(
            Constant.Item.LEAK_DETECTOR,
            new LeakDetectorItem(new Item.Properties().stacksTo(1))
    );
    public static final EmergencySealantItem EMERGENCY_SEALANT = ITEMS.register(
            Constant.Item.EMERGENCY_SEALANT,
            new EmergencySealantItem(new Item.Properties().stacksTo(16))
    );
    public static final Item EM_SHIELDING_UPGRADE = ITEMS.register(
            Constant.Item.EM_SHIELDING_UPGRADE,
            new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );

    // BENCH-SPECIFIC LABORATORY UPGRADES (UNIQUE PER BENCH)
    public static final Item OPTICAL_ACHROMAT_LENS = registerLabUpgrade(Constant.Item.OPTICAL_ACHROMAT_LENS, Rarity.COMMON, "Observatory Telescope", "Primary Optics", "+25% sharpness & wider focus window");
    public static final Item SAPPHIRE_CASSEGRAIN_MIRROR = registerLabUpgrade(Constant.Item.SAPPHIRE_CASSEGRAIN_MIRROR, Rarity.UNCOMMON, "Observatory Telescope", "Primary Optics", "+45% sharpness & +1.8 limiting mag");
    public static final Item LONSDALEITE_PRIMARY_MIRROR = registerLabUpgrade(Constant.Item.LONSDALEITE_PRIMARY_MIRROR, Rarity.RARE, "Observatory Telescope", "Primary Optics", "+80% sharpness, +3.0 mag & exoplanet LOD");
    public static final Item EQUATORIAL_SIDEREAL_DRIVE = registerLabUpgrade(Constant.Item.EQUATORIAL_SIDEREAL_DRIVE, Rarity.COMMON, "Observatory Telescope", "Auxiliary Drive", "Auto-tracks targets against planet rotation");
    public static final Item ADAPTIVE_OPTICS_ACTUATOR = registerLabUpgrade(Constant.Item.ADAPTIVE_OPTICS_ACTUATOR, Rarity.UNCOMMON, "Observatory Telescope", "Auxiliary Drive", "-60% atmospheric seeing distortion");
    public static final Item INFRARED_BOLOMETER_ARRAY = registerLabUpgrade(Constant.Item.INFRARED_BOLOMETER_ARRAY, Rarity.RARE, "Observatory Telescope", "Auxiliary Drive", "Pierces haze & 2x SP on deep-sky/comets");

    public static final Item PRECISION_VERNIER_CALIPER = registerLabUpgrade(Constant.Item.PRECISION_VERNIER_CALIPER, Rarity.COMMON, "Research Workbench", "Metrology Tool", "+25% green tolerance band & exact readouts");
    public static final Item OPTICAL_BLUEPRINT_PROJECTOR = registerLabUpgrade(Constant.Item.OPTICAL_BLUEPRINT_PROJECTOR, Rarity.UNCOMMON, "Research Workbench", "Metrology Tool", "Ghost target overlay & +20% SP on seal");
    public static final Item CAD_HOLOGRAPHIC_STYLUS = registerLabUpgrade(Constant.Item.CAD_HOLOGRAPHIC_STYLUS, Rarity.UNCOMMON, "Research Workbench", "Calibration Arm", "-55% cross-axis coupling & faster seal");

    public static final Item TUNABLE_DIODE_LASER = registerLabUpgrade(Constant.Item.TUNABLE_DIODE_LASER, Rarity.COMMON, "Geological Analyzer", "Laser Emitter", "Sharp 400-700 nm peak & +20% SNR");
    public static final Item UV_EXCIMER_LASER = registerLabUpgrade(Constant.Item.UV_EXCIMER_LASER, Rarity.UNCOMMON, "Geological Analyzer", "Laser Emitter", "200-400 nm UV unlocks 3He/Pd peaks & +30% SP");
    public static final Item DIFFRACTION_GRATING_PRISM = registerLabUpgrade(Constant.Item.DIFFRACTION_GRATING_PRISM, Rarity.UNCOMMON, "Geological Analyzer", "Mass Detector", "-50% noise floor & highlights target band");
    public static final Item QUADRUPOLE_MASS_FILTER = registerLabUpgrade(Constant.Item.QUADRUPOLE_MASS_FILTER, Rarity.RARE, "Geological Analyzer", "Mass Detector", "2x mineral byproducts & exotic ore SP boost");

    public static final Item TURBOMOLECULAR_VACUUM_PUMP = registerLabUpgrade(Constant.Item.TURBOMOLECULAR_VACUUM_PUMP, Rarity.COMMON, "Environmental Test Chamber", "Pressure Bay", "-60% Earth vacuum power & smooth valve");
    public static final Item HYPERBARIC_PISTON_MANIFOLD = registerLabUpgrade(Constant.Item.HYPERBARIC_PISTON_MANIFOLD, Rarity.UNCOMMON, "Environmental Test Chamber", "Pressure Bay", "Damps 92 atm surges & widens green band");
    public static final Item REGENERATIVE_THERMAL_EXCHANGER = registerLabUpgrade(Constant.Item.REGENERATIVE_THERMAL_EXCHANGER, Rarity.UNCOMMON, "Environmental Test Chamber", "Thermal Liner", "2x thermal slew rate & anti-shock control");
    public static final Item ABLATIVE_ACID_LINER = registerLabUpgrade(Constant.Item.ABLATIVE_ACID_LINER, Rarity.RARE, "Environmental Test Chamber", "Thermal Liner", "Nullifies H2SO4 acid corrosion & +25% SP");

    public static final Item ELECTROMAGNETIC_STABILIZER_RING = registerLabUpgrade(Constant.Item.ELECTROMAGNETIC_STABILIZER_RING, Rarity.UNCOMMON, "Zero-G Research Chamber", "Levitation Ring", "-30% crystal drift velocity in 0.0G");
    public static final Item SUPERCONDUCTING_CONFINEMENT_COIL = registerLabUpgrade(Constant.Item.SUPERCONDUCTING_CONFINEMENT_COIL, Rarity.RARE, "Zero-G Research Chamber", "Levitation Ring", "-65% drift & unlocks <2K ultra-pure synthesis");
    public static final Item GYROSCOPIC_DAMPENING_GIMBAL = registerLabUpgrade(Constant.Item.GYROSCOPIC_DAMPENING_GIMBAL, Rarity.UNCOMMON, "Zero-G Research Chamber", "Cryo / Gimbal", "Absorbs dome micro-vibrations & impulses");
    public static final Item HELIUM_DILUTION_CRYOSTAT = registerLabUpgrade(Constant.Item.HELIUM_DILUTION_CRYOSTAT, Rarity.EPIC, "Zero-G Research Chamber", "Cryo / Gimbal", "Sub-2K cooling raises purity cap to 125%");

    public static final Item LOW_NOISE_RF_AMPLIFIER = registerLabUpgrade(Constant.Item.LOW_NOISE_RF_AMPLIFIER, Rarity.COMMON, "Research Data Link", "RF Feedhorn", "Wider phase lock window & stable dB gain");
    public static final Item DEEP_SPACE_KA_BAND_FEED = registerLabUpgrade(Constant.Item.DEEP_SPACE_KA_BAND_FEED, Rarity.RARE, "Research Data Link", "RF Feedhorn", "Outer-system range (+25%/planet, max 2.5x)");
    public static final Item PHASE_LOCKED_LOOP_MODULE = registerLabUpgrade(Constant.Item.PHASE_LOCKED_LOOP_MODULE, Rarity.UNCOMMON, "Research Data Link", "Carrier Modulator", "Auto-holds carrier phase with zero drift");
    public static final Item LASER_COMM_TRANSPONDER = registerLabUpgrade(Constant.Item.LASER_COMM_TRANSPONDER, Rarity.EPIC, "Research Data Link", "Carrier Modulator", "Optical laser link (+15% & 0% SP loss)");

    public static final Item TELEMETRY_COPROCESSOR_CARD = registerLabUpgrade(Constant.Item.TELEMETRY_COPROCESSOR_CARD, Rarity.UNCOMMON, "Aerospace R&D Terminal", "Archive Core", "-15% etch energy & archive yield forecast");
    public static final Item QUANTUM_ARCHIVE_CORE = registerLabUpgrade(Constant.Item.QUANTUM_ARCHIVE_CORE, Rarity.EPIC, "Aerospace R&D Terminal", "Archive Core", "Boosts diminishing returns (35% -> 50% SP)");

    // FOOD
    public static final Item MOON_CHEESE_CURD = ITEMS.register(Constant.Item.MOON_CHEESE_CURD, new Item(new Item.Properties().food(GCFoodComponent.MOON_CHEESE_CURD)));
    public static final Item MOON_CHEESE_WHEEL = ITEMS.register(Constant.Item.MOON_CHEESE_WHEEL, new BlockItem(GCBlocks.MOON_CHEESE_WHEEL, new Item.Properties())); // Special case
    public static final Item MOON_CHEESE_SLICE = ITEMS.register(Constant.Item.MOON_CHEESE_SLICE, new Item(new Item.Properties().food(GCFoodComponent.MOON_CHEESE_SLICE)));
    public static final Item CRACKER = ITEMS.register(Constant.Item.CRACKER, new Item(new Item.Properties().food(GCFoodComponent.CRACKER)));
    public static final Item CHEESE_CRACKER = ITEMS.register(Constant.Item.CHEESE_CRACKER, new Item(new Item.Properties().food(GCFoodComponent.CHEESE_CRACKER)));
    public static final Item GROUND_BEEF = ITEMS.register(Constant.Item.GROUND_BEEF, new Item(new Item.Properties().food(GCFoodComponent.GROUND_BEEF)));
    public static final Item BEEF_PATTY = ITEMS.register(Constant.Item.BEEF_PATTY, new Item(new Item.Properties().food(GCFoodComponent.BEEF_PATTY)));
    public static final Item BURGER_BUN = ITEMS.register(Constant.Item.BURGER_BUN, new Item(new Item.Properties().food(GCFoodComponent.BURGER_BUN)));
    public static final Item CHEESEBURGER = ITEMS.register(Constant.Item.CHEESEBURGER, new Item(new Item.Properties().food(GCFoodComponent.CHEESEBURGER)));
    public static final Item MOON_TANGLE_FRUIT = ITEMS.register(Constant.Item.MOON_TANGLE_FRUIT, new MoonTangleFruitItem(new Item.Properties().food(GCFoodComponent.MOON_TANGLE_FRUIT)));

    // THROWABLE METEOR CHUNKS
    public static final Item THROWABLE_METEOR_CHUNK = ITEMS.register(Constant.Item.THROWABLE_METEOR_CHUNK, new ThrowableMeteorChunkItem(new Item.Properties().stacksTo(16)));
    public static final Item HOT_THROWABLE_METEOR_CHUNK = ITEMS.register(Constant.Item.HOT_THROWABLE_METEOR_CHUNK, new HotThrowableMeteorChunkItem(new Item.Properties().stacksTo(16)));

    // TOOLS + WEAPONS
    public static final Item HEAVY_DUTY_SWORD = ITEMS.register(Constant.Item.HEAVY_DUTY_SWORD, new BrittleSwordItem(GCTiers.STEEL, new Item.Properties().attributes(SwordItem.createAttributes(GCTiers.STEEL, 3, -2.4F))));
    public static final Item HEAVY_DUTY_SHOVEL = ITEMS.register(Constant.Item.HEAVY_DUTY_SHOVEL, new ShovelItem(GCTiers.STEEL, new Item.Properties().attributes(ShovelItem.createAttributes(GCTiers.STEEL, -1.5F, -3.0F))));
    public static final Item HEAVY_DUTY_PICKAXE = ITEMS.register(Constant.Item.HEAVY_DUTY_PICKAXE, new PickaxeItem(GCTiers.STEEL, new Item.Properties().attributes(PickaxeItem.createAttributes(GCTiers.STEEL, 1, -2.8F))));
    public static final Item HEAVY_DUTY_AXE = ITEMS.register(Constant.Item.HEAVY_DUTY_AXE, new AxeItem(GCTiers.STEEL, new Item.Properties().attributes(AxeItem.createAttributes(GCTiers.STEEL, 6.0F, -3.1F))));
    public static final Item HEAVY_DUTY_HOE = ITEMS.register(Constant.Item.HEAVY_DUTY_HOE, new HoeItem(GCTiers.STEEL, new Item.Properties().attributes(HoeItem.createAttributes(GCTiers.STEEL, -2, -1.0F))));

    public static final Item DESH_SWORD = ITEMS.register(Constant.Item.DESH_SWORD, new SwordItem(GCTiers.DESH, new Item.Properties().attributes(SwordItem.createAttributes(GCTiers.DESH, 3, -2.4F))));
    public static final Item DESH_SHOVEL = ITEMS.register(Constant.Item.DESH_SHOVEL, new ShovelItem(GCTiers.DESH, new Item.Properties().attributes(ShovelItem.createAttributes(GCTiers.DESH, -1.5F, -3.0F))));
    public static final Item DESH_PICKAXE = ITEMS.register(Constant.Item.DESH_PICKAXE, new PickaxeItem(GCTiers.DESH, new Item.Properties().attributes(PickaxeItem.createAttributes(GCTiers.DESH, 1.0F, -2.8F))));
    public static final Item DESH_AXE = ITEMS.register(Constant.Item.DESH_AXE, new AxeItem(GCTiers.DESH, new Item.Properties().attributes(AxeItem.createAttributes(GCTiers.DESH, 6.0F, -3.1F))));
    public static final Item DESH_HOE = ITEMS.register(Constant.Item.DESH_HOE, new HoeItem(GCTiers.DESH, new Item.Properties().attributes(HoeItem.createAttributes(GCTiers.DESH, -3.0F, -1.0F))));

    public static final Item TITANIUM_SWORD = ITEMS.register(Constant.Item.TITANIUM_SWORD, new BrittleSwordItem(GCTiers.TITANIUM, new Item.Properties().attributes(SwordItem.createAttributes(GCTiers.TITANIUM, 3, -2.4F))));
    public static final Item TITANIUM_SHOVEL = ITEMS.register(Constant.Item.TITANIUM_SHOVEL, new ShovelItem(GCTiers.TITANIUM, new Item.Properties().attributes(ShovelItem.createAttributes(GCTiers.TITANIUM, -1.5F, -3.0F))));
    public static final Item TITANIUM_PICKAXE = ITEMS.register(Constant.Item.TITANIUM_PICKAXE, new PickaxeItem(GCTiers.TITANIUM, new Item.Properties().attributes(PickaxeItem.createAttributes(GCTiers.TITANIUM, 1.0F, -2.8F))));
    public static final Item TITANIUM_AXE = ITEMS.register(Constant.Item.TITANIUM_AXE, new AxeItem(GCTiers.TITANIUM, new Item.Properties().attributes(AxeItem.createAttributes(GCTiers.TITANIUM, 6.0F, -3.1F))));
    public static final Item TITANIUM_HOE = ITEMS.register(Constant.Item.TITANIUM_HOE, new HoeItem(GCTiers.TITANIUM, new Item.Properties().attributes(HoeItem.createAttributes(GCTiers.TITANIUM, -3.0F, -1.0F))));

    public static final Item STANDARD_WRENCH = ITEMS.register(Constant.Item.STANDARD_WRENCH, new StandardWrenchItem(new Item.Properties().durability(256)));
    public static final Item GRAPPLE_HOOK = ITEMS.register(Constant.Item.GRAPPLE_HOOK, new GrappleHookItem(new Item.Properties().durability(256)));

    public static final Item FLUID_CANISTER = ITEMS.register(Constant.Item.FLUID_CANISTER, new FluidCanisterItem(new Item.Properties().stacksTo(16), Galacticraft.CONFIG.fluidCanisterCapacity()));

    // ARMOR
    public static final Item HEAVY_DUTY_HELMET = ITEMS.register(Constant.Item.HEAVY_DUTY_HELMET, new ArmorItem(GCArmorMaterials.HEAVY_DUTY, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));
    public static final Item HEAVY_DUTY_CHESTPLATE = ITEMS.register(Constant.Item.HEAVY_DUTY_CHESTPLATE, new ArmorItem(GCArmorMaterials.HEAVY_DUTY, ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));
    public static final Item HEAVY_DUTY_LEGGINGS = ITEMS.register(Constant.Item.HEAVY_DUTY_LEGGINGS, new ArmorItem(GCArmorMaterials.HEAVY_DUTY, ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1)));
    public static final Item HEAVY_DUTY_BOOTS = ITEMS.register(Constant.Item.HEAVY_DUTY_BOOTS, new ArmorItem(GCArmorMaterials.HEAVY_DUTY, ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1)));

    public static final Item DESH_HELMET = ITEMS.register(Constant.Item.DESH_HELMET, new ArmorItem(GCArmorMaterials.DESH, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));
    public static final Item DESH_CHESTPLATE = ITEMS.register(Constant.Item.DESH_CHESTPLATE, new ArmorItem(GCArmorMaterials.DESH, ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));
    public static final Item DESH_LEGGINGS = ITEMS.register(Constant.Item.DESH_LEGGINGS, new ArmorItem(GCArmorMaterials.DESH, ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1)));
    public static final Item DESH_BOOTS = ITEMS.register(Constant.Item.DESH_BOOTS, new ArmorItem(GCArmorMaterials.DESH, ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1)));

    public static final Item TITANIUM_HELMET = ITEMS.register(Constant.Item.TITANIUM_HELMET, new ArmorItem(GCArmorMaterials.TITANIUM, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));
    public static final Item TITANIUM_CHESTPLATE = ITEMS.register(Constant.Item.TITANIUM_CHESTPLATE, new ArmorItem(GCArmorMaterials.TITANIUM, ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));
    public static final Item TITANIUM_LEGGINGS = ITEMS.register(Constant.Item.TITANIUM_LEGGINGS, new ArmorItem(GCArmorMaterials.TITANIUM, ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1)));
    public static final Item TITANIUM_BOOTS = ITEMS.register(Constant.Item.TITANIUM_BOOTS, new ArmorItem(GCArmorMaterials.TITANIUM, ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1)));

    public static final Item SENSOR_GLASSES = ITEMS.register(Constant.Item.SENSOR_GLASSES, new SensorGlassesItem(GCArmorMaterials.SENSOR_GLASSES, new Item.Properties().stacksTo(1)));
    public static final Item AEROSPACE_VISOR = ITEMS.register(Constant.Item.AEROSPACE_VISOR, new AerospaceVisorItem(GCArmorMaterials.AEROSPACE_VISOR, new Item.Properties().stacksTo(1)));

    // SPACE SUITS — IVA LINE (2 TIERS, SLIM SKIN-ALIGNED, 0% WEIGHT PENALTY)
    public static final Item IVA_FLIGHT_HELMET = ITEMS.register(Constant.Item.IVA_FLIGHT_HELMET, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_FLIGHT, GCArmorMaterials.IVA_FLIGHT, ArmorItem.Type.HELMET, 18, new Item.Properties().stacksTo(1)));
    public static final Item IVA_FLIGHT_CHESTPLATE = ITEMS.register(Constant.Item.IVA_FLIGHT_CHESTPLATE, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_FLIGHT, GCArmorMaterials.IVA_FLIGHT, ArmorItem.Type.CHESTPLATE, 18, new Item.Properties().stacksTo(1)));
    public static final Item IVA_FLIGHT_LEGGINGS = ITEMS.register(Constant.Item.IVA_FLIGHT_LEGGINGS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_FLIGHT, GCArmorMaterials.IVA_FLIGHT, ArmorItem.Type.LEGGINGS, 18, new Item.Properties().stacksTo(1)));
    public static final Item IVA_FLIGHT_BOOTS = ITEMS.register(Constant.Item.IVA_FLIGHT_BOOTS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_FLIGHT, GCArmorMaterials.IVA_FLIGHT, ArmorItem.Type.BOOTS, 18, new Item.Properties().stacksTo(1)));

    public static final Item IVA_ATMOS_HELMET = ITEMS.register(Constant.Item.IVA_ATMOS_HELMET, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_ATMOSPHERIC, GCArmorMaterials.IVA_ATMOSPHERIC, ArmorItem.Type.HELMET, 22, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item IVA_ATMOS_CHESTPLATE = ITEMS.register(Constant.Item.IVA_ATMOS_CHESTPLATE, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_ATMOSPHERIC, GCArmorMaterials.IVA_ATMOSPHERIC, ArmorItem.Type.CHESTPLATE, 22, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item IVA_ATMOS_LEGGINGS = ITEMS.register(Constant.Item.IVA_ATMOS_LEGGINGS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_ATMOSPHERIC, GCArmorMaterials.IVA_ATMOSPHERIC, ArmorItem.Type.LEGGINGS, 22, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item IVA_ATMOS_BOOTS = ITEMS.register(Constant.Item.IVA_ATMOS_BOOTS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.IVA_ATMOSPHERIC, GCArmorMaterials.IVA_ATMOSPHERIC, ArmorItem.Type.BOOTS, 22, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // SPACE SUITS — EVA LINE (4 TIERS, PRESSURIZED PLSS, VACUUM RATED)
    public static final Item EVA_ORBITAL_HELMET = ITEMS.register(Constant.Item.EVA_ORBITAL_HELMET, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_ORBITAL, GCArmorMaterials.EVA_ORBITAL, ArmorItem.Type.HELMET, 26, new Item.Properties().stacksTo(1)));
    public static final Item EVA_ORBITAL_CHESTPLATE = ITEMS.register(Constant.Item.EVA_ORBITAL_CHESTPLATE, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_ORBITAL, GCArmorMaterials.EVA_ORBITAL, ArmorItem.Type.CHESTPLATE, 26, new Item.Properties().stacksTo(1)));
    public static final Item EVA_ORBITAL_LEGGINGS = ITEMS.register(Constant.Item.EVA_ORBITAL_LEGGINGS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_ORBITAL, GCArmorMaterials.EVA_ORBITAL, ArmorItem.Type.LEGGINGS, 26, new Item.Properties().stacksTo(1)));
    public static final Item EVA_ORBITAL_BOOTS = ITEMS.register(Constant.Item.EVA_ORBITAL_BOOTS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_ORBITAL, GCArmorMaterials.EVA_ORBITAL, ArmorItem.Type.BOOTS, 26, new Item.Properties().stacksTo(1)));

    public static final Item CRYO_THERMAL_HELMET = ITEMS.register(Constant.Item.CRYO_THERMAL_HELMET, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_CRYO_THERMAL, GCArmorMaterials.EVA_CRYO_THERMAL, ArmorItem.Type.HELMET, 32, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item CRYO_THERMAL_CHESTPLATE = ITEMS.register(Constant.Item.CRYO_THERMAL_CHESTPLATE, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_CRYO_THERMAL, GCArmorMaterials.EVA_CRYO_THERMAL, ArmorItem.Type.CHESTPLATE, 32, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item CRYO_THERMAL_LEGGINGS = ITEMS.register(Constant.Item.CRYO_THERMAL_LEGGINGS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_CRYO_THERMAL, GCArmorMaterials.EVA_CRYO_THERMAL, ArmorItem.Type.LEGGINGS, 32, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item CRYO_THERMAL_BOOTS = ITEMS.register(Constant.Item.CRYO_THERMAL_BOOTS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_CRYO_THERMAL, GCArmorMaterials.EVA_CRYO_THERMAL, ArmorItem.Type.BOOTS, 32, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final Item HYPERBARIC_HAZARD_HELMET = ITEMS.register(Constant.Item.HYPERBARIC_HAZARD_HELMET, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_HYPERBARIC_HAZARD, GCArmorMaterials.EVA_HYPERBARIC_HAZARD, ArmorItem.Type.HELMET, 40, new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    public static final Item HYPERBARIC_HAZARD_CHESTPLATE = ITEMS.register(Constant.Item.HYPERBARIC_HAZARD_CHESTPLATE, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_HYPERBARIC_HAZARD, GCArmorMaterials.EVA_HYPERBARIC_HAZARD, ArmorItem.Type.CHESTPLATE, 40, new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    public static final Item HYPERBARIC_HAZARD_LEGGINGS = ITEMS.register(Constant.Item.HYPERBARIC_HAZARD_LEGGINGS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_HYPERBARIC_HAZARD, GCArmorMaterials.EVA_HYPERBARIC_HAZARD, ArmorItem.Type.LEGGINGS, 40, new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    public static final Item HYPERBARIC_HAZARD_BOOTS = ITEMS.register(Constant.Item.HYPERBARIC_HAZARD_BOOTS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_HYPERBARIC_HAZARD, GCArmorMaterials.EVA_HYPERBARIC_HAZARD, ArmorItem.Type.BOOTS, 40, new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));

    public static final Item MK4_DEEP_SPACE_HELMET = ITEMS.register(Constant.Item.MK4_DEEP_SPACE_HELMET, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_MK4_DEEP_SPACE, GCArmorMaterials.EVA_MK4_DEEP_SPACE, ArmorItem.Type.HELMET, 50, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final Item MK4_DEEP_SPACE_CHESTPLATE = ITEMS.register(Constant.Item.MK4_DEEP_SPACE_CHESTPLATE, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_MK4_DEEP_SPACE, GCArmorMaterials.EVA_MK4_DEEP_SPACE, ArmorItem.Type.CHESTPLATE, 50, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final Item MK4_DEEP_SPACE_LEGGINGS = ITEMS.register(Constant.Item.MK4_DEEP_SPACE_LEGGINGS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_MK4_DEEP_SPACE, GCArmorMaterials.EVA_MK4_DEEP_SPACE, ArmorItem.Type.LEGGINGS, 50, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final Item MK4_DEEP_SPACE_BOOTS = ITEMS.register(Constant.Item.MK4_DEEP_SPACE_BOOTS, new SpaceSuitArmorItem(dev.galacticraft.api.suit.SpaceSuitTier.EVA_MK4_DEEP_SPACE, GCArmorMaterials.EVA_MK4_DEEP_SPACE, ArmorItem.Type.BOOTS, 50, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // SPACE SUIT MODULES (GEAR INVENTORY SLOTS 8..11)
    public static final Item PRESSURE_SEAL_MK1 = ITEMS.register(Constant.Item.PRESSURE_SEAL_MK1, new SuitModuleItem(new Item.Properties(), dev.galacticraft.api.suit.SuitModuleType.PRESSURE_SEAL, 0.0F, 0.0F, 12.0F, 1.0F, 0.0F, false, 1.0F));
    public static final Item PRESSURE_SEAL_MK2 = ITEMS.register(Constant.Item.PRESSURE_SEAL_MK2, new SuitModuleItem(new Item.Properties().rarity(Rarity.RARE), dev.galacticraft.api.suit.SuitModuleType.PRESSURE_SEAL, 0.0F, 0.0F, 150.0F, 2.0F, 0.0F, false, 1.0F));
    public static final Item THERMAL_REGULATOR_MK1 = ITEMS.register(Constant.Item.THERMAL_REGULATOR_MK1, new SuitModuleItem(new Item.Properties(), dev.galacticraft.api.suit.SuitModuleType.THERMAL_REGULATOR, 80.0F, 80.0F, 0.0F, 0.0F, 0.0F, false, 1.0F));
    public static final Item THERMAL_REGULATOR_MK2 = ITEMS.register(Constant.Item.THERMAL_REGULATOR_MK2, new SuitModuleItem(new Item.Properties().rarity(Rarity.RARE), dev.galacticraft.api.suit.SuitModuleType.THERMAL_REGULATOR, 160.0F, 160.0F, 0.0F, 0.0F, 0.0F, false, 1.0F));
    public static final Item CRYO_HEATER_MODULE = ITEMS.register(Constant.Item.CRYO_HEATER_MODULE, new SuitModuleItem(new Item.Properties().rarity(Rarity.UNCOMMON), dev.galacticraft.api.suit.SuitModuleType.THERMAL_REGULATOR, 120.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, 1.0F));
    public static final Item RADIATION_SHIELD_MK1 = ITEMS.register(Constant.Item.RADIATION_SHIELD_MK1, new SuitModuleItem(new Item.Properties(), dev.galacticraft.api.suit.SuitModuleType.RADIATION_SHIELD, 0.0F, 0.0F, 0.0F, 0.0F, 0.15F, false, 1.0F));
    public static final Item RADIATION_SHIELD_MK2 = ITEMS.register(Constant.Item.RADIATION_SHIELD_MK2, new SuitModuleItem(new Item.Properties().rarity(Rarity.RARE), dev.galacticraft.api.suit.SuitModuleType.RADIATION_SHIELD, 0.0F, 0.0F, 0.0F, 0.0F, 0.30F, false, 1.0F));
    public static final Item ACID_NEUTRALIZER_MODULE = ITEMS.register(Constant.Item.ACID_NEUTRALIZER_MODULE, new SuitModuleItem(new Item.Properties().rarity(Rarity.UNCOMMON), dev.galacticraft.api.suit.SuitModuleType.AUXILIARY, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, true, 1.0F));
    public static final Item SUIT_CAPACITOR_MODULE = ITEMS.register(Constant.Item.SUIT_CAPACITOR_MODULE, new SuitModuleItem(new Item.Properties().rarity(Rarity.UNCOMMON), dev.galacticraft.api.suit.SuitModuleType.AUXILIARY, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, 0.75F));

    // ANTI-RADIATION MEDICAL CONSUMABLES
    public static final Item ANTI_RADIATION_PILL = ITEMS.register(Constant.Item.ANTI_RADIATION_PILL, new AntiRadiationConsumableItem(new Item.Properties().stacksTo(16), 250.0F, false, 12));
    public static final Item RAD_AWAY_INJECTOR = ITEMS.register(Constant.Item.RAD_AWAY_INJECTOR, new AntiRadiationConsumableItem(new Item.Properties().stacksTo(4).rarity(Rarity.UNCOMMON), 600.0F, true, 16));

    // THERMAL PADDING
    public static final Item THERMAL_PADDING_HELMET = ITEMS.register(Constant.Item.THERMAL_PADDING_HELMET, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));
    public static final Item THERMAL_PADDING_CHESTPIECE = ITEMS.register(Constant.Item.THERMAL_PADDING_CHESTPIECE, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));
    public static final Item THERMAL_PADDING_LEGGINGS = ITEMS.register(Constant.Item.THERMAL_PADDING_LEGGINGS, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));
    public static final Item THERMAL_PADDING_BOOTS = ITEMS.register(Constant.Item.THERMAL_PADDING_BOOTS, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));

    public static final Item ISOTHERMAL_PADDING_HELMET = ITEMS.register(Constant.Item.ISOTHERMAL_PADDING_HELMET, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));
    public static final Item ISOTHERMAL_PADDING_CHESTPIECE = ITEMS.register(Constant.Item.ISOTHERMAL_PADDING_CHESTPIECE, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));
    public static final Item ISOTHERMAL_PADDING_LEGGINGS = ITEMS.register(Constant.Item.ISOTHERMAL_PADDING_LEGGINGS, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));
    public static final Item ISOTHERMAL_PADDING_BOOTS = ITEMS.register(Constant.Item.ISOTHERMAL_PADDING_BOOTS, new AccessoryItem(new Item.Properties(), SoundEvents.ARMOR_EQUIP_LEATHER));

    // BATTERIES
    public static final BatteryItem BATTERY = ITEMS.register(Constant.Item.BATTERY, new BatteryItem(new Item.Properties().stacksTo(1), 15000, 500));
    public static final Item INFINITE_BATTERY = ITEMS.register(Constant.Item.INFINITE_BATTERY, new InfiniteBatteryItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final Item ATOMIC_BATTERY = ITEMS.register(Constant.Item.ATOMIC_BATTERY, new AtomicBatteryItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // GALACTICRAFT INVENTORY
    public static final Item SMALL_OXYGEN_TANK = ITEMS.register(Constant.Item.SMALL_OXYGEN_TANK, new OxygenTankItem(new Item.Properties(), (int) Galacticraft.CONFIG.smallOxygenTankCapacity(), OxygenTankItem.PRESSURE_SMALL_BAR, 0.0F));
    public static final Item MEDIUM_OXYGEN_TANK = ITEMS.register(Constant.Item.MEDIUM_OXYGEN_TANK, new OxygenTankItem(new Item.Properties(), (int) Galacticraft.CONFIG.mediumOxygenTankCapacity(), OxygenTankItem.PRESSURE_MEDIUM_BAR, 0.01F));
    public static final Item LARGE_OXYGEN_TANK = ITEMS.register(Constant.Item.LARGE_OXYGEN_TANK, new OxygenTankItem(new Item.Properties(), (int) Galacticraft.CONFIG.largeOxygenTankCapacity(), OxygenTankItem.PRESSURE_LARGE_BAR, 0.025F));
    public static final Item INFINITE_OXYGEN_TANK = ITEMS.register(Constant.Item.INFINITE_OXYGEN_TANK, new InfiniteOxygenTankItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final Item EVA_RCS_TANK = ITEMS.register(Constant.Item.EVA_RCS_TANK, new EvaRcsTankItem(new Item.Properties(), EvaRcsTankItem.DEFAULT_CAPACITY, false));
    public static final Item INFINITE_RCS_TANK = ITEMS.register(Constant.Item.INFINITE_RCS_TANK, new EvaRcsTankItem(new Item.Properties().rarity(Rarity.EPIC), EvaRcsTankItem.DEFAULT_CAPACITY, true));
    public static final Item NITROGEN_TANK = ITEMS.register(Constant.Item.NITROGEN_TANK, new NitrogenTankItem(new Item.Properties(), NitrogenTankItem.DEFAULT_CAPACITY));

    public static final Item OXYGEN_MASK = ITEMS.register(Constant.Item.OXYGEN_MASK, new OxygenMaskItem(new Item.Properties()));
    public static final Item OXYGEN_GEAR = ITEMS.register(Constant.Item.OXYGEN_GEAR, new OxygenGearItem(new Item.Properties()));

    public static final Item FREQUENCY_MODULE = ITEMS.register(Constant.Item.FREQUENCY_MODULE, new FrequencyModuleItem(new Item.Properties()));
    public static final Item SHIELD_CONTROLLER = ITEMS.register(Constant.Item.SHIELD_CONTROLLER, new ShieldControllerItem(new Item.Properties()));

    public static final ParachuteItem PARACHUTE = ITEMS.register(Constant.Item.PARACHUTE, new ParachuteItem(null, new Item.Properties().stacksTo(16)));
    public static final GCRegistry.ColorSet<ParachuteItem> DYED_PARACHUTES = ITEMS.registerColored(Constant.Item.PARACHUTE, color -> new ParachuteItem(color, new Item.Properties().stacksTo(16)));

    public static final Item EMERGENCY_KIT = ITEMS.register(Constant.Item.EMERGENCY_KIT, new EmergencyKitItem(new Item.Properties().stacksTo(1)));

    // SMITHING TEMPLATES
    public static final Item TITANTIUM_UPGRADE_SMITHING_TEMPLATE = ITEMS.register(Constant.Item.TITANTIUM_UPGRADE_SMITHING_TEMPLATE, new SmithingTemplateItem(
            Component.translatable(Translations.Misc.UPGRADE_TITANIUM_APPLIES_TO).withStyle(Constant.Text.BLUE_STYLE),
            Component.translatable(Translations.Misc.UPGRADE_TITANIUM_INGREDIENTS).withStyle(Constant.Text.BLUE_STYLE),
            Component.translatable(Translations.Misc.UPGRADE_TITANIUM_DESCRIPTION).withStyle(Constant.Text.GRAY_STYLE),
            Component.translatable(Translations.Misc.UPGRADE_TITANIUM_BASE_SLOT_DESCRIPTION),
            Component.translatable(Translations.Misc.UPGRADE_TITANIUM_ADDITIONS_SLOT_DESCRIPTON),
            List.of(ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"),
                    ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"),
                    ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
                    ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots"),
                    ResourceLocation.withDefaultNamespace("item/empty_slot_hoe"),
                    ResourceLocation.withDefaultNamespace("item/empty_slot_axe"),
                    ResourceLocation.withDefaultNamespace("item/empty_slot_sword"),
                    ResourceLocation.withDefaultNamespace("item/empty_slot_shovel"),
                    ResourceLocation.withDefaultNamespace("item/empty_slot_pickaxe")),
            List.of(ResourceLocation.withDefaultNamespace("item/empty_slot_ingot"))
    ));

    // ORBITAL SPACE STATION CORE MODULE (SPATIAL CARGO)
    public static final Item STATION_CORE_MODULE = ITEMS.register(Constant.Item.STATION_CORE_MODULE, new StationModuleItem(dev.galacticraft.mod.content.station.StationModuleType.CORE, new Item.Properties().rarity(Rarity.RARE)));

    // MODULAR ROCKET PART BLOCK ITEMS
    public static final Item ROCKET_PART_COMMAND = registerBlockItem(Constant.Block.ROCKET_PART_COMMAND, new ModularRocketPartBlockItem(GCBlocks.ROCKET_PART_COMMAND, new Item.Properties().stacksTo(1)));
    public static final Item ROCKET_PART_ENGINE = registerBlockItem(Constant.Block.ROCKET_PART_ENGINE, new ModularRocketPartBlockItem(GCBlocks.ROCKET_PART_ENGINE, new Item.Properties().stacksTo(1)));
    public static final Item ROCKET_PART_TANK = registerBlockItem(Constant.Block.ROCKET_PART_TANK, new ModularRocketPartBlockItem(GCBlocks.ROCKET_PART_TANK, new Item.Properties().stacksTo(1)));
    public static final Item ROCKET_PART_ADAPTER = registerBlockItem(Constant.Block.ROCKET_PART_ADAPTER, new ModularRocketPartBlockItem(GCBlocks.ROCKET_PART_ADAPTER, new Item.Properties().stacksTo(1)));
    public static final Item ROCKET_PART_PAYLOAD = registerBlockItem(Constant.Block.ROCKET_PART_PAYLOAD, new ModularRocketPartBlockItem(GCBlocks.ROCKET_PART_PAYLOAD, new Item.Properties().stacksTo(1)));
    public static final Item ROCKET_PART_UTILITY = registerBlockItem(Constant.Block.ROCKET_PART_UTILITY, new ModularRocketPartBlockItem(GCBlocks.ROCKET_PART_UTILITY, new Item.Properties().stacksTo(1)));

    // SCHEMATICS
    public static final Item PART_SCHEMATIC_COMMAND = ITEMS.register(Constant.Item.PART_SCHEMATIC_COMMAND, new PartCategorySchematicItem(RocketPartCategory.COMMAND, new Item.Properties().stacksTo(1)));
    public static final Item PART_SCHEMATIC_ENGINE = ITEMS.register(Constant.Item.PART_SCHEMATIC_ENGINE, new PartCategorySchematicItem(RocketPartCategory.ENGINE, new Item.Properties().stacksTo(1)));
    public static final Item PART_SCHEMATIC_TANK = ITEMS.register(Constant.Item.PART_SCHEMATIC_TANK, new PartCategorySchematicItem(RocketPartCategory.TANK, new Item.Properties().stacksTo(1)));
    public static final Item PART_SCHEMATIC_ADAPTER = ITEMS.register(Constant.Item.PART_SCHEMATIC_ADAPTER, new PartCategorySchematicItem(RocketPartCategory.ADAPTER, new Item.Properties().stacksTo(1)));
    public static final Item PART_SCHEMATIC_PAYLOAD = ITEMS.register(Constant.Item.PART_SCHEMATIC_PAYLOAD, new PartCategorySchematicItem(RocketPartCategory.PAYLOAD, new Item.Properties().stacksTo(1)));
    public static final Item PART_SCHEMATIC_UTILITY = ITEMS.register(Constant.Item.PART_SCHEMATIC_UTILITY, new PartCategorySchematicItem(RocketPartCategory.UTILITY, new Item.Properties().stacksTo(1)));

    // FLIGHT TELEMETRY, DATA DRIVES & ORBITAL SURVEY CARTOGRAPHY
    public static final Item BLANK_DATA_DRIVE = ITEMS.register(Constant.Item.BLANK_DATA_DRIVE, new BlankDataDriveItem(new Item.Properties().stacksTo(16)));
    public static final Item RECORDED_DATA_DRIVE = ITEMS.register(Constant.Item.RECORDED_DATA_DRIVE, new RecordedDataDriveItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()));
    public static final Item BLANK_SCHEMATIC_DISC = ITEMS.register(Constant.Item.BLANK_SCHEMATIC_DISC, new BlankSchematicDiscItem(new Item.Properties().stacksTo(16)));
    public static final Item ORBITAL_SURVEY_MAP = ITEMS.register(Constant.Item.ORBITAL_SURVEY_MAP, new OrbitalSurveyMapItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item AEROSPACE_MANUAL = ITEMS.register(Constant.Item.AEROSPACE_MANUAL, new AerospaceManualItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item MULTIBLOCK_PREVIEW = ITEMS.register(Constant.Item.MULTIBLOCK_PREVIEW, new IndustrialMultiblockPreviewItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final Item ASTRO_MINER_SCHEMATIC = ITEMS.register(Constant.Item.ASTRO_MINER_SCHEMATIC, new SchematicItem(new Item.Properties()));

    // LEGACY MUSIC DISCS
    public static final Item LEGACY_MUSIC_DISC_MARS = ITEMS.register(Constant.Item.LEGACY_MUSIC_DISC_MARS, new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(GCJukeboxSongs.MARS)));
    public static final Item LEGACY_MUSIC_DISC_MIMAS = ITEMS.register(Constant.Item.LEGACY_MUSIC_DISC_MIMAS, new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(GCJukeboxSongs.MIMAS)));
    public static final Item LEGACY_MUSIC_DISC_ORBIT = ITEMS.register(Constant.Item.LEGACY_MUSIC_DISC_ORBIT, new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(GCJukeboxSongs.ORBIT)));
    public static final Item LEGACY_MUSIC_DISC_SPACERACE = ITEMS.register(Constant.Item.LEGACY_MUSIC_DISC_SPACERACE, new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(GCJukeboxSongs.SPACERACE)));

    // FLUID BUCKETS
    public static final Item CRUDE_OIL_BUCKET = ITEMS.register(Constant.Item.CRUDE_OIL_BUCKET, new BucketItem(GCFluids.CRUDE_OIL, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item FUEL_BUCKET = ITEMS.register(Constant.Item.FUEL_BUCKET, new BucketItem(GCFluids.FUEL, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item SULFURIC_ACID_BUCKET = ITEMS.register(Constant.Item.SULFURIC_ACID_BUCKET, new BucketItem(GCFluids.SULFURIC_ACID, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_OXYGEN_BUCKET = ITEMS.register(Constant.Item.LIQUID_OXYGEN_BUCKET, new BucketItem(GCFluids.LIQUID_OXYGEN, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_HYDROGEN_BUCKET = ITEMS.register(Constant.Item.LIQUID_HYDROGEN_BUCKET, new BucketItem(GCFluids.LIQUID_HYDROGEN, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_METHANE_BUCKET = ITEMS.register(Constant.Item.LIQUID_METHANE_BUCKET, new BucketItem(GCFluids.LIQUID_METHANE, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item MONOPROPELLANT_BUCKET = ITEMS.register(Constant.Item.MONOPROPELLANT_BUCKET, new BucketItem(GCFluids.MONOPROPELLANT, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_XENON_BUCKET = ITEMS.register(Constant.Item.LIQUID_XENON_BUCKET, new BucketItem(GCFluids.LIQUID_XENON, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_N2O4_BUCKET = ITEMS.register(Constant.Item.LIQUID_N2O4_BUCKET, new BucketItem(GCFluids.LIQUID_N2O4, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_NITROGEN_BUCKET = ITEMS.register(Constant.Item.LIQUID_NITROGEN_BUCKET, new BucketItem(GCFluids.LIQUID_NITROGEN, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_HELIUM_BUCKET = ITEMS.register(Constant.Item.LIQUID_HELIUM_BUCKET, new BucketItem(GCFluids.LIQUID_HELIUM, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_ARGON_BUCKET = ITEMS.register(Constant.Item.LIQUID_ARGON_BUCKET, new BucketItem(GCFluids.LIQUID_ARGON, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final Item LIQUID_KRYPTON_BUCKET = ITEMS.register(Constant.Item.LIQUID_KRYPTON_BUCKET, new BucketItem(GCFluids.LIQUID_KRYPTON, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    // CANNED FOOD
    public static final CannedFoodItem EMPTY_CAN = ITEMS.register(Constant.Item.EMPTY_CAN, new CannedFoodItem(new Item.Properties().food(null)));
    public static final CannedFoodItem CANNED_FOOD = ITEMS.register(Constant.Item.CANNED_FOOD, new CannedFoodItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(0).saturationModifier(0).build()).stacksTo(1)));

    // SPAWN EGGS
    public static final Item MOON_VILLAGER_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.MOON_VILLAGER, new SpawnEggItem(GCEntityTypes.MOON_VILLAGER, 0x74a3cf, 0xba2500, new Item.Properties()));
    public static final Item EVOLVED_ZOMBIE_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_ZOMBIE, new SpawnEggItem(GCEntityTypes.EVOLVED_ZOMBIE, 0x00afaf, 0x463aa5, new Item.Properties()));
    public static final Item EVOLVED_CREEPER_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_CREEPER, new SpawnEggItem(GCEntityTypes.EVOLVED_CREEPER, 0x0da70b, 0xa8d0d9, new Item.Properties()));
    public static final Item EVOLVED_SKELETON_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_SKELETON, new SpawnEggItem(GCEntityTypes.EVOLVED_SKELETON, 0xc1c1c1, 0xff9600, new Item.Properties()));
    public static final Item EVOLVED_SPIDER_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_SPIDER, new SpawnEggItem(GCEntityTypes.EVOLVED_SPIDER, 0x342d27, 0x5aff0e, new Item.Properties()));
    public static final Item EVOLVED_ENDERMAN_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_ENDERMAN, new SpawnEggItem(GCEntityTypes.EVOLVED_ENDERMAN, 0x161616, 0xcc00fa, new Item.Properties()));
    public static final Item EVOLVED_WITCH_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_WITCH, new SpawnEggItem(GCEntityTypes.EVOLVED_WITCH, 0x30144d, 0x51a03e, new Item.Properties()));
    public static final Item EVOLVED_PILLAGER_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_PILLAGER, new SpawnEggItem(GCEntityTypes.EVOLVED_PILLAGER, 0x532f36, 0x264747, new Item.Properties()));
    public static final Item EVOLVED_EVOKER_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_EVOKER, new SpawnEggItem(GCEntityTypes.EVOLVED_EVOKER, 0x1e1c1a, 0xd3cf99, new Item.Properties()));
    public static final Item EVOLVED_VINDICATOR_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.EVOLVED_VINDICATOR, new SpawnEggItem(GCEntityTypes.EVOLVED_VINDICATOR, 0x3f3b37, 0x275e61, new Item.Properties()));
    public static final Item GAZER_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.GAZER, new SpawnEggItem(GCEntityTypes.GAZER, 0xdbdddb, 0x5c5c5c, new Item.Properties()));
    public static final Item RUMBLER_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.RUMBLER, new SpawnEggItem(GCEntityTypes.RUMBLER, 0x5c5c5c, 0x36383e, new Item.Properties()));
    public static final Item COMET_CUBE_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.COMET_CUBE, new SpawnEggItem(GCEntityTypes.COMET_CUBE, 0xd5d8d8, 0x92b9fe, new Item.Properties()));
    public static final Item OLI_GRUB_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.OLI_GRUB, new SpawnEggItem(GCEntityTypes.OLI_GRUB, 0xd4dd7e, 0xa4bf63, new Item.Properties()));
    public static final Item GREY_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.GREY, new SpawnEggItem(GCEntityTypes.GREY, 0x656463, 0x769e41, new Item.Properties()));
    public static final Item ARCH_GREY_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.ARCH_GREY, new SpawnEggItem(GCEntityTypes.ARCH_GREY, 0x656463, 0x2d8563, new Item.Properties()));
    public static final Item SLIMELING_SPAWN_EGG = ITEMS.register(Constant.SpawnEgg.SLIMELING, new SpawnEggItem(GCEntityTypes.SLIMELING, 0x51a03e, 0xd2783b, new Item.Properties()));

    // MODULAR VEHICLES (PHASE 1, PHASE 2 ROTORCRAFT & PHASE 3 FIXED-WING)
    public static final Item VEHICLE_CRATE = ITEMS.register("vehicle_crate", new VehicleCrateItem(new Item.Properties()));
    public static final Item VEHICLE_WRENCH = ITEMS.register("vehicle_wrench", new VehicleWrenchItem(new Item.Properties()));
    public static final Item DRONE_REMOTE_CONTROLLER = ITEMS.register("drone_remote_controller", new DroneRemoteControllerItem(new Item.Properties()));

    public static final Item SCOUT_ROVER_CHASSIS = ITEMS.register("scout_rover_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_SCOUT_ROVER, new Item.Properties()));
    public static final Item UTILITY_BUGGY_CHASSIS = ITEMS.register("utility_buggy_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_UTILITY_BUGGY, new Item.Properties()));
    public static final Item HEAVY_HAULER_CHASSIS = ITEMS.register("heavy_hauler_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_HEAVY_HAULER, new Item.Properties()));
    public static final Item ROCKET_TRANSPORTER_CHASSIS = ITEMS.register("rocket_transporter_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_ROCKET_TRANSPORTER, new Item.Properties()));
    public static final Item MICRO_DRONE_CHASSIS = ITEMS.register("micro_drone_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_MICRO_DRONE, new Item.Properties()));
    public static final Item LIGHT_HELICOPTER_CHASSIS = ITEMS.register("light_helicopter_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_LIGHT_HELICOPTER, new Item.Properties()));
    public static final Item HEAVY_VTOL_CHASSIS = ITEMS.register("heavy_vtol_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_HEAVY_VTOL, new Item.Properties()));
    public static final Item LIGHT_AIRPLANE_CHASSIS = ITEMS.register("light_airplane_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_LIGHT_AIRPLANE, new Item.Properties()));
    public static final Item CARGO_AIRPLANE_CHASSIS = ITEMS.register("cargo_airplane_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_CARGO_AIRPLANE, new Item.Properties()));
    public static final Item ASTRO_MINER_CHASSIS = ITEMS.register("astro_miner_chassis", new VehicleChassisItem(VehicleRegistry.CHASSIS_ASTRO_MINER, new Item.Properties()));

    public static final Item STANDARD_WHEEL_SET = ITEMS.register("standard_wheel_set", new VehiclePartItem(VehicleRegistry.PART_STANDARD_WHEELS, new Item.Properties()));
    public static final Item HEAVY_TRACKS = ITEMS.register("heavy_tracks", new VehiclePartItem(VehicleRegistry.PART_HEAVY_TRACKS, new Item.Properties()));
    public static final Item ROCKER_BOGIE_6X6 = ITEMS.register("rocker_bogie_6x6", new VehiclePartItem(VehicleRegistry.PART_ROCKER_BOGIE_6X6, new Item.Properties()));
    public static final Item COAXIAL_MARS_ROTOR = ITEMS.register("coaxial_mars_rotor", new VehiclePartItem(VehicleRegistry.PART_COAXIAL_MARS_ROTOR, new Item.Properties()));
    public static final Item HEAVY_LIFT_ROTOR = ITEMS.register("heavy_lift_rotor", new VehiclePartItem(VehicleRegistry.PART_HEAVY_LIFT_ROTOR, new Item.Properties()));
    public static final Item VTOL_THRUSTER = ITEMS.register("vtol_thruster", new VehiclePartItem(VehicleRegistry.PART_VTOL_THRUSTER, new Item.Properties()));
    public static final Item STANDARD_AIRPLANE_WING = ITEMS.register("standard_airplane_wing", new VehiclePartItem(VehicleRegistry.PART_STANDARD_WING, new Item.Properties()));
    public static final Item HIGH_ASPECT_MARS_WING = ITEMS.register("high_aspect_mars_wing", new VehiclePartItem(VehicleRegistry.PART_HIGH_ASPECT_MARS_WING, new Item.Properties()));
    public static final Item HEAVY_CARGO_WING = ITEMS.register("heavy_cargo_wing", new VehiclePartItem(VehicleRegistry.PART_HEAVY_CARGO_WING, new Item.Properties()));
    public static final Item ELECTRIC_PROPELLER = ITEMS.register("electric_propeller", new VehiclePartItem(VehicleRegistry.PART_ELECTRIC_PROPELLER, new Item.Properties()));
    public static final Item HIGH_SPEED_DUCTED_FAN = ITEMS.register("high_speed_ducted_fan", new VehiclePartItem(VehicleRegistry.PART_HIGH_SPEED_DUCTED_FAN, new Item.Properties()));
    public static final Item RETRACTABLE_LANDING_GEAR = ITEMS.register("retractable_landing_gear", new VehiclePartItem(VehicleRegistry.PART_RETRACTABLE_GEAR, new Item.Properties()));
    public static final Item BATTERY_BANK = ITEMS.register("battery_bank", new VehiclePartItem(VehicleRegistry.PART_BATTERY_BANK, new Item.Properties()));
    public static final Item SOLAR_ARRAY_MODULE = ITEMS.register("solar_array_module", new VehiclePartItem(VehicleRegistry.PART_SOLAR_ARRAY, new Item.Properties()));
    public static final Item RTG_CORE_MODULE = ITEMS.register("rtg_core_module", new VehiclePartItem(VehicleRegistry.PART_RTG_CORE, new Item.Properties()));
    public static final Item LOX_FUEL_ENGINE = ITEMS.register("lox_fuel_engine", new VehiclePartItem(VehicleRegistry.PART_LOX_ENGINE, new Item.Properties()));
    public static final Item PILOT_COCKPIT_SEAT = ITEMS.register("pilot_cockpit_seat", new VehiclePartItem(VehicleRegistry.PART_PILOT_SEAT, new Item.Properties()));
    public static final Item PASSENGER_SEAT = ITEMS.register("passenger_seat", new VehiclePartItem(VehicleRegistry.PART_PASSENGER_SEAT, new Item.Properties()));
    public static final Item CREW_BENCH_SEAT = ITEMS.register("crew_bench_seat", new VehiclePartItem(VehicleRegistry.PART_CREW_BENCH, new Item.Properties()));
    public static final Item CARGO_RACK_BAY = ITEMS.register("cargo_rack_bay", new VehiclePartItem(VehicleRegistry.PART_CARGO_RACK, new Item.Properties()));
    public static final Item HEAVY_CARGO_CONTAINER = ITEMS.register("heavy_cargo_container", new VehiclePartItem(VehicleRegistry.PART_HEAVY_CARGO_BAY, new Item.Properties()));
    public static final Item ORE_HOPPER_BAY = ITEMS.register("ore_hopper_bay", new VehiclePartItem(VehicleRegistry.PART_ORE_HOPPER_BAY, new Item.Properties()));
    public static final Item ION_THRUSTER_POD = ITEMS.register("ion_thruster_pod", new VehiclePartItem(VehicleRegistry.PART_ION_THRUSTER, new Item.Properties()));
    public static final Item MINING_LASER_MK1 = ITEMS.register("mining_laser_mk1", new VehiclePartItem(VehicleRegistry.PART_MINING_LASER_MK1, new Item.Properties()));
    public static final Item PLASMA_MINING_LASER = ITEMS.register("plasma_mining_laser", new VehiclePartItem(VehicleRegistry.PART_PLASMA_MINING_LASER, new Item.Properties()));
    public static final Item CAMERA_MAST_360 = ITEMS.register("camera_mast_360", new VehiclePartItem(VehicleRegistry.PART_CAMERA_MAST, new Item.Properties()));
    public static final Item GEOLOGICAL_DRILL_ARM = ITEMS.register("geological_drill_arm", new VehiclePartItem(VehicleRegistry.PART_DRILL_ARM, new Item.Properties()));
    public static final Item AI_CORE_MODULE = ITEMS.register("ai_core_module", new VehiclePartItem(VehicleRegistry.PART_AI_CORE, new Item.Properties()));
    public static final Item GAUGE_SPEEDOMETER = ITEMS.register("gauge_speedometer", new VehiclePartItem(VehicleRegistry.PART_GAUGE_SPEEDOMETER, new Item.Properties()));
    public static final Item GAUGE_BATTERY_FUEL = ITEMS.register("gauge_battery_fuel", new VehiclePartItem(VehicleRegistry.PART_GAUGE_POWER, new Item.Properties()));
    public static final Item GAUGE_ATMOSPHERE_O2 = ITEMS.register("gauge_atmosphere_o2", new VehiclePartItem(VehicleRegistry.PART_GAUGE_ATMOSPHERE, new Item.Properties()));
    public static final Item GAUGE_COMPASS_NAV = ITEMS.register("gauge_compass_nav", new VehiclePartItem(VehicleRegistry.PART_GAUGE_COMPASS, new Item.Properties()));
    public static final Item GAUGE_HORIZON_RADAR = ITEMS.register("gauge_horizon_radar", new VehiclePartItem(VehicleRegistry.PART_GAUGE_HORIZON, new Item.Properties()));

    // ADAPTIVE PLATFORM UPGRADES (6 FAMILIES x MK I-III = 18 ITEMS)
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_ASSEMBLY_MK1 = registerPlatformUpgrade("platform_upgrade_assembly_mk1", PlatformUpgradeFamily.ASSEMBLY, PlatformUpgradeTier.MK1);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_ASSEMBLY_MK2 = registerPlatformUpgrade("platform_upgrade_assembly_mk2", PlatformUpgradeFamily.ASSEMBLY, PlatformUpgradeTier.MK2);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_ASSEMBLY_MK3 = registerPlatformUpgrade("platform_upgrade_assembly_mk3", PlatformUpgradeFamily.ASSEMBLY, PlatformUpgradeTier.MK3);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_PROPELLANT_MK1 = registerPlatformUpgrade("platform_upgrade_propellant_mk1", PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK1);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_PROPELLANT_MK2 = registerPlatformUpgrade("platform_upgrade_propellant_mk2", PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK2);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_PROPELLANT_MK3 = registerPlatformUpgrade("platform_upgrade_propellant_mk3", PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK3);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_SAFETY_MK1 = registerPlatformUpgrade("platform_upgrade_safety_mk1", PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK1);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_SAFETY_MK2 = registerPlatformUpgrade("platform_upgrade_safety_mk2", PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK2);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_SAFETY_MK3 = registerPlatformUpgrade("platform_upgrade_safety_mk3", PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK3);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_MAINTENANCE_MK1 = registerPlatformUpgrade("platform_upgrade_maintenance_mk1", PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK1);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_MAINTENANCE_MK2 = registerPlatformUpgrade("platform_upgrade_maintenance_mk2", PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK2);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_MAINTENANCE_MK3 = registerPlatformUpgrade("platform_upgrade_maintenance_mk3", PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK3);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_TELEMETRY_MK1 = registerPlatformUpgrade("platform_upgrade_telemetry_mk1", PlatformUpgradeFamily.TELEMETRY, PlatformUpgradeTier.MK1);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_TELEMETRY_MK2 = registerPlatformUpgrade("platform_upgrade_telemetry_mk2", PlatformUpgradeFamily.TELEMETRY, PlatformUpgradeTier.MK2);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_TELEMETRY_MK3 = registerPlatformUpgrade("platform_upgrade_telemetry_mk3", PlatformUpgradeFamily.TELEMETRY, PlatformUpgradeTier.MK3);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_POWER_MK1 = registerPlatformUpgrade("platform_upgrade_power_mk1", PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK1);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_POWER_MK2 = registerPlatformUpgrade("platform_upgrade_power_mk2", PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK2);
    public static final PlatformUpgradeItem PLATFORM_UPGRADE_POWER_MK3 = registerPlatformUpgrade("platform_upgrade_power_mk3", PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK3);

    // AEROSPACE DATAPAD OS ANTENNA MODULES (MK I - MK III)
    public static final DataPadAntennaItem DATAPAD_ANTENNA_MK1 = ITEMS.register("datapad_antenna_mk1", new DataPadAntennaItem(PlatformUpgradeTier.MK1, new Item.Properties()));
    public static final DataPadAntennaItem DATAPAD_ANTENNA_MK2 = ITEMS.register("datapad_antenna_mk2", new DataPadAntennaItem(PlatformUpgradeTier.MK2, new Item.Properties()));
    public static final DataPadAntennaItem DATAPAD_ANTENNA_MK3 = ITEMS.register("datapad_antenna_mk3", new DataPadAntennaItem(PlatformUpgradeTier.MK3, new Item.Properties()));

    // ENDGAME T4 CAMPUS LAB CONSTRUCTION KITS
    public static final CampusLabKitItem CAMPUS_LAB_KIT_NE_ENGINEERING = ITEMS.register("campus_lab_kit_ne_engineering", new CampusLabKitItem(dev.galacticraft.mod.content.block.platform.CampusLabType.ENGINEERING_ANNEX));
    public static final CampusLabKitItem CAMPUS_LAB_KIT_NW_CLEANROOM = ITEMS.register("campus_lab_kit_nw_cleanroom", new CampusLabKitItem(dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD));
    public static final CampusLabKitItem CAMPUS_LAB_KIT_SE_PROPELLANT = ITEMS.register("campus_lab_kit_se_propellant", new CampusLabKitItem(dev.galacticraft.mod.content.block.platform.CampusLabType.PROPELLANT_BUNKER));
    public static final CampusLabKitItem CAMPUS_LAB_KIT_SW_CRAWLER = ITEMS.register("campus_lab_kit_sw_crawler", new CampusLabKitItem(dev.galacticraft.mod.content.block.platform.CampusLabType.CRAWLER_GSE_BAY));

    public static CampusLabKitItem getCampusLabKitItem(dev.galacticraft.mod.content.block.platform.CampusLabType lab) {
        return switch (lab) {
            case ENGINEERING_ANNEX -> CAMPUS_LAB_KIT_NE_ENGINEERING;
            case CLEANROOM_PAYLOAD -> CAMPUS_LAB_KIT_NW_CLEANROOM;
            case PROPELLANT_BUNKER -> CAMPUS_LAB_KIT_SE_PROPELLANT;
            case CRAWLER_GSE_BAY -> CAMPUS_LAB_KIT_SW_CRAWLER;
        };
    }

    public static CampusLabKitItem[] allCampusLabKitItems() {
        return new CampusLabKitItem[]{
                CAMPUS_LAB_KIT_NE_ENGINEERING,
                CAMPUS_LAB_KIT_NW_CLEANROOM,
                CAMPUS_LAB_KIT_SE_PROPELLANT,
                CAMPUS_LAB_KIT_SW_CRAWLER
        };
    }

    public static DataPadAntennaItem getDataPadAntennaItem(int tierLevel) {
        return switch (tierLevel) {
            case 2 -> DATAPAD_ANTENNA_MK2;
            case 3 -> DATAPAD_ANTENNA_MK3;
            default -> DATAPAD_ANTENNA_MK1;
        };
    }

    public static DataPadAntennaItem[] allDataPadAntennaItems() {
        return new DataPadAntennaItem[]{DATAPAD_ANTENNA_MK1, DATAPAD_ANTENNA_MK2, DATAPAD_ANTENNA_MK3};
    }

    public static PlatformUpgradeItem getPlatformUpgradeItem(PlatformUpgradeFamily family, PlatformUpgradeTier tier) {
        return switch (family) {
            case ASSEMBLY -> switch (tier) {
                case MK1 -> PLATFORM_UPGRADE_ASSEMBLY_MK1;
                case MK2 -> PLATFORM_UPGRADE_ASSEMBLY_MK2;
                case MK3 -> PLATFORM_UPGRADE_ASSEMBLY_MK3;
            };
            case PROPELLANT -> switch (tier) {
                case MK1 -> PLATFORM_UPGRADE_PROPELLANT_MK1;
                case MK2 -> PLATFORM_UPGRADE_PROPELLANT_MK2;
                case MK3 -> PLATFORM_UPGRADE_PROPELLANT_MK3;
            };
            case SAFETY -> switch (tier) {
                case MK1 -> PLATFORM_UPGRADE_SAFETY_MK1;
                case MK2 -> PLATFORM_UPGRADE_SAFETY_MK2;
                case MK3 -> PLATFORM_UPGRADE_SAFETY_MK3;
            };
            case MAINTENANCE -> switch (tier) {
                case MK1 -> PLATFORM_UPGRADE_MAINTENANCE_MK1;
                case MK2 -> PLATFORM_UPGRADE_MAINTENANCE_MK2;
                case MK3 -> PLATFORM_UPGRADE_MAINTENANCE_MK3;
            };
            case TELEMETRY -> switch (tier) {
                case MK1 -> PLATFORM_UPGRADE_TELEMETRY_MK1;
                case MK2 -> PLATFORM_UPGRADE_TELEMETRY_MK2;
                case MK3 -> PLATFORM_UPGRADE_TELEMETRY_MK3;
            };
            case POWER_LOGISTICS -> switch (tier) {
                case MK1 -> PLATFORM_UPGRADE_POWER_MK1;
                case MK2 -> PLATFORM_UPGRADE_POWER_MK2;
                case MK3 -> PLATFORM_UPGRADE_POWER_MK3;
            };
        };
    }

    public static PlatformUpgradeItem[] allPlatformUpgradeItems() {
        return new PlatformUpgradeItem[]{
                PLATFORM_UPGRADE_ASSEMBLY_MK1, PLATFORM_UPGRADE_ASSEMBLY_MK2, PLATFORM_UPGRADE_ASSEMBLY_MK3,
                PLATFORM_UPGRADE_PROPELLANT_MK1, PLATFORM_UPGRADE_PROPELLANT_MK2, PLATFORM_UPGRADE_PROPELLANT_MK3,
                PLATFORM_UPGRADE_SAFETY_MK1, PLATFORM_UPGRADE_SAFETY_MK2, PLATFORM_UPGRADE_SAFETY_MK3,
                PLATFORM_UPGRADE_MAINTENANCE_MK1, PLATFORM_UPGRADE_MAINTENANCE_MK2, PLATFORM_UPGRADE_MAINTENANCE_MK3,
                PLATFORM_UPGRADE_TELEMETRY_MK1, PLATFORM_UPGRADE_TELEMETRY_MK2, PLATFORM_UPGRADE_TELEMETRY_MK3,
                PLATFORM_UPGRADE_POWER_MK1, PLATFORM_UPGRADE_POWER_MK2, PLATFORM_UPGRADE_POWER_MK3
        };
    }

    public static ItemStack createVehiclePartStack(ResourceLocation partId) {
        if (VehicleRegistry.PART_STANDARD_WHEELS.equals(partId)) return new ItemStack(STANDARD_WHEEL_SET);
        if (VehicleRegistry.PART_HEAVY_TRACKS.equals(partId)) return new ItemStack(HEAVY_TRACKS);
        if (VehicleRegistry.PART_ROCKER_BOGIE_6X6.equals(partId)) return new ItemStack(ROCKER_BOGIE_6X6);
        if (VehicleRegistry.PART_COAXIAL_MARS_ROTOR.equals(partId)) return new ItemStack(COAXIAL_MARS_ROTOR);
        if (VehicleRegistry.PART_HEAVY_LIFT_ROTOR.equals(partId)) return new ItemStack(HEAVY_LIFT_ROTOR);
        if (VehicleRegistry.PART_VTOL_THRUSTER.equals(partId)) return new ItemStack(VTOL_THRUSTER);
        if (VehicleRegistry.PART_STANDARD_WING.equals(partId)) return new ItemStack(STANDARD_AIRPLANE_WING);
        if (VehicleRegistry.PART_HIGH_ASPECT_MARS_WING.equals(partId)) return new ItemStack(HIGH_ASPECT_MARS_WING);
        if (VehicleRegistry.PART_HEAVY_CARGO_WING.equals(partId)) return new ItemStack(HEAVY_CARGO_WING);
        if (VehicleRegistry.PART_ELECTRIC_PROPELLER.equals(partId)) return new ItemStack(ELECTRIC_PROPELLER);
        if (VehicleRegistry.PART_HIGH_SPEED_DUCTED_FAN.equals(partId)) return new ItemStack(HIGH_SPEED_DUCTED_FAN);
        if (VehicleRegistry.PART_RETRACTABLE_GEAR.equals(partId)) return new ItemStack(RETRACTABLE_LANDING_GEAR);
        if (VehicleRegistry.PART_BATTERY_BANK.equals(partId)) return new ItemStack(BATTERY_BANK);
        if (VehicleRegistry.PART_SOLAR_ARRAY.equals(partId)) return new ItemStack(SOLAR_ARRAY_MODULE);
        if (VehicleRegistry.PART_RTG_CORE.equals(partId)) return new ItemStack(RTG_CORE_MODULE);
        if (VehicleRegistry.PART_LOX_ENGINE.equals(partId)) return new ItemStack(LOX_FUEL_ENGINE);
        if (VehicleRegistry.PART_PILOT_SEAT.equals(partId)) return new ItemStack(PILOT_COCKPIT_SEAT);
        if (VehicleRegistry.PART_PASSENGER_SEAT.equals(partId)) return new ItemStack(PASSENGER_SEAT);
        if (VehicleRegistry.PART_CREW_BENCH.equals(partId)) return new ItemStack(CREW_BENCH_SEAT);
        if (VehicleRegistry.PART_CARGO_RACK.equals(partId)) return new ItemStack(CARGO_RACK_BAY);
        if (VehicleRegistry.PART_HEAVY_CARGO_BAY.equals(partId)) return new ItemStack(HEAVY_CARGO_CONTAINER);
        if (VehicleRegistry.PART_ORE_HOPPER_BAY.equals(partId)) return new ItemStack(ORE_HOPPER_BAY);
        if (VehicleRegistry.PART_ION_THRUSTER.equals(partId)) return new ItemStack(ION_THRUSTER_POD);
        if (VehicleRegistry.PART_MINING_LASER_MK1.equals(partId)) return new ItemStack(MINING_LASER_MK1);
        if (VehicleRegistry.PART_PLASMA_MINING_LASER.equals(partId)) return new ItemStack(PLASMA_MINING_LASER);
        if (VehicleRegistry.PART_CAMERA_MAST.equals(partId)) return new ItemStack(CAMERA_MAST_360);
        if (VehicleRegistry.PART_DRILL_ARM.equals(partId)) return new ItemStack(GEOLOGICAL_DRILL_ARM);
        if (VehicleRegistry.PART_AI_CORE.equals(partId)) return new ItemStack(AI_CORE_MODULE);
        if (VehicleRegistry.PART_GAUGE_SPEEDOMETER.equals(partId)) return new ItemStack(GAUGE_SPEEDOMETER);
        if (VehicleRegistry.PART_GAUGE_POWER.equals(partId)) return new ItemStack(GAUGE_BATTERY_FUEL);
        if (VehicleRegistry.PART_GAUGE_ATMOSPHERE.equals(partId)) return new ItemStack(GAUGE_ATMOSPHERE_O2);
        if (VehicleRegistry.PART_GAUGE_COMPASS.equals(partId)) return new ItemStack(GAUGE_COMPASS_NAV);
        if (VehicleRegistry.PART_GAUGE_HORIZON.equals(partId)) return new ItemStack(GAUGE_HORIZON_RADAR);
        return ItemStack.EMPTY;
    }

    private static Item registerGeneric(String id) {
        return ITEMS.register(id, new Item(new Item.Properties()));
    }

    private static Item registerLabUpgrade(String id, Rarity rarity, String targetLab, String slotRole, String effectSummary) {
        return ITEMS.register(id, new LabUpgradeItem(new Item.Properties().rarity(rarity), targetLab, slotRole, effectSummary));
    }

    private static PlatformUpgradeItem registerPlatformUpgrade(String id, PlatformUpgradeFamily family, PlatformUpgradeTier tier) {
        return ITEMS.register(id, new PlatformUpgradeItem(family, tier));
    }

    private static <T extends BlockItem> T registerBlockItem(String id, T item) {
        ITEMS.register(id, item);
        item.registerBlocks(Item.BY_BLOCK, item);
        return item;
    }

    public static void register() {
        DispenserBlock.registerBehavior(FUEL_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(CRUDE_OIL_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(SULFURIC_ACID_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_OXYGEN_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_HYDROGEN_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_METHANE_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(MONOPROPELLANT_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_XENON_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_N2O4_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_NITROGEN_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_HELIUM_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_ARGON_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));
        DispenserBlock.registerBehavior(LIQUID_KRYPTON_BUCKET, DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET));

        DispenserBlock.registerBehavior(MOON_VILLAGER_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_ZOMBIE_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_CREEPER_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_SKELETON_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_SPIDER_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_ENDERMAN_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_WITCH_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_PILLAGER_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_EVOKER_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(EVOLVED_VINDICATOR_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(GAZER_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(RUMBLER_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(COMET_CUBE_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(OLI_GRUB_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(GREY_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(ARCH_GREY_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
        DispenserBlock.registerBehavior(SLIMELING_SPAWN_EGG, DispenserBlock.DISPENSER_REGISTRY.get(Items.CREEPER_SPAWN_EGG));
    }
}
