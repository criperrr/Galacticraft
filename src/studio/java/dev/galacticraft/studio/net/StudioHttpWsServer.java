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

package dev.galacticraft.studio.net;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.studio.ai.AiTerrainPackExporter;
import dev.galacticraft.studio.ai.PlanetaryMacroScanner;
import dev.galacticraft.studio.ai.PoiScanner;
import dev.galacticraft.studio.ai.VoxelCameraRenderer;
import dev.galacticraft.studio.ai.VoxelVolume;
import dev.galacticraft.studio.disaster.StudioDisasterAdapter;
import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import dev.galacticraft.studio.engine.MacroTerrainSampler;
import dev.galacticraft.studio.engine.ProgressiveLodSampler;
import dev.galacticraft.studio.engine.SandboxDatapackLoader;
import dev.galacticraft.studio.engine.VoxelInspector;
import dev.galacticraft.studio.render.BlockTextureAtlas;
import dev.galacticraft.studio.render.FastPngEncoder;
import dev.galacticraft.studio.render.VoxelTextureBank;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

/**
 * Zero-dependency, single-port local HTTP + RFC 6455 WebSocket server using Java 21 virtual threads.
 * Exposes REST endpoints ({@code /api/*}) and binary chunk streaming ({@code /ws}) on localhost.
 */
