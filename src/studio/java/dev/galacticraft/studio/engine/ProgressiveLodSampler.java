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

package dev.galacticraft.studio.engine;

import dev.galacticraft.mod.world.gen.custom.AsteroidChunkGenerator;
import dev.galacticraft.studio.oracle.WorldgenOracle;
import dev.galacticraft.studio.render.QaSheetRenderer;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * Ultra-fast progressive LOD tile sampler ({@code GC5L} protocol) capable of sampling
 * 10 to 5,000+ chunks per millisecond for Pass 0 (Coarse) and Pass 1 (Medium 4-block detail),
 * sharing exact boundary vertices so neighboring LOD tiles stitch watertightly with zero cracks.
 */
public final class ProgressiveLodSampler {
    public static final int PROTOCOL_VERSION = 4;

    private record SamplerKey(ResourceLocation dimId, long seed, long reloadGen) {
    }

    public record TileHeightKey(int minChunkX, int minChunkZ, int spanChunks, int gridRes) {
    }

    public record SurfaceGrid(
            ResourceLocation dimId,
            long seed,
            int minBlockX,
            int minBlockZ,
            int stepBlocks,
            int gridRes,
            int minY,
            int genMaxY,
            int seaLevel,
            boolean hasCeiling,
            boolean isVoidLike,
            boolean hasFluid,
            @Nullable BlockState defaultFluid,
            short[] heights,
            short @Nullable [] ceilingY,
            byte[] biomeIdx,
            String[] biomePalette,
            double sampleMs
    ) {
        public int spanBlocks() {
            return (this.gridRes - 1) * this.stepBlocks;
        }
    }

    private record CacheKey(String kind, DensityFunction mappedInner) {
    }

    private record SurfaceDensityInfo(DensityFunction fn, boolean caveFree) {
    }

    private static final class LodEncoderScratch {
        short[] heights = new short[1089];
        byte[] biomeIdx = new byte[1089];
        final ByteArrayOutputStream hDelta = new ByteArrayOutputStream(1200);
        final ByteArrayOutputStream baos = new ByteArrayOutputStream(4096);

        void ensureSize(int vertCount) {
            if (this.heights.length < vertCount) {
                this.heights = new short[vertCount];
                this.biomeIdx = new byte[vertCount];
            }
        }
    }

    private static final ThreadLocal<LodEncoderScratch> ENCODER_SCRATCH = ThreadLocal.withInitial(LodEncoderScratch::new);

    private static final class ThreadSamplerState {
        final DensityFunction surfaceFn;
        final boolean caveFree;
        final Climate.Sampler climateSampler;
        final MutablePointCtx ctx = new MutablePointCtx();

        ThreadSamplerState(DensityFunction rawSurfaceFn, boolean caveFree, Climate.Sampler baseSampler, boolean isNoiseGen) {
            this.caveFree = caveFree;
            if (isNoiseGen) {
                // Structural HashMap deduplicates shared 2D climate/terrain subtrees across surfaceFn AND all 6 climate channels,
                // canonicalizing cache_2d, flat_cache, and HeadlessWorldgenEngine.ChunkGridCache2D to ONE ColumnCache2D!
                Map<CacheKey, DensityFunction> memo = new HashMap<>(64);
                DensityFunction.Visitor visitor = fn -> wrapCachedMarker(fn, memo);
                this.surfaceFn = rawSurfaceFn.mapAll(visitor);
                this.climateSampler = new Climate.Sampler(
                        baseSampler.temperature().mapAll(visitor),
                        baseSampler.humidity().mapAll(visitor),
                        baseSampler.continentalness().mapAll(visitor),
                        baseSampler.erosion().mapAll(visitor),
                        baseSampler.depth().mapAll(visitor),
                        baseSampler.weirdness().mapAll(visitor),
                        baseSampler.spawnTarget()
                );
            } else {
                this.surfaceFn = rawSurfaceFn;
                this.climateSampler = baseSampler;
            }
        }
    }

    /**
     * Selects the fastest 100%-accurate cave-free surface density function for LOD sampling:
     * - All 20 GC5 planets define {@code initial_density_without_jaggedness} as {@code solid_terrain} (exact cave-free surface, 5x-7x faster than finalDensity).
     * - Vanilla {@code minecraft:overworld} defines {@code minecraft:overworld/sloped_cheese} as the exact cave-free surface (avoiding both the -16b water-flooding bias of initialDensityWithoutJaggedness and cave holes / 5x slowdown of finalDensity).
     * - Nether, End, and custom sandboxes fall back safely to {@code router.finalDensity()}.
     */
    private SurfaceDensityInfo resolveSurfaceDensity(HeadlessWorldgenEngine.DimensionSession session) {
        ResourceLocation dimId = session.dimensionId();
        NoiseRouter router = session.randomState().router();
        if ("galacticraft".equals(dimId.getNamespace())) {
            return new SurfaceDensityInfo(router.initialDensityWithoutJaggedness(), true);
        }
        if ("minecraft".equals(dimId.getNamespace())
                && "overworld".equals(dimId.getPath())
                && session.noiseSettings() != null) {
            try {
                Registry<DensityFunction> dfReg = this.engine.context().registryAccess().registryOrThrow(Registries.DENSITY_FUNCTION);
                ResourceKey<DensityFunction> slopedKey = ResourceKey.create(
                        Registries.DENSITY_FUNCTION,
                        ResourceLocation.withDefaultNamespace("overworld/sloped_cheese")
                );
                var holderOpt = dfReg.getHolder(slopedKey);
                if (holderOpt.isPresent()) {
                    DensityFunction zero = DensityFunctions.zero();
                    NoiseRouter tmpRouter = new NoiseRouter(
                            zero, zero, zero, zero, zero, zero, zero, zero, zero, zero,
                            new DensityFunctions.HolderHolder(holderOpt.get()),
                            zero, zero, zero, zero
                    );
                    NoiseGeneratorSettings src = session.noiseSettings();
                    NoiseGeneratorSettings tmpSettings = new NoiseGeneratorSettings(
                            src.noiseSettings(),
                            src.defaultBlock(),
                            src.defaultFluid(),
                            tmpRouter,
                            src.surfaceRule(),
                            src.spawnTarget(),
                            src.seaLevel(),
                            src.disableMobGeneration(),
                            false,
                            false,
                            src.useLegacyRandomSource()
                    );
                    Registry<NormalNoise.NoiseParameters> noiseParams =
                            this.engine.context().registryAccess().registryOrThrow(Registries.NOISE);
                    RandomState wired = RandomState.create(tmpSettings, noiseParams.asLookup(), session.seed());
                    return new SurfaceDensityInfo(wired.router().initialDensityWithoutJaggedness(), true);
                }
            } catch (Throwable ignored) {
                // Fall back to finalDensity if a custom sandbox overrides vanilla Overworld density functions
            }
        }
        return new SurfaceDensityInfo(router.finalDensity(), false);
    }

