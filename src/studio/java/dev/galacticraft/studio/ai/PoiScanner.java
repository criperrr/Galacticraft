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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.studio.oracle.WorldgenOracle;
import dev.galacticraft.studio.render.VoxelTextureBank;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tier 2 global Point-of-Interest (POI) selector across the {@code 512x512} macro field.
 *
 * <p>Automatically discovers 6 maximally informative, spatially separated ({@code >= 192} blocks)
 * extremes: global peak, steepest dry canyon/cliff, highest biome junction, rarest biome,
 * representative coast/plains baseline, and highest-severity oracle defect (or 6th extreme).
 * Also supports explicit {@code --coords} overrides and deterministic {@code --poi-file} replay.
 */
public final class PoiScanner {
    public static final int MIN_SPACING_BLOCKS = 192; // 12 chunks

    public record CameraSpec(
            String id,
            String label,
            float posX,
            float posY,
            float posZ,
            float targetX,
            float targetY,
            float targetZ,
            float fovDeg,
            String mode
    ) {
    }

    public record Poi(
            int index,
            String id,
            String kind,
            String title,
            int x,
            int y,
            int z,
            String biomeId,
            double metricValue,
            @Nullable List<CameraSpec> lockedCameras
    ) {
    }

    private PoiScanner() {
    }

