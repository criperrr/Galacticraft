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

package dev.galacticraft.mod.content.block.entity;

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleDerivedStats;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.VehicleCrateItem;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.AstroMinerRecord;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase;
import dev.galacticraft.mod.content.vehicle.mining.AstroMinerSimulationManager;
import dev.galacticraft.mod.screen.AstroMinerBaseMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;
import team.reborn.energy.api.base.SimpleEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Block entity for the {@code 2x2x2} Astro Miner Docking Base.
 * <p>
 * Stores 250,000 E for recharging linked Astro Miners, provides a 54-slot ore output buffer
 * exposed via Fabric Transfer API on all 8 multiblock faces, automatically flushes offline
 * {@link AsteroidMiningSavedData} deposits on chunk load, and exposes Deploy / Recall / Pause controls.
 */
public class AstroMinerBaseBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
    public static final int INVENTORY_SLOTS = 54;
    public static final long ENERGY_CAPACITY = 250_000L;
    public static final long ENERGY_IO_RATE = 4_000L;

    public static final int ACTION_DEPLOY_OR_RESUME = 0;
    public static final int ACTION_PAUSE = 1;
    public static final int ACTION_RECALL = 2;

    private final SimpleContainer inventory = new SimpleContainer(INVENTORY_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            AstroMinerBaseBlockEntity.this.setChanged();
        }
    };

    private final SimpleContainer batteryInventory = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            AstroMinerBaseBlockEntity.this.setChanged();
        }
    };

    private final SimpleEnergyStorage energyStorage = new SimpleEnergyStorage(ENERGY_CAPACITY, ENERGY_IO_RATE, ENERGY_IO_RATE) {
        @Override
        protected void onFinalCommit() {
            AstroMinerBaseBlockEntity.this.setChanged();
        }
    };

    private @Nullable UUID linkedMinerId;
    private boolean syncedHasLinkedMiner;
    private int syncedPhaseOrdinal;
    private int syncedAsteroidsCompleted;
    private int syncedBlocksMined;
    private int syncedMinerEnergyPct;
    private int syncedPendingDeposits;

    public static final int CONTAINER_DATA_COUNT = 10;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (int) (energyStorage.amount & 0xFFFFL);
                case 1 -> (int) ((energyStorage.amount >>> 16) & 0xFFFFL);
                case 2 -> (linkedMinerId != null || syncedHasLinkedMiner) ? 1 : 0;
                case 3 -> syncedPhaseOrdinal;
                case 4 -> syncedAsteroidsCompleted;
                case 5 -> syncedBlocksMined & 0xFFFF;
                case 6 -> (syncedBlocksMined >>> 16) & 0xFFFF;
                case 7 -> syncedMinerEnergyPct;
                case 8 -> syncedPendingDeposits & 0xFFFF;
                case 9 -> (syncedPendingDeposits >>> 16) & 0xFFFF;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> energyStorage.amount = (energyStorage.amount & ~0xFFFFL) | (value & 0xFFFFL);
                case 1 -> energyStorage.amount = (energyStorage.amount & 0xFFFFL) | ((value & 0xFFFFL) << 16);
                case 2 -> syncedHasLinkedMiner = value != 0;
                case 3 -> syncedPhaseOrdinal = value;
                case 4 -> syncedAsteroidsCompleted = value;
                case 5 -> syncedBlocksMined = (syncedBlocksMined & ~0xFFFF) | (value & 0xFFFF);
                case 6 -> syncedBlocksMined = (syncedBlocksMined & 0xFFFF) | ((value & 0xFFFF) << 16);
                case 7 -> syncedMinerEnergyPct = value;
                case 8 -> syncedPendingDeposits = (syncedPendingDeposits & ~0xFFFF) | (value & 0xFFFF);
                case 9 -> syncedPendingDeposits = (syncedPendingDeposits & 0xFFFF) | ((value & 0xFFFF) << 16);
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return CONTAINER_DATA_COUNT;
        }
    };

    public AstroMinerBaseBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.ASTRO_MINER_BASE, pos, state);
    }

    public @NotNull SimpleContainer getInventory() {
        return this.inventory;
    }

    public @NotNull SimpleContainer getBatteryInventory() {
        return this.batteryInventory;
    }

    public @NotNull InventoryStorage getItemStorage(@Nullable Direction side) {
        return InventoryStorage.of(this.inventory, side);
    }

    public @NotNull EnergyStorage getEnergyStorage(@Nullable Direction side) {
        return this.energyStorage;
    }

    public @NotNull ContainerData getContainerData() {
        return this.containerData;
    }

    public @Nullable UUID getLinkedMinerId() {
        return this.linkedMinerId;
    }

    public long getStoredEnergy() {
        return this.energyStorage.amount;
    }

    public void setStoredEnergy(long amount) {
        this.energyStorage.amount = Math.clamp(amount, 0L, ENERGY_CAPACITY);
        this.setChanged();
    }

    /**
     * Transfers up to {@code maxAmount} energy from this Docking Base's internal power buffer
     * to a docked Astro Miner. Returns the actual energy extracted.
     */
    public long extractEnergyForMiner(long maxAmount) {
        if (maxAmount <= 0L || this.energyStorage.amount <= 0L) {
            return 0L;
        }
        long extracted = Math.min(maxAmount, this.energyStorage.amount);
        this.energyStorage.amount -= extracted;
        this.setChanged();
        return extracted;
    }

    /**
     * Links an assembled {@code CHASSIS_ASTRO_MINER} {@link VehicleCrateItem} to this docking base.
     */
    public boolean tryLinkVehicleCrate(@NotNull ItemStack stack, @NotNull Player player) {
        if (!(stack.getItem() instanceof VehicleCrateItem)) {
            return false;
        }
        VehicleConfiguration config = stack.get(GCDataComponents.VEHICLE_CONFIGURATION);
        if (config == null || !VehicleRegistry.CHASSIS_ASTRO_MINER.equals(config.chassisId())) {
            return false;
        }
        VehicleDerivedStats stats = VehicleRegistry.computeStats(config);
        if (!stats.isDrivable() || !stats.hasAiCore()) {
            if (!this.level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.galacticraft.astro_miner_base.incomplete_miner").withStyle(ChatFormatting.RED),
                        true
                );
            }
            return true;
        }
        if (this.level instanceof ServerLevel serverLevel) {
            if (this.linkedMinerId != null) {
                player.displayClientMessage(
                        Component.translatable("message.galacticraft.astro_miner_base.already_linked").withStyle(ChatFormatting.YELLOW),
                        true
                );
                return true;
            }
            UUID minerId = UUID.randomUUID();
            this.linkedMinerId = minerId;
            AstroMinerSimulationManager.registerOrUpdateMiner(
                    serverLevel, minerId, this.worldPosition, config, SimPhase.DOCKED_IDLE
            );
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            this.setChanged();
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.astro_miner_base.linked_success").withStyle(ChatFormatting.GREEN),
                    true
            );
        }
        return true;
    }

    /**
     * Links an existing {@link VehicleConfiguration} directly (used by GameTests and commands).
     */
    public @NotNull UUID linkMinerConfiguration(@NotNull ServerLevel level, @NotNull VehicleConfiguration config, @NotNull SimPhase initialPhase) {
        UUID minerId = UUID.randomUUID();
        this.linkedMinerId = minerId;
        AstroMinerSimulationManager.registerOrUpdateMiner(level, minerId, this.worldPosition, config, initialPhase);
        this.setChanged();
        return minerId;
    }

    public void handleAction(@NotNull ServerPlayer player, int action) {
        if (!(this.level instanceof ServerLevel serverLevel) || this.linkedMinerId == null) {
            return;
        }
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(serverLevel);
        AstroMinerRecord record = data.getMiner(this.linkedMinerId);
        if (record == null) {
            this.linkedMinerId = null;
            this.setChanged();
            return;
        }

        switch (action) {
            case ACTION_DEPLOY_OR_RESUME -> {
                record.phase = SimPhase.TRANSIT_TO_ASTEROID;
                data.setDirty();
                if (!serverLevel.players().isEmpty() && !record.materialized) {
                    AstroMinerSimulationManager.materializeMiner(serverLevel, data, record);
                }
            }
            case ACTION_PAUSE -> {
                record.phase = SimPhase.PAUSED;
                data.setDirty();
                if (record.materialized) {
                    Entity e = serverLevel.getEntity(record.minerId);
                    if (e instanceof ModularVehicleEntity vehicle) {
                        vehicle.setMissionConfig(vehicle.getMissionConfig().withEnabled(false));
                    }
                }
            }
            case ACTION_RECALL -> {
                record.phase = SimPhase.RETURNING_TO_BASE;
                data.setDirty();
                if (record.materialized) {
                    Entity e = serverLevel.getEntity(record.minerId);
                    if (e instanceof ModularVehicleEntity vehicle) {
                        vehicle.setMissionConfig(vehicle.getMissionConfig().withEnabled(true));
                        vehicle.recallToBase();
                    }
                }
            }
            default -> {
            }
        }
    }

    public static void serverTick(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull AstroMinerBaseBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        // Fast per-tick battery slot discharge so inserted Galacticraft batteries smoothly charge the base
        if (!be.batteryInventory.getItem(0).isEmpty() && be.energyStorage.amount < ENERGY_CAPACITY) {
            SingleSlotStorage<ItemVariant> slot = InventoryStorage.of(be.batteryInventory, null).getSlot(0);
            EnergyStorage itemEnergy = ContainerItemContext.ofSingleSlot(slot).find(EnergyStorage.ITEM);
            if (itemEnergy != null) {
                EnergyStorageUtil.move(itemEnergy, be.energyStorage, ENERGY_IO_RATE, null);
            }
        }

        if (serverLevel.getGameTime() % 20L != 0L) {
            return;
        }
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(serverLevel);

        // 1. Flush any offline-mined pending ore deposits into our 54-slot inventory
        List<ItemStack> pending = data.drainPendingBaseDeposits(pos);
        if (!pending.isEmpty()) {
            List<ItemStack> leftovers = new ArrayList<>();
            for (ItemStack stack : pending) {
                ItemStack rem = be.insertIntoInventory(stack);
                if (!rem.isEmpty()) {
                    leftovers.add(rem);
                }
            }
            if (!leftovers.isEmpty()) {
                data.addPendingBaseDeposit(pos, leftovers);
            }
        }

        // 2. Refresh telemetry counters for open menus (also sync live entity energy when materialized)
        be.syncedPendingDeposits = data.getPendingDepositCount(pos);
        if (be.linkedMinerId != null) {
            AstroMinerRecord rec = data.getMiner(be.linkedMinerId);
            if (rec != null) {
                long liveEnergy = rec.energyStored;
                if (rec.materialized && serverLevel.getEntity(rec.minerId) instanceof ModularVehicleEntity liveVehicle) {
                    liveEnergy = liveVehicle.getStoredEnergy();
                    rec.energyStored = liveEnergy;
                }
                be.syncedPhaseOrdinal = rec.phase.ordinal();
                be.syncedAsteroidsCompleted = rec.asteroidsCompleted;
                be.syncedBlocksMined = (int) Math.min(Integer.MAX_VALUE, rec.totalBlocksMined);
                long cap = Math.max(1L, VehicleRegistry.computeStats(rec.configuration).energyCapacity());
                be.syncedMinerEnergyPct = (int) Math.clamp((liveEnergy * 100L) / cap, 0L, 100L);
            } else {
                be.syncedPhaseOrdinal = SimPhase.DOCKED_IDLE.ordinal();
            }
        }
    }

    public @NotNull ItemStack insertIntoInventory(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack.copy();
        for (int i = 0; i < INVENTORY_SLOTS && !remaining.isEmpty(); i++) {
            ItemStack slot = this.inventory.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, remaining)) {
                int space = slot.getMaxStackSize() - slot.getCount();
                if (space > 0) {
                    int move = Math.min(space, remaining.getCount());
                    slot.grow(move);
                    remaining.shrink(move);
                }
            }
        }
        for (int i = 0; i < INVENTORY_SLOTS && !remaining.isEmpty(); i++) {
            if (this.inventory.getItem(i).isEmpty()) {
                int move = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                this.inventory.setItem(i, remaining.split(move));
            }
        }
        this.inventory.setChanged();
        return remaining;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("Energy", this.energyStorage.amount);
        if (this.linkedMinerId != null) {
            tag.putUUID("LinkedMinerId", this.linkedMinerId);
        }
        ListTag items = new ListTag();
        for (int i = 0; i < INVENTORY_SLOTS; i++) {
            ItemStack stack = this.inventory.getItem(i);
            if (!stack.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putInt("Slot", i);
                items.add(stack.save(registries, itemTag));
            }
        }
        tag.put("Items", items);
        ItemStack battery = this.batteryInventory.getItem(0);
        if (!battery.isEmpty()) {
            tag.put("Battery", battery.save(registries));
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        this.energyStorage.amount = Math.clamp(tag.getLong("Energy"), 0L, ENERGY_CAPACITY);
        this.linkedMinerId = tag.hasUUID("LinkedMinerId") ? tag.getUUID("LinkedMinerId") : null;
        this.inventory.clearContent();
        ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag itemTag = items.getCompound(i);
            int slot = itemTag.getInt("Slot");
            if (slot >= 0 && slot < INVENTORY_SLOTS) {
                ItemStack.parse(registries, itemTag).ifPresent(stack -> this.inventory.setItem(slot, stack));
            }
        }
        this.batteryInventory.clearContent();
        if (tag.contains("Battery", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, tag.getCompound("Battery"))
                    .ifPresent(stack -> this.batteryInventory.setItem(0, stack));
        }
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.galacticraft.astro_miner_base");
    }

    @Override
    public @NotNull BlockPos getScreenOpeningData(@NotNull ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public @NotNull AbstractContainerMenu createMenu(int syncId, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new AstroMinerBaseMenu(syncId, playerInventory, this);
    }
}
