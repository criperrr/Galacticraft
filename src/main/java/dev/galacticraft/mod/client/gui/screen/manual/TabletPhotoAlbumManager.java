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

package dev.galacticraft.mod.client.gui.screen.manual;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.galacticraft.mod.Constant;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-side manager for AstroCam expedition photos taken with the Aerospace Tablet: persists
 * PNG captures + metadata JSON under {@code screenshots/galacticraft_tablet/}, applies optical
 * filters onto {@link NativeImage}, caches bounded {@link DynamicTexture} handles for gallery and
 * custom tablet wallpapers, and supports favorite / rename / delete / folder opening.
 */
@Environment(EnvType.CLIENT)
public final class TabletPhotoAlbumManager {
    public enum OpticalFilter {
        NORMAL("normal", "Normal"),
        APOLLO("apollo", "Apollo 1969"),
        THERMAL("thermal", "FLIR"),
        SPECTRAL("spectral", "Espectral"),
        BW("bw", "Lunar P&B");

        private final String id;
        private final String label;

        OpticalFilter(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public String id() {
            return this.id;
        }

        public String label() {
            return this.label;
        }

        public static @NotNull OpticalFilter byId(@Nullable String id) {
            for (OpticalFilter f : values()) {
                if (f.id.equalsIgnoreCase(id)) {
                    return f;
                }
            }
            return NORMAL;
        }
    }

    public record PhotoRecord(
            @NotNull String id,
            @NotNull String fileName,
            @NotNull String caption,
            @NotNull String planetName,
            @NotNull String coords,
            @NotNull String gravity,
            @NotNull String temperature,
            @NotNull String solLabel,
            @NotNull String filterId,
            boolean favorite,
            boolean stamped
    ) {
        public PhotoRecord withFavorite(boolean fav) {
            return new PhotoRecord(id, fileName, caption, planetName, coords, gravity, temperature, solLabel, filterId, fav, stamped);
        }

        public PhotoRecord withCaption(@NotNull String nextCaption) {
            return new PhotoRecord(id, fileName, nextCaption, planetName, coords, gravity, temperature, solLabel, filterId, favorite, stamped);
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_CACHED_TEXTURES = 24;
    private static final List<PhotoRecord> PHOTOS = new ArrayList<>();
    private static final Map<String, ResourceLocation> TEX_CACHE = new LinkedHashMap<>(16, 0.75F, true);
    private static final Map<String, DynamicTexture> DYN_CACHE = new LinkedHashMap<>();
    private static boolean loaded = false;

    private TabletPhotoAlbumManager() {
    }

    public static @NotNull Path albumDirectory() {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameDirectory.toPath().resolve("screenshots").resolve("galacticraft_tablet");
    }

    private static @NotNull Path metadataPath() {
        return albumDirectory().resolve("album.json");
    }

    public static void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        PHOTOS.clear();
        Path meta = metadataPath();
        if (!Files.isRegularFile(meta)) {
            return;
        }
        try {
            String raw = Files.readString(meta, StandardCharsets.UTF_8);
            JsonArray arr = JsonParser.parseString(raw).getAsJsonArray();
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject o = el.getAsJsonObject();
                String id = getStr(o, "id", "");
                String file = getStr(o, "fileName", "");
                if (id.isEmpty() || file.isEmpty() || !Files.isRegularFile(albumDirectory().resolve(file))) {
                    continue;
                }
                PHOTOS.add(new PhotoRecord(
                        id,
                        file,
                        getStr(o, "caption", "Expedition Capture"),
                        getStr(o, "planetName", "Space"),
                        getStr(o, "coords", "0, 64, 0"),
                        getStr(o, "gravity", "1.00g"),
                        getStr(o, "temperature", "15 C"),
                        getStr(o, "solLabel", "Sol 1"),
                        getStr(o, "filterId", "normal"),
                        o.has("favorite") && o.get("favorite").getAsBoolean(),
                        !o.has("stamped") || o.get("stamped").getAsBoolean()
                ));
            }
        } catch (Exception ignored) {
        }
    }

    private static String getStr(JsonObject o, String key, String fallback) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : fallback;
    }

