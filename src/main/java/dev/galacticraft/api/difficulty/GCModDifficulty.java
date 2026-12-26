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

package dev.galacticraft.api.difficulty;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.IntFunction;

/**
 * World-scoped Galacticraft 5 survival difficulty profiles governing environmental hazards
 * (temperature, atmospheric pressure, radiation) and unified part wear across all dimensions.
 */
public enum GCModDifficulty implements StringRepresentable {
    EASY(0, "easy", 0.25F, 200, 0.35F, 0.35F, 15.0F, 0.0F, HudMode.FULL, false, 0.65F, 0.5F, 0.6F, 6, 0.5F),
    NORMAL(1, "normal", 1.0F, 160, 1.0F, 1.0F, 2.5F, 1.0F, HudMode.ESSENTIAL, false, 1.0F, 1.0F, 1.0F, 3, 1.0F),
    HARDCORE(2, "hardcore", 2.0F, 40, 2.0F, 1.6F, 0.0F, 1.75F, HudMode.MINIMAL_ICONS, true, 1.5F, 1.6F, 1.5F, 1, 3.0F);

    /**
     * Inverted HUD telemetry detail level: higher difficulty provides less on-screen assistance.
     */
    public enum HudMode {
        /** Full guided telemetry (ambient + body temp, pressure + type, breach timer, rad + exact mSv). */
        FULL,
        /** Clean essential readouts (ambient temp, pressure, rad rate + dose bar). */
        ESSENTIAL,
        /** Immersive zero-number mode: safe icons are invisible; only active alerts/dangers appear. */
        MINIMAL_ICONS
    }

    public static final Codec<GCModDifficulty> CODEC = StringRepresentable.fromEnum(GCModDifficulty::values);
    private static final IntFunction<GCModDifficulty> BY_ID = ByIdMap.continuous(
            GCModDifficulty::id, values(), ByIdMap.OutOfBoundsStrategy.CLAMP
    );
    public static final StreamCodec<ByteBuf, GCModDifficulty> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, GCModDifficulty::id);

    private final int id;
    private final String serializedName;
    private final float tempDamageScale;
    private final int pressureGraceTicks;
    private final float pressureDamageScale;
    private final float radiationScale;
    private final float radiationDecayPerSec;
    private final float partWearMultiplier;
    private final HudMode hudMode;
    private final boolean radiationPersistent;
    private final float leakRateScale;
    private final float disasterFrequencyScale;
    private final float disasterSeverityScale;
    private final int disasterGraceDays;
    private final float platformConstructionScale;

    GCModDifficulty(
            int id,
            String serializedName,
            float tempDamageScale,
            int pressureGraceTicks,
            float pressureDamageScale,
            float radiationScale,
            float radiationDecayPerSec,
            float partWearMultiplier,
            HudMode hudMode,
            boolean radiationPersistent,
            float leakRateScale,
            float disasterFrequencyScale,
            float disasterSeverityScale,
            int disasterGraceDays,
            float platformConstructionScale
    ) {
        this.id = id;
        this.serializedName = serializedName;
        this.tempDamageScale = tempDamageScale;
        this.pressureGraceTicks = pressureGraceTicks;
        this.pressureDamageScale = pressureDamageScale;
        this.radiationScale = radiationScale;
        this.radiationDecayPerSec = radiationDecayPerSec;
        this.partWearMultiplier = partWearMultiplier;
        this.hudMode = hudMode;
        this.radiationPersistent = radiationPersistent;
        this.leakRateScale = leakRateScale;
        this.disasterFrequencyScale = disasterFrequencyScale;
        this.disasterSeverityScale = disasterSeverityScale;
        this.disasterGraceDays = disasterGraceDays;
        this.platformConstructionScale = platformConstructionScale;
    }

    public int id() {
        return this.id;
    }

    /**
     * Multiplier applied to timed platform upgrade construction and removal durations.
     */
    public float platformConstructionScale() {
        return this.platformConstructionScale;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    public float tempDamageScale() {
        return this.tempDamageScale;
    }

    public int pressureGraceTicks() {
        return this.pressureGraceTicks;
    }

    public float pressureDamageScale() {
        return this.pressureDamageScale;
    }

    public float radiationScale() {
        return this.radiationScale;
    }

    public float radiationDecayPerSec() {
        return this.radiationDecayPerSec;
    }

    public float partWearMultiplier() {
        return this.partWearMultiplier;
    }

    public @NotNull HudMode hudMode() {
        return this.hudMode;
    }

    public boolean radiationPersistent() {
        return this.radiationPersistent;
    }

    public float leakRateScale() {
        return this.leakRateScale;
    }

    public float disasterFrequencyScale() {
        return this.disasterFrequencyScale;
    }

    public float disasterSeverityScale() {
        return this.disasterSeverityScale;
    }

    public int disasterGraceDays() {
        return this.disasterGraceDays;
    }

    public @NotNull String translationKey() {
        return "difficulty.galacticraft." + this.serializedName;
    }

    public static @NotNull GCModDifficulty fromName(@Nullable String name) {
        if (name == null || name.isBlank()) {
            return NORMAL;
        }
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        for (GCModDifficulty value : values()) {
            if (value.serializedName.equals(normalized)) {
                return value;
            }
        }
        return NORMAL;
    }

    public static @Nullable GCModDifficulty tryParse(@Nullable String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        for (GCModDifficulty value : values()) {
            if (value.serializedName.equals(normalized)) {
                return value;
            }
        }
        return null;
    }
}
