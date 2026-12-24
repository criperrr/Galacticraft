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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * Performs exact 1.21.1 voxel queries against the real {@link Climate.Sampler},
 * {@link NoiseRouter}, and generated {@link net.minecraft.world.level.chunk.ProtoChunk}.
 */
public final class VoxelInspector {
    public record InspectionResult(
            String dimension,
            long seed,
            int x,
            int y,
            int z,
            String blockId,
            String blockState,
            String biomeId,
            double continentalness,
            double erosion,
            double temperature,
            double humidity,
            double weirdness,
            double depth,
            double finalDensity,
            int preliminarySurfaceLevel,
            int surfaceHeightWg
    ) {
    }

    private final HeadlessWorldgenEngine engine;

    public VoxelInspector(HeadlessWorldgenEngine engine) {
        this.engine = engine;
    }

    public InspectionResult inspect(
            ResourceLocation dimId,
            long seed,
            int x,
            int y,
            int z,
            HeadlessWorldgenEngine.Stage stage
    ) {
        HeadlessWorldgenEngine.DimensionSession session = this.engine.session(dimId, seed);
        int cx = x >> 4;
        int cz = z >> 4;
        HeadlessWorldgenEngine.GeneratedChunk generated = this.engine.getOrGenerateChunk(dimId, seed, cx, cz, stage);

        int clampedY = Math.max(session.dimensionType().minY(), Math.min(session.dimensionType().minY() + session.dimensionType().height() - 1, y));
        BlockPos pos = new BlockPos(x, clampedY, z);
        BlockState state = generated.chunk().getBlockState(pos);
        ResourceLocation blockKey = BuiltInRegistries.BLOCK.getKey(state.getBlock());

        int qx = QuartPos.fromBlock(x);
        int qy = QuartPos.fromBlock(clampedY);
        int qz = QuartPos.fromBlock(z);

        Climate.Sampler sampler = session.randomState().sampler();
        Climate.TargetPoint target = sampler.sample(qx, qy, qz);
        double temperature = Climate.unquantizeCoord(target.temperature());
        double humidity = Climate.unquantizeCoord(target.humidity());
        double continentalness = Climate.unquantizeCoord(target.continentalness());
        double erosion = Climate.unquantizeCoord(target.erosion());
        double depth = Climate.unquantizeCoord(target.depth());
        double weirdness = Climate.unquantizeCoord(target.weirdness());

        Holder<Biome> biomeHolder = generated.chunk().getNoiseBiome(qx, qy, qz);
        String biomeId = biomeHolder.unwrapKey()
                .map(k -> k.location().toString())
                .orElse("unknown:biome");

        NoiseRouter router = session.randomState().router();
        double finalDensity = router.finalDensity().compute(new DensityFunction.SinglePointContext(x, clampedY, z));

        int prelimSurface;
        if (session.generator() instanceof NoiseBasedChunkGenerator && session.noiseSettings() != null) {
            NoiseChunk nc = generated.chunk().getOrCreateNoiseChunk(c -> NoiseChunk.forChunk(
                    c,
                    session.randomState(),
                    Beardifier.forStructuresInChunk(this.engine.noOpStructureManager(seed), generated.chunk().getPos()),
                    session.noiseSettings(),
                    session.fluidPicker(),
                    Blender.empty()
            ));
            prelimSurface = nc.preliminarySurfaceLevel(x, z);
        } else {
            prelimSurface = session.generator().getBaseHeight(
                    x,
                    z,
                    Heightmap.Types.WORLD_SURFACE_WG,
                    session.heightAccessor(),
                    session.randomState()
            );
        }

        int surfaceHeightWg = generated.chunk().getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);

        return new InspectionResult(
                dimId.toString(),
                seed,
                x,
                clampedY,
                z,
                blockKey.toString(),
                state.toString(),
                biomeId,
                continentalness,
                erosion,
                temperature,
                humidity,
                weirdness,
                depth,
                finalDensity,
                prelimSurface,
                surfaceHeightWg
        );
    }
}
