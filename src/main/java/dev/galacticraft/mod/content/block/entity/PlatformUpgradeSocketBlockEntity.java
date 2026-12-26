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

package dev.galacticraft.mod.content.block.entity;

import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

/**
 * Physical Upgrade Wing pedestal bound to a formed {@link HangarTerminalBlockEntity}.
 *
 * <p>Exposes Fabric Transfer API I/O exclusively for the resource type(s) belonging to the
 * operational adaptive upgrade currently installed in this socket.
 */
public class PlatformUpgradeSocketBlockEntity extends BlockEntity {
    private static final String TAG_MASTER_POS = "MasterPos";
    private static final String TAG_SOCKET_INDEX = "SocketIndex";

    private @Nullable BlockPos masterPos;
    private int socketIndex = -1;

    public PlatformUpgradeSocketBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.PLATFORM_UPGRADE_SOCKET, pos, state);
    }

    public void bindToMaster(@NotNull BlockPos masterPos, int socketIndex) {
        this.masterPos = masterPos.immutable();
        this.socketIndex = socketIndex;
        this.sync();
    }

    public void unbindMaster() {
        this.masterPos = null;
        this.socketIndex = -1;
        this.sync();
    }

    public @Nullable BlockPos getMasterPos() {
        return this.masterPos;
    }

    public int getSocketIndex() {
        return this.socketIndex;
    }

    public boolean isBound() {
        return this.masterPos != null && this.socketIndex >= 0;
    }

    public @Nullable HangarTerminalBlockEntity resolveMaster() {
        if (this.level == null) {
            return null;
        }
        BlockPos targetPos = this.masterPos;
        if (targetPos == null) {
            targetPos = MultiblockLinkManager.getMasterPos(this.level, this.worldPosition);
        }
        if (targetPos == null || !this.level.isLoaded(targetPos)) {
            return null;
        }
        if (this.level.getBlockEntity(targetPos) instanceof HangarTerminalBlockEntity terminal && !terminal.isRemoved()) {
            return terminal;
        }
        return null;
    }

    public @Nullable PlatformUpgradeSlotState resolveSlotState() {
        HangarTerminalBlockEntity master = this.resolveMaster();
        if (master == null || !master.isFormed()) {
            return null;
        }
        int idx = this.socketIndex >= 0 ? this.socketIndex : master.findSocketIndex(this.worldPosition);
        return idx >= 0 ? master.getUpgradeSlot(idx) : null;
    }

    public @Nullable EnergyStorage getEnergyStorage(@Nullable Direction side) {
        HangarTerminalBlockEntity master = this.resolveMaster();
        PlatformUpgradeSlotState slot = this.resolveOperationalSlot(master);
        if (master == null || slot == null) {
            return null;
        }
        PlatformUpgradeFamily family = slot.family();
        if (family != null && family.ioProfile().exposesEnergy()) {
            return master.getPlatformOrRocketEnergyStorage();
        }
        return null;
    }

    public @Nullable Storage<FluidVariant> getFluidStorage(@Nullable Direction side) {
        HangarTerminalBlockEntity master = this.resolveMaster();
        PlatformUpgradeSlotState slot = this.resolveOperationalSlot(master);
        if (master == null || slot == null) {
            return null;
        }
        PlatformUpgradeFamily family = slot.family();
        if (family == null) {
            return null;
        }
        if (family.ioProfile().exposesPropellantFluid()) {
            return master.getPlatformPropellantFluidStorage();
        }
        if (family.ioProfile().exposesWaterFluid()) {
            return master.getWaterDelugeStorage();
        }
        return null;
    }

    public @Nullable Storage<ItemVariant> getItemStorage(@Nullable Direction side) {
        HangarTerminalBlockEntity master = this.resolveMaster();
        PlatformUpgradeSlotState slot = this.resolveOperationalSlot(master);
        if (master == null || slot == null) {
            return null;
        }
        PlatformUpgradeFamily family = slot.family();
        if (family != null && family.ioProfile().exposesCargoItems()) {
            return master.getRocketCargoStorage();
        }
        return null;
    }

    private @Nullable PlatformUpgradeSlotState resolveOperationalSlot(@Nullable HangarTerminalBlockEntity master) {
        if (master == null || !master.isFormed()) {
            return null;
        }
        int idx = this.socketIndex >= 0 ? this.socketIndex : master.findSocketIndex(this.worldPosition);
        if (idx < 0) {
            return null;
        }
        PlatformUpgradeSlotState slot = master.getUpgradeSlot(idx);
        return slot != null && slot.isOperational() ? slot : null;
    }

    private void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
            this.level.updateNeighborsAt(this.worldPosition, state.getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.masterPos != null) {
            tag.putLong(TAG_MASTER_POS, this.masterPos.asLong());
        }
        tag.putInt(TAG_SOCKET_INDEX, this.socketIndex);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.masterPos = tag.contains(TAG_MASTER_POS, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(TAG_MASTER_POS)) : null;
        this.socketIndex = tag.contains(TAG_SOCKET_INDEX, Tag.TAG_INT) ? tag.getInt(TAG_SOCKET_INDEX) : -1;
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
