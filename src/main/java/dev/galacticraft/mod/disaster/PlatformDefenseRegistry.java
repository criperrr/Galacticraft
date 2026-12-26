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
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeBonuses;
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
 * Lightweight per-dimension spatial index of loaded formed {@link HangarTerminalBlockEntity} platforms.
 * Hooks {@link DisasterEvents#BLOCK_IMPACT} at {@link DisasterEvents#PHASE_DEFENSE} so operational
 * {@code SAFETY Mk II} (Cat III lightning rod) and {@code SAFETY Mk III} (Cat IV meteor/debris deflector)
 * upgrades protect launch platforms and docked rockets, and {@code TELEMETRY Mk II-III} contributes
 * ground-based disaster forecast support.
 */
public final class PlatformDefenseRegistry {
    private static final Map<ResourceKey<Level>, LongOpenHashSet> BY_DIMENSION = new ConcurrentHashMap<>();
    private static boolean initialized = false;

    private PlatformDefenseRegistry() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        DisasterEvents.BLOCK_IMPACT.register(DisasterEvents.PHASE_DEFENSE, (level, pos, disasterId, impactKind, severityScale) -> {
            if (tryInterceptWithin(level, pos, impactKind, 0)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    public static void register(@NotNull ServerLevel level, @NotNull BlockPos terminalPos) {
        LongOpenHashSet set = BY_DIMENSION.computeIfAbsent(level.dimension(), k -> new LongOpenHashSet());
        synchronized (set) {
            set.add(terminalPos.asLong());
        }
    }

    public static void unregister(@NotNull ServerLevel level, @NotNull BlockPos terminalPos) {
        LongOpenHashSet set = BY_DIMENSION.get(level.dimension());
        if (set != null) {
            synchronized (set) {
                set.remove(terminalPos.asLong());
            }
        }
    }

    public static void clearAll() {
        BY_DIMENSION.clear();
    }

    /**
     * Checks whether any loaded formed platform with operational {@code SAFETY Mk II+} can ground
     * an electrostatic or atmospheric lightning strike near {@code strikePos}.
     */
    public static boolean tryGroundLightning(@NotNull ServerLevel level, @NotNull BlockPos strikePos) {
        return tryInterceptWithin(level, strikePos, "lightning", 0);
    }

    /**
     * Checks whether any loaded formed platform with operational {@code SAFETY} defense can intercept
     * an incoming impact (lightning for Mk II+, meteor/debris/volcanic ejecta for Mk III) whose blast
     * footprint extends {@code extraRadius} blocks around {@code impactPos}.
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
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (long packed : candidates) {
            cursor.set(packed);
            if (!level.isLoaded(cursor)) {
                continue;
            }
            if (level.getBlockEntity(cursor) instanceof HangarTerminalBlockEntity terminal && terminal.isFormed() && !terminal.isRemoved()) {
                BlockPos center = terminal.getPadCenterPos();
                double effectiveRadius = terminal.getPlatformDefenseRadius() + Math.max(0, extraRadius);
                if (center.distSqr(impactPos) > effectiveRadius * effectiveRadius) {
                    continue;
                }
                if (terminal.tryInterceptDisasterImpact(level, impactPos, impactKind)) {
                    return true;
                }
            } else {
                unregister(level, cursor.immutable());
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if any loaded formed platform in {@code level} has an operational
     * {@code TELEMETRY Mk II+} upgrade capable of atmospheric disaster forecasting.
     */
    public static boolean hasLoadedTelemetryForecast(@NotNull ServerLevel level) {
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
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (long packed : candidates) {
            cursor.set(packed);
            if (!level.isLoaded(cursor)) {
                continue;
            }
            if (level.getBlockEntity(cursor) instanceof HangarTerminalBlockEntity terminal && terminal.isFormed() && !terminal.isRemoved()) {
                var telemetryTier = terminal.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY);
                if (PlatformUpgradeBonuses.maxForecastDisasterCategory(telemetryTier) > 0) {
                    return true;
                }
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
                if (level.isLoaded(cursor) && level.getBlockEntity(cursor) instanceof HangarTerminalBlockEntity) {
                    count++;
                }
            }
        }
        return count;
    }
}
