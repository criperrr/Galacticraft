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

package dev.galacticraft.mod.gametest;

import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.part.modular.RocketLivery;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CargoLoaderBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CargoUnloaderBlockEntity;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.item.VehicleCrateItem;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.launch.UnmannedOrbitalDispatchManager;
import dev.galacticraft.mod.content.rocket.part.RocketParachuteProfile;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartSpec;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Headless Minecraft GameTests validating Fase 1 Interplanetary Cargo Logistics:
 * <ul>
 *   <li>{@link CargoLoaderBlockEntity} -> {@link HangarTerminalBlockEntity} static rocket cargo loading &amp; machine statuses</li>
 *   <li>{@link CargoUnloaderBlockEntity} extraction from docked modular rockets &amp; empty-rocket status</li>
 *   <li>Atomic T-0 cargo handoff to {@link ModularRocketFlightEntity} with strict rollback preservation on failed spawn</li>
 *   <li>Touchdown reconversion restoring cargo to destination {@link HangarTerminalBlockEntity} + subsequent unloading</li>
 * </ul>
 */
public class CargoLogisticsTestSuite implements GalacticraftGameTest {
    private static final String PLATFORM_ARENA = "galacticraft-test:platform_arena";

    private static ItemStack partStack(String modelId, RocketPartCategory fallback) {
        RocketPartSpec spec = RocketPartCatalog.getInstance().getPart(modelId);
        RocketPartConfig cfg = spec != null
                ? spec.toConfig(RocketLivery.WHITE)
                : RocketPartCatalog.getInstance().defaultConfigFor(fallback);
        return ModularRocketPartBlockItem.createConfiguredStack(cfg);
    }

