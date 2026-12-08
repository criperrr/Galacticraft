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

import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.BeamReceiverBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.LaserWavelength;
import dev.galacticraft.mod.network.c2s.BeamReceiverConfigPayload;
import dev.galacticraft.mod.screen.BeamNodeMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * Modernized v4 NASA/SpaceX HUD for the Optical Laser Transceiver ({@link BeamReceiverBlockEntity}).
 * Lets players toggle TX/RX mode, select physical emission wavelength (780nm..405nm with live
 * power/overhead/range trade-offs), unlink targets, and inspect real-time Beer-Lambert telemetry.
 */
@Environment(EnvType.CLIENT)
public class BeamNodeScreen extends AbstractContainerScreen<BeamNodeMenu> {
    private static final int W = 196;
    private static final int H = 172;

    public BeamNodeScreen(BeamNodeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = W;
        this.imageHeight = H;
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        // Rendered inside aerospace header
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        Minecraft mc = Minecraft.getInstance();
        float animSeconds = mc.level != null ? ((mc.level.getGameTime() % 24000L) + partialTick) * 0.05F * 0.45F : 0.0F;

        LaserWavelength wl = this.menu.getWavelength();
        int accent = wl.getArgbColor();
        boolean isTx = this.menu.getMode() == BeamReceiverBlockEntity.Mode.TRANSMIT;
        int status = this.menu.getStatusCode();
        boolean obstructed = status == BeamReceiverBlockEntity.STATUS_OBSTRUCTED;
        boolean outOfRange = status == BeamReceiverBlockEntity.STATUS_OUT_OF_RANGE;
        int transferred = this.menu.getTransferredGj();

        // Brushed Titanium Chassis + Header
        GCGuiTheme.drawChassis(graphics, x, y, W, H);
        GCGuiTheme.drawStatusLed(graphics, x + 6, y + 6, obstructed || outOfRange ? GCGuiTheme.CORAL : accent, animSeconds);
        GCGuiTheme.drawScaledText(graphics, this.font, this.title, x + 15, y + 5, GCGuiTheme.TEXT_PRIMARY, 0.78F, 0, W - 24);

        // Optical Link Dark-OLED Diagram (x+8, y+18, 180x74)
        int ox = x + 8;
        int oy = y + 18;
        int ow = 180;
        int oh = 74;
        GCGuiTheme.drawOledPanel(graphics, ox, oy, ow, oh, obstructed || outOfRange ? GCGuiTheme.CORAL : accent, true);

        int sx = ox + 42;
        int sy = oy + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.BEAM_TRANSCEIVER, sx, sy, 96, 72);

        // Live animated laser beam inside OLED (strict scissor)
        graphics.enableScissor(ox + 2, oy + 2, ox + ow - 2, oy + oh - 2);
        if (transferred > 0 || obstructed) {
            int startX = sx + 38;
            int endX = obstructed ? sx + 48 : sx + 58;
            float pulse = 0.65F + 0.35F * Mth.sin(animSeconds * 5.0F);
            int haloA = Math.round(115.0F * pulse);
            graphics.fill(startX, sy + 33, endX, sy + 39, (haloA << 24) | (accent & 0x00FFFFFF));
            graphics.fill(startX, sy + 35, endX, sy + 37, 0xFFF4FDFF);
            if (obstructed) {
                graphics.fill(endX, sy + 29, endX + 3, sy + 43, GCGuiTheme.CORAL);
            }
        }
        graphics.disableScissor();

