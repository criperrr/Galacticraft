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

import dev.galacticraft.machinelib.api.menu.RecipeMachineMenu;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.ElectricCompressorBlockEntity;
import dev.galacticraft.mod.recipe.CompressingRecipe;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingInput;

/**
 * Modernized aerospace screen for the Electric Compressor featuring twin-servo hydraulic rams,
 * recessed Dark-OLED forging press readout, and animated conduits into both output slots.
 */
@Environment(EnvType.CLIENT)
public class ElectricCompressorScreen extends GCMachineScreen<ElectricCompressorBlockEntity, RecipeMachineMenu<CraftingInput, CompressingRecipe, ElectricCompressorBlockEntity>> {
    public ElectricCompressorScreen(RecipeMachineMenu<CraftingInput, CompressingRecipe, ElectricCompressorBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.capacitorX = 8;
        this.capacitorY = 17;
        this.capacitorHeight = 42;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == ElectricCompressorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index >= ElectricCompressorBlockEntity.OUTPUT_SLOTS && slot.index < ElectricCompressorBlockEntity.OUTPUT_SLOTS + ElectricCompressorBlockEntity.OUTPUT_LENGTH) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        // Recessed OLED press monitor between 3x3 grid (x=84) and dual output slots (x=147)
        int bx = this.leftPos + 89;
        int by = this.topPos + 20;
        int bw = 52;
        int bh = 46;
        GCGuiTheme.drawOledPanel(graphics, bx, by, bw, bh, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        int ramStroke = active ? Math.round(Math.abs(Mth.sin(animSeconds * 7.5F)) * 7.0F) : 0;
        graphics.fill(bx + 12, by + 5, bx + 40, by + 10 + ramStroke, 0xFF6B7F9E);
        graphics.fill(bx + 14, by + 9 + ramStroke, bx + 38, by + 11 + ramStroke, active ? GCGuiTheme.CYAN : 0xFF3E4C61);
        graphics.fill(bx + 10, by + 23, bx + 42, by + 27, 0xFF344156);

        // Progress gauge + percentage readout
        int barX = bx + 4;
        int barY = by + 31;
        int barW = bw - 8;
        graphics.fill(barX, barY, barX + barW, barY + 4, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 4, GCGuiTheme.CYAN, GCGuiTheme.EMERALD);
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(Math.round(ratio * 100.0F) + "%"),
                bx + bw / 2, by + 37, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.72F, 1, bw - 6);

        // Exact edge-to-edge conduits: Grid -> OLED -> Dual Outputs
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 84, this.topPos + 41, 5, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 141, this.topPos + 28, 6, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 141, this.topPos + 54, 6, GCGuiTheme.EMERALD, active, animSeconds, false);
    }
}
