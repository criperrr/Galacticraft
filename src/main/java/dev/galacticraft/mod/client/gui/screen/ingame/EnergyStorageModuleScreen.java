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

import com.mojang.blaze3d.systems.RenderSystem;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.EnergyStorageModuleBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Energy Storage Module featuring a shaded capacitor bank
 * with live segmented charge bars, animated bus conduits to the main capacitor, and dedicated
 * battery charge/discharge ports.
 */
@Environment(EnvType.CLIENT)
public class EnergyStorageModuleScreen extends GCMachineScreen<EnergyStorageModuleBlockEntity, MachineMenu<EnergyStorageModuleBlockEntity>> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 108;
    private static final int OLED_H = 74;

    public EnergyStorageModuleScreen(MachineMenu<EnergyStorageModuleBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
        this.capacitorX = 126;
        this.capacitorY = 26;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        long amount = this.menu.energyStorage.getAmount();
        long capacity = Math.max(1L, this.menu.energyStorage.getCapacity());
        float ratio = Mth.clamp((float) ((double) amount / (double) capacity), 0.0F, 1.0F);
        boolean charged = amount > 0;

        // Exact edge-to-edge energy bus pipes: OLED (118) -> Capacitor (126) -> Battery Slots (152)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 48, 8, GCGuiTheme.AMBER_HOT, charged, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 142, this.topPos + 32, 9, GCGuiTheme.EMERALD, charged, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 142, this.topPos + 64, 9, GCGuiTheme.AMBER, charged, animSeconds, true);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, charged ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        int sx = bx + 2;
        int sy = by;
        RenderSystem.enableBlend();
        graphics.blit(GCGuiSprites.ENERGY_BANK, sx, sy, 0, 0, 104, 74, 104, 74);
        RenderSystem.disableBlend();

        // Live 4-cell illuminated charge meters across the capacitor bank sprite
        int litCells = Math.round(ratio * 4.0F);
        for (int c = 0; c < 4; c++) {
            int cx = sx + 22 + c * 16;
            boolean lit = c < litCells;
            int barCol = lit ? (ratio > 0.65F ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT) : 0xFF1A2230;
            graphics.fill(cx, sy + 24, cx + 10, sy + 48, barCol);
            if (lit) {
                graphics.fill(cx + 1, sy + 25, cx + 3, sy + 47, 0x44FFFFFF);
            }
        }

        int pct = Math.round(ratio * 100.0F);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(pct + "%  (" + (amount / 1000L) + "k gJ)"),
                bx + OLED_W / 2, by + 63, charged ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 8);
    }
}
