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
        int playerStopIndex
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("open_elevator_selector");
    public static final Type<OpenElevatorSelectorPayload> TYPE = new Type<>(ID);

    public static volatile Consumer<OpenElevatorSelectorPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<ByteBuf, OpenElevatorSelectorPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenElevatorSelectorPayload::terminalPos,
            ByteBufCodecs.STRING_UTF8, OpenElevatorSelectorPayload::platformModelKey,
            ByteBufCodecs.VAR_INT, OpenElevatorSelectorPayload::currentStopIndex,
            ByteBufCodecs.VAR_INT, OpenElevatorSelectorPayload::targetStopIndex,
            ByteBufCodecs.VAR_INT, OpenElevatorSelectorPayload::playerStopIndex,
            OpenElevatorSelectorPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public Runnable handle(ClientPlayNetworking.@NotNull Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }
}
