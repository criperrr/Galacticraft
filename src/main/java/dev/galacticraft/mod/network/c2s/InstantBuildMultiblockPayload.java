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
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Client-to-server payload triggered by Creative {@code Shift+Click} with the {@code StandardWrench}
 * on an anchored DataPad multiblock hologram. Strictly server-authoritative: validates Creative mode,
 * distance, loaded chunks, and resolves blocks solely from {@link IndustrialMultiblockRegistry}.
 */
public record InstantBuildMultiblockPayload(
        @NotNull ResourceLocation blueprintId,
        @NotNull BlockPos masterPos,
        @NotNull Direction facing
) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("instant_build_multiblock");
    public static final Type<InstantBuildMultiblockPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<ByteBuf, InstantBuildMultiblockPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, InstantBuildMultiblockPayload::blueprintId,
            BlockPos.STREAM_CODEC, InstantBuildMultiblockPayload::masterPos,
            Direction.STREAM_CODEC, InstantBuildMultiblockPayload::facing,
            InstantBuildMultiblockPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        ServerLevel level = player.serverLevel();
        IndustrialMultiblockRegistry.instantBuildAndForm(level, this.blueprintId, this.masterPos, this.facing, player);
    }
}
