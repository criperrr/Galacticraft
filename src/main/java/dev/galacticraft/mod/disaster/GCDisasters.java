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

package dev.galacticraft.mod.disaster;

import dev.galacticraft.api.disaster.CoreDisasterEffects;
import dev.galacticraft.api.disaster.DisasterDefinition;
import dev.galacticraft.api.disaster.DisasterSeverity;
import dev.galacticraft.api.disaster.DisasterTargetTags;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.Constant;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.UniformInt;

import java.util.List;
import java.util.Optional;

/**
 * Built-in catalog of all 14 data-driven Galacticraft 5 planetary and orbital disasters,
 * exported via {@code BootstrapDataProvider} into {@code data/galacticraft/galacticraft/disaster/*.json}.
 */
public final class GCDisasters {
    private GCDisasters() {
    }

    public static final ResourceKey<DisasterDefinition> DUST_ELECTROSTATIC_STORM = key("dust_electrostatic_storm");
    public static final ResourceKey<DisasterDefinition> METEOR_SHOWER = key("meteor_shower");
    public static final ResourceKey<DisasterDefinition> SOLAR_CME_STORM = key("solar_cme_storm");
    public static final ResourceKey<DisasterDefinition> CRYOGENIC_COLD_WAVE = key("cryogenic_cold_wave");
    public static final ResourceKey<DisasterDefinition> THERMAL_HEAT_WAVE = key("thermal_heat_wave");
    public static final ResourceKey<DisasterDefinition> ACID_RAIN_CORROSIVE_FOG = key("acid_rain_corrosive_fog");
    public static final ResourceKey<DisasterDefinition> PLANETARY_QUAKE = key("planetary_quake");
    public static final ResourceKey<DisasterDefinition> VOLCANIC_ERUPTION_ASH = key("volcanic_eruption_ash");
    public static final ResourceKey<DisasterDefinition> CRYO_GEYSER_RIFT = key("cryo_geyser_rift");
    public static final ResourceKey<DisasterDefinition> SUPERSONIC_WIND_LIGHTNING = key("supersonic_wind_lightning");
    public static final ResourceKey<DisasterDefinition> ORBITAL_DEBRIS_KESSLER = key("orbital_debris_kessler");
    public static final ResourceKey<DisasterDefinition> MAGNETOSPHERIC_RADIATION_SURGE = key("magnetospheric_radiation_surge");
    public static final ResourceKey<DisasterDefinition> EM_GRID_BLACKOUT = key("em_grid_blackout");
    public static final ResourceKey<DisasterDefinition> HABITAT_BIO_OUTBREAK = key("habitat_bio_outbreak");

    public static final ResourceLocation SKY_DUST_STORM = Constant.id("dust_storm");
    public static final ResourceLocation SKY_METEOR_SHOWER = Constant.id("meteor_shower");
    public static final ResourceLocation SKY_SOLAR_CME = Constant.id("solar_cme");
    public static final ResourceLocation SKY_CRYO_WAVE = Constant.id("cryo_wave");
    public static final ResourceLocation SKY_HEAT_WAVE = Constant.id("heat_wave");
    public static final ResourceLocation SKY_ACID_STORM = Constant.id("acid_storm");
    public static final ResourceLocation SKY_QUAKE = Constant.id("planetary_quake");
    public static final ResourceLocation SKY_VOLCANIC_ASH = Constant.id("volcanic_ash");
    public static final ResourceLocation SKY_WIND_LIGHTNING = Constant.id("wind_lightning");
    public static final ResourceLocation SKY_ORBITAL_DEBRIS = Constant.id("orbital_debris");
    public static final ResourceLocation SKY_RADIATION_SURGE = Constant.id("radiation_surge");
    public static final ResourceLocation SKY_EM_BLACKOUT = Constant.id("em_blackout");

    private static ResourceKey<DisasterDefinition> key(String name) {
        return ResourceKey.create(AddonRegistries.DISASTER, Constant.id(name));
    }

