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

import dev.galacticraft.studio.engine.HeadlessWorldgenEngine;
import dev.galacticraft.studio.oracle.WorldgenOracle;
import dev.galacticraft.studio.render.QaSheetRenderer;
import dev.galacticraft.studio.render.VoxelTextureBank;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Memory-compact (~1.2 MB per 7x7 chunk POI) sparse {@code 16x16x16} brick voxel volume unpacked
 * directly from Minecraft 1.21.1 {@link ProtoChunk} sections, allowing immediate GC of heavy chunk
 * objects while supporting exact 2-level empty/uniform brick skipping in {@link VoxelCameraRenderer}.
 */
public final class VoxelVolume {
    public static final int MIXED_BRICK = 255;

    private final int minBlockX;
    private final int minBlockY;
    private final int minBlockZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final int bricksX;
    private final int bricksY;
    private final int bricksZ;
    private final int seaLevel;
    private final boolean hasCeiling;
    private final boolean isVoidLike;
    private final boolean hasFluid;
    private final int fluidRgb;
    private final int genMaxY;

    // Sparse 16x16x16 bricks indexed by ((by * bricksZ) + bz) * bricksX + bx
    // bricks[b] == null -> uniform brick with palette index (uniformPal[b] & 0xFF) (0 = pure air)
    // bricks[b] != null -> byte[4096] indexed ((ly & 15) << 8) | ((lz & 15) << 4) | (lx & 15)
    private final byte[] @Nullable [] bricks;
    private final byte[] uniformPal;

    // Per-column highest non-air Y for instant shadow-ray sky early-out
    private final short[] yMax;

    // 4x4x4 real 3D biomes indexed ((qy * qSizeZ) + qz) * qSizeX + qx
    private final byte[] biomes4x4x4;
    private final int qSizeX;
    private final int qSizeY;
    private final int qSizeZ;

    // Block palette (0 = AIR, 1..254 = active blocks; overflow folded to nearest RGB)
    private final String[] palBlockIds;
    private final int[] palAvgRgb;
    private final byte[] palFlags;
    private final byte[] palTintChannel; // 0=NONE, 1=GRASS, 2=FOLIAGE, 3=WATER
    private final int[] palTopTile;
    private final int[] palSideTile;
    private final int[] palBottomTile;

    // Biome palette
    private final String[] biomeIds;
    private final int[] biomeMapColors;
    private final int[] biomeGrassTints;
    private final int[] biomeFoliageTints;
    private final int[] biomeWaterTints;

    private VoxelVolume(
            int minBlockX, int minBlockY, int minBlockZ,
            int sizeX, int sizeY, int sizeZ,
            int seaLevel, boolean hasCeiling, boolean isVoidLike, boolean hasFluid, int fluidRgb, int genMaxY,
            byte[] @Nullable [] bricks, byte[] uniformPal, short[] yMax,
            byte[] biomes4x4x4,
            String[] palBlockIds, int[] palAvgRgb, byte[] palFlags, byte[] palTintChannel,
            int[] palTopTile, int[] palSideTile, int[] palBottomTile,
            String[] biomeIds, int[] biomeMapColors, int[] biomeGrassTints, int[] biomeFoliageTints, int[] biomeWaterTints
    ) {
        this.minBlockX = minBlockX;
        this.minBlockY = minBlockY;
        this.minBlockZ = minBlockZ;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.bricksX = sizeX >> 4;
        this.bricksY = sizeY >> 4;
        this.bricksZ = sizeZ >> 4;
        this.seaLevel = seaLevel;
        this.hasCeiling = hasCeiling;
        this.isVoidLike = isVoidLike;
        this.hasFluid = hasFluid;
        this.fluidRgb = fluidRgb;
        this.genMaxY = genMaxY;
        this.bricks = bricks;
        this.uniformPal = uniformPal;
        this.yMax = yMax;
        this.biomes4x4x4 = biomes4x4x4;
        this.qSizeX = sizeX >> 2;
        this.qSizeY = sizeY >> 2;
        this.qSizeZ = sizeZ >> 2;
        this.palBlockIds = palBlockIds;
        this.palAvgRgb = palAvgRgb;
        this.palFlags = palFlags;
        this.palTintChannel = palTintChannel;
        this.palTopTile = palTopTile;
        this.palSideTile = palSideTile;
        this.palBottomTile = palBottomTile;
        this.biomeIds = biomeIds;
        this.biomeMapColors = biomeMapColors;
        this.biomeGrassTints = biomeGrassTints;
        this.biomeFoliageTints = biomeFoliageTints;
        this.biomeWaterTints = biomeWaterTints;
    }

