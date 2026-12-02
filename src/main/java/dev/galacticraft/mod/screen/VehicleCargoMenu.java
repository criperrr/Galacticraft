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

package dev.galacticraft.mod.screen;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dynamic-size cargo container menu for modular vehicles (renders the exact number of slots,
 * e.g. 4 centered slots for an Astro Miner, without vanilla 5-slot hopper or 9-slot chest padding).
 */
public class VehicleCargoMenu extends AbstractContainerMenu {
    public final int slotCount;
    public final int cargoRows;
    public final int playerInvY;
    private final Container cargo;

    public VehicleCargoMenu(int syncId, Inventory playerInventory, int slotCount) {
        this(syncId, playerInventory, new SimpleContainer(Math.clamp(slotCount, 1, 54)), Math.clamp(slotCount, 1, 54));
    }

    public VehicleCargoMenu(int syncId, Inventory playerInventory, Container cargo, int slotCount) {
        super(GCMenuTypes.VEHICLE_CARGO, syncId);
        this.slotCount = Math.clamp(slotCount, 1, 54);
        this.cargo = cargo;
        this.cargoRows = Math.max(1, (this.slotCount + 8) / 9);
        this.playerInvY = 22 + this.cargoRows * 18 + 14;

        // Add exact cargo slots, horizontally centered on each row when < 9 columns
        for (int i = 0; i < this.slotCount; i++) {
            int row = i / 9;
            int col = i % 9;
            int colsInRow = Math.min(9, this.slotCount - row * 9);
            int rowStartX = (176 - colsInRow * 18) / 2 + 1;
            this.addSlot(new Slot(this.cargo, i, rowStartX + col * 18, 22 + row * 18));
        }

        // Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, this.playerInvY + row * 18));
            }
        }

        // Hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, this.playerInvY + 58));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < this.slotCount) {
                if (!this.moveItemStackTo(stack, this.slotCount, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, this.slotCount, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.cargo.stillValid(player);
    }
}
