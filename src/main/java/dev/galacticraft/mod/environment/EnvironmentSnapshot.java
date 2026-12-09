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

package dev.galacticraft.mod.environment;

/**
 * Instantaneous physical environmental telemetry at a player's location.
 */
public record EnvironmentSnapshot(
        float ambientTempC,
        float pressureAtm,
        float radiationMSvPerHour,
        boolean sheltered,
        boolean vacuum,
        boolean hyperbaric,
        boolean inShade,
        float skyCoverFactor
) {
    public static final float VACUUM_THRESHOLD_ATM = 0.15F;
    public static final float HYPERBARIC_THRESHOLD_ATM = 2.5F;
    public static final float SHELTERED_TEMP_C = 21.0F;
    public static final float SHELTERED_PRESSURE_ATM = 1.0F;
}
