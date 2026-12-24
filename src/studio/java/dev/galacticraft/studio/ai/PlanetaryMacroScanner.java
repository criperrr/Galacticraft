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

package dev.galacticraft.studio.ai;

import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import dev.galacticraft.studio.engine.ProgressiveLodSampler;
import dev.galacticraft.studio.render.FastPngEncoder;
import dev.galacticraft.studio.render.QaSheetRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * Tier 1 planetary macro scanner covering {@code 512x512} chunks ({@code 8,192 x 8,192} blocks =
 * {@code 262,144} chunks, or {@code 256x256} chunks for {@code minecraft:the_end} to span outer islands).
 *
 * <p>Provides:
 * <ul>
 *   <li>Parameterized hierarchical {@link MaxHeightPyramid} quadtree for O(log N) orbital &amp; horizon raycasting</li>
 *   <li>2D Radix-2 FFT autocorrelation tiling/repetition detector (with flat/void {@code r0 <= 1e-9} NaN guard)</li>
 *   <li>6-panel {@code planet_512x512_atlas.png} ({@code 2400x1660}) rendered directly via {@link DataBufferInt}
 *       and {@link FastPngEncoder}</li>
 * </ul>
 */
public final class PlanetaryMacroScanner {
    public static final int ATLAS_W = 2400;
    public static final int ATLAS_H = 1660;
    private static final int HEADER_H = 56;
    private static final int PAD = 15;
    private static final int PANEL_W = 780;
    private static final int PANEL_H = 780;

    private static final Color BG_DARK = new Color(14, 17, 24);
    private static final Color PANEL_BG = new Color(22, 26, 36);
    private static final Color BORDER_COL = new Color(56, 68, 90);
    private static final Color TEXT_PRIMARY = new Color(238, 243, 250);
    private static final Color TEXT_MUTED = new Color(158, 172, 196);

    // Distinct Okabe-Ito + golden-angle high-contrast biome colors for M2 planetary map
    private static final int[] DISTINCT_BIOME_PALETTE = {
            0x2E86AB, 0xE67E22, 0x27AE60, 0x9B59B6, 0xE74C3C, 0x1ABC9C, 0xF1C40F, 0xD35400,
            0x3498DB, 0x2ECC71, 0xE84393, 0x00B894, 0x6C5CE7, 0xFD79A8, 0x00CEC9, 0xFAB1A0,
            0x74B9FF, 0xA29BFE, 0x55EFC4, 0xFFEAA7, 0xFF7675, 0x81ECEC, 0xB2BEC3, 0x636E72
    };

    public record TilingMetrics(
            double peakAutocorrelation,
            int peakLagBlocksX,
            int peakLagBlocksZ
    ) {
    }

    public record MacroStats(
            int minObservedY,
            int maxObservedY,
            int p01Y,
            int p10Y,
            int p50Y,
            int p90Y,
            int p99Y,
            double meanY,
            double stdY,
            double landFraction,
            double waterFraction,
            double openFraction,
            double p95Slope,
            double maxSlope,
            Map<String, Double> biomeCoveragePct,
            TilingMetrics tiling
    ) {
    }

    public record MacroHit(
            boolean hit,
            boolean hitFluid,
            float hitX,
            float hitY,
            float hitZ,
            float normalX,
            float normalY,
            float normalZ,
            int biomeIdx,
            float t
    ) {
    }

    /**
     * Parameterized hierarchical {@code maxH} quadtree mipmap pyramid supporting any power-of-two
     * cell grid (e.g. {@code 512} cells = 6 levels down to 16, {@code 256} cells = 5 levels down to 16).
     */
    public static final class MaxHeightPyramid {
        private final int minBlockX;
        private final int minBlockZ;
        private final int stepBlocks;
        private final int gridRes;
        private final int cells;
        private final int seaLevel;
        private final boolean hasFluid;
        private final short[] heights;
        private final byte[] biomeIdx;
        private final short[][] levels; // level 0 = cells x cells, level k = (cells >> k) x (cells >> k)
        private final int[] levelSizes;

        public MaxHeightPyramid(
                int minBlockX,
                int minBlockZ,
                int stepBlocks,
                int gridRes,
                int seaLevel,
                boolean hasFluid,
                short[] heights,
                byte[] biomeIdx
        ) {
            this.minBlockX = minBlockX;
            this.minBlockZ = minBlockZ;
            this.stepBlocks = stepBlocks;
            this.gridRes = gridRes;
            this.cells = gridRes - 1;
            this.seaLevel = seaLevel;
            this.hasFluid = hasFluid;
            this.heights = heights;
            this.biomeIdx = biomeIdx;

            List<short[]> lvlList = new ArrayList<>(8);
            List<Integer> szList = new ArrayList<>(8);

            short[] l0 = new short[this.cells * this.cells];
            for (int gz = 0; gz < this.cells; gz++) {
                int r0 = gz * gridRes;
                int r1 = r0 + gridRes;
                int dst = gz * this.cells;
                for (int gx = 0; gx < this.cells; gx++) {
                    int m = Math.max(
                            Math.max(heights[r0 + gx], heights[r0 + gx + 1]),
                            Math.max(heights[r1 + gx], heights[r1 + gx + 1])
                    );
                    if (hasFluid && m < seaLevel) {
                        m = seaLevel;
                    }
                    l0[dst + gx] = (short) m;
                }
            }
            lvlList.add(l0);
            szList.add(this.cells);

            int curSz = this.cells;
            short[] cur = l0;
            while (curSz > 16 && (curSz & 1) == 0) {
                int nextSz = curSz >> 1;
                short[] next = new short[nextSz * nextSz];
                for (int z = 0; z < nextSz; z++) {
                    int r0 = (z << 1) * curSz;
                    int r1 = r0 + curSz;
                    int dst = z * nextSz;
                    for (int x = 0; x < nextSz; x++) {
                        int sx = x << 1;
                        int m = Math.max(
                                Math.max(cur[r0 + sx], cur[r0 + sx + 1]),
                                Math.max(cur[r1 + sx], cur[r1 + sx + 1])
                        );
                        next[dst + x] = (short) m;
                    }
                }
                lvlList.add(next);
                szList.add(nextSz);
                cur = next;
                curSz = nextSz;
            }

            this.levels = lvlList.toArray(short[][]::new);
            this.levelSizes = szList.stream().mapToInt(Integer::intValue).toArray();
        }

        public int levelCount() {
            return this.levels.length;
        }

        public int levelSize(int level) {
            return this.levelSizes[level];
        }

        public short levelMaxH(int level, int cx, int cz) {
            int sz = this.levelSizes[level];
            return this.levels[level][cz * sz + cx];
        }

        public int minBlockX() {
            return this.minBlockX;
        }

        public int minBlockZ() {
            return this.minBlockZ;
        }

        public int maxBlockX() {
            return this.minBlockX + this.cells * this.stepBlocks;
        }

        public int maxBlockZ() {
            return this.minBlockZ + this.cells * this.stepBlocks;
        }

        public float sampleHeightBilinear(float wx, float wz) {
            float fx = (wx - this.minBlockX) / this.stepBlocks;
            float fz = (wz - this.minBlockZ) / this.stepBlocks;
            if (fx < 0.0F) fx = 0.0F;
            if (fz < 0.0F) fz = 0.0F;
            if (fx > this.cells) fx = this.cells;
            if (fz > this.cells) fz = this.cells;
            int ix = Math.min(this.cells - 1, (int) Math.floor(fx));
            int iz = Math.min(this.cells - 1, (int) Math.floor(fz));
            float tx = fx - ix;
            float tz = fz - iz;
            int r0 = iz * this.gridRes + ix;
            int r1 = r0 + this.gridRes;
            float h00 = this.heights[r0];
            float h10 = this.heights[r0 + 1];
            float h01 = this.heights[r1];
            float h11 = this.heights[r1 + 1];
            float hx0 = h00 + (h10 - h00) * tx;
            float hx1 = h01 + (h11 - h01) * tx;
            return hx0 + (hx1 - hx0) * tz;
        }

