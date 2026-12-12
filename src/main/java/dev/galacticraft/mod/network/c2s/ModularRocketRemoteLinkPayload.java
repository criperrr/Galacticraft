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
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.network.s2c.StartRocketRemotePayload;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

/**
 * Client-to-server handshake to establish or release a remote telemetry/control uplink with
 * an active unmanned {@link ModularRocketFlightEntity}.
 */
public record ModularRocketRemoteLinkPayload(int entityId, boolean connect) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("modular_rocket_remote_link");
    public static final Type<ModularRocketRemoteLinkPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<ByteBuf, ModularRocketRemoteLinkPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ModularRocketRemoteLinkPayload::entityId,
            ByteBufCodecs.BOOL, ModularRocketRemoteLinkPayload::connect,
            ModularRocketRemoteLinkPayload::new
    );

    @Override
    public void handle(@NotNull ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.entityId < 0) {
            if (this.connect) {
                dev.galacticraft.mod.content.rocket.launch.UnmannedOrbitalDispatchManager.openOrbitalDispatchFor(player, this.entityId);
            }
            return;
        }
        Entity entity = serverLevel.getEntity(this.entityId);
        if (!(entity instanceof ModularRocketFlightEntity rocket) || !rocket.isAlive()) {
            if (this.connect) {
                player.displayClientMessage(Component.literal("[REMOTO] Foguete não encontrado ou fora de alcance.").withStyle(ChatFormatting.RED), true);
            }
            return;
        }
        if (!rocket.isUnmanned()) {
            if (this.connect) {
                player.displayClientMessage(Component.literal("[REMOTO] Este foguete é tripulado (possui cápsula com assento).").withStyle(ChatFormatting.YELLOW), true);
            }
            return;
        }
        if (!this.connect) {
            if (rocket.isRemoteOperator(player)) {
                rocket.setRemoteOperator(null);
            }
            return;
        }

        double maxRange = RequestActiveUnmannedRocketsPayload.REMOTE_LINK_MAX_RANGE;
        if (!RequestActiveUnmannedRocketsPayload.isWithinHorizontalRange(rocket, player, maxRange)) {
            double horizDist = Math.sqrt(RequestActiveUnmannedRocketsPayload.horizontalDistanceSqr(rocket, player));
            player.displayClientMessage(
                    Component.literal(String.format("[REMOTO] Fora do alcance horizontal de rádio (%.0fm / máx %.0fm) em (%d, %d, %d).",
                            horizDist, maxRange, rocket.blockPosition().getX(), rocket.blockPosition().getY(), rocket.blockPosition().getZ()))
                            .withStyle(ChatFormatting.RED),
                    false
            );
            return;
        }

        var currentOperator = rocket.getRemoteOperatorUuid();
        if (currentOperator != null && !currentOperator.equals(player.getUUID()) && !player.hasPermissions(2)) {
            if (serverLevel.getServer().getPlayerList().getPlayer(currentOperator) != null) {
                player.displayClientMessage(
                        Component.literal("[REMOTO] Este foguete já está sob controle remoto de outro operador.").withStyle(ChatFormatting.YELLOW),
                        true
                );
                return;
            }
        }

        rocket.setRemoteOperator(player.getUUID());
        ServerPlayNetworking.send(player, new StartRocketRemotePayload(rocket.getId()));
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
