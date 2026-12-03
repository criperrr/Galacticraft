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

import dev.galacticraft.machinelib.client.api.util.DisplayUtil;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.OxygenCollectorBlockEntity;
import dev.galacticraft.mod.screen.OxygenCollectorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Oxygen Collector featuring a spinning atmospheric intake
 * turbine fan, molecular sieve O2 gas particles, animated power and oxygen conduits, and live
 * collection telemetry.
 */
@Environment(EnvType.CLIENT)
public class OxygenCollectorScreen extends GCMachineScreen<OxygenCollectorBlockEntity, OxygenCollectorMenu> {
    private static final int OLED_X = 30;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 114;
    private static final int OLED_H = 68;

    public OxygenCollectorScreen(OxygenCollectorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean collecting = this.menu.collectionAmount > 0 && this.isMachineActive();
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge animated conduits: Capacitor -> OLED -> O2 Tank
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 42, 6, GCGuiTheme.AMBER_HOT, collecting, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 42, 8, GCGuiTheme.CYAN, collecting, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int border = alert ? GCGuiTheme.CORAL : (collecting ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, border, true);

        // Shaded O2 intake manifold & molecular sieve sprite (108x66 at 1:1 native pixel scale)
        graphics.blit(GCGuiSprites.OXYGEN_COLLECTOR, bx + 3, by + 1, 0, 0, 108, 66, 108, 66);

        // Spinning intake impeller turbine fan
        float fanAngle = collecting ? animSeconds * 6.0F : 0.0F;
        GCGuiTheme.drawRotatedSprite(graphics, GCGuiSprites.OXYGEN_FAN, bx + 26.5F, by + 34.5F, 22, 22, fanAngle);

        // Rising molecular sieve O2 bubbles when actively collecting
        if (collecting) {
            for (int i = 0; i < 6; i++) {
                int px = bx + 64 + ((i * 3) % 11);
                int py = by + 46 - Math.floorMod(Math.round(animSeconds * 20.0F + i * 6), 31);
                graphics.fill(px, py, px + 2, py + 2, 0xFF99F6FF);
            }
        }

        // Compact live O2 collection rate telemetry inside OLED
        Component rateComp = Component.literal("+" + DisplayUtil.formatFluid(this.menu.collectionAmount, false).getString() + "/t O\u2082");
        GCGuiTheme.drawScaledText(graphics, this.font, rateComp, bx + OLED_W / 2, by + 58, collecting ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.76F, 1);

        // Clean O2 gas readout badge below right-hand Oxygen Tank (no fake slot!)
        int badgeX = this.leftPos + 151;
        int badgeY = this.topPos + 70;
        GCGuiTheme.drawOledPanel(graphics, badgeX, badgeY, 18, 16, collecting ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("O\u2082"), badgeX + 9, badgeY + 5, collecting ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.8F, 1);
    }
}
