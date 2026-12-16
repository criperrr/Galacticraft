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
import dev.galacticraft.mod.content.block.special.KlaxonAlarmBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Event-driven block entity for {@link KlaxonAlarmBlock}.
 */
public class KlaxonAlarmBlockEntity extends BlockEntity {
    private boolean alarming = false;

    public KlaxonAlarmBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.KLAXON_ALARM, pos, state);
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
        boolean next = room != null && room.state.isAlarming();
        if (next != this.alarming) {
            this.alarming = next;
            if (this.level != null && !this.level.isClientSide) {
                BlockState state = this.getBlockState();
                if (state.hasProperty(KlaxonAlarmBlock.ALARMING) && state.getValue(KlaxonAlarmBlock.ALARMING) != next) {
                    this.level.setBlock(this.worldPosition, state.setValue(KlaxonAlarmBlock.ALARMING, next), Block.UPDATE_ALL);
                }
            }
        }
    }

    public static void serverTick(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull KlaxonAlarmBlockEntity be) {
        if (!be.alarming) {
            return;
        }
        if ((level.getGameTime() + pos.asLong()) % 40L == 0L) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.9F, 0.55F);
        }
    }
}
