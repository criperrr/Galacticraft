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
import dev.galacticraft.api.component.GCDataComponents;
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
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.recipe.CompositeAutoclaveRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.screen.CompositeAutoclaveMenu;
import dev.galacticraft.mod.util.FluidUtil;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code 3x2x2} IE Multiblock Pressurized Composite Autoclave.
 *
 * <p>Cures COPV carbon fiber composites (automatically stamped with {@link AlloyFormulation}
 * {@code carbon_composite}), ablative TPS heat tiles, and SOFI insulation under pressurized thermal ramp.
 * Optional catalyst fluid ({@code CRUDE_OIL} / {@code FUEL} / {@code WATER}) speeds curing by {@code -25%}.
 */
public class CompositeAutoclaveBlockEntity extends AbstractIndustrialMultiblockBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int FLUID_BUCKET_SLOT = 1;
    public static final int INPUT_SLOT_START = 2;
    public static final int INPUT_SLOT_COUNT = 4;
    public static final int OUTPUT_SLOT = 6;
    public static final int CATALYST_TANK = 0;

    public static final int AMBIENT_TEMPERATURE = 20;
    public static final int MAX_TEMPERATURE = 600;
    public static final int AMBIENT_PRESSURE_BAR = 1;
    public static final int MAX_PRESSURE_BAR = 20;
    public static final long ENERGY_CAPACITY = 60_000L;
    public static final long ENERGY_MAX_INSERT = 2_400L;
    public static final long ENERGY_PER_TICK = 80L;
    public static final long CATALYST_TANK_CAPACITY = FluidUtil.bucketsToDroplets(8);
    public static final long CATALYST_COST_DROPLETS = 100L * FluidUtil.MILLIBUCKET;

    public static final String ZONE_HATCH = "hatch";
    public static final String ZONE_PRESSURE_VALVE = "pressure_valve";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    private static final int PORT_COUNT = 4;
    private static final List<MultiblockPortMode> SUPPORTED_MODES = List.of(
            MultiblockPortMode.FLUID_IN,
            MultiblockPortMode.ENERGY_IN,
            MultiblockPortMode.ITEM_IN,
            MultiblockPortMode.ITEM_OUT,
            MultiblockPortMode.ITEM_BOTH,
            MultiblockPortMode.DISABLED
    );
    private static final int DEFAULT_PORT_MODES = buildDefaultPortModes();

    private static int buildDefaultPortModes() {
        int packed = 0;
        packed = MultiblockPortMode.packMode(packed, 1, MultiblockPortMode.FLUID_IN);
        packed = MultiblockPortMode.packMode(packed, 2, MultiblockPortMode.ENERGY_IN);
        packed = MultiblockPortMode.packMode(packed, 3, MultiblockPortMode.ITEM_IN);
        packed = MultiblockPortMode.packMode(packed, 4, MultiblockPortMode.ITEM_OUT);
        return packed;
    }

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_HATCH,
                    new AABB(0.35, 0.50, -0.98, 1.65, 1.72, -0.55),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.autoclave.hatch",
                    "subzone.galacticraft.autoclave.hatch.hint"
            ),
            new SubZoneDefinition(
                    ZONE_PRESSURE_VALVE,
                    new AABB(0.60, 1.75, 0.25, 1.40, 2.00, 0.90),
                    SubZoneDefinition.Role.VALVE,
                    "subzone.galacticraft.autoclave.valve",
                    "subzone.galacticraft.autoclave.valve.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(1.45, 0.20, -0.98, 2.00, 0.95, -0.50),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.autoclave.panel",
                    "subzone.galacticraft.autoclave.panel.hint"
            )
    );

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 84)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(28, 84)
                            .capacity(1)
                            .filter((item, components) -> ResourceFilters.canExtractFluid(GCFluids.CRUDE_OIL).test(item, components)
                                    || ResourceFilters.canExtractFluid(GCFluids.FUEL).test(item, components)
                                    || ResourceFilters.canExtractFluid(Fluids.WATER).test(item, components)),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(62, 39),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(82, 39),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(62, 59),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(82, 59),
                    ItemResourceSlot.builder(TransferType.OUTPUT).pos(136, 49)
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_MAX_INSERT, 0),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(28, 22)
                            .capacity(CATALYST_TANK_CAPACITY)
                            .filter((fluid, components) -> fluid == GCFluids.CRUDE_OIL || fluid == GCFluids.FUEL || fluid == Fluids.WATER)
            )
    );

    private final RecipeManager.CachedCheck<CompositeAutoclaveRecipe.Input, CompositeAutoclaveRecipe> quickCheck =
            RecipeManager.createCheck(GCRecipes.COMPOSITE_AUTOCLAVE_TYPE);

    private boolean pressurizeEnabled = true;
    private int temperature = AMBIENT_TEMPERATURE;
    private int pressureBar = AMBIENT_PRESSURE_BAR;
    private int targetTemperature = 400;
    private int targetPressureBar = 12;
    private int progress = 0;
    private int maxProgress = 100;
    private boolean activeCuring = false;

    private ItemStack clientPreviewStack = ItemStack.EMPTY;
    private ItemStack clientOutputStack = ItemStack.EMPTY;
    private float clientCatalystFill = 0.0F;

    public CompositeAutoclaveBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        super(GCBlockEntityTypes.COMPOSITE_AUTOCLAVE, pos, state, SPEC, DEFAULT_PORT_MODES);
        // Master IOConfig faces remain ResourceType.NONE; all automation routes through proxy world I/O ports.
    }

    @Override
    public @NotNull ResourceLocation getBlueprintId() {
        return IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID;
    }

    @Override
    protected int getPortCount() {
        return PORT_COUNT;
    }

    @Override
    protected @NotNull IoPortRole getDefaultPortRole(int portNumber) {
        return switch (portNumber) {
            case 1 -> IoPortRole.FLUID;
            case 2 -> IoPortRole.ENERGY;
            case 3 -> IoPortRole.ITEM_INPUT;
            default -> IoPortRole.ITEM_OUTPUT;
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
    protected @NotNull MachineMenu<?> createMultiblockMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new CompositeAutoclaveMenu(syncId, inv, this);
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.tickAssemblyPhase(level, pos, state)) {
            return;
        }
        this.chargeFromSlot(CHARGE_SLOT);
        this.takeFluidFromSlot(FLUID_BUCKET_SLOT, CATALYST_TANK, GCFluids.CRUDE_OIL);
        this.takeFluidFromSlot(FLUID_BUCKET_SLOT, CATALYST_TANK, GCFluids.FUEL);
        this.takeFluidFromSlot(FLUID_BUCKET_SLOT, CATALYST_TANK, Fluids.WATER);

        if (!this.activeCuring) {
            if (this.temperature > AMBIENT_TEMPERATURE) this.temperature = Math.max(AMBIENT_TEMPERATURE, this.temperature - 12);
            if (this.pressureBar > AMBIENT_PRESSURE_BAR) this.pressureBar = Math.max(AMBIENT_PRESSURE_BAR, this.pressureBar - 1);
        }
        this.tickDisplaySync();
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling()) {
            this.activeCuring = false;
            return MachineStatuses.IDLE;
        }
        if (!this.pressurizeEnabled) {
            this.activeCuring = false;
            this.progress = Math.max(0, this.progress - 2);
            return MachineStatuses.IDLE;
        }

        CompositeAutoclaveRecipe.Input input = this.buildRecipeInput();
        Optional<RecipeHolder<CompositeAutoclaveRecipe>> holderOpt = this.quickCheck.getRecipeFor(input, level);
        if (holderOpt.isEmpty()) {
            this.activeCuring = false;
            this.progress = 0;
            return MachineStatuses.IDLE;
        }

        CompositeAutoclaveRecipe recipe = holderOpt.get().value();
        int[] assigned = recipe.matchSlots(input);
        if (assigned == null) {
            this.activeCuring = false;
            this.progress = 0;
            return MachineStatuses.IDLE;
        }

        this.targetTemperature = recipe.getTargetTemperature();
        this.targetPressureBar = recipe.getTargetPressureBar();

        ItemStack result = buildFormulatedCompositeOutput(recipe.getResultItem(level.registryAccess()).copy(), input);
        if (!this.itemStorage().slot(OUTPUT_SLOT).canInsert(result.getItem(), result.getComponentsPatch(), result.getCount())) {
            this.activeCuring = false;
            return MachineStatuses.OUTPUT_FULL;
        }

        if (!this.energyStorage().canExtract(ENERGY_PER_TICK)) {
            this.activeCuring = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        this.energyStorage().extract(ENERGY_PER_TICK);
        this.activeCuring = true;

        if (this.temperature < this.targetTemperature || this.pressureBar < this.targetPressureBar) {
            this.temperature = Math.min(this.targetTemperature, this.temperature + 25);
            this.pressureBar = Math.min(this.targetPressureBar, this.pressureBar + 1);
            return GCMachineStatuses.PRESSURIZING;
        }

        boolean hasCatalyst = !this.fluidStorage().slot(CATALYST_TANK).isEmpty()
                && this.fluidStorage().slot(CATALYST_TANK).getAmount() >= CATALYST_COST_DROPLETS;
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        int baseTicks = scaleDuration(difficulty, recipe.getProcessingTime());
        this.maxProgress = hasCatalyst ? Math.max(20, Math.round(baseTicks * 0.75F)) : baseTicks;
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            try (Transaction tx = Transaction.openOuter()) {
                for (int slotIdx : assigned) {
                    ItemResourceSlot inSlot = this.itemStorage().slot(INPUT_SLOT_START + slotIdx);
                    inSlot.extract(inSlot.getResource(), inSlot.getComponents(), 1L, tx);
                }
                if (hasCatalyst) {
                    FluidResourceSlot tank = this.fluidStorage().slot(CATALYST_TANK);
                    tank.extract(tank.getResource(), net.minecraft.core.component.DataComponentPatch.EMPTY, CATALYST_COST_DROPLETS, tx);
                }
                this.itemStorage().slot(OUTPUT_SLOT).insert(result.getItem(), result.getComponentsPatch(), result.getCount(), tx);
                tx.commit();
            }
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.25F);
            this.setChanged();
            this.syncToClients();
        }
        return GCMachineStatuses.CURING;
    }

    private CompositeAutoclaveRecipe.Input buildRecipeInput() {
        List<ItemStack> grid = new ArrayList<>(INPUT_SLOT_COUNT);
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
            ItemResourceSlot slot = this.itemStorage().slot(INPUT_SLOT_START + i);
            grid.add(slot.isEmpty() ? ItemStack.EMPTY : new ItemStack(slot.getResource(), (int) slot.getAmount()));
        }
        return new CompositeAutoclaveRecipe.Input(grid);
    }

    private static @NotNull ItemStack buildFormulatedCompositeOutput(@NotNull ItemStack raw, @NotNull CompositeAutoclaveRecipe.Input input) {
        if (raw.is(GCItems.CARBON_FIBER_PLATE) && raw.get(GCDataComponents.ALLOY_FORMULATION) == null) {
            String dopant = "carbon";
            for (int i = 0; i < input.size(); i++) {
                ItemStack s = input.getItem(i);
                if (s.is(GCItems.SILICON)) dopant = "silicon";
                else if (s.is(GCItems.OLIVINE_SHARD)) dopant = "olivine";
            }
            raw.set(GCDataComponents.ALLOY_FORMULATION, new AlloyFormulation(
                    "carbon_composite", dopant, AlloyFormulation.Ratio.R70_30, AlloyFormulation.Treatment.NONE, AlloyFormulation.RollForm.SHEET));
        }
        return raw;
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        if (this.isAssembling()) return;
        switch (action) {
            case IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE -> {
                this.pressurizeEnabled = !this.pressurizeEnabled;
                if (this.level != null) {
                    this.level.playSound(null, this.worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.55F, this.pressurizeEnabled ? 1.15F : 0.85F);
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
        if (ZONE_PRESSURE_VALVE.equals(zone.id())) {
            if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
                this.handleIndustrialControl(sp, IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_HATCH.equals(zone.id())) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                if (!player.level().isClientSide) {
                    for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
                        ItemResourceSlot slot = this.itemStorage().slot(INPUT_SLOT_START + i);
                        if (slot.isEmpty() || slot.getResource() == held.getItem()) {
                            long inserted = slot.insert(held.getItem(), held.getComponentsPatch(), 1);
                            if (inserted > 0) {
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
                ItemResourceSlot out = this.itemStorage().slot(OUTPUT_SLOT);
                if (!out.isEmpty()) {
                    if (!player.level().isClientSide) {
                        ItemStack taken = this.snapshotSlot(OUTPUT_SLOT);
                        out.extract(out.getAmount());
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
                "block.galacticraft.composite_autoclave",
                this.activeCuring,
                this.isAssembling(),
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                this.temperature + 273,
                this.pressureBar + " bar · " + this.temperature + "C",
                this.pressurizeEnabled ? "PRESSURIZED" : "VENTED",
                aimedZone != null ? aimedZone.labelKey() : null,
                aimedZone != null ? aimedZone.actionHintKey() : null
        );
    }

    public int getTemperature() { return this.temperature; }
    public int getPressureBar() { return this.pressureBar; }
    public int getTargetTemperature() { return this.targetTemperature; }
    public int getTargetPressureBar() { return this.targetPressureBar; }
    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return Math.max(1, this.maxProgress); }
    public boolean isPressurizeEnabled() { return this.pressurizeEnabled; }
    public boolean isActiveCuring() { return this.activeCuring; }
    public @NotNull ItemStack getClientPreviewStack() { return this.clientPreviewStack; }
    public @NotNull ItemStack getClientOutputStack() { return this.clientOutputStack; }
    public float getClientCatalystFill() { return this.clientCatalystFill; }

    @Override
    protected void playMenuOpenSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.55F, 0.78F);
        level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.18F, 1.65F);
    }

    @Override
    protected void playMenuCloseSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.55F, 0.72F);
        level.playSound(null, this.worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.22F, 1.35F);
    }

    @Override
    protected int computeDisplayInventoryHash() {
        int h = 0;
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) h = 31 * h + hashSlot(this.itemStorage().slot(INPUT_SLOT_START + i));
        h = 31 * h + hashSlot(this.itemStorage().slot(OUTPUT_SLOT));
        h = 31 * h + (int) (this.fluidStorage().slot(CATALYST_TANK).getAmount() / FluidUtil.MILLIBUCKET);
        h = 31 * h + this.pressureBar;
        h = 31 * h + (this.activeCuring ? 1 : 0);
        return h;
    }

    @Override
    protected void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("PressOn", this.pressurizeEnabled);
        tag.putInt("Temp", this.temperature);
        tag.putInt("Bar", this.pressureBar);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
        tag.putBoolean("ActCure", this.activeCuring);
        tag.putFloat("CatFill", (float) this.fluidStorage().slot(CATALYST_TANK).getAmount() / (float) CATALYST_TANK_CAPACITY);
        ItemStack preview = ItemStack.EMPTY;
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
            ItemResourceSlot s = this.itemStorage().slot(INPUT_SLOT_START + i);
            if (!s.isEmpty()) {
                preview = this.snapshotSlot(INPUT_SLOT_START + i);
                break;
            }
        }
        tag.put("DispPrev", preview.saveOptional(registries));
        tag.put("DispOut", this.snapshotSlot(OUTPUT_SLOT).saveOptional(registries));
    }

    @Override
    protected void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        if (tag.contains("PressOn", Tag.TAG_BYTE)) this.pressurizeEnabled = tag.getBoolean("PressOn");
        if (tag.contains("Temp", Tag.TAG_INT)) this.temperature = Mth.clamp(tag.getInt("Temp"), AMBIENT_TEMPERATURE, MAX_TEMPERATURE);
        if (tag.contains("Bar", Tag.TAG_INT)) this.pressureBar = Mth.clamp(tag.getInt("Bar"), AMBIENT_PRESSURE_BAR, MAX_PRESSURE_BAR);
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
        if (tag.contains("ActCure", Tag.TAG_BYTE)) this.activeCuring = tag.getBoolean("ActCure");
        if (tag.contains("CatFill", Tag.TAG_FLOAT)) this.clientCatalystFill = Mth.clamp(tag.getFloat("CatFill"), 0.0F, 1.0F);
        if (tag.contains("DispPrev", Tag.TAG_COMPOUND)) this.clientPreviewStack = ItemStack.parseOptional(registries, tag.getCompound("DispPrev"));
        if (tag.contains("DispOut", Tag.TAG_COMPOUND)) this.clientOutputStack = ItemStack.parseOptional(registries, tag.getCompound("DispOut"));
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("PressOn", this.pressurizeEnabled);
        tag.putInt("Temp", this.temperature);
        tag.putInt("Bar", this.pressureBar);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("PressOn", Tag.TAG_BYTE)) this.pressurizeEnabled = tag.getBoolean("PressOn");
        if (tag.contains("Temp", Tag.TAG_INT)) this.temperature = Mth.clamp(tag.getInt("Temp"), AMBIENT_TEMPERATURE, MAX_TEMPERATURE);
        if (tag.contains("Bar", Tag.TAG_INT)) this.pressureBar = Mth.clamp(tag.getInt("Bar"), AMBIENT_PRESSURE_BAR, MAX_PRESSURE_BAR);
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
    }
}
