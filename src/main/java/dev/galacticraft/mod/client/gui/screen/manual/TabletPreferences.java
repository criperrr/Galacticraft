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
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.mod.Constant;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Client-side persisted preferences for the Aerospace Pad OS tablet (wallpaper theme, optional
 * custom photo wallpaper, accent color, HUD pin toggle, tooltip keybind hint, and tactile sounds).
 */
@Environment(EnvType.CLIENT)
public final class TabletPreferences {
    public record WallpaperPreset(
            @NotNull String id,
            @NotNull String labelKey,
            @NotNull ResourceLocation texture,
            int fallbackTopArgb,
            int fallbackBottomArgb
    ) {
    }

    public static final List<WallpaperPreset> WALLPAPERS = List.of(
            new WallpaperPreset("wp_moon", "manual.galacticraft.wp.moon", Constant.id("textures/gui/tablet/wallpapers/wp_moon.png"), 0xFF050A14, 0xFF10203A),
            new WallpaperPreset("wp_earth", "manual.galacticraft.wp.earth", Constant.id("textures/gui/tablet/wallpapers/wp_earth.png"), 0xFF040B16, 0xFF0E2845),
            new WallpaperPreset("wp_mars", "manual.galacticraft.wp.mars", Constant.id("textures/gui/tablet/wallpapers/wp_mars.png"), 0xFF0D0811, 0xFF2B161B),
            new WallpaperPreset("wp_deep", "manual.galacticraft.wp.deep", Constant.id("textures/gui/tablet/wallpapers/wp_deep.png"), 0xFF050711, 0xFF11162E),
            new WallpaperPreset("wp_saturn", "manual.galacticraft.wp.saturn", Constant.id("textures/gui/tablet/wallpapers/wp_saturn.png"), 0xFF0B0912, 0xFF291E17),
            new WallpaperPreset("wp_neptune", "manual.galacticraft.wp.neptune", Constant.id("textures/gui/tablet/wallpapers/wp_neptune.png"), 0xFF030918, 0xFF0B2652),
            new WallpaperPreset("wp_venus", "manual.galacticraft.wp.venus", Constant.id("textures/gui/tablet/wallpapers/wp_venus.png"), 0xFF130B08, 0xFF362012),
            new WallpaperPreset("wp_station", "manual.galacticraft.wp.station", Constant.id("textures/gui/tablet/wallpapers/wp_station.png"), 0xFF050C17, 0xFF0D2038)
    );

    public static final int[] ACCENT_PALETTE = {
            0xFF38BDF8, // Sky Cyan
            0xFF22D3EE, // Cryo Cyan
            0xFF34D399, // Orbital Emerald
            0xFFF59E0B, // Solar Amber
            0xFFFB923C, // Mars Orange
            0xFFA78BFA, // Deep Violet
            0xFFF472B6  // Lab Magenta
    };

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean loaded = false;

    private static String wallpaperId = "wp_moon";
    private static @Nullable String customPhotoId = null;
    private static int accentColor = 0xFF38BDF8;
    private static boolean showPinnedHud = true;
    private static boolean tooltipKeyHint = true;
    private static boolean uiSounds = true;
    private static boolean compactLayout = false;

    private TabletPreferences() {
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("galacticraft_tablet.json");
    }

    public static void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path path = configPath();
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            if (obj.has("wallpaperId") && obj.get("wallpaperId").isJsonPrimitive()) {
                wallpaperId = obj.get("wallpaperId").getAsString();
            }
            if (obj.has("customPhotoId") && obj.get("customPhotoId").isJsonPrimitive()) {
                String val = obj.get("customPhotoId").getAsString();
                customPhotoId = val.isBlank() ? null : val;
            }
            if (obj.has("accentColor") && obj.get("accentColor").isJsonPrimitive()) {
                accentColor = obj.get("accentColor").getAsInt() | 0xFF000000;
            }
            if (obj.has("showPinnedHud") && obj.get("showPinnedHud").isJsonPrimitive()) {
                showPinnedHud = obj.get("showPinnedHud").getAsBoolean();
            }
            if (obj.has("tooltipKeyHint") && obj.get("tooltipKeyHint").isJsonPrimitive()) {
                tooltipKeyHint = obj.get("tooltipKeyHint").getAsBoolean();
            }
            if (obj.has("uiSounds") && obj.get("uiSounds").isJsonPrimitive()) {
                uiSounds = obj.get("uiSounds").getAsBoolean();
            }
            if (obj.has("compactLayout") && obj.get("compactLayout").isJsonPrimitive()) {
                compactLayout = obj.get("compactLayout").getAsBoolean();
            }
        } catch (Exception ignored) {
            // Keep safe defaults if config file was corrupted
        }
    }

    public static void save() {
        loaded = true;
        JsonObject obj = new JsonObject();
        obj.addProperty("wallpaperId", wallpaperId);
        if (customPhotoId != null) {
            obj.addProperty("customPhotoId", customPhotoId);
        }
        obj.addProperty("accentColor", accentColor);
        obj.addProperty("showPinnedHud", showPinnedHud);
        obj.addProperty("tooltipKeyHint", tooltipKeyHint);
        obj.addProperty("uiSounds", uiSounds);
        obj.addProperty("compactLayout", compactLayout);
        try {
            Path path = configPath();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    public static @NotNull WallpaperPreset activeWallpaper() {
        ensureLoaded();
        for (WallpaperPreset preset : WALLPAPERS) {
            if (preset.id().equals(wallpaperId)) {
                return preset;
            }
        }
        return WALLPAPERS.getFirst();
    }

    public static @NotNull String wallpaperId() {
        ensureLoaded();
        return wallpaperId;
    }

    public static void setWallpaperId(@NotNull String id) {
        ensureLoaded();
        wallpaperId = id;
        customPhotoId = null;
        save();
    }

    public static @Nullable String customPhotoId() {
        ensureLoaded();
        return customPhotoId;
    }

    public static void setCustomPhotoId(@Nullable String photoId) {
        ensureLoaded();
        customPhotoId = photoId;
        if (photoId != null) {
            wallpaperId = "custom";
        } else if ("custom".equals(wallpaperId)) {
            wallpaperId = "moon";
        }
        save();
    }

    public static int accentColor() {
        ensureLoaded();
        return accentColor;
    }

    public static void setAccentColor(int argb) {
        ensureLoaded();
        accentColor = argb | 0xFF000000;
        save();
    }

    public static boolean showPinnedHud() {
        ensureLoaded();
        return showPinnedHud;
    }

    public static void setShowPinnedHud(boolean v) {
        ensureLoaded();
        showPinnedHud = v;
        save();
    }

    public static boolean tooltipKeyHint() {
        ensureLoaded();
        return tooltipKeyHint;
    }

    public static void setTooltipKeyHint(boolean v) {
        ensureLoaded();
        tooltipKeyHint = v;
        save();
    }

    public static boolean uiSounds() {
        ensureLoaded();
        return uiSounds;
    }

    public static void setUiSounds(boolean v) {
        ensureLoaded();
        uiSounds = v;
        save();
    }

    public static boolean compactLayout() {
        ensureLoaded();
        return compactLayout;
    }

    public static void setCompactLayout(boolean v) {
        ensureLoaded();
        compactLayout = v;
        save();
    }
}
