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

package dev.galacticraft.mod.client;

import dev.galacticraft.api.rocket.assembly.AttachmentNode.RadialSymmetry;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.attachments.ManualReaderAttachment;
import dev.galacticraft.mod.client.gui.screen.ingame.CelestialSelectionScreen;
import dev.galacticraft.mod.client.gui.screen.manual.AerospaceManualScreen;
import dev.galacticraft.mod.client.gui.screen.manual.ResearchUnlockToast;
import dev.galacticraft.mod.client.render.astro.ClientTelescopeController;
import dev.galacticraft.mod.client.render.rocket.ClientRocketRemoteController;
import dev.galacticraft.mod.client.render.rocket.part.RocketPartPlacementPreviewRenderer;
import dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.network.c2s.ModularRocketControlPayload;
import dev.galacticraft.mod.network.c2s.OpenRocketPayload;
import dev.galacticraft.mod.network.c2s.ToggleVisorPayload;
import dev.galacticraft.mod.network.c2s.UpdateManualStatePayload;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

@SuppressWarnings("UnstableApiUsage")
public class GCKeyBinds {
    public static final String CATEGORY_GALACTICRAFT = "key.categories.galacticraft";

    public static final KeyMapping OPEN_CELESTIAL_SCREEN = new KeyMapping(Translations.Keybindings.OPEN_CELESTIAL_SCREEN, GLFW.GLFW_KEY_M, CATEGORY_GALACTICRAFT);
    public static final KeyMapping OPEN_ROCKET_INVENTORY = new KeyMapping(Translations.Keybindings.ROCKET_INVENTORY, GLFW.GLFW_KEY_F, CATEGORY_GALACTICRAFT);
    public static final KeyMapping OPEN_AEROSPACE_MANUAL = new KeyMapping(Translations.Keybindings.OPEN_AEROSPACE_MANUAL, GLFW.GLFW_KEY_G, CATEGORY_GALACTICRAFT);
    public static final KeyMapping CYCLE_ROCKET_SYMMETRY = new KeyMapping("key.galacticraft.cycle_rocket_symmetry", GLFW.GLFW_KEY_R, CATEGORY_GALACTICRAFT);
    public static final KeyMapping ROCKET_LES_ABORT = new KeyMapping("key.galacticraft.rocket_les_abort", GLFW.GLFW_KEY_BACKSPACE, CATEGORY_GALACTICRAFT);
    public static final KeyMapping ROCKET_LANDING_GEAR = new KeyMapping("key.galacticraft.rocket_landing_gear", GLFW.GLFW_KEY_N, CATEGORY_GALACTICRAFT);
    public static final KeyMapping TOGGLE_SUIT_VISOR = new KeyMapping("key.galacticraft.toggle_suit_visor", GLFW.GLFW_KEY_V, CATEGORY_GALACTICRAFT);
    public static final KeyMapping TOGGLE_EVA_RCS = new KeyMapping("key.galacticraft.toggle_eva_rcs", GLFW.GLFW_KEY_H, CATEGORY_GALACTICRAFT);
    public static final KeyMapping RCS_STABILIZE = new KeyMapping("key.galacticraft.rcs_stabilize", GLFW.GLFW_KEY_Z, CATEGORY_GALACTICRAFT);
    public static final KeyMapping ROCKET_ENGINE_CUTOFF = new KeyMapping("key.galacticraft.rocket_engine_cutoff", GLFW.GLFW_KEY_X, CATEGORY_GALACTICRAFT);
    public static final KeyMapping ROCKET_DEPLOY_PAYLOAD = new KeyMapping("key.galacticraft.rocket_deploy_payload", GLFW.GLFW_KEY_J, CATEGORY_GALACTICRAFT);
    public static final KeyMapping OPEN_VEHICLE_PANEL = new KeyMapping("key.galacticraft.vehicle_panel", GLFW.GLFW_KEY_P, CATEGORY_GALACTICRAFT);
    public static final KeyMapping AIRCRAFT_THROTTLE_UP = new KeyMapping("key.galacticraft.aircraft_throttle_up", GLFW.GLFW_KEY_R, CATEGORY_GALACTICRAFT);
    public static final KeyMapping AIRCRAFT_THROTTLE_DOWN = new KeyMapping("key.galacticraft.aircraft_throttle_down", GLFW.GLFW_KEY_C, CATEGORY_GALACTICRAFT);
    public static final KeyMapping AIRCRAFT_THROTTLE_CUTOFF = new KeyMapping("key.galacticraft.aircraft_throttle_cutoff", GLFW.GLFW_KEY_X, CATEGORY_GALACTICRAFT);
    public static final KeyMapping TRANSPORTER_DOCK_ACTION = new KeyMapping("key.galacticraft.transporter_dock", GLFW.GLFW_KEY_U, CATEGORY_GALACTICRAFT);
    public static final KeyMapping TRANSPORTER_TILT_ACTION = new KeyMapping("key.galacticraft.transporter_tilt", GLFW.GLFW_KEY_O, CATEGORY_GALACTICRAFT);
    public static final KeyMapping VEHICLE_ENGINE_TOGGLE = new KeyMapping("key.galacticraft.vehicle_ignition", GLFW.GLFW_KEY_I, CATEGORY_GALACTICRAFT);
    public static final KeyMapping VEHICLE_BRAKE_TOGGLE = new KeyMapping("key.galacticraft.vehicle_brake", GLFW.GLFW_KEY_B, CATEGORY_GALACTICRAFT);
    public static final KeyMapping VEHICLE_HEADLIGHTS_TOGGLE = new KeyMapping("key.galacticraft.vehicle_headlights", GLFW.GLFW_KEY_L, CATEGORY_GALACTICRAFT);
    public static final KeyMapping VEHICLE_ZOOM_IN = new KeyMapping("key.galacticraft.vehicle_zoom_in", GLFW.GLFW_KEY_KP_ADD, CATEGORY_GALACTICRAFT);
    public static final KeyMapping VEHICLE_ZOOM_OUT = new KeyMapping("key.galacticraft.vehicle_zoom_out", GLFW.GLFW_KEY_KP_SUBTRACT, CATEGORY_GALACTICRAFT);

