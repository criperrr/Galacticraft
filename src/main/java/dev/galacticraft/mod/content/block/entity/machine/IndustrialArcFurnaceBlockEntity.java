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
import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.multiblock.MultiVoxelMaster;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.alloy.AlloyRegistry;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.ArcFurnaceControlPayload;
import dev.galacticraft.mod.network.s2c.SubZoneActionS2CPayload;
import dev.galacticraft.mod.screen.IndustrialArcFurnaceMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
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
 * Pilot Phase 1B Industrial Multiblock ({@code 3x2x2}): Industrial Arc Furnace.
 *
 * <p>Implements 4-stage mechanical assembly ({@code 80 ticks = 4s} Survival, {@code 0 ticks} Creative),
 * 2 purposeful server-safe 3D sub-zones (front crucible for direct metal loading/ingot extraction and
 * left control panel for GUI access), freely configurable per-port I/O routing through
 * {@link MultiVoxelMaster}, and semi-custom alloy smelting attaching {@link AlloyFormulation} components
 * ({@code 80/20|70/30|60/40} + {@code Annealed|Tempered}).
 */
public class IndustrialArcFurnaceBlockEntity extends MachineBlockEntity implements MultiVoxelMaster, SubZoneProvider {
    public static final int CHARGE_SLOT = 0;
    public static final int BASE_A_SLOT = 1;
    public static final int BASE_B_SLOT = 2;
    public static final int DOPANT_SLOT = 3;
    public static final int QUENCH_MEDIA_SLOT = 4;
    public static final int OUTPUT_SLOT = 5;

    public static final int ASSEMBLY_DURATION_TICKS = 80; // 4.0 seconds Survival (4 mechanical stages of 20 ticks)
    public static final long ENERGY_CAPACITY = 30_000L;
    public static final long ENERGY_PER_TICK = 120L;
    public static final long ENERGY_MAX_INSERT = 2_400L;
    public static final int AMBIENT_TEMP_K = 300;
    public static final int MAX_TEMP_K = 1850;
    public static final int PORT_COUNT = 3;
    public static final List<MultiblockPortMode> SUPPORTED_PORT_MODES = List.of(
            MultiblockPortMode.ENERGY_IN,
            MultiblockPortMode.ITEM_IN,
            MultiblockPortMode.ITEM_OUT,
            MultiblockPortMode.ITEM_BOTH,
            MultiblockPortMode.DISABLED
    );
    public static final int DEFAULT_PACKED_PORT_MODES = buildDefaultPackedPortModes();

    public static final String ZONE_CRUCIBLE = "crucible";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    private static int buildDefaultPackedPortModes() {
        int packed = 0;
        packed = MultiblockPortMode.packMode(packed, 1, MultiblockPortMode.ENERGY_IN);
        packed = MultiblockPortMode.packMode(packed, 2, MultiblockPortMode.ITEM_IN);
        packed = MultiblockPortMode.packMode(packed, 3, MultiblockPortMode.ITEM_OUT);
        return packed;
    }

