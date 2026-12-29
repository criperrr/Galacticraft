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

package dev.galacticraft.mod.client.gui.theme;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Shared "Hibrido NASA/SpaceX" visual tokens and zero-allocation {@link GuiGraphics} primitives
 * for brushed machined titanium chassis, recessed Dark-OLED panels, chamfered role-colored slots,
 * animated flow conduits, energy capacitors, and glass tanks.
 */
@Environment(EnvType.CLIENT)
public final class GCGuiTheme {
    // Brushed machined titanium chassis tokens
    public static final int CHASSIS_OUTLINE = 0xFF0B0F15;
    public static final int CHASSIS_BEVEL_LIGHT = 0xFF445166;
    public static final int CHASSIS_BEVEL_DARK = 0xFF151A23;
    public static final int CHASSIS_TOP = 0xFF2C3442;
    public static final int CHASSIS_MID = 0xFF242B37;
    public static final int CHASSIS_BOT = 0xFF1F2530;
    public static final int CHASSIS_STREAK = 0x0AFFFFFF;
    public static final int HEADER_BG = 0xFF181E28;
    public static final int HEADER_DIVIDER = 0xFF0E131B;
    public static final int HEADER_HIGHLIGHT = 0xFF344156;
    public static final int RIVET_DARK = 0xFF121720;
    public static final int RIVET_LIGHT = 0xFF53637C;

    // Recessed inventory tray & Dark-OLED display tokens
    public static final int INV_TRAY_BG = 0xFF161C26;
    public static final int INV_TRAY_BORDER = 0xFF0E131B;
    public static final int INV_TRAY_LIP = 0xFF344156;
    public static final int OLED_BG = 0xFF080D14;
    public static final int OLED_BORDER = 0xFF2B3A4E;
    public static final int OLED_AO_TOP = 0x85000000;
    public static final int OLED_AO_LEFT = 0x5C000000;
    public static final int OLED_BOUNCE = 0x10FFFFFF;
    public static final int OLED_SCANLINE = 0x0D000000;

    // Semantic aerospace accents
    public static final int CYAN = 0xFF38D9F5;
    public static final int AMBER = 0xFFF5A623;
    public static final int AMBER_HOT = 0xFFFFBF47;
    public static final int EMERALD = 0xFF3AD984;
    public static final int CORAL = 0xFFF25C5C;
    public static final int INDIGO = 0xFF9B8CFF;

    // Typography
    public static final int TEXT_PRIMARY = 0xFFE6EDF5;
    public static final int TEXT_MUTED = 0xFF8D9BB0;

    // Slot well tokens
    public static final int SLOT_WELL_BG = 0xFF141A24;
    public static final int SLOT_WELL_SHADOW = 0xFF0B0F16;
    public static final int SLOT_WELL_LIGHT = 0xFF344052;
    public static final int MOUNTED_BEZEL = 0xFF0E131B;

    // FR-4 PCB Upgrade Drawer tokens
    public static final int PCB_GREEN_TOP = 0xFF103425;
    public static final int PCB_GREEN_BOT = 0xFF0A2419;
    public static final int PCB_GOLD = 0xFFE5B53A;
    public static final int PCB_GOLD_DIM = 0xFF7B6324;
    public static final int PCB_SOCKET_BG = 0xFF0B1410;

    public enum SlotRole {
        GENERIC(0xFF333D4D, 0x00000000),
        INPUT(0xFF286C82, 0x1838D9F5),
        OUTPUT(0xFF26784D, 0x183AD984),
        FUEL(0xFF8A5416, 0x1AF5A623),
        ENERGY(0xFF8F7418, 0x1AFFD24C),
        UPGRADE(0xFF564B99, 0x1A9B8CFF);

        public final int borderColor;
        public final int tintColor;

        SlotRole(int borderColor, int tintColor) {
            this.borderColor = borderColor;
            this.tintColor = tintColor;
        }
    }

    private GCGuiTheme() {
    }

