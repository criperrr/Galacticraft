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

package dev.galacticraft.mod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.GalacticraftClient;
import dev.galacticraft.mod.client.GCKeyBinds;
import dev.galacticraft.mod.client.gui.screen.ingame.VehicleClientBridge;
import dev.galacticraft.mod.client.gui.screen.manual.AstroCamController;
import dev.galacticraft.mod.client.render.astro.ClientTelescopeController;
import dev.galacticraft.mod.client.render.rocket.ClientRocketRemoteController;
import dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.network.c2s.OpenRocketPayload;
import dev.galacticraft.mod.network.c2s.VehicleControlActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    @Nullable
    public Screen screen;

    @Shadow
    @Final
    public Options options;

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/social/PlayerSocialManager;<init>(Lnet/minecraft/client/Minecraft;Lcom/mojang/authlib/minecraft/UserApiService;)V"))
    private void initGcResources(GameConfig gameConfig, CallbackInfo ci) {
        GalacticraftClient.init();
    }

    @ModifyExpressionValue(method = "getSituationalMusic", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;dimension()Lnet/minecraft/resources/ResourceKey;", ordinal = 1))
    private ResourceKey<Level> galacticraft$preventCreativeMusic(ResourceKey<Level> original) {
        // Return Level.NETHER to prevent the creative music from playing
        return original.location().getNamespace().equals(Constant.MOD_ID) ? Level.NETHER : original;
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void gc$lockKeybindsInTelescope(CallbackInfo ci) {
        if (ClientTelescopeController.isActive() || ClientDroneRemoteController.isActive() || ClientRocketRemoteController.isActive()) {
            KeyMapping.releaseAll();
            ci.cancel();
            return;
        }
        // In AstroCam live mode, keep WASD/Jump/Sneak/Sprint/F5 100% free while preventing
        // accidental mining, block placing, inventory/chat opening, or item swapping!
        if (AstroCamController.isActive() && this.screen == null) {
            this.options.keyAttack.setDown(false);
            this.options.keyUse.setDown(false);
            while (this.options.keyAttack.consumeClick()) {
            }
            while (this.options.keyUse.consumeClick()) {
            }
            while (this.options.keyPickItem.consumeClick()) {
            }
            while (this.options.keyDrop.consumeClick()) {
            }
            while (this.options.keySwapOffhand.consumeClick()) {
            }
            while (this.options.keyInventory.consumeClick()) {
            }
            while (this.options.keyChat.consumeClick()) {
            }
            while (this.options.keyCommand.consumeClick()) {
            }
            while (this.options.keySocialInteractions.consumeClick()) {
            }
            while (this.options.keyAdvancements.consumeClick()) {
            }
        }
        // Intercept F (keySwapOffhand) before vanilla consumes it when riding a rocket, so [F] opens rocket cargo
        if (this.screen == null && this.player != null
                && this.player.getVehicle() instanceof ModularRocketFlightEntity
                && GCKeyBinds.OPEN_ROCKET_INVENTORY.same(this.options.keySwapOffhand)) {
            while (this.options.keySwapOffhand.consumeClick()) {
                ClientPlayNetworking.send(OpenRocketPayload.INSTANCE);
            }
        }
        // Intercept P (keySocialInteractions) and L (keyAdvancements) before vanilla consumes them when riding a
        // modular vehicle, so [P] opens the cockpit panel in Singleplayer & Multiplayer and [L] toggles headlights
        if (this.screen == null && this.player != null
                && this.player.getVehicle() instanceof ModularVehicleEntity vehicle) {
            if (gc$consumeConflictingVanillaKey(GCKeyBinds.OPEN_VEHICLE_PANEL, this.options.keySocialInteractions, this.options.keyAdvancements)) {
                VehicleClientBridge.openControlPanel(vehicle);
            }
            if (vehicle.getControllingPassenger() == this.player) {
                if (gc$consumeConflictingVanillaKey(GCKeyBinds.VEHICLE_HEADLIGHTS_TOGGLE, this.options.keyAdvancements, this.options.keySocialInteractions)) {
                    ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "toggle_headlights", "", ""));
                }
                if (gc$consumeConflictingVanillaKey(GCKeyBinds.VEHICLE_ENGINE_TOGGLE, this.options.keyAdvancements, this.options.keySocialInteractions)) {
                    ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "toggle_ignition", "", ""));
                }
                if (gc$consumeConflictingVanillaKey(GCKeyBinds.VEHICLE_BRAKE_TOGGLE, this.options.keyAdvancements, this.options.keySocialInteractions)) {
                    ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "toggle_brake", "", ""));
                }
                if (vehicle.isRocketTransporter()
                        && gc$consumeConflictingVanillaKey(GCKeyBinds.TRANSPORTER_DOCK_ACTION, this.options.keyAdvancements, this.options.keySocialInteractions)) {
                    ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "rocket_dock_action", "", ""));
                }
                if (vehicle.isRocketTransporter()
                        && gc$consumeConflictingVanillaKey(GCKeyBinds.TRANSPORTER_TILT_ACTION, this.options.keyAdvancements, this.options.keySocialInteractions)) {
                    ClientPlayNetworking.send(new VehicleControlActionPayload(vehicle.getId(), "rocket_tilt_toggle", "", ""));
                }
            }
        }
    }

    private static boolean gc$consumeConflictingVanillaKey(KeyMapping modKey, KeyMapping vanillaA, KeyMapping vanillaB) {
        boolean triggered = false;
        if (modKey.same(vanillaA)) {
            while (vanillaA.consumeClick()) {
                triggered = true;
            }
        }
        if (modKey.same(vanillaB)) {
            while (vanillaB.consumeClick()) {
                triggered = true;
            }
        }
        if (triggered) {
            while (modKey.consumeClick()) {
            }
        }
        return triggered;
    }

    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void gc$exitTelescopeOnEscape(boolean pauseOnly, CallbackInfo ci) {
        if (ClientTelescopeController.isActive()) {
            ClientTelescopeController.exitEyepiece();
            ci.cancel();
        } else if (ClientDroneRemoteController.isActive()) {
            ClientDroneRemoteController.exitControl();
            ci.cancel();
        } else if (ClientRocketRemoteController.isActive()) {
            ClientRocketRemoteController.exitControl();
            ci.cancel();
        } else if (AstroCamController.isActive()) {
            AstroCamController.exit(true);
            ci.cancel();
        }
    }
}
