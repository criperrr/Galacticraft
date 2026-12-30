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
        @NotNull Treatment treatment,
        @NotNull RollForm form
) {
    public AlloyFormulation(
            @NotNull String baseMetal,
            @NotNull String dopant,
            @NotNull Ratio ratio,
            @NotNull Treatment treatment
    ) {
        this(baseMetal, dopant, ratio, treatment, RollForm.INGOT);
    }

    public static final Codec<AlloyFormulation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("base_metal").forGetter(AlloyFormulation::baseMetal),
            Codec.STRING.fieldOf("dopant").forGetter(AlloyFormulation::dopant),
            Ratio.CODEC.fieldOf("ratio").forGetter(AlloyFormulation::ratio),
            Treatment.CODEC.fieldOf("treatment").forGetter(AlloyFormulation::treatment),
            RollForm.CODEC.optionalFieldOf("form", RollForm.INGOT).forGetter(AlloyFormulation::form)
    ).apply(instance, AlloyFormulation::new));

    public static final StreamCodec<ByteBuf, AlloyFormulation> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AlloyFormulation::baseMetal,
            ByteBufCodecs.STRING_UTF8, AlloyFormulation::dopant,
            Ratio.STREAM_CODEC, AlloyFormulation::ratio,
            Treatment.STREAM_CODEC, AlloyFormulation::treatment,
            RollForm.STREAM_CODEC, AlloyFormulation::form,
            AlloyFormulation::new
    );

    public AlloyFormulation withForm(@NotNull RollForm newForm) {
        return new AlloyFormulation(this.baseMetal, this.dopant, this.ratio, this.treatment, newForm);
    }

    public float massMultiplier() {
        return this.treatment.massMultiplier();
    }

    public float pressureMultiplier() {
        return this.treatment.pressureMultiplier();
    }

    public float integrityMultiplier() {
        return this.ratio.integrityMultiplier() * this.treatment.integrityMultiplier();
    }

    public int thermalBonusK() {
        return this.treatment.thermalBonusK();
    }

    public enum Ratio implements StringRepresentable {
        R80_20(0, "80_20", "80/20", 4, 1, 0.65F, 1.00F),
        R70_30(1, "70_30", "70/30", 7, 3, 1.00F, 1.00F),
        R60_40(2, "60_40", "60/40", 3, 2, 1.35F, 0.85F);

        public static final Codec<Ratio> CODEC = StringRepresentable.fromEnum(Ratio::values);
        public static final StreamCodec<ByteBuf, Ratio> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Ratio::byIndex, Ratio::index);

        private final int index;
        private final String serializedName;
        private final String displayLabel;
        private final int baseCost;
        private final int dopantCost;
        private final float dopantFactor;
        private final float integrityMultiplier;

        Ratio(
                int index,
                String serializedName,
                String displayLabel,
                int baseCost,
                int dopantCost,
                float dopantFactor,
                float integrityMultiplier
        ) {
            this.index = index;
            this.serializedName = serializedName;
            this.displayLabel = displayLabel;
            this.baseCost = baseCost;
            this.dopantCost = dopantCost;
            this.dopantFactor = dopantFactor;
            this.integrityMultiplier = integrityMultiplier;
        }

        public int index() {
            return this.index;
        }

        public String displayLabel() {
            return this.displayLabel;
        }

        /**
         * Number of primary base metal ingots consumed per smelting batch.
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
         * Dopant vector scaling factor ({@code 0.65}, {@code 1.00}, or {@code 1.35}).
         */
        public float dopantFactor() {
            return this.dopantFactor;
        }

        /**
         * Structural integrity multiplier ({@code 1.00} for 80/20 and 70/30; {@code 0.85} for 60/40).
         */
        public float integrityMultiplier() {
            return this.integrityMultiplier;
        }

        /**
         * Output ingot count: non-metallic dopants yield {@code baseCost} (1:1); metallic dopants conserve mass
         * ({@code baseCost + dopantCost}).
         */
        public int outputCount(boolean metallicDopant) {
            return metallicDopant ? (this.baseCost + this.dopantCost) : this.baseCost;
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
        NONE(0, "none", "alloy.galacticraft.treatment.none", 1.00F, 1.00F, 0, 1.00F, 1.00F),
        ANNEALED(1, "annealed", "alloy.galacticraft.treatment.annealed", 0.88F, 0.92F, -25, 1.05F, 1.00F),
        TEMPERED(2, "tempered", "alloy.galacticraft.treatment.tempered", 1.05F, 1.22F, 80, 1.10F, 1.00F),
        REFRACTORY(3, "refractory", "alloy.galacticraft.treatment.refractory", 1.10F, 1.08F, 300, 1.00F, 0.75F);

        public static final Codec<Treatment> CODEC = StringRepresentable.fromEnum(Treatment::values);
        public static final StreamCodec<ByteBuf, Treatment> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Treatment::byIndex, Treatment::index);

        private final int index;
        private final String serializedName;
        private final String translationKey;
        private final float massMultiplier;
        private final float pressureMultiplier;
        private final int thermalBonusK;
        private final float integrityMultiplier;
        private final float thermalWearMultiplier;

        Treatment(
                int index,
                String serializedName,
                String translationKey,
                float massMultiplier,
                float pressureMultiplier,
                int thermalBonusK,
                float integrityMultiplier,
                float thermalWearMultiplier
        ) {
            this.index = index;
            this.serializedName = serializedName;
            this.translationKey = translationKey;
            this.massMultiplier = massMultiplier;
            this.pressureMultiplier = pressureMultiplier;
            this.thermalBonusK = thermalBonusK;
            this.integrityMultiplier = integrityMultiplier;
            this.thermalWearMultiplier = thermalWearMultiplier;
        }

        public int index() {
            return this.index;
        }

        public String translationKey() {
            return this.translationKey;
        }

        public float massMultiplier() {
            return this.massMultiplier;
        }

        public float pressureMultiplier() {
            return this.pressureMultiplier;
        }

        public int thermalBonusK() {
            return this.thermalBonusK;
        }

        public float integrityMultiplier() {
            return this.integrityMultiplier;
        }

        public float thermalWearMultiplier() {
            return this.thermalWearMultiplier;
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

        /**
         * Cycles all treatments available in the Vacuum Metallurgical Infuser (including {@link #REFRACTORY}).
         */
        public Treatment nextVacuumInfuserMode() {
            Treatment[] vals = values();
            return vals[(this.index + 1) % vals.length];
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

    /**
     * Rolled stock profile assigned by the Industrial Rolling Press while preserving 100% of the alloy formulation.
     */
    public enum RollForm implements StringRepresentable {
        INGOT(0, "ingot", "alloy.galacticraft.form.ingot"),
        SHEET(1, "sheet", "alloy.galacticraft.form.sheet"),
        PLATE(2, "plate", "alloy.galacticraft.form.plate"),
        PROFILE(3, "profile", "alloy.galacticraft.form.profile");

        public static final Codec<RollForm> CODEC = StringRepresentable.fromEnum(RollForm::values);
        public static final StreamCodec<ByteBuf, RollForm> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(RollForm::byIndex, RollForm::index);

        private final int index;
        private final String serializedName;
        private final String translationKey;

        RollForm(int index, String serializedName, String translationKey) {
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

        public RollForm nextRolledMode() {
            return switch (this) {
                case INGOT, PROFILE -> SHEET;
                case SHEET -> PLATE;
                case PLATE -> PROFILE;
            };
        }

        public static RollForm byIndex(int idx) {
            RollForm[] vals = values();
            return vals[Math.floorMod(idx, vals.length)];
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.serializedName;
        }
    }
}
