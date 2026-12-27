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
import dev.galacticraft.api.component.DataPadFlightOpsData;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.MachinePartBlockEntity;
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.FlightOpsPairingHelper;
import dev.galacticraft.mod.content.block.platform.FlightOpsService;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.block.platform.VehiclePadSize;
import dev.galacticraft.mod.content.block.platform.VehiclePadTerminalBlock;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.network.s2c.FlightOpsSnapshotPayload;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

/**
 * Headless GameTest regression suite for Phase 6:
 * <ul>
 *   <li>Unlimited multi-terminal pairing via DataPad click on {@code Hangar}, {@code LandingPad},
 *       and {@code VehiclePad} terminals (including upper {@code MachinePartBlock} proxies) and Shift+Click unpair.</li>
 *   <li>Dedicated DataPad Antenna slot install/swap/remove with strict item conservation (zero duplication).</li>
 *   <li>Authoritative server {@code FlightOpsService.buildSnapshot} enforcing {@code min(antennaTier, platformTelemetryTier)},
 *       64-bit energy telemetry, Survival research gate, and {@code LandingPad} upgrade construction launch interlock.</li>
 * </ul>
 */
public class FlightOpsDataPadTestSuite implements GalacticraftGameTest {
    private static final String PLATFORM_ARENA = "galacticraft-test:platform_arena";

    private static ServerPlayer createTestPlayer(ServerLevel level, GameType gameType, String name) {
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
        player.gameMode.changeGameModeForPlayer(gameType);
        return player;
    }

