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
 * Modernized aerospace telemetry GUI for {@link GravityNormalizerBlockEntity} featuring the
 * server-synced ON/OFF field power toggle, mode selector, grid preview switch, gravity presets,
 * radius/volume steppers, and differential energy draw telemetry.
 */
@Environment(EnvType.CLIENT)
public class GravityNormalizerScreen extends GCMachineScreen<GravityNormalizerBlockEntity, GravityNormalizerMenu> {
    private static final int PANEL_X = 30;
    private static final int PANEL_Y = 18;
    private static final int PANEL_W = 138;
    private static final int PANEL_H = 62;

    private static final float[] PRESETS = new float[]{0.16F, 0.38F, 1.00F, 2.00F};
    private static final String[] PRESET_LABELS = new String[]{"0.16g", "0.38g", "1.00g", "2.00g"};

    public GravityNormalizerScreen(GravityNormalizerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.capacitorX = 8;
        this.capacitorY = 18;
        this.capacitorHeight = 40;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean powerOn = this.menu.powerEnabled;
        int px = this.leftPos + PANEL_X;
        int py = this.topPos + PANEL_Y;

        // Exact edge-to-edge energy conduit from capacitor (24) to Gravity OLED (30)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 38, 6, GCGuiTheme.INDIGO, powerOn && this.isMachineActive(), animSeconds, false);

        GCGuiTheme.drawOledPanel(graphics, px, py, PANEL_W, PANEL_H, powerOn ? GCGuiTheme.INDIGO : GCGuiTheme.CORAL, true);

        GravityMode mode = GravityMode.byId(this.menu.modeId);
        float targetG = GravityFieldEntry.clampGravity((float) this.menu.targetGravity);
        float baseG = (float) this.menu.baseGravity;
        float diffG = targetG - baseG;
        float maxRadius = GravityFieldEntry.computeMaxRadius(targetG);
        int maxVolume = GravityFieldEntry.computeMaxVolume(targetG);

        // Row 1 (y+3..13): Power ON/OFF toggle + Mode toggle + Grid Preview toggle
        drawControlBtn(graphics, px + 3, py + 3, 28, 11, Component.literal(powerOn ? "ON" : "OFF"), mouseX, mouseY, powerOn, powerOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        drawControlBtn(graphics, px + 33, py + 3, 62, 11, Component.translatable(mode.translationKey()), mouseX, mouseY, true, GCGuiTheme.CYAN);
        drawControlBtn(
                graphics,
                px + 97,
                py + 3,
                38,
                11,
                Component.translatable(this.menu.previewVisible ? "ui.galacticraft.gravity_normalizer.preview_on" : "ui.galacticraft.gravity_normalizer.preview_off"),
                mouseX,
                mouseY,
                this.menu.previewVisible,
                this.menu.previewVisible ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED
        );

        // Row 2 (y+16..26): Target gravity stepper
        drawControlBtn(graphics, px + 3, py + 16, 14, 11, Component.literal("-"), mouseX, mouseY, false, GCGuiTheme.CYAN);
        drawControlBtn(graphics, px + 121, py + 16, 14, 11, Component.literal("+"), mouseX, mouseY, false, GCGuiTheme.CYAN);
        String gLabel = powerOn ? String.format(Locale.ROOT, "Target: %.2fg", targetG) : "FIELD OFF";
        int gCol = !powerOn ? GCGuiTheme.CORAL : (targetG > 1.05F ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(gLabel), px + 69, py + 19, gCol, 0.8F, 1, 98);

        // Row 3 (y+29..38): Quick planet gravity presets
        for (int i = 0; i < PRESETS.length; i++) {
            int bx = px + 3 + i * 33;
            boolean activePreset = Math.abs(targetG - PRESETS[i]) < 0.02F;
            drawControlBtn(graphics, bx, py + 29, 32, 10, Component.literal(PRESET_LABELS[i]), mouseX, mouseY, activePreset, GCGuiTheme.CYAN);
        }

        // Row 4 (y+41..50): Inverse radius or sealed volume
        if (mode == GravityMode.APPROXIMATE_RADIUS) {
            drawControlBtn(graphics, px + 3, py + 41, 14, 10, Component.literal("-"), mouseX, mouseY, false, GCGuiTheme.CYAN);
            drawControlBtn(graphics, px + 121, py + 41, 14, 10, Component.literal("+"), mouseX, mouseY, false, GCGuiTheme.CYAN);
            String rLabel = String.format(Locale.ROOT, "R: %.1f / %.1fm", this.menu.activeRadius, maxRadius);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(rLabel), px + 69, py + 43, powerOn ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED, 0.76F, 1, 98);
        } else {
            String vLabel = this.menu.floodFillSealed
                    ? String.format(Locale.ROOT, "Room: %d / %d", this.menu.activeVolume, maxVolume)
                    : String.format(Locale.ROOT, "Open (max %d)", maxVolume);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(vLabel), px + 69, py + 43, this.menu.floodFillSealed ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.76F, 1, 126);
        }

