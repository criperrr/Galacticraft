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

package dev.galacticraft.mod.content.block.entity.machine;

import com.mojang.datafixers.util.Pair;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.screen.CargoUnloaderMenu;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings("UnstableApiUsage")
public class CargoUnloaderBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int BUFFER_START = 1;
    public static final int BUFFER_COUNT = 14;
    public static final int TRANSFER_INTERVAL_TICKS = 4;
    public static final long ENERGY_PER_TRANSFER = 30L;
    public static final long MAX_ITEMS_PER_TRANSFER = 16L;

    private static final StorageSpec SPEC = createSpec();

    private int transferCooldown = 0;
    private boolean padLinked = false;
    private boolean rocketPresent = false;
    private int rocketOccupiedSlots = 0;
    private int rocketTotalSlots = 0;

    public CargoUnloaderBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.CARGO_UNLOADER, pos, state, SPEC);
    }

    private static StorageSpec createSpec() {
        ItemResourceSlot.Spec[] slots = new ItemResourceSlot.Spec[1 + BUFFER_COUNT];
        slots[CHARGE_SLOT] = ItemResourceSlot.builder(TransferType.TRANSFER)
                .pos(8, 76)
                .capacity(1)
                .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY));
        for (int i = 0; i < BUFFER_COUNT; i++) {
            int col = i % 7;
            int row = i / 7;
            slots[BUFFER_START + i] = ItemResourceSlot.builder(TransferType.OUTPUT)
                    .pos(50 + col * 18, 100 + row * 18);
        }
        return StorageSpec.of(
                MachineItemStorage.spec(slots),
                MachineEnergyStorage.spec(
                        Galacticraft.CONFIG.machineEnergyStorageSize(),
                        ENERGY_PER_TRANSFER * 4L,
                        0
                )
        );
    }

    public boolean isPadLinked() {
        return this.padLinked;
    }

    public boolean isRocketPresent() {
        return this.rocketPresent;
    }

    public int getRocketOccupiedSlots() {
        return this.rocketOccupiedSlots;
    }

    public int getRocketTotalSlots() {
        return this.rocketTotalSlots;
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        PadLinkHelper.LinkedCargoTarget target = PadLinkHelper.findAdjacentTarget(level, pos);
        this.padLinked = target != null;
        this.rocketPresent = target != null && target.hasRocket();
        this.rocketOccupiedSlots = target != null ? target.getOccupiedSlotCount() : 0;
        this.rocketTotalSlots = target != null ? target.getTotalSlotCount() : 0;

        if (!this.energyStorage().canExtract(ENERGY_PER_TRANSFER)) {
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        if (target == null || !target.hasRocket()) {
            return GCMachineStatuses.NO_ROCKET;
        }

        Storage<ItemVariant> rocketStorage = target.getCargoStorage();
        if (rocketStorage == null) {
            return GCMachineStatuses.NO_ROCKET;
        }

        if (target.isCargoEmpty()) {
            return GCMachineStatuses.ROCKET_EMPTY;
        }

        if (this.transferCooldown > 0) {
            this.transferCooldown--;
            return GCMachineStatuses.UNLOADING_CARGO;
        }

        int cargoMult = target.padHost() != null ? Math.max(1, target.padHost().getCargoTransferMultiplier()) : 1;
        long remainingBudget = MAX_ITEMS_PER_TRANSFER * (long) cargoMult;
        boolean transferredAny = false;
        for (StorageView<ItemVariant> view : rocketStorage) {
            if (remainingBudget <= 0L) {
                break;
            }
            if (view.isResourceBlank() || view.getAmount() <= 0) {
                continue;
            }
            ItemVariant variant = view.getResource();
            long toMove = Math.min(view.getAmount(), remainingBudget);
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = this.insertIntoBuffer(variant, toMove, tx);
                if (inserted > 0) {
                    long extracted = view.extract(variant, inserted, tx);
                    if (extracted == inserted) {
                        tx.commit();
                        remainingBudget -= inserted;
                        transferredAny = true;
                        if (cargoMult <= 1) {
                            break;
                        }
                    }
                }
            }
        }
        if (transferredAny) {
            this.energyStorage().extract(ENERGY_PER_TRANSFER);
            this.transferCooldown = TRANSFER_INTERVAL_TICKS - 1;
        }

        this.rocketOccupiedSlots = target.getOccupiedSlotCount();
        this.rocketTotalSlots = target.getTotalSlotCount();

        if (transferredAny) {
            return GCMachineStatuses.UNLOADING_CARGO;
        }
        return GCMachineStatuses.INVENTORY_FULL;
    }

    @Override
    protected void tickDisabled(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        this.transferCooldown = 0;
    }

    private long insertIntoBuffer(ItemVariant variant, long maxAmount, Transaction tx) {
        long remaining = maxAmount;
        for (int i = BUFFER_START; i < BUFFER_START + BUFFER_COUNT && remaining > 0; i++) {
            ItemResourceSlot slot = this.itemStorage().slot(i);
            long inserted = slot.insert(variant.getItem(), variant.getComponents(), remaining, tx);
            remaining -= inserted;
        }
        return maxAmount - remaining;
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        return new CargoUnloaderMenu(syncId, (ServerPlayer) player, this);
    }
}
