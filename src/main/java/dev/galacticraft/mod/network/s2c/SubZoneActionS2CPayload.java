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
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Server-to-client broadcast fired whenever a player interacts with a physical 3D sub-zone
 * (cradle insert/extract, lever flip, quench drawer cycle, or mechanical assembly stage step)
 * so all nearby players see live mechanical feedback, LEDs, particles, and sounds.
 */
public record SubZoneActionS2CPayload(
        @NotNull BlockPos masterPos,
        @NotNull String zoneId,
        int actionCode,
        int value
) implements S2CPayload {
    public static final int ACTION_CRADLE_INSERT = 1;
    public static final int ACTION_CRADLE_EXTRACT = 2;
    public static final int ACTION_LEVER_TOGGLE = 3;
    public static final int ACTION_DRAWER_CYCLE = 4;
    public static final int ACTION_ASSEMBLY_STAGE = 5;
    public static final int ACTION_QUENCH_COMPLETE = 6;

    public static final ResourceLocation ID = Constant.id("sub_zone_action");
    public static final Type<SubZoneActionS2CPayload> TYPE = new Type<>(ID);

    public static volatile Consumer<SubZoneActionS2CPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<ByteBuf, SubZoneActionS2CPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SubZoneActionS2CPayload::masterPos,
            ByteBufCodecs.STRING_UTF8, SubZoneActionS2CPayload::zoneId,
            ByteBufCodecs.VAR_INT, SubZoneActionS2CPayload::actionCode,
            ByteBufCodecs.VAR_INT, SubZoneActionS2CPayload::value,
            SubZoneActionS2CPayload::new
    );

    public static void broadcast(@NotNull ServerLevel level, @NotNull BlockPos masterPos, @NotNull String zoneId, int actionCode, int value) {
        SubZoneActionS2CPayload payload = new SubZoneActionS2CPayload(masterPos, zoneId, actionCode, value);
        for (ServerPlayer player : PlayerLookup.tracking(level, masterPos)) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public @NotNull Runnable handle(ClientPlayNetworking.@NotNull Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }
}
