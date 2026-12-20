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

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import dev.galacticraft.api.disaster.CoreDisasterEffects;
import dev.galacticraft.api.disaster.DisasterBlockDamageMode;
import dev.galacticraft.api.disaster.DisasterDefinition;
import dev.galacticraft.api.disaster.DisasterEffect;
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.disaster.DisasterSeverity;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.mod.Constant;
import net.minecraft.core.HolderSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.valueproviders.ConstantInt;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests covering C2 disaster codecs, dispatch serialization, deterministic storyteller RNG,
 * saved-data persistence, and deterministic protection profile invariants.
 */
class DisasterCodecAndStorytellerTest {

    @Test
    void allThirteenCoreEffectsRoundTripThroughDispatchCodec() {
        CoreDisasterEffects.init();
        List<DisasterEffect> samples = List.of(
                new CoreDisasterEffects.SolarOutput(0.20F),
                new CoreDisasterEffects.PartWearRate(2.2F),
                new CoreDisasterEffects.RadiationDose(38.0F),
                new CoreDisasterEffects.ThermalLoad(2.5F),
                new CoreDisasterEffects.TemperatureOffset(-55.0F, true),
                new CoreDisasterEffects.EntityForce(-0.08F, 0.02F, 0.72F),
                new CoreDisasterEffects.BlockImpact("meteor", 70, 3),
                new CoreDisasterEffects.GroundShake(1.0F, 0.14F),
                new CoreDisasterEffects.GridSurge(800L, 2.5F),
                new CoreDisasterEffects.TelemetryBlackout(true, 1.35F),
                new CoreDisasterEffects.CollectorClog(0.35F),
                new CoreDisasterEffects.Corrosion(2.0F, 0.06F),
                new CoreDisasterEffects.Hook(Constant.id("habitat_bio_outbreak"), 1.0F)
        );
        assertEquals(13, samples.size());

        for (DisasterEffect effect : samples) {
            JsonElement encoded = DisasterEffect.CODEC.encodeStart(JsonOps.INSTANCE, effect).getOrThrow();
            DisasterEffect decoded = DisasterEffect.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
            assertEquals(effect, decoded, "Dispatch codec round-trip failed for " + effect.getClass().getSimpleName());
        }
    }

    @Test
    void networkCodecRoundTripsVisualsAndEffects() {
        CoreDisasterEffects.init();
        DisasterDefinition original = new DisasterDefinition(
                HolderSet.empty(),
                Optional.empty(),
                DisasterSeverity.EXTREME,
                ConstantInt.of(2400),
                ConstantInt.of(1200),
                1.2F,
                2.5F,
                List.of(
                        new CoreDisasterEffects.BlockImpact("meteor", 70, 3),
                        new CoreDisasterEffects.GroundShake(0.8F, 0.1F)
                ),
                Optional.of(GCDisasters.SKY_METEOR_SHOWER),
                Optional.empty()
        );

        JsonElement json = DisasterDefinition.NETWORK_CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
        DisasterDefinition decoded = DisasterDefinition.NETWORK_CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(DisasterSeverity.EXTREME, decoded.severity());
        assertEquals(original.effects(), decoded.effects());
        assertEquals(Optional.of(GCDisasters.SKY_METEOR_SHOWER), decoded.skyEffect());
    }

    @Test
    void disasterProfileAndEnumsAreValid() {
        assertNotNull(DisasterDamagePipeline.DISASTER_PROFILE.getId());
        assertNotNull(DisasterDamagePipeline.DISASTER_PROFILE.getName());
        assertEquals("glass_only", DisasterBlockDamageMode.GLASS_ONLY.getSerializedName());
        assertEquals(DisasterPhase.ACTIVE, DisasterPhase.byId(DisasterPhase.ACTIVE.id()));
        assertEquals(DisasterSeverity.EXTREME, DisasterSeverity.byId(DisasterSeverity.EXTREME.id()));

        DisasterSnapshot snap = new DisasterSnapshot(
                GCDisasters.METEOR_SHOWER.location(),
                DisasterSeverity.EXTREME,
                DisasterPhase.ACTIVE,
                500,
                2000,
                true
        );
        assertEquals(0.75F, snap.progress(), 0.001F);
    }

