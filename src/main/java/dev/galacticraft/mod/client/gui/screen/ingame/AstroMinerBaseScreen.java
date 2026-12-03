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
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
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
        float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, partialTick);

        // Brushed aerospace titanium chassis + breathing status LED
        GCGuiTheme.drawChassis(graphics, x, y, this.imageWidth, this.imageHeight);
        GCGuiTheme.drawStatusLed(graphics, x + 8, y + 6, this.menu.hasLinkedMiner() ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER, animSeconds);

        // Telemetry OLED header box
        GCGuiTheme.drawOledPanel(graphics, x + 6, y + 17, 138, 32, GCGuiTheme.OLED_BORDER, false);

        // Wide Base Energy bar (x+8..x+140, y+19..y+27)
        long energy = this.menu.getBaseEnergy();
        int barX = x + 8;
        int barY = y + 19;
        int barW = 132;
        int barH = 7;
        int fillW = (int) Math.clamp((energy * barW) / AstroMinerBaseBlockEntity.ENERGY_CAPACITY, 0L, barW);
        int fillColor = energy < 15_000L ? GCGuiTheme.CORAL : (energy < 60_000L ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD);
        graphics.fill(barX, barY, barX + barW, barY + barH, GCGuiTheme.OLED_BG);
        if (fillW > 0) {
            graphics.fill(barX, barY, barX + fillW, barY + barH, fillColor);
        }
        GCGuiTheme.drawOutline(graphics, barX, barY, barW, barH, 0xFF4C596E);

        // Battery charging slot chamfered energy well at (150, 29)
        GCGuiTheme.drawSlotWell(graphics, x + 150, y + 29, GCGuiTheme.SlotRole.ENERGY, false);

        // Recessed trays & chamfered slot wells for 54 ore slots + 27 player + 9 hotbar
        GCGuiTheme.drawOledPanel(graphics, x + 5, y + 50, 9 * 18 + 4, 6 * 18 + 3, GCGuiTheme.OLED_BORDER, false);
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                GCGuiTheme.drawSlotWell(graphics, x + 8 + col * 18, y + 52 + row * 18, GCGuiTheme.SlotRole.GENERIC, false);
            }
        }
        GCGuiTheme.drawInventoryTray(graphics, x + 8, y + 174);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                GCGuiTheme.drawSlotWell(graphics, x + 8 + col * 18, y + 174 + row * 18, GCGuiTheme.SlotRole.GENERIC, false);
            }
        }
        for (int col = 0; col < 9; col++) {
            GCGuiTheme.drawSlotWell(graphics, x + 8 + col * 18, y + 232, GCGuiTheme.SlotRole.GENERIC, false);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 16, 5, GCGuiTheme.TEXT_PRIMARY, false);
        long energy = this.menu.getBaseEnergy();
        String energyStr = String.format("%.1fk/%.0fk E", energy / 1000.0, AstroMinerBaseBlockEntity.ENERGY_CAPACITY / 1000.0);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(energyStr), 74, 19, GCGuiTheme.TEXT_PRIMARY, 0.78F, 1, 128);

        graphics.drawString(this.font, "PWR", 150, 18, GCGuiTheme.EMERALD, false);

        String statusLine;
        int statusColor = GCGuiTheme.CYAN;
        if (!this.menu.hasLinkedMiner()) {
            statusLine = Component.translatable("ui.galacticraft.astro_miner_base.unlinked").getString();
        } else {
            var phase = this.menu.getMinerPhase();
            if (phase == dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase.LOW_POWER) {
                statusColor = GCGuiTheme.CORAL;
            } else if (phase == dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase.UNLOADING) {
                statusColor = GCGuiTheme.EMERALD;
            }
            statusLine = phase.name()
                    + " | Ast:" + this.menu.getAsteroidsCompleted()
                    + " | Bat:" + this.menu.getMinerEnergyPct() + "%";
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(statusLine), 8, 28, statusColor, 0.76F, 0, 134);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, GCGuiTheme.TEXT_MUTED, false);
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
