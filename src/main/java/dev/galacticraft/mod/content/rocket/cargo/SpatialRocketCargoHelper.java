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

package dev.galacticraft.mod.content.rocket.cargo;

import dev.galacticraft.api.vehicle.SpatialCargoItem;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 2D spatial grid logic (9 columns x 3 rows = 27 cells) for rocket cargo inventories,
 * enforcing multi-slot footprints declared by {@link SpatialCargoItem} (such as {@code VehicleCrateItem}).
 */
@SuppressWarnings("UnstableApiUsage")
public final class SpatialRocketCargoHelper {
    public static final int COLS = 9;
    public static final int ROWS = 3;
    public static final int TOTAL_SLOTS = COLS * ROWS;

    private SpatialRocketCargoHelper() {
    }

    /**
     * Returns the anchor slot index of the item occupying {@code cellIndex} (either directly or
     * as part of a multi-slot {@link SpatialCargoItem} rectangle), or {@code -1} if free.
     */
    public static int getAnchorSlotForCell(@NotNull Container cargo, int cellIndex) {
        if (cellIndex < 0 || cellIndex >= Math.min(TOTAL_SLOTS, cargo.getContainerSize())) {
            return -1;
        }
        int targetCol = cellIndex % COLS;
        int targetRow = cellIndex / COLS;
        int limit = Math.min(TOTAL_SLOTS, cargo.getContainerSize());
        for (int i = 0; i < limit; i++) {
            ItemStack stack = cargo.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int col = i % COLS;
            int row = i / COLS;
            int w = SpatialCargoItem.widthOf(stack);
            int h = SpatialCargoItem.heightOf(stack);
            if (targetCol >= col && targetCol < col + w && targetRow >= row && targetRow < row + h) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isCellOccupied(@NotNull Container cargo, int cellIndex) {
        return getAnchorSlotForCell(cargo, cellIndex) != -1;
    }

    /**
     * Returns {@code true} if {@code stack} can be placed anchored at {@code anchorIndex}
     * without overflowing the 9x3 bounds or overlapping any other item (excluding {@code ignoreAnchorIndex}).
     */
    public static boolean canPlaceAt(@NotNull Container cargo, int anchorIndex, @NotNull ItemStack stack, int ignoreAnchorIndex) {
        if (stack.isEmpty() || anchorIndex < 0 || anchorIndex >= Math.min(TOTAL_SLOTS, cargo.getContainerSize())) {
            return false;
        }
        int col = anchorIndex % COLS;
        int row = anchorIndex / COLS;
        int w = SpatialCargoItem.widthOf(stack);
        int h = SpatialCargoItem.heightOf(stack);
        if (col + w > COLS || row + h > ROWS) {
            return false;
        }

        // 1x1 items may stack onto an existing matching non-full 1x1 item at anchorIndex
        if (w == 1 && h == 1) {
            int occupant = getAnchorSlotForCell(cargo, anchorIndex);
            if (occupant == -1 || occupant == ignoreAnchorIndex) {
                return true;
            }
            if (occupant == anchorIndex) {
                ItemStack existing = cargo.getItem(anchorIndex);
                return ItemStack.isSameItemSameComponents(existing, stack)
                        && existing.getCount() < existing.getMaxStackSize();
            }
            return false;
        }

        for (int dy = 0; dy < h; dy++) {
            for (int dx = 0; dx < w; dx++) {
                int cell = (row + dy) * COLS + (col + dx);
                int occupant = getAnchorSlotForCell(cargo, cell);
                if (occupant != -1 && occupant != ignoreAnchorIndex) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Finds the first valid anchor slot in the 9x3 grid where {@code stack} fits.
     * For 1x1 stackable items, prioritizes partial matching stacks first.
     */
    public static int findFirstFitSlot(@NotNull Container cargo, @NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }
        int limit = Math.min(TOTAL_SLOTS, cargo.getContainerSize());
        int w = SpatialCargoItem.widthOf(stack);
        int h = SpatialCargoItem.heightOf(stack);

        if (w == 1 && h == 1 && stack.getMaxStackSize() > 1) {
            for (int i = 0; i < limit; i++) {
                ItemStack existing = cargo.getItem(i);
                if (!existing.isEmpty()
                        && ItemStack.isSameItemSameComponents(existing, stack)
                        && existing.getCount() < existing.getMaxStackSize()) {
                    return i;
                }
            }
        }

        for (int i = 0; i < limit; i++) {
            if (canPlaceAt(cargo, i, stack, -1)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Counts how many of the 27 grid cells are occupied (a 3x2 vehicle crate counts as 6 cells).
     */
    public static int countOccupiedCells(@NotNull Container cargo) {
        int limit = Math.min(TOTAL_SLOTS, cargo.getContainerSize());
        int occupied = 0;
        for (int i = 0; i < limit; i++) {
            if (isCellOccupied(cargo, i)) {
                occupied++;
            }
        }
        return occupied;
    }

    /**
     * Returns {@code true} if every cell in the 9x3 grid is either covered by a spatial item or
     * holds a full stack (no 1x1 item could be added).
     */
    public static boolean isCargoFull(@NotNull Container cargo) {
        int limit = Math.min(TOTAL_SLOTS, cargo.getContainerSize());
        for (int i = 0; i < limit; i++) {
            int occupant = getAnchorSlotForCell(cargo, i);
            if (occupant == -1) {
                return false;
            }
            if (occupant == i) {
                ItemStack stack = cargo.getItem(i);
                if (SpatialCargoItem.widthOf(stack) == 1
                        && SpatialCargoItem.heightOf(stack) == 1
                        && stack.getCount() < stack.getMaxStackSize()) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Creates a Fabric Transfer API {@link Storage} view over a 9x3 rocket cargo {@link Container}
     * that strictly enforces {@link SpatialCargoItem} 2D footprints and atomic {@link TransactionContext} rollback.
     */
    public static @NotNull Storage<ItemVariant> createStorage(@NotNull Container cargo) {
        return new SpatialCargoStorage(cargo);
    }

    private static final class SpatialCargoStorage extends SnapshotParticipant<NonNullList<ItemStack>> implements Storage<ItemVariant> {
        private final Container cargo;

        private SpatialCargoStorage(Container cargo) {
            this.cargo = cargo;
        }

        @Override
        protected NonNullList<ItemStack> createSnapshot() {
            int size = this.cargo.getContainerSize();
            NonNullList<ItemStack> snap = NonNullList.withSize(size, ItemStack.EMPTY);
            for (int i = 0; i < size; i++) {
                snap.set(i, this.cargo.getItem(i).copy());
            }
            return snap;
        }

        @Override
        protected void readSnapshot(NonNullList<ItemStack> snapshot) {
            int size = Math.min(snapshot.size(), this.cargo.getContainerSize());
            for (int i = 0; i < size; i++) {
                this.cargo.setItem(i, snapshot.get(i).copy());
            }
        }

        @Override
        protected void onFinalCommit() {
            this.cargo.setChanged();
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (maxAmount == 0) {
                return 0;
            }
            ItemStack probe = resource.toStack(1);
            int w = SpatialCargoItem.widthOf(probe);
            int h = SpatialCargoItem.heightOf(probe);
            int maxStack = Math.min(probe.getMaxStackSize(), this.cargo.getMaxStackSize());

            long remaining = maxAmount;
            boolean snapshotted = false;

            if (w > 1 || h > 1) {
                // Multi-slot spatial items (e.g., Vehicle Shipping Crates) occupy a full WxH rectangle per item
                while (remaining > 0) {
                    int anchor = findFirstFitSlot(this.cargo, probe);
                    if (anchor == -1) {
                        break;
                    }
                    if (!snapshotted) {
                        this.updateSnapshots(transaction);
                        snapshotted = true;
                    }
                    this.cargo.setItem(anchor, resource.toStack(1));
                    remaining--;
                }
                return maxAmount - remaining;
            }

            // 1x1 items: merge into existing partial stacks first
            int limit = Math.min(TOTAL_SLOTS, this.cargo.getContainerSize());
            if (maxStack > 1) {
                for (int i = 0; i < limit && remaining > 0; i++) {
                    ItemStack existing = this.cargo.getItem(i);
                    if (!existing.isEmpty() && resource.matches(existing) && existing.getCount() < maxStack) {
                        int canAdd = (int) Math.min(remaining, maxStack - existing.getCount());
                        if (canAdd > 0) {
                            if (!snapshotted) {
                                this.updateSnapshots(transaction);
                                snapshotted = true;
                            }
                            ItemStack updated = existing.copy();
                            updated.grow(canAdd);
                            this.cargo.setItem(i, updated);
                            remaining -= canAdd;
                        }
                    }
                }
            }

            // Place into unoccupied cells (never overwriting cells covered by multi-slot spatial items)
            for (int i = 0; i < limit && remaining > 0; i++) {
                if (isCellOccupied(this.cargo, i)) {
                    continue;
                }
                int canAdd = (int) Math.min(remaining, maxStack);
                if (canAdd > 0) {
                    if (!snapshotted) {
                        this.updateSnapshots(transaction);
                        snapshotted = true;
                    }
                    this.cargo.setItem(i, resource.toStack(canAdd));
                    remaining -= canAdd;
                }
            }
            return maxAmount - remaining;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (maxAmount == 0) {
                return 0;
            }
            long remaining = maxAmount;
            boolean snapshotted = false;
            int limit = Math.min(TOTAL_SLOTS, this.cargo.getContainerSize());
            for (int i = 0; i < limit && remaining > 0; i++) {
                ItemStack existing = this.cargo.getItem(i);
                if (existing.isEmpty() || !resource.matches(existing)) {
                    continue;
                }
                int take = (int) Math.min(remaining, existing.getCount());
                if (take > 0) {
                    if (!snapshotted) {
                        this.updateSnapshots(transaction);
                        snapshotted = true;
                    }
                    ItemStack updated = existing.copy();
                    updated.shrink(take);
                    this.cargo.setItem(i, updated.isEmpty() ? ItemStack.EMPTY : updated);
                    remaining -= take;
                }
            }
            return maxAmount - remaining;
        }

        @Override
        public @NotNull Iterator<StorageView<ItemVariant>> iterator() {
            int limit = Math.min(TOTAL_SLOTS, this.cargo.getContainerSize());
            List<StorageView<ItemVariant>> views = new ArrayList<>(limit);
            for (int i = 0; i < limit; i++) {
                final int slotIdx = i;
                views.add(new StorageView<>() {
                    @Override
                    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
                        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
                        ItemStack existing = SpatialCargoStorage.this.cargo.getItem(slotIdx);
                        if (existing.isEmpty() || !resource.matches(existing) || maxAmount == 0) {
                            return 0;
                        }
                        int take = (int) Math.min(maxAmount, existing.getCount());
                        SpatialCargoStorage.this.updateSnapshots(transaction);
                        ItemStack updated = existing.copy();
                        updated.shrink(take);
                        SpatialCargoStorage.this.cargo.setItem(slotIdx, updated.isEmpty() ? ItemStack.EMPTY : updated);
                        return take;
                    }

                    @Override
                    public boolean isResourceBlank() {
                        return SpatialCargoStorage.this.cargo.getItem(slotIdx).isEmpty();
                    }

                    @Override
                    public ItemVariant getResource() {
                        ItemStack stack = SpatialCargoStorage.this.cargo.getItem(slotIdx);
                        return stack.isEmpty() ? ItemVariant.blank() : ItemVariant.of(stack);
                    }

                    @Override
                    public long getAmount() {
                        return SpatialCargoStorage.this.cargo.getItem(slotIdx).getCount();
                    }

                    @Override
                    public long getCapacity() {
                        ItemStack stack = SpatialCargoStorage.this.cargo.getItem(slotIdx);
                        return stack.isEmpty() ? 64L : stack.getMaxStackSize();
                    }
                });
            }
            return views.iterator();
        }
    }
}