    public static List<Poi> selectPois(
            PlanetaryMacroScanner.MacroField field,
            List<WorldgenOracle.DefectLocation> defects,
            int maxPois,
            long seed
    ) {
        var grid = field.grid();
        var stats = field.stats();
        int res = grid.gridRes();
        short[] h = grid.heights();
        short[] ceil = grid.ceilingY();
        byte[] bIdx = grid.biomeIdx();
        String[] pal = grid.biomePalette();
        int minY = grid.minY();
        int seaLevel = grid.seaLevel();
        boolean isVoid = grid.isVoidLike();
        boolean hasFluid = grid.hasFluid();
        boolean hasCeiling = grid.hasCeiling();

        // Keep an inner margin of 5 grid cells (80b) so a 7x7 chunk volume stays inside the macro field
        int margin = Math.min(6, Math.max(2, res / 32));
        List<Poi> chosen = new ArrayList<>(maxPois);

        // 1. Global Peak (highest valid elevation)
        int[] peak = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
            int y = h[gz * res + gx];
            return (double) y;
        });
        if (peak != null) {
            addPoi(chosen, "global_peak", "Global Peak", peak[0], peak[1], grid, pal, h[peak[1] * res + peak[0]]);
        }

        // 2. Global Canyon / Cliff (maximum local relief/slope; filter surfaceY >= seaLevel ONLY when hasFluid && landFraction >= 0.05)
        boolean requireAboveSea = hasFluid && stats.landFraction() >= 0.05;
        int[] cliff = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
            int y0 = h[gz * res + gx];
            if (requireAboveSea && y0 < seaLevel) {
                return Double.NEGATIVE_INFINITY;
            }
            int minN = y0;
            int maxN = y0;
            for (int dz = -2; dz <= 2; dz++) {
                int r = (gz + dz) * res;
                for (int dx = -2; dx <= 2; dx++) {
                    int v = h[r + gx + dx];
                    if (isVoid && v <= minY) continue;
                    if (v < minN) minN = v;
                    if (v > maxN) maxN = v;
                }
            }
            return (double) (maxN - minN);
        });
        if (cliff != null && chosen.size() < maxPois) {
            int cRelief = localRelief5x5(res, h, cliff[0], cliff[1], minY, isVoid);
            addPoi(chosen, "global_canyon_cliff", "Global Canyon & Cliff", cliff[0], cliff[1], grid, pal, cRelief);
        }

        // 3. Max Biome Junction (maximum distinct biomes in 5x5 neighborhood)
        int[] junc = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
            long mask0 = 0L;
            long mask1 = 0L;
            int unique = 0;
            int minN = Integer.MAX_VALUE;
            int maxN = Integer.MIN_VALUE;
            for (int dz = -2; dz <= 2; dz++) {
                int r = (gz + dz) * res;
                for (int dx = -2; dx <= 2; dx++) {
                    int idx = r + gx + dx;
                    int bi = bIdx[idx] & 0xFF;
                    if (bi < 64) {
                        long bit = 1L << bi;
                        if ((mask0 & bit) == 0L) {
                            mask0 |= bit;
                            unique++;
                        }
                    } else if (bi < 128) {
                        long bit = 1L << (bi - 64);
                        if ((mask1 & bit) == 0L) {
                            mask1 |= bit;
                            unique++;
                        }
                    }
                    int v = h[idx];
                    if (v < minN) minN = v;
                    if (v > maxN) maxN = v;
                }
            }
            if (unique <= 1) {
                return Double.NEGATIVE_INFINITY;
            }
            return unique * 100.0 + Math.min(80.0, maxN - minN);
        });
        if (junc != null && chosen.size() < maxPois) {
            int distinct = countDistinctBiomes5x5(res, bIdx, junc[0], junc[1]);
            addPoi(chosen, "max_biome_junction", "Max Biome Junction", junc[0], junc[1], grid, pal, distinct);
        }

        // 4. Rarest Biome (smallest non-zero planetary biome, preferring interior of a patch)
        int rarestIdx = findRarestBiomeIndex(grid, stats);
        if (rarestIdx >= 0 && chosen.size() < maxPois) {
            final int targetBi = rarestIdx;
            int[] rare = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
                if ((bIdx[gz * res + gx] & 0xFF) != targetBi) {
                    return Double.NEGATIVE_INFINITY;
                }
                int same = 0;
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if ((bIdx[(gz + dz) * res + gx + dx] & 0xFF) == targetBi) {
                            same++;
                        }
                    }
                }
                return same * 10.0 + (h[gz * res + gx] * 0.01);
            });
            if (rare != null) {
                String bName = pal[targetBi];
                double pct = stats.biomeCoveragePct().getOrDefault(bName, 0.0);
                addPoi(chosen, "rarest_biome", "Rarest Biome (" + shortBiome(bName) + ")", rare[0], rare[1], grid, pal, pct);
            }
        }

        // 5. Coast or Plains Baseline
        if (chosen.size() < maxPois) {
            boolean wantCoast = hasFluid && stats.landFraction() >= 0.05 && stats.waterFraction() >= 0.05;
            int[] base;
            if (wantCoast) {
                base = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
                    int y0 = h[gz * res + gx];
                    if (Math.abs(y0 - seaLevel) > 5) {
                        return Double.NEGATIVE_INFINITY;
                    }
                    int landN = 0;
                    int waterN = 0;
                    for (int dz = -2; dz <= 2; dz++) {
                        for (int dx = -2; dx <= 2; dx++) {
                            int v = h[(gz + dz) * res + gx + dx];
                            if (v >= seaLevel) landN++;
                            else waterN++;
                        }
                    }
                    if (landN < 4 || waterN < 4) {
                        return Double.NEGATIVE_INFINITY;
                    }
                    return 100.0 - Math.abs(landN - waterN) - Math.abs(y0 - seaLevel) * 4.0;
                });
                if (base != null) {
                    addPoi(chosen, "coast_baseline", "Shoreline & Coastline", base[0], base[1], grid, pal, h[base[1] * res + base[0]]);
                }
            }
            if (chosen.size() < 5 && chosen.size() < maxPois) {
                int p50 = stats.p50Y();
                int[] plains = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
                    int y0 = h[gz * res + gx];
                    int relief = localRelief5x5(res, h, gx, gz, minY, isVoid);
                    return -Math.abs(y0 - p50) * 2.0 - relief * 0.5;
                });
                if (plains != null) {
                    addPoi(chosen, "plains_baseline", "Representative Baseline (p50)", plains[0], plains[1], grid, pal, h[plains[1] * res + plains[0]]);
                }
            }
        }

        // 6. Worst Oracle Defect (with spacing exemption!) OR Secondary Valley/Extreme
        if (chosen.size() < maxPois) {
            WorldgenOracle.DefectLocation worst = pickWorstDefect(defects, seed);
            if (worst != null) {
                int gx = Math.max(0, Math.min(res - 1, Math.round((float) (worst.x() - grid.minBlockX()) / grid.stepBlocks())));
                int gz = Math.max(0, Math.min(res - 1, Math.round((float) (worst.z() - grid.minBlockZ()) / grid.stepBlocks())));
                int bi = bIdx[gz * res + gx] & 0xFF;
                String bId = bi < pal.length ? pal[bi] : "unknown:biome";
                int idx = chosen.size() + 1;
                chosen.add(new Poi(
                        idx,
                        String.format("poi_%02d_defect", idx),
                        "defect_" + worst.kind(),
                        "Defect: " + worst.kind(),
                        worst.x(), worst.y(), worst.z(),
                        bId,
                        worst.severity(),
                        null
                ));
            } else {
                // Deepest dry basin / crater floor (or secondary distinct terrain extreme)
                int[] valley = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
                    int y0 = h[gz * res + gx];
                    if (requireAboveSea && y0 < seaLevel) {
                        return Double.NEGATIVE_INFINITY;
                    }
                    return (double) (-y0);
                });
                if (valley != null) {
                    addPoi(chosen, "low_basin_extreme", "Low Basin / Crater Floor", valley[0], valley[1], grid, pal, h[valley[1] * res + valley[0]]);
                }
            }
        }

        // Backfill up to maxPois if any category skipped (e.g. single-biome world)
        while (chosen.size() < maxPois) {
            int[] extra = findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, chosen, false, (gx, gz) -> {
                return (double) localRelief5x5(res, h, gx, gz, minY, isVoid);
            });
            if (extra == null) {
                break;
            }
            addPoi(chosen, "secondary_extreme", "Secondary Relief Feature", extra[0], extra[1], grid, pal,
                    localRelief5x5(res, h, extra[0], extra[1], minY, isVoid));
        }

        return chosen;
    }

    public static List<Poi> fromExplicitCoords(String coordsCsv, @Nullable PlanetaryMacroScanner.MacroField field) {
        List<Poi> out = new ArrayList<>();
        int idx = 1;
        for (String token : coordsCsv.split(",")) {
            String t = token.trim();
            if (t.isEmpty()) continue;
            String[] parts = t.split(":");
            if (parts.length < 2) continue;
            int wx = Integer.parseInt(parts[0].trim());
            int wz = Integer.parseInt(parts[1].trim());
            int wy = parts.length >= 3 ? Integer.parseInt(parts[2].trim()) : 80;
            String biomeId = "custom:coord";
            if (field != null) {
                if (parts.length < 3) {
                    wy = Math.round(field.pyramid().sampleHeightBilinear(wx, wz));
                }
                int bi = field.pyramid().sampleBiomeIndex(wx, wz);
                String[] pal = field.grid().biomePalette();
                if (bi >= 0 && bi < pal.length) {
                    biomeId = pal[bi];
                }
            }
            out.add(new Poi(
                    idx,
                    String.format("poi_%02d_custom", idx),
                    "custom_coord",
                    "Custom (" + wx + ", " + wz + ")",
                    wx, wy, wz, biomeId, wy, null
            ));
            idx++;
        }
        return out;
    }

    public static List<Poi> loadLockedPoiFile(Path poiFile) throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(poiFile, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray arr = root.getAsJsonArray("pois");
        List<Poi> out = new ArrayList<>();
        if (arr == null) {
            return out;
        }
        int idx = 1;
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            String id = o.has("id") ? o.get("id").getAsString() : String.format("poi_%02d", idx);
            String kind = o.has("kind") ? o.get("kind").getAsString() : "locked";
            String title = o.has("title") ? o.get("title").getAsString() : kind;
            int x = o.get("x").getAsInt();
            int y = o.get("y").getAsInt();
            int z = o.get("z").getAsInt();
            String biome = o.has("biome") ? o.get("biome").getAsString() : "unknown:biome";
            double metric = o.has("metric") ? o.get("metric").getAsDouble() : 0.0;
            List<CameraSpec> cams = null;
            if (o.has("cameras") && o.get("cameras").isJsonArray()) {
                cams = new ArrayList<>();
                for (JsonElement ce : o.getAsJsonArray("cameras")) {
                    JsonObject co = ce.getAsJsonObject();
                    JsonArray pos = co.getAsJsonArray("pos");
                    JsonArray tgt = co.getAsJsonArray("target");
                    cams.add(new CameraSpec(
                            co.get("id").getAsString(),
                            co.has("label") ? co.get("label").getAsString() : co.get("id").getAsString(),
                            pos.get(0).getAsFloat(), pos.get(1).getAsFloat(), pos.get(2).getAsFloat(),
                            tgt.get(0).getAsFloat(), tgt.get(1).getAsFloat(), tgt.get(2).getAsFloat(),
                            co.has("fov") ? co.get("fov").getAsFloat() : 58.0F,
                            co.has("mode") ? co.get("mode").getAsString() : "textured"
                    ));
                }
            }
            out.add(new Poi(idx, id, kind, title, x, y, z, biome, metric, cams));
            idx++;
        }
        return out;
    }

    /**
     * Searches inside an already-built {@link VoxelVolume} for a spacious subterranean cave chamber
     * ({@code y < surfaceY - 8}, horizontal clearance {@code >= 3}, vertical clearance {@code >= 2},
     * clear of fluids) for the cave camera. Returns {@code null} if no natural cave exists.
     */
    public static int @Nullable [] findBestCaveOrigin(VoxelVolume vol, int poiX, int poiY, int poiZ) {
        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        int bestScore = -1;

        int minX = Math.max(vol.minBlockX() + 6, poiX - 36);
        int maxX = Math.min(vol.maxBlockX() - 6, poiX + 36);
        int minZ = Math.max(vol.minBlockZ() + 6, poiZ - 36);
        int maxZ = Math.min(vol.maxBlockZ() - 6, poiZ + 36);

        for (int wz = minZ; wz <= maxZ; wz += 3) {
            for (int wx = minX; wx <= maxX; wx += 3) {
                int surfY = vol.surfaceY(wx, wz);
                int topCaveY = Math.min(vol.maxBlockY() - 4, surfY - 8);
                int botCaveY = Math.max(vol.minBlockY() + 4, surfY - 64);
                if (topCaveY <= botCaveY + 3) {
                    continue;
                }
                for (int wy = topCaveY; wy >= botCaveY; wy -= 2) {
                    if (!isOpenCaveAir(vol, wx, wy, wz)) {
                        continue;
                    }
                    // Verify vertical clearance >= 2 and horizontal clearance >= 3
                    if (!isOpenCaveAir(vol, wx, wy + 1, wz) || !isOpenCaveAir(vol, wx, wy + 2, wz)) {
                        continue;
                    }
                    int clear = 0;
                    for (int dz = -2; dz <= 2; dz++) {
                        for (int dx = -2; dx <= 2; dx++) {
                            if (isOpenCaveAir(vol, wx + dx, wy + 1, wz + dz)) {
                                clear++;
                            }
                        }
                    }
                    if (clear >= 13) {
                        int distPenalty = (Math.abs(wx - poiX) + Math.abs(wz - poiZ)) / 6;
                        int score = clear * 4 - distPenalty;
                        if (score > bestScore) {
                            bestScore = score;
                            bestX = wx;
                            bestY = wy + 1;
                            bestZ = wz;
                        }
                    }
                }
            }
        }
        return bestScore >= 0 ? new int[]{bestX, bestY, bestZ} : null;
    }

    private static boolean isOpenCaveAir(VoxelVolume vol, int wx, int wy, int wz) {
        int pal = vol.getPaletteAt(wx, wy, wz);
        if (pal == 0) {
            return true;
        }
        byte flags = vol.palFlags(pal);
        return (flags & VoxelTextureBank.BIT_OPAQUE) == 0 && (flags & VoxelTextureBank.BIT_TRANSLUCENT_FLUID) == 0;
    }

    @FunctionalInterface
    private interface GridScorer {
        double score(int gx, int gz);
    }

    private static int @Nullable [] findBestCandidate(
            int res,
            int margin,
            short[] h,
            short @Nullable [] ceil,
            int minY,
            boolean hasCeiling,
            boolean isVoid,
            List<Poi> existing,
            boolean ignoreSpacing,
            GridScorer scorer
    ) {
        int bestGx = -1;
        int bestGz = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        int minSpacingCellsSq = (MIN_SPACING_BLOCKS / 16) * (MIN_SPACING_BLOCKS / 16);

        // Precompute existing grid coordinates
        int exCount = existing.size();
        int[] exX = new int[exCount];
        int[] exZ = new int[exCount];
        for (int i = 0; i < exCount; i++) {
            exX[i] = existing.get(i).x();
            exZ[i] = existing.get(i).z();
        }
        int step = 16;
        int halfSpan = ((res - 1) * step) / 2;

        for (int gz = margin; gz < res - margin; gz++) {
            int row = gz * res;
            int wz = -halfSpan + gz * step;
            for (int gx = margin; gx < res - margin; gx++) {
                int idx = row + gx;
                int y = h[idx];
                if (isVoid && y <= minY) {
                    continue;
                }
                if (hasCeiling && ceil != null && (ceil[idx] - y) < 8) {
                    continue;
                }
                if (!ignoreSpacing && exCount > 0) {
                    int wx = -halfSpan + gx * step;
                    boolean tooClose = false;
                    for (int e = 0; e < exCount; e++) {
                        int ddx = wx - exX[e];
                        int ddz = wz - exZ[e];
                        if (ddx * ddx + ddz * ddz < MIN_SPACING_BLOCKS * MIN_SPACING_BLOCKS) {
                            tooClose = true;
                            break;
                        }
                    }
                    if (tooClose) {
                        continue;
                    }
                }
                double s = scorer.score(gx, gz);
                if (s > bestScore) {
                    bestScore = s;
                    bestGx = gx;
                    bestGz = gz;
                }
            }
        }
        if (bestGx < 0 && !ignoreSpacing && minSpacingCellsSq > 0) {
            return findBestCandidate(res, margin, h, ceil, minY, hasCeiling, isVoid, existing, true, scorer);
        }
        return bestGx >= 0 ? new int[]{bestGx, bestGz} : null;
    }

    private static void addPoi(
            List<Poi> chosen,
            String kind,
            String title,
            int gx,
            int gz,
            dev.galacticraft.studio.engine.ProgressiveLodSampler.SurfaceGrid grid,
            String[] pal,
            double metric
    ) {
        int res = grid.gridRes();
        int idx = chosen.size() + 1;
        int wx = grid.minBlockX() + gx * grid.stepBlocks();
        int wz = grid.minBlockZ() + gz * grid.stepBlocks();
        int wy = grid.heights()[gz * res + gx];
        int bi = grid.biomeIdx()[gz * res + gx] & 0xFF;
        String bId = bi < pal.length ? pal[bi] : "unknown:biome";
        chosen.add(new Poi(
                idx,
                String.format("poi_%02d_%s", idx, kind),
                kind,
                title,
                wx, wy, wz,
                bId,
                Math.round(metric * 100.0) / 100.0,
                null
        ));
    }

    private static int localRelief5x5(int res, short[] h, int gx, int gz, int minY, boolean isVoid) {
        int minN = Integer.MAX_VALUE;
        int maxN = Integer.MIN_VALUE;
        for (int dz = -2; dz <= 2; dz++) {
            int r = (gz + dz) * res;
            for (int dx = -2; dx <= 2; dx++) {
                int v = h[r + gx + dx];
                if (isVoid && v <= minY) continue;
                if (v < minN) minN = v;
                if (v > maxN) maxN = v;
            }
        }
        return minN <= maxN ? (maxN - minN) : 0;
    }

    private static int countDistinctBiomes5x5(int res, byte[] bIdx, int gx, int gz) {
        Set<Integer> set = new HashSet<>(8);
        for (int dz = -2; dz <= 2; dz++) {
            int r = (gz + dz) * res;
            for (int dx = -2; dx <= 2; dx++) {
                set.add(bIdx[r + gx + dx] & 0xFF);
            }
        }
        return set.size();
    }

    private static int findRarestBiomeIndex(
            dev.galacticraft.studio.engine.ProgressiveLodSampler.SurfaceGrid grid,
            PlanetaryMacroScanner.MacroStats stats
    ) {
        String[] pal = grid.biomePalette();
        if (pal.length <= 1) {
            return -1;
        }
        String rarestId = null;
        double minPct = Double.POSITIVE_INFINITY;
        for (Map.Entry<String, Double> e : stats.biomeCoveragePct().entrySet()) {
            if (e.getValue() > 0.0 && e.getValue() < minPct) {
                minPct = e.getValue();
                rarestId = e.getKey();
            }
        }
        if (rarestId == null) {
            return -1;
        }
        for (int i = 0; i < pal.length; i++) {
            if (rarestId.equals(pal[i])) {
                return i;
            }
        }
        return -1;
    }

    private static @Nullable WorldgenOracle.DefectLocation pickWorstDefect(
            List<WorldgenOracle.DefectLocation> defects,
            long seed
    ) {
        if (defects == null || defects.isEmpty()) {
            return null;
        }
        WorldgenOracle.DefectLocation bestMatchSeed = null;
        WorldgenOracle.DefectLocation bestAny = null;
        for (WorldgenOracle.DefectLocation d : defects) {
            if (bestAny == null || d.severity() > bestAny.severity()) {
                bestAny = d;
            }
            if (d.seed() == seed && (bestMatchSeed == null || d.severity() > bestMatchSeed.severity())) {
                bestMatchSeed = d;
            }
        }
        return bestMatchSeed != null ? bestMatchSeed : bestAny;
    }

    private static String shortBiome(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
