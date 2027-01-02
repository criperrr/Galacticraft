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
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.assembly.MountedPartNode;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.assembly.RocketStageNode;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.data.RocketPartStats;
import dev.galacticraft.api.rocket.part.modular.RocketLivery;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.AbstractIndustrialMultiblockBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ChemicalLeachingPlantBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CompositeAutoclaveBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.FuelLoaderBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.RefineryBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.RegolithThermalDesorberBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.SabatierChemicalReactorBlockEntity;
import dev.galacticraft.mod.content.block.machine.AbstractIndustrialMultiblockBlock;
import dev.galacticraft.mod.content.block.machine.ElectrolyticSeparatorBlock;
import dev.galacticraft.mod.content.block.machine.FuelLoaderBlock;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialFluidBucketHelper;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.FluidCanisterItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartSpec;
import dev.galacticraft.mod.content.rocket.physics.ModularFlightPhysics;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.content.rocket.physics.PropellantType;
import dev.galacticraft.mod.content.rocket.physics.RocketFlightValidator;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.util.FluidUtil;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Headless Minecraft GameTests validating Aerospace Industrial Overhaul Phase 2B:
 * direct right-click bucket/canister transfer (Survival &amp; Creative), 3 IE chemical multiblock
 * formations + proxy I/O + lossless disassembly, all 8 real propellant chemistry families with
 * bipropellant Common Bulkhead tanks &amp; Easy simplified mode, dual-line multi-fluid Fuel Loader,
 * Cryogenic Gas Plant liquefaction, Sabatier N2O4 &amp; SRB grain casting, and Refinery byproducts.
 */
