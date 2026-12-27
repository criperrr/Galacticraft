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

package dev.galacticraft.api.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Persistent Aerospace DataPad OS Flight Ops state stored on {@code AEROSPACE_MANUAL} items:
 * installed Antenna Module tier ({@code 0 = none}, {@code 1 = Mk I 512b}, {@code 2 = Mk II dimension},
 * {@code 3 = Mk III interplanetary}) and an unlimited list of paired platform terminals.
 */
public record DataPadFlightOpsData(
        int antennaTier,
        @NotNull List<PairedTerminal> pairedTerminals
) {
    public static final int ANTENNA_NONE = 0;
    public static final int ANTENNA_MK1 = 1;
    public static final int ANTENNA_MK2 = 2;
    public static final int ANTENNA_MK3 = 3;
    public static final double MK1_RANGE_BLOCKS = 512.0;

    public static final String KIND_HANGAR = "hangar";
    public static final String KIND_LANDING = "landing";
    public static final String KIND_VEHICLE = "vehicle";

    public static final DataPadFlightOpsData EMPTY = new DataPadFlightOpsData(ANTENNA_NONE, List.of());

    public DataPadFlightOpsData {
        antennaTier = Math.max(ANTENNA_NONE, Math.min(ANTENNA_MK3, antennaTier));
        pairedTerminals = List.copyOf(pairedTerminals);
    }

    public record PairedTerminal(
            int frequency,
            @NotNull ResourceLocation dimension,
            @NotNull BlockPos pos,
            @NotNull String kind,
            @NotNull String label
    ) {
        public static final Codec<PairedTerminal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("frequency").forGetter(PairedTerminal::frequency),
                ResourceLocation.CODEC.fieldOf("dimension").forGetter(PairedTerminal::dimension),
                BlockPos.CODEC.fieldOf("pos").forGetter(PairedTerminal::pos),
                Codec.STRING.fieldOf("kind").forGetter(PairedTerminal::kind),
                Codec.STRING.fieldOf("label").forGetter(PairedTerminal::label)
        ).apply(instance, PairedTerminal::new));

        public static final StreamCodec<ByteBuf, PairedTerminal> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, PairedTerminal::frequency,
                ResourceLocation.STREAM_CODEC, PairedTerminal::dimension,
                BlockPos.STREAM_CODEC, PairedTerminal::pos,
                ByteBufCodecs.STRING_UTF8, PairedTerminal::kind,
                ByteBufCodecs.STRING_UTF8, PairedTerminal::label,
                PairedTerminal::new
        );

        public PairedTerminal {
            pos = pos.immutable();
            kind = kind == null || kind.isBlank() ? KIND_HANGAR : kind;
            label = label == null ? "" : label;
        }

        public boolean matches(@NotNull ResourceLocation dim, @NotNull BlockPos targetPos) {
            return this.dimension.equals(dim) && this.pos.equals(targetPos);
        }

        public @NotNull String displayName() {
            if (!this.label.isBlank()) {
                return this.label;
            }
            return this.frequency > 0 ? ("Pad #" + this.frequency) : ("Terminal " + this.pos.toShortString());
        }
    }

    public static final Codec<DataPadFlightOpsData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("antenna_tier", ANTENNA_NONE).forGetter(DataPadFlightOpsData::antennaTier),
            PairedTerminal.CODEC.listOf().optionalFieldOf("paired_terminals", List.of()).forGetter(DataPadFlightOpsData::pairedTerminals)
    ).apply(instance, DataPadFlightOpsData::new));

    public static final StreamCodec<ByteBuf, DataPadFlightOpsData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DataPadFlightOpsData::antennaTier,
            PairedTerminal.STREAM_CODEC.apply(ByteBufCodecs.list()), DataPadFlightOpsData::pairedTerminals,
            DataPadFlightOpsData::new
    );

    public @NotNull DataPadFlightOpsData withAntennaTier(int newTier) {
        return new DataPadFlightOpsData(Math.max(ANTENNA_NONE, Math.min(ANTENNA_MK3, newTier)), this.pairedTerminals);
    }

    public boolean isPaired(@NotNull ResourceLocation dimension, @NotNull BlockPos pos) {
        for (PairedTerminal entry : this.pairedTerminals) {
            if (entry.matches(dimension, pos)) {
                return true;
            }
        }
        return false;
    }

    public @NotNull DataPadFlightOpsData withPaired(@NotNull PairedTerminal entry) {
        List<PairedTerminal> updated = new ArrayList<>(this.pairedTerminals.size() + 1);
        boolean replaced = false;
        for (PairedTerminal existing : this.pairedTerminals) {
            if (existing.matches(entry.dimension(), entry.pos())) {
                updated.add(entry);
                replaced = true;
            } else {
                updated.add(existing);
            }
        }
        if (!replaced) {
            updated.add(entry);
        }
        return new DataPadFlightOpsData(this.antennaTier, updated);
    }

    public @NotNull DataPadFlightOpsData withoutPaired(@NotNull ResourceLocation dimension, @NotNull BlockPos pos) {
        List<PairedTerminal> updated = new ArrayList<>(this.pairedTerminals.size());
        for (PairedTerminal existing : this.pairedTerminals) {
            if (!existing.matches(dimension, pos)) {
                updated.add(existing);
            }
        }
        return new DataPadFlightOpsData(this.antennaTier, updated);
    }

    /**
     * Effective communication tier equals {@code min(dataPadAntennaTier, platformTelemetryTier)}.
     */
    public static int effectiveLinkTier(int dataPadAntennaTier, int platformTelemetryTier) {
        int a = Math.max(ANTENNA_NONE, Math.min(ANTENNA_MK3, dataPadAntennaTier));
        int p = Math.max(ANTENNA_NONE, Math.min(ANTENNA_MK3, platformTelemetryTier));
        return Math.min(a, p);
    }

    /**
     * Checks whether a terminal at {@code (targetDim, targetPos)} is reachable from
     * {@code (playerDim, playerPos)} under the given effective telemetry tier.
     */
    public static boolean isWithinRange(
            int effectiveTier,
            @NotNull ResourceLocation playerDim,
            @NotNull BlockPos playerPos,
            @NotNull ResourceLocation targetDim,
            @NotNull BlockPos targetPos
    ) {
        if (effectiveTier <= ANTENNA_NONE) {
            return false;
        }
        if (effectiveTier >= ANTENNA_MK3) {
            return true;
        }
        if (!Objects.equals(playerDim, targetDim)) {
            return false;
        }
        if (effectiveTier == ANTENNA_MK2) {
            return true;
        }
        return playerPos.distSqr(targetPos) <= MK1_RANGE_BLOCKS * MK1_RANGE_BLOCKS;
    }
}
