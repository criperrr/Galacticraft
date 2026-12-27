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

package dev.galacticraft.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.mod.content.block.platform.PlatformBlockRole;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprintRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit tests validating Phase 3 platform upgrade rebalancing, strict tier locks,
 * color-coded perimeter I/O ports, difficulty-scaled construction timing, NBT serialization,
 * and runtime JSON emissive asset presence for all 18 adaptive upgrade models.
 */
class PlatformUpgradeCoreUnitTest {
    @Test
    @DisplayName("All 8 blueprints use internal HUD upgrade slots (0 wing sockets) and expose 4 unobstructed perimeter I/O ports")
    void allBlueprintsHaveRebalancedSocketsAndFourIoPorts() {
        for (PlatformBlueprint bp : PlatformBlueprintRegistry.all()) {
            String key = bp.size().modelKey(bp.type());
            assertTrue(bp.socketLocalPositions().isEmpty(), key + " must not require physical side-wing sockets");
            int cap = bp.size().wingSocketCount(bp.type());
            assertTrue(cap >= 2 && cap <= 6, key + " internal HUD upgrade slot capacity must be in 2..6");
            assertEquals(4, bp.ioPorts().size(), key + " must define exactly 4 lateral perimeter I/O ports");

            Set<PlatformIoPortType> seenTypes = EnumSet.noneOf(PlatformIoPortType.class);
            for (PlatformBlueprint.IoPort port : bp.ioPorts()) {
                assertTrue(seenTypes.add(port.portType()), key + " duplicate I/O port type " + port.portType());
                assertEquals(0, port.localPos().getY(), key + " I/O port must sit on Y=0 pad deck");
                assertEquals(port, bp.ioPortAtLocal(port.localPos()), key + " lookup by localPos");

                boolean onPad = bp.entries().stream().anyMatch(e ->
                        e.localPos().equals(port.localPos()) && e.role() == PlatformBlockRole.PAD);
                assertTrue(onPad, key + " I/O port at " + port.localPos() + " must sit on a PAD deck cell");

                BlockPos outside = port.localPos().relative(port.localOutwardFacing());
                boolean outsideBlocked = bp.entries().stream().anyMatch(e -> e.localPos().equals(outside));
                assertFalse(outsideBlocked, key + " outward face of I/O port " + port.portType() + " at " + outside + " must be unobstructed");
            }
            assertEquals(EnumSet.allOf(PlatformIoPortType.class), seenTypes, key + " must cover all 4 I/O port colors");
        }
    }

    @Test
    @DisplayName("Strict Mk I-III tier locks and difficulty-scaled construction times match spec")
    void tierLocksAndDifficultyScaling() {
        assertTrue(PlatformUpgradeTier.MK1.isAllowedOn(PlatformSize.SIZE_1X1));
        assertFalse(PlatformUpgradeTier.MK2.isAllowedOn(PlatformSize.SIZE_1X1));
        assertFalse(PlatformUpgradeTier.MK2.isAllowedOn(PlatformSize.SIZE_3X3));
        assertTrue(PlatformUpgradeTier.MK2.isAllowedOn(PlatformSize.SIZE_5X5));
        assertFalse(PlatformUpgradeTier.MK3.isAllowedOn(PlatformSize.SIZE_5X5));
        assertFalse(PlatformUpgradeTier.MK3.isAllowedOn(PlatformSize.SIZE_7X7));
        assertTrue(PlatformUpgradeTier.MK3.isAllowedOn(PlatformSize.SIZE_9X9));
        assertTrue(PlatformUpgradeTier.MK3.isAllowedOn(PlatformSize.SIZE_11X11));

        // Mk I = 10s (200t), Mk II = 25s (500t), Mk III = 60s (1200t)
        assertEquals(100, PlatformUpgradeTier.MK1.scaledConstructionTicks(GCModDifficulty.EASY, false));
        assertEquals(200, PlatformUpgradeTier.MK1.scaledConstructionTicks(GCModDifficulty.NORMAL, false));
        assertEquals(600, PlatformUpgradeTier.MK1.scaledConstructionTicks(GCModDifficulty.HARDCORE, false));
        assertEquals(0, PlatformUpgradeTier.MK3.scaledConstructionTicks(GCModDifficulty.HARDCORE, true));
        assertEquals(500, PlatformUpgradeTier.MK2.scaledConstructionTicks(GCModDifficulty.NORMAL, false));
        assertEquals(1200, PlatformUpgradeTier.MK3.scaledConstructionTicks(GCModDifficulty.NORMAL, false));

        // Families 1-4 block T-0 during work; Families 5-6 allow T-0
        assertTrue(PlatformUpgradeFamily.ASSEMBLY.blocksLaunchDuringWork());
        assertTrue(PlatformUpgradeFamily.PROPELLANT.blocksLaunchDuringWork());
        assertTrue(PlatformUpgradeFamily.SAFETY.blocksLaunchDuringWork());
        assertTrue(PlatformUpgradeFamily.MAINTENANCE.blocksLaunchDuringWork());
        assertFalse(PlatformUpgradeFamily.TELEMETRY.blocksLaunchDuringWork());
        assertFalse(PlatformUpgradeFamily.POWER_LOGISTICS.blocksLaunchDuringWork());
    }

