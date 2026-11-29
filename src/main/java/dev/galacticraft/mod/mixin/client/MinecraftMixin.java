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
import dev.galacticraft.mod.client.render.astro.ClientTelescopeController;
import dev.galacticraft.mod.client.render.rocket.ClientRocketRemoteController;
import dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.RocketEntity;
import dev.galacticraft.mod.network.c2s.OpenRocketPayload;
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
        // Intercept F (keySwapOffhand) before vanilla consumes it when riding a rocket, so [F] opens rocket cargo
        if (this.screen == null && this.player != null
                && (this.player.getVehicle() instanceof ModularRocketFlightEntity || this.player.getVehicle() instanceof RocketEntity)
                && GCKeyBinds.OPEN_ROCKET_INVENTORY.same(this.options.keySwapOffhand)) {
            while (this.options.keySwapOffhand.consumeClick()) {
                ClientPlayNetworking.send(OpenRocketPayload.INSTANCE);
            }
        }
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
        }
    }
}
