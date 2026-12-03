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

import dev.galacticraft.machinelib.api.menu.RecipeMachineMenu;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.ElectricCompressorBlockEntity;
import dev.galacticraft.mod.recipe.CompressingRecipe;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingInput;

/**
 * Modernized aerospace screen for the Electric Compressor featuring the 1:1 uncropped dual-solenoid
 * electromagnetic forging press sprite, animated vertical ram, pulsing cyan coils, dual analog
 * dials, and dual external right-corner output ports.
 */
@Environment(EnvType.CLIENT)
public class ElectricCompressorScreen extends GCMachineScreen<ElectricCompressorBlockEntity, RecipeMachineMenu<CraftingInput, CompressingRecipe, ElectricCompressorBlockEntity>> {
    private static final int OLED_X = 82;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 110;
    private static final int OLED_H = 86;

    public ElectricCompressorScreen(RecipeMachineMenu<CraftingInput, CompressingRecipe, ElectricCompressorBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 196;
        this.capacitorX = 4;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == ElectricCompressorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index >= ElectricCompressorBlockEntity.OUTPUT_SLOTS && slot.index < ElectricCompressorBlockEntity.OUTPUT_SLOTS + ElectricCompressorBlockEntity.OUTPUT_LENGTH) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        // Exact edge-to-edge conduits: 3x3 Grid (77) -> OLED (82), OLED (192) -> Dual Outputs (201)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 77, this.topPos + 52, 5, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 42, 9, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 66, 9, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 104x74 electromagnetic forging press sprite
        int sx = bx + 3;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ELECTRIC_COMPRESSOR, sx, sy, 104, 74);

        // Animated electromagnetic ram + twin cyan solenoid power arcs + dual dial needles
        float wave = Mth.sin(animSeconds * 3.8F) * 0.5F + 0.5F;
        int ram = active ? Math.round(wave * wave * 10.0F) : 2;
        graphics.fill(sx + 45, sy + 16, sx + 59, sy + 18 + ram, 0xFF52647E);
        graphics.fill(sx + 41, sy + 18 + ram, sx + 63, sy + 23 + ram, 0xFFC8DEF4);
        if (active) {
            int py = sy + 18 + Math.floorMod(Math.round(animSeconds * 24.0F), 32);
            graphics.fill(sx + 8, py, sx + 20, py + 2, 0xA682F5FF);
            graphics.fill(sx + 84, py, sx + 96, py + 2, 0xA682F5FF);
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 20.0F, sy + 9.0F, 2.4F, active ? -0.6F : -2.3F, GCGuiTheme.CYAN);
        GCGuiTheme.drawDialNeedle(graphics, sx + 84.0F, sy + 9.0F, 2.4F, active ? -0.5F : -2.3F, GCGuiTheme.AMBER_HOT);

        // Clean bottom progress gauge strictly below the 74px sprite
        int barX = bx + 6;
        int barY = by + 77;
        int barW = OLED_W - 12;
        graphics.fill(barX, barY, barX + barW, barY + 5, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 5, GCGuiTheme.CYAN, GCGuiTheme.EMERALD);
        }

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 209, this.topPos + 80, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
