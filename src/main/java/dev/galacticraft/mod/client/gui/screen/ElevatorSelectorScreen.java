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

import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.network.c2s.SelectElevatorFloorPayload;
import dev.galacticraft.mod.network.s2c.OpenElevatorSelectorPayload;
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

import java.util.List;

/**
 * Compact dark-aerospace interactive floor selector UI for modular launch tower elevators
 * ({@code V5x5}, {@code V7x7}, {@code V9x9}, {@code V11x11}).
 *
 * <p>Ordered top-to-bottom (highest tower deck at top, Ground at bottom), with live transit
 * status, player-floor indicator, click selection, and {@code 1-6} keyboard shortcuts.
 */
@Environment(EnvType.CLIENT)
public class ElevatorSelectorScreen extends Screen {
    private static final int PANEL_WIDTH = 248;
    private static final int ROW_HEIGHT = 20;
    private static final int ROW_GAP = 2;
    private static final int LIST_TOP_OFFSET = 46;
    private static final int FOOTER_HEIGHT = 18;

    private static final int COL_BG = 0xF00D1118;
    private static final int COL_PANEL = 0xFF141B26;
    private static final int COL_BORDER = 0xFF2B3A4E;
    private static final int COL_CYAN = 0xFF38D9F5;
    private static final int COL_GREEN = 0xFF3AD984;
    private static final int COL_AMBER = 0xFFF5A623;
    private static final int COL_ROW_IDLE = 0xFF1A2332;
    private static final int COL_ROW_HOVER = 0xFF243348;
    private static final int COL_ROW_ACTIVE = 0xFF163242;
    private static final int COL_TEXT_PRIMARY = 0xFFEBF2FA;
    private static final int COL_TEXT_MUTED = 0xFF8EA4BC;

    private record FloorRow(int stopIndex, String id, double floorTopLocalY, boolean capsuleBadge) {
    }

    private final BlockPos terminalPos;
    private final String platformModelKey;
    private List<FloorRow> rows;
    private final int playerStopIndex;
    private int currentStopIndex;
    private int targetStopIndex;
    private boolean hasCapsuleStop;
    private double capsuleFloorLocalY;

    private int panelLeft;
    private int panelTop;
    private int panelHeight;

    public ElevatorSelectorScreen(OpenElevatorSelectorPayload payload) {
        super(Component.translatable("ui.galacticraft.elevator.title"));
        this.terminalPos = payload.terminalPos();
        this.platformModelKey = payload.platformModelKey();
        this.currentStopIndex = payload.currentStopIndex();
        this.targetStopIndex = payload.targetStopIndex();
        this.playerStopIndex = payload.playerStopIndex();
        this.hasCapsuleStop = payload.hasCapsuleStop();
        this.capsuleFloorLocalY = payload.capsuleFloorLocalY();
        this.rows = buildRows(this.platformModelKey, this.hasCapsuleStop, this.capsuleFloorLocalY);
    }

    private static List<FloorRow> buildRows(String modelKey, boolean hasCapsule, double capsuleY) {
        List<PlatformCollisionRegistry.ElevatorStop> staticStops = List.of(new PlatformCollisionRegistry.ElevatorStop("ground", 1.0D));
        for (PlatformSize size : PlatformSize.values()) {
            if (size.modelKey(PlatformType.VERTICAL).equals(modelKey)) {
                PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(PlatformType.VERTICAL, size);
                if (track != null && !track.stops().isEmpty()) {
                    staticStops = track.stops();
                    break;
                }
            }
        }
        java.util.ArrayList<FloorRow> out = new java.util.ArrayList<>(staticStops.size() + 1);
        boolean matchedStatic = false;
        for (int i = 0; i < staticStops.size(); i++) {
            PlatformCollisionRegistry.ElevatorStop s = staticStops.get(i);
            boolean isFlushCapsule = hasCapsule && Math.abs(s.floorTopLocalY() - capsuleY) <= 0.15D;
            if (isFlushCapsule) {
                matchedStatic = true;
            }
            out.add(new FloorRow(i, s.id(), s.floorTopLocalY(), isFlushCapsule));
        }
        if (hasCapsule && !matchedStatic) {
            out.add(new FloorRow(
                    PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX,
                    "capsule_access",
                    capsuleY,
                    true
            ));
        }
        out.sort(java.util.Comparator.comparingDouble(FloorRow::floorTopLocalY));
        return List.copyOf(out);
    }

