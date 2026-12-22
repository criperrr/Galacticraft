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

package dev.galacticraft.api.disaster;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntFunction;

/**
 * Severity tier of a planetary disaster, governing HUD alert styling and storyteller concurrency limits.
 */
@ApiStatus.Experimental
public enum DisasterSeverity implements StringRepresentable {
    MODERATE(0, "moderate"),
    HIGH(1, "high"),
    EXTREME(2, "extreme");

    public static final Codec<DisasterSeverity> CODEC = StringRepresentable.fromEnum(DisasterSeverity::values);
    private static final IntFunction<DisasterSeverity> BY_ID = ByIdMap.continuous(
            DisasterSeverity::id, values(), ByIdMap.OutOfBoundsStrategy.CLAMP
    );
    public static final StreamCodec<ByteBuf, DisasterSeverity> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, DisasterSeverity::id);

    private final int id;
    private final String serializedName;

    DisasterSeverity(int id, String serializedName) {
        this.id = id;
        this.serializedName = serializedName;
    }

    public int id() {
        return this.id;
    }

    public static @NotNull DisasterSeverity byId(int id) {
        return BY_ID.apply(id);
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }
}
