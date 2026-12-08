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

import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.WaterPurifierBlockEntity;
import dev.galacticraft.mod.screen.WaterPurifierMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized v4 NASA/SpaceX HUD for the ISS ECLSS Water Purifier:
 * Left-to-right flow from Energy + Ice/Filter/Acid Input -> 3-Stage RO + UV-C 254nm +
 * Borosilicate Sight-Glass hardware sprite -> Pure Water Output Tank + Mineral Byproduct.
 */
@Environment(EnvType.CLIENT)
public class WaterPurifierScreen extends GCMachineScreen<WaterPurifierBlockEntity, WaterPurifierMenu> {
    private static final int OLED_X = 68;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 102;
    private static final int OLED_H = 76;

    public WaterPurifierScreen(WaterPurifierMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 222;
        this.imageHeight = 200;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return switch (slot.index) {
            case WaterPurifierBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case WaterPurifierBlockEntity.SOLID_INPUT_SLOT,
                 WaterPurifierBlockEntity.FLUID_IN_CONTAINER_SLOT -> GCGuiTheme.SlotRole.INPUT;
            case WaterPurifierBlockEntity.FILTER_SLOT -> GCGuiTheme.SlotRole.UPGRADE;
            default -> GCGuiTheme.SlotRole.OUTPUT;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int roBar = this.menu.getRoPressureDeciBar();
        boolean active = roBar > 0 || progress > 0;
        float frac = Mth.clamp(progress / (float) maxProgress, 0.0F, 1.0F);
        int tier = this.menu.getFilterTier();
        int integrity = this.menu.getFilterIntegrityPct();

        // Exact edge-to-edge animated fluid conduits:
        // Left Acid/Contaminated Tank (x=64) -> OLED (x=68) -> Right Pure Water Tank (x=174)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 64, this.topPos + 46, 4, 0xFFB8E24B, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 46, 4, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 192, this.topPos + 31, 6, GCGuiTheme.EMERALD, active, animSeconds, false);

        // Central Dark-OLED 3-Stage ECLSS Hardware Display
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        int sx = bx + 3;
        int sy = by + 2;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.WATER_PURIFIER, sx, sy, 96, 72);

        // Animated Stage 1: RO Filter Tier indicator inside vessel window (sx+13..24, sy+30..43)
        int tierColor = switch (tier) {
            case 1 -> 0xFF8494A8;
            case 2 -> GCGuiTheme.CYAN;
            case 3 -> GCGuiTheme.INDIGO;
            default -> GCGuiTheme.CORAL;
        };
        if (tier > 0) {
            int barH = Math.max(2, Math.round(12.0F * (integrity / 100.0F)));
            graphics.fill(sx + 14, sy + 43 - barH, sx + 24, sy + 43, (tierColor & 0x00FFFFFF) | 0xA0000000);
        }

        // Animated Stage 2: UV-C 254nm Quartz Sterilization Glow (strict scissor inside quartz tube)
        if (active) {
            float pulse = 0.55F + 0.45F * Mth.sin(animSeconds * 3.0F);
            int haloAlpha = Math.round(78.0F * pulse);
            int coreAlpha = Math.round(215.0F * pulse);
            graphics.enableScissor(sx + 42, sy + 17, sx + 55, sy + 57);
            graphics.fill(sx + 42, sy + 17, sx + 55, sy + 57, (haloAlpha << 24) | 0x009B8CFF);
            graphics.fill(sx + 47, sy + 17, sx + 50, sy + 57, (coreAlpha << 24) | 0x00E4D8FF);
            // Traveling UV sterilization scan wave
            int waveY = sy + 56 - Math.floorMod(Math.round(animSeconds * 20.0F), 38);
            graphics.fill(sx + 42, waveY, sx + 55, waveY + 2, 0x90FFFFFF);
            graphics.disableScissor();
        }

        // Animated Stage 3: Borosilicate Pure Water Tank fill + rising micro-bubbles (strict scissor)
        long waterAmount = this.menu.fluidStorage.slot(WaterPurifierBlockEntity.PURE_WATER_OUTPUT_TANK).getAmount();
        float tankRatio = Mth.clamp(waterAmount / (float) WaterPurifierBlockEntity.PURE_WATER_TANK_CAPACITY, 0.0F, 1.0F);
        int fillH = Math.round(43.0F * Math.max(tankRatio, active ? 0.18F : 0.0F));
        if (fillH > 0) {
            graphics.enableScissor(sx + 66, sy + 15, sx + 89, sy + 59);
            int topY = sy + 59 - fillH;
            graphics.fill(sx + 66, topY, sx + 89, sy + 59, 0xAA29B6F6);
            graphics.fill(sx + 66, topY, sx + 89, topY + 1, 0xE0C8F4FF);
            if (active) {
                for (int i = 0; i < 4; i++) {
                    int bX = sx + 68 + ((i * 5) % 18);
                    int bY = sy + 57 - Math.floorMod(Math.round(animSeconds * 14.0F + i * 11), Math.max(4, fillH));
                    graphics.fill(bX, bY, bX + 2, bY + 2, 0xC8E8FCFF);
                }
            }
            graphics.disableScissor();
        }

        // Animated analog RO pressure dial needle over top gauge (sx+48, sy+6)
        float needleAngle = active ? (-2.1F + 2.8F * Mth.clamp(roBar / 800.0F, 0.0F, 1.0F) + 0.08F * Mth.sin(animSeconds * 3.5F)) : -2.2F;
        GCGuiTheme.drawDialNeedle(graphics, sx + 48.0F, sy + 6.0F, 4.0F, needleAngle, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED);

        // Progress Bar + Live ECLSS Telemetry Strip below OLED (y=98..113)
        int barX = this.leftPos + 46;
        int barY = this.topPos + 98;
        int barW = 146;
        graphics.fill(barX, barY, barX + barW, barY + 5, 0xFF080D14);
        GCGuiTheme.drawOutline(graphics, barX, barY, barW, 5, 0xFF2B3A4E);
        int fillW = Math.round((barW - 2) * frac);
        if (fillW > 0) {
            graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 4, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED);
        }

        String telemetry;
        if (active) {
            telemetry = String.format("T%d (%d%%) • %.1f bar • TDS %d->%.1f ppm",
                    tier, integrity, roBar / 10.0F, this.menu.getTdsInputPpm(), this.menu.getTdsOutputDeciPpm() / 10.0F);
        } else if (tier > 0) {
            telemetry = String.format("FILTER T%d (%d%%) • UV-C 254nm STANDBY", tier, integrity);
        } else {
            telemetry = "NO FILTER • DISTILLATION ONLY (1.0x)";
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(telemetry),
                this.leftPos + this.imageWidth / 2, this.topPos + 107,
                active ? GCGuiTheme.CYAN : (tier > 0 ? GCGuiTheme.TEXT_MUTED : GCGuiTheme.AMBER),
                0.66F, 1, this.imageWidth - 20);
    }
}
