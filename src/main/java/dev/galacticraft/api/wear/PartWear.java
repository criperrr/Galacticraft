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

package dev.galacticraft.api.wear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Unified immutable part integrity record stored in {@code GCDataComponents.PART_WEAR}.
 * Integrity is represented on a {@code [0.0, 100.0]} percentage scale.
 * Parts never vanish when reaching {@code 0.0}; they remain repairable indefinitely.
 */
public record PartWear(float integrity) {
    public static final float MIN_INTEGRITY = 0.0F;
    public static final float MAX_INTEGRITY = 100.0F;
    public static final float PRISTINE_EPSILON = 0.01F;
    public static final PartWear PRISTINE = new PartWear(MAX_INTEGRITY);
    public static final PartWear DEPLETED = new PartWear(MIN_INTEGRITY);

    public static final Codec<PartWear> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("integrity").forGetter(PartWear::integrity)
    ).apply(instance, PartWear::new));

    public static final StreamCodec<ByteBuf, PartWear> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, PartWear::integrity,
            PartWear::new
    );

    public PartWear {
        integrity = Float.isFinite(integrity)
                ? (float) Math.round(Mth.clamp(integrity, MIN_INTEGRITY, MAX_INTEGRITY))
                : MAX_INTEGRITY;
    }

    public static @NotNull PartWear of(float integrity) {
        int pct = Float.isFinite(integrity)
                ? Math.round(Mth.clamp(integrity, MIN_INTEGRITY, MAX_INTEGRITY))
                : 100;
        if (pct >= 100) {
            return PRISTINE;
        }
        if (pct <= 0) {
            return DEPLETED;
        }
        return new PartWear((float) pct);
    }

    public @NotNull WearState state() {
        return WearState.fromIntegrity(this.integrity);
    }

    public float fraction() {
        return this.integrity / MAX_INTEGRITY;
    }

    public int percent() {
        return Mth.clamp(Math.round(this.integrity), 0, 100);
    }

    public boolean isPristine() {
        return this.integrity >= MAX_INTEGRITY - PRISTINE_EPSILON;
    }

    public float efficiency(@NotNull GCModDifficulty difficulty) {
        return WearState.efficiencyForIntegrity(this.integrity, difficulty);
    }

    public @NotNull PartWear damage(float amount) {
        if (amount <= 0.0F) {
            return this;
        }
        return of(Math.max(MIN_INTEGRITY, this.integrity - amount));
    }

    /**
     * Restores up to {@code amount} integrity points without exceeding {@code capIntegrity}.
     * If current integrity is already above {@code capIntegrity}, returns {@code this} unchanged.
     */
    public @NotNull PartWear repair(float amount, float capIntegrity) {
        if (amount <= 0.0F) {
            return this;
        }
        float clampedCap = Mth.clamp(capIntegrity, MIN_INTEGRITY, MAX_INTEGRITY);
        if (this.integrity >= clampedCap - PRISTINE_EPSILON) {
            return this;
        }
        return of(Math.min(clampedCap, this.integrity + amount));
    }

    /**
     * Bridges a modular rocket {@link PartIntegrity} component to the unified {@code 0..100} {@link PartWear} scale.
     */
    public static @NotNull PartWear fromPartIntegrity(@NotNull PartIntegrity partIntegrity) {
        return of((float) (partIntegrity.fraction() * MAX_INTEGRITY));
    }

    /**
     * Bridges this {@link PartWear} back into a rocket {@link PartIntegrity} scaled to {@code maxIntegrity}.
     */
    public @NotNull PartIntegrity toPartIntegrity(double maxIntegrity) {
        double safeMax = maxIntegrity > 0.0 ? maxIntegrity : PartIntegrity.DEFAULT_MAX_INTEGRITY;
        double current = safeMax * (this.integrity / MAX_INTEGRITY);
        if (this.isPristine()) {
            return PartIntegrity.pristine(safeMax);
        }
        return PartIntegrity.pristine(safeMax).damage(Math.max(0.0, safeMax - current));
    }
}
