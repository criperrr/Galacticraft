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
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.GeothermalGeneratorBlockEntity;
import dev.galacticraft.mod.screen.GeothermalGeneratorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Geothermal Generator featuring the subterranean volcanic
 * heat exchanger, pulsing magma glow, rising pressurized steam plumes, and energy conduit.
 */
@Environment(EnvType.CLIENT)
public class GeothermalGeneratorScreen extends GCMachineScreen<GeothermalGeneratorBlockEntity, GeothermalGeneratorMenu> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 132;
    private static final int OLED_H = 74;

    public GeothermalGeneratorScreen(GeothermalGeneratorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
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
        int sy = by;
        RenderSystem.enableBlend();
        graphics.blit(GCGuiSprites.GEOTHERMAL, sx, sy, 0, 0, 104, 74, 104, 74);
        RenderSystem.disableBlend();

        if (active) {
            int pulseAlpha = Math.round(35 + 30 * (0.5F + 0.5F * Mth.sin(animSeconds * 6.0F)));
            graphics.fill(sx + 18, sy + 52, sx + 86, sy + 64, (pulseAlpha << 24) | 0xFF6B1A);
            for (int i = 0; i < 4; i++) {
                int px = sx + 28 + i * 16;
                int py = sy + 46 - Math.floorMod(Math.round(animSeconds * 16.0F + i * 7), 24);
                graphics.fill(px, py, px + 2, py + 3, 0xCCFFBE6B);
            }
        }

        GCGuiTheme.drawScaledText(graphics, this.font, this.menu.state.getStatusText(this.menu.redstoneMode),
                bx + OLED_W / 2, by + 64, active ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 10);
    }
}
