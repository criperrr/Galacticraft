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

package dev.galacticraft.mod.client.render.vehicle;

import dev.galacticraft.api.vehicle.VehicleDerivedStats;
import dev.galacticraft.mod.client.GCKeyBinds;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.entity.vehicle.GCVehicle;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.network.c2s.VehicleControlActionPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Live non-blocking Glass-Cockpit Driving HUD &amp; direct hotkey controller for modular vehicles
 * (rovers, helicopters, and especially the Heavy Tracked Rocket Transporter-Erector).
 * Keeps WASD driving 100% active while showing engine, brake, headlights, battery, speed,
 * nearby platform proximity, and one-key {@code [U]} dock / hydraulic erection controls.
 */
@Environment(EnvType.CLIENT)
public final class VehicleDrivingHud {
    private static final double PAD_SCAN_RADIUS = 14.0;
    private static final float MIN_THIRD_PERSON_EXTRA = -1.5F;
    private static final float MAX_THIRD_PERSON_EXTRA = 26.0F;
    private static final float MIN_FIRST_PERSON_FOV_MULT = 0.35F;

    private static int cachedVehicleId = -1;
    private static int padScanCooldown = 0;
    private static ModularPadHost cachedNearestPad = null;
    private static float targetThirdPersonExtra = 0.0F;
    private static float currentThirdPersonExtra = 0.0F;
    private static float targetFirstPersonFovMult = 1.0F;
    private static float currentFirstPersonFovMult = 1.0F;

    private VehicleDrivingHud() {
    }

    public static void registerEvents() {
        ClientTickEvents.END_CLIENT_TICK.register(VehicleDrivingHud::onClientTick);
        HudRenderCallback.EVENT.register(VehicleDrivingHud::onRenderHud);
    }

    public static float getThirdPersonExtraDistance() {
        return currentThirdPersonExtra;
    }

    public static double getFirstPersonFovMultiplier() {
        return currentFirstPersonFovMult;
    }

    private static void onClientTick(@NotNull Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            cachedVehicleId = -1;
            cachedNearestPad = null;
            targetThirdPersonExtra = 0.0F;
            currentThirdPersonExtra = 0.0F;
            targetFirstPersonFovMult = 1.0F;
            currentFirstPersonFovMult = 1.0F;
            return;
        }
        if (mc.player.getVehicle() instanceof GCVehicle) {
            if (mc.screen == null) {
                boolean zoomIn = GCKeyBinds.VEHICLE_ZOOM_IN.isDown();
                boolean zoomOut = GCKeyBinds.VEHICLE_ZOOM_OUT.isDown();
                while (GCKeyBinds.VEHICLE_ZOOM_IN.consumeClick()) {
                    zoomIn = true;
                }
                while (GCKeyBinds.VEHICLE_ZOOM_OUT.consumeClick()) {
                    zoomOut = true;
                }
                if (zoomIn != zoomOut) {
                    if (mc.options.getCameraType().isFirstPerson()) {
                        float delta = zoomIn ? -0.04F : 0.04F;
                        targetFirstPersonFovMult = Mth.clamp(targetFirstPersonFovMult + delta, MIN_FIRST_PERSON_FOV_MULT, 1.0F);
                    } else {
                        float delta = zoomIn ? -0.60F : 0.60F;
                        targetThirdPersonExtra = Mth.clamp(targetThirdPersonExtra + delta, MIN_THIRD_PERSON_EXTRA, MAX_THIRD_PERSON_EXTRA);
                    }
                }
            } else {
                while (GCKeyBinds.VEHICLE_ZOOM_IN.consumeClick()) {
                }
                while (GCKeyBinds.VEHICLE_ZOOM_OUT.consumeClick()) {
                }
            }
            if (!mc.options.getCameraType().isFirstPerson()) {
                targetFirstPersonFovMult = 1.0F;
            }
            currentThirdPersonExtra = Mth.lerp(0.28F, currentThirdPersonExtra, targetThirdPersonExtra);
            currentFirstPersonFovMult = Mth.lerp(0.28F, currentFirstPersonFovMult, targetFirstPersonFovMult);
        } else {
            targetThirdPersonExtra = 0.0F;
            currentThirdPersonExtra = 0.0F;
            targetFirstPersonFovMult = 1.0F;
            currentFirstPersonFovMult = 1.0F;
            while (GCKeyBinds.VEHICLE_ZOOM_IN.consumeClick()) {
            }
            while (GCKeyBinds.VEHICLE_ZOOM_OUT.consumeClick()) {
            }
        }
        if (!(mc.player.getVehicle() instanceof ModularVehicleEntity vehicle)) {
            cachedVehicleId = -1;
            cachedNearestPad = null;
            while (GCKeyBinds.TRANSPORTER_DOCK_ACTION.consumeClick()) {
            }
            while (GCKeyBinds.TRANSPORTER_TILT_ACTION.consumeClick()) {
            }
            while (GCKeyBinds.VEHICLE_ENGINE_TOGGLE.consumeClick()) {
            }
            while (GCKeyBinds.VEHICLE_BRAKE_TOGGLE.consumeClick()) {
            }
            while (GCKeyBinds.VEHICLE_HEADLIGHTS_TOGGLE.consumeClick()) {
            }
            return;
        }

