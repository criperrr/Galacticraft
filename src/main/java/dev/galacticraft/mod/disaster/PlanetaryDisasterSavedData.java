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

import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.disaster.DisasterSeverity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-dimension {@link SavedData} storing planetary disaster storyteller state, grace period anchor,
 * deterministic RNG seed, recent casualties for mercy/adaptation, and active/warning disaster instances.
 */
public final class PlanetaryDisasterSavedData extends SavedData {
    public static final String DATA_NAME = "galacticraft_planetary_disasters";
    public static final int SCHEMA_VERSION = 1;

    private long firstLandingUtcTick = -1L;
    private long lastDisasterEndUtcTick = -1L;
    private long nextRollUtcTick = 0L;
    private long rngSeed = 0L;
    private boolean seedInitialized = false;
    private int recentCasualties = 0;
    private long casualtyDecayUtcTick = 0L;
    private final List<ActiveDisasterInstance> instances = new ArrayList<>();

    public static final class ActiveDisasterInstance {
        public final ResourceLocation disasterId;
        public final DisasterSeverity severity;
        public DisasterPhase phase;
        public int warningTicksRemaining;
        public int warningTotalTicks;
        public int activeTicksRemaining;
        public int activeTotalTicks;
        public final boolean forced;
        public long instanceSeed;
        public int effectTickCounter;
        public float windAngleRad;
        public float intensityScale;
        public float targetIntensityScale;
        public boolean dynamicEvolution;
        public boolean subsiding;
        public int nextEvolutionTick;
        public int lastFissureTick = -400;
        public int lastMeteorX = Integer.MIN_VALUE;
        public int lastMeteorZ = Integer.MIN_VALUE;

        public ActiveDisasterInstance(
                @NotNull ResourceLocation disasterId,
                @NotNull DisasterSeverity severity,
                @NotNull DisasterPhase phase,
                int warningTicksRemaining,
                int warningTotalTicks,
                int activeTicksRemaining,
                int activeTotalTicks,
                boolean forced,
                long instanceSeed
        ) {
            this(disasterId, severity, phase, warningTicksRemaining, warningTotalTicks, activeTicksRemaining, activeTotalTicks, forced, instanceSeed, 1.0F, false);
        }

        public ActiveDisasterInstance(
                @NotNull ResourceLocation disasterId,
                @NotNull DisasterSeverity severity,
                @NotNull DisasterPhase phase,
                int warningTicksRemaining,
                int warningTotalTicks,
                int activeTicksRemaining,
                int activeTotalTicks,
                boolean forced,
                long instanceSeed,
                float intensityScale
        ) {
            this(disasterId, severity, phase, warningTicksRemaining, warningTotalTicks, activeTicksRemaining, activeTotalTicks, forced, instanceSeed, intensityScale, !forced);
        }

        public ActiveDisasterInstance(
                @NotNull ResourceLocation disasterId,
                @NotNull DisasterSeverity severity,
                @NotNull DisasterPhase phase,
                int warningTicksRemaining,
                int warningTotalTicks,
                int activeTicksRemaining,
                int activeTotalTicks,
                boolean forced,
                long instanceSeed,
                float intensityScale,
                boolean dynamicEvolution
        ) {
            this.disasterId = disasterId;
            this.severity = severity;
            this.phase = phase;
            this.warningTicksRemaining = warningTicksRemaining;
            this.warningTotalTicks = warningTotalTicks;
            this.activeTicksRemaining = activeTicksRemaining;
            this.activeTotalTicks = activeTotalTicks;
            this.forced = forced;
            this.instanceSeed = instanceSeed;
            this.windAngleRad = (float) (((instanceSeed & 0xFFFFL) / 65536.0D) * (Math.PI * 2.0D));
            this.intensityScale = DisasterIntensityCategory.clampScale(intensityScale);
            this.targetIntensityScale = this.intensityScale;
            this.dynamicEvolution = dynamicEvolution;
            this.subsiding = false;
            this.nextEvolutionTick = 220 + (int) (Math.abs(instanceSeed >>> 16) % 140L);
        }

