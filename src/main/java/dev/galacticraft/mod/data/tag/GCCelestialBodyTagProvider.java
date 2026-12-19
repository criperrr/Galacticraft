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

package dev.galacticraft.mod.data.tag;

import dev.galacticraft.api.disaster.DisasterTargetTags;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.content.GCCelestialBodies;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

/**
 * DataGen provider generating {@link CelestialBody} environment tags for data-driven planetary disasters (ADR-004).
 */
public class GCCelestialBodyTagProvider extends FabricTagProvider<CelestialBody<?, ?>> {
    public GCCelestialBodyTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, AddonRegistries.CELESTIAL_BODY, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        this.tag(DisasterTargetTags.AIRLESS)
                .add(GCCelestialBodies.MOON)
                .add(GCCelestialBodies.MERCURY)
                .add(GCCelestialBodies.ASTEROID)
                .add(GCCelestialBodies.PHOBOS)
                .add(GCCelestialBodies.DEIMOS)
                .add(GCCelestialBodies.IO)
                .add(GCCelestialBodies.EUROPA)
                .add(GCCelestialBodies.GANYMEDE)
                .add(GCCelestialBodies.CALLISTO)
                .add(GCCelestialBodies.ENCELADUS)
                .add(GCCelestialBodies.TITANIA)
                .add(GCCelestialBodies.OBERON)
                .add(GCCelestialBodies.TRITON);

        this.tag(DisasterTargetTags.DUSTY_ATMOSPHERE)
                .add(GCCelestialBodies.MARS);

        this.tag(DisasterTargetTags.COLD_BODY)
                .add(GCCelestialBodies.MARS)
                .add(GCCelestialBodies.ASTEROID)
                .add(GCCelestialBodies.EUROPA)
                .add(GCCelestialBodies.GANYMEDE)
                .add(GCCelestialBodies.CALLISTO)
                .add(GCCelestialBodies.TITAN)
                .add(GCCelestialBodies.ENCELADUS)
                .add(GCCelestialBodies.URANUS)
                .add(GCCelestialBodies.TITANIA)
                .add(GCCelestialBodies.OBERON)
                .add(GCCelestialBodies.NEPTUNE)
                .add(GCCelestialBodies.TRITON);

        this.tag(DisasterTargetTags.HOT_BODY)
                .add(GCCelestialBodies.MERCURY)
                .add(GCCelestialBodies.VENUS)
                .add(GCCelestialBodies.IO);

        this.tag(DisasterTargetTags.CORROSIVE_ATMOSPHERE)
                .add(GCCelestialBodies.VENUS);

        this.tag(DisasterTargetTags.TECTONIC_ACTIVE)
                .add(GCCelestialBodies.MOON)
                .add(GCCelestialBodies.MARS)
                .add(GCCelestialBodies.VENUS)
                .add(GCCelestialBodies.IO)
                .add(GCCelestialBodies.EUROPA)
                .add(GCCelestialBodies.ENCELADUS)
                .add(GCCelestialBodies.TRITON);

        this.tag(DisasterTargetTags.VOLCANIC_BODY)
                .add(GCCelestialBodies.IO)
                .add(GCCelestialBodies.VENUS);

        this.tag(DisasterTargetTags.CRYOVOLCANIC_BODY)
                .add(GCCelestialBodies.EUROPA)
                .add(GCCelestialBodies.ENCELADUS)
                .add(GCCelestialBodies.TRITON);

        this.tag(DisasterTargetTags.GAS_GIANT)
                .add(GCCelestialBodies.JUPITER)
                .add(GCCelestialBodies.SATURN)
                .add(GCCelestialBodies.URANUS)
                .add(GCCelestialBodies.NEPTUNE);

        this.tag(DisasterTargetTags.INNER_SYSTEM)
                .add(GCCelestialBodies.MERCURY)
                .add(GCCelestialBodies.VENUS)
                .add(GCCelestialBodies.MOON)
                .add(GCCelestialBodies.MARS)
                .add(GCCelestialBodies.PHOBOS)
                .add(GCCelestialBodies.DEIMOS);

        this.tag(DisasterTargetTags.JOVIAN_RADIATION)
                .add(GCCelestialBodies.IO)
                .add(GCCelestialBodies.EUROPA)
                .add(GCCelestialBodies.JUPITER);

        this.tag(DisasterTargetTags.ANY_PLANETARY)
                .add(GCCelestialBodies.MOON)
                .add(GCCelestialBodies.MERCURY)
                .add(GCCelestialBodies.VENUS)
                .add(GCCelestialBodies.MARS)
                .add(GCCelestialBodies.ASTEROID)
                .add(GCCelestialBodies.JUPITER)
                .add(GCCelestialBodies.SATURN)
                .add(GCCelestialBodies.URANUS)
                .add(GCCelestialBodies.NEPTUNE)
                .add(GCCelestialBodies.PHOBOS)
                .add(GCCelestialBodies.DEIMOS)
                .add(GCCelestialBodies.IO)
                .add(GCCelestialBodies.EUROPA)
                .add(GCCelestialBodies.GANYMEDE)
                .add(GCCelestialBodies.CALLISTO)
                .add(GCCelestialBodies.TITAN)
                .add(GCCelestialBodies.ENCELADUS)
                .add(GCCelestialBodies.TITANIA)
                .add(GCCelestialBodies.OBERON)
                .add(GCCelestialBodies.TRITON);
    }
}