    private static HangarTerminalBlockEntity createFormedTerminal(GameTestHelper helper, BlockPos termRel) {
        helper.setBlock(termRel, GCBlocks.HANGAR_TERMINAL.defaultBlockState()
                .setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        HangarTerminalBlockEntity terminal = helper.getBlockEntity(termRel);
        helper.assertTrue(terminal != null, "Expected HangarTerminalBlockEntity at " + termRel);
        terminal.setPlatformType(PlatformType.VERTICAL);
        terminal.setPlatformSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(terminal.assemblePlatform(true), "Expected formed 3x3 platform");
        return terminal;
    }

    private static void assembleSimple3x3Rocket(GameTestHelper helper, HangarTerminalBlockEntity terminal) {
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("cargo_bay_pressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(3, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected 3x3 rocket to assemble");
    }

    private static int countItem(Container container, Item item) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static long countBufferItem(CargoUnloaderBlockEntity unloader, Item item) {
        long total = 0L;
        for (int i = CargoUnloaderBlockEntity.BUFFER_START; i < CargoUnloaderBlockEntity.BUFFER_START + CargoUnloaderBlockEntity.BUFFER_COUNT; i++) {
            var slot = unloader.itemStorage().slot(i);
            if (!slot.isEmpty() && slot.getResource() == item) {
                total += slot.getAmount();
            }
        }
        return total;
    }

    @GameTest(template = PLATFORM_ARENA, batch = "cargoLogistics", timeoutTicks = 80)
    public void testCargoLoaderTransfersToFormedHangarTerminalAndRespectsStatuses(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        BlockPos loaderRel = termRel.east();

        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel);
        helper.setBlock(loaderRel, GCBlocks.CARGO_LOADER.defaultBlockState());
        CargoLoaderBlockEntity loader = helper.getBlockEntity(loaderRel);
        helper.assertTrue(loader != null, "Expected CargoLoaderBlockEntity at " + loaderRel);

        loader.energyStorage().setEnergy(10_000L);
        loader.itemStorage().slot(CargoLoaderBlockEntity.BUFFER_START).insert(Items.IRON_INGOT, 32L);

        // Step 1: No rocket assembled -> must report NO_ROCKET and transfer nothing
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(loader.getState().getStatus() == GCMachineStatuses.NO_ROCKET,
                    "Expected NO_ROCKET before assembly, got " + loader.getState().getStatus());
            helper.assertTrue(countItem(terminal.getRocketCargo(), Items.IRON_INGOT) == 0,
                    "Expected 0 iron ingots in terminal before rocket assembly");

            // Step 2: Assemble rocket -> loader should transfer all 32 iron ingots
            assembleSimple3x3Rocket(helper, terminal);
        });

        helper.runAfterDelay(25, () -> {
            int loaded = countItem(terminal.getRocketCargo(), Items.IRON_INGOT);
            helper.assertTrue(loaded == 32, "Expected 32 iron ingots loaded into rocket cargo, got " + loaded);
            helper.assertTrue(loader.itemStorage().slot(CargoLoaderBlockEntity.BUFFER_START).isEmpty(),
                    "Expected loader buffer slot to be empty after transfer");
            helper.assertTrue(loader.getState().getStatus() == GCMachineStatuses.NO_ITEMS,
                    "Expected NO_ITEMS after draining buffer, got " + loader.getState().getStatus());

            // Step 3: Fill all active cargo slots to max -> loader with gold must report ROCKET_IS_FULL
            int activeCapacity = terminal.getRocketCargoSlotCapacity();
            helper.assertTrue(activeCapacity == 9, "Expected single 3x3 cargo bay to provide exactly 9 slots (1 bar), got " + activeCapacity);
            for (int i = 0; i < activeCapacity; i++) {
                terminal.getRocketCargo().setItem(i, new ItemStack(Items.IRON_INGOT, 64));
            }
            loader.itemStorage().slot(CargoLoaderBlockEntity.BUFFER_START).insert(Items.GOLD_INGOT, 16L);
        });

        helper.runAfterDelay(40, () -> {
            helper.assertTrue(loader.getState().getStatus() == GCMachineStatuses.ROCKET_IS_FULL,
                    "Expected ROCKET_IS_FULL when rocket cargo is full, got " + loader.getState().getStatus());
            helper.assertTrue(loader.itemStorage().slot(CargoLoaderBlockEntity.BUFFER_START).getAmount() == 16L,
                    "Expected 16 gold ingots preserved in loader buffer");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "cargoLogistics", timeoutTicks = 80)
    public void testCargoUnloaderExtractsFromDockedRocketAndReportsEmpty(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        BlockPos unloaderRel = termRel.west();

        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel);
        assembleSimple3x3Rocket(helper, terminal);

        helper.setBlock(unloaderRel, GCBlocks.CARGO_UNLOADER.defaultBlockState());
        CargoUnloaderBlockEntity unloader = helper.getBlockEntity(unloaderRel);
        helper.assertTrue(unloader != null, "Expected CargoUnloaderBlockEntity at " + unloaderRel);
        unloader.energyStorage().setEnergy(10_000L);

        // Step 1: Rocket cargo empty -> must report ROCKET_EMPTY
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(unloader.getState().getStatus() == GCMachineStatuses.ROCKET_EMPTY,
                    "Expected ROCKET_EMPTY when rocket cargo is empty, got " + unloader.getState().getStatus());
            terminal.getRocketCargo().setItem(0, new ItemStack(Items.DIAMOND, 40));
        });

        // Step 2: Unloader should extract all 40 diamonds into its buffer
        helper.runAfterDelay(30, () -> {
            long unloaded = countBufferItem(unloader, Items.DIAMOND);
            helper.assertTrue(unloaded == 40L, "Expected 40 diamonds unloaded, got " + unloaded);
            helper.assertTrue(terminal.isRocketCargoEmpty(), "Expected terminal rocket cargo to be empty after unloading");
            helper.assertTrue(unloader.getState().getStatus() == GCMachineStatuses.ROCKET_EMPTY,
                    "Expected ROCKET_EMPTY after full unload, got " + unloader.getState().getStatus());
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "cargoLogistics", timeoutTicks = 80)
    public void testAtomicLiftoffCargoTransferAndRollbackPreservation(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel);
        assembleSimple3x3Rocket(helper, terminal);
        helper.assertTrue(terminal.creativeToggleFillRocket(), "Expected rocket fueled to 100%");

        terminal.getRocketCargo().setItem(0, new ItemStack(Items.EMERALD, 24));
        List<BlockPos> partSnapshot = new ArrayList<>(terminal.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = terminal.getAssemblyGraph();

        // 1. Failing entitySpawner -> strict rollback: null returned, blocks intact, cargo intact
        ModularRocketFlightEntity failed = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                terminal.getPadCenterPos(),
                terminal.getFacing(),
                terminal.getBlockPos(),
                graph,
                terminal.getRocketEnergy(),
                terminal.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                terminal.copyRocketCargoStacks(),
                entity -> false
        );
        helper.assertTrue(failed == null, "Expected null flight entity on rollback failure injection");
        helper.assertTrue(countItem(terminal.getRocketCargo(), Items.EMERALD) == 24,
                "Expected 24 emeralds preserved on terminal after rollback");
        for (BlockPos pos : partSnapshot) {
            helper.assertTrue(!helper.getLevel().getBlockState(pos).isAir(),
                    "Expected static part block preserved on rollback at " + pos);
        }

        // 2. Real conversion -> flight entity receives exact 24 emeralds
        ModularRocketFlightEntity launched = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                terminal.getPadCenterPos(),
                terminal.getFacing(),
                terminal.getBlockPos(),
                graph,
                terminal.getRocketEnergy(),
                terminal.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                terminal.copyRocketCargoStacks()
        );
        helper.assertTrue(launched != null && launched.isAlive(), "Expected live ModularRocketFlightEntity");
        helper.assertTrue(countItem(launched.getCargoInventory(), Items.EMERALD) == 24,
                "Expected 24 emeralds inside ModularRocketFlightEntity cargo inventory");

        launched.discard();
        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "cargoLogistics", timeoutTicks = 100)
    public void testTouchdownReconversionRestoresCargoAndUnloadsCleanly(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        BlockPos unloaderRel = termRel.east();

        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel);
        assembleSimple3x3Rocket(helper, terminal);
        helper.assertTrue(terminal.creativeToggleFillRocket(), "Expected rocket fueled to 100%");

        terminal.getRocketCargo().setItem(0, new ItemStack(Items.GOLD_INGOT, 48));
        List<BlockPos> partSnapshot = new ArrayList<>(terminal.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = terminal.getAssemblyGraph();

        ModularRocketFlightEntity flight = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                terminal.getPadCenterPos(),
                terminal.getFacing(),
                terminal.getBlockPos(),
                graph,
                terminal.getRocketEnergy(),
                terminal.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                terminal.copyRocketCargoStacks()
        );
        helper.assertTrue(flight != null, "Expected flight entity created");
        terminal.getRocketCargo().clearContent();

        // Reconvert flight entity back onto the formed pad
        boolean landed = RocketStateConverter.convertToStaticBlocks(helper.getLevel(), terminal.getPadCenterPos().above(), flight);
        helper.assertTrue(landed, "Expected convertToStaticBlocks to succeed on formed pad");
        helper.assertTrue(!flight.isAlive(), "Expected flight entity discarded after reconversion");
        helper.assertTrue(countItem(terminal.getRocketCargo(), Items.GOLD_INGOT) == 48,
                "Expected 48 gold ingots restored to destination terminal cargo after touchdown");

        // Place energized CargoUnloader adjacent to terminal and verify full extraction
        helper.setBlock(unloaderRel, GCBlocks.CARGO_UNLOADER.defaultBlockState());
        CargoUnloaderBlockEntity unloader = helper.getBlockEntity(unloaderRel);
        helper.assertTrue(unloader != null, "Expected CargoUnloaderBlockEntity");
        unloader.energyStorage().setEnergy(10_000L);

        helper.runAfterDelay(30, () -> {
            long unloaded = countBufferItem(unloader, Items.GOLD_INGOT);
            helper.assertTrue(unloaded == 48L, "Expected 48 gold ingots unloaded after touchdown, got " + unloaded);
            helper.assertTrue(terminal.isRocketCargoEmpty(), "Expected terminal cargo empty after unloading");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "cargoLogistics", timeoutTicks = 80)
    public void testSpatialVehicleCrateFootprintUnmannedAvionicsAndSolidRocket(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel);

        // 1. Unmanned rocket WITHOUT cargo bay must have 0 cargo slots (cannot accept items)
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("avionics_ring_saturn_iu_3x3_1b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected unmanned avionics rocket to assemble");
        helper.assertTrue(terminal.getAssemblyGraph().crewSeats().isEmpty(),
                "Avionics Ring rocket must have 0 crew seats, got " + terminal.getAssemblyGraph().crewSeats().size());
        helper.assertTrue(terminal.getRocketCargoRows() == 0 && terminal.getRocketCargoSlotCapacity() == 0,
                "Unmanned rocket without cargo bays must have 0 cargo slots, got " + terminal.getRocketCargoSlotCapacity());
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = terminal.getRocketCargoStorage().insert(ItemVariant.of(Items.IRON_INGOT), 4L, tx);
            tx.commit();
            helper.assertTrue(inserted == 0L, "Expected 0 items inserted when rocket has 0 cargo bays, got " + inserted);
        }

        // 2. Rebuild WITH 3x (3x3) cargo bays -> 27 slots (3 bars, strictly 9 slots per 3x3 module regardless of height)
        terminal.tearDownAssembledRocket(helper.getLevel(), terminal.getPadCenterPos().above(), null, false);
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("cargo_bay_pressurized_3x3_2b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(3, partStack("cargo_bay_pressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(4, partStack("cargo_bay_unpressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(5, partStack("avionics_ring_saturn_iu_3x3_1b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected unmanned cargo rocket to assemble");
        helper.assertTrue(terminal.getRocketCargoSlotCapacity() == 27 && terminal.getRocketCargoRows() == 3,
                "Expected 27 slots (3 bars) from 3x 3x3 cargo bays, got " + terminal.getRocketCargoSlotCapacity());

        // Spatial 3x2 Vehicle Crate (Bush Plane) must occupy 6 cells; max 3 crates fit in a 27-slot (9x3) grid
        ItemStack bushPlaneCrate = VehicleCrateItem.createCrate(VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_LIGHT_AIRPLANE));
        ItemVariant crateVariant = ItemVariant.of(bushPlaneCrate);
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = terminal.getRocketCargoStorage().insert(crateVariant, 5L, tx);
            tx.commit();
            helper.assertTrue(inserted == 3L, "Expected exactly 3x (3x2) vehicle crates to fit in 27-slot grid, got " + inserted);
        }
        helper.assertTrue(SpatialRocketCargoHelper.countOccupiedCells(terminal.getRocketCargo(), terminal.getRocketCargoSlotCapacity()) == 18,
                "Expected 18 occupied cells for 3x (3x2) crates, got " + SpatialRocketCargoHelper.countOccupiedCells(terminal.getRocketCargo(), terminal.getRocketCargoSlotCapacity()));

        // Inserting 1x1 iron must land in row 2 (cells 18..26), never overlapping cells 0..17
        try (Transaction tx = Transaction.openOuter()) {
            long insertedIron = terminal.getRocketCargoStorage().insert(ItemVariant.of(Items.IRON_INGOT), 10L, tx);
            tx.commit();
            helper.assertTrue(insertedIron == 10L, "Expected 10 iron ingots inserted into remaining row");
        }
        helper.assertTrue(SpatialRocketCargoHelper.countOccupiedCells(terminal.getRocketCargo(), terminal.getRocketCargoSlotCapacity()) == 19,
                "Expected 19 occupied cells after adding 1x1 iron stack");

        // Convert to flight entity -> must be solid (canBeCollidedWith == true) and refuse passengers (0 seats)
        List<BlockPos> parts = new ArrayList<>(terminal.getAssembledRocketPartPositions());
        ModularRocketFlightEntity flight = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                terminal.getPadCenterPos(),
                terminal.getFacing(),
                terminal.getBlockPos(),
                terminal.getAssemblyGraph(),
                terminal.getRocketEnergy(),
                terminal.getRocketOxygenDroplets(),
                parts,
                List.of(),
                terminal.copyRocketCargoStacks()
        );
        helper.assertTrue(flight != null && flight.isAlive(), "Expected live unmanned ModularRocketFlightEntity");
        helper.assertTrue(flight.isUnmanned(), "Avionics Ring rocket must report isUnmanned() == true");
        helper.assertTrue(flight.getPassengers().isEmpty(), "Unmanned rocket must launch with 0 passengers");
        flight.setFlightPhase(ModularRocketFlightEntity.FlightPhase.LANDED);

        // After ticking once, per-part solid child hitboxes must spawn (fixing 16-block section boundaries)
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(flight.hasSolidChildHitboxes(),
                    "Expected per-part solid child hitboxes active on ModularRocketFlightEntity");
            var operator = helper.makeMockServerPlayerInLevel();
            flight.setRemoteOperator(operator.getUUID());
            helper.assertTrue(flight.isRemoteOperator(operator), "Expected operator linked to unmanned rocket");
            flight.discard();
            helper.assertTrue(!flight.hasSolidChildHitboxes(), "Expected child hitboxes cleaned up on discard");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "cargoLogistics", timeoutTicks = 80)
    public void testExactPerModuleSlotsStationaryOrbitAndCommandParachutes(GameTestHelper helper) {
        // 1. Verify exact per-module diameter slot table: 1x1=5, 3x3=9, 5x5=12, 7x7=15, 9x9=18, 11x11=27
        helper.assertTrue(SpatialRocketCargoHelper.slotsForCargoBayDiameter(1) == 5, "1x1 cargo bay must be 5 slots");
        helper.assertTrue(SpatialRocketCargoHelper.slotsForCargoBayDiameter(3) == 9, "3x3 cargo bay must be 9 slots (1 bar)");
        helper.assertTrue(SpatialRocketCargoHelper.slotsForCargoBayDiameter(5) == 12, "5x5 cargo bay must be 12 slots (1 bar + 3)");
        helper.assertTrue(SpatialRocketCargoHelper.slotsForCargoBayDiameter(7) == 15, "7x7 cargo bay must be 15 slots (1 bar + 6)");
        helper.assertTrue(SpatialRocketCargoHelper.slotsForCargoBayDiameter(9) == 18, "9x9 cargo bay must be 18 slots (2 bars)");
        helper.assertTrue(SpatialRocketCargoHelper.slotsForCargoBayDiameter(11) == 27, "11x11 cargo bay must be 27 slots (3 bars)");

        // Partial-row spatial check: 5x5 (12 slots) allows 3x2 crate at col 0 (0..2, 9..11), rejects col 1 (12 >= 12)
        SimpleContainer partialCargo = new SimpleContainer(SpatialRocketCargoHelper.MAX_SLOTS);
        ItemStack bushCrate = VehicleCrateItem.createCrate(VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_LIGHT_AIRPLANE));
        helper.assertTrue(SpatialRocketCargoHelper.canPlaceAt(partialCargo, 0, bushCrate, -1, 12),
                "Expected 3x2 vehicle crate to fit at anchor 0 in 12-slot (5x5) cargo bay");
        helper.assertTrue(!SpatialRocketCargoHelper.canPlaceAt(partialCargo, 1, bushCrate, -1, 12),
                "Expected 3x2 vehicle crate rejected at anchor 1 in 12-slot (5x5) cargo bay (overflows slot 12)");

        // 2. Verify command-module-specific parachute profile resolution across sizes & types
        RocketPartCatalog catalog = RocketPartCatalog.getInstance();
        helper.assertTrue(resolveProfileForModel(catalog, "capsule_vostok_1x1_1b").profile() == RocketParachuteProfile.VOSTOK_CONICAL,
                "Expected VOSTOK_CONICAL for 1x1 Vostok");
        helper.assertTrue(resolveProfileForModel(catalog, "probe_sputnik_cubesat_1x1_1b").profile() == RocketParachuteProfile.PROBE_DISK_GAP_BAND,
                "Expected PROBE_DISK_GAP_BAND for 1x1 Probe");
        helper.assertTrue(resolveProfileForModel(catalog, "probe_surveyor_bus_3x3_1b").canopyRadius()
                > resolveProfileForModel(catalog, "probe_sputnik_cubesat_1x1_1b").canopyRadius(),
                "Expected 3x3 Probe DGB parachute to be larger than 1x1 Probe");
        helper.assertTrue(resolveProfileForModel(catalog, "capsule_gemini_3x3_2b").profile() == RocketParachuteProfile.GEMINI_RINGSAIL_DROGUE,
                "Expected GEMINI_RINGSAIL_DROGUE for 3x3 Gemini");
        helper.assertTrue(resolveProfileForModel(catalog, "capsule_orion_5x5_3b").profile() == RocketParachuteProfile.ORION_TRIPLE_CLUSTER,
                "Expected ORION_TRIPLE_CLUSTER for 5x5 Orion");
        var avionics3 = resolveProfileForModel(catalog, "avionics_ring_saturn_iu_3x3_1b");
        var avionics9 = resolveProfileForModel(catalog, "avionics_ring_saturn_iu_9x9_1b");
        helper.assertTrue(avionics3.profile() == RocketParachuteProfile.AVIONICS_CIRCULAR_CLUSTER && avionics3.effectiveCanopies() == 1,
                "Expected single circular canopy for 3x3 Avionics Ring");
        helper.assertTrue(avionics9.profile() == RocketParachuteProfile.AVIONICS_CIRCULAR_CLUSTER && avionics9.effectiveCanopies() == 4,
                "Expected quad circular canopy cluster for 9x9 Avionics Ring");
        helper.assertTrue(resolveProfileForModel(catalog, "cockpit_stargarrison_7x7_2b").profile() == RocketParachuteProfile.STARGARRISON_QUAD_HEAVY,
                "Expected STARGARRISON_QUAD_HEAVY for 7x7 Stargarrison");
        helper.assertTrue(resolveProfileForModel(catalog, "cockpit_stargarrison_11x11_4b").profile() == RocketParachuteProfile.STARGARRISON_HEPTA_COLOSSAL,
                "Expected STARGARRISON_HEPTA_COLOSSAL for 11x11 Stargarrison");

        // 3. Verify stationary orbital hold: closing screen (ESC / Optional.empty()) keeps rocket in orbit!
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel);
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("cargo_bay_pressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(3, partStack("avionics_ring_saturn_iu_3x3_1b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected unmanned rocket assembled for orbital hold test");
        helper.assertTrue(RocketParachuteProfile.resolve(terminal.getAssemblyGraph()).profile() == RocketParachuteProfile.AVIONICS_CIRCULAR_CLUSTER,
                "Expected assembled Avionics Ring graph to resolve to AVIONICS_CIRCULAR_CLUSTER circular parachute");
        terminal.getRocketCargo().setItem(0, new ItemStack(Items.DIAMOND, 12));

        List<BlockPos> parts = new ArrayList<>(terminal.getAssembledRocketPartPositions());
        ModularRocketFlightEntity flight = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                terminal.getPadCenterPos(),
                terminal.getFacing(),
                terminal.getBlockPos(),
                terminal.getAssemblyGraph(),
                terminal.getRocketEnergy(),
                terminal.getRocketOxygenDroplets(),
                parts,
                List.of(),
                terminal.copyRocketCargoStacks()
        );
        helper.assertTrue(flight != null && flight.isAlive(), "Expected live unmanned flight entity");

        var operator = helper.makeMockServerPlayerInLevel();
        // Verify steering & throttle are locked out when parachutes are deployed
        flight.prepareAutonomousSafeDescent();
        flight.applyPilotControl(operator, 1.0F, 1.0F, 1.0F, false, false, false, true, false);
        helper.assertTrue(flight.getThrottle() == 0.0F,
                "Expected throttle locked to 0 when parachutes are deployed, got " + flight.getThrottle());

        int orbitId = UnmannedOrbitalDispatchManager.holdInOrbit(helper.getLevel(), operator, flight);
        helper.assertTrue(orbitId < 0, "Expected negative synthetic orbitId, got " + orbitId);
        helper.assertTrue(!flight.isAlive(), "Expected flight entity discarded once parked in orbit");
        helper.assertTrue(UnmannedOrbitalDispatchManager.hasOrbitingRocket(helper.getLevel().getServer(), orbitId),
                "Expected rocket registered in stationary orbit");

        // Pressing ESC (Optional.empty()) MUST NOT descend — rocket stays parked in orbit!
        boolean escHandled = UnmannedOrbitalDispatchManager.dispatch(helper.getLevel().getServer(), operator, Optional.empty());
        helper.assertTrue(escHandled, "Expected ESC close handled cleanly");
        helper.assertTrue(UnmannedOrbitalDispatchManager.hasOrbitingRocket(helper.getLevel().getServer(), orbitId),
                "Expected unmanned rocket to REMAIN in orbit after ESC without auto-descending");
        boolean listedInOrbit = UnmannedOrbitalDispatchManager.listOrbitingEntries(helper.getLevel()).stream()
                .anyMatch(e -> e.entityId() == orbitId && e.phaseOrdinal() == UnmannedOrbitalDispatchManager.ORBIT_PHASE_ORDINAL);
        helper.assertTrue(listedInOrbit, "Expected orbiting rocket listed for Hangar Terminal Remoto tab with ORBIT phase");

        // Clean up test entry by dispatching to overworld and discarding the spawned entity
        UnmannedOrbitalDispatchManager.openOrbitalDispatchFor(operator, orbitId);
        boolean dispatched = UnmannedOrbitalDispatchManager.dispatch(
                helper.getLevel().getServer(),
                operator,
                Optional.of(dev.galacticraft.mod.Constant.id("earth"))
        );
        helper.assertTrue(dispatched, "Expected orbiting rocket dispatched cleanly on explicit command");
        helper.assertTrue(!UnmannedOrbitalDispatchManager.hasOrbitingRocket(helper.getLevel().getServer(), orbitId),
                "Expected orbiting rocket removed from orbit after explicit dispatch");
        for (var entity : helper.getLevel().getAllEntities()) {
            if (entity instanceof ModularRocketFlightEntity r && r.isUnmanned()) {
                r.discard();
            }
        }
        helper.succeed();
    }

    private static RocketParachuteProfile.ResolvedParachute resolveProfileForModel(RocketPartCatalog catalog, String modelId) {
        RocketPartSpec spec = catalog.getPart(modelId);
        RocketPartConfig cfg = spec != null ? spec.toConfig(RocketLivery.WHITE) : catalog.defaultConfigFor(RocketPartCategory.COMMAND);
        return RocketParachuteProfile.resolveForCommandConfig(cfg);
    }
}
