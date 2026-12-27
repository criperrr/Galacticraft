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
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

/**
 * Client-to-server payload commanding a formed vertical launch tower elevator to travel to a
 * specific named {@link PlatformCollisionRegistry.ElevatorStop}.
 */
public record SelectElevatorFloorPayload(
        @NotNull BlockPos terminalPos,
        int targetStopIndex
) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("select_elevator_floor");
    public static final Type<SelectElevatorFloorPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<ByteBuf, SelectElevatorFloorPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SelectElevatorFloorPayload::terminalPos,
            ByteBufCodecs.VAR_INT, SelectElevatorFloorPayload::targetStopIndex,
            SelectElevatorFloorPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        Level level = player.level();
        if (!level.isLoaded(this.terminalPos)) {
            return;
        }
        if (!(level.getBlockEntity(this.terminalPos) instanceof HangarTerminalBlockEntity terminal)) {
            return;
        }
        if (!terminal.isFormed()) {
            return;
        }
        PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(
                terminal.getPlatformType(),
                terminal.getPlatformSize()
        );
        boolean isCapsuleStop = this.targetStopIndex == PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX;
        if (track == null || (!isCapsuleStop && (this.targetStopIndex < 0 || this.targetStopIndex >= track.stopCount()))) {
            return;
        }
        if (isCapsuleStop && !terminal.hasActiveCrewBridgeTarget()) {
            return;
        }
        BlockPos padCenter = terminal.getPadCenterPos();
        if (padCenter == null) {
            return;
        }
        // Validate player is actually near the tower elevator shaft/cab/call panels or Crew Access Bridge
        AABB interactZone = track.worldFootprintAabb(
                padCenter,
                terminal.getFacing(),
                padCenter.getY() - 2.0D,
                padCenter.getY() + track.maxFloorTopY() + 6.0D
        ).inflate(8.0D, 2.0D, 8.0D);
        if (!interactZone.contains(player.position())) {
            return;
        }
        if (terminal.commandElevatorFloor(this.targetStopIndex)) {
            level.playSound(
                    null,
                    player.blockPosition(),
                    SoundEvents.UI_BUTTON_CLICK.value(),
                    SoundSource.BLOCKS,
                    0.7F,
                    1.15F
            );
        }
    }
}
