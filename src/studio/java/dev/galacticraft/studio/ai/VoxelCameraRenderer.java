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

import dev.galacticraft.studio.render.VoxelTextureBank;
import org.jetbrains.annotations.Nullable;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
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
 * Tier 3 pure-Java multi-camera 3D voxel raycaster using exact integer brick-face 2-level DDA
 * over {@link VoxelVolume}, 16x16 3-face textures with runtime biome tinting ({@link VoxelTextureBank}),
 * Beer-Lambert translucent water absorption, hard shadows with {@code yMax} sky early-out,
 * Nether roof clipping, and seamless 24b skirt + {@link PlanetaryMacroScanner.MaxHeightPyramid} horizon.
 */
public final class VoxelCameraRenderer {
    public static final int TILE_SIZE = 640;
    public static final int HEADER_H = 56;

    private static final float SUN_X = 0.5661385F;
    private static final float SUN_Y = 0.7278924F;
    private static final float SUN_Z = 0.3871790F;

    private static final Color BG_DARK = new Color(14, 17, 24);
    private static final Color HEADER_BG = new Color(22, 26, 36);
    private static final Color BORDER_COL = new Color(56, 68, 90);
    private static final Color TEXT_PRIMARY = new Color(238, 243, 250);
    private static final Color TEXT_MUTED = new Color(162, 176, 200);

    public record CameraTelemetry(
            String cameraId,
            String label,
            String mode,
            double skyPct,
            double fluidPct,
            double solidPct,
            double terrainOverhangPct,
            double meanLuma,
            boolean cameraInsideSolid,
            Map<String, Double> topBlocksPct,
            Map<String, Double> visibleBiomesPct,
            double renderMs
    ) {
    }

    private record TileStats(
            int skyPx,
            int fluidPx,
            int solidPx,
            int overhangPx,
            long lumaSum,
            int[] blockCounts,
            int[] biomeCounts
    ) {
    }

    private VoxelCameraRenderer() {
    }

    /**
     * Generates the default 6-camera (or extended 8-camera) canonical {@code lookAt(pos, target, +Y)}
     * inspection rig for a POI, synced 1:1 with the Web 3D Studio's Three.js camera basis.
     */
    public static List<PoiScanner.CameraSpec> buildCamerasForPoi(
            PoiScanner.Poi poi,
            VoxelVolume vol,
            int camCount
    ) {
        if (poi.lockedCameras() != null && !poi.lockedCameras().isEmpty()) {
            return poi.lockedCameras();
        }
        int px = poi.x();
        int pz = poi.z();
        // On roofed dimensions (e.g. minecraft:the_nether), vol.surfaceY() is the Y=127 bedrock roof!
        // Always anchor cameras to the true interior floor poi.y() discovered by findRoofedFloorAndCeiling.
        int surfY = vol.hasCeiling() ? poi.y() : vol.surfaceY(px, pz);
        if (surfY < vol.minBlockY()) {
            surfY = poi.y();
        }
        int py = Math.max(vol.minBlockY() + 2, Math.min(vol.maxBlockY() - 2, surfY));
        float tx = px + 0.5F;
        float ty = py + 1.5F;
        float tz = pz + 0.5F;

        // Pick clearest horizontal side for Player POV & Low Horizon so sheer 200b canyon walls never swallow the camera!
        float[][] povOffsets = {{18.0F, 6.0F}, {-18.0F, -6.0F}, {6.0F, 18.0F}, {-6.0F, -18.0F}};
        float povX = tx + 18.0F;
        float povZ = tz + 6.0F;
        float povY = ty + 2.5F;
        if (!vol.hasCeiling()) {
            float bestDiff = Float.MAX_VALUE;
            for (float[] off : povOffsets) {
                float cx = tx + off[0];
                float cz = tz + off[1];
                int sY = vol.surfaceY((int) Math.floor(cx), (int) Math.floor(cz));
                float candY = sY >= vol.minBlockY() ? (sY + 2.8F) : (ty + 2.5F);
                float diff = Math.abs(candY - (ty + 2.5F));
                if (diff < bestDiff) {
                    bestDiff = diff;
                    povX = cx;
                    povZ = cz;
                    povY = Math.max(ty + 2.0F, candY);
                }
            }
        }
        povY = ensureClearCameraY(vol, povX, povY, povZ, 2.5F);

        float orbNeY = ensureClearCameraY(vol, tx + 46.0F, ty + 38.0F, tz - 46.0F, 8.0F);
        float orbSwY = ensureClearCameraY(vol, tx - 46.0F, ty + 38.0F, tz + 46.0F, 8.0F);
        float lowEastY = ensureClearCameraY(vol, tx + 44.0F, ty + 11.0F, tz + 6.0F, 6.0F);
        float lowWestY = ensureClearCameraY(vol, tx - 44.0F, ty + 11.0F, tz - 6.0F, 6.0F);
        float cutY = ensureClearCameraY(vol, tx + 34.0F, ty + 24.0F, tz + 34.0F, 6.0F);

        // Cave discovery inside the already-built volume; fallback to 45-degree diagonal geological cutaway
        int[] cave = vol.isVoidLike() ? null : PoiScanner.findBestCaveOrigin(vol, px, py, pz);
        PoiScanner.CameraSpec sixth;
        if (cave != null) {
            sixth = new PoiScanner.CameraSpec(
                    "cave_interior",
                    "6. Subterranean Cave (Headlamp)",
                    cave[0] + 0.5F, cave[1] + 0.5F, cave[2] + 0.5F,
                    cave[0] + 10.5F, cave[1] - 1.5F, cave[2] + 8.5F,
                    72.0F,
                    "cave"
            );
        } else {
            sixth = new PoiScanner.CameraSpec(
                    "cutaway_45",
                    "6. 3D Geological Cutaway",
                    tx + 34.0F, cutY, tz + 34.0F,
                    tx - 2.0F, ty - 10.0F, tz - 2.0F,
                    54.0F,
                    "cutaway"
            );
        }

        List<PoiScanner.CameraSpec> list = new ArrayList<>(8);
        list.add(new PoiScanner.CameraSpec(
                "orbit_ne", "1. Orbit NE (3/4 Overview)",
                tx + 46.0F, orbNeY, tz - 46.0F,
                tx, ty - 2.0F, tz, 54.0F, "textured"
        ));
        list.add(new PoiScanner.CameraSpec(
                "orbit_sw", "2. Orbit SW (Opposite 3/4)",
                tx - 46.0F, orbSwY, tz + 46.0F,
                tx, ty - 2.0F, tz, 54.0F, "textured"
        ));
        list.add(new PoiScanner.CameraSpec(
                "low_east", "3. Low Horizon (East)",
                tx + 44.0F, lowEastY, tz + 6.0F,
                tx - 6.0F, ty + 2.0F, tz, 58.0F, "textured"
        ));
        list.add(new PoiScanner.CameraSpec(
                "player_pov", "4. Player Eye-Level POV",
                povX, povY, povZ,
                tx, ty + 1.0F, tz, 68.0F, "textured"
        ));
        // dz = +0.01f guarantees North (-Z) is screen-up in BOTH Java lookAt AND Three.js OrbitControls!
        list.add(new PoiScanner.CameraSpec(
                "top_nadir", "5. Top Nadir (North Up)",
                tx, ty + 84.0F, tz + 0.01F,
                tx, ty, tz, 52.0F, "textured"
        ));
        list.add(sixth);

        if (camCount >= 8) {
            list.add(new PoiScanner.CameraSpec(
                    "low_west", "7. Low Horizon (West)",
                    tx - 44.0F, lowWestY, tz - 6.0F,
                    tx + 6.0F, ty + 2.0F, tz, 58.0F, "textured"
            ));
            list.add(new PoiScanner.CameraSpec(
                    "semantic_biomes", "8. Semantic 3D Biomes",
                    tx + 48.0F, ensureClearCameraY(vol, tx + 48.0F, ty + 46.0F, tz + 48.0F, 8.0F), tz + 48.0F,
                    tx, ty - 2.0F, tz, 54.0F, "semantic_biomes"
            ));
        }
        return list;
    }

