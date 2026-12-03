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

package dev.galacticraft.mod.client.gui.screen.ingame;

import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity;
import dev.galacticraft.mod.gravity.GravityFieldEntry;
import dev.galacticraft.mod.gravity.GravityMode;
import dev.galacticraft.mod.network.c2s.GravityNormalizerConfigPayload;
import dev.galacticraft.mod.screen.GravityNormalizerMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

/**
 * Modernized V4 aerospace telemetry console for {@link GravityNormalizerBlockEntity} featuring the
 * 1:1 shaded graviton gyroscope chamber viewport on the left and the interactive Dark-OLED control
 * deck on the right with server-synced ON/OFF toggle, mode selector, grid preview, planetary
 * presets, radius/volume steppers, and live differential energy draw.
 */
@Environment(EnvType.CLIENT)
public class GravityNormalizerScreen extends GCMachineScreen<GravityNormalizerBlockEntity, GravityNormalizerMenu> {
    private static final int GYRO_X = 30;
    private static final int GYRO_Y = 20;
    private static final int GYRO_W = 112;
    private static final int GYRO_H = 90;

    private static final int CTRL_X = 146;
    private static final int CTRL_Y = 20;
    private static final int CTRL_W = 110;
    private static final int CTRL_H = 90;

    private static final float[] PRESETS = new float[]{0.16F, 0.38F, 1.00F, 2.00F};
    private static final String[] PRESET_LABELS = new String[]{"0.16g", "0.38g", "1.00g", "2.00g"};

    public GravityNormalizerScreen(GravityNormalizerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 264;
        this.imageHeight = 208;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
        this.inventoryLabelX = 51;
        this.inventoryLabelY = 113;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean powerOn = this.menu.powerEnabled;
        boolean running = powerOn && this.isMachineActive();
        GravityMode mode = GravityMode.byId(this.menu.modeId);
        float targetG = GravityFieldEntry.clampGravity((float) this.menu.targetGravity);
        float baseG = (float) this.menu.baseGravity;
        float diffG = targetG - baseG;
        float maxRadius = GravityFieldEntry.computeMaxRadius(targetG);
        int maxVolume = GravityFieldEntry.computeMaxVolume(targetG);

        // Edge-to-edge conduit from capacitor outer frame (25) to gyroscope OLED (30)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 25, this.topPos + 44, 5, GCGuiTheme.INDIGO, running, animSeconds, false);

        // Left: 1:1 Shaded Graviton Gyroscope Chamber OLED (112x90)
        int gx = this.leftPos + GYRO_X;
        int gy = this.topPos + GYRO_Y;
        int gyroBorder = !powerOn ? GCGuiTheme.CORAL : (running ? GCGuiTheme.INDIGO : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, gx, gy, GYRO_W, GYRO_H, gyroBorder, true);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.GRAVITY_NORM, gx + 4, gy + 4, 104, 74);

        // Animated dual graviton gyroscope ellipses + core inside chamber
        float cx = gx + 56.0F;
        float cy = gy + 36.0F;
        float spinRate = Math.max(0.35F, targetG * 1.25F);
        float gt = running ? animSeconds * 2.1F : 0.35F;
        float ry1 = 5.0F + Math.abs(Mth.sin(gt * spinRate)) * 8.5F;
        float ry2 = 4.0F + Math.abs(Mth.cos(gt * spinRate)) * 8.5F;
        graphics.enableScissor(gx + 2, gy + 2, gx + GYRO_W - 2, gy + GYRO_H - 12);
        GCGuiTheme.drawEllipseOutline(graphics, cx, cy, 15.0F, ry1, gt * 0.45F, 24, running ? GCGuiTheme.INDIGO : 0xFF3C485C);
        GCGuiTheme.drawEllipseOutline(graphics, cx, cy, 11.0F, ry2, -gt * 0.65F, 20, running ? GCGuiTheme.CYAN : 0xFF2F4258);
        graphics.disableScissor();
        graphics.fill(gx + 54, gy + 34, gx + 58, gy + 38, running ? 0xFFEFE8FF : 0xFF58687E);

