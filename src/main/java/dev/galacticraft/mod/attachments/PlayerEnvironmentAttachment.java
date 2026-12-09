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

package dev.galacticraft.mod.attachments;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

/**
 * Per-player persisted environmental hazard state (body core temperature, barometric
 * pressure grace counter, and accumulated ionizing radiation dose in mSv).
 * <p>
 * Registered WITHOUT {@code copyOnDeath} so respawning always resets the player cleanly
 * to {@link #DEFAULT} (37.0 C, 0 grace ticks, 0.0 mSv) with zero death-loops.
 */
public record PlayerEnvironmentAttachment(
        float bodyTempC,
        int pressureGraceTicks,
        float accumulatedDoseMSv
) {
    public static final float NORMAL_BODY_TEMP_C = 37.0F;
    public static final float MIN_BODY_TEMP_C = 28.0F;
    public static final float MAX_BODY_TEMP_C = 44.0F;
    public static final float MAX_DOSE_MSV = 1000.0F;

    public static final PlayerEnvironmentAttachment DEFAULT = new PlayerEnvironmentAttachment(
            NORMAL_BODY_TEMP_C, 0, 0.0F
    );

    public static final Codec<PlayerEnvironmentAttachment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("body_temp_c", NORMAL_BODY_TEMP_C).forGetter(PlayerEnvironmentAttachment::bodyTempC),
            Codec.INT.optionalFieldOf("pressure_grace_ticks", 0).forGetter(PlayerEnvironmentAttachment::pressureGraceTicks),
            Codec.FLOAT.optionalFieldOf("accumulated_dose_msv", 0.0F).forGetter(PlayerEnvironmentAttachment::accumulatedDoseMSv)
    ).apply(instance, PlayerEnvironmentAttachment::clamped));

    public static PlayerEnvironmentAttachment clamped(float bodyTempC, int pressureGraceTicks, float accumulatedDoseMSv) {
        return new PlayerEnvironmentAttachment(
                Mth.clamp(bodyTempC, MIN_BODY_TEMP_C, MAX_BODY_TEMP_C),
                Math.max(0, pressureGraceTicks),
                Mth.clamp(accumulatedDoseMSv, 0.0F, MAX_DOSE_MSV)
        );
    }
}
