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

package dev.galacticraft.mod.lookup;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.multiblock.MultiVoxelMaster;
import dev.galacticraft.api.wear.WearableBlock;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.item.SingleVariantFixedItemBackedFluidStorage;
import dev.galacticraft.mod.api.pipe.FluidPipe;
import dev.galacticraft.mod.api.wire.Wire;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.OxygenTankItem;
import dev.galacticraft.mod.storage.CanisterFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.world.level.block.entity.BlockEntityType;
import team.reborn.energy.api.EnergyStorage;

@SuppressWarnings("UnstableApiUsage")
public class GCApiLookupProviders {
    private static final BlockEntityType<? extends MachineBlockEntity>[] MACHINE_BLOCKS = new BlockEntityType[]{
            GCBlockEntityTypes.COAL_GENERATOR,
            GCBlockEntityTypes.GEOTHERMAL_GENERATOR,
            GCBlockEntityTypes.BASIC_SOLAR_PANEL,
            GCBlockEntityTypes.ADVANCED_SOLAR_PANEL,
            GCBlockEntityTypes.CIRCUIT_FABRICATOR,
            GCBlockEntityTypes.COMPRESSOR,
            GCBlockEntityTypes.ELECTRIC_COMPRESSOR,
            GCBlockEntityTypes.ELECTRIC_FURNACE,
            GCBlockEntityTypes.ELECTRIC_ARC_FURNACE,
            GCBlockEntityTypes.INDUSTRIAL_ARC_FURNACE,
            GCBlockEntityTypes.REFINERY,
            GCBlockEntityTypes.REGOLITH_THERMAL_DESORBER,
            GCBlockEntityTypes.ISOTOPIC_CENTRIFUGE,
            GCBlockEntityTypes.HELIUM3_FUSION_REACTOR,
            GCBlockEntityTypes.FUSION_CELL_SYNTHESIZER,
            GCBlockEntityTypes.VACUUM_METALLURGIC_INFUSER,
            GCBlockEntityTypes.CHEMICAL_LEACHING_PLANT,
            GCBlockEntityTypes.COMPOSITE_AUTOCLAVE,
            GCBlockEntityTypes.WATER_PURIFIER,
            GCBlockEntityTypes.CRYOGENIC_GAS_PLANT,
            GCBlockEntityTypes.SABATIER_CHEMICAL_REACTOR,
            GCBlockEntityTypes.AERO_REFURBISHMENT_BENCH,
            GCBlockEntityTypes.RESEARCH_WORKBENCH,
            GCBlockEntityTypes.OBSERVATORY_TELESCOPE,
            GCBlockEntityTypes.GEOLOGICAL_ANALYZER,
            GCBlockEntityTypes.ENVIRONMENTAL_TEST_CHAMBER,
            GCBlockEntityTypes.ZERO_G_RESEARCH_CHAMBER,
            GCBlockEntityTypes.AEROSPACE_RD_TERMINAL,
            GCBlockEntityTypes.RESEARCH_DATA_LINK,
            GCBlockEntityTypes.TELEMETRY_ANALYZER,
            GCBlockEntityTypes.FUEL_LOADER,
            GCBlockEntityTypes.CARGO_LOADER,
            GCBlockEntityTypes.CARGO_UNLOADER,
            GCBlockEntityTypes.LAUNCH_CONTROLLER,
            GCBlockEntityTypes.OXYGEN_COLLECTOR,
            GCBlockEntityTypes.OXYGEN_DETECTOR,
            GCBlockEntityTypes.OXYGEN_COMPRESSOR,
            GCBlockEntityTypes.OXYGEN_DECOMPRESSOR,
            GCBlockEntityTypes.OXYGEN_SEALER,
            GCBlockEntityTypes.METEOR_DEFLECTOR,
            GCBlockEntityTypes.GRAVITY_NORMALIZER,
            GCBlockEntityTypes.STATION_CONTROLLER,
            GCBlockEntityTypes.ENERGY_STORAGE_MODULE,
            GCBlockEntityTypes.FOOD_CANNER,
            GCBlockEntityTypes.OXYGEN_STORAGE_MODULE,
            GCBlockEntityTypes.ROCKET_WORKBENCH
    };
    @SuppressWarnings("rawtypes")
    private static final BlockEntityType[] WIRE_TYPES = new BlockEntityType[]{
            GCBlockEntityTypes.WIRE_T1,
            GCBlockEntityTypes.WIRE_T2,
    };

