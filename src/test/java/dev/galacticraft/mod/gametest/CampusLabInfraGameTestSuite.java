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
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.CampusLabSlotState;
import dev.galacticraft.mod.content.block.platform.CampusLabType;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

import java.util.UUID;

/**
 * Headless GameTest regression suite for the clean Campus Lab 11x11 infrastructure:
 * timed 120s non-blocking Lab construction, kit refund on cancel, concurrent Lab slot isolation,
 * and external wall I/O ports (energy, fluid, item) backed by {@code CampusLabBufferState}.
 */
@SuppressWarnings("UnstableApiUsage")
public class CampusLabInfraGameTestSuite implements GalacticraftGameTest {
    private static final String PLATFORM_ARENA = "galacticraft-test:platform_arena";

    private static ServerPlayer createConnectedServerPlayer(ServerLevel level, String name, GameType gameType) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), name);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.connection = new ServerGamePacketListenerImpl(
                level.getServer(),
                connection,
                player,
                CommonListenerCookie.createInitial(profile, false)
        );
        player.setGameMode(gameType);
        return player;
    }

    @GameTest(template = PLATFORM_ARENA, batch = "campusLabInfraIo", timeoutTicks = 80)
    public void testCampusLabTimedBuildNonBlockingAndExternalIoPorts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DifficultyProfileSavedData.get(level).setDifficulty(GCModDifficulty.NORMAL);

        BlockPos termRel = new BlockPos(8, 2, 13);
        helper.setBlock(termRel, GCBlocks.HANGAR_TERMINAL.defaultBlockState()
                .setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        HangarTerminalBlockEntity terminal = helper.getBlockEntity(termRel);
        helper.assertTrue(terminal != null, "Expected HangarTerminalBlockEntity");
        terminal.setPlatformType(PlatformType.VERTICAL);
        terminal.setPlatformSize(PlatformSize.SIZE_11X11);
        helper.assertTrue(terminal.assemblePlatform(true), "Expected formed vertical_11x11 platform");

        ServerPlayer survivalOp = createConnectedServerPlayer(level, "LabBuilder", GameType.SURVIVAL);
        ItemStack neKit = new ItemStack(GCItems.CAMPUS_LAB_KIT_NE_ENGINEERING);

        // 1. Start timed 120s (2400t) construction of NE Engineering Annex
        helper.assertTrue(
                terminal.tryInstallCampusLab(CampusLabType.ENGINEERING_ANNEX, neKit, survivalOp),
                "Expected timed Campus Lab build to start"
        );
        helper.assertTrue(neKit.isEmpty(), "Survival kit must be consumed when starting construction");
        CampusLabSlotState neSlot = terminal.getCampusLabSlot(CampusLabType.ENGINEERING_ANNEX);
        helper.assertTrue(neSlot.workState() == CampusLabSlotState.WorkState.INSTALLING, "Lab must be INSTALLING");
        helper.assertTrue(neSlot.workTotalTicks() == 2400, "Expected 2400t (120s) Normal build duration, got " + neSlot.workTotalTicks());
        helper.assertFalse(terminal.isCampusLabInstalled(CampusLabType.ENGINEERING_ANNEX), "Lab must stay interdicted while building");
        helper.assertFalse(terminal.hasBlockingUpgradeConstruction(), "Campus Lab build MUST NOT block central pad rocket launches");

        // 2. Cancel installation refunds the kit cleanly
        helper.assertTrue(
                terminal.tryRemoveOrCancelCampusLab(CampusLabType.ENGINEERING_ANNEX, survivalOp),
                "Expected cancel during INSTALLING to succeed"
        );
        helper.assertTrue(neSlot.isEmpty(), "Cancelled Campus Lab slot must reset to EMPTY");
        helper.assertTrue(
                survivalOp.getInventory().countItem(GCItems.CAMPUS_LAB_KIT_NE_ENGINEERING) == 1,
                "Cancelled Campus Lab build must refund kit item"
        );

        // 3. Verify concurrent Lab B stays INSTALLING when Lab A completes instant install (no slot wipe)
        ItemStack nwKit = new ItemStack(GCItems.CAMPUS_LAB_KIT_NW_CLEANROOM);
        helper.assertTrue(
                terminal.tryInstallCampusLab(CampusLabType.CLEANROOM_PAYLOAD, nwKit, survivalOp),
                "Expected concurrent NW Cleanroom build to start"
        );
        ServerPlayer creativeOp = createConnectedServerPlayer(level, "CreativeBuilder", GameType.CREATIVE);
        ItemStack neKit2 = new ItemStack(GCItems.CAMPUS_LAB_KIT_NE_ENGINEERING);
        helper.assertTrue(
                terminal.tryInstallCampusLab(CampusLabType.ENGINEERING_ANNEX, neKit2, creativeOp),
                "Expected creative instant Campus Lab install to succeed"
        );
        helper.assertTrue(terminal.isCampusLabInstalled(CampusLabType.ENGINEERING_ANNEX), "NE Lab must now be operational");
        helper.assertTrue(
                terminal.getCampusLabSlot(CampusLabType.CLEANROOM_PAYLOAD).workState() == CampusLabSlotState.WorkState.INSTALLING,
                "Installing Lab A must NEVER wipe concurrent Lab B construction state"
        );

        // 4. Verify all 3 external wall I/O ports (energy, fluid, item) route into CampusLabBufferState
        BlockPos padCenter = terminal.getPadCenterPos();
        Direction facing = terminal.getFacing();
        PlatformCollisionRegistry.CampusLabCollisionMap neMap = PlatformCollisionRegistry.getCampusLab(CampusLabType.ENGINEERING_ANNEX);
        boolean verifiedEnergy = false;
        boolean verifiedFluid = false;
        boolean verifiedItem = false;

        for (PlatformCollisionRegistry.CampusLabIoPortSpec port : neMap.ioPorts()) {
            BlockPos worldPort = PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos());
            Direction outward = PlatformBlueprint.toWorldDirection(facing, port.localOutwardFacing());
            switch (port.portType()) {
                case "energy" -> {
                    EnergyStorage es = EnergyStorage.SIDED.find(level, worldPort, outward);
                    helper.assertTrue(es != null, "Expected EnergyStorage on NE Lab external energy port at " + worldPort);
                    try (Transaction tx = Transaction.openOuter()) {
                        long inserted = es.insert(2_000L, tx);
                        tx.commit();
                        helper.assertTrue(inserted == 2_000L, "Expected 2000 TRE inserted into NE Lab, got " + inserted);
                    }
                    verifiedEnergy = true;
                }
                case "fluid" -> {
                    Storage<FluidVariant> fs = FluidStorage.SIDED.find(level, worldPort, outward);
                    helper.assertTrue(fs != null, "Expected FluidStorage on NE Lab external fluid port at " + worldPort);
                    try (Transaction tx = Transaction.openOuter()) {
                        long inserted = fs.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
                        tx.commit();
                        helper.assertTrue(inserted == FluidConstants.BUCKET, "Expected 1B fluid inserted into NE Lab, got " + inserted);
                    }
                    verifiedFluid = true;
                }
                case "item" -> {
                    Storage<ItemVariant> is = ItemStorage.SIDED.find(level, worldPort, outward);
                    helper.assertTrue(is != null, "Expected ItemStorage on NE Lab external item port at " + worldPort);
                    try (Transaction tx = Transaction.openOuter()) {
                        long inserted = is.insert(ItemVariant.of(Items.IRON_INGOT), 8L, tx);
                        tx.commit();
                        helper.assertTrue(inserted == 8L, "Expected 8 items inserted into NE Lab, got " + inserted);
                    }
                    verifiedItem = true;
                }
                default -> helper.fail("Unexpected Campus Lab port type: " + port.portType());
            }
        }
        helper.assertTrue(verifiedEnergy && verifiedFluid && verifiedItem, "All 3 external I/O port types must work on installed Lab");
        helper.assertTrue(terminal.getCampusLabBuffer(CampusLabType.ENGINEERING_ANNEX).getEnergy() == 2_000L, "Lab energy buffer mismatch");
        helper.assertTrue(terminal.getCampusLabBuffer(CampusLabType.ENGINEERING_ANNEX).getFluidAmount() == FluidConstants.BUCKET, "Lab fluid buffer mismatch");

        terminal.disassemblePlatform(null, false);
        helper.succeed();
    }
}
