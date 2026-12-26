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
import dev.galacticraft.api.disaster.DisasterBlockDamageMode;
import dev.galacticraft.api.disaster.DisasterDefinition;
import dev.galacticraft.api.disaster.DisasterEffect;
import dev.galacticraft.api.disaster.DisasterEvents;
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.disaster.DisasterQuery;
import dev.galacticraft.api.disaster.DisasterSeverity;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.api.disaster.DisasterTargetTags;
import dev.galacticraft.api.disaster.VirtualDisasterImpact;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.suit.AcidProtection;
import dev.galacticraft.api.suit.SuitProtectionProfile;
import dev.galacticraft.api.time.UniversalClock;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.wear.WearableBlock;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.FallingMeteorEntity;
import dev.galacticraft.mod.content.entity.damage.GCDamageTypes;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.environment.PlayerEnvironmentManager;
import dev.galacticraft.mod.network.s2c.DisasterEventVfxPayload;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.particle.ScaleParticleType;
import dev.galacticraft.mod.research.ResearchManager;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import eu.pb4.common.protection.api.CommonProtection;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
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
 * Server-authoritative RimWorld-inspired planetary disaster storyteller and runtime physics engine
 * supporting {@code CAT I..IV} intensity tiers, realistic blast-resistance cratering, seismic
 * S-wave jolts &amp; fissures, cryogenic freezing/frost, CME grid surges, and Venusian acid corrosion.
 */
public final class PlanetaryDisasterManager {
    private static final int STORYTELLER_ROLL_INTERVAL_TICKS = 200; // 10 s
    private static final double BASE_MEAN_INTERVAL_DAYS = 4.5D;
    private static final double MIN_GLOBAL_COOLDOWN_DAYS = 1.5D;
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final ScaleParticleType ACID_VAPOR_BURST = new ScaleParticleType(GCParticleTypes.ACID_VAPOR_PARTICLE, 1.1F);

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

