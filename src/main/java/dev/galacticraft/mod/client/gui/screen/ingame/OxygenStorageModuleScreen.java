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
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.OxygenStorageModuleBlockEntity;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Modernized aerospace screen for the Oxygen Storage Module featuring a shaded pressurized
 * horizontal cryogenic O2 vessel, scissor-clipped gas bar, and live capacity telemetry.
 */
@Environment(EnvType.CLIENT)
public class OxygenStorageModuleScreen extends GCMachineScreen<OxygenStorageModuleBlockEntity, MachineMenu<OxygenStorageModuleBlockEntity>> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 156;
    private static final int OLED_H = 74;

    public OxygenStorageModuleScreen(MachineMenu<OxygenStorageModuleBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        FluidResourceSlot slot = this.menu.fluidStorage.slot(OxygenStorageModuleBlockEntity.OXYGEN_TANK);
        long amount = slot.getAmount();
        long capacity = Math.max(1L, slot.getCapacity());
        float ratio = Mth.clamp((float) ((double) amount / (double) capacity), 0.0F, 1.0F);
        boolean hasGas = amount > 0;

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, hasGas ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        int sx = bx + 25;
        int sy = by;
        RenderSystem.enableBlend();
        graphics.blit(GCGuiSprites.OXYGEN_STORAGE, sx, sy, 0, 0, 106, 74, 106, 74);
        RenderSystem.disableBlend();

        // Scissor-clipped pressurized horizontal O2 gauge bar
        int barX = bx + 18;
        int barY = by + 51;
        int barW = OLED_W - 36;
        int barH = 8;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, GCGuiTheme.OLED_BORDER, false);
        int fillW = Math.round(barW * ratio);
        if (fillW > 0) {
            graphics.enableScissor(barX, barY, barX + barW, barY + barH);
            graphics.fillGradient(barX, barY, barX + fillW, barY + barH, 0xFF6BF0FF, 0xFF147D9E);
            int shimmerX = barX + Math.floorMod(Math.round(animSeconds * 26.0F), Math.max(6, fillW));
            graphics.fill(shimmerX, barY, shimmerX + 3, barY + barH, 0x44FFFFFF);
            graphics.disableScissor();
        }

        Component currentOxygen = Component.translatable(Translations.Ui.CURRENT_OXYGEN, amount);
        Component maxOxygen = Component.translatable(Translations.Ui.MAX_OXYGEN, capacity);
        GCGuiTheme.drawScaledText(graphics, this.font, currentOxygen, bx + OLED_W / 2, by + 6, GCGuiTheme.CYAN, 0.78F, 1, OLED_W - 10);
        GCGuiTheme.drawScaledText(graphics, this.font, maxOxygen, bx + OLED_W / 2, by + 62, GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 10);
    }
}
