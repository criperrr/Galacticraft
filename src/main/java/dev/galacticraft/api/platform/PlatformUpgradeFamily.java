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

package dev.galacticraft.api.platform;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The six mutually-exclusive adaptive upgrade families installable on modular rocket
 * platform upgrade wing sockets.
 */
public enum PlatformUpgradeFamily implements StringRepresentable {
    ASSEMBLY("assembly", "adaptive_01_assembly", true, SocketIoProfile.ENERGY),
    PROPELLANT("propellant", "adaptive_02_propellant", true, SocketIoProfile.PROPELLANT_FLUID),
    SAFETY("safety", "adaptive_03_safety", true, SocketIoProfile.WATER_FLUID),
    MAINTENANCE("maintenance", "adaptive_04_maintenance", true, SocketIoProfile.ENERGY),
    TELEMETRY("telemetry", "adaptive_05_telemetry", false, SocketIoProfile.ENERGY),
    POWER_LOGISTICS("power_logistics", "adaptive_06_power", false, SocketIoProfile.ENERGY_AND_CARGO);

    public enum SocketIoProfile {
        ENERGY(true, false, false, false),
        PROPELLANT_FLUID(false, true, false, false),
        WATER_FLUID(false, false, true, false),
        ENERGY_AND_CARGO(true, false, false, true);

        private final boolean exposesEnergy;
        private final boolean exposesPropellantFluid;
        private final boolean exposesWaterFluid;
        private final boolean exposesCargoItems;

        SocketIoProfile(boolean exposesEnergy, boolean exposesPropellantFluid, boolean exposesWaterFluid, boolean exposesCargoItems) {
            this.exposesEnergy = exposesEnergy;
            this.exposesPropellantFluid = exposesPropellantFluid;
            this.exposesWaterFluid = exposesWaterFluid;
            this.exposesCargoItems = exposesCargoItems;
        }

        public boolean exposesEnergy() {
            return this.exposesEnergy;
        }

        public boolean exposesPropellantFluid() {
            return this.exposesPropellantFluid;
        }

        public boolean exposesWaterFluid() {
            return this.exposesWaterFluid;
        }

        public boolean exposesCargoItems() {
            return this.exposesCargoItems;
        }
    }

    public static final Codec<PlatformUpgradeFamily> CODEC = StringRepresentable.fromEnum(PlatformUpgradeFamily::values);
    public static final StreamCodec<ByteBuf, PlatformUpgradeFamily> STREAM_CODEC = ByteBufCodecs.idMapper(
            i -> values()[Math.floorMod(i, values().length)],
            Enum::ordinal
    );

    private final String serializedName;
    private final String modelPrefix;
    private final boolean blocksLaunchDuringWork;
    private final SocketIoProfile ioProfile;

    PlatformUpgradeFamily(
            String serializedName,
            String modelPrefix,
            boolean blocksLaunchDuringWork,
            SocketIoProfile ioProfile
    ) {
        this.serializedName = serializedName;
        this.modelPrefix = modelPrefix;
        this.blocksLaunchDuringWork = blocksLaunchDuringWork;
        this.ioProfile = ioProfile;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    public @NotNull String modelPrefix() {
        return this.modelPrefix;
    }

    public @NotNull String modelKey(@NotNull PlatformUpgradeTier tier) {
        return this.modelPrefix + "_" + tier.getSerializedName();
    }

    /**
     * Returns {@code true} when installing or removing this family requires pad proximity
     * access and therefore blocks T-0 launch sequences while work is in progress.
     */
    public boolean blocksLaunchDuringWork() {
        return this.blocksLaunchDuringWork;
    }

    public @NotNull SocketIoProfile ioProfile() {
        return this.ioProfile;
    }

    public int bitMask() {
        return 1 << this.ordinal();
    }

    public static @Nullable PlatformUpgradeFamily byName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        for (PlatformUpgradeFamily value : values()) {
            if (value.serializedName.equals(name)) {
                return value;
            }
        }
        return null;
    }

    public static @NotNull PlatformUpgradeFamily byOrdinal(int ordinal) {
        PlatformUpgradeFamily[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }
}
