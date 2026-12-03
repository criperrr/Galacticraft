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
 * Modernized aerospace screen for the Electrolytic Separator featuring the 1:1 uncropped
 * Hoffmann electrolysis cell sprite, Water (H2O) input tank on the left, animated H2/O2 bubbles
 * on the copper cathode and platinum anode, and all 3 output gas tanks (LH2, LOX, D2) on the right.
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorScreen extends GCMachineScreen<ElectrolyticSeparatorBlockEntity, ElectrolyticSeparatorMenu> {
    private static final int OLED_X = 46;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 102;
    private static final int OLED_H = 76;

    public ElectrolyticSeparatorScreen(ElectrolyticSeparatorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 204;
        this.capacitorX = 5;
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

        // Pass 1: Behind-tank conduits: Left H2O Tank (41) -> Cell OLED (46) -> Right LH2 (156) / LOX (180) / D2 (204)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 41, this.topPos + 46, 5, 0xFF58B0FF, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 34, 8, 0xFFA4F2FF, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 46, 32, 0xFF5CC4FF, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 58, 56, GCGuiTheme.INDIGO, active, animSeconds, false);

        // Center Hoffmann Electrolysis Cell OLED
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 94x66 Hoffmann electrolysis cell sprite
        int sx = bx + 4;
        int sy = by + 2;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ELECTROLYZER, sx, sy, 94, 66);

        if (active) {
            graphics.fill(sx + 15, sy + 28, sx + 31, sy + 49, 0x482298E8);
            graphics.fill(sx + 63, sy + 28, sx + 79, sy + 49, 0x482298E8);
            for (int i = 0; i < 6; i++) {
                int bxL = sx + 16 + ((i * 3) % 13);
                int byL = sy + 47 - Math.floorMod(Math.round(animSeconds * 22.0F + i * 5), 30);
                graphics.fill(bxL, byL, bxL + 2, byL + 1, 0xFFD4FDFF);
            }
            for (int i = 0; i < 3; i++) {
                int bxR = sx + 64 + ((i * 5) % 13);
                int byR = sy + 47 - Math.floorMod(Math.round(animSeconds * 16.0F + i * 9), 30);
                graphics.fill(bxR, byR, bxR + 2, byR + 1, 0xFF5CD6FF);
            }
        }

        // Live amperage badge inside bridge + voltage readout below sprite
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(active ? (amps + "A") : "0A"), sx + 47, sy + 16, active ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.68F, 1, 22);
        String electricText = active ? String.format("%.2fV • 2H2 + O2", mv / 1000.0F) : "STANDBY • H2O -> H2+O2";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(electricText), bx + OLED_W / 2, by + 68, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.65F, 1, OLED_W - 6);

        // Progress bar beside SOLID_ICE_SLOT (44, 97) below OLED
        if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.SOLID_ICE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ICE"), this.leftPos + 52, this.topPos + 101, 0xFF7FA6C4, 0.68F, 1, 16);
        }
        int barX = this.leftPos + 66;
        int barY = this.topPos + 102;
        int barW = 78;
        int barH = 6;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, GCGuiTheme.OLED_BORDER, false);
        int fill = Mth.clamp((int) ((float) this.menu.getProgress() / (float) Math.max(1, this.menu.getMaxProgress()) * barW), 0, barW);
        if (fill > 0) {
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, 0xFF66F0FF, 0xFF238BE6);
        }

        // Clean tank labels under H2O (left) and LH2 / LOX / D2 (right)
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("H2O"), this.leftPos + 28, this.topPos + 97, 0xFF58B0FF, 0.70F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("LH2"), this.leftPos + 164, this.topPos + 97, 0xFFA4F2FF, 0.70F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("LOX"), this.leftPos + 188, this.topPos + 97, 0xFF5CC4FF, 0.70F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("D2"), this.leftPos + 212, this.topPos + 97, GCGuiTheme.INDIGO, 0.70F, 1, 18);

        if (mouseIn(mouseX, mouseY, bx, by, OLED_W, OLED_H)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("PEM Cryogenic Electrolyzer").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("2 H2O -> 2 LH2 + LOX").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                    Component.literal("Dense Ice yields trace Deuterium (D2)").withStyle(ChatFormatting.BLUE).getVisualOrderText(),
                    Component.literal(String.format("Stack: %.2f V | %d A | 120 GJ/t", mv / 1000.0F, amps))
                            .withStyle(active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.SOLID_ICE_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 43, this.topPos + 96, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Cryo Ice Feedstock").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert Dense Ice, Blue Ice, Packed Ice, or Ice").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.WATER_BUCKET_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 19, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Water Input Slot").withStyle(ChatFormatting.BLUE).getVisualOrderText(),
                    Component.literal("Insert Water Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.LH2_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 155, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Liquid Hydrogen (LH2) Drain").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.LOX_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 179, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Liquid Oxygen (LOX) Drain").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ElectrolyticSeparatorBlockEntity.DEUTERIUM_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 203, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Deuterium Gas (D2) Drain").withStyle(ChatFormatting.BLUE).getVisualOrderText(),
                    Component.literal("Insert Empty Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }
}
