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

package dev.galacticraft.impl.universe.celestialbody.landable.teleporter.type;

import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.landable.teleporter.type.CelestialTeleporterType;
import dev.galacticraft.impl.universe.celestialbody.landable.teleporter.config.DefaultCelestialTeleporterConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;

public class DirectCelestialTeleporterType extends CelestialTeleporterType<DefaultCelestialTeleporterConfig> {
    @FunctionalInterface
    public interface SatelliteArrivalHandler {
        boolean onSatelliteArrival(ServerLevel level, Entity entity, CelestialBody<?, ?> body, CelestialBody<?, ?> fromBody);
    }

    public static final DirectCelestialTeleporterType INSTANCE = new DirectCelestialTeleporterType();
    private static volatile SatelliteArrivalHandler satelliteArrivalHandler = (level, entity, body, fromBody) -> false;

    private DirectCelestialTeleporterType() {
        super(DefaultCelestialTeleporterConfig.CODEC);
    }

    public static void setSatelliteArrivalHandler(SatelliteArrivalHandler handler) {
        satelliteArrivalHandler = handler != null ? handler : (level, entity, body, fromBody) -> false;
    }

    @Override
    public void onEnterAtmosphere(ServerLevel level, Entity entity, CelestialBody<?, ?> body, CelestialBody<?, ?> fromBody, DefaultCelestialTeleporterConfig config) {
        if (body.isSatellite()) {
            if (satelliteArrivalHandler.onSatelliteArrival(level, entity, body, fromBody)) {
                return;
            }
            entity.teleportTo(level, 10.5F, 62.0F, 6.5F, NO_RELATIVE_MOVEMENT, 90.0F, 0.0F);
            return;
        }

        int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, entity.getBlockX(), entity.getBlockZ());
        if (height == level.getMinBuildHeight()) {
            height = level.getMaxBuildHeight() * 2;
        }

        entity.teleportTo(level, entity.getX(), height, entity.getZ(), NO_RELATIVE_MOVEMENT, entity.getYRot(), entity.getXRot());
    }
}
