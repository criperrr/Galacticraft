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
import dev.galacticraft.mod.content.block.entity.machine.Helium3FusionReactorBlockEntity;
import dev.galacticraft.mod.screen.Helium3FusionReactorMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Helium-3 Fusion Reactor featuring the 1:1 uncropped
 * Tokamak torus sprite, helical MHD plasma animation, dual analog gauges, mounted injector
 * coil/cryo slots, live telemetry column, and external synthesized cell output port.
 */
@Environment(EnvType.CLIENT)
public class Helium3FusionReactorScreen extends GCMachineScreen<Helium3FusionReactorBlockEntity, Helium3FusionReactorMenu> {
    private static final int OLED_X = 64;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 134;
    private static final int OLED_H = 94;

    public Helium3FusionReactorScreen(Helium3FusionReactorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 204;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == Helium3FusionReactorBlockEntity.IGNITION_CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == Helium3FusionReactorBlockEntity.OUTPUT_CELL_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (slot.index == Helium3FusionReactorBlockEntity.CRYO_COOLANT_SLOT || slot.index == Helium3FusionReactorBlockEntity.COIL_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == Helium3FusionReactorBlockEntity.COIL_SLOT
                || slot.index == Helium3FusionReactorBlockEntity.CRYO_COOLANT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int blocks = this.menu.getValidStructureBlocks();
        boolean formed = this.menu.isMultiblockFormed();
        int tempMk = this.menu.getPlasmaTempMk();
        boolean cryo = this.menu.isCryoCooled();
        int rate = this.menu.getActiveGenerationRate();
        boolean burning = this.menu.getBurnTime() > 0;
        boolean plasmaOn = burning || tempMk > 0;

        // Exact edge-to-edge conduits: Input tanks (60) -> Tokamak OLED (64), OLED (198) -> Output Cell (204)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 60, this.topPos + 44, 4, GCGuiTheme.CYAN, plasmaOn, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 6, GCGuiTheme.EMERALD, burning, animSeconds, false);

        // Dark-OLED Tokamak Core Viewport
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int border = !formed ? GCGuiTheme.CORAL : (cryo ? GCGuiTheme.CYAN : (burning ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER));
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, border, true);

        // 1:1 uncropped 96x72 Tokamak sprite (left manifold bay bx+4..22 holds CRYO & COIL mounted slots cleanly)
        int sx = bx + 20;
        int sy = by + 2;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.FUSION, sx, sy, 96, 72);

        // Animated helical MHD plasma torus strands inside the Tokamak chamber
        if (plasmaOn) {
            float pcx = sx + 48.0F;
            float pcy = sy + 36.0F;
            int glowCol = cryo ? 0x8038D9F5 : 0x809B8CFF;
            for (int step = 0; step < 36; step++) {
                float theta = (step / 36.0F) * Mth.TWO_PI;
                int gx0 = Math.round(pcx + Mth.cos(theta) * 24.0F);
                int gy0 = Math.round(pcy + Mth.sin(theta) * 16.5F);
                graphics.fill(gx0 - 1, gy0 - 1, gx0 + 2, gy0 + 2, glowCol);
            }
            for (int strand = 0; strand < 2; strand++) {
                int sCol = strand == 0 ? 0xE6FFFFFF : 0xDCB696FF;
                for (int step = 0; step < 40; step++) {
                    float theta = (step / 40.0F) * Mth.TWO_PI;
                    float twist = Mth.sin(theta * 6.0F - animSeconds * 11.0F + strand * Mth.PI) * 2.5F;
                    int px = Math.round(pcx + (24.0F + twist) * Mth.cos(theta));
                    int py = Math.round(pcy + (16.5F + twist * 0.7F) * Mth.sin(theta));
                    graphics.fill(px, py, px + 2, py + 1, sCol);
                }
            }
        }

        // Dual analog toroidal field dial needles
        GCGuiTheme.drawDialNeedle(graphics, sx + 14.0F, sy + 57.0F, 3.2F, plasmaOn ? (-0.7F + Mth.sin(animSeconds * 5.0F) * 0.14F) : -2.4F, GCGuiTheme.CYAN);
        GCGuiTheme.drawDialNeedle(graphics, sx + 82.0F, sy + 57.0F, 3.2F, plasmaOn ? (-0.4F + Mth.cos(animSeconds * 4.0F) * 0.18F) : -2.4F, GCGuiTheme.INDIGO);