    private static void prepareClearGround(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setBlockAndUpdate(center.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 5; dy++) {
                    level.setBlockAndUpdate(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    @GameTest(template = PLATFORM_ARENA, timeoutTicks = 120)
    public void testDataPadPairingAcrossAllThreeTerminals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(10, 2, 10));
        prepareClearGround(level, origin, 4);

        BlockPos hangarPos = origin.offset(-2, 0, 0);
        BlockPos landingPos = origin;
        BlockPos vehiclePos = origin.offset(2, 0, 0);

        level.setBlockAndUpdate(hangarPos, GCBlocks.HANGAR_TERMINAL.defaultBlockState().setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(landingPos, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState().setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(vehiclePos, GCBlocks.VEHICLE_PAD_TERMINAL.defaultBlockState().setValue(VehiclePadTerminalBlock.FACING, Direction.SOUTH));

        // Place upper MachinePartBlock proxy above landingPos to verify upper-half clicks resolve cleanly
        BlockPos landingUpper = landingPos.above();
        level.setBlockAndUpdate(landingUpper, GCBlocks.MACHINE_PART.defaultBlockState());
        if (level.getBlockEntity(landingUpper) instanceof MachinePartBlockEntity partBe) {
            partBe.setBasePos(landingPos);
        }

        if (level.getBlockEntity(hangarPos) instanceof HangarTerminalBlockEntity h) {
            h.setPadName("Alpha Hangar");
        }
        if (level.getBlockEntity(landingPos) instanceof LandingPadTerminalBlockEntity l) {
            l.setPadName("Bravo Landing");
        }
        if (level.getBlockEntity(vehiclePos) instanceof VehiclePadTerminalBlockEntity v) {
            v.setPadName("Charlie Garage");
        }

        ServerPlayer player = createTestPlayer(level, GameType.SURVIVAL, "PairingTester");
        ItemStack dataPad = new ItemStack(GCItems.AEROSPACE_MANUAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, dataPad);

        // Pair all 3 terminals (using upper proxy for LandingPad)
        ItemInteractionResult r1 = FlightOpsPairingHelper.tryInteractWithTerminal(level, hangarPos, player, dataPad);
        ItemInteractionResult r2 = FlightOpsPairingHelper.tryInteractWithTerminal(level, landingUpper, player, dataPad);
        ItemInteractionResult r3 = FlightOpsPairingHelper.tryInteractWithTerminal(level, vehiclePos, player, dataPad);

        helper.assertTrue(r1.consumesAction(), "Clicking Hangar terminal with DataPad must pair");
        helper.assertTrue(r2.consumesAction(), "Clicking upper LandingPad proxy with DataPad must pair");
        helper.assertTrue(r3.consumesAction(), "Clicking VehiclePad terminal with DataPad must pair");

        DataPadFlightOpsData data = dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        helper.assertTrue(data.pairedTerminals().size() == 3, "Expected 3 paired terminals, got " + data.pairedTerminals().size());
        helper.assertTrue(data.isPaired(level.dimension().location(), hangarPos), "Hangar must be paired");
        helper.assertTrue(data.isPaired(level.dimension().location(), landingPos), "LandingPad base pos must be paired");
        helper.assertTrue(data.isPaired(level.dimension().location(), vehiclePos), "VehiclePad must be paired");

        // Normal click on already-paired terminal passes through to open Terminal GUI
        ItemInteractionResult passRes = FlightOpsPairingHelper.tryInteractWithTerminal(level, vehiclePos, player, dataPad);
        helper.assertTrue(passRes == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,
                "Normal click on already-paired terminal must pass through to open GUI");

        // Shift+Click on already-paired terminal unpairs it
        player.setShiftKeyDown(true);
        ItemInteractionResult unpairRes = FlightOpsPairingHelper.tryInteractWithTerminal(level, vehiclePos, player, dataPad);
        helper.assertTrue(unpairRes.consumesAction(), "Shift+Click on paired terminal must unpair");
        DataPadFlightOpsData afterUnpair = dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        helper.assertTrue(afterUnpair.pairedTerminals().size() == 2, "Expected 2 paired terminals after unpair");
        helper.assertFalse(afterUnpair.isPaired(level.dimension().location(), vehiclePos), "VehiclePad must be unpaired");

        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, timeoutTicks = 120)
    public void testAntennaInstallSwapAndRemoveConservesItems(GameTestHelper helper) {
        ServerPlayer player = createTestPlayer(helper.getLevel(), GameType.SURVIVAL, "AntennaTester");
        ItemStack dataPad = new ItemStack(GCItems.AEROSPACE_MANUAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, dataPad);
        player.getInventory().setItem(2, new ItemStack(GCItems.DATAPAD_ANTENNA_MK1));
        player.getInventory().setItem(3, new ItemStack(GCItems.DATAPAD_ANTENNA_MK3));

        // Install Mk I from slot 2
        helper.assertTrue(FlightOpsService.installAntenna(player, 2), "Installing Mk I antenna must succeed");
        helper.assertTrue(player.getInventory().getItem(2).isEmpty(), "Mk I item must be consumed from slot 2");
        helper.assertTrue(dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY).antennaTier() == 1,
                "DataPad antenna tier must be 1");

        // Swap to Mk III from slot 3 -> must refund Mk I cleanly
        helper.assertTrue(FlightOpsService.installAntenna(player, 3), "Swapping to Mk III must succeed");
        helper.assertTrue(player.getInventory().getItem(3).isEmpty(), "Mk III item must be consumed from slot 3");
        helper.assertTrue(dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY).antennaTier() == 3,
                "DataPad antenna tier must be 3");
        helper.assertTrue(player.getInventory().countItem(GCItems.DATAPAD_ANTENNA_MK1) == 1,
                "Previous Mk I antenna must be refunded to inventory");
        helper.assertTrue(player.getInventory().countItem(GCItems.DATAPAD_ANTENNA_MK3) == 0,
                "No duplicate Mk III antenna in inventory");

        // Remove Mk III -> tier returns to 0 and Mk III returns to inventory
        helper.assertTrue(FlightOpsService.removeAntenna(player), "Removing Mk III antenna must succeed");
        helper.assertTrue(dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY).antennaTier() == 0,
                "DataPad antenna tier must return to 0");
        helper.assertTrue(player.getInventory().countItem(GCItems.DATAPAD_ANTENNA_MK3) == 1,
                "Removed Mk III antenna must return to inventory");

        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, timeoutTicks = 160)
    public void testFlightOpsSnapshotEnforcesMinTierAndLandingPadInterlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos landingTermPos = helper.absolutePos(new BlockPos(10, 2, 14));
        BlockPos vehicleTermPos = helper.absolutePos(new BlockPos(22, 2, 14));
        prepareClearGround(level, landingTermPos.offset(0, 0, -4), 6);
        prepareClearGround(level, vehicleTermPos.offset(0, 0, -4), 6);

