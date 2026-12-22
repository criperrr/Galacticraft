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

package dev.galacticraft.mod.client.disaster;

import dev.galacticraft.mod.disaster.GCDisasters;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * NASA/JPL-calibrated client atmospheric, optical, visual, and acoustic profiles for the
 * 6 core planetary disasters, with automatic fallback by {@code skyEffectId} for addon disasters.
 */
@Environment(EnvType.CLIENT)
public record DisasterVisualProfile(
        float fogR,
        float fogG,
        float fogB,
        float fogBlendMax,
        float fogStartFractionOutdoor,
        float fogEndFractionOutdoor,
        boolean fogEmissive,
        boolean hasStormCanopy,
        float canopyR,
        float canopyG,
        float canopyB,
        float canopyAlpha,
        boolean hasCmeAurora,
        boolean hasSkyBolides,
        boolean hasElectrostaticFlashes,
        float visorTintR,
        float visorTintG,
        float visorTintB,
        float visorAlphaMax,
        @NotNull AudioLoopKind audioKind,
        boolean audioStructuralConduction
) {
    public enum AudioLoopKind {
        NONE,
        DUST_WIND,
        CRYO_WIND,
        QUAKE_RUMBLE,
        CME_HUM,
        ACID_SIZZLE
    }

    public static final DisasterVisualProfile NONE = new DisasterVisualProfile(
            0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, false,
            false, 0.0F, 0.0F, 0.0F, 0.0F,
            false, false, false,
            0.0F, 0.0F, 0.0F, 0.0F,
            AudioLoopKind.NONE, false
    );

    // 1. Mars Electrostatic Dust Storm — thick butterscotch-terracotta storm fog tightening dramatically in CAT III-IV
    public static final DisasterVisualProfile DUST_STORM = new DisasterVisualProfile(
            0.74F, 0.41F, 0.22F, 0.94F, 0.014F, 0.36F, false,
            true, 0.66F, 0.36F, 0.19F, 0.42F,
            false, false, true,
            0.78F, 0.46F, 0.24F, 0.16F,
            AudioLoopKind.DUST_WIND, false
    );

    // 2. Meteor Shower — clear vacuum sky filled with incandescent bolide streaks
    public static final DisasterVisualProfile METEOR_SHOWER = new DisasterVisualProfile(
            0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, false,
            false, 0.0F, 0.0F, 0.0F, 0.0F,
            false, true, false,
            0.0F, 0.0F, 0.0F, 0.0F,
            AudioLoopKind.NONE, true
    );

    // 3. Solar CME Storm — preserve full render distance (no unloaded-chunk illusion), subtle horizon glow + sweeping auroras
    public static final DisasterVisualProfile SOLAR_CME = new DisasterVisualProfile(
            0.36F, 0.14F, 0.42F, 0.26F, 1.0F, 1.0F, true,
            false, 0.0F, 0.0F, 0.0F, 0.0F,
            true, false, true,
            0.68F, 0.28F, 0.86F, 0.14F,
            AudioLoopKind.CME_HUM, true
    );

    // 4. Cryogenic Cold Wave — rich glacial whiteout fog tightening dramatically in CAT III-IV + diamond-dust blizzard
    public static final DisasterVisualProfile CRYO_WAVE = new DisasterVisualProfile(
            0.64F, 0.82F, 0.96F, 0.92F, 0.018F, 0.40F, false,
            true, 0.72F, 0.86F, 0.96F, 0.36F,
            false, false, false,
            0.64F, 0.86F, 1.00F, 0.16F,
            AudioLoopKind.CRYO_WIND, false
    );

    // 5. Planetary Tectonic Quake — preserve full render distance (no fog cutoff against clear sky), subtle mineral haze
    public static final DisasterVisualProfile PLANETARY_QUAKE = new DisasterVisualProfile(
            0.42F, 0.34F, 0.28F, 0.24F, 1.0F, 1.0F, false,
            false, 0.0F, 0.0F, 0.0F, 0.0F,
            false, false, false,
            0.48F, 0.40F, 0.32F, 0.10F,
            AudioLoopKind.QUAKE_RUMBLE, true
    );

    // 6. Venus Sulfuric Acid Storm — thick chartreuse-olive corrosive fog tightening dramatically in CAT III-IV
    public static final DisasterVisualProfile ACID_STORM = new DisasterVisualProfile(
            0.44F, 0.56F, 0.16F, 0.95F, 0.014F, 0.34F, false,
            true, 0.42F, 0.52F, 0.16F, 0.48F,
            false, false, true,
            0.54F, 0.68F, 0.18F, 0.16F,
            AudioLoopKind.ACID_SIZZLE, false
    );

    private static final Map<ResourceLocation, DisasterVisualProfile> BY_DISASTER_ID = Map.of(
            GCDisasters.DUST_ELECTROSTATIC_STORM.location(), DUST_STORM,
            GCDisasters.METEOR_SHOWER.location(), METEOR_SHOWER,
            GCDisasters.SOLAR_CME_STORM.location(), SOLAR_CME,
            GCDisasters.CRYOGENIC_COLD_WAVE.location(), CRYO_WAVE,
            GCDisasters.PLANETARY_QUAKE.location(), PLANETARY_QUAKE,
            GCDisasters.ACID_RAIN_CORROSIVE_FOG.location(), ACID_STORM
    );

    private static final Map<ResourceLocation, DisasterVisualProfile> BY_SKY_EFFECT_ID = Map.of(
            GCDisasters.SKY_DUST_STORM, DUST_STORM,
            GCDisasters.SKY_METEOR_SHOWER, METEOR_SHOWER,
            GCDisasters.SKY_SOLAR_CME, SOLAR_CME,
            GCDisasters.SKY_CRYO_WAVE, CRYO_WAVE,
            GCDisasters.SKY_QUAKE, PLANETARY_QUAKE,
            GCDisasters.SKY_ACID_STORM, ACID_STORM
    );

    public static @NotNull DisasterVisualProfile resolve(@Nullable ResourceLocation disasterId, @Nullable ResourceLocation skyEffectId) {
        if (disasterId != null) {
            DisasterVisualProfile exact = BY_DISASTER_ID.get(disasterId);
            if (exact != null) {
                return exact;
            }
        }
        if (skyEffectId != null) {
            DisasterVisualProfile bySky = BY_SKY_EFFECT_ID.get(skyEffectId);
            if (bySky != null) {
                return bySky;
            }
        }
        return NONE;
    }
}
