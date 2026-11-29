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

import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.part.modular.RocketLivery;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.AutoLaunchMode;
import dev.galacticraft.mod.content.block.entity.machine.CargoUnloaderBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartSpec;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Headless Minecraft GameTests validating Fase 2 Launch Controller and Autonomous Pad-to-Pad Flights:
 * <ul>
 *   <li>Global {@link LaunchFrequencySavedData} registration, collision rejection, and cleanup on block break</li>
 *   <li>Auto-launch triggers ({@code ROCKET_IS_FUELED}, {@code CARGO_IS_FULL}, {@code REDSTONE_SIGNAL})</li>
 *   <li>Safe {@code TicketType} chunkloading lifecycle (active while energized, released on disable, energy depletion, or break)</li>
 *   <li>Autonomous pad-to-pad orbital transfer, propulsive touchdown reconversion on destination pad, and {@link CargoUnloaderBlockEntity} extraction</li>
 *   <li>Safe fallback return to origin launchpad preserving 100% of rocket cargo when destination is occupied or destroyed</li>
 * </ul>
 */
public class LaunchControllerTestSuite implements GalacticraftGameTest {
    private static final String PLATFORM_ARENA = "galacticraft-test:platform_arena";

    private static ItemStack partStack(String modelId, RocketPartCategory fallback) {
        RocketPartSpec spec = RocketPartCatalog.getInstance().getPart(modelId);
        RocketPartConfig cfg = spec != null
                ? spec.toConfig(RocketLivery.WHITE)
                : RocketPartCatalog.getInstance().defaultConfigFor(fallback);
        return ModularRocketPartBlockItem.createConfiguredStack(cfg);
    }

