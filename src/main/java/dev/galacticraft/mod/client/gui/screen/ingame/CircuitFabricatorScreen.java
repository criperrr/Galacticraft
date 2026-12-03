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
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.CircuitFabricatorBlockEntity;
import dev.galacticraft.mod.screen.CircuitFabricatorMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Circuit Fabricator featuring a straight-on 3D extruded FR-4
 * PCB with all 5 ingredient slots mounted directly on the PCB terminals, a CNC laser etching exact
 * 45-degree gold traces driven by crafting progress, and the finished wafer output slot positioned
 * outside on the right corner via an animated emerald conduit.
 */
@Environment(EnvType.CLIENT)
public class CircuitFabricatorScreen extends GCMachineScreen<CircuitFabricatorBlockEntity, CircuitFabricatorMenu> {
    private static final int OLED_X = 29;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 138;
    private static final int OLED_H = 78;

    private static final int[][][] PCB_TRACES = {
            {{25, 16}, {42, 16}, {52, 34}, {58, 34}},
            {{25, 39}, {58, 39}},
            {{25, 62}, {42, 62}, {52, 44}, {58, 44}},
            {{69, 23}, {69, 30}},
            {{112, 16}, {96, 16}, {86, 34}, {80, 34}},
            {{80, 39}, {136, 39}}
    };

    private static final float[] TRACE_LENGTHS = new float[PCB_TRACES.length];
    private static final float TOTAL_TRACE_LENGTH;

    static {
        float sum = 0.0F;
        for (int i = 0; i < PCB_TRACES.length; i++) {
            float len = 0.0F;
            int[][] pts = PCB_TRACES[i];
            for (int j = 1; j < pts.length; j++) {
                float dx = pts[j][0] - pts[j - 1][0];
                float dy = pts[j][1] - pts[j - 1][1];
                len += Mth.sqrt(dx * dx + dy * dy);
            }
            TRACE_LENGTHS[i] = len;
            sum += len;
        }
        TOTAL_TRACE_LENGTH = sum;
    }

    public CircuitFabricatorScreen(CircuitFabricatorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 204;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == CircuitFabricatorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == CircuitFabricatorBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index >= CircuitFabricatorBlockEntity.DIAMOND_SLOT
                && slot.index <= CircuitFabricatorBlockEntity.INPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int progress = this.menu.getProgress();
        int maxProgress = this.menu.getMaxProgress();
        boolean active = progress > 0 && maxProgress > 0;
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge energy conduit (24..29) and emerald output conduit (167..177)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 43, 5, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 57, 10, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int border = alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, border, false);

        // Straight-on 3D extruded FR-4 PCB sprite (136x76 at 1:1 native pixel scale)
        RenderSystem.enableBlend();
        graphics.blit(GCGuiSprites.CIRCUIT_PCB, bx + 1, by + 1, 0, 0, 136, 76, 136, 76);
        RenderSystem.disableBlend();

        // Draw unetched dark trace paths first
        for (int[][] trace : PCB_TRACES) {
            drawPolyline(graphics, bx, by, trace, Float.MAX_VALUE, 0xFF1A4F3D);
        }

        // Draw live gold laser-etched trace progress and moving CNC laser gantry
        if (active) {
            float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
            float budget = ratio * TOTAL_TRACE_LENGTH;
            float tipX = bx + 25.0F;
            float tipY = by + 16.0F;

            for (int i = 0; i < PCB_TRACES.length && budget > 0.0F; i++) {
                float drawLen = Math.min(TRACE_LENGTHS[i], budget);
                long packedTip = drawPolyline(graphics, bx, by, PCB_TRACES[i], drawLen, 0xFFFFE066);
                tipX = Float.intBitsToFloat((int) (packedTip >>> 32));
                tipY = Float.intBitsToFloat((int) packedTip);
                budget -= TRACE_LENGTHS[i];
            }

            int gantryX = Mth.clamp(Math.round(tipX), bx + 4, bx + OLED_W - 5);
            int headY = Mth.clamp(Math.round(tipY), by + 6, by + OLED_H - 6);
            graphics.fill(gantryX - 2, by + 3, gantryX + 2, by + OLED_H - 3, 0xAA3B4C64);
            graphics.fill(gantryX - 3, headY - 3, gantryX + 4, headY + 4, 0xFF141E2B);
            GCGuiTheme.drawOutline(graphics, gantryX - 3, headY - 3, 7, 7, GCGuiTheme.CYAN);
            graphics.fill(gantryX, headY, gantryX + 1, headY + 1, 0xFFFFFFFF);
        }

        // Output corner label below the external output slot
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 186, this.topPos + 72, GCGuiTheme.EMERALD, 0.72F, 1);
    }

    /**
     * Draws a polyline up to {@code distLimit} pixels and returns the packed float endpoint (x in upper 32 bits, y in lower 32 bits)
     * with zero heap allocations.
     */
    private static long drawPolyline(GuiGraphics graphics, int ox, int oy, int[][] pts, float distLimit, int color) {
        float acc = 0.0F;
        float lastX = ox + pts[0][0];
        float lastY = oy + pts[0][1];
        for (int i = 1; i < pts.length; i++) {
            float x0 = ox + pts[i - 1][0];
            float y0 = oy + pts[i - 1][1];
            float x1 = ox + pts[i][0];
            float y1 = oy + pts[i][1];
            float dx = x1 - x0;
            float dy = y1 - y0;
            float seg = Mth.sqrt(dx * dx + dy * dy);
            if (acc + seg <= distLimit) {
                GCGuiTheme.drawSegment(graphics, x0, y0, x1, y1, 2, color);
                acc += seg;
                lastX = x1;
                lastY = y1;
            } else {
                float rem = Math.max(0.0F, distLimit - acc);
                float frac = seg > 0.0001F ? rem / seg : 0.0F;
                lastX = x0 + dx * frac;
                lastY = y0 + dy * frac;
                GCGuiTheme.drawSegment(graphics, x0, y0, lastX, lastY, 2, color);
                break;
            }
        }
        return ((long) Float.floatToRawIntBits(lastX) << 32) | (Float.floatToRawIntBits(lastY) & 0xFFFFFFFFL);
    }
}
