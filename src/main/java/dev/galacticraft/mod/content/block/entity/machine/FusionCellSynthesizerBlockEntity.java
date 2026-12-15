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
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.recipe.FusionCellRecipe;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.screen.FusionCellSynthesizerMenu;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Era 6 high-energy magnetic containment synthesizer that produces sealed fusion power cells
 * (such as {@code HELIUM3_FUSION_CELL}) from cryogenic fuel cores, superconducting coils,
 * and structural containment casings.
 */
public class FusionCellSynthesizerBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int INPUT_SLOT_0 = 1;
    public static final int INPUT_SLOT_1 = 2;
    public static final int INPUT_SLOT_2 = 3;
    public static final int OUTPUT_SLOT = 4;

    public static final int INPUT_START = INPUT_SLOT_0;
    public static final int INPUT_COUNT = 3;

    public static final long ENERGY_CAPACITY = 200_000L;
    public static final long DEFAULT_ENERGY_PER_TICK = 250L;
    public static final long MAX_ENERGY_INPUT = 2_000L;

    private static final long RECIPE_CACHE_TTL_TICKS = 200L;

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 76)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(32, 26),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(32, 48),
                    ItemResourceSlot.builder(TransferType.INPUT)
                            .pos(32, 70),
                    ItemResourceSlot.builder(TransferType.OUTPUT)
                            .pos(200, 48)
            ),
            MachineEnergyStorage.spec(
                    ENERGY_CAPACITY,
                    MAX_ENERGY_INPUT,
                    0
            )
    );

    private final RecipeManager.CachedCheck<FusionCellRecipe.Input, FusionCellRecipe> quickCheck =
            RecipeManager.createCheck(GCRecipes.FUSION_CELL_SYNTHESIS_TYPE);

    private final Item[] cachedInputItems = new Item[INPUT_COUNT];
    private @Nullable FusionCellRecipe cachedRecipe;
    private int @Nullable [] cachedMatchedSlots;
    private long cachedRecipeTick = Long.MIN_VALUE;

    private int progress = 0;
    private int maxProgress = 200;
    private int energyPerTick = (int) DEFAULT_ENERGY_PER_TICK;

    public FusionCellSynthesizerBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.FUSION_CELL_SYNTHESIZER, pos, state, SPEC);
        // Level-safe default 6-face I/O initialization (never calls setOption while level is null)
        this.getIOConfig().get(BlockFace.FRONT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.NONE, ResourceFlow.BOTH)));
        this.getIOConfig().get(BlockFace.TOP).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.LEFT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.RIGHT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.OUTPUT)));
        this.getIOConfig().get(BlockFace.BOTTOM).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.OUTPUT)));
        this.getIOConfig().get(BlockFace.BACK).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ENERGY, ResourceFlow.INPUT)));
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        boolean hasAnyInput = false;
        for (int i = 0; i < INPUT_COUNT; i++) {
            if (!this.itemStorage().slot(INPUT_START + i).isEmpty()) {
                hasAnyInput = true;
                break;
            }
        }
        if (!hasAnyInput) {
            this.progress = 0;
            return MachineStatuses.INVALID_RECIPE;
        }

        boolean inputsUnchanged = this.cachedRecipeTick != Long.MIN_VALUE
                && (level.getGameTime() - this.cachedRecipeTick) < RECIPE_CACHE_TTL_TICKS;
        if (inputsUnchanged) {
            for (int i = 0; i < INPUT_COUNT; i++) {
                ItemResourceSlot slot = this.itemStorage().slot(INPUT_START + i);
                Item item = slot.isEmpty() ? null : slot.getResource();
                if (item != this.cachedInputItems[i]) {
                    inputsUnchanged = false;
                    break;
                }
            }
        }

        if (!inputsUnchanged) {
            List<ItemStack> stacks = new ArrayList<>(INPUT_COUNT);
            for (int i = 0; i < INPUT_COUNT; i++) {
                ItemResourceSlot slot = this.itemStorage().slot(INPUT_START + i);
                Item item = slot.isEmpty() ? null : slot.getResource();
                this.cachedInputItems[i] = item;
                stacks.add(item == null ? ItemStack.EMPTY : new ItemStack(item, 1));
            }
            FusionCellRecipe.Input recipeInput = new FusionCellRecipe.Input(stacks);
            Optional<RecipeHolder<FusionCellRecipe>> match = this.quickCheck.getRecipeFor(recipeInput, level);
            this.cachedRecipe = match.map(RecipeHolder::value).orElse(null);
            this.cachedMatchedSlots = this.cachedRecipe != null ? this.cachedRecipe.matchSlots(recipeInput) : null;
            this.cachedRecipeTick = level.getGameTime();
        }

        FusionCellRecipe recipe = this.cachedRecipe;
        int[] matchedSlots = this.cachedMatchedSlots;
        if (recipe == null || matchedSlots == null) {
            this.progress = 0;
            return MachineStatuses.INVALID_RECIPE;
        }

        this.maxProgress = Math.max(1, recipe.getProcessingTime());
        long costPerTick = Math.max(1L, recipe.getEnergyPerTick());
        this.energyPerTick = (int) Math.min(Integer.MAX_VALUE, costPerTick);

        ItemStack result = recipe.getResult();
        ItemResourceSlot outputSlot = this.itemStorage().slot(OUTPUT_SLOT);
        if (!outputSlot.canInsert(result.getItem(), result.getComponentsPatch(), result.getCount())) {
            return MachineStatuses.OUTPUT_FULL;
        }

        if (this.progress + 1 >= this.maxProgress) {
            try (Transaction tx = Transaction.openOuter()) {
                long usedEnergy = this.energyStorage().extract(costPerTick, tx);
                if (usedEnergy < costPerTick) {
                    return MachineStatuses.NOT_ENOUGH_ENERGY;
                }
                for (int slotIdx : matchedSlots) {
                    ItemResourceSlot slot = this.itemStorage().slot(INPUT_START + slotIdx);
                    Item item = slot.getResource();
                    if (item == null || slot.extract(item, null, 1L, tx) < 1L) {
                        return MachineStatuses.INVALID_RECIPE;
                    }
                }
                long inserted = outputSlot.insert(result.getItem(), result.getComponentsPatch(), result.getCount(), tx);
                if (inserted < result.getCount()) {
                    return MachineStatuses.OUTPUT_FULL;
                }
                tx.commit();
            }
            this.progress = 0;
            this.setChanged();
            return GCMachineStatuses.SYNTHESIZING_FUSION_CELL;
        }

        try (Transaction tx = Transaction.openOuter()) {
            long usedEnergy = this.energyStorage().extract(costPerTick, tx);
            if (usedEnergy < costPerTick) {
                return MachineStatuses.NOT_ENOUGH_ENERGY;
            }
            tx.commit();
        }

        this.progress++;
        return GCMachineStatuses.SYNTHESIZING_FUSION_CELL;
    }

    @Override
    protected void tickDisabled(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.progress > 0) {
            this.progress = Math.max(0, this.progress - 2);
        }
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return this.maxProgress;
    }

    public int getEnergyPerTick() {
        return this.energyPerTick;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt("progress", this.progress);
        tag.putInt("max_progress", this.maxProgress);
        tag.putInt("energy_per_tick", this.energyPerTick);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.progress = Math.max(0, tag.getInt("progress"));
        this.maxProgress = tag.contains("max_progress") ? Math.max(1, tag.getInt("max_progress")) : 200;
        this.energyPerTick = tag.contains("energy_per_tick") ? Math.max(1, tag.getInt("energy_per_tick")) : (int) DEFAULT_ENERGY_PER_TICK;
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        return new FusionCellSynthesizerMenu(syncId, (ServerPlayer) player, this);
    }
}
