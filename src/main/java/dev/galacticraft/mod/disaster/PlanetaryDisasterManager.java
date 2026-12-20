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

package dev.galacticraft.mod.disaster;

import dev.galacticraft.api.accessor.SatelliteAccessor;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.disaster.CoreDisasterEffects;
import dev.galacticraft.api.disaster.DisasterDefinition;
import dev.galacticraft.api.disaster.DisasterEffect;
import dev.galacticraft.api.disaster.DisasterEvents;
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.disaster.DisasterQuery;
import dev.galacticraft.api.disaster.DisasterSeverity;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.api.disaster.DisasterTargetTags;
import dev.galacticraft.api.disaster.VirtualDisasterImpact;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.time.UniversalClock;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.wear.WearableBlock;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.FallingMeteorEntity;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.environment.PlayerEnvironmentManager;
import dev.galacticraft.mod.network.s2c.DisasterEventVfxPayload;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import dev.galacticraft.mod.research.ResearchManager;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative RimWorld-inspired planetary disaster storyteller and runtime effect engine.
 */
public final class PlanetaryDisasterManager {
    private static final int STORYTELLER_ROLL_INTERVAL_TICKS = 200; // 10 s
    private static final double BASE_MEAN_INTERVAL_DAYS = 4.5D;
    private static final double MIN_GLOBAL_COOLDOWN_DAYS = 1.5D;
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final Map<ResourceKey<Level>, Set<ResourceLocation>> LOGICAL_PRESENCE = new ConcurrentHashMap<>();

    public static final DisasterQuery.Provider QUERY_PROVIDER = new DisasterQuery.Provider() {
        @Override
        public @NotNull Optional<DisasterSnapshot> active(@NotNull ServerLevel level) {
            return getPrimaryByPhase(level, DisasterPhase.ACTIVE);
        }

        @Override
        public @NotNull Optional<DisasterSnapshot> forecast(@NotNull ServerLevel level) {
            return getPrimaryByPhase(level, DisasterPhase.WARNING);
        }

        @Override
        public @NotNull List<DisasterSnapshot> allInDimension(@NotNull ServerLevel level) {
            PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
            if (data.getInstances().isEmpty()) {
                return List.of();
            }
            boolean orbital = hasOrbitalForecastSupport(level);
            List<DisasterSnapshot> result = new ArrayList<>(data.getInstances().size());
            for (PlanetaryDisasterSavedData.ActiveDisasterInstance inst : data.getInstances()) {
                result.add(toSnapshot(inst, orbital));
            }
            return Collections.unmodifiableList(result);
        }

        @Override
        public void registerLogicalPresence(@NotNull ResourceKey<Level> dimension, @NotNull ResourceLocation ownerId) {
            LOGICAL_PRESENCE.computeIfAbsent(dimension, k -> ConcurrentHashMap.newKeySet()).add(ownerId);
        }

        @Override
        public void unregisterLogicalPresence(@NotNull ResourceKey<Level> dimension, @NotNull ResourceLocation ownerId) {
            Set<ResourceLocation> owners = LOGICAL_PRESENCE.get(dimension);
            if (owners != null) {
                owners.remove(ownerId);
                if (owners.isEmpty()) {
                    LOGICAL_PRESENCE.remove(dimension, owners);
                }
            }
        }

        @Override
        public void recordCasualty(@NotNull ServerLevel level) {
            PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
            data.recordCasualty(UniversalClock.utcTick(level.getServer()));
        }
    };

    private PlanetaryDisasterManager() {
    }

    public static void clearServerCaches() {
        LOGICAL_PRESENCE.clear();
    }

    public static void onPlayerEnterDimension(@NotNull ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        if (data.getFirstLandingUtcTick() < 0L) {
            data.setFirstLandingUtcTick(UniversalClock.utcTick(level.getServer()));
        }
        syncToPlayer(player, level);
    }

    public static void onWorldTick(@NotNull ServerLevel level) {
        if (level.dimension().equals(Level.OVERWORLD)
                || level.dimension().equals(Level.NETHER)
                || level.dimension().equals(Level.END)) {
            // Overworld/vanilla dimensions only tick forced disasters, never natural storyteller rolls
            tickActiveDisastersOnly(level);
            return;
        }

        boolean hasPlayers = hasActivePlayers(level);
        boolean hasLogicalPresence = hasLogicalPresence(level.dimension());
        if (!hasPlayers && !hasLogicalPresence) {
            // Storyteller pauses completely in uninhabited dimensions
            return;
        }

        MinecraftServer server = level.getServer();
        long utcTick = UniversalClock.utcTick(server);
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        data.decayCasualtiesIfNeeded(utcTick);

        if (hasPlayers && data.getFirstLandingUtcTick() < 0L) {
            data.setFirstLandingUtcTick(utcTick);
        }

        boolean stateChanged = tickInstances(level, data, utcTick, hasPlayers);

        // Storyteller natural scheduling
        if (utcTick >= data.getNextRollUtcTick()) {
            data.setNextRollUtcTick(utcTick + STORYTELLER_ROLL_INTERVAL_TICKS);
            if (tryRollNaturalDisaster(level, data, utcTick, hasPlayers)) {
                stateChanged = true;
            }
        }

        if (hasPlayers && (stateChanged || (level.getGameTime() % 20L == 0L && !data.getInstances().isEmpty()))) {
            syncToDimension(level);
        }
    }

