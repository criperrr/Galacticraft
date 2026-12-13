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
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.WaterFilterCartridgeItem;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.screen.WaterPurifierMenu;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;

/**
 * ISS ECLSS Water Processor Assembly (WPA):
 * 3-stage aerospace water recovery machine converting planetary ices and Venusian sulfuric acid
 * into pure {@link Fluids#WATER} via thermal melting/distillation, tiered Reverse-Osmosis filter
 * cartridges ({@link WaterFilterCartridgeItem}), and UV-C 254nm sterilization.
 */
public class WaterPurifierBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int SOLID_INPUT_SLOT = 1;
    public static final int FILTER_SLOT = 2;
    public static final int FLUID_IN_CONTAINER_SLOT = 3;
    public static final int FLUID_OUT_CONTAINER_SLOT = 4;
    public static final int BYPRODUCT_OUTPUT_SLOT = 5;

    public static final int CONTAMINATED_INPUT_TANK = 0;
    public static final int PURE_WATER_OUTPUT_TANK = 1;

    public static final long ENERGY_CAPACITY = 30_000L;
    public static final long MAX_ENERGY_INPUT = 300L;
    public static final long CONTAMINATED_TANK_CAPACITY = FluidUtil.bucketsToDroplets(8);
    public static final long PURE_WATER_TANK_CAPACITY = FluidUtil.bucketsToDroplets(16);

    private static final long ACID_BATCH_DROPLETS = FluidConstants.BUCKET;
    private static final long ACID_WATER_YIELD_DROPLETS = FluidConstants.BUCKET / 2;
    private static final int ACID_BASE_TICKS = 100;
    private static final long ACID_BASE_ENERGY_PER_TICK = 60L;
    private static final long PASSIVE_ECLSS_ENERGY_PER_TICK = 12L;
    private static final int PASSIVE_ECLSS_INTERVAL_TICKS = 20;
    private static final long STATION_RECYCLE_BATCH_MB = 25L; // consumes up to 25 mB dirty water per second (never creates water out of thin air!)

    public record IceFeedstock(long waterDroplets, @Nullable Item byproduct, float byproductChance,
                               int baseTicks, long baseEnergyPerTick, boolean requiresFilter, int inputTdsPpm) {
    }

    private static Map<Item, IceFeedstock> feedstockTable;

    private static Map<Item, IceFeedstock> getFeedstockTable() {
        if (feedstockTable == null) {
            feedstockTable = Map.ofEntries(
                    Map.entry(Items.SNOW_BLOCK, new IceFeedstock(FluidConstants.BUCKET / 2, null, 0.0F, 40, 30L, false, 18)),
                    Map.entry(Items.ICE, new IceFeedstock(FluidConstants.BUCKET, null, 0.0F, 60, 30L, false, 24)),
                    Map.entry(Items.PACKED_ICE, new IceFeedstock(FluidConstants.BUCKET * 2, GCItems.SILICON, 0.15F, 80, 35L, false, 65)),
                    Map.entry(Items.BLUE_ICE, new IceFeedstock(FluidConstants.BUCKET * 4, GCItems.SILICON, 0.25F, 100, 45L, false, 90)),
                    Map.entry(GCBlocks.DENSE_ICE.asItem(), new IceFeedstock((FluidConstants.BUCKET * 5) / 2, Items.RAW_IRON, 0.35F, 90, 40L, true, 320)),
                    Map.entry(GCBlocks.EUROPA_ICE_CRUST.asItem(), new IceFeedstock(FluidConstants.BUCKET * 3, GCItems.SILICON, 0.40F, 95, 42L, true, 480)),
                    Map.entry(GCBlocks.EUROPA_LINEAE_ICE.asItem(), new IceFeedstock(FluidConstants.BUCKET * 3, GCItems.SILICON, 0.50F, 100, 44L, true, 640)),
                    Map.entry(GCBlocks.ENCELADUS_ICE_CRUST.asItem(), new IceFeedstock((FluidConstants.BUCKET * 7) / 2, GCItems.CARBON_FRAGMENTS, 0.35F, 95, 42L, true, 410)),
                    Map.entry(GCBlocks.ENCELADUS_TIGER_STRIPE_ICE.asItem(), new IceFeedstock((FluidConstants.BUCKET * 7) / 2, GCItems.CARBON_FRAGMENTS, 0.50F, 100, 45L, true, 590)),
                    Map.entry(GCBlocks.TITAN_WATER_ICE_ROCK.asItem(), new IceFeedstock((FluidConstants.BUCKET * 9) / 5, GCItems.CARBON_FRAGMENTS, 0.50F, 90, 42L, true, 720)),
                    Map.entry(GCBlocks.TITANIA_ICE_SILICATE.asItem(), new IceFeedstock((FluidConstants.BUCKET * 9) / 5, GCItems.SILICON, 0.50F, 90, 42L, true, 680))
            );
        }
        return feedstockTable;
    }

    public static boolean isValidIceFeedstock(Item item) {
        return getFeedstockTable().containsKey(item);
    }

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(5, 74)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(25, 22)
                            .filter((item, patch) -> isValidIceFeedstock(item)),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(25, 48)
                            .capacity(1)
                            .filter((item, patch) -> item instanceof WaterFilterCartridgeItem),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(25, 74)
                            .capacity(1)
                            .filter(ResourceFilters.canExtractFluid(GCFluids.SULFURIC_ACID)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(198, 74)
                            .capacity(1)
                            .filter(ResourceFilters.canInsertFluid(Fluids.WATER)),
                    ItemResourceSlot.builder(TransferType.STRICT_OUTPUT)
                            .pos(198, 22)
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, MAX_ENERGY_INPUT, 0L),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(46, 22)
                            .capacity(CONTAMINATED_TANK_CAPACITY)
                            .filter(ResourceFilters.ofResource(GCFluids.SULFURIC_ACID)),
                    FluidResourceSlot.builder(TransferType.STRICT_OUTPUT)
                            .pos(174, 22)
                            .capacity(PURE_WATER_TANK_CAPACITY)
                            .filter(ResourceFilters.ofResource(Fluids.WATER))
            )
    );

    private final FluidSource fluidSource = new FluidSource(this);

    private int progress = 0;
    private int maxProgress = 60;
    private int tdsInputPpm = 0;
    private int tdsOutputDeciPpm = 0;
    private int roPressureDeciBar = 0;
    private int filterTier = 0;
    private int filterIntegrityPct = 0;
    private int passiveRecycledMb = 0;
    private @Nullable Item lastProcessedIceItem = null;
    private boolean lastProcessedAcid = false;
    private @Nullable Item cachedFilterItem = null;
    private @Nullable DataComponentPatch cachedFilterComponents = null;

    public WaterPurifierBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.WATER_PURIFIER, pos, state, SPEC);
        // Explicitly initialize all 6 faces using level-safe IOFace.pack + readTag (never setOption in constructor, as level is null)
        this.getIOConfig().get(BlockFace.FRONT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.NONE, ResourceFlow.BOTH)));
        this.getIOConfig().get(BlockFace.TOP).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.BOTTOM).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.OUTPUT)));
        this.getIOConfig().get(BlockFace.LEFT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.FLUID, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.RIGHT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.FLUID, ResourceFlow.OUTPUT)));
        this.getIOConfig().get(BlockFace.BACK).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ENERGY, ResourceFlow.INPUT)));
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);
        this.takeFluidFromSlot(FLUID_IN_CONTAINER_SLOT, CONTAMINATED_INPUT_TANK, GCFluids.SULFURIC_ACID);
        this.drainFluidToSlot(FLUID_OUT_CONTAINER_SLOT, PURE_WATER_OUTPUT_TANK);
        updateFilterTelemetry();
    }

    private void updateFilterTelemetry() {
        var filterSlot = this.itemStorage().slot(FILTER_SLOT);
        if (!filterSlot.isEmpty() && filterSlot.getResource() instanceof WaterFilterCartridgeItem filterItem) {
            DataComponentPatch components = filterSlot.getComponents();
            if (filterItem == this.cachedFilterItem && Objects.equals(components, this.cachedFilterComponents)) {
                return;
            }
            this.cachedFilterItem = filterItem;
            this.cachedFilterComponents = components;
            this.filterTier = filterItem.getTier().getTierLevel();
            ItemStack stack = new ItemStack(filterItem);
            stack.applyComponents(components);
            this.filterIntegrityPct = WaterFilterCartridgeItem.getIntegrityPercent(stack);
        } else {
            this.cachedFilterItem = null;
            this.cachedFilterComponents = null;
            this.filterTier = 0;
            this.filterIntegrityPct = 0;
        }
    }

    @Nullable
    private WaterFilterCartridgeItem.Tier getActiveFilterTier() {
        var filterSlot = this.itemStorage().slot(FILTER_SLOT);
        if (!filterSlot.isEmpty() && filterSlot.getResource() instanceof WaterFilterCartridgeItem filterItem) {
            return filterItem.getTier();
        }
        return null;
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        profiler.push("transfer");
        this.fluidSource.trySpreadFluids(level, pos, state);
        profiler.pop();

        WaterFilterCartridgeItem.Tier activeTier = getActiveFilterTier();

        // Priority 1: Solid planetary ice / snow feedstock
        var solidSlot = this.itemStorage().slot(SOLID_INPUT_SLOT);
        if (!solidSlot.isEmpty()) {
            Item currentIce = solidSlot.getResource();
            IceFeedstock feedstock = getFeedstockTable().get(currentIce);
            if (feedstock != null) {
                if (this.lastProcessedAcid || this.lastProcessedIceItem != currentIce) {
                    this.progress = 0;
                    this.lastProcessedAcid = false;
                    this.lastProcessedIceItem = currentIce;
                }
                return processIceFeedstock(level, feedstock, activeTier);
            }
        }

        // Priority 2: Venusian Sulfuric Acid fluid neutralization & distillation
        var acidTank = this.fluidStorage().slot(CONTAMINATED_INPUT_TANK);
        if (acidTank.getAmount() >= ACID_BATCH_DROPLETS) {
            if (!this.lastProcessedAcid) {
                this.progress = 0;
                this.lastProcessedAcid = true;
                this.lastProcessedIceItem = null;
            }
            return processAcidBatch(level, activeTier);
        }

        // Priority 3: Conserved Station ECLSS Recycling — strictly recycles REAL greywater from the connected
        // StationWaterMonitorBlockEntity into this purifier's clean output tank (ZERO water created out of thin air!)
        if (activeTier != null) {
            StationWaterMonitorBlockEntity stationMonitor = StationWaterMonitorBlockEntity.findNearestMonitor(level, pos);
            var waterTank = this.fluidStorage().slot(PURE_WATER_OUTPUT_TANK);
            long minOutDroplets = FluidConstants.BUCKET / 1000L;
            if (stationMonitor != null && stationMonitor.getRecyclableDirtyWaterMb() > 0L
                    && (waterTank.getCapacity() - waterTank.getAmount()) >= minOutDroplets) {
                if (!this.energyStorage().canExtract(PASSIVE_ECLSS_ENERGY_PER_TICK)) {
                    this.roPressureDeciBar = 0;
                    return MachineStatuses.NOT_ENOUGH_ENERGY;
                }
                this.energyStorage().extract(PASSIVE_ECLSS_ENERGY_PER_TICK);
                this.maxProgress = PASSIVE_ECLSS_INTERVAL_TICKS;
                this.tdsInputPpm = 380;
                this.tdsOutputDeciPpm = activeTier.getOutputTdsDeciPpm();
                this.roPressureDeciBar = 360 + activeTier.getTierLevel() * 60;
                this.progress++;
                if (this.progress >= PASSIVE_ECLSS_INTERVAL_TICKS) {
                    this.progress = 0;
                    double recoveryEff = switch (activeTier) {
                        case CARBON -> 0.90D;
                        case COMPOSITE_RO -> 0.95D;
                        case ADVANCED_CERAMIC -> 0.98D;
                    };
                    long freeMb = (waterTank.getCapacity() - waterTank.getAmount()) / minOutDroplets;
                    long batchMb = Math.min(freeMb, Math.round(STATION_RECYCLE_BATCH_MB * activeTier.getSpeedMultiplier()));
                    long recoveredMb = stationMonitor.consumeGreywaterForRecycling(batchMb, recoveryEff);
                    if (recoveredMb > 0L) {
                        try (Transaction tx = Transaction.openOuter()) {
                            waterTank.insert(Fluids.WATER, DataComponentPatch.EMPTY, recoveredMb * minOutDroplets, tx);
                            tx.commit();
                        }
                        this.passiveRecycledMb += (int) recoveredMb;
                        if (this.passiveRecycledMb >= 250) {
                            this.passiveRecycledMb -= 250;
                            damageFilterCartridge(1);
                        }
                    }
                }
                return GCMachineStatuses.PURIFYING;
            }
        }

        // Idle: reset active telemetry smoothly
        this.progress = 0;
        this.lastProcessedAcid = false;
        this.lastProcessedIceItem = null;
        this.tdsInputPpm = 0;
        this.tdsOutputDeciPpm = 0;
        this.roPressureDeciBar = 0;
        return GCMachineStatuses.NO_FEEDSTOCK;
    }

    private @NotNull MachineStatus processIceFeedstock(ServerLevel level, IceFeedstock feedstock,
                                                       @Nullable WaterFilterCartridgeItem.Tier tier) {
        if (feedstock.requiresFilter() && tier == null) {
            this.progress = 0;
            this.tdsInputPpm = feedstock.inputTdsPpm();
            this.tdsOutputDeciPpm = 0;
            this.roPressureDeciBar = 0;
            return GCMachineStatuses.MISSING_FILTER;
        }

        var waterTank = this.fluidStorage().slot(PURE_WATER_OUTPUT_TANK);
        if (waterTank.getCapacity() - waterTank.getAmount() < feedstock.waterDroplets()) {
            this.roPressureDeciBar = 0;
            return GCMachineStatuses.WATER_TANK_FULL;
        }

        float speedMult = tier != null ? tier.getSpeedMultiplier() : 1.0F;
        float energyMult = tier != null ? tier.getEnergyMultiplier() : 1.15F;
        int targetTicks = Math.max(10, Math.round(feedstock.baseTicks() / speedMult));
        long energyPerTick = Math.max(10L, Math.round(feedstock.baseEnergyPerTick() * energyMult));

        if (!this.energyStorage().canExtract(energyPerTick)) {
            this.roPressureDeciBar = 0;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        this.energyStorage().extract(energyPerTick);
        this.maxProgress = targetTicks;
        this.tdsInputPpm = feedstock.inputTdsPpm();
        this.tdsOutputDeciPpm = tier != null ? tier.getOutputTdsDeciPpm() : 184;
        this.roPressureDeciBar = tier != null ? (480 + tier.getTierLevel() * 85) : 180;
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            completeIceCycle(level, feedstock, tier);
        }
        return GCMachineStatuses.PURIFYING;
    }

    private void completeIceCycle(ServerLevel level, IceFeedstock feedstock, @Nullable WaterFilterCartridgeItem.Tier tier) {
        var solidSlot = this.itemStorage().slot(SOLID_INPUT_SLOT);
        Item solidItem = solidSlot.getResource();
        if (solidItem == null) {
            return;
        }
        try (Transaction tx = Transaction.openOuter()) {
            long extracted = solidSlot.extract(solidItem, null, 1L, tx);
            if (extracted != 1L) {
                return;
            }
            long inserted = this.fluidStorage().slot(PURE_WATER_OUTPUT_TANK)
                    .insert(Fluids.WATER, DataComponentPatch.EMPTY, feedstock.waterDroplets(), tx);
            if (inserted < feedstock.waterDroplets()) {
                return;
            }
            if (feedstock.byproduct() != null) {
                float chance = feedstock.byproductChance() + (tier != null ? tier.getByproductBonusChance() : 0.0F);
                if (level.random.nextFloat() < chance) {
                    this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT).insert(feedstock.byproduct(), DataComponentPatch.EMPTY, 1L, tx);
                }
            }
            tx.commit();
        }
        if (tier != null) {
            damageFilterCartridge(1);
        }
        this.setChanged();
    }

    private @NotNull MachineStatus processAcidBatch(ServerLevel level, @Nullable WaterFilterCartridgeItem.Tier tier) {
        if (tier == null) {
            this.progress = 0;
            this.tdsInputPpm = 2400;
            this.tdsOutputDeciPpm = 0;
            this.roPressureDeciBar = 0;
            return GCMachineStatuses.MISSING_FILTER;
        }

        var waterTank = this.fluidStorage().slot(PURE_WATER_OUTPUT_TANK);
        if (waterTank.getCapacity() - waterTank.getAmount() < ACID_WATER_YIELD_DROPLETS) {
            this.roPressureDeciBar = 0;
            return GCMachineStatuses.WATER_TANK_FULL;
        }

        int targetTicks = Math.max(15, Math.round(ACID_BASE_TICKS / tier.getSpeedMultiplier()));
        long energyPerTick = Math.max(15L, Math.round(ACID_BASE_ENERGY_PER_TICK * tier.getEnergyMultiplier()));

        if (!this.energyStorage().canExtract(energyPerTick)) {
            this.roPressureDeciBar = 0;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        this.energyStorage().extract(energyPerTick);
        this.maxProgress = targetTicks;
        this.tdsInputPpm = 2400;
        this.tdsOutputDeciPpm = tier.getOutputTdsDeciPpm();
        this.roPressureDeciBar = 620 + tier.getTierLevel() * 60;
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            try (Transaction tx = Transaction.openOuter()) {
                long drained = this.fluidStorage().slot(CONTAMINATED_INPUT_TANK)
                        .extract(GCFluids.SULFURIC_ACID, DataComponentPatch.EMPTY, ACID_BATCH_DROPLETS, tx);
                if (drained < ACID_BATCH_DROPLETS) {
                    return GCMachineStatuses.NO_FEEDSTOCK;
                }
                long inserted = this.fluidStorage().slot(PURE_WATER_OUTPUT_TANK)
                        .insert(Fluids.WATER, DataComponentPatch.EMPTY, ACID_WATER_YIELD_DROPLETS, tx);
                if (inserted < ACID_WATER_YIELD_DROPLETS) {
                    return GCMachineStatuses.WATER_TANK_FULL;
                }
                // Guaranteed sulfur-mineral recovery from Venusian sulfuric acid neutralization
                this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT).insert(GCItems.CARBON_FRAGMENTS, DataComponentPatch.EMPTY, 1L, tx);
                tx.commit();
            }
            damageFilterCartridge(tier.getAcidWearMultiplier());
            this.setChanged();
        }
        return GCMachineStatuses.PURIFYING;
    }

    private void damageFilterCartridge(int wearAmount) {
        var filterSlot = this.itemStorage().slot(FILTER_SLOT);
        if (filterSlot.isEmpty() || !(filterSlot.getResource() instanceof WaterFilterCartridgeItem filterItem)) {
            return;
        }
        ItemStack stack = new ItemStack(filterItem);
        stack.applyComponents(filterSlot.getComponents());
        int newDamage = stack.getDamageValue() + wearAmount;
        try (Transaction tx = Transaction.openOuter()) {
            filterSlot.extract(filterItem, filterSlot.getComponents(), 1L, tx);
            if (newDamage < stack.getMaxDamage()) {
                stack.setDamageValue(newDamage);
                filterSlot.insert(filterItem, stack.getComponentsPatch(), 1L, tx);
            }
            tx.commit();
        }
        updateFilterTelemetry();
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return this.maxProgress;
    }

    public int getTdsInputPpm() {
        return this.tdsInputPpm;
    }

    public int getTdsOutputDeciPpm() {
        return this.tdsOutputDeciPpm;
    }

    public int getRoPressureDeciBar() {
        return this.roPressureDeciBar;
    }

    public int getFilterTier() {
        return this.filterTier;
    }

    public int getFilterIntegrityPct() {
        return this.filterIntegrityPct;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt("progress", this.progress);
        tag.putInt("max_progress", this.maxProgress);
        tag.putInt("tds_in", this.tdsInputPpm);
        tag.putInt("tds_out", this.tdsOutputDeciPpm);
        tag.putInt("ro_pressure", this.roPressureDeciBar);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.progress = tag.getInt("progress");
        this.maxProgress = Math.max(1, tag.getInt("max_progress"));
        this.tdsInputPpm = tag.getInt("tds_in");
        this.tdsOutputDeciPpm = tag.getInt("tds_out");
        this.roPressureDeciBar = tag.getInt("ro_pressure");
        updateFilterTelemetry();
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return new WaterPurifierMenu(syncId, serverPlayer, this);
        }
        return null;
    }
}
