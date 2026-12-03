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
import dev.galacticraft.mod.content.block.entity.machine.CompositeAutoclaveBlockEntity;
import dev.galacticraft.mod.screen.CompositeAutoclaveMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Composite Autoclave featuring pressurized thermal curing
 * gauges, scissor-clipped temperature and bar meters, animated conduits, and curing stage readout.
 */
@Environment(EnvType.CLIENT)
public class CompositeAutoclaveScreen extends GCMachineScreen<CompositeAutoclaveBlockEntity, CompositeAutoclaveMenu> {
    public CompositeAutoclaveScreen(CompositeAutoclaveMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 20;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == CompositeAutoclaveBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == CompositeAutoclaveBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        int temp = this.menu.getTemperature();
        int targetTemp = Math.max(1, this.menu.getTargetTemperature());
        int bar = this.menu.getPressureBar();
        int targetBar = Math.max(1, this.menu.getTargetPressureBar());
        boolean curing = progress > 0;
        boolean heating = temp > 25 || bar > 1;

        // Exact edge-to-edge conduits: Cap (24) -> 2x2 Layup (37) and Layup (73) -> Progress -> Output (135)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 45, 13, GCGuiTheme.AMBER_HOT, heating || curing, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 73, this.topPos + 45, 9, GCGuiTheme.AMBER, curing, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 127, this.topPos + 45, 8, GCGuiTheme.EMERALD, curing, animSeconds, false);

        // Central curing progress OLED bar
        int barX = this.leftPos + 83;
        int barY = this.topPos + 42;
        int barW = 43;
        int barH = 10;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, curing ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, false);
        int fill = Mth.clamp(Math.round((float) progress / (float) maxProgress * barW), 0, barW);
        if (fill > 0) {
            graphics.enableScissor(barX, barY, barX + barW, barY + barH);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, GCGuiTheme.AMBER_HOT, 0xFFE65C1A);
            graphics.disableScissor();
        }

        // Bottom Dual Telemetry OLED (Temperature + Barometric Pressure + Curing Stage)
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 32, this.topPos + 68, 134, 34, heating ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        int tempCol = temp >= targetTemp ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(temp + "/" + targetTemp + "\u00B0C"), this.leftPos + 37, this.topPos + 72, tempCol, 0.75F, 0, 58);
        int tBarX = this.leftPos + 37;
        int tBarY = this.topPos + 82;
        graphics.fill(tBarX, tBarY, tBarX + 56, tBarY + 5, 0xFF0E1520);
        int tempFill = Mth.clamp(Math.round((float) temp / (float) targetTemp * 56.0F), 0, 56);
        if (tempFill > 0) {
            graphics.fillGradient(tBarX, tBarY, tBarX + tempFill, tBarY + 5, 0xFFFF9B38, 0xFFDE4E12);
        }

        int pCol = bar >= targetBar ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(bar + "/" + targetBar + " bar"), this.leftPos + 102, this.topPos + 72, pCol, 0.75F, 0, 58);
        int pBarX = this.leftPos + 102;
        int pBarY = this.topPos + 82;
        graphics.fill(pBarX, pBarY, pBarX + 56, pBarY + 5, 0xFF0E1520);
        int pressFill = Mth.clamp(Math.round((float) bar / (float) targetBar * 56.0F), 0, 56);
        if (pressFill > 0) {
            graphics.fillGradient(pBarX, pBarY, pBarX + pressFill, pBarY + 5, GCGuiTheme.CYAN, 0xFF1A78B8);
        }

        String stage = curing ? "CURING COMPOSITE" : (heating ? "PRESSURIZING CHAMBER" : "STANDBY");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(stage), this.leftPos + 99, this.topPos + 91, curing ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.72F, 1, 126);
    }
}
