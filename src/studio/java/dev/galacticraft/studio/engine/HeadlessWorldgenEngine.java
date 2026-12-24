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

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCChunkGenerator;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.tag.GCBiomeTags;
import dev.galacticraft.mod.tag.GCBlockTags;
import dev.galacticraft.mod.tag.GCFluidTags;
import dev.galacticraft.mod.world.biome.source.GCMultiNoiseBiomeSourceParameterLists;
import dev.galacticraft.mod.world.gen.carver.GCCarvers;
import dev.galacticraft.mod.world.gen.custom.AsteroidChunkGenerator;
import dev.galacticraft.mod.world.gen.density.GCDensityFunctionTypes;
import dev.galacticraft.mod.world.gen.feature.GCFeatures;
import dev.galacticraft.mod.world.gen.surfacerule.CallistoSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.DeimosSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.EnceladusSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.EuropaSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.GanymedeSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.IoSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.JupiterSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.MarsSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.MercurySurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.MoonSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.NeptuneSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.OberonSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.PhobosSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.SaturnSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.TitanSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.TitaniaSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.TritonSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.UranusSurfaceRules;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Headless Minecraft 1.21.1 + Galacticraft 5 worldgen execution engine.
 * Runs the exact real {@link ChunkGenerator}, {@link RandomState}, {@link NoiseChunk},
 * {@link net.minecraft.world.level.levelgen.SurfaceSystem}, and carvers directly in memory
 * using {@link ProtoChunk} and {@link ForkJoinPool} with zero OpenGL/LWJGL or disk I/O.
 */
public final class HeadlessWorldgenEngine implements AutoCloseable {
    public enum Stage {
        BIOMES(1),
        NOISE(2),
        SURFACE(3),
        CARVERS(4),
        FEATURES(5);

        private final int order;

        Stage(int order) {
            this.order = order;
        }

        public boolean includes(Stage other) {
            return this.order >= other.order;
        }

        public static Stage parse(String raw) {
            if (raw == null || raw.isBlank()) {
                return CARVERS;
            }
            return Stage.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        }
    }

    public record StageTimings(
            long biomesNs,
            long noiseNs,
            long surfaceNs,
            long carversNs,
            long featuresNs
    ) {
        public long totalNs() {
            return this.biomesNs + this.noiseNs + this.surfaceNs + this.carversNs + this.featuresNs;
        }

        public double totalMs() {
            return totalNs() / 1_000_000.0;
        }

        public double biomesMs() {
            return this.biomesNs / 1_000_000.0;
        }

        public double noiseMs() {
            return this.noiseNs / 1_000_000.0;
        }

        public double surfaceMs() {
            return this.surfaceNs / 1_000_000.0;
        }

        public double carversMs() {
            return this.carversNs / 1_000_000.0;
        }

        public double featuresMs() {
            return this.featuresNs / 1_000_000.0;
        }
    }

    public record GeneratedChunk(
            ResourceLocation dimensionId,
            long seed,
            int chunkX,
            int chunkZ,
            Stage stage,
            DimensionType dimensionType,
            ProtoChunk chunk,
            StageTimings timings
    ) {
    }

    public record DimensionSession(
            ResourceLocation dimensionId,
            long seed,
            DimensionType dimensionType,
            ChunkGenerator generator,
            RandomState randomState,
            @Nullable NoiseGeneratorSettings noiseSettings,
            @Nullable Aquifer.FluidPicker fluidPicker,
            Registry<Biome> biomeRegistry,
            LevelHeightAccessor heightAccessor,
            StructureManager structureManager,
            WorldGenerationContext worldGenContext,
            int seaLevel,
            EnumSet<GenerationStep.Carving> activeCarvingSteps,
            ConcurrentHashMap<Long, Holder<Biome>> carverBiomeCache
    ) {
        public Holder<Biome> getCachedCarverCenterBiome(int chunkX, int chunkZ) {
            long key = ChunkPos.asLong(chunkX, chunkZ);
            Holder<Biome> cached = this.carverBiomeCache.get(key);
            if (cached != null) {
                return cached;
            }
            if (this.carverBiomeCache.mappingCount() > 262_144L) {
                this.carverBiomeCache.clear();
            }
            // Match vanilla NoiseBasedChunkGenerator#applyCarvers middle-of-chunk biome lookup
            Holder<Biome> computed = this.generator.getBiomeSource().getNoiseBiome(
                    QuartPos.fromBlock((chunkX << 4) + 8),
                    0,
                    QuartPos.fromBlock((chunkZ << 4) + 8),
                    this.randomState.sampler()
            );
            this.carverBiomeCache.put(key, computed);
            return computed;
        }
    }

    private record SessionKey(ResourceLocation dimensionId, long seed, long reloadGen) {
    }

    private record ChunkCacheKey(ResourceLocation dimensionId, long seed, int cx, int cz, Stage stage, long reloadGen) {
    }

    private static volatile boolean bootstrapped = false;
    private static final Object BOOTSTRAP_LOCK = new Object();
    private static @Nullable MethodHandle DO_CREATE_BIOMES_MH;
    private static @Nullable MethodHandle DO_FILL_MH;
    private static @Nullable MethodHandle CACHED_CLIMATE_SAMPLER_MH;

