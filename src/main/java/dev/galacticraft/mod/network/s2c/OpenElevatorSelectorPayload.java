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
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Server-to-client payload opening the compact interactive tower elevator floor selector UI.
 * Keeps client class references decoupled via {@link #CLIENT_HANDLER} for dedicated server safety.
 */
public record OpenElevatorSelectorPayload(
        @NotNull BlockPos terminalPos,
        @NotNull String platformModelKey,
        int currentStopIndex,
        int targetStopIndex,
        int playerStopIndex,
        boolean hasCapsuleStop,
        double capsuleFloorLocalY
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("open_elevator_selector");
    public static final Type<OpenElevatorSelectorPayload> TYPE = new Type<>(ID);

    public static volatile Consumer<OpenElevatorSelectorPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<ByteBuf, OpenElevatorSelectorPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull OpenElevatorSelectorPayload decode(@NotNull ByteBuf buf) {
            BlockPos terminalPos = BlockPos.STREAM_CODEC.decode(buf);
            String modelKey = ByteBufCodecs.STRING_UTF8.decode(buf);
            int cur = ByteBufCodecs.VAR_INT.decode(buf);
            int tgt = ByteBufCodecs.VAR_INT.decode(buf);
            int pl = ByteBufCodecs.VAR_INT.decode(buf);
            boolean hasCap = ByteBufCodecs.BOOL.decode(buf);
            double capY = ByteBufCodecs.DOUBLE.decode(buf);
            return new OpenElevatorSelectorPayload(terminalPos, modelKey, cur, tgt, pl, hasCap, capY);
        }

        @Override
        public void encode(@NotNull ByteBuf buf, @NotNull OpenElevatorSelectorPayload value) {
            BlockPos.STREAM_CODEC.encode(buf, value.terminalPos());
            ByteBufCodecs.STRING_UTF8.encode(buf, value.platformModelKey());
            ByteBufCodecs.VAR_INT.encode(buf, value.currentStopIndex());
            ByteBufCodecs.VAR_INT.encode(buf, value.targetStopIndex());
            ByteBufCodecs.VAR_INT.encode(buf, value.playerStopIndex());
            ByteBufCodecs.BOOL.encode(buf, value.hasCapsuleStop());
            ByteBufCodecs.DOUBLE.encode(buf, value.capsuleFloorLocalY());
        }
    };

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public Runnable handle(ClientPlayNetworking.@NotNull Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }
}
