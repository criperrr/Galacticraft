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

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.content.entity.orbital.OrbitalZeroGMovementHelper;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * NASA EMU-inspired UHF / S-Band EVA transceiver and acoustic contact relay.
 * <ul>
 *   <li>Restores crisp relayed external audio in vacuum environments via suit acoustic sensors.</li>
 *   <li>Supports 16 selectable radio channels (1..16) persisted via {@link GCDataComponents#RADIO_CHANNEL}.</li>
 *   <li>Performs active UHF beacon sweeps (Sneak + Right-Click) locating nearby pressurized rovers,
 *       rockets, and orbital station cores with distance and cardinal bearing.</li>
 * </ul>
 */
public class FrequencyModuleItem extends AccessoryItem {
    public static final int MIN_CHANNEL = 1;
    public static final int MAX_CHANNEL = 16;
    private static final int SCAN_COOLDOWN_TICKS = 40;

    public FrequencyModuleItem(@NotNull Properties settings) {
        super(settings, SoundEvents.ARMOR_EQUIP_IRON);
    }

    @Override
    public boolean enablesHearing() {
        return true;
    }

    public static int getChannel(@NotNull ItemStack stack) {
        Integer ch = stack.get(GCDataComponents.RADIO_CHANNEL);
        return ch != null ? Mth.clamp(ch, MIN_CHANNEL, MAX_CHANNEL) : MIN_CHANNEL;
    }

    public static int cycleChannel(@NotNull ItemStack stack) {
        int next = getChannel(stack) + 1;
        if (next > MAX_CHANNEL) {
            next = MIN_CHANNEL;
        }
        stack.set(GCDataComponents.RADIO_CHANNEL, next);
        return next;
    }

    public static boolean hasEquipped(@NotNull LivingEntity entity) {
        Container accessories = entity.galacticraft$getAccessories();
        if (accessories == null) {
            return false;
        }
        for (int i = 0, size = accessories.getContainerSize(); i < size; i++) {
            ItemStack stack = accessories.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof FrequencyModuleItem) {
                return true;
            }
        }
        return false;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                int channel = cycleChannel(stack);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.35F, 1.35F);
                performBeaconSweep(serverLevel, serverPlayer, channel);
                player.getCooldowns().addCooldown(this, SCAN_COOLDOWN_TICKS);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    /**
     * Sweeps within 256m (surface) or 512m (orbital station) for rockets, modular vehicles,
     * and the orbital station core beacon, reporting distance and compass bearing.
     */
    public static void performBeaconSweep(@NotNull ServerLevel level, @NotNull ServerPlayer player, int channel) {
        Holder<CelestialBody<?, ?>> body = level.galacticraft$getCelestialBody();
        boolean isSatellite = body != null && body.value().isSatellite();
        double range = isSatellite ? 512.0D : 256.0D;

        String bestLabel = null;
        double bestDistSqr = range * range;
        double bestDx = 0.0D;
        double bestDz = 0.0D;

        if (isSatellite) {
            double dx = OrbitalZeroGMovementHelper.STATION_CORE_X - player.getX();
            double dy = OrbitalZeroGMovementHelper.STATION_CORE_Y - player.getY();
            double dz = OrbitalZeroGMovementHelper.STATION_CORE_Z - player.getZ();
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq > 16.0D && dSq < bestDistSqr) {
                bestDistSqr = dSq;
                bestDx = dx;
                bestDz = dz;
                bestLabel = "Station Core";
            }
        }

        AABB searchBox = player.getBoundingBox().inflate(range);
        List<ModularRocketFlightEntity> rockets = level.getEntitiesOfClass(ModularRocketFlightEntity.class, searchBox);
        for (ModularRocketFlightEntity rocket : rockets) {
            if (rocket == player.getVehicle()) {
                continue;
            }
            double dSq = rocket.distanceToSqr(player);
            if (dSq < bestDistSqr) {
                bestDistSqr = dSq;
                bestDx = rocket.getX() - player.getX();
                bestDz = rocket.getZ() - player.getZ();
                bestLabel = "Rocket";
            }
        }

        List<ModularVehicleEntity> vehicles = level.getEntitiesOfClass(ModularVehicleEntity.class, searchBox);
        for (ModularVehicleEntity vehicle : vehicles) {
            if (vehicle == player.getVehicle()) {
                continue;
            }
            double dSq = vehicle.distanceToSqr(player);
            if (dSq < bestDistSqr) {
                bestDistSqr = dSq;
                bestDx = vehicle.getX() - player.getX();
                bestDz = vehicle.getZ() - player.getZ();
                bestLabel = vehicle.isPressurizedCabin() ? "Pressurized Rover" : "Vehicle";
            }
        }

        String chStr = String.format(Locale.ROOT, "CH-%02d", channel);
        if (bestLabel != null) {
            int meters = Math.max(1, (int) Math.round(Math.sqrt(bestDistSqr)));
            String cardinal = toCardinal(bestDx, bestDz);
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.frequency_module.beacon_locked", chStr, bestLabel, meters, cardinal)
                            .withStyle(ChatFormatting.AQUA),
                    true
            );
        } else {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.frequency_module.no_beacon", chStr, (int) range)
                            .withStyle(ChatFormatting.GRAY),
                    true
            );
        }
    }

    private static String toCardinal(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(-dx, dz)); // 0 = South, 180 = North, -90 = East, 90 = West
        if (angle < 0.0D) {
            angle += 360.0D;
        }
        String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        return dirs[(int) Math.round(angle / 45.0D) % 8];
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag type
    ) {
        tooltip.add(Component.translatable(
                "tooltip.galacticraft.frequency_module.channel",
                String.format(Locale.ROOT, "CH-%02d", getChannel(stack))
        ).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.galacticraft.frequency_module.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.galacticraft.frequency_module.scan_hint").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, context, tooltip, type);
    }
}
