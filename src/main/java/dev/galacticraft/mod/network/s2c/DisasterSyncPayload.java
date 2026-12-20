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
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Server-safe S2C payload synchronizing active planetary disaster state, smooth ramp intensity,
 * synchronized wind vector, seismic timeline, sky effect ID, and orbital forecast status.
 */
public record DisasterSyncPayload(
        boolean hasDisaster,
        @NotNull ResourceLocation disasterId,
        byte severityOrdinal,
        byte phaseOrdinal,
        int ticksRemaining,
        int totalTicks,
        float intensity,
        float intensityScale,
        float windAngleRad,
        float windStrength,
        float shakeIntensity,
        int elapsedActiveTicks,
        @NotNull ResourceLocation skyEffectId,
        boolean orbitalEnhancedForecast
) implements S2CPayload {
    public static final ResourceLocation NONE_ID = Constant.id("none");
    public static final CustomPacketPayload.Type<DisasterSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(Constant.id("disaster_sync"));

    public static volatile Consumer<DisasterSyncPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, DisasterSyncPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public @NotNull DisasterSyncPayload decode(@NotNull RegistryFriendlyByteBuf buf) {
                    boolean has = buf.readBoolean();
                    ResourceLocation id = buf.readResourceLocation();
                    byte sev = buf.readByte();
                    byte phase = buf.readByte();
                    int rem = buf.readVarInt();
                    int total = buf.readVarInt();
                    float intensity = buf.readFloat();
                    float intensityScale = buf.readFloat();
                    float windAngle = buf.readFloat();
                    float windStrength = buf.readFloat();
                    float shake = buf.readFloat();
                    int elapsed = buf.readVarInt();
                    ResourceLocation sky = buf.readResourceLocation();
                    boolean orbital = buf.readBoolean();
                    return new DisasterSyncPayload(has, id, sev, phase, rem, total, intensity, intensityScale, windAngle, windStrength, shake, elapsed, sky, orbital);
                }

                @Override
                public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull DisasterSyncPayload value) {
                    buf.writeBoolean(value.hasDisaster);
                    buf.writeResourceLocation(value.disasterId);
                    buf.writeByte(value.severityOrdinal);
                    buf.writeByte(value.phaseOrdinal);
                    buf.writeVarInt(value.ticksRemaining);
                    buf.writeVarInt(value.totalTicks);
                    buf.writeFloat(value.intensity);
                    buf.writeFloat(value.intensityScale);
                    buf.writeFloat(value.windAngleRad);
                    buf.writeFloat(value.windStrength);
                    buf.writeFloat(value.shakeIntensity);
                    buf.writeVarInt(value.elapsedActiveTicks);
                    buf.writeResourceLocation(value.skyEffectId);
                    buf.writeBoolean(value.orbitalEnhancedForecast);
                }
            };

    public static @NotNull DisasterSyncPayload clear() {
        return new DisasterSyncPayload(false, NONE_ID, (byte) 0, (byte) 0, 0, 0, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0, NONE_ID, false);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public Runnable handle(ClientPlayNetworking.Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }
}
