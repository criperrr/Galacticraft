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

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.component.TelemetryData;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.TelemetryAnalyzerBlockEntity;
import dev.galacticraft.mod.research.ResearchDomain;
import dev.galacticraft.mod.screen.TelemetryAnalyzerMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Modernized aerospace screen for the Flight Telemetry Analyzer featuring the 1:1 uncropped
 * dual-reel magnetic tape console sprite, spinning tape reels, animated indigo telemetry
 * oscilloscope waveform, mounted data-drive deck, sample/reagent bays, and right-corner output.
 */
@Environment(EnvType.CLIENT)
public class TelemetryAnalyzerScreen extends GCMachineScreen<TelemetryAnalyzerBlockEntity, TelemetryAnalyzerMenu> {
    private static final int OLED_X = 30;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 156;
    private static final int OLED_H = 92;

    public TelemetryAnalyzerScreen(TelemetryAnalyzerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == TelemetryAnalyzerBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == TelemetryAnalyzerBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (slot.index == TelemetryAnalyzerBlockEntity.DATA_DRIVE_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == TelemetryAnalyzerBlockEntity.DATA_DRIVE_SLOT
                || slot.index == TelemetryAnalyzerBlockEntity.SAMPLE_SLOT
                || slot.index == TelemetryAnalyzerBlockEntity.REAGENT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        float frac = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;

        ItemStack drive = this.menu.itemStorage.getItem(TelemetryAnalyzerBlockEntity.DATA_DRIVE_SLOT);
        TelemetryData telemetry = drive.get(GCDataComponents.TELEMETRY_DATA);
        boolean hasDrive = telemetry != null;

        // Exact edge-to-edge conduits: Cap (24) -> Tape Console OLED (30), OLED (186) -> Output (200)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 46, 6, GCGuiTheme.INDIGO, active || hasDrive, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 14, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.INDIGO : (hasDrive ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER), true);

        // 1:1 uncropped 116x76 dual-reel magnetic tape analyzer sprite (Drive deck mounted at sx+9, sy+17 = 63, 37)
        int sx = bx + 24;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TELEMETRY_ANALYZER, sx, sy, 116, 76);

        // Spinning 3-spoke magnetic tape reels at sx+40 & sx+76, sy+24
        float reelAng = active ? animSeconds * 3.0F : 0.2F;
        GCGuiTheme.drawSpinnerBlades(graphics, sx + 40.0F, sy + 24.0F, 3, 7.5F, reelAng, 0xFFC8DCF2, 0xFF7A94B2, 0xFFE6F6FF);
        GCGuiTheme.drawSpinnerBlades(graphics, sx + 76.0F, sy + 24.0F, 3, 7.5F, reelAng, 0xFFC8DCF2, 0xFF7A94B2, 0xFFE6F6FF);

        // Animated indigo carrier oscilloscope waveform inside tape console bottom display (sx+12..104, sy+61)
        if (active || hasDrive) {
            int waveCol = hasDrive && telemetry.isThermalFailureBlackBox() ? GCGuiTheme.AMBER_HOT : GCGuiTheme.INDIGO;
            for (int wx = 0; wx < 90; wx += 2) {
                float amp = active ? 4.2F : 1.5F;
                int wy = sy + 61 + Math.round(Mth.sin(wx * 0.25F + animSeconds * 7.0F) * amp);
                graphics.fill(sx + 12 + wx, wy, sx + 14 + wx, wy + 1, waveCol);
            }
        }

        // Progress bar + decoded black-box telemetry / SP yield strip strictly below the 76px sprite
        int pBarX = bx + 6;
        int pBarY = by + 78;
        int pBarW = OLED_W - 12;
        graphics.fill(pBarX, pBarY, pBarX + pBarW, pBarY + 3, 0xFF0A121C);
        if (frac > 0.0F) {
            graphics.fillGradient(pBarX, pBarY, pBarX + Math.round(pBarW * frac), pBarY + 3, GCGuiTheme.INDIGO, GCGuiTheme.CYAN);
        }

        String readout;
        int col;
        if (telemetry != null) {
            col = telemetry.isThermalFailureBlackBox() ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CYAN;
            String detail = !telemetry.gasCompositionSummary().isEmpty() ? telemetry.gasCompositionSummary() : telemetry.eventType().displayName();
            readout = telemetry.planetName() + " " + telemetry.qualityPct() + "% • " + detail;
        } else if (this.menu.getForecastPhaseOrdinal() > 0) {
            boolean activeEvt = this.menu.getForecastPhaseOrdinal() == 2;
            col = activeEvt ? GCGuiTheme.CORAL : GCGuiTheme.AMBER;
            String satTag = this.menu.getForecastOrbitalFlag() > 0 ? "SAT" : "LOCAL";
            boolean hideTimer = dev.galacticraft.mod.client.difficulty.ClientDifficultyState.getCurrentDifficulty()
                    == dev.galacticraft.api.difficulty.GCModDifficulty.HARDCORE
                    || this.menu.getForecastEtaSeconds() < 0;
            readout = hideTimer
                    ? (activeEvt ? "ALERT ACTIVE [" : "FORECAST [") + satTag + "]"
                    : (activeEvt ? "ALERT ACTIVE " : "FORECAST ") + this.menu.getForecastEtaSeconds() + "s [" + satTag + "]";
        } else if (this.menu.getLastSpAwarded() > 0) {
            ResearchDomain[] doms = ResearchDomain.values();
            ResearchDomain dom = doms[Math.floorMod(this.menu.getLastDomainOrdinal(), doms.length)];
            col = dom.colorArgb();
            readout = "+" + this.menu.getLastSpAwarded() + "SP  +" + this.menu.getLastDomainAwarded() + " " + dom.shortCode();
        } else {
            col = GCGuiTheme.TEXT_MUTED;
            readout = this.menu.getForecastOrbitalFlag() > 0
                    ? "ORBITAL SAT LINK • NOMINAL"
                    : "INSERT RECORDED DATA DRIVE";
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(readout), bx + OLED_W / 2, by + 83, col, 0.65F, 1, OLED_W - 10);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 208, this.topPos + 68, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
