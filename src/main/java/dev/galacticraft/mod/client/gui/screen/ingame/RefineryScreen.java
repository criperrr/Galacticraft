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
import dev.galacticraft.mod.content.block.entity.machine.RefineryBlockEntity;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Fuel Refinery featuring left-to-right physical flow
 * (Energy and Crude Oil on left, shaded boiler, 3-porthole distillation tower and copper condenser
 * in the central OLED, and refined Rocket Fuel tank on the right).
 */
@Environment(EnvType.CLIENT)
public class RefineryScreen extends GCMachineScreen<RefineryBlockEntity, MachineMenu<RefineryBlockEntity>> {
    private static final int OLED_X = 50;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 98;
    private static final int OLED_H = 68;

    private static final int[] PORTHOLE_Y = {36, 22, 9};
    private static final int[] PORTHOLE_H = {7, 7, 6};
    private static final int[] PORTHOLE_BG = {0xFF2B3144, 0xFF134659, 0xFF6E4B11};
    private static final int[] PORTHOLE_BUBBLE = {0xFF5B6A8A, 0xFF5BE6FF, 0xFFFFE066};

    public RefineryScreen(MachineMenu<RefineryBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == RefineryBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == RefineryBlockEntity.OIL_INPUT_SLOT) {
            return GCGuiTheme.SlotRole.INPUT;
        }
        if (slot.index == RefineryBlockEntity.FUEL_OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return super.getSlotRole(slot);
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.isMachineActive();
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge animated fluid conduits connecting Oil Tank -> OLED -> Fuel Tank
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 46, this.topPos + 42, 4, 0xFF6B7792, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 42, 4, GCGuiTheme.AMBER_HOT, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int border = alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, border, true);

        int sx = bx + 1;
        int sy = by + 1;
        graphics.blit(GCGuiSprites.REFINERY_PROCESS, sx, sy, 0, 0, 96, 66, 96, 66);

        // Boiler firebox chamber
        graphics.fill(sx + 10, sy + 36, sx + 24, sy + 49, 0xFF1E202B);
        if (active) {
            int burnerColor = Mth.sin(animSeconds * 8.0F) > 0.0F ? 0xFFFFE680 : GCGuiTheme.AMBER;
            graphics.fill(sx + 11, sy + 46, sx + 23, sy + 48, burnerColor);

            // 3 bubbling fractional distillation portholes
            for (int idx = 0; idx < 3; idx++) {
                int py = sy + PORTHOLE_Y[idx];
                int ph = PORTHOLE_H[idx];
                graphics.fill(sx + 42, py, sx + 54, py + ph, PORTHOLE_BG[idx]);
                for (int k = 0; k < 3; k++) {
                    int bpx = sx + 43 + ((k * 4 + idx * 3) % 10);
                    int bpy = py + ph - 2 - Math.floorMod(Math.round(animSeconds * 16.0F + k * 3 + idx * 2), Math.max(2, ph - 1));
                    graphics.fill(bpx, bpy, bpx + 2, bpy + 1, PORTHOLE_BUBBLE[idx]);
                }
            }

            // Copper condenser fuel pool and falling refined fuel droplets
            graphics.fill(sx + 71, sy + 46, sx + 87, sy + 50, 0xFFD99B1E);
            for (int d = 0; d < 2; d++) {
                int dropY = sy + 27 + Math.floorMod(Math.round(animSeconds * 19.0F + d * 10), 19);
                graphics.fill(sx + 75 + d * 6, dropY, sx + 77 + d * 6, dropY + 2, 0xFFFFE67A);
            }
        }

        Component stateLabel = Component.translatable(active ? Translations.Ui.REFINERY_REFINING : Translations.Ui.REFINERY_IDLE);
        GCGuiTheme.drawScaledText(graphics, this.font, stateLabel, bx + OLED_W / 2, by + 58, active ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.78F, 1);
    }
}
