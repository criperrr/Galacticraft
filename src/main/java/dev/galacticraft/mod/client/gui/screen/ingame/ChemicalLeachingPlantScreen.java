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
import dev.galacticraft.mod.content.block.entity.machine.ChemicalLeachingPlantBlockEntity;
import dev.galacticraft.mod.screen.ChemicalLeachingPlantMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Chemical Leaching Plant featuring acid bath conduits,
 * animated leaching vat progress bar, dual external output slots, and yield telemetry.
 */
@Environment(EnvType.CLIENT)
public class ChemicalLeachingPlantScreen extends GCMachineScreen<ChemicalLeachingPlantBlockEntity, ChemicalLeachingPlantMenu> {
    public ChemicalLeachingPlantScreen(ChemicalLeachingPlantMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 20;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == ChemicalLeachingPlantBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == ChemicalLeachingPlantBlockEntity.PRIMARY_OUTPUT_SLOT || slot.index == ChemicalLeachingPlantBlockEntity.BYPRODUCT_OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        boolean active = progress > 0;

        // Connected acid & extraction conduits: Acid Tank (48) -> Ore Vat (65) -> Progress -> Dual Outputs (127)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 48, this.topPos + 48, 17, 0xFFA6F548, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 83, this.topPos + 48, 6, 0xFFA6F548, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 121, this.topPos + 36, 6, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 121, this.topPos + 60, 6, GCGuiTheme.EMERALD, active, animSeconds, false);

        // Central Acid Leaching Progress OLED
        int barX = this.leftPos + 90;
        int barY = this.topPos + 45;
        int barW = 30;
        int barH = 10;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, active ? 0xFFA6F548 : GCGuiTheme.OLED_BORDER, false);
        int fill = Mth.clamp(Math.round((float) progress / (float) maxProgress * barW), 0, barW);
        if (fill > 0) {
            graphics.enableScissor(barX, barY, barX + barW, barY + barH);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, 0xFFA6F548, 0xFF3E8E1E);
            graphics.disableScissor();
        }

        // Acid pill & bottom telemetry OLED
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 29, this.topPos + 93, 22, 11, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACID"), this.leftPos + 40, this.topPos + 95, 0xFFA6F548, 0.72F, 1, 20);

        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 56, this.topPos + 74, 110, 29, active ? 0xFF66CC33 : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("LEACHING VAT  •  2x-3x YIELD"), this.leftPos + 111, this.topPos + 79, active ? 0xFFA6F548 : GCGuiTheme.TEXT_MUTED, 0.72F, 1, 102);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("pH 1.4  •  90 gJ/t"), this.leftPos + 111, this.topPos + 90, GCGuiTheme.TEXT_MUTED, 0.72F, 1, 102);
    }
}
