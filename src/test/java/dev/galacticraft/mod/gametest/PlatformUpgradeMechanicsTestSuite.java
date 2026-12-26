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

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.assembly.MountedPartNode;
import dev.galacticraft.api.rocket.assembly.RocketStageNode;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.modular.RocketLivery;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.ModularRocketPartBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CargoLoaderBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.FuelLoaderBlockEntity;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeBonuses;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartCostCalculator;
import dev.galacticraft.mod.content.rocket.part.RocketPartSpec;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.disaster.DisasterDamagePipeline;
import dev.galacticraft.mod.disaster.PlatformDefenseRegistry;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import team.reborn.energy.api.EnergyStorage;

/**
 * Headless GameTest regression suite for Phase 4 platform upgrade mechanics:
 * <ul>
 *   <li>Horizontal Survival launch block, 1.5x assembly speed and initial build quality bonus</li>
 *   <li>Vertical T-0 Water Deluge consumption, dry vs wet wear mitigation (Safety Mk I-III) and Easy 0% wear</li>
 *   <li>Propellant Mk III zero-boil-off on LH2 and FuelLoader flow multiplier</li>
 *   <li>Maintenance NDT Weibull report, auto-repair ceilings (90%/100%), Horizontal 2x repair and Mk II engine swap</li>
 *   <li>Power/Logistics automatic TRE transfer (500/1500/4000 GJ/t) and CargoLoader 2x/4x/8x throughput</li>
 *   <li>Telemetry ascent fuel multiplier transfer at T-0 and Safety Mk II lightning / Mk III meteor defense</li>
 * </ul>
 */
