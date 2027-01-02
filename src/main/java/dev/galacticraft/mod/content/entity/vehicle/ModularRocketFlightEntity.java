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

package dev.galacticraft.mod.content.entity.vehicle;

import dev.galacticraft.api.entity.IgnoreShift;
import dev.galacticraft.api.rocket.RocketData;
import dev.galacticraft.api.rocket.RocketPrefabs;
import dev.galacticraft.api.rocket.assembly.MountedPartNode;
import dev.galacticraft.api.rocket.assembly.RadialBoosterGroup;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph.LocalSeatOffset;
import dev.galacticraft.api.rocket.assembly.RocketStageNode;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.attachments.GCServerPlayer;
import dev.galacticraft.mod.config.GCConfigUtil;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.GCStats;
import dev.galacticraft.mod.content.advancements.GCTriggers;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.PadLinkHelper;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.rocket.ModularRocketPartBlock;
import dev.galacticraft.mod.content.entity.damage.GCDamageTypes;
import dev.galacticraft.mod.content.entity.data.GCEntityDataSerializers;
import dev.galacticraft.mod.content.entity.orbital.FlightTelemetryEngine;
import dev.galacticraft.mod.content.rocket.failure.LaunchFailureEngine;
import dev.galacticraft.mod.content.rocket.launch.RocketStateConverter;
import dev.galacticraft.mod.content.rocket.physics.ModularFlightPhysics;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.content.rocket.physics.PropellantType;
import dev.galacticraft.mod.network.s2c.OpenCelestialScreenPayload;
import dev.galacticraft.mod.network.s2c.ResetPerspectivePacket;
import dev.galacticraft.mod.particle.EntityParticleOption;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

/**
 * Unified powered flight entity for Galacticraft 5 modular rockets.
 *
 * <p>Instantiated atomically at {@code T = 0.00s} by {@link RocketStateConverter} from a static
 * launchpad {@link RocketAssemblyGraph}, and atomically reconverted back into static blocks upon
 * safe propulsive touchdown ({@code v <= 5.00 m/s}).
 */
public class ModularRocketFlightEntity extends Entity implements IgnoreShift {
    public static final int CRASH_ARM_DELAY_TICKS = 20;
    public static final int PASSENGER_WATCHDOG_TICKS = 60;
    public static final int VACUUM_NOZZLE_BLOWOUT_TICKS = 40;
    public static final double AUTONOMOUS_DESCENT_SPAWN_OFFSET_Y = 800.0;
    /** Radius 3 grants ChunkLevel 30/31 (ENTITY_TICKING) across the 3x3 chunk neighborhood covering pads straddling chunk borders. */
    public static final int AUTONOMOUS_ARRIVAL_TICKET_RADIUS = 3;
    public static final TicketType<ChunkPos> AUTONOMOUS_ARRIVAL_TICKET = TicketType.create(
            "gc_autonomous_rocket_arrival",
            Comparator.comparingLong(ChunkPos::toLong),
            600
    );

    /**
     * Optional client-only cache cleanup hook invoked from {@link #onClientRemoval()}.
     */
    public static volatile @Nullable IntConsumer CLIENT_REMOVAL_HOOK = null;

    public enum FlightPhase {
        ASCENT,
        HOT_STAGING,
        COASTING,
        LES_ABORT,
        RETRO_DESCENT,
        LANDED,
        ORBITAL_APPROACH,
        DOCKING,
        DOCKED,
        UNDOCKING,
        ORBITAL_HOVER
    }

    /**
     * Snapshot of orbital docking alignment errors in the target docking port's reference frame.
     */
    public record DockingTelemetry(
            double deltaX,
            double deltaY,
            double deltaZ,
            float deltaRollDeg,
            double closingSpeedMs,
            boolean alignedForCapture
    ) {
    }

