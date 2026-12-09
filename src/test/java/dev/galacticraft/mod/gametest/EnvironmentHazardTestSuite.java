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

package dev.galacticraft.mod.gametest;

import com.mojang.authlib.GameProfile;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.attachments.PlayerEnvironmentAttachment;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.damage.GCDamageTypes;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.environment.EnvironmentSnapshot;
import dev.galacticraft.mod.environment.PlanetaryHazardProfiles;
import dev.galacticraft.mod.environment.PlayerEnvironmentManager;
import dev.galacticraft.mod.tag.GCDimensionTypeTags;
import dev.galacticraft.mod.world.dimension.GCDimensionTypes;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;

import java.util.UUID;

/**
 * Headless GameTest suite for Plan 14 Phase 1:
 * world difficulty persistence, NASA/JPL planetary hazard calculations and altitude stratification,
 * shelter/rover neutralization, Easy/Normal/Hardcore scaling, respawn reset, damage types, and tags.
 */
@SuppressWarnings("UnstableApiUsage")
public class EnvironmentHazardTestSuite implements GalacticraftGameTest {

    private static ServerPlayer createSurvivalPlayer(ServerLevel level, String name) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), name), false
        );
        ServerPlayer player = new ServerPlayer(
                level.getServer(),
                level,
                cookie.gameProfile(),
                cookie.clientInformation()
        );
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.setNoGravity(true);
        // Expire vanilla 60-tick ServerPlayer spawnInvulnerableTime (decremented in ServerPlayer#tick)
        for (int i = 0; i < 65; i++) {
            player.tick();
        }
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        return player;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testDifficultyProfilePersistenceAndSaveLoad(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DifficultyProfileSavedData data = DifficultyProfileSavedData.get(level);
        GCModDifficulty prevDifficulty = data.getDifficulty();
        boolean prevChosen = data.isChosen();
        try {
            data.setDifficulty(GCModDifficulty.HARDCORE);
            if (data.getDifficulty() != GCModDifficulty.HARDCORE || !data.isChosen()) {
                throw new GameTestAssertException("Expected HARDCORE & chosen=true after setDifficulty");
            }

            // Verify NBT serialization roundtrip
            CompoundTag nbt = data.save(new CompoundTag(), level.registryAccess());
            DifficultyProfileSavedData loaded = DifficultyProfileSavedData.load(nbt, level.registryAccess());
            if (loaded.getDifficulty() != GCModDifficulty.HARDCORE || !loaded.isChosen()) {
                throw new GameTestAssertException("NBT roundtrip failed: got " + loaded.getDifficulty() + ", chosen=" + loaded.isChosen());
            }

            // Verify EASY / NORMAL multipliers match Plan 14 specification
            if (GCModDifficulty.EASY.partWearMultiplier() != 0.0F
                    || GCModDifficulty.NORMAL.partWearMultiplier() != 1.0F
                    || GCModDifficulty.HARDCORE.partWearMultiplier() != 1.75F) {
                throw new GameTestAssertException("Part wear difficulty multipliers do not match specification");
            }
            if (GCModDifficulty.EASY.pressureGraceTicks() != 200
                    || GCModDifficulty.NORMAL.pressureGraceTicks() != 160
                    || GCModDifficulty.HARDCORE.pressureGraceTicks() != 40) {
                throw new GameTestAssertException("Pressure grace ticks do not match specification");
            }
            if (GCModDifficulty.HARDCORE.radiationDecayPerSec() != 0.0F
                    || !GCModDifficulty.HARDCORE.radiationPersistent()
                    || GCModDifficulty.EASY.hudMode() != GCModDifficulty.HudMode.FULL
                    || GCModDifficulty.NORMAL.hudMode() != GCModDifficulty.HudMode.ESSENTIAL
                    || GCModDifficulty.HARDCORE.hudMode() != GCModDifficulty.HudMode.MINIMAL_ICONS) {
                throw new GameTestAssertException("Radiation/HUD difficulty flags do not match specification");
            }

            helper.succeed();
        } finally {
            data.setState(prevDifficulty, prevChosen);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testPlanetaryHazardProfilesAndAltitudes(GameTestHelper helper) {
        // 1. Overworld: safe baseline
        EnvironmentSnapshot earth = PlanetaryHazardProfiles.sample(Level.OVERWORLD, null, 70.0D, 1.0F, true, 1.0F, 0.0F);
        if (Math.abs(earth.ambientTempC() - 21.0F) > 0.1F || Math.abs(earth.pressureAtm() - 1.0F) > 0.01F
                || earth.radiationMSvPerHour() != 0.0F || earth.vacuum() || earth.hyperbaric()) {
            throw new GameTestAssertException("Expected Earth to be safe baseline, got " + earth);
        }

        // 2. Moon day vs night
        EnvironmentSnapshot moonDay = PlanetaryHazardProfiles.sample(GCDimensions.MOON, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot moonNight = PlanetaryHazardProfiles.sample(GCDimensions.MOON, null, 80.0D, 0.0F, true, 1.0F, 0.0F);
        if (Math.abs(moonDay.ambientTempC() - 105.0F) > 0.5F || Math.abs(moonNight.ambientTempC() - (-180.0F)) > 0.5F || !moonDay.vacuum()) {
            throw new GameTestAssertException("Moon thermal/vacuum profile mismatch: day=" + moonDay + ", night=" + moonNight);
        }

        // 3. Mercury sun vs shade
        EnvironmentSnapshot mercSun = PlanetaryHazardProfiles.sample(GCDimensions.MERCURY, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot mercShade = PlanetaryHazardProfiles.sample(GCDimensions.MERCURY, null, 80.0D, 1.0F, false, 0.15F, 0.0F);
        if (mercSun.ambientTempC() < 425.0F || mercShade.ambientTempC() >= 0.0F
                || mercSun.radiationMSvPerHour() <= mercShade.radiationMSvPerHour()) {
            throw new GameTestAssertException("Mercury sun/shade profile mismatch: sun=" + mercSun + ", shade=" + mercShade);
        }

        // 4. Venus altitude stratification: Y >= 200 (habitable clouds) vs Y < 200 (supercritical surface + hotspots)
        EnvironmentSnapshot venusClouds = PlanetaryHazardProfiles.sample(GCDimensions.VENUS, null, 210.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot venusSurface = PlanetaryHazardProfiles.sample(GCDimensions.VENUS, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot venusHotspot = PlanetaryHazardProfiles.sample(GCDimensions.VENUS, null, 80.0D, 1.0F, true, 1.0F, 1.0F);
        if (venusClouds.hyperbaric() || Math.abs(venusClouds.pressureAtm() - 1.0F) > 0.05F || venusClouds.ambientTempC() > 40.0F) {
            throw new GameTestAssertException("Venus Y>=200 Geoffrey Landis cloud layer must be ~35C, 1 atm: " + venusClouds);
        }
        if (!venusSurface.hyperbaric() || Math.abs(venusSurface.pressureAtm() - 92.0F) > 0.1F
                || Math.abs(venusSurface.ambientTempC() - 464.0F) > 0.5F || venusHotspot.ambientTempC() < 545.0F) {
            throw new GameTestAssertException("Venus surface profile mismatch: surface=" + venusSurface + ", hotspot=" + venusHotspot);
        }

        // 5. Jupiter hydrostatic pressure stratification + deep-column radiation attenuation
        EnvironmentSnapshot jupAero = PlanetaryHazardProfiles.sample(GCDimensions.JUPITER, null, 216.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot jupCloud = PlanetaryHazardProfiles.sample(GCDimensions.JUPITER, null, 100.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot jupCore = PlanetaryHazardProfiles.sample(GCDimensions.JUPITER, null, -20.0D, 1.0F, true, 1.0F, 0.0F);
        if (!(jupAero.pressureAtm() < 2.0F && jupCloud.pressureAtm() > 10.0F && jupCore.pressureAtm() > 150.0F)) {
            throw new GameTestAssertException("Jupiter altitude pressure stratification invalid: aero=" + jupAero + ", cloud=" + jupCloud + ", core=" + jupCore);
        }
        if (!(jupCore.radiationMSvPerHour() < jupCloud.radiationMSvPerHour())) {
            throw new GameTestAssertException("Expected Jupiter radiation to attenuate below Y=60");
        }

        // 6. Jovian moons radiation hierarchy: Io (500) > Europa (225) > Ganymede (3.5) > Callisto (0.01)
        EnvironmentSnapshot io = PlanetaryHazardProfiles.sample(GCDimensions.IO, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot europa = PlanetaryHazardProfiles.sample(GCDimensions.EUROPA, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot ganymede = PlanetaryHazardProfiles.sample(GCDimensions.GANYMEDE, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot callisto = PlanetaryHazardProfiles.sample(GCDimensions.CALLISTO, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        if (!(io.radiationMSvPerHour() >= 499.0F
                && europa.radiationMSvPerHour() >= 224.0F
                && ganymede.radiationMSvPerHour() >= 3.4F
                && callisto.radiationMSvPerHour() <= 0.02F)) {
            throw new GameTestAssertException("Jovian radiation hierarchy mismatch: Io=" + io.radiationMSvPerHour()
                    + ", Europa=" + europa.radiationMSvPerHour()
                    + ", Ganymede=" + ganymede.radiationMSvPerHour()
                    + ", Callisto=" + callisto.radiationMSvPerHour());
        }

        // 7. Titan dense cold atmosphere (1.45 atm, safe pressure) vs Triton coldest vacuum (-235..-238C)
        EnvironmentSnapshot titan = PlanetaryHazardProfiles.sample(GCDimensions.TITAN, null, 80.0D, 0.5F, true, 1.0F, 0.0F);
        EnvironmentSnapshot triton = PlanetaryHazardProfiles.sample(GCDimensions.TRITON, null, 80.0D, 0.0F, true, 1.0F, 0.0F);
        if (titan.vacuum() || titan.hyperbaric() || Math.abs(titan.pressureAtm() - 1.45F) > 0.05F || titan.ambientTempC() > -175.0F) {
            throw new GameTestAssertException("Titan profile mismatch: " + titan);
        }
        if (!triton.vacuum() || triton.ambientTempC() > -234.0F) {
            throw new GameTestAssertException("Triton profile mismatch: " + triton);
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testDamageTypesAndDimensionTagsRegistered(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        Registry<DamageType> damageTypes = registries.registryOrThrow(Registries.DAMAGE_TYPE);
        for (var key : new net.minecraft.resources.ResourceKey[]{
                GCDamageTypes.HYPOTHERMIA,
                GCDamageTypes.HYPERTHERMIA,
                GCDamageTypes.DECOMPRESSION,
                GCDamageTypes.HYPERBARIC_CRUSH,
                GCDamageTypes.RADIATION
        }) {
            if (!damageTypes.containsKey(key)) {
                throw new GameTestAssertException("Missing registered DamageType: " + key.location());
            }
        }

        Registry<DimensionType> dimTypes = registries.registryOrThrow(Registries.DIMENSION_TYPE);
        Holder<DimensionType> mercury = dimTypes.getHolderOrThrow(GCDimensionTypes.MERCURY);
        Holder<DimensionType> mars = dimTypes.getHolderOrThrow(GCDimensionTypes.MARS);
        if (!mercury.is(GCDimensionTypeTags.SPACE) || !mars.is(GCDimensionTypeTags.SPACE)) {
            throw new GameTestAssertException("Expected MERCURY and MARS to be tagged in GCDimensionTypeTags.SPACE");
        }
        if (!mercury.is(GCDimensionTypeTags.VACUUM) || !mercury.is(GCDimensionTypeTags.NO_WEATHER)) {
            throw new GameTestAssertException("Expected MERCURY to be tagged in VACUUM and NO_WEATHER");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testShelterPressurizedRoverAndRadioisotopeCore(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "gc_shelter_test");
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        player.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);

        // 1. Pressurized rover (CHASSIS_UTILITY_BUGGY = NASA SEV) neutralizes external hazards
        ModularVehicleEntity sev = GCEntityTypes.MODULAR_VEHICLE.create(level);
        if (sev == null) {
            throw new GameTestAssertException("Failed to create pressurized ModularVehicleEntity");
        }
        try {
            sev.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            sev.setConfiguration(VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_UTILITY_BUGGY));
            level.addFreshEntity(sev);
            if (!sev.isPressurizedCabin()) {
                throw new GameTestAssertException("Expected NASA SEV (CHASSIS_UTILITY_BUGGY) to report isPressurizedCabin=true");
            }
            player.startRiding(sev, true);
            if (!PlayerEnvironmentManager.isInsidePressurizedCabin(player)) {
                throw new GameTestAssertException("Expected player inside pressurized SEV to be recognized as sheltered");
            }
            EnvironmentSnapshot insideSev = PlayerEnvironmentManager.evaluateEnvironment(level, player);
            if (!insideSev.sheltered() || Math.abs(insideSev.ambientTempC() - 21.0F) > 0.1F
                    || Math.abs(insideSev.pressureAtm() - 1.0F) > 0.01F) {
                throw new GameTestAssertException("Pressurized cabin must normalize temp=21C, pressure=1.0atm, got " + insideSev);
            }
            player.stopRiding();

            // 2. Open-air Scout Rover is NOT pressurized
            ModularVehicleEntity lrv = GCEntityTypes.MODULAR_VEHICLE.create(level);
            if (lrv == null) {
                throw new GameTestAssertException("Failed to create open-air ModularVehicleEntity");
            }
            try {
                lrv.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                lrv.setConfiguration(VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_SCOUT_ROVER));
                level.addFreshEntity(lrv);
                player.startRiding(lrv, true);
                if (PlayerEnvironmentManager.isInsidePressurizedCabin(player)) {
                    throw new GameTestAssertException("Open-air Scout Rover must NOT count as a pressurized cabin");
                }
                player.stopRiding();
            } finally {
                lrv.discard();
            }

            // 3. Unshielded RADIOISOTOPE_CORE in inventory emits +12 mSv/h locally
            player.getInventory().setItem(0, new ItemStack(GCItems.RADIOISOTOPE_CORE));
            EnvironmentSnapshot withCore = PlayerEnvironmentManager.evaluateEnvironment(level, player);
            if (withCore.radiationMSvPerHour() < PlayerEnvironmentManager.RADIOISOTOPE_CORE_RAD_MSV_H - 0.1F) {
                throw new GameTestAssertException("Expected RADIOISOTOPE_CORE to add +12 mSv/h, got " + withCore.radiationMSvPerHour());
            }

            // 4. Roofed sealed habitat regression test (non-default-breathable Moon level + solid roof + breathable eye pos)
            ServerLevel moonLevel = level.getServer().getLevel(GCDimensions.MOON);
            if (moonLevel != null) {
                BlockPos basePos = new BlockPos(0, 120, 0);
                BlockPos eyeBlock = basePos.above();
                BlockPos roofBlock = basePos.above(3);
                var prevRoof = moonLevel.getBlockState(roofBlock);
                boolean prevBreathable = moonLevel.isBreathable(eyeBlock);
                try {
                    moonLevel.setBlockAndUpdate(roofBlock, Blocks.STONE.defaultBlockState());
                    moonLevel.setBreathable(eyeBlock, true);
                    ServerPlayer moonPlayer = createSurvivalPlayer(moonLevel, "gc_moon_sealed");
                    moonPlayer.setPos(basePos.getX() + 0.5D, basePos.getY(), basePos.getZ() + 0.5D);
                    EnvironmentSnapshot sealedMoon = PlayerEnvironmentManager.evaluateEnvironment(moonLevel, moonPlayer);
                    if (!sealedMoon.sheltered() || !sealedMoon.inShade()
                            || Math.abs(sealedMoon.ambientTempC() - 21.0F) > 0.1F
                            || Math.abs(sealedMoon.pressureAtm() - 1.0F) > 0.01F) {
                        throw new GameTestAssertException("Roofed sealed habitat on Moon must be sheltered=true (21C, 1.0atm), got " + sealedMoon);
                    }
                } finally {
                    moonLevel.setBreathable(eyeBlock, prevBreathable);
                    moonLevel.setBlockAndUpdate(roofBlock, prevRoof);
                }
            }

            helper.succeed();
        } finally {
            player.stopRiding();
            sev.discard();
            PlayerEnvironmentManager.onPlayerDisconnect(player.getUUID());
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testDifficultyScalingEasyVsNormalVsHardcore(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer easyPlayer = createSurvivalPlayer(level, "gc_easy_test");
        ServerPlayer normalPlayer = createSurvivalPlayer(level, "gc_normal_test");
        ServerPlayer hardcorePlayer = createSurvivalPlayer(level, "gc_hard_test");

        try {
            // 1. Vacuum + Cryogenic + High Radiation (Io-like exposed environment)
            EnvironmentSnapshot ioHazard = new EnvironmentSnapshot(-160.0F, 0.0F, 500.0F, false, true, false, false, 1.0F);
            // Run 5 steps (50 ticks): Hardcore grace (40t) triggers decompression damage; Easy (200t) and Normal (160t) do not yet!
            for (int step = 0; step < 6; step++) {
                PlayerEnvironmentManager.applyStep(level, easyPlayer, ioHazard, GCModDifficulty.EASY, step);
                PlayerEnvironmentManager.applyStep(level, normalPlayer, ioHazard, GCModDifficulty.NORMAL, step);
                PlayerEnvironmentManager.applyStep(level, hardcorePlayer, ioHazard, GCModDifficulty.HARDCORE, step);
            }

            PlayerEnvironmentAttachment easyState = PlayerEnvironmentManager.getState(easyPlayer);
            PlayerEnvironmentAttachment normalState = PlayerEnvironmentManager.getState(normalPlayer);
            PlayerEnvironmentAttachment hardcoreState = PlayerEnvironmentManager.getState(hardcorePlayer);

            // Body temp drop: Hardcore drops colder than Normal, which drops colder than Easy
            if (!(hardcoreState.bodyTempC() < normalState.bodyTempC() && normalState.bodyTempC() < easyState.bodyTempC())) {
                throw new GameTestAssertException("Expected Hardcore < Normal < Easy bodyTempC under extreme cold: "
                        + hardcoreState.bodyTempC() + ", " + normalState.bodyTempC() + ", " + easyState.bodyTempC());
            }

            // Radiation accumulation: Hardcore (1.6x) > Normal (1.0x) > Easy (0.35x)
            if (!(hardcoreState.accumulatedDoseMSv() > normalState.accumulatedDoseMSv()
                    && normalState.accumulatedDoseMSv() > easyState.accumulatedDoseMSv())) {
                throw new GameTestAssertException("Expected Hardcore > Normal > Easy radiation dose: "
                        + hardcoreState.accumulatedDoseMSv() + ", " + normalState.accumulatedDoseMSv() + ", " + easyState.accumulatedDoseMSv());
            }

            // Hardcore must already have taken decompression damage at 50-60 ticks (grace=40t), whereas Easy/Normal did not yet
            if (!(hardcorePlayer.getHealth() < hardcorePlayer.getMaxHealth())) {
                throw new GameTestAssertException("Expected Hardcore player to take decompression damage past 40t grace"
                        + " (hp=" + hardcorePlayer.getHealth() + "/" + hardcorePlayer.getMaxHealth()
                        + ", grace=" + hardcoreState.pressureGraceTicks()
                        + ", creative=" + hardcorePlayer.isCreative()
                        + ", invuln=" + hardcorePlayer.isInvulnerable() + ")");
            }
            if (easyPlayer.getHealth() < easyPlayer.getMaxHealth()) {
                throw new GameTestAssertException("Expected Easy player to still be within 200t pressure grace");
            }

            // 2. Shelter recovery & radiation decay: Easy decays fast (15/s), Normal decays slowly (2.5/s), Hardcore persists (0/s)!
            float prevEasyDose = easyState.accumulatedDoseMSv();
            float prevNormalDose = normalState.accumulatedDoseMSv();
            float prevHardcoreDose = hardcoreState.accumulatedDoseMSv();

            EnvironmentSnapshot shelter = new EnvironmentSnapshot(21.0F, 1.0F, 0.0F, true, false, false, true, 0.15F);
            PlayerEnvironmentManager.applyStep(level, easyPlayer, shelter, GCModDifficulty.EASY, 10);
            PlayerEnvironmentManager.applyStep(level, normalPlayer, shelter, GCModDifficulty.NORMAL, 10);
            PlayerEnvironmentManager.applyStep(level, hardcorePlayer, shelter, GCModDifficulty.HARDCORE, 10);

            float afterEasyDose = PlayerEnvironmentManager.getState(easyPlayer).accumulatedDoseMSv();
            float afterNormalDose = PlayerEnvironmentManager.getState(normalPlayer).accumulatedDoseMSv();
            float afterHardcoreDose = PlayerEnvironmentManager.getState(hardcorePlayer).accumulatedDoseMSv();

            if (!(afterEasyDose < prevEasyDose && afterNormalDose < prevNormalDose
                    && (prevEasyDose - afterEasyDose) > (prevNormalDose - afterNormalDose))) {
                throw new GameTestAssertException("Expected Easy radiation decay > Normal decay in shelter");
            }
            if (Math.abs(afterHardcoreDose - prevHardcoreDose) > 1.0E-4F) {
                throw new GameTestAssertException("Expected Hardcore radiation dose to persist (0 passive decay), was "
                        + prevHardcoreDose + " -> " + afterHardcoreDose);
            }

            // 3. Hardcore radiation > 700 mSv applies temporary max-health reduction modifier AND deals radiation damage on phase 2 (stepIndex % 3 == 2)
            hardcorePlayer.setAttached(GCAttachments.PLAYER_ENVIRONMENT, new PlayerEnvironmentAttachment(37.0F, 0, 750.0F));
            hardcorePlayer.invulnerableTime = 0;
            float hpBeforeRad = hardcorePlayer.getHealth();
            PlayerEnvironmentManager.applyStep(level, hardcorePlayer, shelter, GCModDifficulty.HARDCORE, 11);
            AttributeInstance maxHp = hardcorePlayer.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp == null || !maxHp.hasModifier(Constant.id("radiation_sickness"))) {
                throw new GameTestAssertException("Expected Hardcore dose > 700 mSv to apply radiation_sickness max-health modifier");
            }
            if (!(hardcorePlayer.getHealth() < hpBeforeRad)) {
                throw new GameTestAssertException("Expected Hardcore radiation > 700 mSv to deal damage on radiation phase");
            }

            helper.succeed();
        } finally {
            PlayerEnvironmentManager.onPlayerRespawn(easyPlayer);
            PlayerEnvironmentManager.onPlayerRespawn(normalPlayer);
            PlayerEnvironmentManager.onPlayerRespawn(hardcorePlayer);
            PlayerEnvironmentManager.onPlayerDisconnect(easyPlayer.getUUID());
            PlayerEnvironmentManager.onPlayerDisconnect(normalPlayer.getUUID());
            PlayerEnvironmentManager.onPlayerDisconnect(hardcorePlayer.getUUID());
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testRespawnResetsEnvironmentAttachmentNoDeathLoop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "gc_respawn_test");

        try {
            // Put player into critical hypothermia + decompression + severe hardcore radiation sickness
            player.setAttached(GCAttachments.PLAYER_ENVIRONMENT, new PlayerEnvironmentAttachment(29.0F, 180, 900.0F));
            EnvironmentSnapshot shelter = new EnvironmentSnapshot(21.0F, 1.0F, 0.0F, true, false, false, true, 0.15F);
            PlayerEnvironmentManager.applyStep(level, player, shelter, GCModDifficulty.HARDCORE, 1);

            // Simulate respawn
            PlayerEnvironmentManager.onPlayerRespawn(player);
            PlayerEnvironmentAttachment reset = PlayerEnvironmentManager.getState(player);
            if (Math.abs(reset.bodyTempC() - 37.0F) > 1.0E-4F
                    || reset.pressureGraceTicks() != 0
                    || reset.accumulatedDoseMSv() != 0.0F) {
                throw new GameTestAssertException("Respawn did not reset PlayerEnvironmentAttachment cleanly: " + reset);
            }
            AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null && maxHp.hasModifier(Constant.id("radiation_sickness"))) {
                throw new GameTestAssertException("Respawn failed to remove radiation_sickness max-health penalty");
            }

            helper.succeed();
        } finally {
            PlayerEnvironmentManager.onPlayerDisconnect(player.getUUID());
        }
    }
}
