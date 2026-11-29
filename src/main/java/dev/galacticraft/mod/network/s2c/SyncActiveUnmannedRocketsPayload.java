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
 * Server-to-client snapshot of all active unmanned {@code ModularRocketFlightEntity} vehicles
 * in the player's current dimension, displayed inside the Hangar Terminal "Remoto" tab.
 */
public record SyncActiveUnmannedRocketsPayload(List<Entry> rockets) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("sync_active_unmanned_rockets");
    public static final Type<SyncActiveUnmannedRocketsPayload> TYPE = new Type<>(ID);

    public static volatile Consumer<List<Entry>> CLIENT_HANDLER = list -> {
    };

    public record Entry(
            int entityId,
            String label,
            int phaseOrdinal,
            double x,
            double y,
            double z,
            float fuelPercent,
            int cargoOccupied,
            int cargoTotal,
            boolean inRemoteRange
    ) {
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.of(
                (buf, entry) -> {
                    ByteBufCodecs.VAR_INT.encode(buf, entry.entityId);
                    ByteBufCodecs.STRING_UTF8.encode(buf, entry.label);
                    ByteBufCodecs.VAR_INT.encode(buf, entry.phaseOrdinal);
                    ByteBufCodecs.DOUBLE.encode(buf, entry.x);
                    ByteBufCodecs.DOUBLE.encode(buf, entry.y);
                    ByteBufCodecs.DOUBLE.encode(buf, entry.z);
                    ByteBufCodecs.FLOAT.encode(buf, entry.fuelPercent);
                    ByteBufCodecs.VAR_INT.encode(buf, entry.cargoOccupied);
                    ByteBufCodecs.VAR_INT.encode(buf, entry.cargoTotal);
                    ByteBufCodecs.BOOL.encode(buf, entry.inRemoteRange);
                },
                buf -> new Entry(
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.DOUBLE.decode(buf),
                        ByteBufCodecs.DOUBLE.decode(buf),
                        ByteBufCodecs.DOUBLE.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.BOOL.decode(buf)
                )
        );
    }

    public static final StreamCodec<ByteBuf, SyncActiveUnmannedRocketsPayload> STREAM_CODEC = StreamCodec.composite(
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncActiveUnmannedRocketsPayload::rockets,
            SyncActiveUnmannedRocketsPayload::new
    );

    @Override
    public Runnable handle(@NotNull ClientPlayNetworking.Context context) {
        return () -> CLIENT_HANDLER.accept(this.rockets);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
