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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generates and verifies deterministic cross-planet regression manifests ({@code baseline_manifest.json})
 * using canonical {@code SHA-256} hashes over all sampled blockstates and 4x4x4 biome quartiles,
 * plus per-stage {@code ms/chunk} performance tracking.
 */
public final class CrossPlanetBaseline {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public record VerificationOutcome(
            boolean passed,
            JsonObject reportJson
    ) {
    }

    private final HeadlessWorldgenEngine engine;

    public CrossPlanetBaseline(HeadlessWorldgenEngine engine) {
        this.engine = engine;
    }

    public JsonObject generateBaseline(
            List<ResourceLocation> dimensions,
            List<Long> seeds,
            int gridSize,
            HeadlessWorldgenEngine.Stage stage,
            @Nullable Path outFile
    ) throws IOException {
        int minCx = -(gridSize / 2);
        int minCz = -(gridSize / 2);

        // Warmup JVM on first dimension before recording timings
        if (!dimensions.isEmpty() && !seeds.isEmpty()) {
            this.engine.generateGrid(dimensions.get(0), seeds.get(0), minCx, minCz, 2, 2, stage, null);
        }

        JsonObject manifest = new JsonObject();
        manifest.addProperty("schema_version", 1);
        manifest.addProperty("generated_at", Instant.now().toString());
        manifest.addProperty("stage", stage.name());
        manifest.addProperty("grid_size", gridSize);
        manifest.addProperty("min_chunk_x", minCx);
        manifest.addProperty("min_chunk_z", minCz);
        JsonArray seedsArr = new JsonArray();
        seeds.forEach(seedsArr::add);
        manifest.add("seeds", seedsArr);

        JsonObject planetsObj = new JsonObject();
        for (ResourceLocation dim : dimensions) {
            JsonObject planetEntry = computePlanetFingerprint(dim, seeds, minCx, minCz, gridSize, stage);
            planetsObj.add(dim.toString(), planetEntry);
            System.out.printf("  [baseline] %-28s blocks=%s.. biomes=%s.. avg=%.2fms p95=%.2fms%n",
                    dim,
                    planetEntry.get("blocks_sha256").getAsString().substring(0, 12),
                    planetEntry.get("biomes_sha256").getAsString().substring(0, 12),
                    planetEntry.get("avg_ms_per_chunk").getAsDouble(),
                    planetEntry.get("p95_ms_per_chunk").getAsDouble());
        }
        manifest.add("planets", planetsObj);

        if (outFile != null) {
            Path parent = outFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(outFile, GSON.toJson(manifest), StandardCharsets.UTF_8);
        }
        return manifest;
    }

