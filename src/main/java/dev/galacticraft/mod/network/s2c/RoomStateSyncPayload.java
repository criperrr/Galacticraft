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

import java.util.function.Consumer;

/**
 * Server-to-client synchronization packet delivering pressurized room telemetry
 * (pressure, breathable fraction, state, breach count, and nearest breach direction)
 * to nearby players. Strictly server-safe via {@link Consumer} indirection.
 */
public record RoomStateSyncPayload(
        int roomId,
        float pressure,
        float breathableFraction,
        int stateOrdinal,
        int breachCount,
        boolean hasNearestBreach,
        @NotNull BlockPos nearestBreachPos
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("room_state_sync");
    public static final CustomPacketPayload.Type<RoomStateSyncPayload> TYPE = new CustomPacketPayload.Type<>(ID);

    public static volatile @NotNull Consumer<RoomStateSyncPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, RoomStateSyncPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull RoomStateSyncPayload decode(@NotNull RegistryFriendlyByteBuf buf) {
            int roomId = buf.readVarInt();
            float pressure = buf.readFloat();
            float breathableFraction = buf.readFloat();
            int stateOrdinal = buf.readVarInt();
            int breachCount = buf.readVarInt();
            boolean hasNearest = buf.readBoolean();
            BlockPos nearest = hasNearest ? buf.readBlockPos() : BlockPos.ZERO;
            return new RoomStateSyncPayload(roomId, pressure, breathableFraction, stateOrdinal, breachCount, hasNearest, nearest);
        }

        @Override
        public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull RoomStateSyncPayload payload) {
            buf.writeVarInt(payload.roomId);
            buf.writeFloat(payload.pressure);
            buf.writeFloat(payload.breathableFraction);
            buf.writeVarInt(payload.stateOrdinal);
            buf.writeVarInt(payload.breachCount);
            buf.writeBoolean(payload.hasNearestBreach);
            if (payload.hasNearestBreach) {
                buf.writeBlockPos(payload.nearestBreachPos);
            }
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
