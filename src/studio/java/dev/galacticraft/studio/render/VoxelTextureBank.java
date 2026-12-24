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

package dev.galacticraft.studio.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * High-fidelity 16x16 3-face ({@code top, side, bottom}) untinted texture bank dedicated to the
 * headless AI multi-camera voxel raycaster. Leaves {@link BlockTextureAtlas} (the 8x8 web atlas
 * at {@code /api/atlas.png}) completely untouched.
 *
 * <p>Initializes vanilla {@link GrassColor} and {@link FoliageColor} headlessly from the MC 1.21.1
 * JAR colormaps so biome grass/foliage tints match the live game instead of returning black,
 * supports per-texel {@link #TINT_TEXEL} masking (so dirt on {@code grass_block_side} is never
 * tinted green), fills transparent leaf holes with darkened opaque RGB ("Fast" leaves), and probes
 * Galacticraft 5 custom fluid textures under {@code textures/fluid/}.
 */
public final class VoxelTextureBank {
    public static final int TINT_TEXEL = 0x0100_0000;

    public static final byte BIT_OPAQUE = 0x01;
    public static final byte BIT_TRANSLUCENT_FLUID = 0x02;
    public static final byte BIT_EMISSIVE = 0x04;
    public static final byte BIT_NON_CUBE_FLORA = 0x08;
    public static final byte BIT_VEGETATION_OR_ROOF = 0x10;

    public enum TintChannel {
        NONE,
        GRASS,
        FOLIAGE,
        WATER
    }

    public record BlockMaterial(
            int topTileIdx,
            int sideTileIdx,
            int bottomTileIdx,
            int avgRgb,
            byte flags,
            TintChannel tintChannel
    ) {
        public int tileForFace(int faceType) {
            return switch (faceType) {
                case 0 -> this.topTileIdx;
                case 2 -> this.bottomTileIdx;
                default -> this.sideTileIdx;
            };
        }
    }

    private static volatile boolean colormapsInitialized = false;
    private static final Object COLORMAP_LOCK = new Object();

    private final int[] tileTexels; // 256 ints per 16x16 tile: 0x00RRGGBB | (tintBit ? TINT_TEXEL : 0)
    private final int tileCount;
    private final Map<Block, BlockMaterial> blockMaterials;

    private VoxelTextureBank(int[] tileTexels, int tileCount, Map<Block, BlockMaterial> blockMaterials) {
        this.tileTexels = tileTexels;
        this.tileCount = tileCount;
        this.blockMaterials = blockMaterials;
    }

    /**
     * Initializes vanilla {@link GrassColor} and {@link FoliageColor} lookup tables headlessly
     * from the MC 1.21.1 classpath JAR so {@code Biome#getGrassColor} and {@code Biome#getFoliageColor}
     * never return pitch-black {@code 0x000000} outside a Minecraft client.
     */
    public static void ensureColormapsInitialized() {
        if (colormapsInitialized) {
            return;
        }
        synchronized (COLORMAP_LOCK) {
            if (colormapsInitialized) {
                return;
            }
            int[] grass = loadColormap("assets/minecraft/textures/colormap/grass.png", 0x79C05A);
            int[] foliage = loadColormap("assets/minecraft/textures/colormap/foliage.png", 0x59AE30);
            GrassColor.init(grass);
            FoliageColor.init(foliage);
            colormapsInitialized = true;
        }
    }

    private static int[] loadColormap(String resource, int fallbackRgb) {
        int[] pixels = new int[65536];
        try (InputStream is = VoxelTextureBank.class.getClassLoader().getResourceAsStream(resource)) {
            if (is != null) {
                BufferedImage img = ImageIO.read(is);
                if (img != null && img.getWidth() >= 256 && img.getHeight() >= 256) {
                    img.getRGB(0, 0, 256, 256, pixels, 0, 256);
                    for (int i = 0; i < pixels.length; i++) {
                        pixels[i] &= 0xFFFFFF;
                    }
                    return pixels;
                }
            }
        } catch (IOException ignored) {
        }
        java.util.Arrays.fill(pixels, fallbackRgb);
        return pixels;
    }

    public int tileCount() {
        return this.tileCount;
    }

    /**
     * Samples a packed 16x16 texel ({@code 0x00RRGGBB | TINT_TEXEL}) for {@code tileIdx}.
     */
    public int sampleTexel(int tileIdx, int u, int v) {
        if (tileIdx < 0 || tileIdx >= this.tileCount) {
            return 0x888888;
        }
        return this.tileTexels[(tileIdx << 8) | ((v & 15) << 4) | (u & 15)];
    }

