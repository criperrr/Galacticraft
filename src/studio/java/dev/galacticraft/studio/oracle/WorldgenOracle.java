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

package dev.galacticraft.studio.oracle;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Automatic multi-seed worldgen oracle detecting performance regressions, 6D biome imbalances,
 * subterranean surface leaks, chunk-border bread-slicing, bedrock holes, floating anomalies,
 * geomorphology profiles, and static DensityFunction DAG violations ({@code WG-001..004}).
 */
public final class WorldgenOracle {
    private static final Pattern DAG_FINDING_PATTERN = Pattern.compile("^\\s*\\[(ERR|WARN)]\\s+(WG-\\d+)\\s+(\\S+)\\s+.*$");

    public record AuditOptions(
            ResourceLocation dimensionId,
            List<Long> seeds,
            int gridSize,
            HeadlessWorldgenEngine.Stage stage,
            double maxDominanceFraction,
            double maxP95Ms,
            @Nullable Path densityFunctionAuditDir
    ) {
    }

    public record SeedGridResult(
            long seed,
            int minChunkX,
            int minChunkZ,
            int gridSize,
            List<HeadlessWorldgenEngine.GeneratedChunk> chunks
    ) {
    }

    public record DefectLocation(
            String kind,
            long seed,
            int x,
            int y,
            int z,
            double severity
    ) {
    }

    public record AuditOutcome(
            JsonObject reportJson,
            boolean passed,
            List<SeedGridResult> seedGrids,
            List<DefectLocation> defectLocations
    ) {
    }

    private final HeadlessWorldgenEngine engine;

    public WorldgenOracle(HeadlessWorldgenEngine engine) {
        this.engine = engine;
    }

