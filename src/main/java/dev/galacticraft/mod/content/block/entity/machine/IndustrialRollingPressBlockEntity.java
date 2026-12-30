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
import dev.galacticraft.mod.alloy.AlloyRegistry;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialControlHost;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.IndustrialRollingPressMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Compact {@code 2x1x1} Industrial Rolling Press BlockEntity.
 *
 * <p>Rolls pure or formulated alloy ingots {@code 1:1} into aerospace Sheet / Plate / Profile stock
 * while preserving {@code 100%} of {@link AlloyFormulation}.
 */
public class IndustrialRollingPressBlockEntity extends MachineBlockEntity implements SubZoneProvider, IndustrialControlHost {
    public static final int CHARGE_SLOT = 0;
    public static final int INPUT_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;

    public static final long ENERGY_CAPACITY = 30_000L;
    public static final long ENERGY_MAX_INSERT = 1_600L;
    public static final long ENERGY_PER_TICK = 60L;
    public static final int BASE_DURATION_NORMAL = 100; // 5s Normal

    public static final String ZONE_ROLLERS = "rollers";
    public static final String ZONE_MODE_BUTTON = "mode_button";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_ROLLERS,
                    new AABB(0.15, 0.25, 0.10, 1.70, 0.88, 0.90),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.rolling_press.rollers",
                    "subzone.galacticraft.rolling_press.rollers.hint"
            ),
            new SubZoneDefinition(
                    ZONE_MODE_BUTTON,
                    new AABB(0.30, 0.70, 0.00, 0.75, 1.00, 0.25),
                    SubZoneDefinition.Role.LEVER,
                    "subzone.galacticraft.rolling_press.mode",
                    "subzone.galacticraft.rolling_press.mode.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(1.65, 0.30, 0.10, 2.00, 0.98, 0.90),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.rolling_press.panel",
                    "subzone.galacticraft.rolling_press.panel.hint"
            )
    );

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 78)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.INPUT).pos(45, 48),
                    ItemResourceSlot.builder(TransferType.OUTPUT).pos(121, 48)
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_MAX_INSERT, 0)
    );

    private boolean pressEnabled = true;
    private AlloyFormulation.RollForm rollForm = AlloyFormulation.RollForm.SHEET;
    private int progress = 0;
    private int maxProgress = BASE_DURATION_NORMAL;
    private boolean activeRolling = false;
    private int syncTicker = 0;
    private int lastDisplayHash = Integer.MIN_VALUE;

    private long clientEnergySnapshot = 0L;
    private ItemStack clientInputStack = ItemStack.EMPTY;
    private ItemStack clientOutputStack = ItemStack.EMPTY;
    private final IndustrialMenuOpenAnimator menuOpenAnimator = new IndustrialMenuOpenAnimator();

    public IndustrialRollingPressBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        super(GCBlockEntityTypes.INDUSTRIAL_ROLLING_PRESS, pos, state, SPEC);
        // Initialize flat I/O faces safely without calling IOFace#setOption (level == null in ctor).
        this.getIOConfig().get(BlockFace.BACK).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ENERGY, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.LEFT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.RIGHT).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.OUTPUT)));
        this.getIOConfig().get(BlockFace.TOP).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.INPUT)));
        this.getIOConfig().get(BlockFace.BOTTOM).readTag(ByteTag.valueOf(IOFace.pack(ResourceType.ITEM, ResourceFlow.OUTPUT)));
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        this.chargeFromSlot(CHARGE_SLOT);
        int hash = computeDisplayHash();
        this.syncTicker++;
        if (this.syncTicker % 10 == 0 && this.menuOpenAnimator.pruneStaleViewers(level,
                menu -> menu instanceof IndustrialMenuOpenAnimator.BoundMenu bound && bound.isBoundTo(this.worldPosition))) {
            int remaining = this.menuOpenAnimator.getServerViewerCount();
            if (remaining == 0) {
                level.playSound(null, this.worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.36F, 1.15F);
            }
            level.blockEvent(this.worldPosition, state.getBlock(),
                    IndustrialMenuOpenAnimator.BLOCK_EVENT_VIEWER_COUNT, remaining);
            this.syncToClients();
        }
        if (hash != this.lastDisplayHash || this.syncTicker >= 10) {
            this.lastDisplayHash = hash;
            this.syncTicker = 0;
            this.syncToClients();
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
                serverLevel.playSound(null, this.worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.36F, 1.35F);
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
                serverLevel.playSound(null, this.worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.36F, 1.15F);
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

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (!this.pressEnabled) {
            this.activeRolling = false;
            this.progress = Math.max(0, this.progress - 2);
            return MachineStatuses.IDLE;
        }

        ItemResourceSlot inSlot = this.itemStorage().slot(INPUT_SLOT);
        if (inSlot.isEmpty()) {
            this.activeRolling = false;
            this.progress = 0;
            return MachineStatuses.IDLE;
        }

        ItemStack inputSample = new ItemStack(inSlot.getResource(), 1);
        inputSample.applyComponents(inSlot.getComponents());
        Item rolledPlateItem = AlloyRegistry.resolveRolledPlateItem(inputSample);
        if (rolledPlateItem == null) {
            this.activeRolling = false;
            this.progress = 0;
            return MachineStatuses.INVALID_RECIPE;
        }

        ItemStack outputStack = buildRolledOutput(inputSample, rolledPlateItem, this.rollForm);
        if (!this.itemStorage().slot(OUTPUT_SLOT).canInsert(outputStack.getItem(), outputStack.getComponentsPatch(), outputStack.getCount())) {
            this.activeRolling = false;
            return MachineStatuses.OUTPUT_FULL;
        }

        if (!this.energyStorage().canExtract(ENERGY_PER_TICK)) {
            this.activeRolling = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        this.energyStorage().extract(ENERGY_PER_TICK);
        this.activeRolling = true;

        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        this.maxProgress = AbstractIndustrialMultiblockBlockEntity.scaleDuration(difficulty, BASE_DURATION_NORMAL);
        this.progress++;

        if (this.progress >= this.maxProgress) {
            this.progress = 0;
            try (Transaction tx = Transaction.openOuter()) {
                if (inSlot.extract(inSlot.getResource(), inSlot.getComponents(), 1L, tx) == 1L) {
                    this.itemStorage().slot(OUTPUT_SLOT).insert(outputStack.getItem(), outputStack.getComponentsPatch(), outputStack.getCount(), tx);
                    tx.commit();
                }
            }
            level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.55F, 1.1F);
            this.setChanged();
            this.syncToClients();
        }
        return GCMachineStatuses.COMPRESSING;
    }

    /**
     * Produces the 1:1 rolled plate stack preserving 100% of {@link AlloyFormulation} (updating its
     * {@link AlloyFormulation.RollForm} to {@code targetForm} when formulated).
     */
    public static @NotNull ItemStack buildRolledOutput(
            @NotNull ItemStack input,
            @NotNull Item plateItem,
            @NotNull AlloyFormulation.RollForm targetForm
    ) {
        ItemStack out = new ItemStack(plateItem, 1);
        AlloyFormulation formulation = input.get(GCDataComponents.ALLOY_FORMULATION);
        if (formulation != null) {
            out.set(GCDataComponents.ALLOY_FORMULATION, formulation.withForm(targetForm));
        }
        return out;
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        switch (action) {
            case IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE -> {
                this.pressEnabled = !this.pressEnabled;
                if (this.level != null) {
                    this.level.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.55F, this.pressEnabled ? 1.2F : 0.85F);
                }
            }
            case IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A -> {
                this.rollForm = this.rollForm.nextRolledMode();
                if (this.level != null) {
                    this.level.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, 1.15F);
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
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
    }

    @Override
    public @NotNull List<SubZoneDefinition> getSubZones() {
        return SUB_ZONES;
    }

    @Override
    public @NotNull InteractionResult interactSubZone(@NotNull Player player, @NotNull InteractionHand hand, @NotNull SubZoneDefinition zone, @NotNull BlockHitResult hit) {
        if (ZONE_MODE_BUTTON.equals(zone.id())) {
            if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
                this.handleIndustrialControl(sp, IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_ROLLERS.equals(zone.id())) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty() && AlloyRegistry.resolveRolledPlateItem(held) != null) {
                if (!player.level().isClientSide) {
                    long ins = this.itemStorage().slot(INPUT_SLOT).insert(held.getItem(), held.getComponentsPatch(), 1);
                    if (ins > 0) {
                        if (!player.isCreative()) held.shrink(1);
                        this.setChanged();
                        this.syncToClients();
                        return InteractionResult.CONSUME;
                    }
                }
                return InteractionResult.sidedSuccess(player.level().isClientSide);
            } else if (held.isEmpty()) {
                ItemResourceSlot out = this.itemStorage().slot(OUTPUT_SLOT);
                if (!out.isEmpty()) {
                    if (!player.level().isClientSide) {
                        ItemStack taken = this.itemStorage().getItem(OUTPUT_SLOT).copy();
                        out.extract(out.getAmount());
                        if (!player.addItem(taken)) player.drop(taken, false);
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
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new IndustrialRollingPressMenu(syncId, inv, this);
    }

    public void openMachineMenu(@NotNull Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new ExtendedScreenHandlerFactory<BlockPos>() {
                @Override
                public @NotNull BlockPos getScreenOpeningData(@NotNull ServerPlayer sp) {
                    return IndustrialRollingPressBlockEntity.this.worldPosition;
                }

                @Override
                public @NotNull Component getDisplayName() {
                    return IndustrialRollingPressBlockEntity.this.getBlockState().getBlock().getName();
                }

                @Override
                public @NotNull AbstractContainerMenu createMenu(int syncId, @NotNull Inventory inv, @NotNull Player p) {
                    IndustrialRollingPressMenu menu = new IndustrialRollingPressMenu(syncId, inv, IndustrialRollingPressBlockEntity.this);
                    menu.registerData(menu.getData());
                    return menu;
                }
            });
        }
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition aimedZone) {
        int pct = this.maxProgress > 0 ? Math.min(100, (this.progress * 100) / this.maxProgress) : 0;
        return new VisorTelemetry(
                "block.galacticraft.industrial_rolling_press",
                this.activeRolling,
                false,
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                310,
                "1:1 FORMING",
                this.rollForm.getSerializedName().toUpperCase(),
                aimedZone != null ? aimedZone.labelKey() : null,
                aimedZone != null ? aimedZone.actionHintKey() : null
        );
    }

    public boolean isPressEnabled() { return this.pressEnabled; }
    public @NotNull AlloyFormulation.RollForm getRollForm() { return this.rollForm; }
    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return Math.max(1, this.maxProgress); }
    public boolean isActiveRolling() { return this.activeRolling; }
    public @NotNull ItemStack getClientInputStack() { return this.clientInputStack; }
    public @NotNull ItemStack getClientOutputStack() { return this.clientOutputStack; }
    public long getClientEnergySnapshot() {
        return this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount();
    }

    private int computeDisplayHash() {
        ItemResourceSlot in = this.itemStorage().slot(INPUT_SLOT);
        ItemResourceSlot out = this.itemStorage().slot(OUTPUT_SLOT);
        int h = in.isEmpty() ? 0 : (31 * BuiltInRegistries.ITEM.getId(in.getResource()) + (int) in.getAmount());
        h = 31 * h + (out.isEmpty() ? 0 : (31 * BuiltInRegistries.ITEM.getId(out.getResource()) + (int) out.getAmount()));
        h = 31 * h + (this.activeRolling ? 1 : 0);
        return h;
    }

    private void syncToClients() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("PressOn", this.pressEnabled);
        tag.putInt("RollForm", this.rollForm.index());
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
        tag.putBoolean("ActRoll", this.activeRolling);
        tag.putLong("EnergySnap", this.energyStorage().getAmount());
        tag.putInt("Viewers", this.menuOpenAnimator.getServerViewerCount());
        ItemResourceSlot in = this.itemStorage().slot(INPUT_SLOT);
        ItemResourceSlot out = this.itemStorage().slot(OUTPUT_SLOT);
        ItemStack inStack = in.isEmpty() ? ItemStack.EMPTY : new ItemStack(in.getResource(), 1);
        if (!inStack.isEmpty()) inStack.applyComponents(in.getComponents());
        ItemStack outStack = out.isEmpty() ? ItemStack.EMPTY : new ItemStack(out.getResource(), 1);
        if (!outStack.isEmpty()) outStack.applyComponents(out.getComponents());
        tag.put("DispIn", inStack.saveOptional(registries));
        tag.put("DispOut", outStack.saveOptional(registries));
        return tag;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("PressOn", this.pressEnabled);
        tag.putInt("RollForm", this.rollForm.index());
        tag.putInt("Prog", this.progress);
        tag.putInt("MaxProg", this.maxProgress);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("PressOn", Tag.TAG_BYTE)) this.pressEnabled = tag.getBoolean("PressOn");
        if (tag.contains("RollForm", Tag.TAG_INT)) {
            AlloyFormulation.RollForm f = AlloyFormulation.RollForm.byIndex(tag.getInt("RollForm"));
            this.rollForm = f == AlloyFormulation.RollForm.INGOT ? AlloyFormulation.RollForm.SHEET : f;
        }
        if (tag.contains("Prog", Tag.TAG_INT)) this.progress = tag.getInt("Prog");
        if (tag.contains("MaxProg", Tag.TAG_INT)) this.maxProgress = Math.max(1, tag.getInt("MaxProg"));
        if (tag.contains("ActRoll", Tag.TAG_BYTE)) this.activeRolling = tag.getBoolean("ActRoll");
        if (tag.contains("EnergySnap", Tag.TAG_LONG)) this.clientEnergySnapshot = tag.getLong("EnergySnap");
        if (tag.contains("Viewers", Tag.TAG_INT)) this.menuOpenAnimator.setClientViewerCount(tag.getInt("Viewers"));
        if (tag.contains("DispIn", Tag.TAG_COMPOUND)) this.clientInputStack = ItemStack.parseOptional(registries, tag.getCompound("DispIn"));
        if (tag.contains("DispOut", Tag.TAG_COMPOUND)) this.clientOutputStack = ItemStack.parseOptional(registries, tag.getCompound("DispOut"));
    }
}
