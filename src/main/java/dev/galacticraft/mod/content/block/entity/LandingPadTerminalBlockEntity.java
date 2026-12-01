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

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.rocket.assembly.AttachmentNode.CrossfeedMode;
import dev.galacticraft.api.rocket.assembly.RadialBoosterGroup;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.assembly.RocketStageNode;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.data.RocketPartComposition;
import dev.galacticraft.api.rocket.part.data.RocketPartStats;
import dev.galacticraft.api.rocket.part.modular.FootprintMode;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformPadDetector;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import dev.galacticraft.mod.content.block.rocket.ModularRocketPartBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.rocket.assembly.RocketAssemblyGraphBuilder;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.part.RocketPartCostCalculator;
import dev.galacticraft.mod.content.rocket.physics.ModularFlightPhysics;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.content.rocket.physics.PropellantType;
import dev.galacticraft.mod.particle.EntityParticleOption;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.screen.LandingPadTerminalMenu;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Dedicated open-sky Landing Pad host ({@link ModularPadHost}) separate from the VAB
 * {@link HangarTerminalBlockEntity}. Manages a flat reinforced deck of {@link ReinforcedLaunchPadBlock}
 * tiles ({@code 3x3} through {@code 11x11}) with zero gantry/assembly tower, adopting landed modular
 * rockets, exposing cargo/fuel transfer for {@code CargoLoader}, {@code CargoUnloader}, and pipes,
 * and supporting both manual and {@code LaunchController}-driven re-launches.
 */
@SuppressWarnings("UnstableApiUsage")
public class LandingPadTerminalBlockEntity extends BlockEntity implements ModularPadHost, ExtendedScreenHandlerFactory<BlockPos> {
    public static final int LAUNCH_COUNTDOWN_TOTAL_TICKS = HangarTerminalBlockEntity.LAUNCH_COUNTDOWN_TOTAL_TICKS;
    public static final int THRUST_BUILDUP_START_TICKS = HangarTerminalBlockEntity.THRUST_BUILDUP_START_TICKS;

    private static final String TAG_PAD_NAME = "PadName";
    private static final String TAG_PAD_FREQUENCY = "PadFrequency";
    private static final String TAG_PAD_SIZE = "PadSize";
    private static final String TAG_FORMED = "Formed";
    private static final String TAG_PAD_CENTER_OFFSET = "PadCenterOffset";
    private static final String TAG_DECK_WIDTH_X = "DeckWidthX";
    private static final String TAG_DECK_DEPTH_Z = "DeckDepthZ";
    private static final String TAG_LINKED_TILES = "LinkedTiles";
    private static final String TAG_ROCKET_DOCKED = "RocketDocked";
    private static final String TAG_DOCKED_PARTS = "DockedParts";
    private static final String TAG_ASSEMBLY_GRAPH = "AssemblyGraph";
    private static final String TAG_ROCKET_ENERGY = "RocketEnergy";
    private static final String TAG_ROCKET_OXYGEN = "RocketOxygen";
    private static final String TAG_ROCKET_CARGO = "RocketCargo";
    private static final String TAG_LAUNCH_COUNTDOWN = "LaunchCountdown";
    private static final String TAG_AUTONOMOUS_PENDING = "AutonomousPending";
    private static final String TAG_AUTONOMOUS_ORIGIN_FREQ = "AutonomousOriginFreq";
    private static final String TAG_AUTONOMOUS_DEST_FREQ = "AutonomousDestFreq";
    private static final String TAG_AUTONOMOUS_CTRL_POS = "AutonomousCtrlPos";

    private String padName = "";
    private int padFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    private PlatformSize padSize = PlatformSize.SIZE_3X3;
    private boolean formed = false;
    private BlockPos padCenterOffset = new BlockPos(0, 0, -3);
    private int deckWidthX = PlatformSize.SIZE_3X3.padDeckWidth();
    private int deckDepthZ = PlatformSize.SIZE_3X3.padDeckWidth();
    private final List<BlockPos> linkedPadTiles = new ArrayList<>();

    private boolean rocketDocked = false;
    private boolean tearingDownRocket = false;
    private final List<BlockPos> dockedRocketParts = new ArrayList<>();
    private RocketAssemblyGraph assemblyGraph = RocketAssemblyGraph.EMPTY;
    private long rocketEnergyGj = 0L;
    private long rocketOxygenDroplets = 0L;

