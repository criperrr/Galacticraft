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

package dev.galacticraft.mod.content.block.platform;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.mod.Constant;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads pre-voxelized 3D model collision maps from {@code data/galacticraft/platform_collision/<modelKey>.json}
 * so formed platforms place invisible collision proxies at the exact coordinates of their rendered 3D geometry
 * with 1-pixel sub-voxel {@link VoxelShape} accuracy across all four horizontal orientations.
 */
public final class PlatformCollisionRegistry {
    private static final Map<String, CollisionMap> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Bounds> BOUNDS_CACHE = new ConcurrentHashMap<>();
    private static final Map<CampusLabType, CampusLabCollisionMap> CAMPUS_LAB_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, UpgradeCollisionMap> UPGRADE_CACHE = new ConcurrentHashMap<>();

    private PlatformCollisionRegistry() {
    }

    public record CollisionVoxel(BlockPos localPos, BoundsShape shape) {
    }

    public record LightVoxel(BlockPos localPos, int lightLevel) {
    }

    public record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    }

    public record CampusLabPlacement(double originX, double originY, double originZ, int rotYDeg) {
    }

    public record CampusLabWorkbenchZone(
            CampusLabWorkbenchType type,
            double minX,
            double minY,
            double minZ,
            double maxX,
            double maxY,
            double maxZ,
            List<BlockPos> localVoxels
    ) {
        public AABB worldBounds(BlockPos padCenter, Direction facing) {
            double[] c0 = rotateLocalPoint(this.minX, this.minZ, facing);
            double[] c1 = rotateLocalPoint(this.maxX, this.maxZ, facing);
            double cx = padCenter.getX() + 0.5D;
            double cy = padCenter.getY();
            double cz = padCenter.getZ() + 0.5D;
            return new AABB(
                    cx + Math.min(c0[0], c1[0]),
                    cy + this.minY,
                    cz + Math.min(c0[1], c1[1]),
                    cx + Math.max(c0[0], c1[0]),
                    cy + this.maxY,
                    cz + Math.max(c0[1], c1[1])
            );
        }

        private static double[] rotateLocalPoint(double x, double z, @Nullable Direction facing) {
            Direction dir = facing != null ? facing : Direction.NORTH;
            return switch (dir) {
                case EAST -> new double[]{-z, x};
                case SOUTH -> new double[]{-x, -z};
                case WEST -> new double[]{z, -x};
                default -> new double[]{x, z};
            };
        }
    }

    public record CampusLabIoPortSpec(String portType, BlockPos localPos, Direction localOutwardFacing) {
    }

    public record ResolvedCampusLabIoPort(CampusLabType lab, CampusLabIoPortSpec spec) {
    }

    public record CampusLabDoorSpec(
            String id,
            List<CollisionVoxel> closedVoxels,
            Long2ObjectOpenHashMap<VoxelShape> closedNorthShapes,
            Long2ObjectOpenHashMap<VoxelShape> closedEastShapes,
            Long2ObjectOpenHashMap<VoxelShape> closedSouthShapes,
            Long2ObjectOpenHashMap<VoxelShape> closedWestShapes,
            List<BlockPos> buttonLocalVoxels
    ) {
        Long2ObjectOpenHashMap<VoxelShape> closedShapesFor(@Nullable Direction facing) {
            if (facing == null) {
                return this.closedNorthShapes;
            }
            return switch (facing) {
                case EAST -> this.closedEastShapes;
                case SOUTH -> this.closedSouthShapes;
                case WEST -> this.closedWestShapes;
                default -> this.closedNorthShapes;
            };
        }
    }

    public record UpgradeCollisionMap(
            String modelKey,
            List<CollisionVoxel> voxels,
            Long2ObjectOpenHashMap<VoxelShape> northShapes,
            Long2ObjectOpenHashMap<VoxelShape> eastShapes,
            Long2ObjectOpenHashMap<VoxelShape> southShapes,
            Long2ObjectOpenHashMap<VoxelShape> westShapes,
            List<LightVoxel> lights,
            Long2IntOpenHashMap lightByLocalPos
    ) {
        static UpgradeCollisionMap empty(String modelKey) {
            return new UpgradeCollisionMap(
                    modelKey,
                    List.of(),
                    new Long2ObjectOpenHashMap<>(0),
                    new Long2ObjectOpenHashMap<>(0),
                    new Long2ObjectOpenHashMap<>(0),
                    new Long2ObjectOpenHashMap<>(0),
                    List.of(),
                    emptyLightMap()
            );
        }

        public int lightLevelAt(BlockPos localPos) {
            return localPos != null ? this.lightByLocalPos.get(localPos.asLong()) : 0;
        }

        Long2ObjectOpenHashMap<VoxelShape> shapesFor(@Nullable Direction facing) {
            if (facing == null) {
                return this.northShapes;
            }
            return switch (facing) {
                case EAST -> this.eastShapes;
                case SOUTH -> this.southShapes;
                case WEST -> this.westShapes;
                default -> this.northShapes;
            };
        }
    }

    public record CampusLabCollisionMap(
            CampusLabType lab,
            CampusLabPlacement placement,
            List<CollisionVoxel> voxels,
            Long2ObjectOpenHashMap<VoxelShape> northShapes,
            Long2ObjectOpenHashMap<VoxelShape> eastShapes,
            Long2ObjectOpenHashMap<VoxelShape> southShapes,
            Long2ObjectOpenHashMap<VoxelShape> westShapes,
            List<CampusLabWorkbenchZone> workbenches,
            Long2ObjectOpenHashMap<CampusLabWorkbenchType> workbenchByVoxel,
            List<CampusLabIoPortSpec> ioPorts,
            Long2ObjectOpenHashMap<CampusLabIoPortSpec> ioPortByVoxel,
            List<CampusLabDoorSpec> doors,
            Long2ObjectOpenHashMap<CampusLabDoorSpec> doorButtonByVoxel,
            List<LightVoxel> lights,
            Long2IntOpenHashMap lightByLocalPos,
            List<BlockPos> lightSwitchVoxels,
            Long2ObjectOpenHashMap<PlatformLightingZone> lightSwitchByVoxel
    ) {
        static CampusLabCollisionMap empty(CampusLabType lab) {
            return new CampusLabCollisionMap(
                    lab,
                    new CampusLabPlacement(0.0D, 0.5D, 0.0D, 0),
                    List.of(),
                    new Long2ObjectOpenHashMap<>(0),
                    new Long2ObjectOpenHashMap<>(0),
                    new Long2ObjectOpenHashMap<>(0),
                    new Long2ObjectOpenHashMap<>(0),
                    List.of(),
                    new Long2ObjectOpenHashMap<>(0),
                    List.of(),
                    new Long2ObjectOpenHashMap<>(0),
                    List.of(),
                    new Long2ObjectOpenHashMap<>(0),
                    List.of(),
                    emptyLightMap(),
                    List.of(),
                    new Long2ObjectOpenHashMap<>(0)
            );
        }

        public int lightLevelAt(BlockPos localPos) {
            return localPos != null ? this.lightByLocalPos.get(localPos.asLong()) : 0;
        }

        Long2ObjectOpenHashMap<VoxelShape> shapesFor(@Nullable Direction facing) {
            if (facing == null) {
                return this.northShapes;
            }
            return switch (facing) {
                case EAST -> this.eastShapes;
                case SOUTH -> this.southShapes;
                case WEST -> this.westShapes;
                default -> this.northShapes;
            };
        }
    }

    private record CollisionMap(
            List<CollisionVoxel> voxels,
            Long2ObjectOpenHashMap<VoxelShape> northShapes,
            Long2ObjectOpenHashMap<VoxelShape> eastShapes,
            Long2ObjectOpenHashMap<VoxelShape> southShapes,
            Long2ObjectOpenHashMap<VoxelShape> westShapes,
            @Nullable ElevatorTrack elevatorTrack,
            @Nullable CrewBridgeSpec crewBridgeSpec,
            List<LightVoxel> lights,
            Long2IntOpenHashMap lightByLocalPos,
            boolean hasTowerLights,
            List<BlockPos> lightingPanelLocalPositions,
            LongOpenHashSet lightingPanelVoxels,
            Long2ObjectOpenHashMap<PlatformLightingZone> lightSwitchByVoxel
    ) {
        static final CollisionMap EMPTY = new CollisionMap(
                List.of(),
                new Long2ObjectOpenHashMap<>(0),
                new Long2ObjectOpenHashMap<>(0),
                new Long2ObjectOpenHashMap<>(0),
                new Long2ObjectOpenHashMap<>(0),
                null,
                null,
                List.of(),
                emptyLightMap(),
                false,
                List.of(),
                new LongOpenHashSet(0),
                new Long2ObjectOpenHashMap<>(0)
        );

        Long2ObjectOpenHashMap<VoxelShape> shapesFor(Direction facing) {
            if (facing == null) {
                return this.northShapes;
            }
            return switch (facing) {
                case EAST -> this.eastShapes;
                case SOUTH -> this.southShapes;
                case WEST -> this.westShapes;
                default -> this.northShapes;
            };
        }
    }

    private static Long2IntOpenHashMap emptyLightMap() {
        Long2IntOpenHashMap map = new Long2IntOpenHashMap(0);
        map.defaultReturnValue(0);
        return map;
    }

    /**
     * Thickness of the animated {@code elevator_cab} floor slab in blocks (2 px = 0.125 b).
     */
    public static final double ELEVATOR_DECK_TOP_OFFSET = 0.125D;

    private static final VoxelShape[] ELEVATOR_SLICE_SHAPES = buildElevatorSliceShapes();

    private static VoxelShape[] buildElevatorSliceShapes() {
        VoxelShape[] slices = new VoxelShape[17];
        slices[0] = Shapes.empty();
        for (int topPx = 1; topPx <= 16; topPx++) {
            slices[topPx] = Block.box(0.0, 0.0, 0.0, 16.0, topPx, 16.0);
        }
        return slices;
    }

    /**
     * Returns a pre-cached, zero-allocation solid bottom-filled {@link VoxelShape} for an
     * {@link BoundsShape#ELEVATOR_FLOOR} proxy at local block layer {@code blockY} given the
     * cabin deck top surface {@code floorTopLocalY}.
     *
     * <p>Always floors the pixel height so {@code blockY + shape.maxY <= floorTopLocalY}, preventing
     * Minecraft's {@code VoxelShape#collide} from ignoring the collider and causing player noclip.
     */
    public static VoxelShape buildElevatorFloorShape(double floorTopLocalY, int blockY) {
        double rel = floorTopLocalY - blockY;
        if (rel < (1.0 / 16.0)) {
            return Shapes.empty();
        }
        if (rel >= 1.0) {
            return Shapes.block();
        }
        int topPx = Math.clamp((int) Math.floor(rel * 16.0), 1, 16);
        return ELEVATOR_SLICE_SHAPES[topPx];
    }

    /**
     * Named walkable floor stop served by a tower elevator (floor top surface Y in local platform blocks).
     */
    public record ElevatorStop(String id, double floorTopLocalY) {
    }

    /**
     * Smooth deterministic travel speed for interactive tower elevators (blocks per tick = 4.4 blocks/sec).
     */
    public static final double ELEVATOR_SPEED_BLOCKS_PER_TICK = 0.22D;

    /**
     * Sentinel elevator stop index targeting the dynamic capsule Crew Access Bridge height.
     */
    public static final int CAPSULE_ACCESS_STOP_INDEX = -1;

    /**
     * Vertical glide speed for the adaptive Crew Access Bridge carriage (blocks per tick = 4.4 blocks/sec).
     */
    public static final double CREW_BRIDGE_Y_SPEED_BLOCKS_PER_TICK = 0.22D;

    /**
     * Horizontal telescopic extend/retract speed for the Crew Access Bridge (blocks per tick = 4.0 blocks/sec).
     */
    public static final double CREW_BRIDGE_EXT_SPEED_BLOCKS_PER_TICK = 0.20D;

    /**
     * Data-driven geometry specification for an adaptive vertical launch tower Crew Access Bridge,
     * parsed from {@code data/galacticraft/platform_collision/vertical_*.json}.
     */
    public record CrewBridgeSpec(
            String extendDir,
            double anchorX,
            double anchorZ,
            double minLocalY,
            double maxLocalY,
            double parkedLocalY,
            double minReachBlocks,
            double maxReachBlocks,
            double bridgeHalfWidth,
            double transitMinX,
            double transitMaxX,
            double transitMinZ,
            double transitMaxZ,
            double sideWalkMinX,
            double sideWalkMaxX,
            double sideWalkMinZ,
            double sideWalkMaxZ
    ) {
        public boolean hasSideWalk() {
            return Double.isFinite(this.sideWalkMinX)
                    && Double.isFinite(this.sideWalkMaxX)
                    && Double.isFinite(this.sideWalkMinZ)
                    && Double.isFinite(this.sideWalkMaxZ);
        }

        public boolean isSouthExtending() {
            return "south".equals(this.extendDir);
        }

        /**
         * Resolves a safe walkable bridge floor Y from a rocket capsule's base local Y, snapping
         * flush to any static tower floor within the headroom exclusion band {@code [stopY - 2.35, stopY + 0.65]}
         * so a standing 1.8-block player never collides with an overhead static tower deck.
         */
        public double resolveFloorLocalY(double desiredCapsuleBaseY, @Nullable ElevatorTrack track) {
            double clamped = Math.clamp(desiredCapsuleBaseY, this.minLocalY, this.maxLocalY);
            if (track != null) {
                for (ElevatorStop stop : track.stops()) {
                    double sy = stop.floorTopLocalY();
                    if (sy < this.minLocalY - 0.5D) {
                        continue;
                    }
                    if (clamped >= sy - 2.35D && clamped <= sy + 0.65D) {
                        return Math.clamp(sy, this.minLocalY, this.maxLocalY);
                    }
                }
            }
            return clamped;
        }

        /**
         * Returns the static stop index that is flush with {@code floorLocalY}, or {@code -1} if
         * {@code floorLocalY} lies cleanly between static tower decks.
         */
        public int matchingStaticStopIndex(double floorLocalY, @Nullable ElevatorTrack track) {
            if (track == null) {
                return -1;
            }
            List<ElevatorStop> stops = track.stops();
            for (int i = 0; i < stops.size(); i++) {
                if (Math.abs(stops.get(i).floorTopLocalY() - floorLocalY) <= 0.15D) {
                    return i;
                }
            }
            return -1;
        }

        /**
         * Computes the telescopic horizontal bridge extension (blocks) from the tower anchor up to
         * the outer skin of a rocket capsule of radius {@code capsuleRadiusBlocks}.
         */
        public double resolveExtensionForCapsuleRadius(double capsuleRadiusBlocks) {
            double anchorDist = this.isSouthExtending() ? Math.abs(this.anchorZ) : Math.abs(this.anchorX);
            double desired = anchorDist - Math.max(0.5D, capsuleRadiusBlocks) - 0.12D;
            return Math.clamp(desired, this.minReachBlocks, this.maxReachBlocks);
        }

        /**
         * Converts a local XZ rectangle {@code [lx0..lx1] x [lz0..lz1]} into world-space AABB
         * matching {@code HangarTerminalBlockEntityRenderer}'s facing rotation.
         */
        public static net.minecraft.world.phys.AABB localRectToWorldAabb(
                BlockPos padCenter,
                @Nullable Direction facing,
                double lx0,
                double lx1,
                double lz0,
                double lz1,
                double minWorldY,
                double maxWorldY
        ) {
            double cx = padCenter.getX() + 0.5D;
            double cz = padCenter.getZ() + 0.5D;
            Direction dir = facing != null ? facing : Direction.NORTH;
            double wx0;
            double wx1;
            double wz0;
            double wz1;
            switch (dir) {
                case EAST -> {
                    wx0 = cx - lz1;
                    wx1 = cx - lz0;
                    wz0 = cz + lx0;
                    wz1 = cz + lx1;
                }
                case SOUTH -> {
                    wx0 = cx - lx1;
                    wx1 = cx - lx0;
                    wz0 = cz - lz1;
                    wz1 = cz - lz0;
                }
                case WEST -> {
                    wx0 = cx + lz0;
                    wx1 = cx + lz1;
                    wz0 = cz - lx1;
                    wz1 = cz - lx0;
                }
                default -> {
                    wx0 = cx + lx0;
                    wx1 = cx + lx1;
                    wz0 = cz + lz0;
                    wz1 = cz + lz1;
                }
            }
            return new net.minecraft.world.phys.AABB(
                    Math.min(wx0, wx1),
                    minWorldY,
                    Math.min(wz0, wz1),
                    Math.max(wx0, wx1),
                    maxWorldY,
                    Math.max(wz0, wz1)
            );
        }

        public double bridgeMinX(double extensionBlocks) {
            return this.isSouthExtending()
                    ? (this.anchorX - this.bridgeHalfWidth)
                    : this.anchorX;
        }

        public double bridgeMaxX(double extensionBlocks) {
            return this.isSouthExtending()
                    ? (this.anchorX + this.bridgeHalfWidth)
                    : (this.anchorX + extensionBlocks);
        }

        public double bridgeMinZ(double extensionBlocks) {
            return this.isSouthExtending()
                    ? this.anchorZ
                    : (this.anchorZ - this.bridgeHalfWidth);
        }

        public double bridgeMaxZ(double extensionBlocks) {
            return this.isSouthExtending()
                    ? (this.anchorZ + extensionBlocks)
                    : (this.anchorZ + this.bridgeHalfWidth);
        }

        public List<net.minecraft.world.phys.AABB> worldWalkableAabbs(
                BlockPos padCenter,
                @Nullable Direction facing,
                double extensionBlocks,
                boolean includeTransit,
                double minWorldY,
                double maxWorldY
        ) {
            List<net.minecraft.world.phys.AABB> boxes = new ArrayList<>(3);
            if (includeTransit) {
                boxes.add(localRectToWorldAabb(
                        padCenter, facing,
                        this.transitMinX, this.transitMaxX,
                        this.transitMinZ, this.transitMaxZ,
                        minWorldY, maxWorldY
                ));
            }
            if (this.hasSideWalk() && (includeTransit || extensionBlocks > 0.15D)) {
                boxes.add(localRectToWorldAabb(
                        padCenter, facing,
                        this.sideWalkMinX, this.sideWalkMaxX,
                        this.sideWalkMinZ, this.sideWalkMaxZ,
                        minWorldY, maxWorldY
                ));
            }
            if (extensionBlocks > 0.15D) {
                boxes.add(localRectToWorldAabb(
                        padCenter, facing,
                        this.bridgeMinX(extensionBlocks), this.bridgeMaxX(extensionBlocks),
                        this.bridgeMinZ(extensionBlocks), this.bridgeMaxZ(extensionBlocks),
                        minWorldY, maxWorldY
                ));
            }
            return boxes;
        }

        /**
         * Collects distinct local block coordinates covered by the active Crew Access Bridge floor
         * across layers {@code [minLayerY..maxLayerY]} for dynamic {@code ELEVATOR_FLOOR} proxies.
         */
        public List<BlockPos> collectLocalFloorCells(
                double extensionBlocks,
                boolean includeTransit,
                int minLayerY,
                int maxLayerY
        ) {
            List<double[]> rects = new ArrayList<>(3);
            if (includeTransit) {
                rects.add(new double[]{this.transitMinX, this.transitMaxX, this.transitMinZ, this.transitMaxZ});
            }
            if (this.hasSideWalk() && (includeTransit || extensionBlocks > 0.15D)) {
                rects.add(new double[]{this.sideWalkMinX, this.sideWalkMaxX, this.sideWalkMinZ, this.sideWalkMaxZ});
            }
            if (extensionBlocks > 0.15D) {
                rects.add(new double[]{
                        this.bridgeMinX(extensionBlocks),
                        this.bridgeMaxX(extensionBlocks),
                        this.bridgeMinZ(extensionBlocks),
                        this.bridgeMaxZ(extensionBlocks)
                });
            }
            if (rects.isEmpty()) {
                return List.of();
            }
            java.util.LinkedHashSet<Long> seen = new java.util.LinkedHashSet<>();
            List<BlockPos> cells = new ArrayList<>();
            for (int by = Math.max(1, minLayerY); by <= maxLayerY; by++) {
                for (double[] r : rects) {
                    int minLx = (int) Math.floor(r[0] + 0.5001D);
                    int maxLx = (int) Math.floor(r[1] + 0.4999D);
                    int minLz = (int) Math.floor(r[2] + 0.5001D);
                    int maxLz = (int) Math.floor(r[3] + 0.4999D);
                    for (int lx = minLx; lx <= maxLx; lx++) {
                        for (int lz = minLz; lz <= maxLz; lz++) {
                            BlockPos p = new BlockPos(lx, by, lz);
                            if (seen.add(p.asLong())) {
                                cells.add(p);
                            }
                        }
                    }
                }
            }
            return cells;
        }
    }

    /**
     * Exact vertical elevator cabin track matching the animated {@code elevator_cab} bone
     * in {@code platform_runtime/*.json} (including cyclic Catmull-Rom interpolation) plus
     * named walkable tower floor {@link ElevatorStop}s for interactive floor selection.
     */
    public record ElevatorTrack(
            double originX,
            double originY,
            double originZ,
            double minFootprintX,
            double maxFootprintX,
            double minFootprintZ,
            double maxFootprintZ,
            double duration,
            double[][] timeAndDeltaY,
            List<ElevatorStop> stops,
            String shaftDir,
            double doorWidth
    ) {
        public ElevatorTrack(
                double originX,
                double originY,
                double originZ,
                double minFootprintX,
                double maxFootprintX,
                double minFootprintZ,
                double maxFootprintZ,
                double duration,
                double[][] timeAndDeltaY
        ) {
            this(originX, originY, originZ, minFootprintX, maxFootprintX, minFootprintZ, maxFootprintZ,
                    duration, timeAndDeltaY, defaultStopsForTrack(originY, timeAndDeltaY), "north", 1.4375D);
        }

        public ElevatorTrack(
                double originX,
                double originY,
                double originZ,
                double duration,
                double[][] timeAndDeltaY
        ) {
            this(originX, originY, originZ, -1.1, 1.1, -1.1, 1.1, duration, timeAndDeltaY);
        }

        private static List<ElevatorStop> defaultStopsForTrack(double originY, double[][] timeAndDeltaY) {
            double groundY = originY + ELEVATOR_DECK_TOP_OFFSET;
            double maxDelta = 0.0D;
            for (double[] kf : timeAndDeltaY) {
                if (kf[1] > maxDelta) {
                    maxDelta = kf[1];
                }
            }
            if (maxDelta <= 0.5D) {
                return List.of(new ElevatorStop("ground", groundY));
            }
            return List.of(
                    new ElevatorStop("ground", groundY),
                    new ElevatorStop("top_deck", groundY + maxDelta)
            );
        }

        public int stopCount() {
            return this.stops.size();
        }

        public ElevatorStop getStop(int index) {
            if (this.stops.isEmpty()) {
                return new ElevatorStop("ground", this.originY + ELEVATOR_DECK_TOP_OFFSET);
            }
            int clamped = Math.max(0, Math.min(index, this.stops.size() - 1));
            return this.stops.get(clamped);
        }

        public int nearestStopIndex(double localY) {
            if (this.stops.isEmpty()) {
                return 0;
            }
            int best = 0;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < this.stops.size(); i++) {
                double dist = Math.abs(this.stops.get(i).floorTopLocalY() - localY);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = i;
                }
            }
            return best;
        }

        public double maxFloorTopY() {
            double maxY = this.originY + ELEVATOR_DECK_TOP_OFFSET;
            for (ElevatorStop stop : this.stops) {
                if (stop.floorTopLocalY() > maxY) {
                    maxY = stop.floorTopLocalY();
                }
            }
            for (double[] kf : this.timeAndDeltaY) {
                double y = this.originY + kf[1] + ELEVATOR_DECK_TOP_OFFSET;
                if (y > maxY) {
                    maxY = y;
                }
            }
            return maxY;
        }

        public double sampleY(long gameTime) {
            return this.sampleY((double) gameTime / 20.0);
        }

        public double sampleY(long gameTime, float partialTick) {
            return this.sampleY(((double) gameTime + (double) partialTick) / 20.0);
        }

        /**
         * Returns the walkable top surface Y of the elevator cabin deck in local platform blocks.
         */
        public double sampleFloorTopY(long gameTime) {
            return this.sampleY(gameTime) + ELEVATOR_DECK_TOP_OFFSET;
        }

        /**
         * Computes the exact world-space horizontal AABB of the elevator cabin floor across all four
         * horizontal platform facings, matching {@code HangarTerminalBlockEntityRenderer}.
         */
        public net.minecraft.world.phys.AABB worldFootprintAabb(
                BlockPos padCenter,
                @Nullable Direction facing,
                double minWorldY,
                double maxWorldY
        ) {
            double lx0 = this.originX + this.minFootprintX;
            double lx1 = this.originX + this.maxFootprintX;
            double lz0 = this.originZ + this.minFootprintZ;
            double lz1 = this.originZ + this.maxFootprintZ;
            double cx = padCenter.getX() + 0.5;
            double cz = padCenter.getZ() + 0.5;
            Direction dir = facing != null ? facing : Direction.NORTH;
            double wx0;
            double wx1;
            double wz0;
            double wz1;
            switch (dir) {
                case EAST -> {
                    wx0 = cx - lz1;
                    wx1 = cx - lz0;
                    wz0 = cz + lx0;
                    wz1 = cz + lx1;
                }
                case SOUTH -> {
                    wx0 = cx - lx1;
                    wx1 = cx - lx0;
                    wz0 = cz - lz1;
                    wz1 = cz - lz0;
                }
                case WEST -> {
                    wx0 = cx + lz0;
                    wx1 = cx + lz1;
                    wz0 = cz - lx1;
                    wz1 = cz - lx0;
                }
                default -> {
                    wx0 = cx + lx0;
                    wx1 = cx + lx1;
                    wz0 = cz + lz0;
                    wz1 = cz + lz1;
                }
            }
            return new net.minecraft.world.phys.AABB(
                    Math.min(wx0, wx1),
                    minWorldY,
                    Math.min(wz0, wz1),
                    Math.max(wx0, wx1),
                    maxWorldY,
                    Math.max(wz0, wz1)
            );
        }

        /**
         * Evaluates the elevator Y coordinate in local platform blocks at {@code timeSeconds}
         * using the exact same cyclic Catmull-Rom spline as {@code PlatformRuntimeModel.Bone#sampleTrack}.
         */
        public double sampleY(double timeSeconds) {
            double[][] kfs = this.timeAndDeltaY;
            int n = kfs.length;
            if (this.duration <= 0.0 || n == 0) {
                return this.originY;
            }
            if (n == 1) {
                return this.originY + kfs[0][1];
            }
            double t = timeSeconds % this.duration;
            if (t < 0.0) {
                t += this.duration;
            }
            if (t <= kfs[0][0]) {
                return this.originY + kfs[0][1];
            }
            int last = n - 1;
            if (t >= kfs[last][0]) {
                return this.originY + kfs[last][1];
            }

            int i = 0;
            while (i < last - 1 && kfs[i + 1][0] <= t) {
                i++;
            }
            double span = kfs[i + 1][0] - kfs[i][0];
            double u = span > 1.0E-6 ? (t - kfs[i][0]) / span : 0.0;

            if (n == 2) {
                return this.originY + kfs[i][1] + (kfs[i + 1][1] - kfs[i][1]) * u;
            }

            boolean closingSeam = Math.abs(kfs[0][0]) < 1.0E-4
                    && Math.abs(kfs[0][1] - kfs[last][1]) < 0.05;
            int idxPrev = closingSeam ? (i == 0 ? n - 2 : i - 1) : Math.max(0, i - 1);
            int idxNext = closingSeam ? (i + 1 == last ? 1 : i + 2) : Math.min(last, i + 2);

            double p0 = kfs[idxPrev][1];
            double p1 = kfs[i][1];
            double p2 = kfs[i + 1][1];
            double p3 = kfs[idxNext][1];
            double u2 = u * u;
            double u3 = u2 * u;

            double deltaY = 0.5 * (
                    2.0 * p1
                            + (-p0 + p2) * u
                            + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * u2
                            + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * u3
            );
            return this.originY + deltaY;
        }
    }

    private static final Map<String, ElevatorTrack> ELEVATOR_TRACKS = Map.of(
            "vertical_5x5", new ElevatorTrack(-8.5, 0.875, -6.375, -1.1, 1.1, -1.09375, 1.09375, 30.0,
                    new double[][]{{0.0, 0.0}, {8.0, 10.9375}, {18.0, 16.84375}, {26.0, 5.03125}, {30.0, 0.0}}),
            "vertical_7x7", new ElevatorTrack(0.0, 0.875, -9.625, -1.09375, 1.09375, -1.1, 1.1, 30.0,
                    new double[][]{{0.0, 0.0}, {10.0, 23.5625}, {20.0, 26.28125}, {30.0, 0.0}}),
            "vertical_9x9", new ElevatorTrack(-10.375, 0.875, 0.0, -1.1, 1.1, -1.09375, 1.09375, 30.0,
                    new double[][]{{0.0, 0.0}, {10.0, 30.875}, {20.0, 36.4}, {30.0, 0.0}}),
            "vertical_11x11", new ElevatorTrack(-10.0, 0.875, -2.875, -1.09375, 1.09375, -1.1, 1.1, 30.0,
                    new double[][]{{0.0, 0.0}, {12.0, 43.75}, {24.0, 31.25}, {30.0, 0.0}})
    );

    public static @org.jetbrains.annotations.Nullable ElevatorTrack getElevatorTrack(PlatformType type, PlatformSize size) {
        if (type != PlatformType.VERTICAL || size == null) {
            return null;
        }
        CollisionMap map = getCollisionMap(type, size);
        if (map.elevatorTrack() != null) {
            return map.elevatorTrack();
        }
        return ELEVATOR_TRACKS.get(size.modelKey(type));
    }

    public static @org.jetbrains.annotations.Nullable CrewBridgeSpec getCrewBridgeSpec(PlatformType type, PlatformSize size) {
        if (type != PlatformType.VERTICAL || size == null) {
            return null;
        }
        return getCollisionMap(type, size).crewBridgeSpec();
    }

    public static List<CollisionVoxel> get(PlatformType type, PlatformSize size) {
        return getCollisionMap(type, size).voxels();
    }

    public static List<LightVoxel> getLights(PlatformType type, PlatformSize size) {
        return getCollisionMap(type, size).lights();
    }

    public static List<LightVoxel> getLightsByModelKey(String modelKey, List<PlatformBlueprint.IoPort> ioPorts) {
        return getCollisionMapByKey(modelKey, ioPorts).lights();
    }

    public static int getLightLevel(PlatformType type, PlatformSize size, BlockPos localPos) {
        if (localPos == null) {
            return 0;
        }
        return getCollisionMap(type, size).lightByLocalPos().get(localPos.asLong());
    }

    public static int getLightLevelByModelKey(String modelKey, List<PlatformBlueprint.IoPort> ioPorts, BlockPos localPos) {
        if (modelKey == null || localPos == null) {
            return 0;
        }
        return getCollisionMapByKey(modelKey, ioPorts).lightByLocalPos().get(localPos.asLong());
    }

    /**
     * Computes the combined real block light emission (0..15) for a platform proxy at {@code localPos},
     * assuming all lighting zones are enabled.
     */
    public static int getEffectiveLightLevel(
            String platformModelKey,
            List<PlatformBlueprint.IoPort> ioPorts,
            int activeLabMask,
            @Nullable List<PlatformUpgradeSlotState> slots,
            BlockPos localPos
    ) {
        return getEffectiveLightLevel(platformModelKey, ioPorts, activeLabMask, slots, localPos, PlatformLightingZone.ALL_MASK);
    }

    /**
     * Computes the combined real block light emission (0..15) for a platform proxy at {@code localPos},
     * taking the maximum across enabled lighting zones (deck, tower/upper gantry, active Campus Labs,
     * and operational structural upgrades).
     */
    public static int getEffectiveLightLevel(
            String platformModelKey,
            List<PlatformBlueprint.IoPort> ioPorts,
            int activeLabMask,
            @Nullable List<PlatformUpgradeSlotState> slots,
            BlockPos localPos,
            int effectiveLightingZoneMask
    ) {
        if (platformModelKey == null || localPos == null || effectiveLightingZoneMask == 0) {
            return 0;
        }
        long key = localPos.asLong();
        CollisionMap baseMap = getCollisionMapByKey(platformModelKey, ioPorts);
        boolean useTowerZone = baseMap.hasTowerLights() && localPos.getY() >= PlatformLightingZone.TOWER_MIN_LOCAL_Y;
        boolean baseZoneLit = useTowerZone
                ? PlatformLightingZone.TOWER.isEnabledIn(effectiveLightingZoneMask)
                : PlatformLightingZone.DECK.isEnabledIn(effectiveLightingZoneMask);

        int best = baseZoneLit ? baseMap.lightByLocalPos().get(key) : 0;
        if (activeLabMask != 0 && "vertical_11x11".equals(platformModelKey)) {
            for (CampusLabType lab : CampusLabType.values()) {
                if (lab.isActiveIn(activeLabMask)
                        && PlatformLightingZone.forCampusLab(lab).isEnabledIn(effectiveLightingZoneMask)) {
                    int lvl = getCampusLab(lab).lightByLocalPos().get(key);
                    if (lvl > best) {
                        best = lvl;
                    }
                }
            }
        }
        if (baseZoneLit && slots != null && !slots.isEmpty()) {
            for (int i = 0; i < slots.size(); i++) {
                PlatformUpgradeSlotState slot = slots.get(i);
                if (slot == null || !slot.isOperational() || slot.family() == null || slot.tier() == null) {
                    continue;
                }
                PlatformUpgradeAnchorRegistry.UpgradeAnchor anchor = PlatformUpgradeAnchorRegistry.get(platformModelKey, slot.family());
                if (anchor == null) {
                    continue;
                }
                int lvl = getUpgrade(anchor.resolveModelKey(slot.family(), slot.tier())).lightByLocalPos().get(key);
                if (lvl > best) {
                    best = lvl;
                }
            }
        }
        return best;
    }

    public static boolean hasTowerLights(String modelKey, List<PlatformBlueprint.IoPort> ioPorts) {
        if (modelKey == null) {
            return false;
        }
        return getCollisionMapByKey(modelKey, ioPorts).hasTowerLights();
    }

    public static List<BlockPos> getLightingPanelLocalPositions(String modelKey, List<PlatformBlueprint.IoPort> ioPorts) {
        if (modelKey == null) {
            return List.of();
        }
        return getCollisionMapByKey(modelKey, ioPorts).lightingPanelLocalPositions();
    }

    /**
     * Returns {@code true} if {@code proxyPos} belongs to the platform's central lighting breaker cabinet.
     */
    public static boolean isLightingPanel(
            String modelKey,
            List<PlatformBlueprint.IoPort> ioPorts,
            Direction facing,
            BlockPos padCenter,
            BlockPos proxyPos
    ) {
        if (modelKey == null || padCenter == null || proxyPos == null) {
            return false;
        }
        CollisionMap map = getCollisionMapByKey(modelKey, ioPorts);
        if (map.lightingPanelVoxels().isEmpty()) {
            return false;
        }
        return map.lightingPanelVoxels().contains(toLocalKey(facing, padCenter, proxyPos));
    }

    /**
     * Resolves which lighting zone (if any) is toggled by a physical wall light switch at {@code proxyPos},
     * checking both base platform switches and active Campus Lab switches.
     */
    public static @Nullable PlatformLightingZone resolveLightSwitch(
            String modelKey,
            List<PlatformBlueprint.IoPort> ioPorts,
            Direction facing,
            BlockPos padCenter,
            BlockPos proxyPos,
            int activeLabMask
    ) {
        if (modelKey == null || padCenter == null || proxyPos == null) {
            return null;
        }
        long localKey = toLocalKey(facing, padCenter, proxyPos);
        CollisionMap baseMap = getCollisionMapByKey(modelKey, ioPorts);
        PlatformLightingZone baseZone = baseMap.lightSwitchByVoxel().get(localKey);
        if (baseZone != null) {
            return baseZone;
        }
        if (activeLabMask != 0 && "vertical_11x11".equals(modelKey)) {
            for (CampusLabType lab : CampusLabType.values()) {
                if (!lab.isActiveIn(activeLabMask)) {
                    continue;
                }
                PlatformLightingZone labZone = getCampusLab(lab).lightSwitchByVoxel().get(localKey);
                if (labZone != null) {
                    return labZone;
                }
            }
        }
        return null;
    }

    /**
     * Loads and caches a pre-voxelized collision map by explicit {@code modelKey} (e.g.
     * {@code "landing_pad_3x3"}, {@code "vehicle_pad_5x5"}), filtering out any outward I/O port
     * connection cells so pipes, wires, and loaders can always connect cleanly.
     */
    public static List<CollisionVoxel> getByModelKey(String modelKey, List<PlatformBlueprint.IoPort> ioPorts) {
        return getCollisionMapByKey(modelKey, ioPorts).voxels();
    }

    /**
     * Resolves the pixel-accurate {@link VoxelShape} for a secondary platform proxy keyed by
     * {@code modelKey} (such as {@code LandingPadTerminal} or {@code VehiclePadTerminal}).
     */
    public static @Nullable VoxelShape getExactVoxelShapeByKey(
            String modelKey,
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos,
            List<PlatformBlueprint.IoPort> ioPorts
    ) {
        if (modelKey == null || padCenter == null || worldPos == null) {
            return null;
        }
        CollisionMap map = getCollisionMapByKey(modelKey, ioPorts);
        return lookupExactShape(map, facing, padCenter, worldPos);
    }

    /**
     * Resolves the pre-baked pixel-accurate {@link VoxelShape} for a formed platform proxy at
     * {@code worldPos} in O(1) time with zero allocations.
     *
     * <p>Returns {@link Shapes#empty()} when a valid collision map is loaded for this platform
     * and the local voxel is not solid (clearing any stale phantom proxies from older worlds),
     * or {@code null} when no collision map is available so the caller falls back to {@link BoundsShape}.
     */
    public static @Nullable VoxelShape getExactVoxelShape(
            PlatformType type,
            PlatformSize size,
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos
    ) {
        if (padCenter == null || worldPos == null) {
            return null;
        }
        CollisionMap map = getCollisionMap(type, size);
        return lookupExactShape(map, facing, padCenter, worldPos);
    }

    /**
     * Loads and caches the pre-transformed collision map, workbench zones, and external wall I/O specs
     * for one of the four {@code vertical_11x11} Campus Laboratories.
     */
    public static CampusLabCollisionMap getCampusLab(CampusLabType lab) {
        if (lab == null) {
            return CampusLabCollisionMap.empty(CampusLabType.ENGINEERING_ANNEX);
        }
        return CAMPUS_LAB_CACHE.computeIfAbsent(lab, PlatformCollisionRegistry::loadCampusLabFromClasspath);
    }

    /**
     * Resolves the pre-baked pixel-accurate {@link VoxelShape} for a single Campus Lab at {@code worldPos},
     * or {@code null} when that coordinate is not occupied by this lab.
     */
    public static @Nullable VoxelShape getCampusLabExactVoxelShape(
            CampusLabType lab,
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos
    ) {
        if (lab == null || padCenter == null || worldPos == null) {
            return null;
        }
        CampusLabCollisionMap map = getCampusLab(lab);
        if (map.voxels().isEmpty()) {
            return null;
        }
        long localKey = toLocalKey(facing, padCenter, worldPos);
        return map.shapesFor(facing).get(localKey);
    }

    /**
     * Loads and caches the pre-voxelized collision map for an integrated structural platform upgrade
     * ({@code data/galacticraft/platform_collision/upgrades/<structModelKey>.json}).
     */
    public static UpgradeCollisionMap getUpgrade(String structModelKey) {
        if (structModelKey == null || structModelKey.isEmpty()) {
            return UpgradeCollisionMap.empty("");
        }
        return UPGRADE_CACHE.computeIfAbsent(structModelKey, PlatformCollisionRegistry::loadUpgradeFromClasspath);
    }

    /**
     * Resolves the pixel-accurate {@link VoxelShape} contributed by a single structural upgrade model
     * at {@code worldPos}, or {@code null} when this upgrade does not occupy {@code worldPos}.
     */
    public static @Nullable VoxelShape getUpgradeExactVoxelShape(
            String structModelKey,
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos
    ) {
        if (structModelKey == null || structModelKey.isEmpty() || padCenter == null || worldPos == null) {
            return null;
        }
        UpgradeCollisionMap map = getUpgrade(structModelKey);
        if (map.voxels().isEmpty()) {
            return null;
        }
        long localKey = toLocalKey(facing, padCenter, worldPos);
        return map.shapesFor(facing).get(localKey);
    }

    /**
     * Unions {@code baseShape} with every operational structural upgrade installed on the given platform.
     */
    public static @Nullable VoxelShape unionOperationalUpgradeShapes(
            String platformModelKey,
            List<PlatformUpgradeSlotState> slots,
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos,
            @Nullable VoxelShape baseShape
    ) {
        if (platformModelKey == null || slots == null || slots.isEmpty() || padCenter == null || worldPos == null) {
            return baseShape;
        }
        VoxelShape combined = baseShape != null ? baseShape : Shapes.empty();
        boolean anyUpgradeHit = false;
        long localKey = toLocalKey(facing, padCenter, worldPos);
        for (int i = 0; i < slots.size(); i++) {
            PlatformUpgradeSlotState slot = slots.get(i);
            if (slot == null || !slot.isOperational() || slot.family() == null || slot.tier() == null) {
                continue;
            }
            PlatformUpgradeAnchorRegistry.UpgradeAnchor anchor = PlatformUpgradeAnchorRegistry.get(platformModelKey, slot.family());
            if (anchor == null) {
                continue;
            }
            String structKey = anchor.resolveModelKey(slot.family(), slot.tier());
            UpgradeCollisionMap map = getUpgrade(structKey);
            if (map.voxels().isEmpty()) {
                continue;
            }
            VoxelShape upgShape = map.shapesFor(facing).get(localKey);
            if (upgShape != null && !upgShape.isEmpty()) {
                combined = combined.isEmpty() ? upgShape : Shapes.or(combined, upgShape);
                anyUpgradeHit = true;
            }
        }
        return anyUpgradeHit ? combined : baseShape;
    }

    /**
     * Combines the base {@code vertical_11x11} platform collision shape with any active Campus Lab
     * shapes occupying the same voxel (with the NW Cleanroom hermetic gate closed).
     */
    public static @Nullable VoxelShape getCombinedVertical11x11Shape(
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos,
            int activeLabMask
    ) {
        return getCombinedVertical11x11Shape(facing, padCenter, worldPos, activeLabMask, false);
    }

    /**
     * Combines the base {@code vertical_11x11} platform collision shape with any active Campus Lab
     * shapes and dynamic interactive door states occupying {@code worldPos}.
     */
    public static @Nullable VoxelShape getCombinedVertical11x11Shape(
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos,
            int activeLabMask,
            boolean cleanroomDoorOpen
    ) {
        if (padCenter == null || worldPos == null) {
            return null;
        }
        VoxelShape baseShape = getExactVoxelShape(PlatformType.VERTICAL, PlatformSize.SIZE_11X11, facing, padCenter, worldPos);
        if (activeLabMask == 0) {
            return baseShape;
        }
        long localKey = toLocalKey(facing, padCenter, worldPos);
        VoxelShape combined = baseShape != null ? baseShape : Shapes.empty();
        boolean anyLabHit = false;
        for (CampusLabType lab : CampusLabType.values()) {
            if (!lab.isActiveIn(activeLabMask)) {
                continue;
            }
            CampusLabCollisionMap labMap = getCampusLab(lab);
            VoxelShape labShape = labMap.shapesFor(facing).get(localKey);
            if (labShape != null && !labShape.isEmpty()) {
                combined = combined.isEmpty() ? labShape : Shapes.or(combined, labShape);
                anyLabHit = true;
            }
            if (!cleanroomDoorOpen && lab == CampusLabType.CLEANROOM_PAYLOAD && !labMap.doors().isEmpty()) {
                for (CampusLabDoorSpec door : labMap.doors()) {
                    VoxelShape doorShape = door.closedShapesFor(facing).get(localKey);
                    if (doorShape != null && !doorShape.isEmpty()) {
                        combined = combined.isEmpty() ? doorShape : Shapes.or(combined, doorShape);
                        anyLabHit = true;
                    }
                }
            }
        }
        return anyLabHit ? combined : baseShape;
    }

    /**
     * Resolves whether {@code proxyPos} belongs to an interactive Campus Lab door button panel
     * (e.g. the NW Cleanroom hermetic transfer gate interior/exterior button).
     */
    public static @Nullable CampusLabDoorSpec resolveCampusLabDoorButton(
            Direction facing,
            BlockPos padCenter,
            BlockPos proxyPos,
            int activeLabMask
    ) {
        if (padCenter == null || proxyPos == null || activeLabMask == 0) {
            return null;
        }
        long localKey = toLocalKey(facing, padCenter, proxyPos);
        for (CampusLabType lab : CampusLabType.values()) {
            if (!lab.isActiveIn(activeLabMask)) {
                continue;
            }
            CampusLabCollisionMap map = getCampusLab(lab);
            CampusLabDoorSpec door = map.doorButtonByVoxel().get(localKey);
            if (door != null) {
                return door;
            }
        }
        return null;
    }

    /**
     * Resolves which interactive Campus Lab workbench (if any) owns {@code proxyPos} on an assembled
     * {@code vertical_11x11} platform.
     */
    public static @Nullable CampusLabWorkbenchType resolveCampusLabWorkbench(
            Direction facing,
            BlockPos padCenter,
            BlockPos proxyPos,
            int activeLabMask
    ) {
        if (padCenter == null || proxyPos == null || activeLabMask == 0) {
            return null;
        }
        long localKey = toLocalKey(facing, padCenter, proxyPos);
        for (CampusLabType lab : CampusLabType.values()) {
            if (!lab.isActiveIn(activeLabMask)) {
                continue;
            }
            CampusLabCollisionMap map = getCampusLab(lab);
            CampusLabWorkbenchType direct = map.workbenchByVoxel().get(localKey);
            if (direct != null) {
                return direct;
            }
        }
        return null;
    }

    /**
     * Resolves whether {@code proxyPos} is one of the 12 external wall I/O ports
     * ({@code energy}, {@code fluid}, {@code item}) belonging to an operational Campus Lab.
     */
    public static @Nullable ResolvedCampusLabIoPort resolveCampusLabIoPort(
            Direction facing,
            BlockPos padCenter,
            BlockPos proxyPos,
            int activeLabMask
    ) {
        if (padCenter == null || proxyPos == null || activeLabMask == 0) {
            return null;
        }
        long localKey = toLocalKey(facing, padCenter, proxyPos);
        for (CampusLabType lab : CampusLabType.values()) {
            if (!lab.isActiveIn(activeLabMask)) {
                continue;
            }
            CampusLabCollisionMap map = getCampusLab(lab);
            CampusLabIoPortSpec direct = map.ioPortByVoxel().get(localKey);
            if (direct != null) {
                return new ResolvedCampusLabIoPort(lab, direct);
            }
        }
        return null;
    }

    private static long toLocalKey(@Nullable Direction facing, BlockPos padCenter, BlockPos worldPos) {
        int dx = worldPos.getX() - padCenter.getX();
        int dy = worldPos.getY() - padCenter.getY();
        int dz = worldPos.getZ() - padCenter.getZ();
        int lx;
        int lz;
        Direction dir = facing != null ? facing : Direction.NORTH;
        switch (dir) {
            case EAST -> {
                lx = dz;
                lz = -dx;
            }
            case SOUTH -> {
                lx = -dx;
                lz = -dz;
            }
            case WEST -> {
                lx = -dz;
                lz = dx;
            }
            default -> {
                lx = dx;
                lz = dz;
            }
        }
        return BlockPos.asLong(lx, dy, lz);
    }

    private static @Nullable VoxelShape lookupExactShape(
            CollisionMap map,
            Direction facing,
            BlockPos padCenter,
            BlockPos worldPos
    ) {
        if (map.voxels().isEmpty()) {
            return null;
        }
        Direction dir = facing != null ? facing : Direction.NORTH;
        long localKey = toLocalKey(dir, padCenter, worldPos);
        VoxelShape shape = map.shapesFor(dir).get(localKey);
        return shape != null ? shape : Shapes.empty();
    }

    private static CollisionMap getCollisionMap(PlatformType type, PlatformSize size) {
        PlatformType resolvedType = type != null ? type : PlatformType.VERTICAL;
        PlatformSize resolvedSize = PlatformSize.clampForType(resolvedType, size != null ? size : PlatformSize.SIZE_1X1);
        String modelKey = resolvedSize.modelKey(resolvedType);
        return CACHE.computeIfAbsent(modelKey, k -> {
            PlatformBlueprint bp = PlatformBlueprintRegistry.get(resolvedType, resolvedSize);
            return loadFromClasspath(k, bp.ioPorts());
        });
    }

    private static CollisionMap getCollisionMapByKey(String modelKey, List<PlatformBlueprint.IoPort> ioPorts) {
        if (modelKey == null || modelKey.isEmpty()) {
            return CollisionMap.EMPTY;
        }
        return CACHE.computeIfAbsent(modelKey, k -> loadFromClasspath(k, ioPorts != null ? ioPorts : List.of()));
    }

    /**
     * Returns the full local-space bounding box occupied by the assembled platform (union of its
     * 3D collision voxels and structural blueprint bounds) so preview renderers can outline the
     * entire area the platform will occupy.
     */
    public static Bounds getOccupiedBounds(PlatformType type, PlatformSize size) {
        PlatformType resolvedType = type != null ? type : PlatformType.VERTICAL;
        PlatformSize resolvedSize = PlatformSize.clampForType(resolvedType, size != null ? size : PlatformSize.SIZE_1X1);
        String modelKey = resolvedSize.modelKey(resolvedType);
        return BOUNDS_CACHE.computeIfAbsent(modelKey, key -> {
            PlatformBlueprint bp = PlatformBlueprintRegistry.get(resolvedType, resolvedSize);
            int minX = bp.minX();
            int minY = 0;
            int minZ = bp.minZ();
            int maxX = bp.maxX();
            int maxY = bp.maxY();
            int maxZ = bp.maxZ();
            for (CollisionVoxel voxel : get(resolvedType, resolvedSize)) {
                BlockPos p = voxel.localPos();
                if (p.getX() < minX) minX = p.getX();
                if (p.getY() < minY) minY = p.getY();
                if (p.getZ() < minZ) minZ = p.getZ();
                if (p.getX() > maxX) maxX = p.getX();
                if (p.getY() > maxY) maxY = p.getY();
                if (p.getZ() > maxZ) maxZ = p.getZ();
            }
            return new Bounds(minX, minY, minZ, maxX, maxY, maxZ);
        });
    }

    private static CollisionMap loadFromClasspath(String modelKey, List<PlatformBlueprint.IoPort> ioPorts) {
        String resourcePath = "data/galacticraft/platform_collision/" + modelKey + ".json";
        try (InputStream stream = PlatformCollisionRegistry.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                Constant.LOGGER.warn("Missing platform collision voxel map '{}'; falling back to blueprint entries.", resourcePath);
                return CollisionMap.EMPTY;
            }
            // Keep the outward connection cells of the lateral perimeter I/O ports clear of collision proxies
            // so players can always place pipes, wires, FuelLoaders, and CargoLoaders directly on every port.
            it.unimi.dsi.fastutil.longs.LongOpenHashSet reservedOutwardIoCells = new it.unimi.dsi.fastutil.longs.LongOpenHashSet(Math.max(4, ioPorts.size()));
            for (PlatformBlueprint.IoPort port : ioPorts) {
                BlockPos outward = port.localPos().relative(port.localOutwardFacing());
                reservedOutwardIoCells.add(outward.asLong());
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray voxelsArr = root.getAsJsonArray("voxels");
                if (voxelsArr == null || voxelsArr.isEmpty()) {
                    return CollisionMap.EMPTY;
                }
                int count = voxelsArr.size();
                List<CollisionVoxel> result = new ArrayList<>(count);
                Long2ObjectOpenHashMap<VoxelShape> northMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> eastMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> southMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> westMap = new Long2ObjectOpenHashMap<>(count);
                Map<String, VoxelShape[]> shapeIntern = new HashMap<>();

                for (JsonElement elem : voxelsArr) {
                    JsonArray row = elem.getAsJsonArray();
                    if (row.size() < 4) {
                        continue;
                    }
                    int x = row.get(0).getAsInt();
                    int y = row.get(1).getAsInt();
                    int z = row.get(2).getAsInt();
                    long localKey = BlockPos.asLong(x, y, z);
                    if (reservedOutwardIoCells.contains(localKey)) {
                        continue;
                    }
                    BoundsShape fallback = parseShape(row.get(3).getAsString());
                    result.add(new CollisionVoxel(new BlockPos(x, y, z), fallback));
                    if (row.size() >= 5 && row.get(4).isJsonArray()) {
                        JsonArray boxesArr = row.get(4).getAsJsonArray();
                        VoxelShape[] rotated = buildRotatedShapes(boxesArr, fallback, shapeIntern);
                        northMap.put(localKey, rotated[0]);
                        eastMap.put(localKey, rotated[1]);
                        southMap.put(localKey, rotated[2]);
                        westMap.put(localKey, rotated[3]);
                    } else {
                        VoxelShape base = fallback.getCollisionShape();
                        northMap.put(localKey, base);
                        eastMap.put(localKey, base);
                        southMap.put(localKey, base);
                        westMap.put(localKey, base);
                    }
                }
                ElevatorTrack elevatorTrack = parseElevatorTrack(root.getAsJsonObject("elevator"));
                CrewBridgeSpec crewBridgeSpec = parseCrewBridgeSpec(root.getAsJsonObject("crew_bridge"));
                Long2IntOpenHashMap lightMap = emptyLightMap();
                List<LightVoxel> lightList = parseLights(root.getAsJsonArray("lights"), reservedOutwardIoCells, lightMap);
                boolean hasTowerLights = false;
                for (LightVoxel lv : lightList) {
                    if (lv.localPos().getY() >= PlatformLightingZone.TOWER_MIN_LOCAL_Y) {
                        hasTowerLights = true;
                        break;
                    }
                }
                LongOpenHashSet panelVoxelSet = new LongOpenHashSet();
                List<BlockPos> panelPositions = parseLocalPosList(root.getAsJsonArray("lighting_panel_voxels"), reservedOutwardIoCells, panelVoxelSet);
                Long2ObjectOpenHashMap<PlatformLightingZone> switchByVoxel = new Long2ObjectOpenHashMap<>();
                parseLightSwitches(root.getAsJsonArray("light_switches"), reservedOutwardIoCells, switchByVoxel);
                return new CollisionMap(
                        List.copyOf(result),
                        northMap,
                        eastMap,
                        southMap,
                        westMap,
                        elevatorTrack,
                        crewBridgeSpec,
                        lightList,
                        lightMap,
                        hasTowerLights,
                        panelPositions,
                        panelVoxelSet,
                        switchByVoxel
                );
            }
        } catch (Exception e) {
            Constant.LOGGER.error("Failed to load platform collision voxel map '{}'", resourcePath, e);
            return CollisionMap.EMPTY;
        }
    }

    private static @Nullable CrewBridgeSpec parseCrewBridgeSpec(@Nullable JsonObject obj) {
        if (obj == null) {
            return null;
        }
        JsonArray anchor = obj.getAsJsonArray("anchor");
        JsonArray transit = obj.getAsJsonArray("transit");
        if (anchor == null || anchor.size() < 2 || transit == null || transit.size() < 4) {
            return null;
        }
        String extendDir = obj.has("extend_dir") ? obj.get("extend_dir").getAsString() : "east";
        double swMinX = Double.NaN;
        double swMaxX = Double.NaN;
        double swMinZ = Double.NaN;
        double swMaxZ = Double.NaN;
        if (obj.has("side_walk") && obj.get("side_walk").isJsonArray()) {
            JsonArray sw = obj.getAsJsonArray("side_walk");
            if (sw.size() >= 4) {
                swMinX = sw.get(0).getAsDouble();
                swMaxX = sw.get(1).getAsDouble();
                swMinZ = sw.get(2).getAsDouble();
                swMaxZ = sw.get(3).getAsDouble();
            }
        }
        return new CrewBridgeSpec(
                extendDir,
                anchor.get(0).getAsDouble(),
                anchor.get(1).getAsDouble(),
                obj.get("min_y").getAsDouble(),
                obj.get("max_y").getAsDouble(),
                obj.get("parked_y").getAsDouble(),
                obj.has("min_reach") ? obj.get("min_reach").getAsDouble() : 0.0D,
                obj.get("max_reach").getAsDouble(),
                obj.has("half_width") ? obj.get("half_width").getAsDouble() : 0.875D,
                transit.get(0).getAsDouble(),
                transit.get(1).getAsDouble(),
                transit.get(2).getAsDouble(),
                transit.get(3).getAsDouble(),
                swMinX,
                swMaxX,
                swMinZ,
                swMaxZ
        );
    }

    private static @Nullable ElevatorTrack parseElevatorTrack(@Nullable JsonObject elevObj) {
        if (elevObj == null) {
            return null;
        }
        JsonArray orig = elevObj.getAsJsonArray("origin");
        JsonArray kfsArr = elevObj.getAsJsonArray("keyframes");
        if (orig == null || orig.size() < 3 || kfsArr == null || kfsArr.isEmpty()) {
            return null;
        }
        double ox = orig.get(0).getAsDouble();
        double oy = orig.get(1).getAsDouble();
        double oz = orig.get(2).getAsDouble();
        double minFx = -1.1;
        double maxFx = 1.1;
        double minFz = -1.1;
        double maxFz = 1.1;
        JsonArray fp = elevObj.getAsJsonArray("footprint");
        if (fp != null && fp.size() >= 4) {
            minFx = fp.get(0).getAsDouble();
            maxFx = fp.get(1).getAsDouble();
            minFz = fp.get(2).getAsDouble();
            maxFz = fp.get(3).getAsDouble();
        }
        double dur = elevObj.has("duration") ? elevObj.get("duration").getAsDouble() : 30.0;
        double[][] kfs = new double[kfsArr.size()][2];
        for (int i = 0; i < kfsArr.size(); i++) {
            JsonArray pair = kfsArr.get(i).getAsJsonArray();
            kfs[i][0] = pair.get(0).getAsDouble();
            kfs[i][1] = pair.get(1).getAsDouble();
        }
        String shaftDir = elevObj.has("shaft_dir") ? elevObj.get("shaft_dir").getAsString() : "north";
        double doorWidth = elevObj.has("door_width") ? elevObj.get("door_width").getAsDouble() : 1.4375D;
        List<ElevatorStop> stops = new ArrayList<>();
        if (elevObj.has("stops") && elevObj.get("stops").isJsonArray()) {
            JsonArray stopsArr = elevObj.getAsJsonArray("stops");
            for (int i = 0; i < stopsArr.size(); i++) {
                JsonObject sObj = stopsArr.get(i).getAsJsonObject();
                String sid = sObj.has("id") ? sObj.get("id").getAsString() : ("floor_" + i);
                double sy = sObj.get("y").getAsDouble();
                stops.add(new ElevatorStop(sid, sy));
            }
        }
        if (stops.isEmpty()) {
            return new ElevatorTrack(ox, oy, oz, minFx, maxFx, minFz, maxFz, dur, kfs);
        }
        return new ElevatorTrack(ox, oy, oz, minFx, maxFx, minFz, maxFz, dur, kfs, List.copyOf(stops), shaftDir, doorWidth);
    }

    private static VoxelShape[] buildRotatedShapes(
            JsonArray boxesArr,
            BoundsShape fallback,
            Map<String, VoxelShape[]> intern
    ) {
        int len = boxesArr.size();
        if (len < 6 || (len % 6) != 0) {
            VoxelShape base = fallback.getCollisionShape();
            return new VoxelShape[]{base, base, base, base};
        }
        String key = boxesArr.toString();
        VoxelShape[] cached = intern.get(key);
        if (cached != null) {
            return cached;
        }
        int[] coords = new int[len];
        for (int i = 0; i < len; i++) {
            coords[i] = Math.clamp(boxesArr.get(i).getAsInt(), 0, 16);
        }
        VoxelShape north = buildShapeForFacing(coords, Direction.NORTH, fallback);
        VoxelShape east = buildShapeForFacing(coords, Direction.EAST, fallback);
        VoxelShape south = buildShapeForFacing(coords, Direction.SOUTH, fallback);
        VoxelShape west = buildShapeForFacing(coords, Direction.WEST, fallback);
        VoxelShape[] rotated = new VoxelShape[]{north, east, south, west};
        intern.put(key, rotated);
        return rotated;
    }

    /**
     * Builds a rotated {@link VoxelShape} from flat pixel-space box tuples {@code [x0,y0,z0,x1,y1,z1,...]}
     * matching {@link PlatformBlueprint#toWorldPos(BlockPos, Direction, BlockPos)}.
     */
    public static VoxelShape buildShapeForFacing(int[] pixelBoxes, Direction facing, BoundsShape fallback) {
        VoxelShape acc = Shapes.empty();
        for (int i = 0; i + 5 < pixelBoxes.length; i += 6) {
            int x0 = pixelBoxes[i];
            int y0 = pixelBoxes[i + 1];
            int z0 = pixelBoxes[i + 2];
            int x1 = pixelBoxes[i + 3];
            int y1 = pixelBoxes[i + 4];
            int z1 = pixelBoxes[i + 5];
            if (x1 <= x0 || y1 <= y0 || z1 <= z0) {
                continue;
            }
            int rx0;
            int rz0;
            int rx1;
            int rz1;
            switch (facing != null ? facing : Direction.NORTH) {
                case EAST -> {
                    rx0 = 16 - z1;
                    rz0 = x0;
                    rx1 = 16 - z0;
                    rz1 = x1;
                }
                case SOUTH -> {
                    rx0 = 16 - x1;
                    rz0 = 16 - z1;
                    rx1 = 16 - x0;
                    rz1 = 16 - z0;
                }
                case WEST -> {
                    rx0 = z0;
                    rz0 = 16 - x1;
                    rx1 = z1;
                    rz1 = 16 - x0;
                }
                default -> {
                    rx0 = x0;
                    rz0 = z0;
                    rx1 = x1;
                    rz1 = z1;
                }
            }
            acc = Shapes.or(acc, Block.box(rx0, y0, rz0, rx1, y1, rz1));
        }
        return acc.isEmpty() ? fallback.getCollisionShape() : acc.optimize();
    }

    private static BoundsShape parseShape(String name) {
        if ("SLAB_8PX".equalsIgnoreCase(name)) {
            return BoundsShape.SLAB_8PX;
        }
        if ("FLOOR_4PX".equalsIgnoreCase(name)) {
            return BoundsShape.FLOOR_4PX;
        }
        return BoundsShape.FULL;
    }

    private static Direction parseHorizontalDirection(@Nullable String name) {
        if (name == null) {
            return Direction.NORTH;
        }
        return switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "east" -> Direction.EAST;
            case "south" -> Direction.SOUTH;
            case "west" -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    private static CampusLabCollisionMap loadCampusLabFromClasspath(CampusLabType lab) {
        String resourcePath = "data/galacticraft/platform_collision/" + lab.modelKey() + ".json";
        try (InputStream stream = PlatformCollisionRegistry.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                Constant.LOGGER.warn("Missing campus lab collision map '{}'", resourcePath);
                return CampusLabCollisionMap.empty(lab);
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                CampusLabPlacement placement = new CampusLabPlacement(0.0D, 0.5D, 0.0D, 0);
                if (root.has("bay_placement") && root.get("bay_placement").isJsonObject()) {
                    JsonObject bp = root.getAsJsonObject("bay_placement");
                    JsonArray orig = bp.getAsJsonArray("origin");
                    int rotY = bp.has("rot_y") ? bp.get("rot_y").getAsInt() : 0;
                    if (orig != null && orig.size() >= 3) {
                        placement = new CampusLabPlacement(
                                orig.get(0).getAsDouble(),
                                orig.get(1).getAsDouble(),
                                orig.get(2).getAsDouble(),
                                rotY
                        );
                    }
                }

                JsonArray voxelsArr = root.getAsJsonArray("voxels");
                int count = voxelsArr != null ? voxelsArr.size() : 0;
                List<CollisionVoxel> voxels = new ArrayList<>(count);
                Long2ObjectOpenHashMap<VoxelShape> northMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> eastMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> southMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> westMap = new Long2ObjectOpenHashMap<>(count);
                Map<String, VoxelShape[]> shapeIntern = new HashMap<>();

                if (voxelsArr != null) {
                    for (JsonElement elem : voxelsArr) {
                        JsonArray row = elem.getAsJsonArray();
                        if (row.size() < 4) {
                            continue;
                        }
                        int x = row.get(0).getAsInt();
                        int y = row.get(1).getAsInt();
                        int z = row.get(2).getAsInt();
                        long localKey = BlockPos.asLong(x, y, z);
                        BoundsShape fallback = parseShape(row.get(3).getAsString());
                        voxels.add(new CollisionVoxel(new BlockPos(x, y, z), fallback));
                        if (row.size() >= 5 && row.get(4).isJsonArray()) {
                            VoxelShape[] rotated = buildRotatedShapes(row.get(4).getAsJsonArray(), fallback, shapeIntern);
                            northMap.put(localKey, rotated[0]);
                            eastMap.put(localKey, rotated[1]);
                            southMap.put(localKey, rotated[2]);
                            westMap.put(localKey, rotated[3]);
                        } else {
                            VoxelShape base = fallback.getCollisionShape();
                            northMap.put(localKey, base);
                            eastMap.put(localKey, base);
                            southMap.put(localKey, base);
                            westMap.put(localKey, base);
                        }
                    }
                }

                List<CampusLabWorkbenchZone> workbenches = new ArrayList<>();
                Long2ObjectOpenHashMap<CampusLabWorkbenchType> wbByVoxel = new Long2ObjectOpenHashMap<>();
                if (root.has("workbenches") && root.get("workbenches").isJsonArray()) {
                    for (JsonElement elem : root.getAsJsonArray("workbenches")) {
                        JsonObject wbObj = elem.getAsJsonObject();
                        CampusLabWorkbenchType wbType = CampusLabWorkbenchType.byId(wbObj.get("id").getAsString());
                        if (wbType == null) {
                            continue;
                        }
                        JsonArray bounds = wbObj.getAsJsonArray("bounds");
                        if (bounds == null || bounds.size() < 6) {
                            continue;
                        }
                        List<BlockPos> wbVoxels = new ArrayList<>();
                        if (wbObj.has("voxels") && wbObj.get("voxels").isJsonArray()) {
                            for (JsonElement vElem : wbObj.getAsJsonArray("voxels")) {
                                JsonArray vRow = vElem.getAsJsonArray();
                                if (vRow.size() >= 3) {
                                    BlockPos pos = new BlockPos(vRow.get(0).getAsInt(), vRow.get(1).getAsInt(), vRow.get(2).getAsInt());
                                    wbVoxels.add(pos);
                                    wbByVoxel.putIfAbsent(pos.asLong(), wbType);
                                }
                            }
                        }
                        workbenches.add(new CampusLabWorkbenchZone(
                                wbType,
                                bounds.get(0).getAsDouble(),
                                bounds.get(1).getAsDouble(),
                                bounds.get(2).getAsDouble(),
                                bounds.get(3).getAsDouble(),
                                bounds.get(4).getAsDouble(),
                                bounds.get(5).getAsDouble(),
                                List.copyOf(wbVoxels)
                        ));
                    }
                }

                List<CampusLabIoPortSpec> ioPorts = new ArrayList<>();
                Long2ObjectOpenHashMap<CampusLabIoPortSpec> ioPortByVoxel = new Long2ObjectOpenHashMap<>();
                if (root.has("io_ports") && root.get("io_ports").isJsonArray()) {
                    for (JsonElement elem : root.getAsJsonArray("io_ports")) {
                        JsonObject pObj = elem.getAsJsonObject();
                        JsonArray posArr = pObj.getAsJsonArray("pos");
                        if (posArr == null || posArr.size() < 3) {
                            continue;
                        }
                        String pType = pObj.has("type") ? pObj.get("type").getAsString() : "energy";
                        Direction facing = parseHorizontalDirection(pObj.has("facing") ? pObj.get("facing").getAsString() : "north");
                        BlockPos localPortPos = new BlockPos(posArr.get(0).getAsInt(), posArr.get(1).getAsInt(), posArr.get(2).getAsInt());
                        CampusLabIoPortSpec portSpec = new CampusLabIoPortSpec(pType, localPortPos, facing);
                        ioPorts.add(portSpec);
                        ioPortByVoxel.putIfAbsent(localPortPos.asLong(), portSpec);
                    }
                }

                List<CampusLabDoorSpec> doors = new ArrayList<>();
                Long2ObjectOpenHashMap<CampusLabDoorSpec> doorButtonByVoxel = new Long2ObjectOpenHashMap<>();
                if (root.has("doors") && root.get("doors").isJsonArray()) {
                    for (JsonElement dElem : root.getAsJsonArray("doors")) {
                        JsonObject dObj = dElem.getAsJsonObject();
                        String doorId = dObj.has("id") ? dObj.get("id").getAsString() : "door";
                        JsonArray closedArr = dObj.getAsJsonArray("closed_voxels");
                        int closedCount = closedArr != null ? closedArr.size() : 0;
                        List<CollisionVoxel> closedVoxels = new ArrayList<>(closedCount);
                        Long2ObjectOpenHashMap<VoxelShape> cNorth = new Long2ObjectOpenHashMap<>(closedCount);
                        Long2ObjectOpenHashMap<VoxelShape> cEast = new Long2ObjectOpenHashMap<>(closedCount);
                        Long2ObjectOpenHashMap<VoxelShape> cSouth = new Long2ObjectOpenHashMap<>(closedCount);
                        Long2ObjectOpenHashMap<VoxelShape> cWest = new Long2ObjectOpenHashMap<>(closedCount);
                        if (closedArr != null) {
                            for (JsonElement ce : closedArr) {
                                JsonArray row = ce.getAsJsonArray();
                                if (row.size() < 4) {
                                    continue;
                                }
                                int x = row.get(0).getAsInt();
                                int y = row.get(1).getAsInt();
                                int z = row.get(2).getAsInt();
                                long lKey = BlockPos.asLong(x, y, z);
                                BoundsShape fallback = parseShape(row.get(3).getAsString());
                                closedVoxels.add(new CollisionVoxel(new BlockPos(x, y, z), fallback));
                                if (row.size() >= 5 && row.get(4).isJsonArray()) {
                                    VoxelShape[] rot = buildRotatedShapes(row.get(4).getAsJsonArray(), fallback, shapeIntern);
                                    cNorth.put(lKey, rot[0]);
                                    cEast.put(lKey, rot[1]);
                                    cSouth.put(lKey, rot[2]);
                                    cWest.put(lKey, rot[3]);
                                } else {
                                    VoxelShape base = fallback.getCollisionShape();
                                    cNorth.put(lKey, base);
                                    cEast.put(lKey, base);
                                    cSouth.put(lKey, base);
                                    cWest.put(lKey, base);
                                }
                            }
                        }
                        List<BlockPos> btnVoxels = new ArrayList<>();
                        if (dObj.has("button_voxels") && dObj.get("button_voxels").isJsonArray()) {
                            for (JsonElement be : dObj.getAsJsonArray("button_voxels")) {
                                JsonArray bRow = be.getAsJsonArray();
                                if (bRow.size() >= 3) {
                                    btnVoxels.add(new BlockPos(bRow.get(0).getAsInt(), bRow.get(1).getAsInt(), bRow.get(2).getAsInt()));
                                }
                            }
                        }
                        CampusLabDoorSpec spec = new CampusLabDoorSpec(
                                doorId,
                                List.copyOf(closedVoxels),
                                cNorth,
                                cEast,
                                cSouth,
                                cWest,
                                List.copyOf(btnVoxels)
                        );
                        doors.add(spec);
                        for (BlockPos bp : btnVoxels) {
                            doorButtonByVoxel.putIfAbsent(bp.asLong(), spec);
                        }
                    }
                }

                Long2IntOpenHashMap lightMap = emptyLightMap();
                List<LightVoxel> lightList = parseLights(root.getAsJsonArray("lights"), null, lightMap);
                Long2ObjectOpenHashMap<PlatformLightingZone> labSwitchByVoxel = new Long2ObjectOpenHashMap<>();
                List<BlockPos> labSwitchVoxels = parseLightSwitches(root.getAsJsonArray("light_switches"), null, labSwitchByVoxel);

                return new CampusLabCollisionMap(
                        lab,
                        placement,
                        List.copyOf(voxels),
                        northMap,
                        eastMap,
                        southMap,
                        westMap,
                        List.copyOf(workbenches),
                        wbByVoxel,
                        List.copyOf(ioPorts),
                        ioPortByVoxel,
                        List.copyOf(doors),
                        doorButtonByVoxel,
                        lightList,
                        lightMap,
                        labSwitchVoxels,
                        labSwitchByVoxel
                );
            }
        } catch (Exception e) {
            Constant.LOGGER.error("Failed to load campus lab collision map '{}'", resourcePath, e);
            return CampusLabCollisionMap.empty(lab);
        }
    }

    private static UpgradeCollisionMap loadUpgradeFromClasspath(String structModelKey) {
        String resourcePath = "data/galacticraft/platform_collision/upgrades/" + structModelKey + ".json";
        try (InputStream stream = PlatformCollisionRegistry.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                return UpgradeCollisionMap.empty(structModelKey);
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray voxelsArr = root.getAsJsonArray("voxels");
                int count = voxelsArr != null ? voxelsArr.size() : 0;
                List<CollisionVoxel> voxels = new ArrayList<>(count);
                Long2ObjectOpenHashMap<VoxelShape> northMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> eastMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> southMap = new Long2ObjectOpenHashMap<>(count);
                Long2ObjectOpenHashMap<VoxelShape> westMap = new Long2ObjectOpenHashMap<>(count);
                Map<String, VoxelShape[]> shapeIntern = new HashMap<>();

                if (voxelsArr != null) {
                    for (JsonElement elem : voxelsArr) {
                        JsonArray row = elem.getAsJsonArray();
                        if (row.size() < 4) {
                            continue;
                        }
                        int x = row.get(0).getAsInt();
                        int y = row.get(1).getAsInt();
                        int z = row.get(2).getAsInt();
                        long localKey = BlockPos.asLong(x, y, z);
                        BoundsShape fallback = parseShape(row.get(3).getAsString());
                        voxels.add(new CollisionVoxel(new BlockPos(x, y, z), fallback));
                        if (row.size() >= 5 && row.get(4).isJsonArray()) {
                            VoxelShape[] rotated = buildRotatedShapes(row.get(4).getAsJsonArray(), fallback, shapeIntern);
                            northMap.put(localKey, rotated[0]);
                            eastMap.put(localKey, rotated[1]);
                            southMap.put(localKey, rotated[2]);
                            westMap.put(localKey, rotated[3]);
                        } else {
                            VoxelShape base = fallback.getCollisionShape();
                            northMap.put(localKey, base);
                            eastMap.put(localKey, base);
                            southMap.put(localKey, base);
                            westMap.put(localKey, base);
                        }
                    }
                }

                Long2IntOpenHashMap lightMap = emptyLightMap();
                List<LightVoxel> lightList = parseLights(root.getAsJsonArray("lights"), null, lightMap);

                return new UpgradeCollisionMap(
                        structModelKey,
                        List.copyOf(voxels),
                        northMap,
                        eastMap,
                        southMap,
                        westMap,
                        lightList,
                        lightMap
                );
            }
        } catch (Exception e) {
            Constant.LOGGER.error("Failed to load structural upgrade collision map '{}'", resourcePath, e);
            return UpgradeCollisionMap.empty(structModelKey);
        }
    }

    private static List<LightVoxel> parseLights(
            @Nullable JsonArray lightsArr,
            @Nullable it.unimi.dsi.fastutil.longs.LongOpenHashSet excludedKeys,
            Long2IntOpenHashMap outMap
    ) {
        if (lightsArr == null || lightsArr.isEmpty()) {
            return List.of();
        }
        List<LightVoxel> out = new ArrayList<>(lightsArr.size());
        for (JsonElement elem : lightsArr) {
            if (!elem.isJsonArray()) {
                continue;
            }
            JsonArray row = elem.getAsJsonArray();
            if (row.size() < 4) {
                continue;
            }
            int x = row.get(0).getAsInt();
            int y = row.get(1).getAsInt();
            int z = row.get(2).getAsInt();
            int lvl = Math.clamp(row.get(3).getAsInt(), 0, 15);
            if (lvl <= 0) {
                continue;
            }
            long key = BlockPos.asLong(x, y, z);
            if (excludedKeys != null && excludedKeys.contains(key)) {
                continue;
            }
            int prev = outMap.get(key);
            if (lvl > prev) {
                outMap.put(key, lvl);
            }
            out.add(new LightVoxel(new BlockPos(x, y, z), lvl));
        }
        return List.copyOf(out);
    }

    private static List<BlockPos> parseLocalPosList(
            @Nullable JsonArray arr,
            @Nullable LongOpenHashSet excludedKeys,
            LongOpenHashSet outSet
    ) {
        if (arr == null || arr.isEmpty()) {
            return List.of();
        }
        List<BlockPos> out = new ArrayList<>(arr.size());
        for (JsonElement elem : arr) {
            if (!elem.isJsonArray()) {
                continue;
            }
            JsonArray row = elem.getAsJsonArray();
            if (row.size() < 3) {
                continue;
            }
            int x = row.get(0).getAsInt();
            int y = row.get(1).getAsInt();
            int z = row.get(2).getAsInt();
            long key = BlockPos.asLong(x, y, z);
            if (excludedKeys != null && excludedKeys.contains(key)) {
                continue;
            }
            if (outSet.add(key)) {
                out.add(new BlockPos(x, y, z));
            }
        }
        return List.copyOf(out);
    }

    private static List<BlockPos> parseLightSwitches(
            @Nullable JsonArray switchesArr,
            @Nullable LongOpenHashSet excludedKeys,
            Long2ObjectOpenHashMap<PlatformLightingZone> outMap
    ) {
        if (switchesArr == null || switchesArr.isEmpty()) {
            return List.of();
        }
        List<BlockPos> out = new ArrayList<>();
        for (JsonElement elem : switchesArr) {
            if (!elem.isJsonObject()) {
                continue;
            }
            JsonObject swObj = elem.getAsJsonObject();
            String zoneId = swObj.has("zone") ? swObj.get("zone").getAsString() : "";
            PlatformLightingZone zone = PlatformLightingZone.byId(zoneId);
            if (zone == null || !swObj.has("voxels") || !swObj.get("voxels").isJsonArray()) {
                continue;
            }
            for (JsonElement ve : swObj.getAsJsonArray("voxels")) {
                if (!ve.isJsonArray()) {
                    continue;
                }
                JsonArray row = ve.getAsJsonArray();
                if (row.size() < 3) {
                    continue;
                }
                int x = row.get(0).getAsInt();
                int y = row.get(1).getAsInt();
                int z = row.get(2).getAsInt();
                long key = BlockPos.asLong(x, y, z);
                if (excludedKeys != null && excludedKeys.contains(key)) {
                    continue;
                }
                if (!outMap.containsKey(key)) {
                    outMap.put(key, zone);
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }
}
