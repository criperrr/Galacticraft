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
import dev.galacticraft.api.gas.Gases;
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
import dev.galacticraft.mod.network.s2c.BubbleSizePayload;
import dev.galacticraft.mod.network.s2c.BubbleUpdatePayload;
import dev.galacticraft.mod.screen.OxygenBubbleDistributorMenu;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class OxygenBubbleDistributorBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int OXYGEN_INPUT_SLOT = 1; // REVIEW: should this be 0 or 1?
    public static final int OXYGEN_TANK = 0;
    public static final long MAX_OXYGEN = FluidUtil.bucketsToDroplets(50);

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 76)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(30, 76)
                            .capacity(1)
                            .filter(ResourceFilters.canExtractFluid(Gases.OXYGEN))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.OXYGEN_TANK))
            ),
            MachineEnergyStorage.spec(
                    Galacticraft.CONFIG.machineEnergyStorageSize(),
                    Galacticraft.CONFIG.oxygenCollectorEnergyConsumptionRate() * 2,
                    0
            ),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.STRICT_INPUT)
                            .pos(30, 22)
                            .height(48)
                            .capacity(OxygenBubbleDistributorBlockEntity.MAX_OXYGEN)
                            .filter(ResourceFilters.ofResource(Gases.OXYGEN))
            )
    );

    private boolean bubbleVisible = true;
    private double size = 0;
    private byte targetSize = 1;
    private int players = -1;
    private double prevSize = -1.0;
    private double lastDistributedSize = -1.0;
    private final BlockPos.MutableBlockPos distributePos = new BlockPos.MutableBlockPos();
    private boolean oxygenUnloaded = true;
    private boolean oxygenWorld = true;

    public OxygenBubbleDistributorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.OXYGEN_BUBBLE_DISTRIBUTOR, pos, state, SPEC);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        this.oxygenWorld = level.getDefaultBreathable();
        this.lastDistributedSize = -1.0;
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.oxygenUnloaded = false;
        profiler.push("extract_resources");
        this.chargeFromSlot(CHARGE_SLOT);
        this.takeFluidFromSlot(OXYGEN_INPUT_SLOT, OXYGEN_TANK, Gases.OXYGEN);
        profiler.pop();
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        profiler.push("transaction");
        MachineStatus status;
        try {
            if (this.energyStorage().canExtract(Galacticraft.CONFIG.oxygenCollectorEnergyConsumptionRate())) { //todo: config
                profiler.push("bubble");
                if (this.size > this.targetSize) {
                    this.setSize(Math.max(this.size - 0.1F, this.targetSize));
                }

                profiler.pop();

                this.trySyncSize(level, pos, profiler);

                profiler.push("bubbler_distributor_transfer");
                long oxygenRequired = Math.max((long) ((4.0 / 3.0) * Math.PI * this.size * this.size * this.size), 1);
                FluidResourceSlot slot = this.fluidStorage().slot(OXYGEN_TANK);

                if (slot.canExtract(oxygenRequired)) {
                    slot.extract(oxygenRequired);
                    this.energyStorage().extract(Galacticraft.CONFIG.oxygenCollectorEnergyConsumptionRate());
                    if (this.size < this.targetSize) {
                        this.setSize(this.size + 0.05D);
                    }
                    profiler.pop();
                    this.distributeOxygenToArea(this.size, true);
                    return GCMachineStatuses.DISTRIBUTING;
                } else {
                    status = GCMachineStatuses.NOT_ENOUGH_OXYGEN;
                    profiler.pop();
                }
            } else {
                status = MachineStatuses.NOT_ENOUGH_ENERGY;
            }
        } finally {
            profiler.pop();
        }
        profiler.push("size");

        if (this.size > 0) {
            this.setSize(Math.max(0.0, this.size - 0.2D));
            this.trySyncSize(level, pos, profiler);
            if (this.size > 0) {
                this.distributeOxygenToArea(this.size, true); // technically this oxygen is being created from thin air
            } else {
                this.distributeOxygenToArea(0.0, false);
            }
        }

        if (this.size < 0) {
            this.setSize(0);
        }
        profiler.pop();
        return status;
    }

    @Override
    protected void tickDisabled(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.size > 0 || this.lastDistributedSize >= 0.0) {
            this.distributeOxygenToArea(Math.max(this.size, this.lastDistributedSize), false);
            this.setSize(0);
        }
        this.trySyncSize(level, pos, profiler);

        super.tickDisabled(level, pos, state, profiler);
    }

    @Override
    public void setRemoved() {
        if (!this.oxygenUnloaded) {
            this.oxygenUnloaded = true;
            if (this.size > 0 || this.lastDistributedSize >= 0.0) {
                this.distributeOxygenToArea(Math.max(this.size, this.lastDistributedSize), false);
            }
        }
        super.setRemoved();
    }

    private void trySyncSize(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull ProfilerFiller profiler) {
        var tracking = PlayerLookup.tracking(this);
        if (this.prevSize != this.size || this.players != tracking.size()) {
            this.players = tracking.size();
            if (this.size < 0) this.size = 0;
            this.prevSize = this.size;
            profiler.push("network");
            BubbleSizePayload payload = new BubbleSizePayload(pos, this.size);
            for (ServerPlayer player : tracking) {
                ServerPlayNetworking.send(player, payload);
            }
            profiler.pop();
        }
    }

    public int getDistanceFromDistributor(int par1, int par3, int par5) {
        final int d3 = this.getBlockPos().getX() - par1;
        final int d4 = this.getBlockPos().getY() - par3;
        final int d5 = this.getBlockPos().getZ() - par5;
        return d3 * d3 + d4 * d4 + d5 * d5;
    }

    public void distributeOxygenToArea(double size, boolean oxygenated) {
        if (this.level == null) {
            return;
        }
        int cx = this.worldPosition.getX();
        int cy = this.worldPosition.getY();
        int cz = this.worldPosition.getZ();
        BlockPos.MutableBlockPos pos = this.distributePos;

        if (!oxygenated) {
            if (this.oxygenWorld) {
                this.lastDistributedSize = -1.0;
                return;
            }
            double clearR = Math.max(size, Math.max(0.0, this.lastDistributedSize));
            int radius = Mth.ceil(clearR);
            double clearR2 = clearR * clearR;
            for (int dx = -radius; dx <= radius; dx++) {
                int dx2 = dx * dx;
                for (int dy = -radius; dy <= radius; dy++) {
                    int dx2dy2 = dx2 + dy * dy;
                    if (dx2dy2 > clearR2) continue;
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx2dy2 + dz * dz <= clearR2) {
                            this.level.setBreathable(pos.set(cx + dx, cy + dy, cz + dz), this.oxygenWorld);
                        }
                    }
                }
            }
            this.lastDistributedSize = -1.0;
            return;
        }

        this.oxygenUnloaded = false;
        double prev = this.lastDistributedSize;
        double newR2 = size * size;
        boolean refreshInterior = (this.level.getGameTime() + this.worldPosition.asLong()) % 20L == 0L;

        if (prev < 0.0) {
            // Initial full-sphere fill after placement, reload, or re-enable
            int radius = Mth.ceil(size);
            for (int dx = -radius; dx <= radius; dx++) {
                int dx2 = dx * dx;
                for (int dy = -radius; dy <= radius; dy++) {
                    int dx2dy2 = dx2 + dy * dy;
                    if (dx2dy2 > newR2) continue;
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx2dy2 + dz * dz <= newR2) {
                            this.level.setBreathable(pos.set(cx + dx, cy + dy, cz + dz), true);
                        }
                    }
                }
            }
            this.lastDistributedSize = size;
            return;
        }

        double oldR2 = prev * prev;
        if (size > prev + 1.0e-6) {
            int radius = Mth.ceil(size);
            for (int dx = -radius; dx <= radius; dx++) {
                int dx2 = dx * dx;
                for (int dy = -radius; dy <= radius; dy++) {
                    int dx2dy2 = dx2 + dy * dy;
                    if (dx2dy2 > newR2) continue;
                    for (int dz = -radius; dz <= radius; dz++) {
                        int distSq = dx2dy2 + dz * dz;
                        if (distSq <= newR2 && (refreshInterior || distSq > oldR2)) {
                            this.level.setBreathable(pos.set(cx + dx, cy + dy, cz + dz), true);
                        }
                    }
                }
            }
            this.lastDistributedSize = size;
        } else if (size < prev - 1.0e-6) {
            int radius = Mth.ceil(prev);
            for (int dx = -radius; dx <= radius; dx++) {
                int dx2 = dx * dx;
                for (int dy = -radius; dy <= radius; dy++) {
                    int dx2dy2 = dx2 + dy * dy;
                    if (dx2dy2 > oldR2) continue;
                    for (int dz = -radius; dz <= radius; dz++) {
                        int distSq = dx2dy2 + dz * dz;
                        if (distSq > newR2 && distSq <= oldR2) {
                            this.level.setBreathable(pos.set(cx + dx, cy + dy, cz + dz), this.oxygenWorld);
                        } else if (refreshInterior && distSq <= newR2) {
                            this.level.setBreathable(pos.set(cx + dx, cy + dy, cz + dz), true);
                        }
                    }
                }
            }
            this.lastDistributedSize = size;
        } else if (refreshInterior && size > 0.0) {
            // 1 Hz interior refresh [0, size] without touching blocks outside the bubble
            int radius = Mth.ceil(size);
            for (int dx = -radius; dx <= radius; dx++) {
                int dx2 = dx * dx;
                for (int dy = -radius; dy <= radius; dy++) {
                    int dx2dy2 = dx2 + dy * dy;
                    if (dx2dy2 > newR2) continue;
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx2dy2 + dz * dz <= newR2) {
                            this.level.setBreathable(pos.set(cx + dx, cy + dy, cz + dz), true);
                        }
                    }
                }
            }
        }
    }

    public byte getTargetSize() {
        return this.targetSize;
    }

    public void setTargetSize(byte targetSize) {
        this.targetSize = targetSize;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putByte(Constant.Nbt.MAX_SIZE, this.targetSize);
        tag.putDouble(Constant.Nbt.SIZE, this.size);
        tag.putBoolean(Constant.Nbt.VISIBLE, this.bubbleVisible);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.size = tag.getDouble(Constant.Nbt.SIZE);
        if (this.size < 0) this.size = 0;
        this.targetSize = tag.getByte(Constant.Nbt.MAX_SIZE);
        if (this.targetSize < 1) this.targetSize = 1;
        this.bubbleVisible = tag.getBoolean(Constant.Nbt.VISIBLE);
        this.lastDistributedSize = -1.0;
    }

    public double getSize() {
        return this.size;
    }

    public void setSize(double size) {
        this.size = size;
    }

    public boolean isBubbleVisible() {
        return this.size < 0.0D || this.bubbleVisible;
    }

    public void setBubbleVisible(boolean bubbleVisible) {
        this.bubbleVisible = bubbleVisible;
        this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        return new OxygenBubbleDistributorMenu(syncId, player, this);
    }

    @Override
    public @NotNull CustomPacketPayload createUpdatePayload() {
        return new BubbleUpdatePayload(this.getBlockPos(), this.targetSize, this.size, this.bubbleVisible);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.Provider registryLookup) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, registryLookup);
        this.populateUpdateTag(tag);
        return tag;
    }
}