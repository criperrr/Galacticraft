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

package dev.galacticraft.api.time;

import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Authoritative universal and local planetary clock utility.
 * <p>
 * UTC time derives from the Overworld's monotonic {@code gameTime} (24,000 ticks per Earth day),
 * while local planetary solar day length reads {@link CelestialBody#dayLength()} directly from
 * the public API registry (e.g. Moon = 192,000 ticks, Mars = 24,660 ticks).
 */
@ApiStatus.Experimental
public final class UniversalClock {
    public static final long EARTH_DAY_TICKS = 24_000L;

    private UniversalClock() {
    }

    /**
     * Returns monotonic universal ticks from the server's Overworld.
     */
    public static long utcTick(@NotNull MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    /**
     * Returns elapsed whole UTC days ({@code utcTick / 24_000}).
     */
    public static long utcDay(@NotNull MinecraftServer server) {
        return utcTick(server) / EARTH_DAY_TICKS;
    }

    /**
     * Returns the configured local solar day duration in ticks for {@code level},
     * reading {@link CelestialBody#dayLength()} when present or defaulting to {@value #EARTH_DAY_TICKS}.
     */
    public static long dayLengthTicks(@NotNull Level level) {
        Holder<CelestialBody<?, ?>> holder = level.galacticraft$getCelestialBody();
        if (holder != null) {
            long configured = holder.value().dayLength();
            if (configured > 0L) {
                return configured;
            }
        }
        return EARTH_DAY_TICKS;
    }

    /**
     * Returns the normalized local solar phase in {@code [0.0, 1.0)} for {@code level}.
     */
    public static float localSolarPhase(@NotNull Level level) {
        long dayLength = dayLengthTicks(level);
        long mod = Math.floorMod(level.getDayTime(), dayLength);
        return (float) mod / (float) dayLength;
    }
}
