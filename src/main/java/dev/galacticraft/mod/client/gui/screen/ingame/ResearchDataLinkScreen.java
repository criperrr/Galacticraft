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
import dev.galacticraft.mod.content.block.entity.machine.ResearchDataLinkBlockEntity;
import dev.galacticraft.mod.network.c2s.ResearchMachineActionPayload;
import dev.galacticraft.mod.research.ClientResearchCache;
import dev.galacticraft.mod.screen.ResearchDataLinkMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Modernized V4 CommNet DSN 70m Parabolic Dish &amp; Carrier Phase Lock Console ({@code 268x218})
 * for {@code RESEARCH_DATA_LINK}. Mounts the FRQ/RF/MOD transceiver bays directly on the shaded
 * DSN dish hardware while providing a live dual-wave carrier phase oscilloscope and metallic
 * azimuth/elevation/phase controls on the right.
 */
@Environment(EnvType.CLIENT)
public class ResearchDataLinkScreen extends GCMachineScreen<ResearchDataLinkBlockEntity, ResearchDataLinkMenu> {
    private static final int SCREEN_W = 268;
    private static final int SCREEN_H = 218;

    private static final int DISH_X = 28;
    private static final int DISH_Y = 21;
    private static final int DISH_W = 122;
    private static final int DISH_H = 94;

    private static final int OSC_X = 154;
    private static final int OSC_Y = 21;
    private static final int OSC_W = 108;
    private static final int OSC_H = 94;

    private float phaseOffset = 1.9F;
    private long lastMs = 0L;

