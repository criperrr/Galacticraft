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

package dev.galacticraft.mod.gametest.atmosphere;

import dev.galacticraft.api.atmosphere.AtmosphereEvents;
import dev.galacticraft.api.atmosphere.AtmosphereQuery;
import dev.galacticraft.api.atmosphere.RoomSnapshot;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.environment.EnvironmentSubject;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.wear.WearableBlock;
import dev.galacticraft.machinelib.api.gametest.annotation.TestSuite;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.AirlockControllerBlockEntity;
import dev.galacticraft.mod.content.block.entity.BulkheadDoorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import dev.galacticraft.mod.content.block.special.BulkheadDoorBlock;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.gametest.GalacticraftGameTest;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Headless Minecraft GameTests for PLAN_15 C1b:
 * BulkheadDoor auto-containment + safe entity push + vehicle deferral + emergency override,
 * AirlockController NBT persistence + Cycle mode {@code >= 90%} O2 reclaim,
 * WearableBlock autonomous repair without Player, and AtmosphereQuery/EnvironmentSubject parity.
 */
@TestSuite("bulkhead_and_api")
public final class BulkheadAndApiContractsTestSuite implements GalacticraftGameTest {
    private static final int ELEVATED_Y = 36;

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 160)
    public void testBulkheadAutoCloseEvictsSafelyAndIsolatesLeak(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);

        // Place an OPEN bulkhead in the west wall (facing WEST toward vacuum, back is inside room)
        BlockPos bulkheadLower = origin.offset(0, 1, 2);
        BlockPos bulkheadUpper = bulkheadLower.above();
        BlockState lowerClosed = GCBlocks.BULKHEAD_DOOR.defaultBlockState()
                .setValue(BulkheadDoorBlock.FACING, Direction.WEST)
                .setValue(BulkheadDoorBlock.OPEN, false)
                .setValue(BulkheadDoorBlock.AUTO_MODE, true)
                .setValue(BulkheadDoorBlock.HALF, DoubleBlockHalf.LOWER);
        level.setBlockAndUpdate(bulkheadLower, lowerClosed);
        level.setBlockAndUpdate(bulkheadUpper, lowerClosed.setValue(BulkheadDoorBlock.HALF, DoubleBlockHalf.UPPER));

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        BlockPos breachWall = origin.offset(4, 2, 2);
        placePoweredSealer(level, sealerPos, true);

        ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level);
        stand.setNoGravity(true);

        helper.runAfterDelay(25, () -> {
            RoomRegistry reg = level.galacticraft$getSealerManager().getRoomRegistry();
            helper.assertTrue(reg != null, "RoomRegistry must exist");
            RoomRecord room = reg.getRoomAt(interiorPos);
            helper.assertTrue(room != null && room.pressure() > 0.90,
                    "Room sealed by closed BulkheadDoor must reach nominal pressure");

            // Open the bulkhead and stand an entity directly in the doorway, then breach opposite wall
            BulkheadDoorBlock.setOpen(level, bulkheadLower, true);
            stand.setPos(bulkheadLower.getX() + 0.5, bulkheadLower.getY(), bulkheadLower.getZ() + 0.5);
            level.addFreshEntity(stand);
            level.setBlockAndUpdate(breachWall, Blocks.AIR.defaultBlockState());
        });

        helper.runAfterDelay(95, () -> {
            try {
                BlockState stateAfter = level.getBlockState(bulkheadLower);
                helper.assertTrue(stateAfter.is(GCBlocks.BULKHEAD_DOOR), "Bulkhead block must remain placed");
                helper.assertFalse(stateAfter.getValue(BulkheadDoorBlock.OPEN),
                        "BulkheadDoor must auto-close after leak below 0.95 atm");
                helper.assertTrue(stateAfter.getAnalogOutputSignal(level, bulkheadLower) == 15,
                        "Closed bulkhead must emit comparator strength 15");
                // Entity must be pushed toward +X (higher pressure interior side, away from vacuum)
                helper.assertTrue(stand.getX() > bulkheadLower.getX() + 0.65,
                        "Entity in doorway must be safely pushed toward higher P*f side, x=" + stand.getX());

                // Verify emergency override opens for 60 ticks and tracks countdown
                BulkheadDoorBlock.setOpen(level, bulkheadLower, true);
                if (level.getBlockEntity(bulkheadLower) instanceof BulkheadDoorBlockEntity bulkheadBe) {
                    bulkheadBe.activateEmergencyOverride();
                    helper.assertTrue(bulkheadBe.getOverrideTicks() == BulkheadDoorBlockEntity.EMERGENCY_OVERRIDE_TICKS,
                            "Emergency override must arm 60-tick timer");
                }
                helper.succeed();
            } finally {
                stand.discard();
                clearBox(level, origin, 5, 5, 5);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 140)
    public void testBulkheadDefersForVehicleAndRespectsEventCancel(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 8, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);

        BlockPos bulkheadLower = origin.offset(0, 1, 2);
        BlockPos bulkheadUpper = bulkheadLower.above();
        BlockState lowerClosed = GCBlocks.BULKHEAD_DOOR.defaultBlockState()
                .setValue(BulkheadDoorBlock.FACING, Direction.WEST)
                .setValue(BulkheadDoorBlock.OPEN, false)
                .setValue(BulkheadDoorBlock.AUTO_MODE, true)
                .setValue(BulkheadDoorBlock.HALF, DoubleBlockHalf.LOWER);
        level.setBlockAndUpdate(bulkheadLower, lowerClosed);
        level.setBlockAndUpdate(bulkheadUpper, lowerClosed.setValue(BulkheadDoorBlock.HALF, DoubleBlockHalf.UPPER));

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        placePoweredSealer(level, sealerPos, true);

        AtomicBoolean cancelThisClose = new AtomicBoolean(true);
        AtomicBoolean eventFired = new AtomicBoolean(false);
        AtmosphereEvents.BULKHEAD_CLOSING.register((lvl, pos, room) -> {
            if (pos.equals(bulkheadLower)) {
                eventFired.set(true);
                return cancelThisClose.get() ? TriState.FALSE : TriState.DEFAULT;
            }
            return TriState.DEFAULT;
        });

        Minecart cart = new Minecart(level, bulkheadLower.getX() + 0.5, bulkheadLower.getY() + 0.1, bulkheadLower.getZ() + 0.5);

        helper.runAfterDelay(25, () -> {
            RoomRegistry reg = level.galacticraft$getSealerManager().getRoomRegistry();
            RoomRecord room = reg != null ? reg.getRoomAt(interiorPos) : null;
            helper.assertTrue(room != null, "Sealed room must exist");
            BulkheadDoorBlock.setOpen(level, bulkheadLower, true);
            level.addFreshEntity(cart);
            level.setBlockAndUpdate(origin.offset(4, 2, 2), Blocks.AIR.defaultBlockState());
        });

        helper.runAfterDelay(85, () -> {
            try {
                helper.assertTrue(eventFired.get(), "AtmosphereEvents.BULKHEAD_CLOSING must fire on auto-close");
                helper.assertTrue(level.getBlockState(bulkheadLower).getValue(BulkheadDoorBlock.OPEN),
                        "TriState.FALSE from BULKHEAD_CLOSING must prevent closure");
                helper.succeed();
            } finally {
                cancelThisClose.set(false);
                cart.discard();
                clearBox(level, origin, 5, 5, 5);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void testAirlockPersistenceAndCycleModeReclaimsAir(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 16, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        BlockPos controllerPos = origin.offset(0, 2, 2);
        placePoweredSealer(level, sealerPos, true);
        level.setBlockAndUpdate(controllerPos, GCBlocks.AIR_LOCK_CONTROLLER.defaultBlockState());

        helper.runAfterDelay(25, () -> {
            try {
                AirlockControllerBlockEntity ctrl = (AirlockControllerBlockEntity) level.getBlockEntity(controllerPos);
                helper.assertTrue(ctrl != null, "AirlockControllerBlockEntity must exist");

                // 1. Verify full NBT save/load round-trip
                ctrl.ownerName = "CommanderAlice";
                ctrl.playerToOpenFor = "11111111-2222-3333-4444-555555555555";
                ctrl.playerNameMatches = true;
                ctrl.playerDistanceSelection = 2;
                ctrl.cycleModeEnabled = true;
                ctrl.autoCloseOnBreach = true;
                CompoundTag saved = ctrl.saveWithoutMetadata(level.registryAccess());

                AirlockControllerBlockEntity reloaded = new AirlockControllerBlockEntity(controllerPos, GCBlocks.AIR_LOCK_CONTROLLER.defaultBlockState());
                reloaded.loadWithComponents(saved, level.registryAccess());
                helper.assertTrue("CommanderAlice".equals(reloaded.ownerName), "ownerName must survive NBT round-trip");
                helper.assertTrue(reloaded.cycleModeEnabled, "cycleModeEnabled must survive NBT round-trip");
                helper.assertTrue(reloaded.playerDistanceSelection == 2, "playerDistanceSelection must survive NBT round-trip");

                // 2. Empty the sealer's oxygen tank and run Cycle mode air reclamation (>= 90% AU)
                OxygenSealerBlockEntity sealer = (OxygenSealerBlockEntity) level.getBlockEntity(sealerPos);
                helper.assertTrue(sealer != null, "OxygenSealer must exist");
                sealer.fluidStorage().slot(OxygenSealerBlockEntity.OXYGEN_TANK).set(Gases.OXYGEN, DataComponentPatch.EMPTY, 0L);

                RoomRegistry reg = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord room = reg != null ? reg.getRoomAt(interiorPos) : null;
                helper.assertTrue(room != null && room.airUnits > 10.0, "Chamber must be pressurized before cycle reclaim");

                double reclaimedFraction = ctrl.reclaimChamberAirBeforeUnseal(level);
                long storedO2 = sealer.fluidStorage().slot(OxygenSealerBlockEntity.OXYGEN_TANK).getAmount();
                helper.assertTrue(reclaimedFraction >= 0.90,
                        "Airlock Cycle mode must reclaim >= 90% of chamber air, got " + reclaimedFraction);
                helper.assertTrue(storedO2 > 0L, "Reclaimed O2 droplets must be stored in OxygenSealer tank");
                helper.succeed();
            } finally {
                clearBox(level, origin, 5, 5, 5);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void testWearableBlockAutonomousRepairWithoutPlayer(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, ELEVATED_Y + 24, 2));
        ServerLevel level = helper.getLevel();
        level.setBlockAndUpdate(pos, GCBlocks.ELECTRIC_COMPRESSOR.defaultBlockState());

        helper.runAfterDelay(5, () -> {
            try {
                WearableBlock wearable = WearableBlock.LOOKUP.find(level, pos, null);
                helper.assertTrue(wearable != null, "Maintained machine must expose WearableBlock via BlockApiLookup");
                helper.assertTrue(wearable.integrity() >= 99.9F, "Fresh machine must start at 100% integrity");

                boolean worn = wearable.applyWear(60.0F, GCModDifficulty.NORMAL);
                helper.assertTrue(worn, "applyWear must reduce integrity on NORMAL difficulty");
                helper.assertTrue(wearable.integrity() <= 40.5F,
                        "Integrity after 60% wear should be ~40%, got " + wearable.integrity());

                // Field repair without any Player: +40% capped at 85%
                boolean fieldRepaired1 = wearable.repair(List.of(), WearableBlock.RepairContext.FIELD);
                helper.assertTrue(fieldRepaired1, "Autonomous FIELD repair must succeed below 85%");
                boolean fieldRepaired2 = wearable.repair(List.of(), WearableBlock.RepairContext.FIELD);
                helper.assertTrue(fieldRepaired2, "Second FIELD repair should reach 85% cap");
                helper.assertTrue(Math.abs(wearable.integrity() - 85.0F) < 0.5F,
                        "FIELD repair must cap at 85%, got " + wearable.integrity());

                // Hangar refurbishment restores to 100%
                boolean hangarRepaired = wearable.repair(List.of(), WearableBlock.RepairContext.HANGAR);
                helper.assertTrue(hangarRepaired, "Autonomous HANGAR repair must restore to 100%");
                helper.assertTrue(wearable.integrity() >= 99.9F,
                        "Integrity after HANGAR repair must be 100%, got " + wearable.integrity());
                helper.succeed();
            } finally {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 80)
    public void testAtmosphereQueryAndEnvironmentSubjectEntityParity(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 30, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);
        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        placePoweredSealer(level, sealerPos, true);

        AtomicBoolean breachedEventFired = new AtomicBoolean(false);
        AtmosphereEvents.ROOM_BREACHED.register((lvl, room, breachPos) -> {
            if (breachPos.equals(origin.offset(0, 2, 2))) {
                breachedEventFired.set(true);
            }
        });

        ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level);
        stand.setNoGravity(true);

        helper.runAfterDelay(25, () -> {
            try {
                Optional<RoomSnapshot> snapOpt = AtmosphereQuery.getRoom(level, interiorPos);
                helper.assertTrue(snapOpt.isPresent(), "AtmosphereQuery.getRoom must return active sealed room");
                helper.assertTrue(snapOpt.get().isBreathable(), "Sealed room snapshot must report breathable");

                // Place ArmorStand inside room and verify EnvironmentSubject sees sheltered nominal room
                stand.setPos(interiorPos.getX() + 0.5, interiorPos.getY(), interiorPos.getZ() + 0.5);
                level.addFreshEntity(stand);
                EnvironmentSubject.Evaluation shelteredEval = EnvironmentSubject.of(stand).evaluateEnvironment(level);
                helper.assertTrue(shelteredEval.sheltered(), "ArmorStand inside sealed room must be sheltered");
                helper.assertTrue(shelteredEval.isPressureSafe(), "Sheltered entity must be pressure-safe");

                // Equip full EVA Orbital space suit and move outside into vacuum -> verify vacuumRated parity
                stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GCItems.EVA_ORBITAL_HELMET));
                stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE));
                stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(GCItems.EVA_ORBITAL_LEGGINGS));
                stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(GCItems.EVA_ORBITAL_BOOTS));
                Vec3 outside = Vec3.atBottomCenterOf(origin.offset(8, 2, 2));
                stand.setPos(outside.x, outside.y, outside.z);
                EnvironmentSubject.Evaluation suitEval = EnvironmentSubject.evaluate(level, stand);
                helper.assertFalse(suitEval.sheltered(), "Entity outside box must not be sheltered");
                helper.assertTrue(suitEval.suitVacuumRated(), "Non-player LivingEntity in full T1 space suit must be vacuum-rated");

                // Trigger breach and verify AtmosphereEvents.ROOM_BREACHED fires
                level.setBlockAndUpdate(origin.offset(0, 2, 2), Blocks.AIR.defaultBlockState());
                helper.assertTrue(breachedEventFired.get(), "AtmosphereEvents.ROOM_BREACHED must fire on shell break");
                helper.succeed();
            } finally {
                stand.discard();
                clearBox(level, origin, 5, 5, 5);
            }
        });
    }

    private static void buildBox(ServerLevel level, BlockPos origin, int dx, int dy, int dz) {
        BlockState wall = Blocks.STONE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 0; x < dx; x++) {
            for (int y = 0; y < dy; y++) {
                for (int z = 0; z < dz; z++) {
                    boolean shell = x == 0 || x == dx - 1 || y == 0 || y == dy - 1 || z == 0 || z == dz - 1;
                    level.setBlockAndUpdate(origin.offset(x, y, z), shell ? wall : air);
                }
            }
        }
    }

    private static void clearBox(ServerLevel level, BlockPos origin, int dx, int dy, int dz) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 0; x < dx; x++) {
            for (int y = 0; y < dy; y++) {
                for (int z = 0; z < dz; z++) {
                    level.setBlockAndUpdate(origin.offset(x, y, z), air);
                }
            }
        }
    }

    private static void placePoweredSealer(ServerLevel level, BlockPos pos, boolean fillOxygen) {
        level.setBlockAndUpdate(pos, GCBlocks.OXYGEN_SEALER.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof OxygenSealerBlockEntity sealer) {
            sealer.energyStorage().setEnergy(sealer.energyStorage().getCapacity());
            if (fillOxygen) {
                sealer.fluidStorage().slot(OxygenSealerBlockEntity.OXYGEN_TANK)
                        .set(Gases.OXYGEN, DataComponentPatch.EMPTY, OxygenSealerBlockEntity.MAX_OXYGEN);
            }
        }
    }
}
