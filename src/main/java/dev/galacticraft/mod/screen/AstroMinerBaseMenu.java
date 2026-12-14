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

import dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

/**
 * Container menu for the {@code 2x2x2} Astro Miner Docking Base: 54 ore output slots (6x9),
 * 1 dedicated battery charging slot, live synced telemetry counters, and player inventory.
 */
public class AstroMinerBaseMenu extends AbstractContainerMenu {
    public static final int BATTERY_SLOT_INDEX = AstroMinerBaseBlockEntity.INVENTORY_SLOTS;
    private static final int PLAYER_INV_START = BATTERY_SLOT_INDEX + 1;

    public final BlockPos blockPos;
    private final Container container;
    private final Container batteryContainer;
    private final ContainerData data;

    public AstroMinerBaseMenu(int syncId, Inventory playerInventory, BlockPos pos) {
        this(syncId, playerInventory, pos, null);
    }

    public AstroMinerBaseMenu(int syncId, Inventory playerInventory, AstroMinerBaseBlockEntity blockEntity) {
        this(syncId, playerInventory, blockEntity.getBlockPos(), blockEntity);
    }

    private AstroMinerBaseMenu(int syncId, Inventory playerInventory, BlockPos pos, @Nullable AstroMinerBaseBlockEntity blockEntity) {
        super(GCMenuTypes.ASTRO_MINER_BASE, syncId);
        this.blockPos = pos;
        this.container = blockEntity != null ? blockEntity.getInventory() : new SimpleContainer(AstroMinerBaseBlockEntity.INVENTORY_SLOTS);
        this.batteryContainer = blockEntity != null ? blockEntity.getBatteryInventory() : new SimpleContainer(1);
        this.data = blockEntity != null ? blockEntity.getContainerData() : new SimpleContainerData(AstroMinerBaseBlockEntity.CONTAINER_DATA_COUNT);
        this.addDataSlots(this.data);

        // 54 ore output slots (6 rows x 9 cols) starting at (8, 52)
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(this.container, col + row * 9, 8 + col * 18, 52 + row * 18));
            }
        }

        // Dedicated battery charging slot at (150, 29) — drains Galacticraft/Fabric batteries into the base buffer
        this.addSlot(new Slot(this.batteryContainer, 0, 150, 29) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return isBatteryItem(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player inventory (3 rows x 9 cols) starting at (8, 174)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 174 + row * 18));
            }
        }

        // Hotbar starting at (8, 232)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 232));
        }
    }

    public static boolean isBatteryItem(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        EnergyStorage storage = ContainerItemContext.withConstant(stack).find(EnergyStorage.ITEM);
        return storage != null && storage.supportsExtraction();
    }

    public long getBaseEnergy() {
        long lo = this.data.get(0) & 0xFFFFL;
        long hi = this.data.get(1) & 0xFFFFL;
        return (hi << 16) | lo;
    }

    public boolean hasLinkedMiner() {
        return this.data.get(2) != 0;
    }

    public @NotNull SimPhase getMinerPhase() {
        int ord = this.data.get(3);
        SimPhase[] vals = SimPhase.values();
        return (ord >= 0 && ord < vals.length) ? vals[ord] : SimPhase.DOCKED_IDLE;
    }

    public int getAsteroidsCompleted() {
        return this.data.get(4);
    }

    public int getTotalBlocksMined() {
        int lo = this.data.get(5) & 0xFFFF;
        int hi = this.data.get(6) & 0xFFFF;
        return (hi << 16) | lo;
    }

    public int getMinerEnergyPct() {
        return this.data.get(7);
    }

    public int getPendingDeposits() {
        int lo = this.data.get(8) & 0xFFFF;
        int hi = this.data.get(9) & 0xFFFF;
        return (hi << 16) | lo;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < PLAYER_INV_START) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (isBatteryItem(stack) && this.moveItemStackTo(stack, BATTERY_SLOT_INDEX, BATTERY_SLOT_INDEX + 1, false)) {
                // Moved battery directly into the charging slot
            } else if (!this.moveItemStackTo(stack, 0, AstroMinerBaseBlockEntity.INVENTORY_SLOTS, false)) {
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
        return player.distanceToSqr(this.blockPos.getX() + 1.0, this.blockPos.getY() + 1.0, this.blockPos.getZ() + 1.0) <= 64.0;
    }
}
