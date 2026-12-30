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

import java.util.List;

/**
 * Data-driven JSON specification for a metallurgical alloying dopant ({@code data/galacticraft/alloys/dopants/*.json}).
 */
public record AlloyDopantSpec(
        @NotNull String id,
        @NotNull List<ResourceLocation> itemIds,
        boolean metallic,
        boolean requiresVacuumAll,
        @NotNull List<String> arcFurnaceAllowedBases,
        @NotNull List<String> allowedBases,
        @NotNull List<String> blockedBases,
        double massDelta,
        double thermalDeltaKelvin,
        double pressureDelta,
        double integrityDelta,
        double radiationDeltaSvPerHour,
        double acidDelta,
        double micrometeoriteDelta,
        double chamberBonusDelta
) {
    public static final Codec<AlloyDopantSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(AlloyDopantSpec::id),
            ResourceLocation.CODEC.listOf().fieldOf("items").forGetter(AlloyDopantSpec::itemIds),
            Codec.BOOL.optionalFieldOf("metallic", false).forGetter(AlloyDopantSpec::metallic),
            Codec.BOOL.optionalFieldOf("requires_vacuum_all", false).forGetter(AlloyDopantSpec::requiresVacuumAll),
            Codec.STRING.listOf().optionalFieldOf("arc_furnace_allowed_bases", List.of()).forGetter(AlloyDopantSpec::arcFurnaceAllowedBases),
            Codec.STRING.listOf().fieldOf("allowed_bases").forGetter(AlloyDopantSpec::allowedBases),
            Codec.STRING.listOf().optionalFieldOf("blocked_bases", List.of()).forGetter(AlloyDopantSpec::blockedBases),
            Codec.DOUBLE.optionalFieldOf("mass_delta", 0.0).forGetter(AlloyDopantSpec::massDelta),
            Codec.DOUBLE.optionalFieldOf("thermal_delta_k", 0.0).forGetter(AlloyDopantSpec::thermalDeltaKelvin),
            Codec.DOUBLE.optionalFieldOf("pressure_delta", 0.0).forGetter(AlloyDopantSpec::pressureDelta),
            Codec.DOUBLE.optionalFieldOf("integrity_delta", 0.0).forGetter(AlloyDopantSpec::integrityDelta),
            Codec.DOUBLE.optionalFieldOf("radiation_delta_sv_h", 0.0).forGetter(AlloyDopantSpec::radiationDeltaSvPerHour),
            Codec.DOUBLE.optionalFieldOf("acid_delta", 0.0).forGetter(AlloyDopantSpec::acidDelta),
            Codec.DOUBLE.optionalFieldOf("micrometeorite_delta", 0.0).forGetter(AlloyDopantSpec::micrometeoriteDelta),
            Codec.DOUBLE.optionalFieldOf("chamber_bonus_delta", 0.0).forGetter(AlloyDopantSpec::chamberBonusDelta)
    ).apply(instance, AlloyDopantSpec::new));

    public boolean isAllowedForBase(@NotNull String baseId) {
        if (this.blockedBases.contains(baseId)) {
            return false;
        }
        return this.allowedBases.isEmpty() || this.allowedBases.contains(baseId);
    }

    public boolean requiresVacuumForBase(@NotNull String baseId) {
        if (this.requiresVacuumAll) {
            return !this.arcFurnaceAllowedBases.contains(baseId);
        }
        return false;
    }
}
