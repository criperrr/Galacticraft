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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.network.c2s.SelectDifficultyPayload;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

/**
 * Aerospace HUD v4 world difficulty selection screen shown automatically on first join
 * into a new world (pausing Singleplayer and restricted to OP level 2 on multiplayer servers).
 * <p>
 * Layout coordinates ({@code 404x224}) are verified externally via {@code verify_gui_layout.py}
 * across {@code 854x480@2x}, {@code 1280x720@3x}, and {@code 1920x1080@4x} for both
 * {@code en_us} and {@code pt_br}.
 */
@Environment(EnvType.CLIENT)
public class DifficultySelectionScreen extends Screen {
    private static final int PANEL_W = 404;
    private static final int PANEL_H = 224;

    private static final int CARD_Y = 35;
    private static final int CARD_W = 122;
    private static final int CARD_H = 152;
    private static final int[] CARD_X = {10, 141, 272};

    private static final int CONFIRM_X = 246;
    private static final int CONFIRM_Y = 194;
    private static final int CONFIRM_W = 148;
    private static final int CONFIRM_H = 20;

    private static final GCModDifficulty[] PROFILES = {
            GCModDifficulty.EASY,
            GCModDifficulty.NORMAL,
            GCModDifficulty.HARDCORE
    };

    private static final Component TITLE_TEXT = Component.translatable(Translations.Difficulty.SCREEN_TITLE);
    private static final Component SUBTITLE_TEXT = Component.translatable(Translations.Difficulty.SCREEN_SUBTITLE);
    private static final Component FOOTER_HINT_TEXT = Component.translatable(Translations.Difficulty.SCREEN_FOOTER_HINT);
    private static final Component CONFIRM_TEXT = Component.translatable(Translations.Difficulty.SCREEN_CONFIRM);
    private static final Component SELECT_TEXT = Component.translatable(Translations.Difficulty.SCREEN_SELECT);
    private static final Component SELECTED_TEXT = Component.translatable(Translations.Difficulty.SCREEN_SELECTED);

    private static final Component METRIC_TEMP = Component.translatable(Translations.Difficulty.METRIC_TEMPERATURE);
    private static final Component METRIC_PRES = Component.translatable(Translations.Difficulty.METRIC_PRESSURE);
    private static final Component METRIC_RAD = Component.translatable(Translations.Difficulty.METRIC_RADIATION);
    private static final Component METRIC_WEAR = Component.translatable(Translations.Difficulty.METRIC_WEAR);

    private GCModDifficulty selected;
    private final boolean allowCancel;
    private int animTicks = 0;

    public DifficultySelectionScreen(@NotNull GCModDifficulty initialSelection, boolean allowCancel) {
        super(TITLE_TEXT);
        this.selected = initialSelection;
        this.allowCancel = allowCancel;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return this.allowCancel;
    }

