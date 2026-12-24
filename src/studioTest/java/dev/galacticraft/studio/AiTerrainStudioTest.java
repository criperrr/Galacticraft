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

package dev.galacticraft.studio;

import dev.galacticraft.studio.ai.PlanetaryMacroScanner;
import dev.galacticraft.studio.ai.PoiScanner;
import dev.galacticraft.studio.ai.VoxelCameraRenderer;
import dev.galacticraft.studio.ai.VoxelVolume;
import dev.galacticraft.studio.engine.ProgressiveLodSampler;
import dev.galacticraft.studio.oracle.WorldgenOracle;
import dev.galacticraft.studio.render.FastPngEncoder;
import dev.galacticraft.studio.render.VoxelTextureBank;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure headless unit tests for GC5 Worldgen Studio AI components (zero Minecraft client/parent-dir deps).
 */
class AiTerrainStudioTest {

    @Test
    void sparseBrickDdaMatchesNaiveSingleLevelZeroPixelDiff() {
        // 3x3x3 bricks (48x48x48) containing empty bricks, uniform solid bricks, uniform water bricks,
        // and mixed bricks with stairs/pillars/water pools!
        int bxN = 3, byN = 3, bzN = 3;
        int totalBricks = bxN * byN * bzN;
        byte[][] bricks = new byte[totalBricks][];
        byte[] uniformPal = new byte[totalBricks];

        // Palette: 0=air, 1=opaque stone, 2=opaque terracotta, 3=translucent fluid, 4=emissive lava
        int[] palRgb = {0x000000, 0x80848A, 0xB85C3A, 0x3A74D8, 0xF06818};
        byte[] palFlags = {
                0,
                VoxelTextureBank.BIT_OPAQUE,
                VoxelTextureBank.BIT_OPAQUE,
                VoxelTextureBank.BIT_TRANSLUCENT_FLUID,
                (byte) (VoxelTextureBank.BIT_OPAQUE | VoxelTextureBank.BIT_EMISSIVE)
        };
        int[] palTile = {0, 1, 2, 3, 4};

        // Uniform solid floor brick at (1, 0, 1)
        uniformPal[((0 * bzN) + 1) * bxN + 1] = 1;
        // Uniform translucent water brick at (2, 0, 1)
        uniformPal[((0 * bzN) + 1) * bxN + 2] = 3;
        // Uniform solid tower at (0, 1, 0)
        uniformPal[((1 * bzN) + 0) * bxN + 0] = 2;

        // Mixed brick at (1, 1, 1) with stepped arch + water pocket + emissive block
        int mixedIdx = ((1 * bzN) + 1) * bxN + 1;
        byte[] mixed = new byte[4096];
        for (int ly = 0; ly < 16; ly++) {
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    int idx = (ly << 8) | (lz << 4) | lx;
                    if (ly < 4) {
                        mixed[idx] = 1;
                    } else if (ly < 7 && lx >= 4 && lx <= 11 && lz >= 4 && lz <= 11) {
                        mixed[idx] = 3; // water basin
                    } else if (lx == 12 && lz == 12 && ly < 12) {
                        mixed[idx] = 2; // pillar
                    } else if (lx == 6 && lz == 6 && ly == 8) {
                        mixed[idx] = 4; // emissive floating marker
                    }
                }
            }
        }
        bricks[mixedIdx] = mixed;
        uniformPal[mixedIdx] = (byte) VoxelVolume.MIXED_BRICK;

        // Build synthetic 16x16 texture tiles
        int[] flatTiles = new int[5 * 256];
        for (int t = 0; t < 5; t++) {
            for (int p = 0; p < 256; p++) {
                int delta = ((p & 15) + (p >> 4)) & 7;
                int base = palRgb[t];
                int r = Math.min(255, ((base >>> 16) & 0xFF) + delta);
                int g = Math.min(255, ((base >>> 8) & 0xFF) + delta);
                int b = Math.min(255, (base & 0xFF) + delta);
                flatTiles[(t << 8) | p] = (r << 16) | (g << 8) | b;
            }
        }
        VoxelTextureBank texBank = VoxelTextureBank.syntheticForTest(flatTiles, 5);
        VoxelVolume vol = VoxelVolume.createSyntheticForTest(bxN, byN, bzN, bricks, uniformPal, palRgb, palFlags, palTile);

        List<PoiScanner.CameraSpec> cameras = List.of(
                new PoiScanner.CameraSpec("oblique_ne", "NE", 44.3F, 42.7F, 43.1F, 22.0F, 18.0F, 22.0F, 60.0F, "textured"),
                new PoiScanner.CameraSpec("oblique_sw", "SW", 3.2F, 36.5F, 44.8F, 24.0F, 16.0F, 20.0F, 62.0F, "textured"),
                new PoiScanner.CameraSpec("nadir", "Nadir", 24.0F, 47.0F, 24.01F, 24.0F, 16.0F, 24.0F, 54.0F, "textured"),
                new PoiScanner.CameraSpec("low_x", "LowX", 46.5F, 22.1F, 24.2F, 16.0F, 18.0F, 24.0F, 58.0F, "textured")
        );

        for (PoiScanner.CameraSpec cam : cameras) {
            int[] fastPx = VoxelCameraRenderer.renderBufferForTest(96, 96, cam, vol, texBank, false);
            int[] naivePx = VoxelCameraRenderer.renderBufferForTest(96, 96, cam, vol, texBank, true);
            int diffs = 0;
            for (int i = 0; i < fastPx.length; i++) {
                if (fastPx[i] != naivePx[i]) {
                    diffs++;
                }
            }
            assertEquals(0, diffs, "Sparse-brick DDA must have 0-pixel diff vs naive 1-level DDA for camera " + cam.id());
        }
    }

    @Test
    void fftAutocorrelationHandlesFlatVoidWithoutNaNAndDetectsPeriodicTiling() {
        int res = 257;
        short[] flat = new short[res * res];
        Arrays.fill(flat, (short) 64);
        PlanetaryMacroScanner.TilingMetrics flatMetrics = PlanetaryMacroScanner.computeTilingAutocorrelation2D(flat, res, 16);
        assertFalse(Double.isNaN(flatMetrics.peakAutocorrelation()), "Flat field must never produce NaN");
        assertEquals(0.0, flatMetrics.peakAutocorrelation(), 1e-9);

        // Synthetic strictly periodic terrain with period = 32 cells (512 blocks)
        short[] periodic = new short[res * res];
        for (int z = 0; z < res; z++) {
            for (int x = 0; x < res; x++) {
                double val = Math.sin(2.0 * Math.PI * x / 32.0) * 20.0 + Math.cos(2.0 * Math.PI * z / 32.0) * 15.0;
                periodic[z * res + x] = (short) Math.round(80.0 + val);
            }
        }
        PlanetaryMacroScanner.TilingMetrics perMetrics = PlanetaryMacroScanner.computeTilingAutocorrelation2D(periodic, res, 16);
        assertTrue(perMetrics.peakAutocorrelation() > 0.90,
                "Periodic terrain must trigger high autocorrelation, got " + perMetrics.peakAutocorrelation());
    }

    @Test
    void fastPngEncoderRoundTripsBitExactThroughImageIO() throws Exception {
        int w = 137;
        int h = 89;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = (x * 7 + y * 3) & 0xFF;
                int g = (x * 5 ^ y * 11) & 0xFF;
                int b = (x * 13 + y * 17) & 0xFF;
                px[y * w + x] = (r << 16) | (g << 8) | b;
            }
        }

        byte[] encoded = FastPngEncoder.encodeToBytes(img);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(encoded));
        assertNotNull(decoded);
        assertEquals(w, decoded.getWidth());
        assertEquals(h, decoded.getHeight());
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int expected = px[y * w + x] & 0xFFFFFF;
                int actual = decoded.getRGB(x, y) & 0xFFFFFF;
                assertEquals(expected, actual, "Mismatch at (" + x + "," + y + ")");
            }
        }
    }

    @Test
    void maxHeightPyramidHitsMountainAndRespectsSeaLevelFluid() {
        int cells = 128;
        int res = cells + 1;
        short[] heights = new short[res * res];
        byte[] biomes = new byte[res * res];
        // Ocean floor at Y=40 with a sharp central peak at Y=140
        for (int z = 0; z < res; z++) {
            for (int x = 0; x < res; x++) {
                double dx = x - 64;
                double dz = z - 64;
                double d = Math.sqrt(dx * dx + dz * dz);
                heights[z * res + x] = (short) (d < 10.0 ? Math.round(140.0 - d * 10.0) : 40);
            }
        }
        PlanetaryMacroScanner.MaxHeightPyramid pyr = new PlanetaryMacroScanner.MaxHeightPyramid(
                -1024, -1024, 16, res, 63, true, heights, biomes
        );
        // Ray looking down into ocean far from peak must hit seaLevel=63 (not culled by ocean floor Y=40!)
        PlanetaryMacroScanner.MacroHit seaHit = pyr.raycast(-600.0F, 120.0F, -600.0F, 0.2F, -0.96F, 0.2F, 0.0F, 2000.0F, 1.0F);
        assertNotNull(seaHit);
        assertTrue(seaHit.hitFluid(), "Ocean ray must hit fluid plane");
        assertEquals(63.0F, seaHit.hitY(), 1.5F);

        // Ray aimed at central peak must hit solid terrain above sea level
        float ox = 300.0F, oy = 180.0F, oz = 300.0F;
        float tx = 0.0F, ty = 120.0F, tz = 0.0F;
        float dx = tx - ox, dy = ty - oy, dz = tz - oz;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        PlanetaryMacroScanner.MacroHit peakHit = pyr.raycast(ox, oy, oz, dx / len, dy / len, dz / len, 0.0F, 2000.0F, 1.0F);
        assertNotNull(peakHit);
        assertFalse(peakHit.hitFluid());
        assertTrue(peakHit.hitY() > 80.0F);
    }

    @Test
    void poiScannerRespectsSpacingDefectExemptionAndNetherPillars() {
        int res = 129;
        short[] heights = new short[res * res];
        short[] ceil = new short[res * res];
        byte[] biomes = new byte[res * res];
        // Roofed dimension: make left corner a solid bedrock-to-ceiling pillar (ceil==floor==127)
        for (int z = 0; z < res; z++) {
            for (int x = 0; x < res; x++) {
                int idx = z * res + x;
                if (x < 20 && z < 20) {
                    heights[idx] = 127;
                    ceil[idx] = 127;
                } else {
                    heights[idx] = (short) (40 + ((x + z) % 30));
                    ceil[idx] = 115;
                }
                biomes[idx] = (byte) ((x > 64 ? 1 : 0) + (z > 64 ? 2 : 0));
            }
        }
        String[] pal = {"minecraft:nether_wastes", "minecraft:crimson_forest", "minecraft:warped_forest", "minecraft:basalt_deltas"};
        var grid = new ProgressiveLodSampler.SurfaceGrid(
                ResourceLocation.withDefaultNamespace("the_nether"), 101L, -1024, -1024, 16, res, 0, 127, 32,
                true, false, false, null, heights, ceil, biomes, pal, 5.0
        );
        var pyr = new PlanetaryMacroScanner.MaxHeightPyramid(-1024, -1024, 16, res, 32, false, heights, biomes);
        var stats = new PlanetaryMacroScanner.MacroStats(
                40, 70, 41, 43, 55, 67, 69, 55.0, 8.0, 1.0, 0.0, 0.9, 0.4, 1.0,
                Map.of(pal[0], 25.0, pal[1], 25.0, pal[2], 25.0, pal[3], 25.0),
                new PlanetaryMacroScanner.TilingMetrics(0.0, 0, 0)
        );
        var field = new PlanetaryMacroScanner.MacroField(grid, pyr, stats, new int[]{1, 2, 3, 4}, new int[]{1, 2, 3, 4}, 0xFF5500, 5.0);

        List<WorldgenOracle.DefectLocation> defects = List.of(
                new WorldgenOracle.DefectLocation("critical_border_step", 101L, 32, 60, 32, 24.0)
        );
        List<PoiScanner.Poi> pois = PoiScanner.selectPois(field, defects, 6, 101L);
        assertEquals(6, pois.size());
        // None of the auto POIs should pick a solid pillar (x < -1024 + 20*16 = -704 && z < -704)
        for (PoiScanner.Poi p : pois) {
            if (!p.kind().startsWith("defect_")) {
                assertFalse(p.x() < -704 && p.z() < -704, "Roofed POI must skip solid bedrock-to-ceiling pillars: " + p);
            }
        }
        // Defect POI must be included at exact defect coordinates
        assertTrue(pois.stream().anyMatch(p -> p.kind().startsWith("defect_") && p.x() == 32 && p.z() == 32));
    }
}
