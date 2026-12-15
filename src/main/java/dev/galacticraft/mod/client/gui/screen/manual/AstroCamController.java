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

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Live free-movement AstroCam viewfinder controller launched from the Aerospace Tablet.
 *
 * <p>Keeps {@code mc.screen == null} so the player can walk, sprint, jump, fly, crouch, and look
 * around smoothly with the mouse while framing shots, zooming optically with the mouse wheel, and
 * capturing clean 3D world PNGs (before any HUD renders) directly into {@link TabletPhotoAlbumManager}.
 */
@Environment(EnvType.CLIENT)
public final class AstroCamController {
    private static final float MIN_ZOOM = 1.0F;
    private static final float MAX_ZOOM = 4.0F;

    private static boolean active = false;
    private static TabletPhotoAlbumManager.OpticalFilter filter = TabletPhotoAlbumManager.OpticalFilter.NORMAL;
    private static boolean showGrid = true;
    private static boolean showStamp = true;
    private static boolean selfieMode = false;
    private static float zoom = 1.0F;
    private static float targetZoom = 1.0F;

    private static @Nullable CameraType savedCameraType = null;
    private static boolean capturePending = false;
    private static int enterGraceTicks = 0;
    private static int captureCooldownTicks = 0;
    private static int flashTicks = 0;
    private static int savedBannerTicks = 0;
    private static int sessionPhotoCount = 0;
    private static @Nullable String lastCapturedId = null;

    // Edge-detection latches for quick keyboard toggles while moving freely
    private static boolean prevF = false;
    private static boolean prevG = false;
    private static boolean prevT = false;
    private static boolean prevV = false;
    private static boolean prevC = false;
    private static boolean prevEnter = false;

    private AstroCamController() {
    }

    public static void registerEvents() {
        ClientTickEvents.END_CLIENT_TICK.register(AstroCamController::onClientTick);
        WorldRenderEvents.END.register(AstroCamController::onWorldRenderEnd);
        HudRenderCallback.EVENT.register(AstroCamController::onHudRender);
    }

    public static boolean isActive() {
        return active;
    }

    public static @NotNull TabletPhotoAlbumManager.OpticalFilter currentFilter() {
        return filter;
    }

    public static boolean isGridEnabled() {
        return showGrid;
    }

    public static boolean isStampEnabled() {
        return showStamp;
    }

    public static boolean isSelfieEnabled() {
        return selfieMode;
    }

