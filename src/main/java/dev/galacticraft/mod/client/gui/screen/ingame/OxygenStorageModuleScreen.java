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

import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.OxygenStorageModuleBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Modernized aerospace screen for the Oxygen Storage Module featuring the 1:1 uncropped triple
 * cryogenic O2 sphere array sprite, animated vertical liquid-O2 columns inside all 3 sight glasses,
 * dual analog pressure gauges, and clean bottom capacity telemetry.
 */
@Environment(EnvType.CLIENT)
public class OxygenStorageModuleScreen extends GCMachineScreen<OxygenStorageModuleBlockEntity, MachineMenu<OxygenStorageModuleBlockEntity>> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 156;
    private static final int OLED_H = 86;

    public OxygenStorageModuleScreen(MachineMenu<OxygenStorageModuleBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        FluidResourceSlot slot = this.menu.fluidStorage.slot(OxygenStorageModuleBlockEntity.OXYGEN_TANK);
        long amount = slot.getAmount();
        long capacity = Math.max(1L, slot.getCapacity());
        float ratio = Mth.clamp((float) ((double) amount / (double) capacity), 0.0F, 1.0F);
        boolean hasGas = amount > 0;

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, hasGas ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 106x74 triple cryogenic sphere array
        int sx = bx + 25;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.OXYGEN_STORAGE, sx, sy, 106, 74);

        // Animated liquid-O2 columns strictly inside the 3 cryogenic sphere sight glasses (sx+19 + i*31)
        for (int i = 0; i < 3; i++) {
            int cx = sx + 19 + i * 31;
            float ripple = hasGas ? 0.04F * Mth.sin(animSeconds * 2.1F + i * 1.1F) : 0.0F;
            int fh = Math.round(17.0F * Mth.clamp(ratio + ripple, 0.0F, 1.0F));
            if (fh > 0) {
                int fy = sy + 44 - fh;
                graphics.fillGradient(cx, fy, cx + 6, sy + 44, 0xFF66EEFF, 0xFF1A84B8);
                graphics.fill(cx, fy, cx + 6, fy + 1, 0xFFE0FFFF);
                if (fh > 4) {
                    int byBubble = sy + 42 - Math.floorMod(Math.round(animSeconds * 12.0F + i * 5), Math.max(4, fh - 2));
                    graphics.fill(cx + 2, byBubble, cx + 3, byBubble + 1, 0xFFFFFFFF);
                }
            }
        }

        // Dual analog manifold pressure dial needles
        float pressureAng = -2.3F + ratio * 1.85F;
        GCGuiTheme.drawDialNeedle(graphics, sx + 37.0F, sy + 62.0F, 3.6F, pressureAng, GCGuiTheme.CYAN);
        GCGuiTheme.drawDialNeedle(graphics, sx + 69.0F, sy + 62.0F, 3.6F, pressureAng - 0.15F, GCGuiTheme.EMERALD);

        // Clean bottom telemetry strip strictly below the 74px sprite
        int pct = Math.round(ratio * 100.0F);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(amount + " / " + capacity + " mB  (" + pct + "%)"),
                bx + OLED_W / 2, by + 76, hasGas ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 10);
    }
}
