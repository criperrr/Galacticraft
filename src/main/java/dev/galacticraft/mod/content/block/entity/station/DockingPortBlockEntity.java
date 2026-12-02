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

package dev.galacticraft.mod.content.block.entity.station;

import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.station.DockingPortBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Tracks docking reservations, corridor clearance, and docked rocket references for a
 * {@link DockingPortBlock}.
 */
public class DockingPortBlockEntity extends BlockEntity {
    private static final String NBT_DOCKED_UUID = "DockedRocketUuid";

    private @Nullable UUID reservedRocketUuid;

    public DockingPortBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.DOCKING_PORT, pos, state);
    }

    public Direction getFacing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(DockingPortBlock.FACING) ? state.getValue(DockingPortBlock.FACING) : Direction.EAST;
    }

    public boolean isOccupied(ServerLevel level) {
        if (this.reservedRocketUuid == null) {
            return false;
        }
        Entity entity = level.getEntity(this.reservedRocketUuid);
        if (entity == null || !entity.isAlive()) {
            this.clearReservation(level);
            return false;
        }
        return true;
    }

    public void setApproaching(ServerLevel level, UUID rocketUuid) {
        this.reservedRocketUuid = rocketUuid;
        this.updateStatus(level, DockingPortBlock.DockingStatus.APPROACHING);
        this.setChanged();
    }

    public void setDocked(ServerLevel level, UUID rocketUuid) {
        this.reservedRocketUuid = rocketUuid;
        this.updateStatus(level, DockingPortBlock.DockingStatus.DOCKED);
        this.setChanged();
    }

    public void clearReservation(ServerLevel level) {
        this.reservedRocketUuid = null;
        this.updateStatus(level, DockingPortBlock.DockingStatus.IDLE);
        this.setChanged();
    }

    private void updateStatus(ServerLevel level, DockingPortBlock.DockingStatus status) {
        BlockState state = this.getBlockState();
        if (state.hasProperty(DockingPortBlock.STATUS) && state.getValue(DockingPortBlock.STATUS) != status) {
            level.setBlock(this.worldPosition, state.setValue(DockingPortBlock.STATUS, status), Block.UPDATE_ALL);
        }
    }

    /**
     * Zero-allocation check that a corridor of {@code width x width x length} blocks ahead
     * of this docking collar is clear of solid obstructions.
     */
    public boolean isApproachCorridorClear(ServerLevel level, int corridorWidth, int corridorLength) {
        Direction forward = this.getFacing();
        Direction lateral = forward.getClockWise();
        int half = Math.max(0, corridorWidth / 2);

        int fx = forward.getStepX();
        int fz = forward.getStepZ();
        int lx = lateral.getStepX();
        int lz = lateral.getStepZ();

        int ox = this.worldPosition.getX();
        int oy = this.worldPosition.getY();
        int oz = this.worldPosition.getZ();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dist = 1; dist <= corridorLength; dist++) {
            int cx = ox + fx * dist;
            int cz = oz + fz * dist;
            for (int dy = -half; dy <= half; dy++) {
                int y = oy + dy;
                for (int dl = -half; dl <= half; dl++) {
                    cursor.set(cx + lx * dl, y, cz + lz * dl);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (!state.isAir() && !state.getCollisionShape(level, cursor).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Locates the nearest unoccupied {@link DockingPortBlockEntity} with a clear approach corridor
     * by inspecting loaded chunks' block-entity maps directly (O(blockEntities), zero full-volume scans).
     */
    public static @Nullable DockingPortBlockEntity findAvailableDockingPort(ServerLevel level, BlockPos center, int chunkRadius) {
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        DockingPortBlockEntity best = null;
        double bestDistSqr = Double.MAX_VALUE;

        for (int cx = centerChunkX - chunkRadius; cx <= centerChunkX + chunkRadius; cx++) {
            for (int cz = centerChunkZ - chunkRadius; cz <= centerChunkZ + chunkRadius; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof DockingPortBlockEntity port
                            && !port.isOccupied(level)
                            && port.isApproachCorridorClear(level, 3, 12)) {
                        double distSqr = port.getBlockPos().distSqr(center);
                        if (distSqr < bestDistSqr) {
                            bestDistSqr = distSqr;
                            best = port;
                        }
                    }
                }
            }
        }
        return best;
    }

    public static int countDockingPorts(ServerLevel level, BlockPos center, int chunkRadius) {
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        int count = 0;
        for (int cx = centerChunkX - chunkRadius; cx <= centerChunkX + chunkRadius; cx++) {
            for (int cz = centerChunkZ - chunkRadius; cz <= centerChunkZ + chunkRadius; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof DockingPortBlockEntity) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (this.reservedRocketUuid != null) {
            tag.putUUID(NBT_DOCKED_UUID, this.reservedRocketUuid);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.reservedRocketUuid = tag.hasUUID(NBT_DOCKED_UUID) ? tag.getUUID(NBT_DOCKED_UUID) : null;
    }
}
