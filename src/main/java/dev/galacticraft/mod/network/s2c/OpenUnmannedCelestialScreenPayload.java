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

package dev.galacticraft.mod.network.s2c;

import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.rocket.RocketData;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.util.StreamCodecs;
import dev.galacticraft.impl.network.s2c.S2CPayload;
import dev.galacticraft.mod.Constant;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Server-to-client payload opening {@code CelestialSelectionScreen} in unmanned remote dispatch
 * mode (ESC closable, dispatches ONLY the unmanned rocket without teleporting the player).
 */
public record OpenUnmannedCelestialScreenPayload(
        @Nullable RocketData data,
        Holder<CelestialBody<?, ?>> celestialBody,
        List<ResourceLocation> disabledDestinations
) implements S2CPayload {
    public static volatile Consumer<OpenUnmannedCelestialScreenPayload> CLIENT_HANDLER = payload -> {
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenUnmannedCelestialScreenPayload> STREAM_CODEC = StreamCodec.composite(
            StreamCodecs.ofNullable(RocketData.STREAM_CODEC),
            OpenUnmannedCelestialScreenPayload::data,
            ByteBufCodecs.holderRegistry(AddonRegistries.CELESTIAL_BODY),
            OpenUnmannedCelestialScreenPayload::celestialBody,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()),
            OpenUnmannedCelestialScreenPayload::disabledDestinations,
            OpenUnmannedCelestialScreenPayload::new
    );

    public static final ResourceLocation ID = Constant.id("open_unmanned_celestial_screen");
    public static final Type<OpenUnmannedCelestialScreenPayload> TYPE = new Type<>(ID);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public Runnable handle(ClientPlayNetworking.@NotNull Context context) {
        return () -> CLIENT_HANDLER.accept(this);
    }
}
