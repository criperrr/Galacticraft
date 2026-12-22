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

package dev.galacticraft.mod.atmosphere;

import dev.galacticraft.api.atmosphere.AtmosphereEvents;
import dev.galacticraft.api.atmosphere.AtmosphereState;
import dev.galacticraft.api.atmosphere.RoomSnapshot;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.environment.PlanetaryHazardProfiles;
import dev.galacticraft.mod.machine.SealerManager;
import dev.galacticraft.mod.network.s2c.RoomStateSyncPayload;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.shorts.Short2IntOpenHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Persistent, event-driven room atmosphere simulation engine (ADR-002 / ADR-003 / ADR-006).
 * <p>
 * Tracks enclosed rooms with conserved air mass ({@code n} in AU), O(1) chunk-section interior
 * and shell indices, 4 Hz equilibrium-clamped physics, room-to-room equalization/merging,
 * external planetary atmosphere contamination (Venus), BitSet hysteresis, and listener callbacks.
 */
public final class RoomRegistry {
    public static final int PHYSICS_TICK_INTERVAL = 5; // 4 Hz
    public static final double PHYSICS_DT_SECONDS = 0.25;
    public static final int REBUILD_NODE_BUDGET_PER_TICK = 256;
    public static final long ROOM_MERGE_DELAY_TICKS = 200L; // 10 s
    public static final long SEALED_SYNC_INTERVAL_TICKS = 100L; // 0.2 Hz
    public static final double PLAYER_SYNC_MARGIN = 24.0;
    public static final double DECOMPRESSION_IMPULSE_RADIUS = 4.0;
    public static final long DECOMPRESSION_IMPULSE_WINDOW_TICKS = 40L; // 2 s

    private static final Direction[] DIRECTIONS = Direction.values();

    @FunctionalInterface
    public interface RoomBlockListener {
        void onRoomUpdated(@Nullable RoomRecord room);
    }

    private static final class PendingRebuild {
        final int roomId;
        final LongOpenHashSet visitedInterior = new LongOpenHashSet();
        final LongOpenHashSet visitedShell = new LongOpenHashSet();
        final LongOpenHashSet foundSealers = new LongOpenHashSet(4);
        final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        final int searchCap;
        final boolean dissolveOnFail;
        boolean failed = false;

        PendingRebuild(int roomId, long seedPos, long originSealerPos, int searchCap, boolean dissolveOnFail) {
            this.roomId = roomId;
            this.searchCap = searchCap;
            this.dissolveOnFail = dissolveOnFail;
            this.foundSealers.add(originSealerPos);
            this.queue.enqueue(seedPos);
        }
    }

    private final ServerLevel level;
    private final Map<BlockPos, OxygenSealerBlockEntity> sealers;
    private @Nullable RoomRegistrySavedData savedData;
    private boolean indexedFromSavedData = false;

    // Spatial indices
    private final Long2ObjectOpenHashMap<Short2IntOpenHashMap> interiorBySection = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<IntArrayList> shellIndex = new Long2ObjectOpenHashMap<>();

    // Per-block listeners (PressureGauge, KlaxonAlarm)
    private final Long2ObjectOpenHashMap<RoomBlockListener> blockListeners = new Long2ObjectOpenHashMap<>();

    // Failed sealer discovery backoff (packedPos -> nextAllowedTick)
    private final Long2LongOpenHashMap discoveryRetryAt = new Long2LongOpenHashMap();
    private boolean discoveryDirty = true;

    // Incremental rebuild queue (256 nodes/tick budget)
    private final Int2ObjectOpenHashMap<PendingRebuild> pendingRebuilds = new Int2ObjectOpenHashMap<>();

    // Scratch mutable positions (zero allocation in hot paths)
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos neighborCursor = new BlockPos.MutableBlockPos();

    public RoomRegistry(@NotNull ServerLevel level, @NotNull Map<BlockPos, OxygenSealerBlockEntity> sealers) {
        this.level = level;
        this.sealers = sealers;
        this.discoveryRetryAt.defaultReturnValue(0L);
    }

    private @NotNull RoomRegistrySavedData data() {
        if (this.savedData == null) {
            this.savedData = RoomRegistrySavedData.get(this.level);
            this.savedData.configureCaps(Galacticraft.CONFIG.maxRoomsPerLevel(), RoomRegistrySavedData.DEFAULT_MAX_SHELL_BLOCKS);
        }
        if (!this.indexedFromSavedData) {
            this.indexedFromSavedData = true;
            rebuildSpatialIndices();
        }
        return this.savedData;
    }

    private void rebuildSpatialIndices() {
        this.interiorBySection.clear();
        this.shellIndex.clear();
        if (this.savedData == null) {
            return;
        }
        for (RoomRecord room : this.savedData.rooms().values()) {
            indexRoom(room);
        }
    }

    private void indexRoom(@NotNull RoomRecord room) {
        LongIterator interiorIt = room.interior.iterator();
        while (interiorIt.hasNext()) {
            long packed = interiorIt.nextLong();
            putInteriorIndex(packed, room.id);
        }
        LongIterator shellIt = room.shell.iterator();
        while (shellIt.hasNext()) {
            long packed = shellIt.nextLong();
            addShellIndex(packed, room.id);
        }
    }

    private void unindexRoom(@NotNull RoomRecord room) {
        LongIterator interiorIt = room.interior.iterator();
        while (interiorIt.hasNext()) {
            long packed = interiorIt.nextLong();
            removeInteriorIndex(packed, room.id);
        }
        LongIterator shellIt = room.shell.iterator();
        while (shellIt.hasNext()) {
            long packed = shellIt.nextLong();
            removeShellIndex(packed, room.id);
        }
    }

    private void putInteriorIndex(long packedPos, int roomId) {
        int x = BlockPos.getX(packedPos);
        int y = BlockPos.getY(packedPos);
        int z = BlockPos.getZ(packedPos);
        long sectionKey = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        Short2IntOpenHashMap map = this.interiorBySection.get(sectionKey);
        if (map == null) {
            map = new Short2IntOpenHashMap(64);
            map.defaultReturnValue(0);
            this.interiorBySection.put(sectionKey, map);
        }
        map.put(localSectionKey(x, y, z), roomId);
    }

    private void removeInteriorIndex(long packedPos, int expectedRoomId) {
        int x = BlockPos.getX(packedPos);
        int y = BlockPos.getY(packedPos);
        int z = BlockPos.getZ(packedPos);
        long sectionKey = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        Short2IntOpenHashMap map = this.interiorBySection.get(sectionKey);
        if (map == null) {
            return;
        }
        short local = localSectionKey(x, y, z);
        if (map.get(local) == expectedRoomId) {
            map.remove(local);
            if (map.isEmpty()) {
                this.interiorBySection.remove(sectionKey);
            }
        }
    }

    private void addShellIndex(long packedPos, int roomId) {
        IntArrayList list = this.shellIndex.get(packedPos);
        if (list == null) {
            list = new IntArrayList(2);
            this.shellIndex.put(packedPos, list);
        }
        if (!list.contains(roomId)) {
            list.add(roomId);
        }
    }

    private void removeShellIndex(long packedPos, int roomId) {
        IntArrayList list = this.shellIndex.get(packedPos);
        if (list == null) {
            return;
        }
        list.rem(roomId);
        if (list.isEmpty()) {
            this.shellIndex.remove(packedPos);
        }
    }

    private static short localSectionKey(int x, int y, int z) {
        return (short) (((y & 15) << 8) | ((z & 15) << 4) | (x & 15));
    }

