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
import dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity;
import dev.galacticraft.mod.screen.ElectrolyticSeparatorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Modernized aerospace screen for the Electrolytic Separator with Energy + Water (H2O) Input
 * Tank on the left, live PEM Electrolyzer Cell in the center, and LH2 / LOX / D2 Output Tanks
 * on the right connected by exact animated conduits.
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorScreen extends GCMachineScreen<ElectrolyticSeparatorBlockEntity, ElectrolyticSeparatorMenu> {
    public ElectrolyticSeparatorScreen(ElectrolyticSeparatorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == ElectrolyticSeparatorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == ElectrolyticSeparatorBlockEntity.WATER_BUCKET_SLOT || slot.index == ElectrolyticSeparatorBlockEntity.SOLID_ICE_SLOT) {
            return GCGuiTheme.SlotRole.INPUT;
        }
        return GCGuiTheme.SlotRole.OUTPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int amps = this.menu.getElectrodeAmps();
        int mv = this.menu.getCellVoltageMv();
        boolean active = amps > 0;

        // Exact edge-to-edge conduits: Left H2O Tank (46) -> PEM Cell (53) -> Right Output Tanks (104, 128, 152)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 46, this.topPos + 54, 7, 0xFF58B0FF, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 97, this.topPos + 54, 7, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 120, this.topPos + 54, 8, 0xFF5CC4FF, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 144, this.topPos + 54, 8, GCGuiTheme.INDIGO, active, animSeconds, false);

        // Live PEM Electrolysis Cell OLED Viewport (x=53..97, y=45..69)
        int cellX = this.leftPos + 53;
        int cellY = this.topPos + 45;
        int cellW = 44;
        int cellH = 24;
        GCGuiTheme.drawOledPanel(graphics, cellX, cellY, cellW, cellH, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        // Subtle electrolyte fluid glow at base of cell
        graphics.fill(cellX + 2, cellY + 12, cellX + cellW - 2, cellY + cellH - 2, active ? 0x552288CC : 0x33183A52);

        // Copper cathode (-) on left, platinum anode (+) on right
        int cathodeCol = active ? 0xFFE89B4C : 0xFF8C5B32;
        int anodeCol = active ? 0xFFDCEBFF : 0xFF74849A;
        graphics.fill(cellX + 6, cellY + 3, cellX + 9, cellY + cellH - 3, cathodeCol);
        graphics.fill(cellX + cellW - 9, cellY + 3, cellX + cellW - 6, cellY + cellH - 3, anodeCol);

        graphics.fill(cellX + 11, cellY + 5, cellX + 14, cellY + 6, 0xFF64E8FF);
        graphics.fill(cellX + cellW - 14, cellY + 5, cellX + cellW - 11, cellY + 6, 0xFFFF7A7A);
        graphics.fill(cellX + cellW - 13, cellY + 4, cellX + cellW - 12, cellY + 7, 0xFFFF7A7A);

        if (active) {
            int arcY = cellY + 12 + Math.round(Mth.sin(animSeconds * 14.0F) * 3.0F);
            graphics.fill(cellX + 9, arcY, cellX + cellW - 9, arcY + 1, 0xAA66F3FF);
            int sparkX = cellX + 11 + Math.floorMod(Math.round(animSeconds * 28.0F), Math.max(1, cellW - 24));
            graphics.fill(sparkX, arcY - 1, sparkX + 3, arcY + 2, 0xFFFFFFFF);

            for (int i = 0; i < 4; i++) {
                int rise = Math.floorMod(Math.round(animSeconds * 18.0F + i * 5), 16);
                int bxL = cellX + 10 + (i % 2) * 3;
                int byL = cellY + cellH - 3 - rise;
                graphics.fill(bxL, byL, bxL + 2, byL + 2, 0xFF9DF2FF);

                int bxR = cellX + cellW - 13 - (i % 2) * 3;
                int byR = cellY + cellH - 3 - ((rise + 7) % 16);
                graphics.fill(bxR, byR, bxR + 2, byR + 2, 0xFF56B8FF);
            }
        } else {
            for (int dy = 3; dy < cellH - 3; dy += 4) {
                graphics.fill(cellX + cellW / 2, cellY + dy, cellX + cellW / 2 + 1, cellY + dy + 2, 0xFF34445A);
            }
        }

        // Segmented glowing progress bar (x=52, y=74, w=46, h=6)
        int barX = this.leftPos + 52;
        int barY = this.topPos + 74;
        int barW = 46;
        int barH = 6;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, GCGuiTheme.OLED_BORDER, false);
        int fill = Mth.clamp((int) ((float) this.menu.getProgress() / (float) Math.max(1, this.menu.getMaxProgress()) * barW), 0, barW);
        if (fill > 0) {
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, 0xFF66F0FF, 0xFF238BE6);
            for (int sx = 6; sx < fill; sx += 6) {
                graphics.fill(barX + sx, barY, barX + sx + 1, barY + barH, 0x440D1824);
            }
        }

        String electricText = active ? String.format("%.2fV %dA", mv / 1000.0F, amps) : "STANDBY";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(electricText), this.leftPos + 75, this.topPos + 84, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.74F, 1, 48);

        if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.SOLID_ICE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ICE"), this.leftPos + 75, this.topPos + 28, 0xFF7FA6C4, 0.72F, 1, 16);
        }

        // Bottom obsidian OLED badge strip aligned directly under H2O (left) and LH2/LOX/D2 (right)
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 8, this.topPos + 97, 160, 12, GCGuiTheme.OLED_BORDER, false);
        int lcdY = this.topPos + 100;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("H2O"), this.leftPos + 38, lcdY, 0xFF58B0FF, 0.76F, 1, 20);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("2H2+O2"), this.leftPos + 75, lcdY, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.72F, 1, 36);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("LH2"), this.leftPos + 112, lcdY, 0xFFA4F2FF, 0.76F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("LOX"), this.leftPos + 136, lcdY, 0xFF5CC4FF, 0.76F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("D2"), this.leftPos + 160, lcdY, GCGuiTheme.INDIGO, 0.76F, 1, 16);

        // Hover tooltip strictly over the PEM cell viewport (never overlaps slots or REI progress bar)
        if (mouseIn(mouseX, mouseY, this.leftPos + 54, this.topPos + 46, 42, 22)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("PEM Cryogenic Electrolyzer").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("2 H2O -> 2 LH2 + LOX").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                    Component.literal("Dense Ice yields trace Deuterium (D2)").withStyle(ChatFormatting.BLUE).getVisualOrderText(),
                    Component.literal(String.format("Stack: %.2f V | %d A | 120 GJ/t", mv / 1000.0F, amps))
                            .withStyle(active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.SOLID_ICE_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 66, this.topPos + 23, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Cryo Ice Feedstock").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert Dense Ice, Blue Ice, Packed Ice, or Ice").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.WATER_BUCKET_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 29, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Water Input Slot").withStyle(ChatFormatting.BLUE).getVisualOrderText(),
                    Component.literal("Insert Water Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.LH2_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 103, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Liquid Hydrogen (LH2) Drain").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.LOX_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 127, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Liquid Oxygen (LOX) Drain").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.DEUTERIUM_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 151, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Deuterium Gas (D2) Drain").withStyle(ChatFormatting.BLUE).getVisualOrderText(),
                    Component.literal("Insert Empty Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }
}
