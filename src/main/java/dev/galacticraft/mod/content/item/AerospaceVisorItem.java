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
 * Tier 1 Aerospace Visor (Create Goggles-style diegetic HUD for 3D sub-zones &amp; IE multiblocks).
 *
 * <p>Can be worn in the Helmet slot OR in {@code GearInventory} Accessory slots ({@code 4..7}),
 * and its diegetic HUD is also integrated automatically into any {@link SpaceSuitArmorItem} helmet.
 */
public class AerospaceVisorItem extends ArmorItem implements Accessory {
    public AerospaceVisorItem(@NotNull Holder<ArmorMaterial> material, @NotNull Properties properties) {
        super(material, Type.HELMET, properties);
    }

    /**
     * Returns {@code true} when the diegetic Aerospace Visor HUD should be active for {@code entity}:
     * wearing {@link AerospaceVisorItem} in {@code HEAD} or GC5 Accessory slots {@code 4..7},
     * OR wearing any {@link SpaceSuitArmorItem} helmet.
     */
    public static boolean isActive(@NotNull LivingEntity entity) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof AerospaceVisorItem || head.getItem() instanceof SpaceSuitArmorItem) {
            return true;
        }
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories != null) {
            for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
                if (accessories.getItem(i).getItem() instanceof AerospaceVisorItem) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public @NotNull Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_IRON;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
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
        tooltip.add(Component.translatable("tooltip.galacticraft.aerospace_visor.hud").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.aerospace_visor.suit_integrated").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