    @Override
    public void tick() {
        super.tick();
        this.animTicks++;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = (this.height - PANEL_H) / 2;
        float animSeconds = (this.animTicks + partialTick) * 0.05F * 0.45F;

        int activeAccent = accentFor(this.selected);
        GCGuiTheme.drawChassis(graphics, panelX, panelY, PANEL_W, PANEL_H);
        GCGuiTheme.drawStatusLed(graphics, panelX + 8, panelY + 6, activeAccent, animSeconds);

        // Header title + subtitle
        GCGuiTheme.drawScaledText(graphics, this.font, TITLE_TEXT, panelX + PANEL_W / 2, panelY + 5, GCGuiTheme.TEXT_PRIMARY, 1.0F, 1, 360);
        GCGuiTheme.drawScaledText(graphics, this.font, SUBTITLE_TEXT, panelX + PANEL_W / 2, panelY + 21, GCGuiTheme.TEXT_MUTED, 1.0F, 1, 384);

        // 3 Difficulty Cards
        for (int i = 0; i < PROFILES.length; i++) {
            GCModDifficulty profile = PROFILES[i];
            int cx = panelX + CARD_X[i];
            int cy = panelY + CARD_Y;
            boolean isSelected = (profile == this.selected);
            boolean isHovered = isInside(mouseX, mouseY, cx, cy, CARD_W, CARD_H);
            renderCard(graphics, profile, cx, cy, isSelected, isHovered);
        }

        // Footer hint + Confirm button
        GCGuiTheme.drawScaledText(graphics, this.font, FOOTER_HINT_TEXT, panelX + 12, panelY + 200, GCGuiTheme.TEXT_MUTED, 1.0F, 0, 226);

        int bx = panelX + CONFIRM_X;
        int by = panelY + CONFIRM_Y;
        boolean confirmHovered = isInside(mouseX, mouseY, bx, by, CONFIRM_W, CONFIRM_H);
        GCGuiTheme.drawAerospaceButton(graphics, bx, by, CONFIRM_W, CONFIRM_H, confirmHovered, true, activeAccent);
        GCGuiTheme.drawScaledText(
                graphics, this.font, CONFIRM_TEXT,
                bx + CONFIRM_W / 2, by + 6,
                confirmHovered ? 0xFFFFFFFF : GCGuiTheme.TEXT_PRIMARY,
                1.0F, 1, 140
        );
    }

    private void renderCard(
            GuiGraphics graphics,
            GCModDifficulty profile,
            int x,
            int y,
            boolean isSelected,
            boolean isHovered
    ) {
        int accent = accentFor(profile);
        int border = isSelected ? accent : (isHovered ? 0xFF6B7F9E : GCGuiTheme.OLED_BORDER);

        // Subtle outer highlight when selected
        if (isSelected) {
            int halo = (0x38 << 24) | (accent & 0x00FFFFFF);
            graphics.fill(x - 1, y - 1, x + CARD_W + 1, y + CARD_H + 1, halo);
        }

        GCGuiTheme.drawOledPanel(graphics, x, y, CARD_W, CARD_H, border, true);

        // Top semantic accent bar
        int barAlpha = isSelected ? 0xFF : (isHovered ? 0xBB : 0x66);
        graphics.fill(x + 1, y + 1, x + CARD_W - 1, y + 3, (barAlpha << 24) | (accent & 0x00FFFFFF));

        int centerX = x + CARD_W / 2;
        Component name = Component.translatable(profile.translationKey());
        Component role = roleComponent(profile);
        GCGuiTheme.drawScaledText(graphics, this.font, name, centerX, y + 6, accent, 1.0F, 1, 112);
        GCGuiTheme.drawScaledText(graphics, this.font, role, centerX, y + 17, GCGuiTheme.TEXT_MUTED, 1.0F, 1, 112);

        // Divider below header
        graphics.fill(x + 6, y + 28, x + CARD_W - 6, y + 29, 0xFF1F2B3A);

        int textX = x + 6;
        drawMetricRow(graphics, textX, y + 32, METRIC_TEMP, tempComponent(profile), accent);
        drawMetricRow(graphics, textX, y + 57, METRIC_PRES, pressureComponent(profile), accent);
        drawMetricRow(graphics, textX, y + 82, METRIC_RAD, radComponent(profile), accent);
        drawMetricRow(graphics, textX, y + 107, METRIC_WEAR, wearComponent(profile), accent);

        // Bottom selection indicator strip
        int pillX = x + 6;
        int pillY = y + 134;
        int pillW = CARD_W - 12;
        int pillH = 13;
        int pillFill = isSelected ? ((0x3A << 24) | (accent & 0x00FFFFFF)) : 0xFF121923;
        graphics.fill(pillX, pillY, pillX + pillW, pillY + pillH, pillFill);
        GCGuiTheme.drawOutline(graphics, pillX, pillY, pillW, pillH, isSelected ? accent : 0xFF283447);
        GCGuiTheme.drawScaledText(
                graphics,
                this.font,
                isSelected ? SELECTED_TEXT : SELECT_TEXT,
                centerX,
                pillY + 3,
                isSelected ? accent : GCGuiTheme.TEXT_MUTED,
                1.0F,
                1,
                104
        );
    }

