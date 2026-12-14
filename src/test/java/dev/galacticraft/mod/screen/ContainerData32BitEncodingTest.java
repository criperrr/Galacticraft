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

package dev.galacticraft.mod.screen;

import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.AstroMinerBaseBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.BeamReceiverBlockEntity;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Verifies that 32-bit lo/hi {@link ContainerData} split encodings in {@link AstroMinerBaseMenu}
 * and {@link BeamNodeMenu} survive vanilla Minecraft's signed 16-bit ({@code short}) wire sync
 * without sign-extension corruption or 32,767 truncation.
 */
class ContainerData32BitEncodingTest {
    private static final int[] BOUNDARY_VALUES = {
            0, 1, 32_767, 32_768, 65_535, 65_536, 120_000, 1_234_567, Integer.MAX_VALUE
    };

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        GCBlocks.register();
        assertNotNull(GCBlockEntityTypes.ASTRO_MINER_BASE);
    }

    @Test
    void astroMinerBaseContainerDataSurvives16BitWireTruncation() throws Exception {
        AstroMinerBaseBlockEntity be = new AstroMinerBaseBlockEntity(BlockPos.ZERO, GCBlocks.ASTRO_MINER_BASE.defaultBlockState());
        ContainerData serverData = be.getContainerData();
        assertEquals(AstroMinerBaseBlockEntity.CONTAINER_DATA_COUNT, serverData.getCount());
        assertEquals(10, serverData.getCount());

        Field minedField = AstroMinerBaseBlockEntity.class.getDeclaredField("syncedBlocksMined");
        minedField.setAccessible(true);
        Field depositsField = AstroMinerBaseBlockEntity.class.getDeclaredField("syncedPendingDeposits");
        depositsField.setAccessible(true);

        SimpleContainerData clientWire = new SimpleContainerData(AstroMinerBaseBlockEntity.CONTAINER_DATA_COUNT);

        for (int value : BOUNDARY_VALUES) {
            minedField.setInt(be, value);
            depositsField.setInt(be, value);

            // Simulate vanilla ClientboundContainerSetDataPacket signed 16-bit short truncation
            for (int i = 0; i < serverData.getCount(); i++) {
                clientWire.set(i, (short) serverData.get(i));
            }

            int reconstructedMined = ((clientWire.get(6) & 0xFFFF) << 16) | (clientWire.get(5) & 0xFFFF);
            int reconstructedDeposits = ((clientWire.get(9) & 0xFFFF) << 16) | (clientWire.get(8) & 0xFFFF);
            assertEquals(value, reconstructedMined, "syncedBlocksMined corrupted at value " + value);
            assertEquals(value, reconstructedDeposits, "syncedPendingDeposits corrupted at value " + value);
        }
    }

    @Test
    void beamNodeMenuBufferedEnergySurvives16BitWireTruncation() throws Exception {
        BeamReceiverBlockEntity be = new BeamReceiverBlockEntity(BlockPos.ZERO, GCBlocks.BEAM_RECEIVER.defaultBlockState());
        Method createServerData = BeamNodeMenu.class.getDeclaredMethod("createServerData", BeamReceiverBlockEntity.class);
        createServerData.setAccessible(true);
        ContainerData serverData = (ContainerData) createServerData.invoke(null, be);
        assertEquals(BeamNodeMenu.DATA_COUNT, serverData.getCount());
        assertEquals(9, serverData.getCount());

        SimpleContainerData clientWire = new SimpleContainerData(BeamNodeMenu.DATA_COUNT);
        Constructor<BeamNodeMenu> ctor = BeamNodeMenu.class.getDeclaredConstructor(
                int.class,
                net.minecraft.world.entity.player.Inventory.class,
                BlockPos.class,
                BeamReceiverBlockEntity.class,
                ContainerData.class
        );
        ctor.setAccessible(true);
        BeamNodeMenu menu = ctor.newInstance(0, null, BlockPos.ZERO, be, clientWire);

        for (int value : BOUNDARY_VALUES) {
            be.getEnergyBuffer().amount = value;

            // Simulate vanilla ClientboundContainerSetDataPacket signed 16-bit short truncation
            for (int i = 0; i < serverData.getCount(); i++) {
                clientWire.set(i, (short) serverData.get(i));
            }

            assertEquals((long) value, menu.getBufferedEnergy(), "BeamNodeMenu bufferedEnergy corrupted at value " + value);
        }
    }
}
