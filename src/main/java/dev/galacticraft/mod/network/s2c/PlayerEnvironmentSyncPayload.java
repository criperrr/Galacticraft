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
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Delta-synced environmental telemetry payload sent from server to client for {@code EnvironmentHudOverlay}.
 * Server-safe: routes client handling through {@link #CLIENT_HANDLER}.
 */
public record PlayerEnvironmentSyncPayload(
        float ambientTempC,
        float bodyTempC,
        float pressureAtm,
        float radiationMSvPerHour,
        float accumulatedDoseMSv,
        int pressureGraceTicks,
        int pressureGraceMaxTicks,
        int statusFlags
) implements S2CPayload {
    public static final int FLAG_SHELTERED = 1 << 0;
    public static final int FLAG_TEMP_ALERT = 1 << 1;
    public static final int FLAG_TEMP_DANGER = 1 << 2;
    public static final int FLAG_PRES_ALERT = 1 << 3;
    public static final int FLAG_PRES_DANGER = 1 << 4;
    public static final int FLAG_RAD_ALERT = 1 << 5;
    public static final int FLAG_RAD_DANGER = 1 << 6;
    public static final int FLAG_SHOW_HUD = 1 << 7;
    public static final int FLAG_SHIELD_ACTIVE = 1 << 8;

    public static final ResourceLocation ID = Constant.id("player_environment_sync");
    public static final Type<PlayerEnvironmentSyncPayload> TYPE = new Type<>(ID);
    public static volatile Consumer<PlayerEnvironmentSyncPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<FriendlyByteBuf, PlayerEnvironmentSyncPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeFloat(payload.ambientTempC);
                buf.writeFloat(payload.bodyTempC);
                buf.writeFloat(payload.pressureAtm);
                buf.writeFloat(payload.radiationMSvPerHour);
                buf.writeFloat(payload.accumulatedDoseMSv);
                buf.writeVarInt(payload.pressureGraceTicks);
                buf.writeVarInt(payload.pressureGraceMaxTicks);
                buf.writeVarInt(payload.statusFlags);
            },
            buf -> new PlayerEnvironmentSyncPayload(
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt()
            )
    );

    public boolean hasFlag(int flag) {
        return (this.statusFlags & flag) != 0;
    }

    @Override
    public @NotNull Runnable handle(ClientPlayNetworking.@NotNull Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
