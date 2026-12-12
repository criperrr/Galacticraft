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
import dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Updates configuration of a {@link GravityNormalizerBlockEntity} from the client machine screen.
 */
public record GravityNormalizerConfigPayload(
        BlockPos pos,
        byte modeId,
        float targetGravity,
        float requestedRadius,
        boolean previewVisible,
        boolean powerEnabled
) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("gravity_normalizer_config");
    public static final Type<GravityNormalizerConfigPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, GravityNormalizerConfigPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, GravityNormalizerConfigPayload::pos,
            ByteBufCodecs.BYTE, GravityNormalizerConfigPayload::modeId,
            ByteBufCodecs.FLOAT, GravityNormalizerConfigPayload::targetGravity,
            ByteBufCodecs.FLOAT, GravityNormalizerConfigPayload::requestedRadius,
            ByteBufCodecs.BOOL, GravityNormalizerConfigPayload::previewVisible,
            ByteBufCodecs.BOOL, GravityNormalizerConfigPayload::powerEnabled,
            GravityNormalizerConfigPayload::new
    );

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        if (!Float.isFinite(this.targetGravity) || !Float.isFinite(this.requestedRadius)) {
            return;
        }
        if (player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) > 64.0D) {
            return;
        }
        if (!player.serverLevel().isLoaded(this.pos)) {
            return;
        }
        if (player.serverLevel().getBlockEntity(this.pos) instanceof GravityNormalizerBlockEntity be) {
            be.applyConfiguration(this.modeId, this.targetGravity, this.requestedRadius, this.previewVisible, this.powerEnabled);
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
