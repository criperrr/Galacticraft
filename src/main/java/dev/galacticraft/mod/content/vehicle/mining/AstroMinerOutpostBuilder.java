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
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity;
import dev.galacticraft.mod.content.block.machine.AstroMinerBaseBlock;
import dev.galacticraft.mod.content.block.machine.AstroMinerBasePartBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.AstroMinerRecord;
import dev.galacticraft.mod.content.vehicle.mining.AsteroidMiningSavedData.SimPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Automatically constructs a compact, self-powered 5x5 orbital mining depot station in vacuum
 * whenever a player deploys a packed {@code CHASSIS_ASTRO_MINER} from a rocket, placing the
 * {@code 2x2x2} {@link AstroMinerBaseBlock} docking hub, corner beacon lights, and solar array
 * trim, then linking and launching the Astro Miner immediately.
 */
public final class AstroMinerOutpostBuilder {
    public static final long INITIAL_DEPOT_ENERGY = 150_000L;

    public record DeploymentResult(
            @NotNull BlockPos basePos,
            @NotNull ModularVehicleEntity miner
    ) {
    }

    private AstroMinerOutpostBuilder() {
    }

    /**
     * Builds the 5x5 mini orbital depot station near {@code anchorPos}, links the Astro Miner
     * configuration to the new {@link AstroMinerBaseBlockEntity}, and spawns the live miner
     * hovering above the pad ready to mine asteroids 1-by-1 and deposit cargo into the station.
     */
    public static @Nullable DeploymentResult buildOutpostAndLaunchMiner(
            @NotNull ServerLevel level,
            @NotNull BlockPos anchorPos,
            @NotNull VehicleConfiguration minerConfig
    ) {
        BlockPos basePos = findClearOutpostOrigin(level, anchorPos);
        if (basePos == null) {
            return null;
        }

        // 1. Construct 5x5 reinforced aerospace platform deck underneath the 2x2x2 docking base
        BlockState centerDeck = GCBlocks.TIN_DECORATION.block().defaultBlockState();
        BlockState outerDeck = GCBlocks.DARK_DECORATION.block().defaultBlockState();
        BlockState beacon = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState solarTrim = Blocks.DAYLIGHT_DETECTOR.defaultBlockState();

        for (int dx = -2; dx <= 3; dx++) {
            for (int dz = -2; dz <= 3; dz++) {
                // Keep a clean 6x6 symmetric ring centered on the 2x2 base ([0..1] x [0..1])
                BlockPos deckPos = basePos.offset(dx, -1, dz);
                boolean isCorner = (dx == -2 || dx == 3) && (dz == -2 || dz == 3);
                boolean isOuterEdge = dx == -2 || dx == 3 || dz == -2 || dz == 3;
                BlockState state = isCorner ? beacon : (isOuterEdge ? outerDeck : centerDeck);
                if (level.getBlockState(deckPos).canBeReplaced()) {
                    level.setBlock(deckPos, state, Block.UPDATE_ALL);
                }
            }
        }

        // 2. Decorative solar wings on left & right edges of the platform
        for (int dz = 0; dz <= 1; dz++) {
            BlockPos westSolar = basePos.offset(-2, 0, dz);
            BlockPos eastSolar = basePos.offset(3, 0, dz);
            if (level.getBlockState(westSolar).canBeReplaced()) {
                level.setBlock(westSolar, solarTrim, Block.UPDATE_ALL);
            }
            if (level.getBlockState(eastSolar).canBeReplaced()) {
                level.setBlock(eastSolar, solarTrim, Block.UPDATE_ALL);
            }
        }

        // 3. Place the 2x2x2 Astro Miner Docking Base master + 7 proxy blocks (open bay facing NORTH)
        Direction bayFacing = Direction.NORTH;
        level.setBlock(
                basePos,
                GCBlocks.ASTRO_MINER_BASE.defaultBlockState().setValue(AstroMinerBaseBlock.FACING, bayFacing),
                Block.UPDATE_ALL
        );
        BlockState partBase = GCBlocks.ASTRO_MINER_BASE_PART.defaultBlockState()
                .setValue(AstroMinerBasePartBlock.FACING, bayFacing);
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = 0; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    level.setBlock(
                            basePos.offset(dx, dy, dz),
                            partBase
                                    .setValue(AstroMinerBasePartBlock.OFFSET_X, dx)
                                    .setValue(AstroMinerBasePartBlock.OFFSET_Y, dy)
                                    .setValue(AstroMinerBasePartBlock.OFFSET_Z, dz),
                            Block.UPDATE_ALL
                    );
                }
            }
        }

        if (!(level.getBlockEntity(basePos) instanceof AstroMinerBaseBlockEntity baseBe)) {
            return null;
        }
        baseBe.setStoredEnergy(INITIAL_DEPOT_ENERGY);

        // 4. Link miner configuration, persist record, and materialize live Astro Miner emerging from bay mouth
        UUID minerId = baseBe.linkMinerConfiguration(level, minerConfig, SimPhase.TRANSIT_TO_ASTEROID);
        AsteroidMiningSavedData data = AsteroidMiningSavedData.get(level);
        AstroMinerRecord record = data.getMiner(minerId);
        if (record == null) {
            return null;
        }
        record.currentX = basePos.getX() + 1.0 + bayFacing.getStepX() * 2.8;
        record.currentY = basePos.getY() + 0.55;
        record.currentZ = basePos.getZ() + 1.0 + bayFacing.getStepZ() * 2.8;

        ModularVehicleEntity miner = AstroMinerSimulationManager.materializeMiner(level, data, record);
        if (miner == null) {
            return null;
        }

        level.playSound(null, basePos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.1F, 1.15F);
        level.sendParticles(
                ParticleTypes.CLOUD,
                basePos.getX() + 1.0, basePos.getY() + 1.5, basePos.getZ() + 1.0,
                24, 1.8, 0.8, 1.8, 0.04
        );
        return new DeploymentResult(basePos, miner);
    }

    private static @Nullable BlockPos findClearOutpostOrigin(@NotNull ServerLevel level, @NotNull BlockPos anchor) {
        int[][] offsets = {
                {0, 0, 0},
                {4, 0, 0},
                {-4, 0, 0},
                {0, 0, 4},
                {0, 0, -4},
                {0, 4, 0},
                {0, -4, 0}
        };
        for (int[] off : offsets) {
            BlockPos cand = anchor.offset(off[0], off[1], off[2]);
            if (cand.getY() <= level.getMinBuildHeight() + 4 || cand.getY() >= level.getMaxBuildHeight() - 8) {
                continue;
            }
            if (isVolumeClearForBase(level, cand)) {
                return cand;
            }
        }
        return anchor;
    }

    private static boolean isVolumeClearForBase(@NotNull ServerLevel level, @NotNull BlockPos basePos) {
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = 0; dz <= 1; dz++) {
                    if (!level.getBlockState(basePos.offset(dx, dy, dz)).canBeReplaced()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