    @Override
    protected void init() {
        int rowCount = Math.max(1, this.rows.size());
        this.panelHeight = LIST_TOP_OFFSET + rowCount * ROW_HEIGHT + Math.max(0, rowCount - 1) * ROW_GAP + FOOTER_HEIGHT;
        this.panelLeft = (this.width - PANEL_WIDTH) / 2;
        this.panelTop = (this.height - this.panelHeight) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        HangarTerminalBlockEntity live = this.getLiveTerminal();
        if (live != null) {
            if (!live.isFormed()) {
                this.onClose();
                return;
            }
            this.currentStopIndex = live.getElevatorCurrentStopIndex();
            this.targetStopIndex = live.getElevatorTargetStopIndex();
            boolean liveCap = live.hasActiveCrewBridgeTarget();
            double liveCapY = live.getCrewBridgeTargetLocalY();
            if (liveCap != this.hasCapsuleStop || Math.abs(liveCapY - this.capsuleFloorLocalY) > 0.05D) {
                this.hasCapsuleStop = liveCap;
                this.capsuleFloorLocalY = liveCapY;
                this.rows = buildRows(this.platformModelKey, this.hasCapsuleStop, this.capsuleFloorLocalY);
                this.init();
            }
        }
    }

    private @Nullable HangarTerminalBlockEntity getLiveTerminal() {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.level == null) {
            return null;
        }
        return mc.level.getBlockEntity(this.terminalPos) instanceof HangarTerminalBlockEntity be ? be : null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int x0 = this.panelLeft;
        int y0 = this.panelTop;
        int x1 = x0 + PANEL_WIDTH;
        int y1 = y0 + this.panelHeight;

        // Outer aerospace bezel
        graphics.fill(x0 - 2, y0 - 2, x1 + 2, y1 + 2, COL_BORDER);
        graphics.fill(x0, y0, x1, y1, COL_BG);
        graphics.fill(x0, y0, x1, y0 + 2, COL_CYAN);

        // Header bar
        graphics.fill(x0 + 6, y0 + 6, x1 - 6, y0 + 26, COL_PANEL);
        graphics.drawString(this.font, this.title, x0 + 12, y0 + 12, COL_TEXT_PRIMARY, false);

        // Live transit status badge
        HangarTerminalBlockEntity live = this.getLiveTerminal();
        boolean moving = live != null ? live.isElevatorMoving() : (this.currentStopIndex != this.targetStopIndex);
        int statusCol = moving ? COL_AMBER : COL_GREEN;
        Component statusBadge = Component.translatable(moving ? "ui.galacticraft.elevator.status.moving" : "ui.galacticraft.elevator.status.ready");
        int badgeW = this.font.width(statusBadge);
        graphics.drawString(this.font, statusBadge, x1 - 12 - badgeW, y0 + 12, statusCol, false);

        // Current / Target floor summary line
        int shownStopIdx = moving ? this.targetStopIndex : this.currentStopIndex;
        FloorRow shownRow = this.findRowByStopIndex(shownStopIdx);
        Component floorLabel = Component.translatable("ui.galacticraft.elevator.floor." + shownRow.id());
        Component subLine = moving
                ? Component.translatable("ui.galacticraft.elevator.heading_to", floorLabel)
                : Component.translatable("ui.galacticraft.elevator.at_floor", floorLabel);
        graphics.drawString(this.font, subLine, x0 + 10, y0 + 31, moving ? COL_AMBER : COL_CYAN, false);

