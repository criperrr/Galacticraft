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

package dev.galacticraft.mod.mixin;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.wear.MachineMaintenanceSpec;
import dev.galacticraft.api.wear.PartWear;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.api.wear.WearableBlock;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import dev.galacticraft.mod.wear.MachineMaintenanceRegistry;
import dev.galacticraft.mod.wear.MachineMaintenanceSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Transversal replaceable component storage, wear accumulation, hot-swap, and BER sync
 * injected onto MachineLib's {@link MachineBlockEntity} without touching any machine's
 * {@code StorageSpec} or OLED v4 GUI layout.
 */
@Mixin(MachineBlockEntity.class)
public abstract class MachineBlockEntityWearMixin implements MachineMaintenanceHost {
    @Unique
    private static final String TAG_MAINTENANCE = "gc_maintenance";
    @Unique
    private static final String TAG_HARDCORE = "hardcore";
    @Unique
    private static final String TAG_SLOTS = "slots";
    @Unique
    private static final String TAG_SLOT_INDEX = "slot";
    @Unique
    private static final String TAG_VISUAL_CELLS = "gc_maint_vis";
    @Unique
    private static final String TAG_EM_SHIELDED = "gc_em_shielded";

    @Unique
    private boolean gc$emShielded = false;

    @Unique
    private @Nullable NonNullList<ItemStack> gc$installedComponents = null;
    @Unique
    private boolean gc$componentsInitialized = false;
    @Unique
    private boolean gc$hardcoreLayout = false;
    @Unique
    private byte[] gc$clientVisualCells = new byte[0];
    @Unique
    private int gc$activeWearTicks = 0;
    @Unique
    private float gc$wearAccumulator = 0.0F;
    @Unique
    private float gc$efficiencyThrottleAccum = 0.0F;
    @Unique
    private @Nullable MachineMaintenanceSnapshot gc$cachedSnapshot = null;
    @Unique
    private @Nullable GCModDifficulty gc$cachedSnapshotDifficulty = null;
    @Unique
    private float gc$cachedEfficiency = Float.NaN;
    @Unique
    private @Nullable GCModDifficulty gc$cachedEfficiencyDifficulty = null;

    @Unique
    private void gc$invalidateMaintenanceCaches() {
        this.gc$cachedSnapshot = null;
        this.gc$cachedSnapshotDifficulty = null;
        this.gc$cachedEfficiency = Float.NaN;
        this.gc$cachedEfficiencyDifficulty = null;
    }

    @Unique
    private MachineBlockEntity gc$self() {
        return (MachineBlockEntity) (Object) this;
    }

    @Override
    public @Nullable MachineMaintenanceSpec gc$getMaintenanceSpec() {
        BlockState state = this.gc$self().getBlockState();
        return state != null ? MachineMaintenanceRegistry.get(state.getBlock()) : null;
    }

    @Override
    public boolean gc$isComponentsInitialized() {
        return this.gc$componentsInitialized;
    }

    @Override
    public boolean gc$isHardcoreComponentLayout() {
        return this.gc$hardcoreLayout;
    }

    @Override
    public int gc$getComponentSlotCount() {
        if (this.gc$installedComponents != null) {
            return this.gc$installedComponents.size();
        }
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        return spec != null ? spec.slotCount(this.gc$hardcoreLayout) : 0;
    }

    @Override
    public @NotNull ItemStack gc$getInstalledComponent(int index) {
        if (this.gc$installedComponents == null || index < 0 || index >= this.gc$installedComponents.size()) {
            return ItemStack.EMPTY;
        }
        return this.gc$installedComponents.get(index);
    }

    @Override
    public void gc$setInstalledComponent(int index, @NotNull ItemStack stack) {
        if (this.gc$installedComponents == null || index < 0 || index >= this.gc$installedComponents.size()) {
            return;
        }
        this.gc$installedComponents.set(index, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        this.gc$refreshVisualCellsAndSync(true);
    }

    @Override
    public void gc$initializeComponentsForPlacement(@NotNull GCModDifficulty difficulty) {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null) {
            this.gc$componentsInitialized = true;
            return;
        }
        if (difficulty == GCModDifficulty.HARDCORE) {
            int count = spec.slotCount(true);
            this.gc$hardcoreLayout = true;
            this.gc$installedComponents = NonNullList.withSize(count, ItemStack.EMPTY);
        } else {
            this.gc$hardcoreLayout = false;
            this.gc$installedComponents = NonNullList.withSize(1, ItemStack.EMPTY);
            this.gc$installedComponents.set(0, new ItemStack(spec.normalComponent()));
        }
        this.gc$componentsInitialized = true;
        this.gc$refreshVisualCellsAndSync(true);
    }

