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
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.recipe.SabatierRecipe;
import dev.galacticraft.mod.screen.SabatierChemicalReactorMenu;
import dev.galacticraft.mod.util.FluidUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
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
 * {@code 3x2x2} IE Multiblock Sabatier Chemical Reactor ({@code CHEMISTRY_CORE}).
 *
 * <p>Performs catalytic ISRU propellant synthesis ({@code CO2 + H2 -> LCH4 + H2O},
 * {@code N2 + H2 -> N2H4}, {@code N2/NO2 + O2/LOX -> N2O4}, {@code H2O + HgS -> H2SO4},
 * {@code Xe + LOX -> LXe + O2}, and solid {@code SRB} composite grain casting from
 * Sulfur/Polymer Resin + Oxidizer) with non-consumed Niobium/Palladium catalyst bed.
 */
public class SabatierChemicalReactorBlockEntity extends AbstractIndustrialMultiblockBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int REAGENT_A_CANISTER_SLOT = 1;
    public static final int REAGENT_B_CANISTER_SLOT = 2;
    public static final int CATALYST_SLOT = 3;
    public static final int SOLID_REAGENT_SLOT = 4;
    public static final int PRODUCT_A_CANISTER_SLOT = 5;
    public static final int PRODUCT_B_CANISTER_SLOT = 6;
    public static final int SOLID_PRODUCT_SLOT = 7;

    public static final int REAGENT_A_TANK = 0;
    public static final int REAGENT_B_TANK = 1;
    public static final int PRODUCT_A_TANK = 2;
    public static final int PRODUCT_B_TANK = 3;

    public static final long ENERGY_CAPACITY = 60_000L;
    public static final long ENERGY_CONSUMPTION = 110L;
    public static final long TANK_CAPACITY = FluidUtil.bucketsToDroplets(16);

    public static final int AMBIENT_TEMP_C = 20;
    public static final int CATALYST_NONE = 0;
    public static final int CATALYST_NIOBIUM = 1;
    public static final int CATALYST_PALLADIUM = 2;

    public static final int REACTION_NONE = 0;
    public static final int REACTION_METHALOX = 1;
    public static final int REACTION_HYDRAZINE = 2;
    public static final int REACTION_SULFURIC = 3;
    public static final int REACTION_XENON = 4;
    public static final int REACTION_N2O4 = 5;
    public static final int REACTION_SRB_GRAIN = 6;

    public static final String ZONE_VESSEL = "reactor_vessel";
    public static final String ZONE_CATALYST_BED = "catalyst_bed";
    public static final String ZONE_REAGENT_VALVES = "reagent_valves";
    public static final String ZONE_REACTION_BUTTON = "reaction_button";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    private static final int PORT_COUNT = 5;
    private static final List<MultiblockPortMode> SUPPORTED_MODES = List.of(
            MultiblockPortMode.FLUID_IN,
            MultiblockPortMode.FLUID_OUT,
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
        packed = MultiblockPortMode.packMode(packed, 2, MultiblockPortMode.FLUID_OUT);
        packed = MultiblockPortMode.packMode(packed, 3, MultiblockPortMode.ENERGY_IN);
        packed = MultiblockPortMode.packMode(packed, 4, MultiblockPortMode.ITEM_IN);
        packed = MultiblockPortMode.packMode(packed, 5, MultiblockPortMode.ITEM_OUT);
        return packed;
    }

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_VESSEL,
                    new AABB(0.05, 0.78, 0.48, 0.95, 1.94, 1.56),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.sabatier.vessel",
                    "subzone.galacticraft.sabatier.vessel.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CATALYST_BED,
                    new AABB(0.20, 0.92, 0.36, 0.80, 1.66, 0.65),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.sabatier.catalyst",
                    "subzone.galacticraft.sabatier.catalyst.hint"
            ),
            new SubZoneDefinition(
                    ZONE_REAGENT_VALVES,
                    new AABB(1.02, 0.20, 0.04, 1.96, 1.88, 0.88),
                    SubZoneDefinition.Role.VALVE,
                    "subzone.galacticraft.sabatier.valves",
                    "subzone.galacticraft.sabatier.valves.hint"
            ),
            new SubZoneDefinition(
                    ZONE_REACTION_BUTTON,
                    new AABB(-0.05, 0.26, 0.00, 0.23, 0.66, 0.34),
                    SubZoneDefinition.Role.LEVER,
                    "subzone.galacticraft.sabatier.button",
                    "subzone.galacticraft.sabatier.button.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(0.22, 0.18, 0.00, 0.82, 0.64, 0.42),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.sabatier.panel",
                    "subzone.galacticraft.sabatier.panel.hint"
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
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(50, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(50, 108)
                            .capacity(1)
                            .filter((item, components) -> item == GCItems.NIOBIUM_INGOT || item == GCItems.PALLADIUM_INGOT),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(30, 108)
                            .filter((item, components) -> item == GCBlocks.MERCURY_SULFIDE_ORE.asItem()
                                    || item == GCItems.SULFUR
                                    || item == GCItems.POLYMER_RESIN),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(182, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(202, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.OUTPUT)
                            .pos(182, 108)
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_CONSUMPTION * 4, 0),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT).pos(30, 22).height(54).capacity(TANK_CAPACITY),
                    FluidResourceSlot.builder(TransferType.INPUT).pos(50, 22).height(54).capacity(TANK_CAPACITY),
                    FluidResourceSlot.builder(TransferType.OUTPUT).pos(182, 22).height(54).capacity(TANK_CAPACITY),
                    FluidResourceSlot.builder(TransferType.OUTPUT).pos(202, 22).height(54).capacity(TANK_CAPACITY)
            )
    );

    private static final long RECIPE_CACHE_TTL_TICKS = 200L;

    private final RecipeManager.CachedCheck<SabatierRecipe.Input, SabatierRecipe> quickCheck =
            RecipeManager.createCheck(GCRecipes.SABATIER_TYPE);

    private boolean reactorEnabled = true;
    private @Nullable Fluid cachedFluidA;
    private @Nullable Fluid cachedFluidB;
    private @Nullable Item cachedSolidItem;
    private @Nullable Item cachedCatalystItem;
    private long cachedFailedAmtA = -1L;
    private long cachedFailedAmtB = -1L;
    private @Nullable SabatierRecipe cachedRecipe;
    private boolean cachedDirectOrder = true;
    private long cachedRecipeTick = Long.MIN_VALUE;

    private int progress = 0;
    private int maxProgress = 40;
    private int temperatureC = AMBIENT_TEMP_C;
    private int targetTempC = 350;
    private int activeReactionId = REACTION_NONE;
    private int catalystTier = CATALYST_NONE;

    private float clientReagentFill = 0.0F;
    private float clientReagentBFill = 0.0F;
    private float clientProductFill = 0.0F;
    private float clientProductBFill = 0.0F;
    private String clientReagentAFluid = "";
    private String clientReagentBFluid = "";
    private String clientProductAFluid = "";
    private String clientProductBFluid = "";

    public SabatierChemicalReactorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.SABATIER_CHEMICAL_REACTOR, pos, state, SPEC, DEFAULT_PORT_MODES);
    }

    @Override
    public @NotNull ResourceLocation getBlueprintId() {
        return IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID;
    }

    @Override
    protected int getPortCount() {
        return PORT_COUNT;
    }

    @Override
    protected @NotNull IoPortRole getDefaultPortRole(int portNumber) {
        return switch (portNumber) {
            case 1, 2 -> IoPortRole.FLUID;
            case 3 -> IoPortRole.ENERGY;
            case 4 -> IoPortRole.ITEM_INPUT;
            default -> IoPortRole.ITEM_OUTPUT;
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
        return this.fluidStorage().getExposedStorage(flow);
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
            return InteractionResult.PASS;
        }
        if (ZONE_CONTROL_PANEL.equals(zone.id())) {
            if (!player.level().isClientSide) {
                this.openMachineMenu(player);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_REACTION_BUTTON.equals(zone.id())) {
            if (player.level() instanceof ServerLevel serverLevel) {
                this.reactorEnabled = !this.reactorEnabled;
                serverLevel.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.8F,
                        this.reactorEnabled ? 1.2F : 0.78F);
                this.setChanged();
                this.syncToClients();
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_CATALYST_BED.equals(zone.id())) {
            if (player.level() instanceof ServerLevel serverLevel) {
                ItemResourceSlot catSlot = this.itemStorage().slot(CATALYST_SLOT);
                ItemStack held = player.getItemInHand(hand);
                if (!held.isEmpty() && (held.is(GCItems.NIOBIUM_INGOT) || held.is(GCItems.PALLADIUM_INGOT))) {
                    ItemStack prev = (!catSlot.isEmpty() && catSlot.getResource() != null)
                            ? new ItemStack(catSlot.getResource(), (int) catSlot.getAmount())
                            : ItemStack.EMPTY;
                    catSlot.set(held.getItem(), 1);
                    if (!player.isCreative()) {
                        held.shrink(1);
                    }
                    if (!prev.isEmpty()) {
                        player.getInventory().placeItemBackInInventory(prev);
                    }
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.45F, 1.35F);
                    this.setChanged();
                    this.syncToClients();
                    return InteractionResult.SUCCESS;
                } else if (held.isEmpty() && !catSlot.isEmpty() && catSlot.getResource() != null) {
                    ItemStack extracted = new ItemStack(catSlot.getResource(), (int) catSlot.getAmount());
                    catSlot.set(null, 0);
                    player.getInventory().placeItemBackInInventory(extracted);
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7F, 1.0F);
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
            this.reactorEnabled = !this.reactorEnabled;
            this.setChanged();
            this.syncToClients();
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
        } else if (action == IndustrialMachineControlPayload.ACTION_CYCLE_IO_PORT) {
            this.cyclePortMode(Math.abs(value), value < 0);
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        if (this.tickAssemblyPhase(level, pos, state)) {
            return;
        }
        this.chargeFromSlot(CHARGE_SLOT);
        this.takeFluidFromSlot(REAGENT_A_CANISTER_SLOT, REAGENT_A_TANK, null);
        this.takeFluidFromSlot(REAGENT_B_CANISTER_SLOT, REAGENT_B_TANK, null);
        this.drainFluidToSlot(PRODUCT_A_CANISTER_SLOT, PRODUCT_A_TANK);
        this.drainFluidToSlot(PRODUCT_B_CANISTER_SLOT, PRODUCT_B_TANK);
        this.tickDisplaySync();
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling() || !this.reactorEnabled) {
            this.coolDown();
            this.activeReactionId = REACTION_NONE;
            return MachineStatuses.IDLE;
        }

        ItemResourceSlot catSlot = this.itemStorage().slot(CATALYST_SLOT);
        Item catItem = (!catSlot.isEmpty() && catSlot.getResource() != null) ? catSlot.getResource() : null;
        if (catItem == GCItems.PALLADIUM_INGOT) {
            this.catalystTier = CATALYST_PALLADIUM;
        } else if (catItem == GCItems.NIOBIUM_INGOT) {
            this.catalystTier = CATALYST_NIOBIUM;
        } else {
            this.catalystTier = CATALYST_NONE;
            this.activeReactionId = REACTION_NONE;
            this.progress = 0;
            this.coolDown();
            return GCMachineStatuses.MISSING_CATALYST;
        }

        FluidResourceSlot tankA = this.fluidStorage().slot(REAGENT_A_TANK);
        FluidResourceSlot tankB = this.fluidStorage().slot(REAGENT_B_TANK);
        FluidResourceSlot outA = this.fluidStorage().slot(PRODUCT_A_TANK);
        FluidResourceSlot outB = this.fluidStorage().slot(PRODUCT_B_TANK);
        ItemResourceSlot solidSlot = this.itemStorage().slot(SOLID_REAGENT_SLOT);
        ItemResourceSlot solidOutSlot = this.itemStorage().slot(SOLID_PRODUCT_SLOT);

        Fluid fluidA = (!tankA.isEmpty() && tankA.getResource() != null) ? tankA.getResource() : Fluids.EMPTY;
        Fluid fluidB = (!tankB.isEmpty() && tankB.getResource() != null) ? tankB.getResource() : Fluids.EMPTY;
        long amtA = tankA.getAmount();
        long amtB = tankB.getAmount();
        Item solidItem = (!solidSlot.isEmpty() && solidSlot.getResource() != null) ? solidSlot.getResource() : null;

        // 1) Check built-in SRB Solid Composite Propellant Grain casting (Sulfur/Polymer + LOX/N2O4 -> SRB Grain)
        if (solidItem == GCItems.SULFUR || solidItem == GCItems.POLYMER_RESIN) {
            long reqOx = 250L * FluidUtil.MILLIBUCKET;
            FluidResourceSlot oxTank = null;
            Fluid oxFluid = Fluids.EMPTY;
            if ((fluidA == GCFluids.LIQUID_OXYGEN || fluidA == GCFluids.LIQUID_N2O4) && amtA >= reqOx) {
                oxTank = tankA;
                oxFluid = fluidA;
            } else if ((fluidB == GCFluids.LIQUID_OXYGEN || fluidB == GCFluids.LIQUID_N2O4) && amtB >= reqOx) {
                oxTank = tankB;
                oxFluid = fluidB;
            }
            if (oxTank != null) {
                if (!solidOutSlot.canInsert(GCItems.SRB_PROPELLANT_GRAIN)) {
                    this.coolDown();
                    return GCMachineStatuses.GAS_TANK_FULL;
                }
                if (!this.energyStorage().canExtract(ENERGY_CONSUMPTION)) {
                    this.coolDown();
                    return MachineStatuses.NOT_ENOUGH_ENERGY;
                }
                this.energyStorage().extract(ENERGY_CONSUMPTION);
                this.activeReactionId = REACTION_SRB_GRAIN;
                this.targetTempC = 280;
                int heatRate = this.catalystTier == CATALYST_PALLADIUM ? 22 : 15;
                if (this.temperatureC < this.targetTempC) {
                    this.temperatureC = Math.min(this.targetTempC, this.temperatureC + heatRate);
                    return GCMachineStatuses.HEATING_CATALYST;
                }
                this.maxProgress = this.catalystTier == CATALYST_PALLADIUM ? 26 : 40;
                this.progress++;
                if (this.progress < this.maxProgress) {
                    return GCMachineStatuses.SYNTHESIZING;
                }
                try (Transaction tx = Transaction.openOuter()) {
                    boolean tookSolid = solidSlot.extract(solidItem, DataComponentPatch.EMPTY, 1L, tx) == 1L;
                    boolean tookOx = oxTank.extract(oxFluid, DataComponentPatch.EMPTY, reqOx, tx) == reqOx;
                    boolean putGrain = solidOutSlot.insert(GCItems.SRB_PROPELLANT_GRAIN, DataComponentPatch.EMPTY, 1L, tx) == 1L;
                    if (tookSolid && tookOx && putGrain) {
                        tx.commit();
                        this.progress = 0;
                        return GCMachineStatuses.SYNTHESIZING;
                    }
                }
                this.progress = 0;
                return GCMachineStatuses.GAS_TANK_FULL;
            }
        }

        // 2) Standard SabatierRecipe fluid reactions (Methalox, Hydrazine, N2O4, Sulfuric Acid, Xenon)
        SabatierRecipe recipe = this.resolveSabatierRecipe(level, fluidA, amtA, fluidB, amtB, solidItem, catItem);
        if (recipe == null) {
            this.activeReactionId = REACTION_NONE;
            this.progress = 0;
            this.coolDown();
            return GCMachineStatuses.MISSING_FEEDSTOCK;
        }

        Fluid prodA = recipe.getProductA();
        long prodADroplets = recipe.getProductADroplets();
        Fluid prodB = recipe.getProductB();
        long prodBDroplets = recipe.getProductBDroplets();

        boolean spaceA = outA.tryInsert(prodA, prodADroplets) == prodADroplets;
        boolean spaceB = prodBDroplets <= 0L || prodB == Fluids.EMPTY || outB.tryInsert(prodB, prodBDroplets) == prodBDroplets;
        if (!spaceA || !spaceB) {
            this.coolDown();
            return GCMachineStatuses.GAS_TANK_FULL;
        }

        long energyCost = Math.max(1L, recipe.getEnergyPerTick());
        if (!this.energyStorage().canExtract(energyCost)) {
            this.coolDown();
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        this.energyStorage().extract(energyCost);
        this.targetTempC = Math.max(100, recipe.getTargetTempC());
        this.activeReactionId = classifyReaction(prodA);

        int heatRate = this.catalystTier == CATALYST_PALLADIUM ? 22 : 15;
        if (this.temperatureC < this.targetTempC) {
            this.temperatureC = Math.min(this.targetTempC, this.temperatureC + heatRate);
            return GCMachineStatuses.HEATING_CATALYST;
        }

        int baseTicks = Math.max(1, recipe.getProcessingTime());
        this.maxProgress = this.catalystTier == CATALYST_PALLADIUM ? Math.max(1, (baseTicks * 2) / 3) : baseTicks;
        this.progress++;
        if (this.progress < this.maxProgress) {
            return GCMachineStatuses.SYNTHESIZING;
        }

        try (Transaction tx = Transaction.openOuter()) {
            Fluid reqA = recipe.getReagentA();
            long reqADroplets = recipe.getReagentADroplets();
            Fluid reqB = recipe.getReagentB();
            long reqBDroplets = recipe.getReagentBDroplets();

            boolean tookA;
            boolean tookB = true;
            if (this.cachedDirectOrder) {
                tookA = tankA.extract(reqA, DataComponentPatch.EMPTY, reqADroplets, tx) == reqADroplets;
                if (reqBDroplets > 0L && reqB != Fluids.EMPTY) {
                    tookB = tankB.extract(reqB, DataComponentPatch.EMPTY, reqBDroplets, tx) == reqBDroplets;
                }
            } else {
                tookA = tankB.extract(reqA, DataComponentPatch.EMPTY, reqADroplets, tx) == reqADroplets;
                if (reqBDroplets > 0L && reqB != Fluids.EMPTY) {
                    tookB = tankA.extract(reqB, DataComponentPatch.EMPTY, reqBDroplets, tx) == reqBDroplets;
                }
            }

            boolean tookSolid = true;
            if (!recipe.getSolidReagent().isEmpty()) {
                tookSolid = solidItem != null && solidSlot.extract(solidItem, DataComponentPatch.EMPTY, 1L, tx) == 1L;
            }

            if (!tookA || !tookB || !tookSolid) {
                this.progress = 0;
                return GCMachineStatuses.MISSING_FEEDSTOCK;
            }

            long insA = outA.insert(prodA, DataComponentPatch.EMPTY, prodADroplets, tx);
            long insB = (prodBDroplets > 0L && prodB != Fluids.EMPTY)
                    ? outB.insert(prodB, DataComponentPatch.EMPTY, prodBDroplets, tx)
                    : 0L;

            if (insA == prodADroplets && insB == prodBDroplets) {
                tx.commit();
                this.progress = 0;
                return GCMachineStatuses.SYNTHESIZING;
            }
        }

        this.progress = 0;
        return GCMachineStatuses.GAS_TANK_FULL;
    }

    private @Nullable SabatierRecipe resolveSabatierRecipe(
            ServerLevel level,
            Fluid fluidA,
            long amtA,
            Fluid fluidB,
            long amtB,
            @Nullable Item solidItem,
            @Nullable Item catalystItem
    ) {
        long gameTime = level.getGameTime();
        boolean cacheFresh = (gameTime - this.cachedRecipeTick) < RECIPE_CACHE_TTL_TICKS;
        if (cacheFresh
                && fluidA == this.cachedFluidA
                && fluidB == this.cachedFluidB
                && solidItem == this.cachedSolidItem
                && catalystItem == this.cachedCatalystItem) {
            if (this.cachedRecipe != null) {
                SabatierRecipe.Input checkIn = new SabatierRecipe.Input(
                        fluidA, amtA, fluidB, amtB,
                        solidItem != null ? new ItemStack(solidItem) : ItemStack.EMPTY,
                        catalystItem != null ? new ItemStack(catalystItem) : ItemStack.EMPTY
                );
                if (this.cachedRecipe.matches(checkIn, level)) {
                    this.cachedDirectOrder = this.cachedRecipe.matchesDirect(checkIn);
                    return this.cachedRecipe;
                }
            } else if (amtA <= this.cachedFailedAmtA && amtB <= this.cachedFailedAmtB) {
                return null;
            }
        }

        SabatierRecipe.Input input = new SabatierRecipe.Input(
                fluidA, amtA, fluidB, amtB,
                solidItem != null ? new ItemStack(solidItem) : ItemStack.EMPTY,
                catalystItem != null ? new ItemStack(catalystItem) : ItemStack.EMPTY
        );
        Optional<RecipeHolder<SabatierRecipe>> found = this.quickCheck.getRecipeFor(input, level);
        this.cachedFluidA = fluidA;
        this.cachedFluidB = fluidB;
        this.cachedSolidItem = solidItem;
        this.cachedCatalystItem = catalystItem;
        this.cachedRecipeTick = gameTime;

        if (found.isPresent()) {
            this.cachedRecipe = found.get().value();
            this.cachedDirectOrder = this.cachedRecipe.matchesDirect(input);
            this.cachedFailedAmtA = -1L;
            this.cachedFailedAmtB = -1L;
            return this.cachedRecipe;
        }

        this.cachedRecipe = null;
        this.cachedFailedAmtA = amtA;
        this.cachedFailedAmtB = amtB;
        return null;
    }

    private void coolDown() {
        if (this.temperatureC > AMBIENT_TEMP_C) {
            this.temperatureC = Math.max(AMBIENT_TEMP_C, this.temperatureC - 5);
        }
    }

    private static int classifyReaction(Fluid productA) {
        if (productA == GCFluids.LIQUID_METHANE) return REACTION_METHALOX;
        if (productA == GCFluids.MONOPROPELLANT) return REACTION_HYDRAZINE;
        if (productA == GCFluids.SULFURIC_ACID) return REACTION_SULFURIC;
        if (productA == GCFluids.LIQUID_XENON) return REACTION_XENON;
        if (productA == GCFluids.LIQUID_N2O4) return REACTION_N2O4;
        return REACTION_NONE;
    }

    public boolean isReactorEnabled() {
        return this.reactorEnabled;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return this.maxProgress;
    }

    public int getTemperatureC() {
        return this.temperatureC;
    }

    public void setTemperatureC(int temperatureC) {
        this.temperatureC = Math.max(AMBIENT_TEMP_C, temperatureC);
    }

    public int getTargetTempC() {
        return this.targetTempC;
    }

    public int getActiveReactionId() {
        return this.activeReactionId;
    }

    public int getCatalystTier() {
        return this.catalystTier;
    }

    public float getClientReagentFill() {
        return this.clientReagentFill;
    }

    public float getClientReagentBFill() {
        return this.clientReagentBFill;
    }

    public float getClientProductFill() {
        return this.clientProductFill;
    }

    public float getClientProductBFill() {
        return this.clientProductBFill;
    }

    public @NotNull String getClientReagentAFluid() {
        return this.clientReagentAFluid;
    }

    public @NotNull String getClientReagentBFluid() {
        return this.clientReagentBFluid;
    }

    public @NotNull String getClientProductAFluid() {
        return this.clientProductAFluid;
    }

    public @NotNull String getClientProductBFluid() {
        return this.clientProductBFluid;
    }

    private static @NotNull String fluidPathOf(@NotNull FluidResourceSlot slot) {
        if (slot.isEmpty() || slot.getResource() == null || slot.getResource() == Fluids.EMPTY) {
            return "";
        }
        return BuiltInRegistries.FLUID.getKey(slot.getResource()).getPath();
    }

    @Override
    protected int computeDisplayInventoryHash() {
        int h = this.activeReactionId;
        h = 31 * h + (this.reactorEnabled ? 1 : 0);
        h = 31 * h + this.catalystTier;
        h = 31 * h + (this.temperatureC / 15);
        for (int i = REAGENT_A_TANK; i <= PRODUCT_B_TANK; i++) {
            FluidResourceSlot s = this.fluidStorage().slot(i);
            h = 31 * h + (int) (s.getAmount() / 2000L);
            h = 31 * h + (s.getResource() != null ? System.identityHashCode(s.getResource()) : 0);
        }
        h = 31 * h + this.packedPortModes;
        return h;
    }

    @Override
    protected void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("SabEnabled", this.reactorEnabled);
        tag.putInt("SabReact", this.activeReactionId);
        tag.putInt("SabCat", this.catalystTier);
        tag.putInt("SabTemp", this.temperatureC);
        FluidResourceSlot ra = this.fluidStorage().slot(REAGENT_A_TANK);
        FluidResourceSlot rb = this.fluidStorage().slot(REAGENT_B_TANK);
        FluidResourceSlot pa = this.fluidStorage().slot(PRODUCT_A_TANK);
        FluidResourceSlot pb = this.fluidStorage().slot(PRODUCT_B_TANK);
        tag.putFloat("RFill", ra.getCapacity() > 0L ? (float) ra.getAmount() / (float) ra.getCapacity() : 0.0F);
        tag.putFloat("RBFill", rb.getCapacity() > 0L ? (float) rb.getAmount() / (float) rb.getCapacity() : 0.0F);
        tag.putFloat("PFill", pa.getCapacity() > 0L ? (float) pa.getAmount() / (float) pa.getCapacity() : 0.0F);
        tag.putFloat("PBFill", pb.getCapacity() > 0L ? (float) pb.getAmount() / (float) pb.getCapacity() : 0.0F);
        tag.putString("RAFl", fluidPathOf(ra));
        tag.putString("RBFl", fluidPathOf(rb));
        tag.putString("PAFl", fluidPathOf(pa));
        tag.putString("PBFl", fluidPathOf(pb));
    }

    @Override
    protected void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        this.reactorEnabled = !tag.contains("SabEnabled") || tag.getBoolean("SabEnabled");
        this.activeReactionId = tag.getInt("SabReact");
        this.catalystTier = tag.getInt("SabCat");
        this.temperatureC = tag.contains("SabTemp") ? tag.getInt("SabTemp") : AMBIENT_TEMP_C;
        this.clientReagentFill = tag.getFloat("RFill");
        this.clientReagentBFill = tag.getFloat("RBFill");
        this.clientProductFill = tag.getFloat("PFill");
        this.clientProductBFill = tag.getFloat("PBFill");
        this.clientReagentAFluid = tag.getString("RAFl");
        this.clientReagentBFluid = tag.getString("RBFl");
        this.clientProductAFluid = tag.getString("PAFl");
        this.clientProductBFluid = tag.getString("PBFl");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putBoolean("ReactorEnabled", this.reactorEnabled);
        tag.putInt("Progress", this.progress);
        tag.putInt("MaxProgress", this.maxProgress);
        tag.putInt("TemperatureC", this.temperatureC);
        tag.putInt("TargetTempC", this.targetTempC);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.reactorEnabled = !tag.contains("ReactorEnabled") || tag.getBoolean("ReactorEnabled");
        this.progress = Math.max(0, tag.getInt("Progress"));
        this.maxProgress = Math.max(1, tag.getInt("MaxProgress"));
        this.temperatureC = tag.contains("TemperatureC") ? tag.getInt("TemperatureC") : AMBIENT_TEMP_C;
        this.targetTempC = tag.contains("TargetTempC") ? tag.getInt("TargetTempC") : 350;
    }

    @Override
    protected @NotNull MachineMenu<?> createMultiblockMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new SabatierChemicalReactorMenu(syncId, (ServerPlayer) player, this);
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition zone) {
        int pct = this.maxProgress > 0 ? Math.min(100, (this.progress * 100) / this.maxProgress) : 0;
        String cat = this.catalystTier == CATALYST_PALLADIUM ? "CAT: Pd (1.5x)"
                : (this.catalystTier == CATALYST_NIOBIUM ? "CAT: Nb (1.0x)" : "CAT: NONE");
        return new VisorTelemetry(
                "block.galacticraft.sabatier_chemical_reactor",
                this.activeReactionId != REACTION_NONE,
                this.isAssembling(),
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                this.temperatureC + 273,
                "BED " + this.temperatureC + " C | OUT " + Math.round(this.clientProductFill * 100.0F) + "%",
                cat,
                zone != null ? zone.labelKey() : null,
                zone != null ? zone.actionHintKey() : null
        );
    }
}
