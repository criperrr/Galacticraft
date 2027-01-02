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

import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.api.wire.Wire;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.EnergyStorageModuleBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialRollingPressBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock;
import dev.galacticraft.mod.content.block.machine.IndustrialRollingPressBlock;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.network.c2s.ArcFurnaceControlPayload;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import team.reborn.energy.api.EnergyStorage;

/**
 * Headless Minecraft GameTests verifying Phase 1B IE Multiblock formation, difficulty-aware I/O ports,
 * 4-stage mechanical assembly gating, Transfer API routing, pilot alloy formulation smelting,
 * and lossless disassembly.
 */
public final class IndustrialMultiblockGameTestSuite implements FabricGameTest {
    private static void placeArcFurnaceStructure(
            ServerLevel level,
            BlockPos masterPos,
            Direction facing,
            boolean useDedicatedPorts
    ) {
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        GCModDifficulty portMode = useDedicatedPorts ? GCModDifficulty.HARDCORE : GCModDifficulty.NORMAL;
        for (IndustrialMultiblockBlueprint.CellRequirement cell : bp.cells()) {
            BlockPos wp = bp.toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
            Block block = cell.displayBlock(bp.category(), portMode);
            BlockState state = block.defaultBlockState();
            if (state.hasProperty(IndustrialCoreBlock.FACING)) {
                state = state.setValue(IndustrialCoreBlock.FACING, facing);
            }
            level.setBlock(wp, state, Block.UPDATE_ALL);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
    public void formsArcFurnaceAssemblyAndRoutesProxyIo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos masterPos = helper.absolutePos(new BlockPos(3, 2, 3));
        placeArcFurnaceStructure(level, masterPos, Direction.NORTH, false);

        boolean formed = IndustrialMultiblockRegistry.tryForm(level, masterPos, null);
        helper.assertTrue(formed, "Arc Furnace 3x2x2 must form with Universal I/O Ports in NORMAL");
        helper.assertTrue(level.getBlockState(masterPos).is(GCBlocks.INDUSTRIAL_ARC_FURNACE), "Master block must become INDUSTRIAL_ARC_FURNACE");
        helper.assertTrue(level.getBlockState(masterPos).getValue(IndustrialArcFurnaceBlock.ASSEMBLING), "Survival assembly must start in ASSEMBLING=true");

        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        BlockPos port1Energy = bp.toWorldPos(masterPos, Direction.NORTH, 0, 0, 1);
        BlockPos port2Input = bp.toWorldPos(masterPos, Direction.NORTH, 2, 0, 0);
        BlockPos nonPortChassis = bp.toWorldPos(masterPos, Direction.NORTH, 0, 1, 0);

        helper.assertTrue(level.getBlockState(port1Energy).is(GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY), "Port #1 must be linked proxy");
        helper.assertTrue(masterPos.equals(MultiblockLinkManager.getMasterPos(level, port1Energy)), "Proxy must link to masterPos");
        helper.assertTrue(EnergyStorage.SIDED.find(level, port1Energy, Direction.SOUTH) == null, "Energy I/O must stay blocked during ASSEMBLING=true");

        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 4, () -> {
            helper.assertFalse(level.getBlockState(masterPos).getValue(IndustrialArcFurnaceBlock.ASSEMBLING), "Assembly must finish after 80 ticks");
            EnergyStorage energy = EnergyStorage.SIDED.find(level, port1Energy, Direction.SOUTH);
            Storage<ItemVariant> itemsIn = ItemStorage.SIDED.find(level, port2Input, Direction.EAST);
            EnergyStorage wrongCellEnergy = EnergyStorage.SIDED.find(level, nonPortChassis, Direction.UP);
            helper.assertTrue(energy != null, "Port #1 must expose EnergyStorage once assembled");
            helper.assertTrue(itemsIn != null, "Port #2 must expose ItemStorage once assembled");
            helper.assertTrue(wrongCellEnergy == null, "Non-port chassis proxy must never expose EnergyStorage");

            // Runtime configurable I/O port test: reassign Port #1 from ENERGY_IN -> ITEM_IN -> DISABLED
            IndustrialArcFurnaceBlockEntity be = (IndustrialArcFurnaceBlockEntity) level.getBlockEntity(masterPos);
            helper.assertTrue(be != null, "Master BE must exist");
            be.setPortMode(1, MultiblockPortMode.ITEM_IN);
            helper.assertTrue(EnergyStorage.SIDED.find(level, port1Energy, Direction.SOUTH) == null,
                    "Port #1 must stop exposing EnergyStorage once switched to ITEM_IN");
            helper.assertTrue(ItemStorage.SIDED.find(level, port1Energy, Direction.SOUTH) != null,
                    "Port #1 must expose ItemStorage once switched to ITEM_IN");
            be.setPortMode(1, MultiblockPortMode.DISABLED);
            helper.assertTrue(ItemStorage.SIDED.find(level, port1Energy, Direction.SOUTH) == null,
                    "Port #1 must expose no storage when DISABLED");
            be.setPortMode(1, MultiblockPortMode.ENERGY_IN);
            helper.assertTrue(EnergyStorage.SIDED.find(level, port1Energy, Direction.SOUTH) != null,
                    "Port #1 must expose EnergyStorage again when switched back to ENERGY_IN");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void hardcoreRequiresDedicatedPortsAndPreservesExistingFormed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GCModDifficulty prevDifficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        try {
            DifficultyProfileSavedData.get(level).setDifficulty(GCModDifficulty.HARDCORE);
            BlockPos masterPos = helper.absolutePos(new BlockPos(3, 2, 3));

            // Universal ports must be rejected in HARDCORE
            placeArcFurnaceStructure(level, masterPos, Direction.NORTH, false);
            helper.assertFalse(IndustrialMultiblockRegistry.tryForm(level, masterPos, null),
                    "Universal I/O Ports must be rejected when forming in HARDCORE");

            // Dedicated ports must form cleanly in HARDCORE
            placeArcFurnaceStructure(level, masterPos, Direction.NORTH, true);
            helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null),
                    "Dedicated Energy/Item I/O Ports must form in HARDCORE");

            // Switching difficulty back and forth must never break an already-formed structure
            DifficultyProfileSavedData.get(level).setDifficulty(GCModDifficulty.NORMAL);
            DifficultyProfileSavedData.get(level).setDifficulty(GCModDifficulty.HARDCORE);
            helper.assertTrue(level.getBlockState(masterPos).is(GCBlocks.INDUSTRIAL_ARC_FURNACE),
                    "Existing formed multiblock must never break when switching difficulty");
            helper.succeed();
        } finally {
            DifficultyProfileSavedData.get(level).setDifficulty(prevDifficulty);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void smeltsAlloyFormulationAndDisassemblesLosslessly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Run in NORMAL (160 ticks smelt) so shared server difficulty never drops to EASY for parallel GameTests
        BlockPos masterPos = helper.absolutePos(new BlockPos(3, 2, 3));
        placeArcFurnaceStructure(level, masterPos, Direction.NORTH, false);

        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null), "Must form in NORMAL");

