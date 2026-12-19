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

package dev.galacticraft.api.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Client-only public facade over Galacticraft's HUD v4 Aerospace UI theme ({@code GCGuiTheme} /
 * {@code ManualTabletTheme}), allowing external client screens to match native styling without
 * importing internal {@code dev.galacticraft.mod} classes.
 */
@Environment(EnvType.CLIENT)
@ApiStatus.Experimental
public interface GCThemeAccess {
    int COLOR_CYAN = 0xFF38BDF8;
    int COLOR_EMERALD = 0xFF34D399;
    int COLOR_AMBER = 0xFFF59E0B;
    int COLOR_CORAL = 0xFFF25C5C;
    int COLOR_TEXT_PRIMARY = 0xFFE6F0FA;
    int COLOR_TEXT_MUTED = 0xFF8EA4BE;

    void drawOledPanel(@NotNull GuiGraphics graphics, int x, int y, int width, int height, int borderColor, boolean scanlines);

    void drawStatusLed(@NotNull GuiGraphics graphics, int x, int y, int color, boolean active);

    void drawScaledText(@NotNull GuiGraphics graphics, @NotNull Font font, @NotNull Component text, int x, int y, int color, float scale, int align, int maxWidth);

    static @NotNull GCThemeAccess instance() {
        return Holder.delegate;
    }

    @ApiStatus.Internal
    final class Holder {
        private static volatile @NotNull GCThemeAccess delegate = new NoOp();

        private Holder() {
        }

        public static void register(@NotNull GCThemeAccess implementation) {
            delegate = implementation;
        }

        private static final class NoOp implements GCThemeAccess {
            @Override
            public void drawOledPanel(@NotNull GuiGraphics graphics, int x, int y, int width, int height, int borderColor, boolean scanlines) {
                graphics.fill(x, y, x + width, y + height, 0xCC0A111B);
                graphics.renderOutline(x, y, width, height, borderColor);
            }

            @Override
            public void drawStatusLed(@NotNull GuiGraphics graphics, int x, int y, int color, boolean active) {
                graphics.fill(x, y, x + 5, y + 5, active ? color : 0xFF334155);
            }

            @Override
            public void drawScaledText(@NotNull GuiGraphics graphics, @NotNull Font font, @NotNull Component text, int x, int y, int color, float scale, int align, int maxWidth) {
                graphics.drawString(font, text, x, y, color, false);
            }
        }
    }
}
