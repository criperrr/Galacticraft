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

import dev.galacticraft.mod.content.GCSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

/**
 * Internal helmet / spacesuit diegetic sound instances that remain audible inside a pressurized
 * suit helmet even in hard vacuum (bypassing external atmospheric attenuation in {@code SoundEngineMixin}
 * while still honoring the player's {@link SoundSource#PLAYERS} volume slider).
 */
@Environment(EnvType.CLIENT)
public interface DiegeticSuitSound {

    static @NotNull SoundInstance oneShot(@NotNull SoundEvent event, float volume, float pitch) {
        return new OneShot(event, volume, pitch);
    }

    final class OneShot extends SimpleSoundInstance implements DiegeticSuitSound {
        public OneShot(@NotNull SoundEvent event, float volume, float pitch) {
            super(
                    event.getLocation(),
                    SoundSource.PLAYERS,
                    volume,
                    pitch,
                    SoundInstance.createUnseededRandom(),
                    false,
                    0,
                    Attenuation.NONE,
                    0.0D,
                    0.0D,
                    0.0D,
                    true
            );
        }
    }

    /**
     * Smooth looping cold-gas nitrogen thruster hiss played while the local player fires EVA RCS in 0g.
     */
    final class RcsThrusterLoop extends AbstractTickableSoundInstance implements DiegeticSuitSound {
        private final LocalPlayer player;
        private boolean firing = true;

        public RcsThrusterLoop(@NotNull LocalPlayer player) {
            super(GCSounds.SUIT_RCS_THRUSTER, SoundSource.PLAYERS, RandomSource.create());
            this.player = player;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.05F;
            this.pitch = 1.0F;
        }

        public void setFiring(boolean firing) {
            this.firing = firing;
        }

        @Override
        public void tick() {
            if (this.player.isRemoved() || !this.player.isAlive()) {
                this.stop();
                return;
            }
            if (this.firing) {
                this.volume = Mth.clamp(this.volume + 0.08F, 0.05F, 0.34F);
                this.pitch = 0.96F + (float) Math.min(0.22D, this.player.getDeltaMovement().length() * 0.30D);
            } else {
                this.volume -= 0.08F;
                if (this.volume <= 0.01F) {
                    this.stop();
                }
            }
        }
    }
}