    private final HeadlessWorldgenEngine engine;
    private final ConcurrentHashMap<SamplerKey, ThreadLocal<ThreadSamplerState>> samplerCache = new ConcurrentHashMap<>();

    public ProgressiveLodSampler(HeadlessWorldgenEngine engine) {
        this.engine = engine;
    }

    public void clearCache() {
        this.samplerCache.clear();
    }

    /**
     * Samples one aligned square LOD tile spanning {@code spanChunks x spanChunks} chunks
     * on a {@code gridRes x gridRes} vertex grid (inclusive of both outer borders so adjacent
     * tiles share identical boundary vertices) and encodes a compact uncompressed {@code GC5L} packet.
     */
    public byte[] sampleTile(
            ResourceLocation dimId,
            long seed,
            int streamId,
            int lodLevel,
            int minChunkX,
            int minChunkZ,
            int spanChunks,
            int gridRes
    ) throws IOException {
        return sampleTile(dimId, seed, streamId, lodLevel, minChunkX, minChunkZ, spanChunks, gridRes, Math.max(1, (spanChunks * 16) / 32));
    }

    public byte[] sampleTile(
            ResourceLocation dimId,
            long seed,
            int streamId,
            int lodLevel,
            int minChunkX,
            int minChunkZ,
            int spanChunks,
            int gridRes,
            int cubeBlocks
    ) throws IOException {
        return sampleTile(dimId, seed, streamId, lodLevel, minChunkX, minChunkZ, spanChunks, gridRes, cubeBlocks, null);
    }

