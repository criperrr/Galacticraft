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

import dev.galacticraft.machinelib.api.machine.configuration.RedstoneMode;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.OxygenDetectorBlockEntity;
import dev.galacticraft.mod.network.c2s.OxygenDetectorControlPayload;
import dev.galacticraft.mod.screen.OxygenDetectorMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Modernized aerospace screen for the Oxygen Detector featuring the 1:1 uncropped optical laser
 * gas-sampling chamber sprite, floating O2 molecules, animated Redstone relay coil, and clickable
 * AND/OR logic relay switch.
 */
@Environment(EnvType.CLIENT)
public class OxygenDetectorScreen extends GCMachineScreen<OxygenDetectorBlockEntity, OxygenDetectorMenu> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 112;
    private static final int OLED_H = 86;

    private static final int SWITCH_X = 128;
    private static final int SWITCH_Y = 30;
    private static final int SWITCH_W = 38;
    private static final int SWITCH_H = 42;

    public OxygenDetectorScreen(OxygenDetectorMenu menu, Inventory inv, Component title) {
        super(menu, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
    }

    private void toggleMode() {
        boolean nextMode = !this.menu.be.isAnd();
        ClientPlayNetworking.send(new OxygenDetectorControlPayload(nextMode));
        this.playButtonSound();
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean isAnd = this.menu.be.isAnd();
        boolean detected = this.isMachineActive();

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, detected ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER, true);

        int sx = bx + 4;
        int sy = by + 2;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.OXYGEN_DETECTOR, sx, sy, 104, 72);

        // Floating O2 molecules inside the optical gas chamber
        int molCol = detected ? 0xFF78EEFF : 0xFF586476;
        for (int i = 0; i < 7; i++) {
            int mx = sx + 18 + Math.floorMod(i * 7 + Math.round(Mth.sin(animSeconds * 2.4F + i) * 5.0F), 28);
            int my = sy + 17 + Math.floorMod(i * 6 + Math.round(Mth.cos(animSeconds * 2.0F + i * 2) * 5.0F), 34);
            graphics.fill(mx, my, mx + 2, my + 2, molCol);
        }

        // Optical sampling laser beam across chamber + energized Redstone relay coil indicator
        graphics.fill(sx + 17, sy + 34, sx + 49, sy + 36, detected ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        if (detected) {
            graphics.fill(sx + 75, sy + 16, sx + 82, sy + 23, 0xFFFF4A4A);
            int sweepY = sy + 30 + Math.floorMod(Math.round(animSeconds * 16.0F), 18);
            graphics.fill(sx + 69, sweepY, sx + 88, sweepY + 2, 0x8CFF785A);
        }

        Component stat = this.menu.be.getState().getStatusText(RedstoneMode.IGNORE);
        GCGuiTheme.drawScaledText(graphics, this.font, stat, bx + OLED_W / 2, by + 76, detected ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 8);

        // Right-hand aerospace Logic Mode Relay Switch (AND / OR)
        int swX = this.leftPos + SWITCH_X;
        int swY = this.topPos + SWITCH_Y;
        boolean hovered = DrawableUtil.mouseIn(mouseX, mouseY, swX, swY, SWITCH_W, SWITCH_H);
        int accent = isAnd ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD;
        GCGuiTheme.drawAerospaceButton(graphics, swX, swY, SWITCH_W, SWITCH_H, hovered, true, accent);

        Component modeWord = Component.translatable(isAnd ? Translations.Ui.DETECTOR_AND : Translations.Ui.DETECTOR_OR);
        GCGuiTheme.drawScaledText(graphics, this.font, modeWord, swX + SWITCH_W / 2, swY + 14, accent, 0.9F, 1, SWITCH_W - 6);
        GCGuiTheme.drawStatusLed(graphics, swX + SWITCH_W / 2 - 2, swY + 30, accent, animSeconds);

        if (hovered) {
            Component tip = Component.translatable(Translations.Ui.DETECTOR_MODE, modeWord);
            this.setTooltipForNextRenderPass(tip);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + SWITCH_X, this.topPos + SWITCH_Y, SWITCH_W, SWITCH_H)) {
            this.toggleMode();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