        if (vehicle.isRocketTransporter()) {
            if (cachedVehicleId != vehicle.getId() || --padScanCooldown <= 0) {
                cachedVehicleId = vehicle.getId();
                padScanCooldown = 4;
                cachedNearestPad = vehicle.findNearestPadHost(mc.level, PAD_SCAN_RADIUS);
            }
        } else {
            cachedVehicleId = vehicle.getId();
            cachedNearestPad = null;
        }

        if (mc.screen != null || vehicle.getControllingPassenger() != mc.player) {
            while (GCKeyBinds.TRANSPORTER_DOCK_ACTION.consumeClick()) {
            }
            while (GCKeyBinds.TRANSPORTER_TILT_ACTION.consumeClick()) {
            }
            while (GCKeyBinds.VEHICLE_ENGINE_TOGGLE.consumeClick()) {
            }
            while (GCKeyBinds.VEHICLE_BRAKE_TOGGLE.consumeClick()) {
            }
            while (GCKeyBinds.VEHICLE_HEADLIGHTS_TOGGLE.consumeClick()) {
            }
            return;
        }

        while (GCKeyBinds.TRANSPORTER_DOCK_ACTION.consumeClick()) {
            if (vehicle.isRocketTransporter()) {
                ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "rocket_dock_action", "", ""));
            }
        }
        while (GCKeyBinds.TRANSPORTER_TILT_ACTION.consumeClick()) {
            if (vehicle.isRocketTransporter()) {
                ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "rocket_tilt_toggle", "", ""));
            }
        }
        while (GCKeyBinds.VEHICLE_ENGINE_TOGGLE.consumeClick()) {
            ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "toggle_ignition", "", ""));
        }
        while (GCKeyBinds.VEHICLE_BRAKE_TOGGLE.consumeClick()) {
            ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "toggle_brake", "", ""));
        }
        while (GCKeyBinds.VEHICLE_HEADLIGHTS_TOGGLE.consumeClick()) {
            ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "toggle_headlights", "", ""));
        }
    }

    private static void onRenderHud(@NotNull GuiGraphics g, @NotNull DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        if (!(mc.player.getVehicle() instanceof ModularVehicleEntity vehicle)) {
            return;
        }
        // Fixed-wing airplanes already render FixedWingFlightHud at bottom-right
        if (vehicle.isFixedWing()) {
            return;
        }

        Font font = mc.font;
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();

        VehicleDerivedStats stats = vehicle.getDerivedStats();
        double kmh = Math.abs(vehicle.getSyncedSpeed()) * 72.0;
        long energy = vehicle.getConfiguration().storedEnergy();
        long cap = Math.max(1L, stats.energyCapacity());
        int batPct = Math.round(Mth.clamp((float) energy / (float) cap, 0.0F, 1.0F) * 100.0F);
        boolean tel = vehicle.isRocketTransporter();
        boolean telCarrying = tel && vehicle.hasCarriedRocket();

        int boxW = tel ? 214 : 186;
        int boxH = tel ? (telCarrying ? 132 : 116) : 64;
        int x = sw - boxW - 10;
        int y = sh - boxH - 12;

        g.fill(x, y, x + boxW, y + boxH, 0xCC101620);
        g.fill(x + 1, y + 1, x + boxW - 1, y + 3, tel ? 0xFFFFB84D : 0xFF2ED1FF);
        g.renderOutline(x, y, boxW, boxH, 0xFF475B75);

        // Header: Vehicle title + pressurization badge
        String title = Component.translatable(vehicle.getChassisDefinition().translationKey()).getString();
        if (font.width(title) > boxW - 58) {
            title = font.plainSubstrByWidth(title, boxW - 62) + "..";
        }
        g.drawString(font, title, x + 7, y + 6, 0xFFEAF6FF, false);
        String o2Tag = vehicle.isPressurizedCabin() ? "[O2]" : "[ABERTO]";
        int o2Col = vehicle.isPressurizedCabin() ? 0xFF5BF5A0 : 0xFFFFB84D;
        g.drawString(font, o2Tag, x + boxW - font.width(o2Tag) - 6, y + 6, o2Col, false);

        // Speed + Battery readout
        int batCol = batPct <= 15 ? 0xFFFF5252 : (batPct <= 40 ? 0xFFFFC14D : 0xFF5BF5A0);
        g.drawString(font, String.format(Locale.ROOT, "VEL %.0f km/h", kmh), x + 7, y + 18, 0xFF7CE8FF, false);
        String batTxt = String.format(Locale.ROOT, "BAT %d%%", batPct);
        g.drawString(font, batTxt, x + boxW - font.width(batTxt) - 6, y + 18, batCol, false);

        // Rocker status pills (non-blocking driving controls, live bound keys from Controls)
        String keyEngine = keyLabel(GCKeyBinds.VEHICLE_ENGINE_TOGGLE);
        String keyBrake = keyLabel(GCKeyBinds.VEHICLE_BRAKE_TOGGLE);
        String keyLights = keyLabel(GCKeyBinds.VEHICLE_HEADLIGHTS_TOGGLE);
        String keyPanel = keyLabel(GCKeyBinds.OPEN_VEHICLE_PANEL);
        int pillY = y + 31;
        int pw = (boxW - 20) / 3;
        drawPill(g, font, x + 6, pillY, pw, "[" + keyEngine + "] MOTOR", vehicle.isEngineRunning(), 0xFF3BF078);
        drawPill(g, font, x + 10 + pw, pillY, pw, "[" + keyBrake + "] FREIO", vehicle.isParkingBrakeOn(), 0xFFFF5A5A);
        drawPill(g, font, x + 14 + pw * 2, pillY, pw, "[" + keyLights + "] FAROL", vehicle.areHeadlightsOn(), 0xFF2ED1FF);

        if (!tel) {
            String hint = stats.hasAiCore()
                    ? "[" + keyPanel + "] Painel & IA  |  [WASD] Dirigir"
                    : "[" + keyPanel + "] Painel / Medidores  |  [WASD] Dirigir";
            g.drawString(font, hint, x + 7, y + 50, 0xFF8AA4BF, false);
            return;
        }

        // Rocket Transporter-Erector Strongback & Pad Dock module
        g.fill(x + 6, y + 48, x + boxW - 6, y + 49, 0xFF33445A);
        ModularPadHost nearestPad = (cachedVehicleId == vehicle.getId()) ? cachedNearestPad : null;

        String padLine;
        int padColor;
        if (nearestPad == null) {
            padLine = "PAD: Nenhum no alcance (14m)";
            padColor = 0xFF8AA4BF;
        } else {
            double dist = Math.sqrt(nearestPad.getPadCenterPos().distToCenterSqr(vehicle.position()));
            String kind = nearestPad.isLandingPadOnly()
                    ? "Zona de Pouso"
                    : (nearestPad.isHorizontalAssemblyPad() ? "Hangar Horiz." : "Hangar Vert.");
            String padName = nearestPad.getPadName().isBlank() ? kind : (nearestPad.getPadName() + " (" + kind + ")");
            padLine = String.format(Locale.ROOT, "PAD: %s (%.1fm)", padName, dist);
            if (font.width(padLine) > boxW - 14) {
                padLine = font.plainSubstrByWidth(padLine, boxW - 18) + "..";
            }
            padColor = 0xFFD9ECFF;
        }
        g.drawString(font, padLine, x + 7, y + 53, padColor, false);

        // Hydraulic Boom Angle / Erection bar
        float erect = vehicle.getErectProgress();
        int angleDeg = Math.round(erect * 90.0F);
        int erectMode = vehicle.getErectingMode();
        String boomTxt = vehicle.hasCarriedRocket()
                ? (erectMode != 0
                ? String.format(Locale.ROOT, (erectMode == 2 || erectMode == 4) ? "BAIXANDO %d° (%d%%)" : "ERGUENDO %d° (%d%%)", angleDeg, Math.round(erect * 100.0F))
                : (angleDeg < 10 ? "CARGA: DEITADO (0°)" : (angleDeg > 80 ? "CARGA: VERTICAL (90°)" : String.format(Locale.ROOT, "CARGA: %d°", angleDeg))))
                : "BERÇO: VAZIO";
        g.drawString(font, boomTxt, x + 7, y + 66, vehicle.hasCarriedRocket() ? 0xFFFFD166 : 0xFF9AC2E6, false);

        int barX = x + 7;
        int barY = y + 77;
        int barW = boxW - 14;
        g.fill(barX, barY, barX + barW, barY + 5, 0xFF0A0E14);
        g.renderOutline(barX, barY, barW, 5, 0xFF475B75);
        int fillW = Math.round((barW - 2) * Mth.clamp(erect, 0.0F, 1.0F));
        if (fillW > 0) {
            g.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 4, vehicle.isErecting() ? 0xFFFFB84D : 0xFF5BF5A0);
        }

        // Highlighted Dock / Erect action bar (reflecting live configured Controls keybind)
        String keyDock = keyLabel(GCKeyBinds.TRANSPORTER_DOCK_ACTION);
        String keyTilt = keyLabel(GCKeyBinds.TRANSPORTER_TILT_ACTION);
        String actionTxt;
        int actionColor;
        boolean ready;
        if (vehicle.isErecting()) {
            actionTxt = "SISTEMA HIDRÁULICO EM OPERAÇÃO...";
            actionColor = 0xFFFFB84D;
            ready = true;
        } else if (!vehicle.hasCarriedRocket()) {
            if (nearestPad != null && nearestPad.isRocketDocked()
                    && !(nearestPad instanceof HangarTerminalBlockEntity h && h.isAssemblyInProgress())) {
                actionTxt = "[" + keyDock + "] DOCK: PEGAR FOGUETE";
                actionColor = 0xFF2ED1FF;
                ready = true;
            } else {
                actionTxt = "[" + keyDock + "] DOCK: Aproxime-se de foguete";
                actionColor = 0xFF7088A3;
                ready = false;
            }
        } else if (nearestPad == null) {
            actionTxt = "[" + keyDock + "] Leve até Hangar ou Zona de Pouso";
            actionColor = 0xFF8AA4BF;
            ready = false;
        } else if (nearestPad.isRocketDocked()
                || (nearestPad instanceof HangarTerminalBlockEntity h && h.isAssemblyInProgress())) {
            actionTxt = "PAD DE DESTINO OCUPADO";
            actionColor = 0xFFFF5A5A;
            ready = false;
        } else if (vehicle.getCarriedRocketMaxDiameter() > nearestPad.getMaxRocketDiameter()) {
            actionTxt = String.format(Locale.ROOT, "FOGUETE %dx%d MAIOR QUE PAD %dx%d",
                    vehicle.getCarriedRocketMaxDiameter(), vehicle.getCarriedRocketMaxDiameter(),
                    nearestPad.getMaxRocketDiameter(), nearestPad.getMaxRocketDiameter());
            actionColor = 0xFFFF5A5A;
            ready = false;
        } else {
            float targetErect = nearestPad.isHorizontalAssemblyPad() ? 0.0F : 1.0F;
            if (targetErect > erect + 0.05F) {
                actionTxt = "[" + keyDock + "] ERGUER 90° & COLOCAR NO PAD";
            } else if (targetErect < erect - 0.05F) {
                actionTxt = "[" + keyDock + "] BAIXAR & COLOCAR NO PAD";
            } else {
                actionTxt = "[" + keyDock + "] COLOCAR FOGUETE NO PAD";
            }
            actionColor = 0xFF5BF5A0;
            ready = true;
        }

        int actY = y + 86;
        g.fill(barX, actY, barX + barW, actY + 14, ready ? 0xFF152736 : 0xFF131922);
        g.renderOutline(barX, actY, barW, 14, ready ? actionColor : 0xFF394B63);
        g.drawCenteredString(font, actionTxt, x + boxW / 2, actY + 3, actionColor);

        if (telCarrying) {
            int tiltY = actY + 16;
            boolean canManualTilt = (erectMode == 0 || erectMode == 3 || erectMode == 4);
            String tiltTxt = (erectMode == 3)
                    ? "[" + keyTilt + "] INVERTER -> DEITAR (0°)"
                    : (erectMode == 4 ? "[" + keyTilt + "] INVERTER -> ERGUER (90°)"
                    : (erect >= 0.5F ? "[" + keyTilt + "] DEITAR FOGUETE (0°)" : "[" + keyTilt + "] ERGUER FOGUETE (90°)"));
            int tiltCol = canManualTilt ? 0xFFFFD166 : 0xFF7088A3;
            g.fill(barX, tiltY, barX + barW, tiltY + 14, canManualTilt ? 0xFF211E14 : 0xFF131922);
            g.renderOutline(barX, tiltY, barW, 14, canManualTilt ? 0xFFFFB84D : 0xFF394B63);
            g.drawCenteredString(font, tiltTxt, x + boxW / 2, tiltY + 3, tiltCol);
            g.drawString(font, "[" + keyPanel + "] Painel / Medidores", x + 7, tiltY + 17, 0xFF7088A3, false);
        } else {
            g.drawString(font, "[" + keyPanel + "] Painel / Medidores", x + 7, y + 104, 0xFF7088A3, false);
        }
    }

    private static String keyLabel(KeyMapping mapping) {
        String raw = mapping.getTranslatedKeyMessage().getString();
        if (raw.isBlank()) {
            return "?";
        }
        String up = raw.toUpperCase(Locale.ROOT);
        return up.length() > 5 ? up.substring(0, 5) : up;
    }

    private static void drawPill(GuiGraphics g, Font font, int x, int y, int w, String label, boolean on, int accent) {
        g.fill(x, y, x + w, y + 13, on ? 0xFF1B2B3B : 0xFF131820);
        g.renderOutline(x, y, w, 13, on ? accent : 0xFF475B75);
        g.drawCenteredString(font, label, x + w / 2, y + 3, on ? accent : 0xFF7F94AB);
    }
}
