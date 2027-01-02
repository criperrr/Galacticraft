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

import dev.galacticraft.api.fluid.FluidData;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.impl.internal.accessor.ChunkOxygenAccessor;
import dev.galacticraft.impl.internal.accessor.ChunkOxygenSyncer;
import dev.galacticraft.impl.network.s2c.OxygenUpdatePayload;
import dev.galacticraft.machinelib.api.gametest.annotation.TestSuite;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
import dev.galacticraft.mod.content.entity.ParachestEntity;
import dev.galacticraft.mod.content.entity.vehicle.LanderEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.OxygenTankItem;
import dev.galacticraft.mod.storage.PlaceholderItemStorage;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

import static dev.galacticraft.api.component.GCDataComponents.FLUID_DATA;

@TestSuite("wave1_crash_regression")
public final class Wave1CrashRegressionTestSuite implements GalacticraftGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void gasCompressorPartialTankFillDoesNotCrash(GameTestHelper context) {
        BlockPos pos = new BlockPos(1, 2, 1);
        context.setBlock(pos, GCBlocks.CRYOGENIC_GAS_PLANT.defaultBlockState());
        CryogenicGasPlantBlockEntity be = context.getBlockEntity(pos);
        be.energyStorage().setEnergy(be.energyStorage().getCapacity());
        try (Transaction tx = Transaction.openOuter()) {
            be.fluidStorage().slot(CryogenicGasPlantBlockEntity.GAS_INPUT_TANK)
                    .insert(Gases.OXYGEN, DataComponentPatch.EMPTY, FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }

        // Pre-fill an oxygen tank partially and place it in TANK_FILL_SLOT to verify
        // sequential transactions in CryogenicGasPlantBlockEntity transfer gas without crashing
        OxygenTankItem tankItem = (OxygenTankItem) GCItems.SMALL_OXYGEN_TANK;
        PlaceholderItemStorage placeholder = new PlaceholderItemStorage();
        placeholder.setItem(tankItem);
        try (Transaction tx = Transaction.openOuter()) {
            ContainerItemContext.ofSingleSlot(placeholder)
                    .find(FluidStorage.ITEM)
                    .insert(FluidVariant.of(Gases.OXYGEN), 1000L, tx);
            tx.commit();
        }
        ItemStack partialTank = placeholder.variant.toStack();
        long initialAmount = OxygenTankItem.getStorage(partialTank).getAmount();
        be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT).set(partialTank.getItem(), partialTank.getComponentsPatch(), 1);

        context.runAfterDelay(5, () -> {
            var slot = be.itemStorage().slot(CryogenicGasPlantBlockEntity.TANK_FILL_SLOT);
            ItemStack after = new ItemStack(slot.getResource(), 1);
            after.applyComponents(slot.getComponents());
            long amount = OxygenTankItem.getStorage(after).getAmount();
            if (amount <= initialAmount) {
                context.fail("Expected oxygen tank to gain gas without nested transaction crash (before=" + initialAmount + ", after=" + amount + ")");
            }
            context.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void oxygenSyncTracksHighAltitudeSectionsWithoutTruncation(GameTestHelper context) {
        BlockPos base = context.absolutePos(new BlockPos(2, 2, 2));
        LevelChunk chunk = context.getLevel().getChunkAt(base);
        int localX = base.getX() & 15;
        int localZ = base.getZ() & 15;
        int ySection15 = chunk.getMinBuildHeight() + (15 * 16) + 4;
        int ySection17 = chunk.getMinBuildHeight() + (17 * 16) + 4;

        ChunkOxygenAccessor accessor = (ChunkOxygenAccessor) chunk;
        ChunkOxygenSyncer syncer = (ChunkOxygenSyncer) chunk;
        // Drain any preexisting dirty flags
        syncer.galacticraft$syncOxygenPacketsToClient();

        accessor.galacticraft$setInverted(localX, ySection15, localZ, true);
        accessor.galacticraft$setInverted(localX, ySection17, localZ, true);

        OxygenUpdatePayload.OxygenData[] packet = syncer.galacticraft$syncOxygenPacketsToClient();
        if (packet == null || packet.length != 2) {
            context.fail("Expected exactly 2 dirty sections (15 and 17), got: " + (packet == null ? "null" : packet.length));
        }
        boolean found15 = false;
        boolean found17 = false;
        for (OxygenUpdatePayload.OxygenData datum : packet) {
            int idx = Byte.toUnsignedInt(datum.section());
            if (idx == 15) found15 = true;
            if (idx == 17) found17 = true;
        }
        if (!found15 || !found17) {
            context.fail("Missing expected sections in oxygen sync packet: found15=" + found15 + ", found17=" + found17);
        }

        // Cleanup
        accessor.galacticraft$setInverted(localX, ySection15, localZ, false);
        accessor.galacticraft$setInverted(localX, ySection17, localZ, false);
        syncer.galacticraft$syncOxygenPacketsToClient();
        context.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void parachestZeroFuelDoesNotCrash(GameTestHelper context) {
        BlockPos floor = new BlockPos(2, 1, 2);
        context.setBlock(floor, Blocks.STONE.defaultBlockState());
        BlockPos abs = context.absolutePos(new BlockPos(2, 2, 2));

        NonNullList<ItemStack> cargo = NonNullList.withSize(2, ItemStack.EMPTY);
        cargo.set(0, new ItemStack(GCItems.TIN_INGOT, 3));
        ParachestEntity entity = new ParachestEntity(GCEntityTypes.PARACHEST, context.getLevel(), cargo, DyeColor.BLUE, 0L);
        entity.setPos(abs.getX() + 0.5, abs.getY() + 0.1, abs.getZ() + 0.5);
        context.getLevel().addFreshEntity(entity);

        context.runAfterDelay(15, () -> {
            context.assertBlockPresent(GCBlocks.PARACHEST, new BlockPos(2, 2, 2));
            context.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void landerFullCanisterDoesNotCrash(GameTestHelper context) {
        BlockPos abs = context.absolutePos(new BlockPos(2, 3, 2));
        LanderEntity lander = new LanderEntity(GCEntityTypes.LANDER, context.getLevel());
        lander.setPos(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
        ItemStack fullCanister = new ItemStack(GCItems.FLUID_CANISTER);
        fullCanister.set(FLUID_DATA, new FluidData(FluidVariant.of(GCFluids.FUEL), FluidConstants.BUCKET));
        lander.setItem(lander.getContainerSize() - 1, fullCanister);
        context.getLevel().addFreshEntity(lander);

        context.runAfterDelay(5, () -> {
            lander.discard();
            context.succeed();
        });
    }
}