    public VerificationOutcome verifyBaseline(
            Path baselineFile,
            Set<String> allowedTargets,
            double maxPerfRegressionFraction,
            double perfNoiseFloorMs,
            @Nullable Path reportFile
    ) throws IOException {
        JsonObject manifest = JsonParser.parseString(Files.readString(baselineFile, StandardCharsets.UTF_8)).getAsJsonObject();
        HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(manifest.get("stage").getAsString());
        int gridSize = manifest.get("grid_size").getAsInt();
        int minCx = manifest.get("min_chunk_x").getAsInt();
        int minCz = manifest.get("min_chunk_z").getAsInt();

        List<Long> seeds = new ArrayList<>();
        for (JsonElement e : manifest.getAsJsonArray("seeds")) {
            seeds.add(e.getAsLong());
        }

        JsonObject baselinePlanets = manifest.getAsJsonObject("planets");
        List<String> planetIds = new ArrayList<>(baselinePlanets.keySet());
        planetIds.sort(String::compareTo);

        // Warmup JVM before verification timings
        if (!planetIds.isEmpty() && !seeds.isEmpty()) {
            this.engine.generateGrid(ResourceLocation.parse(planetIds.get(0)), seeds.get(0), minCx, minCz, 2, 2, stage, null);
        }

        JsonObject report = new JsonObject();
        report.addProperty("baseline_file", baselineFile.toAbsolutePath().toString());
        report.addProperty("verified_at", Instant.now().toString());
        report.addProperty("max_perf_regression_pct", Math.round(maxPerfRegressionFraction * 10000.0) / 100.0);
        JsonArray allowedArr = new JsonArray();
        allowedTargets.stream().sorted().forEach(allowedArr::add);
        report.add("allowed_targets", allowedArr);

        JsonArray violations = new JsonArray();
        JsonObject checkedPlanets = new JsonObject();
        int matchedCount = 0;

        for (String planetId : planetIds) {
            boolean isAllowed = allowedTargets.contains(planetId);
            JsonObject expected = baselinePlanets.getAsJsonObject(planetId);
            ResourceLocation dimLoc = ResourceLocation.parse(planetId);
            JsonObject actual = computePlanetFingerprint(dimLoc, seeds, minCx, minCz, gridSize, stage);

            String expBlocks = expected.get("blocks_sha256").getAsString();
            String actBlocks = actual.get("blocks_sha256").getAsString();
            String expBiomes = expected.get("biomes_sha256").getAsString();
            String actBiomes = actual.get("biomes_sha256").getAsString();

            double expAvgMs = expected.get("avg_ms_per_chunk").getAsDouble();
            double actAvgMs = actual.get("avg_ms_per_chunk").getAsDouble();
            double expMedMs = expected.has("median_ms_per_chunk") ? expected.get("median_ms_per_chunk").getAsDouble() : expAvgMs;
            double actMedMs = actual.has("median_ms_per_chunk") ? actual.get("median_ms_per_chunk").getAsDouble() : actAvgMs;
            double perfDeltaRatio = expMedMs > 0.001 ? (actMedMs - expMedMs) / expMedMs : 0.0;

            boolean blocksMatch = expBlocks.equals(actBlocks);
            boolean biomesMatch = expBiomes.equals(actBiomes);
            boolean perfOk = (perfDeltaRatio <= maxPerfRegressionFraction) || ((actMedMs - expMedMs) <= perfNoiseFloorMs);

            // If hashes are 100% identical but a transient OS/GC spike tripped the +5% perf gate,
            // re-sample this planet up to 2 times to separate real regressions from host jitter.
            for (int attempt = 0; attempt < 2 && !isAllowed && blocksMatch && biomesMatch && !perfOk; attempt++) {
                JsonObject retry = computePlanetFingerprint(dimLoc, seeds, minCx, minCz, gridSize, stage);
                double retryMedMs = retry.get("median_ms_per_chunk").getAsDouble();
                if (retryMedMs < actMedMs) {
                    actMedMs = retryMedMs;
                    actAvgMs = retry.get("avg_ms_per_chunk").getAsDouble();
                    perfDeltaRatio = expMedMs > 0.001 ? (actMedMs - expMedMs) / expMedMs : 0.0;
                    perfOk = (perfDeltaRatio <= maxPerfRegressionFraction) || ((actMedMs - expMedMs) <= perfNoiseFloorMs);
                }
            }

            JsonObject statusObj = new JsonObject();
            statusObj.addProperty("allowed_target", isAllowed);
            statusObj.addProperty("blocks_match", blocksMatch);
            statusObj.addProperty("biomes_match", biomesMatch);
            statusObj.addProperty("baseline_avg_ms", expAvgMs);
            statusObj.addProperty("actual_avg_ms", actAvgMs);
            statusObj.addProperty("perf_delta_pct", Math.round(perfDeltaRatio * 10000.0) / 100.0);
            statusObj.addProperty("perf_ok", perfOk);

            if (!isAllowed) {
                if (!blocksMatch || !biomesMatch || !perfOk) {
                    JsonObject v = new JsonObject();
                    v.addProperty("planet", planetId);
                    v.addProperty("blocks_match", blocksMatch);
                    v.addProperty("biomes_match", biomesMatch);
                    v.addProperty("perf_ok", perfOk);
                    v.addProperty("baseline_avg_ms", expAvgMs);
                    v.addProperty("actual_avg_ms", actAvgMs);
                    v.addProperty("perf_delta_pct", Math.round(perfDeltaRatio * 10000.0) / 100.0);
                    if (!blocksMatch || !biomesMatch) {
                        v.add("divergent_chunks", findDivergentChunks(
                                expected.getAsJsonObject("chunk_hashes"),
                                actual.getAsJsonObject("chunk_hashes")
                        ));
                    }
                    violations.add(v);
                } else {
                    matchedCount++;
                }
            } else {
                matchedCount++;
            }

            checkedPlanets.add(planetId, statusObj);
        }

        boolean passed = violations.isEmpty();
        report.addProperty("passed", passed);
        report.addProperty("planets_checked", planetIds.size());
        report.addProperty("planets_matched_or_allowed", matchedCount);
        report.addProperty("violation_count", violations.size());
        report.add("violations", violations);
        report.add("planets", checkedPlanets);

        if (reportFile != null) {
            Path parent = reportFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(reportFile, GSON.toJson(report), StandardCharsets.UTF_8);
        }
        return new VerificationOutcome(passed, report);
    }

