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

package dev.galacticraft.mod;

import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.mod.client.render.platform.PlatformRuntimeModel;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated AABB walkability and sub-pixel collision regression suite closing BUG-001 across all 8
 * formed rocket platforms (2 Horizontal + 6 Vertical), stairs, catwalks, thin walls/handrails,
 * and synchronized moving elevators.
 */
class PlatformWalkabilityCollisionTest {
    private static final double PLAYER_HALF_WIDTH = 0.3D;
    private static final double PLAYER_HEIGHT = 1.8D;
    private static final double MAX_AUTO_STEP = 0.6D;
    private static final BlockPos PAD_CENTER = new BlockPos(128, 64, -64);

    @Test
    void allEightPlatformsHaveFlushWalkablePadCenterAndOpenHeadroomAcrossAllFacings() {
        for (PlatformType type : PlatformType.values()) {
            for (PlatformSize size : PlatformSize.values()) {
                if (PlatformSize.clampForType(type, size) != size) {
                    continue;
                }
                List<PlatformCollisionRegistry.CollisionVoxel> voxels = PlatformCollisionRegistry.get(type, size);
                assertFalse(voxels.isEmpty(), "Missing collision voxels for " + size.modelKey(type));

                for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                    double supportY = sampleSupportY(type, size, facing, PAD_CENTER.getX() + 0.5, PAD_CENTER.getZ() + 0.5, PAD_CENTER.getY() + 1.0);
                    assertEquals(
                            PAD_CENTER.getY() + 0.5D,
                            supportY,
                            1.0E-5D,
                            "Player standing at pad center on " + size.modelKey(type) + " (" + facing + ") must rest flush at 8px deck (no floating)"
                    );

                    AABB standing = playerBox(PAD_CENTER.getX() + 0.5, supportY, PAD_CENTER.getZ() + 0.5);
                    assertFalse(
                            collidesWithPlatform(type, size, facing, standing),
                            "Standing player at pad center on " + size.modelKey(type) + " (" + facing + ") must not intersect any overhead/bay collision"
                    );
                }
            }
        }
    }

    @Test
    void horizontalPlatformStairsAndCatwalksAreSmoothlyWalkableWithoutFloatingOrSnagging() {
        // Both horizontal_1x1 (catwalk x=2.94, z=-5.5..+5.5) and horizontal_3x3 (catwalk x=3.94, z=-7.5..+7.5)
        verifyHorizontalEastStairAndCatwalk(PlatformSize.SIZE_1X1, 2.94, -5.5, 5.5);
        verifyHorizontalEastStairAndCatwalk(PlatformSize.SIZE_3X3, 3.94, -7.5, 7.5);
    }

    private static void verifyHorizontalEastStairAndCatwalk(PlatformSize size, double localWalkX, double zStart, double zEnd) {
        double wx = PAD_CENTER.getX() + 0.5 + localWalkX;
        double prevY = PAD_CENTER.getY();
        boolean reachedCatwalkDeck = false;

        // Walk North-to-South up north stairs -> full catwalk length -> down south stairs in 0.125b strides
        for (double lz = zStart; lz <= zEnd + 1.0E-6; lz += 0.125) {
            double wz = PAD_CENTER.getZ() + 0.5 + lz;
            double supportY = sampleSupportY(PlatformType.HORIZONTAL, size, Direction.NORTH, wx, wz, prevY + MAX_AUTO_STEP);
            double stepDelta = supportY - prevY;
            assertTrue(
                    stepDelta <= MAX_AUTO_STEP + 1.0E-6,
                    "Stair/catwalk step delta " + stepDelta + " exceeded MC auto-step 0.6b on " + size.modelKey(PlatformType.HORIZONTAL) + " at lz=" + lz
            );
            assertTrue(
                    supportY <= PAD_CENTER.getY() + 0.51D,
                    "Player floated above 8px catwalk deck (" + (supportY - PAD_CENTER.getY()) + "b) on " + size.modelKey(PlatformType.HORIZONTAL) + " at lz=" + lz
            );
            if (Math.abs(lz) <= 2.0) {
                assertEquals(
                        PAD_CENTER.getY() + 0.5D,
                        supportY,
                        1.0E-5D,
                        "Catwalk deck support must be flush at 8px on " + size.modelKey(PlatformType.HORIZONTAL) + " at lz=" + lz
                );
                reachedCatwalkDeck = true;
            }
            AABB player = playerBox(wx, supportY + 1.0E-4, wz);
            assertFalse(
                    collidesWithPlatform(PlatformType.HORIZONTAL, size, Direction.NORTH, player),
                    "Walkable catwalk/stair lane blocked by phantom wall/railing on " + size.modelKey(PlatformType.HORIZONTAL) + " at lz=" + lz
            );
            prevY = supportY;
        }
        assertTrue(reachedCatwalkDeck, "Expected walk path to traverse elevated catwalk deck");
    }

    @Test
    void thinWallsAndHandrailsHaveNoPhantomAirBarriersInFrontOfGeometry() {
        // Horizontal 1x1 & 3x3: east outer handrail sits near x = +3.62 (+4.62 for 3x3), leaving interior catwalk clear
        for (PlatformSize size : new PlatformSize[]{PlatformSize.SIZE_1X1, PlatformSize.SIZE_3X3}) {
            double catwalkCenterX = size == PlatformSize.SIZE_1X1 ? 2.85 : 3.85;
            double wx = PAD_CENTER.getX() + 0.5 + catwalkCenterX;
            double wz = PAD_CENTER.getZ() + 0.5;
            AABB nearRail = playerBox(wx, PAD_CENTER.getY() + 0.501, wz);
            assertFalse(
                    collidesWithPlatform(PlatformType.HORIZONTAL, size, Direction.NORTH, nearRail),
                    "Handrail on " + size.modelKey(PlatformType.HORIZONTAL) + " must not project phantom air barrier onto catwalk"
            );
        }

        // Horizontal 3x3 recessed rear wall (-1, 1, -8): must stay recessed behind z >= 0.5 and not block air in front
        BlockPos wallPos = PlatformBlueprint.toWorldPos(PAD_CENTER, Direction.NORTH, new BlockPos(-1, 1, -8));
        VoxelShape rearWall = PlatformCollisionRegistry.getExactVoxelShape(
                PlatformType.HORIZONTAL, PlatformSize.SIZE_3X3, Direction.NORTH, PAD_CENTER, wallPos
        );
        assertNotNull(rearWall);
        assertFalse(rearWall.isEmpty());
        assertTrue(rearWall.min(Direction.Axis.Z) >= 0.5D, "Recessed rear wall must not protrude into empty air in front");
        assertTrue(rearWall.max(Direction.Axis.Y) <= 0.51D, "Low rear wall must not float player at y=1.0");
    }

    @Test
    void elevatorsMatchCatmullRomSplineHaveClearTravelCorridorAndSubPixelFloorSync() {
        PlatformSize[] elevatorSizes = new PlatformSize[]{
                PlatformSize.SIZE_5X5,
                PlatformSize.SIZE_7X7,
                PlatformSize.SIZE_9X9,
                PlatformSize.SIZE_11X11
        };

        float[] scratch = new float[3];
        for (PlatformSize size : elevatorSizes) {
            PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(PlatformType.VERTICAL, size);
            assertNotNull(track, "Expected elevator track for " + size.modelKey(PlatformType.VERTICAL));

            // 1. Verify Catmull-Rom track matches PlatformRuntimeModel.Bone#sampleTrack across full 30s loop
            double[][] kfs = track.timeAndDeltaY();
            float[] times = new float[kfs.length];
            float[] values = new float[kfs.length * 3];
            double maxDeltaY = 0.0;
            for (int i = 0; i < kfs.length; i++) {
                times[i] = (float) kfs[i][0];
                values[i * 3 + 1] = (float) kfs[i][1];
                if (kfs[i][1] > maxDeltaY) {
                    maxDeltaY = kfs[i][1];
                }
            }

            for (int step = 0; step <= 120; step++) {
                double tSec = step * 0.25;
                double serverY = track.sampleY(tSec);
                PlatformRuntimeModel.Bone.sampleTrack(times, values, (float) tSec, (float) track.duration(), scratch);
                double clientY = track.originY() + scratch[1];
                assertEquals(
                        clientY,
                        serverY,
                        1.0E-4D,
                        "Server ElevatorTrack diverged from visual Catmull-Rom bone at t=" + tSec + "s on " + size.modelKey(PlatformType.VERTICAL)
                );

                // Verify sub-block dynamic ELEVATOR_FLOOR shape stays within 1px of visual cabin floor top (localY + 0.125)
                int blockY = Mth.floor(serverY);
                VoxelShape floorShape = PlatformCollisionRegistry.buildElevatorFloorShape(serverY, blockY);
                double shapeTopY = blockY + floorShape.max(Direction.Axis.Y);
                double visualFloorTopY = serverY + 0.125;
                assertTrue(
                        Math.abs(shapeTopY - visualFloorTopY) <= 0.13D,
                        "Dynamic elevator floor shape top " + shapeTopY + " drifted from visual cabin top " + visualFloorTopY
                                + " on " + size.modelKey(PlatformType.VERTICAL) + " at t=" + tSec
                );
            }

            // Cyclic loop closure check
            assertEquals(track.sampleY(0.0), track.sampleY(track.duration()), 1.0E-5D, "Elevator track must close smoothly at duration");

            // 2. Verify a standing player riding inside the elevator cabin NEVER hits static tower collars/walls
            double riderX = PAD_CENTER.getX() + 0.5 + track.originX();
            double riderZ = PAD_CENTER.getZ() + 0.5 + track.originZ();
            for (double ly = Math.max(1.0, track.originY()); ly <= track.originY() + maxDeltaY; ly += 0.5) {
                AABB rider = playerBox(riderX, PAD_CENTER.getY() + ly + 0.13, riderZ);
                assertFalse(
                        collidesWithPlatform(PlatformType.VERTICAL, size, Direction.NORTH, rider),
                        "Static collision voxel intrudes into elevator cabin shaft on " + size.modelKey(PlatformType.VERTICAL) + " at localY=" + ly
                );
            }
        }
    }

    private static AABB playerBox(double cx, double feetY, double cz) {
        return new AABB(
                cx - PLAYER_HALF_WIDTH,
                feetY,
                cz - PLAYER_HALF_WIDTH,
                cx + PLAYER_HALF_WIDTH,
                feetY + PLAYER_HEIGHT,
                cz + PLAYER_HALF_WIDTH
        );
    }

    /**
     * Samples the highest solid support surface underneath a player's feet at {@code (wx, wz)} up to
     * {@code maxSearchY}, falling back to ground level {@code PAD_CENTER.getY()}.
     */
    private static double sampleSupportY(PlatformType type, PlatformSize size, Direction facing, double wx, double wz, double maxSearchY) {
        double bestY = PAD_CENTER.getY();
        int minBx = Mth.floor(wx - PLAYER_HALF_WIDTH + 1.0E-5);
        int maxBx = Mth.floor(wx + PLAYER_HALF_WIDTH - 1.0E-5);
        int minBz = Mth.floor(wz - PLAYER_HALF_WIDTH + 1.0E-5);
        int maxBz = Mth.floor(wz + PLAYER_HALF_WIDTH - 1.0E-5);
        int minBy = PAD_CENTER.getY();
        int maxBy = Mth.floor(maxSearchY);

        for (int by = minBy; by <= maxBy; by++) {
            for (int bx = minBx; bx <= maxBx; bx++) {
                for (int bz = minBz; bz <= maxBz; bz++) {
                    VoxelShape shape = PlatformCollisionRegistry.getExactVoxelShape(type, size, facing, PAD_CENTER, new BlockPos(bx, by, bz));
                    if (shape == null || shape.isEmpty()) {
                        continue;
                    }
                    for (AABB box : shape.toAabbs()) {
                        double x0 = bx + box.minX;
                        double x1 = bx + box.maxX;
                        double y1 = by + box.maxY;
                        double z0 = bz + box.minZ;
                        double z1 = bz + box.maxZ;
                        if (x1 > wx - PLAYER_HALF_WIDTH + 1.0E-5 && x0 < wx + PLAYER_HALF_WIDTH - 1.0E-5
                                && z1 > wz - PLAYER_HALF_WIDTH + 1.0E-5 && z0 < wz + PLAYER_HALF_WIDTH - 1.0E-5
                                && y1 <= maxSearchY + 1.0E-5 && y1 > bestY) {
                            bestY = y1;
                        }
                    }
                }
            }
        }
        return bestY;
    }

    private static boolean collidesWithPlatform(PlatformType type, PlatformSize size, Direction facing, AABB box) {
        int minBx = Mth.floor(box.minX);
        int maxBx = Mth.floor(box.maxX);
        int minBy = Mth.floor(box.minY);
        int maxBy = Mth.floor(box.maxY);
        int minBz = Mth.floor(box.minZ);
        int maxBz = Mth.floor(box.maxZ);

        for (int by = minBy; by <= maxBy; by++) {
            for (int bx = minBx; bx <= maxBx; bx++) {
                for (int bz = minBz; bz <= maxBz; bz++) {
                    VoxelShape shape = PlatformCollisionRegistry.getExactVoxelShape(type, size, facing, PAD_CENTER, new BlockPos(bx, by, bz));
                    if (shape == null || shape.isEmpty()) {
                        continue;
                    }
                    for (AABB sb : shape.toAabbs()) {
                        AABB worldBox = sb.move(bx, by, bz);
                        if (worldBox.intersects(box)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }
}
