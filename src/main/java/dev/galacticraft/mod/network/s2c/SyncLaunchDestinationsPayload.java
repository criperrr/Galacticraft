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

package dev.galacticraft.mod.network.s2c;

import dev.galacticraft.impl.network.s2c.S2CPayload;
import dev.galacticraft.mod.Constant;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Consumer;

/**
 * Syncs the current controller's platform name and the global list of registered launch/landing
 * pad destinations to the client when opening or editing a {@code LaunchControllerScreen}.
 */
public record SyncLaunchDestinationsPayload(
        String localPadName,
        List<DestinationEntry> destinations
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("sync_launch_destinations");
    public static final Type<SyncLaunchDestinationsPayload> TYPE = new Type<>(ID);
    public static volatile Consumer<SyncLaunchDestinationsPayload> CLIENT_HANDLER = payload -> {
    };

    public record DestinationEntry(
            int frequency,
            String name,
            ResourceLocation dimensionId,
            boolean landingPadOnly
    ) {
        public static final StreamCodec<ByteBuf, DestinationEntry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, DestinationEntry::frequency,
                ByteBufCodecs.STRING_UTF8, DestinationEntry::name,
                ResourceLocation.STREAM_CODEC, DestinationEntry::dimensionId,
                ByteBufCodecs.BOOL, DestinationEntry::landingPadOnly,
                DestinationEntry::new
        );

        public @NotNull String shortDimensionLabel() {
            return shortDimensionLabel(this.dimensionId);
        }

        public static @NotNull String shortDimensionLabel(@NotNull ResourceLocation dimId) {
            String path = dimId.getPath();
            if ("overworld".equals(path)) {
                return "Terra";
            }
            if ("moon".equals(path)) {
                return "Lua";
            }
            if ("mars".equals(path)) {
                return "Marte";
            }
            if ("venus".equals(path)) {
                return "Vênus";
            }
            if ("asteroids".equals(path)) {
                return "Asteroides";
            }
            if ("the_nether".equals(path)) {
                return "Nether";
            }
            if ("the_end".equals(path)) {
                return "End";
            }
            if (path.startsWith("space_station")) {
                return "Estação";
            }
            if (path.isEmpty()) {
                return "?";
            }
            return Character.toUpperCase(path.charAt(0)) + path.substring(1).replace('_', ' ');
        }

        public @NotNull String displayLabel() {
            String base = !this.name.isBlank() ? this.name : ("#" + this.frequency);
            return base + " (#" + this.frequency + " • " + this.shortDimensionLabel() + ")";
        }
    }

    public static final StreamCodec<ByteBuf, SyncLaunchDestinationsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SyncLaunchDestinationsPayload::localPadName,
            DestinationEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncLaunchDestinationsPayload::destinations,
            SyncLaunchDestinationsPayload::new
    );

    @Override
    public Runnable handle(@NotNull ClientPlayNetworking.Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