    /**
     * Draws a crisp 1px hollow rectangular outline.
     */
    public static void drawOutline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /**
     * Draws the standard brushed machined titanium chassis with chamfered dark border,
     * specular bevels, subtle brushed streaks, corner rivets, and integrated dark header bar.
     */
    public static void drawChassis(GuiGraphics graphics, int x, int y, int w, int h) {
        // Outer dark chamfered outline
        graphics.fill(x + 1, y, x + w - 1, y + h, CHASSIS_OUTLINE);
        graphics.fill(x, y + 1, x + w, y + h - 1, CHASSIS_OUTLINE);

        // Main vertical metallic titanium gradient
        int innerX = x + 1;
        int innerY = y + 1;
        int innerW = w - 2;
        int innerH = h - 2;
        int midY = innerY + innerH / 2;
        graphics.fillGradient(innerX, innerY, innerX + innerW, midY, CHASSIS_TOP, CHASSIS_MID);
        graphics.fillGradient(innerX, midY, innerX + innerW, innerY + innerH, CHASSIS_MID, CHASSIS_BOT);

        // Subtle horizontal brushed micro-streaks
        for (int sy = innerY + 18; sy < innerY + innerH - 4; sy += 7) {
            graphics.fill(innerX + 2, sy, innerX + innerW - 2, sy + 1, CHASSIS_STREAK);
        }

        // Specular top/left bevel and dark bottom/right bevel
        graphics.fill(innerX, innerY, innerX + innerW, innerY + 1, CHASSIS_BEVEL_LIGHT);
        graphics.fill(innerX, innerY, innerX + 1, innerY + innerH, CHASSIS_BEVEL_LIGHT);
        graphics.fill(innerX, innerY + innerH - 1, innerX + innerW, innerY + innerH, CHASSIS_BEVEL_DARK);
        graphics.fill(innerX + innerW - 1, innerY, innerX + innerW, innerY + innerH, CHASSIS_BEVEL_DARK);

        // Slim dark aerospace header bar
        graphics.fill(x + 2, y + 2, x + w - 2, y + 15, HEADER_BG);
        graphics.fill(x + 2, y + 15, x + w - 2, y + 16, HEADER_DIVIDER);
        graphics.fill(x + 2, y + 16, x + w - 2, y + 17, HEADER_HIGHLIGHT);

        // 4 subtle machined corner rivets
        drawRivet(graphics, x + 4, y + 4);
        drawRivet(graphics, x + w - 6, y + 4);
        drawRivet(graphics, x + 4, y + h - 6);
        drawRivet(graphics, x + w - 6, y + h - 6);
    }

