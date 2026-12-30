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
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.alloy.AlloyRegistry;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.recipe.MetallurgicInfusingRecipe;
import dev.galacticraft.mod.screen.VacuumMetallurgicInfuserMenu;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code 3x2x2} IE Multiblock Vacuum Metallurgical Infuser.
 *
 * <p>Handles all T3-T4 reactive aerospace superalloys ({@code titanium}, {@code niobium}, {@code palladium},
 * {@code magnesium}, {@code lonsdaleite}, {@code superionic_ice}), noble dopants, and {@link AlloyFormulation.Treatment#REFRACTORY}
 * heat treatment under active vacuum ({@code <= 5 Pa}), while remaining 100% compatible with datapack
 * {@link MetallurgicInfusingRecipe}s (e.g., {@code superconducting_coil}).
 */
public class VacuumMetallurgicInfuserBlockEntity extends AbstractIndustrialMultiblockBlockEntity {
    public static final String INFUSION_CARBON = "carbon";
    public static final String INFUSION_NIOBIUM_OXIDE = "niobium_oxide";
    public static final String INFUSION_TITANIUM = "titanium";
    public static final String INFUSION_TIN = "tin";

    public static final int CHARGE_SLOT = 0;
    public static final int BASE_A_SLOT = 1;
    public static final int BASE_B_SLOT = 2;
    public static final int DOPANT_SLOT = 3;
    public static final int QUENCH_MEDIA_SLOT = 4;
    public static final int OUTPUT_SLOT = 5;

    // Legacy slot index aliases kept for compatibility with recipe viewers / helpers
    public static final int INFUSION_AGENT_SLOT = DOPANT_SLOT;
    public static final int BASE_METAL_SLOT = BASE_A_SLOT;
    public static final int MAX_INFUSION = 1000;

    public static final int ATMOSPHERIC_PA = 101_325;
    public static final int TARGET_VACUUM_PA = 5;
    public static final long ENERGY_CAPACITY = 60_000L;
    public static final long ENERGY_MAX_INSERT = 3_200L;
    public static final long ENERGY_PER_TICK = 120L;
    public static final int BASE_DURATION_NORMAL = 220; // 11s Normal

    public static final String ZONE_CHAMBER = "chamber";
    public static final String ZONE_VACUUM_VALVE = "vacuum_valve";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    private static final int PORT_COUNT = 3;
    private static final List<MultiblockPortMode> SUPPORTED_MODES = List.of(
            MultiblockPortMode.ENERGY_IN,
            MultiblockPortMode.ITEM_IN,
            MultiblockPortMode.ITEM_OUT,
            MultiblockPortMode.ITEM_BOTH,
            MultiblockPortMode.DISABLED
    );
    private static final int DEFAULT_PORT_MODES = buildDefaultPortModes();

    private static int buildDefaultPortModes() {
        int packed = 0;
        packed = MultiblockPortMode.packMode(packed, 1, MultiblockPortMode.ENERGY_IN);
        packed = MultiblockPortMode.packMode(packed, 2, MultiblockPortMode.ITEM_IN);
        packed = MultiblockPortMode.packMode(packed, 3, MultiblockPortMode.ITEM_OUT);
        return packed;
    }

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_CHAMBER,
                    new AABB(0.25, 0.10, 0.25, 1.75, 1.45, 1.75),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.vacuum_infuser.chamber",
                    "subzone.galacticraft.vacuum_infuser.chamber.hint"
            ),
            new SubZoneDefinition(
                    ZONE_VACUUM_VALVE,
                    new AABB(0.55, 1.50, 0.55, 1.45, 2.00, 1.45),
                    SubZoneDefinition.Role.VALVE,
                    "subzone.galacticraft.vacuum_infuser.valve",
                    "subzone.galacticraft.vacuum_infuser.valve.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(0.05, -0.75, 0.00, 0.72, 0.05, 0.45),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.vacuum_infuser.panel",
                    "subzone.galacticraft.vacuum_infuser.panel.hint"
            )
    );

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(10, 84)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(47, 41),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(71, 41),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(59, 63),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(163, 60),
                    ItemResourceSlot.builder(TransferType.OUTPUT).pos(127, 48)
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_MAX_INSERT, 0)
    );

    private boolean pumpEngaged = true;
    private AlloyFormulation.Ratio ratio = AlloyFormulation.Ratio.R70_30;
    private AlloyFormulation.Treatment treatment = AlloyFormulation.Treatment.REFRACTORY;
    private int vacuumPressurePa = ATMOSPHERIC_PA;
    private int progress = 0;
    private int maxProgress = BASE_DURATION_NORMAL;
    private boolean activeInfusing = false;

    // Client display snapshots
    private ItemStack clientBaseStack = ItemStack.EMPTY;
    private ItemStack clientDopantStack = ItemStack.EMPTY;
    private ItemStack clientOutputStack = ItemStack.EMPTY;

    public VacuumMetallurgicInfuserBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        super(GCBlockEntityTypes.VACUUM_METALLURGIC_INFUSER, pos, state, SPEC, DEFAULT_PORT_MODES);
        // Master IOConfig faces remain ResourceType.NONE; all automation routes through proxy world I/O ports.
    }

    @Override
    public @NotNull ResourceLocation getBlueprintId() {
        return IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID;
    }

    @Override
    protected int getPortCount() {
        return PORT_COUNT;
    }

    @Override
    protected @NotNull IoPortRole getDefaultPortRole(int portNumber) {
        return switch (portNumber) {
            case 1 -> IoPortRole.ENERGY;
            case 2 -> IoPortRole.ITEM_INPUT;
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
        return new VacuumMetallurgicInfuserMenu(syncId, inv, this);
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.tickAssemblyPhase(level, pos, state)) {
            return;
        }
        this.chargeFromSlot(CHARGE_SLOT);
        if (!this.pumpEngaged && this.vacuumPressurePa < ATMOSPHERIC_PA) {
            this.vacuumPressurePa = Math.min(ATMOSPHERIC_PA, this.vacuumPressurePa + 4_500);
        }
        this.tickDisplaySync();
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling()) {
            this.activeInfusing = false;
            return MachineStatuses.IDLE;
        }
        if (!this.pumpEngaged) {
            this.activeInfusing = false;
            this.progress = Math.max(0, this.progress - 2);
            return MachineStatuses.IDLE;
        }

        AlloyRegistry.AlloyMatchResult alloyMatch = this.resolveAlloyMatch();
        RecipeHolder<MetallurgicInfusingRecipe> legacyMatch = alloyMatch == null ? this.findLegacyInfusingRecipe(level) : null;
        if (alloyMatch == null && legacyMatch == null) {
            this.activeInfusing = false;
            this.progress = 0;
            if (this.vacuumPressurePa < ATMOSPHERIC_PA) {
                this.vacuumPressurePa = Math.min(ATMOSPHERIC_PA, this.vacuumPressurePa + 1_200);
            }
            return MachineStatuses.IDLE;
        }

        ItemStack plannedOutput = alloyMatch != null
                ? alloyMatch.buildOutputStack(this.ratio, this.treatment)
                : legacyMatch.value().getResultItem(level.registryAccess()).copy();
        if (!this.itemStorage().slot(OUTPUT_SLOT).canInsert(plannedOutput.getItem(), plannedOutput.getComponentsPatch(), plannedOutput.getCount())) {
            this.activeInfusing = false;
            return MachineStatuses.OUTPUT_FULL;
        }

        boolean hasQuench = this.hasActiveQuenchMedia();
        long energyCost = hasQuench
                ? Math.max(1L, Math.round(ENERGY_PER_TICK * AlloyRegistry.QUENCH_ENERGY_MULTIPLIER))
                : ENERGY_PER_TICK;
        if (!this.energyStorage().canExtract(energyCost)) {
            this.activeInfusing = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        this.energyStorage().extract(energyCost);

        // Stage 1: Evacuate chamber to high vacuum (<= 5 Pa)
        if (this.vacuumPressurePa > TARGET_VACUUM_PA) {
            this.activeInfusing = true;
            this.vacuumPressurePa = Math.max(TARGET_VACUUM_PA, this.vacuumPressurePa - Math.max(4_000, this.vacuumPressurePa / 4));
            return GCMachineStatuses.EVACUATING_CHAMBER;
        }

        // Stage 2: Vacuum induction sintering / infusion
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        int baseTicks = alloyMatch != null ? BASE_DURATION_NORMAL : legacyMatch.value().getProcessingTime();
        int scaled = scaleDuration(difficulty, baseTicks);
        this.maxProgress = hasQuench ? Math.max(20, Math.round(scaled * AlloyRegistry.QUENCH_TIME_MULTIPLIER)) : scaled;
        this.activeInfusing = true;
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            if (alloyMatch != null) {
                this.completeAlloyInfusion(level, pos, alloyMatch, plannedOutput, hasQuench);
            } else {
                this.completeLegacyInfusion(level, pos, legacyMatch.value(), plannedOutput);
            }
        }
        return GCMachineStatuses.INFUSING;
    }

    public @Nullable AlloyRegistry.AlloyMatchResult resolveAlloyMatch() {
        ItemResourceSlot a = this.itemStorage().slot(BASE_A_SLOT);
        ItemResourceSlot b = this.itemStorage().slot(BASE_B_SLOT);
        ItemResourceSlot d = this.itemStorage().slot(DOPANT_SLOT);
        return AlloyRegistry.matchAlloy(
                a.isEmpty() ? null : a.getResource(), a.isEmpty() ? 0 : (int) a.getAmount(),
                b.isEmpty() ? null : b.getResource(), b.isEmpty() ? 0 : (int) b.getAmount(),
                d.isEmpty() ? null : d.getResource(), d.isEmpty() ? 0 : (int) d.getAmount(),
                this.ratio,
                this.treatment,
                AlloyRegistry.MachineTier.VACUUM_INFUSER
        );
    }

    private @Nullable RecipeHolder<MetallurgicInfusingRecipe> findLegacyInfusingRecipe(@NotNull ServerLevel level) {
        ItemResourceSlot baseSlot = this.itemStorage().slot(BASE_A_SLOT);
        ItemResourceSlot dopantSlot = this.itemStorage().slot(DOPANT_SLOT);
        if (baseSlot.isEmpty() || dopantSlot.isEmpty()) {
            return null;
        }
        String agentType = agentTypeForItem(dopantSlot.getResource());
        if (agentType == null) {
            return null;
        }
        ItemStack baseStack = new ItemStack(baseSlot.getResource(), (int) baseSlot.getAmount());
        for (RecipeHolder<MetallurgicInfusingRecipe> holder : level.getRecipeManager().getAllRecipesFor(GCRecipes.METALLURGIC_INFUSING_TYPE)) {
            MetallurgicInfusingRecipe r = holder.value();
            if (r.getInfusionType().equals(agentType) && r.getBaseIngredient().test(baseStack)) {
                return holder;
            }
        }
        return null;
    }

    private void completeAlloyInfusion(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull AlloyRegistry.AlloyMatchResult match,
            @NotNull ItemStack output,
            boolean consumedQuench
    ) {
        if (match.consumeFromA() > 0) this.itemStorage().slot(BASE_A_SLOT).extract(match.consumeFromA());
        if (match.consumeFromB() > 0) this.itemStorage().slot(BASE_B_SLOT).extract(match.consumeFromB());
        if (match.consumeFromDopant() > 0) this.itemStorage().slot(DOPANT_SLOT).extract(match.consumeFromDopant());
        if (consumedQuench) {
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
            this.itemStorage().slot(OUTPUT_SLOT).insert(output.getItem(), output.getComponentsPatch(), output.getCount(), tx);
            tx.commit();
        }
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.55F, 1.3F);
        this.setChanged();
        this.syncToClients();
    }

    private void completeLegacyInfusion(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull MetallurgicInfusingRecipe recipe,
            @NotNull ItemStack output
    ) {
        this.itemStorage().slot(BASE_A_SLOT).extract(1);
        this.itemStorage().slot(DOPANT_SLOT).extract(1);
        try (Transaction tx = Transaction.openOuter()) {
            this.itemStorage().slot(OUTPUT_SLOT).insert(output.getItem(), output.getComponentsPatch(), output.getCount(), tx);
            tx.commit();
        }
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.55F, 1.2F);
        this.setChanged();
        this.syncToClients();
    }

    private boolean hasActiveQuenchMedia() {
        ItemResourceSlot slot = this.itemStorage().slot(QUENCH_MEDIA_SLOT);
        return !slot.isEmpty() && AlloyRegistry.isValidQuenchMedia(slot.getResource());
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        if (this.isAssembling()) {
            return;
        }
        switch (action) {
            case IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE -> {
                this.pumpEngaged = !this.pumpEngaged;
                if (this.level != null) {
                    this.level.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, this.pumpEngaged ? 1.2F : 0.8F);
                }
            }
            case IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A -> this.ratio = this.ratio.next();
            case IndustrialMachineControlPayload.ACTION_CYCLE_MODE_B -> this.treatment = this.treatment.nextVacuumInfuserMode();
            case IndustrialMachineControlPayload.ACTION_CYCLE_IO_PORT -> {
                int portNumber = Math.abs(value);
                this.cyclePortMode(portNumber, value < 0);
                return;
            }
            default -> {
                return;
            }
        }
        this.setChanged();
        this.syncToClients();
    }

    @Override
    public @NotNull List<SubZoneDefinition> getSubZones() {
        return SUB_ZONES;
    }

    @Override
    public @NotNull InteractionResult interactSubZone(@NotNull Player player, @NotNull InteractionHand hand, @NotNull SubZoneDefinition zone, @NotNull BlockHitResult hit) {
        if (this.isAssembling()) {
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_VACUUM_VALVE.equals(zone.id())) {
            if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
                this.handleIndustrialControl(sp, IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_CHAMBER.equals(zone.id())) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()) {
                if (!player.level().isClientSide) {
                    int targetSlot = AlloyRegistry.isCompatibleBaseForMachine(held.getItem(), AlloyRegistry.MachineTier.VACUUM_INFUSER)
                            ? BASE_A_SLOT
                            : (AlloyRegistry.isCompatibleDopant(held.getItem()) ? DOPANT_SLOT : -1);
                    if (targetSlot >= 0) {
                        ItemResourceSlot slot = this.itemStorage().slot(targetSlot);
                        long inserted = slot.insert(held.getItem(), held.getComponentsPatch(), 1);
                        if (inserted > 0) {
                            if (!player.isCreative()) held.shrink(1);
                            this.setChanged();
                            this.syncToClients();
                            return InteractionResult.CONSUME;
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
                        if (!player.addItem(taken)) {
                            player.drop(taken, false);
                        }
                        this.setChanged();
                        this.syncToClients();
                    }
                    return InteractionResult.sidedSuccess(player.level().isClientSide);
                }
            }
        }
        if (!player.level().isClientSide) {
            this.openMachineMenu(player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition aimedZone) {
        int pct = this.maxProgress > 0 ? Math.min(100, (this.progress * 100) / this.maxProgress) : 0;
        String vacText = this.vacuumPressurePa <= TARGET_VACUUM_PA ? "HIGH VAC 5 Pa" : (this.vacuumPressurePa + " Pa");
        return new VisorTelemetry(
                "block.galacticraft.vacuum_metallurgic_infuser",
                this.activeInfusing,
                this.isAssembling(),
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                this.activeInfusing ? 1850 : 295,
                vacText,
                this.ratio.displayLabel() + " · " + this.treatment.getSerializedName().toUpperCase(),
                aimedZone != null ? aimedZone.labelKey() : null,
                aimedZone != null ? aimedZone.actionHintKey() : null
        );
    }

    public boolean isPumpEngaged() { return this.pumpEngaged; }
    public @NotNull AlloyFormulation.Ratio getRatio() { return this.ratio; }
    public @NotNull AlloyFormulation.Treatment getTreatment() { return this.treatment; }
    public int getVacuumPressurePa() { return this.vacuumPressurePa; }
    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return Math.max(1, this.maxProgress); }
    public boolean isActiveInfusing() { return this.activeInfusing; }
    public @NotNull ItemStack getClientBaseStack() { return this.clientBaseStack; }
    public @NotNull ItemStack getClientDopantStack() { return this.clientDopantStack; }
    public @NotNull ItemStack getClientOutputStack() { return this.clientOutputStack; }

    // Legacy static helpers referenced by AerospaceRecipeCatalog
    public static int typeToId(@NotNull String type) {
        return switch (type) {
            case INFUSION_CARBON -> 1;
            case INFUSION_NIOBIUM_OXIDE -> 2;
            case INFUSION_TITANIUM -> 3;
            case INFUSION_TIN -> 4;
            default -> 0;
        };
    }

    public static @NotNull String idToDisplayName(int id) {
        return switch (id) {
            case 1 -> "Carbon";
            case 2 -> "Nb2O5";
            case 3 -> "Titanium";
            case 4 -> "Tin";
            default -> "None";
        };
    }

    public static @NotNull Item representativeAgentItem(@NotNull String type) {
        return switch (type) {
            case INFUSION_CARBON -> GCItems.CARBON_FRAGMENTS;
            case INFUSION_NIOBIUM_OXIDE -> GCItems.NIOBIUM_OXIDE;
            case INFUSION_TITANIUM -> GCItems.TITANIUM_INGOT;
            case INFUSION_TIN -> GCItems.TIN_INGOT;
            default -> Items.COAL;
        };
    }

    private static @Nullable String agentTypeForItem(@NotNull Item item) {
        if (item == Items.COAL || item == Items.CHARCOAL || item == GCItems.CARBON_FRAGMENTS) return INFUSION_CARBON;
        if (item == GCItems.NIOBIUM_OXIDE) return INFUSION_NIOBIUM_OXIDE;
        if (item == GCItems.TITANIUM_INGOT || item == GCItems.TITANIUM_NUGGET) return INFUSION_TITANIUM;
        if (item == GCItems.TIN_INGOT || item == GCItems.TIN_NUGGET) return INFUSION_TIN;
        return null;
    }

    @Override
    protected int computeDisplayInventoryHash() {
        int h = hashSlot(this.itemStorage().slot(BASE_A_SLOT));
        h = 31 * h + hashSlot(this.itemStorage().slot(DOPANT_SLOT));
        h = 31 * h + hashSlot(this.itemStorage().slot(OUTPUT_SLOT));
        h = 31 * h + (this.activeInfusing ? 1 : 0);
        h = 31 * h + (this.vacuumPressurePa / 5000);
        return h;
    }

    @Override
    protected void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("Pump", this.pumpEngaged);
        tag.putInt("Ratio", this.ratio.index());
        tag.putInt("Treat", this.treatment.index());
        tag.putInt("VacPa", this.vacuumPressurePa);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
        tag.putBoolean("ActInf", this.activeInfusing);
        tag.put("DispBase", this.snapshotSlot(BASE_A_SLOT).saveOptional(registries));
        tag.put("DispDop", this.snapshotSlot(DOPANT_SLOT).saveOptional(registries));
        tag.put("DispOut", this.snapshotSlot(OUTPUT_SLOT).saveOptional(registries));
    }

    @Override
    protected void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        if (tag.contains("Pump", Tag.TAG_BYTE)) this.pumpEngaged = tag.getBoolean("Pump");
        if (tag.contains("Ratio", Tag.TAG_INT)) this.ratio = AlloyFormulation.Ratio.byIndex(tag.getInt("Ratio"));
        if (tag.contains("Treat", Tag.TAG_INT)) this.treatment = AlloyFormulation.Treatment.byIndex(tag.getInt("Treat"));
        if (tag.contains("VacPa", Tag.TAG_INT)) this.vacuumPressurePa = Mth.clamp(tag.getInt("VacPa"), 0, ATMOSPHERIC_PA);
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
        if (tag.contains("ActInf", Tag.TAG_BYTE)) this.activeInfusing = tag.getBoolean("ActInf");
        if (tag.contains("DispBase", Tag.TAG_COMPOUND)) this.clientBaseStack = ItemStack.parseOptional(registries, tag.getCompound("DispBase"));
        if (tag.contains("DispDop", Tag.TAG_COMPOUND)) this.clientDopantStack = ItemStack.parseOptional(registries, tag.getCompound("DispDop"));
        if (tag.contains("DispOut", Tag.TAG_COMPOUND)) this.clientOutputStack = ItemStack.parseOptional(registries, tag.getCompound("DispOut"));
    }

    @Override
    protected void playMenuOpenSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.38F, 1.45F);
        level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.16F, 1.85F);
    }

    @Override
    protected void playMenuCloseSound(@NotNull ServerLevel level) {
        level.playSound(null, this.worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.38F, 1.25F);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Pump", this.pumpEngaged);
        tag.putInt("Ratio", this.ratio.index());
        tag.putInt("Treat", this.treatment.index());
        tag.putInt("VacPa", this.vacuumPressurePa);
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Pump", Tag.TAG_BYTE)) this.pumpEngaged = tag.getBoolean("Pump");
        if (tag.contains("Ratio", Tag.TAG_INT)) this.ratio = AlloyFormulation.Ratio.byIndex(tag.getInt("Ratio"));
        if (tag.contains("Treat", Tag.TAG_INT)) this.treatment = AlloyFormulation.Treatment.byIndex(tag.getInt("Treat"));
        if (tag.contains("VacPa", Tag.TAG_INT)) this.vacuumPressurePa = Mth.clamp(tag.getInt("VacPa"), 0, ATMOSPHERIC_PA);
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
    }
}
