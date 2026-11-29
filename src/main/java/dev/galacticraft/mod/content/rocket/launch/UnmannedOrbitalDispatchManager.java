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

package dev.galacticraft.mod.content.rocket.launch;

import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.landable.Landable;
import dev.galacticraft.mod.config.GCConfigUtil;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds remotely-piloted unmanned {@link ModularRocketFlightEntity} vehicles that reached orbital
 * escape height so the remote operator can dispatch ONLY the rocket to another celestial body
 * (or press {@code ESC} to return it safely) without teleporting the operator.
 */
public final class UnmannedOrbitalDispatchManager {
    private static final Map<UUID, PendingUnmannedFlight> PENDING = new ConcurrentHashMap<>();

    private UnmannedOrbitalDispatchManager() {
    }

    public record PendingUnmannedFlight(
            ResourceKey<Level> originDimension,
            double originX,
            double originZ,
            Direction padFacing,
            @Nullable BlockPos originTerminalPos,
            RocketAssemblyGraph graph,
            long energyGj,
            long oxygenDroplets,
            NonNullList<ItemStack> cargoStacks
    ) {
    }

    public static void holdInOrbit(@NotNull ServerPlayer operator, @NotNull ModularRocketFlightEntity rocket) {
        PendingUnmannedFlight previous = PENDING.remove(operator.getUUID());
        if (previous != null && operator.getServer() != null) {
            spawnDescendingRocket(operator.getServer().getLevel(previous.originDimension()), previous, null);
        }
        PendingUnmannedFlight snapshot = new PendingUnmannedFlight(
                rocket.level().dimension(),
                rocket.getX(),
                rocket.getZ(),
                rocket.getPadFacing(),
                rocket.getOriginTerminalPos(),
                rocket.getAssemblyGraph(),
                rocket.getStoredEnergyGj(),
                rocket.getStoredOxygenDroplets(),
                rocket.copyCargoStacks()
        );
        PENDING.put(operator.getUUID(), snapshot);
        rocket.getCargoInventory().clearContent();
        rocket.discard();
    }

    public static boolean hasPending(@NotNull UUID operatorUuid) {
        return PENDING.containsKey(operatorUuid);
    }

    /**
     * Dispatches the operator's held unmanned rocket to {@code destinationBodyId} (or returns it to
     * its origin dimension when {@code destinationBodyId} is empty, e.g. when the operator pressed ESC).
     * Never teleports the operator.
     */
    public static boolean dispatch(
            @NotNull MinecraftServer server,
            @NotNull ServerPlayer operator,
            @NotNull Optional<ResourceLocation> destinationBodyId
    ) {
        PendingUnmannedFlight flight = PENDING.remove(operator.getUUID());
        if (flight == null) {
            return false;
        }

        ServerLevel originLevel = server.getLevel(flight.originDimension());
        if (destinationBodyId.isEmpty()) {
            if (originLevel != null) {
                spawnDescendingRocket(originLevel, flight, operator);
                operator.displayClientMessage(
                        Component.literal(String.format(
                                "[MISSÃO REMOTA] Despacho orbital cancelado — foguete retornando em pouso autônomo em (%d, %d).",
                                (int) Math.floor(flight.originX()),
                                (int) Math.floor(flight.originZ())
                        )).withStyle(ChatFormatting.YELLOW),
                        false
                );
            }
            return true;
        }

        ResourceLocation bodyId = destinationBodyId.get();
        if (GCConfigUtil.disabledCelestialScreenDestinations(server).contains(bodyId)) {
            if (originLevel != null) {
                spawnDescendingRocket(originLevel, flight, operator);
            }
            operator.displayClientMessage(
                    Component.literal("[MISSÃO REMOTA] Destino desabilitado — foguete retornando à origem.").withStyle(ChatFormatting.RED),
                    false
            );
            return false;
        }

        Registry<CelestialBody<?, ?>> bodies = server.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_BODY);
        CelestialBody<?, ?> body = bodies.get(bodyId);
        if (body == null || !(body.type() instanceof Landable landable)) {
            if (originLevel != null) {
                spawnDescendingRocket(originLevel, flight, operator);
            }
            operator.displayClientMessage(
                    Component.literal("[MISSÃO REMOTA] Corpo celeste inválido para pouso — foguete retornando à origem.").withStyle(ChatFormatting.RED),
                    false
            );
            return false;
        }

        ResourceKey<Level> destKey = landable.world(body.config());
        ServerLevel destLevel = server.getLevel(destKey);
        if (destLevel == null || GCConfigUtil.isDimensionDisabled(server, destKey)) {
            if (originLevel != null) {
                spawnDescendingRocket(originLevel, flight, operator);
            }
            operator.displayClientMessage(
                    Component.literal("[MISSÃO REMOTA] Dimensão de destino indisponível — foguete retornando à origem.").withStyle(ChatFormatting.RED),
                    false
            );
            return false;
        }

        ModularRocketFlightEntity spawned = spawnDescendingRocket(destLevel, flight, null);
        if (spawned == null) {
            if (originLevel != null) {
                spawnDescendingRocket(originLevel, flight, operator);
            }
            return false;
        }

        operator.displayClientMessage(
                Component.literal(String.format(
                        "[MISSÃO REMOTA] Foguete não-tripulado enviado para %s (pouso autônomo em X=%d, Z=%d) — você permaneceu na base!",
                        body.name().getString(),
                        (int) Math.floor(spawned.getX()),
                        (int) Math.floor(spawned.getZ())
                )).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                false
        );
        return true;
    }

    private static @Nullable ModularRocketFlightEntity spawnDescendingRocket(
            @Nullable ServerLevel targetLevel,
            @NotNull PendingUnmannedFlight flight,
            @Nullable ServerPlayer returnOperator
    ) {
        if (targetLevel == null) {
            return null;
        }
        int bx = (int) Math.floor(flight.originX());
        int bz = (int) Math.floor(flight.originZ());
        // Force load target chunk so heightmap & spawn succeed cleanly
        targetLevel.getChunk(bx >> 4, bz >> 4);
        int surfaceY = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        if (surfaceY <= targetLevel.getMinBuildHeight() + 2) {
            surfaceY = 72;
        }
        double spawnY = Math.min(targetLevel.getMaxBuildHeight() - 16.0, surfaceY + 95.0);

        ModularRocketFlightEntity rocket = new ModularRocketFlightEntity(GCEntityTypes.MODULAR_ROCKET_FLIGHT, targetLevel);
        rocket.setPos(bx + 0.5, spawnY, bz + 0.5);
        rocket.initializeFlightState(
                flight.graph(),
                flight.energyGj(),
                flight.oxygenDroplets(),
                flight.padFacing(),
                flight.originDimension().equals(targetLevel.dimension()) ? flight.originTerminalPos() : null,
                surfaceY,
                ModularRocketFlightEntity.FlightPhase.RETRO_DESCENT,
                List.of(),
                Map.of()
        );
        rocket.loadCargoStacks(flight.cargoStacks());
        rocket.prepareAutonomousSafeDescent();
        if (returnOperator != null) {
            rocket.setRemoteOperator(returnOperator.getUUID());
        }
        if (!targetLevel.addFreshEntity(rocket)) {
            return null;
        }
        return rocket;
    }
}