    private static void drawRivet(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 2, y + 2, RIVET_DARK);
        graphics.fill(x, y, x + 1, y + 1, RIVET_LIGHT);
    }

    /**
     * Draws a breathing circular-style status LED inside the header bar.
     */
    public static void drawStatusLed(GuiGraphics graphics, int x, int y, int color, float animSeconds) {
        float pulse = GCGuiAnimator.pulse(animSeconds, 4.2F);
        int haloAlpha = (int) (45 + pulse * 55);
        int haloColor = (haloAlpha << 24) | (color & 0x00FFFFFF);

        graphics.fill(x - 1, y - 1, x + 5, y + 5, haloColor);
        graphics.fill(x, y, x + 4, y + 4, 0xFF0A0E14);
        graphics.fill(x + 1, y + 1, x + 3, y + 3, color);
        if (pulse > 0.55F) {
            graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xAAFFFFFF);
        }
    }

    /**
     * Draws a recessed Dark-OLED display panel with 2px inner ambient occlusion shadows
     * and subtle bottom bounce highlight.
     */
    public static void drawOledPanel(GuiGraphics graphics, int x, int y, int w, int h, int borderColor, boolean scanlines) {
        // Outer recessed bevel
        graphics.fill(x, y, x + w, y + h, OLED_BG);
        drawOutline(graphics, x, y, w, h, borderColor);

        // Inner top and left ambient occlusion cast shadow (sunk 3px behind glass feel)
        graphics.fill(x + 1, y + 1, x + w - 1, y + 3, OLED_AO_TOP);
        graphics.fill(x + 1, y + 1, x + 3, y + h - 1, OLED_AO_LEFT);
        graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, OLED_BOUNCE);

        if (scanlines) {
            for (int sy = y + 3; sy < y + h - 2; sy += 2) {
                graphics.fill(x + 1, sy, x + w - 1, sy + 1, OLED_SCANLINE);
            }
        }
    }

    /**
     * Draws the recessed player inventory tray around the standard 9x3 + hotbar grid.
     */
    public static void drawInventoryTray(GuiGraphics graphics, int invX, int invY) {
        int trayX = invX - 4;
        int trayY = invY - 4;
        int trayW = 9 * 18 + 6;
        int trayH = 3 * 18 + 4 + 18 + 6;

        graphics.fill(trayX, trayY, trayX + trayW, trayY + trayH, INV_TRAY_BG);
        drawOutline(graphics, trayX, trayY, trayW, trayH, INV_TRAY_BORDER);
        graphics.fill(trayX + 1, trayY + 1, trayX + trayW - 1, trayY + 2, 0x55000000);
        graphics.fill(trayX + 1, trayY + trayH, trayX + trayW - 1, trayY + trayH + 1, INV_TRAY_LIP);

        // Subtle separator line above hotbar
        int sepY = invY + 3 * 18 + 1;
        graphics.fill(trayX + 3, sepY, trayX + trayW - 3, sepY + 1, 0xFF232C3B);
    }

    /**
     * Draws a chamfered 18x18 slot well around a 16x16 Minecraft inventory slot.
     */
    public static void drawSlotWell(GuiGraphics graphics, int slotX, int slotY, SlotRole role, boolean hovered) {
        int x = slotX - 1;
        int y = slotY - 1;
        graphics.fill(x, y, x + 18, y + 18, SLOT_WELL_BG);
        if (role.tintColor != 0) {
            graphics.fill(x + 1, y + 1, x + 17, y + 17, role.tintColor);
        }
        // Recessed top/left shadow + subtle bottom/right rim
        graphics.fill(x, y, x + 18, y + 1, SLOT_WELL_SHADOW);
        graphics.fill(x, y, x + 1, y + 18, SLOT_WELL_SHADOW);
        graphics.fill(x + 1, y + 17, x + 18, y + 18, SLOT_WELL_LIGHT);
        graphics.fill(x + 17, y + 1, x + 18, y + 18, SLOT_WELL_LIGHT);

        if (role != SlotRole.GENERIC || hovered) {
            int border = hovered ? CYAN : role.borderColor;
            drawOutline(graphics, x, y, 18, 18, border);
        }
    }

    /**
     * Draws a dark recessed hardware mounting bezel around a slot mounted directly ON a machine sprite.
     */
    public static void drawMountedSlotWell(GuiGraphics graphics, int slotX, int slotY, SlotRole role, boolean hovered) {
        int x = slotX - 2;
        int y = slotY - 2;
        // Soft drop shadow on the hardware below/right
        graphics.fill(x + 2, y + 2, x + 21, y + 21, 0x66000000);
        // Dark machined mounting flange
        graphics.fill(x, y, x + 20, y + 20, MOUNTED_BEZEL);
        drawOutline(graphics, x, y, 20, 20, 0xFF3E4E66);
        drawSlotWell(graphics, slotX, slotY, role, hovered);
    }

    /**
     * Draws an exact edge-to-edge horizontal animated flow conduit between two real UI elements.
     */
    public static void drawPipeFlowH(GuiGraphics graphics, int x, int y, int len, int color, boolean active, float animSeconds, boolean reverse) {
        if (len <= 0) {
            return;
        }
        graphics.fill(x, y, x + len, y + 5, 0xFF0E131B);
        graphics.fill(x, y + 1, x + len, y + 4, 0xFF1D2532);
        graphics.fill(x, y + 1, x + len, y + 2, 0xFF2D394C);
        if (!active) {
            return;
        }
        int dimColor = (0x55 << 24) | (color & 0x00FFFFFF);
        graphics.fill(x, y + 2, x + len, y + 3, dimColor);
        int phase = Math.floorMod(Math.round(animSeconds * 24.0F), 6);
        if (reverse) {
            phase = 5 - phase;
        }
        for (int dx = phase; dx < len; dx += 6) {
            int segW = Math.min(3, len - dx);
            graphics.fill(x + dx, y + 2, x + dx + segW, y + 3, color);
        }
    }

    /**
     * Draws an exact edge-to-edge vertical animated flow conduit between two real UI elements.
     */
    public static void drawPipeFlowV(GuiGraphics graphics, int x, int y, int len, int color, boolean active, float animSeconds, boolean reverse) {
        if (len <= 0) {
            return;
        }
        graphics.fill(x, y, x + 5, y + len, 0xFF0E131B);
        graphics.fill(x + 1, y, x + 4, y + len, 0xFF1D2532);
        graphics.fill(x + 1, y, x + 2, y + len, 0xFF2D394C);
        if (!active) {
            return;
        }
        int dimColor = (0x55 << 24) | (color & 0x00FFFFFF);
        graphics.fill(x + 2, y, x + 3, y + len, dimColor);
        int phase = Math.floorMod(Math.round(animSeconds * 24.0F), 6);
        if (reverse) {
            phase = 5 - phase;
        }
        for (int dy = phase; dy < len; dy += 6) {
            int segH = Math.min(3, len - dy);
            graphics.fill(x + 2, y + dy, x + 3, y + dy + segH, color);
        }
    }

    /**
     * Draws a recessed Dark-OLED vertical energy capacitor with strict scissor clipping,
     * semantic charge colors, active shimmer, and calibration tick marks.
     */
    public static void drawCapacitor(GuiGraphics graphics, int x, int y, int w, int h, float fillRatio, boolean alert, boolean active, float animSeconds) {
        drawOledPanel(graphics, x - 1, y - 1, w + 2, h + 2, alert ? CORAL : OLED_BORDER, false);

        float clamped = Mth.clamp(fillRatio, 0.0F, 1.0F);
        int fillH = Mth.ceil(h * clamped);
        if (fillH > 0) {
            int topColor;
            int botColor;
            if (alert || clamped < 0.15F) {
                topColor = 0xFFFF7B7B;
                botColor = 0xFFBA2828;
            } else if (clamped < 0.65F) {
                topColor = 0xFFFFD361;
                botColor = 0xFFC77312;
            } else {
                topColor = 0xFF5BF5A5;
                botColor = 0xFF1D8C53;
            }

            graphics.enableScissor(x, y, x + w, y + h);
            int fillTop = y + h - fillH;
            graphics.fillGradient(x, fillTop, x + w, y + h, topColor, botColor);

            // Bright top meniscus
            graphics.fill(x, fillTop, x + w, fillTop + 1, 0xAAFFFFFF);

            // Upward shimmer sweep when charging/active
            if (active && fillH > 4) {
                int shimmerY = y + h - 1 - Math.floorMod(Math.round(animSeconds * 28.0F), Math.max(4, fillH));
                graphics.fill(x, shimmerY - 1, x + w, shimmerY + 1, 0x38FFFFFF);
            }
            graphics.disableScissor();
        }

        // Specular vertical glass glint on left side
        graphics.fill(x + 2, y + 1, x + 3, y + h - 1, 0x26FFFFFF);

        // Calibration gauge tick marks on right inner edge
        for (int ty = y + h - 5; ty > y + 2; ty -= 6) {
            int tickW = ((y + h - ty) % 12 == 0) ? 4 : 2;
            graphics.fill(x + w - tickW, ty, x + w, ty + 1, 0x88141E2B);
        }
    }

    /**
     * Draws the recessed Dark-OLED glass bezel behind a MachineLib fluid/gas tank.
     */
    public static void drawTankFrame(GuiGraphics graphics, int x, int y, int w, int h, boolean hovered) {
        drawOledPanel(graphics, x - 1, y - 1, w + 2, h + 2, hovered ? CYAN : OLED_BORDER, false);
    }

    /**
     * Draws glass specular reflection, meniscus shimmer, rising bubbles, and calibration ticks
     * over a scissor-clipped fluid or lighter-than-air gas tank.
     */
    public static void drawTankOverlay(GuiGraphics graphics, int x, int y, int w, int h, float fillRatio, boolean fillFromTop, boolean marked, boolean active, float animSeconds) {
        float clamped = Mth.clamp(fillRatio, 0.0F, 1.0F);
        int fillH = Math.round(h * clamped);
        if (fillH > 1) {
            graphics.enableScissor(x, y, x + w, y + h);
            if (fillFromTop) {
                int botY = y + fillH - 1;
                graphics.fill(x, botY, x + w, botY + 1, 0x66FFFFFF);
                if (active && fillH > 6) {
                    for (int i = 0; i < 3; i++) {
                        int bx = x + 3 + ((i * 5) % Math.max(4, w - 5));
                        int by = y + fillH - 2 - Math.floorMod(Math.round(animSeconds * 18.0F + i * 7), Math.max(3, fillH - 2));
                        graphics.fill(bx, by, bx + 1, by + 1, 0x88FFFFFF);
                    }
                }
            } else {
                int topY = y + h - fillH;
                graphics.fill(x, topY, x + w, topY + 1, 0x66FFFFFF);
                if (active && fillH > 6) {
                    for (int i = 0; i < 3; i++) {
                        int bx = x + 3 + ((i * 5) % Math.max(4, w - 5));
                        int by = y + h - 2 - Math.floorMod(Math.round(animSeconds * 18.0F + i * 7), Math.max(3, fillH - 2));
                        graphics.fill(bx, by, bx + 1, by + 1, 0x88FFFFFF);
                    }
                }
            }
            graphics.disableScissor();
        }

        // Left vertical glass specular highlight
        graphics.fill(x + 2, y + 1, x + 3, y + h - 1, 0x2AFFFFFF);

        // Calibration ticks (preserve MachineLib red ticks when marked)
        if (marked) {
            boolean primary = true;
            for (int ty = y + h - 3; ty > y + 1; ty -= 4) {
                int tickW = primary ? Math.max(4, w / 3) : Math.max(2, w / 4);
                graphics.fill(x, ty, x + tickW, ty + 1, 0xCCB82525);
                primary = !primary;
            }
        }
    }

    /**
     * Draws an elevated metallic aerospace button with drop shadow and hover/active feedback.
     */
    public static void drawAerospaceButton(GuiGraphics graphics, int x, int y, int w, int h, boolean hovered, boolean active, int accentColor) {
        graphics.fill(x + 1, y + 2, x + w + 1, y + h + 1, 0x55000000);
        int top = active ? 0xFF1F3042 : (hovered ? 0xFF344156 : 0xFF283140);
        int bot = active ? 0xFF13202E : (hovered ? 0xFF263142 : 0xFF1B222E);
        graphics.fillGradient(x, y, x + w, y + h, top, bot);
        int border = active ? accentColor : (hovered ? 0xFF6B7F9E : 0xFF3B485E);
        drawOutline(graphics, x, y, w, h, border);
        if (!active) {
            graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x22FFFFFF);
        }
    }

    /**
     * Renders a texture rotated around its center at exact native pixel size with alpha blending.
     */
    public static void drawRotatedSprite(GuiGraphics graphics, ResourceLocation texture, float centerX, float centerY, int width, int height, float angleRad) {
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotation(angleRad));
        graphics.blit(texture, -width / 2, -height / 2, 0, 0, width, height, width, height);
        graphics.pose().popPose();
        RenderSystem.disableBlend();
    }

    /**
     * Draws crisp scaled telemetry text inside compact OLED displays.
     *
     * @param align 0 = left, 1 = center, 2 = right
     */
    public static void drawScaledText(GuiGraphics graphics, Font font, Component text, int x, int y, int color, float scale, int align) {
        drawScaledText(graphics, font, text, x, y, color, scale, align, 0);
    }

    /**
     * Draws crisp scaled telemetry text clamped to {@code maxWidth} (when positive) so long
     * localized status labels never overflow narrow OLED panels.
     *
     * @param align 0 = left, 1 = center, 2 = right
     * @param maxWidth maximum pixel width, or 0 for unclamped
     */
    public static void drawScaledText(GuiGraphics graphics, Font font, Component text, int x, int y, int color, float scale, int align, int maxWidth) {
        int rawW = font.width(text);
        float effScale = (maxWidth > 0 && rawW > 0 && rawW * scale > maxWidth) ? (float) maxWidth / (float) rawW : scale;
        float drawX = x;
        if (align == 1) {
            drawX = x - (rawW * effScale) * 0.5F;
        } else if (align == 2) {
            drawX = x - (rawW * effScale);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(drawX, y, 0.0F);
        graphics.pose().scale(effScale, effScale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    /**
     * Draws an integer pixel line segment (used for 45-degree PCB traces and analog dial needles).
     */
    public static void drawSegment(GuiGraphics graphics, float x0, float y0, float x1, float y1, int thickness, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        int steps = Math.max(1, Mth.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        int half = thickness / 2;
        for (int i = 0; i <= steps; i++) {
            float f = (float) i / (float) steps;
            int px = Math.round(x0 + dx * f);
            int py = Math.round(y0 + dy * f);
            graphics.fill(px - half, py - half, px - half + thickness, py - half + thickness, color);
        }
    }

    /**
     * Blits a shaded hardware sprite at exact 1:1 native pixel scale with alpha blending enabled.
     */
    public static void drawBlendedSprite(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, 0, 0, width, height, width, height);
        RenderSystem.disableBlend();
    }

    /**
     * Blits a shaded sprite scaled cleanly to {@code drawW x drawH} with alpha blending enabled.
     */
    public static void drawBlendedSpriteScaled(GuiGraphics graphics, ResourceLocation texture, int x, int y, int drawW, int drawH, int texW, int texH) {
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, drawW, drawH, 0.0F, 0.0F, texW, texH, texW, texH);
        RenderSystem.disableBlend();
    }

    /**
     * Draws a rotated pixel-stepped ellipse outline (used for orbital tracks and gyroscope rings).
     */
    public static void drawEllipseOutline(GuiGraphics graphics, float cx, float cy, float rx, float ry, float rotRad, int segments, int color) {
        drawEllipseArc(graphics, cx, cy, rx, ry, rotRad, 0.0F, Mth.TWO_PI, segments, false, color);
    }

    /**
     * Draws an elliptical arc between {@code startRad} and {@code endRad}, optionally dashed.
     */
    public static void drawEllipseArc(GuiGraphics graphics, float cx, float cy, float rx, float ry, float rotRad, float startRad, float endRad, int segments, boolean dashed, int color) {
        int count = Math.max(8, segments);
        float cosR = Mth.cos(rotRad);
        float sinR = Mth.sin(rotRad);
        float prevX = 0.0F;
        float prevY = 0.0F;
        for (int i = 0; i <= count; i++) {
            float a = startRad + ((endRad - startRad) * i) / count;
            float ex = Mth.cos(a) * rx;
            float ey = Mth.sin(a) * ry;
            float px = cx + ex * cosR - ey * sinR;
            float py = cy + ex * sinR + ey * cosR;
            if (i > 0 && (!dashed || (i % 2 == 1))) {
                drawSegment(graphics, prevX, prevY, px, py, 1, color);
            }
            prevX = px;
            prevY = py;
        }
    }

    /**
     * Draws a crisp flat-topped hexagon (optional fill and optional border) for R&amp;D constellation nodes.
     */
    public static void drawHexagon(GuiGraphics graphics, float cx, float cy, float radius, int fillColor, int borderColor) {
        if (radius < 2.0F) {
            return;
        }
        if ((fillColor >>> 24) != 0) {
            int rInt = Math.round(radius);
            float halfH = radius * 0.8660254F;
            int yMin = Math.round(cy - halfH);
            int yMax = Math.round(cy + halfH);
            for (int py = yMin; py <= yMax; py++) {
                float dy = Math.abs(py - cy);
                float t = Mth.clamp(dy / Math.max(1.0F, halfH), 0.0F, 1.0F);
                float halfW = radius * (1.0F - 0.5F * t);
                int x0 = Math.round(cx - halfW);
                int x1 = Math.round(cx + halfW);
                if (x1 > x0) {
                    graphics.fill(x0, py, x1, py + 1, fillColor);
                }
            }
            if (rInt == 0) {
                graphics.fill(Math.round(cx), Math.round(cy), Math.round(cx) + 1, Math.round(cy) + 1, fillColor);
            }
        }
        if ((borderColor >>> 24) != 0) {
            float prevX = 0.0F;
            float prevY = 0.0F;
            for (int i = 0; i <= 6; i++) {
                float a = (Mth.TWO_PI * i) / 6.0F;
                float vx = cx + Mth.cos(a) * radius;
                float vy = cy + Mth.sin(a) * radius;
                if (i > 0) {
                    drawSegment(graphics, prevX, prevY, vx, vy, 1, borderColor);
                }
                prevX = vx;
                prevY = vy;
            }
        }
    }

    /**
     * Draws a deterministic twinkling starfield inside a Dark-OLED space viewport.
     */
    public static void drawStarfield(GuiGraphics graphics, int x, int y, int w, int h, int seed, int count, float animSeconds) {
        int safeW = Math.max(4, w - 4);
        int safeH = Math.max(4, h - 4);
        for (int i = 0; i < count; i++) {
            int sx = x + 2 + Math.floorMod(i * 73 + seed * 19, safeW);
            int sy = y + 2 + Math.floorMod(i * 41 + seed * 31, safeH);
            float tw = 0.30F + 0.60F * Math.abs(Mth.sin(animSeconds * (0.9F + (i % 5) * 0.3F) + i));
            int alpha = (int) (tw * 210.0F);
            int sw = (i % 7 == 0) ? 2 : 1;
            graphics.fill(sx, sy, sx + sw, sy + 1, (alpha << 24) | 0xD2E8FF);
        }
    }

    /**
     * Draws a compact analog instrument dial needle with a bright center pivot cap.
     */
    public static void drawDialNeedle(GuiGraphics graphics, float cx, float cy, float radius, float angleRad, int color) {
        float ex = cx + Mth.cos(angleRad) * radius;
        float ey = cy + Mth.sin(angleRad) * radius;
        drawSegment(graphics, cx, cy, ex, ey, 1, color);
        int ix = Math.round(cx);
        int iy = Math.round(cy);
        graphics.fill(ix - 1, iy - 1, ix + 1, iy + 1, 0xFFE6EDF5);
    }

    /**
     * Draws rotating industrial rotor or turbine blades around a center hub.
     */
    public static void drawSpinnerBlades(GuiGraphics graphics, float cx, float cy, int bladeCount, float radius, float angleRad, int primaryColor, int secondaryColor, int hubColor) {
        float step = Mth.TWO_PI / Math.max(1, bladeCount);
        for (int i = 0; i < bladeCount; i++) {
            float a = angleRad + i * step;
            float ex = cx + Mth.cos(a) * radius;
            float ey = cy + Mth.sin(a) * radius;
            drawSegment(graphics, cx, cy, ex, ey, 2, (i % 2 == 0) ? primaryColor : secondaryColor);
        }
        int ix = Math.round(cx);
        int iy = Math.round(cy);
        graphics.fill(ix - 2, iy - 2, ix + 2, iy + 2, 0xFF3E4E66);
        graphics.fill(ix - 1, iy - 1, ix + 1, iy + 1, hubColor);
    }

    // =========================================================================
    // Design System v5 — Dual Cohesive Themes (60-30-10) and Crisp 9-Slice Chrome
    // =========================================================================

    public enum Theme {
        /**
         * Industrial Theme (Metallurgy, Refining, Chemistry, CNC Lathe, Static Fire Base):
         * 60% brushed medium steel + light industrial concrete, 30% dark iron + copper/bronze,
         * 10% safety amber/orange.
         */
        INDUSTRIAL(
                0xFF1C2128, // outerBorder
                0xFFB5C0CC, // bevelHi
                0xFF46505C, // bevelLo
                0xFF8C98A6, // bodyTop
                0xFF7A8694, // bodyBot
                0xFF2B313A, // headerBg
                0xFFE6EDF5, // headerText
                0xFFB4B0A6, // trayBg
                0xFF99958B, // trayShadow
                0xFF2B313A, // wellBg
                0xFF161A20, // wellShadow
                0xFFB8703E, // bezelAccent (machined copper/bronze)
                0xFFE6A622, // primaryAccent (safety amber)
                0xFFDF6B27, // secondaryAccent (hazard orange)
                0xFF38B86D, // nominalAccent
                0xFFD94A4A  // alertAccent
        ),
        /**
         * Aerospace Theme (Rocket Workbench, Refurbish/Paint, R&amp;D, Campus Labs, Terminals):
         * 60% calm NASA white-gray, 30% structural graphite/slate, 10% tower red / SOFI / cryo cyan.
         */
        AEROSPACE(
                0xFF242B35, // outerBorder
                0xFFF1F5F9, // bevelHi
                0xFF7D8996, // bevelLo
                0xFFD8DFE6, // bodyTop
                0xFFC4CDD6, // bodyBot
                0xFF262E3A, // headerBg
                0xFFF1F5F9, // headerText
                0xFF37414F, // trayBg
                0xFF262E3A, // trayShadow
                0xFF121923, // wellBg
                0xFF0A0F16, // wellShadow
                0xFF454F5E, // bezelAccent (structural graphite)
                0xFF2DC7E6, // primaryAccent (cryo cyan)
                0xFFD97828, // secondaryAccent (SOFI orange)
                0xFF38B86D, // nominalAccent
                0xFFC93B3B  // alertAccent (tower red)
        );

        public final int outerBorder;
        public final int bevelHi;
        public final int bevelLo;
        public final int bodyTop;
        public final int bodyBot;
        public final int headerBg;
        public final int headerText;
        public final int trayBg;
        public final int trayShadow;
        public final int wellBg;
        public final int wellShadow;
        public final int bezelAccent;
        public final int primaryAccent;
        public final int secondaryAccent;
        public final int nominalAccent;
        public final int alertAccent;

        Theme(int outerBorder, int bevelHi, int bevelLo, int bodyTop, int bodyBot,
              int headerBg, int headerText, int trayBg, int trayShadow,
              int wellBg, int wellShadow, int bezelAccent,
              int primaryAccent, int secondaryAccent, int nominalAccent, int alertAccent) {
            this.outerBorder = outerBorder;
            this.bevelHi = bevelHi;
            this.bevelLo = bevelLo;
            this.bodyTop = bodyTop;
            this.bodyBot = bodyBot;
            this.headerBg = headerBg;
            this.headerText = headerText;
            this.trayBg = trayBg;
            this.trayShadow = trayShadow;
            this.wellBg = wellBg;
            this.wellShadow = wellShadow;
            this.bezelAccent = bezelAccent;
            this.primaryAccent = primaryAccent;
            this.secondaryAccent = secondaryAccent;
            this.nominalAccent = nominalAccent;
            this.alertAccent = alertAccent;
        }
    }

    /**
     * Draws a crisp 1:1 pixel-art 9-slice v5 panel ({@code <= 256x220}) with chamfered outer border,
     * specular top-left bevel, bottom-right shadow, and recessed title plate.
     */
    public static void drawV5NineSlicePanel(GuiGraphics graphics, int x, int y, int w, int h, Theme theme) {
        // 9-slice chamfered outer border (1px corners cut)
        graphics.fill(x + 1, y, x + w - 1, y + h, theme.outerBorder);
        graphics.fill(x, y + 1, x + w, y + h - 1, theme.outerBorder);

        // Main panel body (calm 60% surface)
        int ix = x + 1;
        int iy = y + 1;
        int iw = w - 2;
        int ih = h - 2;
        graphics.fillGradient(ix, iy, ix + iw, iy + ih, theme.bodyTop, theme.bodyBot);

        // 1px specular top/left bevel & bottom/right shadow
        graphics.fill(ix, iy, ix + iw - 1, iy + 1, theme.bevelHi);
        graphics.fill(ix, iy, ix + 1, iy + ih - 1, theme.bevelHi);
        graphics.fill(ix + 1, iy + ih - 1, ix + iw, iy + ih, theme.bevelLo);
        graphics.fill(ix + iw - 1, iy + 1, ix + iw, iy + ih, theme.bevelLo);

        // Corner 3x3 pixel-art 9-slice brackets
        int c = theme.bevelLo;
        graphics.fill(ix + 2, iy + 2, ix + 4, iy + 3, c);
        graphics.fill(ix + iw - 4, iy + 2, ix + iw - 2, iy + 3, c);
        graphics.fill(ix + 2, iy + ih - 3, ix + 4, iy + ih - 2, c);
        graphics.fill(ix + iw - 4, iy + ih - 3, ix + iw - 2, iy + ih - 2, c);

        // Integrated dark-contrast header strip
        int hx = x + 4;
        int hy = y + 4;
        int hw = w - 8;
        int hh = 15;
        graphics.fill(hx, hy, hx + hw, hy + hh, theme.headerBg);
        drawOutline(graphics, hx, hy, hw, hh, theme.outerBorder);
        graphics.fill(hx + 1, hy + hh - 1, hx + hw - 1, hy + hh, theme.bezelAccent);
    }

    /**
     * Draws a recessed v5 hardware/process bay or inventory tray.
     */
    public static void drawV5RecessedTray(GuiGraphics graphics, int x, int y, int w, int h, Theme theme, boolean darkWell) {
        int bg = darkWell ? theme.wellBg : theme.trayBg;
        int topShadow = darkWell ? theme.wellShadow : theme.bevelLo;
        int botLip = darkWell ? theme.bezelAccent : theme.bevelHi;
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.fill(x, y, x + w, y + 1, topShadow);
        graphics.fill(x, y, x + 1, y + h, topShadow);
        graphics.fill(x, y + h - 1, x + w, y + h, botLip);
        graphics.fill(x + w - 1, y, x + w, y + h, botLip);
    }

    /**
     * Draws a v5 18x18 role-colored slot well (matching item coords {@code x, y}).
     */
    public static void drawV5SlotWell(GuiGraphics graphics, int x, int y, SlotRole role, boolean hovered, Theme theme) {
        int sx = x - 1;
        int sy = y - 1;
        graphics.fill(sx, sy, sx + 18, sy + 18, theme.wellBg);
        if (role.tintColor != 0) {
            graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, role.tintColor);
        }
        graphics.fill(sx, sy, sx + 18, sy + 1, theme.wellShadow);
        graphics.fill(sx, sy, sx + 1, sy + 18, theme.wellShadow);
        int edge = hovered ? theme.primaryAccent : (role == SlotRole.GENERIC ? theme.bevelLo : role.borderColor);
        graphics.fill(sx + 1, sy + 17, sx + 18, sy + 18, edge);
        graphics.fill(sx + 17, sy + 1, sx + 18, sy + 18, edge);
        if (hovered) {
            drawOutline(graphics, sx, sy, 18, 18, theme.primaryAccent);
        }
    }

    /**
     * Draws a tactile v5 pixel-art button with overflow-clamped label (en_us / pt_br safe).
     */
    public static void drawV5Button(
            GuiGraphics graphics,
            Font font,
            int x,
            int y,
            int w,
            int h,
            Component label,
            boolean active,
            boolean hovered,
            Theme theme
    ) {
        int border = hovered ? theme.primaryAccent : theme.outerBorder;
        int fillTop = active ? theme.bezelAccent : (hovered ? theme.bevelHi : theme.bodyTop);
        int fillBot = active ? theme.wellBg : theme.bodyBot;
        graphics.fill(x, y, x + w, y + h, border);
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, fillTop, fillBot);
        if (!active) {
            graphics.fill(x + 1, y + 1, x + w - 2, y + 2, theme.bevelHi);
            graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, theme.bevelLo);
        } else {
            graphics.fill(x + 2, y + 2, x + 4, y + h - 2, theme.primaryAccent);
        }
        int textColor = active ? 0xFFFFFFFF : 0xFF1C2128;
        drawScaledText(graphics, font, label, x + w / 2 + (active ? 1 : 0), y + (h - 6) / 2, textColor, 0.78F, 1, w - 6);
    }

    /**
     * Draws a scissored v5 horizontal meter bar (thermal / progress / vacuum) with copper or graphite bezel.
     */
    public static void drawV5MeterBar(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            float ratio,
            int fillLow,
            int fillHigh,
            Theme theme
    ) {
        graphics.fill(x, y, x + w, y + h, theme.outerBorder);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme.wellBg);
        int innerW = Math.max(0, w - 2);
        int fillW = Math.round(innerW * Mth.clamp(ratio, 0.0F, 1.0F));
        if (fillW > 0) {
            graphics.enableScissor(x + 1, y + 1, x + 1 + fillW, y + h - 1);
            graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, fillHigh, fillLow);
            graphics.disableScissor();
        }
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x26FFFFFF);
    }

    /**
     * Draws a top-down multiblock I/O floor-plan drawer showing numbered physical ports ({@code #1}, {@code #2}, ...).
     */
    public static void drawV5FloorPlanDrawer(
            GuiGraphics graphics,
            Font font,
            int x,
            int y,
            int w,
            int h,
            dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint blueprint,
            int enabledPortMask,
            int mouseX,
            int mouseY,
            Theme theme
    ) {
        drawV5NineSlicePanel(graphics, x, y, w, h, theme);
        drawScaledText(graphics, font, Component.translatable("gui.galacticraft.io_floorplan.title"),
                x + 8, y + 8, theme.headerText, 0.72F, 0, w - 14);

        int gridX = x + 8;
        int gridY = y + 24;
        int cellSize = Math.min(20, Math.max(12, (w - 16) / Math.max(1, blueprint.sizeX())));
        int gridW = blueprint.sizeX() * cellSize;
        int gridH = blueprint.sizeZ() * cellSize;
        int offsetX = gridX + ((w - 16) - gridW) / 2;
        drawV5RecessedTray(graphics, offsetX - 2, gridY - 2, gridW + 4, gridH + 4, theme, true);

        // Draw cells for ground footprint (Y = 0)
        for (int lz = 0; lz < blueprint.sizeZ(); lz++) {
            for (int lx = 0; lx < blueprint.sizeX(); lx++) {
                int cx = offsetX + lx * cellSize;
                int cy = gridY + lz * cellSize;
                boolean isCore = lx == blueprint.masterLocalPos().getX() && lz == blueprint.masterLocalPos().getZ();
                graphics.fill(cx + 1, cy + 1, cx + cellSize - 1, cy + cellSize - 1, isCore ? theme.bezelAccent : 0xFF39424E);
                if (isCore) {
                    drawScaledText(graphics, font, Component.literal("M"), cx + cellSize / 2, cy + (cellSize - 6) / 2, 0xFFFFFFFF, 0.68F, 1, cellSize - 2);
                }
            }
        }

        // Overlay numbered I/O ports
        int listY = gridY + gridH + 8;
        for (dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint.IoPortSpec port : blueprint.ioPorts()) {
            int cx = offsetX + port.localX() * cellSize;
            int cy = gridY + port.localZ() * cellSize;
            boolean enabled = (enabledPortMask & (1 << (port.portNumber() - 1))) != 0;
            boolean hovered = mouseX >= cx && mouseX < cx + cellSize && mouseY >= cy && mouseY < cy + cellSize;
            int color = enabled ? port.role().badgeColor() : 0xFF555E6B;
            graphics.fill(cx + 1, cy + 1, cx + cellSize - 1, cy + cellSize - 1, color);
            if (hovered) {
                drawOutline(graphics, cx, cy, cellSize, cellSize, 0xFFFFFFFF);
            }
            drawScaledText(graphics, font, Component.literal("#" + port.portNumber()),
                    cx + cellSize / 2, cy + (cellSize - 6) / 2, 0xFF10151C, 0.66F, 1, cellSize - 2);

            // Legend row below floor-plan
            if (listY + 10 < y + h - 4) {
                graphics.fill(x + 8, listY + 1, x + 13, listY + 6, color);
                Component rowLabel = Component.literal("#" + port.portNumber() + " ")
                        .append(Component.translatable(port.labelKey()))
                        .append(Component.literal(enabled ? " [ON]" : " [OFF]"));
                drawScaledText(graphics, font, rowLabel, x + 16, listY + 1,
                        enabled ? 0xFF1C2128 : 0xFF4B5563, 0.64F, 0, w - 22);
                listY += 11;
            }
        }
    }
}
