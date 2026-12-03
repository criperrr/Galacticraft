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
import dev.galacticraft.mod.content.block.entity.machine.CompositeAutoclaveBlockEntity;
import dev.galacticraft.mod.screen.CompositeAutoclaveMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Composite Autoclave featuring the 1:1 uncropped horizontal
 * pressurized autoclave vessel sprite, glowing thermal curing chamber, drifting steam wisps,
 * dual analog temp/bar needles, 2x2 layup grid, and external right-corner output port.
 */
@Environment(EnvType.CLIENT)
public class CompositeAutoclaveScreen extends GCMachineScreen<CompositeAutoclaveBlockEntity, CompositeAutoclaveMenu> {
    private static final int OLED_X = 70;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 118;
    private static final int OLED_H = 88;

    public CompositeAutoclaveScreen(CompositeAutoclaveMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 8;
        this.capacitorY = 22;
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
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        int temp = this.menu.getTemperature();
        int targetTemp = Math.max(1, this.menu.getTargetTemperature());
        int bar = this.menu.getPressureBar();
        int targetBar = Math.max(1, this.menu.getTargetPressureBar());
        boolean curing = progress > 0;
        boolean heating = temp > 25 || bar > 1;

        // Exact edge-to-edge conduits: 2x2 Layup (62) -> Autoclave OLED (70), OLED (188) -> Output (200)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 62, this.topPos + 48, 8, GCGuiTheme.AMBER, heating || curing, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 12, GCGuiTheme.EMERALD, curing, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, curing ? GCGuiTheme.AMBER_HOT : (heating ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER), true);

        // 1:1 uncropped 104x74 pressurized autoclave vessel sprite
        int sx = bx + 7;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.COMPOSITE_AUTOCLAVE, sx, sy, 104, 74);

        if (curing || heating) {
            float gl = 0.32F + 0.22F * Mth.sin(animSeconds * 3.5F);
            int a = Math.round(gl * 255.0F);
            graphics.fill(sx + 33, sy + 20, sx + 85, sy + 44, (a << 24) | 0xFF942A);
            for (int st = 0; st < 3; st++) {
                int wx = sx + 36 + Math.floorMod(Math.round(animSeconds * 16.0F + st * 17), 44);
                graphics.fill(wx, sy + 21 + st * 9, wx + 6, sy + 22 + st * 9, 0x8CFFEBBE);
            }
        }

        // Dual analog temperature & barometric pressure dial needles
        float tempFrac = Mth.clamp((float) temp / (float) targetTemp, 0.0F, 1.0F);
        float barFrac = Mth.clamp((float) bar / (float) targetBar, 0.0F, 1.0F);
        GCGuiTheme.drawDialNeedle(graphics, sx + 36.0F, sy + 62.0F, 3.8F, -2.3F + tempFrac * 1.85F, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawDialNeedle(graphics, sx + 68.0F, sy + 62.0F, 3.8F, -2.3F + barFrac * 1.70F, GCGuiTheme.CYAN);

        // Clean bottom progress bar + live temp/bar telemetry strictly below the 74px sprite
        int barX = bx + 6;
        int barY = by + 76;
        int barW = OLED_W - 12;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 3, GCGuiTheme.AMBER_HOT, 0xFFE65C1A);
        }
        String tel = temp + "\u00B0C  •  " + bar + " BAR" + (curing ? "  •  CURING" : "");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tel), bx + OLED_W / 2, by + 81,
                curing ? GCGuiTheme.EMERALD : (heating ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED), 0.66F, 1, OLED_W - 8);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 208, this.topPos + 68, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
