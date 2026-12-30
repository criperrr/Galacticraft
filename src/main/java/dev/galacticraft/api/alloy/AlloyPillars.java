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

package dev.galacticraft.api.alloy;

import org.jetbrains.annotations.Nullable;

/**
 * Resolved physical performance pillars for a semi-custom alloy formulation (or pure base metal).
 *
 * <p>Covers the 5 core engineering pillars:
 * <ol>
 *     <li>Mass modifier ({@code massModifier}, e.g. {@code -0.32} = {@code -32%} mass).</li>
 *     <li>Thermal limit offset in Kelvin ({@code thermalBonusKelvin}).</li>
 *     <li>Structural pressure &amp; integrity multipliers ({@code pressureMultiplier}, {@code integrityMultiplier}).</li>
 *     <li>Environmental protection ({@code radiationShieldSvPerHour}, {@code acidResistance}, {@code micrometeoriteResistance}).</li>
 *     <li>Chamber/nozzle propulsion bonus ({@code chamberBonus}, strictly clamped to {@code [0.0, 0.08]})
 *         and propellant tank capacity bonus ({@code capacityBonus}).</li>
 * </ol>
 */
public record AlloyPillars(
        double massModifier,
        double thermalBonusKelvin,
        double pressureMultiplier,
        double integrityMultiplier,
        double radiationShieldSvPerHour,
        double acidResistance,
        double micrometeoriteResistance,
        double chamberBonus,
        double capacityBonus,
        double thermalWearMultiplier,
        int rgbColor,
        @Nullable String canonicalNameKey
) {
    /**
     * Hard propulsion ceiling for alloy chamber/nozzle thrust and Isp bonuses (+8%).
     */
    public static final double MAX_CHAMBER_BONUS = 0.08;

    public AlloyPillars {
        massModifier = Math.max(-0.75, Math.min(1.50, massModifier));
        pressureMultiplier = Math.max(0.35, Math.min(5.00, pressureMultiplier));
        integrityMultiplier = Math.max(0.40, Math.min(4.00, integrityMultiplier));
        radiationShieldSvPerHour = Math.max(0.0, radiationShieldSvPerHour);
        acidResistance = Math.max(0.0, Math.min(1.0, acidResistance));
        micrometeoriteResistance = Math.max(0.0, Math.min(1.0, micrometeoriteResistance));
        chamberBonus = Math.max(0.0, Math.min(MAX_CHAMBER_BONUS, chamberBonus));
        capacityBonus = Math.max(0.0, Math.min(0.50, capacityBonus));
        thermalWearMultiplier = Math.max(0.20, Math.min(2.00, thermalWearMultiplier));
    }
}
