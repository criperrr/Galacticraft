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

import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.screen.AirlockControllerMenu;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Modernized V4 aerospace console screen for the Airlock Controller featuring a brushed titanium
 * chassis, recessed Dark-OLED blast-door cutaway viewport with live analog pressure gauges,
 * interlock pressure telemetry bar, and owner clearance badge.
 */
public class AirlockControllerScreen extends AbstractContainerScreen<AirlockControllerMenu> {
    public AirlockControllerScreen(AirlockControllerMenu abstractContainerMenu, Inventory inventory, Component component) {
        super(abstractContainerMenu, inventory, component);
        this.imageWidth = 196;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 16;
        this.titleLabelY = 5;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, partialTicks);
        GCGuiTheme.drawChassis(graphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        GCGuiTheme.drawStatusLed(graphics, this.leftPos + 8, this.topPos + 6, GCGuiTheme.EMERALD, animSeconds);

        int bx = this.leftPos + 10;
        int by = this.topPos + 20;
        int bw = this.imageWidth - 20;
        int bh = 88;
        GCGuiTheme.drawOledPanel(graphics, bx, by, bw, bh, GCGuiTheme.EMERALD, true);

        int spX = bx + (bw - 104) / 2;
        int spY = by + 4;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.AIRLOCK, spX, spY, 104, 74);

        // Twin live analog chamber pressure needles flanking the blast doors
        float pulse = Mth.sin(animSeconds * 1.4F) * 0.08F;
        GCGuiTheme.drawDialNeedle(graphics, spX + 9.0F, spY + 36.0F, 3.2F, -0.65F + pulse, GCGuiTheme.EMERALD);
        GCGuiTheme.drawDialNeedle(graphics, spX + 95.0F, spY + 36.0F, 3.2F, -0.65F - pulse, GCGuiTheme.CYAN);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SEALED • 101.3 kPa"),
                bx + bw / 2, by + 78, GCGuiTheme.EMERALD, 0.72F, 1, bw - 8);

        // Bottom Interlock Pressure & Owner Clearance Telemetry Card
        int ty = by + bh + 6;
        int th = 44;
        GCGuiTheme.drawOledPanel(graphics, bx, ty, bw, th, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CHAMBER INTERLOCK PRESSURE"),
                bx + 6, ty + 5, GCGuiTheme.CYAN, 0.70F, 0, bw - 12);
        graphics.fill(bx + 6, ty + 14, bx + bw - 6, ty + 20, 0xFF0A111A);
        graphics.fill(bx + 7, ty + 15, bx + bw - 7, ty + 19, GCGuiTheme.EMERALD);
        GCGuiTheme.drawOutline(graphics, bx + 6, ty + 14, bw - 12, 6, 0xFF28435C);

        String ownerName = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getGameProfile().getName() : "???";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.AIRLOCK_OWNER, ownerName),
                bx + bw / 2, ty + 26, GCGuiTheme.TEXT_PRIMARY, 0.78F, 1, bw - 10);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("NASA DUAL-SEAL LOCK ACTIVE"),
                bx + bw / 2, ty + 35, GCGuiTheme.EMERALD, 0.66F, 1, bw - 10);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, GCGuiTheme.TEXT_PRIMARY, false);
    }
}