        public int sampleBiomeIndex(float wx, float wz) {
            int ix = Math.round((wx - this.minBlockX) / this.stepBlocks);
            int iz = Math.round((wz - this.minBlockZ) / this.stepBlocks);
            ix = Math.max(0, Math.min(this.gridRes - 1, ix));
            iz = Math.max(0, Math.min(this.gridRes - 1, iz));
            return this.biomeIdx[iz * this.gridRes + ix] & 0xFF;
        }

        /**
         * Raycasts against the macro heightfield (including seaLevel fluid plane when {@code hasFluid})
         * using hierarchical {@code maxH} quadtree pruning and exact 4-substep + 4-bisection cell refinement.
         * Supports optional {@code yScale} for exaggerated orbital views (use {@code 1.0F} for 1:1 horizon).
         */
        public @Nullable MacroHit raycast(
                float ox, float oy, float oz,
                float dx, float dy, float dz,
                float tStart, float tMax,
                float yScale
        ) {
            float minX = this.minBlockX;
            float maxX = this.minBlockX + (float) this.cells * this.stepBlocks;
            float minZ = this.minBlockZ;
            float maxZ = this.minBlockZ + (float) this.cells * this.stepBlocks;

            // Clip ray to macro XZ AABB
            float t0 = tStart;
            float t1 = tMax;
            if (Math.abs(dx) < 1e-7F) {
                if (ox < minX || ox > maxX) return null;
            } else {
                float inv = 1.0F / dx;
                float a = (minX - ox) * inv;
                float b = (maxX - ox) * inv;
                if (a > b) {
                    float tmp = a;
                    a = b;
                    b = tmp;
                }
                t0 = Math.max(t0, a);
                t1 = Math.min(t1, b);
                if (t0 > t1) return null;
            }
            if (Math.abs(dz) < 1e-7F) {
                if (oz < minZ || oz > maxZ) return null;
            } else {
                float inv = 1.0F / dz;
                float a = (minZ - oz) * inv;
                float b = (maxZ - oz) * inv;
                if (a > b) {
                    float tmp = a;
                    a = b;
                    b = tmp;
                }
                t0 = Math.max(t0, a);
                t1 = Math.min(t1, b);
                if (t0 > t1) return null;
            }

            // Stack-based top-down hierarchical DDA starting from coarsest pyramid level
            int topLvl = this.levels.length - 1;
            return traverseLevel(topLvl, 0, 0, ox, oy, oz, dx, dy, dz, t0, t1, yScale);
        }

        private @Nullable MacroHit traverseLevel(
                int level,
                int baseX,
                int baseZ,
                float ox, float oy, float oz,
                float dx, float dy, float dz,
                float t0, float t1,
                float yScale
        ) {
            int lvlSz = this.levelSizes[level];
            float cellSpan = (float) (this.stepBlocks << level);
            int rangeX0;
            int rangeX1;
            int rangeZ0;
            int rangeZ1;
            if (level == this.levels.length - 1) {
                rangeX0 = 0;
                rangeX1 = lvlSz - 1;
                rangeZ0 = 0;
                rangeZ1 = lvlSz - 1;
            } else {
                rangeX0 = baseX;
                rangeX1 = Math.min(lvlSz - 1, baseX + 1);
                rangeZ0 = baseZ;
                rangeZ1 = Math.min(lvlSz - 1, baseZ + 1);
            }

            float sx = ox + dx * t0;
            float sz = oz + dz * t0;
            int cx = Math.max(rangeX0, Math.min(rangeX1, (int) Math.floor((sx - this.minBlockX) / cellSpan)));
            int cz = Math.max(rangeZ0, Math.min(rangeZ1, (int) Math.floor((sz - this.minBlockZ) / cellSpan)));

            int stepX = dx > 0.0F ? 1 : (dx < 0.0F ? -1 : 0);
            int stepZ = dz > 0.0F ? 1 : (dz < 0.0F ? -1 : 0);
            float tDeltaX = stepX != 0 ? Math.abs(cellSpan / dx) : Float.POSITIVE_INFINITY;
            float tDeltaZ = stepZ != 0 ? Math.abs(cellSpan / dz) : Float.POSITIVE_INFINITY;

            float nextBx = this.minBlockX + (stepX > 0 ? (cx + 1) : cx) * cellSpan;
            float nextBz = this.minBlockZ + (stepZ > 0 ? (cz + 1) : cz) * cellSpan;
            float tMaxX = stepX != 0 ? (nextBx - ox) / dx : Float.POSITIVE_INFINITY;
            float tMaxZ = stepZ != 0 ? (nextBz - oz) / dz : Float.POSITIVE_INFINITY;

            float curT = t0;
            short[] lvlArr = this.levels[level];
            int maxSteps = (rangeX1 - rangeX0 + 1) + (rangeZ1 - rangeZ0 + 1) + 4;

            for (int iter = 0; iter < maxSteps && curT <= t1; iter++) {
                float nextT = Math.min(t1, Math.min(tMaxX, tMaxZ));
                if (nextT >= curT) {
                    float nodeMaxH = lvlArr[cz * lvlSz + cx] * yScale;
                    float ry0 = oy + dy * curT;
                    float ry1 = oy + dy * nextT;
                    if (Math.min(ry0, ry1) <= nodeMaxH + 0.5F) {
                        if (level == 0) {
                            MacroHit hit = intersectLeafCell(ox, oy, oz, dx, dy, dz, curT, nextT, yScale);
                            if (hit != null) {
                                return hit;
                            }
                        } else {
                            MacroHit hit = traverseLevel(
                                    level - 1, cx << 1, cz << 1,
                                    ox, oy, oz, dx, dy, dz, curT, nextT, yScale
                            );
                            if (hit != null) {
                                return hit;
                            }
                        }
                    }
                }
                if (nextT >= t1) {
                    break;
                }
                if (tMaxX < tMaxZ) {
                    curT = tMaxX;
                    tMaxX += tDeltaX;
                    cx += stepX;
                    if (cx < rangeX0 || cx > rangeX1) break;
                } else {
                    curT = tMaxZ;
                    tMaxZ += tDeltaZ;
                    cz += stepZ;
                    if (cz < rangeZ0 || cz > rangeZ1) break;
                }
            }
            return null;
        }

        private @Nullable MacroHit intersectLeafCell(
                float ox, float oy, float oz,
                float dx, float dy, float dz,
                float tEnter, float tExit,
                float yScale
        ) {
            int subSteps = 4;
            float dt = (tExit - tEnter) / subSteps;
            float prevT = tEnter;
            float prevWx = ox + dx * prevT;
            float prevWz = oz + dz * prevT;
            float prevDiff = (oy + dy * prevT) - effectiveHeight(prevWx, prevWz) * yScale;
            if (prevDiff <= 0.0F) {
                return buildHit(ox, oy, oz, dx, dy, dz, prevT, yScale);
            }
            for (int s = 1; s <= subSteps; s++) {
                float t = (s == subSteps) ? tExit : (tEnter + dt * s);
                float wx = ox + dx * t;
                float wz = oz + dz * t;
                float diff = (oy + dy * t) - effectiveHeight(wx, wz) * yScale;
                if (diff <= 0.0F) {
                    float lo = prevT;
                    float hi = t;
                    for (int b = 0; b < 4; b++) {
                        float mid = 0.5F * (lo + hi);
                        float mx = ox + dx * mid;
                        float mz = oz + dz * mid;
                        float md = (oy + dy * mid) - effectiveHeight(mx, mz) * yScale;
                        if (md <= 0.0F) {
                            hi = mid;
                        } else {
                            lo = mid;
                        }
                    }
                    return buildHit(ox, oy, oz, dx, dy, dz, hi, yScale);
                }
                prevT = t;
            }
            return null;
        }

