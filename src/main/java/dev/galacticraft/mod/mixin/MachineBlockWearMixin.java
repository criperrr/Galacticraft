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
import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks {@link MachineBlock} placement and destruction so newly placed machines initialize their
 * internal replaceable components according to the world's {@link GCModDifficulty}
 * ({@code 0/N} empty in {@code HARDCORE} vs. {@code 1x} pre-installed in {@code EASY}/{@code NORMAL})
 * and drop installed components cleanly when broken.
 */
@Mixin(MachineBlock.class)
public abstract class MachineBlockWearMixin {
    @Inject(method = "onPlace", at = @At("TAIL"))
    private void gc$initMaintenanceOnPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston, CallbackInfo ci) {
        if (level.isClientSide || oldState.is(state.getBlock()) || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachineMaintenanceHost host && !host.gc$isComponentsInitialized() && host.gc$getMaintenanceSpec() != null) {
            GCModDifficulty diff = DifficultyProfileSavedData.get(serverLevel).getDifficulty();
            host.gc$initializeComponentsForPlacement(diff);
        }
    }

    @Inject(method = "setPlacedBy", at = @At("TAIL"))
    private void gc$initMaintenanceOnSetPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack, CallbackInfo ci) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachineMaintenanceHost host && !host.gc$isComponentsInitialized() && host.gc$getMaintenanceSpec() != null) {
            GCModDifficulty diff = DifficultyProfileSavedData.get(serverLevel).getDifficulty();
            host.gc$initializeComponentsForPlacement(diff);
        }
    }

    @Inject(method = "playerWillDestroy", at = @At("HEAD"))
    private void gc$dropInstalledComponentsOnBreak(Level level, BlockPos pos, BlockState state, Player player, CallbackInfoReturnable<BlockState> cir) {
        if (level.isClientSide) {
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        // Only drop installed components in HARDCORE layout (where chassis starts 0/N empty and every part is player-supplied)
        if (be instanceof MachineBlockEntity machine
                && !machine.areDropsDisabled()
                && be instanceof MachineMaintenanceHost host
                && host.gc$isHardcoreComponentLayout()) {
            if (player.isCreative()) {
                host.gc$clearInstalledComponents();
            } else {
                host.gc$dropInstalledComponents(level, pos);
            }
        }
    }
}