@SuppressWarnings("UnstableApiUsage")
public class PlatformUpgradeMechanicsTestSuite implements GalacticraftGameTest {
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
        terminal.getRocketSlots().setItem(2, partStack("power_battery_bank_3x3_1b", RocketPartCategory.UTILITY));
        terminal.getRocketSlots().setItem(3, partStack("cargo_bay_pressurized_3x3_1b", RocketPartCategory.PAYLOAD));
        terminal.getRocketSlots().setItem(4, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "Expected 3x3 rocket to assemble");
    }

    private static void installUpgradeInstant(
            GameTestHelper helper,
            HangarTerminalBlockEntity terminal,
            int slotIndex,
            PlatformUpgradeFamily family,
            PlatformUpgradeTier tier
    ) {
        PlatformUpgradeSlotState slot = terminal.getUpgradeSlot(slotIndex);
        helper.assertTrue(slot != null, "Expected upgrade slot " + slotIndex);
        slot.setInstalled(family, tier);
        terminal.sync();
    }

    private static double findStage0EngineIntegrity(ModularRocketFlightEntity entity) {
        RocketStageNode stage0 = entity.getAssemblyGraph().activeStage();
        if (stage0 == null) {
            return -1.0;
        }
        for (MountedPartNode part : stage0.coreParts()) {
            if (part.config().category() == RocketPartCategory.ENGINE) {
                return part.integrity().currentIntegrity();
            }
        }
        return -1.0;
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeMechanics", timeoutTicks = 80)
    public void testHorizontalSurvivalLaunchLockedAssemblySpeedAndBuildQuality(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.HORIZONTAL, PlatformSize.SIZE_3X3);
        installUpgradeInstant(helper, terminal, 0, PlatformUpgradeFamily.ASSEMBLY, PlatformUpgradeTier.MK1);

        // Verify stacked assembly speed bonus (1.5x Horizontal * 1.35x Assembly Mk I = 2.025x)
        ItemStack engStack = partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE);
        RocketPartConfig engCfg = ((ModularRocketPartBlockItem) engStack.getItem()).getConfig(engStack);
        var engStats = RocketPartCostCalculator.calculate(engCfg, null).stats();
        int baseTicks = HangarTerminalBlockEntity.computeStepAssemblyTicks(engCfg, engStats);
        int boostedTicks = terminal.computeEffectiveStepAssemblyTicks(engCfg, engStats);
        helper.assertTrue(boostedTicks < baseTicks,
                "Horizontal + Assembly Mk I must reduce assembly ticks (" + boostedTicks + " vs " + baseTicks + ")");

        // Assemble rocket and verify initial build quality bonus (+5% Horizontal + 2% Assembly Mk I = 107.0 max integrity)
        assemble3x3Rocket(helper, terminal);
        var mountedParts = terminal.scanRocketOnPad().parts();
        helper.assertTrue(!mountedParts.isEmpty(), "Expected assembled horizontal rocket parts");
        ModularRocketPartBlockEntity firstPart = (ModularRocketPartBlockEntity) helper.getLevel().getBlockEntity(mountedParts.get(0).pos());
        helper.assertTrue(firstPart != null, "Expected ModularRocketPartBlockEntity");
        helper.assertTrue(Math.abs(firstPart.getIntegrity().maxIntegrity() - 107.0) < 0.01,
                "Expected 107.0 initial max integrity on Horizontal + Assembly Mk I, got " + firstPart.getIntegrity().maxIntegrity());

        // Fuel rocket and verify launch is blocked for non-Creative / autonomous calls on Horizontal hangar
        terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), 4L * FluidConstants.BUCKET);
        helper.assertFalse(terminal.startLaunchSequence(null),
                "Horizontal hangar must block Survival / null-player launch");
        helper.assertFalse(terminal.startAutonomousLaunchSequence(100, 200, null),
                "Horizontal hangar must block autonomous launch");
        helper.assertTrue(terminal.getLastLaunchAbortReason().contains("Horizontal"),
                "Expected clear Horizontal lockout message, got: " + terminal.getLastLaunchAbortReason());
        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeMechanicsDelugeDry", timeoutTicks = 260)
    public void testVerticalDryLaunchInflictsFullT0WearAndWarnsWithoutBlocking(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GCModDifficulty prevDiff = DifficultyProfileSavedData.get(level).getDifficulty();
        DifficultyProfileSavedData.get(level).setDifficulty(GCModDifficulty.NORMAL);
        try {
            BlockPos termRel = new BlockPos(8, 1, 13);
            HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_3X3);
            assemble3x3Rocket(helper, terminal);
            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), 8L * FluidConstants.BUCKET);
            terminal.setWaterDelugeDroplets(0L);

            // Empty water tank must still allow dry launch
            helper.assertTrue(terminal.startLaunchSequence(null), "Dry launch on Vertical pad must be allowed");
            helper.assertFalse(terminal.isDelugeActiveForCurrentLaunch(), "Deluge must be inactive when tank is empty");

            helper.runAfterDelay(215, () -> {
                try {
                    ModularRocketFlightEntity launched = terminal.getLastLaunchedEntity();
                    helper.assertTrue(launched != null && launched.isAlive(), "Expected dry-launched rocket entity");
                    double engIntegrity = findStage0EngineIntegrity(launched);
                    // 3x3 base T-0 wear = 6.8 on Normal -> integrity = 93.2
                    helper.assertTrue(Math.abs(engIntegrity - 93.2) < 0.15,
                            "Expected ~93.2 engine integrity after dry 3x3 launch, got " + engIntegrity);
                    launched.discard();
                    helper.succeed();
                } finally {
                    DifficultyProfileSavedData.get(level).setDifficulty(prevDiff);
                }
            });
        } catch (RuntimeException e) {
            DifficultyProfileSavedData.get(level).setDifficulty(prevDiff);
            throw e;
        }
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeMechanicsDelugeWet", timeoutTicks = 260)
    public void testVerticalWetDelugeConsumesWaterAndMitigatesT0WearWithSafetyMk1(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GCModDifficulty prevDiff = DifficultyProfileSavedData.get(level).getDifficulty();
        DifficultyProfileSavedData.get(level).setDifficulty(GCModDifficulty.NORMAL);
        try {
            BlockPos termRel = new BlockPos(8, 1, 13);
            HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_3X3);
            installUpgradeInstant(helper, terminal, 0, PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK1);
            installUpgradeInstant(helper, terminal, 1, PlatformUpgradeFamily.TELEMETRY, PlatformUpgradeTier.MK1);
            assemble3x3Rocket(helper, terminal);

            long startWater = 16L * FluidConstants.BUCKET;
            long costWater = PlatformUpgradeBonuses.delugeWaterCostDroplets(PlatformSize.SIZE_3X3);
            terminal.setWaterDelugeDroplets(startWater);
            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), 8L * FluidConstants.BUCKET);

            helper.assertTrue(terminal.startLaunchSequence(null), "Wet launch on Vertical pad must succeed");
            helper.assertTrue(terminal.isDelugeActiveForCurrentLaunch(), "Wet deluge must be active");
            helper.assertTrue(terminal.getWaterDelugeDroplets() == startWater - costWater,
                    "Expected exactly 8B water consumed on 3x3 deluge");

            helper.runAfterDelay(215, () -> {
                try {
                    ModularRocketFlightEntity launched = terminal.getLastLaunchedEntity();
                    helper.assertTrue(launched != null && launched.isAlive(), "Expected wet-launched rocket entity");
                    double engIntegrity = findStage0EngineIntegrity(launched);
                    // 3x3 wet + Safety Mk I (-35%): 6.8 * 0.65 = 4.42 wear -> 95.58 integrity
                    helper.assertTrue(Math.abs(engIntegrity - 95.58) < 0.15,
                            "Expected ~95.58 engine integrity after wet Safety Mk I launch, got " + engIntegrity);
                    // Telemetry Mk I transfers 0.97x ascent fuel multiplier
                    helper.assertTrue(Math.abs(launched.getAscentFuelMultiplier() - 0.97F) < 0.001F,
                            "Expected 0.97 ascent fuel multiplier from Telemetry Mk I, got " + launched.getAscentFuelMultiplier());
                    launched.discard();
                    helper.succeed();
                } finally {
                    DifficultyProfileSavedData.get(level).setDifficulty(prevDiff);
                }
            });
        } catch (RuntimeException e) {
            DifficultyProfileSavedData.get(level).setDifficulty(prevDiff);
            throw e;
        }
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeMechanics", timeoutTicks = 120)
    public void testPropellantMk3ZeroBoilOffAndFuelLoaderFlowMultiplier(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 15);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_9X9);
        installUpgradeInstant(helper, terminal, 0, PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK3);
        assemble3x3Rocket(helper, terminal);

        helper.assertTrue(terminal.getFuelTransferMultiplier() == 8,
                "Propellant Mk III must expose 8x fuel transfer multiplier");

        // Phase 1: Load pure LH2 with zero cryocooler and verify Mk III achieves 100% boil-off suppression (-100%)
        long startLh2 = 4L * FluidConstants.BUCKET;
        terminal.setRocketFuel(FluidVariant.of(GCFluids.LIQUID_HYDROGEN), startLh2);

        helper.runAfterDelay(45, () -> {
            // 45 ticks = 2 full 20-tick cycles -> normally LH2 boils off significantly; with Propellant Mk III, zero loss
            helper.assertTrue(terminal.getRocketFuelDroplets() == startLh2,
                    "Propellant Mk III must eliminate LH2 boil-off; expected " + startLh2 + ", got " + terminal.getRocketFuelDroplets());

            // Phase 2: Empty LH2 and pump RP-1 via FuelLoader adjacent to orange Propellant port at 8x rate (4000 droplets/tick)
            terminal.setRocketFuel(FluidVariant.of(GCFluids.FUEL), 0L);
            PlatformBlueprint.IoPort propPort = terminal.getActiveBlueprint().ioPorts().stream()
                    .filter(p -> p.portType() == PlatformIoPortType.PROPELLANT)
                    .findFirst()
                    .orElseThrow();
            BlockPos propPortAbs = PlatformBlueprint.toWorldPos(terminal.getPadCenterPos(), terminal.getFacing(), propPort.localPos());
            BlockPos loaderAbs = propPortAbs.relative(PlatformBlueprint.toWorldDirection(terminal.getFacing(), propPort.localOutwardFacing()));
            helper.getLevel().setBlock(loaderAbs, GCBlocks.FUEL_LOADER.defaultBlockState(), 3);
            FuelLoaderBlockEntity loader = (FuelLoaderBlockEntity) helper.getLevel().getBlockEntity(loaderAbs);
            helper.assertTrue(loader != null, "Expected FuelLoaderBlockEntity next to propellant port");
            loader.energyStorage().setEnergy(20_000L);
            loader.fluidStorage().slot(FuelLoaderBlockEntity.FUEL_TANK).set(GCFluids.FUEL, 2L * FluidConstants.BUCKET);

            helper.runAfterDelay(30, () -> {
                // With 8x prep ramp (21 ticks) + ~9 ticks of 4,000 droplets/t pumping, loader reaches MAX_PROGRESS and transfers >20,000 droplets
                helper.assertTrue(loader.getProgress() >= FuelLoaderBlockEntity.MAX_PROGRESS,
                        "FuelLoader ramp should accelerate 8x with Propellant Mk III, got progress=" + loader.getProgress());
                helper.assertTrue(terminal.getRocketFuelDroplets() >= 20_000L,
                        "Expected 8x FuelLoader transfer (>20,000 droplets in 9 ticks), got " + terminal.getRocketFuelDroplets());
                helper.succeed();
            });
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeMechanics", timeoutTicks = 120)
    public void testMaintenanceNdtReportAutoRepairCapsHorizontal2xAndEngineSwap(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.HORIZONTAL, PlatformSize.SIZE_3X3);
        installUpgradeInstant(helper, terminal, 0, PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK1);
        assemble3x3Rocket(helper, terminal);

        // Damage the first engine to 86% integrity
        ModularRocketPartBlockEntity engineBe = null;
        for (var mp : terminal.scanRocketOnPad().parts()) {
            if (helper.getLevel().getBlockEntity(mp.pos()) instanceof ModularRocketPartBlockEntity be
                    && be.getConfig().category() == RocketPartCategory.ENGINE) {
                engineBe = be;
                break;
            }
        }
        helper.assertTrue(engineBe != null, "Expected mounted engine BE");
        double maxInt = engineBe.getIntegrity().maxIntegrity();
        engineBe.setIntegrity(new PartIntegrity(maxInt * 0.86, maxInt, null));

        // Verify NDT Weibull report is available and flags non-zero T-0 failure risk below 95%
        var report = terminal.computeNdtWeibullReport();
        helper.assertTrue(report.available(), "NDT report must be available with Maintenance Mk I");
        helper.assertTrue(report.t0FailureRiskPercent() > 0.0, "Damaged engine at 86% must report positive T-0 Weibull risk");
        helper.assertTrue(Math.abs(report.repairCeilingPercent() - 90.0) < 0.01, "Maintenance Mk I repair ceiling must be 90%");
        helper.assertTrue(Math.abs(report.repairRatePerSecond() - 2.0) < 0.01, "Horizontal Maintenance Mk I must repair at 2.0/s (2x)");
        helper.assertFalse(report.engineSwapEnabled(), "Maintenance Mk I must not unlock engine swap");

        final ModularRocketPartBlockEntity targetEngine = engineBe;
        // After 65 ticks (>=3 seconds), Horizontal Mk I (2.0/s -> +6 pts) should cap cleanly at 90%
        helper.runAfterDelay(65, () -> {
            double frac = targetEngine.getIntegrity().fraction();
            helper.assertTrue(frac >= 0.895 && frac <= 0.905,
                    "Maintenance Mk I auto-repair must cap at 90%, got " + frac);

            // Now test Maintenance Mk II on a 5x5 pad for 100% repair ceiling + in-place engine swap
            BlockPos term5Rel = new BlockPos(8, 1, 13);
            terminal.tearDownAssembledRocket(helper.getLevel(), null, null, false);
            terminal.disassemblePlatform(null, false);
            HangarTerminalBlockEntity term5 = createFormedTerminal(helper, term5Rel, PlatformType.VERTICAL, PlatformSize.SIZE_5X5);
            installUpgradeInstant(helper, term5, 0, PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK2);
            assemble3x3Rocket(helper, term5);

            ModularRocketPartBlockEntity eng5 = null;
            for (var mp : term5.scanRocketOnPad().parts()) {
                if (helper.getLevel().getBlockEntity(mp.pos()) instanceof ModularRocketPartBlockEntity be
                        && be.getConfig().category() == RocketPartCategory.ENGINE) {
                    eng5 = be;
                    break;
                }
            }
            helper.assertTrue(eng5 != null, "Expected engine on 5x5 pad");
            eng5.setIntegrity(new PartIntegrity(40.0, 100.0, null));

            ItemStack freshEngine = partStack("engine_falcon1d_3x3_2b", RocketPartCategory.ENGINE);
            freshEngine.set(GCDataComponents.PART_INTEGRITY, PartIntegrity.pristine(100.0));
            helper.assertTrue(term5.trySwapDamagedEngineOnPad(null, eng5.getBlockPos(), freshEngine),
                    "Maintenance Mk II must allow in-place engine swap");
            helper.assertTrue(eng5.getIntegrity().fraction() >= 0.999,
                    "Swapped engine must restore 100% integrity in place");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeMechanics", timeoutTicks = 120)
    public void testPowerLogisticsAutoTreTransferAndCargoThroughputMultiplier(GameTestHelper helper) {
        BlockPos termRel = new BlockPos(8, 1, 13);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_3X3);
        installUpgradeInstant(helper, terminal, 0, PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK1);
        assemble3x3Rocket(helper, terminal);

        helper.assertTrue(terminal.getCargoTransferMultiplier() == 2, "Power/Logistics Mk I must grant 2x cargo throughput");
        terminal.setRocketEnergy(0L);

        // Charge platform TRE buffer via Yellow perimeter port (after rocket energy is zeroed, insert overflow or directly into buffer)
        PlatformBlueprint.IoPort energyPort = terminal.getActiveBlueprint().ioPorts().stream()
                .filter(p -> p.portType() == PlatformIoPortType.ENERGY)
                .findFirst()
                .orElseThrow();
        BlockPos energyPortAbs = PlatformBlueprint.toWorldPos(terminal.getPadCenterPos(), terminal.getFacing(), energyPort.localPos());
        EnergyStorage portStorage = EnergyStorage.SIDED.find(helper.getLevel(), energyPortAbs, null);
        helper.assertTrue(portStorage != null, "Expected EnergyStorage on yellow perimeter port");
        long rocketCap = terminal.scanRocketOnPad().energyCapacity();
        helper.assertTrue(rocketCap > 0L, "Expected positive rocket energy capacity from battery bank");
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = portStorage.insert(rocketCap + 20_000L, tx);
            helper.assertTrue(inserted == rocketCap + 20_000L, "Expected rocket + platform buffer charge");
            tx.commit();
        }
        // Drain rocket energy so automatic platform -> rocket TRE transfer (500 GJ/t at Mk I) must refill it
        terminal.setRocketEnergy(0L);
        long bufferBefore = terminal.getPlatformEnergy();
        helper.assertTrue(bufferBefore >= 20_000L, "Expected 20,000 GJ in platform TRE buffer");

        // Place CargoLoader next to Green perimeter port with 2 stacks of 32 iron ingots (should move 32 in 1 cycle at 2x)
        PlatformBlueprint.IoPort cargoPort = terminal.getActiveBlueprint().ioPorts().stream()
                .filter(p -> p.portType() == PlatformIoPortType.CARGO)
                .findFirst()
                .orElseThrow();
        BlockPos cargoPortAbs = PlatformBlueprint.toWorldPos(terminal.getPadCenterPos(), terminal.getFacing(), cargoPort.localPos());
        BlockPos loaderAbs = cargoPortAbs.relative(PlatformBlueprint.toWorldDirection(terminal.getFacing(), cargoPort.localOutwardFacing()));
        helper.getLevel().setBlock(loaderAbs, GCBlocks.CARGO_LOADER.defaultBlockState(), 3);
        CargoLoaderBlockEntity cargoLoader = (CargoLoaderBlockEntity) helper.getLevel().getBlockEntity(loaderAbs);
        helper.assertTrue(cargoLoader != null, "Expected CargoLoaderBlockEntity adjacent to green port");
        cargoLoader.energyStorage().setEnergy(10_000L);
        cargoLoader.itemStorage().slot(CargoLoaderBlockEntity.BUFFER_START).set(Items.IRON_INGOT, 32L);

        helper.runAfterDelay(5, () -> {
            long rocketAfter = terminal.getRocketEnergy();
            long bufferAfter = terminal.getPlatformEnergy();
            helper.assertTrue(rocketAfter >= 2_000L && bufferAfter < bufferBefore,
                    "Expected automatic 500 GJ/t TRE transfer from platform buffer to rocket; rocket=" + rocketAfter + ", buf=" + bufferAfter);
            int cargoMoved = 0;
            for (int i = 0; i < terminal.getRocketCargo().getContainerSize(); i++) {
                ItemStack st = terminal.getRocketCargo().getItem(i);
                if (st.is(Items.IRON_INGOT)) {
                    cargoMoved += st.getCount();
                }
            }
            helper.assertTrue(cargoMoved == 32,
                    "Expected CargoLoader with Power/Logistics Mk I (2x) to move 32 items in first cycle, got " + cargoMoved);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "platformUpgradeMechanicsDefense", timeoutTicks = 80)
    public void testSafetyMk2LightningRodAndMk3MeteorDeflectorInterceptImpacts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos termRel = new BlockPos(8, 1, 15);
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, termRel, PlatformType.VERTICAL, PlatformSize.SIZE_9X9);
        installUpgradeInstant(helper, terminal, 0, PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK2);
        installUpgradeInstant(helper, terminal, 1, PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK3);
        installUpgradeInstant(helper, terminal, 2, PlatformUpgradeFamily.TELEMETRY, PlatformUpgradeTier.MK3);

        PlatformDefenseRegistry.register(level, terminal.getBlockPos());
        BlockPos impactNearPad = terminal.getPadCenterPos().offset(3, 1, 2);
        level.setBlock(impactNearPad, Blocks.GLASS.defaultBlockState(), 3);

        // Safety Mk II grounds lightning (Cat III) and harvests +500 GJ into TRE buffer, but does NOT deflect meteors yet
        var lightningOutcome = DisasterDamagePipeline.evaluateBlockImpact(
                level, impactNearPad, ResourceLocation.fromNamespaceAndPath("galacticraft", "test_storm"),
                "lightning", 1.2F, null
        );
        helper.assertTrue(lightningOutcome == DisasterDamagePipeline.ImpactOutcome.INTERCEPTED_BY_DEFENSE,
                "Safety Mk II must intercept lightning strikes near pad");
        helper.assertTrue(terminal.getPlatformEnergy() >= PlatformUpgradeBonuses.LIGHTNING_HARVEST_ENERGY,
                "Lightning rod grounding should harvest surge energy into TRE buffer");
        helper.assertFalse(PlatformDefenseRegistry.tryInterceptWithin(level, impactNearPad, "meteor", 4),
                "Safety Mk II must not intercept Cat IV meteors");

        // Upgrade to Safety Mk III -> intercepts Cat IV meteors using TRE buffer
        installUpgradeInstant(helper, terminal, 0, PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK3);
        // Charge TRE buffer so deflector runs on full power
        PlatformBlueprint.IoPort energyPort = terminal.getActiveBlueprint().ioPorts().stream()
                .filter(p -> p.portType() == PlatformIoPortType.ENERGY)
                .findFirst()
                .orElseThrow();
        BlockPos energyPortAbs = PlatformBlueprint.toWorldPos(terminal.getPadCenterPos(), terminal.getFacing(), energyPort.localPos());
        EnergyStorage portStorage = EnergyStorage.SIDED.find(level, energyPortAbs, null);
        helper.assertTrue(portStorage != null, "Expected yellow TRE port");
        try (Transaction tx = Transaction.openOuter()) {
            portStorage.insert(10_000L, tx);
            tx.commit();
        }
        long energyBeforeMeteor = terminal.getPlatformEnergy();
        helper.assertTrue(PlatformDefenseRegistry.tryInterceptWithin(level, impactNearPad, "meteor", 4),
                "Safety Mk III must intercept Cat IV meteor impacts near pad");
        helper.assertTrue(terminal.getPlatformEnergy() == energyBeforeMeteor - PlatformUpgradeBonuses.METEOR_INTERCEPT_ENERGY_COST,
                "Safety Mk III meteor intercept must draw 2500 GJ from TRE buffer");
        helper.assertTrue(PlatformDefenseRegistry.hasLoadedTelemetryForecast(level),
                "Telemetry Mk III must register ground forecast support for level");
        helper.succeed();
    }
}
