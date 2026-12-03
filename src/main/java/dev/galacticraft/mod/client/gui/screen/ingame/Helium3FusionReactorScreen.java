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
import dev.galacticraft.mod.content.block.entity.machine.Helium3FusionReactorBlockEntity;
import dev.galacticraft.mod.screen.Helium3FusionReactorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Helium-3 Fusion Reactor preserving all 6 real slots,
 * 2 cryo/deuterium tanks, multiblock torus validation, MHD plasma temperature, magnetic field
 * Tesla telemetry, cell synthesis bar, and burn readout inside the unified NASA/SpaceX HUD.
 */
@Environment(EnvType.CLIENT)
public class Helium3FusionReactorScreen extends GCMachineScreen<Helium3FusionReactorBlockEntity, Helium3FusionReactorMenu> {
    public Helium3FusionReactorScreen(Helium3FusionReactorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 20;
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
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int blocks = this.menu.getValidStructureBlocks();
        boolean formed = this.menu.isMultiblockFormed();
        int tempMk = this.menu.getPlasmaTempMk();
        boolean cryo = this.menu.isCryoCooled();
        int rate = this.menu.getActiveGenerationRate();
        boolean burning = this.menu.getBurnTime() > 0;

        // Exact conduits connecting tanks -> input slots -> MHD core -> output cell
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 70, this.topPos + 38, 11, GCGuiTheme.CYAN, burning || tempMk > 0, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 144, this.topPos + 41, 4, GCGuiTheme.EMERALD, burning, animSeconds, false);

        // Dark-OLED MHD Telemetry Core Panel
        int mhdX = this.leftPos + 100;
        int mhdY = this.topPos + 19;
        int border = cryo ? GCGuiTheme.CYAN : (formed ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawOledPanel(graphics, mhdX, mhdY, 44, 44, border, true);

        // Animated helical plasma indicator bar along top of MHD OLED
        if (burning || tempMk > 0) {
            int pulseX = mhdX + 3 + Math.floorMod(Math.round(animSeconds * 24.0F), 32);
            graphics.fill(pulseX, mhdY + 2, pulseX + 6, mhdY + 3, cryo ? GCGuiTheme.CYAN : GCGuiTheme.INDIGO);
        }

        int torusColor = formed ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL;
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(blocks + "/" + Helium3FusionReactorBlockEntity.REQUIRED_MULTIBLOCK_BLOCKS),
                mhdX + 4, mhdY + 6, torusColor, 0.85F, 0, 36);

        int tempColor = tempMk >= Helium3FusionReactorBlockEntity.IGNITION_TEMP_MK ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tempMk + "MK"), mhdX + 4, mhdY + 19, tempColor, 0.85F, 0, 36);

        String field = cryo ? "18.5T" : (formed ? "12.0T" : "0.0T");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(field), mhdX + 4, mhdY + 32, cryo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.85F, 0, 36);

        // Cell synthesis progress mini-bar under output cell slot
        int cellBarX = this.leftPos + 148;
        int cellBarY = this.topPos + 55;
        graphics.fill(cellBarX, cellBarY, cellBarX + 16, cellBarY + 4, GCGuiTheme.OLED_BG);
        int cellFill = Mth.clamp((int) ((float) this.menu.getCellSynthesisProgress() / (float) Helium3FusionReactorBlockEntity.CELL_SYNTHESIS_TICKS * 16), 0, 16);
        if (cellFill > 0) {
            graphics.fill(cellBarX, cellBarY, cellBarX + cellFill, cellBarY + 4, GCGuiTheme.EMERALD);
        }

        // MHD Plasma burn bar
        int barX = this.leftPos + 78;
        int barY = this.topPos + 71;
        int barW = 88;
        int barH = 7;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, GCGuiTheme.OLED_BORDER, false);
        if (burning) {
            int fill = Mth.clamp((int) ((float) this.menu.getBurnTime() / (float) Math.max(1, this.menu.getBurnDuration()) * barW), 1, barW);
            int topC = cryo ? 0xFF64F4FF : 0xFF7B8CFF;
            int botC = cryo ? 0xFF00A8CC : 0xFF3F51B5;
            graphics.enableScissor(barX, barY, barX + barW, barY + barH);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, topC, botC);
            graphics.disableScissor();
        } else if (tempMk > 0 && formed) {
            int fill = Mth.clamp((int) ((float) tempMk / (float) Helium3FusionReactorBlockEntity.IGNITION_TEMP_MK * barW), 1, barW);
            graphics.enableScissor(barX, barY, barX + barW, barY + barH);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, 0xFFFFCA58, 0xFFE65100);
            graphics.disableScissor();
        }

        // Power output OLED telemetry strip
        GCGuiTheme.drawOledPanel(graphics, barX - 1, this.topPos + 81, barW + 2, 13, GCGuiTheme.OLED_BORDER, false);
        String label;
        int textColor;
        if (!formed) {
            label = "BUILD 3x3x3";
            textColor = GCGuiTheme.CORAL;
        } else if (rate > 0) {
            label = rate + " gJ/t" + (cryo ? " <2K" : "");
            textColor = cryo ? GCGuiTheme.CYAN : GCGuiTheme.EMERALD;
        } else if (tempMk >= Helium3FusionReactorBlockEntity.IGNITION_TEMP_MK) {
            label = "CAPACITOR FULL";
            textColor = GCGuiTheme.EMERALD;
        } else if (tempMk > 0) {
            label = "IGNITING " + tempMk + "MK";
            textColor = GCGuiTheme.AMBER_HOT;
        } else {
            label = "MHD STANDBY";
            textColor = GCGuiTheme.TEXT_MUTED;
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), barX + barW / 2, this.topPos + 84, textColor, 0.78F, 1, barW - 4);

        // Gas tank pill badges (3He & D2)
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 30, this.topPos + 94, 20, 11, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 52, this.topPos + 94, 20, 11, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("3He"), this.leftPos + 40, this.topPos + 96, GCGuiTheme.CYAN, 0.75F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("D2"), this.leftPos + 62, this.topPos + 96, GCGuiTheme.INDIGO, 0.75F, 1, 18);
    }
}
