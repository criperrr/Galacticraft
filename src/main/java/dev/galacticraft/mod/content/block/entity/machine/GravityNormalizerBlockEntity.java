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

import com.mojang.datafixers.util.Pair;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.machine.configuration.IOFace;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.gravity.GravityFieldEntry;
import dev.galacticraft.mod.gravity.GravityFieldManager;
import dev.galacticraft.mod.gravity.GravityMode;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.screen.GravityNormalizerMenu;
import dev.galacticraft.mod.tag.GCBlockTags;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Dual-mode artificial gravity generator ({@link GravityMode#APPROXIMATE_RADIUS} and dirty-only
 * {@link GravityMode#SEALED_FLOOD_FILL}) with radius and volume inversely proportional to gravity strength.
 */
public class GravityNormalizerBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    private static final int UNSEALED_RETRY_INTERVAL = 40;
    private static final Direction[] DIRECTIONS = Direction.values();

    private static final String NBT_MODE = "GravityMode";
    private static final String NBT_TARGET_GRAVITY = "TargetGravity";
    private static final String NBT_REQUESTED_RADIUS = "RequestedRadius";
    private static final String NBT_PREVIEW_VISIBLE = "PreviewVisible";
    private static final String NBT_POWER_ENABLED = "PowerEnabled";

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 76)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY))
            ),
            MachineEnergyStorage.spec(60_000L, 600L, 0L)
    );

    private GravityMode mode = GravityMode.APPROXIMATE_RADIUS;
    private float targetGravity = GravityFieldEntry.DEFAULT_GRAVITY;
    private float requestedRadius = GravityFieldEntry.BASE_RADIUS_AT_1G;
    private boolean previewVisible = false;
    private boolean powerEnabled = true;

    private boolean fieldRegistered = false;
    private boolean fieldDirty = true;
    private boolean floodFillSealed = true;
    private int unsealedRetryCooldown = 0;
    private int activeVolume = 0;

    // Reusable buffers for dirty-only BFS so normal ticks perform zero allocations.
    private final LongOpenHashSet visitedBlocks = new LongOpenHashSet(256);
    private final LongArrayFIFOQueue bfsQueue = new LongArrayFIFOQueue(256);
    private final BlockPos.MutableBlockPos bfsCursor = new BlockPos.MutableBlockPos();

    public GravityNormalizerBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.GRAVITY_NORMALIZER, pos, state, SPEC);
        byte energyIn = IOFace.pack(ResourceType.ENERGY, ResourceFlow.INPUT);
        for (BlockFace face : BlockFace.values()) {
            if (face != BlockFace.FRONT && face != BlockFace.TOP) {
                this.getIOConfig().get(face).readTag(net.minecraft.nbt.ByteTag.valueOf(energyIn));
            }
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        this.fieldDirty = true;
        this.unsealedRetryCooldown = 0;
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (!this.powerEnabled) {
            this.deactivateField(level, pos);
            return MachineStatuses.IDLE;
        }
        long energyCost = this.computeEnergyCost();
        if (energyCost > 0L) {
            if (!this.energyStorage().canExtract(energyCost)) {
                this.deactivateField(level, pos);
                return MachineStatuses.NOT_ENOUGH_ENERGY;
            }
            this.energyStorage().extract(energyCost);
        }

        if (this.mode == GravityMode.SEALED_FLOOD_FILL && GravityFieldManager.consumeDirty(level, pos)) {
            this.fieldDirty = true;
            this.unsealedRetryCooldown = 0;
        }

        if (this.fieldDirty) {
            this.unsealedRetryCooldown = 0;
            this.recomputeAndPublish(level, pos);
        } else if (!this.fieldRegistered) {
            if (this.mode == GravityMode.SEALED_FLOOD_FILL && !this.floodFillSealed) {
                if (this.unsealedRetryCooldown > 0) {
                    this.unsealedRetryCooldown--;
                } else {
                    this.recomputeAndPublish(level, pos);
                }
            } else {
                this.recomputeAndPublish(level, pos);
            }
        }

        if (this.mode == GravityMode.SEALED_FLOOD_FILL && !this.floodFillSealed) {
            return GCMachineStatuses.AREA_TOO_LARGE;
        }
        return energyCost == 0L ? MachineStatuses.IDLE : MachineStatuses.ACTIVE;
    }

    @Override
    protected void tickDisabled(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        this.deactivateField(level, pos);
        super.tickDisabled(level, pos, state, profiler);
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel && this.fieldRegistered) {
            GravityFieldManager.removeField(serverLevel, this.worldPosition);
            this.fieldRegistered = false;
        }
        super.setRemoved();
    }

    private void deactivateField(ServerLevel level, BlockPos pos) {
        if (this.fieldRegistered) {
            GravityFieldManager.removeField(level, pos);
            this.fieldRegistered = false;
            this.fieldDirty = true;
            this.unsealedRetryCooldown = 0;
        }
    }

    private void recomputeAndPublish(ServerLevel level, BlockPos pos) {
        this.fieldDirty = false;
        float maxRadius = GravityFieldEntry.computeMaxRadius(this.targetGravity);
        float clampedRadius = Mth.clamp(this.requestedRadius, GravityFieldEntry.MIN_RADIUS, maxRadius);

        if (this.mode == GravityMode.APPROXIMATE_RADIUS) {
            this.floodFillSealed = true;
            this.unsealedRetryCooldown = 0;
            this.activeVolume = Mth.floor((4.0D / 3.0D) * Math.PI * clampedRadius * clampedRadius * clampedRadius);
            GravityFieldEntry entry = GravityFieldEntry.approximateRadius(pos, this.targetGravity, clampedRadius, this.previewVisible);
            GravityFieldManager.putField(level, entry);
            this.fieldRegistered = true;
            return;
        }

        int maxVolume = GravityFieldEntry.computeMaxVolume(this.targetGravity);
        boolean sealed = this.runSealedFloodFill(level, pos, maxVolume);
        this.floodFillSealed = sealed;
        this.activeVolume = sealed ? this.visitedBlocks.size() : 0;

        if (sealed && !this.visitedBlocks.isEmpty()) {
            this.unsealedRetryCooldown = 0;
            GravityFieldEntry entry = GravityFieldEntry.sealedFloodFill(pos, this.targetGravity, this.visitedBlocks, this.previewVisible);
            GravityFieldManager.putField(level, entry);
            this.fieldRegistered = true;
        } else {
            this.unsealedRetryCooldown = UNSEALED_RETRY_INTERVAL;
            if (this.fieldRegistered) {
                GravityFieldManager.removeField(level, pos);
                this.fieldRegistered = false;
            }
        }
    }

    private boolean runSealedFloodFill(ServerLevel level, BlockPos origin, int maxVolume) {
        this.visitedBlocks.clear();
        this.bfsQueue.clear();

        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();

        // Seed adjacent open blocks around the normalizer (preferring above first).
        for (int i = 0; i < DIRECTIONS.length; i++) {
            Direction dir = DIRECTIONS[i];
            int sx = ox + dir.getStepX();
            int sy = oy + dir.getStepY();
            int sz = oz + dir.getStepZ();
            this.bfsCursor.set(sx, sy, sz);
            if (!level.isLoaded(this.bfsCursor)) {
                return false;
            }
            if (!this.isSealingWall(level, this.bfsCursor)) {
                this.bfsQueue.enqueue(BlockPos.asLong(sx, sy, sz));
            }
        }

        if (this.bfsQueue.isEmpty()) {
            return false;
        }

        while (!this.bfsQueue.isEmpty()) {
            long packed = this.bfsQueue.dequeueLong();
            if (this.visitedBlocks.contains(packed)) {
                continue;
            }
            int x = BlockPos.getX(packed);
            int y = BlockPos.getY(packed);
            int z = BlockPos.getZ(packed);
            if (Math.abs(x - ox) > GravityFieldEntry.MAX_FLOOD_FILL_REACH
                    || Math.abs(y - oy) > GravityFieldEntry.MAX_FLOOD_FILL_REACH
                    || Math.abs(z - oz) > GravityFieldEntry.MAX_FLOOD_FILL_REACH) {
                return false;
            }
            this.bfsCursor.set(x, y, z);

            if (!level.isLoaded(this.bfsCursor) || y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
                return false;
            }
            if (this.isSealingWall(level, this.bfsCursor)) {
                continue;
            }

            this.visitedBlocks.add(packed);
            if (this.visitedBlocks.size() > maxVolume) {
                return false;
            }

            for (int i = 0; i < DIRECTIONS.length; i++) {
                Direction dir = DIRECTIONS[i];
                long neighbor = BlockPos.asLong(x + dir.getStepX(), y + dir.getStepY(), z + dir.getStepZ());
                if (!this.visitedBlocks.contains(neighbor)) {
                    this.bfsQueue.enqueue(neighbor);
                }
            }
        }
        return true;
    }

    private boolean isSealingWall(ServerLevel level, BlockPos.MutableBlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(GCBlockTags.SEALABLE)) {
            return true;
        }
        return state.isCollisionShapeFullBlock(level, pos) && !state.is(GCBlockTags.UNSEALABLE);
    }

    public void applyConfiguration(byte modeId, float newGravity, float newRadius, boolean newPreviewVisible) {
        this.applyConfiguration(modeId, newGravity, newRadius, newPreviewVisible, this.powerEnabled);
    }

    public void applyConfiguration(byte modeId, float newGravity, float newRadius, boolean newPreviewVisible, boolean newPowerEnabled) {
        GravityMode nextMode = GravityMode.byId(modeId);
        float clampedGravity = GravityFieldEntry.clampGravity(newGravity);
        float maxRadius = GravityFieldEntry.computeMaxRadius(clampedGravity);
        float clampedRadius = Mth.clamp(newRadius, GravityFieldEntry.MIN_RADIUS, maxRadius);

        boolean changed = nextMode != this.mode
                || Math.abs(clampedGravity - this.targetGravity) > 0.001F
                || Math.abs(clampedRadius - this.requestedRadius) > 0.01F
                || newPreviewVisible != this.previewVisible
                || newPowerEnabled != this.powerEnabled;

        if (!changed) {
            return;
        }

        this.mode = nextMode;
        this.targetGravity = clampedGravity;
        this.requestedRadius = clampedRadius;
        this.previewVisible = newPreviewVisible;
        this.powerEnabled = newPowerEnabled;
        if (!newPowerEnabled && this.level instanceof ServerLevel serverLevel) {
            this.deactivateField(serverLevel, this.worldPosition);
        } else {
            this.fieldDirty = true;
            this.unsealedRetryCooldown = 0;
        }
        this.setChanged();
    }

    public float getBaseGravity() {
        return dev.galacticraft.api.gravity.GravityFieldLookup.getBaseGravity(this.level);
    }

    public double getBaseGravityDouble() {
        return this.getBaseGravity();
    }

    public long computeEnergyCost() {
        if (!this.powerEnabled) {
            return 0L;
        }
        return computeEnergyCost(this.targetGravity, this.getBaseGravity(), this.mode, this.getActiveRadius(), this.activeVolume);
    }

    /**
     * Energy consumption scales with the gravity differential {@code |targetG - baseG|} rather than
     * raw gravity: matching the planet's natural gravity costs {@code 0 gJ/t}, while counteracting
     * gravity below the planet's natural level (anti-gravity) incurs a {@code 2.5x} multiplier.
     */
    public static long computeEnergyCost(float targetGravity, float baseGravity, GravityMode mode, float activeRadius, int activeVolume) {
        float diff = targetGravity - baseGravity;
        if (Math.abs(diff) < 0.015F) {
            return 0L;
        }
        float workFactor = diff < 0.0F ? (-diff) * 2.5F : diff;
        if (mode == GravityMode.APPROXIMATE_RADIUS) {
            return Math.max(8L, Math.round(workFactor * activeRadius * 2.5F));
        }
        float volumeFactor = Math.max(10.0F, activeVolume / 24.0F);
        return Math.max(8L, Math.round(workFactor * volumeFactor));
    }

    public byte getModeId() {
        return this.mode.id();
    }

    public GravityMode getMode() {
        return this.mode;
    }

    public double getTargetGravityDouble() {
        return this.targetGravity;
    }

    public float getTargetGravity() {
        return this.targetGravity;
    }

    public double getRequestedRadiusDouble() {
        return this.requestedRadius;
    }

    public float getActiveRadius() {
        return Mth.clamp(this.requestedRadius, GravityFieldEntry.MIN_RADIUS, GravityFieldEntry.computeMaxRadius(this.targetGravity));
    }

    public double getActiveRadiusDouble() {
        return this.getActiveRadius();
    }

    public int getActiveVolume() {
        return this.activeVolume;
    }

    public int getEnergyCostInt() {
        return (int) Math.min(Integer.MAX_VALUE, this.computeEnergyCost());
    }

    public boolean isPreviewVisible() {
        return this.previewVisible;
    }

    public boolean isFloodFillSealed() {
        return this.floodFillSealed;
    }

    public boolean isPowerEnabled() {
        return this.powerEnabled;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putByte(NBT_MODE, this.mode.id());
        tag.putFloat(NBT_TARGET_GRAVITY, this.targetGravity);
        tag.putFloat(NBT_REQUESTED_RADIUS, this.requestedRadius);
        tag.putBoolean(NBT_PREVIEW_VISIBLE, this.previewVisible);
        tag.putBoolean(NBT_POWER_ENABLED, this.powerEnabled);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.mode = GravityMode.byId(tag.getByte(NBT_MODE));
        this.targetGravity = tag.contains(NBT_TARGET_GRAVITY)
                ? GravityFieldEntry.clampGravity(tag.getFloat(NBT_TARGET_GRAVITY))
                : GravityFieldEntry.DEFAULT_GRAVITY;
        float maxRadius = GravityFieldEntry.computeMaxRadius(this.targetGravity);
        this.requestedRadius = tag.contains(NBT_REQUESTED_RADIUS)
                ? Mth.clamp(tag.getFloat(NBT_REQUESTED_RADIUS), GravityFieldEntry.MIN_RADIUS, maxRadius)
                : maxRadius;
        this.previewVisible = tag.getBoolean(NBT_PREVIEW_VISIBLE);
        this.powerEnabled = !tag.contains(NBT_POWER_ENABLED) || tag.getBoolean(NBT_POWER_ENABLED);
        this.fieldDirty = true;
        this.unsealedRetryCooldown = 0;
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        return new GravityNormalizerMenu(syncId, player, this);
    }
}
