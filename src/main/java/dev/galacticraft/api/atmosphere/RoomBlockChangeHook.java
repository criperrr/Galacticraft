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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus;

/**
 * Internal zero-allocation bridge forwarding server-side {@code LevelChunk#setBlockState}
 * mutations from the chunk mixin layer into the core room atmosphere registry.
 */
@ApiStatus.Internal
public final class RoomBlockChangeHook {
    @FunctionalInterface
    public interface Listener {
        void onBlockChanged(Level level, BlockPos pos, BlockState oldState, BlockState newState);
    }

    private static volatile Listener listener = (level, pos, oldState, newState) -> {
    };

    private RoomBlockChangeHook() {
    }

    public static void setListener(Listener newListener) {
        listener = newListener != null ? newListener : (level, pos, oldState, newState) -> {
        };
    }

    public static void onBlockChanged(Level level, BlockPos pos, BlockState oldState, BlockState newState) {
        listener.onBlockChanged(level, pos, oldState, newState);
    }
}