    public static void register() {
        KeyBindingHelper.registerKeyBinding(OPEN_CELESTIAL_SCREEN);
        KeyBindingHelper.registerKeyBinding(OPEN_ROCKET_INVENTORY);
        KeyBindingHelper.registerKeyBinding(OPEN_AEROSPACE_MANUAL);
        KeyBindingHelper.registerKeyBinding(CYCLE_ROCKET_SYMMETRY);
        KeyBindingHelper.registerKeyBinding(ROCKET_LES_ABORT);
        KeyBindingHelper.registerKeyBinding(ROCKET_LANDING_GEAR);
        KeyBindingHelper.registerKeyBinding(TOGGLE_SUIT_VISOR);
        KeyBindingHelper.registerKeyBinding(TOGGLE_EVA_RCS);
        KeyBindingHelper.registerKeyBinding(RCS_STABILIZE);
        KeyBindingHelper.registerKeyBinding(ROCKET_ENGINE_CUTOFF);
        KeyBindingHelper.registerKeyBinding(ROCKET_DEPLOY_PAYLOAD);
        KeyBindingHelper.registerKeyBinding(OPEN_VEHICLE_PANEL);
        KeyBindingHelper.registerKeyBinding(AIRCRAFT_THROTTLE_UP);
        KeyBindingHelper.registerKeyBinding(AIRCRAFT_THROTTLE_DOWN);
        KeyBindingHelper.registerKeyBinding(AIRCRAFT_THROTTLE_CUTOFF);
        KeyBindingHelper.registerKeyBinding(TRANSPORTER_DOCK_ACTION);
        KeyBindingHelper.registerKeyBinding(TRANSPORTER_TILT_ACTION);
        KeyBindingHelper.registerKeyBinding(VEHICLE_ENGINE_TOGGLE);
        KeyBindingHelper.registerKeyBinding(VEHICLE_BRAKE_TOGGLE);
        KeyBindingHelper.registerKeyBinding(VEHICLE_HEADLIGHTS_TOGGLE);
        KeyBindingHelper.registerKeyBinding(VEHICLE_ZOOM_IN);
        KeyBindingHelper.registerKeyBinding(VEHICLE_ZOOM_OUT);
    }

