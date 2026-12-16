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

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

/**
 * Per-dimension persistent storage for pressurized atmospheric rooms (ADR-006).
 * Uses a flat {@link SavedData} identifier (no slashes) and an explicit {@code schemaVersion}
 * so relogging or chunk reloads never artificially repressurize breached habitats.
 */
public final class RoomRegistrySavedData extends SavedData {
    public static final String DATA_NAME = "galacticraft_rooms";
    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int DEFAULT_MAX_SHELL_BLOCKS = 8192;

    private static final Factory<RoomRegistrySavedData> FACTORY = new Factory<>(
            RoomRegistrySavedData::new,
            RoomRegistrySavedData::load,
            null
    );

    private int nextRoomId = 1;
    private int maxRoomsCap = 512;
    private int maxShellCap = DEFAULT_MAX_SHELL_BLOCKS;
    private final Int2ObjectOpenHashMap<RoomRecord> rooms = new Int2ObjectOpenHashMap<>();

    public RoomRegistrySavedData() {
    }

    public static @NotNull RoomRegistrySavedData get(@NotNull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public void configureCaps(int maxRooms, int maxShellBlocks) {
        this.maxRoomsCap = Math.max(16, maxRooms);
        this.maxShellCap = Math.max(256, maxShellBlocks);
    }

    public int allocateRoomId() {
        int id = this.nextRoomId++;
        if (this.nextRoomId <= 0) {
            this.nextRoomId = 1;
        }
        this.setDirty();
        return id;
    }

    public @NotNull Int2ObjectOpenHashMap<RoomRecord> rooms() {
        return this.rooms;
    }

    public int maxRoomsCap() {
        return this.maxRoomsCap;
    }

    public static @NotNull RoomRegistrySavedData load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        RoomRegistrySavedData data = new RoomRegistrySavedData();
        int schemaVersion = tag.contains("schemaVersion") ? tag.getInt("schemaVersion") : CURRENT_SCHEMA_VERSION;
        data.nextRoomId = Math.max(1, tag.getInt("nextRoomId"));

        // Future schema migrations hook cleanly here on schemaVersion < CURRENT_SCHEMA_VERSION
        if (schemaVersion <= CURRENT_SCHEMA_VERSION) {
            ListTag list = tag.getList("rooms", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                RoomRecord room = RoomRecord.load(list.getCompound(i));
                if (room.id > 0 && !room.interior.isEmpty()) {
                    data.rooms.put(room.id, room);
                    if (room.id >= data.nextRoomId) {
                        data.nextRoomId = room.id + 1;
                    }
                }
            }
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        tag.putInt("schemaVersion", CURRENT_SCHEMA_VERSION);
        tag.putInt("nextRoomId", this.nextRoomId);

        ListTag list = new ListTag();
        int count = 0;
        for (RoomRecord room : this.rooms.values()) {
            if (count >= this.maxRoomsCap) {
                break;
            }
            if (!room.interior.isEmpty()) {
                list.add(room.save(this.maxShellCap));
                count++;
            }
        }
        tag.put("rooms", list);
        return tag;
    }
}
