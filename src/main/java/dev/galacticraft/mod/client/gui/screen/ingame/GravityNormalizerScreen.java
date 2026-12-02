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

import dev.galacticraft.machinelib.client.api.screen.MachineScreen;
import dev.galacticraft.mod.Constant;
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

import java.util.Locale;

/**
 * Aerospace telemetry GUI for {@link GravityNormalizerBlockEntity}.
 */
@Environment(EnvType.CLIENT)
public class GravityNormalizerScreen extends MachineScreen<GravityNormalizerBlockEntity, GravityNormalizerMenu> {
    private static final int PANEL_X = 30;
    private static final int PANEL_Y = 17;
    private static final int PANEL_W = 138;
    private static final int PANEL_H = 72;

    private static final float[] PRESETS = new float[]{0.16F, 0.38F, 1.00F, 2.00F};
    private static final String[] PRESET_LABELS = new String[]{"0.16g", "0.38g", "1.00g", "2.00g"};

    public GravityNormalizerScreen(GravityNormalizerMenu handler, Inventory inv, Component title) {
        super(handler, title, Constant.ScreenTexture.OXYGEN_SEALER_SCREEN);
        this.imageWidth = 176;
        this.imageHeight = 176;
        this.capacitorX = 8;
        this.capacitorY = 17;
    }

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int px = this.leftPos + PANEL_X;
        int py = this.topPos + PANEL_Y;

        // Clean aerospace control bay over the standard machine panel.
        graphics.fill(px, py, px + PANEL_W, py + PANEL_H, 0xFF101822);
        graphics.renderOutline(px, py, PANEL_W, PANEL_H, 0xFF3A5A78);

        GravityMode mode = GravityMode.byId(this.menu.modeId);
        float targetG = GravityFieldEntry.clampGravity((float) this.menu.targetGravity);
        float maxRadius = GravityFieldEntry.computeMaxRadius(targetG);
        int maxVolume = GravityFieldEntry.computeMaxVolume(targetG);

        // Row 1: Mode button + Preview toggle
        drawButton(graphics, px + 4, py + 4, 86, 13, Component.translatable(mode.translationKey()), mouseX, mouseY, 0xFF1B3A57);
        drawButton(
                graphics,
                px + 94,
                py + 4,
                40,
                13,
                Component.translatable(this.menu.previewVisible ? "ui.galacticraft.gravity_normalizer.preview_on" : "ui.galacticraft.gravity_normalizer.preview_off"),
                mouseX,
                mouseY,
                this.menu.previewVisible ? 0xFF1B5E3C : 0xFF3B2328
        );

        // Row 2: Gravity control (-  1.00g  +)
        drawButton(graphics, px + 4, py + 21, 14, 12, Component.literal("-"), mouseX, mouseY, 0xFF233042);
        drawButton(graphics, px + 120, py + 21, 14, 12, Component.literal("+"), mouseX, mouseY, 0xFF233042);
        String gLabel = String.format(Locale.ROOT, "Gravity: %.2fg", targetG);
        graphics.drawCenteredString(this.font, gLabel, px + 69, py + 23, targetG > 1.05F ? 0xFFFFB84D : 0xFF7BE8FF);

        // Row 3: Quick gravity presets
        for (int i = 0; i < PRESETS.length; i++) {
            int bx = px + 4 + i * 33;
            boolean active = Math.abs(targetG - PRESETS[i]) < 0.02F;
            drawButton(graphics, bx, py + 36, 31, 11, Component.literal(PRESET_LABELS[i]), mouseX, mouseY, active ? 0xFF265C7A : 0xFF182433);
        }

