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
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.disaster.DisasterQuery;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.api.rocket.assembly.AttachmentNode.CrossfeedMode;
import dev.galacticraft.api.rocket.assembly.AttachmentNode.RadialSymmetry;
import dev.galacticraft.api.rocket.assembly.MountedPartNode;
import dev.galacticraft.api.rocket.assembly.RadialBoosterGroup;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.assembly.RocketStageNode;
import dev.galacticraft.api.rocket.part.data.PartIntegrity;
import dev.galacticraft.api.rocket.part.data.RocketMaterialTrait;
import dev.galacticraft.api.rocket.part.data.RocketPartComposition;
import dev.galacticraft.api.rocket.part.data.RocketPartStats;
import dev.galacticraft.api.rocket.part.modular.FootprintMode;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformBlockRole;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprintRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionHost;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformLightingHost;
import dev.galacticraft.mod.content.block.platform.PlatformLightingZone;
import dev.galacticraft.mod.content.block.platform.PlatformPadDetector;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeAnchorRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeBonuses;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSocketBlock;
import dev.galacticraft.mod.content.block.rocket.ModularRocketPartBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.ModularRocketPartBlockItem;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.content.rocket.assembly.RocketAssemblyGraphBuilder;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.content.rocket.failure.LaunchFailureEngine;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartCostCalculator;
import dev.galacticraft.mod.content.rocket.part.RocketPartSpec;
import dev.galacticraft.mod.content.rocket.physics.ModularFlightPhysics;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.content.rocket.physics.PropellantType;
import dev.galacticraft.mod.content.rocket.physics.RocketFlightValidator;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.disaster.DisasterIntensityCategory;
import dev.galacticraft.mod.disaster.PlanetaryDisasterManager;
import dev.galacticraft.mod.disaster.PlanetaryDisasterSavedData;
import dev.galacticraft.mod.disaster.PlatformDefenseHost;
import dev.galacticraft.mod.disaster.PlatformDefenseRegistry;
import dev.galacticraft.mod.network.s2c.DisasterEventVfxPayload;
import dev.galacticraft.mod.particle.EntityParticleOption;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.screen.HangarTerminalMenu;
import dev.galacticraft.mod.screen.HangarTerminalOpeningData;
import dev.galacticraft.mod.screen.RocketCargoMenu;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Master {@link BlockEntity} for the {@link HangarTerminalBlock}, managing platform configuration,
 * auto-detected pad alignment, hologram preview state, and multiblock assembly/disassembly with
 * lossless original-block restoration.
 */
public class HangarTerminalBlockEntity extends BlockEntity implements PlatformCollisionHost, PlatformLightingHost, PlatformDefenseHost, ModularPadHost, ExtendedScreenHandlerFactory<HangarTerminalOpeningData> {
    public static final int ROCKET_SLOT_COUNT = 8;

    private static final String TAG_PAD_NAME = "PadName";
    private static final String TAG_PAD_FREQUENCY = "PadFrequency";
    private static final String TAG_PLATFORM_TYPE = "PlatformType";
    private static final String TAG_PLATFORM_SIZE = "PlatformSize";
    private static final String TAG_PREVIEW_ENABLED = "PreviewEnabled";
    private static final String TAG_AXIS_GUIDE_ENABLED = "AxisGuideEnabled";
    private static final String TAG_PREVIEW_LAYER_Y = "PreviewLayerY";
    private static final String TAG_FORMED = "Formed";
    private static final String TAG_ELEVATOR_CURRENT_STOP = "ElevatorCurrentStop";
    private static final String TAG_ELEVATOR_TARGET_STOP = "ElevatorTargetStop";
    private static final String TAG_ELEVATOR_LOCAL_Y = "ElevatorLocalY";
    private static final String TAG_BRIDGE_LOCAL_Y = "CrewBridgeLocalY";
    private static final String TAG_BRIDGE_TARGET_Y = "CrewBridgeTargetY";
    private static final String TAG_BRIDGE_EXTENSION = "CrewBridgeExtension";
    private static final String TAG_BRIDGE_TARGET_EXT = "CrewBridgeTargetExt";
    private static final String TAG_BRIDGE_ACTIVE = "CrewBridgeActive";
    private static final String TAG_PAD_CENTER_OFFSET = "PadCenterOffset";
    private static final String TAG_DETECTED_PAD_SPAN = "DetectedPadSpan";
    private static final String TAG_INSTALLED_UPGRADE_MASK = "InstalledUpgradeMask";
    private static final String TAG_INSTALLED_CAMPUS_LAB_MASK = "InstalledCampusLabMask";
    private static final String TAG_CAMPUS_LAB_SLOTS = "CampusLabSlots";
    private static final String TAG_CAMPUS_LAB_BUFFERS = "CampusLabBuffers";
    private static final String TAG_CLEANROOM_DOOR_OPEN = "CleanroomDoorOpen";
    private static final String TAG_LIGHTING_ZONE_MASK = "LightingZoneMask";
    private static final String TAG_LIGHTING_AUTO_NIGHT = "LightingAutoNight";
    private static final String TAG_LIGHTING_AUTO_NIGHT_DARK = "LightingAutoNightDark";
    private static final String TAG_SAVED_BLOCKS = "SavedBlocks";
    private static final String TAG_ACTIVE_PROXIES = "ActiveProxies";
    private static final String TAG_ACTIVE_UPGRADE_PROXIES = "ActiveUpgradeProxies";
    private static final String TAG_ACTIVE_DOOR_PROXIES = "ActiveDoorProxies";
    private static final String TAG_ACTIVE_SOCKETS = "ActiveSockets";
    private static final String TAG_UPGRADE_SLOTS = "UpgradeSlots";
    private static final String TAG_WATER_DELUGE = "WaterDelugeDroplets";
    private static final String TAG_PLATFORM_ENERGY = "PlatformEnergy";
    private static final String TAG_SAVE_SCHEMA_VERSION = "SaveSchemaVersion";
    private static final int CURRENT_SAVE_SCHEMA_VERSION = 3;
    private static final String TAG_ROCKET_SLOTS = "RocketSlots";
    private static final String TAG_ROCKET_ASSEMBLED = "RocketAssembled";
    private static final String TAG_ASSEMBLED_ROCKET_PARTS = "AssembledRocketParts";
    private static final String TAG_ROCKET_FUEL = "RocketFuel";
    private static final String TAG_ROCKET_FUEL_FLUID = "RocketFuelFluid";
    private static final String TAG_ROCKET_ENERGY = "RocketEnergy";
    private static final String TAG_ROCKET_OXYGEN = "RocketOxygen";
    private static final String TAG_ENTRY_POS = "Pos";
    private static final String TAG_ENTRY_STATE = "State";
    private static final String TAG_ASSEMBLY_GRAPH = "AssemblyGraph";
    private static final String TAG_SELECTED_SYMMETRY = "SelectedSymmetry";
    private static final String TAG_SELECTED_CROSSFEED = "SelectedCrossfeed";
    private static final String TAG_STAGE_FUELS = "StageFuels";
    private static final String TAG_BOOSTER_FUELS = "BoosterFuels";
    private static final String TAG_STAGE_OXIDIZERS = "StageOxidizers";
    private static final String TAG_BOOSTER_OXIDIZERS = "BoosterOxidizers";
    private static final String TAG_TARGET_FUEL_STAGE = "TargetFuelStageIndex";
    private static final String TAG_SUBCOOLING_2K = "Subcooling2KEnabled";
    public static final long SUBCOOLING_2K_ENERGY_PER_SEC = 400L;
    private static final String TAG_PENDING_ASSEMBLY = "PendingAssembly";
    private static final String TAG_ASSEMBLY_STEP_ELAPSED = "AssemblyStepElapsed";
    private static final String TAG_ASSEMBLY_TOTAL_ELAPSED = "AssemblyTotalElapsed";
    private static final String TAG_ASSEMBLY_TOTAL_DURATION = "AssemblyTotalDuration";
    private static final String TAG_ASSEMBLY_COMPLETED_STEPS = "AssemblyCompletedSteps";
    private static final String TAG_ASSEMBLY_TOTAL_STEPS = "AssemblyTotalSteps";
    private static final String TAG_LAUNCH_PHASE = "LaunchPhase";
    private static final String TAG_LAUNCH_COUNTDOWN_TICKS = "LaunchCountdownTicks";
    private static final String TAG_LAST_ABORT_REASON = "LastAbortReason";
    private static final String TAG_ROCKET_CARGO = "RocketCargo";
    private static final String TAG_AUTONOMOUS_LAUNCH_PENDING = "AutonomousLaunchPending";
    private static final String TAG_AUTONOMOUS_ORIGIN_FREQ = "AutonomousOriginFreq";
    private static final String TAG_AUTONOMOUS_DEST_FREQ = "AutonomousDestFreq";
    private static final String TAG_AUTONOMOUS_CONTROLLER_POS = "AutonomousControllerPos";
    private static final String TAG_DELUGE_ACTIVE = "DelugeActive";
    private static final String TAG_TELEMETRY_FORECAST = "TelemetryForecast";
    private static final String TAG_TELEMETRY_FORECAST_CAT = "TelemetryForecastCat";
    private static final String TAG_DEFENSE_INTERCEPT_COUNT = "DefenseInterceptCount";

    public static final int ROCKET_CARGO_SLOTS = SpatialRocketCargoHelper.MAX_SLOTS;

    public static final int LAUNCH_COUNTDOWN_TOTAL_TICKS = 200; // T-10.00s
    public static final int THRUST_BUILDUP_START_TICKS = 60;    // T-3.00s
    public static final int HOLD_DOWN_CLAMP_CHECK_TICK = 10;    // T-0.50s

    public enum LaunchSequencePhase {
        IDLE,
        PRE_FLIGHT_DELUGE,
        THRUST_BUILDUP
    }

    private static final Set<HangarTerminalBlockEntity> CLIENT_TERMINALS = ConcurrentHashMap.newKeySet();
    private static final Set<HangarTerminalBlockEntity> CLIENT_TERMINALS_VIEW = Collections.unmodifiableSet(CLIENT_TERMINALS);

    private String padName = "";
    private int padFrequency = dev.galacticraft.mod.world.data.LaunchFrequencySavedData.UNSET_FREQUENCY;
    private PlatformType platformType = PlatformType.VERTICAL;
    private PlatformSize platformSize = PlatformSize.SIZE_1X1;
    private boolean previewEnabled = true;
    private boolean axisGuideEnabled = true;
    private int previewLayerY = -1;
    private boolean formed = false;
    private BlockPos padCenterOffset;
    private int detectedPadSpan = 0;
    private int installedUpgradeMask = 0;
    private int installedCampusLabMask = 0;
    private final dev.galacticraft.mod.content.block.platform.CampusLabSlotState[] campusLabSlots = createCampusLabSlots();
    private final dev.galacticraft.mod.content.block.platform.CampusLabBufferState[] campusLabBuffers = createCampusLabBuffers(this::setChanged);

    private static dev.galacticraft.mod.content.block.platform.CampusLabSlotState[] createCampusLabSlots() {
        dev.galacticraft.mod.content.block.platform.CampusLabSlotState[] arr =
                new dev.galacticraft.mod.content.block.platform.CampusLabSlotState[dev.galacticraft.mod.content.block.platform.CampusLabType.values().length];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = new dev.galacticraft.mod.content.block.platform.CampusLabSlotState();
        }
        return arr;
    }

    private static dev.galacticraft.mod.content.block.platform.CampusLabBufferState[] createCampusLabBuffers(Runnable onChange) {
        dev.galacticraft.mod.content.block.platform.CampusLabBufferState[] arr =
                new dev.galacticraft.mod.content.block.platform.CampusLabBufferState[dev.galacticraft.mod.content.block.platform.CampusLabType.values().length];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = new dev.galacticraft.mod.content.block.platform.CampusLabBufferState(onChange);
        }
        return arr;
    }
    private boolean cleanroomDoorOpen = false;
    private float cleanroomDoorOpenProgress = 0.0F;
    private float cleanroomDoorPrevOpen = 0.0F;
    private boolean cleanroomDoorInitialized = false;
    private int lightingZoneMask = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK;
    private boolean lightingAutoNight = false;
    private boolean lightingAutoNightDark = true;
    private boolean tearingDown = false;
    private boolean rocketAssembled = false;
    private boolean tearingDownRocket = false;
    private final List<BlockPos> assembledRocketParts = new ArrayList<>();
    private RocketAssemblyGraph assemblyGraph = RocketAssemblyGraph.EMPTY;
    private RadialSymmetry selectedSymmetry = RadialSymmetry.TWO;
    private CrossfeedMode selectedCrossfeed = CrossfeedMode.ISOLATED;
    private final Map<Integer, Long> stageFuelDroplets = new LinkedHashMap<>();
    private final Map<Integer, FluidVariant> stageFuelVariants = new LinkedHashMap<>();
    private final Map<String, Long> boosterFuelDroplets = new LinkedHashMap<>();
    private final Map<String, FluidVariant> boosterFuelVariants = new LinkedHashMap<>();
    private final Map<Integer, Long> stageOxidizerDroplets = new LinkedHashMap<>();
    private final Map<Integer, FluidVariant> stageOxidizerVariants = new LinkedHashMap<>();
    private final Map<String, Long> boosterOxidizerDroplets = new LinkedHashMap<>();
    private final Map<String, FluidVariant> boosterOxidizerVariants = new LinkedHashMap<>();
    private long rocketOxidizerDroplets = 0L;
    private double pendingOxidizerBoilOffFraction = 0.0;
    private int targetFuelStageIndex = -1;
    private boolean subcooling2KEnabled = false;
    private final List<PendingAssemblyStep> pendingAssemblySteps = new ArrayList<>();
    private int assemblyStepElapsedTicks = 0;
    private int assemblyTotalElapsedTicks = 0;
    private int assemblyTotalDurationTicks = 0;
    private int assemblyCompletedSteps = 0;
    private int assemblyTotalSteps = 0;
    private LaunchSequencePhase launchPhase = LaunchSequencePhase.IDLE;
    private int launchCountdownTicks = 0;
    private String lastLaunchAbortReason = "";
    private final List<java.util.UUID> launchCrewUuids = new ArrayList<>();
    private final SimpleContainer rocketCargo = new SimpleContainer(ROCKET_CARGO_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            HangarTerminalBlockEntity.this.setChanged();
        }
    };
    private final Storage<ItemVariant> rocketCargoStorage = SpatialRocketCargoHelper.createStorage(this.rocketCargo, this::getRocketCargoSlotCapacity);
    private boolean launchClampCheckPassed = false;
    private boolean delugeActiveForCurrentLaunch = false;
    private String telemetryForecastSummary = "";
    private int telemetryForecastCategory = 0;
    private int defenseInterceptCount = 0;
    private long lastUnpoweredDeflectorTick = Long.MIN_VALUE;
    private int treTransferSyncTick = 0;
    private boolean autonomousLaunchPending = false;
    private int autonomousOriginFrequency = 0;
    private int autonomousDestinationFrequency = 0;
    private @Nullable BlockPos autonomousOriginControllerPos = null;
    private @Nullable ModularRocketFlightEntity lastLaunchedEntity = null;
    private long rocketFuelDroplets = 0L;
    private FluidVariant rocketFuelVariant = FluidVariant.of(GCFluids.FUEL);
    private double pendingBoilOffFraction = 0.0;
    private long rocketEnergy = 0L;
    private long rocketOxygenDroplets = 0L;
    private long waterDelugeDroplets = 0L;
    private long platformEnergy = 0L;
    private int saveSchemaVersion = CURRENT_SAVE_SCHEMA_VERSION;
    private final RocketEnergyStorage rocketEnergyStorage = new RocketEnergyStorage();
    private final PlatformEnergyStorage platformEnergyStorage = new PlatformEnergyStorage();
    private final WaterDelugeStorage waterDelugeStorage = new WaterDelugeStorage();
    private final RocketFluidTankStorage rocketFuelStorage = new RocketFluidTankStorage(true);
    private final RocketFluidTankStorage rocketOxygenStorage = new RocketFluidTankStorage(false);
    private Storage<FluidVariant> rocketCombinedFluidStorage = new CombinedStorage<>(List.of(
            this.rocketFuelStorage,
            this.rocketOxygenStorage
    ));
    private final Map<Long, BlockState> savedBlocks = new LinkedHashMap<>();
    private final List<BlockPos> activeProxies = new ArrayList<>();
    private final List<BlockPos> activeUpgradeProxies = new ArrayList<>();
    private final List<BlockPos> activeDoorProxies = new ArrayList<>();
    private final List<BlockPos> activeSockets = new ArrayList<>();
    private final List<PlatformUpgradeSlotState> upgradeSlots = new ArrayList<>();
    private final List<BlockPos> activeElevatorProxies = new ArrayList<>();
    private final List<BlockPos> activeCrewBridgeProxies = new ArrayList<>();
    private boolean proxyLightsSynced = false;
    private int lastElevatorBlockY = Integer.MIN_VALUE;
    private double lastElevatorWorldY = Double.NaN;
    private int elevatorCurrentStopIndex = 0;
    private int elevatorTargetStopIndex = 0;
    private double elevatorCurrentLocalY = 1.0D;
    private double elevatorPrevLocalY = 1.0D;
    private boolean elevatorInitialized = false;
    private double crewBridgeCurrentLocalY = 1.0D;
    private double crewBridgePrevLocalY = 1.0D;
    private double crewBridgeTargetLocalY = 1.0D;
    private double crewBridgeCurrentExtension = 0.0D;
    private double crewBridgePrevExtension = 0.0D;
    private double crewBridgeTargetExtension = 0.0D;
    private boolean crewBridgeActive = false;
    private boolean crewBridgeInitialized = false;
    private long lastCrewBridgeProxyKey = Long.MIN_VALUE;
    private final SimpleContainer rocketSlots = new SimpleContainer(ROCKET_SLOT_COUNT) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof ModularRocketPartBlockItem;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            HangarTerminalBlockEntity.this.setChanged();
            if (HangarTerminalBlockEntity.this.level != null && !HangarTerminalBlockEntity.this.level.isClientSide) {
                HangarTerminalBlockEntity.this.sync();
            }
        }
    };
    private long clientConfigVersion = 0L;

    public HangarTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.HANGAR_TERMINAL, pos, state);
        Direction facing = state.hasProperty(HangarTerminalBlock.FACING)
                ? state.getValue(HangarTerminalBlock.FACING)
                : Direction.NORTH;
        this.padCenterOffset = computeDefaultPadCenterOffset(facing, this.platformType, this.platformSize);
    }

    public static Set<HangarTerminalBlockEntity> getActiveClientTerminals() {
        return CLIENT_TERMINALS_VIEW;
    }

    public static void clearClientTerminals() {
        CLIENT_TERMINALS.clear();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level != null && level.isClientSide) {
            CLIENT_TERMINALS.add(this);
        } else {
            CLIENT_TERMINALS.remove(this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (this.level != null && this.level.isClientSide) {
            CLIENT_TERMINALS.add(this);
        }
    }

    @Override
    public void setRemoved() {
        CLIENT_TERMINALS.remove(this);
        if (this.level instanceof ServerLevel serverLevel) {
            PlatformDefenseRegistry.unregister(serverLevel, this.worldPosition);
        }
        super.setRemoved();
    }

    public PlatformType getPlatformType() {
        return this.platformType;
    }

    @Override
    public boolean isHorizontalAssemblyPad() {
        return this.platformType == PlatformType.HORIZONTAL;
    }

    public PlatformSize getPlatformSize() {
        return this.platformSize;
    }

    public boolean isPreviewEnabled() {
        return this.previewEnabled;
    }

    public boolean isAxisGuideEnabled() {
        return this.axisGuideEnabled;
    }

    public void toggleAxisGuide() {
        this.axisGuideEnabled = !this.axisGuideEnabled;
        this.sync();
    }

    public int getPreviewLayerY() {
        return this.previewLayerY;
    }

    public boolean isFormed() {
        return this.formed;
    }

    public boolean isRocketAssembled() {
        return this.formed && this.rocketAssembled && !this.assembledRocketParts.isEmpty();
    }

    public boolean isTearingDownRocket() {
        return this.tearingDownRocket;
    }

    public boolean isPartOfAssembledRocket(BlockPos pos) {
        return this.rocketAssembled && pos != null && this.assembledRocketParts.contains(pos);
    }

    public List<BlockPos> getAssembledRocketPartPositions() {
        return Collections.unmodifiableList(this.assembledRocketParts);
    }

    public long getRocketFuelDroplets() {
        return this.rocketFuelDroplets;
    }

    @Override
    public @NotNull BlockPos getHostBlockPos() {
        return this.worldPosition;
    }

    @Override
    public @NotNull Direction getPadFacing() {
        return this.getFacing();
    }

    @Override
    public boolean isPadFormed() {
        return this.isFormed();
    }

    @Override
    public boolean isLandingPadOnly() {
        return false;
    }

    @Override
    public boolean isHostRemoved() {
        return this.isRemoved();
    }

    @Override
    public boolean isRocketDocked() {
        return this.isRocketAssembled();
    }

    @Override
    public int getMaxRocketDiameter() {
        return this.platformSize.diameter();
    }

    @Override
    public int getPadDeckWidth() {
        return this.platformSize.padDeckWidth();
    }

    @Override
    public boolean isPartOfDockedRocket(@Nullable BlockPos pos) {
        return this.isPartOfAssembledRocket(pos);
    }

    @Override
    public void tearDownDockedRocket(@NotNull Level level, @Nullable BlockPos brokenPos, @Nullable Player player, boolean dropItems) {
        this.tearDownAssembledRocket(level, brokenPos, player, dropItems);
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
        // Assembly platforms (VAB Hangars) are launch-only and must never register as landing destinations.
        var data = dev.galacticraft.mod.world.data.LaunchFrequencySavedData.get(serverLevel.getServer());
        net.minecraft.core.GlobalPos selfPos = net.minecraft.core.GlobalPos.of(serverLevel.dimension(), this.worldPosition);
        if (this.padFrequency > dev.galacticraft.mod.world.data.LaunchFrequencySavedData.UNSET_FREQUENCY
                || data.getFrequencyAt(selfPos) > dev.galacticraft.mod.world.data.LaunchFrequencySavedData.UNSET_FREQUENCY) {
            this.unregisterFromGlobalIndex(serverLevel);
            this.setChanged();
        }
    }

    private void unregisterFromGlobalIndex(@NotNull ServerLevel serverLevel) {
        dev.galacticraft.mod.world.data.LaunchFrequencySavedData.get(serverLevel.getServer())
                .unregisterAt(net.minecraft.core.GlobalPos.of(serverLevel.dimension(), this.worldPosition));
        this.padFrequency = dev.galacticraft.mod.world.data.LaunchFrequencySavedData.UNSET_FREQUENCY;
    }

    @Override
    public void setPadName(@Nullable String name) {
        String clean = ModularPadHost.sanitizePadName(name);
        if (!clean.equals(this.padName)) {
            this.padName = clean;
            if (this.level instanceof ServerLevel serverLevel) {
                if (this.formed) {
                    this.ensurePadRegistered(serverLevel);
                }
                for (Direction dir : Direction.values()) {
                    BlockPos adj = this.worldPosition.relative(dir);
                    if (serverLevel.isLoaded(adj)
                            && serverLevel.getBlockEntity(adj) instanceof dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity ctrl) {
                        ctrl.syncPadNameFromHost(this.padName, serverLevel);
                    }
                }
            }
            this.setChanged();
            this.sync();
        }
    }

    public long getRocketFuelCapacityDroplets() {
        if (!this.isRocketAssembled()) {
            return 0L;
        }
        long graphCap = this.assemblyGraph.totalFuelCapacityDroplets();
        long partCap = this.getAssembledFuelCapacityDroplets();
        return Math.max(graphCap, partCap);
    }

    public float getRocketFuelPercent() {
        if (!this.isRocketAssembled()) {
            return 0.0F;
        }
        long cap = this.getRocketFuelCapacityDroplets();
        if (cap <= 0L) {
            RocketStageNode stage0 = this.assemblyGraph.activeStage();
            if (stage0 != null && ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID) {
                return 100.0F;
            }
            return 0.0F;
        }
        long cur = Math.max(this.rocketFuelDroplets, this.assemblyGraph.totalCurrentFuelDroplets());
        return Math.clamp((float) cur * 100.0F / (float) cap, 0.0F, 100.0F);
    }

    public boolean isRocketFullyFueled() {
        if (!this.isRocketAssembled()) {
            return false;
        }
        long cap = this.getRocketFuelCapacityDroplets();
        if (cap <= 0L) {
            RocketStageNode stage0 = this.assemblyGraph.activeStage();
            return stage0 != null
                    && stage0.activeThrustKn() > 0.0
                    && ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID;
        }
        long cur = Math.max(this.rocketFuelDroplets, this.assemblyGraph.totalCurrentFuelDroplets());
        return cur >= cap;
    }

    public RocketAssemblyGraph getAssemblyGraph() {
        return this.assemblyGraph;
    }

    public RadialSymmetry getSelectedSymmetry() {
        return this.selectedSymmetry;
    }

    public void setSelectedSymmetry(RadialSymmetry symmetry) {
        if (symmetry != null && symmetry != this.selectedSymmetry) {
            this.selectedSymmetry = symmetry;
            this.sync();
        }
    }

    public CrossfeedMode getSelectedCrossfeed() {
        return this.selectedCrossfeed;
    }

    public void setSelectedCrossfeed(CrossfeedMode mode) {
        if (mode != null && mode != this.selectedCrossfeed) {
            this.selectedCrossfeed = mode;
            if (this.isRocketAssembled()) {
                this.rebuildAssemblyGraph();
            }
            this.sync();
        }
    }

    public void toggleSelectedCrossfeed() {
        this.setSelectedCrossfeed(this.selectedCrossfeed.toggleAsparagus());
    }

    public boolean isAssemblyInProgress() {
        return !this.pendingAssemblySteps.isEmpty() || (this.assemblyTotalSteps > 0 && this.assemblyCompletedSteps < this.assemblyTotalSteps);
    }

    public float getAssemblyProgress() {
        if (this.assemblyTotalDurationTicks <= 0) {
            return this.isAssemblyInProgress() ? 0.0F : 1.0F;
        }
        return Math.clamp((float) this.assemblyTotalElapsedTicks / (float) this.assemblyTotalDurationTicks, 0.0F, 1.0F);
    }

    public int getAssemblyCompletedSteps() {
        return this.assemblyCompletedSteps;
    }

    public int getAssemblyTotalSteps() {
        return this.assemblyTotalSteps;
    }

    public int getAssemblyRemainingTicks() {
        return Math.max(0, this.assemblyTotalDurationTicks - this.assemblyTotalElapsedTicks);
    }

    public LaunchSequencePhase getLaunchPhase() {
        return this.launchPhase;
    }

    public boolean isLaunchSequenceActive() {
        return this.launchPhase != LaunchSequencePhase.IDLE;
    }

    public boolean isHoldDownClampsEngaged() {
        return this.launchPhase == LaunchSequencePhase.THRUST_BUILDUP;
    }

    public int getLaunchCountdownTicks() {
        return this.launchCountdownTicks;
    }

    public float getLaunchCountdownSeconds() {
        return this.launchCountdownTicks / 20.0F;
    }

    public String getLastLaunchAbortReason() {
        return this.lastLaunchAbortReason;
    }

    public @Nullable ModularRocketFlightEntity getLastLaunchedEntity() {
        return this.lastLaunchedEntity;
    }

    /**
     * Initiates the realistic {@code T-10.00s -> T-0.00s} launch countdown sequence:
     * <ul>
     *   <li>{@code T-10.00s .. T-3.01s}: Pre-flight interlocks, access bridge retract, and Water Deluge steam plumes.</li>
     *   <li>{@code T-3.00s .. T-0.01s}: Main liquid Thrust Buildup under Hold-Down Clamps, verifying {@code TWR >= 1.15}
     *       and Weibull T-0 engine/plumbing reliability ({@code sigma = 1.20}) with Safe Pad Abort on failure.</li>
     *   <li>{@code T = 0.00s}: Hold-Down Clamps release and atomic block -> {@link ModularRocketFlightEntity} conversion.</li>
     * </ul>
     */
    public boolean startLaunchSequence(@Nullable ServerPlayer initiator) {
        return this.startLaunchSequenceInternal(initiator, false, 0, 0, null);
    }

    /**
     * Initiates an automated, unmanned pad-to-pad launch sequence triggered by a linked
     * {@code LaunchControllerBlockEntity}. Nearby players are never boarded automatically, and
     * at {@code T = 0.00s} the spawned {@link ModularRocketFlightEntity} is configured for
     * autonomous orbital transfer to {@code destinationFrequency}.
     */
    public boolean startAutonomousLaunchSequence(
            int originFrequency,
            int destinationFrequency,
            @Nullable BlockPos controllerPos
    ) {
        return this.startLaunchSequenceInternal(null, true, originFrequency, destinationFrequency, controllerPos);
    }

    public boolean isAutonomousLaunchPending() {
        return this.autonomousLaunchPending;
    }

    private boolean startLaunchSequenceInternal(
            @Nullable ServerPlayer initiator,
            boolean autonomous,
            int originFrequency,
            int destinationFrequency,
            @Nullable BlockPos controllerPos
    ) {
        if (!(this.level instanceof ServerLevel serverLevel) || !this.formed || this.tearingDown) {
            return false;
        }
        if (this.isAssemblyInProgress()) {
            this.notifyOperator(initiator, "Aguarde a conclusão da solda de montagem!", true);
            return false;
        }
        if (!this.isRocketAssembled()) {
            this.notifyOperator(initiator, "Nenhum foguete montado no pad!", true);
            return false;
        }
        if (this.launchPhase != LaunchSequencePhase.IDLE) {
            return false;
        }

        this.rebuildAssemblyGraph();
        if (this.assemblyGraph.isEmpty() || this.assemblyGraph.activeStage() == null) {
            this.notifyOperator(initiator, "Grafo de montagem vazio ou inválido!", true);
            return false;
        }

        // Enforce Horizontal integration hangar launch lockout in Survival (Creative bypass allowed)
        if (this.platformType == PlatformType.HORIZONTAL) {
            boolean creativeBypass = !autonomous && initiator != null && initiator.isCreative();
            if (!creativeBypass) {
                String msg = "Hangar Horizontal bloqueia lançamento em Survival! Transporte o foguete com TEL Crawler até um Pad Vertical ou LandingPad.";
                this.lastLaunchAbortReason = msg;
                this.notifyOperator(initiator, msg, true);
                this.sync();
                return false;
            }
        }

        // Block launch during severe blackout/Cat IV disasters unless shielded by Safety Mk III
        if (PlanetaryDisasterManager.isLaunchBlockedByDisaster(serverLevel)
                && this.getOperationalUpgradeTier(PlatformUpgradeFamily.SAFETY) != PlatformUpgradeTier.MK3) {
            String msg = "Lançamento bloqueado por desastre planetário ativo (requer Segurança Mk III ou aguardar janela limpa)!";
            this.lastLaunchAbortReason = msg;
            this.notifyOperator(initiator, msg, true);
            this.sync();
            return false;
        }

        // Validate upgrade construction proximity interlock (Families 1-4 block T-0 while work is in progress)
        if (this.hasBlockingUpgradeConstruction()) {
            String msg = "Obra de upgrade em andamento na zona de proximidade bloqueia lançamento (T-0)!";
            this.lastLaunchAbortReason = msg;
            this.notifyOperator(initiator, msg, true);
            this.sync();
            return false;
        }

        // Validate pad mass limit M_max
        double wetMassKg = ModularFlightPhysics.computeTotalWetMassKg(this.assemblyGraph);
        double maxPadMassKg = RocketAssemblyGraphBuilder.maxMassKgForPad(this.platformSize);
        if (wetMassKg > maxPadMassKg) {
            String msg = String.format(Locale.ROOT, "PAD_OVERWEIGHT: %.1ft > limite %.1ft do pad!", wetMassKg / 1000.0, maxPadMassKg / 1000.0);
            this.lastLaunchAbortReason = msg;
            this.notifyOperator(initiator, msg, true);
            this.sync();
            return false;
        }

        RocketStageNode stage0 = this.assemblyGraph.activeStage();
        if (stage0.activeThrustKn() <= 0.0) {
            String msg = "Estágio 0 sem motores ativos!";
            this.lastLaunchAbortReason = msg;
            this.notifyOperator(initiator, msg, true);
            this.sync();
            return false;
        }

        boolean hasPropellant = stage0.totalCurrentFuelDroplets() > 0L
                || ModularFlightPhysics.resolvePropellant(stage0.propellantId()) == PropellantType.SOLID;
        if (!hasPropellant) {
            String msg = "Estágio 0 sem propelente carregado!";
            this.lastLaunchAbortReason = msg;
            this.notifyOperator(initiator, msg, true);
            this.sync();
            return false;
        }

        // Prevent unfueled liquid radial boosters from immediately detaching & exploding inside the launch tower at T+0.05s
        for (RadialBoosterGroup group : stage0.radialGroups()) {
            if (!group.decoupled() && !group.solidBooster() && group.fuelCapacityDroplets() > 0L && group.currentFuelDroplets() <= 0L) {
                String msg = "Boosters radiais sem propelente carregado! Abasteça antes de lançar.";
                this.lastLaunchAbortReason = msg;
                this.notifyOperator(initiator, msg, true);
                this.sync();
                return false;
            }
        }

        // Collect pilot + nearby crew inside the hangar/pad envelope (skipped for autonomous unmanned flights
        // and rockets with 0 crew seats such as Avionics Rings / Probe Cores)
        this.launchCrewUuids.clear();
        int maxSeats = this.assemblyGraph.crewSeats().size();
        if (!autonomous && maxSeats > 0) {
            if (initiator != null) {
                this.launchCrewUuids.add(initiator.getUUID());
            }
            AABB padVolume = this.computeAssembledRocketWorldBounds();
            if (padVolume != null) {
                AABB crewZone = padVolume.inflate(4.0, 2.0, 4.0);
                for (ServerPlayer nearby : serverLevel.getEntitiesOfClass(ServerPlayer.class, crewZone)) {
                    if (this.launchCrewUuids.size() >= maxSeats) {
                        break;
                    }
                    if (!this.launchCrewUuids.contains(nearby.getUUID()) && nearby.isAlive() && !nearby.isSpectator()) {
                        this.launchCrewUuids.add(nearby.getUUID());
                    }
                }
            }
        }

        this.autonomousLaunchPending = autonomous;
        this.autonomousOriginFrequency = autonomous ? originFrequency : 0;
        this.autonomousDestinationFrequency = autonomous ? destinationFrequency : 0;
        this.autonomousOriginControllerPos = (autonomous && controllerPos != null) ? controllerPos.immutable() : null;
        this.launchPhase = LaunchSequencePhase.PRE_FLIGHT_DELUGE;
        this.launchCountdownTicks = LAUNCH_COUNTDOWN_TOTAL_TICKS;
        this.lastLaunchAbortReason = "";
        this.launchClampCheckPassed = false;
        this.lastLaunchedEntity = null;

        // Vertical T-0 Water Deluge consumption (4-24 buckets by pad size); empty/low tank warns yellow but allows dry launch
        boolean wetDeluge = false;
        long delugeCost = this.getWaterDelugeCostDroplets();
        if (this.platformType == PlatformType.VERTICAL && delugeCost > 0L) {
            if (this.waterDelugeDroplets >= delugeCost) {
                this.waterDelugeDroplets -= delugeCost;
                wetDeluge = true;
            }
        }
        this.delugeActiveForCurrentLaunch = wetDeluge;

        BlockPos padCenter = this.getPadCenterPos();
        serverLevel.playSound(null, padCenter.above(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.2F, 0.85F);
        if (wetDeluge) {
            serverLevel.playSound(null, padCenter.above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.25F, 0.68F);
            serverLevel.playSound(null, padCenter.above(), SoundEvents.WEATHER_RAIN_ABOVE, SoundSource.BLOCKS, 1.1F, 0.9F);
            this.broadcastLaunchCrew(serverLevel,
                    Component.literal("[T-10.0s] Sequência iniciada! Ponte recolhida — Dilúvio de Água ativo ("
                            + PlatformUpgradeBonuses.delugeWaterCostBuckets(this.platformSize) + "B consumidos)!").withStyle(net.minecraft.ChatFormatting.AQUA));
        } else if (this.platformType == PlatformType.VERTICAL) {
            serverLevel.playSound(null, padCenter.above(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.1F, 0.75F);
            long availB = this.waterDelugeDroplets / FluidConstants.BUCKET;
            long reqB = PlatformUpgradeBonuses.delugeWaterCostBuckets(this.platformSize);
            String dryWarn = String.format(Locale.ROOT,
                    "[AVISO] Tanque de Dilúvio insuficiente (%d/%dB)! Lançamento SECO autorizado — motores sofrerão desgaste T-0 sem mitigação!",
                    availB, reqB);
            this.notifyOperator(initiator, dryWarn, false);
            this.broadcastLaunchCrew(serverLevel, Component.literal(dryWarn).withStyle(net.minecraft.ChatFormatting.YELLOW, net.minecraft.ChatFormatting.BOLD));
        } else {
            this.broadcastLaunchCrew(serverLevel,
                    Component.literal("[T-10.0s] Sequência iniciada em modo Criativo (Hangar Horizontal)!").withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        this.sync();
        return true;
    }

    /**
     * Executes a <b>Safe Pad Abort</b>: immediately cuts engines while Hold-Down Clamps stay locked,
     * preserving the rocket and all pad blocks 100% undamaged.
     */
    public boolean abortLaunchSequence(String reason) {
        if (this.launchPhase == LaunchSequencePhase.IDLE) {
            return false;
        }
        this.launchPhase = LaunchSequencePhase.IDLE;
        this.launchCountdownTicks = 0;
        this.launchClampCheckPassed = false;
        this.delugeActiveForCurrentLaunch = false;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.lastLaunchAbortReason = (reason != null && !reason.isBlank()) ? reason : "Safe Pad Abort";

        if (this.level instanceof ServerLevel serverLevel) {
            BlockPos padCenter = this.getPadCenterPos();
            serverLevel.playSound(null, padCenter.above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.3F, 0.6F);
            serverLevel.playSound(null, padCenter.above(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, 0.5F);
            this.broadcastLaunchCrew(serverLevel,
                    Component.literal("[SAFE PAD ABORT] " + this.lastLaunchAbortReason + " — Clamps travados, foguete intacto!")
                            .withStyle(net.minecraft.ChatFormatting.RED, net.minecraft.ChatFormatting.BOLD));
        }
        this.launchCrewUuids.clear();
        this.sync();
        return true;
    }

    /**
     * Adopts a modular rocket that touched down safely on this formed launchpad via
     * {@link RocketStateConverter#convertToStaticBlocks}, restoring exact per-stage fuel, energy &amp; oxygen.
     */
    public void adoptLandedModularRocket(
            List<BlockPos> masterPartPositions,
            RocketAssemblyGraph landedGraph,
            long remainingEnergyGj,
            long remainingOxygenDroplets
    ) {
        this.adoptLandedModularRocket(masterPartPositions, landedGraph, remainingEnergyGj, remainingOxygenDroplets, null);
    }

    /**
     * Adopts a modular rocket that touched down safely on this formed launchpad via
     * {@link RocketStateConverter#convertToStaticBlocks}, restoring exact per-stage fuel, energy,
     * oxygen, and cargo inventory.
     */
    public void adoptLandedModularRocket(
            List<BlockPos> masterPartPositions,
            RocketAssemblyGraph landedGraph,
            long remainingEnergyGj,
            long remainingOxygenDroplets,
            @Nullable NonNullList<ItemStack> landedCargo
    ) {
        if (this.level == null || this.level.isClientSide || !this.formed) {
            return;
        }
        this.assembledRocketParts.clear();
        for (BlockPos pos : masterPartPositions) {
            BlockPos immutable = pos.immutable();
            this.assembledRocketParts.add(immutable);
            if (this.level.getBlockEntity(immutable) instanceof ModularRocketPartBlockEntity partBe && !partBe.isRemoved()) {
                partBe.setAssembledTerminalPos(this.worldPosition);
            }
        }
        this.rocketAssembled = !this.assembledRocketParts.isEmpty();
        this.stageFuelDroplets.clear();
        this.boosterFuelDroplets.clear();
        this.stageOxidizerDroplets.clear();
        this.boosterOxidizerDroplets.clear();
        for (RocketStageNode stage : landedGraph.stages()) {
            if (!stage.decoupled()) {
                this.stageFuelDroplets.put(stage.stageIndex(), stage.currentFuelDroplets());
                this.stageOxidizerDroplets.put(stage.stageIndex(), stage.currentOxidizerDroplets());
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (!group.decoupled()) {
                        this.boosterFuelDroplets.put(group.groupId(), group.currentFuelDroplets());
                        this.boosterOxidizerDroplets.put(group.groupId(), group.currentOxidizerDroplets());
                    }
                }
            }
        }
        this.rocketEnergy = Math.max(0L, remainingEnergyGj);
        this.rocketOxygenDroplets = Math.max(0L, remainingOxygenDroplets);
        this.loadRocketCargoStacks(landedCargo);
        this.rebuildAssemblyGraph();
        this.sync();
    }

    public @NotNull SimpleContainer getRocketCargo() {
        return this.rocketCargo;
    }

    public @NotNull Storage<ItemVariant> getRocketCargoStorage() {
        return this.rocketCargoStorage;
    }

    public @NotNull NonNullList<ItemStack> copyRocketCargoStacks() {
        int size = this.rocketCargo.getContainerSize();
        NonNullList<ItemStack> copy = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < size; i++) {
            copy.set(i, this.rocketCargo.getItem(i).copy());
        }
        return copy;
    }

    public void loadRocketCargoStacks(@Nullable NonNullList<ItemStack> stacks) {
        this.rocketCargo.clearContent();
        if (stacks == null) {
            return;
        }
        int count = Math.min(stacks.size(), this.rocketCargo.getContainerSize());
        for (int i = 0; i < count; i++) {
            this.rocketCargo.setItem(i, stacks.get(i).copy());
        }
    }

    public boolean isRocketCargoEmpty() {
        for (int i = 0; i < this.rocketCargo.getContainerSize(); i++) {
            if (!this.rocketCargo.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public int getRocketCargoSlotCapacity() {
        if (!this.isRocketAssembled() || this.assemblyGraph.isEmpty()) {
            return 0;
        }
        return SpatialRocketCargoHelper.computeCargoSlots(this.assemblyGraph);
    }

    public int getRocketCargoRows() {
        return SpatialRocketCargoHelper.rowsForSlots(this.getRocketCargoSlotCapacity());
    }

    public boolean isRocketCargoFull() {
        return SpatialRocketCargoHelper.isCargoFull(this.rocketCargo, this.getRocketCargoSlotCapacity());
    }

    /**
     * Opens a dynamic read-only spatial inspection view of the parked rocket's cargo inventory.
     * Players can inspect every item and multi-slot vehicle crate footprint loaded into the rocket,
     * but cannot insert or extract items manually (loading/unloading must go through Cargo Loader / Unloader).
     */
    public void openReadOnlyRocketCargo(@NotNull ServerPlayer player) {
        if (!this.isRocketAssembled()) {
            return;
        }
        int activeSlots = this.getRocketCargoSlotCapacity();
        if (activeSlots <= 0) {
            player.displayClientMessage(
                    Component.literal("[CARGA] Este foguete não possui módulos de carga instalados!")
                            .withStyle(net.minecraft.ChatFormatting.YELLOW),
                    true
            );
            return;
        }
        player.openMenu(new ExtendedScreenHandlerFactory<RocketCargoMenu.OpeningData>() {
            @Override
            public RocketCargoMenu.OpeningData getScreenOpeningData(ServerPlayer serverPlayer) {
                return new RocketCargoMenu.OpeningData(true, activeSlots);
            }

            @Override
            public @NotNull Component getDisplayName() {
                return Component.literal("Carga do Foguete (Somente Leitura)");
            }

            @Override
            public @NotNull AbstractContainerMenu createMenu(int syncId, Inventory playerInv, Player menuPlayer) {
                return new RocketCargoMenu(
                        syncId,
                        playerInv,
                        HangarTerminalBlockEntity.this.rocketCargo,
                        true,
                        activeSlots,
                        checkPlayer -> !HangarTerminalBlockEntity.this.isRemoved()
                                && HangarTerminalBlockEntity.this.isRocketAssembled()
                                && checkPlayer.distanceToSqr(
                                        HangarTerminalBlockEntity.this.getPadCenterPos().getX() + 0.5,
                                        HangarTerminalBlockEntity.this.getPadCenterPos().getY() + 1.5,
                                        HangarTerminalBlockEntity.this.getPadCenterPos().getZ() + 0.5
                                ) <= 256.0
                );
            }
        });
    }

    private void tickLaunchSequence(Level level) {
        if (this.launchPhase == LaunchSequencePhase.IDLE) {
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!this.isRocketAssembled() || this.assemblyGraph.isEmpty()) {
            this.abortLaunchSequence("Estrutura do foguete alterada durante a contagem");
            return;
        }

        BlockPos padCenter = this.getPadCenterPos();
        double cx = padCenter.getX() + 0.5;
        double cy = padCenter.getY() + 1.0;
        double cz = padCenter.getZ() + 0.5;

        this.launchCountdownTicks = Math.max(0, this.launchCountdownTicks - 1);

        // Phase 1: T-10.00s .. T-3.01s -> Water Deluge steam plumes + acoustic suppression (or dry launch warning)
        if (this.launchPhase == LaunchSequencePhase.PRE_FLIGHT_DELUGE) {
            if ((this.launchCountdownTicks % 2) == 0) {
                double spread = Math.max(1.5, this.platformSize.padDeckWidth() * 0.35);
                if (this.delugeActiveForCurrentLaunch) {
                    serverLevel.sendParticles(ParticleTypes.CLOUD, cx, cy, cz, 12, spread, 0.45, spread, 0.10);
                    serverLevel.sendParticles(ParticleTypes.SPLASH, cx, cy + 0.3, cz, 8, spread * 0.85, 0.35, spread * 0.85, 0.12);
                    serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, cy + 0.25, cz, 5, spread, 0.30, spread, 0.05);
                } else {
                    serverLevel.sendParticles(ParticleTypes.SMOKE, cx, cy + 0.1, cz, 4, spread * 0.75, 0.20, spread * 0.75, 0.03);
                }
            }
            if ((this.launchCountdownTicks % 20) == 0 && this.launchCountdownTicks > THRUST_BUILDUP_START_TICKS) {
                int sec = this.launchCountdownTicks / 20;
                if (this.delugeActiveForCurrentLaunch) {
                    serverLevel.playSound(null, padCenter.above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.95F, 0.72F);
                    this.broadcastLaunchCrew(serverLevel,
                            Component.literal("[T-" + sec + "s] Dilúvio de Água ativo (supressão acústica)...").withStyle(net.minecraft.ChatFormatting.AQUA));
                } else {
                    serverLevel.playSound(null, padCenter.above(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7F, 0.85F);
                    this.broadcastLaunchCrew(serverLevel,
                            Component.literal("[T-" + sec + "s] ALERTA: Lançamento SECO (sem Dilúvio de Água)!").withStyle(net.minecraft.ChatFormatting.YELLOW));
                }
            }
            if (this.launchCountdownTicks <= THRUST_BUILDUP_START_TICKS) {
                this.launchPhase = LaunchSequencePhase.THRUST_BUILDUP;
                serverLevel.playSound(null, padCenter.above(), GCSounds.ROCKET_IGNITE, SoundSource.BLOCKS, 1.8F, 0.85F);
                this.broadcastLaunchCrew(serverLevel,
                        Component.literal("[T-3.0s] Ignição principal — Hold-Down Clamps travados (Thrust Buildup)!").withStyle(net.minecraft.ChatFormatting.GOLD));
                this.sync();
            } else if ((this.launchCountdownTicks % 5) == 0) {
                this.sync();
            }
            return;
        }

        // Phase 2: T-3.00s .. T-0.01s -> Thrust Buildup under Hold-Down Clamps + TWR/Weibull safety interlock
        if (this.launchPhase == LaunchSequencePhase.THRUST_BUILDUP) {
            double spread = Math.max(1.2, this.assemblyGraph.maxRadiusBlocks() * 0.75);
            java.util.UUID exemptUuid = this.launchCrewUuids.isEmpty() ? net.minecraft.Util.NIL_UUID : this.launchCrewUuids.get(0);
            serverLevel.sendParticles(new EntityParticleOption(GCParticleTypes.LAUNCH_FLAME, exemptUuid), cx, cy + 0.1, cz, 6, spread * 0.5, 0.15, spread * 0.5, 0.06);
            serverLevel.sendParticles(ParticleTypes.FLAME, cx, cy + 0.15, cz, 8, spread * 0.45, 0.15, spread * 0.45, 0.08);
            serverLevel.sendParticles(ParticleTypes.CLOUD, cx, cy + 0.2, cz, 10, spread * 1.4, 0.4, spread * 1.4, 0.12);

            if ((this.launchCountdownTicks % 20) == 0 && this.launchCountdownTicks > 0) {
                int sec = this.launchCountdownTicks / 20;
                this.broadcastLaunchCrew(serverLevel,
                        Component.literal("[T-" + sec + "s] Empuxo crescendo sob Hold-Down Clamps...").withStyle(net.minecraft.ChatFormatting.YELLOW));
            }

            // Safety interlock check under Hold-Down Clamps before release
            if (!this.launchClampCheckPassed && this.launchCountdownTicks <= HOLD_DOWN_CLAMP_CHECK_TICK) {
                if (!this.runHoldDownClampInterlock(serverLevel)) {
                    return; // Safe Pad Abort already triggered
                }
                this.launchClampCheckPassed = true;
            }

            if (this.launchCountdownTicks <= 0) {
                if (!this.launchClampCheckPassed && !this.runHoldDownClampInterlock(serverLevel)) {
                    return;
                }
                this.executeAtomicLiftoff(serverLevel);
            } else if ((this.launchCountdownTicks % 4) == 0) {
                this.sync();
            }
        }
    }

    /**
     * Runs the Hold-Down Clamp T-0 safety interlock:
     * <ol>
     *   <li>Verifies {@code TWR > 1.00} against origin {@link PlanetaryEnvironment#gravityG()}, warning on marginal TWR/Δv without blocking liftoff</li>
     *   <li>Rolls calibrated Weibull T-0 ignition check ({@code sigma = 1.20}) on Stage 0 engines &amp; tanks</li>
     * </ol>
     * On any failure, executes {@link #abortLaunchSequence} (Safe Pad Abort: engines cut, clamps stay locked,
     * rocket 100% undamaged).
     */
    private boolean runHoldDownClampInterlock(ServerLevel serverLevel) {
        if (this.hasBlockingUpgradeConstruction()) {
            this.abortLaunchSequence("Obra de upgrade na zona de proximidade ativa durante T-0");
            return false;
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(serverLevel);
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(serverLevel).getDifficulty();
        double atmTwr = ModularFlightPhysics.computeLiftoffTwr(this.assemblyGraph, env, difficulty);
        RocketStageNode stage0 = this.assemblyGraph.activeStage();
        long fueledStage0Droplets = stage0 != null ? stage0.totalCurrentFuelDroplets() : 0L;
        double nominalFueledTwr = (stage0 != null && fueledStage0Droplets > 0L && atmTwr > 0.0)
                ? dev.galacticraft.mod.content.rocket.physics.RocketFlightValidator.computeTwr(
                        stage0.activeThrustKn(),
                        ModularFlightPhysics.computeTotalWetMassKg(this.assemblyGraph),
                        env.gravityG())
                : atmTwr;
        double effectiveLiftoffTwr = Math.max(atmTwr, nominalFueledTwr);

        if (env.gravityG() > 0.001 && effectiveLiftoffTwr <= ModularFlightPhysics.MIN_LIFTOFF_TWR) {
            this.abortLaunchSequence(String.format(Locale.ROOT,
                    "TWR %.2f <= %.2f em %s (%.2fG)", effectiveLiftoffTwr, ModularFlightPhysics.MIN_LIFTOFF_TWR, env.displayName(), env.gravityG()));
            return false;
        }
        if (env.gravityG() > 0.001 && atmTwr < 1.25) {
            this.broadcastLaunchCrew(serverLevel, Component.literal(String.format(Locale.ROOT,
                    "[AVISO DE VOO] TWR marginal (%.2f atm / %.2f vácuo) em %s — decolagem autorizada, mas pode não atingir a órbita!",
                    atmTwr, effectiveLiftoffTwr, env.displayName()))
                    .withStyle(net.minecraft.ChatFormatting.YELLOW, net.minecraft.ChatFormatting.BOLD));
        }

        if (stage0 != null) {
            float weibullStressMult = PlatformUpgradeBonuses.weibullStressMultiplier(
                    this.getOperationalUpgradeTier(PlatformUpgradeFamily.MAINTENANCE)
            );
            float effectiveT0Stress = LaunchFailureEngine.STRESS_T0_IGNITION * weibullStressMult;
            for (var part : stage0.allActiveParts()) {
                RocketPartCategory cat = part.config().category();
                if (cat == RocketPartCategory.ENGINE || cat == RocketPartCategory.TANK) {
                    if (LaunchFailureEngine.rollFailure(part.integrity(), effectiveT0Stress, serverLevel.random)) {
                        this.abortLaunchSequence(String.format(Locale.ROOT,
                                "Falha Weibull T-0 em %s (Integridade %.0f%%)", part.config().modelId(), part.integrity().fraction() * 100.0));
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private void executeAtomicLiftoff(ServerLevel serverLevel) {
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        List<BlockPos> partSnapshot = new ArrayList<>(this.assembledRocketParts);
        List<java.util.UUID> crewSnapshot = new ArrayList<>(this.launchCrewUuids);
        RocketAssemblyGraph graphSnapshot = this.assemblyGraph;
        long energySnapshot = this.rocketEnergy;
        long oxygenSnapshot = this.rocketOxygenDroplets;
        NonNullList<ItemStack> cargoSnapshot = this.copyRocketCargoStacks();

        // Apply Vertical T-0 acoustic/thermal engine wear (mitigated by wet Water Deluge + Safety Mk I-III; 0% in Easy)
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(serverLevel).getDifficulty();
        PlatformUpgradeTier safetyTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.SAFETY);
        double t0EngineWear = PlatformUpgradeBonuses.computeEffectiveT0EngineWear(
                this.platformType,
                this.platformSize,
                difficulty,
                this.delugeActiveForCurrentLaunch,
                safetyTier
        );
        if (t0EngineWear > 0.0) {
            graphSnapshot = applyT0EngineWear(graphSnapshot, t0EngineWear);
        }

        float ascentFuelMult = PlatformUpgradeBonuses.ascentFuelMultiplier(
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)
        );
        float weibullStressMult = PlatformUpgradeBonuses.weibullStressMultiplier(
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.MAINTENANCE)
        );

        ModularRocketFlightEntity launched = RocketStateConverter.convertToFlightEntity(
                serverLevel,
                padCenter,
                facing,
                this.worldPosition,
                graphSnapshot,
                energySnapshot,
                oxygenSnapshot,
                partSnapshot,
                crewSnapshot,
                cargoSnapshot
        );
        if (launched == null) {
            this.abortLaunchSequence("Falha de spawn atômico (rollback intacto)");
            return;
        }
        launched.configureLaunchPadBonuses(ascentFuelMult, weibullStressMult);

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

        // Liftoff certified successful: clear terminal references without touching blocks (already cleared atomically)
        this.lastLaunchedEntity = launched;
        this.assembledRocketParts.clear();
        this.assemblyGraph = RocketAssemblyGraph.EMPTY;
        this.stageFuelDroplets.clear();
        this.stageFuelVariants.clear();
        this.boosterFuelDroplets.clear();
        this.boosterFuelVariants.clear();
        this.stageOxidizerDroplets.clear();
        this.stageOxidizerVariants.clear();
        this.boosterOxidizerDroplets.clear();
        this.boosterOxidizerVariants.clear();
        this.rocketAssembled = false;
        this.rocketFuelDroplets = 0L;
        this.rocketOxidizerDroplets = 0L;
        this.rocketEnergy = 0L;
        this.rocketOxygenDroplets = 0L;
        this.rocketCargo.clearContent();
        this.launchPhase = LaunchSequencePhase.IDLE;
        this.launchCountdownTicks = 0;
        this.launchClampCheckPassed = false;
        this.delugeActiveForCurrentLaunch = false;
        this.autonomousLaunchPending = false;
        this.autonomousOriginFrequency = 0;
        this.autonomousDestinationFrequency = 0;
        this.autonomousOriginControllerPos = null;
        this.launchCrewUuids.clear();
        this.rebuildFluidStorage();

        serverLevel.playSound(null, padCenter.above(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.5F, 0.7F);
        serverLevel.playSound(null, padCenter.above(), GCSounds.ROCKET_IGNITE, SoundSource.BLOCKS, 2.0F, 1.0F);
        this.sync();
    }

    private void notifyOperator(@Nullable ServerPlayer operator, String message, boolean error) {
        if (operator != null) {
            operator.displayClientMessage(
                    Component.literal("[LAUNCH] " + message)
                            .withStyle(error ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.AQUA),
                    true
            );
        }
    }

    private void broadcastLaunchCrew(ServerLevel serverLevel, Component message) {
        for (java.util.UUID uuid : this.launchCrewUuids) {
            if (serverLevel.getPlayerByUUID(uuid) instanceof ServerPlayer sp) {
                sp.displayClientMessage(message, true);
            }
        }
    }

    public long getStageFuelDroplets(int stageIndex) {
        return this.stageFuelDroplets.getOrDefault(stageIndex, 0L);
    }

    public FluidVariant getStageFuelVariant(int stageIndex) {
        return this.stageFuelVariants.getOrDefault(stageIndex, FluidVariant.of(GCFluids.FUEL));
    }

    public long getStageOxidizerDroplets(int stageIndex) {
        return this.stageOxidizerDroplets.getOrDefault(stageIndex, 0L);
    }

    public FluidVariant getStageOxidizerVariant(int stageIndex) {
        return this.stageOxidizerVariants.getOrDefault(stageIndex, FluidVariant.of(GCFluids.LIQUID_OXYGEN));
    }

    public long getBoosterFuelDroplets(String groupId) {
        return this.boosterFuelDroplets.getOrDefault(groupId, 0L);
    }

    public long getBoosterOxidizerDroplets(String groupId) {
        return this.boosterOxidizerDroplets.getOrDefault(groupId, 0L);
    }

    public FluidVariant getRocketFuelVariant() {
        return this.rocketFuelDroplets > 0L && !this.rocketFuelVariant.isBlank()
                ? this.rocketFuelVariant
                : FluidVariant.of(GCFluids.FUEL);
    }

    public void setRocketFuel(FluidVariant variant, long droplets) {
        long clamped = Math.max(0L, droplets);
        this.rocketFuelDroplets = clamped;
        if (variant != null && !variant.isBlank() && PropellantType.isRocketPropellantFluid(variant.getFluid())) {
            this.rocketFuelVariant = variant;
        }
        if (!this.assemblyGraph.isEmpty()) {
            long remaining = clamped;
            FluidVariant resolvedVar = this.rocketFuelVariant;
            // First try stages matching the propellant fluid chemistry
            for (RocketStageNode stage : this.assemblyGraph.stages()) {
                if (stage.decoupled() || stage.fuelCapacityDroplets() <= 0L) {
                    continue;
                }
                PropellantType stageProp = resolvePropellantById(stage.propellantId());
                if (resolvedVar.isBlank() || stageProp.acceptsFluid(resolvedVar.getFluid())) {
                    long put = Math.min(remaining, stage.fuelCapacityDroplets());
                    this.stageFuelDroplets.put(stage.stageIndex(), put);
                    if (put > 0L && !resolvedVar.isBlank()) {
                        this.stageFuelVariants.put(stage.stageIndex(), resolvedVar);
                    }
                    remaining -= put;
                }
            }
            // Fallback: distribute any remaining droplets into Stage 0..N (preserves tests loading cryo fluid into generic tank)
            if (remaining > 0L) {
                for (RocketStageNode stage : this.assemblyGraph.stages()) {
                    if (stage.decoupled() || stage.fuelCapacityDroplets() <= 0L) {
                        continue;
                    }
                    long cur = this.stageFuelDroplets.getOrDefault(stage.stageIndex(), 0L);
                    long space = Math.max(0L, stage.fuelCapacityDroplets() - cur);
                    long put = Math.min(remaining, space);
                    if (put > 0L) {
                        this.stageFuelDroplets.put(stage.stageIndex(), cur + put);
                        if (!resolvedVar.isBlank()) {
                            this.stageFuelVariants.put(stage.stageIndex(), resolvedVar);
                        }
                        remaining -= put;
                    }
                }
            }
            if (remaining > 0L) {
                for (RocketStageNode stage : this.assemblyGraph.stages()) {
                    for (RadialBoosterGroup group : stage.radialGroups()) {
                        if (group.decoupled() || group.solidBooster() || group.fuelCapacityDroplets() <= 0L) {
                            continue;
                        }
                        long put = Math.min(remaining, group.fuelCapacityDroplets());
                        this.boosterFuelDroplets.put(group.groupId(), put);
                        if (put > 0L && !resolvedVar.isBlank()) {
                            this.boosterFuelVariants.put(group.groupId(), resolvedVar);
                        }
                        remaining -= put;
                    }
                }
            }
            this.recomputeAggregateFuelAndGraph();
        }
        this.sync();
    }

    public void setRocketEnergy(long energy) {
        this.rocketEnergy = Math.max(0L, energy);
        this.sync();
    }

    public long getRocketEnergy() {
        return this.rocketEnergy;
    }

    public long getRocketOxygenDroplets() {
        return this.rocketOxygenDroplets;
    }

    @Override
    public long getRocketOxidizerDroplets() {
        return this.rocketOxidizerDroplets;
    }

    @Override
    public long getRocketOxidizerCapacityDroplets() {
        return this.assemblyGraph.totalOxidizerCapacityDroplets();
    }

    public @Nullable EnergyStorage getRocketEnergyStorage() {
        return this.isRocketAssembled() ? this.rocketEnergyStorage : null;
    }

    public @Nullable EnergyStorage getPlatformOrRocketEnergyStorage() {
        return this.formed ? this.platformEnergyStorage : null;
    }

    public @Nullable Storage<FluidVariant> getRocketFluidStorage() {
        return this.isRocketAssembled() ? this.rocketCombinedFluidStorage : null;
    }

    public @Nullable Storage<FluidVariant> getPlatformPropellantFluidStorage() {
        return this.formed ? this.rocketCombinedFluidStorage : null;
    }

    public @Nullable Storage<FluidVariant> getWaterDelugeStorage() {
        return this.formed ? this.waterDelugeStorage : null;
    }

    public long getWaterDelugeDroplets() {
        return this.waterDelugeDroplets;
    }

    public long getWaterDelugeCapacityDroplets() {
        return (long) this.platformSize.waterDelugeTankBuckets() * FluidConstants.BUCKET;
    }

    public void setWaterDelugeDroplets(long droplets) {
        this.waterDelugeDroplets = Math.clamp(droplets, 0L, this.getWaterDelugeCapacityDroplets());
        this.sync();
    }

    public long getPlatformEnergy() {
        return this.platformEnergy;
    }

    public EnergyStorage getPlatformEnergyStorage() {
        return this.platformEnergyStorage;
    }

    public long getPlatformEnergyCapacity() {
        return PlatformUpgradeBonuses.powerBufferCapacityGj(
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.POWER_LOGISTICS)
        );
    }

    public long getWaterDelugeCostDroplets() {
        return PlatformUpgradeBonuses.delugeWaterCostDroplets(this.platformSize);
    }

    public boolean hasSufficientDelugeWater() {
        return this.waterDelugeDroplets >= this.getWaterDelugeCostDroplets();
    }

    public boolean isDelugeActiveForCurrentLaunch() {
        return this.delugeActiveForCurrentLaunch;
    }

    @Override
    public int getFuelTransferMultiplier() {
        return PlatformUpgradeBonuses.fuelFlowMultiplier(
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.PROPELLANT)
        );
    }

    @Override
    public int getCargoTransferMultiplier() {
        return PlatformUpgradeBonuses.cargoTransferMultiplier(
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.POWER_LOGISTICS)
        );
    }

    public double getTelemetryLinkRangeBlocks() {
        return PlatformUpgradeBonuses.telemetryLinkRangeBlocks(
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)
        );
    }

    public boolean hasDimensionalTelemetryLink() {
        PlatformUpgradeTier tier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY);
        return tier == PlatformUpgradeTier.MK2 || tier == PlatformUpgradeTier.MK3;
    }

    public boolean hasInterplanetaryTelemetryLink() {
        return this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY) == PlatformUpgradeTier.MK3;
    }

    public String getTelemetryForecastSummary() {
        return this.telemetryForecastSummary;
    }

    public int getTelemetryForecastCategory() {
        return this.telemetryForecastCategory;
    }

    public int getDefenseInterceptCount() {
        return this.defenseInterceptCount;
    }

    public double getPlatformDefenseRadius() {
        return Math.max(16.0, this.platformSize.padDeckWidth() + 12.0);
    }

    /**
     * Attempts to intercept a planetary disaster impact within this platform's defense envelope using
     * operational {@code SAFETY Mk II} (Cat III lightning rod) or {@code SAFETY Mk III} (Cat IV meteor deflector).
     */
    public boolean tryInterceptDisasterImpact(ServerLevel serverLevel, BlockPos impactPos, String impactKind) {
        if (!this.formed || this.tearingDown || this.isRemoved()) {
            return false;
        }
        PlatformUpgradeTier safetyTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.SAFETY);
        if (safetyTier == null) {
            return false;
        }

        BlockPos center = this.getPadCenterPos();
        if ("lightning".equals(impactKind)) {
            if (!PlatformUpgradeBonuses.hasLightningRod(safetyTier)) {
                return false;
            }
            this.defenseInterceptCount++;
            long treCap = this.getPlatformEnergyCapacity();
            if (treCap > 0L && this.platformEnergy < treCap) {
                this.platformEnergy = Math.min(treCap, this.platformEnergy + PlatformUpgradeBonuses.LIGHTNING_HARVEST_ENERGY);
            }
            double rodX = center.getX() + 0.5;
            double rodY = center.getY() + Math.max(6.0, this.platformSize.padDeckWidth() * 1.4);
            double rodZ = center.getZ() + 0.5;
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, rodX, rodY, rodZ, 18, 0.8, 1.2, 0.8, 0.18);
            serverLevel.playSound(null, center.above(4), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 1.1F, 1.45F);
            this.sync();
            return true;
        }

        if ("meteor".equals(impactKind) || "debris".equals(impactKind) || "volcanic_ejecta".equals(impactKind)) {
            if (!PlatformUpgradeBonuses.hasMeteorDeflector(safetyTier)) {
                return false;
            }
            boolean powered = false;
            if (this.platformEnergy >= PlatformUpgradeBonuses.METEOR_INTERCEPT_ENERGY_COST) {
                this.platformEnergy -= PlatformUpgradeBonuses.METEOR_INTERCEPT_ENERGY_COST;
                powered = true;
            } else if (this.rocketEnergy >= PlatformUpgradeBonuses.METEOR_INTERCEPT_ENERGY_COST) {
                this.rocketEnergy -= PlatformUpgradeBonuses.METEOR_INTERCEPT_ENERGY_COST;
                powered = true;
            } else {
                long now = serverLevel.getGameTime();
                if (now - this.lastUnpoweredDeflectorTick < PlatformUpgradeBonuses.UNPOWERED_METEOR_DEFLECTOR_COOLDOWN_TICKS) {
                    return false;
                }
                this.lastUnpoweredDeflectorTick = now;
            }
            this.defenseInterceptCount++;
            double sx = center.getX() + 0.5;
            double sy = center.getY() + Math.max(8.0, this.platformSize.padDeckWidth() * 1.6);
            double sz = center.getZ() + 0.5;
            DisasterEventVfxPayload vfx = new DisasterEventVfxPayload(
                    DisasterEventVfxPayload.KIND_DEFLECTOR_BEAM,
                    sx, sy, sz,
                    impactPos.getX() + 0.5, impactPos.getY() + 1.5, impactPos.getZ() + 0.5,
                    powered ? 1.0F : 0.75F
            );
            for (ServerPlayer player : PlayerLookup.around(serverLevel, center, 192.0D)) {
                ServerPlayNetworking.send(player, vfx);
            }
            serverLevel.playSound(null, center.above(6), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4F, 1.6F);
            this.sync();
            return true;
        }
        return false;
    }

    /**
     * Computes a Non-Destructive Testing (NDT) Weibull reliability report for the assembled rocket
     * whenever an operational {@code MAINTENANCE Mk I-III} upgrade is installed.
     */
    public PlatformUpgradeBonuses.NdtWeibullReport computeNdtWeibullReport() {
        PlatformUpgradeTier maintTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.MAINTENANCE);
        if (maintTier == null || !this.isRocketAssembled() || this.level == null) {
            return PlatformUpgradeBonuses.NdtWeibullReport.UNAVAILABLE;
        }
        List<ModularRocketPartBlockEntity> parts = this.collectPadPartEntities();
        if (parts.isEmpty()) {
            return PlatformUpgradeBonuses.NdtWeibullReport.UNAVAILABLE;
        }
        float stressMult = PlatformUpgradeBonuses.weibullStressMultiplier(maintTier);
        double minFraction = 1.0;
        String weakestModel = "";
        double survT0 = 1.0;
        double survMaxQ = 1.0;
        double survVac = 1.0;

        for (ModularRocketPartBlockEntity part : parts) {
            PartIntegrity integrity = part.getIntegrity();
            double frac = integrity.fraction();
            if (frac <= minFraction) {
                minFraction = frac;
                weakestModel = part.getConfig().modelId();
            }
            RocketPartCategory cat = part.getConfig().category();
            if (cat == RocketPartCategory.ENGINE || cat == RocketPartCategory.TANK) {
                survT0 *= (1.0 - LaunchFailureEngine.calculateFailureProbability((float) frac, LaunchFailureEngine.STRESS_T0_IGNITION * stressMult));
                survMaxQ *= (1.0 - LaunchFailureEngine.calculateFailureProbability((float) frac, LaunchFailureEngine.STRESS_MAX_Q * stressMult));
            }
            if (cat == RocketPartCategory.COMMAND) {
                survVac *= (1.0 - LaunchFailureEngine.calculateFailureProbability((float) frac, LaunchFailureEngine.STRESS_VACUUM_TRANSITION * stressMult));
            }
        }
        return new PlatformUpgradeBonuses.NdtWeibullReport(
                true,
                parts.size(),
                minFraction * 100.0,
                weakestModel,
                (1.0 - survT0) * 100.0,
                (1.0 - survMaxQ) * 100.0,
                (1.0 - survVac) * 100.0,
                stressMult,
                PlatformUpgradeBonuses.repairCeilingFraction(maintTier) * 100.0,
                PlatformUpgradeBonuses.repairRatePerSecond(this.platformType, maintTier),
                PlatformUpgradeBonuses.supportsInPlaceEngineSwap(maintTier)
        );
    }

    /**
     * Swaps a damaged engine in-place on the pad without disassembling the rocket (unlocked by
     * operational {@code MAINTENANCE Mk II+}). If {@code targetEnginePos} is {@code null}, selects the
     * most-worn mounted engine whose configuration matches {@code replacementStack}.
     */
    public boolean trySwapDamagedEngineOnPad(
            @Nullable ServerPlayer player,
            @Nullable BlockPos targetEnginePos,
            ItemStack replacementStack
    ) {
        if (this.level == null || this.level.isClientSide || !this.formed || !this.isRocketAssembled()
                || this.isLaunchSequenceActive() || this.isAssemblyInProgress()
                || replacementStack == null || replacementStack.isEmpty()
                || !(replacementStack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
            return false;
        }
        PlatformUpgradeTier maintTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.MAINTENANCE);
        if (!PlatformUpgradeBonuses.supportsInPlaceEngineSwap(maintTier)) {
            return false;
        }
        RocketPartConfig replacementCfg = partItem.getConfig(replacementStack);
        if (replacementCfg.category() != RocketPartCategory.ENGINE) {
            return false;
        }

        ModularRocketPartBlockEntity targetBe = null;
        if (targetEnginePos != null && this.assembledRocketParts.contains(targetEnginePos)
                && this.level.isLoaded(targetEnginePos)
                && this.level.getBlockEntity(targetEnginePos) instanceof ModularRocketPartBlockEntity be
                && !be.isRemoved()
                && be.getConfig().category() == RocketPartCategory.ENGINE) {
            targetBe = be;
        } else {
            double lowest = Double.POSITIVE_INFINITY;
            for (ModularRocketPartBlockEntity candidate : this.collectPadPartEntities()) {
                if (candidate.getConfig().category() != RocketPartCategory.ENGINE) {
                    continue;
                }
                if (candidate.getConfig().diameter() != replacementCfg.diameter()
                        || candidate.getConfig().heightBlocks() != replacementCfg.heightBlocks()) {
                    continue;
                }
                double frac = candidate.getIntegrity().fraction();
                if (frac < lowest) {
                    lowest = frac;
                    targetBe = candidate;
                }
            }
        }
        if (targetBe == null
                || targetBe.getConfig().diameter() != replacementCfg.diameter()
                || targetBe.getConfig().heightBlocks() != replacementCfg.heightBlocks()) {
            return false;
        }

        ItemStack oldEngineRefund = targetBe.createConfiguredStack();
        PartIntegrity nextIntegrity = PlatformUpgradeBonuses.applyBuildQualityBonus(
                replacementStack.get(GCDataComponents.PART_INTEGRITY),
                this.platformType,
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.ASSEMBLY)
        );
        RocketPartComposition nextComp = replacementStack.get(GCDataComponents.ROCKET_PART_COMPOSITION);
        RocketPartStats nextStats = RocketPartCostCalculator.calculate(replacementCfg, nextComp).stats();
        targetBe.initializePart(replacementCfg, nextStats, nextIntegrity, nextComp, targetBe.getFacing(), targetBe.isHorizontal());

        if (player == null || !player.isCreative()) {
            replacementStack.shrink(1);
            if (!oldEngineRefund.isEmpty()) {
                if (player != null) {
                    if (!player.getInventory().add(oldEngineRefund)) {
                        player.drop(oldEngineRefund, false);
                    }
                } else {
                    Block.popResource(this.level, this.worldPosition.above(), oldEngineRefund);
                }
            }
        }

        this.rebuildAssemblyGraph();
        if (this.level instanceof ServerLevel serverLevel) {
            BlockPos ep = targetBe.getBlockPos();
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, ep.getX() + 0.5, ep.getY() + 0.5, ep.getZ() + 0.5, 14, 0.45, 0.35, 0.45, 0.08);
            serverLevel.playSound(null, ep, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8F, 1.25F);
        }
        this.sync();
        return true;
    }

    private static RocketAssemblyGraph applyT0EngineWear(RocketAssemblyGraph graph, double wearPoints) {
        if (graph.isEmpty() || wearPoints <= 0.0) {
            return graph;
        }
        RocketStageNode stage0 = graph.activeStage();
        if (stage0 == null) {
            return graph;
        }
        boolean anyChanged = false;
        List<MountedPartNode> updatedCore = new ArrayList<>(stage0.coreParts().size());
        for (MountedPartNode part : stage0.coreParts()) {
            if (part.config().category() == RocketPartCategory.ENGINE) {
                PartIntegrity worn = part.integrity().damage(wearPoints);
                updatedCore.add(new MountedPartNode(
                        part.relativePos(), part.config(), part.stats(), worn,
                        part.composition(), part.stageIndex(), part.radialAttachment()
                ));
                anyChanged = true;
            } else {
                updatedCore.add(part);
            }
        }
        List<RadialBoosterGroup> updatedRadials = new ArrayList<>(stage0.radialGroups().size());
        for (RadialBoosterGroup group : stage0.radialGroups()) {
            if (group.decoupled()) {
                updatedRadials.add(group);
                continue;
            }
            List<MountedPartNode> updatedGroupParts = new ArrayList<>(group.parts().size());
            boolean groupChanged = false;
            for (MountedPartNode part : group.parts()) {
                if (part.config().category() == RocketPartCategory.ENGINE) {
                    PartIntegrity worn = part.integrity().damage(wearPoints);
                    updatedGroupParts.add(new MountedPartNode(
                            part.relativePos(), part.config(), part.stats(), worn,
                            part.composition(), part.stageIndex(), part.radialAttachment()
                    ));
                    groupChanged = true;
                    anyChanged = true;
                } else {
                    updatedGroupParts.add(part);
                }
            }
            if (groupChanged) {
                updatedRadials.add(new RadialBoosterGroup(
                        group.groupId(), group.symmetry(), group.crossfeedMode(),
                        group.solidBooster(), group.drainPriorityLayer(), group.radialOffsetBlocks(),
                        group.propellantId(), group.fuelCapacityDroplets(), group.currentFuelDroplets(),
                        updatedGroupParts, group.decoupled()
                ));
            } else {
                updatedRadials.add(group);
            }
        }
        if (!anyChanged) {
            return graph;
        }
        RocketStageNode updatedStage = new RocketStageNode(
                stage0.stageIndex(),
                stage0.decouplerRelativePos(),
                stage0.hotStaging(),
                stage0.propellantId(),
                stage0.fuelCapacityDroplets(),
                stage0.currentFuelDroplets(),
                updatedCore,
                updatedRadials,
                stage0.decoupled()
        );
        return graph.withUpdatedStage(updatedStage);
    }

    /**
     * Computes a single unified world-space bounding box enclosing all parts of the rocket
     * currently assembled on this launch platform, or {@code null} if no unified rocket exists.
     */
    public @Nullable AABB computeAssembledRocketWorldBounds() {
        if (this.level == null || !this.isRocketAssembled()) {
            return null;
        }
        AABB combined = null;
        for (BlockPos partPos : this.assembledRocketParts) {
            if (!this.level.isLoaded(partPos)) {
                continue;
            }
            if (this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe && !partBe.isRemoved()) {
                AABB partBounds = FootprintMode.computeBoundsAABB(partBe.getConfig())
                        .move(partPos.getX(), partPos.getY(), partPos.getZ());
                combined = combined == null ? partBounds : combined.minmax(partBounds);
            }
        }
        return combined;
    }

    /**
     * Atomically tears down the entire unified rocket assembled on this platform when any part or
     * proxy voxel is broken or exploded. Drops every configured part item when {@code dropItems} is true.
     */
    public void tearDownAssembledRocket(Level level, @Nullable BlockPos brokenPos, @Nullable Player player, boolean dropItems) {
        if (level == null || level.isClientSide || this.tearingDownRocket) {
            return;
        }
        this.tearingDownRocket = true;
        try {
            List<BlockPos> targets = new ArrayList<>(this.assembledRocketParts);
            this.assembledRocketParts.clear();
            this.assemblyGraph = RocketAssemblyGraph.EMPTY;
            this.stageFuelDroplets.clear();
            this.stageFuelVariants.clear();
            this.boosterFuelDroplets.clear();
            this.boosterFuelVariants.clear();
            this.rebuildFluidStorage();
            this.rocketAssembled = false;
            this.rocketFuelDroplets = 0L;
            this.rocketEnergy = 0L;
            this.rocketOxygenDroplets = 0L;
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
            this.sync();
        } finally {
            this.tearingDownRocket = false;
        }
    }

    /**
     * Safely detaches all unified rocket part links without destroying the physical parts on the pad
     * (used when the platform itself is disassembled).
     */
    private void unbindAssembledRocket() {
        if (this.level != null && !this.level.isClientSide) {
            for (BlockPos partPos : this.assembledRocketParts) {
                if (this.level.isLoaded(partPos)
                        && this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                        && !partBe.isRemoved()) {
                    partBe.setAssembledTerminalPos(null);
                }
            }
        }
        this.assembledRocketParts.clear();
        this.assemblyGraph = RocketAssemblyGraph.EMPTY;
        this.stageFuelDroplets.clear();
        this.stageFuelVariants.clear();
        this.boosterFuelDroplets.clear();
        this.boosterFuelVariants.clear();
        this.rebuildFluidStorage();
        this.rocketAssembled = false;
        this.rocketFuelDroplets = 0L;
        this.rocketEnergy = 0L;
        this.rocketOxygenDroplets = 0L;
    }

    /**
     * Creative-mode helper that fills fuel, electrical energy, and oxygen reserves on the unified
     * assembled rocket to 100% capacity, or drains them to 0 if already completely full.
     */
    public boolean creativeToggleFillRocket() {
        if (this.level == null || this.level.isClientSide || !this.isRocketAssembled()) {
            return false;
        }
        if (this.assemblyGraph.isEmpty()) {
            this.rebuildAssemblyGraph();
        }
        RocketPadSummary summary = this.scanRocketOnPad();
        long fuelCap = summary.totalFuelDroplets();
        long energyCap = summary.energyCapacity();
        long oxygenCap = summary.oxygenCapacityDroplets();
        if (fuelCap <= 0L && energyCap <= 0L && oxygenCap <= 0L) {
            return false;
        }
        long oxCap = this.assemblyGraph.totalOxidizerCapacityDroplets();
        boolean alreadyFull = (fuelCap <= 0L || this.rocketFuelDroplets >= fuelCap)
                && (oxCap <= 0L || this.rocketOxidizerDroplets >= oxCap)
                && (energyCap <= 0L || this.rocketEnergy >= energyCap)
                && (oxygenCap <= 0L || this.rocketOxygenDroplets >= oxygenCap);
        if (alreadyFull) {
            this.stageFuelDroplets.clear();
            this.boosterFuelDroplets.clear();
            this.stageOxidizerDroplets.clear();
            this.boosterOxidizerDroplets.clear();
            this.rocketFuelDroplets = 0L;
            this.rocketOxidizerDroplets = 0L;
            this.rocketEnergy = 0L;
            this.rocketOxygenDroplets = 0L;
        } else {
            for (RocketStageNode stage : this.assemblyGraph.stages()) {
                PropellantType sProp = resolvePropellantById(stage.propellantId());
                if (!stage.decoupled() && stage.fuelCapacityDroplets() > 0L) {
                    this.stageFuelDroplets.put(stage.stageIndex(), stage.fuelCapacityDroplets());
                    this.stageFuelVariants.put(stage.stageIndex(), defaultFluidForPropellant(sProp));
                }
                if (!stage.decoupled() && stage.oxidizerCapacityDroplets() > 0L) {
                    this.stageOxidizerDroplets.put(stage.stageIndex(), stage.oxidizerCapacityDroplets());
                    this.stageOxidizerVariants.put(stage.stageIndex(), defaultOxidizerForPropellant(sProp));
                }
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    PropellantType gProp = resolvePropellantById(group.propellantId());
                    if (!group.decoupled() && group.fuelCapacityDroplets() > 0L) {
                        this.boosterFuelDroplets.put(group.groupId(), group.fuelCapacityDroplets());
                        this.boosterFuelVariants.put(group.groupId(), defaultFluidForPropellant(gProp));
                    }
                    if (!group.decoupled() && group.oxidizerCapacityDroplets() > 0L) {
                        this.boosterOxidizerDroplets.put(group.groupId(), group.oxidizerCapacityDroplets());
                        this.boosterOxidizerVariants.put(group.groupId(), defaultOxidizerForPropellant(gProp));
                    }
                }
            }
            this.rocketFuelDroplets = fuelCap;
            this.rocketOxidizerDroplets = oxCap;
            this.rocketEnergy = energyCap;
            this.rocketOxygenDroplets = oxygenCap;
        }
        this.recomputeAggregateFuelAndGraph();
        this.level.playSound(
                null,
                this.getPadCenterPos().above(),
                alreadyFull ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL,
                SoundSource.BLOCKS,
                0.8F,
                1.1F
        );
        this.sync();
        return true;
    }

    private GCModDifficulty resolveDifficulty() {
        if (this.level instanceof ServerLevel serverLevel) {
            return DifficultyProfileSavedData.get(serverLevel).getDifficulty();
        }
        return GCModDifficulty.NORMAL;
    }

    /**
     * Returns the selected fueling target stage index ({@code -1} = automatic multi-stage fueling,
     * {@code >= 0} = route incoming propellants strictly to that stage and its radial boosters).
     */
    public int getTargetFuelStageIndex() {
        return this.targetFuelStageIndex;
    }

    public void setTargetFuelStageIndex(int stageIndex) {
        int clamped = stageIndex < 0 ? -1 : stageIndex;
        if (this.targetFuelStageIndex != clamped) {
            this.targetFuelStageIndex = clamped;
            this.setChanged();
            this.sync();
        }
    }

    public boolean isSubcooling2KEnabled() {
        return this.subcooling2KEnabled;
    }

    public void setSubcooling2KEnabled(boolean enabled) {
        if (this.subcooling2KEnabled != enabled) {
            this.subcooling2KEnabled = enabled;
            this.setChanged();
            this.sync();
        }
    }

    public void toggleSubcooling2K() {
        this.setSubcooling2KEnabled(!this.subcooling2KEnabled);
    }

    /**
     * Survival 1-click multi-fluid auto-fueling: pulls compatible fuel and oxidizer from all
     * nearby {@link dev.galacticraft.mod.content.block.entity.machine.FuelLoaderBlockEntity}
     * towers around the pad perimeter into the docked rocket using atomic Transfer API transactions.
     *
     * @return total droplets transferred across all lines and stages
     */
    public long autoFuelFromAdjacentLoaders() {
        if (this.level == null || this.level.isClientSide || !this.formed || !this.isRocketAssembled()
                || this.isLaunchSequenceActive()) {
            return 0L;
        }
        Storage<FluidVariant> rocketStorage = this.getRocketFluidStorage();
        if (rocketStorage == null) {
            return 0L;
        }
        BlockPos padCenter = this.getPadCenterPos();
        int searchRadius = Math.max(4, (this.platformSize.padDeckWidth() / 2) + 6);
        long totalMoved = 0L;
        Set<BlockPos> visitedLoaders = new HashSet<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos[] origins = new BlockPos[] {padCenter, this.worldPosition};
        int[] radii = new int[] {searchRadius, 4};
        for (int o = 0; o < origins.length; o++) {
            BlockPos origin = origins[o];
            int r = radii[o];
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int dy = -1; dy <= 2; dy++) {
                        cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        if (!this.level.isLoaded(cursor)) {
                            continue;
                        }
                        if (!(this.level.getBlockEntity(cursor) instanceof dev.galacticraft.mod.content.block.entity.machine.FuelLoaderBlockEntity loader)) {
                            continue;
                        }
                        if (!visitedLoaders.add(cursor.immutable())) {
                            continue;
                        }
                        for (int tankIdx = 0; tankIdx < loader.fluidStorage().size(); tankIdx++) {
                            var tank = loader.fluidStorage().slot(tankIdx);
                            if (tank.isEmpty() || tank.getResource() == null) {
                                continue;
                            }
                            FluidVariant variant = FluidVariant.of(
                                    tank.getResource(),
                                    java.util.Objects.requireNonNullElse(tank.getComponents(), net.minecraft.core.component.DataComponentPatch.EMPTY)
                            );
                            long available = tank.getAmount();
                            if (available <= 0L) {
                                continue;
                            }
                            try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction tx =
                                         net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                                long inserted = rocketStorage.insert(variant, available, tx);
                                if (inserted > 0L && inserted <= tank.getAmount()) {
                                    tx.commit();
                                    tank.extract(inserted);
                                    totalMoved += inserted;
                                    loader.setChanged();
                                }
                            }
                        }
                    }
                }
            }
        }
        if (totalMoved > 0L) {
            this.level.playSound(null, padCenter.above(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.85F, 1.15F);
            this.sync();
        }
        return totalMoved;
    }

    public BlockPos getPadCenterOffset() {
        return this.padCenterOffset;
    }

    public BlockPos getPadCenterPos() {
        return this.worldPosition.offset(this.padCenterOffset);
    }

    public Direction getFacing() {
        BlockState state = this.getBlockState();
        if (state.hasProperty(HangarTerminalBlock.FACING)) {
            return state.getValue(HangarTerminalBlock.FACING);
        }
        return Direction.NORTH;
    }

    public int getDetectedPadSpan() {
        return this.detectedPadSpan;
    }

    public int getInstalledUpgradeMask() {
        return this.installedUpgradeMask;
    }

    public List<BlockPos> getActiveSockets() {
        return Collections.unmodifiableList(this.activeSockets);
    }

    public int getUpgradeSlotCount() {
        return this.upgradeSlots.size();
    }

    public @Nullable PlatformUpgradeSlotState getUpgradeSlot(int socketIndex) {
        if (socketIndex < 0 || socketIndex >= this.upgradeSlots.size()) {
            return null;
        }
        return this.upgradeSlots.get(socketIndex);
    }

    public int findSocketIndex(BlockPos socketWorldPos) {
        for (int i = 0; i < this.activeSockets.size(); i++) {
            if (this.activeSockets.get(i).equals(socketWorldPos)) {
                return i;
            }
        }
        return -1;
    }

    public @Nullable PlatformUpgradeTier getOperationalUpgradeTier(PlatformUpgradeFamily family) {
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot.isOperational() && slot.family() == family) {
                return slot.tier();
            }
        }
        return null;
    }

    public boolean hasOperationalUpgrade(PlatformUpgradeFamily family) {
        return this.getOperationalUpgradeTier(family) != null;
    }

    public boolean hasBlockingUpgradeConstruction() {
        for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
            if (slot.isWorkInProgress() && slot.family() != null && slot.family().blocksLaunchDuringWork()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAnyPropellantLoaded() {
        if (this.rocketFuelDroplets > 0L || this.rocketOxygenDroplets > 0L) {
            return true;
        }
        for (long amt : this.stageFuelDroplets.values()) {
            if (amt > 0L) {
                return true;
            }
        }
        for (long amt : this.boosterFuelDroplets.values()) {
            if (amt > 0L) {
                return true;
            }
        }
        return false;
    }

    public @Nullable String getUpgradeModificationBlockReason() {
        if (!this.formed || this.tearingDown) {
            return "Plataforma não formada.";
        }
        if (this.hasAnyPropellantLoaded()) {
            return "Desabasteça o foguete antes de modificar upgrades (propelente > 0).";
        }
        if (this.isLaunchSequenceActive()) {
            return "Não é possível modificar upgrades durante a contagem T-10s.";
        }
        if (this.isAssemblyInProgress()) {
            return "Não é possível modificar upgrades durante a montagem ativa do foguete.";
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
            this.notifyUpgradeOperator(player, "Todos os slots internos de upgrade estão ocupados.", true);
            return false;
        }
        return this.tryInstallUpgrade(targetSlot, stack, player);
    }

    public boolean tryInstallUpgrade(int socketIndex, ItemStack stack, @Nullable ServerPlayer player) {
        if (this.level == null || this.level.isClientSide || stack.isEmpty() || !(stack.getItem() instanceof PlatformUpgradeItem upgradeItem)) {
            return false;
        }
        this.ensureUpgradeSlotListSize();
        if (socketIndex < 0 || socketIndex >= this.upgradeSlots.size()) {
            return false;
        }
        String blockReason = this.getUpgradeModificationBlockReason();
        if (blockReason != null) {
            this.notifyUpgradeOperator(player, blockReason, true);
            return false;
        }
        PlatformUpgradeSlotState slot = this.upgradeSlots.get(socketIndex);
        if (!slot.isEmpty()) {
            this.notifyUpgradeOperator(player, "Socket #" + (socketIndex + 1) + " já está ocupado.", true);
            return false;
        }
        PlatformUpgradeFamily family = upgradeItem.getFamily();
        PlatformUpgradeTier tier = upgradeItem.getTier();
        if (!tier.isAllowedOn(this.platformSize)) {
            PlatformUpgradeTier maxTier = PlatformUpgradeTier.byLevel(this.platformSize.maxUpgradeTier());
            this.notifyUpgradeOperator(
                    player,
                    "Porte " + this.platformSize.getSerializedName() + " suporta no máximo " + maxTier.displayLabel() + ".",
                    true
            );
            return false;
        }
        for (PlatformUpgradeSlotState existing : this.upgradeSlots) {
            if (!existing.isEmpty() && existing.family() == family) {
                this.notifyUpgradeOperator(player, "Esta plataforma já possui um módulo desta família (limite: 1/família).", true);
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

        BlockPos socketPos = socketIndex < this.activeSockets.size() ? this.activeSockets.get(socketIndex) : this.worldPosition;
        if (buildTicks <= 0) {
            this.level.playSound(null, socketPos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.85F, 1.15F);
            this.notifyUpgradeOperator(player, "Upgrade " + family.getSerializedName() + " " + tier.displayLabel() + " instalado instantaneamente.", false);
            this.notifySocketNeighbors(socketIndex);
        } else {
            this.level.playSound(null, socketPos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.9F, 1.0F);
            this.notifyUpgradeOperator(
                    player,
                    "Obra iniciada: " + family.getSerializedName() + " " + tier.displayLabel() + " (" + (buildTicks / 20) + "s).",
                    false
            );
        }
        this.sync();
        return true;
    }

    public boolean tryRemoveOrCancelUpgrade(int socketIndex, @Nullable ServerPlayer player) {
        if (this.level == null || this.level.isClientSide) {
            return false;
        }
        this.ensureUpgradeSlotListSize();
        if (socketIndex < 0 || socketIndex >= this.upgradeSlots.size()) {
            return false;
        }
        PlatformUpgradeSlotState slot = this.upgradeSlots.get(socketIndex);
        if (slot.isEmpty()) {
            return false;
        }
        PlatformUpgradeFamily family = slot.family();
        PlatformUpgradeTier tier = slot.tier();
        BlockPos socketPos = socketIndex < this.activeSockets.size() ? this.activeSockets.get(socketIndex) : this.worldPosition;

        if (slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING) {
            slot.clear();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.giveOrDropUpgradeItem(family, tier, player, socketPos);
            this.level.playSound(null, socketPos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 0.9F);
            this.notifyUpgradeOperator(player, "Instalação cancelada; módulo devolvido.", false);
            this.sync();
            return true;
        }

        if (slot.workState() == PlatformUpgradeSlotState.WorkState.REMOVING) {
            slot.restoreInstalled();
            this.recomputeInstalledUpgradeMask();
            this.syncUpgradeCollisionProxies();
            this.notifySocketNeighbors(socketIndex);
            this.level.playSound(null, socketPos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
            this.notifyUpgradeOperator(player, "Desmontagem cancelada; módulo mantido ativo.", false);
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
            this.notifySocketNeighbors(socketIndex);
            this.giveOrDropUpgradeItem(family, tier, player, socketPos);
            this.level.playSound(null, socketPos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
            this.notifyUpgradeOperator(player, "Módulo removido.", false);
            this.sync();
            return true;
        }

        slot.beginRemove(removeTicks);
        this.recomputeInstalledUpgradeMask();
        this.syncUpgradeCollisionProxies();
        this.notifySocketNeighbors(socketIndex);
        this.level.playSound(null, socketPos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.9F, 0.9F);
        this.notifyUpgradeOperator(player, "Desmontagem iniciada (" + (removeTicks / 20) + "s · clique novamente para cancelar).", false);
        this.sync();
        return true;
    }

    private void tickUpgradeConstruction(Level level) {
        if (this.upgradeSlots.isEmpty()) {
            return;
        }
        boolean changed = false;
        boolean periodicSync = (level.getGameTime() % 5L) == 0L;
        boolean anyWorkActive = false;

        for (int i = 0; i < this.upgradeSlots.size(); i++) {
            PlatformUpgradeSlotState slot = this.upgradeSlots.get(i);
            if (!slot.isWorkInProgress()) {
                continue;
            }
            anyWorkActive = true;
            BlockPos socketPos = i < this.activeSockets.size() ? this.activeSockets.get(i) : this.worldPosition;
            if (level instanceof ServerLevel sl && (level.getGameTime() % 10L) == 0L) {
                sl.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        socketPos.getX() + 0.5,
                        socketPos.getY() + 1.15,
                        socketPos.getZ() + 0.5,
                        4,
                        0.28,
                        0.22,
                        0.28,
                        0.03
                );
            }
            if (slot.tickWork()) {
                PlatformUpgradeFamily family = slot.family();
                PlatformUpgradeTier tier = slot.tier();
                if (slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING && family != null && tier != null) {
                    slot.setInstalled(family, tier);
                    level.playSound(null, socketPos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.15F);
                } else if (slot.workState() == PlatformUpgradeSlotState.WorkState.REMOVING) {
                    slot.clear();
                    if (family != null && tier != null) {
                        this.giveOrDropUpgradeItem(family, tier, null, socketPos);
                    }
                    level.playSound(null, socketPos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 0.95F);
                }
                this.recomputeInstalledUpgradeMask();
                this.syncUpgradeCollisionProxies();
                this.notifySocketNeighbors(i);
                changed = true;
            }
        }
        if (changed || (anyWorkActive && periodicSync)) {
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
        long maxPlatformEnergy = this.getPlatformEnergyCapacity();
        if (this.platformEnergy > maxPlatformEnergy) {
            this.platformEnergy = maxPlatformEnergy;
        }
    }

    private void ensureUpgradeSlotListSize() {
        int expected = this.platformSize.wingSocketCount(this.platformType);
        while (this.upgradeSlots.size() < expected) {
            this.upgradeSlots.add(new PlatformUpgradeSlotState());
        }
        while (this.upgradeSlots.size() > expected) {
            PlatformUpgradeSlotState removed = this.upgradeSlots.remove(this.upgradeSlots.size() - 1);
            if (!removed.isEmpty() && removed.family() != null && removed.tier() != null) {
                this.giveOrDropUpgradeItem(removed.family(), removed.tier(), null, this.worldPosition);
            }
        }
    }

    private void dropAllUpgradeItems() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        for (int i = 0; i < this.upgradeSlots.size(); i++) {
            PlatformUpgradeSlotState slot = this.upgradeSlots.get(i);
            if (!slot.isEmpty() && slot.family() != null && slot.tier() != null) {
                BlockPos dropPos = i < this.activeSockets.size() ? this.activeSockets.get(i) : this.worldPosition;
                this.giveOrDropUpgradeItem(slot.family(), slot.tier(), null, dropPos);
            }
            slot.clear();
        }
        this.installedUpgradeMask = 0;
    }

    private void giveOrDropUpgradeItem(
            PlatformUpgradeFamily family,
            PlatformUpgradeTier tier,
            @Nullable ServerPlayer player,
            BlockPos dropPos
    ) {
        ItemStack refund = new ItemStack(GCItems.getPlatformUpgradeItem(family, tier));
        if (player != null) {
            if (!player.getInventory().add(refund)) {
                player.drop(refund, false);
            }
        } else if (this.level != null && !this.level.isClientSide) {
            Containers.dropItemStack(this.level, dropPos.getX() + 0.5, dropPos.getY() + 1.1, dropPos.getZ() + 0.5, refund);
        }
    }

    private void notifySocketNeighbors(int socketIndex) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (socketIndex >= 0 && socketIndex < this.activeSockets.size()) {
            BlockPos socketPos = this.activeSockets.get(socketIndex);
            if (this.level.isLoaded(socketPos)) {
                this.level.updateNeighborsAt(socketPos, GCBlocks.PLATFORM_UPGRADE_SOCKET);
            }
        }
    }

    private void notifyUpgradeOperator(@Nullable ServerPlayer player, String message, boolean error) {
        if (player != null) {
            player.displayClientMessage(
                    Component.literal("[UPGRADE] " + message)
                            .withStyle(error ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.AQUA),
                    true
            );
        }
    }

    /**
     * Migrates pre-HUD-slot formed platforms (which stored or placed {@code PlatformUpgradeSocketBlock}
     * pedestals on a side wing) cleanly to the internal HUD upgrade slot system, refunding all legacy
     * socket blocks while preserving installed upgrades and any assembled rocket 100% untouched.
     */
    public int migrateLegacyPlatformIfNeeded(ServerLevel serverLevel) {
        if (!this.formed || this.tearingDown || this.saveSchemaVersion >= CURRENT_SAVE_SCHEMA_VERSION) {
            return 0;
        }

        int refundedSockets = 0;
        List<Long> legacySocketKeys = new ArrayList<>();
        for (Map.Entry<Long, BlockState> entry : this.savedBlocks.entrySet()) {
            if (entry.getValue().is(GCBlocks.PLATFORM_UPGRADE_SOCKET)) {
                legacySocketKeys.add(entry.getKey());
            }
        }
        for (Long packedPos : legacySocketKeys) {
            this.savedBlocks.remove(packedPos);
            refundedSockets++;
            BlockPos legacyPos = BlockPos.of(packedPos);
            if (serverLevel.isLoaded(legacyPos) && serverLevel.getBlockState(legacyPos).getBlock() instanceof PlatformProxyBlock) {
                MultiblockLinkManager.unlink(serverLevel, legacyPos);
                serverLevel.setBlock(legacyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            this.activeProxies.remove(legacyPos);
        }

        if (!this.activeSockets.isEmpty()) {
            MultiblockLinkManager.unlinkAll(serverLevel, this.activeSockets);
            for (BlockPos socketPos : this.activeSockets) {
                if (serverLevel.isLoaded(socketPos) && serverLevel.getBlockState(socketPos).is(GCBlocks.PLATFORM_UPGRADE_SOCKET)) {
                    if (serverLevel.getBlockEntity(socketPos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
                        socketBe.unbindMaster();
                    }
                    serverLevel.setBlock(socketPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    refundedSockets++;
                }
            }
            this.activeSockets.clear();
        }

        if (refundedSockets > 0) {
            Containers.dropItemStack(
                    serverLevel,
                    this.worldPosition.getX() + 0.5,
                    this.worldPosition.getY() + 1.25,
                    this.worldPosition.getZ() + 0.5,
                    new ItemStack(GCBlocks.PLATFORM_UPGRADE_SOCKET, refundedSockets)
            );
        }

        this.ensureUpgradeSlotListSize();
        this.recomputeInstalledUpgradeMask();
        this.saveSchemaVersion = CURRENT_SAVE_SCHEMA_VERSION;
        this.sync();
        return refundedSockets;
    }

    public @Nullable PlatformBlueprint.IoPort getIoPortAt(BlockPos worldPos) {
        if (!this.formed || worldPos == null) {
            return null;
        }
        BlockPos localPos = PlatformBlueprint.toLocalPos(this.getPadCenterPos(), this.getFacing(), worldPos);
        return this.getActiveBlueprint().ioPortAtLocal(localPos);
    }

    public long getClientConfigVersion() {
        return this.clientConfigVersion;
    }

    public PlatformBlueprint getActiveBlueprint() {
        return PlatformBlueprintRegistry.get(this.platformType, this.platformSize);
    }

    public PlatformBlueprint.ValidationSummary validateStructure() {
        PlatformBlueprint blueprint = this.getActiveBlueprint();
        if (this.level == null) {
            return blueprint.emptySummary();
        }
        return blueprint.validate(this.level, this.getPadCenterPos(), this.getFacing(), this.worldPosition);
    }

    /**
     * Scans the clearance volume above this formed launch pad (or resolves the unified assembled
     * rocket part registry when built via the platform) and aggregates live resources, environmental
     * tolerances, structural integrity, flight telemetry, and triggerable part controls.
     */
    public RocketPadSummary scanRocketOnPad() {
        if (this.level == null || !this.formed) {
            return RocketPadSummary.EMPTY;
        }
        PlatformBlueprint blueprint = this.getActiveBlueprint();
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();

        List<ModularRocketPartBlockEntity> foundEntities = new ArrayList<>();
        boolean unified = this.isRocketAssembled();

        if (unified) {
            for (BlockPos partPos : this.assembledRocketParts) {
                if (!this.level.isLoaded(partPos)) {
                    continue;
                }
                if (this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe && !partBe.isRemoved()) {
                    foundEntities.add(partBe);
                }
            }
        } else {
            int minX = blueprint.clearanceMin().getX();
            int maxX = blueprint.clearanceMax().getX();
            int minZ = blueprint.clearanceMin().getZ();
            int maxZ = blueprint.clearanceMax().getZ();
            int maxScanY = Math.min(this.level.getMaxBuildHeight() - 1 - padCenter.getY(), Math.max(blueprint.maxY() + 24, 32));
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            for (int ly = 1; ly <= maxScanY; ly++) {
                for (int lx = minX; lx <= maxX; lx++) {
                    for (int lz = minZ; lz <= maxZ; lz++) {
                        BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(lx, ly, lz));
                        cursor.set(worldPos);
                        if (!this.level.isLoaded(cursor)) {
                            continue;
                        }
                        if (this.level.getBlockEntity(cursor) instanceof ModularRocketPartBlockEntity partBe && !partBe.isRemoved()) {
                            foundEntities.add(partBe);
                        }
                    }
                }
            }
        }

        if (foundEntities.isEmpty()) {
            return RocketPadSummary.EMPTY;
        }

        List<MountedRocketPart> parts = new ArrayList<>(foundEntities.size());
        double dryMassKg = 0.0;
        double totalThrustKn = 0.0;
        long totalFuelCapacityDroplets = 0L;
        long totalEnergyCapacity = 0L;
        long totalEnergyGenPerTick = 0L;
        long totalOxygenCapacityDroplets = 0L;
        int maxDiameter = 0;
        boolean hasCommand = false;
        boolean hasTank = false;
        boolean hasEngine = false;
        double minIntegrity = 1.0;
        double sumIntegrity = 0.0;
        double minThermalK = Double.MAX_VALUE;
        double minPressureAtm = Double.MAX_VALUE;

        RocketPartCatalog catalog = RocketPartCatalog.getInstance();

        for (ModularRocketPartBlockEntity partBe : foundEntities) {
            RocketPartConfig cfg = partBe.getConfig();
            RocketPartComposition comp = partBe.getComposition();
            RocketPartStats stats = RocketPartCostCalculator.calculate(cfg, comp).stats();
            PartIntegrity integrity = partBe.getIntegrity();
            double integrityFrac = integrity != null ? integrity.fraction() : 1.0;
            minIntegrity = Math.min(minIntegrity, integrityFrac);
            sumIntegrity += integrityFrac;
            if (stats.thermalToleranceKelvin() > 0.0) {
                minThermalK = Math.min(minThermalK, stats.thermalToleranceKelvin());
            }
            if (stats.pressureToleranceAtm() > 0.0) {
                minPressureAtm = Math.min(minPressureAtm, stats.pressureToleranceAtm());
            }

            RocketPartSpec spec = catalog.getPart(cfg.modelId());
            String displayName = spec != null ? spec.displayName() : cfg.modelId();

            dryMassKg += stats.dryWeightKg();
            totalThrustKn += stats.thrustKn();
            totalFuelCapacityDroplets += stats.fuelCapacityDroplets();
            totalEnergyCapacity += RocketPartCostCalculator.calculateEnergyCapacity(cfg, comp);
            totalEnergyGenPerTick += RocketPartCostCalculator.calculateEnergyGenerationPerTick(cfg, comp);
            totalOxygenCapacityDroplets += RocketPartCostCalculator.calculateOxygenCapacityDroplets(cfg);
            maxDiameter = Math.max(maxDiameter, Math.max(cfg.diameter(), cfg.topDiameter()));

            if (cfg.category() == RocketPartCategory.COMMAND) {
                hasCommand = true;
            } else if (cfg.category() == RocketPartCategory.TANK) {
                hasTank = true;
            } else if (cfg.category() == RocketPartCategory.ENGINE) {
                hasEngine = true;
            }

            int relY = partBe.getBlockPos().getY() - padCenter.getY();
            parts.add(new MountedRocketPart(
                    partBe.getBlockPos().immutable(),
                    displayName,
                    cfg.category(),
                    cfg.diameter(),
                    cfg.heightBlocks(),
                    relY,
                    partBe.supportsAnimationTrigger(),
                    partBe.isAnimationActive(),
                    cfg.walkableInterior(),
                    partBe.isHatchOpen(),
                    cfg
            ));
        }

        parts.sort(Comparator.comparingInt(MountedRocketPart::relativeY).thenComparing(MountedRocketPart::displayName));

        long currentFuel = unified ? Math.min(this.rocketFuelDroplets, totalFuelCapacityDroplets) : 0L;
        long currentEnergy = unified ? Math.min(this.rocketEnergy, totalEnergyCapacity) : 0L;
        long currentOxygen = unified ? Math.min(this.rocketOxygenDroplets, totalOxygenCapacityDroplets) : 0L;

        // Evaluate emergent multi-stage physics via RocketAssemblyGraphBuilder + RocketFlightValidator.evaluateGraph
        PlanetaryEnvironment localEnv = PlanetaryEnvironment.fromLevel(this.level);
        RocketAssemblyGraphBuilder.BuildResult graphBuild = RocketAssemblyGraphBuilder.buildFromPad(
                padCenter,
                foundEntities,
                this.platformSize,
                blueprint,
                unified ? this.stageFuelDroplets : Map.of(),
                unified ? this.boosterFuelDroplets : Map.of(),
                unified ? this.stageOxidizerDroplets : Map.of(),
                unified ? this.boosterOxidizerDroplets : Map.of(),
                this.selectedCrossfeed
        );
        RocketFlightValidator.GraphFlightValidationReport graphReport = RocketFlightValidator.evaluateGraph(
                graphBuild.graph(),
                localEnv,
                localEnv,
                graphBuild.padMaxMassKg(),
                currentEnergy,
                this.resolveDifficulty()
        );
        RocketFlightValidator.FlightValidationReport localReport = graphReport.summary();
        double fullWetMassKg = localReport.wetMassKg();
        double currentWetMassKg = localReport.currentWetMassKg();
        double fullTwr = Double.isFinite(localReport.originTwr()) ? localReport.originTwr() : 99.99;
        double currentTwrRaw = RocketFlightValidator.computeTwr(localReport.totalThrustKn(), currentWetMassKg, localEnv.gravityG());
        double currentTwr = Double.isFinite(currentTwrRaw) ? currentTwrRaw : 99.99;
        double maxDeltaV = localReport.maxDeltaV();
        double currentDeltaV = localReport.currentDeltaV();
        int allowedDiameter = this.platformSize.diameter();
        boolean diameterOk = maxDiameter == 0 || maxDiameter <= allowedDiameter;
        double avgIntegrity = sumIntegrity / parts.size();

        return new RocketPadSummary(
                List.copyOf(parts),
                unified,
                dryMassKg,
                fullWetMassKg,
                currentWetMassKg,
                totalThrustKn,
                currentFuel,
                totalFuelCapacityDroplets,
                currentEnergy,
                totalEnergyCapacity,
                totalEnergyGenPerTick,
                currentOxygen,
                totalOxygenCapacityDroplets,
                fullTwr,
                currentTwr,
                maxDeltaV,
                currentDeltaV,
                maxDiameter,
                allowedDiameter,
                hasCommand,
                hasTank,
                hasEngine,
                diameterOk,
                minIntegrity,
                avgIntegrity,
                minThermalK == Double.MAX_VALUE ? 0.0 : minThermalK,
                minPressureAtm == Double.MAX_VALUE ? 0.0 : minPressureAtm
        );
    }

    public SimpleContainer getRocketSlots() {
        return this.rocketSlots;
    }

    public boolean hasStagedRocketParts() {
        for (int i = 0; i < ROCKET_SLOT_COUNT; i++) {
            if (!this.rocketSlots.getItem(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public void dropRocketSlots() {
        if (this.level != null && !this.level.isClientSide) {
            Containers.dropContents(this.level, this.worldPosition, this.rocketSlots);
            this.cancelProgressiveAssembly(null);
        }
    }

    /**
     * Computes live telemetry from the modular rocket parts staged in {@link #rocketSlots}
     * (ordered bottom-to-top: slot 0 = base .. slot 7 = top) by compiling a {@link RocketAssemblyGraph}
     * and delegating to {@link RocketFlightValidator#evaluateGraph} against the active planetary environment.
     */
    public RocketPadSummary previewRocketFromSlots() {
        List<ItemStack> stagedStacks = new ArrayList<>(ROCKET_SLOT_COUNT);
        List<MountedRocketPart> parts = new ArrayList<>();
        double dryMassKg = 0.0;
        double totalThrustKn = 0.0;
        long totalFuelDroplets = 0L;
        long totalEnergyCap = 0L;
        long totalEnergyGen = 0L;
        long totalOxygenCap = 0L;
        int maxDiameter = 0;
        boolean hasCommand = false;
        boolean hasTank = false;
        boolean hasEngine = false;
        double minIntegrity = 1.0;
        double sumIntegrity = 0.0;
        double minThermal = Double.MAX_VALUE;
        double minPressure = Double.MAX_VALUE;

        RocketPartCatalog catalog = RocketPartCatalog.getInstance();
        BlockPos padCenter = this.getPadCenterPos();
        int currentRelY = 1;

        for (int i = 0; i < ROCKET_SLOT_COUNT; i++) {
            ItemStack stack = this.rocketSlots.getItem(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                continue;
            }
            stagedStacks.add(stack);
            RocketPartConfig cfg = partItem.getConfig(stack);
            RocketPartComposition comp = stack.get(GCDataComponents.ROCKET_PART_COMPOSITION);
            RocketPartStats stats = RocketPartCostCalculator.calculate(cfg, comp).stats();
            PartIntegrity integrity = stack.get(GCDataComponents.PART_INTEGRITY);
            double intFrac = integrity != null ? integrity.fraction() : 1.0;
            minIntegrity = Math.min(minIntegrity, intFrac);
            sumIntegrity += intFrac;

            RocketPartSpec spec = catalog.getPart(cfg.modelId());
            String displayName = spec != null ? spec.displayName() : cfg.modelId();

            dryMassKg += stats.dryWeightKg();
            totalThrustKn += stats.thrustKn();
            totalFuelDroplets += stats.fuelCapacityDroplets();
            totalEnergyCap += RocketPartCostCalculator.calculateEnergyCapacity(cfg, comp);
            totalEnergyGen += RocketPartCostCalculator.calculateEnergyGenerationPerTick(cfg, comp);
            totalOxygenCap += RocketPartCostCalculator.calculateOxygenCapacityDroplets(cfg);
            if (stats.thermalToleranceKelvin() > 0.0) {
                minThermal = Math.min(minThermal, stats.thermalToleranceKelvin());
            }
            if (stats.pressureToleranceAtm() > 0.0) {
                minPressure = Math.min(minPressure, stats.pressureToleranceAtm());
            }
            maxDiameter = Math.max(maxDiameter, Math.max(cfg.diameter(), cfg.topDiameter()));

            if (cfg.category() == RocketPartCategory.COMMAND) {
                hasCommand = true;
            } else if (cfg.category() == RocketPartCategory.TANK) {
                hasTank = true;
            } else if (cfg.category() == RocketPartCategory.ENGINE) {
                hasEngine = true;
            }

            parts.add(new MountedRocketPart(
                    padCenter.above(currentRelY),
                    displayName,
                    cfg.category(),
                    cfg.diameter(),
                    cfg.heightBlocks(),
                    currentRelY,
                    false,
                    false,
                    cfg.walkableInterior(),
                    false,
                    cfg
            ));
            currentRelY += Math.max(1, cfg.heightBlocks());
        }

        if (parts.isEmpty()) {
            return RocketPadSummary.EMPTY;
        }

        PlanetaryEnvironment localEnv = PlanetaryEnvironment.fromLevel(this.level);
        RocketAssemblyGraphBuilder.BuildResult buildResult = RocketAssemblyGraphBuilder.buildFromStacks(
                stagedStacks, this.platformSize, this.getActiveBlueprint()
        );
        RocketFlightValidator.GraphFlightValidationReport graphReport = RocketFlightValidator.evaluateGraph(
                buildResult.graph(), localEnv, localEnv, buildResult.padMaxMassKg(), 0L, this.resolveDifficulty()
        );
        RocketFlightValidator.FlightValidationReport report = graphReport.summary();

        double wetMassKg = report.wetMassKg();
        double fullTwr = Double.isFinite(report.originTwr()) ? report.originTwr() : 99.99;
        double dryTwrRaw = RocketFlightValidator.computeTwr(report.totalThrustKn(), dryMassKg, localEnv.gravityG());
        double dryTwr = Double.isFinite(dryTwrRaw) ? dryTwrRaw : 99.99;
        int allowedDiameter = this.platformSize.diameter();
        boolean diameterOk = maxDiameter == 0 || maxDiameter <= allowedDiameter;
        double avgIntegrity = sumIntegrity / parts.size();

        return new RocketPadSummary(
                List.copyOf(parts),
                false,
                dryMassKg,
                wetMassKg,
                dryMassKg,
                totalThrustKn,
                0L,
                totalFuelDroplets,
                0L,
                totalEnergyCap,
                totalEnergyGen,
                0L,
                totalOxygenCap,
                fullTwr,
                dryTwr,
                report.maxDeltaV(),
                0.0,
                maxDiameter,
                allowedDiameter,
                hasCommand,
                hasTank,
                hasEngine,
                diameterOk,
                minIntegrity,
                avgIntegrity,
                minThermal == Double.MAX_VALUE ? 0.0 : minThermal,
                minPressure == Double.MAX_VALUE ? 0.0 : minPressure
        );
    }

    public int getElevatorCurrentStopIndex() {
        return this.elevatorCurrentStopIndex;
    }

    public int getElevatorTargetStopIndex() {
        return this.elevatorTargetStopIndex;
    }

    public double getElevatorCurrentLocalY() {
        return this.elevatorCurrentLocalY;
    }

    public double getElevatorPrevLocalY() {
        return this.elevatorPrevLocalY;
    }

    public boolean isElevatorMoving() {
        PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(this.platformType, this.platformSize);
        if (track == null || !this.elevatorInitialized) {
            return false;
        }
        double targetY = this.resolveElevatorStopLocalY(track, this.elevatorTargetStopIndex);
        return Math.abs(targetY - this.elevatorCurrentLocalY) > 1.0E-4D;
    }

    public double getInterpolatedElevatorFloorTopY(float partialTick) {
        PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(this.platformType, this.platformSize);
        if (track == null) {
            return 1.0D;
        }
        this.ensureElevatorInitialized(track);
        return net.minecraft.util.Mth.lerp(partialTick, this.elevatorPrevLocalY, this.elevatorCurrentLocalY);
    }

    public boolean hasActiveCrewBridgeTarget() {
        return this.crewBridgeActive
                && PlatformCollisionRegistry.getCrewBridgeSpec(this.platformType, this.platformSize) != null;
    }

    public double getCrewBridgeCurrentLocalY() {
        return this.crewBridgeCurrentLocalY;
    }

    public double getCrewBridgeTargetLocalY() {
        return this.crewBridgeTargetLocalY;
    }

    public double getCrewBridgeCurrentExtension() {
        return this.crewBridgeCurrentExtension;
    }

    public double getCrewBridgeTargetExtension() {
        return this.crewBridgeTargetExtension;
    }

    public double getInterpolatedCrewBridgeLocalY(float partialTick) {
        PlatformCollisionRegistry.CrewBridgeSpec spec = PlatformCollisionRegistry.getCrewBridgeSpec(this.platformType, this.platformSize);
        if (spec == null) {
            return 1.0D;
        }
        this.ensureCrewBridgeInitialized(spec);
        return net.minecraft.util.Mth.lerp(partialTick, this.crewBridgePrevLocalY, this.crewBridgeCurrentLocalY);
    }

    public double getInterpolatedCrewBridgeExtension(float partialTick) {
        PlatformCollisionRegistry.CrewBridgeSpec spec = PlatformCollisionRegistry.getCrewBridgeSpec(this.platformType, this.platformSize);
        if (spec == null) {
            return 0.0D;
        }
        this.ensureCrewBridgeInitialized(spec);
        return net.minecraft.util.Mth.lerp(partialTick, this.crewBridgePrevExtension, this.crewBridgeCurrentExtension);
    }

    public boolean isCrewBridgeDocked() {
        return this.crewBridgeActive
                && this.launchPhase == LaunchSequencePhase.IDLE
                && this.crewBridgeTargetExtension > 0.15D
                && Math.abs(this.crewBridgeCurrentLocalY - this.crewBridgeTargetLocalY) <= 0.05D
                && Math.abs(this.crewBridgeCurrentExtension - this.crewBridgeTargetExtension) <= 0.05D;
    }

    public boolean isCrewBridgeMoving() {
        return Math.abs(this.crewBridgeCurrentLocalY - this.crewBridgeTargetLocalY) > 1.0E-4D
                || Math.abs(this.crewBridgeCurrentExtension - this.crewBridgeTargetExtension) > 1.0E-4D;
    }

    /**
     * Commands this tower's interactive elevator to travel smoothly to {@code targetStopIndex}
     * (or {@link PlatformCollisionRegistry#CAPSULE_ACCESS_STOP_INDEX} to dock flush with the
     * adaptive Crew Access Bridge).
     */
    public boolean commandElevatorFloor(int targetStopIndex) {
        if (!this.formed || this.tearingDown) {
            return false;
        }
        PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(this.platformType, this.platformSize);
        if (track == null) {
            return false;
        }
        if (targetStopIndex == PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX) {
            if (!this.hasActiveCrewBridgeTarget()) {
                return false;
            }
            this.ensureElevatorInitialized(track);
            PlatformCollisionRegistry.CrewBridgeSpec spec = PlatformCollisionRegistry.getCrewBridgeSpec(this.platformType, this.platformSize);
            int flushIdx = spec != null ? spec.matchingStaticStopIndex(this.crewBridgeTargetLocalY, track) : -1;
            this.elevatorTargetStopIndex = flushIdx >= 0 ? flushIdx : PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX;
            this.setChanged();
            this.sync();
            return true;
        }
        if (targetStopIndex < 0 || targetStopIndex >= track.stopCount()) {
            return false;
        }
        this.ensureElevatorInitialized(track);
        this.elevatorTargetStopIndex = targetStopIndex;
        this.setChanged();
        this.sync();
        return true;
    }

    private double resolveElevatorStopLocalY(PlatformCollisionRegistry.ElevatorTrack track, int stopIndex) {
        if (stopIndex == PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX) {
            if (this.crewBridgeActive) {
                return this.crewBridgeTargetLocalY;
            }
            return track.getStop(0).floorTopLocalY();
        }
        return track.getStop(stopIndex).floorTopLocalY();
    }

    private int resolveNearestEffectiveStopIndex(PlatformCollisionRegistry.ElevatorTrack track, double localY) {
        int staticIdx = track.nearestStopIndex(localY);
        if (this.crewBridgeActive) {
            PlatformCollisionRegistry.CrewBridgeSpec spec = PlatformCollisionRegistry.getCrewBridgeSpec(this.platformType, this.platformSize);
            int flushIdx = spec != null ? spec.matchingStaticStopIndex(this.crewBridgeTargetLocalY, track) : -1;
            if (flushIdx < 0) {
                double staticDist = Math.abs(track.getStop(staticIdx).floorTopLocalY() - localY);
                double bridgeDist = Math.abs(this.crewBridgeTargetLocalY - localY);
                if (bridgeDist < staticDist) {
                    return PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX;
                }
            }
        }
        return staticIdx;
    }

    private void ensureElevatorInitialized(PlatformCollisionRegistry.ElevatorTrack track) {
        int maxIdx = Math.max(0, track.stopCount() - 1);
        if (this.elevatorCurrentStopIndex != PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX) {
            this.elevatorCurrentStopIndex = net.minecraft.util.Mth.clamp(this.elevatorCurrentStopIndex, 0, maxIdx);
        }
        if (this.elevatorTargetStopIndex != PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX) {
            this.elevatorTargetStopIndex = net.minecraft.util.Mth.clamp(this.elevatorTargetStopIndex, 0, maxIdx);
        } else if (!this.crewBridgeActive) {
            this.elevatorTargetStopIndex = track.nearestStopIndex(this.elevatorCurrentLocalY);
        }
        if (!this.elevatorInitialized) {
            double startY = this.resolveElevatorStopLocalY(track, this.elevatorCurrentStopIndex);
            this.elevatorCurrentLocalY = startY;
            this.elevatorPrevLocalY = startY;
            this.elevatorInitialized = true;
        }
    }

    private void ensureCrewBridgeInitialized(PlatformCollisionRegistry.CrewBridgeSpec spec) {
        if (!this.crewBridgeInitialized) {
            this.crewBridgeCurrentLocalY = spec.parkedLocalY();
            this.crewBridgePrevLocalY = spec.parkedLocalY();
            this.crewBridgeTargetLocalY = spec.parkedLocalY();
            this.crewBridgeCurrentExtension = 0.0D;
            this.crewBridgePrevExtension = 0.0D;
            this.crewBridgeTargetExtension = 0.0D;
            this.crewBridgeInitialized = true;
        }
    }

    /**
     * Computes target Crew Access Bridge height and telescopic extension from the mounted rocket's
     * command capsule (falling back to standby parked height and retracted extension when empty
     * or during launch countdown {@code T-10s..T-0}).
     */
    private void refreshCrewBridgeTarget(PlatformCollisionRegistry.CrewBridgeSpec spec, PlatformCollisionRegistry.ElevatorTrack track) {
        this.ensureCrewBridgeInitialized(spec);
        double desiredY = spec.parkedLocalY();
        double desiredExt = 0.0D;
        boolean hasCapsule = false;

        if (this.rocketAssembled && !this.assemblyGraph.isEmpty()) {
            MountedPartNode capsulePart = null;
            for (MountedPartNode part : this.assemblyGraph.allActiveParts()) {
                RocketPartCategory cat = part.config().category();
                if (cat == RocketPartCategory.COMMAND) {
                    if (capsulePart == null || part.relativePos().getY() >= capsulePart.relativePos().getY()) {
                        capsulePart = part;
                    }
                }
            }
            if (capsulePart == null && !this.assemblyGraph.crewSeats().isEmpty()) {
                RocketAssemblyGraph.LocalSeatOffset seat = this.assemblyGraph.crewSeats().get(0);
                desiredY = spec.resolveFloorLocalY(Math.max(1.0D, seat.y() - 0.8D), track);
                desiredExt = this.launchPhase == LaunchSequencePhase.IDLE
                        ? spec.resolveExtensionForCapsuleRadius(this.assemblyGraph.maxRadiusBlocks())
                        : 0.0D;
                hasCapsule = true;
            } else if (capsulePart != null) {
                double capsuleBaseY = capsulePart.relativePos().getY();
                double capsuleRadius = Math.max(0.5D, capsulePart.config().diameter() * 0.5D);
                desiredY = spec.resolveFloorLocalY(capsuleBaseY, track);
                desiredExt = this.launchPhase == LaunchSequencePhase.IDLE
                        ? spec.resolveExtensionForCapsuleRadius(capsuleRadius)
                        : 0.0D;
                hasCapsule = true;
            }
        }

        boolean changed = hasCapsule != this.crewBridgeActive
                || Math.abs(desiredY - this.crewBridgeTargetLocalY) > 1.0E-4D
                || Math.abs(desiredExt - this.crewBridgeTargetExtension) > 1.0E-4D;
        this.crewBridgeActive = hasCapsule;
        this.crewBridgeTargetLocalY = desiredY;
        this.crewBridgeTargetExtension = desiredExt;
        if (!hasCapsule && this.elevatorTargetStopIndex == PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX) {
            this.elevatorTargetStopIndex = track.nearestStopIndex(this.elevatorCurrentLocalY);
        }
        if (changed) {
            this.setChanged();
            this.sync();
        }
    }

    private void advanceCrewBridgeStep(
            Level level,
            PlatformCollisionRegistry.CrewBridgeSpec spec,
            PlatformCollisionRegistry.ElevatorTrack track,
            boolean serverSide
    ) {
        this.ensureCrewBridgeInitialized(spec);
        this.crewBridgePrevLocalY = this.crewBridgeCurrentLocalY;
        this.crewBridgePrevExtension = this.crewBridgeCurrentExtension;

        boolean yMoving = Math.abs(this.crewBridgeTargetLocalY - this.crewBridgeCurrentLocalY) > 1.0E-4D;
        // Retract horizontally first before gliding vertically so the bridge never sweeps through the rocket hull!
        double effectiveTargetExt = yMoving ? 0.0D : this.crewBridgeTargetExtension;

        double extDiff = effectiveTargetExt - this.crewBridgeCurrentExtension;
        boolean extChanged = false;
        if (Math.abs(extDiff) <= PlatformCollisionRegistry.CREW_BRIDGE_EXT_SPEED_BLOCKS_PER_TICK) {
            if (Math.abs(extDiff) > 1.0E-4D) {
                extChanged = true;
            }
            this.crewBridgeCurrentExtension = effectiveTargetExt;
        } else {
            this.crewBridgeCurrentExtension += Math.signum(extDiff) * PlatformCollisionRegistry.CREW_BRIDGE_EXT_SPEED_BLOCKS_PER_TICK;
            extChanged = true;
        }

        // Only glide vertically once horizontally retracted clear of the rocket bay
        boolean yChanged = false;
        if (yMoving && this.crewBridgeCurrentExtension <= 0.15D) {
            double yDiff = this.crewBridgeTargetLocalY - this.crewBridgeCurrentLocalY;
            if (Math.abs(yDiff) <= PlatformCollisionRegistry.CREW_BRIDGE_Y_SPEED_BLOCKS_PER_TICK) {
                this.crewBridgeCurrentLocalY = this.crewBridgeTargetLocalY;
                yChanged = true;
            } else {
                this.crewBridgeCurrentLocalY += Math.signum(yDiff) * PlatformCollisionRegistry.CREW_BRIDGE_Y_SPEED_BLOCKS_PER_TICK;
                yChanged = true;
            }
        }

        if (serverSide && (extChanged || yChanged)) {
            boolean justFinished = Math.abs(this.crewBridgeTargetLocalY - this.crewBridgeCurrentLocalY) <= 1.0E-4D
                    && Math.abs(this.crewBridgeTargetExtension - this.crewBridgeCurrentExtension) <= 1.0E-4D;
            if (justFinished) {
                BlockPos padCenter = this.getPadCenterPos();
                if (padCenter != null && this.crewBridgeCurrentExtension > 0.15D) {
                    BlockPos tipPos = BlockPos.containing(
                            padCenter.getX() + 0.5D + spec.anchorX(),
                            padCenter.getY() + this.crewBridgeCurrentLocalY + 1.0D,
                            padCenter.getZ() + 0.5D + spec.anchorZ()
                    );
                    level.playSound(null, tipPos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 1.25F);
                }
                this.setChanged();
                this.sync();
            }
        }
    }

    private void advanceElevatorStep(Level level, PlatformCollisionRegistry.ElevatorTrack track, boolean serverSide) {
        this.ensureElevatorInitialized(track);
        this.elevatorPrevLocalY = this.elevatorCurrentLocalY;
        double targetY = this.resolveElevatorStopLocalY(track, this.elevatorTargetStopIndex);
        double diff = targetY - this.elevatorCurrentLocalY;
        if (Math.abs(diff) <= PlatformCollisionRegistry.ELEVATOR_SPEED_BLOCKS_PER_TICK) {
            boolean justArrived = Math.abs(diff) > 1.0E-4D || this.elevatorCurrentStopIndex != this.elevatorTargetStopIndex;
            this.elevatorCurrentLocalY = targetY;
            this.elevatorCurrentStopIndex = this.elevatorTargetStopIndex;
            if (serverSide && justArrived) {
                BlockPos padCenter = this.getPadCenterPos();
                if (padCenter != null) {
                    BlockPos cabPos = BlockPos.containing(
                            padCenter.getX() + 0.5D + track.originX(),
                            padCenter.getY() + targetY + 1.0D,
                            padCenter.getZ() + 0.5D + track.originZ()
                    );
                    level.playSound(null, cabPos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.55F, 1.35F);
                }
                this.setChanged();
                this.sync();
            }
        } else {
            this.elevatorCurrentLocalY += Math.signum(diff) * PlatformCollisionRegistry.ELEVATOR_SPEED_BLOCKS_PER_TICK;
            this.elevatorCurrentStopIndex = this.resolveNearestEffectiveStopIndex(track, this.elevatorCurrentLocalY);
        }
    }

    /**
     * Client-side ticker that advances the interactive tower elevator and adaptive Crew Access
     * Bridge deterministically in lockstep with the server and smoothly carries standing riders.
     */
    public static void clientTick(Level level, BlockPos pos, BlockState state, HangarTerminalBlockEntity terminal) {
        if (!level.isClientSide || !terminal.formed || terminal.tearingDown) {
            return;
        }
        terminal.cleanroomDoorPrevOpen = terminal.cleanroomDoorOpenProgress;
        float doorTarget = terminal.cleanroomDoorOpen ? 1.0F : 0.0F;
        if (terminal.cleanroomDoorOpenProgress < doorTarget) {
            terminal.cleanroomDoorOpenProgress = Math.min(doorTarget, terminal.cleanroomDoorOpenProgress + 0.08F);
        } else if (terminal.cleanroomDoorOpenProgress > doorTarget) {
            terminal.cleanroomDoorOpenProgress = Math.max(doorTarget, terminal.cleanroomDoorOpenProgress - 0.08F);
        }
        PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(
                terminal.platformType,
                terminal.platformSize
        );
        if (track == null) {
            return;
        }
        terminal.advanceElevatorStep(level, track, false);
        terminal.tickElevatorRiders(level, track, true);

        PlatformCollisionRegistry.CrewBridgeSpec bridgeSpec = PlatformCollisionRegistry.getCrewBridgeSpec(
                terminal.platformType,
                terminal.platformSize
        );
        if (bridgeSpec != null) {
            terminal.advanceCrewBridgeStep(level, bridgeSpec, track, false);
            terminal.tickCrewBridgeRiders(level, bridgeSpec, track, true);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HangarTerminalBlockEntity terminal) {
        if (level.isClientSide || !terminal.formed || terminal.tearingDown) {
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (terminal.saveSchemaVersion < CURRENT_SAVE_SCHEMA_VERSION) {
                terminal.migrateLegacyPlatformIfNeeded(serverLevel);
            }
            if (!terminal.proxyLightsSynced) {
                terminal.syncPlatformProxyLights();
            }
            if (terminal.lightingAutoNight && ((serverLevel.getGameTime() + pos.asLong()) % 20L) == 0L) {
                boolean darkNow = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.evaluateDarkForAutoNight(serverLevel);
                if (darkNow != terminal.lightingAutoNightDark) {
                    terminal.lightingAutoNightDark = darkNow;
                    terminal.syncPlatformProxyLights();
                    terminal.setChanged();
                    terminal.sync();
                }
            }
            if (terminal.padFrequency <= dev.galacticraft.mod.world.data.LaunchFrequencySavedData.UNSET_FREQUENCY
                    || ((serverLevel.getGameTime() + pos.asLong()) % 40L) == 0L) {
                terminal.ensurePadRegistered(serverLevel);
                PlatformDefenseRegistry.register(serverLevel, pos);
            }
            terminal.tickTelemetryForecast(serverLevel);
        }
        terminal.tickUpgradeConstruction(level);
        terminal.tickCampusLabConstruction(level);
        terminal.tickPlatformEnergyTransfer(level);
        terminal.tickProgressiveAssembly(level);
        terminal.tickLaunchSequence(level);
        terminal.tickAssembledRocket(level);

        PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(
                terminal.platformType,
                terminal.platformSize
        );
        if (track == null) {
            return;
        }

        terminal.advanceElevatorStep(level, track, true);

        BlockPos padCenter = terminal.getPadCenterPos();
        Direction facing = terminal.getFacing();
        double floorTopLocalY = terminal.elevatorCurrentLocalY;
        int floorBlockY = net.minecraft.util.Mth.floor(floorTopLocalY - 1.0E-4);
        boolean includeLowerSafetyLayer = (floorTopLocalY - floorBlockY) < 0.35 && floorBlockY >= 1;
        int proxyLayerKey = (floorBlockY << 1) | (includeLowerSafetyLayer ? 1 : 0);

        int minLx = net.minecraft.util.Mth.floor(track.originX() + track.minFootprintX() + 0.55);
        int maxLx = net.minecraft.util.Mth.floor(track.originX() + track.maxFootprintX() + 0.45);
        int minLz = net.minecraft.util.Mth.floor(track.originZ() + track.minFootprintZ() + 0.55);
        int maxLz = net.minecraft.util.Mth.floor(track.originZ() + track.maxFootprintZ() + 0.45);

        if (proxyLayerKey != terminal.lastElevatorBlockY) {
            // Clear previous elevator floor proxies
            if (!terminal.activeElevatorProxies.isEmpty()) {
                MultiblockLinkManager.unlinkAll(level, terminal.activeElevatorProxies);
                for (BlockPos oldPos : terminal.activeElevatorProxies) {
                    BlockState oldState = level.getBlockState(oldPos);
                    if (oldState.getBlock() instanceof PlatformProxyBlock
                            && oldState.getValue(AbstractBoundsProxyBlock.SHAPE) == dev.galacticraft.api.multiblock.BoundsShape.ELEVATOR_FLOOR) {
                        level.setBlock(oldPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
                terminal.activeElevatorProxies.clear();
            }

            // Place solid walkable elevator floor proxies across the cabin footprint (plus a lower
            // safety layer during integer Y crossings so clients never see a 1-tick air gap).
            BlockState floorState = GCBlocks.PLATFORM_PROXY.defaultBlockState()
                    .setValue(AbstractBoundsProxyBlock.SHAPE, dev.galacticraft.api.multiblock.BoundsShape.ELEVATOR_FLOOR);
            int minLayer = includeLowerSafetyLayer ? floorBlockY - 1 : floorBlockY;
            for (int by = minLayer; by <= floorBlockY; by++) {
                if (by < 1) {
                    continue;
                }
                for (int lx = minLx; lx <= maxLx; lx++) {
                    for (int lz = minLz; lz <= maxLz; lz++) {
                        BlockPos floorPos = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(lx, by, lz)).immutable();
                        if (floorPos.equals(terminal.worldPosition) || !level.isInWorldBounds(floorPos)) {
                            continue;
                        }
                        BlockState existing = level.getBlockState(floorPos);
                        if (existing.isAir() || existing.canBeReplaced()) {
                            level.setBlock(floorPos, floorState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                            terminal.activeElevatorProxies.add(floorPos);
                        }
                    }
                }
            }
            if (!terminal.activeElevatorProxies.isEmpty()) {
                MultiblockLinkManager.linkAll(level, terminal.activeElevatorProxies, terminal.worldPosition);
            }
            terminal.lastElevatorBlockY = proxyLayerKey;
        }

        terminal.tickElevatorRiders(level, track, false);

        PlatformCollisionRegistry.CrewBridgeSpec bridgeSpec = PlatformCollisionRegistry.getCrewBridgeSpec(
                terminal.platformType,
                terminal.platformSize
        );
        if (bridgeSpec != null) {
            terminal.refreshCrewBridgeTarget(bridgeSpec, track);
            terminal.advanceCrewBridgeStep(level, bridgeSpec, track, true);
            terminal.syncCrewBridgeFloorProxies(level, bridgeSpec, track, padCenter, facing);
            terminal.tickCrewBridgeRiders(level, bridgeSpec, track, false);
        }
    }

    private void syncCrewBridgeFloorProxies(
            Level level,
            PlatformCollisionRegistry.CrewBridgeSpec spec,
            PlatformCollisionRegistry.ElevatorTrack track,
            @Nullable BlockPos padCenter,
            Direction facing
    ) {
        if (padCenter == null) {
            return;
        }
        double bridgeFloorY = this.crewBridgeCurrentLocalY;
        boolean flushWithStatic = spec.matchingStaticStopIndex(bridgeFloorY, track) >= 0;
        boolean includeTransit = this.crewBridgeActive && !flushWithStatic;
        boolean deployed = this.crewBridgeCurrentExtension > 0.15D || includeTransit;

        int floorBlockY = net.minecraft.util.Mth.floor(bridgeFloorY - 1.0E-4D);
        boolean includeLowerSafetyLayer = (bridgeFloorY - floorBlockY) < 0.35D && floorBlockY >= 1;
        int extQuarter = deployed ? (int) Math.round(this.crewBridgeCurrentExtension * 4.0D) : -1;
        long proxyKey = deployed
                ? (((long) floorBlockY << 16)
                        | ((long) (extQuarter & 0xFF) << 4)
                        | (includeTransit ? 2L : 0L)
                        | (includeLowerSafetyLayer ? 1L : 0L))
                : -1L;

        if (proxyKey == this.lastCrewBridgeProxyKey) {
            return;
        }

        // Clear previous crew bridge proxies (never touching active elevator shaft proxies)
        if (!this.activeCrewBridgeProxies.isEmpty()) {
            List<BlockPos> removable = new ArrayList<>(this.activeCrewBridgeProxies.size());
            for (BlockPos oldPos : this.activeCrewBridgeProxies) {
                if (!this.activeElevatorProxies.contains(oldPos)) {
                    removable.add(oldPos);
                }
            }
            if (!removable.isEmpty()) {
                MultiblockLinkManager.unlinkAll(level, removable);
                for (BlockPos oldPos : removable) {
                    BlockState oldState = level.getBlockState(oldPos);
                    if (oldState.getBlock() instanceof PlatformProxyBlock
                            && oldState.getValue(AbstractBoundsProxyBlock.SHAPE) == dev.galacticraft.api.multiblock.BoundsShape.ELEVATOR_FLOOR) {
                        level.setBlock(oldPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
            this.activeCrewBridgeProxies.clear();
        }

        if (deployed) {
            int minLayer = includeLowerSafetyLayer ? floorBlockY - 1 : floorBlockY;
            List<BlockPos> localCells = spec.collectLocalFloorCells(
                    this.crewBridgeCurrentExtension,
                    includeTransit,
                    minLayer,
                    floorBlockY
            );
            BlockState floorState = GCBlocks.PLATFORM_PROXY.defaultBlockState()
                    .setValue(AbstractBoundsProxyBlock.SHAPE, dev.galacticraft.api.multiblock.BoundsShape.ELEVATOR_FLOOR);
            for (BlockPos localCell : localCells) {
                BlockPos worldCell = PlatformBlueprint.toWorldPos(padCenter, facing, localCell).immutable();
                if (worldCell.equals(this.worldPosition)
                        || !level.isInWorldBounds(worldCell)
                        || this.activeElevatorProxies.contains(worldCell)) {
                    continue;
                }
                BlockState existing = level.getBlockState(worldCell);
                if (existing.isAir() || existing.canBeReplaced()) {
                    level.setBlock(worldCell, floorState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    this.activeCrewBridgeProxies.add(worldCell);
                }
            }
            if (!this.activeCrewBridgeProxies.isEmpty()) {
                MultiblockLinkManager.linkAll(level, this.activeCrewBridgeProxies, this.worldPosition);
            }
        }
        this.lastCrewBridgeProxyKey = proxyKey;
    }

    private void tickCrewBridgeRiders(
            Level level,
            PlatformCollisionRegistry.CrewBridgeSpec spec,
            PlatformCollisionRegistry.ElevatorTrack track,
            boolean clientSide
    ) {
        BlockPos padCenter = this.getPadCenterPos();
        if (padCenter == null) {
            return;
        }
        double prevFloorTop = padCenter.getY() + this.crewBridgePrevLocalY;
        double currFloorTop = padCenter.getY() + this.crewBridgeCurrentLocalY;
        double deltaY = currFloorTop - prevFloorTop;
        if (Math.abs(deltaY) < 1.0E-5D || Math.abs(deltaY) > 1.5D) {
            return;
        }
        boolean includeTransit = this.crewBridgeActive && spec.matchingStaticStopIndex(this.crewBridgeCurrentLocalY, track) < 0;
        double minY = Math.min(prevFloorTop, currFloorTop) - 0.65D;
        double maxY = Math.max(prevFloorTop, currFloorTop) + 2.2D;
        List<net.minecraft.world.phys.AABB> boxes = spec.worldWalkableAabbs(
                padCenter, this.getFacing(), this.crewBridgeCurrentExtension, includeTransit, minY, maxY
        );
        for (net.minecraft.world.phys.AABB box : boxes) {
            if (clientSide) {
                for (Player player : level.players()) {
                    if (player.isControlledByLocalInstance() && player.getBoundingBox().intersects(box)) {
                        applyElevatorCarry(player, prevFloorTop, currFloorTop, deltaY, true);
                    }
                }
            } else {
                for (net.minecraft.world.entity.Entity entity : level.getEntities(null, box)) {
                    applyElevatorCarry(entity, prevFloorTop, currFloorTop, deltaY, false);
                }
                for (Player player : level.players()) {
                    if (player instanceof ServerPlayer sp && sp.getBoundingBox().intersects(box)) {
                        applyElevatorCarry(sp, prevFloorTop, currFloorTop, deltaY, false);
                    }
                }
            }
        }
    }

    /**
     * Synchronizes entity positions with the moving interactive {@code elevator_cab} deck on both
     * client ({@code LocalPlayer} movement physics) and server (non-player entities + anti-cheat
     * reset for {@link ServerPlayer}) in lockstep with the BER.
     */
    private void tickElevatorRiders(Level level, PlatformCollisionRegistry.ElevatorTrack track, boolean clientSide) {
        BlockPos padCenter = this.getPadCenterPos();
        if (padCenter == null) {
            return;
        }
        double prevFloorTop = padCenter.getY() + this.elevatorPrevLocalY;
        double currFloorTop = padCenter.getY() + this.elevatorCurrentLocalY;
        double deltaY = currFloorTop - prevFloorTop;
        if (Math.abs(deltaY) > 1.5) {
            this.lastElevatorWorldY = currFloorTop;
            return;
        }

        double minY = Math.min(prevFloorTop, currFloorTop) - 0.65;
        double maxY = Math.max(prevFloorTop, currFloorTop) + 2.2;
        net.minecraft.world.phys.AABB cabBox = track.worldFootprintAabb(padCenter, this.getFacing(), minY, maxY);

        if (clientSide) {
            // Check level.players() directly so LocalPlayer is never missed across 16-block section Y boundaries.
            for (Player player : level.players()) {
                if (!player.isControlledByLocalInstance() || !player.getBoundingBox().intersects(cabBox)) {
                    continue;
                }
                applyElevatorCarry(player, prevFloorTop, currFloorTop, deltaY, true);
            }
            return;
        }

        for (net.minecraft.world.entity.Entity entity : level.getEntities(null, cabBox)) {
            applyElevatorCarry(entity, prevFloorTop, currFloorTop, deltaY, false);
        }
        for (Player player : level.players()) {
            if (player instanceof ServerPlayer sp && sp.getBoundingBox().intersects(cabBox)) {
                applyElevatorCarry(sp, prevFloorTop, currFloorTop, deltaY, false);
            }
        }
        this.lastElevatorWorldY = currFloorTop;
    }

    private static void applyElevatorCarry(
            net.minecraft.world.entity.Entity entity,
            double prevFloorTop,
            double currFloorTop,
            double deltaY,
            boolean clientSide
    ) {
        if (entity.isSpectator() || entity.isNoGravity()) {
            return;
        }
        if (entity instanceof Player player && player.getAbilities().flying) {
            return;
        }
        double y = entity.getY();
        net.minecraft.world.phys.Vec3 vel = entity.getDeltaMovement();
        boolean jumping = vel.y > 0.18;
        boolean onDeck = !jumping
                && y >= Math.min(prevFloorTop, currFloorTop) - 0.65
                && y <= Math.max(prevFloorTop, currFloorTop) + 0.35;

        if (!onDeck) {
            return;
        }

        if (clientSide) {
            entity.setPos(entity.getX(), currFloorTop, entity.getZ());
            entity.setDeltaMovement(vel.x, 0.0, vel.z);
            entity.setOnGround(true);
            entity.fallDistance = 0.0F;
        } else if (entity instanceof ServerPlayer sp) {
            sp.fallDistance = 0.0F;
            sp.setOnGround(true);
            sp.connection.resetPosition();
        } else {
            entity.setPos(entity.getX(), currFloorTop, entity.getZ());
            entity.setDeltaMovement(vel.x, 0.0, vel.z);
            entity.setOnGround(true);
            entity.fallDistance = 0.0F;
        }
    }

    /**
     * Builds an immutable {@link RocketFlightValidator.VehicleSnapshot} of the modular rocket
     * currently mounted on this launch pad (unified or loose parts).
     */
    public RocketFlightValidator.VehicleSnapshot buildVehicleSnapshot() {
        if (this.level == null || !this.formed) {
            return new RocketFlightValidator.VehicleSnapshot(List.of(), 0L, 0L, null);
        }
        RocketPadSummary summary = this.scanRocketOnPad();
        List<ModularRocketPartBlockEntity> entities = new ArrayList<>(summary.parts().size());
        for (MountedRocketPart part : summary.parts()) {
            if (this.level.isLoaded(part.pos())
                    && this.level.getBlockEntity(part.pos()) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                entities.add(partBe);
            }
        }
        return this.buildSnapshotFromEntities(entities, summary.currentFuelDroplets(), summary.currentEnergy());
    }

    private RocketFlightValidator.VehicleSnapshot buildSnapshotFromEntities(
            List<ModularRocketPartBlockEntity> entities,
            long currentFuel,
            long currentEnergy
    ) {
        List<RocketFlightValidator.PartSnapshot> snapshots = new ArrayList<>(entities.size());
        for (ModularRocketPartBlockEntity partBe : entities) {
            snapshots.add(RocketFlightValidator.PartSnapshot.fromParts(
                    partBe.getConfig(),
                    partBe.getStats(),
                    partBe.getIntegrity(),
                    partBe.getComposition()
            ));
        }
        net.minecraft.world.level.material.Fluid loadedFluid = (currentFuel > 0L && !this.rocketFuelVariant.isBlank())
                ? this.rocketFuelVariant.getFluid()
                : null;
        return new RocketFlightValidator.VehicleSnapshot(snapshots, currentFuel, currentEnergy, loadedFluid);
    }

    /**
     * Compiles the live {@link RocketAssemblyGraph} from all modular rocket parts currently mounted
     * on this formed launch pad.
     */
    public RocketAssemblyGraphBuilder.BuildResult compileCurrentPadGraph() {
        if (this.level == null || !this.formed) {
            return new RocketAssemblyGraphBuilder.BuildResult(
                    RocketAssemblyGraph.EMPTY,
                    List.of(),
                    0.0,
                    RocketAssemblyGraphBuilder.maxMassKgForPad(this.platformSize)
            );
        }
        List<ModularRocketPartBlockEntity> entities = this.collectPadPartEntities();
        return RocketAssemblyGraphBuilder.buildFromPad(
                this.getPadCenterPos(),
                entities,
                this.platformSize,
                this.getActiveBlueprint(),
                this.isRocketAssembled() ? this.stageFuelDroplets : Map.of(),
                this.isRocketAssembled() ? this.boosterFuelDroplets : Map.of(),
                this.isRocketAssembled() ? this.stageOxidizerDroplets : Map.of(),
                this.isRocketAssembled() ? this.boosterOxidizerDroplets : Map.of(),
                this.selectedCrossfeed
        );
    }

    /**
     * Evaluates the currently mounted rocket on this pad against {@code destination} using
     * multi-stage {@link RocketFlightValidator#evaluateGraph} physics.
     */
    public RocketFlightValidator.GraphFlightValidationReport evaluateGraphFlight(PlanetaryEnvironment destination) {
        PlanetaryEnvironment origin = PlanetaryEnvironment.fromLevel(this.level);
        RocketAssemblyGraphBuilder.BuildResult build = this.compileCurrentPadGraph();
        long energy = this.isRocketAssembled() ? this.rocketEnergy : 0L;
        return RocketFlightValidator.evaluateGraph(
                build.graph(), origin, destination, build.padMaxMassKg(), energy, this.resolveDifficulty()
        );
    }

    /**
     * Evaluates the currently mounted rocket on this pad against {@code destination} using
     * emergent aerospace physics ({@link RocketFlightValidator}).
     */
    public RocketFlightValidator.FlightValidationReport evaluateFlight(PlanetaryEnvironment destination) {
        return this.evaluateGraphFlight(destination).summary();
    }

    private List<ModularRocketPartBlockEntity> collectPadPartEntities() {
        if (this.level == null || !this.formed) {
            return List.of();
        }
        List<ModularRocketPartBlockEntity> found = new ArrayList<>();
        if (this.isRocketAssembled()) {
            for (BlockPos partPos : this.assembledRocketParts) {
                if (this.level.isLoaded(partPos)
                        && this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                        && !partBe.isRemoved()) {
                    found.add(partBe);
                }
            }
            return found;
        }
        PlatformBlueprint blueprint = this.getActiveBlueprint();
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        int minX = blueprint.clearanceMin().getX();
        int maxX = blueprint.clearanceMax().getX();
        int minZ = blueprint.clearanceMin().getZ();
        int maxZ = blueprint.clearanceMax().getZ();
        int maxScanY = Math.min(this.level.getMaxBuildHeight() - 1 - padCenter.getY(), Math.max(blueprint.maxY() + 24, 32));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int ly = 1; ly <= maxScanY; ly++) {
            for (int lx = minX; lx <= maxX; lx++) {
                for (int lz = minZ; lz <= maxZ; lz++) {
                    BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(lx, ly, lz));
                    cursor.set(worldPos);
                    if (!this.level.isLoaded(cursor)) {
                        continue;
                    }
                    if (this.level.getBlockEntity(cursor) instanceof ModularRocketPartBlockEntity partBe && !partBe.isRemoved()) {
                        found.add(partBe);
                    }
                }
            }
        }
        return found;
    }

    /**
     * Executes an automated telemetry probe sortie for an assembled rocket on this pad carrying
     * {@code science_*} modules and a {@code BLANK_DATA_DRIVE}. Validates emergent flight physics
     * via {@link RocketFlightValidator}: if thermal/pressure/acid limits are exceeded and a
     * {@code science_flight_recorder} is mounted, records a <b>+200%</b> {@code THERMAL_FAILURE}
     * black-box drive!
     */
    public dev.galacticraft.mod.content.entity.orbital.FlightTelemetryEngine.ProbeMissionResult executeTelemetryProbeSortie(
            PlanetaryEnvironment destination,
            @Nullable dev.galacticraft.api.universe.celestialbody.CelestialBody<?, ?> destinationBody,
            @Nullable ServerPlayer operator
    ) {
        if (!(this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) || !this.formed) {
            return new dev.galacticraft.mod.content.entity.orbital.FlightTelemetryEngine.ProbeMissionResult(
                    ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, "Pad not formed");
        }
        RocketPadSummary summary = this.scanRocketOnPad();
        List<String> scienceModules = new ArrayList<>();
        ModularRocketPartBlockEntity driveCarrier = null;
        for (MountedRocketPart part : summary.parts()) {
            if (this.level.isLoaded(part.pos())
                    && this.level.getBlockEntity(part.pos()) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()
                    && partBe.isSciencePayloadModule()) {
                scienceModules.add(partBe.getConfig().familyId());
                if (driveCarrier == null && partBe.getScienceDrive().is(dev.galacticraft.mod.content.item.GCItems.BLANK_DATA_DRIVE)) {
                    driveCarrier = partBe;
                }
            }
        }

        ItemStack inputDrive = driveCarrier != null ? driveCarrier.getScienceDrive() : ItemStack.EMPTY;
        if (inputDrive.isEmpty() && operator != null) {
            for (int i = 0; i < operator.getInventory().getContainerSize(); i++) {
                ItemStack s = operator.getInventory().getItem(i);
                if (s.is(dev.galacticraft.mod.content.item.GCItems.BLANK_DATA_DRIVE)) {
                    inputDrive = s.copyWithCount(1);
                    if (!operator.isCreative()) {
                        s.shrink(1);
                    }
                    break;
                }
            }
        }

        RocketFlightValidator.FlightValidationReport report = this.evaluateFlight(destination);
        boolean thermalOrStructuralFailure = !report.thermalSafe() || !report.pressureSafe() || report.acidHazard();

        var result = dev.galacticraft.mod.content.entity.orbital.FlightTelemetryEngine.executeProbeMission(
                serverLevel,
                destination,
                destinationBody,
                scienceModules,
                inputDrive,
                thermalOrStructuralFailure,
                this.getPadCenterPos()
        );

        if (driveCarrier != null && result.hasRecordedDrive()) {
            driveCarrier.setScienceDrive(result.recordedDrive());
        } else if (result.hasRecordedDrive()) {
            if (operator != null) {
                if (!operator.getInventory().add(result.recordedDrive().copy())) {
                    operator.drop(result.recordedDrive().copy(), false);
                }
            } else {
                Block.popResource(serverLevel, this.getPadCenterPos().above(), result.recordedDrive().copy());
            }
        }
        if (!result.orbitalSurveyMap().isEmpty()) {
            if (operator != null && !operator.getInventory().add(result.orbitalSurveyMap().copy())) {
                operator.drop(result.orbitalSurveyMap().copy(), false);
            } else if (operator == null) {
                Block.popResource(serverLevel, this.getPadCenterPos().above(), result.orbitalSurveyMap().copy());
            }
        }
        if (!result.harvestedSample().isEmpty()) {
            if (operator != null && !operator.getInventory().add(result.harvestedSample().copy())) {
                operator.drop(result.harvestedSample().copy(), false);
            } else if (operator == null) {
                Block.popResource(serverLevel, this.getPadCenterPos().above(), result.harvestedSample().copy());
            }
        }
        return result;
    }

    /**
     * Applies environmental stress (thermal overload, hyperbaric pressure, and Venusian sulfuric
     * acid corrosion) for {@code exposureSeconds} to all mounted parts on this platform.
     *
     * @return Minimum resulting integrity fraction across all mounted parts ({@code 0.0..1.0}).
     */
    public double applyEnvironmentalWearToMountedParts(PlanetaryEnvironment env, double exposureSeconds) {
        if (this.level == null || this.level.isClientSide || !this.formed || exposureSeconds <= 0.0) {
            return 1.0;
        }
        double minFrac = 1.0;
        boolean changed = false;
        List<MountedRocketPart> parts = this.scanRocketOnPad().parts();
        for (MountedRocketPart part : parts) {
            if (this.level.isLoaded(part.pos())
                    && this.level.getBlockEntity(part.pos()) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                RocketFlightValidator.PartSnapshot snap = RocketFlightValidator.PartSnapshot.fromParts(
                        partBe.getConfig(),
                        partBe.getStats(),
                        partBe.getIntegrity(),
                        partBe.getComposition()
                );
                dev.galacticraft.api.difficulty.GCModDifficulty difficulty = this.level instanceof ServerLevel sl
                        ? dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(sl).getDifficulty()
                        : dev.galacticraft.api.difficulty.GCModDifficulty.NORMAL;
                double wear = RocketFlightValidator.computeEnvironmentalWearPerSecond(snap, env, difficulty) * exposureSeconds;
                if (wear > 0.0) {
                    PartIntegrity updated = partBe.damageIntegrity(wear);
                    minFrac = Math.min(minFrac, updated.fraction());
                    changed = true;
                } else {
                    PartIntegrity current = partBe.getIntegrity();
                    minFrac = Math.min(minFrac, current != null ? current.fraction() : 1.0);
                }
            }
        }
        if (changed) {
            this.sync();
        }
        return minFrac;
    }

    private void tickPlatformEnergyTransfer(Level level) {
        if (!this.rocketAssembled || this.platformEnergy <= 0L) {
            return;
        }
        PlatformUpgradeTier powerTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.POWER_LOGISTICS);
        long transferRate = PlatformUpgradeBonuses.powerTransferRatePerTick(powerTier);
        if (transferRate <= 0L) {
            return;
        }
        long rocketCap = this.getAssembledEnergyCapacity();
        long space = Math.max(0L, rocketCap - this.rocketEnergy);
        if (space <= 0L) {
            return;
        }
        long moved = Math.min(transferRate, Math.min(this.platformEnergy, space));
        if (moved > 0L) {
            this.platformEnergy -= moved;
            this.rocketEnergy += moved;
            this.setChanged();
            this.treTransferSyncTick++;
            if (this.treTransferSyncTick >= 5 || this.platformEnergy == 0L || this.rocketEnergy >= rocketCap) {
                this.treTransferSyncTick = 0;
                this.sync();
            }
        }
    }

    private void tickTelemetryForecast(ServerLevel serverLevel) {
        if (((serverLevel.getGameTime() + this.worldPosition.asLong()) % 20L) != 0L) {
            return;
        }
        PlatformUpgradeTier telemetryTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY);
        int maxCat = PlatformUpgradeBonuses.maxForecastDisasterCategory(telemetryTier);
        String nextSummary = "";
        int nextCat = 0;
        if (maxCat > 0) {
            GCModDifficulty diff = DifficultyProfileSavedData.get(serverLevel).getDifficulty();
            boolean hideRawCountdown = diff == GCModDifficulty.HARDCORE;
            java.util.Optional<DisasterSnapshot> snapOpt = DisasterQuery.active(serverLevel)
                    .or(() -> DisasterQuery.forecast(serverLevel));
            if (snapOpt.isPresent()) {
                DisasterSnapshot snap = snapOpt.get();
                int resolvedCat = resolveDisasterCategory(serverLevel, snap);
                if (resolvedCat <= maxCat) {
                    nextCat = resolvedCat;
                    String phaseTag = snap.phase() == DisasterPhase.ACTIVE ? "ATIVO" : "PREV";
                    String name = snap.disasterId().getPath().replace('_', ' ');
                    if (hideRawCountdown) {
                        nextSummary = String.format(Locale.ROOT, "CAT %d · %s (%s)", resolvedCat, name, phaseTag);
                    } else {
                        int remSec = Math.max(0, snap.ticksRemaining() / 20);
                        nextSummary = String.format(Locale.ROOT, "CAT %d · %s (%s %ds)", resolvedCat, name, phaseTag, remSec);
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

    private static int resolveDisasterCategory(ServerLevel serverLevel, DisasterSnapshot snap) {
        for (var inst : PlanetaryDisasterSavedData.get(serverLevel).getInstances()) {
            if (inst.disasterId.equals(snap.disasterId())) {
                return DisasterIntensityCategory.fromScale(inst.intensityScale).tier();
            }
        }
        return switch (snap.severity()) {
            case MODERATE -> 2;
            case HIGH -> 3;
            case EXTREME -> 4;
        };
    }

    private void tickAssembledRocket(Level level) {
        if (!this.rocketAssembled || this.tearingDownRocket || (level.getGameTime() % 20L) != 0L) {
            return;
        }
        boolean modified = false;
        this.assembledRocketParts.removeIf(partPos -> {
            if (!level.isLoaded(partPos)) {
                return false;
            }
            return !(level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe) || partBe.isRemoved();
        });
        if (this.assembledRocketParts.isEmpty()) {
            this.rocketAssembled = false;
            this.rocketFuelDroplets = 0L;
            this.rocketEnergy = 0L;
            this.rocketOxygenDroplets = 0L;
            if (!this.isRocketCargoEmpty()) {
                Containers.dropContents(level, this.getPadCenterPos().above(), this.rocketCargo);
            }
            this.rocketCargo.clearContent();
            this.sync();
            return;
        }

        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(level);
        double solarFactor = env.solarIrradianceFactor();
        RocketPadSummary summary = this.scanRocketOnPad();
        long clampedFuel = Math.min(this.rocketFuelDroplets, summary.totalFuelDroplets());
        long clampedEnergy = Math.min(this.rocketEnergy, summary.energyCapacity());
        long clampedOxygen = Math.min(this.rocketOxygenDroplets, summary.oxygenCapacityDroplets());
        if (clampedFuel != this.rocketFuelDroplets || clampedEnergy != this.rocketEnergy || clampedOxygen != this.rocketOxygenDroplets) {
            this.rocketFuelDroplets = clampedFuel;
            this.rocketEnergy = clampedEnergy;
            this.rocketOxygenDroplets = clampedOxygen;
            modified = true;
        }

        // Gather live part block entities for composition-aware power, cryocooler, boil-off, and environmental wear
        List<ModularRocketPartBlockEntity> liveParts = new ArrayList<>(this.assembledRocketParts.size());
        boolean hasCryocooler = false;
        boolean hasSuperfluidCryo2k = false;
        long generatedEnergy = 0L;
        boolean sunny = level.isDay() && !level.isRaining();

        for (BlockPos partPos : this.assembledRocketParts) {
            if (!level.isLoaded(partPos)) {
                continue;
            }
            if (!(level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe) || partBe.isRemoved()) {
                continue;
            }
            liveParts.add(partBe);
            RocketPartConfig cfg = partBe.getConfig();
            RocketPartComposition comp = partBe.getComposition();

            if (PropellantType.isCryocoolerModule(cfg)
                    || (comp != null && comp.hasTrait(RocketMaterialTrait.ACTIVE_ZERO_BOILOFF))) {
                hasCryocooler = true;
            }
            if (comp != null && comp.hasTrait(RocketMaterialTrait.SUPERFLUID_CRYO_2K)) {
                hasSuperfluidCryo2k = true;
            }

            long partGen = RocketPartCostCalculator.calculateEnergyGenerationPerTick(cfg, comp);
            if (partGen > 0L) {
                boolean isSolar = cfg.familyId().contains("power_solar_array");
                if (isSolar) {
                    long aneutronic = (comp != null && comp.hasTrait(RocketMaterialTrait.ANEUTRONIC_BOARD_REACTOR))
                            ? RocketPartCostCalculator.ANEUTRONIC_BOARD_REACTOR_GEN_PER_TICK
                            : 0L;
                    long solarOnly = Math.max(0L, partGen - aneutronic);
                    generatedEnergy += aneutronic * 20L;
                    if (sunny && level.canSeeSky(partPos.above(Math.max(1, cfg.heightBlocks())))) {
                        generatedEnergy += Math.round(solarOnly * solarFactor * 20.0);
                    }
                } else {
                    generatedEnergy += partGen * 20L;
                }
            }

            // Apply continuous environmental integrity wear on extreme planets (mitigated by Safety Mk I-III)
            RocketFlightValidator.PartSnapshot partSnap = RocketFlightValidator.PartSnapshot.fromParts(
                    cfg, partBe.getStats(), partBe.getIntegrity(), comp
            );
            dev.galacticraft.api.difficulty.GCModDifficulty diff = level instanceof ServerLevel sl
                    ? dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(sl).getDifficulty()
                    : dev.galacticraft.api.difficulty.GCModDifficulty.NORMAL;
            PlatformUpgradeTier safetyTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.SAFETY);
            double envWearMult = PlatformUpgradeBonuses.environmentalWearRemainingMultiplier(safetyTier);
            double wearPerSec = RocketFlightValidator.computeEnvironmentalWearPerSecond(partSnap, env, diff) * envWearMult;
            if (wearPerSec > 0.0) {
                partBe.damageIntegrity(wearPerSec);
                modified = true;
            }
        }

        // Automatic on-pad Maintenance repair (Mk I: 90%, Mk II: 100%, Mk III: 3x / Horizontal 6x)
        PlatformUpgradeTier maintenanceTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.MAINTENANCE);
        if (maintenanceTier != null && !this.isLaunchSequenceActive()) {
            double repairRate = PlatformUpgradeBonuses.repairRatePerSecond(this.platformType, maintenanceTier);
            double repairCeiling = PlatformUpgradeBonuses.repairCeilingFraction(maintenanceTier);
            boolean repairedAny = false;
            BlockPos lastRepairedPos = null;
            for (ModularRocketPartBlockEntity partBe : liveParts) {
                PartIntegrity before = partBe.getIntegrity();
                PartIntegrity after = before.repair(repairRate, repairCeiling);
                if (after.currentIntegrity() > before.currentIntegrity() + 1.0E-6) {
                    partBe.setIntegrity(after);
                    repairedAny = true;
                    lastRepairedPos = partBe.getBlockPos();
                    modified = true;
                }
            }
            if (repairedAny && level instanceof ServerLevel serverLevel && lastRepairedPos != null) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        lastRepairedPos.getX() + 0.5, lastRepairedPos.getY() + 0.6, lastRepairedPos.getZ() + 0.5,
                        6, 0.45, 0.35, 0.45, 0.06);
                if ((level.getGameTime() % 60L) == 0L) {
                    serverLevel.playSound(null, lastRepairedPos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.30F, 1.45F);
                }
            }
        }

        if (generatedEnergy > 0L && this.rocketEnergy < summary.energyCapacity()) {
            long nextEnergy = Math.min(summary.energyCapacity(), this.rocketEnergy + generatedEnergy);
            if (nextEnergy != this.rocketEnergy) {
                this.rocketEnergy = nextEnergy;
                modified = true;
            }
        }

        // Active Pad Subcooling 2K: consumes pad (or rocket) TRE to suppress cryogenic boil-off to 0%
        if (this.subcooling2KEnabled && !hasSuperfluidCryo2k
                && (this.rocketFuelDroplets > 0L || this.rocketOxidizerDroplets > 0L)) {
            if (this.platformEnergy >= SUBCOOLING_2K_ENERGY_PER_SEC) {
                this.platformEnergy -= SUBCOOLING_2K_ENERGY_PER_SEC;
                hasSuperfluidCryo2k = true;
                modified = true;
            } else if (this.rocketEnergy >= SUBCOOLING_2K_ENERGY_PER_SEC) {
                this.rocketEnergy -= SUBCOOLING_2K_ENERGY_PER_SEC;
                hasSuperfluidCryo2k = true;
                modified = true;
            }
            if (hasSuperfluidCryo2k && level instanceof ServerLevel serverLevel) {
                BlockPos pc = this.getPadCenterPos();
                double spread = Math.max(1.0, this.platformSize.padDeckWidth() * 0.25);
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, pc.getX() + 0.5, pc.getY() + 1.2, pc.getZ() + 0.5, 4, spread, 0.35, spread, 0.01);
            }
        }

        // Cryogenic boil-off & active cryocooler electrical draw (1 second step = 20 ticks)
        if (this.rocketFuelDroplets > 0L && !this.rocketFuelVariant.isBlank()
                && PropellantType.isCryogenicFluid(this.rocketFuelVariant.getFluid())) {
            boolean cryocoolerPowered = false;
            if (hasCryocooler && !hasSuperfluidCryo2k) {
                long cryocoolerCostPerSec = RocketFlightValidator.CRYOCOOLER_DRAW_GJ_PER_TICK * 20L;
                if (this.rocketEnergy >= cryocoolerCostPerSec) {
                    this.rocketEnergy -= cryocoolerCostPerSec;
                    cryocoolerPowered = true;
                    modified = true;
                }
            }

            RocketFlightValidator.VehicleSnapshot snap = this.buildSnapshotFromEntities(
                    liveParts, this.rocketFuelDroplets, this.rocketEnergy
            );
            PlatformUpgradeTier propellantTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.PROPELLANT);
            double boilOffMult = PlatformUpgradeBonuses.boilOffRemainingMultiplier(propellantTier);
            double boilPerMin = RocketFlightValidator.computeVehicleBoilOffDropletsPerMinute(
                    snap.parts(),
                    this.rocketFuelVariant.getFluid(),
                    PropellantType.fromFluid(this.rocketFuelVariant.getFluid()),
                    this.rocketFuelDroplets,
                    env.meanTempKelvin(),
                    hasCryocooler,
                    cryocoolerPowered,
                    hasSuperfluidCryo2k
            ) * boilOffMult;
            if (propellantTier != null && level instanceof ServerLevel serverLevel) {
                BlockPos pc = this.getPadCenterPos();
                double spread = Math.max(1.0, this.platformSize.padDeckWidth() * 0.25);
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, pc.getX() + 0.5, pc.getY() + 1.2, pc.getZ() + 0.5, 4, spread, 0.35, spread, 0.01);
            }
            if (boilPerMin > 0.0) {
                this.pendingBoilOffFraction += boilPerMin / 60.0;
                long wholeLoss = (long) Math.floor(this.pendingBoilOffFraction);
                if (wholeLoss > 0L) {
                    this.pendingBoilOffFraction -= wholeLoss;
                    this.consumeBoilOffDroplets(wholeLoss);
                    modified = true;
                }
            }
        }

        // Independent cryogenic oxidizer (LOX) boil-off on bipropellant stages & boosters
        if (this.rocketOxidizerDroplets > 0L) {
            boolean oxCryoFound = false;
            Fluid oxCryoFluid = GCFluids.LIQUID_OXYGEN;
            for (FluidVariant fv : this.stageOxidizerVariants.values()) {
                if (fv != null && !fv.isBlank() && PropellantType.isCryogenicFluid(fv.getFluid())) {
                    oxCryoFound = true;
                    oxCryoFluid = fv.getFluid();
                    break;
                }
            }
            if (!oxCryoFound) {
                for (RocketStageNode stage : this.assemblyGraph.stages()) {
                    if (!stage.decoupled() && stage.currentOxidizerDroplets() > 0L) {
                        Fluid defOx = resolvePropellantById(stage.propellantId()).defaultOxidizerFluid();
                        if (PropellantType.isCryogenicFluid(defOx)) {
                            oxCryoFound = true;
                            oxCryoFluid = defOx;
                            break;
                        }
                    }
                }
            }
            if (oxCryoFound) {
                boolean cryocoolerPowered = hasCryocooler && !hasSuperfluidCryo2k
                        && this.rocketEnergy >= RocketFlightValidator.CRYOCOOLER_DRAW_GJ_PER_TICK * 20L;
                RocketFlightValidator.VehicleSnapshot snap = this.buildSnapshotFromEntities(
                        liveParts, this.rocketFuelDroplets, this.rocketEnergy
                );
                PlatformUpgradeTier propellantTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.PROPELLANT);
                double boilOffMult = PlatformUpgradeBonuses.boilOffRemainingMultiplier(propellantTier);
                double oxBoilPerMin = RocketFlightValidator.computeVehicleBoilOffDropletsPerMinute(
                        snap.parts(),
                        oxCryoFluid,
                        PropellantType.fromFluid(oxCryoFluid),
                        this.rocketOxidizerDroplets,
                        env.meanTempKelvin(),
                        hasCryocooler,
                        cryocoolerPowered,
                        hasSuperfluidCryo2k
                ) * boilOffMult;
                if (oxBoilPerMin > 0.0) {
                    this.pendingOxidizerBoilOffFraction += oxBoilPerMin / 60.0;
                    long oxWholeLoss = (long) Math.floor(this.pendingOxidizerBoilOffFraction);
                    if (oxWholeLoss > 0L) {
                        this.pendingOxidizerBoilOffFraction -= oxWholeLoss;
                        this.consumeOxidizerBoilOffDroplets(oxWholeLoss);
                        modified = true;
                    }
                }
            }
        }

        if (modified) {
            this.sync();
        }
    }

    private void consumeOxidizerBoilOffDroplets(long wholeLoss) {
        if (wholeLoss <= 0L) {
            return;
        }
        long remaining = wholeLoss;
        for (Map.Entry<Integer, Long> entry : this.stageOxidizerDroplets.entrySet()) {
            if (remaining <= 0L) {
                break;
            }
            FluidVariant fv = this.stageOxidizerVariants.get(entry.getKey());
            if (fv != null && !fv.isBlank() && !PropellantType.isCryogenicFluid(fv.getFluid())) {
                continue;
            }
            long avail = entry.getValue();
            if (avail > 0L) {
                long take = Math.min(avail, remaining);
                entry.setValue(avail - take);
                remaining -= take;
            }
        }
        for (Map.Entry<String, Long> entry : this.boosterOxidizerDroplets.entrySet()) {
            if (remaining <= 0L) {
                break;
            }
            FluidVariant fv = this.boosterOxidizerVariants.get(entry.getKey());
            if (fv != null && !fv.isBlank() && !PropellantType.isCryogenicFluid(fv.getFluid())) {
                continue;
            }
            long avail = entry.getValue();
            if (avail > 0L) {
                long take = Math.min(avail, remaining);
                entry.setValue(avail - take);
                remaining -= take;
            }
        }
        this.recomputeAggregateFuelAndGraph();
    }

    private void consumeBoilOffDroplets(long wholeLoss) {
        if (wholeLoss <= 0L) {
            return;
        }
        if (this.stageFuelDroplets.isEmpty() && this.boosterFuelDroplets.isEmpty()) {
            this.rocketFuelDroplets = Math.max(0L, this.rocketFuelDroplets - wholeLoss);
            return;
        }
        long remaining = wholeLoss;
        for (Map.Entry<Integer, Long> entry : this.stageFuelDroplets.entrySet()) {
            if (remaining <= 0L) {
                break;
            }
            long avail = entry.getValue();
            if (avail > 0L) {
                long take = Math.min(avail, remaining);
                entry.setValue(avail - take);
                remaining -= take;
            }
        }
        for (Map.Entry<String, Long> entry : this.boosterFuelDroplets.entrySet()) {
            if (remaining <= 0L) {
                break;
            }
            long avail = entry.getValue();
            if (avail > 0L) {
                long take = Math.min(avail, remaining);
                entry.setValue(avail - take);
                remaining -= take;
            }
        }
        this.recomputeAggregateFuelAndGraph();
    }

    /**
     * Recompiles the cached {@link RocketAssemblyGraph} from mounted pad parts and refreshes the
     * per-stage {@link CombinedStorage} routing table.
     */
    public void rebuildAssemblyGraph() {
        if (this.level == null || !this.isRocketAssembled()) {
            this.assemblyGraph = RocketAssemblyGraph.EMPTY;
            this.rebuildFluidStorage();
            return;
        }
        RocketAssemblyGraphBuilder.BuildResult built = this.compileCurrentPadGraph();
        this.assemblyGraph = built.graph();
        // Clamp existing stage/booster fuel & oxidizer records to compiled capacities
        for (RocketStageNode stage : this.assemblyGraph.stages()) {
            long cur = Math.clamp(this.stageFuelDroplets.getOrDefault(stage.stageIndex(), 0L), 0L, stage.fuelCapacityDroplets());
            this.stageFuelDroplets.put(stage.stageIndex(), cur);
            long curOx = Math.clamp(this.stageOxidizerDroplets.getOrDefault(stage.stageIndex(), 0L), 0L, stage.oxidizerCapacityDroplets());
            this.stageOxidizerDroplets.put(stage.stageIndex(), curOx);
            for (RadialBoosterGroup group : stage.radialGroups()) {
                long gCur = Math.clamp(
                        this.boosterFuelDroplets.getOrDefault(group.groupId(), group.solidBooster() ? group.fuelCapacityDroplets() : 0L),
                        0L,
                        group.fuelCapacityDroplets()
                );
                this.boosterFuelDroplets.put(group.groupId(), gCur);
                long gCurOx = Math.clamp(
                        this.boosterOxidizerDroplets.getOrDefault(group.groupId(), 0L),
                        0L,
                        group.oxidizerCapacityDroplets()
                );
                this.boosterOxidizerDroplets.put(group.groupId(), gCurOx);
            }
        }
        this.recomputeAggregateFuelAndGraph();
        this.rebuildFluidStorage();
    }

    private void recomputeAggregateFuelAndGraph() {
        long sum = 0L;
        long oxSum = 0L;
        if (!this.assemblyGraph.isEmpty()) {
            List<RocketStageNode> updatedStages = new ArrayList<>(this.assemblyGraph.stages().size());
            for (RocketStageNode stage : this.assemblyGraph.stages()) {
                long sFuel = Math.clamp(this.stageFuelDroplets.getOrDefault(stage.stageIndex(), 0L), 0L, stage.fuelCapacityDroplets());
                long sOx = Math.clamp(this.stageOxidizerDroplets.getOrDefault(stage.stageIndex(), 0L), 0L, stage.oxidizerCapacityDroplets());
                sum += sFuel;
                oxSum += sOx;
                List<RadialBoosterGroup> updatedGroups = new ArrayList<>(stage.radialGroups().size());
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    long gFuel = Math.clamp(
                            this.boosterFuelDroplets.getOrDefault(group.groupId(), group.currentFuelDroplets()),
                            0L,
                            group.fuelCapacityDroplets()
                    );
                    long gOx = Math.clamp(
                            this.boosterOxidizerDroplets.getOrDefault(group.groupId(), group.currentOxidizerDroplets()),
                            0L,
                            group.oxidizerCapacityDroplets()
                    );
                    sum += gFuel;
                    oxSum += gOx;
                    updatedGroups.add(group.withCurrentPropellants(gFuel, gOx));
                }
                updatedStages.add(new RocketStageNode(
                        stage.stageIndex(),
                        stage.decouplerRelativePos(),
                        stage.hotStaging(),
                        stage.propellantId(),
                        stage.fuelCapacityDroplets(),
                        sFuel,
                        stage.oxidizerCapacityDroplets(),
                        sOx,
                        stage.commonBulkhead(),
                        stage.coreParts(),
                        updatedGroups,
                        stage.decoupled()
                ));
            }
            this.assemblyGraph = new RocketAssemblyGraph(
                    updatedStages,
                    this.assemblyGraph.crewSeats(),
                    this.assemblyGraph.totalHeightBlocks(),
                    this.assemblyGraph.maxRadiusBlocks(),
                    this.assemblyGraph.hasLandingGear(),
                    this.assemblyGraph.hasLesAbort(),
                    this.assemblyGraph.hasFairing()
            );
            this.rocketFuelDroplets = sum;
            this.rocketOxidizerDroplets = oxSum;
        }
    }

    private void rebuildFluidStorage() {
        List<Storage<FluidVariant>> storages = new ArrayList<>();
        boolean addedStageTank = false;
        if (!this.assemblyGraph.isEmpty()) {
            for (RocketStageNode stage : this.assemblyGraph.stages()) {
                if (!stage.decoupled()) {
                    PropellantType prop = resolvePropellantById(stage.propellantId());
                    if (prop != PropellantType.SOLID && stage.fuelCapacityDroplets() > 0L) {
                        java.util.EnumSet<PropellantType> tankProps = java.util.EnumSet.noneOf(PropellantType.class);
                        for (var part : stage.coreParts()) {
                            if (part.stats().fuelCapacityDroplets() > 0L && part.config().category() == RocketPartCategory.TANK) {
                                tankProps.add(PropellantType.forTank(part.config()));
                            }
                        }
                        storages.add(new StagePropellantSlotStorage(stage.stageIndex(), prop, tankProps, stage.fuelCapacityDroplets()));
                        addedStageTank = true;
                    }
                    if (prop != PropellantType.SOLID && stage.oxidizerCapacityDroplets() > 0L) {
                        storages.add(new StageOxidizerSlotStorage(stage.stageIndex(), prop, stage.oxidizerCapacityDroplets()));
                        addedStageTank = true;
                    }
                }
                for (RadialBoosterGroup group : stage.radialGroups()) {
                    if (!group.decoupled() && !group.solidBooster()) {
                        PropellantType gProp = resolvePropellantById(group.propellantId());
                        if (group.fuelCapacityDroplets() > 0L) {
                            storages.add(new BoosterPropellantSlotStorage(group.groupId(), gProp, group.fuelCapacityDroplets()));
                            addedStageTank = true;
                        }
                        if (group.oxidizerCapacityDroplets() > 0L) {
                            storages.add(new BoosterOxidizerSlotStorage(group.groupId(), gProp, group.oxidizerCapacityDroplets()));
                            addedStageTank = true;
                        }
                    }
                }
            }
        }
        if (!addedStageTank) {
            storages.add(this.rocketFuelStorage);
        }
        storages.add(this.rocketOxygenStorage);
        this.rocketCombinedFluidStorage = new CombinedStorage<>(storages);
    }

    private void registerAssembledRocketParts(List<BlockPos> newlyBuiltParts) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        // Unify any previously existing parts on the pad plus all newly built parts into one structure
        if (!this.rocketAssembled) {
            RocketPadSummary existing = this.scanRocketOnPad();
            for (MountedRocketPart mounted : existing.parts()) {
                BlockPos pos = mounted.pos().immutable();
                if (!this.assembledRocketParts.contains(pos)) {
                    this.assembledRocketParts.add(pos);
                }
                if (this.level.getBlockEntity(pos) instanceof ModularRocketPartBlockEntity partBe && !partBe.isRemoved()) {
                    partBe.setAssembledTerminalPos(this.worldPosition);
                }
            }
        }
        for (BlockPos pos : newlyBuiltParts) {
            BlockPos immutable = pos.immutable();
            if (!this.assembledRocketParts.contains(immutable)) {
                this.assembledRocketParts.add(immutable);
            }
            if (this.level.getBlockEntity(immutable) instanceof ModularRocketPartBlockEntity partBe && !partBe.isRemoved()) {
                partBe.setAssembledTerminalPos(this.worldPosition);
            }
        }
        this.rocketAssembled = !this.assembledRocketParts.isEmpty();
        this.rebuildAssemblyGraph();
    }

    /**
     * Computes progressive Survival assembly welding duration (in ticks) for a single modular part,
     * scaled monotonically by its dry mass and diameter complexity.
     */
    public static int computeStepAssemblyTicks(RocketPartConfig config, RocketPartStats stats) {
        double massComponent = stats != null ? (stats.dryWeightKg() / 600.0) : 0.0;
        int raw = 16 + (int) Math.round(massComponent) + Math.max(1, config.diameter()) * 2;
        return Math.clamp(raw, 16, 80);
    }

    /**
     * Computes progressive assembly duration for this platform, stacking Horizontal hangar natural speed
     * ({@code 1.5x}) with operational {@code ASSEMBLY Mk I-III} ({@code +35% / +75% / +140%}).
     */
    public int computeEffectiveStepAssemblyTicks(RocketPartConfig config, RocketPartStats stats) {
        return PlatformUpgradeBonuses.scaleAssemblyStepTicks(
                computeStepAssemblyTicks(config, stats),
                this.platformType,
                this.getOperationalUpgradeTier(PlatformUpgradeFamily.ASSEMBLY)
        );
    }

    private void tickProgressiveAssembly(Level level) {
        if (this.pendingAssemblySteps.isEmpty()) {
            return;
        }
        PendingAssemblyStep current = this.pendingAssemblySteps.get(0);
        this.assemblyStepElapsedTicks++;
        this.assemblyTotalElapsedTicks++;

        // Welding spark & smoke particles + laser ring pulses (Assembly Mk III) while gantry builds the current module
        if (level instanceof ServerLevel serverLevel) {
            PlatformUpgradeTier assemblyTier = this.getOperationalUpgradeTier(PlatformUpgradeFamily.ASSEMBLY);
            if ((this.assemblyTotalElapsedTicks % 4) == 0) {
                BlockPos target = current.worldPos();
                double cx = target.getX() + 0.5;
                double cy = target.getY() + 0.6;
                double cz = target.getZ() + 0.5;
                int sparkCount = assemblyTier != null ? (5 + assemblyTier.level() * 3) : 5;
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, sparkCount, 0.45, 0.35, 0.45, 0.08);
                serverLevel.sendParticles(ParticleTypes.SMOKE, cx, cy + 0.2, cz, 2, 0.30, 0.25, 0.30, 0.02);
                if (assemblyTier == PlatformUpgradeTier.MK3) {
                    serverLevel.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.4, cz, 4, 0.75, 0.25, 0.75, 0.02);
                }
            }
            if ((this.assemblyTotalElapsedTicks % 12) == 1) {
                float pitch = assemblyTier == PlatformUpgradeTier.MK3 ? 1.75F : 1.35F;
                level.playSound(null, current.worldPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.35F, pitch);
            }
        }

        if (this.assemblyStepElapsedTicks >= current.durationTicks()) {
            this.pendingAssemblySteps.remove(0);
            this.assemblyStepElapsedTicks = 0;
            this.assemblyCompletedSteps++;

            BlockPos placed = this.placePartStackAt(
                    current.worldPos(), current.facing(), current.partStack(),
                    current.visualOffsetX(), current.visualOffsetZ(), current.horizontal()
            );
            if (placed != null) {
                this.registerAssembledRocketParts(List.of(placed));
                level.playSound(null, placed, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.75F, 1.15F);
            } else {
                // Spot became obstructed mid-assembly: refund item safely instead of voiding
                Block.popResource(level, this.worldPosition.above(), current.partStack().copy());
            }

            if (this.pendingAssemblySteps.isEmpty()) {
                this.assemblyTotalElapsedTicks = this.assemblyTotalDurationTicks;
                this.assemblyTotalSteps = 0;
                this.assemblyCompletedSteps = 0;
                this.assemblyTotalDurationTicks = 0;
                this.assemblyTotalElapsedTicks = 0;
                level.playSound(null, this.getPadCenterPos().above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.85F, 1.15F);
            }
            this.sync();
        } else if ((this.assemblyTotalElapsedTicks % 5) == 0) {
            this.sync();
        }
    }

    /**
     * Cancels any active progressive Survival assembly and refunds all unplaced part stacks either
     * directly to {@code refundTarget} or onto the ground above the terminal.
     */
    public boolean cancelProgressiveAssembly(@Nullable Player refundTarget) {
        if (this.level == null || this.level.isClientSide || this.pendingAssemblySteps.isEmpty()) {
            return false;
        }
        List<PendingAssemblyStep> remaining = new ArrayList<>(this.pendingAssemblySteps);
        this.pendingAssemblySteps.clear();
        this.assemblyStepElapsedTicks = 0;
        this.assemblyTotalElapsedTicks = 0;
        this.assemblyTotalDurationTicks = 0;
        this.assemblyCompletedSteps = 0;
        this.assemblyTotalSteps = 0;

        for (PendingAssemblyStep step : remaining) {
            ItemStack refund = step.partStack().copy();
            if (refund.isEmpty()) {
                continue;
            }
            if (refundTarget != null) {
                if (!refundTarget.getInventory().add(refund)) {
                    refundTarget.drop(refund, false);
                }
            } else {
                Block.popResource(this.level, this.worldPosition.above(), refund);
            }
        }
        this.sync();
        return true;
    }

    private @Nullable BlockPos placePartStackAt(
            BlockPos origin,
            Direction facing,
            ItemStack stack,
            float visualOffsetX,
            float visualOffsetZ
    ) {
        return this.placePartStackAt(origin, facing, stack, visualOffsetX, visualOffsetZ, false);
    }

    private @Nullable BlockPos placePartStackAt(
            BlockPos origin,
            Direction facing,
            ItemStack stack,
            float visualOffsetX,
            float visualOffsetZ,
            boolean horizontal
    ) {
        if (this.level == null || stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
            return null;
        }
        RocketPartConfig cfg = partItem.getConfig(stack);
        if (!horizontal && origin.getY() + Math.max(1, cfg.heightBlocks()) > this.level.getMaxBuildHeight()) {
            return null;
        }
        if (!ModularRocketPartBlockItem.canPlaceFootprint(this.level, origin, cfg, facing, horizontal)) {
            return null;
        }
        Block partBlock = ModularRocketPartBlock.getBlockForCategory(cfg.category());
        BlockState masterState = partBlock.defaultBlockState()
                .setValue(ModularRocketPartBlock.FACING, facing)
                .setValue(ModularRocketPartBlock.HATCH_OPEN, false)
                .setValue(ModularRocketPartBlock.HORIZONTAL, horizontal);
        this.level.setBlock(origin, masterState, Block.UPDATE_ALL);

        if (this.level.getBlockEntity(origin) instanceof ModularRocketPartBlockEntity partBe) {
            PartIntegrity integrity = PlatformUpgradeBonuses.applyBuildQualityBonus(
                    stack.get(GCDataComponents.PART_INTEGRITY),
                    this.platformType,
                    this.getOperationalUpgradeTier(PlatformUpgradeFamily.ASSEMBLY)
            );
            RocketPartComposition composition = stack.get(GCDataComponents.ROCKET_PART_COMPOSITION);
            RocketPartStats stats = RocketPartCostCalculator.calculate(cfg, composition).stats();
            partBe.initializePart(cfg, stats, integrity, composition, facing, horizontal);
            if (Math.abs(visualOffsetX) > 1.0e-4F || Math.abs(visualOffsetZ) > 1.0e-4F) {
                partBe.setRadialVisualOffset(visualOffsetX, visualOffsetZ);
            }
        }
        return origin.immutable();
    }

    private void enqueueProgressiveSteps(List<PendingAssemblyStep> steps) {
        if (steps.isEmpty()) {
            return;
        }
        this.pendingAssemblySteps.addAll(steps);
        int extraDuration = 0;
        for (PendingAssemblyStep step : steps) {
            extraDuration += step.durationTicks();
        }
        this.assemblyTotalDurationTicks += extraDuration;
        this.assemblyTotalSteps += steps.size();
        this.sync();
    }

    /**
     * Assembles an arbitrarily tall modular rocket coaxially above this formed launch pad
     * directly from the specified player inventory slots (ordered bottom-to-top) with no fixed slot cap.
     *
     * <p>Creative-mode players receive an instant bypass; Survival-mode players initiate progressive
     * gantry welding ({@code T_assembly}) with live spark particles and progress tracking.
     *
     * @return {@code true} if at least one rocket part was assembled or queued onto the pad.
     */
    public boolean buildRocketFromPlayerInventory(ServerPlayer player, List<Integer> inventorySlots) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown
                || player == null || inventorySlots == null || inventorySlots.isEmpty()) {
            return false;
        }

        Inventory inv = player.getInventory();
        boolean creative = isCreativeBypass(player);

        // Validate every referenced slot contains a modular rocket part and has sufficient count in Survival
        Map<Integer, Integer> requiredPerSlot = new LinkedHashMap<>();
        for (int slotIdx : inventorySlots) {
            if (slotIdx < 0 || slotIdx >= inv.getContainerSize()) {
                return false;
            }
            ItemStack stack = inv.getItem(slotIdx);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem)) {
                return false;
            }
            requiredPerSlot.merge(slotIdx, 1, Integer::sum);
        }
        if (!creative) {
            for (Map.Entry<Integer, Integer> entry : requiredPerSlot.entrySet()) {
                if (inv.getItem(entry.getKey()).getCount() < entry.getValue()) {
                    return false;
                }
            }
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        boolean horizontal = this.platformType == PlatformType.HORIZONTAL;
        PlatformBlueprint blueprint = this.getActiveBlueprint();
        RocketPadSummary existing = this.scanRocketOnPad();

        int currentY = padCenter.getY() + 1;
        int currentLocalZ = 0;
        int centerLocalY = 1;
        if (horizontal) {
            int maxDiam = 1;
            int totalNewLength = 0;
            for (int slotIdx : inventorySlots) {
                ItemStack st = inv.getItem(slotIdx);
                if (!st.isEmpty() && st.getItem() instanceof ModularRocketPartBlockItem partItem) {
                    RocketPartConfig cfg = partItem.getConfig(st);
                    maxDiam = Math.max(maxDiam, Math.max(cfg.diameter(), cfg.topDiameter()));
                    totalNewLength += Math.max(1, cfg.heightBlocks());
                }
            }
            for (MountedRocketPart mounted : existing.parts()) {
                maxDiam = Math.max(maxDiam, mounted.diameter());
            }
            centerLocalY = Math.min(blueprint.clearanceMax().getY(), 1 + (maxDiam / 2));
            if (existing.parts().isEmpty() && this.pendingAssemblySteps.isEmpty()) {
                currentLocalZ = Math.max(blueprint.clearanceMin().getZ(), -(totalNewLength / 2));
            } else {
                int maxEndZ = blueprint.clearanceMin().getZ();
                for (MountedRocketPart mounted : existing.parts()) {
                    BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, mounted.pos());
                    int endZ = local.getZ() + Math.max(1, mounted.heightBlocks());
                    if (endZ > maxEndZ) {
                        maxEndZ = endZ;
                    }
                }
                for (PendingAssemblyStep step : this.pendingAssemblySteps) {
                    if (step.horizontal() && step.partStack().getItem() instanceof ModularRocketPartBlockItem partItem) {
                        RocketPartConfig queuedCfg = partItem.getConfig(step.partStack());
                        BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, step.worldPos());
                        int endZ = local.getZ() + Math.max(1, queuedCfg.heightBlocks());
                        if (endZ > maxEndZ) {
                            maxEndZ = endZ;
                        }
                    }
                }
                currentLocalZ = maxEndZ;
            }
        } else {
            for (MountedRocketPart mounted : existing.parts()) {
                int topY = mounted.pos().getY() + Math.max(1, mounted.heightBlocks());
                if (topY > currentY) {
                    currentY = topY;
                }
            }
            // Account for any already-queued progressive coaxial steps
            for (PendingAssemblyStep step : this.pendingAssemblySteps) {
                if (step.worldPos().getX() == padCenter.getX() && step.worldPos().getZ() == padCenter.getZ()
                        && step.partStack().getItem() instanceof ModularRocketPartBlockItem partItem) {
                    RocketPartConfig queuedCfg = partItem.getConfig(step.partStack());
                    int topY = step.worldPos().getY() + Math.max(1, queuedCfg.heightBlocks());
                    if (topY > currentY) {
                        currentY = topY;
                    }
                }
            }
        }

        // Pre-validate every footprint atomically
        List<PendingAssemblyStep> steps = new ArrayList<>(inventorySlots.size());
        Set<Long> reservedVoxels = new HashSet<>();
        for (int slotIdx : inventorySlots) {
            ItemStack stack = inv.getItem(slotIdx);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                continue;
            }
            RocketPartConfig cfg = partItem.getConfig(stack);
            int partLen = Math.max(1, cfg.heightBlocks());
            BlockPos origin;
            if (horizontal) {
                if (currentLocalZ + partLen - 1 > blueprint.clearanceMax().getZ()) {
                    break;
                }
                origin = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(0, centerLocalY, currentLocalZ));
            } else {
                origin = new BlockPos(padCenter.getX(), currentY, padCenter.getZ());
                if (origin.getY() + partLen > this.level.getMaxBuildHeight()) {
                    break;
                }
            }
            Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> localFootprint = FootprintMode.computeLocalFootprint(cfg, false);
            boolean clear = true;
            for (BlockPos localPos : localFootprint.keySet()) {
                BlockPos wp = FootprintMode.toWorldPos(origin, facing, localPos, horizontal);
                if (reservedVoxels.contains(wp.asLong())) {
                    clear = false;
                    break;
                }
                BlockState st = this.level.getBlockState(wp);
                if (!st.isAir() && !st.canBeReplaced()) {
                    clear = false;
                    break;
                }
            }
            if (!clear) {
                break;
            }
            for (BlockPos localPos : localFootprint.keySet()) {
                reservedVoxels.add(FootprintMode.toWorldPos(origin, facing, localPos, horizontal).asLong());
            }
            RocketPartStats stats = RocketPartCostCalculator.calculate(cfg, stack.get(GCDataComponents.ROCKET_PART_COMPOSITION)).stats();
            int durationTicks = this.computeEffectiveStepAssemblyTicks(cfg, stats);
            steps.add(new PendingAssemblyStep(origin, facing, stack.copyWithCount(1), durationTicks, 0.0F, 0.0F, horizontal));
            if (horizontal) {
                currentLocalZ += partLen;
            } else {
                currentY += partLen;
            }
        }

        if (steps.isEmpty()) {
            return false;
        }

        // Consume player items atomically in Survival
        if (!creative) {
            int consumed = 0;
            for (int slotIdx : inventorySlots) {
                if (consumed >= steps.size()) {
                    break;
                }
                inv.getItem(slotIdx).shrink(1);
                consumed++;
            }
            player.inventoryMenu.broadcastChanges();
            this.enqueueProgressiveSteps(steps);
            return true;
        }

        // Creative instant bypass: place all parts immediately in 1 tick
        List<BlockPos> builtPositions = new ArrayList<>(steps.size());
        for (PendingAssemblyStep step : steps) {
            BlockPos placed = this.placePartStackAt(
                    step.worldPos(), step.facing(), step.partStack(),
                    step.visualOffsetX(), step.visualOffsetZ(), step.horizontal()
            );
            if (placed != null) {
                builtPositions.add(placed);
            }
        }
        if (!builtPositions.isEmpty()) {
            this.registerAssembledRocketParts(builtPositions);
            this.level.playSound(null, padCenter.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.85F, 1.15F);
            this.sync();
            return true;
        }
        return false;
    }
    /**
     * Attaches a symmetric ring ({@code 2x / 4x / 4x_diag / 8x}) of radial boosters from the player's
     * inventory around the mounted rocket core with atomic clearance and mass-limit validation.
     */
    public boolean attachRadialBoostersFromInventory(
            ServerPlayer player,
            List<Integer> inventorySlots,
            RadialSymmetry symmetry,
            CrossfeedMode crossfeedMode
    ) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown
                || player == null || inventorySlots == null || inventorySlots.isEmpty()
                || symmetry == null || symmetry.count() < 2) {
            return false;
        }
        Inventory inv = player.getInventory();
        boolean creative = isCreativeBypass(player);
        int mult = symmetry.count();

        Map<Integer, Integer> requiredPerSlot = new LinkedHashMap<>();
        List<ItemStack> template = new ArrayList<>(inventorySlots.size());
        for (int slotIdx : inventorySlots) {
            if (slotIdx < 0 || slotIdx >= inv.getContainerSize()) {
                return false;
            }
            ItemStack stack = inv.getItem(slotIdx);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem)) {
                return false;
            }
            requiredPerSlot.merge(slotIdx, mult, Integer::sum);
            template.add(stack.copyWithCount(1));
        }
        if (!creative) {
            for (Map.Entry<Integer, Integer> entry : requiredPerSlot.entrySet()) {
                if (inv.getItem(entry.getKey()).getCount() < entry.getValue()) {
                    player.displayClientMessage(
                            Component.literal("[VAB] Itens insuficientes no inventário para simetria " + symmetry.count() + "x."),
                            false
                    );
                    return false;
                }
            }
        }

        boolean ok = this.attachRadialBoosters(player, template, symmetry, crossfeedMode, creative);
        if (ok && !creative) {
            for (Map.Entry<Integer, Integer> entry : requiredPerSlot.entrySet()) {
                inv.getItem(entry.getKey()).shrink(entry.getValue());
            }
            player.inventoryMenu.broadcastChanges();
        }
        return ok;
    }

    /**
     * Atomically validates and attaches a symmetric ring ({@code 2x / 4x / 4x_diag / 8x}) of radial
     * boosters around the core rocket standing on this launch pad.
     *
     * <p>If ANY mirrored booster position is obstructed, outside hangar clearance bounds, or would
     * exceed the pad's {@code M_max} mass limit, zero blocks are placed and {@code false} is returned.
     */
    public boolean attachRadialBoosters(
            @Nullable ServerPlayer player,
            List<ItemStack> boosterColumnTemplate,
            RadialSymmetry symmetry,
            CrossfeedMode crossfeedMode,
            boolean instant
    ) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown
                || boosterColumnTemplate == null || boosterColumnTemplate.isEmpty()
                || symmetry == null || symmetry.count() < 2) {
            return false;
        }

        List<ModularRocketPartBlockEntity> existingEntities = this.collectPadPartEntities();
        if (existingEntities.isEmpty()) {
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Construa o foguete central no pad antes de anexar boosters."), false);
            }
            return false;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        PlatformBlueprint blueprint = this.getActiveBlueprint();

        int boosterMaxDiam = 1;
        int boosterTotalHeight = 0;
        for (ItemStack stack : boosterColumnTemplate) {
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                return false;
            }
            RocketPartConfig cfg = partItem.getConfig(stack);
            boosterMaxDiam = Math.max(boosterMaxDiam, Math.max(cfg.diameter(), cfg.topDiameter()));
            boosterTotalHeight += Math.max(1, cfg.heightBlocks());
        }

        // Determine core base Y and maximum core diameter spanning the booster column height
        int lowestCoreY = Integer.MAX_VALUE;
        for (ModularRocketPartBlockEntity be : existingEntities) {
            BlockPos rel = be.getBlockPos().subtract(padCenter);
            if (rel.getX() == 0 && rel.getZ() == 0 && !be.getConfig().radial() && rel.getY() < lowestCoreY) {
                lowestCoreY = rel.getY();
            }
        }
        if (lowestCoreY == Integer.MAX_VALUE) {
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Nenhum núcleo coaxial encontrado no pad."), false);
            }
            return false;
        }

        int coreSpanMaxDiameter = 1;
        int boosterTopRelY = lowestCoreY + Math.max(1, boosterTotalHeight);
        for (ModularRocketPartBlockEntity be : existingEntities) {
            BlockPos rel = be.getBlockPos().subtract(padCenter);
            if (rel.getX() == 0 && rel.getZ() == 0 && !be.getConfig().radial()) {
                int partMinY = rel.getY();
                int partMaxY = partMinY + Math.max(1, be.getConfig().heightBlocks());
                if (partMinY < boosterTopRelY && partMaxY > lowestCoreY) {
                    coreSpanMaxDiameter = Math.max(coreSpanMaxDiameter, Math.max(be.getConfig().diameter(), be.getConfig().topDiameter()));
                }
            }
        }

        BlockPos coreBaseWorld = new BlockPos(padCenter.getX(), padCenter.getY() + lowestCoreY, padCenter.getZ());
        List<BlockPos> boosterBases = RocketAssemblyGraphBuilder.computeRadialBoosterOrigins(
                coreBaseWorld, coreSpanMaxDiameter, boosterMaxDiam, symmetry
        );

        // Atomic validation pass: square pad clearance, non-overlapping footprints, world obstructions, and pad mass limit
        double allowedClearanceRadius = RocketAssemblyGraphBuilder.computeAllowedClearanceRadius(this.platformSize, blueprint);
        List<PendingAssemblyStep> steps = new ArrayList<>(boosterBases.size() * boosterColumnTemplate.size());
        Set<Long> reservedVoxels = new HashSet<>();
        List<RocketAssemblyGraphBuilder.PartInput> simulatedInputs = new ArrayList<>(existingEntities.size() + boosterBases.size() * boosterColumnTemplate.size());
        for (ModularRocketPartBlockEntity existing : existingEntities) {
            simulatedInputs.add(RocketAssemblyGraphBuilder.PartInput.fromBlockEntity(padCenter, existing));
        }

        for (BlockPos basePos : boosterBases) {
            int relX = basePos.getX() - padCenter.getX();
            int relZ = basePos.getZ() - padCenter.getZ();
            if (!RocketAssemblyGraphBuilder.fitsWithinPadClearance(relX, relZ, boosterMaxDiam, allowedClearanceRadius)) {
                if (player != null) {
                    player.displayClientMessage(Component.literal("[VAB] Boosters excedem a folga da plataforma " + this.platformSize.getSerializedName() + "."), false);
                }
                return false;
            }
            double[] flushPos = RocketAssemblyGraphBuilder.computeFlushRadialVisualPosition(
                    coreSpanMaxDiameter, boosterMaxDiam, relX, relZ, symmetry.count()
            );
            float visOffX = (float) (flushPos[0] - relX);
            float visOffZ = (float) (flushPos[1] - relZ);

            int curY = basePos.getY();
            for (ItemStack stack : boosterColumnTemplate) {
                ModularRocketPartBlockItem partItem = (ModularRocketPartBlockItem) stack.getItem();
                RocketPartConfig cfg = partItem.getConfig(stack);
                BlockPos origin = new BlockPos(basePos.getX(), curY, basePos.getZ());
                if (origin.getY() + Math.max(1, cfg.heightBlocks()) > this.level.getMaxBuildHeight()) {
                    return false;
                }
                Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> localFootprint = FootprintMode.computeLocalFootprint(cfg, false);
                for (BlockPos localPos : localFootprint.keySet()) {
                    BlockPos wp = FootprintMode.toWorldPos(origin, facing, localPos);
                    if (!reservedVoxels.add(wp.asLong())) {
                        if (player != null) {
                            player.displayClientMessage(Component.literal("[VAB] Os boosters sobrepõem-se com esta simetria (" + symmetry.getSerializedName() + ")."), false);
                        }
                        return false;
                    }
                    BlockState existingState = this.level.getBlockState(wp);
                    if (!existingState.isAir() && !existingState.canBeReplaced()) {
                        if (player != null) {
                            player.displayClientMessage(Component.literal("[VAB] Posição de booster obstruída em (" + wp.getX() + ", " + wp.getY() + ", " + wp.getZ() + ")."), false);
                        }
                        return false;
                    }
                }
                RocketPartStats stats = RocketPartCostCalculator.calculate(cfg, stack.get(GCDataComponents.ROCKET_PART_COMPOSITION)).stats();
                int stepTicks = this.computeEffectiveStepAssemblyTicks(cfg, stats);
                steps.add(new PendingAssemblyStep(origin, facing, stack.copyWithCount(1), stepTicks, visOffX, visOffZ));
                RocketAssemblyGraphBuilder.PartInput simInput = RocketAssemblyGraphBuilder.PartInput.fromStack(origin.subtract(padCenter), stack);
                if (simInput != null) {
                    simulatedInputs.add(simInput);
                }
                curY += Math.max(1, cfg.heightBlocks());
            }
        }

        // Verify simulated combined vehicle does not violate pad mass limit M_max
        CrossfeedMode effectiveCrossfeed = crossfeedMode != null ? crossfeedMode : this.selectedCrossfeed;
        RocketAssemblyGraphBuilder.BuildResult simBuild = RocketAssemblyGraphBuilder.build(
                simulatedInputs,
                this.platformSize,
                blueprint,
                this.stageFuelDroplets,
                this.boosterFuelDroplets,
                effectiveCrossfeed
        );
        if (simBuild.hasIssue(RocketAssemblyGraphBuilder.IssueCode.PAD_OVERWEIGHT)) {
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Massa total com boosters excede o limite do pad."), false);
            }
            return false;
        }

        this.selectedSymmetry = symmetry;
        this.selectedCrossfeed = effectiveCrossfeed;

        if (!instant) {
            this.enqueueProgressiveSteps(steps);
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Iniciando soldagem de boosters " + symmetry.getSerializedName() + "..."), false);
            }
            return true;
        }

        List<BlockPos> placedPositions = new ArrayList<>(steps.size());
        for (PendingAssemblyStep step : steps) {
            BlockPos placed = this.placePartStackAt(
                    step.worldPos(), step.facing(), step.partStack(),
                    step.visualOffsetX(), step.visualOffsetZ(), step.horizontal()
            );
            if (placed != null) {
                placedPositions.add(placed);
            }
        }
        if (!placedPositions.isEmpty()) {
            boolean coreAlreadyFueled = this.rocketFuelDroplets > 0L;
            this.registerAssembledRocketParts(placedPositions);
            // In creative instant mode, if the core rocket was already fueled, auto-fill the newly attached boosters too
            if (coreAlreadyFueled && !this.assemblyGraph.isEmpty()) {
                for (RocketStageNode stage : this.assemblyGraph.stages()) {
                    for (RadialBoosterGroup group : stage.radialGroups()) {
                        if (!group.decoupled() && group.fuelCapacityDroplets() > 0L && this.boosterFuelDroplets.getOrDefault(group.groupId(), 0L) <= 0L) {
                            this.boosterFuelDroplets.put(group.groupId(), group.fuelCapacityDroplets());
                            this.boosterFuelVariants.put(group.groupId(), defaultFluidForPropellant(resolvePropellantById(group.propellantId())));
                        }
                    }
                }
                this.recomputeAggregateFuelAndGraph();
            }
            this.level.playSound(null, padCenter.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.1F);
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Boosters " + symmetry.getSerializedName() + " anexados com sucesso!"), false);
            }
            this.sync();
            return true;
        }
        return false;
    }

    /**
     * Removes ONLY the off-axis/radial booster parts currently mounted on this pad while keeping
     * the coaxial core rocket standing untouched. In Survival, removed boosters are refunded to {@code player}.
     */
    public boolean removeRadialBoosters(@Nullable ServerPlayer player) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown || this.tearingDownRocket
                || this.isAssemblyInProgress()) {
            return false;
        }
        BlockPos padCenter = this.getPadCenterPos();
        List<ModularRocketPartBlockEntity> allParts = this.collectPadPartEntities();
        List<ModularRocketPartBlockEntity> radialParts = new ArrayList<>();
        for (ModularRocketPartBlockEntity be : allParts) {
            BlockPos rel = be.getBlockPos().subtract(padCenter);
            if (rel.getX() != 0 || rel.getZ() != 0 || be.getConfig().radial()) {
                radialParts.add(be);
            }
        }
        if (radialParts.isEmpty()) {
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Nenhum booster radial montado no pad."), false);
            }
            return false;
        }

        boolean creative = isCreativeBypass(player);
        this.tearingDownRocket = true;
        int removed = 0;
        try {
            for (ModularRocketPartBlockEntity partBe : radialParts) {
                BlockPos partPos = partBe.getBlockPos().immutable();
                ItemStack refund = partBe.createConfiguredStack();
                partBe.clearAssembledTerminalPosQuiet();
                partBe.tearDown(this.level, null, player, false);
                this.assembledRocketParts.remove(partPos);
                if (!creative && !refund.isEmpty()) {
                    if (player != null) {
                        if (!player.getInventory().add(refund)) {
                            player.drop(refund, false);
                        }
                    } else {
                        Block.popResource(this.level, this.worldPosition.above(), refund);
                    }
                }
                removed++;
            }
            this.boosterFuelDroplets.clear();
            this.boosterFuelVariants.clear();
            if (this.assembledRocketParts.isEmpty()) {
                this.rocketAssembled = false;
                this.rocketFuelDroplets = 0L;
                this.rocketEnergy = 0L;
                this.rocketOxygenDroplets = 0L;
            }
        } finally {
            this.tearingDownRocket = false;
        }

        if (removed > 0) {
            this.rebuildAssemblyGraph();
            this.level.playSound(null, padCenter.above(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.85F, 1.05F);
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Boosters radiais removidos (" + removed + " módulos)."), false);
            }
            this.sync();
            return true;
        }
        return false;
    }

    /**
     * Applies an in-place VAB core edit (reorder, remove, or insert core modules) directly on the pad
     * without requiring full rocket disassembly. Preserves existing mounted core parts (and their integrity,
     * composition, and stats) as well as any attached radial boosters, refunding removed core modules and
     * consuming only newly added inventory items in Survival.
     */
    public boolean applyEditedRocketCore(
            @Nullable ServerPlayer player,
            List<dev.galacticraft.mod.network.c2s.EditRocketCorePayload.CoreEntry> entries
    ) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown || this.tearingDownRocket
                || this.isAssemblyInProgress() || entries == null) {
            return false;
        }

        if (entries.isEmpty()) {
            boolean recalled = this.recallRocketToSlots(player);
            if (recalled && player != null) {
                player.displayClientMessage(Component.literal("[VAB] Foguete recolhido do pad."), false);
            }
            return recalled;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        boolean creative = isCreativeBypass(player);

        // Partition currently mounted parts into coaxial core vs radial boosters
        boolean isHorizontalPad = this.platformType == PlatformType.HORIZONTAL;
        List<ModularRocketPartBlockEntity> allMounted = this.collectPadPartEntities();
        Map<BlockPos, ModularRocketPartBlockEntity> existingCoreByPos = new LinkedHashMap<>();
        List<ModularRocketPartBlockEntity> existingCoreOrdered = new ArrayList<>();
        List<BlockPos> survivingRadialPositions = new ArrayList<>();
        for (ModularRocketPartBlockEntity be : allMounted) {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            boolean isCore = !be.getConfig().radial()
                    && (isHorizontalPad ? (local.getX() == 0) : (local.getX() == 0 && local.getZ() == 0));
            if (isCore) {
                existingCoreByPos.put(be.getBlockPos().immutable(), be);
                existingCoreOrdered.add(be);
            } else {
                survivingRadialPositions.add(be.getBlockPos().immutable());
            }
        }
        existingCoreOrdered.sort(Comparator.comparingInt(be -> {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            return isHorizontalPad ? local.getZ() : local.getY();
        }));

        // Resolve and validate every requested entry atomically (preventing any duplicate pad references)
        Set<BlockPos> keptOldCorePositions = new HashSet<>();
        Map<Integer, Integer> requiredInvCounts = new LinkedHashMap<>();
        List<ItemStack> resolvedStacks = new ArrayList<>(entries.size());
        List<BlockPos> sourcePadPositions = new ArrayList<>(entries.size());

        Inventory inv = player != null ? player.getInventory() : null;
        for (var entry : entries) {
            if (entry.fromPad()) {
                BlockPos refPos = entry.padPos().immutable();
                ModularRocketPartBlockEntity existingBe = existingCoreByPos.get(refPos);
                if (existingBe == null || existingBe.isRemoved() || !keptOldCorePositions.add(refPos)) {
                    if (player != null) {
                        player.displayClientMessage(Component.literal("[VAB] Peça montada inválida ou duplicada na edição."), false);
                    }
                    return false;
                }
                resolvedStacks.add(existingBe.createConfiguredStack());
                sourcePadPositions.add(refPos);
            } else {
                if (inv == null || entry.inventorySlot() < 0 || entry.inventorySlot() >= inv.getContainerSize()) {
                    return false;
                }
                ItemStack invStack = inv.getItem(entry.inventorySlot());
                if (invStack.isEmpty() || !(invStack.getItem() instanceof ModularRocketPartBlockItem)) {
                    if (player != null) {
                        player.displayClientMessage(Component.literal("[VAB] Peça do inventário não encontrada para aplicar edição."), false);
                    }
                    return false;
                }
                requiredInvCounts.merge(entry.inventorySlot(), 1, Integer::sum);
                resolvedStacks.add(invStack.copyWithCount(1));
                sourcePadPositions.add(null);
            }
        }

        if (!creative && inv != null) {
            for (Map.Entry<Integer, Integer> req : requiredInvCounts.entrySet()) {
                if (inv.getItem(req.getKey()).getCount() < req.getValue()) {
                    player.displayClientMessage(Component.literal("[VAB] Itens insuficientes no inventário para aplicar a edição."), false);
                    return false;
                }
            }
        }

        // Collect all block voxels currently occupied by old core parts (ignorable during clearance check)
        Set<Long> ignorableOldCoreVoxels = new HashSet<>();
        for (ModularRocketPartBlockEntity oldBe : existingCoreOrdered) {
            Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> fp = FootprintMode.computeLocalFootprint(oldBe.getConfig(), false);
            boolean oldHorizontal = oldBe.isHorizontal();
            for (BlockPos local : fp.keySet()) {
                ignorableOldCoreVoxels.add(FootprintMode.toWorldPos(oldBe.getBlockPos(), oldBe.getFacing(), local, oldHorizontal).asLong());
            }
        }

        // Pre-validate every new core part's footprint against world blocks and surviving radial boosters
        boolean horizontal = this.platformType == PlatformType.HORIZONTAL;
        PlatformBlueprint blueprint = this.getActiveBlueprint();
        int maxDiam = 1;
        int totalLength = 0;
        for (ItemStack st : resolvedStacks) {
            if (st.getItem() instanceof ModularRocketPartBlockItem partItem) {
                RocketPartConfig cfg = partItem.getConfig(st);
                maxDiam = Math.max(maxDiam, Math.max(cfg.diameter(), cfg.topDiameter()));
                totalLength += Math.max(1, cfg.heightBlocks());
            }
        }

        int centerLocalY = horizontal ? Math.min(blueprint.clearanceMax().getY(), 1 + (maxDiam / 2)) : 1;
        int curLocalZ = horizontal ? Math.max(blueprint.clearanceMin().getZ(), -(totalLength / 2)) : 0;

        List<PendingAssemblyStep> newSteps = new ArrayList<>(resolvedStacks.size());
        Set<Long> reservedNewVoxels = new HashSet<>();
        int curY = padCenter.getY() + 1;
        for (ItemStack stack : resolvedStacks) {
            if (!(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                return false;
            }
            RocketPartConfig cfg = partItem.getConfig(stack);
            int partLen = Math.max(1, cfg.heightBlocks());
            BlockPos origin;
            if (horizontal) {
                if (curLocalZ + partLen - 1 > blueprint.clearanceMax().getZ()) {
                    if (player != null) {
                        player.displayClientMessage(Component.literal("[VAB] Edição excede o comprimento da baia horizontal."), false);
                    }
                    return false;
                }
                origin = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(0, centerLocalY, curLocalZ));
            } else {
                origin = new BlockPos(padCenter.getX(), curY, padCenter.getZ());
                if (origin.getY() + partLen > this.level.getMaxBuildHeight()) {
                    if (player != null) {
                        player.displayClientMessage(Component.literal("[VAB] Edição excede o limite de altura do mundo."), false);
                    }
                    return false;
                }
            }
            Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> fp = FootprintMode.computeLocalFootprint(cfg, false);
            for (BlockPos local : fp.keySet()) {
                BlockPos wp = FootprintMode.toWorldPos(origin, facing, local, horizontal);
                if (!reservedNewVoxels.add(wp.asLong())) {
                    return false;
                }
                if (!ignorableOldCoreVoxels.contains(wp.asLong())) {
                    BlockState existingState = this.level.getBlockState(wp);
                    if (!existingState.isAir() && !existingState.canBeReplaced()) {
                        if (player != null) {
                            player.displayClientMessage(Component.literal(
                                    "[VAB] Edição bloqueada em (" + wp.getX() + ", " + wp.getY() + ", " + wp.getZ()
                                            + ") — remova boosters ou ajuste o diâmetro."
                            ), false);
                        }
                        return false;
                    }
                }
            }
            RocketPartStats stats = RocketPartCostCalculator.calculate(cfg, stack.get(GCDataComponents.ROCKET_PART_COMPOSITION)).stats();
            newSteps.add(new PendingAssemblyStep(origin, facing, stack.copyWithCount(1), this.computeEffectiveStepAssemblyTicks(cfg, stats), 0.0F, 0.0F, horizontal));
            if (horizontal) {
                curLocalZ += partLen;
            } else {
                curY += partLen;
            }
        }

        // Snapshot removed old core items before teardown so Survival refunds them cleanly
        List<ItemStack> removedRefunds = new ArrayList<>();
        for (ModularRocketPartBlockEntity oldBe : existingCoreOrdered) {
            if (!keptOldCorePositions.contains(oldBe.getBlockPos())) {
                removedRefunds.add(oldBe.createConfiguredStack());
            }
        }

        // Compute unchanged bottom prefix count so Survival only welds changed/newly added upper modules
        int unchangedPrefix = 0;
        if (!creative) {
            int maxPrefix = Math.min(existingCoreOrdered.size(), newSteps.size());
            for (int i = 0; i < maxPrefix; i++) {
                BlockPos srcPos = sourcePadPositions.get(i);
                if (srcPos != null && srcPos.equals(existingCoreOrdered.get(i).getBlockPos())
                        && newSteps.get(i).worldPos().equals(srcPos)) {
                    unchangedPrefix++;
                } else {
                    break;
                }
            }
        }

        // Consume newly added inventory parts atomically in Survival
        if (!creative && inv != null && !requiredInvCounts.isEmpty()) {
            for (Map.Entry<Integer, Integer> req : requiredInvCounts.entrySet()) {
                inv.getItem(req.getKey()).shrink(req.getValue());
            }
            player.inventoryMenu.broadcastChanges();
        }

        // Tear down old core parts quietly (never touching surviving radial boosters)
        this.tearingDownRocket = true;
        try {
            for (ModularRocketPartBlockEntity oldBe : existingCoreOrdered) {
                BlockPos oldPos = oldBe.getBlockPos().immutable();
                oldBe.clearAssembledTerminalPosQuiet();
                oldBe.tearDown(this.level, null, player, false);
                this.assembledRocketParts.remove(oldPos);
            }
        } finally {
            this.tearingDownRocket = false;
        }

        // Refund removed core modules in Survival
        if (!creative && !removedRefunds.isEmpty()) {
            for (ItemStack refund : removedRefunds) {
                if (refund.isEmpty()) {
                    continue;
                }
                if (player != null) {
                    if (!player.getInventory().add(refund)) {
                        player.drop(refund, false);
                    }
                } else {
                    Block.popResource(this.level, this.worldPosition.above(), refund);
                }
            }
            if (player != null) {
                player.inventoryMenu.broadcastChanges();
            }
        }

        // Place instant steps (all steps in Creative, or unchanged prefix + pure removals/reorders with no new items? -> progressive for changed suffix in Survival)
        int immediateCount = creative ? newSteps.size() : (requiredInvCounts.isEmpty() ? newSteps.size() : unchangedPrefix);
        List<BlockPos> placedPositions = new ArrayList<>(immediateCount + survivingRadialPositions.size());
        for (int i = 0; i < immediateCount; i++) {
            PendingAssemblyStep step = newSteps.get(i);
            BlockPos placed = this.placePartStackAt(
                    step.worldPos(), step.facing(), step.partStack(),
                    step.visualOffsetX(), step.visualOffsetZ(), step.horizontal()
            );
            if (placed != null) {
                placedPositions.add(placed);
            }
        }
        placedPositions.addAll(survivingRadialPositions);
        if (!placedPositions.isEmpty()) {
            this.registerAssembledRocketParts(placedPositions);
        } else {
            this.rocketAssembled = false;
            this.rebuildAssemblyGraph();
        }

        if (immediateCount < newSteps.size()) {
            this.enqueueProgressiveSteps(newSteps.subList(immediateCount, newSteps.size()));
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Soldando módulos editados no pad..."), false);
            }
        } else {
            this.level.playSound(null, padCenter.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.15F);
            if (player != null) {
                player.displayClientMessage(Component.literal("[VAB] Foguete atualizado no pad!"), false);
            }
            this.sync();
        }
        return true;
    }

    public record PendingAssemblyStep(
            BlockPos worldPos,
            Direction facing,
            ItemStack partStack,
            int durationTicks,
            float visualOffsetX,
            float visualOffsetZ,
            boolean horizontal
    ) {
        public PendingAssemblyStep(BlockPos worldPos, Direction facing, ItemStack partStack, int durationTicks) {
            this(worldPos, facing, partStack, durationTicks, 0.0F, 0.0F, false);
        }

        public PendingAssemblyStep(BlockPos worldPos, Direction facing, ItemStack partStack, int durationTicks, float visualOffsetX, float visualOffsetZ) {
            this(worldPos, facing, partStack, durationTicks, visualOffsetX, visualOffsetZ, false);
        }
    }

    /**
     * Automatically stacks all modular rocket parts staged in {@link #rocketSlots} (bottom-to-top,
     * slot 0 -> slot 7) coaxially above the formed launch pad center, eliminating manual hand placement.
     *
     * @return {@code true} if at least one rocket part was assembled onto the pad.
     */
    public boolean buildRocketFromSlots() {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return false;
        }

        // Determine starting coordinates: vertical (+Y) or horizontal (+Z) along the formed launch pad
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        boolean horizontal = this.platformType == PlatformType.HORIZONTAL;
        PlatformBlueprint blueprint = this.getActiveBlueprint();
        RocketPadSummary existing = this.scanRocketOnPad();

        int currentY = padCenter.getY() + 1;
        int currentLocalZ = 0;
        int centerLocalY = 1;
        if (horizontal) {
            int maxDiam = 1;
            int totalNewLength = 0;
            for (int i = 0; i < ROCKET_SLOT_COUNT; i++) {
                ItemStack st = this.rocketSlots.getItem(i);
                if (!st.isEmpty() && st.getItem() instanceof ModularRocketPartBlockItem partItem) {
                    RocketPartConfig cfg = partItem.getConfig(st);
                    maxDiam = Math.max(maxDiam, Math.max(cfg.diameter(), cfg.topDiameter()));
                    totalNewLength += Math.max(1, cfg.heightBlocks());
                }
            }
            for (MountedRocketPart mounted : existing.parts()) {
                maxDiam = Math.max(maxDiam, mounted.diameter());
            }
            centerLocalY = Math.min(blueprint.clearanceMax().getY(), 1 + (maxDiam / 2));
            if (existing.parts().isEmpty()) {
                currentLocalZ = Math.max(blueprint.clearanceMin().getZ(), -(totalNewLength / 2));
            } else {
                int maxEndZ = blueprint.clearanceMin().getZ();
                for (MountedRocketPart mounted : existing.parts()) {
                    BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, mounted.pos());
                    int endZ = local.getZ() + Math.max(1, mounted.heightBlocks());
                    if (endZ > maxEndZ) {
                        maxEndZ = endZ;
                    }
                }
                currentLocalZ = maxEndZ;
            }
        } else {
            for (MountedRocketPart mounted : existing.parts()) {
                int topY = mounted.pos().getY() + Math.max(1, mounted.heightBlocks());
                if (topY > currentY) {
                    currentY = topY;
                }
            }
        }

        List<BlockPos> builtPositions = new ArrayList<>();
        for (int i = 0; i < ROCKET_SLOT_COUNT; i++) {
            ItemStack stack = this.rocketSlots.getItem(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                continue;
            }
            RocketPartConfig cfg = partItem.getConfig(stack);
            int partLen = Math.max(1, cfg.heightBlocks());
            BlockPos origin;
            if (horizontal) {
                if (currentLocalZ + partLen - 1 > blueprint.clearanceMax().getZ()) {
                    break;
                }
                origin = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(0, centerLocalY, currentLocalZ));
            } else {
                origin = new BlockPos(padCenter.getX(), currentY, padCenter.getZ());
                if (origin.getY() + partLen > this.level.getMaxBuildHeight()) {
                    break;
                }
            }
            Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> localFootprint = FootprintMode.computeLocalFootprint(cfg, false);
            boolean clear = true;
            for (BlockPos localPos : localFootprint.keySet()) {
                BlockPos wp = FootprintMode.toWorldPos(origin, facing, localPos, horizontal);
                BlockState st = this.level.getBlockState(wp);
                if (!st.isAir() && !st.canBeReplaced()) {
                    clear = false;
                    break;
                }
            }
            if (!clear) {
                break;
            }

            Block partBlock = ModularRocketPartBlock.getBlockForCategory(cfg.category());
            BlockState masterState = partBlock.defaultBlockState()
                    .setValue(ModularRocketPartBlock.FACING, facing)
                    .setValue(ModularRocketPartBlock.HATCH_OPEN, false)
                    .setValue(ModularRocketPartBlock.HORIZONTAL, horizontal);
            this.level.setBlock(origin, masterState, Block.UPDATE_ALL);

            if (this.level.getBlockEntity(origin) instanceof ModularRocketPartBlockEntity partBe) {
                PartIntegrity integrity = PlatformUpgradeBonuses.applyBuildQualityBonus(
                        stack.get(GCDataComponents.PART_INTEGRITY),
                        this.platformType,
                        this.getOperationalUpgradeTier(PlatformUpgradeFamily.ASSEMBLY)
                );
                var composition = stack.get(GCDataComponents.ROCKET_PART_COMPOSITION);
                RocketPartStats stats = RocketPartCostCalculator.calculate(cfg, composition).stats();
                partBe.initializePart(cfg, stats, integrity, composition, facing, horizontal);
            }

            this.rocketSlots.setItem(i, ItemStack.EMPTY);
            builtPositions.add(origin);
            if (horizontal) {
                currentLocalZ += partLen;
            } else {
                currentY += partLen;
            }
        }

        if (!builtPositions.isEmpty()) {
            this.registerAssembledRocketParts(builtPositions);
            this.level.playSound(null, padCenter.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.85F, 1.15F);
            this.sync();
            return true;
        }
        return false;
    }

    /**
     * Atomically snapshots and detaches the assembled rocket on this platform for transport by a
     * {@code rocket_transporter_chassis} crawler, preserving all parts, fuels, energy, oxygen, and cargo.
     */
    public @Nullable CompoundTag detachRocketForTransporter(HolderLookup.Provider registries) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown || this.tearingDownRocket
                || !this.isRocketAssembled() || this.isAssemblyInProgress() || this.launchPhase != LaunchSequencePhase.IDLE) {
            return null;
        }
        List<ModularRocketPartBlockEntity> entities = this.collectPadPartEntities();
        if (entities.isEmpty()) {
            return null;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        boolean horizontal = this.platformType == PlatformType.HORIZONTAL;

        int minAxis = Integer.MAX_VALUE;
        int centerLocalY = Integer.MAX_VALUE;
        for (ModularRocketPartBlockEntity be : entities) {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            int axisVal = horizontal ? local.getZ() : local.getY();
            if (axisVal < minAxis) {
                minAxis = axisVal;
            }
            if (horizontal && local.getX() == 0 && !be.getConfig().radial() && local.getY() < centerLocalY) {
                centerLocalY = local.getY();
            }
        }
        if (minAxis == Integer.MAX_VALUE) {
            minAxis = 0;
        }
        if (centerLocalY == Integer.MAX_VALUE) {
            centerLocalY = 1;
        }

        CompoundTag root = new CompoundTag();
        root.putBoolean("Horizontal", horizontal);

        ListTag partsList = new ListTag();
        for (ModularRocketPartBlockEntity be : entities) {
            BlockPos local = PlatformBlueprint.toLocalPos(padCenter, facing, be.getBlockPos());
            int rx = local.getX();
            int ry = (horizontal ? local.getZ() : local.getY()) - minAxis;
            int rz = horizontal ? (local.getY() - centerLocalY) : local.getZ();

            CompoundTag pt = new CompoundTag();
            pt.put("Item", be.createConfiguredStack().save(registries));
            pt.putInt("RelX", rx);
            pt.putInt("RelY", ry);
            pt.putInt("RelZ", rz);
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
        for (Map.Entry<Integer, Long> e : this.stageFuelDroplets.entrySet()) {
            CompoundTag st = new CompoundTag();
            st.putInt("Stage", e.getKey());
            st.putLong("Droplets", e.getValue());
            stageList.add(st);
        }
        root.put("StageFuels", stageList);

        ListTag boosterList = new ListTag();
        for (Map.Entry<String, Long> e : this.boosterFuelDroplets.entrySet()) {
            CompoundTag bt = new CompoundTag();
            bt.putString("Group", e.getKey());
            bt.putLong("Droplets", e.getValue());
            boosterList.add(bt);
        }
        root.put("BoosterFuels", boosterList);

        ListTag stageOxList = new ListTag();
        for (Map.Entry<Integer, Long> e : this.stageOxidizerDroplets.entrySet()) {
            CompoundTag st = new CompoundTag();
            st.putInt("Stage", e.getKey());
            st.putLong("Droplets", e.getValue());
            stageOxList.add(st);
        }
        root.put("StageOxidizers", stageOxList);

        ListTag boosterOxList = new ListTag();
        for (Map.Entry<String, Long> e : this.boosterOxidizerDroplets.entrySet()) {
            CompoundTag bt = new CompoundTag();
            bt.putString("Group", e.getKey());
            bt.putLong("Droplets", e.getValue());
            boosterOxList.add(bt);
        }
        root.put("BoosterOxidizers", boosterOxList);

        root.putString("CrossfeedMode", this.selectedCrossfeed.name());
        root.putLong("RocketEnergy", this.rocketEnergy);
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

        this.tearingDownRocket = true;
        try {
            for (ModularRocketPartBlockEntity be : entities) {
                be.clearAssembledTerminalPosQuiet();
                be.tearDown(this.level, null, null, false);
            }
            this.assembledRocketParts.clear();
            this.assemblyGraph = RocketAssemblyGraph.EMPTY;
            this.stageFuelDroplets.clear();
            this.stageFuelVariants.clear();
            this.boosterFuelDroplets.clear();
            this.boosterFuelVariants.clear();
            this.stageOxidizerDroplets.clear();
            this.stageOxidizerVariants.clear();
            this.boosterOxidizerDroplets.clear();
            this.boosterOxidizerVariants.clear();
            this.rocketAssembled = false;
            this.rocketFuelDroplets = 0L;
            this.rocketOxidizerDroplets = 0L;
            this.rocketEnergy = 0L;
            this.rocketOxygenDroplets = 0L;
            this.rocketCargo.clearContent();
            this.rebuildFluidStorage();
        } finally {
            this.tearingDownRocket = false;
        }
        this.level.playSound(null, padCenter.above(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.0F, 0.85F);
        this.sync();
        return root;
    }

    /**
     * Atomically deploys a rocket carried by a {@code rocket_transporter_chassis} onto this formed
     * platform (erecting vertically on {@link PlatformType#VERTICAL} or placing horizontally on
     * {@link PlatformType#HORIZONTAL}).
     */
    public boolean deployRocketFromTransporter(CompoundTag rocketTag, HolderLookup.Provider registries) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown || this.tearingDownRocket
                || this.isRocketAssembled() || this.isAssemblyInProgress() || rocketTag == null
                || !rocketTag.contains("Parts", Tag.TAG_LIST)) {
            return false;
        }

        ListTag partsList = rocketTag.getList("Parts", Tag.TAG_COMPOUND);
        if (partsList.isEmpty()) {
            return false;
        }

        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        boolean horizontal = this.platformType == PlatformType.HORIZONTAL;
        PlatformBlueprint blueprint = this.getActiveBlueprint();

        record ParsedPart(ItemStack stack, RocketPartConfig cfg, int rx, int ry, int rz, float visX, float visZ, ItemStack drive) {
        }
        List<ParsedPart> parsed = new ArrayList<>(partsList.size());
        int maxDiam = 1;
        int totalLen = 0;
        for (int i = 0; i < partsList.size(); i++) {
            CompoundTag pt = partsList.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(registries, pt.getCompound("Item"));
            if (stack.isEmpty() || !(stack.getItem() instanceof ModularRocketPartBlockItem partItem)) {
                return false;
            }
            RocketPartConfig cfg = partItem.getConfig(stack);
            int rx = pt.getInt("RelX");
            int ry = pt.getInt("RelY");
            int rz = pt.getInt("RelZ");
            maxDiam = Math.max(maxDiam, Math.max(cfg.diameter(), cfg.topDiameter()));
            totalLen = Math.max(totalLen, ry + Math.max(1, cfg.heightBlocks()));
            ItemStack drive = pt.contains("ScienceDrive", Tag.TAG_COMPOUND)
                    ? ItemStack.parseOptional(registries, pt.getCompound("ScienceDrive"))
                    : ItemStack.EMPTY;
            parsed.add(new ParsedPart(stack, cfg, rx, ry, rz, pt.getFloat("VisOffX"), pt.getFloat("VisOffZ"), drive));
        }

        if (maxDiam > this.platformSize.padDeckWidth()) {
            return false;
        }
        if (rocketTag.contains("CrossfeedMode", Tag.TAG_STRING)) {
            String rawCf = rocketTag.getString("CrossfeedMode");
            for (CrossfeedMode mode : CrossfeedMode.values()) {
                if (mode.name().equalsIgnoreCase(rawCf)) {
                    this.selectedCrossfeed = mode;
                    break;
                }
            }
        }

        int centerLocalY = horizontal ? Math.min(blueprint.clearanceMax().getY(), 1 + (maxDiam / 2)) : 1;
        int baseLocalZ = horizontal ? Math.max(blueprint.clearanceMin().getZ(), -(totalLen / 2)) : 0;

        // Validate every part footprint before placing any block
        Set<Long> reservedVoxels = new HashSet<>();
        List<BlockPos> origins = new ArrayList<>(parsed.size());
        for (ParsedPart p : parsed) {
            BlockPos origin;
            if (horizontal) {
                int lz = baseLocalZ + p.ry();
                if (lz + Math.max(1, p.cfg().heightBlocks()) - 1 > blueprint.clearanceMax().getZ()) {
                    return false;
                }
                origin = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(p.rx(), centerLocalY + p.rz(), lz));
            } else {
                origin = PlatformBlueprint.toWorldPos(padCenter, facing, new BlockPos(p.rx(), 1 + p.ry(), p.rz()));
                if (origin.getY() + Math.max(1, p.cfg().heightBlocks()) > this.level.getMaxBuildHeight()) {
                    return false;
                }
            }
            Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> fp = FootprintMode.computeLocalFootprint(p.cfg(), false);
            for (BlockPos local : fp.keySet()) {
                BlockPos wp = FootprintMode.toWorldPos(origin, facing, local, horizontal);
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
        for (int i = 0; i < parsed.size(); i++) {
            ParsedPart p = parsed.get(i);
            BlockPos origin = origins.get(i);
            BlockPos placed = this.placePartStackAt(origin, facing, p.stack(), p.visX(), p.visZ(), horizontal);
            if (placed != null) {
                placedPositions.add(placed);
                if (!p.drive().isEmpty() && this.level.getBlockEntity(placed) instanceof ModularRocketPartBlockEntity be) {
                    be.setScienceDrive(p.drive());
                }
            }
        }
        if (placedPositions.isEmpty()) {
            return false;
        }

        this.stageFuelDroplets.clear();
        if (rocketTag.contains("StageFuels", Tag.TAG_LIST)) {
            ListTag stageList = rocketTag.getList("StageFuels", Tag.TAG_COMPOUND);
            for (int i = 0; i < stageList.size(); i++) {
                CompoundTag st = stageList.getCompound(i);
                this.stageFuelDroplets.put(st.getInt("Stage"), st.getLong("Droplets"));
            }
        }
        this.boosterFuelDroplets.clear();
        if (rocketTag.contains("BoosterFuels", Tag.TAG_LIST)) {
            ListTag boosterList = rocketTag.getList("BoosterFuels", Tag.TAG_COMPOUND);
            for (int i = 0; i < boosterList.size(); i++) {
                CompoundTag bt = boosterList.getCompound(i);
                this.boosterFuelDroplets.put(bt.getString("Group"), bt.getLong("Droplets"));
            }
        }
        this.stageOxidizerDroplets.clear();
        if (rocketTag.contains("StageOxidizers", Tag.TAG_LIST)) {
            ListTag stageOxList = rocketTag.getList("StageOxidizers", Tag.TAG_COMPOUND);
            for (int i = 0; i < stageOxList.size(); i++) {
                CompoundTag st = stageOxList.getCompound(i);
                this.stageOxidizerDroplets.put(st.getInt("Stage"), st.getLong("Droplets"));
            }
        }
        this.boosterOxidizerDroplets.clear();
        if (rocketTag.contains("BoosterOxidizers", Tag.TAG_LIST)) {
            ListTag boosterOxList = rocketTag.getList("BoosterOxidizers", Tag.TAG_COMPOUND);
            for (int i = 0; i < boosterOxList.size(); i++) {
                CompoundTag bt = boosterOxList.getCompound(i);
                this.boosterOxidizerDroplets.put(bt.getString("Group"), bt.getLong("Droplets"));
            }
        }
        this.rocketEnergy = Math.max(0L, rocketTag.getLong("RocketEnergy"));
        this.rocketOxygenDroplets = Math.max(0L, rocketTag.getLong("RocketOxygen"));
        this.rocketCargo.clearContent();
        if (rocketTag.contains("RocketCargo", Tag.TAG_LIST)) {
            ListTag cargoList = rocketTag.getList("RocketCargo", Tag.TAG_COMPOUND);
            for (int i = 0; i < cargoList.size(); i++) {
                CompoundTag ct = cargoList.getCompound(i);
                int slot = ct.getInt("Slot");
                if (slot >= 0 && slot < this.rocketCargo.getContainerSize()) {
                    ItemStack.parse(registries, ct).ifPresent(st -> this.rocketCargo.setItem(slot, st));
                }
            }
        }

        this.registerAssembledRocketParts(placedPositions);
        this.level.playSound(null, padCenter.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.95F);
        this.sync();
        return true;
    }

    /**
     * Tears down all mounted modular rocket parts currently standing on this formed launch pad
     * without dropping them in-world and returns them into {@link #rocketSlots} (bottom-to-top),
     * overflowing into the player's inventory (or dropping at the terminal if full).
     */
    public boolean recallRocketToSlots(@Nullable Player player) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown || this.tearingDownRocket) {
            return false;
        }
        List<MountedRocketPart> mounted = this.scanRocketOnPad().parts();
        if (mounted.isEmpty()) {
            if (this.rocketAssembled || !this.assembledRocketParts.isEmpty()) {
                this.assembledRocketParts.clear();
                this.rocketAssembled = false;
                this.rocketFuelDroplets = 0L;
                this.rocketEnergy = 0L;
                this.rocketOxygenDroplets = 0L;
                this.sync();
            }
            return false;
        }

        this.tearingDownRocket = true;
        int recalled = 0;
        try {
            for (MountedRocketPart part : mounted) {
                if (!(this.level.getBlockEntity(part.pos()) instanceof ModularRocketPartBlockEntity partBe) || partBe.isRemoved()) {
                    continue;
                }
                ItemStack itemStack = partBe.createConfiguredStack();
                partBe.clearAssembledTerminalPosQuiet();
                partBe.tearDown(this.level, null, player, false);

                if (player != null) {
                    if (!player.getInventory().add(itemStack)) {
                        player.drop(itemStack, false);
                    }
                } else {
                    boolean placedInSlot = false;
                    for (int i = 0; i < ROCKET_SLOT_COUNT; i++) {
                        if (this.rocketSlots.getItem(i).isEmpty()) {
                            this.rocketSlots.setItem(i, itemStack);
                            placedInSlot = true;
                            break;
                        }
                    }
                    if (!placedInSlot) {
                        Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, itemStack);
                    }
                }
                recalled++;
            }

            this.assembledRocketParts.clear();
            this.rocketAssembled = false;
            this.rocketFuelDroplets = 0L;
            this.rocketEnergy = 0L;
            this.rocketOxygenDroplets = 0L;
            if (this.level != null && !this.isRocketCargoEmpty()) {
                Containers.dropContents(this.level, this.getPadCenterPos().above(), this.rocketCargo);
            }
            this.rocketCargo.clearContent();
        } finally {
            this.tearingDownRocket = false;
        }

        if (recalled > 0) {
            this.level.playSound(null, this.getPadCenterPos().above(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.85F, 1.0F);
            this.sync();
            return true;
        }
        return false;
    }

    /**
     * Triggers or retracts mechanical animations for mounted rocket parts on this formed platform.
     * {@code index == -1} activates all triggerable parts; {@code index == -2} retracts all parts;
     * {@code index >= 0} toggles the specific mounted part at that index.
     */
    public boolean triggerRocketPartAnimation(int index) {
        if (this.level == null || this.level.isClientSide || !this.formed) {
            return false;
        }
        RocketPadSummary summary = this.scanRocketOnPad();
        List<MountedRocketPart> parts = summary.parts();
        if (parts.isEmpty()) {
            return false;
        }
        boolean changed = false;
        if (index == -1 || index == -2) {
            boolean targetState = index == -1;
            for (MountedRocketPart part : parts) {
                if (part.supportsAnimation()
                        && this.level.getBlockEntity(part.pos()) instanceof ModularRocketPartBlockEntity partBe) {
                    changed |= partBe.setAnimationActive(targetState);
                }
            }
            return changed;
        }
        if (index < 0 || index >= parts.size()) {
            return false;
        }
        MountedRocketPart target = parts.get(index);
        if (this.level.getBlockEntity(target.pos()) instanceof ModularRocketPartBlockEntity partBe) {
            return partBe.toggleAnimation();
        }
        return false;
    }

    /**
     * Toggles the walkable airlock hatch on a mounted rocket part on this formed platform.
     */
    public boolean toggleRocketPartHatch(int index) {
        if (this.level == null || this.level.isClientSide || !this.formed) {
            return false;
        }
        List<MountedRocketPart> parts = this.scanRocketOnPad().parts();
        if (index < 0 || index >= parts.size()) {
            return false;
        }
        MountedRocketPart target = parts.get(index);
        if (this.level.getBlockEntity(target.pos()) instanceof ModularRocketPartBlockEntity partBe) {
            return partBe.toggleHatch();
        }
        return false;
    }

    public record MountedRocketPart(
            BlockPos pos,
            String displayName,
            RocketPartCategory category,
            int diameter,
            int heightBlocks,
            int relativeY,
            boolean supportsAnimation,
            boolean animationActive,
            boolean walkableInterior,
            boolean hatchOpen,
            @Nullable RocketPartConfig config
    ) {
    }

    public record RocketPadSummary(
            List<MountedRocketPart> parts,
            boolean unifiedAssembly,
            double dryMassKg,
            double wetMassKg,
            double currentWetMassKg,
            double totalThrustKn,
            long currentFuelDroplets,
            long totalFuelDroplets,
            long currentEnergy,
            long energyCapacity,
            long energyGenerationPerTick,
            long currentOxygenDroplets,
            long oxygenCapacityDroplets,
            double twr,
            double currentTwr,
            double estimatedDeltaV,
            double currentDeltaV,
            int maxDiameter,
            int allowedDiameter,
            boolean hasCommand,
            boolean hasTank,
            boolean hasEngine,
            boolean diameterWithinLimit,
            double minIntegrityFraction,
            double avgIntegrityFraction,
            double minThermalToleranceKelvin,
            double minPressureToleranceAtm
    ) {
        public static final RocketPadSummary EMPTY = new RocketPadSummary(
                List.of(), false, 0.0, 0.0, 0.0, 0.0, 0L, 0L, 0L, 0L, 0L, 0L, 0L,
                0.0, 0.0, 0.0, 0.0, 0, 1, false, false, false, true, 1.0, 1.0, 0.0, 0.0
        );

        public boolean readyForLaunch() {
            return !this.parts.isEmpty()
                    && this.hasCommand
                    && this.hasTank
                    && this.hasEngine
                    && this.twr >= 1.0
                    && this.diameterWithinLimit;
        }
    }

    public void setPlatformType(PlatformType type) {
        if (this.formed || type == null) {
            return;
        }
        this.platformType = type;
        this.platformSize = PlatformSize.clampForType(this.platformType, this.platformSize);
        this.clampPreviewLayerY();
        if (this.detectedPadSpan == 0) {
            this.padCenterOffset = computeDefaultPadCenterOffset(this.getFacing(), this.platformType, this.platformSize);
        }
        this.sync();
    }

    public void setPlatformSize(PlatformSize size) {
        if (this.formed || size == null) {
            return;
        }
        this.platformSize = PlatformSize.clampForType(this.platformType, size);
        this.clampPreviewLayerY();
        if (this.detectedPadSpan == 0) {
            this.padCenterOffset = computeDefaultPadCenterOffset(this.getFacing(), this.platformType, this.platformSize);
        }
        this.sync();
    }

    public void setPreviewEnabled(boolean previewEnabled) {
        this.previewEnabled = previewEnabled;
        this.sync();
    }

    public void togglePreview() {
        this.previewEnabled = !this.previewEnabled;
        this.sync();
    }

    public void setPreviewLayerY(int layerY) {
        int maxY = this.getActiveBlueprint().maxY();
        if (layerY < -1) {
            this.previewLayerY = -1;
        } else {
            this.previewLayerY = Math.min(layerY, maxY);
        }
        this.sync();
    }

    private void clampPreviewLayerY() {
        int maxY = this.getActiveBlueprint().maxY();
        if (this.previewLayerY > maxY) {
            this.previewLayerY = maxY;
        }
    }

    /**
     * Scans near this terminal for an adjacent {@link dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock}
     * deck and snaps pad center, platform type, and size to match it; falls back to a safe offset behind the terminal
     * when no pad is found.
     *
     * @return {@code true} if an adjacent launch pad deck was detected.
     */
    public boolean autoDetectPad() {
        if (this.level == null || this.formed) {
            return false;
        }
        Direction facing = this.getFacing();
        PlatformPadDetector.DetectionResult result = PlatformPadDetector.detectAdjacentPad(this.level, this.worldPosition, facing);
        if (result != null) {
            this.padCenterOffset = result.padCenter().subtract(this.worldPosition);
            this.platformType = result.suggestedType();
            this.platformSize = PlatformSize.clampForType(this.platformType, result.suggestedSize());
            this.detectedPadSpan = Math.max(result.widthX(), result.depthZ());
            this.clampPreviewLayerY();
            this.sync();
            return true;
        }
        this.detectedPadSpan = 0;
        this.padCenterOffset = computeDefaultPadCenterOffset(facing, this.platformType, this.platformSize);
        this.sync();
        return false;
    }

    /**
     * Validates and assembles the configured platform multiblock on the server, replacing all blueprint
     * structural blocks with shape-matched {@link dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock}s
     * linked via chunk attachments while persisting every original {@link BlockState} for lossless restoration.
     *
     * @return {@code true} if the platform assembled successfully.
     */
    public boolean assemblePlatform() {
        return this.assemblePlatform(false);
    }

    /**
     * Assembles the configured platform multiblock on the server. When {@code creativeBypass} is {@code true},
     * structural validation is skipped so creative-mode players can form the platform directly without placing
     * every skeleton block first; any missing blueprint positions are recorded as their canonical structural
     * blocks so disassembling restores a complete structure.
     *
     * @param creativeBypass Whether to bypass structural block validation (creative mode only).
     * @return {@code true} if the platform assembled successfully.
     */
    public boolean assemblePlatform(boolean creativeBypass) {
        if (this.level == null || this.level.isClientSide || this.formed || this.tearingDown) {
            return false;
        }

        PlatformBlueprint blueprint = this.getActiveBlueprint();
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        if (!creativeBypass) {
            PlatformBlueprint.ValidationSummary summary = blueprint.validate(this.level, padCenter, facing, this.worldPosition);
            if (!summary.readyToAssemble()) {
                return false;
            }
        }

        // Pass 1: capture every original structural BlockState (excluding live upgrade sockets) before clearing
        Map<Long, BlockState> captured = new LinkedHashMap<>(blueprint.entries().size());
        Map<Long, BlockState> rollbackStates = new LinkedHashMap<>(blueprint.entries().size());
        List<BlockPos> socketWorldPositions = new ArrayList<>(blueprint.socketLocalPositions().size());
        Set<BlockPos> socketWorldSet = new HashSet<>(blueprint.socketLocalPositions().size() * 2);

        for (PlatformBlueprint.Entry entry : blueprint.entries()) {
            BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, entry.localPos()).immutable();
            if (worldPos.equals(this.worldPosition)) {
                continue;
            }
            BlockState existing = this.level.getBlockState(worldPos);
            rollbackStates.put(worldPos.asLong(), existing);
            if (entry.role() == PlatformBlockRole.UPGRADE_SOCKET) {
                socketWorldPositions.add(worldPos);
                socketWorldSet.add(worldPos);
                continue;
            }
            BlockState stateToSave = (creativeBypass && !entry.role().matches(existing))
                    ? entry.role().getBlock().defaultBlockState()
                    : existing;
            captured.put(worldPos.asLong(), stateToSave);
        }

        this.savedBlocks.clear();
        this.savedBlocks.putAll(captured);
        this.activeProxies.clear();
        this.activeSockets.clear();

        try {
            for (Long packedPos : captured.keySet()) {
                this.level.setBlock(BlockPos.of(packedPos), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }

            // Ensure every Upgrade Wing socket stays live in-world and bound to this master
            BlockState defaultSocketState = GCBlocks.PLATFORM_UPGRADE_SOCKET.defaultBlockState()
                    .setValue(PlatformUpgradeSocketBlock.FACING, facing);
            for (int i = 0; i < socketWorldPositions.size(); i++) {
                BlockPos socketPos = socketWorldPositions.get(i);
                BlockState existing = this.level.getBlockState(socketPos);
                if (creativeBypass && !existing.is(GCBlocks.PLATFORM_UPGRADE_SOCKET)) {
                    this.level.setBlock(socketPos, defaultSocketState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                if (this.level.getBlockEntity(socketPos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
                    socketBe.bindToMaster(this.worldPosition, i);
                }
                this.activeSockets.add(socketPos);
            }

            // Pass 2: place shape-matched invisible collision proxies at the exact voxelized 3D model coordinates
            List<PlatformCollisionRegistry.CollisionVoxel> collisionVoxels = PlatformCollisionRegistry.get(this.platformType, this.platformSize);
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            Set<BlockPos> ioPortOutwardCells = new HashSet<>(blueprint.ioPorts().size() * 2);
            List<BlockPos> ioPortWorldCells = new ArrayList<>(blueprint.ioPorts().size());
            for (PlatformBlueprint.IoPort port : blueprint.ioPorts()) {
                ioPortWorldCells.add(PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos()).immutable());
                ioPortOutwardCells.add(PlatformBlueprint.toWorldPos(
                        padCenter, facing, port.localPos().relative(port.localOutwardFacing())
                ).immutable());
            }

            if (!collisionVoxels.isEmpty()) {
                BlockPos terminalUpperPos = this.worldPosition.above();
                for (PlatformCollisionRegistry.CollisionVoxel voxel : collisionVoxels) {
                    BlockPos proxyPos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                    if (proxyPos.equals(this.worldPosition)
                            || proxyPos.equals(terminalUpperPos)
                            || socketWorldSet.contains(proxyPos)
                            || ioPortOutwardCells.contains(proxyPos)
                            || !this.level.isInWorldBounds(proxyPos)) {
                        continue;
                    }
                    BlockState existingState = this.level.getBlockState(proxyPos);
                    if (!existingState.isAir() && !existingState.canBeReplaced() && !(existingState.getBlock() instanceof PlatformProxyBlock)) {
                        // Excavate natural terrain inside below-deck flame trenches (by < 0) and archive it for clean restoration (BUG-004a)
                        if (voxel.localPos().getY() < 0
                                && !existingState.hasBlockEntity()
                                && existingState.getDestroySpeed(this.level, proxyPos) >= 0.0F
                                && MultiblockLinkManager.getMasterPos(this.level, proxyPos) == null) {
                            long packedPos = proxyPos.asLong();
                            rollbackStates.putIfAbsent(packedPos, existingState);
                            this.savedBlocks.putIfAbsent(packedPos, existingState);
                        } else {
                            continue;
                        }
                    }
                    int voxelLight = PlatformCollisionRegistry.getLightLevel(this.platformType, this.platformSize, voxel.localPos());
                    BlockState proxyState = PlatformProxyBlock.withLight(
                            proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, voxel.shape()),
                            voxelLight
                    );
                    this.level.setBlock(proxyPos, proxyState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    this.activeProxies.add(proxyPos);
                }
            } else {
                // Fallback to blueprint entries if collision voxel map is unavailable
                for (PlatformBlueprint.Entry entry : blueprint.entries()) {
                    BlockPos proxyPos = PlatformBlueprint.toWorldPos(padCenter, facing, entry.localPos()).immutable();
                    if (proxyPos.equals(this.worldPosition) || socketWorldSet.contains(proxyPos) || ioPortOutwardCells.contains(proxyPos)) {
                        continue;
                    }
                    BlockState proxyState = proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, entry.formedShape());
                    this.level.setBlock(proxyPos, proxyState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    this.activeProxies.add(proxyPos);
                }
            }

            // Guarantee every lateral I/O port block has an active proxy so pipes/wires/loaders always link cleanly
            for (BlockPos ioPos : ioPortWorldCells) {
                if (!this.activeProxies.contains(ioPos) && !ioPos.equals(this.worldPosition) && this.level.isInWorldBounds(ioPos)) {
                    BlockState existingState = this.level.getBlockState(ioPos);
                    if (existingState.isAir() || existingState.canBeReplaced() || existingState.getBlock() instanceof PlatformProxyBlock) {
                        BlockState proxyState = proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, dev.galacticraft.api.multiblock.BoundsShape.FULL);
                        this.level.setBlock(ioPos, proxyState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        this.activeProxies.add(ioPos);
                    }
                }
            }

            // Place shape-matched collision & workbench interaction proxies for installed vertical_11x11 Campus Labs
            if (this.platformType == PlatformType.VERTICAL && this.platformSize == PlatformSize.SIZE_11X11 && this.installedCampusLabMask != 0) {
                Set<BlockPos> placedProxySet = new HashSet<>(this.activeProxies);
                for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                    if (!lab.isActiveIn(this.installedCampusLabMask)) {
                        continue;
                    }
                    PlatformCollisionRegistry.CampusLabCollisionMap labMap = PlatformCollisionRegistry.getCampusLab(lab);
                    for (PlatformCollisionRegistry.CollisionVoxel voxel : labMap.voxels()) {
                        BlockPos proxyPos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                        if (placedProxySet.contains(proxyPos)
                                || proxyPos.equals(this.worldPosition)
                                || socketWorldSet.contains(proxyPos)
                                || ioPortOutwardCells.contains(proxyPos)
                                || !this.level.isInWorldBounds(proxyPos)) {
                            continue;
                        }
                        BlockState existingState = this.level.getBlockState(proxyPos);
                        if (!existingState.isAir() && !existingState.canBeReplaced() && !(existingState.getBlock() instanceof PlatformProxyBlock)) {
                            continue;
                        }
                        int labLight = labMap.lightLevelAt(voxel.localPos());
                        BlockState proxyState = PlatformProxyBlock.withLight(
                                proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, voxel.shape()),
                                labLight
                        );
                        this.level.setBlock(proxyPos, proxyState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        this.activeProxies.add(proxyPos);
                        placedProxySet.add(proxyPos);
                    }
                }
            }

            // Batch-link all proxy & live socket coordinates to this master in chunk-grouped updates
            if (!this.activeProxies.isEmpty()) {
                MultiblockLinkManager.linkAll(this.level, this.activeProxies, this.worldPosition);
            }
            if (!this.activeSockets.isEmpty()) {
                MultiblockLinkManager.linkAll(this.level, this.activeSockets, this.worldPosition);
            }

            this.upgradeSlots.clear();
            int slotCapacity = this.platformSize.wingSocketCount(this.platformType);
            for (int i = 0; i < slotCapacity; i++) {
                this.upgradeSlots.add(new PlatformUpgradeSlotState());
            }
            this.activeUpgradeProxies.clear();
            this.activeDoorProxies.clear();
            this.installedUpgradeMask = 0;
            this.installedCampusLabMask = 0;
            for (var labSlot : this.campusLabSlots) {
                labSlot.clear();
            }
            for (var labBuf : this.campusLabBuffers) {
                labBuf.clear();
            }
            this.cleanroomDoorOpen = false;
            this.cleanroomDoorOpenProgress = 0.0F;
            this.cleanroomDoorPrevOpen = 0.0F;
            this.cleanroomDoorInitialized = true;
            this.saveSchemaVersion = CURRENT_SAVE_SCHEMA_VERSION;
            this.proxyLightsSynced = true;
            this.formed = true;
            if (this.level instanceof ServerLevel serverLevel) {
                this.ensurePadRegistered(serverLevel);
                PlatformDefenseRegistry.register(serverLevel, this.worldPosition);
            }
            BlockState currentState = this.getBlockState();
            if (currentState.hasProperty(HangarTerminalBlock.ACTIVE) && !currentState.getValue(HangarTerminalBlock.ACTIVE)) {
                this.level.setBlock(this.worldPosition, currentState.setValue(HangarTerminalBlock.ACTIVE, true), Block.UPDATE_ALL);
            }
            this.sync();
            return true;
        } catch (RuntimeException e) {
            // Roll back cleanly so an unexpected failure never destroys the player's structural blocks
            dev.galacticraft.mod.Constant.LOGGER.error("Failed to assemble platform {} {} at {}; rolling back structural blocks",
                    this.platformType, this.platformSize, this.worldPosition, e);
            if (!this.activeProxies.isEmpty()) {
                try {
                    MultiblockLinkManager.unlinkAll(this.level, this.activeProxies);
                } catch (RuntimeException ignored) {
                }
                for (BlockPos proxyPos : this.activeProxies) {
                    if (this.level.getBlockState(proxyPos).getBlock() instanceof PlatformProxyBlock) {
                        this.level.setBlock(proxyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
            if (!this.activeSockets.isEmpty()) {
                try {
                    MultiblockLinkManager.unlinkAll(this.level, this.activeSockets);
                } catch (RuntimeException ignored) {
                }
                for (BlockPos socketPos : this.activeSockets) {
                    if (this.level.getBlockEntity(socketPos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
                        socketBe.unbindMaster();
                    }
                }
            }
            for (Map.Entry<Long, BlockState> entry : rollbackStates.entrySet()) {
                this.level.setBlock(BlockPos.of(entry.getKey()), entry.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            this.activeProxies.clear();
            this.activeUpgradeProxies.clear();
            this.activeDoorProxies.clear();
            this.activeSockets.clear();
            this.upgradeSlots.clear();
            this.savedBlocks.clear();
            this.proxyLightsSynced = false;
            this.formed = false;
            if (this.level instanceof ServerLevel serverLevel) {
                this.unregisterFromGlobalIndex(serverLevel);
                PlatformDefenseRegistry.unregister(serverLevel, this.worldPosition);
            }
            this.sync();
            return false;
        }
    }

    /**
     * Disassembles a formed platform multiblock on the server, unlinking all proxies and restoring every
     * original structural block except an optional broken proxy position.
     *
     * @param brokenProxyPos  Optional proxy position that was broken to trigger disassembly.
     * @param dropBrokenBlock Whether to drop the original structural block's loot at {@code brokenProxyPos}.
     */
    public void disassemblePlatform(@Nullable BlockPos brokenProxyPos, boolean dropBrokenBlock) {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }

        this.tearingDown = true;
        try {
            this.cancelProgressiveAssembly(null);
            this.unbindAssembledRocket();
            this.dropAllUpgradeItems();
            this.dropAllCampusLabKitsAndBuffers();

            List<BlockPos> toClear = !this.activeProxies.isEmpty()
                    ? new ArrayList<>(this.activeProxies)
                    : new ArrayList<>(this.savedBlocks.size());
            if (toClear.isEmpty()) {
                for (Long packedPos : this.savedBlocks.keySet()) {
                    toClear.add(BlockPos.of(packedPos));
                }
            }

            if (!this.activeUpgradeProxies.isEmpty()) {
                toClear.addAll(this.activeUpgradeProxies);
            }
            if (!this.activeDoorProxies.isEmpty()) {
                toClear.addAll(this.activeDoorProxies);
            }
            if (!this.activeElevatorProxies.isEmpty()) {
                toClear.addAll(this.activeElevatorProxies);
            }
            if (!this.activeCrewBridgeProxies.isEmpty()) {
                toClear.addAll(this.activeCrewBridgeProxies);
            }
            MultiblockLinkManager.unlinkAll(this.level, toClear);

            if (!this.activeSockets.isEmpty()) {
                MultiblockLinkManager.unlinkAll(this.level, this.activeSockets);
                for (BlockPos socketPos : this.activeSockets) {
                    if (!socketPos.equals(brokenProxyPos)
                            && this.level.isLoaded(socketPos)
                            && this.level.getBlockEntity(socketPos) instanceof PlatformUpgradeSocketBlockEntity socketBe) {
                        socketBe.unbindMaster();
                    }
                }
            }

            for (BlockPos proxyPos : toClear) {
                BlockState current = this.level.getBlockState(proxyPos);
                if (current.getBlock() instanceof PlatformProxyBlock) {
                    this.level.setBlock(proxyPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }

            for (Map.Entry<Long, BlockState> entry : this.savedBlocks.entrySet()) {
                BlockPos pos = BlockPos.of(entry.getKey());
                BlockState originalState = entry.getValue();
                if (pos.equals(brokenProxyPos)) {
                    this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    if (dropBrokenBlock && !originalState.isAir()) {
                        Block.dropResources(originalState, this.level, pos);
                    }
                } else {
                    this.level.setBlock(pos, originalState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }

            this.activeProxies.clear();
            this.activeUpgradeProxies.clear();
            this.activeDoorProxies.clear();
            this.activeSockets.clear();
            this.upgradeSlots.clear();
            this.installedUpgradeMask = 0;
            this.installedCampusLabMask = 0;
            for (var labSlot : this.campusLabSlots) {
                labSlot.clear();
            }
            for (var labBuf : this.campusLabBuffers) {
                labBuf.clear();
            }
            this.cleanroomDoorOpen = false;
            this.cleanroomDoorOpenProgress = 0.0F;
            this.cleanroomDoorPrevOpen = 0.0F;
            this.activeElevatorProxies.clear();
            this.activeCrewBridgeProxies.clear();
            this.lastElevatorBlockY = Integer.MIN_VALUE;
            this.lastElevatorWorldY = Double.NaN;
            this.elevatorCurrentStopIndex = 0;
            this.elevatorTargetStopIndex = 0;
            this.elevatorCurrentLocalY = 1.0D;
            this.elevatorPrevLocalY = 1.0D;
            this.elevatorInitialized = false;
            this.crewBridgeCurrentLocalY = 1.0D;
            this.crewBridgePrevLocalY = 1.0D;
            this.crewBridgeTargetLocalY = 1.0D;
            this.crewBridgeCurrentExtension = 0.0D;
            this.crewBridgePrevExtension = 0.0D;
            this.crewBridgeTargetExtension = 0.0D;
            this.crewBridgeActive = false;
            this.crewBridgeInitialized = false;
            this.lastCrewBridgeProxyKey = Long.MIN_VALUE;
            this.savedBlocks.clear();
            this.proxyLightsSynced = false;
            this.formed = false;
            if (this.level instanceof ServerLevel serverLevel) {
                this.unregisterFromGlobalIndex(serverLevel);
                PlatformDefenseRegistry.unregister(serverLevel, this.worldPosition);
            }

            BlockState currentTerminalState = this.level.getBlockState(this.worldPosition);
            if (currentTerminalState.getBlock() instanceof HangarTerminalBlock
                    && currentTerminalState.hasProperty(HangarTerminalBlock.ACTIVE)
                    && currentTerminalState.getValue(HangarTerminalBlock.ACTIVE)) {
                this.level.setBlock(this.worldPosition, currentTerminalState.setValue(HangarTerminalBlock.ACTIVE, false), Block.UPDATE_ALL);
            }

            this.sync();
        } finally {
            this.tearingDown = false;
        }
    }

    private static BlockPos computeDefaultPadCenterOffset(Direction facing, PlatformType type, PlatformSize size) {
        PlatformBlueprint blueprint = PlatformBlueprintRegistry.get(type, size);
        int halfExtent = Math.max(Math.abs(blueprint.minZ()), Math.abs(blueprint.maxZ()));
        Direction behind = facing != null && facing.getAxis().isHorizontal() ? facing.getOpposite() : Direction.SOUTH;
        int distance = halfExtent + 2;
        return new BlockPos(behind.getStepX() * distance, 0, behind.getStepZ() * distance);
    }

    public void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    // --- MultiVoxelMaster ---

    @Override
    public BlockPos getMasterPos() {
        return this.worldPosition;
    }

    @Override
    public void onProxyBroken(Level level, BlockPos proxyPos, @Nullable Player player, boolean dropItems) {
        if (!level.isClientSide && this.formed && !this.tearingDown) {
            this.disassemblePlatform(proxyPos, dropItems);
        }
    }

    public int getInstalledCampusLabMask() {
        return this.installedCampusLabMask;
    }

    public dev.galacticraft.mod.content.block.platform.CampusLabSlotState getCampusLabSlot(
            dev.galacticraft.mod.content.block.platform.CampusLabType lab
    ) {
        return this.campusLabSlots[lab.index()];
    }

    public dev.galacticraft.mod.content.block.platform.CampusLabBufferState getCampusLabBuffer(
            dev.galacticraft.mod.content.block.platform.CampusLabType lab
    ) {
        return this.campusLabBuffers[lab.index()];
    }

    public boolean isCampusLabUnderWork(dev.galacticraft.mod.content.block.platform.CampusLabType lab) {
        return this.platformType == PlatformType.VERTICAL
                && this.platformSize == PlatformSize.SIZE_11X11
                && lab != null
                && this.campusLabSlots[lab.index()].isWorkInProgress();
    }

    public boolean isCampusLabInstalled(dev.galacticraft.mod.content.block.platform.CampusLabType lab) {
        return this.platformType == PlatformType.VERTICAL
                && this.platformSize == PlatformSize.SIZE_11X11
                && lab != null
                && lab.isActiveIn(this.installedCampusLabMask);
    }

    /**
     * Starts constructing an endgame Campus Lab from the player's inventory kit on a formed
     * {@code vertical_11x11} platform. Lab construction (120s base scaled by difficulty) only
     * interdicts that specific Lab and NEVER blocks central pad rocket launches.
     */
    public boolean tryInstallCampusLabFromInventory(ServerPlayer player, int invSlot) {
        if (player == null || this.level == null || this.level.isClientSide) {
            return false;
        }
        if (invSlot < 0 || invSlot >= player.getInventory().getContainerSize()) {
            return false;
        }
        ItemStack stack = player.getInventory().getItem(invSlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof dev.galacticraft.mod.content.item.CampusLabKitItem kitItem)) {
            return false;
        }
        return this.tryInstallCampusLab(kitItem.getLabType(), stack, player);
    }

    public boolean tryInstallCampusLab(
            dev.galacticraft.mod.content.block.platform.CampusLabType lab,
            ItemStack stack,
            @Nullable ServerPlayer player
    ) {
        if (this.level == null || this.level.isClientSide || lab == null || stack.isEmpty()
                || !(stack.getItem() instanceof dev.galacticraft.mod.content.item.CampusLabKitItem kitItem)
                || kitItem.getLabType() != lab) {
            return false;
        }
        if (!this.formed || this.tearingDown || this.platformType != PlatformType.VERTICAL || this.platformSize != PlatformSize.SIZE_11X11) {
            this.notifyUpgradeOperator(player, "Campus Labs exigem plataforma Vertical 11x11 formada.", true);
            return false;
        }
        dev.galacticraft.mod.content.block.platform.CampusLabSlotState slot = this.campusLabSlots[lab.index()];
        if (!slot.isEmpty()) {
            this.notifyUpgradeOperator(player, "Este Campus Lab já está instalado ou em obra.", true);
            return false;
        }

        boolean creative = player != null && player.isCreative();
        GCModDifficulty difficulty = this.level instanceof ServerLevel sl
                ? DifficultyProfileSavedData.get(sl).getDifficulty()
                : GCModDifficulty.NORMAL;
        int buildTicks = dev.galacticraft.mod.content.item.CampusLabKitItem.scaledConstructionTicks(difficulty, creative);
        if (!creative) {
            stack.shrink(1);
        }

        if (buildTicks <= 0) {
            slot.setInstalled();
            this.applyCampusLabMaskWithoutSlotReset(this.installedCampusLabMask | lab.bitMask());
            this.level.playSound(null, this.campusLabWorldCenter(lab), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.1F);
            this.notifyUpgradeOperator(player, "Campus Lab " + lab.bayId().toUpperCase(java.util.Locale.ROOT) + " concluído instantaneamente.", false);
        } else {
            slot.beginInstall(buildTicks);
            this.level.playSound(null, this.campusLabWorldCenter(lab), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0F, 0.95F);
            this.notifyUpgradeOperator(
                    player,
                    "Obra do Campus Lab " + lab.bayId().toUpperCase(java.util.Locale.ROOT) + " iniciada (" + (buildTicks / 20) + "s · rampa central liberada).",
                    false
            );
            this.setChanged();
            this.sync();
        }
        return true;
    }

    public boolean tryRemoveOrCancelCampusLab(
            dev.galacticraft.mod.content.block.platform.CampusLabType lab,
            @Nullable ServerPlayer player
    ) {
        if (this.level == null || this.level.isClientSide || lab == null || !this.formed || this.tearingDown) {
            return false;
        }
        if (this.platformType != PlatformType.VERTICAL || this.platformSize != PlatformSize.SIZE_11X11) {
            return false;
        }
        dev.galacticraft.mod.content.block.platform.CampusLabSlotState slot = this.campusLabSlots[lab.index()];
        if (slot.isEmpty()) {
            return false;
        }
        BlockPos labCenter = this.campusLabWorldCenter(lab);

        if (slot.workState() == dev.galacticraft.mod.content.block.platform.CampusLabSlotState.WorkState.INSTALLING) {
            slot.clear();
            this.giveOrDropCampusLabKit(lab, player, labCenter);
            this.level.playSound(null, labCenter, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 0.95F);
            this.notifyUpgradeOperator(player, "Obra do Lab cancelada; kit devolvido.", false);
            this.setChanged();
            this.sync();
            return true;
        }

        if (slot.workState() == dev.galacticraft.mod.content.block.platform.CampusLabSlotState.WorkState.REMOVING) {
            slot.restoreInstalled();
            this.applyCampusLabMaskWithoutSlotReset(this.installedCampusLabMask | lab.bitMask());
            this.level.playSound(null, labCenter, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.85F, 1.05F);
            this.notifyUpgradeOperator(player, "Desmontagem do Lab cancelada; instalação reativada.", false);
            return true;
        }

        boolean creative = player != null && player.isCreative();
        GCModDifficulty difficulty = this.level instanceof ServerLevel sl
                ? DifficultyProfileSavedData.get(sl).getDifficulty()
                : GCModDifficulty.NORMAL;
        int removeTicks = dev.galacticraft.mod.content.item.CampusLabKitItem.scaledConstructionTicks(difficulty, creative);
        // Interdict only this Lab immediately (remove proxies while keeping central pad open)
        this.applyCampusLabMaskWithoutSlotReset(this.installedCampusLabMask & ~lab.bitMask());
        if (removeTicks <= 0) {
            slot.clear();
            this.campusLabBuffers[lab.index()].dropItems(this.level, labCenter);
            this.campusLabBuffers[lab.index()].clear();
            this.giveOrDropCampusLabKit(lab, player, labCenter);
            this.level.playSound(null, labCenter, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 1.0F);
            this.notifyUpgradeOperator(player, "Campus Lab removido.", false);
            this.setChanged();
            this.sync();
            return true;
        }

        slot.beginRemove(removeTicks);
        this.level.playSound(null, labCenter, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.95F, 0.9F);
        this.notifyUpgradeOperator(
                player,
                "Desmontagem do Lab iniciada (" + (removeTicks / 20) + "s · rampa central liberada).",
                false
        );
        this.setChanged();
        this.sync();
        return true;
    }

    private void tickCampusLabConstruction(Level level) {
        if (!this.formed || this.platformType != PlatformType.VERTICAL || this.platformSize != PlatformSize.SIZE_11X11) {
            return;
        }
        boolean anyWork = false;
        boolean changed = false;
        boolean periodicSync = (level.getGameTime() % 5L) == 0L;

        for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
            dev.galacticraft.mod.content.block.platform.CampusLabSlotState slot = this.campusLabSlots[lab.index()];
            if (!slot.isWorkInProgress()) {
                continue;
            }
            anyWork = true;
            BlockPos labCenter = this.campusLabWorldCenter(lab);
            if (level instanceof ServerLevel sl && (level.getGameTime() % 8L) == 0L) {
                float rawFrac = slot.workFraction();
                boolean removing = slot.workState() == dev.galacticraft.mod.content.block.platform.CampusLabSlotState.WorkState.REMOVING;
                float buildFrac = removing ? (1.0F - rawFrac) : rawFrac;
                float activeY = labCenter.getY() + 0.5F + 5.8F * net.minecraft.util.Mth.clamp(buildFrac / 0.90F, 0.0F, 1.0F);
                double angle = (level.getGameTime() * 0.35) + lab.index() * 1.57;
                double sx = labCenter.getX() + 0.5 + Math.cos(angle) * 3.8;
                double sz = labCenter.getZ() + 0.5 + Math.sin(angle) * 3.8;
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, sx, activeY, sz, 7, 0.45, 0.25, 0.45, 0.06);
                sl.sendParticles(ParticleTypes.SMALL_FLAME, sx, activeY, sz, 2, 0.2, 0.15, 0.2, 0.015);
            }
            if (slot.tickWork()) {
                if (slot.workState() == dev.galacticraft.mod.content.block.platform.CampusLabSlotState.WorkState.INSTALLING) {
                    slot.setInstalled();
                    this.applyCampusLabMaskWithoutSlotReset(this.installedCampusLabMask | lab.bitMask());
                    level.playSound(null, labCenter, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.15F);
                } else if (slot.workState() == dev.galacticraft.mod.content.block.platform.CampusLabSlotState.WorkState.REMOVING) {
                    slot.clear();
                    this.campusLabBuffers[lab.index()].dropItems(level, labCenter);
                    this.campusLabBuffers[lab.index()].clear();
                    this.giveOrDropCampusLabKit(lab, null, labCenter);
                    level.playSound(null, labCenter, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.9F, 0.95F);
                }
                changed = true;
            }
        }
        if (changed || (anyWork && periodicSync)) {
            this.setChanged();
            this.sync();
        }
    }

    private BlockPos campusLabWorldCenter(dev.galacticraft.mod.content.block.platform.CampusLabType lab) {
        BlockPos padCenter = this.getPadCenterPos();
        if (padCenter == null) {
            return this.worldPosition;
        }
        PlatformCollisionRegistry.CampusLabPlacement p = PlatformCollisionRegistry.getCampusLab(lab).placement();
        BlockPos local = new BlockPos(
                (int) Math.round(p.originX()),
                (int) Math.round(p.originY() + 1.0),
                (int) Math.round(p.originZ())
        );
        return PlatformBlueprint.toWorldPos(padCenter, this.getFacing(), local);
    }

    private void giveOrDropCampusLabKit(
            dev.galacticraft.mod.content.block.platform.CampusLabType lab,
            @Nullable ServerPlayer player,
            BlockPos dropPos
    ) {
        ItemStack kit = new ItemStack(dev.galacticraft.mod.content.item.GCItems.getCampusLabKitItem(lab));
        if (player != null) {
            if (!player.getInventory().add(kit)) {
                player.drop(kit, false);
            }
        } else if (this.level != null) {
            Containers.dropItemStack(this.level, dropPos.getX() + 0.5, dropPos.getY() + 0.5, dropPos.getZ() + 0.5, kit);
        }
    }

    private void dropAllCampusLabKitsAndBuffers() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
            dev.galacticraft.mod.content.block.platform.CampusLabSlotState slot = this.campusLabSlots[lab.index()];
            BlockPos dropPos = this.campusLabWorldCenter(lab);
            if (!slot.isEmpty()) {
                this.giveOrDropCampusLabKit(lab, null, dropPos);
            }
            slot.clear();
            this.campusLabBuffers[lab.index()].dropItems(this.level, dropPos);
            this.campusLabBuffers[lab.index()].clear();
        }
    }

    /**
     * Installs or removes one or more endgame Campus Labs on a formed {@code vertical_11x11}
     * platform immediately (admin / instant path), updating slot state, proxies, and client sync.
     */
    public boolean setInstalledCampusLabMask(int targetMask) {
        int nextMask = targetMask & dev.galacticraft.mod.content.block.platform.CampusLabType.ALL_MASK;
        boolean ok = this.applyCampusLabMaskWithoutSlotReset(nextMask);
        if (ok) {
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (lab.isActiveIn(nextMask)) {
                    this.campusLabSlots[lab.index()].setInstalled();
                } else {
                    this.campusLabSlots[lab.index()].clear();
                }
            }
            this.setChanged();
            this.sync();
        }
        return ok;
    }

    private boolean applyCampusLabMaskWithoutSlotReset(int targetMask) {
        if (!this.formed
                || this.tearingDown
                || this.platformType != PlatformType.VERTICAL
                || this.platformSize != PlatformSize.SIZE_11X11
                || this.level == null
                || this.level.isClientSide) {
            return false;
        }
        int nextMask = targetMask & dev.galacticraft.mod.content.block.platform.CampusLabType.ALL_MASK;
        if (nextMask == this.installedCampusLabMask) {
            return true;
        }
        BlockPos padCenter = this.getPadCenterPos();
        if (padCenter == null) {
            return false;
        }
        Direction facing = this.getFacing();
        int removedMask = this.installedCampusLabMask & ~nextMask;
        int addedMask = nextMask & ~this.installedCampusLabMask;

        if (removedMask != 0) {
            Set<BlockPos> keepPositions = new HashSet<>(this.activeSockets);
            keepPositions.addAll(this.activeUpgradeProxies);
            keepPositions.add(this.worldPosition);
            keepPositions.add(this.worldPosition.above());
            for (PlatformCollisionRegistry.CollisionVoxel baseVoxel : PlatformCollisionRegistry.get(PlatformType.VERTICAL, PlatformSize.SIZE_11X11)) {
                keepPositions.add(PlatformBlueprint.toWorldPos(padCenter, facing, baseVoxel.localPos()).immutable());
            }
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (!lab.isActiveIn(nextMask)) {
                    continue;
                }
                for (PlatformCollisionRegistry.CollisionVoxel voxel : PlatformCollisionRegistry.getCampusLab(lab).voxels()) {
                    keepPositions.add(PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable());
                }
                for (PlatformCollisionRegistry.CampusLabIoPortSpec port : PlatformCollisionRegistry.getCampusLab(lab).ioPorts()) {
                    keepPositions.add(PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos()).immutable());
                }
            }
            Set<BlockPos> activeProxySet = new HashSet<>(this.activeProxies);
            List<BlockPos> toRemove = new ArrayList<>();
            List<BlockPos> removedIoPorts = new ArrayList<>();
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (!lab.isActiveIn(removedMask)) {
                    continue;
                }
                PlatformCollisionRegistry.CampusLabCollisionMap labMap = PlatformCollisionRegistry.getCampusLab(lab);
                for (PlatformCollisionRegistry.CollisionVoxel voxel : labMap.voxels()) {
                    BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                    if (activeProxySet.contains(worldPos) && !keepPositions.contains(worldPos)) {
                        toRemove.add(worldPos);
                        activeProxySet.remove(worldPos);
                    }
                }
                for (PlatformCollisionRegistry.CampusLabIoPortSpec port : labMap.ioPorts()) {
                    BlockPos portWorldPos = PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos()).immutable();
                    removedIoPorts.add(portWorldPos);
                    if (activeProxySet.contains(portWorldPos) && !keepPositions.contains(portWorldPos)) {
                        toRemove.add(portWorldPos);
                        activeProxySet.remove(portWorldPos);
                    }
                }
            }
            if (!toRemove.isEmpty()) {
                MultiblockLinkManager.unlinkAll(this.level, toRemove);
                Set<BlockPos> removeSet = new HashSet<>(toRemove);
                this.activeProxies.removeIf(removeSet::contains);
                for (BlockPos pos : toRemove) {
                    if (this.level.isInWorldBounds(pos) && this.level.getBlockState(pos).getBlock() instanceof PlatformProxyBlock) {
                        this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
            for (BlockPos portPos : removedIoPorts) {
                if (this.level.isInWorldBounds(portPos)) {
                    this.level.updateNeighborsAt(portPos, Blocks.AIR);
                }
            }
        }

        if (addedMask != 0) {
            Set<BlockPos> placedProxySet = new HashSet<>(this.activeProxies);
            Set<BlockPos> socketWorldSet = new HashSet<>(this.activeSockets);
            Set<BlockPos> outwardIoCells = new HashSet<>();
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (!lab.isActiveIn(nextMask)) {
                    continue;
                }
                for (PlatformCollisionRegistry.CampusLabIoPortSpec port : PlatformCollisionRegistry.getCampusLab(lab).ioPorts()) {
                    BlockPos outwardLocal = port.localPos().relative(port.localOutwardFacing());
                    outwardIoCells.add(PlatformBlueprint.toWorldPos(padCenter, facing, outwardLocal).immutable());
                }
            }
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            List<BlockPos> newlyAdded = new ArrayList<>();
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (!lab.isActiveIn(addedMask)) {
                    continue;
                }
                for (PlatformCollisionRegistry.CollisionVoxel voxel : PlatformCollisionRegistry.getCampusLab(lab).voxels()) {
                    BlockPos proxyPos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                    if (placedProxySet.contains(proxyPos)
                            || proxyPos.equals(this.worldPosition)
                            || socketWorldSet.contains(proxyPos)
                            || outwardIoCells.contains(proxyPos)
                            || !this.level.isInWorldBounds(proxyPos)) {
                        continue;
                    }
                    BlockState existingState = this.level.getBlockState(proxyPos);
                    if (!existingState.isAir() && !existingState.canBeReplaced() && !(existingState.getBlock() instanceof PlatformProxyBlock)) {
                        continue;
                    }
                    PlatformCollisionRegistry.CampusLabCollisionMap labMap = PlatformCollisionRegistry.getCampusLab(lab);
                    int labLight = labMap.lightLevelAt(voxel.localPos());
                    BlockState proxyState = PlatformProxyBlock.withLight(
                            proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, voxel.shape()),
                            labLight
                    );
                    this.level.setBlock(proxyPos, proxyState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    this.activeProxies.add(proxyPos);
                    placedProxySet.add(proxyPos);
                    newlyAdded.add(proxyPos);
                }
                // Guarantee every external wall I/O port has a linked proxy so cables/pipes/hoppers always connect
                for (PlatformCollisionRegistry.CampusLabIoPortSpec port : PlatformCollisionRegistry.getCampusLab(lab).ioPorts()) {
                    BlockPos portWorldPos = PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos()).immutable();
                    if (!placedProxySet.contains(portWorldPos)
                            && !portWorldPos.equals(this.worldPosition)
                            && !socketWorldSet.contains(portWorldPos)
                            && this.level.isInWorldBounds(portWorldPos)) {
                        BlockState existing = this.level.getBlockState(portWorldPos);
                        if (existing.isAir() || existing.canBeReplaced() || existing.getBlock() instanceof PlatformProxyBlock) {
                            this.level.setBlock(portWorldPos, proxyBase, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                            this.activeProxies.add(portWorldPos);
                            placedProxySet.add(portWorldPos);
                            newlyAdded.add(portWorldPos);
                        }
                    }
                }
            }
            if (!newlyAdded.isEmpty()) {
                MultiblockLinkManager.linkAll(this.level, newlyAdded, this.worldPosition);
            }
            // Notify neighbors around external I/O ports so adjacent cables/pipes auto-connect immediately
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (!lab.isActiveIn(addedMask)) {
                    continue;
                }
                for (PlatformCollisionRegistry.CampusLabIoPortSpec port : PlatformCollisionRegistry.getCampusLab(lab).ioPorts()) {
                    BlockPos portWorldPos = PlatformBlueprint.toWorldPos(padCenter, facing, port.localPos()).immutable();
                    if (this.level.isInWorldBounds(portWorldPos)) {
                        this.level.updateNeighborsAt(portWorldPos, GCBlocks.PLATFORM_PROXY);
                    }
                }
            }
        }

        this.installedCampusLabMask = nextMask;
        if (!dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD.isActiveIn(nextMask)) {
            this.cleanroomDoorOpen = false;
            this.cleanroomDoorOpenProgress = 0.0F;
            this.cleanroomDoorPrevOpen = 0.0F;
        }
        this.syncCleanroomDoorProxies();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        return true;
    }

    public boolean isCleanroomDoorOpen() {
        return this.cleanroomDoorOpen;
    }

    public float getInterpolatedCleanroomDoorOpen(float partialTick) {
        float linear = net.minecraft.util.Mth.clamp(
                net.minecraft.util.Mth.lerp(partialTick, this.cleanroomDoorPrevOpen, this.cleanroomDoorOpenProgress),
                0.0F,
                1.0F
        );
        return linear * linear * (3.0F - 2.0F * linear);
    }

    /**
     * Toggles the NW Cleanroom hermetic transfer gate between closed and open on the server,
     * dynamically updating doorway collision proxies and broadcasting synced state to clients.
     */
    public boolean toggleCleanroomDoor(@Nullable Player player) {
        if (!this.formed
                || this.tearingDown
                || this.level == null
                || this.level.isClientSide
                || this.platformType != PlatformType.VERTICAL
                || this.platformSize != PlatformSize.SIZE_11X11
                || !dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD.isActiveIn(this.installedCampusLabMask)) {
            return false;
        }
        this.cleanroomDoorOpen = !this.cleanroomDoorOpen;
        this.cleanroomDoorOpenProgress = this.cleanroomDoorOpen ? 1.0F : 0.0F;
        this.cleanroomDoorPrevOpen = this.cleanroomDoorOpenProgress;
        this.syncCleanroomDoorProxies();
        BlockPos soundPos = player != null ? player.blockPosition() : this.worldPosition;
        this.level.playSound(
                null,
                soundPos,
                this.cleanroomDoorOpen ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                SoundSource.BLOCKS,
                0.85F,
                this.cleanroomDoorOpen ? 1.15F : 0.9F
        );
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable(this.cleanroomDoorOpen
                            ? "ui.galacticraft.campus_lab.cleanroom_door.opened"
                            : "ui.galacticraft.campus_lab.cleanroom_door.closed"),
                    true
            );
        }
        this.setChanged();
        this.sync();
        return true;
    }

    private void syncCleanroomDoorProxies() {
        if (this.level == null || this.level.isClientSide || this.tearingDown) {
            return;
        }
        BlockPos padCenter = this.getPadCenterPos();
        Direction facing = this.getFacing();
        PlatformCollisionRegistry.CampusLabCollisionMap cleanroomMap = PlatformCollisionRegistry.getCampusLab(
                dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD
        );
        boolean shouldBlockDoorway = this.formed
                && this.platformType == PlatformType.VERTICAL
                && this.platformSize == PlatformSize.SIZE_11X11
                && dev.galacticraft.mod.content.block.platform.CampusLabType.CLEANROOM_PAYLOAD.isActiveIn(this.installedCampusLabMask)
                && !this.cleanroomDoorOpen
                && padCenter != null;

        Set<BlockPos> baseOwned = new HashSet<>(this.activeProxies);
        baseOwned.addAll(this.activeUpgradeProxies);
        baseOwned.addAll(this.activeSockets);
        baseOwned.add(this.worldPosition);
        baseOwned.add(this.worldPosition.above());

        Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> desiredDoorProxies = new LinkedHashMap<>();
        List<BlockPos> sharedDoorPositions = new ArrayList<>();
        if (padCenter != null && !cleanroomMap.doors().isEmpty()) {
            for (PlatformCollisionRegistry.CampusLabDoorSpec door : cleanroomMap.doors()) {
                for (PlatformCollisionRegistry.CollisionVoxel voxel : door.closedVoxels()) {
                    BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                    if (!this.level.isInWorldBounds(worldPos)) {
                        continue;
                    }
                    if (baseOwned.contains(worldPos)) {
                        sharedDoorPositions.add(worldPos);
                    } else if (shouldBlockDoorway) {
                        desiredDoorProxies.putIfAbsent(worldPos, voxel.shape());
                    }
                }
            }
        }

        List<BlockPos> toRemove = new ArrayList<>();
        for (BlockPos existing : this.activeDoorProxies) {
            if (!desiredDoorProxies.containsKey(existing) && !baseOwned.contains(existing)) {
                toRemove.add(existing);
            }
        }
        if (!toRemove.isEmpty()) {
            MultiblockLinkManager.unlinkAll(this.level, toRemove);
            Set<BlockPos> removeSet = new HashSet<>(toRemove);
            this.activeDoorProxies.removeIf(removeSet::contains);
            for (BlockPos pos : toRemove) {
                if (this.level.isInWorldBounds(pos) && this.level.getBlockState(pos).getBlock() instanceof PlatformProxyBlock) {
                    this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }

        if (!desiredDoorProxies.isEmpty()) {
            Set<BlockPos> currentDoorSet = new HashSet<>(this.activeDoorProxies);
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            List<BlockPos> newlyAdded = new ArrayList<>();
            for (Map.Entry<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> entry : desiredDoorProxies.entrySet()) {
                BlockPos pos = entry.getKey();
                if (currentDoorSet.contains(pos) || baseOwned.contains(pos)) {
                    continue;
                }
                BlockState existingState = this.level.getBlockState(pos);
                if (!existingState.isAir() && !existingState.canBeReplaced() && !(existingState.getBlock() instanceof PlatformProxyBlock)) {
                    continue;
                }
                BlockState proxyState = proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, entry.getValue());
                this.level.setBlock(pos, proxyState, Block.UPDATE_ALL);
                this.activeDoorProxies.add(pos);
                currentDoorSet.add(pos);
                newlyAdded.add(pos);
            }
            if (!newlyAdded.isEmpty()) {
                MultiblockLinkManager.linkAll(this.level, newlyAdded, this.worldPosition);
            }
        }

        for (BlockPos sharedPos : sharedDoorPositions) {
            if (this.level.isLoaded(sharedPos)) {
                BlockState st = this.level.getBlockState(sharedPos);
                this.level.sendBlockUpdated(sharedPos, st, st, Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Synchronizes purely-extra {@link PlatformProxyBlock}s for all operational structure-integrated
     * upgrades ({@code struct_*}) so installed upgrades provide real solid collision without ever
     * overwriting or deleting base platform, socket, or Campus Lab proxies (BUG-004c).
     */
    private void syncUpgradeCollisionProxies() {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        BlockPos padCenter = this.getPadCenterPos();
        if (padCenter == null) {
            return;
        }
        Direction facing = this.getFacing();
        String platformKey = this.platformSize.modelKey(this.platformType);
        PlatformBlueprint blueprint = this.getActiveBlueprint();

        Set<BlockPos> baseOwned = new HashSet<>(this.activeProxies);
        baseOwned.addAll(this.activeDoorProxies);
        baseOwned.addAll(this.activeSockets);
        baseOwned.add(this.worldPosition);
        baseOwned.add(this.worldPosition.above());

        Set<BlockPos> outwardIoCells = new HashSet<>(blueprint.ioPorts().size() * 2);
        for (PlatformBlueprint.IoPort port : blueprint.ioPorts()) {
            outwardIoCells.add(PlatformBlueprint.toWorldPos(
                    padCenter, facing, port.localPos().relative(port.localOutwardFacing())
            ).immutable());
        }

        Map<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> desiredUpgradeProxies = new LinkedHashMap<>();
        for (int i = 0; i < this.upgradeSlots.size(); i++) {
            PlatformUpgradeSlotState slot = this.upgradeSlots.get(i);
            if (slot == null || !slot.isOperational() || slot.family() == null || slot.tier() == null) {
                continue;
            }
            PlatformUpgradeAnchorRegistry.UpgradeAnchor anchor = PlatformUpgradeAnchorRegistry.get(platformKey, slot.family());
            if (anchor == null) {
                continue;
            }
            String structKey = anchor.resolveModelKey(slot.family(), slot.tier());
            PlatformCollisionRegistry.UpgradeCollisionMap upgMap = PlatformCollisionRegistry.getUpgrade(structKey);
            for (PlatformCollisionRegistry.CollisionVoxel voxel : upgMap.voxels()) {
                BlockPos worldPos = PlatformBlueprint.toWorldPos(padCenter, facing, voxel.localPos()).immutable();
                if (!this.level.isInWorldBounds(worldPos)
                        || baseOwned.contains(worldPos)
                        || outwardIoCells.contains(worldPos)) {
                    continue;
                }
                desiredUpgradeProxies.putIfAbsent(worldPos, voxel.shape());
            }
        }

        List<BlockPos> toRemove = new ArrayList<>();
        for (BlockPos existing : this.activeUpgradeProxies) {
            if (!desiredUpgradeProxies.containsKey(existing) && !baseOwned.contains(existing)) {
                toRemove.add(existing);
            }
        }
        if (!toRemove.isEmpty()) {
            MultiblockLinkManager.unlinkAll(this.level, toRemove);
            Set<BlockPos> removeSet = new HashSet<>(toRemove);
            this.activeUpgradeProxies.removeIf(removeSet::contains);
            for (BlockPos pos : toRemove) {
                if (this.level.isInWorldBounds(pos) && this.level.getBlockState(pos).getBlock() instanceof PlatformProxyBlock) {
                    this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }

        if (!desiredUpgradeProxies.isEmpty()) {
            Set<BlockPos> currentSet = new HashSet<>(this.activeUpgradeProxies);
            BlockState proxyBase = GCBlocks.PLATFORM_PROXY.defaultBlockState();
            List<BlockPos> newlyAdded = new ArrayList<>();
            for (Map.Entry<BlockPos, dev.galacticraft.api.multiblock.BoundsShape> entry : desiredUpgradeProxies.entrySet()) {
                BlockPos pos = entry.getKey();
                if (currentSet.contains(pos) || baseOwned.contains(pos)) {
                    continue;
                }
                BlockState existingState = this.level.getBlockState(pos);
                if (!existingState.isAir() && !existingState.canBeReplaced() && !(existingState.getBlock() instanceof PlatformProxyBlock)) {
                    continue;
                }
                BlockPos localPos = PlatformBlueprint.toLocalPos(padCenter, facing, pos);
                int lightLvl = PlatformCollisionRegistry.getEffectiveLightLevel(
                        platformKey,
                        blueprint.ioPorts(),
                        this.installedCampusLabMask,
                        this.upgradeSlots,
                        localPos
                );
                BlockState proxyState = PlatformProxyBlock.withLight(
                        proxyBase.setValue(AbstractBoundsProxyBlock.SHAPE, entry.getValue()),
                        lightLvl
                );
                this.level.setBlock(pos, proxyState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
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

    /**
     * Synchronizes real Minecraft block light levels ({@link PlatformProxyBlock#LIGHT_LEVEL})
     * across all active platform, Campus Lab, and structural upgrade proxies so nocturnal platforms
     * and laboratory interiors are genuinely illuminated without phantom air light blocks (BUG-010).
     */
    private void syncPlatformProxyLights() {
        if (this.level == null || this.level.isClientSide || !this.formed || this.tearingDown) {
            return;
        }
        BlockPos padCenter = this.getPadCenterPos();
        if (padCenter == null || this.platformType == null || this.platformSize == null) {
            return;
        }
        Direction facing = this.getFacing();
        String platformKey = this.platformSize.modelKey(this.platformType);
        List<PlatformBlueprint.IoPort> ioPorts = this.getActiveBlueprint().ioPorts();
        this.applyLightsToProxyList(this.activeProxies, padCenter, facing, platformKey, ioPorts);
        this.applyLightsToProxyList(this.activeUpgradeProxies, padCenter, facing, platformKey, ioPorts);
        this.proxyLightsSynced = true;
    }

    @Override
    public boolean isPlatformFormed() {
        return this.formed && !this.tearingDown;
    }

    @Override
    public @NotNull String getPlatformModelKey() {
        return this.platformSize.modelKey(this.platformType);
    }

    @Override
    public @NotNull Direction getPlatformFacing() {
        return this.getFacing();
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
        int mask = PlatformLightingZone.DECK.bit();
        String key = this.getPlatformModelKey();
        if (PlatformCollisionRegistry.hasTowerLights(key, this.getActiveBlueprint().ioPorts())) {
            mask |= PlatformLightingZone.TOWER.bit();
        }
        if (this.platformType == PlatformType.VERTICAL && this.platformSize == PlatformSize.SIZE_11X11 && this.installedCampusLabMask != 0) {
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (lab.isActiveIn(this.installedCampusLabMask)) {
                    mask |= PlatformLightingZone.forCampusLab(lab).bit();
                }
            }
        }
        return mask;
    }

    private void refreshAutoNightDarkState() {
        if (this.level != null && !this.level.isClientSide) {
            this.lightingAutoNightDark = PlatformLightingZone.evaluateDarkForAutoNight(this.level);
        }
    }

    @Override
    public boolean toggleLightingZone(@NotNull PlatformLightingZone zone, @Nullable Player player) {
        this.lightingZoneMask = zone.toggleIn(this.lightingZoneMask);
        boolean enabled = zone.isEnabledIn(this.lightingZoneMask);
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, enabled);
        PlatformLightingHost.notifyZoneState(player, zone, enabled);
        return enabled;
    }

    @Override
    public void setLightingAll(boolean on, @Nullable Player player) {
        this.lightingZoneMask = on ? PlatformLightingZone.ALL_MASK : 0;
        if (on && this.lightingAutoNight) {
            this.lightingAutoNight = false;
        }
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, on);
        PlatformLightingHost.notifyAllState(player, on);
    }

    @Override
    public void setLightingAutoNight(boolean autoNight, @Nullable Player player) {
        this.lightingAutoNight = autoNight;
        this.refreshAutoNightDarkState();
        this.syncPlatformProxyLights();
        this.setChanged();
        this.sync();
        PlatformLightingHost.playSwitchFeedback(this.level, player != null ? player.blockPosition() : this.worldPosition, autoNight);
        PlatformLightingHost.notifyAutoNightState(player, autoNight);
    }

    private void applyLightsToProxyList(
            List<BlockPos> proxies,
            BlockPos padCenter,
            Direction facing,
            String platformKey,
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
            if (!(current.getBlock() instanceof PlatformProxyBlock)) {
                continue;
            }
            BlockPos localPos = PlatformBlueprint.toLocalPos(padCenter, facing, pos);
            int targetLight = PlatformCollisionRegistry.getEffectiveLightLevel(
                    platformKey,
                    ioPorts,
                    this.installedCampusLabMask,
                    this.upgradeSlots,
                    localPos,
                    this.getEffectiveLightingZoneMask()
            );
            if (current.getValue(PlatformProxyBlock.LIGHT_LEVEL) != targetLight) {
                this.level.setBlock(
                        pos,
                        PlatformProxyBlock.withLight(current, targetLight),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                );
            }
        }
    }

    @Override
    public InteractionResult onProxyUse(Level level, BlockPos proxyPos, Player player, BlockHitResult hit) {
        if (!this.formed || this.tearingDown) {
            return InteractionResult.PASS;
        }
        BlockPos padCenter = this.getPadCenterPos();
        if (padCenter == null) {
            return InteractionResult.PASS;
        }
        if (this.platformType == PlatformType.VERTICAL && this.platformSize == PlatformSize.SIZE_11X11 && this.installedCampusLabMask != 0) {
            PlatformCollisionRegistry.CampusLabDoorSpec door = PlatformCollisionRegistry.resolveCampusLabDoorButton(
                    this.getFacing(),
                    padCenter,
                    proxyPos,
                    this.installedCampusLabMask
            );
            if (door != null) {
                if (level.isClientSide) {
                    return InteractionResult.SUCCESS;
                }
                this.toggleCleanroomDoor(player);
                return InteractionResult.CONSUME;
            }
        }
        String platformKey = this.getPlatformModelKey();
        List<PlatformBlueprint.IoPort> ioPorts = this.getActiveBlueprint().ioPorts();
        dev.galacticraft.mod.content.block.platform.PlatformLightingZone switchZone = PlatformCollisionRegistry.resolveLightSwitch(
                platformKey,
                ioPorts,
                this.getFacing(),
                padCenter,
                proxyPos,
                this.installedCampusLabMask
        );
        if (switchZone != null) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            this.toggleLightingZone(switchZone, player);
            return InteractionResult.CONSUME;
        }
        if (PlatformCollisionRegistry.isLightingPanel(platformKey, ioPorts, this.getFacing(), padCenter, proxyPos)) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) {
                boolean anyOn = (this.lightingZoneMask & this.getAvailableLightingZoneMask()) != 0;
                this.setLightingAll(!anyOn, player);
            } else if (player instanceof ServerPlayer serverPlayer) {
                this.refreshAutoNightDarkState();
                PlatformLightingHost.openBreakerPanel(serverPlayer, this.worldPosition, this);
            }
            return InteractionResult.CONSUME;
        }
        if (this.platformType == PlatformType.VERTICAL && this.platformSize == PlatformSize.SIZE_11X11 && this.installedCampusLabMask != 0) {
            dev.galacticraft.mod.content.block.platform.CampusLabWorkbenchType workbench = PlatformCollisionRegistry.resolveCampusLabWorkbench(
                    this.getFacing(),
                    padCenter,
                    proxyPos,
                    this.installedCampusLabMask
            );
            if (workbench != null) {
                if (level.isClientSide) {
                    return InteractionResult.SUCCESS;
                }
                level.playSound(null, proxyPos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.7F, 1.1F);
                player.displayClientMessage(
                        Component.translatable(
                                "ui.galacticraft.campus_lab.workbench_preview",
                                Component.translatable(workbench.lab().translationKey()),
                                Component.translatable(workbench.translationKey())
                        ),
                        true
                );
                return InteractionResult.CONSUME;
            }
        }
        PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(this.platformType, this.platformSize);
        if (track == null || track.stopCount() <= 1) {
            return InteractionResult.PASS;
        }
        net.minecraft.world.phys.AABB elevatorInteractZone = track.worldFootprintAabb(
                padCenter,
                this.getFacing(),
                padCenter.getY() - 1.0D,
                padCenter.getY() + track.maxFloorTopY() + 5.0D
        ).inflate(2.5D, 0.5D, 2.5D);
        net.minecraft.world.phys.Vec3 proxyCenter = net.minecraft.world.phys.Vec3.atCenterOf(proxyPos);
        if (!elevatorInteractZone.contains(proxyCenter) && !player.getBoundingBox().intersects(elevatorInteractZone)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            this.ensureElevatorInitialized(track);
            int playerStop = this.resolveNearestEffectiveStopIndex(track, player.getY() - padCenter.getY());
            // Hybrid UX: Shift+Right-Click when elevator is away immediately calls it to player's current floor
            if (player.isShiftKeyDown() && playerStop != this.elevatorTargetStopIndex) {
                this.commandElevatorFloor(playerStop);
                level.playSound(null, proxyPos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.7F, 1.15F);
                Component floorName = playerStop == PlatformCollisionRegistry.CAPSULE_ACCESS_STOP_INDEX
                        ? Component.translatable("ui.galacticraft.elevator.floor.capsule_access")
                        : Component.translatable("ui.galacticraft.elevator.floor." + track.getStop(playerStop).id());
                player.displayClientMessage(
                        Component.translatable("ui.galacticraft.elevator.calling", floorName),
                        true
                );
                return InteractionResult.CONSUME;
            }
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(
                    serverPlayer,
                    new dev.galacticraft.mod.network.s2c.OpenElevatorSelectorPayload(
                            this.worldPosition,
                            this.platformSize.modelKey(this.platformType),
                            this.elevatorCurrentStopIndex,
                            this.elevatorTargetStopIndex,
                            playerStop,
                            this.hasActiveCrewBridgeTarget(),
                            this.crewBridgeTargetLocalY
                    )
            );
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public @Nullable Storage<ItemVariant> getProxyItemStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null && port.portType() == PlatformIoPortType.CARGO) {
            return this.rocketCargoStorage;
        }
        PlatformCollisionRegistry.ResolvedCampusLabIoPort labPort = this.resolveActiveCampusLabIoPort(proxyPos);
        if (labPort != null && "item".equals(labPort.spec().portType())) {
            return this.campusLabBuffers[labPort.lab().index()].itemStorage();
        }
        return null;
    }

    @Override
    public @Nullable Storage<FluidVariant> getProxyFluidStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null) {
            return switch (port.portType()) {
                case WATER -> this.getWaterDelugeStorage();
                case PROPELLANT -> this.getPlatformPropellantFluidStorage();
                default -> null;
            };
        }
        PlatformCollisionRegistry.ResolvedCampusLabIoPort labPort = this.resolveActiveCampusLabIoPort(proxyPos);
        if (labPort != null && "fluid".equals(labPort.spec().portType())) {
            return this.campusLabBuffers[labPort.lab().index()].fluidStorage();
        }
        return null;
    }

    @Override
    public @Nullable EnergyStorage getProxyEnergyStorage(BlockPos proxyPos, @Nullable Direction side) {
        PlatformBlueprint.IoPort port = this.getIoPortAt(proxyPos);
        if (port != null && port.portType() == PlatformIoPortType.ENERGY) {
            return this.getPlatformOrRocketEnergyStorage();
        }
        PlatformCollisionRegistry.ResolvedCampusLabIoPort labPort = this.resolveActiveCampusLabIoPort(proxyPos);
        if (labPort != null && "energy".equals(labPort.spec().portType())) {
            return this.campusLabBuffers[labPort.lab().index()].energyStorage();
        }
        return null;
    }

    private @Nullable PlatformCollisionRegistry.ResolvedCampusLabIoPort resolveActiveCampusLabIoPort(@Nullable BlockPos proxyPos) {
        if (!this.formed
                || proxyPos == null
                || this.platformType != PlatformType.VERTICAL
                || this.platformSize != PlatformSize.SIZE_11X11
                || this.installedCampusLabMask == 0) {
            return null;
        }
        return PlatformCollisionRegistry.resolveCampusLabIoPort(
                this.getFacing(),
                this.getPadCenterPos(),
                proxyPos,
                this.installedCampusLabMask
        );
    }

    @Override
    public ItemStack getProxyCloneItemStack(LevelReader level, BlockPos proxyPos) {
        BlockState saved = this.savedBlocks.get(proxyPos.asLong());
        if (saved != null && !saved.isAir()) {
            return new ItemStack(saved.getBlock());
        }
        return new ItemStack(GCBlocks.HANGAR_TERMINAL);
    }

    @Override
    public boolean isDefenseActive() {
        return this.formed && !this.isRemoved();
    }

    @Override
    public @Nullable net.minecraft.world.phys.shapes.VoxelShape resolveProxyVoxelShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos proxyPos) {
        if (!this.formed) {
            return null;
        }
        dev.galacticraft.api.multiblock.BoundsShape fallback = state.getValue(dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock.SHAPE);
        if (fallback == dev.galacticraft.api.multiblock.BoundsShape.ELEVATOR_FLOOR) {
            PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(this.platformType, this.platformSize);
            BlockPos padCenter = this.getPadCenterPos();
            if (track != null && padCenter != null) {
                this.ensureElevatorInitialized(track);
                BlockPos local = PlatformBlueprint.toLocalPos(padCenter, this.getFacing(), proxyPos);
                int minLx = net.minecraft.util.Mth.floor(track.originX() + track.minFootprintX() + 0.55);
                int maxLx = net.minecraft.util.Mth.floor(track.originX() + track.maxFootprintX() + 0.45);
                int minLz = net.minecraft.util.Mth.floor(track.originZ() + track.minFootprintZ() + 0.55);
                int maxLz = net.minecraft.util.Mth.floor(track.originZ() + track.maxFootprintZ() + 0.45);
                int elevBlockY = net.minecraft.util.Mth.floor(this.elevatorCurrentLocalY - 1.0E-4D);
                boolean inElevatorShaft = local.getX() >= minLx && local.getX() <= maxLx
                        && local.getZ() >= minLz && local.getZ() <= maxLz
                        && Math.abs(local.getY() - elevBlockY) <= 1;
                if (inElevatorShaft) {
                    return PlatformCollisionRegistry.buildElevatorFloorShape(this.elevatorCurrentLocalY, local.getY());
                }
                PlatformCollisionRegistry.CrewBridgeSpec bridgeSpec = PlatformCollisionRegistry.getCrewBridgeSpec(
                        this.platformType,
                        this.platformSize
                );
                if (bridgeSpec != null) {
                    this.ensureCrewBridgeInitialized(bridgeSpec);
                    return PlatformCollisionRegistry.buildElevatorFloorShape(this.crewBridgeCurrentLocalY, local.getY());
                }
                return PlatformCollisionRegistry.buildElevatorFloorShape(this.elevatorCurrentLocalY, local.getY());
            }
            return null;
        }
        net.minecraft.world.phys.shapes.VoxelShape baseShape;
        if (this.platformType == PlatformType.VERTICAL && this.platformSize == PlatformSize.SIZE_11X11 && this.installedCampusLabMask != 0) {
            baseShape = PlatformCollisionRegistry.getCombinedVertical11x11Shape(
                    this.getFacing(),
                    this.getPadCenterPos(),
                    proxyPos,
                    this.installedCampusLabMask,
                    this.cleanroomDoorOpen
            );
        } else {
            baseShape = PlatformCollisionRegistry.getExactVoxelShape(
                    this.platformType,
                    this.platformSize,
                    this.getFacing(),
                    this.getPadCenterPos(),
                    proxyPos
            );
        }
        if (this.installedUpgradeMask != 0) {
            return PlatformCollisionRegistry.unionOperationalUpgradeShapes(
                    this.platformSize.modelKey(this.platformType),
                    this.upgradeSlots,
                    this.getFacing(),
                    this.getPadCenterPos(),
                    proxyPos,
                    baseShape
            );
        }
        return baseShape;
    }

    @Override
    public boolean isPartOfStructure(BlockPos pos) {
        return this.formed && (pos.equals(this.worldPosition)
                || this.activeProxies.contains(pos)
                || this.activeUpgradeProxies.contains(pos)
                || this.activeDoorProxies.contains(pos)
                || this.activeSockets.contains(pos)
                || this.savedBlocks.containsKey(pos.asLong()));
    }

    // --- ExtendedScreenHandlerFactory ---

    @Override
    public HangarTerminalOpeningData getScreenOpeningData(ServerPlayer player) {
        return new HangarTerminalOpeningData(this.worldPosition);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(GCBlocks.HANGAR_TERMINAL.getDescriptionId());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new HangarTerminalMenu(syncId, playerInventory, this);
    }

    // --- Persistence & Sync ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(TAG_PLATFORM_TYPE, this.platformType.getSerializedName());
        tag.putString(TAG_PLATFORM_SIZE, this.platformSize.getSerializedName());
        tag.putBoolean(TAG_PREVIEW_ENABLED, this.previewEnabled);
        tag.putBoolean(TAG_AXIS_GUIDE_ENABLED, this.axisGuideEnabled);
        tag.putInt(TAG_PREVIEW_LAYER_Y, this.previewLayerY);
        tag.putBoolean(TAG_FORMED, this.formed);
        tag.putInt(TAG_ELEVATOR_CURRENT_STOP, this.elevatorCurrentStopIndex);
        tag.putInt(TAG_ELEVATOR_TARGET_STOP, this.elevatorTargetStopIndex);
        tag.putDouble(TAG_ELEVATOR_LOCAL_Y, this.elevatorCurrentLocalY);
        tag.putDouble(TAG_BRIDGE_LOCAL_Y, this.crewBridgeCurrentLocalY);
        tag.putDouble(TAG_BRIDGE_TARGET_Y, this.crewBridgeTargetLocalY);
        tag.putDouble(TAG_BRIDGE_EXTENSION, this.crewBridgeCurrentExtension);
        tag.putDouble(TAG_BRIDGE_TARGET_EXT, this.crewBridgeTargetExtension);
        tag.putBoolean(TAG_BRIDGE_ACTIVE, this.crewBridgeActive);
        tag.putLong(TAG_PAD_CENTER_OFFSET, this.padCenterOffset.asLong());
        tag.putInt(TAG_DETECTED_PAD_SPAN, this.detectedPadSpan);
        tag.putInt(TAG_INSTALLED_UPGRADE_MASK, this.installedUpgradeMask);
        tag.putInt(TAG_INSTALLED_CAMPUS_LAB_MASK, this.installedCampusLabMask);
        ListTag labSlotList = new ListTag();
        for (var labSlot : this.campusLabSlots) {
            labSlotList.add(labSlot.save());
        }
        tag.put(TAG_CAMPUS_LAB_SLOTS, labSlotList);
        ListTag labBufList = new ListTag();
        for (var labBuf : this.campusLabBuffers) {
            labBufList.add(labBuf.save(registries));
        }
        tag.put(TAG_CAMPUS_LAB_BUFFERS, labBufList);
        if (this.cleanroomDoorOpen) {
            tag.putBoolean(TAG_CLEANROOM_DOOR_OPEN, true);
        }
        tag.putInt(TAG_LIGHTING_ZONE_MASK, this.lightingZoneMask);
        if (this.lightingAutoNight) {
            tag.putBoolean(TAG_LIGHTING_AUTO_NIGHT, true);
        }
        tag.putBoolean(TAG_LIGHTING_AUTO_NIGHT_DARK, this.lightingAutoNightDark);

        if (!this.savedBlocks.isEmpty()) {
            ListTag savedList = new ListTag();
            for (Map.Entry<Long, BlockState> entry : this.savedBlocks.entrySet()) {
                CompoundTag entryTag = new CompoundTag();
                entryTag.putLong(TAG_ENTRY_POS, entry.getKey());
                entryTag.put(TAG_ENTRY_STATE, NbtUtils.writeBlockState(entry.getValue()));
                savedList.add(entryTag);
            }
            tag.put(TAG_SAVED_BLOCKS, savedList);
        }

        if (!this.activeProxies.isEmpty()) {
            long[] packed = new long[this.activeProxies.size()];
            for (int i = 0; i < this.activeProxies.size(); i++) {
                packed[i] = this.activeProxies.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_PROXIES, packed);
        }

        if (!this.activeUpgradeProxies.isEmpty()) {
            long[] packedUpgrade = new long[this.activeUpgradeProxies.size()];
            for (int i = 0; i < this.activeUpgradeProxies.size(); i++) {
                packedUpgrade[i] = this.activeUpgradeProxies.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_UPGRADE_PROXIES, packedUpgrade);
        }

        if (!this.activeDoorProxies.isEmpty()) {
            long[] packedDoor = new long[this.activeDoorProxies.size()];
            for (int i = 0; i < this.activeDoorProxies.size(); i++) {
                packedDoor[i] = this.activeDoorProxies.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_DOOR_PROXIES, packedDoor);
        }

        if (!this.activeSockets.isEmpty()) {
            long[] packedSockets = new long[this.activeSockets.size()];
            for (int i = 0; i < this.activeSockets.size(); i++) {
                packedSockets[i] = this.activeSockets.get(i).asLong();
            }
            tag.putLongArray(TAG_ACTIVE_SOCKETS, packedSockets);
        }

        if (!this.upgradeSlots.isEmpty()) {
            ListTag slotList = new ListTag();
            for (PlatformUpgradeSlotState slot : this.upgradeSlots) {
                slotList.add(slot.save());
            }
            tag.put(TAG_UPGRADE_SLOTS, slotList);
        }

        if (this.waterDelugeDroplets > 0L) {
            tag.putLong(TAG_WATER_DELUGE, this.waterDelugeDroplets);
        }
        if (this.platformEnergy > 0L) {
            tag.putLong(TAG_PLATFORM_ENERGY, this.platformEnergy);
        }
        tag.putInt(TAG_SAVE_SCHEMA_VERSION, this.saveSchemaVersion);

        NonNullList<ItemStack> slotItems = NonNullList.withSize(ROCKET_SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < ROCKET_SLOT_COUNT; i++) {
            slotItems.set(i, this.rocketSlots.getItem(i));
        }
        CompoundTag slotsTag = new CompoundTag();
        ContainerHelper.saveAllItems(slotsTag, slotItems, registries);
        tag.put(TAG_ROCKET_SLOTS, slotsTag);

        tag.putBoolean(TAG_ROCKET_ASSEMBLED, this.rocketAssembled);
        if (!this.assembledRocketParts.isEmpty()) {
            long[] packedParts = new long[this.assembledRocketParts.size()];
            for (int i = 0; i < this.assembledRocketParts.size(); i++) {
                packedParts[i] = this.assembledRocketParts.get(i).asLong();
            }
            tag.putLongArray(TAG_ASSEMBLED_ROCKET_PARTS, packedParts);
        }
        tag.putLong(TAG_ROCKET_FUEL, this.rocketFuelDroplets);
        if (!this.rocketFuelVariant.isBlank()) {
            tag.putString(TAG_ROCKET_FUEL_FLUID, BuiltInRegistries.FLUID.getKey(this.rocketFuelVariant.getFluid()).toString());
        }
        tag.putLong(TAG_ROCKET_ENERGY, this.rocketEnergy);
        tag.putLong(TAG_ROCKET_OXYGEN, this.rocketOxygenDroplets);
        CompoundTag cargoTag = new CompoundTag();
        ContainerHelper.saveAllItems(cargoTag, this.copyRocketCargoStacks(), registries);
        tag.put(TAG_ROCKET_CARGO, cargoTag);
        tag.putString(TAG_SELECTED_SYMMETRY, this.selectedSymmetry.getSerializedName());
        tag.putString(TAG_SELECTED_CROSSFEED, this.selectedCrossfeed.getSerializedName());

        if (!this.assemblyGraph.isEmpty()) {
            RocketAssemblyGraph.CODEC.encodeStart(NbtOps.INSTANCE, this.assemblyGraph)
                    .result()
                    .ifPresent(encoded -> tag.put(TAG_ASSEMBLY_GRAPH, encoded));
        }
        if (!this.stageFuelDroplets.isEmpty()) {
            ListTag stageFuelList = new ListTag();
            for (Map.Entry<Integer, Long> entry : this.stageFuelDroplets.entrySet()) {
                CompoundTag st = new CompoundTag();
                st.putInt("Stage", entry.getKey());
                st.putLong("Amount", entry.getValue());
                FluidVariant fv = this.stageFuelVariants.get(entry.getKey());
                if (fv != null && !fv.isBlank()) {
                    st.putString("Fluid", BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString());
                }
                stageFuelList.add(st);
            }
            tag.put(TAG_STAGE_FUELS, stageFuelList);
        }
        if (!this.boosterFuelDroplets.isEmpty()) {
            ListTag boosterFuelList = new ListTag();
            for (Map.Entry<String, Long> entry : this.boosterFuelDroplets.entrySet()) {
                CompoundTag bt = new CompoundTag();
                bt.putString("Group", entry.getKey());
                bt.putLong("Amount", entry.getValue());
                FluidVariant fv = this.boosterFuelVariants.get(entry.getKey());
                if (fv != null && !fv.isBlank()) {
                    bt.putString("Fluid", BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString());
                }
                boosterFuelList.add(bt);
            }
            tag.put(TAG_BOOSTER_FUELS, boosterFuelList);
        }
        if (!this.stageOxidizerDroplets.isEmpty()) {
            ListTag stageOxList = new ListTag();
            for (Map.Entry<Integer, Long> entry : this.stageOxidizerDroplets.entrySet()) {
                CompoundTag st = new CompoundTag();
                st.putInt("Stage", entry.getKey());
                st.putLong("Amount", entry.getValue());
                FluidVariant fv = this.stageOxidizerVariants.get(entry.getKey());
                if (fv != null && !fv.isBlank()) {
                    st.putString("Fluid", BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString());
                }
                stageOxList.add(st);
            }
            tag.put(TAG_STAGE_OXIDIZERS, stageOxList);
        }
        if (!this.boosterOxidizerDroplets.isEmpty()) {
            ListTag boosterOxList = new ListTag();
            for (Map.Entry<String, Long> entry : this.boosterOxidizerDroplets.entrySet()) {
                CompoundTag bt = new CompoundTag();
                bt.putString("Group", entry.getKey());
                bt.putLong("Amount", entry.getValue());
                FluidVariant fv = this.boosterOxidizerVariants.get(entry.getKey());
                if (fv != null && !fv.isBlank()) {
                    bt.putString("Fluid", BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString());
                }
                boosterOxList.add(bt);
            }
            tag.put(TAG_BOOSTER_OXIDIZERS, boosterOxList);
        }
        if (!this.pendingAssemblySteps.isEmpty()) {
            ListTag pendingList = new ListTag();
            for (PendingAssemblyStep step : this.pendingAssemblySteps) {
                CompoundTag pt = new CompoundTag();
                pt.putLong("Pos", step.worldPos().asLong());
                pt.putString("Facing", step.facing().getSerializedName());
                pt.put("Item", step.partStack().save(registries));
                pt.putInt("Duration", step.durationTicks());
                if (Math.abs(step.visualOffsetX()) > 1.0e-4F) {
                    pt.putFloat("VisOffX", step.visualOffsetX());
                }
                if (Math.abs(step.visualOffsetZ()) > 1.0e-4F) {
                    pt.putFloat("VisOffZ", step.visualOffsetZ());
                }
                if (step.horizontal()) {
                    pt.putBoolean("Horizontal", true);
                }
                pendingList.add(pt);
            }
            tag.put(TAG_PENDING_ASSEMBLY, pendingList);
        }
        tag.putInt(TAG_ASSEMBLY_STEP_ELAPSED, this.assemblyStepElapsedTicks);
        tag.putInt(TAG_ASSEMBLY_TOTAL_ELAPSED, this.assemblyTotalElapsedTicks);
        tag.putInt(TAG_ASSEMBLY_TOTAL_DURATION, this.assemblyTotalDurationTicks);
        tag.putInt(TAG_ASSEMBLY_COMPLETED_STEPS, this.assemblyCompletedSteps);
        tag.putInt(TAG_ASSEMBLY_TOTAL_STEPS, this.assemblyTotalSteps);
        if (!this.padName.isEmpty()) {
            tag.putString(TAG_PAD_NAME, this.padName);
        }
        if (this.padFrequency > dev.galacticraft.mod.world.data.LaunchFrequencySavedData.UNSET_FREQUENCY) {
            tag.putInt(TAG_PAD_FREQUENCY, this.padFrequency);
        }
        tag.putString(TAG_LAUNCH_PHASE, this.launchPhase.name());
        tag.putInt(TAG_LAUNCH_COUNTDOWN_TICKS, this.launchCountdownTicks);
        if (this.delugeActiveForCurrentLaunch) {
            tag.putBoolean(TAG_DELUGE_ACTIVE, true);
        }
        if (this.targetFuelStageIndex >= 0) {
            tag.putInt(TAG_TARGET_FUEL_STAGE, this.targetFuelStageIndex);
        }
        if (this.subcooling2KEnabled) {
            tag.putBoolean(TAG_SUBCOOLING_2K, true);
        }
        if (!this.telemetryForecastSummary.isEmpty()) {
            tag.putString(TAG_TELEMETRY_FORECAST, this.telemetryForecastSummary);
        }
        if (this.telemetryForecastCategory > 0) {
            tag.putInt(TAG_TELEMETRY_FORECAST_CAT, this.telemetryForecastCategory);
        }
        if (this.defenseInterceptCount > 0) {
            tag.putInt(TAG_DEFENSE_INTERCEPT_COUNT, this.defenseInterceptCount);
        }
        if (!this.lastLaunchAbortReason.isEmpty()) {
            tag.putString(TAG_LAST_ABORT_REASON, this.lastLaunchAbortReason);
        }
        if (this.autonomousLaunchPending) {
            tag.putBoolean(TAG_AUTONOMOUS_LAUNCH_PENDING, true);
            tag.putInt(TAG_AUTONOMOUS_ORIGIN_FREQ, this.autonomousOriginFrequency);
            tag.putInt(TAG_AUTONOMOUS_DEST_FREQ, this.autonomousDestinationFrequency);
            if (this.autonomousOriginControllerPos != null) {
                tag.putLong(TAG_AUTONOMOUS_CONTROLLER_POS, this.autonomousOriginControllerPos.asLong());
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.platformType = PlatformType.byName(tag.getString(TAG_PLATFORM_TYPE), PlatformType.VERTICAL);
        this.platformSize = PlatformSize.clampForType(
                this.platformType,
                PlatformSize.byName(tag.getString(TAG_PLATFORM_SIZE), PlatformSize.SIZE_1X1)
        );
        this.previewEnabled = !tag.contains(TAG_PREVIEW_ENABLED) || tag.getBoolean(TAG_PREVIEW_ENABLED);
        this.axisGuideEnabled = !tag.contains(TAG_AXIS_GUIDE_ENABLED) || tag.getBoolean(TAG_AXIS_GUIDE_ENABLED);
        this.previewLayerY = tag.contains(TAG_PREVIEW_LAYER_Y) ? tag.getInt(TAG_PREVIEW_LAYER_Y) : -1;
        this.clampPreviewLayerY();
        this.formed = tag.getBoolean(TAG_FORMED);
        if (tag.contains(TAG_ELEVATOR_CURRENT_STOP, Tag.TAG_INT)) {
            this.elevatorCurrentStopIndex = tag.getInt(TAG_ELEVATOR_CURRENT_STOP);
            this.elevatorTargetStopIndex = tag.getInt(TAG_ELEVATOR_TARGET_STOP);
            double syncedY = tag.getDouble(TAG_ELEVATOR_LOCAL_Y);
            if (Double.isFinite(syncedY) && syncedY >= 0.5D) {
                if (!this.elevatorInitialized || Math.abs(this.elevatorCurrentLocalY - syncedY) > 0.65D) {
                    this.elevatorPrevLocalY = syncedY;
                }
                this.elevatorCurrentLocalY = syncedY;
                this.elevatorInitialized = true;
            }
        }
        if (tag.contains(TAG_BRIDGE_LOCAL_Y, Tag.TAG_DOUBLE)) {
            double syncedBridgeY = tag.getDouble(TAG_BRIDGE_LOCAL_Y);
            double syncedTargetY = tag.getDouble(TAG_BRIDGE_TARGET_Y);
            double syncedExt = tag.getDouble(TAG_BRIDGE_EXTENSION);
            double syncedTargetExt = tag.getDouble(TAG_BRIDGE_TARGET_EXT);
            this.crewBridgeActive = tag.getBoolean(TAG_BRIDGE_ACTIVE);
            if (Double.isFinite(syncedBridgeY) && syncedBridgeY >= 0.5D) {
                if (!this.crewBridgeInitialized || Math.abs(this.crewBridgeCurrentLocalY - syncedBridgeY) > 0.65D) {
                    this.crewBridgePrevLocalY = syncedBridgeY;
                }
                this.crewBridgeCurrentLocalY = syncedBridgeY;
                this.crewBridgeTargetLocalY = Double.isFinite(syncedTargetY) && syncedTargetY >= 0.5D ? syncedTargetY : syncedBridgeY;
                if (!this.crewBridgeInitialized || Math.abs(this.crewBridgeCurrentExtension - syncedExt) > 0.65D) {
                    this.crewBridgePrevExtension = Math.max(0.0D, syncedExt);
                }
                this.crewBridgeCurrentExtension = Double.isFinite(syncedExt) ? Math.max(0.0D, syncedExt) : 0.0D;
                this.crewBridgeTargetExtension = Double.isFinite(syncedTargetExt) ? Math.max(0.0D, syncedTargetExt) : 0.0D;
                this.crewBridgeInitialized = true;
            }
        }
        if (tag.contains(TAG_PAD_CENTER_OFFSET, Tag.TAG_LONG)) {
            this.padCenterOffset = BlockPos.of(tag.getLong(TAG_PAD_CENTER_OFFSET));
        } else {
            this.padCenterOffset = computeDefaultPadCenterOffset(this.getFacing(), this.platformType, this.platformSize);
        }
        this.detectedPadSpan = tag.getInt(TAG_DETECTED_PAD_SPAN);
        this.installedUpgradeMask = tag.getInt(TAG_INSTALLED_UPGRADE_MASK);
        this.installedCampusLabMask = tag.contains(TAG_INSTALLED_CAMPUS_LAB_MASK, Tag.TAG_INT)
                ? (tag.getInt(TAG_INSTALLED_CAMPUS_LAB_MASK) & dev.galacticraft.mod.content.block.platform.CampusLabType.ALL_MASK)
                : 0;
        if (tag.contains(TAG_CAMPUS_LAB_SLOTS, Tag.TAG_LIST)) {
            ListTag labSlotList = tag.getList(TAG_CAMPUS_LAB_SLOTS, Tag.TAG_COMPOUND);
            for (int i = 0; i < this.campusLabSlots.length; i++) {
                if (i < labSlotList.size()) {
                    this.campusLabSlots[i].load(labSlotList.getCompound(i));
                } else {
                    this.campusLabSlots[i].clear();
                }
            }
        } else {
            for (dev.galacticraft.mod.content.block.platform.CampusLabType lab : dev.galacticraft.mod.content.block.platform.CampusLabType.values()) {
                if (lab.isActiveIn(this.installedCampusLabMask)) {
                    this.campusLabSlots[lab.index()].setInstalled();
                } else {
                    this.campusLabSlots[lab.index()].clear();
                }
            }
        }
        if (tag.contains(TAG_CAMPUS_LAB_BUFFERS, Tag.TAG_LIST)) {
            ListTag labBufList = tag.getList(TAG_CAMPUS_LAB_BUFFERS, Tag.TAG_COMPOUND);
            for (int i = 0; i < this.campusLabBuffers.length; i++) {
                if (i < labBufList.size()) {
                    this.campusLabBuffers[i].load(labBufList.getCompound(i), registries);
                } else {
                    this.campusLabBuffers[i].clear();
                }
            }
        } else {
            for (var labBuf : this.campusLabBuffers) {
                labBuf.clear();
            }
        }
        this.cleanroomDoorOpen = tag.getBoolean(TAG_CLEANROOM_DOOR_OPEN);
        this.lightingZoneMask = tag.contains(TAG_LIGHTING_ZONE_MASK, Tag.TAG_INT)
                ? (tag.getInt(TAG_LIGHTING_ZONE_MASK) & dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK)
                : dev.galacticraft.mod.content.block.platform.PlatformLightingZone.ALL_MASK;
        this.lightingAutoNight = tag.getBoolean(TAG_LIGHTING_AUTO_NIGHT);
        this.lightingAutoNightDark = !tag.contains(TAG_LIGHTING_AUTO_NIGHT_DARK, Tag.TAG_BYTE) || tag.getBoolean(TAG_LIGHTING_AUTO_NIGHT_DARK);
        if (!this.cleanroomDoorInitialized) {
            this.cleanroomDoorOpenProgress = this.cleanroomDoorOpen ? 1.0F : 0.0F;
            this.cleanroomDoorPrevOpen = this.cleanroomDoorOpenProgress;
            this.cleanroomDoorInitialized = true;
        }

        this.savedBlocks.clear();
        if (tag.contains(TAG_SAVED_BLOCKS, Tag.TAG_LIST)) {
            HolderGetter<Block> blockLookup = registries.lookup(Registries.BLOCK)
                    .<HolderGetter<Block>>map(lookup -> lookup)
                    .orElseGet(BuiltInRegistries.BLOCK::asLookup);
            ListTag savedList = tag.getList(TAG_SAVED_BLOCKS, Tag.TAG_COMPOUND);
            for (int i = 0; i < savedList.size(); i++) {
                CompoundTag entryTag = savedList.getCompound(i);
                if (entryTag.contains(TAG_ENTRY_POS, Tag.TAG_LONG) && entryTag.contains(TAG_ENTRY_STATE, Tag.TAG_COMPOUND)) {
                    long packedPos = entryTag.getLong(TAG_ENTRY_POS);
                    BlockState state = NbtUtils.readBlockState(blockLookup, entryTag.getCompound(TAG_ENTRY_STATE));
                    if (!state.isAir()) {
                        this.savedBlocks.put(packedPos, state);
                    }
                }
            }
        }

        this.activeProxies.clear();
        if (tag.contains(TAG_ACTIVE_PROXIES, Tag.TAG_LONG_ARRAY)) {
            for (long packedPos : tag.getLongArray(TAG_ACTIVE_PROXIES)) {
                this.activeProxies.add(BlockPos.of(packedPos));
            }
        }

        this.activeUpgradeProxies.clear();
        if (tag.contains(TAG_ACTIVE_UPGRADE_PROXIES, Tag.TAG_LONG_ARRAY)) {
            for (long packedPos : tag.getLongArray(TAG_ACTIVE_UPGRADE_PROXIES)) {
                this.activeUpgradeProxies.add(BlockPos.of(packedPos));
            }
        }

        this.activeDoorProxies.clear();
        if (tag.contains(TAG_ACTIVE_DOOR_PROXIES, Tag.TAG_LONG_ARRAY)) {
            for (long packedPos : tag.getLongArray(TAG_ACTIVE_DOOR_PROXIES)) {
                this.activeDoorProxies.add(BlockPos.of(packedPos));
            }
        }

        this.activeSockets.clear();
        if (tag.contains(TAG_ACTIVE_SOCKETS, Tag.TAG_LONG_ARRAY)) {
            for (long packedPos : tag.getLongArray(TAG_ACTIVE_SOCKETS)) {
                this.activeSockets.add(BlockPos.of(packedPos));
            }
        }

        this.upgradeSlots.clear();
        if (tag.contains(TAG_UPGRADE_SLOTS, Tag.TAG_LIST)) {
            ListTag slotList = tag.getList(TAG_UPGRADE_SLOTS, Tag.TAG_COMPOUND);
            for (int i = 0; i < slotList.size(); i++) {
                PlatformUpgradeSlotState slot = new PlatformUpgradeSlotState();
                slot.load(slotList.getCompound(i));
                this.upgradeSlots.add(slot);
            }
        }
        this.waterDelugeDroplets = Math.clamp(tag.getLong(TAG_WATER_DELUGE), 0L, this.getWaterDelugeCapacityDroplets());
        this.platformEnergy = Math.max(0L, tag.getLong(TAG_PLATFORM_ENERGY));
        this.saveSchemaVersion = tag.contains(TAG_SAVE_SCHEMA_VERSION, Tag.TAG_INT)
                ? tag.getInt(TAG_SAVE_SCHEMA_VERSION)
                : (this.formed && this.activeSockets.isEmpty() ? 1 : CURRENT_SAVE_SCHEMA_VERSION);
        this.recomputeInstalledUpgradeMask();

        this.rocketSlots.clearContent();
        if (tag.contains(TAG_ROCKET_SLOTS, Tag.TAG_COMPOUND)) {
            NonNullList<ItemStack> slotItems = NonNullList.withSize(ROCKET_SLOT_COUNT, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound(TAG_ROCKET_SLOTS), slotItems, registries);
            for (int i = 0; i < ROCKET_SLOT_COUNT; i++) {
                this.rocketSlots.setItem(i, slotItems.get(i));
            }
        }

        this.rocketAssembled = tag.getBoolean(TAG_ROCKET_ASSEMBLED);
        this.assembledRocketParts.clear();
        if (tag.contains(TAG_ASSEMBLED_ROCKET_PARTS, Tag.TAG_LONG_ARRAY)) {
            for (long packedPos : tag.getLongArray(TAG_ASSEMBLED_ROCKET_PARTS)) {
                this.assembledRocketParts.add(BlockPos.of(packedPos));
            }
        }
        this.rocketFuelDroplets = Math.max(0L, tag.getLong(TAG_ROCKET_FUEL));
        if (tag.contains(TAG_ROCKET_FUEL_FLUID, Tag.TAG_STRING)) {
            net.minecraft.resources.ResourceLocation fluidId = net.minecraft.resources.ResourceLocation.tryParse(tag.getString(TAG_ROCKET_FUEL_FLUID));
            if (fluidId != null && BuiltInRegistries.FLUID.containsKey(fluidId)) {
                net.minecraft.world.level.material.Fluid loaded = BuiltInRegistries.FLUID.get(fluidId);
                if (PropellantType.isRocketPropellantFluid(loaded)) {
                    this.rocketFuelVariant = FluidVariant.of(loaded);
                }
            }
        } else {
            this.rocketFuelVariant = FluidVariant.of(GCFluids.FUEL);
        }
        this.rocketEnergy = Math.max(0L, tag.getLong(TAG_ROCKET_ENERGY));
        this.rocketOxygenDroplets = Math.max(0L, tag.getLong(TAG_ROCKET_OXYGEN));
        NonNullList<ItemStack> loadedCargo = NonNullList.withSize(ROCKET_CARGO_SLOTS, ItemStack.EMPTY);
        if (tag.contains(TAG_ROCKET_CARGO, Tag.TAG_COMPOUND)) {
            ContainerHelper.loadAllItems(tag.getCompound(TAG_ROCKET_CARGO), loadedCargo, registries);
        }
        this.loadRocketCargoStacks(loadedCargo);

        if (tag.contains(TAG_SELECTED_SYMMETRY, Tag.TAG_STRING)) {
            String symName = tag.getString(TAG_SELECTED_SYMMETRY);
            RadialSymmetry parsedSym = RadialSymmetry.TWO;
            for (RadialSymmetry sym : RadialSymmetry.values()) {
                if (sym.getSerializedName().equals(symName)) {
                    parsedSym = sym;
                    break;
                }
            }
            this.selectedSymmetry = parsedSym;
        }
        if (tag.contains(TAG_SELECTED_CROSSFEED, Tag.TAG_STRING)) {
            String cfName = tag.getString(TAG_SELECTED_CROSSFEED);
            CrossfeedMode parsedCf = CrossfeedMode.ISOLATED;
            for (CrossfeedMode mode : CrossfeedMode.values()) {
                if (mode.getSerializedName().equals(cfName)) {
                    parsedCf = mode;
                    break;
                }
            }
            this.selectedCrossfeed = parsedCf;
        }
        if (tag.contains(TAG_ASSEMBLY_GRAPH)) {
            this.assemblyGraph = RocketAssemblyGraph.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_ASSEMBLY_GRAPH))
                    .result()
                    .orElse(RocketAssemblyGraph.EMPTY);
        } else {
            this.assemblyGraph = RocketAssemblyGraph.EMPTY;
        }

        this.stageFuelDroplets.clear();
        this.stageFuelVariants.clear();
        if (tag.contains(TAG_STAGE_FUELS, Tag.TAG_LIST)) {
            ListTag list = tag.getList(TAG_STAGE_FUELS, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag st = list.getCompound(i);
                int sIdx = st.getInt("Stage");
                long amt = Math.max(0L, st.getLong("Amount"));
                this.stageFuelDroplets.put(sIdx, amt);
                if (st.contains("Fluid", Tag.TAG_STRING)) {
                    ResourceLocation fid = ResourceLocation.tryParse(st.getString("Fluid"));
                    if (fid != null && BuiltInRegistries.FLUID.containsKey(fid)) {
                        this.stageFuelVariants.put(sIdx, FluidVariant.of(BuiltInRegistries.FLUID.get(fid)));
                    }
                }
            }
        }
        this.boosterFuelDroplets.clear();
        this.boosterFuelVariants.clear();
        if (tag.contains(TAG_BOOSTER_FUELS, Tag.TAG_LIST)) {
            ListTag list = tag.getList(TAG_BOOSTER_FUELS, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag bt = list.getCompound(i);
                String gid = bt.getString("Group");
                long amt = Math.max(0L, bt.getLong("Amount"));
                if (!gid.isBlank()) {
                    this.boosterFuelDroplets.put(gid, amt);
                    if (bt.contains("Fluid", Tag.TAG_STRING)) {
                        ResourceLocation fid = ResourceLocation.tryParse(bt.getString("Fluid"));
                        if (fid != null && BuiltInRegistries.FLUID.containsKey(fid)) {
                            this.boosterFuelVariants.put(gid, FluidVariant.of(BuiltInRegistries.FLUID.get(fid)));
                        }
                    }
                }
            }
        }
        this.stageOxidizerDroplets.clear();
        this.stageOxidizerVariants.clear();
        if (tag.contains(TAG_STAGE_OXIDIZERS, Tag.TAG_LIST)) {
            ListTag list = tag.getList(TAG_STAGE_OXIDIZERS, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag st = list.getCompound(i);
                int sIdx = st.getInt("Stage");
                long amt = Math.max(0L, st.getLong("Amount"));
                this.stageOxidizerDroplets.put(sIdx, amt);
                if (st.contains("Fluid", Tag.TAG_STRING)) {
                    ResourceLocation fid = ResourceLocation.tryParse(st.getString("Fluid"));
                    if (fid != null && BuiltInRegistries.FLUID.containsKey(fid)) {
                        this.stageOxidizerVariants.put(sIdx, FluidVariant.of(BuiltInRegistries.FLUID.get(fid)));
                    }
                }
            }
        }
        this.boosterOxidizerDroplets.clear();
        this.boosterOxidizerVariants.clear();
        if (tag.contains(TAG_BOOSTER_OXIDIZERS, Tag.TAG_LIST)) {
            ListTag list = tag.getList(TAG_BOOSTER_OXIDIZERS, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag bt = list.getCompound(i);
                String gid = bt.getString("Group");
                long amt = Math.max(0L, bt.getLong("Amount"));
                if (!gid.isBlank()) {
                    this.boosterOxidizerDroplets.put(gid, amt);
                    if (bt.contains("Fluid", Tag.TAG_STRING)) {
                        ResourceLocation fid = ResourceLocation.tryParse(bt.getString("Fluid"));
                        if (fid != null && BuiltInRegistries.FLUID.containsKey(fid)) {
                            this.boosterOxidizerVariants.put(gid, FluidVariant.of(BuiltInRegistries.FLUID.get(fid)));
                        }
                    }
                }
            }
        }
        this.pendingAssemblySteps.clear();
        if (tag.contains(TAG_PENDING_ASSEMBLY, Tag.TAG_LIST)) {
            ListTag pendingList = tag.getList(TAG_PENDING_ASSEMBLY, Tag.TAG_COMPOUND);
            for (int i = 0; i < pendingList.size(); i++) {
                CompoundTag pt = pendingList.getCompound(i);
                BlockPos pos = BlockPos.of(pt.getLong("Pos"));
                Direction dir = Direction.byName(pt.getString("Facing"));
                if (dir == null || !dir.getAxis().isHorizontal()) {
                    dir = Direction.NORTH;
                }
                ItemStack stack = ItemStack.parseOptional(registries, pt.getCompound("Item"));
                int duration = Math.max(1, pt.getInt("Duration"));
                float visOffX = pt.getFloat("VisOffX");
                float visOffZ = pt.getFloat("VisOffZ");
                boolean horizontal = pt.getBoolean("Horizontal");
                if (!stack.isEmpty()) {
                    this.pendingAssemblySteps.add(new PendingAssemblyStep(pos, dir, stack, duration, visOffX, visOffZ, horizontal));
                }
            }
        }
        this.assemblyStepElapsedTicks = Math.max(0, tag.getInt(TAG_ASSEMBLY_STEP_ELAPSED));
        this.assemblyTotalElapsedTicks = Math.max(0, tag.getInt(TAG_ASSEMBLY_TOTAL_ELAPSED));
        this.assemblyTotalDurationTicks = Math.max(0, tag.getInt(TAG_ASSEMBLY_TOTAL_DURATION));
        this.assemblyCompletedSteps = Math.max(0, tag.getInt(TAG_ASSEMBLY_COMPLETED_STEPS));
        this.assemblyTotalSteps = Math.max(0, tag.getInt(TAG_ASSEMBLY_TOTAL_STEPS));
        if (tag.contains(TAG_LAUNCH_PHASE, Tag.TAG_STRING)) {
            try {
                this.launchPhase = LaunchSequencePhase.valueOf(tag.getString(TAG_LAUNCH_PHASE));
            } catch (IllegalArgumentException ignored) {
                this.launchPhase = LaunchSequencePhase.IDLE;
            }
        } else {
            this.launchPhase = LaunchSequencePhase.IDLE;
        }
        this.padName = tag.contains(TAG_PAD_NAME, Tag.TAG_STRING)
                ? ModularPadHost.sanitizePadName(tag.getString(TAG_PAD_NAME))
                : "";
        this.padFrequency = dev.galacticraft.mod.world.data.LaunchFrequencySavedData.clampFrequency(tag.getInt(TAG_PAD_FREQUENCY));
        this.launchCountdownTicks = Math.max(0, tag.getInt(TAG_LAUNCH_COUNTDOWN_TICKS));
        this.delugeActiveForCurrentLaunch = tag.getBoolean(TAG_DELUGE_ACTIVE);
        this.targetFuelStageIndex = tag.contains(TAG_TARGET_FUEL_STAGE, Tag.TAG_INT)
                ? Math.max(-1, tag.getInt(TAG_TARGET_FUEL_STAGE))
                : -1;
        this.subcooling2KEnabled = tag.getBoolean(TAG_SUBCOOLING_2K);
        this.telemetryForecastSummary = tag.contains(TAG_TELEMETRY_FORECAST, Tag.TAG_STRING)
                ? tag.getString(TAG_TELEMETRY_FORECAST)
                : "";
        this.telemetryForecastCategory = Math.max(0, tag.getInt(TAG_TELEMETRY_FORECAST_CAT));
        this.defenseInterceptCount = Math.max(0, tag.getInt(TAG_DEFENSE_INTERCEPT_COUNT));
        this.lastLaunchAbortReason = tag.contains(TAG_LAST_ABORT_REASON, Tag.TAG_STRING)
                ? tag.getString(TAG_LAST_ABORT_REASON)
                : "";
        this.autonomousLaunchPending = tag.getBoolean(TAG_AUTONOMOUS_LAUNCH_PENDING);
        this.autonomousOriginFrequency = tag.getInt(TAG_AUTONOMOUS_ORIGIN_FREQ);
        this.autonomousDestinationFrequency = tag.getInt(TAG_AUTONOMOUS_DEST_FREQ);
        this.autonomousOriginControllerPos = tag.contains(TAG_AUTONOMOUS_CONTROLLER_POS, Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong(TAG_AUTONOMOUS_CONTROLLER_POS))
                : null;
        this.rebuildFluidStorage();

        if (this.level != null && this.level.isClientSide) {
            this.clientConfigVersion++;
            CLIENT_TERMINALS.add(this);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private long getAssembledFuelCapacityDroplets() {
        if (!this.isRocketAssembled() || this.level == null) {
            return 0L;
        }
        long total = 0L;
        for (BlockPos partPos : this.assembledRocketParts) {
            if (this.level.isLoaded(partPos)
                    && this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                RocketPartStats stats = partBe.getStats();
                if (stats == null) {
                    stats = RocketPartCostCalculator.calculate(partBe.getConfig()).stats();
                }
                total += stats.fuelCapacityDroplets();
            }
        }
        return total;
    }

    private long getAssembledEnergyCapacity() {
        if (!this.isRocketAssembled() || this.level == null) {
            return 0L;
        }
        long total = 0L;
        for (BlockPos partPos : this.assembledRocketParts) {
            if (this.level.isLoaded(partPos)
                    && this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                total += RocketPartCostCalculator.calculateEnergyCapacity(partBe.getConfig());
            }
        }
        return total;
    }

    private long getAssembledOxygenCapacityDroplets() {
        if (!this.isRocketAssembled() || this.level == null) {
            return 0L;
        }
        long total = 0L;
        for (BlockPos partPos : this.assembledRocketParts) {
            if (this.level.isLoaded(partPos)
                    && this.level.getBlockEntity(partPos) instanceof ModularRocketPartBlockEntity partBe
                    && !partBe.isRemoved()) {
                total += RocketPartCostCalculator.calculateOxygenCapacityDroplets(partBe.getConfig());
            }
        }
        return total;
    }

    private final class RocketEnergyStorage extends SnapshotParticipant<Long> implements EnergyStorage {
        @Override
        public boolean supportsInsertion() {
            return HangarTerminalBlockEntity.this.isRocketAssembled() && this.getCapacity() > 0L;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notNegative(maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled()) {
                return 0L;
            }
            long capacity = this.getCapacity();
            long space = Math.max(0L, capacity - HangarTerminalBlockEntity.this.rocketEnergy);
            long inserted = Math.min(space, maxAmount);
            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.rocketEnergy += inserted;
            }
            return inserted;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notNegative(maxAmount);
            return 0L;
        }

        @Override
        public long getAmount() {
            return HangarTerminalBlockEntity.this.rocketEnergy;
        }

        @Override
        public long getCapacity() {
            return HangarTerminalBlockEntity.this.getAssembledEnergyCapacity();
        }

        @Override
        protected Long createSnapshot() {
            return HangarTerminalBlockEntity.this.rocketEnergy;
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            HangarTerminalBlockEntity.this.rocketEnergy = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }

    @SuppressWarnings("UnstableApiUsage")
    private final class RocketFluidTankStorage extends SnapshotParticipant<Long> implements SingleSlotStorage<FluidVariant> {
        private final boolean fuelTank;

        private RocketFluidTankStorage(boolean fuelTank) {
            this.fuelTank = fuelTank;
        }

        private boolean accepts(FluidVariant variant) {
            if (variant.isBlank()) {
                return false;
            }
            if (this.fuelTank) {
                if (!PropellantType.isRocketPropellantFluid(variant.getFluid())) {
                    return false;
                }
                return HangarTerminalBlockEntity.this.rocketFuelDroplets <= 0L
                        || HangarTerminalBlockEntity.this.rocketFuelVariant.isBlank()
                        || HangarTerminalBlockEntity.this.rocketFuelVariant.equals(variant);
            }
            return variant.isOf(Gases.OXYGEN);
        }

        private FluidVariant canonicalVariant() {
            if (this.fuelTank) {
                return !HangarTerminalBlockEntity.this.rocketFuelVariant.isBlank()
                        ? HangarTerminalBlockEntity.this.rocketFuelVariant
                        : FluidVariant.of(GCFluids.FUEL);
            }
            return FluidVariant.of(Gases.OXYGEN);
        }

        private long currentStored() {
            return this.fuelTank
                    ? HangarTerminalBlockEntity.this.rocketFuelDroplets
                    : HangarTerminalBlockEntity.this.rocketOxygenDroplets;
        }

        private void setStored(long amount) {
            if (this.fuelTank) {
                HangarTerminalBlockEntity.this.rocketFuelDroplets = amount;
            } else {
                HangarTerminalBlockEntity.this.rocketOxygenDroplets = amount;
            }
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long capacity = this.getCapacity();
            long current = this.currentStored();
            long space = Math.max(0L, capacity - current);
            long inserted = Math.min(space, maxAmount);
            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                if (this.fuelTank && current <= 0L) {
                    HangarTerminalBlockEntity.this.rocketFuelVariant = resource;
                }
                this.setStored(current + inserted);
            }
            return inserted;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long current = this.currentStored();
            long extracted = Math.min(current, maxAmount);
            if (extracted > 0L) {
                this.updateSnapshots(transaction);
                this.setStored(current - extracted);
            }
            return extracted;
        }

        @Override
        public boolean isResourceBlank() {
            return this.currentStored() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return this.currentStored() > 0L ? this.canonicalVariant() : FluidVariant.blank();
        }

        @Override
        public long getAmount() {
            return this.currentStored();
        }

        @Override
        public long getCapacity() {
            return this.fuelTank
                    ? HangarTerminalBlockEntity.this.getAssembledFuelCapacityDroplets()
                    : HangarTerminalBlockEntity.this.getAssembledOxygenCapacityDroplets();
        }

        @Override
        protected Long createSnapshot() {
            return this.currentStored();
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            this.setStored(snapshot);
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }

    private static PropellantType resolvePropellantById(@Nullable String propellantId) {
        if (propellantId == null || propellantId.isBlank()) {
            return PropellantType.RP1;
        }
        String norm = propellantId.toUpperCase(Locale.ROOT);
        for (PropellantType type : PropellantType.values()) {
            if (type.name().equals(norm)) {
                return type;
            }
        }
        return PropellantType.RP1;
    }

    private static FluidVariant defaultFluidForPropellant(PropellantType type) {
        Fluid def = type.defaultFuelFluid();
        return def != null ? FluidVariant.of(def) : FluidVariant.of(GCFluids.FUEL);
    }

    private static FluidVariant defaultOxidizerForPropellant(PropellantType type) {
        Fluid def = type.defaultOxidizerFluid();
        return def != null ? FluidVariant.of(def) : FluidVariant.of(GCFluids.LIQUID_OXYGEN);
    }

    private record FuelSlotSnapshot(long amount, FluidVariant variant) {
    }

    private static boolean isCreativeBypass(@Nullable ServerPlayer player) {
        if (player == null) {
            return false;
        }
        if (player.gameMode != null) {
            return player.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
        }
        return player.isCreative();
    }

    private boolean anyStageStrictlyAcceptsFluid(FluidVariant resource) {
        for (RocketStageNode stage : this.assemblyGraph.stages()) {
            if (!stage.decoupled() && stage.fuelCapacityDroplets() > 0L) {
                PropellantType stageProp = resolvePropellantById(stage.propellantId());
                if (stageProp != PropellantType.SOLID && stageProp.acceptsFluid(resource.getFluid())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Per-stage Fabric Transfer API fluid slot routing incoming propellants strictly to stages whose
     * {@link PropellantType} accepts that fluid (enabling mixed RP-1 + Hydrolox + Xenon rockets).
     */
    @SuppressWarnings("UnstableApiUsage")
    private final class StagePropellantSlotStorage extends SnapshotParticipant<FuelSlotSnapshot> implements SingleSlotStorage<FluidVariant> {
        private final int stageIndex;
        private final PropellantType expectedPropellant;
        private final Set<PropellantType> tankPropellants;
        private final long capacity;

        private StagePropellantSlotStorage(int stageIndex, PropellantType expectedPropellant, Set<PropellantType> tankPropellants, long capacity) {
            this.stageIndex = stageIndex;
            this.expectedPropellant = expectedPropellant;
            this.tankPropellants = tankPropellants;
            this.capacity = Math.max(0L, capacity);
        }

        private long currentAmount() {
            return HangarTerminalBlockEntity.this.stageFuelDroplets.getOrDefault(this.stageIndex, 0L);
        }

        private FluidVariant currentVariant() {
            return HangarTerminalBlockEntity.this.stageFuelVariants.getOrDefault(
                    this.stageIndex,
                    defaultFluidForPropellant(this.expectedPropellant)
            );
        }

        private boolean accepts(FluidVariant resource) {
            if (resource.isBlank()) {
                return false;
            }
            int targetStage = HangarTerminalBlockEntity.this.targetFuelStageIndex;
            if (targetStage >= 0 && targetStage != this.stageIndex) {
                return false;
            }
            // If this stage has a dedicated oxidizer chamber, never route oxidizer fluids into the fuel chamber
            if (PropellantType.isOxidizerFluid(resource.getFluid())) {
                for (RocketStageNode stage : HangarTerminalBlockEntity.this.assemblyGraph.stages()) {
                    if (stage.stageIndex() == this.stageIndex && stage.oxidizerCapacityDroplets() > 0L) {
                        return false;
                    }
                }
            }
            boolean accepted = this.expectedPropellant.acceptsFuelFluid(resource.getFluid())
                    || this.expectedPropellant.acceptsFluid(resource.getFluid());
            if (!accepted && !HangarTerminalBlockEntity.this.anyStageStrictlyAcceptsFluid(resource)) {
                for (PropellantType tp : this.tankPropellants) {
                    if (tp.acceptsFuelFluid(resource.getFluid()) || tp.acceptsFluid(resource.getFluid())) {
                        accepted = true;
                        break;
                    }
                }
            }
            if (!accepted) {
                return false;
            }
            long cur = this.currentAmount();
            FluidVariant curVar = this.currentVariant();
            return cur <= 0L || curVar.isBlank() || curVar.equals(resource);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long space = Math.max(0L, this.capacity - cur);
            long inserted = Math.min(space, maxAmount);
            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.stageFuelDroplets.put(this.stageIndex, cur + inserted);
                if (cur <= 0L) {
                    HangarTerminalBlockEntity.this.stageFuelVariants.put(this.stageIndex, resource);
                }
                if (HangarTerminalBlockEntity.this.rocketFuelDroplets <= 0L) {
                    HangarTerminalBlockEntity.this.rocketFuelVariant = resource;
                }
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return inserted;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long extracted = Math.min(cur, maxAmount);
            if (extracted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.stageFuelDroplets.put(this.stageIndex, cur - extracted);
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return extracted;
        }

        @Override
        public boolean isResourceBlank() {
            return this.currentAmount() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return this.currentAmount() > 0L ? this.currentVariant() : FluidVariant.blank();
        }

        @Override
        public long getAmount() {
            return this.currentAmount();
        }

        @Override
        public long getCapacity() {
            return this.capacity;
        }

        @Override
        protected FuelSlotSnapshot createSnapshot() {
            return new FuelSlotSnapshot(this.currentAmount(), this.currentVariant());
        }

        @Override
        protected void readSnapshot(FuelSlotSnapshot snapshot) {
            HangarTerminalBlockEntity.this.stageFuelDroplets.put(this.stageIndex, snapshot.amount());
            HangarTerminalBlockEntity.this.stageFuelVariants.put(this.stageIndex, snapshot.variant());
            HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }

    /**
     * Per-stage Fabric Transfer API fluid slot routing incoming oxidizers ({@code LOX}, {@code N2O4},
     * {@code He-3}) strictly to stages with oxidizer / Common Bulkhead chambers.
     */
    @SuppressWarnings("UnstableApiUsage")
    private final class StageOxidizerSlotStorage extends SnapshotParticipant<FuelSlotSnapshot> implements SingleSlotStorage<FluidVariant> {
        private final int stageIndex;
        private final PropellantType expectedPropellant;
        private final long capacity;

        private StageOxidizerSlotStorage(int stageIndex, PropellantType expectedPropellant, long capacity) {
            this.stageIndex = stageIndex;
            this.expectedPropellant = expectedPropellant;
            this.capacity = Math.max(0L, capacity);
        }

        private long currentAmount() {
            return HangarTerminalBlockEntity.this.stageOxidizerDroplets.getOrDefault(this.stageIndex, 0L);
        }

        private FluidVariant currentVariant() {
            return HangarTerminalBlockEntity.this.stageOxidizerVariants.getOrDefault(
                    this.stageIndex,
                    defaultOxidizerForPropellant(this.expectedPropellant)
            );
        }

        private boolean accepts(FluidVariant resource) {
            if (resource.isBlank() || !this.expectedPropellant.acceptsOxidizerFluid(resource.getFluid())) {
                return false;
            }
            int targetStage = HangarTerminalBlockEntity.this.targetFuelStageIndex;
            if (targetStage >= 0 && targetStage != this.stageIndex) {
                return false;
            }
            long cur = this.currentAmount();
            FluidVariant curVar = this.currentVariant();
            return cur <= 0L || curVar.isBlank() || curVar.equals(resource);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long space = Math.max(0L, this.capacity - cur);
            long inserted = Math.min(space, maxAmount);
            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.stageOxidizerDroplets.put(this.stageIndex, cur + inserted);
                if (cur <= 0L) {
                    HangarTerminalBlockEntity.this.stageOxidizerVariants.put(this.stageIndex, resource);
                }
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return inserted;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long extracted = Math.min(cur, maxAmount);
            if (extracted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.stageOxidizerDroplets.put(this.stageIndex, cur - extracted);
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return extracted;
        }

        @Override
        public boolean isResourceBlank() {
            return this.currentAmount() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return this.currentAmount() > 0L ? this.currentVariant() : FluidVariant.blank();
        }

        @Override
        public long getAmount() {
            return this.currentAmount();
        }

        @Override
        public long getCapacity() {
            return this.capacity;
        }

        @Override
        protected FuelSlotSnapshot createSnapshot() {
            return new FuelSlotSnapshot(this.currentAmount(), this.currentVariant());
        }

        @Override
        protected void readSnapshot(FuelSlotSnapshot snapshot) {
            HangarTerminalBlockEntity.this.stageOxidizerDroplets.put(this.stageIndex, snapshot.amount());
            HangarTerminalBlockEntity.this.stageOxidizerVariants.put(this.stageIndex, snapshot.variant());
            HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }

    /**
     * Per-radial-booster-group Fabric Transfer API oxidizer slot for bipropellant liquid strap-on boosters.
     */
    @SuppressWarnings("UnstableApiUsage")
    private final class BoosterOxidizerSlotStorage extends SnapshotParticipant<FuelSlotSnapshot> implements SingleSlotStorage<FluidVariant> {
        private final String groupId;
        private final PropellantType expectedPropellant;
        private final long capacity;

        private BoosterOxidizerSlotStorage(String groupId, PropellantType expectedPropellant, long capacity) {
            this.groupId = groupId;
            this.expectedPropellant = expectedPropellant;
            this.capacity = Math.max(0L, capacity);
        }

        private long currentAmount() {
            return HangarTerminalBlockEntity.this.boosterOxidizerDroplets.getOrDefault(this.groupId, 0L);
        }

        private FluidVariant currentVariant() {
            return HangarTerminalBlockEntity.this.boosterOxidizerVariants.getOrDefault(
                    this.groupId,
                    defaultOxidizerForPropellant(this.expectedPropellant)
            );
        }

        private boolean accepts(FluidVariant resource) {
            if (resource.isBlank() || !this.expectedPropellant.acceptsOxidizerFluid(resource.getFluid())) {
                return false;
            }
            int targetStage = HangarTerminalBlockEntity.this.targetFuelStageIndex;
            if (targetStage >= 0 && !this.groupId.startsWith("stage" + targetStage + "_")) {
                return false;
            }
            long cur = this.currentAmount();
            FluidVariant curVar = this.currentVariant();
            return cur <= 0L || curVar.isBlank() || curVar.equals(resource);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long space = Math.max(0L, this.capacity - cur);
            long inserted = Math.min(space, maxAmount);
            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.boosterOxidizerDroplets.put(this.groupId, cur + inserted);
                if (cur <= 0L) {
                    HangarTerminalBlockEntity.this.boosterOxidizerVariants.put(this.groupId, resource);
                }
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return inserted;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long extracted = Math.min(cur, maxAmount);
            if (extracted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.boosterOxidizerDroplets.put(this.groupId, cur - extracted);
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return extracted;
        }

        @Override
        public boolean isResourceBlank() {
            return this.currentAmount() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return this.currentAmount() > 0L ? this.currentVariant() : FluidVariant.blank();
        }

        @Override
        public long getAmount() {
            return this.currentAmount();
        }

        @Override
        public long getCapacity() {
            return this.capacity;
        }

        @Override
        protected FuelSlotSnapshot createSnapshot() {
            return new FuelSlotSnapshot(this.currentAmount(), this.currentVariant());
        }

        @Override
        protected void readSnapshot(FuelSlotSnapshot snapshot) {
            HangarTerminalBlockEntity.this.boosterOxidizerDroplets.put(this.groupId, snapshot.amount());
            HangarTerminalBlockEntity.this.boosterOxidizerVariants.put(this.groupId, snapshot.variant());
            HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }

    /**
     * Per-radial-booster-group Fabric Transfer API fluid slot routing liquid propellants to liquid
     * strap-on boosters (isolating solid SRBs).
     */
    @SuppressWarnings("UnstableApiUsage")
    private final class BoosterPropellantSlotStorage extends SnapshotParticipant<FuelSlotSnapshot> implements SingleSlotStorage<FluidVariant> {
        private final String groupId;
        private final PropellantType expectedPropellant;
        private final long capacity;

        private BoosterPropellantSlotStorage(String groupId, PropellantType expectedPropellant, long capacity) {
            this.groupId = groupId;
            this.expectedPropellant = expectedPropellant;
            this.capacity = Math.max(0L, capacity);
        }

        private long currentAmount() {
            return HangarTerminalBlockEntity.this.boosterFuelDroplets.getOrDefault(this.groupId, 0L);
        }

        private FluidVariant currentVariant() {
            return HangarTerminalBlockEntity.this.boosterFuelVariants.getOrDefault(
                    this.groupId,
                    defaultFluidForPropellant(this.expectedPropellant)
            );
        }

        private boolean accepts(FluidVariant resource) {
            if (resource.isBlank()) {
                return false;
            }
            int targetStage = HangarTerminalBlockEntity.this.targetFuelStageIndex;
            if (targetStage >= 0 && !this.groupId.startsWith("stage" + targetStage + "_")) {
                return false;
            }
            if (PropellantType.isOxidizerFluid(resource.getFluid())) {
                for (RocketStageNode stage : HangarTerminalBlockEntity.this.assemblyGraph.stages()) {
                    for (RadialBoosterGroup g : stage.radialGroups()) {
                        if (this.groupId.equals(g.groupId()) && g.oxidizerCapacityDroplets() > 0L) {
                            return false;
                        }
                    }
                }
            }
            if (!this.expectedPropellant.acceptsFuelFluid(resource.getFluid())
                    && !this.expectedPropellant.acceptsFluid(resource.getFluid())) {
                return false;
            }
            long cur = this.currentAmount();
            FluidVariant curVar = this.currentVariant();
            return cur <= 0L || curVar.isBlank() || curVar.equals(resource);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long space = Math.max(0L, this.capacity - cur);
            long inserted = Math.min(space, maxAmount);
            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.boosterFuelDroplets.put(this.groupId, cur + inserted);
                if (cur <= 0L) {
                    HangarTerminalBlockEntity.this.boosterFuelVariants.put(this.groupId, resource);
                }
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return inserted;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.isRocketAssembled() || !this.accepts(resource)) {
                return 0L;
            }
            long cur = this.currentAmount();
            long extracted = Math.min(cur, maxAmount);
            if (extracted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.boosterFuelDroplets.put(this.groupId, cur - extracted);
                HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
            }
            return extracted;
        }

        @Override
        public boolean isResourceBlank() {
            return this.currentAmount() <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return this.currentAmount() > 0L ? this.currentVariant() : FluidVariant.blank();
        }

        @Override
        public long getAmount() {
            return this.currentAmount();
        }

        @Override
        public long getCapacity() {
            return this.capacity;
        }

        @Override
        protected FuelSlotSnapshot createSnapshot() {
            return new FuelSlotSnapshot(this.currentAmount(), this.currentVariant());
        }

        @Override
        protected void readSnapshot(FuelSlotSnapshot snapshot) {
            HangarTerminalBlockEntity.this.boosterFuelDroplets.put(this.groupId, snapshot.amount());
            HangarTerminalBlockEntity.this.boosterFuelVariants.put(this.groupId, snapshot.variant());
            HangarTerminalBlockEntity.this.recomputeAggregateFuelAndGraph();
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }

    private record EnergySplitSnapshot(long rocketEnergy, long platformEnergy) {
    }

    private final class PlatformEnergyStorage extends SnapshotParticipant<EnergySplitSnapshot> implements EnergyStorage {
        @Override
        public boolean supportsInsertion() {
            return HangarTerminalBlockEntity.this.formed && this.getCapacity() > 0L;
        }

        @Override
        public boolean supportsExtraction() {
            return HangarTerminalBlockEntity.this.formed && HangarTerminalBlockEntity.this.getPlatformEnergyCapacity() > 0L;
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notNegative(maxAmount);
            if (!HangarTerminalBlockEntity.this.formed || maxAmount <= 0L) {
                return 0L;
            }
            long remaining = maxAmount;
            long inserted = 0L;

            long rocketAdd = 0L;
            if (HangarTerminalBlockEntity.this.isRocketAssembled()) {
                long rocketCap = HangarTerminalBlockEntity.this.getAssembledEnergyCapacity();
                long rocketSpace = Math.max(0L, rocketCap - HangarTerminalBlockEntity.this.rocketEnergy);
                rocketAdd = Math.min(remaining, rocketSpace);
                remaining -= rocketAdd;
                inserted += rocketAdd;
            }

            long bufferCap = HangarTerminalBlockEntity.this.getPlatformEnergyCapacity();
            long bufferSpace = Math.max(0L, bufferCap - HangarTerminalBlockEntity.this.platformEnergy);
            long bufferAdd = Math.min(remaining, bufferSpace);
            inserted += bufferAdd;

            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.rocketEnergy += rocketAdd;
                HangarTerminalBlockEntity.this.platformEnergy += bufferAdd;
            }
            return inserted;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notNegative(maxAmount);
            if (!HangarTerminalBlockEntity.this.formed || maxAmount <= 0L) {
                return 0L;
            }
            long extracted = Math.min(HangarTerminalBlockEntity.this.platformEnergy, maxAmount);
            if (extracted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.platformEnergy -= extracted;
            }
            return extracted;
        }

        @Override
        public long getAmount() {
            long rocket = HangarTerminalBlockEntity.this.isRocketAssembled() ? HangarTerminalBlockEntity.this.rocketEnergy : 0L;
            return rocket + HangarTerminalBlockEntity.this.platformEnergy;
        }

        @Override
        public long getCapacity() {
            long rocketCap = HangarTerminalBlockEntity.this.isRocketAssembled() ? HangarTerminalBlockEntity.this.getAssembledEnergyCapacity() : 0L;
            return rocketCap + HangarTerminalBlockEntity.this.getPlatformEnergyCapacity();
        }

        @Override
        protected EnergySplitSnapshot createSnapshot() {
            return new EnergySplitSnapshot(HangarTerminalBlockEntity.this.rocketEnergy, HangarTerminalBlockEntity.this.platformEnergy);
        }

        @Override
        protected void readSnapshot(EnergySplitSnapshot snapshot) {
            HangarTerminalBlockEntity.this.rocketEnergy = snapshot.rocketEnergy();
            HangarTerminalBlockEntity.this.platformEnergy = snapshot.platformEnergy();
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }

    @SuppressWarnings("UnstableApiUsage")
    private final class WaterDelugeStorage extends SnapshotParticipant<Long> implements SingleSlotStorage<FluidVariant> {
        private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.formed || !resource.isOf(Fluids.WATER)) {
                return 0L;
            }
            long capacity = this.getCapacity();
            long space = Math.max(0L, capacity - HangarTerminalBlockEntity.this.waterDelugeDroplets);
            long inserted = Math.min(space, maxAmount);
            if (inserted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.waterDelugeDroplets += inserted;
            }
            return inserted;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!HangarTerminalBlockEntity.this.formed || !resource.isOf(Fluids.WATER)) {
                return 0L;
            }
            long extracted = Math.min(HangarTerminalBlockEntity.this.waterDelugeDroplets, maxAmount);
            if (extracted > 0L) {
                this.updateSnapshots(transaction);
                HangarTerminalBlockEntity.this.waterDelugeDroplets -= extracted;
            }
            return extracted;
        }

        @Override
        public boolean isResourceBlank() {
            return HangarTerminalBlockEntity.this.waterDelugeDroplets <= 0L;
        }

        @Override
        public FluidVariant getResource() {
            return HangarTerminalBlockEntity.this.waterDelugeDroplets > 0L ? WATER : FluidVariant.blank();
        }

        @Override
        public long getAmount() {
            return HangarTerminalBlockEntity.this.waterDelugeDroplets;
        }

        @Override
        public long getCapacity() {
            return HangarTerminalBlockEntity.this.getWaterDelugeCapacityDroplets();
        }

        @Override
        protected Long createSnapshot() {
            return HangarTerminalBlockEntity.this.waterDelugeDroplets;
        }

        @Override
        protected void readSnapshot(Long snapshot) {
            HangarTerminalBlockEntity.this.waterDelugeDroplets = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            HangarTerminalBlockEntity.this.sync();
        }
    }
}
