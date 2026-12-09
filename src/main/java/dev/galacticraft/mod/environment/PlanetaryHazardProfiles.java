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

package dev.galacticraft.mod.environment;

import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.events.GCGasGiantAtmosphereHandler;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * NASA/JPL-calibrated astrophysical hazard profiles covering Earth, Orbital Space Stations,
 * and all 20 non-Earth Solar System bodies (with altitude stratification for Venus and Gas/Ice Giants).
 */
public final class PlanetaryHazardProfiles {
    public static final double VENUS_CLOUD_LAYER_Y = 200.0D;
    public static final double GAS_GIANT_RAD_ATTENUATION_Y = 60.0D;

    public record Profile(
            float dayTempC,
            float nightTempC,
            float basePressureAtm,
            float baseRadMSvH,
            float shadeRadMSvH,
            boolean venusStratified,
            boolean gasGiantStratified,
            boolean volcanicHotspots,
            boolean safeByDefault
    ) {
    }

    public static final Profile EARTH = new Profile(21.0F, 15.0F, 1.00F, 0.00F, 0.00F, false, false, false, true);
    public static final Profile SPACE_STATION = new Profile(120.0F, -150.0F, 0.00F, 0.05F, 0.02F, false, false, false, false);
    public static final Profile MOON = new Profile(105.0F, -180.0F, 0.00F, 0.06F, 0.02F, false, false, false, false);
    public static final Profile MARS = new Profile(20.0F, -100.0F, 0.006F, 0.04F, 0.015F, false, false, false, false);
    public static final Profile PHOBOS = new Profile(-4.0F, -112.0F, 0.00F, 0.06F, 0.02F, false, false, false, false);
    public static final Profile DEIMOS = new Profile(-4.0F, -112.0F, 0.00F, 0.06F, 0.02F, false, false, false, false);
    public static final Profile ASTEROID = new Profile(-2.0F, -180.0F, 0.00F, 0.08F, 0.025F, false, false, false, false);
    public static final Profile MERCURY = new Profile(430.0F, -180.0F, 0.00F, 0.35F, 0.04F, false, false, false, false);
    public static final Profile VENUS = new Profile(464.0F, 464.0F, 92.00F, 0.00F, 0.00F, true, false, true, false);
    public static final Profile JUPITER = new Profile(-105.0F, -120.0F, 12.00F, 25.00F, 25.00F, false, true, false, false);
    public static final Profile IO = new Profile(-130.0F, -163.0F, 0.00F, 500.00F, 500.00F, false, false, true, false);
    public static final Profile EUROPA = new Profile(-160.0F, -220.0F, 0.00F, 225.00F, 225.00F, false, false, false, false);
    public static final Profile GANYMEDE = new Profile(-113.0F, -193.0F, 0.00F, 3.50F, 3.50F, false, false, false, false);
    public static final Profile CALLISTO = new Profile(-108.0F, -193.0F, 0.00F, 0.01F, 0.01F, false, false, false, false);
    public static final Profile SATURN = new Profile(-135.0F, -150.0F, 8.50F, 1.20F, 1.20F, false, true, false, false);
    public static final Profile TITAN = new Profile(-179.0F, -180.0F, 1.45F, 0.00F, 0.00F, false, false, false, false);
    public static final Profile ENCELADUS = new Profile(-198.0F, -201.0F, 0.00F, 0.15F, 0.15F, false, false, false, false);
    public static final Profile URANUS = new Profile(-190.0F, -224.0F, 5.00F, 0.80F, 0.80F, false, true, false, false);
    public static final Profile TITANIA = new Profile(-184.0F, -213.0F, 0.00F, 0.06F, 0.06F, false, false, false, false);
    public static final Profile OBERON = new Profile(-184.0F, -213.0F, 0.00F, 0.06F, 0.06F, false, false, false, false);
    public static final Profile NEPTUNE = new Profile(-198.0F, -215.0F, 7.50F, 0.70F, 0.70F, false, true, false, false);
    public static final Profile TRITON = new Profile(-235.0F, -238.0F, 0.000014F, 0.07F, 0.07F, false, false, false, false);