    /**
     * Enters live free-movement AstroCam mode with the chosen optical settings.
     */
    public static void enter(
            @NotNull TabletPhotoAlbumManager.OpticalFilter initialFilter,
            boolean grid,
            boolean stamp,
            boolean selfie
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        AerospaceTabletAnimator.reset();
        if (!active) {
            savedCameraType = mc.options.getCameraType();
        }
        active = true;
        filter = initialFilter;
        showGrid = grid;
        showStamp = stamp;
        selfieMode = selfie;
        zoom = 1.0F;
        targetZoom = 1.0F;
        capturePending = false;
        enterGraceTicks = 5;
        captureCooldownTicks = 0;
        flashTicks = 0;
        savedBannerTicks = 0;
        sessionPhotoCount = 0;
        lastCapturedId = null;

        mc.options.setCameraType(selfie ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
        mc.setScreen(null);

        long window = mc.getWindow().getWindow();
        prevF = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F);
        prevG = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_G);
        prevT = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_T);
        prevV = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_V);
        prevC = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_C);
        prevEnter = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_ENTER);
    }

    /**
     * Exits live AstroCam mode, restores camera perspective, and optionally returns to the tablet.
     */
    public static void exit(boolean returnToTablet) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        active = false;
        capturePending = false;
        zoom = 1.0F;
        targetZoom = 1.0F;
        flashTicks = 0;
        savedBannerTicks = 0;

        if (savedCameraType != null) {
            mc.options.setCameraType(savedCameraType);
            savedCameraType = null;
        }

        if (returnToTablet && mc.player != null && mc.level != null) {
            mc.setScreen(AerospaceManualScreen.openCameraResult(lastCapturedId));
        }
    }

    /**
     * Smooth FOV multiplier applied in {@code GameRendererMixin} for optical lens zoom (1.0x..4.0x).
     */
    public static double fovMultiplier() {
        if (!active || zoom <= 1.001F) {
            return 1.0;
        }
        return 1.0 / zoom;
    }

    /**
     * Gentle mouse-turn sensitivity damping proportional to optical zoom so zoomed framing stays steady.
     */
    public static double turnDamping() {
        if (!active || zoom <= 1.01F) {
            return 1.0;
        }
        return Math.sqrt(zoom);
    }

    public static void onScroll(double vertical) {
        if (!active) {
            return;
        }
        if (vertical > 0.0) {
            targetZoom = Mth.clamp(targetZoom * 1.18F, MIN_ZOOM, MAX_ZOOM);
        } else if (vertical < 0.0) {
            targetZoom = Mth.clamp(targetZoom / 1.18F, MIN_ZOOM, MAX_ZOOM);
            if (targetZoom < 1.04F) {
                targetZoom = MIN_ZOOM;
            }
        }
    }

    /**
     * Intercepts LMB/RMB/MMB while in free-movement camera mode so shooting never mines or places blocks.
     *
     * @return {@code true} if the click was consumed by AstroCam
     */
    public static boolean onMousePress(int button, int action) {
        if (!active) {
            return false;
        }
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT
                && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT
                && button != GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            return false;
        }
        if (action == GLFW.GLFW_PRESS && enterGraceTicks <= 0) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                triggerShutter();
            } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                cycleFilter();
            } else {
                targetZoom = MIN_ZOOM;
                playClick(1.0F);
            }
        }
        return true;
    }

    public static void triggerShutter() {
        if (!active || captureCooldownTicks > 0 || capturePending) {
            return;
        }
        capturePending = true;
        captureCooldownTicks = 6;
    }

    public static void cycleFilter() {
        TabletPhotoAlbumManager.OpticalFilter[] all = TabletPhotoAlbumManager.OpticalFilter.values();
        filter = all[(filter.ordinal() + 1) % all.length];
        playClick(1.12F);
    }

    private static void onClientTick(Minecraft mc) {
        if (!active) {
            return;
        }
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) {
            exit(false);
            return;
        }

        zoom = Mth.lerp(0.28F, zoom, targetZoom);
        if (enterGraceTicks > 0) {
            enterGraceTicks--;
        }
        if (captureCooldownTicks > 0) {
            captureCooldownTicks--;
        }
        if (flashTicks > 0) {
            flashTicks--;
        }
        if (savedBannerTicks > 0) {
            savedBannerTicks--;
        }

        if (mc.screen != null) {
            return;
        }

        long window = mc.getWindow().getWindow();
        boolean curF = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F);
        boolean curG = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_G);
        boolean curT = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_T);
        boolean curV = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_V);
        boolean curC = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_C);
        boolean curEnter = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_ENTER)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_KP_ENTER);

        if (enterGraceTicks <= 0) {
            if (curF && !prevF) {
                cycleFilter();
            }
            if (curG && !prevG) {
                showGrid = !showGrid;
                playClick(1.05F);
            }
            if (curT && !prevT) {
                showStamp = !showStamp;
                playClick(1.05F);
            }
            if (curV && !prevV) {
                selfieMode = !selfieMode;
                mc.options.setCameraType(selfieMode ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
                playClick(1.05F);
            }
            if ((curC && !prevC) || (curEnter && !prevEnter)) {
                triggerShutter();
            }
        }

        prevF = curF;
        prevG = curG;
        prevT = curT;
        prevV = curV;
        prevC = curC;
        prevEnter = curEnter;
    }

    /**
     * Captures the framebuffer right after 3D world rendering completes and BEFORE any HUD/hotbar/reticle
     * is drawn, guaranteeing every saved AstroCam photograph is 100% clean!
     */
    private static void onWorldRenderEnd(WorldRenderContext context) {
        if (!active || !capturePending) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        capturePending = false;
        if (mc.player == null || mc.level == null) {
            return;
        }

        NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        TabletPhotoAlbumManager.PhotoRecord rec = TabletPhotoAlbumManager.saveCapture(
                shot,
                filter,
                resolvePlanetName(mc),
                resolveCoords(mc),
                resolveGravity(mc),
                resolveTemp(mc),
                resolveSol(mc),
                showStamp
        );
        if (rec != null) {
            lastCapturedId = rec.id();
            sessionPhotoCount++;
            flashTicks = 6;
            savedBannerTicks = 45;
            playClick(1.38F);
        }
    }

    private static void onHudRender(@NotNull GuiGraphics g, @NotNull DeltaTracker delta) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return;
        }

        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int accent = TabletPreferences.accentColor();

        // 1. Subtle optical filter preview tint in viewfinder
        int tint = switch (filter) {
            case APOLLO -> 0x20D99B4E;
            case THERMAL -> 0x26A83279;
            case SPECTRAL -> 0x2422B8CF;
            case BW -> 0x2864748B;
            default -> 0;
        };
        if (tint != 0) {
            g.fill(0, 0, w, h, tint);
        }

        // 2. Rule-of-thirds 3x3 grid
        if (showGrid) {
            int gx1 = w / 3;
            int gx2 = (w * 2) / 3;
            int gy1 = h / 3;
            int gy2 = (h * 2) / 3;
            g.fill(gx1, 14, gx1 + 1, h - 42, 0x38FFFFFF);
            g.fill(gx2, 14, gx2 + 1, h - 42, 0x38FFFFFF);
            g.fill(14, gy1, w - 14, gy1 + 1, 0x38FFFFFF);
            g.fill(14, gy2, w - 14, gy2 + 1, 0x38FFFFFF);
        }

        // 3. Corner optical framing reticle brackets
        drawCornerReticle(g, 12, 12, w - 24, h - 48, accent);

        // 4. Top-left live REC + Filter + Zoom pill
        String topTxt = String.format(
                Locale.ROOT,
                "ASTROCAM • %s • %.1fx%s",
                filter.label().toUpperCase(Locale.ROOT),
                zoom,
                sessionPhotoCount > 0 ? (" • " + sessionPhotoCount + "x") : ""
        );
        int pillW = Math.max(132, Math.round(font.width(topTxt) * 0.78F) + 22);
        ManualTabletTheme.drawBevelPane(g, 18, 18, pillW, 16, 0xCC060C18, accent);
        g.fill(24, 23, 29, 28, 0xFFEF4444);
        GCGuiTheme.drawScaledText(g, font, Component.literal(topTxt), 34, 23, 0xFFF8FAFC, 0.78F, 0, pillW - 18);

        // 5. Top-right active state badges (3x3, XYZ, Selfie)
        String badges = (showGrid ? "[3x3] " : "") + (showStamp ? "[XYZ] " : "") + (selfieMode ? "[SELFIE]" : "[1P]");
        int bW = Math.round(font.width(badges) * 0.74F) + 12;
        ManualTabletTheme.drawBevelPane(g, w - bW - 18, 18, bW, 16, 0xBB060C18, 0x667DA5D2);
        GCGuiTheme.drawScaledText(g, font, Component.literal(badges), w - bW / 2 - 18, 23, accent, 0.74F, 1, bW - 6);

        // 6. NASA Telemetry Stamp preview bottom-left (above hotbar/env zone)
        if (showStamp) {
            int sy = h - 78;
            g.fill(18, sy, 188, sy + 24, 0xB8050A14);
            g.fill(18, sy, 20, sy + 24, accent);
            String line1 = resolvePlanetName(mc).toUpperCase(Locale.ROOT) + " • " + resolveGravity(mc) + " • " + resolveTemp(mc);
            String line2 = resolveCoords(mc) + " • " + resolveSol(mc);
            GCGuiTheme.drawScaledText(g, font, Component.literal(line1), 24, sy + 4, accent, 0.74F, 0, 160);
            GCGuiTheme.drawScaledText(g, font, Component.literal(line2), 24, sy + 14, 0xFFCBD5E1, 0.70F, 0, 160);
        }

        // 7. Compact control bar centered cleanly above the hotbar
        String hintLine = "WASD Mover • Mouse Olhar • Scroll Zoom • [LMB/C] Foto • [RMB/F] Filtro • [G] 3x3 • [T] XYZ • [V] Selfie • [ESC] Tablet";
        int barW = Math.min(w - 24, Math.round(font.width(hintLine) * 0.68F) + 16);
        int barX = (w - barW) / 2;
        int barY = h - 46;
        ManualTabletTheme.drawBevelPane(g, barX, barY, barW, 15, 0xD408101C, 0x777DA5D2);
        GCGuiTheme.drawScaledText(g, font, Component.literal(hintLine), w / 2, barY + 4, 0xFFE2E8F0, 0.68F, 1, barW - 8);

        // 8. Photo-saved toast banner
        if (savedBannerTicks > 0) {
            int bw = 148;
            int bx = (w - bw) / 2;
            ManualTabletTheme.drawBevelPane(g, bx, 18, bw, 16, 0xE60B261C, GCGuiTheme.EMERALD);
            GCGuiTheme.drawScaledText(g, font, Component.literal("✔ Foto salva no Álbum!"), w / 2, 23, GCGuiTheme.EMERALD, 0.76F, 1, bw - 8);
        }

        // 9. Shutter flash overlay
        if (flashTicks > 0) {
            int alpha = Math.min(220, flashTicks * 38);
            g.fill(0, 0, w, h, (alpha << 24) | 0x00FFFFFF);
        }
    }

    private static void drawCornerReticle(GuiGraphics g, int x, int y, int w, int h, int col) {
        int len = 14;
        g.fill(x, y, x + len, y + 2, col);
        g.fill(x, y, x + 2, y + len, col);
        g.fill(x + w - len, y, x + w, y + 2, col);
        g.fill(x + w - 2, y, x + w, y + len, col);
        g.fill(x, y + h - 2, x + len, y + h, col);
        g.fill(x, y + h - len, x + 2, y + h, col);
        g.fill(x + w - len, y + h - 2, x + w, y + h, col);
        g.fill(x + w - 2, y + h - len, x + w, y + h, col);
    }

    private static void playClick(float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (TabletPreferences.uiSounds()) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
        }
    }

    private static String resolvePlanetName(Minecraft mc) {
        if (mc.level == null) {
            return "Earth";
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(mc.level);
        String path = env.id().getPath();
        return Component.translatableWithFallback("planet.galacticraft." + path,
                Component.translatableWithFallback("moon.galacticraft." + path, env.displayName()).getString()).getString();
    }

    private static String resolveGravity(Minecraft mc) {
        if (mc.level == null) {
            return "1.00g";
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(mc.level);
        return String.format(Locale.ROOT, "%.2fg", env.gravityG());
    }

    private static String resolveTemp(Minecraft mc) {
        if (mc.level == null) {
            return "15°C";
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(mc.level);
        return Math.round(env.dayTempKelvin() - PlanetaryEnvironment.KELVIN_OFFSET) + "°C";
    }

    private static String resolveCoords(Minecraft mc) {
        if (mc.player == null) {
            return "X 0 Y 64 Z 0";
        }
        BlockPos p = mc.player.blockPosition();
        return "X " + p.getX() + " Y " + p.getY() + " Z " + p.getZ();
    }

    private static String resolveSol(Minecraft mc) {
        long day = mc.level != null ? (mc.level.getDayTime() / 24000L) + 1L : 1L;
        return "Sol " + day;
    }
}
