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
import dev.galacticraft.mod.content.block.entity.machine.CompressorBlockEntity;
import dev.galacticraft.mod.screen.CompressorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import static dev.galacticraft.mod.Constant.Compressor.*;

/**
 * Modernized aerospace screen for the Fuel-Fired Compressor featuring a recessed Dark-OLED
 * hydraulic forging ram, volumetric firebox flame, and animated conduit into the output slot.
 */
@Environment(EnvType.CLIENT)
public class CompressorScreen extends GCMachineScreen<CompressorBlockEntity, CompressorMenu> {
    public CompressorScreen(CompressorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == CompressorBlockEntity.FUEL_SLOT) {
            return GCGuiTheme.SlotRole.FUEL;
        }
        if (slot.index == CompressorBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int fuelLength = this.menu.getFuelLength();
        boolean burning = fuelLength > 0;
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        // Recessed OLED press telemetry panel between 3x3 crafting grid (x=71) and Output (x=142)
        int bx = this.leftPos + 76;
        int by = this.topPos + 20;
        int bw = 60;
        int bh = 36;
        GCGuiTheme.drawOledPanel(graphics, bx, by, bw, bh, active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        // Hydraulic forging press animation inside OLED
        int ramStroke = active ? Math.round(Math.abs(Mth.sin(animSeconds * 6.5F)) * 6.0F) : 0;
        graphics.fill(bx + 18, by + 4, bx + 42, by + 8 + ramStroke, 0xFF6B7F9E);
        graphics.fill(bx + 20, by + 7 + ramStroke, bx + 40, by + 9 + ramStroke, active ? GCGuiTheme.AMBER_HOT : 0xFF3E4C61);
        graphics.fill(bx + 16, by + 20, bx + 44, by + 24, 0xFF344156);

        // Progress bar at bottom of OLED
        int barX = bx + 5;
        int barY = by + 28;
        int barW = bw - 10;
        graphics.fill(barX, barY, barX + barW, barY + 4, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 4, GCGuiTheme.AMBER_HOT, GCGuiTheme.AMBER);
        }

        // Exact edge-to-edge conduits: Grid (71) -> OLED (76) and OLED (136) -> Output (142)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 71, this.topPos + 36, 5, GCGuiTheme.AMBER, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 136, this.topPos + 42, 6, GCGuiTheme.EMERALD, active, animSeconds, false);

        // Volumetric combustion flame gauge above FUEL_SLOT
        int fx = this.leftPos + FUEL_X + 1;
        int fy = this.topPos + FUEL_Y - 14;
        graphics.fill(fx, fy, fx + 14, fy + 12, GCGuiTheme.OLED_BG);
        GCGuiTheme.drawOutline(graphics, fx, fy, 14, 12, burning ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER);
        if (burning) {
            float fuelRatio = Mth.clamp(1.0F - (float) this.menu.getFuelTime() / (float) fuelLength, 0.1F, 1.0F);
            int fH = Math.max(2, Math.round(10.0F * fuelRatio));
            graphics.fill(fx + 2, fy + 11 - fH, fx + 12, fy + 11, 0xFFDE4E12);
            graphics.fill(fx + 4, fy + 11 - Math.max(1, fH - 2), fx + 10, fy + 11, 0xFFFFD866);
        }
    }
}
