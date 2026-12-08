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
import dev.galacticraft.mod.content.block.entity.machine.BeamReceiverBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.LaserWavelength;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * C2S configuration payload for {@link BeamReceiverBlockEntity}:
 * <ul>
 *   <li>{@code action == 0}: toggle TRANSMIT / RECEIVE mode</li>
 *   <li>{@code action == 1}: set {@link LaserWavelength} by {@code value} (0..4)</li>
 *   <li>{@code action == 2}: unlink target</li>
 * </ul>
 */
public record BeamReceiverConfigPayload(BlockPos pos, int action, int value) implements C2SPayload {
    public static final int ACTION_TOGGLE_MODE = 0;
    public static final int ACTION_SET_WAVELENGTH = 1;
    public static final int ACTION_UNLINK = 2;

    public static final Type<BeamReceiverConfigPayload> TYPE = new Type<>(Constant.id("beam_receiver_config"));
    public static final StreamCodec<ByteBuf, BeamReceiverConfigPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BeamReceiverConfigPayload::pos,
            ByteBufCodecs.VAR_INT, BeamReceiverConfigPayload::action,
            ByteBufCodecs.VAR_INT, BeamReceiverConfigPayload::value,
            BeamReceiverConfigPayload::new
    );

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        if (player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) > 64.0D) {
            return;
        }
        if (player.serverLevel().isLoaded(this.pos)
                && player.serverLevel().getBlockEntity(this.pos) instanceof BeamReceiverBlockEntity be) {
            switch (this.action) {
                case ACTION_TOGGLE_MODE -> be.setMode(be.getMode() == BeamReceiverBlockEntity.Mode.TRANSMIT
                        ? BeamReceiverBlockEntity.Mode.RECEIVE
                        : BeamReceiverBlockEntity.Mode.TRANSMIT);
                case ACTION_SET_WAVELENGTH -> be.setWavelength(LaserWavelength.byId(this.value));
                case ACTION_UNLINK -> be.setTargetPos(null);
                default -> {
                }
            }
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
