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

package dev.galacticraft.mod.content.vehicle.mining;

import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleDerivedStats;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.api.vehicle.ai.VehicleAiState;
import dev.galacticraft.api.vehicle.ai.VehicleMissionConfig;
import dev.galacticraft.api.vehicle.ai.VehicleMissionRole;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.AstroMinerRecord;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase;
import dev.galacticraft.mod.world.gen.custom.AsteroidChunkGenerator;
import dev.galacticraft.mod.world.gen.custom.AsteroidChunkGenerator.AsteroidDescriptor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Dual-Mode Online/Offline execution engine for Autonomous Astro Miners.
 * <ul>
 *     <li><b>Online / Observed Mode</b>: When a player is in the Asteroids dimension near the miner or its
 *     Docking Base, the miner is materialized as a live {@link ModularVehicleEntity} flying in 0g and
 *     visibly mining asteroids 1-by-1 with a laser beam.</li>
 *     <li><b>Offline / Unobserved Mode</b>: When zero players are in the dimension (or far from the miner),
 *     the entity is cleanly dematerialized and simulated at 1 Hz in O(M) pure math using
 *     {@link AsteroidChunkGenerator}'s deterministic grid — zero chunk loads, zero entity ticks, and
 *     zero lag. Depleted asteroids are carved on-demand by {@link AsteroidDepletionCarver}.</li>
 * </ul>
 */
public final class AstroMinerSimulationManager {
    public static final double MATERIALIZE_RADIUS = 192.0;
    public static final int ASTEROID_SEARCH_CELL_RADIUS = 10;

