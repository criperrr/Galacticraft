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
import dev.galacticraft.api.gas.Gases;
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
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.recipe.ThermalDesorptionRecipe;
import dev.galacticraft.mod.screen.RegolithThermalDesorberMenu;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * {@code 3x2x2} IE Multiblock Regolith Thermal Desorber ({@code METALLURGY_CORE}).
 *
 * <p>Heats planetary regoliths inside a horizontal rotary kiln drum to desorb solar-wind volatiles
 * ({@link Gases#SOLAR_VOLATILE_GAS}) and trace {@link Gases#HELIUM_3} into dual glass condenser tanks
 * while discharging solid slag/mineral byproducts.
 */
public class RegolithThermalDesorberBlockEntity extends AbstractIndustrialMultiblockBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int INPUT_SLOT_1 = 1;
    public static final int INPUT_SLOT_2 = 2;
    public static final int BYPRODUCT_SLOT_1 = 3;
    public static final int BYPRODUCT_SLOT_2 = 4;
    public static final int CANISTER_OUTPUT_SLOT = 5;

    public static final int GAS_TANK = 0;
    public static final int SECONDARY_GAS_TANK = 1;

    public static final int AMBIENT_TEMP_C = 20;
    public static final int TARGET_TEMP_C = 700;
    public static final int MAX_TEMP_C = 850;
    public static final int TARGET_VACUUM_PCT = 90;
    public static final long ENERGY_CAPACITY = 60_000L;
    public static final long ENERGY_MAX_INSERT = 2_400L;
    public static final long ENERGY_PER_TICK = 95L;
    public static final long GAS_TANK_CAPACITY = FluidUtil.bucketsToDroplets(16);

    public static final String ZONE_ROTARY_DRUM = "rotary_drum";
    public static final String ZONE_HEATER_SWITCH = "heater_switch";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    private static final int PORT_COUNT = 5;
    private static final List<MultiblockPortMode> SUPPORTED_MODES = List.of(
            MultiblockPortMode.ENERGY_IN,
            MultiblockPortMode.ITEM_IN,
            MultiblockPortMode.ITEM_OUT,
            MultiblockPortMode.ITEM_BOTH,
            MultiblockPortMode.FLUID_OUT,
            MultiblockPortMode.DISABLED
    );
    private static final int DEFAULT_PORT_MODES = buildDefaultPortModes();

    private static int buildDefaultPortModes() {
        int packed = 0;
        packed = MultiblockPortMode.packMode(packed, 1, MultiblockPortMode.ENERGY_IN);
        packed = MultiblockPortMode.packMode(packed, 2, MultiblockPortMode.ITEM_OUT);
        packed = MultiblockPortMode.packMode(packed, 3, MultiblockPortMode.FLUID_OUT);
        packed = MultiblockPortMode.packMode(packed, 4, MultiblockPortMode.ITEM_IN);
        packed = MultiblockPortMode.packMode(packed, 5, MultiblockPortMode.FLUID_OUT);
        return packed;
    }

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_ROTARY_DRUM,
                    new AABB(-0.92, 1.00, 0.15, 1.75, 1.98, 1.65),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.desorber.drum",
                    "subzone.galacticraft.desorber.drum.hint"
            ),
            new SubZoneDefinition(
                    ZONE_HEATER_SWITCH,
                    new AABB(2.05, 0.95, 0.20, 2.95, 1.98, 1.75),
                    SubZoneDefinition.Role.LEVER,
                    "subzone.galacticraft.desorber.heater",
                    "subzone.galacticraft.desorber.heater.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(-0.95, 0.25, 0.00, -0.25, 0.95, 0.45),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.desorber.panel",
                    "subzone.galacticraft.desorber.panel.hint"
            )
    );

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 84)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(45, 40),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(65, 40),
                    ItemResourceSlot.builder(TransferType.OUTPUT).pos(125, 38),
                    ItemResourceSlot.builder(TransferType.OUTPUT).pos(125, 60),
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(169, 84)
                            .capacity(1)
                            .filter(ResourceFilters.canInsertFluid(Gases.SOLAR_VOLATILE_GAS))
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_MAX_INSERT, 0),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.OUTPUT)
                            .pos(169, 22)
                            .capacity(GAS_TANK_CAPACITY)
                            .filter(ResourceFilters.ofResource(Gases.SOLAR_VOLATILE_GAS)),
                    FluidResourceSlot.builder(TransferType.OUTPUT)
                            .pos(189, 22)
                            .capacity(GAS_TANK_CAPACITY)
                            .filter(ResourceFilters.ofResource(Gases.HELIUM_3))
            )
    );

    private final RecipeManager.CachedCheck<SingleRecipeInput, ThermalDesorptionRecipe> quickCheck =
            RecipeManager.createCheck(GCRecipes.THERMAL_DESORPTION_TYPE);

    private boolean heaterEnabled = true;
    private int temperature = AMBIENT_TEMP_C;
    private int vacuumPercent = 0;
    private int progress = 0;
    private int maxProgress = 100;
    private boolean activeDesorbing = false;

    private ItemStack clientRegolithStack = ItemStack.EMPTY;
    private float clientPrimaryGasFill = 0.0F;
    private float clientSecondaryGasFill = 0.0F;

    public RegolithThermalDesorberBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        super(GCBlockEntityTypes.REGOLITH_THERMAL_DESORBER, pos, state, SPEC, DEFAULT_PORT_MODES);
        // Master IOConfig faces remain ResourceType.NONE; all automation routes through proxy world I/O ports.
    }

    @Override
    public @NotNull ResourceLocation getBlueprintId() {
        return IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID;
    }

    @Override
    protected int getPortCount() {
        return PORT_COUNT;
    }

    @Override
    protected @NotNull IoPortRole getDefaultPortRole(int portNumber) {
        return switch (portNumber) {
            case 1 -> IoPortRole.ENERGY;
            case 2 -> IoPortRole.ITEM_OUTPUT;
            case 3, 5 -> IoPortRole.FLUID;
            default -> IoPortRole.ITEM_INPUT;
        };
    }

    @Override
    protected @NotNull List<MultiblockPortMode> getSupportedPortModes() {
        return SUPPORTED_MODES;
    }

    @Override
    protected @NotNull net.minecraft.world.level.block.Block getCloneCoreBlock() {
        return dev.galacticraft.mod.content.GCBlocks.METALLURGY_CORE;
    }

    @Override
    protected @Nullable Storage<FluidVariant> resolveFluidPortStorage(int portNumber, @NotNull ResourceFlow flow) {
        if (flow != ResourceFlow.OUTPUT) {
            return null;
        }
        return this.fluidStorage().getExposedStorage(ResourceFlow.OUTPUT);
    }

    @Override
    protected @NotNull MachineMenu<?> createMultiblockMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new RegolithThermalDesorberMenu(syncId, inv, this);
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.tickAssemblyPhase(level, pos, state)) {
            return;
        }
        this.chargeFromSlot(CHARGE_SLOT);
        this.drainFluidToSlot(CANISTER_OUTPUT_SLOT, GAS_TANK);
        if (!this.activeDesorbing) {
            if (this.temperature > AMBIENT_TEMP_C) this.temperature = Math.max(AMBIENT_TEMP_C, this.temperature - 10);
            if (this.vacuumPercent > 0) this.vacuumPercent = Math.max(0, this.vacuumPercent - 2);
        }
        this.tickDisplaySync();
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling() || !this.heaterEnabled) {
            this.activeDesorbing = false;
            return MachineStatuses.IDLE;
        }

        int activeSlotIdx = this.findActiveInputSlot(level);
        if (activeSlotIdx < 0) {
            this.activeDesorbing = false;
            this.progress = 0;
            return MachineStatuses.IDLE;
        }

        ItemResourceSlot inSlot = this.itemStorage().slot(activeSlotIdx);
        SingleRecipeInput input = new SingleRecipeInput(new ItemStack(inSlot.getResource(), (int) inSlot.getAmount()));
        Optional<RecipeHolder<ThermalDesorptionRecipe>> holderOpt = this.quickCheck.getRecipeFor(input, level);
        if (holderOpt.isEmpty()) {
            this.activeDesorbing = false;
            this.progress = 0;
            return MachineStatuses.IDLE;
        }

        ThermalDesorptionRecipe recipe = holderOpt.get().value();
        long gasDrop = recipe.getGasAmountDroplets();
        if (!this.fluidStorage().slot(GAS_TANK).canInsert(Gases.SOLAR_VOLATILE_GAS, gasDrop)) {
            this.activeDesorbing = false;
            return GCMachineStatuses.GAS_TANK_FULL;
        }
        ItemStack by1 = recipe.getPrimaryByproduct();
        ItemStack by2 = recipe.getSecondaryByproduct();
        if (!by1.isEmpty() && !this.itemStorage().slot(BYPRODUCT_SLOT_1).canInsert(by1.getItem(), by1.getComponentsPatch(), by1.getCount())) {
            this.activeDesorbing = false;
            return MachineStatuses.OUTPUT_FULL;
        }
        if (!by2.isEmpty() && !this.itemStorage().slot(BYPRODUCT_SLOT_2).canInsert(by2.getItem(), by2.getComponentsPatch(), by2.getCount())) {
            this.activeDesorbing = false;
            return MachineStatuses.OUTPUT_FULL;
        }

        if (!this.energyStorage().canExtract(ENERGY_PER_TICK)) {
            this.activeDesorbing = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        this.energyStorage().extract(ENERGY_PER_TICK);
        this.activeDesorbing = true;

        if (this.vacuumPercent < TARGET_VACUUM_PCT) {
            this.vacuumPercent = Math.min(100, this.vacuumPercent + 5);
            return GCMachineStatuses.EVACUATING_CHAMBER;
        }
        if (this.temperature < TARGET_TEMP_C) {
            this.temperature = Math.min(MAX_TEMP_C, this.temperature + 18);
            return GCMachineStatuses.WARMING_UP;
        }

        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        this.maxProgress = scaleDuration(difficulty, recipe.getProcessingTime());
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            long he3Bonus = Math.max(10L * FluidUtil.MILLIBUCKET, gasDrop / 4L);
            try (Transaction tx = Transaction.openOuter()) {
                if (inSlot.extract(inSlot.getResource(), inSlot.getComponents(), 1L, tx) == 1L) {
                    this.fluidStorage().slot(GAS_TANK).insert(Gases.SOLAR_VOLATILE_GAS, net.minecraft.core.component.DataComponentPatch.EMPTY, gasDrop, tx);
                    // Opportunistically capture trace Helium-3 into secondary condenser tank (never blocks primary)
                    if (this.fluidStorage().slot(SECONDARY_GAS_TANK).canInsert(Gases.HELIUM_3, he3Bonus)) {
                        this.fluidStorage().slot(SECONDARY_GAS_TANK).insert(Gases.HELIUM_3, net.minecraft.core.component.DataComponentPatch.EMPTY, he3Bonus, tx);
                    }
                    if (!by1.isEmpty()) {
                        this.itemStorage().slot(BYPRODUCT_SLOT_1).insert(by1.getItem(), by1.getComponentsPatch(), by1.getCount(), tx);
                    }
                    if (!by2.isEmpty()) {
                        this.itemStorage().slot(BYPRODUCT_SLOT_2).insert(by2.getItem(), by2.getComponentsPatch(), by2.getCount(), tx);
                    }
                    tx.commit();
                }
            }
            level.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.5F, 1.1F);
            this.setChanged();
            this.syncToClients();
        }
        return GCMachineStatuses.DESORBING;
    }

    private int findActiveInputSlot(@NotNull ServerLevel level) {
        for (int idx = INPUT_SLOT_1; idx <= INPUT_SLOT_2; idx++) {
            ItemResourceSlot slot = this.itemStorage().slot(idx);
            if (!slot.isEmpty()) {
                SingleRecipeInput in = new SingleRecipeInput(new ItemStack(slot.getResource(), (int) slot.getAmount()));
                if (this.quickCheck.getRecipeFor(in, level).isPresent()) {
                    return idx;
                }
            }
        }
        return -1;
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        if (this.isAssembling()) return;
        switch (action) {
            case IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE -> {
                this.heaterEnabled = !this.heaterEnabled;
                if (this.level != null) {
                    this.level.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.55F, this.heaterEnabled ? 1.2F : 0.8F);
                }
                this.setChanged();
                this.syncToClients();
            }
            case IndustrialMachineControlPayload.ACTION_CYCLE_IO_PORT -> this.cyclePortMode(Math.abs(value), value < 0);
            default -> {
            }
        }
    }

    @Override
    public @NotNull List<SubZoneDefinition> getSubZones() {
        return SUB_ZONES;
    }

    @Override
    public @NotNull InteractionResult interactSubZone(@NotNull Player player, @NotNull InteractionHand hand, @NotNull SubZoneDefinition zone, @NotNull BlockHitResult hit) {
        if (this.isAssembling()) return InteractionResult.sidedSuccess(player.level().isClientSide);
        if (ZONE_HEATER_SWITCH.equals(zone.id())) {
            if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
                this.handleIndustrialControl(sp, IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_ROTARY_DRUM.equals(zone.id())) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                if (!player.level().isClientSide) {
                    for (int idx = INPUT_SLOT_1; idx <= INPUT_SLOT_2; idx++) {
                        ItemResourceSlot slot = this.itemStorage().slot(idx);
                        if (slot.isEmpty() || slot.getResource() == held.getItem()) {
                            long ins = slot.insert(held.getItem(), held.getComponentsPatch(), 1);
                            if (ins > 0) {
                                if (!player.isCreative()) held.shrink(1);
                                this.setChanged();
                                this.syncToClients();
                                return InteractionResult.CONSUME;
                            }
                        }
                    }
                }
                return InteractionResult.sidedSuccess(player.level().isClientSide);
            } else {
                ItemResourceSlot slag = this.itemStorage().slot(BYPRODUCT_SLOT_1);
                if (!slag.isEmpty()) {
                    if (!player.level().isClientSide) {
                        ItemStack taken = this.snapshotSlot(BYPRODUCT_SLOT_1);
                        slag.extract(slag.getAmount());
                        if (!player.addItem(taken)) player.drop(taken, false);
                        this.setChanged();
                        this.syncToClients();
                    }
                    return InteractionResult.sidedSuccess(player.level().isClientSide);
                }
            }
        }
        if (!player.level().isClientSide) this.openMachineMenu(player);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition aimedZone) {
        int pct = this.maxProgress > 0 ? Math.min(100, (this.progress * 100) / this.maxProgress) : 0;
        return new VisorTelemetry(
                "block.galacticraft.regolith_thermal_desorber",
                this.activeDesorbing,
                this.isAssembling(),
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                this.temperature + 273,
                "VAC " + this.vacuumPercent + "% · " + this.temperature + "C",
                this.heaterEnabled ? "KILN ACTIVE" : "STANDBY",
                aimedZone != null ? aimedZone.labelKey() : null,
                aimedZone != null ? aimedZone.actionHintKey() : null
        );
    }

    public int getTemperature() { return this.temperature; }
    public void setTemperature(int temperature) { this.temperature = Mth.clamp(temperature, AMBIENT_TEMP_C, MAX_TEMP_C); }
    public int getVacuumPercent() { return this.vacuumPercent; }
    public void setVacuumPercent(int vacuumPercent) { this.vacuumPercent = Mth.clamp(vacuumPercent, 0, 100); }
    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return Math.max(1, this.maxProgress); }
    public boolean isHeaterEnabled() { return this.heaterEnabled; }
    public boolean isActiveDesorbing() { return this.activeDesorbing; }
    public @NotNull ItemStack getClientRegolithStack() { return this.clientRegolithStack; }
    public float getClientPrimaryGasFill() { return this.clientPrimaryGasFill; }
    public float getClientSecondaryGasFill() { return this.clientSecondaryGasFill; }

    @Override
    protected int computeDisplayInventoryHash() {
        int h = hashSlot(this.itemStorage().slot(INPUT_SLOT_1));
        h = 31 * h + hashSlot(this.itemStorage().slot(INPUT_SLOT_2));
        h = 31 * h + (int) (this.fluidStorage().slot(GAS_TANK).getAmount() / FluidUtil.MILLIBUCKET);
        h = 31 * h + (int) (this.fluidStorage().slot(SECONDARY_GAS_TANK).getAmount() / FluidUtil.MILLIBUCKET);
        h = 31 * h + (this.activeDesorbing ? 1 : 0);
        return h;
    }

    @Override
    protected void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("HeatOn", this.heaterEnabled);
        tag.putInt("Temp", this.temperature);
        tag.putInt("Vac", this.vacuumPercent);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
        tag.putBoolean("ActDes", this.activeDesorbing);
        tag.putFloat("Gas1", (float) this.fluidStorage().slot(GAS_TANK).getAmount() / (float) GAS_TANK_CAPACITY);
        tag.putFloat("Gas2", (float) this.fluidStorage().slot(SECONDARY_GAS_TANK).getAmount() / (float) GAS_TANK_CAPACITY);
        ItemStack reg = !this.itemStorage().slot(INPUT_SLOT_1).isEmpty()
                ? this.snapshotSlot(INPUT_SLOT_1)
                : this.snapshotSlot(INPUT_SLOT_2);
        tag.put("DispReg", reg.saveOptional(registries));
    }

    @Override
    protected void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        if (tag.contains("HeatOn", Tag.TAG_BYTE)) this.heaterEnabled = tag.getBoolean("HeatOn");
        if (tag.contains("Temp", Tag.TAG_INT)) this.temperature = Mth.clamp(tag.getInt("Temp"), AMBIENT_TEMP_C, MAX_TEMP_C);
        if (tag.contains("Vac", Tag.TAG_INT)) this.vacuumPercent = Mth.clamp(tag.getInt("Vac"), 0, 100);
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
        if (tag.contains("ActDes", Tag.TAG_BYTE)) this.activeDesorbing = tag.getBoolean("ActDes");
        if (tag.contains("Gas1", Tag.TAG_FLOAT)) this.clientPrimaryGasFill = tag.getFloat("Gas1");
        if (tag.contains("Gas2", Tag.TAG_FLOAT)) this.clientSecondaryGasFill = tag.getFloat("Gas2");
        if (tag.contains("DispReg", Tag.TAG_COMPOUND)) this.clientRegolithStack = ItemStack.parseOptional(registries, tag.getCompound("DispReg"));
    }

    @Override
    protected void playMenuOpenSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.48F, 0.78F);
    }

    @Override
    protected void playMenuCloseSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.48F, 0.72F);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("HeatOn", this.heaterEnabled);
        tag.putInt("Temp", this.temperature);
        tag.putInt("Vac", this.vacuumPercent);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("HeatOn", Tag.TAG_BYTE)) this.heaterEnabled = tag.getBoolean("HeatOn");
        if (tag.contains("Temp", Tag.TAG_INT)) this.temperature = Mth.clamp(tag.getInt("Temp"), AMBIENT_TEMP_C, MAX_TEMP_C);
        if (tag.contains("Vac", Tag.TAG_INT)) this.vacuumPercent = Mth.clamp(tag.getInt("Vac"), 0, 100);
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
    }
}
