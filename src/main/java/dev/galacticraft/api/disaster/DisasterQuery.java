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

package dev.galacticraft.api.disaster;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Read-only query facade and logical presence registration for planetary disasters.
 */
@ApiStatus.Experimental
public final class DisasterQuery {
    private static volatile @Nullable Provider provider;

    private DisasterQuery() {
    }

    public static void setProvider(@Nullable Provider newProvider) {
        provider = newProvider;
    }

    public static @NotNull Optional<DisasterSnapshot> active(@NotNull ServerLevel level) {
        Provider p = provider;
        return p != null ? p.active(level) : Optional.empty();
    }

    public static @NotNull Optional<DisasterSnapshot> forecast(@NotNull ServerLevel level) {
        Provider p = provider;
        return p != null ? p.forecast(level) : Optional.empty();
    }

    public static @NotNull List<DisasterSnapshot> allInDimension(@NotNull ServerLevel level) {
        Provider p = provider;
        return p != null ? p.allInDimension(level) : List.of();
    }

    public static void registerLogicalPresence(@NotNull ResourceKey<Level> dimension, @NotNull ResourceLocation ownerId) {
        Provider p = provider;
        if (p != null) {
            p.registerLogicalPresence(dimension, ownerId);
        }
    }

    public static void unregisterLogicalPresence(@NotNull ResourceKey<Level> dimension, @NotNull ResourceLocation ownerId) {
        Provider p = provider;
        if (p != null) {
            p.unregisterLogicalPresence(dimension, ownerId);
        }
    }

    public static void recordCasualty(@NotNull ServerLevel level) {
        Provider p = provider;
        if (p != null) {
            p.recordCasualty(level);
        }
    }

    public interface Provider {
        @NotNull Optional<DisasterSnapshot> active(@NotNull ServerLevel level);

        @NotNull Optional<DisasterSnapshot> forecast(@NotNull ServerLevel level);

        @NotNull List<DisasterSnapshot> allInDimension(@NotNull ServerLevel level);

        void registerLogicalPresence(@NotNull ResourceKey<Level> dimension, @NotNull ResourceLocation ownerId);

        void unregisterLogicalPresence(@NotNull ResourceKey<Level> dimension, @NotNull ResourceLocation ownerId);

        void recordCasualty(@NotNull ServerLevel level);
    }
}