    private AstroMinerSimulationManager() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(AstroMinerSimulationManager::onServerTick);
    }

    private static void onServerTick(@NotNull MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (!(level.getChunkSource().getGenerator() instanceof AsteroidChunkGenerator generator)) {
                continue;
            }
            // Run at 1 Hz (every 20 ticks) for near-zero server overhead
            if (level.getGameTime() % 20L != 0L) {
                continue;
            }
            tickDimension1Hz(level, generator);
        }
    }

    private static void tickDimension1Hz(@NotNull ServerLevel level, @NotNull AsteroidChunkGenerator generator) {
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(level);
        if (data.allMiners().isEmpty()) {
            return;
        }

        List<ServerPlayer> players = level.players();
        boolean dimensionObserved = !players.isEmpty();

        for (AstroMinerRecord record : data.allMiners()) {
            if (record.phase == SimPhase.DOCKED_IDLE || record.phase == SimPhase.PAUSED) {
                continue;
            }

            if (!dimensionObserved) {
                if (record.materialized) {
                    dematerializeMiner(level, data, record);
                }
                simulateOneSecond(level, generator, data, record);
                continue;
            }

            boolean playerNear = isAnyPlayerNear(players, record.currentX, record.currentY, record.currentZ, record.basePos);
            if (record.materialized) {
                Entity entity = level.getEntity(record.minerId);
                if (entity instanceof ModularVehicleEntity vehicle && vehicle.isAlive()) {
                    syncRecordFromEntity(record, vehicle);
                    if (!playerNear) {
                        dematerializeMiner(level, data, record);
                    }
                } else {
                    // Entity unloaded naturally because player moved away — resume offline simulation
                    record.materialized = false;
                    simulateOneSecond(level, generator, data, record);
                }
            } else if (playerNear) {
                materializeMiner(level, data, record);
            } else {
                simulateOneSecond(level, generator, data, record);
            }
        }
    }

    /**
     * Deterministically advances offline simulation for all active miners in {@code level} by {@code seconds}.
     * Used by headless GameTests and catch-up paths without forcing any chunk loads.
     */
    public static void tickOfflineSteps(
            @NotNull ServerLevel level,
            @NotNull AsteroidChunkGenerator generator,
            int seconds
    ) {
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(level);
        for (int s = 0; s < seconds; s++) {
            for (AstroMinerRecord record : data.allMiners()) {
                if (record.phase != SimPhase.DOCKED_IDLE && record.phase != SimPhase.PAUSED) {
                    simulateOneSecond(level, generator, data, record);
                }
            }
        }
    }

    private static boolean isAnyPlayerNear(
            List<ServerPlayer> players,
            double mx,
            double my,
            double mz,
            BlockPos basePos
    ) {
        double maxDistSq = MATERIALIZE_RADIUS * MATERIALIZE_RADIUS;
        for (ServerPlayer player : players) {
            if (player.distanceToSqr(mx, my, mz) <= maxDistSq) {
                return true;
            }
            if (player.distanceToSqr(basePos.getX() + 1.0, basePos.getY() + 1.0, basePos.getZ() + 1.0) <= maxDistSq) {
                return true;
            }
        }
        return false;
    }

    /**
     * Spawns a live {@link ModularVehicleEntity} in-world from the persistent {@link AstroMinerRecord}.
     */
    public static @Nullable ModularVehicleEntity materializeMiner(
            @NotNull ServerLevel level,
            @NotNull AsteroidMiningSavedData data,
            @NotNull AstroMinerRecord record
    ) {
        Entity existing = level.getEntity(record.minerId);
        if (existing instanceof ModularVehicleEntity live && live.isAlive()) {
            record.materialized = true;
            return live;
        }

        ModularVehicleEntity entity = GCEntityTypes.MODULAR_VEHICLE.create(level);
        if (entity == null) {
            return null;
        }
        entity.setUUID(record.minerId);
        entity.setPos(record.currentX, record.currentY, record.currentZ);
        entity.setConfiguration(record.configuration.withStoredEnergy(record.energyStored));
        entity.setLinkedMinerBasePos(record.basePos);
        entity.setEngineRunning(true);

        // Restore onboard cargo into entity inventory
        entity.clearCargoInventory();
        for (ItemStack stack : record.onboardCargo) {
            entity.insertIntoCargo(stack.copy());
        }

        // Configure AI mission for autonomous asteroid mining
        VehicleMissionConfig mission = new VehicleMissionConfig(
                true,
                VehicleMissionRole.ASTEROID_MINER,
                List.of(),
                java.util.Optional.of(record.basePos),
                dev.galacticraft.api.vehicle.ai.CargoLoadCondition.FULL,
                96,
                true,
                true,
                16.0,
                "",
                0
        );
        entity.setMissionConfig(mission);
        entity.setAiState(VehicleAiState.TRANSIT);

        if (level.addFreshEntity(entity)) {
            record.materialized = true;
            data.setDirty();
            return entity;
        }
        return null;
    }

    /**
     * Snapshots a live {@link ModularVehicleEntity} back into {@link AstroMinerRecord} and removes
     * the entity cleanly so zero chunks remain force-loaded during Offline Simulation.
     */
    public static void dematerializeMiner(
            @NotNull ServerLevel level,
            @NotNull AsteroidMiningSavedData data,
            @NotNull AstroMinerRecord record
    ) {
        Entity entity = level.getEntity(record.minerId);
        if (entity instanceof ModularVehicleEntity vehicle) {
            syncRecordFromEntity(record, vehicle);
            vehicle.discard();
        }
        record.materialized = false;
        data.setDirty();
    }

    public static void syncRecordFromEntity(@NotNull AstroMinerRecord record, @NotNull ModularVehicleEntity vehicle) {
        record.currentX = vehicle.getX();
        record.currentY = vehicle.getY();
        record.currentZ = vehicle.getZ();
        record.configuration = vehicle.getConfiguration();
        record.energyStored = vehicle.getStoredEnergy();
        record.onboardCargo.clear();
        for (ItemStack stack : vehicle.snapshotCargoInventory()) {
            if (!stack.isEmpty()) {
                record.onboardCargo.add(stack.copy());
            }
        }
    }

    private static void simulateOneSecond(
            @NotNull ServerLevel level,
            @NotNull AsteroidChunkGenerator generator,
            @NotNull AsteroidMiningSavedData data,
            @NotNull AstroMinerRecord record
    ) {
        VehicleDerivedStats stats = VehicleRegistry.computeStats(record.configuration);
        double speedBps = Math.max(5.0, stats.maxSpeedBlocksPerTick() * 20.0);
        double miningBps = Math.max(8.0, stats.miningBlocksPerSecond());
        double energyPerBlock = Math.max(8.0, stats.miningEnergyPerBlock());
        long rtgIncome = stats.hasRtgTrickle() ? 60L : 0L;
        long energyCap = Math.max(10_000L, stats.energyCapacity());

        record.energyStored = Math.min(energyCap, record.energyStored + rtgIncome);
        record.lastSimTick = level.getGameTime();

        switch (record.phase) {
            case TRANSIT_TO_ASTEROID -> {
                AsteroidDescriptor target = resolveOrPickTarget(generator, data, record);
                if (target == null) {
                    record.phase = SimPhase.RETURNING_TO_BASE;
                    data.setDirty();
                    return;
                }
                double dx = target.centerX() - record.currentX;
                double dy = target.centerY() - record.currentY;
                double dz = target.centerZ() - record.currentZ;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                double standoff = target.radius() + 6.0;
                if (dist <= standoff) {
                    record.phase = SimPhase.MINING_ASTEROID;
                    data.setDirty();
                } else {
                    double step = Math.min(dist - standoff, speedBps);
                    record.currentX += (dx / dist) * step;
                    record.currentY += (dy / dist) * step;
                    record.currentZ += (dz / dist) * step;
                    record.energyStored = Math.max(0L, record.energyStored - 45L);
                    if (record.energyStored < energyCap / 10L) {
                        record.phase = SimPhase.RETURNING_TO_BASE;
                        data.setDirty();
                    }
                }
            }
            case MINING_ASTEROID -> {
                AsteroidDescriptor target = resolveOrPickTarget(generator, data, record);
                if (target == null) {
                    record.phase = SimPhase.TRANSIT_TO_ASTEROID;
                    return;
                }
                int blocksThisSec = Math.min(record.targetBlocksRemaining, Math.max(1, (int) Math.round(miningBps)));
                long cost = (long) Math.ceil(blocksThisSec * energyPerBlock);
                if (record.energyStored < cost) {
                    record.phase = SimPhase.RETURNING_TO_BASE;
                    data.setDirty();
                    return;
                }
                record.energyStored -= cost;
                record.targetBlocksRemaining = Math.max(0, record.targetBlocksRemaining - blocksThisSec);
                record.totalBlocksMined += blocksThisSec;

                List<ItemStack> drops = AsteroidChunkGenerator.simulateAsteroidYield(target, level.random, blocksThisSec);
                boolean allFit = true;
                for (ItemStack drop : drops) {
                    if (!record.addOnboardItem(drop)) {
                        allFit = false;
                    }
                }

                // Update top-down partial depletion cutoff Y so returning players see partial excavation
                if (record.targetBlocksRemaining <= 0) {
                    data.markCellDepleted(target.cellKey());
                    record.targetCellKey = AsteroidMiningSavedData.NO_TARGET_CELL;
                    record.targetBlocksRemaining = 0;
                    record.targetTotalBlocks = 0;
                    record.asteroidsCompleted++;
                    record.phase = (!allFit || record.isCargoFull()) ? SimPhase.RETURNING_TO_BASE : SimPhase.TRANSIT_TO_ASTEROID;
                    data.setDirty();
                } else {
                    double progress = 1.0 - ((double) record.targetBlocksRemaining / Math.max(1, record.targetTotalBlocks));
                    int cutoffY = Mth.floor(Mth.lerp(progress, target.maxY(), target.minY()));
                    data.updatePartialCutoffY(target.cellKey(), cutoffY);
                    if (!allFit || record.isCargoFull()) {
                        record.phase = SimPhase.RETURNING_TO_BASE;
                        data.setDirty();
                    }
                }
            }
            case RETURNING_TO_BASE -> {
                double bx = record.basePos.getX() + 1.0;
                double by = record.basePos.getY() + 2.5;
                double bz = record.basePos.getZ() + 1.0;
                double dx = bx - record.currentX;
                double dy = by - record.currentY;
                double dz = bz - record.currentZ;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist <= 4.0) {
                    record.currentX = bx;
                    record.currentY = by;
                    record.currentZ = bz;
                    record.phase = SimPhase.UNLOADING;
                    data.setDirty();
                } else {
                    double step = Math.min(dist, speedBps);
                    record.currentX += (dx / dist) * step;
                    record.currentY += (dy / dist) * step;
                    record.currentZ += (dz / dist) * step;
                    record.energyStored = Math.max(0L, record.energyStored - 35L);
                }
            }
            case UNLOADING -> {
                if (!record.onboardCargo.isEmpty()) {
                    List<ItemStack> toDeposit = new ArrayList<>(record.onboardCargo);
                    record.onboardCargo.clear();
                    data.addPendingBaseDeposit(record.basePos, toDeposit);
                }
                // Gradually recharge offline from the base (or depot solar trickle if unloaded) at 10,000 E/s
                long needed = Math.max(0L, energyCap - record.energyStored);
                if (needed > 0L) {
                    long step = Math.min(10_000L, needed);
                    if (level.isLoaded(record.basePos)
                            && level.getBlockEntity(record.basePos) instanceof dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity baseBe) {
                        long pulled = baseBe.extractEnergyForMiner(step);
                        record.energyStored += pulled;
                        if (pulled == 0L && record.energyStored < (long) (energyCap * 0.40)) {
                            record.phase = SimPhase.LOW_POWER;
                            data.setDirty();
                            return;
                        }
                    } else {
                        record.energyStored += step;
                    }
                }
                if (record.energyStored >= (long) (energyCap * 0.95)) {
                    record.phase = SimPhase.TRANSIT_TO_ASTEROID;
                }
                data.setDirty();
            }
            case LOW_POWER -> {
                if (level.isLoaded(record.basePos)
                        && level.getBlockEntity(record.basePos) instanceof dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity baseBe
                        && baseBe.getStoredEnergy() > 0L) {
                    record.phase = SimPhase.UNLOADING;
                    data.setDirty();
                }
            }
            default -> {
                // DOCKED_IDLE, PAUSED, LOW_POWER
            }
        }
    }

    private static @Nullable AsteroidDescriptor resolveOrPickTarget(
            @NotNull AsteroidChunkGenerator generator,
            @NotNull AsteroidMiningSavedData data,
            @NotNull AstroMinerRecord record
    ) {
        if (record.targetCellKey != AsteroidMiningSavedData.NO_TARGET_CELL
                && !data.isCellDepleted(record.targetCellKey)) {
            int cx = AsteroidChunkGenerator.unpackCellX(record.targetCellKey);
            int cy = AsteroidChunkGenerator.unpackCellY(record.targetCellKey);
            int cz = AsteroidChunkGenerator.unpackCellZ(record.targetCellKey);
            AsteroidDescriptor existing = generator.getAsteroidInCell(cx, cy, cz);
            if (existing != null) {
                if (record.targetTotalBlocks <= 0) {
                    record.targetTotalBlocks = existing.estimatedVolume();
                    record.targetBlocksRemaining = existing.estimatedVolume();
                }
                return existing;
            }
        }

        AsteroidDescriptor next = generator.findNearestAsteroid(
                record.basePos, ASTEROID_SEARCH_CELL_RADIUS, data.depletedCells()
        );
        if (next == null) {
            record.targetCellKey = AsteroidMiningSavedData.NO_TARGET_CELL;
            return null;
        }
        record.targetCellKey = next.cellKey();
        record.targetCenterX = next.centerX();
        record.targetCenterY = next.centerY();
        record.targetCenterZ = next.centerZ();
        record.targetTotalBlocks = next.estimatedVolume();
        record.targetBlocksRemaining = next.estimatedVolume();
        data.setDirty();
        return next;
    }

    /**
     * Registers or updates a docked miner record when linked to an Astro Miner Docking Base.
     */
    public static @NotNull AstroMinerRecord registerOrUpdateMiner(
            @NotNull ServerLevel level,
            @NotNull UUID minerId,
            @NotNull BlockPos basePos,
            @NotNull VehicleConfiguration config,
            @NotNull SimPhase initialPhase
    ) {
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(level);
        AstroMinerRecord existing = data.getMiner(minerId);
        if (existing == null) {
            existing = new AstroMinerRecord(minerId, basePos, config);
        } else {
            existing.basePos = basePos.immutable();
            existing.configuration = config;
        }
        existing.phase = initialPhase;
        data.putMiner(existing);
        return existing;
    }
}
