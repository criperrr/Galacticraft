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

package dev.galacticraft.mod.content.item;

import dev.galacticraft.api.suit.SpaceSuitModule;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.wear.PartWear;
import dev.galacticraft.api.wear.PartWearService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Portable field maintenance kit restoring {@code +40%} integrity (capped at {@code 85%})
 * across all 4 GC5 domains:
 * <ul>
 *   <li>Right-click in air: repairs worn offhand part, equipped Space Suit armor, GearInventory modules,
 *       or carried worn vehicle/machine/rocket parts.</li>
 *   <li>Right-click on a {@code ModularVehicleEntity}: repairs its most worn installed hardpoint.</li>
 *   <li>Right-click on a maintained {@code MachineBlockEntity}: repairs its most worn internal component.</li>
 * </ul>
 * Never breaks or destroys parts; restores to {@code 100%} require the {@code AeroRefurbishmentBench}.
 */
public class AerospaceRepairKitItem extends Item {
    public static final int MAX_CHARGES = 8;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public AerospaceRepairKitItem(@NotNull Properties properties) {
        super(properties.stacksTo(1).durability(MAX_CHARGES));
    }

    @Override
    public boolean isValidRepairItem(@NotNull ItemStack toRepair, @NotNull ItemStack repair) {
        return repair.is(GCItems.COMPRESSED_ALUMINUM)
                || repair.is(GCItems.COMPRESSED_STEEL)
                || repair.is(GCItems.COMPRESSED_TIN);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack kit = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(kit, true);
        }