    public int getRoomIdAt(int x, int y, int z) {
        data();
        long sectionKey = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        Short2IntOpenHashMap map = this.interiorBySection.get(sectionKey);
        if (map == null) {
            return 0;
        }
        return map.get(localSectionKey(x, y, z));
    }

    public @Nullable RoomRecord getRoomAt(@NotNull BlockPos pos) {
        int id = getRoomIdAt(pos.getX(), pos.getY(), pos.getZ());
        if (id > 0) {
            return data().rooms().get(id);
        }
        // Also allow sensors mounted on a room's shell to resolve their adjacent room
        IntArrayList shellRooms = this.shellIndex.get(pos.asLong());
        if (shellRooms != null && !shellRooms.isEmpty()) {
            return data().rooms().get(shellRooms.getInt(0));
        }
        return null;
    }

    public @Nullable RoomRecord getInteriorRoomAt(int x, int y, int z) {
        int id = getRoomIdAt(x, y, z);
        return id > 0 ? data().rooms().get(id) : null;
    }

    public static @NotNull RoomSnapshot toSnapshot(@NotNull RoomRecord room) {
        return new RoomSnapshot(
                room.id,
                room.volume,
                room.pressure(),
                room.breathableFraction,
                room.state,
                room.breaches.size(),
                room.sealers.size()
        );
    }

    public @Nullable RoomRecord getRoomById(int roomId) {
        return data().rooms().get(roomId);
    }

    public @NotNull Collection<RoomRecord> getAllRooms() {
        return Collections.unmodifiableCollection(data().rooms().values());
    }

    public boolean isBlockBreathableInRoom(@NotNull BlockPos pos) {
        RoomRecord room = getInteriorRoomAt(pos.getX(), pos.getY(), pos.getZ());
        return room != null && room.bitSetBreathable;
    }

    public void markDiscoveryDirty() {
        this.discoveryDirty = true;
    }

    public void onSealerRemoved(@NotNull BlockPos pos) {
        long packed = pos.asLong();
        this.discoveryRetryAt.remove(packed);
        RoomRegistrySavedData store = data();
        IntArrayList toDissolve = null;
        for (RoomRecord room : store.rooms().values()) {
            if (room.sealers.remove(packed)) {
                store.setDirty();
                if (room.sealers.isEmpty() && (!room.breaches.isEmpty() || room.state == AtmosphereState.DEPRESSURIZED)) {
                    if (toDissolve == null) {
                        toDissolve = new IntArrayList(2);
                    }
                    toDissolve.add(room.id);
                }
            }
        }
        if (toDissolve != null) {
            for (int i = 0; i < toDissolve.size(); i++) {
                RoomRecord dead = store.rooms().get(toDissolve.getInt(i));
                if (dead != null) {
                    applyBitSetToRoom(dead, false);
                    removeRoom(store, dead.id);
                }
            }
        }
    }

    public void registerListener(@NotNull BlockPos pos, @NotNull RoomBlockListener listener) {
        this.blockListeners.put(pos.asLong(), listener);
    }

    public void unregisterListener(@NotNull BlockPos pos) {
        this.blockListeners.remove(pos.asLong());
    }

    public void onChunkUnload(@NotNull ChunkPos chunkPos) {
        int minSec = this.level.getMinSection();
        int maxSec = this.level.getMaxSection();
        for (int sy = minSec; sy < maxSec; sy++) {
            this.interiorBySection.remove(SectionPos.asLong(chunkPos.x, sy, chunkPos.z));
        }
    }

    public void onChunkLoad(@NotNull ChunkPos chunkPos) {
        if (this.savedData == null || this.savedData.rooms().isEmpty()) {
            return;
        }
        int minX = chunkPos.getMinBlockX();
        int maxX = chunkPos.getMaxBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxZ = chunkPos.getMaxBlockZ();
        for (RoomRecord room : this.savedData.rooms().values()) {
            if (room.maxX < minX || room.minX > maxX || room.maxZ < minZ || room.minZ > maxZ) {
                continue;
            }
            LongIterator it = room.interior.iterator();
            while (it.hasNext()) {
                long packed = it.nextLong();
                int x = BlockPos.getX(packed);
                int z = BlockPos.getZ(packed);
                if (x >= minX && x <= maxX && z >= minZ && z <= maxZ) {
                    putInteriorIndex(packed, room.id);
                }
            }
        }
    }

