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

package dev.galacticraft.mod.network;

import dev.galacticraft.api.fluid.FluidData;
import dev.galacticraft.api.util.StreamCodecs;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.ai.CargoLoadCondition;
import dev.galacticraft.api.vehicle.ai.VehicleMissionConfig;
import dev.galacticraft.api.vehicle.ai.VehicleMissionRole;
import dev.galacticraft.impl.network.s2c.GearInvPayload;
import dev.galacticraft.impl.network.s2c.OxygenUpdatePayload;
import dev.galacticraft.mod.network.s2c.BubbleSizePayload;
import dev.galacticraft.mod.network.s2c.BubbleUpdatePayload;
import dev.galacticraft.mod.network.s2c.CapeAssignmentsPacket;
import dev.galacticraft.mod.network.s2c.FootprintPacket;
import dev.galacticraft.mod.network.s2c.FootprintRemovedPacket;
import dev.galacticraft.mod.network.s2c.OpenCelestialScreenPayload;
import dev.galacticraft.mod.network.s2c.OpenUnmannedCelestialScreenPayload;
import dev.galacticraft.mod.network.s2c.ResetPerspectivePacket;
import dev.galacticraft.mod.network.s2c.SyncActiveUnmannedRocketsPayload;
import dev.galacticraft.mod.network.s2c.SyncResearchProgressPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Wave1SafetyAndCodecTest {
    @Test
    void streamCodecsArrayRejectsNegativeAndOversizedLengths() {
        StreamCodec<ByteBuf, Integer[]> codec = StreamCodecs.array(ByteBufCodecs.VAR_INT, Integer[]::new, 8);

        ByteBuf validBuf = Unpooled.buffer();
        codec.encode(validBuf, new Integer[]{1, 2, 3});
        assertArrayEquals(new Integer[]{1, 2, 3}, codec.decode(validBuf));

        ByteBuf negativeBuf = Unpooled.buffer();
        VarInt.write(negativeBuf, -1);
        assertThrows(DecoderException.class, () -> codec.decode(negativeBuf));

        ByteBuf oversizedBuf = Unpooled.buffer();
        VarInt.write(oversizedBuf, 999999);
        assertThrows(DecoderException.class, () -> codec.decode(oversizedBuf));
    }

    @Test
    void streamCodecsOfEnumRejectsOutOfRangeOrdinal() {
        StreamCodec<ByteBuf, Direction> codec = StreamCodecs.ofEnum(Direction.values());

        ByteBuf validBuf = Unpooled.buffer();
        codec.encode(validBuf, Direction.NORTH);
        assertEquals(Direction.NORTH, codec.decode(validBuf));

        ByteBuf badBuf = Unpooled.buffer();
        badBuf.writeByte(99);
        assertThrows(DecoderException.class, () -> codec.decode(badBuf));
    }

    @Test
    void vehicleConfigurationStreamCodecRejectsOversizedCounts() {
        VehicleConfiguration valid = new VehicleConfiguration(
                ResourceLocation.fromNamespaceAndPath("galacticraft", "apollo_lrv"),
                Map.of("battery", ResourceLocation.fromNamespaceAndPath("galacticraft", "vehicle_battery_basic")),
                0xFFFFFF,
                1234L,
                0L,
                Map.of("battery", 0.9F)
        );
        ByteBuf buf = Unpooled.buffer();
        VehicleConfiguration.STREAM_CODEC.encode(buf, valid);
        VehicleConfiguration decoded = VehicleConfiguration.STREAM_CODEC.decode(buf);
        assertEquals(valid.chassisId(), decoded.chassisId());
        assertEquals(1234L, decoded.storedEnergy());

        ByteBuf malicious = Unpooled.buffer();
        ResourceLocation.STREAM_CODEC.encode(malicious, valid.chassisId());
        ByteBufCodecs.VAR_INT.encode(malicious, 9999);
        assertThrows(DecoderException.class, () -> VehicleConfiguration.STREAM_CODEC.decode(malicious));
    }

    @Test
    void vehicleMissionConfigStreamCodecRejectsOversizedWaypoints() {
        VehicleMissionConfig valid = new VehicleMissionConfig(
                true,
                VehicleMissionRole.CARGO_SHUTTLE,
                List.of(new BlockPos(1, 64, 2)),
                Optional.of(new BlockPos(0, 64, 0)),
                CargoLoadCondition.INACTIVITY_60_TICKS,
                48,
                false,
                true,
                6.0D,
                "",
                90
        );
        ByteBuf buf = Unpooled.buffer();
        VehicleMissionConfig.STREAM_CODEC.encode(buf, valid);
        VehicleMissionConfig decoded = VehicleMissionConfig.STREAM_CODEC.decode(buf);
        assertEquals(1, decoded.waypoints().size());
        assertEquals(new BlockPos(1, 64, 2), decoded.waypoints().getFirst());

        ByteBuf malicious = Unpooled.buffer();
        ByteBufCodecs.BOOL.encode(malicious, true);
        VehicleMissionRole.STREAM_CODEC.encode(malicious, VehicleMissionRole.CARGO_SHUTTLE);
        ByteBufCodecs.VAR_INT.encode(malicious, 5000);
        assertThrows(DecoderException.class, () -> VehicleMissionConfig.STREAM_CODEC.decode(malicious));
    }

    @Test
    void oxygenDataCodecEnforces512ByteCap() {
        BitSet bits = new BitSet();
        bits.set(4095);
        OxygenUpdatePayload.OxygenData datum = new OxygenUpdatePayload.OxygenData((byte) 17, bits);
        ByteBuf buf = Unpooled.buffer();
        OxygenUpdatePayload.OxygenData.CODEC.encode(buf, datum);
        OxygenUpdatePayload.OxygenData decoded = OxygenUpdatePayload.OxygenData.CODEC.decode(buf);
        assertEquals((byte) 17, decoded.section());
        assertTrue(decoded.data().get(4095));

        ByteBuf oversized = Unpooled.buffer();
        ByteBufCodecs.BYTE.encode(oversized, (byte) 0);
        ByteBufCodecs.BYTE_ARRAY.encode(oversized, new byte[1024]);
        assertThrows(DecoderException.class, () -> OxygenUpdatePayload.OxygenData.CODEC.decode(oversized));
    }

    @Test
    void fluidDataClampsNegativeAmountAndNullVariant() {
        FluidData sanitized = new FluidData(null, -500L);
        assertEquals(FluidVariant.blank(), sanitized.variant());
        assertEquals(0L, sanitized.amount());
    }

    @Test
    void bubbleSizePayloadRejectsNegativeAndNaN() {
        assertThrows(IllegalArgumentException.class, () -> new BubbleSizePayload(BlockPos.ZERO, -1.0D));
        assertThrows(IllegalArgumentException.class, () -> new BubbleSizePayload(BlockPos.ZERO, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new BubbleSizePayload(BlockPos.ZERO, Double.POSITIVE_INFINITY));
        assertNotNull(new BubbleSizePayload(BlockPos.ZERO, 0.0D));
    }

    @Test
    void s2cPayloadsHaveDedicatedServerSafeClientHandlerDelegates() {
        assertNotNull(GearInvPayload.CLIENT_HANDLER);
        assertNotNull(OxygenUpdatePayload.CLIENT_HANDLER);
        assertNotNull(BubbleSizePayload.CLIENT_HANDLER);
        assertNotNull(BubbleUpdatePayload.CLIENT_HANDLER);
        assertNotNull(ResetPerspectivePacket.CLIENT_HANDLER);
        assertNotNull(FootprintPacket.CLIENT_HANDLER);
        assertNotNull(FootprintRemovedPacket.CLIENT_HANDLER);
        assertNotNull(CapeAssignmentsPacket.CLIENT_HANDLER);
        assertNotNull(OpenCelestialScreenPayload.CLIENT_HANDLER);
        assertNotNull(OpenUnmannedCelestialScreenPayload.CLIENT_HANDLER);
        assertNotNull(SyncResearchProgressPayload.CLIENT_HANDLER);
        assertNotNull(SyncActiveUnmannedRocketsPayload.CLIENT_HANDLER);
    }
}
