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
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-Station Water Reservoir &amp; ECLSS Monitor ({@code station_water_monitor}).
 * <p>
 * Detects the connected station structure via a low-overhead <b>time-sliced (budgeted) BFS</b>
 * ({@value #BFS_NODES_PER_TICK} blocks/tick using FastUtil primitive collections and a single
 * reusable {@link BlockPos.MutableBlockPos}):
 * <ul>
 *   <li>Counts real breathable/sealed air blocks inside the connected station to compute physical
 *       atmospheric humidity capacity ({@value #HUMIDITY_MB_PER_AIR_BLOCK} mB per air block).</li>
 *   <li>Indexes connected water tanks/machines ({@link FluidStorage#SIDED}) and polls ONLY those
 *       cached positions once per second via {@link BlockApiCache} (O(tanks) instead of rescanning).</li>
 *   <li>Tracks conserved internal reserve + tank water (Usable) and atmospheric/greywater condensate
 *       (Dirty) with strict mass conservation — zero infinite water farming.</li>
 * </ul>
 */
public class StationWaterMonitorBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L; // 81 droplets = 1 mB
    private static final Direction[] DIRECTIONS = Direction.values();

    public static final long LOCAL_RESERVE_CAPACITY_MB = 16_000L;
    public static final int BFS_NODES_PER_TICK = 128;
    public static final int MAX_STATION_SCAN_NODES = 4096;
    public static final int MAX_STATION_RADIUS = 48;
    public static final long RESCAN_INTERVAL_TICKS = 1200L; // 1 minute (60s) between background structural rescans
    public static final long HUMIDITY_MB_PER_AIR_BLOCK = 1L; // 1 mB condensable moisture per sealed breathable m^3 (realistic!)

    // Lightweight per-dimension index of loaded StationWaterMonitors so WaterPurifiers find their station in O(1)
    private static final Map<ResourceKey<Level>, Set<BlockPos>> ACTIVE_MONITORS = new ConcurrentHashMap<>();

    // Local conserved reservoir + greywater/humidity pool for THIS connected station
    private long localReserveMb = 0L;
    private long dirtyWaterMb = 0L;

    // Cached structural scan metrics (updated incrementally by time-sliced BFS)
    private int cachedAirBlocks = 0;
    private int cachedTankCount = 0;
    private long cachedTankWaterMb = 0L;
    private long cachedTankCapacityMb = LOCAL_RESERVE_CAPACITY_MB;
    private final List<TankEntry> cachedTanks = new ArrayList<>();

    // Budgeted BFS state (reused across rescans for near-zero GC pressure)
    private boolean scanning = false;
    private boolean dirtyScanRequested = true;
    private long lastCompletedScanTick = -RESCAN_INTERVAL_TICKS;
    private final LongOpenHashSet bfsVisited = new LongOpenHashSet(512);
    private final LongArrayFIFOQueue bfsQueue = new LongArrayFIFOQueue(512);
    private final BlockPos.MutableBlockPos bfsCursor = new BlockPos.MutableBlockPos();
    private int scanAirCount = 0;
    private final List<BlockPos> scanTankPositions = new ArrayList<>();

    private final StationFluidView fluidStorage = new StationFluidView();

    private record TankEntry(BlockPos pos, BlockApiCache<Storage<FluidVariant>, Direction> cache) {
    }

    public StationWaterMonitorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.STATION_WATER_MONITOR, pos, state);
    }

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        if (!level.isClientSide) {
            ACTIVE_MONITORS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(this.worldPosition.immutable());
            this.dirtyScanRequested = true;
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && !this.level.isClientSide) {
            Set<BlockPos> set = ACTIVE_MONITORS.get(this.level.dimension());
            if (set != null) {
                set.remove(this.worldPosition);
            }
        }
    }

    /**
     * Finds the nearest loaded {@link StationWaterMonitorBlockEntity} within connected station range
     * ({@value #MAX_STATION_RADIUS} blocks) in the given dimension.
     */
    public static @Nullable StationWaterMonitorBlockEntity findNearestMonitor(ServerLevel level, BlockPos from) {
        Set<BlockPos> positions = ACTIVE_MONITORS.get(level.dimension());
        if (positions == null || positions.isEmpty()) {
            return null;
        }
        double bestDistSq = (double) MAX_STATION_RADIUS * MAX_STATION_RADIUS;
        StationWaterMonitorBlockEntity best = null;
        for (BlockPos pos : positions) {
            double dSq = pos.distSqr(from);
            if (dSq <= bestDistSq && level.isLoaded(pos)
                    && level.getBlockEntity(pos) instanceof StationWaterMonitorBlockEntity monitor) {
                bestDistSq = dSq;
                best = monitor;
            }
        }
        return best;
    }

    public Storage<FluidVariant> getFluidStorage() {
        return this.fluidStorage;
    }

    public void requestRescan() {
        this.dirtyScanRequested = true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StationWaterMonitorBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) {
            be.tickServer(serverLevel, pos, state);
        }
    }

    private void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        long gameTime = level.getGameTime();

        // 1. Start or advance time-sliced BFS (max 128 blocks/tick -> negligible TPS impact)
        if (!this.scanning && (this.dirtyScanRequested || (gameTime - this.lastCompletedScanTick) >= RESCAN_INTERVAL_TICKS)) {
            beginBudgetedScan();
        }
        if (this.scanning) {
            stepBudgetedScan(level, gameTime);
        }

        // 2. Fast O(tanks) water polling once per second (every 20 ticks, staggered by pos)
        if ((gameTime + pos.asLong()) % 20L == 0L) {
            pollCachedTanks(level);
        }

        // 3. Every 40 ticks (2s): crew life-support water consumption converts Usable -> Dirty (96% conservation)
        if ((gameTime + pos.asLong()) % 40L == 0L) {
            int crewInStation = 0;
            double radSq = (double) MAX_STATION_RADIUS * MAX_STATION_RADIUS;
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.isAlive() && player.blockPosition().distSqr(pos) <= radSq) {
                    crewInStation++;
                }
            }
            if (crewInStation > 0 && this.localReserveMb > 0L) {
                long used = Math.min(crewInStation * 5L, this.localReserveMb);
                this.localReserveMb -= used;
                long dirtyCap = getMaxDirtyCapacityMb();
                long generatedDirty = Math.max(0L, Math.round(used * 0.96D));
                this.dirtyWaterMb = Math.min(dirtyCap, this.dirtyWaterMb + generatedDirty);
                this.setChanged();
            }

            boolean active = getTotalWaterMb() > 0L;
            if (state.getValue(StationWaterMonitorBlock.ACTIVE) != active) {
                level.setBlock(pos, state.setValue(StationWaterMonitorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
            }
        }
    }

    private void beginBudgetedScan() {
        this.scanning = true;
        this.dirtyScanRequested = false;
        this.bfsVisited.clear();
        this.bfsQueue.clear();
        this.scanAirCount = 0;
        this.scanTankPositions.clear();

        long startKey = this.worldPosition.asLong();
        this.bfsVisited.add(startKey);
        this.bfsQueue.enqueue(startKey);
    }

    private void stepBudgetedScan(ServerLevel level, long gameTime) {
        int processed = 0;
        int originX = this.worldPosition.getX();
        int originY = this.worldPosition.getY();
        int originZ = this.worldPosition.getZ();

        while (!this.bfsQueue.isEmpty() && processed < BFS_NODES_PER_TICK && this.bfsVisited.size() < MAX_STATION_SCAN_NODES) {
            long packed = this.bfsQueue.dequeueLong();
            int cx = BlockPos.getX(packed);
            int cy = BlockPos.getY(packed);
            int cz = BlockPos.getZ(packed);
            this.bfsCursor.set(cx, cy, cz);
            processed++;

            if (!level.isLoaded(this.bfsCursor)) {
                continue;
            }

            BlockState st = level.getBlockState(this.bfsCursor);
            boolean isSelf = (cx == originX && cy == originY && cz == originZ);
            boolean isAirLike = st.isAir() || st.getCollisionShape(level, this.bfsCursor).isEmpty();

            if (isAirLike) {
                // Only count sealed habitat air blocks on naturally non-breathable worlds (Space Stations, Moon, Mars, etc.)
                // so open-sky Overworld air is never counted as enclosed station air
                var bodyHolder = level.galacticraft$getCelestialBody();
                boolean naturallyBreathable = bodyHolder == null
                        || (bodyHolder.value().atmosphere() != null && bodyHolder.value().atmosphere().breathable());
                if (!naturallyBreathable && level.isBreathable(this.bfsCursor)) {
                    this.scanAirCount++;
                    // Propagate through connected breathable interior air blocks
                    enqueueNeighbors(originX, originY, originZ, cx, cy, cz);
                }
            } else {
                // Solid structural block / machine / pipe connected to the station
                if (!isSelf && st.hasBlockEntity()) {
                    // For multiblock WaterTank, index ONLY the controller so a 3x3x7 tank is never double-counted
                    if (level.getBlockEntity(this.bfsCursor) instanceof WaterTankBlockEntity wt && !wt.isController()) {
                        enqueueNeighbors(originX, originY, originZ, cx, cy, cz);
                        continue;
                    }
                    // Check if this block exposes fluid storage (potential water tank/machine)
                    if (FluidStorage.SIDED.find(level, this.bfsCursor, null) != null
                            || hasAnySidedFluid(level, this.bfsCursor)) {
                        this.scanTankPositions.add(this.bfsCursor.immutable());
                    }
                }
                enqueueNeighbors(originX, originY, originZ, cx, cy, cz);
            }
        }

        if (this.bfsQueue.isEmpty() || this.bfsVisited.size() >= MAX_STATION_SCAN_NODES) {
            finalizeBudgetedScan(level, gameTime);
        }
    }

    private boolean hasAnySidedFluid(ServerLevel level, BlockPos pos) {
        for (Direction dir : DIRECTIONS) {
            if (FluidStorage.SIDED.find(level, pos, dir) != null) {
                return true;
            }
        }
        return false;
    }

    private void enqueueNeighbors(int ox, int oy, int oz, int cx, int cy, int cz) {
        for (Direction dir : DIRECTIONS) {
            int nx = cx + dir.getStepX();
            int ny = cy + dir.getStepY();
            int nz = cz + dir.getStepZ();
            if (Math.abs(nx - ox) > MAX_STATION_RADIUS
                    || Math.abs(ny - oy) > MAX_STATION_RADIUS
                    || Math.abs(nz - oz) > MAX_STATION_RADIUS) {
                continue;
            }
            long nKey = BlockPos.asLong(nx, ny, nz);
            if (this.bfsVisited.add(nKey)) {
                this.bfsQueue.enqueue(nKey);
            }
        }
    }

    private void finalizeBudgetedScan(ServerLevel level, long gameTime) {
        this.scanning = false;
        this.lastCompletedScanTick = gameTime;
        this.cachedAirBlocks = this.scanAirCount;
        this.cachedTanks.clear();
        for (BlockPos tankPos : this.scanTankPositions) {
            this.cachedTanks.add(new TankEntry(tankPos, BlockApiCache.create(FluidStorage.SIDED, level, tankPos)));
        }
        this.cachedTankCount = this.cachedTanks.size();
        // Clamp dirty water to physical atmospheric + greywater capacity
        long maxDirty = getMaxDirtyCapacityMb();
        if (this.dirtyWaterMb > maxDirty) {
            this.dirtyWaterMb = maxDirty;
        }
        pollCachedTanks(level);
        this.setChanged();
    }

    private void pollCachedTanks(ServerLevel level) {
        long externalWaterDroplets = 0L;
        long externalCapDroplets = 0L;
        boolean foundMissingTank = false;

        for (TankEntry entry : this.cachedTanks) {
            if (!level.isLoaded(entry.pos())) {
                continue;
            }
            if (level.getBlockEntity(entry.pos()) instanceof WaterTankBlockEntity wt && !wt.isController()) {
                foundMissingTank = true;
                continue;
            }
            Storage<FluidVariant> storage = entry.cache().find(null);
            if (storage == null) {
                for (Direction dir : DIRECTIONS) {
                    storage = entry.cache().find(dir);
                    if (storage != null) {
                        break;
                    }
                }
            }
            if (storage == null) {
                foundMissingTank = true;
                continue;
            }
            for (StorageView<FluidVariant> view : storage) {
                FluidVariant res = view.getResource();
                if (res.isOf(Fluids.WATER)) {
                    externalWaterDroplets += view.getAmount();
                    externalCapDroplets += view.getCapacity();
                } else if (view.isResourceBlank()) {
                    externalCapDroplets += view.getCapacity();
                }
            }
        }

        if (foundMissingTank) {
            this.dirtyScanRequested = true;
        }
        this.cachedTankWaterMb = externalWaterDroplets / DROPLETS_PER_MB;
        this.cachedTankCapacityMb = LOCAL_RESERVE_CAPACITY_MB + (externalCapDroplets / DROPLETS_PER_MB);
    }

    /**
     * Physical upper bound of recoverable dirty/air-humidity water for this connected station:
     * proportional to the real number of connected breathable air blocks + reserve greywater buffer.
     */
    public long getMaxDirtyCapacityMb() {
        return Math.max(LOCAL_RESERVE_CAPACITY_MB / 2L, this.cachedAirBlocks * HUMIDITY_MB_PER_AIR_BLOCK + LOCAL_RESERVE_CAPACITY_MB / 2L);
    }

    /**
     * Atmospheric vapor currently suspended in the station's breathable air blocks (read-only physical baseline).
     */
    public long getAirHumidityMb() {
        return this.cachedAirBlocks * HUMIDITY_MB_PER_AIR_BLOCK;
    }

    /**
     * Recycles real dirty water from THIS connected station back into clean local reserve.
     * Strictly conserves mass: returns 0 if {@code dirtyWaterMb == 0}.
     */
    public long recycleDirtyWater(long maxConsumeMb, double recoveryEfficiency) {
        if (maxConsumeMb <= 0L || this.dirtyWaterMb <= 0L) {
            return 0L;
        }
        long consumed = Math.min(maxConsumeMb, this.dirtyWaterMb);
        double eff = Math.max(0.5D, Math.min(0.99D, recoveryEfficiency));
        long recovered = Math.max(1L, Math.min(consumed, Math.round(consumed * eff)));
        long free = Math.max(0L, LOCAL_RESERVE_CAPACITY_MB - this.localReserveMb);
        long actualRecovered = Math.min(recovered, free);
        if (actualRecovered <= 0L) {
            return 0L;
        }
        this.dirtyWaterMb -= consumed;
        this.localReserveMb += actualRecovered;
        this.setChanged();
        return actualRecovered;
    }

    public boolean handleBucketInteraction(Player player, InteractionHand hand, ItemStack stack) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            if (LOCAL_RESERVE_CAPACITY_MB - this.localReserveMb >= 1000L) {
                this.localReserveMb += 1000L;
                this.setChanged();
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                serverLevel.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.literal(String.format(
                        "Station Reservoir +1,000 mB | Total: %d mB (Usable: %d | Dirty: %d | Air: %d blk)",
                        getTotalWaterMb(), getUsableWaterMb(), getDirtyWaterMb(), this.cachedAirBlocks)), true);
                return true;
            }
            player.displayClientMessage(Component.literal("Station Water Reservoir is full!"), true);
            return true;
        }
        if (stack.is(Items.BUCKET)) {
            if (this.localReserveMb >= 1000L) {
                this.localReserveMb -= 1000L;
                this.setChanged();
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
                        getUsableWaterMb(), getDirtyWaterMb())), true);
                return true;
            }
            player.displayClientMessage(Component.literal("Not enough usable water in local reserve (< 1,000 mB)."), true);
            return true;
        }
        return false;
    }

    public long getUsableWaterMb() {
        return this.localReserveMb + this.cachedTankWaterMb;
    }

    public long getDirtyWaterMb() {
        return this.dirtyWaterMb + getAirHumidityMb();
    }

    public long getRecyclableDirtyWaterMb() {
        return this.dirtyWaterMb;
    }

    public long getTotalWaterMb() {
        // Strict mathematical identity: TOTAL == USABLE + DIRTY (always adds up 100% accurately!)
        return getUsableWaterMb() + getDirtyWaterMb();
    }

    public long getMaxCapacityMb() {
        return Math.max(LOCAL_RESERVE_CAPACITY_MB, this.cachedTankCapacityMb + getAirHumidityMb());
    }

    public int getCachedAirBlocks() {
        return this.cachedAirBlocks;
    }

    public int getCachedTankCount() {
        return this.cachedTankCount;
    }

    public boolean isScanning() {
        return this.scanning || this.dirtyScanRequested;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putLong("local_reserve_mb", this.localReserveMb);
        tag.putLong("dirty_water_mb", this.dirtyWaterMb);
        tag.putInt("cached_air_blocks", this.cachedAirBlocks);
        tag.putInt("cached_tank_count", this.cachedTankCount);
        tag.putLong("cached_tank_water_mb", this.cachedTankWaterMb);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.localReserveMb = Math.max(0L, Math.min(LOCAL_RESERVE_CAPACITY_MB, tag.getLong("local_reserve_mb")));
        this.dirtyWaterMb = Math.max(0L, tag.getLong("dirty_water_mb"));
        this.cachedAirBlocks = Math.max(0, tag.getInt("cached_air_blocks"));
        this.cachedTankCount = Math.max(0, tag.getInt("cached_tank_count"));
        this.cachedTankWaterMb = Math.max(0L, tag.getLong("cached_tank_water_mb"));
        this.dirtyScanRequested = true;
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
        // Trigger a fresh budgeted scan when player opens the console if scan is > 5 seconds old
        if (this.level != null && (this.level.getGameTime() - this.lastCompletedScanTick) > 100L) {
            this.dirtyScanRequested = true;
        }
        return new StationWaterMonitorMenu(syncId, inv, this);
    }

    /**
     * Transaction-safe Fabric Transfer API view exposing the monitor's local water reserve.
     */
    private final class StationFluidView extends SnapshotParticipant<Long> implements SingleSlotStorage<FluidVariant> {
        private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

        @Override
        protected Long createSnapshot() {
            return StationWaterMonitorBlockEntity.this.localReserveMb;
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            StationWaterMonitorBlockEntity.this.localReserveMb = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            StationWaterMonitorBlockEntity.this.setChanged();
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!WATER.equals(resource)) {
                return 0L;
            }
            long mb = maxAmount / DROPLETS_PER_MB;
            if (mb <= 0L) {
                return 0L;
            }
            long free = Math.max(0L, LOCAL_RESERVE_CAPACITY_MB - StationWaterMonitorBlockEntity.this.localReserveMb);
            long accepted = Math.min(mb, free);
            if (accepted > 0L) {
                updateSnapshots(transaction);
                StationWaterMonitorBlockEntity.this.localReserveMb += accepted;
            }
            return accepted * DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!WATER.equals(resource)) {
                return 0L;
            }
            long mb = maxAmount / DROPLETS_PER_MB;
            if (mb <= 0L) {
                return 0L;
            }
            long extracted = Math.min(mb, StationWaterMonitorBlockEntity.this.localReserveMb);
            if (extracted > 0L) {
                updateSnapshots(transaction);
                StationWaterMonitorBlockEntity.this.localReserveMb -= extracted;
            }
            return extracted * DROPLETS_PER_MB;
        }

        @Override
        public boolean isResourceBlank() {
            return StationWaterMonitorBlockEntity.this.localReserveMb <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return WATER;
        }

        @Override
        public long getAmount() {
            return StationWaterMonitorBlockEntity.this.localReserveMb * DROPLETS_PER_MB;
        }

        @Override
        public long getCapacity() {
            return LOCAL_RESERVE_CAPACITY_MB * DROPLETS_PER_MB;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return Collections.<StorageView<FluidVariant>>singletonList(this).iterator();
        }
    }
}
