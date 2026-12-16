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

package dev.galacticraft.mod.content.block.entity;

import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Event-driven block entity for {@link dev.galacticraft.mod.content.block.special.PressureGaugeBlock}.
 * Receives pushed callbacks from {@link RoomRegistry} and triggers comparator neighbor updates
 * only when the quantized {@code 0..15} pressure output changes.
 */
public class PressureGaugeBlockEntity extends BlockEntity {
    private int comparatorSignal = 0;

    public PressureGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.PRESSURE_GAUGE, pos, state);
    }

    public int getComparatorSignal() {
        return this.comparatorSignal;
    }

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            RoomRegistry registry = serverLevel.galacticraft$getSealerManager().getRoomRegistry();
            if (registry != null) {
                registry.registerListener(this.worldPosition, this::onRoomUpdated);
                onRoomUpdated(registry.getRoomAt(this.worldPosition));
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && !this.level.isClientSide && this.level instanceof ServerLevel serverLevel) {
            RoomRegistry registry = serverLevel.galacticraft$getSealerManager().getRoomRegistry();
            if (registry != null) {
                registry.unregisterListener(this.worldPosition);
            }
        }
    }

    private void onRoomUpdated(@Nullable RoomRecord room) {
        int next = room != null ? room.comparatorSignal() : 0;
        if (next != this.comparatorSignal) {
            this.comparatorSignal = next;
            this.setChanged();
            if (this.level != null && !this.level.isClientSide) {
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("signal", this.comparatorSignal);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.comparatorSignal = tag.getInt("signal");
    }
}