    public BlockMaterial materialFor(BlockState state) {
        BlockMaterial mat = this.blockMaterials.get(state.getBlock());
        if (mat != null) {
            return mat;
        }
        return fallbackMaterial(state);
    }

    /**
     * Builds a synthetic texture bank with no Minecraft JAR or filesystem textures (for pure unit tests).
     */
    public static VoxelTextureBank syntheticForTest(int[] flatTiles, int tileCount) {
        return new VoxelTextureBank(flatTiles, tileCount, new IdentityHashMap<>());
    }

    public static VoxelTextureBank build(Path modRoot) {
        ensureColormapsInitialized();

        Path gcBlockTexRoot = modRoot.resolve("src/main/resources/assets/galacticraft/textures/block");
        Path gcFluidTexRoot = modRoot.resolve("src/main/resources/assets/galacticraft/textures/fluid");
        Path gcGenModels = modRoot.resolve("src/main/generated/assets/galacticraft/models/block");
        Path gcResModels = modRoot.resolve("src/main/resources/assets/galacticraft/models/block");

        Map<String, Path> gcBlockPngs = indexPngs(gcBlockTexRoot);
        Map<String, Path> gcFluidPngs = indexPngs(gcFluidTexRoot);

        List<int[]> tiles = new ArrayList<>(512);
        Map<String, Integer> tileByKey = new HashMap<>(512);

        // Tile 0: neutral fallback stone-gray texture
        int[] fallbackTile = new int[256];
        java.util.Arrays.fill(fallbackTile, 0x888888);
        tiles.add(fallbackTile);
        tileByKey.put("__fallback__", 0);

        Map<Block, BlockMaterial> materials = new IdentityHashMap<>(BuiltInRegistries.BLOCK.size());

        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState defState = block.defaultBlockState();
            if (defState.isAir()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            String ns = id.getNamespace();
            String path = id.getPath();

            byte flags = classifyFlags(defState, path);
            TintChannel tint = classifyTintChannel(defState, ns, path);

            int topIdx = -1;
            int sideIdx = -1;
            int bottomIdx = -1;

            if ("galacticraft".equals(ns)) {
                FaceRefs refs = resolveGc5FaceRefs(path, defState, gcBlockPngs, gcFluidPngs, gcGenModels, gcResModels);
                topIdx = loadGc5Tile(refs.top, refs.isFluid, gcBlockPngs, gcFluidPngs, tiles, tileByKey);
                sideIdx = loadGc5Tile(refs.side, refs.isFluid, gcBlockPngs, gcFluidPngs, tiles, tileByKey);
                bottomIdx = loadGc5Tile(refs.bottom, refs.isFluid, gcBlockPngs, gcFluidPngs, tiles, tileByKey);
            } else if ("minecraft".equals(ns)) {
                if (block == Blocks.GRASS_BLOCK) {
                    topIdx = loadVanillaTile("grass_block_top", true, false, 0xFFFFFF, tiles, tileByKey);
                    sideIdx = loadGrassSideComposite(tiles, tileByKey);
                    bottomIdx = loadVanillaTile("dirt", false, false, 0xFFFFFF, tiles, tileByKey);
                } else {
                    FaceRefs refs = resolveVanillaFaceRefs(path);
                    boolean isLeaf = defState.is(BlockTags.LEAVES);
                    int fixedTint = fixedVanillaLeafTint(path);
                    boolean allTexelsTinted = (tint != TintChannel.NONE);
                    topIdx = loadVanillaTile(refs.top, allTexelsTinted, isLeaf, fixedTint, tiles, tileByKey);
                    sideIdx = loadVanillaTile(refs.side, allTexelsTinted && !"grass_block".equals(path), isLeaf, fixedTint, tiles, tileByKey);
                    bottomIdx = loadVanillaTile(refs.bottom, allTexelsTinted && !"grass_block".equals(path), isLeaf, fixedTint, tiles, tileByKey);
                }
            }

            // Fill missing faces from whichever face loaded, or synthesize a solid color tile from MapColor
            int primary = topIdx >= 0 ? topIdx : (sideIdx >= 0 ? sideIdx : bottomIdx);
            if (primary < 0) {
                int col = QaSheetRenderer.colorForBlockState(defState);
                String solidKey = "__solid_" + Integer.toHexString(col);
                primary = tileByKey.computeIfAbsent(solidKey, ignored -> {
                    int[] arr = new int[256];
                    java.util.Arrays.fill(arr, col & 0xFFFFFF);
                    int next = tiles.size();
                    tiles.add(arr);
                    return next;
                });
            }
            if (topIdx < 0) topIdx = primary;
            if (sideIdx < 0) sideIdx = primary;
            if (bottomIdx < 0) bottomIdx = primary;

            int avgRgb = computeTileAvgRgb(tiles.get(topIdx));
            materials.put(block, new BlockMaterial(topIdx, sideIdx, bottomIdx, avgRgb, flags, tint));
        }

        int count = tiles.size();
        int[] flat = new int[count * 256];
        for (int i = 0; i < count; i++) {
            System.arraycopy(tiles.get(i), 0, flat, i << 8, 256);
        }
        return new VoxelTextureBank(flat, count, materials);
    }

