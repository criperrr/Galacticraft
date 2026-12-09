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

package dev.galacticraft.mod.wear;

import dev.galacticraft.api.wear.MachineMaintenanceSpec;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.item.VehiclePartItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Central registry mapping Galacticraft 5 machine blocks to their physical replaceable internal
 * components ({@link MachineMaintenanceSpec}) for {@code NORMAL} (1 unified component, pre-installed)
 * and {@code HARDCORE} (N individual components, manually installed).
 * <p>
 * Explicitly excludes {@code WATER_PURIFIER} (which uses its native filter cartridge system) and
 * {@code AERO_REFURBISHMENT_BENCH} (so base repair can never softlock).
 */
public final class MachineMaintenanceRegistry {
    private static final Map<Block, MachineMaintenanceSpec> SPECS = new IdentityHashMap<>();
    private static final Set<Item> REGISTERED_PART_ITEMS = Collections.newSetFromMap(new IdentityHashMap<>());
    private static volatile boolean initialized = false;

    private MachineMaintenanceRegistry() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        synchronized (MachineMaintenanceRegistry.class) {
            if (initialized) {
                return;
            }
            registerDefaults();
            PartWearService.setExtraWearablePredicate(item ->
                    item instanceof VehiclePartItem
                            || item instanceof ModularRocketPartBlockItem
                            || (item instanceof dev.galacticraft.mod.content.item.EvaRcsTankItem rcs && !rcs.isInfinite())
                            || isRegisteredMachinePart(item)
            );
            initialized = true;
        }
    }

    private static void registerDefaults() {
        // 1. Solar Panels (3x3 individual wafers in HARDCORE, 1 unified module/panel in NORMAL)
        register(GCBlocks.BASIC_SOLAR_PANEL, new MachineMaintenanceSpec(
                "basic_solar_panel", 3, 3,
                GCItems.SINGLE_SOLAR_MODULE,
                Collections.nCopies(9, GCItems.BLUE_SOLAR_WAFER),
                0.012F
        ));
        register(GCBlocks.ADVANCED_SOLAR_PANEL, new MachineMaintenanceSpec(
                "advanced_solar_panel", 3, 3,
                GCItems.SOLAR_ARRAY_PANEL,
                Collections.nCopies(9, GCItems.SOLAR_ARRAY_WAFER),
                0.010F
        ));

        // 2. Oxygen Systems (1x OXYGEN_FAN in NORMAL; 2x OXYGEN_FAN + 1x OXYGEN_VENT in HARDCORE)
        MachineMaintenanceSpec oxygenSpec = new MachineMaintenanceSpec(
                "oxygen_systems", 3, 1,
                GCItems.OXYGEN_FAN,
                List.of(GCItems.OXYGEN_FAN, GCItems.OXYGEN_FAN, GCItems.OXYGEN_VENT),
                0.014F
        );
        register(GCBlocks.OXYGEN_SEALER, oxygenSpec);
        register(GCBlocks.OXYGEN_COLLECTOR, oxygenSpec);
        register(GCBlocks.OXYGEN_BUBBLE_DISTRIBUTOR, oxygenSpec);
        register(GCBlocks.OXYGEN_COMPRESSOR, oxygenSpec);
        register(GCBlocks.OXYGEN_DECOMPRESSOR, oxygenSpec);

        // 3. Furnaces & Thermal (1x AMBIENT_THERMAL_CONTROLLER in NORMAL; 2x THERMAL_HEATING_COIL + 1x AMBIENT_THERMAL_CONTROLLER in HARDCORE)
        MachineMaintenanceSpec thermalSpec = new MachineMaintenanceSpec(
                "thermal_furnaces", 3, 1,
                GCItems.AMBIENT_THERMAL_CONTROLLER,
                List.of(GCItems.THERMAL_HEATING_COIL, GCItems.THERMAL_HEATING_COIL, GCItems.AMBIENT_THERMAL_CONTROLLER),
                0.018F
        );
        register(GCBlocks.ELECTRIC_FURNACE, thermalSpec);
        register(GCBlocks.ELECTRIC_ARC_FURNACE, thermalSpec);
        register(GCBlocks.REGOLITH_THERMAL_DESORBER, thermalSpec);
        register(GCBlocks.VACUUM_METALLURGIC_INFUSER, thermalSpec);
        register(GCBlocks.COMPOSITE_AUTOCLAVE, thermalSpec);

        // 4. Chemistry, Refinery & Fluids (1x FLUID_MANIPULATOR in NORMAL; 2x FLUID_MANIPULATOR + 1x ATMOSPHERIC_VALVE in HARDCORE)
        MachineMaintenanceSpec fluidChemSpec = new MachineMaintenanceSpec(
                "chemistry_and_fluids", 3, 1,
                GCItems.FLUID_MANIPULATOR,
                List.of(GCItems.FLUID_MANIPULATOR, GCItems.FLUID_MANIPULATOR, GCItems.ATMOSPHERIC_VALVE),
                0.016F
        );
        register(GCBlocks.REFINERY, fluidChemSpec);
        register(GCBlocks.ELECTROLYTIC_SEPARATOR, fluidChemSpec);
        register(GCBlocks.SABATIER_CHEMICAL_REACTOR, fluidChemSpec);
        register(GCBlocks.ATMOSPHERIC_FRACTIONATOR, fluidChemSpec);
        register(GCBlocks.CHEMICAL_LEACHING_PLANT, fluidChemSpec);
        register(GCBlocks.ISOTOPIC_CENTRIFUGE, fluidChemSpec);
        register(GCBlocks.FUEL_LOADER, fluidChemSpec);
        register(GCBlocks.GAS_COMPRESSOR, fluidChemSpec);

        // 5. Compressors & Fabrication (1x BASIC_WAFER in NORMAL; 2x ACTUATOR_MODULE + 1x BASIC_WAFER in HARDCORE)
        MachineMaintenanceSpec fabricatorSpec = new MachineMaintenanceSpec(
                "compressors_and_fab", 3, 1,
                GCItems.BASIC_WAFER,
                List.of(GCItems.ACTUATOR_MODULE, GCItems.ACTUATOR_MODULE, GCItems.BASIC_WAFER),
                0.015F
        );
        register(GCBlocks.COMPRESSOR, fabricatorSpec);
        register(GCBlocks.ELECTRIC_COMPRESSOR, fabricatorSpec);
        register(GCBlocks.CIRCUIT_FABRICATOR, fabricatorSpec);
        register(GCBlocks.FOOD_CANNER, fabricatorSpec);

        // 6. Generators & Power (2x to 4x Coils / BEAM_CORE in HARDCORE)
        register(GCBlocks.COAL_GENERATOR, new MachineMaintenanceSpec(
                "coal_generator", 2, 1,
                GCItems.THERMAL_HEATING_COIL,
                List.of(GCItems.THERMAL_HEATING_COIL, GCItems.THERMAL_HEATING_COIL),
                0.018F
        ));
        register(GCBlocks.GEOTHERMAL_GENERATOR, new MachineMaintenanceSpec(
                "geothermal_generator", 3, 1,
                GCItems.THERMAL_HEATING_COIL,
                List.of(GCItems.THERMAL_HEATING_COIL, GCItems.THERMAL_HEATING_COIL, GCItems.ATMOSPHERIC_VALVE),
                0.015F
        ));
        register(GCBlocks.HELIUM3_FUSION_REACTOR, new MachineMaintenanceSpec(
                "helium3_fusion_reactor", 2, 2,
                GCItems.BEAM_CORE,
                List.of(GCItems.BEAM_CORE, GCItems.BEAM_CORE, GCItems.SUPERCONDUCTING_COIL, GCItems.SUPERCONDUCTING_COIL),
                0.012F
        ));
        // NOTE: GCBlocks.WATER_PURIFIER intentionally omitted (uses native filter cartridges).
        // NOTE: GCBlocks.AERO_REFURBISHMENT_BENCH intentionally omitted (prevents refurbishment softlock).
    }

    public static void register(@NotNull Block block, @NotNull MachineMaintenanceSpec spec) {
        SPECS.put(block, spec);
        REGISTERED_PART_ITEMS.add(spec.normalComponent());
        REGISTERED_PART_ITEMS.addAll(spec.hardcoreSlots());
    }

    public static @Nullable MachineMaintenanceSpec get(@Nullable Block block) {
        if (!initialized) {
            init();
        }
        return block != null ? SPECS.get(block) : null;
    }

    public static boolean isRegisteredMachinePart(@Nullable Item item) {
        if (!initialized) {
            init();
        }
        return item != null && REGISTERED_PART_ITEMS.contains(item);
    }

    public static @NotNull Map<Block, MachineMaintenanceSpec> allSpecs() {
        if (!initialized) {
            init();
        }
        return Collections.unmodifiableMap(SPECS);
    }
}
