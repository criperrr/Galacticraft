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

package dev.galacticraft.studio.render;

import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import dev.galacticraft.studio.oracle.WorldgenOracle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Pure-Java headless renderer that generates standardized 2x2 {@code qa_sheet.png} inspection boards
 * (1600x1600 px) in under 2 seconds per seed without a browser or OpenGL:
 * (1) 2D topographic map with hillshade, (2) 6D surface biome map + legend,
 * (3) vertical X-Y cross-section, and (4) 3D isometric relief view.
 */
public final class QaSheetRenderer {
    private static final int SHEET_W = 1600;
    private static final int SHEET_H = 1600;
    private static final int HEADER_H = 64;
    private static final int PAD = 16;
    private static final int PANEL_W = (SHEET_W - PAD * 3) / 2;
    private static final int PANEL_H = (SHEET_H - HEADER_H - PAD * 3) / 2;

    private static final Color BG_DARK = new Color(18, 21, 28);
    private static final Color PANEL_BG = new Color(26, 30, 40);
    private static final Color BORDER_COL = new Color(56, 66, 86);
    private static final Color TEXT_PRIMARY = new Color(235, 240, 248);
    private static final Color TEXT_MUTED = new Color(156, 168, 190);

    private QaSheetRenderer() {
    }

    public static void render(
            WorldgenOracle.SeedGridResult grid,
            String dimensionId,
            String stageName,
            double avgMs,
            double p95Ms,
            boolean hardGatePass,
            Path outPng
    ) throws IOException {
        int gridSize = grid.gridSize();
        int span = gridSize * 16;
        int minBlockX = grid.minChunkX() * 16;
        int minBlockZ = grid.minChunkZ() * 16;

        Map<Long, ProtoChunk> chunkMap = new HashMap<>(grid.chunks().size() * 2);
        int minY = -64;
        int height = 384;
        for (HeadlessWorldgenEngine.GeneratedChunk gc : grid.chunks()) {
            chunkMap.put(ChunkPos.asLong(gc.chunkX(), gc.chunkZ()), gc.chunk());
            minY = gc.dimensionType().minY();
            height = gc.dimensionType().height();
        }
        int maxY = minY + height - 1;

        int[][] heights = new int[span][span];
        String[][] surfBiomes = new String[span][span];
        int[][] topBlockColors = new int[span][span];
        Map<String, Long> biomeCounts = new HashMap<>();
        int minH = Integer.MAX_VALUE;
        int maxH = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        for (int lx = 0; lx < span; lx++) {
            int wx = minBlockX + lx;
            for (int lz = 0; lz < span; lz++) {
                int wz = minBlockZ + lz;
                ProtoChunk chunk = chunkMap.get(ChunkPos.asLong(wx >> 4, wz >> 4));
                int sy = sampleSurfaceY(chunk, wx & 15, wz & 15, minY, maxY);
                heights[lx][lz] = sy;
                if (sy > minY) {
                    minH = Math.min(minH, sy);
                    maxH = Math.max(maxH, sy);
                }
                int qy = QuartPos.fromBlock(Math.max(minY, Math.min(maxY, sy)));
                String bId = WorldgenOracle.biomeIdOf(chunk.getNoiseBiome(QuartPos.fromBlock(wx), qy, QuartPos.fromBlock(wz)));
                surfBiomes[lx][lz] = bId;
                biomeCounts.merge(bId, 1L, Long::sum);

                mpos.set(wx, Math.max(minY, Math.min(maxY, sy)), wz);
                topBlockColors[lx][lz] = colorForBlockState(chunk.getBlockState(mpos));
            }
        }
        if (minH == Integer.MAX_VALUE) {
            minH = minY;
            maxH = minY + 64;
        }
        if (maxH <= minH) {
            maxH = minH + 1;
        }

        BufferedImage sheet = new BufferedImage(SHEET_W, SHEET_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(BG_DARK);
        g.fillRect(0, 0, SHEET_W, SHEET_H);

        // Header bar
        g.setColor(PANEL_BG);
        g.fillRect(0, 0, SHEET_W, HEADER_H);
        g.setColor(BORDER_COL);
        g.drawLine(0, HEADER_H - 1, SHEET_W, HEADER_H - 1);

        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(TEXT_PRIMARY);
        g.drawString("GC5 WORLDGEN STUDIO QA SHEET  |  " + dimensionId, 20, 30);

        g.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g.setColor(TEXT_MUTED);
        String meta = String.format(Locale.ROOT,
                "seed=%d   grid=%dx%d chunks (%dx%d blocks)   stage=%s   Y=[%d..%d]   avg=%.2f ms/ch   p95=%.2f ms/ch",
                grid.seed(), gridSize, gridSize, span, span, stageName, minH, maxH, avgMs, p95Ms);
        g.drawString(meta, 20, 52);

        // Pass/Fail badge
        g.setColor(hardGatePass ? new Color(34, 150, 88) : new Color(196, 56, 56));
        g.fillRoundRect(SHEET_W - 150, 14, 130, 34, 8, 8);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(Color.WHITE);
        g.drawString(hardGatePass ? "PASS" : "FAIL", SHEET_W - 108, 37);

        int p1x = PAD;
        int p1y = HEADER_H + PAD;
        int p2x = PAD * 2 + PANEL_W;
        int p2y = HEADER_H + PAD;
        int p3x = PAD;
        int p3y = HEADER_H + PAD * 2 + PANEL_H;
        int p4x = PAD * 2 + PANEL_W;
        int p4y = HEADER_H + PAD * 2 + PANEL_H;

        drawTopographicPanel(g, p1x, p1y, PANEL_W, PANEL_H, heights, span, minH, maxH);
        drawBiomePanel(g, p2x, p2y, PANEL_W, PANEL_H, surfBiomes, biomeCounts, span);
        drawCrossSectionPanel(g, p3x, p3y, PANEL_W, PANEL_H, chunkMap, minBlockX, minBlockZ + span / 2, span, minY, maxY, minH, maxH);
        drawIsometricPanel(g, p4x, p4y, PANEL_W, PANEL_H, heights, topBlockColors, span, minH, maxH);

        g.dispose();

        Path parent = outPng.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        ImageIO.write(sheet, "png", outPng.toFile());
    }

    private static void drawPanelFrame(Graphics2D g, int x, int y, int w, int h, String title) {
        g.setColor(PANEL_BG);
        g.fillRect(x, y, w, h);
        g.setColor(BORDER_COL);
        g.setStroke(new BasicStroke(1.5F));
        g.drawRect(x, y, w, h);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.setColor(TEXT_PRIMARY);
        g.drawString(title, x + 12, y + 24);
    }

    private static void drawTopographicPanel(
            Graphics2D g, int x, int y, int w, int h,
            int[][] heights, int span, int minH, int maxH
    ) {
        drawPanelFrame(g, x, y, w, h, "1. Topographic Relief + Hillshade (2D)");
        int mapSize = Math.min(w - 24, h - 86);
        int ox = x + (w - mapSize) / 2;
        int oy = y + 36;

        BufferedImage img = new BufferedImage(span, span, BufferedImage.TYPE_INT_RGB);
        for (int lx = 0; lx < span; lx++) {
            for (int lz = 0; lz < span; lz++) {
                int h0 = heights[lx][lz];
                float t = (float) (h0 - minH) / Math.max(1, maxH - minH);
                int hx1 = heights[Math.min(span - 1, lx + 1)][lz];
                int hx0 = heights[Math.max(0, lx - 1)][lz];
                int hz1 = heights[lx][Math.min(span - 1, lz + 1)];
                int hz0 = heights[lx][Math.max(0, lz - 1)];
                float dx = (hx1 - hx0) * 0.5F;
                float dz = (hz1 - hz0) * 0.5F;
                // NW directional hillshade
                float len = (float) Math.sqrt(dx * dx + dz * dz + 4.0F);
                float shade = ((-dx * 0.65F) + (-dz * 0.65F) + 2.0F) / (len * 1.15F);
                shade = Math.max(0.42F, Math.min(1.22F, shade));
                int rgb = applyShade(hypsometricColor(t), shade);
                img.setRGB(lx, lz, rgb);
            }
        }
        g.drawImage(img, ox, oy, mapSize, mapSize, null);
        g.setColor(BORDER_COL);
        g.drawRect(ox, oy, mapSize, mapSize);

        // Altitude scale bar
        int barY = oy + mapSize + 14;
        int barW = mapSize;
        for (int i = 0; i < barW; i++) {
            float t = (float) i / Math.max(1, barW - 1);
            g.setColor(new Color(hypsometricColor(t)));
            g.drawLine(ox + i, barY, ox + i, barY + 12);
        }
        g.setFont(new Font("Monospaced", Font.PLAIN, 12));
        g.setColor(TEXT_MUTED);
        g.drawString("Y=" + minH, ox, barY + 26);
        g.drawString("Y=" + ((minH + maxH) / 2), ox + barW / 2 - 20, barY + 26);
        g.drawString("Y=" + maxH, ox + barW - 44, barY + 26);
    }

    private static void drawBiomePanel(
            Graphics2D g, int x, int y, int w, int h,
            String[][] surfBiomes, Map<String, Long> biomeCounts, int span
    ) {
        drawPanelFrame(g, x, y, w, h, "2. 6D Surface Biome Map + Coverage (%)");
        int mapSize = Math.min(w - 24, h - 135);
        int ox = x + (w - mapSize) / 2;
        int oy = y + 36;

        BufferedImage img = new BufferedImage(span, span, BufferedImage.TYPE_INT_RGB);
        for (int lx = 0; lx < span; lx++) {
            for (int lz = 0; lz < span; lz++) {
                img.setRGB(lx, lz, colorForBiomeId(surfBiomes[lx][lz]));
            }
        }
        g.drawImage(img, ox, oy, mapSize, mapSize, null);
        g.setColor(BORDER_COL);
        g.drawRect(ox, oy, mapSize, mapSize);

        // Legend (2 columns below map)
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(biomeCounts.entrySet());
        sorted.sort(Comparator.comparingLong((Map.Entry<String, Long> e) -> e.getValue()).reversed());
        long total = (long) span * span;
        int legY = oy + mapSize + 18;
        int colW = (w - 32) / 2;
        g.setFont(new Font("Monospaced", Font.PLAIN, 12));
        int shown = Math.min(sorted.size(), 10);
        for (int i = 0; i < shown; i++) {
            Map.Entry<String, Long> e = sorted.get(i);
            int col = i % 2;
            int row = i / 2;
            int lx = x + 16 + col * colW;
            int ly = legY + row * 18;
            g.setColor(new Color(colorForBiomeId(e.getKey())));
            g.fillRect(lx, ly - 10, 12, 12);
            g.setColor(TEXT_PRIMARY);
            String shortName = e.getKey().contains(":") ? e.getKey().substring(e.getKey().indexOf(':') + 1) : e.getKey();
            if (shortName.length() > 24) {
                shortName = shortName.substring(0, 24);
            }
            double pct = 100.0 * e.getValue() / Math.max(1, total);
            g.drawString(String.format(Locale.ROOT, "%-24s %5.1f%%", shortName, pct), lx + 18, ly);
        }
    }

    private static void drawCrossSectionPanel(
            Graphics2D g, int x, int y, int w, int h,
            Map<Long, ProtoChunk> chunkMap, int minBlockX, int sliceWorldZ,
            int span, int minY, int maxY, int minH, int maxH
    ) {
        drawPanelFrame(g, x, y, w, h, "3. Vertical Cross-Section (X-Y at Z=" + sliceWorldZ + ")");
        int plotX = x + 56;
        int plotY = y + 38;
        int plotW = w - 76;
        int plotH = h - 76;

        int sliceTopY = Math.min(maxY, Math.max(maxH + 16, minY + 128));
        int sliceBotY = minY;
        int ySpan = Math.max(16, sliceTopY - sliceBotY + 1);

        BufferedImage img = new BufferedImage(span, ySpan, BufferedImage.TYPE_INT_RGB);
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        int cz = sliceWorldZ >> 4;
        int qz = QuartPos.fromBlock(sliceWorldZ);

        for (int lx = 0; lx < span; lx++) {
            int wx = minBlockX + lx;
            ProtoChunk chunk = chunkMap.get(ChunkPos.asLong(wx >> 4, cz));
            int qx = QuartPos.fromBlock(wx);
            for (int yi = 0; yi < ySpan; yi++) {
                int wy = sliceTopY - yi;
                mpos.set(wx, wy, sliceWorldZ);
                BlockState state = chunk.getBlockState(mpos);
                int rgb;
                if (state.isAir()) {
                    // Subtle biome tint in air/caves so subterranean 3D biome zones are clearly visible
                    int bCol = colorForBiomeId(WorldgenOracle.biomeIdOf(chunk.getNoiseBiome(qx, QuartPos.fromBlock(wy), qz)));
                    rgb = blendRgb(0x0D1118, bCol, wy < maxH ? 0.28F : 0.08F);
                } else {
                    int blockCol = colorForBlockState(state);
                    int bCol = colorForBiomeId(WorldgenOracle.biomeIdOf(chunk.getNoiseBiome(qx, QuartPos.fromBlock(wy), qz)));
                    rgb = blendRgb(blockCol, bCol, 0.14F);
                }
                img.setRGB(lx, yi, rgb);
            }
        }
        g.drawImage(img, plotX, plotY, plotW, plotH, null);
        g.setColor(BORDER_COL);
        g.drawRect(plotX, plotY, plotW, plotH);

        // Y-axis tick labels
        g.setFont(new Font("Monospaced", Font.PLAIN, 11));
        g.setColor(TEXT_MUTED);
        int ticks = 6;
        for (int i = 0; i <= ticks; i++) {
            float frac = (float) i / ticks;
            int ty = plotY + Math.round(frac * plotH);
            int yVal = Math.round(sliceTopY - frac * (sliceTopY - sliceBotY));
            g.drawString(String.format("%4d", yVal), x + 12, ty + 4);
            g.setColor(new Color(80, 92, 115, 110));
            g.drawLine(plotX, ty, plotX + plotW, ty);
            g.setColor(TEXT_MUTED);
        }
        g.drawString("X: " + minBlockX + " -> " + (minBlockX + span - 1) + "   (caves tinted by 3D biome)", plotX, plotY + plotH + 22);
    }

    private static void drawIsometricPanel(
            Graphics2D g, int x, int y, int w, int h,
            int[][] heights, int[][] topBlockColors, int span, int minH, int maxH
    ) {
        drawPanelFrame(g, x, y, w, h, "4. 3D Isometric Surface View (Directional Shading)");
        int plotX = x + 12;
        int plotY = y + 36;
        int plotW = w - 24;
        int plotH = h - 50;

        BufferedImage iso = new BufferedImage(plotW, plotH, BufferedImage.TYPE_INT_RGB);
        for (int py = 0; py < plotH; py++) {
            for (int px = 0; px < plotW; px++) {
                iso.setRGB(px, py, 0x10141C);
            }
        }

        double tileX = (plotW * 0.46) / span;
        double tileY = tileX * 0.52;
        double elevScale = Math.min(2.2, (plotH * 0.34) / Math.max(16, maxH - minH));
        double originX = plotW * 0.50;
        double originY = plotH * 0.34;
        int colW = Math.max(2, (int) Math.ceil(tileX * 2.1));

        for (int lx = 0; lx < span; lx++) {
            for (int lz = 0; lz < span; lz++) {
                int h0 = heights[lx][lz];
                double sx = originX + (lx - lz) * tileX;
                double sy = originY + (lx + lz) * tileY - (h0 - minH) * elevScale;

                int hx1 = heights[Math.min(span - 1, lx + 1)][lz];
                int hz1 = heights[lx][Math.min(span - 1, lz + 1)];
                float dx = hx1 - h0;
                float dz = hz1 - h0;
                float shade = Math.max(0.45F, Math.min(1.22F, 0.92F - dx * 0.055F - dz * 0.035F));
                int topRgb = applyShade(topBlockColors[lx][lz], shade);
                int cliffRgb = applyShade(topBlockColors[lx][lz], 0.52F);

                int px0 = (int) Math.round(sx) - colW / 2;
                int py0 = (int) Math.round(sy);
                int drop = Math.max(2, (int) Math.ceil(Math.max(1, Math.max(h0 - hx1, h0 - hz1)) * elevScale) + 2);

                for (int dy = 0; dy < drop; dy++) {
                    int py = py0 + dy;
                    if (py < 0 || py >= plotH) {
                        continue;
                    }
                    int col = dy < 2 ? topRgb : cliffRgb;
                    for (int dxp = 0; dxp < colW; dxp++) {
                        int px = px0 + dxp;
                        if (px >= 0 && px < plotW) {
                            iso.setRGB(px, py, col);
                        }
                    }
                }
            }
        }

        g.drawImage(iso, plotX, plotY, null);
        g.setColor(BORDER_COL);
        g.drawRect(plotX, plotY, plotW, plotH);
    }

    private static int sampleSurfaceY(ProtoChunk chunk, int localX, int localZ, int minY, int maxY) {
        int h = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, localZ);
        if (h > minY && h <= maxY) {
            return h;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int wx = chunk.getPos().getMinBlockX() + localX;
        int wz = chunk.getPos().getMinBlockZ() + localZ;
        for (int y = maxY; y >= minY; y--) {
            pos.set(wx, y, wz);
            if (!chunk.getBlockState(pos).isAir()) {
                return y;
            }
        }
        return minY;
    }

    private static int hypsometricColor(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int[][] stops = {
                {24, 42, 86},
                {48, 108, 136},
                {88, 158, 118},
                {184, 178, 104},
                {174, 116, 74},
                {226, 232, 240}
        };
        float scaled = t * (stops.length - 1);
        int idx = Math.min(stops.length - 2, (int) Math.floor(scaled));
        float f = scaled - idx;
        int r = Math.round(stops[idx][0] + (stops[idx + 1][0] - stops[idx][0]) * f);
        int g = Math.round(stops[idx][1] + (stops[idx + 1][1] - stops[idx][1]) * f);
        int b = Math.round(stops[idx][2] + (stops[idx + 1][2] - stops[idx][2]) * f);
        return (r << 16) | (g << 8) | b;
    }

    public static int colorForBiomeId(String biomeId) {
        int hash = biomeId.hashCode() * 0x45D9F3B;
        float hue = ((hash & 0xFFFF) / 65535.0F);
        float sat = 0.56F + (((hash >>> 16) & 0xFF) / 255.0F) * 0.30F;
        float bri = 0.58F + (((hash >>> 24) & 0x7F) / 127.0F) * 0.28F;
        return Color.HSBtoRGB(hue, sat, bri) & 0xFFFFFF;
    }

    public static int colorForBlockState(BlockState state) {
        if (state.isAir()) {
            return 0x0E121A;
        }
        int mapCol = state.getMapColor(null, BlockPos.ZERO).col;
        if (mapCol != 0) {
            return mapCol;
        }
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (id.contains("ice") || id.contains("frost") || id.contains("snow")) return 0xB8DCFF;
        if (id.contains("lava") || id.contains("magma")) return 0xE85A20;
        if (id.contains("basalt") || id.contains("bedrock") || id.contains("obsidian")) return 0x3A3D47;
        if (id.contains("mars") || id.contains("red")) return 0xB65B3A;
        if (id.contains("venus") || id.contains("sulfur")) return 0xC8A84E;
        if (id.contains("moon") || id.contains("lunar")) return 0x9CA2AD;
        return colorForBiomeId(id);
    }

    private static int applyShade(int rgb, float shade) {
        int r = Math.max(0, Math.min(255, Math.round(((rgb >> 16) & 0xFF) * shade)));
        int g = Math.max(0, Math.min(255, Math.round(((rgb >> 8) & 0xFF) * shade)));
        int b = Math.max(0, Math.min(255, Math.round((rgb & 0xFF) * shade)));
        return (r << 16) | (g << 8) | b;
    }

    private static int blendRgb(int c1, int c2, float alpha) {
        float inv = 1.0F - alpha;
        int r = Math.round(((c1 >> 16) & 0xFF) * inv + ((c2 >> 16) & 0xFF) * alpha);
        int g = Math.round(((c1 >> 8) & 0xFF) * inv + ((c2 >> 8) & 0xFF) * alpha);
        int b = Math.round((c1 & 0xFF) * inv + (c2 & 0xFF) * alpha);
        return (r << 16) | (g << 8) | b;
    }
}
