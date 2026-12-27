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
import dev.galacticraft.mod.content.block.platform.FlightOpsService;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Client-to-server action payload for the Aerospace DataPad OS {@code Flight Ops} app:
 * telemetry snapshot refresh, Antenna Module install/eject, terminal unpair, and range-validated
 * remote rocket launch / abort.
 */
public record FlightOpsActionPayload(
        int action,
        int intValue,
        @NotNull ResourceLocation targetDimension,
        @NotNull BlockPos targetPos
) implements C2SPayload {
    public static final int ACTION_REQUEST_SNAPSHOT = 0;
    public static final int ACTION_INSTALL_ANTENNA = 1;
    public static final int ACTION_REMOVE_ANTENNA = 2;
    public static final int ACTION_UNPAIR_TERMINAL = 3;
    public static final int ACTION_REMOTE_LAUNCH = 4;
    public static final int ACTION_REMOTE_ABORT = 5;

    public static final ResourceLocation DEFAULT_DIM = ResourceLocation.withDefaultNamespace("overworld");
    public static final ResourceLocation ID = Constant.id("flight_ops_action");
    public static final Type<FlightOpsActionPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<ByteBuf, FlightOpsActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FlightOpsActionPayload::action,
            ByteBufCodecs.VAR_INT, FlightOpsActionPayload::intValue,
            ResourceLocation.STREAM_CODEC, FlightOpsActionPayload::targetDimension,
            BlockPos.STREAM_CODEC, FlightOpsActionPayload::targetPos,
            FlightOpsActionPayload::new
    );

    public static @NotNull FlightOpsActionPayload requestSnapshot() {
        return new FlightOpsActionPayload(ACTION_REQUEST_SNAPSHOT, 0, DEFAULT_DIM, BlockPos.ZERO);
    }

    public static @NotNull FlightOpsActionPayload installAntenna(int invSlot) {
        return new FlightOpsActionPayload(ACTION_INSTALL_ANTENNA, invSlot, DEFAULT_DIM, BlockPos.ZERO);
    }

    public static @NotNull FlightOpsActionPayload removeAntenna() {
        return new FlightOpsActionPayload(ACTION_REMOVE_ANTENNA, 0, DEFAULT_DIM, BlockPos.ZERO);
    }

    public static @NotNull FlightOpsActionPayload unpairTerminal(@NotNull ResourceLocation dim, @NotNull BlockPos pos) {
        return new FlightOpsActionPayload(ACTION_UNPAIR_TERMINAL, 0, dim, pos);
    }

    public static @NotNull FlightOpsActionPayload remoteLaunch(@NotNull ResourceLocation dim, @NotNull BlockPos pos) {
        return new FlightOpsActionPayload(ACTION_REMOTE_LAUNCH, 0, dim, pos);
    }

    public static @NotNull FlightOpsActionPayload remoteAbort(@NotNull ResourceLocation dim, @NotNull BlockPos pos) {
        return new FlightOpsActionPayload(ACTION_REMOTE_ABORT, 0, dim, pos);
    }

    @Override
    public void handle(@NotNull ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        switch (this.action) {
            case ACTION_REQUEST_SNAPSHOT -> FlightOpsService.sendSnapshot(player);
            case ACTION_INSTALL_ANTENNA -> {
                FlightOpsService.installAntenna(player, this.intValue);
                FlightOpsService.sendSnapshot(player);
            }
            case ACTION_REMOVE_ANTENNA -> {
                FlightOpsService.removeAntenna(player);
                FlightOpsService.sendSnapshot(player);
            }
            case ACTION_UNPAIR_TERMINAL -> {
                FlightOpsService.unpairTerminal(player, this.targetDimension, this.targetPos);
                FlightOpsService.sendSnapshot(player);
            }
            case ACTION_REMOTE_LAUNCH -> {
                FlightOpsService.triggerRemoteLaunch(player, this.targetDimension, this.targetPos);
                FlightOpsService.sendSnapshot(player);
            }
            case ACTION_REMOTE_ABORT -> {
                FlightOpsService.triggerRemoteAbort(player, this.targetDimension, this.targetPos);
                FlightOpsService.sendSnapshot(player);
            }
            default -> {
            }
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
