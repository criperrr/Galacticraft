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

package dev.galacticraft.impl.network;

import dev.galacticraft.api.accessor.GearInventoryProvider;
import dev.galacticraft.impl.internal.accessor.ChunkSectionOxygenAccessor;
import dev.galacticraft.impl.network.s2c.*;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Handles client-bound (S2C) packets.
 */
@Environment(EnvType.CLIENT)
public class GCApiClientPacketReceivers {
    public static void register() {
        GearInvPayload.CLIENT_HANDLER = payload -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            if (level.getEntity(payload.entityId()) instanceof GearInventoryProvider provider) {
                Container container = provider.galacticraft$getGearInv();
                int limit = Math.min(payload.items().length, container.getContainerSize());
                for (int i = 0; i < limit; i++) {
                    container.setItem(i, payload.items()[i]);
                }
            }
        };

        OxygenUpdatePayload.CLIENT_HANDLER = payload -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            int cx = ChunkPos.getX(payload.chunk());
            int cz = ChunkPos.getZ(payload.chunk());
            if (!level.hasChunk(cx, cz)) {
                return;
            }
            LevelChunk chunk = level.getChunk(cx, cz);
            int sectionCount = chunk.getSectionsCount();
            for (OxygenUpdatePayload.OxygenData datum : payload.data()) {
                int sectionIdx = Byte.toUnsignedInt(datum.section());
                if (sectionIdx >= 0 && sectionIdx < sectionCount) {
                    ChunkSectionOxygenAccessor accessor = (ChunkSectionOxygenAccessor) chunk.getSection(sectionIdx);
                    accessor.galacticraft$setBits(datum.data());
                }
            }
        };

        registerPacket(AddSatellitePayload.TYPE);
        registerPacket(GearInvPayload.TYPE);
        registerPacket(OxygenUpdatePayload.TYPE);
        registerPacket(RemoveSatellitePayload.TYPE);
        registerPacket(ResearchUpdatePayload.TYPE);
        registerPacket(UpdateSatellitePayload.TYPE);
    }

    public static <P extends S2CPayload> void registerPacket(CustomPacketPayload.Type<P> type) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> context.client().execute(payload.handle(context)));
    }
}
