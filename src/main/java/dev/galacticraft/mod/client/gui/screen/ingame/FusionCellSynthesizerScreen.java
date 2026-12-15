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
import dev.galacticraft.mod.content.block.entity.machine.FusionCellSynthesizerBlockEntity;
import dev.galacticraft.mod.screen.FusionCellSynthesizerMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Aerospace Cryo-Magnetic Cell Fabrication console for the Fusion Cell Synthesizer.
 * Renders a bespoke 3-channel injector schematic, vertical magnetic containment cylinder,
 * live channel LEDs, and segmented seal bar — visually distinct from the Tokamak reactor.
 */
@Environment(EnvType.CLIENT)
public class FusionCellSynthesizerScreen extends GCMachineScreen<FusionCellSynthesizerBlockEntity, FusionCellSynthesizerMenu> {
    private static final int OLED_X = 64;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 124;
    private static final int OLED_H = 84;

    public FusionCellSynthesizerScreen(FusionCellSynthesizerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == FusionCellSynthesizerBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == FusionCellSynthesizerBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    private boolean hasSlotItem(int slotIndex) {
        return slotIndex >= 0 && slotIndex < this.menu.slots.size() && this.menu.slots.get(slotIndex).hasItem();
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        boolean active = progress > 0;
        boolean alert = this.isMachineAlert();
        float pct = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);

        boolean ch1Loaded = this.hasSlotItem(FusionCellSynthesizerBlockEntity.INPUT_SLOT_0);
        boolean ch2Loaded = this.hasSlotItem(FusionCellSynthesizerBlockEntity.INPUT_SLOT_1);
        boolean ch3Loaded = this.hasSlotItem(FusionCellSynthesizerBlockEntity.INPUT_SLOT_2);

        // Input manifold conduits (50 -> 64) and output extraction conduit (188 -> 200)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 50, this.topPos + 34, 14, GCGuiTheme.CYAN, active && ch1Loaded, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 50, this.topPos + 56, 14, GCGuiTheme.AMBER_HOT, active && ch2Loaded, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 50, this.topPos + 78, 14, GCGuiTheme.EMERALD, active && ch3Loaded, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 56, 12, GCGuiTheme.EMERALD, active, animSeconds, false);

        // Dark-OLED Cryo-Magnetic Cell Fabrication Viewport
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int border = alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, border, true);

        // Subtle blueprint grid lines inside the fabrication chamber
        for (int gx = bx + 12; gx < bx + OLED_W - 4; gx += 16) {
            graphics.fill(gx, by + 3, gx + 1, by + 60, 0x16244A58);
        }
        for (int gy = by + 12; gy < by + 60; gy += 16) {
            graphics.fill(bx + 3, gy, bx + OLED_W - 3, gy + 1, 0x16244A58);
        }

