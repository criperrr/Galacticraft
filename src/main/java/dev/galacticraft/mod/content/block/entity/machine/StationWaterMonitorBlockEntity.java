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

import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.machine.StationWaterMonitorBlock;
import dev.galacticraft.mod.screen.StationWaterMonitorMenu;
import dev.galacticraft.mod.world.station.StationWaterSavedData;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;

/**
 * BlockEntity for the Station Water Reservoir &amp; Monitor ({@code station_water_monitor}).
 * Connects pipes and buckets to the per-dimension conserved {@link StationWaterSavedData},
 * simulates crew life-support water consumption (converting usable water into dirty greywater),
 * and feeds real-time telemetry to {@link StationWaterMonitorMenu}.
 */
public class StationWaterMonitorBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L; // 81 droplets = 1 mB

    private final StationFluidView fluidStorage = new StationFluidView();

    public StationWaterMonitorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.STATION_WATER_MONITOR, pos, state);
    }

    public Storage<FluidVariant> getFluidStorage() {
        return this.fluidStorage;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StationWaterMonitorBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long gameTime = serverLevel.getGameTime();
        if ((gameTime + pos.asLong()) % 40L != 0L) {
            return;
        }

        StationWaterSavedData data = StationWaterSavedData.get(serverLevel);
        // Simulate realistic crew life-support water draw every 2 seconds when players are present in the station/habitat
        int activeCrew = 0;
        for (ServerPlayer player : serverLevel.players()) {
            if (!player.isSpectator() && player.isAlive()) {
                activeCrew++;
            }
        }
        if (activeCrew > 0 && data.getUsableWaterMb() > 0L) {
            // 5 mB per crew member every 2 seconds -> converts 96% to dirtyWaterMb (zero free water!)
            data.consumeForLifeSupport(activeCrew * 5L);
        }

        boolean active = data.getTotalWaterMb() > 0L;
        if (state.getValue(StationWaterMonitorBlock.ACTIVE) != active) {
            serverLevel.setBlock(pos, state.setValue(StationWaterMonitorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    public boolean handleBucketInteraction(Player player, InteractionHand hand, ItemStack stack) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }
        StationWaterSavedData data = StationWaterSavedData.get(serverLevel);
        if (stack.is(Items.WATER_BUCKET)) {
            if (data.getFreeSpaceMb() >= 1000L) {
                data.insertUsableWater(1000L);
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                serverLevel.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.literal(String.format(
                        "Station Reservoir +1,000 mB | Total: %d mB (Usable: %d | Dirty: %d)",
                        data.getTotalWaterMb(), data.getUsableWaterMb(), data.getDirtyWaterMb())), true);
                return true;
            }
            player.displayClientMessage(Component.literal("Station Water Reservoir is full!"), true);
            return true;
        }
        if (stack.is(Items.BUCKET)) {
            if (data.getUsableWaterMb() >= 1000L) {
                data.extractUsableWater(1000L);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                    ItemStack filled = new ItemStack(Items.WATER_BUCKET);
                    if (stack.isEmpty()) {
                        player.setItemInHand(hand, filled);
                    } else if (!player.getInventory().add(filled)) {
                        player.drop(filled, false);
                    }
                }
                serverLevel.playSound(null, this.worldPosition, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.literal(String.format(
                        "Withdrew 1,000 mB | Usable: %d mB | Dirty: %d mB",
                        data.getUsableWaterMb(), data.getDirtyWaterMb())), true);
                return true;
            }
            player.displayClientMessage(Component.literal("Not enough usable water in Station Reservoir (< 1,000 mB)."), true);
            return true;
        }
        return false;
    }

    public long getUsableWaterMb() {
        return this.level instanceof ServerLevel sl ? StationWaterSavedData.get(sl).getUsableWaterMb() : 0L;
    }

    public long getDirtyWaterMb() {
        return this.level instanceof ServerLevel sl ? StationWaterSavedData.get(sl).getDirtyWaterMb() : 0L;
    }

    public long getTotalWaterMb() {
        return this.level instanceof ServerLevel sl ? StationWaterSavedData.get(sl).getTotalWaterMb() : 0L;
    }

    public long getMaxCapacityMb() {
        return this.level instanceof ServerLevel sl ? StationWaterSavedData.get(sl).getMaxCapacityMb() : StationWaterSavedData.DEFAULT_MAX_CAPACITY_MB;
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.galacticraft.station_water_monitor");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new StationWaterMonitorMenu(syncId, inv, this);
    }

    /**
     * Transaction-safe Fabric Transfer API wrapper exposing the station's usable water pool
     * to fluid pipes and pumps (inserting water adds to usableWaterMb; extracting draws from usableWaterMb).
     */
    private final class StationFluidView extends SnapshotParticipant<Long> implements SingleSlotStorage<FluidVariant> {
        private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

        @Override
        protected Long createSnapshot() {
            return getUsableWaterMb();
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            // Rollback handled via delta against saved data
            if (StationWaterMonitorBlockEntity.this.level instanceof ServerLevel sl) {
                StationWaterSavedData data = StationWaterSavedData.get(sl);
                long current = data.getUsableWaterMb();
                if (current > snapshot) {
                    data.extractUsableWater(current - snapshot);
                } else if (current < snapshot) {
                    data.insertUsableWater(snapshot - current);
                }
            }
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!WATER.equals(resource) || !(StationWaterMonitorBlockEntity.this.level instanceof ServerLevel sl)) {
                return 0L;
            }
            long mb = maxAmount / DROPLETS_PER_MB;
            if (mb <= 0L) {
                return 0L;
            }
            updateSnapshots(transaction);
            long insertedMb = StationWaterSavedData.get(sl).insertUsableWater(mb);
            return insertedMb * DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!WATER.equals(resource) || !(StationWaterMonitorBlockEntity.this.level instanceof ServerLevel sl)) {
                return 0L;
            }
            long mb = maxAmount / DROPLETS_PER_MB;
            if (mb <= 0L) {
                return 0L;
            }
            updateSnapshots(transaction);
            long extractedMb = StationWaterSavedData.get(sl).extractUsableWater(mb);
            return extractedMb * DROPLETS_PER_MB;
        }

        @Override
        public boolean isResourceBlank() {
            return getUsableWaterMb() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return WATER;
        }

        @Override
        public long getAmount() {
            return getUsableWaterMb() * DROPLETS_PER_MB;
        }

        @Override
        public long getCapacity() {
            return getMaxCapacityMb() * DROPLETS_PER_MB;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return List.<StorageView<FluidVariant>>of(this).iterator();
        }
    }
}
