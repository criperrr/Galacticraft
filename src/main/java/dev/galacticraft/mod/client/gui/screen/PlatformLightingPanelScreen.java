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

package dev.galacticraft.mod.client.gui.screen;

import dev.galacticraft.mod.content.block.platform.PlatformLightingHost;
import dev.galacticraft.mod.content.block.platform.PlatformLightingZone;
import dev.galacticraft.mod.network.c2s.UpdatePlatformLightingPayload;
import dev.galacticraft.mod.network.s2c.OpenPlatformLightingPanelPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact dark-aerospace central lighting breaker cabinet UI for any formed platform
 * ({@code V1x1..V11x11}, {@code H1x1..H3x3}, {@code LandingPad}, {@code VehiclePad}).
 *
 * <p>Provides master ON/OFF breakers, photocell Auto Day/Night mode for exterior floodlights,
 * and individual zone switches (Deck, Tower/Gantry, and installed Campus Labs NE/NW/SE/SW)
 * with {@code 1-6} and {@code A} keyboard shortcuts.
 */
@Environment(EnvType.CLIENT)
public class PlatformLightingPanelScreen extends Screen {
    private static final int PANEL_WIDTH = 260;
    private static final int CTRL_TOP = 30;
    private static final int CTRL_HEIGHT = 18;
    private static final int LIST_TOP = 54;
    private static final int ROW_HEIGHT = 20;
    private static final int ROW_GAP = 2;
    private static final int FOOTER_HEIGHT = 24;

    private static final int COL_BG = 0xF00D1118;
    private static final int COL_PANEL = 0xFF141B26;
    private static final int COL_BORDER = 0xFF2B3A4E;
    private static final int COL_CYAN = 0xFF38D9F5;
    private static final int COL_GREEN = 0xFF3AD984;
    private static final int COL_AMBER = 0xFFF5A623;
    private static final int COL_RED = 0xFFE05A5A;
    private static final int COL_ROW_IDLE = 0xFF1A2332;
    private static final int COL_ROW_HOVER = 0xFF243348;
    private static final int COL_ROW_ON = 0xFF142E28;
    private static final int COL_ROW_AUTO_DAY = 0xFF2A2616;
    private static final int COL_TEXT_PRIMARY = 0xFFEBF2FA;
    private static final int COL_TEXT_MUTED = 0xFF8EA4BC;

    private final BlockPos terminalPos;
    private int availableZoneMask;
    private int zoneMask;
    private boolean autoNight;
    private boolean autoNightDark;
    private List<PlatformLightingZone> zones;

    private int panelLeft;
    private int panelTop;
    private int panelHeight;

    public PlatformLightingPanelScreen(OpenPlatformLightingPanelPayload payload) {
        super(Component.translatable("ui.galacticraft.lighting.title"));
        this.terminalPos = payload.terminalPos();
        this.availableZoneMask = payload.availableZoneMask();
        this.zoneMask = payload.zoneMask();
        this.autoNight = payload.autoNight();
        this.autoNightDark = payload.autoNightDark();
        this.zones = buildZoneList(this.availableZoneMask);
    }

    private static List<PlatformLightingZone> buildZoneList(int availableMask) {
        List<PlatformLightingZone> list = new ArrayList<>(6);
        for (PlatformLightingZone z : PlatformLightingZone.values()) {
            if (z.isEnabledIn(availableMask)) {
                list.add(z);
            }
        }
        if (list.isEmpty()) {
            list.add(PlatformLightingZone.DECK);
        }
        return List.copyOf(list);
    }

    @Override
    protected void init() {
        int rowCount = Math.max(1, this.zones.size());
        this.panelHeight = LIST_TOP + rowCount * ROW_HEIGHT + Math.max(0, rowCount - 1) * ROW_GAP + FOOTER_HEIGHT;
        this.panelLeft = (this.width - PANEL_WIDTH) / 2;
        this.panelTop = (this.height - this.panelHeight) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        PlatformLightingHost live = this.getLiveHost();
        if (live != null) {
            if (!live.isPlatformFormed()) {
                this.onClose();
                return;
            }
            int liveAvail = live.getAvailableLightingZoneMask();
            this.zoneMask = live.getLightingZoneMask();
            this.autoNight = live.isLightingAutoNight();
            this.autoNightDark = live.isLightingAutoNightDark();
            if (liveAvail != this.availableZoneMask) {
                this.availableZoneMask = liveAvail;
                this.zones = buildZoneList(liveAvail);
                this.init();
            }
        }
    }

    private @Nullable PlatformLightingHost getLiveHost() {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.level == null) {
            return null;
        }
        return mc.level.getBlockEntity(this.terminalPos) instanceof PlatformLightingHost host ? host : null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int x0 = this.panelLeft;
        int y0 = this.panelTop;
        int x1 = x0 + PANEL_WIDTH;
        int y1 = y0 + this.panelHeight;
        int effectiveMask = PlatformLightingZone.computeEffectiveMask(this.zoneMask, this.autoNight, this.autoNightDark);

