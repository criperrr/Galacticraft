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

package dev.galacticraft.mod.gravity;

import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.network.s2c.GravityFieldsSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Coordinates per-dimension artificial gravity fields, dirty-only flood-fill invalidation,
 * and zero-spam S2C synchronization.
 */
@SuppressWarnings("UnstableApiUsage")
public final class GravityFieldManager {
    private GravityFieldManager() {
    }

    public static void init() {
        GravityFieldLookup.setResolver(GravityFieldManager::resolveGravity);
        GravityFieldLookup.setBlockChangeListener(GravityFieldManager::onBlockChanged);
    }

    public static float resolveGravity(Level level, double x, double y, double z, float baseGravity) {
        if (level == null) {
            return baseGravity;
        }
        GravityFieldStorage storage = level.getAttached(GCAttachments.GRAVITY_FIELDS);
        if (storage == null) {
            return baseGravity;
        }
        return storage.resolveGravity(x, y, z, baseGravity);
    }

    public static @Nullable GravityFieldEntry getField(Level level, BlockPos origin) {
        if (level == null) {
            return null;
        }
        GravityFieldStorage storage = level.getAttached(GCAttachments.GRAVITY_FIELDS);
        return storage != null ? storage.get(origin) : null;
    }

    public static void putField(ServerLevel level, GravityFieldEntry entry) {
        GravityFieldStorage storage = level.getAttachedOrCreate(GCAttachments.GRAVITY_FIELDS);
        storage.put(entry);
        broadcastToLevel(level, storage);
    }

    public static void removeField(ServerLevel level, BlockPos origin) {
        GravityFieldStorage storage = level.getAttached(GCAttachments.GRAVITY_FIELDS);
        if (storage != null && storage.remove(origin)) {
            broadcastToLevel(level, storage);
        }
    }

    /**
     * Called from {@code LevelChunkMixin#setBlockState} with O(1) early-exit when no
     * {@link GravityMode#SEALED_FLOOD_FILL} fields exist in the dimension.
     */
    public static void onBlockChanged(Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) {
            return;
        }
        GravityFieldStorage storage = level.getAttached(GCAttachments.GRAVITY_FIELDS);
        if (storage == null || !storage.hasFloodFillFields()) {
            return;
        }
        storage.markAffectedFloodFillDirty(pos.getX(), pos.getY(), pos.getZ());
    }

    public static boolean consumeDirty(ServerLevel level, BlockPos origin) {
        GravityFieldStorage storage = level.getAttached(GCAttachments.GRAVITY_FIELDS);
        return storage != null && storage.consumeDirty(origin);
    }

    public static void syncToPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        GravityFieldStorage storage = level.getAttached(GCAttachments.GRAVITY_FIELDS);
        List<GravityFieldEntry> entries = storage != null ? storage.snapshotList() : List.of();
        ServerPlayNetworking.send(player, new GravityFieldsSyncPayload(level.dimension().location(), entries));
    }

    public static void broadcastToLevel(ServerLevel level, GravityFieldStorage storage) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        GravityFieldsSyncPayload payload = new GravityFieldsSyncPayload(level.dimension().location(), storage.snapshotList());
        for (int i = 0, size = players.size(); i < size; i++) {
            ServerPlayNetworking.send(players.get(i), payload);
        }
    }

    public static void applyClientSync(Level clientLevel, ResourceLocation dimensionId, List<GravityFieldEntry> entries) {
        if (clientLevel == null || !clientLevel.dimension().location().equals(dimensionId)) {
            return;
        }
        GravityFieldStorage storage = clientLevel.getAttachedOrCreate(GCAttachments.GRAVITY_FIELDS);
        storage.replaceAll(entries);
    }
}