    private static void tickActiveDisastersOnly(@NotNull ServerLevel level) {
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        if (data.getInstances().isEmpty()) {
            return;
        }
        boolean hasPlayers = hasActivePlayers(level);
        long utcTick = UniversalClock.utcTick(level.getServer());
        boolean changed = tickInstances(level, data, utcTick, hasPlayers);
        if (hasPlayers && (changed || level.getGameTime() % 20L == 0L)) {
            syncToDimension(level);
        }
    }

    private static boolean tickInstances(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData data,
            long utcTick,
            boolean hasPlayers
    ) {
        if (data.getInstances().isEmpty()) {
            return false;
        }
        boolean changed = false;
        Registry<DisasterDefinition> registry = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        boolean orbital = hasOrbitalForecastSupport(level);
        float mercyScale = Math.max(0.70F, 1.0F - data.getRecentCasualties() * 0.08F);
        float effectiveSeverity = difficulty.disasterSeverityScale() * mercyScale;

        Iterator<PlanetaryDisasterSavedData.ActiveDisasterInstance> it = data.getInstances().iterator();
        while (it.hasNext()) {
            PlanetaryDisasterSavedData.ActiveDisasterInstance inst = it.next();
            DisasterDefinition def = registry.get(inst.disasterId);
            if (def == null) {
                it.remove();
                changed = true;
                continue;
            }

            if (inst.phase == DisasterPhase.WARNING) {
                inst.warningTicksRemaining--;
                if (inst.warningTicksRemaining <= 0) {
                    inst.phase = DisasterPhase.ACTIVE;
                    inst.warningTicksRemaining = 0;
                    changed = true;
                    DisasterSnapshot snapshot = toSnapshot(inst, orbital);
                    DisasterEvents.DISASTER_START.invoker().onDisasterEvent(level, snapshot);
                    if (hasPlayers) {
                        broadcastAlert(level, inst.disasterId, inst.severity, DisasterPhase.ACTIVE, inst.activeTicksRemaining);
                    }
                }
            } else if (inst.phase == DisasterPhase.ACTIVE) {
                inst.effectTickCounter++;
                if (hasPlayers) {
                    applyActiveEffects(level, inst, def, difficulty, effectiveSeverity);
                }
                inst.activeTicksRemaining--;
                if (inst.activeTicksRemaining <= 0) {
                    it.remove();
                    data.setLastDisasterEndUtcTick(utcTick);
                    changed = true;
                    DisasterSnapshot ended = new DisasterSnapshot(inst.disasterId, inst.severity, DisasterPhase.NONE, 0, inst.activeTotalTicks, orbital);
                    DisasterEvents.DISASTER_END.invoker().onDisasterEvent(level, ended);
                    if (hasPlayers) {
                        for (ServerPlayer player : level.players()) {
                            player.displayClientMessage(
                                    Component.translatable("message.galacticraft.disaster.ended", disasterDisplayName(inst.disasterId))
                                            .withStyle(ChatFormatting.GREEN),
                                    false
                            );
                        }
                    }
                }
            }
        }
        data.setDirty();
        return changed;
    }

