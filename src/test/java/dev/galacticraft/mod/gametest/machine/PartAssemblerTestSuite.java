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

package dev.galacticraft.mod.gametest.machine;

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.rocket.part.data.PartDamageState;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.modular.RocketLivery;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.machinelib.api.gametest.MachineGameTest;
import dev.galacticraft.machinelib.api.gametest.annotation.MachineTest;
import dev.galacticraft.machinelib.api.gametest.annotation.TestSuite;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.RocketWorkbenchBlockEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.rocket.part.RocketPartCostCalculator;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;

@TestSuite("part_assembler")
public final class PartAssemblerTestSuite extends MachineGameTest<RocketWorkbenchBlockEntity> {
    public PartAssemblerTestSuite() {
        super(GCBlocks.ROCKET_WORKBENCH);
    }

    private static int populateVostokCapsuleInputs(RocketWorkbenchBlockEntity machine) {
        machine.itemStorage().slot(RocketWorkbenchBlockEntity.SCHEMATIC_SLOT).set(GCItems.PART_SCHEMATIC_COMMAND, 1);
        machine.setModularSelection("capsule_vostok", 1, 1, 1, RocketLivery.WHITE);
        RocketPartConfig cfg = machine.getResolvedModularConfig();
        RocketPartCostCalculator.CostProfile cost = RocketPartCostCalculator.calculate(cfg);
        int mult = cost.slotItemMultiplier();
        machine.itemStorage().slot(RocketWorkbenchBlockEntity.INPUT_GRID_START + 1).set(GCItems.PARACHUTE, 2 * mult);
        machine.itemStorage().slot(RocketWorkbenchBlockEntity.INPUT_GRID_START + 3).set(GCItems.COMPRESSED_ALUMINUM, 2 * mult);
        machine.itemStorage().slot(RocketWorkbenchBlockEntity.INPUT_GRID_START + 4).set(GCBlocks.VACUUM_GLASS.asItem(), mult);
        machine.itemStorage().slot(RocketWorkbenchBlockEntity.INPUT_GRID_START + 5).set(GCItems.COMPRESSED_ALUMINUM, 2 * mult);
        machine.itemStorage().slot(RocketWorkbenchBlockEntity.INPUT_GRID_START + 7).set(GCItems.BASIC_WAFER, mult);
        return cost.assemblyTimeTicks();
    }

    @MachineTest(workTime = 10)
    public Runnable noEnergyPreventsProgress(RocketWorkbenchBlockEntity machine) {
        Assertions.assertEquals(60_000L, machine.energyStorage().getCapacity(), "Expected 60,000 GJ energy capacity");
        machine.energyStorage().setEnergy(0L);
        populateVostokCapsuleInputs(machine);

        return () -> {
            Assertions.assertEquals(MachineStatuses.NOT_ENOUGH_ENERGY, machine.getState().getStatus(), "Expected NOT_ENOUGH_ENERGY status when energy is 0");
            Assertions.assertEquals(0, machine.getModularProgress(), "Machine must not progress without energy");
            Assertions.assertTrue(machine.itemStorage().slot(RocketWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty(), "Output slot must remain empty without energy");
            Assertions.assertTrue(machine.itemStorage().slot(RocketWorkbenchBlockEntity.BYPRODUCT_SLOT).isEmpty(), "Byproduct slot must remain empty without energy");
        };
    }

    @MachineTest(workTime = 10)
    public Runnable energySuppliedAdvancesProgressAndConsumesRate(RocketWorkbenchBlockEntity machine) {
        machine.energyStorage().setEnergy(RocketWorkbenchBlockEntity.ENERGY_CAPACITY);
        populateVostokCapsuleInputs(machine);

        return () -> {
            Assertions.assertEquals(GCMachineStatuses.FABRICATING, machine.getState().getStatus(), "Expected FABRICATING status while powered and crafting");
            Assertions.assertEquals(10, machine.getModularProgress(), "Expected modular progress to advance by 10 after 10 ticks");
            long expectedEnergy = RocketWorkbenchBlockEntity.ENERGY_CAPACITY - (10L * RocketWorkbenchBlockEntity.ENERGY_CONSUMPTION_RATE);
            Assertions.assertEquals(expectedEnergy, machine.energyStorage().getAmount(), "Expected 120 GJ/t consumption over 10 ticks");
        };
    }

    @MachineTest(workTime = 240)
    public Runnable craftModularCommandCapsulePreservesSchematicAndComponents(RocketWorkbenchBlockEntity machine) {
        machine.energyStorage().setEnergy(RocketWorkbenchBlockEntity.ENERGY_CAPACITY);
        int ticks = populateVostokCapsuleInputs(machine);
        Assertions.assertTrue(ticks <= 240, "Expected 1x1 Vostok capsule assembly time <= 240 ticks, got " + ticks);

        return () -> {
            ItemResourceSlot schematicSlot = machine.itemStorage().slot(RocketWorkbenchBlockEntity.SCHEMATIC_SLOT);
            Assertions.assertFalse(schematicSlot.isEmpty(), "Schematic in Slot 1 must not be consumed");
            Assertions.assertEquals(GCItems.PART_SCHEMATIC_COMMAND, schematicSlot.getResource(), "Schematic item in Slot 1 must remain intact");
            Assertions.assertEquals(1L, schematicSlot.getAmount(), "Schematic count in Slot 1 must remain 1");

            ItemStack outputStack = machine.itemStorage().getItem(RocketWorkbenchBlockEntity.OUTPUT_SLOT);
            Assertions.assertFalse(outputStack.isEmpty(), "Slot 11 must contain the crafted modular command capsule");
            Assertions.assertEquals(GCItems.ROCKET_PART_COMMAND, outputStack.getItem(), "Slot 11 item must be ROCKET_PART_COMMAND");
            Assertions.assertNotNull(outputStack.get(GCDataComponents.ROCKET_PART_CONFIG), "Crafted part must carry ROCKET_PART_CONFIG");
            Assertions.assertNotNull(outputStack.get(GCDataComponents.ROCKET_PART_STATS), "Crafted part must carry ROCKET_PART_STATS");

            PartIntegrity integrity = outputStack.get(GCDataComponents.PART_INTEGRITY);
            Assertions.assertNotNull(integrity, "Crafted part must carry PART_INTEGRITY");
            Assertions.assertTrue(integrity.isPristine(), "Crafted part integrity must report isPristine()");
            Assertions.assertEquals(PartDamageState.NOMINAL, integrity.damageState(), "Crafted part damage state must be NOMINAL");
        };
    }

    @MachineTest(workTime = 1)
    public Runnable sidedEnergyLookupExposesAllFacesByDefaultForWireConnection(RocketWorkbenchBlockEntity machine) {
        return () -> {
            for (Direction direction : Direction.values()) {
                EnergyStorage storage = EnergyStorage.SIDED.find(machine.getLevel(), machine.getBlockPos(), direction);
                Assertions.assertNotNull(storage, "EnergyStorage.SIDED must be exposed on " + direction + " by default so Aluminum Wire connects immediately");
                Assertions.assertTrue(storage.supportsInsertion(), "EnergyStorage on " + direction + " must support energy insertion");
            }
        };
    }

    @Override
    @GameTestGenerator
    public @NotNull List<TestFunction> registerTests() {
        List<TestFunction> tests = super.registerTests();
        tests.add(this.createChargeFromEnergyItemTest(RocketWorkbenchBlockEntity.CHARGE_SLOT, GCItems.INFINITE_BATTERY));
        return tests;
    }
}
