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

import net.minecraft.core.Holder;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Loads vanilla, Galacticraft 5, and optional external sandbox datapacks into an isolated
 * in-memory {@link RegistryAccess.Frozen} with hot-reload support (no JVM restart required).
 */
public final class SandboxDatapackLoader {
    private static final AtomicLong RELOAD_COUNTER = new AtomicLong(0);

    private final Path workspaceRoot;
    private final Path modRoot;

    public SandboxDatapackLoader(Path workspaceRoot) {
        this.workspaceRoot = workspaceRoot.toAbsolutePath().normalize();
        this.modRoot = resolveModRoot(this.workspaceRoot);
    }

    public Path workspaceRoot() {
        return this.workspaceRoot;
    }

    public Path modRoot() {
        return this.modRoot;
    }

    public static Path resolveModRoot(Path start) {
        Path cur = start.toAbsolutePath().normalize();
        for (int i = 0; i < 6 && cur != null; i++) {
            if (Files.isDirectory(cur.resolve("src/main/generated"))) {
                return cur;
            }
            if (Files.isDirectory(cur.resolve("Galacticraft/src/main/generated"))) {
                return cur.resolve("Galacticraft");
            }
            cur = cur.getParent();
        }
        throw new IllegalStateException("Could not locate Galacticraft/src/main/generated from " + start);
    }

    public static Path resolveWorkspaceRoot(Path start) {
        Path mod = resolveModRoot(start);
        Path parent = mod.getParent();
        if (parent != null && Files.isDirectory(parent.resolve("scripts"))) {
            return parent;
        }
        return mod;
    }

    /**
     * Resolves a user-supplied sandbox path. Accepts either a datapack root containing {@code data/},
     * or a sandbox experiment directory containing {@code datapack/data/}.
     */
    public @Nullable Path resolveSandboxDatapackRoot(@Nullable Path sandboxPath) {
        if (sandboxPath == null) {
            return null;
        }
        Path candidate = sandboxPath.isAbsolute()
                ? sandboxPath.normalize()
                : this.workspaceRoot.resolve(sandboxPath).normalize();
        if (!Files.isDirectory(candidate)) {
            Path inSandboxes = this.workspaceRoot.resolve("tools/worldgen-studio/sandboxes").resolve(sandboxPath).normalize();
            if (Files.isDirectory(inSandboxes)) {
                candidate = inSandboxes;
            }
        }
        if (Files.isDirectory(candidate.resolve("datapack/data"))) {
            return candidate.resolve("datapack");
        }
        if (Files.isDirectory(candidate.resolve("data"))) {
            return candidate;
        }
        if (Files.isDirectory(candidate.resolve("datapack"))) {
            return candidate.resolve("datapack");
        }
        return candidate;
    }