    private static boolean tryRollNaturalDisaster(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData data,
            long utcTick,
            boolean hasPlayers
    ) {
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        long firstLanding = data.getFirstLandingUtcTick();
        if (firstLanding < 0L) {
            return false;
        }

        // Grace period after first landing on this body
        long graceTicks = (long) difficulty.disasterGraceDays() * UniversalClock.EARTH_DAY_TICKS;
        if (utcTick - firstLanding < graceTicks) {
            return false;
        }

        // Do not stack multiple natural events if one is already warning or extreme is running
        boolean hasExtreme = false;
        for (PlanetaryDisasterSavedData.ActiveDisasterInstance inst : data.getInstances()) {
            if (inst.severity == DisasterSeverity.EXTREME) {
                hasExtreme = true;
            }
            if (!inst.forced) {
                return false;
            }
        }

        double freqScale = Math.max(0.1D, difficulty.disasterFrequencyScale());
        long anchor = data.getLastDisasterEndUtcTick() >= 0L ? data.getLastDisasterEndUtcTick() : (firstLanding + graceTicks);
        double daysSinceAnchor = Math.max(0.0D, (utcTick - anchor) / (double) UniversalClock.EARTH_DAY_TICKS);
        double minCooldownDays = MIN_GLOBAL_COOLDOWN_DAYS / freqScale;
        if (daysSinceAnchor < minCooldownDays) {
            return false;
        }

        List<Map.Entry<ResourceLocation, DisasterDefinition>> eligible = findEligibleDisasters(level, hasExtreme, daysSinceAnchor, freqScale);
        if (eligible.isEmpty()) {
            return false;
        }

        // RimWorld-style escalating probability over mean interval with casualty mercy factor
        double meanDays = BASE_MEAN_INTERVAL_DAYS / freqScale;
        double progress = Mth.clamp((daysSinceAnchor - minCooldownDays) / Math.max(0.5D, meanDays), 0.05D, 2.0D);
        double mercyFactor = 1.0D / (1.0D + 0.35D * data.getRecentCasualties());
        double rollChance = Mth.clamp(0.012D * progress * mercyFactor, 0.001D, 0.25D);
        if (data.nextRandomDouble() >= rollChance) {
            return false;
        }

        // Weighted selection
        double totalWeight = 0.0D;
        for (var entry : eligible) {
            totalWeight += Math.max(0.01F, entry.getValue().weight());
        }
        double pick = data.nextRandomDouble() * totalWeight;
        Map.Entry<ResourceLocation, DisasterDefinition> chosen = eligible.get(eligible.size() - 1);
        for (var entry : eligible) {
            pick -= Math.max(0.01F, entry.getValue().weight());
            if (pick <= 0.0D) {
                chosen = entry;
                break;
            }
        }

        ResourceLocation chosenId = chosen.getKey();
        DisasterDefinition def = chosen.getValue();
        long instanceSeed = data.nextRandomLong();
        RandomSource rng = RandomSource.create(instanceSeed);
        int duration = Math.max(200, def.durationTicks().sample(rng));

        if (!hasPlayers) {
            // Offline logical presence (e.g., addons/colonies): publish VirtualDisasterImpact
            data.setLastDisasterEndUtcTick(utcTick + duration);
            DisasterEvents.VIRTUAL_IMPACT.invoker().onVirtualImpact(
                    level,
                    new VirtualDisasterImpact(level.dimension(), chosenId, def.severity(), duration, def.effects())
            );
            return true;
        }

        boolean orbital = hasOrbitalForecastSupport(level);
        int rawWarning = Math.max(0, def.warningLeadTicks().sample(rng));
        int warningTicks = orbital ? rawWarning : Math.max(200, rawWarning / 2);

        startDisasterInstance(level, data, chosenId, def, warningTicks, duration, false, instanceSeed, orbital);
        return true;
    }

    /**
     * Forces a specific disaster immediately (or with custom warning lead ticks) bypassing grace and cooldown.
     */
    public static boolean forceDisaster(
            @NotNull ServerLevel level,
            @NotNull ResourceLocation disasterId,
            int warningTicksOverride
    ) {
        Registry<DisasterDefinition> registry = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        DisasterDefinition def = registry.get(disasterId);
        if (def == null) {
            return false;
        }
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        long instanceSeed = data.nextRandomLong();
        RandomSource rng = RandomSource.create(instanceSeed);
        int duration = Math.max(200, def.durationTicks().sample(rng));
        boolean orbital = hasOrbitalForecastSupport(level);
        int warningTicks = warningTicksOverride >= 0
                ? warningTicksOverride
                : (orbital ? def.warningLeadTicks().sample(rng) : def.warningLeadTicks().sample(rng) / 2);

        // Replace existing instance with same ID if already running
        data.getInstances().removeIf(inst -> inst.disasterId.equals(disasterId));
        startDisasterInstance(level, data, disasterId, def, warningTicks, duration, true, instanceSeed, orbital);
        syncToDimension(level);
        return true;
    }

    /**
     * Clears all active and warning disasters in {@code level}.
     */
    public static int clearDisasters(@NotNull ServerLevel level) {
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        int count = data.getInstances().size();
        if (count == 0) {
            return 0;
        }
        boolean orbital = hasOrbitalForecastSupport(level);
        List<PlanetaryDisasterSavedData.ActiveDisasterInstance> copy = new ArrayList<>(data.getInstances());
        data.getInstances().clear();
        data.setDirty();
        for (var inst : copy) {
            DisasterEvents.DISASTER_END.invoker().onDisasterEvent(
                    level,
                    new DisasterSnapshot(inst.disasterId, inst.severity, DisasterPhase.NONE, 0, inst.activeTotalTicks, orbital)
            );
        }
        syncToDimension(level);
        return count;
    }

