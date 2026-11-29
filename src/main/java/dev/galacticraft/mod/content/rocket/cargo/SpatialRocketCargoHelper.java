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
 * Dynamic 2D spatial grid logic (9 columns x up to 6 rows, {@code 0..54} exact active slots) for
 * modular rocket cargo inventories. Capacity scales strictly per installed {@code cargo_bay_*}
 * module diameter:
 * <ul>
 *   <li>{@code 1x1}: 5 slots per module</li>
 *   <li>{@code 3x3}: 9 slots (1 bar) per module</li>
 *   <li>{@code 5x5}: 12 slots (1 bar + 3 slots) per module</li>
 *   <li>{@code 7x7}: 15 slots (1 bar + 6 slots) per module</li>
 *   <li>{@code 9x9}: 18 slots (2 bars) per module</li>
 *   <li>{@code 11x11}: 27 slots (3 bars) per module</li>
 * </ul>
 * Multi-slot footprints declared by {@link SpatialCargoItem} (such as {@code VehicleCrateItem})
 * are strictly enforced in both GUI and Fabric Transfer API operations, including across partial rows.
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
     * Returns the exact cargo slot grant for a single {@code cargo_bay_*} module of the given diameter.
     */
    public static int slotsForCargoBayDiameter(int diameter) {
        if (diameter <= 1) {
            return 5;
        }
        if (diameter <= 3) {
            return 9;
        }
        if (diameter <= 5) {
            return 12;
        }
        if (diameter <= 7) {
            return 15;
        }
        if (diameter <= 9) {
            return 18;
        }
        return 27;
    }

    /**
     * Computes exact active cargo slots ({@code 0..54}) strictly from installed {@code cargo_bay_*}
     * modules. Rockets without any cargo bay module have {@code 0} cargo slots.
     */
    public static int computeCargoSlots(@NotNull RocketAssemblyGraph graph) {
        if (graph.isEmpty()) {
            return 0;
        }
        int totalSlots = 0;
        for (MountedPartNode part : graph.allActiveParts()) {
            RocketPartConfig cfg = part.config();
            String id = (cfg.familyId() + "_" + cfg.modelId()).toLowerCase(Locale.ROOT);
            if (id.contains("cargo_bay")) {
                totalSlots += slotsForCargoBayDiameter(cfg.diameter());
            }
        }
        return Math.clamp(totalSlots, 0, MAX_SLOTS);
    }

    /**
     * Returns the number of visual 9-column rows ({@code 0..6}) needed to display {@code activeSlots}.
     */
    public static int rowsForSlots(int activeSlots) {
        int clamped = Math.clamp(activeSlots, 0, MAX_SLOTS);
        return (clamped + COLS - 1) / COLS;
    }

    public static int getAnchorSlotForCell(@NotNull Container cargo, int cellIndex) {
        return getAnchorSlotForCell(cargo, cellIndex, Math.min(MAX_SLOTS, cargo.getContainerSize()));
    }

    /**
     * Returns the anchor slot index of the item occupying {@code cellIndex} (either directly or
     * as part of a multi-slot {@link SpatialCargoItem} rectangle), or {@code -1} if free.
     */
    public static int getAnchorSlotForCell(@NotNull Container cargo, int cellIndex, int activeSlots) {
        int limit = Math.min(Math.clamp(activeSlots, 0, MAX_SLOTS), cargo.getContainerSize());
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

    public static boolean isCellOccupied(@NotNull Container cargo, int cellIndex, int activeSlots) {
        return getAnchorSlotForCell(cargo, cellIndex, activeSlots) != -1;
    }

    public static boolean canPlaceAt(@NotNull Container cargo, int anchorIndex, @NotNull ItemStack stack, int ignoreAnchorIndex, int activeSlots) {
        int limit = Math.min(Math.clamp(activeSlots, 0, MAX_SLOTS), cargo.getContainerSize());
        if (stack.isEmpty() || limit <= 0 || anchorIndex < 0 || anchorIndex >= limit) {
            return false;
        }
        int col = anchorIndex % COLS;
        int row = anchorIndex / COLS;
        int w = SpatialCargoItem.widthOf(stack);
        int h = SpatialCargoItem.heightOf(stack);
        if (col + w > COLS) {
            return false;
        }

        if (w == 1 && h == 1) {
            int occupant = getAnchorSlotForCell(cargo, anchorIndex, limit);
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
                if (cell >= limit) {
                    return false;
                }
                int occupant = getAnchorSlotForCell(cargo, cell, limit);
                if (occupant != -1 && occupant != ignoreAnchorIndex) {
                    return false;
                }
            }
        }
        return true;
    }

    public static int findFirstFitSlot(@NotNull Container cargo, @NotNull ItemStack stack, int activeSlots) {
        int limit = Math.min(Math.clamp(activeSlots, 0, MAX_SLOTS), cargo.getContainerSize());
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
            if (canPlaceAt(cargo, i, stack, -1, limit)) {
                return i;
            }
        }
        return -1;
    }

    public static int countOccupiedCells(@NotNull Container cargo) {
        return countOccupiedCells(cargo, Math.min(MAX_SLOTS, cargo.getContainerSize()));
    }

    public static int countOccupiedCells(@NotNull Container cargo, int activeSlots) {
        int limit = Math.min(Math.clamp(activeSlots, 0, MAX_SLOTS), cargo.getContainerSize());
        int occupied = 0;
        for (int i = 0; i < limit; i++) {
            if (isCellOccupied(cargo, i, limit)) {
                occupied++;
            }
        }
        return occupied;
    }

    public static boolean isCargoFull(@NotNull Container cargo) {
        return isCargoFull(cargo, Math.min(MAX_SLOTS, cargo.getContainerSize()));
    }

    public static boolean isCargoFull(@NotNull Container cargo, int activeSlots) {
        int limit = Math.min(Math.clamp(activeSlots, 0, MAX_SLOTS), cargo.getContainerSize());
        if (limit <= 0) {
            return true;
        }
        for (int i = 0; i < limit; i++) {
            int occupant = getAnchorSlotForCell(cargo, i, limit);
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

    public static @NotNull Storage<ItemVariant> createStorage(@NotNull Container cargo, @NotNull IntSupplier activeSlotsSupplier) {
        return new SpatialCargoStorage(cargo, activeSlotsSupplier);
    }

    private static final class SpatialCargoStorage extends SnapshotParticipant<NonNullList<ItemStack>> implements Storage<ItemVariant> {
        private final Container cargo;
        private final IntSupplier activeSlotsSupplier;

        private SpatialCargoStorage(Container cargo, IntSupplier activeSlotsSupplier) {
            this.cargo = cargo;
            this.activeSlotsSupplier = activeSlotsSupplier;
        }

        private int currentLimit() {
            return Math.min(Math.clamp(this.activeSlotsSupplier.getAsInt(), 0, MAX_SLOTS), this.cargo.getContainerSize());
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
            int limit = this.currentLimit();
            if (maxAmount == 0 || limit <= 0) {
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
                    int anchor = findFirstFitSlot(this.cargo, probe, limit);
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
                if (isCellOccupied(this.cargo, i, limit)) {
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
