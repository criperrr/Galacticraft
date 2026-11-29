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
import dev.galacticraft.mod.content.block.entity.machine.AutoLaunchMode;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.network.c2s.UpdateLaunchControllerPayload;
import dev.galacticraft.mod.screen.LaunchControllerMenu;
import dev.galacticraft.mod.util.Translations;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Modern GC5 Aerospace Mission-Control HUD ({@code 224x222}) for {@code LAUNCH_CONTROLLER}:
 * provides global Local/Destination frequency uplink, live rocket fuel &amp; cargo telemetry,
 * 10 launch trigger policies including quick time presets ({@code 10s/30s/1m/5m/10m}),
 * fine/coarse custom timer controls ({@code 1s..3600s}, Shift-click {@code +/-60s}),
 * live countdown progress bar, chunkloading toggle, and manual autonomous launch command.
 */
@Environment(EnvType.CLIENT)
public class LaunchControllerScreen extends MachineScreen<LaunchControllerBlockEntity, LaunchControllerMenu> {
    private static final int SCREEN_W = 224;
    private static final int SCREEN_H = 222;

    private static final int[] PRESET_SECONDS = new int[]{10, 30, 60, 300, 600};
    private static final String[] PRESET_LABELS = new String[]{"10s", "30s", "1m", "5m", "10m"};
    private static final int[] PRESET_X = new int[]{35, 58, 81, 101, 121};
    private static final int[] PRESET_W = new int[]{21, 21, 18, 18, 22};

    private EditBox localFreqBox;
    private EditBox destFreqBox;

    private int lastSyncedLocal = Integer.MIN_VALUE;
    private int lastSyncedDest = Integer.MIN_VALUE;

    public LaunchControllerScreen(LaunchControllerMenu handler, Inventory inv, Component title) {
        super(handler, title, Constant.ScreenTexture.LAUNCH_CONTROLLER_SCREEN);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 8;
        this.capacitorY = 24;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 126;
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        graphics.drawString(this.font, this.title, 8, 6, 0xFFEAF6FF, true);
    }

    @Override
    protected void init() {
        super.init();

        this.localFreqBox = new EditBox(this.font, this.leftPos + 55, this.topPos + 25, 44, 12, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LOCAL_FREQ));
        this.localFreqBox.setMaxLength(6);
        this.localFreqBox.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        this.localFreqBox.setValue(String.valueOf(this.menu.localFrequency));
        this.localFreqBox.setTextColor(0xFF7BE8FF);
        this.localFreqBox.setTextColorUneditable(0xFF64748B);
        this.addRenderableWidget(this.localFreqBox);

