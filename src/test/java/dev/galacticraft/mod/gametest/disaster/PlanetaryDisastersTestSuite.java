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

package dev.galacticraft.mod.gametest.disaster;

import com.mojang.authlib.GameProfile;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.disaster.DisasterBlockDamageMode;
import dev.galacticraft.api.disaster.DisasterDefinition;
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.disaster.DisasterQuery;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.wear.WearableBlock;
import dev.galacticraft.machinelib.api.gametest.annotation.TestSuite;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.block.entity.machine.BasicSolarPanelBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.MeteorDeflectorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import dev.galacticraft.mod.content.entity.FallingMeteorEntity;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.disaster.DisasterDamagePipeline;
import dev.galacticraft.mod.disaster.DisasterGameRules;
import dev.galacticraft.mod.disaster.GCDisasters;
import dev.galacticraft.mod.disaster.PlanetaryDisasterManager;
import dev.galacticraft.mod.disaster.PlanetaryDisasterSavedData;
import dev.galacticraft.mod.gametest.GalacticraftGameTest;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import eu.pb4.common.protection.api.CommonProtection;
import eu.pb4.common.protection.api.ProtectionProvider;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Headless Minecraft GameTests validating C2 Planetary Disasters DoD:
 * gamerule modes ({@code OFF | GLASS_ONLY | FULL}), {@code #meteor_resistant} protection,
 * chest/machine BE protection (converted to {@link WearableBlock} wear), {@link RoomRegistry} breach integration,
 * {@link MeteorDeflectorBlockEntity} interception, {@link CommonProtection} claim respect,
 * and storyteller catalog/modifiers/uninhabited pause.
 */
@TestSuite("planetary_disasters")
public final class PlanetaryDisastersTestSuite implements GalacticraftGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testMeteorImpactModesResistanceAndBlockEntityProtection(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DisasterBlockDamageMode prevMode = DisasterGameRules.getBlockDamageMode(level);
        GCModDifficulty prevDiff = DifficultyProfileSavedData.get(level).getDifficulty();

        try {
            DifficultyProfileSavedData.get(level).setDifficulty(GCModDifficulty.NORMAL);

            BlockPos glassPos = helper.absolutePos(new BlockPos(1, 2, 1));
            BlockPos stonePos = helper.absolutePos(new BlockPos(2, 2, 1));
            BlockPos strongGlassPos = helper.absolutePos(new BlockPos(3, 2, 1));
            BlockPos chestPos = helper.absolutePos(new BlockPos(4, 2, 1));
            BlockPos solarPos = helper.absolutePos(new BlockPos(5, 2, 1));
            BlockPos moonTurfPos = helper.absolutePos(new BlockPos(6, 2, 1));
            BlockPos moonRockPos = helper.absolutePos(new BlockPos(7, 2, 1));
            BlockPos brickPos = helper.absolutePos(new BlockPos(8, 2, 1));
            BlockPos vacGlassPos = helper.absolutePos(new BlockPos(9, 2, 1));

            level.setBlockAndUpdate(glassPos, Blocks.GLASS.defaultBlockState());
            level.setBlockAndUpdate(stonePos, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(strongGlassPos, GCBlocks.STRONG_VACUUM_GLASS.defaultBlockState());
            level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(solarPos, GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState());
            level.setBlockAndUpdate(moonTurfPos, GCBlocks.MOON_TURF.defaultBlockState());
            level.setBlockAndUpdate(moonRockPos, GCBlocks.MOON_ROCK.defaultBlockState());
            level.setBlockAndUpdate(brickPos, Blocks.BRICKS.defaultBlockState());
            level.setBlockAndUpdate(vacGlassPos, GCBlocks.VACUUM_GLASS.defaultBlockState());

            // 1. OFF mode: nothing is broken
            DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.OFF);
            var offOutcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, glassPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            if (offOutcome != DisasterDamagePipeline.ImpactOutcome.BLOCKED_BY_GAMERULE || !level.getBlockState(glassPos).is(Blocks.GLASS)) {
                helper.fail("OFF mode should block all disaster damage, got " + offOutcome);
                return;
            }

            // 2. GLASS_ONLY mode: breaks regular glass, spares stone and STRONG_VACUUM_GLASS
            DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.GLASS_ONLY);
            var glassOutcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, glassPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            var stoneInGlassOnly = DisasterDamagePipeline.evaluateBlockImpact(
                    level, stonePos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            var strongGlassOutcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, strongGlassPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            if (glassOutcome != DisasterDamagePipeline.ImpactOutcome.DESTROYED || !level.getBlockState(glassPos).isAir()) {
                helper.fail("GLASS_ONLY should break regular glass, got " + glassOutcome);
                return;
            }
            if (stoneInGlassOnly != DisasterDamagePipeline.ImpactOutcome.BLOCKED_BY_GAMERULE || !level.getBlockState(stonePos).is(Blocks.STONE)) {
                helper.fail("GLASS_ONLY should spare stone, got " + stoneInGlassOnly);
                return;
            }
            if (strongGlassOutcome != DisasterDamagePipeline.ImpactOutcome.BLOCKED_BY_RESISTANCE || !level.getBlockState(strongGlassPos).is(GCBlocks.STRONG_VACUUM_GLASS)) {
                helper.fail("#meteor_resistant STRONG_VACUUM_GLASS must survive, got " + strongGlassOutcome);
                return;
            }

            // 2b. TERRAIN_AND_GLASS (new default): carves natural terrain respecting blast resistance, spares player bricks & Vacuum Glass
            DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.TERRAIN_AND_GLASS);
            var turfSmall = DisasterDamagePipeline.evaluateBlockImpact(
                    level, moonTurfPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null, 2.8F, false, false
            );
            var rockSmall = DisasterDamagePipeline.evaluateBlockImpact(
                    level, moonRockPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null, 2.8F, false, false
            );
            var rockLarge = DisasterDamagePipeline.evaluateBlockImpact(
                    level, moonRockPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null, 13.5F, false, false
            );
            var brickTerrainMode = DisasterDamagePipeline.evaluateBlockImpact(
                    level, brickPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null, 40.0F, false, false
            );
            var vacGlassTerrainMode = DisasterDamagePipeline.evaluateBlockImpact(
                    level, vacGlassPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null, 40.0F, false, false
            );
            if (turfSmall != DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                helper.fail("TERRAIN_AND_GLASS must let size-1 meteor break soft MOON_TURF (res=0.5), got " + turfSmall);
                return;
            }
            if (rockSmall != DisasterDamagePipeline.ImpactOutcome.BLOCKED_BY_RESISTANCE) {
                helper.fail("Size-1 meteor (P=2.8) must bounce off MOON_ROCK (res=6.0), got " + rockSmall);
                return;
            }
            if (rockLarge != DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                helper.fail("Size-4 meteor (P=13.5) must carve MOON_ROCK (res=6.0), got " + rockLarge);
                return;
            }
            if (brickTerrainMode != DisasterDamagePipeline.ImpactOutcome.BLOCKED_BY_GAMERULE || !level.getBlockState(brickPos).is(Blocks.BRICKS)) {
                helper.fail("TERRAIN_AND_GLASS must protect player-built BRICKS, got " + brickTerrainMode);
                return;
            }
            if (vacGlassTerrainMode != DisasterDamagePipeline.ImpactOutcome.BLOCKED_BY_GAMERULE || !level.getBlockState(vacGlassPos).is(GCBlocks.VACUUM_GLASS)) {
                helper.fail("TERRAIN_AND_GLASS must protect engineered VACUUM_GLASS, got " + vacGlassTerrainMode);
                return;
            }

            // 3. FULL mode: destroys stone, preserves #meteor_resistant, never deletes chest, converts machine hit to wear
            DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.FULL);
            var stoneInFull = DisasterDamagePipeline.evaluateBlockImpact(
                    level, stonePos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            var chestOutcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, chestPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            if (stoneInFull != DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                helper.fail("FULL mode should destroy unreinforced stone, got " + stoneInFull);
                return;
            }
            if (chestOutcome != DisasterDamagePipeline.ImpactOutcome.PROTECTED_BLOCK_ENTITY || !level.getBlockState(chestPos).is(Blocks.CHEST)) {
                helper.fail("Chest container BE must never be destroyed, got " + chestOutcome);
                return;
            }

            BlockEntity solarBe = level.getBlockEntity(solarPos);
            if (!(solarBe instanceof BasicSolarPanelBlockEntity) || !(solarBe instanceof MachineMaintenanceHost host)) {
                helper.fail("Expected BasicSolarPanelBlockEntity with MachineMaintenanceHost");
                return;
            }
            host.gc$ensureComponentsInitialized(GCModDifficulty.NORMAL);
            WearableBlock wearable = WearableBlock.LOOKUP.find(level, solarPos, level.getBlockState(solarPos), solarBe, null);
            if (wearable == null) {
                helper.fail("Solar panel must expose WearableBlock lookup");
                return;
            }
            float beforeIntegrity = wearable.integrity();
            var solarOutcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, solarPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            float afterIntegrity = wearable.integrity();
            if (solarOutcome != DisasterDamagePipeline.ImpactOutcome.CONVERTED_TO_WEAR || !level.getBlockState(solarPos).is(GCBlocks.BASIC_SOLAR_PANEL)) {
                helper.fail("Machine impact must convert to wear and preserve block, got " + solarOutcome);
                return;
            }
            if (!(afterIntegrity < beforeIntegrity)) {
                helper.fail("Expected machine integrity to drop after meteor wear: before=" + beforeIntegrity + " after=" + afterIntegrity);
                return;
            }
            helper.succeed();
        } finally {
            DisasterGameRules.setBlockDamageMode(level, prevMode);
            DifficultyProfileSavedData.get(level).setDifficulty(prevDiff);
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "nonBreathable", timeoutTicks = 160)
    public void testMeteorImpactCreatesRoomRegistryBreach(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DisasterBlockDamageMode prevMode = DisasterGameRules.getBlockDamageMode(level);
        DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.GLASS_ONLY);

        // Build sealed 5x4x5 iron room with one regular glass window
        for (int x = 1; x <= 5; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 5; z++) {
                    boolean shell = x == 1 || x == 5 || y == 1 || y == 4 || z == 1 || z == 5;
                    helper.setBlock(x, y, z, shell ? Blocks.IRON_BLOCK : Blocks.AIR);
                }
            }
        }
        BlockPos windowLocal = new BlockPos(3, 2, 1);
        helper.setBlock(windowLocal, Blocks.GLASS);
        BlockPos sealerLocal = new BlockPos(3, 2, 3);
        helper.setBlock(sealerLocal, GCBlocks.OXYGEN_SEALER);

        BlockPos sealerAbs = helper.absolutePos(sealerLocal);
        BlockPos windowAbs = helper.absolutePos(windowLocal);
        BlockPos insideAbs = helper.absolutePos(new BlockPos(3, 2, 2));

        if (level.getBlockEntity(sealerAbs) instanceof OxygenSealerBlockEntity sealer) {
            sealer.energyStorage().setEnergy(sealer.energyStorage().getCapacity());
            try (Transaction tx = Transaction.openOuter()) {
                sealer.fluidStorage().slot(OxygenSealerBlockEntity.OXYGEN_TANK)
                        .insert(Gases.OXYGEN, DataComponentPatch.EMPTY, OxygenSealerBlockEntity.MAX_OXYGEN, tx);
                tx.commit();
            }
        }

        helper.runAtTickTime(30, () -> {
            try {
                RoomRegistry reg = level.galacticraft$getSealerManager().getRoomRegistry();
                RoomRecord room = reg != null ? reg.getRoomAt(insideAbs) : null;
                if (room == null) {
                    helper.fail("Expected room to be sealed before meteor impact");
                    return;
                }
                var outcome = DisasterDamagePipeline.evaluateBlockImpact(
                        level, windowAbs, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
                );
                if (outcome != DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                    helper.fail("Expected meteor to fracture regular glass window, got " + outcome);
                    return;
                }
                if (room.breaches.isEmpty()) {
                    helper.fail("Breaking shell glass via DisasterDamagePipeline must register a RoomRegistry breach immediately");
                    return;
                }
                helper.succeed();
            } finally {
                DisasterGameRules.setBlockDamageMode(level, prevMode);
            }
        });
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testMeteorDeflectorInterceptsWithinRadius(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DisasterBlockDamageMode prevMode = DisasterGameRules.getBlockDamageMode(level);

        try {
            DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.FULL);
            BlockPos deflectorPos = helper.absolutePos(new BlockPos(2, 2, 2));
            BlockPos targetPos = helper.absolutePos(new BlockPos(6, 2, 2));

            level.setBlockAndUpdate(deflectorPos, GCBlocks.METEOR_DEFLECTOR.defaultBlockState());
            level.setBlockAndUpdate(targetPos, Blocks.GLASS.defaultBlockState());

            BlockEntity be = level.getBlockEntity(deflectorPos);
            if (!(be instanceof MeteorDeflectorBlockEntity deflector)) {
                helper.fail("Expected MeteorDeflectorBlockEntity");
                return;
            }
            deflector.energyStorage().setEnergy(50_000L);

            var outcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, targetPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            if (outcome != DisasterDamagePipeline.ImpactOutcome.INTERCEPTED_BY_DEFENSE) {
                helper.fail("Powered Meteor Deflector must intercept impact within 32 blocks, got " + outcome);
                return;
            }
            if (!level.getBlockState(targetPos).is(Blocks.GLASS)) {
                helper.fail("Intercepted glass block must remain intact");
                return;
            }
            if (deflector.getInterceptCount() != 1) {
                helper.fail("Expected interceptCount=1, got " + deflector.getInterceptCount());
                return;
            }
            if (deflector.energyStorage().getAmount() != 50_000L - MeteorDeflectorBlockEntity.INTERCEPT_ENERGY_COST) {
                helper.fail("Deflector must consume exact interception energy cost");
                return;
            }

            // Unpowered deflector must not intercept
            deflector.energyStorage().setEnergy(0L);
            var unpoweredOutcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, targetPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            if (unpoweredOutcome != DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                helper.fail("Unpowered deflector should not intercept impact, got " + unpoweredOutcome);
                return;
            }
            helper.succeed();
        } finally {
            DisasterGameRules.setBlockDamageMode(level, prevMode);
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 100)
    public void testCommonProtectionClaimBlocksDisasterImpact(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DisasterBlockDamageMode prevMode = DisasterGameRules.getBlockDamageMode(level);
        ResourceLocation providerId = Constant.id("gametest_claim_guard");
        BlockPos claimedPos = helper.absolutePos(new BlockPos(3, 2, 3));

        ProtectionProvider guard = new ProtectionProvider() {
            @Override
            public boolean isProtected(@NotNull Level world, @NotNull BlockPos pos) {
                return world == level && pos.equals(claimedPos);
            }

            @Override
            public boolean isAreaProtected(@NotNull Level world, @NotNull AABB area) {
                return world == level && area.contains(claimedPos.getX() + 0.5D, claimedPos.getY() + 0.5D, claimedPos.getZ() + 0.5D);
            }

            @Override
            public boolean canBreakBlock(@NotNull Level world, @NotNull BlockPos pos, @NotNull GameProfile profile, @Nullable Player player) {
                return !(world == level && pos.equals(claimedPos));
            }
        };

        try {
            DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.FULL);
            level.setBlockAndUpdate(claimedPos, Blocks.GLASS.defaultBlockState());
            CommonProtection.register(providerId, guard);

            var outcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, claimedPos, GCDisasters.METEOR_SHOWER.location(), "meteor", 1.0F, null
            );
            if (outcome != DisasterDamagePipeline.ImpactOutcome.BLOCKED_BY_PROTECTION) {
                helper.fail("Claimed position must be blocked by CommonProtection, got " + outcome);
                return;
            }
            if (!level.getBlockState(claimedPos).is(Blocks.GLASS)) {
                helper.fail("Claimed glass block must remain intact");
                return;
            }
            helper.succeed();
        } finally {
            CommonProtection.remove(providerId);
            DisasterGameRules.setBlockDamageMode(level, prevMode);
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testCatalogForceSeedModifiersAndEmShielding(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        try {
            Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
            if (reg.size() < 6) {
                helper.fail("Expected at least 6 core data-driven disaster definitions, found " + reg.size());
                return;
            }

            PlanetaryDisasterManager.clearDisasters(level);
            PlanetaryDisasterManager.setSeed(level, 20260419L);

            // Force dust storm -> solar output drops to 0.20, collector efficiency drops to 0.35
            boolean forcedDust = PlanetaryDisasterManager.forceDisaster(level, GCDisasters.DUST_ELECTROSTATIC_STORM.location(), 0);
            if (!forcedDust) {
                helper.fail("Failed to force dust_electrostatic_storm");
                return;
            }
            Optional<DisasterSnapshot> activeOpt = DisasterQuery.active(level);
            if (activeOpt.isEmpty() || activeOpt.get().phase() != DisasterPhase.ACTIVE) {
                helper.fail("Expected ACTIVE disaster snapshot in DisasterQuery");
                return;
            }
            double solarMult = PlanetaryDisasterManager.getSolarOutputMultiplier(level);
            double collectorMult = PlanetaryDisasterManager.getCollectorEfficiencyMultiplier(level);
            if (solarMult > 0.25D || collectorMult > 0.40D) {
                helper.fail("Dust storm modifiers not applied: solar=" + solarMult + " collector=" + collectorMult);
                return;
            }

            // Force solar CME storm -> radiation increases and telemetry science bonus activates
            PlanetaryDisasterManager.forceDisaster(level, GCDisasters.SOLAR_CME_STORM.location(), 0);
            if (PlanetaryDisasterManager.getAddedRadiationMSvPerHour(level) < 30.0F) {
                helper.fail("Expected CME storm radiation surge >= 30 mSv/h");
                return;
            }
            if (PlanetaryDisasterManager.getTelemetryScienceBonusMultiplier(level) < 1.30F) {
                helper.fail("Expected CME storm telemetry science bonus >= 1.30x");
                return;
            }

            // Force solar CME storm CAT IV -> extreme radiation surge, higher science bonus, AND temporary launch lockout
            PlanetaryDisasterManager.forceDisaster(level, GCDisasters.SOLAR_CME_STORM.location(), 0, 1.55F);
            float radCat4 = PlanetaryDisasterManager.getAddedRadiationMSvPerHour(level);
            if (radCat4 < 50.0F || PlanetaryDisasterManager.getTelemetryScienceBonusMultiplier(level) < 1.48F) {
                helper.fail("Expected CAT IV CME rad >= 50 mSv/h and bonus >= 1.48x, got rad=" + radCat4);
                return;
            }
            if (!PlanetaryDisasterManager.isLaunchBlockedByDisaster(level)) {
                helper.fail("Expected CAT IV Solar CME to activate temporary launch lockout");
                return;
            }

            // Force solar CME storm CAT I -> lighter radiation & no launch lockout
            PlanetaryDisasterManager.forceDisaster(level, GCDisasters.SOLAR_CME_STORM.location(), 0, 0.60F);
            if (PlanetaryDisasterManager.getAddedRadiationMSvPerHour(level) >= radCat4
                    || PlanetaryDisasterManager.isLaunchBlockedByDisaster(level)) {
                helper.fail("CAT I CME must have lower radiation than CAT IV and must not block launch");
                return;
            }

            // Glass roof shelter check: isExposedToOpenSky must return false underneath VACUUM_GLASS
            BlockPos roofPos = helper.absolutePos(new BlockPos(4, 6, 4));
            BlockPos underRoofPos = helper.absolutePos(new BlockPos(4, 3, 4));
            level.setBlockAndUpdate(roofPos, GCBlocks.VACUUM_GLASS.defaultBlockState());
            if (PlanetaryDisasterManager.isExposedToOpenSky(level, underRoofPos)) {
                helper.fail("isExposedToOpenSky must return false underneath a VACUUM_GLASS roof");
                return;
            }

            // Force cryogenic cold wave -> temperature drops by -55C and thermal load scales up
            PlanetaryDisasterManager.forceDisaster(level, GCDisasters.CRYOGENIC_COLD_WAVE.location(), 0);
            if (PlanetaryDisasterManager.getTemperatureOffsetC(level) > -40.0F
                    || PlanetaryDisasterManager.getThermalLoadMultiplier(level) < 2.0F) {
                helper.fail("Cryogenic cold wave must apply temperature drop and thermal load");
                return;
            }

            // Verify sync payload carries adaptive ramp intensity and wind vector
            var sync = PlanetaryDisasterManager.buildSyncPayload(level);
            if (!sync.hasDisaster() || sync.intensity() <= 0.0F) {
                helper.fail("Sync payload must report positive intensity for active disaster");
                return;
            }

            // EM shielding flag persistence check on MachineBlockEntity
            BlockPos solarPos = helper.absolutePos(new BlockPos(2, 2, 2));
            level.setBlockAndUpdate(solarPos, GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState());
            if (!(level.getBlockEntity(solarPos) instanceof MachineMaintenanceHost host)) {
                helper.fail("Expected MachineMaintenanceHost on solar panel");
                return;
            }
            if (host.gc$isEmShielded()) {
                helper.fail("Fresh machine should not be EM shielded by default");
                return;
            }
            host.gc$setEmShielded(true);
            if (!host.gc$isEmShielded()) {
                helper.fail("EM shielding flag did not persist on host");
                return;
            }

            // Uninhabited dimension storyteller pause check (no players, no logical presence)
            ServerLevel moon = level.getServer().getLevel(dev.galacticraft.mod.world.dimension.GCDimensions.MOON);
            if (moon != null && moon.players().isEmpty()) {
                PlanetaryDisasterSavedData moonData = PlanetaryDisasterSavedData.get(moon);
                long beforeNextRoll = moonData.getNextRollUtcTick();
                PlanetaryDisasterManager.onWorldTick(moon);
                if (moonData.getNextRollUtcTick() != beforeNextRoll) {
                    helper.fail("Uninhabited dimension without logical presence must not advance storyteller");
                    return;
                }
            }

            PlanetaryDisasterManager.clearDisasters(level);
            if (DisasterQuery.active(level).isPresent()) {
                helper.fail("Disasters should be empty after clearDisasters");
                return;
            }
            helper.succeed();
        } finally {
            PlanetaryDisasterManager.clearDisasters(level);
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testFallingMeteorCarvesParabolicCraterInMoonRegolith(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DisasterBlockDamageMode prevMode = DisasterGameRules.getBlockDamageMode(level);
        try {
            DisasterGameRules.setBlockDamageMode(level, DisasterBlockDamageMode.TERRAIN_AND_GLASS);
            BlockPos origin = helper.absolutePos(new BlockPos(1, 2, 1));

            // Build 13x5x13 layered Moon regolith bed: MOON_ROCK bottom, MOON_DIRT middle, MOON_TURF top
            for (int dx = 0; dx < 13; dx++) {
                for (int dz = 0; dz < 13; dz++) {
                    for (int dy = 0; dy < 5; dy++) {
                        BlockPos p = origin.offset(dx, dy, dz);
                        if (dy == 4) {
                            level.setBlockAndUpdate(p, GCBlocks.MOON_TURF.defaultBlockState());
                        } else if (dy >= 2) {
                            level.setBlockAndUpdate(p, GCBlocks.MOON_DIRT.defaultBlockState());
                        } else {
                            level.setBlockAndUpdate(p, GCBlocks.MOON_ROCK.defaultBlockState());
                        }
                    }
                }
            }
            // Place player-built BRICKS & VACUUM_GLASS on top right next to impact center
            BlockPos brickPos = origin.offset(8, 5, 6);
            BlockPos vacGlassPos = origin.offset(4, 5, 6);
            level.setBlockAndUpdate(brickPos, Blocks.BRICKS.defaultBlockState());
            level.setBlockAndUpdate(vacGlassPos, GCBlocks.VACUUM_GLASS.defaultBlockState());

            // Simulate exact ProjectileUtil top-face hit (y = turfY + 1.0, i.e., air block right above MOON_TURF)
            BlockPos hitAirPos = origin.offset(6, 5, 6);
            FallingMeteorEntity meteor = new FallingMeteorEntity(GCEntityTypes.FALLING_METEOR, level);
            meteor.setSize(4);
            meteor.setSourceDisasterId(GCDisasters.METEOR_SHOWER.location());
            DisasterDamagePipeline.handleMeteorImpact(
                    level,
                    meteor,
                    new Vec3(hitAirPos.getX() + 0.5D, hitAirPos.getY(), hitAirPos.getZ() + 0.5D),
                    4,
                    GCDisasters.METEOR_SHOWER.location()
            );

            int carvedAir = 0;
            boolean foundFallenMeteor = false;
            for (int dx = 1; dx < 12; dx++) {
                for (int dz = 1; dz < 12; dz++) {
                    for (int dy = 1; dy <= 4; dy++) {
                        var st = level.getBlockState(origin.offset(dx, dy, dz));
                        if (st.isAir()) {
                            carvedAir++;
                        } else if (st.is(GCBlocks.FALLEN_METEOR)) {
                            foundFallenMeteor = true;
                        }
                    }
                }
            }
            if (carvedAir < 20) {
                helper.fail("Size-4 meteor must carve a real crater in Moon regolith (>=20 air blocks), carved=" + carvedAir);
                return;
            }
            if (!foundFallenMeteor) {
                helper.fail("Expected FALLEN_METEOR embedded in the carved lunar crater (carved=" + carvedAir + ")");
                return;
            }
            if (!level.getBlockState(brickPos).is(Blocks.BRICKS) || !level.getBlockState(vacGlassPos).is(GCBlocks.VACUUM_GLASS)) {
                helper.fail("TERRAIN_AND_GLASS must preserve nearby player BRICKS and VACUUM_GLASS");
                return;
            }
            helper.succeed();
        } finally {
            DisasterGameRules.setBlockDamageMode(level, prevMode);
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void testSnowSublimationClearsNaturalTerrainOnly(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos naturalGround = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos naturalSnow = naturalGround.above();
        BlockPos playerGround = helper.absolutePos(new BlockPos(5, 2, 2));
        BlockPos playerSnow = playerGround.above();
        BlockPos roofedGround = helper.absolutePos(new BlockPos(8, 2, 2));
        BlockPos roofedSnow = roofedGround.above();
        BlockPos glassRoof = roofedSnow.above(2);

        level.setBlockAndUpdate(naturalGround, GCBlocks.MARS_SURFACE_ROCK.defaultBlockState());
        level.setBlockAndUpdate(naturalSnow, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 2));

        level.setBlockAndUpdate(playerGround, Blocks.IRON_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(playerSnow, Blocks.SNOW.defaultBlockState());

        level.setBlockAndUpdate(roofedGround, GCBlocks.MARS_SURFACE_ROCK.defaultBlockState());
        level.setBlockAndUpdate(roofedSnow, Blocks.SNOW.defaultBlockState());
        level.setBlockAndUpdate(glassRoof, Blocks.GLASS.defaultBlockState());

        // Clear EMPTY_STRUCTURE's barrier ceiling above the sky-exposed columns so they actually see open sky
        for (int dy = 1; dy <= 12; dy++) {
            BlockPos natAbove = naturalSnow.above(dy);
            if (level.getBlockState(natAbove).is(Blocks.BARRIER)) {
                level.setBlockAndUpdate(natAbove, Blocks.AIR.defaultBlockState());
            }
            BlockPos plyAbove = playerSnow.above(dy);
            if (level.getBlockState(plyAbove).is(Blocks.BARRIER)) {
                level.setBlockAndUpdate(plyAbove, Blocks.AIR.defaultBlockState());
            }
        }

        // Step 1: 2-layer exposed natural Martian snow sublimates down to 1 layer (never liquid water)
        boolean step1 = PlanetaryDisasterManager.trySublimateSnowAt(level, naturalSnow);
        if (!step1 || !level.getBlockState(naturalSnow).is(Blocks.SNOW)
                || level.getBlockState(naturalSnow).getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) != 1) {
            helper.fail("Expected 2-layer natural Martian snow to sublimate to 1 layer");
            return;
        }
        // Step 2: 1-layer exposed natural Martian snow sublimates cleanly to AIR
        boolean step2 = PlanetaryDisasterManager.trySublimateSnowAt(level, naturalSnow);
        if (!step2 || !level.getBlockState(naturalSnow).isAir()) {
            helper.fail("Expected 1-layer natural Martian snow to sublimate directly to AIR");
            return;
        }
        // Player-built block and roof-covered snow must NOT be touched
        if (PlanetaryDisasterManager.trySublimateSnowAt(level, playerSnow) || !level.getBlockState(playerSnow).is(Blocks.SNOW)) {
            helper.fail("Snow on player-built IRON_BLOCK must not be sublimated");
            return;
        }
        if (PlanetaryDisasterManager.trySublimateSnowAt(level, roofedSnow) || !level.getBlockState(roofedSnow).is(Blocks.SNOW)) {
            helper.fail("Snow sheltered under a glass roof must not be sublimated");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "disaster_sync", timeoutTicks = 80)
    public void testDynamicOnsetStartsCatIAndHardcoreStripsSyncTimer(@NotNull GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var diffData = dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(level);
        var prevDiff = diffData.getDifficulty();
        try {
            PlanetaryDisasterManager.clearDisasters(level);
            // Passing <= 0 intensity starts a dynamically evolving storm strictly in CAT I
            boolean started = PlanetaryDisasterManager.forceDisaster(level, GCDisasters.DUST_ELECTROSTATIC_STORM.location(), 0, -1.0F);
            if (!started) {
                helper.fail("Failed to start dynamic dust storm");
                return;
            }
            float onsetScale = PlanetaryDisasterManager.getInstanceIntensityScale(level, GCDisasters.DUST_ELECTROSTATIC_STORM.location());
            if (dev.galacticraft.mod.disaster.DisasterIntensityCategory.fromScale(onsetScale)
                    != dev.galacticraft.mod.disaster.DisasterIntensityCategory.CAT_I) {
                helper.fail("Dynamic storm must start strictly in CAT I, got scale=" + onsetScale);
                return;
            }

            diffData.setDifficulty(dev.galacticraft.api.difficulty.GCModDifficulty.NORMAL);
            var normalPayload = PlanetaryDisasterManager.buildSyncPayload(level);
            if (normalPayload.ticksRemaining() <= 0 || normalPayload.totalTicks() <= 0) {
                helper.fail("NORMAL mode sync payload must retain remaining & total ticks");
                return;
            }

            diffData.setDifficulty(dev.galacticraft.api.difficulty.GCModDifficulty.HARDCORE);
            var hardcorePayload = PlanetaryDisasterManager.buildSyncPayload(level);
            if (hardcorePayload.ticksRemaining() != 0 || hardcorePayload.totalTicks() != 0) {
                helper.fail("HARDCORE mode sync payload must strip remaining & total ticks, got "
                        + hardcorePayload.ticksRemaining() + "/" + hardcorePayload.totalTicks());
                return;
            }
            helper.succeed();
        } finally {
            diffData.setDifficulty(prevDiff);
            PlanetaryDisasterManager.clearDisasters(level);
        }
    }
}
