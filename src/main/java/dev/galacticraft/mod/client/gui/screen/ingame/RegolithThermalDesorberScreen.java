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
import dev.galacticraft.mod.content.block.entity.machine.RegolithThermalDesorberBlockEntity;
import dev.galacticraft.mod.screen.RegolithThermalDesorberMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Regolith Thermal Desorber featuring kiln temperature
 * and vacuum telemetry OLEDs, desorption progress bar, and animated conduits into outputs and He-3 tank.
 */
@Environment(EnvType.CLIENT)
public class RegolithThermalDesorberScreen extends GCMachineScreen<RegolithThermalDesorberBlockEntity, RegolithThermalDesorberMenu> {
    public RegolithThermalDesorberScreen(RegolithThermalDesorberMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 20;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == RegolithThermalDesorberBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == RegolithThermalDesorberBlockEntity.BYPRODUCT_SLOT_1
                || slot.index == RegolithThermalDesorberBlockEntity.BYPRODUCT_SLOT_2
                || slot.index == RegolithThermalDesorberBlockEntity.CANISTER_OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        int temp = this.menu.getTemperature();
        int vac = this.menu.getVacuumPercent();
        boolean active = progress > 0;
        boolean hot = temp >= 600;

        // Connected conduits: Cap (24) -> Inputs (35), Inputs (53) -> Kiln OLED (56), OLED (104) -> Outputs (107), Outputs (125) -> He-3 Tank (148)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 42, 11, GCGuiTheme.AMBER_HOT, active || hot, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 125, this.topPos + 42, 23, GCGuiTheme.INDIGO, active, animSeconds, false);

        // Central Kiln Telemetry OLED (x=56..104, y=20..68)
        int bx = this.leftPos + 56;
        int by = this.topPos + 20;
        int bw = 48;
        int bh = 48;
        GCGuiTheme.drawOledPanel(graphics, bx, by, bw, bh, active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(temp + "\u00B0C"), bx + bw / 2, by + 4, hot ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.78F, 1, bw - 4);

        // Desorption progress bar inside OLED
        int barX = bx + 4;
        int barY = by + 16;
        int barW = bw - 8;
        graphics.fill(barX, barY, barX + barW, barY + 6, 0xFF0E1520);
        int fill = Mth.clamp(Math.round((float) progress / (float) maxProgress * barW), 0, barW);
        if (fill > 0) {
            graphics.fillGradient(barX, barY, barX + fill, barY + 6, GCGuiTheme.AMBER_HOT, 0xFFD96B16);
        }

        // Vacuum telemetry bar inside OLED
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("VAC " + vac + "%"), bx + bw / 2, by + 28, vac >= 80 ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.74F, 1, bw - 4);
        int vBarY = by + 38;
        graphics.fill(barX, vBarY, barX + barW, vBarY + 5, 0xFF0E1520);
        int vacFill = Mth.clamp(Math.round(vac / 100.0F * barW), 0, barW);
        if (vacFill > 0) {
            graphics.fillGradient(barX, vBarY, barX + vacFill, vBarY + 5, GCGuiTheme.CYAN, 0xFF1A78B8);
        }

        // Bottom status strip + He-3 tank pill
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 34, this.topPos + 74, 108, 28, GCGuiTheme.OLED_BORDER, false);
        String stage = active ? "DESORBING REGOLITH" : (hot ? "VACUUM READY" : "KILN STANDBY");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(stage), this.leftPos + 88, this.topPos + 81, active ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.75F, 1, 100);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("THERMAL VACUUM KILN"), this.leftPos + 88, this.topPos + 92, GCGuiTheme.TEXT_MUTED, 0.68F, 1, 100);

        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 146, this.topPos + 93, 20, 11, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("He3"), this.leftPos + 156, this.topPos + 95, GCGuiTheme.INDIGO, 0.72F, 1, 18);
    }
}