    private final SimpleContainer rocketCargo = new SimpleContainer(SpatialRocketCargoHelper.MAX_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            LandingPadTerminalBlockEntity.this.setChanged();
        }
    };
    private final Storage<ItemVariant> rocketCargoStorage = SpatialRocketCargoHelper.createStorage(this.rocketCargo, this::getRocketCargoSlotCapacity);
    private final Storage<FluidVariant> rocketFuelStorage = new PadFuelTankStorage();

    private int launchCountdownTicks = 0;
    private boolean autonomousLaunchPending = false;
    private int autonomousOriginFrequency = 0;
    private int autonomousDestinationFrequency = 0;
    private @Nullable BlockPos autonomousOriginControllerPos = null;
    private final List<UUID> launchCrewUuids = new ArrayList<>();

    public LandingPadTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.LANDING_PAD_TERMINAL, pos, state);
        Direction facing = state.hasProperty(LandingPadTerminalBlock.FACING) ? state.getValue(LandingPadTerminalBlock.FACING) : Direction.NORTH;
        this.padCenterOffset = computeDefaultCenterOffset(facing, this.padSize);
    }

    private static BlockPos computeDefaultCenterOffset(Direction facing, PlatformSize size) {
        int halfSpan = size.padDeckWidth() / 2;
        Direction back = facing.getOpposite();
        return BlockPos.ZERO.relative(back, halfSpan + 1);
    }

    public @NotNull PlatformSize getPadSize() {
        return this.padSize;
    }

    public void setPadSize(@NotNull PlatformSize size) {
        if (this.formed) {
            return;
        }
        this.padSize = size;
        this.padCenterOffset = computeDefaultCenterOffset(this.getPadFacing(), size);
        this.deckWidthX = size.padDeckWidth();
        this.deckDepthZ = size.padDeckWidth();
        this.setChanged();
        this.sync();
    }

    public int getDeckWidthX() {
        return this.deckWidthX > 0 ? this.deckWidthX : this.padSize.padDeckWidth();
    }

    public int getDeckDepthZ() {
        return this.deckDepthZ > 0 ? this.deckDepthZ : this.padSize.padDeckWidth();
    }

    public @NotNull Storage<FluidVariant> getFuelStorage() {
        return this.rocketFuelStorage;
    }

    @Override
    public @Nullable Storage<FluidVariant> getRocketFluidStorage() {
        return this.isRocketDocked() ? this.rocketFuelStorage : null;
    }

    @Override
    public @NotNull BlockPos getHostBlockPos() {
        return this.worldPosition;
    }

    @Override
    public @NotNull BlockPos getPadCenterPos() {
        return this.worldPosition.offset(this.padCenterOffset);
    }

    @Override
    public @NotNull Direction getPadFacing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(LandingPadTerminalBlock.FACING) ? state.getValue(LandingPadTerminalBlock.FACING) : Direction.NORTH;
    }

    @Override
    public boolean isPadFormed() {
        return this.formed;
    }

    @Override
    public boolean isLandingPadOnly() {
        return true;
    }

    @Override
    public boolean isHostRemoved() {
        return this.isRemoved();
    }

    @Override
    public boolean isRocketDocked() {
        return this.rocketDocked && !this.assemblyGraph.isEmpty() && !this.dockedRocketParts.isEmpty();
    }

    public @NotNull List<BlockPos> getAssembledRocketPartPositions() {
        return Collections.unmodifiableList(this.dockedRocketParts);
    }

    public @NotNull RocketAssemblyGraph getAssemblyGraph() {
        return this.assemblyGraph;
    }

    public long getRocketEnergy() {
        return this.rocketEnergyGj;
    }

    public long getRocketOxygenDroplets() {
        return this.rocketOxygenDroplets;
    }

    public @NotNull NonNullList<ItemStack> copyRocketCargoStacks() {
        NonNullList<ItemStack> copy = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            copy.set(i, this.rocketCargo.getItem(i).copy());
        }
        return copy;
    }

    @Override
    public int getMaxRocketDiameter() {
        return this.padSize.diameter();
    }

    @Override
    public int getPadDeckWidth() {
        return this.padSize.padDeckWidth();
    }

    @Override
    public boolean isPartOfDockedRocket(@Nullable BlockPos pos) {
        return this.rocketDocked && pos != null && this.dockedRocketParts.contains(pos);
    }

    @Override
    public boolean isTearingDownRocket() {
        return this.tearingDownRocket;
    }

    public int getLaunchCountdownTicks() {
        return this.launchCountdownTicks;
    }

    @Override
    public boolean isLaunchSequenceActive() {
        return this.launchCountdownTicks > 0;
    }

    @Override
    public boolean isAutonomousLaunchPending() {
        return this.autonomousLaunchPending;
    }

    @Override
    public @NotNull String getPadName() {
        return this.padName;
    }

    @Override
    public int getPadFrequency() {
        return this.padFrequency;
    }

    @Override
    public void ensurePadRegistered(@NotNull ServerLevel serverLevel) {
        if (!this.formed || this.isRemoved()) {
            return;
        }
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(serverLevel.getServer());
        GlobalPos selfPos = GlobalPos.of(serverLevel.dimension(), this.worldPosition);
        if (this.padFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY) {
            int existing = data.getFrequencyAt(selfPos);
            this.padFrequency = existing > LaunchFrequencySavedData.UNSET_FREQUENCY ? existing : data.allocateFreeFrequency();
            this.setChanged();
        }
        if (!data.registerFrequency(this.padFrequency, selfPos, this.padName, true)) {
            this.padFrequency = data.allocateFreeFrequency();
            data.registerFrequency(this.padFrequency, selfPos, this.padName, true);
            this.setChanged();
        }
    }

    private void unregisterFromGlobalIndex(@NotNull ServerLevel serverLevel) {
        LaunchFrequencySavedData.get(serverLevel.getServer())
                .unregisterAt(GlobalPos.of(serverLevel.dimension(), this.worldPosition));
        this.padFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    }

    @Override
    public void setPadName(@Nullable String name) {
        String clean = ModularPadHost.sanitizePadName(name);
        if (!clean.equals(this.padName)) {
            this.padName = clean;
            if (this.level instanceof ServerLevel serverLevel && this.formed) {
                this.ensurePadRegistered(serverLevel);
            }
            this.propagateNameToAdjacentControllers();
            this.setChanged();
            this.sync();
        }
    }

    private void propagateNameToAdjacentControllers() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (Direction dir : Direction.values()) {
            BlockPos adj = this.worldPosition.relative(dir);
            if (serverLevel.isLoaded(adj) && serverLevel.getBlockEntity(adj) instanceof LaunchControllerBlockEntity ctrl) {
                ctrl.syncPadNameFromHost(this.padName, serverLevel);
            }
        }
    }

    /**
     * Forms this dedicated landing pad. First attempts to detect and adopt an already-placed flat
     * {@link ReinforcedLaunchPadBlock} deck adjacent to the terminal; if none exists and {@code buildDeckIfMissing}
     * is true (Creative mode or Survival with pad tiles), builds a clean open-sky flat deck of {@link #padSize}
     * with zero gantry/hangar structure.
     */
    public boolean formLandingPad(@Nullable Player actor, boolean creativeAutoBuild) {
        if (!(this.level instanceof ServerLevel serverLevel) || this.formed) {
            return false;
        }

        // 1. Try linking an already-built flat ReinforcedLaunchPadBlock deck adjacent to the terminal
        PlatformPadDetector.DetectionResult detected = PlatformPadDetector.detectAdjacentPad(serverLevel, this.worldPosition, this.getPadFacing());
        List<BlockPos> padTiles = new ArrayList<>();
        BlockPos padCenter = null;

        if (detected != null && detected.widthX() >= 3 && detected.depthZ() >= 3) {
            padCenter = detected.padCenter().immutable();
            boolean centerValid = serverLevel.getBlockState(padCenter).getBlock() instanceof ReinforcedLaunchPadBlock;
            int minX = padCenter.getX() - (detected.widthX() - 1) / 2;
            int maxX = minX + detected.widthX() - 1;
            int minZ = padCenter.getZ() - (detected.depthZ() - 1) / 2;
            int maxZ = minZ + detected.depthZ() - 1;
            boolean ownedByAnotherHost = false;
            List<BlockPos> candidateTiles = new ArrayList<>();
            if (centerValid) {
                for (int tx = minX; tx <= maxX; tx++) {
                    for (int tz = minZ; tz <= maxZ; tz++) {
                        BlockPos p = new BlockPos(tx, padCenter.getY(), tz);
                        if (serverLevel.getBlockState(p).getBlock() instanceof ReinforcedLaunchPadBlock) {
                            BlockPos existingMaster = MultiblockLinkManager.getMasterPos(serverLevel, p);
                            if (existingMaster != null
                                    && !existingMaster.equals(this.worldPosition)
                                    && serverLevel.isLoaded(existingMaster)
                                    && serverLevel.getBlockEntity(existingMaster) instanceof ModularPadHost otherHost
                                    && otherHost.isPadFormed()) {
                                ownedByAnotherHost = true;
                                break;
                            }
                            candidateTiles.add(p);
                        }
                    }
                    if (ownedByAnotherHost) {
                        break;
                    }
                }
            }
            if (ownedByAnotherHost) {
                if (actor instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("[POUSO] Esta plataforma já pertence a outro terminal!").withStyle(ChatFormatting.RED), true);
                }
                return false;
            }
            if (centerValid && candidateTiles.size() >= 9) {
                int span = Math.min(detected.widthX(), detected.depthZ());
                this.padSize = sizeForSpan(span);
                padTiles.addAll(candidateTiles);
            }
        }
        if (padTiles.isEmpty()) {
            // 2. Build a clean flat square deck of ReinforcedLaunchPadBlock right behind the terminal
            padCenter = this.worldPosition.offset(computeDefaultCenterOffset(this.getPadFacing(), this.padSize)).immutable();
            int half = this.padSize.padDeckWidth() / 2;
            int needed = this.padSize.padDeckWidth() * this.padSize.padDeckWidth();
            List<BlockPos> missing = new ArrayList<>();
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    BlockPos p = padCenter.offset(dx, 0, dz).immutable();
                    BlockState cur = serverLevel.getBlockState(p);
                    if (cur.getBlock() instanceof ReinforcedLaunchPadBlock) {
                        BlockPos existingMaster = MultiblockLinkManager.getMasterPos(serverLevel, p);
                        if (existingMaster != null
                                && !existingMaster.equals(this.worldPosition)
                                && serverLevel.isLoaded(existingMaster)
                                && serverLevel.getBlockEntity(existingMaster) instanceof ModularPadHost otherHost
                                && otherHost.isPadFormed()) {
                            if (actor instanceof ServerPlayer sp) {
                                sp.displayClientMessage(Component.literal("[POUSO] Área sobrepõe outra plataforma ativa!").withStyle(ChatFormatting.RED), true);
                            }
                            return false;
                        }
                        padTiles.add(p);
                    } else if (cur.isAir() || cur.canBeReplaced()) {
                        missing.add(p);
                    } else {
                        if (actor instanceof ServerPlayer sp) {
                            sp.displayClientMessage(Component.literal("[POUSO] Área obstruída em " + p.toShortString()).withStyle(ChatFormatting.RED), true);
                        }
                        return false;
                    }
                }
            }
            if (!missing.isEmpty()) {
                if (!creativeAutoBuild) {
                    if (actor instanceof ServerPlayer sp) {
                        int available = countItemInInventory(sp, GCBlocks.REINFORCED_LAUNCH_PAD.asItem());
                        if (available < missing.size()) {
                            sp.displayClientMessage(
                                    Component.literal("[POUSO] Coloque " + needed + " blocos de Plataforma Reforçada ou tenha " + missing.size() + " no inventário!")
                                            .withStyle(ChatFormatting.YELLOW),
                                    true
                            );
                            return false;
                        }
                        consumeItemFromInventory(sp, GCBlocks.REINFORCED_LAUNCH_PAD.asItem(), missing.size());
                    } else {
                        return false;
                    }
                }
                BlockState basePad = GCBlocks.REINFORCED_LAUNCH_PAD.defaultBlockState();
                for (BlockPos p : missing) {
                    serverLevel.setBlock(p, basePad, Block.UPDATE_ALL);
                    padTiles.add(p);
                }
                // Trigger seamless auto-connect shape updates across the flat deck
                for (BlockPos p : padTiles) {
                    BlockState st = serverLevel.getBlockState(p);
                    if (st.getBlock() instanceof ReinforcedLaunchPadBlock) {
                        BlockState updated = st.updateShape(Direction.NORTH, serverLevel.getBlockState(p.north()), serverLevel, p, p.north());
                        if (updated != st) {
                            serverLevel.setBlock(p, updated, Block.UPDATE_ALL);
                        }
                    }
                }
            }
        }

        // Keep compiler happy when detected succeeded cleanly
        if (padCenter == null || padTiles.isEmpty()) {
            return false;
        }

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos p : padTiles) {
            if (p.getX() < minX) minX = p.getX();
            if (p.getX() > maxX) maxX = p.getX();
            if (p.getZ() < minZ) minZ = p.getZ();
            if (p.getZ() > maxZ) maxZ = p.getZ();
        }
        this.deckWidthX = Math.max(3, maxX - minX + 1);
        this.deckDepthZ = Math.max(3, maxZ - minZ + 1);
        this.padCenterOffset = padCenter.subtract(this.worldPosition).immutable();
        this.linkedPadTiles.clear();
        this.linkedPadTiles.addAll(padTiles);
        MultiblockLinkManager.linkAll(serverLevel, this.linkedPadTiles, this.worldPosition);
        this.formed = true;
        this.ensurePadRegistered(serverLevel);
        this.setPadTilesFormedVisual(serverLevel, this.linkedPadTiles, true);
        this.updateActiveBlockState(true);
        serverLevel.playSound(null, padCenter, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.25F);
        serverLevel.playSound(null, padCenter, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.65F, 1.35F);
        this.setChanged();
        this.sync();
        return true;
    }

    private void setPadTilesFormedVisual(@NotNull ServerLevel serverLevel, @NotNull List<BlockPos> tiles, boolean formedVisual) {
        for (BlockPos p : tiles) {
            if (!serverLevel.isLoaded(p)) {
                continue;
            }
            BlockState st = serverLevel.getBlockState(p);
            if (st.getBlock() instanceof ReinforcedLaunchPadBlock
                    && st.hasProperty(ReinforcedLaunchPadBlock.LANDING_PAD)
                    && st.getValue(ReinforcedLaunchPadBlock.LANDING_PAD) != formedVisual) {
                serverLevel.setBlock(p, st.setValue(ReinforcedLaunchPadBlock.LANDING_PAD, formedVisual), Block.UPDATE_CLIENTS);
            }
        }
        for (BlockPos p : tiles) {
            if (!serverLevel.isLoaded(p)) {
                continue;
            }
            BlockState st = serverLevel.getBlockState(p);
            if (st.getBlock() instanceof ReinforcedLaunchPadBlock) {
                BlockState updated = st.updateShape(Direction.NORTH, serverLevel.getBlockState(p.north()), serverLevel, p, p.north());
                serverLevel.setBlock(p, updated, Block.UPDATE_ALL);
                if (formedVisual && updated.getValue(ReinforcedLaunchPadBlock.PART) != ReinforcedLaunchPadBlock.PadPart.CENTER) {
                    serverLevel.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 0.55, p.getZ() + 0.5, 2, 0.25, 0.05, 0.25, 0.01);
                }
            }
        }
    }

    public boolean disassembleLandingPad() {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed) {
            return false;
        }
        if (this.isRocketDocked() || this.isLaunchSequenceActive()) {
            return false;
        }
        if (!this.linkedPadTiles.isEmpty()) {
            List<BlockPos> tilesToRevert = new ArrayList<>(this.linkedPadTiles);
            MultiblockLinkManager.unlinkAll(serverLevel, this.linkedPadTiles);
            this.linkedPadTiles.clear();
            this.setPadTilesFormedVisual(serverLevel, tilesToRevert, false);
        }
        this.formed = false;
        this.unregisterFromGlobalIndex(serverLevel);
        this.updateActiveBlockState(false);
        this.setChanged();
        this.sync();
        return true;
    }

    public void onTerminalBroken() {
        if (this.level instanceof ServerLevel serverLevel) {
            this.unbindDockedRocket(serverLevel, true);
            this.unregisterFromGlobalIndex(serverLevel);
            if (!this.linkedPadTiles.isEmpty()) {
                List<BlockPos> tilesToRevert = new ArrayList<>(this.linkedPadTiles);
                MultiblockLinkManager.unlinkAll(serverLevel, this.linkedPadTiles);
                this.linkedPadTiles.clear();
                this.setPadTilesFormedVisual(serverLevel, tilesToRevert, false);
            }
        }
        this.formed = false;
        this.rocketDocked = false;
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
    }

    /**
     * Called by {@link ReinforcedLaunchPadBlock#onRemove} when a linked pad slab belonging to this
     * formed landing pad is broken so the structure cleanly unforms without leaving ghost links or
     * dropping/losing rocket cargo.
     */
    public void onPadTileBroken(@NotNull BlockPos brokenTilePos) {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed) {
            return;
        }
        if (!this.linkedPadTiles.contains(brokenTilePos)) {
            return;
        }
        if (this.isRocketDocked()) {
            this.unbindDockedRocket(serverLevel, true);
        }
        List<BlockPos> tilesToRevert = new ArrayList<>(this.linkedPadTiles);
        tilesToRevert.remove(brokenTilePos);
        MultiblockLinkManager.unlinkAll(serverLevel, this.linkedPadTiles);
        this.linkedPadTiles.clear();
        this.setPadTilesFormedVisual(serverLevel, tilesToRevert, false);
        this.formed = false;
        this.unregisterFromGlobalIndex(serverLevel);
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.updateActiveBlockState(false);
        this.setChanged();
        this.sync();
    }

    private void unbindDockedRocket(@NotNull ServerLevel serverLevel, boolean dropCargo) {
        for (BlockPos partPos : this.dockedRocketParts) {
            if (serverLevel.isLoaded(partPos)
                    && serverLevel.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                partBe.setAssembledTerminalPos(null);
            }
        }
        this.dockedRocketParts.clear();
        this.assemblyGraph = RocketAssemblyGraph.EMPTY;
        this.rocketDocked = false;
        this.rocketEnergyGj = 0L;
        this.rocketOxygenDroplets = 0L;
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.launchCrewUuids.clear();
        if (dropCargo && !this.rocketCargo.isEmpty()) {
            Containers.dropContents(serverLevel, this.worldPosition.above(), this.rocketCargo);
        }
        this.rocketCargo.clearContent();
    }

    @Override
    public void tearDownDockedRocket(@NotNull Level level, @Nullable BlockPos brokenPos, @Nullable Player player, boolean dropItems) {
        if (level.isClientSide || this.tearingDownRocket) {
            return;
        }
        this.tearingDownRocket = true;
        try {
            List<BlockPos> targets = new ArrayList<>(this.dockedRocketParts);
            this.dockedRocketParts.clear();
            this.assemblyGraph = RocketAssemblyGraph.EMPTY;
            this.rocketDocked = false;
            this.rocketEnergyGj = 0L;
            this.rocketOxygenDroplets = 0L;
            this.launchCountdownTicks = 0;
            this.autonomousLaunchPending = false;
            this.autonomousOriginFrequency = 0;
            this.autonomousDestinationFrequency = 0;
            this.autonomousOriginControllerPos = null;
            this.launchCrewUuids.clear();

            if (dropItems && !this.isRocketCargoEmpty()) {
                BlockPos dropPos = brokenPos != null ? brokenPos : this.getPadCenterPos().above();
                Containers.dropContents(level, dropPos, this.rocketCargo);
            }
            this.rocketCargo.clearContent();

            for (BlockPos partPos : targets) {
                if (level.isLoaded(partPos)
                        && level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                        && !partBe.isRemoved()) {
                    partBe.clearAssembledTerminalPosQuiet();
                    partBe.tearDown(level, brokenPos != null ? brokenPos : partPos, player, dropItems);
                }
            }
            this.setChanged();
            this.sync();
        } finally {
            this.tearingDownRocket = false;
        }
    }

    private static PlatformSize sizeForSpan(int span) {
        if (span >= 13) return PlatformSize.SIZE_11X11;
        if (span >= 11) return PlatformSize.SIZE_9X9;
        if (span >= 9) return PlatformSize.SIZE_7X7;
        if (span >= 7) return PlatformSize.SIZE_5X5;
        if (span >= 5) return PlatformSize.SIZE_3X3;
        return PlatformSize.SIZE_1X1;
    }

    private static int countItemInInventory(Player player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static void consumeItemFromInventory(Player player, net.minecraft.world.item.Item item, int count) {
        int remaining = count;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                int take = Math.min(remaining, st.getCount());
                st.shrink(take);
                remaining -= take;
            }
        }
    }

    private void updateActiveBlockState(boolean active) {
        if (this.level != null && !this.level.isClientSide) {
            BlockState cur = this.getBlockState();
            if (cur.hasProperty(LandingPadTerminalBlock.ACTIVE) && cur.getValue(LandingPadTerminalBlock.ACTIVE) != active) {
                this.level.setBlock(this.worldPosition, cur.setValue(LandingPadTerminalBlock.ACTIVE, active), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public @NotNull SimpleContainer getRocketCargo() {
        return this.rocketCargo;
    }

    @Override
    public @NotNull Storage<ItemVariant> getRocketCargoStorage() {
        return this.rocketCargoStorage;
    }

    @Override
    public int getRocketCargoSlotCapacity() {
        if (!this.isRocketDocked()) {
            return 0;
        }
        return SpatialRocketCargoHelper.computeCargoSlots(this.assemblyGraph);
    }

    @Override
    public int getRocketCargoRows() {
        return SpatialRocketCargoHelper.rowsForSlots(this.getRocketCargoSlotCapacity());
    }

    @Override
    public boolean isRocketCargoFull() {
        return SpatialRocketCargoHelper.isCargoFull(this.rocketCargo, this.getRocketCargoSlotCapacity());
    }

    @Override
    public boolean isRocketCargoEmpty() {
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            if (!this.rocketCargo.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isRocketFullyFueled() {
        if (!this.isRocketDocked()) {
            return false;
        }
        long cap = this.assemblyGraph.totalFuelCapacityDroplets();
        if (cap <= 0L) {
            RocketStageNode stage0 = this.assemblyGraph.activeStage();
            return stage0 != null
                    && stage0.activeThrustKn() > 0.0
                    && ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID;
        }
        return this.assemblyGraph.totalCurrentFuelDroplets() >= cap;
    }

    @Override
    public float getRocketFuelPercent() {
        if (!this.isRocketDocked()) {
            return 0.0F;
        }
        long cap = this.assemblyGraph.totalFuelCapacityDroplets();
        if (cap <= 0L) {
            RocketStageNode stage0 = this.assemblyGraph.activeStage();
            return (stage0 != null && ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID) ? 100.0F : 0.0F;
        }
        return Math.clamp((float) this.assemblyGraph.totalCurrentFuelDroplets() * 100.0F / (float) cap, 0.0F, 100.0F);
    }

    public boolean creativeFillRocketFuel() {
        if (!this.isRocketDocked()) {
            return false;
        }
        RocketAssemblyGraph updated = this.assemblyGraph;
        for (RocketStageNode stage : updated.stages()) {
            if (!stage.decoupled()) {
                List<RadialBoosterGroup> fullGroups = new ArrayList<>(stage.radialGroups().size());
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (!group.decoupled() && group.fuelCapacityDroplets() > 0L) {
                        fullGroups.add(group.withCurrentFuel(group.fuelCapacityDroplets()));
                    } else {
                        fullGroups.add(group);
                    }
                }
                updated = updated.withUpdatedStage(stage.withUpdatedFuelAndBoosters(stage.fuelCapacityDroplets(), fullGroups));
            }
        }
        this.assemblyGraph = updated;
        this.setChanged();
        this.sync();
        return true;
    }

    @Override
    public @Nullable CompoundTag detachRocketForTransporter(@NotNull HolderLookup.Provider registries) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDownRocket
                || !this.isRocketDocked() || this.isLaunchSequenceActive()) {
            return null;
        }
        List<ModularRocketPartBlockEntity> entities = new ArrayList<>(this.dockedRocketParts.size());
        for (BlockPos pos : this.dockedRocketParts) {
            if (this.level.isLoaded(pos)
                    && this.level.getBlockEntity(pos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                entities.add(partBe);
            }
        }
        if (entities.isEmpty()) {
            return null;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        int minY = Integer.MAX_VALUE;
        for (ModularRocketPartBlockEntity be : entities) {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            if (local.getY() < minY) {
                minY = local.getY();
            }
        }
        if (minY == Integer.MAX_VALUE) {
            minY = 1;
        }

        CompoundTag root = new CompoundTag();
        root.putBoolean("Horizontal", false);

        ListTag partsList = new ListTag();
        for (ModularRocketPartBlockEntity be : entities) {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            CompoundTag pt = new CompoundTag();
            pt.put("Item", be.createConfiguredStack().save(registries));
            pt.putInt("RelX", local.getX());
            pt.putInt("RelY", local.getY() - minY);
            pt.putInt("RelZ", local.getZ());
            if (Math.abs(be.getRadialVisualOffsetX()) > 1.0e-4F) {
                pt.putFloat("VisOffX", be.getRadialVisualOffsetX());
            }
            if (Math.abs(be.getRadialVisualOffsetZ()) > 1.0e-4F) {
                pt.putFloat("VisOffZ", be.getRadialVisualOffsetZ());
            }
            if (!be.getScienceDrive().isEmpty()) {
                pt.put("ScienceDrive", be.getScienceDrive().save(registries));
            }
            partsList.add(pt);
        }
        root.put("Parts", partsList);

        ListTag stageList = new ListTag();
        ListTag boosterList = new ListTag();
        CrossfeedMode preservedCrossfeed = CrossfeedMode.ISOLATED;
        for (RocketStageNode stage : this.assemblyGraph.stages()) {
            if (!stage.decoupled()) {
                CompoundTag st = new CompoundTag();
                st.putInt("Stage", stage.stageIndex());
                st.putLong("Droplets", stage.currentFuelDroplets());
                stageList.add(st);
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (!group.decoupled()) {
                        preservedCrossfeed = group.crossfeedMode();
                        CompoundTag bt = new CompoundTag();
                        bt.putString("Group", group.groupId());
                        bt.putLong("Droplets", group.currentFuelDroplets());
                        boosterList.add(bt);
                    }
                }
            }
        }
        root.putString("CrossfeedMode", preservedCrossfeed.name());
        root.put("StageFuels", stageList);
        root.put("BoosterFuels", boosterList);
        root.putLong("RocketEnergy", this.rocketEnergyGj);
        root.putLong("RocketOxygen", this.rocketOxygenDroplets);

        ListTag cargoList = new ListTag();
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            ItemStack st = this.rocketCargo.getItem(i);
            if (!st.isEmpty()) {
                CompoundTag ct = new CompoundTag();
                ct.putInt("Slot", i);
                cargoList.add(st.save(registries, ct));
            }
        }
        root.put("RocketCargo", cargoList);

        this.tearDownDockedRocket(this.level, null, null, false);
        this.level.playSound(null, padCenter.above(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.0F, 0.85F);
        return root;
    }

    @Override
    public boolean deployRocketFromTransporter(@NotNull CompoundTag rocketTag, @NotNull HolderLookup.Provider registries) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDownRocket
                || this.isRocketDocked() || this.isLaunchSequenceActive() || !rocketTag.contains("Parts", Tag.TAG_LIST)) {
            return false;
        }
        ListTag partsList = rocketTag.getList("Parts", Tag.TAG_COMPOUND);
        if (partsList.isEmpty()) {
            return false;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();

        record ParsedPart(ItemStack stack, RocketPartConfig cfg, int rx, int ry, int rz, float visX, float visZ, ItemStack drive) {
        }
        List<ParsedPart> parsed = new ArrayList<>(partsList.size());
        int maxDiam = 1;
        for (int i = 0; i < partsList.size(); i++) {
            CompoundTag pt = partsList.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(registries, pt.getCompound("Item"));
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                return false;
            }
            RocketPartConfig cfg = partItem.getConfig(stack);
            maxDiam = Math.max(maxDiam, Math.max(cfg.diameter(), cfg.topDiameter()));
            ItemStack drive = pt.contains("ScienceDrive", Tag.TAG_COMPOUND)
                    ? ItemStack.parseOptional(registries, pt.getCompound("ScienceDrive"))
                    : ItemStack.EMPTY;
            parsed.add(new ParsedPart(
                    stack, cfg, pt.getInt("RelX"), pt.getInt("RelY"), pt.getInt("RelZ"),
                    pt.getFloat("VisOffX"), pt.getFloat("VisOffZ"), drive
            ));
        }

        if (maxDiam > this.getMaxRocketDiameter()) {
            return false;
        }

        Set<Long> reservedVoxels = new HashSet<>();
        List<BlockPos> origins = new ArrayList<>(parsed.size());
        for (ParsedPart p : parsed) {
            BlockPos origin = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(p.rx(), 1 + p.ry(), p.rz()));
            if (origin.getY() + Math.max(1, p.cfg().heightBlocks()) > this.level.getMaxBuildHeight()) {
                return false;
            }
            Map<BlockPos, BoundsShape> fp = FootprintMode.computeLocalFootprint(p.cfg(), false);
            for (BlockPos local : fp.keySet()) {
                BlockPos wp = FootprintMode.toWorldPos(origin, facing, local, false);
                if (!reservedVoxels.add(wp.asLong())) {
                    return false;
                }
                BlockState existingState = this.level.getBlockState(wp);
                if (!existingState.isAir() && !existingState.canBeReplaced()) {
                    return false;
                }
            }
            origins.add(origin);
        }

        List<BlockPos> placedPositions = new ArrayList<>(parsed.size());
        List<ModularRocketPartBlockEntity> placedEntities = new ArrayList<>(parsed.size());
        for (int i = 0; i < parsed.size(); i++) {
            ParsedPart p = parsed.get(i);
            BlockPos origin = origins.get(i);
            Block partBlock = ModularRocketPartBlock.getBlockForCategory(p.cfg().category());
            BlockState masterState = partBlock.defaultBlockState()
                    .setValue(ModularRocketPartBlock.FACING, facing)
                    .setValue(ModularRocketPartBlock.HATCH_OPEN, false)
                    .setValue(ModularRocketPartBlock.HORIZONTAL, false);
            this.level.setBlock(origin, masterState, Block.UPDATE_ALL);
            if (this.level.getBlockEntity(origin) instanceof ModularRocketPartBlockEntity partBe) {
                PartIntegrity integrity = p.stack().get(GCDataComponents.PART_INTEGRITY);
                RocketPartComposition composition = p.stack().get(GCDataComponents.ROCKET_PART_COMPOSITION);
                RocketPartStats stats = RocketPartCostCalculator.calculate(p.cfg(), composition).stats();
                partBe.initializePart(p.cfg(), stats, integrity, composition, facing, false);
                if (Math.abs(p.visX()) > 1.0e-4F || Math.abs(p.visZ()) > 1.0e-4F) {
                    partBe.setRadialVisualOffset(p.visX(), p.visZ());
                }
                if (!p.drive().isEmpty()) {
                    partBe.setScienceDrive(p.drive());
                }
                placedPositions.add(origin.immutable());
                placedEntities.add(partBe);
            }
        }
        if (placedPositions.isEmpty()) {
            return false;
        }

        Map<Integer, Long> stageFuels = new HashMap<>();
        if (rocketTag.contains("StageFuels", Tag.TAG_LIST)) {
            ListTag stageList = rocketTag.getList("StageFuels", Tag.TAG_COMPOUND);
            for (int i = 0; i < stageList.size(); i++) {
                CompoundTag st = stageList.getCompound(i);
                stageFuels.put(st.getInt("Stage"), st.getLong("Droplets"));
            }
        }
        Map<String, Long> boosterFuels = new HashMap<>();
        if (rocketTag.contains("BoosterFuels", Tag.TAG_LIST)) {
            ListTag boosterList = rocketTag.getList("BoosterFuels", Tag.TAG_COMPOUND);
            for (int i = 0; i < boosterList.size(); i++) {
                CompoundTag bt = boosterList.getCompound(i);
                boosterFuels.put(bt.getString("Group"), bt.getLong("Droplets"));
            }
        }

        CrossfeedMode crossfeed = CrossfeedMode.ISOLATED;
        if (rocketTag.contains("CrossfeedMode", Tag.TAG_STRING)) {
            String rawCf = rocketTag.getString("CrossfeedMode");
            for (CrossfeedMode mode : CrossfeedMode.values()) {
                if (mode.name().equalsIgnoreCase(rawCf)) {
                    crossfeed = mode;
                    break;
                }
            }
        }
        RocketAssemblyGraphBuilder.BuildResult built = RocketAssemblyGraphBuilder.buildFromPad(
                padCenter, placedEntities, this.padSize, null, stageFuels, boosterFuels, crossfeed
        );
        NonNullList<ItemStack> cargo = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        if (rocketTag.contains("RocketCargo", Tag.TAG_LIST)) {
            ListTag cargoList = rocketTag.getList("RocketCargo", Tag.TAG_COMPOUND);
            for (int i = 0; i < cargoList.size(); i++) {
                CompoundTag ct = cargoList.getCompound(i);
                int slot = ct.getInt("Slot");
                if (slot >= 0 && slot < cargo.size()) {
                    ItemStack.parse(registries, ct).ifPresent(st -> cargo.set(slot, st));
                }
            }
        }

        this.adoptLandedModularRocket(
                placedPositions,
                built.graph(),
                Math.max(0L, rocketTag.getLong("RocketEnergy")),
                Math.max(0L, rocketTag.getLong("RocketOxygen")),
                cargo
        );
        this.level.playSound(null, padCenter.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.95F);
        return true;
    }

    @Override
    public void adoptLandedModularRocket(
            @NotNull List<BlockPos> masterPartPositions,
            @NotNull RocketAssemblyGraph landedGraph,
            long remainingEnergyGj,
            long remainingOxygenDroplets,
            @Nullable NonNullList<ItemStack> landedCargo
    ) {
        if (this.level == null || this.level.isClientSide || !this.formed) {
            return;
        }
        this.dockedRocketParts.clear();
        for (BlockPos pos : masterPartPositions) {
            BlockPos immutable = pos.immutable();
            this.dockedRocketParts.add(immutable);
            if (this.level.isLoaded(immutable)
                    && this.level.getBlockEntity(immutable) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                partBe.setAssembledTerminalPos(this.worldPosition);
            }
        }
        this.assemblyGraph = landedGraph;
        this.rocketDocked = !this.dockedRocketParts.isEmpty() && !landedGraph.isEmpty();
        this.rocketEnergyGj = Math.max(0L, remainingEnergyGj);
        this.rocketOxygenDroplets = Math.max(0L, remainingOxygenDroplets);
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.launchCrewUuids.clear();
        this.rocketCargo.clearContent();
        if (landedCargo != null) {
            int count = Math.min(landedCargo.size(), this.rocketCargo.getContainerSize());
            for (int i = 0; i < count; i++) {
                this.rocketCargo.setItem(i, landedCargo.get(i).copy());
            }
        }
        this.setChanged();
        this.sync();
    }

    @Override
    public void openReadOnlyRocketCargo(@NotNull ServerPlayer player) {
        if (!this.isRocketDocked()) {
            return;
        }
        int activeSlots = this.getRocketCargoSlotCapacity();
        if (activeSlots <= 0) {
            player.displayClientMessage(Component.literal("[CARGA] Foguete sem módulos de carga.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        player.openMenu(new ExtendedScreenHandlerFactory<dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData>() {
            @Override
            public dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData getScreenOpeningData(ServerPlayer sp) {
                return new dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData(true, activeSlots);
            }

            @Override
            public @NotNull Component getDisplayName() {
                return Component.literal("Carga no Pad de Pouso");
            }

            @Override
            public @NotNull AbstractContainerMenu createMenu(int syncId, Inventory playerInv, Player menuPlayer) {
                return new dev.galacticraft.mod.screen.RocketCargoMenu(
                        syncId,
                        playerInv,
                        LandingPadTerminalBlockEntity.this.rocketCargo,
                        true,
                        activeSlots,
                        p -> !LandingPadTerminalBlockEntity.this.isRemoved()
                                && LandingPadTerminalBlockEntity.this.isRocketDocked()
                                && (p.distanceToSqr(LandingPadTerminalBlockEntity.this.worldPosition.getCenter()) <= 144.0
                                || p.distanceToSqr(LandingPadTerminalBlockEntity.this.getPadCenterPos().getCenter()) <= 144.0)
                );
            }
        });
    }

    public boolean abortLaunchSequence(@Nullable String reason) {
        if (this.launchCountdownTicks <= 0) {
            return false;
        }
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.launchCrewUuids.clear();
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.getPadCenterPos().above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
        this.setChanged();
        this.sync();
        return true;
    }

    @Override
    public boolean startAutonomousLaunchSequence(int originFrequency, int destinationFrequency, @Nullable BlockPos controllerPos) {
        return this.startLaunchInternal(null, true, originFrequency, destinationFrequency, controllerPos);
    }

    public boolean startManualLaunchSequence(@Nullable ServerPlayer initiator) {
        return this.startLaunchInternal(initiator, false, 0, 0, null);
    }

    private boolean startLaunchInternal(
            @Nullable ServerPlayer initiator,
            boolean autonomous,
            int originFreq,
            int destFreq,
            @Nullable BlockPos controllerPos
    ) {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed || !this.isRocketDocked() || this.launchCountdownTicks > 0) {
            return false;
        }
        // Verify at least one physical master part still exists on the pad (guards against external /setblock)
        boolean anyPhysicalPart = false;
        for (BlockPos partPos : this.dockedRocketParts) {
            if (serverLevel.isLoaded(partPos)
                    && serverLevel.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                anyPhysicalPart = true;
                break;
            }
        }
        if (!anyPhysicalPart) {
            this.unbindDockedRocket(serverLevel, true);
            this.setChanged();
            this.sync();
            return false;
        }
        RocketStageNode stage0 = this.assemblyGraph.activeStage();
        if (stage0 == null || stage0.activeThrustKn() <= 0.0) {
            return false;
        }
        boolean hasPropellant = stage0.totalCurrentFuelDroplets() > 0L
                || ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID;
        if (!hasPropellant) {
            if (initiator != null) {
                initiator.displayClientMessage(Component.literal("[POUSO] Foguete sem propelente! Abasteça antes de decolar.").withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        for (RadialBoosterGroup group : stage0.radialGroups()) {
            if (!group.decoupled() && !group.solidBooster() && group.fuelCapacityDroplets() > 0L && group.currentFuelDroplets() <= 0L) {
                if (initiator != null) {
                    initiator.displayClientMessage(Component.literal("[POUSO] Boosters radiais sem propelente! Abasteça antes de decolar.").withStyle(ChatFormatting.RED), true);
                }
                return false;
            }
        }

        this.launchCrewUuids.clear();
        if (!autonomous && initiator != null && !this.assemblyGraph.crewSeats().isEmpty()) {
            this.launchCrewUuids.add(initiator.getUUID());
        }

        this.autonomousLaunchPending = autonomous;
        this.autonomousOriginFrequency = autonomous ? originFreq : 0;
        this.autonomousDestinationFrequency = autonomous ? destFreq : 0;
        this.autonomousOriginControllerPos = (autonomous && controllerPos != null) ? controllerPos.immutable() : null;
        this.launchCountdownTicks = LAUNCH_COUNTDOWN_TOTAL_TICKS;

        BlockPos padCenter = this.getPadCenterPos();
        serverLevel.playSound(null, padCenter.above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.1F, 0.7F);
        this.setChanged();
        this.sync();
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LandingPadTerminalBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (be.formed && (be.padFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY || ((serverLevel.getGameTime() + pos.asLong()) % 40L) == 0L)) {
            be.ensurePadRegistered(serverLevel);
        }
        if (be.launchCountdownTicks <= 0) {
            return;
        }
        if (!be.isRocketDocked()) {
            be.launchCountdownTicks = 0;
            be.autonomousLaunchPending = false;
            be.setChanged();
            be.sync();
            return;
        }

        be.launchCountdownTicks--;
        if ((be.launchCountdownTicks % 4) == 0) {
            be.sync();
        }
        BlockPos padCenter = be.getPadCenterPos();
        double cx = padCenter.getX() + 0.5;
        double cy = padCenter.getY() + 1.0;
        double cz = padCenter.getZ() + 0.5;

        if (be.launchCountdownTicks > THRUST_BUILDUP_START_TICKS) {
            if ((be.launchCountdownTicks % 2) == 0) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, cx, cy, cz, 6, 1.5, 0.3, 1.5, 0.08);
            }
            if (be.launchCountdownTicks == THRUST_BUILDUP_START_TICKS) {
                serverLevel.playSound(null, padCenter.above(), GCSounds.ROCKET_IGNITE, SoundSource.BLOCKS, 1.8F, 0.85F);
            }
            return;
        }

        UUID exempt = be.launchCrewUuids.isEmpty() ? Util.NIL_UUID : be.launchCrewUuids.get(0);
        serverLevel.sendParticles(new EntityParticleOption(GCParticleTypes.LAUNCH_FLAME, exempt), cx, cy + 0.1, cz, 5, 0.7, 0.15, 0.7, 0.06);
        serverLevel.sendParticles(ParticleTypes.FLAME, cx, cy + 0.15, cz, 6, 0.6, 0.15, 0.6, 0.08);

        if (be.launchCountdownTicks <= 0) {
            be.executeLiftoff(serverLevel);
        }
    }

    private void executeLiftoff(ServerLevel serverLevel) {
        BlockPos padCenter = this.getPadCenterPos();
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(serverLevel);
        double twr = ModularFlightPhysics.computeLiftoffTwr(this.assemblyGraph, env);
        if (env.gravityG() > 0.001 && twr <= 0.1) {
            this.launchCountdownTicks = 0;
            this.autonomousLaunchPending = false;
            this.sync();
            return;
        }

        NonNullList<ItemStack> cargoSnapshot = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            cargoSnapshot.set(i, this.rocketCargo.getItem(i).copy());
        }

        ModularRocketFlightEntity launched = RocketStateConverter.convertToFlightEntity(
                serverLevel,
                padCenter,
                this.getPadFacing(),
                this.worldPosition,
                this.assemblyGraph,
                this.rocketEnergyGj,
                this.rocketOxygenDroplets,
                new ArrayList<>(this.dockedRocketParts),
                new ArrayList<>(this.launchCrewUuids),
                cargoSnapshot
        );
        if (launched == null) {
            this.launchCountdownTicks = 0;
            this.autonomousLaunchPending = false;
            this.sync();
            return;
        }

        if (this.autonomousLaunchPending) {
            launched.configureAutonomousRoute(
                    this.autonomousOriginFrequency,
                    this.autonomousDestinationFrequency,
                    serverLevel.dimension(),
                    this.worldPosition,
                    padCenter,
                    this.autonomousOriginControllerPos
            );
        }

        this.dockedRocketParts.clear();
        this.assemblyGraph = RocketAssemblyGraph.EMPTY;
        this.rocketDocked = false;
        this.rocketEnergyGj = 0L;
        this.rocketOxygenDroplets = 0L;
        this.rocketCargo.clearContent();
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.launchCrewUuids.clear();

        serverLevel.playSound(null, padCenter.above(), GCSounds.ROCKET_IGNITE, SoundSource.BLOCKS, 2.0F, 1.0F);
        this.setChanged();
        this.sync();
    }

    public void sync() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.padName.isEmpty()) {
            tag.putString(TAG_PAD_NAME, this.padName);
        }
        if (this.padFrequency > LaunchFrequencySavedData.UNSET_FREQUENCY) {
            tag.putInt(TAG_PAD_FREQUENCY, this.padFrequency);
        }
        tag.putString(TAG_PAD_SIZE, this.padSize.getSerializedName());
        tag.putBoolean(TAG_FORMED, this.formed);
        tag.putLong(TAG_PAD_CENTER_OFFSET, this.padCenterOffset.asLong());
        tag.putInt(TAG_DECK_WIDTH_X, this.getDeckWidthX());
        tag.putInt(TAG_DECK_DEPTH_Z, this.getDeckDepthZ());
        if (!this.linkedPadTiles.isEmpty()) {
            long[] arr = new long[this.linkedPadTiles.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.linkedPadTiles.get(i).asLong();
            }
            tag.putLongArray(TAG_LINKED_TILES, arr);
        }
        tag.putBoolean(TAG_ROCKET_DOCKED, this.rocketDocked);
        if (!this.dockedRocketParts.isEmpty()) {
            long[] arr = new long[this.dockedRocketParts.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.dockedRocketParts.get(i).asLong();
            }
            tag.putLongArray(TAG_DOCKED_PARTS, arr);
        }
        if (!this.assemblyGraph.isEmpty()) {
            RocketAssemblyGraph.CODEC.encodeStart(NbtOps.INSTANCE, this.assemblyGraph)
                    .result()
                    .ifPresent(encoded -> tag.put(TAG_ASSEMBLY_GRAPH, encoded));
        }
        tag.putLong(TAG_ROCKET_ENERGY, this.rocketEnergyGj);
        tag.putLong(TAG_ROCKET_OXYGEN, this.rocketOxygenDroplets);
        CompoundTag cargoTag = new CompoundTag();
        NonNullList<ItemStack> items = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, this.rocketCargo.getItem(i));
        }
        ContainerHelper.saveAllItems(cargoTag, items, registries);
        tag.put(TAG_ROCKET_CARGO, cargoTag);
        tag.putInt(TAG_LAUNCH_COUNTDOWN, this.launchCountdownTicks);
        if (this.autonomousLaunchPending) {
            tag.putBoolean(TAG_AUTONOMOUS_PENDING, true);
            tag.putInt(TAG_AUTONOMOUS_ORIGIN_FREQ, this.autonomousOriginFrequency);
            tag.putInt(TAG_AUTONOMOUS_DEST_FREQ, this.autonomousDestinationFrequency);
            if (this.autonomousOriginControllerPos != null) {
                tag.putLong(TAG_AUTONOMOUS_CTRL_POS, this.autonomousOriginControllerPos.asLong());
            }
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.padName = tag.contains(TAG_PAD_NAME, Tag.TAG_STRING) ? ModularPadHost.sanitizePadName(tag.getString(TAG_PAD_NAME)) : "";
        this.padFrequency = LaunchFrequencySavedData.clampFrequency(tag.getInt(TAG_PAD_FREQUENCY));
        this.padSize = PlatformSize.byName(tag.getString(TAG_PAD_SIZE), PlatformSize.SIZE_3X3);
        this.formed = tag.getBoolean(TAG_FORMED);
        if (tag.contains(TAG_PAD_CENTER_OFFSET, Tag.TAG_LONG)) {
            this.padCenterOffset = BlockPos.of(tag.getLong(TAG_PAD_CENTER_OFFSET));
        }
        this.deckWidthX = tag.contains(TAG_DECK_WIDTH_X, Tag.TAG_INT)
                ? Math.max(3, tag.getInt(TAG_DECK_WIDTH_X))
                : this.padSize.padDeckWidth();
        this.deckDepthZ = tag.contains(TAG_DECK_DEPTH_Z, Tag.TAG_INT)
                ? Math.max(3, tag.getInt(TAG_DECK_DEPTH_Z))
                : this.padSize.padDeckWidth();
        this.linkedPadTiles.clear();
        if (tag.contains(TAG_LINKED_TILES, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_LINKED_TILES)) {
                this.linkedPadTiles.add(BlockPos.of(packed));
            }
        }
        this.rocketDocked = tag.getBoolean(TAG_ROCKET_DOCKED);
        this.dockedRocketParts.clear();
        if (tag.contains(TAG_DOCKED_PARTS, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_DOCKED_PARTS)) {
                this.dockedRocketParts.add(BlockPos.of(packed));
            }
        }
        this.assemblyGraph = tag.contains(TAG_ASSEMBLY_GRAPH)
                ? RocketAssemblyGraph.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_ASSEMBLY_GRAPH)).result().orElse(RocketAssemblyGraph.EMPTY)
                : RocketAssemblyGraph.EMPTY;
        this.rocketEnergyGj = Math.max(0L, tag.getLong(TAG_ROCKET_ENERGY));
        this.rocketOxygenDroplets = Math.max(0L, tag.getLong(TAG_ROCKET_OXYGEN));
        this.rocketCargo.clearContent();
        if (tag.contains(TAG_ROCKET_CARGO, Tag.TAG_COMPOUND)) {
            NonNullList<ItemStack> items = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound(TAG_ROCKET_CARGO), items, registries);
            for (int i = 0; i < items.size(); i++) {
                this.rocketCargo.setItem(i, items.get(i));
            }
        }
        this.launchCountdownTicks = Math.max(0, tag.getInt(TAG_LAUNCH_COUNTDOWN));
        this.autonomousLaunchPending = tag.getBoolean(TAG_AUTONOMOUS_PENDING);
        this.autonomousOriginFrequency = tag.getInt(TAG_AUTONOMOUS_ORIGIN_FREQ);
        this.autonomousDestinationFrequency = tag.getInt(TAG_AUTONOMOUS_DEST_FREQ);
        this.autonomousOriginControllerPos = tag.contains(TAG_AUTONOMOUS_CTRL_POS, Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong(TAG_AUTONOMOUS_CTRL_POS))
                : null;
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable(GCBlocks.LANDING_PAD_TERMINAL.getDescriptionId());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, @NotNull Inventory playerInv, @NotNull Player player) {
        return new LandingPadTerminalMenu(syncId, playerInv, this);
    }

    private final class PadFuelTankStorage extends SnapshotParticipant<RocketAssemblyGraph> implements SingleSlotStorage<FluidVariant> {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!LandingPadTerminalBlockEntity.this.isRocketDocked()
                    || maxAmount <= 0L
                    || resource.isBlank()
                    || !PropellantType.isRocketPropellantFluid(resource.getFluid())) {
                return 0L;
            }
            long cap = LandingPadTerminalBlockEntity.this.assemblyGraph.totalFuelCapacityDroplets();
            long cur = LandingPadTerminalBlockEntity.this.assemblyGraph.totalCurrentFuelDroplets();
            long space = Math.max(0L, cap - cur);
            long inserted = Math.min(maxAmount, space);
            if (inserted <= 0L) {
                return 0L;
            }
            this.updateSnapshots(transaction);
            long remaining = inserted;
            RocketAssemblyGraph updated = LandingPadTerminalBlockEntity.this.assemblyGraph;
            for (RocketStageNode stage : updated.stages()) {
                if (remaining <= 0L || stage.decoupled()) {
                    continue;
                }
                long nextCoreFuel = stage.currentFuelDroplets();
                long coreSpace = Math.max(0L, stage.fuelCapacityDroplets() - nextCoreFuel);
                if (coreSpace > 0L) {
                    long add = Math.min(remaining, coreSpace);
                    nextCoreFuel += add;
                    remaining -= add;
                }
                List<RadialBoosterGroup> nextGroups = new ArrayList<>(stage.radialGroups().size());
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (remaining > 0L && !group.decoupled()) {
                        long bSpace = Math.max(0L, group.fuelCapacityDroplets() - group.currentFuelDroplets());
                        if (bSpace > 0L) {
                            long add = Math.min(remaining, bSpace);
                            nextGroups.add(group.withCurrentFuel(group.currentFuelDroplets() + add));
                            remaining -= add;
                            continue;
                        }
                    }
                    nextGroups.add(group);
                }
                updated = updated.withUpdatedStage(stage.withUpdatedFuelAndBoosters(nextCoreFuel, nextGroups));
            }
            LandingPadTerminalBlockEntity.this.assemblyGraph = updated;
            return inserted - remaining;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public boolean isResourceBlank() {
            return this.getAmount() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return FluidVariant.of(GCFluids.FUEL);
        }

        @Override
        public long getAmount() {
            return LandingPadTerminalBlockEntity.this.isRocketDocked()
                    ? LandingPadTerminalBlockEntity.this.assemblyGraph.totalCurrentFuelDroplets()
                    : 0L;
        }

        @Override
        public long getCapacity() {
            return LandingPadTerminalBlockEntity.this.isRocketDocked()
                    ? LandingPadTerminalBlockEntity.this.assemblyGraph.totalFuelCapacityDroplets()
                    : 0L;
        }

        @Override
        protected RocketAssemblyGraph createSnapshot() {
            return LandingPadTerminalBlockEntity.this.assemblyGraph;
        }

        @Override
        protected void readSnapshot(RocketAssemblyGraph snapshot) {
            LandingPadTerminalBlockEntity.this.assemblyGraph = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            LandingPadTerminalBlockEntity.this.setChanged();
            LandingPadTerminalBlockEntity.this.sync();
        }
    }
}
