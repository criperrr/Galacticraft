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

package dev.galacticraft.mod.atmosphere;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import dev.galacticraft.api.atmosphere.AtmosphereState;
import dev.galacticraft.api.atmosphere.RoomSnapshot;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.environment.EnvironmentSubject;
import dev.galacticraft.api.research.ResearchContributions;
import dev.galacticraft.api.sound.GCSoundKeys;
import dev.galacticraft.api.time.UniversalClock;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure JUnit contract tests for PLAN_15 C1b public APIs (UniversalClock, ResearchContributions,
 * RoomSnapshot, EnvironmentSubject.Evaluation, and GCSoundKeys).
 */
class C1bApiContractsTest {
    @Test
    void researchBranchCodecPreservesBareAndNamespacedIds() {
        var bareDecoded = ResearchContributions.BRANCH_ID_CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("metallurgy_machines")).getOrThrow();
        assertEquals(ResourceLocation.fromNamespaceAndPath("galacticraft", "metallurgy_machines"), bareDecoded);
        var bareEncoded = ResearchContributions.BRANCH_ID_CODEC.encodeStart(JsonOps.INSTANCE, bareDecoded).getOrThrow();
        assertEquals("metallurgy_machines", bareEncoded.getAsString());

        var customDecoded = ResearchContributions.BRANCH_ID_CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("extraplanets:fusion")).getOrThrow();
        assertEquals(ResourceLocation.fromNamespaceAndPath("extraplanets", "fusion"), customDecoded);
        var customEncoded = ResearchContributions.BRANCH_ID_CODEC.encodeStart(JsonOps.INSTANCE, customDecoded).getOrThrow();
        assertEquals("extraplanets:fusion", customEncoded.getAsString());
    }

    @Test
    void researchContributionsRegisterAndAllocateDeterministicSector() {
        ResourceLocation branchId = ResourceLocation.fromNamespaceAndPath("testaddon", "habitat_ops");
        ResourceLocation nodeId = ResourceLocation.fromNamespaceAndPath("testaddon", "research/habitat_ops");
        ResearchContributions.registerBranch(new ResearchContributions.BranchDescriptor(branchId, "OPS", "Habitat Ops", 0xFF38BDF8));
        ResearchContributions.registerNode(new ResearchContributions.NodeContribution(
                nodeId, branchId, 2, 120, List.of(), "Habitat Ops", "Test node",
                ResourceLocation.fromNamespaceAndPath("galacticraft", "bulkhead_door")
        ));
        assertTrue(ResearchContributions.customBranches().containsKey(branchId));
        assertTrue(ResearchContributions.customNodes().containsKey(nodeId));
        double angleA = ResearchContributions.automaticSectorAngle("testaddon");
        double angleB = ResearchContributions.automaticSectorAngle("testaddon");
        assertEquals(angleA, angleB, 1e-9);
        assertTrue(angleA >= 0.0 && angleA < Math.PI * 2.0);
    }

    @Test
    void roomSnapshotComputesBreathabilityThreshold() {
        RoomSnapshot nominal = new RoomSnapshot(1, 64, 1.0, 1.0, AtmosphereState.SEALED, 0, 1);
        assertTrue(nominal.isBreathable());
        assertEquals(1.0, nominal.breathablePressure(), 1e-6);

        RoomSnapshot leaked = new RoomSnapshot(2, 64, 0.30, 1.0, AtmosphereState.LEAKING, 1, 1);
        assertFalse(leaked.isBreathable());

        RoomSnapshot contaminated = new RoomSnapshot(3, 64, 1.20, 0.20, AtmosphereState.CONTAMINATED, 1, 1);
        assertFalse(contaminated.isBreathable());
    }

    @Test
    void environmentEvaluationComputesSafetyPredicates() {
        EnvironmentSubject.Evaluation vacuumUnsafe = new EnvironmentSubject.Evaluation(
                GCModDifficulty.NORMAL, -150.0F, 0.0F, 40.0F,
                false, true, false,
                -200.0F, 150.0F, false, 1.5F, 0.5F
        );
        assertTrue(vacuumUnsafe.isThermallySafe());
        assertFalse(vacuumUnsafe.isPressureSafe());
        assertEquals(20.0F, vacuumUnsafe.effectiveRadiationMSvPerHour(), 1e-4F);

        EnvironmentSubject.Evaluation shelteredSafe = new EnvironmentSubject.Evaluation(
                GCModDifficulty.HARDCORE, 20.0F, 1.0F, 0.0F,
                true, false, false,
                0.0F, 40.0F, false, 1.5F, 0.0F
        );
        assertTrue(shelteredSafe.isThermallySafe());
        assertTrue(shelteredSafe.isPressureSafe());
    }

    @Test
    void universalClockAndSoundKeysExposeStableConstants() {
        assertEquals(24_000L, UniversalClock.EARTH_DAY_TICKS);
        assertEquals("galacticraft", GCSoundKeys.AIRLOCK_OPEN.location().getNamespace());
        assertEquals("galacticraft", GCSoundKeys.AIRLOCK_CLOSE.location().getNamespace());
        assertEquals("galacticraft", GCSoundKeys.PLAYER_OXYGEN_INTAKE.location().getNamespace());
        assertEquals("galacticraft", GCSoundKeys.ROCKET_LAUNCH.location().getNamespace());
    }
}