    private static final EntityDataAccessor<RocketAssemblyGraph> ASSEMBLY_GRAPH = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, GCEntityDataSerializers.ROCKET_ASSEMBLY_GRAPH);
    private static final EntityDataAccessor<Long> ACTIVE_STAGE_FUEL_DROPLETS = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> FLIGHT_PHASE = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> THROTTLE = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PITCH_DEG = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> YAW_DEG = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL_DEG = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TVC_PITCH_DEG = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TVC_YAW_DEG = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DYNAMIC_PRESSURE_PA = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AMBIENT_PRESSURE_ATM = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CURRENT_TWR = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CURRENT_G_LOAD = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> AUTOPILOT_ENABLED = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MANUAL_OVERRIDE_ACTIVE = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LANDING_GEAR_DEPLOYED = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PARACHUTES_DEPLOYED = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ACTIVE_FAILURE_MASK = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOT_STAGE_TICKS = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> CAMERA_SHAKE = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TOTAL_HEIGHT_BLOCKS = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MAX_RADIUS_BLOCKS = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AGL_BLOCKS = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HOVER_THROTTLE = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SUICIDE_BURN_ALT = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> HAS_CHILD_HITBOXES = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> DOCKING_TARGET_POS = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> DOCKING_PORT_FACING = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DOCKING_AUTO_ENABLED = SynchedEntityData.defineId(
            ModularRocketFlightEntity.class, EntityDataSerializers.BOOLEAN);

    private float pitchDegO = 0.0F;
    private float yawDegO = 0.0F;
    private float rollDegO = 0.0F;

    private double launchSurfaceY = 64.0;
    private double maxReachedAgl = 0.0;
    private long storedEnergyGj = 0L;
    private long storedOxygenDroplets = 0L;
    private float ascentFuelMultiplier = 1.0F;
    private float weibullStressMultiplier = 1.0F;
    private Direction padFacing = Direction.NORTH;
    private @Nullable BlockPos originTerminalPos = null;
    private final List<UUID> crewUuids = new ArrayList<>();
    private final Map<BlockPos, ItemStack> partScienceDrives = new LinkedHashMap<>();
    private final SimpleContainer cargoInventory = new SimpleContainer(dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper.MAX_SLOTS);
    private final List<VehiclePartEntity> childHitboxes = new ArrayList<>();
    private int childHitboxSignature = -1;
    private @Nullable UUID remoteOperatorUuid = null;
    private boolean autonomousLaunch = false;
    private int autonomousOriginFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    private int autonomousDestinationFrequency = LaunchFrequencySavedData.UNSET_FREQUENCY;
    private @Nullable ResourceKey<Level> autonomousOriginDimension = null;
    private @Nullable BlockPos autonomousOriginTerminalPos = null;
    private @Nullable BlockPos autonomousOriginPadCenter = null;
    private @Nullable BlockPos autonomousOriginControllerPos = null;
    private boolean autonomousReturningToOrigin = false;
    private @Nullable BlockPos autonomousTargetPadCenter = null;
    private @Nullable BlockPos autonomousTargetTerminalPos = null;
    private @Nullable ChunkPos activeArrivalTicketChunk = null;

    // Control inputs & runtime counters
    private float pilotPitchInput = 0.0F;
    private float pilotYawInput = 0.0F;
    private float pilotRollInput = 0.0F;
    private float pilotThrottleDelta = 0.0F;
    private float targetThrottle = 1.0F;
    private boolean pilotRetroBurnHeld = false;
    private int manualOverrideHoldTicks = 0;
    private int undockTicksRemaining = 0;
    private int dockBounceCooldown = 0;

    private int flightTicks = 0;
    private int emptyWatchdogTicks = 0;
    private boolean watchdogBeaconSent = false;
    private int lesBurnTicksRemaining = 0;
    private int vacuumOverexpansionTicks = 0;
    private int cabinBreachTicks = 0;
    private int flameoutTicks = 0;
    private boolean maxQFailureChecked = false;
    private boolean vacuumFailureChecked = false;
    private boolean crashed = false;
    private boolean suborbitalAscentAttempt = false;
    private boolean manualLandingGearOverride = false;
    private double lastVerticalSpeedBlocksPerTick = 0.0;

    public ModularRocketFlightEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ASSEMBLY_GRAPH, RocketAssemblyGraph.EMPTY);
        builder.define(ACTIVE_STAGE_FUEL_DROPLETS, 0L);
        builder.define(FLIGHT_PHASE, FlightPhase.ASCENT.ordinal());
        builder.define(THROTTLE, 1.0F);
        builder.define(PITCH_DEG, 0.0F);
        builder.define(YAW_DEG, 0.0F);
        builder.define(ROLL_DEG, 0.0F);
        builder.define(TVC_PITCH_DEG, 0.0F);
        builder.define(TVC_YAW_DEG, 0.0F);
        builder.define(DYNAMIC_PRESSURE_PA, 0.0F);
        builder.define(AMBIENT_PRESSURE_ATM, 1.0F);
        builder.define(CURRENT_TWR, 0.0F);
        builder.define(CURRENT_G_LOAD, 1.0F);
        builder.define(AUTOPILOT_ENABLED, true);
        builder.define(MANUAL_OVERRIDE_ACTIVE, false);
        builder.define(LANDING_GEAR_DEPLOYED, false);
        builder.define(PARACHUTES_DEPLOYED, false);
        builder.define(ACTIVE_FAILURE_MASK, LaunchFailureEngine.FAILURE_NONE);
        builder.define(HOT_STAGE_TICKS, 0);
        builder.define(CAMERA_SHAKE, 0.0F);
        builder.define(TOTAL_HEIGHT_BLOCKS, 4.0F);
        builder.define(MAX_RADIUS_BLOCKS, 1.5F);
        builder.define(AGL_BLOCKS, 0.0F);
        builder.define(HOVER_THROTTLE, 0.5F);
        builder.define(SUICIDE_BURN_ALT, 40.0F);
        builder.define(HAS_CHILD_HITBOXES, false);
        builder.define(DOCKING_TARGET_POS, BlockPos.ZERO);
        builder.define(DOCKING_PORT_FACING, Direction.EAST.ordinal());
        builder.define(DOCKING_AUTO_ENABLED, false);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ASSEMBLY_GRAPH.equals(key)
                || TOTAL_HEIGHT_BLOCKS.equals(key)
                || MAX_RADIUS_BLOCKS.equals(key)
                || FLIGHT_PHASE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        float w = Math.max(1.2F, this.getMaxRadiusBlocks() * 1.85F);
        if (this.isOrbitalDockingPhase()) {
            // MC 1.21.1 root AABBs do not rotate on pitch=90; keep root compact and use horizontal child hitboxes.
            return EntityDimensions.scalable(w, w);
        }
        float h = Math.max(2.0F, this.getTotalHeightBlocks());
        return EntityDimensions.scalable(w, h);
    }

    public boolean isOrbitalDockingPhase() {
        FlightPhase phase = this.getFlightPhase();
        return phase == FlightPhase.ORBITAL_APPROACH
                || phase == FlightPhase.DOCKING
                || phase == FlightPhase.DOCKED
                || phase == FlightPhase.UNDOCKING
                || phase == FlightPhase.ORBITAL_HOVER;
    }

    public boolean isDockingAutoEnabled() {
        return this.entityData.get(DOCKING_AUTO_ENABLED);
    }

    public BlockPos getDockingTargetPos() {
        return this.entityData.get(DOCKING_TARGET_POS);
    }

    public Direction getDockingPortFacing() {
        int ordinal = this.entityData.get(DOCKING_PORT_FACING);
        Direction[] dirs = Direction.values();
        if (ordinal >= 0 && ordinal < dirs.length && dirs[ordinal].getAxis().isHorizontal()) {
            return dirs[ordinal];
        }
        return Direction.EAST;
    }

    /**
     * Initializes horizontal orbital arrival at a space station docking port, or enters safe
     * {@link FlightPhase#ORBITAL_HOVER} fallback 32 blocks out when no free port exists.
     */
    public void initializeOrbitalArrival(
            @NotNull ServerLevel level,
            @NotNull RocketAssemblyGraph graph,
            long energyGj,
            long oxygenDroplets,
            @Nullable dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity port,
            @NotNull List<UUID> crewUuids,
            @NotNull Map<BlockPos, ItemStack> scienceDrives
    ) {
        this.initializeFlightState(
                graph,
                energyGj,
                oxygenDroplets,
                Direction.NORTH,
                null,
                62.0D,
                port != null ? FlightPhase.DOCKING : FlightPhase.ORBITAL_HOVER,
                crewUuids,
                scienceDrives
        );
        this.targetThrottle = 0.0F;
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(AUTOPILOT_ENABLED, false);
        this.entityData.set(DOCKING_AUTO_ENABLED, false);

        if (port != null) {
            BlockPos portPos = port.getBlockPos();
            Direction portFacing = port.getFacing();
            float noseYaw = portFacing.getOpposite().toYRot();
            Direction rightDir = portFacing.getClockWise();

            double standoff = 56.0D;
            double spawnX = portPos.getX() + 0.5D + portFacing.getStepX() * standoff + rightDir.getStepX() * 1.2D;
            double spawnY = portPos.getY() + 0.5D + 0.8D;
            double spawnZ = portPos.getZ() + 0.5D + portFacing.getStepZ() * standoff + rightDir.getStepZ() * 1.2D;

            this.setPos(spawnX, spawnY, spawnZ);
            this.entityData.set(PITCH_DEG, 90.0F);
            this.entityData.set(YAW_DEG, noseYaw);
            this.entityData.set(ROLL_DEG, 8.0F);
            this.entityData.set(DOCKING_TARGET_POS, portPos);
            this.entityData.set(DOCKING_PORT_FACING, portFacing.ordinal());
            this.setDeltaMovement(
                    -portFacing.getStepX() * 0.08D,
                    0.0D,
                    -portFacing.getStepZ() * 0.08D
            );
            port.setApproaching(level, this.getUUID());
        } else {
            this.setPos(
                    dev.galacticraft.mod.content.entity.orbital.OrbitalZeroGMovementHelper.STATION_CORE_X + 32.0D,
                    dev.galacticraft.mod.content.entity.orbital.OrbitalZeroGMovementHelper.STATION_CORE_Y + 4.0D,
                    dev.galacticraft.mod.content.entity.orbital.OrbitalZeroGMovementHelper.STATION_CORE_Z
            );
            this.entityData.set(PITCH_DEG, 90.0F);
            this.entityData.set(YAW_DEG, 90.0F);
            this.entityData.set(ROLL_DEG, 0.0F);
            this.entityData.set(DOCKING_TARGET_POS, BlockPos.ZERO);
            this.setDeltaMovement(Vec3.ZERO);
        }
        this.refreshDimensions();
    }

    /**
     * Initializes a stationary zero-gravity arrival in the Asteroids belt directly in
     * {@link FlightPhase#ORBITAL_HOVER} (no propulsive landing minigame or gravity drop).
     */
    public void initializeAsteroidZeroGArrival(
            double spawnX,
            double spawnY,
            double spawnZ,
            @NotNull RocketAssemblyGraph graph,
            long energyGj,
            long oxygenDroplets,
            @NotNull List<UUID> crewUuids,
            @NotNull Map<BlockPos, ItemStack> scienceDrives
    ) {
        this.initializeFlightState(
                graph,
                energyGj,
                oxygenDroplets,
                Direction.NORTH,
                null,
                spawnY,
                FlightPhase.ORBITAL_HOVER,
                crewUuids,
                scienceDrives
        );
        this.setPos(spawnX, spawnY, spawnZ);
        this.targetThrottle = 0.0F;
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(AUTOPILOT_ENABLED, false);
        this.entityData.set(DOCKING_AUTO_ENABLED, false);
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(YAW_DEG, 0.0F);
        this.entityData.set(ROLL_DEG, 0.0F);
        this.entityData.set(DOCKING_TARGET_POS, BlockPos.ZERO);
        this.setDeltaMovement(Vec3.ZERO);
        this.refreshDimensions();
    }

    /**
     * Computes live docking alignment errors ({@code ΔX, ΔY, ΔZ, ΔRoll, v_rel}) in the port reference frame.
     */
    public @NotNull DockingTelemetry computeDockingTelemetry() {
        BlockPos portPos = this.getDockingTargetPos();
        Direction outward = this.getDockingPortFacing();
        Direction right = outward.getClockWise();
        double standoffLength = Math.max(2.0D, this.getTotalHeightBlocks()) + 0.65D;

        double targetX = portPos.getX() + 0.5D + outward.getStepX() * standoffLength;
        double targetY = portPos.getY() + 0.5D;
        double targetZ = portPos.getZ() + 0.5D + outward.getStepZ() * standoffLength;

        double rx = this.getX() - targetX;
        double ry = this.getY() - targetY;
        double rz = this.getZ() - targetZ;

        double deltaZ = rx * outward.getStepX() + rz * outward.getStepZ();
        double deltaX = rx * right.getStepX() + rz * right.getStepZ();
        double deltaY = ry;
        float deltaRoll = Mth.wrapDegrees(this.getRollDeg());

        Vec3 vel = this.getDeltaMovement();
        double closingSpeedMs = -(vel.x * outward.getStepX() + vel.z * outward.getStepZ()) * 20.0D;

        boolean aligned = Math.abs(deltaX) <= 0.35D
                && Math.abs(deltaY) <= 0.35D
                && Math.abs(deltaRoll) <= 5.0F
                && closingSpeedMs >= -0.20D
                && closingSpeedMs <= 0.65D;
        return new DockingTelemetry(deltaX, deltaY, deltaZ, deltaRoll, closingSpeedMs, aligned);
    }

    /**
     * Initializes this flight entity from a compiled {@link RocketAssemblyGraph} snapshot.
     */
    public void initializeFlightState(
            @NotNull RocketAssemblyGraph graph,
            long energyGj,
            long oxygenDroplets,
            @NotNull Direction padFacing,
            @Nullable BlockPos originTerminalPos,
            double surfaceY,
            @NotNull FlightPhase initialPhase,
            @NotNull List<UUID> crewUuids,
            @NotNull Map<BlockPos, ItemStack> scienceDrives
    ) {
        this.setAssemblyGraph(graph);
        this.storedEnergyGj = Math.max(0L, energyGj);
        this.storedOxygenDroplets = Math.max(0L, oxygenDroplets);
        this.padFacing = padFacing;
        this.originTerminalPos = originTerminalPos != null ? originTerminalPos.immutable() : null;
        this.launchSurfaceY = surfaceY;
        this.suborbitalAscentAttempt = (initialPhase == FlightPhase.ASCENT);
        this.setFlightPhase(initialPhase);
        this.crewUuids.clear();
        this.crewUuids.addAll(crewUuids);
        this.partScienceDrives.clear();
        for (Map.Entry<BlockPos, ItemStack> entry : scienceDrives.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                this.partScienceDrives.put(entry.getKey().immutable(), entry.getValue().copy());
            }
        }
        if (initialPhase == FlightPhase.RETRO_DESCENT) {
            // Start planetary descent in manual Landing Minigame mode (0% throttle; player controls Espaço/Shift/X/L or Shift+G for Auto)
            this.entityData.set(THROTTLE, 0.0F);
            this.targetThrottle = 0.0F;
            this.entityData.set(AUTOPILOT_ENABLED, false);
            this.entityData.set(LANDING_GEAR_DEPLOYED, false);
        } else {
            this.entityData.set(THROTTLE, 1.0F);
            this.targetThrottle = 1.0F;
            this.entityData.set(AUTOPILOT_ENABLED, true);
        }
        this.refreshDimensions();
    }

    /**
     * Configures platform upgrade flight telemetry bonuses transferred at T-0 liftoff:
     * ascent propellant economy ({@code TELEMETRY Mk I-III}) and pre-flight NDT Weibull stress
     * reduction ({@code MAINTENANCE Mk III}).
     */
    public void configureLaunchPadBonuses(float ascentFuelMultiplier, float weibullStressMultiplier) {
        this.ascentFuelMultiplier = Float.isFinite(ascentFuelMultiplier)
                ? Mth.clamp(ascentFuelMultiplier, 0.50F, 2.00F)
                : 1.0F;
        this.weibullStressMultiplier = Float.isFinite(weibullStressMultiplier)
                ? Mth.clamp(weibullStressMultiplier, 0.25F, 2.00F)
                : 1.0F;
    }

    public float getAscentFuelMultiplier() {
        return this.ascentFuelMultiplier;
    }

    public float getWeibullStressMultiplier() {
        return this.weibullStressMultiplier;
    }

    private @Nullable RocketAssemblyGraph serverAssemblyGraph = null;

    public @NotNull RocketAssemblyGraph getAssemblyGraph() {
        if (!this.level().isClientSide && this.serverAssemblyGraph != null) {
            return this.serverAssemblyGraph;
        }
        return this.entityData.get(ASSEMBLY_GRAPH);
    }

    public void setAssemblyGraph(@NotNull RocketAssemblyGraph graph) {
        if (!this.level().isClientSide) {
            this.serverAssemblyGraph = graph;
        }
        this.entityData.set(ASSEMBLY_GRAPH, graph);
        RocketStageNode active = graph.activeStage();
        this.entityData.set(ACTIVE_STAGE_FUEL_DROPLETS, active != null ? active.totalCurrentFuelDroplets() : 0L);
        this.entityData.set(TOTAL_HEIGHT_BLOCKS, (float) Math.max(2, graph.totalHeightBlocks()));
        this.entityData.set(MAX_RADIUS_BLOCKS, (float) Math.max(0.75, graph.maxRadiusBlocks()));
        this.refreshDimensions();
    }

    private void setAssemblyGraphFuelOnly(@NotNull RocketAssemblyGraph graph) {
        this.serverAssemblyGraph = graph;
        RocketStageNode active = graph.activeStage();
        this.entityData.set(ACTIVE_STAGE_FUEL_DROPLETS, active != null ? active.totalCurrentFuelDroplets() : 0L);
    }

    public long getActiveStageFuelDroplets() {
        if (!this.level().isClientSide && this.serverAssemblyGraph != null) {
            RocketStageNode active = this.serverAssemblyGraph.activeStage();
            return active != null ? active.totalCurrentFuelDroplets() : 0L;
        }
        return Math.max(0L, this.entityData.get(ACTIVE_STAGE_FUEL_DROPLETS));
    }

    public @NotNull FlightPhase getFlightPhase() {
        int ord = this.entityData.get(FLIGHT_PHASE);
        FlightPhase[] values = FlightPhase.values();
        return (ord >= 0 && ord < values.length) ? values[ord] : FlightPhase.ASCENT;
    }

    public void setFlightPhase(@NotNull FlightPhase phase) {
        FlightPhase prev = this.getFlightPhase();
        this.entityData.set(FLIGHT_PHASE, phase.ordinal());
        if (prev != phase && (phase == FlightPhase.ASCENT || phase == FlightPhase.RETRO_DESCENT)) {
            this.manualLandingGearOverride = false;
        }
    }

    public float getThrottle() {
        return this.entityData.get(THROTTLE);
    }

    public float getPitchDeg() {
        return this.entityData.get(PITCH_DEG);
    }

    public float getYawDeg() {
        return this.entityData.get(YAW_DEG);
    }

    public float getRollDeg() {
        return this.entityData.get(ROLL_DEG);
    }

    public float getInterpolatedPitchDeg(float partialTick) {
        return Mth.lerp(partialTick, this.pitchDegO, this.getPitchDeg());
    }

    public float getInterpolatedYawDeg(float partialTick) {
        return Mth.lerp(partialTick, this.yawDegO, this.getYawDeg());
    }

    public float getInterpolatedRollDeg(float partialTick) {
        return Mth.lerp(partialTick, this.rollDegO, this.getRollDeg());
    }

    public float getTvcPitchDeg() {
        return this.entityData.get(TVC_PITCH_DEG);
    }

    public float getTvcYawDeg() {
        return this.entityData.get(TVC_YAW_DEG);
    }

    public float getDynamicPressurePa() {
        return this.entityData.get(DYNAMIC_PRESSURE_PA);
    }

    public float getAmbientPressureAtm() {
        return this.entityData.get(AMBIENT_PRESSURE_ATM);
    }

    public float getCurrentTwr() {
        return this.entityData.get(CURRENT_TWR);
    }

    public float getCurrentGLoad() {
        return this.entityData.get(CURRENT_G_LOAD);
    }

    public boolean isAutopilotEnabled() {
        return this.entityData.get(AUTOPILOT_ENABLED);
    }

    public boolean isManualOverrideActive() {
        return this.entityData.get(MANUAL_OVERRIDE_ACTIVE);
    }

    public boolean isLandingGearDeployed() {
        return this.entityData.get(LANDING_GEAR_DEPLOYED);
    }

    public boolean isParachutesDeployed() {
        return this.entityData.get(PARACHUTES_DEPLOYED);
    }

    public int getActiveFailureMask() {
        return this.entityData.get(ACTIVE_FAILURE_MASK);
    }

    public int getHotStageTicks() {
        return this.entityData.get(HOT_STAGE_TICKS);
    }

    public float getCameraShake() {
        return this.entityData.get(CAMERA_SHAKE);
    }

    public float getTotalHeightBlocks() {
        return this.entityData.get(TOTAL_HEIGHT_BLOCKS);
    }

    public float getMaxRadiusBlocks() {
        return this.entityData.get(MAX_RADIUS_BLOCKS);
    }

    public float getAglBlocks() {
        return this.entityData.get(AGL_BLOCKS);
    }

    public float getHoverThrottle() {
        return this.entityData.get(HOVER_THROTTLE);
    }

    public float getSuicideBurnAlt() {
        return this.entityData.get(SUICIDE_BURN_ALT);
    }

    public long getStoredEnergyGj() {
        return this.storedEnergyGj;
    }

    public long getStoredOxygenDroplets() {
        return this.storedOxygenDroplets;
    }

    public @NotNull Direction getPadFacing() {
        return this.padFacing;
    }

    public @Nullable BlockPos getOriginTerminalPos() {
        return this.originTerminalPos;
    }

    public @NotNull List<UUID> getCrewUuids() {
        return Collections.unmodifiableList(this.crewUuids);
    }

    public @NotNull Map<BlockPos, ItemStack> getPartScienceDrives() {
        return Collections.unmodifiableMap(this.partScienceDrives);
    }

    public int getEmptyWatchdogTicks() {
        return this.emptyWatchdogTicks;
    }

    public int getFlightTicks() {
        return this.flightTicks;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.entityData.get(HAS_CHILD_HITBOXES);
    }

    @Override
    public boolean canCollideWith(Entity other) {
        if (other instanceof VehiclePartEntity || this.hasPassenger(other)) {
            return false;
        }
        return super.canCollideWith(other);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    public boolean hasSolidChildHitboxes() {
        return !this.childHitboxes.isEmpty() || this.entityData.get(HAS_CHILD_HITBOXES);
    }

    public boolean isUnmanned() {
        return this.getAssemblyGraph().crewSeats().isEmpty();
    }

    public @Nullable UUID getRemoteOperatorUuid() {
        return this.remoteOperatorUuid;
    }

    public void setRemoteOperator(@Nullable UUID operatorUuid) {
        this.remoteOperatorUuid = operatorUuid;
    }

    public boolean isRemoteOperator(@NotNull Player player) {
        return this.remoteOperatorUuid != null && this.remoteOperatorUuid.equals(player.getUUID());
    }

    public boolean isAutonomousLaunch() {
        return this.autonomousLaunch;
    }

    public int getAutonomousOriginFrequency() {
        return this.autonomousOriginFrequency;
    }

    public int getAutonomousDestinationFrequency() {
        return this.autonomousDestinationFrequency;
    }

    public boolean isAutonomousReturningToOrigin() {
        return this.autonomousReturningToOrigin;
    }

    public @Nullable BlockPos getAutonomousTargetPadCenter() {
        return this.autonomousTargetPadCenter;
    }

    /**
     * Configures this rocket for an automated, unmanned pad-to-pad ascent initiated by a
     * {@link LaunchControllerBlockEntity}. Disables passenger watchdog aborts and stores the
     * origin pad coordinates for safe fallback return if the destination is occupied or destroyed.
     */
    public void configureAutonomousRoute(
            int originFrequency,
            int destinationFrequency,
            @NotNull ResourceKey<Level> originDimension,
            @Nullable BlockPos originTerminalPos,
            @NotNull BlockPos originPadCenter,
            @Nullable BlockPos originControllerPos
    ) {
        this.autonomousLaunch = true;
        this.autonomousOriginFrequency = LaunchFrequencySavedData.clampFrequency(originFrequency);
        this.autonomousDestinationFrequency = LaunchFrequencySavedData.clampFrequency(destinationFrequency);
        this.autonomousOriginDimension = originDimension;
        this.originTerminalPos = originTerminalPos != null ? originTerminalPos.immutable() : null;
        this.autonomousOriginTerminalPos = this.originTerminalPos;
        this.autonomousOriginPadCenter = originPadCenter.immutable();
        this.autonomousOriginControllerPos = originControllerPos != null ? originControllerPos.immutable() : null;
        this.autonomousReturningToOrigin = false;
        this.autonomousTargetPadCenter = null;
        this.autonomousTargetTerminalPos = null;
        this.crewUuids.clear();
        this.emptyWatchdogTicks = 0;
        this.entityData.set(AUTOPILOT_ENABLED, true);
        this.entityData.set(THROTTLE, 1.0F);
        this.targetThrottle = 1.0F;
    }

    /**
     * Prepares this entity for an automated propulsive descent onto a specific pad center,
     * holding a temporary {@link #AUTONOMOUS_ARRIVAL_TICKET} so the target chunk stays loaded
     * until touchdown reconversion completes.
     */
    public void prepareAutonomousPadDescent(
            @NotNull BlockPos targetPadCenter,
            @Nullable BlockPos targetTerminalPos,
            int originFrequency,
            int destinationFrequency,
            @Nullable ResourceKey<Level> originDimension,
            @Nullable BlockPos originTerminalPos,
            @Nullable BlockPos originPadCenter,
            @Nullable BlockPos originControllerPos,
            boolean returningToOrigin
    ) {
        this.autonomousLaunch = true;
        this.autonomousOriginFrequency = LaunchFrequencySavedData.clampFrequency(originFrequency);
        this.autonomousDestinationFrequency = LaunchFrequencySavedData.clampFrequency(destinationFrequency);
        this.autonomousOriginDimension = originDimension;
        this.autonomousOriginTerminalPos = originTerminalPos != null ? originTerminalPos.immutable() : null;
        this.autonomousOriginPadCenter = originPadCenter != null ? originPadCenter.immutable() : null;
        this.autonomousOriginControllerPos = originControllerPos != null ? originControllerPos.immutable() : null;
        this.autonomousReturningToOrigin = returningToOrigin;
        this.autonomousTargetPadCenter = targetPadCenter.immutable();
        this.autonomousTargetTerminalPos = targetTerminalPos != null ? targetTerminalPos.immutable() : null;
        this.crewUuids.clear();
        this.emptyWatchdogTicks = 0;
        this.setFlightPhase(FlightPhase.RETRO_DESCENT);
        this.targetThrottle = 0.0F;
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(AUTOPILOT_ENABLED, true);
        this.entityData.set(PARACHUTES_DEPLOYED, false);
        this.entityData.set(LANDING_GEAR_DEPLOYED, this.getAssemblyGraph().hasLandingGear());
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(ROLL_DEG, 0.0F);
        this.suborbitalAscentAttempt = true;
        this.setDeltaMovement(0.0, -0.5, 0.0);
        if (this.level() instanceof ServerLevel serverLevel) {
            this.refreshAutonomousArrivalTicket(serverLevel, this.autonomousTargetPadCenter);
        }
    }

    private void refreshAutonomousArrivalTicket(@NotNull ServerLevel serverLevel, @NotNull BlockPos padCenter) {
        ChunkPos chunkPos = new ChunkPos(padCenter);
        if (this.activeArrivalTicketChunk != null && !this.activeArrivalTicketChunk.equals(chunkPos)) {
            serverLevel.getChunkSource().removeRegionTicket(
                    AUTONOMOUS_ARRIVAL_TICKET, this.activeArrivalTicketChunk, AUTONOMOUS_ARRIVAL_TICKET_RADIUS, this.activeArrivalTicketChunk);
        }
        serverLevel.getChunkSource().addRegionTicket(
                AUTONOMOUS_ARRIVAL_TICKET, chunkPos, AUTONOMOUS_ARRIVAL_TICKET_RADIUS, chunkPos);
        // Keep unoccupied destination dimensions awake so autonomous descent ticks without players present
        serverLevel.resetEmptyTime();
        this.activeArrivalTicketChunk = chunkPos;
    }

    private void releaseAutonomousArrivalTicket(@NotNull ServerLevel serverLevel) {
        if (this.activeArrivalTicketChunk != null) {
            serverLevel.getChunkSource().removeRegionTicket(
                    AUTONOMOUS_ARRIVAL_TICKET, this.activeArrivalTicketChunk, AUTONOMOUS_ARRIVAL_TICKET_RADIUS, this.activeArrivalTicketChunk);
            this.activeArrivalTicketChunk = null;
        }
    }

    public float getTotalFuelPercent() {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        RocketStageNode activeStage = this.level().isClientSide ? graph.activeStage() : null;
        long liveActiveFuel = this.level().isClientSide ? this.getActiveStageFuelDroplets() : 0L;
        long cap = 0L;
        long cur = 0L;
        for (RocketStageNode stage : graph.activeStages()) {
            long stageCap = stage.totalFuelCapacityDroplets();
            cap += stageCap;
            if (activeStage != null && stage == activeStage) {
                cur += Math.min(stageCap, liveActiveFuel);
            } else {
                cur += stage.totalCurrentFuelDroplets();
            }
        }
        if (cap <= 0L) {
            return 100.0F;
        }
        return Math.clamp((float) cur * 100.0F / (float) cap, 0.0F, 100.0F);
    }

    public @NotNull String getUnmannedLabel() {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        for (MountedPartNode part : graph.allActiveParts()) {
            if (part.config().category() == RocketPartCategory.COMMAND) {
                return part.config().familyId().replace('_', ' ').toUpperCase(Locale.ROOT);
            }
        }
        return "FOGUETE #" + this.getId();
    }

    private void syncChildHitboxes(ServerLevel serverLevel) {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        List<MountedPartNode> activeParts = graph.allActiveParts();
        if (activeParts.isEmpty()) {
            this.discardChildHitboxes();
            return;
        }
        boolean horizontal = this.isOrbitalDockingPhase();
        int sig = (activeParts.size() * 31 + graph.totalHeightBlocks()) * 2 + (horizontal ? 1 : 0);
        boolean needsRebuild = this.childHitboxSignature != sig
                || this.childHitboxes.size() != activeParts.size()
                || this.childHitboxes.stream().anyMatch(Entity::isRemoved);
        if (needsRebuild) {
            this.discardChildHitboxes();
            double minPartY = computeMinPartY(graph);
            for (MountedPartNode part : activeParts) {
                VehiclePartEntity child = dev.galacticraft.mod.content.GCEntityTypes.VEHICLE_PART.create(serverLevel);
                if (child == null) {
                    continue;
                }
                double px = part.relativePos().getX();
                double py = part.relativePos().getY() - minPartY;
                double pz = part.relativePos().getZ();
                float width = part.config().category() == RocketPartCategory.ENGINE
                        ? Math.max(1.1F, part.config().diameter() * 0.62F)
                        : Math.max(0.95F, part.config().diameter() * 0.88F);
                float height = horizontal
                        ? Math.max(0.95F, Math.min(width, 1.5F))
                        : Math.max(1.0F, (float) part.config().heightBlocks());
                child.attachToRocket(this, part.config().category().name().toLowerCase(Locale.ROOT), new Vec3(px, py, pz), width, height);
                if (serverLevel.addFreshEntity(child)) {
                    this.childHitboxes.add(child);
                }
            }
            this.childHitboxSignature = sig;
            this.entityData.set(HAS_CHILD_HITBOXES, !this.childHitboxes.isEmpty());
        } else {
            for (VehiclePartEntity child : this.childHitboxes) {
                child.syncPositionToParent();
            }
        }
    }

    private void discardChildHitboxes() {
        for (VehiclePartEntity child : this.childHitboxes) {
            if (!child.isRemoved()) {
                child.discard();
            }
        }
        this.childHitboxes.clear();
        this.childHitboxSignature = -1;
        this.entityData.set(HAS_CHILD_HITBOXES, false);
    }

    @Override
    public boolean shouldIgnoreShiftExit() {
        FlightPhase phase = this.getFlightPhase();
        return phase != FlightPhase.LANDED
                && phase != FlightPhase.DOCKED
                && phase != FlightPhase.ORBITAL_HOVER;
    }

    @Override
    public @NotNull Vec3 getDismountLocationForPassenger(@NotNull LivingEntity passenger) {
        FlightPhase phase = this.getFlightPhase();
        Level level = this.level();
        if (phase == FlightPhase.DOCKED) {
            BlockPos portPos = this.getDockingTargetPos();
            if (!portPos.equals(BlockPos.ZERO)) {
                Direction inward = this.getDockingPortFacing().getOpposite();
                // Search inside the pressurized station cabin directly behind the docking collar.
                for (int dist = 2; dist <= 5; dist++) {
                    for (int dy : new int[]{-1, 0}) {
                        BlockPos candidate = portPos.relative(inward, dist).offset(0, dy, 0);
                        BlockPos headPos = candidate.above();
                        if (level.getBlockState(candidate).getCollisionShape(level, candidate).isEmpty()
                                && level.getBlockState(headPos).getCollisionShape(level, headPos).isEmpty()) {
                            passenger.setDeltaMovement(Vec3.ZERO);
                            passenger.resetFallDistance();
                            return new Vec3(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D);
                        }
                    }
                }
                BlockPos fallback = portPos.relative(inward, 3).below();
                passenger.setDeltaMovement(Vec3.ZERO);
                passenger.resetFallDistance();
                return new Vec3(fallback.getX() + 0.5D, fallback.getY(), fallback.getZ() + 0.5D);
            }
        }

        // Zero-G ORBITAL_HOVER (Asteroids belt / open orbit): exit cleanly beside the crew capsule in open space
        if (phase == FlightPhase.ORBITAL_HOVER) {
            double exitDist = Math.max(2.6D, this.getAssemblyGraph().maxRadiusBlocks() + 1.5D);
            double exitY = this.getY() + Math.max(1.0D, this.getTotalHeightBlocks() - 2.0D);
            double[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0, 0}};
            for (double[] d : dirs) {
                double tx = this.getX() + d[0] * exitDist;
                double ty = (d[0] == 0 && d[1] == 0) ? (this.getY() + this.getTotalHeightBlocks() + 1.5D) : exitY;
                double tz = this.getZ() + d[1] * exitDist;
                BlockPos feet = BlockPos.containing(tx, ty, tz);
                BlockPos head = feet.above();
                if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(head).getCollisionShape(level, head).isEmpty()) {
                    passenger.setDeltaMovement(Vec3.ZERO);
                    passenger.resetFallDistance();
                    return new Vec3(tx, ty, tz);
                }
            }
            passenger.setDeltaMovement(Vec3.ZERO);
            passenger.resetFallDistance();
            return new Vec3(this.getX() + exitDist, exitY, this.getZ());
        }

        // LANDED on planetary surface: place passenger safely outside the rocket's outer radius on solid ground
        if (phase == FlightPhase.LANDED) {
            double exitDist = Math.max(2.5D, this.getAssemblyGraph().maxRadiusBlocks() + 1.4D);
            double[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (double[] d : dirs) {
                BlockPos probe = BlockPos.containing(this.getX() + d[0] * exitDist, this.getY() + 0.5D, this.getZ() + d[1] * exitDist);
                Vec3 safe = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(passenger.getType(), level, probe, true);
                if (safe != null) {
                    passenger.setDeltaMovement(Vec3.ZERO);
                    passenger.resetFallDistance();
                    return safe;
                }
            }
            passenger.setDeltaMovement(Vec3.ZERO);
            passenger.resetFallDistance();
            return new Vec3(this.getX() + exitDist, this.getY() + 0.5D, this.getZ());
        }

        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity passenger) {
        int maxSeats = this.getAssemblyGraph().crewSeats().size();
        return maxSeats > 0 && this.getPassengers().size() < maxSeats;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        // Return null so the server stays 100% authoritative for rocket position (matching RocketEntity)
        // and prevents LocalPlayer's ServerboundMoveVehiclePacket from snapping the rocket back to the pad!
        return null;
    }

    public @NotNull SimpleContainer getCargoInventory() {
        return this.cargoInventory;
    }

    public void loadCargoStacks(@Nullable NonNullList<ItemStack> stacks) {
        this.cargoInventory.clearContent();
        if (stacks == null) {
            return;
        }
        int count = Math.min(stacks.size(), this.cargoInventory.getContainerSize());
        for (int i = 0; i < count; i++) {
            this.cargoInventory.setItem(i, stacks.get(i).copy());
        }
    }

    public @NotNull NonNullList<ItemStack> copyCargoStacks() {
        int size = this.cargoInventory.getContainerSize();
        NonNullList<ItemStack> copy = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < size; i++) {
            copy.set(i, this.cargoInventory.getItem(i).copy());
        }
        return copy;
    }

    public int getCargoSlotCapacity() {
        return dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper.computeCargoSlots(this.getAssemblyGraph());
    }

    public int getCargoRows() {
        return dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper.rowsForSlots(this.getCargoSlotCapacity());
    }

    public void openCargoInventory(@NotNull ServerPlayer player) {
        int activeSlots = this.getCargoSlotCapacity();
        if (activeSlots <= 0) {
            player.displayClientMessage(
                    Component.literal("[CARGA] Este foguete não possui módulos de carga instalados!").withStyle(ChatFormatting.YELLOW),
                    true
            );
            return;
        }
        boolean vacuumDeployable = this.canDeployPayloadInVacuum();
        player.openMenu(new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory<dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData>() {
            @Override
            public dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData getScreenOpeningData(ServerPlayer serverPlayer) {
                return new dev.galacticraft.mod.screen.RocketCargoMenu.OpeningData(false, activeSlots, ModularRocketFlightEntity.this.getId(), vacuumDeployable);
            }

            @Override
            public @NotNull Component getDisplayName() {
                return Component.literal("Inventário do Foguete");
            }

            @Override
            public @NotNull net.minecraft.world.inventory.AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory playerInv, Player menuPlayer) {
                return new dev.galacticraft.mod.screen.RocketCargoMenu(
                        syncId,
                        playerInv,
                        ModularRocketFlightEntity.this.cargoInventory,
                        false,
                        activeSlots,
                        ModularRocketFlightEntity.this.getId(),
                        vacuumDeployable,
                        checkPlayer -> ModularRocketFlightEntity.this.isAlive()
                                && (checkPlayer.getVehicle() == ModularRocketFlightEntity.this
                                        || checkPlayer.distanceToSqr(ModularRocketFlightEntity.this) <= 100.0)
                );
            }
        });
    }

    /**
     * Maximum height above ground level (AGL, in blocks) at which emergency/suborbital parachutes
     * automatically deploy during descent.
     */
    public static final double AUTO_PARACHUTE_DEPLOY_AGL = 300.0D;

    public static boolean shouldAutoDeployParachute(double aglBlocks, double verticalSpeedBlocksPerTick) {
        return aglBlocks <= AUTO_PARACHUTE_DEPLOY_AGL && verticalSpeedBlocksPerTick < -0.05D;
    }

    /**
     * Boards a player directly into this docked rocket when interacting with its {@code DockingPortBlockEntity}.
     */
    public boolean boardFromDockingPort(@NotNull ServerPlayer player) {
        if (this.getFlightPhase() != FlightPhase.DOCKED || !this.isAlive()) {
            return false;
        }
        if (this.isUnmanned()) {
            this.setRemoteOperator(player.getUUID());
            ServerPlayNetworking.send(player, new dev.galacticraft.mod.network.s2c.StartRocketRemotePayload(this.getId()));
            return true;
        }
        if (!player.isPassenger() && this.canAddPassenger(player)) {
            player.startRiding(this, true);
            if (!this.crewUuids.contains(player.getUUID())) {
                this.crewUuids.add(player.getUUID());
            }
            player.displayClientMessage(
                    Component.translatable("ui.galacticraft.docking_port.boarded").withStyle(ChatFormatting.GREEN),
                    true
            );
            return true;
        }
        return false;
    }

    @Override
    public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && player.isShiftKeyDown()) {
            this.openCargoInventory(serverPlayer);
            return InteractionResult.CONSUME;
        }
        if (this.autonomousLaunch && this.getFlightPhase() != FlightPhase.LANDED) {
            return InteractionResult.PASS;
        }
        if (this.isUnmanned() && player instanceof ServerPlayer serverPlayer) {
            this.setRemoteOperator(serverPlayer.getUUID());
            ServerPlayNetworking.send(serverPlayer, new dev.galacticraft.mod.network.s2c.StartRocketRemotePayload(this.getId()));
            return InteractionResult.CONSUME;
        }
        if (!player.isPassenger() && this.canAddPassenger(player)) {
            player.startRiding(this, true);
            if (!this.crewUuids.contains(player.getUUID())) {
                this.crewUuids.add(player.getUUID());
            }
            if (this.getFlightPhase() == FlightPhase.LANDED && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                        Component.literal("[FOGUETE POUSADO] [Espaço] Decolar | [F] Inventário | [Shift] Desembarcar")
                                .withStyle(ChatFormatting.AQUA),
                        true
                );
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void positionRider(@NotNull Entity passenger, @NotNull MoveFunction callback) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        double minPartY = computeMinPartY(graph);
        int seatIdx = Math.max(0, this.getPassengers().indexOf(passenger));
        List<LocalSeatOffset> seats = graph.crewSeats();
        double lx = 0.0;
        double ly = Math.max(0.35, this.getTotalHeightBlocks() - 2.0);
        double lz = 0.0;
        if (!seats.isEmpty()) {
            LocalSeatOffset seat = seats.get(Math.min(seatIdx, seats.size() - 1));
            lx = seat.x();
            // Convert pad-relative seat Y into rocket-base-local Y and seat pilot squarely inside the capsule
            ly = Math.max(0.20, (seat.y() - minPartY) - 0.65);
            lz = seat.z();
        } else if (seatIdx > 0) {
            double angle = (Math.PI * 2.0 * seatIdx) / Math.max(1, this.getPassengers().size());
            lx = Math.cos(angle) * 0.65;
            lz = Math.sin(angle) * 0.65;
        }

        // Rotate seat offset by rocket yaw/pitch/roll quaternion around rocket base
        Quaternionf rot = buildAttitudeQuaternion(this.getYawDeg(), this.getPitchDeg(), this.getRollDeg());
        Vector3f localVec = new Vector3f((float) lx, (float) ly, (float) lz);
        rot.transform(localVec);

        callback.accept(
                passenger,
                this.getX() + localVec.x,
                this.getY() + localVec.y,
                this.getZ() + localVec.z
        );
    }

    private static double computeMinPartY(RocketAssemblyGraph graph) {
        int minY = Integer.MAX_VALUE;
        for (MountedPartNode part : graph.allActiveParts()) {
            minY = Math.min(minY, part.relativePos().getY());
        }
        return minY == Integer.MAX_VALUE ? 0.0 : (double) minY;
    }

    public static @NotNull Quaternionf buildAttitudeQuaternion(float yawDeg, float pitchDeg, float rollDeg) {
        return new Quaternionf()
                .rotateY(-yawDeg * Mth.DEG_TO_RAD)
                .rotateX(pitchDeg * Mth.DEG_TO_RAD)
                .rotateZ(rollDeg * Mth.DEG_TO_RAD);
    }

    /**
     * Applies server-validated pilot control inputs received via {@link dev.galacticraft.mod.network.c2s.ModularRocketControlPayload}.
     */
    public void applyPilotControl(
            @NotNull ServerPlayer pilot,
            float pitchInput,
            float yawInput,
            float throttleDelta,
            boolean manualStage,
            boolean toggleAutopilot,
            boolean toggleLandingGear,
            boolean retroBurn,
            boolean engineCutoff
    ) {
        this.applyPilotControl(pilot, pitchInput, yawInput, throttleDelta, manualStage, toggleAutopilot, toggleLandingGear, retroBurn, engineCutoff, 0.0F, false);
    }

    public void applyPilotControl(
            @NotNull ServerPlayer pilot,
            float pitchInput,
            float yawInput,
            float throttleDelta,
            boolean manualStage,
            boolean toggleAutopilot,
            boolean toggleLandingGear,
            boolean retroBurn,
            boolean engineCutoff,
            float rollInput,
            boolean requestUndock
    ) {
        this.pilotPitchInput = Math.clamp(pitchInput, -1.0F, 1.0F);
        this.pilotYawInput = Math.clamp(yawInput, -1.0F, 1.0F);
        this.pilotRollInput = Math.clamp(rollInput, -1.0F, 1.0F);
        this.pilotThrottleDelta = Math.clamp(throttleDelta, -1.0F, 1.0F);
        this.pilotRetroBurnHeld = retroBurn;

        FlightPhase currentPhase = this.getFlightPhase();
        if (currentPhase == FlightPhase.ORBITAL_APPROACH || currentPhase == FlightPhase.DOCKING) {
            if (toggleAutopilot) {
                boolean nextAuto = !this.isDockingAutoEnabled();
                this.entityData.set(DOCKING_AUTO_ENABLED, nextAuto);
                pilot.displayClientMessage(
                        Component.translatable(nextAuto ? "ui.galacticraft.docking.auto_enabled" : "ui.galacticraft.docking.manual_enabled")
                                .withStyle(nextAuto ? ChatFormatting.GREEN : ChatFormatting.AQUA),
                        true
                );
            }
            if (toggleLandingGear) {
                this.handleManualLandingGearToggle(pilot);
            }
            if (requestUndock) {
                this.beginUndocking(pilot);
            }
            return;
        }
        if (currentPhase == FlightPhase.DOCKED || currentPhase == FlightPhase.ORBITAL_HOVER) {
            if (requestUndock || throttleDelta > 0.5F) {
                this.beginUndocking(pilot);
            }
            return;
        }
        if (currentPhase == FlightPhase.UNDOCKING) {
            return;
        }

        // Re-launch directly from a unified landed rocket when pilot holds Space!
        if (this.getFlightPhase() == FlightPhase.LANDED) {
            if (toggleLandingGear) {
                this.handleManualLandingGearToggle(pilot);
            }
            if (throttleDelta > 0.01F || retroBurn) {
                RocketAssemblyGraph graph = this.getAssemblyGraph();
                RocketStageNode active = graph.activeStage();
                boolean hasProp = active != null
                        && active.activeThrustKn() > 0.0
                        && (active.totalCurrentFuelDroplets() > 0L
                        || ModularFlightPhysics.resolvePropellant(active.propellantId()) == PropellantType.SOLID);
                if (hasProp) {
                    this.launchSurfaceY = this.getY();
                    this.maxReachedAgl = 0.0;
                    this.flightTicks = 0;
                    this.targetThrottle = 1.0F;
                    this.entityData.set(THROTTLE, 1.0F);
                    this.entityData.set(AUTOPILOT_ENABLED, true);
                    this.entityData.set(LANDING_GEAR_DEPLOYED, false);
                    this.manualLandingGearOverride = false;
                    this.entityData.set(PARACHUTES_DEPLOYED, false);
                    this.suborbitalAscentAttempt = true;
                    this.setFlightPhase(FlightPhase.ASCENT);
                    this.level().playSound(null, this.blockPosition(), GCSounds.ROCKET_IGNITE, SoundSource.NEUTRAL, 1.6F, 1.0F);
                    pilot.displayClientMessage(Component.literal("[IGNIÇÃO] Decolagem planetária iniciada!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
                } else {
                    pilot.displayClientMessage(Component.literal("[SEM PROPELENTE] Estágio ativo sem combustível ou motor para decolar!").withStyle(ChatFormatting.RED), true);
                }
            }
            return;
        }

        // Under deployed parachutes, manual flight steering & throttle are locked out (passive recovery descent)
        if (this.isParachutesDeployed()) {
            this.pilotPitchInput = 0.0F;
            this.pilotYawInput = 0.0F;
            this.pilotRetroBurnHeld = false;
            this.targetThrottle = 0.0F;
            this.entityData.set(THROTTLE, 0.0F);
            this.entityData.set(MANUAL_OVERRIDE_ACTIVE, false);
            if (toggleLandingGear) {
                this.handleManualLandingGearToggle(pilot);
            }
            return;
        }

        if (Math.abs(this.pilotPitchInput) > 0.05F || Math.abs(this.pilotYawInput) > 0.05F) {
            this.manualOverrideHoldTicks = 40;
            this.entityData.set(MANUAL_OVERRIDE_ACTIVE, true);
        }
        if (engineCutoff) {
            this.targetThrottle = 0.0F;
            this.entityData.set(THROTTLE, 0.0F);
            if (this.getFlightPhase() == FlightPhase.RETRO_DESCENT && this.isAutopilotEnabled()) {
                this.entityData.set(AUTOPILOT_ENABLED, false);
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.7F, 0.85F);
            pilot.displayClientMessage(Component.literal("[MECO] Motor cortado (0%)").withStyle(ChatFormatting.AQUA), true);
        } else if (Math.abs(throttleDelta) > 0.01F) {
            float step = throttleDelta > 0.0F ? 0.045F : 0.055F;
            this.targetThrottle = Math.clamp(this.targetThrottle + throttleDelta * step, 0.0F, 1.0F);
            if (this.getFlightPhase() == FlightPhase.RETRO_DESCENT && this.isAutopilotEnabled()) {
                this.entityData.set(AUTOPILOT_ENABLED, false);
            }
        }
        if (toggleAutopilot) {
            boolean next = !this.isAutopilotEnabled();
            this.entityData.set(AUTOPILOT_ENABLED, next);
            pilot.displayClientMessage(
                    Component.literal("[GUIDANCE] Piloto Automático: " + (next ? "ATIVO" : "MANUAL"))
                            .withStyle(next ? ChatFormatting.GREEN : ChatFormatting.GOLD),
                    true
            );
        }
        if (toggleLandingGear) {
            this.handleManualLandingGearToggle(pilot);
        }
        if (manualStage && this.level() instanceof ServerLevel serverLevel) {
            this.triggerManualStage(serverLevel, pilot);
        }
    }

    private void handleManualLandingGearToggle(ServerPlayer pilot) {
        if (this.getAssemblyGraph().hasLandingGear()) {
            boolean next = !this.isLandingGearDeployed();
            this.manualLandingGearOverride = true;
            this.entityData.set(LANDING_GEAR_DEPLOYED, next);
            this.level().playSound(null, this.blockPosition(), GCSounds.VEHICLE_GEAR_HYDRAULICS, SoundSource.NEUTRAL, 0.8F, next ? 0.9F : 1.2F);
            pilot.displayClientMessage(
                    Component.translatable(next ? "message.galacticraft.rocket.landing_gear.deployed" : "message.galacticraft.rocket.landing_gear.retracted")
                            .withStyle(next ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                    true
            );
        } else {
            pilot.displayClientMessage(
                    Component.translatable("message.galacticraft.rocket.landing_gear.missing").withStyle(ChatFormatting.YELLOW),
                    true
            );
        }
    }

    /**
     * Triggers emergency Launch Escape System (LES) abort: cuts main engines, decouples the crew
     * capsule from the booster stack, fires high-TWR (&gt; 6.0) solid escape motors for 40 ticks,
     * and auto-deploys parachutes during descent.
     */
    public boolean triggerLesAbort(@Nullable ServerPlayer initiator) {
        FlightPhase phase = this.getFlightPhase();
        if (phase == FlightPhase.LES_ABORT || phase == FlightPhase.LANDED) {
            return false;
        }
        RocketAssemblyGraph currentGraph = this.getAssemblyGraph();
        if (!currentGraph.hasLesAbort() && !hasCommandModule(currentGraph)) {
            if (initiator != null) {
                initiator.displayClientMessage(
                        Component.literal("[LES] Sem torre de escape ou cápsula habitável equipada!").withStyle(ChatFormatting.RED),
                        true
                );
            }
            return false;
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            // Spawn jettisoned lower booster stack behind the escaping capsule
            List<MountedPartNode> boosterParts = collectNonCapsuleParts(currentGraph);
            if (!boosterParts.isEmpty()) {
                Vec3 boosterVel = this.getDeltaMovement().add(0.0, -0.15, 0.0);
                DetachedStageEntity jettisoned = DetachedStageEntity.create(
                        serverLevel,
                        this.position(),
                        boosterVel,
                        boosterParts,
                        DetachedStageEntity.SeparationKind.LES_JETTISONED_BOOSTER,
                        this.getPitchDeg(),
                        this.getYawDeg(),
                        this.getRollDeg(),
                        1.2F,
                        0.4F,
                        0.8F,
                        0.0,
                        this.originTerminalPos
                );
                serverLevel.addFreshEntity(jettisoned);
            }

            // Trim active vehicle to command capsule only
            RocketAssemblyGraph capsuleOnly = currentGraph.forLesAbortCapsule();
            this.setAssemblyGraph(capsuleOnly);
            this.setFlightPhase(FlightPhase.LES_ABORT);
            this.lesBurnTicksRemaining = ModularFlightPhysics.LES_ABORT_BURN_TICKS;
            this.entityData.set(THROTTLE, 1.0F);
            this.entityData.set(CAMERA_SHAKE, 1.0F);
            this.entityData.set(ACTIVE_FAILURE_MASK, LaunchFailureEngine.FAILURE_NONE);

            serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.6F, 1.35F);
            serverLevel.playSound(null, this.blockPosition(), GCSounds.ROCKET_IGNITE, SoundSource.NEUTRAL, 1.4F, 1.4F);
            this.broadcastCrewMessage(
                    Component.literal("[LES ABORT] Cápsula ejetada! Motores de escape ativos (TWR > 6.0)!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
            );
            return true;
        }
        return false;
    }

    /**
     * Triggers manual staging (drops radial boosters first, or initiates hot-staging/in-line staging).
     */
    public boolean triggerManualStage(@NotNull ServerLevel serverLevel, @Nullable ServerPlayer pilot) {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        RocketStageNode active = graph.activeStage();
        if (active == null) {
            return false;
        }
        // First detach any remaining radial booster groups on the active stage
        List<String> activeGroupIds = new ArrayList<>();
        for (RadialBoosterGroup group : active.radialGroups()) {
            if (!group.decoupled()) {
                activeGroupIds.add(group.groupId());
            }
        }
        if (!activeGroupIds.isEmpty()) {
            this.detachRadialBoosterGroup(serverLevel, active, activeGroupIds.get(0));
            return true;
        }
        // Otherwise stage the active core stage if an upper stage exists
        if (graph.activeStages().size() > 1) {
            if (active.hotStaging() && this.getFlightPhase() != FlightPhase.HOT_STAGING) {
                this.beginHotStaging(serverLevel);
            } else {
                this.decoupleActiveStage(serverLevel, active);
            }
            return true;
        }
        if (pilot != null) {
            pilot.displayClientMessage(Component.literal("[STAGING] Último estágio ativo.").withStyle(ChatFormatting.YELLOW), true);
        }
        return false;
    }

    @Override
    public void tick() {
        this.pitchDegO = this.getPitchDeg();
        this.yawDegO = this.getYawDeg();
        this.rollDegO = this.getRollDeg();
        super.tick();
        this.flightTicks++;

        if (this.level().isClientSide) {
            this.spawnClientFlightParticles();
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel) || this.crashed) {
            return;
        }

        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(serverLevel);
        double ambientPa = ModularFlightPhysics.computeAmbientPressureAtm(env, this.getY(), this.launchSurfaceY);
        double rho = ModularFlightPhysics.computeAirDensityKgM3(ambientPa, env.meanTempKelvin());
        double speedMs = this.getDeltaMovement().length() * 20.0;
        double dynamicQ = ModularFlightPhysics.computeDynamicPressurePa(rho, speedMs);

        this.entityData.set(AMBIENT_PRESSURE_ATM, (float) ambientPa);
        this.entityData.set(DYNAMIC_PRESSURE_PA, (float) dynamicQ);
        this.maxReachedAgl = Math.max(this.maxReachedAgl, Math.max(0.0, this.getY() - this.launchSurfaceY));

        // Track crew UUIDs and run autonomous 60-tick passenger watchdog
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof ServerPlayer sp && !this.crewUuids.contains(sp.getUUID())) {
                this.crewUuids.add(sp.getUUID());
            }
        }
        this.tickPassengerWatchdog(serverLevel);

        if (this.manualOverrideHoldTicks > 0) {
            this.manualOverrideHoldTicks--;
            if (this.manualOverrideHoldTicks == 0) {
                this.entityData.set(MANUAL_OVERRIDE_ACTIVE, false);
            }
        }

        FlightPhase phase = this.getFlightPhase();
        if (phase == FlightPhase.LANDED) {
            this.entityData.set(THROTTLE, 0.0F);
            this.entityData.set(CAMERA_SHAKE, 0.0F);
            this.entityData.set(CURRENT_TWR, 0.0F);
            this.entityData.set(CURRENT_G_LOAD, (float) env.gravityG());
            Vec3 settle = new Vec3(0.0, this.onGround() ? 0.0 : -0.06, 0.0);
            this.setDeltaMovement(settle);
            this.move(MoverType.SELF, settle);
            this.syncChildHitboxes(serverLevel);
            this.pilotPitchInput = 0.0F;
            this.pilotYawInput = 0.0F;
            return;
        }

        if (phase == FlightPhase.ORBITAL_APPROACH || phase == FlightPhase.DOCKING) {
            this.tickOrbitalDocking(serverLevel);
            this.syncChildHitboxes(serverLevel);
            this.pilotPitchInput *= 0.5F;
            this.pilotYawInput *= 0.5F;
            this.pilotRollInput *= 0.5F;
            this.pilotThrottleDelta *= 0.5F;
            return;
        }
        if (phase == FlightPhase.DOCKED) {
            this.tickDocked(serverLevel);
            this.syncChildHitboxes(serverLevel);
            return;
        }
        if (phase == FlightPhase.UNDOCKING) {
            this.tickUndocking(serverLevel);
            this.syncChildHitboxes(serverLevel);
            return;
        }
        if (phase == FlightPhase.ORBITAL_HOVER) {
            this.tickOrbitalHover(serverLevel);
            this.syncChildHitboxes(serverLevel);
            return;
        }

        switch (phase) {
            case ASCENT, HOT_STAGING -> this.tickPoweredAscent(serverLevel, env, ambientPa, dynamicQ, phase == FlightPhase.HOT_STAGING);
            case LES_ABORT -> this.tickLesAbort(serverLevel, env, ambientPa);
            case RETRO_DESCENT -> this.tickRetroDescent(serverLevel, env, ambientPa);
            case COASTING -> this.tickCoasting(serverLevel, env, ambientPa);
            default -> this.setDeltaMovement(Vec3.ZERO);
        }
        this.syncChildHitboxes(serverLevel);

        // Apply active failure consequences (Cabin breach suffocation, fuel leak, flameout)
        this.tickActiveFailures(serverLevel, env);

        Vec3 preMove = this.getDeltaMovement();
        this.lastVerticalSpeedBlocksPerTick = preMove.y;
        this.moveWithHangarClearance(serverLevel, preMove);

        // Post-move touchdown / crash resolution (respecting 20-tick liftoff crash-arming delay on ascent)
        if (this.flightTicks > CRASH_ARM_DELAY_TICKS || phase == FlightPhase.RETRO_DESCENT) {
            this.checkTouchdownOrCrash(serverLevel, preMove);
        }

        // Reset one-tick pilot inputs
        this.pilotPitchInput *= 0.5F;
        this.pilotYawInput *= 0.5F;
    }

    private void moveWithHangarClearance(ServerLevel serverLevel, Vec3 preMove) {
        FlightPhase phase = this.getFlightPhase();
        boolean ascending = preMove.y > 0.0
                && (phase == FlightPhase.ASCENT
                || phase == FlightPhase.HOT_STAGING
                || phase == FlightPhase.LES_ABORT
                || phase == FlightPhase.COASTING);
        if (ascending) {
            // Check whether solid non-hangar terrain obstructs the nose centerline; bypass hangar gantry/crane proxies cleanly!
            boolean blockedByNaturalCeiling = false;
            BlockPos noseCheck = BlockPos.containing(this.getX() + preMove.x, this.getY() + this.getTotalHeightBlocks() + preMove.y, this.getZ() + preMove.z);
            if (serverLevel.isInWorldBounds(noseCheck) && serverLevel.isLoaded(noseCheck)) {
                var state = serverLevel.getBlockState(noseCheck);
                if (!state.isAir()
                        && !state.getCollisionShape(serverLevel, noseCheck).isEmpty()
                        && !(state.getBlock() instanceof AbstractBoundsProxyBlock)
                        && !(state.getBlock() instanceof HangarTerminalBlock)
                        && !(state.getBlock() instanceof ModularRocketPartBlock)) {
                    blockedByNaturalCeiling = true;
                }
            }
            if (!blockedByNaturalCeiling) {
                this.setPos(this.getX() + preMove.x, this.getY() + preMove.y, this.getZ() + preMove.z);
                this.setOnGround(false);
                this.horizontalCollision = false;
                this.verticalCollision = false;
                return;
            }
        }
        this.move(MoverType.SELF, preMove);
    }

    private void tickPassengerWatchdog(ServerLevel serverLevel) {
        FlightPhase phase = this.getFlightPhase();
        if (phase == FlightPhase.LANDED || phase == FlightPhase.DOCKED || phase == FlightPhase.ORBITAL_HOVER) {
            return;
        }
        if (!this.getPassengers().isEmpty()) {
            this.emptyWatchdogTicks = 0;
            this.watchdogBeaconSent = false;
            return;
        }
        // Autonomous pad-to-pad launches and unmanned vehicles (0 crew seats) fly without a pilot
        if (this.autonomousLaunch || this.getAssemblyGraph().crewSeats().isEmpty()) {
            this.emptyWatchdogTicks = 0;
            this.watchdogBeaconSent = false;
            return;
        }
        // Try to remount any disconnected/reconnected crew member within range
        for (UUID uuid : this.crewUuids) {
            if (serverLevel.getPlayerByUUID(uuid) instanceof ServerPlayer sp
                    && sp.isAlive()
                    && !sp.isPassenger()
                    && sp.distanceToSqr(this) <= 64.0 * 64.0) {
                sp.startRiding(this, true);
                this.emptyWatchdogTicks = 0;
                this.watchdogBeaconSent = false;
                return;
            }
        }
        if (this.crewUuids.isEmpty()) {
            // Unmanned probe flight — no watchdog needed
            return;
        }
        this.emptyWatchdogTicks++;
        if (this.emptyWatchdogTicks >= PASSENGER_WATCHDOG_TICKS && phase != FlightPhase.RETRO_DESCENT && phase != FlightPhase.LES_ABORT) {
            this.entityData.set(THROTTLE, 0.0F);
            this.targetThrottle = 0.0F;
            double groundY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition().getX(), this.blockPosition().getZ());
            double agl = Math.max(0.0, this.getY() - groundY);
            if (agl <= AUTO_PARACHUTE_DEPLOY_AGL) {
                this.entityData.set(PARACHUTES_DEPLOYED, true);
            }
            this.entityData.set(LANDING_GEAR_DEPLOYED, this.getAssemblyGraph().hasLandingGear());
            this.setFlightPhase(FlightPhase.RETRO_DESCENT);
            if (!this.watchdogBeaconSent) {
                this.watchdogBeaconSent = true;
                String msg = String.format(Locale.ROOT,
                        "[WATCHDOG] Nave sem tripulação a bordo! Descida balística de recuperação iniciada em (%d, %d, %d).",
                        this.blockPosition().getX(), this.blockPosition().getY(), this.blockPosition().getZ());
                for (UUID uuid : this.crewUuids) {
                    if (serverLevel.getPlayerByUUID(uuid) instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.YELLOW), false);
                    }
                }
            }
        }
    }

    private void tickPoweredAscent(
            ServerLevel serverLevel,
            PlanetaryEnvironment env,
            double ambientPa,
            double dynamicQ,
            boolean isHotStaging
    ) {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        RocketStageNode activeStage = graph.activeStage();
        if (activeStage == null) {
            this.setFlightPhase(FlightPhase.COASTING);
            return;
        }

        // Auto fairing jettison when P_a < 0.05 atm (Y >= 400 Overworld, Y >= 250 Mars)
        if (ModularFlightPhysics.shouldAutoJettisonFairings(graph, env, this.getY(), this.launchSurfaceY)) {
            this.jettisonFairings(serverLevel);
            graph = this.getAssemblyGraph();
            activeStage = graph.activeStage();
            if (activeStage == null) {
                return;
            }
        }

        // Hot-staging pre-ignition countdown (30 ticks = 1.50s)
        if (isHotStaging) {
            int rem = Math.max(0, this.getHotStageTicks() - 1);
            this.entityData.set(HOT_STAGE_TICKS, rem);
            if (rem == 0) {
                this.decoupleActiveStage(serverLevel, activeStage);
                this.setFlightPhase(FlightPhase.ASCENT);
                graph = this.getAssemblyGraph();
                activeStage = graph.activeStage();
                if (activeStage == null) {
                    return;
                }
            }
        }

        // Determine effective throttle: Max-Q auto-throttle when autopilot active (never dip below TWR 1.25)
        float requestedThrottle = this.isAutopilotEnabled() && !this.isManualOverrideActive()
                ? ModularFlightPhysics.computeMaxQAutoThrottle(env, this.getY(), this.launchSurfaceY, dynamicQ, this.targetThrottle)
                : this.targetThrottle;
        if (requestedThrottle < this.targetThrottle && this.getCurrentTwr() > 0.01F && this.getThrottle() > 0.01F) {
            float fullTwrEst = this.getCurrentTwr() / this.getThrottle();
            if (fullTwrEst > 0.01F) {
                float minThrottleForClimb = Math.clamp(1.25F / fullTwrEst, 0.0F, this.targetThrottle);
                requestedThrottle = Math.max(requestedThrottle, minThrottleForClimb);
            }
        }
        this.entityData.set(THROTTLE, requestedThrottle);

        // Execute per-tick propulsion & Asparagus crossfeed drain
        boolean enforceBipropellant = !dev.galacticraft.mod.content.rocket.physics.PropellantType.isEasySimplifiedMode(
                dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(serverLevel).getDifficulty()
        ) && activeStage.oxidizerCapacityDroplets() > 0L;
        ModularFlightPhysics.PropulsionTickResult propRes = ModularFlightPhysics.stepStagePropulsion(
                activeStage,
                ambientPa,
                requestedThrottle,
                isHotStaging,
                this.ascentFuelMultiplier,
                enforceBipropellant
        );
        graph = graph.withUpdatedStage(propRes.updatedStage());
        this.setAssemblyGraphFuelOnly(graph);

        // If hot-staging, add upper stage pre-ignition thrust so acceleration stays >= +1.0G
        double effectiveThrustKn = propRes.totalThrustKn();
        if (isHotStaging && graph.activeStages().size() > 1) {
            RocketStageNode upper = graph.activeStages().get(1);
            for (MountedPartNode part : upper.coreParts()) {
                effectiveThrustKn += ModularFlightPhysics.computeAtmosphericThrustKn(part, ambientPa, 0.85, 0.0);
            }
        }

        // Apply Flameout thrust oscillation if active (Failure Mode 4)
        if ((this.getActiveFailureMask() & LaunchFailureEngine.FAILURE_ENGINE_FLAMEOUT) != 0) {
            effectiveThrustKn *= LaunchFailureEngine.computeFlameoutThrustFactor(this.flameoutTicks);
        }

        // Vacuum nozzle over-expansion hazard (warn pilot, without artificial blowout stall when TWR > 1.0)
        if (propRes.vacuumNozzleOverexpansion()) {
            this.vacuumOverexpansionTicks++;
            this.addFailureFlag(LaunchFailureEngine.FAILURE_VACUUM_NOZZLE);
            if (this.vacuumOverexpansionTicks == 1) {
                this.broadcastCrewMessage(
                        Component.literal("[ALERTA] Bocal de vácuo em alta pressão (" + String.format(Locale.ROOT, "%.2f", ambientPa) + " atm)! Eficiência reduzida na atmosfera.").withStyle(ChatFormatting.YELLOW)
                );
            }
        } else {
            this.vacuumOverexpansionTicks = Math.max(0, this.vacuumOverexpansionTicks - 2);
        }

        // Attitude & TVC gimbal: Automatic Gravity Turn by default + manual WASD override
        float currentPitch = this.getPitchDeg();
        float currentYaw = this.getYawDeg();
        float tvcPitch;
        float tvcYaw;

        if (this.isManualOverrideActive() || !this.isAutopilotEnabled()) {
            float deltaPitch = this.pilotPitchInput * 1.4F;
            float deltaYaw = this.pilotYawInput * 1.8F;
            currentPitch = Mth.clamp(currentPitch + deltaPitch, -65.0F, 65.0F);
            currentYaw = (currentYaw + deltaYaw) % 360.0F;
            tvcPitch = Mth.clamp(this.pilotPitchInput * 10.0F, -12.0F, 12.0F);
            tvcYaw = Mth.clamp(this.pilotYawInput * 10.0F, -12.0F, 12.0F);
        } else {
            float targetPitch = ModularFlightPhysics.computeAutoGravityTurnPitchDeg(
                    this.getY(), this.launchSurfaceY, graph.totalHeightBlocks());
            float err = targetPitch - currentPitch;
            currentPitch += Mth.clamp(err * 0.08F, -0.8F, 0.8F);
            tvcPitch = Mth.clamp(err * 0.65F, -8.0F, 8.0F);
            tvcYaw = 0.0F;
        }

        // Flameout adds asymmetric tumbling torque
        if ((this.getActiveFailureMask() & LaunchFailureEngine.FAILURE_ENGINE_FLAMEOUT) != 0) {
            currentPitch = Mth.clamp(currentPitch + (serverLevel.random.nextFloat() - 0.5F) * 4.5F, -80.0F, 80.0F);
            this.entityData.set(ROLL_DEG, (this.getRollDeg() + 4.5F) % 360.0F);
        }

        this.entityData.set(PITCH_DEG, currentPitch);
        this.entityData.set(YAW_DEG, currentYaw);
        this.entityData.set(TVC_PITCH_DEG, tvcPitch);
        this.entityData.set(TVC_YAW_DEG, tvcYaw);

        // Compute kinematic acceleration from TWR and gravity
        double wetMassKg = Math.max(200.0, ModularFlightPhysics.computeTotalWetMassKg(graph));
        double twr = env.gravityG() > 0.001
                ? (effectiveThrustKn * 1000.0) / (wetMassKg * env.gravityG() * PlanetaryEnvironment.STANDARD_GRAVITY_MS2)
                : (effectiveThrustKn * 1000.0) / (wetMassKg * PlanetaryEnvironment.STANDARD_GRAVITY_MS2);
        double netAccelG = Math.max(-env.gravityG(), (effectiveThrustKn * 1000.0) / (wetMassKg * PlanetaryEnvironment.STANDARD_GRAVITY_MS2) - env.gravityG());
        this.entityData.set(CURRENT_TWR, (float) twr);
        this.entityData.set(CURRENT_G_LOAD, (float) Math.max(0.0, (effectiveThrustKn * 1000.0) / (wetMassKg * PlanetaryEnvironment.STANDARD_GRAVITY_MS2)));

        // Thrust direction vector from pitch & yaw (pitch=0 is straight +Y)
        float pitchRad = currentPitch * Mth.DEG_TO_RAD;
        float yawRad = currentYaw * Mth.DEG_TO_RAD;
        double dirY = Math.cos(pitchRad);
        double horiz = Math.sin(pitchRad);
        double dirX = -Math.sin(yawRad) * horiz;
        double dirZ = Math.cos(yawRad) * horiz;

        // Realistic progressive ascent integration: net vertical acceleration scales with (TWR - 1.0) * g,
        // producing a smooth liftoff off the clamps whenever TWR > 1.0, realistic gravity losses at marginal TWR,
        // and a 30-46s orbital ascent where fuel visibly drains to ~5-20% remaining on an SSTO
        double effectiveTwr = Math.max(twr, effectiveThrustKn > 0.0 ? 1.03 : 0.0);
        double gravityStep = env.gravityG() * 0.012;
        double effectiveAccelG = (effectiveThrustKn * 1000.0) / (wetMassKg * PlanetaryEnvironment.STANDARD_GRAVITY_MS2);
        double ramp = Math.min(1.0, 0.35 + 0.65 * (this.flightTicks / 60.0));
        double netG = Math.max(0.03, effectiveTwr - 1.0) * ramp;
        double accelStep = env.gravityG() > 0.001
                ? Math.min(0.075, netG * gravityStep)
                : Math.min(0.075, Math.max(0.0, effectiveAccelG * 0.014));
        double dragFactor = 1.0 - Math.min(0.018, ambientPa * 0.008);

        Vec3 vel = this.getDeltaMovement();
        double vx = (vel.x + dirX * accelStep * 0.35) * dragFactor;
        double vy = (vel.y + dirY * accelStep) * dragFactor;
        double vz = (vel.z + dirZ * accelStep * 0.35) * dragFactor;
        // Clamp terminal vertical speed so chunk streaming & rendering stay butter-smooth
        vy = Mth.clamp(vy, -2.5, 2.55);
        vx = Mth.clamp(vx, -1.2, 1.2);
        vz = Mth.clamp(vz, -1.2, 1.2);
        this.setDeltaMovement(vx, vy, vz);

        // Camera shake intensity: strong during tower clear (T+0..T+5s) and Max-Q
        float liftoffShake = this.flightTicks < 100 ? (1.0F - this.flightTicks / 100.0F) * 0.85F : 0.0F;
        float maxQShake = (float) Math.clamp(dynamicQ / ModularFlightPhysics.MAX_Q_DYNAMIC_PRESSURE_PA, 0.0, 1.0) * 0.55F;
        float flameoutShake = (this.getActiveFailureMask() & LaunchFailureEngine.FAILURE_ENGINE_FLAMEOUT) != 0 ? 0.75F : 0.0F;
        this.entityData.set(CAMERA_SHAKE, Math.min(1.0F, Math.max(liftoffShake, Math.max(maxQShake, flameoutShake))));

        // Evaluate Weibull in-flight failure checkpoints (Max-Q & Vacuum transition)
        this.evaluateInFlightWeibullChecks(serverLevel, env, ambientPa, dynamicQ);

        // Auto-staging: radial boosters first (Korolev Cross!, never inside the launch tower on tick 1..9), then hot-staging / in-line staging
        if (this.isAutopilotEnabled()) {
            if (this.flightTicks >= 10 && !propRes.depletedRadialGroupIds().isEmpty()) {
                for (String groupId : propRes.depletedRadialGroupIds()) {
                    this.detachRadialBoosterGroup(serverLevel, propRes.updatedStage(), groupId);
                }
            }
            if (propRes.coreDepleted() && !isHotStaging) {
                RocketAssemblyGraph refreshed = this.getAssemblyGraph();
                if (refreshed.activeStages().size() > 1) {
                    RocketStageNode current = refreshed.activeStage();
                    if (current != null && current.hotStaging()) {
                        this.beginHotStaging(serverLevel);
                    } else if (current != null) {
                        this.decoupleActiveStage(serverLevel, current);
                    }
                } else {
                    // All fuel exhausted on final stage -> coast
                    this.setFlightPhase(FlightPhase.COASTING);
                    this.entityData.set(THROTTLE, 0.0F);
                    this.broadcastCrewMessage(
                            Component.literal("[MECO SUBORBITAL] Combustível esgotado antes da órbita — paraquedas de emergência armados para retorno seguro!").withStyle(ChatFormatting.AQUA)
                    );
                }
            }
        }

        // Trigger advancements
        if (this.flightTicks == 5) {
            for (Entity passenger : this.getPassengers()) {
                if (passenger instanceof ServerPlayer sp) {
                    sp.awardStat(GCStats.LAUNCH_ROCKET);
                    GCTriggers.LAUNCH_ROCKET.trigger(sp);
                    FlightTelemetryEngine.onRocketAscent(serverLevel, sp);
                }
            }
        }

        // Orbital escape boundary (Y >= 1200) -> Open Celestial Screen!
        if (this.getY() >= Constant.ESCAPE_HEIGHT) {
            this.handleOrbitalEscape(serverLevel);
        }
    }

    private void tickLesAbort(ServerLevel serverLevel, PlanetaryEnvironment env, double ambientPa) {
        Vec3 vel = this.getDeltaMovement();
        if (this.lesBurnTicksRemaining > 0) {
            this.lesBurnTicksRemaining--;
            // High-TWR (> 6.0) solid escape thrust pulling capsule upward and slightly laterally clear of booster
            double escapeAccel = 0.24;
            this.setDeltaMovement(vel.x * 0.96 + 0.04, Math.min(1.6, vel.y + escapeAccel), vel.z * 0.96);
            this.entityData.set(CURRENT_TWR, (float) ModularFlightPhysics.LES_ABORT_MIN_TWR);
            this.entityData.set(CURRENT_G_LOAD, (float) ModularFlightPhysics.LES_ABORT_MIN_TWR);
            this.entityData.set(CAMERA_SHAKE, 0.85F);
            this.entityData.set(THROTTLE, 1.0F);
            return;
        }
        // Escape burn finished: coast over apogee then auto-deploy parachutes only within 300 blocks AGL
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(CAMERA_SHAKE, 0.05F);
        double groundY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition().getX(), this.blockPosition().getZ());
        double agl = Math.max(0.0, this.getY() - groundY);
        this.entityData.set(AGL_BLOCKS, (float) agl);
        double gravityStep = env.gravityG() * 0.032;
        if (!this.isParachutesDeployed() && shouldAutoDeployParachute(agl, vel.y)) {
            this.entityData.set(PARACHUTES_DEPLOYED, true);
        }
        if (this.isParachutesDeployed()) {
            this.entityData.set(PITCH_DEG, this.getPitchDeg() * 0.88F);
            this.entityData.set(ROLL_DEG, this.getRollDeg() * 0.88F);
            // Safe parachute terminal speed <= 3.6 m/s (0.18 blocks/tick, safely under 5.0 m/s touchdown limit)
            this.setDeltaMovement(vel.x * 0.90, Math.max(vel.y - gravityStep, -0.18), vel.z * 0.90);
        } else {
            this.setDeltaMovement(vel.x * 0.97, Math.max(vel.y - gravityStep, -1.85), vel.z * 0.97);
        }
    }

    private void tickRetroDescent(ServerLevel serverLevel, PlanetaryEnvironment env, double ambientPa) {
        if (this.autonomousLaunch && this.autonomousTargetPadCenter != null) {
            this.tickAutonomousPadDescent(serverLevel, env, ambientPa);
            return;
        }
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        double groundY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition().getX(), this.blockPosition().getZ());
        double agl = Math.max(0.0, this.getY() - groundY);
        this.entityData.set(AGL_BLOCKS, (float) agl);

        Vec3 vel = this.getDeltaMovement();
        // Realistic planet-scaled descent gravity (Moon ~0.006/t, Mars ~0.011/t, Earth ~0.026/t)
        double gravityStep = Math.max(0.005, env.gravityG() * 0.026);
        double nextVy = vel.y - gravityStep;

        boolean hasParachutes = this.isParachutesDeployed() || hasParachutePart(graph);
        if (hasParachutes && env.pressureAtm() >= 0.05 && shouldAutoDeployParachute(agl, vel.y)) {
            this.entityData.set(PARACHUTES_DEPLOYED, true);
        }

        // Passive circular parachute descent: self-level vertically, kill engines, ignore WASD/throttle steering!
        if (this.isParachutesDeployed()) {
            this.pilotPitchInput = 0.0F;
            this.pilotYawInput = 0.0F;
            this.pilotRetroBurnHeld = false;
            this.targetThrottle = 0.0F;
            this.entityData.set(PITCH_DEG, this.getPitchDeg() * 0.85F);
            this.entityData.set(ROLL_DEG, this.getRollDeg() * 0.85F);
            this.entityData.set(TVC_PITCH_DEG, 0.0F);
            this.entityData.set(TVC_YAW_DEG, 0.0F);
            this.entityData.set(THROTTLE, 0.0F);
            this.entityData.set(CAMERA_SHAKE, 0.0F);
            this.entityData.set(CURRENT_TWR, 0.0F);
            this.entityData.set(CURRENT_G_LOAD, 0.0F);
            if (graph.hasLandingGear() && agl <= 120.0 && !this.isLandingGearDeployed() && !this.manualLandingGearOverride) {
                this.entityData.set(LANDING_GEAR_DEPLOYED, true);
            }
            this.setDeltaMovement(vel.x * 0.90, Math.max(nextVy, -0.20), vel.z * 0.90);
            return;
        }

        // Attitude control for propulsive landing minigame (when NOT under parachutes): WASD tilts rocket smoothly
        float nextPitch = Mth.clamp(this.getPitchDeg() * 0.86F + this.pilotPitchInput * 1.4F, -22.0F, 22.0F);
        float nextRoll = Mth.clamp(this.getRollDeg() * 0.86F - this.pilotYawInput * 1.4F, -22.0F, 22.0F);
        this.entityData.set(PITCH_DEG, nextPitch);
        this.entityData.set(ROLL_DEG, nextRoll);
        this.entityData.set(TVC_PITCH_DEG, Mth.clamp(this.pilotPitchInput * 8.0F, -10.0F, 10.0F));
        this.entityData.set(TVC_YAW_DEG, Mth.clamp(this.pilotYawInput * 8.0F, -10.0F, 10.0F));

        RocketStageNode activeStage = graph.activeStage();
        double wetMassKg = Math.max(200.0, ModularFlightPhysics.computeTotalWetMassKg(graph));
        double maxStageThrustKn = activeStage != null ? activeStage.activeThrustKn() : 0.0;
        boolean hasRetroPropellant = activeStage != null
                && (activeStage.totalCurrentFuelDroplets() > 0L || ModularFlightPhysics.resolvePropellant(activeStage.propellantId()) == PropellantType.SOLID)
                && maxStageThrustKn > 0.0;

        // Compute exact Hover Throttle (where TWR == 1.0) and Suicide Burn braking window for Landing HUD
        double weightKn = (wetMassKg * Math.max(0.05, env.gravityG()) * PlanetaryEnvironment.STANDARD_GRAVITY_MS2) / 1000.0;
        float hoverThrottle = maxStageThrustKn > 0.0
                ? (float) Math.clamp(weightKn / maxStageThrustKn, 0.08, 0.85)
                : 0.50F;
        // Max net upward braking deceleration at 100% throttle (blocks/tick^2)
        double maxBrakingStep = Math.max(0.018, gravityStep * ((1.0 / Math.max(0.12, hoverThrottle)) - 1.0));
        double currentDownSpeed = Math.max(0.0, -vel.y);
        float suicideBurnAlt = (float) Math.clamp((currentDownSpeed * currentDownSpeed) / (2.0 * Math.max(0.008, maxBrakingStep * 0.72)) + 6.0, 4.0, 260.0);

        this.entityData.set(HOVER_THROTTLE, hoverThrottle);
        this.entityData.set(SUICIDE_BURN_ALT, suicideBurnAlt);

        // Determine effective throttle: manual minigame (full 0..100% + X cutoff) vs optional Autopilot (Shift+G)
        float effectiveThrottle;
        if (this.isAutopilotEnabled()) {
            if (graph.hasLandingGear() && agl <= 120.0 && !this.isLandingGearDeployed() && !this.manualLandingGearOverride) {
                this.entityData.set(LANDING_GEAR_DEPLOYED, true);
            }
            if (!hasRetroPropellant) {
                effectiveThrottle = 0.0F;
            } else if (agl <= suicideBurnAlt + 12.0 || vel.y < -0.55) {
                double targetVy = agl <= 22.0 ? -0.11 : (agl <= 55.0 ? -0.22 : -0.40);
                double err = targetVy - vel.y; // positive means falling too fast -> need more throttle
                effectiveThrottle = (float) Math.clamp(hoverThrottle + err * 2.4, 0.0, 1.0);
            } else {
                effectiveThrottle = 0.0F;
            }
            this.targetThrottle = effectiveThrottle;
        } else {
            effectiveThrottle = hasRetroPropellant ? Math.clamp(this.targetThrottle, 0.0F, 1.0F) : 0.0F;
        }

        if (effectiveThrottle > 0.005F && hasRetroPropellant && activeStage != null) {
            boolean enforceBipropellant = !dev.galacticraft.mod.content.rocket.physics.PropellantType.isEasySimplifiedMode(
                    dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(serverLevel).getDifficulty()
            ) && activeStage.oxidizerCapacityDroplets() > 0L;
            ModularFlightPhysics.PropulsionTickResult res = ModularFlightPhysics.stepStagePropulsion(
                    activeStage, ambientPa, effectiveThrottle, false, 1.0, enforceBipropellant);
            this.setAssemblyGraphFuelOnly(graph.withUpdatedStage(res.updatedStage()));
            this.entityData.set(THROTTLE, effectiveThrottle);
            this.entityData.set(CAMERA_SHAKE, effectiveThrottle * 0.28F);

            // Real proportional thrust acceleration: throttle == hoverThrottle hovers, > hover brakes/climbs, < hover descends!
            double thrustAccel = gravityStep * (effectiveThrottle / Math.max(0.10, hoverThrottle));
            double cosTilt = Math.cos(Math.toRadians(Math.hypot(nextPitch, nextRoll)));
            nextVy = vel.y + (thrustAccel * cosTilt) - gravityStep;
            double effectiveTwr = effectiveThrottle / Math.max(0.10, hoverThrottle);
            this.entityData.set(CURRENT_TWR, (float) effectiveTwr);
            this.entityData.set(CURRENT_G_LOAD, (float) (effectiveTwr * Math.max(0.05, env.gravityG())));
        } else {
            this.entityData.set(THROTTLE, 0.0F);
            this.entityData.set(CAMERA_SHAKE, 0.0F);
            this.entityData.set(CURRENT_TWR, 0.0F);
            this.entityData.set(CURRENT_G_LOAD, 0.0F);
        }

        nextVy = Mth.clamp(nextVy, -1.65, 0.85);
        // Horizontal RCS / tilted-thrust steering so the player can align smoothly over flat terrain
        double thrustLateralBoost = 1.0 + effectiveThrottle * 1.4;
        double steerX = this.pilotYawInput * 0.022 * thrustLateralBoost;
        double steerZ = this.pilotPitchInput * 0.022 * thrustLateralBoost;
        this.setDeltaMovement(
                Mth.clamp(vel.x * 0.92 + steerX, -0.65, 0.65),
                nextVy,
                Mth.clamp(vel.z * 0.92 + steerZ, -0.65, 0.65)
        );
    }

    private void tickAutonomousPadDescent(ServerLevel serverLevel, PlanetaryEnvironment env, double ambientPa) {
        BlockPos padCenter = this.autonomousTargetPadCenter;
        if (padCenter == null) {
            return;
        }
        if (this.flightTicks <= 1 || (this.flightTicks % 20) == 0 || this.activeArrivalTicketChunk == null) {
            this.refreshAutonomousArrivalTicket(serverLevel, padCenter);
        }

        RocketAssemblyGraph graph = this.getAssemblyGraph();
        double targetX = padCenter.getX() + 0.5;
        double targetZ = padCenter.getZ() + 0.5;
        double padTopY = padCenter.getY() + 1.0;
        double agl = Math.max(0.0, this.getY() - padTopY);
        this.entityData.set(AGL_BLOCKS, (float) agl);
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(ROLL_DEG, 0.0F);
        this.entityData.set(TVC_PITCH_DEG, 0.0F);
        this.entityData.set(TVC_YAW_DEG, 0.0F);
        this.entityData.set(PARACHUTES_DEPLOYED, false);

        if (graph.hasLandingGear() && agl <= 80.0 && !this.isLandingGearDeployed()) {
            this.entityData.set(LANDING_GEAR_DEPLOYED, true);
        }

        double targetVy;
        float visualThrottle;
        if (agl > 120.0) {
            targetVy = -1.55;
            visualThrottle = 0.0F;
        } else if (agl > 30.0) {
            targetVy = -0.35;
            visualThrottle = 0.65F;
        } else {
            targetVy = -0.14;
            visualThrottle = 0.45F;
        }

        Vec3 vel = this.getDeltaMovement();
        double nextVy = Mth.lerp(0.28, vel.y, targetVy);
        double nextVx = Mth.clamp((targetX - this.getX()) * 0.25, -0.35, 0.35);
        double nextVz = Mth.clamp((targetZ - this.getZ()) * 0.25, -0.35, 0.35);

        if (visualThrottle > 0.05F) {
            RocketStageNode activeStage = graph.activeStage();
            if (activeStage != null && activeStage.totalCurrentFuelDroplets() > 0L) {
                boolean enforceBipropellant = !dev.galacticraft.mod.content.rocket.physics.PropellantType.isEasySimplifiedMode(
                        dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(serverLevel).getDifficulty()
                ) && activeStage.oxidizerCapacityDroplets() > 0L;
                ModularFlightPhysics.PropulsionTickResult res = ModularFlightPhysics.stepStagePropulsion(
                        activeStage, ambientPa, visualThrottle * 0.25F, false, 1.0, enforceBipropellant);
                this.setAssemblyGraphFuelOnly(graph.withUpdatedStage(res.updatedStage()));
            }
            this.entityData.set(THROTTLE, visualThrottle);
            this.entityData.set(CAMERA_SHAKE, visualThrottle * 0.22F);
            this.entityData.set(CURRENT_TWR, 1.0F + visualThrottle * 0.35F);
            this.entityData.set(CURRENT_G_LOAD, (float) Math.max(0.15, env.gravityG()));
        } else {
            this.entityData.set(THROTTLE, 0.0F);
            this.entityData.set(CAMERA_SHAKE, 0.0F);
            this.entityData.set(CURRENT_TWR, 0.0F);
            this.entityData.set(CURRENT_G_LOAD, 0.0F);
        }

        this.setDeltaMovement(nextVx, nextVy, nextVz);
    }

    private void tickCoasting(ServerLevel serverLevel, PlanetaryEnvironment env, double ambientPa) {
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(CAMERA_SHAKE, 0.0F);
        double groundY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition().getX(), this.blockPosition().getZ());
        double agl = Math.max(0.0, this.getY() - groundY);
        this.entityData.set(AGL_BLOCKS, (float) agl);

        double gravityStep = env.gravityG() * 0.032;
        Vec3 vel = this.getDeltaMovement();
        double nextVx = vel.x * 0.995;
        double nextVy = Math.max(vel.y - gravityStep, -1.85);
        double nextVz = vel.z * 0.995;

        if (this.suborbitalAscentAttempt && vel.y < -0.05) {
            if (!this.isParachutesDeployed() && shouldAutoDeployParachute(agl, vel.y)) {
                this.entityData.set(PARACHUTES_DEPLOYED, true);
                this.broadcastCrewMessage(
                        Component.literal(String.format(
                                Locale.ROOT,
                                "[RECUPERAÇÃO SUBORBITAL] Paraquedas acionados a %.0fm do solo — descida controlada sem explosão.",
                                agl
                        )).withStyle(ChatFormatting.GREEN)
                );
            }
            if (this.isParachutesDeployed()) {
                if (this.getAssemblyGraph().hasLandingGear() && agl <= 120.0 && !this.manualLandingGearOverride) {
                    this.entityData.set(LANDING_GEAR_DEPLOYED, true);
                }
                nextVx *= 0.92;
                nextVz *= 0.92;
                nextVy = Math.max(nextVy, -0.18);
                this.entityData.set(PITCH_DEG, this.getPitchDeg() * 0.85F);
                this.entityData.set(ROLL_DEG, this.getRollDeg() * 0.85F);
            }
        }

        this.setDeltaMovement(nextVx, nextVy, nextVz);

        if (this.getY() >= Constant.ESCAPE_HEIGHT) {
            this.handleOrbitalEscape(serverLevel);
            return;
        }
        if (!this.suborbitalAscentAttempt && vel.y < -0.25) {
            this.setFlightPhase(FlightPhase.RETRO_DESCENT);
        }
    }

    private void evaluateInFlightWeibullChecks(
            ServerLevel serverLevel,
            PlanetaryEnvironment env,
            double ambientPa,
            double dynamicQ
    ) {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        // Checkpoint 1: Max-Q aerodynamic buffeting (Y in 80..180, P_a > 0.05)
        if (!this.maxQFailureChecked && env.pressureAtm() >= 0.05 && this.getY() >= 90.0 && this.getY() <= 180.0) {
            this.maxQFailureChecked = true;
            float stress = LaunchFailureEngine.computeMaxQBendingStress(
                    graph.totalHeightBlocks(),
                    Math.max(1.0, graph.maxRadiusBlocks() * 2.0),
                    this.getPitchDeg(),
                    graph.hasFairing()
            ) * this.weibullStressMultiplier;
            for (MountedPartNode part : graph.allActiveParts()) {
                if (part.config().category() == RocketPartCategory.TANK
                        && LaunchFailureEngine.rollFailure(part.integrity(), stress, serverLevel.random)) {
                    this.addFailureFlag(LaunchFailureEngine.FAILURE_FUEL_LEAK);
                    this.broadcastCrewMessage(
                            Component.literal("[FALHA MAX-Q] Vazamento de propelente detectado!").withStyle(ChatFormatting.GOLD)
                    );
                    break;
                }
                if (part.config().category() == RocketPartCategory.ENGINE
                        && LaunchFailureEngine.rollFailure(part.integrity(), stress, serverLevel.random)) {
                    this.addFailureFlag(LaunchFailureEngine.FAILURE_ENGINE_FLAMEOUT);
                    this.broadcastCrewMessage(
                            Component.literal("[FALHA MAX-Q] Instabilidade de combustão / Flameout no motor! Considere LES Abort (Backspace)!").withStyle(ChatFormatting.RED)
                    );
                    break;
                }
            }
        }

        // Checkpoint 2: Vacuum boundary transition (Y in 350..450)
        if (!this.vacuumFailureChecked && this.getY() >= 350.0) {
            this.vacuumFailureChecked = true;
            for (MountedPartNode part : graph.allActiveParts()) {
                if (part.config().category() == RocketPartCategory.COMMAND
                        && LaunchFailureEngine.rollFailure(part.integrity(), LaunchFailureEngine.STRESS_VACUUM_TRANSITION * this.weibullStressMultiplier, serverLevel.random)) {
                    this.addFailureFlag(LaunchFailureEngine.FAILURE_CABIN_BREACH);
                    this.broadcastCrewMessage(
                            Component.literal("[ALERTA CRÍTICO] Despressurização da cabine! Verifique traje espacial!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    );
                    break;
                }
            }
        }
    }

    private void tickActiveFailures(ServerLevel serverLevel, PlanetaryEnvironment env) {
        int mask = this.getActiveFailureMask();
        if (mask == LaunchFailureEngine.FAILURE_NONE) {
            return;
        }
        // Mode 2: Fuel Leak drains active stage tank rapidly + spawns vapor trail
        if ((mask & LaunchFailureEngine.FAILURE_FUEL_LEAK) != 0) {
            RocketAssemblyGraph graph = this.getAssemblyGraph();
            RocketStageNode stage = graph.activeStage();
            if (stage != null && stage.currentFuelDroplets() > 0L) {
                double minTankI = 1.0;
                for (MountedPartNode p : stage.coreParts()) {
                    if (p.config().category() == RocketPartCategory.TANK) {
                        minTankI = Math.min(minTankI, p.integrity().fraction());
                    }
                }
                long leak = LaunchFailureEngine.computeFuelLeakDropletsPerTick(minTankI, this.getDeltaMovement().length() * 20.0, 45.0);
                this.setAssemblyGraphFuelOnly(graph.withUpdatedStage(stage.withCoreFuel(Math.max(0L, stage.currentFuelDroplets() - leak))));
                if ((this.flightTicks % 2) == 0) {
                    serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 2.0, this.getZ(), 4, 0.4, 0.4, 0.4, 0.05);
                }
            }
        }
        // Mode 3: Cabin Breach depressurization -> suffocates unsuited crew every 20 ticks
        if ((mask & LaunchFailureEngine.FAILURE_CABIN_BREACH) != 0) {
            this.cabinBreachTicks++;
            double pressureFrac = LaunchFailureEngine.computeCabinPressureFraction(this.cabinBreachTicks);
            if (pressureFrac < 0.25 && (this.cabinBreachTicks % 20) == 0) {
                for (Entity passenger : this.getPassengers()) {
                    if (passenger instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator()) {
                        if (!sp.galacticraft$hasMaskAndGear()) {
                            sp.hurt(serverLevel.damageSources().source(GCDamageTypes.SUFFOCATION), 4.0F);
                        }
                    }
                }
            }
        }
        // Mode 4: Engine Flameout counter
        if ((mask & LaunchFailureEngine.FAILURE_ENGINE_FLAMEOUT) != 0) {
            this.flameoutTicks++;
            if ((this.flameoutTicks % 4) == 0) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(), this.getZ(), 5, 0.5, 0.2, 0.5, 0.06);
            }
        }
    }

    private void beginHotStaging(ServerLevel serverLevel) {
        this.setFlightPhase(FlightPhase.HOT_STAGING);
        this.entityData.set(HOT_STAGE_TICKS, ModularFlightPhysics.HOT_STAGING_PRE_IGNITION_TICKS);
        serverLevel.playSound(null, this.blockPosition(), GCSounds.ROCKET_IGNITE, SoundSource.NEUTRAL, 1.3F, 1.25F);
        this.broadcastCrewMessage(
                Component.literal("[HOT-STAGING] Pré-ignição do estágio superior (1.5s)...").withStyle(ChatFormatting.GOLD)
        );
    }

    /**
     * Separates a radial booster group using Korolev Cross kinematics:
     * outward radial impulse ({@code 2.50..3.50 m/s}) + nose pitch-out ({@code 18.0 deg/s}).
     */
    public void detachRadialBoosterGroup(@NotNull ServerLevel serverLevel, @NotNull RocketStageNode stage, @NotNull String groupId) {
        RadialBoosterGroup target = null;
        for (RadialBoosterGroup g : stage.radialGroups()) {
            if (!g.decoupled() && g.groupId().equals(groupId)) {
                target = g;
                break;
            }
        }
        if (target == null) {
            return;
        }

        // Partition booster parts by radial (X, Z) column so each physical booster peels outward in a true Korolev Cross!
        Map<Long, List<MountedPartNode>> columns = new LinkedHashMap<>();
        for (MountedPartNode part : target.parts()) {
            long colKey = (((long) part.relativePos().getX()) << 32) ^ (part.relativePos().getZ() & 0xFFFFFFFFL);
            columns.computeIfAbsent(colKey, k -> new ArrayList<>()).add(part);
        }

        double residualFuelFrac = target.fuelCapacityDroplets() > 0L
                ? (double) target.currentFuelDroplets() / (double) target.fuelCapacityDroplets()
                : 0.0;
        Quaternionf rot = buildAttitudeQuaternion(this.getYawDeg(), this.getPitchDeg(), this.getRollDeg());

        for (List<MountedPartNode> colParts : columns.values()) {
            MountedPartNode base = colParts.get(0);
            double rx = base.relativePos().getX();
            double rz = base.relativePos().getZ();
            double dist = Math.hypot(rx, rz);
            double nx = dist > 1.0e-4 ? (rx / dist) : 1.0;
            double nz = dist > 1.0e-4 ? (rz / dist) : 0.0;

            Vector3f radialWorld = new Vector3f((float) nx, 0.0F, (float) nz);
            rot.transform(radialWorld);
            Vector3f offsetWorld = new Vector3f((float) rx, (float) base.relativePos().getY(), (float) rz);
            rot.transform(offsetWorld);

            double sepSpeedBlocksPerTick = (2.5 + serverLevel.random.nextDouble()) / 20.0; // 2.50..3.50 m/s
            Vec3 sepVel = this.getDeltaMovement().add(
                    radialWorld.x * sepSpeedBlocksPerTick,
                    radialWorld.y * sepSpeedBlocksPerTick - 0.02,
                    radialWorld.z * sepSpeedBlocksPerTick
            );

            // Re-center part relative positions around the detached booster's own base
            List<MountedPartNode> localParts = new ArrayList<>(colParts.size());
            int minY = Integer.MAX_VALUE;
            for (MountedPartNode p : colParts) {
                minY = Math.min(minY, p.relativePos().getY());
            }
            for (MountedPartNode p : colParts) {
                localParts.add(new MountedPartNode(
                        new BlockPos(0, p.relativePos().getY() - minY, 0),
                        p.config(),
                        p.stats(),
                        p.integrity(),
                        p.composition(),
                        0,
                        false
                ));
            }

            // Anti-boomerang outward nose pitch-out angular velocity (~18 deg/s) aligned away from core!
            float pitchOutSign = (float) (nz >= 0.0 ? 1.0 : -1.0);
            float rollOutSign = (float) (nx >= 0.0 ? -1.0 : 1.0);
            float angPitch = (Math.abs(nz) >= Math.abs(nx))
                    ? (pitchOutSign * DetachedStageEntity.KOROLEV_PITCH_OUT_DEG_PER_TICK)
                    : 0.0F;
            float angRoll = (Math.abs(nx) > Math.abs(nz))
                    ? (rollOutSign * DetachedStageEntity.KOROLEV_PITCH_OUT_DEG_PER_TICK)
                    : 0.0F;
            if (angPitch == 0.0F && angRoll == 0.0F) {
                angPitch = DetachedStageEntity.KOROLEV_PITCH_OUT_DEG_PER_TICK;
            }

            DetachedStageEntity boosterEntity = DetachedStageEntity.create(
                    serverLevel,
                    this.position().add(offsetWorld.x, offsetWorld.y, offsetWorld.z),
                    sepVel,
                    localParts,
                    DetachedStageEntity.SeparationKind.RADIAL_BOOSTER,
                    this.getPitchDeg(),
                    this.getYawDeg(),
                    this.getRollDeg(),
                    angPitch,
                    0.0F,
                    angRoll,
                    residualFuelFrac,
                    this.originTerminalPos
            );
            serverLevel.addFreshEntity(boosterEntity);
        }

        RocketAssemblyGraph updated = this.getAssemblyGraph().withoutRadialGroup(stage.stageIndex(), groupId);
        this.setAssemblyGraph(updated);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.4F, 0.75F);
        this.broadcastCrewMessage(
                Component.literal("[KOROLEV CROSS] Boosters radiais " + target.symmetry().getSerializedName() + " separados!").withStyle(ChatFormatting.AQUA)
        );
    }

    /**
     * Decouples the active lower stage, spawning a {@link DetachedStageEntity} behind the rocket
     * along {@code -u_axis * 2.50 m/s} and advancing propulsion to the next upper stage.
     */
    public void decoupleActiveStage(@NotNull ServerLevel serverLevel, @NotNull RocketStageNode stage) {
        if (stage.decoupled()) {
            return;
        }
        // Detach any remaining radial boosters along with this stage
        List<MountedPartNode> detachedParts = stage.allActiveParts();
        if (!detachedParts.isEmpty()) {
            double residualFuelFrac = stage.fuelCapacityDroplets() > 0L
                    ? (double) stage.currentFuelDroplets() / (double) stage.fuelCapacityDroplets()
                    : 0.0;
            double sepSpeed = DetachedStageEntity.INLINE_SEPARATION_SPEED_MS / 20.0;
            Vec3 sepVel = this.getDeltaMovement().add(0.0, -sepSpeed, 0.0);
            DetachedStageEntity lower = DetachedStageEntity.create(
                    serverLevel,
                    this.position(),
                    sepVel,
                    detachedParts,
                    DetachedStageEntity.SeparationKind.INLINE_STAGE,
                    this.getPitchDeg(),
                    this.getYawDeg(),
                    this.getRollDeg(),
                    0.35F,
                    0.15F,
                    0.20F,
                    residualFuelFrac,
                    this.originTerminalPos
            );
            serverLevel.addFreshEntity(lower);
        }

        RocketAssemblyGraph updated = this.getAssemblyGraph().withoutStage(stage.stageIndex());
        this.setAssemblyGraph(updated);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.5F, 0.7F);
        serverLevel.playSound(null, this.blockPosition(), GCSounds.ROCKET_IGNITE, SoundSource.NEUTRAL, 1.2F, 1.15F);
        this.broadcastCrewMessage(
                Component.literal("[MECO / STAGING] Estágio " + stage.stageIndex() + " separado! Estágio superior ativo!").withStyle(ChatFormatting.GREEN)
        );
    }

    /**
     * Ejects clamshell fairing halves laterally at {@code +/- 4.00 m/s} and strips fairings from the
     * active {@link RocketAssemblyGraph}.
     */
    public void jettisonFairings(@NotNull ServerLevel serverLevel) {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        if (!graph.hasFairing()) {
            return;
        }
        List<MountedPartNode> fairingParts = new ArrayList<>();
        for (MountedPartNode part : graph.allActiveParts()) {
            if (RocketAssemblyGraph.isFairingPart(part)) {
                fairingParts.add(part);
            }
        }
        if (!fairingParts.isEmpty()) {
            double latSpeed = DetachedStageEntity.FAIRING_SEPARATION_SPEED_MS / 20.0;
            for (int side : new int[]{-1, 1}) {
                Vec3 sideVel = this.getDeltaMovement().add(side * latSpeed, 0.02, 0.0);
                DetachedStageEntity half = DetachedStageEntity.create(
                        serverLevel,
                        this.position().add(side * 1.2, Math.max(2.0, graph.totalHeightBlocks() - 3.0), 0.0),
                        sideVel,
                        fairingParts,
                        DetachedStageEntity.SeparationKind.FAIRING_HALF,
                        this.getPitchDeg(),
                        this.getYawDeg(),
                        this.getRollDeg(),
                        0.6F,
                        0.0F,
                        side * -1.4F,
                        0.0,
                        null
                );
                serverLevel.addFreshEntity(half);
            }
        }
        this.setAssemblyGraph(graph.withoutFairings());
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 1.3F, 1.3F);
        this.broadcastCrewMessage(
                Component.literal("[FAIRING JETTISON] Carenagens aerodinâmicas ejetadas (+Delta-V)!").withStyle(ChatFormatting.AQUA)
        );
    }

    /**
     * Returns {@code true} when this rocket is operating in vacuum / near-vacuum conditions
     * (Asteroids belt, space station orbit, airless moons, or upper atmosphere above 0.05 atm)
     * where zero-g payload and satellite deployment is permitted.
     */
    public boolean canDeployPayloadInVacuum() {
        FlightPhase phase = this.getFlightPhase();
        if (phase == FlightPhase.ORBITAL_HOVER || phase == FlightPhase.DOCKED || phase == FlightPhase.COASTING) {
            return true;
        }
        PlanetaryEnvironment env = PlanetaryEnvironment.fromLevel(this.level());
        return env.pressureAtm() < 0.05D || this.getAmbientPressureAtm() < 0.05F;
    }

    /**
     * Deploys cargo, a packed modular vehicle (such as an Astro Miner), or a mounted structural
     * satellite/probe directly into vacuum around the rocket.
     *
     * @param specificSlot exact cargo inventory slot to release, or {@code -1} to auto-select priority payload
     * @return {@code true} if a payload or fairing was deployed
     */
    public boolean deployVacuumPayload(
            @NotNull ServerLevel serverLevel,
            @Nullable ServerPlayer operator,
            int specificSlot
    ) {
        if (!this.canDeployPayloadInVacuum()) {
            if (operator != null) {
                operator.displayClientMessage(
                        Component.translatable("message.galacticraft.payload.vacuum_only").withStyle(ChatFormatting.RED),
                        true
                );
            }
            return false;
        }

        // 1. Open aerodynamic fairings first if still enclosed
        if (this.getAssemblyGraph().hasFairing()) {
            this.jettisonFairings(serverLevel);
        }

        int activeSlots = this.getCargoSlotCapacity();
        double offsetDist = Math.max(3.2D, this.getAssemblyGraph().maxRadiusBlocks() + 2.2D);
        double midY = this.getY() + Math.max(1.5D, this.getTotalHeightBlocks() * 0.55D);
        Vec3 releasePos = new Vec3(this.getX() + offsetDist, midY, this.getZ());

        // 2. If a specific cargo slot was requested, release that slot
        if (specificSlot >= 0 && specificSlot < activeSlots) {
            ItemStack stack = this.cargoInventory.getItem(specificSlot);
            if (!stack.isEmpty()) {
                return this.releaseCargoStackIntoVacuum(serverLevel, operator, specificSlot, stack, releasePos);
            }
        }

        // 3. Priority A: Deploy any packed VehicleCrateItem (e.g., Astro Miner / Rover / Drone) directly as a live entity in 0g!
        for (int i = 0; i < activeSlots; i++) {
            ItemStack stack = this.cargoInventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof dev.galacticraft.mod.content.item.VehicleCrateItem) {
                return this.releaseCargoStackIntoVacuum(serverLevel, operator, i, stack, releasePos);
            }
        }

        // 4. Priority B: Separate mounted structural Satellite / Probe / Payload modules from the rocket graph into 0g orbit!
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        List<MountedPartNode> payloadParts = graph.collectDeployablePayloadParts();
        if (!payloadParts.isEmpty()) {
            Vec3 satPos = new Vec3(this.getX(), this.getY() + this.getTotalHeightBlocks() + 1.8D, this.getZ());
            Vec3 satVel = this.getDeltaMovement().add(0.0D, 0.14D, 0.0D);
            DetachedStageEntity satellite = DetachedStageEntity.create(
                    serverLevel,
                    satPos,
                    satVel,
                    payloadParts,
                    DetachedStageEntity.SeparationKind.DEPLOYED_PAYLOAD,
                    this.getPitchDeg(),
                    this.getYawDeg(),
                    this.getRollDeg(),
                    0.0F,
                    0.35F,
                    0.0F,
                    0.0D,
                    null
            );
            serverLevel.addFreshEntity(satellite);
            this.setAssemblyGraph(graph.withoutDeployablePayloads());
            this.refreshDimensions();
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.2F, 0.9F);
            serverLevel.sendParticles(ParticleTypes.CLOUD, satPos.x, satPos.y, satPos.z, 12, 0.4D, 0.3D, 0.4D, 0.04D);
            this.broadcastCrewMessage(
                    Component.translatable("message.galacticraft.payload.satellite_deployed", payloadParts.size()).withStyle(ChatFormatting.AQUA)
            );
            return true;
        }

        // 5. Priority C: Release first non-empty cargo stack into 0g beside the rocket (noGravity ItemEntity)
        for (int i = 0; i < activeSlots; i++) {
            ItemStack stack = this.cargoInventory.getItem(i);
            if (!stack.isEmpty()) {
                return this.releaseCargoStackIntoVacuum(serverLevel, operator, i, stack, releasePos);
            }
        }

        if (operator != null) {
            operator.displayClientMessage(
                    Component.translatable("message.galacticraft.payload.none").withStyle(ChatFormatting.YELLOW),
                    true
            );
        }
        return false;
    }

    private boolean releaseCargoStackIntoVacuum(
            @NotNull ServerLevel serverLevel,
            @Nullable ServerPlayer operator,
            int slotIndex,
            @NotNull ItemStack stack,
            @NotNull Vec3 releasePos
    ) {
        if (stack.getItem() instanceof dev.galacticraft.mod.content.item.VehicleCrateItem) {
            var cfg = stack.get(dev.galacticraft.api.component.GCDataComponents.VEHICLE_CONFIGURATION);
            if (cfg != null) {
                // When deploying an Astro Miner from a rocket in vacuum, automatically construct
                // a self-powered 5x5 orbital depot mini-station with a linked 2x2x2 Docking Base!
                if (dev.galacticraft.api.vehicle.VehicleRegistry.CHASSIS_ASTRO_MINER.equals(cfg.chassisId())) {
                    BlockPos depotAnchor = BlockPos.containing(releasePos.x + 3.0D, releasePos.y - 1.0D, releasePos.z);
                    var deployed = dev.galacticraft.mod.content.vehicle.mining.AstroMinerOutpostBuilder.buildOutpostAndLaunchMiner(
                            serverLevel, depotAnchor, cfg
                    );
                    if (deployed != null) {
                        this.cargoInventory.setItem(slotIndex, ItemStack.EMPTY);
                        this.cargoInventory.setChanged();
                        BlockPos bp = deployed.basePos();
                        this.broadcastCrewMessage(
                                Component.translatable(
                                        "message.galacticraft.payload.astro_miner_outpost_deployed",
                                        bp.getX(), bp.getY(), bp.getZ()
                                ).withStyle(ChatFormatting.GREEN)
                        );
                        return true;
                    }
                }

                ModularVehicleEntity vehicle = dev.galacticraft.mod.content.GCEntityTypes.MODULAR_VEHICLE.create(serverLevel);
                if (vehicle != null) {
                    vehicle.setPos(releasePos.x, releasePos.y, releasePos.z);
                    vehicle.setYRot(this.getYawDeg());
                    vehicle.setConfiguration(cfg);
                    var savedMission = stack.get(dev.galacticraft.api.component.GCDataComponents.VEHICLE_MISSION_CONFIG);
                    if (savedMission != null) {
                        vehicle.setMissionConfig(savedMission);
                    }
                    vehicle.setDeltaMovement(0.06D, 0.01D, 0.0D);
                    if (serverLevel.addFreshEntity(vehicle)) {
                        this.cargoInventory.setItem(slotIndex, ItemStack.EMPTY);
                        this.cargoInventory.setChanged();
                        serverLevel.playSound(null, this.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.2F, 0.85F);
                        serverLevel.sendParticles(ParticleTypes.CLOUD, releasePos.x, releasePos.y, releasePos.z, 14, 0.45D, 0.35D, 0.45D, 0.04D);
                        this.broadcastCrewMessage(
                                Component.translatable("message.galacticraft.payload.vehicle_deployed", stack.getHoverName()).withStyle(ChatFormatting.GREEN)
                        );
                        return true;
                    }
                }
            }
        }

        // Standard cargo item: release as floating zero-gravity ItemEntity beside the rocket
        ItemStack released = stack.copy();
        this.cargoInventory.setItem(slotIndex, ItemStack.EMPTY);
        this.cargoInventory.setChanged();
        net.minecraft.world.entity.item.ItemEntity itemEntity = new net.minecraft.world.entity.item.ItemEntity(
                serverLevel, releasePos.x, releasePos.y, releasePos.z, released
        );
        itemEntity.setNoGravity(true);
        itemEntity.setDeltaMovement(0.04D, 0.0D, 0.0D);
        itemEntity.setPickUpDelay(20);
        serverLevel.addFreshEntity(itemEntity);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.DISPENSER_LAUNCH, SoundSource.NEUTRAL, 0.9F, 1.1F);
        serverLevel.sendParticles(ParticleTypes.CLOUD, releasePos.x, releasePos.y, releasePos.z, 6, 0.25D, 0.25D, 0.25D, 0.02D);
        this.broadcastCrewMessage(
                Component.translatable("message.galacticraft.payload.cargo_released", released.getCount(), released.getHoverName()).withStyle(ChatFormatting.AQUA)
        );
        return true;
    }

    public void prepareAutonomousSafeDescent() {
        this.setFlightPhase(FlightPhase.RETRO_DESCENT);
        this.targetThrottle = 0.0F;
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(AUTOPILOT_ENABLED, true);
        this.entityData.set(PARACHUTES_DEPLOYED, true);
        this.entityData.set(LANDING_GEAR_DEPLOYED, this.getAssemblyGraph().hasLandingGear());
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(ROLL_DEG, 0.0F);
        this.suborbitalAscentAttempt = true;
        this.setDeltaMovement(0.0, -0.15, 0.0);
    }

    private record ResolvedPadDestination(
            @NotNull ServerLevel level,
            @NotNull ModularPadHost host,
            @NotNull BlockPos padCenter
    ) {
    }

    /**
     * Resolves {@link #autonomousDestinationFrequency} in {@link LaunchFrequencySavedData},
     * temporarily loads the destination chunk, and spawns this rocket descending smoothly onto
     * {@code (destX, destY + 800, destZ)}. If the destination is missing, destroyed, or occupied,
     * falls back safely to the origin launchpad without losing cargo.
     */
    public @Nullable ModularRocketFlightEntity handleAutonomousOrbitalTransfer(@NotNull ServerLevel serverLevel) {
        MinecraftServer server = serverLevel.getServer();
        LaunchFrequencySavedData data = LaunchFrequencySavedData.get(server);

        ResolvedPadDestination destination = null;
        if (!this.autonomousReturningToOrigin && this.autonomousDestinationFrequency > LaunchFrequencySavedData.UNSET_FREQUENCY) {
            destination = this.resolveAvailablePadDestination(server, data, this.autonomousDestinationFrequency);
        }

        if (destination != null) {
            return this.transferToPadDescent(destination.level(), destination.host(), destination.padCenter(), false);
        }

        // Safe fallback: return to origin landing pad preserving 100% of rocket cargo
        // (only if the origin itself is a dedicated landing pad — never land back on a VAB assembly platform)
        if (!this.autonomousReturningToOrigin
                && this.autonomousOriginDimension != null
                && this.autonomousOriginPadCenter != null) {
            ServerLevel originLevel = server.getLevel(this.autonomousOriginDimension);
            if (originLevel != null) {
                originLevel.getChunk(this.autonomousOriginPadCenter.getX() >> 4, this.autonomousOriginPadCenter.getZ() >> 4);
                BlockPos origTermPos = this.autonomousOriginTerminalPos != null ? this.autonomousOriginTerminalPos : this.originTerminalPos;
                ModularPadHost originHost = (origTermPos != null
                        && originLevel.getBlockEntity(origTermPos) instanceof ModularPadHost host
                        && host.isPadFormed()
                        && host.isLandingPadOnly())
                        ? host
                        : null;
                if (originHost != null) {
                    return this.transferToPadDescent(originLevel, originHost, this.autonomousOriginPadCenter, true);
                }
            }
        }

        // Ultimate safety net if even the origin pad/dimension no longer exists: park safely in orbit
        dev.galacticraft.mod.content.rocket.launch.UnmannedOrbitalDispatchManager.holdInOrbit(serverLevel, null, this);
        return null;
    }

    private @Nullable ResolvedPadDestination resolveAvailablePadDestination(
            @NotNull MinecraftServer server,
            @NotNull LaunchFrequencySavedData data,
            int frequency
    ) {
        GlobalPos controllerGlobalPos = data.resolve(frequency);
        if (controllerGlobalPos == null) {
            return null;
        }
        ResourceKey<Level> dimKey = controllerGlobalPos.dimension();
        ServerLevel destLevel = server.getLevel(dimKey);
        if (destLevel == null || GCConfigUtil.isDimensionDisabled(server, dimKey)) {
            return null;
        }

        BlockPos targetPos = controllerGlobalPos.pos();
        ChunkPos targetChunk = new ChunkPos(targetPos);
        destLevel.getChunk(targetChunk.x, targetChunk.z);

        var targetBe = destLevel.getBlockEntity(targetPos);
        ModularPadHost destHost;
        if (targetBe instanceof ModularPadHost directHost && !directHost.isHostRemoved()) {
            destHost = directHost;
        } else if (targetBe instanceof LaunchControllerBlockEntity destCtrl
                && !destCtrl.isRemoved()
                && destCtrl.getLocalFrequency() == frequency) {
            destHost = PadLinkHelper.findAdjacentPadHost(destLevel, targetPos);
        } else {
            data.unregisterFrequencyIfMatches(frequency, controllerGlobalPos);
            return null;
        }

        if (destHost == null
                || !destHost.isPadFormed()
                || !destHost.isLandingPadOnly()
                || destHost.isRocketDocked()
                || destHost.isLaunchSequenceActive()
                || !this.fitsOnPadHost(destHost)) {
            return null;
        }

        BlockPos padCenter = destHost.getPadCenterPos();
        destLevel.getChunk(padCenter.getX() >> 4, padCenter.getZ() >> 4);
        double halfAirspace = Math.max(4.0, destHost.getPadDeckWidth() * 0.5 + 1.5);
        AABB padAirspace = new AABB(
                padCenter.getX() + 0.5 - halfAirspace, padCenter.getY(), padCenter.getZ() + 0.5 - halfAirspace,
                padCenter.getX() + 0.5 + halfAirspace, padCenter.getY() + AUTONOMOUS_DESCENT_SPAWN_OFFSET_Y + 64.0, padCenter.getZ() + 0.5 + halfAirspace
        );
        List<ModularRocketFlightEntity> inbound = destLevel.getEntitiesOfClass(
                ModularRocketFlightEntity.class, padAirspace, e -> e != this && e.isAlive());
        if (!inbound.isEmpty()) {
            return null;
        }

        return new ResolvedPadDestination(destLevel, destHost, padCenter);
    }

    /**
     * Checks that this rocket's core diameter and outermost radial booster footprint fit cleanly
     * inside {@code host}'s deck without overhanging or overwriting adjacent machines.
     */
    private boolean fitsOnPadHost(@NotNull ModularPadHost host) {
        RocketAssemblyGraph graph = this.getAssemblyGraph();
        if (graph.isEmpty()) {
            return true;
        }
        int maxCoreDiameter = 1;
        int maxReachBlocks = 0;
        for (MountedPartNode part : graph.allActiveParts()) {
            int d = Math.max(part.config().diameter(), part.config().topDiameter());
            int half = Math.max(0, (d - 1) / 2);
            if (part.relativePos().getX() == 0 && part.relativePos().getZ() == 0) {
                maxCoreDiameter = Math.max(maxCoreDiameter, d);
            }
            maxReachBlocks = Math.max(maxReachBlocks, Math.abs(part.relativePos().getX()) + half);
            maxReachBlocks = Math.max(maxReachBlocks, Math.abs(part.relativePos().getZ()) + half);
        }
        int padHalfDeck = host.getPadDeckWidth() / 2;
        return maxCoreDiameter <= host.getMaxRocketDiameter() && maxReachBlocks <= padHalfDeck;
    }

    private @Nullable ModularRocketFlightEntity transferToPadDescent(
            @NotNull ServerLevel targetLevel,
            @Nullable ModularPadHost targetHost,
            @NotNull BlockPos targetPadCenter,
            boolean returningToOrigin
    ) {
        ChunkPos padChunk = new ChunkPos(targetPadCenter);
        targetLevel.getChunk(padChunk.x, padChunk.z);
        targetLevel.getChunkSource().addRegionTicket(
                AUTONOMOUS_ARRIVAL_TICKET, padChunk, AUTONOMOUS_ARRIVAL_TICKET_RADIUS, padChunk);
        targetLevel.resetEmptyTime();

        double spawnY = targetPadCenter.getY() + AUTONOMOUS_DESCENT_SPAWN_OFFSET_Y;
        Direction facing = targetHost != null ? targetHost.getPadFacing() : this.padFacing;
        BlockPos hostPos = targetHost != null ? targetHost.getHostBlockPos() : this.originTerminalPos;

        ModularRocketFlightEntity arriving = new ModularRocketFlightEntity(dev.galacticraft.mod.content.GCEntityTypes.MODULAR_ROCKET_FLIGHT, targetLevel);
        arriving.setPos(targetPadCenter.getX() + 0.5, spawnY, targetPadCenter.getZ() + 0.5);
        arriving.initializeFlightState(
                this.getAssemblyGraph(),
                this.storedEnergyGj,
                this.storedOxygenDroplets,
                facing,
                hostPos,
                targetPadCenter.getY(),
                FlightPhase.RETRO_DESCENT,
                List.of(),
                this.partScienceDrives
        );
        arriving.loadCargoStacks(this.copyCargoStacks());
        arriving.prepareAutonomousPadDescent(
                targetPadCenter,
                hostPos,
                this.autonomousOriginFrequency,
                this.autonomousDestinationFrequency,
                this.autonomousOriginDimension,
                this.autonomousOriginTerminalPos != null ? this.autonomousOriginTerminalPos : this.originTerminalPos,
                this.autonomousOriginPadCenter,
                this.autonomousOriginControllerPos,
                returningToOrigin
        );

        if (!targetLevel.addFreshEntity(arriving)) {
            targetLevel.getChunkSource().removeRegionTicket(
                    AUTONOMOUS_ARRIVAL_TICKET, padChunk, AUTONOMOUS_ARRIVAL_TICKET_RADIUS, padChunk);
            return null;
        }

        this.getCargoInventory().clearContent();
        this.discard();
        return arriving;
    }

    private void handleOrbitalEscape(ServerLevel serverLevel) {
        RocketAssemblyGraph currentGraph = this.getAssemblyGraph();
        List<Entity> passengers = new ArrayList<>(this.getPassengers());
        if (passengers.isEmpty() && this.autonomousLaunch) {
            this.handleAutonomousOrbitalTransfer(serverLevel);
            return;
        }
        if (passengers.isEmpty() && this.isUnmanned()) {
            ServerPlayer remoteOp = (this.remoteOperatorUuid != null
                    && serverLevel.getPlayerByUUID(this.remoteOperatorUuid) instanceof ServerPlayer sp
                    && sp.isAlive()) ? sp : null;
            dev.galacticraft.mod.content.rocket.launch.UnmannedOrbitalDispatchManager.holdInOrbit(serverLevel, remoteOp, this);
            if (remoteOp != null) {
                ServerPlayNetworking.send(remoteOp, new dev.galacticraft.mod.network.s2c.OpenUnmannedCelestialScreenPayload(
                        RocketPrefabs.TIER_1,
                        serverLevel.galacticraft$getCelestialBody(),
                        GCConfigUtil.disabledCelestialScreenDestinations(remoteOp.getServer())
                ));
            }
            return;
        }
        if (passengers.isEmpty()) {
            this.discard();
            return;
        }

        for (Entity entity : passengers) {
            if (entity instanceof ServerPlayer sp) {
                FlightTelemetryEngine.onRocketReachOrbit(serverLevel, sp);
                GCServerPlayer gcPlayer = GCServerPlayer.get(sp);
                gcPlayer.setModularRocketGraph(currentGraph);
                gcPlayer.setModularRocketEnergy(this.storedEnergyGj);
                gcPlayer.setModularRocketOxygen(this.storedOxygenDroplets);
                gcPlayer.setFuel(currentGraph.totalCurrentFuelDroplets());
                gcPlayer.setRocketStacks(this.copyCargoStacks());

                // Provide synthetic RocketData so CelestialSelectionScreen allows selecting any reachable planet
                RocketData navData = RocketPrefabs.TIER_1;
                gcPlayer.setRocketData(navData);

                sp.galacticraft$openCelestialScreen(navData);
                int stationCoresInRocket = dev.galacticraft.mod.network.c2s.SatelliteCreationPayload.countStationCoreModulesInRocket(sp);
                net.minecraft.core.Holder<dev.galacticraft.api.universe.celestialbody.CelestialBody<?, ?>> currentBody = serverLevel.galacticraft$getCelestialBody();
                if (currentBody == null) {
                    currentBody = sp.registryAccess()
                            .registryOrThrow(dev.galacticraft.api.registry.AddonRegistries.CELESTIAL_BODY)
                            .getHolderOrThrow(dev.galacticraft.mod.content.GCCelestialBodies.EARTH);
                }
                ServerPlayNetworking.send(sp, new OpenCelestialScreenPayload(
                        navData,
                        currentBody,
                        Galacticraft.CONFIG.enableSpaceStationCreation(),
                        GCConfigUtil.disabledCelestialScreenDestinations(sp.getServer()),
                        stationCoresInRocket
                ));
            }
        }
        this.ejectPassengers();
        this.remove(RemovalReason.UNLOADED_WITH_PLAYER);
    }

    private void checkTouchdownOrCrash(ServerLevel serverLevel, Vec3 preMove) {
        if (!this.onGround() && !this.verticalCollision) {
            return;
        }
        double impactSpeedMs = Math.abs(preMove.y) * 20.0;
        double horizSpeedMs = Math.hypot(preMove.x, preMove.z) * 20.0;
        double tiltDeg = Math.hypot(this.getPitchDeg(), this.getRollDeg());
        FlightPhase phase = this.getFlightPhase();

        // Never explode or trigger landing-minigame rank while still inside the launch tower before clearing it!
        if ((phase == FlightPhase.ASCENT || phase == FlightPhase.HOT_STAGING) && this.maxReachedAgl < 8.0) {
            this.performTowerAbortRecovery(serverLevel);
            return;
        }

        if (phase == FlightPhase.LES_ABORT && (this.isParachutesDeployed() || impactSpeedMs <= ModularFlightPhysics.SAFE_TOUCHDOWN_SPEED_MS + 2.0)) {
            this.performSafeTouchdown(serverLevel, impactSpeedMs, horizSpeedMs, tiltDeg);
            return;
        }

        if (this.suborbitalAscentAttempt || this.isParachutesDeployed()) {
            this.performSafeTouchdown(
                    serverLevel,
                    Math.min(impactSpeedMs, ModularFlightPhysics.SAFE_TOUCHDOWN_SPEED_MS),
                    Math.min(horizSpeedMs, 1.0),
                    0.0
            );
            return;
        }

        if (impactSpeedMs <= ModularFlightPhysics.SAFE_TOUCHDOWN_SPEED_MS && tiltDeg <= 22.0) {
            this.performSafeTouchdown(serverLevel, impactSpeedMs, horizSpeedMs, tiltDeg);
        } else {
            this.triggerCrashExplosion(serverLevel);
        }
    }

    private void performTowerAbortRecovery(ServerLevel serverLevel) {
        BlockPos landingPos = BlockPos.containing(this.getX(), Math.floor(this.getY() + 0.1), this.getZ());
        List<Entity> passengers = new ArrayList<>(this.getPassengers());
        boolean reconverted = RocketStateConverter.convertToStaticBlocks(serverLevel, landingPos, this);
        serverLevel.playSound(null, landingPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.2F, 0.7F);
        String msg = reconverted
                ? "[ABORTAGEM NO PAD] Empuxo insuficiente para deixar a torre — foguete preservado no pad!"
                : "[ABORTAGEM NO PAD] Lançamento cancelado junto à torre — tripulação desembarcada com segurança.";
        for (Entity passenger : passengers) {
            if (passenger instanceof ServerPlayer sp) {
                ServerPlayNetworking.send(sp, new ResetPerspectivePacket());
                sp.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), false);
            }
        }
        if (!reconverted) {
            this.setFlightPhase(FlightPhase.LANDED);
            this.setDeltaMovement(Vec3.ZERO);
            this.ejectPassengers();
            this.discard();
        }
    }

    private void performSafeTouchdown(ServerLevel serverLevel, double impactSpeedMs, double horizSpeedMs, double tiltDeg) {
        BlockPos landingPos = BlockPos.containing(this.getX(), Math.floor(this.getY() + 0.1), this.getZ());
        if (this.autonomousLaunch) {
            this.releaseAutonomousArrivalTicket(serverLevel);
            BlockPos landingBase = this.autonomousTargetPadCenter != null
                    ? this.autonomousTargetPadCenter.above()
                    : landingPos;
            boolean padBlocked = false;
            if (this.autonomousTargetTerminalPos != null && serverLevel.isLoaded(this.autonomousTargetTerminalPos)) {
                if (serverLevel.getBlockEntity(this.autonomousTargetTerminalPos) instanceof ModularPadHost destHost) {
                    padBlocked = !destHost.isPadFormed() || destHost.isRocketDocked() || !this.fitsOnPadHost(destHost);
                } else {
                    padBlocked = true;
                }
            }
            if (!padBlocked && RocketStateConverter.convertToStaticBlocks(serverLevel, landingBase, this)) {
                serverLevel.playSound(null, landingBase, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.1F, 0.85F);
                if (this.autonomousReturningToOrigin
                        && this.autonomousOriginControllerPos != null
                        && serverLevel.isLoaded(this.autonomousOriginControllerPos)
                        && serverLevel.getBlockEntity(this.autonomousOriginControllerPos) instanceof LaunchControllerBlockEntity originCtrl) {
                    originCtrl.onAutonomousFallbackReturned();
                }
                return;
            }
            if (!this.autonomousReturningToOrigin
                    && this.autonomousOriginDimension != null
                    && this.autonomousOriginPadCenter != null) {
                ServerLevel originLevel = serverLevel.getServer().getLevel(this.autonomousOriginDimension);
                if (originLevel != null) {
                    BlockPos origTermPos = this.autonomousOriginTerminalPos != null ? this.autonomousOriginTerminalPos : this.originTerminalPos;
                    originLevel.getChunk(this.autonomousOriginPadCenter.getX() >> 4, this.autonomousOriginPadCenter.getZ() >> 4);
                    ModularPadHost originHost = (origTermPos != null
                            && originLevel.getBlockEntity(origTermPos) instanceof ModularPadHost host
                            && host.isPadFormed())
                            ? host
                            : null;
                    if (this.transferToPadDescent(originLevel, originHost, this.autonomousOriginPadCenter, true) != null) {
                        return;
                    }
                }
            }
        }
        List<Entity> passengers = new ArrayList<>(this.getPassengers());
        boolean gearOk = !this.getAssemblyGraph().hasLandingGear() || this.isLandingGearDeployed();

        // Grade the landing minigame performance!
        String rankLabel;
        ChatFormatting rankColor;
        if (impactSpeedMs <= 2.2 && tiltDeg <= 6.0 && horizSpeedMs <= 2.0 && gearOk) {
            rankLabel = "★ RANK S — POUSO PERFEITO";
            rankColor = ChatFormatting.AQUA;
            serverLevel.playSound(null, landingPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9F, 1.0F);
        } else if (impactSpeedMs <= 3.8 && tiltDeg <= 12.0 && gearOk) {
            rankLabel = "★ RANK A — POUSO NOMINAL";
            rankColor = ChatFormatting.GREEN;
            serverLevel.playSound(null, landingPos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.15F);
        } else {
            rankLabel = gearOk ? "RANK B — POUSO BRUSCO" : "RANK C — TREM RECOLHIDO";
            rankColor = ChatFormatting.YELLOW;
            serverLevel.playSound(null, landingPos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, 0.9F);
        }

        // Keep the rocket standing intact as a single unified structure (no dismantling!) so players can inspect inventory, board, and re-launch
        this.setFlightPhase(FlightPhase.LANDED);
        this.targetThrottle = 0.0F;
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(CAMERA_SHAKE, 0.0F);
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(ROLL_DEG, 0.0F);
        this.entityData.set(TVC_PITCH_DEG, 0.0F);
        this.entityData.set(TVC_YAW_DEG, 0.0F);
        this.entityData.set(PARACHUTES_DEPLOYED, false);
        this.entityData.set(CURRENT_TWR, 0.0F);
        this.setDeltaMovement(Vec3.ZERO);

        String statsSummary = String.format(
                Locale.ROOT,
                " [%s | Vy: -%.1f m/s | Inclinação: %.1f° | Nave estacionada intacta — Shift+Clique Dir. para carga ou Clique Dir. para embarcar]",
                rankLabel,
                impactSpeedMs,
                tiltDeg
        );

        // Safely dismount passengers onto solid ground beside the landed rocket
        this.ejectPassengers();
        double safeOffset = Math.max(2.2, this.getMaxRadiusBlocks() + 1.35);
        for (int i = 0; i < passengers.size(); i++) {
            Entity passenger = passengers.get(i);
            double angle = (Math.PI * 2.0 * i) / Math.max(1, passengers.size());
            double px = this.getX() + Math.cos(angle) * safeOffset;
            double pz = this.getZ() + Math.sin(angle) * safeOffset;
            double py = Math.max(this.getY() + 0.25, serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(px, this.getY(), pz).getX(), BlockPos.containing(px, this.getY(), pz).getZ()));
            passenger.setDeltaMovement(Vec3.ZERO);
            passenger.fallDistance = 0.0F;
            passenger.teleportTo(px, py, pz);
            if (passenger instanceof ServerPlayer sp) {
                sp.awardStat(GCStats.SAFE_LANDING);
                GCTriggers.SAFE_LANDING.trigger(sp);
                ServerPlayNetworking.send(sp, new ResetPerspectivePacket());
                sp.displayClientMessage(Component.literal(statsSummary).withStyle(rankColor, ChatFormatting.BOLD), false);
            }
        }
    }

    private void triggerCrashExplosion(ServerLevel serverLevel) {
        this.crashed = true;
        float blastPower = LaunchFailureEngine.calculateExplosionPower(this.getAssemblyGraph().totalCurrentFuelDroplets());
        for (Entity passenger : new ArrayList<>(this.getPassengers())) {
            passenger.stopRiding();
            if (passenger instanceof ServerPlayer sp) {
                sp.awardStat(GCStats.CRASH_LANDING);
                ServerPlayNetworking.send(sp, new ResetPerspectivePacket());
            }
        }
        serverLevel.explode(
                this,
                serverLevel.damageSources().source(GCDamageTypes.CRASH_LANDING),
                null,
                this.getX(),
                this.getY() + 1.0,
                this.getZ(),
                blastPower,
                true,
                Level.ExplosionInteraction.TNT
        );
        Containers.dropContents(serverLevel, this.blockPosition(), this.cargoInventory);
        this.discard();
    }

    private void spawnClientFlightParticles() {
        FlightPhase phase = this.getFlightPhase();
        float throttle = this.getThrottle();
        if (throttle <= 0.02F && phase != FlightPhase.LES_ABORT) {
            return;
        }
        Level level = this.level();
        int count = phase == FlightPhase.LES_ABORT ? 4 : Math.max(1, Math.round(throttle * 4.0F));
        Entity pilot = this.getFirstPassenger();
        EntityParticleOption flameOption = new EntityParticleOption(
                GCParticleTypes.LAUNCH_FLAME_LAUNCHED,
                pilot != null ? pilot.getUUID() : this.getUUID()
        );
        for (int i = 0; i < count; i++) {
            double ox = (level.random.nextDouble() - 0.5) * Math.max(0.6, this.getMaxRadiusBlocks());
            double oz = (level.random.nextDouble() - 0.5) * Math.max(0.6, this.getMaxRadiusBlocks());
            level.addParticle(
                    flameOption,
                    this.getX() + ox,
                    this.getY() - 0.35,
                    this.getZ() + oz,
                    (level.random.nextDouble() - 0.5) * 0.12,
                    -0.75 - level.random.nextDouble() * 0.4,
                    (level.random.nextDouble() - 0.5) * 0.12
            );
            if (level.random.nextInt(2) == 0) {
                level.addParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        this.getX() + ox * 1.4,
                        this.getY() - 0.8,
                        this.getZ() + oz * 1.4,
                        (level.random.nextDouble() - 0.5) * 0.18,
                        -0.25,
                        (level.random.nextDouble() - 0.5) * 0.18
                );
            }
        }
    }

    private void addFailureFlag(int flag) {
        this.entityData.set(ACTIVE_FAILURE_MASK, this.getActiveFailureMask() | flag);
    }

    private void broadcastCrewMessage(Component message) {
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof ServerPlayer sp) {
                sp.displayClientMessage(message, false);
            }
        }
    }

    private static boolean hasCommandModule(RocketAssemblyGraph graph) {
        for (MountedPartNode part : graph.allActiveParts()) {
            if (part.config().category() == RocketPartCategory.COMMAND) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasParachutePart(RocketAssemblyGraph graph) {
        for (MountedPartNode part : graph.allActiveParts()) {
            String id = (part.config().familyId() + "_" + part.config().modelId()).toLowerCase(Locale.ROOT);
            if (id.contains("parachute") || id.contains("chute")) {
                return true;
            }
        }
        return false;
    }

    private static List<MountedPartNode> collectNonCapsuleParts(RocketAssemblyGraph graph) {
        List<MountedPartNode> result = new ArrayList<>();
        for (MountedPartNode part : graph.allActiveParts()) {
            if (part.config().category() != RocketPartCategory.COMMAND) {
                result.add(part);
            }
        }
        return result;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel serverLevel) {
            this.releaseAutonomousArrivalTicket(serverLevel);
            this.discardChildHitboxes();
        }
        super.remove(reason);
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        IntConsumer hook = CLIENT_REMOVAL_HOOK;
        if (hook != null) {
            hook.accept(this.getId());
        }
    }

    public void setDockingAutoEnabled(boolean enabled) {
        this.entityData.set(DOCKING_AUTO_ENABLED, enabled);
    }

    public void beginUndocking(@Nullable ServerPlayer pilot) {
        if (this.level() instanceof ServerLevel serverLevel) {
            BlockPos portPos = this.getDockingTargetPos();
            if (!portPos.equals(BlockPos.ZERO)
                    && serverLevel.getBlockEntity(portPos) instanceof dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity port) {
                port.clearReservation(serverLevel);
            }
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.0F, 0.75F);
        }
        this.undockTicksRemaining = 60;
        this.setFlightPhase(FlightPhase.UNDOCKING);
        if (pilot != null) {
            pilot.displayClientMessage(Component.translatable("ui.galacticraft.docking.undocking").withStyle(ChatFormatting.AQUA), true);
        }
    }

    private void tickOrbitalDocking(ServerLevel serverLevel) {
        if (this.dockBounceCooldown > 0) {
            this.dockBounceCooldown--;
        }

        BlockPos portPos = this.getDockingTargetPos();
        if (portPos.equals(BlockPos.ZERO)
                || !(serverLevel.getBlockEntity(portPos) instanceof dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity port)) {
            this.setFlightPhase(FlightPhase.ORBITAL_HOVER);
            this.setDeltaMovement(Vec3.ZERO);
            for (Entity passenger : this.getPassengers()) {
                if (passenger instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("ui.galacticraft.docking.no_port_hover").withStyle(ChatFormatting.GOLD), true);
                }
            }
            return;
        }

        Direction outward = this.getDockingPortFacing();
        Direction right = outward.getClockWise();
        float targetYaw = outward.getOpposite().toYRot();
        this.entityData.set(PITCH_DEG, 90.0F);
        this.entityData.set(YAW_DEG, targetYaw);
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(CURRENT_TWR, 0.0F);
        this.entityData.set(CURRENT_G_LOAD, 0.0F);
        this.entityData.set(CAMERA_SHAKE, 0.0F);

        DockingTelemetry telemetry = this.computeDockingTelemetry();
        Vec3 vel = this.getDeltaMovement();
        double vx = vel.x;
        double vy = vel.y;
        double vz = vel.z;
        boolean rcsFiring = false;

        if (this.isDockingAutoEnabled()) {
            // Smooth PD / Hermite docking controller (2.50 m/s -> 0.30 m/s soft-capture).
            double desiredClosingMs = Mth.clamp(telemetry.deltaZ() * 0.22D, 0.30D, 2.50D);
            double desiredLateralMs = Mth.clamp(-telemetry.deltaX() * 0.65D, -1.60D, 1.60D);
            double desiredVerticalMs = Mth.clamp(-telemetry.deltaY() * 0.65D, -1.60D, 1.60D);

            double targetVx = (-outward.getStepX() * desiredClosingMs + right.getStepX() * desiredLateralMs) / 20.0D;
            double targetVy = desiredVerticalMs / 20.0D;
            double targetVz = (-outward.getStepZ() * desiredClosingMs + right.getStepZ() * desiredLateralMs) / 20.0D;

            double gain = 0.22D;
            vx += (targetVx - vx) * gain;
            vy += (targetVy - vy) * gain;
            vz += (targetVz - vz) * gain;

            float roll = Mth.wrapDegrees(this.getRollDeg());
            if (Math.abs(roll) > 0.25F) {
                float step = Math.min(Math.abs(roll), 1.4F);
                this.entityData.set(ROLL_DEG, roll - Math.signum(roll) * step);
                rcsFiring = true;
            } else {
                this.entityData.set(ROLL_DEG, 0.0F);
            }
            if (Math.abs(telemetry.deltaX()) > 0.08D || Math.abs(telemetry.deltaY()) > 0.08D) {
                rcsFiring = true;
            }
        } else {
            // Manual RCS minigame controls: WASD (vertical/lateral), Space/Shift (forward/brake), Q/E (roll).
            double rcsAccel = 0.012D;
            double axialAccel = 0.014D;
            if (Math.abs(this.pilotPitchInput) > 0.01F) {
                vy += this.pilotPitchInput * rcsAccel;
                rcsFiring = true;
            }
            if (Math.abs(this.pilotYawInput) > 0.01F) {
                vx += right.getStepX() * this.pilotYawInput * rcsAccel;
                vz += right.getStepZ() * this.pilotYawInput * rcsAccel;
                rcsFiring = true;
            }
            if (Math.abs(this.pilotThrottleDelta) > 0.01F) {
                vx += -outward.getStepX() * this.pilotThrottleDelta * axialAccel;
                vz += -outward.getStepZ() * this.pilotThrottleDelta * axialAccel;
                rcsFiring = true;
            }
            if (Math.abs(this.pilotRollInput) > 0.01F) {
                this.entityData.set(ROLL_DEG, Mth.wrapDegrees(this.getRollDeg() + this.pilotRollInput * 1.5F));
                rcsFiring = true;
            }
            // Gentle orbital stabilization damping for responsive manual feel.
            vx *= 0.985D;
            vy *= 0.985D;
            vz *= 0.985D;
        }

        double maxSpeedPerTick = 0.20D; // 4.0 m/s
        vx = Mth.clamp(vx, -maxSpeedPerTick, maxSpeedPerTick);
        vy = Mth.clamp(vy, -maxSpeedPerTick, maxSpeedPerTick);
        vz = Mth.clamp(vz, -maxSpeedPerTick, maxSpeedPerTick);

        this.setDeltaMovement(vx, vy, vz);
        this.setPos(this.getX() + vx, this.getY() + vy, this.getZ() + vz);
        this.setOnGround(false);

        if (rcsFiring && this.flightTicks % 3 == 0) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 2, 0.35D, 0.35D, 0.35D, 0.02D);
        }

        DockingTelemetry post = this.computeDockingTelemetry();
        if (post.deltaZ() <= 0.25D) {
            if (post.alignedForCapture()) {
                double standoffLength = Math.max(2.0D, this.getTotalHeightBlocks()) + 0.65D;
                this.setPos(
                        portPos.getX() + 0.5D + outward.getStepX() * standoffLength,
                        portPos.getY() + 0.5D,
                        portPos.getZ() + 0.5D + outward.getStepZ() * standoffLength
                );
                this.entityData.set(ROLL_DEG, 0.0F);
                this.setDeltaMovement(Vec3.ZERO);
                this.setFlightPhase(FlightPhase.DOCKED);
                port.setDocked(serverLevel, this.getUUID());
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.NEUTRAL, 1.1F, 0.85F);
                for (Entity passenger : this.getPassengers()) {
                    if (passenger instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.translatable("ui.galacticraft.docking.captured").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
                    }
                }
            } else if (this.dockBounceCooldown == 0) {
                // Soft non-destructive collar bounce when misaligned.
                this.dockBounceCooldown = 20;
                this.setDeltaMovement(outward.getStepX() * 0.12D, 0.0D, outward.getStepZ() * 0.12D);
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.45F, 1.5F);
                for (Entity passenger : this.getPassengers()) {
                    if (passenger instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.translatable("ui.galacticraft.docking.misaligned_bounce").withStyle(ChatFormatting.GOLD), true);
                    }
                }
            }
        }
    }

    private void tickDocked(ServerLevel serverLevel) {
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(CURRENT_TWR, 0.0F);
        this.entityData.set(CURRENT_G_LOAD, 0.0F);
        this.entityData.set(CAMERA_SHAKE, 0.0F);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void tickUndocking(ServerLevel serverLevel) {
        if (this.getDockingTargetPos().equals(BlockPos.ZERO)) {
            // Free 0g departure (e.g., Asteroids belt hover) — ascend cleanly to orbital escape
            double upSpeed = 0.08D;
            this.setDeltaMovement(0.0D, upSpeed, 0.0D);
            this.setPos(this.getX(), this.getY() + upSpeed, this.getZ());
        } else {
            Direction outward = this.getDockingPortFacing();
            double backSpeed = 0.025D; // 0.50 m/s
            this.setDeltaMovement(outward.getStepX() * backSpeed, 0.0D, outward.getStepZ() * backSpeed);
            this.setPos(this.getX() + outward.getStepX() * backSpeed, this.getY(), this.getZ() + outward.getStepZ() * backSpeed);
        }
        if (this.flightTicks % 3 == 0) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 2, 0.25D, 0.25D, 0.25D, 0.02D);
        }
        this.undockTicksRemaining--;
        if (this.undockTicksRemaining <= 0) {
            if (!this.getPassengers().isEmpty()) {
                this.handleOrbitalEscape(serverLevel);
            } else {
                this.setDeltaMovement(Vec3.ZERO);
                this.setFlightPhase(FlightPhase.ORBITAL_HOVER);
            }
        }
    }

    private void tickOrbitalHover(ServerLevel serverLevel) {
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(CURRENT_TWR, 0.0F);
        this.entityData.set(CURRENT_G_LOAD, 0.0F);
        this.entityData.set(CAMERA_SHAKE, 0.0F);
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("AssemblyGraph")) {
            RocketAssemblyGraph.CODEC.parse(NbtOps.INSTANCE, tag.get("AssemblyGraph"))
                    .result()
                    .ifPresent(this::setAssemblyGraph);
        }
        this.entityData.set(FLIGHT_PHASE, tag.getInt("FlightPhase"));
        this.entityData.set(THROTTLE, tag.contains("Throttle") ? tag.getFloat("Throttle") : 1.0F);
        this.targetThrottle = this.getThrottle();
        this.entityData.set(PITCH_DEG, tag.getFloat("PitchDeg"));
        this.entityData.set(YAW_DEG, tag.getFloat("YawDeg"));
        this.entityData.set(ROLL_DEG, tag.getFloat("RollDeg"));
        this.entityData.set(AUTOPILOT_ENABLED, !tag.contains("Autopilot") || tag.getBoolean("Autopilot"));
        this.entityData.set(LANDING_GEAR_DEPLOYED, tag.getBoolean("LandingGearDeployed"));
        this.entityData.set(PARACHUTES_DEPLOYED, tag.getBoolean("ParachutesDeployed"));
        this.entityData.set(ACTIVE_FAILURE_MASK, tag.getInt("FailureMask"));
        this.entityData.set(HOT_STAGE_TICKS, tag.getInt("HotStageTicks"));
        if (tag.contains("DockingTargetPos", Tag.TAG_LONG)) {
            this.entityData.set(DOCKING_TARGET_POS, BlockPos.of(tag.getLong("DockingTargetPos")));
        }
        if (tag.contains("DockingPortFacing")) {
            this.entityData.set(DOCKING_PORT_FACING, tag.getInt("DockingPortFacing"));
        }
        this.entityData.set(DOCKING_AUTO_ENABLED, tag.getBoolean("DockingAutoEnabled"));
        this.undockTicksRemaining = tag.getInt("UndockTicks");
        this.launchSurfaceY = tag.contains("LaunchSurfaceY") ? tag.getDouble("LaunchSurfaceY") : 64.0;
        this.maxReachedAgl = Math.max(0.0, tag.getDouble("MaxReachedAgl"));
        this.storedEnergyGj = Math.max(0L, tag.getLong("StoredEnergyGj"));
        this.storedOxygenDroplets = Math.max(0L, tag.getLong("StoredOxygen"));
        this.ascentFuelMultiplier = tag.contains("AscentFuelMult")
                ? Mth.clamp(tag.getFloat("AscentFuelMult"), 0.50F, 2.00F)
                : 1.0F;
        this.weibullStressMultiplier = tag.contains("WeibullStressMult")
                ? Mth.clamp(tag.getFloat("WeibullStressMult"), 0.25F, 2.00F)
                : 1.0F;
        Direction loadedFacing = Direction.byName(tag.getString("PadFacing"));
        this.padFacing = (loadedFacing != null && loadedFacing.getAxis().isHorizontal()) ? loadedFacing : Direction.NORTH;
        this.originTerminalPos = tag.contains("OriginTerminalPos", Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong("OriginTerminalPos"))
                : null;
        this.flightTicks = tag.getInt("FlightTicks");
        this.emptyWatchdogTicks = tag.getInt("EmptyWatchdogTicks");
        this.lesBurnTicksRemaining = tag.getInt("LesBurnTicks");
        this.suborbitalAscentAttempt = tag.getBoolean("SuborbitalAscentAttempt");
        this.autonomousLaunch = tag.getBoolean("AutonomousLaunch");
        this.autonomousOriginFrequency = LaunchFrequencySavedData.clampFrequency(tag.getInt("AutonomousOriginFreq"));
        this.autonomousDestinationFrequency = LaunchFrequencySavedData.clampFrequency(tag.getInt("AutonomousDestFreq"));
        if (tag.contains("AutonomousOriginDim", Tag.TAG_STRING)) {
            ResourceLocation dimLoc = ResourceLocation.tryParse(tag.getString("AutonomousOriginDim"));
            this.autonomousOriginDimension = dimLoc != null ? ResourceKey.create(Registries.DIMENSION, dimLoc) : null;
        } else {
            this.autonomousOriginDimension = null;
        }
        this.autonomousOriginTerminalPos = tag.contains("AutonomousOriginTermPos", Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong("AutonomousOriginTermPos"))
                : null;
        this.autonomousOriginPadCenter = tag.contains("AutonomousOriginPadCenter", Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong("AutonomousOriginPadCenter"))
                : null;
        this.autonomousOriginControllerPos = tag.contains("AutonomousOriginCtrlPos", Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong("AutonomousOriginCtrlPos"))
                : null;
        this.autonomousReturningToOrigin = tag.getBoolean("AutonomousReturning");
        this.autonomousTargetPadCenter = tag.contains("AutonomousTargetPadCenter", Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong("AutonomousTargetPadCenter"))
                : null;
        this.autonomousTargetTerminalPos = tag.contains("AutonomousTargetTermPos", Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong("AutonomousTargetTermPos"))
                : null;

        this.crewUuids.clear();
        if (tag.contains("CrewUuids", Tag.TAG_LIST)) {
            ListTag list = tag.getList("CrewUuids", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                if (entry.hasUUID("Id")) {
                    this.crewUuids.add(entry.getUUID("Id"));
                }
            }
        }
        NonNullList<ItemStack> loadedCargo = NonNullList.withSize(this.cargoInventory.getContainerSize(), ItemStack.EMPTY);
        if (tag.contains("Cargo", Tag.TAG_COMPOUND)) {
            ContainerHelper.loadAllItems(tag.getCompound("Cargo"), loadedCargo, this.registryAccess());
        }
        this.loadCargoStacks(loadedCargo);
        this.refreshDimensions();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        RocketAssemblyGraph.CODEC.encodeStart(NbtOps.INSTANCE, this.getAssemblyGraph())
                .result()
                .ifPresent(encoded -> tag.put("AssemblyGraph", encoded));
        tag.putInt("FlightPhase", this.entityData.get(FLIGHT_PHASE));
        tag.putFloat("Throttle", this.getThrottle());
        tag.putFloat("PitchDeg", this.getPitchDeg());
        tag.putFloat("YawDeg", this.getYawDeg());
        tag.putFloat("RollDeg", this.getRollDeg());
        tag.putBoolean("Autopilot", this.isAutopilotEnabled());
        tag.putBoolean("LandingGearDeployed", this.isLandingGearDeployed());
        tag.putBoolean("ParachutesDeployed", this.isParachutesDeployed());
        tag.putInt("FailureMask", this.getActiveFailureMask());
        tag.putInt("HotStageTicks", this.getHotStageTicks());
        BlockPos dockTarget = this.getDockingTargetPos();
        if (!dockTarget.equals(BlockPos.ZERO)) {
            tag.putLong("DockingTargetPos", dockTarget.asLong());
        }
        tag.putInt("DockingPortFacing", this.entityData.get(DOCKING_PORT_FACING));
        tag.putBoolean("DockingAutoEnabled", this.isDockingAutoEnabled());
        tag.putInt("UndockTicks", this.undockTicksRemaining);
        tag.putDouble("LaunchSurfaceY", this.launchSurfaceY);
        tag.putDouble("MaxReachedAgl", this.maxReachedAgl);
        tag.putLong("StoredEnergyGj", this.storedEnergyGj);
        tag.putLong("StoredOxygen", this.storedOxygenDroplets);
        if (Math.abs(this.ascentFuelMultiplier - 1.0F) > 1.0E-4F) {
            tag.putFloat("AscentFuelMult", this.ascentFuelMultiplier);
        }
        if (Math.abs(this.weibullStressMultiplier - 1.0F) > 1.0E-4F) {
            tag.putFloat("WeibullStressMult", this.weibullStressMultiplier);
        }
        tag.putString("PadFacing", this.padFacing.getSerializedName());
        if (this.originTerminalPos != null) {
            tag.putLong("OriginTerminalPos", this.originTerminalPos.asLong());
        }
        tag.putInt("FlightTicks", this.flightTicks);
        tag.putInt("EmptyWatchdogTicks", this.emptyWatchdogTicks);
        tag.putInt("LesBurnTicks", this.lesBurnTicksRemaining);
        tag.putBoolean("SuborbitalAscentAttempt", this.suborbitalAscentAttempt);
        if (this.autonomousLaunch) {
            tag.putBoolean("AutonomousLaunch", true);
            tag.putInt("AutonomousOriginFreq", this.autonomousOriginFrequency);
            tag.putInt("AutonomousDestFreq", this.autonomousDestinationFrequency);
            if (this.autonomousOriginDimension != null) {
                tag.putString("AutonomousOriginDim", this.autonomousOriginDimension.location().toString());
            }
            if (this.autonomousOriginTerminalPos != null) {
                tag.putLong("AutonomousOriginTermPos", this.autonomousOriginTerminalPos.asLong());
            }
            if (this.autonomousOriginPadCenter != null) {
                tag.putLong("AutonomousOriginPadCenter", this.autonomousOriginPadCenter.asLong());
            }
            if (this.autonomousOriginControllerPos != null) {
                tag.putLong("AutonomousOriginCtrlPos", this.autonomousOriginControllerPos.asLong());
            }
            tag.putBoolean("AutonomousReturning", this.autonomousReturningToOrigin);
            if (this.autonomousTargetPadCenter != null) {
                tag.putLong("AutonomousTargetPadCenter", this.autonomousTargetPadCenter.asLong());
            }
            if (this.autonomousTargetTerminalPos != null) {
                tag.putLong("AutonomousTargetTermPos", this.autonomousTargetTerminalPos.asLong());
            }
        }

        if (!this.crewUuids.isEmpty()) {
            ListTag list = new ListTag();
            for (UUID uuid : this.crewUuids) {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Id", uuid);
                list.add(entry);
            }
            tag.put("CrewUuids", list);
        }
        CompoundTag cargoTag = new CompoundTag();
        ContainerHelper.saveAllItems(cargoTag, this.copyCargoStacks(), this.registryAccess());
        tag.put("Cargo", cargoTag);
    }
}
