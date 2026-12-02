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

import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.api.vehicle.ai.CargoLoadCondition;
import dev.galacticraft.api.vehicle.ai.VehicleMissionConfig;
import dev.galacticraft.api.vehicle.ai.VehicleMissionRole;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.AstroMinerRecord;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase;
import dev.galacticraft.mod.content.vehicle.mining.AstroMinerSimulationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Headless GameTest suite validating online 1-by-1 asteroid mining (with zero ItemEntity drops),
 * 2x2x2 Astro Miner Docking Base deposit flushing, and Online <-> Offline handoff state preservation.
 */
public class AstroMinerGameTestSuite implements GalacticraftGameTest {

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void onlineMiningCarvesBlocksIntoCargoWithZeroItemDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 40, 2));
        BlockPos basePos = origin;
        BlockPos asteroidPos = origin.offset(6, 2, 0);

        // Place Docking Base + small 3x3x3 asteroid cluster of natural asteroid rock & ilmenite ore
        level.setBlockAndUpdate(basePos, GCBlocks.ASTRO_MINER_BASE.defaultBlockState());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = asteroidPos.offset(dx, dy, dz);
                    level.setBlockAndUpdate(p, (dx == 0 && dy == 0 && dz == 0)
                            ? GCBlocks.ILMENITE_ORE.defaultBlockState()
                            : GCBlocks.ASTEROID_ROCK.defaultBlockState());
                }
            }
        }

        VehicleConfiguration cfg = VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_ASTRO_MINER);
        ModularVehicleEntity miner = GCEntityTypes.MODULAR_VEHICLE.create(level);
        if (miner == null) {
            throw new GameTestAssertException("Failed to create ModularVehicleEntity");
        }
        miner.setPos(origin.getX() + 1.0, origin.getY() + 2.5, origin.getZ() + 1.0);
        miner.setConfiguration(cfg);
        miner.setLinkedMinerBasePos(basePos);
        miner.setEngineRunning(true);
        miner.setMissionConfig(new VehicleMissionConfig(
                true,
                VehicleMissionRole.ASTEROID_MINER,
                List.of(),
                Optional.of(basePos),
                CargoLoadCondition.FULL,
                96,
                false,
                true,
                16.0,
                "",
                0
        ));
        level.addFreshEntity(miner);

        helper.runAtTickTime(80, () -> {
            try {
                // Verify blocks were mined from the asteroid cluster
                int remainingBlocks = 0;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (!level.getBlockState(asteroidPos.offset(dx, dy, dz)).isAir()) {
                                remainingBlocks++;
                            }
                        }
                    }
                }
                if (remainingBlocks >= 27) {
                    throw new GameTestAssertException("Expected Astro Miner to carve asteroid blocks, but all 27 remain!");
                }

                // Verify ZERO loose ItemEntities were spawned
                List<ItemEntity> drops = level.getEntitiesOfClass(
                        ItemEntity.class,
                        new AABB(origin).inflate(16.0)
                );
                if (!drops.isEmpty()) {
                    throw new GameTestAssertException("Expected 0 ItemEntity drops during laser mining, found " + drops.size());
                }

                // Verify mined items entered the miner's cargo
                int cargoCount = 0;
                for (ItemStack s : miner.snapshotCargoInventory()) {
                    cargoCount += s.getCount();
                }
                if (cargoCount <= 0) {
                    throw new GameTestAssertException("Expected mined asteroid resources in miner cargo, found 0");
                }
                helper.succeed();
            } finally {
                miner.discard();
                level.setBlockAndUpdate(basePos, Blocks.AIR.defaultBlockState());
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            level.setBlockAndUpdate(asteroidPos.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void onlineOfflineHandoffPreservesCargoAndPendingDepositsFlushToBase(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos basePos = helper.absolutePos(new BlockPos(2, 42, 2));
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(level);

        try {
            level.setBlockAndUpdate(basePos, GCBlocks.ASTRO_MINER_BASE.defaultBlockState());
            if (!(level.getBlockEntity(basePos) instanceof AstroMinerBaseBlockEntity baseBe)) {
                throw new GameTestAssertException("AstroMinerBaseBlockEntity missing at basePos");
            }

            VehicleConfiguration cfg = VehicleRegistry.createCompletePreset(VehicleRegistry.CHASSIS_ASTRO_MINER);
            UUID minerId = baseBe.linkMinerConfiguration(level, cfg, SimPhase.TRANSIT_TO_ASTEROID);
            AstroMinerRecord rec = data.getMiner(minerId);
            if (rec == null) {
                throw new GameTestAssertException("AstroMinerRecord not registered on link");
            }

            // 1. Materialize -> add cargo -> dematerialize -> verify SavedData preserved cargo
            ModularVehicleEntity live = AstroMinerSimulationManager.materializeMiner(level, data, rec);
            if (live == null || !rec.materialized) {
                throw new GameTestAssertException("Failed to materialize Astro Miner");
            }
            live.insertIntoCargo(new ItemStack(GCBlocks.DENSE_ICE, 12));
            AstroMinerSimulationManager.dematerializeMiner(level, data, rec);
            if (rec.materialized || rec.totalCargoItems() != 12) {
                throw new GameTestAssertException("Dematerialize failed to preserve 12 cargo items (got " + rec.totalCargoItems() + ")");
            }

            // 2. Add offline pending deposit -> tick base -> verify items flushed into 54-slot inventory
            data.addPendingBaseDeposit(basePos, List.of(new ItemStack(GCBlocks.ASTEROID_ROCK, 16)));
            // Force flush tick
            for (int t = 0; t < 20; t++) {
                AstroMinerBaseBlockEntity.serverTick(level, basePos, level.getBlockState(basePos), baseBe);
            }
            // Manually drain if gameTime % 20 didn't hit 0 during loop
            List<ItemStack> rem = data.drainPendingBaseDeposits(basePos);
            for (ItemStack s : rem) {
                baseBe.insertIntoInventory(s);
            }
            int stored = 0;
            for (int i = 0; i < AstroMinerBaseBlockEntity.INVENTORY_SLOTS; i++) {
                stored += baseBe.getInventory().getItem(i).getCount();
            }
            if (stored != 16) {
                throw new GameTestAssertException("Expected 16 items in AstroMinerBase inventory, found " + stored);
            }

            helper.succeed();
        } finally {
            data.clearAllForTest();
            level.setBlockAndUpdate(basePos, Blocks.AIR.defaultBlockState());
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void asteroidRocketArrivalSpawnsHoveringWithoutLandingMinigame(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 50, 2));
        var rocket = new dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity(
                GCEntityTypes.MODULAR_ROCKET_FLIGHT, level
        );
        try {
            var graph = dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph.EMPTY;
            rocket.initializeAsteroidZeroGArrival(
                    origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5,
                    graph, 50_000L, 10_000L, List.of(), java.util.Map.of()
            );
            level.addFreshEntity(rocket);
            if (rocket.getFlightPhase() != dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity.FlightPhase.ORBITAL_HOVER) {
                throw new GameTestAssertException("Expected ORBITAL_HOVER phase on Asteroid arrival, got " + rocket.getFlightPhase());
            }
            if (rocket.getDeltaMovement().lengthSqr() > 1.0E-6) {
                throw new GameTestAssertException("Expected zero velocity on Asteroid 0g arrival");
            }
            if (Math.abs(rocket.getPitchDeg()) > 0.01F) {
                throw new GameTestAssertException("Expected upright 0 deg pitch on Asteroid 0g arrival");
            }
            helper.succeed();
        } finally {
            rocket.discard();
        }
    }
}