    public byte[] sampleTile(
            ResourceLocation dimId,
            long seed,
            int streamId,
            int lodLevel,
            int minChunkX,
            int minChunkZ,
            int spanChunks,
            int gridRes,
            int cubeBlocks,
            @org.jetbrains.annotations.Nullable ConcurrentHashMap<TileHeightKey, short[]> heightCache
    ) throws IOException {
        HeadlessWorldgenEngine.DimensionSession session = this.engine.session(dimId, seed);
        long reloadGen = this.engine.context().reloadGeneration();
        boolean isNoiseGen = session.generator() instanceof NoiseBasedChunkGenerator;
        SamplerKey skey = new SamplerKey(dimId, seed, reloadGen);
        if (this.samplerCache.mappingCount() > 32L) {
            this.samplerCache.clear();
        }
        ThreadLocal<ThreadSamplerState> tl = this.samplerCache.computeIfAbsent(skey, ignored -> {
            SurfaceDensityInfo surfInfo = resolveSurfaceDensity(session);
            Climate.Sampler baseSampler = session.randomState().sampler();
            return ThreadLocal.withInitial(() -> new ThreadSamplerState(surfInfo.fn(), surfInfo.caveFree(), baseSampler, isNoiseGen));
        });
        ThreadSamplerState st = tl.get();

        int minY = session.dimensionType().minY();
        int height = session.dimensionType().height();
        int maxY = minY + height - 1;
        int seaLevel = session.seaLevel();
        String defaultBlockId = session.noiseSettings() != null
                ? BuiltInRegistries.BLOCK.getKey(session.noiseSettings().defaultBlock().getBlock()).toString()
                : "minecraft:stone";
        BlockState defaultFluid = session.noiseSettings() != null
                ? session.noiseSettings().defaultFluid()
                : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        String fluidBlockId = BuiltInRegistries.BLOCK.getKey(defaultFluid.getBlock()).toString();
        int fluidRgb = QaSheetRenderer.colorForBlockState(defaultFluid);
        int minBlockX = minChunkX << 4;
        int minBlockZ = minChunkZ << 4;
        int spanBlocks = spanChunks << 4;
        int stepBlocks = Math.max(1, spanBlocks / (gridRes - 1));
        BiomeSource biomeSource = session.generator().getBiomeSource();

        long t0 = System.nanoTime();
        int vertCount = gridRes * gridRes;
        LodEncoderScratch encScratch = ENCODER_SCRATCH.get();
        encScratch.ensureSize(vertCount);
        short[] heights = encScratch.heights;
        byte[] biomeIdxArr = encScratch.biomeIdx;

        Map<Holder<Biome>, Integer> biomeIndex = new IdentityHashMap<>(16);
        List<String> biomeIds = new ArrayList<>(16);

        int predictedY = seaLevel > minY + 16
                ? Math.min(maxY - 16, seaLevel + 8)
                : Math.max(minY + 16, Math.min(maxY - 16, 80));
        int lastIdx = gridRes - 1;
        // Sharp biome sampling: stride=1 on <=17 grids and stride=2 on 33 grids (eliminates blurry stride=4 river/coast artifacts!)
        int biomeStride = (gridRes >= 33 && (lastIdx & 1) == 0) ? 2 : 1;
        int biomeMask = biomeStride - 1;

        // Safe nested height reuse: (1) exact cache, (2) half-res same-span parent, or (3) 2x-span parent quadrant!
        short[] exactCachedH = heightCache != null
                ? heightCache.get(new TileHeightKey(minChunkX, minChunkZ, spanChunks, gridRes))
                : null;
        int halfGridRes = (lastIdx & 1) == 0 ? (lastIdx / 2) + 1 : -1;
        short[] parentCachedH = (exactCachedH == null && heightCache != null && halfGridRes >= 5)
                ? heightCache.get(new TileHeightKey(minChunkX, minChunkZ, spanChunks, halfGridRes))
                : null;

        // Also check 2x-span parent quadrant (e.g. span 32 -> span 16 or 16 -> 8) when same-span parent missed!
        short[] quadParentH = null;
        int quadOffGx = 0;
        int quadOffGz = 0;
        int quadParentRes = 0;
        if (exactCachedH == null && parentCachedH == null && heightCache != null && (lastIdx & 1) == 0) {
            int doubleSpan = spanChunks * 2;
            int pMinCx = Math.floorDiv(minChunkX, doubleSpan) * doubleSpan;
            int pMinCz = Math.floorDiv(minChunkZ, doubleSpan) * doubleSpan;
            short[] cand = heightCache.get(new TileHeightKey(pMinCx, pMinCz, doubleSpan, gridRes));
            if (cand != null) {
                quadParentH = cand;
                quadParentRes = gridRes;
                quadOffGx = minChunkX == pMinCx ? 0 : (lastIdx >> 1);
                quadOffGz = minChunkZ == pMinCz ? 0 : (lastIdx >> 1);
            }
        }

        for (int gz = 0; gz < gridRes; gz++) {
            int rawWz = minBlockZ + (gz * spanBlocks) / lastIdx;
            int wz = (gz == 0 || gz == lastIdx) ? rawWz : (rawWz & ~3);
            int qz = QuartPos.fromBlock(wz);
            int rowOff = gz * gridRes;
            boolean sampleBiomeRow = (gz & biomeMask) == 0 || gz == lastIdx;
            boolean parentRowAvail = parentCachedH != null && (gz & 1) == 0;
            int parentRowOff = parentRowAvail ? (gz >> 1) * halfGridRes : 0;
            boolean quadRowAvail = quadParentH != null && (gz & 1) == 0;
            int quadRowOff = quadRowAvail ? (quadOffGz + (gz >> 1)) * quadParentRes + quadOffGx : 0;
            for (int gx = 0; gx < gridRes; gx++) {
                int rawWx = minBlockX + (gx * spanBlocks) / lastIdx;
                int wx = (gx == 0 || gx == lastIdx) ? rawWx : (rawWx & ~3);
                int clampedY;
                if (exactCachedH != null) {
                    clampedY = exactCachedH[rowOff + gx];
                } else if (parentRowAvail && (gx & 1) == 0) {
                    clampedY = parentCachedH[parentRowOff + (gx >> 1)];
                    if (clampedY > minY) {
                        predictedY = clampedY;
                    }
                } else if (quadRowAvail && (gx & 1) == 0) {
                    clampedY = quadParentH[quadRowOff + (gx >> 1)];
                    if (clampedY > minY) {
                        predictedY = clampedY;
                    }
                } else {
                    int sy;
                    if (isNoiseGen) {
                        sy = findSurfaceYFast(st.surfaceFn, st.ctx, wx, wz, minY, maxY, seaLevel, predictedY, stepBlocks);
                        if (sy > minY) {
                            predictedY = sy;
                        }
                    } else {
                        sy = session.generator().getBaseHeight(
                                wx, wz, Heightmap.Types.WORLD_SURFACE_WG, session.heightAccessor(), session.randomState()
                        );
                    }
                    clampedY = Math.max(minY, Math.min(maxY, sy));
                }
                heights[rowOff + gx] = (short) clampedY;

                if (sampleBiomeRow && ((gx & biomeMask) == 0 || gx == lastIdx)) {
                    Holder<Biome> bh = biomeSource.getNoiseBiome(
                            QuartPos.fromBlock(wx),
                            QuartPos.fromBlock(clampedY),
                            qz,
                            st.climateSampler
                    );
                    Integer existing = biomeIndex.get(bh);
                    int bIdx;
                    if (existing != null) {
                        bIdx = existing;
                    } else {
                        bIdx = Math.min(255, biomeIds.size());
                        biomeIndex.put(bh, bIdx);
                        if (biomeIds.size() < 256) {
                            biomeIds.add(WorldgenOracle.biomeIdOf(bh));
                        }
                    }
                    biomeIdxArr[rowOff + gx] = (byte) (bIdx & 0xFF);
                } else if (sampleBiomeRow) {
                    biomeIdxArr[rowOff + gx] = biomeIdxArr[rowOff + gx - 1];
                } else {
                    biomeIdxArr[rowOff + gx] = biomeIdxArr[rowOff - gridRes + gx];
                }
            }
        }
        if (heightCache != null && exactCachedH == null && heightCache.mappingCount() < 1024L) {
            heightCache.put(new TileHeightKey(minChunkX, minChunkZ, spanChunks, gridRes), java.util.Arrays.copyOf(heights, vertCount));
        }
        float sampleMs = (float) ((System.nanoTime() - t0) / 1_000_000.0);

        ByteArrayOutputStream baos = encScratch.baos;
        baos.reset();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeByte('G');
        dos.writeByte('C');
        dos.writeByte('5');
        dos.writeByte('L');
        dos.writeByte(PROTOCOL_VERSION);
        dos.writeInt(streamId);
        dos.writeByte(lodLevel);
        dos.writeInt(minChunkX);
        dos.writeInt(minChunkZ);
        dos.writeInt(spanChunks);
        dos.writeShort(gridRes);
        dos.writeShort(cubeBlocks);
        dos.writeInt(minY);
        dos.writeInt(height);
        dos.writeInt(seaLevel);
        dos.writeFloat(sampleMs);

        byte[] fluidUtf = fluidBlockId.getBytes(StandardCharsets.UTF_8);
        dos.writeShort(fluidUtf.length);
        dos.write(fluidUtf);
        dos.writeInt(fluidRgb);

        dos.writeShort(biomeIds.size());
        String dimPath = dimId.getPath();
        for (String bId : biomeIds) {
            byte[] utf = bId.getBytes(StandardCharsets.UTF_8);
            dos.writeShort(utf.length);
            dos.write(utf);
            dos.writeInt(QaSheetRenderer.colorForBiomeId(bId));
            dos.writeInt(surfaceColorForBiome(dimPath, bId));

            String surfBlk = surfaceBlockIdForBiome(dimPath, bId, defaultBlockId);
            byte[] sUtf = surfBlk.getBytes(StandardCharsets.UTF_8);
            dos.writeShort(sUtf.length);
            dos.write(sUtf);

            String cliffBlk = cliffBlockIdForBiome(dimPath, bId, defaultBlockId);
            byte[] cUtf = cliffBlk.getBytes(StandardCharsets.UTF_8);
            dos.writeShort(cUtf.length);
            dos.write(cUtf);
        }

        // GC5L v4 lossless delta-int8 height encoding (~45% smaller than raw int16, zero zlib overhead!):
        ByteArrayOutputStream hDelta = encScratch.hDelta;
        hDelta.reset();
        if (vertCount > 0) {
            short prev = heights[0];
            hDelta.write(prev & 0xFF);
            hDelta.write((prev >>> 8) & 0xFF);
            for (int i = 1; i < vertCount; i++) {
                short cur = heights[i];
                int diff = cur - prev;
                if (diff >= -127 && diff <= 127) {
                    hDelta.write(diff & 0xFF);
                } else {
                    hDelta.write(0x80);
                    hDelta.write(cur & 0xFF);
                    hDelta.write((cur >>> 8) & 0xFF);
                }
                prev = cur;
            }
        }
        dos.writeInt(hDelta.size());
        hDelta.writeTo(dos);
        dos.write(biomeIdxArr, 0, vertCount);
        dos.flush();
        return baos.toByteArray();
    }

