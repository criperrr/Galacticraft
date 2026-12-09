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

import dev.galacticraft.api.item.Accessory;
import dev.galacticraft.mod.content.GCAccessorySlots;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Aerospace Engineer's Telemetry Goggles (Create-style inspection HUD + Hardcore visor upgrade).
 * <p>
 * Can be equipped either in the Helmet armor slot OR in {@code GearInventory} Accessory slots (4 to 7)
 * alongside any Space Suit helmet. Displays live machine/tank/wire/vehicle/rocket telemetry when
 * looking at aerospace blocks/entities, and restores essential numeric environmental readouts in
 * {@code HARDCORE} mode.
 */
public class SensorGlassesItem extends ArmorItem implements Accessory {
    public SensorGlassesItem(@NotNull Holder<ArmorMaterial> material, @NotNull Properties properties) {
        super(material, Type.HELMET, properties);
    }

    public static boolean isWearing(@NotNull LivingEntity entity) {
        if (entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SensorGlassesItem) {
            return true;
        }
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories != null) {
            for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
                if (accessories.getItem(i).getItem() instanceof SensorGlassesItem) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_IRON;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        // If wearing a space suit helmet already, quick-equip into an empty GearInventory accessory slot (4..7)
        ItemStack held = player.getItemInHand(hand);
        if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            Container gear = player.galacticraft$getGearInv();
            for (int slot = GCAccessorySlots.ACCESSORY_SLOT_START; slot <= GCAccessorySlots.ACCESSORY_SLOT_END; slot++) {
                if (gear.getItem(slot).isEmpty()) {
                    ItemStack toEquip = held.copyWithCount(1);
                    player.galacticraft$onEquipAccessory(ItemStack.EMPTY, toEquip);
                    if (!player.isCreative()) {
                        held.shrink(1);
                    }
                    gear.setItem(slot, toEquip);
                    return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
                }
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        tooltip.add(Component.translatable("tooltip.galacticraft.sensor_glasses.inspect").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.sensor_glasses.hardcore").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.galacticraft.sensor_glasses.slot_hint").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