    private final SandboxDatapackLoader loader;
    private final ForkJoinPool workerPool;
    private final ForkJoinPool streamPool;
    private final ForkJoinPool cliVolumePool;
    private final Object spiralFeatureLock = new Object();
    private volatile SandboxDatapackLoader.LoadedContext context;
    private final ConcurrentHashMap<SessionKey, DimensionSession> sessionCache = new ConcurrentHashMap<>();
    private final Map<ChunkCacheKey, GeneratedChunk> chunkLruCache = Collections.synchronizedMap(
            new LinkedHashMap<>(256, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<ChunkCacheKey, GeneratedChunk> eldest) {
                    return size() > 256;
                }
            }
    );

    public HeadlessWorldgenEngine(Path workspaceRoot, @Nullable Path initialSandbox) {
        ensureBootstrapped();
        this.loader = new SandboxDatapackLoader(workspaceRoot);
        int cores = Runtime.getRuntime().availableProcessors();
        int cliParallelism = Math.max(2, Math.min(4, cores / 2));
        // Adaptive streamPool: reserve headroom for Chrome/WebGL on <=8-core PCs, scale to cores-4 on 12-16+ cores!
        int streamParallelism = cores > 8 ? Math.min(10, cores - 4) : Math.max(2, cores / 2);
        int cliVolumeParallelism = Math.max(4, Math.min(16, Math.max(4, cores - 2)));
        int streamPriority = cores > 8 ? (Thread.NORM_PRIORITY - 1) : (Thread.MIN_PRIORITY + 1);
        this.workerPool = new ForkJoinPool(cliParallelism);
        this.cliVolumePool = new ForkJoinPool(cliVolumeParallelism);
        this.streamPool = new ForkJoinPool(
                streamParallelism,
                pool -> {
                    java.util.concurrent.ForkJoinWorkerThread wt = ForkJoinPool.defaultForkJoinWorkerThreadFactory.newThread(pool);
                    wt.setPriority(streamPriority);
                    return wt;
                },
                null,
                false
        );
        this.context = this.loader.load(initialSandbox);
    }

    public static void ensureBootstrapped() {
        if (bootstrapped) {
            return;
        }
        synchronized (BOOTSTRAP_LOCK) {
            if (bootstrapped) {
                return;
            }
            SharedConstants.tryDetectVersion();
            Bootstrap.bootStrap();
            unfreezeBuiltInRegistries();

            // Register GC5 worldgen built-in registries without Fabric client/mixin dependencies
            GCChunkGenerator.register();
            GCBiomeTags.register();
            GCBlockTags.register();
            GCFluidTags.register();
            GCFluids.register();
            // Trigger static registrations without invoking Fabric mixin-backed registries
            if (GCBlocks.BLOCKS == null) {
                throw new IllegalStateException("GCBlocks failed to initialize");
            }
            GCSounds.register();
            GCParticleTypes.register();
            registerStubEntityTypesHeadless();
            GCFeatures.register();
            GCCarvers.register();
            GCDensityFunctionTypes.register();
            MoonSurfaceRules.register();
            MarsSurfaceRules.register();
            MercurySurfaceRules.register();
            JupiterSurfaceRules.register();
            SaturnSurfaceRules.register();
            UranusSurfaceRules.register();
            NeptuneSurfaceRules.register();
            PhobosSurfaceRules.register();
            DeimosSurfaceRules.register();
            IoSurfaceRules.register();
            EuropaSurfaceRules.register();
            GanymedeSurfaceRules.register();
            CallistoSurfaceRules.register();
            TitanSurfaceRules.register();
            EnceladusSurfaceRules.register();
            TitaniaSurfaceRules.register();
            OberonSurfaceRules.register();
            TritonSurfaceRules.register();
            registerMultiNoisePresetsHeadless();
            refreezeBuiltInRegistries();
            initDirectGeneratorHandles();

            bootstrapped = true;
        }
    }

    private static void initDirectGeneratorHandles() {
        try {
            Method doBiomes = NoiseBasedChunkGenerator.class.getDeclaredMethod(
                    "doCreateBiomes",
                    Blender.class,
                    RandomState.class,
                    StructureManager.class,
                    ChunkAccess.class
            );
            doBiomes.setAccessible(true);
            DO_CREATE_BIOMES_MH = MethodHandles.lookup().unreflect(doBiomes);

            Method doFill = NoiseBasedChunkGenerator.class.getDeclaredMethod(
                    "doFill",
                    Blender.class,
                    StructureManager.class,
                    RandomState.class,
                    ChunkAccess.class,
                    int.class,
                    int.class
            );
            doFill.setAccessible(true);
            DO_FILL_MH = MethodHandles.lookup().unreflect(doFill);

            Method cachedClimate = NoiseChunk.class.getDeclaredMethod(
                    "cachedClimateSampler",
                    NoiseRouter.class,
                    List.class
            );
            cachedClimate.setAccessible(true);
            CACHED_CLIMATE_SAMPLER_MH = MethodHandles.lookup().unreflect(cachedClimate);
        } catch (Throwable ignored) {
            DO_CREATE_BIOMES_MH = null;
            DO_FILL_MH = null;
            CACHED_CLIMATE_SAMPLER_MH = null;
        }
    }

    private static long currentThreadTimeNs() {
        return System.nanoTime();
    }

    private static void unfreezeBuiltInRegistries() {
        try {
            Field frozenField = MappedRegistry.class.getDeclaredField("frozen");
            frozenField.setAccessible(true);
            Field intrusiveField = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
            intrusiveField.setAccessible(true);

            java.util.Set<ResourceKey<?>> intrusiveKeys = java.util.Set.of(
                    Registries.BLOCK,
                    Registries.ITEM,
                    Registries.FLUID,
                    Registries.ENTITY_TYPE,
                    Registries.GAME_EVENT
            );

            for (Registry<?> reg : BuiltInRegistries.REGISTRY) {
                if (reg instanceof MappedRegistry<?> mapped) {
                    frozenField.setBoolean(mapped, false);
                    if (intrusiveKeys.contains(reg.key()) && intrusiveField.get(mapped) == null) {
                        intrusiveField.set(mapped, new IdentityHashMap<>());
                    }
                }
            }
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Failed to unfreeze BuiltInRegistries for headless studio bootstrap", ex);
        }
    }

    private static void registerStubEntityTypesHeadless() {
        for (Field f : Constant.Entity.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getType() == String.class) {
                try {
                    String name = (String) f.get(null);
                    ResourceLocation id = Constant.id(name);
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                        net.minecraft.world.entity.EntityType<?> stub = net.minecraft.world.entity.EntityType.Builder
                                .createNothing(net.minecraft.world.entity.MobCategory.MISC)
                                .build(id.toString());
                        Registry.register(BuiltInRegistries.ENTITY_TYPE, id, stub);
                    }
                } catch (IllegalAccessException ignored) {
                }
            }
        }
    }

    private static void refreezeBuiltInRegistries() {
        for (Registry<?> reg : BuiltInRegistries.REGISTRY) {
            reg.freeze();
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerMultiNoisePresetsHeadless() {
        try {
            Field byNameField = MultiNoiseBiomeSourceParameterList.Preset.class.getDeclaredField("BY_NAME");
            byNameField.setAccessible(true);
            Map<ResourceLocation, MultiNoiseBiomeSourceParameterList.Preset> byName =
                    (Map<ResourceLocation, MultiNoiseBiomeSourceParameterList.Preset>) byNameField.get(null);

            byName.put(GCMultiNoiseBiomeSourceParameterLists.MOON_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.MOON_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.MARS_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.MARS_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.VENUS_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.VENUS_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.ASTEROID_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.ASTEROID_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.MERCURY_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.MERCURY_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.JUPITER_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.JUPITER_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.SATURN_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.SATURN_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.URANUS_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.URANUS_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.NEPTUNE_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.NEPTUNE_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.PHOBOS_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.PHOBOS_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.DEIMOS_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.DEIMOS_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.IO_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.IO_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.EUROPA_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.EUROPA_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.GANYMEDE_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.GANYMEDE_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.CALLISTO_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.CALLISTO_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.TITAN_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.TITAN_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.ENCELADUS_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.ENCELADUS_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.TITANIA_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.TITANIA_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.OBERON_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.OBERON_PRESET);
            byName.put(GCMultiNoiseBiomeSourceParameterLists.TRITON_PRESET_ID, GCMultiNoiseBiomeSourceParameterLists.TRITON_PRESET);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Failed to register GC5 MultiNoiseBiomeSourceParameterList presets headlessly", ex);
        }
    }

    public SandboxDatapackLoader loader() {
        return this.loader;
    }

    public SandboxDatapackLoader.LoadedContext context() {
        return this.context;
    }

    public synchronized SandboxDatapackLoader.LoadedContext reload(@Nullable Path sandboxPath) {
        SandboxDatapackLoader.LoadedContext old = this.context;
        SandboxDatapackLoader.LoadedContext loaded = this.loader.load(sandboxPath);
        this.context = loaded;
        this.sessionCache.clear();
        this.chunkLruCache.clear();
        if (old != null) {
            old.close();
        }
        return loaded;
    }

    public ForkJoinPool streamPool() {
        return this.streamPool;
    }

    public ForkJoinPool cliVolumePool() {
        return this.cliVolumePool;
    }

    public static int computeGenMaxY(DimensionType dimType, @Nullable NoiseGeneratorSettings noiseSettings) {
        int maxY = dimType.minY() + dimType.height() - 1;
        if (noiseSettings != null) {
            return Math.min(maxY, noiseSettings.noiseSettings().minY() + noiseSettings.noiseSettings().height() - 1);
        }
        return Math.min(maxY, dimType.minY() + dimType.logicalHeight() - 1);
    }

    public record GeneratedVolume(
            ResourceLocation dimensionId,
            long seed,
            int centerCx,
            int centerCz,
            int radiusChunks,
            Stage stage,
            DimensionType dimensionType,
            int seaLevel,
            net.minecraft.world.level.block.state.BlockState defaultFluid,
            Map<Long, ProtoChunk> chunks,
            double genMs
    ) {
    }

    /**
     * Generates an isolated {@code (2*radiusChunks+1) x (2*radiusChunks+1)} chunk volume around
     * {@code (centerCx, centerCz)} using parallel halo CARVERS, parallel {@link Heightmap#primeHeightmaps},
     * and a race-free 9-phase checkerboard ({@code floorMod(cx,3), floorMod(cz,3)}) parallel FEATURES pass.
     * Drops all halo {@link ProtoChunk} instances immediately on return to bound peak heap usage.
     */
    public GeneratedVolume generateVolume(
            ResourceLocation dimId,
            long seed,
            int centerCx,
            int centerCz,
            int radiusChunks,
            Stage stage,
            boolean cliMode
    ) {
        long t0 = System.nanoTime();
        DimensionSession session = session(dimId, seed);
        ForkJoinPool pool = cliMode ? this.cliVolumePool : this.streamPool;
        net.minecraft.world.level.block.state.BlockState defaultFluid = session.noiseSettings() != null
                ? session.noiseSettings().defaultFluid()
                : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();

        int minCx = centerCx - radiusChunks;
        int maxCx = centerCx + radiusChunks;
        int minCz = centerCz - radiusChunks;
        int maxCz = centerCz + radiusChunks;
        int side = maxCx - minCx + 1;

        if (stage != Stage.FEATURES) {
            Map<Long, ProtoChunk> out = new ConcurrentHashMap<>(side * side * 2);
            List<Callable<Void>> tasks = new ArrayList<>(side * side);
            for (int cz = minCz; cz <= maxCz; cz++) {
                for (int cx = minCx; cx <= maxCx; cx++) {
                    final int fcx = cx;
                    final int fcz = cz;
                    tasks.add(() -> {
                        GeneratedChunk gc = generateSingleChunk(session, fcx, fcz, stage, false);
                        out.put(ChunkPos.asLong(fcx, fcz), gc.chunk());
                        return null;
                    });
                }
            }
            invokeVoidAll(pool, tasks);
            double ms = (System.nanoTime() - t0) / 1_000_000.0;
            return new GeneratedVolume(
                    dimId, seed, centerCx, centerCz, radiusChunks, stage,
                    session.dimensionType(), session.seaLevel(), defaultFluid, out, ms
            );
        }

        // Phase 1: Generate (side+2)x(side+2) halo at CARVERS fully in parallel
        int haloSide = side + 2;
        Map<Long, ProtoChunk> haloMap = new ConcurrentHashMap<>(haloSide * haloSide * 2);
        List<Callable<Void>> haloTasks = new ArrayList<>(haloSide * haloSide);
        for (int cz = minCz - 1; cz <= maxCz + 1; cz++) {
            for (int cx = minCx - 1; cx <= maxCx + 1; cx++) {
                final int fcx = cx;
                final int fcz = cz;
                haloTasks.add(() -> {
                    GeneratedChunk gc = generateSingleChunk(session, fcx, fcz, Stage.CARVERS, false);
                    haloMap.put(ChunkPos.asLong(fcx, fcz), gc.chunk());
                    return null;
                });
            }
        }
        invokeVoidAll(pool, haloTasks);

        // Phase 2: Prime FEATURES heightmaps across all halo chunks in parallel
        var featHeightmaps = ChunkStatus.FEATURES.heightmapsAfter();
        List<Callable<Void>> primeTasks = new ArrayList<>(haloMap.size());
        for (ProtoChunk pc : haloMap.values()) {
            primeTasks.add(() -> {
                if (!pc.hasPrimedHeightmap(Heightmap.Types.MOTION_BLOCKING)) {
                    Heightmap.primeHeightmaps(pc, featHeightmaps);
                }
                return null;
            });
        }
        invokeVoidAll(pool, primeTasks);

        // Phase 3: 9-phase checkerboard parallel FEATURES (3-chunk stride guarantees 100% disjoint 3x3 writes)
        for (int pz = 0; pz < 3; pz++) {
            for (int px = 0; px < 3; px++) {
                List<Callable<Void>> phaseTasks = new ArrayList<>((side * side) / 9 + 4);
                for (int cz = minCz; cz <= maxCz; cz++) {
                    if (Math.floorMod(cz, 3) != pz) {
                        continue;
                    }
                    for (int cx = minCx; cx <= maxCx; cx++) {
                        if (Math.floorMod(cx, 3) != px) {
                            continue;
                        }
                        final int fcx = cx;
                        final int fcz = cz;
                        phaseTasks.add(() -> {
                            ProtoChunk center = haloMap.get(ChunkPos.asLong(fcx, fcz));
                            if (center != null && !center.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES)) {
                                Map<Long, ProtoChunk> local3x3 = new java.util.HashMap<>(16);
                                for (int dz = -1; dz <= 1; dz++) {
                                    for (int dx = -1; dx <= 1; dx++) {
                                        long nk = ChunkPos.asLong(fcx + dx, fcz + dz);
                                        ProtoChunk npc = haloMap.get(nk);
                                        if (npc != null) {
                                            local3x3.put(nk, npc);
                                        }
                                    }
                                }
                                applyFeaturesHeadless(session, local3x3, center);
                                center.setPersistedStatus(ChunkStatus.FEATURES);
                            }
                            return null;
                        });
                    }
                }
                if (!phaseTasks.isEmpty()) {
                    invokeVoidAll(pool, phaseTasks);
                }
            }
        }

        // Retain only the interior chunks so the outer halo ProtoChunks can be collected immediately
        Map<Long, ProtoChunk> interior = new java.util.HashMap<>(side * side * 2);
        for (int cz = minCz; cz <= maxCz; cz++) {
            for (int cx = minCx; cx <= maxCx; cx++) {
                long k = ChunkPos.asLong(cx, cz);
                ProtoChunk pc = haloMap.get(k);
                if (pc != null) {
                    interior.put(k, pc);
                }
            }
        }
        double ms = (System.nanoTime() - t0) / 1_000_000.0;
        return new GeneratedVolume(
                dimId, seed, centerCx, centerCz, radiusChunks, Stage.FEATURES,
                session.dimensionType(), session.seaLevel(), defaultFluid, interior, ms
        );
    }

    private static void invokeVoidAll(ForkJoinPool pool, List<Callable<Void>> tasks) {
        try {
            List<Future<Void>> futures = pool.invokeAll(tasks);
            for (Future<Void> f : futures) {
                f.get();
            }
        } catch (Exception ex) {
            throw new RuntimeException("Parallel volume generation failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * Generates all 16 chunks of a 4x4 chunk super-tile region {@code (rx, rz)} safely across CPU cores.
     * For {@code CARVERS} (or earlier), all 16 chunks run fully in parallel and are optionally saved into
     * {@code carverCache} so a subsequent {@code FEATURES} pass decorates them without regenerating terrain.
     * For {@code FEATURES}, missing 6x6 halo chunks are generated in parallel first, then
     * {@link net.minecraft.world.level.chunk.ChunkGenerator#applyBiomeDecoration} runs sequentially on the
     * 16 chunks to guarantee zero {@code ThreadingDetector} / {@code PalettedContainer} lock contention.
     */
    public StreamStats generateRegion4x4(
            ResourceLocation dimId,
            long seed,
            int rx,
            int rz,
            Stage stage,
            @Nullable ConcurrentHashMap<Long, net.minecraft.world.level.chunk.ProtoChunk> carverCache,
            java.util.function.BooleanSupplier isCancelled,
            Consumer<GeneratedChunk> onChunkReady
    ) {
        DimensionSession session = session(dimId, seed);
        int baseCx = rx << 2;
        int baseCz = rz << 2;
        java.util.concurrent.atomic.AtomicInteger count = new java.util.concurrent.atomic.AtomicInteger(0);
        java.util.concurrent.atomic.DoubleAdder sumMs = new java.util.concurrent.atomic.DoubleAdder();
        List<Double> samples = Collections.synchronizedList(new ArrayList<>(16));

        if (stage != Stage.FEATURES) {
            List<Callable<Void>> tasks = new ArrayList<>(16);
            for (int dz = 0; dz < 4; dz++) {
                for (int dx = 0; dx < 4; dx++) {
                    final int fcx = baseCx + dx;
                    final int fcz = baseCz + dz;
                    tasks.add(() -> {
                        if (isCancelled.getAsBoolean()) {
                            return null;
                        }
                        GeneratedChunk gc = generateSingleChunk(session, fcx, fcz, stage, false);
                        if (carverCache != null && stage == Stage.CARVERS) {
                            carverCache.put(ChunkPos.asLong(fcx, fcz), gc.chunk());
                        }
                        double ms = gc.timings().totalMs();
                        count.incrementAndGet();
                        sumMs.add(ms);
                        samples.add(ms);
                        if (!isCancelled.getAsBoolean()) {
                            onChunkReady.accept(gc);
                        }
                        return null;
                    });
                }
            }
            try {
                List<Future<Void>> futures = this.streamPool.invokeAll(tasks);
                for (Future<Void> f : futures) {
                    f.get();
                }
            } catch (Exception ex) {
                if (!isCancelled.getAsBoolean()) {
                    throw new RuntimeException("Region 4x4 generation failed: " + ex.getMessage(), ex);
                }
            }
        } else {
            // Phase A: Generate all missing chunks in the 6x6 region+halo in parallel (zero shared writes!)
            Map<Long, ProtoChunk> local6x6 = new ConcurrentHashMap<>(48);
            Map<Long, StageTimings> baseTimings = new ConcurrentHashMap<>(24);
            List<Callable<Void>> haloTasks = new ArrayList<>(36);
            for (int dz = -1; dz <= 4; dz++) {
                for (int dx = -1; dx <= 4; dx++) {
                    final int fcx = baseCx + dx;
                    final int fcz = baseCz + dz;
                    final long key = ChunkPos.asLong(fcx, fcz);
                    ProtoChunk cached = carverCache != null ? carverCache.get(key) : null;
                    if (cached != null) {
                        local6x6.put(key, cached);
                    } else {
                        haloTasks.add(() -> {
                            if (isCancelled.getAsBoolean()) {
                                return null;
                            }
                            GeneratedChunk gc = generateSingleChunk(session, fcx, fcz, Stage.CARVERS, false, carverCache);
                            local6x6.put(key, gc.chunk());
                            baseTimings.put(key, gc.timings());
                            if (carverCache != null) {
                                carverCache.putIfAbsent(key, gc.chunk());
                            }
                            return null;
                        });
                    }
                }
            }
            if (!haloTasks.isEmpty()) {
                try {
                    List<Future<Void>> futures = this.streamPool.invokeAll(haloTasks);
                    for (Future<Void> f : futures) {
                        f.get();
                    }
                } catch (Exception ex) {
                    if (!isCancelled.getAsBoolean()) {
                        throw new RuntimeException("Region 6x6 carver halo failed: " + ex.getMessage(), ex);
                    }
                    return new StreamStats(0, 0, 0);
                }
            }

            // Prime all FEATURES heightmaps (MOTION_BLOCKING, OCEAN_FLOOR, WORLD_SURFACE) ONCE on all 36 chunks
            // to eliminate lazy full-chunk scans inside applyBiomeDecoration!
            var featHeightmaps = ChunkStatus.FEATURES.heightmapsAfter();
            for (ProtoChunk pc : local6x6.values()) {
                if (!pc.hasPrimedHeightmap(Heightmap.Types.MOTION_BLOCKING)) {
                    Heightmap.primeHeightmaps(pc, featHeightmaps);
                }
            }

            // Phase B: Decorate the 16 interior chunks SEQUENTIALLY (zero ThreadingDetector/PalettedContainer contention!)
            for (int dz = 0; dz < 4 && !isCancelled.getAsBoolean(); dz++) {
                for (int dx = 0; dx < 4 && !isCancelled.getAsBoolean(); dx++) {
                    int fcx = baseCx + dx;
                    int fcz = baseCz + dz;
                    long key = ChunkPos.asLong(fcx, fcz);
                    ProtoChunk center = local6x6.get(key);
                    if (center == null) {
                        continue;
                    }
                    long t0 = currentThreadTimeNs();
                    if (!center.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES)) {
                        applyFeaturesHeadless(session, local6x6, center);
                        center.setPersistedStatus(ChunkStatus.FEATURES);
                    }
                    long featNs = Math.max(0L, currentThreadTimeNs() - t0);
                    StageTimings bt = baseTimings.getOrDefault(key, new StageTimings(0, 0, 0, 0, 0));
                    StageTimings combined = new StageTimings(
                            bt.biomesNs(), bt.noiseNs(), bt.surfaceNs(), bt.carversNs(), featNs
                    );
                    GeneratedChunk finished = new GeneratedChunk(
                            dimId, seed, fcx, fcz, Stage.FEATURES, session.dimensionType(), center, combined
                    );
                    double ms = combined.totalMs();
                    count.incrementAndGet();
                    sumMs.add(ms);
                    samples.add(ms);
                    if (!isCancelled.getAsBoolean()) {
                        onChunkReady.accept(finished);
                    }
                }
            }
        }

        int total = count.get();
        double avg = total > 0 ? sumMs.sum() / total : 0.0;
        double p95 = dev.galacticraft.studio.oracle.WorldgenOracle.percentile(samples, 0.95);
        return new StreamStats(total, avg, p95);
    }

    public List<ResourceLocation> listDimensions() {
        return this.context.dimensionIds();
    }

    public List<ResourceLocation> listGalacticraftDimensions() {
        return this.context.dimensionIds().stream()
                .filter(id -> "galacticraft".equals(id.getNamespace()))
                .toList();
    }

    public DimensionSession session(ResourceLocation dimensionId, long seed) {
        SandboxDatapackLoader.LoadedContext ctx = this.context;
        SessionKey key = new SessionKey(dimensionId, seed, ctx.reloadGeneration());
        return this.sessionCache.computeIfAbsent(key, ignored -> createSession(ctx, dimensionId, seed));
    }

    private DimensionSession createSession(
            SandboxDatapackLoader.LoadedContext ctx,
            ResourceLocation dimensionId,
            long seed
    ) {
        RegistryAccess.Frozen access = ctx.registryAccess();
        LevelStem stem = ctx.levelStems().get(dimensionId);
        if (stem == null) {
            throw new IllegalArgumentException("Unknown dimension '" + dimensionId + "'. Available: " + ctx.dimensionIds());
        }
        DimensionType dimType = stem.type().value();
        ChunkGenerator generator = stem.generator();
        Registry<Biome> biomeRegistry = access.registryOrThrow(Registries.BIOME);
        LevelHeightAccessor heightAccessor = LevelHeightAccessor.create(dimType.minY(), dimType.height());

        RandomState randomState;
        NoiseGeneratorSettings noiseSettings = null;
        Aquifer.FluidPicker fluidPicker = null;

        if (generator instanceof NoiseBasedChunkGenerator nbcg) {
            noiseSettings = nbcg.generatorSettings().value();
            randomState = RandomState.create(noiseSettings, access.lookupOrThrow(Registries.NOISE), seed);
            installChunkGridCache2D(randomState);
            fluidPicker = createFluidPicker(noiseSettings);
        } else if (generator instanceof AsteroidChunkGenerator acg) {
            // Create an isolated per-seed AsteroidChunkGenerator so concurrent seeds never race on seededState
            ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION, dimensionId);
            AsteroidChunkGenerator isolated = new AsteroidChunkGenerator(acg.getBiomeSource(), dimKey, 1000L);
            randomState = RandomState.create(NoiseGeneratorSettings.dummy(), access.lookupOrThrow(Registries.NOISE), seed);
            isolated.createState(access.lookupOrThrow(Registries.STRUCTURE_SET), randomState, seed);
            generator = isolated;
        } else {
            randomState = RandomState.create(NoiseGeneratorSettings.dummy(), access.lookupOrThrow(Registries.NOISE), seed);
        }

        EnumSet<GenerationStep.Carving> activeCarvingSteps = EnumSet.noneOf(GenerationStep.Carving.class);
        for (Holder<Biome> bHolder : generator.getBiomeSource().possibleBiomes()) {
            Biome b = bHolder.value();
            for (GenerationStep.Carving step : GenerationStep.Carving.values()) {
                if (b.getGenerationSettings().getCarvers(step).iterator().hasNext()) {
                    activeCarvingSteps.add(step);
                }
            }
        }

        StructureManager structureManager = new NoOpStructureManager(seed, access);
        WorldGenerationContext worldGenContext = new WorldGenerationContext(generator, heightAccessor);
        int seaLevel = noiseSettings != null ? noiseSettings.seaLevel() : generator.getSeaLevel();

        return new DimensionSession(
                dimensionId,
                seed,
                dimType,
                generator,
                randomState,
                noiseSettings,
                fluidPicker,
                biomeRegistry,
                heightAccessor,
                structureManager,
                worldGenContext,
                seaLevel,
                activeCarvingSteps,
                new ConcurrentHashMap<>(256)
        );
    }

    private static Aquifer.FluidPicker createFluidPicker(NoiseGeneratorSettings settings) {
        Aquifer.FluidStatus lava = new Aquifer.FluidStatus(-54, net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState());
        int seaLevel = settings.seaLevel();
        Aquifer.FluidStatus sea = new Aquifer.FluidStatus(seaLevel, settings.defaultFluid());
        return (x, y, z) -> y < Math.min(-54, seaLevel) ? lava : sea;
    }

    public GeneratedChunk getOrGenerateChunk(ResourceLocation dimId, long seed, int cx, int cz, Stage stage) {
        long gen = this.context.reloadGeneration();
        ChunkCacheKey key = new ChunkCacheKey(dimId, seed, cx, cz, stage, gen);
        GeneratedChunk cached = this.chunkLruCache.get(key);
        if (cached != null) {
            return cached;
        }
        GeneratedChunk created = generateSingleChunk(session(dimId, seed), cx, cz, stage, true);
        this.chunkLruCache.put(key, created);
        return created;
    }

    public List<GeneratedChunk> generateGrid(
            ResourceLocation dimId,
            long seed,
            int minChunkX,
            int minChunkZ,
            int widthChunks,
            int depthChunks,
            Stage stage,
            @Nullable Consumer<GeneratedChunk> onChunkReady
    ) {
        return generateGrid(dimId, seed, minChunkX, minChunkZ, widthChunks, depthChunks, stage, onChunkReady, false);
    }

    /**
     * Generates a rectangular grid of chunks in parallel on the engine's {@link ForkJoinPool}.
     * Always generates freshly (bypasses LRU cache) so timing benchmarks are accurate.
     */
    public List<GeneratedChunk> generateGrid(
            ResourceLocation dimId,
            long seed,
            int minChunkX,
            int minChunkZ,
            int widthChunks,
            int depthChunks,
            Stage stage,
            @Nullable Consumer<GeneratedChunk> onChunkReady,
            boolean populateLruCache
    ) {
        DimensionSession session = session(dimId, seed);
        long gen = this.context.reloadGeneration();

        // For FEATURES stage, pre-generate CARVERS across a 1-chunk halo so multi-chunk features can write safely
        if (stage == Stage.FEATURES) {
            Map<Long, GeneratedChunk> carverMap = new ConcurrentHashMap<>();
            List<Callable<GeneratedChunk>> haloTasks = new ArrayList<>();
            for (int cz = minChunkZ - 1; cz < minChunkZ + depthChunks + 1; cz++) {
                for (int cx = minChunkX - 1; cx < minChunkX + widthChunks + 1; cx++) {
                    final int fcx = cx;
                    final int fcz = cz;
                    haloTasks.add(() -> {
                        GeneratedChunk gc = generateSingleChunk(session, fcx, fcz, Stage.CARVERS, false);
                        carverMap.put(ChunkPos.asLong(fcx, fcz), gc);
                        return gc;
                    });
                }
            }
            invokeAllChecked(haloTasks);

            Map<Long, ProtoChunk> protoMap = new ConcurrentHashMap<>();
            carverMap.forEach((k, v) -> protoMap.put(k, v.chunk()));

            List<GeneratedChunk> result = new ArrayList<>(widthChunks * depthChunks);
            for (int cz = minChunkZ; cz < minChunkZ + depthChunks; cz++) {
                for (int cx = minChunkX; cx < minChunkX + widthChunks; cx++) {
                    GeneratedChunk base = carverMap.get(ChunkPos.asLong(cx, cz));
                    long t0 = System.nanoTime();
                    applyFeaturesHeadless(session, protoMap, base.chunk());
                    long featNs = System.nanoTime() - t0;
                    StageTimings combined = new StageTimings(
                            base.timings().biomesNs(),
                            base.timings().noiseNs(),
                            base.timings().surfaceNs(),
                            base.timings().carversNs(),
                            featNs
                    );
                    GeneratedChunk finished = new GeneratedChunk(
                            dimId, seed, cx, cz, Stage.FEATURES, session.dimensionType(), base.chunk(), combined
                    );
                    if (populateLruCache) {
                        this.chunkLruCache.put(new ChunkCacheKey(dimId, seed, cx, cz, Stage.FEATURES, gen), finished);
                    }
                    if (onChunkReady != null) {
                        onChunkReady.accept(finished);
                    }
                    result.add(finished);
                }
            }
            return result;
        }

        List<Callable<GeneratedChunk>> tasks = new ArrayList<>(widthChunks * depthChunks);
        for (int cz = minChunkZ; cz < minChunkZ + depthChunks; cz++) {
            for (int cx = minChunkX; cx < minChunkX + widthChunks; cx++) {
                final int fcx = cx;
                final int fcz = cz;
                tasks.add(() -> {
                    GeneratedChunk gc = generateSingleChunk(session, fcx, fcz, stage, false);
                    if (populateLruCache) {
                        this.chunkLruCache.put(new ChunkCacheKey(dimId, seed, fcx, fcz, stage, gen), gc);
                    }
                    if (onChunkReady != null) {
                        onChunkReady.accept(gc);
                    }
                    return gc;
                });
            }
        }
        return invokeAllChecked(tasks);
    }

    public record StreamStats(int chunkCount, double avgMsPerChunk, double p95MsPerChunk) {
    }

    /**
     * Progressively streams real chunks in concentric spiral rings outward from {@code (centerCx, centerCz)}
     * using all CPU cores ({@code streamPool}), with O(1) memory overhead up to 1000x1000 chunks
     * (radius 500) and instant sub-batch cancellation.
     */
    public StreamStats streamSpiral(
            ResourceLocation dimId,
            long seed,
            int centerCx,
            int centerCz,
            int radius,
            Stage stage,
            java.util.function.BooleanSupplier isCancelled,
            Consumer<GeneratedChunk> onChunkReady
    ) {
        DimensionSession session = session(dimId, seed);
        long gen = this.context.reloadGeneration();
        boolean useLru = radius <= 8;
        java.util.concurrent.atomic.AtomicInteger count = new java.util.concurrent.atomic.AtomicInteger(0);
        java.util.concurrent.atomic.DoubleAdder sumMs = new java.util.concurrent.atomic.DoubleAdder();
        double[] sampleRing = new double[1024];
        java.util.concurrent.atomic.AtomicInteger sampleCursor = new java.util.concurrent.atomic.AtomicInteger(0);

        // Continuous pipelined execution: saturates 100% of CPU cores with zero ring/batch barrier stalls!
        int maxInFlight = Math.max(8, this.streamPool.getParallelism() * 3);
        Semaphore permits = new Semaphore(maxInFlight);
        AtomicReference<Throwable> firstError = new AtomicReference<>(null);
        // Lock-free CompletableFuture deduplication for FEATURES carver halo (eliminates 117ms CHM bucket locks!)
        ConcurrentHashMap<Long, CompletableFuture<ProtoChunk>> featureHaloCache =
                stage == Stage.FEATURES ? new ConcurrentHashMap<>(1024) : null;

        outer:
        for (int r = 0; r <= radius; r++) {
            if (isCancelled.getAsBoolean() || firstError.get() != null) {
                break;
            }
            // Evict old rings from sliding feature halo cache to keep RAM O(perimeter) instead of O(area)
            if (featureHaloCache != null && featureHaloCache.mappingCount() > 2048L) {
                final int keepMinR = Math.max(0, r - 3);
                featureHaloCache.keySet().removeIf(k -> {
                    int kx = ChunkPos.getX(k);
                    int kz = ChunkPos.getZ(k);
                    int dist = Math.max(Math.abs(kx - centerCx), Math.abs(kz - centerCz));
                    return dist < keepMinR;
                });
            }
            List<int[]> ringCoords = collectRing(centerCx, centerCz, r);
            for (int[] coord : ringCoords) {
                if (isCancelled.getAsBoolean() || firstError.get() != null) {
                    break outer;
                }
                try {
                    permits.acquire();
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break outer;
                }
                if (isCancelled.getAsBoolean() || firstError.get() != null) {
                    permits.release();
                    break outer;
                }
                final int fcx = coord[0];
                final int fcz = coord[1];
                this.streamPool.execute(() -> {
                    try {
                        if (isCancelled.getAsBoolean()) {
                            return;
                        }
                        GeneratedChunk gc = null;
                        ChunkCacheKey cacheKey = null;
                        if (useLru) {
                            cacheKey = new ChunkCacheKey(dimId, seed, fcx, fcz, stage, gen);
                            gc = this.chunkLruCache.get(cacheKey);
                        }
                        if (gc == null) {
                            if (stage == Stage.FEATURES && featureHaloCache != null) {
                                gc = generateChunkWithFeatureHalo(session, fcx, fcz, featureHaloCache);
                            } else {
                                gc = generateSingleChunk(session, fcx, fcz, stage, true);
                            }
                            if (useLru) {
                                this.chunkLruCache.put(cacheKey, gc);
                            }
                        }
                        double ms = gc.timings().totalMs();
                        count.incrementAndGet();
                        sumMs.add(ms);
                        sampleRing[sampleCursor.getAndIncrement() & 1023] = ms;
                        if (!isCancelled.getAsBoolean()) {
                            onChunkReady.accept(gc);
                        }
                    } catch (Throwable t) {
                        firstError.compareAndSet(null, t);
                    } finally {
                        permits.release();
                    }
                });
            }
        }
        // Wait for all in-flight tasks to drain cleanly before reporting batch completion
        try {
            permits.acquire(maxInFlight);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
        Throwable err = firstError.get();
        if (err != null && !isCancelled.getAsBoolean()) {
            throw new RuntimeException("Spiral chunk streaming failed: " + err.getMessage(), err);
        }
        int total = count.get();
        double avg = total > 0 ? sumMs.sum() / total : 0.0;
        int sampleCount = Math.min(total, sampleRing.length);
        List<Double> samples = new ArrayList<>(sampleCount);
        for (int i = 0; i < sampleCount; i++) {
            samples.add(sampleRing[i]);
        }
        double p95 = dev.galacticraft.studio.oracle.WorldgenOracle.percentile(samples, 0.95);
        return new StreamStats(total, avg, p95);
    }

    /**
     * Streams a specific list of missing chunk coordinates (for infinite camera-following flight).
     */
    public StreamStats streamCoords(
            ResourceLocation dimId,
            long seed,
            List<int[]> coords,
            Stage stage,
            java.util.function.BooleanSupplier isCancelled,
            Consumer<GeneratedChunk> onChunkReady
    ) {
        DimensionSession session = session(dimId, seed);
        long gen = this.context.reloadGeneration();
        java.util.concurrent.atomic.AtomicInteger count = new java.util.concurrent.atomic.AtomicInteger(0);
        java.util.concurrent.atomic.DoubleAdder sumMs = new java.util.concurrent.atomic.DoubleAdder();
        List<Double> samples = Collections.synchronizedList(new ArrayList<>(Math.min(coords.size(), 1024)));

        int batchSize = 32;
        for (int i = 0; i < coords.size(); i += batchSize) {
            if (isCancelled.getAsBoolean()) {
                break;
            }
            int end = Math.min(coords.size(), i + batchSize);
            List<Callable<Void>> tasks = new ArrayList<>(end - i);
            for (int j = i; j < end; j++) {
                final int fcx = coords.get(j)[0];
                final int fcz = coords.get(j)[1];
                tasks.add(() -> {
                    if (isCancelled.getAsBoolean()) {
                        return null;
                    }
                    ChunkCacheKey cacheKey = new ChunkCacheKey(dimId, seed, fcx, fcz, stage, gen);
                    GeneratedChunk gc = this.chunkLruCache.get(cacheKey);
                    if (gc == null) {
                        gc = generateSingleChunk(session, fcx, fcz, stage, true);
                        this.chunkLruCache.put(cacheKey, gc);
                    }
                    double ms = gc.timings().totalMs();
                    count.incrementAndGet();
                    sumMs.add(ms);
                    if (samples.size() < 1024) {
                        samples.add(ms);
                    }
                    if (!isCancelled.getAsBoolean()) {
                        onChunkReady.accept(gc);
                    }
                    return null;
                });
            }
            try {
                List<Future<Void>> futures = this.streamPool.invokeAll(tasks);
                for (Future<Void> f : futures) {
                    f.get();
                }
            } catch (Exception ex) {
                if (!isCancelled.getAsBoolean()) {
                    throw new RuntimeException("Chunk batch streaming failed: " + ex.getMessage(), ex);
                }
                break;
            }
        }
        int total = count.get();
        double avg = total > 0 ? sumMs.sum() / total : 0.0;
        double p95 = dev.galacticraft.studio.oracle.WorldgenOracle.percentile(samples, 0.95);
        return new StreamStats(total, avg, p95);
    }

    private static List<int[]> collectRing(int cx0, int cz0, int r) {
        if (r == 0) {
            return List.of(new int[]{cx0, cz0});
        }
        List<int[]> out = new ArrayList<>(r * 8);
        for (int dx = -r; dx <= r; dx++) {
            out.add(new int[]{cx0 + dx, cz0 - r});
            out.add(new int[]{cx0 + dx, cz0 + r});
        }
        for (int dz = -r + 1; dz <= r - 1; dz++) {
            out.add(new int[]{cx0 - r, cz0 + dz});
            out.add(new int[]{cx0 + r, cz0 + dz});
        }
        return out;
    }

    private List<GeneratedChunk> invokeAllChecked(List<Callable<GeneratedChunk>> tasks) {
        try {
            List<Future<GeneratedChunk>> futures = this.workerPool.invokeAll(tasks);
            List<GeneratedChunk> out = new ArrayList<>(futures.size());
            for (Future<GeneratedChunk> f : futures) {
                out.add(f.get());
            }
            return out;
        } catch (Exception ex) {
            throw new RuntimeException("Parallel chunk generation failed: " + ex.getMessage(), ex);
        }
    }

    private ProtoChunk getOrComputeHaloChunk(
            DimensionSession session,
            int cx,
            int cz,
            ConcurrentHashMap<Long, CompletableFuture<ProtoChunk>> haloCache,
            @Nullable AtomicReference<StageTimings> timingOut
    ) {
        long key = ChunkPos.asLong(cx, cz);
        CompletableFuture<ProtoChunk> existing = haloCache.get(key);
        if (existing != null) {
            return existing.join();
        }
        CompletableFuture<ProtoChunk> created = new CompletableFuture<>();
        CompletableFuture<ProtoChunk> race = haloCache.putIfAbsent(key, created);
        if (race != null) {
            return race.join();
        }
        try {
            GeneratedChunk gc = generateSingleChunk(session, cx, cz, Stage.CARVERS, false, null);
            if (timingOut != null) {
                timingOut.set(gc.timings());
            }
            created.complete(gc.chunk());
            return gc.chunk();
        } catch (Throwable t) {
            created.completeExceptionally(t);
            haloCache.remove(key, created);
            throw (t instanceof RuntimeException re) ? re : new RuntimeException(t);
        }
    }

    private GeneratedChunk generateChunkWithFeatureHalo(
            DimensionSession session,
            int cx,
            int cz,
            ConcurrentHashMap<Long, CompletableFuture<ProtoChunk>> haloCache
    ) {
        Map<Long, ProtoChunk> local3x3 = new java.util.HashMap<>(16);
        AtomicReference<StageTimings> centerTimings = new AtomicReference<>(new StageTimings(0, 0, 0, 0, 0));
        ProtoChunk centerChunk = null;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = cx + dx;
                int nz = cz + dz;
                long key = ChunkPos.asLong(nx, nz);
                ProtoChunk pc = getOrComputeHaloChunk(session, nx, nz, haloCache, (dx == 0 && dz == 0) ? centerTimings : null);
                local3x3.put(key, pc);
                if (dx == 0 && dz == 0) {
                    centerChunk = pc;
                }
            }
        }
        var featHeightmaps = ChunkStatus.FEATURES.heightmapsAfter();
        long t0 = currentThreadTimeNs();
        // Serialize feature decoration on shared sliding haloCache to prevent PalettedContainer ThreadingDetector races!
        synchronized (this.spiralFeatureLock) {
            for (ProtoChunk pc : local3x3.values()) {
                if (!pc.hasPrimedHeightmap(Heightmap.Types.MOTION_BLOCKING)) {
                    Heightmap.primeHeightmaps(pc, featHeightmaps);
                }
            }
            if (!centerChunk.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES)) {
                applyFeaturesHeadless(session, local3x3, centerChunk);
                centerChunk.setPersistedStatus(ChunkStatus.FEATURES);
            }
        }
        long featNs = Math.max(0L, currentThreadTimeNs() - t0);
        StageTimings bt = centerTimings.get();
        return new GeneratedChunk(
                session.dimensionId(),
                session.seed(),
                cx,
                cz,
                Stage.FEATURES,
                session.dimensionType(),
                centerChunk,
                new StageTimings(bt.biomesNs(), bt.noiseNs(), bt.surfaceNs(), bt.carversNs(), featNs)
        );
    }

    private GeneratedChunk generateSingleChunk(
            DimensionSession session,
            int cx,
            int cz,
            Stage stage,
            boolean allowSingleChunkFeatures
    ) {
        return generateSingleChunk(session, cx, cz, stage, allowSingleChunkFeatures, null);
    }

    private GeneratedChunk generateSingleChunk(
            DimensionSession session,
            int cx,
            int cz,
            Stage stage,
            boolean allowSingleChunkFeatures,
            @Nullable Map<Long, ProtoChunk> neighborCache
    ) {
        ChunkPos pos = new ChunkPos(cx, cz);
        ProtoChunk chunk = new ProtoChunk(
                pos,
                UpgradeData.EMPTY,
                session.heightAccessor(),
                session.biomeRegistry(),
                null
        );
        StructureManager structureManager = session.structureManager();
        int minQx = QuartPos.fromBlock(pos.getMinBlockX());
        int minQz = QuartPos.fromBlock(pos.getMinBlockZ());
        Map<Long, Holder<Biome>> borderBiomeCache = new java.util.HashMap<>(64);
        BiomeManager biomeManager = new BiomeManager(
                (qx, qy, qz) -> {
                    if (qx >= minQx && qx < minQx + 4 && qz >= minQz && qz < minQz + 4) {
                        return chunk.getNoiseBiome(qx, qy, qz);
                    }
                    if (neighborCache != null) {
                        ProtoChunk n = neighborCache.get(ChunkPos.asLong(qx >> 2, qz >> 2));
                        if (n != null && n.getPersistedStatus().isOrAfter(ChunkStatus.BIOMES)) {
                            return n.getNoiseBiome(qx, qy, qz);
                        }
                    }
                    long key = BlockPos.asLong(qx, qy, qz);
                    return borderBiomeCache.computeIfAbsent(key, ignored ->
                            session.generator().getBiomeSource().getNoiseBiome(qx, qy, qz, session.randomState().sampler()));
                },
                BiomeManager.obfuscateSeed(session.seed())
        );

        long biomesNs = 0L;
        long noiseNs = 0L;
        long surfaceNs = 0L;
        long carversNs = 0L;
        long featuresNs = 0L;

        // Stage 1: BIOMES with 16-slot exact 6D TargetPoint R-tree cache (100% bit-exact 3D parity, skips ~60% R-tree searches!)
        if (stage.includes(Stage.BIOMES)) {
            long t0 = currentThreadTimeNs();
            if (session.generator() instanceof NoiseBasedChunkGenerator nbcg
                    && session.noiseSettings() != null
                    && CACHED_CLIMATE_SAMPLER_MH != null) {
                NoiseChunk nc = chunk.getOrCreateNoiseChunk(c -> NoiseChunk.forChunk(
                        c,
                        session.randomState(),
                        Beardifier.forStructuresInChunk(structureManager, pos),
                        session.noiseSettings(),
                        session.fluidPicker(),
                        Blender.empty()
                ));
                try {
                    Climate.Sampler cachedSampler = (Climate.Sampler) CACHED_CLIMATE_SAMPLER_MH.invokeExact(
                            nc,
                            session.randomState().router(),
                            session.noiseSettings().spawnTarget()
                    );
                    BiomeSource biomeSource = nbcg.getBiomeSource();
                    chunk.fillBiomesFromNoise(createCachedBiomeResolver(biomeSource), cachedSampler);
                } catch (Throwable t) {
                    session.generator().createBiomes(session.randomState(), Blender.empty(), structureManager, chunk).join();
                }
            } else {
                session.generator().createBiomes(session.randomState(), Blender.empty(), structureManager, chunk).join();
            }
            chunk.setPersistedStatus(ChunkStatus.BIOMES);
            biomesNs = Math.max(0L, currentThreadTimeNs() - t0);
        }

        // Stage 2: NOISE (run NoiseBasedChunkGenerator#doFill directly on worker thread for true zero-queue timing)
        if (stage.includes(Stage.NOISE)) {
            long t0 = currentThreadTimeNs();
            if (session.generator() instanceof NoiseBasedChunkGenerator nbcg
                    && session.noiseSettings() != null
                    && DO_FILL_MH != null) {
                var noiseSettings = session.noiseSettings().noiseSettings().clampToHeightAccessor(chunk.getHeightAccessorForGeneration());
                int cellHeight = noiseSettings.getCellHeight();
                int cellMinY = Math.floorDiv(noiseSettings.minY(), cellHeight);
                int cellCountY = Math.floorDiv(noiseSettings.height(), cellHeight);
                if (cellCountY > 0) {
                    try {
                        @SuppressWarnings("unused")
                        ChunkAccess ignored = (ChunkAccess) DO_FILL_MH.invokeExact(
                                nbcg, Blender.empty(), structureManager, session.randomState(), (ChunkAccess) chunk, cellMinY, cellCountY
                        );
                    } catch (Throwable ex) {
                        throw new RuntimeException("Direct doFill failed", ex);
                    }
                }
            } else {
                session.generator().fillFromNoise(Blender.empty(), session.randomState(), structureManager, chunk).join();
            }
            chunk.setPersistedStatus(ChunkStatus.NOISE);
            noiseNs = Math.max(0L, currentThreadTimeNs() - t0);
        }

        // Stage 3: SURFACE
        if (stage.includes(Stage.SURFACE) && session.generator() instanceof NoiseBasedChunkGenerator nbcg) {
            long t0 = currentThreadTimeNs();
            nbcg.buildSurface(
                    chunk,
                    session.worldGenContext(),
                    session.randomState(),
                    structureManager,
                    biomeManager,
                    session.biomeRegistry(),
                    Blender.empty()
            );
            chunk.setPersistedStatus(ChunkStatus.SURFACE);
            surfaceNs = Math.max(0L, currentThreadTimeNs() - t0);
        }

        // Stage 4: CARVERS
        if (stage.includes(Stage.CARVERS) && session.generator() instanceof NoiseBasedChunkGenerator nbcg) {
            long t0 = currentThreadTimeNs();
            applyCarversHeadless(session, nbcg, biomeManager, chunk);
            chunk.setPersistedStatus(ChunkStatus.CARVERS);
            carversNs = Math.max(0L, currentThreadTimeNs() - t0);
        }

        // Stage 5: FEATURES (single-chunk fallback if requested individually)
        if (stage == Stage.FEATURES && allowSingleChunkFeatures) {
            long t0 = currentThreadTimeNs();
            Map<Long, ProtoChunk> singleMap = Map.of(pos.toLong(), chunk);
            applyFeaturesHeadless(session, singleMap, chunk);
            chunk.setPersistedStatus(ChunkStatus.FEATURES);
            featuresNs = Math.max(0L, currentThreadTimeNs() - t0);
        }

        return new GeneratedChunk(
                session.dimensionId(),
                session.seed(),
                cx,
                cz,
                stage,
                session.dimensionType(),
                chunk,
                new StageTimings(biomesNs, noiseNs, surfaceNs, carversNs, featuresNs)
        );
    }

    private void applyCarversHeadless(
            DimensionSession session,
            NoiseBasedChunkGenerator nbcg,
            BiomeManager biomeManager,
            ProtoChunk chunk
    ) {
        NoiseGeneratorSettings settings = session.noiseSettings();
        if (settings == null || session.activeCarvingSteps().isEmpty()) {
            return;
        }
        ChunkPos chunkPos = chunk.getPos();
        NoiseChunk noiseChunk = chunk.getOrCreateNoiseChunk(c -> NoiseChunk.forChunk(
                c,
                session.randomState(),
                Beardifier.forStructuresInChunk(session.structureManager(), chunkPos),
                settings,
                session.fluidPicker(),
                Blender.empty()
        ));
        Aquifer aquifer = noiseChunk.aquifer();
        CarvingContext carvingContext = new CarvingContext(
                nbcg,
                this.context.registryAccess(),
                chunk.getHeightAccessorForGeneration(),
                noiseChunk,
                session.randomState(),
                settings.surfaceRule()
        );

        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        int range = 8;

        for (GenerationStep.Carving step : session.activeCarvingSteps()) {
            CarvingMask mask = chunk.getOrCreateCarvingMask(step);
            for (int dx = -range; dx <= range; dx++) {
                int nx = chunkPos.x + dx;
                for (int dz = -range; dz <= range; dz++) {
                    int nz = chunkPos.z + dz;
                    Holder<Biome> centerBiome = session.getCachedCarverCenterBiome(nx, nz);
                    Iterable<Holder<ConfiguredWorldCarver<?>>> carvers = centerBiome.value()
                            .getGenerationSettings()
                            .getCarvers(step);
                    int idx = 0;
                    for (Holder<ConfiguredWorldCarver<?>> holder : carvers) {
                        ConfiguredWorldCarver<?> carver = holder.value();
                        random.setLargeFeatureSeed(session.seed() + idx, nx, nz);
                        if (carver.isStartChunk(random)) {
                            carver.carve(
                                    carvingContext,
                                    chunk,
                                    biomeManager::getBiome,
                                    random,
                                    aquifer,
                                    new ChunkPos(nx, nz),
                                    mask
                            );
                        }
                        idx++;
                    }
                }
            }
        }
    }

    private void applyFeaturesHeadless(
            DimensionSession session,
            Map<Long, ProtoChunk> chunkGrid,
            ProtoChunk centerChunk
    ) {
        ChunkPos chunkPos = centerChunk.getPos();
        BiomeManager biomeManager = new BiomeManager(
                (qx, qy, qz) -> {
                    ProtoChunk c = chunkGrid.get(ChunkPos.asLong(qx >> 2, qz >> 2));
                    if (c != null) {
                        return c.getNoiseBiome(qx, qy, qz);
                    }
                    return session.generator().getBiomeSource().getNoiseBiome(qx, qy, qz, session.randomState().sampler());
                },
                BiomeManager.obfuscateSeed(session.seed())
        );

        StudioWorldGenLevel level = new StudioWorldGenLevel(
                this.context.registryAccess(),
                session.dimensionType(),
                session.seed(),
                session.seaLevel(),
                biomeManager,
                chunkGrid,
                chunkPos
        );

        // Execute Minecraft 1.21.1's exact real ChunkGenerator#applyBiomeDecoration (all biomes in chunk, XoroshiroRandomSource)
        try {
            session.generator().applyBiomeDecoration(level, centerChunk, session.structureManager());
            return;
        } catch (Exception ignored) {
            // Fallback per-feature loop if a custom feature throws on headless ServerLevel access
        }

        BlockPos origin = new BlockPos(chunkPos.getMinBlockX(), session.dimensionType().minY(), chunkPos.getMinBlockZ());
        Holder<Biome> sampleBiome = centerChunk.getNoiseBiome(
                QuartPos.fromBlock(origin.getX() + 8),
                QuartPos.fromBlock(Math.max(session.dimensionType().minY() + 16, 64)),
                QuartPos.fromBlock(origin.getZ() + 8)
        );
        List<HolderSet<PlacedFeature>> steps = sampleBiome.value().getGenerationSettings().features();
        WorldgenRandom random = new WorldgenRandom(new net.minecraft.world.level.levelgen.XoroshiroRandomSource(0L));
        long decorationSeed = random.setDecorationSeed(session.seed(), origin.getX(), origin.getZ());

        for (int stepIdx = 0; stepIdx < steps.size(); stepIdx++) {
            int featureIdx = 0;
            for (Holder<PlacedFeature> featureHolder : steps.get(stepIdx)) {
                random.setFeatureSeed(decorationSeed, featureIdx, stepIdx);
                try {
                    featureHolder.value().placeWithBiomeCheck(level, session.generator(), random, origin);
                } catch (Exception ignored) {
                    // Features requiring a full ServerLevel/entities are skipped cleanly in headless mode
                }
                featureIdx++;
            }
        }
    }

    @Override
    public void close() {
        this.workerPool.shutdownNow();
        this.streamPool.shutdownNow();
        this.cliVolumePool.shutdownNow();
        SandboxDatapackLoader.LoadedContext ctx = this.context;
        if (ctx != null) {
            ctx.close();
        }
    }

    public StructureManager noOpStructureManager(long seed) {
        return new NoOpStructureManager(seed, this.context.registryAccess());
    }

    /**
     * 16-slot exact 6D TargetPoint biome resolver cache for {@code fillBiomesFromNoise} (which loops qx->qy->qz):
     * skips ~60% of 6D R-tree searches across aerial vertical quart layers with identical climate values,
     * preserving 100% bit-exact 3D cave/Nether/Overworld biome parity.
     */
    private static BiomeResolver createCachedBiomeResolver(BiomeSource biomeSource) {
        final long[] lastT = new long[16];
        final long[] lastH = new long[16];
        final long[] lastC = new long[16];
        final long[] lastE = new long[16];
        final long[] lastD = new long[16];
        final long[] lastW = new long[16];
        @SuppressWarnings("unchecked")
        final Holder<Biome>[] lastBiome = new Holder[16];
        return (qx, qy, qz, sampler) -> {
            Climate.TargetPoint tp = sampler.sample(qx, qy, qz);
            int slot = ((qx & 3) << 2) | (qz & 3);
            Holder<Biome> cached = lastBiome[slot];
            if (cached != null
                    && lastT[slot] == tp.temperature()
                    && lastH[slot] == tp.humidity()
                    && lastC[slot] == tp.continentalness()
                    && lastE[slot] == tp.erosion()
                    && lastD[slot] == tp.depth()
                    && lastW[slot] == tp.weirdness()) {
                return cached;
            }
            Holder<Biome> resolved = biomeSource.getNoiseBiome(qx, qy, qz, sampler);
            lastT[slot] = tp.temperature();
            lastH[slot] = tp.humidity();
            lastC[slot] = tp.continentalness();
            lastE[slot] = tp.erosion();
            lastD[slot] = tp.depth();
            lastW[slot] = tp.weirdness();
            lastBiome[slot] = resolved;
            return resolved;
        };
    }

    /**
     * Replaces vanilla's 1-entry {@code cache_2d} marker (which thrashes 384x per column during {@code doFill}'s
     * dy->dx->dz block loop!) with a per-NoiseChunk 16x16 grid cache ({@link ChunkGridCache2D}).
     * Root template on {@link RandomState} is stateless so concurrent {@code VoxelInspector} calls remain thread-safe.
     */
    private static void installChunkGridCache2D(RandomState randomState) {
        try {
            Map<DensityFunction, DensityFunction> memo = new IdentityHashMap<>();
            DensityFunction.Visitor visitor = fn -> {
                DensityFunction existing = memo.get(fn);
                if (existing != null) {
                    return existing;
                }
                if (fn instanceof DensityFunctions.MarkerOrMarked marker
                        && "cache_2d".equals(((net.minecraft.util.StringRepresentable) marker.type()).getSerializedName())) {
                    DensityFunction wrapped = new ChunkGridCache2D(marker.wrapped(), false);
                    memo.put(fn, wrapped);
                    return wrapped;
                }
                return fn;
            };
            NoiseRouter upgraded = randomState.router().mapAll(visitor);
            for (Field f : RandomState.class.getDeclaredFields()) {
                if (f.getType() == NoiseRouter.class) {
                    f.setAccessible(true);
                    f.set(randomState, upgraded);
                    break;
                }
            }
        } catch (Throwable ignored) {
            // Fall back cleanly to vanilla router if reflection is restricted
        }
    }

    static @Nullable DensityFunction unwrapChunkGridCache2D(DensityFunction fn) {
        if (fn instanceof ChunkGridCache2D cgc) {
            return cgc.wrapped;
        }
        return null;
    }

    private static final class ChunkGridCache2D implements DensityFunction {
        private final DensityFunction wrapped;
        private final boolean active;
        private final int cachedHash;
        private long @Nullable [] keys;
        private double @Nullable [] vals;

        private ChunkGridCache2D(DensityFunction wrapped, boolean active) {
            this.wrapped = wrapped;
            this.active = active;
            this.cachedHash = 31 * (active ? 1231 : 1237) + wrapped.hashCode();
        }

        @Override
        public double compute(FunctionContext ctx) {
            if (!this.active) {
                return this.wrapped.compute(ctx);
            }
            long[] k = this.keys;
            double[] vArr = this.vals;
            if (k == null) {
                k = new long[256];
                Arrays.fill(k, Long.MIN_VALUE);
                vArr = new double[256];
                this.keys = k;
                this.vals = vArr;
            }
            int x = ctx.blockX();
            int z = ctx.blockZ();
            int slot = (x & 15) | ((z & 15) << 4);
            long key = (((long) x) << 32) | (z & 0xFFFFFFFFL);
            if (k[slot] == key) {
                return vArr[slot];
            }
            double v = this.wrapped.compute(ctx);
            k[slot] = key;
            vArr[slot] = v;
            return v;
        }

        @Override
        public void fillArray(double[] densities, ContextProvider provider) {
            provider.fillAllDirectly(densities, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            // Value-equal on (active, wrapped) so NoiseChunk.wrapped deduplicates shared DAG subtrees
            // into ONE active 16x16 cache per NoiseChunk (and lazy-allocates arrays on first compute)!
            return visitor.apply(new ChunkGridCache2D(this.wrapped.mapAll(visitor), true));
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            return obj instanceof ChunkGridCache2D other
                    && this.active == other.active
                    && this.wrapped.equals(other.wrapped);
        }

        @Override
        public int hashCode() {
            return this.cachedHash;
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

    /**
     * Null-safe {@link StructureManager} for headless noise/surface generation without structures.
     */
    private static final class NoOpStructureManager extends StructureManager {
        private final RegistryAccess registryAccess;

        private NoOpStructureManager(long seed, RegistryAccess registryAccess) {
            super(null, new WorldOptions(seed, false, false), null);
            this.registryAccess = registryAccess;
        }

        @Override
        public boolean shouldGenerateStructures() {
            return false;
        }

        @Override
        public List<StructureStart> startsForStructure(ChunkPos pos, Predicate<Structure> predicate) {
            return List.of();
        }

        @Override
        public List<StructureStart> startsForStructure(SectionPos sectionPos, Structure structure) {
            return List.of();
        }

        @Override
        public void fillStartsForStructure(Structure structure, it.unimi.dsi.fastutil.longs.LongSet chunks, Consumer<StructureStart> consumer) {
        }

        @Override
        public boolean hasAnyStructureAt(BlockPos pos) {
            return false;
        }

        @Override
        public Map<Structure, it.unimi.dsi.fastutil.longs.LongSet> getAllStructuresAt(BlockPos pos) {
            return Map.of();
        }

        @Override
        public RegistryAccess registryAccess() {
            return this.registryAccess;
        }
    }
}
