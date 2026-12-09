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
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * S2C response delivering live server-side energy, fluid, and active status of a looked-at
 * {@code MachineBlockEntity} for the {@code SensorGogglesHudOverlay}.
 */
public record SensorMachineTelemetrySyncPayload(
        @NotNull BlockPos pos,
        long energy,
        long energyCap,
        long fluidAmt,
        long fluidCap,
        boolean active
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("sensor_machine_sync");
    public static final Type<SensorMachineTelemetrySyncPayload> TYPE = new Type<>(ID);
    public static volatile Consumer<SensorMachineTelemetrySyncPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<FriendlyByteBuf, SensorMachineTelemetrySyncPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBlockPos(p.pos);
                buf.writeVarLong(p.energy);
                buf.writeVarLong(p.energyCap);
                buf.writeVarLong(p.fluidAmt);
                buf.writeVarLong(p.fluidCap);
                buf.writeBoolean(p.active);
            },
            buf -> new SensorMachineTelemetrySyncPayload(
                    buf.readBlockPos(),
                    buf.readVarLong(),
                    buf.readVarLong(),
                    buf.readVarLong(),
                    buf.readVarLong(),
                    buf.readBoolean()
            )
    );

    @Override
    public @NotNull Runnable handle(ClientPlayNetworking.@NotNull Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
