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
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Consumer;

/**
 * Server-to-client metadata snapshot for {@code StationControllerScreen} (station name, owner,
 * public/private visibility, manage permission, and trusted player list).
 */
public record StationControllerSyncPayload(
        BlockPos pos,
        String stationName,
        String ownerName,
        boolean stationPublic,
        boolean canManage,
        List<String> trustedNames
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("station_controller_sync");
    public static final Type<StationControllerSyncPayload> TYPE = new Type<>(ID);
    public static volatile Consumer<StationControllerSyncPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<FriendlyByteBuf, StationControllerSyncPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, StationControllerSyncPayload::pos,
            ByteBufCodecs.stringUtf8(64), StationControllerSyncPayload::stationName,
            ByteBufCodecs.stringUtf8(32), StationControllerSyncPayload::ownerName,
            ByteBufCodecs.BOOL, StationControllerSyncPayload::stationPublic,
            ByteBufCodecs.BOOL, StationControllerSyncPayload::canManage,
            ByteBufCodecs.stringUtf8(32).apply(ByteBufCodecs.list(32)), StationControllerSyncPayload::trustedNames,
            StationControllerSyncPayload::new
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
