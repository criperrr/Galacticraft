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

package dev.galacticraft.mod.content.vehicle.mining;

import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-dimension persistent state for Astro Miners, depleted/partially mined asteroid cells,
 * offline docking-base ore deposit buffers, and carved chunk revision tracking.
 */
public final class AsteroidMiningSavedData extends SavedData {
    private static final String DATA_NAME = "galacticraft_astro_mining";
    public static final long NO_TARGET_CELL = Long.MIN_VALUE;

    public enum SimPhase {
        DOCKED_IDLE,
        TRANSIT_TO_ASTEROID,
        MINING_ASTEROID,
        RETURNING_TO_BASE,
        UNLOADING,
        PAUSED,
        LOW_POWER;

        public static @NotNull SimPhase byName(@NotNull String name) {
            for (SimPhase phase : values()) {
                if (phase.name().equals(name)) {
                    return phase;
                }
            }
            return DOCKED_IDLE;
        }
    }

    public static final class AstroMinerRecord {
        public final UUID minerId;
        public BlockPos basePos;
        public VehicleConfiguration configuration;
        public SimPhase phase = SimPhase.DOCKED_IDLE;
        public long targetCellKey = NO_TARGET_CELL;
        public int targetCenterX;
        public int targetCenterY;
        public int targetCenterZ;
        public int targetBlocksRemaining;
        public int targetTotalBlocks;
        public double currentX;
        public double currentY;
        public double currentZ;
        public long energyStored;
        public final List<ItemStack> onboardCargo = new ArrayList<>();
        public boolean materialized;
        public long lastSimTick;
        public int asteroidsCompleted;
        public long totalBlocksMined;

        public AstroMinerRecord(@NotNull UUID minerId, @NotNull BlockPos basePos, @NotNull VehicleConfiguration configuration) {
            this.minerId = minerId;
            this.basePos = basePos.immutable();
            this.configuration = configuration;
            this.currentX = basePos.getX() + 1.0;
            this.currentY = basePos.getY() + 2.5;
            this.currentZ = basePos.getZ() + 1.0;
            this.energyStored = configuration.storedEnergy();
        }

        public int totalCargoItems() {
            int sum = 0;
            for (ItemStack stack : this.onboardCargo) {
                sum += stack.getCount();
            }
            return sum;
        }

        public int maxCargoStacks() {
            return Math.max(1, VehicleRegistry.computeStats(this.configuration).totalCargoSlots());
        }

        public boolean isCargoFull() {
            return this.onboardCargo.size() >= this.maxCargoStacks();
        }

        public boolean addOnboardItem(@NotNull ItemStack stack) {
            if (stack.isEmpty()) {
                return true;
            }
            ItemStack remaining = stack.copy();
            for (ItemStack existing : this.onboardCargo) {
                if (ItemStack.isSameItemSameComponents(existing, remaining)) {
                    int space = existing.getMaxStackSize() - existing.getCount();
                    if (space > 0) {
                        int move = Math.min(space, remaining.getCount());
                        existing.grow(move);
                        remaining.shrink(move);
                        if (remaining.isEmpty()) {
                            return true;
                        }
                    }
                }
            }
            int limit = this.maxCargoStacks();
            while (!remaining.isEmpty() && this.onboardCargo.size() < limit) {
                int take = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                this.onboardCargo.add(remaining.split(take));
            }
            return remaining.isEmpty();
        }

        public CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("MinerId", this.minerId);
            tag.putLong("BasePos", this.basePos.asLong());
            VehicleConfiguration.CODEC.encodeStart(NbtOps.INSTANCE, this.configuration)
                    .result()
                    .ifPresent(encoded -> tag.put("Configuration", encoded));
            tag.putString("Phase", this.phase.name());
            tag.putLong("TargetCellKey", this.targetCellKey);
            tag.putInt("TargetCenterX", this.targetCenterX);
            tag.putInt("TargetCenterY", this.targetCenterY);
            tag.putInt("TargetCenterZ", this.targetCenterZ);
            tag.putInt("TargetBlocksRemaining", this.targetBlocksRemaining);
            tag.putInt("TargetTotalBlocks", this.targetTotalBlocks);
            tag.putDouble("X", this.currentX);
            tag.putDouble("Y", this.currentY);
            tag.putDouble("Z", this.currentZ);
            tag.putLong("Energy", this.energyStored);
            tag.putBoolean("Materialized", this.materialized);
            tag.putLong("LastSimTick", this.lastSimTick);
            tag.putInt("AsteroidsCompleted", this.asteroidsCompleted);
            tag.putLong("TotalBlocksMined", this.totalBlocksMined);

