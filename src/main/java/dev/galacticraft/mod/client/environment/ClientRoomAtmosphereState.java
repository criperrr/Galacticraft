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

package dev.galacticraft.mod.client.environment;

import dev.galacticraft.mod.network.s2c.RoomBreachHighlightPayload;
import dev.galacticraft.mod.network.s2c.RoomStateSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Client-side cache of live pressurized room telemetry and temporary Leak Detector / debug wireframes.
 */
@Environment(EnvType.CLIENT)
public final class ClientRoomAtmosphereState {
    private static final long ROOM_STALE_TICKS = 140L; // 7 s

    private static @Nullable RoomStateSyncPayload latestRoom = null;
    private static long latestRoomTick = Long.MIN_VALUE;

    private static @NotNull List<BlockPos> highlightPositions = List.of();
    private static long highlightExpiryTick = Long.MIN_VALUE;
    private static boolean highlightDebugShell = false;

    private ClientRoomAtmosphereState() {
    }

    public static void applyRoomState(@NotNull RoomStateSyncPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level != null ? mc.level.getGameTime() : 0L;
        latestRoom = payload;
        latestRoomTick = now;
    }

    public static void applyHighlight(@NotNull RoomBreachHighlightPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level != null ? mc.level.getGameTime() : 0L;
        highlightPositions = List.copyOf(payload.positions());
        highlightExpiryTick = now + payload.durationTicks();
        highlightDebugShell = payload.debugShellMode();
    }

    public static @Nullable RoomStateSyncPayload getActiveRoom(long currentGameTime) {
        if (latestRoom == null || latestRoomTick == Long.MIN_VALUE) {
            return null;
        }
        if (currentGameTime < latestRoomTick || (currentGameTime - latestRoomTick) > ROOM_STALE_TICKS) {
            latestRoom = null;
            return null;
        }
        return latestRoom;
    }

    public static @NotNull List<BlockPos> getActiveHighlights(long currentGameTime) {
        if (highlightPositions.isEmpty() || highlightExpiryTick == Long.MIN_VALUE) {
            return List.of();
        }
        if (currentGameTime > highlightExpiryTick) {
            highlightPositions = List.of();
            return List.of();
        }
        return highlightPositions;
    }

    public static boolean isHighlightDebugShell() {
        return highlightDebugShell;
    }

    public static void clear() {
        latestRoom = null;
        latestRoomTick = Long.MIN_VALUE;
        highlightPositions = List.of();
        highlightExpiryTick = Long.MIN_VALUE;
        highlightDebugShell = false;
    }
}
