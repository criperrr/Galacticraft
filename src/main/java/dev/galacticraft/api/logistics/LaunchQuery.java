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

package dev.galacticraft.api.logistics;

import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Server-authoritative query and dispatch request facade over Galacticraft's Launch Controller
 * frequency network.
 */
@ApiStatus.Experimental
public final class LaunchQuery {
    public record PadInfo(
            int frequency,
            @NotNull GlobalPos pos,
            @NotNull String name,
            boolean landingPadOnly
    ) {
    }

    public interface Provider {
        @NotNull List<PadInfo> listPads(@NotNull MinecraftServer server);

        @NotNull Optional<PadInfo> findPad(@NotNull MinecraftServer server, int frequency);

        boolean requestDispatch(@NotNull ServerLevel sourceLevel, int sourceFrequency, int destinationFrequency);
    }

    private static volatile @NotNull Provider provider = new Provider() {
        @Override
        public @NotNull List<PadInfo> listPads(@NotNull MinecraftServer server) {
            return List.of();
        }

        @Override
        public @NotNull Optional<PadInfo> findPad(@NotNull MinecraftServer server, int frequency) {
            return Optional.empty();
        }

        @Override
        public boolean requestDispatch(@NotNull ServerLevel sourceLevel, int sourceFrequency, int destinationFrequency) {
            return false;
        }
    };

    private LaunchQuery() {
    }

    public static @NotNull List<PadInfo> listPads(@NotNull MinecraftServer server) {
        return provider.listPads(server);
    }

    public static @NotNull Optional<PadInfo> findPad(@NotNull MinecraftServer server, int frequency) {
        return provider.findPad(server, frequency);
    }

    /**
     * Requests an autonomous launch from the controller registered on {@code sourceFrequency}
     * toward {@code destinationFrequency}. The core validates pad readiness, fuel, and safety.
     */
    public static boolean requestDispatch(@NotNull ServerLevel sourceLevel, int sourceFrequency, int destinationFrequency) {
        return provider.requestDispatch(sourceLevel, sourceFrequency, destinationFrequency);
    }

    @ApiStatus.Internal
    public static void setProvider(@NotNull Provider newProvider) {
        provider = newProvider;
    }
}
