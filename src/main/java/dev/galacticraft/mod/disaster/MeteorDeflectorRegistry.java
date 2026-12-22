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

package dev.galacticraft.mod.disaster;

import dev.galacticraft.api.disaster.DisasterEvents;
import dev.galacticraft.mod.content.block.entity.machine.MeteorDeflectorBlockEntity;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight per-dimension spatial index of loaded {@link MeteorDeflectorBlockEntity} instances.
 * Hooks {@link DisasterEvents#BLOCK_IMPACT} at {@link DisasterEvents#PHASE_DEFENSE} to intercept
 * meteor, debris, volcanic ejecta, and lightning impacts within a 32-block radius.
 */
public final class MeteorDeflectorRegistry {
    public static final int DEFENSE_RADIUS = 32;
    public static final double DEFENSE_RADIUS_SQ = DEFENSE_RADIUS * DEFENSE_RADIUS;

    private static final Map<ResourceKey<Level>, LongOpenHashSet> BY_DIMENSION = new ConcurrentHashMap<>();
    private static boolean initialized = false;

    private MeteorDeflectorRegistry() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        DisasterEvents.BLOCK_IMPACT.register(DisasterEvents.PHASE_DEFENSE, (level, pos, disasterId, impactKind, severityScale) -> {
            if (tryIntercept(level, pos, impactKind)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    public static void register(@NotNull ServerLevel level, @NotNull BlockPos pos) {
        LongOpenHashSet set = BY_DIMENSION.computeIfAbsent(level.dimension(), k -> new LongOpenHashSet());
        synchronized (set) {
            set.add(pos.asLong());
        }
    }

    public static void unregister(@NotNull ServerLevel level, @NotNull BlockPos pos) {
        LongOpenHashSet set = BY_DIMENSION.get(level.dimension());
        if (set != null) {
            synchronized (set) {
                set.remove(pos.asLong());
            }
        }
    }

    public static void clearAll() {
        BY_DIMENSION.clear();
    }

    public static boolean tryIntercept(@NotNull ServerLevel level, @NotNull BlockPos impactPos, @NotNull String impactKind) {
        return tryInterceptWithin(level, impactPos, impactKind, 0);
    }

    /**
     * Checks whether any loaded, powered {@link MeteorDeflectorBlockEntity} can intercept an incoming
     * projectile whose crater/blast footprint extends {@code extraRadius} blocks around {@code impactPos}.
     * Performs at most a single energy deduction and beam VFX per projectile.
     */
    public static boolean tryInterceptWithin(
            @NotNull ServerLevel level,
            @NotNull BlockPos impactPos,
            @NotNull String impactKind,
            int extraRadius
    ) {
        if ("ground_shake".equals(impactKind) || "corrosion".equals(impactKind) || "thermal_crack".equals(impactKind)) {
            return false;
        }
        LongOpenHashSet set = BY_DIMENSION.get(level.dimension());
        if (set == null || set.isEmpty()) {
            return false;
        }
        long[] candidates;
        synchronized (set) {
            if (set.isEmpty()) {
                return false;
            }
            candidates = set.toLongArray();
        }
        double effectiveRadius = DEFENSE_RADIUS + Math.max(0, extraRadius);
        double effectiveRadiusSq = effectiveRadius * effectiveRadius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (long packed : candidates) {
            cursor.set(packed);
            if (!level.isLoaded(cursor)) {
                continue;
            }
            if (cursor.distSqr(impactPos) > effectiveRadiusSq) {
                continue;
            }
            if (level.getBlockEntity(cursor) instanceof MeteorDeflectorBlockEntity deflector) {
                if (deflector.tryInterceptImpact(level, impactPos, impactKind)) {
                    return true;
                }
            } else {
                unregister(level, cursor.immutable());
            }
        }
        return false;
    }

    public static int countLoaded(@NotNull ServerLevel level) {
        LongOpenHashSet set = BY_DIMENSION.get(level.dimension());
        if (set == null) {
            return 0;
        }
        int count = 0;
        synchronized (set) {
            LongIterator it = set.iterator();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            while (it.hasNext()) {
                cursor.set(it.nextLong());
                if (level.isLoaded(cursor) && level.getBlockEntity(cursor) instanceof MeteorDeflectorBlockEntity) {
                    count++;
                }
            }
        }
        return count;
    }
}
