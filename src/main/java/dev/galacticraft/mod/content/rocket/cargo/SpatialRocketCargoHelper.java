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

import dev.galacticraft.api.rocket.assembly.MountedPartNode;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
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
import java.util.Locale;
import java.util.function.IntSupplier;

/**
 * Dynamic 2D spatial grid logic (9 columns x {@code 0..6} rows = {@code 0..54} cells) for modular
 * rocket cargo inventories. Row capacity scales dynamically with installed {@code cargo_bay_*}
 * modules, and multi-slot footprints declared by {@link SpatialCargoItem} (such as
 * {@code VehicleCrateItem}) are strictly enforced in both GUI and Fabric Transfer API operations.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SpatialRocketCargoHelper {
    public static final int COLS = 9;
    public static final int DEFAULT_ROWS = 3;
    public static final int MAX_ROWS = 6;
    public static final int MAX_SLOTS = COLS * MAX_ROWS;

    private SpatialRocketCargoHelper() {
    }

    /**
     * Computes how many 9-slot cargo rows ({@code 0..6}) a modular rocket provides based on its
     * installed {@code cargo_bay_*} modules (plus 1 compact crew locker row if crewed capsules are present).
     * Unmanned rockets with 0 cargo bays have {@code 0} rows ({@code 0} cargo slots).
     */
    public static int computeCargoRows(@NotNull RocketAssemblyGraph graph) {
        if (graph.isEmpty()) {
            return 0;
        }
        int bayRows = 0;
        for (MountedPartNode part : graph.allActiveParts()) {
            RocketPartConfig cfg = part.config();
            String id = (cfg.familyId() + "_" + cfg.modelId()).toLowerCase(Locale.ROOT);
            if (id.contains("cargo_bay")) {
                int sizeTier = cfg.diameter() >= 9 ? 3 : (cfg.diameter() >= 5 ? 2 : 1);
                bayRows += Math.max(1, sizeTier + Math.max(0, cfg.heightBlocks() - 1));
            }
        }
        int crewLockerRows = graph.crewSeats().isEmpty() ? 0 : 1;
        return Math.clamp(bayRows + crewLockerRows, 0, MAX_ROWS);
    }

    public static int activeSlots(int rows) {
        return Math.clamp(rows, 0, MAX_ROWS) * COLS;
    }

    public static int getAnchorSlotForCell(@NotNull Container cargo, int cellIndex) {
        return getAnchorSlotForCell(cargo, cellIndex, Math.min(MAX_ROWS, cargo.getContainerSize() / COLS));
    }

    /**
     * Returns the anchor slot index of the item occupying {@code cellIndex} (either directly or
     * as part of a multi-slot {@link SpatialCargoItem} rectangle), or {@code -1} if free.
     */
    public static int getAnchorSlotForCell(@NotNull Container cargo, int cellIndex, int activeRows) {
        int limit = Math.min(activeSlots(activeRows), cargo.getContainerSize());
        if (cellIndex < 0 || cellIndex >= limit) {
            return -1;
        }
        int targetCol = cellIndex % COLS;
        int targetRow = cellIndex / COLS;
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

    public static boolean isCellOccupied(@NotNull Container cargo, int cellIndex, int activeRows) {
        return getAnchorSlotForCell(cargo, cellIndex, activeRows) != -1;
    }

    public static boolean canPlaceAt(@NotNull Container cargo, int anchorIndex, @NotNull ItemStack stack, int ignoreAnchorIndex, int activeRows) {
        int clampedRows = Math.clamp(activeRows, 0, MAX_ROWS);
        int limit = Math.min(activeSlots(clampedRows), cargo.getContainerSize());
        if (stack.isEmpty() || clampedRows <= 0 || anchorIndex < 0 || anchorIndex >= limit) {
            return false;
        }
        int col = anchorIndex % COLS;
        int row = anchorIndex / COLS;
        int w = SpatialCargoItem.widthOf(stack);
        int h = SpatialCargoItem.heightOf(stack);
        if (col + w > COLS || row + h > clampedRows) {
            return false;
        }

        if (w == 1 && h == 1) {
            int occupant = getAnchorSlotForCell(cargo, anchorIndex, clampedRows);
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
                int occupant = getAnchorSlotForCell(cargo, cell, clampedRows);
                if (occupant != -1 && occupant != ignoreAnchorIndex) {
                    return false;
                }
            }
        }
        return true;
    }

    public static int findFirstFitSlot(@NotNull Container cargo, @NotNull ItemStack stack, int activeRows) {
        int clampedRows = Math.clamp(activeRows, 0, MAX_ROWS);
        int limit = Math.min(activeSlots(clampedRows), cargo.getContainerSize());
        if (stack.isEmpty() || limit <= 0) {
            return -1;
        }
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
            if (canPlaceAt(cargo, i, stack, -1, clampedRows)) {
                return i;
            }
        }
        return -1;
    }

    public static int countOccupiedCells(@NotNull Container cargo) {
        return countOccupiedCells(cargo, Math.min(MAX_ROWS, cargo.getContainerSize() / COLS));
    }

    public static int countOccupiedCells(@NotNull Container cargo, int activeRows) {
        int limit = Math.min(activeSlots(activeRows), cargo.getContainerSize());
        int occupied = 0;
        for (int i = 0; i < limit; i++) {
            if (isCellOccupied(cargo, i, activeRows)) {
                occupied++;
            }
        }
        return occupied;
    }

    public static boolean isCargoFull(@NotNull Container cargo) {
        return isCargoFull(cargo, Math.min(MAX_ROWS, cargo.getContainerSize() / COLS));
    }

    public static boolean isCargoFull(@NotNull Container cargo, int activeRows) {
        int limit = Math.min(activeSlots(activeRows), cargo.getContainerSize());
        if (limit <= 0) {
            return true;
        }
        for (int i = 0; i < limit; i++) {
            int occupant = getAnchorSlotForCell(cargo, i, activeRows);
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

    public static @NotNull Storage<ItemVariant> createStorage(@NotNull Container cargo, @NotNull IntSupplier activeRowsSupplier) {
        return new SpatialCargoStorage(cargo, activeRowsSupplier);
    }

    private static final class SpatialCargoStorage extends SnapshotParticipant<NonNullList<ItemStack>> implements Storage<ItemVariant> {
        private final Container cargo;
        private final IntSupplier activeRowsSupplier;

        private SpatialCargoStorage(Container cargo, IntSupplier activeRowsSupplier) {
            this.cargo = cargo;
            this.activeRowsSupplier = activeRowsSupplier;
        }

        private int currentRows() {
            return Math.clamp(this.activeRowsSupplier.getAsInt(), 0, MAX_ROWS);
        }

        private int currentLimit() {
            return Math.min(activeSlots(this.currentRows()), this.cargo.getContainerSize());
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
            int rows = this.currentRows();
            int limit = this.currentLimit();
            if (maxAmount == 0 || rows <= 0 || limit <= 0) {
                return 0;
            }
            ItemStack probe = resource.toStack(1);
            int w = SpatialCargoItem.widthOf(probe);
            int h = SpatialCargoItem.heightOf(probe);
            int maxStack = Math.min(probe.getMaxStackSize(), this.cargo.getMaxStackSize());

            long remaining = maxAmount;
            boolean snapshotted = false;

            if (w > 1 || h > 1) {
                while (remaining > 0) {
                    int anchor = findFirstFitSlot(this.cargo, probe, rows);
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

            for (int i = 0; i < limit && remaining > 0; i++) {
                if (isCellOccupied(this.cargo, i, rows)) {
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
            int limit = this.cargo.getContainerSize();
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
            int limit = this.cargo.getContainerSize();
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