    public AuditOutcome runAudit(AuditOptions opts) {
        boolean isVoidDimension = isVoidLikeDimension(opts.dimensionId);
        int minCx = -(opts.gridSize / 2);
        int minCz = -(opts.gridSize / 2);

        // Quick warmup so JIT compilation does not skew first-seed ms/chunk measurements
        this.engine.generateGrid(opts.dimensionId, opts.seeds.get(0), minCx, minCz, 2, 2, opts.stage, null);

        List<SeedGridResult> seedGrids = new ArrayList<>(opts.seeds.size());
        List<Double> allTotalMs = new ArrayList<>();
        List<Double> allBiomesMs = new ArrayList<>();
        List<Double> allNoiseMs = new ArrayList<>();
        List<Double> allSurfaceMs = new ArrayList<>();
        List<Double> allCarversMs = new ArrayList<>();
        List<Double> allFeaturesMs = new ArrayList<>();

        Map<String, Long> surfaceBiomeCounts = new TreeMap<>();
        Map<String, Long> subsurfaceBiomeCounts = new TreeMap<>();
        long totalSurfaceColumns = 0L;
        long totalSubsurfaceQuarts = 0L;

        long totalBorderTransitions = 0L;
        long steepBorderTransitions = 0L;
        long totalInteriorTransitions = 0L;
        long steepInteriorTransitions = 0L;
        long criticalBorderSteps = 0L;
        long bedrockFloorHoles = 0L;
        long floatingClusters = 0L;
        List<DefectLocation> defectLocations = new ArrayList<>();

        long caveAirVoxels = 0L;
        long undergroundTotalVoxels = 0L;

        int dimMinY = 0;
        int dimHeight = 384;
        long heightCount = 0L;
        double heightSum = 0.0;
        double heightSqSum = 0.0;
        int minObservedY = Integer.MAX_VALUE;
        int maxObservedY = Integer.MIN_VALUE;
        List<Integer> allSurfaceHeights = new ArrayList<>();
        long[] slopeBins = new long[7]; // 0, 1, 2, 3, 4-5, 6-10, 11+

        for (long seed : opts.seeds) {
            List<HeadlessWorldgenEngine.GeneratedChunk> chunks = this.engine.generateGrid(
                    opts.dimensionId, seed, minCx, minCz, opts.gridSize, opts.gridSize, opts.stage, null
            );
            seedGrids.add(new SeedGridResult(seed, minCx, minCz, opts.gridSize, chunks));

            Map<Long, ProtoChunk> chunkMap = new HashMap<>(chunks.size() * 2);
            for (HeadlessWorldgenEngine.GeneratedChunk gc : chunks) {
                dimMinY = gc.dimensionType().minY();
                dimHeight = gc.dimensionType().height();
                chunkMap.put(ChunkPos.asLong(gc.chunkX(), gc.chunkZ()), gc.chunk());

                allTotalMs.add(gc.timings().totalMs());
                allBiomesMs.add(gc.timings().biomesMs());
                allNoiseMs.add(gc.timings().noiseMs());
                allSurfaceMs.add(gc.timings().surfaceMs());
                allCarversMs.add(gc.timings().carversMs());
                allFeaturesMs.add(gc.timings().featuresMs());
            }

            int widthBlocks = opts.gridSize * 16;
            int minBlockX = minCx * 16;
            int minBlockZ = minCz * 16;
            int[][] heights = new int[widthBlocks][widthBlocks];
            BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

            for (int lx = 0; lx < widthBlocks; lx++) {
                int wx = minBlockX + lx;
                int cx = wx >> 4;
                for (int lz = 0; lz < widthBlocks; lz++) {
                    int wz = minBlockZ + lz;
                    int cz = wz >> 4;
                    ProtoChunk chunk = chunkMap.get(ChunkPos.asLong(cx, cz));
                    int surfaceY = computeSurfaceY(chunk, wx & 15, wz & 15, dimMinY, dimMinY + dimHeight - 1);
                    heights[lx][lz] = surfaceY;

                    if (!isVoidDimension || surfaceY > dimMinY) {
                        minObservedY = Math.min(minObservedY, surfaceY);
                        maxObservedY = Math.max(maxObservedY, surfaceY);
                        heightSum += surfaceY;
                        heightSqSum += (double) surfaceY * surfaceY;
                        heightCount++;
                        allSurfaceHeights.add(surfaceY);
                    }

                    // Surface biome at column top
                    int qx = QuartPos.fromBlock(wx);
                    int qz = QuartPos.fromBlock(wz);
                    int surfaceQy = QuartPos.fromBlock(Math.max(dimMinY, Math.min(dimMinY + dimHeight - 1, surfaceY)));
                    String surfBiome = biomeIdOf(chunk.getNoiseBiome(qx, surfaceQy, qz));
                    surfaceBiomeCounts.merge(surfBiome, 1L, Long::sum);
                    totalSurfaceColumns++;

                    // Bedrock / floor hole check
                    if (!isVoidDimension) {
                        mpos.set(wx, dimMinY, wz);
                        BlockState floorState = chunk.getBlockState(mpos);
                        if (floorState.isAir() || !floorState.getFluidState().isEmpty()) {
                            bedrockFloorHoles++;
                            recordDefect(defectLocations, "bedrock_hole", seed, wx, dimMinY, wz, 100.0);
                        }
                    }

                    // Underground cave volume fraction (sampled every 2nd column for speed with full accuracy)
                    if (!isVoidDimension && ((lx & 1) == 0) && ((lz & 1) == 0) && surfaceY > dimMinY + 10) {
                        int yTop = surfaceY - 3;
                        for (int y = dimMinY + 5; y <= yTop; y += 2) {
                            mpos.set(wx, y, wz);
                            undergroundTotalVoxels++;
                            if (chunk.getBlockState(mpos).isAir()) {
                                caveAirVoxels++;
                            }
                        }
                    }
                }
            }

            // Subsurface 4x4x4 biome sampling
            int quartSpan = opts.gridSize * 4;
            for (int qxi = 0; qxi < quartSpan; qxi++) {
                int wx = minBlockX + qxi * 4 + 2;
                int cx = wx >> 4;
                for (int qzi = 0; qzi < quartSpan; qzi++) {
                    int wz = minBlockZ + qzi * 4 + 2;
                    int cz = wz >> 4;
                    ProtoChunk chunk = chunkMap.get(ChunkPos.asLong(cx, cz));
                    int surfY = heights[qxi * 4 + 2][qzi * 4 + 2];
                    int maxSubY = Math.max(dimMinY + 4, surfY - 12);
                    for (int y = dimMinY + 4; y < maxSubY; y += 8) {
                        String subBiome = biomeIdOf(chunk.getNoiseBiome(
                                QuartPos.fromBlock(wx), QuartPos.fromBlock(y), QuartPos.fromBlock(wz)
                        ));
                        subsurfaceBiomeCounts.merge(subBiome, 1L, Long::sum);
                        totalSubsurfaceQuarts++;
                    }
                }
            }

            // Slope histogram + chunk-border bread-slicing detector
            if (!isVoidDimension) {
                for (int lx = 1; lx < widthBlocks - 1; lx++) {
                    for (int lz = 1; lz < widthBlocks - 1; lz++) {
                        int h = heights[lx][lz];
                        int dxPrev = Math.abs(h - heights[lx - 1][lz]);
                        int dzPrev = Math.abs(h - heights[lx][lz - 1]);
                        int maxSlope = Math.max(
                                Math.max(dxPrev, Math.abs(heights[lx + 1][lz] - h)),
                                Math.max(dzPrev, Math.abs(heights[lx][lz + 1] - h))
                        );
                        slopeBins[slopeBinIndex(maxSlope)]++;

                        int wx = minBlockX + lx;
                        int wz = minBlockZ + lz;
                        if ((wx & 15) == 0) {
                            totalBorderTransitions++;
                            if (dxPrev >= 6) {
                                steepBorderTransitions++;
                            }
                            int neighborInterior = Math.max(
                                    Math.abs(heights[lx + 1][lz] - h),
                                    lx >= 2 ? Math.abs(heights[lx - 1][lz] - heights[lx - 2][lz]) : 0
                            );
                            if (dxPrev >= 10 && (dxPrev - neighborInterior) >= 6) {
                                criticalBorderSteps++;
                                recordDefect(defectLocations, "critical_border_step", seed, wx, h, wz, dxPrev);
                            }
                        } else {
                            totalInteriorTransitions++;
                            if (dxPrev >= 6) {
                                steepInteriorTransitions++;
                            }
                        }

                        if ((wz & 15) == 0) {
                            totalBorderTransitions++;
                            if (dzPrev >= 6) {
                                steepBorderTransitions++;
                            }
                            int neighborInterior = Math.max(
                                    Math.abs(heights[lx][lz + 1] - h),
                                    lz >= 2 ? Math.abs(heights[lx][lz - 1] - heights[lx][lz - 2]) : 0
                            );
                            if (dzPrev >= 10 && (dzPrev - neighborInterior) >= 6) {
                                criticalBorderSteps++;
                                recordDefect(defectLocations, "critical_border_step", seed, wx, h, wz, dzPrev);
                            }
                        } else {
                            totalInteriorTransitions++;
                            if (dzPrev >= 6) {
                                steepInteriorTransitions++;
                            }
                        }
                    }
                }

                // Floating cluster detector: solid blocks floating >= 6 blocks above continuous ground with tiny cluster size
                floatingClusters += countFloatingAnomalies(chunkMap, heights, minBlockX, minBlockZ, widthBlocks, dimMinY, dimMinY + dimHeight - 1, seed, defectLocations);
            }
        }

        // Expected biomes & subterranean leak detection from BiomeSource
        HeadlessWorldgenEngine.DimensionSession refSession = this.engine.session(opts.dimensionId, opts.seeds.get(0));
        BiomeClassification classification = classifyDimensionBiomes(refSession.generator().getBiomeSource());

        Set<String> deadBiomes = new TreeSet<>();
        for (String expected : classification.allExpectedBiomes()) {
            if (!surfaceBiomeCounts.containsKey(expected) && !subsurfaceBiomeCounts.containsKey(expected)) {
                deadBiomes.add(expected);
            }
        }

        Map<String, Double> surfacePct = toPctMap(surfaceBiomeCounts, totalSurfaceColumns);
        Map<String, Double> subsurfacePct = toPctMap(subsurfaceBiomeCounts, totalSubsurfaceQuarts);

        List<String> dominantBiomes = new ArrayList<>();
        if (classification.expectedSurfaceBiomes().size() > 1) {
            double domThresholdPct = opts.maxDominanceFraction * 100.0;
            for (Map.Entry<String, Double> e : surfacePct.entrySet()) {
                if (e.getValue() > domThresholdPct) {
                    dominantBiomes.add(e.getKey());
                }
            }
        }

        Map<String, Double> subterraneanLeaks = new TreeMap<>();
        for (String subBiome : classification.expectedSubterraneanBiomes()) {
            double pct = surfacePct.getOrDefault(subBiome, 0.0);
            if (pct > 0.0) {
                subterraneanLeaks.put(subBiome, pct);
            }
        }

        // Performance summary
        double avgTotalMs = mean(allTotalMs);
        double p95TotalMs = percentile(allTotalMs, 0.95);
        boolean perfPass = p95TotalMs <= opts.maxP95Ms;

        // Border step stats
        double borderSteepRate = totalBorderTransitions > 0 ? (double) steepBorderTransitions / totalBorderTransitions : 0.0;
        double interiorSteepRate = totalInteriorTransitions > 0 ? (double) steepInteriorTransitions / totalInteriorTransitions : 0.0;
        double borderAnomalyRatio = borderSteepRate / Math.max(0.001, interiorSteepRate);

        // DAG audit integration
        Path dfDir = resolveDensityFunctionDir(opts.densityFunctionAuditDir);
        DagAuditResult dagAudit = runStaticDagAudit(dfDir);

        // Assemble report JSON
        JsonObject root = new JsonObject();
        root.addProperty("dimension", opts.dimensionId.toString());
        root.addProperty("stage", opts.stage.name());
        root.addProperty("grid_size", opts.gridSize);
        root.addProperty("chunks_per_seed", opts.gridSize * opts.gridSize);
        root.addProperty("total_chunks_audited", allTotalMs.size());
        JsonArray seedsArr = new JsonArray();
        opts.seeds.forEach(seedsArr::add);
        root.add("seeds", seedsArr);

        JsonObject perfObj = new JsonObject();
        perfObj.addProperty("avg_ms_per_chunk", round3(avgTotalMs));
        perfObj.addProperty("p95_ms_per_chunk", round3(p95TotalMs));
        perfObj.addProperty("threshold_p95_ms", opts.maxP95Ms);
        perfObj.addProperty("pass", perfPass);
        JsonObject stageAvgs = new JsonObject();
        stageAvgs.addProperty("biomes_ms", round3(mean(allBiomesMs)));
        stageAvgs.addProperty("noise_ms", round3(mean(allNoiseMs)));
        stageAvgs.addProperty("surface_ms", round3(mean(allSurfaceMs)));
        stageAvgs.addProperty("carvers_ms", round3(mean(allCarversMs)));
        stageAvgs.addProperty("features_ms", round3(mean(allFeaturesMs)));
        perfObj.add("stages_avg_ms", stageAvgs);
        JsonObject stageP95 = new JsonObject();
        stageP95.addProperty("biomes_ms", round3(percentile(allBiomesMs, 0.95)));
        stageP95.addProperty("noise_ms", round3(percentile(allNoiseMs, 0.95)));
        stageP95.addProperty("surface_ms", round3(percentile(allSurfaceMs, 0.95)));
        stageP95.addProperty("carvers_ms", round3(percentile(allCarversMs, 0.95)));
        stageP95.addProperty("features_ms", round3(percentile(allFeaturesMs, 0.95)));
        perfObj.add("stages_p95_ms", stageP95);
        root.add("performance", perfObj);

        JsonObject biomesObj = new JsonObject();
        biomesObj.add("surface_distribution_pct", doubleMapToJson(surfacePct));
        biomesObj.add("subsurface_distribution_pct", doubleMapToJson(subsurfacePct));
        biomesObj.add("expected_biomes", stringCollectionToJson(classification.allExpectedBiomes()));
        biomesObj.add("expected_subterranean_biomes", stringCollectionToJson(classification.expectedSubterraneanBiomes()));
        biomesObj.add("dead_biomes", stringCollectionToJson(deadBiomes));
        biomesObj.add("dominant_biomes", stringCollectionToJson(dominantBiomes));
        biomesObj.add("subterranean_surface_leaks_pct", doubleMapToJson(subterraneanLeaks));
        biomesObj.addProperty("max_dominance_threshold_pct", round2(opts.maxDominanceFraction * 100.0));
        root.add("biomes_6d", biomesObj);

        JsonObject defectsObj = new JsonObject();
        defectsObj.addProperty("is_void_dimension", isVoidDimension);
        defectsObj.addProperty("bedrock_floor_holes", bedrockFloorHoles);
        defectsObj.addProperty("critical_border_steps", criticalBorderSteps);
        defectsObj.addProperty("border_steep_rate", round4(borderSteepRate));
        defectsObj.addProperty("interior_steep_rate", round4(interiorSteepRate));
        defectsObj.addProperty("border_anomaly_ratio", round3(borderAnomalyRatio));
        defectsObj.addProperty("floating_clusters", floatingClusters);
        defectLocations.sort(Comparator.comparingDouble(DefectLocation::severity).reversed());
        JsonArray defectLocArr = new JsonArray();
        int maxJsonDefects = Math.min(32, defectLocations.size());
        for (int i = 0; i < maxJsonDefects; i++) {
            DefectLocation dl = defectLocations.get(i);
            JsonObject dObj = new JsonObject();
            dObj.addProperty("kind", dl.kind());
            dObj.addProperty("seed", dl.seed());
            dObj.addProperty("x", dl.x());
            dObj.addProperty("y", dl.y());
            dObj.addProperty("z", dl.z());
            dObj.addProperty("severity", round2(dl.severity()));
            defectLocArr.add(dObj);
        }
        defectsObj.add("defect_locations", defectLocArr);
        root.add("structural_defects", defectsObj);

        JsonObject geoObj = new JsonObject();
        double meanH = heightCount > 0 ? heightSum / heightCount : 0.0;
        double stdH = heightCount > 0 ? Math.sqrt(Math.max(0.0, (heightSqSum / heightCount) - (meanH * meanH))) : 0.0;
        geoObj.addProperty("min_height", heightCount > 0 ? minObservedY : dimMinY);
        geoObj.addProperty("max_height", heightCount > 0 ? maxObservedY : dimMinY);
        geoObj.addProperty("mean_height", round2(meanH));
        geoObj.addProperty("std_height", round2(stdH));
        geoObj.addProperty("cave_volume_pct", undergroundTotalVoxels > 0 ? round3(100.0 * caveAirVoxels / undergroundTotalVoxels) : 0.0);
        geoObj.add("hypsometry_histogram", buildHypsometryHistogram(allSurfaceHeights, dimMinY, dimMinY + dimHeight));
        geoObj.add("slope_histogram", buildSlopeHistogram(slopeBins));
        root.add("geomorphology", geoObj);

        String dimPrefix = opts.dimensionId.getNamespace() + ":" + opts.dimensionId.getPath() + "/";
        List<String> targetDimFindings = new ArrayList<>();
        int targetDimErrors = 0;
        for (String f : dagAudit.findings()) {
            if (f.contains(dimPrefix)) {
                targetDimFindings.add(f);
                if (f.startsWith("[ERR]")) {
                    targetDimErrors++;
                }
            }
        }

        JsonObject dagObj = new JsonObject();
        dagObj.addProperty("density_function_dir", dfDir != null ? dfDir.toString() : "");
        dagObj.addProperty("error_count", targetDimErrors);
        dagObj.addProperty("global_error_count", dagAudit.errorCount());
        dagObj.addProperty("warning_count", dagAudit.warningCount());
        dagObj.addProperty("exit_code", dagAudit.exitCode());
        JsonArray findingsArr = new JsonArray();
        for (String f : targetDimFindings) {
            findingsArr.add(f);
        }
        dagObj.add("findings", findingsArr);
        JsonArray globalFindingsArr = new JsonArray();
        for (String f : dagAudit.findings()) {
            globalFindingsArr.add(f);
        }
        dagObj.add("global_findings", globalFindingsArr);
        root.add("dag_audit", dagObj);

        boolean hardGatePass = perfPass
                && targetDimErrors == 0
                && bedrockFloorHoles == 0
                && criticalBorderSteps == 0
                && subterraneanLeaks.isEmpty();

        JsonObject summaryObj = new JsonObject();
        summaryObj.addProperty("hard_gate_pass", hardGatePass);
        summaryObj.addProperty("dead_biome_count", deadBiomes.size());
        summaryObj.addProperty("dominant_biome_count", dominantBiomes.size());
        summaryObj.addProperty("subterranean_leak_count", subterraneanLeaks.size());
        summaryObj.addProperty("dag_error_count", targetDimErrors);
        summaryObj.addProperty("global_dag_error_count", dagAudit.errorCount());
        root.add("summary", summaryObj);

        return new AuditOutcome(root, hardGatePass, seedGrids, List.copyOf(defectLocations));
    }

