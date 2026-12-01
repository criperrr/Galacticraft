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

import com.mojang.datafixers.util.Pair;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.s2c.SyncLaunchDestinationsPayload;
import dev.galacticraft.mod.screen.LaunchControllerMenu;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Automates unmanned pad-to-pad launches on an adjacent {@link ModularPadHost} (either a full VAB
 * {@code HangarTerminalBlockEntity} or a dedicated standalone {@code LandingPadTerminalBlockEntity})
 * using named global frequencies persisted in {@link LaunchFrequencySavedData}, 10 {@link AutoLaunchMode}
 * trigger policies (including custom timers 1s..3600s), and safe finite-TTL {@link TicketType} chunkloading.
 */
@SuppressWarnings("UnstableApiUsage")
public class LaunchControllerBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final long ENERGY_STANDBY_PER_TICK = 10L;
    public static final long ENERGY_CHUNKLOAD_PER_TICK = 40L;
    /** Radius 3 grants ChunkLevel 30/31 (ENTITY_TICKING) across the 3x3 chunk neighborhood covering pads straddling chunk borders. */
    public static final int CHUNK_TICKET_RADIUS = 3;
    public static final int CHUNK_TICKET_TTL_TICKS = 40;
    public static final int FALLBACK_RETURN_COOLDOWN_TICKS = 100;
    public static final int MIN_CUSTOM_DELAY_SECONDS = 1;
    public static final int MAX_CUSTOM_DELAY_SECONDS = 3600;
    public static final int DEFAULT_CUSTOM_DELAY_SECONDS = 60;

    public static final TicketType<ChunkPos> LAUNCH_CONTROLLER_TICKET = TicketType.create(
            "gc_launch_controller",
            Comparator.comparingLong(ChunkPos::toLong),
            CHUNK_TICKET_TTL_TICKS
    );

    private static final String TAG_PAD_NAME = "PadName";
    private static final String TAG_LOCAL_FREQ = "LocalFrequency";
    private static final String TAG_DEST_FREQ = "DestinationFrequency";
    private static final String TAG_AUTO_LAUNCH = "AutoLaunchEnabled";
    private static final String TAG_AUTO_MODE = "AutoLaunchMode";
    private static final String TAG_CUSTOM_DELAY_SEC = "CustomDelaySeconds";
    private static final String TAG_CHUNK_LOAD = "ChunkLoadEnabled";
    private static final String TAG_DOCKED_TICKS = "DockedTicks";
    private static final String TAG_FALLBACK_COOLDOWN = "FallbackCooldownTicks";

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 75)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY))
            ),
            MachineEnergyStorage.spec(
                    Galacticraft.CONFIG.machineEnergyStorageSize(),
                    (ENERGY_STANDBY_PER_TICK + ENERGY_CHUNKLOAD_PER_TICK) * 4L,
                    0
            )
    );

    private String padName = "";
    private String lastSyncedHostName = "";
    private int localFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    private int destinationFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    private boolean autoLaunchEnabled = false;
    private AutoLaunchMode autoLaunchMode = AutoLaunchMode.INSTANT;
    private int customDelaySeconds = DEFAULT_CUSTOM_DELAY_SECONDS;
    private boolean chunkLoadEnabled = false;

    private boolean padLinked = false;
    private boolean rocketPresent = false;
    private boolean rocketLaunching = false;
    private boolean frequencyConflict = false;
    private boolean destinationValid = false;
    private boolean chunkTicketActive = false;
    private int dockedTicks = 0;
    private int rocketFuelPercent = 0;
    private int rocketCargoOccupied = 0;
    private int rocketCargoCapacity = 0;
    private int fallbackCooldownTicks = 0;
    private int launchRetryCooldown = 0;
    private @Nullable ChunkPos loadedTicketChunk = null;
    private boolean frequencyDirty = true;

    public LaunchControllerBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.LAUNCH_CONTROLLER, pos, state, SPEC);
    }

    public @NotNull String getPadName() {
        return this.padName;
    }

    public void setPadName(@Nullable String name) {
        String clean = ModularPadHost.sanitizePadName(name);
        if (!clean.equals(this.padName)) {
            this.padName = clean;
            this.lastSyncedHostName = clean;
            this.frequencyDirty = true;
            if (this.level instanceof ServerLevel serverLevel) {
                ModularPadHost host = PadLinkHelper.findAdjacentPadHost(serverLevel, this.worldPosition);
                if (host != null && !clean.equals(host.getPadName())) {
                    host.setPadName(clean);
                }
                this.syncFrequencyRegistration(serverLevel);
            }
            this.setChanged();
        }
    }

    public void syncPadNameFromHost(@Nullable String hostName, @NotNull ServerLevel level) {
        String clean = ModularPadHost.sanitizePadName(hostName);
        this.lastSyncedHostName = clean;
        if (!clean.equals(this.padName)) {
            this.padName = clean;
            this.frequencyDirty = true;
            this.syncFrequencyRegistration(level);
            this.setChanged();
        }
    }

    public int getLocalFrequency() {
        return this.localFrequency;
    }

    public int getDestinationFrequency() {
        return this.destinationFrequency;
    }

    public boolean isAutoLaunchEnabled() {
        return this.autoLaunchEnabled;
    }

    public @NotNull AutoLaunchMode getAutoLaunchMode() {
        return this.autoLaunchMode;
    }

    public int getAutoLaunchModeOrdinal() {
        return this.autoLaunchMode.ordinal();
    }

    public boolean isChunkLoadEnabled() {
        return this.chunkLoadEnabled;
    }

    public boolean isPadLinked() {
        return this.padLinked;
    }

    public boolean isRocketPresent() {
        return this.rocketPresent;
    }

    public boolean isRocketLaunching() {
        return this.rocketLaunching;
    }

    public boolean isFrequencyConflict() {
        return this.frequencyConflict;
    }

    public boolean isDestinationValid() {
        return this.destinationValid;
    }

    public boolean isChunkTicketActive() {
        return this.chunkTicketActive;
    }

    public int getDockedTicks() {
        return this.dockedTicks;
    }

    public int getCustomDelaySeconds() {
        return this.customDelaySeconds;
    }

    public int getEffectiveDelayTicks() {
        if (!this.autoLaunchMode.isTimed()) {
            return 0;
        }
        return this.autoLaunchMode == AutoLaunchMode.CUSTOM_DELAY
                ? this.customDelaySeconds * 20
                : this.autoLaunchMode.delayTicks();
    }

    public int getRocketFuelPercent() {
        return this.rocketFuelPercent;
    }

    public int getRocketCargoOccupied() {
        return this.rocketCargoOccupied;
    }

    public int getRocketCargoCapacity() {
        return this.rocketCargoCapacity;
    }

    public static int clampCustomDelaySeconds(int seconds) {
        return Math.clamp(seconds, MIN_CUSTOM_DELAY_SECONDS, MAX_CUSTOM_DELAY_SECONDS);
    }

    public void setCustomDelaySeconds(int seconds) {
        this.customDelaySeconds = clampCustomDelaySeconds(seconds);
        this.setChanged();
    }

    /**
     * Attempts to set and register this controller's local frequency in {@link LaunchFrequencySavedData}.
     *
     * @return {@code true} if the frequency was registered or cleared without collision, {@code false}
     *         if another controller already owns that frequency.
     */
    public boolean setLocalFrequency(int rawFrequency) {
        int clamped = LaunchFrequencySavedData.clampFrequency(rawFrequency);
        this.localFrequency = clamped;
        this.frequencyDirty = true;
        boolean ok = true;
        if (this.level instanceof ServerLevel serverLevel) {
            ok = this.syncFrequencyRegistration(serverLevel);
            this.refreshDestinationValidity(serverLevel);
        }
        this.setChanged();
        return ok;
    }

    public void setDestinationFrequency(int rawFrequency) {
        this.destinationFrequency = LaunchFrequencySavedData.clampFrequency(rawFrequency);
        if (this.level instanceof ServerLevel serverLevel) {
            this.refreshDestinationValidity(serverLevel);
        }
        this.setChanged();
    }

    public void setAutoLaunchEnabled(boolean enabled) {
        this.autoLaunchEnabled = enabled;
        this.setChanged();
    }

    public void setAutoLaunchMode(@NotNull AutoLaunchMode mode) {
        this.autoLaunchMode = mode;
        this.setChanged();
    }

    public void setChunkLoadEnabled(boolean enabled) {
        this.chunkLoadEnabled = enabled;
        if (!enabled && this.level instanceof ServerLevel serverLevel) {
            this.releaseChunkTicket(serverLevel);
        }
        this.setChanged();
    }

    public boolean canAccess(@NotNull Player player) {
        var security = this.getSecurity();
        security.tryUpdate(player.getUUID());
        return security.hasAccess(player);
    }

    /**
     * Applies a full settings update received from the client UI. If a player enters a platform name
     * while {@code localFreq} is still {@code 0}, automatically assigns the next available frequency.
     */
    public void applyConfiguration(
            @Nullable String rawPadName,
            int localFreq,
            int destFreq,
            boolean autoLaunch,
            @NotNull AutoLaunchMode mode,
            int customDelaySeconds,
            boolean chunkLoad,
            boolean triggerManualLaunch,
            @Nullable ServerPlayer sender
    ) {
        String cleanName = ModularPadHost.sanitizePadName(rawPadName);
        int effectiveLocal = LaunchFrequencySavedData.clampFrequency(localFreq);
        if (effectiveLocal == LaunchFrequencySavedData.UNSET_FREQUENCY
                && !cleanName.isEmpty()
                && this.level instanceof ServerLevel serverLevel) {
            effectiveLocal = LaunchFrequencySavedData.get(serverLevel.getServer()).allocateFreeFrequency();
        }

        this.padName = cleanName;
        this.lastSyncedHostName = cleanName;
        if (this.level instanceof ServerLevel serverLevel) {
            ModularPadHost host = PadLinkHelper.findAdjacentPadHost(serverLevel, this.worldPosition);
            if (host != null && !cleanName.equals(host.getPadName())) {
                host.setPadName(cleanName);
            }
        }
        this.setLocalFrequency(effectiveLocal);
        this.setDestinationFrequency(destFreq);
        this.setAutoLaunchEnabled(autoLaunch);
        this.setAutoLaunchMode(mode);
        this.setCustomDelaySeconds(customDelaySeconds);
        this.setChunkLoadEnabled(chunkLoad);
        if (triggerManualLaunch && this.level instanceof ServerLevel serverLevel) {
            this.triggerManualAutonomousLaunch(serverLevel);
        }
        if (sender != null && this.level instanceof ServerLevel serverLevel) {
            this.sendDestinationsSync(sender, serverLevel);
        }
    }

    /**
     * Called when an autonomous rocket returns via safe fallback so this controller waits briefly
     * before re-evaluating automatic launch triggers.
     */
    public void onAutonomousFallbackReturned() {
        this.fallbackCooldownTicks = FALLBACK_RETURN_COOLDOWN_TICKS;
        this.dockedTicks = 0;
        this.setChanged();
    }

    /**
     * Manually triggers an autonomous unmanned pad-to-pad launch when energized and linked to a
     * docked rocket with a valid non-self destination frequency.
     */
    public boolean triggerManualAutonomousLaunch(@NotNull ServerLevel level) {
        if (!this.energyStorage().canExtract(ENERGY_STANDBY_PER_TICK)) {
            return false;
        }
        if (this.destinationFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY
                || this.destinationFrequency == this.localFrequency) {
            return false;
        }
        PadLinkHelper.LinkedCargoTarget target = PadLinkHelper.findAdjacentTarget(level, this.worldPosition);
        if (target == null || target.padHost() == null || !target.hasRocket() || target.isRocketLaunching()) {
            return false;
        }
        boolean started = target.padHost().startAutonomousLaunchSequence(
                this.localFrequency,
                this.destinationFrequency,
                this.worldPosition
        );
        if (started) {
            this.dockedTicks = 0;
            this.rocketLaunching = true;
            this.setChanged();
        }
        return started;
    }

    /**
     * Called by {@link dev.galacticraft.mod.content.block.machine.LaunchControllerBlock#onRemove}
     * when the block is broken or replaced to clean up both the global frequency index and chunk tickets.
     */
    public void onBlockBroken(@NotNull ServerLevel level) {
        this.releaseChunkTicket(level);
        LaunchFrequencySavedData.get(level.getServer()).unregisterAt(GlobalPos.of(level.dimension(), this.worldPosition));
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel) {
            this.releaseChunkTicket(serverLevel);
        }
        super.setRemoved();
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);

        // Auto-register any LaunchController placed next to a formed pad so it immediately appears
        // in the destination picker across all planets without requiring manual frequency setup.
        if (this.localFrequency == LaunchFrequencySavedData.UNSET_FREQUENCY
                && ((level.getGameTime() + pos.asLong()) % 10L) == 0L) {
            ModularPadHost host = PadLinkHelper.findAdjacentPadHost(level, pos);
            if (host != null && host.isPadFormed()) {
                this.autoRegisterWithHost(level, host);
            }
        }
    }

    private void autoRegisterWithHost(@NotNull ServerLevel level, @NotNull ModularPadHost host) {
        if (host.isLandingPadOnly()) {
            host.ensurePadRegistered(level);
        }
        String hostName = host.getPadName();
        if (this.padName.isEmpty() && !hostName.isEmpty()) {
            this.padName = hostName;
            this.lastSyncedHostName = hostName;
            this.setChanged();
        }
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        long requiredEnergy = ENERGY_STANDBY_PER_TICK + (this.chunkLoadEnabled ? ENERGY_CHUNKLOAD_PER_TICK : 0L);
        if (!this.energyStorage().canExtract(requiredEnergy)) {
            this.releaseChunkTicket(level);
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        this.energyStorage().extract(requiredEnergy);
        this.updateChunkTicket(level, this.chunkLoadEnabled);

        PadLinkHelper.LinkedCargoTarget target = PadLinkHelper.findAdjacentTarget(level, pos);
        ModularPadHost padHost = target != null ? target.padHost() : null;
        if (padHost != null) {
            String hostName = padHost.getPadName();
            if (!hostName.equals(this.lastSyncedHostName)) {
                this.lastSyncedHostName = hostName;
                if (!hostName.isEmpty() && !hostName.equals(this.padName)) {
                    this.padName = hostName;
                    this.frequencyDirty = true;
                    this.setChanged();
                }
            } else if (!this.padName.isEmpty() && hostName.isEmpty()) {
                padHost.setPadName(this.padName);
                this.lastSyncedHostName = this.padName;
            }
        }

        if (this.frequencyDirty || ((level.getGameTime() + pos.asLong()) % 20L) == 0L) {
            this.syncFrequencyRegistration(level);
            this.refreshDestinationValidity(level);
        }

        this.padLinked = padHost != null && padHost.isPadFormed();
        this.rocketPresent = this.padLinked && target.hasRocket();
        this.rocketLaunching = this.padLinked && target.isRocketLaunching();
        this.rocketFuelPercent = this.rocketPresent ? Math.round(target.getFuelPercent()) : 0;
        this.rocketCargoOccupied = this.rocketPresent ? target.getOccupiedSlotCount() : 0;
        this.rocketCargoCapacity = this.rocketPresent ? target.getTotalSlotCount() : 0;

        if (this.frequencyConflict) {
            return GCMachineStatuses.FREQUENCY_CONFLICT;
        }
        if (!this.padLinked) {
            this.dockedTicks = 0;
            this.launchRetryCooldown = 0;
            return GCMachineStatuses.NO_LAUNCH_PAD;
        }
        if (this.rocketLaunching) {
            this.dockedTicks = 0;
            this.launchRetryCooldown = 0;
            return GCMachineStatuses.LAUNCH_CONTROLLER_LAUNCHING;
        }
        if (!this.rocketPresent) {
            this.dockedTicks = 0;
            this.launchRetryCooldown = 0;
            return GCMachineStatuses.NO_ROCKET;
        }

        if (this.dockedTicks < Integer.MAX_VALUE - 1) {
            this.dockedTicks++;
        }
        if (this.fallbackCooldownTicks > 0) {
            this.fallbackCooldownTicks--;
        }
        if (this.launchRetryCooldown > 0) {
            this.launchRetryCooldown--;
        }

        if (this.autoLaunchEnabled
                && this.fallbackCooldownTicks == 0
                && this.launchRetryCooldown == 0
                && this.destinationFrequency > LaunchFrequencySavedData.UNSET_FREQUENCY
                && this.destinationFrequency != this.localFrequency
                && this.isAutoLaunchConditionMet(level, pos, target)) {
            boolean started = padHost.startAutonomousLaunchSequence(
                    this.localFrequency,
                    this.destinationFrequency,
                    this.worldPosition
            );
            if (started) {
                this.dockedTicks = 0;
                this.launchRetryCooldown = 0;
                this.rocketLaunching = true;
                this.setChanged();
                return GCMachineStatuses.LAUNCH_CONTROLLER_LAUNCHING;
            }
            this.launchRetryCooldown = 20;
        }

        if (this.destinationFrequency > LaunchFrequencySavedData.UNSET_FREQUENCY && !this.destinationValid) {
            return GCMachineStatuses.INVALID_DESTINATION;
        }
        return GCMachineStatuses.LAUNCH_CONTROLLER_READY;
    }

    @Override
    protected void tickDisabled(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        this.releaseChunkTicket(level);
    }

    private boolean isAutoLaunchConditionMet(
            @NotNull ServerLevel level,
            @NotNull BlockPos pos,
            @NotNull PadLinkHelper.LinkedCargoTarget target
    ) {
        return switch (this.autoLaunchMode) {
            case INSTANT -> true;
            case CARGO_IS_UNLOADED -> target.isCargoEmpty();
            case CARGO_IS_FULL -> target.getTotalSlotCount() > 0 && target.isCargoFull();
            case ROCKET_IS_FUELED -> target.isRocketFullyFueled();
            case TEN_SECOND_DELAY, THIRTY_SECOND_DELAY, ONE_MINUTE_DELAY, FIVE_MINUTE_DELAY, CUSTOM_DELAY ->
                    this.dockedTicks >= this.getEffectiveDelayTicks();
            case REDSTONE_SIGNAL -> level.hasNeighborSignal(pos);
        };
    }

    private boolean syncFrequencyRegistration(@NotNull ServerLevel level) {
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(level.getServer());
        GlobalPos selfPos = GlobalPos.of(level.dimension(), this.worldPosition);
        if (this.localFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY) {
            data.unregisterAt(selfPos);
            this.frequencyConflict = false;
            this.frequencyDirty = false;
            return true;
        }
        ModularPadHost host = PadLinkHelper.findAdjacentPadHost(level, this.worldPosition);
        if (host != null && !host.isLandingPadOnly()) {
            // Assembly platforms (VAB Hangars) can launch rockets but must never be registered as landing destinations.
            data.unregisterAt(selfPos);
            this.frequencyConflict = false;
            this.frequencyDirty = false;
            return true;
        }
        boolean landingOnly = host != null && host.isLandingPadOnly();
        String effectiveName = !this.padName.isEmpty() ? this.padName : (host != null ? host.getPadName() : "");

        boolean claimed = data.registerFrequency(this.localFrequency, selfPos, effectiveName, landingOnly);
        if (!claimed) {
            GlobalPos existingOwner = data.resolve(this.localFrequency);
            if (existingOwner != null && !existingOwner.equals(selfPos)) {
                ServerLevel ownerLevel = level.getServer().getLevel(existingOwner.dimension());
                if (ownerLevel == null || (ownerLevel.isLoaded(existingOwner.pos()) && !isValidRegistrationOwner(ownerLevel, existingOwner.pos()))) {
                    data.unregisterFrequencyIfMatches(this.localFrequency, existingOwner);
                    claimed = data.registerFrequency(this.localFrequency, selfPos, effectiveName, landingOnly);
                }
            }
        }
        this.frequencyConflict = !claimed;
        this.frequencyDirty = false;
        return claimed;
    }

    private void refreshDestinationValidity(@NotNull ServerLevel level) {
        if (this.destinationFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY
                || this.destinationFrequency == this.localFrequency) {
            this.destinationValid = false;
            return;
        }
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(level.getServer());
        LaunchFrequencySavedData.PadRegistration reg = data.resolveRegistration(this.destinationFrequency);
        this.destinationValid = reg != null && reg.landingPadOnly();
    }

    private void updateChunkTicket(@NotNull ServerLevel level, boolean shouldLoad) {
        if (!shouldLoad) {
            this.releaseChunkTicket(level);
            return;
        }
        ChunkPos currentChunk = new ChunkPos(this.worldPosition);
        if (!this.chunkTicketActive || !currentChunk.equals(this.loadedTicketChunk)) {
            if (this.loadedTicketChunk != null) {
                level.getChunkSource().removeRegionTicket(LAUNCH_CONTROLLER_TICKET, this.loadedTicketChunk, CHUNK_TICKET_RADIUS, this.loadedTicketChunk);
            }
            level.getChunkSource().addRegionTicket(LAUNCH_CONTROLLER_TICKET, currentChunk, CHUNK_TICKET_RADIUS, currentChunk);
            level.resetEmptyTime();
            this.loadedTicketChunk = currentChunk;
            this.chunkTicketActive = true;
        } else if (((level.getGameTime() + this.worldPosition.asLong()) % 20L) == 0L) {
            level.getChunkSource().addRegionTicket(LAUNCH_CONTROLLER_TICKET, currentChunk, CHUNK_TICKET_RADIUS, currentChunk);
            level.resetEmptyTime();
        }
    }

    private void releaseChunkTicket(@NotNull ServerLevel level) {
        if (this.loadedTicketChunk != null) {
            level.getChunkSource().removeRegionTicket(LAUNCH_CONTROLLER_TICKET, this.loadedTicketChunk, CHUNK_TICKET_RADIUS, this.loadedTicketChunk);
            this.loadedTicketChunk = null;
        }
        this.chunkTicketActive = false;
    }

    private static boolean isValidRegistrationOwner(@NotNull ServerLevel level, @NotNull BlockPos pos) {
        var be = level.getBlockEntity(pos);
        if (be instanceof LaunchControllerBlockEntity ctrl && !ctrl.isRemoved()) {
            return true;
        }
        return be instanceof ModularPadHost host && !host.isHostRemoved() && host.isPadFormed() && host.isLandingPadOnly();
    }

    public void sendDestinationsSync(@NotNull ServerPlayer player, @NotNull ServerLevel level) {
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(level.getServer());
        ModularPadHost selfHost = PadLinkHelper.findAdjacentPadHost(level, this.worldPosition);
        GlobalPos selfHostGlobal = (selfHost != null && selfHost.isPadFormed())
                ? GlobalPos.of(level.dimension(), selfHost.getHostBlockPos().immutable())
                : null;
        GlobalPos selfCtrlGlobal = GlobalPos.of(level.dimension(), this.worldPosition.immutable());

        Map<GlobalPos, SyncLaunchDestinationsPayload.DestinationEntry> dedupByHost = new LinkedHashMap<>();
        for (LaunchFrequencySavedData.PadRegistration reg : data.allRegistrations()) {
            ServerLevel ownerLevel = level.getServer().getLevel(reg.pos().dimension());
            if (ownerLevel == null) {
                data.unregisterFrequencyIfMatches(reg.frequency(), reg.pos());
                continue;
            }
            GlobalPos canonicalKey = reg.pos();
            String resolvedName = reg.name();
            boolean landingOnly = reg.landingPadOnly();

            if (ownerLevel.isLoaded(reg.pos().pos())) {
                var be = ownerLevel.getBlockEntity(reg.pos().pos());
                if (be instanceof ModularPadHost host && !host.isHostRemoved() && host.isPadFormed()) {
                    if (!host.isLandingPadOnly()) {
                        data.unregisterFrequencyIfMatches(reg.frequency(), reg.pos());
                        continue;
                    }
                    canonicalKey = GlobalPos.of(reg.pos().dimension(), host.getHostBlockPos().immutable());
                    if (!host.getPadName().isEmpty()) {
                        resolvedName = host.getPadName();
                    }
                    landingOnly = true;
                } else if (be instanceof LaunchControllerBlockEntity ctrl && !ctrl.isRemoved()) {
                    ModularPadHost linked = PadLinkHelper.findAdjacentPadHost(ownerLevel, reg.pos().pos());
                    if (linked == null || !linked.isPadFormed() || !linked.isLandingPadOnly()) {
                        if (linked != null && !linked.isLandingPadOnly()) {
                            data.unregisterFrequencyIfMatches(reg.frequency(), reg.pos());
                        }
                        continue;
                    }
                    canonicalKey = GlobalPos.of(reg.pos().dimension(), linked.getHostBlockPos().immutable());
                    if (resolvedName.isEmpty() && !linked.getPadName().isEmpty()) {
                        resolvedName = linked.getPadName();
                    }
                    landingOnly = true;
                } else {
                    data.unregisterFrequencyIfMatches(reg.frequency(), reg.pos());
                    continue;
                }
            }

            // Only dedicated landing pads are valid autonomous landing destinations (never VAB assembly platforms)
            if (!landingOnly) {
                continue;
            }

            // Never list this controller or its own attached pad as a destination for itself
            if (reg.pos().equals(selfCtrlGlobal)
                    || (this.localFrequency > LaunchFrequencySavedData.UNSET_FREQUENCY && reg.frequency() == this.localFrequency)
                    || (selfHostGlobal != null && canonicalKey.equals(selfHostGlobal))) {
                continue;
            }

            SyncLaunchDestinationsPayload.DestinationEntry candidate = new SyncLaunchDestinationsPayload.DestinationEntry(
                    reg.frequency(),
                    resolvedName,
                    reg.pos().dimension().location(),
                    landingOnly
            );
            SyncLaunchDestinationsPayload.DestinationEntry existing = dedupByHost.get(canonicalKey);
            if (existing == null || (existing.name().isBlank() && !candidate.name().isBlank())) {
                dedupByHost.put(canonicalKey, candidate);
            }
        }
        String effectiveLocalName = !this.padName.isEmpty()
                ? this.padName
                : (selfHost != null ? selfHost.getPadName() : "");
        ServerPlayNetworking.send(player, new SyncLaunchDestinationsPayload(effectiveLocalName, new ArrayList<>(dedupByHost.values())));
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.padName.isEmpty()) {
            tag.putString(TAG_PAD_NAME, this.padName);
        }
        tag.putInt(TAG_LOCAL_FREQ, this.localFrequency);
        tag.putInt(TAG_DEST_FREQ, this.destinationFrequency);
        tag.putBoolean(TAG_AUTO_LAUNCH, this.autoLaunchEnabled);
        tag.putInt(TAG_AUTO_MODE, this.autoLaunchMode.ordinal());
        tag.putInt(TAG_CUSTOM_DELAY_SEC, this.customDelaySeconds);
        tag.putBoolean(TAG_CHUNK_LOAD, this.chunkLoadEnabled);
        tag.putInt(TAG_DOCKED_TICKS, this.dockedTicks);
        tag.putInt(TAG_FALLBACK_COOLDOWN, this.fallbackCooldownTicks);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.padName = tag.contains(TAG_PAD_NAME, Tag.TAG_STRING)
                ? ModularPadHost.sanitizePadName(tag.getString(TAG_PAD_NAME))
                : "";
        this.lastSyncedHostName = this.padName;
        this.localFrequency = LaunchFrequencySavedData.clampFrequency(tag.getInt(TAG_LOCAL_FREQ));
        this.destinationFrequency = LaunchFrequencySavedData.clampFrequency(tag.getInt(TAG_DEST_FREQ));
        this.autoLaunchEnabled = tag.getBoolean(TAG_AUTO_LAUNCH);
        this.autoLaunchMode = AutoLaunchMode.byOrdinal(tag.getInt(TAG_AUTO_MODE));
        this.customDelaySeconds = tag.contains(TAG_CUSTOM_DELAY_SEC)
                ? clampCustomDelaySeconds(tag.getInt(TAG_CUSTOM_DELAY_SEC))
                : DEFAULT_CUSTOM_DELAY_SECONDS;
        this.chunkLoadEnabled = tag.getBoolean(TAG_CHUNK_LOAD);
        this.dockedTicks = Math.max(0, tag.getInt(TAG_DOCKED_TICKS));
        this.fallbackCooldownTicks = Math.max(0, tag.getInt(TAG_FALLBACK_COOLDOWN));
        this.frequencyDirty = true;
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        if (player instanceof ServerPlayer serverPlayer && this.level instanceof ServerLevel serverLevel) {
            ModularPadHost host = PadLinkHelper.findAdjacentPadHost(serverLevel, this.worldPosition);
            if (host != null && host.isPadFormed()) {
                this.autoRegisterWithHost(serverLevel, host);
            }
            this.sendDestinationsSync(serverPlayer, serverLevel);
            return new LaunchControllerMenu(syncId, serverPlayer, this);
        }
        return null;
    }
}
