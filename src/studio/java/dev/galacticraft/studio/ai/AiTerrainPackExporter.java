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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import dev.galacticraft.studio.engine.ProgressiveLodSampler;
import dev.galacticraft.studio.oracle.WorldgenOracle;
import dev.galacticraft.studio.render.FastPngEncoder;
import dev.galacticraft.studio.render.VoxelTextureBank;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * End-to-end 3-Tier AI Terrain Pack Exporter:
 * <ol>
 *   <li>Tier 1: {@code 512x512} chunk ({@code 8,192 x 8,192} block) planetary macro scan + 2D FFT tiling check + {@code planet_512x512_atlas.png}</li>
 *   <li>Tier 2: 6 global extreme POIs (or {@code --coords} / {@code --poi-file} deterministic replay)</li>
 *   <li>Tier 3: Exact 1x1 {@code 7x7} chunk (9x9 halo, 9-phase checkerboard FEATURES) {@link VoxelVolume} + 6/8-camera DDA contact sheets written via double-buffered {@link FastPngEncoder.AsyncPngWriter}</li>
 *   <li>Outputs {@code ai_terrain_report.json} and {@code poi_cameras.json} lockfile for Before/After comparison</li>
 * </ol>
 */
public final class AiTerrainPackExporter {
    private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public record Options(
            ResourceLocation dimId,
            long seed,
            HeadlessWorldgenEngine.Stage stage,
            int macroChunks,
            int poiCount,
            int poiGridChunks,
            int camerasPerPoi,
            boolean skipMacro,
            @Nullable String explicitCoords,
            @Nullable Path poiFile,
            List<WorldgenOracle.DefectLocation> oracleDefects,
            Path outDir
    ) {
    }

    public record ExportResult(
            JsonObject reportJson,
            Path reportPath,
            Path camerasLockPath,
            @Nullable Path macroAtlasPath,
            List<Path> poiSheetPaths,
            double totalWallMs
    ) {
    }

    private AiTerrainPackExporter() {
    }

