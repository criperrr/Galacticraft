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
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure Read-Only Station Water Telemetry Monitor ({@code station_water_monitor}).
 * Holds ZERO hidden water reserve of its own — instead scans the connected station structure
 * via a budgeted time-sliced BFS ({@value #BFS_NODES_PER_TICK} blocks/tick) and reports an exact,
 * transparent breakdown across three distinct pools:
 * <ol>
 *   <li><b>Modular Water Tanks</b> ({@link WaterTankBlockEntity} controllers, deduplicated)</li>
 *   <li><b>Water Machines</b> (other connected {@link FluidStorage#SIDED} machines holding/accepting water)</li>
 *   <li><b>Sealed Station Air &amp; Greywater</b> (breathable enclosed air blocks on space stations/airless worlds + crew greywater)</li>
 * </ol>
 */
public class StationWaterMonitorBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L; // 81 droplets = 1 mB
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);
    private static final Direction[] DIRECTIONS = Direction.values();

    public static final int BFS_NODES_PER_TICK = 128;
    public static final int MAX_STATION_SCAN_NODES = 4096;
    public static final int MAX_STATION_RADIUS = 48;
    public static final long RESCAN_INTERVAL_TICKS = 1200L; // 1 minute (60s) background structural rescan
    public static final long HUMIDITY_MB_PER_AIR_BLOCK = 1L; // 1 mB condensable moisture per sealed breathable m^3
    public static final long MAX_GREYWATER_BUFFER_MB = 32_000L;

    private static final Map<ResourceKey<Level>, Set<BlockPos>> ACTIVE_MONITORS = new ConcurrentHashMap<>();

    // Accumulated crew greywater awaiting purification (strictly conserved from real tank usage)
    private long greywaterMb = 0L;

    // Separate real-time breakdown counters
    private int cachedAirBlocks = 0;
    private int cachedTankCount = 0;
    private long cachedTankWaterMb = 0L;
    private long cachedTankDirtyMb = 0L;
    private long cachedTankCapacityMb = 0L;
    private int cachedMachineCount = 0;
    private long cachedMachineWaterMb = 0L;
    private long cachedMachineDirtyMb = 0L;
    private long cachedMachineCapacityMb = 0L;
    private int cachedPipeCount = 0;
    private long cachedPipeWaterMb = 0L;
    private long cachedPipeDirtyMb = 0L;
    private long cachedPipeFlowRateMbPerTick = 0L;

    private final List<FluidNodeEntry> cachedFluidNodes = new ArrayList<>();

    // Budgeted BFS reusable state (zero-GC during ticks)
    private boolean scanning = false;
    private boolean dirtyScanRequested = true;
    private long lastCompletedScanTick = -RESCAN_INTERVAL_TICKS;
    private final LongOpenHashSet bfsVisited = new LongOpenHashSet(512);
    private final LongArrayFIFOQueue bfsQueue = new LongArrayFIFOQueue(512);
    private final BlockPos.MutableBlockPos bfsCursor = new BlockPos.MutableBlockPos();
    private int scanAirCount = 0;
    private int scanPipeCount = 0;
    private long scanMaxPipeFlowMb = 0L;
    private final List<ScannedNode> scanFluidNodes = new ArrayList<>();

    private enum NodeKind {
        MODULAR_TANK,
        MACHINE,
        PIPE
    }

    private record ScannedNode(BlockPos pos, NodeKind kind) {
    }

    private record FluidNodeEntry(BlockPos pos, NodeKind kind, BlockApiCache<Storage<FluidVariant>, Direction> cache) {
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, StationWaterMonitorBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) {
            be.tickServer(serverLevel, pos, state);
        }
    }

    private void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        long gameTime = level.getGameTime();

        // 1. Time-sliced BFS (max 128 blocks/tick -> zero TPS spikes)
        if (!this.scanning && (this.dirtyScanRequested || (gameTime - this.lastCompletedScanTick) >= RESCAN_INTERVAL_TICKS)) {
            beginBudgetedScan();
        }
        if (this.scanning) {
            stepBudgetedScan(level, gameTime);
        }

        // 2. Fast O(tanks + machines) water polling once per second
        if ((gameTime + pos.asLong()) % 20L == 0L) {
            pollCachedNodes(level);
        }

        // 3. Every 40 ticks (2s): crew life support on non-breathable stations draws from real connected tanks -> 96% greywater
        if ((gameTime + pos.asLong()) % 40L == 0L) {
            var bodyHolder = level.galacticraft$getCelestialBody();
            boolean isStation = bodyHolder != null && bodyHolder.value().isSatellite();
            if (isStation && this.greywaterMb < MAX_GREYWATER_BUFFER_MB && this.cachedTankWaterMb > 0L) {
                int crew = 0;
                double radSq = (double) MAX_STATION_RADIUS * MAX_STATION_RADIUS;
                for (ServerPlayer player : level.players()) {
                    if (!player.isSpectator() && player.isAlive() && player.blockPosition().distSqr(pos) <= radSq) {
                        crew++;
                    }
                }
                if (crew > 0) {
                    long drawnMb = drawWaterFromConnectedTanks(level, crew * 5L);
                    if (drawnMb > 0L) {
                        long dirtyGen = Math.max(0L, Math.round(drawnMb * 0.96D));
                        this.greywaterMb = Math.min(MAX_GREYWATER_BUFFER_MB, this.greywaterMb + dirtyGen);
                        this.setChanged();
                    }
                }
            }

            boolean active = getTotalWaterMb() > 0L;
            if (state.getValue(StationWaterMonitorBlock.ACTIVE) != active) {
                level.setBlock(pos, state.setValue(StationWaterMonitorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
            }
        }
    }

    private long drawWaterFromConnectedTanks(ServerLevel level, long requestedMb) {
        long remaining = requestedMb;
        for (FluidNodeEntry entry : this.cachedFluidNodes) {
            if (entry.kind() != NodeKind.MODULAR_TANK || remaining <= 0L || !level.isLoaded(entry.pos())) {
                continue;
            }
            Storage<FluidVariant> storage = findStorage(entry);
            if (storage != null) {
                try (Transaction tx = Transaction.openOuter()) {
                    long extractedDroplets = storage.extract(WATER, remaining * DROPLETS_PER_MB, tx);
                    long extractedMb = extractedDroplets / DROPLETS_PER_MB;
                    if (extractedMb > 0L) {
                        tx.commit();
                        remaining -= extractedMb;
                    }
                }
            }
        }
        return requestedMb - remaining;
    }

    private void beginBudgetedScan() {
        this.scanning = true;
        this.dirtyScanRequested = false;
        this.bfsVisited.clear();
        this.bfsQueue.clear();
        this.scanAirCount = 0;
        this.scanPipeCount = 0;
        this.scanMaxPipeFlowMb = 0L;
        this.scanFluidNodes.clear();

        long startKey = this.worldPosition.asLong();
        this.bfsVisited.add(startKey);
        this.bfsQueue.enqueue(startKey);
    }

    private void stepBudgetedScan(ServerLevel level, long gameTime) {
        int processed = 0;
        int originX = this.worldPosition.getX();
        int originY = this.worldPosition.getY();
        int originZ = this.worldPosition.getZ();

        var bodyHolder = level.galacticraft$getCelestialBody();
        boolean naturallyBreathable = bodyHolder == null
                || (bodyHolder.value().atmosphere() != null && bodyHolder.value().atmosphere().breathable());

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
                if (!naturallyBreathable && level.isBreathable(this.bfsCursor)) {
                    this.scanAirCount++;
                    enqueueNeighbors(originX, originY, originZ, cx, cy, cz);
                }
            } else {
                if (!isSelf && st.hasBlockEntity()) {
                    BlockEntity be = level.getBlockEntity(this.bfsCursor);
                    if (be instanceof WaterTankBlockEntity wt) {
                        if (wt.isController()) {
                            this.scanFluidNodes.add(new ScannedNode(this.bfsCursor.immutable(), NodeKind.MODULAR_TANK));
                        }
                    } else if (be instanceof dev.galacticraft.mod.api.pipe.FluidPipe pipe) {
                        this.scanPipeCount++;
                        long rateMb = Math.max(1L, pipe.getMaxTransferRate() / DROPLETS_PER_MB);
                        if (rateMb > this.scanMaxPipeFlowMb) {
                            this.scanMaxPipeFlowMb = rateMb;
                        }
                        this.scanFluidNodes.add(new ScannedNode(this.bfsCursor.immutable(), NodeKind.PIPE));
                    } else if (!(be instanceof StationWaterMonitorBlockEntity)
                            && hasWaterCapableStorage(level, this.bfsCursor)) {
                        this.scanFluidNodes.add(new ScannedNode(this.bfsCursor.immutable(), NodeKind.MACHINE));
                    }
                }
                enqueueNeighbors(originX, originY, originZ, cx, cy, cz);
            }
        }

        if (this.bfsQueue.isEmpty() || this.bfsVisited.size() >= MAX_STATION_SCAN_NODES) {
            finalizeBudgetedScan(level, gameTime);
        }
    }

    private boolean hasWaterCapableStorage(ServerLevel level, BlockPos pos) {
        Storage<FluidVariant> st = FluidStorage.SIDED.find(level, pos, null);
        if (st != null && containsOrAcceptsWater(st)) {
            return true;
        }
        for (Direction dir : DIRECTIONS) {
            st = FluidStorage.SIDED.find(level, pos, dir);
            if (st != null && containsOrAcceptsWater(st)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsOrAcceptsWater(Storage<FluidVariant> storage) {
        for (StorageView<FluidVariant> view : storage) {
            if (view.getResource().isOf(Fluids.WATER)) {
                return true;
            }
        }
        try (Transaction tx = Transaction.openOuter()) {
            // Do not commit tx -> pure simulation that automatically aborts on close
            return storage.insert(WATER, DROPLETS_PER_MB, tx) > 0L;
        }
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
        this.cachedPipeCount = this.scanPipeCount;
        this.cachedPipeFlowRateMbPerTick = this.scanMaxPipeFlowMb;
        this.cachedFluidNodes.clear();
        for (ScannedNode node : this.scanFluidNodes) {
            this.cachedFluidNodes.add(new FluidNodeEntry(node.pos(), node.kind(),
                    BlockApiCache.create(FluidStorage.SIDED, level, node.pos())));
        }
        pollCachedNodes(level);
        this.setChanged();
    }

    private @Nullable Storage<FluidVariant> findStorage(FluidNodeEntry entry) {
        Storage<FluidVariant> st = entry.cache().find(null);
        if (st != null) {
            return st;
        }
        for (Direction dir : DIRECTIONS) {
            st = entry.cache().find(dir);
            if (st != null) {
                return st;
            }
        }
        return null;
    }

    private static boolean isDirtyWaterFluid(FluidVariant variant) {
        return variant.isOf(dev.galacticraft.mod.content.GCFluids.SULFURIC_ACID);
    }

    private void pollCachedNodes(ServerLevel level) {
        int tankCount = 0;
        long tankCleanDroplets = 0L;
        long tankDirtyDroplets = 0L;
        long tankCapDroplets = 0L;
        int machineCount = 0;
        long machineCleanDroplets = 0L;
        long machineDirtyDroplets = 0L;
        long machineCapDroplets = 0L;
        int pipeCount = 0;
        long pipeCleanDroplets = 0L;
        long pipeDirtyDroplets = 0L;
        boolean foundMissing = false;

        for (FluidNodeEntry entry : this.cachedFluidNodes) {
            if (!level.isLoaded(entry.pos())) {
                continue;
            }
            if (entry.kind() == NodeKind.MODULAR_TANK) {
                if (!(level.getBlockEntity(entry.pos()) instanceof WaterTankBlockEntity wt) || !wt.isController()) {
                    foundMissing = true;
                    continue;
                }
                tankCount++;
                tankCleanDroplets += wt.getStoredWaterMb() * DROPLETS_PER_MB;
                tankCapDroplets += wt.getTotalCapacityMb() * DROPLETS_PER_MB;
            } else if (entry.kind() == NodeKind.PIPE) {
                if (!(level.getBlockEntity(entry.pos()) instanceof dev.galacticraft.mod.api.pipe.FluidPipe pipe)) {
                    foundMissing = true;
                    continue;
                }
                pipeCount++;
                Storage<FluidVariant> st = pipe.getInsertable();
                if (st != null) {
                    for (StorageView<FluidVariant> view : st) {
                        if (view.getResource().isOf(Fluids.WATER)) {
                            pipeCleanDroplets += view.getAmount();
                        } else if (isDirtyWaterFluid(view.getResource())) {
                            pipeDirtyDroplets += view.getAmount();
                        }
                    }
                }
            } else {
                Storage<FluidVariant> storage = findStorage(entry);
                if (storage == null) {
                    foundMissing = true;
                    continue;
                }
                long nodeClean = 0L;
                long nodeDirty = 0L;
                long nodeCap = 0L;
                for (StorageView<FluidVariant> view : storage) {
                    if (view.getResource().isOf(Fluids.WATER)) {
                        nodeClean += view.getAmount();
                        nodeCap += view.getCapacity();
                    } else if (isDirtyWaterFluid(view.getResource())) {
                        nodeDirty += view.getAmount();
                        nodeCap += view.getCapacity();
                    }
                }
                if (nodeCap == 0L) {
                    for (StorageView<FluidVariant> view : storage) {
                        if (view.isResourceBlank()) {
                            nodeCap += view.getCapacity();
                            break;
                        }
                    }
                }
                machineCount++;
                machineCleanDroplets += nodeClean;
                machineDirtyDroplets += nodeDirty;
                machineCapDroplets += nodeCap;
            }
        }

        if (foundMissing) {
            this.dirtyScanRequested = true;
        }
        this.cachedTankCount = tankCount;
        this.cachedTankWaterMb = tankCleanDroplets / DROPLETS_PER_MB;
        this.cachedTankDirtyMb = tankDirtyDroplets / DROPLETS_PER_MB;
        this.cachedTankCapacityMb = tankCapDroplets / DROPLETS_PER_MB;
        this.cachedMachineCount = machineCount;
        this.cachedMachineWaterMb = machineCleanDroplets / DROPLETS_PER_MB;
        this.cachedMachineDirtyMb = machineDirtyDroplets / DROPLETS_PER_MB;
        this.cachedMachineCapacityMb = machineCapDroplets / DROPLETS_PER_MB;
        this.cachedPipeCount = pipeCount;
        this.cachedPipeWaterMb = pipeCleanDroplets / DROPLETS_PER_MB;
        this.cachedPipeDirtyMb = pipeDirtyDroplets / DROPLETS_PER_MB;
    }

    /**
     * Consumes real crew greywater for purification by {@link WaterPurifierBlockEntity}.
     * Returns the clean water mB recovered (caller inserts it into its own tank / pipes).
     * Strictly zero if {@code greywaterMb == 0}.
     */
    public long consumeGreywaterForRecycling(long maxConsumeMb, double recoveryEfficiency) {
        if (maxConsumeMb <= 0L || this.greywaterMb <= 0L) {
            return 0L;
        }
        long consumed = Math.min(maxConsumeMb, this.greywaterMb);
        double eff = Math.max(0.5D, Math.min(0.99D, recoveryEfficiency));
        long recovered = Math.max(1L, Math.min(consumed, Math.round(consumed * eff)));
        this.greywaterMb -= consumed;
        this.setChanged();
        return recovered;
    }

    public long getAirHumidityMb() {
        return this.cachedAirBlocks * HUMIDITY_MB_PER_AIR_BLOCK;
    }

    public long getRecyclableDirtyWaterMb() {
        return this.greywaterMb;
    }

    public long getDirtyWaterMb() {
        return this.cachedTankDirtyMb + this.cachedMachineDirtyMb + this.cachedPipeDirtyMb + this.greywaterMb + getAirHumidityMb();
    }

    public long getTankWaterMb() {
        return this.cachedTankWaterMb;
    }

    public long getTankDirtyMb() {
        return this.cachedTankDirtyMb;
    }

    public long getTankCapacityMb() {
        return this.cachedTankCapacityMb;
    }

    public long getMachineWaterMb() {
        return this.cachedMachineWaterMb;
    }

    public long getMachineDirtyMb() {
        return this.cachedMachineDirtyMb;
    }

    public long getMachineCapacityMb() {
        return this.cachedMachineCapacityMb;
    }

    public long getUsableWaterMb() {
        // Pure reader: strictly equals Tanks + Machines + Pipes clean water (zero hidden internal reserve!)
        return this.cachedTankWaterMb + this.cachedMachineWaterMb + this.cachedPipeWaterMb;
    }

    public int getCachedPipeCount() {
        return this.cachedPipeCount;
    }

    public long getPipeWaterMb() {
        return this.cachedPipeWaterMb;
    }

    public long getPipeDirtyMb() {
        return this.cachedPipeDirtyMb;
    }

    public long getPipeFlowRateMbPerTick() {
        return this.cachedPipeFlowRateMbPerTick;
    }

    public long getTotalWaterMb() {
        return getUsableWaterMb() + getDirtyWaterMb();
    }

    public long getMaxCapacityMb() {
        return Math.max(1_000L, this.cachedTankCapacityMb + this.cachedMachineCapacityMb + getAirHumidityMb());
    }

    public int getCachedAirBlocks() {
        return this.cachedAirBlocks;
    }

    public int getCachedTankCount() {
        return this.cachedTankCount;
    }

    public int getCachedMachineCount() {
        return this.cachedMachineCount;
    }

    public boolean isScanning() {
        return this.scanning || this.dirtyScanRequested;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putLong("greywater_mb", this.greywaterMb);
        tag.putInt("cached_air_blocks", this.cachedAirBlocks);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.greywaterMb = Math.max(0L, Math.min(MAX_GREYWATER_BUFFER_MB, tag.getLong("greywater_mb")));
        this.cachedAirBlocks = Math.max(0, tag.getInt("cached_air_blocks"));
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
        // Keep 5-second debounce on opening console
        if (this.level != null && (this.level.getGameTime() - this.lastCompletedScanTick) > 100L) {
            this.dirtyScanRequested = true;
        }
        return new StationWaterMonitorMenu(syncId, inv, this);
    }
}