    /**
     * Event-driven block mutation handler called from {@code LevelChunkMixin#setBlockState}
     * at {@code @At("RETURN")} (ADR-003).
     */
    public void onBlockChanged(@NotNull BlockPos pos, @NotNull BlockState oldState, @NotNull BlockState newState) {
        if (this.level.getDefaultBreathable()) {
            return;
        }
        RoomRegistrySavedData store = data();
        long packed = pos.asLong();
        long now = this.level.getGameTime();

        // 1. Check if this block is part of one or more room shells
        IntArrayList shellRooms = this.shellIndex.get(packed);
        if (shellRooms != null && !shellRooms.isEmpty()) {
            // Snapshot IDs because updating breaches or schedules may touch the map
            int count = shellRooms.size();
            int[] affectedIds = new int[count];
            for (int i = 0; i < count; i++) {
                affectedIds[i] = shellRooms.getInt(i);
            }
            for (int roomId : affectedIds) {
                RoomRecord room = store.rooms().get(roomId);
                if (room == null) {
                    continue;
                }
                evaluateShellChange(room, pos, packed, newState, now);
            }
        }

        // 2. Check if this block is inside a room's interior
        int interiorRoomId = getRoomIdAt(pos.getX(), pos.getY(), pos.getZ());
        if (interiorRoomId > 0) {
            RoomRecord room = store.rooms().get(interiorRoomId);
            if (room != null) {
                boolean nowSolid = AirtightFaceHelper.isFullyAirtightBlock(this.level, pos, newState);
                if (nowSolid && room.interior.remove(packed)) {
                    removeInteriorIndex(packed, room.id);
                    room.shell.add(packed);
                    addShellIndex(packed, room.id);
                    room.volume = Math.max(1, room.interior.size());
                    room.airUnits = Math.min(room.airUnits, room.volume * RoomAtmospherePhysics.MAX_INTERIOR_OVERPRESSURE);
                    store.setDirty();
                } else if (!nowSolid && room.breaches.isEmpty()) {
                    // Opening a non-full block on the interior perimeter could bridge out if it was sealing a face
                    for (Direction dir : DIRECTIONS) {
                        int nx = pos.getX() + dir.getStepX();
                        int ny = pos.getY() + dir.getStepY();
                        int nz = pos.getZ() + dir.getStepZ();
                        long nPacked = BlockPos.asLong(nx, ny, nz);
                        if (!room.interior.contains(nPacked) && room.shell.contains(nPacked)) {
                            this.neighborCursor.set(nx, ny, nz);
                            if (this.level.isLoaded(this.neighborCursor)) {
                                BlockState nState = this.level.getBlockState(this.neighborCursor);
                                if (!AirtightFaceHelper.isPassageBlocked(this.level, pos, newState, dir, this.neighborCursor, nState)) {
                                    openBreach(room, this.neighborCursor, nPacked, dir.getOpposite(), nState, now);
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. If a block became airtight, wake unassigned sealers AND probe nearby breached/remodeled rooms
        if (!AirtightFaceHelper.isFullyAirtightBlock(this.level, pos, oldState)
                && AirtightFaceHelper.isFullyAirtightBlock(this.level, pos, newState)) {
            if (!this.sealers.isEmpty()) {
                this.discoveryDirty = true;
                this.discoveryRetryAt.clear();
            }
            for (RoomRecord room : store.rooms().values()) {
                if (!room.breaches.isEmpty()
                        && !this.pendingRebuilds.containsKey(room.id)
                        && room.containsOrNear(pos.getX(), pos.getY(), pos.getZ(), 16.0)
                        && countActiveSealers(room) > 0) {
                    scheduleRebuild(room, false);
                }
            }
        }
    }

    private void evaluateShellChange(
            @NotNull RoomRecord room,
            @NotNull BlockPos shellPos,
            long shellPacked,
            @NotNull BlockState newState,
            long now
    ) {
        // Find an adjacent interior voxel belonging to this room
        Direction inwardFace = null;
        boolean stillBlocked = true;

        for (Direction dir : DIRECTIONS) {
            int ix = shellPos.getX() + dir.getStepX();
            int iy = shellPos.getY() + dir.getStepY();
            int iz = shellPos.getZ() + dir.getStepZ();
            long iPacked = BlockPos.asLong(ix, iy, iz);
            if (!room.interior.contains(iPacked)) {
                continue;
            }
            this.neighborCursor.set(ix, iy, iz);
            if (!this.level.isLoaded(this.neighborCursor)) {
                continue;
            }
            BlockState interiorState = this.level.getBlockState(this.neighborCursor);
            if (!AirtightFaceHelper.isPassageBlocked(this.level, this.neighborCursor, interiorState, dir.getOpposite(), shellPos, newState)) {
                inwardFace = dir;
                stillBlocked = false;
                break;
            }
        }

        if (!stillBlocked && inwardFace != null) {
            openBreach(room, shellPos, shellPacked, inwardFace, newState, now);
        } else if (room.breaches.remove(shellPacked) != null) {
            // Breach closed!
            if (room.breaches.isEmpty()) {
                room.roomAdjacentMergeTicks = 0L;
                room.rebuildPending = true;
                if (room.state == AtmosphereState.LEAKING || room.state == AtmosphereState.COMPENSATED_LEAK
                        || room.state == AtmosphereState.DEPRESSURIZED || room.state == AtmosphereState.CONTAMINATED) {
                    room.state = AtmosphereState.REPRESSURIZING;
                }
                scheduleRebuild(room, true);
            }
            data().setDirty();
            notifyRoomChanged(room);
        }
    }

    private void openBreach(
            @NotNull RoomRecord room,
            @NotNull BlockPos breachPos,
            long breachPacked,
            @NotNull Direction inwardFace,
            @NotNull BlockState breachState,
            long now
    ) {
        int adjacentRoomId = findAdjacentRoomId(breachPos, room.id);
        BreachKind kind;
        if (adjacentRoomId > 0) {
            kind = BreachKind.ROOM_ADJACENT;
        } else {
            ExternalAtmosphere ext = sampleExternalAtmosphere();
            kind = ext.pressureAtm() >= 0.05 ? BreachKind.PLANET_ATMOSPHERE : BreachKind.VACUUM;
        }
        float area = Math.max(0.5F, AirtightFaceHelper.breachEffectiveArea(this.level, breachPos, breachState, inwardFace));
        BreachInfo existing = room.breaches.get(breachPacked);
        if (existing == null) {
            room.breaches.put(breachPacked, new BreachInfo(breachPacked, inwardFace, kind, adjacentRoomId, area, now));
        } else {
            existing.setKind(kind);
            existing.setAdjacentRoomId(adjacentRoomId);
            existing.setArea(area);
        }

        // If connecting to another room, mirror the ROOM_ADJACENT breach on that partner too
        if (adjacentRoomId > 0) {
            RoomRecord partner = data().rooms().get(adjacentRoomId);
            if (partner != null && !partner.breaches.containsKey(breachPacked)) {
                partner.breaches.put(breachPacked, new BreachInfo(breachPacked, inwardFace.getOpposite(), BreachKind.ROOM_ADJACENT, room.id, area, now));
            }
        } else if (room.state == AtmosphereState.SEALED || room.state == AtmosphereState.REPRESSURIZING) {
            room.state = AtmosphereState.LEAKING;
            triggerExplosiveDecompression(room, breachPos, area);
        }

        room.rebuildPending = false;
        this.pendingRebuilds.remove(room.id);
        data().setDirty();
        notifyRoomChanged(room);
        AtmosphereEvents.ROOM_BREACHED.invoker().onRoomBreached(this.level, toSnapshot(room), breachPos.immutable());
    }

    private int findAdjacentRoomId(@NotNull BlockPos breachPos, int selfRoomId) {
        for (Direction dir : DIRECTIONS) {
            int nx = breachPos.getX() + dir.getStepX();
            int ny = breachPos.getY() + dir.getStepY();
            int nz = breachPos.getZ() + dir.getStepZ();
            int candidate = getRoomIdAt(nx, ny, nz);
            if (candidate > 0 && candidate != selfRoomId) {
                return candidate;
            }
        }
        return -1;
    }

    private void scheduleRebuild(@NotNull RoomRecord room, boolean dissolveOnFail) {
        if (room.sealers.isEmpty()) {
            return;
        }
        LongIterator it = room.sealers.iterator();
        while (it.hasNext()) {
            long sealerPacked = it.nextLong();
            BlockPos above = BlockPos.of(sealerPacked).above();
            if (this.level.isLoaded(above)) {
                int searchCap = Math.max(room.sealers.size(), Math.min(Math.max(1, this.sealers.size()), 8)) * SealerManager.MAX_SEALER_VOLUME;
                this.pendingRebuilds.put(room.id, new PendingRebuild(room.id, above.asLong(), sealerPacked, searchCap, dissolveOnFail));
                return;
            }
        }
    }

    /**
     * Main per-tick driver invoked from {@link SealerManager#tick()}.
     */
    public void tick() {
        if (this.level.getDefaultBreathable()) {
            return;
        }
        if (this.level.getServer() != null && !this.level.getServer().isReady()) {
            return;
        }

        long now = this.level.getGameTime();
        RoomRegistrySavedData store = data();

        // 1. Bounded incremental rebuilds (256 nodes/tick total budget)
        if (!this.pendingRebuilds.isEmpty()) {
            processPendingRebuilds(store);
        }

        // 2. Discover newly ready unassigned sealers
        if (this.discoveryDirty || now % OxygenSealerBlockEntity.SEAL_CHECK_TIME == 0) {
            this.discoveryDirty = false;
            discoverNewRooms(store, now);
        }

        // 3. 4 Hz room physics tick (staggered by roomId % 5)
        if (store.rooms().isEmpty()) {
            return;
        }
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(this.level).getDifficulty();
        ExternalAtmosphere ext = sampleExternalAtmosphere();
        IntArrayList toRemove = null;
        LongOpenHashSet equalizedPairs = null;

        // Snapshot room IDs so merges/deletions never cause ConcurrentModificationException
        int[] roomIds = store.rooms().keySet().toIntArray();
        for (int roomId : roomIds) {
            RoomRecord room = store.rooms().get(roomId);
            if (room == null) {
                continue;
            }
            if ((now + room.id) % PHYSICS_TICK_INTERVAL != 0) {
                continue;
            }

            if (room.interior.isEmpty()) {
                if (toRemove == null) toRemove = new IntArrayList();
                toRemove.add(room.id);
                continue;
            }

            // Equalize ROOM_ADJACENT pairs once per pair
            if (!room.breaches.isEmpty()) {
                if (equalizedPairs == null) {
                    equalizedPairs = new LongOpenHashSet(4);
                }
                stepAdjacentRoomBreaches(store, room, equalizedPairs);
            }

            stepRoomPhysics(store, room, difficulty, ext, now);
        }

        if (toRemove != null) {
            for (int i = 0; i < toRemove.size(); i++) {
                removeRoom(store, toRemove.getInt(i));
            }
        }
    }

    private void processPendingRebuilds(@NotNull RoomRegistrySavedData store) {
        int[] rebuildIds = this.pendingRebuilds.keySet().toIntArray();
        if (rebuildIds.length == 0) {
            return;
        }
        // Fair per-room slice prevents one leaking/unsealed flood-fill from starving other sealed rooms
        int remainingBudget = REBUILD_NODE_BUDGET_PER_TICK;
        int perRoomCap = Math.max(32, REBUILD_NODE_BUDGET_PER_TICK / rebuildIds.length);

        for (int roomId : rebuildIds) {
            if (remainingBudget <= 0) {
                break;
            }
            PendingRebuild task = this.pendingRebuilds.get(roomId);
            RoomRecord room = store.rooms().get(roomId);
            if (task == null || room == null) {
                this.pendingRebuilds.remove(roomId);
                continue;
            }

            int roomBudget = Math.min(remainingBudget, perRoomCap);
            while (!task.queue.isEmpty() && roomBudget > 0) {
                roomBudget--;
                remainingBudget--;
                long packed = task.queue.dequeueLong();
                if (task.visitedInterior.contains(packed)) {
                    continue;
                }
                int x = BlockPos.getX(packed);
                int y = BlockPos.getY(packed);
                int z = BlockPos.getZ(packed);
                this.cursor.set(x, y, z);
                if (!this.level.isInWorldBounds(this.cursor) || !this.level.isLoaded(this.cursor)) {
                    task.failed = true;
                    break;
                }
                BlockState curState = this.level.getBlockState(this.cursor);
                if (AirtightFaceHelper.isFullyAirtightBlock(this.level, this.cursor, curState)) {
                    task.visitedShell.add(packed);
                    continue;
                }

                task.visitedInterior.add(packed);
                this.neighborCursor.set(x, y - 1, z);
                OxygenSealerBlockEntity belowSealer = this.sealers.get(this.neighborCursor);
                if (belowSealer != null && !belowSealer.isRemoved() && belowSealer.hasEnergy() && belowSealer.hasOxygen() && !belowSealer.isBlocked()) {
                    task.foundSealers.add(this.neighborCursor.asLong());
                }
                if (task.visitedInterior.size() > task.searchCap) {
                    task.failed = true;
                    break;
                }

                for (Direction dir : DIRECTIONS) {
                    int nx = x + dir.getStepX();
                    int ny = y + dir.getStepY();
                    int nz = z + dir.getStepZ();
                    this.neighborCursor.set(nx, ny, nz);
                    if (!this.level.isInWorldBounds(this.neighborCursor) || !this.level.isLoaded(this.neighborCursor)) {
                        task.failed = true;
                        break;
                    }
                    BlockState nState = this.level.getBlockState(this.neighborCursor);
                    long nPacked = BlockPos.asLong(nx, ny, nz);
                    if (AirtightFaceHelper.isPassageBlocked(this.level, this.cursor, curState, dir, this.neighborCursor, nState)) {
                        task.visitedShell.add(nPacked);
                    } else if (!task.visitedInterior.contains(nPacked)) {
                        task.queue.enqueue(nPacked);
                    }
                }
                if (task.failed) {
                    break;
                }
            }

            if (task.failed || task.queue.isEmpty()) {
                this.pendingRebuilds.remove(roomId);
                room.rebuildPending = false;
                boolean withinSealerBudget = !task.failed
                        && !task.visitedInterior.isEmpty()
                        && task.visitedInterior.size() <= Math.max(1, task.foundSealers.size()) * SealerManager.MAX_SEALER_VOLUME;
                if (withinSealerBudget) {
                    unindexRoom(room);
                    // Clear BitSet on removed blocks if previously breathable
                    if (room.bitSetBreathable) {
                        LongIterator oldIt = room.interior.iterator();
                        while (oldIt.hasNext()) {
                            long oldPacked = oldIt.nextLong();
                            if (!task.visitedInterior.contains(oldPacked)) {
                                setBitSetSafe(oldPacked, false);
                            }
                        }
                    }
                    room.interior.clear();
                    room.interior.addAll(task.visitedInterior);
                    room.shell.clear();
                    room.shell.addAll(task.visitedShell);
                    room.sealers.addAll(task.foundSealers);
                    room.breaches.clear();
                    room.roomAdjacentMergeTicks = 0L;
                    room.recomputeBounds();
                    // Preserve conserved air mass (n), clamping only to max overpressure
                    room.airUnits = Math.min(room.airUnits, room.volume * RoomAtmospherePhysics.MAX_INTERIOR_OVERPRESSURE);
                    if (room.pressure() >= RoomAtmospherePhysics.NOMINAL_SEALED_PRESSURE && room.breathableFraction >= 0.99) {
                        room.state = AtmosphereState.SEALED;
                    } else {
                        room.state = AtmosphereState.REPRESSURIZING;
                    }
                    indexRoom(room);
                    if (room.bitSetBreathable) {
                        applyBitSetToRoom(room, true);
                    }
                    syncSealersState(room);
                    store.setDirty();
                    notifyRoomChanged(room);
                } else if (task.dissolveOnFail) {
                    // Enclosure actually still leaks beyond volume cap -> depressurize & dissolve
                    applyBitSetToRoom(room, false);
                    removeRoom(store, room.id);
                }
            }
        }
    }

    private void discoverNewRooms(@NotNull RoomRegistrySavedData store, long now) {
        if (this.sealers.isEmpty() || store.rooms().size() >= store.maxRoomsCap()) {
            return;
        }

        // Collect unassigned ready sealers
        for (Map.Entry<BlockPos, OxygenSealerBlockEntity> entry : this.sealers.entrySet()) {
            BlockPos sealerPos = entry.getKey();
            OxygenSealerBlockEntity sealer = entry.getValue();
            if (sealer.isRemoved() || !sealer.hasEnergy() || !sealer.hasOxygen() || sealer.isBlocked()) {
                continue;
            }
            long sealerPacked = sealerPos.asLong();
            BlockPos abovePos = sealerPos.above();
            int existingRoomId = getRoomIdAt(abovePos.getX(), abovePos.getY(), abovePos.getZ());
            if (existingRoomId > 0) {
                RoomRecord existing = store.rooms().get(existingRoomId);
                if (existing != null) {
                    if (existing.sealers.add(sealerPacked)) {
                        store.setDirty();
                    }
                    sealer.setRoomState(existing.state, !existing.breaches.isEmpty());
                    continue;
                }
            }

            if (now < this.discoveryRetryAt.get(sealerPacked)) {
                continue;
            }

            RoomRecord created = tryFloodFillNewRoom(store, sealerPos, sealer, now);
            if (created == null) {
                sealer.setRoomState(null);
                this.discoveryRetryAt.put(sealerPacked, now + OxygenSealerBlockEntity.SEAL_CHECK_TIME);
            } else {
                this.discoveryRetryAt.remove(sealerPacked);
                for (long sp : created.sealers) {
                    OxygenSealerBlockEntity s = this.sealers.get(BlockPos.of(sp));
                    if (s != null) {
                        s.setRoomState(created.state, !created.breaches.isEmpty());
                    }
                }
            }
        }
    }

    private @Nullable RoomRecord tryFloodFillNewRoom(
            @NotNull RoomRegistrySavedData store,
            @NotNull BlockPos originSealerPos,
            @NotNull OxygenSealerBlockEntity originSealer,
            long now
    ) {
        LongOpenHashSet interior = new LongOpenHashSet(128);
        LongOpenHashSet shell = new LongOpenHashSet(128);
        LongOpenHashSet foundSealers = new LongOpenHashSet(4);
        foundSealers.add(originSealerPos.asLong());

        LongArrayFIFOQueue queue = new LongArrayFIFOQueue(128);
        BlockPos start = originSealerPos.above();
        if (!this.level.isInWorldBounds(start) || !this.level.isLoaded(start)) {
            return null;
        }
        queue.enqueue(start.asLong());

        int searchCap = Math.max(1, Math.min(this.sealers.size(), 8)) * SealerManager.MAX_SEALER_VOLUME;
        boolean anyLegacyBreathable = false;

        while (!queue.isEmpty()) {
            long packed = queue.dequeueLong();
            if (interior.contains(packed)) {
                continue;
            }
            int x = BlockPos.getX(packed);
            int y = BlockPos.getY(packed);
            int z = BlockPos.getZ(packed);
            this.cursor.set(x, y, z);
            if (!this.level.isInWorldBounds(this.cursor) || !this.level.isLoaded(this.cursor)) {
                return null;
            }

            // If we touch an existing room, attach our sealer to it instead of duplicating
            int otherRoomId = getRoomIdAt(x, y, z);
            if (otherRoomId > 0) {
                RoomRecord existing = store.rooms().get(otherRoomId);
                if (existing != null) {
                    existing.sealers.addAll(foundSealers);
                    store.setDirty();
                    return existing;
                }
            }

            BlockState curState = this.level.getBlockState(this.cursor);
            if (AirtightFaceHelper.isFullyAirtightBlock(this.level, this.cursor, curState)) {
                shell.add(packed);
                continue;
            }

            interior.add(packed);
            if (!anyLegacyBreathable && this.level.isBreathable(x, y, z)) {
                anyLegacyBreathable = true;
            }

            // Check if a sealer sits directly below this interior air voxel
            this.neighborCursor.set(x, y - 1, z);
            OxygenSealerBlockEntity belowSealer = this.sealers.get(this.neighborCursor);
            if (belowSealer != null && !belowSealer.isRemoved() && belowSealer.hasEnergy() && belowSealer.hasOxygen() && !belowSealer.isBlocked()) {
                foundSealers.add(this.neighborCursor.asLong());
            }

            if (interior.size() > searchCap) {
                return null;
            }

            for (Direction dir : DIRECTIONS) {
                int nx = x + dir.getStepX();
                int ny = y + dir.getStepY();
                int nz = z + dir.getStepZ();
                this.neighborCursor.set(nx, ny, nz);
                if (!this.level.isInWorldBounds(this.neighborCursor) || !this.level.isLoaded(this.neighborCursor)) {
                    return null;
                }
                BlockState nState = this.level.getBlockState(this.neighborCursor);
                long nPacked = BlockPos.asLong(nx, ny, nz);
                if (AirtightFaceHelper.isPassageBlocked(this.level, this.cursor, curState, dir, this.neighborCursor, nState)) {
                    shell.add(nPacked);
                } else if (!interior.contains(nPacked)) {
                    queue.enqueue(nPacked);
                }
            }
        }

        if (interior.isEmpty() || interior.size() > foundSealers.size() * SealerManager.MAX_SEALER_VOLUME) {
            return null;
        }

        int newId = store.allocateRoomId();
        RoomRecord room = new RoomRecord(newId);
        room.interior.addAll(interior);
        room.shell.addAll(shell);
        room.sealers.addAll(foundSealers);
        room.recomputeBounds();

        // Legacy world migration: if BitSet was already breathable, preserve pressurized state
        if (anyLegacyBreathable) {
            room.airUnits = room.volume;
            room.breathableFraction = 1.0;
            room.state = AtmosphereState.SEALED;
            room.bitSetBreathable = true;
        } else {
            // Fresh room: run an initial 1.0s fill burst consuming real O2 droplets
            double rFill = Galacticraft.CONFIG.roomSealerFillRate();
            double requestedAu = Math.min(room.volume, foundSealers.size() * rFill);
            double suppliedAu = extractOxygenFromRoomSealers(room, requestedAu);
            room.airUnits = Math.min(room.volume, suppliedAu);
            room.breathableFraction = 1.0;
            room.bitSetBreathable = RoomAtmospherePhysics.updateBreathableHysteresis(false, room.pressure(), room.breathableFraction);
            room.state = room.pressure() >= RoomAtmospherePhysics.NOMINAL_SEALED_PRESSURE
                    ? AtmosphereState.SEALED
                    : AtmosphereState.REPRESSURIZING;
        }

        store.rooms().put(room.id, room);
        indexRoom(room);
        applyBitSetToRoom(room, room.bitSetBreathable);
        store.setDirty();
        notifyRoomChanged(room);
        return room;
    }

    private void stepAdjacentRoomBreaches(
            @NotNull RoomRegistrySavedData store,
            @NotNull RoomRecord room,
            @NotNull LongOpenHashSet equalizedPairs
    ) {
        double kLeak = Galacticraft.CONFIG.roomLeakK();
        boolean hasOpenAdjacent = false;
        int mergeCandidateId = -1;

        for (BreachInfo breach : room.breaches.values()) {
            if (breach.kind() != BreachKind.ROOM_ADJACENT) {
                continue;
            }
            int partnerId = breach.adjacentRoomId();
            RoomRecord partner = store.rooms().get(partnerId);
            if (partner == null) {
                ExternalAtmosphere ext = sampleExternalAtmosphere();
                breach.setKind(ext.pressureAtm() >= 0.05 ? BreachKind.PLANET_ATMOSPHERE : BreachKind.VACUUM);
                breach.setAdjacentRoomId(-1);
                continue;
            }
            hasOpenAdjacent = true;
            mergeCandidateId = partnerId;

            int low = Math.min(room.id, partnerId);
            int high = Math.max(room.id, partnerId);
            long pairKey = (((long) low) << 32) | (high & 0xFFFFFFFFL);
            if (!equalizedPairs.add(pairKey)) {
                continue;
            }

            RoomAtmospherePhysics.EqualizationStep eq = RoomAtmospherePhysics.stepRoomEqualization(
                    room.airUnits, room.volume, room.breathableFraction,
                    partner.airUnits, partner.volume, partner.breathableFraction,
                    breach.area(), kLeak, PHYSICS_DT_SECONDS
            );
            room.airUnits = eq.nextAirA();
            room.breathableFraction = eq.nextFracA();
            partner.airUnits = eq.nextAirB();
            partner.breathableFraction = eq.nextFracB();
            if (eq.transferredAu() > 1e-4) {
                store.setDirty();
            }
        }

        if (hasOpenAdjacent && mergeCandidateId > 0) {
            room.roomAdjacentMergeTicks += PHYSICS_TICK_INTERVAL;
            if (room.roomAdjacentMergeTicks > ROOM_MERGE_DELAY_TICKS) {
                RoomRecord partner = store.rooms().get(mergeCandidateId);
                if (partner != null) {
                    mergeRooms(store, room, partner);
                }
            }
        } else {
            room.roomAdjacentMergeTicks = 0L;
        }
    }

    private void mergeRooms(@NotNull RoomRegistrySavedData store, @NotNull RoomRecord primary, @NotNull RoomRecord secondary) {
        if (primary.id == secondary.id) {
            return;
        }
        double totalAir = primary.airUnits + secondary.airUnits;
        double totalBreathableAir = (primary.airUnits * primary.breathableFraction) + (secondary.airUnits * secondary.breathableFraction);

        unindexRoom(primary);
        unindexRoom(secondary);

        primary.interior.addAll(secondary.interior);
        // Shared breach blocks become interior air of the merged room
        for (BreachInfo breach : primary.breaches.values()) {
            if (breach.kind() == BreachKind.ROOM_ADJACENT && breach.adjacentRoomId() == secondary.id) {
                primary.interior.add(breach.packedPos());
                primary.shell.remove(breach.packedPos());
            }
        }
        primary.shell.addAll(secondary.shell);
        primary.shell.removeAll(primary.interior);
        primary.sealers.addAll(secondary.sealers);

        // Keep non-shared breaches from both rooms
        primary.breaches.values().removeIf(b -> b.kind() == BreachKind.ROOM_ADJACENT && b.adjacentRoomId() == secondary.id);
        for (BreachInfo b : secondary.breaches.values()) {
            if (!(b.kind() == BreachKind.ROOM_ADJACENT && b.adjacentRoomId() == primary.id)) {
                primary.breaches.putIfAbsent(b.packedPos(), b);
            }
        }

        primary.airUnits = totalAir;
        primary.breathableFraction = totalAir > 1e-6 ? Math.max(0.0, Math.min(1.0, totalBreathableAir / totalAir)) : 1.0;
        primary.roomAdjacentMergeTicks = 0L;
        primary.recomputeBounds();

        store.rooms().remove(secondary.id);
        indexRoom(primary);
        applyBitSetToRoom(primary, primary.bitSetBreathable);
        store.setDirty();
        notifyRoomChanged(primary);
        AtmosphereEvents.ROOM_MERGED.invoker().onRoomMerged(this.level, primary.id, secondary.id);
    }

    private void stepRoomPhysics(
            @NotNull RoomRegistrySavedData store,
            @NotNull RoomRecord room,
            @NotNull GCModDifficulty difficulty,
            @NotNull ExternalAtmosphere ext,
            long now
    ) {
        // 1. Check SUSPENDED: ONLY freeze if at least one active breach lies in an unloaded chunk
        for (BreachInfo breach : room.breaches.values()) {
            int bx = BlockPos.getX(breach.packedPos());
            int bz = BlockPos.getZ(breach.packedPos());
            if (!this.level.hasChunk(bx >> 4, bz >> 4)) {
                if (room.state != AtmosphereState.SUSPENDED) {
                    room.state = AtmosphereState.SUSPENDED;
                    syncSealersState(room);
                    store.setDirty();
                    notifyRoomChanged(room);
                }
                return;
            }
        }

        // 2. Tally active external breaches (vacuum vs planetary atmosphere)
        double vacuumArea = 0.0;
        double planetArea = 0.0;
        for (BreachInfo breach : room.breaches.values()) {
            if (breach.kind() == BreachKind.VACUUM) {
                vacuumArea += breach.area();
            } else if (breach.kind() == BreachKind.PLANET_ATMOSPHERE) {
                planetArea += breach.area();
            }
        }
        boolean hasExternalBreach = (vacuumArea + planetArea) > 0.0;

        // 3. Count powered sealers with available oxygen
        int activeSealerCount = countActiveSealers(room);
        double kLeak = Galacticraft.CONFIG.roomLeakK();
        double rComp = Galacticraft.CONFIG.roomSealerCompRate();
        double rFill = Galacticraft.CONFIG.roomSealerFillRate();
        double leakScale = difficulty.leakRateScale();

        double supplyRateAuPerSec = 0.0;
        boolean needsSupply = hasExternalBreach
                || room.pressure() < RoomAtmospherePhysics.NOMINAL_SEALED_PRESSURE
                || room.breathableFraction < 0.99;

        if (activeSealerCount > 0 && needsSupply) {
            double desiredRate = activeSealerCount * (hasExternalBreach ? rComp : rFill);
            double desiredAu = desiredRate * PHYSICS_DT_SECONDS;
            double actualAu = extractOxygenFromRoomSealers(room, desiredAu);
            supplyRateAuPerSec = actualAu / PHYSICS_DT_SECONDS;
            // Fresh pure oxygen slightly purifies breathableFraction during repressurization
            if (actualAu > 0.0 && room.breathableFraction < 1.0) {
                double nextTotal = room.airUnits + actualAu;
                room.breathableFraction = nextTotal > 1e-6
                        ? Math.min(1.0, ((room.airUnits * room.breathableFraction) + actualAu) / nextTotal)
                        : 1.0;
            }
        }

        double prevAir = room.airUnits;
        double prevFrac = room.breathableFraction;
        AtmosphereState prevState = room.state;

        double eqPressure = 1.0;

        // 4. Advance vacuum + sealers via 4-substep equilibrium-clamped solver (ADR-002)
        if (vacuumArea > 0.0 || supplyRateAuPerSec > 0.0) {
            RoomAtmospherePhysics.VacuumSealerStep step = RoomAtmospherePhysics.stepVacuumAndSealers(
                    room.airUnits, room.volume, vacuumArea, supplyRateAuPerSec, leakScale, kLeak, PHYSICS_DT_SECONDS
            );
            room.airUnits = step.nextAirUnits();
            eqPressure = step.equilibriumPressure();
        }

        // 5. Advance planetary atmosphere exchange (e.g. Venus supercritical CO2 influx)
        if (planetArea > 0.0) {
            RoomAtmospherePhysics.PlanetExchangeStep pStep = RoomAtmospherePhysics.stepPlanetExchange(
                    room.airUnits, room.volume, room.breathableFraction,
                    ext.pressureAtm(), ext.breathableFraction(),
                    planetArea, leakScale, kLeak, PHYSICS_DT_SECONDS
            );
            room.airUnits = pStep.nextAirUnits();
            room.breathableFraction = pStep.nextBreathableFraction();
        }

        // 6. Classify next AtmosphereState
        double pressure = room.pressure();
        double breathableP = room.breathablePressure();
        AtmosphereState nextState;
        if (room.breathableFraction < RoomAtmospherePhysics.CONTAMINATED_FRACTION) {
            nextState = AtmosphereState.CONTAMINATED;
        } else if (hasExternalBreach) {
            if (ext.pressureAtm() >= 0.05 && ext.breathableFraction() >= 0.99) {
                // Breach to breathable Earth atmosphere -> no alarm
                nextState = AtmosphereState.SEALED;
            } else if (supplyRateAuPerSec > 0.0 && eqPressure > RoomAtmospherePhysics.HYPOXIA_PRESSURE
                    && pressure > RoomAtmospherePhysics.HYPOXIA_PRESSURE) {
                nextState = AtmosphereState.COMPENSATED_LEAK;
            } else if (breathableP <= RoomAtmospherePhysics.BREATHABLE_OFF_THRESHOLD) {
                nextState = AtmosphereState.DEPRESSURIZED;
            } else {
                nextState = AtmosphereState.LEAKING;
            }
        } else {
            if (pressure >= RoomAtmospherePhysics.NOMINAL_SEALED_PRESSURE && room.breathableFraction >= 0.99) {
                room.airUnits = Math.max(room.airUnits, room.volume);
                room.breathableFraction = 1.0;
                nextState = AtmosphereState.SEALED;
            } else if (activeSealerCount > 0 && supplyRateAuPerSec > 0.0) {
                nextState = AtmosphereState.REPRESSURIZING;
            } else if (breathableP <= RoomAtmospherePhysics.BREATHABLE_OFF_THRESHOLD) {
                nextState = AtmosphereState.DEPRESSURIZED;
            } else {
                nextState = AtmosphereState.REPRESSURIZING;
            }
        }
        room.state = nextState;
        syncSealersState(room);
        if (nextState != prevState) {
            AtmosphereEvents.ROOM_STATE_CHANGED.invoker().onStateChanged(this.level, toSnapshot(room), prevState);
        }

        // 7. Apply BitSet hysteresis ONLY on flip (zero redundant chunk writes)
        boolean nextBitSet = RoomAtmospherePhysics.updateBreathableHysteresis(
                room.bitSetBreathable, room.pressure(), room.breathableFraction
        );
        if (nextBitSet != room.bitSetBreathable) {
            room.bitSetBreathable = nextBitSet;
            applyBitSetToRoom(room, nextBitSet);
            store.setDirty();
        }

        // 8. Visuals, positional hiss sound, explosive decompression, and periodic expansion probe
        if (hasExternalBreach) {
            if (nextState == AtmosphereState.LEAKING || nextState == AtmosphereState.COMPENSATED_LEAK
                    || nextState == AtmosphereState.CONTAMINATED) {
                emitBreachEffects(room, now);
            }
            if (activeSealerCount > 0 && now >= room.nextExpansionCheckTick && !this.pendingRebuilds.containsKey(room.id)) {
                room.nextExpansionCheckTick = now + 40L;
                scheduleRebuild(room, false);
            }
        }

        // 9. Mark dirty on significant state/mass change and notify sensors + nearby clients
        if (nextState != prevState || Math.abs(room.airUnits - prevAir) > 0.05 || Math.abs(room.breathableFraction - prevFrac) > 0.01) {
            store.setDirty();
        }
        notifyRoomChanged(room);
        syncRoomToNearbyPlayers(room, now);
    }

    private int countActiveSealers(@NotNull RoomRecord room) {
        int active = 0;
        LongIterator it = room.sealers.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            OxygenSealerBlockEntity sealer = this.sealers.get(BlockPos.of(packed));
            if (sealer != null && !sealer.isRemoved() && sealer.hasEnergy() && sealer.hasOxygen() && !sealer.isBlocked()) {
                active++;
            }
        }
        return active;
    }

    private double extractOxygenFromRoomSealers(@NotNull RoomRecord room, double requestedAu) {
        if (requestedAu <= 0.0) {
            return 0.0;
        }
        long dropletsPerAu = Math.max(1L, Galacticraft.CONFIG.roomO2DropletsPerAu());
        long totalNeededDroplets = Math.max(1L, Math.round(requestedAu * dropletsPerAu));

        List<OxygenSealerBlockEntity> activeList = new ArrayList<>(room.sealers.size());
        LongIterator it = room.sealers.iterator();
        while (it.hasNext()) {
            OxygenSealerBlockEntity sealer = this.sealers.get(BlockPos.of(it.nextLong()));
            if (sealer != null && !sealer.isRemoved() && sealer.hasEnergy() && sealer.hasOxygen() && !sealer.isBlocked()) {
                activeList.add(sealer);
            }
        }
        if (activeList.isEmpty()) {
            return 0.0;
        }

        long remaining = totalNeededDroplets;
        long totalExtracted = 0L;
        long perSealerShare = Math.max(1L, totalNeededDroplets / activeList.size());

        for (int i = 0; i < activeList.size() && remaining > 0; i++) {
            OxygenSealerBlockEntity sealer = activeList.get(i);
            long ask = (i == activeList.size() - 1) ? remaining : Math.min(remaining, perSealerShare);
            long taken;
            try (Transaction tx = Transaction.openOuter()) {
                taken = sealer.fluidStorage().slot(OxygenSealerBlockEntity.OXYGEN_TANK).extract(Gases.OXYGEN, DataComponentPatch.EMPTY, ask, tx);
                if (taken > 0) {
                    tx.commit();
                }
            }
            totalExtracted += taken;
            remaining -= taken;
        }

        return (double) totalExtracted / (double) dropletsPerAu;
    }

    private void syncSealersState(@NotNull RoomRecord room) {
        boolean hasBreaches = !room.breaches.isEmpty();
        LongIterator it = room.sealers.iterator();
        while (it.hasNext()) {
            OxygenSealerBlockEntity sealer = this.sealers.get(BlockPos.of(it.nextLong()));
            if (sealer != null && !sealer.isRemoved()) {
                sealer.setRoomState(room.state, hasBreaches);
            }
        }
    }

    private void applyBitSetToRoom(@NotNull RoomRecord room, boolean breathable) {
        LongIterator it = room.interior.iterator();
        while (it.hasNext()) {
            setBitSetSafe(it.nextLong(), breathable);
        }
    }

    private void setBitSetSafe(long packedPos, boolean breathable) {
        int x = BlockPos.getX(packedPos);
        int y = BlockPos.getY(packedPos);
        int z = BlockPos.getZ(packedPos);
        if (this.level.hasChunk(x >> 4, z >> 4)) {
            this.level.setBreathable(x, y, z, breathable);
        }
    }

    private void triggerExplosiveDecompression(@NotNull RoomRecord room, @NotNull BlockPos breachPos, float area) {
        if (!Galacticraft.CONFIG.explosiveDecompression()) {
            return;
        }
        double pressure = room.pressure();
        if (pressure < 0.25) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(breachPos);
        AABB box = new AABB(center, center).inflate(DECOMPRESSION_IMPULSE_RADIUS);
        List<Entity> entities = this.level.getEntities((Entity) null, box, e -> e instanceof LivingEntity || e instanceof ItemEntity);
        double strength = Math.min(0.65, 0.25 * area * pressure);
        for (Entity entity : entities) {
            Vec3 delta = center.subtract(entity.position());
            double dist = delta.length();
            if (dist < 0.1 || dist > DECOMPRESSION_IMPULSE_RADIUS) {
                continue;
            }
            double falloff = 1.0 - (dist / DECOMPRESSION_IMPULSE_RADIUS);
            Vec3 impulse = delta.normalize().scale(strength * falloff);
            entity.push(impulse.x, impulse.y * 0.4, impulse.z);
            entity.hurtMarked = true;
        }
    }

    private void emitBreachEffects(@NotNull RoomRecord room, long now) {
        double pressure = room.pressure();
        if (pressure < 0.05) {
            return;
        }
        for (BreachInfo breach : room.breaches.values()) {
            if (breach.kind() == BreachKind.ROOM_ADJACENT) {
                continue;
            }
            BlockPos bPos = breach.pos();
            if (!this.level.isLoaded(bPos)) {
                continue;
            }
            Direction outward = breach.inwardFace().getOpposite();
            int particleCount = Math.max(1, (int) Math.round(pressure * breach.area() * 3.0));
            this.level.sendParticles(
                    ParticleTypes.CLOUD,
                    bPos.getX() + 0.5, bPos.getY() + 0.5, bPos.getZ() + 0.5,
                    particleCount,
                    outward.getStepX() * 0.25, outward.getStepY() * 0.25, outward.getStepZ() * 0.25,
                    0.08 * pressure
            );
            if (now % 20 == 0) {
                this.level.playSound(null, bPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                        (float) Math.min(0.8, 0.25 + pressure * 0.45), 1.4F);
            }
            if (Galacticraft.CONFIG.explosiveDecompression()
                    && (now - breach.openedAtTick()) <= DECOMPRESSION_IMPULSE_WINDOW_TICKS) {
                triggerExplosiveDecompression(room, bPos, breach.area() * 0.5F);
            }
        }
    }

    private void notifyRoomChanged(@NotNull RoomRecord room) {
        int signal = room.comparatorSignal();
        boolean changed = (signal != room.lastComparatorSignal) || (room.state != room.lastNotifiedState);
        if (!changed || this.blockListeners.isEmpty()) {
            return;
        }
        room.lastComparatorSignal = signal;
        room.lastNotifiedState = room.state;

        for (Long2ObjectOpenHashMap.Entry<RoomBlockListener> entry : this.blockListeners.long2ObjectEntrySet()) {
            long listenerPacked = entry.getLongKey();
            if (room.interior.contains(listenerPacked) || room.shell.contains(listenerPacked)) {
                entry.getValue().onRoomUpdated(room);
            }
        }
    }

    private void syncRoomToNearbyPlayers(@NotNull RoomRecord room, long now) {
        if (this.level.players().isEmpty()) {
            return;
        }
        boolean stable = room.state == AtmosphereState.SEALED && room.breaches.isEmpty();
        if (stable && room.lastSyncTick != Long.MIN_VALUE && (now - room.lastSyncTick) < SEALED_SYNC_INTERVAL_TICKS) {
            return;
        }
        room.lastSyncTick = now;

        for (ServerPlayer player : this.level.players()) {
            if (!room.containsOrNear(player.getX(), player.getEyeY(), player.getZ(), PLAYER_SYNC_MARGIN)) {
                continue;
            }
            BlockPos nearest = room.nearestBreach(player.getX(), player.getEyeY(), player.getZ());
            RoomStateSyncPayload payload = new RoomStateSyncPayload(
                    room.id,
                    (float) room.pressure(),
                    (float) room.breathableFraction,
                    room.state.ordinal(),
                    room.breaches.size(),
                    nearest != null,
                    nearest != null ? nearest : BlockPos.ZERO
            );
            ServerPlayNetworking.send(player, payload);
        }
    }

    private void removeRoom(@NotNull RoomRegistrySavedData store, int roomId) {
        RoomRecord removed = store.rooms().remove(roomId);
        if (removed == null) {
            return;
        }
        unindexRoom(removed);
        LongIterator it = removed.sealers.iterator();
        while (it.hasNext()) {
            OxygenSealerBlockEntity sealer = this.sealers.get(BlockPos.of(it.nextLong()));
            if (sealer != null && !sealer.isRemoved()) {
                sealer.setRoomState(null);
            }
        }
        for (Long2ObjectOpenHashMap.Entry<RoomBlockListener> entry : this.blockListeners.long2ObjectEntrySet()) {
            long lp = entry.getLongKey();
            if (removed.interior.contains(lp) || removed.shell.contains(lp)) {
                entry.getValue().onRoomUpdated(null);
            }
        }
        this.pendingRebuilds.remove(roomId);
        store.setDirty();
    }

    /**
     * Administratively restores a room to nominal 1.00 atm breathable air (used by {@code /galacticraft room repressurize}).
     */
    public boolean forceRepressurize(@NotNull RoomRecord room) {
        room.airUnits = room.volume;
        room.breathableFraction = 1.0;
        if (room.breaches.isEmpty()) {
            room.state = AtmosphereState.SEALED;
        } else {
            room.state = AtmosphereState.LEAKING;
        }
        room.bitSetBreathable = true;
        applyBitSetToRoom(room, true);
        syncSealersState(room);
        data().setDirty();
        notifyRoomChanged(room);
        syncRoomToNearbyPlayers(room, this.level.getGameTime());
        return true;
    }

    /**
     * Diagnostic scan for the Leak Detector item: returns active breaches of the room at {@code origin},
     * or if no room exists yet, runs a bounded BFS from {@code origin} to find unsealed perimeter openings.
     */
    public @NotNull List<BlockPos> findDiagnosticLeaks(@NotNull BlockPos origin, int maxVisited) {
        RoomRecord room = getRoomAt(origin);
        if (room != null && !room.breaches.isEmpty()) {
            List<BlockPos> result = new ArrayList<>(room.breaches.size());
            for (BreachInfo breach : room.breaches.values()) {
                result.add(breach.pos());
            }
            return result;
        }
        // Unsealed room scan: highlight frontier blocks where BFS escapes past volume cap or hits sky
        List<BlockPos> escapePoints = new ArrayList<>();
        LongOpenHashSet visited = new LongOpenHashSet(Math.min(maxVisited, 512));
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue(Math.min(maxVisited, 512));
        queue.enqueue(origin.asLong());

        while (!queue.isEmpty() && visited.size() < maxVisited && escapePoints.size() < 64) {
            long packed = queue.dequeueLong();
            if (!visited.add(packed)) {
                continue;
            }
            int x = BlockPos.getX(packed);
            int y = BlockPos.getY(packed);
            int z = BlockPos.getZ(packed);
            this.cursor.set(x, y, z);
            if (!this.level.isLoaded(this.cursor)) {
                continue;
            }
            if (this.level.canSeeSky(this.cursor) && visited.size() > 1) {
                escapePoints.add(this.cursor.immutable());
                continue;
            }
            BlockState curState = this.level.getBlockState(this.cursor);
            for (Direction dir : DIRECTIONS) {
                int nx = x + dir.getStepX();
                int ny = y + dir.getStepY();
                int nz = z + dir.getStepZ();
                this.neighborCursor.set(nx, ny, nz);
                if (!this.level.isLoaded(this.neighborCursor)) {
                    continue;
                }
                BlockState nState = this.level.getBlockState(this.neighborCursor);
                if (!AirtightFaceHelper.isPassageBlocked(this.level, this.cursor, curState, dir, this.neighborCursor, nState)) {
                    long nPacked = BlockPos.asLong(nx, ny, nz);
                    if (!visited.contains(nPacked)) {
                        queue.enqueue(nPacked);
                    }
                }
            }
        }
        // If queue still has frontier nodes when cap was hit, report those frontier openings
        while (!queue.isEmpty() && escapePoints.size() < 32) {
            escapePoints.add(BlockPos.of(queue.dequeueLong()));
        }
        return escapePoints;
    }

    /**
     * Returns up to {@code maxPositions} shell/breach positions of nearby rooms for OP debug rendering.
     */
    public @NotNull List<BlockPos> collectNearbyShellDebugPositions(@NotNull BlockPos center, double radius, int maxPositions) {
        List<BlockPos> out = new ArrayList<>();
        for (RoomRecord room : data().rooms().values()) {
            if (!room.containsOrNear(center.getX(), center.getY(), center.getZ(), radius)) {
                continue;
            }
            for (BreachInfo breach : room.breaches.values()) {
                if (out.size() >= maxPositions) return out;
                out.add(breach.pos());
            }
            LongIterator it = room.shell.iterator();
            while (it.hasNext() && out.size() < maxPositions) {
                out.add(BlockPos.of(it.nextLong()));
            }
        }
        return out;
    }

    private record ExternalAtmosphere(double pressureAtm, double breathableFraction) {
    }

    private @NotNull ExternalAtmosphere sampleExternalAtmosphere() {
        Holder<CelestialBody<?, ?>> body = this.level.galacticraft$getCelestialBody();
        if (!this.level.getDefaultBreathable() && (body == null || body.value().atmosphere().breathable())) {
            // Dimension was explicitly forced non-breathable (e.g., vacuum test arena or custom airless override)
            return new ExternalAtmosphere(0.0, 0.0);
        }
        boolean breathable = this.level.getDefaultBreathable() || (body != null && body.value().atmosphere().breathable());
        PlanetaryHazardProfiles.Profile profile = PlanetaryHazardProfiles.resolve(this.level.dimension(), body);
        return new ExternalAtmosphere(profile.basePressureAtm(), breathable ? 1.0 : 0.0);
    }
}
