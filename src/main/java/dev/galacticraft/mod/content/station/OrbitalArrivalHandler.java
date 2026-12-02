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

package dev.galacticraft.mod.content.station;

import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.impl.universe.celestialbody.landable.teleporter.type.DirectCelestialTeleporterType;
import dev.galacticraft.mod.attachments.GCServerPlayer;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Restores a player's {@link ModularRocketFlightEntity} when arriving at an orbital space station,
 * aligning it horizontally for manual/auto docking or placing it in safe {@code ORBITAL_HOVER}
 * fallback when no unobstructed docking port is available.
 */
public final class OrbitalArrivalHandler {
    private OrbitalArrivalHandler() {
    }

    public static void init() {
        DirectCelestialTeleporterType.setSatelliteArrivalHandler(OrbitalArrivalHandler::handleArrival);
    }

    public static boolean handleArrival(ServerLevel level, Entity entity, CelestialBody<?, ?> body, CelestialBody<?, ?> fromBody) {
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }
        GCServerPlayer gcPlayer = GCServerPlayer.get(player);
        if (!gcPlayer.hasModularRocketGraph()) {
            return false;
        }

        // Ensure starter station chunks are loaded and all solar/machine wires are connected.
        level.getChunk(0, 0);
        level.getChunk(1, 0);
        level.getChunk(0, -1);
        level.getChunk(0, 1);
        StationStructureBuilder.refreshStarterCoreConnections(level, StationStructureBuilder.DEFAULT_ORIGIN);

        DockingPortBlockEntity port = DockingPortBlockEntity.findAvailableDockingPort(
                level,
                StationStructureBuilder.DEFAULT_SPAWN,
                3
        );

        ModularRocketFlightEntity rocket = new ModularRocketFlightEntity(GCEntityTypes.MODULAR_ROCKET_FLIGHT, level);
        rocket.initializeOrbitalArrival(
                level,
                gcPlayer.getModularRocketGraph(),
                gcPlayer.getModularRocketEnergy(),
                gcPlayer.getModularRocketOxygen(),
                port,
                List.of(player.getUUID()),
                Map.of()
        );
        rocket.loadCargoStacks(gcPlayer.getRocketStacks());
        gcPlayer.getRocketStacks().clear();
        gcPlayer.clearModularRocketState();

        player.teleportTo(level, rocket.getX(), rocket.getY(), rocket.getZ(), Set.of(), rocket.getYawDeg(), 0.0F);
        if (level.addFreshEntity(rocket)) {
            player.startRiding(rocket, true);
            return true;
        }
        return false;
    }
}
