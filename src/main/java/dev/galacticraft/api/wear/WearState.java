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
import dev.galacticraft.api.difficulty.GCModDifficulty;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntFunction;

/**
 * Three-tier operational wear classification shared across all Galacticraft 5 domains
 * (Space Suits, Modular Vehicles, Machines, and Modular Rockets).
 * <p>
 * Efficiency drops progressively across 3 bands ({@code 1x} in {@code 60..100%}, {@code 2x} in
 * {@code 20..59%}, {@code 3x} in {@code 0..19%}):
 * <ul>
 *   <li>{@link GCModDifficulty#HARDCORE}: severe full drop ({@code 100% -> 78% -> 33% -> 0%})</li>
 *   <li>{@link GCModDifficulty#NORMAL}: gentler drop ({@code 100% -> 86% -> 57% -> 35%})</li>
 *   <li>{@link GCModDifficulty#EASY}: disabled ({@code 100%} always)</li>
 * </ul>
 * Parts never break permanently at {@code 0%}; they remain repairable indefinitely.
 */
public enum WearState implements StringRepresentable {
    /** 60% to 100% integrity: Tier 1 (1x wear penalty slope). */
    NOMINAL(0, "nominal", 60.0F, 1.00F, 1.00F, 0xFF3AD984, ChatFormatting.GREEN),
    /** 20% to 59% integrity: Tier 2 (2x wear penalty slope). */
    WORN(1, "worn", 20.0F, 0.71F, 0.56F, 0xFFF5A623, ChatFormatting.YELLOW),
    /** 0% to 19% integrity: Tier 3 (3x wear penalty slope). */
    CRITICAL(2, "critical", 0.0F, 0.35F, 0.00F, 0xFFF25C5C, ChatFormatting.RED);

    public static final float TIER1_MIN = 60.0F;
    public static final float TIER2_MIN = 20.0F;
    public static final float NORMAL_MIN_EFFICIENCY = 0.35F;
    private static final float WEIGHTED_SPAN_TOTAL = (100.0F - TIER1_MIN) * 1.0F
            + (TIER1_MIN - TIER2_MIN) * 2.0F
            + TIER2_MIN * 3.0F;

    public static final Codec<WearState> CODEC = StringRepresentable.fromEnum(WearState::values);
    private static final IntFunction<WearState> BY_ID = ByIdMap.continuous(
            WearState::id, values(), ByIdMap.OutOfBoundsStrategy.CLAMP
    );
    public static final StreamCodec<ByteBuf, WearState> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, WearState::id);

    private final int id;
    private final String serializedName;
    private final float minIntegrity;
    private final float normalEfficiency;
    private final float hardcoreEfficiency;
    private final int argbColor;
    private final ChatFormatting chatFormatting;

    WearState(
            int id,
            String serializedName,
            float minIntegrity,
            float normalEfficiency,
            float hardcoreEfficiency,
            int argbColor,
            ChatFormatting chatFormatting
    ) {
        this.id = id;
        this.serializedName = serializedName;
        this.minIntegrity = minIntegrity;
        this.normalEfficiency = normalEfficiency;
        this.hardcoreEfficiency = hardcoreEfficiency;
        this.argbColor = argbColor;
        this.chatFormatting = chatFormatting;
    }

    public int id() {
        return this.id;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    public float minIntegrity() {
        return this.minIntegrity;
    }

    /**
     * Returns the efficiency multiplier in {@code [0.0, 1.0]} for the active world difficulty.
     * In {@link GCModDifficulty#EASY}, wear penalties are disabled and efficiency is always {@code 1.0F}.
     */
    public float efficiency(@NotNull GCModDifficulty difficulty) {
        if (difficulty == GCModDifficulty.EASY) {
            return 1.0F;
        }
        return difficulty == GCModDifficulty.HARDCORE ? this.hardcoreEfficiency : this.normalEfficiency;
    }

    public int argbColor() {
        return this.argbColor;
    }

    public @NotNull ChatFormatting chatFormatting() {
        return this.chatFormatting;
    }

    public @NotNull String translationKey() {
        return "wear.galacticraft.state." + this.serializedName;
    }

    /**
     * Computes progressive operational efficiency in {@code [0.0, 1.0]} from exact integrity
     * across the 3 degradation bands ({@code 1x} in {@code 100..60%}, {@code 2x} in {@code 59..20%},
     * {@code 3x} in {@code 19..0%}):
     * <ul>
     *   <li>{@link GCModDifficulty#HARDCORE}: full steep drop ({@code 100% -> 78% -> 33% -> 0%})</li>
     *   <li>{@link GCModDifficulty#NORMAL}: lighter progressive drop ({@code 100% -> 86% -> 57% -> 35%})</li>
     *   <li>{@link GCModDifficulty#EASY}: always {@code 100%}</li>
     * </ul>
     */
    public static float efficiencyForIntegrity(float integrity, @NotNull GCModDifficulty difficulty) {
        if (difficulty == GCModDifficulty.EASY) {
            return 1.0F;
        }
        float clamped = Float.isFinite(integrity) ? Mth.clamp(integrity, 0.0F, 100.0F) : 100.0F;
        float weightedLoss;
        if (clamped >= TIER1_MIN) {
            weightedLoss = (100.0F - clamped) * 1.0F;
        } else if (clamped >= TIER2_MIN) {
            weightedLoss = (100.0F - TIER1_MIN) * 1.0F + (TIER1_MIN - clamped) * 2.0F;
        } else {
            weightedLoss = (100.0F - TIER1_MIN) * 1.0F
                    + (TIER1_MIN - TIER2_MIN) * 2.0F
                    + (TIER2_MIN - clamped) * 3.0F;
        }
        float lossFraction = Mth.clamp(weightedLoss / WEIGHTED_SPAN_TOTAL, 0.0F, 1.0F);
        if (difficulty == GCModDifficulty.HARDCORE) {
            return Mth.clamp(1.0F - lossFraction, 0.0F, 1.0F);
        }
        return Mth.clamp(1.0F - (lossFraction * (1.0F - NORMAL_MIN_EFFICIENCY)), NORMAL_MIN_EFFICIENCY, 1.0F);
    }

    public static @NotNull WearState fromIntegrity(float integrity) {
        if (integrity >= NOMINAL.minIntegrity) {
            return NOMINAL;
        }
        if (integrity >= WORN.minIntegrity) {
            return WORN;
        }
        return CRITICAL;
    }

    public static @NotNull WearState byId(int id) {
        return BY_ID.apply(id);
    }
}
