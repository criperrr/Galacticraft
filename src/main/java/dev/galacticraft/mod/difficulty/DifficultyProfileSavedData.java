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

package dev.galacticraft.mod.difficulty;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.network.s2c.SyncDifficultyPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Overworld-stored {@link SavedData} persisting the active {@link GCModDifficulty} profile
 * globally across all dimensions and space stations in a world.
 */
public class DifficultyProfileSavedData extends SavedData {
    public static final String DATA_NAME = "galacticraft_difficulty";
    private static final String KEY_DIFFICULTY = "difficulty";
    private static final String KEY_CHOSEN = "chosen";
    private static final Factory<DifficultyProfileSavedData> FACTORY = new Factory<>(
            DifficultyProfileSavedData::new,
            DifficultyProfileSavedData::load,
            null
    );

    private record CachedEntry(MinecraftServer server, DifficultyProfileSavedData data) {
    }

    private static volatile @Nullable CachedEntry cache = null;

    private GCModDifficulty difficulty;
    private boolean chosen;

    public DifficultyProfileSavedData() {
        this.difficulty = GCModDifficulty.fromName(Galacticraft.CONFIG.defaultWorldDifficulty());
        this.chosen = false;
    }

    public static @NotNull DifficultyProfileSavedData get(@NotNull MinecraftServer server) {
        CachedEntry cached = cache;
        if (cached != null && cached.server == server) {
            return cached.data;
        }
        ServerLevel overworld = server.overworld();
        DifficultyProfileSavedData data = overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
        cache = new CachedEntry(server, data);
        return data;
    }

    public static @NotNull DifficultyProfileSavedData get(@NotNull ServerLevel level) {
        return get(level.getServer());
    }

    public static @NotNull DifficultyProfileSavedData load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        DifficultyProfileSavedData data = new DifficultyProfileSavedData();
        if (tag.contains(KEY_DIFFICULTY)) {
            data.difficulty = GCModDifficulty.fromName(tag.getString(KEY_DIFFICULTY));
        }
        data.chosen = tag.getBoolean(KEY_CHOSEN);
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        tag.putString(KEY_DIFFICULTY, this.difficulty.getSerializedName());
        tag.putBoolean(KEY_CHOSEN, this.chosen);
        return tag;
    }

    public @NotNull GCModDifficulty getDifficulty() {
        return this.difficulty;
    }

    public boolean isChosen() {
        return this.chosen;
    }

    public void setDifficulty(@NotNull GCModDifficulty difficulty) {
        this.difficulty = difficulty;
        this.chosen = true;
        this.setDirty();
    }

    public void setState(@NotNull GCModDifficulty difficulty, boolean chosen) {
        this.difficulty = difficulty;
        this.chosen = chosen;
        this.setDirty();
    }

    public static boolean canConfigure(@NotNull ServerPlayer player) {
        MinecraftServer server = player.getServer();
        return player.hasPermissions(2) || (server != null && server.isSingleplayerOwner(player.getGameProfile()));
    }

    public static void syncToPlayer(@NotNull ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null || player.connection == null) {
            return;
        }
        DifficultyProfileSavedData data = get(server);
        ServerPlayNetworking.send(player, new SyncDifficultyPayload(
                data.getDifficulty(),
                data.isChosen(),
                canConfigure(player)
        ));
    }

    public static void broadcast(@NotNull MinecraftServer server) {
        DifficultyProfileSavedData data = get(server);
        for (ServerPlayer player : PlayerLookup.all(server)) {
            if (player.connection != null) {
                ServerPlayNetworking.send(player, new SyncDifficultyPayload(
                        data.getDifficulty(),
                        data.isChosen(),
                        canConfigure(player)
                ));
            }
        }
    }
}