        /**
         * Computes smooth normalized disaster intensity in {@code [0.0, 1.0]} with adaptive ramp-in
         * and fade-out ({@code rampTicks = min(200, max(20, activeTotalTicks / 3))}).
         */
        public float computeIntensity() {
            if (this.phase == DisasterPhase.WARNING) {
                if (this.warningTotalTicks <= 0) {
                    return 0.16F;
                }
                float progress = 1.0F - ((float) this.warningTicksRemaining / (float) this.warningTotalTicks);
                // Quadratic precursor curve: sky/horizon subtly brood only in the final half of WARNING
                return Math.max(0.02F, Math.min(0.18F, progress * progress * 0.18F));
            }
            if (this.phase == DisasterPhase.ACTIVE) {
                int total = Math.max(1, this.activeTotalTicks);
                int elapsed = Math.max(this.effectTickCounter, Math.max(0, total - this.activeTicksRemaining));
                int rampTicks = Math.min(200, Math.max(20, total / 3));
                float fadeIn = elapsed < rampTicks ? (0.18F + 0.82F * ((float) elapsed / (float) rampTicks)) : 1.0F;
                float fadeOut = this.activeTicksRemaining < rampTicks
                        ? ((float) this.activeTicksRemaining / (float) rampTicks)
                        : 1.0F;
                return Math.max(0.0F, Math.min(1.0F, Math.min(fadeIn, fadeOut)));
            }
            return 0.0F;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", this.disasterId.toString());
            tag.putInt("severity", this.severity.id());
            tag.putInt("phase", this.phase.id());
            tag.putInt("warnRem", this.warningTicksRemaining);
            tag.putInt("warnTotal", this.warningTotalTicks);
            tag.putInt("actRem", this.activeTicksRemaining);
            tag.putInt("actTotal", this.activeTotalTicks);
            tag.putBoolean("forced", this.forced);
            tag.putLong("seed", this.instanceSeed);
            tag.putInt("effTick", this.effectTickCounter);
            tag.putFloat("windAngle", this.windAngleRad);
            tag.putFloat("intensityScale", this.intensityScale);
            tag.putFloat("targetScale", this.targetIntensityScale);
            tag.putBoolean("dynEvo", this.dynamicEvolution);
            tag.putBoolean("subsiding", this.subsiding);
            tag.putInt("nextEvoTick", this.nextEvolutionTick);
            return tag;
        }