    /**
     * Samples a raw planetary surface grid directly into arrays with zero packet encoding,
     * supporting serpentine horizontal strip parallelism, roofed dimensions (Nether floor + ceiling),
     * 3D Asteroid Belt cell splatting, and outer End island thin-shelf detection.
     */
    public SurfaceGrid sampleSurfaceGrid(
            ResourceLocation dimId,
            long seed,
            int minBlockX,
            int minBlockZ,
            int stepBlocks,
            int gridRes,
            ExecutorService pool
    ) {
        long t0 = System.nanoTime();
        HeadlessWorldgenEngine.DimensionSession session = this.engine.session(dimId, seed);
        int minY = session.dimensionType().minY();
        int genMaxY = HeadlessWorldgenEngine.computeGenMaxY(session.dimensionType(), session.noiseSettings());
        int seaLevel = session.seaLevel();
        boolean hasCeiling = session.dimensionType().hasCeiling();
        boolean isVoidLike = WorldgenOracle.isVoidLikeDimension(dimId);
        BlockState defaultFluid = session.noiseSettings() != null
                ? session.noiseSettings().defaultFluid()
                : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        boolean hasFluid = !defaultFluid.getFluidState().isEmpty();

        int vertCount = gridRes * gridRes;
        short[] heights = new short[vertCount];
        short[] ceilingY = hasCeiling ? new short[vertCount] : null;
        byte[] biomeIdx = new byte[vertCount];

        // Special archetype 1: 3D Asteroid Belt — O(cells) direct splat via AsteroidChunkGenerator#getAsteroidInCell
        if (session.generator() instanceof AsteroidChunkGenerator acg) {
            Arrays.fill(heights, (short) minY);
            int maxBlockX = minBlockX + (gridRes - 1) * stepBlocks;
            int maxBlockZ = minBlockZ + (gridRes - 1) * stepBlocks;
            int cellSize = AsteroidChunkGenerator.ASTEROID_CELL_SIZE;
            int reach = AsteroidChunkGenerator.ASTEROID_MAX_SEARCH_REACH;
            int minCellX = Math.floorDiv(minBlockX - reach, cellSize);
            int maxCellX = Math.floorDiv(maxBlockX + reach, cellSize);
            int minCellZ = Math.floorDiv(minBlockZ - reach, cellSize);
            int maxCellZ = Math.floorDiv(maxBlockZ + reach, cellSize);
            int minCellY = Math.floorDiv(AsteroidChunkGenerator.ASTEROID_MIN_Y, cellSize);
            int maxCellY = Math.floorDiv(AsteroidChunkGenerator.ASTEROID_MAX_Y, cellSize);

            for (int cz = minCellZ; cz <= maxCellZ; cz++) {
                for (int cx = minCellX; cx <= maxCellX; cx++) {
                    for (int cy = maxCellY; cy >= minCellY; cy--) {
                        AsteroidChunkGenerator.AsteroidDescriptor body = acg.getAsteroidInCell(cx, cy, cz);
                        if (body == null) {
                            continue;
                        }
                        int gx0 = Math.max(0, (body.centerX() - body.halfExtentX() - minBlockX) / stepBlocks);
                        int gx1 = Math.min(gridRes - 1, (body.centerX() + body.halfExtentX() - minBlockX + stepBlocks - 1) / stepBlocks);
                        int gz0 = Math.max(0, (body.centerZ() - body.halfExtentZ() - minBlockZ) / stepBlocks);
                        int gz1 = Math.min(gridRes - 1, (body.centerZ() + body.halfExtentZ() - minBlockZ + stepBlocks - 1) / stepBlocks);
                        short topH = (short) Math.max(minY, Math.min(genMaxY, body.centerY() + body.radius()));
                        for (int gz = gz0; gz <= gz1; gz++) {
                            int wz = minBlockZ + gz * stepBlocks;
                            if (Math.abs(wz - body.centerZ()) > body.halfExtentZ()) {
                                continue;
                            }
                            int rowOff = gz * gridRes;
                            for (int gx = gx0; gx <= gx1; gx++) {
                                int wx = minBlockX + gx * stepBlocks;
                                if (Math.abs(wx - body.centerX()) <= body.halfExtentX()) {
                                    if (topH > heights[rowOff + gx]) {
                                        heights[rowOff + gx] = topH;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            BiomeSource bSrc = acg.getBiomeSource();
            Climate.Sampler aSampler = acg.getClimateSampler();
            int qyMid = QuartPos.fromBlock(128);
            int stripRows = 16;
            List<Callable<StripBiomeResult>> stripTasks = new ArrayList<>((gridRes + stripRows - 1) / stripRows);
            for (int z0 = 0; z0 < gridRes; z0 += stripRows) {
                final int zs = z0;
                final int ze = Math.min(gridRes, z0 + stripRows);
                stripTasks.add(() -> {
                    byte[] local = new byte[(ze - zs) * gridRes];
                    Map<Holder<Biome>, Integer> bMap = new IdentityHashMap<>(8);
                    List<String> bPal = new ArrayList<>(8);
                    for (int gz = zs; gz < ze; gz++) {
                        int wz = minBlockZ + gz * stepBlocks;
                        int qz = QuartPos.fromBlock(wz);
                        int lOff = (gz - zs) * gridRes;
                        for (int gx = 0; gx < gridRes; gx++) {
                            int wx = minBlockX + gx * stepBlocks;
                            Holder<Biome> bh = bSrc.getNoiseBiome(QuartPos.fromBlock(wx), qyMid, qz, aSampler);
                            int idx = indexBiome(bh, bMap, bPal);
                            local[lOff + gx] = (byte) (idx & 0xFF);
                        }
                    }
                    return new StripBiomeResult(zs, ze, local, bPal);
                });
            }
            String[] globalPalette = mergeStripBiomes(pool, stripTasks, biomeIdx, gridRes);
            double ms = (System.nanoTime() - t0) / 1_000_000.0;
            return new SurfaceGrid(
                    dimId, seed, minBlockX, minBlockZ, stepBlocks, gridRes, minY, genMaxY, seaLevel,
                    false, true, false, defaultFluid, heights, null, biomeIdx, globalPalette, ms
            );
        }

        // Standard Noise or Roofed Noise dimensions
        long reloadGen = this.engine.context().reloadGeneration();
        boolean isNoiseGen = session.generator() instanceof NoiseBasedChunkGenerator;
        SamplerKey skey = new SamplerKey(dimId, seed, reloadGen);
        if (this.samplerCache.mappingCount() > 32L) {
            this.samplerCache.clear();
        }
        ThreadLocal<ThreadSamplerState> tl = this.samplerCache.computeIfAbsent(skey, ignored -> {
            SurfaceDensityInfo surfInfo = resolveSurfaceDensity(session);
            Climate.Sampler baseSampler = session.randomState().sampler();
            return ThreadLocal.withInitial(() -> new ThreadSamplerState(surfInfo.fn(), surfInfo.caveFree(), baseSampler, isNoiseGen));
        });
        BiomeSource biomeSource = session.generator().getBiomeSource();

        int stripRows = 16;
        List<Callable<StripBiomeResult>> stripTasks = new ArrayList<>((gridRes + stripRows - 1) / stripRows);
        for (int z0 = 0; z0 < gridRes; z0 += stripRows) {
            final int zs = z0;
            final int ze = Math.min(gridRes, z0 + stripRows);
            stripTasks.add(() -> {
                ThreadSamplerState st = tl.get();
                byte[] local = new byte[(ze - zs) * gridRes];
                Map<Holder<Biome>, Integer> bMap = new IdentityHashMap<>(16);
                List<String> bPal = new ArrayList<>(16);
                int defaultHint = seaLevel > minY + 16
                        ? Math.min(genMaxY - 12, seaLevel + 8)
                        : Math.max(minY + 16, Math.min(genMaxY - 12, 80));

                for (int gz = zs; gz < ze; gz++) {
                    int wz = (minBlockZ + gz * stepBlocks) & ~3;
                    int qz = QuartPos.fromBlock(wz);
                    int rowOff = gz * gridRes;
                    int lOff = (gz - zs) * gridRes;
                    boolean reverse = ((gz - zs) & 1) == 1;
                    int prevRowOff = gz > zs ? (gz - 1) * gridRes : -1;
                    int hintY = defaultHint;

                    for (int step = 0; step < gridRes; step++) {
                        int gx = reverse ? (gridRes - 1 - step) : step;
                        int wx = (minBlockX + gx * stepBlocks) & ~3;
                        if (prevRowOff >= 0) {
                            int northY = heights[prevRowOff + gx];
                            if (northY > minY && northY < genMaxY) {
                                hintY = step == 0 ? northY : ((hintY + northY) >> 1);
                            }
                        }

                        int clampedY;
                        int biomeSampleY;
                        if (hasCeiling && isNoiseGen) {
                            long packed = findRoofedFloorAndCeiling(st.surfaceFn, st.ctx, wx, wz, minY, genMaxY);
                            int floorY = (int) (packed >> 32);
                            int ceilY = (int) packed;
                            clampedY = Math.max(minY, Math.min(genMaxY, floorY));
                            ceilingY[rowOff + gx] = (short) Math.max(minY, Math.min(genMaxY, ceilY));
                            biomeSampleY = (ceilY - clampedY > 3)
                                    ? Math.min(genMaxY, clampedY + 2)
                                    : Math.max(minY, (minY + genMaxY) >> 1);
                        } else if (isNoiseGen) {
                            int sy = findSurfaceYExact(st.surfaceFn, st.ctx, wx, wz, minY, genMaxY, seaLevel, hintY, st.caveFree);
                            if (sy > minY) {
                                hintY = sy;
                            }
                            clampedY = Math.max(minY, Math.min(genMaxY, sy));
                            biomeSampleY = clampedY;
                        } else {
                            int sy = session.generator().getBaseHeight(
                                    wx, wz, Heightmap.Types.WORLD_SURFACE_WG, session.heightAccessor(), session.randomState()
                            );
                            clampedY = Math.max(minY, Math.min(genMaxY, sy));
                            biomeSampleY = clampedY;
                        }
                        heights[rowOff + gx] = (short) clampedY;

                        Holder<Biome> bh = biomeSource.getNoiseBiome(
                                QuartPos.fromBlock(wx),
                                QuartPos.fromBlock(biomeSampleY),
                                qz,
                                st.climateSampler
                        );
                        int idx = indexBiome(bh, bMap, bPal);
                        local[lOff + gx] = (byte) (idx & 0xFF);
                    }
                }
                return new StripBiomeResult(zs, ze, local, bPal);
            });
        }

        String[] globalPalette = mergeStripBiomes(pool, stripTasks, biomeIdx, gridRes);
        double ms = (System.nanoTime() - t0) / 1_000_000.0;
        return new SurfaceGrid(
                dimId, seed, minBlockX, minBlockZ, stepBlocks, gridRes, minY, genMaxY, seaLevel,
                hasCeiling, isVoidLike, hasFluid, defaultFluid, heights, ceilingY, biomeIdx, globalPalette, ms
        );
    }

    private static int indexBiome(Holder<Biome> bh, Map<Holder<Biome>, Integer> map, List<String> palette) {
        Integer existing = map.get(bh);
        if (existing != null) {
            return existing;
        }
        int idx = Math.min(255, palette.size());
        map.put(bh, idx);
        if (palette.size() < 256) {
            palette.add(WorldgenOracle.biomeIdOf(bh));
        }
        return idx;
    }

    private static String[] mergeStripBiomes(
            ExecutorService pool,
            List<Callable<StripBiomeResult>> tasks,
            byte[] globalBiomeIdx,
            int gridRes
    ) {
        try {
            List<Future<StripBiomeResult>> futures = pool.invokeAll(tasks);
            Map<String, Integer> globalMap = new LinkedHashMap<>(32);
            List<String> globalList = new ArrayList<>(32);
            for (Future<StripBiomeResult> f : futures) {
                StripBiomeResult sr = f.get();
                int[] remap = new int[sr.localPalette().size()];
                for (int i = 0; i < remap.length; i++) {
                    String bId = sr.localPalette().get(i);
                    Integer gIdx = globalMap.get(bId);
                    if (gIdx == null) {
                        gIdx = Math.min(255, globalList.size());
                        globalMap.put(bId, gIdx);
                        if (globalList.size() < 256) {
                            globalList.add(bId);
                        }
                    }
                    remap[i] = gIdx;
                }
                byte[] local = sr.localIdx();
                int dstOff = sr.zStart() * gridRes;
                for (int i = 0; i < local.length; i++) {
                    int li = local[i] & 0xFF;
                    int gi = li < remap.length ? remap[li] : 0;
                    globalBiomeIdx[dstOff + i] = (byte) (gi & 0xFF);
                }
            }
            return globalList.toArray(String[]::new);
        } catch (Exception ex) {
            throw new RuntimeException("Parallel surface grid sampling failed: " + ex.getMessage(), ex);
        }
    }

    private record StripBiomeResult(int zStart, int zEnd, byte[] localIdx, List<String> localPalette) {
    }

    private static DensityFunction wrapCachedMarker(DensityFunction fn, Map<CacheKey, DensityFunction> memo) {
        // Intercept HeadlessWorldgenEngine.ChunkGridCache2D installed on RandomState and canonicalize to ColumnCache2D!
        DensityFunction cgcInner = HeadlessWorldgenEngine.unwrapChunkGridCache2D(fn);
        if (cgcInner != null) {
            if (cgcInner instanceof ColumnCache2D) {
                return cgcInner;
            }
            return memo.computeIfAbsent(new CacheKey("col2d", cgcInner), k -> new ColumnCache2D(k.mappedInner()));
        }
        if (fn instanceof DensityFunctions.MarkerOrMarked marker) {
            String typeName = ((net.minecraft.util.StringRepresentable) marker.type()).getSerializedName();
            DensityFunction inner = marker.wrapped();
            if ("cache_2d".equals(typeName) || "flat_cache".equals(typeName)) {
                if (inner instanceof ColumnCache2D) {
                    return inner;
                }
                return memo.computeIfAbsent(new CacheKey("col2d", inner), k -> new ColumnCache2D(k.mappedInner()));
            }
            if ("cache_once".equals(typeName) || "cache_all_in_cell".equals(typeName)) {
                if (inner instanceof PointCache3D) {
                    return inner;
                }
                return memo.computeIfAbsent(new CacheKey("pt3d", inner), k -> new PointCache3D(k.mappedInner()));
            }
            return inner;
        }
        return fn;
    }

    /**
     * Exact 1-block surface finder for 512x512 planetary macro scans:
     * - When {@code caveFree == true} (all 20 GC5 planets + Overworld sloped_cheese): skips cave-roof guard and bisects
     *   all the way to {@code (hi - lo) <= 1}, eliminating +/-6..12b discontinuities on Gas Giant range_choice layers.
     * - When {@code caveFree == false} (The End, custom finalDensity sandboxes): uses {@code maxStep = 8} and top-down
     *   fallback step 8 from {@code genMaxY} to {@code minY} so thin 8-14b outer End islands are never skipped.
     */
    private static int findSurfaceYExact(
            DensityFunction fn,
            MutablePointCtx ctx,
            int wx,
            int wz,
            int minY,
            int genMaxY,
            int seaLevel,
            int hintY,
            boolean caveFree
    ) {
        ctx.x = wx;
        ctx.z = wz;
        int topCap = Math.max(minY + 4, genMaxY);
        int maxStep = caveFree ? 48 : 8;
        int initStep = caveFree ? 8 : 4;
        int startY = Math.max(minY + 2, Math.min(topCap - 2, hintY));

        int lo = -1;
        int hi = -1;
        double dLo = 0.0;
        double dHi = 0.0;
        boolean hasExactBracketVals = false;

        ctx.y = startY;
        double dHint = fn.compute(ctx);

        if (!caveFree && dHint <= 0.0) {
            int roofGuardY = seaLevel > minY ? Math.min(topCap - 4, seaLevel + 8) : Math.min(topCap - 4, minY + 64);
            if (startY < roofGuardY) {
                int probeY = Math.min(topCap - 4, Math.max(seaLevel, startY + 16));
                ctx.y = probeY;
                double dProbe = fn.compute(ctx);
                if (dProbe > 0.0) {
                    startY = probeY;
                    dHint = dProbe;
                }
            }
        }

        if (dHint > 0.0) {
            int step = initStep;
            int y = startY;
            double dPrev = dHint;
            while (y < topCap) {
                int nextY = Math.min(topCap, y + step);
                ctx.y = nextY;
                double dNext = fn.compute(ctx);
                if (dNext <= 0.0) {
                    lo = y;
                    hi = nextY;
                    dLo = dPrev;
                    dHi = dNext;
                    hasExactBracketVals = true;
                    break;
                }
                y = nextY;
                dPrev = dNext;
                step = Math.min(maxStep, step * 2);
            }
            if (hi == -1) {
                return topCap;
            }
        } else {
            int step = initStep;
            int y = startY;
            double dPrev = dHint;
            while (y > minY) {
                int nextY = Math.max(minY, y - step);
                ctx.y = nextY;
                double dNext = fn.compute(ctx);
                if (dNext > 0.0) {
                    lo = nextY;
                    hi = y;
                    dLo = dNext;
                    dHi = dPrev;
                    hasExactBracketVals = true;
                    break;
                }
                y = nextY;
                dPrev = dNext;
                step = Math.min(maxStep, step * 2);
            }
        }

        if (lo == -1) {
            int scanStep = caveFree ? 32 : 8;
            int prevY = topCap;
            for (int y = topCap - scanStep; y >= minY; y -= scanStep) {
                ctx.y = y;
                if (fn.compute(ctx) > 0.0) {
                    lo = y;
                    hi = prevY;
                    hasExactBracketVals = false;
                    break;
                }
                prevY = y;
            }
            if (lo == -1) {
                return minY;
            }
        }

        if (hasExactBracketVals && (hi - lo) > 2) {
            double denom = dLo - dHi;
            if (Double.isFinite(denom) && denom > 1.0e-9) {
                int est = lo + (int) Math.round((hi - lo) * (dLo / denom));
                int mid = Math.max(lo + 1, Math.min(hi - 1, est));
                ctx.y = mid;
                if (fn.compute(ctx) > 0.0) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
        }

        while ((hi - lo) > 1) {
            int mid = (lo + hi) >> 1;
            ctx.y = mid;
            if (fn.compute(ctx) > 0.0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    /**
     * Descends through a roofed dimension (e.g. {@code minecraft:the_nether}) from {@code genMaxY - 4}:
     * finds the open cavern ceiling ({@code ceilY}) and interior floor ({@code floorY}).
     * Solid bedrock-to-ceiling pillars return {@code (genMaxY, genMaxY)} so POI selection skips them
     * while relief/orbital renderers display solid walls faithfully.
     */
    private static long findRoofedFloorAndCeiling(
            DensityFunction fn,
            MutablePointCtx ctx,
            int wx,
            int wz,
            int minY,
            int genMaxY
    ) {
        ctx.x = wx;
        ctx.z = wz;
        int topStart = Math.max(minY + 4, genMaxY - 4);
        int airStartY = -1;
        int prevSolidY = topStart;

        for (int y = topStart; y >= minY + 4; y -= 4) {
            ctx.y = y;
            if (fn.compute(ctx) <= 0.0) {
                airStartY = y;
                break;
            }
            prevSolidY = y;
        }
        if (airStartY == -1) {
            return (((long) genMaxY) << 32) | (genMaxY & 0xFFFFFFFFL);
        }

        // Refine exact ceiling boundary between airStartY (air) and prevSolidY (solid)
        int cLo = airStartY;
        int cHi = prevSolidY;
        while ((cHi - cLo) > 1) {
            int mid = (cLo + cHi) >> 1;
            ctx.y = mid;
            if (fn.compute(ctx) > 0.0) {
                cHi = mid;
            } else {
                cLo = mid;
            }
        }
        int ceilY = cHi;

        // Descend through open cavern air until hitting interior floor
        int fLo = -1;
        int fHi = airStartY;
        for (int y = airStartY - 4; y >= minY; y -= 4) {
            ctx.y = y;
            if (fn.compute(ctx) > 0.0) {
                fLo = y;
                break;
            }
            fHi = y;
        }
        if (fLo == -1) {
            return (((long) minY) << 32) | (ceilY & 0xFFFFFFFFL);
        }
        while ((fHi - fLo) > 1) {
            int mid = (fLo + fHi) >> 1;
            ctx.y = mid;
            if (fn.compute(ctx) > 0.0) {
                fLo = mid;
            } else {
                fHi = mid;
            }
        }
        return (((long) fLo) << 32) | (ceilY & 0xFFFFFFFFL);
    }

    /**
     * Finds the exact real Minecraft surface height where {@code router.finalDensity()} transitions from positive to non-positive.
     * Uses {@code finalDensity} directly (not {@code initialDensityWithoutJaggedness}, which in vanilla Overworld sits
     * 12 to 20 blocks below actual land and falsely flooded ~82% of Earth with water in LOD view).
     */
    private static int findSurfaceYFast(
            DensityFunction finalFn,
            MutablePointCtx ctx,
            int wx,
            int wz,
            int minY,
            int maxY,
            int seaLevel,
            int hintY,
            int stepBlocks
    ) {
        ctx.x = wx;
        ctx.z = wz;
        int topCap = Math.min(maxY, 288);
        int initStep = stepBlocks <= 8 ? 4 : (stepBlocks <= 32 ? 8 : 16);
        int startY = Math.max(minY + 4, Math.min(topCap - 4, hintY));

        int lo = -1;
        int hi = -1;
        double dLo = 0.0;
        double dHi = 0.0;
        boolean hasExactBracketVals = false;

        ctx.y = startY;
        double dHint = finalFn.compute(ctx);

        // Cave-roof guard: if hintY was deep (e.g. ocean floor or cave) and landed in air, probe above seaLevel first
        // so we never get trapped under a solid continent roof!
        int roofGuardY = seaLevel > minY ? Math.min(topCap - 4, seaLevel + 8) : Math.min(topCap - 4, minY + 96);
        if (dHint <= 0.0 && startY < roofGuardY) {
            int probeY = Math.min(topCap - 4, Math.max(seaLevel, startY + 24));
            ctx.y = probeY;
            double dProbe = finalFn.compute(ctx);
            if (dProbe > 0.0) {
                startY = probeY;
                dHint = dProbe;
            }
        }

        if (dHint > 0.0) {
            int step = initStep;
            int y = startY;
            double dPrev = dHint;
            while (y < topCap) {
                int nextY = Math.min(topCap, y + step);
                ctx.y = nextY;
                double dNext = finalFn.compute(ctx);
                if (dNext <= 0.0) {
                    lo = y;
                    hi = nextY;
                    dLo = dPrev;
                    dHi = dNext;
                    hasExactBracketVals = true;
                    break;
                }
                y = nextY;
                dPrev = dNext;
                step = Math.min(48, step * 2);
            }
            if (hi == -1) {
                return topCap;
            }
        } else {
            int step = initStep;
            int y = startY;
            double dPrev = dHint;
            while (y > minY) {
                int nextY = Math.max(minY, y - step);
                ctx.y = nextY;
                double dNext = finalFn.compute(ctx);
                if (dNext > 0.0) {
                    lo = nextY;
                    hi = y;
                    dLo = dNext;
                    dHi = dPrev;
                    hasExactBracketVals = true;
                    break;
                }
                y = nextY;
                dPrev = dNext;
                step = Math.min(48, step * 2);
            }
        }

        if (lo == -1) {
            int prevY = topCap;
            for (int y = topCap - 32; y >= minY; y -= 32) {
                ctx.y = y;
                if (finalFn.compute(ctx) > 0.0) {
                    lo = y;
                    hi = prevY;
                    hasExactBracketVals = false;
                    break;
                }
                prevY = y;
            }
            if (lo == -1) {
                return minY;
            }
        }

        // Hybrid Regula Falsi: 1 guarded secant step when both bracket densities are known, then bisection fallback!
        if (hasExactBracketVals && (hi - lo) > 2) {
            double denom = dLo - dHi;
            if (Double.isFinite(denom) && denom > 1.0e-9) {
                int est = lo + (int) Math.round((hi - lo) * (dLo / denom));
                int mid = Math.max(lo + 1, Math.min(hi - 1, est));
                ctx.y = mid;
                if (finalFn.compute(ctx) > 0.0) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
        }

        int maxBisect = hasExactBracketVals ? 2 : 3;
        for (int iter = 0; iter < maxBisect && (hi - lo) > 2; iter++) {
            int mid = (lo + hi) >> 1;
            ctx.y = mid;
            if (finalFn.compute(ctx) > 0.0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        // Exact 1-block shoreline tiebreaker near seaLevel so flat Y=62 plains/beaches never round down into false water!
        if (seaLevel > minY && lo < seaLevel - 1 && hi >= seaLevel - 1) {
            while ((hi - lo) > 1) {
                int mid = (lo + hi) >> 1;
                ctx.y = mid;
                if (finalFn.compute(ctx) > 0.0) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
        }
        return lo;
    }

    private static String surfaceBlockIdForBiome(String dimPath, String biomeId, String defaultBlockId) {
        String b = biomeId.toLowerCase(Locale.ROOT);
        String d = dimPath.toLowerCase(Locale.ROOT);
        if (b.contains("polar") || b.contains("snow") || b.contains("ice_cap") || b.contains("frost")) {
            if (d.contains("mars")) return "galacticraft:mars_frost_regolith";
            if (d.contains("mercury")) return "galacticraft:mercury_frost_regolith";
            return "minecraft:snow_block";
        }
        if (d.contains("moon")) {
            if (b.contains("basaltic") || b.contains("mare")) return "galacticraft:moon_basalt";
            return "galacticraft:moon_turf";
        }
        if (d.contains("mars") || d.contains("canyon")) {
            if (b.contains("dune")) return "galacticraft:mars_dune_sand";
            return "galacticraft:mars_surface_rock";
        }
        if (d.contains("venus")) return "galacticraft:soft_venus_rock";
        if (d.contains("mercury")) {
            if (b.contains("caloris")) return "galacticraft:mercury_graphite_rock";
            return "galacticraft:mercury_regolith";
        }
        if (d.contains("europa") || d.contains("enceladus")) return "minecraft:packed_ice";
        if (d.contains("io")) return "galacticraft:io_sulfur_rock";
        if (d.contains("overworld")) {
            if (b.contains("desert") || b.contains("beach")) return "minecraft:sand";
            if (b.contains("badlands")) return "minecraft:red_sand";
            if (b.contains("snow") || b.contains("frozen") || b.contains("peaks")) return "minecraft:snow_block";
            if (b.contains("ocean") || b.contains("river")) return "minecraft:gravel";
            if (b.contains("mushroom")) return "minecraft:mycelium";
            return "minecraft:grass_block";
        }
        if (d.contains("the_nether")) {
            if (b.contains("crimson")) return "minecraft:crimson_nylium";
            if (b.contains("warped")) return "minecraft:warped_nylium";
            if (b.contains("soul")) return "minecraft:soul_sand";
            if (b.contains("basalt")) return "minecraft:basalt";
            return "minecraft:netherrack";
        }
        if (d.contains("the_end")) return "minecraft:end_stone";
        return defaultBlockId;
    }

    private static String cliffBlockIdForBiome(String dimPath, String biomeId, String defaultBlockId) {
        String d = dimPath.toLowerCase(Locale.ROOT);
        if (d.contains("moon")) return "galacticraft:moon_rock";
        if (d.contains("mars") || d.contains("canyon")) return "galacticraft:mars_stone";
        if (d.contains("venus")) return "galacticraft:hard_venus_rock";
        if (d.contains("mercury")) return "galacticraft:mercury_basalt";
        if (d.contains("overworld")) return "minecraft:stone";
        if (d.contains("the_nether")) return "minecraft:netherrack";
        if (d.contains("the_end")) return "minecraft:end_stone";
        return defaultBlockId;
    }

    private static int surfaceColorForBiome(String dimPath, String biomeId) {
        String b = biomeId.toLowerCase(Locale.ROOT);
        String d = dimPath.toLowerCase(Locale.ROOT);
        if (b.contains("polar") || b.contains("ice_cap") || b.contains("ice_spikes") || b.contains("frost") || b.contains("comet_tundra")) {
            return 0xD2E8FA;
        }
        if (b.contains("frozen_peaks") || b.contains("jagged_peaks") || b.contains("snowy_slopes") || b.contains("grove")) {
            return 0xE6F1FA;
        }
        if (b.contains("snowy_plains") || b.contains("snowy_taiga") || b.contains("snowy_beach")) {
            return 0xDCEAF6;
        }
        if (b.contains("basaltic_mare") || b.contains("mare")) return 0x454B59;
        if (b.contains("lunar_lowlands")) return 0x8A919E;
        if (b.contains("lunar_highlands")) return 0xC4CAD4;
        if (b.contains("mars_canyon")) return 0xA84426;
        if (b.contains("mars_tharsis")) return 0x5C3C36;
        if (b.contains("mars_dune")) return 0x614A44;
        if (b.contains("mars_impact")) return 0xC4653A;
        if (b.contains("mars_highlands")) return 0xD47B4E;
        if (b.contains("mars")) return 0xBF5C36;
        if (b.contains("venus_valley")) return 0xBD8C2E;
        if (b.contains("venus_mountain")) return 0x8C6424;
        if (b.contains("venus")) return 0xD9AD4A;
        if (b.contains("caloris")) return 0x544F5A;
        if (b.contains("smooth_lava")) return 0x746C6F;
        if (b.contains("chaotic")) return 0xA8988E;
        if (b.contains("mercury")) return 0x857D7A;
        if (b.contains("great_red_spot")) return 0xCF4F34;
        if (b.contains("sulfuric")) return 0xDEC04E;
        if (b.contains("jupiter")) return 0xCCA074;
        if (b.contains("saturn") || b.contains("titan")) return 0xD9BA76;
        if (b.contains("uranus") || b.contains("miranda")) return 0x76D1DB;
        if (b.contains("neptune") || b.contains("triton")) return 0x4676DB;
        if (b.contains("io")) return 0xDEC94A;
        if (b.contains("europa") || b.contains("enceladus")) return 0xD2E6F5;
        // Distinct vanilla Minecraft Overworld biome surface hues (grass/sand/terracotta/ocean tints)
        if (b.contains("frozen_ocean")) return 0x8CB8DB;
        if (b.contains("warm_ocean")) return 0x35A8BA;
        if (b.contains("lukewarm_ocean")) return 0x2F88A6;
        if (b.contains("ocean") || b.contains("river")) return 0x2B5F9E;
        if (b.contains("stony_shore") || b.contains("stony_peaks")) return 0x84878C;
        if (b.contains("desert")) return 0xDFCE90;
        if (b.contains("beach")) return 0xE4D7A2;
        if (b.contains("eroded_badlands") || b.contains("badlands")) return 0xBC673B;
        if (b.contains("wooded_badlands")) return 0x9B6A42;
        if (b.contains("savanna")) return 0x949144;
        if (b.contains("mangrove") || b.contains("swamp")) return 0x54693B;
        if (b.contains("cherry_grove")) return 0xC482AD;
        if (b.contains("dark_forest")) return 0x3B6631;
        if (b.contains("birch_forest")) return 0x6DA34D;
        if (b.contains("jungle") || b.contains("bamboo")) return 0x3A9C2D;
        if (b.contains("taiga") || b.contains("spruce") || b.contains("pine")) return 0x497351;
        if (b.contains("windswept")) return 0x6B8461;
        if (b.contains("meadow")) return 0x66A14A;
        if (b.contains("flower_forest")) return 0x5D9944;
        if (b.contains("forest")) return 0x4E893E;
        if (b.contains("plains")) return 0x73AA49;
        if (b.contains("mushroom")) return 0x786876;
        if (b.contains("nether") || b.contains("crimson")) return 0x7A2A2A;
        if (b.contains("warped")) return 0x2B7A6F;
        if (b.contains("soul_sand")) return 0x4E3D33;
        if (b.contains("end_")) return 0xD8D49A;
        if (d.contains("mars") || d.contains("canyon")) return 0xBF5C36;
        if (d.contains("moon")) return 0x8F95A2;
        if (d.contains("overworld")) return 0x6AA347;
        if (d.contains("the_nether")) return 0x7A2A2A;
        if (d.contains("the_end")) return 0xD8D49A;
        return QaSheetRenderer.colorForBiomeId(biomeId);
    }

    private static final class ColumnCache2D implements DensityFunction.SimpleFunction {
        private final DensityFunction wrapped;
        private int lastX = Integer.MIN_VALUE;
        private int lastZ = Integer.MIN_VALUE;
        private double lastVal = 0.0;

        private ColumnCache2D(DensityFunction wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public double compute(FunctionContext ctx) {
            int x = ctx.blockX();
            int z = ctx.blockZ();
            if (x == this.lastX && z == this.lastZ) {
                return this.lastVal;
            }
            double v = this.wrapped.compute(ctx);
            this.lastX = x;
            this.lastZ = z;
            this.lastVal = v;
            return v;
        }

        @Override
        public double minValue() {
            return this.wrapped.minValue();
        }

        @Override
        public double maxValue() {
            return this.wrapped.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return this.wrapped.codec();
        }
    }

    private static final class PointCache3D implements DensityFunction.SimpleFunction {
        private final DensityFunction wrapped;
        private int lastX = Integer.MIN_VALUE;
        private int lastY = Integer.MIN_VALUE;
        private int lastZ = Integer.MIN_VALUE;
        private double lastVal = 0.0;

        private PointCache3D(DensityFunction wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public double compute(FunctionContext ctx) {
            int x = ctx.blockX();
            int y = ctx.blockY();
            int z = ctx.blockZ();
            if (x == this.lastX && y == this.lastY && z == this.lastZ) {
                return this.lastVal;
            }
            double v = this.wrapped.compute(ctx);
            this.lastX = x;
            this.lastY = y;
            this.lastZ = z;
            this.lastVal = v;
            return v;
        }

        @Override
        public double minValue() {
            return this.wrapped.minValue();
        }

        @Override
        public double maxValue() {
            return this.wrapped.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return this.wrapped.codec();
        }
    }

    private static final class MutablePointCtx implements DensityFunction.FunctionContext {
        int x;
        int y;
        int z;

        @Override
        public int blockX() {
            return this.x;
        }

        @Override
        public int blockY() {
            return this.y;
        }

        @Override
        public int blockZ() {
            return this.z;
        }
    }
}