public final class StudioHttpWsServer implements AutoCloseable {
    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private final HeadlessWorldgenEngine engine;
    private final VoxelInspector inspector;
    private final StudioDisasterAdapter disasterAdapter;
    private final BlockTextureAtlas textureAtlas;
    private final VoxelTextureBank voxelTextureBank;
    private final MacroTerrainSampler macroSampler;
    private final ProgressiveLodSampler lodSampler;
    private final String host;
    private final int port;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final ExecutorService lodPool = Executors.newFixedThreadPool(
            Math.max(4, Math.min(14, Math.max(4, Runtime.getRuntime().availableProcessors() - 2))),
            r -> {
                Thread t = new Thread(r, "gc5-studio-lod");
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY);
                return t;
            }
    );
    private final ExecutorService renderPool = Executors.newFixedThreadPool(
            Math.max(4, Math.min(12, Math.max(4, Runtime.getRuntime().availableProcessors() - 2))),
            r -> {
                Thread t = new Thread(r, "gc5-studio-render");
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY);
                return t;
            }
    );
    private final Semaphore aiVolumePermits = new Semaphore(2);
    private final Semaphore aiPackPermits = new Semaphore(1);
    private final Map<AiMacroKey, CompletableFuture<PlanetaryMacroScanner.MacroField>> aiMacroCache =
            java.util.Collections.synchronizedMap(new LinkedHashMap<>(4, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<AiMacroKey, CompletableFuture<PlanetaryMacroScanner.MacroField>> eldest) {
                    return size() > 2;
                }
            });
    private final Map<AiVolumeKey, CompletableFuture<VoxelVolume>> aiVolumeCache =
            java.util.Collections.synchronizedMap(new LinkedHashMap<>(8, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<AiVolumeKey, CompletableFuture<VoxelVolume>> eldest) {
                    return size() > 4;
                }
            });

    private record AiMacroKey(ResourceLocation dimId, long seed, int macroChunks, long reloadGen) {
    }

    private record AiVolumeKey(
            ResourceLocation dimId, long seed, int centerCx, int centerCz, int radius,
            HeadlessWorldgenEngine.Stage stage, long reloadGen
    ) {
    }
    private volatile boolean running = false;
    private @Nullable ServerSocket serverSocket;

    public StudioHttpWsServer(
            HeadlessWorldgenEngine engine,
            VoxelInspector inspector,
            StudioDisasterAdapter disasterAdapter,
            String host,
            int port
    ) {
        this.engine = engine;
        this.inspector = inspector;
        this.disasterAdapter = disasterAdapter;
        this.textureAtlas = BlockTextureAtlas.build(engine.loader().modRoot());
        this.voxelTextureBank = VoxelTextureBank.build(engine.loader().modRoot());
        this.macroSampler = new MacroTerrainSampler(engine);
        this.lodSampler = new ProgressiveLodSampler(engine);
        this.host = host;
        this.port = port;
    }

    public void start() throws IOException {
        this.serverSocket = new ServerSocket(this.port, 64, InetAddress.getByName(this.host));
        this.running = true;
        System.out.printf("GC5 Worldgen Studio server listening on http://%s:%d (WebSocket ws://%s:%d/ws)%n",
                this.host, this.port, this.host, this.port);
        System.out.printf("Loaded %d dimensions (reload #%d, sandbox=%s)%n",
                this.engine.listDimensions().size(),
                this.engine.context().reloadGeneration(),
                this.engine.context().sandboxDatapackRoot());

        while (this.running) {
            try {
                Socket client = this.serverSocket.accept();
                this.executor.submit(() -> handleConnection(client));
            } catch (IOException ex) {
                if (this.running) {
                    System.err.println("Accept error: " + ex.getMessage());
                }
            }
        }
    }

    private void handleConnection(Socket socket) {
        try (socket) {
            socket.setTcpNoDelay(true);
            BufferedInputStream in = new BufferedInputStream(socket.getInputStream());
            OutputStream out = socket.getOutputStream();

            String requestLine = readAsciiLine(in);
            if (requestLine == null || requestLine.isBlank()) {
                return;
            }
            String[] parts = requestLine.split(" ");
            if (parts.length < 2) {
                return;
            }
            String method = parts[0].toUpperCase(Locale.ROOT);
            String rawTarget = parts[1];

            Map<String, String> headers = new HashMap<>();
            String line;
            while ((line = readAsciiLine(in)) != null && !line.isEmpty()) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    headers.put(line.substring(0, colon).trim().toLowerCase(Locale.ROOT), line.substring(colon + 1).trim());
                }
            }

            if ("websocket".equalsIgnoreCase(headers.get("upgrade"))) {
                handleWebSocket(in, out, headers);
                return;
            }

            if ("OPTIONS".equals(method)) {
                writeHttpResponse(out, 204, "No Content", "text/plain", new byte[0]);
                return;
            }

            byte[] body = new byte[0];
            int contentLen = Integer.parseInt(headers.getOrDefault("content-length", "0"));
            if (contentLen > 0 && contentLen < 4_000_000) {
                body = in.readNBytes(contentLen);
            }

            String path = rawTarget;
            String query = "";
            int qIdx = rawTarget.indexOf('?');
            if (qIdx >= 0) {
                path = rawTarget.substring(0, qIdx);
                query = rawTarget.substring(qIdx + 1);
            }
            Map<String, String> params = parseQuery(query);
            routeHttp(method, path, params, body, out);
        } catch (Exception ex) {
            // Connection closed or malformed request
        }
    }

    private void routeHttp(
            String method,
            String path,
            Map<String, String> params,
            byte[] body,
            OutputStream out
    ) throws IOException {
        try {
            if ("GET".equals(method) && "/api/health".equals(path)) {
                JsonObject res = new JsonObject();
                res.addProperty("status", "ok");
                res.addProperty("reload_generation", this.engine.context().reloadGeneration());
                res.addProperty("loaded_at", this.engine.context().loadedAtIso());
                res.addProperty("dimension_count", this.engine.listDimensions().size());
                Path sb = this.engine.context().sandboxDatapackRoot();
                res.addProperty("sandbox", sb != null ? sb.toString() : "");
                writeJson(out, 200, res);
                return;
            }

            if ("GET".equals(method) && "/api/dimensions".equals(path)) {
                JsonObject res = new JsonObject();
                JsonArray dims = new JsonArray();
                for (ResourceLocation id : this.engine.listDimensions()) {
                    dims.add(id.toString());
                }
                res.add("dimensions", dims);
                JsonArray sandboxes = new JsonArray();
                for (String s : discoverSandboxes()) {
                    sandboxes.add(s);
                }
                res.add("sandboxes", sandboxes);
                Path activeSb = this.engine.context().sandboxDatapackRoot();
                res.addProperty("active_sandbox", activeSb != null ? activeSb.toString() : "");
                res.addProperty("reload_generation", this.engine.context().reloadGeneration());
                writeJson(out, 200, res);
                return;
            }

            if ("GET".equals(method) && "/api/inspect".equals(path)) {
                ResourceLocation dim = ResourceLocation.parse(params.getOrDefault("dim", "galacticraft:moon"));
                long seed = Long.parseLong(params.getOrDefault("seed", "101"));
                int x = Integer.parseInt(params.getOrDefault("x", "0"));
                int y = Integer.parseInt(params.getOrDefault("y", "80"));
                int z = Integer.parseInt(params.getOrDefault("z", "0"));
                HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(params.getOrDefault("stage", "CARVERS"));
                VoxelInspector.InspectionResult r = this.inspector.inspect(dim, seed, x, y, z, stage);
                writeJson(out, 200, GSON.toJsonTree(r));
                return;
            }

            if ("GET".equals(method) && "/api/atlas.png".equals(path)) {
                writeHttpResponse(out, 200, "OK", "image/png", this.textureAtlas.pngBytes());
                return;
            }

            if ("GET".equals(method) && "/api/atlas.json".equals(path)) {
                writeHttpResponse(out, 200, "OK", "application/json; charset=utf-8", this.textureAtlas.metaJsonBytes());
                return;
            }

            if ("GET".equals(method) && "/api/macro".equals(path)) {
                ResourceLocation dim = ResourceLocation.parse(params.getOrDefault("dim", "galacticraft:moon"));
                long seed = Long.parseLong(params.getOrDefault("seed", "101"));
                int centerX = Integer.parseInt(params.getOrDefault("centerX", "0"));
                int centerZ = Integer.parseInt(params.getOrDefault("centerZ", "0"));
                int chunks = Integer.parseInt(params.getOrDefault("chunks", "512"));
                int res = Integer.parseInt(params.getOrDefault("res", "320"));
                byte[] bin = this.macroSampler.sampleMacro(dim, seed, centerX, centerZ, chunks, res);
                writeHttpResponse(out, 200, "OK", "application/octet-stream", bin);
                return;
            }

            if ("GET".equals(method) && "/api/chunk".equals(path)) {
                ResourceLocation dim = ResourceLocation.parse(params.getOrDefault("dim", "galacticraft:moon"));
                long seed = Long.parseLong(params.getOrDefault("seed", "101"));
                int cx = Integer.parseInt(params.getOrDefault("cx", "0"));
                int cz = Integer.parseInt(params.getOrDefault("cz", "0"));
                HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(params.getOrDefault("stage", "CARVERS"));
                HeadlessWorldgenEngine.GeneratedChunk gc = this.engine.getOrGenerateChunk(dim, seed, cx, cz, stage);
                byte[] bin = ChunkBinaryCodec.encode(gc, this.textureAtlas);
                writeHttpResponse(out, 200, "OK", "application/octet-stream", bin);
                return;
            }

            if ("POST".equals(method) && "/api/reload".equals(path)) {
                Path nextSandbox = this.engine.context().sandboxDatapackRoot();
                if (body.length > 0) {
                    JsonObject req = JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (req.has("sandbox")) {
                        String raw = req.get("sandbox").getAsString().trim();
                        nextSandbox = raw.isEmpty() ? null : Path.of(raw);
                    }
                }
                long t0 = System.nanoTime();
                SandboxDatapackLoader.LoadedContext loaded = this.engine.reload(nextSandbox);
                this.lodSampler.clearCache();
                this.aiMacroCache.clear();
                this.aiVolumeCache.clear();
                double reloadMs = (System.nanoTime() - t0) / 1_000_000.0;
                JsonObject res = new JsonObject();
                res.addProperty("status", "reloaded");
                res.addProperty("reload_generation", loaded.reloadGeneration());
                res.addProperty("reload_ms", Math.round(reloadMs * 100.0) / 100.0);
                res.addProperty("dimension_count", loaded.dimensionIds().size());
                res.addProperty("active_sandbox", loaded.sandboxDatapackRoot() != null ? loaded.sandboxDatapackRoot().toString() : "");
                JsonArray dims = new JsonArray();
                loaded.dimensionIds().forEach(d -> dims.add(d.toString()));
                res.add("dimensions", dims);
                writeJson(out, 200, res);
                return;
            }

            if ("GET".equals(method) && "/api/ai/pois".equals(path)) {
                ResourceLocation dim = ResourceLocation.parse(params.getOrDefault("dim", "galacticraft:moon"));
                long seed = Long.parseLong(params.getOrDefault("seed", "101"));
                int macroChunks = Math.max(128, Math.min(512, Integer.parseInt(params.getOrDefault("macroChunks", "512"))));
                int poiCount = Math.max(1, Math.min(8, Integer.parseInt(params.getOrDefault("pois", "6"))));
                int camsPerPoi = Integer.parseInt(params.getOrDefault("cams", "6")) >= 8 ? 8 : 6;
                PlanetaryMacroScanner.MacroField macro = getOrComputeAiMacro(dim, seed, macroChunks);
                List<PoiScanner.Poi> pois = PoiScanner.selectPois(macro, List.of(), poiCount, seed);

                JsonObject res = new JsonObject();
                res.addProperty("dimension", dim.toString());
                res.addProperty("seed", seed);
                res.addProperty("span_chunks", macro.gridRes() - 1);
                res.addProperty("span_blocks", macro.spanBlocks());
                res.addProperty("scan_ms", Math.round(macro.totalMs() * 100.0) / 100.0);
                var st = macro.stats();
                JsonObject mStats = new JsonObject();
                mStats.addProperty("min_y", st.minObservedY());
                mStats.addProperty("max_y", st.maxObservedY());
                mStats.addProperty("p50_y", st.p50Y());
                mStats.addProperty("p99_y", st.p99Y());
                mStats.addProperty("land_fraction", st.landFraction());
                mStats.addProperty("p95_slope", st.p95Slope());
                mStats.addProperty("tiling_peak", st.tiling().peakAutocorrelation());
                res.add("macro_stats", mStats);

                JsonArray poisArr = new JsonArray();
                for (PoiScanner.Poi p : pois) {
                    JsonObject pObj = new JsonObject();
                    pObj.addProperty("index", p.index());
                    pObj.addProperty("id", p.id());
                    pObj.addProperty("kind", p.kind());
                    pObj.addProperty("title", p.title());
                    pObj.addProperty("x", p.x());
                    pObj.addProperty("y", p.y());
                    pObj.addProperty("z", p.z());
                    pObj.addProperty("biome", p.biomeId());
                    pObj.addProperty("metric", p.metricValue());
                    JsonArray camsArr = new JsonArray();
                    for (PoiScanner.CameraSpec cs : buildPreviewCamerasForPoi(p, camsPerPoi)) {
                        camsArr.add(AiTerrainPackExporter.serializeCameraSpec(cs));
                    }
                    pObj.add("cameras", camsArr);
                    poisArr.add(pObj);
                }
                res.add("pois", poisArr);
                writeJson(out, 200, res);
                return;
            }

            if ("GET".equals(method) && "/api/ai/camera.png".equals(path)) {
                ResourceLocation dim = ResourceLocation.parse(params.getOrDefault("dim", "galacticraft:moon"));
                long seed = Long.parseLong(params.getOrDefault("seed", "101"));
                float px = Float.parseFloat(params.getOrDefault("px", "40"));
                float py = Float.parseFloat(params.getOrDefault("py", "110"));
                float pz = Float.parseFloat(params.getOrDefault("pz", "40"));
                float tx = Float.parseFloat(params.getOrDefault("tx", "0"));
                float ty = Float.parseFloat(params.getOrDefault("ty", "72"));
                float tz = Float.parseFloat(params.getOrDefault("tz", "0"));
                float fov = Math.max(20.0F, Math.min(120.0F, Float.parseFloat(params.getOrDefault("fov", "56"))));
                int w = Math.max(64, Math.min(1920, Integer.parseInt(params.getOrDefault("w", "640"))));
                int h = Math.max(64, Math.min(1920, Integer.parseInt(params.getOrDefault("h", "640"))));
                String camMode = params.getOrDefault("mode", "textured");
                HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(params.getOrDefault("stage", "FEATURES"));

                int targetCx = ((int) Math.floor(tx)) >> 4;
                int targetCz = ((int) Math.floor(tz)) >> 4;
                VoxelVolume vol = getOrComputeAiVolume(dim, seed, targetCx, targetCz, 3, stage);
                PlanetaryMacroScanner.MacroField macro = findCachedAiMacro(dim, seed);

                PoiScanner.CameraSpec cam = new PoiScanner.CameraSpec("api_cam", "API Camera", px, py, pz, tx, ty, tz, fov, camMode);
                PoiScanner.Poi poi = new PoiScanner.Poi(1, "api_poi", "api", "API", Math.round(tx), Math.round(ty), Math.round(tz), "unknown:biome", 0, null);
                java.awt.image.BufferedImage img = VoxelCameraRenderer.renderSingleCamera(
                        w, h, cam, poi, vol, this.voxelTextureBank, macro, this.renderPool
                );
                byte[] png = FastPngEncoder.encodeToBytes(img);
                writeHttpResponse(out, 200, "OK", "image/png", png);
                return;
            }

            if ("POST".equals(method) && "/api/ai/pack".equals(path)) {
                if (!this.aiPackPermits.tryAcquire()) {
                    JsonObject busy = new JsonObject();
                    busy.addProperty("error", "An AI Terrain Pack export is already running; wait for completion.");
                    writeJson(out, 429, busy);
                    return;
                }
                try {
                    JsonObject req = body.length > 0
                            ? JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject()
                            : new JsonObject();
                    ResourceLocation dim = ResourceLocation.parse(req.has("dim") ? req.get("dim").getAsString() : "galacticraft:moon");
                    long seed = req.has("seed") ? req.get("seed").getAsLong() : 101L;
                    HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(req.has("stage") ? req.get("stage").getAsString() : "FEATURES");
                    int macroChunks = req.has("macroChunks") ? Math.max(128, Math.min(512, req.get("macroChunks").getAsInt())) : 512;
                    int poiCount = req.has("pois") ? Math.max(1, Math.min(8, req.get("pois").getAsInt())) : 6;
                    int camsPerPoi = req.has("cams") && req.get("cams").getAsInt() >= 8 ? 8 : 6;
                    String stamp = java.time.format.DateTimeFormatter.ISO_INSTANT.format(java.time.Instant.now()).replace(":", "-");
                    String runId = "ai_pack_" + dim.getPath() + "_" + stamp;
                    Path outDir = this.engine.loader().workspaceRoot().resolve("tools/worldgen-studio/runs").resolve(runId);

                    AiTerrainPackExporter.ExportResult res = AiTerrainPackExporter.export(
                            this.engine, this.lodSampler, this.voxelTextureBank,
                            new AiTerrainPackExporter.Options(
                                    dim, seed, stage, macroChunks, poiCount, 7, camsPerPoi,
                                    false, null, null, List.of(), outDir
                            ),
                            this.renderPool
                    );
                    JsonObject resp = new JsonObject();
                    resp.addProperty("status", "ok");
                    resp.addProperty("run_id", runId);
                    resp.addProperty("total_wall_ms", Math.round(res.totalWallMs() * 100.0) / 100.0);
                    JsonArray files = new JsonArray();
                    if (res.macroAtlasPath() != null) {
                        files.add(res.macroAtlasPath().getFileName().toString());
                    }
                    for (Path p : res.poiSheetPaths()) {
                        files.add(p.getFileName().toString());
                    }
                    files.add(res.reportPath().getFileName().toString());
                    files.add(res.camerasLockPath().getFileName().toString());
                    resp.add("files", files);
                    resp.add("report", res.reportJson());
                    writeJson(out, 200, resp);
                } finally {
                    this.aiPackPermits.release();
                }
                return;
            }

            if ("GET".equals(method) && "/api/ai/file".equals(path)) {
                String run = params.getOrDefault("run", "").trim();
                String file = params.getOrDefault("file", "").trim();
                if (run.isEmpty() || file.isEmpty() || run.contains("..") || file.contains("..")) {
                    writeJson(out, 400, errorJson("Invalid run or file parameter"));
                    return;
                }
                String lowerFile = file.toLowerCase(Locale.ROOT);
                if (!lowerFile.endsWith(".png") && !lowerFile.endsWith(".json")) {
                    writeJson(out, 403, errorJson("Only .png and .json artifacts may be served"));
                    return;
                }
                Path runsRoot = this.engine.loader().workspaceRoot().resolve("tools/worldgen-studio/runs").toAbsolutePath().normalize();
                if (!Files.isDirectory(runsRoot)) {
                    writeJson(out, 404, errorJson("Runs directory does not exist"));
                    return;
                }
                Path target = runsRoot.resolve(run).resolve(file).toAbsolutePath().normalize();
                if (!Files.isRegularFile(target)) {
                    writeJson(out, 404, errorJson("Artifact not found"));
                    return;
                }
                Path realRoot = runsRoot.toRealPath();
                Path realTarget = target.toRealPath();
                if (!realTarget.startsWith(realRoot)) {
                    writeJson(out, 403, errorJson("Path traversal blocked"));
                    return;
                }
                String contentType = lowerFile.endsWith(".png") ? "image/png" : "application/json; charset=utf-8";
                writeHttpResponse(out, 200, "OK", contentType, Files.readAllBytes(realTarget));
                return;
            }

            if ("GET".equals(method) && "/api/disasters".equals(path)) {
                writeJson(out, 200, GSON.toJsonTree(Map.of(
                        "disasters", this.disasterAdapter.listDisasters(),
                        "snapshot", this.disasterAdapter.snapshot()
                )));
                return;
            }

            if ("GET".equals(method) && "/api/disasters/snapshot".equals(path)) {
                writeJson(out, 200, GSON.toJsonTree(this.disasterAdapter.snapshot()));
                return;
            }

            if ("POST".equals(method) && "/api/disasters/trigger".equals(path)) {
                JsonObject req = body.length > 0
                        ? JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject()
                        : new JsonObject();
                String id = req.has("id") ? req.get("id").getAsString() : "meteor_impact";
                int x = req.has("x") ? req.get("x").getAsInt() : 0;
                int y = req.has("y") ? req.get("y").getAsInt() : 80;
                int z = req.has("z") ? req.get("z").getAsInt() : 0;
                Map<String, Double> dParams = new HashMap<>();
                if (req.has("params") && req.get("params").isJsonObject()) {
                    for (Map.Entry<String, JsonElement> e : req.getAsJsonObject("params").entrySet()) {
                        if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
                            dParams.put(e.getKey(), e.getValue().getAsDouble());
                        }
                    }
                }
                writeJson(out, 200, GSON.toJsonTree(this.disasterAdapter.trigger(id, x, y, z, dParams)));
                return;
            }

            if ("POST".equals(method) && "/api/disasters/step".equals(path)) {
                JsonObject req = body.length > 0
                        ? JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject()
                        : new JsonObject();
                int ticks = req.has("ticks") ? req.get("ticks").getAsInt() : 1;
                writeJson(out, 200, GSON.toJsonTree(this.disasterAdapter.step(ticks)));
                return;
            }

            if ("POST".equals(method) && "/api/disasters/reset".equals(path)) {
                writeJson(out, 200, GSON.toJsonTree(this.disasterAdapter.reset()));
                return;
            }

            JsonObject notFound = new JsonObject();
            notFound.addProperty("error", "Not found: " + method + " " + path);
            writeJson(out, 404, notFound);
        } catch (Exception ex) {
            JsonObject err = new JsonObject();
            err.addProperty("error", ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
            writeJson(out, 500, err);
        }
    }

    private void handleWebSocket(InputStream in, OutputStream out, Map<String, String> headers) throws Exception {
        String key = headers.get("sec-websocket-key");
        if (key == null) {
            writeHttpResponse(out, 400, "Bad Request", "text/plain", "Missing Sec-WebSocket-Key".getBytes(StandardCharsets.UTF_8));
            return;
        }
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        String accept = Base64.getEncoder().encodeToString(
                sha1.digest((key + WS_GUID).getBytes(StandardCharsets.US_ASCII))
        );
        String handshake = "HTTP/1.1 101 Switching Protocols\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";
        out.write(handshake.getBytes(StandardCharsets.US_ASCII));
        out.flush();

        final AtomicLong activeStreamSeq = new AtomicLong(0);
        final AtomicBoolean wsOpen = new AtomicBoolean(true);
        final AtomicReference<ProgressiveState> progStateRef = new AtomicReference<>(null);
        // Dedicated non-blocking buffered outbound writer: eliminates per-packet TCP syscalls & payload copy!
        final ArrayBlockingQueue<WsOutFrame> sendQueue = new ArrayBlockingQueue<>(512);
        this.executor.submit(() -> {
            try {
                java.io.BufferedOutputStream bout = new java.io.BufferedOutputStream(out, 65536);
                int bufferedBytes = 0;
                while (this.running && wsOpen.get()) {
                    WsOutFrame frame = sendQueue.poll(100, TimeUnit.MILLISECONDS);
                    if (frame == null) {
                        if (bufferedBytes > 0) {
                            bout.flush();
                            bufferedBytes = 0;
                        }
                        continue;
                    }
                    if (frame.seq() >= 0 && frame.seq() != activeStreamSeq.get()) {
                        continue; // Instantly drop stale frames from superseded streams!
                    }
                    bufferedBytes += writeWsFrameBuffered(bout, frame.opcode(), frame.payload());
                    if (sendQueue.isEmpty() || bufferedBytes >= 32768) {
                        bout.flush();
                        bufferedBytes = 0;
                    }
                }
                if (bufferedBytes > 0) {
                    bout.flush();
                }
            } catch (IOException ex) {
                wsOpen.set(false);
                activeStreamSeq.incrementAndGet();
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        });

        DataInputStream dis = new DataInputStream(in);
        try {
            while (this.running && wsOpen.get()) {
                WsFrame frame = readWsFrame(dis);
                if (frame == null || frame.opcode() == 0x8) {
                    activeStreamSeq.incrementAndGet();
                    break;
                }
                if (frame.opcode() == 0x9) {
                    enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0xA, frame.payload(), -1L));
                    continue;
                }
                if (frame.opcode() == 0x1) {
                    String text = new String(frame.payload(), StandardCharsets.UTF_8);
                    handleWsMessage(text, sendQueue, wsOpen, activeStreamSeq, progStateRef);
                }
            }
        } finally {
            wsOpen.set(false);
            activeStreamSeq.incrementAndGet();
            sendQueue.clear();
        }
    }

    private static final class ProgressiveState {
        volatile int focusCx;
        volatile int focusCz;
        volatile double camDist;
        volatile int maxDetail; // 0=LOD0 Coarse, 1=LOD1 Medium(4b), 2=1:1 CARVERS, 3=1:1 FEATURES
        volatile boolean zoomAutoDetail;
        volatile boolean autoRefineAll;
        volatile boolean paused;
        volatile int confirmedLayer = -1;

        ProgressiveState(int focusCx, int focusCz, double camDist, int maxDetail, boolean zoomAutoDetail, boolean autoRefineAll) {
            this.focusCx = focusCx;
            this.focusCz = focusCz;
            this.camDist = camDist;
            this.maxDetail = maxDetail;
            this.zoomAutoDetail = zoomAutoDetail;
            this.autoRefineAll = autoRefineAll;
        }
    }

    private record WsOutFrame(int opcode, byte[] payload, long seq) {
    }

    private record CascadeLayerSpec(int cubeBlocks, int spanChunks, int gridRes, String label) {
    }

    private static List<CascadeLayerSpec> buildCascadeSpecs(int radius) {
        // Every layer label LITERALLY equals its exact Minecraft block footprint (cubeBlocks x cubeBlocks)!
        // Uses strictly aligned power-of-two gridRes (9 -> 17 -> 33) for safe nested height reuse across same-span layers!
        if (radius <= 24) {
            return List.of(
                    new CascadeLayerSpec(16, 16, 9, "16x16"),
                    new CascadeLayerSpec(8, 16, 17, "8x8"),
                    new CascadeLayerSpec(4, 8, 17, "4x4"),
                    new CascadeLayerSpec(2, 8, 17, "2x2"),
                    new CascadeLayerSpec(1, 4, 33, "1x1 LOD")
            );
        }
        if (radius <= 64) {
            return List.of(
                    new CascadeLayerSpec(32, 32, 9, "32x32"),
                    new CascadeLayerSpec(16, 16, 9, "16x16"),
                    new CascadeLayerSpec(8, 16, 17, "8x8"),
                    new CascadeLayerSpec(4, 8, 17, "4x4"),
                    new CascadeLayerSpec(2, 8, 33, "2x2"),
                    new CascadeLayerSpec(1, 8, 33, "1x1 LOD")
            );
        }
        if (radius <= 140) {
            return List.of(
                    new CascadeLayerSpec(64, 64, 9, "64x64"),
                    new CascadeLayerSpec(32, 32, 9, "32x32"),
                    new CascadeLayerSpec(16, 32, 17, "16x16"),
                    new CascadeLayerSpec(8, 16, 17, "8x8"),
                    new CascadeLayerSpec(4, 16, 17, "4x4"),
                    new CascadeLayerSpec(2, 16, 33, "2x2")
            );
        }
        if (radius <= 280) {
            return List.of(
                    new CascadeLayerSpec(128, 128, 9, "128x128"),
                    new CascadeLayerSpec(64, 64, 9, "64x64"),
                    new CascadeLayerSpec(32, 64, 17, "32x32"),
                    new CascadeLayerSpec(16, 32, 17, "16x16"),
                    new CascadeLayerSpec(8, 32, 17, "8x8"),
                    new CascadeLayerSpec(4, 32, 33, "4x4"),
                    new CascadeLayerSpec(2, 32, 33, "2x2")
            );
        }
        return List.of(
                new CascadeLayerSpec(256, 256, 9, "256x256"),
                new CascadeLayerSpec(128, 128, 9, "128x128"),
                new CascadeLayerSpec(64, 128, 17, "64x64"),
                new CascadeLayerSpec(32, 64, 17, "32x32"),
                new CascadeLayerSpec(16, 64, 17, "16x16"),
                new CascadeLayerSpec(8, 64, 33, "8x8"),
                new CascadeLayerSpec(4, 64, 33, "4x4"),
                new CascadeLayerSpec(2, 64, 33, "2x2")
        );
    }

    private static void enqueueFrame(ArrayBlockingQueue<WsOutFrame> queue, AtomicBoolean wsOpen, WsOutFrame frame) {
        while (wsOpen.get()) {
            try {
                if (queue.offer(frame, 100, TimeUnit.MILLISECONDS)) {
                    return;
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void handleWsMessage(
            String text,
            ArrayBlockingQueue<WsOutFrame> sendQueue,
            AtomicBoolean wsOpen,
            AtomicLong activeStreamSeq,
            AtomicReference<ProgressiveState> progStateRef
    ) {
        try {
            JsonObject msg = JsonParser.parseString(text).getAsJsonObject();
            String type = msg.has("type") ? msg.get("type").getAsString() : "";

            if ("cancel_stream".equals(type)) {
                activeStreamSeq.incrementAndGet();
                progStateRef.set(null);
                sendQueue.clear();
                return;
            }

            if ("camera_focus".equals(type)) {
                ProgressiveState st = progStateRef.get();
                if (st != null) {
                    if (msg.has("focusCx")) st.focusCx = msg.get("focusCx").getAsInt();
                    if (msg.has("focusCz")) st.focusCz = msg.get("focusCz").getAsInt();
                    if (msg.has("camDist")) st.camDist = msg.get("camDist").getAsDouble();
                }
                return;
            }

            if ("layer_ready".equals(type)) {
                ProgressiveState st = progStateRef.get();
                if (st != null && msg.has("layer")) {
                    int lvl = msg.get("layer").getAsInt();
                    if (lvl > st.confirmedLayer) {
                        st.confirmedLayer = lvl;
                    }
                }
                return;
            }

            if ("fast_ready".equals(type)) {
                ProgressiveState st = progStateRef.get();
                if (st != null && st.confirmedLayer < 3) {
                    st.confirmedLayer = 3;
                }
                return;
            }

            if ("set_refine_options".equals(type)) {
                ProgressiveState st = progStateRef.get();
                if (st != null) {
                    if (msg.has("maxDetail")) st.maxDetail = msg.get("maxDetail").getAsInt();
                    if (msg.has("zoomAutoDetail")) st.zoomAutoDetail = msg.get("zoomAutoDetail").getAsBoolean();
                    if (msg.has("autoRefineAll")) st.autoRefineAll = msg.get("autoRefineAll").getAsBoolean();
                    if (msg.has("paused")) st.paused = msg.get("paused").getAsBoolean();
                }
                return;
            }

            if ("start_progressive".equals(type)) {
                final long mySeq = activeStreamSeq.incrementAndGet();
                sendQueue.clear();
                final int clientStreamId = msg.has("streamId") ? msg.get("streamId").getAsInt() : (int) mySeq;
                final ResourceLocation dim = ResourceLocation.parse(msg.has("dim") ? msg.get("dim").getAsString() : "galacticraft:moon");
                final long seed = msg.has("seed") ? msg.get("seed").getAsLong() : 101L;
                final int centerCx = msg.has("centerX") ? msg.get("centerX").getAsInt() : 0;
                final int centerCz = msg.has("centerZ") ? msg.get("centerZ").getAsInt() : 0;
                final int radius = Math.max(4, Math.min(500, msg.has("radius") ? msg.get("radius").getAsInt() : 48));
                final int maxDetail = msg.has("maxDetail") ? msg.get("maxDetail").getAsInt() : 3;
                final boolean zoomAuto = !msg.has("zoomAutoDetail") || msg.get("zoomAutoDetail").getAsBoolean();
                final boolean autoAll = !msg.has("autoRefineAll") || msg.get("autoRefineAll").getAsBoolean();
                final int initFocusCx = msg.has("focusCx") ? msg.get("focusCx").getAsInt() : centerCx;
                final int initFocusCz = msg.has("focusCz") ? msg.get("focusCz").getAsInt() : centerCz;
                final double initCamDist = msg.has("camDist") ? msg.get("camDist").getAsDouble() : 350.0;

                ProgressiveState pState = new ProgressiveState(initFocusCx, initFocusCz, initCamDist, maxDetail, zoomAuto, autoAll);
                progStateRef.set(pState);

                this.executor.submit(() -> runProgressivePipeline(
                        dim, seed, centerCx, centerCz, radius, clientStreamId, mySeq, pState, sendQueue, wsOpen, activeStreamSeq
                ));
                return;
            }

            if ("request_chunks".equals(type)) {
                final long mySeq = activeStreamSeq.incrementAndGet();
                sendQueue.clear();
                final int clientStreamId = msg.has("streamId") ? msg.get("streamId").getAsInt() : (int) mySeq;
                ResourceLocation dim = ResourceLocation.parse(msg.has("dim") ? msg.get("dim").getAsString() : "galacticraft:moon");
                long seed = msg.has("seed") ? msg.get("seed").getAsLong() : 101L;
                int centerX = msg.has("centerX") ? msg.get("centerX").getAsInt() : 0;
                int centerZ = msg.has("centerZ") ? msg.get("centerZ").getAsInt() : 0;
                int radius = Math.max(0, Math.min(500, msg.has("radius") ? msg.get("radius").getAsInt() : 12));
                HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(msg.has("stage") ? msg.get("stage").getAsString() : "CARVERS");
                String requestId = msg.has("requestId") ? msg.get("requestId").getAsString() : "";

                this.executor.submit(() -> {
                    try {
                        long batchStart = System.nanoTime();
                        HeadlessWorldgenEngine.StreamStats stats = this.engine.streamSpiral(
                                dim, seed, centerX, centerZ, radius, stage,
                                () -> !this.running || !wsOpen.get() || activeStreamSeq.get() != mySeq,
                                gc -> {
                                    try {
                                        if (activeStreamSeq.get() != mySeq || !wsOpen.get()) {
                                            return;
                                        }
                                        byte[] bin = ChunkBinaryCodec.encode(gc, this.textureAtlas, clientStreamId);
                                        enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x2, bin, mySeq));
                                    } catch (IOException ex) {
                                        activeStreamSeq.incrementAndGet();
                                    }
                                }
                        );
                        if (activeStreamSeq.get() != mySeq || !wsOpen.get()) {
                            return;
                        }
                        sendBatchComplete(sendQueue, wsOpen, mySeq, requestId, dim, seed, stage, stats, batchStart);
                    } catch (Exception ex) {
                        sendWsError(sendQueue, wsOpen, ex);
                    }
                });
                return;
            }

            if ("request_coords".equals(type)) {
                final long mySeq = activeStreamSeq.get();
                final int clientStreamId = msg.has("streamId") ? msg.get("streamId").getAsInt() : (int) mySeq;
                ResourceLocation dim = ResourceLocation.parse(msg.has("dim") ? msg.get("dim").getAsString() : "galacticraft:moon");
                long seed = msg.has("seed") ? msg.get("seed").getAsLong() : 101L;
                HeadlessWorldgenEngine.Stage stage = HeadlessWorldgenEngine.Stage.parse(msg.has("stage") ? msg.get("stage").getAsString() : "CARVERS");
                String requestId = msg.has("requestId") ? msg.get("requestId").getAsString() : "";
                List<int[]> coords = new ArrayList<>();
                if (msg.has("coords") && msg.get("coords").isJsonArray()) {
                    for (JsonElement el : msg.getAsJsonArray("coords")) {
                        JsonArray pair = el.getAsJsonArray();
                        coords.add(new int[]{pair.get(0).getAsInt(), pair.get(1).getAsInt()});
                    }
                }
                if (coords.isEmpty()) {
                    return;
                }
                this.executor.submit(() -> {
                    try {
                        long batchStart = System.nanoTime();
                        HeadlessWorldgenEngine.StreamStats stats = this.engine.streamCoords(
                                dim, seed, coords, stage,
                                () -> !this.running || !wsOpen.get() || activeStreamSeq.get() != mySeq,
                                gc -> {
                                    try {
                                        if (activeStreamSeq.get() != mySeq || !wsOpen.get()) {
                                            return;
                                        }
                                        byte[] bin = ChunkBinaryCodec.encode(gc, this.textureAtlas, clientStreamId);
                                        enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x2, bin, mySeq));
                                    } catch (IOException ex) {
                                        activeStreamSeq.incrementAndGet();
                                    }
                                }
                        );
                        if (activeStreamSeq.get() == mySeq && wsOpen.get()) {
                            sendBatchComplete(sendQueue, wsOpen, mySeq, requestId, dim, seed, stage, stats, batchStart);
                        }
                    } catch (Exception ex) {
                        sendWsError(sendQueue, wsOpen, ex);
                    }
                });
            }
        } catch (Exception ex) {
            sendWsError(sendQueue, wsOpen, ex);
        }
    }

    private void runProgressivePipeline(
            ResourceLocation dim,
            long seed,
            int centerCx,
            int centerCz,
            int radius,
            int clientStreamId,
            long mySeq,
            ProgressiveState st,
            ArrayBlockingQueue<WsOutFrame> sendQueue,
            AtomicBoolean wsOpen,
            AtomicLong activeStreamSeq
    ) {
        try {
            java.util.function.BooleanSupplier cancelled = () -> !this.running || !wsOpen.get() || activeStreamSeq.get() != mySeq;

            // Align world bounds to 4x4 chunk regions (rx, rz)
            int minRx = Math.floorDiv(centerCx - radius, 4);
            int maxRx = Math.floorDiv(centerCx + radius, 4);
            int minRz = Math.floorDiv(centerCz - radius, 4);
            int maxRz = Math.floorDiv(centerCz + radius, 4);
            int totalRegions = (maxRx - minRx + 1) * (maxRz - minRz + 1);
            int totalChunksSpan = totalRegions * 16;

            // ---- MULTI-LAYER LITERAL BLOCK-SIZE CASCADE WITH NESTED HEIGHT CACHE & PIPELINED PREFETCH ----
            // Layer N+1 is NEVER transmitted or shown until browser confirms 100% of Layer N is rendered (`layer_ready`),
            // while server speculatively pre-computes Layer N+1 in RAM during client upload wait to eliminate idle stalls!
            List<CascadeLayerSpec> specs = buildCascadeSpecs(radius);
            int maxCascadeLayer = st.maxDetail == 0 ? Math.min(2, specs.size() - 1) : specs.size() - 1;
            JsonArray labelsJson = new JsonArray();
            for (int li = 0; li <= maxCascadeLayer; li++) {
                labelsJson.add(specs.get(li).label());
            }

            ConcurrentHashMap<ProgressiveLodSampler.TileHeightKey, short[]> heightCache = new ConcurrentHashMap<>(512);
            // Per-tile streaming prefetch: zero head-of-line stall (drains Tile #1 immediately on layer_ready!)
            List<Future<byte[]>> prefetchedFutures = null;
            int prefetchedLayerIdx = -1;

            for (int layer = 0; layer <= maxCascadeLayer && !cancelled.getAsBoolean(); layer++) {
                if (st.maxDetail == 0 && layer > 2) {
                    cancelFutures(prefetchedFutures);
                    prefetchedFutures = null;
                    break;
                }
                CascadeLayerSpec spec = specs.get(layer);
                int spanChunks = spec.spanChunks();
                int gridRes = spec.gridRes();
                int cubeSz = spec.cubeBlocks();
                String layerLabel = spec.label();

                List<int[]> layerTiles = collectCascadeTiles(minRx, maxRx, minRz, maxRz, spanChunks, st.focusCx, st.focusCz);

                // Check if this layer shares EXACT (spanChunks, gridRes) with previous layer -> ZERO-WIRE CLIENT REMESH!
                boolean canRemeshLocal = layer > 0
                        && specs.get(layer - 1).spanChunks() == spanChunks
                        && specs.get(layer - 1).gridRes() == gridRes;

                // Announce layer_start with exact literal block-size labels for the UI
                JsonObject startMsg = new JsonObject();
                startMsg.addProperty("type", "layer_start");
                startMsg.addProperty("streamId", clientStreamId);
                startMsg.addProperty("layer", layer);
                startMsg.addProperty("totalLayers", maxCascadeLayer + 1);
                startMsg.addProperty("totalTiles", layerTiles.size());
                startMsg.addProperty("cubeBlocks", cubeSz);
                startMsg.addProperty("label", layerLabel);
                startMsg.add("layerLabels", labelsJson);
                enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(startMsg).getBytes(StandardCharsets.UTF_8), mySeq));

                long lStart = System.nanoTime();
                int tilesDone = layerTiles.size();
                final int sc = spanChunks;
                final int cSz = cubeSz;
                final int lodLvl = layer;

                if (canRemeshLocal) {
                    // Send tiny 80-byte JSON command instead of re-sending 220-621 KB of identical heightmaps!
                    JsonObject remeshMsg = new JsonObject();
                    remeshMsg.addProperty("type", "remesh_layer");
                    remeshMsg.addProperty("streamId", clientStreamId);
                    remeshMsg.addProperty("fromLayer", layer - 1);
                    remeshMsg.addProperty("toLayer", layer);
                    remeshMsg.addProperty("cubeBlocks", cSz);
                    enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(remeshMsg).getBytes(StandardCharsets.UTF_8), mySeq));
                } else if (prefetchedFutures != null && prefetchedLayerIdx == layer) {
                    // Stream each prefetched Future tile-by-tile immediately (ZERO head-of-line stall!)
                    List<Future<byte[]>> activeFuts = prefetchedFutures;
                    prefetchedFutures = null;
                    prefetchedLayerIdx = -1;
                    for (int i = 0; i < activeFuts.size() && !cancelled.getAsBoolean(); i++) {
                        while (sendQueue.size() > 96 && !cancelled.getAsBoolean()) {
                            Thread.sleep(5);
                        }
                        if (cancelled.getAsBoolean()) {
                            cancelFutures(activeFuts);
                            return;
                        }
                        byte[] pkt = activeFuts.get(i).get();
                        if (pkt.length > 0 && !cancelled.getAsBoolean()) {
                            enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x2, pkt, mySeq));
                        }
                    }
                    tilesDone = activeFuts.size();
                } else {
                    if (prefetchedFutures != null) {
                        cancelFutures(prefetchedFutures);
                        prefetchedFutures = null;
                        prefetchedLayerIdx = -1;
                    }
                    // Submit all tiles of this layer and stream each completed tile immediately
                    List<Future<byte[]>> futs = new ArrayList<>(layerTiles.size());
                    for (int[] t : layerTiles) {
                        final int tx = t[0];
                        final int tz = t[1];
                        futs.add(this.lodPool.submit(() -> cancelled.getAsBoolean()
                                ? new byte[0]
                                : this.lodSampler.sampleTile(dim, seed, clientStreamId, lodLvl, tx, tz, sc, gridRes, cSz, heightCache)));
                    }
                    for (int i = 0; i < futs.size() && !cancelled.getAsBoolean(); i++) {
                        while (sendQueue.size() > 96 && !cancelled.getAsBoolean()) {
                            Thread.sleep(5);
                        }
                        if (cancelled.getAsBoolean()) {
                            cancelFutures(futs);
                            return;
                        }
                        byte[] pkt = futs.get(i).get();
                        if (pkt.length > 0 && !cancelled.getAsBoolean()) {
                            enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x2, pkt, mySeq));
                        }
                        if ((i + 1) == futs.size() || ((i + 1) % 36 == 0)) {
                            double elapsedMs = Math.max(0.1, (System.nanoTime() - lStart) / 1_000_000.0);
                            int coveredCh = Math.min(totalChunksSpan, (i + 1) * sc * sc);
                            sendStageProgress(sendQueue, wsOpen, mySeq, clientStreamId, layer == 0 ? "LOD0" : "LOD1",
                                    i + 1, futs.size(), coveredCh, elapsedMs, coveredCh / elapsedMs, 0, 0);
                        }
                    }
                    tilesDone = futs.size();
                }
                if (cancelled.getAsBoolean()) {
                    cancelFutures(prefetchedFutures);
                    return;
                }

                double lWallMs = Math.max(0.1, (System.nanoTime() - lStart) / 1_000_000.0);
                double lRate = totalChunksSpan / lWallMs;
                JsonObject doneMsg = new JsonObject();
                doneMsg.addProperty("type", "layer_complete");
                doneMsg.addProperty("streamId", clientStreamId);
                doneMsg.addProperty("layer", layer);
                doneMsg.addProperty("totalLayers", maxCascadeLayer + 1);
                doneMsg.addProperty("totalTiles", tilesDone);
                doneMsg.addProperty("cubeBlocks", cSz);
                doneMsg.addProperty("chunksCovered", totalChunksSpan);
                doneMsg.addProperty("wallMs", Math.round(lWallMs * 100.0) / 100.0);
                doneMsg.addProperty("chunksPerMs", Math.round(lRate * 100.0) / 100.0);
                doneMsg.addProperty("label", layerLabel);
                enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(doneMsg).getBytes(StandardCharsets.UTF_8), mySeq));

                // Speculatively prefetch the NEXT SAMPLING layer (skipping zero-wire remesh layers!) into per-tile Futures!
                if (prefetchedFutures == null && !cancelled.getAsBoolean()) {
                    int nextSampleLayer = -1;
                    for (int cand = layer + 1; cand <= maxCascadeLayer; cand++) {
                        if (st.maxDetail == 0 && cand > 2) break;
                        boolean candIsRemesh = specs.get(cand - 1).spanChunks() == specs.get(cand).spanChunks()
                                && specs.get(cand - 1).gridRes() == specs.get(cand).gridRes();
                        if (!candIsRemesh) {
                            nextSampleLayer = cand;
                            break;
                        }
                    }
                    if (nextSampleLayer != -1) {
                        CascadeLayerSpec nextSpec = specs.get(nextSampleLayer);
                        List<int[]> nextTiles = collectCascadeTiles(minRx, maxRx, minRz, maxRz, nextSpec.spanChunks(), st.focusCx, st.focusCz);
                        final int nLvl = nextSampleLayer;
                        final int nSc = nextSpec.spanChunks();
                        final int nGr = nextSpec.gridRes();
                        final int nCube = nextSpec.cubeBlocks();
                        List<Future<byte[]>> pFuts = new ArrayList<>(nextTiles.size());
                        for (int[] t : nextTiles) {
                            final int tx = t[0];
                            final int tz = t[1];
                            pFuts.add(this.lodPool.submit(() -> cancelled.getAsBoolean()
                                    ? new byte[0]
                                    : this.lodSampler.sampleTile(dim, seed, clientStreamId, nLvl, tx, tz, nSc, nGr, nCube, heightCache)));
                        }
                        prefetchedFutures = pFuts;
                        prefetchedLayerIdx = nextSampleLayer;
                    }
                }

                // ABSOLUTE STRICT BARRIER: NEVER transmit Layer N+1 (or start 1x1 Exact MC!) until browser confirms
                // 100% of Layer N tiles are meshed, uploaded to GPU, and swapped onto screen!
                while (st.confirmedLayer < layer && !cancelled.getAsBoolean()) {
                    Thread.sleep(15);
                }
                if (cancelled.getAsBoolean()) {
                    cancelFutures(prefetchedFutures);
                    return;
                }
            }
            cancelFutures(prefetchedFutures);
            heightCache.clear();

            // ---- PASS 2 (EXACT 100% MINECRAFT 1.21.1 1:1 BLOCKS - CARVERS -> FEATURES ONLY AFTER L3 FAST IS 100% DONE!) ----
            Set<Long> doneCarvers = new HashSet<>(Math.min(totalRegions, 4096));
            Set<Long> doneFeatures = new HashSet<>(Math.min(totalRegions, 4096));
            ConcurrentHashMap<Long, ProtoChunk> carverCache = new ConcurrentHashMap<>(1024);
            Future<?> prewarmFuture = null;
            boolean sentIdle = false;

            while (!cancelled.getAsBoolean()) {
                if (st.paused) {
                    Thread.sleep(80);
                    continue;
                }

                int maxDet = st.maxDetail;
                boolean zoomAuto = st.zoomAutoDetail;
                boolean autoAll = st.autoRefineAll;
                int focusRx = Math.max(minRx, Math.min(maxRx, Math.floorDiv(st.focusCx, 4)));
                int focusRz = Math.max(minRz, Math.min(maxRz, Math.floorDiv(st.focusCz, 4)));
                double camDist = st.camDist;

                // Priority 1: Exact 100% Minecraft 1.21.1 1:1 Blocks where player zooms in closely!
                // When targeting MC Full (maxDet >= 3), skip redundant intermediate CARVERS wire send -> 50% less traffic & remesh!
                boolean zoomedClose = zoomAuto && camDist < 550.0;
                int zoomRingR = camDist < 220.0 ? 2 : 1;
                if (maxDet == 2 && zoomedClose) {
                    int[] nextCarv = findNearestUnfinishedRegion(focusRx, focusRz, minRx, maxRx, minRz, maxRz, zoomRingR, doneCarvers);
                    if (nextCarv != null) {
                        sentIdle = false;
                        awaitAndClearPrewarm(prewarmFuture);
                        prewarmFuture = null;
                        refineOneVoxelRegion(dim, seed, nextCarv[0], nextCarv[1], false,
                                carverCache, focusRx, focusRz, clientStreamId, mySeq,
                                doneCarvers, doneFeatures, totalRegions, sendQueue, wsOpen, cancelled);
                        continue;
                    }
                }

                // Priority 2: Direct 100% Full Minecraft FEATURES (up to 4 mathematically disjoint 6x6 regions in parallel!)
                if (maxDet >= 3 && zoomedClose) {
                    List<int[]> batch = findDisjointUnfinishedRegions(focusRx, focusRz, minRx, maxRx, minRz, maxRz, zoomRingR, doneFeatures, 4);
                    if (!batch.isEmpty()) {
                        sentIdle = false;
                        awaitAndClearPrewarm(prewarmFuture);
                        prewarmFuture = launchDisjointCarverPrewarm(
                                dim, seed, batch, focusRx, focusRz, minRx, maxRx, minRz, maxRz, zoomRingR, doneFeatures, carverCache, cancelled
                        );
                        refineDisjointBatch(dim, seed, batch, true, carverCache, focusRx, focusRz,
                                clientStreamId, mySeq, doneCarvers, doneFeatures, totalRegions, sendQueue, wsOpen, cancelled);
                        continue;
                    }
                }

                // Priority 3: Background full-world exact 1:1 MC (only when Auto-Refine Full World is ON!)
                if (maxDet == 2 && autoAll) {
                    int fullR = Math.max(maxRx - minRx, maxRz - minRz);
                    int[] nextBgCarv = findNearestUnfinishedRegion(focusRx, focusRz, minRx, maxRx, minRz, maxRz, fullR, doneCarvers);
                    if (nextBgCarv != null) {
                        sentIdle = false;
                        awaitAndClearPrewarm(prewarmFuture);
                        prewarmFuture = null;
                        refineDisjointBatch(dim, seed, List.of(nextBgCarv), false, carverCache, focusRx, focusRz,
                                clientStreamId, mySeq, doneCarvers, doneFeatures, totalRegions, sendQueue, wsOpen, cancelled);
                        continue;
                    }
                }
                if (maxDet >= 3 && autoAll) {
                    int fullR = Math.max(maxRx - minRx, maxRz - minRz);
                    List<int[]> bgBatch = findDisjointUnfinishedRegions(focusRx, focusRz, minRx, maxRx, minRz, maxRz, fullR, doneFeatures, 4);
                    if (!bgBatch.isEmpty()) {
                        sentIdle = false;
                        awaitAndClearPrewarm(prewarmFuture);
                        prewarmFuture = launchDisjointCarverPrewarm(
                                dim, seed, bgBatch, focusRx, focusRz, minRx, maxRx, minRz, maxRz, fullR, doneFeatures, carverCache, cancelled
                        );
                        refineDisjointBatch(dim, seed, bgBatch, true, carverCache, focusRx, focusRz,
                                clientStreamId, mySeq, doneCarvers, doneFeatures, totalRegions, sendQueue, wsOpen, cancelled);
                        continue;
                    }
                }

                if (!sentIdle) {
                    sentIdle = true;
                    JsonObject idle = new JsonObject();
                    idle.addProperty("type", "stage_idle");
                    idle.addProperty("streamId", clientStreamId);
                    idle.addProperty("lod1Regions", totalRegions);
                    idle.addProperty("voxelRegions", maxDet >= 3 ? doneFeatures.size() : doneCarvers.size());
                    idle.addProperty("totalRegions", totalRegions);
                    enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(idle).getBytes(StandardCharsets.UTF_8), mySeq));
                }
                Thread.sleep(120);
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            if (activeStreamSeq.get() == mySeq && wsOpen.get()) {
                sendWsError(sendQueue, wsOpen, ex);
            }
        }
    }

    private static void cancelFutures(@Nullable List<Future<byte[]>> futs) {
        if (futs != null) {
            for (Future<byte[]> f : futs) {
                f.cancel(true);
            }
        }
    }

    private static void awaitAndClearPrewarm(@Nullable Future<?> prewarmFuture) {
        if (prewarmFuture != null) {
            try {
                prewarmFuture.get();
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * Pre-warms CARVERS chunks for one upcoming unfinished region strictly disjoint (Chebyshev distance {@code >= 2}
     * regions) from every active batch region so it never overlaps any active 6x6 halo in {@code carverCache}.
     */
    private @Nullable Future<?> launchDisjointCarverPrewarm(
            ResourceLocation dim,
            long seed,
            List<int[]> activeBatch,
            int focusRx, int focusRz, int minRx, int maxRx, int minRz, int maxRz,
            int searchR,
            Set<Long> doneFeatures,
            ConcurrentHashMap<Long, ProtoChunk> carverCache,
            java.util.function.BooleanSupplier cancelled
    ) {
        Set<Long> tempDone = new HashSet<>(doneFeatures);
        for (int[] b : activeBatch) {
            tempDone.add(ChunkPos.asLong(b[0], b[1]));
        }
        List<int[]> candidates = findDisjointUnfinishedRegions(focusRx, focusRz, minRx, maxRx, minRz, maxRz, searchR, tempDone, 4);
        int[] target = null;
        for (int[] cand : candidates) {
            boolean disjointFromActive = true;
            for (int[] act : activeBatch) {
                if (Math.abs(cand[0] - act[0]) < 2 && Math.abs(cand[1] - act[1]) < 2) {
                    disjointFromActive = false;
                    break;
                }
            }
            if (disjointFromActive) {
                target = cand;
                break;
            }
        }
        if (target == null) {
            return null;
        }
        final int prx = target[0];
        final int prz = target[1];
        return this.executor.submit(() -> {
            if (!cancelled.getAsBoolean()) {
                this.engine.generateRegion4x4(dim, seed, prx, prz, HeadlessWorldgenEngine.Stage.CARVERS, carverCache, cancelled, gc -> {});
            }
        });
    }

    /**
     * Runs 1 or 2 mathematically disjoint 4x4 regions (Chebyshev distance {@code >= 2} regions, ensuring disjoint 6x6 halos)
     * concurrently, keeping carverCache eviction and done* HashSet mutations strictly on the coordinator thread.
     */
    private void refineDisjointBatch(
            ResourceLocation dim,
            long seed,
            List<int[]> regions,
            boolean withFeatures,
            ConcurrentHashMap<Long, ProtoChunk> carverCache,
            int focusRx,
            int focusRz,
            int clientStreamId,
            long mySeq,
            Set<Long> doneCarvers,
            Set<Long> doneFeatures,
            int totalRegions,
            ArrayBlockingQueue<WsOutFrame> sendQueue,
            AtomicBoolean wsOpen,
            java.util.function.BooleanSupplier cancelled
    ) throws Exception {
        // Evict carverCache strictly on coordinator thread BEFORE launching any parallel region tasks!
        if (carverCache.mappingCount() > 1536L) {
            int fcx = focusRx << 2;
            int fcz = focusRz << 2;
            carverCache.keySet().removeIf(k -> {
                int dx = Math.abs(ChunkPos.getX(k) - fcx);
                int dz = Math.abs(ChunkPos.getZ(k) - fcz);
                return Math.max(dx, dz) > 20;
            });
        }
        HeadlessWorldgenEngine.Stage vStage = withFeatures
                ? HeadlessWorldgenEngine.Stage.FEATURES
                : HeadlessWorldgenEngine.Stage.CARVERS;

        record RegionResult(int rx, int rz, HeadlessWorldgenEngine.StreamStats stats, double wallMs) {
        }

        List<Future<RegionResult>> futs = new ArrayList<>(regions.size());
        for (int[] reg : regions) {
            final int rx = reg[0];
            final int rz = reg[1];
            futs.add(this.executor.submit(() -> {
                long t0 = System.nanoTime();
                HeadlessWorldgenEngine.StreamStats stats = this.engine.generateRegion4x4(
                        dim, seed, rx, rz, vStage, carverCache, cancelled,
                        gc -> {
                            try {
                                if (cancelled.getAsBoolean()) {
                                    return;
                                }
                                byte[] bin = ChunkBinaryCodec.encode(gc, this.textureAtlas, clientStreamId, true);
                                enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x2, bin, mySeq));
                            } catch (IOException ignored) {
                            }
                        }
                );
                double wallMs = Math.max(0.1, (System.nanoTime() - t0) / 1_000_000.0);
                return new RegionResult(rx, rz, stats, wallMs);
            }));
        }

        for (Future<RegionResult> f : futs) {
            RegionResult res = f.get();
            if (cancelled.getAsBoolean()) {
                return;
            }
            long key = ChunkPos.asLong(res.rx(), res.rz());
            doneCarvers.add(key);
            if (withFeatures) {
                doneFeatures.add(key);
            }
            JsonObject ready = new JsonObject();
            ready.addProperty("type", "region_voxels_ready");
            ready.addProperty("streamId", clientStreamId);
            ready.addProperty("rx", res.rx());
            ready.addProperty("rz", res.rz());
            ready.addProperty("withFeatures", withFeatures);
            ready.addProperty("carverRegions", doneCarvers.size());
            ready.addProperty("voxelRegions", withFeatures ? doneFeatures.size() : doneCarvers.size());
            ready.addProperty("totalRegions", totalRegions);
            ready.addProperty("avgMsPerChunk", Math.round(res.stats().avgMsPerChunk() * 100.0) / 100.0);
            ready.addProperty("p95MsPerChunk", Math.round(res.stats().p95MsPerChunk() * 100.0) / 100.0);
            ready.addProperty("wallMs", Math.round(res.wallMs() * 100.0) / 100.0);
            enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(ready).getBytes(StandardCharsets.UTF_8), mySeq));
        }
    }

    private static List<int[]> findDisjointUnfinishedRegions(
            int focusRx, int focusRz, int minRx, int maxRx, int minRz, int maxRz,
            int maxSearchR, Set<Long> doneSet, int maxCount
    ) {
        List<int[]> picked = new ArrayList<>(maxCount);
        int clampedR = Math.min(maxSearchR, Math.max(Math.max(focusRx - minRx, maxRx - focusRx), Math.max(focusRz - minRz, maxRz - focusRz)));
        for (int r = 0; r <= clampedR && picked.size() < maxCount; r++) {
            int x0 = Math.max(minRx, focusRx - r);
            int x1 = Math.min(maxRx, focusRx + r);
            int z0 = Math.max(minRz, focusRz - r);
            int z1 = Math.min(maxRz, focusRz + r);
            List<int[]> ring = new ArrayList<>();
            for (int rx = x0; rx <= x1; rx++) {
                for (int rz : new int[]{focusRz - r, focusRz + r}) {
                    if (rz < z0 || rz > z1) continue;
                    if (!doneSet.contains(ChunkPos.asLong(rx, rz))) ring.add(new int[]{rx, rz});
                }
            }
            for (int rz = z0 + 1; rz <= z1 - 1; rz++) {
                for (int rx : new int[]{focusRx - r, focusRx + r}) {
                    if (rx < x0 || rx > x1) continue;
                    if (!doneSet.contains(ChunkPos.asLong(rx, rz))) ring.add(new int[]{rx, rz});
                }
            }
            ring.sort(Comparator.comparingLong(a -> (long) (a[0] - focusRx) * (a[0] - focusRx) + (long) (a[1] - focusRz) * (a[1] - focusRz)));
            for (int[] cand : ring) {
                if (picked.size() >= maxCount) break;
                boolean disjoint = true;
                for (int[] prev : picked) {
                    if (Math.abs(cand[0] - prev[0]) < 2 && Math.abs(cand[1] - prev[1]) < 2) {
                        disjoint = false;
                        break;
                    }
                }
                if (disjoint) {
                    picked.add(cand);
                }
            }
        }
        return picked;
    }

    private void refineOneVoxelRegion(
            ResourceLocation dim,
            long seed,
            int rx,
            int rz,
            boolean withFeatures,
            ConcurrentHashMap<Long, ProtoChunk> carverCache,
            int focusRx,
            int focusRz,
            int clientStreamId,
            long mySeq,
            Set<Long> doneCarvers,
            Set<Long> doneFeatures,
            int totalRegions,
            ArrayBlockingQueue<WsOutFrame> sendQueue,
            AtomicBoolean wsOpen,
            java.util.function.BooleanSupplier cancelled
    ) {
        // Bound carver cache RAM around current camera focus so memory stays O(1) even across 1000x1000 chunks
        if (carverCache.mappingCount() > 1536L) {
            int fcx = focusRx << 2;
            int fcz = focusRz << 2;
            carverCache.keySet().removeIf(k -> {
                int dx = Math.abs(ChunkPos.getX(k) - fcx);
                int dz = Math.abs(ChunkPos.getZ(k) - fcz);
                return Math.max(dx, dz) > 20;
            });
        }
        HeadlessWorldgenEngine.Stage vStage = withFeatures
                ? HeadlessWorldgenEngine.Stage.FEATURES
                : HeadlessWorldgenEngine.Stage.CARVERS;
        long t0 = System.nanoTime();
        HeadlessWorldgenEngine.StreamStats stats = this.engine.generateRegion4x4(
                dim, seed, rx, rz, vStage, carverCache, cancelled,
                gc -> {
                    try {
                        if (cancelled.getAsBoolean()) {
                            return;
                        }
                        byte[] bin = ChunkBinaryCodec.encode(gc, this.textureAtlas, clientStreamId, true);
                        enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x2, bin, mySeq));
                    } catch (IOException ignored) {
                    }
                }
        );
        if (cancelled.getAsBoolean()) {
            return;
        }
        long key = ChunkPos.asLong(rx, rz);
        doneCarvers.add(key);
        if (withFeatures) {
            doneFeatures.add(key);
        }
        double wallMs = Math.max(0.1, (System.nanoTime() - t0) / 1_000_000.0);

        JsonObject ready = new JsonObject();
        ready.addProperty("type", "region_voxels_ready");
        ready.addProperty("streamId", clientStreamId);
        ready.addProperty("rx", rx);
        ready.addProperty("rz", rz);
        ready.addProperty("withFeatures", withFeatures);
        ready.addProperty("carverRegions", doneCarvers.size());
        ready.addProperty("voxelRegions", withFeatures ? doneFeatures.size() : doneCarvers.size());
        ready.addProperty("totalRegions", totalRegions);
        ready.addProperty("avgMsPerChunk", Math.round(stats.avgMsPerChunk() * 100.0) / 100.0);
        ready.addProperty("p95MsPerChunk", Math.round(stats.p95MsPerChunk() * 100.0) / 100.0);
        ready.addProperty("wallMs", Math.round(wallMs * 100.0) / 100.0);
        enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(ready).getBytes(StandardCharsets.UTF_8), mySeq));
    }

    private static @Nullable int[] findNearestUnfinishedRegion(
            int focusRx,
            int focusRz,
            int minRx,
            int maxRx,
            int minRz,
            int maxRz,
            int maxSearchR,
            Set<Long> doneSet
    ) {
        int clampedR = Math.min(maxSearchR, Math.max(Math.max(focusRx - minRx, maxRx - focusRx), Math.max(focusRz - minRz, maxRz - focusRz)));
        for (int r = 0; r <= clampedR; r++) {
            int bestRx = 0;
            int bestRz = 0;
            long bestDistSq = Long.MAX_VALUE;
            int x0 = Math.max(minRx, focusRx - r);
            int x1 = Math.min(maxRx, focusRx + r);
            int z0 = Math.max(minRz, focusRz - r);
            int z1 = Math.min(maxRz, focusRz + r);

            for (int rx = x0; rx <= x1; rx++) {
                for (int rz : new int[]{focusRz - r, focusRz + r}) {
                    if (rz < z0 || rz > z1) continue;
                    if (!doneSet.contains(ChunkPos.asLong(rx, rz))) {
                        long d = (long) (rx - focusRx) * (rx - focusRx) + (long) (rz - focusRz) * (rz - focusRz);
                        if (d < bestDistSq) {
                            bestDistSq = d;
                            bestRx = rx;
                            bestRz = rz;
                        }
                    }
                }
            }
            for (int rz = z0; rz <= z1; rz++) {
                for (int rx : new int[]{focusRx - r, focusRx + r}) {
                    if (rx < x0 || rx > x1) continue;
                    if (!doneSet.contains(ChunkPos.asLong(rx, rz))) {
                        long d = (long) (rx - focusRx) * (rx - focusRx) + (long) (rz - focusRz) * (rz - focusRz);
                        if (d < bestDistSq) {
                            bestDistSq = d;
                            bestRx = rx;
                            bestRz = rz;
                        }
                    }
                }
            }
            if (bestDistSq < Long.MAX_VALUE) {
                return new int[]{bestRx, bestRz};
            }
        }
        return null;
    }

    private static List<int[]> findNearestBatchRegions(
            int focusRx,
            int focusRz,
            int minRx,
            int maxRx,
            int minRz,
            int maxRz,
            int maxSearchR,
            Set<Long> doneSet,
            int limit
    ) {
        List<int[]> out = new ArrayList<>(limit);
        int clampedR = Math.min(maxSearchR, Math.max(Math.max(focusRx - minRx, maxRx - focusRx), Math.max(focusRz - minRz, maxRz - focusRz)));
        for (int r = 0; r <= clampedR && out.size() < limit; r++) {
            int x0 = Math.max(minRx, focusRx - r);
            int x1 = Math.min(maxRx, focusRx + r);
            int z0 = Math.max(minRz, focusRz - r);
            int z1 = Math.min(maxRz, focusRz + r);
            if (r == 0) {
                if (focusRx >= minRx && focusRx <= maxRx && focusRz >= minRz && focusRz <= maxRz
                        && !doneSet.contains(ChunkPos.asLong(focusRx, focusRz))) {
                    out.add(new int[]{focusRx, focusRz});
                }
                continue;
            }
            for (int rx = x0; rx <= x1 && out.size() < limit; rx++) {
                int tz1 = focusRz - r;
                if (tz1 >= z0 && tz1 <= z1 && !doneSet.contains(ChunkPos.asLong(rx, tz1))) {
                    out.add(new int[]{rx, tz1});
                }
                int tz2 = focusRz + r;
                if (tz2 >= z0 && tz2 <= z1 && out.size() < limit && !doneSet.contains(ChunkPos.asLong(rx, tz2))) {
                    out.add(new int[]{rx, tz2});
                }
            }
            for (int rz = Math.max(z0, focusRz - r + 1); rz <= Math.min(z1, focusRz + r - 1) && out.size() < limit; rz++) {
                int tx1 = focusRx - r;
                if (tx1 >= x0 && tx1 <= x1 && !doneSet.contains(ChunkPos.asLong(tx1, rz))) {
                    out.add(new int[]{tx1, rz});
                }
                int tx2 = focusRx + r;
                if (tx2 >= x0 && tx2 <= x1 && out.size() < limit && !doneSet.contains(ChunkPos.asLong(tx2, rz))) {
                    out.add(new int[]{tx2, rz});
                }
            }
        }
        return out;
    }

    private static void sendStageProgress(
            ArrayBlockingQueue<WsOutFrame> sendQueue,
            AtomicBoolean wsOpen,
            long seq,
            int streamId,
            String pass,
            int done,
            int total,
            int chunksCovered,
            double wallMs,
            double chunksPerMs,
            double avgMs,
            double p95Ms
    ) {
        JsonObject msg = new JsonObject();
        msg.addProperty("type", "stage_progress");
        msg.addProperty("streamId", streamId);
        msg.addProperty("pass", pass);
        msg.addProperty("done", done);
        msg.addProperty("total", total);
        msg.addProperty("chunksCovered", chunksCovered);
        msg.addProperty("wallMs", Math.round(wallMs * 100.0) / 100.0);
        msg.addProperty("chunksPerMs", Math.round(chunksPerMs * 100.0) / 100.0);
        if (avgMs > 0) msg.addProperty("avgMsPerChunk", Math.round(avgMs * 100.0) / 100.0);
        if (p95Ms > 0) msg.addProperty("p95MsPerChunk", Math.round(p95Ms * 100.0) / 100.0);
        enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(msg).getBytes(StandardCharsets.UTF_8), seq));
    }

    private static void sendBatchComplete(
            ArrayBlockingQueue<WsOutFrame> sendQueue,
            AtomicBoolean wsOpen,
            long seq,
            String requestId,
            ResourceLocation dim,
            long seed,
            HeadlessWorldgenEngine.Stage stage,
            HeadlessWorldgenEngine.StreamStats stats,
            long batchStartNs
    ) {
        double batchWallMs = (System.nanoTime() - batchStartNs) / 1_000_000.0;

        JsonObject done = new JsonObject();
        done.addProperty("type", "batch_complete");
        done.addProperty("requestId", requestId);
        done.addProperty("dim", dim.toString());
        done.addProperty("seed", seed);
        done.addProperty("stage", stage.name());
        done.addProperty("chunkCount", stats.chunkCount());
        done.addProperty("wallMs", Math.round(batchWallMs * 100.0) / 100.0);
        done.addProperty("avgMsPerChunk", Math.round(stats.avgMsPerChunk() * 100.0) / 100.0);
        done.addProperty("p95MsPerChunk", Math.round(stats.p95MsPerChunk() * 100.0) / 100.0);

        enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(done).getBytes(StandardCharsets.UTF_8), seq));
    }

    private static void sendWsError(ArrayBlockingQueue<WsOutFrame> sendQueue, AtomicBoolean wsOpen, Exception ex) {
        JsonObject err = new JsonObject();
        err.addProperty("type", "error");
        err.addProperty("message", ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
        enqueueFrame(sendQueue, wsOpen, new WsOutFrame(0x1, GSON.toJson(err).getBytes(StandardCharsets.UTF_8), -1L));
    }

    private record WsFrame(int opcode, byte[] payload) {
    }

    private static @Nullable WsFrame readWsFrame(DataInputStream dis) throws IOException {
        int b0;
        try {
            b0 = dis.readUnsignedByte();
        } catch (EOFException eof) {
            return null;
        }
        int b1 = dis.readUnsignedByte();
        int opcode = b0 & 0x0F;
        boolean masked = (b1 & 0x80) != 0;
        long len = b1 & 0x7F;
        if (len == 126) {
            len = dis.readUnsignedShort();
        } else if (len == 127) {
            len = dis.readLong();
        }
        if (len > 16_000_000L) {
            throw new IOException("WebSocket frame too large: " + len);
        }
        byte[] mask = new byte[4];
        if (masked) {
            dis.readFully(mask);
        }
        byte[] payload = new byte[(int) len];
        dis.readFully(payload);
        if (masked) {
            for (int i = 0; i < payload.length; i++) {
                payload[i] ^= mask[i & 3];
            }
        }
        return new WsFrame(opcode, payload);
    }

    private static List<int[]> collectCascadeTiles(
            int minRx, int maxRx, int minRz, int maxRz, int spanChunks, int focusCx, int focusCz
    ) {
        int lMinX = Math.floorDiv(minRx * 4, spanChunks) * spanChunks;
        int lMaxX = Math.floorDiv(maxRx * 4, spanChunks) * spanChunks;
        int lMinZ = Math.floorDiv(minRz * 4, spanChunks) * spanChunks;
        int lMaxZ = Math.floorDiv(maxRz * 4, spanChunks) * spanChunks;
        List<int[]> tiles = new ArrayList<>();
        for (int tz = lMinZ; tz <= lMaxZ; tz += spanChunks) {
            for (int tx = lMinX; tx <= lMaxX; tx += spanChunks) {
                tiles.add(new int[]{tx, tz});
            }
        }
        tiles.sort(Comparator.comparingLong(a -> {
            long dx = (a[0] + spanChunks / 2) - focusCx;
            long dz = (a[1] + spanChunks / 2) - focusCz;
            return dx * dx + dz * dz;
        }));
        return tiles;
    }

    private static int writeWsFrameBuffered(OutputStream out, int opcode, byte[] payload) throws IOException {
        int len = payload.length;
        int headerLen = len <= 125 ? 2 : (len <= 65535 ? 4 : 10);
        out.write(0x80 | (opcode & 0x0F));
        if (len <= 125) {
            out.write(len);
        } else if (len <= 65535) {
            out.write(126);
            out.write((len >>> 8) & 0xFF);
            out.write(len & 0xFF);
        } else {
            out.write(127);
            long l = len;
            for (int i = 0; i < 8; i++) {
                out.write((int) ((l >>> ((7 - i) * 8)) & 0xFF));
            }
        }
        out.write(payload);
        return headerLen + len;
    }

    private List<String> discoverSandboxes() {
        Path root = this.engine.loader().workspaceRoot().resolve("tools/worldgen-studio/sandboxes");
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        try (Stream<Path> stream = Files.list(root)) {
            stream.filter(Files::isDirectory)
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .forEach(out::add);
        } catch (IOException ignored) {
        }
        return out;
    }

    private static void writeJson(OutputStream out, int status, JsonElement json) throws IOException {
        byte[] bytes = GSON.toJson(json).getBytes(StandardCharsets.UTF_8);
        writeHttpResponse(out, status, status == 200 ? "OK" : "Error", "application/json; charset=utf-8", bytes);
    }

    private static void writeHttpResponse(OutputStream out, int code, String reason, String contentType, byte[] body) throws IOException {
        String header = "HTTP/1.1 " + code + " " + reason + "\r\n"
                + "Content-Type: " + contentType + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n"
                + "Access-Control-Allow-Headers: Content-Type\r\n"
                + "Connection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.US_ASCII));
        if (body.length > 0) {
            out.write(body);
        }
        out.flush();
    }

    private static @Nullable String readAsciiLine(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream(128);
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') {
                break;
            }
            if (b != '\r') {
                buf.write(b);
            }
        }
        if (b == -1 && buf.size() == 0) {
            return null;
        }
        return buf.toString(StandardCharsets.US_ASCII);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new LinkedHashMap<>();
        if (query == null || query.isEmpty()) {
            return map;
        }
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private PlanetaryMacroScanner.MacroField getOrComputeAiMacro(ResourceLocation dimId, long seed, int macroChunks) {
        long gen = this.engine.context().reloadGeneration();
        AiMacroKey key = new AiMacroKey(dimId, seed, macroChunks, gen);
        CompletableFuture<PlanetaryMacroScanner.MacroField> existing;
        CompletableFuture<PlanetaryMacroScanner.MacroField> created = null;
        synchronized (this.aiMacroCache) {
            existing = this.aiMacroCache.get(key);
            if (existing == null) {
                created = new CompletableFuture<>();
                this.aiMacroCache.put(key, created);
            }
        }
        if (existing != null) {
            return existing.join();
        }
        CompletableFuture<PlanetaryMacroScanner.MacroField> fut = created;
        try {
            PlanetaryMacroScanner scanner = new PlanetaryMacroScanner(this.engine, this.lodSampler);
            PlanetaryMacroScanner.MacroField field = scanner.scan(dimId, seed, macroChunks, this.renderPool);
            fut.complete(field);
            return field;
        } catch (Throwable t) {
            fut.completeExceptionally(t);
            synchronized (this.aiMacroCache) {
                this.aiMacroCache.remove(key, fut);
            }
            throw (t instanceof RuntimeException re) ? re : new RuntimeException(t);
        }
    }

    private @Nullable PlanetaryMacroScanner.MacroField findCachedAiMacro(ResourceLocation dimId, long seed) {
        long gen = this.engine.context().reloadGeneration();
        synchronized (this.aiMacroCache) {
            for (Map.Entry<AiMacroKey, CompletableFuture<PlanetaryMacroScanner.MacroField>> e : this.aiMacroCache.entrySet()) {
                AiMacroKey k = e.getKey();
                if (k.dimId().equals(dimId) && k.seed() == seed && k.reloadGen() == gen
                        && e.getValue().isDone() && !e.getValue().isCompletedExceptionally()) {
                    return e.getValue().getNow(null);
                }
            }
        }
        return null;
    }

    private VoxelVolume getOrComputeAiVolume(
            ResourceLocation dimId,
            long seed,
            int targetCx,
            int targetCz,
            int radius,
            HeadlessWorldgenEngine.Stage stage
    ) {
        long gen = this.engine.context().reloadGeneration();
        CompletableFuture<VoxelVolume> existing = null;
        CompletableFuture<VoxelVolume> created = null;
        AiVolumeKey newKey = new AiVolumeKey(dimId, seed, targetCx, targetCz, radius, stage, gen);
        synchronized (this.aiVolumeCache) {
            // Spatial containment reuse on targetCx/targetCz (|dx|<=1 && |dz|<=1) across all 6-8 POI cameras!
            for (Map.Entry<AiVolumeKey, CompletableFuture<VoxelVolume>> e : this.aiVolumeCache.entrySet()) {
                AiVolumeKey k = e.getKey();
                if (k.dimId().equals(dimId) && k.seed() == seed && k.stage() == stage && k.reloadGen() == gen
                        && k.radius() >= radius
                        && Math.abs(targetCx - k.centerCx()) <= 1
                        && Math.abs(targetCz - k.centerCz()) <= 1) {
                    existing = e.getValue();
                    break;
                }
            }
            if (existing == null) {
                created = new CompletableFuture<>();
                this.aiVolumeCache.put(newKey, created);
            }
        }
        if (existing != null) {
            return existing.join();
        }
        CompletableFuture<VoxelVolume> fut = created;
        boolean acquired = false;
        try {
            this.aiVolumePermits.acquire();
            acquired = true;
            HeadlessWorldgenEngine.GeneratedVolume gv = this.engine.generateVolume(
                    dimId, seed, targetCx, targetCz, radius, stage, false
            );
            VoxelVolume vol = VoxelVolume.fromGeneratedVolume(gv, this.voxelTextureBank);
            fut.complete(vol);
            return vol;
        } catch (Throwable t) {
            fut.completeExceptionally(t);
            synchronized (this.aiVolumeCache) {
                this.aiVolumeCache.remove(newKey, fut);
            }
            throw (t instanceof RuntimeException re) ? re : new RuntimeException(t);
        } finally {
            if (acquired) {
                this.aiVolumePermits.release();
            }
        }
    }

    private static List<PoiScanner.CameraSpec> buildPreviewCamerasForPoi(PoiScanner.Poi p, int camsPerPoi) {
        float tx = p.x() + 0.5F;
        float ty = p.y() + 1.5F;
        float tz = p.z() + 0.5F;
        List<PoiScanner.CameraSpec> list = new ArrayList<>(8);
        list.add(new PoiScanner.CameraSpec("orbit_ne", "Orbit NE", tx + 46, ty + 38, tz - 46, tx, ty - 2, tz, 54, "textured"));
        list.add(new PoiScanner.CameraSpec("orbit_sw", "Orbit SW", tx - 46, ty + 38, tz + 46, tx, ty - 2, tz, 54, "textured"));
        list.add(new PoiScanner.CameraSpec("low_east", "Low East", tx + 44, ty + 11, tz + 6, tx - 6, ty + 2, tz, 58, "textured"));
        list.add(new PoiScanner.CameraSpec("player_pov", "Player POV", tx + 18, ty + 3, tz + 6, tx - 4, ty + 1, tz - 2, 68, "textured"));
        list.add(new PoiScanner.CameraSpec("top_nadir", "Top Nadir", tx, ty + 84, tz + 0.01F, tx, ty, tz, 52, "textured"));
        list.add(new PoiScanner.CameraSpec("cutaway_45", "Cutaway", tx + 34, ty + 24, tz + 34, tx - 2, ty - 10, tz - 2, 54, "cutaway"));
        if (camsPerPoi >= 8) {
            list.add(new PoiScanner.CameraSpec("low_west", "Low West", tx - 44, ty + 11, tz - 6, tx + 6, ty + 2, tz, 58, "textured"));
            list.add(new PoiScanner.CameraSpec("semantic_biomes", "Biomes 3D", tx + 48, ty + 46, tz + 48, tx, ty - 2, tz, 54, "semantic_biomes"));
        }
        return list;
    }

    private static JsonObject errorJson(String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("error", msg);
        return o;
    }

    @Override
    public void close() {
        this.running = false;
        if (this.serverSocket != null) {
            try {
                this.serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        this.macroSampler.close();
        this.lodPool.shutdownNow();
        this.renderPool.shutdownNow();
        this.executor.shutdownNow();
    }
}
