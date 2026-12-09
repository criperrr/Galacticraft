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

package dev.galacticraft.mod.attachments;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/**
 * Per-player synchronized visor state (manual open/closed + optional auto-visor toggle).
 * Synced to all tracking clients so multiplayer observers see visor animations in real time.
 */
@SuppressWarnings("UnstableApiUsage")
public record PlayerVisorAttachment(boolean visorOpen, boolean autoVisor) {
    public static final PlayerVisorAttachment DEFAULT = new PlayerVisorAttachment(false, false);

    public static final Codec<PlayerVisorAttachment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("visor_open", false).forGetter(PlayerVisorAttachment::visorOpen),
            Codec.BOOL.optionalFieldOf("auto_visor", false).forGetter(PlayerVisorAttachment::autoVisor)
    ).apply(instance, PlayerVisorAttachment::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerVisorAttachment> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PlayerVisorAttachment::visorOpen,
            ByteBufCodecs.BOOL, PlayerVisorAttachment::autoVisor,
            PlayerVisorAttachment::new
    );

    public @NotNull PlayerVisorAttachment withVisorOpen(boolean open) {
        return new PlayerVisorAttachment(open, this.autoVisor);
    }

    public @NotNull PlayerVisorAttachment withAutoVisor(boolean auto) {
        return new PlayerVisorAttachment(this.visorOpen, auto);
    }

    public static @NotNull PlayerVisorAttachment get(@NotNull LivingEntity entity) {
        PlayerVisorAttachment state = entity.getAttached(GCAttachments.PLAYER_VISOR);
        return state != null ? state : DEFAULT;
    }

    public static boolean isVisorOpen(@NotNull LivingEntity entity) {
        return get(entity).visorOpen();
    }

    public static boolean isAutoVisor(@NotNull LivingEntity entity) {
        return get(entity).autoVisor();
    }

    public static void setVisorOpen(@NotNull LivingEntity entity, boolean open) {
        PlayerVisorAttachment current = get(entity);
        if (current.visorOpen() != open) {
            entity.setAttached(GCAttachments.PLAYER_VISOR, current.withVisorOpen(open));
        }
    }

    public static void setAutoVisor(@NotNull LivingEntity entity, boolean auto) {
        PlayerVisorAttachment current = get(entity);
        if (current.autoVisor() != auto) {
            entity.setAttached(GCAttachments.PLAYER_VISOR, current.withAutoVisor(auto));
        }
    }
}
