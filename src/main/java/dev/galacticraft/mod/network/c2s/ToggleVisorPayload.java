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

import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.impl.network.c2s.C2SPayload;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

/**
 * Client-to-server payload requesting a helmet visor toggle or auto-visor mode toggle.
 */
@SuppressWarnings("UnstableApiUsage")
public record ToggleVisorPayload(boolean toggleAutoMode) implements C2SPayload {
    public static final ResourceLocation ID = Constant.id("toggle_suit_visor");
    public static final Type<ToggleVisorPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, ToggleVisorPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBoolean(payload.toggleAutoMode),
            buf -> new ToggleVisorPayload(buf.readBoolean())
    );

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        if (!(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SpaceSuitPiece)) {
            return;
        }
        PlayerVisorAttachment current = PlayerVisorAttachment.get(player);
        if (this.toggleAutoMode) {
            boolean nextAuto = !current.autoVisor();
            player.setAttached(GCAttachments.PLAYER_VISOR, current.withAutoVisor(nextAuto));
            player.displayClientMessage(
                    Component.translatable(nextAuto ? Translations.Suit.VISOR_AUTO_ON : Translations.Suit.VISOR_AUTO_OFF)
                            .withStyle(nextAuto ? ChatFormatting.AQUA : ChatFormatting.GRAY),
                    true
            );
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.35F, nextAuto ? 1.35F : 0.95F);
            return;
        }

        boolean nextOpen = !current.visorOpen();
        // Manual override disables auto-visor so it does not immediately fight the player
        player.setAttached(GCAttachments.PLAYER_VISOR, new PlayerVisorAttachment(nextOpen, false, current.rcsEnabled()));
        player.level().playSound(
                null,
                player.getX(),
                player.getY() + player.getEyeHeight(),
                player.getZ(),
                dev.galacticraft.mod.content.GCSounds.SUIT_VISOR_SEAL,
                SoundSource.PLAYERS,
                0.60F,
                nextOpen ? 1.12F : 0.92F
        );
        player.displayClientMessage(
                Component.translatable(nextOpen ? Translations.Suit.VISOR_OPENED : Translations.Suit.VISOR_CLOSED)
                        .withStyle(nextOpen ? ChatFormatting.GOLD : ChatFormatting.GREEN),
                true
        );
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
