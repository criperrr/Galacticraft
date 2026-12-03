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
import dev.galacticraft.mod.content.block.entity.machine.ChemicalLeachingPlantBlockEntity;
import dev.galacticraft.mod.screen.ChemicalLeachingPlantMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Chemical Leaching Plant featuring the 1:1 uncropped
 * sulfuric acid leaching vat sprite, animated oscillating agitator paddle, rising acid bubbles,
 * dual pH/temp dial needles, ore basket slot mounted inside the acid bath, and dual right outputs.
 */
@Environment(EnvType.CLIENT)
public class ChemicalLeachingPlantScreen extends GCMachineScreen<ChemicalLeachingPlantBlockEntity, ChemicalLeachingPlantMenu> {
    private static final int OLED_X = 48;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 138;
    private static final int OLED_H = 91;

    public ChemicalLeachingPlantScreen(ChemicalLeachingPlantMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 5;
        this.capacitorY = 22;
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
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == ChemicalLeachingPlantBlockEntity.ORE_INPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        // Connected conduits: Acid Tank (41) -> Leaching Vat OLED (48), OLED (186) -> Dual Outputs (200)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 41, this.topPos + 46, 7, 0xFFA6F548, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 42, 14, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 66, 14, GCGuiTheme.EMERALD, active, animSeconds, false);

        // Center Sulfuric Acid Leaching Vat OLED
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? 0xFFA6F548 : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 116x76 chemical leaching vat sprite (Ore slot mounted in submerged basket at sx+49, sy+30 = 108, 50)
        int sx = bx + 11;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.CHEMICAL_LEACHING, sx, sy, 116, 76);

        if (active) {
            graphics.fill(sx + 32, sy + 28, sx + 84, sy + 53, 0x668AEC38);
            int sw = Math.abs(Math.round(Mth.sin(animSeconds * 4.2F) * 14.0F));
            graphics.fill(sx + 57, sy + 20, sx + 59, sy + 48, 0xFFC8DCF2);
            graphics.fill(sx + 58 - sw, sy + 45, sx + 60 + sw, sy + 48, 0xFFE8F6FF);
            for (int i = 0; i < 5; i++) {
                int py = sy + 50 - Math.floorMod(Math.round(animSeconds * 16.0F + i * 5), 20);
                graphics.fill(sx + 36 + i * 10, py, sx + 38 + i * 10, py + 2, 0xFFD8FF96);
            }
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 14.0F, sy + 49.0F, 3.8F, active ? -0.7F : -2.3F, 0xFFA6F548);
        GCGuiTheme.drawDialNeedle(graphics, sx + 102.0F, sy + 24.0F, 3.8F, active ? -0.6F : -2.3F, GCGuiTheme.AMBER_HOT);

        // Clean bottom progress bar + pH/yield telemetry strictly below the 76px sprite
        int barX = bx + 6;
        int barY = by + 78;
        int barW = OLED_W - 12;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 3, 0xFFA6F548, 0xFF3E8E1E);
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(active ? "pH 1.4 • AGITATING • 2x-3x" : "LEACHING VAT • 90 gJ/t"),
                bx + OLED_W / 2, by + 83, active ? 0xFFA6F548 : GCGuiTheme.TEXT_MUTED, 0.65F, 1, OLED_W - 8);

        // Tank & output labels
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACID"), this.leftPos + 28, this.topPos + 97, 0xFFA6F548, 0.68F, 1, 20);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 208, this.topPos + 80, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
