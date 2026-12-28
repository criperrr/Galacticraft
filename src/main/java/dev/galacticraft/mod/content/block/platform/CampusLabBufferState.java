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

package dev.galacticraft.mod.content.block.platform;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

/**
 * Dedicated TRE energy, fluid, and item buffers exposed on the three external wall I/O ports
 * ({@code energy}, {@code fluid}, {@code item}) of an installed Campus Laboratory.
 */
@SuppressWarnings("UnstableApiUsage")
public final class CampusLabBufferState {
    public static final long ENERGY_CAPACITY = 200_000L;
    public static final long ENERGY_MAX_IO = 4_000L;
    public static final long FLUID_CAPACITY = 32L * FluidConstants.BUCKET;
    public static final int ITEM_SLOTS = 9;

    private static final String TAG_ENERGY = "Energy";
    private static final String TAG_FLUID = "Fluid";
    private static final String TAG_ITEMS = "Items";
    private static final String TAG_SLOT = "Slot";

    private final Runnable onChange;
    private final SimpleEnergyStorage energyStorage;
    private final SingleFluidStorage fluidStorage;
    private final SimpleContainer itemContainer;
    private final InventoryStorage itemStorage;

    public CampusLabBufferState(@NotNull Runnable onChange) {
        this.onChange = onChange;
        this.energyStorage = new SimpleEnergyStorage(ENERGY_CAPACITY, ENERGY_MAX_IO, ENERGY_MAX_IO) {
            @Override
            protected void onFinalCommit() {
                onChange.run();
            }
        };
        this.fluidStorage = SingleFluidStorage.withFixedCapacity(FLUID_CAPACITY, onChange);
        this.itemContainer = new SimpleContainer(ITEM_SLOTS);
        this.itemContainer.addListener(container -> onChange.run());
        this.itemStorage = InventoryStorage.of(this.itemContainer, null);
    }

    public @NotNull EnergyStorage energyStorage() {
        return this.energyStorage;
    }

    public @NotNull Storage<FluidVariant> fluidStorage() {
        return this.fluidStorage;
    }

    public @NotNull Storage<ItemVariant> itemStorage() {
        return this.itemStorage;
    }

    public @NotNull SimpleContainer itemContainer() {
        return this.itemContainer;
    }

    public long getEnergy() {
        return this.energyStorage.amount;
    }

    public long extractEnergy(long amount) {
        if (amount <= 0L || this.energyStorage.amount <= 0L) {
            return 0L;
        }
        long taken = Math.min(this.energyStorage.amount, amount);
        this.energyStorage.amount -= taken;
        this.onChange.run();
        return taken;
    }

    public int getTotalItemCount() {
        int total = 0;
        for (int i = 0; i < this.itemContainer.getContainerSize(); i++) {
            ItemStack stack = this.itemContainer.getItem(i);
            if (!stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public long getFluidAmount() {
        return this.fluidStorage.amount;
    }

    public @NotNull FluidVariant getFluidVariant() {
        return this.fluidStorage.variant;
    }

    public void clear() {
        this.energyStorage.amount = 0L;
        this.fluidStorage.variant = FluidVariant.blank();
        this.fluidStorage.amount = 0L;
        this.itemContainer.clearContent();
    }

    public void dropItems(@NotNull Level level, @NotNull BlockPos dropPos) {
        for (int i = 0; i < this.itemContainer.getContainerSize(); i++) {
            ItemStack stack = this.itemContainer.getItem(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, dropPos.getX() + 0.5, dropPos.getY() + 0.5, dropPos.getZ() + 0.5, stack.copy());
            }
        }
        this.itemContainer.clearContent();
    }

    public @NotNull CompoundTag save(@NotNull HolderLookup.Provider lookup) {
        CompoundTag tag = new CompoundTag();
        if (this.energyStorage.amount > 0L) {
            tag.putLong(TAG_ENERGY, this.energyStorage.amount);
        }
        if (!this.fluidStorage.isResourceBlank() && this.fluidStorage.amount > 0L) {
            CompoundTag fluidTag = new CompoundTag();
            this.fluidStorage.writeNbt(fluidTag, lookup);
            tag.put(TAG_FLUID, fluidTag);
        }
        ListTag items = new ListTag();
        for (int i = 0; i < this.itemContainer.getContainerSize(); i++) {
            ItemStack stack = this.itemContainer.getItem(i);
            if (!stack.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putByte(TAG_SLOT, (byte) i);
                items.add(stack.save(lookup, itemTag));
            }
        }
        if (!items.isEmpty()) {
            tag.put(TAG_ITEMS, items);
        }
        return tag;
    }

    public void load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        this.clear();
        this.energyStorage.amount = Math.clamp(tag.getLong(TAG_ENERGY), 0L, ENERGY_CAPACITY);
        if (tag.contains(TAG_FLUID, Tag.TAG_COMPOUND)) {
            this.fluidStorage.readNbt(tag.getCompound(TAG_FLUID), lookup);
        }
        ListTag items = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag itemTag = items.getCompound(i);
            int slot = itemTag.getByte(TAG_SLOT) & 0xFF;
            if (slot >= 0 && slot < this.itemContainer.getContainerSize()) {
                ItemStack.parse(lookup, itemTag).ifPresent(stack -> this.itemContainer.setItem(slot, stack));
            }
        }
    }
}