    /**
     * Canonical {@code NORTH}-facing 3D sub-zones relative to master block {@code (1,0,0)} origin {@code (0,0,0)}.
     * Only genuinely practical physical interactions are retained: the open crucible (direct metal/dopant load
     * and finished ingot extraction) and the left control console (opens GUI). Every zone is {@code >= 4x4px}.
     */
    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_CRUCIBLE,
                    new AABB(-0.05, 0.25, 0.00, 1.05, 1.45, 0.85),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.arc_furnace.crucible",
                    "subzone.galacticraft.arc_furnace.crucible.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(-0.95, 0.05, 0.00, -0.15, 0.90, 0.65),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.arc_furnace.panel",
                    "subzone.galacticraft.arc_furnace.panel.hint"
            )
    );

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(10, 84)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(56, 41),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(80, 41),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(68, 61),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(163, 60),
                    ItemResourceSlot.builder(TransferType.OUTPUT)
                            .pos(127, 48)
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_MAX_INSERT, 0)
    );

    private final Map<BlockPos, BlockState> savedOriginalStates = new LinkedHashMap<>();
    private Direction formedFacing = Direction.NORTH;
    private int assemblyTicks = ASSEMBLY_DURATION_TICKS;
    private boolean leverEngaged = true;
    private AlloyFormulation.Ratio ratio = AlloyFormulation.Ratio.R70_30;
    private AlloyFormulation.Treatment treatment = AlloyFormulation.Treatment.ANNEALED;
    private int packedPortModes = DEFAULT_PACKED_PORT_MODES;
    private int temperatureK = AMBIENT_TEMP_K;
    private int progress = 0;
    private int maxProgress = 160;
    private boolean activeSmelting = false;
    private boolean disassembling = false;
    private int syncTicker = 0;
    private int lastDisplaySyncHash = Integer.MIN_VALUE;

    // Client-side interpolation & physical crucible/roller display fields (20Hz gameTime-gated, Iris-safe)
    private long lastClientAnimTick = Long.MIN_VALUE;
    private float prevElectrodeBlend = 0.0F;
    private float clientElectrodeBlend = 0.0F;
    private long clientEnergySnapshot = 0L;
    private boolean clientHasCharge = false;
    private String clientChargeSummary = "";
    private ItemStack clientBaseAStack = ItemStack.EMPTY;
    private ItemStack clientBaseBStack = ItemStack.EMPTY;
    private ItemStack clientDopantStack = ItemStack.EMPTY;
    private ItemStack clientOutputStack = ItemStack.EMPTY;
    private final IndustrialMenuOpenAnimator menuOpenAnimator = new IndustrialMenuOpenAnimator();

    public IndustrialArcFurnaceBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        super(GCBlockEntityTypes.INDUSTRIAL_ARC_FURNACE, pos, state, SPEC);
        // Master IOConfig faces remain ResourceType.NONE (never call IOFace#setOption in constructor).
        // All automation routes strictly through INDUSTRIAL_MULTIBLOCK_PROXY world I/O ports.
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            this.formedFacing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
    }

    /**
     * Links all 11 non-master proxy blocks, saves all 12 original block states for lossless disassembly,
     * and initializes the 4-stage mechanical assembly timer ({@code 0} ticks in Creative).
     */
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

    public boolean isAssembling() {
        return this.assemblyTicks < ASSEMBLY_DURATION_TICKS;
    }

    public int getAssemblyTicks() {
        return this.assemblyTicks;
    }

    /**
     * Returns mechanical assembly stage {@code 1..4} (or {@code 4} when fully assembled).
     */
    public int getAssemblyStage() {
        if (!this.isAssembling()) {
            return 4;
        }
        return Mth.clamp(1 + (this.assemblyTicks * 4) / ASSEMBLY_DURATION_TICKS, 1, 4);
    }

    public float getAssemblyProgress() {
        return Mth.clamp((float) this.assemblyTicks / (float) ASSEMBLY_DURATION_TICKS, 0.0F, 1.0F);
    }

    public boolean isLeverEngaged() {
        return this.leverEngaged;
    }

    public @NotNull AlloyFormulation.Ratio getRatio() {
        return this.ratio;
    }

    public @NotNull AlloyFormulation.Treatment getTreatment() {
        return this.treatment;
    }

    public int getPackedPortModes() {
        return this.packedPortModes;
    }

    public @NotNull MultiblockPortMode getPortMode(int portNumber) {
        IoPortRole fallback = switch (portNumber) {
            case 1 -> IoPortRole.ENERGY;
            case 2 -> IoPortRole.ITEM_INPUT;
            default -> IoPortRole.ITEM_OUTPUT;
        };
        return MultiblockPortMode.unpackMode(this.packedPortModes, portNumber, fallback);
    }

    public void setPortMode(int portNumber, @NotNull MultiblockPortMode mode) {
        if (portNumber < 1 || portNumber > PORT_COUNT) {
            return;
        }
        this.packedPortModes = MultiblockPortMode.packMode(this.packedPortModes, portNumber, mode);
        this.setChanged();
        this.syncToClients();
        this.notifyPortNeighbors(portNumber);
    }

    public void cyclePortMode(int portNumber, boolean reverse) {
        if (portNumber < 1 || portNumber > PORT_COUNT) {
            return;
        }
        MultiblockPortMode current = this.getPortMode(portNumber);
        MultiblockPortMode next = MultiblockPortMode.cycle(current, SUPPORTED_PORT_MODES, reverse);
        this.setPortMode(portNumber, next);
    }

    private void notifyAllPortNeighbors() {
        for (int portNumber = 1; portNumber <= PORT_COUNT; portNumber++) {
            this.notifyPortNeighbors(portNumber);
        }
    }

    private void notifyPortNeighbors(int portNumber) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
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

    public int getTemperatureK() {
        return this.temperatureK;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return Math.max(1, this.maxProgress);
    }

    public boolean isActiveSmelting() {
        return this.activeSmelting;
    }

    public boolean isClientHasCharge() {
        return this.clientHasCharge;
    }

    public @NotNull ItemStack getClientBaseAStack() {
        return this.clientBaseAStack;
    }

    public @NotNull ItemStack getClientBaseBStack() {
        return this.clientBaseBStack;
    }

    public @NotNull ItemStack getClientDopantStack() {
        return this.clientDopantStack;
    }

    public @NotNull ItemStack getClientOutputStack() {
        return this.clientOutputStack;
    }

    private int computeDisplayInventoryHash() {
        int h = 1;
        h = 31 * h + slotSyncHash(BASE_A_SLOT);
        h = 31 * h + slotSyncHash(BASE_B_SLOT);
        h = 31 * h + slotSyncHash(DOPANT_SLOT);
        h = 31 * h + slotSyncHash(OUTPUT_SLOT);
        return h;
    }

    private int slotSyncHash(int slotIdx) {
        ItemResourceSlot slot = this.itemStorage().slot(slotIdx);
        if (slot.isEmpty()) {
            return 0;
        }
        return System.identityHashCode(slot.getResource()) * 67 + (int) slot.getAmount();
    }

    public float getClientElectrodeBlend(float partialTick) {
        return Mth.lerp(partialTick, this.prevElectrodeBlend, this.clientElectrodeBlend);
    }

    public long getClientEnergySnapshot() {
        return this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount();
    }

    /**
     * Applies an incoming S2C mechanical sub-zone animation event on the client.
     */
    public void applyClientSubZoneEvent(@NotNull SubZoneActionS2CPayload payload) {
        switch (payload.actionCode()) {
            case SubZoneActionS2CPayload.ACTION_LEVER_TOGGLE -> this.leverEngaged = payload.value() != 0;
            case SubZoneActionS2CPayload.ACTION_DRAWER_CYCLE -> this.treatment = AlloyFormulation.Treatment.byIndex(payload.value());
            case SubZoneActionS2CPayload.ACTION_ASSEMBLY_STAGE -> {
                if (payload.value() >= 4) {
                    this.assemblyTicks = ASSEMBLY_DURATION_TICKS;
                }
            }
            default -> {
            }
        }
    }

    /**
     * Advances client interpolation strictly once per game tick (immune to high-FPS speedups
     * and Iris shadow-pass double-rendering).
     */
    public void stepClientAnimation(long gameTime) {
        this.menuOpenAnimator.stepClient(gameTime);
        if (gameTime == this.lastClientAnimTick) {
            return;
        }
        this.lastClientAnimTick = gameTime;
        this.prevElectrodeBlend = this.clientElectrodeBlend;
        float targetElectrode = this.activeSmelting ? 1.0F : 0.0F;
        this.clientElectrodeBlend = Mth.lerp(0.18F, this.clientElectrodeBlend, targetElectrode);
        if (this.isAssembling()) {
            this.assemblyTicks = Math.min(ASSEMBLY_DURATION_TICKS, this.assemblyTicks + 1);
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
                serverLevel.playSound(null, this.worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.50F, 0.85F);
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
                serverLevel.playSound(null, this.worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.50F, 0.78F);
            }
            serverLevel.blockEvent(this.worldPosition, this.getBlockState().getBlock(),
                    IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, count);
            this.syncToClients();
        }
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT) {
            this.menuOpenAnimator.setClientViewerCount(type);
            return true;
        }
        return super.triggerEvent(id, type);
    }

    // =========================================================================
    // MachineLib Tick Loop (4-Stage Mechanical Assembly + Pilot Alloy Smelting)
    // =========================================================================

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        if (this.isAssembling()) {
            int prevStage = this.getAssemblyStage();
            this.assemblyTicks++;
            int nextStage = this.getAssemblyStage();
            if (nextStage != prevStage) {
                SubZoneActionS2CPayload.broadcast(level, pos, "assembly", SubZoneActionS2CPayload.ACTION_ASSEMBLY_STAGE, nextStage);
                level.playSound(null, pos, nextStage == 4 ? SoundEvents.BEACON_ACTIVATE : SoundEvents.NETHERITE_BLOCK_PLACE,
                        SoundSource.BLOCKS, 0.7F, 0.9F + nextStage * 0.1F);
            }
            if (!this.isAssembling()) {
                if (state.hasProperty(IndustrialArcFurnaceBlock.ASSEMBLING) && state.getValue(IndustrialArcFurnaceBlock.ASSEMBLING)) {
                    level.setBlock(pos, state.setValue(IndustrialArcFurnaceBlock.ASSEMBLING, false), Block.UPDATE_ALL);
                }
                SubZoneActionS2CPayload.broadcast(level, pos, "assembly", SubZoneActionS2CPayload.ACTION_ASSEMBLY_STAGE, 4);
                this.setChanged();
                this.syncToClients();
                this.notifyAllPortNeighbors();
            } else if ((this.assemblyTicks % 5) == 0) {
                this.syncToClients();
            }
            return;
        }

        this.chargeFromSlot(CHARGE_SLOT);

        if ((level.getGameTime() % 10L) == 0L && this.menuOpenAnimator.pruneStaleViewers(level,
                menu -> menu instanceof IndustrialMenuOpenAnimator.BoundMenu bound && bound.isBoundTo(this.worldPosition))) {
            int remaining = this.menuOpenAnimator.getServerViewerCount();
            if (remaining == 0) {
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.50F, 0.78F);
            }
            level.blockEvent(pos, state.getBlock(),
                    IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, remaining);
            this.syncToClients();
        }

        if (!this.activeSmelting && this.temperatureK > AMBIENT_TEMP_K) {
            this.temperatureK = Math.max(AMBIENT_TEMP_K, this.temperatureK - 4);
        }
        int displayHash = this.computeDisplayInventoryHash();
        this.syncTicker++;
        if (displayHash != this.lastDisplaySyncHash || this.syncTicker >= 10) {
            this.lastDisplaySyncHash = displayHash;
            this.syncTicker = 0;
            this.syncToClients();
        }
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling()) {
            this.activeSmelting = false;
            return MachineStatuses.IDLE;
        }
        if (!this.leverEngaged) {
            this.activeSmelting = false;
            if (this.progress > 0) {
                this.progress = Math.max(0, this.progress - 2);
            }
            return MachineStatuses.IDLE;
        }

        AlloyRegistry.AlloyMatchResult match = this.resolveAlloyMatch();
        if (match == null) {
            this.activeSmelting = false;
            this.progress = 0;
            return MachineStatuses.IDLE;
        }

        ItemStack plannedOutput = match.buildOutputStack(this.ratio, this.treatment);
        if (!this.canInsertOutput(plannedOutput)) {
            this.activeSmelting = false;
            return MachineStatuses.OUTPUT_FULL;
        }

        boolean hasQuenchMedia = this.hasActiveQuenchMedia();
        long energyCost = hasQuenchMedia
                ? Math.max(1L, Math.round(ENERGY_PER_TICK * AlloyRegistry.QUENCH_ENERGY_MULTIPLIER))
                : ENERGY_PER_TICK;

        if (!this.energyStorage().canExtract(energyCost)) {
            this.activeSmelting = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        this.energyStorage().extract(energyCost);
        this.activeSmelting = true;
        this.temperatureK = Math.min(MAX_TEMP_K, this.temperatureK + 18);

        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        int baseDuration = computeDurationTicks(difficulty);
        this.maxProgress = hasQuenchMedia
                ? Math.max(20, Math.round(baseDuration * AlloyRegistry.QUENCH_TIME_MULTIPLIER))
                : baseDuration;
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            this.completeSmelt(level, pos, match, plannedOutput, hasQuenchMedia);
        }
        return GCMachineStatuses.SMELTING;
    }

    private boolean hasActiveQuenchMedia() {
        ItemResourceSlot quenchSlot = this.itemStorage().slot(QUENCH_MEDIA_SLOT);
        return !quenchSlot.isEmpty() && AlloyRegistry.isValidQuenchMedia(quenchSlot.getResource());
    }

    private void completeSmelt(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull AlloyRegistry.AlloyMatchResult match,
            @NotNull ItemStack output,
            boolean consumedQuenchMedia
    ) {
        ItemResourceSlot slotA = this.itemStorage().slot(BASE_A_SLOT);
        ItemResourceSlot slotB = this.itemStorage().slot(BASE_B_SLOT);
        ItemResourceSlot slotDopant = this.itemStorage().slot(DOPANT_SLOT);
        ItemResourceSlot slotOut = this.itemStorage().slot(OUTPUT_SLOT);

        if (match.consumeFromA() > 0) {
            slotA.extract(match.consumeFromA());
        }
        if (match.consumeFromB() > 0) {
            slotB.extract(match.consumeFromB());
        }
        if (match.consumeFromDopant() > 0) {
            slotDopant.extract(match.consumeFromDopant());
        }
        if (consumedQuenchMedia) {
            ItemResourceSlot quenchSlot = this.itemStorage().slot(QUENCH_MEDIA_SLOT);
            if (!quenchSlot.isEmpty()) {
                Item mediaItem = quenchSlot.getResource();
                if (AlloyRegistry.returnsEmptyBucketOnQuench(mediaItem)) {
                    if (quenchSlot.getAmount() == 1L) {
                        quenchSlot.extract(1);
                        quenchSlot.insert(Items.BUCKET, 1);
                    }
                } else if (mediaItem != GCItems.NITROGEN_TANK) {
                    quenchSlot.extract(1);
                }
            }
        }

        try (Transaction tx = Transaction.openOuter()) {
            slotOut.insert(output.getItem(), output.getComponentsPatch(), output.getCount(), tx);
            tx.commit();
        }

        if (this.treatment != AlloyFormulation.Treatment.NONE || consumedQuenchMedia) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.55F, 1.35F);
            SubZoneActionS2CPayload.broadcast(level, pos, ZONE_CRUCIBLE, SubZoneActionS2CPayload.ACTION_QUENCH_COMPLETE, this.treatment.index());
        } else {
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.35F, 1.5F);
        }
        this.lastDisplaySyncHash = this.computeDisplayInventoryHash();
        this.setChanged();
        this.syncToClients();
    }

    private boolean canInsertOutput(@NotNull ItemStack planned) {
        ItemResourceSlot out = this.itemStorage().slot(OUTPUT_SLOT);
        return out.canInsert(planned.getItem(), planned.getComponentsPatch(), planned.getCount());
    }

    public static int computeDurationTicks(@NotNull GCModDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 80;     // 4.0s
            case NORMAL -> 160;  // 8.0s
            case HARDCORE -> 320; // 16.0s
        };
    }

    // =========================================================================
    // Data-Driven Alloy Formulation Resolver (Backed by AlloyRegistry)
    // =========================================================================

    public static boolean isCompatibleBaseMetal(@NotNull Item item) {
        return AlloyRegistry.isCompatibleBaseForMachine(item, AlloyRegistry.MachineTier.ARC_FURNACE);
    }

    public static boolean isCompatibleDopant(@NotNull Item item) {
        return AlloyRegistry.isCompatibleDopant(item);
    }

    /**
     * Resolves whether the loaded crucible slots satisfy the active {@link AlloyFormulation.Ratio}
     * stoichiometry via {@link AlloyRegistry} ({@code 1:1} non-metallic yield vs. metallic mass conservation)
     * for {@link AlloyRegistry.MachineTier#ARC_FURNACE}.
     */
    public @Nullable AlloyRegistry.AlloyMatchResult resolveAlloyMatch() {
        ItemResourceSlot slotA = this.itemStorage().slot(BASE_A_SLOT);
        ItemResourceSlot slotB = this.itemStorage().slot(BASE_B_SLOT);
        ItemResourceSlot slotDopant = this.itemStorage().slot(DOPANT_SLOT);
        return AlloyRegistry.matchAlloy(
                slotA.isEmpty() ? null : slotA.getResource(),
                slotA.isEmpty() ? 0 : (int) slotA.getAmount(),
                slotB.isEmpty() ? null : slotB.getResource(),
                slotB.isEmpty() ? 0 : (int) slotB.getAmount(),
                slotDopant.isEmpty() ? null : slotDopant.getResource(),
                slotDopant.isEmpty() ? 0 : (int) slotDopant.getAmount(),
                this.ratio,
                this.treatment,
                AlloyRegistry.MachineTier.ARC_FURNACE
        );
    }

    public boolean needsVacuumInfuserForCurrentCharge() {
        ItemResourceSlot slotA = this.itemStorage().slot(BASE_A_SLOT);
        ItemResourceSlot slotB = this.itemStorage().slot(BASE_B_SLOT);
        ItemResourceSlot slotDopant = this.itemStorage().slot(DOPANT_SLOT);
        return AlloyRegistry.needsVacuumInfuser(
                slotA.isEmpty() ? null : slotA.getResource(),
                slotA.isEmpty() ? 0 : (int) slotA.getAmount(),
                slotB.isEmpty() ? null : slotB.getResource(),
                slotB.isEmpty() ? 0 : (int) slotB.getAmount(),
                slotDopant.isEmpty() ? null : slotDopant.getResource(),
                slotDopant.isEmpty() ? 0 : (int) slotDopant.getAmount(),
                this.ratio,
                this.treatment
        );
    }

    // =========================================================================
    // C2S Control Actions & 3D Sub-Zone Interaction
    // =========================================================================

    public void handleControlAction(int action, int param, @NotNull ServerPlayer player) {
        this.applyControlAction(action, param, player.serverLevel());
    }

    public void applyControlAction(int action, int param, @NotNull ServerLevel serverLevel) {
        if (this.isAssembling()) {
            return;
        }
        switch (action) {
            case ArcFurnaceControlPayload.ACTION_CYCLE_RATIO -> {
                this.ratio = this.ratio.next();
                serverLevel.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, 1.1F);
            }
            case ArcFurnaceControlPayload.ACTION_CYCLE_TREATMENT -> {
                this.treatment = this.treatment.nextArcFurnaceMode();
                serverLevel.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, 1.2F);
                SubZoneActionS2CPayload.broadcast(serverLevel, this.worldPosition, ZONE_CONTROL_PANEL,
                        SubZoneActionS2CPayload.ACTION_DRAWER_CYCLE, this.treatment.index());
            }
            case ArcFurnaceControlPayload.ACTION_TOGGLE_ARC -> {
                this.leverEngaged = !this.leverEngaged;
                serverLevel.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.7F, this.leverEngaged ? 0.75F : 0.55F);
                SubZoneActionS2CPayload.broadcast(serverLevel, this.worldPosition, ZONE_CONTROL_PANEL,
                        SubZoneActionS2CPayload.ACTION_LEVER_TOGGLE, this.leverEngaged ? 1 : 0);
            }
            case ArcFurnaceControlPayload.ACTION_CYCLE_IO_PORT -> {
                boolean reverse = param < 0;
                int portNumber = Math.abs(param);
                if (portNumber >= 1 && portNumber <= PORT_COUNT) {
                    this.cyclePortMode(portNumber, reverse);
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, reverse ? 0.9F : 1.15F);
                    return;
                }
            }
            default -> {
                return;
            }
        }
        this.setChanged();
        this.syncToClients();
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
    public @NotNull List<SubZoneDefinition> getSubZones() {
        return SUB_ZONES;
    }

    @Override
    public @NotNull InteractionResult interactSubZone(
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull SubZoneDefinition zone,
            @NotNull BlockHitResult hit
    ) {
        if (this.isAssembling()) {
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        ItemStack held = player.getItemInHand(hand);

        if (ZONE_CONTROL_PANEL.equals(zone.id())) {
            if (!player.level().isClientSide) {
                this.openMachineMenu(player);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }

        if (ZONE_CRUCIBLE.equals(zone.id())) {
            if (!held.isEmpty()) {
                int targetSlot = chooseCrucibleTargetSlot(held);
                if (targetSlot >= 0) {
                    if (!player.level().isClientSide) {
                        ItemResourceSlot slot = this.itemStorage().slot(targetSlot);
                        try (Transaction tx = Transaction.openOuter()) {
                            long inserted = slot.insert(held.getItem(), held.getComponentsPatch(), 1L, tx);
                            if (inserted > 0) {
                                tx.commit();
                                if (!player.isCreative()) {
                                    held.shrink(1);
                                }
                                ServerLevel sl = (ServerLevel) player.level();
                                sl.playSound(null, this.worldPosition, SoundEvents.IRON_GOLEM_STEP, SoundSource.BLOCKS, 0.55F, 1.35F);
                                SubZoneActionS2CPayload.broadcast(sl, this.worldPosition, ZONE_CRUCIBLE,
                                        SubZoneActionS2CPayload.ACTION_CRADLE_INSERT, targetSlot);
                                this.setChanged();
                                this.syncToClients();
                            }
                        }
                    }
                    return InteractionResult.sidedSuccess(player.level().isClientSide);
                }
            }
            // Empty hand on crucible: extract output first, otherwise open GUI
            if (held.isEmpty()) {
                if (!player.level().isClientSide) {
                    ItemResourceSlot outSlot = this.itemStorage().slot(OUTPUT_SLOT);
                    if (!outSlot.isEmpty()) {
                        ItemStack extracted = this.itemStorage().getItem(OUTPUT_SLOT).copy();
                        outSlot.extract(outSlot.getAmount());
                        if (!player.getInventory().add(extracted)) {
                            player.drop(extracted, false);
                        }
                        ServerLevel sl = (ServerLevel) player.level();
                        sl.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.65F, 1.1F);
                        SubZoneActionS2CPayload.broadcast(sl, this.worldPosition, ZONE_CRUCIBLE,
                                SubZoneActionS2CPayload.ACTION_CRADLE_EXTRACT, OUTPUT_SLOT);
                        this.setChanged();
                        this.syncToClients();
                        return InteractionResult.SUCCESS;
                    }
                    this.openMachineMenu(player);
                }
                return InteractionResult.sidedSuccess(player.level().isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    private int chooseCrucibleTargetSlot(@NotNull ItemStack stack) {
        Item item = stack.getItem();
        DataComponentPatch patch = stack.getComponentsPatch();
        if (isCompatibleBaseMetal(item)) {
            if (this.itemStorage().slot(BASE_A_SLOT).canInsert(item, patch, 1L)) {
                return BASE_A_SLOT;
            }
            if (this.itemStorage().slot(BASE_B_SLOT).canInsert(item, patch, 1L)) {
                return BASE_B_SLOT;
            }
        }
        if (isCompatibleDopant(item) && this.itemStorage().slot(DOPANT_SLOT).canInsert(item, patch, 1L)) {
            return DOPANT_SLOT;
        }
        return -1;
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition aimedZone) {
        int pct = this.isAssembling()
                ? Math.round(this.getAssemblyProgress() * 100.0F)
                : Math.round(100.0F * this.progress / Math.max(1, this.maxProgress));
        long storedEnergy = this.level != null && this.level.isClientSide
                ? this.clientEnergySnapshot
                : this.energyStorage().getAmount();
        String summary = !this.clientChargeSummary.isEmpty()
                ? this.clientChargeSummary
                : (this.isAssembling() ? ("Stage " + this.getAssemblyStage() + "/4") : (this.leverEngaged ? "ARC READY" : "ARC STANDBY"));
        String mode = "Mix " + this.ratio.displayLabel() + " (" + this.ratio.costLabel() + ") | " + this.treatment.getSerializedName().toUpperCase();
        return new VisorTelemetry(
                "block.galacticraft.industrial_arc_furnace",
                this.activeSmelting,
                this.isAssembling(),
                pct,
                storedEnergy,
                ENERGY_CAPACITY,
                this.temperatureK,
                summary,
                mode,
                aimedZone != null ? aimedZone.labelKey() : null,
                aimedZone != null ? aimedZone.actionHintKey() : null
        );
    }

    // =========================================================================
    // MultiVoxelMaster: Proxy Delegation, Strict I/O Port Routing & Safe Break
    // =========================================================================

    @Override
    public @NotNull BlockPos getMasterPos() {
        return this.worldPosition;
    }

    @Override
    public boolean isPartOfStructure(@NotNull BlockPos pos) {
        return this.savedOriginalStates.containsKey(pos) || this.worldPosition.equals(pos);
    }

    @Override
    public void onProxyBroken(@NotNull Level level, @NotNull BlockPos proxyPos, @Nullable Player player, boolean dropItems) {
        if (!level.isClientSide) {
            boolean drop = dropItems && (player == null || !player.isCreative());
            this.disassemble(proxyPos, drop);
        }
    }

    @Override
    public @NotNull InteractionResult onProxyUse(@NotNull Level level, @NotNull BlockPos proxyPos, @NotNull Player player, @NotNull BlockHitResult hit) {
        SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, this.worldPosition, this.formedFacing, hit, SUB_ZONES);
        if (zone != null) {
            InteractionResult res = this.interactSubZone(player, InteractionHand.MAIN_HAND, zone, hit);
            if (res.consumesAction()) {
                return res;
            }
        }
        if (!level.isClientSide && !this.isAssembling()) {
            this.openMachineMenu(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @NotNull ItemInteractionResult onProxyUseItemOn(
            @NotNull ItemStack stack,
            @NotNull Level level,
            @NotNull BlockPos proxyPos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull BlockHitResult hit
    ) {
        SubZoneDefinition zone = SubZoneMatcher.matchPlayer(player, this.worldPosition, this.formedFacing, hit, SUB_ZONES);
        if (zone != null) {
            InteractionResult res = this.interactSubZone(player, hand, zone, hit);
            if (res.consumesAction()) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        if (!level.isClientSide && !this.isAssembling()) {
            this.openMachineMenu(player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @NotNull ItemStack getProxyCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos proxyPos) {
        BlockState original = this.savedOriginalStates.get(proxyPos);
        return original != null ? new ItemStack(original.getBlock()) : new ItemStack(GCBlocks.METALLURGY_CORE);
    }

    @Override
    public @Nullable Storage<ItemVariant> getProxyItemStorage(@NotNull BlockPos proxyPos, @Nullable Direction side) {
        if (this.isAssembling()) {
            return null;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        if (bp == null) {
            return null;
        }
        IndustrialMultiblockBlueprint.IoPortSpec port = bp.findPortAt(this.worldPosition, this.formedFacing, proxyPos);
        if (port == null) {
            return null;
        }
        return switch (this.getPortMode(port.portNumber())) {
            case ITEM_IN -> this.itemStorage().getExposedStorage(ResourceFlow.INPUT);
            case ITEM_OUT -> this.itemStorage().getExposedStorage(ResourceFlow.OUTPUT);
            case ITEM_BOTH -> this.itemStorage().getExposedStorage(ResourceFlow.BOTH);
            default -> null;
        };
    }

    @Override
    public @Nullable Storage<FluidVariant> getProxyFluidStorage(@NotNull BlockPos proxyPos, @Nullable Direction side) {
        return null;
    }

    @Override
    public @Nullable EnergyStorage getProxyEnergyStorage(@NotNull BlockPos proxyPos, @Nullable Direction side) {
        if (this.isAssembling()) {
            return null;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        if (bp == null) {
            return null;
        }
        IndustrialMultiblockBlueprint.IoPortSpec port = bp.findPortAt(this.worldPosition, this.formedFacing, proxyPos);
        if (port == null) {
            return null;
        }
        return this.getPortMode(port.portNumber()) == MultiblockPortMode.ENERGY_IN
                ? this.energyStorage().getExposedStorage(ResourceFlow.INPUT)
                : null;
    }

    @Override
    public @Nullable VoxelShape getProxyShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos proxyPos) {
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
        return bp != null ? bp.resolveShape(this.worldPosition, this.formedFacing, proxyPos) : null;
    }

    /**
     * Safely unlinks all proxy cells, drops 100% of machine inventory, restores all OTHER 11 saved
     * structural blocks, and drops the mined block's original item (avoiding voiding or duplication).
     */
    public void disassemble(@NotNull BlockPos brokenPos, boolean dropBrokenBlock) {
        if (this.disassembling || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        this.disassembling = true;
        try {
            // 1. Unlink all proxies first so restoring blocks cannot re-trigger onProxyBroken
            List<BlockPos> proxyPositions = new ArrayList<>();
            for (BlockPos wp : this.savedOriginalStates.keySet()) {
                if (!wp.equals(this.worldPosition)) {
                    proxyPositions.add(wp.immutable());
                }
            }
            MultiblockLinkManager.unlinkAll(serverLevel, proxyPositions);

            // 2. Drop 100% of internal inventory items intact
            for (int i = 0; i < this.itemStorage().size(); i++) {
                ItemResourceSlot slot = this.itemStorage().slot(i);
                if (!slot.isEmpty()) {
                    ItemStack stack = this.itemStorage().getItem(i).copy();
                    slot.extract(slot.getAmount());
                    Containers.dropItemStack(serverLevel, this.worldPosition.getX() + 0.5,
                            this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5, stack);
                }
            }

            // 3. Drop the mined block's original structural item (since formed master + proxy have noLootTable())
            if (dropBrokenBlock) {
                BlockState brokenOriginal = this.savedOriginalStates.get(brokenPos);
                Block dropBlock = brokenOriginal != null ? brokenOriginal.getBlock() : GCBlocks.METALLURGY_CORE;
                Containers.dropItemStack(serverLevel, brokenPos.getX() + 0.5,
                        brokenPos.getY() + 0.5, brokenPos.getZ() + 0.5, new ItemStack(dropBlock));
            }

            // 4. Restore ONLY the other 11 cells back to their exact original structural BlockStates
            for (Map.Entry<BlockPos, BlockState> entry : this.savedOriginalStates.entrySet()) {
                BlockPos targetPos = entry.getKey();
                if (targetPos.equals(brokenPos)) {
                    continue;
                }
                if (serverLevel.isLoaded(targetPos)) {
                    serverLevel.setBlock(targetPos, entry.getValue(), Block.UPDATE_ALL);
                }
            }
            this.savedOriginalStates.clear();
        } finally {
            this.disassembling = false;
        }
    }

    // =========================================================================
    // Menu & Persistence / Client Sync
    // =========================================================================

    /**
     * Opens the MachineLib menu through an {@link ExtendedScreenHandlerFactory} that invokes
     * {@code menu.registerData(menu.getData())} on the server (matching {@code BaseBlock.useWithoutItem}),
     * ensuring live synchronization of energy, status, progress, temperature, controls, and I/O ports.
     */
    public void openMachineMenu(@NotNull Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || this.isAssembling()) {
            return;
        }
        this.getSecurity().tryUpdate(serverPlayer.getUUID());
        if (!this.getSecurity().hasAccess(serverPlayer)) {
            return;
        }
        serverPlayer.openMenu(new ExtendedScreenHandlerFactory<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer openingPlayer) {
                return IndustrialArcFurnaceBlockEntity.this.getScreenOpeningData(openingPlayer);
            }

            @Override
            public Component getDisplayName() {
                return IndustrialArcFurnaceBlockEntity.this.getDisplayName();
            }

            @Override
            public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory inv, Player openingPlayer) {
                MachineMenu<? extends MachineBlockEntity> menu = IndustrialArcFurnaceBlockEntity.this.createMenu(syncId, inv, openingPlayer);
                if (menu != null) {
                    menu.registerData(menu.getData());
                }
                return menu;
            }
        });
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return new IndustrialArcFurnaceMenu(syncId, serverPlayer, this);
        }
        return null;
    }

    private void syncToClients() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putString("Facing", this.formedFacing.getName());
        tag.putInt("AssemblyTicks", this.assemblyTicks);
        tag.putBoolean("Lever", this.leverEngaged);
        tag.putInt("Ratio", this.ratio.index());
        tag.putInt("Treatment", this.treatment.index());
        tag.putInt("PortModes", this.packedPortModes);
        tag.putInt("TempK", this.temperatureK);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
        tag.putBoolean("ActiveSmelt", this.activeSmelting);
        tag.putLong("EnergySnap", this.energyStorage().getAmount());
        tag.putInt("Viewers", this.menuOpenAnimator.getServerViewerCount());
        boolean hasCharge = !this.itemStorage().slot(BASE_A_SLOT).isEmpty() || !this.itemStorage().slot(OUTPUT_SLOT).isEmpty();
        tag.putBoolean("HasCharge", hasCharge);
        String summary = "";
        if (!this.itemStorage().slot(BASE_A_SLOT).isEmpty()) {
            summary = this.itemStorage().getItem(BASE_A_SLOT).getHoverName().getString();
        } else if (!this.itemStorage().slot(OUTPUT_SLOT).isEmpty()) {
            summary = this.itemStorage().getItem(OUTPUT_SLOT).getHoverName().getString();
        }
        tag.putString("ChargeSummary", summary);
        writeDisplaySlot(tag, "DispA", BASE_A_SLOT, registries);
        writeDisplaySlot(tag, "DispB", BASE_B_SLOT, registries);
        writeDisplaySlot(tag, "DispD", DOPANT_SLOT, registries);
        writeDisplaySlot(tag, "DispOut", OUTPUT_SLOT, registries);
        return tag;
    }

    private void writeDisplaySlot(@NotNull CompoundTag tag, @NotNull String key, int slotIdx, HolderLookup.@NotNull Provider registries) {
        if (!this.itemStorage().slot(slotIdx).isEmpty()) {
            ItemStack stack = this.itemStorage().getItem(slotIdx);
            if (!stack.isEmpty()) {
                tag.put(key, stack.saveOptional(registries));
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putString("Facing", this.formedFacing.getName());
        tag.putInt("AssemblyTicks", this.assemblyTicks);
        tag.putBoolean("Lever", this.leverEngaged);
        tag.putInt("Ratio", this.ratio.index());
        tag.putInt("Treatment", this.treatment.index());
        tag.putInt("PortModes", this.packedPortModes);
        tag.putInt("TempK", this.temperatureK);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
        tag.putBoolean("ActiveSmelt", this.activeSmelting);

        ListTag savedList = new ListTag();
        for (Map.Entry<BlockPos, BlockState> entry : this.savedOriginalStates.entrySet()) {
            CompoundTag cellTag = new CompoundTag();
            cellTag.putLong("Pos", entry.getKey().asLong());
            cellTag.put("State", NbtUtils.writeBlockState(entry.getValue()));
            savedList.add(cellTag);
        }
        tag.put("OriginalStates", savedList);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.loadAdditional(tag, lookup);
        if (tag.contains("Facing")) {
            Direction parsed = Direction.byName(tag.getString("Facing"));
            if (parsed != null && parsed.getAxis().isHorizontal()) {
                this.formedFacing = parsed;
            }
        }
        this.assemblyTicks = tag.contains("AssemblyTicks") ? tag.getInt("AssemblyTicks") : ASSEMBLY_DURATION_TICKS;
        this.leverEngaged = !tag.contains("Lever") || tag.getBoolean("Lever");
        this.ratio = AlloyFormulation.Ratio.byIndex(tag.getInt("Ratio"));
        this.treatment = AlloyFormulation.Treatment.byIndex(tag.getInt("Treatment"));
        if (tag.contains("PortModes")) {
            this.packedPortModes = tag.getInt("PortModes");
        } else if (tag.contains("PortMask")) {
            int legacyMask = tag.getInt("PortMask");
            int migrated = DEFAULT_PACKED_PORT_MODES;
            for (int p = 1; p <= PORT_COUNT; p++) {
                if ((legacyMask & (1 << (p - 1))) == 0) {
                    migrated = MultiblockPortMode.packMode(migrated, p, MultiblockPortMode.DISABLED);
                }
            }
            this.packedPortModes = migrated;
        } else {
            this.packedPortModes = DEFAULT_PACKED_PORT_MODES;
        }
        this.temperatureK = tag.contains("TempK") ? tag.getInt("TempK") : AMBIENT_TEMP_K;
        this.progress = tag.getInt("Prog");
        this.maxProgress = Math.max(1, tag.contains("MaxProg") ? tag.getInt("MaxProg") : 160);
        this.activeSmelting = tag.getBoolean("ActiveSmelt");
        if (tag.contains("EnergySnap")) {
            this.clientEnergySnapshot = tag.getLong("EnergySnap");
        }
        if (tag.contains("Viewers", Tag.TAG_INT)) {
            this.menuOpenAnimator.setClientViewerCount(tag.getInt("Viewers"));
        }
        this.clientHasCharge = tag.getBoolean("HasCharge");
        this.clientChargeSummary = tag.getString("ChargeSummary");
        this.clientBaseAStack = tag.contains("DispA", Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(lookup, tag.getCompound("DispA"))
                : ItemStack.EMPTY;
        this.clientBaseBStack = tag.contains("DispB", Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(lookup, tag.getCompound("DispB"))
                : ItemStack.EMPTY;
        this.clientDopantStack = tag.contains("DispD", Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(lookup, tag.getCompound("DispD"))
                : ItemStack.EMPTY;
        this.clientOutputStack = tag.contains("DispOut", Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(lookup, tag.getCompound("DispOut"))
                : ItemStack.EMPTY;

        if (tag.contains("OriginalStates", Tag.TAG_LIST)) {
            this.savedOriginalStates.clear();
            ListTag savedList = tag.getList("OriginalStates", Tag.TAG_COMPOUND);
            var blockLookup = lookup.lookupOrThrow(Registries.BLOCK);
            for (int i = 0; i < savedList.size(); i++) {
                CompoundTag cellTag = savedList.getCompound(i);
                BlockPos p = BlockPos.of(cellTag.getLong("Pos"));
                BlockState s = NbtUtils.readBlockState(blockLookup, cellTag.getCompound("State"));
                this.savedOriginalStates.put(p, s);
            }
        }
    }
}
