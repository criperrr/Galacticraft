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

package dev.galacticraft.api.atmosphere;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Immutable snapshot of a pressurized room's live atmospheric telemetry.
 *
 * @param id unique sequential room identifier within its dimension
 * @param volume enclosed interior volume in blocks
 * @param pressure relative pressure where {@code 1.0} equals nominal earth sea-level atmosphere
 * @param breathableFraction fraction of interior gas that is breathable ({@code 0.0..1.0})
 * @param state current lifecycle state of the room
 * @param breachCount number of active openings in the room's enclosing shell
 * @param sealerCount number of oxygen sealers linked to this room
 */
@ApiStatus.Experimental
public record RoomSnapshot(
        int id,
        int volume,
        double pressure,
        double breathableFraction,
        @NotNull AtmosphereState state,
        int breachCount,
        int sealerCount
) {
    /**
     * Returns the effective breathable partial pressure ({@code pressure * breathableFraction}).
     */
    public double breathablePressure() {
        return this.pressure * this.breathableFraction;
    }

    /**
     * Returns whether the room currently supports unprotected breathing.
     */
    public boolean isBreathable() {
        return breathablePressure() > 0.35;
    }
}
