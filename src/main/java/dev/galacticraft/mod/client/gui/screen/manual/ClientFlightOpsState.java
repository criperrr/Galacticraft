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

package dev.galacticraft.mod.client.gui.screen.manual;

import dev.galacticraft.mod.network.c2s.FlightOpsActionPayload;
import dev.galacticraft.mod.network.s2c.FlightOpsSnapshotPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Client-side telemetry cache for the Aerospace DataPad OS {@code Flight Ops} app.
 * Automatically reset on server disconnect to prevent cross-world leakage.
 */
@Environment(EnvType.CLIENT)
public final class ClientFlightOpsState {
    private static final long AUTO_REFRESH_INTERVAL_MS = 1000L;

    private static volatile @Nullable FlightOpsSnapshotPayload latest = null;
    private static long lastRequestMs = 0L;

    private ClientFlightOpsState() {
    }

    public static void applySnapshot(@NotNull FlightOpsSnapshotPayload payload) {
        latest = payload;
    }

    public static @Nullable FlightOpsSnapshotPayload getLatest() {
        return latest;
    }

    public static @NotNull List<FlightOpsSnapshotPayload.TerminalTelemetry> terminals() {
        FlightOpsSnapshotPayload snap = latest;
        return snap != null ? snap.terminals() : List.of();
    }

    public static void requestRefreshNow() {
        lastRequestMs = System.currentTimeMillis();
        ClientPlayNetworking.send(FlightOpsActionPayload.requestSnapshot());
    }

    public static void tickAutoRefresh() {
        long now = System.currentTimeMillis();
        if (now - lastRequestMs >= AUTO_REFRESH_INTERVAL_MS) {
            requestRefreshNow();
        }
    }

    public static void reset() {
        latest = null;
        lastRequestMs = 0L;
    }
}
