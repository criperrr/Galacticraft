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

import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;

/**
 * Common host contract for modular rocket pads — implemented by both the full VAB assembly
 * {@link HangarTerminalBlockEntity} and the dedicated open-sky {@code LandingPadTerminalBlockEntity}.
 *
 * <p>Allows {@code PadLinkHelper}, {@code CargoLoader}, {@code CargoUnloader}, {@code LaunchController},
 * {@code RocketStateConverter}, and {@code ModularRocketFlightEntity} to interact uniformly with
 * assembly hangars and standalone landing pads.
 */
@SuppressWarnings("UnstableApiUsage")
public interface ModularPadHost {
    int MAX_PAD_NAME_LENGTH = 24;

    static @NotNull String sanitizePadName(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.length() > MAX_PAD_NAME_LENGTH) {
            return trimmed.substring(0, MAX_PAD_NAME_LENGTH).trim();
        }
        return trimmed;
    }

    @NotNull BlockPos getHostBlockPos();

    @NotNull BlockPos getPadCenterPos();

    @NotNull Direction getPadFacing();

    boolean isPadFormed();

    /**
     * @return {@code true} for dedicated landing-only pads (no VAB gantry/assembly), {@code false} for assembly hangars.
     */
    boolean isLandingPadOnly();

    boolean isHostRemoved();

    boolean isRocketDocked();

    /**
     * @return Maximum nominal rocket diameter class supported by this pad (e.g. {@code 3} for {@code SIZE_3X3}).
     */
    int getMaxRocketDiameter();

    /**
     * @return Total flat pad deck width in blocks (e.g. {@code 5} for {@code SIZE_3X3}).
     */
    int getPadDeckWidth();

    boolean isPartOfDockedRocket(@Nullable BlockPos pos);

    boolean isTearingDownRocket();

    void tearDownDockedRocket(@NotNull Level level, @Nullable BlockPos brokenPos, @Nullable Player player, boolean dropItems);

    void openReadOnlyRocketCargo(@NotNull ServerPlayer player);

    @Nullable Storage<FluidVariant> getRocketFluidStorage();

    default @Nullable EnergyStorage getRocketEnergyStorage() {
        return null;
    }

    boolean isLaunchSequenceActive();

    boolean isAutonomousLaunchPending();

    @NotNull String getPadName();

    void setPadName(@Nullable String name);

    /**
     * @return Global destination frequency automatically assigned to this formed pad ({@code 0} when unformed).
     */
    int getPadFrequency();

    /**
     * Ensures this formed pad is registered in {@code LaunchFrequencySavedData} so any
     * {@code LaunchController} across all dimensions can target it even without a controller at the destination.
     */
    void ensurePadRegistered(@NotNull ServerLevel level);

    @NotNull SimpleContainer getRocketCargo();

    @NotNull Storage<ItemVariant> getRocketCargoStorage();

    int getRocketCargoSlotCapacity();

    int getRocketCargoRows();

    boolean isRocketCargoFull();

    boolean isRocketCargoEmpty();

    boolean isRocketFullyFueled();

    float getRocketFuelPercent();

    default long getRocketFuelDroplets() {
        return 0L;
    }

    default long getRocketFuelCapacityDroplets() {
        return 0L;
    }

    default long getRocketOxidizerDroplets() {
        return 0L;
    }

    default long getRocketOxidizerCapacityDroplets() {
        return 0L;
    }

    boolean startAutonomousLaunchSequence(
            int originFrequency,
            int destinationFrequency,
            @Nullable BlockPos controllerPos
    );

    /**
     * @return {@code true} for horizontal integration hangars where rockets are assembled lying flat.
     */
    default boolean isHorizontalAssemblyPad() {
        return false;
    }

    /**
     * @return Propellant loader transfer rate multiplier granted by operational platform upgrades ({@code 1x/2x/4x/8x}).
     */
    default int getFuelTransferMultiplier() {
        return 1;
    }

    /**
     * @return Cargo loader/unloader throughput multiplier granted by operational platform upgrades ({@code 1x/2x/4x/8x}).
     */
    default int getCargoTransferMultiplier() {
        return 1;
    }

    /**
     * Atomically snapshots and detaches the docked/assembled rocket for transport by a
     * {@code rocket_transporter_chassis} crawler, or {@code null} if unavailable.
     */
    @Nullable CompoundTag detachRocketForTransporter(@NotNull HolderLookup.Provider registries);

    /**
     * Atomically deploys a transported rocket onto this formed pad, restoring parts, fuels,
     * energy, oxygen, and cargo.
     */
    boolean deployRocketFromTransporter(@NotNull CompoundTag rocketTag, @NotNull HolderLookup.Provider registries);

    void adoptLandedModularRocket(
            @NotNull List<BlockPos> masterPartPositions,
            @NotNull RocketAssemblyGraph landedGraph,
            long remainingEnergyGj,
            long remainingOxygenDroplets,
            @Nullable NonNullList<ItemStack> landedCargo
    );
}
