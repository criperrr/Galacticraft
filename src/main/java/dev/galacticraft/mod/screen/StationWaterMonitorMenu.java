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

import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.StationWaterMonitorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Menu synchronizing the station's read-only water breakdown (Total, Usable, Dirty,
 * Modular Tanks, Machines, Sealed Air Blocks &amp; Humidity, Greywater, and Scanning state)
 * in units of 100 mB (up to 3,200,000 mB with zero 16-bit truncation).
 */
public class StationWaterMonitorMenu extends AbstractContainerMenu {
    private static final int DATA_COUNT = 20;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public StationWaterMonitorMenu(int syncId, Inventory inv, BlockPos pos) {
        this(syncId, inv, pos,
                inv.player.level().getBlockEntity(pos) instanceof StationWaterMonitorBlockEntity be ? be : null,
                new SimpleContainerData(DATA_COUNT));
    }

    public StationWaterMonitorMenu(int syncId, Inventory inv, StationWaterMonitorBlockEntity be) {
        this(syncId, inv, be.getBlockPos(), be, createServerData(be));
    }

    private StationWaterMonitorMenu(int syncId, Inventory inv, BlockPos pos,
                                    @Nullable StationWaterMonitorBlockEntity be, ContainerData data) {
        super(GCMenuTypes.STATION_WATER_MONITOR, syncId);
        this.access = be != null && be.getLevel() != null
                ? ContainerLevelAccess.create(be.getLevel(), pos)
                : ContainerLevelAccess.NULL;
        this.data = data;
        this.addDataSlots(this.data);
    }

    private static ContainerData createServerData(StationWaterMonitorBlockEntity be) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> (int) Math.min(32_000L, be.getTotalWaterMb() / 100L);
                    case 1 -> (int) Math.min(32_000L, be.getUsableWaterMb() / 100L);
                    case 2 -> (int) Math.min(32_000L, be.getDirtyWaterMb() / 100L);
                    case 3 -> (int) Math.max(10L, Math.min(32_000L, be.getMaxCapacityMb() / 100L));
                    case 4 -> Math.min(32_000, be.getCachedAirBlocks());
                    case 5 -> Math.min(32_000, be.getCachedTankCount());
                    case 6 -> (int) Math.min(32_000L, be.getAirHumidityMb() / 100L);
                    case 7 -> be.isScanning() ? 1 : 0;
                    case 8 -> (int) Math.min(32_000L, be.getTankWaterMb() / 100L);
                    case 9 -> (int) Math.min(32_000L, be.getTankCapacityMb() / 100L);
                    case 10 -> Math.min(32_000, be.getCachedMachineCount());
                    case 11 -> (int) Math.min(32_000L, be.getMachineWaterMb() / 100L);
                    case 12 -> (int) Math.min(32_000L, be.getMachineCapacityMb() / 100L);
                    case 13 -> (int) Math.min(32_000L, be.getRecyclableDirtyWaterMb() / 100L);
                    case 14 -> Math.min(32_000, be.getCachedPipeCount());
                    case 15 -> (int) Math.min(32_000L, be.getPipeWaterMb() / 100L);
                    case 16 -> (int) Math.min(32_000L, be.getPipeFlowRateMbPerTick());
                    case 17 -> (int) Math.min(32_000L, be.getTankDirtyMb() / 100L);
                    case 18 -> (int) Math.min(32_000L, be.getMachineDirtyMb() / 100L);
                    case 19 -> (int) Math.min(32_000L, be.getPipeDirtyMb() / 100L);
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    public long getTotalWaterMb() {
        return this.data.get(0) * 100L;
    }

    public long getUsableWaterMb() {
        return this.data.get(1) * 100L;
    }

    public long getDirtyWaterMb() {
        return this.data.get(2) * 100L;
    }

    public long getMaxCapacityMb() {
        return Math.max(1_000L, this.data.get(3) * 100L);
    }

    public int getAirBlockCount() {
        return this.data.get(4);
    }

    public int getTankCount() {
        return this.data.get(5);
    }

    public long getAirHumidityMb() {
        return this.data.get(6) * 100L;
    }

    public boolean isScanning() {
        return this.data.get(7) != 0;
    }

    public long getTankWaterMb() {
        return this.data.get(8) * 100L;
    }

    public long getTankCapacityMb() {
        return this.data.get(9) * 100L;
    }

    public int getMachineCount() {
        return this.data.get(10);
    }

    public long getMachineWaterMb() {
        return this.data.get(11) * 100L;
    }

    public long getMachineCapacityMb() {
        return this.data.get(12) * 100L;
    }

    public long getGreywaterMb() {
        return this.data.get(13) * 100L;
    }

    public int getPipeCount() {
        return this.data.get(14);
    }

    public long getPipeWaterMb() {
        return this.data.get(15) * 100L;
    }

    public long getPipeFlowRateMbPerTick() {
        return this.data.get(16);
    }

    public long getTankDirtyMb() {
        return this.data.get(17) * 100L;
    }

    public long getMachineDirtyMb() {
        return this.data.get(18) * 100L;
    }

    public long getPipeDirtyMb() {
        return this.data.get(19) * 100L;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(this.access, player, GCBlocks.STATION_WATER_MONITOR);
    }
}
