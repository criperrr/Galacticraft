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
import dev.galacticraft.api.entity.Dockable;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineFluidStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.block.machine.FuelLoaderBlock;
import dev.galacticraft.mod.content.block.special.launchpad.AbstractLaunchPad;
import dev.galacticraft.mod.content.block.special.launchpad.LaunchPadBlockEntity;
import dev.galacticraft.mod.content.rocket.physics.PropellantType;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.screen.FuelLoaderMenu;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Dual-line multi-fluid Aerospace Propellant Loader supporting all 8 GC5 propellant families:
 * {@link #FUEL_TANK} accepts any rocket fuel or propellant fluid, while {@link #OXIDIZER_TANK}
 * accepts oxidizers/co-reactants ({@code LOX}, {@code N2O4}, {@code He-3}), pumping both lines
 * simultaneously to the docked rocket and replenishing pad boil-off until {@code T-0}.
 */
public class FuelLoaderBlockEntity extends MachineBlockEntity {
    public static final long TRANSFER_RATE = 500;
    public static final int CHARGE_SLOT = 0;
    public static final int FUEL_INPUT_SLOT = 1;
    public static final int OXIDIZER_INPUT_SLOT = 2;
    public static final int FUEL_TANK = 0;
    public static final int OXIDIZER_TANK = 1;
    public static final int NUM_BUCKETS = 50;
    public static final long MAX_FUEL = FluidUtil.bucketsToDroplets(NUM_BUCKETS);
    public static final int MAX_PROGRESS = 81 * 2;

    private static boolean canExtractRocketPropellant(Item item, DataComponentPatch components) {
        ItemStack stack = new ItemStack(item.builtInRegistryHolder(), 1, components);
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
        if (storage == null || !storage.supportsExtraction()) {
            return false;
        }
        for (StorageView<FluidVariant> view : storage) {
            if (!view.isResourceBlank() && view.getAmount() > 0L
                    && PropellantType.isRocketPropellantFluid(view.getResource().getFluid())
                    && !PropellantType.isOxidizerFluid(view.getResource().getFluid())) {
                return true;
            }
        }
        return false;
    }

    private static boolean canExtractOxidizer(Item item, DataComponentPatch components) {
        ItemStack stack = new ItemStack(item.builtInRegistryHolder(), 1, components);
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
        if (storage == null || !storage.supportsExtraction()) {
            return false;
        }
        for (StorageView<FluidVariant> view : storage) {
            if (!view.isResourceBlank() && view.getAmount() > 0L
                    && PropellantType.isOxidizerFluid(view.getResource().getFluid())) {
                return true;
            }
        }
        return false;
    }

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(5, 76)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(25, 76)
                            .capacity(1)
                            .filter(FuelLoaderBlockEntity::canExtractRocketPropellant)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(45, 76)
                            .capacity(1)
                            .filter(FuelLoaderBlockEntity::canExtractOxidizer)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET))
            ),
            MachineEnergyStorage.spec(
                    Galacticraft.CONFIG.machineEnergyStorageSize(),
                    Galacticraft.CONFIG.fuelLoaderEnergyConsumptionRate() * 2,
                    0
            ),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(25, 22)
                            .width(16)
                            .height(48)
                            .capacity(FluidConstants.BUCKET * NUM_BUCKETS)
                            .filter((fluid, components) -> PropellantType.isRocketPropellantFluid(fluid)
                                    && !PropellantType.isOxidizerFluid(fluid)),
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(45, 22)
                            .width(16)
                            .height(48)
                            .capacity(FluidConstants.BUCKET * NUM_BUCKETS)
                            .filter((fluid, components) -> PropellantType.isOxidizerFluid(fluid))
            )
    );

    private BlockPos connectionPos = BlockPos.ZERO;
    private int amount = 0;
    private int progress = 0;
    public Dockable linkedRocket = null;
    private final List<Direction> check = new ArrayList<>();

    public FuelLoaderBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.FUEL_LOADER, pos, state, SPEC);
        Direction.stream().forEach(this.check::add);
    }

    @NotNull
    public BlockPos getConnectionPos() {
        return this.connectionPos;
    }

    private void incrementProgress(boolean active) {
        if (active) {
            this.progress = Math.min(this.progress + 1, MAX_PROGRESS);
        } else {
            this.progress = Math.max(this.progress - 1, 0);
        }
    }

    public int getProgress() {
        return this.progress;
    }

    public long getConnectedRocketFuelAmount() {
        if (this.linkedRocket != null) {
            return this.linkedRocket.getFuelTankAmount();
        }
        if (this.level != null) {
            ModularPadHost host = PadLinkHelper.findAdjacentPadHost(this.level, this.worldPosition);
            if (host != null && host.isPadFormed() && host.isRocketDocked()) {
                return host.getRocketFuelDroplets();
            }
        }
        return 0L;
    }

    public long getConnectedRocketFuelCapacity() {
        if (this.linkedRocket != null) {
            return this.linkedRocket.getFuelTankCapacity();
        }
        if (this.level != null) {
            ModularPadHost host = PadLinkHelper.findAdjacentPadHost(this.level, this.worldPosition);
            if (host != null && host.isPadFormed() && host.isRocketDocked()) {
                return host.getRocketFuelCapacityDroplets();
            }
        }
        return 0L;
    }

    public long getConnectedRocketOxidizerAmount() {
        if (this.level != null) {
            ModularPadHost host = PadLinkHelper.findAdjacentPadHost(this.level, this.worldPosition);
            if (host != null && host.isPadFormed() && host.isRocketDocked()) {
                return host.getRocketOxidizerDroplets();
            }
        }
        return 0L;
    }

    public long getConnectedRocketOxidizerCapacity() {
        if (this.level != null) {
            ModularPadHost host = PadLinkHelper.findAdjacentPadHost(this.level, this.worldPosition);
            if (host != null && host.isPadFormed() && host.isRocketDocked()) {
                return host.getRocketOxidizerCapacityDroplets();
            }
        }
        return 0L;
    }

    protected int calculateAmount() {
        long combined = this.fluidStorage().slot(FUEL_TANK).getAmount()
                + this.fluidStorage().slot(OXIDIZER_TANK).getAmount();
        return Mth.clamp((int) (combined * 10L / Math.max(1L, MAX_FUEL)), 0, 9);
    }

    @Override
    public void setChanged() {
        super.setChanged();

        int newAmount = this.calculateAmount();
        if (this.amount != newAmount && this.level != null && !this.level.isClientSide) {
            this.amount = newAmount;
            this.level.setBlock(this.worldPosition, this.level.getBlockState(this.worldPosition).setValue(FuelLoaderBlock.AMOUNT, this.amount), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        FluidResourceSlot fuelSlot = this.fluidStorage().slot(FUEL_TANK);
        FluidResourceSlot oxSlot = this.fluidStorage().slot(OXIDIZER_TANK);
        if (fuelSlot.isEmpty() && oxSlot.isEmpty()) {
            this.incrementProgress(false);
            return GCMachineStatuses.NOT_ENOUGH_FUEL;
        }

        if (this.noEnergy()) {
            this.incrementProgress(false);
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        Storage<FluidVariant> targetFuelTank = null;
        int transferMult = 1;
        if (this.linkedRocket != null) {
            targetFuelTank = this.linkedRocket.getFuelTank();
        } else {
            ModularPadHost padHost = PadLinkHelper.findAdjacentPadHost(level, pos);
            if (padHost != null && padHost.isPadFormed() && padHost.isRocketDocked() && !padHost.isLaunchSequenceActive()) {
                targetFuelTank = padHost.getRocketFluidStorage();
                transferMult = Math.max(1, padHost.getFuelTransferMultiplier());
            }
        }

        if (targetFuelTank == null) {
            this.incrementProgress(false);
            return GCMachineStatuses.NO_ROCKET;
        }

        long effectiveRate = TRANSFER_RATE * (long) transferMult;
        long totalInserted = 0L;

        try (Transaction transaction = Transaction.openOuter()) {
            long insertedFuel = 0L;
            if (!fuelSlot.isEmpty() && fuelSlot.getResource() != null) {
                FluidVariant fv = FluidVariant.of(fuelSlot.getResource(), Objects.requireNonNullElse(fuelSlot.getComponents(), DataComponentPatch.EMPTY));
                insertedFuel = targetFuelTank.insert(fv, Math.min(effectiveRate, fuelSlot.getAmount()), transaction);
            }
            long insertedOx = 0L;
            if (!oxSlot.isEmpty() && oxSlot.getResource() != null) {
                FluidVariant ov = FluidVariant.of(oxSlot.getResource(), Objects.requireNonNullElse(oxSlot.getComponents(), DataComponentPatch.EMPTY));
                insertedOx = targetFuelTank.insert(ov, Math.min(effectiveRate, oxSlot.getAmount()), transaction);
            }
            totalInserted = insertedFuel + insertedOx;
            if (totalInserted > 0L) {
                for (int step = 0; step < transferMult; step++) {
                    this.incrementProgress(true);
                }
                this.energyStorage().extract(Galacticraft.CONFIG.fuelLoaderEnergyConsumptionRate());
                if (this.progress < MAX_PROGRESS) {
                    return GCMachineStatuses.PREPARING;
                }
                if (insertedFuel > 0L) {
                    fuelSlot.extract(insertedFuel);
                }
                if (insertedOx > 0L) {
                    oxSlot.extract(insertedOx);
                }
                transaction.commit();
                return GCMachineStatuses.LOADING;
            }
            this.incrementProgress(false);
            return GCMachineStatuses.FUEL_TANK_FULL;
        }
    }

    @Override
    public void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (!this.check.isEmpty()) {
            for (Direction direction : this.check) {
                BlockPos launchPad = this.worldPosition.relative(direction);
                if (this.level.getBlockState(launchPad).getBlock() == GCBlocks.ROCKET_LAUNCH_PAD) {
                    launchPad = launchPad.offset(AbstractLaunchPad.partToCenterPos(level.getBlockState(launchPad).getValue(AbstractLaunchPad.PART)));
                    if (this.level.getBlockState(launchPad).getBlock() instanceof AbstractLaunchPad
                            && this.level.getBlockState(launchPad).getValue(AbstractLaunchPad.PART) == AbstractLaunchPad.Part.CENTER
                            && this.level.getBlockEntity(launchPad) instanceof LaunchPadBlockEntity) {
                        this.connectionPos = launchPad;
                    }
                }
            }
            this.check.clear();
        }

        if (this.level.isLoaded(this.connectionPos) && this.level.getBlockEntity(this.connectionPos) instanceof LaunchPadBlockEntity launchPad) {
            this.linkedRocket = launchPad.getDockedEntity();
        } else {
            this.linkedRocket = null;
        }

        this.chargeFromSlot(CHARGE_SLOT);
        this.drainAnyPropellantFromSlot(FUEL_INPUT_SLOT, FUEL_TANK, false);
        this.drainAnyPropellantFromSlot(OXIDIZER_INPUT_SLOT, OXIDIZER_TANK, true);
    }

    private void drainAnyPropellantFromSlot(int itemSlotIndex, int tankIndex, boolean oxidizerOnly) {
        FluidResourceSlot tank = this.fluidStorage().slot(tankIndex);
        if (tank.isFull()) {
            return;
        }
        Storage<FluidVariant> container = this.itemStorage().slot(itemSlotIndex).find(FluidStorage.ITEM);
        if (container == null || !container.supportsExtraction()) {
            return;
        }
        long space = tank.getCapacity() - tank.getAmount();
        if (space <= 0L) {
            return;
        }
        Fluid current = tank.getResource();
        if (current != null && !tank.isEmpty()) {
            FluidVariant match = FluidVariant.of(current, Objects.requireNonNullElse(tank.getComponents(), DataComponentPatch.EMPTY));
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = container.extract(match, Math.min(space, FluidConstants.BUCKET), tx);
                if (extracted > 0L) {
                    long inserted = tank.insert(match.getFluid(), match.getComponents(), extracted, tx);
                    if (inserted == extracted) {
                        tx.commit();
                    }
                }
            }
            return;
        }
        for (StorageView<FluidVariant> view : container) {
            if (view.isResourceBlank() || view.getAmount() <= 0L) {
                continue;
            }
            FluidVariant candidate = view.getResource();
            boolean ok = oxidizerOnly
                    ? PropellantType.isOxidizerFluid(candidate.getFluid())
                    : (PropellantType.isRocketPropellantFluid(candidate.getFluid())
                            && !PropellantType.isOxidizerFluid(candidate.getFluid()));
            if (!ok) {
                continue;
            }
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = container.extract(candidate, Math.min(space, FluidConstants.BUCKET), tx);
                if (extracted > 0L) {
                    long inserted = tank.insert(candidate.getFluid(), candidate.getComponents(), extracted, tx);
                    if (inserted == extracted) {
                        tx.commit();
                    }
                }
            }
            return;
        }
    }

    @Override
    public void tickDisabled(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        this.incrementProgress(false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);

        if (this.connectionPos != BlockPos.ZERO) {
            tag.putLong("connection_pos", this.connectionPos.asLong());
        }
        tag.putInt("progress", this.progress);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);

        if (tag.contains("connection_pos", Tag.TAG_LONG)) {
            this.connectionPos = BlockPos.of(tag.getLong("connection_pos"));
        } else {
            this.connectionPos = BlockPos.ZERO;
        }
        this.progress = tag.getInt("progress");
    }

    private boolean noEnergy() {
        return !this.energyStorage().canExtract(Galacticraft.CONFIG.fuelLoaderEnergyConsumptionRate());
    }

    public void updateConnections(Direction direction) {
        this.check.add(direction);
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        return new FuelLoaderMenu(syncId, (ServerPlayer) player, this);
    }
}
