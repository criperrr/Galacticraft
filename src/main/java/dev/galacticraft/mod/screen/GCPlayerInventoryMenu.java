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

import dev.galacticraft.mod.content.GCAccessorySlots;
import dev.galacticraft.mod.screen.slot.AccessorySlot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

public class GCPlayerInventoryMenu extends AbstractContainerMenu {
    public static final int TAB_GEAR = 0;
    public static final int TAB_PLSS_BOARD = 1;

    // Tab 0 (Gear & Life Support): slots 0..3 (O2) at x=88, slots 4..7 (Accessories) at x=110
    public static final int GEAR_O2_X = 88;
    public static final int GEAR_ACC_X = 110;
    public static final int GEAR_SLOT_START_Y = 32;

    // Tab 1 (3D PLSS Backpack PCB Board): 4 IC chip sockets (slots 8..11) around central PLSS Core
    public static final int[] PLSS_CHIP_X = {26, 26, 126, 126};
    public static final int[] PLSS_CHIP_Y = {36, 76, 36, 76};

    public static final int PLAYER_INV_X = 43;
    public static final int PLAYER_INV_Y = 114;
    public static final int PLAYER_HOTBAR_Y = 172;

    public final Container inventory;
    public final Player player;
    private int activeTab = TAB_GEAR;

    public GCPlayerInventoryMenu(int syncId, Inventory playerInventory, Player player) {
        super(GCMenuTypes.PLAYER_INV_GC, syncId);

        this.player = player;
        this.inventory = player.galacticraft$getGearInv();

        // Slots 0..3: Oxygen Mask, Oxygen Gear, Tank 1, Tank 2 (Tab 0)
        for (int i = 0; i < 4; ++i) {
            this.addSlot(new TabbedAccessorySlot(
                    inventory, player, i,
                    GEAR_O2_X, GEAR_SLOT_START_Y + i * 18,
                    GCAccessorySlots.SLOT_TAGS.get(i),
                    GCAccessorySlots.SLOT_SPRITES.get(i),
                    () -> this.activeTab == TAB_GEAR
            ));
        }

        // Slots 4..7: Accessories — EVA RCS, Shield Controller, Frequency Module, Sensor Glasses (Tab 0)
        for (int i = 4; i < 8; ++i) {
            this.addSlot(new TabbedAccessorySlot(
                    inventory, player, i,
                    GEAR_ACC_X, GEAR_SLOT_START_Y + (i - 4) * 18,
                    GCAccessorySlots.SLOT_TAGS.get(i),
                    GCAccessorySlots.SLOT_SPRITES.get(i),
                    () -> this.activeTab == TAB_GEAR
            ));
        }

        // Slots 8..11: 4 Suit Module IC Chips seated into the 3D PLSS Backpack Motherboard (Tab 1)
        for (int i = 8; i < 12; ++i) {
            int chipIdx = i - 8;
            this.addSlot(new TabbedAccessorySlot(
                    inventory, player, i,
                    PLSS_CHIP_X[chipIdx], PLSS_CHIP_Y[chipIdx],
                    GCAccessorySlots.SLOT_TAGS.get(i),
                    GCAccessorySlots.SLOT_SPRITES.get(i),
                    () -> this.activeTab == TAB_PLSS_BOARD
            ));
        }

        // Player main inv (centered inside 248x196 aerospace chassis)
        for (int slotY = 0; slotY < 3; ++slotY) {
            for (int slotX = 0; slotX < 9; ++slotX) {
                this.addSlot(new Slot(playerInventory, slotX + (slotY + 1) * 9, PLAYER_INV_X + slotX * 18, PLAYER_INV_Y + slotY * 18));
            }
        }

        // Player hotbar
        for (int slotY = 0; slotY < 9; ++slotY) {
            this.addSlot(new Slot(playerInventory, slotY, PLAYER_INV_X + slotY * 18, PLAYER_HOTBAR_Y));
        }
    }

    public GCPlayerInventoryMenu(int syncId, Inventory inv) {
        this(syncId, inv, inv.player);
    }

    public int getActiveTab() {
        return this.activeTab;
    }

    public void setActiveTab(int tab) {
        this.activeTab = (tab == TAB_PLSS_BOARD) ? TAB_PLSS_BOARD : TAB_GEAR;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getUUID().equals(this.player.getUUID());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack stack = ItemStack.EMPTY;
        Slot slotFrom = this.slots.get(index);
        if (slotFrom.hasItem()) {
            ItemStack stackFrom = slotFrom.getItem();
            stack = stackFrom.copy();

            if (index < 12) {
                if (!this.moveItemStackTo(stackFrom, 39, 48, false)
                        && !this.moveItemStackTo(stackFrom, 12, 39, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < 39) {
                if (!this.moveItemStackTo(stackFrom, 0, 12, false)
                        && !this.moveItemStackTo(stackFrom, 39, 48, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < 48) {
                if (!this.moveItemStackTo(stackFrom, 0, 12, false)
                        && !this.moveItemStackTo(stackFrom, 12, 39, false)) {
                    return ItemStack.EMPTY;
                }
            }

            slotFrom.onQuickCraft(stackFrom, stack);

            if (stackFrom.isEmpty()) {
                slotFrom.set(ItemStack.EMPTY);
            } else {
                slotFrom.setChanged();
            }

            if (stackFrom.getCount() == stack.getCount()) {
                return ItemStack.EMPTY;
            }

            slotFrom.onTake(player, stackFrom);
        }

        return stack;
    }

    private static final class TabbedAccessorySlot extends AccessorySlot {
        private final BooleanSupplier activeCheck;

        TabbedAccessorySlot(
                Container inventory,
                LivingEntity owner,
                int index,
                int x,
                int y,
                TagKey<Item> tag,
                ResourceLocation icon,
                BooleanSupplier activeCheck
        ) {
            super(inventory, owner, index, x, y, tag, icon);
            this.activeCheck = activeCheck;
        }

        @Override
        public boolean isActive() {
            return this.activeCheck.getAsBoolean();
        }
    }
}
