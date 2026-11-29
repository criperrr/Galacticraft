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

import dev.galacticraft.api.entity.Dockable;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.special.launchpad.AbstractLaunchPad;
import dev.galacticraft.mod.content.block.special.launchpad.LaunchPadBlockEntity;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves adjacent launchpads (both modern modular {@link HangarTerminalBlockEntity} platforms
 * via direct adjacency or {@code PlatformProxyBlock} / {@link MultiblockLinkManager} links, and
 * legacy {@link LaunchPadBlockEntity} docks) for cargo loaders, unloaders, and launch controllers.
 */
@SuppressWarnings("UnstableApiUsage")
public final class PadLinkHelper {
    private static final Direction[] SCAN_ORDER = new Direction[]{
            Direction.NORTH,
            Direction.EAST,
            Direction.SOUTH,
            Direction.WEST,
            Direction.UP,
            Direction.DOWN
    };

    private PadLinkHelper() {
    }

    public record LinkedCargoTarget(
            @NotNull BlockPos linkPos,
            @Nullable HangarTerminalBlockEntity terminal,
            @Nullable Dockable legacyDockable
    ) {
        public boolean hasRocket() {
            if (this.terminal != null) {
                return !this.terminal.isRemoved()
                        && this.terminal.isFormed()
                        && this.terminal.isRocketAssembled();
            }
            return this.legacyDockable != null && !this.legacyDockable.inFlight();
        }

        public @Nullable Storage<ItemVariant> getCargoStorage() {
            if (this.terminal != null) {
                if (this.terminal.isRemoved() || !this.terminal.isFormed() || !this.terminal.isRocketAssembled()) {
                    return null;
                }
                return this.terminal.getRocketCargoStorage();
            }
            if (this.legacyDockable != null && !this.legacyDockable.inFlight() && this.legacyDockable instanceof Container container) {
                return InventoryStorage.of(container, null);
            }
            return null;
        }

        public @Nullable Container getCargoContainer() {
            if (this.terminal != null) {
                if (this.terminal.isRemoved() || !this.terminal.isFormed() || !this.terminal.isRocketAssembled()) {
                    return null;
                }
                return this.terminal.getRocketCargo();
            }
            if (this.legacyDockable != null && !this.legacyDockable.inFlight() && this.legacyDockable instanceof Container container) {
                return container;
            }
            return null;
        }

        public boolean isCargoEmpty() {
            Container container = this.getCargoContainer();
            if (container == null) {
                return true;
            }
            for (int i = 0; i < container.getContainerSize(); i++) {
                if (!container.getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        public boolean isCargoFull() {
            if (this.terminal != null) {
                return this.terminal.isRocketCargoFull();
            }
            Container container = this.getCargoContainer();
            return container != null && SpatialRocketCargoHelper.isCargoFull(container);
        }

        public int getOccupiedSlotCount() {
            if (this.terminal != null) {
                return SpatialRocketCargoHelper.countOccupiedCells(this.terminal.getRocketCargo(), this.terminal.getRocketCargoRows());
            }
            Container container = this.getCargoContainer();
            return container != null ? SpatialRocketCargoHelper.countOccupiedCells(container) : 0;
        }

        public int getTotalSlotCount() {
            if (this.terminal != null) {
                return this.terminal.getRocketCargoSlotCapacity();
            }
            Container container = this.getCargoContainer();
            return container != null ? container.getContainerSize() : 0;
        }

        public boolean isRocketFullyFueled() {
            if (this.terminal != null) {
                return !this.terminal.isRemoved()
                        && this.terminal.isFormed()
                        && this.terminal.isRocketFullyFueled();
            }
            if (this.legacyDockable != null && !this.legacyDockable.inFlight()) {
                return this.legacyDockable.getFuelTankCapacity() > 0L
                        && this.legacyDockable.getFuelTankAmount() >= this.legacyDockable.getFuelTankCapacity();
            }
            return false;
        }

        public float getFuelPercent() {
            if (this.terminal != null) {
                return this.terminal.getRocketFuelPercent();
            }
            if (this.legacyDockable != null && this.legacyDockable.getFuelTankCapacity() > 0L) {
                return Math.clamp((float) this.legacyDockable.getFuelTankAmount() * 100.0F / (float) this.legacyDockable.getFuelTankCapacity(), 0.0F, 100.0F);
            }
            return 0.0F;
        }

        public boolean isRocketLaunching() {
            if (this.terminal != null) {
                return !this.terminal.isRemoved() && this.terminal.isLaunchSequenceActive();
            }
            return this.legacyDockable != null && this.legacyDockable.inFlight();
        }
    }

    /**
     * Finds the first formed or unformed adjacent {@link HangarTerminalBlockEntity} (either directly
     * adjacent or via a multiblock proxy voxel linked through {@link MultiblockLinkManager}).
     */
    public static @Nullable HangarTerminalBlockEntity findAdjacentHangarTerminal(@NotNull Level level, @NotNull BlockPos pos) {
        for (Direction dir : SCAN_ORDER) {
            BlockPos neighbor = pos.relative(dir);
            if (!level.isLoaded(neighbor)) {
                continue;
            }
            HangarTerminalBlockEntity direct = resolveHangarTerminalAt(level, neighbor);
            if (direct != null) {
                return direct;
            }
        }
        return null;
    }

    /**
     * Resolves an adjacent cargo-capable launchpad (prioritizing modular {@link HangarTerminalBlockEntity},
     * then falling back to legacy {@link LaunchPadBlockEntity}).
     */
    public static @Nullable LinkedCargoTarget findAdjacentTarget(@NotNull Level level, @NotNull BlockPos machinePos) {
        for (Direction dir : SCAN_ORDER) {
            BlockPos neighbor = machinePos.relative(dir);
            if (!level.isLoaded(neighbor)) {
                continue;
            }
            HangarTerminalBlockEntity terminal = resolveHangarTerminalAt(level, neighbor);
            if (terminal != null) {
                return new LinkedCargoTarget(terminal.getBlockPos(), terminal, null);
            }
            LaunchPadBlockEntity legacyPad = resolveLegacyPadAt(level, neighbor);
            if (legacyPad != null) {
                return new LinkedCargoTarget(legacyPad.getBlockPos(), null, legacyPad.getDockedEntity());
            }
        }
        return null;
    }

    private static @Nullable HangarTerminalBlockEntity resolveHangarTerminalAt(@NotNull Level level, @NotNull BlockPos pos) {
        BlockEntity directBe = level.getBlockEntity(pos);
        if (directBe instanceof HangarTerminalBlockEntity terminal && !terminal.isRemoved()) {
            return terminal;
        }
        BlockPos masterPos = MultiblockLinkManager.getMasterPos(level, pos);
        if (masterPos != null && level.isLoaded(masterPos)) {
            BlockEntity masterBe = level.getBlockEntity(masterPos);
            if (masterBe instanceof HangarTerminalBlockEntity terminal && !terminal.isRemoved()) {
                return terminal;
            }
        }
        return null;
    }

    private static @Nullable LaunchPadBlockEntity resolveLegacyPadAt(@NotNull Level level, @NotNull BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof AbstractLaunchPad && state.hasProperty(AbstractLaunchPad.PART)) {
            BlockPos centerPos = pos.offset(AbstractLaunchPad.partToCenterPos(state.getValue(AbstractLaunchPad.PART)));
            if (level.isLoaded(centerPos) && level.getBlockEntity(centerPos) instanceof LaunchPadBlockEntity pad && !pad.isRemoved()) {
                return pad;
            }
        }
        if (level.getBlockEntity(pos) instanceof LaunchPadBlockEntity pad && !pad.isRemoved()) {
            return pad;
        }
        return null;
    }
}
