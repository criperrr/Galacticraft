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

import dev.galacticraft.api.atmosphere.AtmosphereState;
import dev.galacticraft.machinelib.api.gametest.annotation.TestSuite;
import dev.galacticraft.mod.atmosphere.AirtightFaceHelper;
import dev.galacticraft.mod.atmosphere.BreachInfo;
import dev.galacticraft.mod.atmosphere.BreachKind;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.PressureGaugeBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import dev.galacticraft.mod.content.block.special.KlaxonAlarmBlock;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.gametest.GalacticraftGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Headless Minecraft GameTest verification suite for PLAN_15 C1a persistent room atmospheres,
 * event-driven shell breach detection, room-to-room equalization, and diagnostic/repair tools.
 */
@TestSuite("room_atmosphere")
public final class RoomAtmosphereTestSuite implements GalacticraftGameTest {
    private static final int ELEVATED_Y = 36;

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testBreachDropsPressureAndPersists(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        BlockPos wallPos = origin.offset(0, 2, 2);
        placePoweredSealer(level, sealerPos, true);

        helper.runAfterDelay(25, () -> {
            RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
            helper.assertTrue(registry != null, "RoomRegistry must exist on ServerLevel");
            RoomRecord room = registry.getRoomAt(interiorPos);
            helper.assertTrue(room != null, "Room should be discovered inside sealed 5x5x5 box");
            helper.assertTrue(room.pressure() > 0.90, "Small sealed room should reach nominal pressure, got " + room.pressure());

            // Punch a hole in the shell -> immediate breach without flood-fill
            level.setBlockAndUpdate(wallPos, Blocks.AIR.defaultBlockState());
            helper.assertTrue(!room.breaches.isEmpty(), "Breaking shell block must register breach immediately");
        });

        helper.runAfterDelay(55, () -> {
            try {
                RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord room = registry.getRoomAt(interiorPos);
                helper.assertTrue(room != null, "Room record must remain tracked during leak");
                helper.assertTrue(room.pressure() < 0.85, "Breached room must lose pressure, got " + room.pressure());

                // Verify save/load round-trip preserves partial pressure (relog does not repressurize)
                CompoundTag tag = room.save(4096);
                RoomRecord reloaded = RoomRecord.load(tag);
                helper.assertTrue(Math.abs(reloaded.pressure() - room.pressure()) < 1e-4,
                        "Reloaded room must preserve exact leaked pressure");
                helper.succeed();
            } finally {
                clearBox(level, origin, 5, 5, 5);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testDoorBetweenTwoSealedRoomsEqualizesWithoutAlarm(GameTestHelper helper) {
        BlockPos originA = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 10, 1));
        BlockPos originB = originA.offset(4, 0, 0); // Shares the wall at x = originA.x + 4
        ServerLevel level = helper.getLevel();
        buildBox(level, originA, 5, 5, 5);
        buildBox(level, originB, 5, 5, 5);

        BlockPos sealerA = originA.offset(2, 1, 2);
        BlockPos sealerB = originB.offset(2, 1, 2);
        BlockPos sharedWallDoor = originA.offset(4, 2, 2);
        placePoweredSealer(level, sealerA, true);
        placePoweredSealer(level, sealerB, true);

        helper.runAfterDelay(25, () -> {
            RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
            RoomRecord roomA = registry.getRoomAt(originA.offset(2, 2, 2));
            RoomRecord roomB = registry.getRoomAt(originB.offset(2, 2, 2));
            helper.assertTrue(roomA != null && roomB != null && roomA.id != roomB.id,
                    "Two separate rooms should be registered before opening shared wall");

            // Drop Room B pressure artificially to verify conservative equalization
            roomB.airUnits = roomB.volume * 0.50;
            level.setBlockAndUpdate(sharedWallDoor, Blocks.AIR.defaultBlockState());

            BreachInfo breach = roomA.breaches.get(sharedWallDoor.asLong());
            helper.assertTrue(breach != null && breach.kind() == BreachKind.ROOM_ADJACENT,
                    "Opening shared wall between two rooms must be classified as ROOM_ADJACENT");
        });

        helper.runAfterDelay(45, () -> {
            try {
                RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord roomA = registry.getRoomAt(originA.offset(2, 2, 2));
                RoomRecord roomB = registry.getRoomAt(originB.offset(2, 2, 2));
                helper.assertTrue(roomA != null && roomB != null, "Both rooms should remain intact");
                helper.assertTrue(roomA.state != AtmosphereState.LEAKING && roomB.state != AtmosphereState.LEAKING,
                        "Door between sealed rooms must not trigger LEAKING alarm");
                helper.assertTrue(roomB.pressure() > 0.65,
                        "Room B should equalize upward from Room A, got " + roomB.pressure());
                helper.succeed();
            } finally {
                clearBox(level, originA, 9, 5, 5);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testToolsGaugeKlaxonAndEmergencySealant(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 20, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos gaugePos = origin.offset(1, 2, 0); // Mounted on shell wall
        BlockPos klaxonPos = origin.offset(3, 2, 0);
        BlockPos wallBreach = origin.offset(2, 2, 4);
        BlockPos interiorPos = origin.offset(2, 2, 2);

        level.setBlockAndUpdate(gaugePos, GCBlocks.PRESSURE_GAUGE.defaultBlockState());
        level.setBlockAndUpdate(klaxonPos, GCBlocks.KLAXON_ALARM.defaultBlockState());
        placePoweredSealer(level, sealerPos, true);

        helper.runAfterDelay(25, () -> {
            PressureGaugeBlockEntity gauge = (PressureGaugeBlockEntity) level.getBlockEntity(gaugePos);
            helper.assertTrue(gauge != null && gauge.getComparatorSignal() >= 14,
                    "Pressure gauge should output high comparator signal in sealed room");
            helper.assertTrue(!level.getBlockState(klaxonPos).getValue(KlaxonAlarmBlock.ALARMING),
                    "Klaxon must remain off while room is SEALED");

            // Open breach -> klaxon triggers
            level.setBlockAndUpdate(wallBreach, Blocks.AIR.defaultBlockState());
        });

        helper.runAfterDelay(35, () -> {
            helper.assertTrue(level.getBlockState(klaxonPos).getValue(KlaxonAlarmBlock.ALARMING),
                    "Klaxon must switch ALARMING=true when room leaks");
            // Patch with Emergency Sealant block
            level.setBlockAndUpdate(wallBreach, GCBlocks.TEMPORARY_SEALANT.defaultBlockState());
        });

        helper.runAfterDelay(70, () -> {
            try {
                RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord room = registry.getRoomAt(interiorPos);
                helper.assertTrue(room != null && room.breaches.isEmpty(),
                        "Temporary Sealant must close the breach");
                helper.assertTrue(room.state == AtmosphereState.SEALED || room.state == AtmosphereState.REPRESSURIZING,
                        "Room should repressurize/seal after Temporary Sealant patch, got " + room.state);
                helper.succeed();
            } finally {
                clearBox(level, origin, 5, 5, 5);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void testSealerWithoutOxygenCannotRepressurize(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 30, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        placePoweredSealer(level, sealerPos, true);

        helper.runAfterDelay(25, () -> {
            RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
            RoomRecord room = registry.getRoomAt(interiorPos);
            helper.assertTrue(room != null, "Room should be discovered");

            // Drain oxygen tank completely and lower pressure
            OxygenSealerBlockEntity sealer = (OxygenSealerBlockEntity) level.getBlockEntity(sealerPos);
            sealer.itemStorage().slot(OxygenSealerBlockEntity.OXYGEN_INPUT_SLOT).set(null, 0);
            sealer.itemStorage().slot(OxygenSealerBlockEntity.OXYGEN_INPUT_SLOT).markModified();
            sealer.fluidStorage().slot(OxygenSealerBlockEntity.OXYGEN_TANK).set(null, 0);
            sealer.fluidStorage().slot(OxygenSealerBlockEntity.OXYGEN_TANK).markModified();
            room.airUnits = room.volume * 0.20;
            room.state = AtmosphereState.DEPRESSURIZED;
        });

        helper.runAfterDelay(55, () -> {
            try {
                RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord room = registry.getRoomAt(interiorPos);
                helper.assertTrue(room != null && room.pressure() <= 0.21,
                        "Sealer with empty oxygen tank must NOT repressurize room, got P=" + (room != null ? room.pressure() : -1));
                helper.succeed();
            } finally {
                clearBox(level, origin, 5, 5, 5);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void testPistonPullingWallTriggersImmediateBreach(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 40, 1));
        ServerLevel level = helper.getLevel();
        buildBox(level, origin, 5, 5, 5);

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        // Place sticky piston along the west wall plane at (0, 2, -1) facing SOUTH so its extended head at (0, 2, 0)
        // grabs the wall block at (0, 2, 1) and pulls it sideways, exposing (0, 2, 1) directly to vacuum at (-1, 2, 1).
        BlockPos pistonPos = origin.offset(0, 2, -1);
        BlockPos redstonePos = origin.offset(0, 3, -1);

        level.setBlockAndUpdate(origin.offset(0, 2, 0), Blocks.AIR.defaultBlockState());
        placePoweredSealer(level, sealerPos, true);
        level.setBlockAndUpdate(pistonPos, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(redstonePos, Blocks.REDSTONE_BLOCK.defaultBlockState());

        helper.runAfterDelay(25, () -> {
            RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
            RoomRecord room = registry.getRoomAt(interiorPos);
            helper.assertTrue(room != null && room.breaches.isEmpty(), "Room should start sealed");

            // Retract sticky piston -> pulls wall block at (0, 2, 1) northward to (0, 2, 0), opening breach to (-1, 2, 1)
            level.setBlockAndUpdate(redstonePos, Blocks.AIR.defaultBlockState());
        });

        helper.runAfterDelay(40, () -> {
            try {
                RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord room = registry.getRoomAt(interiorPos);
                helper.assertTrue(room != null && !room.breaches.isEmpty(),
                        "Piston retracting a shell block must create an active breach");
                helper.succeed();
            } finally {
                clearBox(level, origin.offset(-1, 0, -2), 6, 5, 7);
            }
        });
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void testPerFaceAirtightnessSlabs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos airPos = helper.absolutePos(new BlockPos(2, ELEVATED_Y + 50, 2));
        BlockPos slabPos = airPos.above();
        BlockState bottomSlab = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState topSlab = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);

        try {
            level.setBlockAndUpdate(airPos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(slabPos, bottomSlab);
            helper.assertTrue(
                    AirtightFaceHelper.isPassageBlocked(level, airPos, Blocks.AIR.defaultBlockState(), Direction.UP, slabPos, bottomSlab),
                    "Bottom slab's flush DOWN face must seal passage from below"
            );

            level.setBlockAndUpdate(slabPos, topSlab);
            helper.assertTrue(
                    !AirtightFaceHelper.isPassageBlocked(level, airPos, Blocks.AIR.defaultBlockState(), Direction.UP, slabPos, topSlab),
                    "Top slab's open DOWN face allows air into the slab's lower half"
            );
            helper.assertTrue(
                    AirtightFaceHelper.isPassageBlocked(level, slabPos, topSlab, Direction.UP, slabPos.above(), Blocks.AIR.defaultBlockState()),
                    "Top slab's flush UP face must seal passage out the top"
            );
            helper.succeed();
        } finally {
            level.setBlockAndUpdate(airPos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(slabPos, Blocks.AIR.defaultBlockState());
        }
    }

    @GameTest(batch = "nonBreathable", template = EMPTY_STRUCTURE, timeoutTicks = 140)
    public void testRemodelingRoomWithVacuumGlassAndPolishedTuffReseals(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, ELEVATED_Y + 55, 1));
        ServerLevel level = helper.getLevel();
        // Start with a smaller 5x4x5 Vacuum Glass + Polished Tuff room
        buildVacuumGlassRoom(level, origin, 5, 4, 5);

        BlockPos sealerPos = origin.offset(2, 1, 2);
        BlockPos interiorPos = origin.offset(2, 2, 2);
        placePoweredSealer(level, sealerPos, true);

        helper.runAfterDelay(25, () -> {
            RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
            RoomRecord room = registry.getRoomAt(interiorPos);
            helper.assertTrue(room != null && room.breaches.isEmpty(),
                    "Initial Vacuum Glass + Polished Tuff room must seal");

            // Remodel/expand room to 8x4x7 WITHOUT plugging the old wall blocks
            for (int y = 1; y < 3; y++) {
                for (int z = 1; z < 4; z++) {
                    level.setBlockAndUpdate(origin.offset(4, y, z), Blocks.AIR.defaultBlockState());
                }
                for (int x = 1; x < 4; x++) {
                    level.setBlockAndUpdate(origin.offset(x, y, 4), Blocks.AIR.defaultBlockState());
                }
            }
            buildVacuumGlassRoom(level, origin, 8, 4, 7, sealerPos);
            // Clear the old interior partition blocks so the expanded 8x4x7 space is open inside
            for (int x = 1; x < 7; x++) {
                for (int y = 1; y < 3; y++) {
                    for (int z = 1; z < 6; z++) {
                        BlockPos p = origin.offset(x, y, z);
                        if (!p.equals(sealerPos)) {
                            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        });

        helper.runAfterDelay(105, () -> {
            try {
                RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord room = registry.getRoomAt(interiorPos);
                helper.assertTrue(room != null, "Expanded 8x4x7 room must remain registered");
                helper.assertTrue(room.breaches.isEmpty(),
                        "Ghost breaches from old wall must be cleared after remodeling, remaining=" + room.breaches.size());
                helper.assertTrue(room.volume >= 55,
                        "Expanded 8x4x7 room volume should grow to ~60 blocks, got " + room.volume);
                helper.assertTrue(room.state == AtmosphereState.SEALED || room.state == AtmosphereState.REPRESSURIZING,
                        "Expanded room must repressurize/seal, got " + room.state);
                helper.succeed();
            } finally {
                clearBox(level, origin, 8, 4, 7);
            }
        });
    }

    private static void buildVacuumGlassRoom(ServerLevel level, BlockPos origin, int dx, int dy, int dz) {
        buildVacuumGlassRoom(level, origin, dx, dy, dz, null);
    }

    private static void buildVacuumGlassRoom(ServerLevel level, BlockPos origin, int dx, int dy, int dz, BlockPos preservePos) {
        BlockState floor = Blocks.POLISHED_TUFF.defaultBlockState();
        BlockState ceiling = Blocks.POLISHED_TUFF.defaultBlockState();
        BlockState wall = GCBlocks.VACUUM_GLASS.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 0; x < dx; x++) {
            for (int y = 0; y < dy; y++) {
                for (int z = 0; z < dz; z++) {
                    BlockPos p = origin.offset(x, y, z);
                    if (p.equals(preservePos)) {
                        continue;
                    }
                    if (y == 0) {
                        level.setBlockAndUpdate(p, floor);
                    } else if (y == dy - 1) {
                        level.setBlockAndUpdate(p, ceiling);
                    } else if (x == 0 || x == dx - 1 || z == 0 || z == dz - 1) {
                        level.setBlockAndUpdate(p, wall);
                    } else {
                        level.setBlockAndUpdate(p, air);
                    }
                }
            }
        }
    }

    private static void buildBox(ServerLevel level, BlockPos origin, int dx, int dy, int dz) {
        BlockState wall = Blocks.IRON_BLOCK.defaultBlockState();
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

    private static void placePoweredSealer(ServerLevel level, BlockPos pos, boolean withOxygen) {
        level.setBlockAndUpdate(pos, GCBlocks.OXYGEN_SEALER.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof OxygenSealerBlockEntity sealer) {
            sealer.itemStorage().slot(OxygenSealerBlockEntity.CHARGE_SLOT).set(GCItems.INFINITE_BATTERY, 1);
            sealer.itemStorage().slot(OxygenSealerBlockEntity.CHARGE_SLOT).markModified();
            if (withOxygen) {
                sealer.itemStorage().slot(OxygenSealerBlockEntity.OXYGEN_INPUT_SLOT).set(GCItems.INFINITE_OXYGEN_TANK, 1);
                sealer.itemStorage().slot(OxygenSealerBlockEntity.OXYGEN_INPUT_SLOT).markModified();
            }
        }
    }
}