        private float effectiveHeight(float wx, float wz) {
            float h = sampleHeightBilinear(wx, wz);
            if (this.hasFluid && h < this.seaLevel) {
                return this.seaLevel;
            }
            return h;
        }

        private MacroHit buildHit(
                float ox, float oy, float oz,
                float dx, float dy, float dz,
                float t, float yScale
        ) {
            float hx = ox + dx * t;
            float hz = oz + dz * t;
            float rawH = sampleHeightBilinear(hx, hz);
            boolean hitFluid = this.hasFluid && rawH < this.seaLevel - 0.25F;
            float hy = (hitFluid ? this.seaLevel : rawH) * yScale;

            float nx;
            float ny;
            float nz;
            if (hitFluid) {
                nx = 0.0F;
                ny = 1.0F;
                nz = 0.0F;
            } else {
                float eps = Math.max(4.0F, this.stepBlocks * 0.5F);
                float dhx = (sampleHeightBilinear(hx + eps, hz) - sampleHeightBilinear(hx - eps, hz)) * yScale;
                float dhz = (sampleHeightBilinear(hx, hz + eps) - sampleHeightBilinear(hx, hz - eps)) * yScale;
                nx = -dhx;
                ny = 2.0F * eps;
                nz = -dhz;
                float invLen = (float) (1.0 / Math.sqrt(nx * nx + ny * ny + nz * nz));
                nx *= invLen;
                ny *= invLen;
                nz *= invLen;
            }
            int bIdx = sampleBiomeIndex(hx, hz);
            return new MacroHit(true, hitFluid, hx, hy, hz, nx, ny, nz, bIdx, t);
        }
    }

    public record MacroField(
            ProgressiveLodSampler.SurfaceGrid grid,
            MaxHeightPyramid pyramid,
            MacroStats stats,
            int[] biomeMapColors,
            int[] biomeSurfaceColors,
            int fluidRgb,
            double totalMs
    ) {
        public int gridRes() {
            return this.grid.gridRes();
        }

        public int stepBlocks() {
            return this.grid.stepBlocks();
        }

        public int minBlockX() {
            return this.grid.minBlockX();
        }

        public int minBlockZ() {
            return this.grid.minBlockZ();
        }

        public int spanBlocks() {
            return this.grid.spanBlocks();
        }
    }

    private final HeadlessWorldgenEngine engine;
    private final ProgressiveLodSampler lodSampler;

    public PlanetaryMacroScanner(HeadlessWorldgenEngine engine, ProgressiveLodSampler lodSampler) {
        this.engine = engine;
        this.lodSampler = lodSampler;
    }

    public MacroField scan(ResourceLocation dimId, long seed, int macroChunks, ExecutorService pool) {
        long t0 = System.nanoTime();
        // The End spans outer islands past r=1000: default 256x256 chunks ([-2048..+2048]), all other worlds 512x512 chunks!
        int effectiveChunks = macroChunks;
        if ("minecraft".equals(dimId.getNamespace()) && "the_end".equals(dimId.getPath()) && macroChunks >= 512) {
            effectiveChunks = 256;
        }
        // Normalize to nearest power-of-two cell count (128, 256, 512)
        int cells = 512;
        if (effectiveChunks <= 128) cells = 128;
        else if (effectiveChunks <= 256) cells = 256;
        int gridRes = cells + 1;
        int stepBlocks = 16;
        int halfSpan = (cells * stepBlocks) / 2;
        int minBlockX = -halfSpan;
        int minBlockZ = -halfSpan;

        ProgressiveLodSampler.SurfaceGrid grid = this.lodSampler.sampleSurfaceGrid(
                dimId, seed, minBlockX, minBlockZ, stepBlocks, gridRes, pool
        );
        MaxHeightPyramid pyramid = new MaxHeightPyramid(
                grid.minBlockX(), grid.minBlockZ(), grid.stepBlocks(), grid.gridRes(),
                grid.seaLevel(), grid.hasFluid(), grid.heights(), grid.biomeIdx()
        );
        MacroStats stats = computeStats(grid);

        String[] pal = grid.biomePalette();
        int[] biomeMapColors = new int[Math.max(1, pal.length)];
        int[] biomeSurfaceColors = new int[Math.max(1, pal.length)];
        String dimPath = dimId.getPath();
        for (int i = 0; i < pal.length; i++) {
            biomeMapColors[i] = distinctBiomeColor(pal[i], i);
            biomeSurfaceColors[i] = surfaceColorForMacro(dimPath, pal[i]);
        }
        int fluidRgb = grid.defaultFluid() != null ? QaSheetRenderer.colorForBlockState(grid.defaultFluid()) : 0x3F76E4;
        double totalMs = (System.nanoTime() - t0) / 1_000_000.0;
        return new MacroField(grid, pyramid, stats, biomeMapColors, biomeSurfaceColors, fluidRgb, totalMs);
    }

    private static MacroStats computeStats(ProgressiveLodSampler.SurfaceGrid grid) {
        int res = grid.gridRes();
        int n = res * res;
        short[] h = grid.heights();
        short[] ceil = grid.ceilingY();
        byte[] bIdx = grid.biomeIdx();
        int minY = grid.minY();
        int seaLevel = grid.seaLevel();
        boolean isVoid = grid.isVoidLike();
        boolean hasFluid = grid.hasFluid();
        boolean hasCeiling = grid.hasCeiling();

        long[] biomeCounts = new long[Math.max(1, grid.biomePalette().length)];
        int[] validHeights = new int[n];
        int validCount = 0;
        int minObs = Integer.MAX_VALUE;
        int maxObs = Integer.MIN_VALUE;
        double sumH = 0.0;
        double sumSq = 0.0;
        long landCols = 0L;
        long waterCols = 0L;
        long openCols = 0L;

        for (int i = 0; i < n; i++) {
            int bi = bIdx[i] & 0xFF;
            if (bi < biomeCounts.length) {
                biomeCounts[bi]++;
            }
            int y = h[i];
            boolean open = true;
            if (hasCeiling && ceil != null) {
                open = (ceil[i] - y) >= 8;
                if (open) openCols++;
            } else {
                openCols++;
            }

            if (isVoid) {
                if (y > minY) {
                    validHeights[validCount++] = y;
                    if (y < minObs) minObs = y;
                    if (y > maxObs) maxObs = y;
                    sumH += y;
                    sumSq += (double) y * y;
                    landCols++;
                }
            } else {
                if (!hasCeiling || open) {
                    validHeights[validCount++] = y;
                    if (y < minObs) minObs = y;
                    if (y > maxObs) maxObs = y;
                    sumH += y;
                    sumSq += (double) y * y;
                }
                if (hasFluid && y < seaLevel) {
                    waterCols++;
                } else {
                    landCols++;
                }
            }
        }

        if (validCount == 0) {
            minObs = minY;
            maxObs = minY + 1;
        }
        int[] sorted = Arrays.copyOf(validHeights, validCount);
        Arrays.sort(sorted);
        int p01 = quantile(sorted, 0.01, minObs);
        int p10 = quantile(sorted, 0.10, minObs);
        int p50 = quantile(sorted, 0.50, minObs);
        int p90 = quantile(sorted, 0.90, maxObs);
        int p99 = quantile(sorted, 0.99, maxObs);
        double meanY = validCount > 0 ? sumH / validCount : minY;
        double stdY = validCount > 0 ? Math.sqrt(Math.max(0.0, (sumSq / validCount) - meanY * meanY)) : 0.0;

        // Compute macro slopes (blocks vertical per block horizontal)
        float[] slopes = new float[(res - 2) * (res - 2)];
        int sCursor = 0;
        double maxSlope = 0.0;
        float inv2Step = 1.0F / (2.0F * grid.stepBlocks());
        for (int gz = 1; gz < res - 1; gz++) {
            int row = gz * res;
            for (int gx = 1; gx < res - 1; gx++) {
                float dx = (h[row + gx + 1] - h[row + gx - 1]) * inv2Step;
                float dz = (h[row + res + gx] - h[row - res + gx]) * inv2Step;
                float mag = (float) Math.sqrt(dx * dx + dz * dz);
                slopes[sCursor++] = mag;
                if (mag > maxSlope) {
                    maxSlope = mag;
                }
            }
        }
        Arrays.sort(slopes, 0, sCursor);
        double p95Slope = sCursor > 0 ? slopes[Math.min(sCursor - 1, (int) Math.floor(0.95 * sCursor))] : 0.0;

        Map<String, Double> biomePct = new LinkedHashMap<>();
        List<Integer> order = new ArrayList<>(grid.biomePalette().length);
        for (int i = 0; i < grid.biomePalette().length; i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingLong((Integer idx) -> biomeCounts[idx]).reversed());
        for (int idx : order) {
            double pct = Math.round(10000.0 * biomeCounts[idx] / Math.max(1, n)) / 100.0;
            biomePct.put(grid.biomePalette()[idx], pct);
        }

        TilingMetrics tiling = computeTilingAutocorrelation2D(h, res, grid.stepBlocks());
        return new MacroStats(
                minObs, maxObs, p01, p10, p50, p90, p99,
                round2(meanY), round2(stdY),
                round4((double) landCols / Math.max(1, n)),
                round4((double) waterCols / Math.max(1, n)),
                round4((double) openCols / Math.max(1, n)),
                round3(p95Slope), round3(maxSlope),
                biomePct, tiling
        );
    }