    @Override
    public void gc$ensureComponentsInitialized(@NotNull GCModDifficulty difficulty) {
        if (!this.gc$componentsInitialized) {
            this.gc$initializeComponentsForPlacement(difficulty);
        }
    }

    @Override
    public float gc$getSlotEfficiency(int index, @NotNull GCModDifficulty difficulty) {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null || difficulty == GCModDifficulty.EASY) {
            return 1.0F;
        }
        if (!this.gc$componentsInitialized || this.gc$installedComponents == null) {
            return 1.0F;
        }
        if (!this.gc$hardcoreLayout) {
            ItemStack single = this.gc$installedComponents.isEmpty() ? ItemStack.EMPTY : this.gc$installedComponents.get(0);
            return single.isEmpty() ? 0.0F : PartWearService.getEfficiency(single, difficulty);
        }
        if (index < 0 || index >= this.gc$installedComponents.size()) {
            return 0.0F;
        }
        ItemStack stack = this.gc$installedComponents.get(index);
        return stack.isEmpty() ? 0.0F : PartWearService.getEfficiency(stack, difficulty);
    }

    @Override
    public float gc$getMaintenanceEfficiency(@NotNull GCModDifficulty difficulty) {
        if (!Float.isNaN(this.gc$cachedEfficiency) && this.gc$cachedEfficiencyDifficulty == difficulty) {
            return this.gc$cachedEfficiency;
        }
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null || difficulty == GCModDifficulty.EASY) {
            this.gc$cachedEfficiency = 1.0F;
            this.gc$cachedEfficiencyDifficulty = difficulty;
            return 1.0F;
        }
        if (!this.gc$componentsInitialized || this.gc$installedComponents == null || this.gc$installedComponents.isEmpty()) {
            return 1.0F;
        }
        int size = this.gc$installedComponents.size();
        float sum = 0.0F;
        for (int i = 0; i < size; i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (!stack.isEmpty()) {
                sum += PartWearService.getEfficiency(stack, difficulty);
            }
        }
        float efficiency = sum / (float) size;
        this.gc$cachedEfficiency = efficiency;
        this.gc$cachedEfficiencyDifficulty = difficulty;
        return efficiency;
    }

    @Override
    public void gc$applyMaintenanceWear(float baseWear, @NotNull GCModDifficulty difficulty) {
        if (baseWear <= 0.0F || difficulty.partWearMultiplier() <= 0.0F) {
            return;
        }
        if (!this.gc$componentsInitialized || this.gc$installedComponents == null || this.gc$installedComponents.isEmpty()) {
            return;
        }
        boolean anyChanged = false;
        boolean visualStateChanged = false;
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            WearState beforeState = PartWearService.getState(stack);
            float beforeInt = PartWearService.getIntegrity(stack);
            float afterInt = PartWearService.applyWear(stack, baseWear, difficulty);
            if (Math.abs(afterInt - beforeInt) > 0.0001F) {
                anyChanged = true;
                if (PartWearService.getState(stack) != beforeState) {
                    visualStateChanged = true;
                }
            }
        }
        if (anyChanged) {
            this.gc$refreshVisualCellsAndSync(visualStateChanged);
        }
    }

    @Override
    public boolean gc$shouldExecuteWorkTick(float efficiency) {
        if (efficiency >= 0.999F) {
            return true;
        }
        if (efficiency <= 0.001F) {
            return false;
        }
        this.gc$efficiencyThrottleAccum += efficiency;
        if (this.gc$efficiencyThrottleAccum >= 1.0F) {
            this.gc$efficiencyThrottleAccum -= 1.0F;
            return true;
        }
        return false;
    }

    @Override
    public void gc$recordActiveWorkTick(@NotNull GCModDifficulty difficulty) {
        if (difficulty.partWearMultiplier() <= 0.0F) {
            return;
        }
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null || spec.baseWearPerActiveSecond() <= 0.0F) {
            return;
        }
        this.gc$activeWearTicks++;
        if (this.gc$activeWearTicks >= 20) {
            this.gc$activeWearTicks = 0;
            this.gc$wearAccumulator += spec.baseWearPerActiveSecond() * difficulty.partWearMultiplier();
            if (this.gc$wearAccumulator >= 1.0F) {
                int wholePts = (int) Math.floor(this.gc$wearAccumulator);
                this.gc$wearAccumulator -= wholePts;
                this.gc$applyWholeWearPoints(wholePts);
            }
        }
    }

    @Unique
    private void gc$applyWholeWearPoints(int wholePts) {
        if (wholePts <= 0 || !this.gc$componentsInitialized || this.gc$installedComponents == null || this.gc$installedComponents.isEmpty()) {
            return;
        }
        boolean anyChanged = false;
        boolean visualStateChanged = false;
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            WearState beforeState = PartWearService.getState(stack);
            float beforeInt = PartWearService.getIntegrity(stack);
            float afterInt = Math.max(0.0F, beforeInt - wholePts);
            if (Math.abs(afterInt - beforeInt) > 0.0001F) {
                PartWearService.setIntegrity(stack, afterInt);
                anyChanged = true;
                if (PartWearService.getState(stack) != beforeState) {
                    visualStateChanged = true;
                }
            }
        }
        if (anyChanged) {
            this.gc$refreshVisualCellsAndSync(visualStateChanged);
        }
    }

    @Override
    public boolean gc$tryHotSwapComponent(@NotNull Player player, @NotNull ItemStack heldStack, int preferredSlot) {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null || heldStack.isEmpty() || this.gc$installedComponents == null) {
            return false;
        }
        Item heldItem = heldStack.getItem();
        if (!spec.acceptsAnyItem(heldItem, this.gc$hardcoreLayout)) {
            return false;
        }

        int targetSlot = -1;
        float incomingIntegrity = PartWearService.getIntegrity(heldStack);
        int size = this.gc$installedComponents.size();

        if (preferredSlot >= 0 && preferredSlot < size && spec.acceptsItemForSlot(heldItem, preferredSlot, this.gc$hardcoreLayout)) {
            ItemStack current = this.gc$installedComponents.get(preferredSlot);
            if (current.isEmpty() || PartWearService.getIntegrity(current) < incomingIntegrity - PartWear.PRISTINE_EPSILON) {
                targetSlot = preferredSlot;
            }
        }

        if (targetSlot < 0) {
            // 1. Prefer first empty matching slot
            for (int i = 0; i < size; i++) {
                if (spec.acceptsItemForSlot(heldItem, i, this.gc$hardcoreLayout) && this.gc$installedComponents.get(i).isEmpty()) {
                    targetSlot = i;
                    break;
                }
            }
        }

        if (targetSlot < 0) {
            // 2. Otherwise pick the most worn matching slot strictly worse than incoming item
            float lowestIntegrity = incomingIntegrity - PartWear.PRISTINE_EPSILON;
            for (int i = 0; i < size; i++) {
                if (!spec.acceptsItemForSlot(heldItem, i, this.gc$hardcoreLayout)) {
                    continue;
                }
                ItemStack current = this.gc$installedComponents.get(i);
                if (!current.isEmpty()) {
                    float curInt = PartWearService.getIntegrity(current);
                    if (curInt < lowestIntegrity) {
                        lowestIntegrity = curInt;
                        targetSlot = i;
                    }
                }
            }
        }

        if (targetSlot < 0) {
            return false;
        }

        ItemStack previous = this.gc$installedComponents.get(targetSlot);
        ItemStack installed = heldStack.copyWithCount(1);
        this.gc$installedComponents.set(targetSlot, installed);
        if (!player.getAbilities().instabuild) {
            heldStack.shrink(1);
        }

        if (!previous.isEmpty()) {
            if (!player.getInventory().add(previous)) {
                player.drop(previous, false);
            }
        }

        this.gc$refreshVisualCellsAndSync(true);
        this.gc$playSwapFeedback(player, !previous.isEmpty(), installed, targetSlot);
        return true;
    }

    @Override
    public boolean gc$trySwapFromPlayerInventory(@NotNull ServerPlayer player, int slotIndex, boolean allowExtract) {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null || this.gc$installedComponents == null) {
            return false;
        }
        int size = this.gc$installedComponents.size();
        if (slotIndex < 0) {
            // [INSTALL / SWAP ALL]: only fills empty slots and replaces worn slots with fresher spares
            boolean anySwapped = false;
            for (int i = 0; i < size; i++) {
                if (this.gc$fillOrUpgradeSlotFromInventory(player, spec, i)) {
                    anySwapped = true;
                }
            }
            if (anySwapped) {
                this.gc$refreshVisualCellsAndSync(true);
                Level level = this.gc$self().getLevel();
                if (level != null) {
                    level.playSound(null, this.gc$self().getBlockPos(), dev.galacticraft.mod.content.GCSounds.SUIT_REPAIR_TOOL, SoundSource.BLOCKS, 0.55F, 1.15F);
                }
            }
            return anySwapped;
        }

        if (slotIndex >= size) {
            return false;
        }
        boolean changed = this.gc$swapSingleSlotFromInventory(player, spec, slotIndex, allowExtract);
        if (changed) {
            this.gc$refreshVisualCellsAndSync(true);
            Level level = this.gc$self().getLevel();
            if (level != null) {
                level.playSound(null, this.gc$self().getBlockPos(), dev.galacticraft.mod.content.GCSounds.SUIT_REPAIR_TOOL, SoundSource.BLOCKS, 0.50F, 1.25F);
            }
        }
        return changed;
    }

    @Unique
    private boolean gc$swapSingleSlotFromInventory(ServerPlayer player, MachineMaintenanceSpec spec, int slotIdx, boolean quickMove) {
        Item expected = spec.expectedItem(slotIdx, this.gc$hardcoreLayout);
        ItemStack current = this.gc$installedComponents.get(slotIdx);
        Inventory inv = player.getInventory();
        ItemStack carried = player.containerMenu != null ? player.containerMenu.getCarried() : ItemStack.EMPTY;

        // 1. Direct cursor interaction (true Minecraft slot behavior): preserves exact PartWear (e.g. 20%)!
        if (!carried.isEmpty() && carried.is(expected)) {
            float incomingInt = PartWearService.getIntegrity(carried);
            float currentInt = current.isEmpty() ? -1.0F : PartWearService.getIntegrity(current);
            // In NORMAL survival, prevent swapping a worn item into a pristine factory-installed slot to dupe 100% parts
            if (!this.gc$hardcoreLayout && !player.getAbilities().instabuild && !current.isEmpty() && incomingInt <= currentInt) {
                return false;
            }
            ItemStack toInstall = carried.copyWithCount(1);
            this.gc$installedComponents.set(slotIdx, toInstall);
            if (current.isEmpty()) {
                if (!player.getAbilities().instabuild) {
                    carried.shrink(1);
                    if (carried.isEmpty() && player.containerMenu != null) {
                        player.containerMenu.setCarried(ItemStack.EMPTY);
                    }
                }
            } else {
                if (carried.getCount() == 1 && !player.getAbilities().instabuild && player.containerMenu != null) {
                    player.containerMenu.setCarried(current);
                } else {
                    if (!player.getAbilities().instabuild) {
                        carried.shrink(1);
                    }
                    if (!inv.add(current)) {
                        player.drop(current, false);
                    }
                }
            }
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
            return true;
        }

        // 2. Empty cursor clicking an OCCUPIED slot -> extract directly in HARDCORE (or Creative), or swap fresher in NORMAL
        if (carried.isEmpty() && !current.isEmpty()) {
            if (this.gc$hardcoreLayout || player.getAbilities().instabuild) {
                this.gc$installedComponents.set(slotIdx, ItemStack.EMPTY);
                if (quickMove || player.containerMenu == null) {
                    if (!inv.add(current)) {
                        player.drop(current, false);
                    }
                    if (player.containerMenu != null) {
                        player.containerMenu.broadcastChanges();
                    }
                } else {
                    player.containerMenu.setCarried(current);
                    player.containerMenu.broadcastChanges();
                }
                return true;
            }
            // NORMAL survival: swap only if player has a strictly fresher matching spare in inventory
            float currentIntegrity = PartWearService.getIntegrity(current);
            int bestInvIdx = this.gc$findBestInventorySpare(inv, expected, currentIntegrity + PartWear.PRISTINE_EPSILON);
            if (bestInvIdx >= 0) {
                ItemStack invStack = inv.items.get(bestInvIdx);
                ItemStack toInstall = invStack.copyWithCount(1);
                invStack.shrink(1);
                this.gc$installedComponents.set(slotIdx, toInstall);
                if (!inv.add(current)) {
                    player.drop(current, false);
                }
                if (player.containerMenu != null) {
                    player.containerMenu.broadcastChanges();
                }
                return true;
            }
            return false;
        }

        // 3. Empty cursor clicking an EMPTY slot (or SWAP ALL): install best matching spare from inventory
        if (current.isEmpty()) {
            int bestInvIdx = this.gc$findBestInventorySpare(inv, expected, -1.0F);
            if (bestInvIdx >= 0) {
                ItemStack invStack = inv.items.get(bestInvIdx);
                ItemStack toInstall = invStack.copyWithCount(1);
                if (!player.getAbilities().instabuild) {
                    invStack.shrink(1);
                }
                this.gc$installedComponents.set(slotIdx, toInstall);
                if (player.containerMenu != null) {
                    player.containerMenu.broadcastChanges();
                }
                return true;
            }
            if (player.getAbilities().instabuild) {
                this.gc$installedComponents.set(slotIdx, new ItemStack(expected));
                return true;
            }
        }
        return false;
    }

    @Unique
    private boolean gc$fillOrUpgradeSlotFromInventory(ServerPlayer player, MachineMaintenanceSpec spec, int slotIdx) {
        Item expected = spec.expectedItem(slotIdx, this.gc$hardcoreLayout);
        ItemStack current = this.gc$installedComponents.get(slotIdx);
        float currentInt = current.isEmpty() ? -1.0F : PartWearService.getIntegrity(current);
        Inventory inv = player.getInventory();
        int bestInvIdx = this.gc$findBestInventorySpare(inv, expected, currentInt + PartWear.PRISTINE_EPSILON);
        if (bestInvIdx >= 0) {
            ItemStack invStack = inv.items.get(bestInvIdx);
            ItemStack toInstall = invStack.copyWithCount(1);
            if (!player.getAbilities().instabuild) {
                invStack.shrink(1);
            }
            this.gc$installedComponents.set(slotIdx, toInstall);
            if (!current.isEmpty()) {
                if (!inv.add(current)) {
                    player.drop(current, false);
                }
            }
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
            return true;
        }
        if (current.isEmpty() && player.getAbilities().instabuild) {
            this.gc$installedComponents.set(slotIdx, new ItemStack(expected));
            return true;
        }
        return false;
    }

    @Unique
    private int gc$findBestInventorySpare(Inventory inv, Item expected, float minIntegrityExclusive) {
        int bestIdx = -1;
        float bestInt = minIntegrityExclusive;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack candidate = inv.items.get(i);
            if (!candidate.isEmpty() && candidate.is(expected)) {
                float candInt = PartWearService.getIntegrity(candidate);
                if (candInt > bestInt) {
                    bestInt = candInt;
                    bestIdx = i;
                }
            }
        }
        return bestIdx;
    }

    @Override
    public boolean gc$tryFieldRepairComponent(@NotNull Player player) {
        if (this.gc$installedComponents == null || this.gc$installedComponents.isEmpty()) {
            return false;
        }
        int bestIdx = -1;
        boolean anyInstalled = false;
        float lowest = PartWearService.FIELD_REPAIR_CAP - PartWear.PRISTINE_EPSILON;
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (!stack.isEmpty()) {
                anyInstalled = true;
                float integrity = PartWearService.getIntegrity(stack);
                if (integrity < lowest) {
                    lowest = integrity;
                    bestIdx = i;
                }
            }
        }
        if (!anyInstalled) {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.repair_kit.nothing_to_repair")
                            .withStyle(ChatFormatting.YELLOW),
                    true
            );
            return false;
        }
        if (bestIdx < 0) {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.repair_kit.cap_reached", Math.round(PartWearService.FIELD_REPAIR_CAP))
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
            return false;
        }
        ItemStack target = this.gc$installedComponents.get(bestIdx);
        if (!PartWearService.repairField(target)) {
            return false;
        }
        float after = PartWearService.getIntegrity(target);
        this.gc$refreshVisualCellsAndSync(true);
        Level level = this.gc$self().getLevel();
        if (level != null) {
            level.playSound(null, this.gc$self().getBlockPos(), dev.galacticraft.mod.content.GCSounds.SUIT_REPAIR_TOOL, SoundSource.BLOCKS, 0.60F, 1.05F);
        }
        player.displayClientMessage(
                Component.translatable("message.galacticraft.repair_kit.repaired", target.getHoverName(), Math.round(lowest), Math.round(after))
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return true;
    }

    @Override
    public float gc$getAggregateIntegrity() {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null) {
            return PartWear.MAX_INTEGRITY;
        }
        if (!this.gc$componentsInitialized || this.gc$installedComponents == null || this.gc$installedComponents.isEmpty()) {
            return PartWear.MAX_INTEGRITY;
        }
        int size = this.gc$installedComponents.size();
        float sum = 0.0F;
        for (int i = 0; i < size; i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (!stack.isEmpty()) {
                sum += PartWearService.getIntegrity(stack);
            }
        }
        return sum / (float) size;
    }

    @Override
    public @NotNull List<ItemStack> gc$getRequiredRepairParts(@NotNull GCModDifficulty difficulty) {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null) {
            return List.of();
        }
        this.gc$ensureComponentsInitialized(difficulty);
        if (this.gc$installedComponents == null) {
            return List.of();
        }
        List<ItemStack> needed = new ArrayList<>();
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            ItemStack current = this.gc$installedComponents.get(i);
            if (current.isEmpty() || PartWearService.getIntegrity(current) < PartWear.MAX_INTEGRITY - PartWear.PRISTINE_EPSILON) {
                needed.add(new ItemStack(spec.expectedItem(i, this.gc$hardcoreLayout)));
            }
        }
        return needed;
    }

    @Override
    public boolean gc$tryAutonomousRepair(@NotNull List<ItemStack> suppliedParts, @NotNull WearableBlock.RepairContext context) {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null || this.gc$installedComponents == null || this.gc$installedComponents.isEmpty()) {
            return false;
        }
        boolean anyRepaired = false;

        // 1. Install matching supplied spare parts into empty or strictly more worn slots
        if (!suppliedParts.isEmpty()) {
            for (int i = 0; i < this.gc$installedComponents.size(); i++) {
                Item expected = spec.expectedItem(i, this.gc$hardcoreLayout);
                ItemStack current = this.gc$installedComponents.get(i);
                float currentInt = current.isEmpty() ? -1.0F : PartWearService.getIntegrity(current);
                for (ItemStack spare : suppliedParts) {
                    if (!spare.isEmpty() && spare.is(expected)) {
                        float spareInt = PartWearService.getIntegrity(spare);
                        if (spareInt > currentInt + PartWear.PRISTINE_EPSILON) {
                            this.gc$installedComponents.set(i, spare.copyWithCount(1));
                            spare.shrink(1);
                            anyRepaired = true;
                            break;
                        }
                    }
                }
            }
        }

        // 2. Repair the most worn installed component according to context ceiling (FIELD=85%, HANGAR=100%)
        float cap = context == WearableBlock.RepairContext.HANGAR ? PartWear.MAX_INTEGRITY : PartWearService.FIELD_REPAIR_CAP;
        int bestIdx = -1;
        float lowest = cap - PartWear.PRISTINE_EPSILON;
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (!stack.isEmpty()) {
                float integrity = PartWearService.getIntegrity(stack);
                if (integrity < lowest) {
                    lowest = integrity;
                    bestIdx = i;
                }
            }
        }
        if (bestIdx >= 0) {
            ItemStack target = this.gc$installedComponents.get(bestIdx);
            boolean repaired = context == WearableBlock.RepairContext.HANGAR
                    ? PartWearService.repairFull(target)
                    : PartWearService.repairField(target);
            if (repaired) {
                anyRepaired = true;
            }
        }

        if (anyRepaired) {
            this.gc$refreshVisualCellsAndSync(true);
            Level level = this.gc$self().getLevel();
            if (level != null && !level.isClientSide) {
                level.playSound(null, this.gc$self().getBlockPos(), dev.galacticraft.mod.content.GCSounds.SUIT_REPAIR_TOOL, SoundSource.BLOCKS, 0.55F, 1.05F);
            }
        }
        return anyRepaired;
    }

    @Override
    public @NotNull MachineMaintenanceSnapshot gc$buildMaintenanceSnapshot(@NotNull GCModDifficulty difficulty) {
        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null) {
            return MachineMaintenanceSnapshot.EMPTY;
        }
        this.gc$ensureComponentsInitialized(difficulty);
        if (this.gc$cachedSnapshot != null && this.gc$cachedSnapshotDifficulty == difficulty) {
            return this.gc$cachedSnapshot;
        }
        int size = this.gc$installedComponents != null ? this.gc$installedComponents.size() : 0;
        List<MachineMaintenanceSnapshot.SlotSnapshot> slotViews = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            Item expected = spec.expectedItem(i, this.gc$hardcoreLayout);
            ResourceLocation expectedId = BuiltInRegistries.ITEM.getKey(expected);
            ItemStack stack = this.gc$installedComponents.get(i);
            if (stack.isEmpty()) {
                slotViews.add(new MachineMaintenanceSnapshot.SlotSnapshot(
                        expectedId, false, expectedId, 0, (byte) WearState.CRITICAL.id()
                ));
            } else {
                float integrity = PartWearService.getIntegrity(stack);
                WearState ws = WearState.fromIntegrity(integrity);
                slotViews.add(new MachineMaintenanceSnapshot.SlotSnapshot(
                        expectedId,
                        true,
                        BuiltInRegistries.ITEM.getKey(stack.getItem()),
                        Math.round(integrity),
                        (byte) ws.id()
                ));
            }
        }
        int cols = this.gc$hardcoreLayout ? spec.gridCols() : 1;
        int rows = this.gc$hardcoreLayout ? spec.gridRows() : 1;
        int effPct = Math.round(this.gc$getMaintenanceEfficiency(difficulty) * 100.0F);
        MachineMaintenanceSnapshot snapshot = new MachineMaintenanceSnapshot(
                true,
                this.gc$hardcoreLayout,
                difficulty == GCModDifficulty.EASY,
                cols,
                rows,
                effPct,
                slotViews
        );
        this.gc$cachedSnapshot = snapshot;
        this.gc$cachedSnapshotDifficulty = difficulty;
        return snapshot;
    }

    @Override
    public byte @NotNull [] gc$getClientVisualCells() {
        return this.gc$clientVisualCells;
    }

    @Override
    public void gc$dropInstalledComponents(@NotNull Level level, @NotNull BlockPos pos) {
        if (level.isClientSide || this.gc$installedComponents == null) {
            return;
        }
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (!stack.isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack.copy()));
                this.gc$installedComponents.set(i, ItemStack.EMPTY);
            }
        }
        this.gc$invalidateMaintenanceCaches();
    }

    @Override
    public void gc$clearInstalledComponents() {
        if (this.gc$installedComponents == null) {
            return;
        }
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            this.gc$installedComponents.set(i, ItemStack.EMPTY);
        }
        this.gc$invalidateMaintenanceCaches();
    }

    @Unique
    private void gc$playSwapFeedback(Player player, boolean wasSwap, ItemStack installed, int slotIdx) {
        Level level = this.gc$self().getLevel();
        BlockPos pos = this.gc$self().getBlockPos();
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, dev.galacticraft.mod.content.GCSounds.SUIT_REPAIR_TOOL, SoundSource.BLOCKS, 0.58F, wasSwap ? 1.00F : 1.18F);
            serverLevel.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    pos.getX() + 0.5D, pos.getY() + 0.85D, pos.getZ() + 0.5D,
                    6, 0.25D, 0.2D, 0.25D, 0.04D
            );
        }
        String key = wasSwap ? "message.galacticraft.maintenance.swapped" : "message.galacticraft.maintenance.installed";
        player.displayClientMessage(
                Component.translatable(key, installed.getHoverName(), slotIdx + 1, this.gc$getComponentSlotCount())
                        .withStyle(ChatFormatting.GREEN),
                true
        );
    }

    @Unique
    private void gc$refreshVisualCellsAndSync(boolean sendBlockUpdate) {
        this.gc$invalidateMaintenanceCaches();
        MachineBlockEntity self = this.gc$self();
        if (this.gc$installedComponents != null) {
            int size = this.gc$installedComponents.size();
            if (this.gc$clientVisualCells.length != size) {
                this.gc$clientVisualCells = new byte[size];
            }
            for (int i = 0; i < size; i++) {
                ItemStack stack = this.gc$installedComponents.get(i);
                this.gc$clientVisualCells[i] = stack.isEmpty() ? (byte) -1 : (byte) Math.round(PartWearService.getIntegrity(stack));
            }
        }
        self.setChanged();
        Level level = self.getLevel();
        if (sendBlockUpdate && level != null && !level.isClientSide) {
            BlockState state = self.getBlockState();
            level.sendBlockUpdated(self.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public boolean gc$isEmShielded() {
        return this.gc$emShielded;
    }

    @Override
    public void gc$setEmShielded(boolean shielded) {
        if (this.gc$emShielded != shielded) {
            this.gc$emShielded = shielded;
            this.gc$self().setChanged();
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void gc$saveMaintenanceComponents(CompoundTag tag, HolderLookup.Provider lookup, CallbackInfo ci) {
        if (this.gc$emShielded) {
            tag.putBoolean(TAG_EM_SHIELDED, true);
        }
        if (!this.gc$componentsInitialized || this.gc$installedComponents == null) {
            return;
        }
        CompoundTag maint = new CompoundTag();
        maint.putBoolean(TAG_HARDCORE, this.gc$hardcoreLayout);
        ListTag list = new ListTag();
        for (int i = 0; i < this.gc$installedComponents.size(); i++) {
            ItemStack stack = this.gc$installedComponents.get(i);
            if (!stack.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putInt(TAG_SLOT_INDEX, i);
                Tag itemTag = stack.save(lookup);
                if (itemTag instanceof CompoundTag compoundItem) {
                    entry.put("item", compoundItem);
                    list.add(entry);
                }
            }
        }
        maint.put(TAG_SLOTS, list);
        tag.put(TAG_MAINTENANCE, maint);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void gc$loadMaintenanceComponents(CompoundTag tag, HolderLookup.Provider lookup, CallbackInfo ci) {
        this.gc$invalidateMaintenanceCaches();
        this.gc$emShielded = tag.getBoolean(TAG_EM_SHIELDED);
        // Client-side BER visual sync packet path (compact byte array from populateUpdateTag)
        if (tag.contains(TAG_VISUAL_CELLS, Tag.TAG_BYTE_ARRAY)) {
            this.gc$clientVisualCells = Arrays.copyOf(tag.getByteArray(TAG_VISUAL_CELLS), tag.getByteArray(TAG_VISUAL_CELLS).length);
        }

        MachineMaintenanceSpec spec = this.gc$getMaintenanceSpec();
        if (spec == null) {
            return;
        }

        if (tag.contains(TAG_MAINTENANCE, Tag.TAG_COMPOUND)) {
            CompoundTag maint = tag.getCompound(TAG_MAINTENANCE);
            this.gc$hardcoreLayout = maint.getBoolean(TAG_HARDCORE);
            int size = spec.slotCount(this.gc$hardcoreLayout);
            this.gc$installedComponents = NonNullList.withSize(size, ItemStack.EMPTY);
            if (maint.contains(TAG_SLOTS, Tag.TAG_LIST)) {
                ListTag list = maint.getList(TAG_SLOTS, Tag.TAG_COMPOUND);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag entry = list.getCompound(i);
                    int idx = entry.getInt(TAG_SLOT_INDEX);
                    if (idx >= 0 && idx < size && entry.contains("item", Tag.TAG_COMPOUND)) {
                        ItemStack parsed = ItemStack.parseOptional(lookup, entry.getCompound("item"));
                        this.gc$installedComponents.set(idx, parsed);
                    }
                }
            }
            this.gc$componentsInitialized = true;
            this.gc$clientVisualCells = new byte[size];
            for (int i = 0; i < size; i++) {
                ItemStack s = this.gc$installedComponents.get(i);
                this.gc$clientVisualCells[i] = s.isEmpty() ? (byte) -1 : (byte) Math.round(PartWearService.getIntegrity(s));
            }
        } else if (!this.gc$componentsInitialized
                && !tag.contains(TAG_VISUAL_CELLS, Tag.TAG_BYTE_ARRAY)
                && (this.gc$self().getLevel() == null || !this.gc$self().getLevel().isClientSide)) {
            // Backward compatibility: pre-Phase-3 saved machine migrating to any difficulty keeps 1x pre-installed part
            this.gc$hardcoreLayout = false;
            this.gc$installedComponents = NonNullList.withSize(1, ItemStack.EMPTY);
            this.gc$installedComponents.set(0, new ItemStack(spec.normalComponent()));
            this.gc$componentsInitialized = true;
            this.gc$clientVisualCells = new byte[]{100};
        }
    }
}
