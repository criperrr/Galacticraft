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

package dev.galacticraft.mod;

import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.mod.client.render.astro.PlanetaryRingSkyRenderer;
import dev.galacticraft.mod.client.render.dimension.GasGiantAtmosphereRenderer;
import dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.telemetry.PerfStatsCalculator;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolishWave3FollowupTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void formedPlatformCollisionMapsHaveExactSubVoxelPrecisionAndHollowCenter() {
        // PlatformProxyBlock MUST opt into dynamicShape() so Minecraft's BlockStateBase.Cache never
        // bypasses per-voxel PlatformProxyBlock#getCollisionShape lookups in-game.
        PlatformProxyBlock proxyBlock = new PlatformProxyBlock(BlockBehaviour.Properties.of());
        assertTrue(proxyBlock.hasDynamicShape(), "PlatformProxyBlock must enable dynamicShape() for per-voxel collision");

        for (PlatformType type : PlatformType.values()) {
            for (PlatformSize size : PlatformSize.values()) {
                if (PlatformSize.clampForType(type, size) != size) {
                    continue;
                }
                var voxels = PlatformCollisionRegistry.get(type, size);
                assertFalse(voxels.isEmpty(), "Expected non-empty collision map for " + size.modelKey(type));
            }
        }

        // vertical_9x9 hollow olm_armored_ring must NOT fill the open center at y=1;
        // blast pit at (0,0,0) is open into the y=-1 flame trench (BUG-004a), while concrete rim at (4,0,0) is 8px deck.
        BlockPos padCenter = new BlockPos(100, 64, -50);
        VoxelShape centerBlastPit = PlatformCollisionRegistry.getExactVoxelShape(
                PlatformType.VERTICAL, PlatformSize.SIZE_9X9, Direction.NORTH, padCenter, padCenter
        );
        assertNotNull(centerBlastPit);
        assertTrue(centerBlastPit.isEmpty(), "vertical_9x9 center blast aperture at y=0 must be open into flame trench");

        VoxelShape trenchFloor = PlatformCollisionRegistry.getExactVoxelShape(
                PlatformType.VERTICAL, PlatformSize.SIZE_9X9, Direction.NORTH, padCenter, padCenter.below()
        );
        assertNotNull(trenchFloor);
        assertFalse(trenchFloor.isEmpty(), "vertical_9x9 flame trench at y=-1 must provide solid floor/deflector support");

        VoxelShape rimDeck = PlatformCollisionRegistry.getExactVoxelShape(
                PlatformType.VERTICAL, PlatformSize.SIZE_9X9, Direction.NORTH, padCenter, padCenter.offset(4, 0, 0)
        );
        assertNotNull(rimDeck);
        assertEquals(0.5D, rimDeck.max(Direction.Axis.Y), 1.0E-6D, "Pad concrete deck rim must be 8px (0.5 blocks)");

        VoxelShape hollowBay = PlatformCollisionRegistry.getExactVoxelShape(
                PlatformType.VERTICAL, PlatformSize.SIZE_9X9, Direction.NORTH, padCenter, padCenter.above()
        );
        assertNotNull(hollowBay);
        assertTrue(hollowBay.isEmpty(), "Open rocket bay above vertical_9x9 deck must be passable");

        // horizontal_3x3 rear wall (-1, 1, -8) must be recessed (minZ >= 0.5) and low (maxY <= 0.5), not a full 16px block
        BlockPos wallWorld = PlatformBlueprint.toWorldPos(padCenter, Direction.NORTH, new BlockPos(-1, 1, -8));
        VoxelShape rearWall = PlatformCollisionRegistry.getExactVoxelShape(
                PlatformType.HORIZONTAL, PlatformSize.SIZE_3X3, Direction.NORTH, padCenter, wallWorld
        );
        assertNotNull(rearWall);
        assertFalse(rearWall.isEmpty());
        assertTrue(rearWall.min(Direction.Axis.Z) >= 0.5D, "Recessed rear wall must not create an invisible air barrier in front");
        assertTrue(rearWall.max(Direction.Axis.Y) <= 0.51D, "Low rear wall must not make players float at y=1.0");
    }

    @Test
    void platformCollisionRotationMatchesBlueprintWorldTransformAcrossAllFacings() {
        // Asymmetric box at East-North corner in local space: x=[12..16], y=[0..10], z=[2..6]
        int[] box = new int[]{12, 0, 2, 16, 10, 6};

        AABB north = PlatformCollisionRegistry.buildShapeForFacing(box, Direction.NORTH, BoundsShape.FULL).bounds();
        assertEquals(12.0 / 16.0, north.minX, 1.0E-6);
        assertEquals(2.0 / 16.0, north.minZ, 1.0E-6);
        assertEquals(10.0 / 16.0, north.maxY, 1.0E-6);

        // EAST: x' = 16 - z -> [10..14], z' = x -> [12..16]
        AABB east = PlatformCollisionRegistry.buildShapeForFacing(box, Direction.EAST, BoundsShape.FULL).bounds();
        assertEquals(10.0 / 16.0, east.minX, 1.0E-6);
        assertEquals(14.0 / 16.0, east.maxX, 1.0E-6);
        assertEquals(12.0 / 16.0, east.minZ, 1.0E-6);
        assertEquals(16.0 / 16.0, east.maxZ, 1.0E-6);

        // SOUTH: x' = 16 - x -> [0..4], z' = 16 - z -> [10..14]
        AABB south = PlatformCollisionRegistry.buildShapeForFacing(box, Direction.SOUTH, BoundsShape.FULL).bounds();
        assertEquals(0.0 / 16.0, south.minX, 1.0E-6);
        assertEquals(4.0 / 16.0, south.maxX, 1.0E-6);
        assertEquals(10.0 / 16.0, south.minZ, 1.0E-6);
        assertEquals(14.0 / 16.0, south.maxZ, 1.0E-6);

        // WEST: x' = z -> [2..6], z' = 16 - x -> [0..4]
        AABB west = PlatformCollisionRegistry.buildShapeForFacing(box, Direction.WEST, BoundsShape.FULL).bounds();
        assertEquals(2.0 / 16.0, west.minX, 1.0E-6);
        assertEquals(6.0 / 16.0, west.maxX, 1.0E-6);
        assertEquals(0.0 / 16.0, west.minZ, 1.0E-6);
        assertEquals(4.0 / 16.0, west.maxZ, 1.0E-6);

        // Verify world lookup with EAST rotation on horizontal_3x3 rear wall (-1, 1, -8)
        BlockPos padCenter = new BlockPos(0, 64, 0);
        BlockPos wallEastPos = PlatformBlueprint.toWorldPos(padCenter, Direction.EAST, new BlockPos(-1, 1, -8));
        VoxelShape wallEast = PlatformCollisionRegistry.getExactVoxelShape(
                PlatformType.HORIZONTAL, PlatformSize.SIZE_3X3, Direction.EAST, padCenter, wallEastPos
        );
        assertNotNull(wallEast);
        assertFalse(wallEast.isEmpty());
        // Local z in [9..16] rotated EAST becomes x in [0..7]
        assertTrue(wallEast.max(Direction.Axis.X) <= 0.5D, "Rotated EAST wall must map local +Z edge to world -X edge");
    }

    @Test
    void saturnWindPhaseIntegrationNeverJumpsDuringAltitudeAscentAndDescent() {
        double phase = 0.0D;
        double dt = 1.0D / 60.0D;
        double maxSpeed = 32.0D * 1.15D;

        // Sweep Y=200 -> Y=320 and back down Y=320 -> Y=200 (the exact zone where timeSec*speed glitched)
        for (int step = 0; step <= 240; step++) {
            double camY = step <= 120 ? (200.0D + step) : (320.0D - (step - 120));
            float intensity = GasGiantAtmosphereRenderer.computeWindCloudIntensity(camY);
            double speed = (15.0D + 17.0D * intensity) * 1.15D;
            double next = GasGiantAtmosphereRenderer.advanceWindPhase(phase, dt, speed);
            double delta = next - phase;
            assertTrue(delta > 0.0D, "Wind phase must advance monotonically forward");
            assertTrue(delta <= maxSpeed * dt + 1.0E-9D, "Wind phase step must never spike when altitude changes");
            phase = next;
        }

        // Guard against bad/huge dt values
        assertEquals(phase, GasGiantAtmosphereRenderer.advanceWindPhase(phase, -1.0D, 20.0D), 1.0E-9D);
        assertEquals(phase, GasGiantAtmosphereRenderer.advanceWindPhase(phase, Double.NaN, 20.0D), 1.0E-9D);
        assertEquals(phase + 0.25D * 20.0D, GasGiantAtmosphereRenderer.advanceWindPhase(phase, 10.0D, 20.0D), 1.0E-9D);
    }

    @Test
    void planetaryRingSmoothlyAlignsVerticalAsSpaceProgressRises() {
        assertEquals(PlanetaryRingSkyRenderer.SATURN.tiltDeg(),
                PlanetaryRingSkyRenderer.computeEffectiveTiltDeg(PlanetaryRingSkyRenderer.SATURN, 0.0F), 1.0E-4F);
        assertEquals(PlanetaryRingSkyRenderer.SATURN.azimuthDeg(),
                PlanetaryRingSkyRenderer.computeEffectiveAzimuthDeg(PlanetaryRingSkyRenderer.SATURN, 0.0F), 1.0E-4F);

        float expectedOrbitTilt = PlanetaryRingSkyRenderer.ORBITAL_RESIDUAL_TILT_DEG;
        float midTilt = PlanetaryRingSkyRenderer.computeEffectiveTiltDeg(PlanetaryRingSkyRenderer.SATURN, 0.5F);
        assertEquals((PlanetaryRingSkyRenderer.SATURN.tiltDeg() + expectedOrbitTilt) * 0.5F, midTilt, 1.0E-4F);

        assertEquals(expectedOrbitTilt,
                PlanetaryRingSkyRenderer.computeEffectiveTiltDeg(PlanetaryRingSkyRenderer.SATURN, 1.0F), 1.0E-4F);
        assertEquals(0.0F,
                PlanetaryRingSkyRenderer.computeEffectiveAzimuthDeg(PlanetaryRingSkyRenderer.SATURN, 1.0F), 1.0E-4F);
    }

    @Test
    void perfStatsCalculatorComputesFpsPercentilesAndClampedServerTps() {
        long[] frames = new long[100];
        for (int i = 0; i < 99; i++) {
            frames[i] = 10_000_000L; // 10 ms -> 100 FPS
        }
        frames[99] = 50_000_000L; // 50 ms -> 20 FPS worst 1% frame

        PerfStatsCalculator.Summary fpsSummary = PerfStatsCalculator.summarizeDurationsNanos(frames, 100, false);
        assertEquals(100, fpsSummary.samples());
        assertEquals(10.4D, fpsSummary.avgMs(), 1.0E-6D);
        assertEquals(10.0D, fpsSummary.p95Ms(), 1.0E-6D);
        assertEquals(10.0D, fpsSummary.p99Ms(), 1.0E-6D);
        assertEquals(50.0D, fpsSummary.maxMs(), 1.0E-6D);
        assertEquals(1000.0D / 10.4D, fpsSummary.avgRate(), 1.0E-4D);
        assertEquals(20.0D, fpsSummary.minRate(), 1.0E-4D);

        // Under-budget server ticks (15 ms) clamp cleanly to 20.0 TPS
        long[] fastTicks = new long[]{15_000_000L, 12_000_000L, 18_000_000L};
        PerfStatsCalculator.Summary fastServer = PerfStatsCalculator.summarizeServerTickTimes(fastTicks);
        assertEquals(20.0D, fastServer.avgRate(), 1.0E-6D);
        assertEquals(15.0D, fastServer.avgMs(), 1.0E-6D);

        // Overloaded server ticks (80 ms) report real degraded TPS (12.5 TPS)
        long[] slowTicks = new long[]{80_000_000L, 80_000_000L, 80_000_000L};
        PerfStatsCalculator.Summary slowServer = PerfStatsCalculator.summarizeServerTickTimes(slowTicks);
        assertEquals(12.5D, slowServer.avgRate(), 1.0E-6D);
        assertEquals(80.0D, slowServer.avgMs(), 1.0E-6D);
    }
}
