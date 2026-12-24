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
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Minimal in-memory {@link WorldGenLevel} backed by generated {@link ProtoChunk}s so optional
 * {@code FEATURES} placement runs completely headless without disk I/O or a full server.
 */
public final class StudioWorldGenLevel implements WorldGenLevel {
    private final RegistryAccess registryAccess;
    private final DimensionType dimensionType;
    private final long seed;
    private final int seaLevel;
    private final BiomeManager biomeManager;
    /** Flat 3x3 chunk array indexed by (dz + 1) * 3 + (dx + 1): zero Long boxing and strict [-1..1] isolation. */
    private final ProtoChunk[] grid3x3 = new ProtoChunk[9];
    private final ChunkPos centerPos;
    private final int centerCx;
    private final int centerCz;
    private final RandomSource random;
    private final WorldBorder worldBorder = new WorldBorder();
    private final LevelLightEngine lightEngine;

    public StudioWorldGenLevel(
            RegistryAccess registryAccess,
            DimensionType dimensionType,
            long seed,
            int seaLevel,
            BiomeManager biomeManager,
            Map<Long, ProtoChunk> chunks,
            ChunkPos centerPos
    ) {
        this.registryAccess = registryAccess;
        this.dimensionType = dimensionType;
        this.seed = seed;
        this.seaLevel = seaLevel;
        this.biomeManager = biomeManager;
        this.centerPos = centerPos;
        this.centerCx = centerPos.x;
        this.centerCz = centerPos.z;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                this.grid3x3[(dz + 1) * 3 + (dx + 1)] = chunks.get(ChunkPos.asLong(this.centerCx + dx, this.centerCz + dz));
            }
        }
        this.random = RandomSource.create(seed ^ centerPos.toLong());
        LightChunkGetter dummyGetter = new LightChunkGetter() {
            @Override
            public @Nullable LightChunk getChunkForLighting(int cx, int cz) {
                return chunkAt(cx, cz);
            }

            @Override
            public net.minecraft.world.level.BlockGetter getLevel() {
                return StudioWorldGenLevel.this;
            }
        };
        this.lightEngine = new LevelLightEngine(dummyGetter, false, false);
    }

    private @Nullable ProtoChunk chunkAt(int cx, int cz) {
        int dx = cx - this.centerCx;
        int dz = cz - this.centerCz;
        if (dx < -1 || dx > 1 || dz < -1 || dz > 1) {
            return null;
        }
        return this.grid3x3[(dz + 1) * 3 + (dx + 1)];
    }

    @Override
    public long getSeed() {
        return this.seed;
    }

    @Override
    public long nextSubTickCount() {
        return 0L;
    }

    @Override
    public boolean ensureCanWrite(BlockPos pos) {
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        return Math.abs(cx - this.centerPos.x) <= 1
                && Math.abs(cz - this.centerPos.z) <= 1
                && chunkAt(cx, cz) != null
                && !isOutsideBuildHeight(pos);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (isOutsideBuildHeight(pos)) {
            return Blocks.VOID_AIR.defaultBlockState();
        }
        ProtoChunk chunk = chunkAt(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null ? chunk.getBlockState(pos) : Blocks.AIR.defaultBlockState();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        if (isOutsideBuildHeight(pos)) {
            return Fluids.EMPTY.defaultFluidState();
        }
        ProtoChunk chunk = chunkAt(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null ? chunk.getFluidState(pos) : Fluids.EMPTY.defaultFluidState();
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState state, int flags, int recursionLeft) {
        if (!ensureCanWrite(pos)) {
            return false;
        }
        ProtoChunk chunk = chunkAt(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) {
            return false;
        }
        chunk.setBlockState(pos, state, false);
        return true;
    }

    @Override
    public boolean removeBlock(BlockPos pos, boolean isMoving) {
        return setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    @Override
    public boolean destroyBlock(BlockPos pos, boolean dropBlock, @Nullable Entity entity, int recursionLeft) {
        return setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    @Override
    public int getHeight(Heightmap.Types heightmapType, int x, int z) {
        ProtoChunk chunk = chunkAt(x >> 4, z >> 4);
        if (chunk == null) {
            return this.dimensionType.minY();
        }
        return chunk.getHeight(heightmapType, x & 15, z & 15) + 1;
    }

    @Override
    public int getMinBuildHeight() {
        return this.dimensionType.minY();
    }

    @Override
    public int getHeight() {
        return this.dimensionType.height();
    }

    @Override
    public DimensionType dimensionType() {
        return this.dimensionType;
    }

    @Override
    public RegistryAccess registryAccess() {
        return this.registryAccess;
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return FeatureFlags.VANILLA_SET;
    }

    @Override
    public BiomeManager getBiomeManager() {
        return this.biomeManager;
    }

    @Override
    public Holder<Biome> getUncachedNoiseBiome(int qx, int qy, int qz) {
        ProtoChunk chunk = chunkAt(qx >> 2, qz >> 2);
        if (chunk != null) {
            return chunk.getNoiseBiome(qx, qy, qz);
        }
        ProtoChunk center = chunkAt(this.centerPos.x, this.centerPos.z);
        return center.getNoiseBiome(qx, qy, qz);
    }

    @Override
    public @Nullable ChunkAccess getChunk(int x, int z, ChunkStatus requiredStatus, boolean nonnull) {
        return chunkAt(x, z);
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return chunkAt(chunkX, chunkZ) != null;
    }

    @Override
    public RandomSource getRandom() {
        return this.random;
    }

    @Override
    public WorldBorder getWorldBorder() {
        return this.worldBorder;
    }

    @Override
    public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> predicate) {
        return predicate.test(getBlockState(pos));
    }

    @Override
    public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> predicate) {
        return predicate.test(getFluidState(pos));
    }

    @Override
    public LevelTickAccess<Block> getBlockTicks() {
        return BlackholeTickAccess.emptyLevelList();
    }

    @Override
    public LevelTickAccess<Fluid> getFluidTicks() {
        return BlackholeTickAccess.emptyLevelList();
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getSkyDarken() {
        return 0;
    }

    @Override
    public float getShade(Direction direction, boolean shade) {
        return 1.0F;
    }

    @Override
    public int getBrightness(LightLayer lightLayer, BlockPos pos) {
        return lightLayer == LightLayer.SKY ? 15 : 0;
    }

    @Override
    public int getRawBrightness(BlockPos pos, int amount) {
        return Math.max(0, 15 - amount);
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return this.lightEngine;
    }

    @Override
    public LevelData getLevelData() {
        return null;
    }

    @Override
    public DifficultyInstance getCurrentDifficultyAt(BlockPos pos) {
        return null;
    }

    @Override
    public @Nullable MinecraftServer getServer() {
        return null;
    }

    @Override
    public ChunkSource getChunkSource() {
        return null;
    }

    @Override
    public void playSound(@Nullable Player player, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {
    }

    @Override
    public void addParticle(ParticleOptions particleData, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
    }

    @Override
    public void levelEvent(@Nullable Player player, int type, BlockPos pos, int data) {
    }

    @Override
    public void gameEvent(Holder<GameEvent> gameEvent, Vec3 pos, GameEvent.Context context) {
    }

    @Override
    public List<Entity> getEntities(@Nullable Entity entity, AABB area, Predicate<? super Entity> predicate) {
        return List.of();
    }

    @Override
    public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> entityTypeTest, AABB bounds, Predicate<? super T> predicate) {
        return List.of();
    }

    @Override
    public List<? extends Player> players() {
        return List.of();
    }

    @Override
    public boolean isClientSide() {
        return false;
    }

    @Override
    public int getSeaLevel() {
        return this.seaLevel;
    }

    @Override
    public ServerLevel getLevel() {
        throw new UnsupportedOperationException("Headless StudioWorldGenLevel has no ServerLevel");
    }
}