    @Test
    void savedDataDeterministicSeedAndInstanceRoundTrip() {
        CompoundTag root = new CompoundTag();
        root.putLong("firstLandingUtcTick", 12000L);
        root.putLong("lastDisasterEndUtcTick", 96000L);
        root.putLong("nextRollUtcTick", 96200L);
        root.putLong("rngSeed", 424242L);
        root.putBoolean("seedInitialized", true);
        root.putInt("recentCasualties", 2);
        root.putLong("casualtyDecayUtcTick", 150000L);

        PlanetaryDisasterSavedData loaded = PlanetaryDisasterSavedData.load(root, null);
        loaded.getInstances().add(new PlanetaryDisasterSavedData.ActiveDisasterInstance(
                GCDisasters.METEOR_SHOWER.location(),
                DisasterSeverity.EXTREME,
                DisasterPhase.ACTIVE,
                0,
                1200,
                1800,
                2400,
                true,
                99999L
        ));

        CompoundTag saved = loaded.save(new CompoundTag(), null);
        PlanetaryDisasterSavedData reloaded = PlanetaryDisasterSavedData.load(saved, null);

        assertEquals(12000L, reloaded.getFirstLandingUtcTick());
        assertEquals(2, reloaded.getRecentCasualties());
        assertEquals(1, reloaded.getInstances().size());
        assertEquals(GCDisasters.METEOR_SHOWER.location(), reloaded.getInstances().get(0).disasterId);
        assertEquals(1800, reloaded.getInstances().get(0).activeTicksRemaining);

        // Deterministic SplitMix64 sequence from identical seed
        loaded.setRngSeed(1337L);
        reloaded.setRngSeed(1337L);
        assertEquals(loaded.nextRandomLong(), reloaded.nextRandomLong());
        assertEquals(loaded.nextRandomDouble(), reloaded.nextRandomDouble(), 1.0E-12);
    }

    @Test
    void adaptiveIntensityRampSmoothlyTransitionsWarningToActiveToSubsiding() {
        var inst = new PlanetaryDisasterSavedData.ActiveDisasterInstance(
                GCDisasters.DUST_ELECTROSTATIC_STORM.location(),
                DisasterSeverity.HIGH,
                DisasterPhase.WARNING,
                200,
                200,
                1000,
                1000,
                true,
                1234L
        );
        // Start of warning: low ramp
        assertTrue(inst.computeIntensity() > 0.0F && inst.computeIntensity() <= 0.28F);
        inst.warningTicksRemaining = 10;
        assertTrue(inst.computeIntensity() > 0.20F && inst.computeIntensity() <= 0.28F);

        // Active ramp-in -> plateau -> fade-out
        inst.phase = DisasterPhase.ACTIVE;
        inst.activeTicksRemaining = 1000;
        float startActive = inst.computeIntensity();
        assertTrue(startActive >= 0.27F && startActive <= 0.35F);

        inst.activeTicksRemaining = 500;
        assertEquals(1.0F, inst.computeIntensity(), 0.001F);

        inst.activeTicksRemaining = 50;
        assertEquals(0.25F, inst.computeIntensity(), 0.01F);

        // Short duration (240t) uses adaptive rampTicks (80t) without overlap collapse
        var shortInst = new PlanetaryDisasterSavedData.ActiveDisasterInstance(
                GCDisasters.PLANETARY_QUAKE.location(),
                DisasterSeverity.EXTREME,
                DisasterPhase.ACTIVE,
                0,
                0,
                120,
                240,
                true,
                5678L
        );
        assertEquals(1.0F, shortInst.computeIntensity(), 0.001F);
    }
}
