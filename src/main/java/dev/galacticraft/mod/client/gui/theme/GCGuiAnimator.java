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

package dev.galacticraft.mod.client.gui.theme;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Pause-safe, zero-allocation animation clock and interpolation utilities for GC5 aerospace GUIs.
 * Driven strictly by world game time plus partial tick at calm 0.45x industrial tempo.
 */
@Environment(EnvType.CLIENT)
public final class GCGuiAnimator {
    /**
     * Weighty aerospace industrial animation pace (0.45x real-time seconds).
     */
    public static final float CALM_TEMPO = 0.45F;

    private GCGuiAnimator() {
    }

    /**
     * Computes pause-safe animation time in calm aerospace seconds from level game time and partial tick.
     *
     * @param level the current client level, or null if unavailable
     * @param partialTick the render frame interpolation fraction
     * @return monotonic calm animation time in seconds within a 24000-tick cycle
     */
    public static float getCalmSeconds(@Nullable Level level, float partialTick) {
        long ticks = level != null ? Math.floorMod(level.getGameTime(), 24000L) : 0L;
        return (ticks + partialTick) * 0.05F * CALM_TEMPO;
    }

    /**
     * Smoothly interpolates a displayed gauge ratio toward its synced target value.
     *
     * @param current the current displayed ratio
     * @param target the target synced ratio
     * @param factor interpolation weight per frame (clamped between 0 and 1)
     * @return the updated ratio
     */
    public static float smooth(float current, float target, float factor) {
        if (Math.abs(target - current) < 0.001F) {
            return target;
        }
        return Mth.lerp(Mth.clamp(factor, 0.0F, 1.0F), current, target);
    }

    /**
     * Computes a smooth sine pulse between 0 and 1.
     *
     * @param seconds calm animation seconds
     * @param speed angular multiplier in radians per second
     * @return normalized pulse value in [0, 1]
     */
    public static float pulse(float seconds, float speed) {
        return 0.5F + 0.5F * Mth.sin(seconds * speed);
    }
}
