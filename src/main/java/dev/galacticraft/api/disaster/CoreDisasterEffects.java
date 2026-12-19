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
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.galacticraft.api.APIConstants;
import dev.galacticraft.api.registry.BuiltInAddonRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Built-in core {@link DisasterEffect} implementations and their registered {@link DisasterEffectType} codecs.
 */
@ApiStatus.Experimental
public final class CoreDisasterEffects {
    private CoreDisasterEffects() {
    }

    public record SolarOutput(float multiplier) implements DisasterEffect {
        public static final MapCodec<SolarOutput> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("multiplier").forGetter(SolarOutput::multiplier)
        ).apply(i, SolarOutput::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return SOLAR_OUTPUT;
        }
    }

    public record PartWearRate(float multiplier) implements DisasterEffect {
        public static final MapCodec<PartWearRate> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("multiplier").forGetter(PartWearRate::multiplier)
        ).apply(i, PartWearRate::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return PART_WEAR_RATE;
        }
    }

    public record RadiationDose(float addedMSvPerHour) implements DisasterEffect {
        public static final MapCodec<RadiationDose> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("added_msv_per_hour").forGetter(RadiationDose::addedMSvPerHour)
        ).apply(i, RadiationDose::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return RADIATION_DOSE;
        }
    }

    public record ThermalLoad(float multiplier) implements DisasterEffect {
        public static final MapCodec<ThermalLoad> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("multiplier").forGetter(ThermalLoad::multiplier)
        ).apply(i, ThermalLoad::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return THERMAL_LOAD;
        }
    }

    public record TemperatureOffset(float deltaCelsius, boolean crackRegularGlass) implements DisasterEffect {
        public static final MapCodec<TemperatureOffset> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("delta_celsius").forGetter(TemperatureOffset::deltaCelsius),
                Codec.BOOL.optionalFieldOf("crack_regular_glass", false).forGetter(TemperatureOffset::crackRegularGlass)
        ).apply(i, TemperatureOffset::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return TEMPERATURE_OFFSET;
        }
    }

    public record EntityForce(float forceX, float forceZ, float maxSpeed) implements DisasterEffect {
        public static final MapCodec<EntityForce> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("force_x").forGetter(EntityForce::forceX),
                Codec.FLOAT.fieldOf("force_z").forGetter(EntityForce::forceZ),
                Codec.FLOAT.optionalFieldOf("max_speed", 0.55F).forGetter(EntityForce::maxSpeed)
        ).apply(i, EntityForce::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return ENTITY_FORCE;
        }
    }

    public record BlockImpact(String projectileKind, int intervalTicks, int maxSize) implements DisasterEffect {
        public static final MapCodec<BlockImpact> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("projectile_kind").forGetter(BlockImpact::projectileKind),
                Codec.INT.optionalFieldOf("interval_ticks", 80).forGetter(BlockImpact::intervalTicks),
                Codec.INT.optionalFieldOf("max_size", 3).forGetter(BlockImpact::maxSize)
        ).apply(i, BlockImpact::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return BLOCK_IMPACT;
        }
    }

    public record GroundShake(float intensity, float breachChancePerSecond) implements DisasterEffect {
        public static final MapCodec<GroundShake> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("intensity").forGetter(GroundShake::intensity),
                Codec.FLOAT.optionalFieldOf("breach_chance_per_second", 0.08F).forGetter(GroundShake::breachChancePerSecond)
        ).apply(i, GroundShake::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return GROUND_SHAKE;
        }
    }

    public record GridSurge(long drainPerPulse, float wearAmount) implements DisasterEffect {
        public static final MapCodec<GridSurge> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.LONG.fieldOf("drain_per_pulse").forGetter(GridSurge::drainPerPulse),
                Codec.FLOAT.optionalFieldOf("wear_amount", 2.0F).forGetter(GridSurge::wearAmount)
        ).apply(i, GridSurge::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return GRID_SURGE;
        }
    }

    public record TelemetryBlackout(boolean blocksLaunch, float scienceBonusMultiplier) implements DisasterEffect {
        public static final MapCodec<TelemetryBlackout> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.BOOL.optionalFieldOf("blocks_launch", false).forGetter(TelemetryBlackout::blocksLaunch),
                Codec.FLOAT.optionalFieldOf("science_bonus_multiplier", 1.0F).forGetter(TelemetryBlackout::scienceBonusMultiplier)
        ).apply(i, TelemetryBlackout::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return TELEMETRY_BLACKOUT;
        }
    }

    public record CollectorClog(float efficiencyMultiplier) implements DisasterEffect {
        public static final MapCodec<CollectorClog> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("efficiency_multiplier").forGetter(CollectorClog::efficiencyMultiplier)
        ).apply(i, CollectorClog::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return COLLECTOR_CLOG;
        }
    }

    public record Corrosion(float armorWearRate, float blockCorrosionChance) implements DisasterEffect {
        public static final MapCodec<Corrosion> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("armor_wear_rate").forGetter(Corrosion::armorWearRate),
                Codec.FLOAT.optionalFieldOf("block_corrosion_chance", 0.04F).forGetter(Corrosion::blockCorrosionChance)
        ).apply(i, Corrosion::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return CORROSION;
        }
    }

    public record Hook(ResourceLocation hookId, float intensity) implements DisasterEffect {
        public static final MapCodec<Hook> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceLocation.CODEC.fieldOf("hook_id").forGetter(Hook::hookId),
                Codec.FLOAT.optionalFieldOf("intensity", 1.0F).forGetter(Hook::intensity)
        ).apply(i, Hook::new));

        @Override
        public @NotNull DisasterEffectType<?> type() {
            return HOOK;
        }
    }

    public static final DisasterEffectType<SolarOutput> SOLAR_OUTPUT = register("solar_output", SolarOutput.CODEC);
    public static final DisasterEffectType<PartWearRate> PART_WEAR_RATE = register("part_wear_rate", PartWearRate.CODEC);
    public static final DisasterEffectType<RadiationDose> RADIATION_DOSE = register("radiation_dose", RadiationDose.CODEC);
    public static final DisasterEffectType<ThermalLoad> THERMAL_LOAD = register("thermal_load", ThermalLoad.CODEC);
    public static final DisasterEffectType<TemperatureOffset> TEMPERATURE_OFFSET = register("temperature_offset", TemperatureOffset.CODEC);
    public static final DisasterEffectType<EntityForce> ENTITY_FORCE = register("entity_force", EntityForce.CODEC);
    public static final DisasterEffectType<BlockImpact> BLOCK_IMPACT = register("block_impact", BlockImpact.CODEC);
    public static final DisasterEffectType<GroundShake> GROUND_SHAKE = register("ground_shake", GroundShake.CODEC);
    public static final DisasterEffectType<GridSurge> GRID_SURGE = register("grid_surge", GridSurge.CODEC);
    public static final DisasterEffectType<TelemetryBlackout> TELEMETRY_BLACKOUT = register("telemetry_blackout", TelemetryBlackout.CODEC);
    public static final DisasterEffectType<CollectorClog> COLLECTOR_CLOG = register("collector_clog", CollectorClog.CODEC);
    public static final DisasterEffectType<Corrosion> CORROSION = register("corrosion", Corrosion.CODEC);
    public static final DisasterEffectType<Hook> HOOK = register("hook", Hook.CODEC);

    private static <T extends DisasterEffect> DisasterEffectType<T> register(String name, MapCodec<T> codec) {
        return Registry.register(
                BuiltInAddonRegistries.DISASTER_EFFECT_TYPE,
                APIConstants.id(name),
                DisasterEffectType.simple(codec)
        );
    }

    /**
     * Triggers static initialization and registers all core effect types.
     */
    public static void init() {
        // Static initializers register all 13 built-in types.
    }
}
