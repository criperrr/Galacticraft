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

import dev.galacticraft.api.platform.PlatformUpgradeTier;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Supported deck sizes for the {@code Vehicle Service & Charging Pad} ({@code 3x3} for rovers/drones
 * capped at {@code Mk I}; {@code 5x5} for VTOL/airplanes/TEL/Astro Miner capped at {@code Mk II}).
 */
public enum VehiclePadSize implements StringRepresentable {
    SIZE_3X3("3x3", 3, PlatformUpgradeTier.MK1, "vehicle_pad_3x3"),
    SIZE_5X5("5x5", 5, PlatformUpgradeTier.MK2, "vehicle_pad_5x5");

    private final String serializedName;
    private final int deckWidth;
    private final PlatformUpgradeTier maxUpgradeTier;
    private final String modelKey;

    VehiclePadSize(String serializedName, int deckWidth, PlatformUpgradeTier maxUpgradeTier, String modelKey) {
        this.serializedName = serializedName;
        this.deckWidth = deckWidth;
        this.maxUpgradeTier = maxUpgradeTier;
        this.modelKey = modelKey;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    public int deckWidth() {
        return this.deckWidth;
    }

    public int halfSpan() {
        return this.deckWidth / 2;
    }

    public @NotNull PlatformUpgradeTier maxUpgradeTier() {
        return this.maxUpgradeTier;
    }

    public @NotNull String modelKey() {
        return this.modelKey;
    }

    public static @NotNull VehiclePadSize byName(@Nullable String name, @NotNull VehiclePadSize fallback) {
        if (name != null) {
            for (VehiclePadSize size : values()) {
                if (size.serializedName.equalsIgnoreCase(name)) {
                    return size;
                }
            }
        }
        return fallback;
    }
}