    @Test
    @DisplayName("PlatformUpgradeSlotState persists work progress across NBT roundtrip")
    void slotStateNbtRoundtripAndTicking() {
        PlatformUpgradeSlotState slot = new PlatformUpgradeSlotState();
        assertTrue(slot.isEmpty());
        slot.beginInstall(PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK2, 500);
        assertTrue(slot.isWorkInProgress());
        assertFalse(slot.isOperational());
        for (int i = 0; i < 125; i++) {
            assertFalse(slot.tickWork());
        }
        assertEquals(125, slot.workProgressTicks());
        assertEquals(0.25F, slot.workFraction(), 1.0E-5F);

        CompoundTag saved = slot.save();
        PlatformUpgradeSlotState reloaded = new PlatformUpgradeSlotState();
        reloaded.load(saved);
        assertEquals(PlatformUpgradeFamily.PROPELLANT, reloaded.family());
        assertEquals(PlatformUpgradeTier.MK2, reloaded.tier());
        assertEquals(PlatformUpgradeSlotState.WorkState.INSTALLING, reloaded.workState());
        assertEquals(125, reloaded.workProgressTicks());
        assertEquals(500, reloaded.workTotalTicks());

        for (int i = 125; i < 499; i++) {
            assertFalse(reloaded.tickWork());
        }
        assertTrue(reloaded.tickWork());
    }

    @Test
    @DisplayName("All 170 structure-integrated upgrade runtime JSON models exist with valid geometry, emissives and animations")
    void allStructuralRuntimeUpgradeModelsPresentWithAnimationsAndEmissives() throws Exception {
        java.util.Set<String> checkedKeys = new java.util.HashSet<>();
        for (var platformEntry : dev.galacticraft.mod.content.block.platform.PlatformUpgradeAnchorRegistry.all().entrySet()) {
            for (var famEntry : platformEntry.getValue().entrySet()) {
                PlatformUpgradeFamily family = famEntry.getKey();
                var anchor = famEntry.getValue();
                for (PlatformUpgradeTier tier : PlatformUpgradeTier.values()) {
                    String modelKey = anchor.resolveModelKey(family, tier);
                    if (!checkedKeys.add(modelKey)) {
                        continue;
                    }
                    String resourcePath = "/assets/galacticraft/models/platform_runtime/upgrades/" + modelKey + ".json";
                    try (InputStream is = PlatformUpgradeCoreUnitTest.class.getResourceAsStream(resourcePath)) {
                        assertNotNull(is, "Missing runtime upgrade model JSON at " + resourcePath);
                        JsonObject root = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonObject();
                        assertEquals(modelKey, root.get("id").getAsString(), "Model id mismatch for " + resourcePath);
                        JsonArray bones = root.getAsJsonArray("bones");
                        assertNotNull(bones);
                        assertFalse(bones.isEmpty(), "Upgrade model has no bones: " + modelKey);
                        int opaqueCount = 0;
                        int emissiveCount = 0;
                        int animatedBones = 0;
                        for (JsonElement elem : bones) {
                            JsonObject bone = elem.getAsJsonObject();
                            JsonArray op = bone.getAsJsonArray("opaque_quads");
                            if (op != null) {
                                opaqueCount += op.size();
                            }
                            JsonArray em = bone.getAsJsonArray("emissive_quads");
                            if (em != null) {
                                emissiveCount += em.size();
                            }
                            JsonArray ap = bone.getAsJsonArray("anim_pos");
                            JsonArray ar = bone.getAsJsonArray("anim_rot");
                            if ((ap != null && !ap.isEmpty()) || (ar != null && !ar.isEmpty())) {
                                animatedBones++;
                            }
                        }
                        assertTrue(opaqueCount > 0, "Expected opaque_quads > 0 in " + modelKey);
                        if (family == PlatformUpgradeFamily.ASSEMBLY || family == PlatformUpgradeFamily.TELEMETRY) {
                            assertTrue(emissiveCount > 0, "Expected emissive_quads > 0 in " + modelKey);
                            assertTrue(animatedBones > 0, "Expected animated structural bones in " + modelKey);
                        }
                    }
                }
            }
        }
        assertEquals(170, checkedKeys.size());
    }
}
