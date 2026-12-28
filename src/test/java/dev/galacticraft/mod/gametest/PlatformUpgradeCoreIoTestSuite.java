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
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.part.modular.RocketLivery;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.PlatformUpgradeSocketBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartSpec;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;
import java.util.UUID;

/**
 * Headless GameTest regression suite for Phase 3 platform upgrade core:
 * <ul>
 *   <li>Zero direct pipe/cable/item inputs on Terminals</li>
 *   <li>Dedicated color-coded lateral perimeter I/O ports (Water/Propellant/Energy/Cargo)</li>
 *   <li>Exclusive physical I/O per installed upgrade on {@link PlatformUpgradeSocketBlockEntity}</li>
 *   <li>Strict tier caps, 1/family uniqueness, propellant lock, proximity T-0 interlock, timed work + NBT</li>
 *   <li>Safe legacy save migration refunding excess sockets while preserving assembled rockets</li>
 * </ul>
 */
public class PlatformUpgradeCoreIoTestSuite implements GalacticraftGameTest {
    private static final String PLATFORM_ARENA = "galacticraft-test:platform_arena";

    private static ItemStack partStack(String modelId, RocketPartCategory fallback) {
        RocketPartSpec spec = RocketPartCatalog.getInstance().getPart(modelId);
        RocketPartConfig cfg = spec != null
                ? spec.toConfig(RocketLivery.WHITE)
                : RocketPartCatalog.getInstance().defaultConfigFor(fallback);
        return ModularRocketPartBlockItem.createConfiguredStack(cfg);
    }