    private JsonObject computePlanetFingerprint(
            ResourceLocation dim,
            List<Long> seeds,
            int minCx,
            int minCz,
            int gridSize,
            HeadlessWorldgenEngine.Stage stage
    ) {
        MessageDigest planetBlocksDigest = sha256();
        MessageDigest planetBiomesDigest = sha256();
        JsonObject chunkHashesObj = new JsonObject();

        List<Double> totalMs = new ArrayList<>();
        List<Double> biomesMs = new ArrayList<>();
        List<Double> noiseMs = new ArrayList<>();
        List<Double> surfaceMs = new ArrayList<>();
        List<Double> carversMs = new ArrayList<>();
        List<Double> featuresMs = new ArrayList<>();

        // Warmup this planet's density function DAG to avoid cold-JIT bias in ms/chunk
        if (!seeds.isEmpty()) {
            this.engine.generateGrid(dim, seeds.get(0), minCx, minCz, 1, 1, stage, null);
        }

        for (long seed : seeds) {
            List<HeadlessWorldgenEngine.GeneratedChunk> chunks = new ArrayList<>(
                    this.engine.generateGrid(dim, seed, minCx, minCz, gridSize, gridSize, stage, null)
            );
            chunks.sort(Comparator.comparingInt(HeadlessWorldgenEngine.GeneratedChunk::chunkZ)
                    .thenComparingInt(HeadlessWorldgenEngine.GeneratedChunk::chunkX));

            for (HeadlessWorldgenEngine.GeneratedChunk gc : chunks) {
                totalMs.add(gc.timings().totalMs());
                biomesMs.add(gc.timings().biomesMs());
                noiseMs.add(gc.timings().noiseMs());
                surfaceMs.add(gc.timings().surfaceMs());
                carversMs.add(gc.timings().carversMs());
                featuresMs.add(gc.timings().featuresMs());

                String chunkBlocksHash = hashChunkBlocks(gc.chunk(), gc.dimensionType().minY(), gc.dimensionType().height());
                String chunkBiomesHash = hashChunkBiomes(gc.chunk(), gc.dimensionType().minY(), gc.dimensionType().height());

                String key = seed + ":" + gc.chunkX() + "," + gc.chunkZ();
                updateUtf8(planetBlocksDigest, key + "=" + chunkBlocksHash + "\n");
                updateUtf8(planetBiomesDigest, key + "=" + chunkBiomesHash + "\n");

                JsonObject ch = new JsonObject();
                ch.addProperty("blocks", chunkBlocksHash.substring(0, 16));
                ch.addProperty("biomes", chunkBiomesHash.substring(0, 16));
                chunkHashesObj.add(key, ch);
            }
        }

        JsonObject obj = new JsonObject();
        obj.addProperty("blocks_sha256", HexFormat.of().formatHex(planetBlocksDigest.digest()));
        obj.addProperty("biomes_sha256", HexFormat.of().formatHex(planetBiomesDigest.digest()));
        obj.addProperty("avg_ms_per_chunk", round3(WorldgenOracle.mean(totalMs)));
        obj.addProperty("median_ms_per_chunk", round3(WorldgenOracle.percentile(totalMs, 0.50)));
        obj.addProperty("p95_ms_per_chunk", round3(WorldgenOracle.percentile(totalMs, 0.95)));

        JsonObject stages = new JsonObject();
        stages.addProperty("biomes_avg_ms", round3(WorldgenOracle.mean(biomesMs)));
        stages.addProperty("noise_avg_ms", round3(WorldgenOracle.mean(noiseMs)));
        stages.addProperty("surface_avg_ms", round3(WorldgenOracle.mean(surfaceMs)));
        stages.addProperty("carvers_avg_ms", round3(WorldgenOracle.mean(carversMs)));
        stages.addProperty("features_avg_ms", round3(WorldgenOracle.mean(featuresMs)));
        stages.addProperty("biomes_p95_ms", round3(WorldgenOracle.percentile(biomesMs, 0.95)));
        stages.addProperty("noise_p95_ms", round3(WorldgenOracle.percentile(noiseMs, 0.95)));
        stages.addProperty("surface_p95_ms", round3(WorldgenOracle.percentile(surfaceMs, 0.95)));
        stages.addProperty("carvers_p95_ms", round3(WorldgenOracle.percentile(carversMs, 0.95)));
        stages.addProperty("features_p95_ms", round3(WorldgenOracle.percentile(featuresMs, 0.95)));
        obj.add("stages_ms", stages);
        obj.add("chunk_hashes", chunkHashesObj);
        return obj;
    }

