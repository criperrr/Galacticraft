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
import dev.galacticraft.api.difficulty.GCModDifficulty;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Upgrade tier for modular rocket platform adaptive upgrades ({@code Mk I}, {@code Mk II}, {@code Mk III}).
 * Enforces strict platform size caps and defines base timed construction durations.
 */
public enum PlatformUpgradeTier implements StringRepresentable {
    MK1("mk1", "Mk I", 1, 200, PlatformSize.SIZE_1X1),
    MK2("mk2", "Mk II", 2, 500, PlatformSize.SIZE_5X5),
    MK3("mk3", "Mk III", 3, 1200, PlatformSize.SIZE_9X9);

    public static final Codec<PlatformUpgradeTier> CODEC = StringRepresentable.fromEnum(PlatformUpgradeTier::values);
    public static final StreamCodec<ByteBuf, PlatformUpgradeTier> STREAM_CODEC = ByteBufCodecs.idMapper(
            i -> values()[Math.floorMod(i, values().length)],
            Enum::ordinal
    );

    private final String serializedName;
    private final String displayLabel;
    private final int level;
    private final int baseConstructionTicks;
    private final PlatformSize minimumPlatformSize;

    PlatformUpgradeTier(
            String serializedName,
            String displayLabel,
            int level,
            int baseConstructionTicks,
            PlatformSize minimumPlatformSize
    ) {
        this.serializedName = serializedName;
        this.displayLabel = displayLabel;
        this.level = level;
        this.baseConstructionTicks = baseConstructionTicks;
        this.minimumPlatformSize = minimumPlatformSize;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    public @NotNull String displayLabel() {
        return this.displayLabel;
    }

    public int level() {
        return this.level;
    }

    public int baseConstructionTicks() {
        return this.baseConstructionTicks;
    }

    public @NotNull PlatformSize minimumPlatformSize() {
        return this.minimumPlatformSize;
    }

    public boolean isAllowedOn(@Nullable PlatformSize size) {
        return size != null && this.level <= size.maxUpgradeTier();
    }

    public int scaledConstructionTicks(@Nullable GCModDifficulty difficulty, boolean creativeInstant) {
        if (creativeInstant) {
            return 0;
        }
        float scale = difficulty != null ? difficulty.platformConstructionScale() : 1.0F;
        return Math.max(1, Math.round(this.baseConstructionTicks * scale));
    }

    public static @Nullable PlatformUpgradeTier byName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        for (PlatformUpgradeTier value : values()) {
            if (value.serializedName.equals(name)) {
                return value;
            }
        }
        return null;
    }

    public static @NotNull PlatformUpgradeTier byLevel(int level) {
        for (PlatformUpgradeTier value : values()) {
            if (value.level == level) {
                return value;
            }
        }
        return MK1;
    }
}
