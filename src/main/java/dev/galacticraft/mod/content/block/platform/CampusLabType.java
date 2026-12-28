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

package dev.galacticraft.mod.content.block.platform;

import org.jetbrains.annotations.Nullable;

/**
 * The four walkable endgame Campus Laboratories mounted on the cardinal apron bays of the
 * {@code vertical_11x11} launch platform.
 */
public enum CampusLabType {
    ENGINEERING_ANNEX(0, "campus_lab_ne_engineering", "ne", "campus_lab.galacticraft.ne_engineering"),
    CLEANROOM_PAYLOAD(1, "campus_lab_nw_cleanroom", "nw", "campus_lab.galacticraft.nw_cleanroom"),
    PROPELLANT_BUNKER(2, "campus_lab_se_propellant", "se", "campus_lab.galacticraft.se_propellant"),
    CRAWLER_GSE_BAY(3, "campus_lab_sw_crawler", "sw", "campus_lab.galacticraft.sw_crawler");

    public static final int ALL_MASK = 0b1111;

    private final int index;
    private final String modelKey;
    private final String bayId;
    private final String translationKey;

    CampusLabType(int index, String modelKey, String bayId, String translationKey) {
        this.index = index;
        this.modelKey = modelKey;
        this.bayId = bayId;
        this.translationKey = translationKey;
    }

    public int index() {
        return this.index;
    }

    public int bitMask() {
        return 1 << this.index;
    }

    public String modelKey() {
        return this.modelKey;
    }

    public String bayId() {
        return this.bayId;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public boolean isActiveIn(int mask) {
        return (mask & this.bitMask()) != 0;
    }

    public static @Nullable CampusLabType byModelKey(@Nullable String modelKey) {
        if (modelKey == null || modelKey.isEmpty()) {
            return null;
        }
        for (CampusLabType value : values()) {
            if (value.modelKey.equals(modelKey)) {
                return value;
            }
        }
        return null;
    }

    public static @Nullable CampusLabType byBayId(@Nullable String bayId) {
        if (bayId == null || bayId.isEmpty()) {
            return null;
        }
        for (CampusLabType value : values()) {
            if (value.bayId.equals(bayId)) {
                return value;
            }
        }
        return null;
    }
}