        // Twin analog field gauges on chamber pedestal
        float needleAng = running ? (-2.2F + Mth.clamp(targetG / 2.0F, 0.0F, 1.0F) * 1.65F) : -2.35F;
        GCGuiTheme.drawDialNeedle(graphics, gx + 28.0F, gy + 66.0F, 3.6F, needleAng, running ? GCGuiTheme.INDIGO : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawDialNeedle(graphics, gx + 84.0F, gy + 66.0F, 3.6F, needleAng, running ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED);

        String fieldCaption = !powerOn ? "FIELD OFF"
                : (running ? String.format(Locale.ROOT, "FIELD: %.2fg ACTIVE", targetG) : "STANDBY");
        int capCol = !powerOn ? GCGuiTheme.CORAL : (running ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(fieldCaption), gx + GYRO_W / 2, gy + 80, capCol, 0.72F, 1, GYRO_W - 8);

        // Right: Dark-OLED Gravity Control Deck (110x90)
        int rx = this.leftPos + CTRL_X;
        int ry = this.topPos + CTRL_Y;
        GCGuiTheme.drawOledPanel(graphics, rx, ry, CTRL_W, CTRL_H, GCGuiTheme.OLED_BORDER, false);

        // Row 1 (y+4..16): Mode toggle + Grid preview toggle
        drawControlBtn(graphics, rx + 4, ry + 4, 68, 12, Component.translatable(mode.translationKey()), mouseX, mouseY, true, GCGuiTheme.CYAN);
        drawControlBtn(
                graphics,
                rx + 75,
                ry + 4,
                31,
                12,
                Component.translatable(this.menu.previewVisible ? "ui.galacticraft.gravity_normalizer.preview_on" : "ui.galacticraft.gravity_normalizer.preview_off"),
                mouseX,
                mouseY,
                this.menu.previewVisible,
                this.menu.previewVisible ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL
        );

        // Row 2 (y+19..31): Target gravity stepper
        drawControlBtn(graphics, rx + 4, ry + 19, 14, 12, Component.literal("-"), mouseX, mouseY, false, GCGuiTheme.CYAN);
        drawControlBtn(graphics, rx + 92, ry + 19, 14, 12, Component.literal("+"), mouseX, mouseY, false, GCGuiTheme.CYAN);
        String gLabel = String.format(Locale.ROOT, "Target: %.2fg", targetG);
        int gCol = !powerOn ? GCGuiTheme.TEXT_MUTED : (targetG > 1.05F ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(gLabel), rx + 55, ry + 22, gCol, 0.76F, 1, 70);

        // Row 3 (y+34..45): 4 Planetary gravity presets
        for (int i = 0; i < PRESETS.length; i++) {
            int bx = rx + 4 + i * 26;
            boolean activePreset = Math.abs(targetG - PRESETS[i]) < 0.02F;
            drawControlBtn(graphics, bx, ry + 34, 24, 11, Component.literal(PRESET_LABELS[i]), mouseX, mouseY, activePreset, GCGuiTheme.INDIGO);
        }

        // Row 4 (y+48..59): Radius steppers or Sealed Volume readout
        if (mode == GravityMode.APPROXIMATE_RADIUS) {
            drawControlBtn(graphics, rx + 4, ry + 48, 14, 11, Component.literal("-"), mouseX, mouseY, false, GCGuiTheme.CYAN);
            drawControlBtn(graphics, rx + 92, ry + 48, 14, 11, Component.literal("+"), mouseX, mouseY, false, GCGuiTheme.CYAN);
            String rLabel = String.format(Locale.ROOT, "R: %.0f / %.0fm", this.menu.activeRadius, maxRadius);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(rLabel), rx + 55, ry + 51, powerOn ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED, 0.72F, 1, 70);
        } else {
            String vLabel = this.menu.floodFillSealed
                    ? String.format(Locale.ROOT, "Room: %d / %d", this.menu.activeVolume, maxVolume)
                    : String.format(Locale.ROOT, "Open (max %d)", maxVolume);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(vLabel), rx + 55, ry + 51, this.menu.floodFillSealed ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.72F, 1, 102);
        }

        // Row 5 (y+62..75): Dedicated Power ON / OFF toggle button with live status indicator
        boolean pHov = inBox(mouseX, mouseY, rx + 4, ry + 62, 102, 13);
        int pAccent = powerOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL;
        GCGuiTheme.drawAerospaceButton(graphics, rx + 4, ry + 62, 102, 13, pHov, true, pAccent);
        graphics.fill(rx + 8, ry + 66, rx + 13, ry + 71, pAccent);
        String powerLabel = powerOn ? "FIELD: ON" : "FIELD: OFF";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(powerLabel), rx + 59, ry + 66, pAccent, 0.76F, 1, 84);

        // Row 6 (y+79..87): Live differential power draw readout
        String costLine;
        int costColor;
        if (!powerOn) {
            costLine = "0 gJ/t (STANDBY)";
            costColor = GCGuiTheme.CORAL;
        } else if (this.menu.energyCost == 0) {
            costLine = String.format(Locale.ROOT, "0 gJ/t (Match %.2fg)", baseG);
            costColor = GCGuiTheme.EMERALD;
        } else {
            costLine = String.format(Locale.ROOT, "%d gJ/t (dG %+.2fg)", this.menu.energyCost, diffG);
            costColor = diffG < 0.0F ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CYAN;
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(costLine), rx + 55, ry + 79, costColor, 0.70F, 1, 102);
    }

    private void drawControlBtn(GuiGraphics graphics, int x, int y, int w, int h, Component label, int mouseX, int mouseY, boolean active, int accent) {
        boolean hovered = inBox(mouseX, mouseY, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(graphics, x, y, w, h, hovered, active, accent);
        GCGuiTheme.drawScaledText(graphics, this.font, label, x + w / 2, y + (h - 6) / 2, active ? accent : GCGuiTheme.TEXT_PRIMARY, 0.70F, 1, w - 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int rx = this.leftPos + CTRL_X;
            int ry = this.topPos + CTRL_Y;
            GravityMode mode = GravityMode.byId(this.menu.modeId);
            float targetG = GravityFieldEntry.clampGravity((float) this.menu.targetGravity);
            float reqRadius = (float) this.menu.requestedRadius;
            boolean preview = this.menu.previewVisible;
            boolean powerOn = this.menu.powerEnabled;

            // Row 1: Mode & Grid toggles
            if (inBox(mouseX, mouseY, rx + 4, ry + 4, 68, 12)) {
                this.sendUpdate(mode.next().id(), targetG, reqRadius, preview, powerOn);
                this.playButtonSound();
                return true;
            }
            if (inBox(mouseX, mouseY, rx + 75, ry + 4, 31, 12)) {
                this.sendUpdate(mode.id(), targetG, reqRadius, !preview, powerOn);
                this.playButtonSound();
                return true;
            }

            // Row 2: Target gravity steppers
            float gStep = Screen.hasShiftDown() ? 0.02F : 0.10F;
            if (inBox(mouseX, mouseY, rx + 4, ry + 19, 14, 12)) {
                float nextG = GravityFieldEntry.clampGravity(targetG - gStep);
                this.sendUpdate(mode.id(), nextG, Math.min(reqRadius, GravityFieldEntry.computeMaxRadius(nextG)), preview, powerOn);
                this.playButtonSound();
                return true;
            }
            if (inBox(mouseX, mouseY, rx + 92, ry + 19, 14, 12)) {
                float nextG = GravityFieldEntry.clampGravity(targetG + gStep);
                this.sendUpdate(mode.id(), nextG, Math.min(reqRadius, GravityFieldEntry.computeMaxRadius(nextG)), preview, powerOn);
                this.playButtonSound();
                return true;
            }

            // Row 3: 4 Planetary presets
            for (int i = 0; i < PRESETS.length; i++) {
                int bx = rx + 4 + i * 26;
                if (inBox(mouseX, mouseY, bx, ry + 34, 24, 11)) {
                    float nextG = PRESETS[i];
                    this.sendUpdate(mode.id(), nextG, GravityFieldEntry.computeMaxRadius(nextG), preview, powerOn);
                    this.playButtonSound();
                    return true;
                }
            }

            // Row 4: Radius steppers
            if (mode == GravityMode.APPROXIMATE_RADIUS) {
                float rStep = Screen.hasShiftDown() ? 1.0F : 2.0F;
                float maxR = GravityFieldEntry.computeMaxRadius(targetG);
                if (inBox(mouseX, mouseY, rx + 4, ry + 48, 14, 11)) {
                    this.sendUpdate(mode.id(), targetG, Mth.clamp(reqRadius - rStep, GravityFieldEntry.MIN_RADIUS, maxR), preview, powerOn);
                    this.playButtonSound();
                    return true;
                }
                if (inBox(mouseX, mouseY, rx + 92, ry + 48, 14, 11)) {
                    this.sendUpdate(mode.id(), targetG, Mth.clamp(reqRadius + rStep, GravityFieldEntry.MIN_RADIUS, maxR), preview, powerOn);
                    this.playButtonSound();
                    return true;
                }
            }

            // Row 5: Power ON/OFF toggle button
            if (inBox(mouseX, mouseY, rx + 4, ry + 62, 102, 13)) {
                this.menu.powerEnabled = !powerOn;
                this.sendUpdate(mode.id(), targetG, reqRadius, preview, !powerOn);
                this.playButtonSound();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void sendUpdate(byte modeId, float targetG, float requestedRadius, boolean previewVisible, boolean powerEnabled) {
        ClientPlayNetworking.send(new GravityNormalizerConfigPayload(this.menu.blockPos, modeId, targetG, requestedRadius, previewVisible, powerEnabled));
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
