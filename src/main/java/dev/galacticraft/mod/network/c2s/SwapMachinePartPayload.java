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
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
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
 * C2S payload triggered by clicking a component cell or the {@code [INSTALL / SWAP ALL]} button
 * in the lateral Maintenance drawer of {@code GCMachineScreen}.
 *
 * @param pos          the machine block position
 * @param slotIndex    component index {@code 0..N-1}, or {@code -1} to install/swap all eligible slots
 * @param allowExtract if {@code true} and no fresher spare is found in inventory, extracts the installed part
 */
public record SwapMachinePartPayload(@NotNull BlockPos pos, int slotIndex, boolean allowExtract) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("swap_machine_part");
    public static final Type<SwapMachinePartPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, SwapMachinePartPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SwapMachinePartPayload::pos,
            ByteBufCodecs.VAR_INT, SwapMachinePartPayload::slotIndex,
            ByteBufCodecs.BOOL, SwapMachinePartPayload::allowExtract,
            SwapMachinePartPayload::new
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
        if (!(player.containerMenu instanceof dev.galacticraft.machinelib.api.menu.MachineMenu<?> machineMenu)
                || machineMenu.be != machine) {
            return;
        }
        if (!machine.getSecurity().hasAccess(player)) {
            return;
        }
        if (machine instanceof MachineMaintenanceHost host && host.gc$getMaintenanceSpec() != null) {
            host.gc$ensureComponentsInitialized(DifficultyProfileSavedData.get(level).getDifficulty());
            host.gc$trySwapFromPlayerInventory(player, this.slotIndex, this.allowExtract);
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