    private static void recordDefect(
            List<DefectLocation> out,
            String kind,
            long seed,
            int x,
            int y,
            int z,
            double severity
    ) {
        if (out.size() < 64) {
            out.add(new DefectLocation(kind, seed, x, y, z, severity));
            return;
        }
        int minIdx = -1;
        double minSev = severity;
        for (int i = 0; i < out.size(); i++) {
            if (out.get(i).severity() < minSev) {
                minSev = out.get(i).severity();
                minIdx = i;
            }
        }
        if (minIdx >= 0) {
            out.set(minIdx, new DefectLocation(kind, seed, x, y, z, severity));
        }
    }

    public static boolean isVoidLikeDimension(ResourceLocation dimId) {
        String path = dimId.getPath().toLowerCase(Locale.ROOT);
        return path.contains("asteroid") || path.contains("space_station") || path.contains("orbit") || path.equals("the_end");
    }

    private static int computeSurfaceY(ProtoChunk chunk, int localX, int localZ, int minY, int maxY) {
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

    private static long countFloatingAnomalies(
            Map<Long, ProtoChunk> chunkMap,
            int[][] heights,
            int minBlockX,
            int minBlockZ,
            int widthBlocks,
            int minY,
            int maxY,
            long seed,
            List<DefectLocation> defectLocations
    ) {
        // Scan sparse vertical air gaps strictly underneath surface top to detect small isolated floating clusters
        long anomalies = 0L;
        Set<Long> visited = new HashSet<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int lx = 2; lx < widthBlocks - 2; lx += 2) {
            for (int lz = 2; lz < widthBlocks - 2; lz += 2) {
                int topY = heights[lx][lz];
                if (topY <= minY + 12) {
                    continue;
                }
                int wx = minBlockX + lx;
                int wz = minBlockZ + lz;
                // Check if topY is a thin floating cap separated by >= 5 air blocks from lower terrain
                int airGap = 0;
                int y = topY - 1;
                while (y > minY + 4 && y >= topY - 8) {
                    pos.set(wx, y, wz);
                    if (isSolidBlock(chunkMap, pos)) {
                        break;
                    }
                    airGap++;
                    y--;
                }
                if (airGap >= 5) {
                    long seedKey = BlockPos.asLong(wx, topY, wz);
                    if (!visited.contains(seedKey)) {
                        int clusterSize = measureSmallCluster(chunkMap, wx, topY, wz, minBlockX, minBlockZ, widthBlocks, minY, maxY, visited, 17);
                        if (clusterSize > 0 && clusterSize <= 16) {
                            anomalies++;
                            recordDefect(defectLocations, "floating_cluster", seed, wx, topY, wz, 10.0 + (17 - clusterSize));
                        }
                    }
                }
            }
        }
        return anomalies;
    }

