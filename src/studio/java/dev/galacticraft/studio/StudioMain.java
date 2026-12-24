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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.galacticraft.studio.ai.AiTerrainPackExporter;
import dev.galacticraft.studio.disaster.StubDisasterAdapter;
import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import dev.galacticraft.studio.engine.ProgressiveLodSampler;
import dev.galacticraft.studio.engine.SandboxDatapackLoader;
import dev.galacticraft.studio.engine.VoxelInspector;
import dev.galacticraft.studio.net.StudioHttpWsServer;
import dev.galacticraft.studio.oracle.CrossPlanetBaseline;
import dev.galacticraft.studio.oracle.WorldgenOracle;
import dev.galacticraft.studio.render.QaSheetRenderer;
import dev.galacticraft.studio.render.VoxelTextureBank;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Entry point for the headless Galacticraft 5 Worldgen Studio backend.
 * Supports {@code --mode=server} (local HTTP + WebSocket streaming) and {@code --mode=cli}
 * ({@code audit}, {@code baseline}, {@code verify-baseline}, {@code list-dims}).
 */
public final class StudioMain {
    private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private StudioMain() {
    }

    public static void main(String[] args) throws Exception {
        Map<String, String> opts = parseArgs(args);
        String mode = opts.getOrDefault("mode", "cli").toLowerCase(Locale.ROOT);
        Path workspaceRoot = SandboxDatapackLoader.resolveWorkspaceRoot(Path.of("").toAbsolutePath());
        @Nullable Path sandboxPath = opts.containsKey("sandbox") && !opts.get("sandbox").isBlank()
                ? Path.of(opts.get("sandbox"))
                : null;

        try (HeadlessWorldgenEngine engine = new HeadlessWorldgenEngine(workspaceRoot, sandboxPath)) {
            if ("server".equals(mode)) {
                String host = opts.getOrDefault("host", "127.0.0.1");
                int port = Integer.parseInt(opts.getOrDefault("port", "8765"));
                VoxelInspector inspector = new VoxelInspector(engine);
                StubDisasterAdapter disasterAdapter = new StubDisasterAdapter();
                try (StudioHttpWsServer server = new StudioHttpWsServer(engine, inspector, disasterAdapter, host, port)) {
                    Runtime.getRuntime().addShutdownHook(new Thread(server::close));
                    server.start();
                }
                return;
            }

            if (!"cli".equals(mode)) {
                System.err.println("Unknown --mode=" + mode + " (expected 'server' or 'cli')");
                System.exit(1);
            }

            String action = opts.getOrDefault("action", "audit").toLowerCase(Locale.ROOT);
            int exitCode = switch (action) {
                case "list-dims" -> runListDims(engine);
                case "audit" -> runAudit(engine, workspaceRoot, opts);
                case "ai-pack" -> runAiPack(engine, workspaceRoot, opts);
                case "baseline" -> runBaseline(engine, workspaceRoot, opts);
                case "verify-baseline" -> runVerifyBaseline(engine, workspaceRoot, opts);
                default -> {
                    System.err.println("Unknown --action=" + action + " (expected audit|ai-pack|baseline|verify-baseline|list-dims)");
                    yield 1;
                }
            };
            if (exitCode != 0) {
                System.exit(exitCode);
            }
        }
    }

    private static int runListDims(HeadlessWorldgenEngine engine) {
        System.out.println("Registered dimensions (" + engine.listDimensions().size() + "):");
        for (ResourceLocation id : engine.listDimensions()) {
            System.out.println("  - " + id);
        }
        return 0;
    }