        this.destFreqBox = new EditBox(this.font, this.leftPos + 135, this.topPos + 25, 44, 12, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_FREQ));
        this.destFreqBox.setMaxLength(6);
        this.destFreqBox.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        this.destFreqBox.setValue(String.valueOf(this.menu.destinationFrequency));
        this.destFreqBox.setTextColor(0xFF68F5B2);
        this.destFreqBox.setTextColorUneditable(0xFF64748B);
        this.addRenderableWidget(this.destFreqBox);

        this.lastSyncedLocal = this.menu.localFrequency;
        this.lastSyncedDest = this.menu.destinationFrequency;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!this.localFreqBox.isFocused() && this.menu.localFrequency != this.lastSyncedLocal) {
            this.localFreqBox.setValue(String.valueOf(this.menu.localFrequency));
            this.lastSyncedLocal = this.menu.localFrequency;
        }
        if (!this.destFreqBox.isFocused() && this.menu.destinationFrequency != this.lastSyncedDest) {
            this.destFreqBox.setValue(String.valueOf(this.menu.destinationFrequency));
            this.lastSyncedDest = this.menu.destinationFrequency;
        }
    }

    private void sendUpdate(boolean autoLaunch, AutoLaunchMode mode, int customSeconds, boolean chunkLoad, boolean manualLaunch) {
        int localFreq = parseFreq(this.localFreqBox != null ? this.localFreqBox.getValue() : "", this.menu.localFrequency);
        int destFreq = parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
        int clampedSec = LaunchControllerBlockEntity.clampCustomDelaySeconds(customSeconds);
        this.lastSyncedLocal = localFreq;
        this.lastSyncedDest = destFreq;
        ClientPlayNetworking.send(new UpdateLaunchControllerPayload(
                localFreq,
                destFreq,
                autoLaunch,
                mode.ordinal(),
                clampedSec,
                chunkLoad,
                manualLaunch
        ));
    }

    private int activeDisplayDelaySeconds() {
        AutoLaunchMode mode = this.menu.getAutoLaunchMode();
        if (mode == AutoLaunchMode.CUSTOM_DELAY) {
            return this.menu.customDelaySeconds;
        }
        if (mode.isTimed()) {
            return Math.max(1, mode.delayTicks() / 20);
        }
        return this.menu.customDelaySeconds;
    }

    private boolean canManualLaunch() {
        int parsedDest = parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
        return this.menu.rocketPresent
                && !this.menu.rocketLaunching
                && !this.menu.frequencyConflict
                && parsedDest > LaunchFrequencySavedData.UNSET_FREQUENCY
                && parsedDest != this.menu.localFrequency;
    }

    private static int parseFreq(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return LaunchFrequencySavedData.UNSET_FREQUENCY;
        }
        try {
            return LaunchFrequencySavedData.clampFrequency(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String formatDuration(int totalSeconds) {
        int clamped = Math.max(0, totalSeconds);
        int mins = clamped / 60;
        int secs = clamped % 60;
        if (mins >= 60) {
            int hrs = mins / 60;
            return String.format("%dh%02dm", hrs, mins % 60);
        }
        if (mins > 0) {
            return String.format("%02d:%02d", mins, secs);
        }
        return secs + "s";
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if ((this.localFreqBox != null && this.localFreqBox.isFocused())
                    || (this.destFreqBox != null && this.destFreqBox.isFocused())) {
                this.sendUpdate(
                        this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode(),
                        this.menu.customDelaySeconds,
                        this.menu.chunkLoadEnabled,
                        false
                );
                return true;
            }
        }
        if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
            if (this.localFreqBox != null && this.localFreqBox.isFocused()) {
                return this.localFreqBox.keyPressed(keyCode, scanCode, modifiers) || true;
            }
            if (this.destFreqBox != null && this.destFreqBox.isFocused()) {
                return this.destFreqBox.keyPressed(keyCode, scanCode, modifiers) || true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = this.leftPos;
            int y = this.topPos;

            // OK button (apply frequencies)
            if (mouseIn(mouseX, mouseY, x + 183, y + 25, 29, 12)) {
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }

            // Mode selector: < (prev), center pill (next), > (next)
            if (mouseIn(mouseX, mouseY, x + 35, y + 59, 14, 13)) {
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode().previous(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 51, y + 59, 145, 13) || mouseIn(mouseX, mouseY, x + 198, y + 59, 14, 13)) {
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode().next(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }

            // 5 Quick Time Preset buttons: 10s, 30s, 1m, 5m, 10m
            for (int i = 0; i < PRESET_SECONDS.length; i++) {
                if (mouseIn(mouseX, mouseY, x + PRESET_X[i], y + 75, PRESET_W[i], 12)) {
                    int sec = PRESET_SECONDS[i];
                    AutoLaunchMode targetMode = switch (sec) {
                        case 10 -> AutoLaunchMode.TEN_SECOND_DELAY;
                        case 30 -> AutoLaunchMode.THIRTY_SECOND_DELAY;
                        case 60 -> AutoLaunchMode.ONE_MINUTE_DELAY;
                        case 300 -> AutoLaunchMode.FIVE_MINUTE_DELAY;
                        default -> AutoLaunchMode.CUSTOM_DELAY;
                    };
                    this.sendUpdate(this.menu.autoLaunchEnabled, targetMode, sec, this.menu.chunkLoadEnabled, false);
                    return true;
                }
            }

            // Fine/coarse timer steppers: -10 (Shift: -60), -1, +1, +10 (Shift: +60)
            int coarseDelta = Screen.hasShiftDown() ? 60 : 10;
            if (mouseIn(mouseX, mouseY, x + 147, y + 75, 18, 12)) {
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() - coarseDelta);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 167, y + 75, 13, 12)) {
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() - 1);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 182, y + 75, 13, 12)) {
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() + 1);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 197, y + 75, 15, 12)) {
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() + coarseDelta);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }

            // Card 3 controls: AUTO toggle, CHUNK toggle, LAUNCH command
            if (mouseIn(mouseX, mouseY, x + 35, y + 108, 58, 13)) {
                this.sendUpdate(!this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 96, y + 108, 62, 13)) {
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, !this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 161, y + 108, 51, 13) && this.canManualLaunch()) {
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, true);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int x = this.leftPos;
        int y = this.topPos;

        // 1. Modern GC5 dark-slate aerospace chassis + left power column + player inventory grid
        ResearchWorkbenchScreen.drawChassis(graphics, x, y, SCREEN_W, SCREEN_H);

        // Header status badge (top-right inside header strip)
        this.drawHeaderStatusBadge(graphics, x, y);

        // Energy bar frame (x+7..25, y+23..73) + Battery slot (x+7, y+79)
        graphics.fill(x + 7, y + 23, x + 25, y + 73, 0xFF0B111A);
        graphics.renderOutline(x + 7, y + 23, 18, 50, 0xFF2E435A);
        ResearchWorkbenchScreen.drawSlot(graphics, x + 7, y + 79, 0xFF2B3D52);

        // Player inventory grid (x+31, y+135 matches menu player inv at 32, 136)
        ResearchWorkbenchScreen.drawPlayerInvGrid(graphics, x + 31, y + 135);

        // =====================================================================
        // CARD 1: FREQUENCY UPLINK & ROCKET TELEMETRY (x+31..216, y+22..53)
        // =====================================================================
        int card1Border = this.menu.frequencyConflict ? 0xFFE84545 : (this.menu.destinationValid ? 0xFF2D6A56 : 0xFF28435C);
        graphics.fill(x + 31, y + 22, x + 216, y + 53, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + 22, 185, 31, card1Border);

        graphics.drawString(this.font, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LOCAL_FREQ), x + 35, y + 27, 0xFF7BE8FF, false);
        graphics.drawString(this.font, "->", x + 101, y + 27, 0xFF47637E, false);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_FREQ), x + 114, y + 27, 0xFF68F5B2, false);

        this.drawAerospaceBtn(graphics, x + 183, y + 25, 29, 12, "OK", mouseX, mouseY, false, 0xFF15344E, 0xFF38BDF8);

        // Telemetry sub-strip inside Card 1 (y+41..50)
        int ledColor;
        Component linkLabel;
        int linkColor;
        if (this.menu.frequencyConflict) {
            ledColor = 0xFFE84545;
            linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_FREQ_CONFLICT);
            linkColor = 0xFFFF6B6B;
        } else if (this.menu.destinationFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY) {
            ledColor = 0xFF64748B;
            linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_ORBIT_HOLD);
            linkColor = 0xFF94A3B8;
        } else if (this.menu.destinationValid) {
            ledColor = 0xFF34D399;
            linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_OK, this.menu.destinationFrequency);
            linkColor = 0xFF68F5B2;
        } else {
            ledColor = 0xFFF59E0B;
            linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_MISSING, this.menu.destinationFrequency);
            linkColor = 0xFFFBBF24;
        }
        graphics.fill(x + 35, y + 42, x + 39, y + 48, ledColor);
        graphics.drawString(this.font, linkLabel, x + 42, y + 41, linkColor, false);

        // Right-aligned live rocket telemetry (Fuel % + Cargo X/Y)
        String rocketStat;
        int rocketStatColor;
        if (this.menu.rocketLaunching) {
            rocketStat = "T-LAUNCH";
            rocketStatColor = 0xFF38BDF8;
        } else if (this.menu.rocketPresent) {
            rocketStat = "F:" + this.menu.rocketFuelPercent + "% C:" + this.menu.rocketCargoOccupied + "/" + this.menu.rocketCargoCapacity;
            rocketStatColor = 0xFF7BE8FF;
        } else if (this.menu.padLinked) {
            rocketStat = "PAD OK";
            rocketStatColor = 0xFFFBBF24;
        } else {
            rocketStat = "NO PAD";
            rocketStatColor = 0xFFCC6666;
        }
        graphics.drawString(this.font, rocketStat, x + 213 - this.font.width(rocketStat), y + 41, rocketStatColor, false);

        // =====================================================================
        // CARD 2: TRIGGER MODE, TIME PRESETS, STEPPERS & COUNTDOWN (y+56..103)
        // =====================================================================
        AutoLaunchMode mode = this.menu.getAutoLaunchMode();
        graphics.fill(x + 31, y + 56, x + 216, y + 103, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + 56, 185, 47, mode.isTimed() ? 0xFF2E5D7E : 0xFF28435C);

        // Row A: < [Trigger Mode] >
        this.drawAerospaceBtn(graphics, x + 35, y + 59, 14, 13, "<", mouseX, mouseY, false, 0xFF122334, 0xFF38BDF8);
        Component modeText = mode == AutoLaunchMode.CUSTOM_DELAY
                ? Component.translatable(mode.translationKey(), formatDuration(this.menu.customDelaySeconds))
                : Component.translatable(mode.translationKey());
        boolean modeHov = mouseIn(mouseX, mouseY, x + 51, y + 59, 145, 13);
        graphics.fill(x + 51, y + 59, x + 196, y + 72, modeHov ? 0xFF17314A : 0xFF102030);
        graphics.renderOutline(x + 51, y + 59, 145, 13, modeHov ? 0xFF38BDF8 : 0xFF2B4662);
        String modeStr = this.font.plainSubstrByWidth(modeText.getString(), 138);
        graphics.drawString(this.font, modeStr, x + 51 + (145 - this.font.width(modeStr)) / 2, y + 62, 0xFFEAF6FF, false);
        this.drawAerospaceBtn(graphics, x + 198, y + 59, 14, 13, ">", mouseX, mouseY, false, 0xFF122334, 0xFF38BDF8);

        // Row B: 5 Quick Time Presets (10s, 30s, 1m, 5m, 10m) + 4 Steppers (-10, -1, +1, +10)
        int activeDelaySec = this.activeDisplayDelaySeconds();
        for (int i = 0; i < PRESET_SECONDS.length; i++) {
            boolean selected = mode.isTimed() && activeDelaySec == PRESET_SECONDS[i];
            this.drawAerospaceBtn(
                    graphics,
                    x + PRESET_X[i], y + 75, PRESET_W[i], 12,
                    PRESET_LABELS[i],
                    mouseX, mouseY,
                    selected,
                    selected ? 0xFF155E75 : 0xFF112130,
                    selected ? 0xFF38BDF8 : 0xFF29435C
            );
        }
        this.drawAerospaceBtn(graphics, x + 147, y + 75, 18, 12, "-10", mouseX, mouseY, false, 0xFF1D2432, 0xFF60A5FA);
        this.drawAerospaceBtn(graphics, x + 167, y + 75, 13, 12, "-", mouseX, mouseY, false, 0xFF1D2432, 0xFF60A5FA);
        this.drawAerospaceBtn(graphics, x + 182, y + 75, 13, 12, "+", mouseX, mouseY, false, 0xFF1D2432, 0xFF60A5FA);
        this.drawAerospaceBtn(graphics, x + 197, y + 75, 15, 12, "+10", mouseX, mouseY, false, 0xFF1D2432, 0xFF60A5FA);

        // Row C: Live Timer Progress Bar (x+35..212, y+90..100)
        int barX = x + 35;
        int barY = y + 90;
        int barW = 177;
        int barH = 10;
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF060C14);
        graphics.renderOutline(barX, barY, barW, barH, 0xFF21374D);

        String timerSummary;
        int timerTextCol;
        if (mode.isTimed() && this.menu.effectiveDelayTicks > 0) {
            float progress = this.menu.rocketPresent
                    ? Mth.clamp((float) this.menu.dockedTicks / (float) this.menu.effectiveDelayTicks, 0.0F, 1.0F)
                    : 0.0F;
            int fillW = Math.round((barW - 2) * progress);
            if (fillW > 0) {
                int barFill = this.menu.autoLaunchEnabled ? 0xFF10B981 : 0xFF0284C7;
                graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, barFill);
            }
            int elapsedSec = Math.min(this.menu.dockedTicks / 20, this.menu.effectiveDelayTicks / 20);
            int totalSec = this.menu.effectiveDelayTicks / 20;
            timerSummary = this.menu.rocketPresent
                    ? "T: " + formatDuration(elapsedSec) + " / " + formatDuration(totalSec)
                    : "TIMER: " + formatDuration(totalSec);
            timerTextCol = 0xFFEAF6FF;
        } else {
            timerSummary = "TIMER: " + formatDuration(this.menu.customDelaySeconds) + " (CLICK PRESET/+/-)";
            timerTextCol = 0xFF64748B;
        }
        graphics.drawString(this.font, timerSummary, barX + (barW - this.font.width(timerSummary)) / 2, barY + 1, timerTextCol, false);

        // =====================================================================
        // CARD 3: SYSTEM TOGGLES & MANUAL LAUNCH COMMAND (y+106..123)
        // =====================================================================
        graphics.fill(x + 31, y + 106, x + 216, y + 123, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + 106, 185, 17, 0xFF28435C);

        String autoLbl = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_AUTO_LAUNCH, this.menu.autoLaunchEnabled ? "ON" : "OFF").getString();
        this.drawAerospaceBtn(
                graphics, x + 35, y + 108, 58, 13, autoLbl, mouseX, mouseY,
                this.menu.autoLaunchEnabled,
                this.menu.autoLaunchEnabled ? 0xFF14532D : 0xFF182230,
                this.menu.autoLaunchEnabled ? 0xFF34D399 : 0xFF475569
        );

        String chunkLbl = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_CHUNK_LOAD, this.menu.chunkLoadEnabled ? "ON" : "OFF").getString();
        this.drawAerospaceBtn(
                graphics, x + 96, y + 108, 62, 13, chunkLbl, mouseX, mouseY,
                this.menu.chunkLoadEnabled,
                this.menu.chunkTicketActive ? 0xFF0F4C5C : 0xFF182230,
                this.menu.chunkTicketActive ? 0xFF38BDF8 : 0xFF475569
        );
        if (this.menu.chunkTicketActive) {
            graphics.fill(x + 152, y + 111, x + 155, y + 118, 0xFF34D399);
        }

        boolean canLaunch = this.canManualLaunch();
        String launchLbl = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LAUNCH_NOW).getString();
        this.drawAerospaceBtn(
                graphics, x + 161, y + 108, 51, 13, launchLbl, mouseX, mouseY,
                canLaunch,
                canLaunch ? 0xFF9A3412 : 0xFF171E29,
                canLaunch ? 0xFFF97316 : 0xFF334155
        );

        // Helpful contextual hover tooltips
        this.renderControlTooltips(mouseX, mouseY);
    }

    private void drawHeaderStatusBadge(GuiGraphics graphics, int x, int y) {
        String badge;
        int bg;
        int fg;
        if (this.menu.frequencyConflict) {
            badge = "CONFLICT";
            bg = 0xFF4C1414;
            fg = 0xFFFF6B6B;
        } else if (this.menu.rocketLaunching) {
            badge = "LAUNCHING";
            bg = 0xFF0C3B5E;
            fg = 0xFF38BDF8;
        } else if (this.menu.rocketPresent) {
            badge = "ARMED";
            bg = 0xFF123F2E;
            fg = 0xFF34D399;
        } else if (this.menu.padLinked) {
            badge = "STANDBY";
            bg = 0xFF3B2E12;
            fg = 0xFFFBBF24;
        } else {
            badge = "NO PAD";
            bg = 0xFF3B1A1A;
            fg = 0xFFF87171;
        }
        int bw = this.font.width(badge) + 8;
        int bx = x + SCREEN_W - bw - 6;
        graphics.fill(bx, y + 4, bx + bw, y + 15, bg);
        graphics.renderOutline(bx, y + 4, bw, 11, fg);
        graphics.drawString(this.font, badge, bx + 4, y + 6, fg, false);
    }

    private void drawAerospaceBtn(
            GuiGraphics g,
            int x,
            int y,
            int w,
            int h,
            String label,
            int mx,
            int my,
            boolean highlighted,
            int fillColor,
            int borderColor
    ) {
        boolean hov = mouseIn(mx, my, x, y, w, h);
        int bg = hov ? brighten(fillColor) : fillColor;
        int border = hov ? 0xFF7BE8FF : borderColor;
        g.fill(x, y, x + w, y + h, bg);
        g.renderOutline(x, y, w, h, border);
        int textCol = highlighted || hov ? 0xFFFFFFFF : 0xFFCBD5E1;
        String clipped = this.font.plainSubstrByWidth(label, w - 4);
        g.drawString(this.font, clipped, x + (w - this.font.width(clipped)) / 2, y + (h - 7) / 2, textCol, false);
    }

    private static int brighten(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + 22);
        int g = Math.min(255, ((argb >>> 8) & 0xFF) + 22);
        int b = Math.min(255, (argb & 0xFF) + 22);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void renderControlTooltips(int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        if (mouseIn(mouseX, mouseY, x + 147, y + 75, 18, 12) || mouseIn(mouseX, mouseY, x + 197, y + 75, 15, 12)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Ajuste de Tempo / Timer Step").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Clique: +/-10s | Shift+Clique: +/-60s (1s..3600s)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 96, y + 108, 62, 13)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Chunkloader (TicketType 3x3)").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Mantém o pad e foguetes ativos (+40 gJ/t)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }
}
