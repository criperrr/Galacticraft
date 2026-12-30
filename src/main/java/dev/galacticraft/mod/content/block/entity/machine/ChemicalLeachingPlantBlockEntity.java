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
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.recipe.ChemicalLeachingRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.screen.ChemicalLeachingPlantMenu;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * {@code 3x2x2} IE Multiblock Chemical Leaching Plant ({@code CHEMISTRY_CORE}).
 *
 * <p>Performs wet sulfuric-acid / aqueous mineral leaching yielding purified metals and chemical byproducts
 * in a single atomic Fabric Transfer API {@link Transaction}.
 */
public class ChemicalLeachingPlantBlockEntity extends AbstractIndustrialMultiblockBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int FLUID_INPUT_SLOT = 1;
    public static final int ORE_INPUT_SLOT = 2;
    public static final int PRIMARY_OUTPUT_SLOT = 3;
    public static final int BYPRODUCT_OUTPUT_SLOT = 4;
    public static final int ACID_TANK = 0;

    public static final long ENERGY_CAPACITY = 60_000L;
    public static final long ENERGY_MAX_INSERT = 2_400L;
    public static final long ENERGY_PER_TICK = 90L;
    public static final long ACID_TANK_CAPACITY = FluidUtil.bucketsToDroplets(16);

    public static final String ZONE_ORE_HOPPER = "ore_hopper";
    public static final String ZONE_DRAIN_VALVE = "drain_valve";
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
                    ZONE_ORE_HOPPER,
                    new AABB(0.15, -0.15, 0.20, 1.80, 1.45, 1.80),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.chemical_leaching.hopper",
                    "subzone.galacticraft.chemical_leaching.hopper.hint"
            ),
            new SubZoneDefinition(
                    ZONE_DRAIN_VALVE,
                    new AABB(0.55, 1.45, 0.60, 1.35, 2.00, 1.40),
                    SubZoneDefinition.Role.VALVE,
                    "subzone.galacticraft.chemical_leaching.valve",
                    "subzone.galacticraft.chemical_leaching.valve.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(-0.95, -0.55, 0.00, -0.25, 0.25, 0.45),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.chemical_leaching.panel",
                    "subzone.galacticraft.chemical_leaching.panel.hint"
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
                            .filter((item, components) -> ResourceFilters.canExtractFluid(GCFluids.SULFURIC_ACID).test(item, components)
                                    || ResourceFilters.canExtractFluid(Fluids.WATER).test(item, components)),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(74, 41),
                    ItemResourceSlot.builder(TransferType.OUTPUT).pos(136, 38),
                    ItemResourceSlot.builder(TransferType.OUTPUT).pos(136, 60)
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_MAX_INSERT, 0),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(28, 22)
                            .capacity(ACID_TANK_CAPACITY)
                            .filter((fluid, components) -> fluid == GCFluids.SULFURIC_ACID || fluid == Fluids.WATER)
            )
    );

    private final RecipeManager.CachedCheck<ChemicalLeachingRecipe.Input, ChemicalLeachingRecipe> quickCheck =
            RecipeManager.createCheck(GCRecipes.CHEMICAL_LEACHING_TYPE);

    private boolean agitatorEnabled = true;
    private int progress = 0;
    private int maxProgress = 120;
    private boolean activeLeaching = false;

    private ItemStack clientOreStack = ItemStack.EMPTY;
    private float clientAcidFill = 0.0F;
    private boolean clientIsSulfuric = true;

    public ChemicalLeachingPlantBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        super(GCBlockEntityTypes.CHEMICAL_LEACHING_PLANT, pos, state, SPEC, DEFAULT_PORT_MODES);
        // Master IOConfig faces remain ResourceType.NONE; all automation routes through proxy world I/O ports.
    }

    @Override
    public @NotNull ResourceLocation getBlueprintId() {
        return IndustrialMultiblockRegistry.CHEMICAL_LEACHING_PLANT_ID;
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
        return dev.galacticraft.mod.content.GCBlocks.CHEMISTRY_CORE;
    }

    @Override
    protected @NotNull MachineMenu<?> createMultiblockMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new ChemicalLeachingPlantMenu(syncId, inv, this);
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.tickAssemblyPhase(level, pos, state)) {
            return;
        }
        this.chargeFromSlot(CHARGE_SLOT);
        this.takeFluidFromSlot(FLUID_INPUT_SLOT, ACID_TANK, GCFluids.SULFURIC_ACID);
        this.takeFluidFromSlot(FLUID_INPUT_SLOT, ACID_TANK, Fluids.WATER);
        this.tickDisplaySync();
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling() || !this.agitatorEnabled) {
            this.activeLeaching = false;
            return MachineStatuses.IDLE;
        }

        ItemResourceSlot oreSlot = this.itemStorage().slot(ORE_INPUT_SLOT);
        if (oreSlot.isEmpty()) {
            this.activeLeaching = false;
            this.progress = 0;
            return MachineStatuses.IDLE;
        }

        FluidResourceSlot tank = this.fluidStorage().slot(ACID_TANK);
        if (tank.isEmpty()) {
            this.activeLeaching = false;
            this.progress = 0;
            return GCMachineStatuses.MISSING_LEACHING_FLUID;
        }

        Fluid fluid = tank.getResource();
        ChemicalLeachingRecipe.Input input = new ChemicalLeachingRecipe.Input(
                new ItemStack(oreSlot.getResource(), (int) oreSlot.getAmount()), fluid, tank.getAmount());
        Optional<RecipeHolder<ChemicalLeachingRecipe>> holderOpt = this.quickCheck.getRecipeFor(input, level);
        if (holderOpt.isEmpty()) {
            this.activeLeaching = false;
            this.progress = 0;
            return tank.getAmount() < 250L * FluidUtil.MILLIBUCKET ? GCMachineStatuses.MISSING_LEACHING_FLUID : MachineStatuses.IDLE;
        }

        ChemicalLeachingRecipe recipe = holderOpt.get().value();
        ItemStack primary = recipe.getPrimaryOutput();
        ItemStack byproduct = recipe.getByproductOutput();
        if (!this.itemStorage().slot(PRIMARY_OUTPUT_SLOT).canInsert(primary.getItem(), primary.getComponentsPatch(), primary.getCount())) {
            this.activeLeaching = false;
            return MachineStatuses.OUTPUT_FULL;
        }
        if (!byproduct.isEmpty() && !this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT).canInsert(byproduct.getItem(), byproduct.getComponentsPatch(), byproduct.getCount())) {
            this.activeLeaching = false;
            return MachineStatuses.OUTPUT_FULL;
        }

        if (!this.energyStorage().canExtract(ENERGY_PER_TICK)) {
            this.activeLeaching = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        this.energyStorage().extract(ENERGY_PER_TICK);
        this.activeLeaching = true;

        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        this.maxProgress = scaleDuration(difficulty, recipe.getProcessingTime());
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            try (Transaction tx = Transaction.openOuter()) {
                long oreTaken = oreSlot.extract(oreSlot.getResource(), oreSlot.getComponents(), 1L, tx);
                long fluidTaken = tank.extract(fluid, net.minecraft.core.component.DataComponentPatch.EMPTY, recipe.getFluidAmountDroplets(), tx);
                if (oreTaken == 1L && fluidTaken == recipe.getFluidAmountDroplets()) {
                    this.itemStorage().slot(PRIMARY_OUTPUT_SLOT).insert(primary.getItem(), primary.getComponentsPatch(), primary.getCount(), tx);
                    if (!byproduct.isEmpty() && (recipe.getByproductChance() >= 1.0F || level.random.nextFloat() < recipe.getByproductChance())) {
                        this.itemStorage().slot(BYPRODUCT_OUTPUT_SLOT).insert(byproduct.getItem(), byproduct.getComponentsPatch(), byproduct.getCount(), tx);
                    }
                    tx.commit();
                }
            }
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.55F, 1.15F);
            this.setChanged();
            this.syncToClients();
        }
        return GCMachineStatuses.LEACHING;
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        if (this.isAssembling()) return;
        switch (action) {
            case IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE -> {
                this.agitatorEnabled = !this.agitatorEnabled;
                if (this.level != null) {
                    this.level.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F, this.agitatorEnabled ? 1.2F : 0.8F);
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
        if (ZONE_DRAIN_VALVE.equals(zone.id())) {
            if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
                this.handleIndustrialControl(sp, IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_ORE_HOPPER.equals(zone.id())) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                if (!player.level().isClientSide) {
                    long inserted = this.itemStorage().slot(ORE_INPUT_SLOT).insert(held.getItem(), held.getComponentsPatch(), 1);
                    if (inserted > 0) {
                        if (!player.isCreative()) held.shrink(1);
                        this.setChanged();
                        this.syncToClients();
                        return InteractionResult.CONSUME;
                    }
                }
                return InteractionResult.sidedSuccess(player.level().isClientSide);
            } else {
                ItemResourceSlot primary = this.itemStorage().slot(PRIMARY_OUTPUT_SLOT);
                if (!primary.isEmpty()) {
                    if (!player.level().isClientSide) {
                        ItemStack taken = this.snapshotSlot(PRIMARY_OUTPUT_SLOT);
                        primary.extract(primary.getAmount());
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
        int acidPct = Math.round(this.clientAcidFill * 100.0F);
        return new VisorTelemetry(
                "block.galacticraft.chemical_leaching_plant",
                this.activeLeaching,
                this.isAssembling(),
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                320,
                "REAGENT " + acidPct + "%",
                this.agitatorEnabled ? "AGITATING" : "STANDBY",
                aimedZone != null ? aimedZone.labelKey() : null,
                aimedZone != null ? aimedZone.actionHintKey() : null
        );
    }

    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return Math.max(1, this.maxProgress); }
    public boolean isAgitatorEnabled() { return this.agitatorEnabled; }
    public boolean isActiveLeaching() { return this.activeLeaching; }
    public @NotNull ItemStack getClientOreStack() { return this.clientOreStack; }
    public float getClientAcidFill() { return this.clientAcidFill; }
    public boolean isClientSulfuric() { return this.clientIsSulfuric; }

    @Override
    protected int computeDisplayInventoryHash() {
        int h = hashSlot(this.itemStorage().slot(ORE_INPUT_SLOT));
        h = 31 * h + (int) (this.fluidStorage().slot(ACID_TANK).getAmount() / FluidUtil.MILLIBUCKET);
        h = 31 * h + (this.activeLeaching ? 1 : 0);
        return h;
    }

    @Override
    protected void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("AgitOn", this.agitatorEnabled);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
        tag.putBoolean("ActLeach", this.activeLeaching);
        FluidResourceSlot tank = this.fluidStorage().slot(ACID_TANK);
        tag.putFloat("AcidFill", (float) tank.getAmount() / (float) ACID_TANK_CAPACITY);
        tag.putBoolean("IsAcid", !tank.isEmpty() && tank.getResource() == GCFluids.SULFURIC_ACID);
        tag.put("DispOre", this.snapshotSlot(ORE_INPUT_SLOT).saveOptional(registries));
    }

    @Override
    protected void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        if (tag.contains("AgitOn", Tag.TAG_BYTE)) this.agitatorEnabled = tag.getBoolean("AgitOn");
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
        if (tag.contains("ActLeach", Tag.TAG_BYTE)) this.activeLeaching = tag.getBoolean("ActLeach");
        if (tag.contains("AcidFill", Tag.TAG_FLOAT)) this.clientAcidFill = tag.getFloat("AcidFill");
        if (tag.contains("IsAcid", Tag.TAG_BYTE)) this.clientIsSulfuric = tag.getBoolean("IsAcid");
        if (tag.contains("DispOre", Tag.TAG_COMPOUND)) this.clientOreStack = ItemStack.parseOptional(registries, tag.getCompound("DispOre"));
    }

    @Override
    protected void playMenuOpenSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.COPPER_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.50F, 1.05F);
    }

    @Override
    protected void playMenuCloseSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.50F, 0.95F);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("AgitOn", this.agitatorEnabled);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("AgitOn", Tag.TAG_BYTE)) this.agitatorEnabled = tag.getBoolean("AgitOn");
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
    }
}