    private void drawMetricRow(GuiGraphics graphics, int x, int y, Component key, Component value, int accent) {
        graphics.fill(x, y + 1, x + 2, y + 8, (0xAA << 24) | (accent & 0x00FFFFFF));
        GCGuiTheme.drawScaledText(graphics, this.font, key, x + 5, y, GCGuiTheme.TEXT_MUTED, 0.85F, 0, 104);
        GCGuiTheme.drawScaledText(graphics, this.font, value, x, y + 10, GCGuiTheme.TEXT_PRIMARY, 1.0F, 0, 110);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int panelX = (this.width - PANEL_W) / 2;
        int panelY = (this.height - PANEL_H) / 2;

        for (int i = 0; i < PROFILES.length; i++) {
            int cx = panelX + CARD_X[i];
            int cy = panelY + CARD_Y;
            if (isInside(mouseX, mouseY, cx, cy, CARD_W, CARD_H)) {
                if (this.selected != PROFILES[i]) {
                    this.selected = PROFILES[i];
                    playClickSound();
                }
                return true;
            }
        }

        if (isInside(mouseX, mouseY, panelX + CONFIRM_X, panelY + CONFIRM_Y, CONFIRM_W, CONFIRM_H)) {
            confirmSelection();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT) {
            int idx = Math.max(0, this.selected.id() - 1);
            if (PROFILES[idx] != this.selected) {
                this.selected = PROFILES[idx];
                playClickSound();
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            int idx = Math.min(PROFILES.length - 1, this.selected.id() + 1);
            if (PROFILES[idx] != this.selected) {
                this.selected = PROFILES[idx];
                playClickSound();
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            confirmSelection();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void confirmSelection() {
        playClickSound();
        ClientPlayNetworking.send(new SelectDifficultyPayload(this.selected));
        this.onClose();
    }

    private void playClickSound() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int accentFor(GCModDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> GCGuiTheme.EMERALD;
            case NORMAL -> GCGuiTheme.CYAN;
            case HARDCORE -> GCGuiTheme.CORAL;
        };
    }

    private static Component roleComponent(GCModDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Component.translatable(Translations.Difficulty.EASY_ROLE);
            case NORMAL -> Component.translatable(Translations.Difficulty.NORMAL_ROLE);
            case HARDCORE -> Component.translatable(Translations.Difficulty.HARDCORE_ROLE);
        };
    }

    private static Component tempComponent(GCModDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Component.translatable(Translations.Difficulty.EASY_TEMP);
            case NORMAL -> Component.translatable(Translations.Difficulty.NORMAL_TEMP);
            case HARDCORE -> Component.translatable(Translations.Difficulty.HARDCORE_TEMP);
        };
    }

    private static Component pressureComponent(GCModDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Component.translatable(Translations.Difficulty.EASY_PRESSURE);
            case NORMAL -> Component.translatable(Translations.Difficulty.NORMAL_PRESSURE);
            case HARDCORE -> Component.translatable(Translations.Difficulty.HARDCORE_PRESSURE);
        };
    }

    private static Component radComponent(GCModDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Component.translatable(Translations.Difficulty.EASY_RAD);
            case NORMAL -> Component.translatable(Translations.Difficulty.NORMAL_RAD);
            case HARDCORE -> Component.translatable(Translations.Difficulty.HARDCORE_RAD);
        };
    }

    private static Component wearComponent(GCModDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Component.translatable(Translations.Difficulty.EASY_WEAR);
            case NORMAL -> Component.translatable(Translations.Difficulty.NORMAL_WEAR);
            case HARDCORE -> Component.translatable(Translations.Difficulty.HARDCORE_WEAR);
        };
    }
}
