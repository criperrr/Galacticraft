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

package dev.galacticraft.mod.content.vehicle.mining;

import dev.galacticraft.mod.tag.GCBlockTags;
import dev.galacticraft.mod.world.gen.custom.AsteroidChunkGenerator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.NotNull;

/**
 * Zero-lag deferred asteroid carver invoked on {@link ServerChunkEvents#CHUNK_LOAD}.
 * <p>
 * When an asteroid was mined during 0-player Offline Simulation, its natural blocks
 * ({@link GCBlockTags#ASTEROID_MINABLE_NATURAL}) are stripped directly from the
 * {@link LevelChunkSection} palette before chunk packets are dispatched to clients,
 * preserving all player-built blocks and causing zero neighbor updates or tick spikes.
 */
public final class AsteroidDepletionCarver {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private AsteroidDepletionCarver() {
    }

    public static void register() {
        ServerChunkEvents.CHUNK_LOAD.register(AsteroidDepletionCarver::onChunkLoad);
    }

    public static void onChunkLoad(@NotNull ServerLevel level, @NotNull LevelChunk chunk) {
        if (!(level.getChunkSource().getGenerator() instanceof AsteroidChunkGenerator generator)) {
            return;
        }
        carveChunkIfNeeded(level, chunk, generator);
    }

    /**
     * Carves any depleted or partially-mined asteroids overlapping {@code chunk}.
     * Safe to invoke both from {@link ServerChunkEvents#CHUNK_LOAD} and directly in GameTests.
     *
     * @return number of natural asteroid blocks removed from this chunk
     */
    public static int carveChunkIfNeeded(
            @NotNull ServerLevel level,
            @NotNull LevelChunk chunk,
            @NotNull AsteroidChunkGenerator generator
    ) {
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(level);
        if (!data.hasDepletions()) {
            return 0;
        }
        ChunkPos chunkPos = chunk.getPos();
        long chunkKey = chunkPos.toLong();
        if (data.isChunkCarvedCurrent(chunkKey)) {
            return 0;
        }

        int chunkMinX = chunkPos.getMinBlockX();
        int chunkMinZ = chunkPos.getMinBlockZ();
        int chunkMaxX = chunkMinX + 15;
        int chunkMaxZ = chunkMinZ + 15;

        int minCellX = Math.floorDiv(chunkMinX - AsteroidChunkGenerator.ASTEROID_MAX_SEARCH_REACH, AsteroidChunkGenerator.ASTEROID_CELL_SIZE);
        int maxCellX = Math.floorDiv(chunkMaxX + AsteroidChunkGenerator.ASTEROID_MAX_SEARCH_REACH, AsteroidChunkGenerator.ASTEROID_CELL_SIZE);
        int minCellZ = Math.floorDiv(chunkMinZ - AsteroidChunkGenerator.ASTEROID_MAX_SEARCH_REACH, AsteroidChunkGenerator.ASTEROID_CELL_SIZE);
        int maxCellZ = Math.floorDiv(chunkMaxZ + AsteroidChunkGenerator.ASTEROID_MAX_SEARCH_REACH, AsteroidChunkGenerator.ASTEROID_CELL_SIZE);
        int minCellY = Math.floorDiv(AsteroidChunkGenerator.ASTEROID_MIN_Y, AsteroidChunkGenerator.ASTEROID_CELL_SIZE);
        int maxCellY = Math.floorDiv(AsteroidChunkGenerator.ASTEROID_MAX_Y, AsteroidChunkGenerator.ASTEROID_CELL_SIZE);

        int removedTotal = 0;
        boolean[] dirtySections = new boolean[chunk.getSectionsCount()];

        for (int cx = minCellX; cx <= maxCellX; cx++) {
            for (int cz = minCellZ; cz <= maxCellZ; cz++) {
                for (int cy = minCellY; cy <= maxCellY; cy++) {
                    long cellKey = AsteroidChunkGenerator.packCellKey(cx, cy, cz);
                    boolean fullyDepleted = data.isCellDepleted(cellKey);
                    int partialCutoffY = fullyDepleted ? Integer.MIN_VALUE : data.getPartialCutoffY(cellKey);
                    if (!fullyDepleted && partialCutoffY == Integer.MAX_VALUE) {
                        continue;
                    }

                    AsteroidChunkGenerator.AsteroidDescriptor desc = generator.getAsteroidInCell(cx, cy, cz);
                    if (desc == null) {
                        continue;
                    }

                    int xStart = Math.max(chunkMinX, desc.centerX() - desc.halfExtentX());
                    int xEnd = Math.min(chunkMaxX, desc.centerX() + desc.halfExtentX());
                    int zStart = Math.max(chunkMinZ, desc.centerZ() - desc.halfExtentZ());
                    int zEnd = Math.min(chunkMaxZ, desc.centerZ() + desc.halfExtentZ());
                    if (xStart > xEnd || zStart > zEnd) {
                        continue;
                    }

                    int yStart = Math.max(desc.minY(), fullyDepleted ? desc.minY() : partialCutoffY);
                    int yEnd = desc.maxY();
                    if (yStart > yEnd) {
                        continue;
                    }

                    for (int wy = yStart; wy <= yEnd; wy++) {
                        int sectionIdx = chunk.getSectionIndex(wy);
                        if (sectionIdx < 0 || sectionIdx >= dirtySections.length) {
                            continue;
                        }
                        LevelChunkSection section = chunk.getSection(sectionIdx);
                        if (section.hasOnlyAir()) {
                            continue;
                        }
                        int localY = wy & 15;
                        for (int wx = xStart; wx <= xEnd; wx++) {
                            int localX = wx & 15;
                            for (int wz = zStart; wz <= zEnd; wz++) {
                                int localZ = wz & 15;
                                BlockState current = section.getBlockState(localX, localY, localZ);
                                if (current.isAir() || !current.is(GCBlockTags.ASTEROID_MINABLE_NATURAL)) {
                                    continue;
                                }
                                if (generator.isPointInsideAsteroid(cx, cy, cz, wx, wy, wz)) {
                                    section.setBlockState(localX, localY, localZ, AIR, false);
                                    dirtySections[sectionIdx] = true;
                                    removedTotal++;
                                }
                            }
                        }
                    }
                }
            }
        }

        if (removedTotal > 0) {
            chunk.setUnsaved(true);
            var lightEngine = level.getChunkSource().getLightEngine();
            int minSectionY = chunk.getMinSection();
            for (int i = 0; i < dirtySections.length; i++) {
                if (dirtySections[i]) {
                    boolean empty = chunk.getSection(i).hasOnlyAir();
                    lightEngine.updateSectionStatus(SectionPos.of(chunkPos, minSectionY + i), empty);
                }
            }
        }

        data.markChunkCarved(chunkKey);
        return removedTotal;
    }
}
