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

import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.entity.orbital.ZeroGPropulsionProvider;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.suit.AcidProtection;
import dev.galacticraft.api.suit.SuitProtectionProfile;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.content.GCAccessorySlots;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.block.entity.machine.AeroRefurbishmentBenchBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.FluidCanisterItem;
import dev.galacticraft.mod.content.item.FrequencyModuleItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.NitrogenTankItem;
import dev.galacticraft.mod.content.item.SensorGlassesItem;
import dev.galacticraft.mod.content.item.ShieldControllerItem;
import dev.galacticraft.mod.environment.EnvironmentSnapshot;
import dev.galacticraft.mod.environment.PlanetaryHazardProfiles;
import dev.galacticraft.mod.environment.PlayerEnvironmentManager;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.manual.ManualCatalog;
import dev.galacticraft.mod.manual.ManualEntry;
import dev.galacticraft.mod.manual.ManualManager;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Headless GameTest suite for Plan 14 Phase 4 and the realistic life-support gear overhaul:
 * <ul>
 *   <li>Aerospace Manual Phase 4 entries, Codec roundtrips, and related item reverse index.</li>
 *   <li>Diegetic suit sound event registrations in {@link GCSounds}.</li>
 *   <li>NASA SAFER EVA RCS propulsion provider, EVA-only constraint, and N2 vs O2 Isp burn.</li>
 *   <li>Powered Shield Controller requiring an equipped space suit and draining strictly under active hazards.</li>
 *   <li>EVA integrated PLSS without NBT poisoning, Frequency Module 16-channel persistence, and Sensor Glasses dual-slot wear.</li>
 *   <li>PR 63-65 regression guards (sun-angle dayFactor, unbreathable auto-visor, stack-1 repair split, suit vanilla durability bench repair).</li>
 * </ul>
 */
@SuppressWarnings("UnstableApiUsage")
public class Phase4PolishAndRealisticGearTestSuite implements GalacticraftGameTest {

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