    private static int runAudit(HeadlessWorldgenEngine engine, Path workspaceRoot, Map<String, String> opts) throws Exception {
        ResourceLocation dim = ResourceLocation.parse(opts.getOrDefault("dim", "galacticraft:moon"));
        List<Long> seeds = parseSeeds(opts.getOrDefault("seeds", "101,202,303"));
        int gridSize = Integer.parseInt(opts.getOrDefault("grid", "8"));
        HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(opts.getOrDefault("stage", "CARVERS"));
        double maxDom = Double.parseDouble(opts.getOrDefault("max-dominance", "0.70"));
        double maxP95 = Double.parseDouble(opts.getOrDefault("max-p95-ms", "50.0"));
        boolean renderQa = opts.containsKey("render-qa");
        boolean runAiPack = opts.containsKey("ai-pack");

        Path outDir = resolveOutDir(workspaceRoot, opts.get("out"), dim);
        Files.createDirectories(outDir);

        WorldgenOracle oracle = new WorldgenOracle(engine);
        long t0 = System.nanoTime();
        WorldgenOracle.AuditOutcome outcome = oracle.runAudit(new WorldgenOracle.AuditOptions(
                dim, seeds, gridSize, stage, maxDom, maxP95, null
        ));
        double wallSec = (System.nanoTime() - t0) / 1_000_000_000.0;

        JsonObject report = outcome.reportJson();
        boolean auditPassed = outcome.passed();
        List<WorldgenOracle.DefectLocation> defectLocations = outcome.defectLocations();
        report.addProperty("wall_seconds", Math.round(wallSec * 1000.0) / 1000.0);

        if (renderQa) {
            double avgMs = report.getAsJsonObject("performance").get("avg_ms_per_chunk").getAsDouble();
            double p95Ms = report.getAsJsonObject("performance").get("p95_ms_per_chunk").getAsDouble();
            JsonArray qaFiles = new JsonArray();
            for (int i = 0; i < outcome.seedGrids().size(); i++) {
                WorldgenOracle.SeedGridResult sg = outcome.seedGrids().get(i);
                Path pngPath = (i == 0)
                        ? outDir.resolve("qa_sheet.png")
                        : outDir.resolve("qa_sheet_seed_" + sg.seed() + ".png");
                long rt0 = System.nanoTime();
                QaSheetRenderer.render(sg, dim.toString(), stage.name(), avgMs, p95Ms, auditPassed, pngPath);
                double renderMs = (System.nanoTime() - rt0) / 1_000_000.0;
                qaFiles.add(pngPath.toAbsolutePath().toString());
                System.out.printf("Rendered QA sheet %s in %.1f ms%n", pngPath, renderMs);
            }
            report.add("qa_sheets", qaFiles);
        }

        // Release audit seedGrids ProtoChunks before launching Tier 1-3 AI Pack to keep peak heap bounded!
        outcome = null;

        if (runAiPack) {
            String seedMode = opts.getOrDefault("ai-pack-seeds", "1").trim().toLowerCase(Locale.ROOT);
            List<Long> aiSeeds = "all".equals(seedMode) ? seeds : List.of(seeds.get(0));
            HeadlessWorldgenEngine.Stage aiStage = HeadlessWorldgenEngine.Stage.parse(opts.getOrDefault("ai-stage", "FEATURES"));
            int macroChunks = Integer.parseInt(opts.getOrDefault("macro-chunks", "512"));
            int poiCount = Integer.parseInt(opts.getOrDefault("pois", "6"));
            int poiGrid = Integer.parseInt(opts.getOrDefault("poi-grid", "7"));
            int camsPerPoi = Integer.parseInt(opts.getOrDefault("cams", "6"));
            boolean skipMacro = opts.containsKey("skip-macro");
            @Nullable String explicitCoords = opts.get("coords");
            @Nullable Path poiFile = opts.containsKey("poi-file") ? resolvePath(workspaceRoot, opts.get("poi-file")) : null;

            VoxelTextureBank texBank = VoxelTextureBank.build(engine.loader().modRoot());
            ProgressiveLodSampler lodSampler = new ProgressiveLodSampler(engine);
            JsonArray aiPackReports = new JsonArray();
            for (int i = 0; i < aiSeeds.size(); i++) {
                long s = aiSeeds.get(i);
                Path packOut = aiSeeds.size() == 1
                        ? outDir.resolve("ai_pack")
                        : outDir.resolve("ai_pack").resolve("seed_" + s);
                AiTerrainPackExporter.ExportResult res = AiTerrainPackExporter.export(
                        engine, lodSampler, texBank,
                        new AiTerrainPackExporter.Options(
                                dim, s, aiStage, macroChunks, poiCount, poiGrid, camsPerPoi,
                                skipMacro, explicitCoords, poiFile, defectLocations, packOut
                        ),
                        engine.cliVolumePool()
                );
                aiPackReports.add(res.reportPath().toAbsolutePath().toString());
                System.out.printf("AI Terrain Pack (seed=%d) exported to %s in %.0f ms (%d POI sheets)%n",
                        s, packOut.toAbsolutePath(), res.totalWallMs(), res.poiSheetPaths().size());
            }
            report.add("ai_packs", aiPackReports);
        }

        Path reportPath = outDir.resolve("report.json");
        Files.writeString(reportPath, PRETTY_GSON.toJson(report), StandardCharsets.UTF_8);

        JsonObject perf = report.getAsJsonObject("performance");
        JsonObject summary = report.getAsJsonObject("summary");
        System.out.printf("Audit complete for %s (%d seeds x %dx%d chunks, %.2fs): avg=%.2fms p95=%.2fms hard_gate=%s dead_biomes=%d leaks=%d dag_errors=%d%n",
                dim, seeds.size(), gridSize, gridSize, wallSec,
                perf.get("avg_ms_per_chunk").getAsDouble(),
                perf.get("p95_ms_per_chunk").getAsDouble(),
                auditPassed ? "PASS" : "FAIL",
                summary.get("dead_biome_count").getAsInt(),
                summary.get("subterranean_leak_count").getAsInt(),
                summary.get("dag_error_count").getAsInt());
        System.out.println("Report written to: " + reportPath.toAbsolutePath());

        boolean failOnGate = opts.containsKey("strict");
        return (failOnGate && !auditPassed) ? 2 : 0;
    }

