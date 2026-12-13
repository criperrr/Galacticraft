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
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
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
 * Resolves adjacent launch and landing pads (both modern {@link ModularPadHost} platforms —
 * {@link HangarTerminalBlockEntity} assembly hangars and standalone {@code LandingPadTerminalBlockEntity}
 * decks — via direct adjacency or {@link MultiblockLinkManager} links, and legacy {@link LaunchPadBlockEntity}
 * docks) for cargo loaders, unloaders, and launch controllers.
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

    private static final ThreadLocal<BlockPos.MutableBlockPos> SCAN_POS = ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    private PadLinkHelper() {
    }

    public record LinkedCargoTarget(
            @NotNull BlockPos linkPos,
            @Nullable ModularPadHost padHost,
            @Nullable Dockable legacyDockable
    ) {
        public @Nullable HangarTerminalBlockEntity terminal() {
            return this.padHost instanceof HangarTerminalBlockEntity hangar ? hangar : null;
        }

        public boolean hasRocket() {
            if (this.padHost != null) {
                return !this.padHost.isHostRemoved()
                        && this.padHost.isPadFormed()
                        && this.padHost.isRocketDocked();
            }
            return this.legacyDockable != null && !this.legacyDockable.inFlight();
        }

        public @Nullable Storage<ItemVariant> getCargoStorage() {
            if (this.padHost != null) {
                if (this.padHost.isHostRemoved()
                        || !this.padHost.isPadFormed()
                        || !this.padHost.isRocketDocked()
                        || this.padHost.isLaunchSequenceActive()) {
                    return null;
                }
                return this.padHost.getRocketCargoStorage();
            }
            if (this.legacyDockable != null && !this.legacyDockable.inFlight() && this.legacyDockable instanceof Container container) {
                return InventoryStorage.of(container, null);
            }
            return null;
        }

        public @Nullable Container getCargoContainer() {
            if (this.padHost != null) {
                if (this.padHost.isHostRemoved() || !this.padHost.isPadFormed() || !this.padHost.isRocketDocked()) {
                    return null;
                }
                return this.padHost.getRocketCargo();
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
            if (this.padHost != null) {
                return this.padHost.isRocketCargoFull();
            }
            Container container = this.getCargoContainer();
            return container != null && SpatialRocketCargoHelper.isCargoFull(container);
        }

        public int getOccupiedSlotCount() {
            if (this.padHost != null) {
                return SpatialRocketCargoHelper.countOccupiedCells(this.padHost.getRocketCargo(), this.padHost.getRocketCargoSlotCapacity());
            }
            Container container = this.getCargoContainer();
            return container != null ? SpatialRocketCargoHelper.countOccupiedCells(container) : 0;
        }

        public int getTotalSlotCount() {
            if (this.padHost != null) {
                return this.padHost.getRocketCargoSlotCapacity();
            }
            Container container = this.getCargoContainer();
            return container != null ? container.getContainerSize() : 0;
        }

        public boolean isRocketFullyFueled() {
            if (this.padHost != null) {
                return !this.padHost.isHostRemoved()
                        && this.padHost.isPadFormed()
                        && this.padHost.isRocketFullyFueled();
            }
            if (this.legacyDockable != null && !this.legacyDockable.inFlight()) {
                return this.legacyDockable.getFuelTankCapacity() > 0L
                        && this.legacyDockable.getFuelTankAmount() >= this.legacyDockable.getFuelTankCapacity();
            }
            return false;
        }

        public float getFuelPercent() {
            if (this.padHost != null) {
                return this.padHost.getRocketFuelPercent();
            }
            if (this.legacyDockable != null && this.legacyDockable.getFuelTankCapacity() > 0L) {
                return Math.clamp((float) this.legacyDockable.getFuelTankAmount() * 100.0F / (float) this.legacyDockable.getFuelTankCapacity(), 0.0F, 100.0F);
            }
            return 0.0F;
        }

        public boolean isRocketLaunching() {
            if (this.padHost != null) {
                return !this.padHost.isHostRemoved() && this.padHost.isLaunchSequenceActive();
            }
            return this.legacyDockable != null && this.legacyDockable.inFlight();
        }
    }

    /**
     * Finds the first adjacent {@link ModularPadHost} (assembly hangar or dedicated landing pad),
     * either directly adjacent or via a linked pad/proxy tile in {@link MultiblockLinkManager}.
     */
    public static @Nullable ModularPadHost findAdjacentPadHost(@NotNull Level level, @NotNull BlockPos pos) {
        BlockPos.MutableBlockPos neighbor = SCAN_POS.get();
        int px = pos.getX();
        int py = pos.getY();
        int pz = pos.getZ();
        for (int i = 0; i < SCAN_ORDER.length; i++) {
            Direction dir = SCAN_ORDER[i];
            neighbor.set(px + dir.getStepX(), py + dir.getStepY(), pz + dir.getStepZ());
            if (!level.isLoaded(neighbor)) {
                continue;
            }
            ModularPadHost direct = resolvePadHostAt(level, neighbor);
            if (direct != null) {
                return direct;
            }
        }
        return null;
    }

    /**
     * Finds the first formed or unformed adjacent {@link HangarTerminalBlockEntity}.
     */
    public static @Nullable HangarTerminalBlockEntity findAdjacentHangarTerminal(@NotNull Level level, @NotNull BlockPos pos) {
        ModularPadHost host = findAdjacentPadHost(level, pos);
        return host instanceof HangarTerminalBlockEntity hangar ? hangar : null;
    }

    /**
     * Resolves an adjacent cargo-capable launch or landing pad (prioritizing modern {@link ModularPadHost}
     * terminals, then falling back to legacy {@link LaunchPadBlockEntity}).
     */
    public static @Nullable LinkedCargoTarget findAdjacentTarget(@NotNull Level level, @NotNull BlockPos machinePos) {
        BlockPos.MutableBlockPos neighbor = SCAN_POS.get();
        int px = machinePos.getX();
        int py = machinePos.getY();
        int pz = machinePos.getZ();
        for (int i = 0; i < SCAN_ORDER.length; i++) {
            Direction dir = SCAN_ORDER[i];
            neighbor.set(px + dir.getStepX(), py + dir.getStepY(), pz + dir.getStepZ());
            if (!level.isLoaded(neighbor)) {
                continue;
            }
            ModularPadHost host = resolvePadHostAt(level, neighbor);
            if (host != null) {
                return new LinkedCargoTarget(host.getHostBlockPos(), host, null);
            }
            LaunchPadBlockEntity legacyPad = resolveLegacyPadAt(level, neighbor);
            if (legacyPad != null) {
                return new LinkedCargoTarget(legacyPad.getBlockPos(), null, legacyPad.getDockedEntity());
            }
        }
        return null;
    }

    public static @Nullable ModularPadHost resolvePadHostAt(@NotNull Level level, @NotNull BlockPos pos) {
        BlockEntity directBe = level.getBlockEntity(pos);
        if (directBe instanceof ModularPadHost host && !host.isHostRemoved()) {
            return host;
        }
        BlockPos masterPos = MultiblockLinkManager.getMasterPos(level, pos);
        if (masterPos != null && level.isLoaded(masterPos)) {
            BlockEntity masterBe = level.getBlockEntity(masterPos);
            if (masterBe instanceof ModularPadHost host && !host.isHostRemoved()) {
                return host;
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
