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

import com.mojang.blaze3d.platform.NativeImage;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Live fullscreen AstroCam optical viewfinder launched from the Aerospace Tablet. Hides the
 * tablet chassis so the player can frame real 3D Minecraft space vistas, pick an optical filter,
 * toggle 3x3 framing grid / NASA telemetry stamp / 3rd-person Selfie mode, and snap real PNG
 * photos directly into {@link TabletPhotoAlbumManager}.
 */
@Environment(EnvType.CLIENT)
public final class TabletCameraOverlayScreen extends Screen {
    private TabletPhotoAlbumManager.OpticalFilter filter;
    private boolean showGrid;
    private boolean showStamp;
    private boolean selfieMode;
    private @Nullable CameraType previousCameraType;
    private boolean previousHideGui;
    private boolean capturePending = false;
    private int flashTicks = 0;
    private @Nullable String lastCapturedId = null;

    public TabletCameraOverlayScreen(
            @NotNull TabletPhotoAlbumManager.OpticalFilter initialFilter,
            boolean showGrid,
            boolean showStamp,
            boolean selfieMode
    ) {
        super(Component.translatable("manual.galacticraft.camera.title"));
        this.filter = initialFilter;
        this.showGrid = showGrid;
        this.showStamp = showStamp;
        this.selfieMode = selfieMode;
    }

