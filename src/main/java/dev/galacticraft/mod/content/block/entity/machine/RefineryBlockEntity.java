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
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineFluidStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.RefineryMenu;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.VisibleForTesting;

import java.util.List;

/**
 * {@code 2x3x2} IE Multiblock Distillation Refinery ({@code CHEMISTRY_CORE}).
 *
 * <p>Fractional distillation tower converting Crude Oil into RP-1 Fuel ({@link GCFluids#FUEL}) plus
 * solid Sulfur or Polymer Resin byproducts ({@link #BYPRODUCT_SULFUR} / {@link #BYPRODUCT_POLYMER})
 * for SRB solid propellant grains and SOFI cryo insulation.
 */
public class RefineryBlockEntity extends AbstractIndustrialMultiblockBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int OIL_INPUT_SLOT = 1;
    public static final int FUEL_OUTPUT_SLOT = 2;
    public static final int BYPRODUCT_OUTPUT_SLOT = 3;
    public static final int OIL_TANK = 0;
    public static final int FUEL_TANK = 1;

    public static final int BYPRODUCT_SULFUR = 0;
    public static final int BYPRODUCT_POLYMER = 1;

    @VisibleForTesting
    public static final long MAX_CAPACITY = FluidUtil.bucketsToDroplets(16);
    public static final long BYPRODUCT_OIL_THRESHOLD = FluidConstants.BUCKET; // 1 byproduct item per 1000 mB distilled

    public static final String ZONE_COLUMN = "distillation_column";
    public static final String ZONE_CUTOFF_VALVE = "cutoff_valve";
    public static final String ZONE_BYPRODUCT_TRAY = "byproduct_tray";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    private static final int PORT_COUNT = 4;
    private static final List<MultiblockPortMode> SUPPORTED_MODES = List.of(
            MultiblockPortMode.FLUID_IN,
            MultiblockPortMode.FLUID_OUT,
            MultiblockPortMode.ITEM_OUT,
            MultiblockPortMode.ENERGY_IN,
            MultiblockPortMode.DISABLED
    );
    private static final int DEFAULT_PORT_MODES = buildDefaultPortModes();

    private static int buildDefaultPortModes() {
        int packed = 0;
        packed = MultiblockPortMode.packMode(packed, 1, MultiblockPortMode.FLUID_IN);
        packed = MultiblockPortMode.packMode(packed, 2, MultiblockPortMode.FLUID_OUT);
        packed = MultiblockPortMode.packMode(packed, 3, MultiblockPortMode.ITEM_OUT);
        packed = MultiblockPortMode.packMode(packed, 4, MultiblockPortMode.ENERGY_IN);
        return packed;
    }

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_COLUMN,
                    new AABB(0.10, -0.20, 0.10, 1.90, 1.90, 1.90),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.refinery.column",
                    "subzone.galacticraft.refinery.column.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CUTOFF_VALVE,
                    new AABB(0.05, -0.75, 0.00, 0.65, -0.15, 0.45),
                    SubZoneDefinition.Role.VALVE,
                    "subzone.galacticraft.refinery.valve",
                    "subzone.galacticraft.refinery.valve.hint"
            ),
            new SubZoneDefinition(
                    ZONE_BYPRODUCT_TRAY,
                    new AABB(1.15, -0.95, 0.00, 1.95, -0.20, 0.65),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.refinery.byproduct",
                    "subzone.galacticraft.refinery.byproduct.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(0.20, -0.15, 0.00, 0.90, 0.65, 0.35),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.refinery.panel",
                    "subzone.galacticraft.refinery.panel.hint"
            )
    );

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 84)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(30, 84)
                            .capacity(1)
                            .filter(ResourceFilters.canExtractFluid(GCFluids.CRUDE_OIL))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(152, 84)
                            .capacity(1)
                            .filter(ResourceFilters.canInsertFluid(GCFluids.FUEL))
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.OUTPUT)
                            .pos(176, 54)
            ),
            MachineEnergyStorage.spec(
                    Galacticraft.CONFIG.machineEnergyStorageSize(),
                    Galacticraft.CONFIG.refineryEnergyConsumptionRate() * 4,
                    0
            ),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(30, 22)
                            .height(54)
                            .capacity(RefineryBlockEntity.MAX_CAPACITY)
                            .filter(ResourceFilters.ofResource(GCFluids.CRUDE_OIL)),
                    FluidResourceSlot.builder(TransferType.OUTPUT)
                            .pos(152, 22)
                            .height(54)
                            .capacity(RefineryBlockEntity.MAX_CAPACITY)
                            .filter(ResourceFilters.ofResource(GCFluids.FUEL))
            )
    );

    private boolean distillationEnabled = true;
    private int byproductMode = BYPRODUCT_SULFUR;
    private long distilledAccumulator = 0L;
    private int boilerTempC = 20;
    private boolean activeRefining = false;

    private float clientOilFill = 0.0F;
    private float clientFuelFill = 0.0F;
    private int clientByproductCount = 0;

    public RefineryBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.REFINERY, pos, state, SPEC, DEFAULT_PORT_MODES);
    }

    @Override
    public @NotNull ResourceLocation getBlueprintId() {
        return IndustrialMultiblockRegistry.REFINERY_ID;
    }

    @Override
    protected int getPortCount() {
        return PORT_COUNT;
    }

    @Override
    protected @NotNull IoPortRole getDefaultPortRole(int portNumber) {
        return switch (portNumber) {
            case 1, 2 -> IoPortRole.FLUID;
            case 3 -> IoPortRole.ITEM_OUTPUT;
            default -> IoPortRole.ENERGY;
        };
    }

    @Override
    protected @NotNull List<MultiblockPortMode> getSupportedPortModes() {
        return SUPPORTED_MODES;
    }

    @Override
    protected @NotNull Block getCloneCoreBlock() {
        return GCBlocks.CHEMISTRY_CORE;
    }

    @Override
    protected @Nullable Storage<FluidVariant> resolveFluidPortStorage(int portNumber, @NotNull ResourceFlow flow) {
        if (flow == ResourceFlow.INPUT) {
            return this.fluidStorage().getExposedStorage(ResourceFlow.INPUT);
        }
        return this.fluidStorage().getExposedStorage(ResourceFlow.OUTPUT);
    }

    @Override
    public @NotNull List<SubZoneDefinition> getSubZones() {
        return SUB_ZONES;
    }

    public boolean isDistillationEnabled() {
        return this.distillationEnabled;
    }

    public int getByproductMode() {
        return this.byproductMode;
    }

    public int getBoilerTempC() {
        return this.boilerTempC;
    }

    public boolean isActiveRefining() {
        return this.activeRefining;
    }

    public float getClientOilFill() {
        return this.clientOilFill;
    }

    public float getClientFuelFill() {
        return this.clientFuelFill;
    }

    public int getClientByproductCount() {
        return this.clientByproductCount;
    }

    private Item currentByproductItem() {
        return this.byproductMode == BYPRODUCT_POLYMER ? GCItems.POLYMER_RESIN : GCItems.SULFUR;
    }

    @Override
    public @NotNull InteractionResult interactSubZone(
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull SubZoneDefinition zone,
            @NotNull BlockHitResult hit
    ) {
        if (this.isAssembling()) {
            return InteractionResult.PASS;
        }
        if (ZONE_CONTROL_PANEL.equals(zone.id())) {
            if (!player.level().isClientSide) {
                this.openMachineMenu(player);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_CUTOFF_VALVE.equals(zone.id())) {
            if (player.level() instanceof ServerLevel serverLevel) {
                this.distillationEnabled = !this.distillationEnabled;
                serverLevel.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.8F, this.distillationEnabled ? 1.15F : 0.78F);
                this.setChanged();
                this.syncToClients();
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_BYPRODUCT_TRAY.equals(zone.id())) {
            if (player.level() instanceof ServerLevel serverLevel) {
                ItemResourceSlot bySlot = this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT);
                if (!bySlot.isEmpty() && bySlot.getResource() != null) {
                    int take = (int) Math.min(bySlot.getAmount(), 64L);
                    try (Transaction tx = Transaction.openOuter()) {
                        long extracted = bySlot.extract(bySlot.getResource(), bySlot.getComponents(), take, tx);
                        if (extracted > 0L) {
                            tx.commit();
                            player.getInventory().placeItemBackInInventory(new ItemStack(bySlot.getResource(), (int) extracted));
                            serverLevel.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7F, 1.1F);
                            this.setChanged();
                            this.syncToClients();
                            return InteractionResult.SUCCESS;
                        }
                    }
                } else {
                    // Empty tray click cycles byproduct fraction (Sulfur <-> Polymer Resin)
                    this.byproductMode = (this.byproductMode + 1) % 2;
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.7F, 1.1F);
                    this.setChanged();
                    this.syncToClients();
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        if (action == IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE) {
            this.distillationEnabled = !this.distillationEnabled;
            this.setChanged();
            this.syncToClients();
        } else if (action == IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A) {
            this.byproductMode = (this.byproductMode + 1) % 2;
            this.setChanged();
            this.syncToClients();
        } else if (action == IndustrialMachineControlPayload.ACTION_CYCLE_IO_PORT) {
            this.cyclePortMode(Math.abs(value), value < 0);
        }
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        if (this.tickAssemblyPhase(level, pos, state)) {
            return;
        }
        this.chargeFromSlot(CHARGE_SLOT);
        this.takeFluidFromSlot(OIL_INPUT_SLOT, OIL_TANK, GCFluids.CRUDE_OIL);
        this.drainFluidToSlot(FUEL_OUTPUT_SLOT, FUEL_TANK);
        this.tickDisplaySync();
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling()) {
            this.activeRefining = false;
            return MachineStatuses.IDLE;
        }
        if (!this.distillationEnabled) {
            this.activeRefining = false;
            this.boilerTempC = Math.max(20, this.boilerTempC - 4);
            return MachineStatuses.IDLE;
        }

        FluidResourceSlot oilTank = this.fluidStorage().slot(OIL_TANK);
        if (oilTank.isEmpty()) {
            this.activeRefining = false;
            this.boilerTempC = Math.max(20, this.boilerTempC - 3);
            return GCMachineStatuses.MISSING_OIL;
        }
        FluidResourceSlot fuelTank = this.fluidStorage().slot(FUEL_TANK);
        if (fuelTank.isFull()) {
            this.activeRefining = false;
            this.boilerTempC = Math.max(20, this.boilerTempC - 3);
            return GCMachineStatuses.FUEL_TANK_FULL;
        }

        long energyCost = Galacticraft.CONFIG.refineryEnergyConsumptionRate();
        if (!this.energyStorage().canExtract(energyCost)) {
            this.activeRefining = false;
            this.boilerTempC = Math.max(20, this.boilerTempC - 4);
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        GCModDifficulty diff = DifficultyProfileSavedData.get(level).getDifficulty();
        double rateScale = switch (diff) {
            case EASY -> 2.0;
            case HARDCORE -> 0.5;
            default -> 1.0;
        };
        long stepDroplets = Math.max(1L, Math.round((FluidConstants.BUCKET / 20.0 / 5.0) * rateScale));

        long space = fuelTank.tryInsert(GCFluids.FUEL, stepDroplets);
        if (space > 0L) {
            this.energyStorage().extract(energyCost);
            long distilled = oilTank.extract(GCFluids.CRUDE_OIL, space);
            fuelTank.insert(GCFluids.FUEL, distilled);
            this.distilledAccumulator += distilled;
            this.boilerTempC = Math.min(340, this.boilerTempC + 6);
            this.activeRefining = true;

            if (this.distilledAccumulator >= BYPRODUCT_OIL_THRESHOLD) {
                Item byproduct = this.currentByproductItem();
                ItemResourceSlot bySlot = this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT);
                if (bySlot.canInsert(byproduct)) {
                    bySlot.insert(byproduct, 1L);
                    this.distilledAccumulator -= BYPRODUCT_OIL_THRESHOLD;
                } else {
                    this.distilledAccumulator = BYPRODUCT_OIL_THRESHOLD;
                }
            }
            return GCMachineStatuses.REFINING;
        }

        this.activeRefining = false;
        return GCMachineStatuses.FUEL_TANK_FULL;
    }

    @Override
    protected int computeDisplayInventoryHash() {
        int h = this.activeRefining ? 1 : 0;
        h = 31 * h + (this.distillationEnabled ? 1 : 0);
        h = 31 * h + this.byproductMode;
        h = 31 * h + (this.boilerTempC / 10);
        h = 31 * h + (int) (this.fluidStorage().slot(OIL_TANK).getAmount() / 2000L);
        h = 31 * h + (int) (this.fluidStorage().slot(FUEL_TANK).getAmount() / 2000L);
        h = 31 * h + (int) this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT).getAmount();
        h = 31 * h + this.packedPortModes;
        return h;
    }

    @Override
    protected void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("RefActive", this.activeRefining);
        tag.putBoolean("RefEnabled", this.distillationEnabled);
        tag.putInt("RefByprodMode", this.byproductMode);
        tag.putInt("RefTemp", this.boilerTempC);
        FluidResourceSlot oil = this.fluidStorage().slot(OIL_TANK);
        FluidResourceSlot fuel = this.fluidStorage().slot(FUEL_TANK);
        tag.putFloat("OilFill", oil.getCapacity() > 0L ? (float) oil.getAmount() / (float) oil.getCapacity() : 0.0F);
        tag.putFloat("FuelFill", fuel.getCapacity() > 0L ? (float) fuel.getAmount() / (float) fuel.getCapacity() : 0.0F);
        tag.putInt("ByprodCount", (int) this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT).getAmount());
    }

    @Override
    protected void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        this.activeRefining = tag.getBoolean("RefActive");
        this.distillationEnabled = !tag.contains("RefEnabled") || tag.getBoolean("RefEnabled");
        this.byproductMode = tag.getInt("RefByprodMode");
        this.boilerTempC = tag.getInt("RefTemp");
        this.clientOilFill = tag.getFloat("OilFill");
        this.clientFuelFill = tag.getFloat("FuelFill");
        this.clientByproductCount = tag.getInt("ByprodCount");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putBoolean("DistillEnabled", this.distillationEnabled);
        tag.putInt("ByproductMode", this.byproductMode);
        tag.putLong("DistillAcc", this.distilledAccumulator);
        tag.putInt("BoilerTempC", this.boilerTempC);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.distillationEnabled = !tag.contains("DistillEnabled") || tag.getBoolean("DistillEnabled");
        this.byproductMode = tag.getInt("ByproductMode");
        this.distilledAccumulator = Math.max(0L, tag.getLong("DistillAcc"));
        this.boilerTempC = tag.contains("BoilerTempC") ? tag.getInt("BoilerTempC") : 20;
    }

    @Override
    protected @NotNull MachineMenu<?> createMultiblockMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new RefineryMenu(syncId, (ServerPlayer) player, this);
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition zone) {
        String byName = this.byproductMode == BYPRODUCT_POLYMER ? "CUT: POLYMER" : "CUT: SULFUR";
        return new VisorTelemetry(
                "block.galacticraft.refinery",
                this.activeRefining,
                this.isAssembling(),
                Math.round(this.clientFuelFill * 100.0F),
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                Galacticraft.CONFIG.machineEnergyStorageSize(),
                this.boilerTempC + 273,
                "OIL " + Math.round(this.clientOilFill * 100.0F) + "% -> RP-1 " + Math.round(this.clientFuelFill * 100.0F) + "%",
                byName,
                zone != null ? zone.labelKey() : null,
                zone != null ? zone.actionHintKey() : null
        );
    }
}
