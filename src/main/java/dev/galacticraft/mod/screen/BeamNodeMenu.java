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
import dev.galacticraft.mod.content.block.entity.machine.BeamReceiverBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.LaserWavelength;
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
 * Menu for {@link BeamReceiverBlockEntity} synchronizing live optical telemetry
 * (32-bit lo/hi encoding for buffered energy, zero 16-bit truncation risk).
 */
public class BeamNodeMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 9;

    private final BlockPos pos;
    private final ContainerLevelAccess access;
    private final @Nullable BeamReceiverBlockEntity be;
    private final ContainerData data;

    public BeamNodeMenu(int syncId, Inventory inv, BlockPos pos) {
        this(syncId, inv, pos,
                inv.player.level().getBlockEntity(pos) instanceof BeamReceiverBlockEntity found ? found : null,
                new SimpleContainerData(DATA_COUNT));
    }

    public BeamNodeMenu(int syncId, Inventory inv, BeamReceiverBlockEntity be) {
        this(syncId, inv, be.getBlockPos(), be, createServerData(be));
    }

    private BeamNodeMenu(int syncId, Inventory inv, BlockPos pos, @Nullable BeamReceiverBlockEntity be, ContainerData data) {
        super(GCMenuTypes.BEAM_RECEIVER, syncId);
        this.pos = pos;
        this.be = be;
        this.access = be != null && be.getLevel() != null
                ? ContainerLevelAccess.create(be.getLevel(), pos)
                : ContainerLevelAccess.NULL;
        this.data = data;
        this.addDataSlots(this.data);
    }

    private static ContainerData createServerData(BeamReceiverBlockEntity be) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> be.getMode().ordinal();
                    case 1 -> be.getWavelength().getId();
                    case 2 -> (int) Math.min(32_000L, be.getLastTransferredGj());
                    case 3 -> Math.min(1000, be.getLastEfficiencyPermille());
                    case 4 -> Math.min(32_000, be.getLastDistanceDeci());
                    case 5 -> Math.min(32_000, be.getLastMaxRange());
                    case 6 -> be.getStatusCode();
                    case 7 -> (int) (be.getEnergyBuffer().amount & 0xFFFFL);
                    case 8 -> (int) ((be.getEnergyBuffer().amount >>> 16) & 0xFFFFL);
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

    public BlockPos getBlockPos() {
        return this.pos;
    }

    public @Nullable BeamReceiverBlockEntity getBlockEntity() {
        return this.be;
    }

    public BeamReceiverBlockEntity.Mode getMode() {
        return this.data.get(0) == 1 ? BeamReceiverBlockEntity.Mode.RECEIVE : BeamReceiverBlockEntity.Mode.TRANSMIT;
    }

    public LaserWavelength getWavelength() {
        return LaserWavelength.byId(this.data.get(1));
    }

    public int getTransferredGj() {
        return this.data.get(2);
    }

    public int getEfficiencyPermille() {
        return this.data.get(3);
    }

    public int getDistanceDeci() {
        return this.data.get(4);
    }

    public int getMaxRange() {
        return Math.max(1, this.data.get(5));
    }

    public int getStatusCode() {
        return this.data.get(6);
    }

    public long getBufferedEnergy() {
        long lo = this.data.get(7) & 0xFFFFL;
        long hi = this.data.get(8) & 0xFFFFL;
        return (hi << 16) | lo;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(this.access, player, GCBlocks.BEAM_RECEIVER);
    }
}