    private static void saveMetadata() {
        try {
            Path dir = albumDirectory();
            Files.createDirectories(dir);
            JsonArray arr = new JsonArray();
            for (PhotoRecord rec : PHOTOS) {
                JsonObject o = new JsonObject();
                o.addProperty("id", rec.id());
                o.addProperty("fileName", rec.fileName());
                o.addProperty("caption", rec.caption());
                o.addProperty("planetName", rec.planetName());
                o.addProperty("coords", rec.coords());
                o.addProperty("gravity", rec.gravity());
                o.addProperty("temperature", rec.temperature());
                o.addProperty("solLabel", rec.solLabel());
                o.addProperty("filterId", rec.filterId());
                o.addProperty("favorite", rec.favorite());
                o.addProperty("stamped", rec.stamped());
                arr.add(o);
            }
            Files.writeString(metadataPath(), GSON.toJson(arr), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    public static @NotNull List<PhotoRecord> photos() {
        ensureLoaded();
        return Collections.unmodifiableList(PHOTOS);
    }

    public static @Nullable PhotoRecord byId(@Nullable String id) {
        if (id == null) {
            return null;
        }
        ensureLoaded();
        for (PhotoRecord p : PHOTOS) {
            if (p.id().equals(id)) {
                return p;
            }
        }
        return null;
    }

    /**
     * Downscales, filters, saves, and registers a live framebuffer capture into the album.
     * Takes ownership of {@code rawCapture} and closes it safely.
     */
    public static @Nullable PhotoRecord saveCapture(
            @NotNull NativeImage rawCapture,
            @NotNull OpticalFilter filter,
            @NotNull String planetName,
            @NotNull String coords,
            @NotNull String gravity,
            @NotNull String temperature,
            @NotNull String solLabel,
            boolean stamped
    ) {
        ensureLoaded();
        NativeImage processed = null;
        try {
            int outW = 640;
            int outH = 360;
            processed = new NativeImage(outW, outH, false);
            int srcW = rawCapture.getWidth();
            int srcH = rawCapture.getHeight();
            for (int y = 0; y < outH; y++) {
                int sy = Mth.clamp((y * srcH) / outH, 0, srcH - 1);
                for (int x = 0; x < outW; x++) {
                    int sx = Mth.clamp((x * srcW) / outW, 0, srcW - 1);
                    int abgr = rawCapture.getPixelRGBA(sx, sy);
                    processed.setPixelRGBA(x, y, applyFilterAbgr(abgr, filter, x, y, outW, outH));
                }
            }

            Path dir = albumDirectory();
            Files.createDirectories(dir);
            String id = "photo_" + System.nanoTime();
            String fileName = id + ".png";
            Path outPath = dir.resolve(fileName);
            processed.writeToFile(outPath);

            String caption = planetName + " (" + filter.label() + ")";
            PhotoRecord record = new PhotoRecord(
                    id, fileName, caption, planetName, coords, gravity, temperature, solLabel, filter.id(), false, stamped
            );
            PHOTOS.addFirst(record);
            saveMetadata();
            registerTextureFromImage(id, processed);
            processed = null; // Owned by DynamicTexture now
            return record;
        } catch (Exception ignored) {
            return null;
        } finally {
            rawCapture.close();
            if (processed != null) {
                processed.close();
            }
        }
    }

    private static int applyFilterAbgr(int abgr, OpticalFilter filter, int x, int y, int w, int h) {
        int r = FastColor.ABGR32.red(abgr);
        int g = FastColor.ABGR32.green(abgr);
        int b = FastColor.ABGR32.blue(abgr);

        switch (filter) {
            case APOLLO -> {
                // Warm Kodachrome contrast + subtle lens vignette
                float dx = (x / (float) w) - 0.5F;
                float dy = (y / (float) h) - 0.5F;
                float vig = Mth.clamp(1.0F - (dx * dx + dy * dy) * 0.65F, 0.55F, 1.0F);
                int nr = Mth.clamp(Math.round((r * 1.12F + g * 0.08F + 6) * vig), 0, 255);
                int ng = Mth.clamp(Math.round((g * 1.04F + r * 0.04F) * vig), 0, 255);
                int nb = Mth.clamp(Math.round((b * 0.86F) * vig), 0, 255);
                return FastColor.ABGR32.color(255, nb, ng, nr);
            }
            case THERMAL -> {
                float lum = (r * 0.299F + g * 0.587F + b * 0.114F) / 255.0F;
                int nr, ng, nb;
                if (lum < 0.35F) {
                    float t = lum / 0.35F;
                    nr = Math.round(16 + t * 124);
                    ng = Math.round(10 + t * 18);
                    nb = Math.round(70 + t * 120);
                } else if (lum < 0.72F) {
                    float t = (lum - 0.35F) / 0.37F;
                    nr = Math.round(140 + t * 112);
                    ng = Math.round(28 + t * 126);
                    nb = Math.round(190 - t * 155);
                } else {
                    float t = (lum - 0.72F) / 0.28F;
                    nr = 255;
                    ng = Math.round(154 + t * 101);
                    nb = Math.round(35 + t * 215);
                }
                return FastColor.ABGR32.color(255, Mth.clamp(nb, 0, 255), Mth.clamp(ng, 0, 255), Mth.clamp(nr, 0, 255));
            }
            case SPECTRAL -> {
                int nr = Mth.clamp(Math.round(r * 0.72F + b * 0.18F), 0, 255);
                int ng = Mth.clamp(Math.round(g * 1.08F + 10), 0, 255);
                int nb = Mth.clamp(Math.round(b * 1.24F + 18), 0, 255);
                return FastColor.ABGR32.color(255, nb, ng, nr);
            }
            case BW -> {
                int lum = Mth.clamp(Math.round((r * 0.299F + g * 0.587F + b * 0.114F - 128) * 1.22F + 128), 0, 255);
                return FastColor.ABGR32.color(255, lum, lum, lum);
            }
            default -> {
                return FastColor.ABGR32.color(255, b, g, r);
            }
        }
    }

    public static @Nullable ResourceLocation textureFor(@NotNull String photoId) {
        ensureLoaded();
        ResourceLocation cached = TEX_CACHE.get(photoId);
        if (cached != null) {
            return cached;
        }
        PhotoRecord rec = byId(photoId);
        if (rec == null) {
            return null;
        }
        Path file = albumDirectory().resolve(rec.fileName());
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage img = NativeImage.read(in);
            return registerTextureFromImage(photoId, img);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static @NotNull ResourceLocation registerTextureFromImage(@NotNull String photoId, @NotNull NativeImage img) {
        Minecraft mc = Minecraft.getInstance();
        evictIfNeeded();
        DynamicTexture dyn = new DynamicTexture(img);
        ResourceLocation loc = Constant.id("tablet_photo/" + photoId.toLowerCase(java.util.Locale.ROOT));
        mc.getTextureManager().register(loc, dyn);
        TEX_CACHE.put(photoId, loc);
        DYN_CACHE.put(photoId, dyn);
        return loc;
    }

    private static void evictIfNeeded() {
        while (TEX_CACHE.size() >= MAX_CACHED_TEXTURES) {
            String oldestKey = TEX_CACHE.keySet().iterator().next();
            if (oldestKey.equals(TabletPreferences.customPhotoId()) && TEX_CACHE.size() > 1) {
                // Skip active wallpaper photo
                var it = TEX_CACHE.keySet().iterator();
                it.next();
                oldestKey = it.next();
            }
            releaseSingle(oldestKey);
        }
    }

    private static void releaseSingle(@NotNull String photoId) {
        ResourceLocation loc = TEX_CACHE.remove(photoId);
        DynamicTexture dyn = DYN_CACHE.remove(photoId);
        if (loc != null) {
            Minecraft.getInstance().getTextureManager().release(loc);
        }
        if (dyn != null) {
            dyn.close();
        }
    }

    public static @Nullable ResourceLocation activeCustomWallpaperTexture() {
        String customId = TabletPreferences.customPhotoId();
        if (customId == null) {
            return null;
        }
        ResourceLocation tex = textureFor(customId);
        if (tex == null) {
            TabletPreferences.setCustomPhotoId(null);
        }
        return tex;
    }

    public static void toggleFavorite(@NotNull String photoId) {
        ensureLoaded();
        for (int i = 0; i < PHOTOS.size(); i++) {
            PhotoRecord p = PHOTOS.get(i);
            if (p.id().equals(photoId)) {
                PHOTOS.set(i, p.withFavorite(!p.favorite()));
                saveMetadata();
                return;
            }
        }
    }

    public static void renamePhoto(@NotNull String photoId, @NotNull String newCaption) {
        ensureLoaded();
        for (int i = 0; i < PHOTOS.size(); i++) {
            PhotoRecord p = PHOTOS.get(i);
            if (p.id().equals(photoId)) {
                PHOTOS.set(i, p.withCaption(newCaption.trim()));
                saveMetadata();
                return;
            }
        }
    }

    public static void deletePhoto(@NotNull String photoId) {
        ensureLoaded();
        PhotoRecord target = byId(photoId);
        if (target == null) {
            return;
        }
        PHOTOS.removeIf(p -> p.id().equals(photoId));
        releaseSingle(photoId);
        if (photoId.equals(TabletPreferences.customPhotoId())) {
            TabletPreferences.setCustomPhotoId(null);
        }
        try {
            Files.deleteIfExists(albumDirectory().resolve(target.fileName()));
        } catch (Exception ignored) {
        }
        saveMetadata();
    }

    public static void openAlbumFolder() {
        try {
            Path dir = albumDirectory();
            Files.createDirectories(dir);
            Util.getPlatform().openPath(dir);
        } catch (Exception ignored) {
        }
    }

    public static void releaseAllTextures() {
        for (String key : List.copyOf(TEX_CACHE.keySet())) {
            releaseSingle(key);
        }
    }
}
