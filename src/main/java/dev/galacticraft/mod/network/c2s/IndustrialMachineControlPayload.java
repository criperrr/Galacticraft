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
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialControlHost;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Shared C2S control payload for Phase 2A+ industrial machines and multiblocks (ratio/treatment/mode
 * selectors, engagement valves/switches, and multiblock I/O port cycling).
 */
public record IndustrialMachineControlPayload(
        @NotNull BlockPos pos,
        int action,
        int value
) implements C2SPayload {
    public static final int ACTION_TOGGLE_ACTIVE = 1;
    public static final int ACTION_CYCLE_MODE_A = 2;
    public static final int ACTION_CYCLE_MODE_B = 3;
    public static final int ACTION_CYCLE_IO_PORT = 4;

    public static final CustomPacketPayload.Type<IndustrialMachineControlPayload> TYPE =
            new CustomPacketPayload.Type<>(Constant.id("industrial_machine_control"));

    public static final StreamCodec<RegistryFriendlyByteBuf, IndustrialMachineControlPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, IndustrialMachineControlPayload::pos,
                    ByteBufCodecs.VAR_INT, IndustrialMachineControlPayload::action,
                    ByteBufCodecs.VAR_INT, IndustrialMachineControlPayload::value,
                    IndustrialMachineControlPayload::new
            );

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(this.pos)) {
            return;
        }
        if (player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) > 100.0) {
            return;
        }
        if (level.getBlockEntity(this.pos) instanceof IndustrialControlHost host) {
            host.handleIndustrialControl(player, this.action, this.value);
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
