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

import dev.galacticraft.machinelib.client.api.screen.MachineScreen;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity;
import dev.galacticraft.mod.network.c2s.StationControllerActionPayload;
import dev.galacticraft.mod.screen.StationControllerMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Aerospace command-terminal GUI for {@link StationControllerBlockEntity}, aligned cleanly inside
 * the {@code 176x166} machine frame above the {@code y=84} player inventory.
 */
@Environment(EnvType.CLIENT)
public class StationControllerScreen extends MachineScreen<StationControllerBlockEntity, StationControllerMenu> {
    private static final int PANEL_X = 30;
    private static final int PANEL_Y = 16;
    private static final int PANEL_W = 138;
    private static final int PANEL_H = 64;

    private static final int TAB_INFO = 0;
    private static final int TAB_CONFIG = 1;
    private static final int TAB_TEAM = 2;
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
        super(handler, title, Constant.ScreenTexture.OXYGEN_SEALER_SCREEN);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.capacitorX = 8;
        this.capacitorY = 17;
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
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int px = this.leftPos + PANEL_X;
        int py = this.topPos + PANEL_Y;

        graphics.fill(px, py, px + PANEL_W, py + PANEL_H, 0xFF101822);
        graphics.renderOutline(px, py, PANEL_W, PANEL_H, this.menu.powered ? 0xFF3A5A78 : 0xFF8C3A3A);

