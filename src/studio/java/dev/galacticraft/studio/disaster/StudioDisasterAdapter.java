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

package dev.galacticraft.studio.disaster;

import java.util.List;
import java.util.Map;

/**
 * Decoupled disaster simulation contract for Worldgen Studio.
 * Phase 1 ships {@link StubDisasterAdapter}; Phase 4 can swap in the real GC5 planetary disaster engine
 * without changing the HTTP/WebSocket protocol or web frontend.
 */
public interface StudioDisasterAdapter {
    record DisasterDescriptor(
            String id,
            String name,
            String category,
            String description,
            Map<String, Object> defaultParams
    ) {
    }

    record BlockDelta(
            int x,
            int y,
            int z,
            String blockId,
            int rgbColor
    ) {
    }

    record EffectZone(
            String id,
            String shape,
            double centerX,
            double centerY,
            double centerZ,
            double radius,
            double height,
            double intensity,
            int rgbColor
    ) {
    }

    record ScalarField(
            double ambientTemperatureK,
            double surfacePressureKpa,
            double radiationMsvPerHr,
            double windSpeedMs,
            double severityIndex
    ) {
    }

    record DisasterSnapshot(
            boolean active,
            String activeDisasterId,
            int elapsedTicks,
            List<BlockDelta> blockDeltas,
            List<EffectZone> effectZones,
            ScalarField scalars
    ) {
    }

    List<DisasterDescriptor> listDisasters();

    DisasterSnapshot trigger(String id, int x, int y, int z, Map<String, Double> params);

    DisasterSnapshot step(int ticks);

    DisasterSnapshot reset();

    DisasterSnapshot snapshot();
}