    public static void setSeed(@NotNull ServerLevel level, long seed) {
        PlanetaryDisasterSavedData.get(level).setRngSeed(seed);
    }

    private static void startDisasterInstance(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData data,
            @NotNull ResourceLocation id,
            @NotNull DisasterDefinition def,
            int warningTicks,
            int durationTicks,
            boolean forced,
            long instanceSeed,
            boolean orbital
    ) {
        DisasterPhase initialPhase = warningTicks > 0 ? DisasterPhase.WARNING : DisasterPhase.ACTIVE;
        PlanetaryDisasterSavedData.ActiveDisasterInstance inst = new PlanetaryDisasterSavedData.ActiveDisasterInstance(
                id,
                def.severity(),
                initialPhase,
                warningTicks,
                warningTicks,
                durationTicks,
                durationTicks,
                forced,
                instanceSeed
        );
        data.getInstances().add(inst);
        data.setDirty();

        DisasterSnapshot snapshot = toSnapshot(inst, orbital);
        if (initialPhase == DisasterPhase.WARNING) {
            DisasterEvents.DISASTER_WARNING.invoker().onDisasterEvent(level, snapshot);
            broadcastAlert(level, id, def.severity(), DisasterPhase.WARNING, warningTicks);
        } else {
            DisasterEvents.DISASTER_START.invoker().onDisasterEvent(level, snapshot);
            broadcastAlert(level, id, def.severity(), DisasterPhase.ACTIVE, durationTicks);
        }
    }