        // Compact right-side live MHD telemetry column inside OLED (bx+117 .. bx+133)
        int tx = bx + 117;
        int torusCol = formed ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(blocks + "/" + Helium3FusionReactorBlockEntity.REQUIRED_MULTIBLOCK_BLOCKS), tx, by + 8, torusCol, 0.56F, 0, 16);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tempMk + "MK"), tx, by + 24, tempMk >= Helium3FusionReactorBlockEntity.IGNITION_TEMP_MK ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.56F, 0, 16);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(cryo ? "18T" : (formed ? "12T" : "0T")), tx, by + 40, cryo ? 0xFF9BE8FF : GCGuiTheme.TEXT_MUTED, 0.58F, 0, 16);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(rate > 0 ? "ON" : "OFF"), tx, by + 56, rate > 0 ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.58F, 0, 16);

        // Plasma burn / ignition progress bar + live status strictly below the 72px sprite
        int barX = bx + 4;
        int barY = by + 76;
        int barW = OLED_W - 8;
        int barH = 5;
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF101824);
        GCGuiTheme.drawOutline(graphics, barX - 1, barY - 1, barW + 2, barH + 2, 0xFF283B54);
        if (burning) {
            int fill = Mth.clamp((int) ((float) this.menu.getBurnTime() / (float) Math.max(1, this.menu.getBurnDuration()) * barW), 1, barW);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, cryo ? 0xFF64F4FF : 0xFF7B8CFF, cryo ? 0xFF00A8CC : 0xFF3F51B5);
        } else if (tempMk > 0 && formed) {
            int fill = Mth.clamp((int) ((float) tempMk / (float) Helium3FusionReactorBlockEntity.IGNITION_TEMP_MK * barW), 1, barW);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, 0xFFFFCA58, 0xFFE65100);
        }

        String label;
        int textColor;
        if (!formed) {
            label = "BUILD 3x3x3 TORUS";
            textColor = GCGuiTheme.CORAL;
        } else if (rate > 0) {
            label = "+" + rate + " gJ/t" + (cryo ? " • <2K CRIO" : " • MHD");
            textColor = cryo ? GCGuiTheme.CYAN : GCGuiTheme.EMERALD;
        } else if (tempMk >= Helium3FusionReactorBlockEntity.IGNITION_TEMP_MK) {
            label = "CAPACITOR FULL";
            textColor = GCGuiTheme.EMERALD;
        } else if (tempMk > 0) {
            label = "IGNITING " + tempMk + " MK";
            textColor = GCGuiTheme.AMBER_HOT;
        } else {
            label = "MHD STANDBY";
            textColor = GCGuiTheme.TEXT_MUTED;
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), bx + OLED_W / 2, by + 84, textColor, 0.70F, 1, OLED_W - 8);

        // Cell synthesis progress mini-bar & OUT label under right-corner output slot (203, 48)
        int cellBarX = this.leftPos + 203;
        int cellBarY = this.topPos + 67;
        graphics.fill(cellBarX, cellBarY, cellBarX + 16, cellBarY + 4, GCGuiTheme.OLED_BG);
        int cellFill = Mth.clamp((int) ((float) this.menu.getCellSynthesisProgress() / (float) Helium3FusionReactorBlockEntity.CELL_SYNTHESIS_TICKS * 16), 0, 16);
        if (cellFill > 0) {
            graphics.fill(cellBarX, cellBarY, cellBarX + cellFill, cellBarY + 4, GCGuiTheme.EMERALD);
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 211, this.topPos + 74, GCGuiTheme.EMERALD, 0.68F, 1, 22);

        // Compact 3He & D2 badges under left tanks
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("3He"), this.leftPos + 32, this.topPos + 96, GCGuiTheme.CYAN, 0.68F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("D2"), this.leftPos + 52, this.topPos + 96, GCGuiTheme.INDIGO, 0.68F, 1, 18);
    }
}
