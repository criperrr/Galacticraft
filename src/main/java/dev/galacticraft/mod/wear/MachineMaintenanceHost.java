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

package dev.galacticraft.mod.wear;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.wear.MachineMaintenanceSpec;
import dev.galacticraft.api.wear.WearableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Duck interface injected onto {@code MachineBlockEntity} for transversal replaceable component
 * storage, wear accumulation, efficiency scaling, in-world hot-swap, and BER visual sync
 * without altering any of the 54 machine {@code StorageSpec}s or OLED v4 layouts.
 */
public interface MachineMaintenanceHost {
    @Nullable MachineMaintenanceSpec gc$getMaintenanceSpec();

    boolean gc$isComponentsInitialized();

    boolean gc$isHardcoreComponentLayout();

    int gc$getComponentSlotCount();

    @NotNull ItemStack gc$getInstalledComponent(int index);

    void gc$setInstalledComponent(int index, @NotNull ItemStack stack);

    void gc$initializeComponentsForPlacement(@NotNull GCModDifficulty difficulty);

    void gc$ensureComponentsInitialized(@NotNull GCModDifficulty difficulty);

    float gc$getMaintenanceEfficiency(@NotNull GCModDifficulty difficulty);

    float gc$getSlotEfficiency(int index, @NotNull GCModDifficulty difficulty);

    void gc$applyMaintenanceWear(float baseWear, @NotNull GCModDifficulty difficulty);

    boolean gc$tryHotSwapComponent(@NotNull Player player, @NotNull ItemStack heldStack, int preferredSlot);

    boolean gc$trySwapFromPlayerInventory(@NotNull ServerPlayer player, int slotIndex, boolean allowExtract);

    boolean gc$tryFieldRepairComponent(@NotNull Player player);

    float gc$getAggregateIntegrity();

    @NotNull List<ItemStack> gc$getRequiredRepairParts(@NotNull GCModDifficulty difficulty);

    boolean gc$tryAutonomousRepair(@NotNull List<ItemStack> suppliedParts, @NotNull WearableBlock.RepairContext context);

    @NotNull MachineMaintenanceSnapshot gc$buildMaintenanceSnapshot(@NotNull GCModDifficulty difficulty);

    /**
     * Client-synced visual integrity byte per cell: {@code -1} = empty, {@code 0..100} = integrity %.
     */
    byte @NotNull [] gc$getClientVisualCells();

    void gc$dropInstalledComponents(@NotNull Level level, @NotNull BlockPos pos);

    void gc$clearInstalledComponents();

    /**
     * Advances fractional throttle accumulator for non-solar machines operating below 100% efficiency.
     *
     * @return {@code true} if the machine's {@code tick()} should execute this server tick
     */
    boolean gc$shouldExecuteWorkTick(float efficiency);

    /**
     * Records an active work tick and flushes wear every 20 active ticks (1 second).
     */
    void gc$recordActiveWorkTick(@NotNull GCModDifficulty difficulty);

    /**
     * Returns whether an EM Shielding Upgrade has been installed on this machine,
     * immunizing it against electromagnetic grid surges during CME storms and blackouts.
     */
    boolean gc$isEmShielded();

    /**
     * Marks this machine as electromagnetically shielded against disaster grid surges.
     */
    void gc$setEmShielded(boolean shielded);
}
