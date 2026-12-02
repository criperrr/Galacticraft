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

package dev.galacticraft.mod.content.station;

import dev.galacticraft.api.entity.orbital.ZeroGPropulsionProvider;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.gravity.GravityFieldEntry;
import dev.galacticraft.mod.gravity.GravityFieldStorage;
import dev.galacticraft.mod.gravity.GravityMode;
import dev.galacticraft.mod.network.c2s.ModularRocketControlPayload;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpaceStationRefactorTest {
    @Test
    void inverseProportionalRadiusAndVolumeFollowExactBounds() {
        assertEquals(32.0F, GravityFieldEntry.computeMaxRadius(0.50F), 0.01F);
        assertEquals(16.0F, GravityFieldEntry.computeMaxRadius(1.00F), 0.01F);
        assertEquals(10.67F, GravityFieldEntry.computeMaxRadius(1.50F), 0.02F);
        assertEquals(8.0F, GravityFieldEntry.computeMaxRadius(2.00F), 0.01F);
        // Zero and NaN must never divide by zero.
        assertEquals(32.0F, GravityFieldEntry.computeMaxRadius(0.0F), 0.01F);
        assertEquals(16.0F, GravityFieldEntry.computeMaxRadius(Float.NaN), 0.01F);

        assertEquals(3072, GravityFieldEntry.computeMaxVolume(0.50F));
        assertEquals(1536, GravityFieldEntry.computeMaxVolume(1.00F));
        assertEquals(768, GravityFieldEntry.computeMaxVolume(2.00F));
    }

    @Test
    void approximateRadiusFalloffRespectsDeadzoneAndMaxOverlap() {
        BlockPos origin = new BlockPos(10, 62, 6);
        GravityFieldEntry highG = GravityFieldEntry.approximateRadius(origin, 2.00F, 30.0F, true);
        // Requested 30m at 2.00g must clamp to 8.00m.
        assertEquals(8.0F, highG.activeRadius(), 0.01F);
        // Inside core (< r - 2 = 6m): full 2.00g
        assertEquals(2.00F, highG.sampleGravity(10.5, 62.5, 6.5), 0.001F);
        assertEquals(2.00F, highG.sampleGravity(15.5, 62.5, 6.5), 0.001F);
        // Inside falloff [6.0, 8.0]: strictly between 0 and 2.00g
        float edgeSample = highG.sampleGravity(17.5, 62.5, 6.5);
        assertTrue(edgeSample > 0.08F && edgeSample < 2.00F, "Expected smooth falloff sample, got " + edgeSample);
        // Outside radius: 0g
        assertEquals(0.0F, highG.sampleGravity(19.0, 62.5, 6.5), 0.001F);

        // Overlap resolution returns max g
        GravityFieldStorage storage = new GravityFieldStorage();
        storage.put(GravityFieldEntry.approximateRadius(origin, 0.50F, 24.0F, false));
        storage.put(GravityFieldEntry.approximateRadius(new BlockPos(12, 62, 6), 1.25F, 12.0F, false));
        assertEquals(1.25F, storage.resolveGravity(11.5, 62.5, 6.5, 0.0F), 0.001F);
        assertEquals(0.50F, storage.resolveGravity(28.5, 62.5, 6.5, 0.0F), 0.001F);
        assertEquals(0.0F, storage.resolveGravity(60.0, 62.5, 6.5, 0.0F), 0.001F);
    }

    @Test
    void sealedFloodFillBitSetDirtyInvalidationAndCodecRoundTrip() {
        BlockPos origin = new BlockPos(0, 64, 0);
        LongOpenHashSet room = new LongOpenHashSet();
        for (int x = 1; x <= 3; x++) {
            for (int y = 64; y <= 65; y++) {
                for (int z = 1; z <= 3; z++) {
                    room.add(BlockPos.asLong(x, y, z));
                }
            }
        }
        GravityFieldEntry entry = GravityFieldEntry.sealedFloodFill(origin, 1.00F, room, true);
        assertEquals(GravityMode.SEALED_FLOOD_FILL, entry.mode());
        assertEquals(18, entry.sealedCount());
        assertEquals(1.00F, entry.sampleGravity(2.5, 64.5, 2.5), 0.001F);
        assertEquals(0.0F, entry.sampleGravity(4.5, 64.5, 2.5), 0.001F);

        // Dirty-only invalidation on wall change (x=4 touches maxX=3+1) vs distant change (x=20)
        GravityFieldStorage storage = new GravityFieldStorage();
        storage.put(entry);
        assertTrue(storage.hasFloodFillFields());
        storage.markAffectedFloodFillDirty(20, 64, 20);
        assertFalse(storage.consumeDirty(origin));
        storage.markAffectedFloodFillDirty(4, 64, 2);
        assertTrue(storage.consumeDirty(origin));
        assertFalse(storage.consumeDirty(origin));

        // StreamCodec round-trip
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        GravityFieldEntry.STREAM_CODEC.encode(buf, entry);
        GravityFieldEntry decoded = GravityFieldEntry.STREAM_CODEC.decode(buf);
        assertEquals(GravityMode.SEALED_FLOOD_FILL, decoded.mode());
        assertEquals(18, decoded.sealedCount());
        assertEquals(1.00F, decoded.sampleGravity(2.5, 64.5, 2.5), 0.001F);
        assertEquals(0.0F, decoded.sampleGravity(4.5, 64.5, 2.5), 0.001F);
    }

    @Test
    void zeroGPropulsionProviderExtensionHookRegistersAndUnregistersCleanly() {
        ZeroGPropulsionProvider mockRcs = new ZeroGPropulsionProvider() {
            @Override
            public boolean canPropelInOpenVacuum(net.minecraft.world.entity.player.Player player) {
                return true;
            }

            @Override
            public boolean isMagneticallyAnchored(net.minecraft.world.entity.player.Player player) {
                return true;
            }
        };
        assertFalse(ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(null));
        ZeroGPropulsionProvider.register(mockRcs);
        try {
            assertTrue(ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(null));
            assertTrue(ZeroGPropulsionProvider.isAnyMagneticallyAnchored(null));
            assertFalse(ZeroGPropulsionProvider.hasAnyActiveTether(null));
        } finally {
            ZeroGPropulsionProvider.unregister(mockRcs);
        }
        assertFalse(ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(null));
    }

    @Test
    void stationModuleTypesHaveExpectedSpatialCargoFootprints() {
        assertEquals(3, StationModuleType.CORE.cargoWidth());
        assertEquals(3, StationModuleType.CORE.cargoHeight());
    }

    @Test
    void gravityNormalizerEnergyCostScalesWithGravityDifferenceAndPenalizesAntiGravity() {
        // Matching planet gravity (Earth 1.00g -> 1.00g) must cost 0 gJ/t
        assertEquals(0L, dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity.computeEnergyCost(
                1.00F, 1.00F, GravityMode.APPROXIMATE_RADIUS, 16.0F, 0
        ));

        // Reducing below Earth gravity (1.00g -> 0.16g) must cost much more than increasing on Earth (1.00g -> 2.00g)
        // or generating 0.16g in 0g orbit!
        long earthAntiGravity = dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity.computeEnergyCost(
                0.16F, 1.00F, GravityMode.APPROXIMATE_RADIUS, 32.0F, 0
        );
        long earthHighGravity = dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity.computeEnergyCost(
                2.00F, 1.00F, GravityMode.APPROXIMATE_RADIUS, 8.0F, 0
        );
        long orbitLowGravity = dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity.computeEnergyCost(
                0.16F, 0.00F, GravityMode.APPROXIMATE_RADIUS, 32.0F, 0
        );
        assertTrue(earthAntiGravity > earthHighGravity * 4, "Expected anti-gravity on Earth to cost much more than 2g boost");
        assertTrue(earthAntiGravity > orbitLowGravity * 5, "Expected counteracting 1g->0.16g to cost much more than 0g->0.16g");
    }

    @Test
    void horizontalDockingAttitudeAlignsNoseTowardAllFourCardinalPorts() {
        for (Direction portFacing : Direction.Plane.HORIZONTAL) {
            float noseYaw = portFacing.getOpposite().toYRot();
            Quaternionf attitude = ModularRocketFlightEntity.buildAttitudeQuaternion(noseYaw, 90.0F, 0.0F);
            Vector3f nose = new Vector3f(0.0F, 1.0F, 0.0F);
            attitude.transform(nose);

            assertEquals(-portFacing.getStepX(), nose.x, 1.0E-4F, "X mismatch for port " + portFacing);
            assertEquals(0.0F, nose.y, 1.0E-4F, "Y mismatch for port " + portFacing);
            assertEquals(-portFacing.getStepZ(), nose.z, 1.0E-4F, "Z mismatch for port " + portFacing);
        }
    }

    @Test
    void dockingControlFlagsAreDistinctNonOverlappingBits() {
        int[] flags = new int[]{
                ModularRocketControlPayload.FLAG_MANUAL_STAGE,
                ModularRocketControlPayload.FLAG_TOGGLE_AUTOPILOT,
                ModularRocketControlPayload.FLAG_LES_ABORT,
                ModularRocketControlPayload.FLAG_TOGGLE_LANDING_GEAR,
                ModularRocketControlPayload.FLAG_RETRO_BURN,
                ModularRocketControlPayload.FLAG_ENGINE_CUTOFF,
                ModularRocketControlPayload.FLAG_ROLL_LEFT,
                ModularRocketControlPayload.FLAG_ROLL_RIGHT,
                ModularRocketControlPayload.FLAG_UNDOCK
        };
        int seen = 0;
        for (int flag : flags) {
            assertEquals(1, Integer.bitCount(flag));
            assertEquals(0, seen & flag, "Duplicate flag bit: " + flag);
            seen |= flag;
        }
    }

    @Test
    void autoParachuteDeploysOnlyAtOrBelow300BlocksAglWhileDescending() {
        assertEquals(300.0D, ModularRocketFlightEntity.AUTO_PARACHUTE_DEPLOY_AGL, 0.01D);
        // High-altitude descent above 300m AGL must NOT deploy parachutes prematurely
        assertFalse(ModularRocketFlightEntity.shouldAutoDeployParachute(950.0D, -0.80D));
        assertFalse(ModularRocketFlightEntity.shouldAutoDeployParachute(300.1D, -0.50D));
        // Ascending below 300m AGL must NOT deploy parachutes
        assertFalse(ModularRocketFlightEntity.shouldAutoDeployParachute(150.0D, 0.40D));
        assertFalse(ModularRocketFlightEntity.shouldAutoDeployParachute(150.0D, -0.02D));
        // Descending at or below 300m AGL MUST deploy parachutes
        assertTrue(ModularRocketFlightEntity.shouldAutoDeployParachute(300.0D, -0.10D));
        assertTrue(ModularRocketFlightEntity.shouldAutoDeployParachute(120.0D, -1.20D));
    }

    @Test
    void stationLimitIsFivePerBodyAndAllocatesUniqueIds() {
        assertEquals(5, dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.MAX_STATIONS_PER_BODY);
        var earthKey = net.minecraft.resources.ResourceKey.create(
                dev.galacticraft.api.registry.AddonRegistries.CELESTIAL_BODY,
                net.minecraft.resources.ResourceLocation.parse("galacticraft:earth")
        );
        java.util.Set<net.minecraft.resources.ResourceLocation> used = new java.util.HashSet<>();
        for (int i = 0; i < 5; i++) {
            var allocated = dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.allocateSatelliteId(earthKey, "Criper", used);
            assertTrue(used.add(allocated), "Expected unique satellite ID at slot " + i);
        }
        assertEquals(5, used.size());
        assertTrue(used.contains(net.minecraft.resources.ResourceLocation.parse("galacticraft:earth_criper")));
        assertTrue(used.contains(net.minecraft.resources.ResourceLocation.parse("galacticraft:earth_criper_5")));
    }

    @Test
    void satelliteOwnershipPublicAndTeamVisibilityFlagsWorkCorrectly() {
        java.util.UUID owner = java.util.UUID.randomUUID();
        java.util.UUID teammate = java.util.UUID.randomUUID();
        var data = new dev.galacticraft.impl.satellite.SatelliteOwnershipDataImpl(owner, "Owner", java.util.List.of(), false);
        assertFalse(data.open());
        data.trust(teammate);
        data.trust(teammate); // idempotent
        data.trust(owner); // owner not duplicated in trusted list
        assertEquals(1, data.trusted().size());
        assertTrue(data.trusted().contains(teammate));

        data.open(true);
        assertTrue(data.open());
        data.distrust(teammate);
        assertTrue(data.trusted().isEmpty());
    }

    @Test
    void stationControllerNameSanitizerTrimsAndCapsLength() {
        assertEquals("ISS Alpha-1", dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity.sanitizeStationName("  ISS Alpha-1  "));
        String longName = "A".repeat(48);
        assertEquals(32, dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity.sanitizeStationName(longName).length());
    }

    @Test
    void singleplayerOwnershipSyncGrantsLocalAccessWithoutWeakeningMultiplayerOrLan() {
        java.util.UUID oldOwner = java.util.UUID.randomUUID();
        java.util.UUID newLocalUuid = java.util.UUID.randomUUID();
        var data = new dev.galacticraft.impl.satellite.SatelliteOwnershipDataImpl(oldOwner, "Player207", java.util.List.of(), false);

        // Multiplayer and LAN must never auto-trust another UUID
        assertFalse(dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.grantSingleplayerAccess(false, false, newLocalUuid, data));
        assertFalse(dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.grantSingleplayerAccess(true, true, newLocalUuid, data));
        assertTrue(data.trusted().isEmpty());

        // Singleplayer non-LAN grants trusted access while keeping station private
        assertTrue(dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.grantSingleplayerAccess(true, false, newLocalUuid, data));
        assertTrue(data.trusted().contains(newLocalUuid));
        assertFalse(data.open());

        // Idempotent on subsequent logins and for existing owner
        assertFalse(dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.grantSingleplayerAccess(true, false, newLocalUuid, data));
        assertFalse(dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.grantSingleplayerAccess(true, false, oldOwner, data));
        assertEquals(1, data.trusted().size());
    }

    @Test
    void machineSoundStatusHandlerSafelyIgnoresNullClientOrLevel() {
        dev.galacticraft.mod.client.sounds.GCSoundManager.onStatusChanged(null, null, net.minecraft.core.BlockPos.ZERO, null, null);
    }

    @Test
    void destroyStationHoldConfirmRequiresFullFiveSeconds() {
        assertEquals(5000L, dev.galacticraft.mod.client.gui.screen.ingame.StationControllerScreen.HOLD_CONFIRM_DURATION_MS);
        assertEquals(0.0F, dev.galacticraft.mod.client.gui.screen.ingame.StationControllerScreen.computeHoldProgress(-100L), 1.0E-5F);
        assertEquals(0.0F, dev.galacticraft.mod.client.gui.screen.ingame.StationControllerScreen.computeHoldProgress(0L), 1.0E-5F);
        assertEquals(0.5F, dev.galacticraft.mod.client.gui.screen.ingame.StationControllerScreen.computeHoldProgress(2500L), 1.0E-5F);
        assertEquals(0.99F, dev.galacticraft.mod.client.gui.screen.ingame.StationControllerScreen.computeHoldProgress(4950L), 1.0E-5F);
        assertEquals(1.0F, dev.galacticraft.mod.client.gui.screen.ingame.StationControllerScreen.computeHoldProgress(5000L), 1.0E-5F);
        assertEquals(1.0F, dev.galacticraft.mod.client.gui.screen.ingame.StationControllerScreen.computeHoldProgress(9000L), 1.0E-5F);
        assertEquals(5, dev.galacticraft.mod.network.c2s.StationControllerActionPayload.ACTION_DESTROY_STATION);
        assertFalse(dev.galacticraft.mod.network.c2s.StationControllerActionPayload.CONFIRM_DESTROY_TOKEN.isBlank());
    }

    @Test
    void satelliteOrbitalSlotsAreDistinctAndClearOfParentPlanet() {
        java.util.Set<Double> distances = new java.util.HashSet<>();
        java.util.Set<Double> phases = new java.util.HashSet<>();
        for (int slot = 0; slot < dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.MAX_STATIONS_PER_BODY; slot++) {
            var pos = dev.galacticraft.impl.universe.celestialbody.type.SatelliteType.createOrbitalPosition(slot);
            assertTrue(pos.config() instanceof dev.galacticraft.impl.universe.position.config.OrbitalCelestialPositionConfig);
            var cfg = (dev.galacticraft.impl.universe.position.config.OrbitalCelestialPositionConfig) pos.config();
            assertTrue(cfg.distance() >= 12.5D && cfg.distance() < 20.0D, "Orbit distance out of band: " + cfg.distance());
            assertTrue(cfg.orbitTime() >= 15.0D && cfg.orbitTime() <= 60.0D, "Orbit period should animate visibly: " + cfg.orbitTime());
            assertTrue(distances.add(cfg.distance()), "Duplicate orbital distance at slot " + slot);
            assertTrue(phases.add(cfg.phaseShift()), "Duplicate orbital phase at slot " + slot);
        }
    }
}
