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

package dev.galacticraft.mod.network.c2s;

import dev.galacticraft.impl.network.c2s.C2SPayload;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.machine.AutoLaunchMode;
import dev.galacticraft.mod.screen.LaunchControllerMenu;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public record UpdateLaunchControllerPayload(
        String padName,
        int localFrequency,
        int destinationFrequency,
        boolean autoLaunchEnabled,
        int autoLaunchModeOrdinal,
        int customDelaySeconds,
        boolean chunkLoadEnabled,
        boolean triggerManualLaunch
) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("update_launch_controller");
    public static final Type<UpdateLaunchControllerPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<ByteBuf, UpdateLaunchControllerPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, payload.padName());
                buf.writeInt(payload.localFrequency());
                buf.writeInt(payload.destinationFrequency());
                buf.writeBoolean(payload.autoLaunchEnabled());
                buf.writeInt(payload.autoLaunchModeOrdinal());
                buf.writeInt(payload.customDelaySeconds());
                buf.writeBoolean(payload.chunkLoadEnabled());
                buf.writeBoolean(payload.triggerManualLaunch());
            },
            buf -> new UpdateLaunchControllerPayload(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readBoolean(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readBoolean(),
                    buf.readBoolean()
            )
    );

    @Override
    public void handle(@NotNull ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        if (player.containerMenu instanceof LaunchControllerMenu menu && menu.be.canAccess(player)) {
            menu.be.applyConfiguration(
                    this.padName,
                    this.localFrequency,
                    this.destinationFrequency,
                    this.autoLaunchEnabled,
                    AutoLaunchMode.byOrdinal(this.autoLaunchModeOrdinal),
                    this.customDelaySeconds,
                    this.chunkLoadEnabled,
                    this.triggerManualLaunch,
                    player
            );
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
