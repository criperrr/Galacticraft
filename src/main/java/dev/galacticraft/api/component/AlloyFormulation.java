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
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Semi-custom metallurgical alloy formulation attached to ingots, plates, and forged rocket sub-parts.
 *
 * <p>Follows the discrete ratio steps ({@code 80/20}, {@code 70/30}, {@code 60/40}) and thermal quench
 * treatment states ({@link Treatment#ANNEALED}, {@link Treatment#TEMPERED}, {@link Treatment#REFRACTORY}).
 */
public record AlloyFormulation(
        @NotNull String baseMetal,
        @NotNull String dopant,
        @NotNull Ratio ratio,
        @NotNull Treatment treatment
) {
    public static final Codec<AlloyFormulation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("base_metal").forGetter(AlloyFormulation::baseMetal),
            Codec.STRING.fieldOf("dopant").forGetter(AlloyFormulation::dopant),
            Ratio.CODEC.fieldOf("ratio").forGetter(AlloyFormulation::ratio),
            Treatment.CODEC.fieldOf("treatment").forGetter(AlloyFormulation::treatment)
    ).apply(instance, AlloyFormulation::new));

    public static final StreamCodec<ByteBuf, AlloyFormulation> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AlloyFormulation::baseMetal,
            ByteBufCodecs.STRING_UTF8, AlloyFormulation::dopant,
            Ratio.STREAM_CODEC, AlloyFormulation::ratio,
            Treatment.STREAM_CODEC, AlloyFormulation::treatment,
            AlloyFormulation::new
    );

    public float massMultiplier() {
        float ratioFactor = switch (this.ratio) {
            case R80_20 -> 1.00F;
            case R70_30 -> 0.96F;
            case R60_40 -> 0.92F;
        };
        float treatmentFactor = switch (this.treatment) {
            case NONE -> 1.00F;
            case ANNEALED -> 0.90F;
            case TEMPERED -> 1.04F;
            case REFRACTORY -> 1.08F;
        };
        return ratioFactor * treatmentFactor;
    }

    public float pressureMultiplier() {
        float ratioFactor = switch (this.ratio) {
            case R80_20 -> 1.00F;
            case R70_30 -> 1.08F;
            case R60_40 -> 1.15F;
        };
        float treatmentFactor = switch (this.treatment) {
            case NONE -> 1.00F;
            case ANNEALED -> 0.95F;
            case TEMPERED -> 1.20F;
            case REFRACTORY -> 1.10F;
        };
        return ratioFactor * treatmentFactor;
    }

    public int thermalBonusK() {
        int ratioBonus = switch (this.ratio) {
            case R80_20 -> 40;
            case R70_30 -> 90;
            case R60_40 -> 150;
        };
        int treatmentBonus = switch (this.treatment) {
            case NONE -> 0;
            case ANNEALED -> -25;
            case TEMPERED -> 80;
            case REFRACTORY -> 260;
        };
        return ratioBonus + treatmentBonus;
    }

    public enum Ratio implements StringRepresentable {
        R80_20(0, "80_20", "80/20", 4, 1),
        R70_30(1, "70_30", "70/30", 7, 3),
        R60_40(2, "60_40", "60/40", 3, 2);

        public static final Codec<Ratio> CODEC = StringRepresentable.fromEnum(Ratio::values);
        public static final StreamCodec<ByteBuf, Ratio> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Ratio::byIndex, Ratio::index);

        private final int index;
        private final String serializedName;
        private final String displayLabel;
        private final int baseCost;
        private final int dopantCost;

        Ratio(int index, String serializedName, String displayLabel, int baseCost, int dopantCost) {
            this.index = index;
            this.serializedName = serializedName;
            this.displayLabel = displayLabel;
            this.baseCost = baseCost;
            this.dopantCost = dopantCost;
        }

        public int index() {
            return this.index;
        }

        public String displayLabel() {
            return this.displayLabel;
        }

        /**
         * Number of primary base metal ingots consumed (and alloy ingots yielded 1:1) per smelting batch.
         */
        public int baseCost() {
            return this.baseCost;
        }

        /**
         * Number of dopant items consumed per smelting batch.
         */
        public int dopantCost() {
            return this.dopantCost;
        }

        /**
         * Compact stoichiometric cost label such as {@code "4:1"}, {@code "7:3"}, or {@code "3:2"}.
         */
        public String costLabel() {
            return this.baseCost + ":" + this.dopantCost;
        }

        public Ratio next() {
            Ratio[] vals = values();
            return vals[(this.index + 1) % vals.length];
        }

        public static Ratio byIndex(int idx) {
            Ratio[] vals = values();
            return vals[Math.floorMod(idx, vals.length)];
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.serializedName;
        }
    }

    public enum Treatment implements StringRepresentable {
        NONE(0, "none", "alloy.galacticraft.treatment.none"),
        ANNEALED(1, "annealed", "alloy.galacticraft.treatment.annealed"),
        TEMPERED(2, "tempered", "alloy.galacticraft.treatment.tempered"),
        REFRACTORY(3, "refractory", "alloy.galacticraft.treatment.refractory");

        public static final Codec<Treatment> CODEC = StringRepresentable.fromEnum(Treatment::values);
        public static final StreamCodec<ByteBuf, Treatment> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Treatment::byIndex, Treatment::index);

        private final int index;
        private final String serializedName;
        private final String translationKey;

        Treatment(int index, String serializedName, String translationKey) {
            this.index = index;
            this.serializedName = serializedName;
            this.translationKey = translationKey;
        }

        public int index() {
            return this.index;
        }

        public String translationKey() {
            return this.translationKey;
        }

        /**
         * Cycles the treatments available in the Industrial Arc Furnace ({@code NONE -> ANNEALED -> TEMPERED}).
         */
        public Treatment nextArcFurnaceMode() {
            return switch (this) {
                case NONE -> ANNEALED;
                case ANNEALED -> TEMPERED;
                case TEMPERED, REFRACTORY -> NONE;
            };
        }

        public static Treatment byIndex(int idx) {
            Treatment[] vals = values();
            return vals[Math.floorMod(idx, vals.length)];
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.serializedName;
        }
    }
}
