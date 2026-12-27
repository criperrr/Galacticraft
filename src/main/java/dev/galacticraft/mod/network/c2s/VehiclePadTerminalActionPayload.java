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
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.VehiclePadSize;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public record VehiclePadTerminalActionPayload(
        BlockPos pos,
        int action,
        int value,
        String padName
) implements C2SPayload {
    public static final int ACTION_SET_NAME = 0;
    public static final int ACTION_SET_SIZE = 1;
    public static final int ACTION_FORM_PAD = 2;
    public static final int ACTION_DISASSEMBLE_PAD = 3;
    public static final int ACTION_INSTALL_UPGRADE = 4;
    public static final int ACTION_REMOVE_UPGRADE = 5;

    public static final ResourceLocation ID = Constant.id("vehicle_pad_terminal_action");
    public static final Type<VehiclePadTerminalActionPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<ByteBuf, VehiclePadTerminalActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, VehiclePadTerminalActionPayload::pos,
            ByteBufCodecs.VAR_INT, VehiclePadTerminalActionPayload::action,
            ByteBufCodecs.VAR_INT, VehiclePadTerminalActionPayload::value,
            ByteBufCodecs.STRING_UTF8, VehiclePadTerminalActionPayload::padName,
            VehiclePadTerminalActionPayload::new
    );

    @Override
    public void handle(@NotNull ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        if (player.distanceToSqr(this.pos.getCenter()) > 100.0) {
            return;
        }
        if (!(player.serverLevel().getBlockEntity(this.pos) instanceof VehiclePadTerminalBlockEntity terminal)) {
            return;
        }
        switch (this.action) {
            case ACTION_SET_NAME -> terminal.setPadName(this.padName);
            case ACTION_SET_SIZE -> {
                VehiclePadSize[] sizes = VehiclePadSize.values();
                terminal.setPadSize(sizes[Math.floorMod(this.value, sizes.length)]);
            }
            case ACTION_FORM_PAD -> terminal.formVehiclePad(player, player.isCreative());
            case ACTION_DISASSEMBLE_PAD -> terminal.disassembleVehiclePad();
            case ACTION_INSTALL_UPGRADE -> {
                int invSlot = this.value & 0xFFFF;
                int preferredSlot = (this.value >>> 16) - 1;
                terminal.tryInstallUpgradeFromInventory(player, invSlot, preferredSlot);
            }
            case ACTION_REMOVE_UPGRADE -> terminal.tryRemoveOrCancelUpgrade(this.value, player);
            default -> {
            }
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
