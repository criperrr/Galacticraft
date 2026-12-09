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

package dev.galacticraft.impl.internal.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.audio.Listener;
import dev.galacticraft.impl.accessor.SoundSystemAccessor;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.sounds.DiegeticSuitSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
@Environment(EnvType.CLIENT)
public abstract class SoundEngineMixin implements SoundSystemAccessor {
    @Shadow
    @Final
    private Listener listener;
    @Unique
    private float multiplier = 1.0f;
    @Unique
    private boolean gc$playingDiegeticSuitSound = false;

    @Shadow
    public abstract void updateCategoryVolume(SoundSource soundCategory, float volume);

    @Unique
    private static boolean gc$isDiegetic(SoundInstance instance) {
        if (instance instanceof DiegeticSuitSound) {
            return true;
        }
        ResourceLocation loc = instance != null ? instance.getLocation() : null;
        return loc != null
                && Constant.MOD_ID.equals(loc.getNamespace())
                && loc.getPath().startsWith("suit.");
    }

    @Inject(method = "play", at = @At("HEAD"))
    private void gc$markDiegeticSuitSoundStart(SoundInstance instance, CallbackInfo ci) {
        this.gc$playingDiegeticSuitSound = gc$isDiegetic(instance);
    }

    @Inject(method = "play", at = @At("RETURN"))
    private void gc$markDiegeticSuitSoundEnd(SoundInstance instance, CallbackInfo ci) {
        this.gc$playingDiegeticSuitSound = false;
    }

    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("HEAD"))
    private void gc$markDiegeticTickStart(SoundInstance instance, CallbackInfoReturnable<Float> cir) {
        if (gc$isDiegetic(instance)) {
            this.gc$playingDiegeticSuitSound = true;
        }
    }

    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
    private void gc$markDiegeticTickEnd(SoundInstance instance, CallbackInfoReturnable<Float> cir) {
        if (gc$isDiegetic(instance)) {
            this.gc$playingDiegeticSuitSound = false;
        }
    }

    @ModifyReturnValue(method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F", at = @At("RETURN"))
    private float galacticraft_adjustVolumeToAtmosphere(float original, float f, SoundSource soundSource) {
        if (this.gc$playingDiegeticSuitSound) {
            return original;
        }
        if (this.multiplier != 1.0f && soundSource != SoundSource.MASTER) {
            return Mth.clamp(original * this.multiplier, 0.0f, 2.0f);
        }
        return original;
    }

    @ModifyExpressionValue(method = "play", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"))
    private boolean galacticraft_hideSubtitles(boolean original) {
        if (this.gc$playingDiegeticSuitSound) {
            return original;
        }
        return original || this.multiplier < 0.01f;
    }

    @Override
    public void galacticraft$updateAtmosphericVolumeMultiplier(float multiplier) {
        this.multiplier = multiplier;
        this.updateCategoryVolume(null, this.listener.getGain());
    }
}
