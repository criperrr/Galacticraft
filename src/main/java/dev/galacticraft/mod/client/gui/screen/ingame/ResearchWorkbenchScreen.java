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
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.ResearchWorkbenchBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ResearchWorkbenchBlockEntity.PrototypeExperiment;
import dev.galacticraft.mod.network.c2s.ResearchMachineActionPayload;
import dev.galacticraft.mod.screen.ResearchWorkbenchMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Modernized V4 3-Axis Coupled Blueprint Tolerance Calibration Console ({@code 224x210}) for
 * {@code RESEARCH_WORKBENCH} (0 GJ/t), featuring a Dark-OLED holographic calibration projector,
 * dual-channel resonance oscilloscope with R/C/T lock indicators, graduated micrometer sliders,
 * and elevated aerospace action controls.
 */
@Environment(EnvType.CLIENT)
public class ResearchWorkbenchScreen extends GCMachineScreen<ResearchWorkbenchBlockEntity, ResearchWorkbenchMenu> {
    private static final int SCREEN_W = 224;
    private static final int SCREEN_H = 210;

    private static final int OLED_X = 36;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 152;
    private static final int OLED_H = 94;

    private static final int SLIDER_START_Y = 34;
    private static final int SLIDER_STEP_Y = 13;

    private float rigidity = 20.0F;
    private float conductivity = 80.0F;
    private float thermal = 22.0F;
    private int lastExpId = -1;
    private int draggingSlider = -1;

