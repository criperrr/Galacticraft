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

package dev.galacticraft.mod.gravity;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-level container of active artificial gravity fields with lock-free array snapshots
 * for zero-allocation gravity sampling on hot entity ticks.
 */
public final class GravityFieldStorage {
    private static final GravityFieldEntry[] EMPTY = new GravityFieldEntry[0];

    private final Map<BlockPos, GravityFieldEntry> fieldsByOrigin = new ConcurrentHashMap<>();
    private final Set<BlockPos> dirtyOrigins = ConcurrentHashMap.newKeySet();
    private volatile GravityFieldEntry[] snapshot = EMPTY;
    private volatile boolean hasFloodFillFields = false;

    public void put(GravityFieldEntry entry) {
        this.fieldsByOrigin.put(entry.origin(), entry);
        this.rebuildSnapshot();
    }

    public boolean remove(BlockPos origin) {
        this.dirtyOrigins.remove(origin);
        boolean removed = this.fieldsByOrigin.remove(origin) != null;
        if (removed) {
            this.rebuildSnapshot();
        }
        return removed;
    }

    public void replaceAll(List<GravityFieldEntry> entries) {
        this.fieldsByOrigin.clear();
        this.dirtyOrigins.clear();
        for (int i = 0, size = entries.size(); i < size; i++) {
            GravityFieldEntry entry = entries.get(i);
            this.fieldsByOrigin.put(entry.origin(), entry);
        }
        this.rebuildSnapshot();
    }

    public @Nullable GravityFieldEntry get(BlockPos origin) {
        return this.fieldsByOrigin.get(origin);
    }

    public List<GravityFieldEntry> snapshotList() {
        GravityFieldEntry[] arr = this.snapshot;
        if (arr.length == 0) {
            return List.of();
        }
        List<GravityFieldEntry> list = new ArrayList<>(arr.length);
        for (GravityFieldEntry entry : arr) {
            list.add(entry);
        }
        return list;
    }

    public boolean hasFloodFillFields() {
        return this.hasFloodFillFields;
    }

    public void markAffectedFloodFillDirty(int x, int y, int z) {
        if (!this.hasFloodFillFields) {
            return;
        }
        GravityFieldEntry[] arr = this.snapshot;
        for (int i = 0; i < arr.length; i++) {
            GravityFieldEntry entry = arr[i];
            if (entry.mode() == GravityMode.SEALED_FLOOD_FILL && entry.touchesBlockChange(x, y, z)) {
                this.dirtyOrigins.add(entry.origin());
            }
        }
    }

    public boolean consumeDirty(BlockPos origin) {
        return this.dirtyOrigins.remove(origin);
    }

    public float resolveGravity(double x, double y, double z, float baseGravity) {
        GravityFieldEntry[] arr = this.snapshot;
        if (arr.length == 0) {
            return baseGravity;
        }
        float maxFieldGravity = 0.0F;
        for (int i = 0; i < arr.length; i++) {
            float sampled = arr[i].sampleGravity(x, y, z);
            if (sampled > maxFieldGravity) {
                maxFieldGravity = sampled;
            }
        }
        return maxFieldGravity > 0.0F ? maxFieldGravity : baseGravity;
    }

    private void rebuildSnapshot() {
        if (this.fieldsByOrigin.isEmpty()) {
            this.snapshot = EMPTY;
            this.hasFloodFillFields = false;
            return;
        }
        GravityFieldEntry[] arr = this.fieldsByOrigin.values().toArray(EMPTY);
        boolean floodFill = false;
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].mode() == GravityMode.SEALED_FLOOD_FILL) {
                floodFill = true;
                break;
            }
        }
        this.snapshot = arr;
        this.hasFloodFillFields = floodFill;
    }
}
