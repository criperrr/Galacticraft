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

package dev.galacticraft.mod.mixin;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.machinelib.api.block.entity.ConfiguredBlockEntity;
import dev.galacticraft.machinelib.api.machine.MachineState;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.mod.content.block.entity.machine.AbstractSolarPanelBlockEntity;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Integrates unified component efficiency scaling, active wear accumulation, and BER visual sync
 * into MachineLib's {@link ConfiguredBlockEntity} tick and update-tag hooks with zero allocations.
 */
@Mixin(ConfiguredBlockEntity.class)
public abstract class ConfiguredBlockEntityWearMixin {
    @Shadow(remap = false)
    protected abstract @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler);

    @Shadow(remap = false)
    public abstract @NotNull MachineState getState();

    @Redirect(
            method = "tickBase",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/galacticraft/machinelib/api/block/entity/ConfiguredBlockEntity;tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/profiling/ProfilerFiller;)Ldev/galacticraft/machinelib/api/machine/MachineStatus;",
                    remap = true
            )
    )
    private MachineStatus gc$tickWithMaintenance(
            ConfiguredBlockEntity self,
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            ProfilerFiller profiler
    ) {
        if (!(self instanceof MachineMaintenanceHost host) || host.gc$getMaintenanceSpec() == null) {
            return this.tick(level, pos, state, profiler);
        }

        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        host.gc$ensureComponentsInitialized(difficulty);

        // Solar panels apply exact per-cell efficiency directly inside AbstractSolarPanelBlockEntity#tick
        if (self instanceof AbstractSolarPanelBlockEntity) {
            MachineStatus status = this.tick(level, pos, state, profiler);
            if (status != null && status.getType().isActive()) {
                host.gc$recordActiveWorkTick(difficulty);
            }
            return status;
        }

        float eff = host.gc$getMaintenanceEfficiency(difficulty);
        if (eff <= 0.001F) {
            return GCMachineStatuses.MISSING_COMPONENTS;
        }
        if (eff < 0.999F && !host.gc$shouldExecuteWorkTick(eff)) {
            MachineStatus current = this.getState().getStatus();
            if (current != null && current != GCMachineStatuses.MISSING_COMPONENTS) {
                return current;
            }
        }

        MachineStatus status = this.tick(level, pos, state, profiler);
        if (status != null && status.getType().isActive()) {
            host.gc$recordActiveWorkTick(difficulty);
        }
        return status;
    }

    @Inject(method = "populateUpdateTag", at = @At("TAIL"), remap = false)
    private void gc$populateMaintenanceVisualTag(CompoundTag tag, CallbackInfo ci) {
        if ((Object) this instanceof MachineMaintenanceHost host && host.gc$getMaintenanceSpec() != null) {
            byte[] cells = host.gc$getClientVisualCells();
            if (cells.length > 0) {
                tag.putByteArray("gc_maint_vis", cells);
            }
        }
    }
}
