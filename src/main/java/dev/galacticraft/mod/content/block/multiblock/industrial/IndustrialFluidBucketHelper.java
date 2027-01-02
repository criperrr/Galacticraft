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

package dev.galacticraft.mod.content.block.multiblock.industrial;

import dev.galacticraft.machinelib.api.storage.MachineFluidStorage;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Direct right-click bucket and fluid-canister interaction helper for GC5 industrial machines.
 *
 * <p>Uses Fabric Transfer API {@link FluidStorage#ITEM} and atomic {@link Transaction#openOuter()} blocks
 * to insert fluid from filled buckets/canisters into compatible input tanks or extract fluid into empty
 * buckets/canisters, respecting Creative vs Survival consumption semantics, playing authentic fluid
 * sounds, and firing an immediate client/BER sync callback.
 */
public final class IndustrialFluidBucketHelper {
    private IndustrialFluidBucketHelper() {
    }

    /**
     * Returns whether the held stack exposes Fabric {@link FluidStorage#ITEM} (buckets, canisters, fluid cells).
     */
    public static boolean isFluidContainerItem(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack)) != null;
    }

    /**
     * Attempts a direct right-click bucket/canister transfer against {@code fluidStorage}.
     *
     * <p>Order of operations:
     * <ol>
     *   <li>If the held container holds fluid, insert into the first compatible tank allowing player insertion.</li>
     *   <li>Otherwise, extract into the held container from the first non-empty output tank (falling back to
     *       any non-empty tank allowing player extraction).</li>
     * </ol>
     *
     * @return {@code true} if a transfer occurred (or on the client, if {@code fluidStorage} has tanks and
     *         the held item is a fluid container, preventing accidental world fluid placement)
     */
    public static boolean tryInteract(
            @NotNull Level level,
            @NotNull BlockPos soundPos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull MachineFluidStorage fluidStorage,
            @NotNull Runnable onChangedAndSync
    ) {
        if (fluidStorage.size() <= 0) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!isFluidContainerItem(held)) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }

        // 1) Try inserting fluid from held container into a compatible machine tank
        if (tryInsertFromHeld(level, soundPos, player, hand, held, fluidStorage, onChangedAndSync)) {
            return true;
        }

        // 2) Try extracting fluid from a machine tank into the held container
        return tryExtractToHeld(level, soundPos, player, hand, held, fluidStorage, onChangedAndSync);
    }

    private static boolean tryInsertFromHeld(
            @NotNull Level level,
            @NotNull BlockPos soundPos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull ItemStack held,
            @NotNull MachineFluidStorage fluidStorage,
            @NotNull Runnable onChangedAndSync
    ) {
        Storage<FluidVariant> probe = FluidStorage.ITEM.find(held, ContainerItemContext.withConstant(held));
        if (probe == null || !probe.supportsExtraction()) {
            return false;
        }

        FluidVariant heldFluid = FluidVariant.blank();
        long available = 0L;
        for (StorageView<FluidVariant> view : probe) {
            if (!view.isResourceBlank() && view.getAmount() > 0L) {
                heldFluid = view.getResource();
                available = view.getAmount();
                break;
            }
        }
        if (heldFluid.isBlank() || available <= 0L) {
            return false;
        }

        boolean isStandardBucket = held.getItem() instanceof BucketItem && !held.is(Items.BUCKET);
        long maxTransfer = isStandardBucket ? FluidConstants.BUCKET : Math.min(available, FluidConstants.BUCKET);

        for (int i = 0; i < fluidStorage.size(); i++) {
            FluidResourceSlot slot = fluidStorage.slot(i);
            if (!slot.transferMode().playerInsertion() || slot.isFull()) {
                continue;
            }
            if (!slot.getFilter().test(heldFluid.getFluid(), heldFluid.getComponents())) {
                continue;
            }
            if (!slot.isEmpty() && (slot.getResource() != heldFluid.getFluid()
                    || !Objects.equals(Objects.requireNonNullElse(slot.getComponents(), DataComponentPatch.EMPTY), heldFluid.getComponents()))) {
                continue;
            }
            long space = slot.getCapacity() - slot.getAmount();
            if (isStandardBucket && space < FluidConstants.BUCKET) {
                continue;
            }
            long ask = Math.min(space, maxTransfer);
            if (ask <= 0L) {
                continue;
            }

            if (player.isCreative()) {
                try (Transaction tx = Transaction.openOuter()) {
                    long inserted = slot.insert(heldFluid.getFluid(), heldFluid.getComponents(), ask, tx);
                    if (inserted > 0L && (!isStandardBucket || inserted == FluidConstants.BUCKET)) {
                        tx.commit();
                        playSound(level, soundPos, FluidVariantAttributes.getEmptySound(heldFluid));
                        onChangedAndSync.run();
                        return true;
                    }
                }
            } else {
                ItemStack currentHeld = player.getItemInHand(hand);
                Storage<FluidVariant> handStorage = FluidStorage.ITEM.find(currentHeld, ContainerItemContext.forPlayerInteraction(player, hand));
                if (handStorage == null) {
                    return false;
                }
                try (Transaction tx = Transaction.openOuter()) {
                    long extracted = handStorage.extract(heldFluid, ask, tx);
                    if (extracted > 0L) {
                        long inserted = slot.insert(heldFluid.getFluid(), heldFluid.getComponents(), extracted, tx);
                        if (inserted == extracted) {
                            tx.commit();
                            playSound(level, soundPos, FluidVariantAttributes.getEmptySound(heldFluid));
                            onChangedAndSync.run();
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean tryExtractToHeld(
            @NotNull Level level,
            @NotNull BlockPos soundPos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull ItemStack held,
            @NotNull MachineFluidStorage fluidStorage,
            @NotNull Runnable onChangedAndSync
    ) {
        Storage<FluidVariant> probe = FluidStorage.ITEM.find(held, ContainerItemContext.withConstant(held));
        if (probe == null || !probe.supportsInsertion()) {
            return false;
        }

        // Prefer pure OUTPUT slots first, then fall back to any other player-extractable slot
        for (int pass = 0; pass < 2; pass++) {
            boolean outputsOnly = (pass == 0);
            for (int i = 0; i < fluidStorage.size(); i++) {
                FluidResourceSlot slot = fluidStorage.slot(i);
                if (!slot.transferMode().playerExtraction() || slot.isEmpty() || slot.getResource() == null) {
                    continue;
                }
                boolean isOutputTank = !slot.transferMode().playerInsertion();
                if (outputsOnly != isOutputTank) {
                    continue;
                }
                if (extractSlotIntoHand(level, soundPos, player, hand, held, slot, onChangedAndSync)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean extractSlotIntoHand(
            @NotNull Level level,
            @NotNull BlockPos soundPos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull ItemStack held,
            @NotNull FluidResourceSlot slot,
            @NotNull Runnable onChangedAndSync
    ) {
        Fluid fluid = slot.getResource();
        if (fluid == null) {
            return false;
        }
        DataComponentPatch components = Objects.requireNonNullElse(slot.getComponents(), DataComponentPatch.EMPTY);
        FluidVariant variant = FluidVariant.of(fluid, components);
        boolean isEmptyBucket = held.is(Items.BUCKET);
        if (isEmptyBucket && slot.getAmount() < FluidConstants.BUCKET) {
            return false;
        }
        long ask = Math.min(slot.getAmount(), FluidConstants.BUCKET);
        if (ask <= 0L) {
            return false;
        }

        if (player.isCreative()) {
            // Verify the held container can actually accept this fluid variant before draining in Creative
            Storage<FluidVariant> probe = FluidStorage.ITEM.find(held, ContainerItemContext.withConstant(held));
            if (probe == null) {
                return false;
            }
            long acceptable;
            try (Transaction sim = Transaction.openOuter()) {
                acceptable = probe.insert(variant, ask, sim);
            }
            if (acceptable <= 0L || (isEmptyBucket && acceptable < FluidConstants.BUCKET)) {
                return false;
            }
            try (Transaction tx = Transaction.openOuter()) {
                long drained = slot.extract(fluid, components, acceptable, tx);
                if (drained > 0L) {
                    tx.commit();
                    playSound(level, soundPos, FluidVariantAttributes.getFillSound(variant));
                    onChangedAndSync.run();
                    return true;
                }
            }
            return false;
        }

        ItemStack currentHeld = player.getItemInHand(hand);
        Storage<FluidVariant> handStorage = FluidStorage.ITEM.find(currentHeld, ContainerItemContext.forPlayerInteraction(player, hand));
        if (handStorage == null) {
            return false;
        }
        try (Transaction tx = Transaction.openOuter()) {
            long accepted = handStorage.insert(variant, ask, tx);
            if (accepted > 0L) {
                long drained = slot.extract(fluid, components, accepted, tx);
                if (drained == accepted) {
                    tx.commit();
                    playSound(level, soundPos, FluidVariantAttributes.getFillSound(variant));
                    onChangedAndSync.run();
                    return true;
                }
            }
        }
        return false;
    }

    private static void playSound(@NotNull Level level, @NotNull BlockPos pos, @NotNull SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.9F, 1.0F);
    }
}