    public static void bootstrapRegistries(BootstrapContext<DisasterDefinition> context) {
        HolderGetter<CelestialBody<?, ?>> bodies = context.lookup(AddonRegistries.CELESTIAL_BODY);

        // 01. Mars Electrostatic Dust Storm
        context.register(DUST_ELECTROSTATIC_STORM, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.DUSTY_ATMOSPHERE),
                Optional.empty(),
                DisasterSeverity.HIGH,
                UniformInt.of(3600, 7200),
                UniformInt.of(1200, 2400),
                1.4F,
                2.0F,
                List.of(
                        new CoreDisasterEffects.SolarOutput(0.20F),
                        new CoreDisasterEffects.PartWearRate(2.2F),
                        new CoreDisasterEffects.CollectorClog(0.35F),
                        new CoreDisasterEffects.EntityForce(-0.025F, 0.015F, 0.35F)
                ),
                Optional.of(SKY_DUST_STORM),
                Optional.empty()
        ));

        // 02. Meteor Shower (airless bodies + orbital stations)
        context.register(METEOR_SHOWER, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.AIRLESS),
                Optional.of(DisasterTargetTags.ORBITAL_STATION),
                DisasterSeverity.EXTREME,
                UniformInt.of(2400, 4800),
                UniformInt.of(1200, 2000),
                1.2F,
                2.5F,
                List.of(
                        new CoreDisasterEffects.BlockImpact("meteor", 70, 3)
                ),
                Optional.of(SKY_METEOR_SHOWER),
                Optional.empty()
        ));

        // 03. Solar Coronal Mass Ejection (CME) Storm (inner system + orbital stations)
        context.register(SOLAR_CME_STORM, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.INNER_SYSTEM),
                Optional.of(DisasterTargetTags.ORBITAL_STATION),
                DisasterSeverity.EXTREME,
                UniformInt.of(2400, 5400),
                UniformInt.of(1600, 2800),
                1.0F,
                3.0F,
                List.of(
                        new CoreDisasterEffects.RadiationDose(38.0F),
                        new CoreDisasterEffects.TelemetryBlackout(false, 1.35F),
                        new CoreDisasterEffects.GridSurge(800L, 2.5F)
                ),
                Optional.of(SKY_SOLAR_CME),
                Optional.empty()
        ));

        // 04. Cryogenic Cold Wave (cold bodies)
        context.register(CRYOGENIC_COLD_WAVE, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.COLD_BODY),
                Optional.empty(),
                DisasterSeverity.HIGH,
                UniformInt.of(3600, 6600),
                UniformInt.of(1200, 2200),
                1.2F,
                2.0F,
                List.of(
                        new CoreDisasterEffects.ThermalLoad(2.5F),
                        new CoreDisasterEffects.TemperatureOffset(-55.0F, true)
                ),
                Optional.of(SKY_CRYO_WAVE),
                Optional.empty()
        ));

        // 05. Thermal Heat Wave (Mercury, Venus, Io)
        context.register(THERMAL_HEAT_WAVE, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.HOT_BODY),
                Optional.empty(),
                DisasterSeverity.HIGH,
                UniformInt.of(3000, 6000),
                UniformInt.of(1200, 2000),
                1.2F,
                2.0F,
                List.of(
                        new CoreDisasterEffects.PartWearRate(1.85F),
                        new CoreDisasterEffects.TemperatureOffset(65.0F, false)
                ),
                Optional.of(SKY_HEAT_WAVE),
                Optional.empty()
        ));

        // 06. Acid Rain & Corrosive Fog (Venus)
        context.register(ACID_RAIN_CORROSIVE_FOG, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.CORROSIVE_ATMOSPHERE),
                Optional.empty(),
                DisasterSeverity.EXTREME,
                UniformInt.of(3000, 6000),
                UniformInt.of(1200, 2000),
                1.3F,
                2.2F,
                List.of(
                        new CoreDisasterEffects.Corrosion(2.0F, 0.06F),
                        new CoreDisasterEffects.PartWearRate(2.4F)
                ),
                Optional.of(SKY_ACID_STORM),
                Optional.empty()
        ));

        // 07. Planetary Tectonic Quake
        context.register(PLANETARY_QUAKE, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.TECTONIC_ACTIVE),
                Optional.empty(),
                DisasterSeverity.EXTREME,
                UniformInt.of(1200, 2400),
                UniformInt.of(600, 1200),
                0.95F,
                2.8F,
                List.of(
                        new CoreDisasterEffects.GroundShake(1.0F, 0.14F)
                ),
                Optional.of(SKY_QUAKE),
                Optional.empty()
        ));

        // 08. Volcanic Eruption & Ashfall (Io, Venus)
        context.register(VOLCANIC_ERUPTION_ASH, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.VOLCANIC_BODY),
                Optional.empty(),
                DisasterSeverity.EXTREME,
                UniformInt.of(3000, 5400),
                UniformInt.of(1000, 1800),
                1.15F,
                2.5F,
                List.of(
                        new CoreDisasterEffects.BlockImpact("volcanic_ejecta", 90, 2),
                        new CoreDisasterEffects.CollectorClog(0.15F),
                        new CoreDisasterEffects.SolarOutput(0.0F)
                ),
                Optional.of(SKY_VOLCANIC_ASH),
                Optional.empty()
        ));

        // 09. Cryovolcanic Geyser Rift (Europa, Triton, Enceladus)
        context.register(CRYO_GEYSER_RIFT, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.CRYOVOLCANIC_BODY),
                Optional.empty(),
                DisasterSeverity.HIGH,
                UniformInt.of(1800, 3600),
                UniformInt.of(800, 1600),
                1.1F,
                2.2F,
                List.of(
                        new CoreDisasterEffects.GroundShake(0.65F, 0.08F),
                        new CoreDisasterEffects.TemperatureOffset(-45.0F, true)
                ),
                Optional.of(SKY_CRYO_WAVE),
                Optional.empty()
        ));

        // 10. Supersonic Wind & Lightning (Gas/Ice Giants)
        context.register(SUPERSONIC_WIND_LIGHTNING, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.GAS_GIANT),
                Optional.empty(),
                DisasterSeverity.EXTREME,
                UniformInt.of(2400, 4800),
                UniformInt.of(1000, 1800),
                1.35F,
                2.0F,
                List.of(
                        new CoreDisasterEffects.EntityForce(-0.08F, 0.02F, 0.72F),
                        new CoreDisasterEffects.BlockImpact("lightning", 80, 2)
                ),
                Optional.of(SKY_WIND_LIGHTNING),
                Optional.empty()
        ));

        // 11. Orbital Debris Kessler Cascade (Orbital Stations)
        context.register(ORBITAL_DEBRIS_KESSLER, new DisasterDefinition(
                HolderSet.empty(),
                Optional.of(DisasterTargetTags.ORBITAL_STATION),
                DisasterSeverity.EXTREME,
                UniformInt.of(2400, 4200),
                UniformInt.of(1200, 2000),
                1.25F,
                2.5F,
                List.of(
                        new CoreDisasterEffects.BlockImpact("orbital_debris", 75, 2),
                        new CoreDisasterEffects.TelemetryBlackout(true, 1.15F)
                ),
                Optional.of(SKY_ORBITAL_DEBRIS),
                Optional.empty()
        ));

        // 12. Magnetospheric Radiation Surge (Io, Europa, Jupiter)
        context.register(MAGNETOSPHERIC_RADIATION_SURGE, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.JOVIAN_RADIATION),
                Optional.empty(),
                DisasterSeverity.HIGH,
                UniformInt.of(2400, 4800),
                UniformInt.of(1200, 2000),
                1.25F,
                2.0F,
                List.of(
                        new CoreDisasterEffects.RadiationDose(75.0F),
                        new CoreDisasterEffects.PartWearRate(2.0F)
                ),
                Optional.of(SKY_RADIATION_SURGE),
                Optional.empty()
        ));

        // 13. Electromagnetic Grid Blackout (any planetary body or station)
        context.register(EM_GRID_BLACKOUT, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.ANY_PLANETARY),
                Optional.of(DisasterTargetTags.ORBITAL_STATION),
                DisasterSeverity.MODERATE,
                UniformInt.of(1800, 3600),
                UniformInt.of(800, 1600),
                0.75F,
                2.5F,
                List.of(
                        new CoreDisasterEffects.GridSurge(1200L, 1.5F)
                ),
                Optional.of(SKY_EM_BLACKOUT),
                Optional.empty()
        ));

        // 14. Habitat Bio Outbreak (extensibility hook for addons)
        context.register(HABITAT_BIO_OUTBREAK, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.ANY_PLANETARY),
                Optional.of(DisasterTargetTags.ORBITAL_STATION),
                DisasterSeverity.MODERATE,
                UniformInt.of(2400, 4800),
                UniformInt.of(1000, 1800),
                0.35F,
                4.0F,
                List.of(
                        new CoreDisasterEffects.Hook(Constant.id("habitat_bio_outbreak"), 1.0F)
                ),
                Optional.empty(),
                Optional.empty()
        ));
    }
}
