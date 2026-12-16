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
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Server-to-client packet instructing the client to highlight room breaches or shell
 * diagnostics for the Leak Detector item and {@code /galacticraft atmosphere debug}.
 */
public record RoomBreachHighlightPayload(
        @NotNull List<BlockPos> positions,
        int durationTicks,
        boolean debugShellMode
) implements S2CPayload {
    public static final int MAX_POSITIONS = 256;
    public static final ResourceLocation ID = Constant.id("room_breach_highlight");
    public static final CustomPacketPayload.Type<RoomBreachHighlightPayload> TYPE = new CustomPacketPayload.Type<>(ID);

    public static volatile @NotNull Consumer<RoomBreachHighlightPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, RoomBreachHighlightPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull RoomBreachHighlightPayload decode(@NotNull RegistryFriendlyByteBuf buf) {
            int count = Math.min(Math.max(0, buf.readVarInt()), MAX_POSITIONS);
            List<BlockPos> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(buf.readBlockPos());
            }
            int duration = Math.min(Math.max(20, buf.readVarInt()), 1200);
            boolean debug = buf.readBoolean();
            return new RoomBreachHighlightPayload(list, duration, debug);
        }

        @Override
        public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull RoomBreachHighlightPayload payload) {
            int count = Math.min(payload.positions.size(), MAX_POSITIONS);
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                buf.writeBlockPos(payload.positions.get(i));
            }
            buf.writeVarInt(payload.durationTicks);
            buf.writeBoolean(payload.debugShellMode);
        }
    };

    @Override
    public @NotNull Runnable handle(net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
