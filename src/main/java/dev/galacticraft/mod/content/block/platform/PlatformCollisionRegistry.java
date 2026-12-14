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
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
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

    private PlatformCollisionRegistry() {
    }

    public record CollisionVoxel(BlockPos localPos, BoundsShape shape) {
    }

    public record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    }

    private record CollisionMap(
            List<CollisionVoxel> voxels,
            Long2ObjectOpenHashMap<VoxelShape> northShapes,
            Long2ObjectOpenHashMap<VoxelShape> eastShapes,
            Long2ObjectOpenHashMap<VoxelShape> southShapes,
            Long2ObjectOpenHashMap<VoxelShape> westShapes
    ) {
        static final CollisionMap EMPTY = new CollisionMap(
                List.of(),
                new Long2ObjectOpenHashMap<>(0),
                new Long2ObjectOpenHashMap<>(0),
                new Long2ObjectOpenHashMap<>(0),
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

    /**
     * Exact vertical elevator cabin track matching the animated {@code elevator_cab} bone
     * in {@code platform_runtime/*.json} so the server can synchronize walkable
     * {@link BoundsShape#ELEVATOR_FLOOR} proxies and lift riders smoothly.
     */
    public record ElevatorTrack(
            double originX,
            double originY,
            double originZ,
            double duration,
            double[][] timeAndDeltaY
    ) {
        public double sampleY(long gameTime) {
            if (this.duration <= 0.0 || this.timeAndDeltaY.length == 0) {
                return this.originY;
            }
            double t = ((double) gameTime / 20.0) % this.duration;
            if (t < 0.0) {
                t += this.duration;
            }
            double[][] kfs = this.timeAndDeltaY;
            if (t <= kfs[0][0]) {
                return this.originY + kfs[0][1];
            }
            for (int i = 0; i < kfs.length - 1; i++) {
                double t0 = kfs[i][0];
                double t1 = kfs[i + 1][0];
                if (t <= t1) {
                    double span = t1 - t0;
                    double alpha = span > 1.0E-6 ? (t - t0) / span : 0.0;
                    return this.originY + kfs[i][1] + (kfs[i + 1][1] - kfs[i][1]) * alpha;
                }
            }
            return this.originY + kfs[kfs.length - 1][1];
        }
    }

    private static final Map<String, ElevatorTrack> ELEVATOR_TRACKS = Map.of(
            "vertical_5x5", new ElevatorTrack(-8.5, 0.875, -6.375, 30.0,
                    new double[][]{{0.0, 0.0}, {8.0, 10.5}, {18.0, 17.0625}, {26.0, 5.25}, {30.0, 0.0}}),
            "vertical_7x7", new ElevatorTrack(0.0, 0.875, -9.625, 30.0,
                    new double[][]{{0.0, 0.0}, {10.0, 23.5625}, {20.0, 26.28125}, {30.0, 0.0}}),
            "vertical_9x9", new ElevatorTrack(-10.375, 0.875, 0.0, 30.0,
                    new double[][]{{0.0, 0.0}, {10.0, 30.875}, {20.0, 36.4}, {30.0, 0.0}}),
            "vertical_11x11", new ElevatorTrack(-10.0, 0.875, -2.875, 30.0,
                    new double[][]{{0.0, 0.0}, {12.0, 43.75}, {24.0, 31.25}, {30.0, 0.0}})
    );

    public static @org.jetbrains.annotations.Nullable ElevatorTrack getElevatorTrack(PlatformType type, PlatformSize size) {
        if (type != PlatformType.VERTICAL || size == null) {
            return null;
        }
        return ELEVATOR_TRACKS.get(size.modelKey(type));
    }

    public static List<CollisionVoxel> get(PlatformType type, PlatformSize size) {
        return getCollisionMap(type, size).voxels();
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
        if (map.voxels().isEmpty()) {
            return null;
        }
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
        long localKey = BlockPos.asLong(lx, dy, lz);
        VoxelShape shape = map.shapesFor(dir).get(localKey);
        return shape != null ? shape : Shapes.empty();
    }

    private static CollisionMap getCollisionMap(PlatformType type, PlatformSize size) {
        PlatformType resolvedType = type != null ? type : PlatformType.VERTICAL;
        PlatformSize resolvedSize = PlatformSize.clampForType(resolvedType, size != null ? size : PlatformSize.SIZE_1X1);
        String modelKey = resolvedSize.modelKey(resolvedType);
        return CACHE.computeIfAbsent(modelKey, PlatformCollisionRegistry::loadFromClasspath);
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

    private static CollisionMap loadFromClasspath(String modelKey) {
        String resourcePath = "data/galacticraft/platform_collision/" + modelKey + ".json";
        try (InputStream stream = PlatformCollisionRegistry.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                Constant.LOGGER.warn("Missing platform collision voxel map '{}'; falling back to blueprint entries.", resourcePath);
                return CollisionMap.EMPTY;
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
                    BoundsShape fallback = parseShape(row.get(3).getAsString());
                    result.add(new CollisionVoxel(new BlockPos(x, y, z), fallback));

                    long localKey = BlockPos.asLong(x, y, z);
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
                return new CollisionMap(List.copyOf(result), northMap, eastMap, southMap, westMap);
            }
        } catch (Exception e) {
            Constant.LOGGER.error("Failed to load platform collision voxel map '{}'", resourcePath, e);
            return CollisionMap.EMPTY;
        }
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
}
