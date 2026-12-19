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

import dev.galacticraft.api.APIConstants;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.ApiStatus;

/**
 * Canonical {@link CelestialBody} and {@link DimensionType} tag keys used by planetary disasters.
 * Addon planets and custom datapacks classify new worlds solely by adding entries to these tags.
 */
@ApiStatus.Experimental
public final class DisasterTargetTags {
    private DisasterTargetTags() {
    }

    public static final TagKey<CelestialBody<?, ?>> AIRLESS = bodyTag("environment/airless");
    public static final TagKey<CelestialBody<?, ?>> DUSTY_ATMOSPHERE = bodyTag("environment/dusty_atmosphere");
    public static final TagKey<CelestialBody<?, ?>> COLD_BODY = bodyTag("environment/cold_body");
    public static final TagKey<CelestialBody<?, ?>> HOT_BODY = bodyTag("environment/hot_body");
    public static final TagKey<CelestialBody<?, ?>> CORROSIVE_ATMOSPHERE = bodyTag("environment/corrosive_atmosphere");
    public static final TagKey<CelestialBody<?, ?>> TECTONIC_ACTIVE = bodyTag("environment/tectonic_active");
    public static final TagKey<CelestialBody<?, ?>> VOLCANIC_BODY = bodyTag("environment/volcanic_body");
    public static final TagKey<CelestialBody<?, ?>> CRYOVOLCANIC_BODY = bodyTag("environment/cryovolcanic_body");
    public static final TagKey<CelestialBody<?, ?>> GAS_GIANT = bodyTag("environment/gas_giant");
    public static final TagKey<CelestialBody<?, ?>> INNER_SYSTEM = bodyTag("environment/inner_system");
    public static final TagKey<CelestialBody<?, ?>> JOVIAN_RADIATION = bodyTag("environment/jovian_radiation");
    public static final TagKey<CelestialBody<?, ?>> ANY_PLANETARY = bodyTag("environment/any_planetary");

    public static final TagKey<DimensionType> ORBITAL_STATION = TagKey.create(
            Registries.DIMENSION_TYPE,
            APIConstants.id("disaster_targets/orbital_station")
    );

    private static TagKey<CelestialBody<?, ?>> bodyTag(String path) {
        return TagKey.create(AddonRegistries.CELESTIAL_BODY, APIConstants.id(path));
    }
}
