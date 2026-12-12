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

package dev.galacticraft.api.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.wear.PartWear;
import dev.galacticraft.api.wear.WearState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable data-driven snapshot of an assembled (or partially assembled) modular vehicle.
 * Stored on {@code ModularVehicleEntity} via {@code SynchedEntityData} and packed into
 * {@code VehicleCrateItem} via {@code GCDataComponents.VEHICLE_CONFIGURATION}.
 */
public record VehicleConfiguration(
        @NotNull ResourceLocation chassisId,
        @NotNull Map<String, ResourceLocation> installedParts,
        int paintColor,
        long storedEnergy,
        long storedFuel,
        @NotNull Map<String, Float> partWear
) {
    public static final int DEFAULT_PAINT_COLOR = 0xD8DCE3;

    public VehicleConfiguration(
            @NotNull ResourceLocation chassisId,
            @NotNull Map<String, ResourceLocation> installedParts,
            int paintColor,
            long storedEnergy,
            long storedFuel
    ) {
        this(chassisId, installedParts, paintColor, storedEnergy, storedFuel, Map.of());
    }

    public VehicleConfiguration {
        Objects.requireNonNull(chassisId, "chassisId");
        Objects.requireNonNull(installedParts, "installedParts");
        installedParts = Collections.unmodifiableMap(new LinkedHashMap<>(installedParts));
        storedEnergy = Math.max(0L, storedEnergy);
        storedFuel = Math.max(0L, storedFuel);
        if (partWear == null || partWear.isEmpty()) {
            partWear = Map.of();
        } else {
            Map<String, Float> cleanWear = new LinkedHashMap<>(partWear.size());
            for (Map.Entry<String, Float> entry : partWear.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null && installedParts.containsKey(entry.getKey())) {
                    float val = Float.isFinite(entry.getValue())
                            ? (float) Math.round(Mth.clamp(entry.getValue(), PartWear.MIN_INTEGRITY, PartWear.MAX_INTEGRITY))
                            : PartWear.MAX_INTEGRITY;
                    if (val < PartWear.MAX_INTEGRITY - PartWear.PRISTINE_EPSILON) {
                        cleanWear.put(entry.getKey(), val);
                    }
                }
            }
            partWear = cleanWear.isEmpty() ? Map.of() : Collections.unmodifiableMap(cleanWear);
        }
    }

    public static @NotNull VehicleConfiguration emptyChassis(@NotNull ResourceLocation chassisId) {
        return new VehicleConfiguration(chassisId, Map.of(), DEFAULT_PAINT_COLOR, 0L, 0L, Map.of());
    }

    public @Nullable ResourceLocation getPart(@NotNull String hardpointId) {
        return this.installedParts.get(hardpointId);
    }

    public boolean hasPart(@NotNull String hardpointId) {
        return this.installedParts.containsKey(hardpointId);
    }

    /**
     * {@return the integrity percentage in {@code [0.0, 100.0]} for {@code hardpointId}, defaulting to {@code 100.0F}}
     */
    public float getPartIntegrity(@NotNull String hardpointId) {
        Float stored = this.partWear.get(hardpointId);
        return stored != null ? stored : PartWear.MAX_INTEGRITY;
    }

    /**
     * Computes average wear efficiency across all installed hardpoints for {@code difficulty}.
     */
    public float computeAverageWearEfficiency(@NotNull GCModDifficulty difficulty) {
        if (difficulty == GCModDifficulty.EASY || this.installedParts.isEmpty() || this.partWear.isEmpty()) {
            return 1.0F;
        }
        float sum = 0.0F;
        int count = 0;
        for (String hp : this.installedParts.keySet()) {
            float integrity = this.getPartIntegrity(hp);
            sum += WearState.efficiencyForIntegrity(integrity, difficulty);
            count++;
        }
        return count > 0 ? sum / count : 1.0F;
    }

    public @NotNull VehicleConfiguration withPart(@NotNull String hardpointId, @NotNull ResourceLocation partId) {
        return this.withPart(hardpointId, partId, PartWear.MAX_INTEGRITY);
    }

    public @NotNull VehicleConfiguration withPart(@NotNull String hardpointId, @NotNull ResourceLocation partId, float integrity) {
        Map<String, ResourceLocation> next = new LinkedHashMap<>(this.installedParts);
        next.put(hardpointId, partId);
        Map<String, Float> nextWear = new LinkedHashMap<>(this.partWear);
        float clamped = (float) Math.round(Mth.clamp(integrity, PartWear.MIN_INTEGRITY, PartWear.MAX_INTEGRITY));
        if (clamped < PartWear.MAX_INTEGRITY - PartWear.PRISTINE_EPSILON) {
            nextWear.put(hardpointId, clamped);
        } else {
            nextWear.remove(hardpointId);
        }
        return new VehicleConfiguration(this.chassisId, next, this.paintColor, this.storedEnergy, this.storedFuel, nextWear);
    }

    public @NotNull VehicleConfiguration withPartWear(@NotNull String hardpointId, float integrity) {
        if (!this.installedParts.containsKey(hardpointId)) {
            return this;
        }
        Map<String, Float> nextWear = new LinkedHashMap<>(this.partWear);
        float clamped = (float) Math.round(Mth.clamp(integrity, PartWear.MIN_INTEGRITY, PartWear.MAX_INTEGRITY));
        if (clamped < PartWear.MAX_INTEGRITY - PartWear.PRISTINE_EPSILON) {
            nextWear.put(hardpointId, clamped);
        } else {
            nextWear.remove(hardpointId);
        }
        return new VehicleConfiguration(this.chassisId, this.installedParts, this.paintColor, this.storedEnergy, this.storedFuel, nextWear);
    }

    public @NotNull VehicleConfiguration withPartWearMap(@NotNull Map<String, Float> nextWear) {
        return new VehicleConfiguration(this.chassisId, this.installedParts, this.paintColor, this.storedEnergy, this.storedFuel, nextWear);
    }

    public @NotNull VehicleConfiguration withoutPart(@NotNull String hardpointId) {
        if (!this.installedParts.containsKey(hardpointId)) {
            return this;
        }
        Map<String, ResourceLocation> next = new LinkedHashMap<>(this.installedParts);
        next.remove(hardpointId);
        Map<String, Float> nextWear = this.partWear.isEmpty() ? Map.of() : new LinkedHashMap<>(this.partWear);
        if (!nextWear.isEmpty()) {
            nextWear.remove(hardpointId);
        }
        return new VehicleConfiguration(this.chassisId, next, this.paintColor, this.storedEnergy, this.storedFuel, nextWear);
    }

    public @NotNull VehicleConfiguration withResources(long energy, long fuel) {
        return new VehicleConfiguration(this.chassisId, this.installedParts, this.paintColor, energy, fuel, this.partWear);
    }

    public @NotNull VehicleConfiguration withStoredEnergy(long energy) {
        return this.withResources(energy, this.storedFuel);
    }

    public @NotNull VehicleConfiguration withPaintColor(int color) {
        return new VehicleConfiguration(this.chassisId, this.installedParts, color, this.storedEnergy, this.storedFuel, this.partWear);
    }

    public static final Codec<VehicleConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("chassis_id").forGetter(VehicleConfiguration::chassisId),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC)
                    .optionalFieldOf("installed_parts", Map.of())
                    .forGetter(VehicleConfiguration::installedParts),
            Codec.INT.optionalFieldOf("paint_color", DEFAULT_PAINT_COLOR).forGetter(VehicleConfiguration::paintColor),
            Codec.LONG.optionalFieldOf("stored_energy", 0L).forGetter(VehicleConfiguration::storedEnergy),
            Codec.LONG.optionalFieldOf("stored_fuel", 0L).forGetter(VehicleConfiguration::storedFuel),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT)
                    .optionalFieldOf("part_wear", Map.of())
                    .forGetter(VehicleConfiguration::partWear)
    ).apply(instance, VehicleConfiguration::new));

    private static final int MAX_MAP_ENTRIES = 128;

    public static final StreamCodec<ByteBuf, VehicleConfiguration> STREAM_CODEC = StreamCodec.of(
            (buf, cfg) -> {
                ResourceLocation.STREAM_CODEC.encode(buf, cfg.chassisId);
                int partCount = Math.min(cfg.installedParts.size(), MAX_MAP_ENTRIES);
                ByteBufCodecs.VAR_INT.encode(buf, partCount);
                int written = 0;
                for (Map.Entry<String, ResourceLocation> entry : cfg.installedParts.entrySet()) {
                    if (written++ >= partCount) {
                        break;
                    }
                    ByteBufCodecs.STRING_UTF8.encode(buf, entry.getKey());
                    ResourceLocation.STREAM_CODEC.encode(buf, entry.getValue());
                }
                ByteBufCodecs.INT.encode(buf, cfg.paintColor);
                ByteBufCodecs.VAR_LONG.encode(buf, cfg.storedEnergy);
                ByteBufCodecs.VAR_LONG.encode(buf, cfg.storedFuel);
                int wearCount = Math.min(cfg.partWear.size(), MAX_MAP_ENTRIES);
                ByteBufCodecs.VAR_INT.encode(buf, wearCount);
                written = 0;
                for (Map.Entry<String, Float> entry : cfg.partWear.entrySet()) {
                    if (written++ >= wearCount) {
                        break;
                    }
                    ByteBufCodecs.STRING_UTF8.encode(buf, entry.getKey());
                    ByteBufCodecs.FLOAT.encode(buf, entry.getValue());
                }
            },
            buf -> {
                ResourceLocation chassisId = ResourceLocation.STREAM_CODEC.decode(buf);
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                if (count < 0 || count > MAX_MAP_ENTRIES) {
                    throw new io.netty.handler.codec.DecoderException("Invalid VehicleConfiguration part count: " + count);
                }
                Map<String, ResourceLocation> parts = new LinkedHashMap<>(count);
                for (int i = 0; i < count; i++) {
                    String hp = ByteBufCodecs.STRING_UTF8.decode(buf);
                    ResourceLocation part = ResourceLocation.STREAM_CODEC.decode(buf);
                    parts.put(hp, part);
                }
                int color = ByteBufCodecs.INT.decode(buf);
                long energy = ByteBufCodecs.VAR_LONG.decode(buf);
                long fuel = ByteBufCodecs.VAR_LONG.decode(buf);
                int wearCount = ByteBufCodecs.VAR_INT.decode(buf);
                if (wearCount < 0 || wearCount > MAX_MAP_ENTRIES) {
                    throw new io.netty.handler.codec.DecoderException("Invalid VehicleConfiguration wear count: " + wearCount);
                }
                Map<String, Float> wear = wearCount > 0 ? new LinkedHashMap<>(wearCount) : Map.of();
                for (int i = 0; i < wearCount; i++) {
                    String hp = ByteBufCodecs.STRING_UTF8.decode(buf);
                    float integrity = ByteBufCodecs.FLOAT.decode(buf);
                    wear.put(hp, integrity);
                }
                return new VehicleConfiguration(chassisId, parts, color, energy, fuel, wear);
            }
    );
}
