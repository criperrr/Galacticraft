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

package dev.galacticraft.mod.world.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global Overworld-backed {@link SavedData} indexing Launch Controller frequencies
 * to interdimensional {@link GlobalPos} coordinates.
 */
public final class LaunchFrequencySavedData extends SavedData {
    public static final int UNSET_FREQUENCY = 0;
    public static final int MIN_FREQUENCY = 1;
    public static final int MAX_FREQUENCY = 999_999;

    private static final String DATA_NAME = "galacticraft_launch_frequencies";
    private static final Factory<LaunchFrequencySavedData> FACTORY = new Factory<>(
            LaunchFrequencySavedData::new,
            LaunchFrequencySavedData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<Integer, GlobalPos> frequencyToPos = new LinkedHashMap<>();
    private final Map<GlobalPos, Integer> posToFrequency = new HashMap<>();

    public static @NotNull LaunchFrequencySavedData get(@NotNull MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static int clampFrequency(int frequency) {
        if (frequency <= UNSET_FREQUENCY) {
            return UNSET_FREQUENCY;
        }
        return Math.min(frequency, MAX_FREQUENCY);
    }

    /**
     * Registers or updates the local frequency owned by {@code pos}.
     * Passing {@link #UNSET_FREQUENCY} removes any previous registration for {@code pos}.
     *
     * @return {@code true} if the frequency was claimed or cleared, or {@code false} on collision
     *         with a different controller position.
     */
    public boolean registerFrequency(int rawFrequency, @NotNull GlobalPos pos) {
        int frequency = clampFrequency(rawFrequency);
        GlobalPos immutablePos = GlobalPos.of(pos.dimension(), pos.pos().immutable());

        if (frequency == UNSET_FREQUENCY) {
            this.unregisterAt(immutablePos);
            return true;
        }

        GlobalPos existingOwner = this.frequencyToPos.get(frequency);
        if (existingOwner != null && !existingOwner.equals(immutablePos)) {
            return false;
        }

        Integer previousFreq = this.posToFrequency.get(immutablePos);
        if (previousFreq != null && previousFreq == frequency && immutablePos.equals(existingOwner)) {
            return true;
        }
        if (previousFreq != null) {
            this.frequencyToPos.remove(previousFreq);
        }

        this.frequencyToPos.put(frequency, immutablePos);
        this.posToFrequency.put(immutablePos, frequency);
        this.setDirty();
        return true;
    }

    /**
     * Removes any frequency registered to {@code pos}.
     */
    public void unregisterAt(@NotNull GlobalPos pos) {
        GlobalPos immutablePos = GlobalPos.of(pos.dimension(), pos.pos().immutable());
        Integer existingFreq = this.posToFrequency.remove(immutablePos);
        if (existingFreq != null) {
            GlobalPos mapped = this.frequencyToPos.get(existingFreq);
            if (immutablePos.equals(mapped)) {
                this.frequencyToPos.remove(existingFreq);
            }
            this.setDirty();
        }
    }

    /**
     * Removes a stale frequency mapping if it still points to {@code expectedPos}.
     */
    public void unregisterFrequencyIfMatches(int frequency, @NotNull GlobalPos expectedPos) {
        GlobalPos immutablePos = GlobalPos.of(expectedPos.dimension(), expectedPos.pos().immutable());
        GlobalPos current = this.frequencyToPos.get(frequency);
        if (immutablePos.equals(current)) {
            this.frequencyToPos.remove(frequency);
            this.posToFrequency.remove(immutablePos);
            this.setDirty();
        }
    }

    public @Nullable GlobalPos resolve(int frequency) {
        if (frequency <= UNSET_FREQUENCY) {
            return null;
        }
        return this.frequencyToPos.get(frequency);
    }

    public int getFrequencyAt(@NotNull GlobalPos pos) {
        Integer freq = this.posToFrequency.get(GlobalPos.of(pos.dimension(), pos.pos().immutable()));
        return freq != null ? freq : UNSET_FREQUENCY;
    }

    public boolean isFrequencyConflict(int rawFrequency, @NotNull GlobalPos selfPos) {
        int frequency = clampFrequency(rawFrequency);
        if (frequency == UNSET_FREQUENCY) {
            return false;
        }
        GlobalPos owner = this.frequencyToPos.get(frequency);
        return owner != null && !owner.equals(GlobalPos.of(selfPos.dimension(), selfPos.pos().immutable()));
    }

    public @NotNull Map<Integer, GlobalPos> allEntries() {
        return Collections.unmodifiableMap(this.frequencyToPos);
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<Integer, GlobalPos> entry : this.frequencyToPos.entrySet()) {
            CompoundTag item = new CompoundTag();
            item.putInt("Frequency", entry.getKey());
            item.putString("Dimension", entry.getValue().dimension().location().toString());
            item.putLong("Pos", entry.getValue().pos().asLong());
            list.add(item);
        }
        tag.put("Entries", list);
        return tag;
    }

    private static @NotNull LaunchFrequencySavedData load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        LaunchFrequencySavedData data = new LaunchFrequencySavedData();
        if (tag.contains("Entries", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag item = list.getCompound(i);
                int frequency = clampFrequency(item.getInt("Frequency"));
                ResourceLocation dimId = ResourceLocation.tryParse(item.getString("Dimension"));
                if (frequency <= UNSET_FREQUENCY || dimId == null || !item.contains("Pos", Tag.TAG_LONG)) {
                    continue;
                }
                ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimId);
                BlockPos blockPos = BlockPos.of(item.getLong("Pos")).immutable();
                GlobalPos globalPos = GlobalPos.of(dimension, blockPos);
                if (!data.frequencyToPos.containsKey(frequency) && !data.posToFrequency.containsKey(globalPos)) {
                    data.frequencyToPos.put(frequency, globalPos);
                    data.posToFrequency.put(globalPos, frequency);
                }
            }
        }
        return data;
    }
}
