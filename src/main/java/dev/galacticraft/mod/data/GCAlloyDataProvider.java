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

package dev.galacticraft.mod.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.alloy.AlloyBaseSpec;
import dev.galacticraft.mod.alloy.AlloyDopantSpec;
import dev.galacticraft.mod.alloy.AlloyRegistry;
import dev.galacticraft.mod.alloy.CanonicalAlloySpec;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * DataGen provider exporting the built-in semi-custom alloy catalog into
 * {@code data/galacticraft/alloys/{bases,dopants,canonicals}/*.json}.
 */
public final class GCAlloyDataProvider implements DataProvider {
    private final PackOutput.PathProvider basesPath;
    private final PackOutput.PathProvider dopantsPath;
    private final PackOutput.PathProvider canonicalsPath;

    public GCAlloyDataProvider(@NotNull FabricDataOutput output) {
        this.basesPath = output.createPathProvider(PackOutput.Target.DATA_PACK, "alloys/bases");
        this.dopantsPath = output.createPathProvider(PackOutput.Target.DATA_PACK, "alloys/dopants");
        this.canonicalsPath = output.createPathProvider(PackOutput.Target.DATA_PACK, "alloys/canonicals");
    }

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput output) {
        AlloyRegistry.Snapshot snapshot = AlloyRegistry.defaults();
        List<CompletableFuture<?>> futures = new ArrayList<>();

        for (AlloyBaseSpec base : snapshot.bases.values()) {
            futures.add(save(output, this.basesPath.json(Constant.id(base.id())), AlloyBaseSpec.CODEC, base));
        }
        for (AlloyDopantSpec dopant : snapshot.dopants.values()) {
            futures.add(save(output, this.dopantsPath.json(Constant.id(dopant.id())), AlloyDopantSpec.CODEC, dopant));
        }
        for (CanonicalAlloySpec canonical : snapshot.canonicals.values()) {
            futures.add(save(output, this.canonicalsPath.json(Constant.id(canonical.id())), CanonicalAlloySpec.CODEC, canonical));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    private static <T> CompletableFuture<?> save(CachedOutput output, Path path, Codec<T> codec, T value) {
        JsonElement json = codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow();
        return DataProvider.saveStable(output, json, path);
    }

    @Override
    public @NotNull String getName() {
        return "Galacticraft Alloys";
    }
}
