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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.CampusLabType;
import dev.galacticraft.mod.content.block.platform.CampusLabWorkbenchType;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies Spec 2 Phase 1 invariants for all four walkable {@code vertical_11x11} Campus Labs:
 * 1024x1024 runtime visual assets (opaque + translucent + emissive + moving bones), lossless
 * sub-pixel walkability from the central pad across all four bridges into every laboratory,
 * and unique proxy resolution for all 12 physical workbenches and 12 exterior I/O ports.
 */
class CampusLabWalkabilityAndProxyTest {
    private static final BlockPos PAD_CENTER = new BlockPos(0, 64, 0);
    private static final double PLAYER_HALF_WIDTH = 0.28D;
    private static final double PLAYER_HEIGHT = 1.80D;
    private static final double MAX_AUTO_STEP = 0.60D;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void allFourCampusLabsExport1024pxVisualModelsWithEmissivesAndAnimations() throws Exception {
        for (CampusLabType lab : CampusLabType.values()) {
            String path = "assets/galacticraft/models/platform_runtime/campus_labs/" + lab.modelKey() + ".json";
            try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
                assertNotNull(stream, "Missing exported campus lab runtime model: " + path);
                JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                assertEquals(lab.modelKey(), root.get("id").getAsString());
                assertEquals(1024, root.get("tex_size").getAsInt(), "Campus lab must target 1024x1024 atlas: " + lab.modelKey());
                assertEquals("galacticraft:textures/platform/platform_atlas.png", root.get("texture").getAsString());

                JsonArray bones = root.getAsJsonArray("bones");
                assertNotNull(bones);
                assertTrue(bones.size() >= 3, "Expected static_structure + animated moving bones on " + lab.modelKey());

                int opaque = 0;
                int translucent = 0;
                int emissive = 0;
                int animatedBones = 0;
                for (JsonElement elem : bones) {
                    JsonObject bone = elem.getAsJsonObject();
                    opaque += bone.getAsJsonArray("opaque_quads").size();
                    translucent += bone.getAsJsonArray("translucent_quads").size();
                    emissive += bone.getAsJsonArray("emissive_quads").size();
                    if (!bone.getAsJsonArray("anim_pos").isEmpty() || !bone.getAsJsonArray("anim_rot").isEmpty()) {
                        animatedBones++;
                    }
                }
                assertTrue(opaque >= 2000, "Expected rich opaque geometry on " + lab.modelKey() + ", got " + opaque);
                assertTrue(translucent >= 20, "Expected glazed translucent windows on " + lab.modelKey() + ", got " + translucent);
                assertTrue(emissive >= 20, "Expected full-bright emissive accents/beacons on " + lab.modelKey() + ", got " + emissive);
                assertTrue(animatedBones >= 2, "Expected >=2 animated moving bones on " + lab.modelKey() + ", got " + animatedBones);
            }
        }
    }

    @Test
    void allTwelveWorkbenchesAndTwelveExternalIoPortsLoadUniquelyAcrossAllFacings() {
        Set<CampusLabWorkbenchType> seenWorkbenches = EnumSet.noneOf(CampusLabWorkbenchType.class);
        Set<BlockPos> seenIoPositions = new HashSet<>();

        for (CampusLabType lab : CampusLabType.values()) {
            PlatformCollisionRegistry.CampusLabCollisionMap map = PlatformCollisionRegistry.getCampusLab(lab);
            assertFalse(map.voxels().isEmpty(), "Empty collision voxels for " + lab.modelKey());
            assertEquals(3, map.workbenches().size(), "Expected exactly 3 workbenches in " + lab.modelKey());
            assertEquals(3, map.ioPorts().size(), "Expected exactly 3 external wall I/O ports in " + lab.modelKey());

            // Verify zero bogus (0,0,0) center-pad voxels leaked into campus lab maps
            for (PlatformCollisionRegistry.CollisionVoxel voxel : map.voxels()) {
                assertFalse(
                        voxel.localPos().getX() == 0 && voxel.localPos().getZ() == 0,
                        "Campus lab " + lab.modelKey() + " must not emit voxels at central rocket pad (0,*,0)"
                );
            }

            Set<String> portTypes = new HashSet<>();
            for (PlatformCollisionRegistry.CampusLabIoPortSpec port : map.ioPorts()) {
                portTypes.add(port.portType());
                assertTrue(seenIoPositions.add(port.localPos()), "Duplicate external I/O port position: " + port.localPos());
                // Outward neighbor cell of every exterior wall I/O port must be free for pipes/wires/hoppers
                BlockPos outward = port.localPos().relative(port.localOutwardFacing());
                VoxelShape outwardShape = PlatformCollisionRegistry.getCampusLabExactVoxelShape(
                        lab, Direction.NORTH, PAD_CENTER, PAD_CENTER.offset(outward)
                );
                assertTrue(
                        outwardShape == null || outwardShape.isEmpty(),
                        "External I/O port " + lab.modelKey() + "/" + port.portType()
                                + " outward cell " + outward + " is blocked by lab collision"
                );
            }
            assertEquals(Set.of("energy", "fluid", "item"), portTypes, "Missing I/O port type in " + lab.modelKey());

            for (PlatformCollisionRegistry.CampusLabWorkbenchZone wb : map.workbenches()) {
                assertTrue(seenWorkbenches.add(wb.type()), "Duplicate workbench registration: " + wb.type());
                assertFalse(wb.localVoxels().isEmpty(), "Workbench has no interaction voxels: " + wb.type());

                // At least one solid collision voxel of the workbench must resolve back to this exact workbench across all 4 facings
                for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                    int resolvedCount = 0;
                    for (BlockPos localVoxel : wb.localVoxels()) {
                        BlockPos worldVoxel = PlatformBlueprint.toWorldPos(PAD_CENTER, facing, localVoxel);
                        VoxelShape shape = PlatformCollisionRegistry.getCombinedVertical11x11Shape(
                                facing, PAD_CENTER, worldVoxel, CampusLabType.ALL_MASK
                        );
                        if (shape != null && !shape.isEmpty()) {
                            CampusLabWorkbenchType hit = PlatformCollisionRegistry.resolveCampusLabWorkbench(
                                    facing, PAD_CENTER, worldVoxel, CampusLabType.ALL_MASK
                            );
                            assertEquals(wb.type(), hit, "Wrong workbench hit for " + wb.type() + " facing " + facing);
                            resolvedCount++;
                        }
                    }
                    assertTrue(resolvedCount > 0, "Workbench " + wb.type() + " has no clickable solid proxies facing " + facing);
                }
            }

            // Guarantee pairwise separation (>= 2 blocks Chebyshev distance) so adjacent workbenches never conflict
            List<PlatformCollisionRegistry.CampusLabWorkbenchZone> zones = map.workbenches();
            for (int i = 0; i < zones.size(); i++) {
                for (int j = i + 1; j < zones.size(); j++) {
                    PlatformCollisionRegistry.CampusLabWorkbenchZone a = zones.get(i);
                    PlatformCollisionRegistry.CampusLabWorkbenchZone b = zones.get(j);
                    int minChebyshev = Integer.MAX_VALUE;
                    for (BlockPos pa : a.localVoxels()) {
                        for (BlockPos pb : b.localVoxels()) {
                            int dist = Math.max(Math.abs(pa.getX() - pb.getX()), Math.abs(pa.getZ() - pb.getZ()));
                            if (dist < minChebyshev) {
                                minChebyshev = dist;
                            }
                        }
                    }
                    assertTrue(
                            minChebyshev >= 2,
                            "Workbenches " + a.type() + " and " + b.type() + " in " + lab.modelKey()
                                    + " are too close (min XZ Chebyshev distance = " + minChebyshev + " blocks)"
                    );
                }
            }
        }
        assertEquals(12, seenWorkbenches.size(), "All 12 Campus Lab workbenches must be registered and clickable");
    }

    @Test
    void newlyCreatedTerminalHasZeroPreInstalledCampusLabs() {
        HangarTerminalBlockEntity terminal = new HangarTerminalBlockEntity(
                PAD_CENTER,
                GCBlocks.HANGAR_TERMINAL.defaultBlockState()
        );
        assertEquals(0, terminal.getInstalledCampusLabMask(), "Campus Labs must be constructible upgrades, not pre-installed");
        for (CampusLabType lab : CampusLabType.values()) {
            assertFalse(terminal.isCampusLabInstalled(lab), "Lab " + lab.modelKey() + " must start uninstalled");
        }
    }

    @Test
    void playerCanWalkFromCentralPadAcrossBridgesThroughOpenAirlocksToAllTwelveWorkbenches() {
        // Waypoint routes in vertical_11x11 pad-local coordinates (blocks relative to PAD_CENTER + (0.5, 0, 0.5))
        // Each route starts on the 27x27 main deck, crosses the cardinal bridge, steps up the entry stairs,
        // passes cleanly through the open 36x36 airlock portal, and reaches standing space at all 3 workbenches.

        // 1. NE Engineering Annex (origin=(20.25, 0.5, -9.0), rot_y=-90 -> local (x,z) maps to (20.25 - z, -9.0 + x))
        assertWalkableRoute("NE Engineering -> Hologram Rotunda, Tuning & Weibull", List.of(
                new double[]{12.5, -9.0},    // Main deck East edge
                new double[]{14.0, -9.0},    // NE Bridge
                new double[]{15.25, -9.0},   // Front entry steps & open 36x36 airlock
                new double[]{16.75, -9.0},   // Grand front lobby with open sightline to central hologram
                new double[]{18.75, -10.5},  // Walk past North-West quadrant of central Holographic Orrery
                new double[]{21.75, -10.5},  // North firing room aisle behind hologram
                new double[]{21.875, -9.0},  // Standing in front of Tuning Podium (clear of chair)
                new double[]{21.5, -13.0}    // Standing in front of Weibull console (local x=-64, z=-20)
        ));
        assertWalkableRoute("NE Engineering -> Characterization Bench", List.of(
                new double[]{16.75, -9.0},   // Grand front lobby
                new double[]{17.5, -5.75},   // Wide South-East boulevard
                new double[]{19.25, -5.0}    // Standing in front of Characterization Bench (clear of desk chair)
        ));

        // 2. NW Cleanroom Payload Lab (origin=(-20.25, 0.5, -9.0), rot_y=+90 -> local (x,z) maps to (-20.25 + z, -9.0 - x))
        assertWalkableRoute("NW Cleanroom -> Optical Plinth, Astrobiology & TVAC", List.of(
                new double[]{-12.5, -9.0},   // Main deck West edge
                new double[]{-14.0, -9.0},   // NW Bridge
                new double[]{-15.25, -9.0},  // Open 36x36 air-shower entry
                new double[]{-16.75, -9.0},  // Inside lobby facing Optical Calibration Plinth
                new double[]{-17.75, -11.5}, // Wide 42px+ East hall beside Optical Plinth
                new double[]{-21.5, -12.0},  // Walk North along East cleanroom hall
                new double[]{-22.375, -13.75}, // Standing in front of Astrobiology Bio-Rack
                new double[]{-21.75, -12.0}, // Return to North cross-aisle
                new double[]{-21.75, -7.75}, // Wide cross-aisle heading West
                new double[]{-21.75, -5.625} // Standing in front of TVAC Chamber
        ));

        // 3. SE Propellant Control Bunker (origin=(23.5, 0.5, 9.8125), rot_y=-90 -> local (x,z) maps to (23.5 - z, 9.8125 + x))
        assertWalkableRoute("SE Propellant -> Mixer, GC/MS & Subcooling 2K", List.of(
                new double[]{12.5, 7.4375},  // Main deck SE bridge entry
                new double[]{16.0, 7.4375},  // SE Bridge midpoint
                new double[]{18.5, 7.4375},  // Entry steps & open 36x36 blast airlock (local x=-38, z=+80)
                new double[]{21.5, 7.4375},  // Wide central bunker floor
                new double[]{24.375, 7.4375},// Standing in front of Propellant Mixing Console (clear of chairs)
                new double[]{24.375, 5.4375},// Step West along wide front aisle
                new double[]{25.0, 5.4375},  // Standing in front of GC/MS Bench
                new double[]{24.375, 5.4375},// Step back to wide cross-aisle
                new double[]{24.375, 10.0625},// Cross East in front of chairs to East aisle
                new double[]{25.625, 10.0625}// Standing in front of Subcooling 2K Valve Rack
        ));

        // 4. SW Crawler & GSE Bay (origin=(-20.75, 0.5, 9.25), rot_y=+90 -> local (x,z) maps to (-20.75 + z, 9.25 - x))
        assertWalkableRoute("SW Crawler -> Hydraulic Press, CNC & Wide Office Hovercraft R&D", List.of(
                new double[]{-12.5, 9.5},    // Main deck SW crawlerway entry
                new double[]{-14.0, 9.5},    // SW Crawlerway
                new double[]{-15.25, 10.5},  // Through wide open 108px High-Bay Hangar Portal
                new double[]{-18.625, 11.5}, // Wide open central hangar floor (clear of parked crawler)
                new double[]{-18.625, 14.0}, // Standing in front of Hydraulic Fatigue Press
                new double[]{-23.0, 13.875}, // Standing in front of 5-Axis CNC Machining Center
                new double[]{-18.25, 9.875}, // Return to Hangar floor aligned with wide 32px (2.0b) pass-doorway
                new double[]{-18.25, 6.4375},// Walk through 2.0b pass doorway into wide Glazed Office corridor
                new double[]{-20.75, 6.4375} // Standing beside angled CAD / Hovercraft R&D Bench inside office
        ));

        // 5. BUG-006a: Direct SW Office Pedestrian Bridge from main deck straight up office entrance stairs into Office!
        assertWalkableRoute("SW Office Pedestrian Bridge -> Office Entrance -> Hovercraft R&D", List.of(
                new double[]{-12.5, 4.5},    // Main deck West edge aligned with SW office curb gap
                new double[]{-14.0, 4.5},    // New SW Office Pedestrian Bridge (closes 14px grass gap)
                new double[]{-15.25, 4.5},   // Office entry steps & open 32x32 office portal
                new double[]{-16.75, 4.5},   // Inside SW Office vestibule
                new double[]{-18.25, 6.4375},// Office corridor
                new double[]{-20.75, 6.4375} // Hovercraft R&D bench
        ));
    }

    @Test
    void cleanroomHermeticGateBlocksWhenClosedAndOpensViaInteractiveButton() {
        // BUG-007: NW Cleanroom hermetic transfer gate has physical interior/exterior button panels,
        // blocks passage while closed, and opens cleanly for walking when toggled open.
        PlatformCollisionRegistry.CampusLabCollisionMap cleanroomMap = PlatformCollisionRegistry.getCampusLab(CampusLabType.CLEANROOM_PAYLOAD);
        assertEquals(1, cleanroomMap.doors().size(), "NW Cleanroom must export its interactive hermetic transfer gate");
        PlatformCollisionRegistry.CampusLabDoorSpec gate = cleanroomMap.doors().get(0);
        assertEquals("nw_cleanroom_hermetic_gate", gate.id());
        assertFalse(gate.closedVoxels().isEmpty(), "Closed gate must export exact sub-pixel closed_voxels");
        assertTrue(gate.buttonLocalVoxels().size() >= 2, "Gate must export both interior and exterior clickable button voxels");

        // Button voxels resolve cleanly across all 4 horizontal platform facings
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            for (BlockPos localBtn : gate.buttonLocalVoxels()) {
                BlockPos worldBtn = PlatformBlueprint.toWorldPos(PAD_CENTER, facing, localBtn);
                PlatformCollisionRegistry.CampusLabDoorSpec resolved = PlatformCollisionRegistry.resolveCampusLabDoorButton(
                        facing, PAD_CENTER, worldBtn, CampusLabType.ALL_MASK
                );
                assertNotNull(resolved, "Cleanroom door button voxel " + localBtn + " failed to resolve for facing " + facing);
                assertEquals(gate.id(), resolved.id());
            }
        }

        // Gate doorway center in V11 pad-local coords: lx = -20.25, lz = -15.88 (between apron z=-16.25 and interior z=-15.0)
        AABB doorwayPlayer = new AABB(
                PAD_CENTER.getX() + 0.5D - 20.25D - PLAYER_HALF_WIDTH,
                PAD_CENTER.getY() + 0.95D,
                PAD_CENTER.getZ() + 0.5D - 15.88D - PLAYER_HALF_WIDTH,
                PAD_CENTER.getX() + 0.5D - 20.25D + PLAYER_HALF_WIDTH,
                PAD_CENTER.getY() + 0.95D + PLAYER_HEIGHT,
                PAD_CENTER.getZ() + 0.5D - 15.88D + PLAYER_HALF_WIDTH
        );
        assertTrue(
                collidesWithCampus(doorwayPlayer, false),
                "NW Cleanroom hermetic transfer gate MUST block a player when closed (cleanroomDoorOpen=false)"
        );
        assertFalse(
                collidesWithCampus(doorwayPlayer, true),
                "NW Cleanroom hermetic transfer gate MUST allow unobstructed passage when open (cleanroomDoorOpen=true)"
        );
    }

    private static void assertWalkableRoute(String routeName, List<double[]> waypoints) {
        double prevFloorY = sampleFloorY(waypoints.get(0)[0], waypoints.get(0)[1], PAD_CENTER.getY() + 1.5D);
        assertTrue(prevFloorY >= PAD_CENTER.getY() + 0.45D, routeName + " start point has no solid floor support");

        for (int i = 0; i < waypoints.size() - 1; i++) {
            double x0 = waypoints.get(i)[0];
            double z0 = waypoints.get(i)[1];
            double x1 = waypoints.get(i + 1)[0];
            double z1 = waypoints.get(i + 1)[1];
            double dist = Math.hypot(x1 - x0, z1 - z0);
            int steps = Math.max(4, (int) Math.ceil(dist / 0.25D));
            for (int s = 0; s <= steps; s++) {
                double t = (double) s / (double) steps;
                double lx = x0 + (x1 - x0) * t;
                double lz = z0 + (z1 - z0) * t;
                double floorY = sampleFloorY(lx, lz, prevFloorY + MAX_AUTO_STEP + 0.05D);
                assertTrue(
                        floorY >= PAD_CENTER.getY() + 0.45D,
                        routeName + " lost floor support at local (" + lx + ", " + lz + "), floorY=" + floorY
                );
                assertTrue(
                        floorY - prevFloorY <= MAX_AUTO_STEP + 0.02D,
                        routeName + " step too steep (" + (floorY - prevFloorY) + "b) at local (" + lx + ", " + lz + ")"
                );
                AABB box = new AABB(
                        PAD_CENTER.getX() + 0.5D + lx - PLAYER_HALF_WIDTH,
                        floorY + 0.05D,
                        PAD_CENTER.getZ() + 0.5D + lz - PLAYER_HALF_WIDTH,
                        PAD_CENTER.getX() + 0.5D + lx + PLAYER_HALF_WIDTH,
                        floorY + 0.05D + PLAYER_HEIGHT,
                        PAD_CENTER.getZ() + 0.5D + lz + PLAYER_HALF_WIDTH
                );
                assertFalse(
                        collidesWithCampus(box),
                        routeName + " player AABB collided at local (" + lx + ", " + lz + "), floorY=" + floorY
                );
                prevFloorY = floorY;
            }
        }
    }

    private static double sampleFloorY(double lx, double lz, double maxSearchY) {
        double wx = PAD_CENTER.getX() + 0.5D + lx;
        double wz = PAD_CENTER.getZ() + 0.5D + lz;
        int minBx = (int) Math.floor(wx - PLAYER_HALF_WIDTH);
        int maxBx = (int) Math.floor(wx + PLAYER_HALF_WIDTH);
        int minBz = (int) Math.floor(wz - PLAYER_HALF_WIDTH);
        int maxBz = (int) Math.floor(wz + PLAYER_HALF_WIDTH);
        int minBy = PAD_CENTER.getY();
        int maxBy = (int) Math.floor(maxSearchY);

        double highest = PAD_CENTER.getY();
        for (int bx = minBx; bx <= maxBx; bx++) {
            for (int bz = minBz; bz <= maxBz; bz++) {
                for (int by = minBy; by <= maxBy; by++) {
                    BlockPos pos = new BlockPos(bx, by, bz);
                    VoxelShape shape = PlatformCollisionRegistry.getCombinedVertical11x11Shape(
                            Direction.NORTH, PAD_CENTER, pos, CampusLabType.ALL_MASK
                    );
                    if (shape == null || shape.isEmpty()) {
                        continue;
                    }
                    for (AABB part : shape.toAabbs()) {
                        double pMinX = bx + part.minX;
                        double pMaxX = bx + part.maxX;
                        double pMinZ = bz + part.minZ;
                        double pMaxZ = bz + part.maxZ;
                        double pMaxY = by + part.maxY;
                        if (wx + PLAYER_HALF_WIDTH > pMinX && wx - PLAYER_HALF_WIDTH < pMaxX
                                && wz + PLAYER_HALF_WIDTH > pMinZ && wz - PLAYER_HALF_WIDTH < pMaxZ
                                && pMaxY <= maxSearchY + 1.0E-4D) {
                            if (pMaxY > highest) {
                                highest = pMaxY;
                            }
                        }
                    }
                }
            }
        }
        return highest;
    }

    private static boolean collidesWithCampus(AABB box) {
        return collidesWithCampus(box, false);
    }

    private static boolean collidesWithCampus(AABB box, boolean cleanroomDoorOpen) {
        int minBx = (int) Math.floor(box.minX);
        int maxBx = (int) Math.floor(box.maxX);
        int minBy = (int) Math.floor(box.minY);
        int maxBy = (int) Math.floor(box.maxY);
        int minBz = (int) Math.floor(box.minZ);
        int maxBz = (int) Math.floor(box.maxZ);

        for (int bx = minBx; bx <= maxBx; bx++) {
            for (int by = minBy; by <= maxBy; by++) {
                for (int bz = minBz; bz <= maxBz; bz++) {
                    BlockPos pos = new BlockPos(bx, by, bz);
                    VoxelShape shape = PlatformCollisionRegistry.getCombinedVertical11x11Shape(
                            Direction.NORTH, PAD_CENTER, pos, CampusLabType.ALL_MASK, cleanroomDoorOpen
                    );
                    if (shape == null || shape.isEmpty()) {
                        continue;
                    }
                    for (AABB part : shape.toAabbs()) {
                        AABB worldPart = part.move(bx, by, bz);
                        if (worldPart.intersects(box)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Test
    void allPlatformsAndCampusLabsExportSolidRealLightMapsAndBacklitScreens() throws Exception {
        // 1. Verify PlatformProxyBlock real light emission property (0..15)
        var proxyDefault = GCBlocks.PLATFORM_PROXY.defaultBlockState();
        assertEquals(0, proxyDefault.getLightEmission(), "Default PlatformProxyBlock must emit 0 light");
        assertEquals(
                15,
                dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(proxyDefault, 15).getLightEmission(),
                "Lit PlatformProxyBlock (15) must emit 15 real block light"
        );
        assertEquals(
                12,
                dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(proxyDefault, 12).getLightEmission(),
                "Lit PlatformProxyBlock (12) must emit 12 real block light"
        );

        // 2. Verify all 13 base platforms have solid-only lights covering pad center (0, 1, 0) at >= 9
        String[] baseModels = {
                "horizontal_1x1", "horizontal_3x3",
                "vertical_1x1", "vertical_3x3", "vertical_5x5", "vertical_7x7", "vertical_9x9", "vertical_11x11",
                "landing_pad_3x3", "landing_pad_5x5", "landing_pad_7x7",
                "vehicle_pad_3x3", "vehicle_pad_5x5"
        };
        for (String modelKey : baseModels) {
            List<PlatformCollisionRegistry.CollisionVoxel> voxels = PlatformCollisionRegistry.getByModelKey(modelKey, List.of());
            List<PlatformCollisionRegistry.LightVoxel> lights = PlatformCollisionRegistry.getLightsByModelKey(modelKey, List.of());
            assertFalse(lights.isEmpty(), "Base platform must export real light voxels: " + modelKey);

            Set<BlockPos> solidSet = new HashSet<>(voxels.size());
            for (PlatformCollisionRegistry.CollisionVoxel v : voxels) {
                solidSet.add(v.localPos());
            }
            int centerLight = 0;
            for (PlatformCollisionRegistry.LightVoxel lv : lights) {
                assertTrue(lv.lightLevel() >= 1 && lv.lightLevel() <= 15, "Invalid light level on " + modelKey + ": " + lv);
                assertTrue(
                        solidSet.contains(lv.localPos()),
                        "Light voxel on " + modelKey + " must sit on an existing solid collision proxy (no air proxies): " + lv.localPos()
                );
                int dist = Math.abs(lv.localPos().getX()) + Math.abs(lv.localPos().getY() - 1) + Math.abs(lv.localPos().getZ());
                centerLight = Math.max(centerLight, lv.lightLevel() - dist);
            }
            assertTrue(
                    centerLight >= 9,
                    "Expected real block light >= 9 at pad center (0,1,0) on " + modelKey + ", got " + centerLight
            );
        }

        // 3. Verify all 4 Campus Labs have solid-only lights illuminating each lab interior center at >= 10
        for (CampusLabType lab : CampusLabType.values()) {
            PlatformCollisionRegistry.CampusLabCollisionMap map = PlatformCollisionRegistry.getCampusLab(lab);
            assertFalse(map.lights().isEmpty(), "Campus lab must export real light voxels: " + lab.modelKey());
            Set<BlockPos> solidSet = new HashSet<>(map.voxels().size());
            for (PlatformCollisionRegistry.CollisionVoxel v : map.voxels()) {
                solidSet.add(v.localPos());
            }
            BlockPos interiorSample = BlockPos.containing(
                    map.placement().originX(),
                    map.placement().originY() + 2.0D,
                    map.placement().originZ()
            );
            int interiorLight = 0;
            for (PlatformCollisionRegistry.LightVoxel lv : map.lights()) {
                assertTrue(
                        solidSet.contains(lv.localPos()),
                        "Campus lab light voxel must sit on an existing solid proxy: " + lab.modelKey() + " @ " + lv.localPos()
                );
                int dist = lv.localPos().distManhattan(interiorSample);
                interiorLight = Math.max(interiorLight, lv.lightLevel() - dist);
            }
            assertTrue(
                    interiorLight >= 10,
                    "Expected interior block light >= 10 inside " + lab.modelKey() + " at " + interiorSample + ", got " + interiorLight
            );
        }

        // 4. Verify telemetry Mk III countdown clock & screens are exported as full-bright emissive_quads
        String telemetryPath = "assets/galacticraft/models/platform_runtime/upgrades/struct_vertical_11x11_05_telemetry_mk3.json";
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(telemetryPath)) {
            assertNotNull(stream, "Missing telemetry Mk III runtime model");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            int emissiveQuads = 0;
            for (JsonElement elem : root.getAsJsonArray("bones")) {
                emissiveQuads += elem.getAsJsonObject().getAsJsonArray("emissive_quads").size();
            }
            assertTrue(emissiveQuads >= 40, "Expected full-bright countdown_clock & emitters on telemetry Mk III, got " + emissiveQuads);
        }
    }

    @Test
    void lightingBreakerPanelsAndCampusLabWallSwitchesAreValidAndZoneIsolated() {
        List<String> allBasePlatforms = List.of(
                "vertical_1x1", "vertical_3x3", "vertical_5x5", "vertical_7x7", "vertical_9x9", "vertical_11x11",
                "horizontal_1x1", "horizontal_3x3",
                "landing_pad_3x3", "landing_pad_5x5", "landing_pad_7x7",
                "vehicle_pad_3x3", "vehicle_pad_5x5"
        );
        BlockPos padCenter = new BlockPos(100, 64, -40);

        // 1. Every one of the 13 base platforms must export solid clickable central lighting breaker panel voxels
        for (String modelKey : allBasePlatforms) {
            List<PlatformCollisionRegistry.CollisionVoxel> voxels = PlatformCollisionRegistry.getByModelKey(modelKey, List.of());
            Set<BlockPos> solidSet = new HashSet<>(voxels.size());
            for (PlatformCollisionRegistry.CollisionVoxel v : voxels) {
                solidSet.add(v.localPos());
            }
            List<BlockPos> panelLocals = PlatformCollisionRegistry.getLightingPanelLocalPositions(modelKey, List.of());
            assertFalse(panelLocals.isEmpty(), "Missing central lighting breaker panel voxels on " + modelKey);
            for (BlockPos local : panelLocals) {
                assertTrue(solidSet.contains(local), "Breaker panel voxel must be a solid proxy on " + modelKey + ": " + local);
                for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                    BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, local);
                    assertTrue(
                            PlatformCollisionRegistry.isLightingPanel(modelKey, List.of(), facing, padCenter, worldPos),
                            "isLightingPanel failed on " + modelKey + " facing=" + facing + " local=" + local
                    );
                }
            }
        }

        // 2. Every Campus Lab must export solid wall light switches disjoint from the Cleanroom door buttons
        for (CampusLabType lab : CampusLabType.values()) {
            PlatformCollisionRegistry.CampusLabCollisionMap map = PlatformCollisionRegistry.getCampusLab(lab);
            Set<BlockPos> solidSet = new HashSet<>(map.voxels().size());
            for (PlatformCollisionRegistry.CollisionVoxel v : map.voxels()) {
                solidSet.add(v.localPos());
            }
            assertFalse(map.lightSwitchVoxels().isEmpty(), "Campus lab missing physical wall light switches: " + lab.modelKey());
            var expectedZone = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.forCampusLab(lab);
            for (BlockPos swLocal : map.lightSwitchVoxels()) {
                assertTrue(solidSet.contains(swLocal), "Light switch voxel must sit on a solid proxy: " + lab.modelKey() + " @ " + swLocal);
                for (PlatformCollisionRegistry.CampusLabDoorSpec door : map.doors()) {
                    assertFalse(
                            door.buttonLocalVoxels().contains(swLocal),
                            "Light switch overlaps Cleanroom door button at " + swLocal
                    );
                }
                for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                    BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, swLocal);
                    assertEquals(
                            expectedZone,
                            PlatformCollisionRegistry.resolveLightSwitch("vertical_11x11", List.of(), facing, padCenter, worldPos, lab.bitMask()),
                            "resolveLightSwitch mismatch on " + lab.modelKey() + " facing=" + facing
                    );
                }
            }

            // Verify disabling only this lab's zone zeroes lab-only light emitters without affecting base deck lights
            BlockPos labOnlyLight = map.lights().stream()
                    .map(PlatformCollisionRegistry.LightVoxel::localPos)
                    .filter(p -> PlatformCollisionRegistry.getLightLevelByModelKey("vertical_11x11", List.of(), p) == 0)
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Expected lab-only light voxel on " + lab.modelKey()));
            int allOn = PlatformCollisionRegistry.getEffectiveLightLevel(
                    "vertical_11x11", List.of(), lab.bitMask(), List.of(), labOnlyLight,
                    dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK
            );
            int labOff = PlatformCollisionRegistry.getEffectiveLightLevel(
                    "vertical_11x11", List.of(), lab.bitMask(), List.of(), labOnlyLight,
                    expectedZone.withEnabled(dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK, false)
            );
            assertTrue(allOn >= 10, "Expected lab light >= 10 when ON for " + lab.modelKey() + ", got " + allOn);
            assertEquals(0, labOff, "Expected lab light == 0 when zone toggled OFF for " + lab.modelKey());
        }

        // 3. Verify Deck vs Tower zone separation on V11x11 and Auto-Night daytime masking
        assertTrue(PlatformCollisionRegistry.hasTowerLights("vertical_11x11", List.of()), "V11x11 must expose upper tower lighting zone");
        assertFalse(PlatformCollisionRegistry.hasTowerLights("landing_pad_3x3", List.of()), "Flat landing pad should not expose tower lighting zone");
        BlockPos deckLight = PlatformCollisionRegistry.getLightsByModelKey("vertical_11x11", List.of()).stream()
                .map(PlatformCollisionRegistry.LightVoxel::localPos)
                .filter(p -> p.getY() < dev.galacticraft.mod.content.block.platform.PlatformLightingZone.TOWER_MIN_LOCAL_Y)
                .findFirst().orElseThrow();
        BlockPos towerLight = PlatformCollisionRegistry.getLightsByModelKey("vertical_11x11", List.of()).stream()
                .map(PlatformCollisionRegistry.LightVoxel::localPos)
                .filter(p -> p.getY() >= dev.galacticraft.mod.content.block.platform.PlatformLightingZone.TOWER_MIN_LOCAL_Y)
                .findFirst().orElseThrow();
        int deckOnlyMask = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.DECK.bit();
        assertTrue(PlatformCollisionRegistry.getEffectiveLightLevel("vertical_11x11", List.of(), 0, List.of(), deckLight, deckOnlyMask) > 0);
        assertEquals(0, PlatformCollisionRegistry.getEffectiveLightLevel("vertical_11x11", List.of(), 0, List.of(), towerLight, deckOnlyMask));

        int autoDayMask = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.computeEffectiveMask(
                dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK, true, false
        );
        assertFalse(dev.galacticraft.mod.content.block.platform.PlatformLightingZone.DECK.isEnabledIn(autoDayMask));
        assertFalse(dev.galacticraft.mod.content.block.platform.PlatformLightingZone.TOWER.isEnabledIn(autoDayMask));
        assertTrue(dev.galacticraft.mod.content.block.platform.PlatformLightingZone.LAB_NW.isEnabledIn(autoDayMask));
    }
}
