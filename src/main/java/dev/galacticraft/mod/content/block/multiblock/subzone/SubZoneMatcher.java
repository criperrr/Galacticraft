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

package dev.galacticraft.mod.content.block.multiblock.subzone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Pure server-safe coordinate transforms and ray-clip matcher for 3D machine sub-zones.
 *
 * <p>Canonical local space assumes the machine faces {@link Direction#NORTH} (front at {@code -Z}):
 * <ul>
 *   <li>{@code localX}: right-left axis around the master block center {@code (0.5, y, 0.5)}</li>
 *   <li>{@code localY}: height from master block floor {@code y = 0}</li>
 *   <li>{@code localZ}: depth from front ({@code z = 0}) toward back ({@code z = +D})</li>
 * </ul>
 * Uses ray-box clipping ({@link AABB#clip(Vec3, Vec3)}) so recessed sub-zones (crucible bays, levers,
 * drawers) remain cleanly clickable even behind full-cube proxy colliders.
 */
public final class SubZoneMatcher {
    private static final double DEFAULT_REACH = 6.0;

    private SubZoneMatcher() {
    }

    /**
     * Converts a world-space point into canonical {@code NORTH}-facing local coordinates
     * anchored at the master block's floor center {@code (origin.x + 0.5, origin.y, origin.z + 0.5)}.
     */
    public static @NotNull Vec3 worldToLocal(@NotNull BlockPos origin, @NotNull Direction facing, @NotNull Vec3 worldPos) {
        double dx = worldPos.x - (origin.getX() + 0.5);
        double dy = worldPos.y - origin.getY();
        double dz = worldPos.z - (origin.getZ() + 0.5);
        return switch (facing) {
            case SOUTH -> new Vec3(0.5 - dx, dy, 0.5 - dz);
            case EAST -> new Vec3(0.5 + dz, dy, 0.5 - dx);
            case WEST -> new Vec3(0.5 - dz, dy, 0.5 + dx);
            default -> new Vec3(0.5 + dx, dy, 0.5 + dz); // NORTH
        };
    }

    /**
     * Converts a canonical local point back into world coordinates.
     */
    public static @NotNull Vec3 localToWorld(@NotNull BlockPos origin, @NotNull Direction facing, @NotNull Vec3 localPos) {
        double lx = localPos.x - 0.5;
        double ly = localPos.y;
        double lz = localPos.z - 0.5;
        double ox = origin.getX() + 0.5;
        double oy = origin.getY();
        double oz = origin.getZ() + 0.5;
        return switch (facing) {
            case SOUTH -> new Vec3(ox - lx, oy + ly, oz - lz);
            case EAST -> new Vec3(ox - lz, oy + ly, oz + lx);
            case WEST -> new Vec3(ox + lz, oy + ly, oz - lx);
            default -> new Vec3(ox + lx, oy + ly, oz + lz); // NORTH
        };
    }

    /**
     * Transforms a canonical local {@link AABB} into world space for outline rendering.
     */
    public static @NotNull AABB localToWorld(@NotNull BlockPos origin, @NotNull Direction facing, @NotNull AABB localBox) {
        Vec3 c0 = localToWorld(origin, facing, new Vec3(localBox.minX, localBox.minY, localBox.minZ));
        Vec3 c1 = localToWorld(origin, facing, new Vec3(localBox.maxX, localBox.maxY, localBox.maxZ));
        return new AABB(
                Math.min(c0.x, c1.x), Math.min(c0.y, c1.y), Math.min(c0.z, c1.z),
                Math.max(c0.x, c1.x), Math.max(c0.y, c1.y), Math.max(c0.z, c1.z)
        );
    }

    /**
     * Matches the closest sub-zone intersected by the ray from {@code worldStart} to {@code worldEnd}.
     */
    public static @Nullable SubZoneDefinition matchRay(
            @NotNull BlockPos origin,
            @NotNull Direction facing,
            @NotNull Vec3 worldStart,
            @NotNull Vec3 worldEnd,
            @NotNull List<SubZoneDefinition> zones
    ) {
        Vec3 localStart = worldToLocal(origin, facing, worldStart);
        Vec3 localEnd = worldToLocal(origin, facing, worldEnd);

        SubZoneDefinition best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (SubZoneDefinition zone : zones) {
            AABB box = zone.localBounds().inflate(0.015);
            if (box.contains(localStart)) {
                return zone;
            }
            Optional<Vec3> clip = box.clip(localStart, localEnd);
            if (clip.isPresent()) {
                double distSq = clip.get().distanceToSqr(localStart);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    best = zone;
                }
            }
        }
        return best;
    }

    /**
     * Matches a sub-zone directly against a world hit point (used as fallback for synthetic hits/tests).
     */
    public static @Nullable SubZoneDefinition matchPoint(
            @NotNull BlockPos origin,
            @NotNull Direction facing,
            @NotNull Vec3 worldHitPoint,
            @NotNull List<SubZoneDefinition> zones
    ) {
        Vec3 localPoint = worldToLocal(origin, facing, worldHitPoint);
        SubZoneDefinition best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (SubZoneDefinition zone : zones) {
            AABB box = zone.localBounds().inflate(0.08);
            if (box.contains(localPoint)) {
                double distSq = zone.localBounds().getCenter().distanceToSqr(localPoint);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    best = zone;
                }
            }
        }
        return best;
    }

    /**
     * Resolves the sub-zone aimed at by {@code player}, combining ray-clip with point fallback.
     */
    public static @Nullable SubZoneDefinition matchPlayer(
            @NotNull Player player,
            @NotNull BlockPos origin,
            @NotNull Direction facing,
            @Nullable BlockHitResult hit,
            @NotNull List<SubZoneDefinition> zones
    ) {
        if (zones.isEmpty()) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double reach = Math.max(DEFAULT_REACH, player.blockInteractionRange() + 1.0);
        if (hit != null) {
            // Clamp ray length to hit surface + 0.35b recessed margin so aiming at solid rear/side
            // walls can never x-ray activate front controls on the opposite side of the multiblock.
            double hitDist = eye.distanceTo(hit.getLocation());
            reach = Math.min(reach, hitDist + 0.35);
        }
        SubZoneDefinition rayHit = matchRay(origin, facing, eye, eye.add(look.scale(reach)), zones);
        if (rayHit != null) {
            return rayHit;
        }
        if (hit != null) {
            return matchPoint(origin, facing, hit.getLocation(), zones);
        }
        return null;
    }
}
