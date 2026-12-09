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
import com.mojang.serialization.DataResult;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.api.suit.SuitProtectionProfile;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.block.entity.machine.AeroRefurbishmentBenchBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.BasicSolarPanelBlockEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartCostCalculator;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.content.rocket.physics.RocketFlightValidator;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.environment.EnvironmentSnapshot;
import dev.galacticraft.mod.environment.PlayerEnvironmentManager;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import dev.galacticraft.mod.wear.MachineMaintenanceRegistry;
import dev.galacticraft.mod.wear.MachineMaintenanceSnapshot;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Headless GameTest suite for Plan 14 Phase 3 (Unified Part Wear, Replaceable Machine Components &amp; Repair):
 * difficulty scaling (0.0x Easy / 1.0x Normal / 1.75x Hardcore), zero destruction at 0%,
 * Hardcore empty chassis (0/9) vs Normal pre-installed (1x), proportional 9-cell solar generation,
 * in-world hot-swap preserving energy and returning worn parts, NBT roundtrip &amp; backward compatibility,
 * suit &amp; module environmental wear and Hardcore critical seal leak, vehicle wear &amp; wrench transfer,
 * rocket PartIntegrity bridge, field repair kit (85% cap), and 4-domain AeroRefurbishmentBench (100%).
 */
