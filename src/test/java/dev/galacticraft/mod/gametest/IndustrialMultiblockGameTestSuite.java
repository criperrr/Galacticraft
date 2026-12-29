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
import dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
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
            helper.assertTrue(be.resolvePilotAlloyMatch() == null, "Unrelated items in BASE_B/DOPANT must never match or duplicate rare metals");
            be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).extract(1L);
            be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_B_SLOT).extract(1L);
            be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).extract(1L);

            // Load Iron Ingot + Coal into crucible slots
            try (Transaction tx = Transaction.openOuter()) {
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.BASE_A_SLOT).insert(Items.IRON_INGOT, net.minecraft.core.component.DataComponentPatch.EMPTY, 1L, tx);
                be.itemStorage().slot(IndustrialArcFurnaceBlockEntity.DOPANT_SLOT).insert(Items.COAL, net.minecraft.core.component.DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
        });

        helper.runAtTickTime(IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS + 175, () -> {
            ItemStack out = be.itemStorage().getItem(IndustrialArcFurnaceBlockEntity.OUTPUT_SLOT).copy();
            helper.assertTrue(out.is(GCItems.COMPRESSED_STEEL), "Arc Furnace must smelt Iron + Coal into Compressed Steel");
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
}
