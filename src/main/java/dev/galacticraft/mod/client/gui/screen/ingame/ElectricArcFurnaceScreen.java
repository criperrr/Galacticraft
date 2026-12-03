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
import dev.galacticraft.machinelib.api.menu.RecipeMachineMenu;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.ElectricArcFurnaceBlockEntity;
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
 * Modernized aerospace screen for the Electric Arc Furnace featuring a high-voltage graphite
 * plasma arc crucible with mounted ore input and dual external output slots on the right.
 */
@Environment(EnvType.CLIENT)
public class ElectricArcFurnaceScreen extends GCMachineScreen<ElectricArcFurnaceBlockEntity, RecipeMachineMenu<SingleRecipeInput, BlastingRecipe, ElectricArcFurnaceBlockEntity>> {
    public ElectricArcFurnaceScreen(RecipeMachineMenu<SingleRecipeInput, BlastingRecipe, ElectricArcFurnaceBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.capacitorX = 8;
        this.capacitorY = 17;
        this.capacitorHeight = 42;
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

        // Exact edge-to-edge conduits: Cap (24) -> OLED (32), OLED (100) -> Output1 (107), Output1 (125) -> Output2 (133)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 41, 8, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 100, this.topPos + 41, 7, GCGuiTheme.EMERALD, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 125, this.topPos + 41, 8, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + 32;
        int by = this.topPos + 18;
        int bw = 68;
        int bh = 58;
        GCGuiTheme.drawOledPanel(graphics, bx, by, bw, bh, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        graphics.enableScissor(bx + 1, by + 1, bx + bw - 1, by + bh - 1);
        RenderSystem.enableBlend();
        graphics.blit(GCGuiSprites.ELECTRIC_ARC_FURNACE, bx - 18, by - 8, 0, 0, 104, 74, 104, 74);
        RenderSystem.disableBlend();
        if (active) {
            // Live violet-cyan plasma arc discharge crackling between graphite electrodes
            int arcY = by + 22 + Math.round(Mth.sin(animSeconds * 16.0F) * 4.0F);
            GCGuiTheme.drawSegment(graphics, bx + 36, by + 16, bx + 56, arcY, 2, GCGuiTheme.CYAN);
            GCGuiTheme.drawSegment(graphics, bx + 38, by + 17, bx + 54, arcY, 1, 0xFFFFFFFF);
        }
        graphics.disableScissor();

        int barX = bx + 5;
        int barY = by + 48;
        int barW = bw - 10;
        graphics.fill(barX, barY, barX + barW, barY + 5, 0xFF0E1520);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 5, GCGuiTheme.CYAN, GCGuiTheme.INDIGO);
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(active ? "ARC 2800K" : "STANDBY"),
                bx + bw - 4, by + 5, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.7F, 2, 42);
    }
}
