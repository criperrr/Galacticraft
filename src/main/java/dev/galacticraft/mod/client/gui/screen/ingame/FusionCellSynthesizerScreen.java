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
 * Aerospace containment console for the Fusion Cell Synthesizer.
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

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        boolean active = progress > 0;
        boolean alert = this.isMachineAlert();
        float pct = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);

        // Input manifold conduits (50 -> 64) and output conduit (188 -> 200)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 50, this.topPos + 34, 14, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 50, this.topPos + 56, 14, GCGuiTheme.INDIGO, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 50, this.topPos + 78, 14, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 56, 12, GCGuiTheme.EMERALD, active, animSeconds, false);

        // Dark-OLED Magnetic Confinement Viewport
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int border = alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, border, true);

        // Centered Tokamak containment visual
        int sx = bx + 14;
        int sy = by + 2;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.FUSION, sx, sy, 96, 60);

        if (active) {
            float cx = sx + 48.0F;
            float cy = sy + 30.0F;
            for (int step = 0; step < 32; step++) {
                float theta = (step / 32.0F) * Mth.TWO_PI + animSeconds * 6.0F;
                float radiusX = 22.0F - pct * 6.0F;
                float radiusY = 13.0F - pct * 3.5F;
                int px = Math.round(cx + Mth.cos(theta) * radiusX);
                int py = Math.round(cy + Mth.sin(theta) * radiusY);
                int col = (step & 1) == 0 ? 0xE638D9F5 : 0xD8B696FF;
                graphics.fill(px, py, px + 2, py + 2, col);
            }
        }

        // Synthesis progress bar below visual
        int barX = bx + 6;
        int barY = by + 65;
        int barW = OLED_W - 12;
        int barH = 5;
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF101824);
        GCGuiTheme.drawOutline(graphics, barX - 1, barY - 1, barW + 2, barH + 2, 0xFF283B54);
        if (active) {
            int fill = Mth.clamp(Math.round(pct * barW), 1, barW);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, 0xFF64F4FF, 0xFF7B8CFF);
        }

        Component statusLine = active
                ? Component.translatable(Translations.Ui.FUSION_SYNTH_PROGRESS, Math.round(pct * 100.0F), this.menu.getEnergyPerTick())
                : Component.translatable(Translations.Ui.FUSION_SYNTH_STANDBY);
        int textColor = alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, statusLine, bx + OLED_W / 2, by + 73, textColor, 0.68F, 1, OLED_W - 8);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 209, this.topPos + 70, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
