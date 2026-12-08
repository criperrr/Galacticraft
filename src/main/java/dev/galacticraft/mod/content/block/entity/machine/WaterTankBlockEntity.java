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

package dev.galacticraft.mod.content.block.entity.machine;

import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.machine.WaterTankBlock;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Modular Multiblock Water Tank BlockEntity supporting rectangular prisms up to
 * {@value #MAX_HORIZONTAL}x{@value #MAX_HORIZONTAL}x{@value #MAX_HEIGHT} (63 blocks = 504,000 mB).
 * <p>
 * The bottom-northwest corner ({@code minX, minY, minZ}) acts as the controller holding the
 * unified {@link Fluids#WATER} volume; every member block delegates {@link Storage} lookups
 * and bucket interactions directly to the controller.
 */
public class WaterTankBlockEntity extends BlockEntity {
    public static final int MAX_HORIZONTAL = 3;
    public static final int MAX_HEIGHT = 7;
    public static final long CAPACITY_PER_BLOCK_MB = 8_000L; // 8 buckets per block -> 504,000 mB at 3x3x7
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L; // 81 droplets = 1 mB
    private static final Direction[] DIRECTIONS = Direction.values();

    private @Nullable BlockPos controllerPos;
    private int width = 1;
    private int height = 1;
    private int depth = 1;
    private long storedWaterMb = 0L;

    private final TankFluidStorage fluidStorage = new TankFluidStorage();

    public WaterTankBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.WATER_TANK, pos, state);
        this.controllerPos = pos.immutable();
    }

    public boolean isController() {
        return this.controllerPos == null || this.controllerPos.equals(this.worldPosition);
    }

    public @Nullable WaterTankBlockEntity getController() {
        if (isController()) {
            return this;
        }
        if (this.level != null && this.controllerPos != null && this.level.isLoaded(this.controllerPos)
                && this.level.getBlockEntity(this.controllerPos) instanceof WaterTankBlockEntity ctrl) {
            return ctrl;
        }
        return this;
    }

    public Storage<FluidVariant> getFluidStorage() {
        WaterTankBlockEntity ctrl = getController();
        return ctrl != null ? ctrl.fluidStorage : this.fluidStorage;
    }

    public int getTankWidth() {
        return this.width;
    }

    public int getTankHeight() {
        return this.height;
    }

    public int getTankDepth() {
        return this.depth;
    }

    public long getStoredWaterMb() {
        return this.storedWaterMb;
    }

    public void setStoredWaterMbInternal(long mb) {
        this.storedWaterMb = Math.max(0L, Math.min(getTotalCapacityMb(), mb));
        this.setChanged();
        syncClient();
    }

    public long getTotalCapacityMb() {
        return (long) this.width * this.height * this.depth * CAPACITY_PER_BLOCK_MB;
    }

    public float getFillRatio() {
        long cap = getTotalCapacityMb();
        return cap > 0L ? Math.min(1.0F, this.storedWaterMb / (float) cap) : 0.0F;
    }

    public static long computeCapacityMb(int width, int depth, int height) {
        int w = Math.max(1, Math.min(MAX_HORIZONTAL, width));
        int d = Math.max(1, Math.min(MAX_HORIZONTAL, depth));
        int h = Math.max(1, Math.min(MAX_HEIGHT, height));
        return (long) w * d * h * CAPACITY_PER_BLOCK_MB;
    }

    /**
     * Reforms connected tank prisms around {@code seedPos}, preserving all water inside the
     * connected cluster and respecting the strict {@code 3x3x7} rectangular prism limit.
     */
    public static void reformAround(Level level, BlockPos seedPos, @Nullable BlockPos ignoredPos) {
        Set<BlockPos> cluster = collectCluster(level, seedPos, ignoredPos, 160);
        if (cluster.isEmpty()) {
            return;
        }

        // Gather all existing water from previous controllers in this cluster
        long totalWaterMb = 0L;
        for (BlockPos p : cluster) {
            if (level.getBlockEntity(p) instanceof WaterTankBlockEntity be) {
                if (be.isController()) {
                    totalWaterMb += be.storedWaterMb;
                }
                be.storedWaterMb = 0L;
            }
        }

        distributeAndFormPrisms(level, cluster, totalWaterMb);
    }

    public static void reformAfterRemoval(Level level, BlockPos removedPos, long extraWaterMb) {
        Set<BlockPos> cluster = new HashSet<>();
        for (Direction dir : DIRECTIONS) {
            BlockPos adj = removedPos.relative(dir);
            if (level.isLoaded(adj) && level.getBlockState(adj).is(GCBlocks.WATER_TANK)) {
                cluster.addAll(collectCluster(level, adj, removedPos, 160));
            }
        }
        if (cluster.isEmpty()) {
            return;
        }
        long totalWaterMb = extraWaterMb;
        for (BlockPos p : cluster) {
            if (level.getBlockEntity(p) instanceof WaterTankBlockEntity be) {
                if (be.isController()) {
                    totalWaterMb += be.storedWaterMb;
                }
                be.storedWaterMb = 0L;
            }
        }
        distributeAndFormPrisms(level, cluster, totalWaterMb);
    }

    private static Set<BlockPos> collectCluster(Level level, BlockPos start, @Nullable BlockPos ignoredPos, int maxNodes) {
        Set<BlockPos> visited = new HashSet<>();
        if (start.equals(ignoredPos) || !level.isLoaded(start) || !level.getBlockState(start).is(GCBlocks.WATER_TANK)) {
            return visited;
        }
        Queue<BlockPos> q = new ArrayDeque<>();
        visited.add(start.immutable());
        q.add(start.immutable());
        while (!q.isEmpty() && visited.size() < maxNodes) {
            BlockPos cur = q.poll();
            for (Direction dir : DIRECTIONS) {
                BlockPos n = cur.relative(dir);
                if (n.equals(ignoredPos) || visited.contains(n) || !level.isLoaded(n)) {
                    continue;
                }
                if (level.getBlockState(n).is(GCBlocks.WATER_TANK)) {
                    BlockPos imm = n.immutable();
                    visited.add(imm);
                    q.add(imm);
                }
            }
        }
        return visited;
    }

    private static void distributeAndFormPrisms(Level level, Set<BlockPos> cluster, long totalWaterMb) {
        List<BlockPos> remaining = new ArrayList<>(cluster);
        // Sort deterministically by Y, then X, then Z so bottom-northwest corners always form first
        remaining.sort((a, b) -> {
            if (a.getY() != b.getY()) return Integer.compare(a.getY(), b.getY());
            if (a.getX() != b.getX()) return Integer.compare(a.getX(), b.getX());
            return Integer.compare(a.getZ(), b.getZ());
        });

        Set<BlockPos> unassigned = new HashSet<>(remaining);
        long waterLeft = totalWaterMb;

        for (BlockPos origin : remaining) {
            if (!unassigned.contains(origin)) {
                continue;
            }
            // Greedily expand maximal valid rectangular prism up to 3x3x7
            int w = 1;
            while (w < MAX_HORIZONTAL && unassigned.contains(origin.offset(w, 0, 0))) {
                w++;
            }
            int d = 1;
            outerD:
            while (d < MAX_HORIZONTAL) {
                for (int x = 0; x < w; x++) {
                    if (!unassigned.contains(origin.offset(x, 0, d))) {
                        break outerD;
                    }
                }
                d++;
            }
            int h = 1;
            outerH:
            while (h < MAX_HEIGHT) {
                for (int x = 0; x < w; x++) {
                    for (int z = 0; z < d; z++) {
                        if (!unassigned.contains(origin.offset(x, h, z))) {
                            break outerH;
                        }
                    }
                }
                h++;
            }

            long prismCap = computeCapacityMb(w, d, h);
            long assignedWater = Math.min(waterLeft, prismCap);
            waterLeft -= assignedWater;

            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    for (int z = 0; z < d; z++) {
                        BlockPos memberPos = origin.offset(x, y, z);
                        unassigned.remove(memberPos);
                        if (level.getBlockEntity(memberPos) instanceof WaterTankBlockEntity member) {
                            member.controllerPos = origin.immutable();
                            member.width = w;
                            member.height = h;
                            member.depth = d;
                            member.storedWaterMb = memberPos.equals(origin) ? assignedWater : 0L;
                            member.setChanged();
                            member.syncClient();
                        }
                        // Update connected visual blockstate properties strictly inside THIS prism
                        BlockState curState = level.getBlockState(memberPos);
                        if (curState.is(GCBlocks.WATER_TANK)) {
                            BlockState nextState = curState
                                    .setValue(WaterTankBlock.WEST, x > 0)
                                    .setValue(WaterTankBlock.EAST, x < w - 1)
                                    .setValue(WaterTankBlock.DOWN, y > 0)
                                    .setValue(WaterTankBlock.UP, y < h - 1)
                                    .setValue(WaterTankBlock.NORTH, z > 0)
                                    .setValue(WaterTankBlock.SOUTH, z < d - 1);
                            if (!nextState.equals(curState)) {
                                level.setBlock(memberPos, nextState, Block.UPDATE_CLIENTS);
                            }
                        }
                    }
                }
            }
        }
    }

    public boolean handleBucketInteraction(Player player, InteractionHand hand, ItemStack stack) {
        if (this.level == null || this.level.isClientSide) {
            return false;
        }
        long cap = getTotalCapacityMb();
        if (stack.is(Items.WATER_BUCKET)) {
            if (cap - this.storedWaterMb >= 1000L) {
                this.storedWaterMb += 1000L;
                this.setChanged();
                syncClient();
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                this.level.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.literal(String.format(
                        "Water Tank [%dx%dx%d]: %,d / %,d mB",
                        this.width, this.depth, this.height, this.storedWaterMb, cap)), true);
                return true;
            }
            return true;
        }
        if (stack.is(Items.BUCKET)) {
            if (this.storedWaterMb >= 1000L) {
                this.storedWaterMb -= 1000L;
                this.setChanged();
                syncClient();
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                    ItemStack filled = new ItemStack(Items.WATER_BUCKET);
                    if (stack.isEmpty()) {
                        player.setItemInHand(hand, filled);
                    } else if (!player.getInventory().add(filled)) {
                        player.drop(filled, false);
                    }
                }
                this.level.playSound(null, this.worldPosition, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.literal(String.format(
                        "Water Tank [%dx%dx%d]: %,d / %,d mB",
                        this.width, this.depth, this.height, this.storedWaterMb, cap)), true);
                return true;
            }
            return true;
        }
        return false;
    }

    private void syncClient() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (this.controllerPos != null) {
            tag.putLong("controller_pos", this.controllerPos.asLong());
        }
        tag.putInt("tank_w", this.width);
        tag.putInt("tank_h", this.height);
        tag.putInt("tank_d", this.depth);
        tag.putLong("water_mb", this.storedWaterMb);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.controllerPos = tag.contains("controller_pos") ? BlockPos.of(tag.getLong("controller_pos")) : this.worldPosition.immutable();
        this.width = Math.max(1, Math.min(MAX_HORIZONTAL, tag.getInt("tank_w")));
        this.height = Math.max(1, Math.min(MAX_HEIGHT, tag.getInt("tank_h")));
        this.depth = Math.max(1, Math.min(MAX_HORIZONTAL, tag.getInt("tank_d")));
        this.storedWaterMb = Math.max(0L, Math.min(getTotalCapacityMb(), tag.getLong("water_mb")));
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider lookup) {
        CompoundTag tag = super.getUpdateTag(lookup);
        saveAdditional(tag, lookup);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private final class TankFluidStorage extends SnapshotParticipant<Long> implements SingleSlotStorage<FluidVariant> {
        private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

        @Override
        protected Long createSnapshot() {
            return WaterTankBlockEntity.this.storedWaterMb;
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            WaterTankBlockEntity.this.storedWaterMb = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            WaterTankBlockEntity.this.setChanged();
            WaterTankBlockEntity.this.syncClient();
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!WATER.equals(resource)) {
                return 0L;
            }
            long mb = maxAmount / DROPLETS_PER_MB;
            if (mb <= 0L) {
                return 0L;
            }
            long free = Math.max(0L, getTotalCapacityMb() - WaterTankBlockEntity.this.storedWaterMb);
            long accepted = Math.min(mb, free);
            if (accepted > 0L) {
                updateSnapshots(transaction);
                WaterTankBlockEntity.this.storedWaterMb += accepted;
            }
            return accepted * DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!WATER.equals(resource)) {
                return 0L;
            }
            long mb = maxAmount / DROPLETS_PER_MB;
            if (mb <= 0L) {
                return 0L;
            }
            long extracted = Math.min(mb, WaterTankBlockEntity.this.storedWaterMb);
            if (extracted > 0L) {
                updateSnapshots(transaction);
                WaterTankBlockEntity.this.storedWaterMb -= extracted;
            }
            return extracted * DROPLETS_PER_MB;
        }

        @Override
        public boolean isResourceBlank() {
            return WaterTankBlockEntity.this.storedWaterMb <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return WATER;
        }

        @Override
        public long getAmount() {
            return WaterTankBlockEntity.this.storedWaterMb * DROPLETS_PER_MB;
        }

        @Override
        public long getCapacity() {
            return getTotalCapacityMb() * DROPLETS_PER_MB;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return Collections.<StorageView<FluidVariant>>singletonList(this).iterator();
        }
    }
}
