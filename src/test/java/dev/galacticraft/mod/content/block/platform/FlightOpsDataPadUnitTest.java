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

package dev.galacticraft.mod.content.block.platform;

import dev.galacticraft.api.component.DataPadFlightOpsData;
import dev.galacticraft.mod.content.item.DataPadAntennaItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.network.c2s.FlightOpsActionPayload;
import dev.galacticraft.mod.network.s2c.FlightOpsSnapshotPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for Phase 6 Aerospace DataPad OS {@code Flight Ops}:
 * effective range law {@code min(antenna, platform)}, unlimited multi-terminal pairing,
 * NBT/StreamCodec persistence, and 64-bit TRE/fluid snapshot serialization (zero 16-bit truncation).
 */
class FlightOpsDataPadUnitTest {
    private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");
    private static final ResourceLocation MOON = ResourceLocation.fromNamespaceAndPath("galacticraft", "moon");

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void effectiveRangeFollowsMinimumOfAntennaAndPlatformTelemetry() {
        assertEquals(0, DataPadFlightOpsData.effectiveLinkTier(0, 3));
        assertEquals(0, DataPadFlightOpsData.effectiveLinkTier(3, 0));
        assertEquals(1, DataPadFlightOpsData.effectiveLinkTier(3, 1));
        assertEquals(1, DataPadFlightOpsData.effectiveLinkTier(1, 3));
        assertEquals(2, DataPadFlightOpsData.effectiveLinkTier(2, 3));
        assertEquals(3, DataPadFlightOpsData.effectiveLinkTier(3, 3));

        BlockPos origin = new BlockPos(0, 64, 0);
        BlockPos near = new BlockPos(512, 64, 0);
        BlockPos beyondMk1 = new BlockPos(513, 64, 0);
        BlockPos farSameDim = new BlockPos(25_000, 64, -18_000);

        // Tier 0 never reaches
        assertFalse(DataPadFlightOpsData.isWithinRange(0, OVERWORLD, origin, OVERWORLD, origin));

        // Mk I: <= 512 blocks same dimension
        assertTrue(DataPadFlightOpsData.isWithinRange(1, OVERWORLD, origin, OVERWORLD, near));
        assertFalse(DataPadFlightOpsData.isWithinRange(1, OVERWORLD, origin, OVERWORLD, beyondMk1));
        assertFalse(DataPadFlightOpsData.isWithinRange(1, OVERWORLD, origin, MOON, origin));

        // Mk II: whole current dimension, not cross-dimension
        assertTrue(DataPadFlightOpsData.isWithinRange(2, OVERWORLD, origin, OVERWORLD, farSameDim));
        assertFalse(DataPadFlightOpsData.isWithinRange(2, OVERWORLD, origin, MOON, origin));

        // Mk III: interplanetary
        assertTrue(DataPadFlightOpsData.isWithinRange(3, OVERWORLD, origin, MOON, farSameDim));
    }

    @Test
    void unlimitedMultiTerminalPairingAndCodecRoundTrip() {
        DataPadFlightOpsData data = DataPadFlightOpsData.EMPTY.withAntennaTier(3);
        for (int i = 0; i < 12; i++) {
            ResourceLocation dim = (i % 2 == 0) ? OVERWORLD : MOON;
            String kind = (i % 3 == 0) ? DataPadFlightOpsData.KIND_HANGAR
                    : ((i % 3 == 1) ? DataPadFlightOpsData.KIND_LANDING : DataPadFlightOpsData.KIND_VEHICLE);
            data = data.withPaired(new DataPadFlightOpsData.PairedTerminal(
                    100 + i, dim, new BlockPos(i * 32, 70, -i * 16), kind, "Pad-" + i
            ));
        }
        assertEquals(12, data.pairedTerminals().size());

        // Re-pairing an existing position updates in place rather than duplicating
        data = data.withPaired(new DataPadFlightOpsData.PairedTerminal(
                100, OVERWORLD, new BlockPos(0, 70, 0), DataPadFlightOpsData.KIND_HANGAR, "Renamed-Alpha"
        ));
        assertEquals(12, data.pairedTerminals().size());
        assertEquals("Renamed-Alpha", data.pairedTerminals().getFirst().label());

        // Unpair removes exact target
        data = data.withoutPaired(OVERWORLD, new BlockPos(0, 70, 0));
        assertEquals(11, data.pairedTerminals().size());
        assertFalse(data.isPaired(OVERWORLD, new BlockPos(0, 70, 0)));

        // NBT Codec roundtrip
        Tag encoded = DataPadFlightOpsData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        DataPadFlightOpsData decoded = DataPadFlightOpsData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertEquals(data, decoded);

        // StreamCodec roundtrip
        ByteBuf buf = Unpooled.buffer();
        DataPadFlightOpsData.STREAM_CODEC.encode(buf, data);
        DataPadFlightOpsData streamDecoded = DataPadFlightOpsData.STREAM_CODEC.decode(buf);
        assertEquals(data, streamDecoded);
        buf.release();
    }

    @Test
    void snapshotCodecPreservesFull64BitEnergyAndFluidWithoutTruncation() {
        FlightOpsSnapshotPayload.TerminalTelemetry entry = new FlightOpsSnapshotPayload.TerminalTelemetry(
                404,
                MOON,
                new BlockPos(-120, 80, 450),
                DataPadFlightOpsData.KIND_HANGAR,
                "Artemis 9x9",
                true,
                true,
                3,
                3,
                -1,
                1_987_654L,
                2_000_000L,
                96,
                99,
                5_184_000L,
                5_184_000L,
                true,
                false,
                0,
                true,
                "Pronto p/ disparo remoto",
                3,
                "CAT 3 · solar flare (PREV 42s)"
        );
        FlightOpsSnapshotPayload payload = new FlightOpsSnapshotPayload(
                true, 3, 2, "CAT 2 · dust storm (ATIVO 18s)", List.of(entry)
        );

        ByteBuf buf = Unpooled.buffer();
        FlightOpsSnapshotPayload.STREAM_CODEC.encode(buf, payload);
        FlightOpsSnapshotPayload decoded = FlightOpsSnapshotPayload.STREAM_CODEC.decode(buf);
        buf.release();

        assertEquals(payload, decoded);
        assertEquals(1_987_654L, decoded.terminals().getFirst().energyGj());
        assertEquals(2_000_000L, decoded.terminals().getFirst().energyCapacityGj());
        assertEquals(5_184_000L, decoded.terminals().getFirst().delugeWaterDroplets());
    }

    @Test
    void actionPayloadCodecAndAntennaItemsAreRegistered() {
        DataPadAntennaItem[] antennas = GCItems.allDataPadAntennaItems();
        assertEquals(3, antennas.length);
        assertEquals(1, GCItems.getDataPadAntennaItem(1).getTierLevel());
        assertEquals(2, GCItems.getDataPadAntennaItem(2).getTierLevel());
        assertEquals(3, GCItems.getDataPadAntennaItem(3).getTierLevel());

        FlightOpsActionPayload action = FlightOpsActionPayload.remoteLaunch(MOON, new BlockPos(12, 64, -8));
        ByteBuf buf = Unpooled.buffer();
        FlightOpsActionPayload.STREAM_CODEC.encode(buf, action);
        FlightOpsActionPayload decoded = FlightOpsActionPayload.STREAM_CODEC.decode(buf);
        buf.release();
        assertEquals(action, decoded);
    }
}
