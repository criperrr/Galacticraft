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
import dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase;
import dev.galacticraft.mod.network.c2s.AstroMinerBaseActionPayload;
import dev.galacticraft.mod.screen.AstroMinerBaseMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Modernized V4 Aerospace Hangar &amp; Ore Stock Console ({@code 294x256}) for the {@code 2x2x2}
 * Astro Miner Docking Base, combining all 54 live ore slots, metallic command buttons, and a
 * side Dark-OLED drone hangar bay with the 1:1 shaded Astro Miner sprite and live telemetry.
 */
public class AstroMinerBaseScreen extends AbstractContainerScreen<AstroMinerBaseMenu> {
    private static final int SCREEN_W = 294;
    private static final int SCREEN_H = 256;

    public AstroMinerBaseScreen(AstroMinerBaseMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.inventoryLabelY = 163;
    }

    private void sendAction(int action) {
        ClientPlayNetworking.send(new AstroMinerBaseActionPayload(this.menu.blockPos, action));
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int btnY = this.topPos + 34;
            if (inBox(mouseX, mouseY, this.leftPos + 8, btnY, 42, 13)) {
                sendAction(AstroMinerBaseBlockEntity.ACTION_DEPLOY_OR_RESUME);
                return true;
            }
            if (inBox(mouseX, mouseY, this.leftPos + 52, btnY, 42, 13)) {
                sendAction(AstroMinerBaseBlockEntity.ACTION_PAUSE);
                return true;
            }
            if (inBox(mouseX, mouseY, this.leftPos + 96, btnY, 44, 13)) {
                sendAction(AstroMinerBaseBlockEntity.ACTION_RECALL);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, partialTick);
        boolean linked = this.menu.hasLinkedMiner();
        SimPhase phase = linked ? this.menu.getMinerPhase() : SimPhase.DOCKED_IDLE;
        boolean mining = linked && phase == SimPhase.MINING_ASTEROID;
        boolean lowPower = linked && phase == SimPhase.LOW_POWER;

        // Brushed aerospace titanium chassis + breathing status LED
        GCGuiTheme.drawChassis(graphics, x, y, SCREEN_W, SCREEN_H);
        GCGuiTheme.drawStatusLed(graphics, x + 8, y + 6, lowPower ? GCGuiTheme.CORAL : (linked ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER), animSeconds);

        // Left Telemetry & Command Deck OLED (x+6..144, y+18..49)
        GCGuiTheme.drawOledPanel(graphics, x + 6, y + 18, 138, 31, GCGuiTheme.OLED_BORDER, false);

        // Wide Base Energy bar
        long energy = this.menu.getBaseEnergy();
        int barX = x + 9;
        int barY = y + 21;
        int barW = 132;
        int barH = 8;
        int fillW = (int) Math.clamp((energy * barW) / AstroMinerBaseBlockEntity.ENERGY_CAPACITY, 0L, barW);
        int fillColor = energy < 15_000L ? GCGuiTheme.CORAL : (energy < 60_000L ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD);
        graphics.fill(barX, barY, barX + barW, barY + barH, GCGuiTheme.OLED_BG);
        if (fillW > 0) {
            graphics.fill(barX, barY, barX + fillW, barY + barH, fillColor);
        }
        GCGuiTheme.drawOutline(graphics, barX, barY, barW, barH, 0xFF4C596E);

        // 3 Metallic Aerospace Command Buttons (DEPLOY / PAUSE / RECALL)
        int btnY = y + 34;
        drawCmdBtn(graphics, x + 8, btnY, 42, 13, Component.translatable("ui.galacticraft.astro_miner_base.deploy"), mouseX, mouseY, mining, GCGuiTheme.EMERALD);
        drawCmdBtn(graphics, x + 52, btnY, 42, 13, Component.translatable("ui.galacticraft.astro_miner_base.pause"), mouseX, mouseY, linked && phase == SimPhase.PAUSED, GCGuiTheme.AMBER_HOT);
        drawCmdBtn(graphics, x + 96, btnY, 44, 13, Component.translatable("ui.galacticraft.astro_miner_base.recall"), mouseX, mouseY, linked && phase == SimPhase.RETURNING_TO_BASE, GCGuiTheme.CYAN);

        // Battery charging slot chamfered energy well at (150, 29)
        GCGuiTheme.drawSlotWell(graphics, x + 150, y + 29, GCGuiTheme.SlotRole.ENERGY, false);

        // 54 Ore Stock Slots Tray (6x9) + Player Inventory Tray
        GCGuiTheme.drawOledPanel(graphics, x + 5, y + 50, 9 * 18 + 4, 6 * 18 + 3, GCGuiTheme.OLED_BORDER, false);
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                GCGuiTheme.drawSlotWell(graphics, x + 8 + col * 18, y + 52 + row * 18, GCGuiTheme.SlotRole.OUTPUT, false);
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

        // Right Wing: 1:1 Shaded Astro Miner Hangar Viewport (x+176..288, y+18..110, 112x92)
        int hx = x + 176;
        int hy = y + 18;
        int hw = 112;
        int hh = 92;
        GCGuiTheme.drawOledPanel(graphics, hx, hy, hw, hh, lowPower ? GCGuiTheme.CORAL : GCGuiTheme.AMBER, true);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ASTRO_MINER, hx + 4, hy + 4, 104, 74);
        if (mining) {
            int len = 9 + Math.round((Mth.sin(animSeconds * 4.5F) * 0.5F + 0.5F) * 7.0F);
            graphics.fill(hx + 85, hy + 29, hx + 85 + len, hy + 31, 0xFF62F2FF);
            graphics.fill(hx + 85, hy + 40, hx + 85 + len, hy + 42, 0xFF62F2FF);
        }
        String phaseBadge = linked ? phase.name() : "UNLINKED";
        int phaseCol = lowPower ? GCGuiTheme.CORAL : (mining ? GCGuiTheme.EMERALD : (linked ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(phaseBadge), hx + hw / 2, hy + 81, phaseCol, 0.72F, 1, hw - 8);

        // Right Wing Bottom: Drone Mission Telemetry Deck (x+176..288, y+114..248, 112x134)
        int ty = y + 114;
        int th = 134;
        GCGuiTheme.drawOledPanel(graphics, hx, ty, hw, th, GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("DRONE TELEMETRY"), hx + hw / 2, ty + 6, GCGuiTheme.AMBER_HOT, 0.76F, 1, hw - 8);
        graphics.fill(hx + 6, ty + 16, hx + hw - 6, ty + 17, 0xFF233246);

        drawTelemetryRow(graphics, hx + 6, ty + 24, hw - 12, "STATUS", linked ? phase.name() : "OFFLINE", phaseCol);
        drawTelemetryRow(graphics, hx + 6, ty + 42, hw - 12, "ASTEROIDS", String.valueOf(this.menu.getAsteroidsCompleted()), GCGuiTheme.CYAN);
        drawTelemetryRow(graphics, hx + 6, ty + 60, hw - 12, "MINED", String.valueOf(this.menu.getTotalBlocksMined()), GCGuiTheme.TEXT_PRIMARY);
        drawTelemetryRow(graphics, hx + 6, ty + 78, hw - 12, "DRONE BAT", this.menu.getMinerEnergyPct() + "%", GCGuiTheme.AMBER_HOT);
        drawTelemetryRow(graphics, hx + 6, ty + 96, hw - 12, "DEPOSITS", String.valueOf(this.menu.getPendingDeposits()), GCGuiTheme.EMERALD);

        int batW = hw - 12;
        graphics.fill(hx + 6, ty + 116, hx + 6 + batW, ty + 123, 0xFF0A111A);
        int bFill = Math.round(batW * Mth.clamp(this.menu.getMinerEnergyPct() / 100.0F, 0.0F, 1.0F));
        if (bFill > 0) {
            graphics.fill(hx + 6, ty + 116, hx + 6 + bFill, ty + 123, this.menu.getMinerEnergyPct() < 20 ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD);
        }
        GCGuiTheme.drawOutline(graphics, hx + 6, ty + 116, batW, 7, 0xFF2A3E58);
    }

    private void drawCmdBtn(GuiGraphics g, int x, int y, int w, int h, Component lbl, int mx, int my, boolean active, int accent) {
        boolean hov = inBox(mx, my, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(g, x, y, w, h, hov, active, accent);
        GCGuiTheme.drawScaledText(g, this.font, lbl, x + w / 2, y + 4, active || hov ? accent : GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, w - 4);
    }

    private void drawTelemetryRow(GuiGraphics g, int x, int y, int w, String label, String value, int valueColor) {
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), x, y, GCGuiTheme.TEXT_MUTED, 0.70F, 0, w / 2);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(value), x + w, y, valueColor, 0.72F, 2, w / 2 + 12);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 16, 5, GCGuiTheme.TEXT_PRIMARY, false);
        long energy = this.menu.getBaseEnergy();
        String energyStr = String.format("%.1fk/%.0fk E", energy / 1000.0, AstroMinerBaseBlockEntity.ENERGY_CAPACITY / 1000.0);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(energyStr), 75, 22, GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, 128);
        graphics.drawString(this.font, "PWR", 150, 18, GCGuiTheme.EMERALD, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, GCGuiTheme.TEXT_MUTED, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int barX = this.leftPos + 9;
        int barY = this.topPos + 21;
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