    private static HangarTerminalBlockEntity createFormedTerminal(
            GameTestHelper helper,
            BlockPos termRel,
            PlatformType type,
            PlatformSize size
    ) {
        helper.setBlock(termRel, GCBlocks.HANGAR_TERMINAL.defaultBlockState()
                .setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        HangarTerminalBlockEntity terminal = helper.getBlockEntity(termRel);
        helper.assertTrue(terminal != null, "Expected HangarTerminalBlockEntity at " + termRel);
        terminal.setPlatformType(type);
        terminal.setPlatformSize(size);
        helper.assertTrue(terminal.assemblePlatform(true), "Expected formed " + size.modelKey(type) + " platform");
        return terminal;
    }

    private static void assemble3x3Rocket(GameTestHelper helper, HangarTerminalBlockEntity terminal) {
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("cargo_bay_pressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(3, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected 3x3 rocket to assemble");
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeCore", timeoutTicks = 60)
    public void testZeroTerminalInputsAndDedicatedPerimeterIoPorts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_3X3);
        assemble3x3Rocket(helper, terminal);

        BlockPos termAbs = helper.absolutePos(termRel);
        // 1. ZERO direct inputs on HangarTerminal across all 6 faces
        for (Direction dir : Direction.values()) {
            helper.assertTrue(FluidStorage.SIDED.find(level, termAbs, dir) == null,
                    "HangarTerminal must expose ZERO direct FluidStorage on face " + dir);
            helper.assertTrue(EnergyStorage.SIDED.find(level, termAbs, dir) == null,
                    "HangarTerminal must expose ZERO direct EnergyStorage on face " + dir);
            helper.assertTrue(ItemStorage.SIDED.find(level, termAbs, dir) == null,
                    "HangarTerminal must expose ZERO direct ItemStorage on face " + dir);
        }

        // 2. Perimeter I/O ports expose strictly their dedicated color-coded resource
        PlatformBlueprint bp = terminal.getActiveBlueprint();
        BlockPos padCenter = terminal.getPadCenterPos();
        Direction facing = terminal.getFacing();

        for (PlatformBlueprint.IoPort port : bp.ioPorts()) {
            BlockPos portPos = PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos());
            Direction outward = PlatformBlueprint.toWorldDirection(facing, port.localOutwardFacing());
            Storage<FluidVariant> fluid = FluidStorage.SIDED.find(level, portPos, outward);
            EnergyStorage energy = EnergyStorage.SIDED.find(level, portPos, outward);
            Storage<ItemVariant> items = ItemStorage.SIDED.find(level, portPos, outward);

            switch (port.portType()) {
                case WATER -> {
                    helper.assertTrue(fluid != null && energy == null && items == null,
                            "WATER perimeter port must expose only FluidStorage");
                    try (Transaction tx = Transaction.openOuter()) {
                        long fuelAccepted = fluid.insert(FluidVariant.of(GCFluids.FUEL), FluidConstants.BUCKET, tx);
                        long waterAccepted = fluid.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 4L, tx);
                        helper.assertTrue(fuelAccepted == 0L, "WATER port must reject rocket fuel");
                        helper.assertTrue(waterAccepted == FluidConstants.BUCKET * 4L, "WATER port must accept 4B water");
                        tx.commit();
                    }
                    helper.assertTrue(terminal.getWaterDelugeDroplets() == FluidConstants.BUCKET * 4L,
                            "Expected 4B water in deluge tank");
                }
                case PROPELLANT -> {
                    helper.assertTrue(fluid != null && energy == null && items == null,
                            "PROPELLANT perimeter port must expose only FluidStorage");
                    try (Transaction tx = Transaction.openOuter()) {
                        long waterAccepted = fluid.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
                        long fuelAccepted = fluid.insert(FluidVariant.of(GCFluids.FUEL), FluidConstants.BUCKET * 2L, tx);
                        helper.assertTrue(waterAccepted == 0L, "PROPELLANT port must reject water");
                        helper.assertTrue(fuelAccepted == FluidConstants.BUCKET * 2L, "PROPELLANT port must accept 2B fuel");
                        tx.commit();
                    }
                    helper.assertTrue(terminal.getRocketFuelDroplets() == FluidConstants.BUCKET * 2L,
                            "Expected 2B fuel in rocket");
                }
                case ENERGY -> {
                    helper.assertTrue(energy != null && fluid == null && items == null,
                            "ENERGY perimeter port must expose only EnergyStorage");
                    try (Transaction tx = Transaction.openOuter()) {
                        long inserted = energy.insert(2_500L, tx);
                        helper.assertTrue(inserted == 2_500L, "ENERGY port must accept 2,500 GJ");
                        tx.commit();
                    }
                    helper.assertTrue(terminal.getRocketEnergy() == 2_500L, "Expected 2,500 GJ rocket energy");
                }
                case CARGO -> {
                    helper.assertTrue(items != null && fluid == null && energy == null,
                            "CARGO perimeter port must expose only ItemStorage");
                    try (Transaction tx = Transaction.openOuter()) {
                        long inserted = items.insert(ItemVariant.of(Items.IRON_INGOT), 16L, tx);
                        helper.assertTrue(inserted == 16L, "CARGO port must accept 16 iron ingots");
                        tx.commit();
                    }
                }
            }
        }

        // 3. Non-port proxy (pad center) exposes NO direct Transfer API I/O
        helper.assertTrue(FluidStorage.SIDED.find(level, padCenter, Direction.UP) == null,
                "Non-port proxy must not expose FluidStorage");
        helper.assertTrue(EnergyStorage.SIDED.find(level, padCenter, Direction.UP) == null,
                "Non-port proxy must not expose EnergyStorage");
        helper.assertTrue(ItemStorage.SIDED.find(level, padCenter, Direction.UP) == null,
                "Non-port proxy must not expose ItemStorage");

        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeCore", timeoutTicks = 80)
    public void testInternalHudUpgradeSlotsTierCapUniquenessAndPerimeterBuffers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_1X1);
        helper.assertTrue(terminal.getActiveSockets().isEmpty(),
                "Formed platform must NOT place physical side-wing socket blocks on the deck");
        helper.assertTrue(terminal.getUpgradeSlotCount() == 2,
                "Rebalanced 1x1 platform must expose exactly 2 internal HUD upgrade slots");

        // Strict tier lock: 1x1 rejects Mk II
        ItemStack mk2Stack = new ItemStack(GCItems.PLATFORM_UPGRADE_SAFETY_MK2);
        helper.assertTrue(!terminal.tryInstallUpgrade(0, mk2Stack, null),
                "1x1 platform must reject Mk II upgrade");
        helper.assertTrue(mk2Stack.getCount() == 1, "Rejected upgrade item must not be consumed");

        // Install SAFETY Mk I into internal slot #0 (timed work)
        ItemStack safetyMk1 = new ItemStack(GCItems.PLATFORM_UPGRADE_SAFETY_MK1);
        helper.assertTrue(terminal.tryInstallUpgrade(0, safetyMk1, null),
                "1x1 platform must accept Safety Mk I into internal slot #0");
        helper.assertTrue(safetyMk1.isEmpty(), "Accepted survival upgrade item must be consumed");

        // Uniqueness lock: second SAFETY upgrade rejected on slot #1
        ItemStack dupSafety = new ItemStack(GCItems.PLATFORM_UPGRADE_SAFETY_MK1);
        helper.assertTrue(!terminal.tryInstallUpgrade(1, dupSafety, null),
                "Duplicate upgrade family must be rejected (max 1 per family)");

        // Activate POWER_LOGISTICS Mk I in internal slot #1 -> enables 100k GJ buffer on Yellow Perimeter Energy Port!
        PlatformUpgradeSlotState slot1 = terminal.getUpgradeSlot(1);
        helper.assertTrue(slot1 != null, "Expected internal slot1");
        slot1.setInstalled(PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK1);
        helper.assertTrue(terminal.getPlatformEnergyCapacity() == 100_000L,
                "POWER_LOGISTICS Mk I must unlock 100,000 GJ platform buffer");

        PlatformBlueprint bp = terminal.getActiveBlueprint();
        BlockPos energyPortPos = null;
        Direction energyOutward = Direction.SOUTH;
        for (PlatformBlueprint.IoPort port : bp.ioPorts()) {
            if (port.portType() == PlatformIoPortType.ENERGY) {
                energyPortPos = PlatformBlueprint.toWorldPos(terminal.getPadCenterPos(), terminal.getFacing(), port.localPos());
                energyOutward = PlatformBlueprint.toWorldDirection(terminal.getFacing(), port.localOutwardFacing());
            }
        }
        helper.assertTrue(energyPortPos != null, "Expected ENERGY perimeter port on 1x1 platform");
        EnergyStorage portEnergy = EnergyStorage.SIDED.find(level, energyPortPos, energyOutward);
        helper.assertTrue(portEnergy != null, "Yellow ENERGY perimeter port must expose EnergyStorage");
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = portEnergy.insert(25_000L, tx);
            helper.assertTrue(inserted == 25_000L, "Yellow ENERGY port must accept 25,000 GJ into POWER_LOGISTICS buffer");
            tx.commit();
        }
        helper.assertTrue(terminal.getPlatformEnergy() == 25_000L,
                "Expected 25,000 GJ stored in platform buffer");

        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeCore", timeoutTicks = 80)
    public void testPropellantProximityInterlocksAndTimedWorkNbt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_3X3);
        assemble3x3Rocket(helper, terminal);

        // Start timed installation of ASSEMBLY Mk I (blocksLaunchDuringWork == true)
        ItemStack assemblyMk1 = new ItemStack(GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK1);
        helper.assertTrue(terminal.tryInstallUpgrade(0, assemblyMk1, null),
                "Expected timed Assembly Mk I install to start");

        helper.runAfterDelay(15, () -> {
            PlatformUpgradeSlotState slot0 = terminal.getUpgradeSlot(0);
            helper.assertTrue(slot0 != null && slot0.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING,
                    "Expected slot0 still INSTALLING after 15 ticks");
            helper.assertTrue(slot0.workProgressTicks() >= 10,
                    "Expected timed construction progress to advance via serverTick, got " + slot0.workProgressTicks());

            // Verify NBT persistence of timed construction progress
            int savedProgress = slot0.workProgressTicks();
            CompoundTag nbt = terminal.saveWithoutMetadata(level.registryAccess());
            HangarTerminalBlockEntity copy = new HangarTerminalBlockEntity(terminal.getBlockPos(), terminal.getBlockState());
            copy.loadWithComponents(nbt, level.registryAccess());
            PlatformUpgradeSlotState reloaded = copy.getUpgradeSlot(0);
            helper.assertTrue(reloaded != null
                            && reloaded.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING
                            && reloaded.family() == PlatformUpgradeFamily.ASSEMBLY
                            && reloaded.tier() == PlatformUpgradeTier.MK1
                            && reloaded.workProgressTicks() == savedProgress,
                    "Timed upgrade work progress must survive NBT save/load");

            // Load fuel and verify proximity interlock blocks launch while ASSEMBLY is installing
            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), FluidConstants.BUCKET * 4L);
            helper.assertTrue(!terminal.startLaunchSequence(null),
                    "Proximity interlock must block T-0 launch while ASSEMBLY upgrade is under construction");

            // Propellant > 0 must block installing a new upgrade on socket #1
            ItemStack teleMk1 = new ItemStack(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1);
            helper.assertTrue(!terminal.tryInstallUpgrade(1, teleMk1, null),
                    "Propellant > 0 must block installing upgrades");

            // Cancel ASSEMBLY installation -> refunds item and clears proximity lock
            helper.assertTrue(terminal.tryRemoveOrCancelUpgrade(0, null),
                    "Cancelling active installation must succeed");
            helper.assertTrue(terminal.getUpgradeSlot(0).isEmpty(), "Cancelled slot must be empty");

            // Drain fuel -> install TELEMETRY Mk I (blocksLaunchDuringWork == false), re-fuel, launch MUST succeed!
            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), 0L);
            helper.assertTrue(terminal.tryInstallUpgrade(1, teleMk1, null),
                    "Expected Telemetry Mk I timed install to start once fuel drained");
            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), FluidConstants.BUCKET * 4L);
            helper.assertTrue(terminal.startLaunchSequence(null),
                    "Telemetry construction (Families 5-6) must ALLOW T-0 launch");
            terminal.abortLaunchSequence("test cleanup");

            // Complete Telemetry Mk I instantly in Creative, then verify propellant > 0 also blocks REMOVING an INSTALLED upgrade
            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), 0L);
            helper.assertTrue(terminal.tryRemoveOrCancelUpgrade(1, null), "Expected cancel of Telemetry install to succeed");
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                    new GameProfile(UUID.randomUUID(), "CreativeUpgradeTest"), false);
            ServerPlayer creativePlayer = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
            Connection conn = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(conn);
            new ServerGamePacketListenerImpl(level.getServer(), conn, creativePlayer, cookie);
            creativePlayer.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
            helper.assertTrue(terminal.tryInstallUpgrade(1, new ItemStack(GCItems.PLATFORM_UPGRADE_TELEMETRY_MK1), creativePlayer),
                    "Creative install must complete Telemetry Mk I immediately");
            helper.assertTrue(terminal.getUpgradeSlot(1).workState() == PlatformUpgradeSlotState.WorkState.INSTALLED,
                    "Expected Telemetry Mk I to be INSTALLED before fueled-removal test");

            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), FluidConstants.BUCKET * 2L);
            helper.assertTrue(!terminal.tryRemoveOrCancelUpgrade(1, null),
                    "Propellant > 0 must block REMOVING an INSTALLED upgrade");
            helper.assertTrue(terminal.getUpgradeSlot(1).workState() == PlatformUpgradeSlotState.WorkState.INSTALLED,
                    "Blocked removal must leave installed upgrade intact");

            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), 0L);
            helper.assertTrue(terminal.tryRemoveOrCancelUpgrade(1, null),
                    "Draining propellant must allow starting timed removal of INSTALLED upgrade");
            helper.assertTrue(terminal.getUpgradeSlot(1).workState() == PlatformUpgradeSlotState.WorkState.REMOVING,
                    "Expected slot 1 to enter REMOVING once propellant is drained");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeCore", timeoutTicks = 60)
    public void testLegacySaveMigrationRefundsExcessSocketsAndPreservesRocket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_3X3);
        assemble3x3Rocket(helper, terminal);
        terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), FluidConstants.BUCKET * 3L);
        terminal.getRocketCargo().setItem(0, new ItemStack(Items.GOLD_INGOT, 24));

        // Capture formed terminal NBT first, then simulate a legacy v1 save on disk:
        // 4 old sockets (Z in {-2, -1, 1, 2}) saved in SavedBlocks and replaced by proxies,
        // no ActiveSockets, no SaveSchemaVersion tag.
        BlockPos padCenter = terminal.getPadCenterPos();
        Direction facing = terminal.getFacing();
        CompoundTag legacyTag = terminal.saveWithoutMetadata(level.registryAccess());
        legacyTag.remove("ActiveSockets");
        legacyTag.remove("UpgradeSlots");
        legacyTag.remove("SaveSchemaVersion");
        ListTag savedBlocks = legacyTag.getList("SavedBlocks", CompoundTag.TAG_COMPOUND);
        for (int z : new int[]{-2, -1, 1, 2}) {
            BlockPos oldSocketWorld = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(-4, 0, z));
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", oldSocketWorld.asLong());
            entry.put("State", NbtUtils.writeBlockState(GCBlocks.PLATFORM_UPGRADE_SOCKET.defaultBlockState()));
            savedBlocks.add(entry);
        }
        legacyTag.put("SavedBlocks", savedBlocks);

        // Unlink sockets before swapping world blocks to proxies so onRemove does not trigger teardown
        List<BlockPos> prevSockets = List.copyOf(terminal.getActiveSockets());
        MultiblockLinkManager.unlinkAll(level, prevSockets);
        for (BlockPos liveSocket : prevSockets) {
            level.setBlock(liveSocket, GCBlocks.PLATFORM_PROXY.defaultBlockState()
                    .setValue(AbstractBoundsProxyBlock.SHAPE, dev.galacticraft.api.multiblock.BoundsShape.SLAB_8PX), Block.UPDATE_CLIENTS);
        }

        // Reload legacy NBT into terminal and run migration
        terminal.loadWithComponents(legacyTag, level.registryAccess());
        int refunded = terminal.migrateLegacyPlatformIfNeeded(level);

        // Old 3x3 had 4 wing sockets ({-2,-1,1,2}); new internal HUD system refunds all 4 legacy socket blocks
        // and exposes 3 internal HUD upgrade slots while keeping the deck clean!
        helper.assertTrue(refunded == 4, "Expected all 4 legacy wing sockets refunded, got " + refunded);
        helper.assertTrue(terminal.getActiveSockets().isEmpty(),
                "Expected 0 physical sockets after migration to internal HUD slots");
        helper.assertTrue(terminal.getUpgradeSlotCount() == 3,
                "Expected 3 internal HUD upgrade slots on 3x3 platform after migration");

        // Verify refunded socket ItemEntity spawned near terminal
        List<ItemEntity> drops = level.getEntitiesOfClass(
                ItemEntity.class,
                new AABB(terminal.getBlockPos()).inflate(3.0),
                e -> e.getItem().is(GCBlocks.PLATFORM_UPGRADE_SOCKET.asItem())
        );
        int droppedCount = drops.stream().mapToInt(e -> e.getItem().getCount()).sum();
        helper.assertTrue(droppedCount >= 4, "Expected at least 4 refunded socket items dropped, got " + droppedCount);

        // CRITICAL: Assembled rocket, fuel and cargo must be 100% preserved!
        helper.assertTrue(terminal.isRocketAssembled(), "Migration must NOT delete assembled rocket");
        helper.assertTrue(terminal.getRocketFuelDroplets() == FluidConstants.BUCKET * 3L,
                "Migration must preserve rocket fuel");
        helper.assertTrue(terminal.getRocketCargo().getItem(0).is(Items.GOLD_INGOT)
                        && terminal.getRocketCargo().getItem(0).getCount() == 24,
                "Migration must preserve rocket cargo");

        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, timeoutTicks = 220)
    public void interactiveTowerElevatorTravelsToSelectedFloorsAndRelocatesProxies(GameTestHelper helper) {
        HangarTerminalBlockEntity terminal = createFormedTerminal(
                helper,
                new BlockPos(24, 2, 24),
                PlatformType.VERTICAL,
                PlatformSize.SIZE_5X5
        );
        ServerLevel level = helper.getLevel();
        var track = dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry.getElevatorTrack(
                PlatformType.VERTICAL,
                PlatformSize.SIZE_5X5
        );
        helper.assertTrue(track != null && track.stopCount() >= 4, "Expected V5x5 elevator track with >= 4 stops");

        // Starts docked at ground (stop 0)
        HangarTerminalBlockEntity.serverTick(level, terminal.getBlockPos(), terminal.getBlockState(), terminal);
        helper.assertTrue(terminal.getElevatorCurrentStopIndex() == 0, "Elevator must start docked at ground stop 0");
        helper.assertTrue(!terminal.isElevatorMoving(), "Interactive elevator must stay parked until a floor is selected");

        // Command elevator to Mid Catwalk (stop 2) and tick server until arrival
        helper.assertTrue(terminal.commandElevatorFloor(2), "Expected commandElevatorFloor(2) to succeed");
        helper.assertTrue(terminal.isElevatorMoving(), "Elevator must enter moving state toward stop 2");
        double expectedStop2Y = track.getStop(2).floorTopLocalY();
        for (int t = 0; t < 80; t++) {
            HangarTerminalBlockEntity.serverTick(level, terminal.getBlockPos(), terminal.getBlockState(), terminal);
        }
        helper.assertTrue(!terminal.isElevatorMoving(), "Elevator should arrive at stop 2 within 80 ticks");
        helper.assertTrue(terminal.getElevatorCurrentStopIndex() == 2,
                "Expected elevatorCurrentStopIndex == 2, got " + terminal.getElevatorCurrentStopIndex());
        helper.assertTrue(Math.abs(terminal.getElevatorCurrentLocalY() - expectedStop2Y) < 1.0E-3D,
                "Expected elevatorCurrentLocalY=" + expectedStop2Y + ", got " + terminal.getElevatorCurrentLocalY());

        // Verify ELEVATOR_FLOOR proxy relocated to stop 2 block elevation
        BlockPos padCenter = terminal.getPadCenterPos();
        int expectedWorldFloorY = padCenter.getY() + net.minecraft.util.Mth.floor(expectedStop2Y - 1.0E-4D);
        BlockPos cabLocal = new BlockPos(
                net.minecraft.util.Mth.floor(track.originX() + 0.5D),
                net.minecraft.util.Mth.floor(expectedStop2Y - 1.0E-4D),
                net.minecraft.util.Mth.floor(track.originZ() + 0.5D)
        );
        BlockPos cabWorld = dev.galacticraft.mod.content.block.platform.PlatformBlueprint.toWorldPos(
                padCenter, terminal.getFacing(), cabLocal
        );
        helper.assertTrue(cabWorld.getY() == expectedWorldFloorY, "Sanity check cabWorld Y");
        var floorState = level.getBlockState(cabWorld);
        helper.assertTrue(
                floorState.getBlock() instanceof dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock
                        && floorState.getValue(AbstractBoundsProxyBlock.SHAPE) == dev.galacticraft.api.multiblock.BoundsShape.ELEVATOR_FLOOR,
                "Expected relocated ELEVATOR_FLOOR proxy at " + cabWorld + ", found " + floorState
        );

        // Command return to Ground (stop 0)
        helper.assertTrue(terminal.commandElevatorFloor(0), "Expected return command to stop 0");
        for (int t = 0; t < 80; t++) {
            HangarTerminalBlockEntity.serverTick(level, terminal.getBlockPos(), terminal.getBlockState(), terminal);
        }
        helper.assertTrue(terminal.getElevatorCurrentStopIndex() == 0 && !terminal.isElevatorMoving(),
                "Elevator must return cleanly to ground stop 0");

        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "adaptiveCrewBridge", timeoutTicks = 300)
    public void adaptiveCrewAccessBridgeAdaptsToCapsuleHeightDocksElevatorAndRetractsOnLaunch(GameTestHelper helper) {
        HangarTerminalBlockEntity terminal = createFormedTerminal(
                helper,
                new BlockPos(8, 1, 13),
                PlatformType.VERTICAL,
                PlatformSize.SIZE_9X9
        );
        ServerLevel level = helper.getLevel();
        var track = dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry.getElevatorTrack(
                PlatformType.VERTICAL,
                PlatformSize.SIZE_9X9
        );
        var spec = dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry.getCrewBridgeSpec(
                PlatformType.VERTICAL,
                PlatformSize.SIZE_9X9
        );
        helper.assertTrue(track != null && spec != null, "Expected V9x9 elevator track and CrewBridgeSpec");

        // Before mounting a rocket: bridge has no active capsule target and stays retracted at 0.0
        HangarTerminalBlockEntity.serverTick(level, terminal.getBlockPos(), terminal.getBlockState(), terminal);
        helper.assertTrue(!terminal.hasActiveCrewBridgeTarget(), "Bridge must have no capsule target on empty pad");
        helper.assertTrue(terminal.getCrewBridgeCurrentExtension() <= 1.0E-4D, "Bridge must stay retracted on empty pad");

        // Mount a real 3-part 3x3 rocket so the Gemini crew capsule rests at local Y = 5
        // (strictly between V9x9 ground=1.0 and olm_deck=8.15, forcing a dynamic non-static Capsule Access stop)
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected 3-part 3x3 rocket to assemble on V9x9");
        helper.assertTrue(terminal.getAssembledRocketPartPositions().size() == 3,
                "Expected all 3 rocket parts assembled, got " + terminal.getAssembledRocketPartPositions().size());
        helper.assertTrue(terminal.creativeToggleFillRocket(), "Expected 3x3 rocket to fill to 100%");

        BlockPos padCenter = terminal.getPadCenterPos();
        double capsuleBaseY = 5.0D;
        for (var part : terminal.getAssemblyGraph().allActiveParts()) {
            if (part.config().category() == RocketPartCategory.COMMAND) {
                capsuleBaseY = part.relativePos().getY();
            }
        }

        // Tick until Crew Access Bridge glides from parked Y=23.75 down to local Y=5.0 and extends to 3x3 capsule skin
        double expectedY = spec.resolveFloorLocalY(capsuleBaseY, track);
        double expectedExt = spec.resolveExtensionForCapsuleRadius(1.5D);
        helper.assertTrue(spec.matchingStaticStopIndex(expectedY, track) < 0,
                "Expected non-static dynamic capsule stop on V9x9 for Y=" + expectedY);
        for (int t = 0; t < 160; t++) {
            HangarTerminalBlockEntity.serverTick(level, terminal.getBlockPos(), terminal.getBlockState(), terminal);
        }
        helper.assertTrue(terminal.hasActiveCrewBridgeTarget(), "Expected active crew bridge target with mounted capsule");
        helper.assertTrue(terminal.isCrewBridgeDocked(), "Expected crew bridge docked within 160 ticks");
        helper.assertTrue(Math.abs(terminal.getCrewBridgeCurrentLocalY() - expectedY) < 1.0E-3D,
                "Expected bridge Y=" + expectedY + ", got " + terminal.getCrewBridgeCurrentLocalY());
        helper.assertTrue(Math.abs(terminal.getCrewBridgeCurrentExtension() - expectedExt) < 1.0E-3D,
                "Expected bridge ext=" + expectedExt + ", got " + terminal.getCrewBridgeCurrentExtension());

        // Verify solid walkable ELEVATOR_FLOOR proxy exists along the extended Crew Access Bridge span (+X from anchorX=-6.0)
        BlockPos bridgeLocal = new BlockPos(-4, net.minecraft.util.Mth.floor(expectedY - 1.0E-4D), 0);
        BlockPos bridgeWorld = dev.galacticraft.mod.content.block.platform.PlatformBlueprint.toWorldPos(
                padCenter, terminal.getFacing(), bridgeLocal
        );
        var bridgeState = level.getBlockState(bridgeWorld);
        helper.assertTrue(
                bridgeState.getBlock() instanceof dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock
                        && bridgeState.getValue(AbstractBoundsProxyBlock.SHAPE) == dev.galacticraft.api.multiblock.BoundsShape.ELEVATOR_FLOOR,
                "Expected walkable Crew Bridge proxy at " + bridgeWorld + ", found " + bridgeState
        );
        var bridgeShape = terminal.resolveProxyVoxelShape(bridgeState, level, bridgeWorld);
        helper.assertTrue(bridgeShape != null && !bridgeShape.isEmpty(), "Expected solid resolved VoxelShape on Crew Bridge proxy");

        // Command elevator to dynamic CAPSULE_ACCESS_STOP_INDEX and verify flush arrival at bridge Y
        helper.assertTrue(
                terminal.commandElevatorFloor(dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX),
                "Expected elevator to accept CAPSULE_ACCESS_STOP_INDEX"
        );
        for (int t = 0; t < 80; t++) {
            HangarTerminalBlockEntity.serverTick(level, terminal.getBlockPos(), terminal.getBlockState(), terminal);
        }
        helper.assertTrue(!terminal.isElevatorMoving(), "Elevator must arrive at dynamic capsule floor");
        helper.assertTrue(Math.abs(terminal.getElevatorCurrentLocalY() - expectedY) < 1.0E-3D,
                "Elevator must dock flush with bridge Y=" + expectedY + ", got " + terminal.getElevatorCurrentLocalY());

        // Trigger launch countdown (T-10s) -> bridge must retract cleanly to 0.0 and clear its extended proxies
        helper.assertTrue(
                terminal.startAutonomousLaunchSequence(1, 2, terminal.getBlockPos()),
                "Expected launch sequence to start for retraction test"
        );
        for (int t = 0; t < 40; t++) {
            HangarTerminalBlockEntity.serverTick(level, terminal.getBlockPos(), terminal.getBlockState(), terminal);
        }
        helper.assertTrue(terminal.getCrewBridgeCurrentExtension() <= 1.0E-4D,
                "Crew bridge must retract completely during T-10s countdown, got " + terminal.getCrewBridgeCurrentExtension());
        helper.assertTrue(level.getBlockState(bridgeWorld).isAir(),
                "Extended Crew Bridge proxy must be cleared back to AIR upon retraction");

        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformNocturnalLighting", timeoutTicks = 240)
    public void formedPlatformAndCampusLabEmitRealBlockLightAndCleanUpCompletely(GameTestHelper helper) {
        HangarTerminalBlockEntity terminal = createFormedTerminal(
                helper,
                new BlockPos(8, 2, 13),
                PlatformType.VERTICAL,
                PlatformSize.SIZE_11X11
        );
        ServerLevel level = helper.getLevel();
        BlockPos padCenter = terminal.getPadCenterPos();
        Direction facing = terminal.getFacing();
        var cleanroomMap = dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry.getCampusLab(
                dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD
        );
        BlockPos labLocalSample = BlockPos.containing(
                cleanroomMap.placement().originX(),
                cleanroomMap.placement().originY() + 2.0D,
                cleanroomMap.placement().originZ()
        );
        BlockPos labWorldSample = dev.galacticraft.mod.content.block.platform.PlatformBlueprint.toWorldPos(
                padCenter, facing, labLocalSample
        );

        helper.startSequence()
                .thenWaitUntil(() -> {
                    // 1. Wait for async ThreadedLevelLightEngine to propagate formed V11x11 deck light (>= 10)
                    int deckBlockLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, padCenter.above());
                    helper.assertTrue(
                            deckBlockLight >= 10,
                            "Expected real block light >= 10 at V11x11 padCenter.above() " + padCenter.above() + ", got " + deckBlockLight
                    );
                })
                .thenExecute(() -> {
                    // 2. Install NW Cleanroom Campus Lab -> real interior block light >= 10 from ceiling luminaires
                    helper.assertTrue(
                            terminal.setInstalledCampusLabMask(dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD.bitMask()),
                            "Expected NW Cleanroom lab install to succeed"
                    );
                })
                .thenWaitUntil(() -> {
                    int labBlockLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, labWorldSample);
                    helper.assertTrue(
                            labBlockLight >= 10,
                            "Expected real block light >= 10 inside NW Cleanroom at " + labWorldSample + ", got " + labBlockLight
                    );
                })
                .thenExecute(() -> {
                    // 3. Remove NW Cleanroom lab -> synchronously verify every lab-only emitter is cleared
                    helper.assertTrue(terminal.setInstalledCampusLabMask(0), "Expected NW Cleanroom lab removal to succeed");
                    for (var lv : cleanroomMap.lights()) {
                        BlockPos lp = dev.galacticraft.mod.content.block.platform.PlatformBlueprint.toWorldPos(
                                padCenter, facing, lv.localPos()
                        );
                        if (dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry.getLightLevel(
                                PlatformType.VERTICAL, PlatformSize.SIZE_11X11, lv.localPos()) == 0) {
                            helper.assertTrue(
                                    level.getBlockState(lp).getLightEmission() == 0,
                                    "Removed Campus Lab light emitter must be cleared at " + lp + ", found " + level.getBlockState(lp)
                            );
                        }
                    }
                })
                .thenWaitUntil(() -> {
                    int labLightAfterRemove = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, labWorldSample);
                    helper.assertTrue(
                            labLightAfterRemove <= 6,
                            "Removing Campus Lab must extinguish lab interior lighting (leaving at most distant base spillover <= 6) at "
                                    + labWorldSample + ", got " + labLightAfterRemove
                    );
                    int deckLightStillLit = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, padCenter.above());
                    helper.assertTrue(
                            deckLightStillLit >= 10,
                            "Base platform deck must remain lit after lab removal, got " + deckLightStillLit
                    );
                })
                .thenExecute(() -> {
                    // 4. Disassemble entire platform -> zero residual light anywhere (deck AND lab bay)
                    terminal.disassemblePlatform(null, false);
                })
                .thenWaitUntil(() -> {
                    int deckLightAfterTeardown = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, padCenter.above());
                    helper.assertTrue(
                            deckLightAfterTeardown == 0,
                            "Disassembling platform must extinguish all block light at " + padCenter.above() + ", got " + deckLightAfterTeardown
                    );
                    int labLightAfterTeardown = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, labWorldSample);
                    helper.assertTrue(
                            labLightAfterTeardown == 0,
                            "Disassembling platform must leave 0 block light in lab bay at " + labWorldSample + ", got " + labLightAfterTeardown
                    );
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformLightingControls", timeoutTicks = 280)
    public void physicalLabLightSwitchAndCentralBreakerPanelControlRealBlockLight(GameTestHelper helper) {
        HangarTerminalBlockEntity terminal = createFormedTerminal(
                helper,
                new BlockPos(8, 2, 13),
                PlatformType.VERTICAL,
                PlatformSize.SIZE_11X11
        );
        ServerLevel level = helper.getLevel();
        BlockPos padCenter = terminal.getPadCenterPos();
        Direction facing = terminal.getFacing();
        var cleanroomLab = dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD;
        var cleanroomMap = dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry.getCampusLab(cleanroomLab);
        helper.assertTrue(terminal.setInstalledCampusLabMask(cleanroomLab.bitMask()), "Expected NW Cleanroom install");

        BlockPos switchLocal = cleanroomMap.lightSwitchVoxels().get(0);
        BlockPos switchWorld = dev.galacticraft.mod.content.block.platform.PlatformBlueprint.toWorldPos(padCenter, facing, switchLocal);
        BlockPos labLocalSample = BlockPos.containing(
                cleanroomMap.placement().originX(),
                cleanroomMap.placement().originY() + 2.0D,
                cleanroomMap.placement().originZ()
        );
        BlockPos labWorldSample = dev.galacticraft.mod.content.block.platform.PlatformBlueprint.toWorldPos(padCenter, facing, labLocalSample);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    int deckLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, padCenter.above());
                    int labLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, labWorldSample);
                    helper.assertTrue(deckLight >= 10 && labLight >= 10,
                            "Expected initial deck (" + deckLight + ") and NW lab (" + labLight + ") block light >= 10");
                })
                .thenExecute(() -> {
                    // 1. Click the physical wall light switch inside NW Cleanroom -> turns ONLY LAB_NW OFF
                    var hit = new net.minecraft.world.phys.BlockHitResult(
                            net.minecraft.world.phys.Vec3.atCenterOf(switchWorld), Direction.NORTH, switchWorld, false
                    );
                    var res = terminal.onProxyUse(level, switchWorld, player, hit);
                    helper.assertTrue(res.consumesAction(), "Clicking wall light switch proxy must consume interaction");
                    helper.assertFalse(
                            dev.galacticraft.mod.content.block.platform.PlatformLightingZone.LAB_NW.isEnabledIn(terminal.getLightingZoneMask()),
                            "Wall switch must toggle LAB_NW bit OFF"
                    );
                })
                .thenWaitUntil(() -> {
                    int labLightOff = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, labWorldSample);
                    int deckLightStillOn = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, padCenter.above());
                    helper.assertTrue(labLightOff <= 6, "Expected NW Cleanroom dark (<= 6) after wall switch OFF, got " + labLightOff);
                    helper.assertTrue(deckLightStillOn >= 10, "Base deck must remain lit (>= 10) when only LAB_NW is OFF, got " + deckLightStillOn);
                })
                .thenExecute(() -> {
                    // 2. Central Breaker Panel Master OFF -> extinguishes BOTH base deck and lab completely
                    terminal.setLightingAll(false, player);
                })
                .thenWaitUntil(() -> {
                    int deckAllOff = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, padCenter.above());
                    int labAllOff = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, labWorldSample);
                    helper.assertTrue(deckAllOff == 0 && labAllOff == 0,
                            "Master OFF must drop deck (" + deckAllOff + ") and lab (" + labAllOff + ") block light to 0");
                })
                .thenExecute(() -> {
                    // 3. Central Breaker Panel Master ON -> restores full illumination on deck and lab
                    terminal.setLightingAll(true, player);
                })
                .thenWaitUntil(() -> {
                    int deckRestored = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, padCenter.above());
                    int labRestored = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, labWorldSample);
                    helper.assertTrue(deckRestored >= 10 && labRestored >= 10,
                            "Master ON must restore deck (" + deckRestored + ") and lab (" + labRestored + ") block light >= 10");
                })
                .thenSucceed();
    }
}
