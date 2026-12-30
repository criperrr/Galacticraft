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

package dev.galacticraft.mod.alloy;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.galacticraft.mod.Constant;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.NotNull;

import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Datapack reload listener loading semi-custom alloy bases, dopants, and canonical alloy definitions
 * from {@code data/<namespace>/alloys/{bases,dopants,canonicals}/*.json}.
 */
public final class AlloyDataManager implements SimpleSynchronousResourceReloadListener {
    public static final AlloyDataManager INSTANCE = new AlloyDataManager();
    private static final ResourceLocation ID = Constant.id("alloy_data_manager");

    private AlloyDataManager() {
    }

    @Override
    public @NotNull ResourceLocation getFabricId() {
        return ID;
    }

    @Override
    public void onResourceManagerReload(@NotNull ResourceManager manager) {
        Map<String, AlloyBaseSpec> bases = loadDirectory(manager, "alloys/bases", AlloyBaseSpec.CODEC, AlloyBaseSpec::id);
        Map<String, AlloyDopantSpec> dopants = loadDirectory(manager, "alloys/dopants", AlloyDopantSpec.CODEC, AlloyDopantSpec::id);
        Map<String, CanonicalAlloySpec> canonicals = loadDirectory(manager, "alloys/canonicals", CanonicalAlloySpec.CODEC, CanonicalAlloySpec::id);
        AlloyRegistry.applyReload(bases, dopants, canonicals);
        Constant.LOGGER.info("Loaded {} alloy bases, {} dopants, and {} canonical alloy definitions.",
                AlloyRegistry.allBases().size(), AlloyRegistry.allDopants().size(), AlloyRegistry.allCanonicals().size());
    }

    private static <T> Map<String, T> loadDirectory(
            @NotNull ResourceManager manager,
            @NotNull String dir,
            @NotNull Codec<T> codec,
            @NotNull java.util.function.Function<T, String> keyFn
    ) {
        Map<String, T> out = new LinkedHashMap<>();
        Map<ResourceLocation, Resource> resources = manager.listResources(dir, path -> path.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> entry : resources.entrySet()) {
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement json = GsonHelper.parse(reader);
                codec.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(err -> Constant.LOGGER.error("Failed to parse alloy JSON {}: {}", entry.getKey(), err))
                        .ifPresent(value -> out.put(keyFn.apply(value), value));
            } catch (Exception e) {
                Constant.LOGGER.error("Failed to read alloy JSON {}", entry.getKey(), e);
            }
        }
        return out;
    }
}
