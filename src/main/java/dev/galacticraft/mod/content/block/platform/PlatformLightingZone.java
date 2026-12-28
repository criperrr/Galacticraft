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

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Independent controllable lighting zones for modular rocket launch platforms, secondary pads,
 * and walkable Campus Labs.
 */
public enum PlatformLightingZone {
    DECK(0, "deck", null),
    TOWER(1, "tower", null),
    LAB_NE(2, "lab_ne", CampusLabType.ENGINEERING_ANNEX),
    LAB_NW(3, "lab_nw", CampusLabType.CLEANROOM_PAYLOAD),
    LAB_SE(4, "lab_se", CampusLabType.PROPELLANT_BUNKER),
    LAB_SW(5, "lab_sw", CampusLabType.CRAWLER_GSE_BAY);

    public static final int ALL_MASK = 0x3F;
    public static final int EXTERIOR_MASK = (1 << 0) | (1 << 1);
    /** Local block Y threshold separating deck/perimeter lights from elevated tower/gantry lights. */
    public static final int TOWER_MIN_LOCAL_Y = 4;

    private final int index;
    private final int bit;
    private final String id;
    private final @Nullable CampusLabType campusLab;

    PlatformLightingZone(int index, String id, @Nullable CampusLabType campusLab) {
        this.index = index;
        this.bit = 1 << index;
        this.id = id;
        this.campusLab = campusLab;
    }

    public int index() {
        return this.index;
    }

    public int bit() {
        return this.bit;
    }

    public @NotNull String id() {
        return this.id;
    }

    public @Nullable CampusLabType campusLab() {
        return this.campusLab;
    }

    public boolean isExterior() {
        return this == DECK || this == TOWER;
    }

    public boolean isEnabledIn(int mask) {
        return (mask & this.bit) != 0;
    }

    public int withEnabled(int mask, boolean enabled) {
        return enabled ? ((mask | this.bit) & ALL_MASK) : ((mask & ~this.bit) & ALL_MASK);
    }

    public int toggleIn(int mask) {
        return (mask ^ this.bit) & ALL_MASK;
    }

    public @NotNull String translationKey() {
        return "ui.galacticraft.lighting.zone." + this.id;
    }

    public static @Nullable PlatformLightingZone byId(@Nullable String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (PlatformLightingZone zone : values()) {
            if (zone.id.equals(id)) {
                return zone;
            }
        }
        return null;
    }

    public static @Nullable PlatformLightingZone byIndex(int index) {
        PlatformLightingZone[] all = values();
        return (index >= 0 && index < all.length) ? all[index] : null;
    }

    public static @NotNull PlatformLightingZone forCampusLab(@NotNull CampusLabType lab) {
        return switch (lab) {
            case ENGINEERING_ANNEX -> LAB_NE;
            case CLEANROOM_PAYLOAD -> LAB_NW;
            case PROPELLANT_BUNKER -> LAB_SE;
            case CRAWLER_GSE_BAY -> LAB_SW;
        };
    }

    /**
     * Resolves the effective active lighting zone mask given manual switch states and optional
     * photocell auto-night mode. When auto-night is active during bright daylight, exterior deck
     * and tower floodlights automatically power down while interior Campus Lab switches remain
     * manually controlled.
     */
    public static int computeEffectiveMask(int zoneMask, boolean autoNight, boolean autoNightDark) {
        int clean = zoneMask & ALL_MASK;
        if (!autoNight || autoNightDark) {
            return clean;
        }
        return clean & ~EXTERIOR_MASK;
    }

    /**
     * Evaluates whether ambient sky conditions should activate photocell exterior floodlights.
     * Dimensions without sky light (underground / enclosed stations) always count as dark.
     */
    public static boolean evaluateDarkForAutoNight(@Nullable Level level) {
        if (level == null) {
            return true;
        }
        if (!level.dimensionType().hasSkyLight()) {
            return true;
        }
        return level.getSkyDarken() >= 4 || level.isNight() || level.isThundering();
    }
}
