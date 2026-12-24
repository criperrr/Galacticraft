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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Functional Phase 1 stub implementation of {@link StudioDisasterAdapter}.
 * Produces deterministic tick-driven block deltas, geometric hazard zones, and scalar telemetry
 * so the frontend disaster panel can be validated end-to-end before Phase 4 integration.
 */
public final class StubDisasterAdapter implements StudioDisasterAdapter {
    private static final List<DisasterDescriptor> CATALOG = List.of(
            new DisasterDescriptor(
                    "meteor_impact",
                    "Meteor Impact (Cat III)",
                    "CAT_III",
                    "Simulated kinetic impact crater with thermal ejecta ring and shockwave radius.",
                    Map.of("radius", 12.0, "intensity", 1.0)
            ),
            new DisasterDescriptor(
                    "solar_flare",
                    "Coronal Mass Ejection / Solar Flare (Cat II)",
                    "CAT_II",
                    "Elevated ionizing radiation and surface thermal spike across exposed terrain.",
                    Map.of("radius", 48.0, "intensity", 0.85)
            ),
            new DisasterDescriptor(
                    "dust_storm",
                    "Global Dust Storm (Cat I)",
                    "CAT_I",
                    "High-velocity abrasive dust front reducing solar flux and visibility.",
                    Map.of("radius", 64.0, "intensity", 0.70)
            ),
            new DisasterDescriptor(
                    "cryo_vent",
                    "Cryovolcanic Plume (Cat II)",
                    "CAT_II",
                    "Sub-surface cryomagma fissure depositing frost crusts and pressure plume.",
                    Map.of("radius", 18.0, "intensity", 0.90)
            )
    );

    private boolean active = false;
    private String activeId = "";
    private int originX = 0;
    private int originY = 80;
    private int originZ = 0;
    private double radius = 16.0;
    private double intensity = 1.0;
    private int elapsedTicks = 0;
    private final Map<String, BlockDelta> deltaMap = new LinkedHashMap<>();

    @Override
    public List<DisasterDescriptor> listDisasters() {
        return CATALOG;
    }

    @Override
    public synchronized DisasterSnapshot trigger(String id, int x, int y, int z, Map<String, Double> params) {
        this.active = true;
        this.activeId = id == null || id.isBlank() ? "meteor_impact" : id;
        this.originX = x;
        this.originY = y;
        this.originZ = z;
        this.radius = params != null && params.containsKey("radius") ? Math.max(4.0, Math.min(96.0, params.get("radius"))) : 16.0;
        this.intensity = params != null && params.containsKey("intensity") ? Math.max(0.1, Math.min(3.0, params.get("intensity"))) : 1.0;
        this.elapsedTicks = 0;
        this.deltaMap.clear();
        advanceSimulation(1);
        return buildSnapshot();
    }

    @Override
    public synchronized DisasterSnapshot step(int ticks) {
        if (!this.active || ticks <= 0) {
            return buildSnapshot();
        }
        advanceSimulation(Math.min(ticks, 400));
        return buildSnapshot();
    }

    @Override
    public synchronized DisasterSnapshot reset() {
        this.active = false;
        this.activeId = "";
        this.elapsedTicks = 0;
        this.deltaMap.clear();
        return buildSnapshot();
    }

    @Override
    public synchronized DisasterSnapshot snapshot() {
        return buildSnapshot();
    }

    private void advanceSimulation(int ticks) {
        this.elapsedTicks += ticks;
        double progress = Math.min(1.0, this.elapsedTicks / 40.0);
        int currentR = Math.max(2, (int) Math.round(this.radius * progress));

        if ("meteor_impact".equals(this.activeId)) {
            int maxR = Math.min(currentR, 14);
            for (int dx = -maxR; dx <= maxR; dx++) {
                for (int dz = -maxR; dz <= maxR; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= maxR && d >= maxR - 2.0) {
                        putDelta(this.originX + dx, this.originY, this.originZ + dz, "minecraft:magma_block", 0xE85A20);
                    } else if (d < maxR - 2.0 && this.deltaMap.size() < 1200) {
                        putDelta(this.originX + dx, this.originY, this.originZ + dz, "minecraft:basalt", 0x3D404A);
                    }
                }
            }
        } else if ("cryo_vent".equals(this.activeId)) {
            int maxR = Math.min(currentR, 12);
            for (int dx = -maxR; dx <= maxR; dx++) {
                for (int dz = -maxR; dz <= maxR; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= maxR && ((dx + dz) & 1) == 0 && this.deltaMap.size() < 1200) {
                        putDelta(this.originX + dx, this.originY + 1, this.originZ + dz, "galacticraft:dense_ice", 0x9AD9FF);
                    }
                }
            }
        }
    }

    private void putDelta(int x, int y, int z, String blockId, int rgb) {
        this.deltaMap.put(x + "," + y + "," + z, new BlockDelta(x, y, z, blockId, rgb));
    }

    private DisasterSnapshot buildSnapshot() {
        if (!this.active) {
            return new DisasterSnapshot(
                    false,
                    "",
                    0,
                    List.of(),
                    List.of(),
                    new ScalarField(220.0, 0.0, 0.4, 0.0, 0.0)
            );
        }

        double progress = Math.min(1.0, this.elapsedTicks / 60.0);
        double curRadius = Math.max(3.0, this.radius * (0.25 + 0.75 * progress));
        int zoneColor = switch (this.activeId) {
            case "meteor_impact" -> 0xFF5522;
            case "solar_flare" -> 0xFFB830;
            case "dust_storm" -> 0xC9884B;
            case "cryo_vent" -> 0x55CCFF;
            default -> 0xFF4488;
        };

        List<EffectZone> zones = new ArrayList<>();
        zones.add(new EffectZone(
                this.activeId + "_core",
                "meteor_impact".equals(this.activeId) ? "sphere" : "cylinder",
                this.originX,
                this.originY,
                this.originZ,
                curRadius,
                Math.max(16.0, curRadius * 1.4),
                this.intensity * (1.0 - 0.15 * progress),
                zoneColor
        ));

        ScalarField scalars = switch (this.activeId) {
            case "meteor_impact" -> new ScalarField(
                    220.0 + 480.0 * this.intensity * (1.0 - 0.3 * progress),
                    12.0 * this.intensity * (1.0 - 0.5 * progress),
                    1.2,
                    85.0 * this.intensity * (1.0 - 0.4 * progress),
                    Math.min(1.0, 0.75 * this.intensity)
            );
            case "solar_flare" -> new ScalarField(
                    310.0 + 90.0 * this.intensity,
                    0.0,
                    240.0 * this.intensity * (0.4 + 0.6 * progress),
                    0.0,
                    Math.min(1.0, 0.85 * this.intensity)
            );
            case "dust_storm" -> new ScalarField(
                    215.0 - 15.0 * progress,
                    0.85,
                    0.6,
                    42.0 * this.intensity * (0.3 + 0.7 * progress),
                    Math.min(1.0, 0.55 * this.intensity)
            );
            case "cryo_vent" -> new ScalarField(
                    95.0 - 20.0 * progress,
                    4.5 * this.intensity,
                    0.5,
                    24.0 * this.intensity,
                    Math.min(1.0, 0.65 * this.intensity)
            );
            default -> new ScalarField(250.0, 1.0, 1.0, 10.0, 0.5);
        };

        return new DisasterSnapshot(
                true,
                this.activeId,
                this.elapsedTicks,
                List.copyOf(this.deltaMap.values()),
                zones,
                scalars
        );
    }
}