    public static ExportResult export(
            HeadlessWorldgenEngine engine,
            ProgressiveLodSampler lodSampler,
            VoxelTextureBank texBank,
            Options opts,
            ExecutorService pool
    ) throws Exception {
        long wallT0 = System.nanoTime();
        Files.createDirectories(opts.outDir());

        // Tier 1: Planetary 512x512 Macro Scan
        PlanetaryMacroScanner.MacroField macro = null;
        Path macroAtlasPath = null;
        double macroAtlasRenderMs = 0.0;

        if (!opts.skipMacro()) {
            PlanetaryMacroScanner scanner = new PlanetaryMacroScanner(engine, lodSampler);
            macro = scanner.scan(opts.dimId(), opts.seed(), opts.macroChunks(), pool);
        }

        // Tier 2: POI Discovery / Override / Deterministic Replay
        List<PoiScanner.Poi> pois;
        if (opts.poiFile() != null && Files.isRegularFile(opts.poiFile())) {
            pois = PoiScanner.loadLockedPoiFile(opts.poiFile());
        } else if (opts.explicitCoords() != null && !opts.explicitCoords().isBlank()) {
            pois = PoiScanner.fromExplicitCoords(opts.explicitCoords(), macro);
        } else if (macro != null) {
            pois = PoiScanner.selectPois(macro, opts.oracleDefects(), opts.poiCount(), opts.seed());
        } else {
            pois = List.of(new PoiScanner.Poi(1, "poi_01_origin", "origin", "World Origin (0,0)", 0, 80, 0, "unknown:biome", 0.0, null));
        }

        if (macro != null) {
            long at0 = System.nanoTime();
            macroAtlasPath = opts.outDir().resolve("planet_512x512_atlas.png");
            PlanetaryMacroScanner.renderMacroAtlas(macro, pois, macroAtlasPath, pool);
            macroAtlasRenderMs = (System.nanoTime() - at0) / 1_000_000.0;
        }

        // Tier 3: Exact 1x1 Voxel Volumes + Multi-Camera DDA Sheets with Double-Buffered Async PNG Encoding
        int camsPerPoi = opts.camerasPerPoi() >= 8 ? 8 : 6;
        int sheetW = (camsPerPoi >= 8 ? 4 : 3) * VoxelCameraRenderer.TILE_SIZE;
        int sheetH = VoxelCameraRenderer.HEADER_H + 2 * VoxelCameraRenderer.TILE_SIZE;
        int baseRadius = Math.max(2, (opts.poiGridChunks() - 1) / 2);

        JsonArray poisReportArr = new JsonArray();
        JsonArray lockPoisArr = new JsonArray();
        List<Path> poiSheets = new java.util.ArrayList<>(pois.size());

        try (FastPngEncoder.AsyncPngWriter pngWriter = new FastPngEncoder.AsyncPngWriter(sheetW, sheetH)) {
            for (PoiScanner.Poi poi : pois) {
                int centerCx = poi.x() >> 4;
                int centerCz = poi.z() >> 4;
                int radius = poi.kind().startsWith("defect_") ? Math.min(baseRadius, 2) : baseRadius;

                HeadlessWorldgenEngine.GeneratedVolume genVol = engine.generateVolume(
                        opts.dimId(), opts.seed(), centerCx, centerCz, radius, opts.stage(), true
                );
                VoxelVolume vol = VoxelVolume.fromGeneratedVolume(genVol, texBank);
                double volGenMs = genVol.genMs();
                // Drop ProtoChunk references immediately so peak heap stays well under -Xmx1536m!
                genVol = null;

                List<PoiScanner.CameraSpec> cameras = VoxelCameraRenderer.buildCamerasForPoi(poi, vol, camsPerPoi);
                int slot = pngWriter.acquireSlotIndex();
                List<VoxelCameraRenderer.CameraTelemetry> telemetries = VoxelCameraRenderer.renderPoiSheet(
                        pngWriter.buffer(slot), poi, cameras, vol, texBank, macro,
                        opts.dimId().toString(), opts.seed(), pool
                );

                String safeKind = poi.kind().replaceAll("[^a-z0-9_]", "_");
                String fileName = String.format(Locale.ROOT, "poi_%02d_%s.png", poi.index(), safeKind);
                Path sheetPath = opts.outDir().resolve(fileName);
                pngWriter.submitWrite(slot, sheetPath);
                poiSheets.add(sheetPath);

                // Serialize POI report + deterministic replay lock entry
                JsonObject pObj = new JsonObject();
                pObj.addProperty("index", poi.index());
                pObj.addProperty("id", poi.id());
                pObj.addProperty("kind", poi.kind());
                pObj.addProperty("title", poi.title());
                int resolvedPoiY = (!vol.hasCeiling() && vol.surfaceY(poi.x(), poi.z()) >= vol.minBlockY())
                        ? vol.surfaceY(poi.x(), poi.z())
                        : poi.y();
                pObj.addProperty("x", poi.x());
                pObj.addProperty("y", resolvedPoiY);
                pObj.addProperty("z", poi.z());
                pObj.addProperty("biome", poi.biomeId());
                pObj.addProperty("metric", poi.metricValue());
                pObj.addProperty("sheet_file", fileName);
                pObj.addProperty("volume_chunks", (radius * 2 + 1) * (radius * 2 + 1));
                pObj.addProperty("volume_gen_ms", round2(volGenMs));

                JsonArray camRepArr = new JsonArray();
                JsonArray lockCamArr = new JsonArray();
                for (int ci = 0; ci < cameras.size(); ci++) {
                    PoiScanner.CameraSpec cs = cameras.get(ci);
                    VoxelCameraRenderer.CameraTelemetry tel = telemetries.get(ci);

                    JsonObject cLock = serializeCameraSpec(cs);
                    lockCamArr.add(cLock);

                    JsonObject cRep = serializeCameraSpec(cs);
                    cRep.addProperty("sky_pct", tel.skyPct());
                    cRep.addProperty("solid_pct", tel.solidPct());
                    cRep.addProperty("fluid_pct", tel.fluidPct());
                    cRep.addProperty("terrain_overhang_pct", tel.terrainOverhangPct());
                    cRep.addProperty("mean_luma", tel.meanLuma());
                    cRep.addProperty("camera_inside_solid", tel.cameraInsideSolid());
                    cRep.addProperty("render_ms", tel.renderMs());
                    cRep.add("top_blocks_pct", mapToJson(tel.topBlocksPct()));
                    cRep.add("visible_biomes_pct", mapToJson(tel.visibleBiomesPct()));
                    camRepArr.add(cRep);
                }
                pObj.add("cameras", camRepArr);
                poisReportArr.add(pObj);

                JsonObject lockPoi = new JsonObject();
                lockPoi.addProperty("index", poi.index());
                lockPoi.addProperty("id", poi.id());
                lockPoi.addProperty("kind", poi.kind());
                lockPoi.addProperty("title", poi.title());
                lockPoi.addProperty("x", poi.x());
                lockPoi.addProperty("y", pObj.get("y").getAsInt());
                lockPoi.addProperty("z", poi.z());
                lockPoi.addProperty("biome", poi.biomeId());
                lockPoi.addProperty("metric", poi.metricValue());
                lockPoi.add("cameras", lockCamArr);
                lockPoisArr.add(lockPoi);
            }
            pngWriter.awaitAll();
        }

        double totalWallMs = (System.nanoTime() - wallT0) / 1_000_000.0;

        // Build ai_terrain_report.json
        JsonObject report = new JsonObject();
        report.addProperty("dimension", opts.dimId().toString());
        report.addProperty("seed", opts.seed());
        report.addProperty("stage", opts.stage().name());
        report.addProperty("total_wall_ms", round2(totalWallMs));

        if (macro != null) {
            var st = macro.stats();
            JsonObject mObj = new JsonObject();
            mObj.addProperty("atlas_file", "planet_512x512_atlas.png");
            mObj.addProperty("grid_res", macro.gridRes());
            mObj.addProperty("span_chunks", macro.gridRes() - 1);
            mObj.addProperty("span_blocks", macro.spanBlocks());
            mObj.addProperty("scan_ms", round2(macro.totalMs()));
            mObj.addProperty("atlas_render_ms", round2(macroAtlasRenderMs));
            mObj.addProperty("min_y", st.minObservedY());
            mObj.addProperty("max_y", st.maxObservedY());
            mObj.addProperty("p01_y", st.p01Y());
            mObj.addProperty("p10_y", st.p10Y());
            mObj.addProperty("p50_y", st.p50Y());
            mObj.addProperty("p90_y", st.p90Y());
            mObj.addProperty("p99_y", st.p99Y());
            mObj.addProperty("mean_y", st.meanY());
            mObj.addProperty("std_y", st.stdY());
            mObj.addProperty("land_fraction", st.landFraction());
            mObj.addProperty("water_fraction", st.waterFraction());
            mObj.addProperty("open_fraction", st.openFraction());
            mObj.addProperty("p95_slope", st.p95Slope());
            mObj.addProperty("max_slope", st.maxSlope());
            JsonObject tilObj = new JsonObject();
            tilObj.addProperty("peak_autocorrelation", st.tiling().peakAutocorrelation());
            tilObj.addProperty("peak_lag_blocks_x", st.tiling().peakLagBlocksX());
            tilObj.addProperty("peak_lag_blocks_z", st.tiling().peakLagBlocksZ());
            mObj.add("tiling_fft", tilObj);
            mObj.add("true_biome_coverage_pct", mapToJson(st.biomeCoveragePct()));
            report.add("macro_512x512", mObj);
        }
        report.add("pois", poisReportArr);

        Path reportPath = opts.outDir().resolve("ai_terrain_report.json");
        Files.writeString(reportPath, PRETTY_GSON.toJson(report), StandardCharsets.UTF_8);

        JsonObject lockRoot = new JsonObject();
        lockRoot.addProperty("dimension", opts.dimId().toString());
        lockRoot.addProperty("seed", opts.seed());
        lockRoot.add("pois", lockPoisArr);
        Path lockPath = opts.outDir().resolve("poi_cameras.json");
        Files.writeString(lockPath, PRETTY_GSON.toJson(lockRoot), StandardCharsets.UTF_8);

        return new ExportResult(report, reportPath, lockPath, macroAtlasPath, poiSheets, totalWallMs);
    }

    public static JsonObject serializeCameraSpec(PoiScanner.CameraSpec cs) {
        JsonObject o = new JsonObject();
        o.addProperty("id", cs.id());
        o.addProperty("label", cs.label());
        o.addProperty("mode", cs.mode());
        o.addProperty("fov", round2(cs.fovDeg()));
        JsonArray pos = new JsonArray();
        pos.add(round2(cs.posX()));
        pos.add(round2(cs.posY()));
        pos.add(round2(cs.posZ()));
        o.add("pos", pos);
        JsonArray tgt = new JsonArray();
        tgt.add(round2(cs.targetX()));
        tgt.add(round2(cs.targetY()));
        tgt.add(round2(cs.targetZ()));
        o.add("target", tgt);
        return o;
    }

    private static JsonObject mapToJson(Map<String, Double> map) {
        JsonObject o = new JsonObject();
        for (Map.Entry<String, Double> e : map.entrySet()) {
            o.addProperty(e.getKey(), e.getValue());
        }
        return o;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
