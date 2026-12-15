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

package dev.galacticraft.mod.machine;

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-level coordinator for {@link OxygenSealerBlockEntity} instances and the persistent
 * lumped-mass {@link RoomRegistry} engine on server dimensions.
 */
public class SealerManager {
    public static final int MAX_SEALER_VOLUME = 1024;

    private final Level level;
    private final Map<BlockPos, OxygenSealerBlockEntity> sealers = new HashMap<>();
    private final @Nullable RoomRegistry roomRegistry;

    public SealerManager(Level level) {
        this.level = level;
        this.roomRegistry = level instanceof ServerLevel serverLevel
                ? new RoomRegistry(serverLevel, this.sealers)
                : null;
    }

    public void tick() {
        if (this.roomRegistry != null) {
            this.roomRegistry.tick();
        }
    }

    public void updateSealedBlocks() {
        if (this.roomRegistry != null) {
            this.roomRegistry.markDiscoveryDirty();
            this.roomRegistry.tick();
        }
    }

    public boolean isBlockSealed(BlockPos pos) {
        if (this.roomRegistry != null) {
            return this.roomRegistry.isBlockBreathableInRoom(pos);
        }
        return this.level.isBreathable(pos);
    }

    public @Nullable RoomRegistry getRoomRegistry() {
        return this.roomRegistry;
    }

    public void onBlockChanged(@NotNull BlockPos pos, @NotNull BlockState oldState, @NotNull BlockState newState) {
        if (this.roomRegistry != null) {
            this.roomRegistry.onBlockChanged(pos, oldState, newState);
        }
    }

    public void onChunkUnload(@NotNull ChunkPos pos) {
        if (this.roomRegistry != null) {
            this.roomRegistry.onChunkUnload(pos);
        }
    }

    public void onChunkLoad(@NotNull ChunkPos pos) {
        if (this.roomRegistry != null) {
            this.roomRegistry.onChunkLoad(pos);
        }
    }

    public void markDiscoveryDirty() {
        if (this.roomRegistry != null) {
            this.roomRegistry.markDiscoveryDirty();
        }
    }

    public void addSealer(OxygenSealerBlockEntity sealer) {
        BlockPos pos = sealer.getBlockPos();
        Constant.LOGGER.debug("Adding sealer at {} in dimension {}", pos, level.dimension().location());
        this.sealers.put(pos, sealer);
        markDiscoveryDirty();
    }

    public void removeSealer(OxygenSealerBlockEntity sealer) {
        BlockPos pos = sealer.getBlockPos();
        Constant.LOGGER.debug("Removing sealer at {} in dimension {}", pos, level.dimension().location());
        this.sealers.remove(pos);
        if (this.roomRegistry != null) {
            this.roomRegistry.onSealerRemoved(pos);
        }
    }
}
