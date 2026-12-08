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

package dev.galacticraft.mod.content.block.entity.machine;

/**
 * Physical laser emission wavelengths for Galacticraft 5 Optical Power Beaming.
 * Mirrors real electromagnetic &amp; diode physics (E = hc/&lambda;, Rayleigh scattering &prop; &lambda;<sup>-4</sup>,
 * and diode wall-plug efficiency):
 * <ul>
 *   <li>Longer wavelengths (780nm Red / IR-Near) draw less excitation overhead and cut through dense
 *       atmospheres, dust, and rain over longer distances, but carry lower peak power flux.</li>
 *   <li>Shorter wavelengths (488nm Cyan / 405nm Indigo UV-A) carry dramatically higher power flux
 *       and reach further in vacuum, but require higher excitation overhead and scatter strongly in air.</li>
 * </ul>
 */
public enum LaserWavelength {
    RED_780NM(0, 780, "780nm Red", 0xFFF25C5C, 800L, 1.04D, 0.35D, 96.0D, 0.75F),
    AMBER_594NM(1, 594, "594nm Amber", 0xFFF5A623, 1250L, 1.07D, 0.65D, 96.0D, 0.90F),
    GREEN_532NM(2, 532, "532nm Green", 0xFF3AD984, 1750L, 1.10D, 1.00D, 96.0D, 1.00F),
    CYAN_488NM(3, 488, "488nm Cyan", 0xFF38D9F5, 2400L, 1.14D, 1.50D, 96.0D, 1.20F),
    INDIGO_405NM(4, 405, "405nm Indigo", 0xFF9B8CFF, 3200L, 1.20D, 2.60D, 112.0D, 1.50F);

    public static final LaserWavelength[] VALUES = values();

    private final int id;
    private final int nanometers;
    private final String label;
    private final int argbColor;
    private final long maxPowerPerTick;
    private final double excitationDrawMultiplier;
    private final double rayleighScatterFactor;
    private final double vacuumMaxRange;
    private final float thermalHeatRate;

    LaserWavelength(int id, int nanometers, String label, int argbColor, long maxPowerPerTick,
                    double excitationDrawMultiplier, double rayleighScatterFactor,
                    double vacuumMaxRange, float thermalHeatRate) {
        this.id = id;
        this.nanometers = nanometers;
        this.label = label;
        this.argbColor = argbColor;
        this.maxPowerPerTick = maxPowerPerTick;
        this.excitationDrawMultiplier = excitationDrawMultiplier;
        this.rayleighScatterFactor = rayleighScatterFactor;
        this.vacuumMaxRange = vacuumMaxRange;
        this.thermalHeatRate = thermalHeatRate;
    }

    public int getId() {
        return this.id;
    }

    public int getNanometers() {
        return this.nanometers;
    }

    public String getLabel() {
        return this.label;
    }

    public int getArgbColor() {
        return this.argbColor;
    }

    public float getRed() {
        return ((this.argbColor >> 16) & 0xFF) / 255.0F;
    }

    public float getGreen() {
        return ((this.argbColor >> 8) & 0xFF) / 255.0F;
    }

    public float getBlue() {
        return (this.argbColor & 0xFF) / 255.0F;
    }

    /**
     * Peak optical power flux transmitted per tick before optical/atmospheric losses.
     */
    public long getMaxPowerPerTick() {
        return this.maxPowerPerTick;
    }

    /**
     * Electrical input multiplier required to pump the laser diode (e.g., 1.20 = +20% excitation overhead).
     */
    public double getExcitationDrawMultiplier() {
        return this.excitationDrawMultiplier;
    }

    public int getOverheadPercent() {
        return (int) Math.round((this.excitationDrawMultiplier - 1.0D) * 100.0D);
    }

    /**
     * Relative Rayleigh atmospheric scattering factor normalized to 532nm Green = 1.0.
     */
    public double getRayleighScatterFactor() {
        return this.rayleighScatterFactor;
    }

    public double getVacuumMaxRange() {
        return this.vacuumMaxRange;
    }

    public float getThermalHeatRate() {
        return this.thermalHeatRate;
    }

    public LaserWavelength next() {
        return VALUES[(this.ordinal() + 1) % VALUES.length];
    }

    public static LaserWavelength byId(int id) {
        if (id < 0 || id >= VALUES.length) {
            return CYAN_488NM;
        }
        return VALUES[id];
    }
}