        public static ActiveDisasterInstance load(CompoundTag tag) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
            if (id == null) {
                return null;
            }
            float scale = tag.contains("intensityScale") ? tag.getFloat("intensityScale") : 1.0F;
            boolean forced = tag.getBoolean("forced");
            boolean dynEvo = tag.contains("dynEvo") ? tag.getBoolean("dynEvo") : !forced;
            ActiveDisasterInstance inst = new ActiveDisasterInstance(
                    id,
                    DisasterSeverity.byId(tag.getInt("severity")),
                    DisasterPhase.byId(tag.getInt("phase")),
                    Math.max(0, tag.getInt("warnRem")),
                    Math.max(0, tag.getInt("warnTotal")),
                    Math.max(1, tag.getInt("actRem")),
                    Math.max(1, tag.getInt("actTotal")),
                    forced,
                    tag.getLong("seed"),
                    scale,
                    dynEvo
            );
            inst.effectTickCounter = Math.max(0, tag.getInt("effTick"));
            if (tag.contains("windAngle")) {
                inst.windAngleRad = tag.getFloat("windAngle");
            }
            if (tag.contains("targetScale")) {
                inst.targetIntensityScale = DisasterIntensityCategory.clampScale(tag.getFloat("targetScale"));
            }
            inst.subsiding = tag.getBoolean("subsiding");
            if (tag.contains("nextEvoTick")) {
                inst.nextEvolutionTick = Math.max(0, tag.getInt("nextEvoTick"));
            }
            return inst;
        }
    }

    public static @NotNull PlanetaryDisasterSavedData get(@NotNull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(
                        () -> new PlanetaryDisasterSavedData(level.getSeed() ^ level.dimension().location().hashCode()),
                        PlanetaryDisasterSavedData::load,
                        null
                ),
                DATA_NAME
        );
    }

    private PlanetaryDisasterSavedData(long defaultSeed) {
        this.rngSeed = defaultSeed;
        this.seedInitialized = true;
    }

    public long getFirstLandingUtcTick() {
        return this.firstLandingUtcTick;
    }

    public void setFirstLandingUtcTick(long tick) {
        if (this.firstLandingUtcTick != tick) {
            this.firstLandingUtcTick = tick;
            this.setDirty();
        }
    }

    public long getLastDisasterEndUtcTick() {
        return this.lastDisasterEndUtcTick;
    }

    public void setLastDisasterEndUtcTick(long tick) {
        this.lastDisasterEndUtcTick = tick;
        this.setDirty();
    }

    public long getNextRollUtcTick() {
        return this.nextRollUtcTick;
    }

    public void setNextRollUtcTick(long tick) {
        this.nextRollUtcTick = tick;
        this.setDirty();
    }

    public long getRngSeed() {
        return this.rngSeed;
    }

    public void setRngSeed(long seed) {
        this.rngSeed = seed;
        this.seedInitialized = true;
        this.setDirty();
    }

    public long nextRandomLong() {
        // SplitMix64 deterministic step persisted with the dimension
        long z = (this.rngSeed += 0x9E3779B97F4A7C15L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        this.setDirty();
        return z ^ (z >>> 31);
    }

    public double nextRandomDouble() {
        return (nextRandomLong() >>> 11) * 0x1.0p-53;
    }

    public int getRecentCasualties() {
        return this.recentCasualties;
    }

    public void recordCasualty(long utcTick) {
        this.recentCasualties = Math.min(10, this.recentCasualties + 1);
        this.casualtyDecayUtcTick = utcTick + 72_000L; // 3 Earth days
        this.setDirty();
    }

    public void decayCasualtiesIfNeeded(long utcTick) {
        if (this.recentCasualties > 0 && utcTick >= this.casualtyDecayUtcTick) {
            this.recentCasualties--;
            this.casualtyDecayUtcTick = utcTick + 48_000L;
            this.setDirty();
        }
    }

    public @NotNull List<ActiveDisasterInstance> getInstances() {
        return this.instances;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        tag.putInt("schemaVersion", SCHEMA_VERSION);
        tag.putLong("firstLandingUtcTick", this.firstLandingUtcTick);
        tag.putLong("lastDisasterEndUtcTick", this.lastDisasterEndUtcTick);
        tag.putLong("nextRollUtcTick", this.nextRollUtcTick);
        tag.putLong("rngSeed", this.rngSeed);
        tag.putBoolean("seedInitialized", this.seedInitialized);
        tag.putInt("recentCasualties", this.recentCasualties);
        tag.putLong("casualtyDecayUtcTick", this.casualtyDecayUtcTick);

        ListTag list = new ListTag();
        for (ActiveDisasterInstance inst : this.instances) {
            list.add(inst.save());
        }
        tag.put("instances", list);
        return tag;
    }

    public static @NotNull PlanetaryDisasterSavedData load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        PlanetaryDisasterSavedData data = new PlanetaryDisasterSavedData(tag.getLong("rngSeed"));
        data.firstLandingUtcTick = tag.contains("firstLandingUtcTick") ? tag.getLong("firstLandingUtcTick") : -1L;
        data.lastDisasterEndUtcTick = tag.contains("lastDisasterEndUtcTick") ? tag.getLong("lastDisasterEndUtcTick") : -1L;
        data.nextRollUtcTick = tag.getLong("nextRollUtcTick");
        data.seedInitialized = tag.getBoolean("seedInitialized");
        data.recentCasualties = Math.max(0, tag.getInt("recentCasualties"));
        data.casualtyDecayUtcTick = tag.getLong("casualtyDecayUtcTick");

        if (tag.contains("instances", Tag.TAG_LIST)) {
            ListTag list = tag.getList("instances", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                ActiveDisasterInstance inst = ActiveDisasterInstance.load(list.getCompound(i));
                if (inst != null) {
                    data.instances.add(inst);
                }
            }
        }
        return data;
    }
}
