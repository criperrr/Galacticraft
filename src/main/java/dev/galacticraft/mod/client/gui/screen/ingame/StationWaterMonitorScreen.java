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
 * NASA/SpaceX v4 telemetry screen for the Station Water Reservoir &amp; ECLSS Monitor:
 * displays real-time conserved water mass (Total, Usable Clean Water, Dirty/Greywater)
 * with animated vertical level columns and conservation readouts.
 */
@Environment(EnvType.CLIENT)
public class StationWaterMonitorScreen extends AbstractContainerScreen<StationWaterMonitorMenu> {
    private static final int W = 196;
    private static final int H = 156;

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
        GCGuiTheme.drawStatusLed(graphics, x + 6, y + 6, usable > 1000L ? GCGuiTheme.CYAN : GCGuiTheme.AMBER, animSeconds);
        GCGuiTheme.drawScaledText(graphics, this.font, this.title, x + 15, y + 5, GCGuiTheme.TEXT_PRIMARY, 0.78F, 0, W - 24);

        // Dark-OLED 3-Column Water Mass Telemetry Panel
        int ox = x + 8;
        int oy = y + 18;
        int ow = 180;
        int oh = 104;
        GCGuiTheme.drawOledPanel(graphics, ox, oy, ow, oh, GCGuiTheme.CYAN, true);

        drawWaterColumn(graphics, ox + 12, oy + 12, 44, 64, total / (float) cap, GCGuiTheme.EMERALD, "TOTAL", total, animSeconds);
        drawWaterColumn(graphics, ox + 68, oy + 12, 44, 64, usable / (float) cap, GCGuiTheme.CYAN, "USABLE", usable, animSeconds);
        drawWaterColumn(graphics, ox + 124, oy + 12, 44, 64, dirty / (float) cap, 0xFFB8C44B, "DIRTY", dirty, animSeconds);

        String summary = String.format("AIR: %d blk (%d mB) • TANKS: %d • CAP: %,d mB",
                this.menu.getAirBlockCount(), this.menu.getAirHumidityMb(), this.menu.getTankCount(), cap);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(summary),
                ox + ow / 2, oy + 93, GCGuiTheme.TEXT_MUTED, 0.60F, 1, ow - 8);

        // Bottom hint / animated loading strip
        graphics.fill(x + 8, y + 128, x + W - 8, y + 148, 0xFF0B0F15);
        graphics.fill(x + 9, y + 129, x + W - 9, y + 147, 0xFF161E2B);
        if (this.menu.isScanning()) {
            int trackX = x + 14;
            int trackW = W - 28;
            int segW = 34;
            int offset = Math.round(((Mth.sin(animSeconds * 4.0F) * 0.5F + 0.5F)) * (trackW - segW));
            graphics.fill(trackX, y + 142, trackX + trackW, y + 145, 0xFF0A1018);
            graphics.fill(trackX + offset, y + 142, trackX + offset + segW, y + 145, GCGuiTheme.CYAN);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SCANNING STATION STRUCTURE..."),
                    x + W / 2, y + 132, GCGuiTheme.CYAN, 0.62F, 1, W - 24);
        } else {
            String hint = dirty > 0L
                    ? "WATER PURIFIER RECYCLES DIRTY -> USABLE"
                    : "USE WATER BUCKET OR PIPES TO SUPPLY";
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(hint),
                    x + W / 2, y + 135, dirty > 0L ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_PRIMARY, 0.63F, 1, W - 24);
        }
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
            // Subtle shimmer line
            int shimmerY = cy + ch - 2 - Math.floorMod(Math.round(animSeconds * 10.0F), Math.max(4, fillH));
            graphics.fill(cx + 3, shimmerY, cx + cw - 3, shimmerY + 1, 0x55FFFFFF);
            graphics.disableScissor();
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), cx + cw / 2, cy - 8, color, 0.62F, 1, cw);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(mb + " mB"), cx + cw / 2, cy + ch + 4, GCGuiTheme.TEXT_PRIMARY, 0.60F, 1, cw + 6);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
