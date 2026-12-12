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
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

/**
 * C2S payload for Immersive-Vehicles-style vehicle panel actions:
 * ignition, headlights, animated doors/ramp, parking brake, cargo bay, and dashboard gauge assignment.
 */
public record VehicleControlActionPayload(int entityId, @NotNull String action, @NotNull String targetSlot, @NotNull String value) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("vehicle_control_action");
    public static final CustomPacketPayload.Type<VehicleControlActionPayload> TYPE = new CustomPacketPayload.Type<>(ID);

    public static final StreamCodec<ByteBuf, VehicleControlActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VehicleControlActionPayload::entityId,
            ByteBufCodecs.stringUtf8(64), VehicleControlActionPayload::action,
            ByteBufCodecs.stringUtf8(64), VehicleControlActionPayload::targetSlot,
            ByteBufCodecs.stringUtf8(128), VehicleControlActionPayload::value,
            VehicleControlActionPayload::new
    );

    private static boolean requiresSeatedDriver(@NotNull String action) {
        return switch (action) {
            case "set_throttle", "rocket_dock_action", "rocket_tilt_toggle" -> true;
            default -> false;
        };
    }

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        var player = context.player();
        Entity entity = player.level().getEntity(this.entityId);
        if (!(entity instanceof ModularVehicleEntity vehicle) || !vehicle.isAlive()) {
            return;
        }
        boolean seated = player.getVehicle() == vehicle;
        if (!seated && player.distanceToSqr(vehicle) > 64.0) {
            return;
        }
        if (!seated && requiresSeatedDriver(this.action)
                && !vehicle.isRemoteControllableDrone()
                && !vehicle.getDerivedStats().seats().isEmpty()) {
            return;
        }
        vehicle.handlePanelAction(player, this.action, this.targetSlot, this.value);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
