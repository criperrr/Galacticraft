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

package dev.galacticraft.mod.disaster;

import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

/**
 * NOAA/NASA-style planetary disaster intensity categories ({@code CAT I} through {@code CAT IV})
 * backed by a continuous per-instance {@code intensityScale} in {@code [0.55, 1.65]}.
 */
public enum DisasterIntensityCategory {
    CAT_I(1, "CAT I", "disaster.galacticraft.category.1", 0xFF8FD16A, ChatFormatting.GREEN, 0.55F, 0.75F),
    CAT_II(2, "CAT II", "disaster.galacticraft.category.2", 0xFFF2B84B, ChatFormatting.YELLOW, 0.80F, 1.05F),
    CAT_III(3, "CAT III", "disaster.galacticraft.category.3", 0xFFF26A2E, ChatFormatting.GOLD, 1.10F, 1.35F),
    CAT_IV(4, "CAT IV", "disaster.galacticraft.category.4", 0xFFE83545, ChatFormatting.RED, 1.40F, 1.65F);

    public static final float MIN_SCALE = 0.55F;
    public static final float MAX_SCALE = 1.65F;

    private final int tier;
    private final String badgeLabel;
    private final String translationKey;
    private final int argbColor;
    private final ChatFormatting chatColor;
    private final float minScale;
    private final float maxScale;

    DisasterIntensityCategory(
            int tier,
            String badgeLabel,
            String translationKey,
            int argbColor,
            ChatFormatting chatColor,
            float minScale,
            float maxScale
    ) {
        this.tier = tier;
        this.badgeLabel = badgeLabel;
        this.translationKey = translationKey;
        this.argbColor = argbColor;
        this.chatColor = chatColor;
        this.minScale = minScale;
        this.maxScale = maxScale;
    }

    public int tier() {
        return this.tier;
    }

    public @NotNull String badgeLabel() {
        return this.badgeLabel;
    }

    public @NotNull String translationKey() {
        return this.translationKey;
    }

    public int argbColor() {
        return this.argbColor;
    }

    public @NotNull ChatFormatting chatColor() {
        return this.chatColor;
    }

    public float minScale() {
        return this.minScale;
    }

    public float maxScale() {
        return this.maxScale;
    }

    public static float clampScale(float scale) {
        if (!Float.isFinite(scale)) {
            return 1.0F;
        }
        return Mth.clamp(scale, MIN_SCALE, MAX_SCALE);
    }

    public static @NotNull DisasterIntensityCategory fromScale(float intensityScale) {
        if (intensityScale >= 1.38F) {
            return CAT_IV;
        }
        if (intensityScale >= 1.08F) {
            return CAT_III;
        }
        if (intensityScale >= 0.78F) {
            return CAT_II;
        }
        return CAT_I;
    }

    /**
     * Rolls an initial {@code CAT I} onset intensity scale in {@code [0.56, 0.70]} so natural
     * planetary disasters always begin gently and escalate organically instead of spawning in CAT IV.
     */
    public static float rollInitialCatIScale(@NotNull RandomSource rng) {
        return 0.56F + rng.nextFloat() * 0.14F;
    }

    /**
     * Samples a realistic continuous intensity scale inside a specific category tier ({@code 1..4}).
     */
    public static float sampleScaleForTier(@NotNull RandomSource rng, int tier) {
        DisasterIntensityCategory cat = switch (Mth.clamp(tier, 1, 4)) {
            case 1 -> CAT_I;
            case 2 -> CAT_II;
            case 3 -> CAT_III;
            default -> CAT_IV;
        };
        return cat.minScale + rng.nextFloat() * (cat.maxScale - cat.minScale);
    }

    /**
     * Rolls a realistic weighted disaster intensity scale (20% CAT I, 45% CAT II, 25% CAT III, 10% CAT IV).
     */
    public static float rollScale(@NotNull RandomSource rng) {
        float roll = rng.nextFloat();
        DisasterIntensityCategory cat;
        if (roll < 0.20F) {
            cat = CAT_I;
        } else if (roll < 0.65F) {
            cat = CAT_II;
        } else if (roll < 0.90F) {
            cat = CAT_III;
        } else {
            cat = CAT_IV;
        }
        return cat.minScale + rng.nextFloat() * (cat.maxScale - cat.minScale);
    }
}
