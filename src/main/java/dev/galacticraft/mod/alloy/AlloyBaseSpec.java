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

package dev.galacticraft.mod.alloy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Data-driven JSON specification for a base aerospace alloy metal ({@code data/galacticraft/alloys/bases/*.json}).
 */
public record AlloyBaseSpec(
        @NotNull String id,
        int tier,
        boolean requiresVacuumInfuser,
        boolean requiresAutoclave,
        boolean requiresFormulatedForRockets,
        @NotNull ResourceLocation inputItemId,
        @NotNull ResourceLocation formulatedIngotId,
        @NotNull ResourceLocation rolledPlateId,
        double massModifier,
        double thermalBonusKelvin,
        double pressureMultiplier,
        double integrityMultiplier,
        double radiationShieldSvPerHour,
        double acidResistance,
        double micrometeoriteResistance,
        double chamberBonus,
        double capacityBonus,
        double thermalWearMultiplier,
        int rgbColor
) {
    private record Identity(
            String id,
            int tier,
            boolean requiresVacuumInfuser,
            boolean requiresAutoclave,
            boolean requiresFormulatedForRockets,
            ResourceLocation inputItemId,
            ResourceLocation formulatedIngotId,
            ResourceLocation rolledPlateId
    ) {
        static final com.mojang.serialization.MapCodec<Identity> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Identity::id),
                Codec.INT.fieldOf("tier").forGetter(Identity::tier),
                Codec.BOOL.optionalFieldOf("requires_vacuum_infuser", false).forGetter(Identity::requiresVacuumInfuser),
                Codec.BOOL.optionalFieldOf("requires_autoclave", false).forGetter(Identity::requiresAutoclave),
                Codec.BOOL.optionalFieldOf("requires_formulated_for_rockets", false).forGetter(Identity::requiresFormulatedForRockets),
                ResourceLocation.CODEC.fieldOf("input_item").forGetter(Identity::inputItemId),
                ResourceLocation.CODEC.fieldOf("formulated_ingot").forGetter(Identity::formulatedIngotId),
                ResourceLocation.CODEC.fieldOf("rolled_plate").forGetter(Identity::rolledPlateId)
        ).apply(i, Identity::new));
    }

    private record Stats(
            double massModifier,
            double thermalBonusKelvin,
            double pressureMultiplier,
            double integrityMultiplier,
            double radiationShieldSvPerHour,
            double acidResistance,
            double micrometeoriteResistance,
            double chamberBonus,
            double capacityBonus,
            double thermalWearMultiplier,
            int rgbColor
    ) {
        static final com.mojang.serialization.MapCodec<Stats> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.DOUBLE.fieldOf("mass_modifier").forGetter(Stats::massModifier),
                Codec.DOUBLE.fieldOf("thermal_bonus_k").forGetter(Stats::thermalBonusKelvin),
                Codec.DOUBLE.fieldOf("pressure_multiplier").forGetter(Stats::pressureMultiplier),
                Codec.DOUBLE.fieldOf("integrity_multiplier").forGetter(Stats::integrityMultiplier),
                Codec.DOUBLE.optionalFieldOf("radiation_shield_sv_h", 0.0).forGetter(Stats::radiationShieldSvPerHour),
                Codec.DOUBLE.optionalFieldOf("acid_resistance", 0.0).forGetter(Stats::acidResistance),
                Codec.DOUBLE.optionalFieldOf("micrometeorite_resistance", 0.0).forGetter(Stats::micrometeoriteResistance),
                Codec.DOUBLE.optionalFieldOf("chamber_bonus", 0.0).forGetter(Stats::chamberBonus),
                Codec.DOUBLE.optionalFieldOf("capacity_bonus", 0.0).forGetter(Stats::capacityBonus),
                Codec.DOUBLE.optionalFieldOf("thermal_wear_multiplier", 1.0).forGetter(Stats::thermalWearMultiplier),
                Codec.INT.optionalFieldOf("rgb_color", 0xB8C4D0).forGetter(Stats::rgbColor)
        ).apply(i, Stats::new));
    }

    public static final Codec<AlloyBaseSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identity.MAP_CODEC.forGetter(s -> new Identity(
                    s.id, s.tier, s.requiresVacuumInfuser, s.requiresAutoclave, s.requiresFormulatedForRockets,
                    s.inputItemId, s.formulatedIngotId, s.rolledPlateId)),
            Stats.MAP_CODEC.forGetter(s -> new Stats(
                    s.massModifier, s.thermalBonusKelvin, s.pressureMultiplier, s.integrityMultiplier,
                    s.radiationShieldSvPerHour, s.acidResistance, s.micrometeoriteResistance,
                    s.chamberBonus, s.capacityBonus, s.thermalWearMultiplier, s.rgbColor))
    ).apply(instance, (id, st) -> new AlloyBaseSpec(
            id.id, id.tier, id.requiresVacuumInfuser, id.requiresAutoclave, id.requiresFormulatedForRockets,
            id.inputItemId, id.formulatedIngotId, id.rolledPlateId,
            st.massModifier, st.thermalBonusKelvin, st.pressureMultiplier, st.integrityMultiplier,
            st.radiationShieldSvPerHour, st.acidResistance, st.micrometeoriteResistance,
            st.chamberBonus, st.capacityBonus, st.thermalWearMultiplier, st.rgbColor)));
}
