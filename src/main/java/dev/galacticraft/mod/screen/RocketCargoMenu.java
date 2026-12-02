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

import dev.galacticraft.api.vehicle.SpatialCargoItem;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

/**
 * Dynamic spatial cargo menu ({@code 1..54} exact active slots across {@code 1..6} rows) for
 * modular rockets. Supports both editable (in-flight) and read-only (parked on pad) modes,
 * strictly enforcing {@link SpatialCargoItem} 2D footprints even across partial rows.
 */
public class RocketCargoMenu extends AbstractContainerMenu {
    public record OpeningData(boolean readOnly, int activeSlots, int rocketEntityId, boolean canDeployInVacuum) {
        public OpeningData(boolean readOnly, int activeSlots) {
            this(readOnly, activeSlots, -1, false);
        }

        public static final StreamCodec<ByteBuf, OpeningData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, OpeningData::readOnly,
                ByteBufCodecs.VAR_INT, OpeningData::activeSlots,
                ByteBufCodecs.VAR_INT, OpeningData::rocketEntityId,
                ByteBufCodecs.BOOL, OpeningData::canDeployInVacuum,
                OpeningData::new
        );
    }

    private final Container cargo;
    private final boolean readOnly;
    private final int cargoSlotCount;
    private final int rows;
    private final int rocketEntityId;
    private final boolean canDeployInVacuum;
    private final Predicate<Player> validCheck;

    public RocketCargoMenu(int syncId, Inventory playerInv, OpeningData data) {
        this(syncId, playerInv, new SimpleContainer(SpatialRocketCargoHelper.MAX_SLOTS), data.readOnly(), data.activeSlots(), data.rocketEntityId(), data.canDeployInVacuum(), player -> true);
    }

    public RocketCargoMenu(int syncId, Inventory playerInv, Container cargo, boolean readOnly, int activeSlots, Predicate<Player> validCheck) {
        this(syncId, playerInv, cargo, readOnly, activeSlots, -1, false, validCheck);
    }

    public RocketCargoMenu(int syncId, Inventory playerInv, Container cargo, boolean readOnly, int activeSlots, int rocketEntityId, boolean canDeployInVacuum, Predicate<Player> validCheck) {
        super(GCMenuTypes.ROCKET_CARGO, syncId);
        this.cargo = cargo;
        this.readOnly = readOnly;
        this.cargoSlotCount = Math.clamp(activeSlots, 1, SpatialRocketCargoHelper.MAX_SLOTS);
        this.rows = SpatialRocketCargoHelper.rowsForSlots(this.cargoSlotCount);
        this.rocketEntityId = rocketEntityId;
        this.canDeployInVacuum = canDeployInVacuum;
        this.validCheck = validCheck;

        for (int index = 0; index < this.cargoSlotCount; index++) {
            int row = index / SpatialRocketCargoHelper.COLS;
            int col = index % SpatialRocketCargoHelper.COLS;
            this.addSlot(new SpatialRocketSlot(cargo, index, 8 + col * 18, 18 + row * 18));
        }

        // Standard vanilla chest player inventory positioning for any visual row count (1..6)
        int invOffset = (this.rows - 4) * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 103 + row * 18 + invOffset));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 161 + invOffset));
        }
    }

    public Container getCargo() {
        return this.cargo;
    }

    public boolean isReadOnly() {
        return this.readOnly;
    }

    public int getRows() {
        return this.rows;
    }

    public int getCargoSlotCount() {
        return this.cargoSlotCount;
    }

    public int getRocketEntityId() {
        return this.rocketEntityId;
    }

    public boolean canDeployInVacuum() {
        return this.canDeployInVacuum;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (this.readOnly) {
            if ((slotId >= 0 && slotId < this.cargoSlotCount) || clickType == ClickType.QUICK_MOVE || clickType == ClickType.PICKUP_ALL) {
                this.sendAllDataToRemote();
                return;
            }
            super.clicked(slotId, button, clickType, player);
            return;
        }

        if (slotId >= 0 && slotId < this.cargoSlotCount) {
            int anchor = SpatialRocketCargoHelper.getAnchorSlotForCell(this.cargo, slotId, this.cargoSlotCount);
            ItemStack carried = this.getCarried();

            if (anchor != -1 && anchor != slotId) {
                if (carried.isEmpty() && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE)) {
                    super.clicked(anchor, button, clickType, player);
                    return;
                }
                this.sendAllDataToRemote();
                return;
            }

            if (clickType == ClickType.SWAP && button >= 0 && button < 9) {
                ItemStack hotbarStack = player.getInventory().getItem(button);
                if (!hotbarStack.isEmpty() && !SpatialRocketCargoHelper.canPlaceAt(this.cargo, slotId, hotbarStack, anchor, this.cargoSlotCount)) {
                    this.sendAllDataToRemote();
                    return;
                }
            }

            if (!carried.isEmpty() && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_CRAFT)) {
                if (!SpatialRocketCargoHelper.canPlaceAt(this.cargo, slotId, carried, anchor, this.cargoSlotCount)) {
                    this.sendAllDataToRemote();
                    return;
                }
            }
        }

        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(Player player, int index) {
        if (this.readOnly) {
            return ItemStack.EMPTY;
        }
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < this.cargoSlotCount) {
            if (!this.moveItemStackTo(stack, this.cargoSlotCount, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int w = SpatialCargoItem.widthOf(stack);
            int h = SpatialCargoItem.heightOf(stack);
            if (w > 1 || h > 1) {
                int fit = SpatialRocketCargoHelper.findFirstFitSlot(this.cargo, stack, this.cargoSlotCount);
                if (fit == -1) {
                    return ItemStack.EMPTY;
                }
                this.cargo.setItem(fit, stack.split(1));
                this.cargo.setChanged();
            } else {
                int maxStack = stack.getMaxStackSize();
                for (int i = 0; i < this.cargoSlotCount && !stack.isEmpty(); i++) {
                    ItemStack existing = this.cargo.getItem(i);
                    if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < maxStack) {
                        int move = Math.min(stack.getCount(), maxStack - existing.getCount());
                        existing.grow(move);
                        stack.shrink(move);
                        this.cargo.setChanged();
                    }
                }
                for (int i = 0; i < this.cargoSlotCount && !stack.isEmpty(); i++) {
                    if (!SpatialRocketCargoHelper.isCellOccupied(this.cargo, i, this.cargoSlotCount)) {
                        int move = Math.min(stack.getCount(), maxStack);
                        this.cargo.setItem(i, stack.split(move));
                        this.cargo.setChanged();
                    }
                }
                if (stack.getCount() == copy.getCount()) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        if (this.readOnly && slot.container == this.cargo) {
            return false;
        }
        return super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.validCheck.test(player);
    }

    private final class SpatialRocketSlot extends Slot {
        private final int cellIndex;

        private SpatialRocketSlot(Container container, int slotIndex, int x, int y) {
            super(container, slotIndex, x, y);
            this.cellIndex = slotIndex;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !RocketCargoMenu.this.readOnly;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (RocketCargoMenu.this.readOnly) {
                return false;
            }
            int occupant = SpatialRocketCargoHelper.getAnchorSlotForCell(RocketCargoMenu.this.cargo, this.cellIndex, RocketCargoMenu.this.cargoSlotCount);
            return SpatialRocketCargoHelper.canPlaceAt(RocketCargoMenu.this.cargo, this.cellIndex, stack, occupant, RocketCargoMenu.this.cargoSlotCount);
        }
    }
}