    private static int runAiPack(HeadlessWorldgenEngine engine, Path workspaceRoot, Map<String, String> opts) throws Exception {
        ResourceLocation dim = ResourceLocation.parse(opts.getOrDefault("dim", "galacticraft:moon"));
        String seedRaw = opts.containsKey("seed") ? opts.get("seed") : opts.getOrDefault("seeds", "101");
        List<Long> seeds = parseSeeds(seedRaw);
        HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(opts.getOrDefault("stage", "FEATURES"));
        int macroChunks = Integer.parseInt(opts.getOrDefault("macro-chunks", "512"));
        int poiCount = Integer.parseInt(opts.getOrDefault("pois", "6"));
        int poiGrid = Integer.parseInt(opts.getOrDefault("poi-grid", "7"));
        int camsPerPoi = Integer.parseInt(opts.getOrDefault("cams", "6"));
        boolean skipMacro = opts.containsKey("skip-macro");
        @Nullable String explicitCoords = opts.get("coords");
        @Nullable Path poiFile = opts.containsKey("poi-file") ? resolvePath(workspaceRoot, opts.get("poi-file")) : null;

        Path baseOut = opts.containsKey("out")
                ? resolvePath(workspaceRoot, opts.get("out"))
                : workspaceRoot.resolve("tools/worldgen-studio/runs").resolve(
                        "ai_pack_" + dim.getPath() + "_" + DateTimeFormatter.ISO_INSTANT.format(Instant.now()).replace(":", "-"));
        Files.createDirectories(baseOut);

        VoxelTextureBank texBank = VoxelTextureBank.build(engine.loader().modRoot());
        ProgressiveLodSampler lodSampler = new ProgressiveLodSampler(engine);

        for (long s : seeds) {
            Path seedOut = seeds.size() == 1 ? baseOut : baseOut.resolve("seed_" + s);
            AiTerrainPackExporter.ExportResult res = AiTerrainPackExporter.export(
                    engine, lodSampler, texBank,
                    new AiTerrainPackExporter.Options(
                            dim, s, stage, macroChunks, poiCount, poiGrid, camsPerPoi,
                            skipMacro, explicitCoords, poiFile, List.of(), seedOut
                    ),
                    engine.cliVolumePool()
            );
            System.out.printf("AI Terrain Pack complete for %s (seed=%d, stage=%s) in %.0f ms -> %s (%d POI sheets)%n",
                    dim, s, stage, res.totalWallMs(), seedOut.toAbsolutePath(), res.poiSheetPaths().size());
        }
        return 0;
    }

    private static int runBaseline(HeadlessWorldgenEngine engine, Path workspaceRoot, Map<String, String> opts) throws Exception {
        List<Long> seeds = parseSeeds(opts.getOrDefault("seeds", "101,202,303"));
        int gridSize = Integer.parseInt(opts.getOrDefault("grid", "2"));
        HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(opts.getOrDefault("stage", "CARVERS"));
        String outRaw = opts.getOrDefault("out", "tools/worldgen-studio/baselines/baseline_manifest.json");
        Path outPath = resolvePath(workspaceRoot, outRaw);

        List<ResourceLocation> dims;
        String dimsOpt = opts.getOrDefault("dims", "galacticraft");
        if ("galacticraft".equalsIgnoreCase(dimsOpt) || "all".equalsIgnoreCase(dimsOpt)) {
            dims = engine.listGalacticraftDimensions();
        } else {
            dims = new ArrayList<>();
            for (String token : dimsOpt.split(",")) {
                if (!token.isBlank()) {
                    dims.add(ResourceLocation.parse(token.trim()));
                }
            }
        }

        System.out.printf("Generating cross-planet baseline for %d GC5 dimensions (%d seeds x %dx%d chunks, stage=%s)...%n",
                dims.size(), seeds.size(), gridSize, gridSize, stage);
        long t0 = System.nanoTime();
        CrossPlanetBaseline baseline = new CrossPlanetBaseline(engine);
        baseline.generateBaseline(dims, seeds, gridSize, stage, outPath);
        double sec = (System.nanoTime() - t0) / 1_000_000_000.0;
        System.out.printf("Baseline manifest written to %s (%.2fs)%n", outPath.toAbsolutePath(), sec);
        return 0;
    }