    private static HangarTerminalBlockEntity createFormed3x3Terminal(GameTestHelper helper, BlockPos termRel) {
        helper.setBlock(termRel, GCBlocks.HANGAR_TERMINAL.defaultBlockState()
                .setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        HangarTerminalBlockEntity terminal = helper.getBlockEntity(termRel);
        helper.assertTrue(terminal != null, "Expected HangarTerminalBlockEntity at " + termRel);
        terminal.setPlatformType(PlatformType.VERTICAL);
        terminal.setPlatformSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(terminal.assemblePlatform(true), "Expected formed 3x3 platform at " + termRel);
        return terminal;
    }

    private static void assemble3x3CargoRocket(GameTestHelper helper, HangarTerminalBlockEntity terminal) {
        terminal.getRocketSlots().setItem(0, partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_fuel_rp1_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("cargo_bay_pressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(3, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected 3x3 cargo rocket to assemble");
    }

    private static int countItem(Container container, Item item) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static long countUnloaderItem(CargoUnloaderBlockEntity unloader, Item item) {
        long total = 0L;
        for (int i = CargoUnloaderBlockEntity.BUFFER_START; i < CargoUnloaderBlockEntity.BUFFER_START + CargoUnloaderBlockEntity.BUFFER_COUNT; i++) {
            var slot = unloader.itemStorage().slot(i);
            if (!slot.isEmpty() && slot.getResource() == item) {
                total += slot.getAmount();
            }
        }
        return total;
    }

    private static void clearTestFrequencies(GameTestHelper helper, int... frequencies) {
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(helper.getLevel().getServer());
        for (int freq : frequencies) {
            GlobalPos existing = data.resolve(freq);
            if (existing != null) {
                data.unregisterFrequencyIfMatches(freq, existing);
            }
        }
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 60)
    public void testFrequencyRegistrationCollisionAndCleanupOnBreak(GameTestHelper helper) {
        clearTestFrequencies(helper, 7101);
        BlockPos posARel = new BlockPos(4, 1, 13);
        BlockPos posBRel = new BlockPos(10, 1, 13);

        helper.setBlock(posARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        helper.setBlock(posBRel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());

        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(posARel);
        LaunchControllerBlockEntity ctrlB = helper.getBlockEntity(posBRel);
        helper.assertTrue(ctrlA != null && ctrlB != null, "Expected both LaunchControllerBlockEntities");

        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(helper.getLevel().getServer());
        GlobalPos globalA = GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(posARel));
        GlobalPos globalB = GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(posBRel));

        helper.assertTrue(ctrlA.setLocalFrequency(7101), "Expected controller A to claim frequency 7101");
        helper.assertTrue(!ctrlA.isFrequencyConflict(), "Expected no conflict on controller A");
        helper.assertTrue(globalA.equals(data.resolve(7101)), "Expected SavedData to map 7101 to controller A");

        // Collision on controller B must be rejected without stealing controller A's entry
        helper.assertTrue(!ctrlB.setLocalFrequency(7101), "Expected controller B to fail claiming duplicate frequency 7101");
        helper.assertTrue(ctrlB.isFrequencyConflict(), "Expected frequencyConflict flag on controller B");
        helper.assertTrue(globalA.equals(data.resolve(7101)), "Expected SavedData 7101 to remain owned by controller A");

        // Breaking controller A must immediately free frequency 7101
        helper.setBlock(posARel, Blocks.AIR.defaultBlockState());
        helper.assertTrue(data.resolve(7101) == null, "Expected frequency 7101 freed immediately when controller A broke");

        // Now controller B can claim 7101 cleanly
        helper.assertTrue(ctrlB.setLocalFrequency(7101), "Expected controller B to claim 7101 after controller A broke");
        helper.assertTrue(!ctrlB.isFrequencyConflict(), "Expected conflict cleared on controller B");
        helper.assertTrue(globalB.equals(data.resolve(7101)), "Expected SavedData to map 7101 to controller B");

        helper.setBlock(posBRel, Blocks.AIR.defaultBlockState());
        helper.assertTrue(data.resolve(7101) == null, "Expected frequency 7101 cleaned up when controller B broke");
        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 120)
    public void testAutoLaunchModesRocketFueledCargoFullAndRedstone(GameTestHelper helper) {
        clearTestFrequencies(helper, 7201, 7202);
        BlockPos termRel = new BlockPos(4, 1, 13);
        BlockPos ctrlRel = termRel.east();
        BlockPos destCtrlRel = new BlockPos(12, 1, 13);
        BlockPos redstoneRel = ctrlRel.south();

        HangarTerminalBlockEntity terminal = createFormed3x3Terminal(helper, termRel);
        assemble3x3CargoRocket(helper, terminal);

        helper.setBlock(ctrlRel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        helper.setBlock(destCtrlRel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrl = helper.getBlockEntity(ctrlRel);
        LaunchControllerBlockEntity destCtrl = helper.getBlockEntity(destCtrlRel);
        helper.assertTrue(ctrl != null && destCtrl != null, "Expected launch controllers");

        destCtrl.setLocalFrequency(7202);
        ctrl.setLocalFrequency(7201);
        ctrl.setDestinationFrequency(7202);
        ctrl.energyStorage().setEnergy(25_000L);
        ctrl.setAutoLaunchMode(AutoLaunchMode.ROCKET_IS_FUELED);
        ctrl.setAutoLaunchEnabled(true);

        // 1. ROCKET_IS_FUELED: unfueled rocket must NOT launch
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!terminal.isLaunchSequenceActive(), "Unfueled rocket must not launch under ROCKET_IS_FUELED");
            helper.assertTrue(terminal.creativeToggleFillRocket(), "Expected rocket fueled to 100%");
        });

        helper.runAfterDelay(12, () -> {
            helper.assertTrue(terminal.isLaunchSequenceActive() && terminal.isAutonomousLaunchPending(),
                    "Expected autonomous launch sequence to start once rocket is 100% fueled");
            terminal.abortLaunchSequence("test reset for CARGO_IS_FULL");

            // 2. CARGO_IS_FULL: empty cargo must NOT launch
            ctrl.setAutoLaunchMode(AutoLaunchMode.CARGO_IS_FULL);
        });

        helper.runAfterDelay(20, () -> {
            helper.assertTrue(!terminal.isLaunchSequenceActive(), "Empty cargo rocket must not launch under CARGO_IS_FULL");
            int cap = terminal.getRocketCargoSlotCapacity();
            helper.assertTrue(cap == 9, "Expected 9 active cargo slots on 3x3 cargo bay, got " + cap);
            for (int i = 0; i < cap; i++) {
                terminal.getRocketCargo().setItem(i, new ItemStack(Items.IRON_INGOT, 64));
            }
        });

        helper.runAfterDelay(28, () -> {
            helper.assertTrue(terminal.isLaunchSequenceActive() && terminal.isAutonomousLaunchPending(),
                    "Expected autonomous launch sequence to start once cargo bay is full");
            terminal.abortLaunchSequence("test reset for REDSTONE_SIGNAL");

            // 3. REDSTONE_SIGNAL: unpowered must NOT launch
            ctrl.setAutoLaunchMode(AutoLaunchMode.REDSTONE_SIGNAL);
        });

        helper.runAfterDelay(36, () -> {
            helper.assertTrue(!terminal.isLaunchSequenceActive(), "Rocket must not launch under REDSTONE_SIGNAL without signal");
            helper.setBlock(redstoneRel, Blocks.REDSTONE_BLOCK.defaultBlockState());
        });

        helper.runAfterDelay(44, () -> {
            helper.assertTrue(terminal.isLaunchSequenceActive() && terminal.isAutonomousLaunchPending(),
                    "Expected autonomous launch sequence to start once redstone signal is applied");
            terminal.abortLaunchSequence("test reset for CUSTOM_DELAY");
            helper.setBlock(redstoneRel, Blocks.AIR.defaultBlockState());

            // 4. Verify extended timed modes (1m, 5m) and CUSTOM_DELAY (2 seconds = 40 ticks)
            ctrl.setAutoLaunchMode(AutoLaunchMode.ONE_MINUTE_DELAY);
            helper.assertTrue(ctrl.getEffectiveDelayTicks() == 1200, "Expected 1m delay == 1200 ticks");
            ctrl.setAutoLaunchMode(AutoLaunchMode.FIVE_MINUTE_DELAY);
            helper.assertTrue(ctrl.getEffectiveDelayTicks() == 6000, "Expected 5m delay == 6000 ticks");
            ctrl.setCustomDelaySeconds(2);
            ctrl.setAutoLaunchMode(AutoLaunchMode.CUSTOM_DELAY);
            helper.assertTrue(ctrl.getEffectiveDelayTicks() == 40, "Expected 2s custom delay == 40 ticks");
        });

        helper.runAfterDelay(60, () -> {
            helper.assertTrue(!terminal.isLaunchSequenceActive(), "Expected CUSTOM_DELAY (2s) not yet elapsed at +16 ticks");
        });

        helper.runAfterDelay(92, () -> {
            helper.assertTrue(terminal.isLaunchSequenceActive() && terminal.isAutonomousLaunchPending(),
                    "Expected CUSTOM_DELAY (2s) to trigger autonomous launch after 40 docked ticks");
            terminal.abortLaunchSequence("test cleanup");
            helper.setBlock(ctrlRel, Blocks.AIR.defaultBlockState());
            helper.setBlock(destCtrlRel, Blocks.AIR.defaultBlockState());
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 80)
    public void testChunkLoadingTicketLifecycleAndEnergyGating(GameTestHelper helper) {
        BlockPos ctrlRel = new BlockPos(8, 1, 13);
        helper.setBlock(ctrlRel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrl = helper.getBlockEntity(ctrlRel);
        helper.assertTrue(ctrl != null, "Expected LaunchControllerBlockEntity");

        ctrl.energyStorage().setEnergy(20_000L);
        ctrl.setChunkLoadEnabled(true);

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(ctrl.isChunkTicketActive(), "Expected chunk ticket active while energized and enabled");
            ctrl.setChunkLoadEnabled(false);
            helper.assertTrue(!ctrl.isChunkTicketActive(), "Expected chunk ticket released immediately when disabled");

            // Re-enable and then drain energy to verify safe release on power loss
            ctrl.setChunkLoadEnabled(true);
        });

        helper.runAfterDelay(12, () -> {
            helper.assertTrue(ctrl.isChunkTicketActive(), "Expected chunk ticket re-acquired while energized");
            ctrl.energyStorage().setEnergy(0L);
        });

        helper.runAfterDelay(18, () -> {
            helper.assertTrue(!ctrl.isChunkTicketActive(), "Expected chunk ticket released when out of energy");
            helper.assertTrue(ctrl.getState().getStatus() == MachineStatuses.NOT_ENOUGH_ENERGY,
                    "Expected NOT_ENOUGH_ENERGY status when starved, got " + ctrl.getState().getStatus());
            helper.setBlock(ctrlRel, Blocks.AIR.defaultBlockState());
            helper.succeed();
        });
    }

    private static ServerLevel resolveRemoteDimension(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel moon = server.getLevel(GCDimensions.MOON);
        if (moon != null) {
            return moon;
        }
        ServerLevel end = server.getLevel(Level.END);
        helper.assertTrue(end != null, "Expected a secondary ServerLevel for interdimensional pad test");
        return end;
    }

    private static HangarTerminalBlockEntity createRemoteFormed3x3Terminal(GameTestHelper helper, ServerLevel remoteLevel, BlockPos termAbs) {
        remoteLevel.getChunk(termAbs.getX() >> 4, termAbs.getZ() >> 4);
        // Clean up any leftover entities or old assembled terminals from previous persisted GameTest runs
        if (remoteLevel.getBlockEntity(termAbs) instanceof HangarTerminalBlockEntity oldTerminal) {
            oldTerminal.tearDownAssembledRocket(remoteLevel, null, null, false);
        }
        var cleanupBox = new net.minecraft.world.phys.AABB(
                termAbs.getX() - 12.0, termAbs.getY() - 4.0, termAbs.getZ() - 16.0,
                termAbs.getX() + 12.0, termAbs.getY() + 900.0, termAbs.getZ() + 12.0
        );
        for (ModularRocketFlightEntity stale : remoteLevel.getEntitiesOfClass(ModularRocketFlightEntity.class, cleanupBox)) {
            stale.getCargoInventory().clearContent();
            stale.discard();
        }
        // Clear clean airspace and build a solid stone foundation around the remote 3x3 pad
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -10; dz <= 4; dz++) {
                remoteLevel.setBlockAndUpdate(termAbs.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 18; dy++) {
                    remoteLevel.setBlockAndUpdate(termAbs.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        remoteLevel.setBlockAndUpdate(termAbs, GCBlocks.HANGAR_TERMINAL.defaultBlockState()
                .setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        HangarTerminalBlockEntity terminal = (HangarTerminalBlockEntity) remoteLevel.getBlockEntity(termAbs);
        helper.assertTrue(terminal != null, "Expected remote HangarTerminalBlockEntity at " + termAbs);
        terminal.setPlatformType(PlatformType.VERTICAL);
        terminal.setPlatformSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(terminal.assemblePlatform(true), "Expected formed remote 3x3 platform at " + termAbs);
        return terminal;
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 260)
    public void testAutonomousPadToPadFlightTouchdownAndUnloading(GameTestHelper helper) {
        clearTestFrequencies(helper, 7401, 7402);
        BlockPos termARel = new BlockPos(8, 1, 13);
        BlockPos ctrlARel = termARel.east();

        ServerLevel remoteLevel = resolveRemoteDimension(helper);
        BlockPos originAbs = helper.absolutePos(termARel);
        BlockPos termBAbs = new BlockPos(originAbs.getX(), 120, originAbs.getZ());
        BlockPos ctrlBAbs = termBAbs.east();
        BlockPos unloaderBAbs = termBAbs.west();

        HangarTerminalBlockEntity termA = createFormed3x3Terminal(helper, termARel);
        HangarTerminalBlockEntity termB = createRemoteFormed3x3Terminal(helper, remoteLevel, termBAbs);
        assemble3x3CargoRocket(helper, termA);
        helper.assertTrue(termA.creativeToggleFillRocket(), "Expected rocket fueled on Pad A");
        termA.getRocketCargo().setItem(0, new ItemStack(Items.DIAMOND, 32));

        helper.setBlock(ctrlARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        remoteLevel.setBlockAndUpdate(ctrlBAbs, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        remoteLevel.setBlockAndUpdate(unloaderBAbs, GCBlocks.CARGO_UNLOADER.defaultBlockState());

        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(ctrlARel);
        LaunchControllerBlockEntity ctrlB = (LaunchControllerBlockEntity) remoteLevel.getBlockEntity(ctrlBAbs);
        CargoUnloaderBlockEntity unloaderB = (CargoUnloaderBlockEntity) remoteLevel.getBlockEntity(unloaderBAbs);
        helper.assertTrue(ctrlA != null && ctrlB != null && unloaderB != null, "Expected controllers and unloader");

        helper.assertTrue(ctrlA.setLocalFrequency(7401), "Expected Pad A frequency 7401");
        helper.assertTrue(ctrlB.setLocalFrequency(7402), "Expected Pad B frequency 7402");
        ctrlA.setDestinationFrequency(7402);
        ctrlB.energyStorage().setEnergy(25_000L);
        ctrlB.setChunkLoadEnabled(true);
        unloaderB.energyStorage().setEnergy(20_000L);

        // Convert Pad A rocket to live autonomous flight entity and clear Pad A references
        List<BlockPos> partSnapshot = new ArrayList<>(termA.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = termA.getAssemblyGraph();
        ModularRocketFlightEntity departing = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                termA.getPadCenterPos(),
                termA.getFacing(),
                termA.getBlockPos(),
                graph,
                termA.getRocketEnergy(),
                termA.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                termA.copyRocketCargoStacks()
        );
        helper.assertTrue(departing != null && departing.isAlive(), "Expected departing ModularRocketFlightEntity");
        termA.tearDownAssembledRocket(helper.getLevel(), null, null, false);
        departing.configureAutonomousRoute(
                7401,
                7402,
                helper.getLevel().dimension(),
                termA.getBlockPos(),
                termA.getPadCenterPos(),
                ctrlA.getBlockPos()
        );

        // Simulate orbital escape (Y >= 1200) -> interdimensional transfer to Pad B at (destX, destY + 800, destZ)
        ModularRocketFlightEntity arriving = departing.handleAutonomousOrbitalTransfer(helper.getLevel());
        helper.assertTrue(!departing.isAlive(), "Expected departing rocket entity discarded after transfer");
        helper.assertTrue(arriving != null && arriving.isAlive(), "Expected arriving rocket spawned above remote Pad B");
        helper.assertTrue(arriving.level() == remoteLevel, "Expected arriving rocket transferred into remote dimension");
        helper.assertTrue(!arriving.isAutonomousReturningToOrigin(), "Expected forward delivery to Pad B, not fallback");
        helper.assertTrue(arriving.getFlightPhase() == ModularRocketFlightEntity.FlightPhase.RETRO_DESCENT,
                "Expected RETRO_DESCENT phase on arrival");
        BlockPos padBCenter = termB.getPadCenterPos();
        helper.assertTrue(Math.abs(arriving.getX() - (padBCenter.getX() + 0.5)) < 0.1
                        && Math.abs(arriving.getZ() - (padBCenter.getZ() + 0.5)) < 0.1
                        && Math.abs(arriving.getY() - (padBCenter.getY() + ModularRocketFlightEntity.AUTONOMOUS_DESCENT_SPAWN_OFFSET_Y)) < 1.0,
                "Expected arrival spawn at (destX, destY + 800, destZ), got " + arriving.position());
        helper.assertTrue(countItem(arriving.getCargoInventory(), Items.DIAMOND) == 32,
                "Expected all 32 diamonds preserved in transit");

        // Position arriving rocket just above remote Pad B deck to verify real propulsive touchdown & static reconversion
        arriving.setPos(padBCenter.getX() + 0.5, padBCenter.getY() + 2.5, padBCenter.getZ() + 0.5);

        helper.succeedWhen(() -> {
            helper.assertTrue(!arriving.isAlive(),
                    "Expected arriving rocket entity reconverted & discarded on touchdown (flightTicks=" + arriving.getFlightTicks()
                            + ", y=" + arriving.getY()
                            + ", padY=" + padBCenter.getY()
                            + ", phase=" + arriving.getFlightPhase()
                            + ", onGround=" + arriving.onGround()
                            + ", termBAssembled=" + termB.isRocketAssembled()
                            + ")");
            helper.assertTrue(termB.isRocketAssembled(), "Expected destination Pad B to adopt landed modular rocket");
            long unloaded = countUnloaderItem(unloaderB, Items.DIAMOND);
            helper.assertTrue(unloaded == 32L, "Expected CargoUnloader on Pad B to extract all 32 diamonds, got " + unloaded);
            helper.assertTrue(termB.isRocketCargoEmpty(), "Expected Pad B rocket cargo empty after unloading");
            helper.setBlock(ctrlARel, Blocks.AIR.defaultBlockState());
            remoteLevel.setBlockAndUpdate(ctrlBAbs, Blocks.AIR.defaultBlockState());
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 120)
    public void testAutonomousSafeFallbackReturnsToOriginWhenDestinationOccupied(GameTestHelper helper) {
        clearTestFrequencies(helper, 7501, 7502);
        BlockPos termARel = new BlockPos(8, 1, 13);
        BlockPos ctrlARel = termARel.east();

        ServerLevel remoteLevel = resolveRemoteDimension(helper);
        BlockPos originAbs = helper.absolutePos(termARel);
        BlockPos termBAbs = new BlockPos(originAbs.getX(), 120, originAbs.getZ());
        BlockPos ctrlBAbs = termBAbs.east();

        HangarTerminalBlockEntity termA = createFormed3x3Terminal(helper, termARel);
        HangarTerminalBlockEntity termB = createRemoteFormed3x3Terminal(helper, remoteLevel, termBAbs);
        assemble3x3CargoRocket(helper, termA);
        // Occupy remote Pad B with another rocket so Pad B cannot accept inbound delivery
        assemble3x3CargoRocket(helper, termB);
        helper.assertTrue(termA.creativeToggleFillRocket(), "Expected Pad A rocket fueled");
        termA.getRocketCargo().setItem(0, new ItemStack(Items.EMERALD, 40));

        helper.setBlock(ctrlARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        remoteLevel.setBlockAndUpdate(ctrlBAbs, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(ctrlARel);
        LaunchControllerBlockEntity ctrlB = (LaunchControllerBlockEntity) remoteLevel.getBlockEntity(ctrlBAbs);
        helper.assertTrue(ctrlA != null && ctrlB != null, "Expected both controllers");
        helper.assertTrue(ctrlA.setLocalFrequency(7501), "Expected Pad A freq 7501");
        helper.assertTrue(ctrlB.setLocalFrequency(7502), "Expected Pad B freq 7502");

        // Launch rocket A autonomously towards occupied remote Pad B
        List<BlockPos> partSnapshot = new ArrayList<>(termA.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = termA.getAssemblyGraph();
        ModularRocketFlightEntity departing = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                termA.getPadCenterPos(),
                termA.getFacing(),
                termA.getBlockPos(),
                graph,
                termA.getRocketEnergy(),
                termA.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                termA.copyRocketCargoStacks()
        );
        helper.assertTrue(departing != null && departing.isAlive(), "Expected departing rocket");
        // Mark Pad A unoccupied just like executeAtomicLiftoff does
        termA.tearDownAssembledRocket(helper.getLevel(), null, null, false);
        departing.configureAutonomousRoute(
                7501,
                7502,
                helper.getLevel().dimension(),
                termA.getBlockPos(),
                termA.getPadCenterPos(),
                ctrlA.getBlockPos()
        );

        // Orbital transfer sees Pad B occupied -> must return safely to Pad A preserving all 40 emeralds!
        ModularRocketFlightEntity returning = departing.handleAutonomousOrbitalTransfer(helper.getLevel());
        helper.assertTrue(!departing.isAlive(), "Expected departing rocket discarded");
        helper.assertTrue(returning != null && returning.isAlive(), "Expected fallback rocket spawned above origin Pad A");
        helper.assertTrue(returning.isAutonomousReturningToOrigin(), "Expected returningToOrigin == true on fallback");
        BlockPos padACenter = termA.getPadCenterPos();
        helper.assertTrue(padACenter.equals(returning.getAutonomousTargetPadCenter()),
                "Expected fallback rocket targeting origin Pad A center");
        helper.assertTrue(countItem(returning.getCargoInventory(), Items.EMERALD) == 40,
                "Expected all 40 emeralds preserved during fallback return");

        // Complete touchdown onto origin Pad A
        returning.setPos(padACenter.getX() + 0.5, padACenter.getY() + 2.5, padACenter.getZ() + 0.5);

        helper.runAfterDelay(35, () -> {
            helper.assertTrue(!returning.isAlive(), "Expected returning rocket reconverted back onto origin Pad A");
            helper.assertTrue(termA.isRocketAssembled(), "Expected origin Pad A to re-adopt returned rocket");
            helper.assertTrue(countItem(termA.getRocketCargo(), Items.EMERALD) == 40,
                    "Expected all 40 emeralds intact on origin Pad A with zero cargo loss");
            helper.setBlock(ctrlARel, Blocks.AIR.defaultBlockState());
            remoteLevel.setBlockAndUpdate(ctrlBAbs, Blocks.AIR.defaultBlockState());
            helper.succeed();
        });
    }
}