    public ResearchDataLinkScreen(ResearchDataLinkMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
        this.titleLabelX = 16;
        this.titleLabelY = 5;
        this.inventoryLabelX = 53;
        this.inventoryLabelY = 123;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        int idx = slot.getContainerSlot();
        if (idx == ResearchDataLinkBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (idx == ResearchDataLinkBlockEntity.FREQUENCY_MODULE_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (idx == ResearchDataLinkBlockEntity.RF_FEED_UPGRADE_SLOT) {
            return GCGuiTheme.SlotRole.INPUT;
        }
        if (idx == ResearchDataLinkBlockEntity.MODULATOR_UPGRADE_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.GENERIC;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        int idx = slot.getContainerSlot();
        return idx == ResearchDataLinkBlockEntity.FREQUENCY_MODULE_SLOT
                || idx == ResearchDataLinkBlockEntity.RF_FEED_UPGRADE_SLOT
                || idx == ResearchDataLinkBlockEntity.MODULATOR_UPGRADE_SLOT;
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        GCGuiTheme.drawStatusLed(graphics, 8, 6, this.getStatusLedColor(), this.lastAnimSeconds);
        graphics.drawString(this.font, "COMMNET DATA LINK", 16, 5, GCGuiTheme.TEXT_PRIMARY, false);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        if (this.menu.itemStorage.slot(ResearchDataLinkBlockEntity.FREQUENCY_MODULE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("FRQ"), this.leftPos + 50, this.topPos + 37, 0xFF5A7A8C, 0.70F, 1, 16);
        }
        if (this.menu.itemStorage.slot(ResearchDataLinkBlockEntity.RF_FEED_UPGRADE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("RF"), this.leftPos + 50, this.topPos + 57, 0xFF5A7A8C, 0.70F, 1, 16);
        }
        if (this.menu.itemStorage.slot(ResearchDataLinkBlockEntity.MODULATOR_UPGRADE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("MOD"), this.leftPos + 50, this.topPos + 77, 0xFF5A7A8C, 0.70F, 1, 16);
        }
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int x = this.leftPos;
        int y = this.topPos;
        long now = Util.getMillis();
        float dt = this.lastMs == 0L ? 0.016F : Mth.clamp((now - this.lastMs) / 1000.0F, 0.001F, 0.1F);
        this.lastMs = now;

        int ch = this.menu.getFrequencyChannel();
        int az = this.menu.getDishAzimuthDeg();
        int el = this.menu.getDishElevationDeg();
        int rfTier = this.menu.getRfFeedTier();
        int modTier = this.menu.getModulatorTier();
        boolean hasFreq = !this.menu.itemStorage.slot(ResearchDataLinkBlockEntity.FREQUENCY_MODULE_SLOT).isEmpty();

        // Live orbital carrier drift (cancelled by Phase-Locked Loop / Laser Comm)
        if (modTier >= 1) {
            this.phaseOffset *= Math.max(0.0F, 1.0F - dt * 1.4F);
        } else {
            this.phaseOffset += dt * 0.18F;
        }

        int targetAz = Math.floorMod(ch * 67 + 35, 360);
        int targetEl = 24 + ((ch * 17) % 52);
        float azErr = Math.abs(Mth.wrapDegrees(az - targetAz));
        float elErr = Math.abs(el - targetEl);
        float beamWidth = rfTier >= 1 ? 36.0F : 22.0F;
        int dishGainPct = Mth.clamp(Math.round(100.0F - ((azErr * 0.7F + elErr * 1.3F) / beamWidth) * 35.0F), 0, 100);

        float phaseErr = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(this.phaseOffset)));
        int phasePct = Mth.clamp(Math.round((1.0F - phaseErr / 180.0F) * 100.0F), 0, 100);
        boolean locked = hasFreq && dishGainPct >= 85 && phasePct >= 88;
        boolean powered = this.isMachineActive() || this.menu.energyStorage.getAmount() > 0L;

        // Left: 1:1 DSN 70m Parabolic Dish + Mounted Transceiver Rack OLED (122x94)
        int dx = x + DISH_X;
        int dy = y + DISH_Y;
        GCGuiTheme.drawOledPanel(graphics, dx, dy, DISH_W, DISH_H, locked ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN, false);
        int sx = dx + 3;
        int sy = dy + 3;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.DATA_LINK, sx, sy, 116, 76);

        // Animated RF emission arcs clipped inside dish OLED
        if (powered) {
            graphics.enableScissor(dx + 1, dy + 1, dx + DISH_W - 1, dy + DISH_H - 12);
            float emitX = sx + 85.0F;
            float emitY = sy + 27.0F;
            for (int w = 0; w < 3; w++) {
                float r = 6.0F + ((animSeconds * 16.0F + w * 9.0F) % 26.0F);
                int alpha = (int) (Math.max(0.0F, 1.0F - r / 32.0F) * 210.0F);
                int arcCol = (alpha << 24) | ((locked ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN) & 0x00FFFFFF);
                for (int deg = -42; deg <= 42; deg += 14) {
                    float rad = deg * Mth.DEG_TO_RAD;
                    int ax = Math.round(emitX + Mth.cos(rad) * r);
                    int ay = Math.round(emitY + Mth.sin(rad) * r);
                    graphics.fill(ax, ay, ax + 2, ay + 2, arcCol);
                }
            }
            graphics.disableScissor();
        }

        // Twin analog gain/phase dial needles on DSN pedestal
        float gainAng = -2.3F + (dishGainPct / 100.0F) * 1.7F;
        float phAng = -2.3F + (phasePct / 100.0F) * 1.7F;
        GCGuiTheme.drawDialNeedle(graphics, sx + 42.0F, sy + 64.0F, 3.2F, powered ? gainAng : -2.35F, GCGuiTheme.EMERALD);
        GCGuiTheme.drawDialNeedle(graphics, sx + 76.0F, sy + 64.0F, 3.2F, powered ? phAng : -2.35F, GCGuiTheme.CYAN);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("AZ:" + az + "  EL:" + el + "  PH:" + phasePct + "%"),
                dx + DISH_W / 2, dy + 84, GCGuiTheme.CYAN, 0.70F, 1, DISH_W - 8);

        // Right: CommNet Dual-Wave Carrier Phase Oscilloscope & Controls OLED (108x94)
        int ox = x + OSC_X;
        int oy = y + OSC_Y;
        GCGuiTheme.drawOledPanel(graphics, ox, oy, OSC_W, OSC_H, locked ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER, false);