        // Left 3-Channel Injector Bus (CH1 / CH2 / CH3 -> central vertical containment cylinder)
        int cellLeft = bx + 45;
        int cellTop = by + 8;
        int cellW = 30;
        int cellH = 48;
        int[] chY = {by + 14, by + 32, by + 50};
        boolean[] chOn = {ch1Loaded, ch2Loaded, ch3Loaded};
        int[] chColors = {GCGuiTheme.CYAN, GCGuiTheme.AMBER_HOT, GCGuiTheme.EMERALD};
        String[] chLabels = {"C1", "C2", "C3"};
        for (int i = 0; i < 3; i++) {
            int y = chY[i];
            int ledCol = chOn[i] ? chColors[i] : 0xFF283645;
            // Status LED + channel tag
            graphics.fill(bx + 5, y - 2, bx + 9, y + 2, ledCol);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(chLabels[i]), bx + 12, y - 3, chOn[i] ? chColors[i] : GCGuiTheme.TEXT_MUTED, 0.58F, 0, 14);
            // Horizontal injector trace to cell wall
            int traceCol = (active && chOn[i]) ? chColors[i] : (chOn[i] ? 0x664A6A7A : 0xFF1D2B38);
            graphics.fill(bx + 24, y, cellLeft - 3, y + 1, traceCol);
            // Animated laser/fuel pulse traveling along trace
            if (active && chOn[i]) {
                int span = (cellLeft - 3) - (bx + 24);
                int pulseOffset = Math.floorMod(Math.round((animSeconds * 26.0F) + i * 7), Math.max(1, span - 3));
                graphics.fill(bx + 24 + pulseOffset, y - 1, bx + 27 + pulseOffset, y + 2, 0xE6FFFFFF);
            }
        }

        // Center Cylindrical Magnetic Containment Cell Schematic
        // Outer magnetic clamp rails
        int railCol = active ? 0xFF2B6F6A : 0xFF263544;
        graphics.fill(cellLeft - 3, cellTop + 4, cellLeft - 1, cellTop + cellH - 4, railCol);
        graphics.fill(cellLeft + cellW + 1, cellTop + 4, cellLeft + cellW + 3, cellTop + cellH - 4, railCol);

        // Top & bottom titanium end-caps
        graphics.fill(cellLeft + 1, cellTop, cellLeft + cellW - 1, cellTop + 6, 0xFF3E4E60);
        graphics.fill(cellLeft + 3, cellTop + 1, cellLeft + cellW - 3, cellTop + 3, 0xFF6B8199);
        graphics.fill(cellLeft + 1, cellTop + cellH - 6, cellLeft + cellW - 1, cellTop + cellH, 0xFF3E4E60);
        graphics.fill(cellLeft + 3, cellTop + cellH - 3, cellLeft + cellW - 3, cellTop + cellH - 1, 0xFF232E3B);

        // Inner glass chamber cavity
        int cavityX = cellLeft + 3;
        int cavityY = cellTop + 6;
        int cavityW = cellW - 6;
        int cavityH = cellH - 12;
        graphics.fill(cavityX, cavityY, cavityX + cavityW, cavityY + cavityH, 0xFF0A141E);
        GCGuiTheme.drawOutline(graphics, cavityX - 1, cavityY, cavityW + 2, cavityH, active ? GCGuiTheme.EMERALD : 0xFF2E4358);

        // Rising plasma/superconducting fuel fill inside the cylinder
        if (active) {
            int fillH = Mth.clamp(Math.round(pct * cavityH), 2, cavityH);
            int fillTop = cavityY + cavityH - fillH;
            graphics.fillGradient(cavityX, fillTop, cavityX + cavityW, cavityY + cavityH, 0xFF5CF6D0, 0xFF0E7C6B);
            // Bright shimmering meniscus line at top of fill
            graphics.fill(cavityX, fillTop, cavityX + cavityW, fillTop + 1, 0xFFE8FFF8);

            // Animated rising energy bubbles inside the filled core
            for (int p = 0; p < 5; p++) {
                float phase = (animSeconds * 1.6F + p * 0.23F) % 1.0F;
                int px = cavityX + 3 + ((p * 5) % Math.max(1, cavityW - 6));
                int py = cavityY + cavityH - 2 - Math.round(phase * Math.max(1, fillH - 3));
                if (py >= fillTop + 1 && py < cavityY + cavityH - 1) {
                    graphics.fill(px, py, px + 2, py + 2, (p & 1) == 0 ? 0xD8FFFFFF : 0xC89EFFEA);
                }
            }

            // Twin magnetic containment lock-rings converging symmetrically around the chamber
            int ringSpan = Math.round((1.0F - pct) * 8.0F);
            int upperRingY = cavityY + cavityH / 2 - 4 - ringSpan;
            int lowerRingY = cavityY + cavityH / 2 + 3 + ringSpan;
            if (upperRingY >= cavityY && upperRingY < cavityY + cavityH) {
                graphics.fill(cellLeft - 2, upperRingY, cellLeft + cellW + 2, upperRingY + 1, GCGuiTheme.AMBER_HOT);
            }
            if (lowerRingY >= cavityY && lowerRingY < cavityY + cavityH) {
                graphics.fill(cellLeft - 2, lowerRingY, cellLeft + cellW + 2, lowerRingY + 1, GCGuiTheme.AMBER_HOT);
            }
        } else {
            // Standby empty-core reticle
            int midY = cavityY + cavityH / 2;
            graphics.fill(cavityX + 4, midY, cavityX + cavityW - 4, midY + 1, 0xFF1F3242);
        }

        // Right-side Cryo-Seal Telemetry Readout (bx+82 .. bx+120)
        int tx = bx + 83;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SEAL"), tx, by + 10, GCGuiTheme.TEXT_MUTED, 0.56F, 0, 36);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(Math.round(pct * 100.0F) + "%"), tx, by + 17, active ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.64F, 0, 36);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("FIELD"), tx, by + 28, GCGuiTheme.TEXT_MUTED, 0.56F, 0, 36);
        float tesla = active ? (12.0F + pct * 6.0F) : 0.0F;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(String.format("%.1fT", tesla)), tx, by + 35, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.62F, 0, 36);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("DRAW"), tx, by + 46, GCGuiTheme.TEXT_MUTED, 0.56F, 0, 36);
        String drawStr = active ? (this.menu.getEnergyPerTick() + "gJ") : "IDLE";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(drawStr), tx, by + 53, active ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.60F, 0, 36);

        // Segmented 14-cell LED synthesis progress bar below chamber
        int barX = bx + 6;
        int barY = by + 64;
        int segments = 14;
        int segW = 6;
        int segGap = 2;
        int litSegments = active ? Mth.clamp(Math.round(pct * segments), 1, segments) : 0;
        for (int s = 0; s < segments; s++) {
            int sx = barX + s * (segW + segGap);
            int segCol;
            if (s < litSegments) {
                segCol = s >= segments - 3 ? GCGuiTheme.AMBER_HOT : (s >= segments / 2 ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN);
            } else {
                segCol = 0xFF152230;
            }
            graphics.fill(sx, barY, sx + segW, barY + 5, segCol);
        }

        Component statusLine = active
                ? Component.translatable(Translations.Ui.FUSION_SYNTH_PROGRESS, Math.round(pct * 100.0F), this.menu.getEnergyPerTick())
                : Component.translatable(Translations.Ui.FUSION_SYNTH_STANDBY);
        int textColor = alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, statusLine, bx + OLED_W / 2, by + 73, textColor, 0.68F, 1, OLED_W - 8);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 209, this.topPos + 70, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
