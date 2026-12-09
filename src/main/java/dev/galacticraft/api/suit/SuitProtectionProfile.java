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

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable evaluated protection profile for a player's equipped space suit, visor state,
 * modular upgrade slots (8 to 11), and accessories.
 */
public record SuitProtectionProfile(
        @Nullable SuitClass dominantClass,
        @Nullable SpaceSuitTier effectiveTier,
        int equippedSuitPieces,
        boolean hasHelmet,
        boolean visorClosed,
        boolean hermeticSeal,
        boolean vacuumRated,
        float vacuumBailoutMultiplier,
        float minSafeTempC,
        float maxSafeTempC,
        float minSafePressureAtm,
        float maxSafePressureAtm,
        float radiationShielding,
        @NotNull AcidProtection acidProtection,
        float wearMultiplier,
        float weightPenaltyAt1G,
        boolean partialAbyssalProtection
) {
    public static final float MAX_RADIATION_SHIELDING = 0.995F;

    public boolean isProtectedFromTemperature(float ambientTempC) {
        return ambientTempC >= this.minSafeTempC && ambientTempC <= this.maxSafeTempC;
    }

    public boolean isProtectedFromHyperbaric(float pressureAtm) {
        return pressureAtm <= this.maxSafePressureAtm;
    }

    public boolean isProtectedFromVacuum() {
        return this.hermeticSeal && this.vacuumRated;
    }

    public boolean isProtectedFromAcid(boolean upperCloudLayer) {
        if (this.acidProtection == AcidProtection.FULL) {
            return true;
        }
        return upperCloudLayer && this.acidProtection == AcidProtection.PARTIAL;
    }
}
