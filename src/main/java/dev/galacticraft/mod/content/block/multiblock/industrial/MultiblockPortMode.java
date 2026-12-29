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

package dev.galacticraft.mod.content.block.multiblock.industrial;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Runtime configurable transfer mode for an individual physical I/O port on an industrial multiblock.
 *
 * <p>Packed into 4 bits per port (up to 8 ports inside a single 32-bit integer) for zero-allocation
 * NBT persistence and {@code MenuData#registerInt} client synchronization.
 */
public enum MultiblockPortMode {
    DISABLED(0, "gui.galacticraft.io_port.disabled", 0xFF4A5568, "OFF"),
    ENERGY_IN(1, "gui.galacticraft.io_port.energy", 0xFFF5A623, "E"),
    ITEM_IN(2, "gui.galacticraft.io_port.item_in", 0xFF4C9BE8, "IN"),
    ITEM_OUT(3, "gui.galacticraft.io_port.item_out", 0xFFDF6B27, "OUT"),
    ITEM_BOTH(4, "gui.galacticraft.io_port.item_both", 0xFF3AD984, "I/O"),
    FLUID_IN(5, "gui.galacticraft.io_port.fluid_in", 0xFF38D9F5, "F+"),
    FLUID_OUT(6, "gui.galacticraft.io_port.fluid_out", 0xFF1A9BC4, "F-");

    private static final MultiblockPortMode[] BY_ID = values();

    private final int id;
    private final String translationKey;
    private final int badgeColor;
    private final String shortCode;

    MultiblockPortMode(int id, @NotNull String translationKey, int badgeColor, @NotNull String shortCode) {
        this.id = id;
        this.translationKey = translationKey;
        this.badgeColor = badgeColor;
        this.shortCode = shortCode;
    }

    public int id() {
        return this.id;
    }

    public @NotNull String translationKey() {
        return this.translationKey;
    }

    public int badgeColor() {
        return this.badgeColor;
    }

    public @NotNull String shortCode() {
        return this.shortCode;
    }

    public boolean isEnabled() {
        return this != DISABLED;
    }

    public static @NotNull MultiblockPortMode byId(int id) {
        if (id >= 0 && id < BY_ID.length) {
            return BY_ID[id];
        }
        return DISABLED;
    }

    public static @NotNull MultiblockPortMode fromDefaultRole(@NotNull IoPortRole role) {
        return switch (role) {
            case ENERGY -> ENERGY_IN;
            case FLUID -> FLUID_IN;
            case ITEM_INPUT -> ITEM_IN;
            case ITEM_OUTPUT -> ITEM_OUT;
            case ANY -> ITEM_BOTH;
        };
    }

    public static int packMode(int packed, int portNumber, @NotNull MultiblockPortMode mode) {
        if (portNumber < 1 || portNumber > 8) {
            return packed;
        }
        int shift = (portNumber - 1) * 4;
        int cleared = packed & ~(0xF << shift);
        return cleared | ((mode.id & 0xF) << shift);
    }

    public static @NotNull MultiblockPortMode unpackMode(int packed, int portNumber, @NotNull IoPortRole fallback) {
        if (portNumber < 1 || portNumber > 8) {
            return fromDefaultRole(fallback);
        }
        int shift = (portNumber - 1) * 4;
        int raw = (packed >>> shift) & 0xF;
        if (raw < BY_ID.length) {
            return BY_ID[raw];
        }
        return fromDefaultRole(fallback);
    }

    public static @NotNull MultiblockPortMode cycle(
            @NotNull MultiblockPortMode current,
            @NotNull List<MultiblockPortMode> allowed,
            boolean reverse
    ) {
        if (allowed.isEmpty()) {
            return current;
        }
        int idx = allowed.indexOf(current);
        if (idx < 0) {
            return allowed.get(0);
        }
        int next = reverse ? (idx - 1 + allowed.size()) % allowed.size() : (idx + 1) % allowed.size();
        return allowed.get(next);
    }
}
