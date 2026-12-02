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
import dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Client-to-server action packet for {@link StationControllerBlockEntity} (rename station,
 * toggle public/private visibility, trust/distrust team players, or request metadata sync).
 */
public record StationControllerActionPayload(
        BlockPos pos,
        byte action,
        String value
) implements C2SPayload {
    public static final byte ACTION_RENAME = 0;
    public static final byte ACTION_TOGGLE_VISIBILITY = 1;
    public static final byte ACTION_TRUST_PLAYER = 2;
    public static final byte ACTION_DISTRUST_PLAYER = 3;
    public static final byte ACTION_REQUEST_SYNC = 4;
    public static final byte ACTION_DESTROY_STATION = 5;
    public static final String CONFIRM_DESTROY_TOKEN = "CONFIRM_DESTROY_5S";

    public static final ResourceLocation ID = Constant.id("station_controller_action");
    public static final Type<StationControllerActionPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, StationControllerActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, StationControllerActionPayload::pos,
            ByteBufCodecs.BYTE, StationControllerActionPayload::action,
            ByteBufCodecs.stringUtf8(64), StationControllerActionPayload::value,
            StationControllerActionPayload::new
    );

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(this.pos) || player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) > 64.0D) {
            return;
        }
        if (level.getBlockEntity(this.pos) instanceof StationControllerBlockEntity controller) {
            controller.handleAction(level, player, this.action, this.value);
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
