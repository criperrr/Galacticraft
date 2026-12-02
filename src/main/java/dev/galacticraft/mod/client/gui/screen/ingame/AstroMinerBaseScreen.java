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

import dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity;
import dev.galacticraft.mod.network.c2s.AstroMinerBaseActionPayload;
import dev.galacticraft.mod.screen.AstroMinerBaseMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Clean telemetry and control screen for the {@code 2x2x2} Astro Miner Docking Base.
 */
public class AstroMinerBaseScreen extends AbstractContainerScreen<AstroMinerBaseMenu> {
    public AstroMinerBaseScreen(AstroMinerBaseMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.inventoryLabelY = 163;
    }

    @Override
    protected void init() {
        super.init();
        int btnY = this.topPos + 35;
        this.addRenderableWidget(Button.builder(
                Component.translatable("ui.galacticraft.astro_miner_base.deploy"),
                btn -> sendAction(AstroMinerBaseBlockEntity.ACTION_DEPLOY_OR_RESUME)
        ).bounds(this.leftPos + 8, btnY, 42, 13).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("ui.galacticraft.astro_miner_base.pause"),
                btn -> sendAction(AstroMinerBaseBlockEntity.ACTION_PAUSE)
        ).bounds(this.leftPos + 52, btnY, 42, 13).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("ui.galacticraft.astro_miner_base.recall"),
                btn -> sendAction(AstroMinerBaseBlockEntity.ACTION_RECALL)
        ).bounds(this.leftPos + 96, btnY, 44, 13).build());
    }

    private void sendAction(int action) {
        ClientPlayNetworking.send(new AstroMinerBaseActionPayload(this.menu.blockPos, action));
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        // Dark aerospace console backdrop
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF1E242E);
        graphics.renderOutline(x, y, this.imageWidth, this.imageHeight, 0xFF5A687A);
        // Header strip
        graphics.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 50, 0xFF141820);

        // Wide Base Energy bar (x+8..x+140, y+15..y+23)
        long energy = this.menu.getBaseEnergy();
        int barX = x + 8;
        int barY = y + 15;
        int barW = 132;
        int barH = 8;
        int fillW = (int) Math.clamp((energy * barW) / AstroMinerBaseBlockEntity.ENERGY_CAPACITY, 0L, barW);
        int fillColor = energy < 15_000L ? 0xFFE5534B : (energy < 60_000L ? 0xFFE8B43C : 0xFF3FD968);
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF252B36);
        if (fillW > 0) {
            graphics.fill(barX, barY, barX + fillW, barY + barH, fillColor);
        }
        graphics.renderOutline(barX, barY, barW, barH, 0xFF4C596E);

        // Battery charging slot highlight box at (149, 28)
        graphics.fill(x + 149, y + 28, x + 167, y + 46, 0xFF222C2A);
        graphics.renderOutline(x + 149, y + 28, 18, 18, 0xFF3FD968);

        // Draw slot backgrounds for 54 ore slots + 27 player + 9 hotbar
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(graphics, x + 7 + col * 18, y + 51 + row * 18);
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(graphics, x + 7 + col * 18, y + 173 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBox(graphics, x + 7 + col * 18, y + 231);
        }
    }

    private static void drawSlotBox(GuiGraphics graphics, int sx, int sy) {
        graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF2B323E);
        graphics.renderOutline(sx, sy, 18, 18, 0xFF424D5E);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 5, 0xFFE6EEF8, false);
        long energy = this.menu.getBaseEnergy();
        String energyStr = String.format("%.1fk/%.0fk E", energy / 1000.0, AstroMinerBaseBlockEntity.ENERGY_CAPACITY / 1000.0);
        int ew = this.font.width(energyStr);
        graphics.drawString(this.font, energyStr, 8 + (132 - ew) / 2, 15, 0xFFFFFFFF, true);

        graphics.drawString(this.font, "PWR", 150, 17, 0xFF66E88A, false);

        String statusLine;
        int statusColor = 0xFF9AC8FF;
        if (!this.menu.hasLinkedMiner()) {
            statusLine = Component.translatable("ui.galacticraft.astro_miner_base.unlinked").getString();
        } else {
            var phase = this.menu.getMinerPhase();
            if (phase == dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase.LOW_POWER) {
                statusColor = 0xFFFF7A6B;
            } else if (phase == dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase.UNLOADING) {
                statusColor = 0xFF6CF29E;
            }
            statusLine = phase.name()
                    + " | Ast:" + this.menu.getAsteroidsCompleted()
                    + " | Bat:" + this.menu.getMinerEnergyPct() + "%";
        }
        String clippedStatus = this.font.plainSubstrByWidth(statusLine, 136);
        graphics.drawString(this.font, clippedStatus, 8, 25, statusColor, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0xFFB8C4D4, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int barX = this.leftPos + 8;
        int barY = this.topPos + 15;
        if (mouseX >= barX && mouseX <= barX + 132 && mouseY >= barY && mouseY <= barY + 8) {
            long energy = this.menu.getBaseEnergy();
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal("Base Energy: " + energy + " / " + AstroMinerBaseBlockEntity.ENERGY_CAPACITY + " E"),
                    Component.literal("Connect cables or insert a battery in the PWR slot")
            ), mouseX, mouseY);
        } else {
            this.renderTooltip(graphics, mouseX, mouseY);
        }
    }
}