            ListTag cargoList = new ListTag();
            for (ItemStack stack : this.onboardCargo) {
                if (!stack.isEmpty()) {
                    cargoList.add(stack.save(registries));
                }
            }
            tag.put("OnboardCargo", cargoList);
            return tag;
        }

        public static AstroMinerRecord load(CompoundTag tag, HolderLookup.Provider registries) {
            UUID id = tag.hasUUID("MinerId") ? tag.getUUID("MinerId") : UUID.randomUUID();
            BlockPos base = BlockPos.of(tag.getLong("BasePos"));
            VehicleConfiguration cfg = VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_ASTRO_MINER);
            if (tag.contains("Configuration")) {
                cfg = VehicleConfiguration.CODEC.parse(NbtOps.INSTANCE, tag.get("Configuration"))
                        .result()
                        .orElse(cfg);
            }
            AstroMinerRecord rec = new AstroMinerRecord(id, base, cfg);
            rec.phase = SimPhase.byName(tag.getString("Phase"));
            rec.targetCellKey = tag.contains("TargetCellKey") ? tag.getLong("TargetCellKey") : NO_TARGET_CELL;
            rec.targetCenterX = tag.getInt("TargetCenterX");
            rec.targetCenterY = tag.getInt("TargetCenterY");
            rec.targetCenterZ = tag.getInt("TargetCenterZ");
            rec.targetBlocksRemaining = tag.getInt("TargetBlocksRemaining");
            rec.targetTotalBlocks = tag.getInt("TargetTotalBlocks");
            rec.currentX = tag.getDouble("X");
            rec.currentY = tag.getDouble("Y");
            rec.currentZ = tag.getDouble("Z");
            rec.energyStored = tag.getLong("Energy");
            rec.materialized = tag.getBoolean("Materialized");
            rec.lastSimTick = tag.getLong("LastSimTick");
            rec.asteroidsCompleted = tag.getInt("AsteroidsCompleted");
            rec.totalBlocksMined = tag.getLong("TotalBlocksMined");

