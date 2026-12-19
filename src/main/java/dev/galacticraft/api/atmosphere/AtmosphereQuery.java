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

package dev.galacticraft.api.atmosphere;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * O(1) read-only query interface for pressurized rooms on a {@link ServerLevel}.
 */
@ApiStatus.Experimental
public final class AtmosphereQuery {
    @FunctionalInterface
    public interface Provider {
        @NotNull Optional<RoomSnapshot> getRoom(@NotNull ServerLevel level, @NotNull BlockPos pos);
    }

    private static volatile @NotNull Provider provider = (level, pos) -> Optional.empty();

    private AtmosphereQuery() {
    }

    /**
     * Queries the pressurized room enclosing or adjacent to {@code pos}.
     *
     * @param level server dimension to query
     * @param pos block coordinate inside the room or on its enclosing shell
     * @return immutable room snapshot if a room exists at {@code pos}
     */
    public static @NotNull Optional<RoomSnapshot> getRoom(@NotNull ServerLevel level, @NotNull BlockPos pos) {
        return provider.getRoom(level, pos);
    }

    @ApiStatus.Internal
    public static void setProvider(@NotNull Provider newProvider) {
        provider = newProvider;
    }
}
