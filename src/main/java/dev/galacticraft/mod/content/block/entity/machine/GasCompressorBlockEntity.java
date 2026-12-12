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
import dev.galacticraft.api.gas.GasFluid;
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
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.screen.GCMenuTypes;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Universal multi-gas compressor machine.
 * <p>
 * Accepts any {@link GasFluid} via piped fluid connections or from a gas canister placed in
 * {@link #GAS_INPUT_SLOT}, stores up to {@link #MAX_GAS} in its internal manifold buffer
 * ({@link #GAS_TANK}), and pressurizes any compatible gas tank, RCS pack, or canister in
 * {@link #TANK_FILL_SLOT} using the Fabric Transfer {@link FluidStorage#ITEM} API.
 */
public class GasCompressorBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int GAS_INPUT_SLOT = 1;
    public static final int TANK_FILL_SLOT = 2;
    public static final int GAS_TANK = 0;

    public static final long MAX_GAS = FluidUtil.bucketsToDroplets(50);
    public static final long COMPRESSION_RATE = FluidUtil.bucketsToDroplets(1) / 4; // 250 mB/tick

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 70)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(30, 70)
                            .capacity(1)
                            .filter(ResourceFilters.providesApi(FluidStorage.ITEM))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(134, 46)
                            .capacity(1)
                            .filter(ResourceFilters.providesApi(FluidStorage.ITEM))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.OXYGEN_TANK))
            ),
            MachineEnergyStorage.spec(
                    Galacticraft.CONFIG.machineEnergyStorageSize(),
                    Galacticraft.CONFIG.oxygenCompressorEnergyConsumptionRate() * 2,
                    0
            ),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.STRICT_INPUT)
                            .pos(30, 21)
                            .height(44)
                            .capacity(GasCompressorBlockEntity.MAX_GAS)
                            .filter((fluid, components) -> fluid instanceof GasFluid)
            )
    );

    public GasCompressorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.GAS_COMPRESSOR, pos, state, SPEC);
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel world, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(world, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);
        this.drainGasCanisterInput();
    }

    /**
     * Drains any {@link GasFluid} from the canister/container placed in {@link #GAS_INPUT_SLOT}
     * into the internal {@link #GAS_TANK} buffer inside an atomic Fabric Transfer transaction.
     */
    private void drainGasCanisterInput() {
        FluidResourceSlot gasTank = this.fluidStorage().slot(GAS_TANK);
        if (gasTank.isFull()) {
            return;
        }
        Storage<FluidVariant> canister = this.itemStorage().slot(GAS_INPUT_SLOT).find(FluidStorage.ITEM);
        if (canister == null || !canister.supportsExtraction()) {
            return;
        }

        long maxPull = Math.min(gasTank.getCapacity() - gasTank.getAmount(), FluidConstants.BUCKET);
        if (maxPull <= 0L) {
            return;
        }

        Fluid currentGas = gasTank.getResource();
        if (currentGas != null && !gasTank.isEmpty()) {
            DataComponentPatch components = Objects.requireNonNullElse(gasTank.getComponents(), DataComponentPatch.EMPTY);
            FluidVariant match = FluidVariant.of(currentGas, components);
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = canister.extract(match, maxPull, tx);
                if (extracted > 0L) {
                    long inserted = gasTank.insert(match.getFluid(), match.getComponents(), extracted, tx);
                    if (inserted == extracted) {
                        tx.commit();
                    }
                }
            }
            return;
        }

        // Internal tank is empty: accept the first GasFluid available in the canister
        for (StorageView<FluidVariant> view : canister) {
            if (view.isResourceBlank() || view.getAmount() <= 0L) {
                continue;
            }
            FluidVariant found = view.getResource();
            if (!(found.getFluid() instanceof GasFluid)) {
                continue;
            }
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = canister.extract(found, maxPull, tx);
                if (extracted > 0L) {
                    long inserted = gasTank.insert(found.getFluid(), found.getComponents(), extracted, tx);
                    if (inserted == extracted) {
                        tx.commit();
                    }
                }
            }
            return;
        }
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        FluidResourceSlot gasTank = this.fluidStorage().slot(GAS_TANK);
        if (gasTank.isEmpty() || gasTank.getResource() == null) {
            return GCMachineStatuses.NOT_ENOUGH_GAS;
        }

        profiler.push("find_storage");
        Storage<FluidVariant> targetTank = this.itemStorage().slot(TANK_FILL_SLOT).find(FluidStorage.ITEM);
        profiler.pop();
        if (targetTank == null) {
            return GCMachineStatuses.MISSING_GAS_TANK;
        }

        Fluid gasFluid = gasTank.getResource();
        DataComponentPatch components = Objects.requireNonNullElse(gasTank.getComponents(), DataComponentPatch.EMPTY);
        FluidVariant gasVariant = FluidVariant.of(gasFluid, components);

        long space;
        try (Transaction sim = Transaction.openOuter()) {
            space = targetTank.insert(gasVariant, Long.MAX_VALUE, sim);
        }
        if (!targetTank.supportsInsertion() || space <= 0L) {
            return isTankPartiallyEmpty(targetTank)
                    ? GCMachineStatuses.INCOMPATIBLE_GAS
                    : GCMachineStatuses.GAS_TANK_FULL;
        }

        long energyCost = Galacticraft.CONFIG.oxygenCompressorEnergyConsumptionRate();
        profiler.push("transaction");
        try {
            if (!this.energyStorage().canExtract(energyCost)) {
                return MachineStatuses.NOT_ENOUGH_ENERGY;
            }
            long transferCap = Math.min(space, COMPRESSION_RATE);
            long acceptedGas = 0L;
            try (Transaction tx = Transaction.openOuter()) {
                long extractedGas = gasTank.extract(gasFluid, components, transferCap, tx);
                if (extractedGas <= 0L) {
                    return GCMachineStatuses.NOT_ENOUGH_GAS;
                }
                long insertedGas = targetTank.insert(gasVariant, extractedGas, tx);
                if (insertedGas <= 0L) {
                    return GCMachineStatuses.GAS_TANK_FULL;
                }
                if (insertedGas == extractedGas) {
                    this.energyStorage().extract(energyCost, tx);
                    tx.commit();
                    return GCMachineStatuses.COMPRESSING_GAS;
                }
                // Abort outer transaction cleanly before opening a sequential transaction
                // for the exact accepted amount so zero gas is lost and no nested outer tx crashes.
                acceptedGas = insertedGas;
            }
            if (acceptedGas > 0L) {
                try (Transaction exactTx = Transaction.openOuter()) {
                    long exactExtracted = gasTank.extract(gasFluid, components, acceptedGas, exactTx);
                    if (exactExtracted <= 0L) {
                        return GCMachineStatuses.NOT_ENOUGH_GAS;
                    }
                    long exactInserted = targetTank.insert(gasVariant, exactExtracted, exactTx);
                    if (exactInserted == exactExtracted && exactInserted > 0L) {
                        this.energyStorage().extract(energyCost, exactTx);
                        exactTx.commit();
                        return GCMachineStatuses.COMPRESSING_GAS;
                    }
                }
            }
            return GCMachineStatuses.GAS_TANK_FULL;
        } finally {
            profiler.pop();
        }
    }

    private static boolean isTankPartiallyEmpty(Storage<FluidVariant> targetTank) {
        for (StorageView<FluidVariant> view : targetTank) {
            if (view.getAmount() < view.getCapacity()) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    @Override
    public MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        return new MachineMenu<>(
                GCMenuTypes.GAS_COMPRESSOR,
                syncId,
                player,
                this
        );
    }
}
