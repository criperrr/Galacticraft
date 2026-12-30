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
import dev.galacticraft.mod.content.block.entity.machine.ElectricFurnaceBlockEntity;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/**
 * Modernized aerospace screen for the Electric Furnace featuring the 1:1 uncropped muffle
 * furnace sprite, glowing Kanthal side coils, dual analog temperature needles, input slot
 * mounted dead-center in the hearth, and external right-corner output slot.
 */
@Environment(EnvType.CLIENT)
public class ElectricFurnaceScreen extends GCMachineScreen<ElectricFurnaceBlockEntity, RecipeMachineMenu<SingleRecipeInput, SmeltingRecipe, ElectricFurnaceBlockEntity>> {
    private static final int OLED_X = 32;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 120;
    private static final int OLED_H = 86;

    public ElectricFurnaceScreen(RecipeMachineMenu<SingleRecipeInput, SmeltingRecipe, ElectricFurnaceBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 204;
        this.imageHeight = 196;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == ElectricFurnaceBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == ElectricFurnaceBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == ElectricFurnaceBlockEntity.INPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        // Exact edge-to-edge conduits: Cap (24) -> OLED (32) and OLED (152) -> Output (174)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 46, 8, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 22, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 104x74 muffle furnace sprite (input slot sits dead-center at sx+44, sy+28 = 84, 49)
        int sx = bx + 8;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ELECTRIC_FURNACE, sx, sy, 104, 74);

        if (active) {
            float gl = 0.55F + 0.35F * Mth.sin(animSeconds * 4.5F);
            int chamberAlpha = Math.round(76.0F * gl);
            graphics.fill(sx + 20, sy + 19, sx + 84, sy + 56, (chamberAlpha << 24) | 0xFF6C18);
            int coilAlpha = Math.round(255.0F * gl);
            int coilCol = (coilAlpha << 24) | 0xFFE06C;
            for (int cy = 22; cy < 52; cy += 5) {
                graphics.fill(sx + 21, sy + cy, sx + 32, sy + cy + 2, coilCol);
                graphics.fill(sx + 72, sy + cy, sx + 83, sy + cy + 2, coilCol);
            }
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 14.0F, sy + 62.0F, 3.0F, active ? -0.6F : -2.3F, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawDialNeedle(graphics, sx + 90.0F, sy + 62.0F, 3.0F, active ? -0.4F : -2.3F, GCGuiTheme.CORAL);

        // Clean bottom progress bar + percentage strictly below the 74px sprite
        int barX = bx + 6;
        int barY = by + 77;
        int barW = OLED_W - 44;
        graphics.fill(barX, barY, barX + barW, barY + 5, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 5, GCGuiTheme.AMBER_HOT, GCGuiTheme.AMBER);
        }
        GCGuiTheme.drawScaledText(graphics, this.font,
                active ? Component.literal(Math.round(ratio * 100.0F) + "%") : Component.translatable("gui.galacticraft.machine.idle"),
                bx + OLED_W - 6, by + 76, active ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.72F, 2, 34);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 182, this.topPos + 68, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
