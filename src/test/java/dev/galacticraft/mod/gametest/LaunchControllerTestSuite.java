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
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.ModularRocketPartBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.AutoLaunchMode;
import dev.galacticraft.mod.content.block.entity.machine.CargoUnloaderBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.FuelLoaderBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import dev.galacticraft.mod.content.block.rocket.ModularRocketPartBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartSpec;
import dev.galacticraft.mod.content.vehicle.VehicleFabricatorRecipes;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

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

    private static LandingPadTerminalBlockEntity createRemoteFormed3x3LandingPad(GameTestHelper helper, ServerLevel remoteLevel, BlockPos padAbs, String name) {
        remoteLevel.getChunk(padAbs.getX() >> 4, padAbs.getZ() >> 4);
        if (remoteLevel.getBlockEntity(padAbs) instanceof LandingPadTerminalBlockEntity oldPad) {
            oldPad.tearDownDockedRocket(remoteLevel, null, null, false);
        }
        var cleanupBox = new AABB(
                padAbs.getX() - 12.0, padAbs.getY() - 4.0, padAbs.getZ() - 16.0,
                padAbs.getX() + 12.0, padAbs.getY() + 900.0, padAbs.getZ() + 12.0
        );
        for (ModularRocketFlightEntity stale : remoteLevel.getEntitiesOfClass(ModularRocketFlightEntity.class, cleanupBox)) {
            stale.getCargoInventory().clearContent();
            stale.discard();
        }
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -10; dz <= 4; dz++) {
                remoteLevel.setBlockAndUpdate(padAbs.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 18; dy++) {
                    remoteLevel.setBlockAndUpdate(padAbs.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        remoteLevel.setBlockAndUpdate(padAbs, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity pad = (LandingPadTerminalBlockEntity) remoteLevel.getBlockEntity(padAbs);
        helper.assertTrue(pad != null, "Expected remote LandingPadTerminalBlockEntity at " + padAbs);
        pad.setPadSize(PlatformSize.SIZE_3X3);
        pad.setPadName(name);
        helper.assertTrue(pad.formLandingPad(null, true), "Expected formed remote 3x3 landing pad at " + padAbs);
        return pad;
    }

    private static LandingPadTerminalBlockEntity createFormed3x3LandingPadWithRocket(
            GameTestHelper helper,
            BlockPos padRel,
            BlockPos tempHangarRel,
            ItemStack cargo
    ) {
        HangarTerminalBlockEntity builderHangar = createFormed3x3Terminal(helper, tempHangarRel);
        assemble3x3CargoRocket(helper, builderHangar);
        helper.assertTrue(builderHangar.creativeToggleFillRocket(), "Expected rocket fueled at builder hangar");
        if (!cargo.isEmpty()) {
            builderHangar.getRocketCargo().setItem(0, cargo);
        }
        List<BlockPos> partSnapshot = new ArrayList<>(builderHangar.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = builderHangar.getAssemblyGraph();
        ModularRocketFlightEntity flying = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                builderHangar.getPadCenterPos(),
                builderHangar.getFacing(),
                builderHangar.getBlockPos(),
                graph,
                builderHangar.getRocketEnergy(),
                builderHangar.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                builderHangar.copyRocketCargoStacks()
        );
        helper.assertTrue(flying != null && flying.isAlive(), "Expected converted rocket for landing pad dock");
        builderHangar.tearDownAssembledRocket(helper.getLevel(), null, null, false);

        helper.setBlock(padRel, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity pad = helper.getBlockEntity(padRel);
        helper.assertTrue(pad != null, "Expected LandingPadTerminalBlockEntity at " + padRel);
        pad.setPadSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(pad.formLandingPad(null, true), "Expected formed 3x3 landing pad at " + padRel);
        helper.assertTrue(RocketStateConverter.convertToStaticBlocks(helper.getLevel(), pad.getPadCenterPos().above(), flying),
                "Expected rocket docked onto origin 3x3 landing pad");
        return pad;
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 360)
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
        LandingPadTerminalBlockEntity termB = createRemoteFormed3x3LandingPad(helper, remoteLevel, termBAbs, "Pouso Remoto B");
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
                            + ", termBDocked=" + termB.isRocketDocked()
                            + ")");
            helper.assertTrue(termB.isRocketDocked(), "Expected destination Landing Pad B to adopt landed modular rocket");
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
        BlockPos hangarRel = new BlockPos(4, 1, 13);
        BlockPos padARel = new BlockPos(12, 1, 13);
        BlockPos ctrlARel = padARel.east();

        ServerLevel remoteLevel = resolveRemoteDimension(helper);
        BlockPos originAbs = helper.absolutePos(padARel);
        BlockPos termBAbs = new BlockPos(originAbs.getX(), 120, originAbs.getZ());
        BlockPos ctrlBAbs = termBAbs.east();

        LandingPadTerminalBlockEntity padA = createFormed3x3LandingPadWithRocket(
                helper, padARel, hangarRel, new ItemStack(Items.EMERALD, 40));
        LandingPadTerminalBlockEntity padB = createRemoteFormed3x3LandingPad(helper, remoteLevel, termBAbs, "Pouso Ocupado B");

        // Occupy remote Landing Pad B with another rocket so Pad B cannot accept inbound delivery
        HangarTerminalBlockEntity tempOrigin = helper.getBlockEntity(hangarRel);
        helper.assertTrue(tempOrigin != null, "Expected builder hangar");
        assemble3x3CargoRocket(helper, tempOrigin);
        ModularRocketFlightEntity blocker = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                tempOrigin.getPadCenterPos(),
                tempOrigin.getFacing(),
                tempOrigin.getBlockPos(),
                tempOrigin.getAssemblyGraph(),
                tempOrigin.getRocketEnergy(),
                tempOrigin.getRocketOxygenDroplets(),
                new ArrayList<>(tempOrigin.getAssembledRocketPartPositions()),
                List.of(),
                tempOrigin.copyRocketCargoStacks()
        );
        helper.assertTrue(blocker != null, "Expected blocker rocket");
        tempOrigin.tearDownAssembledRocket(helper.getLevel(), null, null, false);
        helper.assertTrue(RocketStateConverter.convertToStaticBlocks(remoteLevel, padB.getPadCenterPos().above(), blocker),
                "Expected remote Landing Pad B occupied by blocker rocket");

        helper.setBlock(ctrlARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        remoteLevel.setBlockAndUpdate(ctrlBAbs, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(ctrlARel);
        LaunchControllerBlockEntity ctrlB = (LaunchControllerBlockEntity) remoteLevel.getBlockEntity(ctrlBAbs);
        helper.assertTrue(ctrlA != null && ctrlB != null, "Expected both controllers");
        helper.assertTrue(ctrlA.setLocalFrequency(7501), "Expected Pad A freq 7501");
        helper.assertTrue(ctrlB.setLocalFrequency(7502), "Expected Pad B freq 7502");

        // Launch rocket A autonomously from origin Landing Pad A towards occupied remote Landing Pad B
        List<BlockPos> partSnapshot = new ArrayList<>(padA.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = padA.getAssemblyGraph();
        ModularRocketFlightEntity departing = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                padA.getPadCenterPos(),
                padA.getPadFacing(),
                padA.getBlockPos(),
                graph,
                padA.getRocketEnergy(),
                padA.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                padA.copyRocketCargoStacks()
        );
        helper.assertTrue(departing != null && departing.isAlive(), "Expected departing rocket");
        padA.tearDownDockedRocket(helper.getLevel(), null, null, false);
        departing.configureAutonomousRoute(
                7501,
                7502,
                helper.getLevel().dimension(),
                padA.getBlockPos(),
                padA.getPadCenterPos(),
                ctrlA.getBlockPos()
        );

        // Orbital transfer sees Pad B occupied -> must return safely to origin Landing Pad A preserving all 40 emeralds!
        ModularRocketFlightEntity returning = departing.handleAutonomousOrbitalTransfer(helper.getLevel());
        helper.assertTrue(!departing.isAlive(), "Expected departing rocket discarded");
        helper.assertTrue(returning != null && returning.isAlive(), "Expected fallback rocket spawned above origin Landing Pad A");
        helper.assertTrue(returning.isAutonomousReturningToOrigin(), "Expected returningToOrigin == true on fallback");
        BlockPos padACenter = padA.getPadCenterPos();
        helper.assertTrue(padACenter.equals(returning.getAutonomousTargetPadCenter()),
                "Expected fallback rocket targeting origin Landing Pad A center");
        helper.assertTrue(countItem(returning.getCargoInventory(), Items.EMERALD) == 40,
                "Expected all 40 emeralds preserved during fallback return");

        // Complete touchdown onto origin Landing Pad A
        returning.setPos(padACenter.getX() + 0.5, padACenter.getY() + 2.5, padACenter.getZ() + 0.5);

        helper.runAfterDelay(35, () -> {
            helper.assertTrue(!returning.isAlive(), "Expected returning rocket reconverted back onto origin Landing Pad A");
            helper.assertTrue(padA.isRocketDocked(), "Expected origin Landing Pad A to re-adopt returned rocket");
            helper.assertTrue(countItem(padA.getRocketCargo(), Items.EMERALD) == 40,
                    "Expected all 40 emeralds intact on origin Landing Pad A with zero cargo loss");
            helper.setBlock(ctrlARel, Blocks.AIR.defaultBlockState());
            remoteLevel.setBlockAndUpdate(ctrlBAbs, Blocks.AIR.defaultBlockState());
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 360)
    public void testStandaloneNamedLandingPadReceivesAutonomousRocketAndUnloads(GameTestHelper helper) {
        clearTestFrequencies(helper, 7601, 7602);
        BlockPos termARel = new BlockPos(8, 1, 13);
        BlockPos ctrlARel = termARel.east();

        ServerLevel remoteLevel = resolveRemoteDimension(helper);
        BlockPos originAbs = helper.absolutePos(termARel);
        BlockPos landPadAbs = new BlockPos(originAbs.getX() + 32, 120, originAbs.getZ() + 32);
        BlockPos ctrlBAbs = landPadAbs.east();
        BlockPos unloaderBAbs = landPadAbs.west();

        // Build full VAB Hangar on Origin (Earth) and a dedicated flat Landing Pad (NO VAB gantry!) on Destination
        HangarTerminalBlockEntity hangarA = createFormed3x3Terminal(helper, termARel);
        assemble3x3CargoRocket(helper, hangarA);
        helper.assertTrue(hangarA.creativeToggleFillRocket(), "Expected rocket fueled at VAB Hangar A");
        hangarA.getRocketCargo().setItem(0, new ItemStack(Items.NETHERITE_INGOT, 16));

        remoteLevel.getChunk(landPadAbs.getX() >> 4, landPadAbs.getZ() >> 4);
        var cleanupBox = new AABB(
                landPadAbs.getX() - 12.0, landPadAbs.getY() - 4.0, landPadAbs.getZ() - 16.0,
                landPadAbs.getX() + 12.0, landPadAbs.getY() + 900.0, landPadAbs.getZ() + 12.0
        );
        for (ModularRocketFlightEntity stale : remoteLevel.getEntitiesOfClass(ModularRocketFlightEntity.class, cleanupBox)) {
            stale.getCargoInventory().clearContent();
            stale.discard();
        }
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -10; dz <= 4; dz++) {
                remoteLevel.setBlockAndUpdate(landPadAbs.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 16; dy++) {
                    remoteLevel.setBlockAndUpdate(landPadAbs.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        remoteLevel.setBlockAndUpdate(landPadAbs, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity landingPadB = (LandingPadTerminalBlockEntity) remoteLevel.getBlockEntity(landPadAbs);
        helper.assertTrue(landingPadB != null, "Expected LandingPadTerminalBlockEntity");
        landingPadB.setPadSize(PlatformSize.SIZE_3X3);
        landingPadB.setPadName("Pouso Lua Sul");
        helper.assertTrue(landingPadB.formLandingPad(null, true), "Expected standalone flat landing pad to form");
        helper.assertTrue(landingPadB.isLandingPadOnly(), "Expected isLandingPadOnly == true");

        helper.setBlock(ctrlARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        remoteLevel.setBlockAndUpdate(ctrlBAbs, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        remoteLevel.setBlockAndUpdate(unloaderBAbs, GCBlocks.CARGO_UNLOADER.defaultBlockState());

        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(ctrlARel);
        LaunchControllerBlockEntity ctrlB = (LaunchControllerBlockEntity) remoteLevel.getBlockEntity(ctrlBAbs);
        CargoUnloaderBlockEntity unloaderB = (CargoUnloaderBlockEntity) remoteLevel.getBlockEntity(unloaderBAbs);
        helper.assertTrue(ctrlA != null && ctrlB != null && unloaderB != null, "Expected controllers and unloader");

        ctrlA.setPadName("VAB Terra");
        helper.assertTrue(ctrlA.setLocalFrequency(7601), "Expected VAB Terra freq 7601");
        ctrlB.setPadName("Pouso Lua Sul");
        helper.assertTrue(ctrlB.setLocalFrequency(7602), "Expected Pouso Lua Sul freq 7602");

        // Verify named registration persisted in global LaunchFrequencySavedData
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(helper.getLevel().getServer());
        LaunchFrequencySavedData.PadRegistration regB = data.resolveRegistration(7602);
        helper.assertTrue(regB != null && "Pouso Lua Sul".equals(regB.name()) && regB.landingPadOnly(),
                "Expected named landing-pad-only registration in SavedData, got " + regB);

        ctrlB.energyStorage().setEnergy(25_000L);
        ctrlB.setChunkLoadEnabled(true);
        unloaderB.energyStorage().setEnergy(20_000L);

        // Launch rocket from VAB Hangar A to dedicated Landing Pad B
        List<BlockPos> partSnapshot = new ArrayList<>(hangarA.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = hangarA.getAssemblyGraph();
        ModularRocketFlightEntity departing = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                hangarA.getPadCenterPos(),
                hangarA.getFacing(),
                hangarA.getBlockPos(),
                graph,
                hangarA.getRocketEnergy(),
                hangarA.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                hangarA.copyRocketCargoStacks()
        );
        helper.assertTrue(departing != null && departing.isAlive(), "Expected departing rocket");
        hangarA.tearDownAssembledRocket(helper.getLevel(), null, null, false);
        departing.configureAutonomousRoute(
                7601,
                7602,
                helper.getLevel().dimension(),
                hangarA.getBlockPos(),
                hangarA.getPadCenterPos(),
                ctrlA.getBlockPos()
        );

        ModularRocketFlightEntity arriving = departing.handleAutonomousOrbitalTransfer(helper.getLevel());
        helper.assertTrue(arriving != null && arriving.isAlive() && !arriving.isAutonomousReturningToOrigin(),
                "Expected autonomous transfer to standalone Landing Pad B");
        BlockPos padBCenter = landingPadB.getPadCenterPos();
        arriving.setPos(padBCenter.getX() + 0.5, padBCenter.getY() + 2.5, padBCenter.getZ() + 0.5);

        helper.succeedWhen(() -> {
            helper.assertTrue(!arriving.isAlive(), "Expected arriving rocket adopted onto standalone Landing Pad B");
            helper.assertTrue(landingPadB.isRocketDocked(), "Expected standalone Landing Pad B to dock landed rocket");
            long unloaded = countUnloaderItem(unloaderB, Items.NETHERITE_INGOT);
            helper.assertTrue(unloaded == 16L, "Expected CargoUnloader at Landing Pad B to extract 16 netherite ingots, got " + unloaded);
            helper.setBlock(ctrlARel, Blocks.AIR.defaultBlockState());
            remoteLevel.setBlockAndUpdate(ctrlBAbs, Blocks.AIR.defaultBlockState());
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 240)
    public void testFuelLoaderRefuelsModularRocketOnStandaloneLandingPad(GameTestHelper helper) {
        BlockPos hangarRel = new BlockPos(4, 1, 13);
        BlockPos padRel = new BlockPos(12, 1, 13);
        BlockPos fuelLoaderRel = padRel.east();

        // Build an unfueled 3x3 rocket at VAB Hangar, convert to flight entity, and land it onto a standalone LandingPadTerminal
        HangarTerminalBlockEntity hangar = createFormed3x3Terminal(helper, hangarRel);
        assemble3x3CargoRocket(helper, hangar);
        List<BlockPos> partSnapshot = new ArrayList<>(hangar.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = hangar.getAssemblyGraph();
        ModularRocketFlightEntity flying = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                hangar.getPadCenterPos(),
                hangar.getFacing(),
                hangar.getBlockPos(),
                graph,
                hangar.getRocketEnergy(),
                hangar.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                hangar.copyRocketCargoStacks()
        );
        helper.assertTrue(flying != null && flying.isAlive(), "Expected converted rocket entity");
        hangar.tearDownAssembledRocket(helper.getLevel(), null, null, false);

        helper.setBlock(padRel, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity landingPad = helper.getBlockEntity(padRel);
        helper.assertTrue(landingPad != null, "Expected LandingPadTerminalBlockEntity");
        landingPad.setPadSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(landingPad.formLandingPad(null, true), "Expected standalone 3x3 landing pad formed");

        boolean landed = RocketStateConverter.convertToStaticBlocks(helper.getLevel(), landingPad.getPadCenterPos().above(), flying);
        helper.assertTrue(landed && landingPad.isRocketDocked(), "Expected rocket reconverted & docked on standalone landing pad");
        helper.assertTrue(landingPad.getRocketFuelPercent() == 0.0F, "Expected docked rocket initially empty of fuel");

        // Place classic FuelLoader adjacent to LandingPadTerminal and supply energy + fuel
        helper.setBlock(fuelLoaderRel, GCBlocks.FUEL_LOADER.defaultBlockState());
        FuelLoaderBlockEntity fuelLoader = helper.getBlockEntity(fuelLoaderRel);
        helper.assertTrue(fuelLoader != null, "Expected FuelLoaderBlockEntity");
        fuelLoader.energyStorage().setEnergy(50_000L);
        long initialTankDroplets = FluidConstants.BUCKET * 10L;
        fuelLoader.fluidStorage().slot(FuelLoaderBlockEntity.FUEL_TANK).set(GCFluids.FUEL, initialTankDroplets);

        helper.succeedWhen(() -> {
            long remaining = fuelLoader.fluidStorage().slot(FuelLoaderBlockEntity.FUEL_TANK).getAmount();
            float rocketPct = landingPad.getRocketFuelPercent();
            helper.assertTrue(rocketPct > 0.0F, "Expected FuelLoader to pump fuel into docked modular rocket (pct=" + rocketPct
                    + ", progress=" + fuelLoader.getProgress() + ", status=" + fuelLoader.getState().getStatus() + ")");
            helper.assertTrue(remaining < initialTankDroplets, "Expected FuelLoader tank to drain proportionally");
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 80)
    public void testBreakingDockedRocketPartAndPadTileOnLandingPadCleanlyResetsState(GameTestHelper helper) {
        BlockPos hangarRel = new BlockPos(4, 1, 13);
        BlockPos padRel = new BlockPos(12, 1, 13);

        HangarTerminalBlockEntity hangar = createFormed3x3Terminal(helper, hangarRel);
        assemble3x3CargoRocket(helper, hangar);
        hangar.getRocketCargo().setItem(0, new ItemStack(Items.GOLD_INGOT, 24));

        List<BlockPos> partSnapshot = new ArrayList<>(hangar.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = hangar.getAssemblyGraph();
        ModularRocketFlightEntity flying = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                hangar.getPadCenterPos(),
                hangar.getFacing(),
                hangar.getBlockPos(),
                graph,
                hangar.getRocketEnergy(),
                hangar.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                hangar.copyRocketCargoStacks()
        );
        helper.assertTrue(flying != null, "Expected flight entity");
        hangar.tearDownAssembledRocket(helper.getLevel(), null, null, false);

        helper.setBlock(padRel, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity landingPad = helper.getBlockEntity(padRel);
        helper.assertTrue(landingPad != null && landingPad.formLandingPad(null, true), "Expected formed standalone landing pad");

        BlockPos enginePos = landingPad.getPadCenterPos().above();
        helper.assertTrue(RocketStateConverter.convertToStaticBlocks(helper.getLevel(), enginePos, flying),
                "Expected rocket reconverted onto landing pad");
        helper.assertTrue(landingPad.isRocketDocked(), "Expected landing pad rocketDocked == true");

        // Verify reconstructed part is linked back to LandingPadTerminalBlockEntity
        ModularRocketPartBlockEntity partBe = (ModularRocketPartBlockEntity) helper.getLevel().getBlockEntity(enginePos);
        helper.assertTrue(partBe != null && landingPad.getBlockPos().equals(partBe.getAssembledTerminalPos()),
                "Expected reconstructed rocket part linked to LandingPadTerminalBlockEntity");

        // Breaking a single docked part must tear down the whole rocket, drop all 24 gold ingots, and clear rocketDocked
        partBe.tearDown(helper.getLevel(), enginePos, null, true);
        helper.assertTrue(!landingPad.isRocketDocked(), "Expected rocketDocked == false after breaking a docked rocket part");
        helper.assertTrue(landingPad.isRocketCargoEmpty(), "Expected landingPad cargo cleared after teardown");
        helper.assertTrue(helper.getLevel().getBlockState(enginePos).isAir(), "Expected broken rocket master cleared to air");

        AABB dropBox = new AABB(enginePos).inflate(4.0);
        int droppedGold = 0;
        for (ItemEntity itemEntity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, dropBox)) {
            if (itemEntity.getItem().is(Items.GOLD_INGOT)) {
                droppedGold += itemEntity.getItem().getCount();
            }
        }
        helper.assertTrue(droppedGold == 24, "Expected all 24 gold ingots dropped on rocket teardown, got " + droppedGold);

        // Verify multiblock transformation: deck slabs switch to LANDING_PAD = true with proper CORNER/SIDE/CENTER parts
        BlockPos centerTile = landingPad.getPadCenterPos();
        BlockPos cornerTile = centerTile.offset(-2, 0, -2);
        var centerState = helper.getLevel().getBlockState(centerTile);
        var cornerState = helper.getLevel().getBlockState(cornerTile);
        helper.assertTrue(centerState.getValue(ReinforcedLaunchPadBlock.LANDING_PAD)
                        && centerState.getValue(ReinforcedLaunchPadBlock.PART) == ReinforcedLaunchPadBlock.PadPart.CENTER,
                "Expected center tile transformed to LANDING_PAD=true CENTER on formation, got " + centerState);
        helper.assertTrue(cornerState.getValue(ReinforcedLaunchPadBlock.LANDING_PAD)
                        && cornerState.getValue(ReinforcedLaunchPadBlock.PART) == ReinforcedLaunchPadBlock.PadPart.CORNER,
                "Expected corner tile transformed to LANDING_PAD=true CORNER on formation, got " + cornerState);

        // Breaking one ReinforcedLaunchPadBlock tile of the formed deck must cleanly unform the LandingPadTerminal
        // and revert remaining deck tiles back to LANDING_PAD = false
        helper.getLevel().setBlockAndUpdate(centerTile, Blocks.AIR.defaultBlockState());
        helper.assertTrue(!landingPad.isPadFormed(), "Expected LandingPadTerminal unformed when a linked deck tile breaks");
        var revertedCorner = helper.getLevel().getBlockState(cornerTile);
        helper.assertTrue(!revertedCorner.getValue(ReinforcedLaunchPadBlock.LANDING_PAD),
                "Expected remaining deck tiles reverted to LANDING_PAD=false when pad unforms, got " + revertedCorner);
        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 160)
    public void testOversizedRocketRejectedBySmallLandingPadAndFallsBackSafely(GameTestHelper helper) {
        clearTestFrequencies(helper, 7701, 7702);
        BlockPos hangarRel = new BlockPos(4, 1, 13);
        BlockPos padARel = new BlockPos(12, 1, 13);
        BlockPos ctrlARel = padARel.east();

        ServerLevel remoteLevel = resolveRemoteDimension(helper);
        BlockPos originAbs = helper.absolutePos(padARel);
        BlockPos smallPadAbs = new BlockPos(originAbs.getX() + 64, 120, originAbs.getZ() + 64);
        BlockPos ctrlBAbs = smallPadAbs.east();

        LandingPadTerminalBlockEntity padA = createFormed3x3LandingPadWithRocket(
                helper, padARel, hangarRel, new ItemStack(Items.NETHER_STAR, 12));

        // Prepare a SIZE_1X1 landing pad on destination (too small for a 3x3 rocket!)
        remoteLevel.getChunk(smallPadAbs.getX() >> 4, smallPadAbs.getZ() >> 4);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -6; dz <= 4; dz++) {
                remoteLevel.setBlockAndUpdate(smallPadAbs.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 10; dy++) {
                    remoteLevel.setBlockAndUpdate(smallPadAbs.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        remoteLevel.setBlockAndUpdate(smallPadAbs, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity smallPad = (LandingPadTerminalBlockEntity) remoteLevel.getBlockEntity(smallPadAbs);
        helper.assertTrue(smallPad != null, "Expected small LandingPadTerminalBlockEntity");
        smallPad.setPadSize(PlatformSize.SIZE_1X1);
        helper.assertTrue(smallPad.formLandingPad(null, true), "Expected 1x1 landing pad formed");

        helper.setBlock(ctrlARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        remoteLevel.setBlockAndUpdate(ctrlBAbs, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(ctrlARel);
        LaunchControllerBlockEntity ctrlB = (LaunchControllerBlockEntity) remoteLevel.getBlockEntity(ctrlBAbs);
        helper.assertTrue(ctrlA != null && ctrlB != null, "Expected controllers");
        helper.assertTrue(ctrlA.setLocalFrequency(7701), "Expected freq 7701");
        helper.assertTrue(ctrlB.setLocalFrequency(7702), "Expected freq 7702");

        List<BlockPos> partSnapshot = new ArrayList<>(padA.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = padA.getAssemblyGraph();
        ModularRocketFlightEntity departing = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                padA.getPadCenterPos(),
                padA.getPadFacing(),
                padA.getBlockPos(),
                graph,
                padA.getRocketEnergy(),
                padA.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                padA.copyRocketCargoStacks()
        );
        helper.assertTrue(departing != null && departing.isAlive(), "Expected departing 3x3 rocket");
        padA.tearDownDockedRocket(helper.getLevel(), null, null, false);
        departing.configureAutonomousRoute(
                7701,
                7702,
                helper.getLevel().dimension(),
                padA.getBlockPos(),
                padA.getPadCenterPos(),
                ctrlA.getBlockPos()
        );

        // Orbital transfer must reject SIZE_1X1 destination pad and safely return to SIZE_3X3 origin Landing Pad A
        ModularRocketFlightEntity returning = departing.handleAutonomousOrbitalTransfer(helper.getLevel());
        helper.assertTrue(returning != null && returning.isAlive(), "Expected fallback rocket spawned over origin");
        helper.assertTrue(returning.isAutonomousReturningToOrigin(),
                "Expected 3x3 rocket to reject 1x1 destination pad and fall back to origin");
        helper.assertTrue(countItem(returning.getCargoInventory(), Items.NETHER_STAR) == 12,
                "Expected all 12 nether stars preserved during size-mismatch fallback");

        BlockPos padACenter = padA.getPadCenterPos();
        returning.setPos(padACenter.getX() + 0.5, padACenter.getY() + 2.5, padACenter.getZ() + 0.5);

        helper.succeedWhen(() -> {
            helper.assertTrue(!returning.isAlive(), "Expected fallback rocket landed back on origin Landing Pad A");
            helper.assertTrue(padA.isRocketDocked(), "Expected origin Landing Pad A to re-adopt returned 3x3 rocket");
            helper.assertTrue(countItem(padA.getRocketCargo(), Items.NETHER_STAR) == 12,
                    "Expected all 12 nether stars intact on origin Landing Pad A");
            helper.setBlock(ctrlARel, Blocks.AIR.defaultBlockState());
            remoteLevel.setBlockAndUpdate(ctrlBAbs, Blocks.AIR.defaultBlockState());
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 80)
    public void testAutoAllocatedFrequencyAndFarEdgePadNameSync(GameTestHelper helper) {
        BlockPos padRel = new BlockPos(8, 1, 13);
        helper.setBlock(padRel, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity landingPad = helper.getBlockEntity(padRel);
        helper.assertTrue(landingPad != null, "Expected LandingPadTerminalBlockEntity");
        landingPad.setPadSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(landingPad.formLandingPad(null, true), "Expected 3x3 landing pad formed");

        // Place LaunchController against the FAR north edge of the 5x5 deck (6 blocks away from terminal!)
        BlockPos farCtrlRel = padRel.north(6);
        helper.setBlock(farCtrlRel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrl = helper.getBlockEntity(farCtrlRel);
        helper.assertTrue(ctrl != null, "Expected far-edge LaunchControllerBlockEntity");
        ctrl.energyStorage().setEnergy(25_000L);

        // Apply a name while localFreq == 0 -> must auto-allocate a free frequency >= 100 and sync name to pad
        ctrl.applyConfiguration("Base Alfa Lua", 0, 0, false, AutoLaunchMode.INSTANT, 60, false, false, null);
        int allocatedFreq = ctrl.getLocalFrequency();
        helper.assertTrue(allocatedFreq >= LaunchFrequencySavedData.AUTO_ALLOCATE_START,
                "Expected auto-allocated frequency >= 100 when naming with LOC=0, got " + allocatedFreq);
        helper.assertTrue("Base Alfa Lua".equals(landingPad.getPadName()),
                "Expected far-edge controller to sync pad name to LandingPadTerminal, got '" + landingPad.getPadName() + "'");

        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(helper.getLevel().getServer());
        LaunchFrequencySavedData.PadRegistration reg = data.resolveRegistration(allocatedFreq);
        helper.assertTrue(reg != null && "Base Alfa Lua".equals(reg.name()) && reg.landingPadOnly(),
                "Expected auto-allocated named landing-pad entry in SavedData, got " + reg);

        // Now rename directly on the distant LandingPadTerminal -> controller on the far edge must sync automatically!
        landingPad.setPadName("Base Beta Marte");

        helper.succeedWhen(() -> {
            helper.assertTrue("Base Beta Marte".equals(ctrl.getPadName()),
                    "Expected far-edge LaunchController to adopt renamed pad name, got '" + ctrl.getPadName() + "'");
            LaunchFrequencySavedData.PadRegistration updated = data.resolveRegistration(allocatedFreq);
            helper.assertTrue(updated != null && "Base Beta Marte".equals(updated.name()),
                    "Expected SavedData updated with new pad name, got " + updated);
            helper.setBlock(farCtrlRel, Blocks.AIR.defaultBlockState());
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 360)
    public void testStandaloneLandingPadWithoutControllerAutoRegistersAndReceivesFlight(GameTestHelper helper) {
        BlockPos termARel = new BlockPos(8, 1, 13);
        BlockPos ctrlARel = termARel.east();

        ServerLevel remoteLevel = resolveRemoteDimension(helper);
        BlockPos originAbs = helper.absolutePos(termARel);
        BlockPos landPadAbs = new BlockPos(originAbs.getX() + 96, 120, originAbs.getZ() + 96);

        HangarTerminalBlockEntity hangarA = createFormed3x3Terminal(helper, termARel);
        assemble3x3CargoRocket(helper, hangarA);
        helper.assertTrue(hangarA.creativeToggleFillRocket(), "Expected origin rocket fueled");
        hangarA.getRocketCargo().setItem(0, new ItemStack(Items.DIAMOND, 10));

        // Build a standalone LandingPadTerminal on the remote world with ZERO LaunchController attached!
        remoteLevel.getChunk(landPadAbs.getX() >> 4, landPadAbs.getZ() >> 4);
        var cleanupBox = new AABB(
                landPadAbs.getX() - 12.0, landPadAbs.getY() - 4.0, landPadAbs.getZ() - 16.0,
                landPadAbs.getX() + 12.0, landPadAbs.getY() + 900.0, landPadAbs.getZ() + 12.0
        );
        for (ModularRocketFlightEntity stale : remoteLevel.getEntitiesOfClass(ModularRocketFlightEntity.class, cleanupBox)) {
            stale.getCargoInventory().clearContent();
            stale.discard();
        }
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -10; dz <= 4; dz++) {
                remoteLevel.setBlockAndUpdate(landPadAbs.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 16; dy++) {
                    remoteLevel.setBlockAndUpdate(landPadAbs.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        remoteLevel.setBlockAndUpdate(landPadAbs, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity landingPadB = (LandingPadTerminalBlockEntity) remoteLevel.getBlockEntity(landPadAbs);
        helper.assertTrue(landingPadB != null, "Expected standalone LandingPadTerminalBlockEntity");
        landingPadB.setPadSize(PlatformSize.SIZE_3X3);
        landingPadB.setPadName("Pouso Sem Controlador");
        helper.assertTrue(landingPadB.formLandingPad(null, true), "Expected standalone landing pad formed");

        // Must auto-register in LaunchFrequencySavedData even with NO LaunchController at the destination!
        int autoFreqB = landingPadB.getPadFrequency();
        helper.assertTrue(autoFreqB >= LaunchFrequencySavedData.AUTO_ALLOCATE_START,
                "Expected formed LandingPadTerminal to auto-register frequency >= 100, got " + autoFreqB);
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(helper.getLevel().getServer());
        LaunchFrequencySavedData.PadRegistration regB = data.resolveRegistration(autoFreqB);
        helper.assertTrue(regB != null && "Pouso Sem Controlador".equals(regB.name()) && regB.landingPadOnly(),
                "Expected LandingPadTerminal directly registered in SavedData without any LaunchController, got " + regB);

        helper.setBlock(ctrlARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(ctrlARel);
        helper.assertTrue(ctrlA != null, "Expected origin LaunchControllerBlockEntity");

        List<BlockPos> partSnapshot = new ArrayList<>(hangarA.getAssembledRocketPartPositions());
        RocketAssemblyGraph graph = hangarA.getAssemblyGraph();
        ModularRocketFlightEntity departing = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                hangarA.getPadCenterPos(),
                hangarA.getFacing(),
                hangarA.getBlockPos(),
                graph,
                hangarA.getRocketEnergy(),
                hangarA.getRocketOxygenDroplets(),
                partSnapshot,
                List.of(),
                hangarA.copyRocketCargoStacks()
        );
        helper.assertTrue(departing != null && departing.isAlive(), "Expected departing rocket");
        hangarA.tearDownAssembledRocket(helper.getLevel(), null, null, false);
        departing.configureAutonomousRoute(
                hangarA.getPadFrequency(),
                autoFreqB,
                helper.getLevel().dimension(),
                hangarA.getBlockPos(),
                hangarA.getPadCenterPos(),
                ctrlA.getBlockPos()
        );

        ModularRocketFlightEntity arriving = departing.handleAutonomousOrbitalTransfer(helper.getLevel());
        helper.assertTrue(arriving != null && arriving.isAlive() && !arriving.isAutonomousReturningToOrigin(),
                "Expected autonomous flight to resolve standalone LandingPadTerminal directly without a destination controller");
        BlockPos padBCenter = landingPadB.getPadCenterPos();
        arriving.setPos(padBCenter.getX() + 0.5, padBCenter.getY() + 2.5, padBCenter.getZ() + 0.5);

        helper.succeedWhen(() -> {
            helper.assertTrue(!arriving.isAlive(), "Expected arriving rocket landed on controller-less LandingPadTerminal");
            helper.assertTrue(landingPadB.isRocketDocked(), "Expected LandingPadTerminal to dock arrived rocket");
            helper.assertTrue(countItem(landingPadB.getRocketCargo(), Items.DIAMOND) == 10,
                    "Expected all 10 diamonds intact on LandingPadTerminal");
            landingPadB.tearDownDockedRocket(remoteLevel, null, null, false);
            helper.assertTrue(landingPadB.disassembleLandingPad(), "Expected LandingPadTerminal disassembled");
            helper.assertTrue(data.resolve(autoFreqB) == null, "Expected global registration removed when pad disassembles");
            helper.setBlock(ctrlARel, Blocks.AIR.defaultBlockState());
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 120)
    public void testHangarAssemblyPlatformRejectedAsLandingDestination(GameTestHelper helper) {
        clearTestFrequencies(helper, 7801, 7802);
        BlockPos hangarARel = new BlockPos(4, 1, 13);
        BlockPos padARel = new BlockPos(12, 1, 13);
        BlockPos ctrlARel = padARel.east();

        ServerLevel remoteLevel = resolveRemoteDimension(helper);
        BlockPos originAbs = helper.absolutePos(padARel);
        BlockPos remoteHangarAbs = new BlockPos(originAbs.getX() + 128, 120, originAbs.getZ() + 128);
        BlockPos remoteCtrlAbs = remoteHangarAbs.east();

        // Build a formed VAB assembly hangar on the remote world (both with and without a LaunchController)
        HangarTerminalBlockEntity remoteHangar = createRemoteFormed3x3Terminal(helper, remoteLevel, remoteHangarAbs);
        remoteHangar.setPadName("Hangar Montagem Remoto");
        remoteHangar.ensurePadRegistered(remoteLevel);

        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(helper.getLevel().getServer());
        GlobalPos remoteHangarGlobal = GlobalPos.of(remoteLevel.dimension(), remoteHangarAbs);
        helper.assertTrue(remoteHangar.getPadFrequency() == LaunchFrequencySavedData.UNSET_FREQUENCY
                        && data.getFrequencyAt(remoteHangarGlobal) == LaunchFrequencySavedData.UNSET_FREQUENCY,
                "Assembly platform (HangarTerminal) must NEVER register as a landing destination");

        // Even attaching a LaunchController to the remote assembly hangar must not register it as a landing destination
        remoteLevel.setBlockAndUpdate(remoteCtrlAbs, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity remoteCtrl = (LaunchControllerBlockEntity) remoteLevel.getBlockEntity(remoteCtrlAbs);
        helper.assertTrue(remoteCtrl != null, "Expected remote LaunchController");
        remoteCtrl.setLocalFrequency(7802);
        helper.assertTrue(data.resolve(7802) == null,
                "LaunchController attached to an assembly Hangar must not register as a landing destination");

        // Even if a legacy SavedData entry existed pointing at the remote Hangar, autonomous transfer must refuse to land there
        data.registerFrequency(7802, remoteHangarGlobal, "Legacy Hangar", false);
        LandingPadTerminalBlockEntity originPad = createFormed3x3LandingPadWithRocket(
                helper, padARel, hangarARel, new ItemStack(Items.IRON_INGOT, 8));
        helper.setBlock(ctrlARel, GCBlocks.LAUNCH_CONTROLLER.defaultBlockState());
        LaunchControllerBlockEntity ctrlA = helper.getBlockEntity(ctrlARel);
        helper.assertTrue(ctrlA != null, "Expected origin controller");
        ctrlA.setLocalFrequency(7801);
        ctrlA.setDestinationFrequency(7802);
        helper.assertTrue(!ctrlA.isDestinationValid(),
                "Controller must mark assembly platform destination as invalid");

        ModularRocketFlightEntity departing = RocketStateConverter.convertToFlightEntity(
                helper.getLevel(),
                originPad.getPadCenterPos(),
                originPad.getPadFacing(),
                originPad.getBlockPos(),
                originPad.getAssemblyGraph(),
                originPad.getRocketEnergy(),
                originPad.getRocketOxygenDroplets(),
                new ArrayList<>(originPad.getAssembledRocketPartPositions()),
                List.of(),
                originPad.copyRocketCargoStacks()
        );
        helper.assertTrue(departing != null && departing.isAlive(), "Expected departing rocket");
        originPad.tearDownDockedRocket(helper.getLevel(), null, null, false);
        departing.configureAutonomousRoute(
                7801,
                7802,
                helper.getLevel().dimension(),
                originPad.getBlockPos(),
                originPad.getPadCenterPos(),
                ctrlA.getBlockPos()
        );

        ModularRocketFlightEntity result = departing.handleAutonomousOrbitalTransfer(helper.getLevel());
        helper.assertTrue(result != null && result.isAutonomousReturningToOrigin(),
                "Autonomous rocket must reject assembly Hangar destination and fall back to origin landing pad");
        helper.assertTrue(!remoteHangar.isRocketAssembled(), "Remote assembly hangar must remain empty");

        result.getCargoInventory().clearContent();
        result.discard();
        data.unregisterFrequencyIfMatches(7802, remoteHangarGlobal);
        helper.setBlock(ctrlARel, Blocks.AIR.defaultBlockState());
        remoteLevel.setBlockAndUpdate(remoteCtrlAbs, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "launchController", timeoutTicks = 140)
    public void testRocketTransporterHorizontalHangarToLandingPadCycle(GameTestHelper helper) {
        helper.assertTrue(VehicleFabricatorRecipes.find(VehicleRegistry.CHASSIS_ROCKET_TRANSPORTER) != null,
                "Expected VehicleFabricatorRecipes blueprint for CHASSIS_ROCKET_TRANSPORTER");
        helper.assertTrue(VehicleFabricatorRecipes.find(VehicleRegistry.PART_HEAVY_TRACKS) != null,
                "Expected VehicleFabricatorRecipes blueprint for PART_HEAVY_TRACKS");

        ServerLevel level = helper.getLevel();
        BlockPos hangarRel = new BlockPos(5, 1, 14);
        helper.setBlock(hangarRel, GCBlocks.HANGAR_TERMINAL.defaultBlockState()
                .setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        HangarTerminalBlockEntity horizontalHangar = helper.getBlockEntity(hangarRel);
        helper.assertTrue(horizontalHangar != null, "Expected HangarTerminalBlockEntity");
        horizontalHangar.setPlatformType(PlatformType.HORIZONTAL);
        horizontalHangar.setPlatformSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(horizontalHangar.assemblePlatform(true), "Expected formed horizontal 3x3 hangar");
        assemble3x3CargoRocket(helper, horizontalHangar);
        helper.assertTrue(horizontalHangar.creativeToggleFillRocket(), "Expected horizontal rocket fueled");
        horizontalHangar.getRocketCargo().setItem(0, new ItemStack(Items.DIAMOND, 12));

        // Verify horizontal parts were spawned lying down (HORIZONTAL == true)
        for (BlockPos p : horizontalHangar.getAssembledRocketPartPositions()) {
            helper.assertTrue(level.getBlockState(p).getValue(ModularRocketPartBlock.HORIZONTAL),
                    "Expected assembled horizontal rocket part blockstate HORIZONTAL=true at " + p);
        }

        // Assemble Rocket Transporter part-by-part just like every other modular vehicle
        ModularVehicleEntity tel = GCEntityTypes.MODULAR_VEHICLE.create(level);
        helper.assertTrue(tel != null, "Expected ModularVehicleEntity for TEL");
        BlockPos hangarPadCenter = horizontalHangar.getPadCenterPos();
        tel.setPos(hangarPadCenter.getX() + 0.5, hangarPadCenter.getY() + 1.05, hangarPadCenter.getZ() + 0.5);
        tel.setConfiguration(VehicleConfiguration.emptyChassis(VehicleRegistry.CHASSIS_ROCKET_TRANSPORTER));
        level.addFreshEntity(tel);

        helper.assertTrue(!tel.getDerivedStats().isDrivable(), "Bare TEL chassis must not be drivable before assembly");
        var builderPlayer = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
        builderPlayer.getAbilities().instabuild = true;
        for (int i = 0; i < 6; i++) {
            tel.tryInstallPart(builderPlayer, new ItemStack(GCItems.HEAVY_TRACKS), VehicleRegistry.PART_HEAVY_TRACKS);
        }
        tel.tryInstallPart(builderPlayer, new ItemStack(GCItems.LOX_FUEL_ENGINE), VehicleRegistry.PART_LOX_ENGINE);
        tel.tryInstallPart(builderPlayer, new ItemStack(GCItems.BATTERY_BANK), VehicleRegistry.PART_BATTERY_BANK);
        tel.tryInstallPart(builderPlayer, new ItemStack(GCItems.PILOT_COCKPIT_SEAT), VehicleRegistry.PART_PILOT_SEAT);

        helper.assertTrue(tel.getDerivedStats().isDrivable(), "Assembled TEL must be drivable");
        helper.assertTrue(tel.getDerivedStats().skidSteerEnabled(), "Tracked TEL must enable skid-steer");
        helper.assertTrue(tel.isPressurizedCabin(), "TEL cab must be pressurized");

        // 1. Dock TEL to horizontal hangar -> picks up rocket lying down (0 deg)
        helper.assertTrue(tel.dockOrDeployNearestPad(builderPlayer), "Expected TEL to dock and pick up horizontal rocket");
        helper.assertTrue(tel.hasCarriedRocket(), "Expected TEL to carry detached rocket");
        helper.assertTrue(tel.getCarriedRocketTag().getBoolean("Horizontal"), "Expected carried tag Horizontal=true");
        helper.assertTrue(tel.getErectProgress() == 0.0F, "Expected horizontal rocket picked up at 0 deg (erect=0)");
        helper.assertTrue(!horizontalHangar.isRocketAssembled(), "Expected horizontal hangar cleared after pickup");

        // 2. Prepare standalone LandingPadTerminal well outside 14m scan radius of hangar
        BlockPos landPadAbs = helper.absolutePos(hangarRel).offset(48, 0, 0);
        level.getChunk(landPadAbs.getX() >> 4, landPadAbs.getZ() >> 4);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -10; dz <= 4; dz++) {
                level.setBlockAndUpdate(landPadAbs.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 16; dy++) {
                    level.setBlockAndUpdate(landPadAbs.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(landPadAbs, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity landingPad = (LandingPadTerminalBlockEntity) level.getBlockEntity(landPadAbs);
        helper.assertTrue(landingPad != null, "Expected LandingPadTerminalBlockEntity");
        landingPad.setPadSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(landingPad.formLandingPad(null, true), "Expected formed 3x3 LandingPadTerminal");

        // Move TEL next to the LandingPadTerminal and initiate hydraulic erection (0 -> 90 deg) & deploy
        BlockPos landCenter = landingPad.getPadCenterPos();
        tel.setPos(landCenter.getX() + 0.5, landCenter.getY() + 1.05, landCenter.getZ() + 0.5);
        helper.assertTrue(tel.dockOrDeployNearestPad(builderPlayer), "Expected TEL to start hydraulic erection toward Landing Pad");
        helper.assertTrue(tel.isErecting(), "Expected TEL hydraulic boom erecting");
        helper.assertTrue(tel.hasCarriedRocket(), "Rocket must remain clamped to TEL during hydraulic lift");

        for (int t = 0; t < 70 && tel.isErecting(); t++) {
            tel.tick();
        }
        helper.assertTrue(!tel.isErecting(), "Expected hydraulic erection to complete within 70 ticks");
        helper.assertTrue(!tel.hasCarriedRocket(), "Expected TEL bed empty after deploying rocket onto Landing Pad");
        helper.assertTrue(tel.getErectProgress() == 1.0F, "Expected boom fully vertical (erect=1.0) at deploy");
        helper.assertTrue(landingPad.isRocketDocked(), "Expected LandingPadTerminal to dock erected rocket");
        helper.assertTrue(landingPad.isRocketFullyFueled(), "Expected full propellant preserved across TEL transport");
        helper.assertTrue(countItem(landingPad.getRocketCargo(), Items.DIAMOND) == 12,
                "Expected all 12 cargo diamonds preserved on LandingPadTerminal");
        for (BlockPos p : landingPad.getAssembledRocketPartPositions()) {
            helper.assertTrue(!level.getBlockState(p).getValue(ModularRocketPartBlock.HORIZONTAL),
                    "Expected deployed LandingPad rocket part standing upright (HORIZONTAL=false) at " + p);
        }

        // 3. Also verify TEL can pick a rocket BACK UP from LandingPadTerminal in vertical orientation
        helper.assertTrue(tel.dockOrDeployNearestPad(builderPlayer), "Expected TEL to pick rocket back up from LandingPadTerminal");
        helper.assertTrue(tel.hasCarriedRocket(), "Expected TEL carrying rocket picked up from LandingPad");
        helper.assertTrue(!tel.getCarriedRocketTag().getBoolean("Horizontal"), "Expected vertical rocket tag (Horizontal=false)");
        helper.assertTrue(tel.getErectProgress() == 1.0F, "Expected vertical pickup at erect=1.0");
        helper.assertTrue(!landingPad.isRocketDocked(), "Expected LandingPadTerminal empty after pickup");

        // 4. Verify manual hydraulic tilt lowers the vertical rocket to 0 deg for driving and raises back to 90 deg
        helper.assertTrue(tel.toggleCarriedRocketTilt(builderPlayer), "Expected manual tilt to start lowering vertical rocket");
        helper.assertTrue(tel.getErectingMode() == 4, "Expected manual lower mode (4)");
        for (int t = 0; t < 70 && tel.isErecting(); t++) {
            tel.tick();
        }
        helper.assertTrue(!tel.isErecting() && tel.getErectProgress() == 0.0F, "Expected rocket lowered flat (0 deg) for horizontal driving");
        helper.assertTrue(tel.hasCarriedRocket(), "Rocket must remain clamped to TEL after manual lower");

        helper.assertTrue(tel.toggleCarriedRocketTilt(builderPlayer), "Expected manual tilt to start raising rocket back to vertical");
        helper.assertTrue(tel.getErectingMode() == 3, "Expected manual raise mode (3)");
        for (int t = 0; t < 70 && tel.isErecting(); t++) {
            tel.tick();
        }
        helper.assertTrue(!tel.isErecting() && tel.getErectProgress() == 1.0F, "Expected rocket raised back to 90 deg");
        helper.assertTrue(tel.hasCarriedRocket(), "Rocket must remain clamped to TEL after manual raise");

        // Cleanup
        tel.discard();
        landingPad.disassembleLandingPad();
        level.setBlockAndUpdate(landPadAbs, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }
}