        if (!this.menu.powered) {
            this.wasPowered = false;
            this.nameInputFocused = false;
            this.teamInputFocused = false;
            this.resetDestroyConfirm();
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("ui.galacticraft.station_controller.locked"),
                    px + PANEL_W / 2,
                    py + 14,
                    0xFFFF6666
            );
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("ui.galacticraft.station_controller.no_power"),
                    px + PANEL_W / 2,
                    py + 29,
                    0xFFFFB84D
            );
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("ui.galacticraft.station_controller.insert_battery"),
                    px + PANEL_W / 2,
                    py + 44,
                    0xFF9EB4C8
            );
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
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("ui.galacticraft.station_controller.not_in_station"),
                    px + PANEL_W / 2,
                    py + 26,
                    0xFFFFB84D
            );
            return;
        }

        // Top 3 tabs (y+2..12)
        drawTabButton(graphics, px + 2, py + 2, 43, 10, Component.translatable("ui.galacticraft.station_controller.tab.info"), this.activeTab == TAB_INFO, mouseX, mouseY);
        drawTabButton(graphics, px + 47, py + 2, 44, 10, Component.translatable("ui.galacticraft.station_controller.tab.config"), this.activeTab == TAB_CONFIG, mouseX, mouseY);
        drawTabButton(graphics, px + 93, py + 2, 43, 10, Component.translatable("ui.galacticraft.station_controller.tab.team"), this.activeTab == TAB_TEAM, mouseX, mouseY);

        switch (this.activeTab) {
            case TAB_INFO -> renderInfoTab(graphics, px, py);
            case TAB_CONFIG -> renderConfigTab(graphics, px, py, mouseX, mouseY);
            case TAB_TEAM -> renderTeamTab(graphics, px, py, mouseX, mouseY);
            default -> renderInfoTab(graphics, px, py);
        }
    }

    private void renderInfoTab(GuiGraphics graphics, int px, int py) {
        String name = this.menu.stationName.isEmpty() ? "Station" : trimToWidth(this.menu.stationName, 92);
        graphics.drawString(this.font, name, px + 4, py + 15, 0xFF7BE8FF, false);

        String visBadge = this.menu.stationPublic ? "PUB" : "PRIV";
        int visColor = this.menu.stationPublic ? 0xFF66E094 : 0xFF6EC8FF;
        graphics.drawString(this.font, visBadge, px + PANEL_W - this.font.width(visBadge) - 4, py + 15, visColor, false);

        String orbitLine = Component.translatable("ui.galacticraft.station_controller.orbit_time", formatOrbitDuration(this.menu.orbitSeconds)).getString();
        graphics.drawString(this.font, trimToWidth(orbitLine, PANEL_W - 8), px + 4, py + 25, 0xFFE2F1FF, false);

        int netEnergy = this.menu.energyGenPerTick - this.menu.energyUsePerTick;
        String energyLine = String.format(Locale.ROOT, "E: +%d / -%d gJ/t", this.menu.energyGenPerTick, this.menu.energyUsePerTick);
        graphics.drawString(this.font, trimToWidth(energyLine, PANEL_W - 8), px + 4, py + 35, netEnergy >= 0 ? 0xFF66E094 : 0xFFFF8866, false);

        // Convert droplets/tick to mB/s (1 mB = 81 droplets, 20 ticks/s)
        long o2GenMbS = Math.round((this.menu.oxygenGenPerTick * 20.0D) / 81.0D);
        long o2UseMbS = Math.round((this.menu.oxygenUsePerTick * 20.0D) / 81.0D);
        String o2Line = String.format(Locale.ROOT, "O2: +%d / -%d mB/s", o2GenMbS, o2UseMbS);
        graphics.drawString(this.font, trimToWidth(o2Line, PANEL_W - 8), px + 4, py + 45, o2GenMbS >= o2UseMbS ? 0xFF7BE8FF : 0xFFFFB84D, false);

        String sysLine = String.format(
                Locale.ROOT,
                "Ports:%d(%d) Seal:%d/%d",
                this.menu.dockingPortCount,
                this.menu.dockedRocketCount,
                this.menu.sealedSealerCount,
                this.menu.totalSealerCount
        );
        graphics.drawString(this.font, trimToWidth(sysLine, PANEL_W - 8), px + 4, py + 54, 0xFFAEC7DB, false);
    }

    private void renderConfigTab(GuiGraphics graphics, int px, int py, int mouseX, int mouseY) {
        if (this.destroyArmed) {
            renderDestroyConfirmView(graphics, px, py, mouseX, mouseY);
            return;
        }

        String ownerLine = Component.translatable("ui.galacticraft.station_controller.owner", this.menu.ownerName.isEmpty() ? "-" : this.menu.ownerName).getString();
        graphics.drawString(this.font, trimToWidth(ownerLine, PANEL_W - 8), px + 4, py + 14, 0xFFAEC7DB, false);

        // Station name input field (y+23..34)
        int inputW = 98;
        graphics.fill(px + 4, py + 23, px + 4 + inputW, py + 34, 0xFF0A1018);
        graphics.renderOutline(px + 4, py + 23, inputW, 11, this.nameInputFocused ? 0xFF7BE8FF : 0xFF426485);
        String shown = this.nameDraft + (this.nameInputFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L) ? "_" : "");
        graphics.drawString(this.font, trimTailToWidth(shown, inputW - 6), px + 7, py + 25, 0xFFFFFFFF, false);

        drawButton(
                graphics,
                px + 105,
                py + 23,
                29,
                11,
                Component.translatable("ui.galacticraft.station_controller.save"),
                mouseX,
                mouseY,
                this.menu.canManage ? 0xFF1B5E3C : 0xFF2A2E35
        );

        // Visibility toggle button (y+36..47)
        Component visLabel = Component.translatable(
                this.menu.stationPublic
                        ? "ui.galacticraft.station_controller.visibility_public"
                        : "ui.galacticraft.station_controller.visibility_private"
        );
        drawButton(
                graphics,
                px + 4,
                py + 36,
                130,
                11,
                visLabel,
                mouseX,
                mouseY,
                this.menu.canManage ? (this.menu.stationPublic ? 0xFF1B5E3C : 0xFF1B3A57) : 0xFF2A2E35
        );

        if (this.menu.canManage) {
            // Destroy Station step-1 trigger button (y+49..61)
            drawDangerButton(
                    graphics,
                    px + 4,
                    py + 49,
                    130,
                    12,
                    Component.translatable("ui.galacticraft.station_controller.destroy"),
                    mouseX,
                    mouseY,
                    0.0F
            );
        } else {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("ui.galacticraft.station_controller.read_only"),
                    px + PANEL_W / 2,
                    py + 52,
                    0xFFFF9E5E
            );
        }
    }

    private void renderDestroyConfirmView(GuiGraphics graphics, int px, int py, int mouseX, int mouseY) {
        if (!this.menu.canManage) {
            this.resetDestroyConfirm();
            return;
        }

        int confirmX = px + 4;
        int confirmY = py + 37;
        int confirmW = 130;
        int confirmH = 12;

        float progress = 0.0F;
        if (this.destroyHolding) {
            boolean mouseStillDown = this.minecraft != null
                    && GLFW.glfwGetMouseButton(this.minecraft.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (!mouseStillDown || !inBox(mouseX, mouseY, confirmX, confirmY, confirmW, confirmH)) {
                this.destroyHolding = false;
                this.destroyHoldStartMs = 0L;
            } else {
                long elapsedMs = System.currentTimeMillis() - this.destroyHoldStartMs;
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

        graphics.drawCenteredString(
                this.font,
                Component.translatable("ui.galacticraft.station_controller.destroy_title"),
                px + PANEL_W / 2,
                py + 16,
                0xFFFF5555
        );
        graphics.drawCenteredString(
                this.font,
                Component.translatable("ui.galacticraft.station_controller.destroy_warning"),
                px + PANEL_W / 2,
                py + 26,
                0xFFFFB84D
        );

        Component holdLabel;
        if (this.destroyHolding) {
            double remainingSec = Math.max(0.0D, (HOLD_CONFIRM_DURATION_MS - (System.currentTimeMillis() - this.destroyHoldStartMs)) / 1000.0D);
            holdLabel = Component.translatable(
                    "ui.galacticraft.station_controller.destroy_holding",
                    String.format(Locale.ROOT, "%.1f", remainingSec)
            );
        } else {
            holdLabel = Component.translatable("ui.galacticraft.station_controller.destroy_hold");
        }

        drawDangerButton(graphics, confirmX, confirmY, confirmW, confirmH, holdLabel, mouseX, mouseY, progress);

        drawButton(
                graphics,
                px + 34,
                py + 52,
                70,
                10,
                Component.translatable("ui.galacticraft.station_controller.cancel"),
                mouseX,
                mouseY,
                0xFF233042
        );
    }

    private void drawDangerButton(GuiGraphics graphics, int x, int y, int w, int h, Component label, int mouseX, int mouseY, float fillProgress) {
        boolean hovered = inBox(mouseX, mouseY, x, y, w, h);
        int bg = hovered ? 0xFF7B222A : 0xFF5A181E;
        graphics.fill(x, y, x + w, y + h, bg);
        if (fillProgress > 0.0F) {
            int barW = Math.max(1, Math.min(w - 2, Math.round((w - 2) * fillProgress)));
            graphics.fill(x + 1, y + 1, x + 1 + barW, y + h - 1, 0xFFE53935);
        }
        int outline = fillProgress > 0.0F ? 0xFFFFD54F : (hovered ? 0xFFFF7A7A : 0xFFAA3B44);
        graphics.renderOutline(x, y, w, h, outline);
        graphics.drawCenteredString(this.font, label, x + w / 2, y + (h - 7) / 2, 0xFFFFF0F0);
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

    private void renderTeamTab(GuiGraphics graphics, int px, int py, int mouseX, int mouseY) {
        // Add player input field + [+] button (y+15..26)
        int inputW = 104;
        graphics.fill(px + 4, py + 15, px + 4 + inputW, py + 26, 0xFF0A1018);
        graphics.renderOutline(px + 4, py + 15, inputW, 11, this.teamInputFocused ? 0xFF7BE8FF : 0xFF426485);
        String shown = this.teamDraft + (this.teamInputFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L) ? "_" : "");
        if (shown.isEmpty() && !this.teamInputFocused) {
            graphics.drawString(this.font, Component.translatable("ui.galacticraft.station_controller.player_hint"), px + 7, py + 17, 0xFF6A7D91, false);
        } else {
            graphics.drawString(this.font, trimTailToWidth(shown, inputW - 6), px + 7, py + 17, 0xFFFFFFFF, false);
        }
        drawButton(
                graphics,
                px + 111,
                py + 15,
                23,
                11,
                Component.literal("+"),
                mouseX,
                mouseY,
                this.menu.canManage ? 0xFF1B5E3C : 0xFF2A2E35
        );

        // Trusted list (2 visible rows at y+29..39 and y+41..51) + scroll arrows
        int total = this.menu.trustedNames.size();
        this.teamScrollOffset = Math.max(0, Math.min(this.teamScrollOffset, Math.max(0, total - 2)));

        if (total == 0) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("ui.galacticraft.station_controller.no_team"),
                    px + PANEL_W / 2,
                    py + 36,
                    0xFF7A90A6
            );
        } else {
            for (int row = 0; row < 2; row++) {
                int idx = this.teamScrollOffset + row;
                if (idx >= total) {
                    break;
                }
                int ry = py + 29 + row * 12;
                graphics.fill(px + 4, ry, px + 112, ry + 10, 0xFF152230);
                graphics.drawString(this.font, trimToWidth(this.menu.trustedNames.get(idx), 92), px + 7, ry + 1, 0xFFD9EEFF, false);
                if (this.menu.canManage) {
                    drawButton(graphics, px + 99, ry, 13, 10, Component.literal("X"), mouseX, mouseY, 0xFF6B242A);
                }
            }
            drawButton(graphics, px + 116, py + 29, 18, 10, Component.literal("^"), mouseX, mouseY, this.teamScrollOffset > 0 ? 0xFF233042 : 0xFF161D26);
            drawButton(graphics, px + 116, py + 41, 18, 10, Component.literal("v"), mouseX, mouseY, (this.teamScrollOffset + 2) < total ? 0xFF233042 : 0xFF161D26);
        }

        String footer = Component.translatable("ui.galacticraft.station_controller.team_count", total).getString();
        graphics.drawString(this.font, trimToWidth(footer, PANEL_W - 8), px + 4, py + 54, 0xFF8FA8BF, false);
    }

    private void drawTabButton(GuiGraphics graphics, int x, int y, int w, int h, Component label, boolean active, int mouseX, int mouseY) {
        drawButton(graphics, x, y, w, h, label, mouseX, mouseY, active ? 0xFF265C7A : 0xFF172230);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, Component label, int mouseX, int mouseY, int baseColor) {
        boolean hovered = inBox(mouseX, mouseY, x, y, w, h);
        int fill = hovered ? (baseColor | 0x00181818) : baseColor;
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.renderOutline(x, y, w, h, hovered ? 0xFF8CE6FF : 0xFF426485);
        graphics.drawCenteredString(this.font, label, x + w / 2, y + (h - 7) / 2, 0xFFEBF7FF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.menu.powered && this.menu.isStationDimension) {
            int px = this.leftPos + PANEL_X;
            int py = this.topPos + PANEL_Y;

            // Tabs
            if (inBox(mouseX, mouseY, px + 2, py + 2, 43, 10)) {
                this.activeTab = TAB_INFO;
                this.nameInputFocused = false;
                this.teamInputFocused = false;
                this.resetDestroyConfirm();
                return true;
            }
            if (inBox(mouseX, mouseY, px + 47, py + 2, 44, 10)) {
                this.activeTab = TAB_CONFIG;
                this.teamInputFocused = false;
                return true;
            }
            if (inBox(mouseX, mouseY, px + 93, py + 2, 43, 10)) {
                this.activeTab = TAB_TEAM;
                this.nameInputFocused = false;
                this.resetDestroyConfirm();
                return true;
            }

            if (this.activeTab == TAB_CONFIG) {
                if (this.destroyArmed) {
                    if (this.menu.canManage && inBox(mouseX, mouseY, px + 4, py + 37, 130, 12)) {
                        this.destroyHolding = true;
                        this.destroyHoldStartMs = System.currentTimeMillis();
                        return true;
                    }
                    if (inBox(mouseX, mouseY, px + 34, py + 52, 70, 10)) {
                        this.resetDestroyConfirm();
                        return true;
                    }
                    return true;
                }

                this.nameInputFocused = inBox(mouseX, mouseY, px + 4, py + 23, 98, 11) && this.menu.canManage;
                if (this.nameInputFocused) {
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, px + 105, py + 23, 29, 11)) {
                    sendAction(StationControllerActionPayload.ACTION_RENAME, this.nameDraft);
                    this.nameInputFocused = false;
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, px + 4, py + 36, 130, 11)) {
                    sendAction(StationControllerActionPayload.ACTION_TOGGLE_VISIBILITY, "");
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, px + 4, py + 49, 130, 12)) {
                    this.nameInputFocused = false;
                    this.destroyArmed = true;
                    this.destroyHolding = false;
                    this.destroyHoldStartMs = 0L;
                    return true;
                }
            } else if (this.activeTab == TAB_TEAM) {
                this.teamInputFocused = inBox(mouseX, mouseY, px + 4, py + 15, 104, 11) && this.menu.canManage;
                if (this.teamInputFocused) {
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, px + 111, py + 15, 23, 11)) {
                    if (!this.teamDraft.trim().isEmpty()) {
                        sendAction(StationControllerActionPayload.ACTION_TRUST_PLAYER, this.teamDraft.trim());
                        this.teamDraft = "";
                    }
                    this.teamInputFocused = false;
                    return true;
                }
                if (inBox(mouseX, mouseY, px + 116, py + 29, 18, 10) && this.teamScrollOffset > 0) {
                    this.teamScrollOffset--;
                    return true;
                }
                if (inBox(mouseX, mouseY, px + 116, py + 41, 18, 10) && (this.teamScrollOffset + 2) < this.menu.trustedNames.size()) {
                    this.teamScrollOffset++;
                    return true;
                }
                if (this.menu.canManage) {
                    for (int row = 0; row < 2; row++) {
                        int idx = this.teamScrollOffset + row;
                        if (idx >= this.menu.trustedNames.size()) {
                            break;
                        }
                        int ry = py + 29 + row * 12;
                        if (inBox(mouseX, mouseY, px + 99, ry, 13, 10)) {
                            sendAction(StationControllerActionPayload.ACTION_DISTRUST_PLAYER, this.menu.trustedNames.get(idx));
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
