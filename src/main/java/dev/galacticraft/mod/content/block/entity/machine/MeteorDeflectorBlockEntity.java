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

package dev.galacticraft.mod.content.block.entity.machine;

import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.machine.configuration.IOFace;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.disaster.MeteorDeflectorRegistry;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the Tier-2 Meteor Deflector ({@code METEOR_DEFLECTOR}).
 * Draws low standby TRE power and consumes an energy pulse to vaporize incoming meteors,
 * volcanic ejecta, orbital debris, and lightning strikes within 32 blocks.
 */
public class MeteorDeflectorBlockEntity extends MachineBlockEntity {
    public static final long ENERGY_CAPACITY = 120_000L;
    public static final long MAX_ENERGY_INPUT = 2_400L;
    public static final long STANDBY_ENERGY_DRAW = 40L;
    public static final long INTERCEPT_ENERGY_COST = 4_000L;

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineEnergyStorage.spec(ENERGY_CAPACITY, MAX_ENERGY_INPUT, 0L)
    );

    private int interceptCount = 0;

    public MeteorDeflectorBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        super(GCBlockEntityTypes.METEOR_DEFLECTOR, pos, state, SPEC);
        byte energyIn = IOFace.pack(ResourceType.ENERGY, ResourceFlow.INPUT);
        this.getIOConfig().get(BlockFace.BOTTOM).readTag(ByteTag.valueOf(energyIn));
        this.getIOConfig().get(BlockFace.BACK).readTag(ByteTag.valueOf(energyIn));
        this.getIOConfig().get(BlockFace.FRONT).readTag(ByteTag.valueOf(energyIn));
        this.getIOConfig().get(BlockFace.LEFT).readTag(ByteTag.valueOf(energyIn));
        this.getIOConfig().get(BlockFace.RIGHT).readTag(ByteTag.valueOf(energyIn));
    }

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel serverLevel) {
            MeteorDeflectorRegistry.register(serverLevel, this.worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel) {
            MeteorDeflectorRegistry.unregister(serverLevel, this.worldPosition);
        }
        super.setRemoved();
    }

    @Override
    protected @NotNull MachineStatus tick(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            @NotNull ProfilerFiller profiler
    ) {
        MeteorDeflectorRegistry.register(level, pos);
        if (this.energyStorage().getAmount() < INTERCEPT_ENERGY_COST) {
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        if ((level.getGameTime() + pos.asLong()) % 5L == 0L) {
            try (Transaction tx = Transaction.openOuter()) {
                this.energyStorage().extract(STANDBY_ENERGY_DRAW, tx);
                tx.commit();
            }
        }
        return MachineStatuses.ACTIVE;
    }

    /**
     * Attempts to intercept an incoming impact at {@code impactPos} using stored TRE energy.
     */
    public boolean tryInterceptImpact(@NotNull ServerLevel level, @NotNull BlockPos impactPos, @NotNull String impactKind) {
        if (this.isRemoved() || this.energyStorage().getAmount() < INTERCEPT_ENERGY_COST) {
            return false;
        }
        try (Transaction tx = Transaction.openOuter()) {
            long drawn = this.energyStorage().extract(INTERCEPT_ENERGY_COST, tx);
            if (drawn < INTERCEPT_ENERGY_COST) {
                return false;
            }
            tx.commit();
        }
        this.interceptCount++;
        this.setChanged();

        // Spawn beam sparks from emitter up toward impact coordinates + interception audio
        double sx = this.worldPosition.getX() + 0.5D;
        double sy = this.worldPosition.getY() + 1.1D;
        double sz = this.worldPosition.getZ() + 0.5D;
        double tx = impactPos.getX() + 0.5D;
        double ty = impactPos.getY() + 1.0D;
        double tz = impactPos.getZ() + 0.5D;
        for (int i = 0; i <= 10; i++) {
            double f = i / 10.0D;
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    sx + (tx - sx) * f,
                    sy + (ty - sy) * f,
                    sz + (tz - sz) * f,
                    1, 0.05D, 0.05D, 0.05D, 0.01D
            );
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tx, ty, tz, 14, 0.4D, 0.4D, 0.4D, 0.12D);
        level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.1F, 1.55F);
        level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
        return true;
    }

    public int getInterceptCount() {
        return this.interceptCount;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt("InterceptCount", this.interceptCount);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.interceptCount = Math.max(0, tag.getInt("InterceptCount"));
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return null;
    }
}
