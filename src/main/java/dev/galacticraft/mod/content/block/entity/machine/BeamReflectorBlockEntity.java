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
import dev.galacticraft.mod.content.block.machine.BeamReflectorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 2-Axis Optical Gimbal Relay Mirror BlockEntity: forwards incoming laser power beams
 * across up to {@link OpticalBeamPhysics#MAX_HOPS} hops with anti-cycle protection,
 * realistic 1.5% mirror reflection loss, Beer-Lambert extinction, and thermal dwell safety.
 */
public class BeamReflectorBlockEntity extends BlockEntity implements BeamNode {
    private @Nullable BlockPos targetPos;
    private @Nullable Vec3 cachedHitPos;
    private boolean lineClear = false;
    private int cachedGlassCount = 0;
    private boolean beamActive = false;
    private long lastRelayTick = -100L;
    private long lastTransferredGj = 0L;
    private LaserWavelength lastWavelength = LaserWavelength.CYAN_488NM;
    private final Map<UUID, Integer> thermalDwellMap = new HashMap<>();

    public BeamReflectorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.BEAM_REFLECTOR, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BeamReflectorBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) {
            be.tickServer(serverLevel, pos, state);
        }
    }

    private void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        long gameTime = level.getGameTime();
        boolean prevActive = this.beamActive;
        Vec3 prevHit = this.cachedHitPos;

        if (this.targetPos != null && ((gameTime + pos.asLong()) % 10L == 0L || (!this.lineClear && this.cachedHitPos == null))) {
            OpticalBeamPhysics.RayResult ray = OpticalBeamPhysics.traceLineOfSight(level, pos, this.targetPos);
            this.lineClear = ray.clear();
            this.cachedHitPos = ray.hitPoint();
            this.cachedGlassCount = ray.glassCount();
        }

        boolean activeNow = this.targetPos != null && (this.lineClear || this.cachedHitPos != null);
        boolean transferringNow = (gameTime - this.lastRelayTick) <= 4L && this.targetPos != null;
        this.beamActive = activeNow;
        if (!transferringNow) {
            this.lastTransferredGj = 0L;
            if (!this.thermalDwellMap.isEmpty()) {
                this.thermalDwellMap.clear();
            }
        } else if ((gameTime + pos.asLong()) % 10L == 0L && this.lineClear && this.targetPos != null
                && level.isLoaded(this.targetPos) && level.getBlockEntity(this.targetPos) instanceof BeamNode targetNode) {
            OpticalBeamPhysics.applyThermalDwellSafety(
                    level, getApertureWorldPos(), targetNode.getApertureWorldPos(),
                    this.lastTransferredGj, this.lastWavelength, 10, this.thermalDwellMap);
        }

        if (state.getValue(BeamReflectorBlock.ACTIVE) != this.beamActive) {
            level.setBlock(pos, state.setValue(BeamReflectorBlock.ACTIVE, this.beamActive), Block.UPDATE_CLIENTS);
        }
        boolean hitChanged = (prevHit == null) != (this.cachedHitPos == null)
                || (prevHit != null && prevHit.distanceToSqr(this.cachedHitPos) > 0.04D);
        if (prevActive != this.beamActive || hitChanged) {
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public long receiveOpticalBeam(long incomingGj, LaserWavelength wavelength, int hopDepth, Set<BlockPos> visited) {
        if (incomingGj <= 0L || hopDepth >= OpticalBeamPhysics.MAX_HOPS || this.targetPos == null || this.level == null) {
            return 0L;
        }
        if (!visited.add(this.worldPosition)) {
            // Cycle detected — abort cleanly
            return 0L;
        }
        if (!this.level.isLoaded(this.targetPos)) {
            return 0L;
        }

        // Ensure line-of-sight is evaluated at least once
        if (!this.lineClear && this.cachedHitPos == null) {
            OpticalBeamPhysics.RayResult ray = OpticalBeamPhysics.traceLineOfSight(this.level, this.worldPosition, this.targetPos);
            this.lineClear = ray.clear();
            this.cachedHitPos = ray.hitPoint();
            this.cachedGlassCount = ray.glassCount();
        }
        if (!this.lineClear) {
            return 0L;
        }

        if (!(this.level.getBlockEntity(this.targetPos) instanceof BeamNode nextNode)) {
            return 0L;
        }

        OpticalBeamPhysics.EnvironmentProfile env = OpticalBeamPhysics.resolveEnvironment(this.level);
        double dist = Math.sqrt(this.worldPosition.distSqr(this.targetPos));
        double hopEff = OpticalBeamPhysics.computeHopEfficiency(env, wavelength, dist, this.cachedGlassCount, true);
        if (hopEff <= 0.0D) {
            return 0L;
        }

        long forwardedGj = Math.round(incomingGj * hopEff);
        if (forwardedGj <= 0L) {
            return 0L;
        }

        long acceptedDownstream = nextNode.receiveOpticalBeam(forwardedGj, wavelength, hopDepth + 1, visited);
        if (acceptedDownstream > 0L) {
            this.lastRelayTick = this.level.getGameTime();
            this.lastTransferredGj = acceptedDownstream;
            if (this.lastWavelength != wavelength) {
                this.lastWavelength = wavelength;
                if (!this.level.isClientSide) {
                    this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            // Upstream must supply enough to cover this hop's reflection & atmospheric attenuation
            return Math.min(incomingGj, Math.max(acceptedDownstream, Math.round(acceptedDownstream / hopEff)));
        }
        return 0L;
    }

    public boolean isObstructed() {
        return this.targetPos != null && !this.lineClear;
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
            this.cachedGlassCount = ray.glassCount();
            this.cachedHitPos = ray.hitPoint();
            this.beamActive = true;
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
        return new Vec3(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.76D, this.worldPosition.getZ() + 0.5D);
    }

    @Override
    public boolean isBeamRenderActive() {
        return this.beamActive && this.targetPos != null;
    }

    @Override
    public LaserWavelength getRenderedWavelength() {
        return this.lastWavelength;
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

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putBoolean("beam_active", this.beamActive);
        tag.putInt("wavelength", this.lastWavelength.getId());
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
        this.beamActive = tag.getBoolean("beam_active");
        this.lastWavelength = LaserWavelength.byId(tag.getInt("wavelength"));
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
}
