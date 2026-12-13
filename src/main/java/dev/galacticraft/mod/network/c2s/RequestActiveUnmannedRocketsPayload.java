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
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.network.s2c.SyncActiveUnmannedRocketsPayload;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client-to-server request for all active unmanned {@link ModularRocketFlightEntity} vehicles
 * in the player's current dimension.
 */
public record RequestActiveUnmannedRocketsPayload() implements C2SPayload {
    public static final RequestActiveUnmannedRocketsPayload INSTANCE = new RequestActiveUnmannedRocketsPayload();
    public static final StreamCodec<ByteBuf, RequestActiveUnmannedRocketsPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final ResourceLocation ID = Constant.id("request_active_unmanned_rockets");
    public static final Type<RequestActiveUnmannedRocketsPayload> TYPE = new Type<>(ID);

    /**
     * Horizontal (XZ) radio uplink radius in blocks. Vertical altitude (Y) is unrestricted so
     * rockets ascending to orbit ({@code Y >= 1200}) never lose signal during launch.
     */
    public static final double REMOTE_LINK_MAX_RANGE = 512.0;

    public static double horizontalDistanceSqr(@NotNull Entity a, @NotNull Entity b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    public static boolean isWithinHorizontalRange(@NotNull Entity a, @NotNull Entity b, double maxHorizRange) {
        return horizontalDistanceSqr(a, b) <= maxHorizRange * maxHorizRange;
    }

    @Override
    public void handle(@NotNull ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        List<SyncActiveUnmannedRocketsPayload.Entry> list = new ArrayList<>();
        for (ModularRocketFlightEntity rocket : serverLevel.getEntities(
                GCEntityTypes.MODULAR_ROCKET_FLIGHT,
                e -> e.isAlive() && e.isUnmanned()
        )) {
            boolean inRange = isWithinHorizontalRange(rocket, player, REMOTE_LINK_MAX_RANGE);
            int total = rocket.getCargoSlotCapacity();
            int occupied = SpatialRocketCargoHelper.countOccupiedCells(rocket.getCargoInventory(), total);
            list.add(new SyncActiveUnmannedRocketsPayload.Entry(
                    rocket.getId(),
                    rocket.getUnmannedLabel(),
                    rocket.getFlightPhase().ordinal(),
                    rocket.getX(),
                    rocket.getY(),
                    rocket.getZ(),
                    rocket.getTotalFuelPercent(),
                    occupied,
                    total,
                    inRange
            ));
        }
        list.sort(Comparator.comparingDouble(e -> {
            double dx = e.x() - player.getX();
            double dy = e.y() - player.getY();
            double dz = e.z() - player.getZ();
            return dx * dx + dy * dy + dz * dz;
        }));
        List<SyncActiveUnmannedRocketsPayload.Entry> combined = new ArrayList<>();
        combined.addAll(dev.galacticraft.mod.content.rocket.launch.UnmannedOrbitalDispatchManager.listOrbitingEntries(serverLevel));
        combined.addAll(list);
        ServerPlayNetworking.send(player, new SyncActiveUnmannedRocketsPayload(combined));
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
