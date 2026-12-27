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

import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.api.wear.PartWear;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import dev.galacticraft.mod.content.block.platform.VehiclePadSize;
import dev.galacticraft.mod.content.block.platform.VehiclePadTerminalBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.disaster.PlatformDefenseRegistry;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import team.reborn.energy.api.EnergyStorage;

/**
 * Headless GameTest regression suite for Phase 5:
 * <ul>
 *   <li>3D {@link LandingPadTerminalBlockEntity}: proxy multiblock, zero direct terminal I/O,
 *       4 color-coded lateral perimeter ports, 2 internal upgrade slots ({@code PROPELLANT},
 *       {@code TELEMETRY}, {@code SAFETY}), size tier caps, and {@code PlatformDefenseRegistry} hook.</li>
 *   <li>New {@link VehiclePadTerminalBlockEntity} ({@code 3x3} / {@code 5x5}): zero direct terminal I/O,
 *       lateral {@code ENERGY} + {@code CARGO} ports, 2 internal upgrade slots hard-capped at {@code Mk II},
 *       TRE battery recharge, cargo unloading, and {@code partWear} repair up to {@code 100%} for both
 *       rovers and in-world {@code SPACE_MINER} Astro Miners.</li>
 * </ul>
 */
@SuppressWarnings("UnstableApiUsage")
public class LandingAndVehiclePadsTestSuite implements GalacticraftGameTest {
    private static final String PLATFORM_ARENA = "galacticraft-test:platform_arena";