@SuppressWarnings("UnstableApiUsage")
public class PartWearAndRepairTestSuite implements GalacticraftGameTest {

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
        return player;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testDifficultyWearScalingAndZeroDestruction(GameTestHelper helper) {
        ItemStack waferEasy = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
        ItemStack waferNormal = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
        ItemStack waferHardcore = new ItemStack(GCItems.BLUE_SOLAR_WAFER);

        // EASY = 0.0x: zero wear applied, efficiency always 1.0F
        PartWearService.applyWear(waferEasy, 20.0F, GCModDifficulty.EASY);
        if (PartWearService.getIntegrity(waferEasy) < 99.99F || waferEasy.has(GCDataComponents.PART_WEAR)) {
            throw new GameTestAssertException("EASY difficulty must apply 0.0x wear and keep part pristine");
        }

        // NORMAL = 1.0x vs HARDCORE = 1.75x
        float normalAfter = PartWearService.applyWear(waferNormal, 20.0F, GCModDifficulty.NORMAL);
        float hardcoreAfter = PartWearService.applyWear(waferHardcore, 20.0F, GCModDifficulty.HARDCORE);
        if (Math.abs(normalAfter - 80.0F) > 0.05F) {
            throw new GameTestAssertException("Expected 80.0% in NORMAL after 20 wear, got " + normalAfter);
        }
        if (Math.abs(hardcoreAfter - 65.0F) > 0.05F) {
            throw new GameTestAssertException("Expected 65.0% in HARDCORE after 20*1.75 wear, got " + hardcoreAfter);
        }

        // 3-tier efficiency curve: steep 1x/2x/3x in HARDCORE, lighter progressive drop in NORMAL
        PartWearService.setIntegrity(waferNormal, 60.0F);
        float eff60Hc = PartWearService.getEfficiency(waferNormal, GCModDifficulty.HARDCORE);
        float eff60Norm = PartWearService.getEfficiency(waferNormal, GCModDifficulty.NORMAL);
        if (PartWearService.getState(waferNormal) != WearState.NOMINAL
                || Math.abs(eff60Hc - (140.0F / 180.0F)) > 0.01F
                || eff60Norm <= eff60Hc) {
            throw new GameTestAssertException("60% must be NOMINAL with ~77.8% in HARDCORE and gentler NORMAL, got HC=" + eff60Hc + " NORM=" + eff60Norm);
        }
        PartWearService.setIntegrity(waferNormal, 20.0F);
        float eff20Hc = PartWearService.getEfficiency(waferNormal, GCModDifficulty.HARDCORE);
        float eff20Norm = PartWearService.getEfficiency(waferNormal, GCModDifficulty.NORMAL);
        if (PartWearService.getState(waferNormal) != WearState.WORN
                || Math.abs(eff20Hc - (60.0F / 180.0F)) > 0.01F
                || Math.abs(eff20Norm - (1.0F - (120.0F / 180.0F) * 0.65F)) > 0.01F) {
            throw new GameTestAssertException("20% must be WORN with ~33.3% in HARDCORE and ~56.7% in NORMAL, got HC=" + eff20Hc + " NORM=" + eff20Norm);
        }
        PartWearService.setIntegrity(waferNormal, 10.0F);
        float eff10Hc = PartWearService.getEfficiency(waferNormal, GCModDifficulty.HARDCORE);
        float eff10Norm = PartWearService.getEfficiency(waferNormal, GCModDifficulty.NORMAL);
        if (PartWearService.getState(waferNormal) != WearState.CRITICAL
                || Math.abs(eff10Hc - (30.0F / 180.0F)) > 0.01F
                || eff10Norm <= eff10Hc) {
            throw new GameTestAssertException("10% must be CRITICAL with ~16.7% in HARDCORE and lighter NORMAL, got HC=" + eff10Hc + " NORM=" + eff10Norm);
        }

        // Zero destruction at 0%: item never vanishes and stays repairable
        PartWearService.applyWear(waferHardcore, 500.0F, GCModDifficulty.HARDCORE);
        if (waferHardcore.isEmpty() || waferHardcore.getCount() != 1) {
            throw new GameTestAssertException("Part must NEVER be destroyed at 0% integrity");
        }
        if (PartWearService.getIntegrity(waferHardcore) > 0.01F || PartWearService.getState(waferHardcore) != WearState.CRITICAL) {
            throw new GameTestAssertException("Expected 0% CRITICAL state, got " + PartWearService.getIntegrity(waferHardcore));
        }
        if (Math.abs(PartWearService.getEfficiency(waferHardcore, GCModDifficulty.NORMAL) - 0.35F) > 0.01F) {
            throw new GameTestAssertException("0% CRITICAL must yield 35% gentler floor in NORMAL");
        }
        if (Math.abs(PartWearService.getEfficiency(waferHardcore, GCModDifficulty.HARDCORE) - 0.00F) > 0.01F) {
            throw new GameTestAssertException("0% CRITICAL must yield 0% efficiency in HARDCORE");
        }
        if (Math.abs(PartWearService.getEfficiency(waferHardcore, GCModDifficulty.EASY) - 1.00F) > 0.01F) {
            throw new GameTestAssertException("EASY must always return 100% efficiency even on 0% part");
        }

        // Full repair strips PART_WEAR so fresh/repaired wafers stay stackable
        PartWearService.repairFull(waferHardcore);
        if (waferHardcore.has(GCDataComponents.PART_WEAR)
                || !ItemStack.isSameItemSameComponents(waferHardcore, new ItemStack(GCItems.BLUE_SOLAR_WAFER))) {
            throw new GameTestAssertException("100% refurbished part must remove PART_WEAR to remain stackable");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testSuitAndModuleWearAndHardcoreSealLeak(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "SuitWearTester");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GCItems.EVA_ORBITAL_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(GCItems.EVA_ORBITAL_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(GCItems.EVA_ORBITAL_BOOTS));

        // 1. Safe Earth / sheltered habitat -> strictly 0 wear
        EnvironmentSnapshot safeEarth = new EnvironmentSnapshot(21.0F, 1.0F, 0.0F, false, false, false, false, 1.0F);
        EnvironmentSnapshot shelteredVenus = new EnvironmentSnapshot(464.0F, 92.0F, 0.0F, true, false, true, false, 0.0F);
        SuitProtectionProfile baseProfile = SuitProtectionCalculator.calculate(player, GCDimensions.VENUS, 70.0D, GCModDifficulty.HARDCORE);
        PlayerEnvironmentManager.applySuitEnvironmentalWear(player, null, 70.0D, safeEarth, baseProfile, GCModDifficulty.HARDCORE);
        PlayerEnvironmentManager.applySuitEnvironmentalWear(player, GCDimensions.VENUS, 70.0D, shelteredVenus, baseProfile, GCModDifficulty.HARDCORE);
        if (PartWearService.getIntegrity(player.getItemBySlot(EquipmentSlot.CHEST)) < 99.99F) {
            throw new GameTestAssertException("Safe Earth and sheltered habitats must inflict 0 suit wear");
        }

        // 2. Active extreme Venus surface -> 0 wear in EASY, active wear in NORMAL/HARDCORE
        EnvironmentSnapshot venusSurface = new EnvironmentSnapshot(464.0F, 92.0F, 0.0F, false, false, true, false, 1.0F);
        PlayerEnvironmentManager.applySuitEnvironmentalWear(player, GCDimensions.VENUS, 70.0D, venusSurface, baseProfile, GCModDifficulty.EASY);
        if (PartWearService.getIntegrity(player.getItemBySlot(EquipmentSlot.CHEST)) < 99.99F) {
            throw new GameTestAssertException("EASY difficulty must inflict 0 suit wear even on Venus surface");
        }
        for (int i = 0; i < 40; i++) {
            PlayerEnvironmentManager.applySuitEnvironmentalWear(player, GCDimensions.VENUS, 70.0D, venusSurface, baseProfile, GCModDifficulty.NORMAL);
        }
        float afterVenusNormal = PartWearService.getIntegrity(player.getItemBySlot(EquipmentSlot.CHEST));
        if (afterVenusNormal >= 99.5F) {
            throw new GameTestAssertException("Expected measurable suit wear on Venus surface in NORMAL, got " + afterVenusNormal);
        }

        // 3. Hardcore CRITICAL suit piece breaks hermetic seal (pressure/rad leak)
        PartWearService.setIntegrity(player.getItemBySlot(EquipmentSlot.CHEST), 5.0F);
        SuitProtectionProfile hardcoreCrit = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D, GCModDifficulty.HARDCORE);
        SuitProtectionProfile normalCrit = SuitProtectionCalculator.calculate(player, GCDimensions.MOON, 80.0D, GCModDifficulty.NORMAL);
        if (hardcoreCrit.hermeticSeal() || hardcoreCrit.isProtectedFromVacuum()) {
            throw new GameTestAssertException("CRITICAL suit piece in HARDCORE must breach hermetic vacuum seal");
        }
        if (!normalCrit.hermeticSeal()) {
            throw new GameTestAssertException("NORMAL difficulty should degrade efficiency rather than completely breaching seal");
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testSolarPanelHardcoreEmptyVsNormalPreinstalledAndProportionalGeneration(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DifficultyProfileSavedData diffData = DifficultyProfileSavedData.get(level);
        GCModDifficulty originalDiff = diffData.getDifficulty();
        BlockPos relNormal = new BlockPos(1, 2, 1);
        BlockPos relHardcore = new BlockPos(5, 2, 1);
        try {
            // 1. WaterPurifier must remain excluded (preserves native filter cartridges without duplication)
            if (MachineMaintenanceRegistry.get(GCBlocks.WATER_PURIFIER) != null) {
                throw new GameTestAssertException("WATER_PURIFIER must remain excluded from MachineMaintenanceRegistry");
            }

            // 2. NORMAL: newly placed Basic Solar Panel comes pre-installed with 1x SINGLE_SOLAR_MODULE
            diffData.setDifficulty(GCModDifficulty.NORMAL);
            helper.setBlock(relNormal, GCBlocks.BASIC_SOLAR_PANEL);
            BasicSolarPanelBlockEntity normalBe = helper.getBlockEntity(relNormal);
            MachineMaintenanceHost normalHost = (MachineMaintenanceHost) normalBe;
            if (normalHost.gc$isHardcoreComponentLayout()
                    || normalHost.gc$getComponentSlotCount() != 1
                    || !normalHost.gc$getInstalledComponent(0).is(GCItems.SINGLE_SOLAR_MODULE)) {
                throw new GameTestAssertException("NORMAL Basic Solar Panel must pre-install 1x SINGLE_SOLAR_MODULE");
            }
            if (Math.abs(normalHost.gc$getMaintenanceEfficiency(GCModDifficulty.NORMAL) - 1.0F) > 0.001F) {
                throw new GameTestAssertException("Pristine NORMAL solar panel must have 100% maintenance efficiency");
            }

            // 3. HARDCORE: newly placed Basic Solar Panel arrives empty (0/9 cells) -> 0% efficiency
            diffData.setDifficulty(GCModDifficulty.HARDCORE);
            helper.setBlock(relHardcore, GCBlocks.BASIC_SOLAR_PANEL);
            BasicSolarPanelBlockEntity hcBe = helper.getBlockEntity(relHardcore);
            MachineMaintenanceHost hcHost = (MachineMaintenanceHost) hcBe;
            if (!hcHost.gc$isHardcoreComponentLayout() || hcHost.gc$getComponentSlotCount() != 9) {
                throw new GameTestAssertException("HARDCORE Basic Solar Panel must allocate 9 individual cell slots");
            }
            for (int i = 0; i < 9; i++) {
                if (!hcHost.gc$getInstalledComponent(i).isEmpty()) {
                    throw new GameTestAssertException("HARDCORE solar panel cell " + i + " must start empty");
                }
            }
            if (hcHost.gc$getMaintenanceEfficiency(GCModDifficulty.HARDCORE) > 0.001F) {
                throw new GameTestAssertException("Empty 0/9 HARDCORE solar panel must have 0% efficiency");
            }
            byte[] visEmpty = hcHost.gc$getClientVisualCells();
            if (visEmpty.length != 9 || visEmpty[0] != -1 || visEmpty[8] != -1) {
                throw new GameTestAssertException("Empty HARDCORE solar panel must sync -1 visual markers for SolarPanelBER");
            }

            // Tick empty HARDCORE solar panel at solar noon -> status MISSING_COMPONENTS and 0 gJ/t
            level.setDayTime(6000L);
            hcBe.tickBase(level, helper.absolutePos(relHardcore), hcBe.getBlockState(), level.getProfiler());
            MachineStatus emptyStatus = hcBe.getState().getStatus();
            if (emptyStatus != GCMachineStatuses.MISSING_COMPONENTS || hcBe.getCurrentEnergyGeneration() != 0L) {
                throw new GameTestAssertException("Empty 0/9 HARDCORE solar panel must report MISSING_COMPONENTS and 0 gJ/t, got " + emptyStatus + " / " + hcBe.getCurrentEnergyGeneration());
            }

            // 4. Install 7 NOMINAL (100%) + 1 WORN (30% -> 80/180 = 44.44% eff) + 1 empty -> exact efficiency = (7.0 + 80/180)/9
            for (int i = 0; i < 7; i++) {
                hcHost.gc$setInstalledComponent(i, new ItemStack(GCItems.BLUE_SOLAR_WAFER));
            }
            ItemStack wornWafer = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
            PartWearService.setIntegrity(wornWafer, 30.0F);
            hcHost.gc$setInstalledComponent(7, wornWafer);
            // Slot 8 left empty

            float expectedEff = (7.0F + WearState.efficiencyForIntegrity(30.0F, GCModDifficulty.HARDCORE)) / 9.0F;
            float actualEff = hcHost.gc$getMaintenanceEfficiency(GCModDifficulty.HARDCORE);
            if (Math.abs(actualEff - expectedEff) > 0.005F) {
                throw new GameTestAssertException("Expected 7 nominal + 1 worn + 1 empty = " + expectedEff + ", got " + actualEff);
            }

            // Measure live energy generation proportional to the 9 cells vs full 9/9
            hcBe.tickBase(level, helper.absolutePos(relHardcore), hcBe.getBlockState(), level.getProfiler());
            long partialGen = hcBe.getCurrentEnergyGeneration();

            hcHost.gc$setInstalledComponent(7, new ItemStack(GCItems.BLUE_SOLAR_WAFER));
            hcHost.gc$setInstalledComponent(8, new ItemStack(GCItems.BLUE_SOLAR_WAFER));
            hcBe.tickBase(level, helper.absolutePos(relHardcore), hcBe.getBlockState(), level.getProfiler());
            long fullGen = hcBe.getCurrentEnergyGeneration();

            if (fullGen <= 0L || partialGen <= 0L || partialGen >= fullGen) {
                throw new GameTestAssertException("Expected 0 < partialGen (" + partialGen + ") < fullGen (" + fullGen + ")");
            }
            double ratio = (double) partialGen / (double) fullGen;
            if (Math.abs(ratio - expectedEff) > 0.08) {
                throw new GameTestAssertException("Solar generation ratio " + ratio + " did not match cell efficiency " + expectedEff);
            }
        } finally {
            diffData.setDifficulty(originalDiff);
            helper.setBlock(relNormal, Blocks.AIR);
            helper.setBlock(relHardcore, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testMachineHotSwapPreservesEnergyReturnsWornAndPersistsNbt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DifficultyProfileSavedData diffData = DifficultyProfileSavedData.get(level);
        GCModDifficulty originalDiff = diffData.getDifficulty();
        BlockPos relPos = new BlockPos(2, 2, 2);
        try {
            diffData.setDifficulty(GCModDifficulty.HARDCORE);
            helper.setBlock(relPos, GCBlocks.BASIC_SOLAR_PANEL);
            BasicSolarPanelBlockEntity be = helper.getBlockEntity(relPos);
            MachineMaintenanceHost host = (MachineMaintenanceHost) be;

            // Inject stored energy that must remain 100% intact across hot-swap
            be.energyStorage().setEnergy(12_345L);

            // Install 8 pristine + 1 worn (22%) wafer
            ItemStack worn = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
            PartWearService.setIntegrity(worn, 22.0F);
            host.gc$setInstalledComponent(0, worn);
            for (int i = 1; i < 9; i++) {
                host.gc$setInstalledComponent(i, new ItemStack(GCItems.BLUE_SOLAR_WAFER));
            }

            // Survival player hot-swaps holding 2 fresh wafers
            ServerPlayer player = createSurvivalPlayer(level, "HotSwapTester");
            ItemStack heldFresh = new ItemStack(GCItems.BLUE_SOLAR_WAFER, 2);
            boolean swapped = host.gc$tryHotSwapComponent(player, heldFresh, -1);
            if (!swapped) {
                throw new GameTestAssertException("Hot-swap should replace the worn 22% wafer with a fresh one");
            }
            if (heldFresh.getCount() != 1) {
                throw new GameTestAssertException("Hot-swap must consume exactly 1 wafer from player hand");
            }
            if (PartWearService.getIntegrity(host.gc$getInstalledComponent(0)) < 99.99F) {
                throw new GameTestAssertException("Installed slot 0 must now contain the pristine 100% wafer");
            }
            if (be.energyStorage().getAmount() != 12_345L) {
                throw new GameTestAssertException("Hot-swap must preserve machine energy (expected 12345, got " + be.energyStorage().getAmount() + ")");
            }

            // Verify the 22% worn wafer was returned to player's inventory with PART_WEAR intact
            boolean foundReturnedWorn = false;
            for (ItemStack invStack : player.getInventory().items) {
                if (invStack.is(GCItems.BLUE_SOLAR_WAFER) && Math.abs(PartWearService.getIntegrity(invStack) - 22.0F) < 0.5F) {
                    foundReturnedWorn = true;
                    break;
                }
            }
            if (!foundReturnedWorn) {
                throw new GameTestAssertException("Hot-swap must return the worn 22% wafer to the player's inventory");
            }

            // NBT roundtrip persistence check
            ItemStack halfWorn = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
            PartWearService.setIntegrity(halfWorn, 41.0F);
            host.gc$setInstalledComponent(3, halfWorn);
            host.gc$setInstalledComponent(8, ItemStack.EMPTY);

            CompoundTag saved = be.saveWithoutMetadata(level.registryAccess());
            BasicSolarPanelBlockEntity reloaded = new BasicSolarPanelBlockEntity(helper.absolutePos(relPos), be.getBlockState());
            reloaded.loadWithComponents(saved, level.registryAccess());
            MachineMaintenanceHost reloadedHost = (MachineMaintenanceHost) reloaded;
            if (!reloadedHost.gc$isHardcoreComponentLayout()
                    || Math.abs(PartWearService.getIntegrity(reloadedHost.gc$getInstalledComponent(3)) - 41.0F) > 0.5F
                    || !reloadedHost.gc$getInstalledComponent(8).isEmpty()) {
                throw new GameTestAssertException("NBT save/load roundtrip failed to preserve installedComponents and PartWear");
            }

            // Backward-compat: pre-Phase-3 saved tag without gc_maintenance gets 1x pre-installed normal component
            CompoundTag legacyTag = new CompoundTag();
            BasicSolarPanelBlockEntity legacyBe = new BasicSolarPanelBlockEntity(helper.absolutePos(relPos), be.getBlockState());
            legacyBe.loadWithComponents(legacyTag, level.registryAccess());
            MachineMaintenanceHost legacyHost = (MachineMaintenanceHost) legacyBe;
            if (legacyHost.gc$isHardcoreComponentLayout()
                    || legacyHost.gc$getComponentSlotCount() != 1
                    || !legacyHost.gc$getInstalledComponent(0).is(GCItems.SINGLE_SOLAR_MODULE)) {
                throw new GameTestAssertException("Legacy pre-Phase-3 NBT must migrate with 1x pre-installed normal component");
            }

            // Anti-dupe regression: NORMAL factory-installed component cannot be extracted to empty
            if (legacyHost.gc$trySwapFromPlayerInventory(player, 0, true)) {
                throw new GameTestAssertException("NORMAL layout must not allow extracting factory-installed part to empty (duplication guard)");
            }

            // Pick-block regression: loading partial NBT without gc_maintenance onto an initialized HARDCORE BE must not reset it
            CompoundTag pickBlockTag = new CompoundTag();
            be.loadWithComponents(pickBlockTag, level.registryAccess());
            if (!host.gc$isHardcoreComponentLayout() || host.gc$getComponentSlotCount() != 9) {
                throw new GameTestAssertException("Loading partial pick-block NBT must not overwrite initialized HARDCORE layout");
            }
        } finally {
            diffData.setDifficulty(originalDiff);
            helper.setBlock(relPos, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testVehicleWearCodecPersistenceAndFieldRepair(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ModularVehicleEntity vehicle = GCEntityTypes.MODULAR_VEHICLE.create(level);
        if (vehicle == null) {
            throw new GameTestAssertException("Failed to create ModularVehicleEntity");
        }
        try {
            VehicleConfiguration cfg = VehicleConfiguration.emptyChassis(VehicleRegistry.CHASSIS_SCOUT_ROVER)
                    .withPart("wheel_fl", VehicleRegistry.PART_STANDARD_WHEELS)
                    .withPart("motor_main", VehicleRegistry.PART_LOX_ENGINE)
                    .withPart("battery_main", VehicleRegistry.PART_BATTERY_BANK);
            vehicle.setConfiguration(cfg);
            Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
            vehicle.setPos(center.x, center.y, center.z);
            level.addFreshEntity(vehicle);

            // EASY = 0.0x wear
            boolean changedEasy = vehicle.applyOperationalWear(100.0F, GCModDifficulty.EASY);
            if (changedEasy || vehicle.getConfiguration().getPartIntegrity("wheel_fl") < 99.99F) {
                throw new GameTestAssertException("EASY difficulty must apply 0 operational wear to vehicles");
            }

            // HARDCORE operational wear
            boolean changedHc = vehicle.applyOperationalWear(300.0F, GCModDifficulty.HARDCORE);
            float wheelAfter = vehicle.getConfiguration().getPartIntegrity("wheel_fl");
            if (!changedHc || wheelAfter >= 95.0F) {
                throw new GameTestAssertException("Expected measurable vehicle wheel wear in HARDCORE, got " + wheelAfter);
            }

            // CODEC & STREAM_CODEC roundtrip preserves partWear map
            VehicleConfiguration wornCfg = vehicle.getConfiguration().withPartWear("wheel_fl", 32.0F);
            DataResult<Tag> encoded = VehicleConfiguration.CODEC.encodeStart(NbtOps.INSTANCE, wornCfg);
            VehicleConfiguration decoded = VehicleConfiguration.CODEC.parse(NbtOps.INSTANCE, encoded.getOrThrow()).getOrThrow();
            if (Math.abs(decoded.getPartIntegrity("wheel_fl") - 32.0F) > 0.05F) {
                throw new GameTestAssertException("VehicleConfiguration CODEC failed to preserve part_wear");
            }
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            VehicleConfiguration.STREAM_CODEC.encode(buf, wornCfg);
            VehicleConfiguration netDecoded = VehicleConfiguration.STREAM_CODEC.decode(buf);
            if (Math.abs(netDecoded.getPartIntegrity("wheel_fl") - 32.0F) > 0.05F) {
                throw new GameTestAssertException("VehicleConfiguration STREAM_CODEC failed to preserve part_wear");
            }

            // Installing a worn VehiclePartItem transfers its PART_WEAR into VehicleConfiguration.partWear
            ItemStack wornWheelItem = GCItems.createVehiclePartStack(VehicleRegistry.PART_STANDARD_WHEELS);
            PartWearService.setIntegrity(wornWheelItem, 44.0F);
            vehicle.setConfiguration(wornCfg.withoutPart("wheel_fl"));
            ServerPlayer player = createSurvivalPlayer(level, "VehicleWearTester");
            vehicle.tryInstallPart(player, wornWheelItem, VehicleRegistry.PART_STANDARD_WHEELS);
            float installedInt = vehicle.getConfiguration().getPartIntegrity("wheel_fl");
            if (Math.abs(installedInt - 44.0F) > 0.5F) {
                throw new GameTestAssertException("Installing worn VehiclePartItem must preserve 44% integrity, got " + installedInt);
            }

            // Field repair kit on vehicle repairs 44% -> 84% (within 85% cap)
            String repairedHp = vehicle.tryFieldRepairMostWornPart(player);
            if (!"wheel_fl".equals(repairedHp) || Math.abs(vehicle.getConfiguration().getPartIntegrity("wheel_fl") - 84.0F) > 0.5F) {
                throw new GameTestAssertException("Expected vehicle field repair on wheel_fl to reach 84%, got "
                        + repairedHp + " = " + vehicle.getConfiguration().getPartIntegrity("wheel_fl"));
            }
        } finally {
            vehicle.discard();
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testRocketBridgeAndFourDomainFieldAndBenchRepair(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = createSurvivalPlayer(level, "RepairTester");

        // 1. Rocket PartIntegrity <-> PartWear bridge & difficulty scaling
        RocketPartConfig tankCfg = RocketPartCatalog.getInstance().defaultConfigFor(RocketPartCategory.TANK);
        RocketPartCostCalculator.CostProfile tankProfile = RocketPartCostCalculator.calculate(tankCfg, null);
        ItemStack rocketTank = ModularRocketPartBlockItem.createConfiguredStack(
                tankCfg, tankProfile.stats(), PartIntegrity.pristine(tankProfile.maxIntegrity()), null
        );
        PlanetaryEnvironment venusEnv = PlanetaryEnvironment.VENUS;
        RocketFlightValidator.applyEnvironmentalWearToStack(rocketTank, venusEnv, 3.0, GCModDifficulty.EASY);
        if (PartWearService.getIntegrity(rocketTank) < 99.99F) {
            throw new GameTestAssertException("EASY difficulty must apply 0 rocket environmental wear");
        }
        ItemStack rocketNormal = rocketTank.copy();
        ItemStack rocketHardcore = rocketTank.copy();
        PartIntegrity normInt = RocketFlightValidator.applyEnvironmentalWearToStack(rocketNormal, venusEnv, 3.0, GCModDifficulty.NORMAL);
        PartIntegrity hcInt = RocketFlightValidator.applyEnvironmentalWearToStack(rocketHardcore, venusEnv, 3.0, GCModDifficulty.HARDCORE);
        double normLoss = normInt.maxIntegrity() - normInt.currentIntegrity();
        double hcLoss = hcInt.maxIntegrity() - hcInt.currentIntegrity();
        if (normLoss <= 0.0 || Math.abs((hcLoss / normLoss) - 1.75) > 0.05) {
            throw new GameTestAssertException("Rocket wear HARDCORE/NORMAL ratio expected 1.75, got " + (hcLoss / Math.max(0.001, normLoss)));
        }

        // 2. All 4 domains: Field repair (+40%, cap 85%) & AeroRefurbishmentBench (100% NOMINAL)
        ItemStack suitChest = new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE);
        ItemStack vehiclePart = GCItems.createVehiclePartStack(VehicleRegistry.PART_STANDARD_WHEELS);
        ItemStack machinePart = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
        ItemStack[] allFour = {suitChest, vehiclePart, machinePart, rocketNormal};

        ItemStack baseMaterial = new ItemStack(GCItems.COMPRESSED_ALUMINUM);
        for (ItemStack part : allFour) {
            PartWearService.setIntegrity(part, 20.0F);

            // Field repair 1: 20% -> 60%
            if (!PartWearService.repairField(part) || Math.abs(PartWearService.getIntegrity(part) - 60.0F) > 0.5F) {
                throw new GameTestAssertException("First field repair must bring " + part.getItem() + " from 20% to 60%");
            }
            // Field repair 2: 60% -> 85% (cap!)
            if (!PartWearService.repairField(part) || Math.abs(PartWearService.getIntegrity(part) - 85.0F) > 0.5F) {
                throw new GameTestAssertException("Second field repair must cap " + part.getItem() + " at 85%");
            }
            // Field repair 3: already at cap -> returns false
            if (PartWearService.repairField(part)) {
                throw new GameTestAssertException("Field repair must not exceed 85% cap on " + part.getItem());
            }

            // AeroRefurbishmentBench restores ALL 4 domains to 100% NOMINAL
            AeroRefurbishmentBenchBlockEntity.RefurbishPlan plan =
                    AeroRefurbishmentBenchBlockEntity.evaluatePlan(part, baseMaterial);
            if (plan == null) {
                throw new GameTestAssertException("AeroRefurbishmentBench must accept worn " + part.getItem() + " for 100% refurbishment");
            }
            ItemStack out = plan.outputStack();
            if (PartWearService.getIntegrity(out) < 99.99F || out.has(GCDataComponents.PART_WEAR)) {
                throw new GameTestAssertException("Refurbished " + part.getItem() + " must be 100% NOMINAL with PART_WEAR cleared");
            }
            // Already 100% NOMINAL -> rejected by evaluatePlan (PART_ALREADY_NOMINAL)
            if (AeroRefurbishmentBenchBlockEntity.evaluatePlan(out, baseMaterial) != null) {
                throw new GameTestAssertException("Bench must reject already-100% part " + part.getItem());
            }
        }

        // 3. Handheld AerospaceRepairKitItem consumes 1 charge and repairs equipped worn suit piece
        ItemStack wornSuit = new ItemStack(GCItems.EVA_ORBITAL_CHESTPLATE);
        PartWearService.setIntegrity(wornSuit, 25.0F);
        player.setItemSlot(EquipmentSlot.CHEST, wornSuit);
        ItemStack kit = new ItemStack(GCItems.AEROSPACE_REPAIR_KIT);
        player.setItemInHand(InteractionHand.MAIN_HAND, kit);
        GCItems.AEROSPACE_REPAIR_KIT.use(level, player, InteractionHand.MAIN_HAND);
        if (Math.abs(PartWearService.getIntegrity(player.getItemBySlot(EquipmentSlot.CHEST)) - 65.0F) > 0.5F) {
            throw new GameTestAssertException("AerospaceRepairKitItem must repair equipped suit 25% -> 65%");
        }
        if (kit.getDamageValue() != 1) {
            throw new GameTestAssertException("AerospaceRepairKitItem must consume 1 charge, damage=" + kit.getDamageValue());
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testIntegerPartWearQuantizationAndStacking(GameTestHelper helper) {
        ItemStack waferA = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
        ItemStack waferB = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
        PartWearService.setIntegrity(waferA, 20.4F);
        PartWearService.setIntegrity(waferB, 19.6F);

        if (PartWearService.getIntegrity(waferA) != 20.0F || PartWearService.getIntegrity(waferB) != 20.0F) {
            throw new GameTestAssertException("PartWear must quantize to integer % (expected 20.0, got "
                    + PartWearService.getIntegrity(waferA) + " and " + PartWearService.getIntegrity(waferB) + ")");
        }
        if (!ItemStack.isSameItemSameComponents(waferA, waferB)) {
            throw new GameTestAssertException("Wafers with equal displayed % (20%) must share identical PartWear and stack");
        }

        ItemStack wheelA = GCItems.createVehiclePartStack(VehicleRegistry.PART_STANDARD_WHEELS);
        ItemStack wheelB = GCItems.createVehiclePartStack(VehicleRegistry.PART_STANDARD_WHEELS);
        PartWearService.setIntegrity(wheelA, 20.3F);
        PartWearService.setIntegrity(wheelB, 19.7F);
        if (!ItemStack.isSameItemSameComponents(wheelA, wheelB)) {
            throw new GameTestAssertException("Vehicle parts with equal displayed % (20%) must stack cleanly");
        }

        VehicleConfiguration cfg = VehicleConfiguration.emptyChassis(VehicleRegistry.CHASSIS_SCOUT_ROVER)
                .withPart("wheel_fl", VehicleRegistry.PART_STANDARD_WHEELS, 20.4F);
        if (cfg.getPartIntegrity("wheel_fl") != 20.0F) {
            throw new GameTestAssertException("VehicleConfiguration.partWear must quantize to integer 20.0, got " + cfg.getPartIntegrity("wheel_fl"));
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testCursorAwareExactPercentInstallExtractAndAverageIntegrity(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DifficultyProfileSavedData diffData = DifficultyProfileSavedData.get(level);
        GCModDifficulty originalDiff = diffData.getDifficulty();
        BlockPos relPos = new BlockPos(3, 2, 3);
        try {
            diffData.setDifficulty(GCModDifficulty.HARDCORE);
            helper.setBlock(relPos, GCBlocks.BASIC_SOLAR_PANEL);
            BasicSolarPanelBlockEntity be = helper.getBlockEntity(relPos);
            MachineMaintenanceHost host = (MachineMaintenanceHost) be;

            ServerPlayer player = createSurvivalPlayer(level, "CursorSlotTester");
            // Put 64 pristine 100% wafers in hotbar slot 0, and hold a 20% wafer on the cursor
            player.getInventory().setItem(0, new ItemStack(GCItems.BLUE_SOLAR_WAFER, 64));
            ItemStack carried20 = new ItemStack(GCItems.BLUE_SOLAR_WAFER, 2);
            PartWearService.setIntegrity(carried20, 20.0F);
            player.containerMenu.setCarried(carried20);

            if (!host.gc$trySwapFromPlayerInventory(player, 0, false)) {
                throw new GameTestAssertException("Clicking empty slot 0 with carried 20% wafer must install it");
            }
            float installedPct = PartWearService.getIntegrity(host.gc$getInstalledComponent(0));
            if (installedPct != 20.0F) {
                throw new GameTestAssertException("Cursor install must preserve exact 20% integrity even with 64 pristine wafers in hotbar, got " + installedPct);
            }
            if (player.containerMenu.getCarried().getCount() != 1) {
                throw new GameTestAssertException("Installing 1 wafer from a 2-stack on cursor must leave count 1");
            }

            // Fill remaining 8 slots with 20% wafers and check averageIntegrityPct vs efficiencyPct
            for (int i = 1; i < 9; i++) {
                ItemStack w20 = new ItemStack(GCItems.BLUE_SOLAR_WAFER);
                PartWearService.setIntegrity(w20, 20.0F);
                host.gc$setInstalledComponent(i, w20);
            }
            MachineMaintenanceSnapshot snap = host.gc$buildMaintenanceSnapshot(GCModDifficulty.HARDCORE);
            if (snap.averageIntegrityPct() != 20 || snap.efficiencyPct() != 33) {
                throw new GameTestAssertException("9x 20% wafers must report averageIntegrityPct=20 and efficiencyPct=33, got "
                        + snap.averageIntegrityPct() + " / " + snap.efficiencyPct());
            }

            // Left-click slot 0 with empty cursor -> extracts exact 20% wafer onto cursor
            player.containerMenu.setCarried(ItemStack.EMPTY);
            if (!host.gc$trySwapFromPlayerInventory(player, 0, false)) {
                throw new GameTestAssertException("Left-clicking occupied HARDCORE slot with empty cursor must extract wafer");
            }
            if (!host.gc$getInstalledComponent(0).isEmpty()
                    || PartWearService.getIntegrity(player.containerMenu.getCarried()) != 20.0F) {
                throw new GameTestAssertException("Extracted wafer must land on cursor with exact 20% integrity");
            }

            // Quick-extract slot 1 and slot 2 into inventory -> must stack cleanly together (count 2)
            player.containerMenu.setCarried(ItemStack.EMPTY);
            if (!host.gc$trySwapFromPlayerInventory(player, 1, true)
                    || !host.gc$trySwapFromPlayerInventory(player, 2, true)) {
                throw new GameTestAssertException("Shift/Right-click quick extraction must succeed on slots 1 and 2");
            }
            boolean foundStackedPair = false;
            for (ItemStack invStack : player.getInventory().items) {
                if (invStack.is(GCItems.BLUE_SOLAR_WAFER)
                        && PartWearService.getIntegrity(invStack) == 20.0F
                        && invStack.getCount() == 2) {
                    foundStackedPair = true;
                    break;
                }
            }
            if (!foundStackedPair) {
                throw new GameTestAssertException("Two extracted 20% wafers must automatically stack into a single count-2 stack");
            }
        } finally {
            diffData.setDifficulty(originalDiff);
            helper.setBlock(relPos, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "partWear")
    public void testMoonSolarDayNightClockSynchronization(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var moonType = level.registryAccess()
                .registryOrThrow(net.minecraft.core.registries.Registries.DIMENSION_TYPE)
                .get(GCDimensions.MOON.location());
        if (moonType == null) {
            throw new GameTestAssertException("Moon DimensionType must be registered in test registry");
        }
        // Moon dayLength = 192000 ticks (8 * 24000): lunar noon = 48000 (timeOfDay = 0.0), lunar midnight = 144000 (timeOfDay = 0.5)
        double moonNoonCos = Math.cos(moonType.timeOfDay(48000L) * (Math.PI * 2.0));
        double moonMidnightCos = Math.cos(moonType.timeOfDay(144000L) * (Math.PI * 2.0));
        if (moonNoonCos < 0.99) {
            throw new GameTestAssertException("Moon DimensionType at dayTime=48000 must be lunar noon (cos >= 0.99), got " + moonNoonCos);
        }
        if (moonMidnightCos > -0.99) {
            throw new GameTestAssertException("Moon DimensionType at dayTime=144000 must be lunar midnight (cos <= -0.99), got " + moonMidnightCos);
        }

        // Verify live BasicSolarPanel generation aligns strictly with world sun angle (DAY at noon, NIGHT = 0 at midnight)
        long originalTime = level.getDayTime();
        DifficultyProfileSavedData diffData = DifficultyProfileSavedData.get(level);
        GCModDifficulty originalDiff = diffData.getDifficulty();
        BlockPos relPos = new BlockPos(4, 2, 4);
        try {
            diffData.setDifficulty(GCModDifficulty.NORMAL);
            helper.setBlock(relPos, GCBlocks.BASIC_SOLAR_PANEL);
            BasicSolarPanelBlockEntity solarBe = helper.getBlockEntity(relPos);

            level.setDayTime(6000L);
            solarBe.tickBase(level, helper.absolutePos(relPos), solarBe.getBlockState(), level.getProfiler());
            long noonGen = solarBe.getCurrentEnergyGeneration();
            if (solarBe.getSource() != dev.galacticraft.mod.api.block.entity.SolarPanel.SolarPanelSource.DAY || noonGen <= 20L) {
                throw new GameTestAssertException("Solar panel at solar noon must be DAY with >20 gJ/t, got "
                        + solarBe.getSource() + " / " + noonGen + " gJ/t");
            }

            level.setDayTime(18000L);
            solarBe.tickBase(level, helper.absolutePos(relPos), solarBe.getBlockState(), level.getProfiler());
            long midnightGen = solarBe.getCurrentEnergyGeneration();
            if (solarBe.getSource() != dev.galacticraft.mod.api.block.entity.SolarPanel.SolarPanelSource.NIGHT || midnightGen != 0L) {
                throw new GameTestAssertException("Solar panel at solar midnight must be NIGHT with 0 gJ/t, got "
                        + solarBe.getSource() + " / " + midnightGen + " gJ/t");
            }
        } finally {
            helper.setBlock(relPos, Blocks.AIR);
            level.setDayTime(originalTime);
            diffData.setDifficulty(originalDiff);
        }
        helper.succeed();
    }
}
