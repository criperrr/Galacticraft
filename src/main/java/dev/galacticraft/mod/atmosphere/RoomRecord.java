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

import dev.galacticraft.api.atmosphere.AtmosphereState;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Mutable runtime representation of a persistent pressurized room (ADR-002 / ADR-006).
 */
public final class RoomRecord {
    public final int id;
    public int volume;
    public double airUnits;
    public double breathableFraction;
    public @NotNull AtmosphereState state;
    public boolean bitSetBreathable;

    public final LongOpenHashSet interior = new LongOpenHashSet();
    public final LongOpenHashSet shell = new LongOpenHashSet();
    public final LongOpenHashSet sealers = new LongOpenHashSet();
    public final Long2ObjectOpenHashMap<BreachInfo> breaches = new Long2ObjectOpenHashMap<>();

    public int minX = Integer.MAX_VALUE;
    public int minY = Integer.MAX_VALUE;
    public int minZ = Integer.MAX_VALUE;
    public int maxX = Integer.MIN_VALUE;
    public int maxY = Integer.MIN_VALUE;
    public int maxZ = Integer.MIN_VALUE;

    public long roomAdjacentMergeTicks = 0L;
    public long nextExpansionCheckTick = 0L;
    public boolean rebuildPending = false;
    public long lastSyncTick = Long.MIN_VALUE;
    public int lastComparatorSignal = -1;
    public AtmosphereState lastNotifiedState = null;

    public RoomRecord(int id) {
        this.id = id;
        this.volume = 1;
        this.airUnits = 0.0;
        this.breathableFraction = 1.0;
        this.state = AtmosphereState.REPRESSURIZING;
        this.bitSetBreathable = false;
    }

    public double pressure() {
        return this.volume > 0 ? this.airUnits / this.volume : 0.0;
    }

    public double breathablePressure() {
        return pressure() * this.breathableFraction;
    }

    public int comparatorSignal() {
        double p = Mth.clamp(pressure(), 0.0, 1.0);
        if (p <= 0.01) {
            return 0;
        }
        return Mth.clamp((int) Math.round(p * 15.0), 1, 15);
    }

    public void recomputeBounds() {
        int lx = Integer.MAX_VALUE;
        int ly = Integer.MAX_VALUE;
        int lz = Integer.MAX_VALUE;
        int hx = Integer.MIN_VALUE;
        int hy = Integer.MIN_VALUE;
        int hz = Integer.MIN_VALUE;
        LongIterator it = this.interior.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            int x = BlockPos.getX(packed);
            int y = BlockPos.getY(packed);
            int z = BlockPos.getZ(packed);
            if (x < lx) lx = x;
            if (y < ly) ly = y;
            if (z < lz) lz = z;
            if (x > hx) hx = x;
            if (y > hy) hy = y;
            if (z > hz) hz = z;
        }
        this.minX = lx;
        this.minY = ly;
        this.minZ = lz;
        this.maxX = hx;
        this.maxY = hy;
        this.maxZ = hz;
        this.volume = Math.max(1, this.interior.size());
    }

    public boolean containsOrNear(double x, double y, double z, double margin) {
        if (this.minX > this.maxX) {
            return false;
        }
        return x >= this.minX - margin && x <= this.maxX + 1.0 + margin
                && y >= this.minY - margin && y <= this.maxY + 1.0 + margin
                && z >= this.minZ - margin && z <= this.maxZ + 1.0 + margin;
    }

    public @Nullable BlockPos nearestBreach(double x, double y, double z) {
        if (this.breaches.isEmpty()) {
            return null;
        }
        long bestPacked = 0L;
        double bestDistSq = Double.MAX_VALUE;
        for (BreachInfo breach : this.breaches.values()) {
            long packed = breach.packedPos();
            double dx = (BlockPos.getX(packed) + 0.5) - x;
            double dy = (BlockPos.getY(packed) + 0.5) - y;
            double dz = (BlockPos.getZ(packed) + 0.5) - z;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                bestPacked = packed;
            }
        }
        return bestDistSq < Double.MAX_VALUE ? BlockPos.of(bestPacked) : null;
    }

    public @NotNull CompoundTag save(int maxShellBlocks) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", this.id);
        tag.putInt("volume", this.volume);
        tag.putDouble("n", this.airUnits);
        tag.putDouble("f", this.breathableFraction);
        tag.putString("state", this.state.getSerializedName());
        tag.putBoolean("bitSetBreathable", this.bitSetBreathable);
        tag.putLongArray("interior", toCappedArray(this.interior, maxShellBlocks * 2));
        tag.putLongArray("shell", toCappedArray(this.shell, maxShellBlocks));
        tag.putLongArray("sealers", this.sealers.toLongArray());

        ListTag breachList = new ListTag();
        for (BreachInfo breach : this.breaches.values()) {
            CompoundTag bTag = new CompoundTag();
            bTag.putLong("pos", breach.packedPos());
            bTag.putByte("face", (byte) breach.inwardFace().get3DDataValue());
            bTag.putByte("kind", (byte) breach.kind().ordinal());
            bTag.putInt("adj", breach.adjacentRoomId());
            bTag.putFloat("area", breach.area());
            bTag.putLong("opened", breach.openedAtTick());
            breachList.add(bTag);
        }
        tag.put("breaches", breachList);
        return tag;
    }

    public static @NotNull RoomRecord load(@NotNull CompoundTag tag) {
        RoomRecord room = new RoomRecord(tag.getInt("id"));
        room.volume = Math.max(1, tag.getInt("volume"));
        room.airUnits = Math.max(0.0, tag.getDouble("n"));
        room.breathableFraction = Mth.clamp(tag.contains("f") ? tag.getDouble("f") : 1.0, 0.0, 1.0);
        room.state = AtmosphereState.fromName(tag.getString("state"));
        room.bitSetBreathable = tag.getBoolean("bitSetBreathable");

        for (long packed : tag.getLongArray("interior")) {
            room.interior.add(packed);
        }
        for (long packed : tag.getLongArray("shell")) {
            room.shell.add(packed);
        }
        for (long packed : tag.getLongArray("sealers")) {
            room.sealers.add(packed);
        }
        ListTag breachList = tag.getList("breaches", Tag.TAG_COMPOUND);
        for (int i = 0; i < breachList.size(); i++) {
            CompoundTag bTag = breachList.getCompound(i);
            long packed = bTag.getLong("pos");
            Direction face = Direction.from3DDataValue(bTag.getByte("face") & 0xFF);
            BreachKind[] kinds = BreachKind.values();
            int kindIdx = bTag.getByte("kind") & 0xFF;
            BreachKind kind = kindIdx < kinds.length ? kinds[kindIdx] : BreachKind.VACUUM;
            int adj = bTag.getInt("adj");
            float area = bTag.contains("area") ? bTag.getFloat("area") : 1.0F;
            long opened = bTag.getLong("opened");
            room.breaches.put(packed, new BreachInfo(packed, face, kind, adj, area, opened));
        }
        if (!room.interior.isEmpty()) {
            room.recomputeBounds();
        }
        return room;
    }

    private static long[] toCappedArray(@NotNull LongOpenHashSet set, int cap) {
        int size = Math.min(set.size(), Math.max(1, cap));
        long[] arr = new long[size];
        LongIterator it = set.iterator();
        int idx = 0;
        while (it.hasNext() && idx < size) {
            arr[idx++] = it.nextLong();
        }
        return arr;
    }
}
