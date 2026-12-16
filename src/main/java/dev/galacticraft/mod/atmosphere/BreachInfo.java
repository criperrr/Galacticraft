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

package dev.galacticraft.mod.atmosphere;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a single opening in a room's enclosing shell.
 */
public final class BreachInfo {
    private final long packedPos;
    private final Direction inwardFace;
    private BreachKind kind;
    private int adjacentRoomId;
    private float area;
    private final long openedAtTick;

    public BreachInfo(long packedPos, @NotNull Direction inwardFace, @NotNull BreachKind kind, int adjacentRoomId, float area, long openedAtTick) {
        this.packedPos = packedPos;
        this.inwardFace = inwardFace;
        this.kind = kind;
        this.adjacentRoomId = adjacentRoomId;
        this.area = Math.max(0.1F, area);
        this.openedAtTick = openedAtTick;
    }

    public long packedPos() {
        return this.packedPos;
    }

    public @NotNull BlockPos pos() {
        return BlockPos.of(this.packedPos);
    }

    public @NotNull Direction inwardFace() {
        return this.inwardFace;
    }

    public @NotNull BreachKind kind() {
        return this.kind;
    }

    public void setKind(@NotNull BreachKind kind) {
        this.kind = kind;
    }

    public int adjacentRoomId() {
        return this.adjacentRoomId;
    }

    public void setAdjacentRoomId(int adjacentRoomId) {
        this.adjacentRoomId = adjacentRoomId;
    }

    public float area() {
        return this.area;
    }

    public void setArea(float area) {
        this.area = Math.max(0.1F, area);
    }

    public long openedAtTick() {
        return this.openedAtTick;
    }
}
