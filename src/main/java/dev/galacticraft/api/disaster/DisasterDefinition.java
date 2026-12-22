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

package dev.galacticraft.api.disaster;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Data-driven definition of a planetary or orbital disaster registered in {@link AddonRegistries#DISASTER}.
 * Synced to clients via {@link #NETWORK_CODEC} with {@code SKIP_WHEN_EMPTY} so client visuals and sounds
 * always reflect datapack and addon definitions.
 */
@ApiStatus.Experimental
public record DisasterDefinition(
        @NotNull HolderSet<CelestialBody<?, ?>> targets,
        @NotNull Optional<TagKey<DimensionType>> fallbackDimensionTypes,
        @NotNull DisasterSeverity severity,
        @NotNull IntProvider durationTicks,
        @NotNull IntProvider warningLeadTicks,
        float weight,
        float minIntervalDays,
        @NotNull List<DisasterEffect> effects,
        @NotNull Optional<ResourceLocation> skyEffect,
        @NotNull Optional<ResourceKey<SoundEvent>> ambience
) {
    public static final Codec<DisasterDefinition> DIRECT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.homogeneousList(AddonRegistries.CELESTIAL_BODY)
                    .optionalFieldOf("targets", HolderSet.empty())
                    .forGetter(DisasterDefinition::targets),
            TagKey.codec(Registries.DIMENSION_TYPE)
                    .optionalFieldOf("fallback_dimension_types")
                    .forGetter(DisasterDefinition::fallbackDimensionTypes),
            DisasterSeverity.CODEC.fieldOf("severity").forGetter(DisasterDefinition::severity),
            IntProvider.POSITIVE_CODEC.fieldOf("duration_ticks").forGetter(DisasterDefinition::durationTicks),
            IntProvider.NON_NEGATIVE_CODEC.fieldOf("warning_lead_ticks").forGetter(DisasterDefinition::warningLeadTicks),
            Codec.FLOAT.optionalFieldOf("weight", 1.0F).forGetter(DisasterDefinition::weight),
            Codec.FLOAT.optionalFieldOf("min_interval_days", 2.0F).forGetter(DisasterDefinition::minIntervalDays),
            DisasterEffect.CODEC.listOf().fieldOf("effects").forGetter(DisasterDefinition::effects),
            ResourceLocation.CODEC.optionalFieldOf("sky_effect").forGetter(DisasterDefinition::skyEffect),
            ResourceKey.codec(Registries.SOUND_EVENT).optionalFieldOf("ambience").forGetter(DisasterDefinition::ambience)
    ).apply(instance, DisasterDefinition::new));

    /**
     * Lightweight client-synced codec carrying visual, audio, severity, and effect metadata without
     * requiring server-only tag lookups on the client.
     */
    public static final Codec<DisasterDefinition> NETWORK_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DisasterSeverity.CODEC.fieldOf("severity").forGetter(DisasterDefinition::severity),
            DisasterEffect.CODEC.listOf().fieldOf("effects").forGetter(DisasterDefinition::effects),
            ResourceLocation.CODEC.optionalFieldOf("sky_effect").forGetter(DisasterDefinition::skyEffect),
            ResourceKey.codec(Registries.SOUND_EVENT).optionalFieldOf("ambience").forGetter(DisasterDefinition::ambience)
    ).apply(instance, (severity, effects, skyEffect, ambience) -> new DisasterDefinition(
            HolderSet.empty(),
            Optional.empty(),
            severity,
            ConstantInt.of(1),
            ConstantInt.of(0),
            0.0F,
            0.0F,
            effects,
            skyEffect,
            ambience
    )));
}