        // Fast-forward assembly on BE for smelting + disassembly contract test
        IndustrialArcFurnaceBlockEntity be = (IndustrialArcFurnaceBlockEntity) level.getBlockEntity(masterPos);
        helper.assertTrue(be != null, "Master BE must exist");

        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 2, () -> {
            BlockPos port1Energy = bp.toWorldPos(masterPos, Direction.NORTH, 0, 0, 1);
            EnergyStorage energy = EnergyStorage.SIDED.find(level, port1Energy, Direction.SOUTH);
            helper.assertTrue(energy != null, "Port #1 EnergyStorage must be available");
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = energy.insert(2_400L, tx);
                helper.assertTrue(inserted == 2_400L, "Must accept external energy rate via Port #1");
                tx.commit();
            }
            be.energyStorage().setEnergy(25_000L);

            // Anti-duplication regression: Titanium + Dirt + Stick must be rejected
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).insert(GCItems.TITANIUM_INGOT, net.minecraft.core.component.DataComponentPatch.EMPTY, 1L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_B_SLOT).insert(Items.DIRT, net.minecraft.core.component.DataComponentPatch.EMPTY, 1L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).insert(Items.STICK, net.minecraft.core.component.DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
            helper.assertTrue(be.resolveAlloyMatch() == null, "Unrelated items in BASE_B/DOPANT must never match or duplicate rare metals");
            be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).extract(1L);
            be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_B_SLOT).extract(1L);
            be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).extract(1L);

            // Load 7 Iron Ingots (split 4 + 3 across BASE_A/BASE_B) + 3 Coal into crucible slots for default 70/30 (7:3)
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).insert(Items.IRON_INGOT, net.minecraft.core.component.DataComponentPatch.EMPTY, 4L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_B_SLOT).insert(Items.IRON_INGOT, net.minecraft.core.component.DataComponentPatch.EMPTY, 3L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).insert(Items.COAL, net.minecraft.core.component.DataComponentPatch.EMPTY, 3L, tx);
                tx.commit();
            }
        });

        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 175, () -> {
            ItemStack out = be.itemStorage().getItem(IndustrialArcFurnaceBlockEntity.OUTPUT_SLOT).copy();
            helper.assertTrue(out.is(GCItems.STEEL_INGOT), "Arc Furnace must smelt Iron + Coal into Steel Ingot");
            helper.assertTrue(out.getCount() == 7, "70/30 batch (7:3) must yield exactly 7 alloy ingots (got " + out.getCount() + ")");
            helper.assertTrue(be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).isEmpty(), "All 4 BASE_A ingots must be consumed");
            helper.assertTrue(be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_B_SLOT).isEmpty(), "All 3 BASE_B ingots must be consumed");
            helper.assertTrue(be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).isEmpty(), "All 3 Coal dopants must be consumed");
            AlloyFormulation formulation = out.get(GCDataComponents.ALLOY_FORMULATION);
            helper.assertTrue(formulation != null, "Output ingot must carry AlloyFormulation component");
            helper.assertTrue(formulation.ratio() == AlloyFormulation.Ratio.R70_30, "Formulation must preserve active ratio");
            helper.assertTrue(formulation.treatment() == AlloyFormulation.Treatment.ANNEALED, "Formulation must preserve active quench treatment");

            // Break one proxy block and confirm all OTHER 11 cells restore cleanly to their original structural blocks
            BlockPos brokenProxy = bp.toWorldPos(masterPos, Direction.NORTH, 0, 1, 0);
            be.disassemble(brokenProxy, false);
            helper.assertTrue(level.getBlockState(masterPos).is(GCBlocks.METALLURGY_CORE), "Master cell must restore to Metallurgy Core");
            BlockPos glassPos = bp.toWorldPos(masterPos, Direction.NORTH, 1, 1, 0);
            helper.assertTrue(level.getBlockState(glassPos).is(GCBlocks.REINFORCED_CHAMBER_GLASS), "Glass cell must restore to Reinforced Chamber Glass");
            helper.assertTrue(MultiblockLinkManager.getMasterPos(level, glassPos) == null, "All proxy links must be cleaned up on disassembly");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 220)
    public void chargesFromBatteryAndWireAcrossAllFourRotations(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        Direction[] facings = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        BlockPos[] masters = {
                helper.absolutePos(new BlockPos(3, 4, 3)),
                helper.absolutePos(new BlockPos(10, 4, 3)),
                helper.absolutePos(new BlockPos(3, 4, 10)),
                helper.absolutePos(new BlockPos(10, 4, 10))
        };
        BlockPos[] wirePositions = new BlockPos[4];
        BlockPos[] generatorPositions = new BlockPos[4];

        for (int i = 0; i < 4; i++) {
            Direction facing = facings[i];
            BlockPos masterPos = masters[i];
            placeArcFurnaceStructure(level, masterPos, facing, false);
            helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null),
                    "Arc Furnace must form facing " + facing);

            // Place a live Aluminum Wire + charged Energy Storage Module directly beneath Port #1 BEFORE assembly finishes
            // so we verify notifyAllPortNeighbors() connects wires automatically once assembly completes.
            BlockPos port1Pos = bp.toWorldPos(masterPos, facing, 0, 0, 1);
            BlockPos wirePos = port1Pos.below();
            BlockPos genPos = wirePos.below();
            wirePositions[i] = wirePos;
            generatorPositions[i] = genPos;

            level.setBlock(genPos, GCBlocks.ENERGY_STORAGE_MODULE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(wirePos, GCBlocks.ALUMINUM_WIRE.defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(genPos) instanceof EnergyStorageModuleBlockEntity esm) {
                esm.energyStorage().setEnergy(50_000L);
                esm.getIOConfig().get(BlockFace.TOP).setOption(ResourceType.ENERGY, ResourceFlow.OUTPUT);
            }
            if (level.getBlockState(wirePos).getBlock() instanceof dev.galacticraft.mod.api.block.WireBlock wireBlock) {
                wireBlock.refreshConnections(level, wirePos, level.getBlockState(wirePos));
            }
        }

        // After Survival assembly (80 ticks) + 15 ticks of live EnergySource -> WireNetworkImpl transfer,
        // ALL 4 rotated furnaces must have received real energy from their wires.
        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 20, () -> {
            for (int i = 0; i < 4; i++) {
                IndustrialArcFurnaceBlockEntity be = (IndustrialArcFurnaceBlockEntity) level.getBlockEntity(masters[i]);
                helper.assertTrue(be != null, "Master BE must exist for " + facings[i]);
                helper.assertTrue(be.energyStorage().getAmount() > 0L,
                        "Wire connected to Port #1 must deliver real energy for facing " + facings[i]
                                + " (got " + be.energyStorage().getAmount() + ")");
                Wire wire = (Wire) level.getBlockEntity(wirePositions[i]);
                helper.assertTrue(wire != null && wire.getConnections()[Direction.UP.get3DDataValue()],
                        "Wire must visually connect UP to Port #1 for facing " + facings[i]);
            }

            // Test C2S control actions (Ratio, Treatment, Arc Toggle, I/O Port Cycling) & live wire disconnect
            IndustrialArcFurnaceBlockEntity northBe = (IndustrialArcFurnaceBlockEntity) level.getBlockEntity(masters[0]);
            helper.assertTrue(northBe != null, "North BE must exist");
            AlloyFormulation.Ratio initialRatio = northBe.getRatio();
            northBe.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0, level);
            helper.assertTrue(northBe.getRatio() != initialRatio, "ACTION_CYCLE_RATIO must advance alloy ratio");

            AlloyFormulation.Treatment initialTreatment = northBe.getTreatment();
            northBe.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_TREATMENT, 0, level);
            helper.assertTrue(northBe.getTreatment() != initialTreatment, "ACTION_CYCLE_TREATMENT must cycle quench treatment");

            boolean initialArc = northBe.isLeverEngaged();
            northBe.applyControlAction(ArcFurnaceControlPayload.ACTION_TOGGLE_ARC, 0, level);
            helper.assertTrue(northBe.isLeverEngaged() != initialArc, "ACTION_TOGGLE_ARC must toggle arc ignition");

            // Cycle Port #1 backwards (right-click) from ENERGY_IN -> DISABLED and verify live wire disconnects
            northBe.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_IO_PORT, -1, level);
            helper.assertTrue(northBe.getPortMode(1) == MultiblockPortMode.DISABLED,
                    "Right-clicking Port #1 from ENERGY_IN must cycle to DISABLED");
            Wire northWire = (Wire) level.getBlockEntity(wirePositions[0]);
            helper.assertTrue(northWire != null && !northWire.getConnections()[Direction.UP.get3DDataValue()],
                    "Switching Port #1 to DISABLED must immediately disconnect adjacent wire");

            // Drain North furnace energy to 0 and insert Infinite Battery into CHARGE_SLOT to test slot charging
            northBe.energyStorage().setEnergy(0L);
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = northBe.itemStorage().slot(IndustrialArcFurnaceBlockEntity.CHARGE_SLOT)
                        .insert(GCItems.INFINITE_BATTERY, DataComponentPatch.EMPTY, 1L, tx);
                helper.assertTrue(inserted == 1L, "CHARGE_SLOT must accept Infinite Battery");
                tx.commit();
            }
        });

        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 35, () -> {
            IndustrialArcFurnaceBlockEntity northBe = (IndustrialArcFurnaceBlockEntity) level.getBlockEntity(masters[0]);
            helper.assertTrue(northBe != null && northBe.energyStorage().getAmount() > 0L,
                    "Battery in CHARGE_SLOT must actively charge the Industrial Arc Furnace");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void fittedCellHitboxesMatch3DModelAcrossAllFourRotations(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        helper.assertTrue(bp != null, "Industrial Arc Furnace blueprint must be registered");

        Direction[] facings = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        BlockPos[] masters = {
                helper.absolutePos(new BlockPos(3, 2, 3)),
                helper.absolutePos(new BlockPos(10, 2, 3)),
                helper.absolutePos(new BlockPos(3, 2, 10)),
                helper.absolutePos(new BlockPos(10, 2, 10))
        };

        // Canonical air probes that were solid under BoundsShape.FULL and caused players to float on y=1
        VoxelShape airAboveConsoleHoodNorth = Shapes.box(0.15, 0.55, 0.25, 0.60, 0.98, 0.90);
        VoxelShape airAboveRightChuteNorth = Shapes.box(0.25, 0.05, 0.05, 0.95, 0.95, 0.50);

        for (int i = 0; i < 4; i++) {
            Direction facing = facings[i];
            BlockPos masterPos = masters[i];
            placeArcFurnaceStructure(level, masterPos, facing, false);
            helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null),
                    "Arc Furnace must form facing " + facing);

            // 1. Verify every cell (master + all 11 proxies) returns its fitted, non-empty rotated shape
            for (IndustrialMultiblockBlueprint.CellRequirement cell : bp.cells()) {
                BlockPos cellPos = bp.toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
                BlockState state = level.getBlockState(cellPos);
                VoxelShape expected = bp.resolveShape(masterPos, facing, cellPos);
                VoxelShape actualOutline = state.getShape(level, cellPos);
                VoxelShape actualCollision = state.getCollisionShape(level, cellPos);

                helper.assertTrue(expected != null && !expected.isEmpty(),
                        "Blueprint shape must exist for cell (" + cell.localX() + "," + cell.localY() + "," + cell.localZ() + ") facing " + facing);
                helper.assertTrue(!Shapes.joinIsNotEmpty(expected, actualOutline, BooleanOp.ONLY_FIRST)
                                && !Shapes.joinIsNotEmpty(actualOutline, expected, BooleanOp.ONLY_FIRST),
                        "BlockState#getShape must match blueprint cell shape for (" + cell.localX() + "," + cell.localY() + "," + cell.localZ() + ") facing " + facing);
                helper.assertTrue(!Shapes.joinIsNotEmpty(expected, actualCollision, BooleanOp.ONLY_FIRST)
                                && !Shapes.joinIsNotEmpty(actualCollision, expected, BooleanOp.ONLY_FIRST),
                        "BlockState#getCollisionShape must match blueprint cell shape for (" + cell.localX() + "," + cell.localY() + "," + cell.localZ() + ") facing " + facing);
            }

            // 2. Master cell (1,0,0) must have fitted crucible height (< 1.0) rather than full cube
            BlockState masterState = level.getBlockState(masterPos);
            AABB masterBounds = masterState.getCollisionShape(level, masterPos).bounds();
            helper.assertTrue(masterBounds.maxY < 0.95,
                    "Master crucible cell must not be full height for " + facing + " (maxY=" + masterBounds.maxY + ")");

            // 3. Upper-left console cell (0,1,0): empty air above 7px console hood must have ZERO collision
            BlockPos consoleTopPos = bp.toWorldPos(masterPos, facing, 0, 1, 0);
            VoxelShape consoleTopCollision = level.getBlockState(consoleTopPos).getCollisionShape(level, consoleTopPos);
            VoxelShape rotatedConsoleAir = IndustrialMultiblockBlueprint.rotateShape(airAboveConsoleHoodNorth, facing);
            helper.assertFalse(Shapes.joinIsNotEmpty(consoleTopCollision, rotatedConsoleAir, BooleanOp.AND),
                    "Air above 7px console hood in (0,1,0) must be pass-through (no floating player) for " + facing);

            // 4. Upper-right front cell (2,1,0): open air quadrant above chute must have ZERO collision
            BlockPos rightTopPos = bp.toWorldPos(masterPos, facing, 2, 1, 0);
            VoxelShape rightTopCollision = level.getBlockState(rightTopPos).getCollisionShape(level, rightTopPos);
            VoxelShape rotatedRightAir = IndustrialMultiblockBlueprint.rotateShape(airAboveRightChuteNorth, facing);
            helper.assertFalse(Shapes.joinIsNotEmpty(rightTopCollision, rotatedRightAir, BooleanOp.AND),
                    "Open front-right quadrant in (2,1,0) must be pass-through (no floating player) for " + facing);

            // 5. Sub-zones (Crucible + Control Panel) must still match hits on the fitted front surfaces across all 4 rotations
            Vec3 crucibleSurfaceWorld = SubZoneMatcher.localToWorld(masterPos, facing, new Vec3(0.5, 0.5, 0.18));
            SubZoneDefinition crucibleZone = SubZoneMatcher.matchPoint(masterPos, facing, crucibleSurfaceWorld, IndustrialArcFurnaceBlockEntity.SUB_ZONES);
            helper.assertTrue(crucibleZone != null && IndustrialArcFurnaceBlockEntity.ZONE_CRUCIBLE.equals(crucibleZone.id()),
                    "Crucible sub-zone must remain clickable on fitted hearth surface for " + facing);

            Vec3 panelSurfaceWorld = SubZoneMatcher.localToWorld(masterPos, facing, new Vec3(-0.62, 0.55, 0.13));
            SubZoneDefinition panelZone = SubZoneMatcher.matchPoint(masterPos, facing, panelSurfaceWorld, IndustrialArcFurnaceBlockEntity.SUB_ZONES);
            helper.assertTrue(panelZone != null && IndustrialArcFurnaceBlockEntity.ZONE_CONTROL_PANEL.equals(panelZone.id()),
                    "Control panel sub-zone must remain clickable on fitted console surface for " + facing);
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void alloyRatiosConsumeDistinctAmountsAndSyncIdleChargeStacks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos masterPos = helper.absolutePos(new BlockPos(3, 2, 3));
        placeArcFurnaceStructure(level, masterPos, Direction.NORTH, false);
        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null), "Arc Furnace must form");

        IndustrialArcFurnaceBlockEntity be = (IndustrialArcFurnaceBlockEntity) level.getBlockEntity(masterPos);
        helper.assertTrue(be != null, "Master BE must exist");

        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 2, () -> {
            // Turn arc OFF so we verify idle ingot sync without triggering active smelting / molten pool
            be.applyControlAction(ArcFurnaceControlPayload.ACTION_TOGGLE_ARC, 0, level);
            helper.assertFalse(be.isLeverEngaged(), "Arc must be OFF");

            // 1. Verify idle crucible charge syncs exact ItemStack to client with ActiveSmelt=false
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).insert(Items.IRON_INGOT, DataComponentPatch.EMPTY, 3L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).insert(Items.COAL, DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
            var syncTag = be.getUpdateTag(level.registryAccess());
            helper.assertFalse(syncTag.getBoolean("ActiveSmelt"), "Idle loaded crucible must not report ActiveSmelt=true (no molten pool before smelting)");
            helper.assertTrue(syncTag.contains("DispA"), "Update tag must sync BASE_A display stack to client BER");
            helper.assertTrue(syncTag.contains("DispD"), "Update tag must sync DOPANT display stack to client BER");
            be.loadAdditional(syncTag, level.registryAccess());
            helper.assertTrue(be.getClientBaseAStack().is(Items.IRON_INGOT) && be.getClientBaseAStack().getCount() == 3,
                    "Client display stack must mirror 3x Iron Ingot in BASE_A");
            helper.assertTrue(be.getClientDopantStack().is(Items.COAL) && be.getClientDopantStack().getCount() == 1,
                    "Client display stack must mirror 1x Coal in DOPANT");

            // 2. Active ratio starts at 70/30 (7:3): 3 Iron + 1 Coal must NOT match
            helper.assertTrue(be.getRatio() == AlloyFormulation.Ratio.R70_30, "Default ratio must be 70/30");
            helper.assertTrue(be.resolveAlloyMatch() == null, "3 Iron + 1 Coal must be rejected for 70/30 (needs 7:3)");

            // Cycle to 60/40 (3:2): 3 Iron + 1 Coal must STILL be rejected (needs 2 dopant!)
            be.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0, level);
            helper.assertTrue(be.getRatio() == AlloyFormulation.Ratio.R60_40, "Ratio must cycle to 60/40");
            helper.assertTrue(be.resolveAlloyMatch() == null, "3 Iron + 1 Coal must be rejected for 60/40 (needs 3:2)");

            // Add 1 more Coal -> 3 Iron + 2 Coal MUST match 60/40 with exact 3:2 consumption & 3 output
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).insert(Items.COAL, DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
            var match60 = be.resolveAlloyMatch();
            helper.assertTrue(match60 != null, "3 Iron + 2 Coal must match 60/40");
            helper.assertTrue(match60.consumeFromA() == 3 && match60.consumeFromB() == 0 && match60.consumeFromDopant() == 2 && match60.outputCount() == 3,
                    "60/40 must consume 3 base + 2 dopant and yield 3 ingots");

            // Cycle to 80/20 (4:1): 3 Iron + 2 Coal must be rejected (needs 4 base!)
            be.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0, level);
            helper.assertTrue(be.getRatio() == AlloyFormulation.Ratio.R80_20, "Ratio must cycle to 80/20");
            helper.assertTrue(be.resolveAlloyMatch() == null, "3 Iron + 2 Coal must be rejected for 80/20 (needs 4:1)");

            // Add 1 Iron in BASE_B -> 3 (A) + 1 (B) = 4 Iron + 2 Coal MUST match 80/20 consuming 3A + 1B + 1D -> 4 output
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_B_SLOT).insert(Items.IRON_INGOT, DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
            var match80 = be.resolveAlloyMatch();
            helper.assertTrue(match80 != null, "4 Iron (split 3+1) + 2 Coal must match 80/20");
            helper.assertTrue(match80.consumeFromA() == 3 && match80.consumeFromB() == 1 && match80.consumeFromDopant() == 1 && match80.outputCount() == 4,
                    "80/20 must consume 4 base (3A+1B) + 1 dopant and yield 4 ingots");

            // Cycle back to 70/30 (7:3): 4 Iron + 2 Coal must be rejected; top up to 7 Iron + 3 Coal -> exact 7:3 match!
            be.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0, level);
            helper.assertTrue(be.getRatio() == AlloyFormulation.Ratio.R70_30, "Ratio must cycle back to 70/30");
            helper.assertTrue(be.resolveAlloyMatch() == null, "4 Iron + 2 Coal must be rejected for 70/30 (needs 7:3)");
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_B_SLOT).insert(Items.IRON_INGOT, DataComponentPatch.EMPTY, 3L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).insert(Items.COAL, DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
            var match70 = be.resolveAlloyMatch();
            helper.assertTrue(match70 != null, "7 Iron (split 3+4) + 3 Coal must match 70/30");
            helper.assertTrue(match70.consumeFromA() == 3 && match70.consumeFromB() == 4 && match70.consumeFromDopant() == 3 && match70.outputCount() == 7,
                    "70/30 must consume 7 base (3A+4B) + 3 dopant and yield 7 ingots");

            helper.succeed();
        });
    }

    private static void placeBlueprintStructure(
            ServerLevel level,
            ResourceLocation blueprintId,
            BlockPos masterPos,
            Direction facing,
            GCModDifficulty portMode
    ) {
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(blueprintId);
        for (IndustrialMultiblockBlueprint.CellRequirement cell : bp.cells()) {
            BlockPos wp = bp.toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
            Block block = cell.displayBlock(bp.category(), portMode);
            BlockState state = block.defaultBlockState();
            if (state.hasProperty(IndustrialCoreBlock.FACING)) {
                state = state.setValue(IndustrialCoreBlock.FACING, facing);
            }
            level.setBlock(wp, state, Block.UPDATE_ALL);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
    public void arcFurnaceMetallicMassConservationAndQuenchMediaTest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos masterPos = helper.absolutePos(new BlockPos(3, 2, 3));
        placeArcFurnaceStructure(level, masterPos, Direction.NORTH, false);
        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null), "Arc Furnace must form");

        IndustrialArcFurnaceBlockEntity be = (IndustrialArcFurnaceBlockEntity) level.getBlockEntity(masterPos);
        helper.assertTrue(be != null, "Arc Furnace BE must exist");

        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 2, () -> {
            be.energyStorage().setEnergy(40_000L);
            // Switch ratio to 80/20 (4:1): 4 Copper + 1 Tin (metallic dopant) -> 5 Bronze Ingots!
            be.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0, level); // 60/40
            be.applyControlAction(ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0, level); // 80/20
            helper.assertTrue(be.getRatio() == AlloyFormulation.Ratio.R80_20, "Ratio must be 80/20");

            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).insert(Items.COPPER_INGOT, DataComponentPatch.EMPTY, 4L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).insert(GCItems.TIN_INGOT, DataComponentPatch.EMPTY, 1L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.QUENCH_MEDIA_SLOT).insert(Items.WATER_BUCKET, DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
        });

        // With Water Bucket quench media (-25% time: 160 * 0.75 = 120 ticks), finishes before tick 82 + 130 = 212
        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 132, () -> {
            ItemStack out = be.itemStorage().getItem(IndustrialArcFurnaceBlockEntity.OUTPUT_SLOT).copy();
            helper.assertTrue(out.is(GCItems.BRONZE_INGOT), "Copper + Tin must emit Bronze Ingot, got " + out);
            helper.assertTrue(out.getCount() == 5, "Metallic dopant 4 Copper + 1 Tin must conserve mass -> 5 Bronze Ingots (got " + out.getCount() + ")");
            AlloyFormulation f = out.get(GCDataComponents.ALLOY_FORMULATION);
            helper.assertTrue(f != null && "copper".equals(f.baseMetal()) && "tin".equals(f.dopant()),
                    "Bronze output must preserve copper+tin AlloyFormulation");
            ItemStack quenchLeft = be.itemStorage().getItem(IndustrialArcFurnaceBlockEntity.QUENCH_MEDIA_SLOT).copy();
            helper.assertTrue(quenchLeft.is(Items.BUCKET), "Water Bucket quench media must return empty Bucket");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 360)
    public void vacuumInfuserFormsAndProducesRefractoryTitaniumAlloyTest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos masterPos = helper.absolutePos(new BlockPos(3, 3, 3));
        placeBlueprintStructure(level, IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID, masterPos, Direction.NORTH, GCModDifficulty.NORMAL);
        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null), "Vacuum Infuser 2x3x2 must form");
        helper.assertTrue(level.getBlockState(masterPos).is(GCBlocks.VACUUM_METALLURGIC_INFUSER), "Master must convert to VACUUM_METALLURGIC_INFUSER");

        VacuumMetallurgicInfuserBlockEntity be = (VacuumMetallurgicInfuserBlockEntity) level.getBlockEntity(masterPos);
        helper.assertTrue(be != null, "Vacuum Infuser BE must exist");

        helper.runAtTickTime(82, () -> {
            be.energyStorage().setEnergy(55_000L);
            // Default 70/30 + REFRACTORY: 7 Titanium + 3 Aluminum -> 10 Ti-6Al-4V (titanium+aluminum)
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(VacuumMetallurgicInfuserBlockEntity.BASE_A_SLOT).insert(GCItems.TITANIUM_INGOT, DataComponentPatch.EMPTY, 7L, tx);
                be.itemStorage().slot(VacuumMetallurgicInfuserBlockEntity.DOPANT_SLOT).insert(GCItems.ALUMINUM_INGOT, DataComponentPatch.EMPTY, 3L, tx);
                tx.commit();
            }
        });

        // Vacuum evacuation (~15t) + 220t infusion = ~235t -> check at 82 + 255 = 337
        helper.runAtTickTime(340, () -> {
            ItemStack out = be.itemStorage().getItem(VacuumMetallurgicInfuserBlockEntity.OUTPUT_SLOT).copy();
            helper.assertTrue(out.is(GCItems.TITANIUM_INGOT), "Ti-6Al-4V output must be formulated TITANIUM_INGOT, got " + out);
            helper.assertTrue(out.getCount() == 10, "7 Ti + 3 Al metallic conservation must yield 10 ingots (got " + out.getCount() + ")");
            AlloyFormulation f = out.get(GCDataComponents.ALLOY_FORMULATION);
            helper.assertTrue(f != null && "titanium".equals(f.baseMetal()) && "aluminum".equals(f.dopant())
                            && f.treatment() == AlloyFormulation.Treatment.REFRACTORY,
                    "Vacuum Infuser must stamp Ti+Al REFRACTORY AlloyFormulation");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 150)
    public void rollingPressTwoBlockPlacementAndFormulationPreservationTest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos footPos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos headPos = footPos.relative(Direction.NORTH.getClockWise());
        level.setBlock(footPos, GCBlocks.INDUSTRIAL_ROLLING_PRESS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(IndustrialRollingPressBlock.PART, BedPart.FOOT), Block.UPDATE_ALL);
        level.setBlock(headPos, GCBlocks.INDUSTRIAL_ROLLING_PRESS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(IndustrialRollingPressBlock.PART, BedPart.HEAD), Block.UPDATE_ALL);

        IndustrialRollingPressBlockEntity be = (IndustrialRollingPressBlockEntity) level.getBlockEntity(footPos);
        helper.assertTrue(be != null, "Rolling Press FOOT BE must exist");

        // Verify HEAD -> FOOT Transfer API forwarding (energy & item lookups succeed on HEAD cell)
        helper.assertTrue(EnergyStorage.SIDED.find(level, headPos, Direction.EAST) != null,
                "HEAD cell must forward EnergyStorage.SIDED to FOOT BE");
        helper.assertTrue(ItemStorage.SIDED.find(level, headPos, Direction.EAST) != null,
                "HEAD cell must forward ItemStorage.SIDED to FOOT BE");

        be.energyStorage().setEnergy(20_000L);
        ItemStack formulatedSteel = new ItemStack(GCItems.STEEL_INGOT, 1);
        AlloyFormulation expectedIngot = new AlloyFormulation("iron", "carbon", AlloyFormulation.Ratio.R70_30, AlloyFormulation.Treatment.TEMPERED);
        formulatedSteel.set(GCDataComponents.ALLOY_FORMULATION, expectedIngot);

        try (Transaction tx = Transaction.openOuter()) {
            be.itemStorage().slot(IndustrialRollingPressBlockEntity.INPUT_SLOT)
                    .insert(formulatedSteel.getItem(), formulatedSteel.getComponentsPatch(), 1L, tx);
            tx.commit();
        }

        // Default SHEET mode in Normal takes BASE_DURATION_NORMAL = 100 ticks -> check at tick 115
        helper.assertTrue(be.getRollForm() == AlloyFormulation.RollForm.SHEET, "Default roll form must be SHEET");
        helper.runAtTickTime(115, () -> {
            ItemStack out = be.itemStorage().getItem(IndustrialRollingPressBlockEntity.OUTPUT_SLOT).copy();
            helper.assertTrue(out.is(GCItems.COMPRESSED_STEEL) && out.getCount() == 1,
                    "Rolling Press must roll 1:1 Steel Ingot -> 1x Compressed Steel, got " + out);
            AlloyFormulation rolled = out.get(GCDataComponents.ALLOY_FORMULATION);
            helper.assertTrue(rolled != null
                            && "iron".equals(rolled.baseMetal())
                            && "carbon".equals(rolled.dopant())
                            && rolled.ratio() == AlloyFormulation.Ratio.R70_30
                            && rolled.treatment() == AlloyFormulation.Treatment.TEMPERED
                            && rolled.form() == AlloyFormulation.RollForm.SHEET,
                    "Rolling Press must preserve AlloyFormulation and stamp RollForm.SHEET (got " + rolled + ")");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void allFiveIndustrialMultiblocksFormWithoutPatternCollisionTest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResourceLocation[] ids = {
                IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID,
                IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID,
                IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID,
                IndustrialMultiblockRegistry.CHEMICAL_LEACHING_PLANT_ID,
                IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID
        };
        Block[] expectedBlocks = {
                GCBlocks.INDUSTRIAL_ARC_FURNACE,
                GCBlocks.VACUUM_METALLURGIC_INFUSER,
                GCBlocks.COMPOSITE_AUTOCLAVE,
                GCBlocks.CHEMICAL_LEACHING_PLANT,
                GCBlocks.REGOLITH_THERMAL_DESORBER
        };

        int[][] expectedDims = {
                {3, 2, 2},
                {2, 3, 2},
                {2, 2, 3},
                {3, 3, 2},
                {4, 2, 2}
        };
        BlockPos[] relMasters = {
                new BlockPos(2, 1, 1), // Arc Furnace 3x2x2 -> X[1..3], Y[1..2], Z[1..2]
                new BlockPos(5, 2, 1), // VIM 2x3x2 (master 0,1,0) -> X[5..6], Y[1..3], Z[1..2]
                new BlockPos(1, 1, 5), // Autoclave 2x2x3 (master 0,0,1) -> X[1..2], Y[1..2], Z[4..6]
                new BlockPos(5, 2, 5), // Leaching 3x3x2 (master 1,1,0) -> X[4..6], Y[1..3], Z[5..6]
                new BlockPos(2, 5, 1)  // Desorber 4x2x2 (master 1,0,0) -> X[1..4], Y[5..6], Z[1..2]
        };
        for (int i = 0; i < ids.length; i++) {
            var bp = IndustrialMultiblockRegistry.get(ids[i]);
            helper.assertTrue(bp != null
                            && bp.sizeX() == expectedDims[i][0]
                            && bp.sizeY() == expectedDims[i][1]
                            && bp.sizeZ() == expectedDims[i][2],
                    "Blueprint " + ids[i] + " must match distinct realistic footprint");
            BlockPos masterPos = helper.absolutePos(relMasters[i]);
            placeBlueprintStructure(level, ids[i], masterPos, Direction.NORTH, GCModDifficulty.NORMAL);
            helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, masterPos, null),
                    "Blueprint " + ids[i] + " must form cleanly in NORMAL");
            helper.assertTrue(level.getBlockState(masterPos).is(expectedBlocks[i]),
                    "Blueprint " + ids[i] + " collided with wrong master block: " + level.getBlockState(masterPos).getBlock());
            for (var cell : bp.cells()) {
                BlockPos cellPos = bp.toWorldPos(masterPos, Direction.NORTH, cell.localX(), cell.localY(), cell.localZ());
                helper.assertTrue(!bp.resolveShape(masterPos, Direction.NORTH, cellPos).isEmpty(),
                        "Blueprint " + ids[i] + " cell " + cell.localX() + "," + cell.localY() + "," + cell.localZ() + " must have non-empty VoxelShape");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "industrialMultiblock", timeoutTicks = 40)
    public void testMultiblockRecipeDiscoveryPreviewAndWailaRedirect(GameTestHelper helper) {
        var allBlueprints = IndustrialMultiblockRegistry.all();
        helper.assertTrue(allBlueprints.size() >= 8, "Expected at least 8 registered industrial multiblocks");

        var previewStacks = dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem.allStacks();
        helper.assertTrue(previewStacks.size() == allBlueprints.size(),
                "Every registered industrial multiblock must have a searchable JEI/REI/EMI preview stack");

        for (var bp : allBlueprints) {
            var bom = dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem.billOfMaterials(bp);
            int totalBlocks = bom.values().stream().mapToInt(Integer::intValue).sum();
            helper.assertTrue(totalBlocks == bp.cells().size(),
                    "Bill of materials total (" + totalBlocks + ") must equal cell count (" + bp.cells().size() + ") for " + bp.id());
            var stack = dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem.createStack(bp.id());
            helper.assertTrue(bp.id().equals(dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem.getBlueprintId(stack)),
                    "Preview stack must preserve MULTIBLOCK_ID component for " + bp.id());
        }

        var assemblyEntries = dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.multiblockAssemblyEntries();
        helper.assertTrue(assemblyEntries.size() == allBlueprints.size(),
                "MULTIBLOCK_ASSEMBLY catalog must emit 1 entry per registered multiblock");
        for (var entry : assemblyEntries) {
            helper.assertTrue(!entry.itemInputs().isEmpty() && !entry.catalysts().isEmpty() && entry.itemOutputs().size() == 1,
                    "Assembly recipe " + entry.recipeId() + " must expose structural blocks, wrench catalyst, and preview output");
            helper.assertTrue(dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem.getBlueprintId(entry.itemOutputs().getFirst()) != null,
                    "Assembly output must carry MULTIBLOCK_ID");
        }

        var alloyEntries = dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.alloySmeltingEntries();
        helper.assertTrue(!alloyEntries.isEmpty(), "ALLOY_SMELTING catalog must expose canonical aerospace alloys");

        // Verify ElectrolyticSeparator HEAD -> FOOT WTHIT redirect in real ServerLevel
        ServerLevel level = helper.getLevel();
        BlockPos footPos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos headPos = footPos.east();
        level.setBlockAndUpdate(footPos, GCBlocks.ELECTROLYTIC_SEPARATOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(dev.galacticraft.mod.content.block.machine.ElectrolyticSeparatorBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        level.setBlockAndUpdate(headPos, GCBlocks.ELECTROLYTIC_SEPARATOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(dev.galacticraft.mod.content.block.machine.ElectrolyticSeparatorBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        BlockPos resolved = dev.galacticraft.mod.compat.waila.provider.IndustrialMultiblockWailaProvider.resolveMasterPos(
                level, headPos, level.getBlockState(headPos));
        helper.assertTrue(footPos.equals(resolved),
                "WTHIT provider must redirect ElectrolyticSeparator HEAD to FOOT master pos (got " + resolved + ")");

        helper.succeed();
    }
}
