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

import com.mojang.blaze3d.systems.RenderSystem;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Minecraft Aerospace Datapad visual primitives for Aerospace Pad OS: brushed-titanium beveled
 * hardware chassis with corner rivets, wallpaper &amp; custom photo renderer, crisp beveled
 * widgets/buttons/toggles, progress bars, circular progress rings, and Hotbar-inspired dock.
 */
@Environment(EnvType.CLIENT)
public final class ManualTabletTheme {
    public static final ResourceLocation ICON_HOME = Constant.id("textures/gui/tablet/app_home.png");
    public static final ResourceLocation ICON_ROUTE = Constant.id("textures/gui/tablet/app_route.png");
    public static final ResourceLocation ICON_ATLAS = Constant.id("textures/gui/tablet/app_atlas.png");
    public static final ResourceLocation ICON_MULTIBLOCKS = Constant.id("textures/gui/tablet/app_multiblocks.png");
    public static final ResourceLocation ICON_MACHINES = Constant.id("textures/gui/tablet/app_machines.png");
    public static final ResourceLocation ICON_CAMERA = Constant.id("textures/gui/tablet/app_camera.png");
    public static final ResourceLocation ICON_LAB = Constant.id("textures/gui/tablet/app_lab.png");
    public static final ResourceLocation ICON_SEARCH = Constant.id("textures/gui/tablet/app_search.png");
    public static final ResourceLocation ICON_SETTINGS = Constant.id("textures/gui/tablet/app_settings.png");
    public static final ResourceLocation ICON_FLIGHT_OPS = Constant.id("textures/gui/tablet/app_flight_ops.png");
    public static final ResourceLocation MINI_SHIP = Constant.id("textures/gui/tablet/mini_ship.png");

    private ManualTabletTheme() {
    }

    /**
     * Draws the physical brushed-titanium Minecraft Aerospace Datapad chassis with 2px pixel
     * bevels, 4 corner rivets, top camera/status LED, side accent strips, and recessed display bezel.
     */
    public static void drawDatapadChassis(@NotNull GuiGraphics g, int x, int y, int w, int h, int accentColor, float animSeconds) {
        // Outer drop shadow
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x88000000);
        // Hardware buttons (power top-right, volume left)
        g.fill(x + w - 42, y - 2, x + w - 18, y, 0xFF3A4659);
        g.fill(x - 2, y + 36, x, y + 52, 0xFF3A4659);
        g.fill(x - 2, y + 56, x, y + 72, 0xFF3A4659);

