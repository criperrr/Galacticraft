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
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Server-safe one-shot S2C payload for localized 3D planetary disaster VFX &amp; audio bursts:
 * Meteor Deflector interception plasma beams, meteor ground shockwaves, and EM grid arcs.
 */
public record DisasterEventVfxPayload(
        byte eventKind,
        double x1,
        double y1,
        double z1,
        double x2,
        double y2,
        double z2,
        float scale,
        int extraData
) implements S2CPayload {
    public static final byte KIND_DEFLECTOR_BEAM = 0;
    public static final byte KIND_METEOR_SHOCKWAVE = 1;
    public static final byte KIND_EM_ARC = 2;
    public static final byte KIND_DUST_LIGHTNING = 3;
    public static final byte KIND_ACID_LIGHTNING = 4;

    public DisasterEventVfxPayload(
            byte eventKind,
            double x1, double y1, double z1,
            double x2, double y2, double z2,
            float scale
    ) {
        this(eventKind, x1, y1, z1, x2, y2, z2, scale, 0);
    }

    public static final CustomPacketPayload.Type<DisasterEventVfxPayload> TYPE =
            new CustomPacketPayload.Type<>(Constant.id("disaster_event_vfx"));

    public static volatile Consumer<DisasterEventVfxPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, DisasterEventVfxPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public @NotNull DisasterEventVfxPayload decode(@NotNull RegistryFriendlyByteBuf buf) {
                    return new DisasterEventVfxPayload(
                            buf.readByte(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readFloat(),
                            buf.readVarInt()
                    );
                }

                @Override
                public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull DisasterEventVfxPayload value) {
                    buf.writeByte(value.eventKind);
                    buf.writeDouble(value.x1);
                    buf.writeDouble(value.y1);
                    buf.writeDouble(value.z1);
                    buf.writeDouble(value.x2);
                    buf.writeDouble(value.y2);
                    buf.writeDouble(value.z2);
                    buf.writeFloat(value.scale);
                    buf.writeVarInt(value.extraData);
                }
            };

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public Runnable handle(ClientPlayNetworking.Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }
}
