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

import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.screen.StationWaterMonitorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * NASA/SpaceX v4 two-tab telemetry console for the read-only Station Water Monitor:
 * <ul>
 *   <li><b>Tab 0 (OVERVIEW):</b> 3 animated vertical water columns (Total, Usable, Dirty/Air)</li>
 *   <li><b>Tab 1 (BREAKDOWN):</b> Separate visual cards for Modular Water Tanks, Machines, and Air / Greywater</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class StationWaterMonitorScreen extends AbstractContainerScreen<StationWaterMonitorMenu> {
    private static final int W = 204;
    private static final int H = 196;

    private int activeTab = 0; // 0 = OVERVIEW, 1 = BREAKDOWN

    public StationWaterMonitorScreen(StationWaterMonitorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = W;
        this.imageHeight = H;
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        Minecraft mc = Minecraft.getInstance();
        float animSeconds = mc.level != null ? ((mc.level.getGameTime() % 24000L) + partialTick) * 0.05F * 0.45F : 0.0F;

        long total = this.menu.getTotalWaterMb();
        long usable = this.menu.getUsableWaterMb();
        long dirty = this.menu.getDirtyWaterMb();
        long cap = this.menu.getMaxCapacityMb();

        GCGuiTheme.drawChassis(graphics, x, y, W, H);
        GCGuiTheme.drawStatusLed(graphics, x + 6, y + 6, usable > 0L ? GCGuiTheme.CYAN : GCGuiTheme.AMBER, animSeconds);
        GCGuiTheme.drawScaledText(graphics, this.font, this.title, x + 15, y + 5, GCGuiTheme.TEXT_PRIMARY, 0.76F, 0, W - 24);

        // Top Tab Selector Bar (y + 17..32)
        drawTabButton(graphics, x + 8, y + 17, 92, 14, "OVERVIEW", this.activeTab == 0, mouseX, mouseY);
        drawTabButton(graphics, x + 104, y + 17, 92, 14, "BREAKDOWN", this.activeTab == 1, mouseX, mouseY);

        // Main Dark-OLED Panel (y + 34..164)
        int ox = x + 8;
        int oy = y + 34;
        int ow = W - 16;
        int oh = 130;
        GCGuiTheme.drawOledPanel(graphics, ox, oy, ow, oh, GCGuiTheme.CYAN, true);

        if (this.activeTab == 0) {
            renderOverviewTab(graphics, ox, oy, ow, total, usable, dirty, cap, animSeconds);
        } else {
            renderBreakdownTab(graphics, ox, oy, ow, animSeconds);
        }

        // Bottom Status / Animated Structure Scan Loading Bar (y + 169..189)
        graphics.fill(x + 8, y + 169, x + W - 8, y + 189, 0xFF0B0F15);
        graphics.fill(x + 9, y + 170, x + W - 9, y + 188, 0xFF161E2B);
        if (this.menu.isScanning()) {
            int trackX = x + 14;
            int trackW = W - 28;
            int segW = 36;
            int offset = Math.round(((Mth.sin(animSeconds * 4.0F) * 0.5F + 0.5F)) * (trackW - segW));
            graphics.fill(trackX, y + 183, trackX + trackW, y + 186, 0xFF0A1018);
            graphics.fill(trackX + offset, y + 183, trackX + offset + segW, y + 186, GCGuiTheme.CYAN);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SCANNING STATION STRUCTURE..."),
                    x + W / 2, y + 173, GCGuiTheme.CYAN, 0.62F, 1, W - 24);
        } else {
            String footer = String.format("%d TANKS • %d MACH • %d PIPES • %d AIR",
                    this.menu.getTankCount(), this.menu.getMachineCount(), this.menu.getPipeCount(), this.menu.getAirBlockCount());
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(footer),
                    x + W / 2, y + 176, GCGuiTheme.TEXT_MUTED, 0.60F, 1, W - 20);
        }
    }

    private void renderOverviewTab(GuiGraphics graphics, int ox, int oy, int ow,
                                   long total, long usable, long dirty, long cap, float animSeconds) {
        drawWaterColumn(graphics, ox + 14, oy + 16, 46, 80, total / (float) cap, GCGuiTheme.EMERALD, "TOTAL", total, animSeconds);
        drawWaterColumn(graphics, ox + 71, oy + 16, 46, 80, usable / (float) cap, GCGuiTheme.CYAN, "USABLE", usable, animSeconds);
        drawWaterColumn(graphics, ox + 128, oy + 16, 46, 80, dirty / (float) cap, 0xFFB8C44B, "DIRTY/AIR", dirty, animSeconds);

        String summary = String.format("TOTAL = USABLE (%,d) + DIRTY/AIR (%,d) mB", usable, dirty);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(summary),
                ox + ow / 2, oy + 116, GCGuiTheme.TEXT_MUTED, 0.58F, 1, ow - 8);
    }

    private void renderBreakdownTab(GuiGraphics graphics, int ox, int oy, int ow, float animSeconds) {
        int cardX = ox + 5;
        int cardW = ow - 10;

        // Card 1: Modular Water Tanks — Clean vs Dirty split
        long tClean = this.menu.getTankWaterMb();
        long tDirty = this.menu.getTankDirtyMb();
        long tCap = Math.max(1L, this.menu.getTankCapacityMb());
        drawSplitBreakdownCard(graphics, cardX, oy + 5, cardW, 28, GCGuiTheme.CYAN,
                String.format("MODULAR TANKS (%d) • CAP %,d mB", this.menu.getTankCount(), this.menu.getTankCapacityMb()),
                String.format("CLEAN: %,d mB  |  DIRTY: %,d mB", tClean, tDirty),
                tClean / (float) tCap, tDirty / (float) tCap, animSeconds);

        // Card 2: Connected Water Machines — Clean vs Dirty (e.g. Sulfuric Acid input) split
        long mClean = this.menu.getMachineWaterMb();
        long mDirty = this.menu.getMachineDirtyMb();
        long mCap = Math.max(1L, this.menu.getMachineCapacityMb());
        drawSplitBreakdownCard(graphics, cardX, oy + 36, cardW, 28, GCGuiTheme.EMERALD,
                String.format("WATER MACHINES (%d) • CAP %,d mB", this.menu.getMachineCount(), this.menu.getMachineCapacityMb()),
                String.format("CLEAN: %,d mB  |  DIRTY: %,d mB", mClean, mDirty),
                mClean / (float) mCap, mDirty / (float) mCap, animSeconds);

        // Card 3: Fluid Pipes — Clean vs Dirty split + Flow rate
        int pipes = this.menu.getPipeCount();
        long pClean = this.menu.getPipeWaterMb();
        long pDirty = this.menu.getPipeDirtyMb();
        long pScale = Math.max(1_000L, pClean + pDirty);
        drawSplitBreakdownCard(graphics, cardX, oy + 67, cardW, 28, 0xFF60A5FA,
                String.format("FLUID PIPES (%d) • FLOW %,d mB/t", pipes, this.menu.getPipeFlowRateMbPerTick()),
                String.format("CLEAN: %,d mB  |  DIRTY: %,d mB", pClean, pDirty),
                pClean / (float) pScale, pDirty / (float) pScale, animSeconds);

        // Card 4: Station Air — Clean Vapor vs Dirty Greywater split
        int airBlk = this.menu.getAirBlockCount();
        long airVapor = this.menu.getAirHumidityMb();
        long greyMb = this.menu.getGreywaterMb();
        long airScale = Math.max(4_000L, airVapor + greyMb);
        drawSplitBreakdownCard(graphics, cardX, oy + 98, cardW, 28, 0xFFF5A623,
                String.format("STATION AIR (%d blk) & GREYWATER", airBlk),
                String.format("CLEAN VAPOR: %,d mB  |  DIRTY: %,d mB", airVapor, greyMb),
                airVapor / (float) airScale, greyMb / (float) airScale, animSeconds);
    }

    private void drawSplitBreakdownCard(GuiGraphics graphics, int cx, int cy, int cw, int ch, int accent,
                                        String header, String valueText, float cleanRatio, float dirtyRatio, float animSeconds) {
        graphics.fill(cx, cy, cx + cw, cy + ch, 0xFF0E1520);
        GCGuiTheme.drawOutline(graphics, cx, cy, cw, ch, 0xFF263448);
        graphics.fill(cx + 1, cy + 1, cx + 4, cy + ch - 1, accent);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(header), cx + 8, cy + 4, accent, 0.58F, 0, cw - 12);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(valueText), cx + 8, cy + 12, GCGuiTheme.TEXT_PRIMARY, 0.57F, 0, cw - 12);

        // Dual split progress bar: Left Cyan = Clean Water, Right Amber/Olive = Dirty Water
        int bx = cx + 8;
        int by = cy + ch - 7;
        int bw = cw - 14;
        graphics.fill(bx, by, bx + bw, by + 5, 0xFF080D14);
        GCGuiTheme.drawOutline(graphics, bx, by, bw, 5, 0xFF2B3A4E);

        int innerW = bw - 2;
        int cleanW = Math.min(innerW, Math.round(innerW * Mth.clamp(cleanRatio, 0.0F, 1.0F)));
        int dirtyW = Math.min(innerW - cleanW, Math.round(innerW * Mth.clamp(dirtyRatio, 0.0F, 1.0F)));
        if (cleanW > 0) {
            graphics.fill(bx + 1, by + 1, bx + 1 + cleanW, by + 4, 0xCC38D9F5);
            int pulseX = bx + 1 + Math.floorMod(Math.round(animSeconds * 16.0F), Math.max(2, cleanW));
            graphics.fill(pulseX, by + 1, Math.min(bx + 1 + cleanW, pulseX + 3), by + 4, 0x88FFFFFF);
        }
        if (dirtyW > 0) {
            int dx = bx + 1 + cleanW;
            graphics.fill(dx, by + 1, dx + dirtyW, by + 4, 0xCCD8A838);
        }
    }

    private void drawTabButton(GuiGraphics graphics, int bx, int by, int bw, int bh,
                               String label, boolean selected, int mouseX, int mouseY) {
        boolean hover = mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + bh;
        int border = selected ? GCGuiTheme.CYAN : (hover ? 0xFF445166 : 0xFF243042);
        int bg = selected ? 0xFF163A47 : (hover ? 0xFF1C2432 : 0xFF121822);
        graphics.fill(bx, by, bx + bw, by + bh, border);
        graphics.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, bg);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label),
                bx + bw / 2, by + 4, selected ? 0xFFFFFFFF : GCGuiTheme.TEXT_MUTED, 0.64F, 1, bw - 6);
    }

    private void drawWaterColumn(GuiGraphics graphics, int cx, int cy, int cw, int ch,
                                 float ratio, int color, String label, long mb, float animSeconds) {
        graphics.fill(cx, cy, cx + cw, cy + ch, 0xFF0C121C);
        GCGuiTheme.drawOutline(graphics, cx, cy, cw, ch, 0xFF2B3A4E);
        float clamped = Mth.clamp(ratio, 0.0F, 1.0F);
        int fillH = Math.round((ch - 2) * clamped);
        if (fillH > 0) {
            graphics.enableScissor(cx + 1, cy + 1, cx + cw - 1, cy + ch - 1);
            int topY = cy + ch - 1 - fillH;
            graphics.fill(cx + 1, topY, cx + cw - 1, cy + ch - 1, (color & 0x00FFFFFF) | 0xA8000000);
            graphics.fill(cx + 1, topY, cx + cw - 1, topY + 2, color);
            int shimmerY = cy + ch - 2 - Math.floorMod(Math.round(animSeconds * 10.0F), Math.max(4, fillH));
            graphics.fill(cx + 3, shimmerY, cx + cw - 3, shimmerY + 1, 0x55FFFFFF);
            graphics.disableScissor();
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), cx + cw / 2, cy - 8, color, 0.60F, 1, cw + 4);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(String.format("%.1fb", mb / 1000.0F)),
                cx + cw / 2, cy + ch + 4, GCGuiTheme.TEXT_PRIMARY, 0.60F, 1, cw + 6);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = this.leftPos;
            int y = this.topPos;
            if (mouseX >= x + 8 && mouseX < x + 100 && mouseY >= y + 17 && mouseY < y + 31) {
                this.activeTab = 0;
                return true;
            }
            if (mouseX >= x + 104 && mouseX < x + 196 && mouseY >= y + 17 && mouseY < y + 31) {
                this.activeTab = 1;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