    private static final Map<ResourceKey<Level>, Profile> BY_DIMENSION = Map.ofEntries(
            Map.entry(Level.OVERWORLD, EARTH),
            Map.entry(GCDimensions.MOON, MOON),
            Map.entry(GCDimensions.MARS, MARS),
            Map.entry(GCDimensions.PHOBOS, PHOBOS),
            Map.entry(GCDimensions.DEIMOS, DEIMOS),
            Map.entry(GCDimensions.ASTEROID, ASTEROID),
            Map.entry(GCDimensions.MERCURY, MERCURY),
            Map.entry(GCDimensions.VENUS, VENUS),
            Map.entry(GCDimensions.JUPITER, JUPITER),
            Map.entry(GCDimensions.IO, IO),
            Map.entry(GCDimensions.EUROPA, EUROPA),
            Map.entry(GCDimensions.GANYMEDE, GANYMEDE),
            Map.entry(GCDimensions.CALLISTO, CALLISTO),
            Map.entry(GCDimensions.SATURN, SATURN),
            Map.entry(GCDimensions.TITAN, TITAN),
            Map.entry(GCDimensions.ENCELADUS, ENCELADUS),
            Map.entry(GCDimensions.URANUS, URANUS),
            Map.entry(GCDimensions.TITANIA, TITANIA),
            Map.entry(GCDimensions.OBERON, OBERON),
            Map.entry(GCDimensions.NEPTUNE, NEPTUNE),
            Map.entry(GCDimensions.TRITON, TRITON)
    );

    private PlanetaryHazardProfiles() {
    }

    public static @NotNull Profile resolve(@NotNull ResourceKey<Level> dimension, @Nullable Holder<CelestialBody<?, ?>> bodyHolder) {
        Profile known = BY_DIMENSION.get(dimension);
        if (known != null) {
            return known;
        }
        if (bodyHolder != null) {
            CelestialBody<?, ?> body = bodyHolder.value();
            if (body.isSatellite()) {
                return SPACE_STATION;
            }
            if (body.atmosphere().breathable()) {
                return EARTH;
            }
            float temp = (float) body.atmosphere().temperature();
            float pressure = Math.max(0.0F, body.atmosphere().pressure());
            return new Profile(temp, temp - 40.0F, pressure, 0.05F, 0.02F, false, false, false, false);
        }
        return EARTH;
    }