    public static void handleKeybinds(Minecraft client) {
        if (client.level != null && client.player != null) {
            if (ClientDroneRemoteController.isActive() || ClientRocketRemoteController.isActive()
                    || ClientTelescopeController.isActive()
                    || dev.galacticraft.mod.client.gui.screen.manual.AstroCamController.isActive()) {
                while (OPEN_CELESTIAL_SCREEN.consumeClick()) {
                }
                while (OPEN_ROCKET_INVENTORY.consumeClick()) {
                }
                while (OPEN_AEROSPACE_MANUAL.consumeClick()) {
                }
                while (CYCLE_ROCKET_SYMMETRY.consumeClick()) {
                }
                while (ROCKET_LES_ABORT.consumeClick()) {
                }
                while (ROCKET_LANDING_GEAR.consumeClick()) {
                }
                while (TOGGLE_SUIT_VISOR.consumeClick()) {
                }
                while (TOGGLE_EVA_RCS.consumeClick()) {
                }
                while (ROCKET_ENGINE_CUTOFF.consumeClick()) {
                }
                while (OPEN_VEHICLE_PANEL.consumeClick()) {
                }
                while (AIRCRAFT_THROTTLE_CUTOFF.consumeClick()) {
                }
                while (TRANSPORTER_DOCK_ACTION.consumeClick()) {
                }
                while (TRANSPORTER_TILT_ACTION.consumeClick()) {
                }
                while (VEHICLE_ENGINE_TOGGLE.consumeClick()) {
                }
                while (VEHICLE_BRAKE_TOGGLE.consumeClick()) {
                }
                while (VEHICLE_HEADLIGHTS_TOGGLE.consumeClick()) {
                }
                while (VEHICLE_ZOOM_IN.consumeClick()) {
                }
                while (VEHICLE_ZOOM_OUT.consumeClick()) {
                }
                return;
            }
            if (client.screen == null) {
                ModularRocketFlightEntity modularRocket = client.player.getVehicle() instanceof ModularRocketFlightEntity r ? r : null;
                if (modularRocket != null) {
                    while (ROCKET_LES_ABORT.consumeClick()) {
                        ClientPlayNetworking.send(new ModularRocketControlPayload(
                                modularRocket.getId(), 0.0F, 0.0F, 0.0F, ModularRocketControlPayload.FLAG_LES_ABORT));
                    }
                    while (ROCKET_LANDING_GEAR.consumeClick()) {
                        ClientPlayNetworking.send(new ModularRocketControlPayload(
                                modularRocket.getId(), 0.0F, 0.0F, 0.0F, ModularRocketControlPayload.FLAG_TOGGLE_LANDING_GEAR));
                    }
                    if (TOGGLE_SUIT_VISOR.same(ROCKET_LANDING_GEAR)) {
                        while (TOGGLE_SUIT_VISOR.consumeClick()) {
                            ClientPlayNetworking.send(new ModularRocketControlPayload(
                                    modularRocket.getId(), 0.0F, 0.0F, 0.0F, ModularRocketControlPayload.FLAG_TOGGLE_LANDING_GEAR));
                        }
                    } else {
                        while (TOGGLE_SUIT_VISOR.consumeClick()) {
                            ClientPlayNetworking.send(new ToggleVisorPayload(Screen.hasShiftDown()));
                        }
                    }
                    while (ROCKET_ENGINE_CUTOFF.consumeClick()) {
                        ClientPlayNetworking.send(new ModularRocketControlPayload(
                                modularRocket.getId(), 0.0F, 0.0F, 0.0F, ModularRocketControlPayload.FLAG_ENGINE_CUTOFF));
                    }
                    while (ROCKET_DEPLOY_PAYLOAD.consumeClick()) {
                        ClientPlayNetworking.send(new ModularRocketControlPayload(
                                modularRocket.getId(), 0.0F, 0.0F, 0.0F, ModularRocketControlPayload.FLAG_DEPLOY_PAYLOAD));
                    }
                    while (TRANSPORTER_DOCK_ACTION.consumeClick()) {
                        if (modularRocket.isOrbitalDockingPhase()) {
                            ClientPlayNetworking.send(new ModularRocketControlPayload(
                                    modularRocket.getId(), 0.0F, 0.0F, 0.0F, ModularRocketControlPayload.FLAG_UNDOCK));
                        }
                    }
                    while (OPEN_ROCKET_INVENTORY.consumeClick()) {
                        ClientPlayNetworking.send(OpenRocketPayload.INSTANCE);
                    }
                    if (OPEN_ROCKET_INVENTORY.same(client.options.keySwapOffhand)) {
                        while (client.options.keySwapOffhand.consumeClick()) {
                            ClientPlayNetworking.send(OpenRocketPayload.INSTANCE);
                        }
                    }
                } else {
                    while (ROCKET_LES_ABORT.consumeClick()) {
                    }
                    while (ROCKET_LANDING_GEAR.consumeClick()) {
                    }
                    while (ROCKET_ENGINE_CUTOFF.consumeClick()) {
                    }
                    while (ROCKET_DEPLOY_PAYLOAD.consumeClick()) {
                    }
                    while (TOGGLE_SUIT_VISOR.consumeClick()) {
                        ClientPlayNetworking.send(new ToggleVisorPayload(Screen.hasShiftDown()));
                    }
                    while (TOGGLE_EVA_RCS.consumeClick()) {
                        ClientPlayNetworking.send(new dev.galacticraft.mod.network.c2s.RcsThrustPayload(
                                dev.galacticraft.mod.network.c2s.RcsThrustPayload.MODE_TOGGLE,
                                1.0F
                        ));
                    }
                }
                while (OPEN_VEHICLE_PANEL.consumeClick()) {
                    if (client.player.getVehicle() instanceof dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity vehicle) {
                        dev.galacticraft.mod.client.gui.screen.ingame.VehicleClientBridge.openControlPanel(vehicle);
                    }
                }
                while (OPEN_CELESTIAL_SCREEN.consumeClick()) {
                    client.setScreen(new CelestialSelectionScreen(true, null, false, null, null));
                }
                while (OPEN_AEROSPACE_MANUAL.consumeClick()) {
                    if (modularRocket != null) {
                        int flag = (modularRocket.isOrbitalDockingPhase() || Screen.hasShiftDown())
                                ? ModularRocketControlPayload.FLAG_TOGGLE_AUTOPILOT
                                : ModularRocketControlPayload.FLAG_MANUAL_STAGE;
                        ClientPlayNetworking.send(new ModularRocketControlPayload(
                                modularRocket.getId(), 0.0F, 0.0F, 0.0F, flag));
                    } else if (Screen.hasShiftDown()) {
                        ManualReaderAttachment current = client.player.getAttached(GCAttachments.MANUAL_READER);
                        if (current != null && current.pinnedMission().isPresent()) {
                            client.player.setAttached(GCAttachments.MANUAL_READER, current.withPinCollapsedToggled());
                            ClientPlayNetworking.send(UpdateManualStatePayload.togglePinCollapse());
                        }
                    } else {
                        client.setScreen(new AerospaceManualScreen(ResearchUnlockToast.consumeRecentUnlockedEntry()));
                    }
                }
                while (CYCLE_ROCKET_SYMMETRY.consumeClick()) {
                    boolean holdingPart = client.player.getMainHandItem().getItem() instanceof ModularRocketPartBlockItem
                            || client.player.getOffhandItem().getItem() instanceof ModularRocketPartBlockItem;
                    if (holdingPart && Screen.hasShiftDown()) {
                        RadialSymmetry next = RocketPartPlacementPreviewRenderer.cycleSymmetry();
                        client.player.displayClientMessage(
                                Component.literal("[VAB] Simetria Radial: " + next.getSerializedName())
                                        .withStyle(ChatFormatting.AQUA),
                                true
                        );
                    }
                }
            }
        }
    }
}
