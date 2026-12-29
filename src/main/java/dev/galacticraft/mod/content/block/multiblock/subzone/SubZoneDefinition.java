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

package dev.galacticraft.mod.content.block.multiblock.subzone;

import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

/**
 * Common server-safe definition of a clickable 3D sub-zone on an industrial machine or multiblock.
 *
 * <p>Coordinates are expressed in canonical machine-local space where the machine faces {@code NORTH}
 * ({@code -Z} is front, {@code +X} is right when facing the machine from the front, {@code +Y} is up),
 * relative to the master block's origin corner {@code (0, 0, 0)}. Every interactive face spans at least
 * {@code 4x4} texels ({@code 0.25} blocks) for ergonomic aiming.
 */
public record SubZoneDefinition(
        @NotNull String id,
        @NotNull AABB localBounds,
        @NotNull Role role,
        @NotNull String labelKey,
        @NotNull String actionHintKey
) {
    /**
     * Minimum clickable sub-zone dimension in world blocks ({@code 4/16 = 0.25} blocks).
     */
    public static final double MIN_SIZE = 0.25;

    public SubZoneDefinition {
        double dx = localBounds.maxX - localBounds.minX;
        double dy = localBounds.maxY - localBounds.minY;
        double dz = localBounds.maxZ - localBounds.minZ;
        if (dx < MIN_SIZE - 1.0e-4 || dy < MIN_SIZE - 1.0e-4 || dz < MIN_SIZE - 1.0e-4) {
            throw new IllegalArgumentException(
                    "SubZone '" + id + "' must be at least 4x4x4 px (0.25 blocks), got " + dx + "x" + dy + "x" + dz);
        }
    }

    public enum Role {
        CRADLE,
        LEVER,
        DRAWER,
        VALVE,
        PANEL
    }
}
