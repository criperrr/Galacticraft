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

import dev.galacticraft.mod.content.block.entity.ModularPadHost;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Global Overworld-backed {@link SavedData} indexing Launch Controller frequencies
 * to interdimensional {@link GlobalPos} coordinates, human-readable platform names,
 * and pad archetypes (VAB hangar vs. standalone landing pad).
 */
public final class LaunchFrequencySavedData extends SavedData {
    public static final int UNSET_FREQUENCY = 0;
    public static final int MIN_FREQUENCY = 1;
    public static final int MAX_FREQUENCY = 999_999;
    public static final int AUTO_ALLOCATE_START = 100;

    private static final String DATA_NAME = "galacticraft_launch_frequencies";
    private static final Factory<LaunchFrequencySavedData> FACTORY = new Factory<>(
            LaunchFrequencySavedData::new,
            LaunchFrequencySavedData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    public record PadRegistration(
            int frequency,
            @NotNull GlobalPos pos,
            @NotNull String name,
            boolean landingPadOnly
    ) {
        public @NotNull String displayName() {
            return !this.name.isBlank() ? this.name : ("Pad #" + this.frequency);
        }
    }

    private final Map<Integer, PadRegistration> frequencyToReg = new LinkedHashMap<>();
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
     * Finds the first free frequency starting from {@link #AUTO_ALLOCATE_START} so players
     * who name a platform without picking a manual number get an automatic unique channel.
     */
    public int allocateFreeFrequency() {
        int candidate = AUTO_ALLOCATE_START;
        while (candidate <= MAX_FREQUENCY && this.frequencyToReg.containsKey(candidate)) {
            candidate++;
        }
        return candidate <= MAX_FREQUENCY ? candidate : MIN_FREQUENCY;
    }

    public boolean registerFrequency(int rawFrequency, @NotNull GlobalPos pos) {
        return this.registerFrequency(rawFrequency, pos, "", false);
    }

    /**
     * Registers or updates the local frequency and display name owned by {@code pos}.
     * Passing {@link #UNSET_FREQUENCY} removes any previous registration for {@code pos}.
     *
     * @return {@code true} if the frequency was claimed or cleared, or {@code false} on collision
     *         with a different controller position.
     */
    public boolean registerFrequency(int rawFrequency, @NotNull GlobalPos pos, @Nullable String rawName, boolean landingPadOnly) {
        int frequency = clampFrequency(rawFrequency);
        GlobalPos immutablePos = GlobalPos.of(pos.dimension(), pos.pos().immutable());
        String cleanName = ModularPadHost.sanitizePadName(rawName);

        if (frequency == UNSET_FREQUENCY) {
            this.unregisterAt(immutablePos);
            return true;
        }

        PadRegistration existing = this.frequencyToReg.get(frequency);
        if (existing != null && !existing.pos().equals(immutablePos)) {
            return false;
        }

        Integer previousFreq = this.posToFrequency.get(immutablePos);
        if (previousFreq != null
                && previousFreq == frequency
                && existing != null
                && existing.pos().equals(immutablePos)
                && existing.name().equals(cleanName)
                && existing.landingPadOnly() == landingPadOnly) {
            return true;
        }
        if (previousFreq != null && previousFreq != frequency) {
            this.frequencyToReg.remove(previousFreq);
        }

        this.frequencyToReg.put(frequency, new PadRegistration(frequency, immutablePos, cleanName, landingPadOnly));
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
            PadRegistration mapped = this.frequencyToReg.get(existingFreq);
            if (mapped != null && immutablePos.equals(mapped.pos())) {
                this.frequencyToReg.remove(existingFreq);
            }
            this.setDirty();
        }
    }

    /**
     * Removes a stale frequency mapping if it still points to {@code expectedPos}.
     */
    public void unregisterFrequencyIfMatches(int frequency, @NotNull GlobalPos expectedPos) {
        GlobalPos immutablePos = GlobalPos.of(expectedPos.dimension(), expectedPos.pos().immutable());
        PadRegistration current = this.frequencyToReg.get(frequency);
        if (current != null && immutablePos.equals(current.pos())) {
            this.frequencyToReg.remove(frequency);
            this.posToFrequency.remove(immutablePos);
            this.setDirty();
        }
    }

    public @Nullable GlobalPos resolve(int frequency) {
        PadRegistration reg = this.resolveRegistration(frequency);
        return reg != null ? reg.pos() : null;
    }

    public @Nullable PadRegistration resolveRegistration(int frequency) {
        if (frequency <= UNSET_FREQUENCY) {
            return null;
        }
        return this.frequencyToReg.get(frequency);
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
        PadRegistration owner = this.frequencyToReg.get(frequency);
        return owner != null && !owner.pos().equals(GlobalPos.of(selfPos.dimension(), selfPos.pos().immutable()));
    }

    public @NotNull Map<Integer, GlobalPos> allEntries() {
        Map<Integer, GlobalPos> map = new LinkedHashMap<>();
        for (PadRegistration reg : this.frequencyToReg.values()) {
            map.put(reg.frequency(), reg.pos());
        }
        return Collections.unmodifiableMap(map);
    }

    public @NotNull List<PadRegistration> allRegistrations() {
        List<PadRegistration> list = new ArrayList<>(this.frequencyToReg.values());
        list.sort(Comparator.comparingInt(PadRegistration::frequency));
        return Collections.unmodifiableList(list);
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (PadRegistration reg : this.frequencyToReg.values()) {
            CompoundTag item = new CompoundTag();
            item.putInt("Frequency", reg.frequency());
            item.putString("Dimension", reg.pos().dimension().location().toString());
            item.putLong("Pos", reg.pos().pos().asLong());
            if (!reg.name().isEmpty()) {
                item.putString("Name", reg.name());
            }
            if (reg.landingPadOnly()) {
                item.putBoolean("LandingPadOnly", true);
            }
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
                String name = item.contains("Name", Tag.TAG_STRING)
                        ? ModularPadHost.sanitizePadName(item.getString("Name"))
                        : "";
                boolean landingOnly = item.getBoolean("LandingPadOnly");
                if (!data.frequencyToReg.containsKey(frequency) && !data.posToFrequency.containsKey(globalPos)) {
                    data.frequencyToReg.put(frequency, new PadRegistration(frequency, globalPos, name, landingOnly));
                    data.posToFrequency.put(globalPos, frequency);
                }
            }
        }
        return data;
    }
}