    /**
     * Computes 2D spatial autocorrelation using an in-place 256x256 Radix-2 FFT (~3 ms) to detect
     * repeating noise periods or periodic grid/tiling artifacts across the planet.
     * Guards {@code r0 <= 1e-9} on flat or empty void worlds so NaN is never produced.
     */
    public static TilingMetrics computeTilingAutocorrelation2D(short[] heights, int gridRes, int stepBlocks) {
        int n = gridRes >= 257 ? 256 : 128;
        int stride = Math.max(1, (gridRes - 1) / n);
        int cellStepBlocks = stepBlocks * stride;

        double[] re = new double[n * n];
        double[] im = new double[n * n];
        double sum = 0.0;
        for (int z = 0; z < n; z++) {
            int srcRow = Math.min(gridRes - 1, z * stride) * gridRes;
            int dstRow = z * n;
            for (int x = 0; x < n; x++) {
                double v = heights[srcRow + Math.min(gridRes - 1, x * stride)];
                re[dstRow + x] = v;
                sum += v;
            }
        }
        double mean = sum / (n * n);
        double r0 = 0.0;
        for (int i = 0; i < re.length; i++) {
            double d = re[i] - mean;
            re[i] = d;
            r0 += d * d;
        }
        if (r0 <= 1.0e-9) {
            return new TilingMetrics(0.0, 0, 0);
        }

        fft2D(re, im, n, false);
        for (int i = 0; i < re.length; i++) {
            re[i] = re[i] * re[i] + im[i] * im[i];
            im[i] = 0.0;
        }
        fft2D(re, im, n, true);

        // Find highest secondary autocorrelation peak outside the central correlation lobe (radius >= 8 cells)
        double invNorm = 1.0 / (r0 * n * n);
        int minLag = 8;
        int maxLag = n / 2;
        double bestPeak = 0.0;
        int bestLagX = 0;
        int bestLagZ = 0;

        for (int lz = -maxLag; lz <= maxLag; lz++) {
            int iz = Math.floorMod(lz, n);
            int rowOff = iz * n;
            for (int lx = -maxLag; lx <= maxLag; lx++) {
                if (lx * lx + lz * lz < minLag * minLag) {
                    continue;
                }
                int ix = Math.floorMod(lx, n);
                double corr = re[rowOff + ix] * invNorm;
                if (corr > bestPeak) {
                    bestPeak = corr;
                    bestLagX = lx * cellStepBlocks;
                    bestLagZ = lz * cellStepBlocks;
                }
            }
        }
        bestPeak = Math.max(0.0, Math.min(1.0, bestPeak));
        return new TilingMetrics(round4(bestPeak), bestLagX, bestLagZ);
    }

