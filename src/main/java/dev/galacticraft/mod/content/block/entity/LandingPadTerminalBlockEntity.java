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

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.assembly.AttachmentNode.CrossfeedMode;
import dev.galacticraft.api.rocket.assembly.RadialBoosterGroup;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.assembly.RocketStageNode;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.data.RocketPartComposition;
import dev.galacticraft.api.rocket.part.data.RocketPartStats;
import dev.galacticraft.api.rocket.part.modular.FootprintMode;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionHost;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformPadDetector;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeAnchorRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeBonuses;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import dev.galacticraft.mod.content.block.rocket.ModularRocketPartBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.content.rocket.assembly.RocketAssemblyGraphBuilder;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.part.RocketPartCostCalculator;
import dev.galacticraft.mod.content.rocket.physics.ModularFlightPhysics;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.content.rocket.physics.PropellantType;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.disaster.PlatformDefenseHost;
import dev.galacticraft.mod.disaster.PlatformDefenseRegistry;
import dev.galacticraft.mod.particle.EntityParticleOption;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.screen.LandingPadTerminalMenu;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Dedicated open-sky Landing Pad host ({@link ModularPadHost}) separate from the VAB
 * {@link HangarTerminalBlockEntity}. Manages a flat reinforced deck of {@link ReinforcedLaunchPadBlock}
 * tiles ({@code 3x3} through {@code 11x11}) with zero gantry/assembly tower, adopting landed modular
 * rockets, exposing cargo/fuel transfer for {@code CargoLoader}, {@code CargoUnloader}, and pipes,
 * and supporting both manual and {@code LaunchController}-driven re-launches.
 */
