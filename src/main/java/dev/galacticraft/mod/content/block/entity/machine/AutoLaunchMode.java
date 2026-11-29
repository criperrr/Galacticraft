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

package dev.galacticraft.mod.content.block.entity.machine;

import dev.galacticraft.mod.util.Translations;
import org.jetbrains.annotations.NotNull;

/**
 * Automated launch trigger policies evaluated by {@link LaunchControllerBlockEntity}.
 */
public enum AutoLaunchMode {
    INSTANT(Translations.Ui.LAUNCH_MODE_INSTANT, 0, false),
    CARGO_IS_UNLOADED(Translations.Ui.LAUNCH_MODE_CARGO_UNLOADED, 0, false),
    CARGO_IS_FULL(Translations.Ui.LAUNCH_MODE_CARGO_FULL, 0, false),
    ROCKET_IS_FUELED(Translations.Ui.LAUNCH_MODE_ROCKET_FUELED, 0, false),
    TEN_SECOND_DELAY(Translations.Ui.LAUNCH_MODE_TEN_SECOND_DELAY, 200, true),
    THIRTY_SECOND_DELAY(Translations.Ui.LAUNCH_MODE_THIRTY_SECOND_DELAY, 600, true),
    ONE_MINUTE_DELAY(Translations.Ui.LAUNCH_MODE_ONE_MINUTE_DELAY, 1200, true),
    FIVE_MINUTE_DELAY(Translations.Ui.LAUNCH_MODE_FIVE_MINUTE_DELAY, 6000, true),
    CUSTOM_DELAY(Translations.Ui.LAUNCH_MODE_CUSTOM_DELAY, 0, true),
    REDSTONE_SIGNAL(Translations.Ui.LAUNCH_MODE_REDSTONE_SIGNAL, 0, false);

    private static final AutoLaunchMode[] VALUES = values();

    private final String translationKey;
    private final int delayTicks;
    private final boolean timed;

    AutoLaunchMode(String translationKey, int delayTicks, boolean timed) {
        this.translationKey = translationKey;
        this.delayTicks = delayTicks;
        this.timed = timed;
    }

    public @NotNull String translationKey() {
        return this.translationKey;
    }

    public int delayTicks() {
        return this.delayTicks;
    }

    public boolean isTimed() {
        return this.timed;
    }

    public @NotNull AutoLaunchMode next() {
        return VALUES[(this.ordinal() + 1) % VALUES.length];
    }

    public @NotNull AutoLaunchMode previous() {
        return VALUES[(this.ordinal() - 1 + VALUES.length) % VALUES.length];
    }

    public static @NotNull AutoLaunchMode byOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VALUES.length) {
            return INSTANT;
        }
        return VALUES[ordinal];
    }
}
