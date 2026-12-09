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
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.item.SensorGlassesItem;
import dev.galacticraft.mod.network.s2c.SensorMachineTelemetrySyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight 4 Hz C2S telemetry probe sent while a player wearing {@link SensorGlassesItem}
 * inspects a {@link MachineBlockEntity} in-world, requesting live server-authoritative energy
 * and fluid storage readings.
 */
public record SensorMachineTelemetryProbePayload(@NotNull BlockPos pos) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("sensor_machine_probe");
    public static final Type<SensorMachineTelemetryProbePayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, SensorMachineTelemetryProbePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBlockPos(payload.pos),
            buf -> new SensorMachineTelemetryProbePayload(buf.readBlockPos())
    );

    private static final long MIN_INTERVAL_TICKS = 4L;
    private static final double MAX_DISTANCE_SQ = 12.0D * 12.0D;
    private static final Map<UUID, Long> LAST_PROBE_TICK = new ConcurrentHashMap<>();

    public static void clearPlayer(@NotNull UUID playerId) {
        LAST_PROBE_TICK.remove(playerId);
    }

    public static void clearAll() {
        LAST_PROBE_TICK.clear();
    }

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        if (!SensorGlassesItem.isWearing(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long nowTick = level.getGameTime();
        Long last = LAST_PROBE_TICK.get(player.getUUID());
        if (last != null && nowTick - last < MIN_INTERVAL_TICKS && nowTick >= last) {
            return;
        }
        LAST_PROBE_TICK.put(player.getUUID(), nowTick);

        if (player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) > MAX_DISTANCE_SQ) {
            return;
        }
        if (!level.isLoaded(this.pos)) {
            return;
        }
        BlockEntity be = level.getBlockEntity(this.pos);
        if (!(be instanceof MachineBlockEntity machine)) {
            return;
        }

        long energy = machine.energyStorage().getAmount();
        long energyCap = machine.energyStorage().getCapacity();
        long fluidAmt = 0L;
        long fluidCap = 0L;
        int fluidSlots = machine.fluidStorage().size();
        for (int i = 0; i < fluidSlots; i++) {
            var slot = machine.fluidStorage().slot(i);
            fluidAmt += slot.getAmount();
            fluidCap += slot.getCapacity();
        }
        ServerPlayNetworking.send(player, new SensorMachineTelemetrySyncPayload(
                this.pos, energy, energyCap, fluidAmt, fluidCap, machine.isActive()
        ));
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