        // Row 4: Radius / Volume inverse telemetry
        if (mode == GravityMode.APPROXIMATE_RADIUS) {
            drawButton(graphics, px + 4, py + 50, 14, 11, Component.literal("-"), mouseX, mouseY, 0xFF233042);
            drawButton(graphics, px + 120, py + 50, 14, 11, Component.literal("+"), mouseX, mouseY, 0xFF233042);
            String rLabel = String.format(Locale.ROOT, "R: %.1f / %.1f m", this.menu.activeRadius, maxRadius);
            graphics.drawCenteredString(this.font, rLabel, px + 69, py + 52, 0xFFCFEAFF);
        } else {
            String vLabel = this.menu.floodFillSealed
                    ? String.format(Locale.ROOT, "Sealed: %d / %d blk", this.menu.activeVolume, maxVolume)
                    : String.format(Locale.ROOT, "Unsealed (max %d)", maxVolume);
            graphics.drawCenteredString(this.font, vLabel, px + 69, py + 52, this.menu.floodFillSealed ? 0xFF7BFFB3 : 0xFFFF7A7A);
        }

        // Bottom power line
        String costLine = String.format(Locale.ROOT, "%d gJ/t", this.menu.energyCost);
        graphics.drawCenteredString(this.font, costLine, px + 69, py + 62, 0xFF8FAAC4);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, Component label, int mouseX, int mouseY, int baseColor) {
        boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int fill = hovered ? (baseColor | 0x00181818) : baseColor;
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.renderOutline(x, y, w, h, hovered ? 0xFF8CE6FF : 0xFF426485);
        graphics.drawCenteredString(this.font, label, x + w / 2, y + (h - 8) / 2, 0xFFEBF7FF);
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

            // Mode toggle
            if (inBox(mouseX, mouseY, px + 4, py + 4, 86, 13)) {
                sendUpdate(mode.next().id(), targetG, reqRadius, preview);
                return true;
            }
            // Preview toggle
            if (inBox(mouseX, mouseY, px + 94, py + 4, 40, 13)) {
                sendUpdate(mode.id(), targetG, reqRadius, !preview);
                return true;
            }
            // Gravity - / +
            float gStep = Screen.hasShiftDown() ? 0.02F : 0.10F;
            if (inBox(mouseX, mouseY, px + 4, py + 21, 14, 12)) {
                float nextG = GravityFieldEntry.clampGravity(targetG - gStep);
                sendUpdate(mode.id(), nextG, Math.min(reqRadius, GravityFieldEntry.computeMaxRadius(nextG)), preview);
                return true;
            }
            if (inBox(mouseX, mouseY, px + 120, py + 21, 14, 12)) {
                float nextG = GravityFieldEntry.clampGravity(targetG + gStep);
                sendUpdate(mode.id(), nextG, Math.min(reqRadius, GravityFieldEntry.computeMaxRadius(nextG)), preview);
                return true;
            }
            // Presets
            for (int i = 0; i < PRESETS.length; i++) {
                int bx = px + 4 + i * 33;
                if (inBox(mouseX, mouseY, bx, py + 36, 31, 11)) {
                    float nextG = PRESETS[i];
                    sendUpdate(mode.id(), nextG, GravityFieldEntry.computeMaxRadius(nextG), preview);
                    return true;
                }
            }
            // Radius - / + (only in approximate radius mode)
            if (mode == GravityMode.APPROXIMATE_RADIUS) {
                float rStep = Screen.hasShiftDown() ? 1.0F : 2.0F;
                float maxR = GravityFieldEntry.computeMaxRadius(targetG);
                if (inBox(mouseX, mouseY, px + 4, py + 50, 14, 11)) {
                    sendUpdate(mode.id(), targetG, Mth.clamp(reqRadius - rStep, GravityFieldEntry.MIN_RADIUS, maxR), preview);
                    return true;
                }
                if (inBox(mouseX, mouseY, px + 120, py + 50, 14, 11)) {
                    sendUpdate(mode.id(), targetG, Mth.clamp(reqRadius + rStep, GravityFieldEntry.MIN_RADIUS, maxR), preview);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void sendUpdate(byte modeId, float targetG, float requestedRadius, boolean previewVisible) {
        ClientPlayNetworking.send(new GravityNormalizerConfigPayload(this.menu.blockPos, modeId, targetG, requestedRadius, previewVisible));
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
