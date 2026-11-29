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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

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
        terminal.getRocketSlots().setItem(2, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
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
            helper.assertTrue(activeCapacity == 9, "Expected crewed rocket without cargo bays to have 9 locker slots, got " + activeCapacity);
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

        // 2. Rebuild WITH 3x3_2b + 3x3_1b cargo bays -> 3 rows (27 slots)
        terminal.tearDownAssembledRocket(helper.getLevel(), terminal.getPadCenterPos().above(), null, false);
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("cargo_bay_pressurized_3x3_2b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(3, partStack("cargo_bay_pressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(4, partStack("avionics_ring_saturn_iu_3x3_1b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected unmanned cargo rocket to assemble");
        helper.assertTrue(terminal.getRocketCargoRows() == 3 && terminal.getRocketCargoSlotCapacity() == 27,
                "Expected 3 rows (27 slots) from 2b+1b cargo bays, got " + terminal.getRocketCargoSlotCapacity());

        // Spatial 3x2 Vehicle Crate (Bush Plane) must occupy 6 cells; max 3 crates fit in a 9x3 grid
        ItemStack bushPlaneCrate = VehicleCrateItem.createCrate(VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_LIGHT_AIRPLANE));
        ItemVariant crateVariant = ItemVariant.of(bushPlaneCrate);
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = terminal.getRocketCargoStorage().insert(crateVariant, 5L, tx);
            tx.commit();
            helper.assertTrue(inserted == 3L, "Expected exactly 3x (3x2) vehicle crates to fit in 9x3 grid, got " + inserted);
        }
        helper.assertTrue(SpatialRocketCargoHelper.countOccupiedCells(terminal.getRocketCargo(), terminal.getRocketCargoRows()) == 18,
                "Expected 18 occupied cells for 3x (3x2) crates, got " + SpatialRocketCargoHelper.countOccupiedCells(terminal.getRocketCargo(), terminal.getRocketCargoRows()));

        // Inserting 1x1 iron must land in row 2 (cells 18..26), never overlapping cells 0..17
        try (Transaction tx = Transaction.openOuter()) {
            long insertedIron = terminal.getRocketCargoStorage().insert(ItemVariant.of(Items.IRON_INGOT), 10L, tx);
            tx.commit();
            helper.assertTrue(insertedIron == 10L, "Expected 10 iron ingots inserted into remaining row");
        }
        helper.assertTrue(SpatialRocketCargoHelper.countOccupiedCells(terminal.getRocketCargo(), terminal.getRocketCargoRows()) == 19,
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
}
