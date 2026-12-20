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
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.UniformInt;

import java.util.List;
import java.util.Optional;

/**
 * Built-in catalog of the 6 core Galacticraft 5 planetary disasters, exported via
 * {@code BootstrapDataProvider} into {@code data/galacticraft/galacticraft/disaster/*.json}.
 * <p>
 * The dynamic registry and all 13 {@link CoreDisasterEffects} types remain open so addons
 * and datapacks can add exotic planetary hazards without modifying core code.
 */
public final class GCDisasters {
    private GCDisasters() {
    }

    public static final ResourceKey<DisasterDefinition> DUST_ELECTROSTATIC_STORM = key("dust_electrostatic_storm");
    public static final ResourceKey<DisasterDefinition> METEOR_SHOWER = key("meteor_shower");
    public static final ResourceKey<DisasterDefinition> SOLAR_CME_STORM = key("solar_cme_storm");
    public static final ResourceKey<DisasterDefinition> CRYOGENIC_COLD_WAVE = key("cryogenic_cold_wave");
    public static final ResourceKey<DisasterDefinition> PLANETARY_QUAKE = key("planetary_quake");
    public static final ResourceKey<DisasterDefinition> ACID_RAIN_CORROSIVE_FOG = key("acid_rain_corrosive_fog");

    public static final ResourceLocation SKY_DUST_STORM = Constant.id("dust_storm");
    public static final ResourceLocation SKY_METEOR_SHOWER = Constant.id("meteor_shower");
    public static final ResourceLocation SKY_SOLAR_CME = Constant.id("solar_cme");
    public static final ResourceLocation SKY_CRYO_WAVE = Constant.id("cryo_wave");
    public static final ResourceLocation SKY_QUAKE = Constant.id("planetary_quake");
    public static final ResourceLocation SKY_ACID_STORM = Constant.id("acid_storm");

    private static ResourceKey<DisasterDefinition> key(String name) {
        return ResourceKey.create(AddonRegistries.DISASTER, Constant.id(name));
    }

    public static void bootstrapRegistries(BootstrapContext<DisasterDefinition> context) {
        HolderGetter<CelestialBody<?, ?>> bodies = context.lookup(AddonRegistries.CELESTIAL_BODY);

        // 01. Martian Electrostatic Dust Storm (NASA Perseverance / Opportunity calibrated)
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
                        new CoreDisasterEffects.EntityForce(-0.022F, 0.012F, 0.34F)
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
                        new CoreDisasterEffects.BlockImpact("meteor", 64, 7)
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
                        new CoreDisasterEffects.TemperatureOffset(-55.0F, true),
                        new CoreDisasterEffects.EntityForce(-0.018F, 0.010F, 0.30F)
                ),
                Optional.of(SKY_CRYO_WAVE),
                Optional.empty()
        ));

        // 05. Planetary Tectonic Quake (Moonquakes / Marsquakes — Apollo PSE & InSight SEIS)
        context.register(PLANETARY_QUAKE, new DisasterDefinition(
                bodies.getOrThrow(DisasterTargetTags.TECTONIC_ACTIVE),
                Optional.empty(),
                DisasterSeverity.EXTREME,
                UniformInt.of(1600, 2800),
                UniformInt.of(600, 1200),
                1.0F,
                2.5F,
                List.of(
                        new CoreDisasterEffects.GroundShake(1.0F, 0.12F)
                ),
                Optional.of(SKY_QUAKE),
                Optional.empty()
        ));

        // 06. Venus Sulfuric Acid Storm & Corrosive Fog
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
    }
}
