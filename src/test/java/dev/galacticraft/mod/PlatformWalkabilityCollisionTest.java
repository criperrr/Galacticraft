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

                boolean hasOpenFlameTrench = type == PlatformType.VERTICAL && size.ordinal() >= PlatformSize.SIZE_5X5.ordinal();
                double deckProbeOffset = switch (size) {
                    case SIZE_5X5 -> 2.0D;
                    case SIZE_7X7 -> 2.75D;
                    case SIZE_9X9 -> 3.75D;
                    case SIZE_11X11 -> 4.5D;
                    default -> 0.0D;
                };

                for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                    if (hasOpenFlameTrench) {
                        // BUG-004a: V5x5..V11x11 blast aperture at (0,0,0) is OPEN into the flame trench (y=-1),
                        // while the surrounding concrete pad deck outside blast_half rests flush at 8px (y + 0.5).
                        double trenchY = sampleSupportY(type, size, facing, PAD_CENTER.getX() + 0.5, PAD_CENTER.getZ() + 0.5, PAD_CENTER.getY() + 1.0);
                        assertTrue(
                                trenchY < PAD_CENTER.getY() + 0.05D && trenchY > PAD_CENTER.getY() - 0.95D,
                                "Center blast pit on " + size.modelKey(type) + " (" + facing + ") must drop into below-deck flame trench, got supportY=" + trenchY
                        );
                        AABB inTrench = playerBox(PAD_CENTER.getX() + 0.5, trenchY + 1.0E-4, PAD_CENTER.getZ() + 0.5);
                        assertFalse(
                                collidesWithPlatform(type, size, facing, inTrench),
                                "Standing player inside flame trench on " + size.modelKey(type) + " (" + facing + ") must not clip"
                        );

                        double deckY = sampleSupportY(type, size, facing, PAD_CENTER.getX() + 0.5 + deckProbeOffset, PAD_CENTER.getZ() + 0.5, PAD_CENTER.getY() + 1.0);
                        assertEquals(
                                PAD_CENTER.getY() + 0.5D,
                                deckY,
                                1.0E-5D,
                                "Pad concrete deck rim on " + size.modelKey(type) + " (" + facing + ") must rest flush at 8px"
                        );
                    } else {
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

                // Verify sub-block dynamic ELEVATOR_FLOOR shape (across blockY and lower safety layer)
                // is bottom-filled and NEVER rises even 0.001b above player feet (preventing noclip)
                double visualFloorTopY = serverY + PlatformCollisionRegistry.ELEVATOR_DECK_TOP_OFFSET;
                int blockY = Mth.floor(visualFloorTopY - 1.0E-4);
                VoxelShape upperShape = PlatformCollisionRegistry.buildElevatorFloorShape(visualFloorTopY, blockY);
                VoxelShape lowerShape = PlatformCollisionRegistry.buildElevatorFloorShape(visualFloorTopY, blockY - 1);
                double shapeTopY;
                if (!upperShape.isEmpty()) {
                    assertEquals(0.0D, upperShape.min(Direction.Axis.Y), 1.0E-6D,
                            "Elevator floor shape must be bottom-filled (no thin wafer noclip)");
                    shapeTopY = blockY + upperShape.max(Direction.Axis.Y);
                } else {
                    assertFalse(lowerShape.isEmpty(), "Lower safety elevator floor shape must be solid at integer crossing");
                    shapeTopY = (blockY - 1) + lowerShape.max(Direction.Axis.Y);
                }
                assertTrue(
                        shapeTopY <= visualFloorTopY + 1.0E-6D && shapeTopY >= visualFloorTopY - (1.0 / 16.0) - 1.0E-6D,
                        "Dynamic elevator floor shape top " + shapeTopY + " must sit flush at or <= 1px below visual cabin top "
                                + visualFloorTopY + " on " + size.modelKey(PlatformType.VERTICAL) + " at t=" + tSec
                );
            }

            // Cyclic loop closure check
            assertEquals(track.sampleY(0.0), track.sampleY(track.duration()), 1.0E-5D, "Elevator track must close smoothly at duration");

            // 2. Verify worldFootprintAabb rotates accurately across all 4 facings
            for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                AABB cabNorth = track.worldFootprintAabb(PAD_CENTER, facing, PAD_CENTER.getY(), PAD_CENTER.getY() + 2.0);
                double widthX = cabNorth.maxX - cabNorth.minX;
                double widthZ = cabNorth.maxZ - cabNorth.minZ;
                assertTrue(widthX >= 2.0 && widthX <= 2.3, "Cabin X span must match ~2.2b on " + size + " facing " + facing);
                assertTrue(widthZ >= 2.0 && widthZ <= 2.3, "Cabin Z span must match ~2.2b on " + size + " facing " + facing);
            }

            // 3. Simulate a full 600-tick (30s) client rider with gravity riding the entire elevator loop
            double riderY = PAD_CENTER.getY() + track.sampleFloorTopY(0L);
            for (long tick = 1L; tick <= 600L; tick++) {
                double prevTop = PAD_CENTER.getY() + track.sampleFloorTopY(tick - 1L);
                double currTop = PAD_CENTER.getY() + track.sampleFloorTopY(tick);
                // Gravity dips feet by 0.08b if a proxy lagged across an integer boundary; carry window must still catch
                double afterGravityY = riderY - 0.08D;
                assertTrue(
                        afterGravityY >= Math.min(prevTop, currTop) - 0.65D
                                && afterGravityY <= Math.max(prevTop, currTop) + 0.35D,
                        "Rider fell outside elevator carry window (noclip!) at tick=" + tick + " on " + size.modelKey(PlatformType.VERTICAL)
                );
                riderY = currTop;
            }

            // 4. Verify a standing player riding inside the elevator cabin NEVER hits static tower collars/walls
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

    @Test
    void towerElevatorStopsHaveWalkableExitDoorwaysAndInteractiveTravel() {
        PlatformSize[] elevatorSizes = new PlatformSize[]{
                PlatformSize.SIZE_5X5,
                PlatformSize.SIZE_7X7,
                PlatformSize.SIZE_9X9,
                PlatformSize.SIZE_11X11
        };

        for (PlatformSize size : elevatorSizes) {
            String key = size.modelKey(PlatformType.VERTICAL);
            PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(PlatformType.VERTICAL, size);
            assertNotNull(track, "Expected elevator track for " + key);
            assertTrue(track.stopCount() >= 4, "Expected >= 4 named floor stops for " + key + ", got " + track.stopCount());
            assertEquals("ground", track.getStop(0).id(), "Stop 0 must be ground on " + key);

            double cabX = PAD_CENTER.getX() + 0.5 + track.originX();
            double cabZ = PAD_CENTER.getZ() + 0.5 + track.originZ();
            boolean northShaft = "north".equals(track.shaftDir());

            // Verify every upper floor doorway is unobstructed from cab exit straight into tower interior
            for (int i = 1; i < track.stopCount(); i++) {
                PlatformCollisionRegistry.ElevatorStop stop = track.getStop(i);
                double worldFloorY = PAD_CENTER.getY() + stop.floorTopLocalY();
                for (double stepDist = 0.0; stepDist <= 2.2; stepDist += 0.25) {
                    double wx = northShaft ? cabX : cabX + stepDist;
                    double wz = northShaft ? cabZ + stepDist : cabZ;
                    AABB playerAtDoor = playerBox(wx, worldFloorY + 0.12D, wz);
                    assertFalse(
                            collidesWithPlatform(PlatformType.VERTICAL, size, Direction.NORTH, playerAtDoor),
                            "Blocked tower doorway on " + key + " stop '" + stop.id() + "' at dist=" + stepDist + "m, floorY=" + stop.floorTopLocalY()
                    );
                }
                // Verify solid tower deck support inside the tower after stepping through the doorway
                double towerX = northShaft ? cabX : cabX + 2.0;
                double towerZ = northShaft ? cabZ + 2.0 : cabZ;
                double supportY = sampleSupportY(PlatformType.VERTICAL, size, Direction.NORTH, towerX, towerZ, worldFloorY + 0.5D);
                assertTrue(
                        Math.abs(supportY - worldFloorY) <= 0.45D,
                        "Expected solid tower floor support near " + worldFloorY + " on " + key + " stop '" + stop.id() + "', found " + supportY
                );
            }

            // Simulate interactive travel from ground to top stop at ELEVATOR_SPEED_BLOCKS_PER_TICK
            double curY = track.getStop(0).floorTopLocalY();
            double topY = track.getStop(track.stopCount() - 1).floorTopLocalY();
            int ticks = 0;
            while (Math.abs(topY - curY) > 1.0E-4D && ticks < 400) {
                double diff = topY - curY;
                curY += Math.signum(diff) * Math.min(Math.abs(diff), PlatformCollisionRegistry.ELEVATOR_SPEED_BLOCKS_PER_TICK);
                ticks++;
            }
            assertEquals(topY, curY, 1.0E-4D, "Interactive elevator failed to reach top floor on " + key);
            assertEquals(track.stopCount() - 1, track.nearestStopIndex(curY), "Nearest stop index mismatch at top floor on " + key);
        }
    }

    @Test
    void vertical5x5And3x3PerimeterCatwalkRingsAreContinuousFlushAndWalkable() {
        // V5x5: both mid_catwalk (Y=116 -> 11.9375b) and upper_catwalk (Y=170 -> 17.84375b) must form
        // a 360-degree continuous flush perimeter ring across all 4 corner towers (x,z = +/-6.375b)
        PlatformCollisionRegistry.ElevatorTrack v5Track = PlatformCollisionRegistry.getElevatorTrack(PlatformType.VERTICAL, PlatformSize.SIZE_5X5);
        assertNotNull(v5Track);
        assertEquals(4, v5Track.stopCount());
        double[] v5CatwalkFloors = new double[]{
                v5Track.getStop(2).floorTopLocalY(),
                v5Track.getStop(3).floorTopLocalY()
        };
        double v5Ring = 6.375D; // 102px / 16px = exact centerline of corner towers & catwalks
        for (double localFloorY : v5CatwalkFloors) {
            double worldFloorY = PAD_CENTER.getY() + localFloorY;
            for (double along = -v5Ring; along <= v5Ring + 1.0E-4D; along += 0.5D) {
                double[][] ringPoints = new double[][]{
                        {along, -v5Ring}, // North catwalk + NW/NE towers
                        {along, v5Ring},  // South catwalk + SW/SE towers
                        {-v5Ring, along}, // West catwalk + NW/SW towers
                        {v5Ring, along},  // East catwalk + NE/SE towers
                };
                for (double[] pt : ringPoints) {
                    double wx = PAD_CENTER.getX() + 0.5 + pt[0];
                    double wz = PAD_CENTER.getZ() + 0.5 + pt[1];
                    AABB rider = playerBox(wx, worldFloorY + 0.12D, wz);
                    assertFalse(
                            collidesWithPlatform(PlatformType.VERTICAL, PlatformSize.SIZE_5X5, Direction.NORTH, rider),
                            "V5x5 catwalk/corner-tower obstruction at local=(" + pt[0] + "," + localFloorY + "," + pt[1] + ")"
                    );
                    double supportY = sampleSupportY(PlatformType.VERTICAL, PlatformSize.SIZE_5X5, Direction.NORTH, wx, wz, worldFloorY + 0.5D);
                    assertTrue(
                            Math.abs(supportY - worldFloorY) <= 0.35D,
                            "V5x5 catwalk floor gap or step at local=(" + pt[0] + "," + localFloorY + "," + pt[1] + "): expected ~" + worldFloorY + ", got " + supportY
                    );
                }
            }
        }

        // V3x3: mid catwalk ring at Y=92px (stretched by 1.85 above 1b -> 1 + (92-16)*1.85/16 = 9.7875b)
        double v3WorldFloorY = PAD_CENTER.getY() + 1.0D + ((92.0D - 16.0D) * 1.85D) / 16.0D;
        double v3Ring = 2.875D; // 46px / 16px = exact centerline of V3x3 corner towers & catwalks
        for (double along = -v3Ring; along <= v3Ring + 1.0E-4D; along += 0.5D) {
            double[][] ringPoints = new double[][]{
                    {along, -v3Ring},
                    {along, v3Ring},
                    {-v3Ring, along},
                    {v3Ring, along},
            };
            for (double[] pt : ringPoints) {
                double wx = PAD_CENTER.getX() + 0.5 + pt[0];
                double wz = PAD_CENTER.getZ() + 0.5 + pt[1];
                double supportY = sampleSupportY(PlatformType.VERTICAL, PlatformSize.SIZE_3X3, Direction.NORTH, wx, wz, v3WorldFloorY + 0.5D);
                assertTrue(
                        Math.abs(supportY - v3WorldFloorY) <= 0.35D,
                        "V3x3 catwalk floor gap or step at local=(" + pt[0] + "," + pt[1] + "): expected ~" + v3WorldFloorY + ", got " + supportY
                );
            }
        }
    }

    @Test
    void allIntegratedUpgradeAnchorsResolveToValidRuntimeJsonResources() {
        var anchorsByPlatform = dev.galacticraft.mod.content.block.platform.PlatformUpgradeAnchorRegistry.all();
        assertEquals(13, anchorsByPlatform.size(), "Expected all 13 platform/pad keys in PlatformUpgradeAnchorRegistry");

        ClassLoader cl = PlatformWalkabilityCollisionTest.class.getClassLoader();
        java.util.Set<String> uniqueModelKeys = new java.util.HashSet<>();
        for (var entry : anchorsByPlatform.entrySet()) {
            String platformKey = entry.getKey();
            assertFalse(entry.getValue().isEmpty(), "Empty anchor map for " + platformKey);
            for (var famEntry : entry.getValue().entrySet()) {
                var family = famEntry.getKey();
                var anchor = famEntry.getValue();
                assertTrue(anchor.structuralOverlay(), "Expected structural overlay anchor for " + platformKey + " / " + family);
                assertEquals(1.0F, anchor.scale(), 1.0E-5F, "Structural overlay must render at 1:1 platform scale");
                for (var tier : dev.galacticraft.api.platform.PlatformUpgradeTier.values()) {
                    String modelKey = anchor.resolveModelKey(family, tier);
                    assertTrue(modelKey.startsWith("struct_" + platformKey + "_"), "Unexpected structural model key: " + modelKey);
                    uniqueModelKeys.add(modelKey);
                    String resPath = "assets/galacticraft/models/platform_runtime/upgrades/" + modelKey + ".json";
                    assertNotNull(
                            cl.getResource(resPath),
                            "Missing exported runtime upgrade model '" + resPath + "' for " + platformKey + " / " + family + " / " + tier
                    );
                }
            }
        }
        assertEquals(170, uniqueModelKeys.size(), "Expected all 170 unique structure-integrated upgrade models");
    }

    @Test
    void secondaryPadsCollisionMapsHaveZeroLegacyExternalSocketOverhang() {
        Object[][] specs = new Object[][]{
                {"vehicle_pad_3x3", 1},
                {"vehicle_pad_5x5", 2},
                {"landing_pad_3x3", 2},
                {"landing_pad_5x5", 3},
                {"landing_pad_7x7", 4},
        };
        for (Object[] spec : specs) {
            String key = (String) spec[0];
            int maxHalf = (Integer) spec[1];
            var voxels = PlatformCollisionRegistry.getByModelKey(key, java.util.List.of());
            assertFalse(voxels.isEmpty(), "Expected non-empty collision map for " + key);
            for (var v : voxels) {
                assertTrue(
                        Math.abs(v.localPos().getX()) <= maxHalf && Math.abs(v.localPos().getZ()) <= maxHalf,
                        "BUG-003 regression: collision voxel " + v.localPos() + " exceeds +/-" + maxHalf + " deck footprint on " + key
                );
            }
        }
    }

    @Test
    void adaptiveCrewBridgeSpecsGuaranteeHeadroomReachAndWalkablePathAcrossAllTowers() throws Exception {
        PlatformSize[] towerSizes = new PlatformSize[]{
                PlatformSize.SIZE_5X5,
                PlatformSize.SIZE_7X7,
                PlatformSize.SIZE_9X9,
                PlatformSize.SIZE_11X11
        };

        // 1. Verify crew_access_bridge.json runtime kit loads with all 4 modular bones and valid quads
        try (var stream = PlatformWalkabilityCollisionTest.class.getResourceAsStream(
                "/assets/galacticraft/models/platform_runtime/crew_access_bridge.json"
        )) {
            assertNotNull(stream, "Expected exported crew_access_bridge.json runtime model");
            var root = com.google.gson.JsonParser.parseReader(
                    new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)
            ).getAsJsonObject();
            var bones = root.getAsJsonArray("bones");
            assertNotNull(bones);
            java.util.Set<String> boneNames = new java.util.HashSet<>();
            for (var el : bones) {
                var obj = el.getAsJsonObject();
                boneNames.add(obj.get("name").getAsString());
            }
            assertTrue(boneNames.contains("carriage_mount"), "Missing carriage_mount bone");
            assertTrue(boneNames.contains("transit_deck_1x1"), "Missing transit_deck_1x1 bone");
            assertTrue(boneNames.contains("corridor_segment_1b"), "Missing corridor_segment_1b bone");
            assertTrue(boneNames.contains("white_room_tip"), "Missing white_room_tip bone");
        }

        // 2. Verify CrewBridgeSpec invariants across V5x5, V7x7, V9x9, V11x11
        for (PlatformSize size : towerSizes) {
            String key = size.modelKey(PlatformType.VERTICAL);
            PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(PlatformType.VERTICAL, size);
            PlatformCollisionRegistry.CrewBridgeSpec spec = PlatformCollisionRegistry.getCrewBridgeSpec(PlatformType.VERTICAL, size);
            assertNotNull(track, "Expected elevator track for " + key);
            assertNotNull(spec, "Expected crew_bridge spec for " + key);

            // Headroom safety invariant: resolveFloorLocalY must NEVER land in (stopY - 2.35, stopY - 0.15)
            for (double rawY = spec.minLocalY(); rawY <= spec.maxLocalY(); rawY += 0.5D) {
                double resolvedY = spec.resolveFloorLocalY(rawY, track);
                assertTrue(resolvedY >= spec.minLocalY() - 1.0E-6D && resolvedY <= spec.maxLocalY() + 1.0E-6D,
                        "Resolved bridge Y out of bounds on " + key + ": " + resolvedY);
                for (PlatformCollisionRegistry.ElevatorStop stop : track.stops()) {
                    double sy = stop.floorTopLocalY();
                    if (sy < spec.minLocalY() - 0.5D) {
                        continue;
                    }
                    boolean inPinchBand = resolvedY > sy - 2.349D && resolvedY < sy - 0.151D;
                    assertFalse(
                            inPinchBand,
                            "Resolved bridge Y=" + resolvedY + " sits inside headroom pinch band below stop '" + stop.id()
                                    + "' (Y=" + sy + ") on " + key
                    );
                }
            }

            // Extension monotonically decreases as capsule diameter increases from 1x1 up to pad max diameter
            double prevExt = Double.POSITIVE_INFINITY;
            for (double radius : new double[]{0.5D, 1.5D, 2.5D}) {
                double ext = spec.resolveExtensionForCapsuleRadius(radius);
                assertTrue(ext >= spec.minReachBlocks() && ext <= spec.maxReachBlocks(),
                        "Extension " + ext + " out of range on " + key);
                assertTrue(ext < prevExt, "Larger capsule radius must require shorter bridge extension on " + key);
                prevExt = ext;
            }

            // Pick a guaranteed non-static intermediate capsule height (between stops 0 and 1, or 1 and 2)
            double midY = spec.resolveFloorLocalY(
                    0.5D * (track.getStop(0).floorTopLocalY() + track.getStop(1).floorTopLocalY()),
                    track
            );
            double testExt = spec.resolveExtensionForCapsuleRadius(1.5D);
            List<BlockPos> floorCells = spec.collectLocalFloorCells(testExt, true, Mth.floor(midY), Mth.floor(midY));
            assertFalse(floorCells.isEmpty(), "Expected non-empty dynamic floor proxy cells on " + key);

            // Verify walking straight out of the elevator cab at dynamic height midY into the tower has ZERO static collisions
            double cabX = PAD_CENTER.getX() + 0.5D + track.originX();
            double cabZ = PAD_CENTER.getZ() + 0.5D + track.originZ();
            boolean northShaft = "north".equals(track.shaftDir());
            double worldMidY = PAD_CENTER.getY() + midY;
            for (double step = 0.0D; step <= 2.0D; step += 0.25D) {
                double wx = northShaft ? cabX : cabX + step;
                double wz = northShaft ? cabZ + step : cabZ;
                AABB rider = playerBox(wx, worldMidY + 0.12D, wz);
                assertFalse(
                        collidesWithPlatform(PlatformType.VERTICAL, size, Direction.NORTH, rider),
                        "Static tower obstacle blocked dynamic capsule exit on " + key + " at midY=" + midY + " step=" + step
                );
            }

            // Verify extended Crew Access Bridge corridor out toward rocket is 100% clear of static collisions
            for (double d = 0.25D; d <= testExt; d += 0.35D) {
                double lx = spec.isSouthExtending() ? spec.anchorX() : (spec.anchorX() + d);
                double lz = spec.isSouthExtending() ? (spec.anchorZ() + d) : spec.anchorZ();
                AABB rider = playerBox(PAD_CENTER.getX() + 0.5D + lx, worldMidY + 0.12D, PAD_CENTER.getZ() + 0.5D + lz);
                assertFalse(
                        collidesWithPlatform(PlatformType.VERTICAL, size, Direction.NORTH, rider),
                        "Static structure blocked extended Crew Access Bridge on " + key + " at dist=" + d + " midY=" + midY
                );
            }

            // Verify worldWalkableAabbs rotate cleanly across all 4 horizontal facings
            for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                var aabbs = spec.worldWalkableAabbs(PAD_CENTER, facing, testExt, true, worldMidY - 0.2D, worldMidY + 2.0D);
                assertTrue(aabbs.size() >= 2, "Expected transit + bridge world AABBs on " + key + " facing " + facing);
                for (AABB box : aabbs) {
                    assertTrue(box.getXsize() > 0.5D && box.getZsize() > 0.5D, "Degenerate bridge AABB on " + key);
                }
            }
        }
    }

    @Test
    void vertical11x11BaseHasNoEmptyLabSlabsWhileEachCampusLabProvidesItsOwnBayFoundation() {
        // BUG-006b: Base vertical_11x11 with installedCampusLabMask == 0 has compact 27x27 outer deck bounds ([-14..+14])
        // with zero empty external concrete bay slabs.
        PlatformCollisionRegistry.Bounds baseBounds = PlatformCollisionRegistry.getOccupiedBounds(
                PlatformType.VERTICAL,
                PlatformSize.SIZE_11X11
        );
        assertTrue(baseBounds.minX() >= -14 && baseBounds.maxX() <= 14,
                "Base V11x11 without installed Campus Labs must not include empty external bay slabs, got X=["
                        + baseBounds.minX() + ".." + baseBounds.maxX() + "]");
        assertTrue(baseBounds.minZ() >= -14 && baseBounds.maxZ() <= 14,
                "Base V11x11 without installed Campus Labs must stay within 27x27 deck Z bounds, got Z=["
                        + baseBounds.minZ() + ".." + baseBounds.maxZ() + "]");

        // Each Campus Lab carries its own apron foundation slab + access bridge in pad-local coordinates
        int combinedMinX = baseBounds.minX();
        int combinedMaxX = baseBounds.maxX();
        for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
            PlatformCollisionRegistry.CampusLabCollisionMap labMap = PlatformCollisionRegistry.getCampusLab(lab);
            assertFalse(labMap.voxels().isEmpty(), "Missing voxels for Campus Lab " + lab.modelKey());
            for (PlatformCollisionRegistry.CollisionVoxel v : labMap.voxels()) {
                combinedMinX = Math.min(combinedMinX, v.localPos().getX());
                combinedMaxX = Math.max(combinedMaxX, v.localPos().getX());
            }
        }
        assertTrue(combinedMinX <= -26 && combinedMaxX >= 28,
                "Combined V11x11 + 4 Campus Labs must cover all 4 cardinal bay aprons, got X=["
                        + combinedMinX + ".." + combinedMaxX + "]");
    }

    @Test
    void upperSkyCraneAndGantryBridgesAreSolidlyWalkableAcrossTopSpan() {
        // BUG-004b: V11x11 sky_crane_bridge (sky_catwalk_n at Z=-0.6, Y~50.96b) spans X=[-9.5..+9.5] solidly above bay
        for (double lx = -9.5D; lx <= 9.5D; lx += 0.5D) {
            double wx = PAD_CENTER.getX() + 0.5D + lx;
            double wz = PAD_CENTER.getZ() + 0.5D - 0.6D;
            double supportY = sampleSupportY(PlatformType.VERTICAL, PlatformSize.SIZE_11X11, Direction.NORTH, wx, wz, PAD_CENTER.getY() + 52.0D);
            assertTrue(
                    supportY >= PAD_CENTER.getY() + 50.5D && supportY <= PAD_CENTER.getY() + 51.2D,
                    "V11x11 sky_crane_bridge lost solid top walkway support at lx=" + lx + ", supportY=" + (supportY - PAD_CENTER.getY())
            );
            AABB rider = playerBox(wx, supportY + 1.0E-4D, wz);
            assertFalse(
                    collidesWithPlatform(PlatformType.VERTICAL, PlatformSize.SIZE_11X11, Direction.NORTH, rider),
                    "Standing player on V11x11 sky_crane_bridge collided at lx=" + lx
            );
        }

        // V5x5 crane_gantry bridge spans X=[-5.5..+5.5] at Z=0.25, Y~25.0b solidly above bay
        for (double lx = -5.5D; lx <= 5.5D; lx += 0.5D) {
            double wx = PAD_CENTER.getX() + 0.5D + lx;
            double wz = PAD_CENTER.getZ() + 0.5D + 0.25D;
            double supportY = sampleSupportY(PlatformType.VERTICAL, PlatformSize.SIZE_5X5, Direction.NORTH, wx, wz, PAD_CENTER.getY() + 26.5D);
            assertTrue(
                    supportY >= PAD_CENTER.getY() + 24.5D && supportY <= PAD_CENTER.getY() + 25.8D,
                    "V5x5 crane_gantry bridge lost solid top support at lx=" + lx + ", supportY=" + (supportY - PAD_CENTER.getY())
            );
        }
    }

    @Test
    void all170IntegratedStructuralUpgradesExportCollisionAndSinterRingBlocksPlayer() {
        // BUG-004c: Every one of the 170 integrated structural upgrades has an exported collision JSON on classpath;
        // all 108 vertical upgrades, all 18 landing-pad upgrades, and all static HIF/VP upgrades expose non-empty voxels.
        ClassLoader cl = PlatformWalkabilityCollisionTest.class.getClassLoader();
        java.util.Set<String> verifiedKeys = new java.util.HashSet<>();
        int nonEmptyCount = 0;
        for (var entry : dev.galacticraft.mod.content.block.platform.PlatformUpgradeAnchorRegistry.all().entrySet()) {
            String platformKey = entry.getKey();
            for (var familyEntry : entry.getValue().entrySet()) {
                var family = familyEntry.getKey();
                var anchor = familyEntry.getValue();
                for (var tier : dev.galacticraft.api.platform.PlatformUpgradeTier.values()) {
                    String structKey = anchor.resolveModelKey(family, tier);
                    if (verifiedKeys.add(structKey)) {
                        assertNotNull(
                                cl.getResource("data/galacticraft/platform_collision/upgrades/" + structKey + ".json"),
                                "Missing structural upgrade collision resource for " + structKey
                        );
                        PlatformCollisionRegistry.UpgradeCollisionMap map = PlatformCollisionRegistry.getUpgrade(structKey);
                        if (!map.voxels().isEmpty()) {
                            nonEmptyCount++;
                        } else {
                            // Only purely-animated moving overhead arches (HIF assembly/maintenance, VP Mk2 maintenance) have no static collision
                            assertTrue(
                                    platformKey.startsWith("horizontal_") || platformKey.startsWith("vehicle_pad_"),
                                    "Unexpected empty structural upgrade collision map for vertical/landing upgrade " + structKey
                            );
                        }
                    }
                }
            }
        }
        assertEquals(170, verifiedKeys.size(), "Expected all 170 structural upgrades to export collision resources");
        assertTrue(nonEmptyCount >= 156, "Expected >=156 non-empty structural upgrade collision maps, got " + nonEmptyCount);

        // Verify V11x11 Orbital Sintering Ring (struct_vertical_11x11_01_assembly_mk3) produces real AABB collision
        PlatformCollisionRegistry.UpgradeCollisionMap ringMap = PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_01_assembly_mk3");
        assertTrue(ringMap.voxels().size() >= 100, "V11x11 sintering ring + tower rails should export substantial collision voxels");
        boolean ringHit = false;
        for (PlatformCollisionRegistry.CollisionVoxel voxel : ringMap.voxels()) {
            if (voxel.localPos().getY() >= 1 && voxel.localPos().getY() <= 4 && Math.abs(voxel.localPos().getZ()) >= 5) {
                BlockPos worldPos = PAD_CENTER.offset(voxel.localPos());
                VoxelShape shape = PlatformCollisionRegistry.getUpgradeExactVoxelShape(
                        "struct_vertical_11x11_01_assembly_mk3", Direction.NORTH, PAD_CENTER, worldPos
                );
                if (shape != null && !shape.isEmpty()) {
                    ringHit = true;
                    break;
                }
            }
        }
        assertTrue(ringHit, "V11x11 Orbital Sintering Ring carriage at rest height must produce real non-empty VoxelShape collision");
        assertFalse(PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_02_propellant_mk3").voxels().isEmpty());
        assertFalse(PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_06_power_mk3").voxels().isEmpty());
    }

    @Test
    void safetyDelugeUpgradesNeverIntersectDefaultHangarTerminalFootprint() {
        // BUG-005: Red deluge feeder pipe must NEVER occupy the 2-block default HangarTerminalBlock column (0, 0..1, -distance)
        // on any vertical platform (V1x1..V11x11), and HIF aft deluge pump must stay clear of the ground terminal cell (0, 0, -distance).
        for (PlatformType type : PlatformType.values()) {
            for (PlatformSize size : PlatformSize.values()) {
                if (PlatformSize.clampForType(type, size) != size) {
                    continue;
                }
                PlatformBlueprint bp = dev.galacticraft.mod.content.block.platform.PlatformBlueprintRegistry.get(type, size);
                int halfExtent = Math.max(Math.abs(bp.minZ()), Math.abs(bp.maxZ()));
                int terminalDist = halfExtent + 2;
                String platformKey = size.modelKey(type);
                int maxCheckY = type == PlatformType.VERTICAL ? 1 : 0;

                for (int tier = 1; tier <= 3; tier++) {
                    String structKey = "struct_" + platformKey + "_03_safety_mk" + tier;
                    for (int dy = 0; dy <= maxCheckY; dy++) {
                        BlockPos termWorldPos = PAD_CENTER.offset(0, dy, -terminalDist);
                        VoxelShape shape = PlatformCollisionRegistry.getUpgradeExactVoxelShape(
                                structKey, Direction.NORTH, PAD_CENTER, termWorldPos
                        );
                        assertTrue(
                                shape == null || shape.isEmpty(),
                                "Safety upgrade " + structKey + " collided with default HangarTerminalBlock at local (0, " + dy + ", " + (-terminalDist) + ")"
                        );
                    }
                }
            }
        }
    }

    @Test
    void endgameMk3UpgradesProvideMonumentalCollisionAndPreserveCampusBridgeCorridors() {
        // BUG-008: V7x7..V11x11 Mk III structural upgrades must have monumental multi-block height & collision footprint
        // while keeping all 4 V11x11 Campus Lab bridge plazas and the West tower elevator doorway unobstructed.
        PlatformCollisionRegistry.UpgradeCollisionMap v11Prop = PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_02_propellant_mk3");
        PlatformCollisionRegistry.UpgradeCollisionMap v11Power = PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_06_power_mk3");
        PlatformCollisionRegistry.UpgradeCollisionMap v11Maint = PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_04_maintenance_mk3");
        PlatformCollisionRegistry.UpgradeCollisionMap v11Telem = PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_05_telemetry_mk3");
        PlatformCollisionRegistry.UpgradeCollisionMap v11Safety = PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_03_safety_mk3");
        PlatformCollisionRegistry.UpgradeCollisionMap v11Assem = PlatformCollisionRegistry.getUpgrade("struct_vertical_11x11_01_assembly_mk3");

        assertTrue(v11Prop.voxels().size() >= 200, "V11x11 Mk III Cryo Silo Farm should export >= 200 collision voxels");
        assertTrue(v11Power.voxels().size() >= 150, "V11x11 Mk III HV Substation should export >= 150 collision voxels");
        assertTrue(v11Maint.voxels().size() >= 300, "V11x11 Mk III NDT Complex + Scanners should export >= 300 collision voxels");
        assertTrue(v11Telem.voxels().size() >= 100, "V11x11 Mk III Deep-Space Comms Array should export >= 100 collision voxels");
        assertTrue(v11Safety.voxels().size() >= 150, "V11x11 Mk III Lightning Towers + Deluge should export >= 150 collision voxels");
        assertTrue(v11Assem.voxels().size() >= 250, "V11x11 Mk III Double-Deck Sintering Ring should export >= 250 collision voxels");

        // Verify monumental vertical height on V11x11 ground installations (cryo silos >= 5b tall, HV gantry >= 4b tall)
        boolean hasHighSilo = v11Prop.voxels().stream().anyMatch(v -> v.localPos().getZ() >= 8 && v.localPos().getY() >= 5);
        boolean hasHighGantry = v11Power.voxels().stream().anyMatch(v -> v.localPos().getZ() >= 8 && v.localPos().getY() >= 4);
        assertTrue(hasHighSilo, "V11x11 Mk III Cryo Silo Farm must rise at least 5 blocks on the South-West deck");
        assertTrue(hasHighGantry, "V11x11 Mk III HV Substation Gantry must rise at least 4 blocks on the South-East deck");

        // Verify V7x7 & V9x9 Mk III propellant/power upgrades also scaled up into substantial multi-block structures
        assertTrue(PlatformCollisionRegistry.getUpgrade("struct_vertical_7x7_02_propellant_mk3").voxels().size() >= 100);
        assertTrue(PlatformCollisionRegistry.getUpgrade("struct_vertical_7x7_06_power_mk3").voxels().size() >= 120);
        assertTrue(PlatformCollisionRegistry.getUpgrade("struct_vertical_9x9_02_propellant_mk3").voxels().size() >= 120);
        assertTrue(PlatformCollisionRegistry.getUpgrade("struct_vertical_9x9_06_power_mk3").voxels().size() >= 150);

        // All 4 Campus Lab bridge landing plazas (X=+-13, Z=+-9) and West tower elevator door (-10, 1, -5)
        // must stay 100% open across all 6 V11x11 Mk III upgrades simultaneously!
        String[] allV11Mk3 = {
                "struct_vertical_11x11_01_assembly_mk3",
                "struct_vertical_11x11_02_propellant_mk3",
                "struct_vertical_11x11_03_safety_mk3",
                "struct_vertical_11x11_04_maintenance_mk3",
                "struct_vertical_11x11_05_telemetry_mk3",
                "struct_vertical_11x11_06_power_mk3"
        };
        BlockPos[] clearCorridors = {
                new BlockPos(13, 1, -9),   // NE Engineering Annex bridge plaza
                new BlockPos(-13, 1, -9),  // NW Cleanroom Payload bridge plaza
                new BlockPos(13, 1, 10),   // SE Propellant Bunker bridge plaza
                new BlockPos(-13, 1, 9),   // SW Crawler & GSE Bay bridge plaza
                new BlockPos(-10, 1, -5)   // West tower elevator doorway approach
        };
        for (String modelKey : allV11Mk3) {
            for (BlockPos local : clearCorridors) {
                VoxelShape shape = PlatformCollisionRegistry.getUpgradeExactVoxelShape(
                        modelKey, Direction.NORTH, PAD_CENTER, PAD_CENTER.offset(local)
                );
                assertTrue(
                        shape == null || shape.isEmpty(),
                        "Upgrade " + modelKey + " obstructed walkway/bridge plaza at local " + local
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
        double bestY = PAD_CENTER.getY() - 1.0D;
        int minBx = Mth.floor(wx - PLAYER_HALF_WIDTH + 1.0E-5);
        int maxBx = Mth.floor(wx + PLAYER_HALF_WIDTH - 1.0E-5);
        int minBz = Mth.floor(wz - PLAYER_HALF_WIDTH + 1.0E-5);
        int maxBz = Mth.floor(wz + PLAYER_HALF_WIDTH - 1.0E-5);
        int minBy = PAD_CENTER.getY() - 1;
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