    public static VoxelVolume fromGeneratedVolume(
            HeadlessWorldgenEngine.GeneratedVolume gen,
            VoxelTextureBank texBank
    ) {
        VoxelTextureBank.ensureColormapsInitialized();

        int minCx = gen.centerCx() - gen.radiusChunks();
        int maxCx = gen.centerCx() + gen.radiusChunks();
        int minCz = gen.centerCz() - gen.radiusChunks();
        int maxCz = gen.centerCz() + gen.radiusChunks();
        int bricksX = maxCx - minCx + 1;
        int bricksZ = maxCz - minCz + 1;

        int dimMinY = gen.dimensionType().minY();
        int dimHeight = gen.dimensionType().height();
        int totalSections = dimHeight >> 4;

        // Find tightest vertical non-empty section span across all chunks to cut empty sky RAM
        int minNonEmptySec = totalSections;
        int maxNonEmptySec = -1;
        for (ProtoChunk pc : gen.chunks().values()) {
            LevelChunkSection[] secs = pc.getSections();
            for (int s = 0; s < secs.length; s++) {
                if (secs[s] != null && !secs[s].hasOnlyAir()) {
                    if (s < minNonEmptySec) minNonEmptySec = s;
                    if (s > maxNonEmptySec) maxNonEmptySec = s;
                }
            }
        }
        // Guard all-air void volumes so bricksY >= 1 always!
        if (maxNonEmptySec < minNonEmptySec) {
            minNonEmptySec = 0;
            maxNonEmptySec = 0;
        }
        int bricksY = maxNonEmptySec - minNonEmptySec + 1;
        int minBlockX = minCx << 4;
        int minBlockY = dimMinY + (minNonEmptySec << 4);
        int minBlockZ = minCz << 4;
        int sizeX = bricksX << 4;
        int sizeY = bricksY << 4;
        int sizeZ = bricksZ << 4;

        int totalBricks = bricksX * bricksY * bricksZ;
        byte[][] bricks = new byte[totalBricks][];
        byte[] uniformPal = new byte[totalBricks]; // defaults to 0 (pure air)
        short[] yMax = new short[sizeX * sizeZ];
        Arrays.fill(yMax, (short) (minBlockY - 1));

        int qSizeX = sizeX >> 2;
        int qSizeY = sizeY >> 2;
        int qSizeZ = sizeZ >> 2;
        byte[] biomes4x4x4 = new byte[qSizeX * qSizeY * qSizeZ];

        // Build block & biome palettes dynamically (0 = AIR, 1..254 = blocks)
        Map<Block, Integer> blockToPal = new IdentityHashMap<>(128);
        List<String> palIds = new ArrayList<>(128);
        List<Integer> palRgbs = new ArrayList<>(128);
        List<Byte> palFlagsList = new ArrayList<>(128);
        List<Byte> palTintList = new ArrayList<>(128);
        List<Integer> palTop = new ArrayList<>(128);
        List<Integer> palSide = new ArrayList<>(128);
        List<Integer> palBot = new ArrayList<>(128);

        // Slot 0 = AIR
        palIds.add("minecraft:air");
        palRgbs.add(0x000000);
        palFlagsList.add((byte) 0);
        palTintList.add((byte) 0);
        palTop.add(0);
        palSide.add(0);
        palBot.add(0);

        Map<Holder<Biome>, Integer> biomeToIdx = new IdentityHashMap<>(32);
        List<String> biomeIds = new ArrayList<>(32);
        List<Integer> biomeMapCols = new ArrayList<>(32);
        List<Integer> biomeGrass = new ArrayList<>(32);
        List<Integer> biomeFoliage = new ArrayList<>(32);
        List<Integer> biomeWater = new ArrayList<>(32);

        for (int bz = 0; bz < bricksZ; bz++) {
            int cz = minCz + bz;
            for (int bx = 0; bx < bricksX; bx++) {
                int cx = minCx + bx;
                ProtoChunk pc = gen.chunks().get(ChunkPos.asLong(cx, cz));
                if (pc == null) {
                    continue;
                }
                LevelChunkSection[] secs = pc.getSections();
                for (int by = 0; by < bricksY; by++) {
                    int secIdx = minNonEmptySec + by;
                    if (secIdx < 0 || secIdx >= secs.length) {
                        continue;
                    }
                    LevelChunkSection sec = secs[secIdx];
                    if (sec == null) {
                        continue;
                    }

                    // Unpack 4x4x4 biomes for this section
                    int qBaseX = bx << 2;
                    int qBaseY = by << 2;
                    int qBaseZ = bz << 2;
                    int secWorldX = cx << 4;
                    int secWorldZ = cz << 4;
                    for (int qy = 0; qy < 4; qy++) {
                        int gqy = qBaseY + qy;
                        for (int qz = 0; qz < 4; qz++) {
                            int gqz = qBaseZ + qz;
                            int rowOff = ((gqy * qSizeZ) + gqz) * qSizeX + qBaseX;
                            for (int qx = 0; qx < 4; qx++) {
                                Holder<Biome> bh = sec.getNoiseBiome(qx, qy, qz);
                                int bi = resolveBiomeIdx(
                                        bh, secWorldX + (qx << 2), secWorldZ + (qz << 2),
                                        biomeToIdx, biomeIds, biomeMapCols, biomeGrass, biomeFoliage, biomeWater
                                );
                                biomes4x4x4[rowOff + qx] = (byte) (bi & 0xFF);
                            }
                        }
                    }

                    if (sec.hasOnlyAir()) {
                        continue;
                    }

                    int bLinear = ((by * bricksZ) + bz) * bricksX + bx;
                    int baseY = minBlockY + (by << 4);
                    int firstPal = -1;
                    boolean uniform = true;
                    byte[] brickData = new byte[4096];

                    for (int ly = 0; ly < 16; ly++) {
                        int wy = baseY + ly;
                        int yOff = ly << 8;
                        for (int lz = 0; lz < 16; lz++) {
                            int zOff = yOff | (lz << 4);
                            int colRow = ((bz << 4) + lz) * sizeX + (bx << 4);
                            for (int lx = 0; lx < 16; lx++) {
                                BlockState state = sec.getBlockState(lx, ly, lz);
                                int palIdx;
                                if (state.isAir()) {
                                    palIdx = 0;
                                } else {
                                    palIdx = resolveBlockPalette(
                                            state, texBank, blockToPal,
                                            palIds, palRgbs, palFlagsList, palTintList, palTop, palSide, palBot
                                    );
                                    if (wy > yMax[colRow + lx]) {
                                        yMax[colRow + lx] = (short) wy;
                                    }
                                }
                                brickData[zOff | lx] = (byte) palIdx;
                                if (firstPal == -1) {
                                    firstPal = palIdx;
                                } else if (uniform && palIdx != firstPal) {
                                    uniform = false;
                                }
                            }
                        }
                    }

                    if (uniform) {
                        uniformPal[bLinear] = (byte) (firstPal & 0xFF);
                        bricks[bLinear] = null;
                    } else {
                        uniformPal[bLinear] = (byte) MIXED_BRICK;
                        bricks[bLinear] = brickData;
                    }
                }
            }
        }

        if (biomeIds.isEmpty()) {
            biomeIds.add("unknown:biome");
            biomeMapCols.add(0x888888);
            biomeGrass.add(0x79C05A);
            biomeFoliage.add(0x59AE30);
            biomeWater.add(0x3F76E4);
        }

        boolean hasFluid = !gen.defaultFluid().getFluidState().isEmpty();
        int fluidRgb = QaSheetRenderer.colorForBlockState(gen.defaultFluid());
        int genMaxY = Math.min(
                gen.dimensionType().minY() + gen.dimensionType().height() - 1,
                gen.dimensionType().minY() + gen.dimensionType().logicalHeight() - 1
        );

        return new VoxelVolume(
                minBlockX, minBlockY, minBlockZ,
                sizeX, sizeY, sizeZ,
                gen.seaLevel(),
                gen.dimensionType().hasCeiling(),
                WorldgenOracle.isVoidLikeDimension(gen.dimensionId()),
                hasFluid,
                fluidRgb,
                genMaxY,
                bricks, uniformPal, yMax, biomes4x4x4,
                palIds.toArray(String[]::new),
                toIntArray(palRgbs),
                toByteArray(palFlagsList),
                toByteArray(palTintList),
                toIntArray(palTop),
                toIntArray(palSide),
                toIntArray(palBot),
                biomeIds.toArray(String[]::new),
                toIntArray(biomeMapCols),
                toIntArray(biomeGrass),
                toIntArray(biomeFoliage),
                toIntArray(biomeWater)
        );
    }