    private static void prepareClearGround(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setBlockAndUpdate(center.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 6; dy++) {
                    level.setBlockAndUpdate(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    @GameTest(template = PLATFORM_ARENA, batch = "landingAndVehiclePads", timeoutTicks = 120)
    public void testLandingPad3dProxiesIoPortsUpgradesAndDefense(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos terminalPos = helper.absolutePos(new BlockPos(8, 2, 13));
        prepareClearGround(level, terminalPos.offset(0, 0, -4), 8);

        level.setBlockAndUpdate(terminalPos, GCBlocks.LANDING_PAD_TERMINAL.defaultBlockState()
                .setValue(LandingPadTerminalBlock.FACING, Direction.SOUTH));
        LandingPadTerminalBlockEntity landingPad = (LandingPadTerminalBlockEntity) level.getBlockEntity(terminalPos);
        helper.assertTrue(landingPad != null, "Expected LandingPadTerminalBlockEntity");

        landingPad.setPadSize(PlatformSize.SIZE_3X3);
        helper.assertTrue(landingPad.formLandingPad(null, true), "Expected 3x3 LandingPad to form");
        helper.assertTrue("landing_pad_3x3".equals(landingPad.getRuntimeModelKey()), "Expected landing_pad_3x3 model key");
        helper.assertTrue(level.getBlockState(landingPad.getPadCenterPos()).is(GCBlocks.PLATFORM_PROXY),
                "Expected center deck tile converted to PLATFORM_PROXY");

        // Zero direct pipe/cable/item inputs on the Terminal block itself
        for (Direction dir : Direction.values()) {
            helper.assertTrue(FluidStorage.SIDED.find(level, terminalPos, dir) == null, "LandingPadTerminal must expose 0 direct FluidStorage");
            helper.assertTrue(ItemStorage.SIDED.find(level, terminalPos, dir) == null, "LandingPadTerminal must expose 0 direct ItemStorage");
            helper.assertTrue(EnergyStorage.SIDED.find(level, terminalPos, dir) == null, "LandingPadTerminal must expose 0 direct EnergyStorage");
        }

        // Verify all 4 lateral perimeter I/O outward cells are unobstructed air and port lookups match their resource type
        for (PlatformIoPortType portType : PlatformIoPortType.values()) {
            BlockPos portPos = landingPad.getWorldIoPortPos(portType);
            Direction outward = landingPad.getWorldIoPortFacing(portType);
            helper.assertTrue(portPos != null && outward != null, "Expected world port pos for " + portType);
            helper.assertTrue(level.getBlockState(portPos).is(GCBlocks.PLATFORM_PROXY), "Expected PLATFORM_PROXY at " + portType + " port");
            helper.assertTrue(level.getBlockState(portPos.relative(outward)).isAir(),
                    "Outward cell adjacent to " + portType + " port must be unobstructed air");
        }
        BlockPos propPort = landingPad.getWorldIoPortPos(PlatformIoPortType.PROPELLANT);
        BlockPos energyPort = landingPad.getWorldIoPortPos(PlatformIoPortType.ENERGY);
        BlockPos cargoPort = landingPad.getWorldIoPortPos(PlatformIoPortType.CARGO);
        helper.assertTrue(FluidStorage.SIDED.find(level, propPort, landingPad.getWorldIoPortFacing(PlatformIoPortType.PROPELLANT)) != null,
                "Expected FluidStorage on PROPELLANT lateral port");
        helper.assertTrue(EnergyStorage.SIDED.find(level, energyPort, landingPad.getWorldIoPortFacing(PlatformIoPortType.ENERGY)) != null,
                "Expected EnergyStorage on ENERGY lateral port");
        helper.assertTrue(ItemStorage.SIDED.find(level, cargoPort, landingPad.getWorldIoPortFacing(PlatformIoPortType.CARGO)) != null,
                "Expected ItemStorage on CARGO lateral port");
        helper.assertTrue(FluidStorage.SIDED.find(level, landingPad.getPadCenterPos(), Direction.UP) == null,
                "Non-port deck proxy must not expose FluidStorage");

        // 2 internal upgrade slots: reject disallowed families and over-tier Mk II on 3x3
        helper.assertTrue(!landingPad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.ASSEMBLY, PlatformUpgradeTier.MK1)), null),
                "LandingPad must reject ASSEMBLY upgrade");
        helper.assertTrue(!landingPad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK1)), null),
                "LandingPad must reject MAINTENANCE upgrade");
        helper.assertTrue(!landingPad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK1)), null),
                "LandingPad must reject POWER_LOGISTICS upgrade");
        helper.assertTrue(!landingPad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK2)), null),
                "3x3 LandingPad must reject Mk II upgrade");

        // Accept PROPELLANT Mk I in slot 0 and SAFETY Mk I in slot 1, reject duplicate PROPELLANT
        ItemStack propMk1 = new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK1));
        helper.assertTrue(landingPad.tryInstallUpgrade(0, propMk1, null), "Expected PROPELLANT Mk I install accepted");
        helper.assertTrue(!landingPad.tryInstallUpgrade(1, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK1)), null),
                "Expected duplicate PROPELLANT family rejected");
        helper.assertTrue(landingPad.tryInstallUpgrade(1, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK1)), null),
                "Expected SAFETY Mk I install accepted in slot 1");

        // Advance construction until operational and assert PROPELLANT flow multiplier becomes 2x
        for (int t = 0; t < 250; t++) {
            LandingPadTerminalBlockEntity.serverTick(level, terminalPos, level.getBlockState(terminalPos), landingPad);
        }
        helper.assertTrue(landingPad.getOperationalUpgradeTier(PlatformUpgradeFamily.PROPELLANT) == PlatformUpgradeTier.MK1,
                "Expected PROPELLANT Mk I operational after construction");
        helper.assertTrue(landingPad.getFuelTransferMultiplier() == 2,
                "Expected 2x fuel transfer multiplier with PROPELLANT Mk I, got " + landingPad.getFuelTransferMultiplier());

        // Disassemble must restore ReinforcedLaunchPadBlock tiles cleanly
        BlockPos center = landingPad.getPadCenterPos();
        helper.assertTrue(landingPad.disassembleLandingPad(), "Expected LandingPad disassemble to succeed");
        helper.assertTrue(level.getBlockState(center).getBlock() instanceof ReinforcedLaunchPadBlock,
                "Expected center deck tile restored to ReinforcedLaunchPadBlock after disassemble");

        // Re-form as 5x5 -> supports Mk II -> SAFETY Mk II grounds lightning via PlatformDefenseRegistry
        landingPad.setPadSize(PlatformSize.SIZE_5X5);
        helper.assertTrue(landingPad.formLandingPad(null, true), "Expected 5x5 LandingPad to form");
        PlatformUpgradeSlotState slot1 = landingPad.getUpgradeSlot(1);
        helper.assertTrue(slot1 != null, "Expected slot 1");
        slot1.setInstalled(PlatformUpgradeFamily.SAFETY, PlatformUpgradeTier.MK2);
        helper.assertTrue(PlatformDefenseRegistry.tryGroundLightning(level, landingPad.getPadCenterPos()),
                "Expected LandingPad with SAFETY Mk II to ground lightning via PlatformDefenseRegistry");

        landingPad.disassembleLandingPad();
        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "landingAndVehiclePads", timeoutTicks = 160)
    public void testVehiclePadRechargeUnloadRepair100AndHardMk2Cap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos terminalPos = helper.absolutePos(new BlockPos(8, 2, 13));
        prepareClearGround(level, terminalPos.offset(0, 0, -3), 7);

        level.setBlockAndUpdate(terminalPos, GCBlocks.VEHICLE_PAD_TERMINAL.defaultBlockState()
                .setValue(VehiclePadTerminalBlock.FACING, Direction.SOUTH));
        VehiclePadTerminalBlockEntity pad = (VehiclePadTerminalBlockEntity) level.getBlockEntity(terminalPos);
        helper.assertTrue(pad != null, "Expected VehiclePadTerminalBlockEntity");

        // 1. Form 3x3 pad and verify zero direct inputs + Mk I cap
        pad.setPadSize(VehiclePadSize.SIZE_3X3);
        helper.assertTrue(pad.formVehiclePad(null, true), "Expected 3x3 VehiclePad to form");
        for (Direction dir : Direction.values()) {
            helper.assertTrue(EnergyStorage.SIDED.find(level, terminalPos, dir) == null, "VehiclePadTerminal must expose 0 direct EnergyStorage");
            helper.assertTrue(ItemStorage.SIDED.find(level, terminalPos, dir) == null, "VehiclePadTerminal must expose 0 direct ItemStorage");
        }
        helper.assertTrue(!pad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.PROPELLANT, PlatformUpgradeTier.MK1)), null),
                "VehiclePad must reject PROPELLANT upgrade");
        helper.assertTrue(!pad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK2)), null),
                "3x3 VehiclePad must reject Mk II upgrade");
        helper.assertTrue(pad.disassembleVehiclePad(), "Expected 3x3 VehiclePad disassemble");

        // 2. Form 5x5 pad: accepts POWER_LOGISTICS Mk II & MAINTENANCE Mk II, strictly rejects Mk III
        pad.setPadSize(VehiclePadSize.SIZE_5X5);
        helper.assertTrue(pad.formVehiclePad(null, true), "Expected 5x5 VehiclePad to form");
        helper.assertTrue(!pad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK3)), null),
                "5x5 VehiclePad must strictly reject Mk III upgrade (hard Mk II cap)");
        helper.assertTrue(!pad.tryInstallUpgrade(0, new ItemStack(GCItems.getPlatformUpgradeItem(PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK3)), null),
                "5x5 VehiclePad must strictly reject MAINTENANCE Mk III");

        // Install POWER_LOGISTICS Mk II & MAINTENANCE Mk II
        PlatformUpgradeSlotState s0 = pad.getUpgradeSlot(0);
        PlatformUpgradeSlotState s1 = pad.getUpgradeSlot(1);
        helper.assertTrue(s0 != null && s1 != null, "Expected 2 internal upgrade slots");
        s0.setInstalled(PlatformUpgradeFamily.POWER_LOGISTICS, PlatformUpgradeTier.MK2);
        s1.setInstalled(PlatformUpgradeFamily.MAINTENANCE, PlatformUpgradeTier.MK2);
        helper.assertTrue(pad.getEnergyCapacityGj() == 500_000L, "Expected 500k GJ buffer with POWER_LOGISTICS Mk II");

        // Verify lateral ENERGY & CARGO ports exist and outward cells are clear
        BlockPos energyPort = pad.getWorldIoPortPos(PlatformIoPortType.ENERGY);
        Direction energyOut = pad.getWorldIoPortFacing(PlatformIoPortType.ENERGY);
        BlockPos cargoPort = pad.getWorldIoPortPos(PlatformIoPortType.CARGO);
        Direction cargoOut = pad.getWorldIoPortFacing(PlatformIoPortType.CARGO);
        helper.assertTrue(energyPort != null && cargoPort != null && energyOut != null && cargoOut != null, "Expected lateral ports");
        helper.assertTrue(level.getBlockState(energyPort.relative(energyOut)).isAir(), "Outward ENERGY cell must be air");
        helper.assertTrue(level.getBlockState(cargoPort.relative(cargoOut)).isAir(), "Outward CARGO cell must be air");

        EnergyStorage energyApi = EnergyStorage.SIDED.find(level, energyPort, energyOut);
        Storage<ItemVariant> cargoApi = ItemStorage.SIDED.find(level, cargoPort, cargoOut);
        helper.assertTrue(energyApi != null, "Expected EnergyStorage on yellow ENERGY port");
        helper.assertTrue(cargoApi != null, "Expected ItemStorage on green CARGO port");
        helper.assertTrue(EnergyStorage.SIDED.find(level, pad.getPadCenterPos(), Direction.UP) == null,
                "Center proxy must not expose EnergyStorage");

        // 3. Park a depleted, cargo-loaded, worn Scout Rover on the 5x5 pad
        ModularVehicleEntity rover = GCEntityTypes.MODULAR_VEHICLE.create(level);
        helper.assertTrue(rover != null, "Expected ModularVehicleEntity");
        BlockPos center = pad.getPadCenterPos();
        rover.setPos(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
        VehicleConfiguration wornConfig = VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_SCOUT_ROVER)
                .withPartWear("motor_main", 60.0F);
        rover.setConfiguration(wornConfig);
        rover.setStoredEnergyServer(0L);
        rover.getCargoInventory().setItem(0, new ItemStack(Items.IRON_INGOT, 16));
        level.addFreshEntity(rover);

        // Insert TRE into the yellow lateral ENERGY port across multiple transactions
        long insertedTotal = 0L;
        for (int i = 0; i < 10; i++) {
            try (Transaction tx = Transaction.openOuter()) {
                insertedTotal += energyApi.insert(6_000L, tx);
                tx.commit();
            }
        }
        helper.assertTrue(insertedTotal >= 50_000L, "Expected >=50,000 GJ inserted via lateral ENERGY port, got " + insertedTotal);

        // Tick the VehiclePad 120 ticks (~6s): at 0.40%/t repair, 40% damage takes 100 ticks -> reaches 100%!
        for (int t = 0; t < 120; t++) {
            VehiclePadTerminalBlockEntity.serverTick(level, terminalPos, level.getBlockState(terminalPos), pad);
        }

        helper.assertTrue(pad.isVehicleDocked(), "Expected VehiclePad to detect parked Scout Rover");
        helper.assertTrue(rover.getStoredEnergy() > 0L, "Expected Scout Rover TRE battery recharged, got " + rover.getStoredEnergy());
        helper.assertTrue(!rover.hasAnyCargo(), "Expected Scout Rover cargo fully unloaded into pad buffer");
        helper.assertTrue(rover.getConfiguration().getPartIntegrity("motor_main") >= PartWear.MAX_INTEGRITY - 0.01F,
                "Expected motor_main repaired to 100%, got " + rover.getConfiguration().getPartIntegrity("motor_main"));

        // Extract unloaded iron ingots through the green CARGO lateral port via Transfer API
        long extracted;
        try (Transaction tx = Transaction.openOuter()) {
            extracted = cargoApi.extract(ItemVariant.of(Items.IRON_INGOT), 64, tx);
            tx.commit();
        }
        helper.assertTrue(extracted == 16L, "Expected 16 iron ingots extractable from green CARGO port, got " + extracted);

        rover.discard();
        pad.disassembleVehiclePad();
        helper.succeed();
    }

    @GameTest(template = PLATFORM_ARENA, batch = "landingAndVehiclePads", timeoutTicks = 140)
    public void testVehiclePadServicesAstroMinerAndRequiresEnergy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos terminalPos = helper.absolutePos(new BlockPos(8, 2, 13));
        prepareClearGround(level, terminalPos.offset(0, 0, -3), 7);

        level.setBlockAndUpdate(terminalPos, GCBlocks.VEHICLE_PAD_TERMINAL.defaultBlockState()
                .setValue(VehiclePadTerminalBlock.FACING, Direction.SOUTH));
        VehiclePadTerminalBlockEntity pad = (VehiclePadTerminalBlockEntity) level.getBlockEntity(terminalPos);
        helper.assertTrue(pad != null, "Expected VehiclePadTerminalBlockEntity");
        pad.setPadSize(VehiclePadSize.SIZE_5X5);
        helper.assertTrue(pad.formVehiclePad(null, true), "Expected 5x5 VehiclePad formed");

        ModularVehicleEntity miner = GCEntityTypes.MODULAR_VEHICLE.create(level);
        helper.assertTrue(miner != null, "Expected SPACE_MINER ModularVehicleEntity");
        BlockPos center = pad.getPadCenterPos();
        miner.setPos(center.getX() + 0.5, center.getY() + 0.6, center.getZ() + 0.5);
        VehicleConfiguration minerCfg = VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_ASTRO_MINER)
                .withPartWear("motor_main", 90.0F);
        miner.setConfiguration(minerCfg);
        miner.setStoredEnergyServer(0L);
        miner.getCargoInventory().setItem(0, new ItemStack(Items.RAW_IRON, 8));
        level.addFreshEntity(miner);
        helper.assertTrue(miner.isSpaceMiner(), "Expected Astro Miner SPACE_MINER domain");

        // Anti-tautology: with 0 GJ in buffer, vehicle must NOT recharge or repair
        for (int t = 0; t < 20; t++) {
            VehiclePadTerminalBlockEntity.serverTick(level, terminalPos, level.getBlockState(terminalPos), pad);
        }
        helper.assertTrue(pad.isVehicleDocked(), "Expected VehiclePad to detect parked Astro Miner");
        helper.assertTrue(miner.getStoredEnergy() == 0L, "Astro Miner must not charge with 0 GJ buffer");
        helper.assertTrue(miner.getConfiguration().getPartIntegrity("motor_main") < 91.0F,
                "Astro Miner must not repair without TRE energy");

        // Now supply TRE via yellow lateral ENERGY port (with 0 upgrades installed — verifies 0-upgrade operation!)
        BlockPos energyPort = pad.getWorldIoPortPos(PlatformIoPortType.ENERGY);
        Direction energyOut = pad.getWorldIoPortFacing(PlatformIoPortType.ENERGY);
        EnergyStorage energyApi = EnergyStorage.SIDED.find(level, energyPort, energyOut);
        helper.assertTrue(energyApi != null, "Expected EnergyStorage on ENERGY port");
        for (int i = 0; i < 20; i++) {
            try (Transaction tx = Transaction.openOuter()) {
                energyApi.insert(1_000L, tx);
                tx.commit();
            }
        }

        // At base 0-upgrade repair rate (0.10%/t), 10% damage takes 100 ticks -> reaches 100%
        for (int t = 0; t < 120; t++) {
            VehiclePadTerminalBlockEntity.serverTick(level, terminalPos, level.getBlockState(terminalPos), pad);
        }
        helper.assertTrue(miner.getStoredEnergy() > 0L, "Expected Astro Miner recharged with 0 upgrades");
        helper.assertTrue(!miner.hasAnyCargo(), "Expected Astro Miner cargo unloaded into pad buffer");
        helper.assertTrue(miner.getConfiguration().getPartIntegrity("motor_main") >= PartWear.MAX_INTEGRITY - 0.01F,
                "Expected Astro Miner motor_main repaired to 100%, got " + miner.getConfiguration().getPartIntegrity("motor_main"));

        miner.discard();
        pad.disassembleVehiclePad();
        helper.succeed();
    }
}
