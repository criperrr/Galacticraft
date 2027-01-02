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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.multiblock.MultiVoxelMaster;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.machine.AbstractIndustrialMultiblockBlock;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialControlHost;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialFluidBucketHelper;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider;
import dev.galacticraft.mod.network.s2c.SubZoneActionS2CPayload;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared server-safe base BlockEntity for {@code 3x2x2} IE-style industrial multiblock masters.
 *
 * <p>Handles 4-stage mechanical assembly ({@code 80} ticks in Survival, {@code 0} in Creative),
 * {@link MultiblockLinkManager} proxy linking, lossless restoration of all 12 original block states,
 * fitted per-cell {@link VoxelShape} lookup, configurable physical I/O proxy routing (Items, Fluids,
 * Energy), and safe {@link ExtendedScreenHandlerFactory} menu opening with {@code menu.registerData}.
 *
 * <p>Master {@code IOConfig} faces remain {@code ResourceType.NONE} (never calling {@code IOFace#setOption}
 * in the constructor); all automation routes cleanly through physical world I/O proxy ports.
 */
public abstract class AbstractIndustrialMultiblockBlockEntity extends MachineBlockEntity
        implements MultiVoxelMaster, SubZoneProvider, IndustrialControlHost {
    public static final int ASSEMBLY_DURATION_TICKS = 80;

    protected final Map<BlockPos, BlockState> savedOriginalStates = new LinkedHashMap<>();
    protected Direction formedFacing = Direction.NORTH;
    protected int assemblyTicks = ASSEMBLY_DURATION_TICKS;
    protected int packedPortModes;
    protected boolean disassembling = false;
    protected int syncTicker = 0;
    protected int lastDisplaySyncHash = Integer.MIN_VALUE;
    protected long clientEnergySnapshot = 0L;
    protected final IndustrialMenuOpenAnimator menuOpenAnimator = new IndustrialMenuOpenAnimator();

    protected AbstractIndustrialMultiblockBlockEntity(
            @NotNull BlockEntityType<? extends AbstractIndustrialMultiblockBlockEntity> type,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            @NotNull StorageSpec spec,
            int defaultPackedPortModes
    ) {
        super(type, pos, state, spec);
        this.packedPortModes = defaultPackedPortModes;
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            this.formedFacing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
    }

    public abstract @NotNull ResourceLocation getBlueprintId();

    protected abstract int getPortCount();

    protected abstract @NotNull IoPortRole getDefaultPortRole(int portNumber);

    protected abstract @NotNull List<MultiblockPortMode> getSupportedPortModes();

    protected abstract @NotNull Block getCloneCoreBlock();

    protected abstract @NotNull MachineMenu<?> createMultiblockMenu(int syncId, @NotNull Inventory inv, @NotNull Player player);

    protected abstract int computeDisplayInventoryHash();

    protected abstract void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries);

    protected abstract void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries);

    public void initializeFormedStructure(
            @NotNull Direction facing,
            @NotNull Map<BlockPos, BlockState> originalStates,
            boolean instantCreative
    ) {
        this.formedFacing = facing;
        this.savedOriginalStates.clear();
        this.savedOriginalStates.putAll(originalStates);
        this.assemblyTicks = instantCreative ? ASSEMBLY_DURATION_TICKS : 0;

        if (this.level instanceof ServerLevel serverLevel) {
            BlockState proxyState = GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY.defaultBlockState()
                    .setValue(AbstractBoundsProxyBlock.SHAPE, BoundsShape.FULL);
            List<BlockPos> proxyPositions = new ArrayList<>();
            for (BlockPos worldPos : originalStates.keySet()) {
                if (!worldPos.equals(this.worldPosition)) {
                    serverLevel.setBlock(worldPos, proxyState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    proxyPositions.add(worldPos.immutable());
                }
            }
            MultiblockLinkManager.linkAll(serverLevel, proxyPositions, this.worldPosition);
            if (!instantCreative) {
                SubZoneActionS2CPayload.broadcast(serverLevel, this.worldPosition, "assembly", SubZoneActionS2CPayload.ACTION_ASSEMBLY_STAGE, 1);
            }
            this.setChanged();
            this.syncToClients();
            if (!this.isAssembling()) {
                this.notifyAllPortNeighbors();
            }
        }
    }

    protected boolean tickAssemblyPhase(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state) {
        if (!this.isAssembling()) {
            return false;
        }
        int prevStage = this.getAssemblyStage();
        this.assemblyTicks++;
        int nextStage = this.getAssemblyStage();
        if (nextStage != prevStage) {
            SubZoneActionS2CPayload.broadcast(level, pos, "assembly", SubZoneActionS2CPayload.ACTION_ASSEMBLY_STAGE, nextStage);
            level.playSound(null, pos, nextStage == 4 ? SoundEvents.BEACON_ACTIVATE : SoundEvents.NETHERITE_BLOCK_PLACE,
                    SoundSource.BLOCKS, 0.7F, 0.9F + nextStage * 0.1F);
        }
        if (!this.isAssembling()) {
            if (state.hasProperty(AbstractIndustrialMultiblockBlock.ASSEMBLING)
                    && state.getValue(AbstractIndustrialMultiblockBlock.ASSEMBLING)) {
                level.setBlock(pos, state.setValue(AbstractIndustrialMultiblockBlock.ASSEMBLING, false), Block.UPDATE_ALL);
            }
            SubZoneActionS2CPayload.broadcast(level, pos, "assembly", SubZoneActionS2CPayload.ACTION_ASSEMBLY_STAGE, 4);
            this.setChanged();
            this.syncToClients();
            this.notifyAllPortNeighbors();
        } else if ((this.assemblyTicks % 5) == 0) {
            this.syncToClients();
        }
        return true;
    }

    protected void tickDisplaySync() {
        int hash = this.computeDisplayInventoryHash();
        this.syncTicker++;
        if (this.level instanceof ServerLevel serverLevel && (this.syncTicker % 10 == 0)) {
            if (this.menuOpenAnimator.pruneStaleViewers(serverLevel,
                    menu -> menu instanceof IndustrialMenuOpenAnimator.BoundMenu bound && bound.isBoundTo(this.worldPosition))) {
                int remaining = this.menuOpenAnimator.getServerViewerCount();
                if (remaining == 0) {
                    this.playMenuCloseSound(serverLevel);
                }
                serverLevel.blockEvent(this.worldPosition, this.getBlockState().getBlock(),
                        IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, remaining);
                this.syncToClients();
            }
        }
        if (hash != this.lastDisplaySyncHash || this.syncTicker >= 10) {
            this.lastDisplaySyncHash = hash;
            this.syncTicker = 0;
            this.syncToClients();
        }
    }

    public @NotNull IndustrialMenuOpenAnimator getMenuOpenAnimator() {
        return this.menuOpenAnimator;
    }

    public void onMenuOpened(@NotNull Player player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.menuOpenAnimator.addViewer(player.getUUID())) {
            int count = this.menuOpenAnimator.getServerViewerCount();
            if (count == 1) {
                this.playMenuOpenSound(serverLevel);
            }
            serverLevel.blockEvent(this.worldPosition, this.getBlockState().getBlock(),
                    IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, count);
            this.syncToClients();
        }
    }

    public void onMenuClosed(@NotNull Player player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.menuOpenAnimator.removeViewer(player.getUUID())) {
            int count = this.menuOpenAnimator.getServerViewerCount();
            if (count == 0) {
                this.playMenuCloseSound(serverLevel);
            }
            serverLevel.blockEvent(this.worldPosition, this.getBlockState().getBlock(),
                    IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, count);
            this.syncToClients();
        }
    }

    protected void playMenuOpenSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.48F, 0.85F);
    }

    protected void playMenuCloseSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.48F, 0.78F);
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT) {
            this.menuOpenAnimator.setClientViewerCount(type);
            return true;
        }
        return super.triggerEvent(id, type);
    }

    public boolean isAssembling() {
        return this.assemblyTicks < ASSEMBLY_DURATION_TICKS;
    }

    public int getAssemblyTicks() {
        return this.assemblyTicks;
    }

    public int getAssemblyStage() {
        if (!this.isAssembling()) {
            return 4;
        }
        return Mth.clamp(1 + (this.assemblyTicks * 4) / ASSEMBLY_DURATION_TICKS, 1, 4);
    }

    public float getAssemblyProgress() {
        return Mth.clamp((float) this.assemblyTicks / (float) ASSEMBLY_DURATION_TICKS, 0.0F, 1.0F);
    }

    public int getPackedPortModes() {
        return this.packedPortModes;
    }

    public @NotNull MultiblockPortMode getPortMode(int portNumber) {
        return MultiblockPortMode.unpackMode(this.packedPortModes, portNumber, this.getDefaultPortRole(portNumber));
    }

    public void setPortMode(int portNumber, @NotNull MultiblockPortMode mode) {
        if (portNumber < 1 || portNumber > this.getPortCount()) {
            return;
        }
        this.packedPortModes = MultiblockPortMode.packMode(this.packedPortModes, portNumber, mode);
        this.setChanged();
        this.syncToClients();
        this.notifyPortNeighbors(portNumber);
    }

    public void cyclePortMode(int portNumber, boolean reverse) {
        if (portNumber < 1 || portNumber > this.getPortCount()) {
            return;
        }
        MultiblockPortMode current = this.getPortMode(portNumber);
        MultiblockPortMode next = MultiblockPortMode.cycle(current, this.getSupportedPortModes(), reverse);
        this.setPortMode(portNumber, next);
    }

    protected void notifyAllPortNeighbors() {
        for (int portNumber = 1; portNumber <= this.getPortCount(); portNumber++) {
            this.notifyPortNeighbors(portNumber);
        }
    }

    protected void notifyPortNeighbors(int portNumber) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(this.getBlueprintId());
        if (bp == null) {
            return;
        }
        for (IndustrialMultiblockBlueprint.IoPortSpec spec : bp.ioPorts()) {
            if (spec.portNumber() == portNumber) {
                BlockPos portWorldPos = bp.toWorldPos(this.worldPosition, this.formedFacing,
                        spec.localX(), spec.localY(), spec.localZ());
                if (serverLevel.isLoaded(portWorldPos)) {
                    serverLevel.updateNeighborsAt(portWorldPos, GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY);
                    serverLevel.blockUpdated(portWorldPos, GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY);
                }
                break;
            }
        }
    }

    public long getClientEnergySnapshot() {
        return this.clientEnergySnapshot;
    }

    public static int scaleDuration(@NotNull GCModDifficulty difficulty, int normalTicks) {
        return switch (difficulty) {
            case EASY -> Math.max(20, normalTicks / 2);
            case NORMAL -> normalTicks;
            case HARDCORE -> normalTicks * 2;
        };
    }

    // =========================================================================
    // MultiVoxelMaster (Proxy Routing, Fitted VoxelShapes & Lossless Disassembly)
    // =========================================================================

    @Override
    public @NotNull BlockPos getMasterPos() {
        return this.worldPosition;
    }

    @Override
    public @Nullable VoxelShape getProxyShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos proxyPos) {
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(this.getBlueprintId());
        return bp != null ? bp.resolveShape(this.worldPosition, this.formedFacing, proxyPos) : null;
    }

    @Override
    public @NotNull InteractionResult onProxyUse(
            @NotNull Level level,
            @NotNull BlockPos proxyPos,
            @NotNull Player player,
            @NotNull BlockHitResult hit
    ) {
        if (this.isAssembling()) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, this.getSubZoneOrigin(), this.getSubZoneFacing(), hit, this.getSubZones());
        if (zone != null) {
            InteractionResult res = this.interactSubZone(player, InteractionHand.MAIN_HAND, zone, hit);
            if (res.consumesAction()) {
                return res;
            }
        }
        if (!level.isClientSide) {
            this.openMachineMenu(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Attempts a direct right-click bucket or fluid-canister transfer against this multiblock's fluid tanks,
     * syncing immediately to client BERs on success.
     */
    public boolean tryDirectBucketInteraction(
            @NotNull Level level,
            @NotNull BlockPos hitPos,
            @NotNull Player player,
            @NotNull InteractionHand hand
    ) {
        if (this.isAssembling() || this.fluidStorage().size() <= 0) {
            return false;
        }
        return IndustrialFluidBucketHelper.tryInteract(level, hitPos, player, hand, this.fluidStorage(), () -> {
            this.lastDisplaySyncHash = Integer.MIN_VALUE;
            this.setChanged();
            this.syncToClients();
        });
    }

    @Override
    public @NotNull net.minecraft.world.ItemInteractionResult onProxyUseItemOn(
            @NotNull ItemStack stack,
            @NotNull Level level,
            @NotNull BlockPos proxyPos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull BlockHitResult hit
    ) {
        if (this.isAssembling()) {
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (this.tryDirectBucketInteraction(level, proxyPos, player, hand)) {
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, this.getSubZoneOrigin(), this.getSubZoneFacing(), hit, this.getSubZones());
        if (zone != null) {
            InteractionResult res = this.interactSubZone(player, hand, zone, hit);
            if (res.consumesAction()) {
                return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        if (!level.isClientSide) {
            this.openMachineMenu(player);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onProxyBroken(@NotNull Level level, @NotNull BlockPos proxyPos, @Nullable Player player, boolean dropItems) {
        if (!level.isClientSide) {
            this.disassemble(proxyPos, dropItems && (player == null || !player.isCreative()));
        }
    }

    @Override
    public @NotNull ItemStack getProxyCloneItemStack(@NotNull net.minecraft.world.level.LevelReader level, @NotNull BlockPos proxyPos) {
        BlockState original = this.savedOriginalStates.get(proxyPos);
        return original != null ? new ItemStack(original.getBlock()) : new ItemStack(this.getCloneCoreBlock());
    }

    @Override
    public @Nullable Storage<ItemVariant> getProxyItemStorage(@NotNull BlockPos proxyPos, @Nullable Direction side) {
        if (this.isAssembling()) {
            return null;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(this.getBlueprintId());
        if (bp == null) {
            return null;
        }
        IndustrialMultiblockBlueprint.IoPortSpec port = bp.findPortAt(this.worldPosition, this.formedFacing, proxyPos);
        if (port == null) {
            return null;
        }
        MultiblockPortMode mode = this.getPortMode(port.portNumber());
        return switch (mode) {
            case ITEM_IN -> this.itemStorage().getExposedStorage(ResourceFlow.INPUT);
            case ITEM_OUT -> this.itemStorage().getExposedStorage(ResourceFlow.OUTPUT);
            case ITEM_BOTH -> this.itemStorage().getExposedStorage(ResourceFlow.BOTH);
            default -> null;
        };
    }

    @Override
    public @Nullable Storage<FluidVariant> getProxyFluidStorage(@NotNull BlockPos proxyPos, @Nullable Direction side) {
        if (this.isAssembling()) {
            return null;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(this.getBlueprintId());
        if (bp == null) {
            return null;
        }
        IndustrialMultiblockBlueprint.IoPortSpec port = bp.findPortAt(this.worldPosition, this.formedFacing, proxyPos);
        if (port == null) {
            return null;
        }
        MultiblockPortMode mode = this.getPortMode(port.portNumber());
        return switch (mode) {
            case FLUID_IN -> this.resolveFluidPortStorage(port.portNumber(), ResourceFlow.INPUT);
            case FLUID_OUT -> this.resolveFluidPortStorage(port.portNumber(), ResourceFlow.OUTPUT);
            default -> null;
        };
    }

    protected @Nullable Storage<FluidVariant> resolveFluidPortStorage(int portNumber, @NotNull ResourceFlow flow) {
        return this.fluidStorage().size() > 0 ? this.fluidStorage().getExposedStorage(flow) : null;
    }

    @Override
    public @Nullable EnergyStorage getProxyEnergyStorage(@NotNull BlockPos proxyPos, @Nullable Direction side) {
        if (this.isAssembling()) {
            return null;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(this.getBlueprintId());
        if (bp == null) {
            return null;
        }
        IndustrialMultiblockBlueprint.IoPortSpec port = bp.findPortAt(this.worldPosition, this.formedFacing, proxyPos);
        if (port == null) {
            return null;
        }
        if (this.getPortMode(port.portNumber()) == MultiblockPortMode.ENERGY_IN) {
            return this.energyStorage().getExposedStorage(ResourceFlow.INPUT);
        }
        return null;
    }

    public void disassemble(@NotNull BlockPos brokenPos, boolean dropBrokenBlock) {
        if (this.disassembling || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        this.disassembling = true;
        try {
            List<BlockPos> linked = new ArrayList<>(this.savedOriginalStates.keySet());
            MultiblockLinkManager.unlinkAll(serverLevel, linked);

            for (int i = 0; i < this.itemStorage().size(); i++) {
                ItemResourceSlot slot = this.itemStorage().slot(i);
                if (!slot.isEmpty()) {
                    ItemStack stack = this.itemStorage().getItem(i).copy();
                    slot.extract(slot.getAmount());
                    Containers.dropItemStack(serverLevel, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.6, this.worldPosition.getZ() + 0.5, stack);
                }
            }

            BlockState brokenOriginal = this.savedOriginalStates.get(brokenPos);
            if (dropBrokenBlock && brokenOriginal != null && !brokenOriginal.isAir()) {
                ItemStack drop = new ItemStack(brokenOriginal.getBlock().asItem());
                if (!drop.isEmpty()) {
                    Containers.dropItemStack(serverLevel, brokenPos.getX() + 0.5, brokenPos.getY() + 0.5, brokenPos.getZ() + 0.5, drop);
                }
            }

            for (Map.Entry<BlockPos, BlockState> entry : this.savedOriginalStates.entrySet()) {
                BlockPos target = entry.getKey();
                if (target.equals(brokenPos)) {
                    if (!target.equals(this.worldPosition)) {
                        serverLevel.removeBlock(target, false);
                    }
                    continue;
                }
                if (serverLevel.isLoaded(target)) {
                    serverLevel.setBlock(target, entry.getValue(), Block.UPDATE_ALL);
                }
            }

            if (brokenPos.equals(this.worldPosition)) {
                serverLevel.removeBlock(this.worldPosition, false);
            }
            this.savedOriginalStates.clear();
        } finally {
            this.disassembling = false;
        }
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return this.createMultiblockMenu(syncId, inv, player);
    }

    public void openMachineMenu(@NotNull Player player) {
        if (player instanceof ServerPlayer serverPlayer && !this.isAssembling()) {
            serverPlayer.openMenu(new ExtendedScreenHandlerFactory<BlockPos>() {
                @Override
                public @NotNull BlockPos getScreenOpeningData(@NotNull ServerPlayer sp) {
                    return AbstractIndustrialMultiblockBlockEntity.this.worldPosition;
                }

                @Override
                public @NotNull Component getDisplayName() {
                    return AbstractIndustrialMultiblockBlockEntity.this.getBlockState().getBlock().getName();
                }

                @Override
                public @NotNull AbstractContainerMenu createMenu(int syncId, @NotNull Inventory inv, @NotNull Player p) {
                    MachineMenu<?> menu = AbstractIndustrialMultiblockBlockEntity.this.createMultiblockMenu(syncId, inv, p);
                    menu.registerData(menu.getData());
                    return menu;
                }
            });
        }
    }

    @Override
    public @NotNull BlockPos getSubZoneOrigin() {
        return this.worldPosition;
    }

    @Override
    public @NotNull Direction getSubZoneFacing() {
        BlockState state = this.getBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        return this.formedFacing;
    }

    @Override
    public void applyClientSubZoneEvent(@NotNull SubZoneActionS2CPayload payload) {
        if (payload.actionCode() == SubZoneActionS2CPayload.ACTION_ASSEMBLY_STAGE) {
            this.assemblyTicks = payload.value() >= 4 ? ASSEMBLY_DURATION_TICKS : Math.max(this.assemblyTicks, (payload.value() - 1) * 20);
        }
    }

    protected void syncToClients() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    protected static int hashSlot(@NotNull ItemResourceSlot slot) {
        if (slot.isEmpty()) {
            return 0;
        }
        return 31 * BuiltInRegistries.ITEM.getId(slot.getResource()) + (int) slot.getAmount();
    }

    protected @NotNull ItemStack snapshotSlot(int slotIndex) {
        ItemResourceSlot slot = this.itemStorage().slot(slotIndex);
        if (slot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return this.itemStorage().getItem(slotIndex).copy();
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putString("Facing", this.formedFacing.getName());
        tag.putInt("AsmTicks", this.assemblyTicks);
        tag.putInt("PortModes", this.packedPortModes);
        tag.putLong("EnergySnap", this.energyStorage().getAmount());
        tag.putInt("Viewers", this.menuOpenAnimator.getServerViewerCount());
        this.writeClientDisplayTag(tag, registries);
        return tag;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Facing", this.formedFacing.getName());
        tag.putInt("AsmTicks", this.assemblyTicks);
        tag.putInt("PortModes", this.packedPortModes);

        ListTag originals = new ListTag();
        for (Map.Entry<BlockPos, BlockState> entry : this.savedOriginalStates.entrySet()) {
            CompoundTag cellTag = new CompoundTag();
            cellTag.putInt("X", entry.getKey().getX());
            cellTag.putInt("Y", entry.getKey().getY());
            cellTag.putInt("Z", entry.getKey().getZ());
            cellTag.put("State", NbtUtils.writeBlockState(entry.getValue()));
            originals.add(cellTag);
        }
        tag.put("SavedStates", originals);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Facing", Tag.TAG_STRING)) {
            Direction d = Direction.byName(tag.getString("Facing"));
            if (d != null && d.getAxis().isHorizontal()) {
                this.formedFacing = d;
            }
        }
        if (tag.contains("AsmTicks", Tag.TAG_INT)) {
            this.assemblyTicks = Mth.clamp(tag.getInt("AsmTicks"), 0, ASSEMBLY_DURATION_TICKS);
        }
        if (tag.contains("PortModes", Tag.TAG_INT)) {
            this.packedPortModes = tag.getInt("PortModes");
        }
        if (tag.contains("EnergySnap", Tag.TAG_LONG)) {
            this.clientEnergySnapshot = tag.getLong("EnergySnap");
        }
        if (tag.contains("Viewers", Tag.TAG_INT)) {
            this.menuOpenAnimator.setClientViewerCount(tag.getInt("Viewers"));
        }
        if (tag.contains("SavedStates", Tag.TAG_LIST)) {
            this.savedOriginalStates.clear();
            ListTag originals = tag.getList("SavedStates", Tag.TAG_COMPOUND);
            var blockLookup = registries.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK);
            for (int i = 0; i < originals.size(); i++) {
                CompoundTag cellTag = originals.getCompound(i);
                BlockPos cellPos = new BlockPos(cellTag.getInt("X"), cellTag.getInt("Y"), cellTag.getInt("Z"));
                BlockState cellState = NbtUtils.readBlockState(blockLookup, cellTag.getCompound("State"));
                this.savedOriginalStates.put(cellPos, cellState);
            }
        }
        this.readClientDisplayTag(tag, registries);
    }
}
