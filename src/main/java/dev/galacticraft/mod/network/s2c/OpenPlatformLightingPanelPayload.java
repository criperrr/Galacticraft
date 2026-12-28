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
 * Server-to-client payload opening the compact dark-aerospace central lighting breaker panel UI
 * for any formed rocket launch platform, landing pad, or vehicle service pad.
 */
public record OpenPlatformLightingPanelPayload(
        @NotNull BlockPos terminalPos,
        @NotNull String platformModelKey,
        int availableZoneMask,
        int zoneMask,
        boolean autoNight,
        boolean autoNightDark
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("open_platform_lighting_panel");
    public static final Type<OpenPlatformLightingPanelPayload> TYPE = new Type<>(ID);

    public static volatile Consumer<OpenPlatformLightingPanelPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<ByteBuf, OpenPlatformLightingPanelPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull OpenPlatformLightingPanelPayload decode(@NotNull ByteBuf buf) {
            BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
            String modelKey = ByteBufCodecs.STRING_UTF8.decode(buf);
            int available = ByteBufCodecs.VAR_INT.decode(buf);
            int mask = ByteBufCodecs.VAR_INT.decode(buf);
            boolean auto = ByteBufCodecs.BOOL.decode(buf);
            boolean dark = ByteBufCodecs.BOOL.decode(buf);
            return new OpenPlatformLightingPanelPayload(pos, modelKey, available, mask, auto, dark);
        }

        @Override
        public void encode(@NotNull ByteBuf buf, @NotNull OpenPlatformLightingPanelPayload value) {
            BlockPos.STREAM_CODEC.encode(buf, value.terminalPos());
            ByteBufCodecs.STRING_UTF8.encode(buf, value.platformModelKey());
            ByteBufCodecs.VAR_INT.encode(buf, value.availableZoneMask());
            ByteBufCodecs.VAR_INT.encode(buf, value.zoneMask());
            ByteBufCodecs.BOOL.encode(buf, value.autoNight());
            ByteBufCodecs.BOOL.encode(buf, value.autoNightDark());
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