    @SuppressWarnings("rawtypes")
    private static final BlockEntityType[] PIPE_TYPES = new BlockEntityType[]{
            GCBlockEntityTypes.GLASS_FLUID_PIPE
    };

    public static void register() {
        MachineBlockEntity.registerProviders(MACHINE_BLOCKS);

        FluidStorage.SIDED.registerForBlockEntities((blockEntity, direction) -> {
            if (direction == null || !((FluidPipe) blockEntity).canConnect(direction)) return null;
            return ((FluidPipe) blockEntity).getInsertable();
        }, PIPE_TYPES);

        EnergyStorage.SIDED.registerForBlockEntities((blockEntity, direction) -> {
            if (direction == null || !((Wire) blockEntity).canConnect(direction)) return null;
            return ((Wire) blockEntity).getInsertable();
        }, WIRE_TYPES);

        FluidStorage.ITEM.registerForItems((itemStack, context) -> {
            long capacity = ((OxygenTankItem) itemStack.getItem()).capacity;
            return new SingleVariantFixedItemBackedFluidStorage(itemStack, context, capacity / 100, capacity / 100, capacity, FluidVariant.of(Gases.OXYGEN));
        }, GCItems.SMALL_OXYGEN_TANK, GCItems.MEDIUM_OXYGEN_TANK, GCItems.LARGE_OXYGEN_TANK);
        FluidStorage.ITEM.registerSelf(GCItems.INFINITE_OXYGEN_TANK);
        FluidStorage.ITEM.registerForItems((itemStack, context) ->
                new dev.galacticraft.mod.storage.RcsPropellantFluidStorage(context, ((dev.galacticraft.mod.content.item.EvaRcsTankItem) itemStack.getItem()).getCapacity(), true),
                GCItems.EVA_RCS_TANK);

        FluidStorage.ITEM.registerForItems((itemStack, context) ->
                new dev.galacticraft.mod.storage.RcsPropellantFluidStorage(context, ((dev.galacticraft.mod.content.item.NitrogenTankItem) itemStack.getItem()).getCapacity(), false),
                GCItems.NITROGEN_TANK);

        FluidStorage.ITEM.registerForItems((itemStack, context) -> new CanisterFluidStorage(itemStack, context), GCItems.FLUID_CANISTER);

        ItemStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            MultiVoxelMaster master = MultiblockLinkManager.getMaster(world, pos);
            return master != null ? master.getProxyItemStorage(pos, direction) : null;
        }, GCBlocks.PLATFORM_PROXY, GCBlocks.ROCKET_PART_BOUNDS, GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY);
        FluidStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            MultiVoxelMaster master = MultiblockLinkManager.getMaster(world, pos);
            return master != null ? master.getProxyFluidStorage(pos, direction) : null;
        }, GCBlocks.PLATFORM_PROXY, GCBlocks.ROCKET_PART_BOUNDS, GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY);
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            MultiVoxelMaster master = MultiblockLinkManager.getMaster(world, pos);
            return master != null ? master.getProxyEnergyStorage(pos, direction) : null;
        }, GCBlocks.PLATFORM_PROXY, GCBlocks.ROCKET_PART_BOUNDS, GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY);

        // Unified 2x1x1 Industrial Rolling Press I/O lookup (GCBlockEntityTypes.INDUSTRIAL_ROLLING_PRESS):
        // both FOOT and HEAD cells route cleanly to the FOOT master BlockEntity without duplicate Fabric providers.
        ItemStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var footPos = dev.galacticraft.mod.content.block.machine.IndustrialRollingPressBlock.resolveFootPos(pos, state);
            if (world.getBlockEntity(footPos) instanceof dev.galacticraft.mod.content.block.entity.machine.IndustrialRollingPressBlockEntity be
                    && be.getType() == GCBlockEntityTypes.INDUSTRIAL_ROLLING_PRESS) {
                return be.itemStorage().getExposedStorage(dev.galacticraft.machinelib.api.transfer.ResourceFlow.BOTH);
            }
            return null;
        }, GCBlocks.INDUSTRIAL_ROLLING_PRESS);
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var footPos = dev.galacticraft.mod.content.block.machine.IndustrialRollingPressBlock.resolveFootPos(pos, state);
            if (world.getBlockEntity(footPos) instanceof dev.galacticraft.mod.content.block.entity.machine.IndustrialRollingPressBlockEntity be
                    && be.getType() == GCBlockEntityTypes.INDUSTRIAL_ROLLING_PRESS) {
                return be.energyStorage().getExposedStorage(dev.galacticraft.machinelib.api.transfer.ResourceFlow.INPUT);
            }
            return null;
        }, GCBlocks.INDUSTRIAL_ROLLING_PRESS);

        // Unified 2x1x1 Electrolytic Separator I/O lookup (GCBlockEntityTypes.ELECTROLYTIC_SEPARATOR):
        // both FOOT and HEAD cells route cleanly to the FOOT master BlockEntity without duplicate Fabric providers.
        ItemStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var footPos = dev.galacticraft.mod.content.block.machine.ElectrolyticSeparatorBlock.resolveFootPos(pos, state);
            if (world.getBlockEntity(footPos) instanceof dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity be
                    && be.getType() == GCBlockEntityTypes.ELECTROLYTIC_SEPARATOR) {
                return be.itemStorage().getExposedStorage(dev.galacticraft.machinelib.api.transfer.ResourceFlow.BOTH);
            }
            return null;
        }, GCBlocks.ELECTROLYTIC_SEPARATOR);
        FluidStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var footPos = dev.galacticraft.mod.content.block.machine.ElectrolyticSeparatorBlock.resolveFootPos(pos, state);
            if (world.getBlockEntity(footPos) instanceof dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity be
                    && be.getType() == GCBlockEntityTypes.ELECTROLYTIC_SEPARATOR) {
                return be.fluidStorage().getExposedStorage(dev.galacticraft.machinelib.api.transfer.ResourceFlow.BOTH);
            }
            return null;
        }, GCBlocks.ELECTROLYTIC_SEPARATOR);
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var footPos = dev.galacticraft.mod.content.block.machine.ElectrolyticSeparatorBlock.resolveFootPos(pos, state);
            if (world.getBlockEntity(footPos) instanceof dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity be
                    && be.getType() == GCBlockEntityTypes.ELECTROLYTIC_SEPARATOR) {
                return be.energyStorage().getExposedStorage(dev.galacticraft.machinelib.api.transfer.ResourceFlow.INPUT);
            }
            return null;
        }, GCBlocks.ELECTROLYTIC_SEPARATOR);

        // Zero direct pipe/cable inputs on Hangar/Landing Terminals:
        // Resources enter via color-coded lateral perimeter ports (PLATFORM_PROXY / REINFORCED_LAUNCH_PAD)
        // and Upgrade Wing sockets (PLATFORM_UPGRADE_SOCKET), each exposing only its installed upgrade's I/O.
        ItemStorage.SIDED.registerForBlockEntity(
                (socket, direction) -> socket.getItemStorage(direction),
                GCBlockEntityTypes.PLATFORM_UPGRADE_SOCKET
        );
        FluidStorage.SIDED.registerForBlockEntity(
                (socket, direction) -> socket.getFluidStorage(direction),
                GCBlockEntityTypes.PLATFORM_UPGRADE_SOCKET
        );
        EnergyStorage.SIDED.registerForBlockEntity(
                (socket, direction) -> socket.getEnergyStorage(direction),
                GCBlockEntityTypes.PLATFORM_UPGRADE_SOCKET
        );

        FluidStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var masterPos = MultiblockLinkManager.getMasterPos(world, pos);
            if (masterPos != null && world.getBlockEntity(masterPos) instanceof dev.galacticraft.mod.content.block.entity.ModularPadHost padHost
                    && padHost.isPadFormed()) {
                return padHost instanceof dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity landingPad
                        ? landingPad.getFuelStorage()
                        : padHost.getRocketFluidStorage();
            }
            return null;
        }, GCBlocks.REINFORCED_LAUNCH_PAD);
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var masterPos = MultiblockLinkManager.getMasterPos(world, pos);
            if (masterPos != null && world.getBlockEntity(masterPos) instanceof dev.galacticraft.mod.content.block.entity.ModularPadHost padHost
                    && padHost.isPadFormed()) {
                return padHost.getRocketEnergyStorage();
            }
            return null;
        }, GCBlocks.REINFORCED_LAUNCH_PAD);

        // Astro Miner 2x2x2 Docking Base (master + all 7 proxy blocks expose item & energy storage)
        ItemStorage.SIDED.registerForBlockEntity(
                (base, direction) -> base.getItemStorage(direction),
                GCBlockEntityTypes.ASTRO_MINER_BASE
        );
        EnergyStorage.SIDED.registerForBlockEntity(
                (base, direction) -> base.getEnergyStorage(direction),
                GCBlockEntityTypes.ASTRO_MINER_BASE
        );
        ItemStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var masterPos = dev.galacticraft.mod.content.block.machine.AstroMinerBasePartBlock.getMasterPos(pos, state);
            return world.getBlockEntity(masterPos) instanceof dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity base
                    ? base.getItemStorage(direction) : null;
        }, GCBlocks.ASTRO_MINER_BASE_PART);
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, direction) -> {
            var masterPos = dev.galacticraft.mod.content.block.machine.AstroMinerBasePartBlock.getMasterPos(pos, state);
            return world.getBlockEntity(masterPos) instanceof dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity base
                    ? base.getEnergyStorage(direction) : null;
        }, GCBlocks.ASTRO_MINER_BASE_PART);

        EnergyStorage.SIDED.registerForBlockEntity(
                (receiver, direction) -> receiver.getSidedEnergyStorage(direction),
                GCBlockEntityTypes.BEAM_RECEIVER
        );
        FluidStorage.SIDED.registerForBlockEntity(
                (tank, direction) -> tank.getFluidStorage(),
                GCBlockEntityTypes.WATER_TANK
        );

        WearableBlock.LOOKUP.registerFallback((world, pos, state, blockEntity, direction) -> {
            MachineBlockEntity machine = dev.galacticraft.mod.wear.MachineMaintenanceHandler.resolveMachine(world, pos);
            if (!(machine instanceof dev.galacticraft.mod.wear.MachineMaintenanceHost host) || host.gc$getMaintenanceSpec() == null) {
                return null;
            }
            return new WearableBlock() {
                private GCModDifficulty resolveDifficulty() {
                    if (world instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        return dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(serverLevel).getDifficulty();
                    }
                    return GCModDifficulty.NORMAL;
                }

                @Override
                public float integrity() {
                    host.gc$ensureComponentsInitialized(this.resolveDifficulty());
                    return host.gc$getAggregateIntegrity();
                }

                @Override
                public java.util.List<net.minecraft.world.item.ItemStack> requiredRepairParts(GCModDifficulty difficulty) {
                    return host.gc$getRequiredRepairParts(difficulty);
                }

                @Override
                public boolean applyWear(float baseWearAmount, GCModDifficulty difficulty) {
                    host.gc$ensureComponentsInitialized(difficulty);
                    float before = host.gc$getAggregateIntegrity();
                    host.gc$applyMaintenanceWear(baseWearAmount, difficulty);
                    return host.gc$getAggregateIntegrity() < before - 0.0001F;
                }

                @Override
                public boolean repair(java.util.List<net.minecraft.world.item.ItemStack> suppliedParts, RepairContext context) {
                    host.gc$ensureComponentsInitialized(this.resolveDifficulty());
                    return host.gc$tryAutonomousRepair(suppliedParts, context);
                }
            };
        });
    }
}
