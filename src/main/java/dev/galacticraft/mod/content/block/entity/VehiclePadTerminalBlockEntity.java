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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.wear.PartWear;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionHost;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeAnchorRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeBonuses;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import dev.galacticraft.mod.content.block.platform.VehiclePadSize;
import dev.galacticraft.mod.content.block.platform.VehiclePadTerminalBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.screen.VehiclePadTerminalMenu;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Master {@link BlockEntity} for the {@code Vehicle Service &amp; Charging Pad} ({@code 3x3} and
 * {@code 5x5}). Automatically detects parked {@link ModularVehicleEntity} craft (rovers, drones,
 * VTOL, fixed-wing aircraft, TEL crawlers, and in-world {@code SPACE_MINER} Astro Miners),
 * recharges TRE batteries, unloads cargo into the green lateral perimeter port buffer, and repairs
 * {@code partWear} all the way to {@code 100%}.
 *
 * <p>Supports 2 internal upgrade slots restricted to {@code POWER_LOGISTICS} and {@code MAINTENANCE}
 * with a hard {@code Mk II} tier cap ({@code 3x3 = Mk I}, {@code 5x5 = Mk II}). Exposes zero direct
 * pipe/cable inputs on the Terminal itself; all TRE and Cargo I/O enters through the color-coded
 * lateral perimeter ports.
 */