@SuppressWarnings("UnstableApiUsage")
public class LandingPadTerminalBlockEntity extends BlockEntity
        implements PlatformCollisionHost, dev.galacticraft.mod.content.block.platform.PlatformLightingHost, PlatformDefenseHost, ModularPadHost, ExtendedScreenHandlerFactory<BlockPos> {
    public static final int LAUNCH_COUNTDOWN_TOTAL_TICKS = HangarTerminalBlockEntity.LAUNCH_COUNTDOWN_TOTAL_TICKS;
    public static final int THRUST_BUILDUP_START_TICKS = HangarTerminalBlockEntity.THRUST_BUILDUP_START_TICKS;
    public static final int MAX_UPGRADE_SLOTS = 2;

    private static final String TAG_PAD_NAME = "PadName";
    private static final String TAG_PAD_FREQUENCY = "PadFrequency";
    private static final String TAG_PAD_SIZE = "PadSize";
    private static final String TAG_FORMED = "Formed";
    private static final String TAG_PAD_CENTER_OFFSET = "PadCenterOffset";
    private static final String TAG_DECK_WIDTH_X = "DeckWidthX";
    private static final String TAG_DECK_DEPTH_Z = "DeckDepthZ";
    private static final String TAG_LINKED_TILES = "LinkedTiles";
    private static final String TAG_SAVED_BLOCKS = "SavedBlocks";
    private static final String TAG_ACTIVE_PROXIES = "ActiveProxies";
    private static final String TAG_ACTIVE_UPGRADE_PROXIES = "ActiveUpgradeProxies";
    private static final String TAG_UPGRADE_SLOTS = "UpgradeSlots";
    private static final String TAG_INSTALLED_UPGRADE_MASK = "InstalledUpgradeMask";
    private static final String TAG_ROCKET_DOCKED = "RocketDocked";
    private static final String TAG_DOCKED_PARTS = "DockedParts";
    private static final String TAG_ASSEMBLY_GRAPH = "AssemblyGraph";
    private static final String TAG_ROCKET_ENERGY = "RocketEnergy";
    private static final String TAG_ROCKET_OXYGEN = "RocketOxygen";
    private static final String TAG_ROCKET_CARGO = "RocketCargo";
    private static final String TAG_LAUNCH_COUNTDOWN = "LaunchCountdown";
    private static final String TAG_AUTONOMOUS_PENDING = "AutonomousPending";
    private static final String TAG_AUTONOMOUS_ORIGIN_FREQ = "AutonomousOriginFreq";
    private static final String TAG_AUTONOMOUS_DEST_FREQ = "AutonomousDestFreq";
    private static final String TAG_AUTONOMOUS_CTRL_POS = "AutonomousCtrlPos";
    private static final String TAG_TELEMETRY_FORECAST = "TelemetryForecast";
    private static final String TAG_TELEMETRY_FORECAST_CAT = "TelemetryForecastCat";
    private static final String TAG_LIGHTING_ZONE_MASK = "LightingZoneMask";
    private static final String TAG_LIGHTING_AUTO_NIGHT = "LightingAutoNight";
    private static final String TAG_LIGHTING_AUTO_NIGHT_DARK = "LightingAutoNightDark";

    private String padName = "";
    private int padFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    private PlatformSize padSize = PlatformSize.SIZE_3X3;
    private boolean formed = false;
    private boolean tearingDown = false;
    private BlockPos padCenterOffset = new BlockPos(0, 0, -3);
    private int deckWidthX = PlatformSize.SIZE_3X3.padDeckWidth();
    private int deckDepthZ = PlatformSize.SIZE_3X3.padDeckWidth();
    private int lightingZoneMask = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK;
    private boolean lightingAutoNight = false;
    private boolean lightingAutoNightDark = true;
    private final List<BlockPos> linkedPadTiles = new ArrayList<>();
    private final Long2ObjectOpenHashMap<BlockState> savedBlocks = new Long2ObjectOpenHashMap<>();
    private final List<BlockPos> activeProxies = new ArrayList<>();
    private final List<BlockPos> activeUpgradeProxies = new ArrayList<>();
    private boolean proxyLightsSynced = false;
    private final List<PlatformUpgradeSlotState> upgradeSlots = new ArrayList<>(MAX_UPGRADE_SLOTS);
    private int installedUpgradeMask = 0;
    private int meteorDeflectorCooldownTicks = 0;
    private String telemetryForecastSummary = "";
    private int telemetryForecastCategory = 0;

    private boolean rocketDocked = false;
    private boolean tearingDownRocket = false;
    private final List<BlockPos> dockedRocketParts = new ArrayList<>();
    private RocketAssemblyGraph assemblyGraph = RocketAssemblyGraph.EMPTY;
    private long rocketEnergyGj = 0L;
    private long rocketOxygenDroplets = 0L;

    private final SimpleContainer rocketCargo = new SimpleContainer(SpatialRocketCargoHelper.MAX_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            LandingPadTerminalBlockEntity.this.setChanged();
        }
    };
    private final Storage<ItemVariant> rocketCargoStorage = SpatialRocketCargoHelper.createStorage(this.rocketCargo, this::getRocketCargoSlotCapacity);
    private final Storage<FluidVariant> rocketFuelStorage = new PadFuelTankStorage();
    private final EnergyStorage rocketEnergyStorage = new PadRocketEnergyStorage();

    private int launchCountdownTicks = 0;
    private boolean autonomousLaunchPending = false;
    private int autonomousOriginFrequency = 0;
    private int autonomousDestinationFrequency = 0;
    private @Nullable BlockPos autonomousOriginControllerPos = null;
    private final List<UUID> launchCrewUuids = new ArrayList<>();

    public LandingPadTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.LANDING_PAD_TERMINAL, pos, state);
        Direction facing = state.hasProperty(LandingPadTerminalBlock.FACING) ? state.getValue(LandingPadTerminalBlock.FACING) : Direction.NORTH;
        this.padCenterOffset = computeDefaultCenterOffset(facing, this.padSize);
        this.ensureUpgradeSlotListSize();
    }

    private static BlockPos computeDefaultCenterOffset(Direction facing, PlatformSize size) {
        int halfSpan = size.padDeckWidth() / 2;
        Direction back = facing.getOpposite();
        return BlockPos.ZERO.relative(back, halfSpan + 1);
    }

    public @NotNull PlatformSize getPadSize() {
        return this.padSize;
    }

    public void setPadSize(@NotNull PlatformSize size) {
        if (this.formed) {
            return;
        }
        this.padSize = size;
        this.padCenterOffset = computeDefaultCenterOffset(this.getPadFacing(), size);
        this.deckWidthX = size.padDeckWidth();
        this.deckDepthZ = size.padDeckWidth();
        this.setChanged();
        this.sync();
    }

    public int getDeckWidthX() {
        return this.deckWidthX > 0 ? this.deckWidthX : this.padSize.padDeckWidth();
    }

    public int getDeckDepthZ() {
        return this.deckDepthZ > 0 ? this.deckDepthZ : this.padSize.padDeckWidth();
    }

    public @NotNull Storage<FluidVariant> getFuelStorage() {
        return this.rocketFuelStorage;
    }

    @Override
    public @Nullable Storage<FluidVariant> getRocketFluidStorage() {
        return this.isRocketDocked() ? this.rocketFuelStorage : null;
    }

    @Override
    public @Nullable EnergyStorage getRocketEnergyStorage() {
        return this.isRocketDocked() ? this.rocketEnergyStorage : null;
    }

    @Override
    public int getFuelTransferMultiplier() {
        return PlatformUpgradeBonuses.fuelFlowMultiplier(this.getOperationalUpgradeTier(PlatformUpgradeFamily.PROPELLANT));
    }

    public double getBoilOffRemainingMultiplier() {
        return PlatformUpgradeBonuses.boilOffRemainingMultiplier(this.getOperationalUpgradeTier(PlatformUpgradeFamily.PROPELLANT));
    }

    public double getTelemetryLinkRangeBlocks() {
        return PlatformUpgradeBonuses.telemetryLinkRangeBlocks(this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY));
    }

    public float getAscentFuelMultiplier() {
        return PlatformUpgradeBonuses.ascentFuelMultiplier(this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY));
    }

    public @NotNull String getTelemetryForecastSummary() {
        return this.telemetryForecastSummary;
    }

    public int getTelemetryForecastCategory() {
        return this.telemetryForecastCategory;
    }

    public boolean hasBlockingUpgradeConstruction() {
        this.ensureUpgradeSlotListSize();
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot.isWorkInProgress() && slot.family() != null && slot.family().blocksLaunchDuringWork()) {
                return true;
            }
        }
        return false;
    }

    public @NotNull String getRuntimeModelKey() {
        return switch (this.padSize) {
            case SIZE_1X1, SIZE_3X3 -> "landing_pad_3x3";
            case SIZE_5X5 -> "landing_pad_5x5";
            case SIZE_7X7, SIZE_9X9, SIZE_11X11 -> "landing_pad_7x7";
        };
    }

    public @Nullable String getCollisionModelKey() {
        return switch (this.padSize) {
            case SIZE_3X3 -> "landing_pad_3x3";
            case SIZE_5X5 -> "landing_pad_5x5";
            case SIZE_7X7 -> "landing_pad_7x7";
            default -> null;
        };
    }

    public float getRuntimeModelXzScale() {
        return switch (this.padSize) {
            case SIZE_1X1 -> 3.0F / 5.0F;
            case SIZE_9X9 -> 11.0F / 9.0F;
            case SIZE_11X11 -> 13.0F / 9.0F;
            default -> 1.0F;
        };
    }

    /**
     * Returns the 4 color-coded lateral perimeter I/O ports for this landing pad in local
     * coordinates centered on {@code padCenter (0, 0, 0)}.
     */
    public @NotNull List<PlatformBlueprint.IoPort> getIoPorts() {
        return computeIoPortsForSize(this.padSize);
    }

    public static @NotNull List<PlatformBlueprint.IoPort> computeIoPortsForSize(@NotNull PlatformSize size) {
        int deckWidth = size.padDeckWidth();
        int half = deckWidth / 2;
        if (deckWidth >= 5) {
            return List.of(
                    new PlatformBlueprint.IoPort(new BlockPos(-2, 0, half), Direction.SOUTH, PlatformIoPortType.WATER),
                    new PlatformBlueprint.IoPort(new BlockPos(-1, 0, half), Direction.SOUTH, PlatformIoPortType.PROPELLANT),
                    new PlatformBlueprint.IoPort(new BlockPos(1, 0, half), Direction.SOUTH, PlatformIoPortType.ENERGY),
                    new PlatformBlueprint.IoPort(new BlockPos(2, 0, half), Direction.SOUTH, PlatformIoPortType.CARGO)
            );
        }
        return List.of(
                new PlatformBlueprint.IoPort(new BlockPos(-1, 0, half), Direction.SOUTH, PlatformIoPortType.PROPELLANT),
                new PlatformBlueprint.IoPort(new BlockPos(1, 0, half), Direction.SOUTH, PlatformIoPortType.ENERGY),
                new PlatformBlueprint.IoPort(new BlockPos(half, 0, half - 1), Direction.EAST, PlatformIoPortType.WATER),
                new PlatformBlueprint.IoPort(new BlockPos(half, 0, half - 2), Direction.EAST, PlatformIoPortType.CARGO)
        );
    }

    public @Nullable PlatformBlueprint.IoPort getIoPortAt(@NotNull BlockPos worldPos) {
        if (!this.formed) {
            return null;
        }
        BlockPos local = PlatformBlueprint.toLocalPos(this.getPadCenterPos(), this.getPadFacing(), worldPos);
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            if (port.localPos().equals(local)) {
                return port;
            }
        }
        return null;
    }

    public @Nullable BlockPos getWorldIoPortPos(@NotNull PlatformIoPortType portType) {
        if (!this.formed) {
            return null;
        }
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            if (port.portType() == portType) {
                return PlatformBlueprint.toWorldPos(this.getPadCenterPos(), this.getPadFacing(), port.localPos());
            }
        }
        return null;
    }

    public @Nullable Direction getWorldIoPortFacing(@NotNull PlatformIoPortType portType) {
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            if (port.portType() == portType) {
                return PlatformBlueprint.toWorldDirection(this.getPadFacing(), port.localOutwardFacing());
            }
        }
        return null;
    }

    // --- 2 Internal Upgrade Slots (Propelente + Telemetria/Segurança) ---

    public static boolean isUpgradeFamilyAllowed(@Nullable PlatformUpgradeFamily family) {
        return family == PlatformUpgradeFamily.PROPELLANT
                || family == PlatformUpgradeFamily.TELEMETRY
                || family == PlatformUpgradeFamily.SAFETY;
    }

    public static @NotNull PlatformUpgradeTier maxUpgradeTierForSize(@NotNull PlatformSize size) {
        return switch (size) {
            case SIZE_1X1, SIZE_3X3 -> PlatformUpgradeTier.MK1;
            case SIZE_5X5 -> PlatformUpgradeTier.MK2;
            case SIZE_7X7, SIZE_9X9, SIZE_11X11 -> PlatformUpgradeTier.MK3;
        };
    }

    public @NotNull PlatformUpgradeTier getMaxAllowedUpgradeTier() {
        return maxUpgradeTierForSize(this.padSize);
    }

    private void ensureUpgradeSlotListSize() {
        while (this.upgradeSlots.size() < MAX_UPGRADE_SLOTS) {
            this.upgradeSlots.add(new PlatformUpgradeSlotState());
        }
        while (this.upgradeSlots.size() > MAX_UPGRADE_SLOTS) {
            this.upgradeSlots.remove(this.upgradeSlots.size() - 1);
        }
    }

    public int getUpgradeSlotCount() {
        this.ensureUpgradeSlotListSize();
        return this.upgradeSlots.size();
    }

    public @Nullable PlatformUpgradeSlotState getUpgradeSlot(int slotIndex) {
        this.ensureUpgradeSlotListSize();
        if (slotIndex < 0 || slotIndex >= this.upgradeSlots.size()) {
            return null;
        }
        return this.upgradeSlots.get(slotIndex);
    }

    public int getInstalledUpgradeMask() {
        return this.installedUpgradeMask;
    }

    @Override
    public @Nullable PlatformUpgradeTier getOperationalUpgradeTier(@NotNull PlatformUpgradeFamily family) {
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot.isOperational() && slot.family() == family) {
                return slot.tier();
            }
        }
        return null;
    }

    public @Nullable String getUpgradeModificationBlockReason() {
        if (!this.formed) {
            return "Forme o Pad de Pouso antes de instalar upgrades.";
        }
        if (this.isLaunchSequenceActive()) {
            return "Não é possível modificar upgrades durante a contagem T-10s.";
        }
        if (this.isRocketDocked() && this.assemblyGraph.totalCurrentFuelDroplets() > 0L) {
            return "Esvazie ou remova o foguete abastecido antes de modificar upgrades.";
        }
        return null;
    }

    public boolean tryInstallUpgradeFromInventory(ServerPlayer player, int invSlot, int preferredSlot) {
        if (player == null || this.level == null || this.level.isClientSide) {
            return false;
        }
        if (invSlot < 0 || invSlot >= player.getInventory().getContainerSize()) {
            return false;
        }
        ItemStack stack = player.getInventory().getItem(invSlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof PlatformUpgradeItem)) {
            return false;
        }
        this.ensureUpgradeSlotListSize();
        int targetSlot = -1;
        if (preferredSlot >= 0 && preferredSlot < this.upgradeSlots.size() && this.upgradeSlots.get(preferredSlot).isEmpty()) {
            targetSlot = preferredSlot;
        } else {
            for (int i = 0; i < this.upgradeSlots.size(); i++) {
                if (this.upgradeSlots.get(i).isEmpty()) {
                    targetSlot = i;
                    break;
                }
            }
        }
        if (targetSlot < 0) {
            this.notifyUpgradeOperator(player, "Ambos os slots internos do Pad de Pouso estão ocupados.", true);
            return false;
        }
        return this.tryInstallUpgrade(targetSlot, stack, player);
    }

    public boolean tryInstallUpgrade(int slotIndex, ItemStack stack, @Nullable ServerPlayer player) {
        if (this.level == null || this.level.isClientSide || stack.isEmpty() || !(stack.getItem() instanceof PlatformUpgradeItem upgradeItem)) {
            return false;
        }
        this.ensureUpgradeSlotListSize();
        if (slotIndex < 0 || slotIndex >= this.upgradeSlots.size()) {
            return false;
        }
        String blockReason = this.getUpgradeModificationBlockReason();
        if (blockReason != null) {
            this.notifyUpgradeOperator(player, blockReason, true);
            return false;
        }
        PlatformUpgradeSlotState slot = this.upgradeSlots.get(slotIndex);
        if (!slot.isEmpty()) {
            this.notifyUpgradeOperator(player, "Slot #" + (slotIndex + 1) + " já está ocupado.", true);
            return false;
        }
        PlatformUpgradeFamily family = upgradeItem.getFamily();
        PlatformUpgradeTier tier = upgradeItem.getTier();
        if (!isUpgradeFamilyAllowed(family)) {
            this.notifyUpgradeOperator(player, "Pad de Pouso aceita apenas Propelente, Telemetria ou Segurança.", true);
            return false;
        }
        PlatformUpgradeTier maxTier = this.getMaxAllowedUpgradeTier();
        if (tier.level() > maxTier.level()) {
            this.notifyUpgradeOperator(
                    player,
                    "Porte " + this.padSize.getSerializedName() + " do Pad de Pouso suporta no máximo " + maxTier.displayLabel() + ".",
                    true
            );
            return false;
        }
        for (PlatformUpgradeSlotState existing : this.upgradeSlots) {
            if (!existing.isEmpty() && existing.family() == family) {
                this.notifyUpgradeOperator(player, "Este Pad de Pouso já possui um módulo desta família (limite: 1/família).", true);
                return false;
            }
        }

        boolean creative = player != null && player.isCreative();
        GCModDifficulty difficulty = this.level instanceof ServerLevel sl
                ? DifficultyProfileSavedData.get(sl).getDifficulty()
                : GCModDifficulty.NORMAL;
        int buildTicks = tier.scaledConstructionTicks(difficulty, creative);

        if (!creative) {
            stack.shrink(1);
        }
        slot.beginInstall(family, tier, buildTicks);
        this.recomputeInstalledUpgradeMask();
        this.syncUpgradeCollisionProxies();

        if (buildTicks <= 0) {
            this.level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.85F, 1.15F);
            this.notifyUpgradeOperator(player, "Upgrade " + family.getSerializedName() + " " + tier.displayLabel() + " instalado instantaneamente.", false);
        } else {
            this.level.playSound(null, this.worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.9F, 1.0F);
            this.notifyUpgradeOperator(player, "Obra iniciada: " + family.getSerializedName() + " " + tier.displayLabel() + " (" + (buildTicks / 20) + "s).", false);
        }
        this.setChanged();
        this.sync();
        return true;
    }

    public boolean tryRemoveOrCancelUpgrade(int slotIndex, @Nullable ServerPlayer player) {
        if (this.level == null || this.level.isClientSide) {
            return false;
        }
        this.ensureUpgradeSlotListSize();
        if (slotIndex < 0 || slotIndex >= this.upgradeSlots.size()) {
            return false;
        }
        PlatformUpgradeSlotState slot = this.upgradeSlots.get(slotIndex);
        if (slot.isEmpty()) {
            return false;
        }
        PlatformUpgradeFamily family = slot.family();
        PlatformUpgradeTier tier = slot.tier();

        if (slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING) {
            slot.clear();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.giveOrDropUpgradeItem(family, tier, player);
            this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 0.9F);
            this.notifyUpgradeOperator(player, "Instalação cancelada; módulo devolvido.", false);
            this.setChanged();
            this.sync();
            return true;
        }
        if (slot.workState() == PlatformUpgradeSlotState.WorkState.REMOVING) {
            slot.restoreInstalled();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.level.playSound(null, this.worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
            this.notifyUpgradeOperator(player, "Desmontagem cancelada; módulo mantido ativo.", false);
            this.setChanged();
            this.sync();
            return true;
        }

        String blockReason = this.getUpgradeModificationBlockReason();
        if (blockReason != null) {
            this.notifyUpgradeOperator(player, blockReason, true);
            return false;
        }

        boolean creative = player != null && player.isCreative();
        GCModDifficulty difficulty = this.level instanceof ServerLevel sl
                ? DifficultyProfileSavedData.get(sl).getDifficulty()
                : GCModDifficulty.NORMAL;
        int removeTicks = tier.scaledConstructionTicks(difficulty, creative);
        if (removeTicks <= 0) {
            slot.clear();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.giveOrDropUpgradeItem(family, tier, player);
            this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
            this.notifyUpgradeOperator(player, "Módulo removido.", false);
            this.setChanged();
            this.sync();
            return true;
        }

        slot.beginRemove(removeTicks);
        this.recomputeInstalledUpgradeMask();
        this.syncUpgradeCollisionProxies();
        this.level.playSound(null, this.worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.9F, 0.9F);
        this.notifyUpgradeOperator(player, "Desmontagem iniciada (" + (removeTicks / 20) + "s · clique novamente para cancelar).", false);
        this.setChanged();
        this.sync();
        return true;
    }

    private void tickUpgradeConstruction(@NotNull ServerLevel serverLevel) {
        if (this.upgradeSlots.isEmpty()) {
            return;
        }
        boolean changed = false;
        boolean periodicSync = (serverLevel.getGameTime() % 5L) == 0L;
        boolean anyWorkActive = false;

        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (!slot.isWorkInProgress()) {
                continue;
            }
            anyWorkActive = true;
            if ((serverLevel.getGameTime() % 10L) == 0L) {
                BlockPos center = this.getPadCenterPos();
                serverLevel.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        center.getX() + 0.5,
                        center.getY() + 0.9,
                        center.getZ() + 0.5,
                        4,
                        0.45,
                        0.2,
                        0.45,
                        0.03
                );
            }
            if (slot.tickWork()) {
                PlatformUpgradeFamily family = slot.family();
                PlatformUpgradeTier tier = slot.tier();
                if (slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING && family != null && tier != null) {
                    slot.setInstalled(family, tier);
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.15F);
                } else if (slot.workState() == PlatformUpgradeSlotState.WorkState.REMOVING) {
                    slot.clear();
                    if (family != null && tier != null) {
                        this.giveOrDropUpgradeItem(family, tier, null);
                    }
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 0.95F);
                }
                this.recomputeInstalledUpgradeMask();
                this.syncUpgradeCollisionProxies();
                changed = true;
            }
        }
        if (changed || (anyWorkActive && periodicSync)) {
            this.setChanged();
            this.sync();
        }
    }

    private void recomputeInstalledUpgradeMask() {
        int mask = 0;
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot.isOperational() && slot.family() != null) {
                mask |= slot.family().bitMask();
            }
        }
        this.installedUpgradeMask = mask;
    }

    private void giveOrDropUpgradeItem(@Nullable PlatformUpgradeFamily family, @Nullable PlatformUpgradeTier tier, @Nullable ServerPlayer player) {
        if (family == null || tier == null || this.level == null) {
            return;
        }
        ItemStack refund = new ItemStack(GCItems.getPlatformUpgradeItem(family, tier));
        if (player != null && player.isAlive() && !player.isCreative()) {
            if (!player.getInventory().add(refund)) {
                player.drop(refund, false);
            }
        } else if (player == null) {
            Containers.dropItemStack(
                    this.level,
                    this.worldPosition.getX() + 0.5,
                    this.worldPosition.getY() + 1.0,
                    this.worldPosition.getZ() + 0.5,
                    refund
            );
        }
    }

    private void dropAllUpgrades(@NotNull ServerLevel serverLevel) {
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (!slot.isEmpty() && slot.family() != null && slot.tier() != null) {
                ItemStack refund = new ItemStack(GCItems.getPlatformUpgradeItem(slot.family(), slot.tier()));
                Containers.dropItemStack(
                        serverLevel,
                        this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 1.0,
                        this.worldPosition.getZ() + 0.5,
                        refund
                );
            }
            slot.clear();
        }
        this.installedUpgradeMask = 0;
    }

    private void notifyUpgradeOperator(@Nullable ServerPlayer player, String msg, boolean error) {
        if (player != null) {
            player.displayClientMessage(
                    Component.literal("[POUSO] " + msg).withStyle(error ? ChatFormatting.RED : ChatFormatting.AQUA),
                    true
            );
        }
    }

    // --- PlatformDefenseHost ---

    @Override
    public boolean isDefenseActive() {
        return this.formed && !this.isRemoved();
    }

    @Override
    public double getPlatformDefenseRadius() {
        return Math.max(8.0, this.padSize.padDeckWidth() * 0.75 + 6.0);
    }

    @Override
    public boolean tryInterceptDisasterImpact(@NotNull ServerLevel level, @NotNull BlockPos impactPos, @NotNull String impactKind) {
        if (!this.formed || this.isRemoved()) {
            return false;
        }
        PlatformUpgradeTier safetyTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.SAFETY);
        if (safetyTier == null) {
            return false;
        }
        if ("lightning".equals(impactKind) && PlatformUpgradeBonuses.hasLightningRod(safetyTier)) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    impactPos.getX() + 0.5, impactPos.getY() + 1.2, impactPos.getZ() + 0.5,
                    12, 0.4, 0.6, 0.4, 0.08);
            level.playSound(null, impactPos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 0.6F, 1.8F);
            return true;
        }
        if (("meteor".equals(impactKind) || "debris".equals(impactKind) || "volcanic_ejecta".equals(impactKind) || "meteor_shower".equals(impactKind))
                && PlatformUpgradeBonuses.hasMeteorDeflector(safetyTier)) {
            if (this.meteorDeflectorCooldownTicks > 0) {
                return false;
            }
            this.meteorDeflectorCooldownTicks = PlatformUpgradeBonuses.UNPOWERED_METEOR_DEFLECTOR_COOLDOWN_TICKS;
            level.sendParticles(ParticleTypes.END_ROD,
                    impactPos.getX() + 0.5, impactPos.getY() + 2.0, impactPos.getZ() + 0.5,
                    14, 0.6, 0.6, 0.6, 0.05);
            level.playSound(null, impactPos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.4F);
            return true;
        }
        return false;
    }

    // --- PlatformCollisionHost / MultiVoxelMaster ---

    @Override
    public BlockPos getMasterPos() {
        return this.worldPosition;
    }

    @Override
    public void onProxyBroken(Level level, BlockPos proxyPos, @Nullable Player player, boolean dropItems) {
        if (level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            this.teardownFormedMultiblock(serverLevel, proxyPos, dropItems, false);
        }
    }

    @Override
    public InteractionResult onProxyUse(Level level, BlockPos proxyPos, Player player, BlockHitResult hit) {
        if (!this.formed || this.tearingDown) {
            return InteractionResult.PASS;
        }
        String collisionKey = this.getCollisionModelKey();
        if (collisionKey == null) {
            return InteractionResult.PASS;
        }
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        List<PlatformBlueprint.IoPort> ioPorts = this.getIoPorts();
        dev.galacticraft.mod.content.block.platform.PlatformLightingZone switchZone = PlatformCollisionRegistry.resolveLightSwitch(
                collisionKey,
                ioPorts,
                facing,
                padCenter,
                proxyPos,
                0
        );
        if (switchZone != null) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            this.toggleLightingZone(switchZone, player);
            return InteractionResult.CONSUME;
        }
        if (PlatformCollisionRegistry.isLightingPanel(collisionKey, ioPorts, facing, padCenter, proxyPos)) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) {
                boolean anyOn = (this.lightingZoneMask & this.getAvailableLightingZoneMask()) != 0;
                this.setLightingAll(!anyOn, player);
            } else if (player instanceof ServerPlayer serverPlayer) {
                this.refreshAutoNightDarkState();
                dev.galacticraft.mod.content.block.platform.PlatformLightingHost.openBreakerPanel(serverPlayer, this.worldPosition, this);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isPlatformFormed() {
        return this.formed && !this.tearingDown;
    }

    @Override
    public @NotNull String getPlatformModelKey() {
        String key = this.getCollisionModelKey();
        return key != null ? key : "landing_pad_3x3";
    }

    @Override
    public @NotNull Direction getPlatformFacing() {
        return this.getPadFacing();
    }

    @Override
    public int getLightingZoneMask() {
        return this.lightingZoneMask;
    }

    @Override
    public boolean isLightingAutoNight() {
        return this.lightingAutoNight;
    }

    @Override
    public boolean isLightingAutoNightDark() {
        return this.lightingAutoNightDark;
    }

    @Override
    public int getAvailableLightingZoneMask() {
        int mask = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.DECK.bit();
        String key = this.getCollisionModelKey();
        if (key != null && PlatformCollisionRegistry.hasTowerLights(key, this.getIoPorts())) {
            mask |= dev.galacticraft.mod.content.block.platform.PlatformLightingZone.TOWER.bit();
        }
        return mask;
    }

    private void refreshAutoNightDarkState() {
        if (this.level != null && !this.level.isClientSide) {
            this.lightingAutoNightDark = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.evaluateDarkForAutoNight(this.level);
        }
    }

    @Override
    public boolean toggleLightingZone(@NotNull dev.galacticraft.mod.content.block.platform.PlatformLightingZone zone, @Nullable Player player) {
        this.lightingZoneMask = zone.toggleIn(this.lightingZoneMask);
        boolean enabled = zone.isEnabledIn(this.lightingZoneMask);
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, enabled);
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.notifyZoneState(player, zone, enabled);
        return enabled;
    }

    @Override
    public void setLightingAll(boolean on, @Nullable Player player) {
        this.lightingZoneMask = on ? dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK : 0;
        if (on && this.lightingAutoNight) {
            this.lightingAutoNight = false;
        }
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, on);
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.notifyAllState(player, on);
    }

    @Override
    public void setLightingAutoNight(boolean autoNight, @Nullable Player player) {
        this.lightingAutoNight = autoNight;
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, autoNight);
        dev.galacticraft.mod.content.block.platform.PlatformLightingHost.notifyAutoNightState(player, autoNight);
    }

    @Override
    public @Nullable Storage<ItemVariant> getProxyItemStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null && port.portType() == PlatformIoPortType.CARGO) {
            return this.rocketCargoStorage;
        }
        return null;
    }

    @Override
    public @Nullable Storage<FluidVariant> getProxyFluidStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null && port.portType() == PlatformIoPortType.PROPELLANT) {
            return this.rocketFuelStorage;
        }
        return null;
    }

    @Override
    public @Nullable EnergyStorage getProxyEnergyStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null && port.portType() == PlatformIoPortType.ENERGY) {
            return this.rocketEnergyStorage;
        }
        return null;
    }

    @Override
    public ItemStack getProxyCloneItemStack(LevelReader level, BlockPos proxyPos) {
        BlockState saved = this.savedBlocks.get(proxyPos.asLong());
        if (saved != null && !saved.isAir()) {
            return new ItemStack(saved.getBlock());
        }
        return new ItemStack(GCBlocks.LANDING_PAD_TERMINAL);
    }

    @Override
    public boolean isPartOfStructure(BlockPos pos) {
        return this.formed && (pos.equals(this.worldPosition)
                || this.activeProxies.contains(pos)
                || this.activeUpgradeProxies.contains(pos)
                || this.savedBlocks.containsKey(pos.asLong())
                || this.linkedPadTiles.contains(pos));
    }

    @Override
    public @Nullable VoxelShape resolveProxyVoxelShape(BlockState state, BlockGetter level, BlockPos proxyPos) {
        if (!this.formed) {
            return null;
        }
        String collisionKey = this.getCollisionModelKey();
        if (collisionKey == null) {
            return null;
        }
        VoxelShape baseShape = PlatformCollisionRegistry.getExactVoxelShapeByKey(
                collisionKey,
                this.getPadFacing(),
                this.getPadCenterPos(),
                proxyPos,
                this.getIoPorts()
        );
        if (this.installedUpgradeMask != 0) {
            return PlatformCollisionRegistry.unionOperationalUpgradeShapes(
                    collisionKey,
                    this.upgradeSlots,
                    this.getPadFacing(),
                    this.getPadCenterPos(),
                    proxyPos,
                    baseShape
            );
        }
        return baseShape;
    }

    private void syncUpgradeCollisionProxies() {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        String collisionKey = this.getCollisionModelKey();
        if (collisionKey == null) {
            return;
        }
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        Set<BlockPos> baseOwned = new HashSet<>(this.activeProxies);
        baseOwned.add(this.worldPosition);

        Set<BlockPos> outwardIo = new HashSet<>();
        for (PlatformBlueprint.IoPort port : this.getIoPorts()) {
            outwardIo.add(PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos().relative(port.localOutwardFacing())).immutable());
        }

        Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> desired = new LinkedHashMap<>();
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot == null || !slot.isOperational() || slot.family() == null || slot.tier() == null) {
                continue;
            }
            PlatformUpgradeAnchorRegistry.UpgradeAnchor anchor = PlatformUpgradeAnchorRegistry.get(collisionKey, slot.family());
            if (anchor == null) {
                continue;
            }
            PlatformCollisionRegistry.UpgradeCollisionMap upgMap = PlatformCollisionRegistry.getUpgrade(
                    anchor.resolveModelKey(slot.family(), slot.tier())
            );
            for (PlatformCollisionRegistry.CollisionVoxel voxel : upgMap.voxels()) {
                BlockPos pos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                if (!this.level.isInWorldBounds(pos) || baseOwned.contains(pos) || outwardIo.contains(pos)) {
                    continue;
                }
                desired.putIfAbsent(pos, voxel.shape());
            }
        }

        List<BlockPos> toRemove = new ArrayList<>();
        for (BlockPos existing : this.activeUpgradeProxies) {
            if (!desired.containsKey(existing) && !baseOwned.contains(existing)) {
                toRemove.add(existing);
            }
        }
        if (!toRemove.isEmpty()) {
            MultiblockLinkManager.unlinkAll(this.level, toRemove);
            Set<BlockPos> removeSet = new HashSet<>(toRemove);
            this.activeUpgradeProxies.removeIf(removeSet::contains);
            for (BlockPos pos : toRemove) {
                if (this.level.isInWorldBounds(pos) && this.level.getBlockState(pos).is(GCBlocks.PLATFORM_PROXY)) {
                    this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }

        if (!desired.isEmpty()) {
            Set<BlockPos> currentSet = new HashSet<>(this.activeUpgradeProxies);
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            List<BlockPos> newlyAdded = new ArrayList<>();
            for (Map.Entry<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> entry : desired.entrySet()) {
                BlockPos pos = entry.getKey();
                if (currentSet.contains(pos) || baseOwned.contains(pos)) {
                    continue;
                }
                BlockState existingState = this.level.getBlockState(pos);
                if (!existingState.isAir() && !existingState.canBeReplaced() && !existingState.is(GCBlocks.PLATFORM_PROXY)) {
                    continue;
                }
                BlockPos localPos = PlatformBlueprint.toLocalPos(padCenter, facing, pos);
                int lightLvl = PlatformCollisionRegistry.getEffectiveLightLevel(
                        collisionKey,
                        this.getIoPorts(),
                        0,
                        this.upgradeSlots,
                        localPos
                );
                this.level.setBlock(
                        pos,
                        dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(
                                proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, entry.getValue()),
                                lightLvl
                        ),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                );
                this.activeUpgradeProxies.add(pos);
                currentSet.add(pos);
                newlyAdded.add(pos);
            }
            if (!newlyAdded.isEmpty()) {
                MultiblockLinkManager.linkAll(this.level, newlyAdded, this.worldPosition);
            }
        }
        this.syncPlatformProxyLights();
    }

    private void syncPlatformProxyLights() {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        String collisionKey = this.getCollisionModelKey();
        if (collisionKey == null) {
            return;
        }
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        List<PlatformBlueprint.IoPort> ioPorts = this.getIoPorts();
        this.applyLightsToProxyList(this.activeProxies, padCenter, facing, collisionKey, ioPorts);
        this.applyLightsToProxyList(this.activeUpgradeProxies, padCenter, facing, collisionKey, ioPorts);
        this.proxyLightsSynced = true;
    }

    private void applyLightsToProxyList(
            List<BlockPos> proxies,
            BlockPos padCenter,
            Direction facing,
            String collisionKey,
            List<PlatformBlueprint.IoPort> ioPorts
    ) {
        if (this.level == null || proxies.isEmpty()) {
            return;
        }
        for (int i = 0; i < proxies.size(); i++) {
            BlockPos pos = proxies.get(i);
            if (!this.level.isInWorldBounds(pos) || !this.level.isLoaded(pos)) {
                continue;
            }
            BlockState current = this.level.getBlockState(pos);
            if (!current.is(GCBlocks.PLATFORM_PROXY)) {
                continue;
            }
            BlockPos localPos = PlatformBlueprint.toLocalPos(padCenter, facing, pos);
            int targetLight = PlatformCollisionRegistry.getEffectiveLightLevel(
                    collisionKey,
                    ioPorts,
                    0,
                    this.upgradeSlots,
                    localPos,
                    this.getEffectiveLightingZoneMask()
            );
            if (current.getValue(dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.LIGHT_LEVEL) != targetLight) {
                this.level.setBlock(
                        pos,
                        dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(current, targetLight),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                );
            }
        }
    }

    @Override
    public @NotNull BlockPos getHostBlockPos() {
        return this.worldPosition;
    }

    @Override
    public @NotNull BlockPos getPadCenterPos() {
        return this.worldPosition.offset(this.padCenterOffset);
    }

    @Override
    public @NotNull Direction getPadFacing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(LandingPadTerminalBlock.FACING) ? state.getValue(LandingPadTerminalBlock.FACING) : Direction.NORTH;
    }

    @Override
    public boolean isPadFormed() {
        return this.formed;
    }

    @Override
    public boolean isLandingPadOnly() {
        return true;
    }

    @Override
    public boolean isHostRemoved() {
        return this.isRemoved();
    }

    @Override
    public boolean isRocketDocked() {
        return this.rocketDocked && !this.assemblyGraph.isEmpty() && !this.dockedRocketParts.isEmpty();
    }

    public @NotNull List<BlockPos> getAssembledRocketPartPositions() {
        return Collections.unmodifiableList(this.dockedRocketParts);
    }

    public @NotNull RocketAssemblyGraph getAssemblyGraph() {
        return this.assemblyGraph;
    }

    public long getRocketEnergy() {
        return this.rocketEnergyGj;
    }

    public long getRocketOxygenDroplets() {
        return this.rocketOxygenDroplets;
    }

    public @NotNull NonNullList<ItemStack> copyRocketCargoStacks() {
        NonNullList<ItemStack> copy = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            copy.set(i, this.rocketCargo.getItem(i).copy());
        }
        return copy;
    }

    @Override
    public int getMaxRocketDiameter() {
        return this.padSize.diameter();
    }

    @Override
    public int getPadDeckWidth() {
        return this.padSize.padDeckWidth();
    }

    @Override
    public boolean isPartOfDockedRocket(@Nullable BlockPos pos) {
        return this.rocketDocked && pos != null && this.dockedRocketParts.contains(pos);
    }

    @Override
    public boolean isTearingDownRocket() {
        return this.tearingDownRocket;
    }

    public int getLaunchCountdownTicks() {
        return this.launchCountdownTicks;
    }

    @Override
    public boolean isLaunchSequenceActive() {
        return this.launchCountdownTicks > 0;
    }

    @Override
    public boolean isAutonomousLaunchPending() {
        return this.autonomousLaunchPending;
    }

    @Override
    public @NotNull String getPadName() {
        return this.padName;
    }

    @Override
    public int getPadFrequency() {
        return this.padFrequency;
    }

    @Override
    public void ensurePadRegistered(@NotNull ServerLevel serverLevel) {
        if (!this.formed || this.isRemoved()) {
            return;
        }
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(serverLevel.getServer());
        GlobalPos selfPos = GlobalPos.of(serverLevel.dimension(), this.worldPosition);
        if (this.padFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY) {
            int existing = data.getFrequencyAt(selfPos);
            this.padFrequency = existing > LaunchFrequencySavedData.UNSET_FREQUENCY ? existing : data.allocateFreeFrequency();
            this.setChanged();
        }
        if (!data.registerFrequency(this.padFrequency, selfPos, this.padName, true)) {
            this.padFrequency = data.allocateFreeFrequency();
            data.registerFrequency(this.padFrequency, selfPos, this.padName, true);
            this.setChanged();
        }
    }

    private void unregisterFromGlobalIndex(@NotNull ServerLevel serverLevel) {
        LaunchFrequencySavedData.get(serverLevel.getServer())
                .unregisterAt(GlobalPos.of(serverLevel.dimension(), this.worldPosition));
        this.padFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    }

    @Override
    public void setPadName(@Nullable String name) {
        String clean = ModularPadHost.sanitizePadName(name);
        if (!clean.equals(this.padName)) {
            this.padName = clean;
            if (this.level instanceof ServerLevel serverLevel && this.formed) {
                this.ensurePadRegistered(serverLevel);
            }
            this.propagateNameToAdjacentControllers();
            this.setChanged();
            this.sync();
        }
    }

    private void propagateNameToAdjacentControllers() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (Direction dir : Direction.values()) {
            BlockPos adj = this.worldPosition.relative(dir);
            if (serverLevel.isLoaded(adj) && serverLevel.getBlockEntity(adj) instanceof LaunchControllerBlockEntity ctrl) {
                ctrl.syncPadNameFromHost(this.padName, serverLevel);
            }
        }
    }

    /**
     * Forms this dedicated landing pad. First attempts to detect and adopt an already-placed flat
     * {@link ReinforcedLaunchPadBlock} deck adjacent to the terminal; if none exists and {@code buildDeckIfMissing}
     * is true (Creative mode or Survival with pad tiles), builds a clean open-sky flat deck of {@link #padSize}
     * with zero gantry/hangar structure.
     */
    public boolean formLandingPad(@Nullable Player actor, boolean creativeAutoBuild) {
        if (!(this.level instanceof ServerLevel serverLevel) || this.formed) {
            return false;
        }

        // 1. Try linking an already-built flat ReinforcedLaunchPadBlock deck adjacent to the terminal
        PlatformPadDetector.DetectionResult detected = PlatformPadDetector.detectAdjacentPad(serverLevel, this.worldPosition, this.getPadFacing());
        List<BlockPos> padTiles = new ArrayList<>();
        BlockPos padCenter = null;

        if (detected != null && detected.widthX() >= 3 && detected.depthZ() >= 3) {
            padCenter = detected.padCenter().immutable();
            boolean centerValid = serverLevel.getBlockState(padCenter).getBlock() instanceof ReinforcedLaunchPadBlock;
            int minX = padCenter.getX() - (detected.widthX() - 1) / 2;
            int maxX = minX + detected.widthX() - 1;
            int minZ = padCenter.getZ() - (detected.depthZ() - 1) / 2;
            int maxZ = minZ + detected.depthZ() - 1;
            boolean ownedByAnotherHost = false;
            List<BlockPos> candidateTiles = new ArrayList<>();
            if (centerValid) {
                for (int tx = minX; tx <= maxX; tx++) {
                    for (int tz = minZ; tz <= maxZ; tz++) {
                        BlockPos p = new BlockPos(tx, padCenter.getY(), tz);
                        if (serverLevel.getBlockState(p).getBlock() instanceof ReinforcedLaunchPadBlock) {
                            BlockPos existingMaster = MultiblockLinkManager.getMasterPos(serverLevel, p);
                            if (existingMaster != null
                                    && !existingMaster.equals(this.worldPosition)
                                    && serverLevel.isLoaded(existingMaster)
                                    && serverLevel.getBlockEntity(existingMaster) instanceof ModularPadHost otherHost
                                    && otherHost.isPadFormed()) {
                                ownedByAnotherHost = true;
                                break;
                            }
                            candidateTiles.add(p);
                        }
                    }
                    if (ownedByAnotherHost) {
                        break;
                    }
                }
            }
            if (ownedByAnotherHost) {
                if (actor instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("[POUSO] Esta plataforma já pertence a outro terminal!").withStyle(ChatFormatting.RED), true);
                }
                return false;
            }
            if (centerValid && candidateTiles.size() >= 9) {
                int span = Math.min(detected.widthX(), detected.depthZ());
                this.padSize = sizeForSpan(span);
                padTiles.addAll(candidateTiles);
            }
        }
        if (padTiles.isEmpty()) {
            // 2. Build a clean flat square deck of ReinforcedLaunchPadBlock right behind the terminal
            padCenter = this.worldPosition.offset(computeDefaultCenterOffset(this.getPadFacing(), this.padSize)).immutable();
            int half = this.padSize.padDeckWidth() / 2;
            int needed = this.padSize.padDeckWidth() * this.padSize.padDeckWidth();
            List<BlockPos> missing = new ArrayList<>();
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    BlockPos p = padCenter.offset(dx, 0, dz).immutable();
                    BlockState cur = serverLevel.getBlockState(p);
                    if (cur.getBlock() instanceof ReinforcedLaunchPadBlock) {
                        BlockPos existingMaster = MultiblockLinkManager.getMasterPos(serverLevel, p);
                        if (existingMaster != null
                                && !existingMaster.equals(this.worldPosition)
                                && serverLevel.isLoaded(existingMaster)
                                && serverLevel.getBlockEntity(existingMaster) instanceof ModularPadHost otherHost
                                && otherHost.isPadFormed()) {
                            if (actor instanceof ServerPlayer sp) {
                                sp.displayClientMessage(Component.literal("[POUSO] Área sobrepõe outra plataforma ativa!").withStyle(ChatFormatting.RED), true);
                            }
                            return false;
                        }
                        padTiles.add(p);
                    } else if (cur.isAir() || cur.canBeReplaced()) {
                        missing.add(p);
                    } else {
                        if (actor instanceof ServerPlayer sp) {
                            sp.displayClientMessage(Component.literal("[POUSO] Área obstruída em " + p.toShortString()).withStyle(ChatFormatting.RED), true);
                        }
                        return false;
                    }
                }
            }
            if (!missing.isEmpty()) {
                if (!creativeAutoBuild) {
                    if (actor instanceof ServerPlayer sp) {
                        int available = countItemInInventory(sp, GCBlocks.REINFORCED_LAUNCH_PAD.asItem());
                        if (available < missing.size()) {
                            sp.displayClientMessage(
                                    Component.literal("[POUSO] Coloque " + needed + " blocos de Plataforma Reforçada ou tenha " + missing.size() + " no inventário!")
                                            .withStyle(ChatFormatting.YELLOW),
                                    true
                            );
                            return false;
                        }
                        consumeItemFromInventory(sp, GCBlocks.REINFORCED_LAUNCH_PAD.asItem(), missing.size());
                    } else {
                        return false;
                    }
                }
                BlockState basePad = GCBlocks.REINFORCED_LAUNCH_PAD.defaultBlockState();
                for (BlockPos p : missing) {
                    serverLevel.setBlock(p, basePad, Block.UPDATE_ALL);
                    padTiles.add(p);
                }
                // Trigger seamless auto-connect shape updates across the flat deck
                for (BlockPos p : padTiles) {
                    BlockState st = serverLevel.getBlockState(p);
                    if (st.getBlock() instanceof ReinforcedLaunchPadBlock) {
                        BlockState updated = st.updateShape(Direction.NORTH, serverLevel.getBlockState(p.north()), serverLevel, p, p.north());
                        if (updated != st) {
                            serverLevel.setBlock(p, updated, Block.UPDATE_ALL);
                        }
                    }
                }
            }
        }

        // Keep compiler happy when detected succeeded cleanly
        if (padCenter == null || padTiles.isEmpty()) {
            return false;
        }

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos p : padTiles) {
            if (p.getX() < minX) minX = p.getX();
            if (p.getX() > maxX) maxX = p.getX();
            if (p.getZ() < minZ) minZ = p.getZ();
            if (p.getZ() > maxZ) maxZ = p.getZ();
        }
        this.deckWidthX = Math.max(3, maxX - minX + 1);
        this.deckDepthZ = Math.max(3, maxZ - minZ + 1);
        this.padCenterOffset = padCenter.subtract(this.worldPosition).immutable();
        this.linkedPadTiles.clear();
        this.linkedPadTiles.addAll(padTiles);
        this.savedBlocks.clear();
        this.activeProxies.clear();

        List<PlatformBlueprint.IoPort> ioPorts = this.getIoPorts();
        LongOpenHashSet reservedOutwardCells = new LongOpenHashSet(ioPorts.size());
        for (PlatformBlueprint.IoPort port : ioPorts) {
            BlockPos outwardWorld = PlatformBlueprint.toWorldPos(padCenter, this.getPadFacing(), port.localPos().relative(port.localOutwardFacing()));
            reservedOutwardCells.add(outwardWorld.asLong());
        }

        // Convert the reinforced deck tiles into invisible PLATFORM_PROXY blocks while preserving original states
        Map<BlockPos, BoundsShape> proxyPlan = new java.util.LinkedHashMap<>();
        for (BlockPos tilePos : padTiles) {
            BlockState orig = serverLevel.getBlockState(tilePos);
            if (orig.getBlock() instanceof ReinforcedLaunchPadBlock && orig.hasProperty(ReinforcedLaunchPadBlock.LANDING_PAD)) {
                orig = orig.setValue(ReinforcedLaunchPadBlock.LANDING_PAD, false);
            }
            this.savedBlocks.put(tilePos.asLong(), orig);
            proxyPlan.put(tilePos.immutable(), BoundsShape.SLAB_8PX);
        }

        String collisionKey = this.getCollisionModelKey();
        if (collisionKey != null) {
            List<PlatformCollisionRegistry.CollisionVoxel> voxels = PlatformCollisionRegistry.getByModelKey(collisionKey, ioPorts);
            BlockPos terminalUpper = this.worldPosition.above();
            for (PlatformCollisionRegistry.CollisionVoxel voxel : voxels) {
                BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, this.getPadFacing(), voxel.localPos()).immutable();
                if (worldPos.equals(this.worldPosition) || worldPos.equals(terminalUpper) || reservedOutwardCells.contains(worldPos.asLong())) {
                    continue;
                }
                if (proxyPlan.containsKey(worldPos)) {
                    proxyPlan.put(worldPos, voxel.shape());
                    continue;
                }
                BlockState existing = serverLevel.getBlockState(worldPos);
                if (existing.isAir() || existing.canBeReplaced()) {
                    proxyPlan.put(worldPos, voxel.shape());
                }
            }
        }

        this.tearingDown = true;
        try {
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            Direction padFacing = this.getPadFacing();
            for (Map.Entry<BlockPos, BoundsShape> entry : proxyPlan.entrySet()) {
                BlockPos proxyPos = entry.getKey();
                int lightLvl = collisionKey != null
                        ? PlatformCollisionRegistry.getLightLevelByModelKey(
                                collisionKey,
                                ioPorts,
                                PlatformBlueprint.toLocalPos(padCenter, padFacing, proxyPos)
                        )
                        : 0;
                serverLevel.setBlock(
                        proxyPos,
                        dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock.withLight(
                                proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, entry.getValue()),
                                lightLvl
                        ),
                        Block.UPDATE_ALL
                );
                this.activeProxies.add(proxyPos);
            }
        } finally {
            this.tearingDown = false;
        }

        MultiblockLinkManager.linkAll(serverLevel, this.activeProxies, this.worldPosition);
        this.formed = true;
        this.proxyLightsSynced = true;
        this.ensurePadRegistered(serverLevel);
        PlatformDefenseRegistry.register(serverLevel, this.worldPosition);
        this.updateActiveBlockState(true);
        serverLevel.playSound(null, padCenter, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.25F);
        serverLevel.playSound(null, padCenter, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.65F, 1.35F);
        this.setChanged();
        this.sync();
        return true;
    }

    private void setPadTilesFormedVisual(@NotNull ServerLevel serverLevel, @NotNull List<BlockPos> tiles, boolean formedVisual) {
        for (BlockPos p : tiles) {
            if (!serverLevel.isLoaded(p)) {
                continue;
            }
            BlockState st = serverLevel.getBlockState(p);
            if (st.getBlock() instanceof ReinforcedLaunchPadBlock
                    && st.hasProperty(ReinforcedLaunchPadBlock.LANDING_PAD)
                    && st.getValue(ReinforcedLaunchPadBlock.LANDING_PAD) != formedVisual) {
                serverLevel.setBlock(p, st.setValue(ReinforcedLaunchPadBlock.LANDING_PAD, formedVisual), Block.UPDATE_CLIENTS);
            }
        }
        for (BlockPos p : tiles) {
            if (!serverLevel.isLoaded(p)) {
                continue;
            }
            BlockState st = serverLevel.getBlockState(p);
            if (st.getBlock() instanceof ReinforcedLaunchPadBlock) {
                BlockState updated = st.updateShape(Direction.NORTH, serverLevel.getBlockState(p.north()), serverLevel, p, p.north());
                serverLevel.setBlock(p, updated, Block.UPDATE_ALL);
            }
        }
    }

    public boolean disassembleLandingPad() {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed) {
            return false;
        }
        if (this.isRocketDocked() || this.isLaunchSequenceActive()) {
            return false;
        }
        this.teardownFormedMultiblock(serverLevel, null, false, false);
        return true;
    }

    private void teardownFormedMultiblock(
            @NotNull ServerLevel serverLevel,
            @Nullable BlockPos brokenProxyPos,
            boolean dropBrokenBlock,
            boolean dropUpgrades
    ) {
        if (this.tearingDown) {
            return;
        }
        this.tearingDown = true;
        try {
            if (this.isRocketDocked()) {
                this.unbindDockedRocket(serverLevel, true);
            }
            if (!this.activeProxies.isEmpty()) {
                MultiblockLinkManager.unlinkAll(serverLevel, this.activeProxies);
            }
            if (!this.activeUpgradeProxies.isEmpty()) {
                MultiblockLinkManager.unlinkAll(serverLevel, this.activeUpgradeProxies);
                for (BlockPos upgPos : this.activeUpgradeProxies) {
                    if (serverLevel.isLoaded(upgPos) && serverLevel.getBlockState(upgPos).is(GCBlocks.PLATFORM_PROXY)) {
                        serverLevel.setBlock(upgPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
            if (!this.linkedPadTiles.isEmpty()) {
                MultiblockLinkManager.unlinkAll(serverLevel, this.linkedPadTiles);
            }

            List<BlockPos> restoredTiles = new ArrayList<>();
            for (BlockPos proxyPos : this.activeProxies) {
                if (!serverLevel.isLoaded(proxyPos)) {
                    continue;
                }
                BlockState saved = this.savedBlocks.get(proxyPos.asLong());
                if (brokenProxyPos != null && proxyPos.equals(brokenProxyPos)) {
                    if (dropBrokenBlock && saved != null && !saved.isAir()) {
                        Block.dropResources(saved, serverLevel, proxyPos);
                    }
                    if (serverLevel.getBlockState(proxyPos).is(GCBlocks.PLATFORM_PROXY)) {
                        serverLevel.setBlock(proxyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    continue;
                }
                if (saved != null && !saved.isAir()) {
                    BlockState clean = saved.getBlock() instanceof ReinforcedLaunchPadBlock && saved.hasProperty(ReinforcedLaunchPadBlock.LANDING_PAD)
                            ? saved.setValue(ReinforcedLaunchPadBlock.LANDING_PAD, false)
                            : saved;
                    serverLevel.setBlock(proxyPos, clean, Block.UPDATE_ALL);
                    restoredTiles.add(proxyPos);
                } else if (serverLevel.getBlockState(proxyPos).is(GCBlocks.PLATFORM_PROXY)) {
                    serverLevel.setBlock(proxyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }

            // Legacy compatibility: worlds formed prior to Phase 5 had linkedPadTiles without activeProxies
            if (this.activeProxies.isEmpty() && !this.linkedPadTiles.isEmpty()) {
                List<BlockPos> legacyRevert = new ArrayList<>(this.linkedPadTiles);
                if (brokenProxyPos != null) {
                    legacyRevert.remove(brokenProxyPos);
                }
                this.setPadTilesFormedVisual(serverLevel, legacyRevert, false);
            } else if (!restoredTiles.isEmpty()) {
                this.setPadTilesFormedVisual(serverLevel, restoredTiles, false);
            }

            this.activeProxies.clear();
            this.activeUpgradeProxies.clear();
            this.savedBlocks.clear();
            this.proxyLightsSynced = false;
            this.linkedPadTiles.clear();
            this.formed = false;
            this.launchCountdownTicks = 0;
            this.autonomousLaunchPending = false;
            PlatformDefenseRegistry.unregister(serverLevel, this.worldPosition);
            this.unregisterFromGlobalIndex(serverLevel);
            if (dropUpgrades) {
                this.dropAllUpgrades(serverLevel);
            }
            this.updateActiveBlockState(false);
            this.setChanged();
            this.sync();
        } finally {
            this.tearingDown = false;
        }
    }

    public void onTerminalBroken() {
        if (this.level instanceof ServerLevel serverLevel) {
            if (this.formed || !this.activeProxies.isEmpty() || !this.activeUpgradeProxies.isEmpty() || !this.linkedPadTiles.isEmpty()) {
                this.teardownFormedMultiblock(serverLevel, null, false, true);
            } else {
                this.unbindDockedRocket(serverLevel, true);
                PlatformDefenseRegistry.unregister(serverLevel, this.worldPosition);
                this.unregisterFromGlobalIndex(serverLevel);
                this.dropAllUpgrades(serverLevel);
            }
        }
        this.formed = false;
        this.rocketDocked = false;
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level instanceof ServerLevel serverLevel) {
            PlatformDefenseRegistry.unregister(serverLevel, this.worldPosition);
        }
    }

    /**
     * Called by {@link ReinforcedLaunchPadBlock#onRemove} when a legacy linked pad slab belonging
     * to a pre-Phase-5 landing pad is broken so the structure cleanly unforms.
     */
    public void onPadTileBroken(@NotNull BlockPos brokenTilePos) {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed || this.tearingDown) {
            return;
        }
        if (!this.linkedPadTiles.contains(brokenTilePos) && !this.activeProxies.contains(brokenTilePos)) {
            return;
        }
        this.teardownFormedMultiblock(serverLevel, brokenTilePos, false, false);
    }

    private void unbindDockedRocket(@NotNull ServerLevel serverLevel, boolean dropCargo) {
        for (BlockPos partPos : this.dockedRocketParts) {
            if (serverLevel.isLoaded(partPos)
                    && serverLevel.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                partBe.setAssembledTerminalPos(null);
            }
        }
        this.dockedRocketParts.clear();
        this.assemblyGraph = RocketAssemblyGraph.EMPTY;
        this.rocketDocked = false;
        this.rocketEnergyGj = 0L;
        this.rocketOxygenDroplets = 0L;
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.launchCrewUuids.clear();
        if (dropCargo && !this.rocketCargo.isEmpty()) {
            Containers.dropContents(serverLevel, this.worldPosition.above(), this.rocketCargo);
        }
        this.rocketCargo.clearContent();
    }

    @Override
    public void tearDownDockedRocket(@NotNull Level level, @Nullable BlockPos brokenPos, @Nullable Player player, boolean dropItems) {
        if (level.isClientSide || this.tearingDownRocket) {
            return;
        }
        this.tearingDownRocket = true;
        try {
            List<BlockPos> targets = new ArrayList<>(this.dockedRocketParts);
            this.dockedRocketParts.clear();
            this.assemblyGraph = RocketAssemblyGraph.EMPTY;
            this.rocketDocked = false;
            this.rocketEnergyGj = 0L;
            this.rocketOxygenDroplets = 0L;
            this.launchCountdownTicks = 0;
            this.autonomousLaunchPending = false;
            this.autonomousOriginFrequency = 0;
            this.autonomousDestinationFrequency = 0;
            this.autonomousOriginControllerPos = null;
            this.launchCrewUuids.clear();

            if (dropItems && !this.isRocketCargoEmpty()) {
                BlockPos dropPos = brokenPos != null ? brokenPos : this.getPadCenterPos().above();
                Containers.dropContents(level, dropPos, this.rocketCargo);
            }
            this.rocketCargo.clearContent();

            for (BlockPos partPos : targets) {
                if (level.isLoaded(partPos)
                        && level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                        && !partBe.isRemoved()) {
                    partBe.clearAssembledTerminalPosQuiet();
                    partBe.tearDown(level, brokenPos != null ? brokenPos : partPos, player, dropItems);
                }
            }
            this.setChanged();
            this.sync();
        } finally {
            this.tearingDownRocket = false;
        }
    }

    private static PlatformSize sizeForSpan(int span) {
        if (span >= 13) return PlatformSize.SIZE_11X11;
        if (span >= 11) return PlatformSize.SIZE_9X9;
        if (span >= 9) return PlatformSize.SIZE_7X7;
        if (span >= 7) return PlatformSize.SIZE_5X5;
        if (span >= 5) return PlatformSize.SIZE_3X3;
        return PlatformSize.SIZE_1X1;
    }

    private static int countItemInInventory(Player player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static void consumeItemFromInventory(Player player, net.minecraft.world.item.Item item, int count) {
        int remaining = count;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                int take = Math.min(remaining, st.getCount());
                st.shrink(take);
                remaining -= take;
            }
        }
    }

    private void updateActiveBlockState(boolean active) {
        if (this.level != null && !this.level.isClientSide) {
            BlockState cur = this.getBlockState();
            if (cur.hasProperty(LandingPadTerminalBlock.ACTIVE) && cur.getValue(LandingPadTerminalBlock.ACTIVE) != active) {
                this.level.setBlock(this.worldPosition, cur.setValue(LandingPadTerminalBlock.ACTIVE, active), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public @NotNull SimpleContainer getRocketCargo() {
        return this.rocketCargo;
    }

    @Override
    public @NotNull Storage<ItemVariant> getRocketCargoStorage() {
        return this.rocketCargoStorage;
    }

    @Override
    public int getRocketCargoSlotCapacity() {
        if (!this.isRocketDocked()) {
            return 0;
        }
        return SpatialRocketCargoHelper.computeCargoSlots(this.assemblyGraph);
    }

    @Override
    public int getRocketCargoRows() {
        return SpatialRocketCargoHelper.rowsForSlots(this.getRocketCargoSlotCapacity());
    }

    @Override
    public boolean isRocketCargoFull() {
        return SpatialRocketCargoHelper.isCargoFull(this.rocketCargo, this.getRocketCargoSlotCapacity());
    }

    @Override
    public boolean isRocketCargoEmpty() {
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            if (!this.rocketCargo.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isRocketFullyFueled() {
        if (!this.isRocketDocked()) {
            return false;
        }
        long cap = this.assemblyGraph.totalFuelCapacityDroplets();
        if (cap <= 0L) {
            RocketStageNode stage0 = this.assemblyGraph.activeStage();
            return stage0 != null
                    && stage0.activeThrustKn() > 0.0
                    && ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID;
        }
        long oxCap = this.assemblyGraph.totalOxidizerCapacityDroplets();
        boolean oxReady = oxCap <= 0L || this.assemblyGraph.totalCurrentOxidizerDroplets() >= oxCap;
        if (this.level instanceof ServerLevel sl
                && PropellantType.isEasySimplifiedMode(dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(sl).getDifficulty())) {
            oxReady = true;
        }
        return this.assemblyGraph.totalCurrentFuelDroplets() >= cap && oxReady;
    }

    @Override
    public float getRocketFuelPercent() {
        if (!this.isRocketDocked()) {
            return 0.0F;
        }
        long cap = this.assemblyGraph.totalFuelCapacityDroplets();
        if (cap <= 0L) {
            RocketStageNode stage0 = this.assemblyGraph.activeStage();
            return (stage0 != null && ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID) ? 100.0F : 0.0F;
        }
        return Math.clamp((float) this.assemblyGraph.totalCurrentFuelDroplets() * 100.0F / (float) cap, 0.0F, 100.0F);
    }

    public boolean creativeFillRocketFuel() {
        if (!this.isRocketDocked()) {
            return false;
        }
        RocketAssemblyGraph updated = this.assemblyGraph;
        for (RocketStageNode stage : updated.stages()) {
            if (!stage.decoupled()) {
                List<RadialBoosterGroup> fullGroups = new ArrayList<>(stage.radialGroups().size());
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (!group.decoupled()) {
                        RadialBoosterGroup filled = group;
                        if (filled.fuelCapacityDroplets() > 0L) {
                            filled = filled.withCurrentFuel(filled.fuelCapacityDroplets());
                        }
                        if (filled.oxidizerCapacityDroplets() > 0L) {
                            filled = filled.withCurrentOxidizer(filled.oxidizerCapacityDroplets());
                        }
                        fullGroups.add(filled);
                    } else {
                        fullGroups.add(group);
                    }
                }
                updated = updated.withUpdatedStage(stage.withUpdatedPropellantsAndBoosters(
                        stage.fuelCapacityDroplets(),
                        stage.oxidizerCapacityDroplets(),
                        fullGroups
                ));
            }
        }
        this.assemblyGraph = updated;
        this.setChanged();
        this.sync();
        return true;
    }

    @Override
    public @Nullable CompoundTag detachRocketForTransporter(@NotNull HolderLookup.Provider registries) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDownRocket
                || !this.isRocketDocked() || this.isLaunchSequenceActive()) {
            return null;
        }
        List<ModularRocketPartBlockEntity> entities = new ArrayList<>(this.dockedRocketParts.size());
        for (BlockPos pos : this.dockedRocketParts) {
            if (this.level.isLoaded(pos)
                    && this.level.getBlockEntity(pos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                entities.add(partBe);
            }
        }
        if (entities.isEmpty()) {
            return null;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();
        int minY = Integer.MAX_VALUE;
        for (ModularRocketPartBlockEntity be : entities) {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            if (local.getY() < minY) {
                minY = local.getY();
            }
        }
        if (minY == Integer.MAX_VALUE) {
            minY = 1;
        }

        CompoundTag root = new CompoundTag();
        root.putBoolean("Horizontal", false);

        ListTag partsList = new ListTag();
        for (ModularRocketPartBlockEntity be : entities) {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            CompoundTag pt = new CompoundTag();
            pt.put("Item", be.createConfiguredStack().save(registries));
            pt.putInt("RelX", local.getX());
            pt.putInt("RelY", local.getY() - minY);
            pt.putInt("RelZ", local.getZ());
            if (Math.abs(be.getRadialVisualOffsetX()) > 1.0e-4F) {
                pt.putFloat("VisOffX", be.getRadialVisualOffsetX());
            }
            if (Math.abs(be.getRadialVisualOffsetZ()) > 1.0e-4F) {
                pt.putFloat("VisOffZ", be.getRadialVisualOffsetZ());
            }
            if (!be.getScienceDrive().isEmpty()) {
                pt.put("ScienceDrive", be.getScienceDrive().save(registries));
            }
            partsList.add(pt);
        }
        root.put("Parts", partsList);

        ListTag stageList = new ListTag();
        ListTag boosterList = new ListTag();
        ListTag stageOxList = new ListTag();
        ListTag boosterOxList = new ListTag();
        CrossfeedMode preservedCrossfeed = CrossfeedMode.ISOLATED;
        for (RocketStageNode stage : this.assemblyGraph.stages()) {
            if (!stage.decoupled()) {
                CompoundTag st = new CompoundTag();
                st.putInt("Stage", stage.stageIndex());
                st.putLong("Droplets", stage.currentFuelDroplets());
                stageList.add(st);
                if (stage.currentOxidizerDroplets() > 0L) {
                    CompoundTag sot = new CompoundTag();
                    sot.putInt("Stage", stage.stageIndex());
                    sot.putLong("Droplets", stage.currentOxidizerDroplets());
                    stageOxList.add(sot);
                }
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (!group.decoupled()) {
                        preservedCrossfeed = group.crossfeedMode();
                        CompoundTag bt = new CompoundTag();
                        bt.putString("Group", group.groupId());
                        bt.putLong("Droplets", group.currentFuelDroplets());
                        boosterList.add(bt);
                        if (group.currentOxidizerDroplets() > 0L) {
                            CompoundTag bot = new CompoundTag();
                            bot.putString("Group", group.groupId());
                            bot.putLong("Droplets", group.currentOxidizerDroplets());
                            boosterOxList.add(bot);
                        }
                    }
                }
            }
        }
        root.putString("CrossfeedMode", preservedCrossfeed.name());
        root.put("StageFuels", stageList);
        root.put("BoosterFuels", boosterList);
        root.put("StageOxidizers", stageOxList);
        root.put("BoosterOxidizers", boosterOxList);
        root.putLong("RocketEnergy", this.rocketEnergyGj);
        root.putLong("RocketOxygen", this.rocketOxygenDroplets);

        ListTag cargoList = new ListTag();
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            ItemStack st = this.rocketCargo.getItem(i);
            if (!st.isEmpty()) {
                CompoundTag ct = new CompoundTag();
                ct.putInt("Slot", i);
                cargoList.add(st.save(registries, ct));
            }
        }
        root.put("RocketCargo", cargoList);

        this.tearDownDockedRocket(this.level, null, null, false);
        this.level.playSound(null, padCenter.above(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.0F, 0.85F);
        return root;
    }

    @Override
    public boolean deployRocketFromTransporter(@NotNull CompoundTag rocketTag, @NotNull HolderLookup.Provider registries) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDownRocket
                || this.isRocketDocked() || this.isLaunchSequenceActive() || !rocketTag.contains("Parts", Tag.TAG_LIST)) {
            return false;
        }
        ListTag partsList = rocketTag.getList("Parts", Tag.TAG_COMPOUND);
        if (partsList.isEmpty()) {
            return false;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getPadFacing();

        record ParsedPart(ItemStack stack, RocketPartConfig cfg, int rx, int ry, int rz, float visX, float visZ, ItemStack drive) {
        }
        List<ParsedPart> parsed = new ArrayList<>(partsList.size());
        int maxDiam = 1;
        for (int i = 0; i < partsList.size(); i++) {
            CompoundTag pt = partsList.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(registries, pt.getCompound("Item"));
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                return false;
            }
            RocketPartConfig cfg = partItem.getConfig(stack);
            maxDiam = Math.max(maxDiam, Math.max(cfg.diameter(), cfg.topDiameter()));
            ItemStack drive = pt.contains("ScienceDrive", Tag.TAG_COMPOUND)
                    ? ItemStack.parseOptional(registries, pt.getCompound("ScienceDrive"))
                    : ItemStack.EMPTY;
            parsed.add(new ParsedPart(
                    stack, cfg, pt.getInt("RelX"), pt.getInt("RelY"), pt.getInt("RelZ"),
                    pt.getFloat("VisOffX"), pt.getFloat("VisOffZ"), drive
            ));
        }

        if (maxDiam > this.getMaxRocketDiameter()) {
            return false;
        }

        Set<Long> reservedVoxels = new HashSet<>();
        List<BlockPos> origins = new ArrayList<>(parsed.size());
        for (ParsedPart p : parsed) {
            BlockPos origin = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(p.rx(), 1 + p.ry(), p.rz()));
            if (origin.getY() + Math.max(1, p.cfg().heightBlocks()) > this.level.getMaxBuildHeight()) {
                return false;
            }
            Map<BlockPos, BoundsShape> fp = FootprintMode.computeLocalFootprint(p.cfg(), false);
            for (BlockPos local : fp.keySet()) {
                BlockPos wp = FootprintMode.toWorldPos(origin, facing, local, false);
                if (!reservedVoxels.add(wp.asLong())) {
                    return false;
                }
                BlockState existingState = this.level.getBlockState(wp);
                if (!existingState.isAir() && !existingState.canBeReplaced()) {
                    return false;
                }
            }
            origins.add(origin);
        }

        List<BlockPos> placedPositions = new ArrayList<>(parsed.size());
        List<ModularRocketPartBlockEntity> placedEntities = new ArrayList<>(parsed.size());
        for (int i = 0; i < parsed.size(); i++) {
            ParsedPart p = parsed.get(i);
            BlockPos origin = origins.get(i);
            Block partBlock = ModularRocketPartBlock.getBlockForCategory(p.cfg().category());
            BlockState masterState = partBlock.defaultBlockState()
                    .setValue(ModularRocketPartBlock.FACING, facing)
                    .setValue(ModularRocketPartBlock.HATCH_OPEN, false)
                    .setValue(ModularRocketPartBlock.HORIZONTAL, false);
            this.level.setBlock(origin, masterState, Block.UPDATE_ALL);
            if (this.level.getBlockEntity(origin) instanceof ModularRocketPartBlockEntity partBe) {
                PartIntegrity integrity = p.stack().get(GCDataComponents.PART_INTEGRITY);
                RocketPartComposition composition = p.stack().get(GCDataComponents.ROCKET_PART_COMPOSITION);
                RocketPartStats stats = RocketPartCostCalculator.calculate(p.cfg(), composition).stats();
                partBe.initializePart(p.cfg(), stats, integrity, composition, facing, false);
                if (Math.abs(p.visX()) > 1.0e-4F || Math.abs(p.visZ()) > 1.0e-4F) {
                    partBe.setRadialVisualOffset(p.visX(), p.visZ());
                }
                if (!p.drive().isEmpty()) {
                    partBe.setScienceDrive(p.drive());
                }
                placedPositions.add(origin.immutable());
                placedEntities.add(partBe);
            }
        }
        if (placedPositions.isEmpty()) {
            return false;
        }

        Map<Integer, Long> stageFuels = new HashMap<>();
        if (rocketTag.contains("StageFuels", Tag.TAG_LIST)) {
            ListTag stageList = rocketTag.getList("StageFuels", Tag.TAG_COMPOUND);
            for (int i = 0; i < stageList.size(); i++) {
                CompoundTag st = stageList.getCompound(i);
                stageFuels.put(st.getInt("Stage"), st.getLong("Droplets"));
            }
        }
        Map<String, Long> boosterFuels = new HashMap<>();
        if (rocketTag.contains("BoosterFuels", Tag.TAG_LIST)) {
            ListTag boosterList = rocketTag.getList("BoosterFuels", Tag.TAG_COMPOUND);
            for (int i = 0; i < boosterList.size(); i++) {
                CompoundTag bt = boosterList.getCompound(i);
                boosterFuels.put(bt.getString("Group"), bt.getLong("Droplets"));
            }
        }
        Map<Integer, Long> stageOxidizers = new HashMap<>();
        if (rocketTag.contains("StageOxidizers", Tag.TAG_LIST)) {
            ListTag stageOxList = rocketTag.getList("StageOxidizers", Tag.TAG_COMPOUND);
            for (int i = 0; i < stageOxList.size(); i++) {
                CompoundTag st = stageOxList.getCompound(i);
                stageOxidizers.put(st.getInt("Stage"), st.getLong("Droplets"));
            }
        }
        Map<String, Long> boosterOxidizers = new HashMap<>();
        if (rocketTag.contains("BoosterOxidizers", Tag.TAG_LIST)) {
            ListTag boosterOxList = rocketTag.getList("BoosterOxidizers", Tag.TAG_COMPOUND);
            for (int i = 0; i < boosterOxList.size(); i++) {
                CompoundTag bt = boosterOxList.getCompound(i);
                boosterOxidizers.put(bt.getString("Group"), bt.getLong("Droplets"));
            }
        }

        CrossfeedMode crossfeed = CrossfeedMode.ISOLATED;
        if (rocketTag.contains("CrossfeedMode", Tag.TAG_STRING)) {
            String rawCf = rocketTag.getString("CrossfeedMode");
            for (CrossfeedMode mode : CrossfeedMode.values()) {
                if (mode.name().equalsIgnoreCase(rawCf)) {
                    crossfeed = mode;
                    break;
                }
            }
        }
        RocketAssemblyGraphBuilder.BuildResult built = RocketAssemblyGraphBuilder.buildFromPad(
                padCenter, placedEntities, this.padSize, null, stageFuels, boosterFuels, stageOxidizers, boosterOxidizers, crossfeed
        );
        NonNullList<ItemStack> cargo = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        if (rocketTag.contains("RocketCargo", Tag.TAG_LIST)) {
            ListTag cargoList = rocketTag.getList("RocketCargo", Tag.TAG_COMPOUND);
            for (int i = 0; i < cargoList.size(); i++) {
                CompoundTag ct = cargoList.getCompound(i);
                int slot = ct.getInt("Slot");
                if (slot >= 0 && slot < cargo.size()) {
                    ItemStack.parse(registries, ct).ifPresent(st -> cargo.set(slot, st));
                }
            }
        }

        this.adoptLandedModularRocket(
                placedPositions,
                built.graph(),
                Math.max(0L, rocketTag.getLong("RocketEnergy")),
                Math.max(0L, rocketTag.getLong("RocketOxygen")),
                cargo
        );
        this.level.playSound(null, padCenter.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.95F);
        return true;
    }

    @Override
    public void adoptLandedModularRocket(
            @NotNull List<BlockPos> masterPartPositions,
            @NotNull RocketAssemblyGraph landedGraph,
            long remainingEnergyGj,
            long remainingOxygenDroplets,
            @Nullable NonNullList<ItemStack> landedCargo
    ) {
        if (this.level == null || this.level.isClientSide || !this.formed) {
            return;
        }
        this.dockedRocketParts.clear();
        for (BlockPos pos : masterPartPositions) {
            BlockPos immutable = pos.immutable();
            this.dockedRocketParts.add(immutable);
            if (this.level.isLoaded(immutable)
                    && this.level.getBlockEntity(immutable) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                partBe.setAssembledTerminalPos(this.worldPosition);
            }
        }
        this.assemblyGraph = landedGraph;
        this.rocketDocked = !this.dockedRocketParts.isEmpty() && !landedGraph.isEmpty();
        this.rocketEnergyGj = Math.max(0L, remainingEnergyGj);
        this.rocketOxygenDroplets = Math.max(0L, remainingOxygenDroplets);
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.launchCrewUuids.clear();
        this.rocketCargo.clearContent();
        if (landedCargo != null) {
            int count = Math.min(landedCargo.size(), this.rocketCargo.getContainerSize());
            for (int i = 0; i < count; i++) {
                this.rocketCargo.setItem(i, landedCargo.get(i).copy());
            }
        }
        this.setChanged();
        this.sync();
    }

    @Override
    public void openReadOnlyRocketCargo(@NotNull ServerPlayer player) {
        if (!this.isRocketDocked()) {
            return;
        }
        int activeSlots = this.getRocketCargoSlotCapacity();
        if (activeSlots <= 0) {
            player.displayClientMessage(Component.literal("[CARGA] Foguete sem módulos de carga.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        player.openMenu(new ExtendedScreenHandlerFactory<dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData>() {
            @Override
            public dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData getScreenOpeningData(ServerPlayer sp) {
                return new dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData(true, activeSlots);
            }

            @Override
            public @NotNull Component getDisplayName() {
                return Component.literal("Carga no Pad de Pouso");
            }

            @Override
            public @NotNull AbstractContainerMenu createMenu(int syncId, Inventory playerInv, Player menuPlayer) {
                return new dev.galacticraft.mod.screen.RocketCargoMenu(
                        syncId,
                        playerInv,
                        LandingPadTerminalBlockEntity.this.rocketCargo,
                        true,
                        activeSlots,
                        p -> !LandingPadTerminalBlockEntity.this.isRemoved()
                                && LandingPadTerminalBlockEntity.this.isRocketDocked()
                                && (p.distanceToSqr(LandingPadTerminalBlockEntity.this.worldPosition.getCenter()) <= 144.0
                                || p.distanceToSqr(LandingPadTerminalBlockEntity.this.getPadCenterPos().getCenter()) <= 144.0)
                );
            }
        });
    }

    public boolean abortLaunchSequence(@Nullable String reason) {
        if (this.launchCountdownTicks <= 0) {
            return false;
        }
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.launchCrewUuids.clear();
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.getPadCenterPos().above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
        this.setChanged();
        this.sync();
        return true;
    }

    @Override
    public boolean startAutonomousLaunchSequence(int originFrequency, int destinationFrequency, @Nullable BlockPos controllerPos) {
        return this.startLaunchInternal(null, true, originFrequency, destinationFrequency, controllerPos);
    }

    public boolean startManualLaunchSequence(@Nullable ServerPlayer initiator) {
        return this.startLaunchInternal(initiator, false, 0, 0, null);
    }

    private boolean startLaunchInternal(
            @Nullable ServerPlayer initiator,
            boolean autonomous,
            int originFreq,
            int destFreq,
            @Nullable BlockPos controllerPos
    ) {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed || !this.isRocketDocked() || this.launchCountdownTicks > 0) {
            return false;
        }
        if (this.hasBlockingUpgradeConstruction()) {
            if (initiator != null) {
                initiator.displayClientMessage(Component.literal("[POUSO] Lançamento bloqueado: obra de upgrade em andamento!").withStyle(ChatFormatting.YELLOW), true);
            }
            return false;
        }
        if (dev.galacticraft.mod.disaster.PlanetaryDisasterManager.isLaunchBlockedByDisaster(serverLevel)
                && this.getOperationalUpgradeTier(PlatformUpgradeFamily.SAFETY) != PlatformUpgradeTier.MK3) {
            if (initiator != null) {
                initiator.displayClientMessage(Component.literal("[POUSO] Lançamento bloqueado por Desastre Planetário! (Requer Segurança Mk III)").withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        // Verify at least one physical master part still exists on the pad (guards against external /setblock)
        boolean anyPhysicalPart = false;
        for (BlockPos partPos : this.dockedRocketParts) {
            if (serverLevel.isLoaded(partPos)
                    && serverLevel.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                anyPhysicalPart = true;
                break;
            }
        }
        if (!anyPhysicalPart) {
            this.unbindDockedRocket(serverLevel, true);
            this.setChanged();
            this.sync();
            return false;
        }
        RocketStageNode stage0 = this.assemblyGraph.activeStage();
        if (stage0 == null || stage0.activeThrustKn() <= 0.0) {
            return false;
        }
        boolean hasPropellant = stage0.totalCurrentFuelDroplets() > 0L
                || ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID;
        if (!hasPropellant) {
            if (initiator != null) {
                initiator.displayClientMessage(Component.literal("[POUSO] Foguete sem propelente! Abasteça antes de decolar.").withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        for (RadialBoosterGroup group : stage0.radialGroups()) {
            if (!group.decoupled() && !group.solidBooster() && group.fuelCapacityDroplets() > 0L && group.currentFuelDroplets() <= 0L) {
                if (initiator != null) {
                    initiator.displayClientMessage(Component.literal("[POUSO] Boosters radiais sem propelente! Abasteça antes de decolar.").withStyle(ChatFormatting.RED), true);
                }
                return false;
            }
        }

        this.launchCrewUuids.clear();
        if (!autonomous && initiator != null && !this.assemblyGraph.crewSeats().isEmpty()) {
            this.launchCrewUuids.add(initiator.getUUID());
        }

        this.autonomousLaunchPending = autonomous;
        this.autonomousOriginFrequency = autonomous ? originFreq : 0;
        this.autonomousDestinationFrequency = autonomous ? destFreq : 0;
        this.autonomousOriginControllerPos = (autonomous && controllerPos != null) ? controllerPos.immutable() : null;
        this.launchCountdownTicks = LAUNCH_COUNTDOWN_TOTAL_TICKS;

        BlockPos padCenter = this.getPadCenterPos();
        serverLevel.playSound(null, padCenter.above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.1F, 0.7F);
        this.setChanged();
        this.sync();
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LandingPadTerminalBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (be.meteorDeflectorCooldownTicks > 0) {
            be.meteorDeflectorCooldownTicks--;
        }
        be.tickUpgradeConstruction(serverLevel);
        if (be.formed && !be.proxyLightsSynced) {
            be.syncPlatformProxyLights();
        }
        if (be.formed && be.lightingAutoNight && ((serverLevel.getGameTime() + pos.asLong()) % 20L) == 0L) {
            boolean darkNow = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.evaluateDarkForAutoNight(serverLevel);
            if (darkNow != be.lightingAutoNightDark) {
                be.lightingAutoNightDark = darkNow;
                be.syncPlatformProxyLights();
                be.setChanged();
                be.sync();
            }
        }
        if (be.formed && (be.padFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY || ((serverLevel.getGameTime() + pos.asLong()) % 40L) == 0L)) {
            be.ensurePadRegistered(serverLevel);
            PlatformDefenseRegistry.register(serverLevel, pos);
        }
        if (be.formed && ((serverLevel.getGameTime() + pos.asLong()) % 20L) == 0L) {
            be.refreshTelemetryForecast(serverLevel);
            if (be.isRocketDocked() && !be.isLaunchSequenceActive()) {
                be.tickDockedRocketBoilOff(serverLevel);
            }
        }
        if (be.launchCountdownTicks <= 0) {
            return;
        }
        if (!be.isRocketDocked()) {
            be.launchCountdownTicks = 0;
            be.autonomousLaunchPending = false;
            be.setChanged();
            be.sync();
            return;
        }

        be.launchCountdownTicks--;
        if ((be.launchCountdownTicks % 4) == 0) {
            be.sync();
        }
        BlockPos padCenter = be.getPadCenterPos();
        double cx = padCenter.getX() + 0.5;
        double cy = padCenter.getY() + 1.0;
        double cz = padCenter.getZ() + 0.5;

        if (be.launchCountdownTicks > THRUST_BUILDUP_START_TICKS) {
            if ((be.launchCountdownTicks % 2) == 0) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, cx, cy, cz, 6, 1.5, 0.3, 1.5, 0.08);
            }
            if (be.launchCountdownTicks == THRUST_BUILDUP_START_TICKS) {
                serverLevel.playSound(null, padCenter.above(), GCSounds.ROCKET_IGNITE, SoundSource.BLOCKS, 1.8F, 0.85F);
            }
            return;
        }

        UUID exempt = be.launchCrewUuids.isEmpty() ? Util.NIL_UUID : be.launchCrewUuids.get(0);
        serverLevel.sendParticles(new EntityParticleOption(GCParticleTypes.LAUNCH_FLAME, exempt), cx, cy + 0.1, cz, 5, 0.7, 0.15, 0.7, 0.06);
        serverLevel.sendParticles(ParticleTypes.FLAME, cx, cy + 0.15, cz, 6, 0.6, 0.15, 0.6, 0.08);

        if (be.launchCountdownTicks <= 0) {
            be.executeLiftoff(serverLevel);
        }
    }

    private void tickDockedRocketBoilOff(ServerLevel serverLevel) {
        if (this.assemblyGraph.isEmpty()) {
            return;
        }
        double boilOffMult = this.getBoilOffRemainingMultiplier();
        if (boilOffMult <= 0.0) {
            return;
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(serverLevel);
        boolean modified = false;
        RocketAssemblyGraph updated = this.assemblyGraph;
        for (RocketStageNode stage : updated.stages()) {
            if (stage.decoupled()) {
                continue;
            }
            PropellantType prop = ModularFlightPhysics.resolvePropellant(stage.propellantId());
            long nextFuel = stage.currentFuelDroplets();
            long nextOx = stage.currentOxidizerDroplets();
            if (nextFuel > 0L) {
                var defFuel = prop.defaultFuelFluid();
                if (defFuel != null && PropellantType.isCryogenicFluid(defFuel)) {
                    double frac = PropellantType.baseBoilOffFractionForFluid(defFuel) * boilOffMult;
                    long loss = Math.max(0L, Math.round((nextFuel * frac) / 60.0));
                    if (loss > 0L) {
                        nextFuel = Math.max(0L, nextFuel - loss);
                        modified = true;
                    }
                }
            }
            if (nextOx > 0L) {
                var defOx = prop.defaultOxidizerFluid();
                if (defOx != null && PropellantType.isCryogenicFluid(defOx)) {
                    double frac = PropellantType.baseBoilOffFractionForFluid(defOx) * boilOffMult;
                    long loss = Math.max(0L, Math.round((nextOx * frac) / 60.0));
                    if (loss > 0L) {
                        nextOx = Math.max(0L, nextOx - loss);
                        modified = true;
                    }
                }
            }
            if (nextFuel != stage.currentFuelDroplets() || nextOx != stage.currentOxidizerDroplets()) {
                updated = updated.withUpdatedStage(stage.withUpdatedPropellantsAndBoosters(nextFuel, nextOx, stage.radialGroups()));
            }
        }
        if (modified) {
            this.assemblyGraph = updated;
            this.setChanged();
            this.sync();
        }
    }

    private void executeLiftoff(ServerLevel serverLevel) {
        BlockPos padCenter = this.getPadCenterPos();
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(serverLevel);
        var difficulty = dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(serverLevel).getDifficulty();
        double twr = ModularFlightPhysics.computeLiftoffTwr(this.assemblyGraph, env, difficulty);
        if (env.gravityG() > 0.001 && twr <= 0.1) {
            this.launchCountdownTicks = 0;
            this.autonomousLaunchPending = false;
            this.sync();
            return;
        }

        NonNullList<ItemStack> cargoSnapshot = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            cargoSnapshot.set(i, this.rocketCargo.getItem(i).copy());
        }

        ModularRocketFlightEntity launched = RocketStateConverter.convertToFlightEntity(
                serverLevel,
                padCenter,
                this.getPadFacing(),
                this.worldPosition,
                this.assemblyGraph,
                this.rocketEnergyGj,
                this.rocketOxygenDroplets,
                new ArrayList<>(this.dockedRocketParts),
                new ArrayList<>(this.launchCrewUuids),
                cargoSnapshot
        );
        if (launched == null) {
            this.launchCountdownTicks = 0;
            this.autonomousLaunchPending = false;
            this.sync();
            return;
        }

        if (this.autonomousLaunchPending) {
            launched.configureAutonomousRoute(
                    this.autonomousOriginFrequency,
                    this.autonomousDestinationFrequency,
                    serverLevel.dimension(),
                    this.worldPosition,
                    padCenter,
                    this.autonomousOriginControllerPos
            );
        }

        this.dockedRocketParts.clear();
        this.assemblyGraph = RocketAssemblyGraph.EMPTY;
        this.rocketDocked = false;
        this.rocketEnergyGj = 0L;
        this.rocketOxygenDroplets = 0L;
        this.rocketCargo.clearContent();
        this.launchCountdownTicks = 0;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.launchCrewUuids.clear();

        serverLevel.playSound(null, padCenter.above(), GCSounds.ROCKET_IGNITE, SoundSource.BLOCKS, 2.0F, 1.0F);
        this.setChanged();
        this.sync();
    }

    public void sync() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.padName.isEmpty()) {
            tag.putString(TAG_PAD_NAME, this.padName);
        }
        if (this.padFrequency > LaunchFrequencySavedData.UNSET_FREQUENCY) {
            tag.putInt(TAG_PAD_FREQUENCY, this.padFrequency);
        }
        tag.putString(TAG_PAD_SIZE, this.padSize.getSerializedName());
        tag.putBoolean(TAG_FORMED, this.formed);
        tag.putLong(TAG_PAD_CENTER_OFFSET, this.padCenterOffset.asLong());
        tag.putInt(TAG_DECK_WIDTH_X, this.getDeckWidthX());
        tag.putInt(TAG_DECK_DEPTH_Z, this.getDeckDepthZ());
        tag.putInt(TAG_LIGHTING_ZONE_MASK, this.lightingZoneMask);
        if (this.lightingAutoNight) {
            tag.putBoolean(TAG_LIGHTING_AUTO_NIGHT, true);
        }
        tag.putBoolean(TAG_LIGHTING_AUTO_NIGHT_DARK, this.lightingAutoNightDark);
        if (!this.linkedPadTiles.isEmpty()) {
            long[] arr = new long[this.linkedPadTiles.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.linkedPadTiles.get(i).asLong();
            }
            tag.putLongArray(TAG_LINKED_TILES, arr);
        }
        if (!this.savedBlocks.isEmpty()) {
            ListTag savedList = new ListTag();
            for (Long2ObjectMap.Entry<BlockState> entry : this.savedBlocks.long2ObjectEntrySet()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putLong("P", entry.getLongKey());
                itemTag.put("S", NbtUtils.writeBlockState(entry.getValue()));
                savedList.add(itemTag);
            }
            tag.put(TAG_SAVED_BLOCKS, savedList);
        }
        if (!this.activeProxies.isEmpty()) {
            long[] arr = new long[this.activeProxies.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.activeProxies.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_PROXIES, arr);
        }
        if (!this.activeUpgradeProxies.isEmpty()) {
            long[] arr = new long[this.activeUpgradeProxies.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.activeUpgradeProxies.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_UPGRADE_PROXIES, arr);
        }
        this.ensureUpgradeSlotListSize();
        ListTag upgradeList = new ListTag();
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            upgradeList.add(slot.save());
        }
        tag.put(TAG_UPGRADE_SLOTS, upgradeList);
        tag.putInt(TAG_INSTALLED_UPGRADE_MASK, this.installedUpgradeMask);
        tag.putBoolean(TAG_ROCKET_DOCKED, this.rocketDocked);
        if (!this.dockedRocketParts.isEmpty()) {
            long[] arr = new long[this.dockedRocketParts.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = this.dockedRocketParts.get(i).asLong();
            }
            tag.putLongArray(TAG_DOCKED_PARTS, arr);
        }
        if (!this.assemblyGraph.isEmpty()) {
            RocketAssemblyGraph.CODEC.encodeStart(NbtOps.INSTANCE, this.assemblyGraph)
                    .result()
                    .ifPresent(encoded -> tag.put(TAG_ASSEMBLY_GRAPH, encoded));
        }
        tag.putLong(TAG_ROCKET_ENERGY, this.rocketEnergyGj);
        tag.putLong(TAG_ROCKET_OXYGEN, this.rocketOxygenDroplets);
        CompoundTag cargoTag = new CompoundTag();
        NonNullList<ItemStack> items = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, this.rocketCargo.getItem(i));
        }
        ContainerHelper.saveAllItems(cargoTag, items, registries);
        tag.put(TAG_ROCKET_CARGO, cargoTag);
        tag.putInt(TAG_LAUNCH_COUNTDOWN, this.launchCountdownTicks);
        if (this.autonomousLaunchPending) {
            tag.putBoolean(TAG_AUTONOMOUS_PENDING, true);
            tag.putInt(TAG_AUTONOMOUS_ORIGIN_FREQ, this.autonomousOriginFrequency);
            tag.putInt(TAG_AUTONOMOUS_DEST_FREQ, this.autonomousDestinationFrequency);
            if (this.autonomousOriginControllerPos != null) {
                tag.putLong(TAG_AUTONOMOUS_CTRL_POS, this.autonomousOriginControllerPos.asLong());
            }
        }
        if (!this.telemetryForecastSummary.isEmpty()) {
            tag.putString(TAG_TELEMETRY_FORECAST, this.telemetryForecastSummary);
        }
        if (this.telemetryForecastCategory > 0) {
            tag.putInt(TAG_TELEMETRY_FORECAST_CAT, this.telemetryForecastCategory);
        }
    }

    private void refreshTelemetryForecast(@NotNull ServerLevel serverLevel) {
        PlatformUpgradeTier telemetryTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY);
        int maxCat = PlatformUpgradeBonuses.maxForecastDisasterCategory(telemetryTier);
        String nextSummary = "";
        int nextCat = 0;
        if (maxCat > 0) {
            var diff = dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(serverLevel).getDifficulty();
            boolean hideRawCountdown = diff == dev.galacticraft.api.difficulty.GCModDifficulty.HARDCORE;
            var snapOpt = dev.galacticraft.api.disaster.DisasterQuery.active(serverLevel)
                    .or(() -> dev.galacticraft.api.disaster.DisasterQuery.forecast(serverLevel));
            if (snapOpt.isPresent()) {
                var snap = snapOpt.get();
                int resolvedCat = 1;
                for (var inst : dev.galacticraft.mod.disaster.PlanetaryDisasterSavedData.get(serverLevel).getInstances()) {
                    if (inst.disasterId.equals(snap.disasterId())) {
                        resolvedCat = dev.galacticraft.mod.disaster.DisasterIntensityCategory.fromScale(inst.intensityScale).tier();
                        break;
                    }
                }
                if (resolvedCat <= maxCat) {
                    nextCat = resolvedCat;
                    String phaseTag = snap.phase() == dev.galacticraft.api.disaster.DisasterPhase.ACTIVE ? "ATIVO" : "PREV";
                    String name = snap.disasterId().getPath().replace('_', ' ');
                    if (hideRawCountdown) {
                        nextSummary = String.format(java.util.Locale.ROOT, "CAT %d · %s (%s)", resolvedCat, name, phaseTag);
                    } else {
                        int remSec = Math.max(0, snap.ticksRemaining() / 20);
                        nextSummary = String.format(java.util.Locale.ROOT, "CAT %d · %s (%s %ds)", resolvedCat, name, phaseTag, remSec);
                    }
                } else {
                    nextSummary = "Sinal > Cat " + maxCat;
                }
            } else {
                nextSummary = "Clima Limpo (Cat I-" + maxCat + ")";
            }
        }
        if (nextCat != this.telemetryForecastCategory || !nextSummary.equals(this.telemetryForecastSummary)) {
            this.telemetryForecastCategory = nextCat;
            this.telemetryForecastSummary = nextSummary;
            this.sync();
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.padName = tag.contains(TAG_PAD_NAME, Tag.TAG_STRING) ? ModularPadHost.sanitizePadName(tag.getString(TAG_PAD_NAME)) : "";
        this.padFrequency = LaunchFrequencySavedData.clampFrequency(tag.getInt(TAG_PAD_FREQUENCY));
        this.padSize = PlatformSize.byName(tag.getString(TAG_PAD_SIZE), PlatformSize.SIZE_3X3);
        this.formed = tag.getBoolean(TAG_FORMED);
        if (tag.contains(TAG_PAD_CENTER_OFFSET, Tag.TAG_LONG)) {
            this.padCenterOffset = BlockPos.of(tag.getLong(TAG_PAD_CENTER_OFFSET));
        }
        this.deckWidthX = tag.contains(TAG_DECK_WIDTH_X, Tag.TAG_INT)
                ? Math.max(3, tag.getInt(TAG_DECK_WIDTH_X))
                : this.padSize.padDeckWidth();
        this.deckDepthZ = tag.contains(TAG_DECK_DEPTH_Z, Tag.TAG_INT)
                ? Math.max(3, tag.getInt(TAG_DECK_DEPTH_Z))
                : this.padSize.padDeckWidth();
        this.lightingZoneMask = tag.contains(TAG_LIGHTING_ZONE_MASK, Tag.TAG_INT)
                ? (tag.getInt(TAG_LIGHTING_ZONE_MASK) & dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK)
                : dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK;
        this.lightingAutoNight = tag.getBoolean(TAG_LIGHTING_AUTO_NIGHT);
        this.lightingAutoNightDark = !tag.contains(TAG_LIGHTING_AUTO_NIGHT_DARK, Tag.TAG_BYTE) || tag.getBoolean(TAG_LIGHTING_AUTO_NIGHT_DARK);
        this.linkedPadTiles.clear();
        if (tag.contains(TAG_LINKED_TILES, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_LINKED_TILES)) {
                this.linkedPadTiles.add(BlockPos.of(packed));
            }
        }
        this.savedBlocks.clear();
        if (tag.contains(TAG_SAVED_BLOCKS, Tag.TAG_LIST)) {
            ListTag savedList = tag.getList(TAG_SAVED_BLOCKS, Tag.TAG_COMPOUND);
            for (int i = 0; i < savedList.size(); i++) {
                CompoundTag itemTag = savedList.getCompound(i);
                long packedPos = itemTag.getLong("P");
                BlockState restoredState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), itemTag.getCompound("S"));
                this.savedBlocks.put(packedPos, restoredState);
            }
        }
        this.activeProxies.clear();
        if (tag.contains(TAG_ACTIVE_PROXIES, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_ACTIVE_PROXIES)) {
                this.activeProxies.add(BlockPos.of(packed));
            }
        }
        this.activeUpgradeProxies.clear();
        if (tag.contains(TAG_ACTIVE_UPGRADE_PROXIES, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_ACTIVE_UPGRADE_PROXIES)) {
                this.activeUpgradeProxies.add(BlockPos.of(packed));
            }
        }
        this.upgradeSlots.clear();
        if (tag.contains(TAG_UPGRADE_SLOTS, Tag.TAG_LIST)) {
            ListTag upgradeList = tag.getList(TAG_UPGRADE_SLOTS, Tag.TAG_COMPOUND);
            int limit = Math.min(MAX_UPGRADE_SLOTS, upgradeList.size());
            for (int i = 0; i < limit; i++) {
                PlatformUpgradeSlotState slot = new PlatformUpgradeSlotState();
                slot.load(upgradeList.getCompound(i));
                this.upgradeSlots.add(slot);
            }
        }
        this.ensureUpgradeSlotListSize();
        this.recomputeInstalledUpgradeMask();
        this.rocketDocked = tag.getBoolean(TAG_ROCKET_DOCKED);
        this.dockedRocketParts.clear();
        if (tag.contains(TAG_DOCKED_PARTS, Tag.TAG_LONG_ARRAY)) {
            for (long packed : tag.getLongArray(TAG_DOCKED_PARTS)) {
                this.dockedRocketParts.add(BlockPos.of(packed));
            }
        }
        this.assemblyGraph = tag.contains(TAG_ASSEMBLY_GRAPH)
                ? RocketAssemblyGraph.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_ASSEMBLY_GRAPH)).result().orElse(RocketAssemblyGraph.EMPTY)
                : RocketAssemblyGraph.EMPTY;
        this.rocketEnergyGj = Math.max(0L, tag.getLong(TAG_ROCKET_ENERGY));
        this.rocketOxygenDroplets = Math.max(0L, tag.getLong(TAG_ROCKET_OXYGEN));
        this.rocketCargo.clearContent();
        if (tag.contains(TAG_ROCKET_CARGO, Tag.TAG_COMPOUND)) {
            NonNullList<ItemStack> items = NonNullList.withSize(this.rocketCargo.getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound(TAG_ROCKET_CARGO), items, registries);
            for (int i = 0; i < items.size(); i++) {
                this.rocketCargo.setItem(i, items.get(i));
            }
        }
        this.launchCountdownTicks = Math.max(0, tag.getInt(TAG_LAUNCH_COUNTDOWN));
        this.autonomousLaunchPending = tag.getBoolean(TAG_AUTONOMOUS_PENDING);
        this.autonomousOriginFrequency = tag.getInt(TAG_AUTONOMOUS_ORIGIN_FREQ);
        this.autonomousDestinationFrequency = tag.getInt(TAG_AUTONOMOUS_DEST_FREQ);
        this.autonomousOriginControllerPos = tag.contains(TAG_AUTONOMOUS_CTRL_POS, Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong(TAG_AUTONOMOUS_CTRL_POS))
                : null;
        this.telemetryForecastSummary = tag.contains(TAG_TELEMETRY_FORECAST, Tag.TAG_STRING)
                ? tag.getString(TAG_TELEMETRY_FORECAST)
                : "";
        this.telemetryForecastCategory = Math.max(0, tag.getInt(TAG_TELEMETRY_FORECAST_CAT));
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable(GCBlocks.LANDING_PAD_TERMINAL.getDescriptionId());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, @NotNull Inventory playerInv, @NotNull Player player) {
        return new LandingPadTerminalMenu(syncId, playerInv, this);
    }

    @Override
    public long getRocketFuelDroplets() {
        return this.isRocketDocked() ? this.assemblyGraph.totalCurrentFuelDroplets() : 0L;
    }

    @Override
    public long getRocketFuelCapacityDroplets() {
        return this.isRocketDocked() ? this.assemblyGraph.totalFuelCapacityDroplets() : 0L;
    }

    @Override
    public long getRocketOxidizerDroplets() {
        return this.isRocketDocked() ? this.assemblyGraph.totalCurrentOxidizerDroplets() : 0L;
    }

    @Override
    public long getRocketOxidizerCapacityDroplets() {
        return this.isRocketDocked() ? this.assemblyGraph.totalOxidizerCapacityDroplets() : 0L;
    }

    private final class PadFuelTankStorage extends SnapshotParticipant<RocketAssemblyGraph> implements SingleSlotStorage<FluidVariant> {
        private FluidVariant lastLoadedVariant = FluidVariant.of(GCFluids.FUEL);

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (!LandingPadTerminalBlockEntity.this.isRocketDocked()
                    || maxAmount <= 0L
                    || resource.isBlank()
                    || !PropellantType.isRocketPropellantFluid(resource.getFluid())) {
                return 0L;
            }
            boolean isOxidizer = PropellantType.isOxidizerFluid(resource.getFluid())
                    && LandingPadTerminalBlockEntity.this.assemblyGraph.totalOxidizerCapacityDroplets() > 0L;
            long cap = isOxidizer
                    ? LandingPadTerminalBlockEntity.this.assemblyGraph.totalOxidizerCapacityDroplets()
                    : LandingPadTerminalBlockEntity.this.assemblyGraph.totalFuelCapacityDroplets();
            long cur = isOxidizer
                    ? LandingPadTerminalBlockEntity.this.assemblyGraph.totalCurrentOxidizerDroplets()
                    : LandingPadTerminalBlockEntity.this.assemblyGraph.totalCurrentFuelDroplets();
            long space = Math.max(0L, cap - cur);
            long inserted = Math.min(maxAmount, space);
            if (inserted <= 0L) {
                return 0L;
            }
            this.updateSnapshots(transaction);
            this.lastLoadedVariant = resource;
            long remaining = inserted;
            RocketAssemblyGraph updated = LandingPadTerminalBlockEntity.this.assemblyGraph;
            for (RocketStageNode stage : updated.stages()) {
                if (remaining <= 0L || stage.decoupled()) {
                    continue;
                }
                long nextCoreFuel = stage.currentFuelDroplets();
                long nextCoreOx = stage.currentOxidizerDroplets();
                if (isOxidizer) {
                    long coreSpace = Math.max(0L, stage.oxidizerCapacityDroplets() - nextCoreOx);
                    if (coreSpace > 0L) {
                        long add = Math.min(remaining, coreSpace);
                        nextCoreOx += add;
                        remaining -= add;
                    }
                } else {
                    long coreSpace = Math.max(0L, stage.fuelCapacityDroplets() - nextCoreFuel);
                    if (coreSpace > 0L) {
                        long add = Math.min(remaining, coreSpace);
                        nextCoreFuel += add;
                        remaining -= add;
                    }
                }
                List<RadialBoosterGroup> nextGroups = new ArrayList<>(stage.radialGroups().size());
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (remaining > 0L && !group.decoupled()) {
                        if (isOxidizer) {
                            long bSpace = Math.max(0L, group.oxidizerCapacityDroplets() - group.currentOxidizerDroplets());
                            if (bSpace > 0L) {
                                long add = Math.min(remaining, bSpace);
                                nextGroups.add(group.withCurrentOxidizer(group.currentOxidizerDroplets() + add));
                                remaining -= add;
                                continue;
                            }
                        } else {
                            long bSpace = Math.max(0L, group.fuelCapacityDroplets() - group.currentFuelDroplets());
                            if (bSpace > 0L) {
                                long add = Math.min(remaining, bSpace);
                                nextGroups.add(group.withCurrentFuel(group.currentFuelDroplets() + add));
                                remaining -= add;
                                continue;
                            }
                        }
                    }
                    nextGroups.add(group);
                }
                updated = updated.withUpdatedStage(stage.withUpdatedPropellantsAndBoosters(nextCoreFuel, nextCoreOx, nextGroups));
            }
            LandingPadTerminalBlockEntity.this.assemblyGraph = updated;
            return inserted - remaining;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public boolean isResourceBlank() {
            return this.getAmount() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return this.lastLoadedVariant;
        }

        @Override
        public long getAmount() {
            return LandingPadTerminalBlockEntity.this.isRocketDocked()
                    ? (LandingPadTerminalBlockEntity.this.assemblyGraph.totalCurrentFuelDroplets()
                            + LandingPadTerminalBlockEntity.this.assemblyGraph.totalCurrentOxidizerDroplets())
                    : 0L;
        }

        @Override
        public long getCapacity() {
            return LandingPadTerminalBlockEntity.this.isRocketDocked()
                    ? (LandingPadTerminalBlockEntity.this.assemblyGraph.totalFuelCapacityDroplets()
                            + LandingPadTerminalBlockEntity.this.assemblyGraph.totalOxidizerCapacityDroplets())
                    : 0L;
        }

        @Override
        protected RocketAssemblyGraph createSnapshot() {
            return LandingPadTerminalBlockEntity.this.assemblyGraph;
        }

        @Override
        protected void readSnapshot(RocketAssemblyGraph snapshot) {
            LandingPadTerminalBlockEntity.this.assemblyGraph = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            LandingPadTerminalBlockEntity.this.setChanged();
            LandingPadTerminalBlockEntity.this.sync();
        }
    }

    private final class PadRocketEnergyStorage extends SnapshotParticipant<Long> implements EnergyStorage {
        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            if (!LandingPadTerminalBlockEntity.this.isRocketDocked() || maxAmount <= 0L) {
                return 0L;
            }
            long cap = this.getCapacity();
            long space = Math.max(0L, cap - LandingPadTerminalBlockEntity.this.rocketEnergyGj);
            long inserted = Math.min(maxAmount, space);
            if (inserted <= 0L) {
                return 0L;
            }
            this.updateSnapshots(transaction);
            LandingPadTerminalBlockEntity.this.rocketEnergyGj += inserted;
            return inserted;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long getAmount() {
            return LandingPadTerminalBlockEntity.this.isRocketDocked()
                    ? LandingPadTerminalBlockEntity.this.rocketEnergyGj
                    : 0L;
        }

        @Override
        public long getCapacity() {
            if (!LandingPadTerminalBlockEntity.this.isRocketDocked() || LandingPadTerminalBlockEntity.this.level == null) {
                return 0L;
            }
            long total = 0L;
            for (BlockPos partPos : LandingPadTerminalBlockEntity.this.dockedRocketParts) {
                if (LandingPadTerminalBlockEntity.this.level.isLoaded(partPos)
                        && LandingPadTerminalBlockEntity.this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                        && !partBe.isRemoved()) {
                    total += RocketPartCostCalculator.calculateEnergyCapacity(partBe.getConfig());
                }
            }
            return total;
        }

        @Override
        protected Long createSnapshot() {
            return LandingPadTerminalBlockEntity.this.rocketEnergyGj;
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            LandingPadTerminalBlockEntity.this.rocketEnergyGj = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            LandingPadTerminalBlockEntity.this.setChanged();
            LandingPadTerminalBlockEntity.this.sync();
        }
    }
}
