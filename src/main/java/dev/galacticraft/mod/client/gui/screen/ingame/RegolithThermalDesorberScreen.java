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
import dev.galacticraft.mod.content.block.entity.machine.RegolithThermalDesorberBlockEntity;
import dev.galacticraft.mod.screen.RegolithThermalDesorberMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Regolith Thermal Desorber featuring the 1:1 uncropped
 * rotary vacuum kiln sprite, tumbling regolith/He-3 desorption glow, rising violet vapor,
 * dual analog vacuum/temp needles, mounted left hopper inputs, and external slag/He-3 outputs.
 */
@Environment(EnvType.CLIENT)
public class RegolithThermalDesorberScreen extends GCMachineScreen<RegolithThermalDesorberBlockEntity, RegolithThermalDesorberMenu> {
    private static final int OLED_X = 25;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 132;
    private static final int OLED_H = 91;

    public RegolithThermalDesorberScreen(RegolithThermalDesorberMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == RegolithThermalDesorberBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == RegolithThermalDesorberBlockEntity.BYPRODUCT_SLOT_1
                || slot.index == RegolithThermalDesorberBlockEntity.BYPRODUCT_SLOT_2
                || slot.index == RegolithThermalDesorberBlockEntity.CANISTER_OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == RegolithThermalDesorberBlockEntity.INPUT_SLOT_1
                || slot.index == RegolithThermalDesorberBlockEntity.INPUT_SLOT_2;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        int temp = this.menu.getTemperature();
        int vac = this.menu.getVacuumPercent();
        boolean active = progress > 0;
        boolean hot = temp >= 600;

        // Connected conduits: Kiln OLED (156) -> Slag Outputs (170) & behind-slot He-3 Tank (202)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 36, 14, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 58, 14, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 46, 46, GCGuiTheme.INDIGO, active || hot, animSeconds, false);

        // Center Rotary Vacuum Kiln OLED
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.AMBER_HOT : (hot ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER), true);

        // 1:1 uncropped 116x76 rotary vacuum kiln sprite (mounted hopper slots at sx+4, sy+20 = 37,40 & sx+4, sy+42 = 37,62)
        int sx = bx + 8;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.REGOLITH_DESORBER, sx, sy, 116, 76);

        if (active || hot) {
            graphics.fill(sx + 38, sy + 29, sx + 78, sy + 45, 0x60FF8624);
            for (int i = 0; i < 6; i++) {
                int px = sx + 40 + Math.floorMod(Math.round(animSeconds * 16.0F + i * 6), 34);
                int py = sy + 34 + (i % 3) * 3;
                graphics.fill(px, py, px + 3, py + 2, (i % 2 != 0) ? 0xFFC49EFF : 0xFFFFCC6B);
            }
            int vy = sy + 16 - Math.floorMod(Math.round(animSeconds * 14.0F), 8);
            graphics.fill(sx + 57, vy, sx + 59, vy + 2, 0xFFD2B4FF);
        }
        float vacFrac = Mth.clamp(vac / 100.0F, 0.0F, 1.0F);
        float tempFrac = Mth.clamp(temp / 900.0F, 0.0F, 1.0F);
        GCGuiTheme.drawDialNeedle(graphics, sx + 30.0F, sy + 58.0F, 3.8F, -2.3F + vacFrac * 1.75F, GCGuiTheme.INDIGO);
        GCGuiTheme.drawDialNeedle(graphics, sx + 86.0F, sy + 58.0F, 3.8F, -2.3F + tempFrac * 1.85F, GCGuiTheme.AMBER_HOT);

        // Clean bottom progress bar + temp/vac telemetry strictly below the 76px sprite
        int barX = bx + 6;
        int barY = by + 78;
        int barW = OLED_W - 12;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 3, GCGuiTheme.AMBER_HOT, GCGuiTheme.INDIGO);
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(temp + "\u00B0C • VAC " + vac + "%"),
                bx + OLED_W / 2, by + 83, active ? GCGuiTheme.AMBER_HOT : (hot ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED), 0.68F, 1, OLED_W - 8);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("He3"), this.leftPos + 210, this.topPos + 97, GCGuiTheme.INDIGO, 0.68F, 1, 18);
    }
}
