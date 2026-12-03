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
import dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity;
import dev.galacticraft.mod.network.c2s.StationControllerActionPayload;
import dev.galacticraft.mod.screen.StationControllerMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Modernized V8 Orbital Command Center HUD ({@code 272x216}) for {@link StationControllerBlockEntity},
 * featuring a live 3D-tilted Earth/Station orbital viewport, Dark-OLED telemetry bars for energy,
 * oxygen, docking ports and sealers, station configuration with 5-second hold-to-deorbit safety,
 * and crew clearance roster management.
 */
@Environment(EnvType.CLIENT)
public class StationControllerScreen extends GCMachineScreen<StationControllerBlockEntity, StationControllerMenu> {
    private static final int SCREEN_W = 272;
    private static final int SCREEN_H = 216;

    private static final int WORK_X = 30;
    private static final int TAB_Y = 20;
    private static final int TAB_W = 76;
    private static final int TAB_H = 12;
    private static final int BODY_Y = 35;
    private static final int BODY_W = 234;
    private static final int BODY_H = 82;

    private static final int TAB_INFO = 0;
    private static final int TAB_CONFIG = 1;
    private static final int TAB_TEAM = 2;
    private static final int VISIBLE_TEAM_ROWS = 3;
    public static final long HOLD_CONFIRM_DURATION_MS = 5000L;

    private int activeTab = TAB_INFO;
    private boolean nameInputFocused = false;
    private boolean teamInputFocused = false;
    private String nameDraft = "";
    private String teamDraft = "";
    private boolean initializedDraft = false;
    private boolean wasPowered = false;
    private int teamScrollOffset = 0;
    private boolean destroyArmed = false;
    private boolean destroyHolding = false;
    private long destroyHoldStartMs = 0L;
    private boolean destroySent = false;