public final class OverhaulPhase2BTestSuite implements FabricGameTest {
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
            PlatformSize size
    ) {
        helper.setBlock(termRel, GCBlocks.HANGAR_TERMINAL.defaultBlockState()
                .setValue(HangarTerminalBlock.FACING, Direction.SOUTH));
        HangarTerminalBlockEntity terminal = helper.getBlockEntity(termRel);
        helper.assertTrue(terminal != null, "Expected HangarTerminalBlockEntity at " + termRel);
        terminal.setPlatformType(PlatformType.VERTICAL);
        terminal.setPlatformSize(size);
        helper.assertTrue(terminal.assemblePlatform(true), "Expected formed " + size + " platform");
        return terminal;
    }

    private static ItemInteractionResult useHeldItemOnBlock(
            ServerLevel level,
            BlockPos absPos,
            ServerPlayer player,
            ItemStack stack
    ) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockState state = level.getBlockState(absPos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.NORTH, absPos, false);
        return state.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
    }

    private static void placeBlueprintStructure(
            ServerLevel level,
            ResourceLocation blueprintId,
            BlockPos masterPos,
            Direction facing
    ) {
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(blueprintId);
        for (IndustrialMultiblockBlueprint.CellRequirement cell : bp.cells()) {
            BlockPos wp = bp.toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
            Block block = cell.displayBlock(bp.category(), GCModDifficulty.NORMAL);
            BlockState state = block.defaultBlockState();
            if (state.hasProperty(IndustrialCoreBlock.FACING)) {
                state = state.setValue(IndustrialCoreBlock.FACING, facing);
            }
            level.setBlock(wp, state, Block.UPDATE_ALL);
        }
    }

    private static ServerPlayer createRealPlayer(ServerLevel level, String name, GameType mode) {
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
        player.setGameMode(mode);
        return player;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testDirectBucketInteractionSurvivalAndCreative(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer survival = createRealPlayer(level, "gc5_surv_2b", GameType.SURVIVAL);
        ServerPlayer creative = createRealPlayer(level, "gc5_crea_2b", GameType.CREATIVE);

        BlockPos refRel = new BlockPos(0, 1, 0);
        BlockPos elecRel = new BlockPos(2, 1, 0);
        BlockPos leachRel = new BlockPos(4, 1, 0);
        BlockPos fuelRel = new BlockPos(0, 1, 2);
        BlockPos cryoRel = new BlockPos(2, 1, 2);

        helper.setBlock(refRel, GCBlocks.REFINERY);
        helper.setBlock(elecRel, GCBlocks.ELECTROLYTIC_SEPARATOR);
        helper.setBlock(leachRel, GCBlocks.CHEMICAL_LEACHING_PLANT);
        helper.setBlock(fuelRel, GCBlocks.FUEL_LOADER);
        helper.setBlock(cryoRel, GCBlocks.CRYOGENIC_GAS_PLANT);

        RefineryBlockEntity refinery = helper.getBlockEntity(refRel);
        ElectrolyticSeparatorBlockEntity separator = helper.getBlockEntity(elecRel);
        ChemicalLeachingPlantBlockEntity leach = helper.getBlockEntity(leachRel);
        FuelLoaderBlockEntity fuelLoader = helper.getBlockEntity(fuelRel);
        CryogenicGasPlantBlockEntity cryo = helper.getBlockEntity(cryoRel);

        // 1. Survival: Crude Oil Bucket -> Refinery OIL_TANK (consumes oil, returns empty bucket)
        survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GCItems.CRUDE_OIL_BUCKET));
        boolean insertedOil = IndustrialFluidBucketHelper.tryInteract(
                level, helper.absolutePos(refRel), survival, InteractionHand.MAIN_HAND, refinery.fluidStorage(), () -> {});
        helper.assertTrue(insertedOil, "Direct right-click must insert Crude Oil bucket into Refinery");
        helper.assertTrue(refinery.fluidStorage().slot(RefineryBlockEntity.OIL_TANK).getAmount() == FluidConstants.BUCKET,
                "Refinery OIL_TANK must hold 1 bucket of Crude Oil");
        helper.assertTrue(survival.getMainHandItem().is(Items.BUCKET),
                "Survival player must receive empty Bucket after pouring Crude Oil");

        // 2. Survival: Extract RP-1 Fuel from Refinery FUEL_TANK into empty bucket
        refinery.fluidStorage().slot(RefineryBlockEntity.FUEL_TANK).set(GCFluids.FUEL, FluidConstants.BUCKET * 2L);
        boolean extractedFuel = IndustrialFluidBucketHelper.tryInteract(
                level, helper.absolutePos(refRel), survival, InteractionHand.MAIN_HAND, refinery.fluidStorage(), () -> {});
        helper.assertTrue(extractedFuel, "Direct right-click must extract RP-1 Fuel from Refinery into empty bucket");
        helper.assertTrue(refinery.fluidStorage().slot(RefineryBlockEntity.FUEL_TANK).getAmount() == FluidConstants.BUCKET,
                "Refinery FUEL_TANK must decrease by exactly 1 bucket");
        helper.assertTrue(survival.getMainHandItem().is(GCItems.FUEL_BUCKET),
                "Survival player must receive FUEL_BUCKET after extracting from Refinery");

        // 3. Creative: Water Bucket -> Electrolytic Separator WATER_INPUT_TANK (keeps filled Water Bucket!)
        creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        boolean creativeWater = IndustrialFluidBucketHelper.tryInteract(
                level, helper.absolutePos(elecRel), creative, InteractionHand.MAIN_HAND, separator.fluidStorage(), () -> {});
        helper.assertTrue(creativeWater, "Creative player must be able to fill Electrolytic Separator directly");
        helper.assertTrue(separator.fluidStorage().slot(ElectrolyticSeparatorBlockEntity.WATER_INPUT_TANK).getAmount() == FluidConstants.BUCKET,
                "Electrolytic Separator WATER_INPUT_TANK must hold 1 bucket of Water");
        helper.assertTrue(creative.getMainHandItem().is(Items.WATER_BUCKET),
                "Creative player must retain Water Bucket after filling machine");

        // 4. Phase 2A Machine (Chemical Leaching Plant): Sulfuric Acid bucket direct pour
        survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GCItems.SULFURIC_ACID_BUCKET));
        boolean insertedAcid = IndustrialFluidBucketHelper.tryInteract(
                level, helper.absolutePos(leachRel), survival, InteractionHand.MAIN_HAND, leach.fluidStorage(), () -> {});
        helper.assertTrue(insertedAcid, "Direct right-click must insert Sulfuric Acid into Phase 2A Chemical Leaching Plant");
        helper.assertTrue(leach.fluidStorage().slot(ChemicalLeachingPlantBlockEntity.ACID_TANK).getAmount() == FluidConstants.BUCKET,
                "Chemical Leaching Plant ACID_TANK must hold 1 bucket of Sulfuric Acid");

        // 5. Multi-Fluid Dual-Line Fuel Loader: LCH4 -> FUEL_TANK & LOX -> OXIDIZER_TANK via direct buckets
        survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GCItems.LIQUID_METHANE_BUCKET));
        boolean loadedCh4 = IndustrialFluidBucketHelper.tryInteract(
                level, helper.absolutePos(fuelRel), survival, InteractionHand.MAIN_HAND, fuelLoader.fluidStorage(), () -> {});
        helper.assertTrue(loadedCh4, "Fuel Loader must accept Liquid Methane into FUEL_TANK via bucket");
        helper.assertTrue(fuelLoader.fluidStorage().slot(FuelLoaderBlockEntity.FUEL_TANK).getResource() == GCFluids.LIQUID_METHANE,
                "Fuel Loader FUEL_TANK must store LIQUID_METHANE");

        survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GCItems.LIQUID_OXYGEN_BUCKET));
        boolean loadedLox = IndustrialFluidBucketHelper.tryInteract(
                level, helper.absolutePos(fuelRel), survival, InteractionHand.MAIN_HAND, fuelLoader.fluidStorage(), () -> {});
        helper.assertTrue(loadedLox, "Fuel Loader must accept Liquid Oxygen into OXIDIZER_TANK via bucket");
        helper.assertTrue(fuelLoader.fluidStorage().slot(FuelLoaderBlockEntity.OXIDIZER_TANK).getResource() == GCFluids.LIQUID_OXYGEN,
                "Fuel Loader OXIDIZER_TANK must store LIQUID_OXYGEN");

        // 6. Cryogenic Gas Plant: Gas Canister (Oxygen) direct right-click transfer into GAS_INPUT_TANK
        survival.setItemInHand(InteractionHand.MAIN_HAND, FluidCanisterItem.getFilledCanister(GCItems.FLUID_CANISTER, Gases.OXYGEN));
        boolean loadedGas = IndustrialFluidBucketHelper.tryInteract(
                level, helper.absolutePos(cryoRel), survival, InteractionHand.MAIN_HAND, cryo.fluidStorage(), () -> {});
        helper.assertTrue(loadedGas, "Cryogenic Gas Plant must accept Oxygen gas canister via direct right-click");
        helper.assertTrue(cryo.fluidStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_TANK).getResource() == Gases.OXYGEN,
                "Cryogenic Gas Plant GAS_INPUT_TANK must hold OXYGEN");

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 240)
    public void testChemicalMultiblockFormationAndProxyIo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos refMaster = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos cryoMaster = helper.absolutePos(new BlockPos(5, 1, 1));
        BlockPos sabMaster = helper.absolutePos(new BlockPos(2, 1, 5));

        placeBlueprintStructure(level, IndustrialMultiblockRegistry.REFINERY_ID, refMaster, Direction.NORTH);
        placeBlueprintStructure(level, IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID, cryoMaster, Direction.NORTH);
        placeBlueprintStructure(level, IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID, sabMaster, Direction.NORTH);

        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, refMaster, null),
                "2x3x2 Distillation Refinery must form cleanly under CHEMISTRY_CORE");
        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, cryoMaster, null),
                "3x2x2 Cryogenic Gas Plant must form cleanly under CHEMISTRY_CORE without blueprint collision");
        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, sabMaster, null),
                "3x2x2 Sabatier Chemical Reactor must form cleanly under CHEMISTRY_CORE without blueprint collision");

        helper.assertTrue(level.getBlockState(refMaster).is(GCBlocks.REFINERY), "Refinery master must become GCBlocks.REFINERY");
        helper.assertTrue(level.getBlockState(cryoMaster).is(GCBlocks.CRYOGENIC_GAS_PLANT), "Cryo master must become GCBlocks.CRYOGENIC_GAS_PLANT");
        helper.assertTrue(level.getBlockState(sabMaster).is(GCBlocks.SABATIER_CHEMICAL_REACTOR), "Sabatier master must become GCBlocks.SABATIER_CHEMICAL_REACTOR");

        IndustrialMultiblockBlueprint refBp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.REFINERY_ID);
        IndustrialMultiblockBlueprint cryoBp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID);
        IndustrialMultiblockBlueprint sabBp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID);

        BlockPos refFluidIn = refBp.toWorldPos(refMaster, Direction.NORTH, 0, 0, 0);
        BlockPos cryoEnergy = cryoBp.toWorldPos(cryoMaster, Direction.NORTH, 0, 0, 1);
        BlockPos sabItemOut = sabBp.toWorldPos(sabMaster, Direction.NORTH, 2, 0, 1);

        helper.assertTrue(refMaster.equals(MultiblockLinkManager.getMasterPos(level, refFluidIn)),
                "Refinery proxy port must link to masterPos");

        helper.runAtTickTime(AbstractIndustrialMultiblockBlockEntity.ASSEMBLY_DURATION_TICKS + 6, () -> {
            helper.assertFalse(level.getBlockState(refMaster).getValue(AbstractIndustrialMultiblockBlock.ASSEMBLING),
                    "Refinery assembly must complete after 80 ticks");
            helper.assertFalse(level.getBlockState(cryoMaster).getValue(AbstractIndustrialMultiblockBlock.ASSEMBLING),
                    "Cryogenic Gas Plant assembly must complete after 80 ticks");
            helper.assertFalse(level.getBlockState(sabMaster).getValue(AbstractIndustrialMultiblockBlock.ASSEMBLING),
                    "Sabatier Reactor assembly must complete after 80 ticks");

            helper.assertTrue(FluidStorage.SIDED.find(level, refFluidIn, Direction.WEST) != null,
                    "Formed Refinery fluid port must expose FluidStorage.SIDED");
            helper.assertTrue(EnergyStorage.SIDED.find(level, cryoEnergy, Direction.WEST) != null,
                    "Formed Cryogenic Gas Plant energy port must expose EnergyStorage.SIDED");
            helper.assertTrue(ItemStorage.SIDED.find(level, sabItemOut, Direction.EAST) != null,
                    "Formed Sabatier Reactor item output port must expose ItemStorage.SIDED");

            // Lossless disassembly restores original CHEMISTRY_CORE
            if (level.getBlockEntity(refMaster) instanceof RefineryBlockEntity refBe) {
                refBe.disassemble(refFluidIn, false);
                helper.assertTrue(level.getBlockState(refMaster).is(GCBlocks.CHEMISTRY_CORE),
                        "Lossless disassembly must restore original CHEMISTRY_CORE at masterPos");
            } else {
                helper.fail("Expected RefineryBlockEntity at refMaster");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void testRealBipropellantCommonBulkheadAndEasyMode(GameTestHelper helper) {
        // 1. Validate all 8 propellant families & Isp variations
        helper.assertTrue(PropellantType.values().length == 8, "Expected all 8 propellant families");
        helper.assertTrue(PropellantType.FUSION_D_HE3.requiresOxidizer()
                        && PropellantType.FUSION_D_HE3.acceptsFuelFluid(Gases.DEUTERIUM)
                        && PropellantType.FUSION_D_HE3.acceptsOxidizerFluid(Gases.HELIUM_3),
                "FUSION_D_HE3 must require D2 fuel + He-3 co-reactant");
        helper.assertTrue(PropellantType.MONOPROPELLANT.effectiveIspSeconds(GCFluids.MONOPROPELLANT, GCFluids.LIQUID_N2O4)
                        > PropellantType.MONOPROPELLANT.effectiveIspSeconds(GCFluids.MONOPROPELLANT, null),
                "Hypergolic N2H4 + N2O4 must raise Isp over standalone N2H4");
        helper.assertTrue(PropellantType.NERVA.effectiveIspSeconds(GCFluids.LIQUID_HYDROGEN, null)
                        > PropellantType.NERVA.effectiveIspSeconds(GCFluids.LIQUID_METHANE, null)
                        && PropellantType.NERVA.effectiveIspSeconds(GCFluids.LIQUID_METHANE, null)
                        > PropellantType.NERVA.effectiveIspSeconds(Fluids.WATER, null),
                "NERVA Isp must rank LH2 > LCH4 > Water");
        helper.assertTrue(PropellantType.XENON_ELECTRIC.effectiveIspSeconds(GCFluids.LIQUID_XENON, null)
                        > PropellantType.XENON_ELECTRIC.effectiveIspSeconds(GCFluids.LIQUID_KRYPTON, null)
                        && PropellantType.XENON_ELECTRIC.effectiveIspSeconds(GCFluids.LIQUID_KRYPTON, null)
                        > PropellantType.XENON_ELECTRIC.effectiveIspSeconds(GCFluids.LIQUID_ARGON, null),
                "Electric thruster Isp must rank Xe > Kr > Ar");

        // 2. Construct a Methalox Common Bulkhead single-stage graph with fuel loaded but 0 oxidizer
        RocketPartSpec raptorSpec = RocketPartCatalog.getInstance().getPart("engine_raptor_1x1_1b");
        RocketPartSpec tankSpec = RocketPartCatalog.getInstance().getPart("tank_methalox_bulkhead");
        RocketPartSpec capSpec = RocketPartCatalog.getInstance().getPart("capsule_vostok_1x1_1b");
        RocketPartConfig engineCfg = raptorSpec != null ? raptorSpec.toConfig(RocketLivery.WHITE)
                : RocketPartCatalog.getInstance().defaultConfigFor(RocketPartCategory.ENGINE);
        RocketPartConfig tankCfg = tankSpec != null ? tankSpec.toConfig(RocketLivery.WHITE)
                : RocketPartCatalog.getInstance().defaultConfigFor(RocketPartCategory.TANK);
        RocketPartConfig capCfg = capSpec != null ? capSpec.toConfig(RocketLivery.WHITE)
                : RocketPartCatalog.getInstance().defaultConfigFor(RocketPartCategory.COMMAND);

        List<MountedPartNode> parts = List.of(
                new MountedPartNode(new BlockPos(0, 0, 0), engineCfg,
                        RocketPartStats.builder().dryWeight(800).thrust(1200).build(),
                        PartIntegrity.pristine(), Optional.empty(), 0, false),
                new MountedPartNode(new BlockPos(0, 1, 0), tankCfg,
                        RocketPartStats.builder().dryWeight(600).fuelBuckets(12).build(),
                        PartIntegrity.pristine(), Optional.empty(), 0, false),
                new MountedPartNode(new BlockPos(0, 2, 0), capCfg,
                        RocketPartStats.builder().dryWeight(500).build(),
                        PartIntegrity.pristine(), Optional.empty(), 0, false)
        );
        long fuelCap = FluidConstants.BUCKET * 4L;
        long oxCap = FluidConstants.BUCKET * 8L;

        RocketStageNode dryOxStage = new RocketStageNode(
                0, Optional.empty(), false, "methalox",
                fuelCap, fuelCap, oxCap, 0L, true,
                parts, List.of(), false
        );
        RocketAssemblyGraph dryOxGraph = new RocketAssemblyGraph(
                List.of(dryOxStage),
                List.of(new RocketAssemblyGraph.LocalSeatOffset(0.0, 2.5, 0.0, capCfg.modelId())),
                3, 0.5, false, false, false
        );

        PlanetaryEnvironment earth = PlanetaryEnvironment.EARTH;
        PlanetaryEnvironment moon = PlanetaryEnvironment.MOON;

        // NORMAL difficulty: 0 oxidizer -> MUST flag MISSING_OXIDIZER and currentDeltaV == 0
        var normalDry = RocketFlightValidator.evaluateGraph(dryOxGraph, earth, moon, Double.POSITIVE_INFINITY, 0L, GCModDifficulty.NORMAL);
        boolean hasMissingOx = normalDry.summary().hazards().stream()
                .anyMatch(h -> h.code() == RocketFlightValidator.HazardCode.MISSING_OXIDIZER);
        helper.assertTrue(hasMissingOx, "NORMAL mode must emit MISSING_OXIDIZER when Methalox rocket has 0 LOX");
        helper.assertTrue(normalDry.summary().currentDeltaV() <= 0.001,
                "NORMAL mode must compute 0 currentDeltaV when oxidizer is empty, got " + normalDry.summary().currentDeltaV());

        // EASY difficulty: simplified single-fluid bypass -> NO MISSING_OXIDIZER and positive delta-V
        var easyDry = RocketFlightValidator.evaluateGraph(dryOxGraph, earth, moon, Double.POSITIVE_INFINITY, 0L, GCModDifficulty.EASY);
        boolean easyHasMissingOx = easyDry.summary().hazards().stream()
                .anyMatch(h -> h.code() == RocketFlightValidator.HazardCode.MISSING_OXIDIZER);
        helper.assertFalse(easyHasMissingOx, "EASY simplified mode must NOT emit MISSING_OXIDIZER");
        helper.assertTrue(easyDry.summary().currentDeltaV() > 100.0,
                "EASY simplified mode must still compute positive delta-V from fuel alone");

        // NORMAL difficulty with BOTH Fuel + LOX loaded -> positive delta-V and zero MISSING_OXIDIZER
        RocketStageNode fueledStage = new RocketStageNode(
                0, Optional.empty(), false, "methalox",
                fuelCap, fuelCap, oxCap, oxCap, true,
                parts, List.of(), false
        );
        RocketAssemblyGraph fueledGraph = new RocketAssemblyGraph(
                List.of(fueledStage),
                List.of(new RocketAssemblyGraph.LocalSeatOffset(0.0, 2.5, 0.0, capCfg.modelId())),
                3, 0.5, false, false, false
        );
        var normalFull = RocketFlightValidator.evaluateGraph(fueledGraph, earth, moon, Double.POSITIVE_INFINITY, 0L, GCModDifficulty.NORMAL);
        boolean fullHasMissingOx = normalFull.summary().hazards().stream()
                .anyMatch(h -> h.code() == RocketFlightValidator.HazardCode.MISSING_OXIDIZER);
        helper.assertFalse(fullHasMissingOx, "Fully fueled Methalox+LOX rocket must not report MISSING_OXIDIZER");
        helper.assertTrue(normalFull.summary().currentDeltaV() > 100.0,
                "Fully fueled Methalox+LOX rocket must yield positive delta-V");

        // 3. ModularFlightPhysics: enforceBipropellant drains both chambers & cuts thrust when oxidizer runs dry
        var burnRes = ModularFlightPhysics.stepStagePropulsion(fueledStage, 1.0, 1.0, false, 1.0, true);
        helper.assertTrue(burnRes.totalThrustKn() > 0.0, "Fueled bipropellant stage must deliver thrust");
        helper.assertTrue(burnRes.updatedStage().currentFuelDroplets() < fuelCap,
                "Bipropellant burn must consume fuel droplets");
        helper.assertTrue(burnRes.updatedStage().currentOxidizerDroplets() < oxCap,
                "Bipropellant burn must consume oxidizer droplets simultaneously");

        var dryRes = ModularFlightPhysics.stepStagePropulsion(dryOxStage, 1.0, 1.0, false, 1.0, true);
        helper.assertTrue(dryRes.totalThrustKn() == 0.0,
                "Bipropellant burn with 0 oxidizer must deliver 0 thrust under enforceBipropellant=true");

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 220)
    public void testCryoLiquefactionSabatierN2O4SrbAndRefineryByproducts(GameTestHelper helper) {
        // 1. CryogenicGasPlant Mode 1 liquefaction mapping & runtime execution (O2 -> LOX)
        helper.assertTrue(CryogenicGasPlantBlockEntity.resolveLiquefactionOutput(Gases.OXYGEN) == GCFluids.LIQUID_OXYGEN, "O2 -> LOX");
        helper.assertTrue(CryogenicGasPlantBlockEntity.resolveLiquefactionOutput(Gases.NITROGEN) == GCFluids.LIQUID_NITROGEN, "N2 -> LN2");
        helper.assertTrue(CryogenicGasPlantBlockEntity.resolveLiquefactionOutput(Gases.HELIUM) == GCFluids.LIQUID_HELIUM, "He -> LHe");
        helper.assertTrue(CryogenicGasPlantBlockEntity.resolveLiquefactionOutput(Gases.ARGON) == GCFluids.LIQUID_ARGON, "Ar -> LAr");
        helper.assertTrue(CryogenicGasPlantBlockEntity.resolveLiquefactionOutput(Gases.KRYPTON) == GCFluids.LIQUID_KRYPTON, "Kr -> LKr");
        helper.assertTrue(CryogenicGasPlantBlockEntity.resolveLiquefactionOutput(Gases.XENON) == GCFluids.LIQUID_XENON, "Xe -> LXe");
        helper.assertTrue(CryogenicGasPlantBlockEntity.resolveLiquefactionOutput(Gases.NITROGEN_DIOXIDE) == GCFluids.LIQUID_N2O4, "NO2 -> N2O4");

        BlockPos cryoPos = new BlockPos(0, 1, 0);
        BlockPos sabN2o4Pos = new BlockPos(2, 1, 0);
        BlockPos sabSrbPos = new BlockPos(4, 1, 0);
        BlockPos refPos = new BlockPos(0, 1, 2);
        BlockPos elecGasPos = new BlockPos(2, 1, 2);

        helper.setBlock(cryoPos, GCBlocks.CRYOGENIC_GAS_PLANT);
        helper.setBlock(sabN2o4Pos, GCBlocks.SABATIER_CHEMICAL_REACTOR);
        helper.setBlock(sabSrbPos, GCBlocks.SABATIER_CHEMICAL_REACTOR);
        helper.setBlock(refPos, GCBlocks.REFINERY);
        helper.setBlock(elecGasPos, GCBlocks.ELECTROLYTIC_SEPARATOR);

        // Cryo Mode 1: liquefy O2 -> LOX
        CryogenicGasPlantBlockEntity cryo = helper.getBlockEntity(cryoPos);
        cryo.setOperatingMode(CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS);
        cryo.energyStorage().setEnergy(50_000L);
        cryo.fluidStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_TANK).set(Gases.OXYGEN, FluidConstants.BUCKET);

        // Sabatier N2 + O2 -> N2O4
        SabatierChemicalReactorBlockEntity sabN2o4 = helper.getBlockEntity(sabN2o4Pos);
        sabN2o4.energyStorage().setEnergy(50_000L);
        sabN2o4.setTemperatureC(400);
        sabN2o4.itemStorage().slot(SabatierChemicalReactorBlockEntity.CATALYST_SLOT).set(GCItems.PALLADIUM_INGOT, 1);
        sabN2o4.fluidStorage().slot(SabatierChemicalReactorBlockEntity.REAGENT_A_TANK).set(Gases.NITROGEN, FluidConstants.BUCKET);
        sabN2o4.fluidStorage().slot(SabatierChemicalReactorBlockEntity.REAGENT_B_TANK).set(Gases.OXYGEN, FluidConstants.BUCKET);

        // Sabatier SRB Propellant Grain casting (Sulfur + LOX -> SRB_PROPELLANT_GRAIN)
        SabatierChemicalReactorBlockEntity sabSrb = helper.getBlockEntity(sabSrbPos);
        sabSrb.energyStorage().setEnergy(50_000L);
        sabSrb.setTemperatureC(300);
        sabSrb.itemStorage().slot(SabatierChemicalReactorBlockEntity.CATALYST_SLOT).set(GCItems.NIOBIUM_INGOT, 1);
        sabSrb.itemStorage().slot(SabatierChemicalReactorBlockEntity.SOLID_REAGENT_SLOT).set(GCItems.SULFUR, 2);
        sabSrb.fluidStorage().slot(SabatierChemicalReactorBlockEntity.REAGENT_A_TANK).set(GCFluids.LIQUID_OXYGEN, FluidConstants.BUCKET);

        // Refinery: distill > 1 bucket oil -> RP-1 + Sulfur byproduct
        RefineryBlockEntity ref = helper.getBlockEntity(refPos);
        ref.energyStorage().setEnergy(50_000L);
        ref.fluidStorage().slot(RefineryBlockEntity.OIL_TANK).set(GCFluids.CRUDE_OIL, FluidConstants.BUCKET * 2L);

        // Electrolytic Separator in GAS phase mode -> produces Gases.HYDROGEN + Gases.OXYGEN
        ElectrolyticSeparatorBlockEntity elec = helper.getBlockEntity(elecGasPos);
        elec.handleIndustrialControl(createRealPlayer(helper.getLevel(), "gc5_ctrl_2b", GameType.CREATIVE),
                dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0);
        elec.energyStorage().setEnergy(50_000L);
        elec.fluidStorage().slot(ElectrolyticSeparatorBlockEntity.WATER_INPUT_TANK).set(Fluids.WATER, FluidConstants.BUCKET);

        helper.runAfterDelay(130, () -> {
            var loxOut = cryo.fluidStorage().slot(CryogenicGasPlantBlockEntity.OUTPUT_TANK_0);
            helper.assertTrue(loxOut.getResource() == GCFluids.LIQUID_OXYGEN && loxOut.getAmount() >= 100L * FluidUtil.MILLIBUCKET,
                    "Cryogenic Gas Plant Mode 1 must liquefy O2 into LIQUID_OXYGEN, got " + loxOut.getResource() + " amt=" + loxOut.getAmount());

            var n2o4Out = sabN2o4.fluidStorage().slot(SabatierChemicalReactorBlockEntity.PRODUCT_A_TANK);
            helper.assertTrue(n2o4Out.getResource() == GCFluids.LIQUID_N2O4 && !n2o4Out.isEmpty(),
                    "Sabatier Reactor must synthesize LIQUID_N2O4 from N2 + O2, got " + n2o4Out.getResource());

            var srbOut = sabSrb.itemStorage().slot(SabatierChemicalReactorBlockEntity.SOLID_PRODUCT_SLOT);
            helper.assertTrue(srbOut.getResource() == GCItems.SRB_PROPELLANT_GRAIN && srbOut.getAmount() >= 1L,
                    "Sabatier Reactor must cast SRB_PROPELLANT_GRAIN from Sulfur + LOX, got " + srbOut.getResource());

            var refFuel = ref.fluidStorage().slot(RefineryBlockEntity.FUEL_TANK);
            var refByprod = ref.itemStorage().slot(RefineryBlockEntity.BYPRODUCT_OUTPUT_SLOT);
            helper.assertTrue(refFuel.getResource() == GCFluids.FUEL && refFuel.getAmount() >= FluidConstants.BUCKET,
                    "Refinery must distill >= 1000 mB RP-1 Fuel, got " + refFuel.getAmount());
            helper.assertTrue(refByprod.getResource() == GCItems.SULFUR && refByprod.getAmount() >= 1L,
                    "Refinery must produce SULFUR byproduct after distilling 1000 mB Crude Oil, got " + refByprod.getResource());

            var gasH2 = elec.fluidStorage().slot(ElectrolyticSeparatorBlockEntity.HYDROGEN_OUTPUT_TANK);
            var gasO2 = elec.fluidStorage().slot(ElectrolyticSeparatorBlockEntity.OXYGEN_OUTPUT_TANK);
            helper.assertTrue(gasH2.getResource() == Gases.HYDROGEN && !gasH2.isEmpty(),
                    "Electrolytic Separator in GAS phase mode must emit Gases.HYDROGEN, got " + gasH2.getResource());
            helper.assertTrue(gasO2.getResource() == Gases.OXYGEN && !gasO2.isEmpty(),
                    "Electrolytic Separator in GAS phase mode must emit Gases.OXYGEN, got " + gasO2.getResource());

            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void testDirectBucketBlockUseItemOnProxiesAndAllFluidMachines(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer survival = createRealPlayer(level, "gc5_surv_proxy_2b", GameType.SURVIVAL);

        // 1. Formed Refinery proxy block right-click (insert Crude Oil + extract RP-1 Fuel)
        BlockPos refMaster = helper.absolutePos(new BlockPos(1, 2, 1));
        placeBlueprintStructure(level, IndustrialMultiblockRegistry.REFINERY_ID, refMaster, Direction.NORTH);
        helper.assertTrue(IndustrialMultiblockRegistry.tryForm(level, refMaster, null),
                "Refinery must form before proxy bucket interaction test");
        IndustrialMultiblockBlueprint refBp = IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.REFINERY_ID);
        BlockPos refProxy = refBp.toWorldPos(refMaster, Direction.NORTH, 0, 0, 0);
        helper.assertTrue(level.getBlockState(refProxy).is(GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY),
                "Expected INDUSTRIAL_MULTIBLOCK_PROXY at Refinery port cell");

        // 2. 2x1x1 Electrolytic Separator: place FOOT + HEAD and right-click HEAD with Water Bucket
        BlockPos elecFootAbs = helper.absolutePos(new BlockPos(4, 1, 1));
        BlockState elecFootState = GCBlocks.ELECTROLYTIC_SEPARATOR.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(ElectrolyticSeparatorBlock.PART, BedPart.FOOT);
        level.setBlock(elecFootAbs, elecFootState, Block.UPDATE_ALL);
        GCBlocks.ELECTROLYTIC_SEPARATOR.setPlacedBy(level, elecFootAbs, elecFootState, survival, ItemStack.EMPTY);
        BlockPos elecHeadAbs = elecFootAbs.relative(Direction.NORTH.getClockWise());
        helper.assertTrue(level.getBlockState(elecHeadAbs).is(GCBlocks.ELECTROLYTIC_SEPARATOR)
                        && level.getBlockState(elecHeadAbs).getValue(ElectrolyticSeparatorBlock.PART) == BedPart.HEAD,
                "Expected ElectrolyticSeparator HEAD cell adjacent to FOOT");

        ItemInteractionResult elecHeadRes = useHeldItemOnBlock(level, elecHeadAbs, survival, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(elecHeadRes.consumesAction(), "Right-clicking ElectrolyticSeparator HEAD with Water Bucket must succeed");
        ElectrolyticSeparatorBlockEntity elecBe = (ElectrolyticSeparatorBlockEntity) level.getBlockEntity(elecFootAbs);
        helper.assertTrue(elecBe != null
                        && elecBe.fluidStorage().slot(ElectrolyticSeparatorBlockEntity.WATER_INPUT_TANK).getAmount() == FluidConstants.BUCKET,
                "ElectrolyticSeparator FOOT BE must receive 1B Water from HEAD right-click");
        helper.assertTrue(survival.getMainHandItem().is(Items.BUCKET),
                "Survival player must receive empty Bucket after pouring into ElectrolyticSeparator HEAD");

        // 3. Phase 2A Composite Autoclave: right-click master block with Water Bucket
        BlockPos autoAbs = helper.absolutePos(new BlockPos(1, 1, 4));
        level.setBlock(autoAbs, GCBlocks.COMPOSITE_AUTOCLAVE.defaultBlockState(), Block.UPDATE_ALL);
        ItemInteractionResult autoRes = useHeldItemOnBlock(level, autoAbs, survival, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(autoRes.consumesAction(), "Right-clicking Composite Autoclave with Water Bucket must succeed");
        CompositeAutoclaveBlockEntity autoBe = (CompositeAutoclaveBlockEntity) level.getBlockEntity(autoAbs);
        helper.assertTrue(autoBe != null
                        && autoBe.fluidStorage().slot(CompositeAutoclaveBlockEntity.CATALYST_TANK).getAmount() == FluidConstants.BUCKET,
                "Composite Autoclave CATALYST_TANK must receive 1B Water via direct block useItemOn");

        // 4. Phase 2A Regolith Thermal Desorber: extract SOLAR_VOLATILE_GAS via empty FluidCanister right-click
        BlockPos desorbAbs = helper.absolutePos(new BlockPos(3, 1, 4));
        level.setBlock(desorbAbs, GCBlocks.REGOLITH_THERMAL_DESORBER.defaultBlockState(), Block.UPDATE_ALL);
        RegolithThermalDesorberBlockEntity desorbBe = (RegolithThermalDesorberBlockEntity) level.getBlockEntity(desorbAbs);
        helper.assertTrue(desorbBe != null, "Expected RegolithThermalDesorberBlockEntity");
        desorbBe.fluidStorage().slot(RegolithThermalDesorberBlockEntity.GAS_TANK).set(Gases.SOLAR_VOLATILE_GAS, FluidConstants.BUCKET);
        ItemInteractionResult desorbRes = useHeldItemOnBlock(level, desorbAbs, survival, new ItemStack(GCItems.FLUID_CANISTER));
        helper.assertTrue(desorbRes.consumesAction(), "Right-clicking Regolith Thermal Desorber with empty FluidCanister must extract gas");
        helper.assertTrue(desorbBe.fluidStorage().slot(RegolithThermalDesorberBlockEntity.GAS_TANK).isEmpty(),
                "Regolith Thermal Desorber output tank must be drained by direct canister right-click");

        // 5. FuelLoader upper MachinePartBlock (1x2 top block): right-click upper cell with LOX bucket
        BlockPos flBaseAbs = helper.absolutePos(new BlockPos(5, 1, 4));
        BlockState flState = GCBlocks.FUEL_LOADER.defaultBlockState();
        level.setBlock(flBaseAbs, flState, Block.UPDATE_ALL);
        ((FuelLoaderBlock) GCBlocks.FUEL_LOADER).onMultiBlockPlaced(level, flBaseAbs, flState);
        BlockPos flTopAbs = flBaseAbs.above();
        helper.assertTrue(level.getBlockState(flTopAbs).is(GCBlocks.MACHINE_PART),
                "Expected MachinePartBlock on upper half of FuelLoader");
        ItemInteractionResult flTopRes = useHeldItemOnBlock(level, flTopAbs, survival, new ItemStack(GCItems.LIQUID_OXYGEN_BUCKET));
        helper.assertTrue(flTopRes.consumesAction(), "Right-clicking FuelLoader upper MachinePartBlock with LOX bucket must succeed");
        FuelLoaderBlockEntity flBe = (FuelLoaderBlockEntity) level.getBlockEntity(flBaseAbs);
        helper.assertTrue(flBe != null
                        && flBe.fluidStorage().slot(FuelLoaderBlockEntity.OXIDIZER_TANK).getResource() == GCFluids.LIQUID_OXYGEN
                        && flBe.fluidStorage().slot(FuelLoaderBlockEntity.OXIDIZER_TANK).getAmount() == FluidConstants.BUCKET,
                "FuelLoader OXIDIZER_TANK must hold 1B LOX poured via upper MachinePartBlock");

        // Wait for Refinery assembly to finish, then test direct bucket right-click on Refinery PROXY block
        helper.runAtTickTime(AbstractIndustrialMultiblockBlockEntity.ASSEMBLY_DURATION_TICKS + 4, () -> {
            RefineryBlockEntity refBe = (RefineryBlockEntity) level.getBlockEntity(refMaster);
            helper.assertTrue(refBe != null && !refBe.isAssembling(), "Refinery must finish assembling");

            ItemInteractionResult pourProxy = useHeldItemOnBlock(level, refProxy, survival, new ItemStack(GCItems.CRUDE_OIL_BUCKET));
            helper.assertTrue(pourProxy.consumesAction(), "Right-clicking Refinery proxy with Crude Oil Bucket must succeed");
            helper.assertTrue(refBe.fluidStorage().slot(RefineryBlockEntity.OIL_TANK).getAmount() == FluidConstants.BUCKET,
                    "Refinery OIL_TANK must hold 1B Crude Oil from proxy right-click");
            helper.assertTrue(survival.getMainHandItem().is(Items.BUCKET),
                    "Survival player must receive empty Bucket after pouring into Refinery proxy");

            refBe.fluidStorage().slot(RefineryBlockEntity.FUEL_TANK).set(GCFluids.FUEL, FluidConstants.BUCKET);
            ItemInteractionResult drainProxy = useHeldItemOnBlock(level, refProxy, survival, new ItemStack(Items.BUCKET));
            helper.assertTrue(drainProxy.consumesAction(), "Right-clicking Refinery proxy with empty Bucket must extract RP-1");
            helper.assertTrue(refBe.fluidStorage().slot(RefineryBlockEntity.FUEL_TANK).isEmpty(),
                    "Refinery FUEL_TANK must empty after proxy bucket extraction");
            helper.assertTrue(survival.getMainHandItem().is(GCItems.FUEL_BUCKET),
                    "Survival player must hold FUEL_BUCKET after extracting from Refinery proxy");

            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 180)
    public void testRefineryPolymerByproductMode(GameTestHelper helper) {
        BlockPos refPos = new BlockPos(1, 1, 1);
        helper.setBlock(refPos, GCBlocks.REFINERY);
        RefineryBlockEntity ref = helper.getBlockEntity(refPos);
        helper.assertTrue(ref != null, "Expected RefineryBlockEntity");

        ServerPlayer operator = createRealPlayer(helper.getLevel(), "gc5_ref_poly", GameType.CREATIVE);
        ref.handleIndustrialControl(operator, IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0);
        helper.assertTrue(ref.getByproductMode() == RefineryBlockEntity.BYPRODUCT_POLYMER,
                "Cycling Refinery mode A must switch to BYPRODUCT_POLYMER");

        ref.energyStorage().setEnergy(50_000L);
        ref.fluidStorage().slot(RefineryBlockEntity.OIL_TANK).set(GCFluids.CRUDE_OIL, FluidConstants.BUCKET * 2L);

        helper.runAfterDelay(130, () -> {
            var bySlot = ref.itemStorage().slot(RefineryBlockEntity.BYPRODUCT_OUTPUT_SLOT);
            var fuelSlot = ref.fluidStorage().slot(RefineryBlockEntity.FUEL_TANK);
            helper.assertTrue(fuelSlot.getResource() == GCFluids.FUEL && fuelSlot.getAmount() >= FluidConstants.BUCKET,
                    "Refinery in POLYMER mode must still distill >= 1B RP-1 Fuel");
            helper.assertTrue(bySlot.getResource() == GCItems.POLYMER_RESIN && bySlot.getAmount() >= 1L,
                    "Refinery in POLYMER mode must output POLYMER_RESIN, got " + bySlot.getResource());
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "phase2bPad", timeoutTicks = 220)
    public void testMultiFluidFuelLoaderPerStageSubcooling2KAndTransporterOxidizers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HangarTerminalBlockEntity terminal = createFormedTerminal(helper, new BlockPos(8, 1, 14), PlatformSize.SIZE_5X5);

        // 2-stage bipropellant rocket: Stage 0 Methalox Common Bulkhead (5x5) -> decoupler -> Stage 1 Hydrolox Cryo (3x3)
        terminal.getRocketSlots().setItem(0, partStack("engine_raptor_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(1, partStack("tank_methalox_bulkhead_5x5_1b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(2, partStack("decoupler_inline_3x3_1b", RocketPartCategory.UTILITY));
        terminal.getRocketSlots().setItem(3, partStack("engine_centaur_rl10_3x3_2b", RocketPartCategory.ENGINE));
        terminal.getRocketSlots().setItem(4, partStack("tank_lox_cryo_3x3_2b", RocketPartCategory.TANK));
        terminal.getRocketSlots().setItem(5, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
        helper.assertTrue(terminal.buildRocketFromSlots(), "2-stage Methalox/Hydrolox rocket must assemble");
        RocketStageNode s0Node = terminal.getAssemblyGraph().stages().get(0);
        RocketStageNode s1Node = terminal.getAssemblyGraph().stages().get(1);
        long s0FuelCap = s0Node.fuelCapacityDroplets();
        long s0OxCap = s0Node.oxidizerCapacityDroplets();
        long s1OxCap = s1Node.oxidizerCapacityDroplets();
        helper.assertTrue(s0FuelCap > 0L && s0OxCap > 0L && s1OxCap > 0L,
                "Both Common Bulkhead stages must expose positive fuel & oxidizer capacities");

        // Place FuelLoader outside the formed platform right in front of the terminal (SOUTH) with LCH4 + LOX loaded
        BlockPos loaderAbs = terminal.getBlockPos().south(1);
        level.setBlock(loaderAbs, GCBlocks.FUEL_LOADER.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(terminal.isFormed() && terminal.isRocketAssembled(),
                "Placing FuelLoader outside the platform perimeter must not disturb formed pad or rocket");
        FuelLoaderBlockEntity loader = (FuelLoaderBlockEntity) level.getBlockEntity(loaderAbs);
        helper.assertTrue(loader != null, "Expected FuelLoaderBlockEntity near pad");
        loader.fluidStorage().slot(FuelLoaderBlockEntity.FUEL_TANK).set(GCFluids.LIQUID_METHANE, s0FuelCap + FluidConstants.BUCKET);
        loader.fluidStorage().slot(FuelLoaderBlockEntity.OXIDIZER_TANK).set(GCFluids.LIQUID_OXYGEN, s1OxCap + s0OxCap + FluidConstants.BUCKET);

        // 1. Per-stage targeting: lock to Stage 1 -> LOX routes strictly to Stage 1, LCH4 rejected by Hydrolox Stage 1
        terminal.setTargetFuelStageIndex(1);
        long movedStage1 = terminal.autoFuelFromAdjacentLoaders();
        helper.assertTrue(movedStage1 == s1OxCap,
                "Targeted Stage 1 auto-fuel must fill Stage 1 LOX chamber (" + s1OxCap + "), got " + movedStage1);
        helper.assertTrue(terminal.getStageOxidizerDroplets(1) == s1OxCap,
                "Stage 1 must hold full LOX chamber under targetFuelStageIndex=1");
        helper.assertTrue(terminal.getStageFuelDroplets(0) == 0L && terminal.getStageOxidizerDroplets(0) == 0L,
                "Stage 0 must remain untouched while targetFuelStageIndex=1");

        // 2. Auto mode (-1): pull LCH4 & LOX into Stage 0 in 1 click
        terminal.setTargetFuelStageIndex(-1);
        long movedAuto = terminal.autoFuelFromAdjacentLoaders();
        helper.assertTrue(movedAuto == s0FuelCap + s0OxCap,
                "Auto-mode 1-click fueling must fill Stage 0 LCH4 + LOX simultaneously (" + (s0FuelCap + s0OxCap) + "), got " + movedAuto);
        helper.assertTrue(terminal.getStageFuelDroplets(0) == s0FuelCap,
                "Stage 0 must hold full LCH4 chamber");
        helper.assertTrue(terminal.getStageOxidizerDroplets(0) == s0OxCap,
                "Stage 0 must hold full LOX chamber");

        // 3. Transporter detach -> deploy must preserve StageOxidizers AND StageFuels!
        long preS0Fuel = terminal.getStageFuelDroplets(0);
        long preS0Ox = terminal.getStageOxidizerDroplets(0);
        long preS1Ox = terminal.getStageOxidizerDroplets(1);
        CompoundTag snapshot = terminal.detachRocketForTransporter(level.registryAccess());
        helper.assertTrue(snapshot != null, "detachRocketForTransporter must succeed");
        helper.assertTrue(terminal.getRocketOxidizerDroplets() == 0L, "Detached pad must clear rocketOxidizerDroplets");
        helper.assertTrue(terminal.deployRocketFromTransporter(snapshot, level.registryAccess()),
                "deployRocketFromTransporter must restore rocket cleanly");
        helper.assertTrue(terminal.getStageFuelDroplets(0) == preS0Fuel,
                "Transporter round-trip must preserve Stage 0 fuel droplets");
        helper.assertTrue(terminal.getStageOxidizerDroplets(0) == preS0Ox && terminal.getStageOxidizerDroplets(1) == preS1Ox,
                "Transporter round-trip must preserve Stage 0 & Stage 1 oxidizer droplets");

        // 4. Active Subcooling 2K (0% boil-off while powered) vs uncooled cryogenic boil-off (> 0 loss)
        PlatformUpgradeSlotState powerSlot = terminal.getUpgradeSlot(0);
        helper.assertTrue(powerSlot != null, "Expected platform upgrade slot 0");
        powerSlot.setInstalled(PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK1);
        terminal.sync();

        Storage<FluidVariant> rocketStorage = terminal.getRocketFluidStorage();
        helper.assertTrue(rocketStorage != null, "Expected non-null rocketFluidStorage");
        try (Transaction tx = Transaction.openOuter()) {
            rocketStorage.insert(FluidVariant.of(GCFluids.LIQUID_HYDROGEN), FluidConstants.BUCKET * 4L, tx);
            tx.commit();
        }
        // Power Subcooling 2K via platform TRE buffer
        try (Transaction tx = Transaction.openOuter()) {
            long insertedEnergy = terminal.getPlatformEnergyStorage().insert(20_000L, tx);
            helper.assertTrue(insertedEnergy == 20_000L, "Expected 20,000 GJ inserted into platform TRE buffer, got " + insertedEnergy);
            tx.commit();
        }
        terminal.setSubcooling2KEnabled(true);
        long fuelBeforeSubcool = terminal.getRocketFuelDroplets();
        long oxBeforeSubcool = terminal.getRocketOxidizerDroplets();
        long energyBeforeSubcool = terminal.getPlatformEnergy();

        helper.runAfterDelay(45, () -> {
            helper.assertTrue(terminal.getRocketFuelDroplets() == fuelBeforeSubcool
                            && terminal.getRocketOxidizerDroplets() == oxBeforeSubcool,
                    "Subcooling 2K must suppress cryogenic fuel & LOX boil-off to 0% while powered");
            helper.assertTrue(terminal.getPlatformEnergy() < energyBeforeSubcool,
                    "Subcooling 2K must actively draw platform TRE while suppressing boil-off");
            terminal.setSubcooling2KEnabled(false);

            helper.runAfterDelay(65, () -> {
                long totalAfter = terminal.getRocketFuelDroplets() + terminal.getRocketOxidizerDroplets();
                long totalBefore = fuelBeforeSubcool + oxBeforeSubcool;
                helper.assertTrue(totalAfter < totalBefore,
                        "Disabling Subcooling 2K must allow real cryogenic boil-off loss on pad (before=" + totalBefore + ", after=" + totalAfter + ")");
                helper.succeed();
            });
        });
    }

    @GameTest(template = PLATFORM_ARENA, batch = "phase2bDifficulty", timeoutTicks = 120)
    public void testBipropellantRocketLaunchNormalVsEasy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DifficultyProfileSavedData diffData = DifficultyProfileSavedData.get(level);
        GCModDifficulty originalDiff = diffData.getDifficulty();
        try {
            HangarTerminalBlockEntity terminal = createFormedTerminal(helper, new BlockPos(8, 1, 13), PlatformSize.SIZE_3X3);
            terminal.getRocketSlots().setItem(0, partStack("engine_raptor_3x3_2b", RocketPartCategory.ENGINE));
            terminal.getRocketSlots().setItem(1, partStack("tank_lox_cryo_3x3_2b", RocketPartCategory.TANK));
            terminal.getRocketSlots().setItem(2, partStack("capsule_gemini_3x3_2b", RocketPartCategory.COMMAND));
            helper.assertTrue(terminal.buildRocketFromSlots(), "Methalox rocket must assemble");

            // Load LCH4 fuel ONLY (0 LOX)
            RocketStageNode stage0 = terminal.getAssemblyGraph().stages().get(0);
            long s0FuelCap = stage0.fuelCapacityDroplets();
            long s0OxCap = stage0.oxidizerCapacityDroplets();
            helper.assertTrue(s0FuelCap > 0L && s0OxCap > 0L,
                    "Methalox Common Bulkhead stage must expose both fuel and oxidizer chambers");
            Storage<FluidVariant> storage = terminal.getRocketFluidStorage();
            helper.assertTrue(storage != null, "Expected non-null rocket fluid storage");
            try (Transaction tx = Transaction.openOuter()) {
                long ins = storage.insert(FluidVariant.of(GCFluids.LIQUID_METHANE), s0FuelCap, tx);
                helper.assertTrue(ins == s0FuelCap, "Expected full LCH4 chamber (" + s0FuelCap + ") inserted, got " + ins);
                tx.commit();
            }

            PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(level);

            // NORMAL difficulty with 0 LOX: liftoff TWR must be 0 and validator must flag MISSING_OXIDIZER
            diffData.setDifficulty(GCModDifficulty.NORMAL);
            double normalDryTwr = ModularFlightPhysics.computeLiftoffTwr(terminal.getAssemblyGraph(), env, GCModDifficulty.NORMAL);
            helper.assertTrue(normalDryTwr <= 0.001, "NORMAL mode must compute 0 liftoff TWR without LOX, got " + normalDryTwr);
            boolean normalMissingOx = terminal.evaluateGraphFlight(PlanetaryEnvironment.MOON).summary().hazards().stream()
                    .anyMatch(h -> h.code() == RocketFlightValidator.HazardCode.MISSING_OXIDIZER);
            helper.assertTrue(normalMissingOx, "HangarTerminal evaluateGraphFlight must report MISSING_OXIDIZER in NORMAL mode");

            // EASY difficulty with 0 LOX: liftoff TWR > 1.0, zero MISSING_OXIDIZER, and rocket is launchable!
            diffData.setDifficulty(GCModDifficulty.EASY);
            double easyDryTwr = ModularFlightPhysics.computeLiftoffTwr(terminal.getAssemblyGraph(), env, GCModDifficulty.EASY);
            helper.assertTrue(easyDryTwr > 1.0, "EASY simplified mode must compute TWR > 1.0 without LOX, got " + easyDryTwr);
            boolean easyMissingOx = terminal.evaluateGraphFlight(PlanetaryEnvironment.MOON).summary().hazards().stream()
                    .anyMatch(h -> h.code() == RocketFlightValidator.HazardCode.MISSING_OXIDIZER);
            helper.assertFalse(easyMissingOx, "HangarTerminal evaluateGraphFlight must NOT report MISSING_OXIDIZER in EASY mode");

            // Now load LOX and verify NORMAL mode liftoff & atomic conversion into ModularRocketFlightEntity
            diffData.setDifficulty(GCModDifficulty.NORMAL);
            try (Transaction tx = Transaction.openOuter()) {
                long insOx = storage.insert(FluidVariant.of(GCFluids.LIQUID_OXYGEN), s0OxCap, tx);
                helper.assertTrue(insOx == s0OxCap, "Expected full LOX chamber (" + s0OxCap + ") inserted, got " + insOx);
                tx.commit();
            }
            double normalFullTwr = ModularFlightPhysics.computeLiftoffTwr(terminal.getAssemblyGraph(), env, GCModDifficulty.NORMAL);
            helper.assertTrue(normalFullTwr > 1.0, "Fully fueled Methalox+LOX rocket must have TWR > 1.0 in NORMAL mode, got " + normalFullTwr);

            ModularRocketFlightEntity launched = RocketStateConverter.convertToFlightEntity(
                    level,
                    terminal.getPadCenterPos(),
                    terminal.getFacing(),
                    terminal.getBlockPos(),
                    terminal.getAssemblyGraph(),
                    terminal.getRocketEnergy(),
                    terminal.getRocketOxygenDroplets(),
                    terminal.getAssembledRocketPartPositions(),
                    List.of(),
                    NonNullList.withSize(HangarTerminalBlockEntity.ROCKET_CARGO_SLOTS, ItemStack.EMPTY)
            );
            helper.assertTrue(launched != null && launched.isAlive(),
                    "Bipropellant rocket must convert cleanly into a launchable ModularRocketFlightEntity");
            if (launched != null) {
                launched.discard();
            }
            helper.succeed();
        } finally {
            diffData.setDifficulty(originalDiff);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void testElectrolyticSeparatorControlSyncAndMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, GCBlocks.ELECTROLYTIC_SEPARATOR);
        ElectrolyticSeparatorBlockEntity be = helper.getBlockEntity(pos);
        ServerPlayer player = createRealPlayer(helper.getLevel(), "gc5_elec_ctrl", GameType.CREATIVE);

        var menu = new dev.galacticraft.mod.screen.ElectrolyticSeparatorMenu(1, player, be);
        menu.registerData(menu.getData());

        helper.assertTrue(be.isCurrentEnabled(), "Electrolytic Separator must start with DC breaker enabled");
        helper.assertTrue(be.getOutputPhase() == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_LIQUID,
                "Electrolytic Separator must start in CRYO liquid phase");

        // Toggle phase (CRYO -> GAS) and power (ON -> OFF) through real C2S control handler
        be.handleIndustrialControl(player, dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0);
        be.handleIndustrialControl(player, dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0);

        helper.assertTrue(be.getOutputPhase() == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_GAS,
                "ACTION_CYCLE_MODE_A must toggle output phase to GAS");
        helper.assertFalse(be.isCurrentEnabled(),
                "ACTION_TOGGLE_ACTIVE must toggle DC breaker OFF");

        // Verify update tag round-trip preserves control state for client BE & BER
        var tag = be.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertFalse(tag.getBoolean("CurrEnabled"), "UpdateTag must carry CurrEnabled=false");
        helper.assertTrue(tag.getInt("OutPhase") == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_GAS,
                "UpdateTag must carry OutPhase=GAS");

        // Verify MenuData initial + delta serialization succeeds without index/codec mismatch
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        menu.getData().synchronizeInitial(buf);
        helper.assertTrue(buf.readableBytes() > 0, "ElectrolyticSeparatorMenu MenuData must serialize initial state");
        buf.release();

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void testCryogenicGasPlantControlSyncAndMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, GCBlocks.CRYOGENIC_GAS_PLANT);
        CryogenicGasPlantBlockEntity be = helper.getBlockEntity(pos);
        ServerPlayer player = createRealPlayer(helper.getLevel(), "gc5_cryo_ctrl", GameType.CREATIVE);

        var menu = new dev.galacticraft.mod.screen.CryogenicGasPlantMenu(1, player, be);
        menu.registerData(menu.getData());

        helper.assertTrue(be.getOperatingMode() == CryogenicGasPlantBlockEntity.MODE_EXTRACT_ATMOSPHERE,
                "Cryogenic Gas Plant must start in EXTRACT_ATMOSPHERE mode");

        // Seed all 5 fluid tanks so UpdateTag must carry all 5 fill levels & fluid IDs
        be.fluidStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_TANK).set(Gases.OXYGEN, FluidUtil.bucketsToDroplets(4));
        be.fluidStorage().slot(CryogenicGasPlantBlockEntity.OUTPUT_TANK_0).set(GCFluids.LIQUID_OXYGEN, FluidUtil.bucketsToDroplets(8));
        be.fluidStorage().slot(CryogenicGasPlantBlockEntity.OUTPUT_TANK_1).set(GCFluids.LIQUID_NITROGEN, FluidUtil.bucketsToDroplets(6));
        be.fluidStorage().slot(CryogenicGasPlantBlockEntity.OUTPUT_TANK_2).set(GCFluids.LIQUID_ARGON, FluidUtil.bucketsToDroplets(5));
        be.fluidStorage().slot(CryogenicGasPlantBlockEntity.OUTPUT_TANK_3).set(GCFluids.LIQUID_HELIUM, FluidUtil.bucketsToDroplets(3));

        be.handleIndustrialControl(player, dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0);
        helper.assertTrue(be.getOperatingMode() == CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS,
                "ACTION_CYCLE_MODE_A must toggle Cryogenic Gas Plant to LIQUEFY_GAS");

        var tag = be.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(tag.getInt("CryoMode") == CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS,
                "UpdateTag must carry CryoMode=LIQUEFY_GAS");
        helper.assertTrue(tag.getFloat("O2Fill") > 0.25F && tag.getFloat("O3Fill") > 0.15F,
                "UpdateTag must carry O2Fill and O3Fill for all 4 cryo output dewars");
        helper.assertTrue(tag.getString("O0Fl").contains("oxygen") && tag.getString("O3Fl").contains("helium"),
                "UpdateTag must carry synced fluid paths for real opaque fluid sprite rendering");

        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        menu.getData().synchronizeInitial(buf);
        helper.assertTrue(buf.readableBytes() > 0, "CryogenicGasPlantMenu MenuData must serialize initial state");
        buf.release();

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void testSabatierReactorControlSyncAndMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, GCBlocks.SABATIER_CHEMICAL_REACTOR);
        SabatierChemicalReactorBlockEntity be = helper.getBlockEntity(pos);
        ServerPlayer player = createRealPlayer(helper.getLevel(), "gc5_sabatier_ctrl", GameType.CREATIVE);

        var menu = new dev.galacticraft.mod.screen.SabatierChemicalReactorMenu(1, player, be);
        menu.registerData(menu.getData());

        helper.assertTrue(be.isReactorEnabled(), "Sabatier Reactor must start enabled");

        // Seed all 4 tanks to verify 1:1 4-column fluid sync
        be.fluidStorage().slot(SabatierChemicalReactorBlockEntity.REAGENT_A_TANK).set(Gases.CARBON_DIOXIDE, FluidUtil.bucketsToDroplets(4));
        be.fluidStorage().slot(SabatierChemicalReactorBlockEntity.REAGENT_B_TANK).set(Gases.HYDROGEN, FluidUtil.bucketsToDroplets(8));
        be.fluidStorage().slot(SabatierChemicalReactorBlockEntity.PRODUCT_A_TANK).set(GCFluids.LIQUID_METHANE, FluidUtil.bucketsToDroplets(6));
        be.fluidStorage().slot(SabatierChemicalReactorBlockEntity.PRODUCT_B_TANK).set(net.minecraft.world.level.material.Fluids.WATER, FluidUtil.bucketsToDroplets(5));

        be.handleIndustrialControl(player, dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0);
        helper.assertFalse(be.isReactorEnabled(), "ACTION_TOGGLE_ACTIVE must disable Sabatier Reactor");

        var tag = be.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertFalse(tag.getBoolean("SabEnabled"), "UpdateTag must carry SabEnabled=false");
        helper.assertTrue(tag.getFloat("RFill") > 0.20F && tag.getFloat("RBFill") > 0.40F,
                "UpdateTag must carry both reagent sight column fills");
        helper.assertTrue(tag.getFloat("PFill") > 0.30F && tag.getFloat("PBFill") > 0.25F,
                "UpdateTag must carry both product sight column fills");
        helper.assertTrue(tag.getString("PAFl").contains("methane") && tag.getString("PBFl").contains("water"),
                "UpdateTag must carry product fluid paths for real opaque fluid sprite rendering");

        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        menu.getData().synchronizeInitial(buf);
        helper.assertTrue(buf.readableBytes() > 0, "SabatierChemicalReactorMenu MenuData must serialize initial state");
        buf.release();

        helper.succeed();
    }
}