    /**
     * Pure synthetic volume builder for headless JUnit tests (zero Minecraft chunk/registry dependencies).
     */
    public static VoxelVolume createSyntheticForTest(
            int bricksX, int bricksY, int bricksZ,
            byte[] @Nullable [] bricks, byte[] uniformPal,
            int[] palAvgRgb, byte[] palFlags, int[] palTileIdx
    ) {
        int sizeX = bricksX << 4;
        int sizeY = bricksY << 4;
        int sizeZ = bricksZ << 4;
        short[] yMax = new short[sizeX * sizeZ];
        Arrays.fill(yMax, (short) -1);
        for (int by = 0; by < bricksY; by++) {
            for (int bz = 0; bz < bricksZ; bz++) {
                for (int bx = 0; bx < bricksX; bx++) {
                    int bLinear = ((by * bricksZ) + bz) * bricksX + bx;
                    byte[] data = bricks[bLinear];
                    int uni = uniformPal[bLinear] & 0xFF;
                    if (data == null && uni == 0) {
                        continue;
                    }
                    for (int ly = 0; ly < 16; ly++) {
                        int wy = (by << 4) + ly;
                        for (int lz = 0; lz < 16; lz++) {
                            int colRow = ((bz << 4) + lz) * sizeX + (bx << 4);
                            for (int lx = 0; lx < 16; lx++) {
                                int p = data != null ? (data[(ly << 8) | (lz << 4) | lx] & 0xFF) : uni;
                                if (p != 0 && wy > yMax[colRow + lx]) {
                                    yMax[colRow + lx] = (short) wy;
                                }
                            }
                        }
                    }
                }
            }
        }
        int palLen = palAvgRgb.length;
        String[] palIds = new String[palLen];
        byte[] palTints = new byte[palLen];
        for (int i = 0; i < palLen; i++) {
            palIds[i] = i == 0 ? "minecraft:air" : ("test:block_" + i);
        }
        byte[] biomes = new byte[(sizeX >> 2) * (sizeY >> 2) * (sizeZ >> 2)];
        return new VoxelVolume(
                0, 0, 0, sizeX, sizeY, sizeZ,
                0, false, true, false, 0x3F76E4, sizeY - 1,
                bricks, uniformPal, yMax, biomes,
                palIds, palAvgRgb, palFlags, palTints, palTileIdx, palTileIdx, palTileIdx,
                new String[]{"test:biome"}, new int[]{0x44AA66}, new int[]{0x79C05A}, new int[]{0x59AE30}, new int[]{0x3F76E4}
        );
    }

