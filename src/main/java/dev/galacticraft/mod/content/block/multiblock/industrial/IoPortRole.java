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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.content.GCBlocks;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * Functional I/O port roles for Immersive-Engineering-style industrial multiblocks.
 *
 * <p>In {@link GCModDifficulty#EASY} and {@link GCModDifficulty#NORMAL}, both the Universal I/O Port
 * and the matching dedicated port are accepted. In {@link GCModDifficulty#HARDCORE}, newly formed
 * structures require the exact dedicated port block (existing formed multiblocks never break if
 * difficulty changes later).
 */
public enum IoPortRole {
    ENERGY,
    FLUID,
    ITEM_INPUT,
    ITEM_OUTPUT,
    ANY;

    public boolean matchesBlock(@NotNull Block block, @NotNull GCModDifficulty difficulty) {
        if (difficulty != GCModDifficulty.HARDCORE && block == GCBlocks.UNIVERSAL_IO_PORT) {
            return true;
        }
        return switch (this) {
            case ENERGY -> block == GCBlocks.ENERGY_IO_PORT;
            case FLUID -> block == GCBlocks.FLUID_IO_PORT;
            case ITEM_INPUT, ITEM_OUTPUT -> block == GCBlocks.ITEM_IO_PORT;
            case ANY -> block == GCBlocks.UNIVERSAL_IO_PORT
                    || block == GCBlocks.ENERGY_IO_PORT
                    || block == GCBlocks.FLUID_IO_PORT
                    || block == GCBlocks.ITEM_IO_PORT;
        };
    }

    public @NotNull Block preferredBlock(@NotNull GCModDifficulty difficulty) {
        if (difficulty != GCModDifficulty.HARDCORE) {
            return GCBlocks.UNIVERSAL_IO_PORT;
        }
        return switch (this) {
            case ENERGY -> GCBlocks.ENERGY_IO_PORT;
            case FLUID -> GCBlocks.FLUID_IO_PORT;
            case ITEM_INPUT, ITEM_OUTPUT -> GCBlocks.ITEM_IO_PORT;
            case ANY -> GCBlocks.UNIVERSAL_IO_PORT;
        };
    }

    public int badgeColor() {
        return switch (this) {
            case ENERGY -> 0xFFE6A622;
            case FLUID -> 0xFF2DC7E6;
            case ITEM_INPUT -> 0xFF4C9BE8;
            case ITEM_OUTPUT -> 0xFFDF6B27;
            case ANY -> 0xFF38B86D;
        };
    }
}
