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
import dev.galacticraft.mod.content.block.entity.machine.ElectricArcFurnaceBlockEntity;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/**
 * Modernized aerospace screen for the Electric Arc Furnace featuring the 1:1 uncropped 3-phase
 * graphite electrode arc crucible sprite, crackling cyan plasma discharges, dual analog dials,
 * mounted crucible input slot, and dual external right-corner output ports.
 */
@Environment(EnvType.CLIENT)
public class ElectricArcFurnaceScreen extends GCMachineScreen<ElectricArcFurnaceBlockEntity, RecipeMachineMenu<SingleRecipeInput, BlastingRecipe, ElectricArcFurnaceBlockEntity>> {
    private static final int OLED_X = 32;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 120;
    private static final int OLED_H = 86;

    public ElectricArcFurnaceScreen(RecipeMachineMenu<SingleRecipeInput, BlastingRecipe, ElectricArcFurnaceBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 204;
        this.imageHeight = 196;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == ElectricArcFurnaceBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index >= ElectricArcFurnaceBlockEntity.OUTPUT_SLOTS && slot.index < ElectricArcFurnaceBlockEntity.OUTPUT_SLOTS + ElectricArcFurnaceBlockEntity.OUTPUT_LENGTH) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == ElectricArcFurnaceBlockEntity.INPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        // Exact edge-to-edge conduits: Cap (24) -> OLED (32), OLED (152) -> Dual Outputs (174)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 46, 8, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 42, 22, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 66, 22, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 104x74 arc crucible sprite (input slot dead-center at sx+44, sy+33 = 84, 54)
        int sx = bx + 8;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ELECTRIC_ARC_FURNACE, sx, sy, 104, 74);

        if (active) {
            graphics.fill(sx + 23, sy + 23, sx + 81, sy + 51, 0x2E38C4FF);
            int[] electrodes = {36, 52, 68};
            for (int ex : electrodes) {
                float jitter = Mth.sin(animSeconds * 22.0F + ex) * 3.0F;
                GCGuiTheme.drawSegment(graphics, sx + ex, sy + 22, sx + ex + jitter, sy + 26, 1, 0xFFB8F6FF);
                GCGuiTheme.drawSegment(graphics, sx + ex + jitter, sy + 26, sx + ex, sy + 30, 1, 0xFFFFFFFF);
            }
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 24.0F, sy + 62.0F, 3.0F, active ? -0.5F : -2.3F, GCGuiTheme.CYAN);
        GCGuiTheme.drawDialNeedle(graphics, sx + 80.0F, sy + 62.0F, 3.0F, active ? -0.4F : -2.3F, GCGuiTheme.AMBER_HOT);

        // Clean bottom progress bar + arc readout strictly below the 74px sprite
        int barX = bx + 6;
        int barY = by + 77;
        int barW = OLED_W - 52;
        graphics.fill(barX, barY, barX + barW, barY + 5, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 5, GCGuiTheme.CYAN, GCGuiTheme.INDIGO);
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(active ? "3200K ARC" : "STANDBY"),
                bx + OLED_W - 6, by + 76, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.68F, 2, 42);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 182, this.topPos + 80, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