            ListTag cargoList = tag.getList("OnboardCargo", Tag.TAG_COMPOUND);
            for (int i = 0; i < cargoList.size(); i++) {
                ItemStack.parse(registries, cargoList.getCompound(i)).ifPresent(rec.onboardCargo::add);
            }
            return rec;
        }
    }

    private final Map<UUID, AstroMinerRecord> miners = new LinkedHashMap<>();
    private final LongOpenHashSet depletedAsteroidCells = new LongOpenHashSet();
    private final Long2IntOpenHashMap partialAsteroidCutoffY = new Long2IntOpenHashMap();
    private final Map<BlockPos, List<ItemStack>> pendingBaseDeposits = new LinkedHashMap<>();
    private final Long2IntOpenHashMap carvedChunks = new Long2IntOpenHashMap();
    private int depletionRevision = 1;

    public AsteroidMiningSavedData() {
        this.partialAsteroidCutoffY.defaultReturnValue(Integer.MAX_VALUE);
        this.carvedChunks.defaultReturnValue(0);
    }

    public static @NotNull AsteroidMiningSavedData get(@NotNull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(AsteroidMiningSavedData::new, AsteroidMiningSavedData::load, DataFixTypes.LEVEL),
                DATA_NAME
        );
    }

    public @Nullable AstroMinerRecord getMiner(@NotNull UUID id) {
        return this.miners.get(id);
    }

    public @Nullable AstroMinerRecord getMinerByBase(@NotNull BlockPos basePos) {
        for (AstroMinerRecord rec : this.miners.values()) {
            if (rec.basePos.equals(basePos)) {
                return rec;
            }
        }
        return null;
    }

    public @NotNull Collection<AstroMinerRecord> allMiners() {
        return Collections.unmodifiableCollection(this.miners.values());
    }

    public void putMiner(@NotNull AstroMinerRecord record) {
        this.miners.put(record.minerId, record);
        this.setDirty();
    }

    public void removeMiner(@NotNull UUID id) {
        if (this.miners.remove(id) != null) {
            this.setDirty();
        }
    }

    public @NotNull LongOpenHashSet depletedCells() {
        return this.depletedAsteroidCells;
    }

    public boolean isCellDepleted(long cellKey) {
        return this.depletedAsteroidCells.contains(cellKey);
    }

    public int getPartialCutoffY(long cellKey) {
        return this.partialAsteroidCutoffY.get(cellKey);
    }

    public boolean hasDepletions() {
        return !this.depletedAsteroidCells.isEmpty() || !this.partialAsteroidCutoffY.isEmpty();
    }

    public void markCellDepleted(long cellKey) {
        this.partialAsteroidCutoffY.remove(cellKey);
        if (this.depletedAsteroidCells.add(cellKey)) {
            this.depletionRevision++;
            this.setDirty();
        }
    }

    public void updatePartialCutoffY(long cellKey, int cutoffY) {
        if (this.depletedAsteroidCells.contains(cellKey)) {
            return;
        }
        int prev = this.partialAsteroidCutoffY.get(cellKey);
        if (cutoffY < prev) {
            this.partialAsteroidCutoffY.put(cellKey, cutoffY);
            this.depletionRevision++;
            this.setDirty();
        }
    }

    public int getDepletionRevision() {
        return this.depletionRevision;
    }

    public boolean isChunkCarvedCurrent(long chunkKey) {
        return this.carvedChunks.get(chunkKey) >= this.depletionRevision;
    }

    public void markChunkCarved(long chunkKey) {
        if (this.carvedChunks.get(chunkKey) != this.depletionRevision) {
            this.carvedChunks.put(chunkKey, this.depletionRevision);
            this.setDirty();
        }
    }

    public void addPendingBaseDeposit(@NotNull BlockPos basePos, @NotNull List<ItemStack> stacks) {
        if (stacks.isEmpty()) {
            return;
        }
        List<ItemStack> list = this.pendingBaseDeposits.computeIfAbsent(basePos.immutable(), k -> new ArrayList<>());
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack rem = stack.copy();
            for (ItemStack existing : list) {
                if (ItemStack.isSameItemSameComponents(existing, rem)) {
                    int space = existing.getMaxStackSize() - existing.getCount();
                    if (space > 0) {
                        int move = Math.min(space, rem.getCount());
                        existing.grow(move);
                        rem.shrink(move);
                        if (rem.isEmpty()) {
                            break;
                        }
                    }
                }
            }
            while (!rem.isEmpty()) {
                int take = Math.min(rem.getCount(), rem.getMaxStackSize());
                list.add(rem.split(take));
            }
        }
        this.setDirty();
    }

    public @NotNull List<ItemStack> drainPendingBaseDeposits(@NotNull BlockPos basePos) {
        List<ItemStack> removed = this.pendingBaseDeposits.remove(basePos);
        if (removed == null || removed.isEmpty()) {
            return List.of();
        }
        this.setDirty();
        return removed;
    }

    public int getPendingDepositCount(@NotNull BlockPos basePos) {
        List<ItemStack> list = this.pendingBaseDeposits.get(basePos);
        if (list == null) {
            return 0;
        }
        int total = 0;
        for (ItemStack s : list) {
            total += s.getCount();
        }
        return total;
    }

    public void clearAllForTest() {
        this.miners.clear();
        this.depletedAsteroidCells.clear();
        this.partialAsteroidCutoffY.clear();
        this.pendingBaseDeposits.clear();
        this.carvedChunks.clear();
        this.depletionRevision = 1;
        this.setDirty();
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putInt("DepletionRevision", this.depletionRevision);

        ListTag minerList = new ListTag();
        for (AstroMinerRecord rec : this.miners.values()) {
            minerList.add(rec.save(registries));
        }
        tag.put("Miners", minerList);

        tag.putLongArray("DepletedCells", this.depletedAsteroidCells.toLongArray());

        long[] partialKeys = new long[this.partialAsteroidCutoffY.size()];
        int[] partialVals = new int[this.partialAsteroidCutoffY.size()];
        int idx = 0;
        for (Long2IntMap.Entry e : this.partialAsteroidCutoffY.long2IntEntrySet()) {
            partialKeys[idx] = e.getLongKey();
            partialVals[idx] = e.getIntValue();
            idx++;
        }
        tag.putLongArray("PartialKeys", partialKeys);
        tag.putIntArray("PartialCutoffs", partialVals);

        long[] chunkKeys = new long[this.carvedChunks.size()];
        int[] chunkRevs = new int[this.carvedChunks.size()];
        idx = 0;
        for (Long2IntMap.Entry e : this.carvedChunks.long2IntEntrySet()) {
            chunkKeys[idx] = e.getLongKey();
            chunkRevs[idx] = e.getIntValue();
            idx++;
        }
        tag.putLongArray("CarvedChunkKeys", chunkKeys);
        tag.putIntArray("CarvedChunkRevs", chunkRevs);

        ListTag pendingList = new ListTag();
        for (Map.Entry<BlockPos, List<ItemStack>> entry : this.pendingBaseDeposits.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            CompoundTag depTag = new CompoundTag();
            depTag.putLong("Pos", entry.getKey().asLong());
            ListTag itemsTag = new ListTag();
            for (ItemStack stack : entry.getValue()) {
                if (!stack.isEmpty()) {
                    itemsTag.add(stack.save(registries));
                }
            }
            depTag.put("Items", itemsTag);
            pendingList.add(depTag);
        }
        tag.put("PendingDeposits", pendingList);
        return tag;
    }

    public static @NotNull AsteroidMiningSavedData load(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        AsteroidMiningSavedData data = new AsteroidMiningSavedData();
        data.depletionRevision = Math.max(1, tag.getInt("DepletionRevision"));

        ListTag minerList = tag.getList("Miners", Tag.TAG_COMPOUND);
        for (int i = 0; i < minerList.size(); i++) {
            AstroMinerRecord rec = AstroMinerRecord.load(minerList.getCompound(i), registries);
            data.miners.put(rec.minerId, rec);
        }

        for (long cellKey : tag.getLongArray("DepletedCells")) {
            data.depletedAsteroidCells.add(cellKey);
        }

        long[] partialKeys = tag.getLongArray("PartialKeys");
        int[] partialVals = tag.getIntArray("PartialCutoffs");
        int pLen = Math.min(partialKeys.length, partialVals.length);
        for (int i = 0; i < pLen; i++) {
            data.partialAsteroidCutoffY.put(partialKeys[i], partialVals[i]);
        }

        long[] chunkKeys = tag.getLongArray("CarvedChunkKeys");
        int[] chunkRevs = tag.getIntArray("CarvedChunkRevs");
        int cLen = Math.min(chunkKeys.length, chunkRevs.length);
        for (int i = 0; i < cLen; i++) {
            data.carvedChunks.put(chunkKeys[i], chunkRevs[i]);
        }

        ListTag pendingList = tag.getList("PendingDeposits", Tag.TAG_COMPOUND);
        for (int i = 0; i < pendingList.size(); i++) {
            CompoundTag depTag = pendingList.getCompound(i);
            BlockPos pos = BlockPos.of(depTag.getLong("Pos"));
            ListTag itemsTag = depTag.getList("Items", Tag.TAG_COMPOUND);
            List<ItemStack> stacks = new ArrayList<>();
            for (int j = 0; j < itemsTag.size(); j++) {
                ItemStack.parse(registries, itemsTag.getCompound(j)).ifPresent(stacks::add);
            }
            if (!stacks.isEmpty()) {
                data.pendingBaseDeposits.put(pos, stacks);
            }
        }
        return data;
    }
}