        // Floor rows ordered top-to-bottom (highest floor at top, Ground at bottom)
        int count = this.rows.size();
        for (int row = 0; row < count; row++) {
            int sortedIdx = count - 1 - row;
            FloorRow entry = this.rows.get(sortedIdx);
            int rx0 = x0 + 10;
            int ry0 = y0 + LIST_TOP_OFFSET + row * (ROW_HEIGHT + ROW_GAP);
            int rx1 = x1 - 10;
            int ry1 = ry0 + ROW_HEIGHT;

            boolean hovered = mouseX >= rx0 && mouseX < rx1 && mouseY >= ry0 && mouseY < ry1;
            boolean isTarget = entry.stopIndex() == this.targetStopIndex;
            boolean isCurrent = entry.stopIndex() == this.currentStopIndex && !moving;
            boolean isPlayerHere = entry.stopIndex() == this.playerStopIndex;

            int rowBg = isTarget ? COL_ROW_ACTIVE : (hovered ? COL_ROW_HOVER : COL_ROW_IDLE);
            int rowBorder = isCurrent ? COL_GREEN
                    : (entry.capsuleBadge() ? COL_CYAN
                    : (isTarget ? COL_CYAN : (hovered ? COL_CYAN : COL_BORDER)));

            graphics.fill(rx0, ry0, rx1, ry1, rowBorder);
            graphics.fill(rx0 + 1, ry0 + 1, rx1 - 1, ry1 - 1, rowBg);

            // Left accent pip
            if (isCurrent || isTarget || entry.capsuleBadge()) {
                int pipCol = isCurrent ? COL_GREEN : (isTarget ? COL_AMBER : COL_CYAN);
                graphics.fill(rx0 + 1, ry0 + 1, rx0 + 4, ry1 - 1, pipCol);
            }

            // Floor hotkey tag + localized name
            String keyNum = "[" + (sortedIdx + 1) + "] ";
            Component nameComp = Component.literal(keyNum).append(Component.translatable("ui.galacticraft.elevator.floor." + entry.id()));
            graphics.drawString(this.font, nameComp, rx0 + 8, ry0 + 6, (isTarget || entry.capsuleBadge()) ? COL_TEXT_PRIMARY : 0xFFD0DCE8, false);

            // Right-side altitude (+Xm) + [CAPSULE] / [YOU] badges
            int altMeters = Math.max(0, (int) Math.round(entry.floorTopLocalY() - 1.0D));
            String rightTag = "+" + altMeters + "m";
            int rightCursor = rx1 - 8;
            int altW = this.font.width(rightTag);
            rightCursor -= altW;
            graphics.drawString(this.font, rightTag, rightCursor, ry0 + 6, COL_TEXT_MUTED, false);

            if (isPlayerHere) {
                Component here = Component.translatable("ui.galacticraft.elevator.here");
                int hereW = this.font.width(here);
                rightCursor -= (hereW + 4);
                graphics.drawString(this.font, here, rightCursor, ry0 + 6, COL_GREEN, false);
            }
            if (entry.capsuleBadge() && !"capsule_access".equals(entry.id())) {
                Component capTag = Component.translatable("ui.galacticraft.elevator.capsule_tag");
                int capW = this.font.width(capTag);
                rightCursor -= (capW + 4);
                graphics.drawString(this.font, capTag, rightCursor, ry0 + 6, COL_CYAN, false);
            }
        }

        // Footer quick-call hint
        Component hint = Component.translatable("ui.galacticraft.elevator.hint");
        int hintW = this.font.width(hint);
        graphics.drawString(this.font, hint, x0 + (PANEL_WIDTH - hintW) / 2, y1 - 12, COL_TEXT_MUTED, false);
    }

    private FloorRow findRowByStopIndex(int stopIndex) {
        for (FloorRow row : this.rows) {
            if (row.stopIndex() == stopIndex) {
                return row;
            }
        }
        return this.rows.isEmpty() ? new FloorRow(0, "ground", 1.0D, false) : this.rows.get(0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int count = this.rows.size();
            int rx0 = this.panelLeft + 10;
            int rx1 = this.panelLeft + PANEL_WIDTH - 10;
            for (int row = 0; row < count; row++) {
                int ry0 = this.panelTop + LIST_TOP_OFFSET + row * (ROW_HEIGHT + ROW_GAP);
                int ry1 = ry0 + ROW_HEIGHT;
                if (mouseX >= rx0 && mouseX < rx1 && mouseY >= ry0 && mouseY < ry1) {
                    int sortedIdx = count - 1 - row;
                    this.selectRow(sortedIdx);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            int idx = keyCode - GLFW.GLFW_KEY_1;
            if (idx >= 0 && idx < this.rows.size()) {
                this.selectRow(idx);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void selectRow(int sortedIdx) {
        if (sortedIdx < 0 || sortedIdx >= this.rows.size()) {
            return;
        }
        int targetIdx = this.rows.get(sortedIdx).stopIndex();
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.1F));
        }
        ClientPlayNetworking.send(new SelectElevatorFloorPayload(this.terminalPos, targetIdx));
        this.targetStopIndex = targetIdx;
        this.onClose();
    }
}
