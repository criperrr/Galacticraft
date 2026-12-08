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

package dev.galacticraft.mod.world.station;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

/**
 * Per-dimension conserved water mass ledger for Space Stations (ISS ECLSS model):
 * tracks {@code usableWaterMb} (clean potable/process water) and {@code dirtyWaterMb}
 * (greywater/humidity condensate awaiting purification).
 * <p>
 * Strict mass conservation: {@code totalWaterMb = usableWaterMb + dirtyWaterMb}.
 * Neither life-support usage nor the {@link dev.galacticraft.mod.content.block.entity.machine.WaterPurifierBlockEntity}
 * can ever create water out of nothing — recycling strictly converts existing {@code dirtyWaterMb}
 * back into clean water with realistic recovery efficiency (90%–98%).
 */
public class StationWaterSavedData extends SavedData {
    private static final String DATA_NAME = "galacticraft_station_water";
    public static final long DEFAULT_MAX_CAPACITY_MB = 64_000L; // 64 buckets

    private long usableWaterMb = 0L;
    private long dirtyWaterMb = 0L;
    private long maxCapacityMb = DEFAULT_MAX_CAPACITY_MB;

    public StationWaterSavedData() {
    }

    public static StationWaterSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(StationWaterSavedData::new, StationWaterSavedData::load, null),
                DATA_NAME
        );
    }

    public static StationWaterSavedData load(CompoundTag tag, HolderLookup.Provider lookup) {
        StationWaterSavedData data = new StationWaterSavedData();
        data.maxCapacityMb = Math.max(1_000L, tag.contains("max_capacity_mb") ? tag.getLong("max_capacity_mb") : DEFAULT_MAX_CAPACITY_MB);
        data.usableWaterMb = Math.max(0L, Math.min(data.maxCapacityMb, tag.getLong("usable_water_mb")));
        long rem = Math.max(0L, data.maxCapacityMb - data.usableWaterMb);
        data.dirtyWaterMb = Math.max(0L, Math.min(rem, tag.getLong("dirty_water_mb")));
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider lookup) {
        tag.putLong("usable_water_mb", this.usableWaterMb);
        tag.putLong("dirty_water_mb", this.dirtyWaterMb);
        tag.putLong("max_capacity_mb", this.maxCapacityMb);
        return tag;
    }

    public long getUsableWaterMb() {
        return this.usableWaterMb;
    }

    public long getDirtyWaterMb() {
        return this.dirtyWaterMb;
    }

    public long getTotalWaterMb() {
        return this.usableWaterMb + this.dirtyWaterMb;
    }

    public long getMaxCapacityMb() {
        return this.maxCapacityMb;
    }

    public long getFreeSpaceMb() {
        return Math.max(0L, this.maxCapacityMb - getTotalWaterMb());
    }

    /**
     * Adds clean water into the station reservoir (from buckets, pipes, or external ice purification).
     *
     * @return actual mB inserted
     */
    public long insertUsableWater(long amountMb) {
        if (amountMb <= 0L) {
            return 0L;
        }
        long accepted = Math.min(amountMb, getFreeSpaceMb());
        if (accepted > 0L) {
            this.usableWaterMb += accepted;
            this.setDirty();
        }
        return accepted;
    }

    /**
     * Extracts clean usable water from the station reservoir.
     *
     * @return actual mB extracted
     */
    public long extractUsableWater(long amountMb) {
        if (amountMb <= 0L) {
            return 0L;
        }
        long extracted = Math.min(amountMb, this.usableWaterMb);
        if (extracted > 0L) {
            this.usableWaterMb -= extracted;
            this.setDirty();
        }
        return extracted;
    }

    /**
     * Simulates crew / habitat life-support water usage: draws clean {@code usableWaterMb}
     * and converts ~96% into {@code dirtyWaterMb} (4% unavoidable airlock/evaporation loss).
     * Never increases total water mass.
     */
    public long consumeForLifeSupport(long requestedMb) {
        if (requestedMb <= 0L || this.usableWaterMb <= 0L) {
            return 0L;
        }
        long used = Math.min(requestedMb, this.usableWaterMb);
        this.usableWaterMb -= used;
        // 96% becomes greywater/humidity condensate; ~4% lost to space/evaporation
        long dirtyGenerated = Math.max(0L, Math.round(used * 0.96D));
        this.dirtyWaterMb = Math.min(this.maxCapacityMb - this.usableWaterMb, this.dirtyWaterMb + dirtyGenerated);
        this.setDirty();
        return used;
    }

    /**
     * Draws real {@code dirtyWaterMb} from the station to be purified by a Water Purifier.
     * Strictly conserves mass: if {@code dirtyWaterMb == 0}, returns {@code 0}.
     *
     * @param maxDirtyToConsumeMb maximum dirty water mB to draw
     * @param recoveryEfficiency  filter recovery efficiency (0.90 .. 0.98)
     * @param returnToStation     if true, deposits purified water directly back into {@code usableWaterMb};
     *                            if false, caller receives the purified water into its own tank
     * @return purified clean water mB produced (always &lt;= consumed dirty water)
     */
    public long recycleDirtyWater(long maxDirtyToConsumeMb, double recoveryEfficiency, boolean returnToStation) {
        if (maxDirtyToConsumeMb <= 0L || this.dirtyWaterMb <= 0L) {
            return 0L;
        }
        long consumed = Math.min(maxDirtyToConsumeMb, this.dirtyWaterMb);
        double clampedEff = Math.max(0.5D, Math.min(0.99D, recoveryEfficiency));
        long recovered = Math.max(1L, Math.min(consumed, Math.round(consumed * clampedEff)));
        this.dirtyWaterMb -= consumed;
        if (returnToStation) {
            this.usableWaterMb = Math.min(this.maxCapacityMb - this.dirtyWaterMb, this.usableWaterMb + recovered);
        }
        this.setDirty();
        return recovered;
    }
}
