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
import dev.galacticraft.api.suit.AcidProtection;
import dev.galacticraft.api.suit.SpaceSuitTier;
import dev.galacticraft.api.suit.SuitClass;
import dev.galacticraft.api.suit.SuitProtectionProfile;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.attachments.PlayerEnvironmentAttachment;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.content.GCAccessorySlots;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.environment.EnvironmentSnapshot;
import dev.galacticraft.mod.environment.PlayerEnvironmentManager;
import dev.galacticraft.mod.events.GCVenusAtmosphereHandler;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.UUID;

/**
 * Headless GameTest suite for Plan 14 Phase 2 (Dual-Line IVA + EVA 3D Space Suits):
 * piece scaling (1/4..4/4), IVA vacuum bailout vs continuous EVA vacuum rating, non-vacuum
 * atmospheres (Titan / Venus upper clouds), gravity-scaled EVA weight penalty vs 0% IVA,
 * visor open/close + hasMask integration, GearInventory 12-slot module bays, anti-radiation
 * consumables, slot-0 InfiniteOxygenTankItem fix, and legacy item world-load compatibility.
 */
@SuppressWarnings("UnstableApiUsage")
public class SpaceSuitProtectionTestSuite implements GalacticraftGameTest {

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
        for (int i = 0; i < 65; i++) {
            player.tick();
        }
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        return player;
    }

    private static void equipFullSet(ServerPlayer player, Item helm, Item chest, Item legs, Item boots) {
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helm));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
    }

    private static void clearArmor(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testPieceScalingAndHermeticSeal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "SuitScaleTester");

        // 1/4 piece -> 20% scaling, not hermetic
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GCItems.EVA_ORBITAL_HELMET));
        SuitProtectionProfile p1 = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D);
        if (p1.equippedSuitPieces() != 1 || p1.hermeticSeal() || p1.isProtectedFromVacuum()
                || Math.abs(p1.radiationShielding() - (0.25F * 0.20F)) > 0.005F) {
            throw new GameTestAssertException("Expected 1/4 scaling=20% and unsealed, got " + p1);
        }

        // 2/4 pieces -> 45% scaling, not hermetic
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE));
        SuitProtectionProfile p2 = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D);
        if (p2.equippedSuitPieces() != 2 || p2.hermeticSeal()
                || Math.abs(p2.radiationShielding() - (0.25F * 0.45F)) > 0.005F) {
            throw new GameTestAssertException("Expected 2/4 scaling=45% and unsealed, got " + p2);
        }

        // 3/4 pieces -> 70% scaling, still not hermetic
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(GCItems.EVA_ORBITAL_LEGGINGS));
        SuitProtectionProfile p3 = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D);
        if (p3.equippedSuitPieces() != 3 || p3.hermeticSeal()
                || Math.abs(p3.radiationShielding() - (0.25F * 0.70F)) > 0.005F) {
            throw new GameTestAssertException("Expected 3/4 scaling=70% and unsealed, got " + p3);
        }

        // 4/4 pieces -> 100% scaling + hermetic + vacuum rated
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(GCItems.EVA_ORBITAL_BOOTS));
        SuitProtectionProfile p4 = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D);
        if (p4.equippedSuitPieces() != 4 || !p4.hermeticSeal() || !p4.isProtectedFromVacuum()
                || Math.abs(p4.radiationShielding() - 0.25F) > 0.005F
                || Math.abs(p4.minSafeTempC() - (-120.0F)) > 0.1F
                || Math.abs(p4.maxSafeTempC() - 120.0F) > 0.1F) {
            throw new GameTestAssertException("Expected 4/4 EVA Orbital to be 100% hermetic vacuum-rated, got " + p4);
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testIvaVacuumBailoutVsEvaContinuousVacuumAndAtmospheres(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer ivaPlayer = createSurvivalPlayer(level, "IvaBailoutTester");
        equipFullSet(ivaPlayer, GCItems.IVA_FLIGHT_HELMET, GCItems.IVA_FLIGHT_CHESTPLATE,
                GCItems.IVA_FLIGHT_LEGGINGS, GCItems.IVA_FLIGHT_BOOTS);

        SuitProtectionProfile ivaProfile = SuitProtectionCalculator.calculate(ivaPlayer, GCDimensions.MOON, 80.0D);
        if (ivaProfile.dominantClass() != SuitClass.IVA || ivaProfile.isProtectedFromVacuum()
                || Math.abs(ivaProfile.vacuumBailoutMultiplier() - 3.0F) > 0.01F) {
            throw new GameTestAssertException("Expected IVA Flight to have 3x vacuum bailout and not vacuum-rated, got " + ivaProfile);
        }

        // Lunar vacuum at safe 20C temp so only vacuum decompression is tested
        EnvironmentSnapshot vacuumSnap = new EnvironmentSnapshot(20.0F, 0.0F, 0.0F, false, true, false, false, 1.0F);
        float startHp = ivaPlayer.getHealth();
        // Normal grace = 160 ticks; 3x IVA bailout = 480 ticks (48 steps).
        // After 25 steps (250 ticks > 160 normal grace, < 480 IVA bailout), IVA player must still take ZERO damage!
        for (int step = 0; step < 25; step++) {
            PlayerEnvironmentManager.applyStep(level, ivaPlayer, vacuumSnap, GCModDifficulty.NORMAL, step);
        }
        if (ivaPlayer.getHealth() < startHp) {
            throw new GameTestAssertException("IVA 3x vacuum bailout failed: player took premature damage at 250 ticks");
        }
        // Continue past 480 ticks -> player must now take real decompression damage
        for (int step = 25; step < 60; step++) {
            ivaPlayer.invulnerableTime = 0;
            PlayerEnvironmentManager.applyStep(level, ivaPlayer, vacuumSnap, GCModDifficulty.NORMAL, step);
        }
        if (ivaPlayer.getHealth() >= startHp) {
            throw new GameTestAssertException("IVA player should take decompression damage after 3x bailout expires");
        }

        // Compare against full EVA Orbital in the exact same vacuum: 0 damage after 60 steps!
        ServerPlayer evaPlayer = createSurvivalPlayer(level, "EvaVacuumTester");
        equipFullSet(evaPlayer, GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE,
                GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS);
        float evaStartHp = evaPlayer.getHealth();
        for (int step = 0; step < 60; step++) {
            PlayerEnvironmentManager.applyStep(level, evaPlayer, vacuumSnap, GCModDifficulty.NORMAL, step);
        }
        if (evaPlayer.getHealth() < evaStartHp) {
            throw new GameTestAssertException("Full EVA Orbital should survive vacuum indefinitely without damage");
        }

        // IVA Atmospheric + Cryo Heater on Titan (-179C, 1.45 atm) & Venus Upper Clouds (Y=220, acid)
        ServerPlayer atmosPlayer = createSurvivalPlayer(level, "IvaAtmosTester");
        equipFullSet(atmosPlayer, GCItems.IVA_ATMOS_HELMET, GCItems.IVA_ATMOS_CHESTPLATE,
                GCItems.IVA_ATMOS_LEGGINGS, GCItems.IVA_ATMOS_BOOTS);
        atmosPlayer.galacticraft$getGearInv().setItem(GCAccessorySlots.SUIT_MODULE_THERMAL_SLOT, new ItemStack(GCItems.CRYO_HEATER_MODULE));
        SuitProtectionProfile titanProfile = SuitProtectionCalculator.calculate(atmosPlayer, GCDimensions.TITAN, 80.0D);
        if (!titanProfile.isProtectedFromTemperature(-179.0F) || !titanProfile.isProtectedFromHyperbaric(1.45F)) {
            throw new GameTestAssertException("IVA Atmospheric + Cryo Heater should protect on Titan (-179C, 1.45 atm), got " + titanProfile);
        }
        if (!titanProfile.isProtectedFromAcid(true) || titanProfile.isProtectedFromAcid(false)) {
            throw new GameTestAssertException("IVA Atmospheric should have PARTIAL acid protection (upper clouds only)");
        }
        atmosPlayer.setPos(0.0D, 220.0D, 0.0D);
        if (!GCVenusAtmosphereHandler.isProtected(atmosPlayer)) {
            throw new GameTestAssertException("IVA Atmospheric should be acid-protected in Venus Upper Clouds (Y >= 200)");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testEvaGravityScaledWeightVsIvaZeroPenalty(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "SuitWeightTester");
        EnvironmentSnapshot earthSnap = new EnvironmentSnapshot(21.0F, 1.0F, 0.0F, false, false, false, false, 1.0F);

        // 1. Full IVA Flight at 1.0g Overworld -> ZERO speed penalty
        equipFullSet(player, GCItems.IVA_FLIGHT_HELMET, GCItems.IVA_FLIGHT_CHESTPLATE,
                GCItems.IVA_FLIGHT_LEGGINGS, GCItems.IVA_FLIGHT_BOOTS);
        PlayerEnvironmentManager.applyStep(level, player, earthSnap, GCModDifficulty.NORMAL, 0);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(PlayerEnvironmentManager.SUIT_WEIGHT_MODIFIER_ID)) {
            throw new GameTestAssertException("IVA suit must have 0% movement speed penalty");
        }

        // 2. Full EVA Orbital at 1.0g -> -10% penalty
        equipFullSet(player, GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE,
                GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS);
        PlayerEnvironmentManager.applyStep(level, player, earthSnap, GCModDifficulty.NORMAL, 1);
        AttributeModifier modT1 = speed.getModifier(PlayerEnvironmentManager.SUIT_WEIGHT_MODIFIER_ID);
        if (modT1 == null || Math.abs(modT1.amount() - (-0.10D)) > 0.01D) {
            throw new GameTestAssertException("Expected EVA Orbital weight penalty -0.10 at 1g, got " + modT1);
        }

        // 3. Full EVA Hyperbaric Hazard (T3) at 1.0g -> -20% penalty (heaviest)
        equipFullSet(player, GCItems.HYPERBARIC_HAZARD_HELMET, GCItems.HYPERBARIC_HAZARD_CHESTPLATE,
                GCItems.HYPERBARIC_HAZARD_LEGGINGS, GCItems.HYPERBARIC_HAZARD_BOOTS);
        PlayerEnvironmentManager.applyStep(level, player, earthSnap, GCModDifficulty.NORMAL, 2);
        AttributeModifier modT3 = speed.getModifier(PlayerEnvironmentManager.SUIT_WEIGHT_MODIFIER_ID);
        if (modT3 == null || Math.abs(modT3.amount() - (-0.20D)) > 0.01D) {
            throw new GameTestAssertException("Expected EVA Hyperbaric weight penalty -0.20 at 1g, got " + modT3);
        }

        // 4. Full EVA Mk.IV Deep-Space (T4) at 1.0g -> -15% penalty (lighter than T3!)
        equipFullSet(player, GCItems.MK4_DEEP_SPACE_HELMET, GCItems.MK4_DEEP_SPACE_CHESTPLATE,
                GCItems.MK4_DEEP_SPACE_LEGGINGS, GCItems.MK4_DEEP_SPACE_BOOTS);
        PlayerEnvironmentManager.applyStep(level, player, earthSnap, GCModDifficulty.NORMAL, 3);
        AttributeModifier modT4 = speed.getModifier(PlayerEnvironmentManager.SUIT_WEIGHT_MODIFIER_ID);
        if (modT4 == null || Math.abs(modT4.amount() - (-0.15D)) > 0.01D) {
            throw new GameTestAssertException("Expected EVA Mk.IV weight penalty -0.15 at 1g, got " + modT4);
        }

        // 5. Removing EVA suit immediately removes weight modifier
        clearArmor(player);
        PlayerEnvironmentManager.applyStep(level, player, earthSnap, GCModDifficulty.NORMAL, 4);
        if (speed.hasModifier(PlayerEnvironmentManager.SUIT_WEIGHT_MODIFIER_ID)) {
            throw new GameTestAssertException("Suit weight modifier was not removed after unequipping EVA armor");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testVisorToggleAndIntegratedHasMask(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "VisorTester");
        equipFullSet(player, GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE,
                GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS);

        // Closed visor satisfies galacticraft$hasMask() without any Oxygen Mask in GearInventory slot 0
        PlayerVisorAttachment.setVisorOpen(player, false);
        if (!player.galacticraft$hasMask()) {
            throw new GameTestAssertException("Closed EVA helmet visor must satisfy galacticraft$hasMask()");
        }
        SuitProtectionProfile closedProfile = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D);
        if (!closedProfile.hermeticSeal() || !closedProfile.isProtectedFromVacuum()) {
            throw new GameTestAssertException("Expected hermetic vacuum protection with closed visor");
        }

        // Opening visor breaks facial seal and disables integrated mask
        PlayerVisorAttachment.setVisorOpen(player, true);
        if (player.galacticraft$hasMask()) {
            throw new GameTestAssertException("Open helmet visor must NOT satisfy galacticraft$hasMask()");
        }
        SuitProtectionProfile openProfile = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D);
        if (openProfile.hermeticSeal() || openProfile.isProtectedFromVacuum()) {
            throw new GameTestAssertException("Open visor must break hermetic/vacuum seal");
        }

        // Stepping into vacuum with open visor immediately increments pressure grace ticks
        EnvironmentSnapshot vacSnap = new EnvironmentSnapshot(20.0F, 0.0F, 0.0F, false, true, false, false, 1.0F);
        PlayerEnvironmentAttachment state = PlayerEnvironmentManager.applyStep(level, player, vacSnap, GCModDifficulty.NORMAL, 0);
        if (state.pressureGraceTicks() <= 0) {
            throw new GameTestAssertException("Expected open visor in vacuum to accumulate pressure grace breach ticks");
        }

        // Regression test: saving/reloading NBT with closed-visor helmet must NOT poison DATA_HAS_MASK_ID
        PlayerVisorAttachment.setVisorOpen(player, false);
        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        player.addAdditionalSaveData(saved);
        player.readAdditionalSaveData(saved);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        if (player.galacticraft$hasMask()) {
            throw new GameTestAssertException("NBT save/load poisoned DATA_HAS_MASK_ID after removing SpaceSuit helmet!");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testGearInventory12SlotsModulesStackingAndRadCap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "ModuleTester");
        Container gearInv = player.galacticraft$getGearInv();
        if (gearInv.getContainerSize() != 12) {
            throw new GameTestAssertException("GearInventory MUST remain strictly 12 slots, found " + gearInv.getContainerSize());
        }

        // Equip EVA Cryo-Thermal (T2: -220..+280C, 15 atm, 55% rad, PARTIAL acid) + 4 modules in slots 8..11
        equipFullSet(player, GCItems.CRYO_THERMAL_HELMET, GCItems.CRYO_THERMAL_CHESTPLATE,
                GCItems.CRYO_THERMAL_LEGGINGS, GCItems.CRYO_THERMAL_BOOTS);
        gearInv.setItem(GCAccessorySlots.SUIT_MODULE_PRESSURE_SLOT, new ItemStack(GCItems.PRESSURE_SEAL_MK2));
        gearInv.setItem(GCAccessorySlots.SUIT_MODULE_THERMAL_SLOT, new ItemStack(GCItems.THERMAL_REGULATOR_MK2));
        gearInv.setItem(GCAccessorySlots.SUIT_MODULE_RADIATION_SLOT, new ItemStack(GCItems.RADIATION_SHIELD_MK2));
        gearInv.setItem(GCAccessorySlots.SUIT_MODULE_AUXILIARY_SLOT, new ItemStack(GCItems.ACID_NEUTRALIZER_MODULE));

        SuitProtectionProfile upgraded = SuitProtectionCalculator.calculate(player, GCDimensions.VENUS, 80.0D);
        if (upgraded.minSafeTempC() > -379.0F || upgraded.maxSafeTempC() < 439.0F
                || upgraded.maxSafePressureAtm() < 164.0F
                || Math.abs(upgraded.radiationShielding() - 0.85F) > 0.005F
                || upgraded.acidProtection() != AcidProtection.FULL) {
            throw new GameTestAssertException("Suit modules did not stack properly on Cryo-Thermal EVA: " + upgraded);
        }

        // Equip Mk.IV Deep-Space (98% rad) + Radiation Shield Mk.II (+30%) -> must cap cleanly at 99.5%
        equipFullSet(player, GCItems.MK4_DEEP_SPACE_HELMET, GCItems.MK4_DEEP_SPACE_CHESTPLATE,
                GCItems.MK4_DEEP_SPACE_LEGGINGS, GCItems.MK4_DEEP_SPACE_BOOTS);
        SuitProtectionProfile capped = SuitProtectionCalculator.calculate(player, GCDimensions.IO, 80.0D);
        if (Math.abs(capped.radiationShielding() - SuitProtectionProfile.MAX_RADIATION_SHIELDING) > 0.0005F) {
            throw new GameTestAssertException("Expected radiation shielding cap at 99.5%, got " + capped.radiationShielding());
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testAntiRadiationConsumables(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "AntiRadTester");
        player.setAttached(GCAttachments.PLAYER_ENVIRONMENT, PlayerEnvironmentAttachment.clamped(37.0F, 0, 750.0F));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));

        // 1. Anti-Radiation Pill removes 250 mSv (750 -> 500) and consumes 1 item
        ItemStack pillStack = new ItemStack(GCItems.ANTI_RADIATION_PILL, 3);
        pillStack.finishUsingItem(level, player);
        float doseAfterPill = PlayerEnvironmentManager.getState(player).accumulatedDoseMSv();
        if (Math.abs(doseAfterPill - 500.0F) > 0.5F || pillStack.getCount() != 2) {
            throw new GameTestAssertException("Expected Anti-Radiation Pill to drop dose to 500 mSv & count 2, got dose="
                    + doseAfterPill + ", count=" + pillStack.getCount());
        }

        // 2. Rad-Away Injector removes up to 600 mSv (500 -> 0) and purges WEAKNESS + CONFUSION
        ItemStack injectorStack = new ItemStack(GCItems.RAD_AWAY_INJECTOR, 2);
        injectorStack.finishUsingItem(level, player);
        float doseAfterInjector = PlayerEnvironmentManager.getState(player).accumulatedDoseMSv();
        if (doseAfterInjector > 0.1F || injectorStack.getCount() != 1
                || player.hasEffect(MobEffects.WEAKNESS) || player.hasEffect(MobEffects.CONFUSION)) {
            throw new GameTestAssertException("Expected Rad-Away Injector to clear dose & debuffs, got dose="
                    + doseAfterInjector + ", weakness=" + player.hasEffect(MobEffects.WEAKNESS));
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testSlot0InfiniteOxygenTankBugfix(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "Slot0InfTankTester");

        // Equip EVA helmet (closed visor -> hasMask=true), O2 Gear, and Infinite Oxygen Tank strictly in TANK SLOT 0 (Gear slot 2)
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GCItems.EVA_ORBITAL_HELMET));
        Container gearInv = player.galacticraft$getGearInv();
        gearInv.setItem(GCAccessorySlots.OXYGEN_GEAR_SLOT, new ItemStack(GCItems.OXYGEN_GEAR));
        gearInv.setItem(GCAccessorySlots.OXYGEN_TANK_1_SLOT, new ItemStack(GCItems.INFINITE_OXYGEN_TANK));
        gearInv.setItem(GCAccessorySlots.OXYGEN_TANK_2_SLOT, ItemStack.EMPTY);

        if (!player.galacticraft$hasMaskAndGear()) {
            throw new GameTestAssertException("Expected EVA closed visor + O2 Gear to satisfy hasMaskAndGear()");
        }
        Container tanks = player.galacticraft$getOxygenTanks();
        if (!tanks.getItem(0).is(GCItems.INFINITE_OXYGEN_TANK) || !tanks.getItem(1).isEmpty()) {
            throw new GameTestAssertException("Infinite Oxygen Tank must be exclusively in oxygen tank slot 0");
        }

        // Verify direct air-supply replenishment when submerged / breathing via LivingEntityMixin#decreaseAirSupply
        ServerLevel moon = level.getServer().getLevel(GCDimensions.MOON);
        if (moon != null) {
            player.setServerLevel(moon);
        }
        player.setAirSupply(100);
        // Invoke protected decreaseAirSupply indirectly via baseTick in unbreathable Moon air
        for (int t = 0; t < 10; t++) {
            player.baseTick();
        }
        if (player.getAirSupply() <= 100) {
            throw new GameTestAssertException("Infinite Oxygen Tank in slot 0 failed to replenish air supply (air=" + player.getAirSupply() + ")");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testLegacyItemsRemainRegisteredForSaveCompatibility(GameTestHelper helper) {
        Item[] legacyItems = {
                GCItems.HEAVY_DUTY_HELMET, GCItems.DESH_CHESTPLATE, GCItems.TITANIUM_BOOTS,
                GCItems.THERMAL_PADDING_HELMET, GCItems.ISOTHERMAL_PADDING_CHESTPIECE
        };
        for (Item item : legacyItems) {
            if (BuiltInRegistries.ITEM.getKey(item) == null) {
                throw new GameTestAssertException("Legacy item missing from BuiltInRegistries.ITEM: " + item);
            }
        }
        // Verify all 6 SpaceSuitTier enum values are registered cleanly
        if (SpaceSuitTier.values().length != 6) {
            throw new GameTestAssertException("Expected 6 SpaceSuitTier values (2 IVA + 4 EVA)");
        }
        helper.succeed();
    }
}