        drawCtrl(graphics, ox + 4, oy + 3, 11, 10, "<", mouseX, mouseY, GCGuiTheme.CYAN);
        drawCtrl(graphics, ox + OSC_W - 15, oy + 3, 11, 10, ">", mouseX, mouseY, GCGuiTheme.CYAN);
        String hdr = "CH-" + String.format("%02d", ch) + " G:" + dishGainPct + "% N:" + ClientResearchCache.networkBonusPct() + "%";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(hdr), ox + OSC_W / 2, oy + 5,
                dishGainPct >= 85 ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN, 0.68F, 1, OSC_W - 34);

        // Dual-wave carrier oscilloscope
        int wx = ox + 4;
        int wy = oy + 15;
        int ww = OSC_W - 8;
        int wh = 30;
        graphics.fill(wx, wy, wx + ww, wy + wh, 0xFF040910);
        GCGuiTheme.drawOutline(graphics, wx, wy, ww, wh, 0xFF20334C);
        graphics.fill(wx + 1, wy + wh / 2, wx + ww - 1, wy + wh / 2 + 1, 0xFF152536);

        double anim = animSeconds * 6.0;
        float ampScale = 0.14F + 0.24F * (dishGainPct / 100.0F);
        for (int i = 2; i < ww - 2; i += 2) {
            double theta = i * 0.11 + anim;
            int refY = wy + wh / 2 + (int) Math.round(Math.sin(theta) * (wh * 0.36));
            int dishY = wy + wh / 2 + (int) Math.round(Math.sin(theta + this.phaseOffset) * (wh * ampScale));
            graphics.fill(wx + i, refY, wx + i + 2, refY + 2, 0xAA3AD984);
            graphics.fill(wx + i, dishY, wx + i + 2, dishY + 2, locked ? 0xFF9CFFC8 : (dishGainPct >= 85 ? GCGuiTheme.CYAN : GCGuiTheme.AMBER_HOT));
        }

        // 6 Metallic Dish/Phase Controls (3x2 grid)
        drawCtrl(graphics, ox + 4, oy + 48, 32, 11, "<AZ", mouseX, mouseY, GCGuiTheme.CYAN);
        drawCtrl(graphics, ox + 38, oy + 48, 32, 11, "AZ>", mouseX, mouseY, GCGuiTheme.CYAN);
        drawCtrl(graphics, ox + 72, oy + 48, 32, 11, "-EL", mouseX, mouseY, GCGuiTheme.CYAN);
        drawCtrl(graphics, ox + 4, oy + 61, 32, 11, "+EL", mouseX, mouseY, GCGuiTheme.CYAN);
        drawCtrl(graphics, ox + 38, oy + 61, 32, 11, "<PH", mouseX, mouseY, GCGuiTheme.INDIGO);
        drawCtrl(graphics, ox + 72, oy + 61, 32, 11, "PH>", mouseX, mouseY, GCGuiTheme.INDIGO);

        // Lock Carrier Uplink Button
        int btnX = ox + 4;
        int btnY = oy + 76;
        int btnW = OSC_W - 8;
        int btnH = 14;
        boolean hov = mouseIn(mouseX, mouseY, btnX, btnY, btnW, btnH);
        GCGuiTheme.drawAerospaceButton(graphics, btnX, btnY, btnW, btnH, hov && locked, locked, locked ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER);
        String bLbl = !hasFreq ? "INSERT FRQ MODULE"
                : (locked ? "LOCK CARRIER UPLINK"
                : (dishGainPct < 85 ? "AIM DISH (G>=85%)" : "SYNC PHASE (" + phasePct + "%)"));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(bLbl), btnX + btnW / 2, btnY + 4,
                locked ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT, 0.72F, 1, btnW - 6);

        // Upgrade slot tooltips on mounted rack
        if (this.menu.itemStorage.slot(ResearchDataLinkBlockEntity.RF_FEED_UPGRADE_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, x + 41, y + 51, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("RF Feedhorn Bay").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Low-Noise RF Amp | Deep-Space Ka-Band Feed").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ResearchDataLinkBlockEntity.MODULATOR_UPGRADE_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, x + 41, y + 71, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Carrier Modulator Bay").withStyle(ChatFormatting.LIGHT_PURPLE).getVisualOrderText(),
                    Component.literal("Phase-Locked Loop (stops drift) | Laser Comm Transponder").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }

    private void drawCtrl(GuiGraphics g, int x, int y, int w, int h, String lbl, int mx, int my, int accent) {
        boolean hov = mouseIn(mx, my, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(g, x, y, w, h, hov, false, accent);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(lbl), x + w / 2, y + (h - 6) / 2, hov ? accent : GCGuiTheme.TEXT_PRIMARY, 0.74F, 1, w - 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int ox = this.leftPos + OSC_X;
            int oy = this.topPos + OSC_Y;
            if (mouseIn(mouseX, mouseY, ox + 4, oy + 3, 11, 10)) {
                ClientPlayNetworking.send(new ResearchMachineActionPayload(this.menu.be.getBlockPos(), ResearchMachineActionPayload.DATA_LINK_ADJUST_CHANNEL, -1));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + OSC_W - 15, oy + 3, 11, 10)) {
                ClientPlayNetworking.send(new ResearchMachineActionPayload(this.menu.be.getBlockPos(), ResearchMachineActionPayload.DATA_LINK_ADJUST_CHANNEL, 1));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + 4, oy + 48, 32, 11)) {
                sendAim(-12, 0);
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + 38, oy + 48, 32, 11)) {
                sendAim(12, 0);
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + 72, oy + 48, 32, 11)) {
                sendAim(0, -6);
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + 4, oy + 61, 32, 11)) {
                sendAim(0, 6);
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + 38, oy + 61, 32, 11)) {
                this.phaseOffset -= 0.25F;
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + 72, oy + 61, 32, 11)) {
                this.phaseOffset += 0.25F;
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, ox + 4, oy + 76, OSC_W - 8, 14)) {
                int ch = this.menu.getFrequencyChannel();
                int targetAz = Math.floorMod(ch * 67 + 35, 360);
                int targetEl = 24 + ((ch * 17) % 52);
                float azErr = Math.abs(Mth.wrapDegrees(this.menu.getDishAzimuthDeg() - targetAz));
                float elErr = Math.abs(this.menu.getDishElevationDeg() - targetEl);
                float beamWidth = this.menu.getRfFeedTier() >= 1 ? 36.0F : 22.0F;
                int dishGainPct = Mth.clamp(Math.round(100.0F - ((azErr * 0.7F + elErr * 1.3F) / beamWidth) * 35.0F), 0, 100);
                float phaseErr = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(this.phaseOffset)));
                int phasePct = Mth.clamp(Math.round((1.0F - phaseErr / 180.0F) * 100.0F), 0, 100);
                if (dishGainPct >= 85 && phasePct >= 88 && !this.menu.itemStorage.slot(ResearchDataLinkBlockEntity.FREQUENCY_MODULE_SLOT).isEmpty()) {
                    ClientPlayNetworking.send(new ResearchMachineActionPayload(
                            this.menu.be.getBlockPos(),
                            ResearchMachineActionPayload.DATA_LINK_LOCK_PHASE,
                            (dishGainPct + phasePct) / 2
                    ));
                    this.playButtonSound();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void sendAim(int dyaw, int dpitch) {
        int packed = (dyaw & 0xFFFF) | ((dpitch & 0xFFFF) << 16);
        ClientPlayNetworking.send(new ResearchMachineActionPayload(
                this.menu.be.getBlockPos(),
                ResearchMachineActionPayload.DATA_LINK_ADJUST_AIM,
                packed
        ));
    }
}
