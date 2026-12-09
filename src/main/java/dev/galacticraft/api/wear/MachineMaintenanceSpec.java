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

package dev.galacticraft.api.wear;

import net.minecraft.world.item.Item;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Describes the physical replaceable internal components of a maintained machine family.
 * <ul>
 *   <li>In {@code EASY} and {@code NORMAL}, newly placed machines come pre-assembled with
 *       {@code 1x} {@link #normalComponent()}.</li>
 *   <li>In {@code HARDCORE}, newly placed machines arrive as an empty chassis ({@code 0/N})
 *       requiring manual installation of every item in {@link #hardcoreSlots()} (e.g., 9 solar wafers in a 3x3 grid).</li>
 * </ul>
 */
public record MachineMaintenanceSpec(
        @NotNull String familyId,
        int gridCols,
        int gridRows,
        @NotNull Item normalComponent,
        @NotNull List<Item> hardcoreSlots,
        float baseWearPerActiveSecond
) {
    public MachineMaintenanceSpec {
        Objects.requireNonNull(familyId, "familyId");
        Objects.requireNonNull(normalComponent, "normalComponent");
        Objects.requireNonNull(hardcoreSlots, "hardcoreSlots");
        hardcoreSlots = List.copyOf(hardcoreSlots);
        if (hardcoreSlots.isEmpty()) {
            throw new IllegalArgumentException("hardcoreSlots must not be empty for " + familyId);
        }
        gridCols = Math.max(1, gridCols);
        gridRows = Math.max(1, gridRows);
        baseWearPerActiveSecond = Math.max(0.0F, baseWearPerActiveSecond);
    }

    public int slotCount(boolean hardcoreLayout) {
        return hardcoreLayout ? this.hardcoreSlots.size() : 1;
    }

    public @NotNull Item expectedItem(int slotIndex, boolean hardcoreLayout) {
        if (!hardcoreLayout) {
            return this.normalComponent;
        }
        if (slotIndex < 0 || slotIndex >= this.hardcoreSlots.size()) {
            return this.hardcoreSlots.getFirst();
        }
        return this.hardcoreSlots.get(slotIndex);
    }

    public boolean acceptsItemForSlot(@NotNull Item item, int slotIndex, boolean hardcoreLayout) {
        return expectedItem(slotIndex, hardcoreLayout) == item;
    }

    public boolean acceptsAnyItem(@NotNull Item item, boolean hardcoreLayout) {
        if (!hardcoreLayout) {
            return this.normalComponent == item;
        }
        for (int i = 0; i < this.hardcoreSlots.size(); i++) {
            if (this.hardcoreSlots.get(i) == item) {
                return true;
            }
        }
        return false;
    }

    public boolean referencesItem(@NotNull Item item) {
        if (this.normalComponent == item) {
            return true;
        }
        for (int i = 0; i < this.hardcoreSlots.size(); i++) {
            if (this.hardcoreSlots.get(i) == item) {
                return true;
            }
        }
        return false;
    }
}
