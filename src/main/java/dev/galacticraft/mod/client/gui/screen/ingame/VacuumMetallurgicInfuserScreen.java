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
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import dev.galacticraft.mod.screen.VacuumMetallurgicInfuserMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Vacuum Metallurgic Infuser featuring a scissor-clipped
 * infusion buffer gauge, vacuum alloying progress beam, exact conduits, and live agent telemetry.
 */
@Environment(EnvType.CLIENT)
public class VacuumMetallurgicInfuserScreen extends GCMachineScreen<VacuumMetallurgicInfuserBlockEntity, VacuumMetallurgicInfuserMenu> {
    public VacuumMetallurgicInfuserScreen(VacuumMetallurgicInfuserMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 20;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == VacuumMetallurgicInfuserBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == VacuumMetallurgicInfuserBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int amount = this.menu.getInfusionAmount();
        int typeId = this.menu.getInfusionTypeId();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        boolean active = progress > 0;

        int agentCol = switch (typeId) {
            case 1 -> 0xFF5CE1E6; // Carbon/Diamond
            case 2 -> 0xFFFF8844; // Magnesium/Alloy
            case 3 -> 0xFF9B8CFF; // Titanium/Exotic
            default -> GCGuiTheme.AMBER;
        };
        String agentName = switch (typeId) {
            case 1 -> "Carbon";
            case 2 -> "Alloy";
            case 3 -> "Exotic";
            default -> "Empty";
        };

        // Scissor-clipped vertical infusion buffer gauge between Agent Slot (34) and Base Slot (74)
        int tankX = this.leftPos + 56;
        int tankY = this.topPos + 24;
        int tankW = 12;
        int tankH = 44;
        GCGuiTheme.drawOledPanel(graphics, tankX - 1, tankY - 1, tankW + 2, tankH + 2, amount > 0 ? agentCol : GCGuiTheme.OLED_BORDER, false);
        if (amount > 0) {
            int fillH = Mth.clamp(Math.round((float) amount / (float) VacuumMetallurgicInfuserBlockEntity.MAX_INFUSION * tankH), 1, tankH);
            graphics.enableScissor(tankX, tankY, tankX + tankW, tankY + tankH);
            graphics.fill(tankX, tankY + tankH - fillH, tankX + tankW, tankY + tankH, agentCol);
            graphics.fill(tankX, tankY + tankH - fillH, tankX + tankW, tankY + tankH - fillH + 1, 0x88FFFFFF);
            graphics.disableScissor();
        }

        // Exact conduits connecting slots & infusion chamber
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 48, 9, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 51, this.topPos + 48, 5, agentCol, amount > 0, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 69, this.topPos + 48, 4, agentCol, active, animSeconds, false);

        // Progress OLED bar between Base Slot (91) and Output Slot (135)
        int barX = this.leftPos + 96;
        int barY = this.topPos + 45;
        int barW = 34;
        int barH = 10;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, false);
        int fill = Mth.clamp(Math.round((float) progress / (float) maxProgress * barW), 0, barW);
        if (fill > 0) {
            graphics.enableScissor(barX, barY, barX + barW, barY + barH);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, GCGuiTheme.AMBER_HOT, 0xFFE66A14);
            graphics.disableScissor();
        }
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 131, this.topPos + 48, 4, GCGuiTheme.EMERALD, active, animSeconds, false);

        // Bottom OLED Telemetry Strip
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 32, this.topPos + 74, 134, 28, GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(agentName + ": " + amount + "/" + VacuumMetallurgicInfuserBlockEntity.MAX_INFUSION + " mB"),
                this.leftPos + 38, this.topPos + 79, amount > 0 ? agentCol : GCGuiTheme.TEXT_MUTED, 0.78F, 0, 122);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal("VACUUM ALLOYING  •  60 gJ/t"),
                this.leftPos + 38, this.topPos + 90, GCGuiTheme.TEXT_MUTED, 0.72F, 0, 122);
    }
}
