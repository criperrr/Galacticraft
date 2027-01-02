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
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.machine.configuration.IOFace;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineFluidStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.machinelib.api.util.FluidSource;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialControlHost;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.recipe.ElectrolyticRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.screen.ElectrolyticSeparatorMenu;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Compact {@code 2x1x1} PEM Electrolytic Separator: splits Water or planetary Dense Ice into
 * stoichiometric Hydrogen (2x) and Oxygen (1x) in either Cryogenic Liquid ({@code LH2}/{@code LOX})
 * or Gas ({@code H2}/{@code O2}) phase, while concentrating heavy-water Deuterium ({@code D2}) from Dense Ice.
 */
public class ElectrolyticSeparatorBlockEntity extends MachineBlockEntity
        implements SubZoneProvider, IndustrialControlHost {
    public static final int CHARGE_SLOT = 0;
    public static final int WATER_BUCKET_SLOT = 1;
    public static final int SOLID_ICE_SLOT = 2;
    public static final int LH2_CANISTER_SLOT = 3;
    public static final int LOX_CANISTER_SLOT = 4;
    public static final int DEUTERIUM_CANISTER_SLOT = 5;

    public static final int WATER_INPUT_TANK = 0;
    public static final int HYDROGEN_OUTPUT_TANK = 1;
    public static final int OXYGEN_OUTPUT_TANK = 2;
    public static final int DEUTERIUM_OUTPUT_TANK = 3;

    public static final int OUTPUT_PHASE_LIQUID = 0;
    public static final int OUTPUT_PHASE_GAS = 1;

    public static final long ENERGY_CAPACITY = 60_000L;
    public static final long ENERGY_CONSUMPTION = 120L;
    public static final long TANK_CAPACITY = FluidUtil.bucketsToDroplets(16);

    public static final int OPERATING_AMPS = 240;
    public static final int OPERATING_VOLTAGE_MV = 2050;

    public static final String ZONE_CELLS = "electrolytic_cells";
    public static final String ZONE_CURRENT_SWITCH = "current_switch";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_CURRENT_SWITCH,
                    new AABB(1.26, 0.52, 0.00, 1.64, 0.94, 0.42),
                    SubZoneDefinition.Role.LEVER,
                    "subzone.galacticraft.electrolytic_separator.switch",
                    "subzone.galacticraft.electrolytic_separator.switch.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(1.26, 0.16, 0.00, 1.64, 0.52, 0.42),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.electrolytic_separator.panel",
                    "subzone.galacticraft.electrolytic_separator.panel.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CELLS,
                    new AABB(0.06, 0.16, 0.10, 1.94, 0.96, 0.90),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.electrolytic_separator.cells",
                    "subzone.galacticraft.electrolytic_separator.cells.hint"
            )
    );

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 76)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(30, 76)
                            .capacity(1)
                            .filter(ResourceFilters.canExtractFluid(Fluids.WATER))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(54, 107)
                            .filter((item, components) -> item == GCBlocks.DENSE_ICE.asItem()
                                    || item == Items.BLUE_ICE
                                    || item == Items.PACKED_ICE
                                    || item == Items.ICE),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(160, 76)
                            .capacity(1)
                            .filter((item, components) -> ResourceFilters.canInsertFluid(GCFluids.LIQUID_HYDROGEN).test(item, components)
                                    || ResourceFilters.canInsertFluid(Gases.HYDROGEN).test(item, components))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(188, 76)
                            .capacity(1)
                            .filter((item, components) -> ResourceFilters.canInsertFluid(GCFluids.LIQUID_OXYGEN).test(item, components)
                                    || ResourceFilters.canInsertFluid(Gases.OXYGEN).test(item, components))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(216, 76)
                            .capacity(1)
                            .filter(ResourceFilters.canInsertFluid(Gases.DEUTERIUM))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET))
            ),
            MachineEnergyStorage.spec(
                    ENERGY_CAPACITY,
                    ENERGY_CONSUMPTION * 4,
                    0
            ),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(30, 22)
                            .height(48)
                            .capacity(TANK_CAPACITY)
                            .filter(ResourceFilters.ofResource(Fluids.WATER)),
                    FluidResourceSlot.builder(TransferType.OUTPUT)
                            .pos(160, 22)
                            .height(48)
                            .capacity(TANK_CAPACITY)
                            .filter((fluid, components) -> fluid == GCFluids.LIQUID_HYDROGEN || fluid == Gases.HYDROGEN),
                    FluidResourceSlot.builder(TransferType.OUTPUT)
                            .pos(188, 22)
                            .height(48)
                            .capacity(TANK_CAPACITY)
                            .filter((fluid, components) -> fluid == GCFluids.LIQUID_OXYGEN || fluid == Gases.OXYGEN),
                    FluidResourceSlot.builder(TransferType.OUTPUT)
                            .pos(216, 22)
                            .height(48)
                            .capacity(TANK_CAPACITY)
                            .filter(ResourceFilters.ofResource(Gases.DEUTERIUM))
            )
    );

    private static final long RECIPE_CACHE_TTL_TICKS = 200L;

    private final FluidSource fluidSource = new FluidSource(this);
    private final RecipeManager.CachedCheck<ElectrolyticRecipe.Input, ElectrolyticRecipe> quickCheck =
            RecipeManager.createCheck(GCRecipes.ELECTROLYTIC_TYPE);
    private final IndustrialMenuOpenAnimator menuOpenAnimator = new IndustrialMenuOpenAnimator();

    private @Nullable Item cachedIceItem;
    private @Nullable Fluid cachedFluid;
    private long cachedFailedFluidAmt = -1L;
    private @Nullable ElectrolyticRecipe cachedRecipe;
    private long cachedRecipeTick = Long.MIN_VALUE;

    private boolean currentEnabled = true;
    private int outputPhase = OUTPUT_PHASE_LIQUID;
    private int progress = 0;
    private int maxProgress = 20;
    private int electrodeAmps = 0;
    private int cellVoltageMv = 0;
    private int syncTicker = 0;
    private int lastDisplayHash = Integer.MIN_VALUE;

    private float clientWaterFill = 0.0F;
    private float clientH2Fill = 0.0F;
    private float clientO2Fill = 0.0F;
    private float clientD2Fill = 0.0F;
    private long clientEnergySnapshot = 0L;

    public ElectrolyticSeparatorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.ELECTROLYTIC_SEPARATOR, pos, state, SPEC);
        // Safe ctor IOConfig initialization via readTag (never call setOption while level == null)
        this.getIOConfig().get(BlockFace.LEFT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.FLUID, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.RIGHT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.FLUID, ResourceFlow.OUTPUT)));
        this.getIOConfig().get(BlockFace.BOTTOM).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ENERGY, ResourceFlow.INPUT)));
    }

    public @NotNull IndustrialMenuOpenAnimator getMenuOpenAnimator() {
        return this.menuOpenAnimator;
    }

    public boolean isCurrentEnabled() {
        return this.currentEnabled;
    }

    public int getOutputPhase() {
        return this.outputPhase;
    }

    public float getClientWaterFill() {
        return this.clientWaterFill;
    }

    public float getClientH2Fill() {
        return this.clientH2Fill;
    }

    public float getClientO2Fill() {
        return this.clientO2Fill;
    }

    public float getClientD2Fill() {
        return this.clientD2Fill;
    }

    public long getClientEnergySnapshot() {
        return this.clientEnergySnapshot;
    }

    public void syncImmediately() {
        this.lastDisplayHash = Integer.MIN_VALUE;
        this.setChanged();
        if (this.level instanceof ServerLevel serverLevel) {
            BlockState state = this.getBlockState();
            serverLevel.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    public void openMachineMenu(@NotNull Player player) {
        player.openMenu(new ExtendedScreenHandlerFactory<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer serverPlayer) {
                return ElectrolyticSeparatorBlockEntity.this.worldPosition;
            }

            @Override
            public @NotNull Component getDisplayName() {
                return ElectrolyticSeparatorBlockEntity.this.getDisplayName();
            }

            @Override
            public @NotNull MachineMenu<?> createMenu(int syncId, @NotNull Inventory inv, @NotNull Player p) {
                ElectrolyticSeparatorMenu menu = new ElectrolyticSeparatorMenu(syncId, (ServerPlayer) p, ElectrolyticSeparatorBlockEntity.this);
                menu.registerData(menu.getData());
                return menu;
            }
        });
    }

    public void onMenuOpened(@NotNull Player player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.menuOpenAnimator.addViewer(player.getUUID())) {
            int count = this.menuOpenAnimator.getServerViewerCount();
            if (count == 1) {
                serverLevel.playSound(null, this.worldPosition, SoundEvents.COPPER_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.55F, 1.25F);
            }
            serverLevel.blockEvent(this.worldPosition, this.getBlockState().getBlock(),
                    IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, count);
            this.syncImmediately();
        }
    }

    public void onMenuClosed(@NotNull Player player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.menuOpenAnimator.removeViewer(player.getUUID())) {
            int count = this.menuOpenAnimator.getServerViewerCount();
            if (count == 0) {
                serverLevel.playSound(null, this.worldPosition, SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.55F, 1.15F);
            }
            serverLevel.blockEvent(this.worldPosition, this.getBlockState().getBlock(),
                    IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, count);
            this.syncImmediately();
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

    @Override
    public @NotNull BlockPos getSubZoneOrigin() {
        return this.worldPosition;
    }

    @Override
    public @NotNull Direction getSubZoneFacing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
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
        if (ZONE_CONTROL_PANEL.equals(zone.id())) {
            if (!player.level().isClientSide) {
                this.openMachineMenu(player);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_CURRENT_SWITCH.equals(zone.id())) {
            if (player.level() instanceof ServerLevel serverLevel) {
                if (player.isShiftKeyDown()) {
                    this.outputPhase = (this.outputPhase + 1) % 2;
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.75F, 1.25F);
                } else {
                    this.currentEnabled = !this.currentEnabled;
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.75F, this.currentEnabled ? 1.2F : 0.8F);
                }
                this.syncImmediately();
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        if (action == IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE) {
            this.currentEnabled = !this.currentEnabled;
            this.syncImmediately();
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
        } else if (action == IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A) {
            this.outputPhase = (this.outputPhase + 1) % 2;
            this.syncImmediately();
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition zone) {
        int pct = this.maxProgress > 0 ? Math.min(100, (this.progress * 100) / this.maxProgress) : 0;
        String phase = this.outputPhase == OUTPUT_PHASE_GAS ? "GAS (H2/O2)" : "CRYO (LH2/LOX)";
        return new VisorTelemetry(
                "block.galacticraft.electrolytic_separator",
                this.electrodeAmps > 0,
                false,
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                315,
                "H2O " + Math.round(this.clientWaterFill * 100.0F) + "% | " + this.electrodeAmps + " A",
                phase,
                zone != null ? zone.labelKey() : null,
                zone != null ? zone.actionHintKey() : null
        );
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);
        this.takeFluidFromSlot(WATER_BUCKET_SLOT, WATER_INPUT_TANK, Fluids.WATER);
        this.drainFluidToSlot(LH2_CANISTER_SLOT, HYDROGEN_OUTPUT_TANK);
        this.drainFluidToSlot(LOX_CANISTER_SLOT, OXYGEN_OUTPUT_TANK);
        this.drainFluidToSlot(DEUTERIUM_CANISTER_SLOT, DEUTERIUM_OUTPUT_TANK);

        this.syncTicker++;
        if (this.syncTicker % 10 == 0) {
            if (this.menuOpenAnimator.pruneStaleViewers(level,
                    menu -> menu instanceof IndustrialMenuOpenAnimator.BoundMenu bound && bound.isBoundTo(this.worldPosition))) {
                int remaining = this.menuOpenAnimator.getServerViewerCount();
                if (remaining == 0) {
                    level.playSound(null, this.worldPosition, SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.55F, 1.15F);
                }
                level.blockEvent(this.worldPosition, this.getBlockState().getBlock(),
                        IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, remaining);
            }
        }
        int hash = this.computeDisplayHash();
        if (hash != this.lastDisplayHash || this.syncTicker >= 10) {
            this.lastDisplayHash = hash;
            this.syncTicker = 0;
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private int computeDisplayHash() {
        int h = this.currentEnabled ? 1 : 0;
        h = 31 * h + this.outputPhase;
        h = 31 * h + (this.electrodeAmps > 0 ? 1 : 0);
        h = 31 * h + (int) (this.fluidStorage().slot(WATER_INPUT_TANK).getAmount() / 2000L);
        h = 31 * h + (int) (this.fluidStorage().slot(HYDROGEN_OUTPUT_TANK).getAmount() / 2000L);
        h = 31 * h + (int) (this.fluidStorage().slot(OXYGEN_OUTPUT_TANK).getAmount() / 2000L);
        h = 31 * h + (int) (this.fluidStorage().slot(DEUTERIUM_OUTPUT_TANK).getAmount() / 2000L);
        return h;
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        profiler.push("transfer");
        this.fluidSource.trySpreadFluids(level, pos, state);
        profiler.pop();

        if (!this.currentEnabled) {
            this.electrodeAmps = 0;
            this.cellVoltageMv = 0;
            return MachineStatuses.IDLE;
        }

        ItemResourceSlot iceSlot = this.itemStorage().slot(SOLID_ICE_SLOT);
        FluidResourceSlot waterTank = this.fluidStorage().slot(WATER_INPUT_TANK);
        FluidResourceSlot lh2Tank = this.fluidStorage().slot(HYDROGEN_OUTPUT_TANK);
        FluidResourceSlot loxTank = this.fluidStorage().slot(OXYGEN_OUTPUT_TANK);
        FluidResourceSlot d2Tank = this.fluidStorage().slot(DEUTERIUM_OUTPUT_TANK);

        Item iceItem = (!iceSlot.isEmpty() && iceSlot.getResource() != null) ? iceSlot.getResource() : null;
        Fluid inputFluid = (!waterTank.isEmpty() && waterTank.getResource() != null) ? waterTank.getResource() : Fluids.EMPTY;
        long inputAmt = waterTank.getAmount();

        ElectrolyticRecipe recipe = this.resolveElectrolyticRecipe(level, inputFluid, inputAmt, iceItem);
        if (recipe == null) {
            this.progress = 0;
            this.electrodeAmps = 0;
            this.cellVoltageMv = 0;
            return GCMachineStatuses.MISSING_FEEDSTOCK;
        }

        Fluid primaryOut = (this.outputPhase == OUTPUT_PHASE_GAS && recipe.getPrimaryOutputFluid() == GCFluids.LIQUID_HYDROGEN)
                ? Gases.HYDROGEN
                : recipe.getPrimaryOutputFluid();
        Fluid secondaryOut = (this.outputPhase == OUTPUT_PHASE_GAS && recipe.getSecondaryOutputFluid() == GCFluids.LIQUID_OXYGEN)
                ? Gases.OXYGEN
                : recipe.getSecondaryOutputFluid();
        long primaryDroplets = recipe.getPrimaryOutputDroplets();
        long secondaryDroplets = recipe.getSecondaryOutputDroplets();
        Fluid traceOut = recipe.getTraceGasFluid();
        long traceDroplets = recipe.getTraceGasDroplets();

        boolean hasH2Space = lh2Tank.tryInsert(primaryOut, primaryDroplets) == primaryDroplets;
        boolean hasO2Space = loxTank.tryInsert(secondaryOut, secondaryDroplets) == secondaryDroplets;
        boolean hasD2Space = traceDroplets <= 0L || traceOut == Fluids.EMPTY
                || d2Tank.tryInsert(traceOut, traceDroplets) == traceDroplets;

        if (!hasH2Space || !hasO2Space || !hasD2Space) {
            this.electrodeAmps = 0;
            this.cellVoltageMv = 0;
            return GCMachineStatuses.GAS_TANK_FULL;
        }

        long energyCost = Math.max(1L, recipe.getEnergyPerTick());
        if (!this.energyStorage().canExtract(energyCost)) {
            this.electrodeAmps = 0;
            this.cellVoltageMv = 0;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        this.energyStorage().extract(energyCost);
        this.maxProgress = Math.max(1, recipe.getProcessingTime());
        this.electrodeAmps = OPERATING_AMPS;
        this.cellVoltageMv = OPERATING_VOLTAGE_MV;
        this.progress++;

        if (this.progress < this.maxProgress) {
            return GCMachineStatuses.ELECTROLYZING;
        }

        try (Transaction tx = Transaction.openOuter()) {
            boolean consumed;
            if (recipe.usesSolidInput()) {
                consumed = iceItem != null && iceSlot.extract(iceItem, DataComponentPatch.EMPTY, 1L, tx) == 1L;
            } else {
                Fluid reqFluid = recipe.getInputFluid();
                long reqDroplets = recipe.getInputFluidDroplets();
                consumed = reqFluid != Fluids.EMPTY && waterTank.extract(reqFluid, DataComponentPatch.EMPTY, reqDroplets, tx) == reqDroplets;
            }

            if (!consumed) {
                this.progress = 0;
                return GCMachineStatuses.MISSING_FEEDSTOCK;
            }

            long insH2 = lh2Tank.insert(primaryOut, DataComponentPatch.EMPTY, primaryDroplets, tx);
            long insO2 = loxTank.insert(secondaryOut, DataComponentPatch.EMPTY, secondaryDroplets, tx);
            long insD2 = (traceDroplets > 0L && traceOut != Fluids.EMPTY)
                    ? d2Tank.insert(traceOut, DataComponentPatch.EMPTY, traceDroplets, tx)
                    : 0L;

            if (insH2 == primaryDroplets && insO2 == secondaryDroplets && insD2 == traceDroplets) {
                tx.commit();
                this.progress = 0;
                return GCMachineStatuses.ELECTROLYZING;
            }
        }

        this.progress = 0;
        return GCMachineStatuses.GAS_TANK_FULL;
    }

    private @Nullable ElectrolyticRecipe resolveElectrolyticRecipe(
            ServerLevel level,
            Fluid inputFluid,
            long inputAmt,
            @Nullable Item iceItem
    ) {
        long gameTime = level.getGameTime();
        boolean cacheFresh = (gameTime - this.cachedRecipeTick) < RECIPE_CACHE_TTL_TICKS;
        if (cacheFresh && iceItem == this.cachedIceItem && inputFluid == this.cachedFluid) {
            if (this.cachedRecipe != null) {
                ElectrolyticRecipe.Input checkIn = new ElectrolyticRecipe.Input(
                        inputFluid,
                        inputAmt,
                        iceItem != null ? new ItemStack(iceItem) : ItemStack.EMPTY
                );
                if (this.cachedRecipe.matches(checkIn, level)) {
                    return this.cachedRecipe;
                }
            } else if (inputAmt <= this.cachedFailedFluidAmt) {
                return null;
            }
        }

        if (iceItem != null) {
            ElectrolyticRecipe.Input solidIn = new ElectrolyticRecipe.Input(Fluids.EMPTY, 0L, new ItemStack(iceItem));
            Optional<RecipeHolder<ElectrolyticRecipe>> solidMatch = this.quickCheck.getRecipeFor(solidIn, level);
            if (solidMatch.isPresent()) {
                this.cachedIceItem = iceItem;
                this.cachedFluid = inputFluid;
                this.cachedFailedFluidAmt = -1L;
                this.cachedRecipe = solidMatch.get().value();
                this.cachedRecipeTick = gameTime;
                return this.cachedRecipe;
            }
        }

        if (inputFluid != Fluids.EMPTY && inputAmt > 0L) {
            ElectrolyticRecipe.Input fluidIn = new ElectrolyticRecipe.Input(inputFluid, inputAmt, ItemStack.EMPTY);
            Optional<RecipeHolder<ElectrolyticRecipe>> fluidMatch = this.quickCheck.getRecipeFor(fluidIn, level);
            if (fluidMatch.isPresent()) {
                this.cachedIceItem = iceItem;
                this.cachedFluid = inputFluid;
                this.cachedFailedFluidAmt = -1L;
                this.cachedRecipe = fluidMatch.get().value();
                this.cachedRecipeTick = gameTime;
                return this.cachedRecipe;
            }
        }

        this.cachedIceItem = iceItem;
        this.cachedFluid = inputFluid;
        this.cachedFailedFluidAmt = inputAmt;
        this.cachedRecipe = null;
        this.cachedRecipeTick = gameTime;
        return null;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return this.maxProgress;
    }

    public int getElectrodeAmps() {
        return this.electrodeAmps;
    }

    public int getCellVoltageMv() {
        return this.cellVoltageMv;
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("CurrEnabled", this.currentEnabled);
        tag.putInt("OutPhase", this.outputPhase);
        tag.putInt("Amps", this.electrodeAmps);
        tag.putInt("Viewers", this.menuOpenAnimator.getServerViewerCount());
        FluidResourceSlot w = this.fluidStorage().slot(WATER_INPUT_TANK);
        FluidResourceSlot h2 = this.fluidStorage().slot(HYDROGEN_OUTPUT_TANK);
        FluidResourceSlot o2 = this.fluidStorage().slot(OXYGEN_OUTPUT_TANK);
        FluidResourceSlot d2 = this.fluidStorage().slot(DEUTERIUM_OUTPUT_TANK);
        tag.putFloat("WFill", w.getCapacity() > 0L ? (float) w.getAmount() / (float) w.getCapacity() : 0.0F);
        tag.putFloat("H2Fill", h2.getCapacity() > 0L ? (float) h2.getAmount() / (float) h2.getCapacity() : 0.0F);
        tag.putFloat("O2Fill", o2.getCapacity() > 0L ? (float) o2.getAmount() / (float) o2.getCapacity() : 0.0F);
        tag.putFloat("D2Fill", d2.getCapacity() > 0L ? (float) d2.getAmount() / (float) d2.getCapacity() : 0.0F);
        tag.putLong("EnergySnap", this.energyStorage().getAmount());
        return tag;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putBoolean("CurrEnabled", this.currentEnabled);
        tag.putInt("OutPhase", this.outputPhase);
        tag.putInt("Progress", this.progress);
        tag.putInt("MaxProgress", this.maxProgress);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.currentEnabled = !tag.contains("CurrEnabled") || tag.getBoolean("CurrEnabled");
        this.outputPhase = tag.getInt("OutPhase");
        this.progress = Math.max(0, tag.getInt("Progress"));
        this.maxProgress = Math.max(1, tag.getInt("MaxProgress"));
        this.electrodeAmps = tag.getInt("Amps");
        if (tag.contains("Viewers")) {
            this.menuOpenAnimator.setClientViewerCount(tag.getInt("Viewers"));
        }
        this.clientWaterFill = tag.getFloat("WFill");
        this.clientH2Fill = tag.getFloat("H2Fill");
        this.clientO2Fill = tag.getFloat("O2Fill");
        this.clientD2Fill = tag.getFloat("D2Fill");
        this.clientEnergySnapshot = tag.getLong("EnergySnap");
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        return new ElectrolyticSeparatorMenu(syncId, (ServerPlayer) player, this);
    }
}
