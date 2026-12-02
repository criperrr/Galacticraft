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

package dev.galacticraft.api.gravity;

import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;

/**
 * Zero-allocation effective gravity lookup combining a dimension's base celestial gravity
 * with active local artificial gravity fields.
 */
public final class GravityFieldLookup {
    @FunctionalInterface
    public interface GravityResolver {
        float resolve(Level level, double x, double y, double z, float baseGravity);
    }

    @FunctionalInterface
    public interface BlockChangeListener {
        void onBlockChanged(Level level, BlockPos pos);
    }

    private static volatile GravityResolver resolver = (level, x, y, z, baseGravity) -> baseGravity;
    private static volatile BlockChangeListener blockChangeListener = (level, pos) -> {
    };

    private GravityFieldLookup() {
    }

    public static void setResolver(GravityResolver newResolver) {
        resolver = newResolver != null ? newResolver : (level, x, y, z, baseGravity) -> baseGravity;
    }

    public static void setBlockChangeListener(BlockChangeListener listener) {
        blockChangeListener = listener != null ? listener : (level, pos) -> {
        };
    }

    public static void onBlockChanged(Level level, BlockPos pos) {
        blockChangeListener.onBlockChanged(level, pos);
    }

    public static float getBaseGravity(Level level) {
        if (level == null) {
            return 1.0F;
        }
        Holder<CelestialBody<?, ?>> holder = level.galacticraft$getCelestialBody();
        return holder != null ? holder.value().gravity() : 1.0F;
    }

    public static float getEffectiveGravity(Level level, double x, double y, double z) {
        if (level == null) {
            return 1.0F;
        }
        float baseGravity = getBaseGravity(level);
        return resolver.resolve(level, x, y, z, baseGravity);
    }

    public static boolean isZeroGravity(Level level, double x, double y, double z) {
        return getEffectiveGravity(level, x, y, z) <= 0.0F;
    }
}