        // Outer aerospace cabinet bezel
        graphics.fill(x0 - 2, y0 - 2, x1 + 2, y1 + 2, COL_BORDER);
        graphics.fill(x0, y0, x1, y1, COL_BG);
        graphics.fill(x0, y0, x1, y0 + 2, COL_CYAN);

        // Header bar
        graphics.fill(x0 + 6, y0 + 6, x1 - 6, y0 + 26, COL_PANEL);
        graphics.drawString(this.font, this.title, x0 + 12, y0 + 12, COL_TEXT_PRIMARY, false);

        // Header status badge (active count or AUTO NIGHT/DAY)
        int activeCount = 0;
        for (PlatformLightingZone z : this.zones) {
            if (z.isEnabledIn(effectiveMask)) {
                activeCount++;
            }
        }
        Component badge;
        int badgeColor;
        if (this.autoNight) {
            badge = Component.translatable(this.autoNightDark
                    ? "ui.galacticraft.lighting.badge.auto_night"
                    : "ui.galacticraft.lighting.badge.auto_day");
            badgeColor = this.autoNightDark ? COL_CYAN : COL_AMBER;
        } else {
            badge = Component.literal(activeCount + "/" + this.zones.size() + " ON");
            badgeColor = activeCount > 0 ? COL_GREEN : COL_RED;
        }
        int badgeW = this.font.width(badge);
        graphics.drawString(this.font, badge, x1 - 12 - badgeW, y0 + 12, badgeColor, false);

        // Top master control bar: [All ON] [All OFF] [Auto: ON/OFF]
        int cy0 = y0 + CTRL_TOP;
        int cy1 = cy0 + CTRL_HEIGHT;
        this.renderControlButton(
                graphics, x0 + 10, cy0, x0 + 88, cy1, mouseX, mouseY,
                Component.translatable("ui.galacticraft.lighting.btn.all_on"),
                COL_GREEN, false
        );
        this.renderControlButton(
                graphics, x0 + 92, cy0, x0 + 170, cy1, mouseX, mouseY,
                Component.translatable("ui.galacticraft.lighting.btn.all_off"),
                COL_RED, false
        );
        this.renderControlButton(
                graphics, x0 + 174, cy0, x0 + 250, cy1, mouseX, mouseY,
                Component.translatable(this.autoNight
                        ? "ui.galacticraft.lighting.btn.auto_on"
                        : "ui.galacticraft.lighting.btn.auto_off"),
                this.autoNight ? COL_CYAN : COL_BORDER,
                this.autoNight
        );

        // Zone toggle rows
        for (int i = 0; i < this.zones.size(); i++) {
            PlatformLightingZone zone = this.zones.get(i);
            int rx0 = x0 + 10;
            int ry0 = y0 + LIST_TOP + i * (ROW_HEIGHT + ROW_GAP);
            int rx1 = x1 - 10;
            int ry1 = ry0 + ROW_HEIGHT;

            boolean hovered = mouseX >= rx0 && mouseX < rx1 && mouseY >= ry0 && mouseY < ry1;
            boolean switchOn = zone.isEnabledIn(this.zoneMask);
            boolean autoStandbyDay = this.autoNight && !this.autoNightDark && zone.isExterior() && switchOn;
            boolean litNow = zone.isEnabledIn(effectiveMask);

            int rowBg = hovered
                    ? COL_ROW_HOVER
                    : (autoStandbyDay ? COL_ROW_AUTO_DAY : (litNow ? COL_ROW_ON : COL_ROW_IDLE));
            int rowBorder = hovered
                    ? COL_CYAN
                    : (autoStandbyDay ? COL_AMBER : (litNow ? COL_GREEN : COL_BORDER));
            int pipColor = autoStandbyDay ? COL_AMBER : (litNow ? COL_GREEN : COL_RED);

            graphics.fill(rx0, ry0, rx1, ry1, rowBorder);
            graphics.fill(rx0 + 1, ry0 + 1, rx1 - 1, ry1 - 1, rowBg);
            graphics.fill(rx0 + 1, ry0 + 1, rx0 + 4, ry1 - 1, pipColor);

            Component label = Component.literal("[" + (i + 1) + "] ")
                    .append(Component.translatable(zone.translationKey()));
            graphics.drawString(this.font, label, rx0 + 8, ry0 + 6, litNow ? COL_TEXT_PRIMARY : 0xFFB8C7D9, false);

            Component stateTag = autoStandbyDay
                    ? Component.translatable("ui.galacticraft.lighting.state.standby_day")
                    : Component.translatable(litNow ? "ui.galacticraft.lighting.state.on" : "ui.galacticraft.lighting.state.off");
            int stateW = this.font.width(stateTag);
            graphics.drawString(this.font, stateTag, rx1 - 8 - stateW, ry0 + 6, pipColor, false);
        }

