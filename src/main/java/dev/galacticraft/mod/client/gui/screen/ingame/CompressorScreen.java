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
import dev.galacticraft.mod.content.block.entity.machine.CompressorBlockEntity;
import dev.galacticraft.mod.screen.CompressorMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Fuel-Fired Compressor featuring the 1:1 uncropped steam
 * forging press sprite, animated hydraulic hammer, firebox-mounted fuel slot, dual analog
 * pressure dials, and external right-corner output port.
 */
@Environment(EnvType.CLIENT)
public class CompressorScreen extends GCMachineScreen<CompressorBlockEntity, CompressorMenu> {
    private static final int OLED_X = 68;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 116;
    private static final int OLED_H = 86;

    public CompressorScreen(CompressorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 196;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == CompressorBlockEntity.FUEL_SLOT) {
            return GCGuiTheme.SlotRole.FUEL;
        }
        if (slot.index == CompressorBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == CompressorBlockEntity.FUEL_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int fuelLength = this.menu.getFuelLength();
        boolean burning = fuelLength > 0;
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        // Exact edge-to-edge conduits: 3x3 Grid (62) -> OLED (68), OLED (184) -> Output (198)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 62, this.topPos + 54, 6, GCGuiTheme.AMBER, active || burning, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 14, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 104x74 coal-fired hydraulic press sprite
        int sx = bx + 6;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.COMPRESSOR, sx, sy, 104, 74);

        // Live steam pulse, firebox combustion glow, and reciprocating hydraulic forging hammer
        if (burning || active) {
            int steamX = sx + 30 + Math.floorMod(Math.round(animSeconds * 20.0F), 20);
            graphics.fill(steamX, sy + 18, steamX + 3, sy + 20, 0xD8E1F4FF);
            float fuelRatio = burning ? Mth.clamp(1.0F - (float) this.menu.getFuelTime() / (float) fuelLength, 0.1F, 1.0F) : 0.0F;
            if (fuelRatio > 0.0F) {
                int fh = Math.max(2, Math.round(10.0F * fuelRatio));
                graphics.fill(sx + 13, sy + 32 - fh, sx + 25, sy + 32, 0xCCFF6A1A);
            }
        }
        float wave = Mth.sin(animSeconds * 3.4F) * 0.5F + 0.5F;
        int ram = active ? Math.round(wave * wave * 10.0F) : 2;
        graphics.fill(sx + 61, sy + 16, sx + 75, sy + 18 + ram, 0xFF52647E);
        graphics.fill(sx + 55, sy + 18 + ram, sx + 81, sy + 23 + ram, 0xFFC0D6EE);

        // Dual analog steam & pressure dial needles
        GCGuiTheme.drawDialNeedle(graphics, sx + 19.0F, sy + 23.0F, 3.0F, burning ? -0.5F : -2.3F, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawDialNeedle(graphics, sx + 86.0F, sy + 9.0F, 2.4F, active ? -0.6F : -2.3F, GCGuiTheme.AMBER_HOT);

        // Clean bottom progress bar + status strictly below the 74px sprite
        int barX = bx + 6;
        int barY = by + 77;
        int barW = OLED_W - 12;
        graphics.fill(barX, barY, barX + barW, barY + 5, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 5, GCGuiTheme.AMBER_HOT, GCGuiTheme.AMBER);
        }

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 206, this.topPos + 68, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
