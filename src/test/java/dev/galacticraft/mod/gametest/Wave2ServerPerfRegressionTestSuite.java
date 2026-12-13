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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.impl.internal.accessor.ChunkSectionOxygenAccessor;
import dev.galacticraft.machinelib.api.gametest.annotation.TestSuite;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.block.entity.machine.BasicSolarPanelBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.CompressorBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.OxygenBubbleDistributorBlockEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.entity.vehicle.VehiclePartEntity;
import dev.galacticraft.mod.gravity.GravityMode;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@TestSuite("wave2_server_perf_regression")
public final class Wave2ServerPerfRegressionTestSuite implements GalacticraftGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "wave2Perf")
    public void oxygenUnloadedChunkGuardAndSectionBitSetNullCleanup(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        int farChunkX = 18_000;
        int farChunkZ = 18_000;
        int farX = farChunkX << 4;
        int farZ = farChunkZ << 4;

        if (level.hasChunk(farChunkX, farChunkZ)) {
            context.fail("Precondition failed: far chunk should not be loaded");
        }
        level.isBreathable(farX, 70, farZ);
        level.setBreathable(farX, 70, farZ, false);
        if (level.hasChunk(farChunkX, farChunkZ)) {
            context.fail("LevelMixin#isBreathable/setBreathable must NEVER force synchronous chunk loading");
        }

        // Verify LevelChunkSectionMixin clears empty BitSet to null and getSerializedSize matches write()
        BlockPos absPos = context.absolutePos(new BlockPos(2, 2, 2));
        LevelChunk chunk = level.getChunkAt(absPos);
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(absPos.getY()));
        ChunkSectionOxygenAccessor accessor = (ChunkSectionOxygenAccessor) section;
        accessor.galacticraft$setBits(null);

        accessor.galacticraft$setInverted(517, true);
        byte[] snapshot = accessor.galacticraft$toByteArray();
        if (accessor.galacticraft$isEmpty() || accessor.galacticraft$getBits() == null || snapshot == null || snapshot.length == 0) {
            context.fail("Expected non-empty BitSet and byte[] snapshot after setting inverted oxygen bit");
        }

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        section.write(buf);
        int expectedSize = section.getSerializedSize();
        if (buf.writerIndex() != expectedSize) {
            context.fail("LevelChunkSection.getSerializedSize() (" + expectedSize + ") did not match actual bytes written (" + buf.writerIndex() + ")");
        }

        accessor.galacticraft$setInverted(517, false);
        if (!accessor.galacticraft$isEmpty() || accessor.galacticraft$getBits() != null || accessor.galacticraft$toByteArray() != null) {
            context.fail("Clearing last oxygen bit must null out BitSet and byte[] snapshot to avoid retaining memory");
        }

        context.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "wave2Perf")
    public void bubbleDistributorPreservesExternalOxygenAndCleansUpOnRemoval(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        boolean prevDefault = level.getDefaultBreathable();
        level.setDefaultBreathable(false);
        try {
            BlockPos relCenter = new BlockPos(3, 2, 3);
            BlockPos absCenter = context.absolutePos(relCenter);
            BlockPos absOutside = absCenter.offset(4, 0, 0);

            // Simulate an external Oxygen Sealer keeping a block outside bubble radius breathable
            level.setBreathable(absOutside, true);

            context.setBlock(relCenter, GCBlocks.OXYGEN_BUBBLE_DISTRIBUTOR.defaultBlockState());
            OxygenBubbleDistributorBlockEntity be = context.getBlockEntity(relCenter);
            be.energyStorage().setEnergy(be.energyStorage().getCapacity());
            try (Transaction tx = Transaction.openOuter()) {
                be.fluidStorage().slot(OxygenBubbleDistributorBlockEntity.OXYGEN_TANK)
                        .insert(Gases.OXYGEN, DataComponentPatch.EMPTY, FluidConstants.BUCKET * 10, tx);
                tx.commit();
            }
            be.setTargetSize((byte) 2);
            be.setSize(2.0);
            be.distributeOxygenToArea(2.0, true);

            if (!level.isBreathable(absCenter.offset(1, 0, 0))) {
                context.fail("Expected interior bubble block to be breathable");
            }
            if (!level.isBreathable(absOutside)) {
                context.fail("Bubble distributor must NEVER overwrite external oxygen outside its radius");
            }

            // Removal must de-oxygenate the entire bubble interior
            context.setBlock(relCenter, Blocks.AIR.defaultBlockState());
            if (level.isBreathable(absCenter.offset(1, 0, 0))) {
                context.fail("Removing bubble distributor must clear interior breathable blocks");
            }
            if (!level.isBreathable(absOutside)) {
                context.fail("Removing bubble distributor must not clear unrelated external breathable blocks");
            }
            level.setBreathable(absOutside, false);
            context.succeed();
        } finally {
            level.setDefaultBreathable(prevDefault);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "wave2Perf")
    public void gravityNormalizerSealsSmallRoomAndRejectsUnsealedSpace(GameTestHelper context) {
        // Build a sealed 3x3x3 hollow box around (2, 3, 2) with normalizer on floor
        for (int x = 0; x <= 4; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 0; z <= 4; z++) {
                    boolean shell = x == 0 || x == 4 || y == 1 || y == 5 || z == 0 || z == 4;
                    context.setBlock(new BlockPos(x, y, z), shell ? Blocks.IRON_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockPos normalizerPos = new BlockPos(2, 2, 2);
        context.setBlock(normalizerPos, GCBlocks.GRAVITY_NORMALIZER.defaultBlockState());
        GravityNormalizerBlockEntity be = context.getBlockEntity(normalizerPos);
        be.energyStorage().setEnergy(be.energyStorage().getCapacity());
        be.applyConfiguration(GravityMode.SEALED_FLOOD_FILL.id(), 1.0F, 12.0F, false, true);

        context.runAfterDelay(3, () -> {
            if (!be.isFloodFillSealed() || be.getActiveVolume() <= 0) {
                context.fail("Expected sealed room to succeed flood-fill (sealed=" + be.isFloodFillSealed() + ", vol=" + be.getActiveVolume() + ")");
            }
            // Breach wall and mark dirty via reconfiguration -> must become unsealed without hanging
            context.setBlock(new BlockPos(4, 3, 2), Blocks.AIR.defaultBlockState());
            be.applyConfiguration(GravityMode.SEALED_FLOOD_FILL.id(), 1.2F, 12.0F, false, true);
        });

        context.runAfterDelay(6, () -> {
            if (be.isFloodFillSealed()) {
                context.fail("Expected breached room to fail flood-fill and enter unsealed cooldown");
            }
            // Patch wall and immediately reconfigure -> must reset cooldown and re-seal immediately!
            context.setBlock(new BlockPos(4, 3, 2), Blocks.IRON_BLOCK.defaultBlockState());
            be.applyConfiguration(GravityMode.SEALED_FLOOD_FILL.id(), 1.0F, 12.0F, false, true);
        });

        context.runAfterDelay(9, () -> {
            if (!be.isFloodFillSealed()) {
                context.fail("Reconfiguring after patching wall must reset unsealed retry cooldown and re-seal immediately");
            }
            context.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "wave2Perf")
    public void vehicleWearAndEnergyMutationsDoNotRespawnChildHitboxes(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        Vec3 spawnPos = context.absoluteVec(new Vec3(3.5, 2.0, 3.5));

        ModularVehicleEntity vehicle = GCEntityTypes.MODULAR_VEHICLE.create(level);
        if (vehicle == null) {
            context.fail("Failed to create ModularVehicleEntity");
            return;
        }
        VehicleConfiguration baseCfg = new VehicleConfiguration(
                VehicleRegistry.CHASSIS_UTILITY_BUGGY,
                Map.of(
                        "battery", VehicleRegistry.PART_BATTERY_BANK,
                        "motor_front", VehicleRegistry.PART_LOX_ENGINE,
                        "wheel_fl", VehicleRegistry.PART_STANDARD_WHEELS,
                        "wheel_fr", VehicleRegistry.PART_STANDARD_WHEELS,
                        "wheel_rl", VehicleRegistry.PART_STANDARD_WHEELS,
                        "wheel_rr", VehicleRegistry.PART_STANDARD_WHEELS
                ),
                0xFFFFFF,
                15_000L,
                0L
        );
        vehicle.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        vehicle.setConfiguration(baseCfg);
        level.addFreshEntity(vehicle);

        AABB search = vehicle.getBoundingBox().inflate(8.0);
        List<VehiclePartEntity> initialParts = level.getEntitiesOfClass(
                VehiclePartEntity.class, search, p -> p.is(vehicle)
        );
        if (initialParts.isEmpty()) {
            context.fail("Expected utility buggy chassis to spawn child VehiclePartEntity hitboxes");
            return;
        }
        Set<Integer> initialIds = initialParts.stream().map(VehiclePartEntity::getId).collect(Collectors.toSet());

        // 1. Mutate energy via live DATA_STORED_ENERGY channel (no DATA_CONFIG broadcast, no hitbox respawn)
        if (!vehicle.consumeEnergy(2_500L)) {
            context.fail("Expected consumeEnergy(2500) to succeed");
            return;
        }
        if (vehicle.getStoredEnergy() != 12_500L || vehicle.getConfiguration().storedEnergy() != 12_500L) {
            context.fail("Expected live storedEnergy=12500 on both getStoredEnergy() and getConfiguration().storedEnergy()");
            return;
        }

        // 2. Mutate part wear via setConfiguration (same chassis/size -> must NOT discard/respawn child hitboxes)
        vehicle.setConfiguration(vehicle.getConfiguration().withPartWear("motor_front", 72.0F));
        List<VehiclePartEntity> afterParts = level.getEntitiesOfClass(
                VehiclePartEntity.class, search, p -> p.is(vehicle)
        );
        Set<Integer> afterIds = afterParts.stream().map(VehiclePartEntity::getId).collect(Collectors.toSet());
        if (!initialIds.equals(afterIds)) {
            context.fail("Part wear update must NOT respawn child VehiclePartEntity hitboxes (before=" + initialIds + ", after=" + afterIds + ")");
        }
        if (vehicle.getStoredEnergy() != 12_500L || vehicle.getConfiguration().storedEnergy() != 12_500L) {
            context.fail("Stored energy must remain preserved after wear update");
        }

        vehicle.discard();
        context.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "wave2Perf")
    public void machineEfficiencyCacheInvalidatesAndSolarZeroesGenerationWhenFull(GameTestHelper context) {
        BlockPos compPos = new BlockPos(1, 2, 1);
        context.setBlock(compPos, GCBlocks.COMPRESSOR.defaultBlockState());
        CompressorBlockEntity comp = context.getBlockEntity(compPos);
        MachineMaintenanceHost host = (MachineMaintenanceHost) comp;
        host.gc$initializeComponentsForPlacement(GCModDifficulty.NORMAL);

        float fullEff = host.gc$getMaintenanceEfficiency(GCModDifficulty.NORMAL);
        if (Math.abs(fullEff - 1.0F) > 0.001F) {
            context.fail("Expected pristine efficiency 1.0F, got " + fullEff);
        }

        host.gc$applyMaintenanceWear(80.0F, GCModDifficulty.NORMAL);
        float wornEff = host.gc$getMaintenanceEfficiency(GCModDifficulty.NORMAL);
        if (wornEff >= 0.99F) {
            context.fail("Expected efficiency cache invalidation after wear (got " + wornEff + ")");
        }

        host.gc$clearInstalledComponents();
        float emptyEff = host.gc$getMaintenanceEfficiency(GCModDifficulty.NORMAL);
        if (emptyEff > 0.001F) {
            context.fail("Expected efficiency cache invalidation to 0.0F after clearing components (got " + emptyEff + ")");
        }

        // Verify solar panel zeroes currentEnergyGeneration when capacitor is full
        BlockPos solarPos = new BlockPos(3, 2, 1);
        context.setBlock(solarPos, GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState());
        BasicSolarPanelBlockEntity solar = context.getBlockEntity(solarPos);
        solar.currentEnergyGeneration = 44L;
        solar.energyStorage().setEnergy(solar.energyStorage().getCapacity());

        context.runAfterDelay(3, () -> {
            if (solar.getCurrentEnergyGeneration() != 0L) {
                context.fail("Expected solar panel currentEnergyGeneration == 0 when capacitor full, got " + solar.getCurrentEnergyGeneration());
            }
            context.succeed();
        });
    }
}
