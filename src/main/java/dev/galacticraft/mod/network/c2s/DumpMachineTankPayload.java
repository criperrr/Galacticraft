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
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.mod.Constant;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * C2S payload triggered by clicking the compact {@code DUMP} button underneath any fluid or gas
 * tank in {@code GCMachineScreen}, clearing that specific internal machine tank on the server.
 *
 * @param pos       the machine block position
 * @param tankIndex fluid storage slot index ({@code 0..N-1}) to clear
 */
public record DumpMachineTankPayload(@NotNull BlockPos pos, int tankIndex) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("dump_machine_tank");
    public static final Type<DumpMachineTankPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, DumpMachineTankPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DumpMachineTankPayload::pos,
            ByteBufCodecs.VAR_INT, DumpMachineTankPayload::tankIndex,
            DumpMachineTankPayload::new
    );

    @Override
    public void handle(@NotNull ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(this.pos)) {
            return;
        }
        if (player.distanceToSqr(Vec3.atCenterOf(this.pos)) > 64.0D) {
            return;
        }
        if (!(level.getBlockEntity(this.pos) instanceof MachineBlockEntity machine)) {
            return;
        }
        if (!(player.containerMenu instanceof MachineMenu<?> machineMenu) || machineMenu.be != machine) {
            return;
        }
        if (!machine.getSecurity().hasAccess(player)) {
            return;
        }
        dumpTank(machine, this.tankIndex);
    }

    /**
     * Empties the specified fluid/gas tank slot on the given machine if valid and non-empty.
     *
     * @param machine   target machine block entity
     * @param tankIndex zero-based fluid slot index
     * @return {@code true} if fluid or gas was removed from the tank
     */
    public static boolean dumpTank(@NotNull MachineBlockEntity machine, int tankIndex) {
        if (tankIndex < 0 || tankIndex >= machine.fluidStorage().size()) {
            return false;
        }
        FluidResourceSlot slot = machine.fluidStorage().slot(tankIndex);
        if (slot.isEmpty()) {
            return false;
        }
        long extracted = slot.extract(slot.getAmount());
        if (extracted > 0L) {
            machine.setChanged();
            return true;
        }
        return false;
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