        // Top overlay badges inside OLED
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(isTx ? "MODE: EMITTER (TX)" : "MODE: RECEIVER (RX)"),
                ox + 6, oy + 5, isTx ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD, 0.66F, 0, 96);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(wl.getLabel()),
                ox + ow - 6, oy + 5, accent, 0.66F, 2, 72);

        // Bottom live physics telemetry inside OLED
        String line1 = String.format("DIST: %.1fm / MAX: %dm • EFF: %.1f%%",
                this.menu.getDistanceDeci() / 10.0F,
                this.menu.getMaxRange(),
                this.menu.getEfficiencyPermille() / 10.0F);
        String line2 = String.format("CAP: %d gJ/t • DRAW: +%d%% • LIVE: %d gJ/t",
                wl.getMaxPowerPerTick(),
                wl.getOverheadPercent(),
                transferred);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(line1), ox + ow / 2, oy + 55, GCGuiTheme.TEXT_PRIMARY, 0.63F, 1, ow - 8);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(line2), ox + ow / 2, oy + 64, GCGuiTheme.TEXT_MUTED, 0.63F, 1, ow - 8);

        // Mode Toggle & Unlink Buttons (y + 98)
        drawActionButton(graphics, x + 8, y + 98, 108, 16,
                isTx ? "SWITCH TO RECEIVER" : "SWITCH TO EMITTER",
                isTx ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD, mouseX, mouseY);
        drawActionButton(graphics, x + 120, y + 98, 68, 16,
                "UNLINK", GCGuiTheme.CORAL, mouseX, mouseY);

        // 5 Physical Wavelength Selector Buttons (y + 119)
        int btnW = 34;
        for (int i = 0; i < LaserWavelength.VALUES.length; i++) {
            LaserWavelength opt = LaserWavelength.VALUES[i];
            int bx = x + 8 + i * (btnW + 2);
            int by = y + 119;
            boolean selected = (opt == wl);
            boolean hover = isHover(mouseX, mouseY, bx, by, btnW, 18);
            int bg = selected ? 0xFF1F2B3D : (hover ? 0xFF1A2230 : 0xFF121720);
            int border = selected ? opt.getArgbColor() : 0xFF2B3A4E;
            graphics.fill(bx, by, bx + btnW, by + 18, border);
            graphics.fill(bx + 1, by + 1, bx + btnW - 1, by + 17, bg);
            graphics.fill(bx + 3, by + 3, bx + btnW - 3, by + 6, opt.getArgbColor());
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(opt.getNanometers() + "nm"),
                    bx + btnW / 2, by + 9, selected ? 0xFFFFFFFF : GCGuiTheme.TEXT_MUTED, 0.60F, 1, btnW - 2);
        }

        // Status Banner (y + 143)
        int bannerBg = switch (status) {
            case BeamReceiverBlockEntity.STATUS_LINKED_OK -> 0xFF165034;
            case BeamReceiverBlockEntity.STATUS_OBSTRUCTED,
                 BeamReceiverBlockEntity.STATUS_OUT_OF_RANGE -> 0xFF5A2224;
            case BeamReceiverBlockEntity.STATUS_NO_POWER -> 0xFF5C4214;
            default -> 0xFF1C2432;
        };
        String statusMsg = switch (status) {
            case BeamReceiverBlockEntity.STATUS_LINKED_OK -> "OPTICAL LINK NOMINAL • THERMAL DWELL >1.5s";
            case BeamReceiverBlockEntity.STATUS_OBSTRUCTED -> "ALERT: BEAM OBSTRUCTED (NO LINE OF SIGHT)";
            case BeamReceiverBlockEntity.STATUS_OUT_OF_RANGE -> "OUT OF RANGE — USE LONGER WAVELENGTH (780nm)";
            case BeamReceiverBlockEntity.STATUS_NO_POWER -> "LOW BUFFER ENERGY — CONNECT GENERATOR";
            case BeamReceiverBlockEntity.STATUS_UNLOADED -> "TARGET CHUNK UNLOADED";
            default -> "STANDBY — LINK WITH STANDARD WRENCH";
        };
        graphics.fill(x + 8, y + 143, x + W - 8, y + 163, 0xFF0B0F15);
        graphics.fill(x + 9, y + 144, x + W - 9, y + 162, bannerBg);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(statusMsg),
                x + W / 2, y + 150, 0xFFFFFFFF, 0.64F, 1, W - 24);
    }

    private void drawActionButton(GuiGraphics graphics, int bx, int by, int bw, int bh,
                                  String text, int accent, int mouseX, int mouseY) {
        boolean hover = isHover(mouseX, mouseY, bx, by, bw, bh);
        graphics.fill(bx, by, bx + bw, by + bh, hover ? accent : 0xFF2B3A4E);
        graphics.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, hover ? 0xFF222E40 : 0xFF161E2B);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(text),
                bx + bw / 2, by + 5, 0xFFFFFFFF, 0.64F, 1, bw - 6);
    }

    private static boolean isHover(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = this.leftPos;
            int y = this.topPos;
            if (isHover(mouseX, mouseY, x + 8, y + 98, 108, 16)) {
                ClientPlayNetworking.send(new BeamReceiverConfigPayload(this.menu.getBlockPos(), BeamReceiverConfigPayload.ACTION_TOGGLE_MODE, 0));
                return true;
            }
            if (isHover(mouseX, mouseY, x + 120, y + 98, 68, 16)) {
                ClientPlayNetworking.send(new BeamReceiverConfigPayload(this.menu.getBlockPos(), BeamReceiverConfigPayload.ACTION_UNLINK, 0));
                return true;
            }
            int btnW = 34;
            for (int i = 0; i < LaserWavelength.VALUES.length; i++) {
                int bx = x + 8 + i * (btnW + 2);
                int by = y + 119;
                if (isHover(mouseX, mouseY, bx, by, btnW, 18)) {
                    ClientPlayNetworking.send(new BeamReceiverConfigPayload(this.menu.getBlockPos(), BeamReceiverConfigPayload.ACTION_SET_WAVELENGTH, i));
                    return true;
                }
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
