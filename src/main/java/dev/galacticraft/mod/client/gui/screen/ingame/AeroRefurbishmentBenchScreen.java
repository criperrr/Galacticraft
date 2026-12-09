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
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.AeroRefurbishmentBenchBlockEntity;
import dev.galacticraft.mod.screen.AeroRefurbishmentBenchMenu;
import dev.galacticraft.mod.util.Translations;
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
 * Modernized aerospace screen for the Aero Refurbishment Bench featuring the 1:1 uncropped CNC
 * Laser-TIG refurbishment gantry sprite, mounted ceramic coating and turntable rocket-part slots,
 * foreground laser-welding sparks directly onto the mounted part, coating telemetry pips, and
 * external right-corner output port.
 */
@Environment(EnvType.CLIENT)
public class AeroRefurbishmentBenchScreen extends GCMachineScreen<AeroRefurbishmentBenchBlockEntity, AeroRefurbishmentBenchMenu> {
    private static final int OLED_X = 30;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 156;
    private static final int OLED_H = 96;
    private static final int SPRITE_OFF_X = 20;
    private static final int SPRITE_OFF_Y = 1;

    public AeroRefurbishmentBenchScreen(AeroRefurbishmentBenchMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 204;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == AeroRefurbishmentBenchBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == AeroRefurbishmentBenchBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (slot.index == AeroRefurbishmentBenchBlockEntity.MATERIAL_INPUT_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == AeroRefurbishmentBenchBlockEntity.PART_INPUT_SLOT
                || slot.index == AeroRefurbishmentBenchBlockEntity.MATERIAL_INPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int mode = this.menu.getOperationMode();
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        int integrityPct = Mth.clamp(this.menu.getInputIntegrityPct(), 0, 100);
        int coatingId = this.menu.getActiveCoatingId();
        boolean working = mode != AeroRefurbishmentBenchBlockEntity.MODE_IDLE && progress > 0;
        boolean hasPart = !this.menu.itemStorage.slot(AeroRefurbishmentBenchBlockEntity.PART_INPUT_SLOT).isEmpty();
        boolean hasMat = !this.menu.itemStorage.slot(AeroRefurbishmentBenchBlockEntity.MATERIAL_INPUT_SLOT).isEmpty();

        // Exact edge-to-edge conduits: Cap (24) -> CNC OLED (30), OLED (186) -> Output (200)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 46, 6, GCGuiTheme.CYAN, working, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 14, GCGuiTheme.EMERALD, working, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, working ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 116x76 CNC Laser-TIG refurbishment gantry sprite
        int sx = bx + SPRITE_OFF_X;
        int sy = by + SPRITE_OFF_Y;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.AERO_REFURB, sx, sy, 116, 76);

        // Sliding CNC gantry rail carriage + integrity bar + dial needle
        int ax = sx + 36 + Math.round((Mth.sin(animSeconds * 2.2F) * 0.5F + 0.5F) * 44.0F);
        graphics.fill(ax - 3, sy + 14, ax + 4, sy + 24, 0xFF88A4C4);
        if (working) {
            graphics.fill(sx + 34, sy + 52, Math.max(sx + 38, ax), sy + 55, GCGuiTheme.EMERALD);
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 58.0F, sy + 64.0F, 3.8F, working ? -0.5F : -2.3F, GCGuiTheme.CYAN);

        // Progress bar + coating pips & integrity strip strictly below the 76px sprite
        int pBarX = bx + 6;
        int pBarY = by + 79;
        int pBarW = OLED_W - 12;
        graphics.fill(pBarX, pBarY, pBarX + pBarW, pBarY + 3, 0xFF0A1018);
        if (ratio > 0.0F) {
            int fillCol = mode == AeroRefurbishmentBenchBlockEntity.MODE_COAT ? GCGuiTheme.CYAN : GCGuiTheme.EMERALD;
            graphics.fill(pBarX, pBarY, pBarX + Math.round(pBarW * ratio), pBarY + 3, fillCol);
        }

        String intText = hasPart ? ("INT " + integrityPct + "%") : "STANDBY";
        int intColor = !hasPart ? GCGuiTheme.TEXT_MUTED
                : (integrityPct >= 50 ? GCGuiTheme.EMERALD : (integrityPct >= 15 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CORAL));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(intText), bx + 6, by + 85, intColor, 0.68F, 0, 50);