        // Row 5 (y+52..60): Differential power draw readout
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
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(costLine), px + 69, py + 53, costColor, 0.74F, 1, 130);
    }

    private void drawControlBtn(GuiGraphics graphics, int x, int y, int w, int h, Component label, int mouseX, int mouseY, boolean active, int accent) {
        boolean hovered = inBox(mouseX, mouseY, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(graphics, x, y, w, h, hovered, active, accent);
        GCGuiTheme.drawScaledText(graphics, this.font, label, x + w / 2, y + (h - 6) / 2, active ? accent : GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, w - 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int px = this.leftPos + PANEL_X;
            int py = this.topPos + PANEL_Y;
            GravityMode mode = GravityMode.byId(this.menu.modeId);
            float targetG = GravityFieldEntry.clampGravity((float) this.menu.targetGravity);
            float reqRadius = (float) this.menu.requestedRadius;
            boolean preview = this.menu.previewVisible;
            boolean powerOn = this.menu.powerEnabled;

            // Power ON/OFF toggle button
            if (inBox(mouseX, mouseY, px + 3, py + 3, 28, 11)) {
                this.menu.powerEnabled = !powerOn;
                this.sendUpdate(mode.id(), targetG, reqRadius, preview, !powerOn);
                this.playButtonSound();
                return true;
            }
            if (inBox(mouseX, mouseY, px + 33, py + 3, 62, 11)) {
                this.sendUpdate(mode.next().id(), targetG, reqRadius, preview, powerOn);
                this.playButtonSound();
                return true;
            }
            if (inBox(mouseX, mouseY, px + 97, py + 3, 38, 11)) {
                this.sendUpdate(mode.id(), targetG, reqRadius, !preview, powerOn);
                this.playButtonSound();
                return true;
            }
            float gStep = Screen.hasShiftDown() ? 0.02F : 0.10F;
            if (inBox(mouseX, mouseY, px + 3, py + 16, 14, 11)) {
                float nextG = GravityFieldEntry.clampGravity(targetG - gStep);
                this.sendUpdate(mode.id(), nextG, Math.min(reqRadius, GravityFieldEntry.computeMaxRadius(nextG)), preview, powerOn);
                this.playButtonSound();
                return true;
            }
            if (inBox(mouseX, mouseY, px + 121, py + 16, 14, 11)) {
                float nextG = GravityFieldEntry.clampGravity(targetG + gStep);
                this.sendUpdate(mode.id(), nextG, Math.min(reqRadius, GravityFieldEntry.computeMaxRadius(nextG)), preview, powerOn);
                this.playButtonSound();
                return true;
            }
            for (int i = 0; i < PRESETS.length; i++) {
                int bx = px + 3 + i * 33;
                if (inBox(mouseX, mouseY, bx, py + 29, 32, 10)) {
                    float nextG = PRESETS[i];
                    this.sendUpdate(mode.id(), nextG, GravityFieldEntry.computeMaxRadius(nextG), preview, powerOn);
                    this.playButtonSound();
                    return true;
                }
            }
            if (mode == GravityMode.APPROXIMATE_RADIUS) {
                float rStep = Screen.hasShiftDown() ? 1.0F : 2.0F;
                float maxR = GravityFieldEntry.computeMaxRadius(targetG);
                if (inBox(mouseX, mouseY, px + 3, py + 41, 14, 10)) {
                    this.sendUpdate(mode.id(), targetG, Mth.clamp(reqRadius - rStep, GravityFieldEntry.MIN_RADIUS, maxR), preview, powerOn);
                    this.playButtonSound();
                    return true;
                }
                if (inBox(mouseX, mouseY, px + 121, py + 41, 14, 10)) {
                    this.sendUpdate(mode.id(), targetG, Mth.clamp(reqRadius + rStep, GravityFieldEntry.MIN_RADIUS, maxR), preview, powerOn);
                    this.playButtonSound();
                    return true;
                }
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