        level.setBlockAndUpdate(landingTermPos, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState().setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(vehicleTermPos, GCBlocks.VEHICLE_PAD_TERMINAL.defaultBlockState().setValue(VehiclePadTerminalBlock.FACING, Direction.SOUTH));

        LandingPadTerminalBlockEntity landing = (LandingPadTerminalBlockEntity) level.getBlockEntity(landingTermPos);
        VehiclePadTerminalBlockEntity vehiclePad = (VehiclePadTerminalBlockEntity) level.getBlockEntity(vehicleTermPos);
        helper.assertTrue(landing != null && vehiclePad != null, "Both terminal block entities must exist");

        landing.setPadSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(landing.formLandingPad(null, true), "3x3 LandingPad must form");

        ServerPlayer creativePlayer = createTestPlayer(level, GameType.CREATIVE, "CreativeOps");
        helper.assertTrue(landing.tryInstallUpgrade(0, new ItemStack(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1), creativePlayer),
                "Installing Telemetry Mk I on 3x3 LandingPad must succeed");

        ServerPlayer survivalPlayer = createTestPlayer(level, GameType.SURVIVAL, "SurvivalOps");
        helper.assertTrue(landing.tryInstallUpgrade(1, new ItemStack(GCItems.PLATFORM_UPGRADE_PROPELLANT_MK1), survivalPlayer),
                "Starting Propellant Mk I timed construction on LandingPad must succeed");
        helper.assertTrue(landing.getUpgradeSlot(1).workState() == PlatformUpgradeSlotState.WorkState.INSTALLING,
                "Propellant Mk I slot must be INSTALLING in survival");
        helper.assertTrue(landing.hasBlockingUpgradeConstruction(),
                "Propellant Mk I under construction must block T-0 launch on LandingPad");
        helper.assertFalse(FlightOpsService.isFlightOpsUnlocked(survivalPlayer),
                "Survival player without Era 5 research must have Flight Ops locked");

        vehiclePad.setPadSize(VehiclePadSize.SIZE_5X5);
        helper.assertTrue(vehiclePad.formVehiclePad(null, true), "5x5 VehiclePad must form");

        // Equip creative player with DataPad + Antenna Mk III + pair both pads
        ItemStack dataPad = new ItemStack(GCItems.AEROSPACE_MANUAL);
        creativePlayer.setItemInHand(InteractionHand.MAIN_HAND, dataPad);
        creativePlayer.setPos(landingTermPos.getX() + 0.5, landingTermPos.getY(), landingTermPos.getZ() + 2.5);
        FlightOpsPairingHelper.tryInteractWithTerminal(level, landingTermPos, creativePlayer, dataPad);
        FlightOpsPairingHelper.tryInteractWithTerminal(level, vehicleTermPos, creativePlayer, dataPad);
        dataPad.set(GCDataComponents.DATAPAD_FLIGHT_OPS,
                dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY).withAntennaTier(3));

        FlightOpsSnapshotPayload snap = FlightOpsService.buildSnapshot(creativePlayer);
        helper.assertTrue(snap.researchUnlocked(), "Creative player must have Flight Ops unlocked");
        helper.assertTrue(snap.installedAntennaTier() == 3, "Snapshot must report Antenna Mk III");
        helper.assertTrue(snap.terminals().size() == 2, "Snapshot must include both paired terminals");

        FlightOpsSnapshotPayload.TerminalTelemetry lpSnap = snap.terminals().get(0);
        helper.assertTrue(lpSnap.online() && lpSnap.inRange(), "LandingPad must be online and in range");
        helper.assertTrue(lpSnap.platformTelemetryTier() == 1 && lpSnap.effectiveLinkTier() == 1,
                "LandingPad effective link must be min(3, 1) = 1, got " + lpSnap.effectiveLinkTier());
        helper.assertFalse(lpSnap.canRemoteLaunch(), "LandingPad must not allow remote launch while upgrade work blocks T-0");

        FlightOpsSnapshotPayload.TerminalTelemetry vpSnap = snap.terminals().get(1);
        helper.assertTrue(vpSnap.online() && vpSnap.inRange(), "5x5 VehiclePad must be online and in range");
        helper.assertTrue(vpSnap.platformTelemetryTier() == 2 && vpSnap.effectiveLinkTier() == 2,
                "5x5 VehiclePad effective link must be min(3, 2) = 2, got " + vpSnap.effectiveLinkTier());
        helper.assertTrue(vpSnap.energyCapacityGj() == VehiclePadTerminalBlockEntity.BASE_ENERGY_CAPACITY_GJ,
                "VehiclePad snapshot must carry exact 64-bit energy capacity");

        helper.succeed();
    }
}
