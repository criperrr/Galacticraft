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

package dev.galacticraft.mod.network.s2c;

import dev.galacticraft.impl.network.s2c.S2CPayload;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.misc.cape.CapeMode;
import io.netty.handler.codec.DecoderException;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public record CapeAssignmentsPacket(List<Entry> entries) implements S2CPayload {
    private static final int MAX_ENTRIES = 1024;
    public static final ResourceLocation ID = Constant.id("cape_assignments");
    public static final Type<CapeAssignmentsPacket> TYPE = new Type<>(ID);
    public static volatile Consumer<CapeAssignmentsPacket> CLIENT_HANDLER = payload -> {
    };

    public static final class Entry {
        public final String uuid;
        public final CapeMode mode;
        public final String gcCapeId;

        public Entry(String uuid, CapeMode mode, String gcCapeId) {
            this.uuid = uuid;
            this.mode = mode;
            this.gcCapeId = gcCapeId;
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, CapeAssignmentsPacket> STREAM_CODEC =
            StreamCodec.of(
                    (buf, msg) -> {
                        int count = Math.min(msg.entries.size(), MAX_ENTRIES);
                        buf.writeVarInt(count);
                        for (int i = 0; i < count; i++) {
                            Entry e = msg.entries.get(i);
                            buf.writeUtf(e.uuid, 64);
                            buf.writeEnum(e.mode);
                            buf.writeBoolean(e.gcCapeId != null);
                            if (e.gcCapeId != null) buf.writeUtf(e.gcCapeId, 128);
                        }
                    },
                    buf -> {
                        int n = buf.readVarInt();
                        if (n < 0 || n > MAX_ENTRIES) {
                            throw new DecoderException("Invalid CapeAssignmentsPacket entry count: " + n);
                        }
                        List<Entry> list = new ArrayList<>(n);
                        for (int i = 0; i < n; i++) {
                            String uuid = buf.readUtf(64);
                            CapeMode mode = buf.readEnum(CapeMode.class);
                            String id = buf.readBoolean() ? buf.readUtf(128) : null;
                            list.add(new Entry(uuid, mode, id));
                        }
                        return new CapeAssignmentsPacket(list);
                    }
            );

    @Override
    public Runnable handle(@NotNull ClientPlayNetworking.Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}