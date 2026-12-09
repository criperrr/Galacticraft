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

package dev.galacticraft.api.wear;

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.suit.SpaceSuitModule;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Predicate;

/**
 * Central service unifying {@link PartWear} and rocket {@link PartIntegrity} across all 4 GC5 domains:
 * Space Suits and Modules, Modular Vehicles, Replaceable Machine Components, and Modular Rockets.
 * <p>
 * Guarantees two core invariants:
 * <ol>
 *   <li>Pristine parts ({@code >= 99.99%}) omit {@link GCDataComponents#PART_WEAR} so stackable parts
 *       (wafers, vehicle wheels, fans) stay stackable while new.</li>
 *   <li>No part is ever destroyed or removed when integrity reaches {@code 0%}.</li>
 * </ol>
 */
public final class PartWearService {
    public static final float FIELD_REPAIR_DELTA = 40.0F;
    public static final float FIELD_REPAIR_CAP = 85.0F;

    private static volatile Predicate<Item> extraWearablePredicate = item -> false;

    private PartWearService() {
    }

    /**
     * Registers an implementation-side predicate identifying additional wearable items
     * (such as {@code VehiclePartItem}, {@code ModularRocketPartBlockItem}, and registered machine parts).
     */
    public static void setExtraWearablePredicate(@NotNull Predicate<Item> predicate) {
        extraWearablePredicate = predicate;
    }

    /**
     * {@return whether the given stack belongs to one of the 4 wear-tracked GC5 domains}
     */
    public static boolean isWearablePart(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.has(GCDataComponents.PART_WEAR) || stack.has(GCDataComponents.PART_INTEGRITY)) {
            return true;
        }
        Item item = stack.getItem();
        if (item instanceof SpaceSuitPiece || item instanceof SpaceSuitModule) {
            return true;
        }
        return extraWearablePredicate.test(item);
    }

    /**
     * Reads the unified integrity in {@code [0.0, 100.0]} for any stack, bridging rocket
     * {@link GCDataComponents#PART_INTEGRITY} automatically and defaulting to {@code 100.0F} if absent.
     */
    public static float getIntegrity(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0F;
        }
        PartWear wear = stack.get(GCDataComponents.PART_WEAR);
        if (wear != null) {
            return wear.integrity();
        }
        PartIntegrity rocketIntegrity = stack.get(GCDataComponents.PART_INTEGRITY);
        if (rocketIntegrity != null) {
            return (float) (rocketIntegrity.fraction() * PartWear.MAX_INTEGRITY);
        }
        return PartWear.MAX_INTEGRITY;
    }

    public static @NotNull PartWear getPartWear(@NotNull ItemStack stack) {
        return PartWear.of(getIntegrity(stack));
    }

    public static @NotNull WearState getState(@NotNull ItemStack stack) {
        return WearState.fromIntegrity(getIntegrity(stack));
    }

    public static float getEfficiency(@NotNull ItemStack stack, @NotNull GCModDifficulty difficulty) {
        if (stack.isEmpty()) {
            return 0.0F;
        }
        if (difficulty == GCModDifficulty.EASY) {
            return 1.0F;
        }
        return WearState.efficiencyForIntegrity(getIntegrity(stack), difficulty);
    }

    /**
     * Writes unified integrity to {@code stack}. Removes {@link GCDataComponents#PART_WEAR} when pristine
     * to preserve stackability, and mirrors changes onto {@link GCDataComponents#PART_INTEGRITY} when present.
     */
    public static void setIntegrity(@NotNull ItemStack stack, float integrity) {
        if (stack.isEmpty()) {
            return;
        }
        float clamped = Float.isFinite(integrity) ? Mth.clamp(integrity, 0.0F, PartWear.MAX_INTEGRITY) : PartWear.MAX_INTEGRITY;
        PartWear next = PartWear.of(clamped);

        if (next.isPristine()) {
            stack.remove(GCDataComponents.PART_WEAR);
        } else {
            stack.set(GCDataComponents.PART_WEAR, next);
        }

        PartIntegrity existingRocket = stack.get(GCDataComponents.PART_INTEGRITY);
        if (existingRocket != null) {
            stack.set(GCDataComponents.PART_INTEGRITY, next.toPartIntegrity(existingRocket.maxIntegrity()));
        }
    }

    /**
     * Applies difficulty-scaled wear to {@code stack}, never destroying the item at {@code 0%}.
     * In {@link GCModDifficulty#EASY} ({@code 0.0x}), this is a guaranteed no-op.
     *
     * @return the updated integrity in {@code [0.0, 100.0]}
     */
    public static float applyWear(@NotNull ItemStack stack, float baseWearAmount, @NotNull GCModDifficulty difficulty) {
        if (stack.isEmpty()) {
            return 0.0F;
        }
        float mult = difficulty.partWearMultiplier();
        if (mult <= 0.0F || baseWearAmount <= 0.0F) {
            return getIntegrity(stack);
        }
        float current = getIntegrity(stack);
        float next = Math.max(0.0F, current - (baseWearAmount * mult));
        if (Math.abs(next - current) > 0.0001F) {
            setIntegrity(stack, next);
        }
        return next;
    }

    /**
     * Field repair ({@code AerospaceRepairKit}): restores {@code +40%} up to the {@code 85%} field cap.
     *
     * @return {@code true} if integrity increased
     */
    public static boolean repairField(@NotNull ItemStack stack) {
        if (!isWearablePart(stack)) {
            return false;
        }
        float current = getIntegrity(stack);
        if (current >= FIELD_REPAIR_CAP - PartWear.PRISTINE_EPSILON) {
            return false;
        }
        float next = Math.min(FIELD_REPAIR_CAP, current + FIELD_REPAIR_DELTA);
        setIntegrity(stack, next);
        return next > current + 0.0001F;
    }

    /**
     * Base refurbishment ({@code AeroRefurbishmentBench}): restores integrity to {@code 100% NOMINAL}.
     *
     * @return {@code true} if integrity increased
     */
    public static boolean repairFull(@NotNull ItemStack stack) {
        if (!isWearablePart(stack)) {
            return false;
        }
        float current = getIntegrity(stack);
        if (current >= PartWear.MAX_INTEGRITY - PartWear.PRISTINE_EPSILON) {
            return false;
        }
        setIntegrity(stack, PartWear.MAX_INTEGRITY);
        return true;
    }

    /**
     * Appends a concise colored wear/integrity line to item tooltips when worn (or always if {@code showWhenPristine}).
     */
    public static void appendWearTooltip(@NotNull ItemStack stack, @NotNull List<Component> tooltip, boolean showWhenPristine) {
        if (stack.isEmpty()) {
            return;
        }
        float integrity = getIntegrity(stack);
        boolean pristine = integrity >= PartWear.MAX_INTEGRITY - PartWear.PRISTINE_EPSILON;
        if (pristine && !showWhenPristine) {
            return;
        }
        WearState state = WearState.fromIntegrity(integrity);
        int pct = Math.round(integrity);
        Component stateLabel = Component.translatable(state.translationKey()).withStyle(state.chatFormatting());
        tooltip.add(Component.translatable("tooltip.galacticraft.part_wear", pct, stateLabel).withStyle(ChatFormatting.GRAY));
    }
}
