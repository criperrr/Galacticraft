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

package dev.galacticraft.mod.content.station;

/**
 * Prefabricated orbital space station modules carried inside rocket spatial cargo grids.
 */
public enum StationModuleType {
    CORE(3, 3, "tooltip.galacticraft.station_module.core"),
    HABITAT(2, 2, "tooltip.galacticraft.station_module.habitat"),
    DOCKING_NODE(2, 2, "tooltip.galacticraft.station_module.docking_node"),
    SOLAR_ARRAY(2, 2, "tooltip.galacticraft.station_module.solar_array");

    private final int cargoWidth;
    private final int cargoHeight;
    private final String descriptionKey;

    StationModuleType(int cargoWidth, int cargoHeight, String descriptionKey) {
        this.cargoWidth = cargoWidth;
        this.cargoHeight = cargoHeight;
        this.descriptionKey = descriptionKey;
    }

    public int cargoWidth() {
        return this.cargoWidth;
    }

    public int cargoHeight() {
        return this.cargoHeight;
    }

    public String descriptionKey() {
        return this.descriptionKey;
    }

    public boolean isExpansionModule() {
        return this != CORE;
    }
}
