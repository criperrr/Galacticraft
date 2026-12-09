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

package dev.galacticraft.api.suit;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Defines all 6 Galacticraft 5 space suit tiers across the dual IVA (2 tiers) and EVA (4 tiers) lines.
 */
public enum SpaceSuitTier implements StringRepresentable {
    IVA_FLIGHT(
            "iva_flight",
            SuitClass.IVA,
            1,
            -20.0F,
            60.0F,
            0.50F,
            2.50F,
            false,
            3,
            0.10F,
            AcidProtection.NONE,
            1.00F,
            0.00F,
            0x3AD984
    ),
    IVA_ATMOSPHERIC(
            "iva_atmos",
            SuitClass.IVA,
            2,
            -110.0F,
            110.0F,
            0.35F,
            5.00F,
            false,
            4,
            0.20F,
            AcidProtection.PARTIAL,
            0.90F,
            0.00F,
            0xFF7B3B
    ),
    EVA_ORBITAL(
            "eva_orbital",
            SuitClass.EVA,
            1,
            -120.0F,
            120.0F,
            0.00F,
            3.00F,
            true,
            0,
            0.25F,
            AcidProtection.NONE,
            1.00F,
            0.10F,
            0x38D9F5
    ),
    EVA_CRYO_THERMAL(
            "cryo_thermal",
            SuitClass.EVA,
            2,
            -220.0F,
            280.0F,
            0.00F,
            15.00F,
            true,
            0,
            0.55F,
            AcidProtection.PARTIAL,
            0.85F,
            0.13F,
            0xF5A623
    ),
    EVA_HYPERBARIC_HAZARD(
            "hyperbaric_hazard",
            SuitClass.EVA,
            3,
            -250.0F,
            520.0F,
            0.00F,
            250.00F,
            true,
            0,
            0.85F,
            AcidProtection.FULL,
            0.70F,
            0.20F,
            0xE5A91A
    ),
    EVA_MK4_DEEP_SPACE(
            "mk4_deep_space",
            SuitClass.EVA,
            4,
            -270.0F,
            700.0F,
            0.00F,
            500.00F,
            true,
            0,
            0.98F,
            AcidProtection.FULL,
            0.40F,
            0.15F,
            0x8F82FF
    );

    private final String serializedName;
    private final SuitClass suitClass;
    private final int tierLevel;
    private final float minTempC;
    private final float maxTempC;
    private final float minPressureAtm;
    private final float maxPressureAtm;
    private final boolean vacuumRated;
    private final int vacuumBailoutMultiplier;
    private final float radiationShielding;
    private final AcidProtection acidProtection;
    private final float wearMultiplier;
    private final float weightPenaltyAt1G;
    private final int accentColor;

    SpaceSuitTier(
            String serializedName,
            SuitClass suitClass,
            int tierLevel,
            float minTempC,
            float maxTempC,
            float minPressureAtm,
            float maxPressureAtm,
            boolean vacuumRated,
            int vacuumBailoutMultiplier,
            float radiationShielding,
            AcidProtection acidProtection,
            float wearMultiplier,
            float weightPenaltyAt1G,
            int accentColor
    ) {
        this.serializedName = serializedName;
        this.suitClass = suitClass;
        this.tierLevel = tierLevel;
        this.minTempC = minTempC;
        this.maxTempC = maxTempC;
        this.minPressureAtm = minPressureAtm;
        this.maxPressureAtm = maxPressureAtm;
        this.vacuumRated = vacuumRated;
        this.vacuumBailoutMultiplier = vacuumBailoutMultiplier;
        this.radiationShielding = radiationShielding;
        this.acidProtection = acidProtection;
        this.wearMultiplier = wearMultiplier;
        this.weightPenaltyAt1G = weightPenaltyAt1G;
        this.accentColor = accentColor;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    public @NotNull SuitClass suitClass() {
        return this.suitClass;
    }

    public boolean isIva() {
        return this.suitClass == SuitClass.IVA;
    }

    public boolean isEva() {
        return this.suitClass == SuitClass.EVA;
    }

    public int tierLevel() {
        return this.tierLevel;
    }

    public float minTempC() {
        return this.minTempC;
    }

    public float maxTempC() {
        return this.maxTempC;
    }

    public float minPressureAtm() {
        return this.minPressureAtm;
    }

    public float maxPressureAtm() {
        return this.maxPressureAtm;
    }

    public boolean vacuumRated() {
        return this.vacuumRated;
    }

    public int vacuumBailoutMultiplier() {
        return this.vacuumBailoutMultiplier;
    }

    public float radiationShielding() {
        return this.radiationShielding;
    }

    public @NotNull AcidProtection acidProtection() {
        return this.acidProtection;
    }

    public float wearMultiplier() {
        return this.wearMultiplier;
    }

    public float weightPenaltyAt1G() {
        return this.weightPenaltyAt1G;
    }

    public int accentColor() {
        return this.accentColor;
    }
}