    private static void applyActiveEffects(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull DisasterDefinition def,
            @NotNull GCModDifficulty difficulty,
            float effectiveSeverity
    ) {
        int tick = inst.effectTickCounter;
        for (DisasterEffect effect : def.effects()) {
            if (effect instanceof CoreDisasterEffects.BlockImpact blockImpact) {
                int interval = Math.max(15, Math.round(blockImpact.intervalTicks() / Math.max(0.5F, effectiveSeverity)));
                if (tick % interval == 0) {
                    triggerBlockImpact(level, inst, blockImpact, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.GroundShake shake) {
                if (tick % 20 == 0) {
                    triggerGroundShake(level, inst, shake, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.GridSurge surge) {
                if (tick % 40 == 0) {
                    triggerGridSurge(level, surge, difficulty, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.EntityForce force) {
                if (tick % 4 == 0) {
                    applyEntityWindForce(level, force, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.Corrosion corrosion) {
                if (tick % 40 == 0) {
                    applyCorrosion(level, inst, corrosion, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.TemperatureOffset tempOffset && tempOffset.crackRegularGlass()) {
                if (tick % 40 == 0) {
                    crackExposedRegularGlass(level, inst, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.PartWearRate wearRate) {
                if (tick % 60 == 0 && wearRate.multiplier() > 1.0F) {
                    applyAmbientMachineWear(level, wearRate.multiplier() - 1.0F, difficulty, effectiveSeverity);
                }
            }
        }
    }

    private static void triggerBlockImpact(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.BlockImpact impact,
            float effectiveSeverity
    ) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 0x9E3779B97F4A7C15L));
        ServerPlayer target = players.get(rng.nextInt(players.size()));
        if (target.isSpectator()) {
            return;
        }
        int dx = rng.nextInt(49) - 24;
        int dz = rng.nextInt(49) - 24;
        int targetX = target.getBlockX() + dx;
        int targetZ = target.getBlockZ() + dz;
        if (!level.hasChunk(targetX >> 4, targetZ >> 4)) {
            return;
        }

        if ("lightning".equals(impact.projectileKind())) {
            BlockPos strikePos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(targetX, 0, targetZ));
            var outcome = DisasterDamagePipeline.evaluateBlockImpact(
                    level, strikePos.below(), inst.disasterId, "lightning", effectiveSeverity, null
            );
            if (outcome != DisasterDamagePipeline.ImpactOutcome.INTERCEPTED_BY_DEFENSE) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(strikePos.getX() + 0.5D, strikePos.getY(), strikePos.getZ() + 0.5D);
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
            }
            return;
        }

        // Spawn FallingMeteorEntity routed through DisasterDamagePipeline on impact
        int spawnY = Math.min(level.getMaxBuildHeight() - 8, target.getBlockY() + 64);
        FallingMeteorEntity meteor = new FallingMeteorEntity(GCEntityTypes.FALLING_METEOR, level);
        meteor.setPos(targetX + 0.5D, spawnY, targetZ + 0.5D);
        int maxSize = Math.max(1, impact.maxSize());
        meteor.setSize(1 + rng.nextInt(maxSize));
        meteor.setSourceDisasterId(inst.disasterId);
        meteor.setDeltaMovement((rng.nextDouble() - 0.5D) * 0.25D, -0.55D, (rng.nextDouble() - 0.5D) * 0.25D);
        level.addFreshEntity(meteor);
    }

    private static void triggerGroundShake(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.GroundShake shake,
            float effectiveSeverity
    ) {
        RoomRegistry roomRegistry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (roomRegistry == null || roomRegistry.getAllRooms().isEmpty()) {
            return;
        }
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 31L));
        float chance = shake.breachChancePerSecond() * effectiveSeverity;
        for (RoomRecord room : roomRegistry.getAllRooms()) {
            if (room.shell.isEmpty() || rng.nextFloat() >= chance) {
                continue;
            }
            int pickIndex = rng.nextInt(room.shell.size());
            LongIterator it = room.shell.iterator();
            long chosenPacked = 0L;
            for (int i = 0; i <= pickIndex && it.hasNext(); i++) {
                chosenPacked = it.nextLong();
            }
            BlockPos shellPos = BlockPos.of(chosenPacked);
            if (level.isLoaded(shellPos)) {
                DisasterDamagePipeline.evaluateBlockImpact(
                        level, shellPos, inst.disasterId, "ground_shake", effectiveSeverity, null
                );
            }
        }
    }

    private static void triggerGridSurge(
            @NotNull ServerLevel level,
            @NotNull CoreDisasterEffects.GridSurge surge,
            @NotNull GCModDifficulty difficulty,
            float effectiveSeverity
    ) {
        long drain = Math.max(100L, Math.round(surge.drainPerPulse() * effectiveSeverity));
        float wear = Math.max(0.5F, surge.wearAmount() * effectiveSeverity);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int arcsEmitted = 0;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            BlockPos center = player.blockPosition();
            for (int dx = -12; dx <= 12; dx += 2) {
                for (int dy = -6; dy <= 6; dy += 2) {
                    for (int dz = -12; dz <= 12; dz += 2) {
                        cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        if (!level.isLoaded(cursor)) {
                            continue;
                        }
                        BlockEntity be = level.getBlockEntity(cursor);
                        if (be == null) {
                            continue;
                        }
                        if (be instanceof MachineMaintenanceHost host && host.gc$isEmShielded()) {
                            continue;
                        }
                        BlockState state = level.getBlockState(cursor);
                        boolean hitMachine = false;
                        EnergyStorage storage = EnergyStorage.SIDED.find(level, cursor, state, be, null);
                        if (storage != null && storage.supportsExtraction()) {
                            try (Transaction tx = Transaction.openOuter()) {
                                if (storage.extract(drain, tx) > 0L) {
                                    hitMachine = true;
                                }
                                tx.commit();
                            }
                        }
                        WearableBlock wearable = WearableBlock.LOOKUP.find(level, cursor, state, be, null);
                        if (wearable != null) {
                            wearable.applyWear(wear, difficulty);
                            hitMachine = true;
                        }
                        if (hitMachine && arcsEmitted < 4) {
                            arcsEmitted++;
                            double mx = cursor.getX() + 0.5D;
                            double my = cursor.getY() + 0.85D;
                            double mz = cursor.getZ() + 0.5D;
                            DisasterEventVfxPayload arc = new DisasterEventVfxPayload(
                                    DisasterEventVfxPayload.KIND_EM_ARC,
                                    mx, my, mz,
                                    mx + (level.random.nextDouble() - 0.5D) * 2.2D,
                                    my + 1.8D + level.random.nextDouble() * 1.6D,
                                    mz + (level.random.nextDouble() - 0.5D) * 2.2D,
                                    effectiveSeverity
                            );
                            for (ServerPlayer near : PlayerLookup.around(level, cursor, 96.0D)) {
                                ServerPlayNetworking.send(near, arc);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void applyEntityWindForce(
            @NotNull ServerLevel level,
            @NotNull CoreDisasterEffects.EntityForce force,
            float effectiveSeverity
    ) {
        double fx = force.forceX() * effectiveSeverity;
        double fz = force.forceZ() * effectiveSeverity;
        double maxSpeed = Math.max(0.1D, force.maxSpeed());
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.getAbilities().flying) {
                continue;
            }
            BlockPos pos = player.blockPosition();
            if (!level.canSeeSky(pos) || PlayerEnvironmentManager.isInsidePressurizedCabin(player)) {
                continue;
            }
            Vec3 vel = player.getDeltaMovement();
            double nx = Mth.clamp(vel.x + fx, -maxSpeed, maxSpeed);
            double nz = Mth.clamp(vel.z + fz, -maxSpeed, maxSpeed);
            player.setDeltaMovement(nx, vel.y, nz);
            player.hurtMarked = true;
        }
    }

    private static void applyCorrosion(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.Corrosion corrosion,
            float effectiveSeverity
    ) {
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 17L));
        int armorDamage = Math.max(1, Math.round(corrosion.armorWearRate() * effectiveSeverity));
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }
            BlockPos pos = player.blockPosition();
            if (!level.canSeeSky(pos) || PlayerEnvironmentManager.isInsidePressurizedCabin(player)) {
                continue;
            }
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack armor = player.getItemBySlot(slot);
                if (!armor.isEmpty() && armor.isDamageableItem()) {
                    armor.hurtAndBreak(armorDamage, player, slot);
                }
            }
            if (rng.nextFloat() < corrosion.blockCorrosionChance() * effectiveSeverity) {
                BlockPos sample = pos.offset(rng.nextInt(17) - 8, rng.nextInt(5) - 2, rng.nextInt(17) - 8);
                if (level.isLoaded(sample) && level.canSeeSky(sample.above())) {
                    DisasterDamagePipeline.evaluateBlockImpact(
                            level, sample, inst.disasterId, "corrosion", effectiveSeverity, null
                    );
                }
            }
        }
    }

    private static void crackExposedRegularGlass(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            float effectiveSeverity
    ) {
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 43L));
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            BlockPos center = player.blockPosition();
            for (int attempt = 0; attempt < 4; attempt++) {
                BlockPos sample = center.offset(rng.nextInt(17) - 8, rng.nextInt(9) - 4, rng.nextInt(17) - 8);
                if (!level.isLoaded(sample)) {
                    continue;
                }
                BlockState state = level.getBlockState(sample);
                if (DisasterDamagePipeline.isFragileGlass(level, sample, state)) {
                    DisasterDamagePipeline.evaluateBlockImpact(
                            level, sample, inst.disasterId, "thermal_crack", effectiveSeverity, null
                    );
                    break;
                }
            }
        }
    }

    private static void applyAmbientMachineWear(
            @NotNull ServerLevel level,
            float extraWearFactor,
            @NotNull GCModDifficulty difficulty,
            float effectiveSeverity
    ) {
        float wearAmount = Math.max(0.25F, extraWearFactor * 0.75F * effectiveSeverity);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            BlockPos center = player.blockPosition();
            for (int dx = -10; dx <= 10; dx += 2) {
                for (int dy = -4; dy <= 4; dy += 2) {
                    for (int dz = -10; dz <= 10; dz += 2) {
                        cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        if (!level.isLoaded(cursor) || !level.canSeeSky(cursor.above())) {
                            continue;
                        }
                        BlockEntity be = level.getBlockEntity(cursor);
                        if (be == null) {
                            continue;
                        }
                        WearableBlock wearable = WearableBlock.LOOKUP.find(level, cursor, level.getBlockState(cursor), be, null);
                        if (wearable != null) {
                            wearable.applyWear(wearAmount, difficulty);
                        }
                    }
                }
            }
        }
    }