        // Main dark titanium shell
        g.fillGradient(x, y, x + w, y + h, 0xFF2D3748, 0xFF141923);
        GCGuiTheme.drawOutline(g, x, y, w, h, 0xFF090D14);
        // 2px top-left bright bevel, bottom-right shadow bevel
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x44BAD2F0);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, 0x33BAD2F0);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0xAA05080E);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, 0x9905080E);

        // 4 corner titanium rivets
        drawRivet(g, x + 4, y + 4);
        drawRivet(g, x + w - 6, y + 4);
        drawRivet(g, x + 4, y + h - 6);
        drawRivet(g, x + w - 6, y + h - 6);

        // Left & right glowing accent strips
        int stripH = Math.min(48, h / 4);
        int stripY = y + (h - stripH) / 2;
        int stripCol = (0xCC << 24) | (accentColor & 0x00FFFFFF);
        g.fill(x + 3, stripY, x + 5, stripY + stripH, stripCol);
        g.fill(x + w - 5, stripY, x + w - 3, stripY + stripH, stripCol);

        // Top bezel front lens + green power LED
        int midX = x + w / 2;
        g.fill(midX - 6, y + 3, midX - 2, y + 7, 0xFF0B1424);
        g.fill(midX - 5, y + 4, midX - 3, y + 6, 0xFF38BDF8);
        int pulse = (int) (185 + 70 * Mth.sin(animSeconds * 2.2F));
        g.fill(midX + 3, y + 4, midX + 6, y + 7, (pulse << 24) | 0x34D399);
    }

    private static void drawRivet(@NotNull GuiGraphics g, int rx, int ry) {
        g.fill(rx, ry, rx + 2, ry + 2, 0xFF0B1018);
        g.fill(rx, ry, rx + 1, ry + 1, 0xFF64748B);
    }

    /**
     * Renders the recessed OLED display with the active real-image wallpaper (or custom player
     * photo texture), soft contrast scrim, and subtle twinkling starfield.
     */
    public static void drawWallpaperBackdrop(
            @NotNull GuiGraphics g,
            int dx,
            int dy,
            int dw,
            int dh,
            @Nullable ResourceLocation customPhotoTex,
            int accentColor,
            float animSeconds
    ) {
        g.fill(dx - 1, dy - 1, dx + dw + 1, dy + dh + 1, 0xFF060A12);
        TabletPreferences.WallpaperPreset preset = TabletPreferences.activeWallpaper();
        g.fillGradient(dx, dy, dx + dw, dy + dh, preset.fallbackTopArgb(), preset.fallbackBottomArgb());

        ResourceLocation tex = customPhotoTex != null ? customPhotoTex : preset.texture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.blit(tex, dx, dy, dw, dh, 0.0F, 0.0F, 640, 360, 640, 360);
        RenderSystem.disableBlend();

        // Calm contrast scrim so widgets & icons pop clearly
        g.fillGradient(dx, dy, dx + dw, dy + dh, 0x38040810, 0x7A040810);
        // Subtle animated stars
        GCGuiTheme.drawStarfield(g, dx + 2, dy + 14, dw - 4, Math.max(8, dh - 36), 41, 36, animSeconds);
        // Crisp 1px inner OLED accent rim
        GCGuiTheme.drawOutline(g, dx, dy, dw, dh, (0x44 << 24) | (accentColor & 0x00FFFFFF));
    }

    /**
     * Draws a crisp Minecraft beveled aerospace pane / widget card.
     */
    public static void drawBevelPane(@NotNull GuiGraphics g, int x, int y, int w, int h, int bgArgb, int borderArgb) {
        g.fill(x, y, x + w, y + h, bgArgb);
        GCGuiTheme.drawOutline(g, x, y, w, h, borderArgb);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x26FFFFFF);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, 0x1AFFFFFF);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x55000000);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, 0x44000000);
    }

    /**
     * Draws an interactive beveled aerospace button.
     */
    public static void drawActionButton(@NotNull GuiGraphics g, int x, int y, int w, int h, boolean hovered, boolean primary, int accentColor) {
        int bgTop;
        int bgBot;
        int border;
        if (primary) {
            bgTop = hovered ? withAlpha(accentColor, 0x72) : withAlpha(accentColor, 0x4C);
            bgBot = hovered ? withAlpha(accentColor, 0x4E) : withAlpha(accentColor, 0x2E);
            border = accentColor;
        } else {
            bgTop = hovered ? 0xE82A3E5C : 0xDE1D2C42;
            bgBot = hovered ? 0xE81A2940 : 0xDE121C2B;
            border = hovered ? 0xFF8AB4DC : 0xFF3E5572;
        }
        g.fillGradient(x, y, x + w, y + h, bgTop, bgBot);
        GCGuiTheme.drawOutline(g, x, y, w, h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x2EFFFFFF);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x55000000);
    }

    /**
     * Draws a crisp beveled 64x64 app icon tile with optional hover lift and notification badge.
     */
    public static void drawAppIconTile(@NotNull GuiGraphics g, @NotNull ResourceLocation iconTex, int x, int y, int size, boolean active, boolean hovered, int accentColor) {
        g.fill(x + 2, y + 2, x + size + 2, y + size + 2, 0x77000000);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.blit(iconTex, x, y, size, size, 0.0F, 0.0F, 64, 64, 64, 64);
        RenderSystem.disableBlend();

        int border = active ? accentColor : (hovered ? 0xFFE2F1FF : 0xAA94B8DC);
        GCGuiTheme.drawOutline(g, x - 1, y - 1, size + 2, size + 2, 0xFF090E17);
        GCGuiTheme.drawOutline(g, x, y, size, size, border);
        if (active) {
            g.fill(x + size / 2 - 4, y + size + 2, x + size / 2 + 4, y + size + 4, accentColor);
        }
    }

    /**
     * Draws a crisp Minecraft rectangular toggle switch.
     */
    public static void drawToggleSwitch(@NotNull GuiGraphics g, int x, int y, boolean on) {
        int w = 24;
        int h = 11;
        g.fill(x, y, x + w, y + h, on ? 0xFF14533C : 0xFF141D2E);
        GCGuiTheme.drawOutline(g, x, y, w, h, on ? GCGuiTheme.EMERALD : 0xFF475C78);
        int knobX = on ? x + w - 10 : x + 2;
        g.fill(knobX, y + 2, knobX + 8, y + h - 2, on ? 0xFFE2FFF4 : 0xFFCBD5E1);
        g.fill(knobX, y + h - 3, knobX + 8, y + h - 2, 0x66000000);
    }

    /**
     * Draws a recessed progress bar.
     */
    public static void drawProgressBar(@NotNull GuiGraphics g, int x, int y, int w, int h, float frac, int fillArgb) {
        g.fill(x, y, x + w, y + h, 0xDD060C16);
        GCGuiTheme.drawOutline(g, x, y, w, h, 0xFF2B425E);
        int innerW = Math.max(0, w - 2);
        int fillW = Math.round(innerW * Mth.clamp(frac, 0.0F, 1.0F));
        if (fillW > 0) {
            g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, fillArgb);
        }
    }

    /**
     * Draws a compact circular progress ring using thin arc segments.
     */
    public static void drawProgressRing(@NotNull GuiGraphics g, int cx, int cy, float radius, float frac, int fillArgb) {
        GCGuiTheme.drawEllipseOutline(g, cx, cy, radius, radius, 0.0F, 24, 0x33FFFFFF);
        if (frac > 0.01F) {
            float endAngle = -Mth.HALF_PI + Mth.TWO_PI * Mth.clamp(frac, 0.0F, 1.0F);
            GCGuiTheme.drawEllipseArc(g, cx, cy, radius, radius, 0.0F, -Mth.HALF_PI, endAngle, 20, false, fillArgb);
        }
    }

    /**
     * Draws a crisp vertical scrollbar with draggable thumb feedback.
     */
    public static void drawScrollbar(@NotNull GuiGraphics g, int x, int y, int h, float scrollFrac, float visibleFrac, boolean dragging, int accentColor) {
        g.fill(x, y, x + 4, y + h, 0xBB09111E);
        GCGuiTheme.drawOutline(g, x, y, 4, h, 0xFF253850);
        int innerH = Math.max(4, h - 2);
        int thumbH = Mth.clamp(Math.round(innerH * Mth.clamp(visibleFrac, 0.12F, 1.0F)), 10, innerH);
        int thumbY = y + 1 + Math.round((innerH - thumbH) * Mth.clamp(scrollFrac, 0.0F, 1.0F));
        g.fill(x + 1, thumbY, x + 3, thumbY + thumbH, dragging ? 0xFFFFFFFF : accentColor);
    }

    public static int withAlpha(int rgb, int alpha) {
        return ((alpha & 0xFF) << 24) | (rgb & 0x00FFFFFF);
    }
}
