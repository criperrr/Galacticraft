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
import dev.galacticraft.mod.content.block.entity.machine.GeothermalGeneratorBlockEntity;
import dev.galacticraft.mod.screen.GeothermalGeneratorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Geothermal Generator featuring the 1:1 uncropped volcanic
 * heat exchanger sprite, animated magma boiler, spinning 8-blade steam turbine, dual analog
 * pressure/temperature needles, and clean bottom telemetry readout.
 */
@Environment(EnvType.CLIENT)
public class GeothermalGeneratorScreen extends GCMachineScreen<GeothermalGeneratorBlockEntity, GeothermalGeneratorMenu> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 132;
    private static final int OLED_H = 86;

    public GeothermalGeneratorScreen(GeothermalGeneratorMenu handler, Inventory inv, net.minecraft.network.chat.Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 150;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.isMachineActive();
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge energy conduit OLED (142) -> Capacitor (150)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 41, 8, GCGuiTheme.AMBER_HOT, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER), true);

        int sx = bx + 14;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.GEOTHERMAL, sx, sy, 104, 74);

        if (active) {
            // Subterranean magma intake + boiling chamber glow
            graphics.fill(sx + 23, sy + 62, sx + 29, sy + 69, 0xFFFF5C1A);
            graphics.fill(sx + 16, sy + 28, sx + 36, sy + 47, 0xADEC4C12);
            for (int i = 0; i < 5; i++) {
                int py = sy + 45 - Math.floorMod(Math.round(animSeconds * 16.0F + i * 5), 22);
                graphics.fill(sx + 17 + i * 4, py, sx + 19 + i * 4, py + 2, (i % 2 != 0) ? 0xFFFFF09C : 0xFFFFB842);
            }
            int steamX = sx + 45 + Math.floorMod(Math.round(animSeconds * 24.0F), 16);
            graphics.fill(steamX, sy + 18, steamX + 4, sy + 20, 0xD8E1F4FF);
        }

        // Spinning 8-blade steam turbine rotor + dual analog instrument dial needles
        GCGuiTheme.drawSpinnerBlades(graphics, sx + 76.0F, sy + 36.0F, 8, 12.0F, active ? animSeconds * 6.5F : 0.25F, 0xFFC4DCF4, 0xFF6A86A8, 0xFFFFE084);
        GCGuiTheme.drawDialNeedle(graphics, sx + 49.0F, sy + 34.0F, 3.8F, active ? (-0.6F + Mth.sin(animSeconds * 4.0F) * 0.14F) : -2.3F, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawDialNeedle(graphics, sx + 54.0F, sy + 57.0F, 3.0F, active ? -0.4F : -2.3F, GCGuiTheme.CORAL);

        GCGuiTheme.drawScaledText(graphics, this.font, this.menu.state.getStatusText(this.menu.redstoneMode),
                bx + OLED_W / 2, by + 76, active ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 10);
    }
}