    private static int runVerifyBaseline(HeadlessWorldgenEngine engine, Path workspaceRoot, Map<String, String> opts) throws Exception {
        String baseRaw = opts.getOrDefault("baseline", "tools/worldgen-studio/baselines/baseline_manifest.json");
        Path baselinePath = resolvePath(workspaceRoot, baseRaw);
        if (!Files.isRegularFile(baselinePath)) {
            System.err.println("Baseline manifest not found: " + baselinePath.toAbsolutePath());
            return 1;
        }

        Set<String> allowed = new HashSet<>();
        String allowedRaw = opts.getOrDefault("allowed-targets", "");
        for (String token : allowedRaw.split(",")) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty() && !"none".equalsIgnoreCase(trimmed) && !"sandbox-only".equalsIgnoreCase(trimmed)) {
                allowed.add(trimmed);
            }
        }

        double maxPerfReg = Double.parseDouble(opts.getOrDefault("max-perf-regression", "0.05"));
        double perfFloorMs = Double.parseDouble(opts.getOrDefault("perf-noise-floor-ms", "2.5"));
        @Nullable Path reportPath = opts.containsKey("report") ? resolvePath(workspaceRoot, opts.get("report")) : null;

        CrossPlanetBaseline verifier = new CrossPlanetBaseline(engine);
        long t0 = System.nanoTime();
        CrossPlanetBaseline.VerificationOutcome outcome = verifier.verifyBaseline(
                baselinePath, allowed, maxPerfReg, perfFloorMs, reportPath
        );
        double sec = (System.nanoTime() - t0) / 1_000_000_000.0;

        JsonObject rep = outcome.reportJson();
        System.out.printf("Cross-planet baseline verification %s (%d/%d planets matched/allowed, %d violations, %.2fs)%n",
                outcome.passed() ? "PASSED" : "FAILED",
                rep.get("planets_matched_or_allowed").getAsInt(),
                rep.get("planets_checked").getAsInt(),
                rep.get("violation_count").getAsInt(),
                sec);
        if (!outcome.passed()) {
            System.err.println("Violations:\n" + PRETTY_GSON.toJson(rep.getAsJsonArray("violations")));
            return 2;
        }
        return 0;
    }

    private static Path resolveOutDir(Path workspaceRoot, @Nullable String outOpt, ResourceLocation dim) {
        if (outOpt != null && !outOpt.isBlank()) {
            return resolvePath(workspaceRoot, outOpt);
        }
        String stamp = DateTimeFormatter.ISO_INSTANT.format(Instant.now()).replace(":", "-");
        return workspaceRoot.resolve("tools/worldgen-studio/runs")
                .resolve("audit_" + dim.getPath() + "_" + stamp);
    }

    private static Path resolvePath(Path workspaceRoot, String raw) {
        Path p = Path.of(raw);
        return p.isAbsolute() ? p.normalize() : workspaceRoot.resolve(p).normalize();
    }

    private static List<Long> parseSeeds(String csv) {
        List<Long> seeds = new ArrayList<>();
        for (String token : csv.split(",")) {
            if (!token.isBlank()) {
                seeds.add(Long.parseLong(token.trim()));
            }
        }
        if (seeds.isEmpty()) {
            seeds.add(101L);
            seeds.add(202L);
            seeds.add(303L);
        }
        return seeds;
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                continue;
            }
            String body = arg.substring(2);
            int eq = body.indexOf('=');
            if (eq >= 0) {
                map.put(body.substring(0, eq), body.substring(eq + 1));
            } else if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                map.put(body, args[++i]);
            } else {
                map.put(body, "true");
            }
        }
        return map;
    }
}
