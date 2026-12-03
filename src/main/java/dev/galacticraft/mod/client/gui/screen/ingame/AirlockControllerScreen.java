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
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.screen.AirlockControllerMenu;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Modernized aerospace console screen for the Airlock Controller featuring a brushed titanium
 * chassis, recessed Dark-OLED blast-door cutaway viewport, and owner clearance badge.
 */
public class AirlockControllerScreen extends AbstractContainerScreen<AirlockControllerMenu> {
    public AirlockControllerScreen(AirlockControllerMenu abstractContainerMenu, Inventory inventory, Component component) {
        super(abstractContainerMenu, inventory, component);
        this.imageWidth = 176;
        this.imageHeight = 140;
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
        GCGuiTheme.drawStatusLed(graphics, this.leftPos + 8, this.topPos + 6, GCGuiTheme.CYAN, animSeconds);

        int bx = this.leftPos + 10;
        int by = this.topPos + 22;
        int bw = this.imageWidth - 20;
        int bh = 86;
        GCGuiTheme.drawOledPanel(graphics, bx, by, bw, bh, GCGuiTheme.CYAN, true);

        RenderSystem.enableBlend();
        graphics.blit(GCGuiSprites.AIRLOCK, bx + (bw - 104) / 2, by + 6, 0, 0, 104, 74, 104, 74);
        RenderSystem.disableBlend();

        GCGuiTheme.drawOledPanel(graphics, bx, by + bh + 6, bw, 18, GCGuiTheme.OLED_BORDER, false);
        String ownerName = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getGameProfile().getName() : "???";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.AIRLOCK_OWNER, ownerName),
                bx + bw / 2, by + bh + 12, GCGuiTheme.TEXT_PRIMARY, 0.8F, 1, bw - 10);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, GCGuiTheme.TEXT_PRIMARY, false);
    }
}