        // Footer hint
        Component hint = Component.translatable("ui.galacticraft.lighting.hint");
        int hintW = this.font.width(hint);
        graphics.drawString(this.font, hint, x0 + (PANEL_WIDTH - hintW) / 2, y1 - 14, COL_TEXT_MUTED, false);
    }

    private void renderControlButton(
            GuiGraphics graphics,
            int x0, int y0, int x1, int y1,
            int mouseX, int mouseY,
            Component label,
            int accentColor,
            boolean active
    ) {
        boolean hovered = mouseX >= x0 && mouseX < x1 && mouseY >= y0 && mouseY < y1;
        int border = hovered ? COL_CYAN : (active ? accentColor : COL_BORDER);
        int bg = hovered ? COL_ROW_HOVER : (active ? 0xFF163242 : COL_ROW_IDLE);
        graphics.fill(x0, y0, x1, y1, border);
        graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, bg);
        int textW = this.font.width(label);
        int textColor = (active || hovered) ? COL_TEXT_PRIMARY : accentColor;
        if (accentColor == COL_BORDER) {
            textColor = hovered ? COL_TEXT_PRIMARY : COL_TEXT_MUTED;
        }
        graphics.drawString(this.font, label, x0 + (x1 - x0 - textW) / 2, y0 + 5, textColor, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int x0 = this.panelLeft;
        int y0 = this.panelTop;
        int cy0 = y0 + CTRL_TOP;
        int cy1 = cy0 + CTRL_HEIGHT;
        if (mouseY >= cy0 && mouseY < cy1) {
            if (mouseX >= x0 + 10 && mouseX < x0 + 88) {
                this.sendAction(UpdatePlatformLightingPayload.ACTION_SET_ALL_ON, 0);
                return true;
            }
            if (mouseX >= x0 + 92 && mouseX < x0 + 170) {
                this.sendAction(UpdatePlatformLightingPayload.ACTION_SET_ALL_OFF, 0);
                return true;
            }
            if (mouseX >= x0 + 174 && mouseX < x0 + 250) {
                this.sendAction(UpdatePlatformLightingPayload.ACTION_TOGGLE_AUTO_NIGHT, 0);
                return true;
            }
        }
        for (int i = 0; i < this.zones.size(); i++) {
            int rx0 = x0 + 10;
            int ry0 = y0 + LIST_TOP + i * (ROW_HEIGHT + ROW_GAP);
            int rx1 = x0 + PANEL_WIDTH - 10;
            int ry1 = ry0 + ROW_HEIGHT;
            if (mouseX >= rx0 && mouseX < rx1 && mouseY >= ry0 && mouseY < ry1) {
                this.sendAction(UpdatePlatformLightingPayload.ACTION_TOGGLE_ZONE, this.zones.get(i).index());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_E) {
            this.onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_A) {
            this.sendAction(UpdatePlatformLightingPayload.ACTION_TOGGLE_AUTO_NIGHT, 0);
            return true;
        }
        int numIdx = -1;
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_6) {
            numIdx = keyCode - GLFW.GLFW_KEY_1;
        } else if (keyCode >= GLFW.GLFW_KEY_KP_1 && keyCode <= GLFW.GLFW_KEY_KP_6) {
            numIdx = keyCode - GLFW.GLFW_KEY_KP_1;
        }
        if (numIdx >= 0 && numIdx < this.zones.size()) {
            this.sendAction(UpdatePlatformLightingPayload.ACTION_TOGGLE_ZONE, this.zones.get(numIdx).index());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void sendAction(int action, int zoneIndex) {
        ClientPlayNetworking.send(new UpdatePlatformLightingPayload(this.terminalPos, action, zoneIndex));
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
        // Optimistic local preview until server BE sync arrives on the next tick
        switch (action) {
            case UpdatePlatformLightingPayload.ACTION_TOGGLE_ZONE -> {
                PlatformLightingZone z = PlatformLightingZone.byIndex(zoneIndex);
                if (z != null) {
                    this.zoneMask = z.toggleIn(this.zoneMask);
                }
            }
            case UpdatePlatformLightingPayload.ACTION_SET_ALL_ON -> {
                this.zoneMask = PlatformLightingZone.ALL_MASK;
                this.autoNight = false;
            }
            case UpdatePlatformLightingPayload.ACTION_SET_ALL_OFF -> this.zoneMask = 0;
            case UpdatePlatformLightingPayload.ACTION_TOGGLE_AUTO_NIGHT -> this.autoNight = !this.autoNight;
            default -> {
            }
        }
    }
}
