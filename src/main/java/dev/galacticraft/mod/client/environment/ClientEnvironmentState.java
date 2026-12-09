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

import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.NotNull;

/**
 * Client-side cache of the latest delta-synced environmental telemetry received from
 * {@link dev.galacticraft.mod.environment.PlayerEnvironmentManager}.
 */
@Environment(EnvType.CLIENT)
public final class ClientEnvironmentState {
    private static PlayerEnvironmentSyncPayload latest = null;

    private ClientEnvironmentState() {
    }

    public static void onSync(@NotNull PlayerEnvironmentSyncPayload payload) {
        latest = payload;
    }

    public static void reset() {
        latest = null;
    }

    public static PlayerEnvironmentSyncPayload getLatest() {
        return latest;
    }

    public static boolean shouldShowHud() {
        return latest != null && latest.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHOW_HUD);
    }

    public static float getAccumulatedDoseMSv() {
        return latest != null ? latest.accumulatedDoseMSv() : 0.0F;
    }
}