    private static float ensureClearCameraY(VoxelVolume vol, float x, float desiredY, float z, float clearance) {
        if (vol.hasCeiling()) {
            return desiredY;
        }
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        int surfY = vol.surfaceY(ix, iz);
        if (surfY >= vol.minBlockY() && desiredY < surfY + clearance) {
            return surfY + clearance;
        }
        int pal = vol.getPaletteAt(ix, (int) Math.floor(desiredY), iz);
        if (pal != 0 && (vol.palFlags(pal) & VoxelTextureBank.BIT_OPAQUE) != 0 && surfY >= vol.minBlockY()) {
            return surfY + clearance;
        }
        return desiredY;
    }

    /**
     * Renders a full multi-camera contact sheet ({@code 1920x1336} for 6 cams, {@code 2560x1336} for 8 cams)
     * directly into {@code targetImage} (suitable for {@link dev.galacticraft.studio.render.FastPngEncoder.AsyncPngWriter}).
     */
    public static List<CameraTelemetry> renderPoiSheet(
            BufferedImage targetImage,
            PoiScanner.Poi poi,
            List<PoiScanner.CameraSpec> cameras,
            VoxelVolume vol,
            VoxelTextureBank texBank,
            @Nullable PlanetaryMacroScanner.MacroField macro,
            String dimLabel,
            long seed,
            ExecutorService pool
    ) {
        int cols = cameras.size() > 6 ? 4 : 3;
        int sheetW = targetImage.getWidth();
        int[] sheetPx = ((DataBufferInt) targetImage.getRaster().getDataBuffer()).getData();
        Arrays.fill(sheetPx, BG_DARK.getRGB() & 0xFFFFFF);

        int yClipMax = computeRoofedClipY(vol, macro, poi.y());
        List<CameraTelemetry> telemetries = new ArrayList<>(cameras.size());

        for (int i = 0; i < cameras.size(); i++) {
            PoiScanner.CameraSpec cam = cameras.get(i);
            int col = i % cols;
            int row = i / cols;
            int ox = col * TILE_SIZE;
            int oy = HEADER_H + row * TILE_SIZE;
            int camYClip = shouldApplyRoofClip(vol, cam) ? yClipMax : vol.maxBlockY();
            CameraTelemetry tel = renderCameraIntoBuffer(
                    sheetPx, sheetW, ox, oy, TILE_SIZE, TILE_SIZE,
                    cam, poi, vol, texBank, macro, camYClip, pool, false
            );
            telemetries.add(tel);
        }

        // Draw crisp header and per-tile HUD badges via Graphics2D directly over the same DataBufferInt
        Graphics2D g = targetImage.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(HEADER_BG);
        g.fillRect(0, 0, sheetW, HEADER_H);
        g.setColor(BORDER_COL);
        g.drawLine(0, HEADER_H - 1, sheetW, HEADER_H - 1);

        g.setFont(new Font("SansSerif", Font.BOLD, 19));
        g.setColor(TEXT_PRIMARY);
        g.drawString(String.format(Locale.ROOT, "POI #%d: %s  |  %s", poi.index(), poi.title(), dimLabel), 16, 25);

        g.setFont(new Font("Monospaced", Font.PLAIN, 13));
        g.setColor(TEXT_MUTED);
        g.drawString(String.format(Locale.ROOT,
                "seed=%d  pos=(%d, %d, %d)  biome=%s  metric=%.2f  vol=%dx%dx%d  sea=%d%s",
                seed, poi.x(), poi.y(), poi.z(), poi.biomeId(), poi.metricValue(),
                vol.sizeX(), vol.sizeY(), vol.sizeZ(), vol.seaLevel(),
                vol.hasCeiling() ? "  roofClipY=" + yClipMax : ""), 16, 46);

        for (int i = 0; i < cameras.size(); i++) {
            PoiScanner.CameraSpec cam = cameras.get(i);
            CameraTelemetry tel = telemetries.get(i);
            int ox = (i % cols) * TILE_SIZE;
            int oy = HEADER_H + (i / cols) * TILE_SIZE;

            g.setColor(BORDER_COL);
            g.setStroke(new BasicStroke(1.5F));
            g.drawRect(ox, oy, TILE_SIZE - 1, TILE_SIZE - 1);

            // Top-left label pill
            g.setColor(new Color(12, 16, 24, 200));
            g.fillRoundRect(ox + 8, oy + 8, 290, 24, 6, 6);
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(TEXT_PRIMARY);
            g.drawString(cam.label(), ox + 15, oy + 24);

            // Bottom telemetry bar
            g.setColor(new Color(12, 16, 24, 200));
            g.fillRect(ox + 1, oy + TILE_SIZE - 26, TILE_SIZE - 2, 25);
            g.setFont(new Font("Monospaced", Font.PLAIN, 11));
            g.setColor(TEXT_MUTED);
            g.drawString(String.format(Locale.ROOT,
                    "sky=%4.1f%% solid=%4.1f%% fluid=%4.1f%% ovh=%3.1f%% luma=%3.0f  %.0fms",
                    tel.skyPct(), tel.solidPct(), tel.fluidPct(), tel.terrainOverhangPct(), tel.meanLuma(), tel.renderMs()),
                    ox + 10, oy + TILE_SIZE - 9);

            // Red occlusion alert badge if locked camera is inside solid terrain
            if (tel.cameraInsideSolid()) {
                g.setColor(new Color(210, 32, 32, 230));
                g.fillRoundRect(ox + TILE_SIZE - 196, oy + 8, 188, 24, 6, 6);
                g.setFont(new Font("SansSerif", Font.BOLD, 12));
                g.setColor(Color.WHITE);
                g.drawString("CAMERA INSIDE SOLID", ox + TILE_SIZE - 184, oy + 24);
            }
        }
        g.dispose();
        return telemetries;
    }