    private static void fft2D(double[] re, double[] im, int n, boolean inverse) {
        double[] rowRe = new double[n];
        double[] rowIm = new double[n];
        for (int z = 0; z < n; z++) {
            int off = z * n;
            System.arraycopy(re, off, rowRe, 0, n);
            System.arraycopy(im, off, rowIm, 0, n);
            fft1D(rowRe, rowIm, n, inverse);
            System.arraycopy(rowRe, 0, re, off, n);
            System.arraycopy(rowIm, 0, im, off, n);
        }
        double[] colRe = new double[n];
        double[] colIm = new double[n];
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                colRe[z] = re[z * n + x];
                colIm[z] = im[z * n + x];
            }
            fft1D(colRe, colIm, n, inverse);
            for (int z = 0; z < n; z++) {
                re[z * n + x] = colRe[z];
                im[z * n + x] = colIm[z];
            }
        }
    }

    private static void fft1D(double[] re, double[] im, int n, boolean inverse) {
        int j = 0;
        for (int i = 1; i < n; i++) {
            int bit = n >> 1;
            while ((j & bit) != 0) {
                j ^= bit;
                bit >>= 1;
            }
            j ^= bit;
            if (i < j) {
                double tr = re[i];
                re[i] = re[j];
                re[j] = tr;
                double ti = im[i];
                im[i] = im[j];
                im[j] = ti;
            }
        }
        double sign = inverse ? 2.0 * Math.PI : -2.0 * Math.PI;
        for (int len = 2; len <= n; len <<= 1) {
            double ang = sign / len;
            double wLenR = Math.cos(ang);
            double wLenI = Math.sin(ang);
            int half = len >> 1;
            for (int i = 0; i < n; i += len) {
                double wR = 1.0;
                double wI = 0.0;
                for (int k = 0; k < half; k++) {
                    int u = i + k;
                    int v = u + half;
                    double vr = re[v] * wR - im[v] * wI;
                    double vi = re[v] * wI + im[v] * wR;
                    re[v] = re[u] - vr;
                    im[v] = im[u] - vi;
                    re[u] += vr;
                    im[u] += vi;
                    double nextWR = wR * wLenR - wI * wLenI;
                    wI = wR * wLenI + wI * wLenR;
                    wR = nextWR;
                }
            }
        }
    }

    /**
     * Renders the 6-panel {@code planet_512x512_atlas.png} ({@code 2400x1660}) using direct
     * {@link DataBufferInt} pixel writes, parallel orbital raycasting via {@link MaxHeightPyramid},
     * and {@link FastPngEncoder}.
     */
    public static void renderMacroAtlas(
            MacroField field,
            List<PoiScanner.Poi> pois,
            Path outPng,
            ExecutorService pool
    ) throws IOException {
        BufferedImage sheet = new BufferedImage(ATLAS_W, ATLAS_H, BufferedImage.TYPE_INT_RGB);
        int[] sheetPx = ((DataBufferInt) sheet.getRaster().getDataBuffer()).getData();
        Arrays.fill(sheetPx, BG_DARK.getRGB() & 0xFFFFFF);

        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Header bar
        g.setColor(PANEL_BG);
        g.fillRect(0, 0, ATLAS_W, HEADER_H);
        g.setColor(BORDER_COL);
        g.drawLine(0, HEADER_H - 1, ATLAS_W, HEADER_H - 1);

        var grid = field.grid();
        var st = field.stats();
        int chunksSpan = (grid.gridRes() - 1);
        int spanBlocks = grid.spanBlocks();

        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.setColor(TEXT_PRIMARY);
        g.drawString("GC5 PLANETARY MACRO ATLAS  |  " + grid.dimId(), 18, 25);

        g.setFont(new Font("Monospaced", Font.PLAIN, 13));
        g.setColor(TEXT_MUTED);
        g.drawString(String.format(Locale.ROOT,
                "seed=%d  span=%dx%d ch (%dx%d b)  Y=[%d..%d] p50=%d p99=%d  land=%.1f%%  sea=%d  p95Slope=%.2f  tiling=%.3f  scan=%.0fms",
                grid.seed(), chunksSpan, chunksSpan, spanBlocks, spanBlocks,
                st.minObservedY(), st.maxObservedY(), st.p50Y(), st.p99Y(),
                st.landFraction() * 100.0, grid.seaLevel(), st.p95Slope(),
                st.tiling().peakAutocorrelation(), field.totalMs()), 18, 46);

        int[] pxCol = {PAD, PAD * 2 + PANEL_W, PAD * 3 + PANEL_W * 2};
        int[] pyRow = {HEADER_H + PAD, HEADER_H + PAD * 2 + PANEL_H};

        double reliefSpan = Math.max(24.0, st.p99Y() - st.p01Y());
        float orbitalYScale = (float) Math.max(2.0, Math.min(10.0, 400.0 / reliefSpan));

        // Render panels M1, M2, M3, M4, M5, M6
        drawPanelFrame(g, pxCol[0], pyRow[0], PANEL_W, PANEL_H, "M1. Topographic Relief + Hillshade + 1000b Grid + POI Pins");
        drawPanelFrame(g, pxCol[1], pyRow[0], PANEL_W, PANEL_H, "M2. 6D Surface Biomes + True Planetary Coverage (%)");
        drawPanelFrame(g, pxCol[2], pyRow[0], PANEL_W, PANEL_H, "M3. Macro Slope Extremes (|grad H|, p95=" + st.p95Slope() + " max=" + st.maxSlope() + ")");
        drawPanelFrame(g, pxCol[0], pyRow[1], PANEL_W, PANEL_H, String.format(Locale.ROOT, "M4. 3D Orbital NE Perspective (Y x %.1f, %d km)", orbitalYScale, spanBlocks / 1000));
        drawPanelFrame(g, pxCol[1], pyRow[1], PANEL_W, PANEL_H, String.format(Locale.ROOT, "M5. 3D Orbital SW Perspective (Y x %.1f, opposite)", orbitalYScale));
        drawPanelFrame(g, pxCol[2], pyRow[1], PANEL_W, PANEL_H, "M6. Dual Planetary Elevation Profiles (W->E at Z=0 & N->S at X=0)");

        int mapSize = 680;
        int m1Ox = pxCol[0] + (PANEL_W - mapSize) / 2;
        int m1Oy = pyRow[0] + 36;
        renderReliefPanel(sheetPx, ATLAS_W, m1Ox, m1Oy, mapSize, field);
        drawCoordinateGridAndPins(g, m1Ox, m1Oy, mapSize, field, pois);
        drawElevationScaleBar(g, m1Ox, m1Oy + mapSize + 14, mapSize, st.minObservedY(), st.maxObservedY());

        int m2MapSize = 570;
        int m2Ox = pxCol[1] + (PANEL_W - m2MapSize) / 2;
        int m2Oy = pyRow[0] + 36;
        renderBiomePanel(sheetPx, ATLAS_W, m2Ox, m2Oy, m2MapSize, field);
        g.setColor(BORDER_COL);
        g.drawRect(m2Ox, m2Oy, m2MapSize, m2MapSize);
        drawBiomeLegend(g, pxCol[1] + 16, m2Oy + m2MapSize + 20, PANEL_W - 32, field);

        int m3Ox = pxCol[2] + (PANEL_W - mapSize) / 2;
        int m3Oy = pyRow[0] + 36;
        renderSlopePanel(sheetPx, ATLAS_W, m3Ox, m3Oy, mapSize, field);
        g.setColor(BORDER_COL);
        g.drawRect(m3Ox, m3Oy, mapSize, mapSize);
        drawSlopeLegend(g, m3Ox, m3Oy + mapSize + 18, mapSize);

        int orbW = PANEL_W - 24;
        int orbH = PANEL_H - 52;
        renderOrbitalPanel(sheetPx, ATLAS_W, pxCol[0] + 12, pyRow[1] + 36, orbW, orbH, field, orbitalYScale, true, pool);
        g.setColor(BORDER_COL);
        g.drawRect(pxCol[0] + 12, pyRow[1] + 36, orbW, orbH);

        renderOrbitalPanel(sheetPx, ATLAS_W, pxCol[1] + 12, pyRow[1] + 36, orbW, orbH, field, orbitalYScale, false, pool);
        g.setColor(BORDER_COL);
        g.drawRect(pxCol[1] + 12, pyRow[1] + 36, orbW, orbH);

        drawProfilesPanel(g, pxCol[2] + 12, pyRow[1] + 36, orbW, orbH, field);

        g.dispose();
        FastPngEncoder.writeToFile(sheet, outPng);
    }

    private static void drawPanelFrame(Graphics2D g, int x, int y, int w, int h, String title) {
        g.setColor(PANEL_BG);
        g.fillRect(x, y, w, h);
        g.setColor(BORDER_COL);
        g.setStroke(new BasicStroke(1.5F));
        g.drawRect(x, y, w, h);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(TEXT_PRIMARY);
        g.drawString(title, x + 12, y + 23);
    }

    private static void renderReliefPanel(int[] dst, int stride, int ox, int oy, int size, MacroField field) {
        var grid = field.grid();
        int res = grid.gridRes();
        short[] h = grid.heights();
        int minH = field.stats().minObservedY();
        int maxH = Math.max(minH + 1, field.stats().maxObservedY());
        int seaLevel = grid.seaLevel();
        boolean hasFluid = grid.hasFluid();
        boolean isVoid = grid.isVoidLike();
        int minY = grid.minY();
        int fluidRgb = field.fluidRgb();

        for (int py = 0; py < size; py++) {
            int gz = Math.min(res - 1, (py * (res - 1)) / Math.max(1, size - 1));
            int gz0 = Math.max(0, gz - 1);
            int gz1 = Math.min(res - 1, gz + 1);
            int dstRow = (oy + py) * stride + ox;
            for (int px = 0; px < size; px++) {
                int gx = Math.min(res - 1, (px * (res - 1)) / Math.max(1, size - 1));
                int h0 = h[gz * res + gx];
                int rgb;
                if (isVoid && h0 <= minY) {
                    rgb = 0x090D16;
                } else if (hasFluid && h0 < seaLevel) {
                    float depthFrac = Math.min(1.0F, (seaLevel - h0) / 48.0F);
                    rgb = shadeRgb(fluidRgb, 1.02F - 0.55F * depthFrac);
                } else {
                    float t = (float) (h0 - minH) / (maxH - minH);
                    int gx0 = Math.max(0, gx - 1);
                    int gx1 = Math.min(res - 1, gx + 1);
                    float dx = (h[gz * res + gx1] - h[gz * res + gx0]) / (2.0F * grid.stepBlocks());
                    float dz = (h[gz1 * res + gx] - h[gz0 * res + gx]) / (2.0F * grid.stepBlocks());
                    float len = (float) Math.sqrt(dx * dx + dz * dz + 1.0F);
                    float shade = ((-dx * 0.65F) + (-dz * 0.65F) + 1.0F) / (len * 1.15F);
                    shade = Math.max(0.42F, Math.min(1.24F, shade));
                    rgb = shadeRgb(hypsometricRgb(t), shade);
                }
                dst[dstRow + px] = rgb;
            }
        }
    }

    private static void drawCoordinateGridAndPins(
            Graphics2D g, int ox, int oy, int size, MacroField field, List<PoiScanner.Poi> pois
    ) {
        int minX = field.minBlockX();
        int minZ = field.minBlockZ();
        int span = Math.max(1, field.spanBlocks());

        g.setColor(new Color(220, 232, 255, 42));
        g.setStroke(new BasicStroke(1.0F));
        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        int step = span >= 4096 ? 1000 : 500;
        int firstX = ((minX + step - 1) / step) * step;
        for (int wx = firstX; wx <= minX + span; wx += step) {
            int px = ox + (int) Math.round(((double) (wx - minX) / span) * size);
            g.drawLine(px, oy, px, oy + size);
            g.setColor(new Color(220, 235, 255, 165));
            g.drawString(String.valueOf(wx), px + 2, oy + 11);
            g.setColor(new Color(220, 232, 255, 42));
        }
        int firstZ = ((minZ + step - 1) / step) * step;
        for (int wz = firstZ; wz <= minZ + span; wz += step) {
            int py = oy + (int) Math.round(((double) (wz - minZ) / span) * size);
            g.drawLine(ox, py, ox + size, py);
            g.setColor(new Color(220, 235, 255, 165));
            g.drawString(String.valueOf(wz), ox + 3, py - 2);
            g.setColor(new Color(220, 232, 255, 42));
        }

        // Draw numbered POI pins 1..N
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        for (int i = 0; i < pois.size(); i++) {
            PoiScanner.Poi p = pois.get(i);
            int px = ox + (int) Math.round(((double) (p.x() - minX) / span) * size);
            int py = oy + (int) Math.round(((double) (p.z() - minZ) / span) * size);
            px = Math.max(ox + 10, Math.min(ox + size - 10, px));
            py = Math.max(oy + 10, Math.min(oy + size - 10, py));
            g.setColor(new Color(12, 16, 24, 220));
            g.fillOval(px - 10, py - 10, 20, 20);
            g.setColor(p.kind().contains("defect") ? new Color(255, 72, 72) : new Color(56, 212, 255));
            g.setStroke(new BasicStroke(2.0F));
            g.drawOval(px - 10, py - 10, 20, 20);
            g.setColor(Color.WHITE);
            g.drawString(String.valueOf(i + 1), px - 4, py + 4);
        }

        g.setColor(BORDER_COL);
        g.setStroke(new BasicStroke(1.5F));
        g.drawRect(ox, oy, size, size);
    }

    private static void drawElevationScaleBar(Graphics2D g, int ox, int y, int width, int minH, int maxH) {
        for (int i = 0; i < width; i++) {
            float t = (float) i / Math.max(1, width - 1);
            g.setColor(new Color(hypsometricRgb(t)));
            g.drawLine(ox + i, y, ox + i, y + 12);
        }
        g.setFont(new Font("Monospaced", Font.PLAIN, 11));
        g.setColor(TEXT_MUTED);
        g.drawString("Y=" + minH, ox, y + 26);
        g.drawString("Y=" + ((minH + maxH) / 2), ox + width / 2 - 20, y + 26);
        g.drawString("Y=" + maxH, ox + width - 48, y + 26);
    }

    private static void renderBiomePanel(int[] dst, int stride, int ox, int oy, int size, MacroField field) {
        var grid = field.grid();
        int res = grid.gridRes();
        byte[] bIdx = grid.biomeIdx();
        int[] cols = field.biomeMapColors();
        for (int py = 0; py < size; py++) {
            int gz = Math.min(res - 1, (py * (res - 1)) / Math.max(1, size - 1));
            int row = gz * res;
            int dstRow = (oy + py) * stride + ox;
            for (int px = 0; px < size; px++) {
                int gx = Math.min(res - 1, (px * (res - 1)) / Math.max(1, size - 1));
                int bi = bIdx[row + gx] & 0xFF;
                dst[dstRow + px] = bi < cols.length ? cols[bi] : 0x666666;
            }
        }
    }

    private static void drawBiomeLegend(Graphics2D g, int x, int y, int width, MacroField field) {
        String[] pal = field.grid().biomePalette();
        Map<String, Integer> colorById = new LinkedHashMap<>();
        for (int i = 0; i < pal.length; i++) {
            colorById.put(pal[i], field.biomeMapColors()[i]);
        }
        int cols = 2;
        int colW = width / cols;
        g.setFont(new Font("Monospaced", Font.PLAIN, 11));
        int idx = 0;
        for (Map.Entry<String, Double> e : field.stats().biomeCoveragePct().entrySet()) {
            if (idx >= 16) break;
            int col = idx % cols;
            int row = idx / cols;
            int lx = x + col * colW;
            int ly = y + row * 17;
            g.setColor(new Color(colorById.getOrDefault(e.getKey(), 0x888888)));
            g.fillRect(lx, ly - 10, 11, 11);
            g.setColor(TEXT_PRIMARY);
            String name = e.getKey().contains(":") ? e.getKey().substring(e.getKey().indexOf(':') + 1) : e.getKey();
            if (name.length() > 26) name = name.substring(0, 26);
            g.drawString(String.format(Locale.ROOT, "%-26s %5.1f%%", name, e.getValue()), lx + 16, ly);
            idx++;
        }
    }

    private static void renderSlopePanel(int[] dst, int stride, int ox, int oy, int size, MacroField field) {
        var grid = field.grid();
        int res = grid.gridRes();
        short[] h = grid.heights();
        float inv2Step = 1.0F / (2.0F * grid.stepBlocks());
        for (int py = 0; py < size; py++) {
            int gz = Math.min(res - 1, (py * (res - 1)) / Math.max(1, size - 1));
            int gz0 = Math.max(0, gz - 1);
            int gz1 = Math.min(res - 1, gz + 1);
            int dstRow = (oy + py) * stride + ox;
            for (int px = 0; px < size; px++) {
                int gx = Math.min(res - 1, (px * (res - 1)) / Math.max(1, size - 1));
                int gx0 = Math.max(0, gx - 1);
                int gx1 = Math.min(res - 1, gx + 1);
                float dx = (h[gz * res + gx1] - h[gz * res + gx0]) * inv2Step;
                float dz = (h[gz1 * res + gx] - h[gz0 * res + gx]) * inv2Step;
                float mag = (float) Math.sqrt(dx * dx + dz * dz);
                dst[dstRow + px] = slopeColor(mag);
            }
        }
    }

    private static void drawSlopeLegend(Graphics2D g, int ox, int y, int width) {
        String[] labels = {"<=0.10 Flat", "0.25 Rolling", "0.50 Steep", "0.90 Cliff", ">0.90 Scarp"};
        int[] cols = {0x1E56A0, 0x26A86E, 0xE6C229, 0xF17105, 0xE62229};
        int seg = width / labels.length;
        g.setFont(new Font("Monospaced", Font.PLAIN, 11));
        for (int i = 0; i < labels.length; i++) {
            int lx = ox + i * seg;
            g.setColor(new Color(cols[i]));
            g.fillRect(lx, y - 9, 12, 12);
            g.setColor(TEXT_MUTED);
            g.drawString(labels[i], lx + 16, y + 1);
        }
    }

    private static void renderOrbitalPanel(
            int[] dst, int stride, int ox, int oy, int w, int h,
            MacroField field, float yScale, boolean northeast, ExecutorService pool
    ) {
        float halfSpan = field.spanBlocks() * 0.5F;
        float midY = field.stats().p50Y() * yScale;
        float camDist = halfSpan * 1.18F;
        float camX = northeast ? camDist : -camDist;
        float camZ = northeast ? -camDist : camDist;
        float camY = midY + halfSpan * 0.62F;

        float tx = 0.0F;
        float ty = midY;
        float tz = 0.0F;

        float fx = tx - camX;
        float fy = ty - camY;
        float fz = tz - camZ;
        float fLen = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= fLen;
        fy /= fLen;
        fz /= fLen;

        // right = normalize(forward x (0,1,0))
        float rx = -fz;
        float ry = 0.0F;
        float rz = fx;
        float rLen = (float) Math.sqrt(rx * rx + rz * rz);
        rx /= rLen;
        rz /= rLen;

        // up = right x forward
        float ux = ry * fz - rz * fy;
        float uy = rz * fx - rx * fz;
        float uz = rx * fy - ry * fx;

        float tanHalfFov = (float) Math.tan(Math.toRadians(44.0 * 0.5));
        float aspect = (float) w / Math.max(1, h);
        float maxT = halfSpan * 4.5F;
        float sunX = 0.58F;
        float sunY = 0.72F;
        float sunZ = 0.38F;
        float sLen = (float) Math.sqrt(sunX * sunX + sunY * sunY + sunZ * sunZ);
        sunX /= sLen;
        sunY /= sLen;
        sunZ /= sLen;

        final float fCamX = camX, fCamY = camY, fCamZ = camZ;
        final float fFx = fx, fFy = fy, fFz = fz;
        final float fRx = rx, fRz = rz;
        final float fUx = ux, fUy = uy, fUz = uz;
        final float fSunX = sunX, fSunY = sunY, fSunZ = sunZ;
        int minH = field.stats().minObservedY();
        int maxH = Math.max(minH + 1, field.stats().maxObservedY());
        int[] surfCols = field.biomeSurfaceColors();
        int fluidRgb = field.fluidRgb();
        int minY = field.grid().minY();
        boolean isVoid = field.grid().isVoidLike();

        int tileRows = 32;
        List<Callable<Void>> tasks = new ArrayList<>((h + tileRows - 1) / tileRows);
        for (int y0 = 0; y0 < h; y0 += tileRows) {
            final int ys = y0;
            final int ye = Math.min(h, y0 + tileRows);
            tasks.add(() -> {
                for (int py = ys; py < ye; py++) {
                    float ndcY = (1.0F - 2.0F * ((py + 0.5F) / h)) * tanHalfFov;
                    int dstRow = (oy + py) * stride + ox;
                    for (int px = 0; px < w; px++) {
                        float ndcX = (2.0F * ((px + 0.5F) / w) - 1.0F) * tanHalfFov * aspect;
                        float dx = fFx + fRx * ndcX + fUx * ndcY;
                        float dy = fFy + fUy * ndcY;
                        float dz = fFz + fRz * ndcX + fUz * ndcY;
                        float dLen = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                        dx /= dLen;
                        dy /= dLen;
                        dz /= dLen;

                        MacroHit hit = field.pyramid().raycast(fCamX, fCamY, fCamZ, dx, dy, dz, 1.0F, maxT, yScale);
                        int rgb;
                        if (hit == null || (isVoid && hit.hitY() / yScale <= minY + 0.5F)) {
                            float skyT = Math.max(0.0F, Math.min(1.0F, 0.5F + dy * 1.4F));
                            rgb = blendRgb(0x141C2B, 0x06080E, skyT);
                        } else {
                            int baseCol;
                            if (hit.hitFluid()) {
                                baseCol = fluidRgb;
                            } else {
                                int bi = hit.biomeIdx();
                                int bSurf = bi < surfCols.length ? surfCols[bi] : 0x888888;
                                float elevT = Math.max(0.0F, Math.min(1.0F, ((hit.hitY() / yScale) - minH) / (maxH - minH)));
                                baseCol = shadeRgb(bSurf, 0.78F + 0.34F * elevT);
                            }
                            float ndl = Math.max(0.0F, hit.normalX() * fSunX + hit.normalY() * fSunY + hit.normalZ() * fSunZ);
                            float light = 0.42F + 0.72F * ndl;
                            rgb = shadeRgb(baseCol, light);
                            float fog = Math.max(0.0F, Math.min(0.62F, (hit.t() - halfSpan * 1.2F) / (halfSpan * 2.6F)));
                            rgb = blendRgb(rgb, 0x101724, fog);
                        }
                        dst[dstRow + px] = rgb;
                    }
                }
                return null;
            });
        }
        try {
            List<Future<Void>> futs = pool.invokeAll(tasks);
            for (Future<Void> f : futs) {
                f.get();
            }
        } catch (Exception ex) {
            throw new RuntimeException("Orbital macro render failed: " + ex.getMessage(), ex);
        }
    }

    private static void drawProfilesPanel(Graphics2D g, int x, int y, int w, int h, MacroField field) {
        var grid = field.grid();
        int res = grid.gridRes();
        short[] heights = grid.heights();
        int mid = res / 2;

        int plotX = x + 48;
        int plotW = w - 64;
        int plotH = (h - 92) / 2;
        int p1Y = y + 20;
        int p2Y = y + 60 + plotH;

        int minY = Math.min(grid.seaLevel() - 8, field.stats().minObservedY() - 4);
        int maxY = Math.max(grid.seaLevel() + 16, field.stats().maxObservedY() + 8);
        if (maxY <= minY) maxY = minY + 16;

        drawSingleProfile(g, plotX, p1Y, plotW, plotH, "West -> East (Z = 0)", new Color(56, 200, 248),
                i -> heights[mid * res + i], res, minY, maxY, grid.seaLevel(), field.stats().p50Y(), grid.hasFluid());
        drawSingleProfile(g, plotX, p2Y, plotW, plotH, "North -> South (X = 0)", new Color(245, 178, 66),
                i -> heights[i * res + mid], res, minY, maxY, grid.seaLevel(), field.stats().p50Y(), grid.hasFluid());
    }

    private static void drawSingleProfile(
            Graphics2D g, int px, int py, int pw, int ph, String label, Color lineCol,
            java.util.function.IntUnaryOperator sampler, int res, int minY, int maxY,
            int seaLevel, int p50Y, boolean hasFluid
    ) {
        g.setColor(new Color(14, 18, 26));
        g.fillRect(px, py, pw, ph);
        g.setColor(BORDER_COL);
        g.drawRect(px, py, pw, ph);

        g.setFont(new Font("Monospaced", Font.BOLD, 12));
        g.setColor(lineCol);
        g.drawString(label, px + 8, py + 15);

        // Reference dashed lines: Y=0, seaLevel, p50
        StrokeRef dashed = new StrokeRef(new BasicStroke(1.0F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0F, new float[]{4.0F, 4.0F}, 0.0F));
        g.setStroke(dashed.stroke);
        drawHorizRef(g, px, py, pw, ph, 0, minY, maxY, new Color(130, 145, 170, 120), "Y=0");
        if (hasFluid) {
            drawHorizRef(g, px, py, pw, ph, seaLevel, minY, maxY, new Color(64, 156, 255, 170), "sea=" + seaLevel);
        }
        drawHorizRef(g, px, py, pw, ph, p50Y, minY, maxY, new Color(110, 224, 150, 150), "p50=" + p50Y);

        g.setStroke(new BasicStroke(1.8F));
        g.setColor(lineCol);
        int prevX = px;
        int prevY = mapY(sampler.applyAsInt(0), py, ph, minY, maxY);
        for (int i = 1; i < res; i++) {
            int sx = px + (int) Math.round(((double) i / (res - 1)) * pw);
            int sy = mapY(sampler.applyAsInt(i), py, ph, minY, maxY);
            g.drawLine(prevX, prevY, sx, sy);
            prevX = sx;
            prevY = sy;
        }

        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g.setColor(TEXT_MUTED);
        g.drawString(String.valueOf(maxY), px - 36, py + 10);
        g.drawString(String.valueOf(minY), px - 36, py + ph);
    }

    private record StrokeRef(BasicStroke stroke) {
    }

    private static void drawHorizRef(
            Graphics2D g, int px, int py, int pw, int ph, int val, int minY, int maxY, Color col, String tag
    ) {
        if (val < minY || val > maxY) return;
        int sy = mapY(val, py, ph, minY, maxY);
        g.setColor(col);
        g.drawLine(px, sy, px + pw, sy);
        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g.drawString(tag, px + pw - 58, Math.max(py + 12, sy - 2));
    }

    private static int mapY(int val, int py, int ph, int minY, int maxY) {
        float frac = (float) (val - minY) / Math.max(1, maxY - minY);
        frac = Math.max(0.0F, Math.min(1.0F, frac));
        return py + ph - Math.round(frac * ph);
    }

    private static int distinctBiomeColor(String biomeId, int idx) {
        if (idx < DISTINCT_BIOME_PALETTE.length) {
            return DISTINCT_BIOME_PALETTE[idx];
        }
        return QaSheetRenderer.colorForBiomeId(biomeId);
    }

    private static int surfaceColorForMacro(String dimPath, String biomeId) {
        String b = biomeId.toLowerCase(Locale.ROOT);
        String d = dimPath.toLowerCase(Locale.ROOT);
        if (b.contains("snow") || b.contains("ice") || b.contains("polar") || b.contains("frost")
                || b.contains("frozen_peaks") || b.contains("jagged_peaks") || b.contains("grove")) return 0xDAEAF8;
        if (b.contains("frozen_ocean")) return 0x8CB8DB;
        if (b.contains("warm_ocean")) return 0x35A8BA;
        if (b.contains("lukewarm_ocean")) return 0x2F88A6;
        if (b.contains("ocean") || b.contains("river")) return 0x2B5F9E;
        if (b.contains("stony_shore") || b.contains("stony_peaks")) return 0x84878C;
        if (b.contains("desert") || b.contains("beach")) return 0xDFCE90;
        if (b.contains("eroded_badlands") || b.contains("badlands")) return 0xBC673B;
        if (b.contains("savanna")) return 0x949144;
        if (b.contains("mangrove") || b.contains("swamp")) return 0x54693B;
        if (b.contains("cherry_grove")) return 0xC482AD;
        if (b.contains("dark_forest")) return 0x3B6631;
        if (b.contains("birch")) return 0x6DA34D;
        if (b.contains("jungle") || b.contains("bamboo")) return 0x3A9C2D;
        if (b.contains("taiga") || b.contains("spruce") || b.contains("pine")) return 0x4A7252;
        if (b.contains("windswept")) return 0x6B8461;
        if (b.contains("forest") || b.contains("plains") || b.contains("meadow")) return 0x629E44;
        if (b.contains("mushroom")) return 0x786876;
        if (b.contains("dripstone") || b.contains("lush_caves") || b.contains("deep_dark")) return 0x74787F;
        if (b.contains("mars_canyon")) return 0xA84426;
        if (b.contains("mars_tharsis")) return 0x633E38;
        if (b.contains("mars_dune")) return 0x6D5248;
        if (b.contains("mars_highlands")) return 0xD47B4E;
        if (b.contains("mars")) return 0xBF5C36;
        if (b.contains("moon") || b.contains("lunar")) return b.contains("mare") ? 0x4D5361 : 0xA8B0BC;
        if (b.contains("venus")) return 0xD2A445;
        if (b.contains("mercury")) return 0x7E7775;
        if (b.contains("io")) return 0xDEC94A;
        if (b.contains("europa") || b.contains("enceladus")) return 0xD2E6F5;
        if (b.contains("jupiter")) return 0xCC986B;
        if (b.contains("saturn") || b.contains("titan")) return 0xD6B672;
        if (b.contains("uranus") || b.contains("miranda")) return 0x75CFD9;
        if (b.contains("neptune") || b.contains("triton")) return 0x4977D8;
        if (b.contains("crimson")) return 0x8A2F2F;
        if (b.contains("warped")) return 0x2B8075;
        if (b.contains("soul")) return 0x554237;
        if (b.contains("basalt")) return 0x494B54;
        if (b.contains("nether")) return 0x7A322E;
        if (d.contains("overworld")) return 0x629E44;
        if (d.contains("the_end")) return 0xDBD59D;
        if (d.contains("asteroid")) return 0x7A7E89;
        return QaSheetRenderer.colorForBiomeId(biomeId);
    }

    private static int hypsometricRgb(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int[][] stops = {
                {24, 42, 86},
                {48, 108, 136},
                {88, 158, 118},
                {184, 178, 104},
                {174, 116, 74},
                {234, 240, 248}
        };
        float scaled = t * (stops.length - 1);
        int idx = Math.min(stops.length - 2, (int) Math.floor(scaled));
        float f = scaled - idx;
        int r = Math.round(stops[idx][0] + (stops[idx + 1][0] - stops[idx][0]) * f);
        int g = Math.round(stops[idx][1] + (stops[idx + 1][1] - stops[idx][1]) * f);
        int b = Math.round(stops[idx][2] + (stops[idx + 1][2] - stops[idx][2]) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static int slopeColor(float slope) {
        if (slope <= 0.10F) return 0x1E56A0;
        if (slope <= 0.25F) return 0x26A86E;
        if (slope <= 0.50F) return 0xE6C229;
        if (slope <= 0.90F) return 0xF17105;
        return 0xE62229;
    }

    private static int shadeRgb(int rgb, float factor) {
        int r = Math.max(0, Math.min(255, Math.round(((rgb >>> 16) & 0xFF) * factor)));
        int g = Math.max(0, Math.min(255, Math.round(((rgb >>> 8) & 0xFF) * factor)));
        int b = Math.max(0, Math.min(255, Math.round((rgb & 0xFF) * factor)));
        return (r << 16) | (g << 8) | b;
    }

    private static int blendRgb(int c1, int c2, float alpha) {
        float inv = 1.0F - alpha;
        int r = Math.round(((c1 >>> 16) & 0xFF) * inv + ((c2 >>> 16) & 0xFF) * alpha);
        int g = Math.round(((c1 >>> 8) & 0xFF) * inv + ((c2 >>> 8) & 0xFF) * alpha);
        int b = Math.round((c1 & 0xFF) * inv + (c2 & 0xFF) * alpha);
        return (r << 16) | (g << 8) | b;
    }

    private static int quantile(int[] sorted, double q, int fallback) {
        if (sorted.length == 0) return fallback;
        int idx = Math.max(0, Math.min(sorted.length - 1, (int) Math.floor(q * (sorted.length - 1))));
        return sorted[idx];
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}