    private static String hashChunkBlocks(ProtoChunk chunk, int minY, int height) {
        MessageDigest md = sha256();
        LevelChunkSection[] sections = chunk.getSections();
        Map<BlockState, byte[]> stateBytesCache = new HashMap<>();

        for (int s = 0; s < sections.length; s++) {
            LevelChunkSection section = sections[s];
            if (section == null || section.hasOnlyAir()) {
                md.update((byte) 0);
                continue;
            }
            md.update((byte) 1);
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState st = section.getBlockState(x, y, z);
                        byte[] encoded = stateBytesCache.computeIfAbsent(st, key -> {
                            String id = BuiltInRegistries.BLOCK.getKey(key.getBlock()) + "|" + key + "\n";
                            return id.getBytes(StandardCharsets.UTF_8);
                        });
                        md.update(encoded);
                    }
                }
            }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    private static String hashChunkBiomes(ProtoChunk chunk, int minY, int height) {
        MessageDigest md = sha256();
        int baseQx = QuartPos.fromBlock(chunk.getPos().getMinBlockX());
        int baseQz = QuartPos.fromBlock(chunk.getPos().getMinBlockZ());
        int minQy = QuartPos.fromBlock(minY);
        int quartHeight = QuartPos.fromBlock(height);
        Map<String, byte[]> cache = new HashMap<>();

        for (int qy = 0; qy < quartHeight; qy++) {
            for (int qz = 0; qz < 4; qz++) {
                for (int qx = 0; qx < 4; qx++) {
                    String id = WorldgenOracle.biomeIdOf(chunk.getNoiseBiome(baseQx + qx, minQy + qy, baseQz + qz));
                    byte[] bytes = cache.computeIfAbsent(id, k -> (k + "\n").getBytes(StandardCharsets.UTF_8));
                    md.update(bytes);
                }
            }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    private static JsonArray findDivergentChunks(@Nullable JsonObject expChunks, @Nullable JsonObject actChunks) {
        JsonArray out = new JsonArray();
        if (expChunks == null || actChunks == null) {
            return out;
        }
        for (String key : expChunks.keySet()) {
            JsonObject e = expChunks.getAsJsonObject(key);
            JsonObject a = actChunks.getAsJsonObject(key);
            if (a == null
                    || !e.get("blocks").getAsString().equals(a.get("blocks").getAsString())
                    || !e.get("biomes").getAsString().equals(a.get("biomes").getAsString())) {
                JsonObject diff = new JsonObject();
                diff.addProperty("chunk_key", key);
                diff.addProperty("blocks_match", a != null && e.get("blocks").getAsString().equals(a.get("blocks").getAsString()));
                diff.addProperty("biomes_match", a != null && e.get("biomes").getAsString().equals(a.get("biomes").getAsString()));
                out.add(diff);
            }
        }
        return out;
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private static void updateUtf8(MessageDigest md, String s) {
        md.update(s.getBytes(StandardCharsets.UTF_8));
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    @SuppressWarnings("unused")
    private static BlockPos unusedRef() {
        return BlockPos.ZERO;
    }
}
