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

import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.client.environment.ClientEnvironmentState;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.item.InfiniteOxygenTankItem;
import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

/**
 * Zero-allocation client diegetic audio controller driving:
 * <ul>
 *   <li>Dynamic stochastic Geiger-Muller clicks proportional to {@code radiationMSvPerHour} (0.8..18 Hz).</li>
 *   <li>Decompression / hyperbaric Master Caution klaxon during active pressure breach countdown.</li>
 *   <li>Thermal caution double-chime during hypothermia / hyperthermia stress.</li>
 *   <li>Low-O2 reserve and Primary-to-SOP (Tank 2) switchover chime.</li>
 *   <li>Looping cold-gas N2 thruster hiss during active EVA RCS burns.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class ClientHazardAudioController {
    private static final Random RNG = new Random();

    private static float geigerAccum = 0.0F;
    private static int decompCooldown = 0;
    private static int thermalCooldown = 0;
    private static int oxygenLowCooldown = 0;
    private static boolean prevTank1HadOxygen = false;
    private static boolean rcsFiringNow = false;
    private static @Nullable DiegeticSuitSound.RcsThrusterLoop activeRcsLoop = null;
    private static int o2CheckCounter = 0;

    private ClientHazardAudioController() {
    }

    public static void setRcsFiring(boolean firing) {
        rcsFiringNow = firing;
    }

    public static void reset() {
        geigerAccum = 0.0F;
        decompCooldown = 0;
        thermalCooldown = 0;
        oxygenLowCooldown = 0;
        prevTank1HadOxygen = false;
        rcsFiringNow = false;
        activeRcsLoop = null;
        o2CheckCounter = 0;
    }

    public static void clientTick(@NotNull Minecraft mc) {
        LocalPlayer player = mc.player;
        if (mc.isPaused() || mc.level == null || player == null || !player.isAlive()) {
            stopRcsLoop();
            return;
        }

        // 1. RCS cold-gas thruster loop (works in Creative too so players can hear thrusters!)
        tickRcsAudio(mc, player);

        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        if (decompCooldown > 0) decompCooldown--;
        if (thermalCooldown > 0) thermalCooldown--;
        if (oxygenLowCooldown > 0) oxygenLowCooldown--;

        PlayerEnvironmentSyncPayload data = ClientEnvironmentState.getLatest();
        if (data != null) {
            tickGeigerCounter(mc, data);
            tickDecompressionAlarm(mc, data);
            tickThermalAlert(mc, data);
        }

        // Check O2 SOP switchover / low oxygen at 2 Hz
        if ((++o2CheckCounter % 10) == 0) {
            tickOxygenAlerts(mc, player, data);
        }
    }

    private static void tickRcsAudio(@NotNull Minecraft mc, @NotNull LocalPlayer player) {
        if (rcsFiringNow) {
            if (activeRcsLoop == null || !mc.getSoundManager().isActive(activeRcsLoop)) {
                activeRcsLoop = new DiegeticSuitSound.RcsThrusterLoop(player);
                mc.getSoundManager().play(activeRcsLoop);
            }
            activeRcsLoop.setFiring(true);
        } else if (activeRcsLoop != null) {
            activeRcsLoop.setFiring(false);
            if (!mc.getSoundManager().isActive(activeRcsLoop)) {
                activeRcsLoop = null;
            }
        }
        // Reset per-tick flag; LocalPlayerMixin refreshes it every tick while thrust/brake is active
        rcsFiringNow = false;
    }

    private static void stopRcsLoop() {
        if (activeRcsLoop != null) {
            activeRcsLoop.setFiring(false);
            activeRcsLoop = null;
        }
        rcsFiringNow = false;
    }

    private static void tickGeigerCounter(@NotNull Minecraft mc, @NotNull PlayerEnvironmentSyncPayload data) {
        float rad = data.radiationMSvPerHour();
        if (rad < 0.35F) {
            geigerAccum = 0.0F;
            return;
        }
        // Logarithmic cadence: 0.5 mSv/h -> ~0.8 Hz, 10 mSv/h -> ~4.2 Hz, 500 mSv/h (Io) -> ~16 Hz
        float clicksPerSec = Mth.clamp(0.8F + (float) Math.log10(1.0D + rad * 3.0D) * 4.8F, 0.8F, 16.5F);
        geigerAccum += clicksPerSec * 0.05F * (0.65F + RNG.nextFloat() * 0.70F);
        if (geigerAccum >= 1.0F) {
            geigerAccum -= 1.0F;
            if (geigerAccum > 1.0F) {
                geigerAccum = 0.0F;
            }
            float vol = Mth.clamp(0.18F + (clicksPerSec / 16.5F) * 0.24F, 0.18F, 0.42F);
            float pitch = 0.90F + RNG.nextFloat() * 0.32F;
            mc.getSoundManager().play(DiegeticSuitSound.oneShot(GCSounds.SUIT_GEIGER_CLICK, vol, pitch));
        }
    }

    private static void tickDecompressionAlarm(@NotNull Minecraft mc, @NotNull PlayerEnvironmentSyncPayload data) {
        boolean sheltered = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHELTERED);
        boolean activeBreach = !sheltered && (data.pressureGraceTicks() > 0 || data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_DANGER));
        if (!activeBreach || decompCooldown > 0) {
            return;
        }
        boolean critical = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_DANGER);
        decompCooldown = critical ? 24 : 42;
        mc.getSoundManager().play(DiegeticSuitSound.oneShot(
                GCSounds.SUIT_DECOMPRESSION_ALARM,
                critical ? 0.46F : 0.32F,
                critical ? 1.12F : 1.00F
        ));
    }

    private static void tickThermalAlert(@NotNull Minecraft mc, @NotNull PlayerEnvironmentSyncPayload data) {
        boolean danger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_TEMP_DANGER);
        boolean stressed = danger || data.bodyTempC() <= 35.0F || data.bodyTempC() >= 39.0F;
        if (!stressed || thermalCooldown > 0) {
            return;
        }
        thermalCooldown = danger ? 75 : 130;
        float pitch = data.bodyTempC() < 36.5F ? 0.88F : 1.12F;
        mc.getSoundManager().play(DiegeticSuitSound.oneShot(
                GCSounds.SUIT_THERMAL_ALERT,
                danger ? 0.38F : 0.26F,
                pitch
        ));
    }

    private static void tickOxygenAlerts(@NotNull Minecraft mc, @NotNull LocalPlayer player, @Nullable PlayerEnvironmentSyncPayload data) {
        if (mc.level == null || mc.level.getDefaultBreathable()) {
            prevTank1HadOxygen = false;
            return;
        }
        if (data != null && data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHELTERED)) {
            return;
        }
        Container tanks = player.galacticraft$getOxygenTanks();
        if (tanks == null || tanks.getContainerSize() < 2) {
            return;
        }
        long amt1 = getTankOxygen(tanks.getItem(0));
        long cap1 = getTankCapacity(tanks.getItem(0));
        long amt2 = getTankOxygen(tanks.getItem(1));
        long cap2 = getTankCapacity(tanks.getItem(1));
        if (amt1 == Long.MAX_VALUE || amt2 == Long.MAX_VALUE) {
            return;
        }
        // Detect Primary Tank (slot 0) exhaustion switchover to Secondary Oxygen Pack (SOP, slot 1)
        if (prevTank1HadOxygen && amt1 == 0L && amt2 > 0L && oxygenLowCooldown == 0) {
            oxygenLowCooldown = 140;
            mc.getSoundManager().play(DiegeticSuitSound.oneShot(GCSounds.SUIT_OXYGEN_LOW, 0.38F, 1.08F));
        }
        prevTank1HadOxygen = amt1 > 0L;

        long totalCap = cap1 + cap2;
        long totalAmt = amt1 + amt2;
        if (totalCap > 0L && totalAmt > 0L && ((float) totalAmt / (float) totalCap) < 0.20F && oxygenLowCooldown == 0) {
            oxygenLowCooldown = 180;
            mc.getSoundManager().play(DiegeticSuitSound.oneShot(GCSounds.SUIT_OXYGEN_LOW, 0.36F, 0.94F));
        }
    }

    private static long getTankOxygen(@NotNull ItemStack stack) {
        if (stack.isEmpty()) return 0L;
        if (stack.getItem() instanceof InfiniteOxygenTankItem) return Long.MAX_VALUE;
        Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
        if (storage == null) return 0L;
        long amt = 0L;
        for (StorageView<FluidVariant> view : storage) {
            if (!view.isResourceBlank() && view.getResource().getFluid() == Gases.OXYGEN) {
                amt += view.getAmount();
            }
        }
        return amt;
    }

    private static long getTankCapacity(@NotNull ItemStack stack) {
        if (stack.isEmpty()) return 0L;
        if (stack.getItem() instanceof InfiniteOxygenTankItem) return Long.MAX_VALUE;
        Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
        if (storage == null) return 0L;
        long cap = 0L;
        for (StorageView<FluidVariant> view : storage) {
            if (view.isResourceBlank() || view.getResource().getFluid() == Gases.OXYGEN) {
                cap += view.getCapacity();
            }
        }
        return cap;
    }
}
