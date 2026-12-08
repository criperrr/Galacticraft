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
import dev.galacticraft.mod.content.block.machine.BeamReceiverBlock;
import dev.galacticraft.mod.screen.BeamNodeMenu;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Optical Laser Transceiver BlockEntity supporting both {@link Mode#TRANSMIT} (laser emitter)
 * and {@link Mode#RECEIVE} (photovoltaic receiver) with real wavelength physics
 * ({@link LaserWavelength}), Beer-Lambert atmospheric extinction, zero-alloc line-of-sight
 * raymarching, and dwell-time thermal safety.
 */
public class BeamReceiverBlockEntity extends BlockEntity implements BeamNode, ExtendedScreenHandlerFactory<BlockPos> {
    public enum Mode {
        TRANSMIT,
        RECEIVE
    }

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_LINKED_OK = 1;
    public static final int STATUS_OBSTRUCTED = 2;
    public static final int STATUS_OUT_OF_RANGE = 3;
    public static final int STATUS_NO_POWER = 4;
    public static final int STATUS_UNLOADED = 5;

    public static final long BUFFER_CAPACITY = 16_000L;
    public static final long MAX_IO_RATE = 4_000L;

    private Mode mode = Mode.TRANSMIT;
    private LaserWavelength wavelength = LaserWavelength.CYAN_488NM;
    private @Nullable BlockPos targetPos;
    private @Nullable Vec3 cachedHitPos;
    private boolean lineClear = false;
    private boolean unloadedBoundary = false;
    private int cachedGlassCount = 0;
    private int lastEfficiencyPermille = 0;
    private int lastDistanceDeci = 0;
    private int lastMaxRange = 96;
    private int statusCode = STATUS_IDLE;
    private long lastTransferredGj = 0L;
    private boolean beamActive = false;
    private long lastReceiveTick = -100L;
    private LaserWavelength lastReceivedWavelength = LaserWavelength.CYAN_488NM;

    private static final Direction[] DIRECTIONS = Direction.values();

    @SuppressWarnings("unchecked")
    private final BlockApiCache<EnergyStorage, Direction>[] neighborEnergyCaches = new BlockApiCache[6];
    private final Map<UUID, Integer> thermalDwellMap = new HashMap<>();

    private final SimpleEnergyStorage energyBuffer = new SimpleEnergyStorage(BUFFER_CAPACITY, MAX_IO_RATE, MAX_IO_RATE) {
        @Override
        protected void onFinalCommit() {
            BeamReceiverBlockEntity.this.setChanged();
        }
    };

    private final EnergyStorage insertOnlyView = new EnergyStorage() {
        @Override
        public boolean supportsInsertion() {
            return true;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        public long insert(long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            return BeamReceiverBlockEntity.this.energyBuffer.insert(maxAmount, transaction);
        }

        @Override
        public long extract(long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long getAmount() {
            return BeamReceiverBlockEntity.this.energyBuffer.getAmount();
        }

        @Override
        public long getCapacity() {
            return BeamReceiverBlockEntity.this.energyBuffer.getCapacity();
        }
    };

    private final EnergyStorage extractOnlyView = new EnergyStorage() {
        @Override
        public boolean supportsInsertion() {
            return false;
        }

        @Override
        public boolean supportsExtraction() {
            return true;
        }

        @Override
        public long insert(long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long extract(long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            return BeamReceiverBlockEntity.this.energyBuffer.extract(maxAmount, transaction);
        }

        @Override
        public long getAmount() {
            return BeamReceiverBlockEntity.this.energyBuffer.getAmount();
        }

        @Override
        public long getCapacity() {
            return BeamReceiverBlockEntity.this.energyBuffer.getCapacity();
        }
    };

    public BeamReceiverBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.BEAM_RECEIVER, pos, state);
    }

    public @Nullable EnergyStorage getSidedEnergyStorage(@Nullable Direction side) {
        // Accept wire/generator/battery connections on ANY face for intuitive, frustration-free placement
        return this.mode == Mode.TRANSMIT ? this.insertOnlyView : this.extractOnlyView;
    }

    public SimpleEnergyStorage getEnergyBuffer() {
        return this.energyBuffer;
    }

    private @Nullable EnergyStorage findNeighborStorage(ServerLevel level, Direction dir) {
        BlockPos neighborPos = this.worldPosition.relative(dir);
        if (!level.isLoaded(neighborPos)) {
            return null;
        }
        int idx = dir.ordinal();
        if (this.neighborEnergyCaches[idx] == null) {
            this.neighborEnergyCaches[idx] = BlockApiCache.create(EnergyStorage.SIDED, level, neighborPos);
        }
        return this.neighborEnergyCaches[idx].find(dir.getOpposite());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BeamReceiverBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) {
            be.tickServer(serverLevel, pos, state);
        }
    }

    private void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        long gameTime = level.getGameTime();
        boolean prevActive = this.beamActive;
        boolean prevTransferring = this.lastTransferredGj > 0L;
        Vec3 prevHit = this.cachedHitPos;

        if (this.mode == Mode.RECEIVE) {
            // Push buffered received energy into ANY adjacent machine/wire/storage
            if (this.energyBuffer.amount > 0) {
                for (Direction dir : DIRECTIONS) {
                    if (this.energyBuffer.amount <= 0) {
                        break;
                    }
                    EnergyStorage neighbor = findNeighborStorage(level, dir);
                    if (neighbor != null && neighbor.supportsInsertion()) {
                        try (Transaction tx = Transaction.openOuter()) {
                            long maxPush = Math.min(MAX_IO_RATE, this.energyBuffer.amount);
                            long inserted = neighbor.insert(maxPush, tx);
                            if (inserted > 0) {
                                this.energyBuffer.extract(inserted, tx);
                                tx.commit();
                            }
                        }
                    }
                }
            }
            boolean receivingNow = (gameTime - this.lastReceiveTick) <= 4L;
            this.beamActive = receivingNow;
            if (!receivingNow) {
                this.lastTransferredGj = 0L;
                this.statusCode = STATUS_IDLE;
            } else {
                this.statusCode = STATUS_LINKED_OK;
            }
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        // TRANSMIT mode: pull electrical power from ANY adjacent generator/storage/wire into buffer
        if (this.energyBuffer.amount < this.energyBuffer.capacity) {
            for (Direction dir : DIRECTIONS) {
                if (this.energyBuffer.amount >= this.energyBuffer.capacity) {
                    break;
                }
                EnergyStorage neighbor = findNeighborStorage(level, dir);
                if (neighbor != null && neighbor.supportsExtraction()) {
                    try (Transaction tx = Transaction.openOuter()) {
                        long space = Math.min(MAX_IO_RATE, this.energyBuffer.capacity - this.energyBuffer.amount);
                        long pulled = neighbor.extract(space, tx);
                        if (pulled > 0) {
                            this.energyBuffer.insert(pulled, tx);
                            tx.commit();
                        }
                    }
                }
            }
        }

        OpticalBeamPhysics.EnvironmentProfile env = OpticalBeamPhysics.resolveEnvironment(level);
        double maxRange = OpticalBeamPhysics.computeMaxRange(env, this.wavelength);
        this.lastMaxRange = (int) Math.round(maxRange);

        if (this.targetPos == null) {
            this.beamActive = false;
            this.lastTransferredGj = 0L;
            this.lastEfficiencyPermille = 0;
            this.lastDistanceDeci = 0;
            this.cachedHitPos = null;
            this.thermalDwellMap.clear();
            this.statusCode = STATUS_IDLE;
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        double dist = Math.sqrt(pos.distSqr(this.targetPos));
        this.lastDistanceDeci = (int) Math.round(dist * 10.0D);

        if (dist > maxRange) {
            this.beamActive = false;
            this.lastTransferredGj = 0L;
            this.lastEfficiencyPermille = 0;
            this.cachedHitPos = null;
            this.thermalDwellMap.clear();
            this.statusCode = STATUS_OUT_OF_RANGE;
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        // Staggered line-of-sight check every 10 ticks (or immediately if not yet evaluated)
        if ((gameTime + pos.asLong()) % 10L == 0L || (!this.lineClear && this.cachedHitPos == null)) {
            OpticalBeamPhysics.RayResult ray = OpticalBeamPhysics.traceLineOfSight(level, pos, this.targetPos);
            this.lineClear = ray.clear();
            this.unloadedBoundary = ray.unloadedBoundary();
            this.cachedGlassCount = ray.glassCount();
            this.cachedHitPos = ray.hitPoint();
        }

        if (this.unloadedBoundary) {
            this.beamActive = false;
            this.lastTransferredGj = 0L;
            this.thermalDwellMap.clear();
            this.statusCode = STATUS_UNLOADED;
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        if (!this.lineClear) {
            // Render truncated beam hitting obstacle + thermal sparks if powered
            this.beamActive = true;
            this.lastTransferredGj = 0L;
            this.lastEfficiencyPermille = 0;
            this.thermalDwellMap.clear();
            this.statusCode = STATUS_OBSTRUCTED;
            if (this.energyBuffer.amount >= 20L && this.cachedHitPos != null && (gameTime % 10L == 0L)) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        this.cachedHitPos.x, this.cachedHitPos.y, this.cachedHitPos.z,
                        2, 0.08, 0.08, 0.08, 0.02);
            }
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        if (!level.isLoaded(this.targetPos) || !(level.getBlockEntity(this.targetPos) instanceof BeamNode targetNode)) {
            this.beamActive = false;
            this.lastTransferredGj = 0L;
            this.thermalDwellMap.clear();
            this.statusCode = STATUS_IDLE;
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        double hopEff = OpticalBeamPhysics.computeHopEfficiency(env, this.wavelength, dist, this.cachedGlassCount, false);
        double wallPlugMult = this.wavelength.getExcitationDrawMultiplier();
        double netEff = hopEff / wallPlugMult;
        this.lastEfficiencyPermille = (int) Math.round(netEff * 1000.0D);

        long maxOpticalSend = this.wavelength.getMaxPowerPerTick();
        long maxElectricalDraw = (long) Math.ceil(maxOpticalSend * wallPlugMult);
        long availableElectrical = Math.min(maxElectricalDraw, this.energyBuffer.amount);

        if (availableElectrical < 10L) {
            // Keep faint pilot alignment beam visible when linked so player clearly sees the connection
            this.beamActive = true;
            this.lastTransferredGj = 0L;
            this.thermalDwellMap.clear();
            this.statusCode = STATUS_NO_POWER;
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        // Dwell-time thermal safety check every 10 ticks (0.5s steps, 1.5s grace period before damage)
        boolean attenuatedByEntity = false;
        if ((gameTime + pos.asLong()) % 10L == 0L) {
            attenuatedByEntity = OpticalBeamPhysics.applyThermalDwellSafety(
                    level, getApertureWorldPos(), targetNode.getApertureWorldPos(),
                    this.lastTransferredGj, this.wavelength, 10, this.thermalDwellMap);
        } else if (!this.thermalDwellMap.isEmpty()) {
            attenuatedByEntity = true;
        }

        long opticalOut = Math.round((availableElectrical / wallPlugMult) * hopEff * (attenuatedByEntity ? 0.5D : 1.0D));
        if (opticalOut <= 0L) {
            this.beamActive = true;
            this.lastTransferredGj = 0L;
            this.statusCode = STATUS_NO_POWER;
            syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
            return;
        }

        Set<BlockPos> visited = new HashSet<>();
        visited.add(pos);
        long accepted = targetNode.receiveOpticalBeam(opticalOut, this.wavelength, 1, visited);

        if (accepted > 0L) {
            double usedRatio = Math.min(1.0D, accepted / (double) opticalOut);
            long electricalConsumed = Math.max(1L, Math.min(availableElectrical, Math.round(availableElectrical * usedRatio)));
            try (Transaction tx = Transaction.openOuter()) {
                this.energyBuffer.extract(electricalConsumed, tx);
                tx.commit();
            }
            this.beamActive = true;
            this.lastTransferredGj = accepted;
            this.statusCode = STATUS_LINKED_OK;
        } else {
            // Target buffer full — keep faint standby alignment beam visible so the link is unmistakable
            this.beamActive = true;
            this.lastTransferredGj = 0L;
            this.thermalDwellMap.clear();
            this.statusCode = STATUS_LINKED_OK;
        }

        syncVisualIfChanged(level, pos, state, prevActive, prevTransferring, prevHit);
    }

    private void syncVisualIfChanged(ServerLevel level, BlockPos pos, BlockState state,
                                     boolean prevActive, boolean prevTransferring, @Nullable Vec3 prevHit) {
        if (state.getValue(BeamReceiverBlock.ACTIVE) != this.beamActive) {
            level.setBlock(pos, state.setValue(BeamReceiverBlock.ACTIVE, this.beamActive), Block.UPDATE_CLIENTS);
        }
        boolean nowTransferring = this.lastTransferredGj > 0L;
        boolean hitChanged = (prevHit == null) != (this.cachedHitPos == null)
                || (prevHit != null && prevHit.distanceToSqr(this.cachedHitPos) > 0.04D);
        if (prevActive != this.beamActive || prevTransferring != nowTransferring || hitChanged) {
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public long receiveOpticalBeam(long incomingGj, LaserWavelength wl, int hopDepth, Set<BlockPos> visited) {
        if (this.mode != Mode.RECEIVE || incomingGj <= 0L) {
            return 0L;
        }
        long accepted;
        try (Transaction tx = Transaction.openOuter()) {
            accepted = this.energyBuffer.insert(incomingGj, tx);
            if (accepted > 0L) {
                tx.commit();
            }
        }
        if (accepted > 0L && this.level != null) {
            this.lastReceiveTick = this.level.getGameTime();
            this.lastTransferredGj = accepted;
            this.lastReceivedWavelength = wl;
        }
        return accepted;
    }

    public Mode getMode() {
        return this.mode;
    }

    public void setMode(Mode mode) {
        if (this.mode != mode) {
            this.mode = mode;
            this.beamActive = false;
            this.lastTransferredGj = 0L;
            this.thermalDwellMap.clear();
            this.setChanged();
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    public LaserWavelength getWavelength() {
        return this.wavelength;
    }

    public void setWavelength(LaserWavelength wavelength) {
        if (this.wavelength != wavelength) {
            this.wavelength = wavelength;
            this.setChanged();
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public @Nullable BlockPos getTargetPos() {
        return this.targetPos;
    }

    @Override
    public void setTargetPos(@Nullable BlockPos target) {
        this.targetPos = target != null ? target.immutable() : null;
        this.thermalDwellMap.clear();
        if (this.targetPos != null && this.level != null && !this.level.isClientSide) {
            OpticalBeamPhysics.RayResult ray = OpticalBeamPhysics.traceLineOfSight(this.level, this.worldPosition, this.targetPos);
            this.lineClear = ray.clear();
            this.unloadedBoundary = ray.unloadedBoundary();
            this.cachedGlassCount = ray.glassCount();
            this.cachedHitPos = ray.hitPoint();
            this.beamActive = !this.unloadedBoundary;
        } else {
            this.lineClear = false;
            this.cachedHitPos = null;
            this.beamActive = false;
        }
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public Vec3 getApertureWorldPos() {
        Direction dir = getBlockState().getValue(BeamReceiverBlock.FACING);
        return Vec3.atCenterOf(this.worldPosition).add(dir.getStepX() * 0.28D, dir.getStepY() * 0.28D, dir.getStepZ() * 0.28D);
    }

    @Override
    public boolean isBeamRenderActive() {
        return this.mode == Mode.TRANSMIT && this.beamActive && (this.targetPos != null);
    }

    @Override
    public LaserWavelength getRenderedWavelength() {
        return this.mode == Mode.RECEIVE ? this.lastReceivedWavelength : this.wavelength;
    }

    @Override
    public @Nullable Vec3 getBeamRenderEndPos() {
        if (this.cachedHitPos != null && !this.lineClear) {
            return this.cachedHitPos;
        }
        if (this.targetPos != null && this.level != null && this.level.getBlockEntity(this.targetPos) instanceof BeamNode node) {
            return node.getApertureWorldPos();
        }
        return this.targetPos != null ? Vec3.atCenterOf(this.targetPos) : null;
    }

    @Override
    public long getLastTransferredGj() {
        return this.lastTransferredGj;
    }

    public int getLastEfficiencyPermille() {
        return this.lastEfficiencyPermille;
    }

    public int getLastDistanceDeci() {
        return this.lastDistanceDeci;
    }

    public int getLastMaxRange() {
        return this.lastMaxRange;
    }

    public int getStatusCode() {
        return this.statusCode;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putString("mode", this.mode.name());
        tag.putInt("wavelength", this.wavelength.getId());
        tag.putLong("energy", this.energyBuffer.amount);
        tag.putBoolean("beam_active", this.beamActive);
        tag.putLong("last_gj", this.lastTransferredGj);
        tag.putBoolean("line_clear", this.lineClear);
        if (this.targetPos != null) {
            tag.putLong("target_pos", this.targetPos.asLong());
        }
        if (this.cachedHitPos != null) {
            tag.putDouble("hit_x", this.cachedHitPos.x);
            tag.putDouble("hit_y", this.cachedHitPos.y);
            tag.putDouble("hit_z", this.cachedHitPos.z);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        if (tag.contains("mode")) {
            try {
                this.mode = Mode.valueOf(tag.getString("mode"));
            } catch (IllegalArgumentException ignored) {
                this.mode = Mode.TRANSMIT;
            }
        }
        this.wavelength = LaserWavelength.byId(tag.getInt("wavelength"));
        this.energyBuffer.amount = Math.max(0L, Math.min(BUFFER_CAPACITY, tag.getLong("energy")));
        this.beamActive = tag.getBoolean("beam_active");
        this.lastTransferredGj = tag.getLong("last_gj");
        this.lineClear = tag.getBoolean("line_clear");
        this.targetPos = tag.contains("target_pos") ? BlockPos.of(tag.getLong("target_pos")) : null;
        if (tag.contains("hit_x")) {
            this.cachedHitPos = new Vec3(tag.getDouble("hit_x"), tag.getDouble("hit_y"), tag.getDouble("hit_z"));
        } else {
            this.cachedHitPos = null;
        }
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

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.galacticraft.beam_receiver");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new BeamNodeMenu(syncId, inv, this);
    }
}