        ItemStack target = findBestFieldRepairTarget(player, hand);
        if (target.isEmpty()) {
            // Distinguish between "all parts already at >= 85% field cap" vs "nothing worn at all"
            boolean hasPartAboveFieldCap = hasAnyPartBetweenCapAndPristine(player, hand);
            if (hasPartAboveFieldCap) {
                player.displayClientMessage(
                        Component.translatable("message.galacticraft.repair_kit.cap_reached", Math.round(PartWearService.FIELD_REPAIR_CAP))
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
            } else {
                player.displayClientMessage(
                        Component.translatable("message.galacticraft.repair_kit.nothing_to_repair").withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
            return InteractionResultHolder.pass(kit);
        }

        // Prevent 1 charge from repairing an entire stack of 16 worn parts: split 1 unit if count > 1
        ItemStack repairedItem = target;
        boolean splitFromStack = target.getCount() > 1;
        if (splitFromStack) {
            repairedItem = target.split(1);
        }

        float before = PartWearService.getIntegrity(repairedItem);
        if (!PartWearService.repairField(repairedItem)) {
            if (splitFromStack) {
                target.grow(1);
            }
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.repair_kit.cap_reached", Math.round(PartWearService.FIELD_REPAIR_CAP))
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
            return InteractionResultHolder.pass(kit);
        }

        if (splitFromStack && !player.getInventory().add(repairedItem)) {
            player.drop(repairedItem, false);
        }
        // Sync GearInventory if a SpaceSuitModule or Accessory was repaired
        if (repairedItem.getItem() instanceof SpaceSuitModule || repairedItem.getItem() instanceof EvaRcsTankItem) {
            player.galacticraft$getGearInv().setChanged();
        }

        float after = PartWearService.getIntegrity(repairedItem);
        consumeCharge(player, hand, kit);
        level.playSound(null, player.blockPosition(), dev.galacticraft.mod.content.GCSounds.SUIT_REPAIR_TOOL, SoundSource.PLAYERS, 0.65F, 1.05F);
        player.displayClientMessage(
                Component.translatable("message.galacticraft.repair_kit.repaired", repairedItem.getHoverName(), Math.round(before), Math.round(after))
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return InteractionResultHolder.consume(kit);
    }

    private static boolean hasAnyPartBetweenCapAndPristine(@NotNull Player player, @NotNull InteractionHand kitHand) {
        float cap = PartWearService.FIELD_REPAIR_CAP - PartWear.PRISTINE_EPSILON;
        float pristine = PartWear.MAX_INTEGRITY - PartWear.PRISTINE_EPSILON;
        InteractionHand otherHand = kitHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);
        if (PartWearService.isWearablePart(other)) {
            float i = PartWearService.getIntegrity(other);
            if (i >= cap && i < pristine) return true;
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack st = player.getItemBySlot(slot);
            if (!st.isEmpty() && st.getItem() instanceof SpaceSuitPiece) {
                float i = PartWearService.getIntegrity(st);
                if (i >= cap && i < pristine) return true;
            }
        }
        Container gear = player.galacticraft$getGearInv();
        for (int idx = 0; idx < gear.getContainerSize(); idx++) {
            ItemStack st = gear.getItem(idx);
            if (!st.isEmpty() && PartWearService.isWearablePart(st)) {
                float i = PartWearService.getIntegrity(st);
                if (i >= cap && i < pristine) return true;
            }
        }
        for (int idx = 0; idx < player.getInventory().items.size(); idx++) {
            ItemStack st = player.getInventory().items.get(idx);
            if (!st.isEmpty() && PartWearService.isWearablePart(st)) {
                float i = PartWearService.getIntegrity(st);
                if (i >= cap && i < pristine) return true;
            }
        }
        return false;
    }

    /**
     * Consumes one charge from the kit without destroying it if the player is in Creative mode.
     */
    public static void consumeCharge(@NotNull Player player, @NotNull InteractionHand hand, @NotNull ItemStack kit) {
        if (!player.getAbilities().instabuild && kit.isDamageableItem()) {
            EquipmentSlot eqSlot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            kit.hurtAndBreak(1, player, eqSlot);
        }
    }

    /**
     * Priority order for handheld field repair:
     * 1. Opposite hand wearable part below 85%
     * 2. Most worn equipped Space Suit armor piece below 85%
     * 3. Most worn equipped Suit Module (GearInventory slots 8..11) below 85%
     * 4. Most worn wearable part (vehicle/machine/rocket/suit) in player inventory below 85%
     */
    public static @NotNull ItemStack findBestFieldRepairTarget(@NotNull Player player, @NotNull InteractionHand kitHand) {
        float threshold = PartWearService.FIELD_REPAIR_CAP - PartWear.PRISTINE_EPSILON;

        InteractionHand otherHand = kitHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);
        if (PartWearService.isWearablePart(other) && PartWearService.getIntegrity(other) < threshold) {
            return other;
        }

        ItemStack best = ItemStack.EMPTY;
        float lowest = threshold;

        // Equipped space suit pieces
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof SpaceSuitPiece) {
                float integrity = PartWearService.getIntegrity(stack);
                if (integrity < lowest) {
                    lowest = integrity;
                    best = stack;
                }
            }
        }

        // Equipped suit modules
        Container modules = player.galacticraft$getThermalArmor();
        if (modules != null) {
            int size = Math.min(4, modules.getContainerSize());
            for (int i = 0; i < size; i++) {
                ItemStack stack = modules.getItem(i);
                if (!stack.isEmpty() && stack.getItem() instanceof SpaceSuitModule) {
                    float integrity = PartWearService.getIntegrity(stack);
                    if (integrity < lowest) {
                        lowest = integrity;
                        best = stack;
                    }
                }
            }
        }

        if (!best.isEmpty()) {
            return best;
        }

        // Fallback: any worn wearable part in player inventory (extracted machine parts, vehicle parts, rocket parts)
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (!stack.isEmpty() && PartWearService.isWearablePart(stack)) {
                float integrity = PartWearService.getIntegrity(stack);
                if (integrity < lowest) {
                    lowest = integrity;
                    best = stack;
                }
            }
        }
        return best;
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        tooltip.add(Component.translatable("tooltip.galacticraft.repair_kit.charges", remaining, stack.getMaxDamage())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.repair_kit.desc",
                Math.round(PartWearService.FIELD_REPAIR_DELTA),
                Math.round(PartWearService.FIELD_REPAIR_CAP))
                .withStyle(ChatFormatting.GRAY));
    }
}