    @GameTest(template = EMPTY_STRUCTURE)
    public void testPhase4ManualEntriesCodecAndRelatedItems(GameTestHelper helper) {
        List<ManualEntry> entries = ManualCatalog.builtInEntries();
        List<ResourceLocation> expectedIds = List.of(
                ManualCatalog.ENTRY_DIFFICULTY_PROFILES,
                ManualCatalog.ENTRY_PLANETARY_HAZARDS,
                ManualCatalog.ENTRY_SPACESUITS_AND_GEAR,
                ManualCatalog.ENTRY_PART_WEAR_MAINTENANCE
        );

        for (ResourceLocation id : expectedIds) {
            if (ManualManager.INSTANCE.get(id) == null) {
                throw new GameTestAssertException("Phase 4 ManualEntry missing from ManualManager: " + id);
            }
        }

        for (ManualEntry entry : entries) {
            DataResult<JsonElement> encoded = ManualEntry.CODEC.encodeStart(JsonOps.INSTANCE, entry);
            JsonElement json = encoded.result().orElseThrow(() ->
                    new GameTestAssertException("Failed to encode ManualEntry " + entry.id() + ": " + encoded.error()));
            DataResult<ManualEntry> decoded = ManualEntry.CODEC.parse(JsonOps.INSTANCE, json);
            ManualEntry roundtrip = decoded.result().orElseThrow(() ->
                    new GameTestAssertException("Failed to decode ManualEntry " + entry.id() + ": " + decoded.error()));
            if (!roundtrip.id().equals(entry.id()) || roundtrip.pages().size() != entry.pages().size()) {
                throw new GameTestAssertException("ManualEntry roundtrip mismatch for " + entry.id());
            }

            for (ResourceLocation itemId : entry.relatedItems()) {
                Item item = BuiltInRegistries.ITEM.get(itemId);
                if (item == Items.AIR) {
                    throw new GameTestAssertException("ManualEntry " + entry.id() + " references unknown item: " + itemId);
                }
            }
        }

        // Verify reverse item lookup for newly documented items
        for (Item item : List.of(
                GCItems.EVA_RCS_TANK,
                GCItems.SHIELD_CONTROLLER,
                GCItems.SENSOR_GLASSES,
                GCItems.AEROSPACE_REPAIR_KIT,
                GCItems.ANTI_RADIATION_PILL
        )) {
            Optional<ResourceLocation> hit = ManualManager.INSTANCE.findEntryForItem(item);
            if (hit.isEmpty()) {
                throw new GameTestAssertException("ManualManager reverse lookup missing for item: " + BuiltInRegistries.ITEM.getKey(item));
            }
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testPhase4SoundsRegistered(GameTestHelper helper) {
        List<SoundEvent> sounds = List.of(
                GCSounds.SUIT_GEIGER_CLICK,
                GCSounds.SUIT_DECOMPRESSION_ALARM,
                GCSounds.SUIT_THERMAL_ALERT,
                GCSounds.SUIT_REPAIR_TOOL,
                GCSounds.SUIT_VISOR_SEAL,
                GCSounds.SUIT_RCS_THRUSTER,
                GCSounds.SUIT_OXYGEN_LOW,
                GCSounds.SUIT_SHIELD_OVERLOAD
        );
        for (SoundEvent sound : sounds) {
            ResourceLocation key = BuiltInRegistries.SOUND_EVENT.getKey(sound);
            if (key == null || !key.getNamespace().equals("galacticraft") || !key.getPath().startsWith("suit.")) {
                throw new GameTestAssertException("Expected galacticraft:suit.* registration for sound: " + sound);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testEvaRcsPropulsionAndPropellantEfficiency(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "RcsTester");
        Container gear = player.galacticraft$getGearInv();

        // 1. Naked player cannot propel in open vacuum
        if (ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)) {
            throw new GameTestAssertException("Unarmored player without RCS must not be able to propel in vacuum");
        }

        // 2. IVA chestplate + fueled RCS pack -> still blocked (EVA chestplate required)
        equipFullSet(player, GCItems.IVA_FLIGHT_HELMET, GCItems.IVA_FLIGHT_CHESTPLATE, GCItems.IVA_FLIGHT_LEGGINGS, GCItems.IVA_FLIGHT_BOOTS);
        ItemStack n2Pack = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.NITROGEN);
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, n2Pack);
        if (ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)) {
            throw new GameTestAssertException("IVA chestplate must not mount/operate EVA RCS thruster pack");
        }

        // 3. EVA chestplate + empty RCS pack -> blocked
        equipFullSet(player, GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE, GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS);
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, new ItemStack(GCItems.EVA_RCS_TANK));
        if (ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)) {
            throw new GameTestAssertException("Empty EVA RCS pack must not propel in vacuum");
        }

        // 4. EVA chestplate + Nitrogen pack -> enabled, burns 100% Isp baseline
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, n2Pack);
        if (!ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)) {
            throw new GameTestAssertException("EVA chestplate + filled N2 RCS pack must enable 0g propulsion");
        }
        long beforeN2 = EvaRcsTankItem.getPropellantAmount(n2Pack);
        boolean burnedN2 = EvaRcsTankItem.consumePropellant(player, 1.0F, false, GCModDifficulty.NORMAL);
        long burnN2 = beforeN2 - EvaRcsTankItem.getPropellantAmount(n2Pack);
        if (!burnedN2 || burnN2 <= 0L) {
            throw new GameTestAssertException("N2 RCS pulse should consume propellant, burned=" + burnN2);
        }

        // 5. EVA chestplate + Oxygen emergency pack -> enabled, higher droplet burn (70% Isp)
        ItemStack o2Pack = EvaRcsTankItem.createFilledTank(GCItems.EVA_RCS_TANK, Gases.OXYGEN);
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, o2Pack);
        long beforeO2 = EvaRcsTankItem.getPropellantAmount(o2Pack);
        boolean burnedO2 = EvaRcsTankItem.consumePropellant(player, 1.0F, false, GCModDifficulty.NORMAL);
        long burnO2 = beforeO2 - EvaRcsTankItem.getPropellantAmount(o2Pack);
        if (!burnedO2 || burnO2 <= burnN2) {
            throw new GameTestAssertException("Emergency O2 RCS burn (" + burnO2 + ") must exceed N2 burn (" + burnN2 + ") due to 70% Isp");
        }

        // 6. Infinite RCS pack -> enabled and never drains; H toggle (rcsEnabled=false) cleanly disables propulsion
        ItemStack infPack = new ItemStack(GCItems.INFINITE_RCS_TANK);
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, infPack);
        if (!ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)
                || !EvaRcsTankItem.consumePropellant(player, 1.0F, true, GCModDifficulty.HARDCORE)) {
            throw new GameTestAssertException("Infinite EVA RCS pack must always operate on EVA suits");
        }
        PlayerVisorAttachment.setRcsEnabled(player, false);
        if (ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)) {
            throw new GameTestAssertException("Disabling EVA RCS via toggle must block open-vacuum propulsion");
        }
        PlayerVisorAttachment.setRcsEnabled(player, true);
        if (!ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)) {
            throw new GameTestAssertException("Re-enabling EVA RCS via toggle must restore open-vacuum propulsion");
        }

        // 7. Auxiliary Nitrogen Tank in Accessories extends EVA RCS reserve and drains FIRST
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, new ItemStack(GCItems.EVA_RCS_TANK)); // empty main RCS pack!
        ItemStack auxN2 = dev.galacticraft.mod.content.item.NitrogenTankItem.createFilled();
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START + 1, auxN2);
        if (!ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)) {
            throw new GameTestAssertException("Empty EVA RCS pack + filled Auxiliary Nitrogen Tank must enable propulsion");
        }
        long auxBefore = dev.galacticraft.mod.content.item.NitrogenTankItem.getNitrogenAmount(auxN2);
        boolean burnedAux = EvaRcsTankItem.consumePropellant(player, 1.0F, false, GCModDifficulty.NORMAL);
        long auxAfter = dev.galacticraft.mod.content.item.NitrogenTankItem.getNitrogenAmount(auxN2);
        if (!burnedAux || auxAfter >= auxBefore) {
            throw new GameTestAssertException("Expected EVA RCS to drain Auxiliary Nitrogen Tank first");
        }

        // 8. RcsRefillRecipe refills empty EVA_RCS_TANK from filled Nitrogen Tank and leaves empty remainder
        dev.galacticraft.mod.recipe.RcsRefillRecipe refillRecipe = new dev.galacticraft.mod.recipe.RcsRefillRecipe(
                net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        net.minecraft.world.item.crafting.CraftingInput craftIn = net.minecraft.world.item.crafting.CraftingInput.of(
                2, 1, List.of(new ItemStack(GCItems.EVA_RCS_TANK), dev.galacticraft.mod.content.item.NitrogenTankItem.createFilled()));
        if (!refillRecipe.matches(craftIn, level)) {
            throw new GameTestAssertException("RcsRefillRecipe must match empty EVA_RCS_TANK + filled NITROGEN_TANK");
        }
        ItemStack refilled = refillRecipe.assemble(craftIn, level.registryAccess());
        if (!EvaRcsTankItem.isUsingNitrogen(refilled) || EvaRcsTankItem.getPropellantAmount(refilled) != EvaRcsTankItem.DEFAULT_CAPACITY) {
            throw new GameTestAssertException("RcsRefillRecipe must output full N2 EVA_RCS_TANK");
        }
        var rem = refillRecipe.getRemainingItems(craftIn);
        if (rem.get(1).getItem() != GCItems.NITROGEN_TANK || dev.galacticraft.mod.content.item.NitrogenTankItem.getNitrogenAmount(rem.get(1)) != 0L) {
            throw new GameTestAssertException("RcsRefillRecipe must return drained NITROGEN_TANK as crafting remainder");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testShieldControllerRequiresSuitAndDrainsOnlyUnderActiveHazard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "ShieldTester");
        Container gear = player.galacticraft$getGearInv();

        // 1. Naked + charged Shield Controller -> NO naked vacuum immunity!
        ItemStack shield = ShieldControllerItem.createCharged();
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, shield);
        SuitProtectionProfile naked = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D);
        if (naked.isProtectedFromVacuum() || naked.maxSafeTempC() > 42.0F) {
            throw new GameTestAssertException("Naked Shield Controller must not grant vacuum/thermal god-mode: " + naked);
        }

        // 2. Full EVA Orbital + charged Shield Controller -> boosted envelope
        equipFullSet(player, GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE, GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS);
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, ItemStack.EMPTY);
        SuitProtectionProfile baseEva = SuitProtectionCalculator.calculate(player, GCDimensions.VENUS, 64.0D);
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START, shield);
        SuitProtectionProfile boostedEva = SuitProtectionCalculator.calculate(player, GCDimensions.VENUS, 64.0D);

        if (boostedEva.maxSafeTempC() < baseEva.maxSafeTempC() + ShieldControllerItem.EXTRA_HEAT_C - 0.1F
                || boostedEva.minSafeTempC() > baseEva.minSafeTempC() - ShieldControllerItem.EXTRA_COLD_C + 0.1F
                || boostedEva.maxSafePressureAtm() < baseEva.maxSafePressureAtm() + ShieldControllerItem.EXTRA_PRESSURE_ATM - 0.1F
                || boostedEva.radiationShielding() <= baseEva.radiationShielding()
                || boostedEva.acidProtection().ordinal() <= baseEva.acidProtection().ordinal()) {
            throw new GameTestAssertException("Powered Shield Controller failed to boost EVA envelope: base=" + baseEva + " boosted=" + boostedEva);
        }

        // 3. Safe sheltered environment -> zero energy drain
        ShieldControllerItem controller = (ShieldControllerItem) GCItems.SHIELD_CONTROLLER;
        long beforeSafe = controller.getStoredEnergy(shield);
        EnvironmentSnapshot safeSnap = new EnvironmentSnapshot(
                22.0F, 1.0F, 0.0F,
                true, false, false, true, 1.0F
        );
        PlayerEnvironmentManager.applyStep(level, player, safeSnap, GCModDifficulty.NORMAL, 1L);
        if (controller.getStoredEnergy(shield) != beforeSafe) {
            throw new GameTestAssertException("Shield Controller must not drain energy in safe sheltered air");
        }

        // 4. Active extreme Venus hazard exceeding EVA Orbital base envelope -> drains energy
        EnvironmentSnapshot venusExtreme = new EnvironmentSnapshot(
                360.0F, 92.0F, 0.05F,
                false, false, true, false, 0.0F
        );
        PlayerEnvironmentManager.applyStep(level, player, venusExtreme, GCModDifficulty.NORMAL, 2L);
        if (controller.getStoredEnergy(shield) >= beforeSafe) {
            throw new GameTestAssertException("Shield Controller must drain energy when actively mitigating hazard beyond base suit");
        }

        // 5. Depleted Shield Controller (0 gJ) drops all bonuses
        controller.setStoredEnergy(shield, 0L);
        SuitProtectionProfile depletedEva = SuitProtectionCalculator.calculate(player, GCDimensions.VENUS, 64.0D);
        if (Math.abs(depletedEva.maxSafeTempC() - baseEva.maxSafeTempC()) > 0.1F
                || depletedEva.acidProtection() != baseEva.acidProtection()) {
            throw new GameTestAssertException("Depleted Shield Controller must not provide bonuses");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testOxygenGearIntegratedPlssFrequencyAndSensorGlasses(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "GearTester");
        Container gear = player.galacticraft$getGearInv();

        // 1. EVA chestplate alone satisfies hasGear() without poisoning DATA_HAS_GEAR_ID
        if (player.galacticraft$hasGear()) {
            throw new GameTestAssertException("Unarmored player without Oxygen Gear must have hasGear()==false");
        }
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE));
        if (!player.galacticraft$hasGear()) {
            throw new GameTestAssertException("EVA chestplate must satisfy integrated PLSS hasGear()==true");
        }
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        if (player.galacticraft$hasGear()) {
            throw new GameTestAssertException("Removing EVA chestplate must revert hasGear()==false (no NBT/entityData poisoning)");
        }

        // 2. Frequency Module 16-channel cycling wraps 1..16 -> 1
        ItemStack freq = new ItemStack(GCItems.FREQUENCY_MODULE);
        if (FrequencyModuleItem.getChannel(freq) != 1) {
            throw new GameTestAssertException("Default Frequency Module channel must be 1");
        }
        for (int expected = 2; expected <= FrequencyModuleItem.MAX_CHANNEL; expected++) {
            int got = FrequencyModuleItem.cycleChannel(freq);
            if (got != expected) {
                throw new GameTestAssertException("Expected channel " + expected + ", got " + got);
            }
        }
        if (FrequencyModuleItem.cycleChannel(freq) != 1) {
            throw new GameTestAssertException("Channel 16 must wrap back to 1");
        }

        // 3. Sensor Glasses works in BOTH Helmet slot and Accessory slots 4..7
        if (SensorGlassesItem.isWearing(player)) {
            throw new GameTestAssertException("Player without Sensor Glasses should report isWearing()==false");
        }
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GCItems.SENSOR_GLASSES));
        if (!SensorGlassesItem.isWearing(player)) {
            throw new GameTestAssertException("Sensor Glasses in HEAD slot must report isWearing()==true");
        }
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GCItems.EVA_ORBITAL_HELMET));
        gear.setItem(GCAccessorySlots.ACCESSORY_SLOT_START + 1, new ItemStack(GCItems.SENSOR_GLASSES));
        if (!SensorGlassesItem.isWearing(player)) {
            throw new GameTestAssertException("Sensor Glasses in Accessory slot alongside EVA Helmet must report isWearing()==true");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testPr63To65RegressionFixes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "RegressionTester");

        // 1. Sun-angle dayFactor alignment (fixes 8x Moon day-length desync)
        float noon = PlanetaryHazardProfiles.computeDayFactorFromSunAngle(0.0F);
        float midnight = PlanetaryHazardProfiles.computeDayFactorFromSunAngle((float) Math.PI);
        float terminator = PlanetaryHazardProfiles.computeDayFactorFromSunAngle((float) (Math.PI * 0.5D));
        if (Math.abs(noon - 1.0F) > 0.01F || Math.abs(midnight - 0.0F) > 0.01F || Math.abs(terminator - 0.5F) > 0.02F) {
            throw new GameTestAssertException("Sun angle dayFactor mismatch: noon=" + noon + " mid=" + midnight + " term=" + terminator);
        }

        // 2. Auto-Visor must stay CLOSED in unbreathable pressurized atmospheres (e.g., Venus upper cloud deck)
        equipFullSet(player, GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE, GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS);
        player.setAttached(GCAttachments.PLAYER_VISOR, new PlayerVisorAttachment(false, true));
        EnvironmentSnapshot venusClouds = new EnvironmentSnapshot(
                35.0F, 1.0F, 0.01F,
                false, false, false, false, 0.0F
        );
        boolean prevBreathable = level.getDefaultBreathable();
        level.setDefaultBreathable(false);
        try {
            PlayerEnvironmentManager.applyStep(level, player, venusClouds, GCModDifficulty.NORMAL, 10L);
        } finally {
            level.setDefaultBreathable(prevBreathable);
        }
        PlayerVisorAttachment visorAfter = player.getAttachedOrCreate(GCAttachments.PLAYER_VISOR);
        if (visorAfter.visorOpen()) {
            throw new GameTestAssertException("Auto-Visor must NOT open in unbreathable atmosphere (Venus cloud deck)");
        }

        // 3. AerospaceRepairKitItem on stack of 16 worn wafers splits off 1 repaired wafer and preserves 15 worn
        ItemStack kit = new ItemStack(GCItems.AEROSPACE_REPAIR_KIT);
        int initialDamage = kit.getDamageValue();
        ItemStack wafers = new ItemStack(GCItems.BLUE_SOLAR_WAFER, 16);
        PartWearService.setIntegrity(wafers, 40.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, kit);
        player.setItemInHand(InteractionHand.OFF_HAND, wafers);
        kit.use(level, player, InteractionHand.MAIN_HAND);
        if (player.getMainHandItem().getDamageValue() != initialDamage + 1) {
            throw new GameTestAssertException("Expected repair kit to consume exactly 1 durability charge");
        }
        if (player.getOffhandItem().getCount() != 15) {
            throw new GameTestAssertException("Expected offhand worn stack to shrink from 16 to 15, got " + player.getOffhandItem().getCount());
        }
        boolean foundRepairedWafer = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack invStack = player.getInventory().getItem(i);
            if (invStack.is(GCItems.BLUE_SOLAR_WAFER) && invStack.getCount() == 1 && PartWearService.getIntegrity(invStack) >= 79.0F) {
                foundRepairedWafer = true;
                break;
            }
        }
        if (!foundRepairedWafer) {
            throw new GameTestAssertException("Expected 1 repaired BLUE_SOLAR_WAFER (~80% integrity) split into player inventory");
        }

        // 4. AeroRefurbishmentBenchBlockEntity repairs vanilla-damaged EVA armor even when PartIntegrity is 100%
        ItemStack damagedSuit = new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE);
        damagedSuit.setDamageValue(80);
        AeroRefurbishmentBenchBlockEntity.RefurbishPlan plan = AeroRefurbishmentBenchBlockEntity.evaluatePlan(
                damagedSuit, new ItemStack(GCItems.COMPRESSED_ALUMINUM)
        );
        if (plan == null || plan.outputStack().getDamageValue() != 0) {
            throw new GameTestAssertException("AeroRefurbishmentBench must recognize vanilla-damaged EVA suit armor as repairable");
        }

        // 5. Verify AcidProtection ordinal check used above is sane
        if (AcidProtection.FULL.ordinal() <= AcidProtection.PARTIAL.ordinal()) {
            throw new GameTestAssertException("AcidProtection tier ordering unexpected");
        }

        // 6. Infinite RCS pack must NOT be wearable; regular EVA RCS pack MUST be wearable
        if (PartWearService.isWearablePart(new ItemStack(GCItems.INFINITE_RCS_TANK))) {
            throw new GameTestAssertException("Creative INFINITE_RCS_TANK must not be flagged as wearable");
        }
        if (!PartWearService.isWearablePart(new ItemStack(GCItems.EVA_RCS_TANK))) {
            throw new GameTestAssertException("Survival EVA_RCS_TANK must be flagged as wearable");
        }

        // 7. Airless-body Sun vs Shadow must snap sharply (~285 C swing on Moon: +105 C sun vs -180 C shadow)
        EnvironmentSnapshot moonSun = PlanetaryHazardProfiles.sample(GCDimensions.MOON, null, 80.0D, 1.0F, true, 1.0F, 0.0F);
        EnvironmentSnapshot moonShadow = PlanetaryHazardProfiles.sample(GCDimensions.MOON, null, 80.0D, 1.0F, false, 0.15F, 0.0F);
        if (moonSun.ambientTempC() < 100.0F || moonShadow.ambientTempC() > -170.0F) {
            throw new GameTestAssertException("Expected abrupt Moon sun/shadow temperature swing, got sun="
                    + moonSun.ambientTempC() + " shadow=" + moonShadow.ambientTempC());
        }

        // 8. Upright EVA pose in 0g (shouldUseZeroGSwimPose must be false with EVA chestplate)
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE));
        if (dev.galacticraft.mod.content.entity.orbital.OrbitalZeroGMovementHelper.shouldUseZeroGSwimPose(player)) {
            throw new GameTestAssertException("EVA spacewalks must stay upright (shouldUseZeroGSwimPose == false)");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void testCryogenicGasPlantCanisterInputAndMultiTankFilling(GameTestHelper helper) {
        net.minecraft.core.BlockPos relPos = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(relPos, GCBlocks.CRYOGENIC_GAS_PLANT);
        net.minecraft.core.BlockPos absPos = helper.absolutePos(relPos);
        ServerLevel level = helper.getLevel();
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(absPos);
        if (!(level.getBlockEntity(absPos) instanceof CryogenicGasPlantBlockEntity be)) {
            throw new GameTestAssertException("Expected CryogenicGasPlantBlockEntity at placed CRYOGENIC_GAS_PLANT block");
        }
        var ticker = state.getTicker(level, GCBlockEntityTypes.CRYOGENIC_GAS_PLANT);
        if (ticker == null) {
            throw new GameTestAssertException("CryogenicGasPlant must expose a server BlockEntityTicker");
        }

        // Charge machine internal energy buffer
        be.energyStorage().setEnergy(be.energyStorage().getCapacity());

        // 1. Insert a Nitrogen canister into GAS_INPUT_SLOT and an empty Nitrogen Tank into TANK_FILL_SLOT
        ItemStack n2Canister = FluidCanisterItem.getFilledCanister(GCItems.FLUID_CANISTER, Gases.NITROGEN);
        setItemSlot(be.itemStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_SLOT), n2Canister);
        setItemSlot(be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT), new ItemStack(GCItems.NITROGEN_TANK));

        for (int i = 0; i < 5; i++) {
            ticker.tick(level, absPos, level.getBlockState(absPos), be);
        }

        ItemStack n2CanisterAfter = slotToStack(be.itemStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_SLOT));
        if (FluidCanisterItem.getStorage(n2CanisterAfter).getAmount() > 0L) {
            throw new GameTestAssertException("Cryogenic Gas Plant must drain Nitrogen canister from GAS_INPUT_SLOT into internal tank");
        }
        ItemStack n2TankAfter = slotToStack(be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT));
        long filledN2 = NitrogenTankItem.getNitrogenAmount(n2TankAfter);
        if (filledN2 <= 0L) {
            throw new GameTestAssertException("Cryogenic Gas Plant must pressurize NITROGEN_TANK with N2, got " + filledN2);
        }

        // 2. Feed a second Nitrogen canister and swap target slot to empty EVA_RCS_TANK -> must fill with N2
        ItemStack n2Canister2 = FluidCanisterItem.getFilledCanister(GCItems.FLUID_CANISTER, Gases.NITROGEN);
        setItemSlot(be.itemStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_SLOT), n2Canister2);
        setItemSlot(be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT), new ItemStack(GCItems.EVA_RCS_TANK));
        for (int i = 0; i < 2; i++) {
            ticker.tick(level, absPos, level.getBlockState(absPos), be);
        }
        ItemStack rcsAfter = slotToStack(be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT));
        long rcsAmount = EvaRcsTankItem.getPropellantAmount(rcsAfter);
        var rcsData = rcsAfter.get(dev.galacticraft.api.component.GCDataComponents.FLUID_DATA);
        if (rcsAmount <= 0L || rcsData == null || !rcsData.variant().isOf(Gases.NITROGEN)) {
            throw new GameTestAssertException("Cryogenic Gas Plant must fill EVA_RCS_TANK with N2, got amount=" + rcsAmount);
        }

        // 3. Incompatible gas check: SMALL_OXYGEN_TANK placed while buffer still holds remaining 500 mB N2 -> must report INCOMPATIBLE_GAS
        setItemSlot(be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT), new ItemStack(GCItems.SMALL_OXYGEN_TANK));
        ticker.tick(level, absPos, level.getBlockState(absPos), be);
        if (be.getState().getStatus() != GCMachineStatuses.INCOMPATIBLE_GAS) {
            throw new GameTestAssertException("Expected INCOMPATIBLE_GAS when putting O2 tank into N2-loaded Cryogenic Gas Plant, got " + be.getState().getStatus());
        }

        // 4. Dump internal N2 buffer via DumpMachineTankPayload.dumpTank, verify empty + bounds guard, then switch to O2
        if (!dev.galacticraft.mod.network.c2s.DumpMachineTankPayload.dumpTank(be, CryogenicGasPlantBlockEntity.GAS_INPUT_TANK)) {
            throw new GameTestAssertException("DumpMachineTankPayload.dumpTank must return true when clearing non-empty N2 buffer");
        }
        if (!be.fluidStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_TANK).isEmpty()) {
            throw new GameTestAssertException("GAS_INPUT_TANK must be empty immediately after dumpTank");
        }
        if (dev.galacticraft.mod.network.c2s.DumpMachineTankPayload.dumpTank(be, CryogenicGasPlantBlockEntity.GAS_INPUT_TANK)) {
            throw new GameTestAssertException("DumpMachineTankPayload.dumpTank must return false on already-empty tank");
        }
        if (dev.galacticraft.mod.network.c2s.DumpMachineTankPayload.dumpTank(be, -1)
                || dev.galacticraft.mod.network.c2s.DumpMachineTankPayload.dumpTank(be, 99)) {
            throw new GameTestAssertException("DumpMachineTankPayload.dumpTank must safely reject out-of-range tank indices");
        }
        ItemStack o2Canister = FluidCanisterItem.getFilledCanister(GCItems.FLUID_CANISTER, Gases.OXYGEN);
        setItemSlot(be.itemStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_SLOT), o2Canister);
        for (int i = 0; i < 5; i++) {
            ticker.tick(level, absPos, level.getBlockState(absPos), be);
        }
        ItemStack o2TankAfter = slotToStack(be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT));
        var o2Storage = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM.find(
                o2TankAfter, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withConstant(o2TankAfter)
        );
        long o2Filled = 0L;
        if (o2Storage != null) {
            for (var view : o2Storage) {
                if (view.getResource().getFluid() == Gases.OXYGEN) {
                    o2Filled += view.getAmount();
                }
            }
        }
        if (o2Filled <= 0L) {
            throw new GameTestAssertException("Gas Compressor must also fill SMALL_OXYGEN_TANK with O2 when fed an Oxygen canister");
        }

        helper.succeed();
    }

    private static void setItemSlot(dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot slot, ItemStack stack) {
        if (stack.isEmpty()) {
            slot.set(null, net.minecraft.core.component.DataComponentPatch.EMPTY, 0);
        } else {
            slot.set(stack.getItem(), stack.getComponentsPatch(), stack.getCount());
        }
        slot.markModified();
    }

    private static ItemStack slotToStack(dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot slot) {
        if (slot.isEmpty() || slot.getResource() == null) {
            return ItemStack.EMPTY;
        }
        net.minecraft.core.component.DataComponentPatch patch = slot.getComponents() != null
                ? slot.getComponents()
                : net.minecraft.core.component.DataComponentPatch.EMPTY;
        return net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(slot.getResource(), patch)
                .toStack((int) slot.getAmount());
    }
}
