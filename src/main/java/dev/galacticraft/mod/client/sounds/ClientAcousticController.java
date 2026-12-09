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

package dev.galacticraft.mod.client.sounds;

import dev.galacticraft.api.item.Accessory;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.impl.accessor.SoundSystemAccessor;
import dev.galacticraft.impl.internal.mixin.client.SoundManagerAccessor;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberPart;
import dev.galacticraft.mod.content.entity.vehicle.LanderEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.tag.GCItemTags;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dynamic 4 Hz client acoustic physics controller updating {@link SoundSystemAccessor}:
 * <ul>
 *   <li>Breathable atmosphere, sealed habitat room, or pressurized cabin: {@code 1.00} full external audio.</li>
 *   <li>Vacuum with {@code FrequencyModule} equipped: {@code 1.00} crisp relayed audio via acoustic contact sensors.</li>
 *   <li>Vacuum inside closed Space Suit helmet (no Frequency Module): {@code 0.18} muffled tactile/bone conduction.</li>
 *   <li>Vacuum bare-headed without Frequency Module: {@code 0.00} true vacuum silence.</li>
 * </ul>
 * Internal helmet diegetic alerts ({@link DiegeticSuitSound}) always play at 100% clarity.
 */
@Environment(EnvType.CLIENT)
public final class ClientAcousticController {
    private static final float HELMET_CONDUCTION_VOLUME = 0.18F;
    private static final BlockPos.MutableBlockPos EYE_POS = new BlockPos.MutableBlockPos();
    private static float lastAppliedMultiplier = -1.0F;
    private static int tickCounter = 0;

    private ClientAcousticController() {
    }

    public static void clientTick(@NotNull Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            if (lastAppliedMultiplier != 1.0F) {
                applyMultiplier(mc, 1.0F);
            }
            return;
        }
        // Evaluate at 4 Hz (zero allocations)
        if ((++tickCounter % 5) != 0) {
            return;
        }

        float target = computeTargetMultiplier(level, player);
        if (Math.abs(target - lastAppliedMultiplier) > 0.01F) {
            applyMultiplier(mc, target);
        }
    }

    public static void reset() {
        lastAppliedMultiplier = -1.0F;
        tickCounter = 0;
    }

    private static float computeTargetMultiplier(@NotNull ClientLevel level, @NotNull LocalPlayer player) {
        if (player.isSpectator() || player.isCreative()) {
            return 1.0F;
        }
        // 1. Pressurized cabin or sealed breathable air always conducts sound normally!
        if (isInsidePressurizedCabin(player)) {
            return 1.0F;
        }
        EYE_POS.set(Mth.floor(player.getX()), Mth.floor(player.getEyeY()), Mth.floor(player.getZ()));
        if (level.getDefaultBreathable() || level.isBreathable(EYE_POS)) {
            return 1.0F;
        }

        // 2. Frequency Module (or hearing-enabling accessory) relays full external acoustic telemetry
        Container gear = player.galacticraft$getGearInv();
        if (gear != null) {
            for (int i = 0, size = gear.getContainerSize(); i < size; i++) {
                ItemStack stack = gear.getItem(i);
                if (!stack.isEmpty() && (stack.is(GCItemTags.FREQUENCY_MODULES)
                        || (stack.getItem() instanceof Accessory acc && acc.enablesHearing()))) {
                    return 1.0F;
                }
            }
        }

        // 3. Base atmospheric acoustic propagation from celestial body pressure
        Holder<CelestialBody<?, ?>> holder = level.galacticraft$getCelestialBody();
        float pressure = holder != null ? Mth.clamp(holder.value().atmosphere().pressure(), 0.0F, 1.0F) : 1.0F;

        // 4. Closed space suit helmet transmits muffled mechanical vibration through boots/suit structure
        boolean closedSuitHelmet = player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SpaceSuitPiece
                && !PlayerVisorAttachment.isVisorOpen(player);
        if (closedSuitHelmet) {
            return Math.max(pressure, HELMET_CONDUCTION_VOLUME);
        }
        return pressure;
    }

    private static boolean isInsidePressurizedCabin(@NotNull LocalPlayer player) {
        if (player.isInCryoSleep()) {
            return true;
        }
        var block = player.getInBlockState().getBlock();
        if (block instanceof CryogenicChamberBlock || block instanceof CryogenicChamberPart) {
            return true;
        }
        Entity vehicle = player.getVehicle();
        return (vehicle instanceof ModularVehicleEntity mv && mv.isPressurizedCabin())
                || vehicle instanceof ModularRocketFlightEntity
                || vehicle instanceof LanderEntity;
    }

    private static void applyMultiplier(@NotNull Minecraft mc, float multiplier) {
        lastAppliedMultiplier = multiplier;
        var soundSystem = ((SoundManagerAccessor) mc.getSoundManager()).getSoundSystem();
        if (soundSystem instanceof SoundSystemAccessor accessor) {
            accessor.galacticraft$updateAtmosphericVolumeMultiplier(multiplier);
        }
    }
}