    @Override
    protected void init() {
        super.init();
        AerospaceTabletAnimator.reset();
        Minecraft mc = this.minecraft;
        if (mc != null && this.previousCameraType == null) {
            this.previousCameraType = mc.options.getCameraType();
            this.previousHideGui = mc.options.hideGui;
            mc.options.hideGui = true;
            if (this.selfieMode) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Intentionally clear so the live 3D Minecraft world fills the viewfinder!
    }

    @Override
    public void tick() {
        super.tick();
        if (this.flashTicks > 0) {
            this.flashTicks--;
        }
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = this.minecraft;
        if (mc == null) {
            return;
        }

        // Capture frame cleanly with ZERO HUD overlay on the exact frame requested!
        if (this.capturePending) {
            this.capturePending = false;
            NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            String planetName = resolvePlanetName(mc);
            String coords = resolveCoords(mc);
            String grav = resolveGravity(mc);
            String temp = resolveTemp(mc);
            String sol = resolveSol(mc);
            TabletPhotoAlbumManager.PhotoRecord rec = TabletPhotoAlbumManager.saveCapture(
                    shot, this.filter, planetName, coords, grav, temp, sol, this.showStamp
            );
            if (rec != null) {
                this.lastCapturedId = rec.id();
                this.flashTicks = 6;
                if (TabletPreferences.uiSounds()) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.35F));
                }
            }
            return;
        }

        int w = this.width;
        int h = this.height;
        int accent = TabletPreferences.accentColor();

        // Subtle optical filter preview tint in viewfinder
        int tint = switch (this.filter) {
            case APOLLO -> 0x20D99B4E;
            case THERMAL -> 0x26A83279;
            case SPECTRAL -> 0x2422B8CF;
            case BW -> 0x2864748B;
            default -> 0;
        };
        if (tint != 0) {
            g.fill(0, 0, w, h, tint);
        }

        // Rule-of-thirds 3x3 grid
        if (this.showGrid) {
            int gx1 = w / 3;
            int gx2 = (w * 2) / 3;
            int gy1 = h / 3;
            int gy2 = (h * 2) / 3;
            g.fill(gx1, 14, gx1 + 1, h - 42, 0x38FFFFFF);
            g.fill(gx2, 14, gx2 + 1, h - 42, 0x38FFFFFF);
            g.fill(14, gy1, w - 14, gy1 + 1, 0x38FFFFFF);
            g.fill(14, gy2, w - 14, gy2 + 1, 0x38FFFFFF);
        }

        // Crisp corner framing reticle brackets
        drawCornerReticle(g, 14, 14, w - 28, h - 56, accent);

        // Top-left live REC status pill
        ManualTabletTheme.drawBevelPane(g, 20, 20, 142, 16, 0xCC060C18, accent);
        g.fill(26, 25, 31, 30, 0xFFEF4444);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal("ASTROCAM • " + this.filter.label().toUpperCase(Locale.ROOT)), 36, 25, 0xFFF8FAFC, 0.78F, 0, 122);

        // NASA Telemetry Stamp preview bottom-left
        if (this.showStamp) {
            int sy = h - 72;
            g.fill(20, sy, 186, sy + 24, 0xB8050A14);
            g.fill(20, sy, 22, sy + 24, accent);
            String line1 = resolvePlanetName(mc).toUpperCase(Locale.ROOT) + " • " + resolveGravity(mc) + " • " + resolveTemp(mc);
            String line2 = resolveCoords(mc) + " • " + resolveSol(mc);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(line1), 26, sy + 4, accent, 0.74F, 0, 156);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(line2), 26, sy + 14, 0xFFCBD5E1, 0.70F, 0, 156);
        }

        // Bottom Camera Control Bar
        int barW = Math.min(w - 24, 412);
        int barX = (w - barW) / 2;
        int barY = h - 36;
        ManualTabletTheme.drawBevelPane(g, barX, barY, barW, 28, 0xDE0A1220, 0xFF3E5572);

        int bx = barX + 6;
        int by = barY + 5;
        drawCamControl(g, bx, by, 72, 18, "Filtro: " + this.filter.label(), mouseX, mouseY, false, accent);
        bx += 76;
        drawCamControl(g, bx, by, 44, 18, this.showGrid ? "3×3 ON" : "3×3", mouseX, mouseY, this.showGrid, accent);
        bx += 48;
        drawCamControl(g, bx, by, 54, 18, this.showStamp ? "XYZ ON" : "XYZ", mouseX, mouseY, this.showStamp, accent);
        bx += 58;
        drawCamControl(g, bx, by, 52, 18, this.selfieMode ? "F5 ON" : "Selfie", mouseX, mouseY, this.selfieMode, accent);
        bx += 56;
        drawCamControl(g, bx, by, 80, 18, "TIRAR FOTO", mouseX, mouseY, true, accent);
        bx += 84;
        drawCamControl(g, bx, by, Math.max(48, barX + barW - bx - 6), 18, "Voltar", mouseX, mouseY, false, accent);

        // Shutter white flash animation
        if (this.flashTicks > 0) {
            int alpha = Math.min(220, this.flashTicks * 38);
            g.fill(0, 0, w, h, (alpha << 24) | 0x00FFFFFF);
        }
    }

    private void drawCornerReticle(GuiGraphics g, int x, int y, int w, int h, int col) {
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

    private void drawCamControl(GuiGraphics g, int x, int y, int w, int h, String label, int mx, int my, boolean primary, int accent) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        ManualTabletTheme.drawActionButton(g, x, y, w, h, hov, primary, accent);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), x + w / 2, y + 6, primary ? 0xFFFFFFFF : 0xFFE2E8F0, 0.72F, 1, w - 6);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int barW = Math.min(this.width - 24, 412);
        int barX = (this.width - barW) / 2;
        int by = this.height - 31;
        int bx = barX + 6;
        if (hit(mouseX, mouseY, bx, by, 72, 18)) {
            TabletPhotoAlbumManager.OpticalFilter[] all = TabletPhotoAlbumManager.OpticalFilter.values();
            this.filter = all[(this.filter.ordinal() + 1) % all.length];
            playClick();
            return true;
        }
        bx += 76;
        if (hit(mouseX, mouseY, bx, by, 44, 18)) {
            this.showGrid = !this.showGrid;
            playClick();
            return true;
        }
        bx += 48;
        if (hit(mouseX, mouseY, bx, by, 54, 18)) {
            this.showStamp = !this.showStamp;
            playClick();
            return true;
        }
        bx += 58;
        if (hit(mouseX, mouseY, bx, by, 52, 18)) {
            this.selfieMode = !this.selfieMode;
            if (this.minecraft != null) {
                this.minecraft.options.setCameraType(this.selfieMode ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
            }
            playClick();
            return true;
        }
        bx += 56;
        if (hit(mouseX, mouseY, bx, by, 80, 18)) {
            this.capturePending = true;
            return true;
        }
        bx += 84;
        if (hit(mouseX, mouseY, bx, by, Math.max(48, barX + barW - bx - 6), 18)) {
            returnToTablet();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ENTER) {
            this.capturePending = true;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            returnToTablet();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void returnToTablet() {
        restoreCameraOptions();
        Minecraft mc = this.minecraft;
        if (mc != null) {
            mc.setScreen(AerospaceManualScreen.openCameraResult(this.lastCapturedId));
        }
    }

    @Override
    public void removed() {
        restoreCameraOptions();
        super.removed();
    }

    private void restoreCameraOptions() {
        Minecraft mc = this.minecraft;
        if (mc != null && this.previousCameraType != null) {
            mc.options.setCameraType(this.previousCameraType);
            mc.options.hideGui = this.previousHideGui;
            this.previousCameraType = null;
        }
    }

    private void playClick() {
        if (this.minecraft != null && TabletPreferences.uiSounds()) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String resolvePlanetName(Minecraft mc) {
        if (mc.level == null) {
            return "Space";
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(mc.level);
        return Component.translatableWithFallback("planet.galacticraft." + env.id().getPath(), env.displayName()).getString();
    }

    private static String resolveCoords(Minecraft mc) {
        if (mc.player == null) {
            return "X:0 Y:64 Z:0";
        }
        BlockPos p = mc.player.blockPosition();
        return "X:" + p.getX() + " Y:" + p.getY() + " Z:" + p.getZ();
    }

    private static String resolveGravity(Minecraft mc) {
        if (mc.level == null) {
            return "1.00g";
        }
        return String.format(Locale.ROOT, "%.2fg", PlanetaryEnvironment.fromLevel(mc.level).gravityG());
    }

    private static String resolveTemp(Minecraft mc) {
        if (mc.level == null) {
            return "15 C";
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(mc.level);
        return Math.round(env.dayTempKelvin() - PlanetaryEnvironment.KELVIN_OFFSET) + " C";
    }

    private static String resolveSol(Minecraft mc) {
        if (mc.level == null) {
            return "Sol 1";
        }
        long day = (mc.level.getDayTime() / 24000L) + 1L;
        return "Sol " + day;
    }
}