    // ---- Cross-system Query Modifiers (called by Solar Panels, Oxygen Collectors, Environment, Telemetry, LaunchQuery) ----

    public static double getSolarOutputMultiplier(@NotNull ServerLevel level) {
        double mult = 1.0D;
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase != DisasterPhase.ACTIVE) {
                continue;
            }
            DisasterDefinition def = reg.get(inst.disasterId);
            if (def == null) {
                continue;
            }
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.SolarOutput solar) {
                    mult *= Mth.clamp(solar.multiplier(), 0.0F, 2.0F);
                }
            }
        }
        return mult;
    }

    public static double getCollectorEfficiencyMultiplier(@NotNull ServerLevel level) {
        double mult = 1.0D;
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase != DisasterPhase.ACTIVE) {
                continue;
            }
            DisasterDefinition def = reg.get(inst.disasterId);
            if (def == null) {
                continue;
            }
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.CollectorClog clog) {
                    mult *= Mth.clamp(clog.efficiencyMultiplier(), 0.0F, 1.0F);
                }
            }
        }
        return mult;
    }

    public static float getAddedRadiationMSvPerHour(@NotNull ServerLevel level) {
        float added = 0.0F;
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase != DisasterPhase.ACTIVE) {
                continue;
            }
            DisasterDefinition def = reg.get(inst.disasterId);
            if (def == null) {
                continue;
            }
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.RadiationDose rad) {
                    added += Math.max(0.0F, rad.addedMSvPerHour());
                }
            }
        }
        return added;
    }

    public static float getTemperatureOffsetC(@NotNull ServerLevel level) {
        float offset = 0.0F;
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase != DisasterPhase.ACTIVE) {
                continue;
            }
            DisasterDefinition def = reg.get(inst.disasterId);
            if (def == null) {
                continue;
            }
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.TemperatureOffset temp) {
                    offset += temp.deltaCelsius();
                }
            }
        }
        return offset;
    }

    public static float getThermalLoadMultiplier(@NotNull ServerLevel level) {
        float mult = 1.0F;
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase != DisasterPhase.ACTIVE) {
                continue;
            }
            DisasterDefinition def = reg.get(inst.disasterId);
            if (def == null) {
                continue;
            }
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.ThermalLoad load) {
                    mult *= Math.max(1.0F, load.multiplier());
                }
            }
        }
        return mult;
    }

    public static float getTelemetryScienceBonusMultiplier(@NotNull ServerLevel level) {
        float mult = 1.0F;
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase != DisasterPhase.ACTIVE) {
                continue;
            }
            DisasterDefinition def = reg.get(inst.disasterId);
            if (def == null) {
                continue;
            }
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.TelemetryBlackout blackout) {
                    mult = Math.max(mult, blackout.scienceBonusMultiplier());
                }
            }
        }
        return mult;
    }

    public static boolean isLaunchBlockedByDisaster(@NotNull ServerLevel level) {
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase != DisasterPhase.ACTIVE) {
                continue;
            }
            DisasterDefinition def = reg.get(inst.disasterId);
            if (def == null) {
                continue;
            }
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.TelemetryBlackout blackout && blackout.blocksLaunch()) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---- Matching, Forecast, Sync & Helpers ----

    public static boolean matchesDimension(@NotNull ServerLevel level, @NotNull DisasterDefinition def) {
        Holder<CelestialBody<?, ?>> body = level.galacticraft$getCelestialBody();
        if (body != null && def.targets().contains(body)) {
            return true;
        }
        if (def.fallbackDimensionTypes().isPresent()) {
            var fallbackTag = def.fallbackDimensionTypes().get();
            if (level.dimensionTypeRegistration().is(fallbackTag)) {
                return true;
            }
            if (fallbackTag.equals(DisasterTargetTags.ORBITAL_STATION) && body != null && body.value().isSatellite()) {
                return true;
            }
        }
        return false;
    }

    public static @NotNull List<Map.Entry<ResourceLocation, DisasterDefinition>> findEligibleDisasters(
            @NotNull ServerLevel level,
            boolean excludeExtreme,
            double daysSinceAnchor,
            double freqScale
    ) {
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        List<Map.Entry<ResourceLocation, DisasterDefinition>> matches = new ArrayList<>();
        for (var entry : reg.entrySet()) {
            DisasterDefinition def = entry.getValue();
            if (excludeExtreme && def.severity() == DisasterSeverity.EXTREME) {
                continue;
            }
            if (def.weight() <= 0.0F) {
                continue;
            }
            if (daysSinceAnchor < (def.minIntervalDays() / freqScale)) {
                continue;
            }
            if (matchesDimension(level, def)) {
                matches.add(Map.entry(entry.getKey().location(), def));
            }
        }
        return matches;
    }

    public static boolean hasOrbitalForecastSupport(@NotNull ServerLevel level) {
        Holder<CelestialBody<?, ?>> body = level.galacticraft$getCelestialBody();
        if (body != null) {
            if (body.value().isSatellite()) {
                return true;
            }
            Optional<ResourceKey<CelestialBody<?, ?>>> key = body.unwrapKey();
            if (key.isPresent()) {
                ResourceLocation bodyId = key.get().location();
                if (ResearchManager.get(level).isBodyMapped(bodyId)) {
                    return true;
                }
                if (level.getServer() instanceof SatelliteAccessor accessor) {
                    for (var sat : accessor.galacticraft$getSatellites().values()) {
                        if (sat.parent().isPresent() && sat.parent().get().equals(key.get())) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasActivePlayers(@NotNull ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasLogicalPresence(@NotNull ResourceKey<Level> dimension) {
        Set<ResourceLocation> owners = LOGICAL_PRESENCE.get(dimension);
        return owners != null && !owners.isEmpty();
    }

    private static @NotNull Optional<DisasterSnapshot> getPrimaryByPhase(@NotNull ServerLevel level, @NotNull DisasterPhase phase) {
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        boolean orbital = hasOrbitalForecastSupport(level);
        PlanetaryDisasterSavedData.ActiveDisasterInstance best = null;
        for (var inst : data.getInstances()) {
            if (inst.phase != phase) {
                continue;
            }
            if (best == null || inst.severity.id() > best.severity.id()) {
                best = inst;
            }
        }
        return best != null ? Optional.of(toSnapshot(best, orbital)) : Optional.empty();
    }

    private static @NotNull DisasterSnapshot toSnapshot(
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            boolean orbital
    ) {
        int rem = inst.phase == DisasterPhase.WARNING ? inst.warningTicksRemaining : inst.activeTicksRemaining;
        int total = inst.phase == DisasterPhase.WARNING ? Math.max(1, inst.warningTotalTicks) : Math.max(1, inst.activeTotalTicks);
        return new DisasterSnapshot(inst.disasterId, inst.severity, inst.phase, rem, total, orbital);
    }

    public static void syncToDimension(@NotNull ServerLevel level) {
        if (level.players().isEmpty()) {
            return;
        }
        DisasterSyncPayload payload = buildSyncPayload(level);
        for (ServerPlayer player : level.players()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void syncToPlayer(@NotNull ServerPlayer player, @NotNull ServerLevel level) {
        ServerPlayNetworking.send(player, buildSyncPayload(level));
    }

    public static @NotNull DisasterSyncPayload buildSyncPayload(@NotNull ServerLevel level) {
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        if (data.getInstances().isEmpty()) {
            return DisasterSyncPayload.clear();
        }
        PlanetaryDisasterSavedData.ActiveDisasterInstance primary = null;
        for (var inst : data.getInstances()) {
            if (primary == null) {
                primary = inst;
            } else if (inst.phase == DisasterPhase.ACTIVE && primary.phase != DisasterPhase.ACTIVE) {
                primary = inst;
            } else if (inst.phase == primary.phase && inst.severity.id() > primary.severity.id()) {
                primary = inst;
            }
        }
        if (primary == null) {
            return DisasterSyncPayload.clear();
        }
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        DisasterDefinition def = reg.get(primary.disasterId);
        float shake = 0.0F;
        float windStrength = 0.0F;
        ResourceLocation skyEffect = DisasterSyncPayload.NONE_ID;
        if (def != null) {
            skyEffect = def.skyEffect().orElse(DisasterSyncPayload.NONE_ID);
            for (DisasterEffect effect : def.effects()) {
                if (effect instanceof CoreDisasterEffects.GroundShake gs && primary.phase == DisasterPhase.ACTIVE) {
                    shake = Math.max(shake, gs.intensity());
                } else if (effect instanceof CoreDisasterEffects.EntityForce ef) {
                    windStrength = Math.max(windStrength, (float) Math.hypot(ef.forceX(), ef.forceZ()) * 25.0F);
                } else if (effect instanceof CoreDisasterEffects.ThermalLoad || effect instanceof CoreDisasterEffects.Corrosion) {
                    windStrength = Math.max(windStrength, 0.75F);
                }
            }
        }
        boolean orbital = hasOrbitalForecastSupport(level);
        int rem = primary.phase == DisasterPhase.WARNING ? primary.warningTicksRemaining : primary.activeTicksRemaining;
        int total = primary.phase == DisasterPhase.WARNING ? Math.max(1, primary.warningTotalTicks) : Math.max(1, primary.activeTotalTicks);
        float intensity = primary.computeIntensity();
        int elapsedActive = primary.phase == DisasterPhase.ACTIVE
                ? Math.max(0, primary.activeTotalTicks - primary.activeTicksRemaining)
                : 0;
        return new DisasterSyncPayload(
                true,
                primary.disasterId,
                (byte) primary.severity.id(),
                (byte) primary.phase.id(),
                rem,
                total,
                intensity,
                primary.windAngleRad,
                Mth.clamp(windStrength, 0.0F, 1.5F),
                shake,
                elapsedActive,
                skyEffect,
                orbital
        );
    }

    private static void broadcastAlert(
            @NotNull ServerLevel level,
            @NotNull ResourceLocation disasterId,
            @NotNull DisasterSeverity severity,
            @NotNull DisasterPhase phase,
            int ticks
    ) {
        int seconds = Math.max(1, ticks / 20);
        ChatFormatting color = switch (severity) {
            case EXTREME -> ChatFormatting.RED;
            case HIGH -> ChatFormatting.GOLD;
            case MODERATE -> ChatFormatting.YELLOW;
        };
        String key = phase == DisasterPhase.WARNING
                ? "message.galacticraft.disaster.warning"
                : "message.galacticraft.disaster.started";
        Component msg = Component.translatable(key, disasterDisplayName(disasterId), seconds).withStyle(color);
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(msg, false);
        }
    }

    public static @NotNull Component disasterDisplayName(@NotNull ResourceLocation id) {
        return Component.translatable("disaster." + id.getNamespace() + "." + id.getPath());
    }
}