        // Planetary snow sublimation: solar warming & thin-atmosphere/vacuum pressure gradually sublimate
        // exposed natural cryo snow directly into vapor once a cryogenic cold wave is no longer active.
        if (hasPlayers && (level.getGameTime() % 20L == 0L)) {
            tickPlanetarySnowSublimation(level, data);
        }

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
                        broadcastAlert(level, inst.disasterId, inst.severity, inst.intensityScale, DisasterPhase.ACTIVE, inst.activeTicksRemaining);
                    }
                }
            } else if (inst.phase == DisasterPhase.ACTIVE) {
                inst.effectTickCounter++;
                // Subtle natural compass drift so wind streams shift organically over the storm lifecycle
                inst.windAngleRad += 0.00065F * Mth.sin((inst.effectTickCounter + (inst.instanceSeed & 0xFFL)) * 0.012F);
                if (inst.dynamicEvolution && stepOrganicEvolution(level, inst, difficulty, hasPlayers)) {
                    changed = true;
                }
                if (hasPlayers) {
                    float effectiveSeverity = difficulty.disasterSeverityScale() * mercyScale * inst.intensityScale;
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
                        boolean hardcore = difficulty == GCModDifficulty.HARDCORE;
                        for (ServerPlayer player : level.players()) {
                            if (hardcore && !player.isCreative() && !player.isSpectator()) {
                                continue;
                            }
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

        // Do not stack multiple natural events if one is already running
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
        // Natural disasters ALWAYS start gently at CAT I and evolve organically (escalate, hold, or subside)
        float intensityScale = DisasterIntensityCategory.rollInitialCatIScale(rng);

        if (!hasPlayers) {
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

        startDisasterInstance(level, data, chosenId, def, warningTicks, duration, false, instanceSeed, intensityScale, true, orbital);
        return true;
    }

    /**
     * Forces a specific disaster at baseline {@code 1.0x} ({@code CAT II}) fixed intensity.
     */
    public static boolean forceDisaster(
            @NotNull ServerLevel level,
            @NotNull ResourceLocation disasterId,
            int warningTicksOverride
    ) {
        return forceDisaster(level, disasterId, warningTicksOverride, 1.0F);
    }

    /**
     * Forces a specific disaster with optional custom {@code intensityScale} ({@code 0.55..1.65}).
     * Passing a value {@code <= 0} starts the disaster naturally at {@code CAT I} with full dynamic
     * storm evolution enabled (escalating through {@code CAT II..IV} or dissipating organically).
     */
    public static boolean forceDisaster(
            @NotNull ServerLevel level,
            @NotNull ResourceLocation disasterId,
            int warningTicksOverride,
            float intensityScaleOverride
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
        boolean dynamicEvolution = intensityScaleOverride <= 0.0F;
        float intensityScale = dynamicEvolution
                ? DisasterIntensityCategory.rollInitialCatIScale(rng)
                : DisasterIntensityCategory.clampScale(intensityScaleOverride);
        boolean orbital = hasOrbitalForecastSupport(level);
        int warningTicks = warningTicksOverride >= 0
                ? warningTicksOverride
                : (orbital ? def.warningLeadTicks().sample(rng) : def.warningLeadTicks().sample(rng) / 2);

        data.getInstances().removeIf(inst -> inst.disasterId.equals(disasterId));
        startDisasterInstance(level, data, disasterId, def, warningTicks, duration, true, instanceSeed, intensityScale, dynamicEvolution, orbital);
        syncToDimension(level);
        return true;
    }

    public static float getInstanceIntensityScale(@NotNull ServerLevel level, @NotNull ResourceLocation disasterId) {
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.disasterId.equals(disasterId)) {
                return inst.intensityScale;
            }
        }
        return 1.0F;
    }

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
            float intensityScale,
            boolean dynamicEvolution,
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
                instanceSeed,
                intensityScale,
                dynamicEvolution
        );
        data.getInstances().add(inst);
        data.setDirty();

        DisasterSnapshot snapshot = toSnapshot(inst, orbital);
        if (initialPhase == DisasterPhase.WARNING) {
            DisasterEvents.DISASTER_WARNING.invoker().onDisasterEvent(level, snapshot);
            broadcastAlert(level, id, def.severity(), inst.intensityScale, DisasterPhase.WARNING, warningTicks);
        } else {
            DisasterEvents.DISASTER_START.invoker().onDisasterEvent(level, snapshot);
            broadcastAlert(level, id, def.severity(), inst.intensityScale, DisasterPhase.ACTIVE, durationTicks);
        }
    }

    /**
     * Advances organic planetary storm evolution: glides {@code intensityScale} smoothly toward
     * {@code targetIntensityScale} every tick (no sudden category pops), triggers natural gravitational
     * settling during the final quarter of the storm, and rolls periodic Markov transitions every
     * 12-21 seconds (escalating step-by-step from CAT I toward CAT II..IV, holding peak stasis, or
     * dissipating naturally).
     */
    private static boolean stepOrganicEvolution(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull GCModDifficulty difficulty,
            boolean hasPlayers
    ) {
        DisasterIntensityCategory beforeCat = DisasterIntensityCategory.fromScale(inst.intensityScale);

        // Final-quarter natural gravitational settling: commit smoothly to MIN_SCALE and skip Markov rolls
        // so CAT III/IV superstorms always taper organically through CAT III -> II -> I instead of truncating!
        int decayWindow = Math.min(640, Math.max(180, inst.activeTotalTicks / 4));
        boolean inDecayWindow = inst.activeTicksRemaining <= decayWindow;
        boolean shortened = false;
        if (inDecayWindow) {
            inst.subsiding = true;
            inst.targetIntensityScale = DisasterIntensityCategory.MIN_SCALE;
        } else if (inst.effectTickCounter >= inst.nextEvolutionTick) {
            // Periodic Markov evolution roll (every 240..420 ticks = 12..21s) using ACTUAL live intensityScale
            RandomSource evoRng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 0x9E3779B97F4A7C15L));
            inst.nextEvolutionTick = inst.effectTickCounter + 240 + evoRng.nextInt(180);
            DisasterWaveMath.StormEvolutionStep step = DisasterWaveMath.rollNextStormEvolution(
                    evoRng,
                    inst.intensityScale,
                    inst.subsiding,
                    difficulty.disasterSeverityScale()
            );
            inst.targetIntensityScale = DisasterIntensityCategory.clampScale(step.nextTargetScale());
            inst.subsiding = step.subsiding();
            if (step.dissipateSoon() && beforeCat == DisasterIntensityCategory.CAT_I) {
                // Weak CAT I squall fizzles out organically over ~10-15s instead of dragging on
                int newRem = Math.min(inst.activeTicksRemaining, 220 + evoRng.nextInt(80));
                if (newRem < inst.activeTicksRemaining) {
                    inst.activeTicksRemaining = newRem;
                    shortened = true;
                }
            }
        }

        // Smooth continuous ramp (~6.8s per full category step) so fog, wind, sky, and audio morph organically
        float diff = inst.targetIntensityScale - inst.intensityScale;
        float maxStep = inst.subsiding ? 0.0019F : 0.0022F;
        if (Math.abs(diff) <= maxStep) {
            inst.intensityScale = inst.targetIntensityScale;
        } else {
            inst.intensityScale = DisasterIntensityCategory.clampScale(inst.intensityScale + Math.signum(diff) * maxStep);
        }

        DisasterIntensityCategory afterCat = DisasterIntensityCategory.fromScale(inst.intensityScale);
        if (beforeCat != afterCat) {
            if (hasPlayers) {
                broadcastIntensityShift(level, inst.disasterId, afterCat, afterCat.tier() > beforeCat.tier());
            }
            return true;
        }
        return shortened;
    }

    private static void broadcastIntensityShift(
            @NotNull ServerLevel level,
            @NotNull ResourceLocation disasterId,
            @NotNull DisasterIntensityCategory newCat,
            boolean escalated
    ) {
        // Hardcore rule: pure diegetic survival in Survival/Adventure; Creative/Spectator still see telemetry
        boolean hardcore = DifficultyProfileSavedData.get(level).getDifficulty() == GCModDifficulty.HARDCORE;
        String key = escalated
                ? "message.galacticraft.disaster.escalated"
                : "message.galacticraft.disaster.subsiding";
        Component catBadge = Component.literal("[" + newCat.badgeLabel() + "]").withStyle(newCat.chatColor());
        Component msg = Component.translatable(key, disasterDisplayName(disasterId), catBadge).withStyle(newCat.chatColor());
        for (ServerPlayer player : level.players()) {
            if (hardcore && !player.isCreative() && !player.isSpectator()) {
                continue;
            }
            player.displayClientMessage(msg, false);
        }
    }

    /**
     * Unified shelter/sky exposure check fixing MC's glass-roof {@code canSeeSky} bypass:
     * returns {@code true} only if the block position is at or above {@code MOTION_BLOCKING} height
     * (blocked by Glass, Vacuum Glass, slabs, and solid roofs) and outside any sealed {@link RoomRegistry} interior.
     */
    public static boolean isExposedToOpenSky(@NotNull ServerLevel level, @NotNull BlockPos pos) {
        if (!level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return false;
        }
        int motionTopY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        if (pos.getY() < motionTopY) {
            return false;
        }
        RoomRegistry roomRegistry = level.galacticraft$getSealerManager().getRoomRegistry();
        return roomRegistry == null || roomRegistry.getRoomAt(pos) == null;
    }

    /**
     * Returns {@code true} only when {@code player} is outdoors under open sky (not under glass or solid
     * roofs, not inside a sealed room, and not inside a pressurized vehicle/lander/cryo cabin).
     */
    public static boolean isPlayerExposedToOpenSky(@NotNull ServerLevel level, @NotNull ServerPlayer player) {
        if (PlayerEnvironmentManager.isInsidePressurizedCabin(player)) {
            return false;
        }
        BlockPos eyePos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        return isExposedToOpenSky(level, eyePos);
    }

    private static void applyActiveEffects(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull DisasterDefinition def,
            @NotNull GCModDifficulty difficulty,
            float effectiveSeverity
    ) {
        int tick = inst.effectTickCounter;
        DisasterIntensityCategory cat = DisasterIntensityCategory.fromScale(inst.intensityScale);
        boolean isDustStorm = inst.disasterId.equals(GCDisasters.DUST_ELECTROSTATIC_STORM.location())
                || def.skyEffect().map(GCDisasters.SKY_DUST_STORM::equals).orElse(false);

        for (DisasterEffect effect : def.effects()) {
            if (effect instanceof CoreDisasterEffects.BlockImpact blockImpact) {
                int interval = Math.max(16, Math.round(blockImpact.intervalTicks() / Math.max(0.55F, inst.intensityScale)));
                if (tick % interval == 0) {
                    triggerBlockImpact(level, inst, blockImpact, cat, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.GroundShake shake) {
                if (tick % 4 == 0) {
                    triggerSeismicJolts(level, inst, shake, cat);
                }
                if (tick % 20 == 0) {
                    triggerGroundShakeRoomAndFissures(level, inst, shake, cat, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.GridSurge surge) {
                if (tick % 40 == 0) {
                    triggerGridSurge(level, inst, surge, cat, difficulty, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.EntityForce force) {
                if (tick % 2 == 0) {
                    applyEntityWindForce(level, inst, force, effectiveSeverity);
                }
            } else if (effect instanceof CoreDisasterEffects.Corrosion corrosion) {
                if (tick % 40 == 5) {
                    applyCorrosion(level, inst, corrosion, cat, difficulty, effectiveSeverity);
                }
                if (cat.tier() >= 2) {
                    int lightningInterval = switch (cat) {
                        case CAT_IV -> 110;
                        case CAT_III -> 220;
                        default -> 440;
                    };
                    if (tick % lightningInterval == 25) {
                        triggerSulfuricCloudLightning(level, inst, cat);
                    }
                }
            } else if (effect instanceof CoreDisasterEffects.TemperatureOffset tempOffset) {
                if (tick % 4 == 0 && tempOffset.deltaCelsius() < -15.0F) {
                    applyCryogenicPlayerFrost(level, inst, cat);
                }
                int freezeInterval = switch (cat) {
                    case CAT_IV -> 10;
                    case CAT_III -> 14;
                    case CAT_II -> 20;
                    case CAT_I -> 40;
                };
                if (tick % freezeInterval == 0 && tempOffset.deltaCelsius() < -15.0F) {
                    applyCryogenicEnvironmentFreezing(level, inst, cat);
                }
                if (tempOffset.crackRegularGlass()) {
                    int crackInterval = switch (cat) {
                        case CAT_IV -> 16;
                        case CAT_III -> 25;
                        case CAT_II -> 40;
                        case CAT_I -> 80;
                    };
                    if (tick % crackInterval == 0) {
                        crackExposedRegularGlass(level, inst, effectiveSeverity);
                    }
                }
            } else if (effect instanceof CoreDisasterEffects.PartWearRate wearRate) {
                if (tick % 60 == 0 && wearRate.multiplier() > 1.0F) {
                    applyAmbientMachineWear(level, wearRate.multiplier() - 1.0F, difficulty, effectiveSeverity);
                }
            }
        }

        // Dry electrostatic dust lightning discharges (CAT II..IV)
        if (isDustStorm && cat.tier() >= 2) {
            int boltInterval = switch (cat) {
                case CAT_IV -> 90;
                case CAT_III -> 180;
                default -> 360;
            };
            if (tick % boltInterval == 15) {
                triggerDustElectrostaticLightning(level, inst, cat);
            }
        }
    }

    private static void triggerBlockImpact(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.BlockImpact impact,
            @NotNull DisasterIntensityCategory cat,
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

        if ("lightning".equals(impact.projectileKind())) {
            int dx = rng.nextInt(49) - 24;
            int dz = rng.nextInt(49) - 24;
            int targetX = target.getBlockX() + dx;
            int targetZ = target.getBlockZ() + dz;
            if (!level.hasChunk(targetX >> 4, targetZ >> 4)) {
                return;
            }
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

        // CAT III..IV meteor showers produce occasional spaced-out pairs across the sky (never clustered spam)
        int burstCount = 1;
        if (cat == DisasterIntensityCategory.CAT_III && rng.nextFloat() < 0.15F) {
            burstCount = 2;
        } else if (cat == DisasterIntensityCategory.CAT_IV && rng.nextFloat() < 0.22F) {
            burstCount = 2;
        }

        for (int b = 0; b < burstCount; b++) {
            spawnDiagonalMeteor(level, target, inst, impact.maxSize(), rng);
        }
    }

    /**
     * Scales disaster spatial radius dynamically to the server's active player view distance
     * (and slightly beyond when {@code viewMultiplier > 1.0}), always guarded by {@code level.hasChunk}
     * so unloaded chunks are never force-loaded.
     */
    private static int getViewScaledRadiusBlocks(@NotNull ServerLevel level, float viewMultiplier, int minBlocks, int maxBlocks) {
        int viewChunks = Math.max(4, level.getServer().getPlayerList().getViewDistance());
        int scaled = Math.round(viewChunks * 16.0F * viewMultiplier);
        return Mth.clamp(scaled, minBlocks, maxBlocks);
    }

    private static void spawnDiagonalMeteor(
            @NotNull ServerLevel level,
            @NotNull ServerPlayer target,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            int maxSizeHint,
            @NotNull RandomSource rng
    ) {
        // Blend near-mid bombardment (16..96m) with wide render-scaled horizon (up to 1.08x view distance)
        // so CAT III-IV meteor showers feel intense even on 16ch+ while still illuminating the distant horizon.
        int maxRange = getViewScaledRadiusBlocks(level, 1.08F, 64, 288);
        boolean nearBand = rng.nextFloat() < (0.35F + 0.22F * Mth.clamp((inst.intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F));
        int bandMax = nearBand ? Math.min(maxRange, 96) : maxRange;
        int landX = target.getBlockX();
        int landZ = target.getBlockZ();
        boolean foundSpot = false;
        for (int attempt = 0; attempt < 8; attempt++) {
            double theta = rng.nextDouble() * Math.PI * 2.0D;
            double u = rng.nextDouble();
            double radialFrac = 0.55D * Math.sqrt(u) + 0.45D * u;
            double radius = 16.0D + radialFrac * Math.max(28.0D, bandMax - 16.0D);
            int candX = target.getBlockX() + Mth.floor(Math.cos(theta) * radius);
            int candZ = target.getBlockZ() + Mth.floor(Math.sin(theta) * radius);
            if (!level.hasChunk(candX >> 4, candZ >> 4)) {
                continue;
            }
            if (inst.lastMeteorX != Integer.MIN_VALUE) {
                long ddx = (long) candX - inst.lastMeteorX;
                long ddz = (long) candZ - inst.lastMeteorZ;
                if (ddx * ddx + ddz * ddz < 324L) { // >= 18 blocks away from previous meteor
                    continue;
                }
            }
            landX = candX;
            landZ = candZ;
            foundSpot = true;
            break;
        }
        if (!foundSpot) {
            return;
        }
        inst.lastMeteorX = landX;
        inst.lastMeteorZ = landZ;

        int landY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, landX, landZ);
        if (landY <= level.getMinBuildHeight()) {
            landY = target.getBlockY();
        }
        int spawnY = Math.min(level.getMaxBuildHeight() - 8, landY + 72);
        double dropHeight = Math.max(24.0D, spawnY - landY);

        // Diagonal fiery trajectory with back-projected spawn so landing always stays in loaded vicinity
        double angle = inst.windAngleRad + (rng.nextDouble() - 0.5D) * 0.65D;
        double horizSpeed = 0.28D + rng.nextDouble() * 0.34D;
        double vx = Math.cos(angle) * horizSpeed;
        double vz = Math.sin(angle) * horizSpeed;
        double vy = -(0.72D + rng.nextDouble() * 0.34D);

        // Solve 0.5 * g * T^2 + |vy| * T = dropHeight with g = 0.035
        double g = 0.035D;
        double flightTicks = (-Math.abs(vy) + Math.sqrt(vy * vy + 2.0D * g * dropHeight)) / g;
        double spawnX = landX + 0.5D - vx * flightTicks;
        double spawnZ = landZ + 0.5D - vz * flightTicks;
        if (!level.hasChunk(Mth.floor(spawnX) >> 4, Mth.floor(spawnZ) >> 4)) {
            spawnX = landX + 0.5D;
            spawnZ = landZ + 0.5D;
            vx *= 0.25D;
            vz *= 0.25D;
        }

        int size = DisasterWaveMath.rollMeteorSize(rng, inst.intensityScale, maxSizeHint);
        FallingMeteorEntity meteor = new FallingMeteorEntity(GCEntityTypes.FALLING_METEOR, level);
        meteor.setPos(spawnX, spawnY, spawnZ);
        meteor.setSize(size);
        meteor.setSourceDisasterId(inst.disasterId);
        meteor.setDeltaMovement(vx, vy, vz);
        level.addFreshEntity(meteor);
    }

    private static void triggerDustElectrostaticLightning(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull DisasterIntensityCategory cat
    ) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 0x517CC1B727220A95L));
        ServerPlayer anchor = players.get(rng.nextInt(players.size()));
        if (anchor.isSpectator()) {
            return;
        }
        // Scale lightning radius inversely with storm opacity so CAT III-IV bolts slice visibly through thick storm fog
        float norm = Mth.clamp((inst.intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        int maxBoltRange = Mth.clamp(Math.round(Mth.lerp(norm, getViewScaledRadiusBlocks(level, 0.72F, 40, 148), 52.0F)), 30, 148);
        double boltAng = rng.nextDouble() * Math.PI * 2.0D;
        double boltDist = 12.0D + Math.sqrt(rng.nextDouble()) * Math.max(16.0D, maxBoltRange - 12.0D);
        int bx = anchor.getBlockX() + Mth.floor(Math.cos(boltAng) * boltDist);
        int bz = anchor.getBlockZ() + Mth.floor(Math.sin(boltAng) * boltDist);
        if (!level.hasChunk(bx >> 4, bz >> 4)) {
            return;
        }
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
        if (groundY <= level.getMinBuildHeight()) {
            return;
        }
        double topY = Math.min(level.getMaxBuildHeight() - 4, groundY + 32.0D + rng.nextDouble() * 18.0D);
        DisasterEventVfxPayload boltVfx = new DisasterEventVfxPayload(
                DisasterEventVfxPayload.KIND_DUST_LIGHTNING,
                bx + (rng.nextDouble() - 0.5D) * 6.0D, topY, bz + (rng.nextDouble() - 0.5D) * 6.0D,
                bx + 0.5D, groundY + 0.2D, bz + 0.5D,
                inst.intensityScale
        );
        BlockPos strikePos = new BlockPos(bx, groundY, bz);
        if (PlatformDefenseRegistry.tryGroundLightning(level, strikePos)) {
            return;
        }
        double broadcastRange = Math.max(180.0D, maxBoltRange * 1.25D);
        for (ServerPlayer near : PlayerLookup.around(level, strikePos, broadcastRange)) {
            ServerPlayNetworking.send(near, boltVfx);
        }

        // CAT IV: brief static zap if an outdoor Survival player is standing right near the discharge point
        if (cat == DisasterIntensityCategory.CAT_IV) {
            for (ServerPlayer player : level.players()) {
                if (player.isCreative() || player.isSpectator() || !isPlayerExposedToOpenSky(level, player)) {
                    continue;
                }
                if (player.distanceToSqr(bx + 0.5D, groundY + 0.5D, bz + 0.5D) <= 36.0D) {
                    player.hurt(level.damageSources().lightningBolt(), 2.5F);
                }
            }
        }
    }

    private static void triggerSulfuricCloudLightning(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull DisasterIntensityCategory cat
    ) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 0x2545F4914F6CDD1DL));
        ServerPlayer anchor = players.get(rng.nextInt(players.size()));
        if (anchor.isSpectator()) {
            return;
        }
        // Keep sulfuric cloud lightning within visible/audible range as fog thickens in CAT III-IV
        float norm = Mth.clamp((inst.intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        int maxBoltRange = Mth.clamp(Math.round(Mth.lerp(norm, getViewScaledRadiusBlocks(level, 0.75F, 44, 152), 56.0F)), 32, 152);
        double angle = rng.nextDouble() * Math.PI * 2.0D;
        double dist = 14.0D + Math.sqrt(rng.nextDouble()) * Math.max(16.0D, maxBoltRange - 14.0D);
        double x = anchor.getX() + Math.cos(angle) * dist;
        double z = anchor.getZ() + Math.sin(angle) * dist;
        double y1 = anchor.getY() + 30.0D + rng.nextDouble() * 14.0D;
        double y2 = anchor.getY() + 6.0D + rng.nextDouble() * 10.0D;
        DisasterEventVfxPayload vfx = new DisasterEventVfxPayload(
                DisasterEventVfxPayload.KIND_ACID_LIGHTNING,
                x, y1, z,
                x + (rng.nextDouble() - 0.5D) * 14.0D, y2, z + (rng.nextDouble() - 0.5D) * 14.0D,
                inst.intensityScale
        );
        double broadcastRange = Math.max(180.0D, maxBoltRange * 1.25D);
        for (ServerPlayer near : PlayerLookup.around(level, anchor.blockPosition(), broadcastRange)) {
            ServerPlayNetworking.send(near, vfx);
        }
    }

    private static void triggerSeismicJolts(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.GroundShake shake,
            @NotNull DisasterIntensityCategory cat
    ) {
        // Strictly monotonic elapsedActive (never jumps when organic early dissipation trims activeTicksRemaining)
        int elapsedActive = Math.max(0, inst.effectTickCounter);
        float envelope = DisasterWaveMath.computeSeismicWaveEnvelope(elapsedActive, shake.intensity() * inst.intensityScale);
        if (envelope < 0.36F) {
            return;
        }

        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 97L));
        float norm = Mth.clamp((inst.intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        double lateralMag = 0.018D + 0.132D * Math.pow(norm, 1.35D);
        IntOpenHashSet pushedIds = new IntOpenHashSet();

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            AABB area = player.getBoundingBox().inflate(18.0D, 8.0D, 18.0D);
            for (Entity entity : level.getEntities((Entity) null, area, e -> !e.isSpectator() && e.onGround() && !e.isPassenger())) {
                if (!pushedIds.add(entity.getId())) {
                    continue;
                }
                if (entity instanceof ServerPlayer sp && (sp.isCreative() || sp.getAbilities().flying || sp.onClimbable())) {
                    continue;
                }
                if (!(entity instanceof LivingEntity) && !(entity instanceof ItemEntity)) {
                    continue;
                }
                double dx = (rng.nextDouble() - 0.5D) * 2.0D * lateralMag * envelope;
                double dz = (rng.nextDouble() - 0.5D) * 2.0D * lateralMag * envelope;

                // Gravity-scaled vertical jolt: suppressed below 0.20g (Moon/Europa/Enceladus) so players never launch to orbit!
                float grav = GravityFieldLookup.getEffectiveGravity(level, entity.getX(), entity.getY(), entity.getZ());
                double dy = 0.0D;
                if (grav >= 0.20F && cat.tier() >= 3 && rng.nextFloat() < 0.35F) {
                    dy = Mth.clamp(0.05D + 0.07D * Math.min(1.0F, grav) * envelope, 0.0D, 0.11D);
                }
                Vec3 vel = entity.getDeltaMovement();
                entity.setDeltaMovement(vel.x + dx, Math.max(vel.y, dy), vel.z + dz);
                entity.hurtMarked = true;
            }
        }
    }

    private static void triggerGroundShakeRoomAndFissures(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.GroundShake shake,
            @NotNull DisasterIntensityCategory cat,
            float effectiveSeverity
    ) {
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 31L));

        // 1. Sealed habitat shell stress breaches
        RoomRegistry roomRegistry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (roomRegistry != null && !roomRegistry.getAllRooms().isEmpty()) {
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

        // 2. Destabilize loose suspended FallingBlocks near players (CAT II..IV)
        DisasterBlockDamageMode mode = DisasterGameRules.getBlockDamageMode(level);
        if (mode == DisasterBlockDamageMode.OFF || cat == DisasterIntensityCategory.CAT_I) {
            return;
        }
        int elapsedActive = Math.max(0, inst.effectTickCounter);
        float envelope = DisasterWaveMath.computeSeismicWaveEnvelope(elapsedActive, shake.intensity() * inst.intensityScale);
        if (envelope < 0.42F) {
            return;
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (int tries = 0; tries < 6; tries++) {
                int rx = player.getBlockX() + rng.nextInt(21) - 10;
                int ry = player.getBlockY() + rng.nextInt(9) - 2;
                int rz = player.getBlockZ() + rng.nextInt(21) - 10;
                cursor.set(rx, ry, rz);
                if (!level.isLoaded(cursor) || ry <= level.getMinBuildHeight() + 1) {
                    continue;
                }
                BlockState st = level.getBlockState(cursor);
                if (st.getBlock() instanceof FallingBlock
                        && level.getBlockState(cursor.below()).isAir()
                        && CommonProtection.canBreakBlock(level, cursor, DisasterDamagePipeline.DISASTER_PROFILE, null)) {
                    level.scheduleTick(cursor.immutable(), st.getBlock(), 1);
                }
            }
        }

        // 3. Shallow natural-terrain seismic fissures (CAT III..IV only, rate-limited per instance)
        if (cat.tier() < 3 || mode == DisasterBlockDamageMode.GLASS_ONLY) {
            return;
        }
        int fissureCooldown = cat == DisasterIntensityCategory.CAT_IV ? 200 : 300;
        if (inst.effectTickCounter - inst.lastFissureTick < fissureCooldown) {
            return;
        }
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer anchor = players.get(rng.nextInt(players.size()));
        if (anchor.isSpectator()) {
            return;
        }
        int maxFissureRange = getViewScaledRadiusBlocks(level, 0.55F, 24, 144);
        double fisAng = rng.nextDouble() * Math.PI * 2.0D;
        double fisDist = 6.0D + Math.sqrt(rng.nextDouble()) * Math.max(14.0D, maxFissureRange - 6.0D);
        int sx = anchor.getBlockX() + Mth.floor(Math.cos(fisAng) * fisDist);
        int sz = anchor.getBlockZ() + Mth.floor(Math.sin(fisAng) * fisDist);
        if (!level.hasChunk(sx >> 4, sz >> 4)) {
            return;
        }
        int baseY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz) - 1;
        if (baseY <= level.getMinBuildHeight() + 2) {
            return;
        }

        double dirAngle = rng.nextDouble() * Math.PI * 2.0D;
        double dirX = Math.cos(dirAngle);
        double dirZ = Math.sin(dirAngle);
        int length = cat == DisasterIntensityCategory.CAT_IV ? (6 + rng.nextInt(3)) : (4 + rng.nextInt(2));
        int depth = cat == DisasterIntensityCategory.CAT_IV ? 2 : 1;
        int cracked = 0;

        for (int step = 0; step < length; step++) {
            int fx = Mth.floor(sx + dirX * step);
            int fz = Mth.floor(sz + dirZ * step);
            if (!level.hasChunk(fx >> 4, fz >> 4)) {
                continue;
            }
            int colTopY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz) - 1;
            if (Math.abs(colTopY - baseY) > 3 || colTopY <= level.getMinBuildHeight() + 2) {
                continue;
            }
            for (int d = 0; d < depth; d++) {
                BlockPos targetPos = new BlockPos(fx, colTopY - d, fz);
                if (!DisasterDamagePipeline.isCarvableNaturalTerrain(level.getBlockState(targetPos))) {
                    continue;
                }
                var out = DisasterDamagePipeline.evaluateBlockImpact(
                        level, targetPos, inst.disasterId, "ground_shake", effectiveSeverity, null, 12.0F, false, false
                );
                if (out == DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                    cracked++;
                }
            }
        }
        if (cracked > 0) {
            inst.lastFissureTick = inst.effectTickCounter;
            level.playSound(
                    null,
                    sx + 0.5D, baseY + 0.5D, sz + 0.5D,
                    SoundEvents.DEEPSLATE_BREAK,
                    SoundSource.WEATHER,
                    1.8F,
                    0.52F
            );
            // Emit rising dust/rock fracture plume along the newly opened tectonic fissure
            level.sendParticles(
                    ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    sx + 0.5D, baseY + 1.1D, sz + 0.5D,
                    10 + cracked * 2,
                    1.4D, 0.35D, 1.4D,
                    0.045D
            );
        }
    }

    /**
     * Iterates loaded chunk BlockEntities in a 3x3 chunk neighborhood around each player
     * (100% machine coverage &amp; 10-50x faster than coordinate stepping).
     */
    private static void triggerGridSurge(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.GridSurge surge,
            @NotNull DisasterIntensityCategory cat,
            @NotNull GCModDifficulty difficulty,
            float effectiveSeverity
    ) {
        long drain = Math.max(100L, Math.round(surge.drainPerPulse() * effectiveSeverity));
        float wear = Math.max(0.5F, surge.wearAmount() * effectiveSeverity);
        int maxArcs = switch (cat) {
            case CAT_IV -> 6;
            case CAT_III -> 5;
            case CAT_II -> 3;
            case CAT_I -> 1;
        };
        int arcsEmitted = 0;
        Set<Long> visitedChunks = ConcurrentHashMap.newKeySet();

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            BlockPos center = player.blockPosition();
            int baseCx = center.getX() >> 4;
            int baseCz = center.getZ() >> 4;

            for (int cx = baseCx - 1; cx <= baseCx + 1; cx++) {
                for (int cz = baseCz - 1; cz <= baseCz + 1; cz++) {
                    long chunkKey = (((long) cx) << 32) ^ (cz & 0xFFFFFFFFL);
                    if (!visitedChunks.add(chunkKey) || !level.hasChunk(cx, cz)) {
                        continue;
                    }
                    LevelChunk chunk = level.getChunk(cx, cz);
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        BlockPos pos = be.getBlockPos();
                        if (pos.distSqr(center) > 256.0D) {
                            continue;
                        }
                        if (be instanceof MachineMaintenanceHost host && host.gc$isEmShielded()) {
                            continue;
                        }
                        BlockState state = level.getBlockState(pos);
                        boolean hitMachine = false;
                        EnergyStorage storage = EnergyStorage.SIDED.find(level, pos, state, be, null);
                        if (storage != null && storage.supportsExtraction()) {
                            try (Transaction tx = Transaction.openOuter()) {
                                if (storage.extract(drain, tx) > 0L) {
                                    hitMachine = true;
                                }
                                tx.commit();
                            }
                        }
                        WearableBlock wearable = WearableBlock.LOOKUP.find(level, pos, state, be, null);
                        if (wearable != null) {
                            wearable.applyWear(wear, difficulty);
                            hitMachine = true;
                        }
                        if (hitMachine && arcsEmitted < maxArcs) {
                            arcsEmitted++;
                            double mx = pos.getX() + 0.5D;
                            double my = pos.getY() + 0.90D;
                            double mz = pos.getZ() + 0.5D;
                            DisasterEventVfxPayload arc = new DisasterEventVfxPayload(
                                    DisasterEventVfxPayload.KIND_EM_ARC,
                                    mx, my, mz,
                                    mx + (level.random.nextDouble() - 0.5D) * 2.4D,
                                    my + 1.6D + level.random.nextDouble() * 1.8D,
                                    mz + (level.random.nextDouble() - 0.5D) * 2.4D,
                                    inst.intensityScale
                            );
                            for (ServerPlayer near : PlayerLookup.around(level, pos, 96.0D)) {
                                ServerPlayNetworking.send(near, arc);
                            }
                            if (cat.tier() >= 3) {
                                level.sendParticles(ParticleTypes.SMOKE, mx, my, mz, 3, 0.25D, 0.2D, 0.25D, 0.02D);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void applyEntityWindForce(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.EntityForce force,
            float effectiveSeverity
    ) {
        double baseMag = Math.hypot(force.forceX(), force.forceZ());
        if (baseMag <= 1.0E-5D) {
            return;
        }
        float gust = DisasterWaveMath.computeGustFactor(level.getGameTime());
        double dirX = Math.cos(inst.windAngleRad);
        double dirZ = Math.sin(inst.windAngleRad);
        double forceFactor = Mth.clamp(baseMag / 0.024D, 0.65D, 1.45D);
        double maxSpeed = DisasterWaveMath.computeWindMaxSpeed(inst.intensityScale);
        // Players apply smooth 20 Hz aerodynamic carry locally in ClientDisasterAtmosphere (zero rubberbanding!);
        // server applies continuous authoritative wind forces to exposed mobs & dropped items at 10 Hz.
        double entityAccel = DisasterWaveMath.computeWindCarryAccel(inst.intensityScale, gust, false, false, true) * 1.85D * forceFactor;
        if (entityAccel <= 0.008D) {
            return;
        }
        IntOpenHashSet pushedEntities = new IntOpenHashSet();

        for (ServerPlayer player : level.players()) {
            AABB area = player.getBoundingBox().inflate(20.0D, 6.0D, 20.0D);
            for (Entity entity : level.getEntities((Entity) null, area, e -> e instanceof ItemEntity || (e instanceof LivingEntity && !(e instanceof ServerPlayer)))) {
                if (!pushedEntities.add(entity.getId()) || entity.isPassenger() || !isExposedToOpenSky(level, entity.blockPosition())) {
                    continue;
                }
                if (hasUpwindWindbreak(level, entity.blockPosition(), dirX, dirZ)) {
                    continue;
                }
                double entScale = entity instanceof ItemEntity ? 1.25D : 0.92D;
                Vec3 ev = entity.getDeltaMovement();
                double ny = ev.y;
                if (inst.intensityScale >= 1.32F) {
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, entity.getBlockX(), entity.getBlockZ());
                    float grav = GravityFieldLookup.getEffectiveGravity(level, entity.getX(), entity.getY(), entity.getZ());
                    double lift = DisasterWaveMath.computeWindLift(
                            inst.intensityScale,
                            gust,
                            false,
                            false,
                            entity.onGround(),
                            Math.max(0.0D, entity.getY() - surfY),
                            grav
                    );
                    if (lift > 1.0E-4D) {
                        ny = entity.onGround() ? Math.max(ny, lift) : Mth.clamp(ny + lift * 1.6D, -0.45D, 0.48D);
                    }
                }
                entity.setDeltaMovement(
                        Mth.clamp(ev.x + dirX * entityAccel * entScale, -maxSpeed, maxSpeed),
                        ny,
                        Mth.clamp(ev.z + dirZ * entityAccel * entScale, -maxSpeed, maxSpeed)
                );
                entity.hurtMarked = true;
            }
        }
    }

    private static boolean hasUpwindWindbreak(@NotNull ServerLevel level, @NotNull BlockPos feetPos, double windDirX, double windDirZ) {
        int ux1 = Mth.floor(feetPos.getX() + 0.5D - windDirX * 1.2D);
        int uz1 = Mth.floor(feetPos.getZ() + 0.5D - windDirZ * 1.2D);
        int ux2 = Mth.floor(feetPos.getX() + 0.5D - windDirX * 2.2D);
        int uz2 = Mth.floor(feetPos.getZ() + 0.5D - windDirZ * 2.2D);
        BlockPos p1 = new BlockPos(ux1, feetPos.getY() + 1, uz1);
        BlockPos p2 = new BlockPos(ux2, feetPos.getY() + 1, uz2);
        return (level.isLoaded(p1) && level.getBlockState(p1).canOcclude())
                || (level.isLoaded(p2) && level.getBlockState(p2).canOcclude());
    }

    private static void applyCryogenicPlayerFrost(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull DisasterIntensityCategory cat
    ) {
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        int step = switch (cat) {
            case CAT_IV -> 13;
            case CAT_III -> 11;
            case CAT_II -> 9;
            case CAT_I -> 6;
        };
        int cap = switch (cat) {
            case CAT_IV -> 132; // Strictly < 140 so vanilla never applies duplicate freeze HP damage!
            case CAT_III -> 124;
            case CAT_II -> 104;
            case CAT_I -> 72;
        };
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || !isPlayerExposedToOpenSky(level, player)) {
                continue;
            }
            var env = PlayerEnvironmentManager.evaluateEnvironment(level, player);
            SuitProtectionProfile suit = SuitProtectionCalculator.calculate(player, level.dimension(), env.ambientTempC(), difficulty);
            if (suit.isProtectedFromTemperature(env.ambientTempC())) {
                continue;
            }
            int nextFrozen = Math.min(cap, player.getTicksFrozen() + step);
            if (nextFrozen > player.getTicksFrozen()) {
                player.setTicksFrozen(nextFrozen);
            }
        }
    }

    private static void applyCryogenicEnvironmentFreezing(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull DisasterIntensityCategory cat
    ) {
        if (DisasterGameRules.getBlockDamageMode(level) == DisasterBlockDamageMode.OFF) {
            return;
        }
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 67L));
        // Scale snow & ice freezing uniformly across the player's full render distance and slightly beyond (1.08x)
        int freezeRadius = getViewScaledRadiusBlocks(level, 1.08F, 64, 288);
        float areaBoost = Mth.clamp(freezeRadius / 64.0F, 1.0F, 3.2F);
        int baseSamples = switch (cat) {
            case CAT_IV -> 42;
            case CAT_III -> 28;
            case CAT_II -> 16;
            case CAT_I -> 6;
        };
        int samplesPerPlayer = Math.min(140, Math.round(baseSamples * areaBoost));
        int maxSnowLayers = cat == DisasterIntensityCategory.CAT_IV ? 2 : 1;

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (int i = 0; i < samplesPerPlayer; i++) {
                // Uniform wide circular area (sqrt radius) matching render distance so distant terrain freezes evenly
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double radius = Math.sqrt(rng.nextDouble()) * freezeRadius;
                int bx = player.getBlockX() + Mth.floor(Math.cos(ang) * radius);
                int bz = player.getBlockZ() + Mth.floor(Math.sin(ang) * radius);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                if (surfY <= level.getMinBuildHeight() + 2 || surfY >= level.getMaxBuildHeight() - 2) {
                    continue;
                }

                // 1. Freeze strictly pure exposed water sources (never overwrite waterlogged slabs/stairs/pipes/chests!)
                BlockPos belowPos = new BlockPos(bx, surfY - 1, bz);
                BlockState belowState = level.getBlockState(belowPos);
                if (belowState.is(Blocks.WATER) && belowState.getFluidState().isSource()) {
                    if (CommonProtection.canBreakBlock(level, belowPos, DisasterDamagePipeline.DISASTER_PROFILE, null)
                            && CommonProtection.canPlaceBlock(level, belowPos, DisasterDamagePipeline.DISASTER_PROFILE, null)) {
                        level.setBlock(belowPos, Blocks.ICE.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    continue;
                }

                // 2. Deposit thin cryo frost/snow layers in CAT II..IV on natural/non-machine sturdy surfaces
                if (cat == DisasterIntensityCategory.CAT_I) {
                    continue;
                }
                BlockPos snowPos = new BlockPos(bx, surfY, bz);
                if (!isExposedToOpenSky(level, snowPos)) {
                    continue;
                }
                if (level.getBlockEntity(belowPos) != null
                        || !belowState.isFaceSturdy(level, belowPos, Direction.UP)
                        || !DisasterDamagePipeline.isCarvableNaturalTerrain(belowState)) {
                    continue;
                }
                if (!CommonProtection.canPlaceBlock(level, snowPos, DisasterDamagePipeline.DISASTER_PROFILE, null)) {
                    continue;
                }
                BlockState current = level.getBlockState(snowPos);
                if (current.isAir()) {
                    BlockState snow = Blocks.SNOW.defaultBlockState();
                    if (snow.canSurvive(level, snowPos)) {
                        level.setBlock(snowPos, snow, Block.UPDATE_CLIENTS);
                    }
                } else if (current.is(Blocks.SNOW)) {
                    int layers = current.getValue(SnowLayerBlock.LAYERS);
                    if (layers < maxSnowLayers) {
                        level.setBlock(snowPos, current.setValue(SnowLayerBlock.LAYERS, layers + 1), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /**
     * Computes the dimensionless snow sublimation driving rate ({@code 0.0..1.0}) from local planetary
     * surface temperature, atmospheric pressure, and solar elevation.
     * <p>
     * Models real planetary physics (Mars/Moon Clausius-Clapeyron sublimation):
     * <ul>
     *   <li>Returns {@code 0.0} while a {@code cryogenic_cold_wave} is actively freezing the planet.</li>
     *   <li>Returns {@code 0.0} on permanently cryogenic icy worlds (e.g. Europa/Enceladus/Pluto at {@code < -80 C}).</li>
     *   <li>Sublimates smoothly when ambient surface temperature rises above {@code -2 C}, or under direct
     *       sunlight in thin/vacuum atmospheres ({@code < 0.02 atm}) above {@code -45 C}.</li>
     * </ul>
     */
    public static float computeSnowSublimationRate(float ambientTempC, float pressureAtm, float dayFactor, boolean cryoActive) {
        if (cryoActive) {
            return 0.0F;
        }
        float thermalRate = 0.0F;
        if (ambientTempC > -2.0F) {
            thermalRate = Mth.clamp((ambientTempC + 2.0F) / 38.0F, 0.12F, 1.0F);
        }
        float vacuumSolarRate = 0.0F;
        if (pressureAtm < 0.02F && dayFactor > 0.22F && ambientTempC > -45.0F) {
            float tempNorm = Mth.clamp((ambientTempC + 45.0F) / 55.0F, 0.0F, 1.0F);
            float lowPressureBoost = Mth.clamp((0.02F - pressureAtm) / 0.02F, 0.25F, 1.0F);
            vacuumSolarRate = Mth.clamp(dayFactor * tempNorm * lowPressureBoost * 0.65F, 0.0F, 0.65F);
        }
        return Mth.clamp(Math.max(thermalRate, vacuumSolarRate), 0.0F, 1.0F);
    }

    /**
     * Attempts to sublimate a single exposed natural snow layer at {@code snowPos} directly into vapor
     * (decrementing {@link SnowLayerBlock#LAYERS} or removing a 1-layer frost sheet to air without
     * ever leaving liquid water or touching player-built roofs/blocks).
     *
     * @return {@code true} if a snow layer was sublimated
     */
    public static boolean trySublimateSnowAt(@NotNull ServerLevel level, @NotNull BlockPos snowPos) {
        BlockState state = level.getBlockState(snowPos);
        if (!state.is(Blocks.SNOW)) {
            return false;
        }
        BlockPos belowPos = snowPos.below();
        BlockState belowState = level.getBlockState(belowPos);
        if (level.getBlockEntity(belowPos) != null || !DisasterDamagePipeline.isCarvableNaturalTerrain(belowState)) {
            return false;
        }
        if (!isExposedToOpenSky(level, snowPos.above())) {
            return false;
        }
        if (!CommonProtection.canBreakBlock(level, snowPos, DisasterDamagePipeline.DISASTER_PROFILE, null)) {
            return false;
        }
        int layers = state.getValue(SnowLayerBlock.LAYERS);
        if (layers > 1) {
            level.setBlock(snowPos, state.setValue(SnowLayerBlock.LAYERS, layers - 1), Block.UPDATE_CLIENTS);
        } else {
            level.setBlock(snowPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static void tickPlanetarySnowSublimation(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData data
    ) {
        boolean cryoActive = false;
        for (PlanetaryDisasterSavedData.ActiveDisasterInstance inst : data.getInstances()) {
            if (inst.phase == DisasterPhase.ACTIVE
                    && inst.disasterId.equals(GCDisasters.CRYOGENIC_COLD_WAVE.location())) {
                cryoActive = true;
                break;
            }
        }
        if (cryoActive) {
            return;
        }

        float sunAngle = level.getSunAngle(1.0F);
        float dayFactor = dev.galacticraft.mod.environment.PlanetaryHazardProfiles.computeDayFactorFromSunAngle(sunAngle);
        var bodyHolder = level.galacticraft$getCelestialBody();
        int sublimateRadius = getViewScaledRadiusBlocks(level, 1.08F, 64, 288);
        float areaBoost = Mth.clamp(sublimateRadius / 64.0F, 1.0F, 3.2F);
        RandomSource rng = RandomSource.create(level.getGameTime() * 1315423911L ^ level.dimension().location().hashCode());

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            var rawEnv = dev.galacticraft.mod.environment.PlanetaryHazardProfiles.sample(
                    level.dimension(), bodyHolder, player.getY(), dayFactor, true, 0.0F, 0.0F
            );
            float rate = computeSnowSublimationRate(rawEnv.ambientTempC(), rawEnv.pressureAtm(), dayFactor, false);
            if (rate <= 0.01F) {
                continue;
            }

            // Probe columns uniformly across the same render-scaled radius where cryo snow was deposited
            int probes = Math.min(180, Math.max(12, Math.round((22.0F + 68.0F * rate) * areaBoost)));
            int puffsSent = 0;
            for (int i = 0; i < probes; i++) {
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = Math.sqrt(rng.nextDouble()) * sublimateRadius;
                int bx = player.getBlockX() + Mth.floor(Math.cos(ang) * dist);
                int bz = player.getBlockZ() + Mth.floor(Math.sin(ang) * dist);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                if (surfY <= level.getMinBuildHeight() + 2 || surfY >= level.getMaxBuildHeight() - 2) {
                    continue;
                }
                // Check both surfY (1-layer non-blocking snow) and surfY - 1 (2+ layer solid snow)
                BlockPos candPos = new BlockPos(bx, surfY, bz);
                if (!level.getBlockState(candPos).is(Blocks.SNOW)) {
                    candPos = candPos.below();
                    if (!level.getBlockState(candPos).is(Blocks.SNOW)) {
                        continue;
                    }
                }
                if (trySublimateSnowAt(level, candPos) && puffsSent < 6) {
                    double dSq = player.distanceToSqr(candPos.getX() + 0.5D, candPos.getY() + 0.25D, candPos.getZ() + 0.5D);
                    if (dSq <= 2304.0D) { // <= 48 blocks: subtle rising sublimation vapor wisp
                        level.sendParticles(
                                net.minecraft.core.particles.ParticleTypes.CLOUD,
                                candPos.getX() + 0.5D,
                                candPos.getY() + 0.18D,
                                candPos.getZ() + 0.5D,
                                1,
                                0.18D, 0.06D, 0.18D,
                                0.015D
                        );
                        puffsSent++;
                    }
                }
            }
        }
    }

    private static void applyCorrosion(
            @NotNull ServerLevel level,
            @NotNull PlanetaryDisasterSavedData.ActiveDisasterInstance inst,
            @NotNull CoreDisasterEffects.Corrosion corrosion,
            @NotNull DisasterIntensityCategory cat,
            @NotNull GCModDifficulty difficulty,
            float effectiveSeverity
    ) {
        RandomSource rng = RandomSource.create(inst.instanceSeed ^ (inst.effectTickCounter * 17L));
        int armorDamage = Math.max(1, Math.round(corrosion.armorWearRate() * effectiveSeverity));
        DisasterBlockDamageMode mode = DisasterGameRules.getBlockDamageMode(level);
        float oxidiseChance = switch (cat) {
            case CAT_IV -> 0.85F;
            case CAT_III -> 0.60F;
            case CAT_II -> 0.35F;
            case CAT_I -> 0.15F;
        };

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            if (!player.isCreative() && isPlayerExposedToOpenSky(level, player)) {
                var env = PlayerEnvironmentManager.evaluateEnvironment(level, player);
                SuitProtectionProfile suit = SuitProtectionCalculator.calculate(player, level.dimension(), env.ambientTempC(), difficulty);
                boolean fullAcidSuit = suit.acidProtection() == AcidProtection.FULL && suit.hermeticSeal();

                if (!fullAcidSuit) {
                    for (EquipmentSlot slot : ARMOR_SLOTS) {
                        ItemStack armor = player.getItemBySlot(slot);
                        if (!armor.isEmpty() && armor.isDamageableItem()) {
                            armor.hurtAndBreak(armorDamage, player, slot);
                        }
                    }
                    // Direct acid sizzle + damage when exposed without full sealed acid-proof suit
                    if (cat.tier() >= 2 || suit.acidProtection() == AcidProtection.NONE) {
                        float acidHp = switch (cat) {
                            case CAT_IV -> 2.0F;
                            case CAT_III -> 1.5F;
                            case CAT_II -> 1.0F;
                            case CAT_I -> 0.5F;
                        };
                        player.hurt(level.damageSources().source(GCDamageTypes.SULFURIC_ACID), acidHp);
                        level.playSound(
                                null,
                                player.getX(), player.getY() + 1.0D, player.getZ(),
                                SoundEvents.FIRE_EXTINGUISH,
                                SoundSource.WEATHER,
                                0.45F,
                                1.55F + rng.nextFloat() * 0.25F
                        );
                        level.sendParticles(ACID_VAPOR_BURST, player.getX(), player.getY() + 1.1D, player.getZ(), 4, 0.35D, 0.35D, 0.35D, 0.03D);
                    }
                }
            }

            if (mode == DisasterBlockDamageMode.OFF) {
                continue;
            }

            // Accelerate exposed copper oxidation safely (skipping double-height doors so halves never desync!)
            for (int attempt = 0; attempt < 4; attempt++) {
                int rx = player.getBlockX() + rng.nextInt(19) - 9;
                int rz = player.getBlockZ() + rng.nextInt(19) - 9;
                if (!level.hasChunk(rx >> 4, rz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, rx, rz) - 1;
                if (surfY <= level.getMinBuildHeight()) {
                    continue;
                }
                BlockPos sample = new BlockPos(rx, surfY, rz);
                BlockState state = level.getBlockState(sample);
                if (state.getBlock() instanceof WeatheringCopper copper
                        && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                        && rng.nextFloat() < oxidiseChance
                        && CommonProtection.canBreakBlock(level, sample, DisasterDamagePipeline.DISASTER_PROFILE, null)) {
                    copper.getNext(state).ifPresent(nextState -> {
                        level.setBlock(sample, nextState, Block.UPDATE_ALL);
                        level.sendParticles(ACID_VAPOR_BURST, sample.getX() + 0.5D, sample.getY() + 1.05D, sample.getZ() + 0.5D, 3, 0.25D, 0.1D, 0.25D, 0.02D);
                    });
                }
            }

            // Direct chemical corrosion on exposed non-resistant blocks
            if (rng.nextFloat() < corrosion.blockCorrosionChance() * effectiveSeverity) {
                int rx = player.getBlockX() + rng.nextInt(17) - 8;
                int rz = player.getBlockZ() + rng.nextInt(17) - 8;
                if (level.hasChunk(rx >> 4, rz >> 4)) {
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, rx, rz) - 1;
                    if (surfY > level.getMinBuildHeight()) {
                        BlockPos sample = new BlockPos(rx, surfY, rz);
                        var out = DisasterDamagePipeline.evaluateBlockImpact(
                                level, sample, inst.disasterId, "corrosion", effectiveSeverity, null
                        );
                        if (out == DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                            level.sendParticles(ACID_VAPOR_BURST, sample.getX() + 0.5D, sample.getY() + 0.6D, sample.getZ() + 0.5D, 5, 0.3D, 0.2D, 0.3D, 0.03D);
                        }
                    }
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
            for (int attempt = 0; attempt < 5; attempt++) {
                BlockPos sample = center.offset(rng.nextInt(19) - 9, rng.nextInt(9) - 4, rng.nextInt(19) - 9);
                if (!level.isLoaded(sample) || !isExposedToOpenSky(level, sample.above())) {
                    continue;
                }
                BlockState state = level.getBlockState(sample);
                if (DisasterDamagePipeline.isFragileGlass(level, sample, state)) {
                    var out = DisasterDamagePipeline.evaluateBlockImpact(
                            level, sample, inst.disasterId, "thermal_crack", effectiveSeverity, null
                    );
                    if (out == DisasterDamagePipeline.ImpactOutcome.DESTROYED) {
                        level.playSound(null, sample, SoundEvents.GLASS_BREAK, SoundSource.WEATHER, 0.9F, 1.15F);
                        break;
                    }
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
        Set<Long> visitedChunks = ConcurrentHashMap.newKeySet();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            BlockPos center = player.blockPosition();
            int baseCx = center.getX() >> 4;
            int baseCz = center.getZ() >> 4;
            for (int cx = baseCx - 1; cx <= baseCx + 1; cx++) {
                for (int cz = baseCz - 1; cz <= baseCz + 1; cz++) {
                    long chunkKey = (((long) cx) << 32) ^ (cz & 0xFFFFFFFFL);
                    if (!visitedChunks.add(chunkKey) || !level.hasChunk(cx, cz)) {
                        continue;
                    }
                    LevelChunk chunk = level.getChunk(cx, cz);
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        BlockPos pos = be.getBlockPos();
                        if (pos.distSqr(center) > 256.0D || !isExposedToOpenSky(level, pos.above())) {
                            continue;
                        }
                        WearableBlock wearable = WearableBlock.LOOKUP.find(level, pos, level.getBlockState(pos), be, null);
                        if (wearable != null) {
                            wearable.applyWear(wearAmount, difficulty);
                        }
                    }
                }
            }
        }
    }

    // ---- Cross-system Query Modifiers (scaled smoothly by inst.intensityScale CAT I..IV) ----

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
                    // Exponential optical depth scaling: base 0.20 -> CAT I ~0.38, CAT II 0.20, CAT III ~0.12, CAT IV ~0.06
                    double base = Mth.clamp(solar.multiplier(), 0.02F, 2.0F);
                    double scaled = base < 1.0D
                            ? Math.pow(base, inst.intensityScale)
                            : 1.0D + (base - 1.0D) * inst.intensityScale;
                    mult *= Mth.clamp(scaled, 0.04D, 2.0D);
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
                    double base = Mth.clamp(clog.efficiencyMultiplier(), 0.05F, 1.0F);
                    double scaled = Math.pow(base, inst.intensityScale);
                    mult *= Mth.clamp(scaled, 0.08D, 1.0D);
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
                    added += Math.max(0.0F, rad.addedMSvPerHour()) * inst.intensityScale;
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
                    offset += temp.deltaCelsius() * inst.intensityScale;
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
                    float scaled = 1.0F + Math.max(0.0F, load.multiplier() - 1.0F) * inst.intensityScale;
                    mult *= Math.max(1.0F, scaled);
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
                    float scaled = 1.0F + Math.max(0.0F, blackout.scienceBonusMultiplier() - 1.0F) * inst.intensityScale;
                    mult = Math.max(mult, scaled);
                }
            }
        }
        return mult;
    }

    public static boolean hasActiveMeteorShower(@NotNull ServerLevel level) {
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.phase == DisasterPhase.ACTIVE && inst.disasterId.equals(GCDisasters.METEOR_SHOWER.location())) {
                return true;
            }
        }
        return false;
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
                if (effect instanceof CoreDisasterEffects.TelemetryBlackout blackout) {
                    if (blackout.blocksLaunch() || DisasterIntensityCategory.fromScale(inst.intensityScale) == DisasterIntensityCategory.CAT_IV) {
                        return true;
                    }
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
        return PlatformDefenseRegistry.hasLoadedTelemetryForecast(level);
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
        boolean hardcore = DifficultyProfileSavedData.get(level).getDifficulty() == GCModDifficulty.HARDCORE;
        if (!hardcore) {
            DisasterSyncPayload payload = buildSyncPayload(level, true);
            for (ServerPlayer player : level.players()) {
                ServerPlayNetworking.send(player, payload);
            }
            return;
        }
        DisasterSyncPayload survivalPayload = null;
        DisasterSyncPayload creativePayload = null;
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator()) {
                if (creativePayload == null) {
                    creativePayload = buildSyncPayload(level, true);
                }
                ServerPlayNetworking.send(player, creativePayload);
            } else {
                if (survivalPayload == null) {
                    survivalPayload = buildSyncPayload(level, false);
                }
                ServerPlayNetworking.send(player, survivalPayload);
            }
        }
    }

    public static void syncToPlayer(@NotNull ServerPlayer player, @NotNull ServerLevel level) {
        boolean hardcore = DifficultyProfileSavedData.get(level).getDifficulty() == GCModDifficulty.HARDCORE;
        boolean includeTimer = !hardcore || player.isCreative() || player.isSpectator();
        ServerPlayNetworking.send(player, buildSyncPayload(level, includeTimer));
    }

    public static @NotNull DisasterSyncPayload buildSyncPayload(@NotNull ServerLevel level) {
        boolean hardcore = DifficultyProfileSavedData.get(level).getDifficulty() == GCModDifficulty.HARDCORE;
        return buildSyncPayload(level, !hardcore);
    }

    public static @NotNull DisasterSyncPayload buildSyncPayload(@NotNull ServerLevel level, boolean includeTimer) {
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
                    shake = Math.max(shake, gs.intensity() * primary.intensityScale);
                } else if (effect instanceof CoreDisasterEffects.EntityForce ef) {
                    windStrength = Math.max(windStrength, (float) Math.hypot(ef.forceX(), ef.forceZ()) * 28.0F * primary.intensityScale);
                } else if (effect instanceof CoreDisasterEffects.ThermalLoad || effect instanceof CoreDisasterEffects.Corrosion) {
                    windStrength = Math.max(windStrength, 0.72F * primary.intensityScale);
                }
            }
        }
        boolean orbital = hasOrbitalForecastSupport(level);
        int rem = !includeTimer ? 0 : (primary.phase == DisasterPhase.WARNING ? primary.warningTicksRemaining : primary.activeTicksRemaining);
        int total = !includeTimer ? 0 : (primary.phase == DisasterPhase.WARNING ? Math.max(1, primary.warningTotalTicks) : Math.max(1, primary.activeTotalTicks));
        float intensity = primary.computeIntensity();
        int elapsedActive = primary.phase == DisasterPhase.ACTIVE ? Math.max(0, primary.effectTickCounter) : 0;
        return new DisasterSyncPayload(
                true,
                primary.disasterId,
                (byte) primary.severity.id(),
                (byte) primary.phase.id(),
                rem,
                total,
                intensity,
                primary.intensityScale,
                primary.windAngleRad,
                Mth.clamp(windStrength, 0.0F, 1.85F),
                Mth.clamp(shake, 0.0F, 1.65F),
                elapsedActive,
                skyEffect,
                orbital
        );
    }

    private static void broadcastAlert(
            @NotNull ServerLevel level,
            @NotNull ResourceLocation disasterId,
            @NotNull DisasterSeverity severity,
            float intensityScale,
            @NotNull DisasterPhase phase,
            int ticks
    ) {
        // Hardcore rule: pure diegetic survival in Survival/Adventure; Creative/Spectator still see alerts
        boolean hardcore = DifficultyProfileSavedData.get(level).getDifficulty() == GCModDifficulty.HARDCORE;
        DisasterIntensityCategory cat = DisasterIntensityCategory.fromScale(intensityScale);
        Component titleWithCat = disasterDisplayName(disasterId).copy()
                .append(Component.literal(" [" + cat.badgeLabel() + "]").withStyle(cat.chatColor()));
        int seconds = Math.max(1, ticks / 20);
        String key = phase == DisasterPhase.WARNING
                ? "message.galacticraft.disaster.warning"
                : "message.galacticraft.disaster.started";
        Component msg = Component.translatable(key, titleWithCat, seconds).withStyle(cat.chatColor());
        for (ServerPlayer player : level.players()) {
            if (hardcore && !player.isCreative() && !player.isSpectator()) {
                continue;
            }
            player.displayClientMessage(msg, false);
        }
    }

    public static @NotNull Component disasterDisplayName(@NotNull ResourceLocation id) {
        return Component.translatable("disaster." + id.getNamespace() + "." + id.getPath());
    }
}
