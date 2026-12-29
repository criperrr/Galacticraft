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

/**
 * The 5 universal Immersive-Engineering-style multiblock core categories present across all
 * difficulty modes so switching difficulty never breaks formed structures.
 */
public enum IndustrialCoreCategory {
    METALLURGY("metallurgy", "tooltip.galacticraft.core.metallurgy.list"),
    CHEMISTRY("chemistry", "tooltip.galacticraft.core.chemistry.list"),
    MACHINING("machining", "tooltip.galacticraft.core.machining.list"),
    PROPULSION("propulsion", "tooltip.galacticraft.core.propulsion.list"),
    SCIENCE("science", "tooltip.galacticraft.core.science.list");

    private final String id;
    private final String multiblockListKey;

    IndustrialCoreCategory(@NotNull String id, @NotNull String multiblockListKey) {
        this.id = id;
        this.multiblockListKey = multiblockListKey;
    }

    public @NotNull String id() {
        return this.id;
    }

    public @NotNull String multiblockListKey() {
        return this.multiblockListKey;
    }
}