    public ResearchWorkbenchScreen(ResearchWorkbenchMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorHeight = 0;
        this.titleLabelX = 16;
        this.titleLabelY = 5;
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 116;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        int idx = slot.getContainerSlot();
        if (idx == ResearchWorkbenchBlockEntity.SPECIMEN_SLOT
                || idx == ResearchWorkbenchBlockEntity.CATALYST_SLOT
                || idx == ResearchWorkbenchBlockEntity.PAPER_SLOT) {
            return GCGuiTheme.SlotRole.INPUT;
        }
        if (idx == ResearchWorkbenchBlockEntity.PROTOTYPE_OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (idx == ResearchWorkbenchBlockEntity.METROLOGY_UPGRADE_SLOT
                || idx == ResearchWorkbenchBlockEntity.STYLUS_UPGRADE_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.GENERIC;
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        GCGuiTheme.drawStatusLed(graphics, 8, 6, this.getStatusLedColor(), this.lastAnimSeconds);
        graphics.drawString(this.font, "RESEARCH WORKBENCH", 16, 5, GCGuiTheme.TEXT_PRIMARY, false);
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int x = this.leftPos;
        int y = this.topPos;
        int expId = this.menu.getActiveExperimentId();
        PrototypeExperiment exp = ResearchWorkbenchBlockEntity.byId(expId);
        int metrology = this.menu.getMetrologyTier();
        boolean hasStylus = this.menu.getHasStylusFlag() != 0;

        if (expId != this.lastExpId) {
            this.lastExpId = expId;
            this.rigidity = 16.0F + ((expId * 23) % 24);
            this.conductivity = 84.0F - ((expId * 17) % 24);
            this.thermal = 18.0F + ((expId * 29) % 24);
        }

        // Top-right 0 GJ/t badge
        graphics.fill(x + SCREEN_W - 44, y + 4, x + SCREEN_W - 6, y + 13, 0xFF0D1E1B);
        GCGuiTheme.drawOutline(graphics, x + SCREEN_W - 44, y + 4, 38, 9, GCGuiTheme.EMERALD);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("0 GJ/t"), x + SCREEN_W - 25, y + 6, GCGuiTheme.EMERALD, 0.72F, 1, 34);

        // Edge-to-edge conduits from inputs (x=29) into OLED (x=36) and from OLED (x=188) to output (x=195)
        boolean active = exp != null;
        GCGuiTheme.drawPipeFlowH(graphics, x + 29, y + 32, 7, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, x + 29, y + 54, 7, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, x + 29, y + 76, 7, GCGuiTheme.INDIGO, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, x + 188, y + 32, 7, GCGuiTheme.EMERALD, active, animSeconds, false);

        if (this.menu.itemStorage.slot(ResearchWorkbenchBlockEntity.SPECIMEN_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ORE"), x + 20, y + 31, 0xFF536B85, 0.72F, 1, 16);
        }
        if (this.menu.itemStorage.slot(ResearchWorkbenchBlockEntity.CATALYST_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CAT"), x + 20, y + 53, 0xFF536B85, 0.72F, 1, 16);
        }
        if (this.menu.itemStorage.slot(ResearchWorkbenchBlockEntity.PAPER_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("PAP"), x + 20, y + 75, 0xFF536B85, 0.72F, 1, 16);
        }
        if (this.menu.itemStorage.slot(ResearchWorkbenchBlockEntity.METROLOGY_UPGRADE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("MET"), x + 204, y + 59, 0xFF5A7A8C, 0.72F, 1, 16);
        }
        if (this.menu.itemStorage.slot(ResearchWorkbenchBlockEntity.STYLUS_UPGRADE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CAD"), x + 204, y + 81, 0xFF5A7A8C, 0.72F, 1, 16);
        }

        int bx = x + OLED_X;
        int by = y + OLED_Y;
        int tol = metrology >= 1 ? 11 : 7;
        boolean showBands = metrology >= 2;
        int acc = exp != null ? computeAccuracy(exp, tol) : 0;
        boolean locked = exp != null && acc >= 88;

        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, locked ? GCGuiTheme.EMERALD : (active ? GCGuiTheme.INDIGO : GCGuiTheme.OLED_BORDER), true);

        if (exp == null) {
            // Standby Holographic Calibration Pedestal + wireframe spacecraft preview
            int holoX = bx + 8;
            int holoY = by + 8;
            int holoW = 54;
            int holoH = 78;
            GCGuiTheme.drawOledPanel(graphics, holoX, holoY, holoW, holoH, GCGuiTheme.INDIGO, false);
            drawHolographicWireframe(graphics, holoX, holoY, holoW, holoH, 0.0F, false, animSeconds);

            int infoX = bx + 68;
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("METROLOGY BENCH"), infoX, by + 12, GCGuiTheme.CYAN, 0.80F, 0, 78);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("STANDBY"), infoX, by + 23, GCGuiTheme.INDIGO, 0.74F, 0, 78);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Insert Raw Ore,"), infoX, by + 40, GCGuiTheme.TEXT_MUTED, 0.72F, 0, 78);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Catalyst & Paper"), infoX, by + 51, GCGuiTheme.TEXT_MUTED, 0.72F, 0, 78);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("to calibrate 3-axis"), infoX, by + 62, GCGuiTheme.TEXT_MUTED, 0.72F, 0, 78);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("blueprint tolerances."), infoX, by + 73, GCGuiTheme.TEXT_MUTED, 0.72F, 0, 78);
            renderUpgradeTooltips(mouseX, mouseY, x, y);
            return;
        }

        // Top-left compact holographic wireframe projector (38x28)
        int holoX = bx + 4;
        int holoY = by + 4;
        GCGuiTheme.drawOledPanel(graphics, holoX, holoY, 38, 26, locked ? GCGuiTheme.EMERALD : GCGuiTheme.INDIGO, false);
        drawHolographicWireframe(graphics, holoX, holoY, 38, 26, (100 - acc) / 100.0F, locked, animSeconds);

        // Top-right dual-channel resonance oscilloscope + R/C/T phase lock LEDs + FIT% (102x26)
        int oscX = bx + 45;
        int oscY = by + 4;
        int oscW = 103;
        int oscH = 26;
        GCGuiTheme.drawOledPanel(graphics, oscX, oscY, oscW, oscH, locked ? GCGuiTheme.EMERALD : 0xFF28435C, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(exp.shortName()), oscX + 3, oscY + 2, GCGuiTheme.TEXT_PRIMARY, 0.66F, 0, 56);

        boolean rOk = Math.abs(this.rigidity - exp.targetRigidity()) <= tol;
        boolean cOk = Math.abs(this.conductivity - exp.targetConductivity()) <= tol;
        boolean tOk = Math.abs(this.thermal - exp.targetThermal()) <= tol;
        drawMiniLed(graphics, oscX + 61, oscY + 2, "R", rOk);
        drawMiniLed(graphics, oscX + 70, oscY + 2, "C", cOk);
        drawMiniLed(graphics, oscX + 79, oscY + 2, "T", tOk);

        String accStr = acc + "%";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(accStr), oscX + oscW - 3, oscY + 2, locked ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT, 0.72F, 2, 22);

        // Dual waveform oscilloscope trace
        int midY = oscY + 17;
        float err = (100.0F - acc) / 100.0F;
        for (int ix = 0; ix < oscW - 6; ix += 2) {
            int ry = midY + Math.round(Mth.sin(ix * 0.14F + animSeconds * 4.5F) * 5.0F);
            int cy = Mth.clamp(midY + Math.round(Mth.sin(ix * (0.14F + err * 0.09F) + animSeconds * (4.5F + err * 4.0F)) * (5.0F + err * 2.0F)), oscY + 10, oscY + oscH - 3);
            graphics.fill(oscX + 3 + ix, ry, oscX + 4 + ix, ry + 1, 0x6638D9F5);
            graphics.fill(oscX + 3 + ix, cy, oscX + 5 + ix, cy + 1, locked ? GCGuiTheme.EMERALD : GCGuiTheme.INDIGO);
        }

        // 3 Graduated Micrometer Sliders (RIG, CND, THM)
        drawParamSlider(graphics, bx + 5, by + SLIDER_START_Y, OLED_W - 10, "RIG", this.rigidity, exp.targetRigidity(), tol, showBands, GCGuiTheme.CYAN);
        drawParamSlider(graphics, bx + 5, by + SLIDER_START_Y + SLIDER_STEP_Y, OLED_W - 10, "CND", this.conductivity, exp.targetConductivity(), tol, showBands, GCGuiTheme.AMBER_HOT);
        drawParamSlider(graphics, bx + 5, by + SLIDER_START_Y + SLIDER_STEP_Y * 2, OLED_W - 10, "THM", this.thermal, exp.targetThermal(), tol, showBands, GCGuiTheme.INDIGO);

        // Elevated Metallic Seal Blueprint Action Button (by+75..89)
        int btnX = bx + 5;
        int btnY = by + 75;
        int btnW = OLED_W - 10;
        int btnH = 14;
        boolean hov = mouseIn(mouseX, mouseY, btnX, btnY, btnW, btnH);
        GCGuiTheme.drawAerospaceButton(graphics, btnX, btnY, btnW, btnH, hov && locked, locked, locked ? GCGuiTheme.EMERALD : 0xFF475569);
        String lbl = locked ? "SEAL BLUEPRINT (" + acc + "%)" : (hasStylus ? "SOLVE TO >=88% (CAD)" : "BALANCE 3 AXES >=88%");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(lbl), btnX + btnW / 2, btnY + 4, locked ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.78F, 1, btnW - 8);

        renderUpgradeTooltips(mouseX, mouseY, x, y);
    }

    private void drawHolographicWireframe(GuiGraphics g, int x, int y, int w, int h, float jitterFrac, boolean locked, float animSeconds) {
        int col = locked ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN;
        int beam = locked ? 0x303AD984 : 0x2A38D9F5;
        int cx = x + w / 2 + (locked ? 0 : Math.round(Mth.sin(animSeconds * 16.0F) * jitterFrac * 3.0F));
        int baseY = y + h - 4;
        // Pedestal base
        g.fill(x + w / 2 - 9, baseY, x + w / 2 + 9, baseY + 2, 0xFF334257);
        g.fill(x + w / 2 - 5, baseY - 1, x + w / 2 + 5, baseY, col);
        // Projection light cone
        g.fill(x + w / 2 - 7, y + 5, x + w / 2 + 7, baseY - 1, beam);
        // Compact rocket/module wireframe silhouette
        int ry = y + h / 2 - 1;
        GCGuiTheme.drawOutline(g, cx - 5, ry - 6, 10, 8, col);
        GCGuiTheme.drawSegment(g, cx - 5, ry + 2, cx - 9, ry + 8, 1, col);
        GCGuiTheme.drawSegment(g, cx + 5, ry + 2, cx + 9, ry + 8, 1, col);
        GCGuiTheme.drawSegment(g, cx - 9, ry + 8, cx + 9, ry + 8, 1, col);
    }

    private void drawMiniLed(GuiGraphics g, int x, int y, String letter, boolean ok) {
        g.fill(x, y, x + 8, y + 7, ok ? 0xFF154730 : 0xFF1B2230);
        GCGuiTheme.drawOutline(g, x, y, 8, 7, ok ? GCGuiTheme.EMERALD : 0xFF354357);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(letter), x + 4, y + 1, ok ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.64F, 1, 6);
    }

    private void drawParamSlider(GuiGraphics g, int x, int y, int w, String label, float val, int target, int tol, boolean revealBand, int accent) {
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), x, y + 1, GCGuiTheme.TEXT_MUTED, 0.78F, 0, 22);
        int tx = x + 24;
        int tw = w - 42;
        g.fill(tx, y + 1, tx + tw, y + 8, 0xFF06101B);
        GCGuiTheme.drawOutline(g, tx, y + 1, tw, 7, 0xFF28435C);

        // Graduated micrometer ticks below track
        for (int t = 0; t <= 10; t++) {
            int tickX = tx + Math.round((t * tw) / 10.0F);
            g.fill(tickX, y + 8, tickX + 1, y + (t % 5 == 0 ? 11 : 10), 0xFF2B3B52);
        }

        float diff = target - val;
        boolean inZone = Math.abs(diff) <= tol;
        if (revealBand) {
            int z0 = tx + Math.round(Mth.clamp((target - tol) / 100.0F, 0.0F, 1.0F) * tw);
            int z1 = tx + Math.round(Mth.clamp((target + tol) / 100.0F, 0.0F, 1.0F) * tw);
            g.fill(z0, y + 2, z1, y + 7, 0x5534D399);
            int gx = tx + Math.round((target / 100.0F) * tw);
            g.fill(gx, y + 1, gx + 1, y + 8, 0xFF68F5B2);
        }

        int kx = tx + Math.round((val / 100.0F) * (tw - 6));
        g.fill(tx + 1, y + 2, Math.max(tx + 1, kx), y + 7, (0x66 << 24) | (accent & 0x00FFFFFF));
        g.fill(kx, y, kx + 6, y + 9, inZone ? GCGuiTheme.EMERALD : 0xFFCBD9EC);
        GCGuiTheme.drawOutline(g, kx, y, 6, 9, 0xFF0B0F15);

        String cue = inZone ? "OK" : (diff > 0 ? ">>" : "<<");
        int cueCol = inZone ? GCGuiTheme.EMERALD : (Math.abs(diff) < 18 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(cue), tx + tw + 3, y + 1, cueCol, 0.78F, 0, 16);
    }

    private void renderUpgradeTooltips(int mouseX, int mouseY, int x, int y) {
        if (this.menu.itemStorage.slot(ResearchWorkbenchBlockEntity.METROLOGY_UPGRADE_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, x + 195, y + 53, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Metrology Tool Bay").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Vernier Caliper (+tol) | Blueprint Projector (reveals target bands)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ResearchWorkbenchBlockEntity.STYLUS_UPGRADE_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, x + 195, y + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Calibration Arm Bay").withStyle(ChatFormatting.LIGHT_PURPLE).getVisualOrderText(),
                    Component.literal("CAD Holographic Stylus (-58% cross-axis coupling)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }

    private int computeAccuracy(PrototypeExperiment exp, int tol) {
        float d1 = Math.max(0.0F, Math.abs(this.rigidity - exp.targetRigidity()) - tol * 0.25F);
        float d2 = Math.max(0.0F, Math.abs(this.conductivity - exp.targetConductivity()) - tol * 0.25F);
        float d3 = Math.max(0.0F, Math.abs(this.thermal - exp.targetThermal()) - tol * 0.25F);
        float avgErr = (d1 + d2 + d3) / 3.0F;
        return Mth.clamp(Math.round(100.0F - avgErr * 2.8F), 0, 100);
    }

    private void updateSliderFromMouse(int sliderIdx, double mouseX) {
        int tx = this.leftPos + OLED_X + 5 + 24;
        int tw = (OLED_W - 10) - 42;
        float nextVal = Mth.clamp((float) ((mouseX - tx) / tw) * 100.0F, 0.0F, 100.0F);
        float coupling = this.menu.getHasStylusFlag() != 0 ? 0.20F : 0.48F;
        if (sliderIdx == 0) {
            float delta = nextVal - this.rigidity;
            this.rigidity = nextVal;
            this.conductivity = Mth.clamp(this.conductivity - delta * coupling, 0.0F, 100.0F);
            this.thermal = Mth.clamp(this.thermal + delta * coupling * 0.45F, 0.0F, 100.0F);
        } else if (sliderIdx == 1) {
            float delta = nextVal - this.conductivity;
            this.conductivity = nextVal;
            this.thermal = Mth.clamp(this.thermal + delta * coupling, 0.0F, 100.0F);
            this.rigidity = Mth.clamp(this.rigidity - delta * coupling * 0.45F, 0.0F, 100.0F);
        } else if (sliderIdx == 2) {
            float delta = nextVal - this.thermal;
            this.thermal = nextVal;
            this.rigidity = Mth.clamp(this.rigidity - delta * coupling * 0.85F, 0.0F, 100.0F);
            this.conductivity = Mth.clamp(this.conductivity + delta * coupling * 0.35F, 0.0F, 100.0F);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int bx = this.leftPos + OLED_X;
            int by = this.topPos + OLED_Y;
            int tx = bx + 29;
            int tw = OLED_W - 52;
            PrototypeExperiment exp = ResearchWorkbenchBlockEntity.byId(this.menu.getActiveExperimentId());
            if (exp != null) {
                for (int i = 0; i < 3; i++) {
                    int sy = by + SLIDER_START_Y + i * SLIDER_STEP_Y - 1;
                    if (mouseIn(mouseX, mouseY, tx - 4, sy, tw + 8, 11)) {
                        this.draggingSlider = i;
                        updateSliderFromMouse(i, mouseX);
                        return true;
                    }
                }
                if (mouseIn(mouseX, mouseY, bx + 5, by + 75, OLED_W - 10, 14)) {
                    int tol = this.menu.getMetrologyTier() >= 1 ? 11 : 7;
                    int acc = computeAccuracy(exp, tol);
                    if (acc >= 88) {
                        ClientPlayNetworking.send(new ResearchMachineActionPayload(
                                this.menu.be.getBlockPos(),
                                ResearchMachineActionPayload.WORKBENCH_SEAL_PROTOTYPE,
                                acc
                        ));
                        this.playButtonSound();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.draggingSlider >= 0) {
            updateSliderFromMouse(this.draggingSlider, mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.draggingSlider >= 0) {
            this.draggingSlider = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    static void drawChassis(GuiGraphics g, int x, int y, int w, int h) {
        GCGuiTheme.drawChassis(g, x, y, w, h);
    }

    static void drawSlot(GuiGraphics g, int x, int y, int border) {
        GCGuiTheme.drawSlotWell(g, x + 1, y + 1, GCGuiTheme.SlotRole.GENERIC, false);
        if (border != 0xFF2B3D52) {
            GCGuiTheme.drawOutline(g, x, y, 18, 18, border);
        }
    }

    static void drawPlayerInvGrid(GuiGraphics g, int startX, int startY) {
        GCGuiTheme.drawInventoryTray(g, startX + 1, startY + 1);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                GCGuiTheme.drawSlotWell(g, startX + 1 + col * 18, startY + 1 + row * 18, GCGuiTheme.SlotRole.GENERIC, false);
            }
        }
        for (int col = 0; col < 9; col++) {
            GCGuiTheme.drawSlotWell(g, startX + 1 + col * 18, startY + 1 + 58, GCGuiTheme.SlotRole.GENERIC, false);
        }
    }
}