    public StationControllerScreen(StationControllerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
        this.inventoryLabelX = 55;
        this.inventoryLabelY = 121;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected void init() {
        super.init();
        ClientPlayNetworking.send(new StationControllerActionPayload(
                this.menu.blockPos,
                StationControllerActionPayload.ACTION_REQUEST_SYNC,
                ""
        ));
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int wx = this.leftPos + WORK_X;
        int by = this.topPos + BODY_Y;

        // Top-right status pill inside header bar
        String badge = this.menu.powered ? (this.menu.isStationDimension ? "ORBITAL" : "STANDBY") : "OFFLINE";
        int badgeCol = this.menu.powered ? (this.menu.isStationDimension ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT) : GCGuiTheme.CORAL;
        int bx = this.leftPos + SCREEN_W - 50;
        graphics.fill(bx, this.topPos + 4, bx + 42, this.topPos + 13, 0xFF0D1520);
        GCGuiTheme.drawOutline(graphics, bx, this.topPos + 4, 42, 9, badgeCol);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(badge), bx + 21, this.topPos + 6, badgeCol, 0.70F, 1, 38);

        // Power conduit from capacitor outer frame (25) to workspace (30)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 25, this.topPos + 44, 5, GCGuiTheme.CYAN, this.menu.powered, animSeconds, false);

        if (!this.menu.powered) {
            this.wasPowered = false;
            this.nameInputFocused = false;
            this.teamInputFocused = false;
            this.resetDestroyConfirm();
            GCGuiTheme.drawOledPanel(graphics, wx, this.topPos + TAB_Y, BODY_W, BODY_H + 15, GCGuiTheme.CORAL, true);
            GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.EARTH, wx + 18, this.topPos + 48, 32, 32, 36, 36);
            GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.STATION_MINI, wx + 46, this.topPos + 44, 22, 12);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.locked"), wx + 148, this.topPos + 44, GCGuiTheme.CORAL, 0.90F, 1, 148);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.no_power"), wx + 148, this.topPos + 60, GCGuiTheme.AMBER_HOT, 0.80F, 1, 148);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.insert_battery"), wx + 148, this.topPos + 76, GCGuiTheme.TEXT_MUTED, 0.76F, 1, 148);
            return;
        }

        if (!this.wasPowered) {
            this.wasPowered = true;
            ClientPlayNetworking.send(new StationControllerActionPayload(
                    this.menu.blockPos,
                    StationControllerActionPayload.ACTION_REQUEST_SYNC,
                    ""
            ));
        }

        if (this.menu.metadataSynced && !this.initializedDraft) {
            this.nameDraft = this.menu.stationName;
            this.initializedDraft = true;
        }

        if (!this.menu.isStationDimension) {
            GCGuiTheme.drawOledPanel(graphics, wx, this.topPos + TAB_Y, BODY_W, BODY_H + 15, GCGuiTheme.AMBER, true);
            GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.EARTH, wx + 24, this.topPos + 50, 32, 32, 36, 36);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.not_in_station"), wx + 146, this.topPos + 62, GCGuiTheme.AMBER_HOT, 0.85F, 1, 150);
            return;
        }

        // Top 3 Aerospace Command Tabs (y=20..32)
        int ty = this.topPos + TAB_Y;
        drawTabButton(graphics, wx, ty, TAB_W, TAB_H, Component.translatable("ui.galacticraft.station_controller.tab.info"), this.activeTab == TAB_INFO, GCGuiTheme.CYAN, mouseX, mouseY);
        drawTabButton(graphics, wx + 79, ty, TAB_W, TAB_H, Component.translatable("ui.galacticraft.station_controller.tab.config"), this.activeTab == TAB_CONFIG, GCGuiTheme.AMBER_HOT, mouseX, mouseY);
        drawTabButton(graphics, wx + 158, ty, TAB_W, TAB_H, Component.translatable("ui.galacticraft.station_controller.tab.team"), this.activeTab == TAB_TEAM, GCGuiTheme.EMERALD, mouseX, mouseY);

        switch (this.activeTab) {
            case TAB_INFO -> renderInfoTab(graphics, wx, by, animSeconds);
            case TAB_CONFIG -> renderConfigTab(graphics, wx, by, mouseX, mouseY, animSeconds);
            case TAB_TEAM -> renderTeamTab(graphics, wx, by, mouseX, mouseY);
            default -> renderInfoTab(graphics, wx, by, animSeconds);
        }
    }

    private void renderInfoTab(GuiGraphics graphics, int wx, int by, float animSeconds) {
        // Left: Live Orbital Trajectory Viewport (108x82)
        int ovW = 108;
        GCGuiTheme.drawOledPanel(graphics, wx, by, ovW, BODY_H, GCGuiTheme.CYAN, false);
        graphics.enableScissor(wx + 1, by + 1, wx + ovW - 1, by + BODY_H - 1);

        // Deterministic twinkling starfield
        for (int i = 0; i < 24; i++) {
            int sx = wx + 4 + ((i * 37 + 11) % (ovW - 8));
            int sy = by + 4 + ((i * 23 + 7) % (BODY_H - 16));
            float tw = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(animSeconds * 3.0F + i * 1.3F));
            int alpha = (int) (tw * 180.0F);
            graphics.fill(sx, sy, sx + 1, sy + 1, (alpha << 24) | 0xDDEEFF);
        }

        float ecx = wx + ovW * 0.5F;
        float ecy = by + 39.0F;
        float orbitRx = 40.0F;
        float orbitRy = 14.0F;
        float orbitTilt = -0.22F;
        GCGuiTheme.drawEllipseOutline(graphics, ecx, ecy, orbitRx, orbitRy, orbitTilt, 36, 0x6638D9F5);

        float orbAng = animSeconds * 0.85F;
        float lx = Mth.cos(orbAng) * orbitRx;
        float ly = Mth.sin(orbAng) * orbitRy;
        float cosT = Mth.cos(orbitTilt);
        float sinT = Mth.sin(orbitTilt);
        int stX = Math.round(ecx + lx * cosT - ly * sinT) - 11;
        int stY = Math.round(ecy + lx * sinT + ly * cosT) - 6;
        boolean inFront = Mth.sin(orbAng) >= 0.0F;

        if (!inFront) {
            GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.STATION_MINI, stX, stY, 22, 12);
        }
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.EARTH, Math.round(ecx) - 18, Math.round(ecy) - 18, 36, 36);
        if (inFront) {
            GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.STATION_MINI, stX, stY, 22, 12);
        }

        graphics.disableScissor();
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("LEO • " + formatOrbitDuration(this.menu.orbitSeconds)), wx + ovW / 2, by + BODY_H - 10, GCGuiTheme.CYAN, 0.70F, 1, ovW - 8);

        // Right: Station Systems Telemetry Deck (122x82)
        int tx = wx + ovW + 4;
        int tw = BODY_W - ovW - 4;
        GCGuiTheme.drawOledPanel(graphics, tx, by, tw, BODY_H, GCGuiTheme.OLED_BORDER, true);

        String name = this.menu.stationName.isEmpty() ? "Orbital Station" : this.menu.stationName;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(name), tx + 5, by + 5, GCGuiTheme.CYAN, 0.80F, 0, tw - 34);

        String visBadge = this.menu.stationPublic ? "PUB" : "PRIV";
        int visColor = this.menu.stationPublic ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN;
        graphics.fill(tx + tw - 25, by + 4, tx + tw - 4, by + 13, 0xFF0E1B2A);
        GCGuiTheme.drawOutline(graphics, tx + tw - 25, by + 4, 21, 9, visColor);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(visBadge), tx + tw - 15, by + 6, visColor, 0.68F, 1, 19);

        // Energy balance + bar
        int netEnergy = this.menu.energyGenPerTick - this.menu.energyUsePerTick;
        int eCol = netEnergy >= 0 ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL;
        String energyLine = String.format(Locale.ROOT, "PWR +%d / -%d gJ/t", this.menu.energyGenPerTick, this.menu.energyUsePerTick);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(energyLine), tx + 5, by + 19, eCol, 0.72F, 0, tw - 10);
        float eRatio = (this.menu.energyGenPerTick + this.menu.energyUsePerTick) == 0 ? 0.5F
                : Mth.clamp((float) this.menu.energyGenPerTick / (float) Math.max(1, this.menu.energyGenPerTick + this.menu.energyUsePerTick), 0.08F, 1.0F);
        drawTelemetryBar(graphics, tx + 5, by + 27, tw - 10, 4, eRatio, eCol);

        // Oxygen balance + bar (droplets/tick -> mB/s)
        long o2GenMbS = Math.round((this.menu.oxygenGenPerTick * 20.0D) / 81.0D);
        long o2UseMbS = Math.round((this.menu.oxygenUsePerTick * 20.0D) / 81.0D);
        int o2Col = o2GenMbS >= o2UseMbS ? GCGuiTheme.CYAN : GCGuiTheme.AMBER_HOT;
        String o2Line = String.format(Locale.ROOT, "O2 +%d / -%d mB/s", o2GenMbS, o2UseMbS);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(o2Line), tx + 5, by + 37, o2Col, 0.72F, 0, tw - 10);
        float o2Ratio = (o2GenMbS + o2UseMbS) == 0L ? 0.5F
                : Mth.clamp((float) o2GenMbS / (float) Math.max(1L, o2GenMbS + o2UseMbS), 0.08F, 1.0F);
        drawTelemetryBar(graphics, tx + 5, by + 45, tw - 10, 4, o2Ratio, o2Col);

        // Docking & Sealers pills
        int pillW = (tw - 14) / 2;
        drawMiniStatPill(graphics, tx + 5, by + 56, pillW, 20, "DOCKS",
                this.menu.dockedRocketCount + "/" + this.menu.dockingPortCount, GCGuiTheme.AMBER_HOT);
        drawMiniStatPill(graphics, tx + 9 + pillW, by + 56, pillW, 20, "SEALERS",
                this.menu.sealedSealerCount + "/" + this.menu.totalSealerCount,
                this.menu.totalSealerCount > 0 && this.menu.sealedSealerCount == this.menu.totalSealerCount ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN);
    }

    private void renderConfigTab(GuiGraphics graphics, int wx, int by, int mouseX, int mouseY, float animSeconds) {
        if (this.destroyArmed) {
            renderDestroyConfirmView(graphics, wx, by, mouseX, mouseY);
            return;
        }

        // Left: Station Identity Card (84x82)
        int idW = 84;
        GCGuiTheme.drawOledPanel(graphics, wx, by, idW, BODY_H, GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.EARTH, wx + 16, by + 10, 28, 28, 36, 36);
        int hoverOff = Math.round(Mth.sin(animSeconds * 2.2F) * 2.0F);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.STATION_MINI, wx + 44, by + 14 + hoverOff, 22, 12);
        String ownerTxt = this.menu.ownerName.isEmpty() ? "-" : this.menu.ownerName;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.owner", ownerTxt), wx + idW / 2, by + 46, GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, idW - 8);
        String permTxt = this.menu.canManage ? "CLEARANCE: CMD" : "READ ONLY";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(permTxt), wx + idW / 2, by + 62, this.menu.canManage ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT, 0.70F, 1, idW - 8);

        // Right: Configuration Controls Deck (146x82)
        int cx = wx + idW + 4;
        int cw = BODY_W - idW - 4;
        GCGuiTheme.drawOledPanel(graphics, cx, by, cw, BODY_H, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("STATION CALLSIGN"), cx + 6, by + 6, GCGuiTheme.TEXT_MUTED, 0.70F, 0, cw - 12);

        // Station name recessed input box (cx+6..cx+104, by+16..29)
        int inputW = 98;
        graphics.fill(cx + 6, by + 16, cx + 6 + inputW, by + 29, 0xFF060B12);
        GCGuiTheme.drawOutline(graphics, cx + 6, by + 16, inputW, 13, this.nameInputFocused ? GCGuiTheme.CYAN : 0xFF334966);
        String shown = this.nameDraft + (this.nameInputFocused && ((Util.getMillis() / 500L) % 2L == 0L) ? "_" : "");
        graphics.drawString(this.font, trimTailToWidth(shown, inputW - 6), cx + 9, by + 19, GCGuiTheme.TEXT_PRIMARY, false);

        drawActionButton(graphics, cx + 107, by + 16, 33, 13, Component.translatable("ui.galacticraft.station_controller.save"),
                mouseX, mouseY, this.menu.canManage, GCGuiTheme.EMERALD);

        // Visibility toggle button (by+35..49)
        Component visLabel = Component.translatable(
                this.menu.stationPublic
                        ? "ui.galacticraft.station_controller.visibility_public"
                        : "ui.galacticraft.station_controller.visibility_private"
        );
        drawActionButton(graphics, cx + 6, by + 35, cw - 12, 14, visLabel,
                mouseX, mouseY, this.menu.canManage, this.menu.stationPublic ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN);

        // Destroy station button or Read-Only notice (by+56..72)
        if (this.menu.canManage) {
            drawDangerButton(graphics, cx + 6, by + 56, cw - 12, 16, Component.translatable("ui.galacticraft.station_controller.destroy"), mouseX, mouseY, 0.0F);
        } else {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.read_only"), cx + cw / 2, by + 60, GCGuiTheme.AMBER_HOT, 0.78F, 1, cw - 12);
        }
    }

    private void renderDestroyConfirmView(GuiGraphics graphics, int wx, int by, int mouseX, int mouseY) {
        if (!this.menu.canManage) {
            this.resetDestroyConfirm();
            return;
        }

        GCGuiTheme.drawOledPanel(graphics, wx, by, BODY_W, BODY_H, GCGuiTheme.CORAL, true);

        int confirmX = wx + 24;
        int confirmY = by + 38;
        int confirmW = BODY_W - 48;
        int confirmH = 16;

        float progress = 0.0F;
        if (this.destroyHolding) {
            boolean mouseStillDown = this.minecraft != null
                    && GLFW.glfwGetMouseButton(this.minecraft.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (!mouseStillDown || !inBox(mouseX, mouseY, confirmX, confirmY, confirmW, confirmH)) {
                this.destroyHolding = false;
                this.destroyHoldStartMs = 0L;
            } else {
                long elapsedMs = Util.getMillis() - this.destroyHoldStartMs;
                progress = computeHoldProgress(elapsedMs);
                if (elapsedMs >= HOLD_CONFIRM_DURATION_MS && !this.destroySent) {
                    this.destroySent = true;
                    this.resetDestroyConfirm();
                    sendAction(
                            StationControllerActionPayload.ACTION_DESTROY_STATION,
                            StationControllerActionPayload.CONFIRM_DESTROY_TOKEN
                    );
                    if (this.minecraft != null) {
                        this.minecraft.setScreen(null);
                    }
                    return;
                }
            }
        }

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.destroy_title"), wx + BODY_W / 2, by + 10, GCGuiTheme.CORAL, 0.90F, 1, BODY_W - 16);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.destroy_warning"), wx + BODY_W / 2, by + 23, GCGuiTheme.AMBER_HOT, 0.78F, 1, BODY_W - 16);

        Component holdLabel;
        if (this.destroyHolding) {
            double remainingSec = Math.max(0.0D, (HOLD_CONFIRM_DURATION_MS - (Util.getMillis() - this.destroyHoldStartMs)) / 1000.0D);
            holdLabel = Component.translatable(
                    "ui.galacticraft.station_controller.destroy_holding",
                    String.format(Locale.ROOT, "%.1f", remainingSec)
            );
        } else {
            holdLabel = Component.translatable("ui.galacticraft.station_controller.destroy_hold");
        }

        drawDangerButton(graphics, confirmX, confirmY, confirmW, confirmH, holdLabel, mouseX, mouseY, progress);
        drawActionButton(graphics, wx + (BODY_W - 84) / 2, by + 60, 84, 14, Component.translatable("ui.galacticraft.station_controller.cancel"), mouseX, mouseY, true, GCGuiTheme.CYAN);
    }

    private void renderTeamTab(GuiGraphics graphics, int wx, int by, int mouseX, int mouseY) {
        GCGuiTheme.drawOledPanel(graphics, wx, by, BODY_W, BODY_H, GCGuiTheme.OLED_BORDER, false);

        // Add player input box + [+] button (by+6..19)
        int inputW = 186;
        graphics.fill(wx + 6, by + 6, wx + 6 + inputW, by + 19, 0xFF060B12);
        GCGuiTheme.drawOutline(graphics, wx + 6, by + 6, inputW, 13, this.teamInputFocused ? GCGuiTheme.CYAN : 0xFF334966);
        String shown = this.teamDraft + (this.teamInputFocused && ((Util.getMillis() / 500L) % 2L == 0L) ? "_" : "");
        if (shown.isEmpty() && !this.teamInputFocused) {
            graphics.drawString(this.font, Component.translatable("ui.galacticraft.station_controller.player_hint"), wx + 10, by + 9, 0xFF6A7D91, false);
        } else {
            graphics.drawString(this.font, trimTailToWidth(shown, inputW - 8), wx + 10, by + 9, GCGuiTheme.TEXT_PRIMARY, false);
        }
        drawActionButton(graphics, wx + 196, by + 6, 32, 13, Component.literal("+"), mouseX, mouseY, this.menu.canManage, GCGuiTheme.EMERALD);

        int total = this.menu.trustedNames.size();
        this.teamScrollOffset = Math.max(0, Math.min(this.teamScrollOffset, Math.max(0, total - VISIBLE_TEAM_ROWS)));

        if (total == 0) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.no_team"), wx + BODY_W / 2, by + 40, GCGuiTheme.TEXT_MUTED, 0.82F, 1, BODY_W - 20);
        } else {
            for (int row = 0; row < VISIBLE_TEAM_ROWS; row++) {
                int idx = this.teamScrollOffset + row;
                if (idx >= total) {
                    break;
                }
                int ry = by + 24 + row * 15;
                graphics.fill(wx + 6, ry, wx + 202, ry + 13, 0xFF101925);
                GCGuiTheme.drawOutline(graphics, wx + 6, ry, 196, 13, 0xFF25374D);
                graphics.fill(wx + 7, ry + 1, wx + 9, ry + 12, GCGuiTheme.EMERALD);
                graphics.drawString(this.font, trimToWidth(this.menu.trustedNames.get(idx), 166), wx + 13, ry + 3, GCGuiTheme.TEXT_PRIMARY, false);
                if (this.menu.canManage) {
                    drawActionButton(graphics, wx + 185, ry + 1, 15, 11, Component.literal("X"), mouseX, mouseY, true, GCGuiTheme.CORAL);
                }
            }
            drawActionButton(graphics, wx + 208, by + 24, 20, 19, Component.literal("^"), mouseX, mouseY, this.teamScrollOffset > 0, GCGuiTheme.CYAN);
            drawActionButton(graphics, wx + 208, by + 48, 20, 19, Component.literal("v"), mouseX, mouseY, (this.teamScrollOffset + VISIBLE_TEAM_ROWS) < total, GCGuiTheme.CYAN);
        }

        String footer = Component.translatable("ui.galacticraft.station_controller.team_count", total).getString();
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(footer), wx + 6, by + 71, GCGuiTheme.TEXT_MUTED, 0.72F, 0, BODY_W - 12);
    }

    private void drawTelemetryBar(GuiGraphics graphics, int x, int y, int w, int h, float ratio, int color) {
        graphics.fill(x, y, x + w, y + h, 0xFF0D1520);
        int fillW = Math.round(w * Mth.clamp(ratio, 0.0F, 1.0F));
        if (fillW > 0) {
            graphics.fill(x, y, x + fillW, y + h, color);
        }
    }

    private void drawMiniStatPill(GuiGraphics graphics, int x, int y, int w, int h, String label, String value, int accent) {
        graphics.fill(x, y, x + w, y + h, 0xFF0C1420);
        GCGuiTheme.drawOutline(graphics, x, y, w, h, 0xFF263850);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), x + w / 2, y + 3, GCGuiTheme.TEXT_MUTED, 0.64F, 1, w - 4);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(value), x + w / 2, y + 11, accent, 0.78F, 1, w - 4);
    }

    private void drawTabButton(GuiGraphics graphics, int x, int y, int w, int h, Component label, boolean active, int accent, int mouseX, int mouseY) {
        boolean hovered = inBox(mouseX, mouseY, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(graphics, x, y, w, h, hovered, active, accent);
        GCGuiTheme.drawScaledText(graphics, this.font, label, x + w / 2, y + (h - 6) / 2, active ? accent : GCGuiTheme.TEXT_MUTED, 0.74F, 1, w - 6);
    }

    private void drawActionButton(GuiGraphics graphics, int x, int y, int w, int h, Component label, int mouseX, int mouseY, boolean enabled, int accent) {
        boolean hovered = enabled && inBox(mouseX, mouseY, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(graphics, x, y, w, h, hovered, enabled, enabled ? accent : 0xFF334155);
        GCGuiTheme.drawScaledText(graphics, this.font, label, x + w / 2, y + (h - 6) / 2, enabled ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED, 0.74F, 1, w - 4);
    }

    private void drawDangerButton(GuiGraphics graphics, int x, int y, int w, int h, Component label, int mouseX, int mouseY, float fillProgress) {
        boolean hovered = inBox(mouseX, mouseY, x, y, w, h);
        int bgTop = hovered ? 0xFF7B222A : 0xFF5A181E;
        int bgBot = hovered ? 0xFF5A161C : 0xFF3D1014;
        graphics.fill(x + 1, y + 2, x + w + 1, y + h + 1, 0x55000000);
        graphics.fillGradient(x, y, x + w, y + h, bgTop, bgBot);
        if (fillProgress > 0.0F) {
            int barW = Math.max(1, Math.min(w - 2, Math.round((w - 2) * fillProgress)));
            graphics.fill(x + 1, y + 1, x + 1 + barW, y + h - 1, 0xFFE53935);
        }
        int outline = fillProgress > 0.0F ? GCGuiTheme.AMBER_HOT : (hovered ? 0xFFFF7A7A : GCGuiTheme.CORAL);
        GCGuiTheme.drawOutline(graphics, x, y, w, h, outline);
        GCGuiTheme.drawScaledText(graphics, this.font, label, x + w / 2, y + (h - 6) / 2, 0xFFFFF0F0, 0.78F, 1, w - 8);
    }

    private void resetDestroyConfirm() {
        this.destroyArmed = false;
        this.destroyHolding = false;
        this.destroyHoldStartMs = 0L;
    }

    public static float computeHoldProgress(long elapsedMs) {
        if (elapsedMs <= 0L) {
            return 0.0F;
        }
        if (elapsedMs >= HOLD_CONFIRM_DURATION_MS) {
            return 1.0F;
        }
        return (float) elapsedMs / (float) HOLD_CONFIRM_DURATION_MS;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.menu.powered && this.menu.isStationDimension) {
            int wx = this.leftPos + WORK_X;
            int ty = this.topPos + TAB_Y;
            int by = this.topPos + BODY_Y;

            // Tabs
            if (inBox(mouseX, mouseY, wx, ty, TAB_W, TAB_H)) {
                this.activeTab = TAB_INFO;
                this.nameInputFocused = false;
                this.teamInputFocused = false;
                this.resetDestroyConfirm();
                this.playButtonSound();
                return true;
            }
            if (inBox(mouseX, mouseY, wx + 79, ty, TAB_W, TAB_H)) {
                this.activeTab = TAB_CONFIG;
                this.teamInputFocused = false;
                this.playButtonSound();
                return true;
            }
            if (inBox(mouseX, mouseY, wx + 158, ty, TAB_W, TAB_H)) {
                this.activeTab = TAB_TEAM;
                this.nameInputFocused = false;
                this.resetDestroyConfirm();
                this.playButtonSound();
                return true;
            }

            if (this.activeTab == TAB_CONFIG) {
                if (this.destroyArmed) {
                    int confirmX = wx + 24;
                    int confirmY = by + 38;
                    int confirmW = BODY_W - 48;
                    if (this.menu.canManage && inBox(mouseX, mouseY, confirmX, confirmY, confirmW, 16)) {
                        this.destroyHolding = true;
                        this.destroyHoldStartMs = Util.getMillis();
                        return true;
                    }
                    if (inBox(mouseX, mouseY, wx + (BODY_W - 84) / 2, by + 60, 84, 14)) {
                        this.resetDestroyConfirm();
                        this.playButtonSound();
                        return true;
                    }
                    return true;
                }

                int cx = wx + 88;
                int cw = BODY_W - 88;
                this.nameInputFocused = inBox(mouseX, mouseY, cx + 6, by + 16, 98, 13) && this.menu.canManage;
                if (this.nameInputFocused) {
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, cx + 107, by + 16, 33, 13)) {
                    sendAction(StationControllerActionPayload.ACTION_RENAME, this.nameDraft);
                    this.nameInputFocused = false;
                    this.playButtonSound();
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, cx + 6, by + 35, cw - 12, 14)) {
                    sendAction(StationControllerActionPayload.ACTION_TOGGLE_VISIBILITY, "");
                    this.playButtonSound();
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, cx + 6, by + 56, cw - 12, 16)) {
                    this.nameInputFocused = false;
                    this.destroyArmed = true;
                    this.destroyHolding = false;
                    this.destroyHoldStartMs = 0L;
                    this.playButtonSound();
                    return true;
                }
            } else if (this.activeTab == TAB_TEAM) {
                this.teamInputFocused = inBox(mouseX, mouseY, wx + 6, by + 6, 186, 13) && this.menu.canManage;
                if (this.teamInputFocused) {
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, wx + 196, by + 6, 32, 13)) {
                    if (!this.teamDraft.trim().isEmpty()) {
                        sendAction(StationControllerActionPayload.ACTION_TRUST_PLAYER, this.teamDraft.trim());
                        this.teamDraft = "";
                    }
                    this.teamInputFocused = false;
                    this.playButtonSound();
                    return true;
                }
                if (inBox(mouseX, mouseY, wx + 208, by + 24, 20, 19) && this.teamScrollOffset > 0) {
                    this.teamScrollOffset--;
                    this.playButtonSound();
                    return true;
                }
                if (inBox(mouseX, mouseY, wx + 208, by + 48, 20, 19) && (this.teamScrollOffset + VISIBLE_TEAM_ROWS) < this.menu.trustedNames.size()) {
                    this.teamScrollOffset++;
                    this.playButtonSound();
                    return true;
                }
                if (this.menu.canManage) {
                    for (int row = 0; row < VISIBLE_TEAM_ROWS; row++) {
                        int idx = this.teamScrollOffset + row;
                        if (idx >= this.menu.trustedNames.size()) {
                            break;
                        }
                        int ry = by + 24 + row * 15;
                        if (inBox(mouseX, mouseY, wx + 185, ry + 1, 15, 11)) {
                            sendAction(StationControllerActionPayload.ACTION_DISTRUST_PLAYER, this.menu.trustedNames.get(idx));
                            this.playButtonSound();
                            return true;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.destroyHolding) {
            this.destroyHolding = false;
            this.destroyHoldStartMs = 0L;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.destroyArmed && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.resetDestroyConfirm();
            return true;
        }
        if (this.nameInputFocused || this.teamInputFocused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.nameInputFocused = false;
                this.teamInputFocused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                if (this.nameInputFocused) {
                    sendAction(StationControllerActionPayload.ACTION_RENAME, this.nameDraft);
                    this.nameInputFocused = false;
                } else if (this.teamInputFocused && !this.teamDraft.trim().isEmpty()) {
                    sendAction(StationControllerActionPayload.ACTION_TRUST_PLAYER, this.teamDraft.trim());
                    this.teamDraft = "";
                    this.teamInputFocused = false;
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (this.nameInputFocused && !this.nameDraft.isEmpty()) {
                    this.nameDraft = this.nameDraft.substring(0, this.nameDraft.length() - 1);
                } else if (this.teamInputFocused && !this.teamDraft.isEmpty()) {
                    this.teamDraft = this.teamDraft.substring(0, this.teamDraft.length() - 1);
                }
                return true;
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.nameInputFocused && StringUtil.isAllowedChatCharacter(codePoint)) {
            if (this.nameDraft.length() < 32) {
                this.nameDraft += codePoint;
            }
            return true;
        }
        if (this.teamInputFocused && StringUtil.isAllowedChatCharacter(codePoint)) {
            if (this.teamDraft.length() < 24) {
                this.teamDraft += codePoint;
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void sendAction(byte action, String value) {
        ClientPlayNetworking.send(new StationControllerActionPayload(this.menu.blockPos, action, value));
    }

    public static String formatOrbitDuration(int totalSeconds) {
        int secs = Math.max(0, totalSeconds);
        int days = secs / 86400;
        int hours = (secs % 86400) / 3600;
        int minutes = (secs % 3600) / 60;
        int remSecs = secs % 60;
        if (days > 0) {
            return String.format(Locale.ROOT, "%dd %02dh %02dm", days, hours, minutes);
        }
        return String.format(Locale.ROOT, "%02dh %02dm %02ds", hours, minutes, remSecs);
    }

    private String trimToWidth(String value, int maxWidth) {
        String out = value;
        while (!out.isEmpty() && this.font.width(out) > maxWidth) {
            out = out.substring(0, out.length() - 1);
        }
        return out;
    }

    private String trimTailToWidth(String value, int maxWidth) {
        String out = value;
        while (!out.isEmpty() && this.font.width(out) > maxWidth) {
            out = out.substring(1);
        }
        return out;
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