@SuppressWarnings("UnstableApiUsage")
public class VehiclePadTerminalBlockEntity extends BlockEntity
        implements PlatformCollisionHost, dev.galacticraft.mod.content.block.platform.PlatformLightingHost, ExtendedScreenHandlerFactory<BlockPos> {
    public static final int MAX_UPGRADE_SLOTS = 2;
    public static final int CARGO_BUFFER_SLOTS = 27;
    public static final long BASE_ENERGY_CAPACITY_GJ = 50_000L;
    public static final long BASE_ENERGY_TRANSFER_PER_TICK = 250L;
    public static final float BASE_REPAIR_INTEGRITY_PER_TICK = 0.10F; // 2.0% / second
    public static final long REPAIR_ENERGY_PER_INTEGRITY_PERCENT = 100L;
    public static final int BASE_CARGO_UNLOAD_BATCH = 4;

    private static final String TAG_PAD_NAME = "PadName";
    private static final String TAG_PAD_SIZE = "PadSize";
    private static final String TAG_FORMED = "Formed";
    private static final String TAG_PAD_CENTER_OFFSET = "PadCenterOffset";
    private static final String TAG_SAVED_BLOCKS = "SavedBlocks";
    private static final String TAG_ACTIVE_PROXIES = "ActiveProxies";
    private static final String TAG_ACTIVE_UPGRADE_PROXIES = "ActiveUpgradeProxies";
    private static final String TAG_UPGRADE_SLOTS = "UpgradeSlots";
    private static final String TAG_INSTALLED_UPGRADE_MASK = "InstalledUpgradeMask";
    private static final String TAG_ENERGY_BUFFER = "EnergyBuffer";
    private static final String TAG_CARGO_BUFFER = "CargoBuffer";
    private static final String TAG_VEHICLE_DOCKED = "VehicleDocked";
    private static final String TAG_VEHICLE_NAME = "VehicleName";
    private static final String TAG_VEHICLE_ENERGY = "VehicleEnergy";
    private static final String TAG_VEHICLE_ENERGY_CAP = "VehicleEnergyCap";
    private static final String TAG_VEHICLE_CARGO_ITEMS = "VehicleCargoItems";
    private static final String TAG_VEHICLE_MIN_INTEGRITY = "VehicleMinIntegrity";
    private static final String TAG_CHARGING_ACTIVE = "ChargingActive";
    private static final String TAG_REPAIRING_ACTIVE = "RepairingActive";
    private static final String TAG_UNLOADING_ACTIVE = "UnloadingActive";
    private static final String TAG_PAD_FREQUENCY = "PadFrequency";
    private static final String TAG_LIGHTING_ZONE_MASK = "LightingZoneMask";
    private static final String TAG_LIGHTING_AUTO_NIGHT = "LightingAutoNight";
    private static final String TAG_LIGHTING_AUTO_NIGHT_DARK = "LightingAutoNightDark";

    private String padName = "";
    private int padFrequency = 0;
    private VehiclePadSize padSize = VehiclePadSize.SIZE_3X3;
    private boolean formed = false;
    private boolean tearingDown = false;
    private BlockPos padCenterOffset = new BlockPos(0, 0, -2);
    private final Long2ObjectOpenHashMap<BlockState> savedBlocks = new Long2ObjectOpenHashMap<>();
    private final List<BlockPos> activeProxies = new ArrayList<>();
    private final List<BlockPos> activeUpgradeProxies = new ArrayList<>();
    private boolean proxyLightsSynced = false;
    private int lightingZoneMask = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK;
    private boolean lightingAutoNight = false;
    private boolean lightingAutoNightDark = true;
    private final List<PlatformUpgradeSlotState> upgradeSlots = new ArrayList<>(MAX_UPGRADE_SLOTS);
    private int installedUpgradeMask = 0;

    private long energyBufferGj = 0L;
    private final SimpleContainer cargoBuffer = new SimpleContainer(CARGO_BUFFER_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            VehiclePadTerminalBlockEntity.this.setChanged();
        }
    };
    private final Storage<ItemVariant> cargoBufferStorage = InventoryStorage.of(this.cargoBuffer, null);
    private final EnergyStorage energyBufferStorage = new PadEnergyBufferStorage();

    // Synced vehicle service telemetry (for HUD & 3D BER arm animation)
    private boolean vehicleDocked = false;
    private String dockedVehicleName = "";
    private long dockedVehicleEnergy = 0L;
    private long dockedVehicleEnergyCap = 0L;
    private int dockedVehicleCargoItems = 0;
    private float dockedVehicleMinIntegrity = PartWear.MAX_INTEGRITY;
    private boolean chargingActive = false;
    private boolean repairingActive = false;
    private boolean unloadingActive = false;
    private int unloadCooldownTicks = 0;
    private float repairAccumulator = 0.0F;

    private @Nullable AABB cachedScanBox = null;

    public VehiclePadTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.VEHICLE_PAD_TERMINAL, pos, state);
        Direction facing = state.hasProperty(VehiclePadTerminalBlock.FACING) ? state.getValue(VehiclePadTerminalBlock.FACING) : Direction.NORTH;
        this.padCenterOffset = computeDefaultCenterOffset(facing, this.padSize);
        this.ensureUpgradeSlotListSize();
    }

    private static BlockPos computeDefaultCenterOffset(Direction facing, VehiclePadSize size) {
        Direction back = facing.getOpposite();
        return BlockPos.ZERO.relative(back, size.halfSpan() + 1);
    }

    public @NotNull Direction getPadFacing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(VehiclePadTerminalBlock.FACING) ? state.getValue(VehiclePadTerminalBlock.FACING) : Direction.NORTH;
    }

    public @NotNull BlockPos getPadCenterPos() {
        return this.worldPosition.offset(this.padCenterOffset);
    }

    public @NotNull VehiclePadSize getPadSize() {
        return this.padSize;
    }

    public void setPadSize(@NotNull VehiclePadSize size) {
        if (this.formed) {
            return;
        }
        this.padSize = size;
        this.padCenterOffset = computeDefaultCenterOffset(this.getPadFacing(), size);
        this.cachedScanBox = null;
        this.setChanged();
        this.sync();
    }

    public @NotNull String getPadName() {
        return this.padName;
    }

    public void setPadName(@Nullable String name) {
        String clean = ModularPadHost.sanitizePadName(name);
        if (!clean.equals(this.padName)) {
            this.padName = clean;
            this.setChanged();
            this.sync();
        }
    }

    public boolean isPadFormed() {
        return this.formed;
    }

    public int getPadFrequency() {
        return this.padFrequency > 0 ? this.padFrequency : computeDefaultFrequency(this.worldPosition);
    }

    public int ensurePadFrequency() {
        if (this.padFrequency <= 0) {
            this.padFrequency = computeDefaultFrequency(this.worldPosition);
            this.setChanged();
            this.sync();
        }
        return this.padFrequency;
    }

    private static int computeDefaultFrequency(BlockPos pos) {
        return 1000 + Math.floorMod(pos.hashCode() * 31 + pos.getX() * 17 + pos.getZ() * 13, 9000);
    }

    /**
     * Built-in telemetry transponder tier for Aerospace DataPad OS Flight Ops.
     * Matches the pad's {@code Mk I} ({@code 3x3}) / {@code Mk II} ({@code 5x5}) ceiling.
     */
    public int getTelemetryTierForFlightOps() {
        if (!this.formed) {
            return 0;
        }
        return this.padSize == VehiclePadSize.SIZE_5X5 ? 2 : 1;
    }

    public @NotNull String getRuntimeModelKey() {
        return this.padSize.modelKey();
    }

    // --- Lateral Perimeter I/O Ports (ENERGY yellow + CARGO green on +Z edge opposite Terminal) ---

    public @NotNull List<PlatformBlueprint.IoPort> getIoPorts() {
        return computeIoPortsForSize(this.padSize);
    }

    public static @NotNull List<PlatformBlueprint.IoPort> computeIoPortsForSize(@NotNull VehiclePadSize size) {
        int half = size.halfSpan();
        return List.of(
                new PlatformBlueprint.IoPort(new BlockPos(-1, 0, half), Direction.SOUTH, PlatformIoPortType.ENERGY),
                new PlatformBlueprint.IoPort(new BlockPos(1, 0, half), Direction.SOUTH, PlatformIoPortType.CARGO)
        );
    }

    public @Nullable PlatformBlueprint.IoPort getIoPortAt(@NotNull BlockPos worldPos) {
        if (!this.formed) {
            return null;
        }
        BlockPos local = PlatformBlueprint.toLocalPos(this.getPadCenterPos(), this.getPadFacing(), worldPos);
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            if (port.localPos().equals(local)) {
                return port;
            }
        }
        return null;
    }

    public @Nullable BlockPos getWorldIoPortPos(@NotNull PlatformIoPortType portType) {
        if (!this.formed) {
            return null;
        }
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            if (port.portType() == portType) {
                return PlatformBlueprint.toWorldPos(this.getPadCenterPos(), this.getPadFacing(), port.localPos());
            }
        }
        return null;
    }

    public @Nullable Direction getWorldIoPortFacing(@NotNull PlatformIoPortType portType) {
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            if (port.portType() == portType) {
                return PlatformBlueprint.toWorldDirection(this.getPadFacing(), port.localOutwardFacing());
            }
        }
        return null;
    }

    // --- Buffer & Operational Scaling ---

    public long getEnergyBufferGj() {
        return this.energyBufferGj;
    }

    public long getEnergyCapacityGj() {
        PlatformUpgradeTier tier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.POWER_LOGISTICS);
        if (tier == null) {
            return BASE_ENERGY_CAPACITY_GJ;
        }
        return Math.max(BASE_ENERGY_CAPACITY_GJ, PlatformUpgradeBonuses.powerBufferCapacityGj(tier));
    }

    public long getEnergyTransferRatePerTick() {
        PlatformUpgradeTier tier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.POWER_LOGISTICS);
        if (tier == null) {
            return BASE_ENERGY_TRANSFER_PER_TICK;
        }
        return Math.max(BASE_ENERGY_TRANSFER_PER_TICK, PlatformUpgradeBonuses.powerTransferRatePerTick(tier));
    }

    public int getCargoUnloadBatchSize() {
        PlatformUpgradeTier tier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.POWER_LOGISTICS);
        return BASE_CARGO_UNLOAD_BATCH * PlatformUpgradeBonuses.cargoTransferMultiplier(tier);
    }

    public float getRepairIntegrityPerTick() {
        PlatformUpgradeTier tier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.MAINTENANCE);
        if (tier == null) {
            return BASE_REPAIR_INTEGRITY_PER_TICK;
        }
        return switch (tier) {
            case MK1 -> 0.20F; // 4.0% / second
            case MK2, MK3 -> 0.40F; // 8.0% / second
        };
    }

    public @NotNull SimpleContainer getCargoBuffer() {
        return this.cargoBuffer;
    }

    public int countCargoBufferItems() {
        int total = 0;
        for (int i = 0; i < this.cargoBuffer.getContainerSize(); i++) {
            total += this.cargoBuffer.getItem(i).getCount();
        }
        return total;
    }

    public boolean isVehicleDocked() {
        return this.vehicleDocked;
    }

    public @NotNull String getDockedVehicleName() {
        return this.dockedVehicleName;
    }

    public long getDockedVehicleEnergy() {
        return this.dockedVehicleEnergy;
    }

    public long getDockedVehicleEnergyCap() {
        return this.dockedVehicleEnergyCap;
    }

    public int getDockedVehicleCargoItems() {
        return this.dockedVehicleCargoItems;
    }

    public float getDockedVehicleMinIntegrity() {
        return this.dockedVehicleMinIntegrity;
    }

    public boolean isChargingActive() {
        return this.chargingActive;
    }

    public boolean isRepairingActive() {
        return this.repairingActive;
    }

    public boolean isUnloadingActive() {
        return this.unloadingActive;
    }

    // --- 2 Internal Upgrade Slots (POWER_LOGISTICS + MAINTENANCE, hard cap Mk II) ---

    public static boolean isUpgradeFamilyAllowed(@Nullable PlatformUpgradeFamily family) {
        return family == PlatformUpgradeFamily.POWER_LOGISTICS
                || family == PlatformUpgradeFamily.MAINTENANCE;
    }

    public static @NotNull PlatformUpgradeTier maxUpgradeTierForSize(@NotNull VehiclePadSize size) {
        return size.maxUpgradeTier();
    }

    public @NotNull PlatformUpgradeTier getMaxAllowedUpgradeTier() {
        return maxUpgradeTierForSize(this.padSize);
    }

    private void ensureUpgradeSlotListSize() {
        while (this.upgradeSlots.size() < MAX_UPGRADE_SLOTS) {
            this.upgradeSlots.add(new PlatformUpgradeSlotState());
        }
        while (this.upgradeSlots.size() > MAX_UPGRADE_SLOTS) {
            this.upgradeSlots.remove(this.upgradeSlots.size() - 1);
        }
    }

    public int getUpgradeSlotCount() {
        this.ensureUpgradeSlotListSize();
        return this.upgradeSlots.size();
    }

    public @Nullable PlatformUpgradeSlotState getUpgradeSlot(int slotIndex) {
        this.ensureUpgradeSlotListSize();
        if (slotIndex < 0 || slotIndex >= this.upgradeSlots.size()) {
            return null;
        }
        return this.upgradeSlots.get(slotIndex);
    }

    public int getInstalledUpgradeMask() {
        return this.installedUpgradeMask;
    }

    public @Nullable PlatformUpgradeTier getOperationalUpgradeTier(@NotNull PlatformUpgradeFamily family) {
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot.isOperational() && slot.family() == family) {
                return slot.tier();
            }
        }
        return null;
    }

    public boolean tryInstallUpgradeFromInventory(ServerPlayer player, int invSlot, int preferredSlot) {
        if (player == null || this.level == null || this.level.isClientSide) {
            return false;
        }
        if (invSlot < 0 || invSlot >= player.getInventory().getContainerSize()) {
            return false;
        }
        ItemStack stack = player.getInventory().getItem(invSlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof PlatformUpgradeItem)) {
            return false;
        }
        this.ensureUpgradeSlotListSize();
        int targetSlot = -1;
        if (preferredSlot >= 0 && preferredSlot < this.upgradeSlots.size() && this.upgradeSlots.get(preferredSlot).isEmpty()) {
            targetSlot = preferredSlot;
        } else {
            for (int i = 0; i < this.upgradeSlots.size(); i++) {
                if (this.upgradeSlots.get(i).isEmpty()) {
                    targetSlot = i;
                    break;
                }
            }
        }
        if (targetSlot < 0) {
            this.notifyOperator(player, "Ambos os slots internos do Pad de Veículos estão ocupados.", true);
            return false;
        }
        return this.tryInstallUpgrade(targetSlot, stack, player);
    }

    public boolean tryInstallUpgrade(int slotIndex, ItemStack stack, @Nullable ServerPlayer player) {
        if (this.level == null || this.level.isClientSide || stack.isEmpty() || !(stack.getItem() instanceof PlatformUpgradeItem upgradeItem)) {
            return false;
        }
        if (!this.formed) {
            this.notifyOperator(player, "Forme o Pad de Veículos antes de instalar upgrades.", true);
            return false;
        }
        this.ensureUpgradeSlotListSize();
        if (slotIndex < 0 || slotIndex >= this.upgradeSlots.size()) {
            return false;
        }
        PlatformUpgradeSlotState slot = this.upgradeSlots.get(slotIndex);
        if (!slot.isEmpty()) {
            this.notifyOperator(player, "Slot #" + (slotIndex + 1) + " já está ocupado.", true);
            return false;
        }
        PlatformUpgradeFamily family = upgradeItem.getFamily();
        PlatformUpgradeTier tier = upgradeItem.getTier();
        if (!isUpgradeFamilyAllowed(family)) {
            this.notifyOperator(player, "Pad de Veículos aceita apenas Energia/Logística ou Manutenção.", true);
            return false;
        }
        PlatformUpgradeTier maxTier = this.getMaxAllowedUpgradeTier();
        if (tier.level() > maxTier.level()) {
            this.notifyOperator(
                    player,
                    "Pad de Veículos " + this.padSize.getSerializedName() + " suporta no máximo " + maxTier.displayLabel() + " (teto rígido Mk II).",
                    true
            );
            return false;
        }
        for (PlatformUpgradeSlotState existing : this.upgradeSlots) {
            if (!existing.isEmpty() && existing.family() == family) {
                this.notifyOperator(player, "Este Pad de Veículos já possui um módulo desta família (limite: 1/família).", true);
                return false;
            }
        }

        boolean creative = player != null && player.isCreative();
        GCModDifficulty difficulty = this.level instanceof ServerLevel sl
                ? DifficultyProfileSavedData.get(sl).getDifficulty()
                : GCModDifficulty.NORMAL;
        int buildTicks = tier.scaledConstructionTicks(difficulty, creative);

        if (!creative) {
            stack.shrink(1);
        }
        slot.beginInstall(family, tier, buildTicks);
        this.recomputeInstalledUpgradeMask();
        this.syncUpgradeCollisionProxies();

        if (buildTicks <= 0) {
            this.level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.85F, 1.15F);
            this.notifyOperator(player, "Upgrade " + family.getSerializedName() + " " + tier.displayLabel() + " instalado.", false);
        } else {
            this.level.playSound(null, this.worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.9F, 1.0F);
            this.notifyOperator(player, "Obra iniciada: " + family.getSerializedName() + " " + tier.displayLabel() + " (" + (buildTicks / 20) + "s).", false);
        }
        this.setChanged();
        this.sync();
        return true;
    }

    public boolean tryRemoveOrCancelUpgrade(int slotIndex, @Nullable ServerPlayer player) {
        if (this.level == null || this.level.isClientSide) {
            return false;
        }
        this.ensureUpgradeSlotListSize();
        if (slotIndex < 0 || slotIndex >= this.upgradeSlots.size()) {
            return false;
        }
        PlatformUpgradeSlotState slot = this.upgradeSlots.get(slotIndex);
        if (slot.isEmpty()) {
            return false;
        }
        PlatformUpgradeFamily family = slot.family();
        PlatformUpgradeTier tier = slot.tier();

        if (slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING) {
            slot.clear();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.giveOrDropUpgradeItem(family, tier, player);
            this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 0.9F);
            this.notifyOperator(player, "Instalação cancelada; módulo devolvido.", false);
            this.setChanged();
            this.sync();
            return true;
        }
        if (slot.workState() == PlatformUpgradeSlotState.WorkState.REMOVING) {
            slot.restoreInstalled();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.level.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
            this.notifyOperator(player, "Desmontagem cancelada; módulo mantido ativo.", false);
            this.setChanged();
            this.sync();
            return true;
        }

        boolean creative = player != null && player.isCreative();
        GCModDifficulty difficulty = this.level instanceof ServerLevel sl
                ? DifficultyProfileSavedData.get(sl).getDifficulty()
                : GCModDifficulty.NORMAL;
        int removeTicks = tier.scaledConstructionTicks(difficulty, creative);
        if (removeTicks <= 0) {
            slot.clear();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.clampEnergyBufferToCapacity();
            this.giveOrDropUpgradeItem(family, tier, player);
            this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
            this.notifyOperator(player, "Módulo removido.", false);
            this.setChanged();
            this.sync();
            return true;
        }

        slot.beginRemove(removeTicks);
        this.recomputeInstalledUpgradeMask();
        this.syncUpgradeCollisionProxies();
        this.clampEnergyBufferToCapacity();
        this.level.playSound(null, this.worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.9F, 0.9F);
        this.notifyOperator(player, "Desmontagem iniciada (" + (removeTicks / 20) + "s · clique novamente para cancelar).", false);
        this.setChanged();
        this.sync();
        return true;
    }

    private void tickUpgradeConstruction(@NotNull ServerLevel serverLevel) {
        if (this.upgradeSlots.isEmpty()) {
            return;
        }
        boolean changed = false;
        boolean periodicSync = (serverLevel.getGameTime() % 5L) == 0L;
        boolean anyWorkActive = false;

        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (!slot.isWorkInProgress()) {
                continue;
            }
            anyWorkActive = true;
            if ((serverLevel.getGameTime() % 10L) == 0L) {
                BlockPos center = this.getPadCenterPos();
                serverLevel.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        center.getX() + 0.5,
                        center.getY() + 0.8,
                        center.getZ() + 0.5,
                        4,
                        0.4,
                        0.2,
                        0.4,
                        0.03
                );
            }
            if (slot.tickWork()) {
                PlatformUpgradeFamily family = slot.family();
                PlatformUpgradeTier tier = slot.tier();
                if (slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING && family != null && tier != null) {
                    slot.setInstalled(family, tier);
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.15F);
                } else if (slot.workState() == PlatformUpgradeSlotState.WorkState.REMOVING) {
                    slot.clear();
                    if (family != null && tier != null) {
                        this.giveOrDropUpgradeItem(family, tier, null);
                    }
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 0.95F);
                }
                this.recomputeInstalledUpgradeMask();
                this.syncUpgradeCollisionProxies();
                this.clampEnergyBufferToCapacity();
                changed = true;
            }
        }
        if (changed || (anyWorkActive && periodicSync)) {
            this.setChanged();
            this.sync();
        }
    }

    private void recomputeInstalledUpgradeMask() {
        int mask = 0;
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot.isOperational() && slot.family() != null) {
                mask |= slot.family().bitMask();
            }
        }
        this.installedUpgradeMask = mask;
    }

    private void clampEnergyBufferToCapacity() {
        long cap = this.getEnergyCapacityGj();
        if (this.energyBufferGj > cap) {
            this.energyBufferGj = cap;
        }
    }

    private void giveOrDropUpgradeItem(@Nullable PlatformUpgradeFamily family, @Nullable PlatformUpgradeTier tier, @Nullable ServerPlayer player) {
        if (family == null || tier == null || this.level == null) {
            return;
        }
        ItemStack refund = new ItemStack(GCItems.getPlatformUpgradeItem(family, tier));
        if (player != null && player.isAlive() && !player.isCreative()) {
            if (!player.getInventory().add(refund)) {
                player.drop(refund, false);
            }
        } else if (player == null) {
            Containers.dropItemStack(
                    this.level,
                    this.worldPosition.getX() + 0.5,
                    this.worldPosition.getY() + 1.0,
                    this.worldPosition.getZ() + 0.5,
                    refund
            );
        }
    }

    private void dropAllUpgrades(@NotNull ServerLevel serverLevel) {
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (!slot.isEmpty() && slot.family() != null && slot.tier() != null) {
                ItemStack refund = new ItemStack(GCItems.getPlatformUpgradeItem(slot.family(), slot.tier()));
                Containers.dropItemStack(
                        serverLevel,
                        this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 1.0,
                        this.worldPosition.getZ() + 0.5,
                        refund
                );
            }
            slot.clear();
        }
        this.installedUpgradeMask = 0;
    }

    private void notifyOperator(@Nullable ServerPlayer player, String msg, boolean error) {
        if (player != null) {
            player.displayClientMessage(
                    Component.literal("[VEÍCULOS] " + msg).withStyle(error ? ChatFormatting.RED : ChatFormatting.AQUA),
                    true
            );
        }
    }

    // --- Multiblock Formation & Disassembly ---

    public boolean formVehiclePad(@Nullable Player actor, boolean creativeAutoBuild) {
        if (!(this.level instanceof ServerLevel serverLevel) || this.formed) {
            return false;
        }

        BlockPos padCenter = this.worldPosition.offset(computeDefaultCenterOffset(this.getPadFacing(), this.padSize)).immutable();
        int half = this.padSize.halfSpan();
        int needed = this.padSize.deckWidth() * this.padSize.deckWidth();

        List<BlockPos> deckTiles = new ArrayList<>(needed);
        List<BlockPos> missing = new ArrayList<>();
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                BlockPos p = padCenter.offset(dx, 0, dz).immutable();
                BlockState cur = serverLevel.getBlockState(p);
                if (cur.getBlock() instanceof ReinforcedLaunchPadBlock) {
                    BlockPos existingMaster = MultiblockLinkManager.getMasterPos(serverLevel, p);
                    if (existingMaster != null && !existingMaster.equals(this.worldPosition)) {
                        if (actor instanceof ServerPlayer sp) {
                            this.notifyOperator(sp, "Área sobrepõe outra plataforma ativa!", true);
                        }
                        return false;
                    }
                    deckTiles.add(p);
                } else if (cur.isAir() || cur.canBeReplaced()) {
                    missing.add(p);
                } else {
                    if (actor instanceof ServerPlayer sp) {
                        this.notifyOperator(sp, "Área obstruída em " + p.toShortString(), true);
                    }
                    return false;
                }
            }
        }

        if (!missing.isEmpty()) {
            if (!creativeAutoBuild) {
                if (actor instanceof ServerPlayer sp) {
                    int available = countItemInInventory(sp, GCBlocks.REINFORCED_LAUNCH_PAD.asItem());
                    if (available < missing.size()) {
                        this.notifyOperator(sp, "Coloque " + needed + " Plataforma(s) Reforçada(s) ou tenha " + missing.size() + " no inventário!", true);
                        return false;
                    }
                    consumeItemFromInventory(sp, GCBlocks.REINFORCED_LAUNCH_PAD.asItem(), missing.size());
                } else {
                    return false;
                }
            }
            BlockState basePad = GCBlocks.REINFORCED_LAUNCH_PAD.defaultBlockState();
            for (BlockPos p : missing) {
                serverLevel.setBlock(p, basePad, Block.UPDATE_ALL);
                deckTiles.add(p);
            }
        }

        this.padCenterOffset = padCenter.subtract(this.worldPosition).immutable();
        this.savedBlocks.clear();
        this.activeProxies.clear();

        List<PlatformBlueprint.IoPort> ioPorts = this.getIoPorts();
        LongOpenHashSet reservedOutwardCells = new LongOpenHashSet(ioPorts.size());
        for (PlatformBlueprint.IoPort port : ioPorts) {
            BlockPos outwardWorld = PlatformBlueprint.toWorldPos(padCenter, this.getPadFacing(), port.localPos().relative(port.localOutwardFacing()));
            reservedOutwardCells.add(outwardWorld.asLong());
        }

        Map<BlockPos, BoundsShape> proxyPlan = new LinkedHashMap<>();
        for (BlockPos tilePos : deckTiles) {
            BlockState orig = serverLevel.getBlockState(tilePos);
            if (orig.getBlock() instanceof ReinforcedLaunchPadBlock && orig.hasProperty(ReinforcedLaunchPadBlock.LANDING_PAD)) {
                orig = orig.setValue(ReinforcedLaunchPadBlock.LANDING_PAD, false);
            }
            this.savedBlocks.put(tilePos.asLong(), orig);
            proxyPlan.put(tilePos.immutable(), BoundsShape.FLOOR_4PX);
        }

        List<PlatformCollisionRegistry.CollisionVoxel> voxels = PlatformCollisionRegistry.getByModelKey(this.padSize.modelKey(), ioPorts);
        BlockPos terminalUpper = this.worldPosition.above();
        for (PlatformCollisionRegistry.CollisionVoxel voxel : voxels) {
            BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, this.getPadFacing(), voxel.localPos()).immutable();
            if (worldPos.equals(this.worldPosition) || worldPos.equals(terminalUpper) || reservedOutwardCells.contains(worldPos.asLong())) {
                continue;
            }
            if (proxyPlan.containsKey(worldPos)) {
                proxyPlan.put(worldPos, voxel.shape());
                continue;
            }
            BlockState existing = serverLevel.getBlockState(worldPos);
            if (existing.isAir() || existing.canBeReplaced()) {
                proxyPlan.put(worldPos, voxel.shape());
            }
        }

        this.tearingDown = true;
        try {
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            String modelKey = this.padSize.modelKey();
            Direction padFacing = this.getPadFacing();
            for (Map.Entry<BlockPos, BoundsShape> entry : proxyPlan.entrySet()) {
                BlockPos proxyPos = entry.getKey();
                int lightLvl = PlatformCollisionRegistry.getLightLevelByModelKey(
                        modelKey,
                        ioPorts,
                        PlatformBlueprint.toLocalPos(padCenter, padFacing, proxyPos)
                );
                serverLevel.setBlock(
                        proxyPos,
                        dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(
                                proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, entry.getValue()),
                                lightLvl
                        ),
                        Block.UPDATE_ALL
                );
                this.activeProxies.add(proxyPos);
            }
        } finally {
            this.tearingDown = false;
        }

        MultiblockLinkManager.linkAll(serverLevel, this.activeProxies, this.worldPosition);
        this.formed = true;
        this.proxyLightsSynced = true;
        this.cachedScanBox = null;
        this.updateActiveBlockState(true);
        serverLevel.playSound(null, padCenter, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.25F);
        serverLevel.playSound(null, padCenter, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.65F, 1.35F);
        this.setChanged();
        this.sync();
        return true;
    }

    public boolean disassembleVehiclePad() {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed) {
            return false;
        }
        this.teardownFormedMultiblock(serverLevel, null, false, false);
        return true;
    }

    public void onTerminalBroken() {
        if (this.level instanceof ServerLevel serverLevel) {
            if (this.formed || !this.activeProxies.isEmpty() || !this.activeUpgradeProxies.isEmpty()) {
                this.teardownFormedMultiblock(serverLevel, null, false, true);
            } else {
                this.dropAllUpgrades(serverLevel);
            }
            if (!this.cargoBuffer.isEmpty()) {
                Containers.dropContents(serverLevel, this.worldPosition.above(), this.cargoBuffer);
                this.cargoBuffer.clearContent();
            }
        }
        this.formed = false;
        this.clearDockedTelemetry();
    }

    private void teardownFormedMultiblock(
            @NotNull ServerLevel serverLevel,
            @Nullable BlockPos brokenProxyPos,
            boolean dropBrokenBlock,
            boolean dropUpgrades
    ) {
        if (this.tearingDown) {
            return;
        }
        this.tearingDown = true;
        try {
            if (!this.activeProxies.isEmpty()) {
                MultiblockLinkManager.unlinkAll(serverLevel, this.activeProxies);
            }
            if (!this.activeUpgradeProxies.isEmpty()) {
                MultiblockLinkManager.unlinkAll(serverLevel, this.activeUpgradeProxies);
                for (BlockPos upgPos : this.activeUpgradeProxies) {
                    if (serverLevel.isLoaded(upgPos) && serverLevel.getBlockState(upgPos).is(GCBlocks.PLATFORM_PROXY)) {
                        serverLevel.setBlock(upgPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
            List<BlockPos> restoredTiles = new ArrayList<>();
            for (BlockPos proxyPos : this.activeProxies) {
                if (!serverLevel.isLoaded(proxyPos)) {
                    continue;
                }
                BlockState saved = this.savedBlocks.get(proxyPos.asLong());
                if (brokenProxyPos != null && proxyPos.equals(brokenProxyPos)) {
                    if (dropBrokenBlock && saved != null && !saved.isAir()) {
                        Block.dropResources(saved, serverLevel, proxyPos);
                    }
                    if (serverLevel.getBlockState(proxyPos).is(GCBlocks.PLATFORM_PROXY)) {
                        serverLevel.setBlock(proxyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    continue;
                }
                if (saved != null && !saved.isAir()) {
                    BlockState clean = saved.getBlock() instanceof ReinforcedLaunchPadBlock && saved.hasProperty(ReinforcedLaunchPadBlock.LANDING_PAD)
                            ? saved.setValue(ReinforcedLaunchPadBlock.LANDING_PAD, false)
                            : saved;
                    serverLevel.setBlock(proxyPos, clean, Block.UPDATE_ALL);
                    restoredTiles.add(proxyPos);
                } else if (serverLevel.getBlockState(proxyPos).is(GCBlocks.PLATFORM_PROXY)) {
                    serverLevel.setBlock(proxyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            for (BlockPos p : restoredTiles) {
                if (serverLevel.isLoaded(p)) {
                    BlockState st = serverLevel.getBlockState(p);
                    if (st.getBlock() instanceof ReinforcedLaunchPadBlock) {
                        BlockState updated = st.updateShape(Direction.NORTH, serverLevel.getBlockState(p.north()), serverLevel, p, p.north());
                        serverLevel.setBlock(p, updated, Block.UPDATE_ALL);
                    }
                }
            }
            this.activeProxies.clear();
            this.activeUpgradeProxies.clear();
            this.savedBlocks.clear();
            this.proxyLightsSynced = false;
            this.formed = false;
            this.cachedScanBox = null;
            this.clearDockedTelemetry();
            if (dropUpgrades) {
                this.dropAllUpgrades(serverLevel);
            }
            this.updateActiveBlockState(false);
            this.setChanged();
            this.sync();
        } finally {
            this.tearingDown = false;
        }
    }

    private void updateActiveBlockState(boolean active) {
        if (this.level != null && !this.level.isClientSide) {
            BlockState cur = this.getBlockState();
            if (cur.hasProperty(VehiclePadTerminalBlock.ACTIVE) && cur.getValue(VehiclePadTerminalBlock.ACTIVE) != active) {
                this.level.setBlock(this.worldPosition, cur.setValue(VehiclePadTerminalBlock.ACTIVE, active), Block.UPDATE_ALL);
            }
        }
    }

    private static int countItemInInventory(Player player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static void consumeItemFromInventory(Player player, net.minecraft.world.item.Item item, int count) {
        int remaining = count;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                int take = Math.min(remaining, st.getCount());
                st.shrink(take);
                remaining -= take;
            }
        }
    }

    // --- Automated Vehicle Servicing Tick ---

    public static void serverTick(Level level, BlockPos pos, BlockState state, VehiclePadTerminalBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        be.tickUpgradeConstruction(serverLevel);
        if (!be.formed) {
            if (be.vehicleDocked || be.chargingActive || be.repairingActive || be.unloadingActive) {
                be.clearDockedTelemetry();
                be.sync();
            }
            return;
        }
        if (!be.proxyLightsSynced) {
            be.syncPlatformProxyLights();
        }
        if (be.lightingAutoNight && ((serverLevel.getGameTime() + pos.asLong()) % 20L) == 0L) {
            boolean darkNow = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.evaluateDarkForAutoNight(serverLevel);
            if (darkNow != be.lightingAutoNightDark) {
                be.lightingAutoNightDark = darkNow;
                be.syncPlatformProxyLights();
                be.setChanged();
                be.sync();
            }
        }
        be.tickVehicleServicing(serverLevel);
    }

    private AABB getScanBox() {
        if (this.cachedScanBox == null) {
            BlockPos center = this.getPadCenterPos();
            double radius = this.padSize.halfSpan() + 0.85;
            this.cachedScanBox = new AABB(
                    center.getX() + 0.5 - radius, center.getY() - 0.25, center.getZ() + 0.5 - radius,
                    center.getX() + 0.5 + radius, center.getY() + 3.75, center.getZ() + 0.5 + radius
            );
        }
        return this.cachedScanBox;
    }

    private @Nullable ModularVehicleEntity findParkedVehicle(@NotNull ServerLevel serverLevel) {
        AABB scan = this.getScanBox();
        List<ModularVehicleEntity> vehicles = serverLevel.getEntitiesOfClass(
                ModularVehicleEntity.class,
                scan,
                v -> v.isAlive() && !v.isRemoved()
        );
        if (vehicles.isEmpty()) {
            return null;
        }
        BlockPos center = this.getPadCenterPos();
        double cx = center.getX() + 0.5;
        double cz = center.getZ() + 0.5;
        double maxOffset = this.padSize.halfSpan() + 0.85;

        ModularVehicleEntity best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (ModularVehicleEntity v : vehicles) {
            double dx = Math.abs(v.getX() - cx);
            double dz = Math.abs(v.getZ() - cz);
            if (dx > maxOffset || dz > maxOffset) {
                continue;
            }
            boolean stationary = v.isParkingBrakeOn()
                    || v.getDeltaMovement().horizontalDistanceSqr() < 0.09
                    || v.isSpaceMiner();
            if (!stationary) {
                continue;
            }
            double distSq = (v.getX() - cx) * (v.getX() - cx) + (v.getZ() - cz) * (v.getZ() - cz);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = v;
            }
        }
        return best;
    }

    private void tickVehicleServicing(@NotNull ServerLevel serverLevel) {
        ModularVehicleEntity vehicle = this.findParkedVehicle(serverLevel);
        if (vehicle == null) {
            if (this.vehicleDocked || this.chargingActive || this.repairingActive || this.unloadingActive) {
                this.clearDockedTelemetry();
                this.setChanged();
                this.sync();
            }
            return;
        }

        boolean prevDocked = this.vehicleDocked;
        boolean prevCharging = this.chargingActive;
        boolean prevRepairing = this.repairingActive;
        boolean prevUnloading = this.unloadingActive;

        boolean didCharge = false;
        boolean didRepair = false;
        boolean didUnload = false;

        // 1. Automated partWear Repair up to 100% (PartWear.MAX_INTEGRITY)
        // VehicleConfiguration#withPartWear rounds to integer percentages, so fractional per-tick
        // progress is accumulated until >= 1% before mutating configuration and deducting TRE.
        VehicleConfiguration config = vehicle.getConfiguration();
        String worstHp = null;
        float worstIntegrity = PartWear.MAX_INTEGRITY;
        for (Map.Entry<String, Float> entry : config.partWear().entrySet()) {
            float val = entry.getValue();
            if (val < worstIntegrity) {
                worstIntegrity = val;
                worstHp = entry.getKey();
            }
        }
        if (worstHp != null && worstIntegrity < PartWear.MAX_INTEGRITY && this.energyBufferGj >= REPAIR_ENERGY_PER_INTEGRITY_PERCENT) {
            didRepair = true;
            this.repairAccumulator += this.getRepairIntegrityPerTick();
            if (this.repairAccumulator >= 1.0F) {
                int wholeSteps = (int) Math.floor(this.repairAccumulator);
                int neededSteps = Math.max(1, (int) Math.ceil(PartWear.MAX_INTEGRITY - worstIntegrity));
                int maxAffordable = (int) Math.min(Integer.MAX_VALUE, this.energyBufferGj / REPAIR_ENERGY_PER_INTEGRITY_PERCENT);
                int applySteps = Math.min(wholeSteps, Math.min(neededSteps, maxAffordable));
                if (applySteps > 0) {
                    long repairCost = (long) applySteps * REPAIR_ENERGY_PER_INTEGRITY_PERCENT;
                    this.energyBufferGj -= repairCost;
                    this.repairAccumulator -= (float) applySteps;
                    float nextIntegrity = Math.min(PartWear.MAX_INTEGRITY, worstIntegrity + (float) applySteps);
                    VehicleConfiguration repaired = config.withPartWear(worstHp, nextIntegrity);
                    vehicle.setConfiguration(repaired);
                    config = repaired;
                }
            }
        } else {
            this.repairAccumulator = 0.0F;
        }

        // 2. TRE Battery Recharge (runs after repair so low-trickle pads never starve the welder)
        long energyCap = vehicle.getDerivedStats().energyCapacity();
        long storedEnergy = vehicle.getStoredEnergy();
        long deficit = Math.max(0L, energyCap - storedEnergy);
        long reserveForRepair = (worstHp != null && worstIntegrity < PartWear.MAX_INTEGRITY)
                ? (long) Math.ceil(PartWear.MAX_INTEGRITY - worstIntegrity) * REPAIR_ENERGY_PER_INTEGRITY_PERCENT
                : 0L;
        long availableForCharge = Math.max(0L, this.energyBufferGj - reserveForRepair);
        if (deficit > 0L && availableForCharge > 0L) {
            long xfer = Math.min(deficit, Math.min(availableForCharge, this.getEnergyTransferRatePerTick()));
            if (xfer > 0L) {
                this.energyBufferGj -= xfer;
                vehicle.setStoredEnergyServer(storedEnergy + xfer);
                storedEnergy = vehicle.getStoredEnergy();
                didCharge = true;
            }
        }

        // 3. Cargo Unloading into lateral green CARGO port buffer (every 5 ticks)
        if (vehicle.hasAnyCargo()) {
            if (this.unloadCooldownTicks <= 0) {
                int moved = vehicle.transferCargoBatchTo(this::insertIntoCargoBuffer, this.getCargoUnloadBatchSize());
                if (moved > 0) {
                    didUnload = true;
                }
                this.unloadCooldownTicks = 4;
            } else {
                this.unloadCooldownTicks--;
                didUnload = prevUnloading;
            }
        } else {
            this.unloadCooldownTicks = 0;
        }

        // Recompute lowest part integrity after repair
        float minIntegrity = PartWear.MAX_INTEGRITY;
        for (float val : config.partWear().values()) {
            if (val < minIntegrity) {
                minIntegrity = val;
            }
        }

        // Count remaining vehicle cargo items
        int vehicleCargoCount = 0;
        SimpleContainer vCargo = vehicle.getCargoInventory();
        for (int i = 0; i < vCargo.getContainerSize(); i++) {
            vehicleCargoCount += vCargo.getItem(i).getCount();
        }

        // Emit subtle VFX while actively charging or repairing
        if ((serverLevel.getGameTime() % 8L) == 0L) {
            if (didCharge) {
                serverLevel.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        vehicle.getX(), vehicle.getY() + 0.8, vehicle.getZ(),
                        3, 0.35, 0.2, 0.35, 0.02
                );
            }
            if (didRepair) {
                serverLevel.sendParticles(
                        ParticleTypes.FLAME,
                        vehicle.getX(), vehicle.getY() + 0.65, vehicle.getZ(),
                        2, 0.35, 0.25, 0.35, 0.01
                );
                serverLevel.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        vehicle.getX(), vehicle.getY() + 0.65, vehicle.getZ(),
                        3, 0.3, 0.2, 0.3, 0.03
                );
            }
        }

        this.vehicleDocked = true;
        this.dockedVehicleName = vehicle.getDisplayName().getString();
        this.dockedVehicleEnergy = storedEnergy;
        this.dockedVehicleEnergyCap = energyCap;
        this.dockedVehicleCargoItems = vehicleCargoCount;
        this.dockedVehicleMinIntegrity = minIntegrity;
        this.chargingActive = didCharge;
        this.repairingActive = didRepair;
        this.unloadingActive = didUnload;

        boolean stateTransition = !prevDocked
                || prevCharging != didCharge
                || prevRepairing != didRepair
                || prevUnloading != didUnload;
        if (didCharge || didRepair || didUnload) {
            this.setChanged();
        }
        if (stateTransition || (serverLevel.getGameTime() % 10L) == 0L) {
            this.sync();
        }
    }

    private ItemStack insertIntoCargoBuffer(ItemStack incoming) {
        if (incoming.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = incoming.copy();
        // First stack into matching partial slots
        for (int i = 0; i < this.cargoBuffer.getContainerSize() && !remaining.isEmpty(); i++) {
            ItemStack existing = this.cargoBuffer.getItem(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                int max = Math.min(this.cargoBuffer.getMaxStackSize(), existing.getMaxStackSize());
                int space = max - existing.getCount();
                if (space > 0) {
                    int move = Math.min(space, remaining.getCount());
                    existing.grow(move);
                    remaining.shrink(move);
                    this.cargoBuffer.setChanged();
                }
            }
        }
        // Then fill empty slots
        for (int i = 0; i < this.cargoBuffer.getContainerSize() && !remaining.isEmpty(); i++) {
            if (this.cargoBuffer.getItem(i).isEmpty()) {
                int max = Math.min(this.cargoBuffer.getMaxStackSize(), remaining.getMaxStackSize());
                int move = Math.min(max, remaining.getCount());
                this.cargoBuffer.setItem(i, remaining.split(move));
            }
        }
        return remaining;
    }

    private void clearDockedTelemetry() {
        this.vehicleDocked = false;
        this.dockedVehicleName = "";
        this.dockedVehicleEnergy = 0L;
        this.dockedVehicleEnergyCap = 0L;
        this.dockedVehicleCargoItems = 0;
        this.dockedVehicleMinIntegrity = PartWear.MAX_INTEGRITY;
        this.chargingActive = false;
        this.repairingActive = false;
        this.unloadingActive = false;
    }

    // --- PlatformCollisionHost / MultiVoxelMaster ---

    @Override
    public BlockPos getMasterPos() {
        return this.worldPosition;
    }

    @Override
    public void onProxyBroken(Level level, BlockPos proxyPos, @Nullable Player player, boolean dropItems) {
        if (level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            this.teardownFormedMultiblock(serverLevel, proxyPos, dropItems, false);
        }
    }

    @Override
    public InteractionResult onProxyUse(Level level, BlockPos proxyPos, Player player, BlockHitResult hit) {
        if (!this.formed || this.tearingDown) {
            return InteractionResult.PASS;
        }
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        String modelKey = this.padSize.modelKey();
        List<PlatformBlueprint.IoPort> ioPorts = this.getIoPorts();
        dev.galacticraft.mod.content.block.platform.PlatformLightingZone switchZone = PlatformCollisionRegistry.resolveLightSwitch(
                modelKey,
                ioPorts,
                facing,
                padCenter,
                proxyPos,
                0
        );
        if (switchZone != null) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            this.toggleLightingZone(switchZone, player);
            return InteractionResult.CONSUME;
        }
        if (PlatformCollisionRegistry.isLightingPanel(modelKey, ioPorts, facing, padCenter, proxyPos)) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) {
                boolean anyOn = (this.lightingZoneMask & this.getAvailableLightingZoneMask()) != 0;
                this.setLightingAll(!anyOn, player);
            } else if (player instanceof ServerPlayer serverPlayer) {
                this.refreshAutoNightDarkState();
                dev.galacticraft.mod.content.block.platform.PlatformLightingHost.openBreakerPanel(serverPlayer, this.worldPosition, this);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isPlatformFormed() {
        return this.formed && !this.tearingDown;
    }

    @Override
    public @NotNull String getPlatformModelKey() {
        return this.padSize.modelKey();
    }

    @Override
    public @NotNull Direction getPlatformFacing() {
        return this.getPadFacing();
    }

    @Override
    public int getLightingZoneMask() {
        return this.lightingZoneMask;
    }

    @Override
    public boolean isLightingAutoNight() {
        return this.lightingAutoNight;
    }

    @Override
    public boolean isLightingAutoNightDark() {
        return this.lightingAutoNightDark;
    }

    @Override
    public int getAvailableLightingZoneMask() {
        int mask = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.DECK.bit();
        if (PlatformCollisionRegistry.hasTowerLights(this.padSize.modelKey(), this.getIoPorts())) {
            mask |= dev.galacticraft.mod.content.block.platform.PlatformLightingZone.TOWER.bit();
        }
        return mask;
    }

    private void refreshAutoNightDarkState() {
        if (this.level != null && !this.level.isClientSide) {
            this.lightingAutoNightDark = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.evaluateDarkForAutoNight(this.level);
        }
    }

    @Override
    public boolean toggleLightingZone(@NotNull dev.galacticraft.mod.content.block.platform.PlatformLightingZone zone, @Nullable Player player) {
        this.lightingZoneMask = zone.toggleIn(this.lightingZoneMask);
        boolean enabled = zone.isEnabledIn(this.lightingZoneMask);
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, enabled);
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.notifyZoneState(player, zone, enabled);
        return enabled;
    }

    @Override
    public void setLightingAll(boolean on, @Nullable Player player) {
        this.lightingZoneMask = on ? dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK : 0;
        if (on && this.lightingAutoNight) {
            this.lightingAutoNight = false;
        }
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, on);
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.notifyAllState(player, on);
    }

    @Override
    public void setLightingAutoNight(boolean autoNight, @Nullable Player player) {
        this.lightingAutoNight = autoNight;
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, autoNight);
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.notifyAutoNightState(player, autoNight);
    }

    @Override
    public @Nullable Storage<ItemVariant> getProxyItemStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null && port.portType() == PlatformIoPortType.CARGO) {
            return this.cargoBufferStorage;
        }
        return null;
    }

    @Override
    public @Nullable EnergyStorage getProxyEnergyStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null && port.portType() == PlatformIoPortType.ENERGY) {
            return this.energyBufferStorage;
        }
        return null;
    }

    @Override
    public ItemStack getProxyCloneItemStack(LevelReader level, BlockPos proxyPos) {
        BlockState saved = this.savedBlocks.get(proxyPos.asLong());
        if (saved != null && !saved.isAir()) {
            return new ItemStack(saved.getBlock());
        }
        return new ItemStack(GCBlocks.VEHICLE_PAD_TERMINAL);
    }

    @Override
    public boolean isPartOfStructure(BlockPos pos) {
        return this.formed && (pos.equals(this.worldPosition)
                || this.activeProxies.contains(pos)
                || this.activeUpgradeProxies.contains(pos)
                || this.savedBlocks.containsKey(pos.asLong()));
    }

    @Override
    public @Nullable VoxelShape resolveProxyVoxelShape(BlockState state, BlockGetter level, BlockPos proxyPos) {
        if (!this.formed) {
            return null;
        }
        String modelKey = this.padSize.modelKey();
        VoxelShape baseShape = PlatformCollisionRegistry.getExactVoxelShapeByKey(
                modelKey,
                this.getPadFacing(),
                this.getPadCenterPos(),
                proxyPos,
                this.getIoPorts()
        );
        if (this.installedUpgradeMask != 0) {
            return PlatformCollisionRegistry.unionOperationalUpgradeShapes(
                    modelKey,
                    this.upgradeSlots,
                    this.getPadFacing(),
                    this.getPadCenterPos(),
                    proxyPos,
                    baseShape
            );
        }
        return baseShape;
    }

    private void syncUpgradeCollisionProxies() {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        String modelKey = this.padSize.modelKey();
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        Set<BlockPos> baseOwned = new HashSet<>(this.activeProxies);
        baseOwned.add(this.worldPosition);

        Set<BlockPos> outwardIo = new HashSet<>();
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            outwardIo.add(PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos().relative(port.localOutwardFacing())).immutable());
        }

        Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> desired = new LinkedHashMap<>();
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot == null || !slot.isOperational() || slot.family() == null || slot.tier() == null) {
                continue;
            }
            PlatformUpgradeAnchorRegistry.UpgradeAnchor anchor = PlatformUpgradeAnchorRegistry.get(modelKey, slot.family());
            if (anchor == null) {
                continue;
            }
            PlatformCollisionRegistry.UpgradeCollisionMap upgMap = PlatformCollisionRegistry.getUpgrade(
                    anchor.resolveModelKey(slot.family(), slot.tier())
            );
            for (PlatformCollisionRegistry.CollisionVoxel voxel : upgMap.voxels()) {
                BlockPos pos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                if (!this.level.isInWorldBounds(pos) || baseOwned.contains(pos) || outwardIo.contains(pos)) {
                    continue;
                }
                desired.putIfAbsent(pos, voxel.shape());
            }
        }

        List<BlockPos> toRemove = new ArrayList<>();
        for (BlockPos existing : this.activeUpgradeProxies) {
            if (!desired.containsKey(existing) && !baseOwned.contains(existing)) {
                toRemove.add(existing);
            }
        }
        if (!toRemove.isEmpty()) {
            MultiblockLinkManager.unlinkAll(this.level, toRemove);
            Set<BlockPos> removeSet = new HashSet<>(toRemove);
            this.activeUpgradeProxies.removeIf(removeSet::contains);
            for (BlockPos pos : toRemove) {
                if (this.level.isInWorldBounds(pos) && this.level.getBlockState(pos).is(GCBlocks.PLATFORM_PROXY)) {
                    this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }

        if (!desired.isEmpty()) {
            Set<BlockPos> currentSet = new HashSet<>(this.activeUpgradeProxies);
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            List<BlockPos> newlyAdded = new ArrayList<>();
            for (Map.Entry<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> entry : desired.entrySet()) {
                BlockPos pos = entry.getKey();
                if (currentSet.contains(pos) || baseOwned.contains(pos)) {
                    continue;
                }
                BlockState existingState = this.level.getBlockState(pos);
                if (!existingState.isAir() && !existingState.canBeReplaced() && !existingState.is(GCBlocks.PLATFORM_PROXY)) {
                    continue;
                }
                BlockPos localPos = PlatformBlueprint.toLocalPos(padCenter, facing, pos);
                int lightLvl = PlatformCollisionRegistry.getEffectiveLightLevel(
                        modelKey,
                        this.getIoPorts(),
                        0,
                        this.upgradeSlots,
                        localPos
                );
                this.level.setBlock(
                        pos,
                        dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(
                                proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, entry.getValue()),
                                lightLvl
                        ),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                );
                this.activeUpgradeProxies.add(pos);
                currentSet.add(pos);
                newlyAdded.add(pos);
            }
            if (!newlyAdded.isEmpty()) {
                MultiblockLinkManager.linkAll(this.level, newlyAdded, this.worldPosition);
            }
        }
        this.syncPlatformProxyLights();
    }

    private void syncPlatformProxyLights() {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        String modelKey = this.padSize.modelKey();
        List<PlatformBlueprint.IoPort> ioPorts = this.getIoPorts();
        this.applyLightsToProxyList(this.activeProxies, padCenter, facing, modelKey, ioPorts);
        this.applyLightsToProxyList(this.activeUpgradeProxies, padCenter, facing, modelKey, ioPorts);
        this.proxyLightsSynced = true;
    }

    private void applyLightsToProxyList(
            List<BlockPos> proxies,
            BlockPos padCenter,
            Direction facing,
            String modelKey,
            List<PlatformBlueprint.IoPort> ioPorts
    ) {
        if (this.level == null || proxies.isEmpty()) {
            return;
        }
        for (int i = 0; i < proxies.size(); i++) {
            BlockPos pos = proxies.get(i);
            if (!this.level.isInWorldBounds(pos) || !this.level.isLoaded(pos)) {
                continue;
            }
            BlockState current = this.level.getBlockState(pos);
            if (!current.is(GCBlocks.PLATFORM_PROXY)) {
                continue;
            }
            BlockPos localPos = PlatformBlueprint.toLocalPos(padCenter, facing, pos);
            int targetLight = PlatformCollisionRegistry.getEffectiveLightLevel(
                    modelKey,
                    ioPorts,
                    0,
                    this.upgradeSlots,
                    localPos,
                    this.getEffectiveLightingZoneMask()
            );
            if (current.getValue(dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.LIGHT_LEVEL) != targetLight) {
                this.level.setBlock(
                        pos,
                        dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(current, targetLight),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                );
            }
        }
    }

    // --- Persistence & Sync ---

    public void sync() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.padName.isEmpty()) {
            tag.putString(TAG_PAD_NAME, this.padName);
        }
        tag.putString(TAG_PAD_SIZE, this.padSize.getSerializedName());
        tag.putBoolean(TAG_FORMED, this.formed);
        tag.putLong(TAG_PAD_CENTER_OFFSET, this.padCenterOffset.asLong());
        if (!this.savedBlocks.isEmpty()) {
            ListTag savedList = new ListTag();
            for (Long2ObjectMap.Entry<BlockState> entry : this.savedBlocks.long2ObjectEntrySet()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putLong("P", entry.getLongKey());
                itemTag.put("S", NbtUtils.writeBlockState(entry.getValue()));
                savedList.add(itemTag);
            }
            tag.put(TAG_SAVED_BLOCKS, savedList);
        }
        if (!this.activeProxies.isEmpty()) {
            long[] arr = new long[this.activeProxies.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.activeProxies.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_PROXIES, arr);
        }
        if (!this.activeUpgradeProxies.isEmpty()) {
            long[] arr = new long[this.activeUpgradeProxies.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.activeUpgradeProxies.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_UPGRADE_PROXIES, arr);
        }
        this.ensureUpgradeSlotListSize();
        ListTag upgradeList = new ListTag();
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            upgradeList.add(slot.save());
        }
        tag.put(TAG_UPGRADE_SLOTS, upgradeList);
        tag.putInt(TAG_INSTALLED_UPGRADE_MASK, this.installedUpgradeMask);
        tag.putLong(TAG_ENERGY_BUFFER, this.energyBufferGj);

        CompoundTag cargoTag = new CompoundTag();
        NonNullList<ItemStack> items = NonNullList.withSize(this.cargoBuffer.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, this.cargoBuffer.getItem(i));
        }
        ContainerHelper.saveAllItems(cargoTag, items, registries);
        tag.put(TAG_CARGO_BUFFER, cargoTag);

        tag.putBoolean(TAG_VEHICLE_DOCKED, this.vehicleDocked);
        if (!this.dockedVehicleName.isEmpty()) {
            tag.putString(TAG_VEHICLE_NAME, this.dockedVehicleName);
        }
        tag.putLong(TAG_VEHICLE_ENERGY, this.dockedVehicleEnergy);
        tag.putLong(TAG_VEHICLE_ENERGY_CAP, this.dockedVehicleEnergyCap);
        tag.putInt(TAG_VEHICLE_CARGO_ITEMS, this.dockedVehicleCargoItems);
        tag.putFloat(TAG_VEHICLE_MIN_INTEGRITY, this.dockedVehicleMinIntegrity);
        tag.putBoolean(TAG_CHARGING_ACTIVE, this.chargingActive);
        tag.putBoolean(TAG_REPAIRING_ACTIVE, this.repairingActive);
        tag.putBoolean(TAG_UNLOADING_ACTIVE, this.unloadingActive);
        tag.putInt(TAG_PAD_FREQUENCY, this.getPadFrequency());
        tag.putInt(TAG_LIGHTING_ZONE_MASK, this.lightingZoneMask);
        if (this.lightingAutoNight) {
            tag.putBoolean(TAG_LIGHTING_AUTO_NIGHT, true);
        }
        tag.putBoolean(TAG_LIGHTING_AUTO_NIGHT_DARK, this.lightingAutoNightDark);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.padName = tag.contains(TAG_PAD_NAME, Tag.TAG_STRING) ? ModularPadHost.sanitizePadName(tag.getString(TAG_PAD_NAME)) : "";
        this.padFrequency = tag.contains(TAG_PAD_FREQUENCY, Tag.TAG_INT) ? Math.max(0, tag.getInt(TAG_PAD_FREQUENCY)) : 0;
        this.padSize = VehiclePadSize.byName(tag.getString(TAG_PAD_SIZE), VehiclePadSize.SIZE_3X3);
        this.formed = tag.getBoolean(TAG_FORMED);
        this.lightingZoneMask = tag.contains(TAG_LIGHTING_ZONE_MASK, Tag.TAG_INT)
                ? (tag.getInt(TAG_LIGHTING_ZONE_MASK) & dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK)
                : dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK;
        this.lightingAutoNight = tag.getBoolean(TAG_LIGHTING_AUTO_NIGHT);
        this.lightingAutoNightDark = !tag.contains(TAG_LIGHTING_AUTO_NIGHT_DARK, Tag.TAG_BYTE) || tag.getBoolean(TAG_LIGHTING_AUTO_NIGHT_DARK);
        if (tag.contains(TAG_PAD_CENTER_OFFSET, Tag.TAG_LONG)) {
            this.padCenterOffset = BlockPos.of(tag.getLong(TAG_PAD_CENTER_OFFSET));
        }
        this.cachedScanBox = null;

        this.savedBlocks.clear();
        if (tag.contains(TAG_SAVED_BLOCKS, Tag.TAG_LIST)) {
            ListTag savedList = tag.getList(TAG_SAVED_BLOCKS, Tag.TAG_COMPOUND);
            for (int i = 0; i < savedList.size(); i++) {
                CompoundTag itemTag = savedList.getCompound(i);
                long packedPos = itemTag.getLong("P");
                BlockState restoredState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), itemTag.getCompound("S"));
                this.savedBlocks.put(packedPos, restoredState);
            }
        }
        this.activeProxies.clear();
        if (tag.contains(TAG_ACTIVE_PROXIES, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_ACTIVE_PROXIES)) {
                this.activeProxies.add(BlockPos.of(packed));
            }
        }
        this.activeUpgradeProxies.clear();
        if (tag.contains(TAG_ACTIVE_UPGRADE_PROXIES, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_ACTIVE_UPGRADE_PROXIES)) {
                this.activeUpgradeProxies.add(BlockPos.of(packed));
            }
        }
        this.upgradeSlots.clear();
        if (tag.contains(TAG_UPGRADE_SLOTS, Tag.TAG_LIST)) {
            ListTag upgradeList = tag.getList(TAG_UPGRADE_SLOTS, Tag.TAG_COMPOUND);
            int limit = Math.min(MAX_UPGRADE_SLOTS, upgradeList.size());
            for (int i = 0; i < limit; i++) {
                PlatformUpgradeSlotState slot = new PlatformUpgradeSlotState();
                slot.load(upgradeList.getCompound(i));
                this.upgradeSlots.add(slot);
            }
        }
        this.ensureUpgradeSlotListSize();
        this.recomputeInstalledUpgradeMask();

        this.energyBufferGj = Math.max(0L, Math.min(tag.getLong(TAG_ENERGY_BUFFER), this.getEnergyCapacityGj()));
        this.cargoBuffer.clearContent();
        if (tag.contains(TAG_CARGO_BUFFER, Tag.TAG_COMPOUND)) {
            NonNullList<ItemStack> items = NonNullList.withSize(this.cargoBuffer.getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound(TAG_CARGO_BUFFER), items, registries);
            for (int i = 0; i < items.size(); i++) {
                this.cargoBuffer.setItem(i, items.get(i));
            }
        }

        this.vehicleDocked = tag.getBoolean(TAG_VEHICLE_DOCKED);
        this.dockedVehicleName = tag.contains(TAG_VEHICLE_NAME, Tag.TAG_STRING) ? tag.getString(TAG_VEHICLE_NAME) : "";
        this.dockedVehicleEnergy = Math.max(0L, tag.getLong(TAG_VEHICLE_ENERGY));
        this.dockedVehicleEnergyCap = Math.max(0L, tag.getLong(TAG_VEHICLE_ENERGY_CAP));
        this.dockedVehicleCargoItems = Math.max(0, tag.getInt(TAG_VEHICLE_CARGO_ITEMS));
        this.dockedVehicleMinIntegrity = tag.contains(TAG_VEHICLE_MIN_INTEGRITY, Tag.TAG_FLOAT)
                ? tag.getFloat(TAG_VEHICLE_MIN_INTEGRITY)
                : PartWear.MAX_INTEGRITY;
        this.chargingActive = tag.getBoolean(TAG_CHARGING_ACTIVE);
        this.repairingActive = tag.getBoolean(TAG_REPAIRING_ACTIVE);
        this.unloadingActive = tag.getBoolean(TAG_UNLOADING_ACTIVE);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Menu / Screen ---

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable(GCBlocks.VEHICLE_PAD_TERMINAL.getDescriptionId());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, @NotNull Inventory playerInv, @NotNull Player player) {
        return new VehiclePadTerminalMenu(syncId, playerInv, this);
    }

    private final class PadEnergyBufferStorage extends SnapshotParticipant<Long> implements EnergyStorage {
        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            if (!VehiclePadTerminalBlockEntity.this.formed || maxAmount <= 0L) {
                return 0L;
            }
            long cap = VehiclePadTerminalBlockEntity.this.getEnergyCapacityGj();
            long space = Math.max(0L, cap - VehiclePadTerminalBlockEntity.this.energyBufferGj);
            long maxRate = VehiclePadTerminalBlockEntity.this.getEnergyTransferRatePerTick() * 4L;
            long inserted = Math.min(maxAmount, Math.min(space, maxRate));
            if (inserted <= 0L) {
                return 0L;
            }
            this.updateSnapshots(transaction);
            VehiclePadTerminalBlockEntity.this.energyBufferGj += inserted;
            return inserted;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long getAmount() {
            return VehiclePadTerminalBlockEntity.this.energyBufferGj;
        }

        @Override
        public long getCapacity() {
            return VehiclePadTerminalBlockEntity.this.getEnergyCapacityGj();
        }

        @Override
        protected Long createSnapshot() {
            return VehiclePadTerminalBlockEntity.this.energyBufferGj;
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            VehiclePadTerminalBlockEntity.this.energyBufferGj = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            VehiclePadTerminalBlockEntity.this.setChanged();
            VehiclePadTerminalBlockEntity.this.sync();
        }
    }
}