        int stripX = bx + 66;
        int stripY = by + 85;
        drawCoatingPip(graphics, stripX, stripY, "Pb", coatingId == AeroRefurbishmentBenchBlockEntity.COATING_LEAD, 0xFF94A3B8);
        drawCoatingPip(graphics, stripX + 18, stripY, "TPS", coatingId == AeroRefurbishmentBenchBlockEntity.COATING_TPS, 0xFF8FBC5A);
        drawCoatingPip(graphics, stripX + 41, stripY, "SOFI", coatingId == AeroRefurbishmentBenchBlockEntity.COATING_SOFI, GCGuiTheme.AMBER);
        drawCoatingPip(graphics, stripX + 67, stripY, "LNS", coatingId == AeroRefurbishmentBenchBlockEntity.COATING_LONSDALEITE, GCGuiTheme.CYAN);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 208, this.topPos + 68, GCGuiTheme.EMERALD, 0.68F, 1, 24);

        // Contextual tooltips (localized 4-domain coverage: Suits, Vehicles, Machine Parts & Rockets)
        if (!hasPart && mouseIn(mouseX, mouseY, this.leftPos + 99, this.topPos + 50, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.translatable("tooltip.galacticraft.refurbish.part_input.title").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.translatable("tooltip.galacticraft.refurbish.part_input.desc").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (!hasMat && mouseIn(mouseX, mouseY, this.leftPos + 59, this.topPos + 46, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.translatable("tooltip.galacticraft.refurbish.mat_input.title").withStyle(ChatFormatting.GOLD).getVisualOrderText(),
                    Component.translatable("tooltip.galacticraft.refurbish.mat_input.repair").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.translatable("tooltip.galacticraft.refurbish.mat_input.coat").withStyle(ChatFormatting.AQUA).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, bx + 64, by + 83, 88, 12)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Supported Protective Coatings").withStyle(ChatFormatting.GOLD).getVisualOrderText(),
                    Component.literal("Pb (Lead Ingot): Acid & Radiation Shield (Venus)").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                    Component.literal("TPS (Ablative Tile): +1,200 K Thermal Protection").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("SOFI (Insulation): 0.15x Cryo Boil-Off").withStyle(ChatFormatting.YELLOW).getVisualOrderText(),
                    Component.literal("LNS (Lonsdaleite): 2.5x Pressure + 1,500 K").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("C-103 (Compressed Niobium): +900 K Refractory / Repair").withStyle(ChatFormatting.BLUE).getVisualOrderText()
            ));
        }
    }

    @Override
    protected void renderForeground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        int mode = this.menu.getOperationMode();
        if (mode != AeroRefurbishmentBenchBlockEntity.MODE_IDLE && this.menu.getProgress() > 0) {
            float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, delta);
            int sx = this.leftPos + OLED_X + SPRITE_OFF_X;
            int sy = this.topPos + OLED_Y + SPRITE_OFF_Y;
            int ax = sx + 36 + Math.round((Mth.sin(animSeconds * 2.2F) * 0.5F + 0.5F) * 44.0F);
            // Foreground CNC laser-TIG beam & welding sparks firing directly onto the mounted part!
            graphics.fill(ax - 1, sy + 24, ax + 1, sy + 36, 0xCC78F4FF);
            for (int sp = 0; sp < 4; sp++) {
                int spx = ax + Math.round(Mth.sin(animSeconds * 16.0F + sp * 2.0F) * 7.0F);
                int spy = sy + 35 - Math.round(Math.abs(Mth.cos(animSeconds * 12.0F + sp) * 6.0F));
                graphics.fill(spx, spy, spx + 2, spy + 2, (sp % 2 != 0) ? 0xFFFFF4A8 : 0xFF58E4FF);
            }
        }
    }

    private void drawCoatingPip(GuiGraphics graphics, int x, int y, String label, boolean active, int activeColor) {
        int col = active ? activeColor : 0xFF475569;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), x, y, col, 0.72F, 0);
        if (active) {
            graphics.fill(x, y + 7, x + Math.round(this.font.width(label) * 0.72F), y + 8, activeColor);
        }
    }
}