    /**
     * Renders a single standalone camera into a new {@link BufferedImage} (used by {@code /api/ai/camera.png}).
     */
    public static BufferedImage renderSingleCamera(
            int width,
            int height,
            PoiScanner.CameraSpec cam,
            PoiScanner.Poi poi,
            VoxelVolume vol,
            VoxelTextureBank texBank,
            @Nullable PlanetaryMacroScanner.MacroField macro,
            ExecutorService pool
    ) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        int yClip = shouldApplyRoofClip(vol, cam) ? computeRoofedClipY(vol, macro, poi.y()) : vol.maxBlockY();
        renderCameraIntoBuffer(px, width, 0, 0, width, height, cam, poi, vol, texBank, macro, yClip, pool, false);
        return img;
    }

    /**
     * Pure single-threaded reference renderers for JUnit 0-pixel-diff equivalence verification
     * between 2-level sparse-brick DDA and naive 1-level per-voxel DDA.
     */
    public static int[] renderBufferForTest(
            int width, int height,
            PoiScanner.CameraSpec cam,
            VoxelVolume vol,
            VoxelTextureBank texBank,
            boolean forceNaiveSingleLevel
    ) {
        int[] buf = new int[width * height];
        PoiScanner.Poi dummyPoi = new PoiScanner.Poi(1, "test", "test", "test", 16, 16, 16, "test:biome", 0, null);
        renderCameraIntoBuffer(buf, width, 0, 0, width, height, cam, dummyPoi, vol, texBank, null, vol.maxBlockY(), null, forceNaiveSingleLevel);
        return buf;
    }

    private static CameraTelemetry renderCameraIntoBuffer(
            int[] dst,
            int dstStride,
            int ox,
            int oy,
            int width,
            int height,
            PoiScanner.CameraSpec cam,
            PoiScanner.Poi poi,
            VoxelVolume vol,
            VoxelTextureBank texBank,
            @Nullable PlanetaryMacroScanner.MacroField macro,
            int yClipMax,
            @Nullable ExecutorService pool,
            boolean forceNaiveSingleLevel
    ) {
        long t0 = System.nanoTime();

        float posX = cam.posX();
        float posY = cam.posY();
        float posZ = cam.posZ();
        float fx = cam.targetX() - posX;
        float fy = cam.targetY() - posY;
        float fz = cam.targetZ() - posZ;
        float fLen = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (fLen < 1e-6F) {
            fx = 0.0F;
            fy = -1.0F;
            fz = -0.01F;
            fLen = (float) Math.sqrt(fy * fy + fz * fz);
        }
        fx /= fLen;
        fy /= fLen;
        fz /= fLen;

        // Canonical right-handed lookAt(pos, target, +Y) basis
        float rx = -fz;
        float ry = 0.0F;
        float rz = fx;
        float rLen = (float) Math.sqrt(rx * rx + rz * rz);
        if (rLen < 1e-5F) {
            rx = 1.0F;
            ry = 0.0F;
            rz = 0.0F;
        } else {
            rx /= rLen;
            rz /= rLen;
        }
        float ux = ry * fz - rz * fy;
        float uy = rz * fx - rx * fz;
        float uz = rx * fy - ry * fx;

        float tanHalfFov = (float) Math.tan(Math.toRadians(cam.fovDeg() * 0.5));
        float aspect = (float) width / Math.max(1, height);

        int camPal = vol.getPaletteAt((int) Math.floor(posX), (int) Math.floor(posY), (int) Math.floor(posZ));
        boolean camInsideSolid = camPal != 0 && (vol.palFlags(camPal) & VoxelTextureBank.BIT_OPAQUE) != 0
                && !isCutawayClipped(cam.mode(), (int) Math.floor(posX), (int) Math.floor(posZ), poi.x(), poi.z());

        boolean isCave = "cave".equals(cam.mode());
        boolean isCutaway = "cutaway".equals(cam.mode());
        boolean isSemantic = "semantic_biomes".equals(cam.mode());

        int tileStep = 32;
        final float fFx = fx, fFy = fy, fFz = fz;
        final float fRx = rx, fRz = rz;
        final float fUx = ux, fUy = uy, fUz = uz;

        List<Callable<TileStats>> tasks = new ArrayList<>();
        for (int ty0 = 0; ty0 < height; ty0 += tileStep) {
            for (int tx0 = 0; tx0 < width; tx0 += tileStep) {
                final int x0 = tx0;
                final int x1 = Math.min(width, tx0 + tileStep);
                final int y0 = ty0;
                final int y1 = Math.min(height, ty0 + tileStep);
                tasks.add(() -> renderScreenTile(
                        dst, dstStride, ox, oy, width, height, x0, x1, y0, y1,
                        posX, posY, posZ, fFx, fFy, fFz, fRx, fRz, fUx, fUy, fUz,
                        tanHalfFov, aspect, vol, texBank, macro, poi, yClipMax,
                        isCave, isCutaway, isSemantic, forceNaiveSingleLevel
                ));
            }
        }

        int skyPx = 0;
        int fluidPx = 0;
        int solidPx = 0;
        int overhangPx = 0;
        long lumaSum = 0L;
        int[] totalBlocks = new int[vol.palCount()];
        int[] totalBiomes = new int[vol.biomeCount()];

        try {
            if (pool != null && tasks.size() > 1) {
                List<Future<TileStats>> futures = pool.invokeAll(tasks);
                for (Future<TileStats> f : futures) {
                    TileStats ts = f.get();
                    skyPx += ts.skyPx();
                    fluidPx += ts.fluidPx();
                    solidPx += ts.solidPx();
                    overhangPx += ts.overhangPx();
                    lumaSum += ts.lumaSum();
                    for (int i = 0; i < totalBlocks.length; i++) totalBlocks[i] += ts.blockCounts()[i];
                    for (int i = 0; i < totalBiomes.length; i++) totalBiomes[i] += ts.biomeCounts()[i];
                }
            } else {
                for (Callable<TileStats> task : tasks) {
                    TileStats ts = task.call();
                    skyPx += ts.skyPx();
                    fluidPx += ts.fluidPx();
                    solidPx += ts.solidPx();
                    overhangPx += ts.overhangPx();
                    lumaSum += ts.lumaSum();
                    for (int i = 0; i < totalBlocks.length; i++) totalBlocks[i] += ts.blockCounts()[i];
                    for (int i = 0; i < totalBiomes.length; i++) totalBiomes[i] += ts.biomeCounts()[i];
                }
            }
        } catch (Exception ex) {
            throw new RuntimeException("Voxel camera render failed: " + ex.getMessage(), ex);
        }

        int totalPx = Math.max(1, width * height);
        Map<String, Double> topBlocks = topPercentages(totalBlocks, vol::palBlockId, totalPx, 5, true);
        Map<String, Double> visBiomes = topPercentages(totalBiomes, vol::biomeId, totalPx, 6, false);
        double renderMs = (System.nanoTime() - t0) / 1_000_000.0;

        return new CameraTelemetry(
                cam.id(), cam.label(), cam.mode(),
                round2(100.0 * skyPx / totalPx),
                round2(100.0 * fluidPx / totalPx),
                round2(100.0 * solidPx / totalPx),
                round2(100.0 * overhangPx / Math.max(1, solidPx)),
                round2((double) lumaSum / totalPx),
                camInsideSolid,
                topBlocks,
                visBiomes,
                round2(renderMs)
        );
    }

    private static TileStats renderScreenTile(
            int[] dst, int dstStride, int ox, int oy, int width, int height,
            int x0, int x1, int y0, int y1,
            float posX, float posY, float posZ,
            float fx, float fy, float fz,
            float rx, float rz,
            float ux, float uy, float uz,
            float tanHalfFov, float aspect,
            VoxelVolume vol,
            VoxelTextureBank texBank,
            @Nullable PlanetaryMacroScanner.MacroField macro,
            PoiScanner.Poi poi,
            int yClipMax,
            boolean isCave,
            boolean isCutaway,
            boolean isSemantic,
            boolean forceNaiveSingleLevel
    ) {
        int skyPx = 0;
        int fluidPx = 0;
        int solidPx = 0;
        int overhangPx = 0;
        long lumaSum = 0L;
        int[] blockCounts = new int[vol.palCount()];
        int[] biomeCounts = new int[vol.biomeCount()];

        int minX = vol.minBlockX();
        int minY = vol.minBlockY();
        int minZ = vol.minBlockZ();
        int sizeX = vol.sizeX();
        int sizeY = Math.max(1, Math.min(vol.sizeY(), yClipMax - minY + 1));
        int sizeZ = vol.sizeZ();
        float lox = posX - minX;
        float loy = posY - minY;
        float loz = posZ - minZ;

        for (int py = y0; py < y1; py++) {
            float ndcY = (1.0F - 2.0F * ((py + 0.5F) / height)) * tanHalfFov;
            int rowOff = (oy + py) * dstStride + ox;
            for (int px = x0; px < x1; px++) {
                float ndcX = (2.0F * ((px + 0.5F) / width) - 1.0F) * tanHalfFov * aspect;
                float dx = fx + rx * ndcX + ux * ndcY;
                float dy = fy + uy * ndcY;
                float dz = fz + rz * ndcX + uz * ndcY;
                float invLen = (float) (1.0 / Math.sqrt(dx * dx + dy * dy + dz * dz));
                dx *= invLen;
                dy *= invLen;
                dz *= invLen;

                // Intersect volume AABB [0..sizeX] x [0..sizeY] x [0..sizeZ]
                float tMin = 0.0F;
                float tMax = 4096.0F;
                int entryAxis = -1;

                if (Math.abs(dx) < 1e-7F) {
                    if (lox < 0.0F || lox >= sizeX) tMax = -1.0F;
                } else {
                    float inv = 1.0F / dx;
                    float a = (0.0F - lox) * inv;
                    float b = (sizeX - lox) * inv;
                    if (a > b) { float tmp = a; a = b; b = tmp; }
                    if (a > tMin) { tMin = a; entryAxis = 0; }
                    if (b < tMax) tMax = b;
                }
                if (tMax >= tMin) {
                    if (Math.abs(dy) < 1e-7F) {
                        if (loy < 0.0F || loy >= sizeY) tMax = -1.0F;
                    } else {
                        float inv = 1.0F / dy;
                        float a = (0.0F - loy) * inv;
                        float b = (sizeY - loy) * inv;
                        if (a > b) { float tmp = a; a = b; b = tmp; }
                        if (a > tMin) { tMin = a; entryAxis = 1; }
                        if (b < tMax) tMax = b;
                    }
                }
                if (tMax >= tMin) {
                    if (Math.abs(dz) < 1e-7F) {
                        if (loz < 0.0F || loz >= sizeZ) tMax = -1.0F;
                    } else {
                        float inv = 1.0F / dz;
                        float a = (0.0F - loz) * inv;
                        float b = (sizeZ - loz) * inv;
                        if (a > b) { float tmp = a; a = b; b = tmp; }
                        if (a > tMin) { tMin = a; entryAxis = 2; }
                        if (b < tMax) tMax = b;
                    }
                }

                boolean hitSolid = false;
                boolean hitFluidSurface = false;
                float fluidDist = 0.0F;
                int fluidColor = vol.fluidRgb();
                int hitPal = 0;
                int hitIx = 0;
                int hitIy = 0;
                int hitIz = 0;
                int hitAxis = entryAxis >= 0 ? entryAxis : 1;
                float hitT = tMin;

                if (tMax >= tMin && tMax > 0.0F) {
                    float tStart = Math.max(0.0F, tMin);
                    float sx = lox + dx * tStart;
                    float sy = loy + dy * tStart;
                    float sz = loz + dz * tStart;

                    int ix = Math.max(0, Math.min(sizeX - 1, (int) Math.floor(sx)));
                    int iy = Math.max(0, Math.min(sizeY - 1, (int) Math.floor(sy)));
                    int iz = Math.max(0, Math.min(sizeZ - 1, (int) Math.floor(sz)));

                    int stepX = dx > 0.0F ? 1 : (dx < 0.0F ? -1 : 0);
                    int stepY = dy > 0.0F ? 1 : (dy < 0.0F ? -1 : 0);
                    int stepZ = dz > 0.0F ? 1 : (dz < 0.0F ? -1 : 0);

                    float tDeltaX = stepX != 0 ? Math.abs(1.0F / dx) : Float.POSITIVE_INFINITY;
                    float tDeltaY = stepY != 0 ? Math.abs(1.0F / dy) : Float.POSITIVE_INFINITY;
                    float tDeltaZ = stepZ != 0 ? Math.abs(1.0F / dz) : Float.POSITIVE_INFINITY;

                    float tMaxX = stepX > 0 ? ((ix + 1) - lox) / dx : (stepX < 0 ? (ix - lox) / dx : Float.POSITIVE_INFINITY);
                    float tMaxY = stepY > 0 ? ((iy + 1) - loy) / dy : (stepY < 0 ? (iy - loy) / dy : Float.POSITIVE_INFINITY);
                    float tMaxZ = stepZ > 0 ? ((iz + 1) - loz) / dz : (stepZ < 0 ? (iz - loz) / dz : Float.POSITIVE_INFINITY);

                    float tCur = tStart;
                    int lastAxis = entryAxis >= 0 ? entryAxis : 1;
                    int maxSteps = (sizeX + sizeY + sizeZ) * 2;
                    int bricksX = vol.bricksX();
                    int bricksZ = vol.bricksZ();

                    for (int step = 0; step < maxSteps; step++) {
                        int bx = ix >> 4;
                        int by = iy >> 4;
                        int bz = iz >> 4;
                        int bLinear = ((by * bricksZ) + bz) * bricksX + bx;
                        byte[] brickData = vol.brickData(bLinear);
                        int uniPal = vol.uniformPalAt(bLinear);

                        boolean cutawayIntersectsBrick = isCutaway
                                && (((minX + (bx << 4) + 15) - poi.x()) + ((minZ + (bz << 4) + 15) - poi.z()) > 0);

                        // Fast 2-level sparse-brick jump for pure empty or uniform bricks (0-pixel-diff vs 1-level DDA!)
                        if (!forceNaiveSingleLevel && brickData == null && !cutawayIntersectsBrick) {
                            boolean skipBrick = false;
                            boolean isUniformFluid = false;
                            if (uniPal == 0) {
                                skipBrick = true;
                            } else {
                                byte uFlags = vol.palFlags(uniPal);
                                if ((uFlags & VoxelTextureBank.BIT_OPAQUE) != 0) {
                                    hitSolid = true;
                                    hitPal = uniPal;
                                    hitIx = ix;
                                    hitIy = iy;
                                    hitIz = iz;
                                    hitAxis = lastAxis;
                                    hitT = tCur;
                                    break;
                                } else if ((uFlags & VoxelTextureBank.BIT_TRANSLUCENT_FLUID) != 0) {
                                    skipBrick = true;
                                    isUniformFluid = true;
                                    if (!hitFluidSurface) {
                                        hitFluidSurface = true;
                                        fluidColor = tintFluidColor(vol, uniPal, ix, iy, iz);
                                    }
                                } else {
                                    skipBrick = true; // uniform flora
                                }
                            }
                            if (skipBrick) {
                                int exIx = stepX > 0 ? ((bx + 1) << 4) : (bx << 4);
                                int exIy = stepY > 0 ? ((by + 1) << 4) : (by << 4);
                                int exIz = stepZ > 0 ? ((bz + 1) << 4) : (bz << 4);
                                float txEx = stepX != 0 ? (exIx - lox) / dx : Float.POSITIVE_INFINITY;
                                float tyEx = stepY != 0 ? (exIy - loy) / dy : Float.POSITIVE_INFINITY;
                                float tzEx = stepZ != 0 ? (exIz - loz) / dz : Float.POSITIVE_INFINITY;

                                float tJump;
                                if (txEx <= tyEx && txEx <= tzEx) {
                                    tJump = txEx;
                                    ix = stepX > 0 ? ((bx + 1) << 4) : ((bx << 4) - 1);
                                    iy = clampInt((int) Math.floor(loy + dy * tJump), by << 4, (by << 4) + 15);
                                    iz = clampInt((int) Math.floor(loz + dz * tJump), bz << 4, (bz << 4) + 15);
                                    lastAxis = 0;
                                } else if (tyEx <= tzEx) {
                                    tJump = tyEx;
                                    iy = stepY > 0 ? ((by + 1) << 4) : ((by << 4) - 1);
                                    ix = clampInt((int) Math.floor(lox + dx * tJump), bx << 4, (bx << 4) + 15);
                                    iz = clampInt((int) Math.floor(loz + dz * tJump), bz << 4, (bz << 4) + 15);
                                    lastAxis = 1;
                                } else {
                                    tJump = tzEx;
                                    iz = stepZ > 0 ? ((bz + 1) << 4) : ((bz << 4) - 1);
                                    ix = clampInt((int) Math.floor(lox + dx * tJump), bx << 4, (bx << 4) + 15);
                                    iy = clampInt((int) Math.floor(loy + dy * tJump), by << 4, (by << 4) + 15);
                                    lastAxis = 2;
                                }
                                if (isUniformFluid && tJump > tCur) {
                                    fluidDist = Math.min(24.0F, fluidDist + (tJump - tCur));
                                }
                                tCur = Math.max(tCur, tJump);
                                if (ix < 0 || ix >= sizeX || iy < 0 || iy >= sizeY || iz < 0 || iz >= sizeZ) {
                                    break;
                                }
                                tMaxX = stepX > 0 ? ((ix + 1) - lox) / dx : (stepX < 0 ? (ix - lox) / dx : Float.POSITIVE_INFINITY);
                                tMaxY = stepY > 0 ? ((iy + 1) - loy) / dy : (stepY < 0 ? (iy - loy) / dy : Float.POSITIVE_INFINITY);
                                tMaxZ = stepZ > 0 ? ((iz + 1) - loz) / dz : (stepZ < 0 ? (iz - loz) / dz : Float.POSITIVE_INFINITY);
                                continue;
                            }
                        }

                        // Per-voxel check (mixed brick or cutaway-sliced brick or naive test mode)
                        int pal = brickData != null
                                ? (brickData[((iy & 15) << 8) | ((iz & 15) << 4) | (ix & 15)] & 0xFF)
                                : uniPal;
                        if (pal != 0 && (!isCutaway || ((minX + ix) - poi.x()) + ((minZ + iz) - poi.z()) <= 0)) {
                            byte flags = vol.palFlags(pal);
                            if ((flags & VoxelTextureBank.BIT_OPAQUE) != 0) {
                                hitSolid = true;
                                hitPal = pal;
                                hitIx = ix;
                                hitIy = iy;
                                hitIz = iz;
                                hitAxis = lastAxis;
                                hitT = tCur;
                                break;
                            } else if ((flags & VoxelTextureBank.BIT_TRANSLUCENT_FLUID) != 0) {
                                if (!hitFluidSurface) {
                                    hitFluidSurface = true;
                                    fluidColor = tintFluidColor(vol, pal, ix, iy, iz);
                                }
                                float tNext = Math.min(tMaxX, Math.min(tMaxY, tMaxZ));
                                if (tNext > tCur) {
                                    fluidDist = Math.min(24.0F, fluidDist + (tNext - tCur));
                                }
                            }
                        }

                        // Advance 1 voxel along winning axis
                        if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                            tCur = tMaxX;
                            tMaxX += tDeltaX;
                            ix += stepX;
                            lastAxis = 0;
                            if (ix < 0 || ix >= sizeX) break;
                        } else if (tMaxY <= tMaxZ) {
                            tCur = tMaxY;
                            tMaxY += tDeltaY;
                            iy += stepY;
                            lastAxis = 1;
                            if (iy < 0 || iy >= sizeY) break;
                        } else {
                            tCur = tMaxZ;
                            tMaxZ += tDeltaZ;
                            iz += stepZ;
                            lastAxis = 2;
                            if (iz < 0 || iz >= sizeZ) break;
                        }
                    }
                }

                int rgb;
                if (hitSolid) {
                    solidPx++;
                    if (hitPal < blockCounts.length) blockCounts[hitPal]++;
                    int bi = vol.biomeIdxLocal(hitIx, hitIy, hitIz);
                    if (bi < biomeCounts.length) biomeCounts[bi]++;

                    // Check non-vegetation terrain overhang for grounded AI defect telemetry
                    if ((vol.palFlags(hitPal) & VoxelTextureBank.BIT_VEGETATION_OR_ROOF) == 0
                            && hitIy >= 3
                            && (!vol.hasCeiling() || (minY + hitIy) < yClipMax - 2)) {
                        int below1 = vol.getPaletteLocal(hitIx, hitIy - 1, hitIz);
                        int below2 = vol.getPaletteLocal(hitIx, hitIy - 2, hitIz);
                        if ((below1 == 0 || (vol.palFlags(below1) & VoxelTextureBank.BIT_OPAQUE) == 0)
                                && (below2 == 0 || (vol.palFlags(below2) & VoxelTextureBank.BIT_OPAQUE) == 0)) {
                            overhangPx++;
                        }
                    }

                    rgb = shadeVoxelHit(
                            vol, texBank, lox, loy, loz, dx, dy, dz,
                            hitPal, hitIx, hitIy, hitIz, hitAxis, hitT, bi,
                            sizeX, sizeY, sizeZ, isCave, isSemantic
                    );

                    if (hitFluidSurface) {
                        fluidPx++;
                        rgb = applyBeerLambertFluid(rgb, fluidColor, fluidDist);
                    }
                } else {
                    // Seamless Horizon Extension: 24b fine Chebyshev skirt -> MaxHeightPyramid -> analytic sea -> sky
                    int horizonRgb = traceSeamlessHorizon(
                            posX, posY, posZ, dx, dy, dz, Math.max(0.0F, tMax),
                            vol, macro, isCave, isSemantic
                    );
                    if (horizonRgb >= 0) {
                        rgb = horizonRgb;
                        if (hitFluidSurface) {
                            fluidPx++;
                            rgb = applyBeerLambertFluid(rgb, fluidColor, fluidDist);
                        }
                    } else if (hitFluidSurface) {
                        fluidPx++;
                        rgb = applyBeerLambertFluid(0x0B1A30, fluidColor, Math.max(4.0F, fluidDist));
                    } else {
                        skyPx++;
                        rgb = skyColor(dy, vol.isVoidLike(), isCave);
                    }
                }

                dst[rowOff + px] = rgb;
                int r = (rgb >>> 16) & 0xFF;
                int g = (rgb >>> 8) & 0xFF;
                int b = rgb & 0xFF;
                lumaSum += (r * 77 + g * 150 + b * 29) >> 8;
            }
        }
        return new TileStats(skyPx, fluidPx, solidPx, overhangPx, lumaSum, blockCounts, biomeCounts);
    }

    private static int shadeVoxelHit(
            VoxelVolume vol,
            VoxelTextureBank texBank,
            float lox, float loy, float loz,
            float dx, float dy, float dz,
            int pal, int ix, int iy, int iz, int axis, float hitT, int bi,
            int sizeX, int sizeY, int sizeZ,
            boolean isCave,
            boolean isSemantic
    ) {
        float nx = 0.0F;
        float ny = 0.0F;
        float nz = 0.0F;
        if (axis == 0) nx = dx > 0.0F ? -1.0F : 1.0F;
        else if (axis == 1) ny = dy > 0.0F ? -1.0F : 1.0F;
        else nz = dz > 0.0F ? -1.0F : 1.0F;

        int baseRgb;
        if (isSemantic) {
            baseRgb = vol.biomeMapColor(bi);
        } else if (hitT <= 40.0F) {
            float hx = lox + dx * hitT;
            float hy = loy + dy * hitT;
            float hz = loz + dz * hitT;
            float fu;
            float fv;
            int tileIdx;
            if (axis == 1) {
                fu = hx - (float) Math.floor(hx);
                fv = hz - (float) Math.floor(hz);
                tileIdx = ny > 0.0F ? vol.palTopTile(pal) : vol.palBottomTile(pal);
            } else if (axis == 0) {
                fu = hz - (float) Math.floor(hz);
                fv = 1.0F - (hy - (float) Math.floor(hy));
                tileIdx = vol.palSideTile(pal);
            } else {
                fu = hx - (float) Math.floor(hx);
                fv = 1.0F - (hy - (float) Math.floor(hy));
                tileIdx = vol.palSideTile(pal);
            }
            int u = Math.max(0, Math.min(15, (int) (fu * 16.0F)));
            int v = Math.max(0, Math.min(15, (int) (fv * 16.0F)));
            int packed = texBank.sampleTexel(tileIdx, u, v);
            baseRgb = packed & 0xFFFFFF;
            if ((packed & VoxelTextureBank.TINT_TEXEL) != 0) {
                baseRgb = applyChannelTint(baseRgb, vol, pal, bi);
            }
        } else {
            baseRgb = vol.palAvgRgb(pal);
            if (vol.palTintChannel(pal) != 0) {
                baseRgb = applyChannelTint(baseRgb, vol, pal, bi);
            }
        }

        byte flags = vol.palFlags(pal);
        if ((flags & VoxelTextureBank.BIT_EMISSIVE) != 0) {
            return isCave ? shadeRgb(baseRgb, 1.25F) : baseRgb;
        }

        float faceShade = ny > 0.5F ? 1.0F : (ny < -0.5F ? 0.54F : (Math.abs(nz) > 0.5F ? 0.84F : 0.72F));
        float light;
        if (isCave) {
            float headDot = Math.max(0.0F, -(nx * dx + ny * dy + nz * dz));
            float atten = 1.0F / (1.0F + 0.0022F * hitT * hitT);
            light = (0.20F + 0.95F * headDot * atten) * faceShade;
        } else {
            float ndl = nx * SUN_X + ny * SUN_Y + nz * SUN_Z;
            boolean inShadow = false;
            if (ndl > 0.0F && !isSemantic) {
                float sx = lox + dx * hitT + nx * 0.002F;
                float sy = loy + dy * hitT + ny * 0.002F;
                float sz = loz + dz * hitT + nz * 0.002F;
                inShadow = isOccludedByShadowRay(vol, sx, sy, sz, sizeX, sizeY, sizeZ);
            }
            float direct = (ndl > 0.0F && !inShadow) ? (0.48F * ndl) : 0.0F;
            light = (0.58F + direct) * faceShade;
        }
        return shadeRgb(baseRgb, light);
    }

    private static boolean isOccludedByShadowRay(
            VoxelVolume vol, float sx, float sy, float sz,
            int sizeX, int sizeY, int sizeZ
    ) {
        int ix = (int) Math.floor(sx);
        int iy = (int) Math.floor(sy);
        int iz = (int) Math.floor(sz);
        if (ix < 0 || ix >= sizeX || iy < 0 || iy >= sizeY || iz < 0 || iz >= sizeZ) {
            return false;
        }
        float tDeltaX = 1.0F / SUN_X;
        float tDeltaY = 1.0F / SUN_Y;
        float tDeltaZ = 1.0F / SUN_Z;
        float tMaxX = ((ix + 1) - sx) * tDeltaX;
        float tMaxY = ((iy + 1) - sy) * tDeltaY;
        float tMaxZ = ((iz + 1) - sz) * tDeltaZ;
        float t = 0.0F;
        int minY = vol.minBlockY();

        while (t < 48.0F) {
            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                t = tMaxX;
                tMaxX += tDeltaX;
                ix++;
                if (ix >= sizeX) return false;
            } else if (tMaxY <= tMaxZ) {
                t = tMaxY;
                tMaxY += tDeltaY;
                iy++;
                if (iy >= sizeY) return false;
            } else {
                t = tMaxZ;
                tMaxZ += tDeltaZ;
                iz++;
                if (iz >= sizeZ) return false;
            }
            // Instant column yMax early-out: if ray is already above the column's highest block, keep climbing fast
            if (minY + iy > vol.yMaxLocal(ix, iz)) {
                if (iy >= sizeY - 1) return false;
                continue;
            }
            int pal = vol.getPaletteLocal(ix, iy, iz);
            if (pal != 0 && (vol.palFlags(pal) & VoxelTextureBank.BIT_OPAQUE) != 0) {
                return true;
            }
        }
        return false;
    }

    private static int traceSeamlessHorizon(
            float ox, float oy, float oz,
            float dx, float dy, float dz,
            float tExitVol,
            VoxelVolume vol,
            @Nullable PlanetaryMacroScanner.MacroField macro,
            boolean isCave,
            boolean isSemantic
    ) {
        if (isCave || vol.isVoidLike() || macro == null) {
            return -1;
        }
        PlanetaryMacroScanner.MaxHeightPyramid pyr = macro.pyramid();
        int[] surfCols = isSemantic ? macro.biomeMapColors() : macro.biomeSurfaceColors();
        int fluidRgb = macro.fluidRgb();
        int seaLevel = vol.seaLevel();
        boolean hasFluid = vol.hasFluid();

        // 1. Fine 24b Chebyshev skirt right outside the voxel volume so the transition is seamless
        float tSkirtEnd = tExitVol + 28.0F;
        float t = tExitVol + 0.5F;
        while (t <= tSkirtEnd) {
            float wx = ox + dx * t;
            float wy = oy + dy * t;
            float wz = oz + dz * t;
            float h = pyr.sampleHeightBilinear(wx, wz);
            float effH = (hasFluid && h < seaLevel) ? seaLevel : h;
            if (wy <= effH) {
                boolean isFlu = hasFluid && h < seaLevel - 0.25F;
                int base = isFlu ? fluidRgb : surfCol(surfCols, pyr.sampleBiomeIndex(wx, wz));
                float fog = Math.min(0.72F, t / 1800.0F);
                return blendRgb(shadeRgb(base, 0.90F), 0x1A2538, fog);
            }
            t += 2.5F;
        }

        // 2. Hierarchical MaxHeightPyramid O(log N) raycast out to macro boundary (up to 4096b)
        PlanetaryMacroScanner.MacroHit hit = pyr.raycast(ox, oy, oz, dx, dy, dz, tSkirtEnd, 4096.0F, 1.0F);
        if (hit != null) {
            int base = hit.hitFluid() ? fluidRgb : surfCol(surfCols, hit.biomeIdx());
            float ndl = Math.max(0.0F, hit.normalX() * SUN_X + hit.normalY() * SUN_Y + hit.normalZ() * SUN_Z);
            int lit = shadeRgb(base, 0.50F + 0.56F * ndl);
            float fog = Math.max(0.0F, Math.min(0.84F, (hit.t() - 160.0F) / 2200.0F));
            return blendRgb(lit, 0x1A2538, fog);
        }

        // 3. Analytic distant sea plane beyond macro boundary if looking downward on fluid worlds
        if (hasFluid && dy < -1e-4F && oy > seaLevel) {
            float tSea = (seaLevel - oy) / dy;
            if (tSea > tExitVol && tSea < 12000.0F) {
                float fog = Math.max(0.25F, Math.min(0.90F, (tSea - 200.0F) / 3600.0F));
                return blendRgb(shadeRgb(fluidRgb, 0.85F), 0x1A2538, fog);
            }
        }
        return -1;
    }

    private static int applyChannelTint(int rgb, VoxelVolume vol, int pal, int bi) {
        int tint = switch (vol.palTintChannel(pal)) {
            case 1 -> vol.biomeGrassTint(bi);
            case 2 -> vol.biomeFoliageTint(bi);
            case 3 -> vol.biomeWaterTint(bi);
            default -> 0xFFFFFF;
        };
        if (tint == 0xFFFFFF) return rgb;
        int r = (((rgb >>> 16) & 0xFF) * ((tint >>> 16) & 0xFF)) / 255;
        int g = (((rgb >>> 8) & 0xFF) * ((tint >>> 8) & 0xFF)) / 255;
        int b = ((rgb & 0xFF) * (tint & 0xFF)) / 255;
        return (r << 16) | (g << 8) | b;
    }

    private static int tintFluidColor(VoxelVolume vol, int pal, int lx, int ly, int lz) {
        int base = vol.palAvgRgb(pal);
        if (vol.palTintChannel(pal) == 3) {
            int bi = vol.biomeIdxLocal(lx, ly, lz);
            return applyChannelTint(base, vol, pal, bi);
        }
        return base;
    }

    private static int applyBeerLambertFluid(int bedRgb, int fluidRgb, float depthBlocks) {
        // Fast Padé approximation of exp(-0.14 * d) = 1 / (1 + x + 0.5*x^2)
        float x = Math.min(24.0F, depthBlocks) * 0.14F;
        float transmittance = 1.0F / (1.0F + x + 0.5F * x * x);
        float absorb = Math.max(0.18F, Math.min(0.92F, 1.0F - transmittance));
        return blendRgb(bedRgb, fluidRgb, absorb);
    }

    private static int skyColor(float dy, boolean isVoid, boolean isCave) {
        if (isCave) {
            return 0x090B10;
        }
        if (isVoid) {
            float t = Math.max(0.0F, Math.min(1.0F, 0.5F + dy * 0.8F));
            return blendRgb(0x0B0E18, 0x040509, t);
        }
        float t = Math.max(0.0F, Math.min(1.0F, dy * 1.6F + 0.15F));
        return blendRgb(0x283854, 0x0C1322, t);
    }

    private static boolean shouldApplyRoofClip(VoxelVolume vol, PoiScanner.CameraSpec cam) {
        if (!vol.hasCeiling()) {
            return false;
        }
        return !"cave".equals(cam.mode());
    }

    private static int computeRoofedClipY(
            VoxelVolume vol,
            @Nullable PlanetaryMacroScanner.MacroField macro,
            int poiSurfaceY
    ) {
        int genMaxY = vol.genMaxY();
        if (!vol.hasCeiling()) {
            return genMaxY;
        }
        int p10Ceil = genMaxY - 22;
        if (macro != null && macro.grid().ceilingY() != null) {
            short[] ceil = macro.grid().ceilingY();
            short[] h = macro.grid().heights();
            int[] openCeils = new int[ceil.length];
            int count = 0;
            for (int i = 0; i < ceil.length; i++) {
                if ((ceil[i] - h[i]) >= 8) {
                    openCeils[count++] = ceil[i];
                }
            }
            if (count > 0) {
                Arrays.sort(openCeils, 0, count);
                p10Ceil = openCeils[Math.max(0, (int) Math.floor(0.10 * (count - 1)))];
            }
        }
        int roofCap = genMaxY - 18; // strictly below solid Nether bedrock + upper netherrack ceiling (~Y=109)
        return Math.min(roofCap, Math.max(poiSurfaceY + 12, p10Ceil - 2));
    }

    private static boolean isCutawayClipped(String mode, int wx, int wz, int poiX, int poiZ) {
        return "cutaway".equals(mode) && ((wx - poiX) + (wz - poiZ) > 0);
    }

    private static int surfCol(int[] arr, int idx) {
        return (idx >= 0 && idx < arr.length) ? arr[idx] : 0x7A8290;
    }

    private static int clampInt(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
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

    private static Map<String, Double> topPercentages(
            int[] counts,
            java.util.function.IntFunction<String> nameFn,
            int totalPx,
            int limit,
            boolean skipZero
    ) {
        List<Integer> idxs = new ArrayList<>(counts.length);
        for (int i = skipZero ? 1 : 0; i < counts.length; i++) {
            if (counts[i] > 0) idxs.add(i);
        }
        idxs.sort(Comparator.comparingInt((Integer i) -> counts[i]).reversed());
        Map<String, Double> out = new LinkedHashMap<>();
        int shown = Math.min(limit, idxs.size());
        for (int i = 0; i < shown; i++) {
            int idx = idxs.get(i);
            out.put(nameFn.apply(idx), round2(100.0 * counts[idx] / Math.max(1, totalPx)));
        }
        return out;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
