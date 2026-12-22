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
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests covering C2 disaster codecs, dispatch serialization, deterministic storyteller RNG,
 * saved-data persistence, and deterministic protection profile invariants.
 */
class DisasterCodecAndStorytellerTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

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
        assertEquals("terrain_and_glass", DisasterBlockDamageMode.TERRAIN_AND_GLASS.getSerializedName());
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
        // Start of warning: subtle quadratic precursor ramp (0.02..0.18)
        assertTrue(inst.computeIntensity() > 0.0F && inst.computeIntensity() <= 0.20F);
        inst.warningTicksRemaining = 10;
        assertTrue(inst.computeIntensity() > 0.12F && inst.computeIntensity() <= 0.20F);

        // Active ramp-in -> plateau -> fade-out
        inst.phase = DisasterPhase.ACTIVE;
        inst.activeTicksRemaining = 1000;
        float startActive = inst.computeIntensity();
        assertTrue(startActive >= 0.17F && startActive <= 0.26F);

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

    @Test
    void intensityCategoriesAndMeteorResistanceMathScaleRealistically() {
        assertEquals(DisasterIntensityCategory.CAT_I, DisasterIntensityCategory.fromScale(0.65F));
        assertEquals(DisasterIntensityCategory.CAT_II, DisasterIntensityCategory.fromScale(1.00F));
        assertEquals(DisasterIntensityCategory.CAT_III, DisasterIntensityCategory.fromScale(1.25F));
        assertEquals(DisasterIntensityCategory.CAT_IV, DisasterIntensityCategory.fromScale(1.55F));

        // Blast resistance attenuation: size 1 shatters soft regolith (0.5) & glass (0.3), stops at stone/moon rock (6.0)
        float p1Center = DisasterWaveMath.computeMeteorLocalPressure(1, 0.0F, 0.5F);
        assertTrue(p1Center > 2.0F && p1Center < 4.0F, "Size 1 center pressure expected 2..4, got " + p1Center);
        float p4Center = DisasterWaveMath.computeMeteorLocalPressure(4, 0.0F, 0.5F);
        float p4Rim = DisasterWaveMath.computeMeteorLocalPressure(4, 0.98F, 0.5F);
        assertTrue(p4Center > 12.0F && p4Rim < 4.0F, "Size 4 pressure must decay strongly toward crater rim");
        assertTrue(DisasterWaveMath.computeMeteorCraterRadius(7) > DisasterWaveMath.computeMeteorCraterRadius(1));

        // CAT I never spawns colossal size 6..7 meteors; CAT IV unlocks them across samples
        RandomSource rng = RandomSource.create(20260420L);
        int maxCat1 = 0;
        int maxCat4 = 0;
        for (int i = 0; i < 200; i++) {
            maxCat1 = Math.max(maxCat1, DisasterWaveMath.rollMeteorSize(rng, 0.65F, 7));
            maxCat4 = Math.max(maxCat4, DisasterWaveMath.rollMeteorSize(rng, 1.55F, 7));
        }
        assertTrue(maxCat1 <= 3, "CAT I meteor sizes must stay <= 3, got " + maxCat1);
        assertTrue(maxCat4 >= 6, "CAT IV meteor shower must unlock colossal size 6..7 impactors, got max=" + maxCat4);

        // NBT intensityScale round-trip + backward-compatible fallback to 1.0F
        var inst = new PlanetaryDisasterSavedData.ActiveDisasterInstance(
                GCDisasters.DUST_ELECTROSTATIC_STORM.location(),
                DisasterSeverity.HIGH,
                DisasterPhase.ACTIVE,
                0, 0, 1000, 1000, true, 777L, 1.48F
        );
        CompoundTag saved = inst.save();
        var reloaded = PlanetaryDisasterSavedData.ActiveDisasterInstance.load(saved);
        assertNotNull(reloaded);
        assertEquals(1.48F, reloaded.intensityScale, 0.001F);
        saved.remove("intensityScale");
        var legacy = PlanetaryDisasterSavedData.ActiveDisasterInstance.load(saved);
        assertNotNull(legacy);
        assertEquals(1.0F, legacy.intensityScale, 0.001F);

        // Shared seismic wave math: P-wave arrival (< S-wave mainshock) & 20 Hz wind carry physics
        assertTrue(DisasterWaveMath.computeSeismicWaveEnvelope(30, 1.0F) > 0.30F);
        assertTrue(DisasterWaveMath.computeSeismicWaveEnvelope(30, 1.55F) > 0.55F);
        assertTrue(DisasterWaveMath.computeGustFactor(100L) >= 0.50F && DisasterWaveMath.computeGustFactor(100L) <= 1.50F);
        double windCat1 = DisasterWaveMath.computeWindCarryAccel(0.65F, 1.1F, false, false, true);
        double windCat4 = DisasterWaveMath.computeWindCarryAccel(1.55F, 1.25F, false, false, true);
        double windCat4Crouch = DisasterWaveMath.computeWindCarryAccel(1.55F, 1.25F, true, false, true);
        double windCat4Wall = DisasterWaveMath.computeWindCarryAccel(1.55F, 1.25F, false, true, true);
        assertTrue(windCat4 > windCat1 * 4.0D, "CAT IV wind carry must strongly exceed CAT I breeze");
        assertTrue(windCat4Crouch < windCat4 * 0.5D, "Crouching must strongly reduce wind carry");
        assertTrue(windCat4Wall < windCat4 * 0.3D, "Upwind windbreak must strongly shield against wind carry");
    }

    @Test
    void testSnowSublimationRatePhysics() {
        float activeCryo = PlanetaryDisasterManager.computeSnowSublimationRate(20.0F, 0.01F, 1.0F, true);
        float icyWorld = PlanetaryDisasterManager.computeSnowSublimationRate(-160.0F, 0.0001F, 1.0F, false);
        float marsNight = PlanetaryDisasterManager.computeSnowSublimationRate(-75.0F, 0.007F, 0.0F, false);
        float marsMorning = PlanetaryDisasterManager.computeSnowSublimationRate(-18.0F, 0.007F, 0.65F, false);
        float marsMidday = PlanetaryDisasterManager.computeSnowSublimationRate(20.0F, 0.01F, 1.0F, false);

        assertEquals(0.0F, activeCryo, 1.0E-5F, "Snow must not sublimate during an active cryogenic cold wave");
        assertEquals(0.0F, icyWorld, 1.0E-5F, "Permanently frozen icy worlds (-160 C) must keep their snow");
        assertEquals(0.0F, marsNight, 1.0E-5F, "Freezing Martian night (-75 C) must not sublimate snow");
        assertTrue(marsMorning > 0.05F, "Sunlit thin-atmosphere Mars morning must begin sublimating frost");
        assertTrue(marsMidday > marsMorning, "Warm Martian midday (+20 C) must sublimate snow faster than cold morning");
    }

    @Test
    void testOrganicStormEvolutionAndContinuousCurves() {
        RandomSource rng = RandomSource.create(20261221L);

        // 1. Natural storms ALWAYS start strictly in CAT I & clampScale rejects NaN
        assertEquals(1.0F, DisasterIntensityCategory.clampScale(Float.NaN), 1.0E-5F);
        for (int i = 0; i < 100; i++) {
            float init = DisasterIntensityCategory.rollInitialCatIScale(rng);
            assertEquals(DisasterIntensityCategory.CAT_I, DisasterIntensityCategory.fromScale(init),
                    "Natural storm onset must always start in CAT I, got " + init);
            assertTrue(init >= 0.56F && init <= 0.701F);
        }

        // 2. Markov evolution steps at most 1 tier per roll, can escalate to CAT IV, can fizzle at CAT I, and subsides monotonically
        boolean reachedCat4 = false;
        boolean fizzledAtCat1 = false;
        for (int trial = 0; trial < 80; trial++) {
            float scale = DisasterIntensityCategory.rollInitialCatIScale(rng);
            boolean subsiding = false;
            for (int step = 0; step < 12; step++) {
                int beforeTier = DisasterIntensityCategory.fromScale(scale).tier();
                var res = DisasterWaveMath.rollNextStormEvolution(rng, scale, subsiding, 1.0F);
                int afterTier = DisasterIntensityCategory.fromScale(res.nextTargetScale()).tier();
                assertTrue(Math.abs(afterTier - beforeTier) <= 1,
                        "Storm must never jump more than 1 category per evolution step: " + beforeTier + " -> " + afterTier);
                if (subsiding) {
                    assertTrue(res.subsiding(), "Subsiding storm must stay subsiding");
                    assertTrue(afterTier <= beforeTier, "Subsiding storm must never re-escalate");
                }
                scale = res.nextTargetScale();
                subsiding = res.subsiding();
                if (afterTier == 4) {
                    reachedCat4 = true;
                }
                if (beforeTier == 1 && res.dissipateSoon()) {
                    fizzledAtCat1 = true;
                    break;
                }
            }
        }
        assertTrue(reachedCat4, "Organic evolution must be able to escalate storms up to CAT IV");
        assertTrue(fizzledAtCat1, "Weak CAT I storms must be able to fizzle out naturally");

        // 3. Seismic wave envelope peaks strictly increase CAT I < CAT II < CAT III < CAT IV (no CAT III==IV flat clipping)
        float maxCat1 = 0.0F, maxCat2 = 0.0F, maxCat3 = 0.0F, maxCat4 = 0.0F;
        for (int t = 60; t < 500; t += 2) {
            maxCat1 = Math.max(maxCat1, DisasterWaveMath.computeSeismicWaveEnvelope(t, 0.60F));
            maxCat2 = Math.max(maxCat2, DisasterWaveMath.computeSeismicWaveEnvelope(t, 1.00F));
            maxCat3 = Math.max(maxCat3, DisasterWaveMath.computeSeismicWaveEnvelope(t, 1.25F));
            maxCat4 = Math.max(maxCat4, DisasterWaveMath.computeSeismicWaveEnvelope(t, 1.65F));
        }
        assertTrue(maxCat1 < maxCat2 && maxCat2 < maxCat3 && maxCat3 < maxCat4 - 0.10F,
                "Seismic peak envelope must scale strictly across CAT I..IV: "
                        + maxCat1 + ", " + maxCat2 + ", " + maxCat3 + ", " + maxCat4);

        // 4. Wind carry acceleration is smooth across category thresholds, carries strongly in CAT III/IV, and lifts players into flight in CAT IV
        for (float boundary : new float[]{0.78F, 1.08F, 1.38F}) {
            double below = DisasterWaveMath.computeWindCarryAccel(boundary - 0.005F, 1.15F, false, false, true);
            double above = DisasterWaveMath.computeWindCarryAccel(boundary + 0.005F, 1.15F, false, false, true);
            assertTrue(Math.abs(above - below) / Math.max(1.0E-4D, below) < 0.08D,
                    "Wind carry must be continuous across threshold " + boundary + ": " + below + " vs " + above);
        }
        double cat3Carry = DisasterWaveMath.computeWindCarryAccel(1.25F, 1.15F, false, false, true);
        double cat4Carry = DisasterWaveMath.computeWindCarryAccel(1.60F, 1.25F, false, false, true);
        assertTrue(cat3Carry >= 0.095D, "CAT III wind must strongly carry unbraced players, got " + cat3Carry);
        assertTrue(cat4Carry >= 0.22D, "CAT IV wind must violently sweep unbraced players, got " + cat4Carry);

        double cat2Lift = DisasterWaveMath.computeWindLift(1.00F, 1.35F, false, false, true, 0.0D, 0.38F);
        double cat4Launch = DisasterWaveMath.computeWindLift(1.60F, 1.30F, false, false, true, 0.0D, 0.38F);
        double cat4AirSustain = DisasterWaveMath.computeWindLift(1.60F, 1.30F, false, false, false, 4.0D, 0.38F);
        double cat4CrouchLift = DisasterWaveMath.computeWindLift(1.60F, 1.30F, true, false, true, 0.0D, 0.38F);
        double cat4HighCeiling = DisasterWaveMath.computeWindLift(1.60F, 1.30F, false, false, false, 16.0D, 0.38F);
        assertEquals(0.0D, cat2Lift, 1.0E-6D, "CAT II must not launch players airborne");
        assertTrue(cat4Launch >= 0.20D, "CAT IV gust must launch unbraced outdoor player into flight, got " + cat4Launch);
        assertTrue(cat4AirSustain > 0.02D, "CAT IV gust must sustain airborne flight turbulence, got " + cat4AirSustain);
        assertEquals(0.0D, cat4CrouchLift, 1.0E-6D, "Crouching must cancel CAT IV aerodynamic lift");
        assertEquals(0.0D, cat4HighCeiling, 1.0E-6D, "Altitude ceiling must prevent launching players into space");

        // 5. NBT round-trip for new evolution fields + legacy NBT backward compatibility
        var inst = new PlanetaryDisasterSavedData.ActiveDisasterInstance(
                GCDisasters.DUST_ELECTROSTATIC_STORM.location(),
                DisasterSeverity.HIGH,
                DisasterPhase.ACTIVE,
                0, 400, 1200, 2400, false, 424242L, 0.64F, true
        );
        inst.targetIntensityScale = 1.22F;
        inst.subsiding = true;
        inst.nextEvolutionTick = 777;
        var tag = inst.save();
        var loaded = PlanetaryDisasterSavedData.ActiveDisasterInstance.load(tag);
        assertNotNull(loaded);
        assertTrue(loaded.dynamicEvolution);
        assertTrue(loaded.subsiding);
        assertEquals(1.22F, loaded.targetIntensityScale, 1.0E-4F);
        assertEquals(777, loaded.nextEvolutionTick);

        tag.remove("targetScale");
        tag.remove("dynEvo");
        tag.remove("subsiding");
        tag.remove("nextEvoTick");
        var legacy = PlanetaryDisasterSavedData.ActiveDisasterInstance.load(tag);
        assertNotNull(legacy);
        assertTrue(legacy.dynamicEvolution, "Legacy natural storm should default dynamicEvolution=true");
        assertEquals(legacy.intensityScale, legacy.targetIntensityScale, 1.0E-4F);
    }
}