    /**
     * Computes ambient temperature, atmospheric pressure, and radiation rate at a specific
     * world coordinate, solar illumination phase, sky-cover shielding, and volcanic hotspot intensity.
     *
     * @param dimension      dimension key
     * @param bodyHolder     optional celestial body metadata (for orbital stations and addon planets)
     * @param y              world altitude
     * @param dayFactor      solar phase in {@code [0.0, 1.0]} ({@code 1.0} = noon, {@code 0.0} = midnight)
     * @param canSeeSky      whether the position has unobstructed sky access
     * @param skyCoverFactor roof/rock shielding multiplier ({@code 1.0} open sky, {@code 0.15} roof, {@code 0.05} deep cavern)
     * @param hotspotFactor  normalized local volcanic/geothermal intensity in {@code [0.0, 1.0]}
     */
    public static @NotNull EnvironmentSnapshot sample(
            @NotNull ResourceKey<Level> dimension,
            @Nullable Holder<CelestialBody<?, ?>> bodyHolder,
            double y,
            float dayFactor,
            boolean canSeeSky,
            float skyCoverFactor,
            float hotspotFactor
    ) {
        Profile profile = resolve(dimension, bodyHolder);
        float clampedDay = Mth.clamp(dayFactor, 0.0F, 1.0F);
        float clampedCover = Mth.clamp(skyCoverFactor, 0.05F, 1.0F);
        float clampedHotspot = Mth.clamp(hotspotFactor, 0.0F, 1.0F);

        float ambientTempC;
        float pressureAtm;
        float radMSvH;

        if (profile.venusStratified()) {
            if (y >= VENUS_CLOUD_LAYER_Y) {
                // Geoffrey Landis habitable cloud deck: 30..35 C, 1.00 atm, 0.02 mSv/h
                ambientTempC = Mth.lerp(clampedDay, 30.0F, 35.0F);
                pressureAtm = 1.00F;
                radMSvH = 0.02F * clampedCover;
            } else {
                // Crushing supercritical surface: 464 C (up to 550 C on hotspots), 92.00 atm, CO2-shielded 0.00 mSv/h
                ambientTempC = 464.0F + clampedHotspot * 86.0F;
                pressureAtm = 92.00F;
                radMSvH = 0.00F;
            }
        } else if (profile.gasGiantStratified()) {
            ambientTempC = Mth.lerp(clampedDay, profile.nightTempC(), profile.dayTempC());
            pressureAtm = (float) GCGasGiantAtmosphereHandler.computePressureBar(dimension, y);
            // Deep atmospheric column attenuates magnetospheric radiation below Y=60
            float depthAttenuation = y < GAS_GIANT_RAD_ATTENUATION_Y
                    ? Mth.clamp((float) ((y + 64.0D) / (GAS_GIANT_RAD_ATTENUATION_Y + 64.0D)), 0.10F, 1.0F)
                    : 1.0F;
            radMSvH = profile.baseRadMSvH() * depthAttenuation * clampedCover;
        } else {
            // Airless bodies (< 0.01 atm) have zero convective heat retention:
            // direct sunlight snaps sharply to full sunlit temperature, while any shadow or night drops instantly to cryogenic nightTempC.
            float effectiveSolar;
            if (profile.basePressureAtm() < 0.01F) {
                if (!canSeeSky || clampedDay <= 0.08F) {
                    effectiveSolar = 0.0F;
                } else {
                    effectiveSolar = Mth.clamp((clampedDay - 0.08F) / 0.22F, 0.0F, 1.0F);
                }
            } else {
                effectiveSolar = canSeeSky ? clampedDay : (profile.basePressureAtm() < 0.25F ? clampedDay * 0.15F : clampedDay * 0.65F);
            }
            ambientTempC = Mth.lerp(effectiveSolar, profile.nightTempC(), profile.dayTempC());
            if (profile.volcanicHotspots() && clampedHotspot > 0.0F) {
                // Io active volcanic plumes / lava fields can reach +600 C locally
                ambientTempC = Mth.lerp(clampedHotspot, ambientTempC, 600.0F);
            }
            pressureAtm = profile.basePressureAtm();
            float rawRad = canSeeSky ? profile.baseRadMSvH() : profile.shadeRadMSvH();
            radMSvH = rawRad * clampedCover;
        }

        boolean vacuum = pressureAtm < EnvironmentSnapshot.VACUUM_THRESHOLD_ATM;
        boolean hyperbaric = pressureAtm > EnvironmentSnapshot.HYPERBARIC_THRESHOLD_ATM;
        return new EnvironmentSnapshot(
                ambientTempC,
                pressureAtm,
                Math.max(0.0F, radMSvH),
                false,
                vacuum,
                hyperbaric,
                !canSeeSky,
                clampedCover
        );
    }

    /**
     * Converts Minecraft daytime ticks into a smooth solar illumination factor in {@code [0.0, 1.0]}
     * ({@code 1.0} at solar noon {@code 6000}, {@code 0.0} at midnight {@code 18000}).
     */
    public static float computeDayFactor(long dayTime) {
        long cycle = Math.floorMod(dayTime, 24000L);
        double angle = (cycle / 24000.0D) * (Math.PI * 2.0D);
        // sin(angle) is +1 at 6000 (noon), 0 at 0/12000 (dawn/dusk), -1 at 18000 (midnight)
        return (float) Mth.clamp((Math.sin(angle) + 1.0D) * 0.5D, 0.0D, 1.0D);
    }

    /**
     * Converts Minecraft's planetary sun angle ({@code level.getSunAngle(1.0F)}, where {@code 0} is solar noon
     * and {@code PI} is midnight) into a smooth solar illumination factor in {@code [0.0, 1.0]},
     * keeping ambient temperature locked 1:1 with the visible Sun and Solar Panel generation on every body.
     */
    public static float computeDayFactorFromSunAngle(float sunAngleRad) {
        return (float) Mth.clamp((Math.cos(sunAngleRad) + 1.0D) * 0.5D, 0.0D, 1.0D);
    }
}