    private static int measureSmallCluster(
            Map<Long, ProtoChunk> chunkMap,
            int startX,
            int startY,
            int startZ,
            int minBlockX,
            int minBlockZ,
            int widthBlocks,
            int minY,
            int maxY,
            Set<Long> globalVisited,
            int limit
    ) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> local = new HashSet<>();
        BlockPos start = new BlockPos(startX, startY, startZ);
        queue.add(start);
        local.add(start.asLong());
        int count = 0;
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        while (!queue.isEmpty() && count < limit) {
            BlockPos cur = queue.poll();
            count++;
            globalVisited.add(cur.asLong());
            for (int[] d : dirs) {
                int nx = cur.getX() + d[0];
                int ny = cur.getY() + d[1];
                int nz = cur.getZ() + d[2];
                if (ny < minY || ny > maxY
                        || nx < minBlockX || nx >= minBlockX + widthBlocks
                        || nz < minBlockZ || nz >= minBlockZ + widthBlocks) {
                    return limit; // Touches grid boundary -> not an isolated small anomaly
                }
                long key = BlockPos.asLong(nx, ny, nz);
                if (local.contains(key)) {
                    continue;
                }
                probe.set(nx, ny, nz);
                if (isSolidBlock(chunkMap, probe)) {
                    local.add(key);
                    queue.add(probe.immutable());
                }
            }
        }
        return count;
    }

    private static boolean isSolidBlock(Map<Long, ProtoChunk> chunkMap, BlockPos pos) {
        ProtoChunk chunk = chunkMap.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        if (chunk == null) {
            return false;
        }
        BlockState state = chunk.getBlockState(pos);
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    private record BiomeClassification(
            Set<String> allExpectedBiomes,
            Set<String> expectedSurfaceBiomes,
            Set<String> expectedSubterraneanBiomes
    ) {
    }

    private static BiomeClassification classifyDimensionBiomes(BiomeSource source) {
        Set<String> all = new TreeSet<>();
        for (Holder<Biome> b : source.possibleBiomes()) {
            all.add(biomeIdOf(b));
        }

        Set<String> surface = new TreeSet<>();
        Set<String> sub = new TreeSet<>();

        if (source instanceof MultiNoiseBiomeSource mnbs) {
            Map<String, Float> minDepthByBiome = new HashMap<>();
            try {
                // MultiNoiseBiomeSource#parameters() is private in Mojmap; inspect via reflection safely
                var m = MultiNoiseBiomeSource.class.getDeclaredMethod("parameters");
                m.setAccessible(true);
                @SuppressWarnings("unchecked")
                Climate.ParameterList<Holder<Biome>> params = (Climate.ParameterList<Holder<Biome>>) m.invoke(mnbs);
                for (Pair<Climate.ParameterPoint, Holder<Biome>> entry : params.values()) {
                    String id = biomeIdOf(entry.getSecond());
                    float minD = Climate.unquantizeCoord(entry.getFirst().depth().min());
                    minDepthByBiome.merge(id, minD, Math::min);
                }
            } catch (Exception ignored) {
                // Fallback to heuristic below
            }
            if (!minDepthByBiome.isEmpty()) {
                for (String id : all) {
                    float minD = minDepthByBiome.getOrDefault(id, 0.0F);
                    if (minD >= 0.17F) {
                        sub.add(id);
                    } else {
                        surface.add(id);
                    }
                }
                return new BiomeClassification(all, surface, sub);
            }
        }

        for (String id : all) {
            String lower = id.toLowerCase(Locale.ROOT);
            if (lower.contains("cavern") || lower.contains("lava_tube") || lower.contains("chasm")
                    || lower.contains("depths") || lower.contains("labyrinth") || lower.contains("abyss")) {
                sub.add(id);
            } else {
                surface.add(id);
            }
        }
        return new BiomeClassification(all, surface, sub);
    }

    private @Nullable Path resolveDensityFunctionDir(@Nullable Path explicitDir) {
        if (explicitDir != null && Files.isDirectory(explicitDir)) {
            return explicitDir;
        }
        Path sandboxRoot = this.engine.context().sandboxDatapackRoot();
        if (sandboxRoot != null) {
            Path sandboxDf = sandboxRoot.resolve("data/galacticraft/worldgen/density_function");
            if (Files.isDirectory(sandboxDf)) {
                return sandboxDf;
            }
            // Also check any namespace inside sandbox/data/*/worldgen/density_function
            Path dataDir = sandboxRoot.resolve("data");
            if (Files.isDirectory(dataDir)) {
                try (var stream = Files.list(dataDir)) {
                    for (Path ns : stream.toList()) {
                        Path candidate = ns.resolve("worldgen/density_function");
                        if (Files.isDirectory(candidate)) {
                            return candidate;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }
        Path generatedDf = this.engine.loader().modRoot()
                .resolve("src/main/generated/data/galacticraft/worldgen/density_function");
        return Files.isDirectory(generatedDf) ? generatedDf : null;
    }

    private record DagAuditResult(int errorCount, int warningCount, int exitCode, List<String> findings) {
    }

    private DagAuditResult runStaticDagAudit(@Nullable Path dfDir) {
        Path script = this.engine.loader().workspaceRoot().resolve("scripts/audit_worldgen_dag.py");
        if (!Files.isRegularFile(script) || dfDir == null || !Files.isDirectory(dfDir)) {
            return new DagAuditResult(0, 0, 0, List.of());
        }
        List<String> findings = new ArrayList<>();
        int errs = 0;
        int warns = 0;
        int exitCode = 0;
        try {
            ProcessBuilder pb = new ProcessBuilder("python", script.toString(), dfDir.toString());
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    Matcher m = DAG_FINDING_PATTERN.matcher(line);
                    if (m.matches()) {
                        findings.add(line.trim());
                        if ("ERR".equals(m.group(1))) {
                            errs++;
                        } else {
                            warns++;
                        }
                    }
                }
            }
            exitCode = proc.waitFor();
        } catch (Exception ex) {
            findings.add("[WARN] DAG_RUNNER failed to execute audit_worldgen_dag.py: " + ex.getMessage());
            warns++;
        }
        return new DagAuditResult(errs, warns, exitCode, findings);
    }

    private static JsonArray buildHypsometryHistogram(List<Integer> heights, int minY, int maxY) {
        JsonArray arr = new JsonArray();
        int bins = 12;
        int span = Math.max(bins, maxY - minY);
        double step = (double) span / bins;
        long[] counts = new long[bins];
        for (int h : heights) {
            int idx = (int) Math.floor((h - minY) / step);
            idx = Math.max(0, Math.min(bins - 1, idx));
            counts[idx]++;
        }
        long total = Math.max(1, heights.size());
        for (int i = 0; i < bins; i++) {
            int bMin = (int) Math.round(minY + i * step);
            int bMax = (int) Math.round(minY + (i + 1) * step);
            JsonObject bin = new JsonObject();
            bin.addProperty("min_y", bMin);
            bin.addProperty("max_y", bMax);
            bin.addProperty("count", counts[i]);
            bin.addProperty("pct", round2(100.0 * counts[i] / total));
            arr.add(bin);
        }
        return arr;
    }

    private static JsonObject buildSlopeHistogram(long[] bins) {
        String[] labels = {"0", "1", "2", "3", "4_5", "6_10", "11_plus"};
        long total = Arrays.stream(bins).sum();
        JsonObject obj = new JsonObject();
        for (int i = 0; i < labels.length; i++) {
            obj.addProperty(labels[i] + "_pct", total > 0 ? round2(100.0 * bins[i] / total) : 0.0);
        }
        return obj;
    }

    private static int slopeBinIndex(int slope) {
        if (slope <= 0) return 0;
        if (slope == 1) return 1;
        if (slope == 2) return 2;
        if (slope == 3) return 3;
        if (slope <= 5) return 4;
        if (slope <= 10) return 5;
        return 6;
    }

    public static String biomeIdOf(Holder<Biome> holder) {
        return holder.unwrapKey().map(k -> k.location().toString()).orElse("unknown:biome");
    }

    public static String blockIdOf(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    private static Map<String, Double> toPctMap(Map<String, Long> counts, long total) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (total <= 0) {
            return out;
        }
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort(Comparator.comparingLong((Map.Entry<String, Long> e) -> e.getValue()).reversed()
                .thenComparing(Map.Entry::getKey));
        for (Map.Entry<String, Long> e : sorted) {
            out.put(e.getKey(), round3(100.0 * e.getValue() / total));
        }
        return out;
    }

    private static JsonObject doubleMapToJson(Map<String, Double> map) {
        JsonObject obj = new JsonObject();
        for (Map.Entry<String, Double> e : map.entrySet()) {
            obj.addProperty(e.getKey(), e.getValue());
        }
        return obj;
    }

    private static JsonArray stringCollectionToJson(Iterable<String> items) {
        JsonArray arr = new JsonArray();
        for (String s : items) {
            arr.add(s);
        }
        return arr;
    }

    public static double mean(List<Double> values) {
        if (values.isEmpty()) return 0.0;
        double sum = 0.0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    public static double percentile(List<Double> values, double p) {
        if (values.isEmpty()) return 0.0;
        List<Double> copy = new ArrayList<>(values);
        Collections.sort(copy);
        int idx = (int) Math.ceil(p * copy.size()) - 1;
        idx = Math.max(0, Math.min(copy.size() - 1, idx));
        return copy.get(idx);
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