    public LoadedContext load(@Nullable Path sandboxPath) {
        Path resolvedSandbox = resolveSandboxDatapackRoot(sandboxPath);
        List<PackResources> packs = new ArrayList<>();
        packs.add(ServerPacksSource.createVanillaPackSource());

        Path mainResources = this.modRoot.resolve("src/main/resources");
        if (Files.isDirectory(mainResources)) {
            packs.add(pathPack("galacticraft_resources", mainResources));
        }
        Path generatedResources = this.modRoot.resolve("src/main/generated");
        if (Files.isDirectory(generatedResources)) {
            packs.add(pathPack("galacticraft_generated", generatedResources));
        }
        if (resolvedSandbox != null && Files.isDirectory(resolvedSandbox)) {
            packs.add(pathPack("studio_sandbox", resolvedSandbox));
        }

        CloseableResourceManager resourceManager = new MultiPackResourceManager(PackType.SERVER_DATA, packs);
        try {
            LayeredRegistryAccess<RegistryLayer> layers = RegistryLayer.createRegistryAccess();

            RegistryAccess.Frozen worldgenRegistries = RegistryDataLoader.load(
                    resourceManager,
                    layers.getAccessForLoading(RegistryLayer.WORLDGEN),
                    RegistryDataLoader.WORLDGEN_REGISTRIES
            );
            layers = layers.replaceFrom(RegistryLayer.WORLDGEN, worldgenRegistries);

            // Bind tags on both static built-in registries (blocks, fluids) and dynamic worldgen registries (biomes)
            bindAllTags(resourceManager, layers.compositeAccess());

            RegistryAccess.Frozen dimensionRegistries = RegistryDataLoader.load(
                    resourceManager,
                    layers.getAccessForLoading(RegistryLayer.DIMENSIONS),
                    RegistryDataLoader.DIMENSION_REGISTRIES
            );
            layers = layers.replaceFrom(RegistryLayer.DIMENSIONS, dimensionRegistries);

            RegistryAccess.Frozen composite = layers.compositeAccess();
            Map<ResourceLocation, LevelStem> mergedStems = new LinkedHashMap<>();
            // Include vanilla Normal WorldPreset dimensions (minecraft:overworld = Earth, the_nether, the_end)
            try {
                WorldDimensions vanillaDims = WorldPresets.createNormalWorldDimensions(composite);
                for (Map.Entry<ResourceKey<LevelStem>, LevelStem> e : vanillaDims.dimensions().entrySet()) {
                    mergedStems.put(e.getKey().location(), e.getValue());
                }
            } catch (RuntimeException ignored) {
                // Fallback gracefully if a custom sandbox strips vanilla world presets
            }
            Registry<LevelStem> levelStems = composite.registryOrThrow(Registries.LEVEL_STEM);
            for (Map.Entry<ResourceKey<LevelStem>, LevelStem> e : levelStems.entrySet()) {
                mergedStems.put(e.getKey().location(), e.getValue());
            }
            List<ResourceLocation> dimIds = new ArrayList<>(new TreeSet<>(mergedStems.keySet()));

            long generation = RELOAD_COUNTER.incrementAndGet();
            return new LoadedContext(
                    composite,
                    resourceManager,
                    resolvedSandbox,
                    Collections.unmodifiableMap(mergedStems),
                    dimIds,
                    generation,
                    Instant.now().toString()
            );
        } catch (RuntimeException ex) {
            resourceManager.close();
            throw ex;
        }
    }

    private static PackResources pathPack(String id, Path root) {
        PackLocationInfo info = new PackLocationInfo(
                id,
                Component.literal(id),
                PackSource.BUILT_IN,
                Optional.empty()
        );
        return new PathPackResources(info, root);
    }

    private static void bindAllTags(ResourceManager resourceManager, RegistryAccess access) {
        java.util.Set<ResourceKey<?>> worldgenTagRegistries = java.util.Set.of(
                Registries.BLOCK,
                Registries.FLUID,
                Registries.BIOME,
                Registries.STRUCTURE,
                Registries.DIMENSION_TYPE
        );
        access.registries().forEach(entry -> {
            if (worldgenTagRegistries.contains(entry.key())) {
                bindTagsForRegistry(resourceManager, entry.value());
            }
        });
    }

    private static <T> void bindTagsForRegistry(ResourceManager resourceManager, Registry<T> registry) {
        ResourceKey<? extends Registry<T>> key = registry.key();
        String tagDir = Registries.tagsDirPath(key);
        TagLoader<Holder<T>> loader = new TagLoader<>(
                id -> registry.getHolder(ResourceKey.create(key, id)),
                tagDir
        );
        Map<ResourceLocation, Collection<Holder<T>>> built = loader.loadAndBuild(resourceManager);
        Map<TagKey<T>, List<Holder<T>>> bound = new HashMap<>(built.size());
        for (Map.Entry<ResourceLocation, Collection<Holder<T>>> e : built.entrySet()) {
            bound.put(TagKey.create(key, e.getKey()), List.copyOf(e.getValue()));
        }
        registry.bindTags(bound);
    }

    public record LoadedContext(
            RegistryAccess.Frozen registryAccess,
            CloseableResourceManager resourceManager,
            @Nullable Path sandboxDatapackRoot,
            Map<ResourceLocation, LevelStem> levelStems,
            List<ResourceLocation> dimensionIds,
            long reloadGeneration,
            String loadedAtIso
    ) implements AutoCloseable {
        @Override
        public void close() {
            this.resourceManager.close();
        }
    }
}