    private static BlockMaterial fallbackMaterial(BlockState state) {
        int col = QaSheetRenderer.colorForBlockState(state);
        byte flags = classifyFlags(state, BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
        return new BlockMaterial(0, 0, 0, col, flags, TintChannel.NONE);
    }

    private static byte classifyFlags(BlockState state, String path) {
        byte flags = 0;
        boolean isFluid = !state.getFluidState().isEmpty();
        boolean isLava = state.getFluidState().is(FluidTags.LAVA) || path.contains("lava") || path.contains("magma");
        if (isFluid) {
            if (isLava) {
                flags |= BIT_OPAQUE | BIT_EMISSIVE;
            } else {
                flags |= BIT_TRANSLUCENT_FLUID;
            }
        } else {
            boolean isLeaf = state.is(BlockTags.LEAVES);
            boolean isSnowLayer = state.is(Blocks.SNOW);
            boolean forceSolid = isLeaf || isSnowLayer
                    || state.is(Blocks.SOUL_SAND)
                    || state.is(Blocks.MUD)
                    || state.is(Blocks.HONEY_BLOCK)
                    || state.is(Blocks.POWDER_SNOW)
                    || state.is(Blocks.ICE)
                    || state.is(Blocks.PACKED_ICE)
                    || state.is(Blocks.BLUE_ICE)
                    || state.is(Blocks.FARMLAND)
                    || state.is(Blocks.DIRT_PATH);
            boolean isFlora = false;
            if (!forceSolid) {
                if (state.is(BlockTags.REPLACEABLE) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS)) {
                    isFlora = true;
                } else {
                    try {
                        isFlora = !Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
                    } catch (Throwable ignored) {
                        isFlora = false;
                    }
                }
            }
            if (isFlora) {
                flags |= BIT_NON_CUBE_FLORA;
            } else {
                flags |= BIT_OPAQUE;
            }
            if (state.getLightEmission() >= 8 || path.contains("glowstone") || path.contains("shroomlight")
                    || path.contains("sea_lantern") || path.contains("magma")) {
                flags |= BIT_EMISSIVE;
            }
        }

        if (state.is(BlockTags.LEAVES)
                || state.is(BlockTags.LOGS)
                || state.is(BlockTags.WART_BLOCKS)
                || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.REPLACEABLE)
                || state.is(BlockTags.SAPLINGS)
                || path.contains("mushroom")
                || path.contains("vine")
                || path.contains("bamboo")
                || path.contains("cactus")
                || path.contains("sugar_cane")) {
            flags |= BIT_VEGETATION_OR_ROOF;
        }
        return flags;
    }

    private static TintChannel classifyTintChannel(BlockState state, String ns, String path) {
        if (!"minecraft".equals(ns)) {
            return TintChannel.NONE;
        }
        if (state.is(Blocks.WATER)) {
            return TintChannel.WATER;
        }
        if (state.is(Blocks.GRASS_BLOCK)) {
            return TintChannel.GRASS;
        }
        if (state.is(BlockTags.LEAVES)) {
            // Only true grayscale leaves receive runtime biome foliage tint; spruce/birch get fixed tint,
            // cherry/azalea/flowering_azalea are pre-colored!
            if ("oak_leaves".equals(path)
                    || "jungle_leaves".equals(path)
                    || "acacia_leaves".equals(path)
                    || "dark_oak_leaves".equals(path)
                    || "mangrove_leaves".equals(path)) {
                return TintChannel.FOLIAGE;
            }
            return TintChannel.NONE;
        }
        return TintChannel.NONE;
    }

    private static int fixedVanillaLeafTint(String path) {
        if ("spruce_leaves".equals(path)) {
            return 0x619961;
        }
        if ("birch_leaves".equals(path)) {
            return 0x80A755;
        }
        return 0xFFFFFF;
    }

    private record FaceRefs(@Nullable String top, @Nullable String side, @Nullable String bottom, boolean isFluid) {
    }

    private static FaceRefs resolveGc5FaceRefs(
            String path,
            BlockState defState,
            Map<String, Path> gcBlockPngs,
            Map<String, Path> gcFluidPngs,
            Path genModels,
            Path resModels
    ) {
        if (!defState.getFluidState().isEmpty()) {
            String stripped = path.replace("liquid_", "").replace("_fluid", "");
            for (String cand : new String[]{path + "_still", stripped + "_still", path, stripped}) {
                if (gcFluidPngs.containsKey(cand)) {
                    return new FaceRefs(cand, cand, cand, true);
                }
            }
        }
        String top = null;
        String side = null;
        String bottom = null;
        JsonObject tex = readModelTextures(genModels.resolve(path + ".json"));
        if (tex == null) {
            tex = readModelTextures(resModels.resolve(path + ".json"));
        }
        if (tex != null) {
            String all = cleanGc5Ref(getTexField(tex, "all"));
            top = firstValidGc5(gcBlockPngs, cleanGc5Ref(getTexField(tex, "top")), cleanGc5Ref(getTexField(tex, "up")), cleanGc5Ref(getTexField(tex, "end")), all);
            side = firstValidGc5(gcBlockPngs, cleanGc5Ref(getTexField(tex, "side")), cleanGc5Ref(getTexField(tex, "north")), all, top);
            bottom = firstValidGc5(gcBlockPngs, cleanGc5Ref(getTexField(tex, "bottom")), cleanGc5Ref(getTexField(tex, "down")), cleanGc5Ref(getTexField(tex, "end")), all, side);
        }
        if (top == null && gcBlockPngs.containsKey(path + "_top")) top = path + "_top";
        if (side == null && gcBlockPngs.containsKey(path + "_side")) side = path + "_side";
        if (bottom == null && gcBlockPngs.containsKey(path + "_bottom")) bottom = path + "_bottom";
        if (top == null && gcBlockPngs.containsKey(path)) top = path;
        if (side == null && gcBlockPngs.containsKey(path)) side = path;
        if (bottom == null && gcBlockPngs.containsKey(path)) bottom = path;
        if (top == null) {
            for (String suf : new String[]{"_top", "_side", "_front", "_still", "_block"}) {
                if (gcBlockPngs.containsKey(path + suf)) {
                    top = path + suf;
                    break;
                }
            }
        }
        if (side == null) side = top;
        if (bottom == null) bottom = side;
        return new FaceRefs(top, side, bottom, false);
    }

    private static FaceRefs resolveVanillaFaceRefs(String path) {
        return switch (path) {
            case "water" -> new FaceRefs("water_still", "water_still", "water_still", true);
            case "lava" -> new FaceRefs("lava_still", "lava_still", "lava_still", true);
            case "podzol" -> new FaceRefs("podzol_top", "podzol_side", "dirt", false);
            case "mycelium" -> new FaceRefs("mycelium_top", "mycelium_side", "dirt", false);
            case "crimson_nylium" -> new FaceRefs("crimson_nylium", "crimson_nylium_side", "netherrack", false);
            case "warped_nylium" -> new FaceRefs("warped_nylium", "warped_nylium_side", "netherrack", false);
            case "sandstone" -> new FaceRefs("sandstone_top", "sandstone", "sandstone_bottom", false);
            case "red_sandstone" -> new FaceRefs("red_sandstone_top", "red_sandstone", "red_sandstone_bottom", false);
            case "basalt" -> new FaceRefs("basalt_top", "basalt_side", "basalt_top", false);
            case "polished_basalt" -> new FaceRefs("polished_basalt_top", "polished_basalt_side", "polished_basalt_top", false);
            case "bone_block" -> new FaceRefs("bone_block_top", "bone_block_side", "bone_block_top", false);
            case "ancient_debris" -> new FaceRefs("ancient_debris_top", "ancient_debris_side", "ancient_debris_top", false);
            case "quartz_block" -> new FaceRefs("quartz_block_top", "quartz_block_side", "quartz_block_bottom", false);
            case "muddy_mangrove_roots" -> new FaceRefs("muddy_mangrove_roots_top", "muddy_mangrove_roots_side", "muddy_mangrove_roots_top", false);
            case "magma_block" -> new FaceRefs("magma", "magma", "magma", false);
            case "snow", "snow_block", "powder_snow" -> new FaceRefs("snow", "snow", "snow", false);
            case "cactus" -> new FaceRefs("cactus_top", "cactus_side", "cactus_bottom", false);
            case "pumpkin", "carved_pumpkin" -> new FaceRefs("pumpkin_top", "pumpkin_side", "pumpkin_top", false);
            case "melon" -> new FaceRefs("melon_top", "melon_side", "melon_top", false);
            case "hay_block" -> new FaceRefs("hay_block_top", "hay_block_side", "hay_block_top", false);
            default -> {
                if (path.endsWith("_log") || path.endsWith("_stem")) {
                    yield new FaceRefs(path + "_top", path, path + "_top", false);
                }
                if (path.endsWith("_wood")) {
                    String log = path.substring(0, path.length() - 5) + "_log";
                    yield new FaceRefs(log, log, log, false);
                }
                yield new FaceRefs(path, path, path, false);
            }
        };
    }

    private static int loadGc5Tile(
            @Nullable String rel,
            boolean isFluid,
            Map<String, Path> gcBlockPngs,
            Map<String, Path> gcFluidPngs,
            List<int[]> tiles,
            Map<String, Integer> tileByKey
    ) {
        if (rel == null) {
            return -1;
        }
        String key = (isFluid ? "gc5fluid:" : "gc5block:") + rel;
        Integer cached = tileByKey.get(key);
        if (cached != null) {
            return cached;
        }
        Path p = isFluid ? gcFluidPngs.get(rel) : gcBlockPngs.get(rel);
        if (p == null || !Files.isRegularFile(p)) {
            return -1;
        }
        try {
            BufferedImage raw = ImageIO.read(p.toFile());
            int[] texels = extract16x16Texels(raw, false, false, 0xFFFFFF);
            if (texels == null) {
                return -1;
            }
            int idx = tiles.size();
            tiles.add(texels);
            tileByKey.put(key, idx);
            return idx;
        } catch (IOException ignored) {
            return -1;
        }
    }

    private static int loadVanillaTile(
            @Nullable String texName,
            boolean markAllTinted,
            boolean fastLeafAlphaFill,
            int fixedTint,
            List<int[]> tiles,
            Map<String, Integer> tileByKey
    ) {
        if (texName == null) {
            return -1;
        }
        String key = "mc:" + texName + ":" + markAllTinted + ":" + fastLeafAlphaFill + ":" + Integer.toHexString(fixedTint);
        Integer cached = tileByKey.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage raw = readVanillaPng("assets/minecraft/textures/block/" + texName + ".png");
        if (raw == null) {
            return -1;
        }
        int[] texels = extract16x16Texels(raw, markAllTinted, fastLeafAlphaFill, fixedTint);
        if (texels == null) {
            return -1;
        }
        int idx = tiles.size();
        tiles.add(texels);
        tileByKey.put(key, idx);
        return idx;
    }

    private static int loadGrassSideComposite(List<int[]> tiles, Map<String, Integer> tileByKey) {
        String key = "mc:grass_block_side_composite";
        Integer cached = tileByKey.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage baseRaw = readVanillaPng("assets/minecraft/textures/block/grass_block_side.png");
        BufferedImage overRaw = readVanillaPng("assets/minecraft/textures/block/grass_block_side_overlay.png");
        if (baseRaw == null) {
            return -1;
        }
        BufferedImage base = crop16x16(baseRaw);
        BufferedImage over = overRaw != null ? crop16x16(overRaw) : null;
        int[] out = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int oArgb = over != null ? over.getRGB(x, y) : 0;
                int oAlpha = (oArgb >>> 24) & 0xFF;
                if (oAlpha > 128) {
                    // Overlay grass skirt receives runtime biome grass tint (TINT_TEXEL=1)
                    out[(y << 4) | x] = (oArgb & 0xFFFFFF) | TINT_TEXEL;
                } else {
                    // Lower brown dirt pixels stay strictly untinted (TINT_TEXEL=0)
                    out[(y << 4) | x] = base.getRGB(x, y) & 0xFFFFFF;
                }
            }
        }
        int idx = tiles.size();
        tiles.add(out);
        tileByKey.put(key, idx);
        return idx;
    }

    private static @Nullable BufferedImage readVanillaPng(String resource) {
        try (InputStream is = VoxelTextureBank.class.getClassLoader().getResourceAsStream(resource)) {
            return is != null ? ImageIO.read(is) : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static BufferedImage crop16x16(BufferedImage raw) {
        int w = raw.getWidth();
        int h = Math.min(raw.getHeight(), w);
        BufferedImage frame = raw.getSubimage(0, 0, w, h);
        if (w == 16 && h == 16 && frame.getType() == BufferedImage.TYPE_INT_ARGB) {
            return frame;
        }
        BufferedImage scaled = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(frame, 0, 0, 16, 16, null);
        g.dispose();
        return scaled;
    }

    private static int @Nullable [] extract16x16Texels(
            @Nullable BufferedImage raw,
            boolean markAllTinted,
            boolean fastLeafAlphaFill,
            int fixedTint
    ) {
        if (raw == null || raw.getWidth() <= 0 || raw.getHeight() <= 0) {
            return null;
        }
        BufferedImage img = crop16x16(raw);
        int[] out = new int[256];

        long rSum = 0;
        long gSum = 0;
        long bSum = 0;
        int opaqueCount = 0;
        if (fastLeafAlphaFill) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int argb = img.getRGB(x, y);
                    if (((argb >>> 24) & 0xFF) >= 128) {
                        rSum += (argb >>> 16) & 0xFF;
                        gSum += (argb >>> 8) & 0xFF;
                        bSum += argb & 0xFF;
                        opaqueCount++;
                    }
                }
            }
        }
        int leafFillRgb = opaqueCount > 0
                ? ((Math.round((rSum / (float) opaqueCount) * 0.45F) << 16)
                | (Math.round((gSum / (float) opaqueCount) * 0.45F) << 8)
                | Math.round((bSum / (float) opaqueCount) * 0.45F))
                : 0x3A4A3A;

        int tr = (fixedTint >>> 16) & 0xFF;
        int tg = (fixedTint >>> 8) & 0xFF;
        int tb = fixedTint & 0xFF;
        boolean applyFixed = fixedTint != 0xFFFFFF;
        int tintMask = markAllTinted ? TINT_TEXEL : 0;

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int argb = img.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int rgb = (fastLeafAlphaFill && a < 128) ? leafFillRgb : (argb & 0xFFFFFF);
                if (applyFixed) {
                    int r = (((rgb >>> 16) & 0xFF) * tr) / 255;
                    int g = (((rgb >>> 8) & 0xFF) * tg) / 255;
                    int b = ((rgb & 0xFF) * tb) / 255;
                    rgb = (r << 16) | (g << 8) | b;
                }
                out[(y << 4) | x] = rgb | tintMask;
            }
        }
        return out;
    }

    private static int computeTileAvgRgb(int[] texels) {
        long r = 0;
        long g = 0;
        long b = 0;
        for (int t : texels) {
            r += (t >>> 16) & 0xFF;
            g += (t >>> 8) & 0xFF;
            b += t & 0xFF;
        }
        return ((int) (r >> 8) << 16) | ((int) (g >> 8) << 8) | (int) (b >> 8);
    }

    private static Map<String, Path> indexPngs(Path root) {
        Map<String, Path> map = new HashMap<>();
        if (!Files.isDirectory(root)) {
            return map;
        }
        try (var stream = Files.walk(root)) {
            stream.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .forEach(p -> {
                        String rel = root.relativize(p).toString().replace('\\', '/');
                        map.put(rel.substring(0, rel.length() - 4), p);
                    });
        } catch (IOException ignored) {
        }
        return map;
    }

    private static @Nullable JsonObject readModelTextures(Path modelJson) {
        if (!Files.isRegularFile(modelJson)) {
            return null;
        }
        try {
            JsonObject obj = JsonParser.parseString(Files.readString(modelJson, StandardCharsets.UTF_8)).getAsJsonObject();
            return obj.has("textures") && obj.get("textures").isJsonObject()
                    ? obj.getAsJsonObject("textures")
                    : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static @Nullable String getTexField(JsonObject tex, String key) {
        if (tex.has(key) && tex.get(key).isJsonPrimitive()) {
            String v = tex.get(key).getAsString();
            if (!v.startsWith("#")) {
                return v;
            }
        }
        return null;
    }

    private static @Nullable String cleanGc5Ref(@Nullable String ref) {
        if (ref == null) {
            return null;
        }
        return ref.replace("galacticraft:block/", "").replace("block/", "");
    }

    private static @Nullable String firstValidGc5(Map<String, Path> map, @Nullable String... cands) {
        for (String c : cands) {
            if (c != null && map.containsKey(c)) {
                return c;
            }
        }
        return null;
    }
}
