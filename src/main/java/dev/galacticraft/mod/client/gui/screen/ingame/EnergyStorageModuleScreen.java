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
 * Modernized aerospace screen for the Energy Storage Module featuring the 4-cell Megapack HV
 * capacitor rack sprite at 1:1 native scale, exact glass-tube charge meters, animated bus
 * pulses, and dedicated battery charge/discharge ports.
 */
@Environment(EnvType.CLIENT)
public class EnergyStorageModuleScreen extends GCMachineScreen<EnergyStorageModuleBlockEntity, MachineMenu<EnergyStorageModuleBlockEntity>> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 108;
    private static final int OLED_H = 86;

    public EnergyStorageModuleScreen(MachineMenu<EnergyStorageModuleBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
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
        boolean lowAlert = ratio < 0.12F;

        // Exact edge-to-edge energy bus pipes: OLED (118) -> Capacitor (126) -> Battery Slots (152)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 48, 8, GCGuiTheme.AMBER_HOT, charged, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 142, this.topPos + 32, 9, GCGuiTheme.EMERALD, charged, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 142, this.topPos + 64, 9, GCGuiTheme.AMBER, charged, animSeconds, true);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, lowAlert ? GCGuiTheme.CORAL : (charged ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER), true);

        // 1:1 uncropped 104x74 Megapack HV rack sprite
        int sx = bx + 2;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ENERGY_BANK, sx, sy, 104, 74);

        // Live 4-cell glass-tube meters aligned strictly to the 4 tubes (sx+15 + i*22, w=8, y=sy+21..51)
        for (int i = 0; i < 4; i++) {
            int cx0 = sx + 15 + i * 22;
            float ripple = charged ? (0.03F * Mth.sin(animSeconds * 2.2F + i * 0.85F)) : 0.0F;
            float cellFill = Mth.clamp(ratio + ripple, 0.0F, 1.0F);
            int fh = Math.round(30.0F * cellFill);
            if (fh > 0) {
                int fy = sy + 51 - fh;
                int topCol = lowAlert ? GCGuiTheme.CORAL : (ratio > 0.65F ? 0xFF6EF5AC : 0xFFFFE478);
                int botCol = lowAlert ? 0xFF781E1E : (ratio > 0.65F ? 0xFF1A7A48 : 0xFFB8620E);
                graphics.fillGradient(cx0, fy, cx0 + 8, sy + 51, topCol, botCol);
                graphics.fill(cx0, fy, cx0 + 8, fy + 1, 0xCCFFFFFF);
                graphics.fill(cx0 + 1, fy + 1, cx0 + 2, sy + 50, 0x33FFFFFF);
            }
        }

        // Animated HV bus balancing pulses along top & bottom copper rails
        if (charged) {
            int p = Math.floorMod(Math.round(animSeconds * 26.0F), 80);
            graphics.fill(sx + 10 + p, sy + 9, sx + 16 + p, sy + 11, 0xFFFFF6B8);
            graphics.fill(sx + 88 - p, sy + 60, sx + 94 - p, sy + 62, 0xFFFFE078);
        }

        // Clean bottom telemetry strip strictly below the 74px sprite (zero hazard-stripe overlap)
        int pct = Math.round(ratio * 100.0F);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(pct + "%  (" + (amount / 1000L) + "k gJ)"),
                bx + OLED_W / 2, by + 76, charged ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 8);
    }
}