    private static int resolveBlockPalette(
            BlockState state,
            VoxelTextureBank texBank,
            Map<Block, Integer> blockToPal,
            List<String> palIds,
            List<Integer> palRgbs,
            List<Byte> palFlagsList,
            List<Byte> palTintList,
            List<Integer> palTop,
            List<Integer> palSide,
            List<Integer> palBot
    ) {
        Block block = state.getBlock();
        Integer existing = blockToPal.get(block);
        if (existing != null) {
            return existing;
        }
        VoxelTextureBank.BlockMaterial mat = texBank.materialFor(state);
        if (palIds.size() < MIXED_BRICK) { // strict cap <= 254 so 255 remains MIXED_BRICK sentinel!
            int idx = palIds.size();
            palIds.add(WorldgenOracle.blockIdOf(state));
            palRgbs.add(mat.avgRgb());
            palFlagsList.add(mat.flags());
            palTintList.add((byte) mat.tintChannel().ordinal());
            palTop.add(mat.topTileIdx());
            palSide.add(mat.sideTileIdx());
            palBot.add(mat.bottomTileIdx());
            blockToPal.put(block, idx);
            return idx;
        }
        // Palette overflow (>254 distinct blocks): fold to nearest RGB matching primary flags
        int targetRgb = mat.avgRgb();
        int tr = (targetRgb >>> 16) & 0xFF;
        int tg = (targetRgb >>> 8) & 0xFF;
        int tb = targetRgb & 0xFF;
        int bestIdx = 1;
        int bestDist = Integer.MAX_VALUE;
        for (int i = 1; i < palRgbs.size(); i++) {
            int c = palRgbs.get(i);
            int dr = ((c >>> 16) & 0xFF) - tr;
            int dg = ((c >>> 8) & 0xFF) - tg;
            int db = (c & 0xFF) - tb;
            int dist = dr * dr + dg * dg + db * db;
            if ((palFlagsList.get(i) & 0x03) != (mat.flags() & 0x03)) {
                dist += 500_000;
            }
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx = i;
            }
        }
        blockToPal.put(block, bestIdx);
        return bestIdx;
    }

    private static int resolveBiomeIdx(
            Holder<Biome> bh,
            int wx,
            int wz,
            Map<Holder<Biome>, Integer> map,
            List<String> ids,
            List<Integer> mapCols,
            List<Integer> grass,
            List<Integer> foliage,
            List<Integer> water
    ) {
        Integer existing = map.get(bh);
        if (existing != null) {
            return existing;
        }
        int idx = Math.min(255, ids.size());
        map.put(bh, idx);
        if (ids.size() < 256) {
            String id = WorldgenOracle.biomeIdOf(bh);
            Biome b = bh.value();
            int gCol;
            int fCol;
            int wCol;
            try {
                gCol = b.getGrassColor(wx, wz) & 0xFFFFFF;
            } catch (Throwable ignored) {
                gCol = 0x79C05A;
            }
            try {
                fCol = b.getFoliageColor() & 0xFFFFFF;
            } catch (Throwable ignored) {
                fCol = 0x59AE30;
            }
            try {
                wCol = b.getWaterColor() & 0xFFFFFF;
            } catch (Throwable ignored) {
                wCol = 0x3F76E4;
            }
            ids.add(id);
            mapCols.add(QaSheetRenderer.colorForBiomeId(id));
            grass.add(gCol == 0 ? 0x79C05A : gCol);
            foliage.add(fCol == 0 ? 0x59AE30 : fCol);
            water.add(wCol == 0 ? 0x3F76E4 : wCol);
        }
        return idx;
    }

    public int minBlockX() { return this.minBlockX; }
    public int minBlockY() { return this.minBlockY; }
    public int minBlockZ() { return this.minBlockZ; }
    public int maxBlockX() { return this.minBlockX + this.sizeX - 1; }
    public int maxBlockY() { return this.minBlockY + this.sizeY - 1; }
    public int maxBlockZ() { return this.minBlockZ + this.sizeZ - 1; }
    public int sizeX() { return this.sizeX; }
    public int sizeY() { return this.sizeY; }
    public int sizeZ() { return this.sizeZ; }
    public int bricksX() { return this.bricksX; }
    public int bricksY() { return this.bricksY; }
    public int bricksZ() { return this.bricksZ; }
    public int seaLevel() { return this.seaLevel; }
    public boolean hasCeiling() { return this.hasCeiling; }
    public boolean isVoidLike() { return this.isVoidLike; }
    public boolean hasFluid() { return this.hasFluid; }
    public int fluidRgb() { return this.fluidRgb; }
    public int genMaxY() { return this.genMaxY; }

    public int brickIndex(int bx, int by, int bz) {
        return ((by * this.bricksZ) + bz) * this.bricksX + bx;
    }

    public byte @Nullable [] brickData(int bLinear) {
        return this.bricks[bLinear];
    }

    public int uniformPalAt(int bLinear) {
        return this.uniformPal[bLinear] & 0xFF;
    }

    public int getPaletteLocal(int lx, int ly, int lz) {
        if (lx < 0 || lx >= this.sizeX || ly < 0 || ly >= this.sizeY || lz < 0 || lz >= this.sizeZ) {
            return 0;
        }
        int bLinear = (((ly >> 4) * this.bricksZ) + (lz >> 4)) * this.bricksX + (lx >> 4);
        byte[] data = this.bricks[bLinear];
        if (data == null) {
            return this.uniformPal[bLinear] & 0xFF;
        }
        return data[((ly & 15) << 8) | ((lz & 15) << 4) | (lx & 15)] & 0xFF;
    }

    public int getPaletteAt(int wx, int wy, int wz) {
        return getPaletteLocal(wx - this.minBlockX, wy - this.minBlockY, wz - this.minBlockZ);
    }

    public int yMaxLocal(int lx, int lz) {
        if (lx < 0 || lx >= this.sizeX || lz < 0 || lz >= this.sizeZ) {
            return this.minBlockY - 1;
        }
        return this.yMax[lz * this.sizeX + lx];
    }

    public int surfaceY(int wx, int wz) {
        return yMaxLocal(wx - this.minBlockX, wz - this.minBlockZ);
    }

    public int biomeIdxLocal(int lx, int ly, int lz) {
        int qx = Math.max(0, Math.min(this.qSizeX - 1, lx >> 2));
        int qy = Math.max(0, Math.min(this.qSizeY - 1, ly >> 2));
        int qz = Math.max(0, Math.min(this.qSizeZ - 1, lz >> 2));
        return this.biomes4x4x4[((qy * this.qSizeZ) + qz) * this.qSizeX + qx] & 0xFF;
    }

    public int palCount() { return this.palBlockIds.length; }
    public String palBlockId(int pal) { return this.palBlockIds[pal]; }
    public int palAvgRgb(int pal) { return this.palAvgRgb[pal]; }
    public byte palFlags(int pal) { return this.palFlags[pal]; }
    public int palTintChannel(int pal) { return this.palTintChannel[pal]; }
    public int palTopTile(int pal) { return this.palTopTile[pal]; }
    public int palSideTile(int pal) { return this.palSideTile[pal]; }
    public int palBottomTile(int pal) { return this.palBottomTile[pal]; }

    public int biomeCount() { return this.biomeIds.length; }
    public String biomeId(int bi) { return this.biomeIds[bi]; }
    public int biomeMapColor(int bi) { return this.biomeMapColors[bi]; }
    public int biomeGrassTint(int bi) { return this.biomeGrassTints[bi]; }
    public int biomeFoliageTint(int bi) { return this.biomeFoliageTints[bi]; }
    public int biomeWaterTint(int bi) { return this.biomeWaterTints[bi]; }

    private static int[] toIntArray(List<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }

    private static byte[] toByteArray(List<Byte> list) {
        byte[] out = new byte[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }
}
