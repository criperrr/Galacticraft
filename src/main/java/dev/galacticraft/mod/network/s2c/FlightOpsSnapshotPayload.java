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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Server-to-client snapshot for the Aerospace DataPad OS {@code Flight Ops} app.
 * Uses full 64-bit {@code long} codecs for TRE energy (up to {@code 2,000,000 GJ}) and fluid droplets
 * so values never suffer 16-bit {@code ContainerData} truncation.
 */
public record FlightOpsSnapshotPayload(
        boolean researchUnlocked,
        int installedAntennaTier,
        int localDisasterCategory,
        @NotNull String localDisasterSummary,
        @NotNull List<TerminalTelemetry> terminals
) implements S2CPayload {
    public static final ResourceLocation ID = Constant.id("flight_ops_snapshot");
    public static final Type<FlightOpsSnapshotPayload> TYPE = new Type<>(ID);

    /**
     * Client-side handler registered during client initialization so this payload class remains
     * 100% dedicated-server safe (zero {@code net.minecraft.client.*} references).
     */
    public static volatile Consumer<FlightOpsSnapshotPayload> CLIENT_HANDLER = payload -> {
    };

    public record TerminalTelemetry(
            int frequency,
            @NotNull ResourceLocation dimension,
            @NotNull BlockPos pos,
            @NotNull String kind,
            @NotNull String name,
            boolean online,
            boolean inRange,
            int platformTelemetryTier,
            int effectiveLinkTier,
            int distanceBlocks,
            long energyGj,
            long energyCapacityGj,
            int fuelPercent,
            int integrityPercent,
            long delugeWaterDroplets,
            long delugeWaterCapacity,
            boolean unitDocked,
            boolean launching,
            int launchCountdownTicks,
            boolean canRemoteLaunch,
            @NotNull String statusLine,
            int disasterCategory,
            @NotNull String disasterForecast
    ) {
        public static final StreamCodec<ByteBuf, TerminalTelemetry> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public @NotNull TerminalTelemetry decode(@NotNull ByteBuf buf) {
                int frequency = ByteBufCodecs.VAR_INT.decode(buf);
                ResourceLocation dimension = ResourceLocation.STREAM_CODEC.decode(buf);
                BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
                String kind = ByteBufCodecs.STRING_UTF8.decode(buf);
                String name = ByteBufCodecs.STRING_UTF8.decode(buf);
                boolean online = buf.readBoolean();
                boolean inRange = buf.readBoolean();
                int platformTier = ByteBufCodecs.VAR_INT.decode(buf);
                int effectiveTier = ByteBufCodecs.VAR_INT.decode(buf);
                int distanceBlocks = ByteBufCodecs.VAR_INT.decode(buf);
                long energyGj = ByteBufCodecs.VAR_LONG.decode(buf);
                long energyCapGj = ByteBufCodecs.VAR_LONG.decode(buf);
                int fuelPercent = ByteBufCodecs.VAR_INT.decode(buf);
                int integrityPercent = ByteBufCodecs.VAR_INT.decode(buf);
                long delugeWater = ByteBufCodecs.VAR_LONG.decode(buf);
                long delugeCap = ByteBufCodecs.VAR_LONG.decode(buf);
                boolean unitDocked = buf.readBoolean();
                boolean launching = buf.readBoolean();
                int countdown = ByteBufCodecs.VAR_INT.decode(buf);
                boolean canRemoteLaunch = buf.readBoolean();
                String statusLine = ByteBufCodecs.STRING_UTF8.decode(buf);
                int disasterCat = ByteBufCodecs.VAR_INT.decode(buf);
                String disasterForecast = ByteBufCodecs.STRING_UTF8.decode(buf);
                return new TerminalTelemetry(
                        frequency, dimension, pos, kind, name, online, inRange,
                        platformTier, effectiveTier, distanceBlocks,
                        energyGj, energyCapGj, fuelPercent, integrityPercent,
                        delugeWater, delugeCap, unitDocked, launching, countdown,
                        canRemoteLaunch, statusLine, disasterCat, disasterForecast
                );
            }

            @Override
            public void encode(@NotNull ByteBuf buf, @NotNull TerminalTelemetry v) {
                ByteBufCodecs.VAR_INT.encode(buf, v.frequency);
                ResourceLocation.STREAM_CODEC.encode(buf, v.dimension);
                BlockPos.STREAM_CODEC.encode(buf, v.pos);
                ByteBufCodecs.STRING_UTF8.encode(buf, v.kind);
                ByteBufCodecs.STRING_UTF8.encode(buf, v.name);
                buf.writeBoolean(v.online);
                buf.writeBoolean(v.inRange);
                ByteBufCodecs.VAR_INT.encode(buf, v.platformTelemetryTier);
                ByteBufCodecs.VAR_INT.encode(buf, v.effectiveLinkTier);
                ByteBufCodecs.VAR_INT.encode(buf, v.distanceBlocks);
                ByteBufCodecs.VAR_LONG.encode(buf, v.energyGj);
                ByteBufCodecs.VAR_LONG.encode(buf, v.energyCapacityGj);
                ByteBufCodecs.VAR_INT.encode(buf, v.fuelPercent);
                ByteBufCodecs.VAR_INT.encode(buf, v.integrityPercent);
                ByteBufCodecs.VAR_LONG.encode(buf, v.delugeWaterDroplets);
                ByteBufCodecs.VAR_LONG.encode(buf, v.delugeWaterCapacity);
                buf.writeBoolean(v.unitDocked);
                buf.writeBoolean(v.launching);
                ByteBufCodecs.VAR_INT.encode(buf, v.launchCountdownTicks);
                buf.writeBoolean(v.canRemoteLaunch);
                ByteBufCodecs.STRING_UTF8.encode(buf, v.statusLine);
                ByteBufCodecs.VAR_INT.encode(buf, v.disasterCategory);
                ByteBufCodecs.STRING_UTF8.encode(buf, v.disasterForecast);
            }
        };
    }

    public static final StreamCodec<ByteBuf, FlightOpsSnapshotPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull FlightOpsSnapshotPayload decode(@NotNull ByteBuf buf) {
            boolean unlocked = buf.readBoolean();
            int antTier = ByteBufCodecs.VAR_INT.decode(buf);
            int localCat = ByteBufCodecs.VAR_INT.decode(buf);
            String localSummary = ByteBufCodecs.STRING_UTF8.decode(buf);
            int count = Math.min(256, Math.max(0, ByteBufCodecs.VAR_INT.decode(buf)));
            List<TerminalTelemetry> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(TerminalTelemetry.STREAM_CODEC.decode(buf));
            }
            return new FlightOpsSnapshotPayload(unlocked, antTier, localCat, localSummary, list);
        }

        @Override
        public void encode(@NotNull ByteBuf buf, @NotNull FlightOpsSnapshotPayload p) {
            buf.writeBoolean(p.researchUnlocked);
            ByteBufCodecs.VAR_INT.encode(buf, p.installedAntennaTier);
            ByteBufCodecs.VAR_INT.encode(buf, p.localDisasterCategory);
            ByteBufCodecs.STRING_UTF8.encode(buf, p.localDisasterSummary);
            int count = Math.min(256, p.terminals.size());
            ByteBufCodecs.VAR_INT.encode(buf, count);
            for (int i = 0; i < count; i++) {
                TerminalTelemetry.STREAM_CODEC.encode(buf, p.terminals.get(i));
            }
        }
    };

    @Override
    public Runnable handle(ClientPlayNetworking.@NotNull Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
