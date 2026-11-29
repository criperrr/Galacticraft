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

package dev.galacticraft.mod.content.rocket.part;

import dev.galacticraft.api.rocket.assembly.MountedPartNode;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.Constant;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Resolves the command-module-specific recovery parachute architecture, canopy count, scale, and
 * high-detail ripstop/Kevlar texture for any modular rocket or detached booster stage.
 */
public enum RocketParachuteProfile {
    /** 1x1 Vostok sphere capsule: single compact hemispherical-conical main canopy. */
    VOSTOK_CONICAL(
            Constant.id("textures/entity/rocket/parachute/vostok_conical.png"),
            1, 2.2F, 4.2F, false
    ),
    /** 1x1 / 3x3 Unmanned Probes: NASA Viking/Perseverance supersonic Disk-Gap-Band chute. */
    PROBE_DISK_GAP_BAND(
            Constant.id("textures/entity/rocket/parachute/probe_dgb.png"),
            1, 2.1F, 4.0F, false
    ),
    /** 3x3 Gemini capsule: large ringsail main canopy + trailing pilot drogue chute above apex. */
    GEMINI_RINGSAIL_DROGUE(
            Constant.id("textures/entity/rocket/parachute/gemini_ringsail.png"),
            2, 3.8F, 6.2F, false
    ),
    /** 5x5 Orion/Apollo lunar capsule: iconic 3-canopy ringsail cluster at 120 deg azimuths. */
    ORION_TRIPLE_CLUSTER(
            Constant.id("textures/entity/rocket/parachute/orion_ringsail.png"),
            3, 3.5F, 8.2F, false
    ),
    /** 3x3..11x11 Avionics Ring: circular ringsail cargo recovery canopy/cluster scaling 1/2/3/4/6 domes. */
    AVIONICS_CIRCULAR_CLUSTER(
            Constant.id("textures/entity/rocket/parachute/avionics_circular.png"),
            1, 3.6F, 6.4F, false
    ),
    /** 7x7 Stargarrison heavy bridge: 4-canopy cruciform cluster + central stabilization drogue. */
    STARGARRISON_QUAD_HEAVY(
            Constant.id("textures/entity/rocket/parachute/stargarrison_heavy.png"),
            5, 3.9F, 10.2F, false
    ),
    /** 9x9 / 11x11 Stargarrison colossal bridge: 6-canopy hex ring + raised central crown canopy. */
    STARGARRISON_HEPTA_COLOSSAL(
            Constant.id("textures/entity/rocket/parachute/stargarrison_colossal.png"),
            7, 4.3F, 12.2F, false
    ),
    /** Detached booster stage recovery drogue(s). */
    STAGE_DROGUE(
            Constant.id("textures/entity/rocket/parachute/stargarrison_heavy.png"),
            1, 2.5F, 5.2F, false
    );

    private final ResourceLocation texture;
    private final int canopyCount;
    private final float baseCanopyRadius;
    private final float baseRiserHeight;
    private final boolean parafoil;

    RocketParachuteProfile(
            ResourceLocation texture,
            int canopyCount,
            float baseCanopyRadius,
            float baseRiserHeight,
            boolean parafoil
    ) {
        this.texture = texture;
        this.canopyCount = canopyCount;
        this.baseCanopyRadius = baseCanopyRadius;
        this.baseRiserHeight = baseRiserHeight;
        this.parafoil = parafoil;
    }

    public @NotNull ResourceLocation texture() {
        return this.texture;
    }

    public int canopyCount() {
        return this.canopyCount;
    }

    public float baseCanopyRadius() {
        return this.baseCanopyRadius;
    }

    public float baseRiserHeight() {
        return this.baseRiserHeight;
    }

    public boolean isParafoil() {
        return this.parafoil;
    }

    /**
     * Resolved parachute configuration combining the command module's profile with its exact diameter
     * so multi-size families (e.g. {@code probe_*}, {@code avionics_ring_*}, {@code cockpit_stargarrison_*})
     * scale accurately to the hull underneath.
     */
    public record ResolvedParachute(
            @NotNull RocketParachuteProfile profile,
            int commandDiameter,
            float canopyRadius,
            float riserHeight,
            int effectiveCanopies
    ) {
    }

    public static @NotNull ResolvedParachute resolve(@NotNull RocketAssemblyGraph graph) {
        MountedPartNode primaryCommand = null;
        int bestPriority = -1;
        int bestY = Integer.MIN_VALUE;

        for (MountedPartNode node : graph.allActiveParts()) {
            RocketPartConfig cfg = node.config();
            String id = (cfg.familyId() + "_" + cfg.modelId()).toLowerCase(Locale.ROOT);
            int priority = -1;
            if (cfg.category() == RocketPartCategory.COMMAND) {
                if (id.contains("cockpit_stargarrison") || id.contains("capsule_")) {
                    priority = 3;
                } else if (id.contains("probe_")) {
                    priority = 2;
                } else if (id.contains("avionics_ring")) {
                    priority = 1;
                } else {
                    priority = 0;
                }
            }
            if (priority > bestPriority || (priority == bestPriority && priority >= 0 && node.relativePos().getY() > bestY)) {
                bestPriority = priority;
                bestY = node.relativePos().getY();
                primaryCommand = node;
            }
        }

        if (primaryCommand == null) {
            int fallbackDiam = Math.max(1, (int) Math.round(graph.maxRadiusBlocks() * 2.0));
            return resolveForFallbackDiameter(fallbackDiam);
        }

        return resolveForCommandConfig(primaryCommand.config());
    }

    public static @NotNull ResolvedParachute resolveForCommandConfig(@NotNull RocketPartConfig cfg) {
        String id = (cfg.familyId() + "_" + cfg.modelId()).toLowerCase(Locale.ROOT);
        int d = Math.max(1, cfg.diameter());

        if (id.contains("probe_")) {
            float scale = d >= 3 ? 1.45F : 1.0F;
            return new ResolvedParachute(
                    PROBE_DISK_GAP_BAND,
                    d,
                    PROBE_DISK_GAP_BAND.baseCanopyRadius * scale,
                    PROBE_DISK_GAP_BAND.baseRiserHeight * scale,
                    1
            );
        }
        if (id.contains("avionics_ring")) {
            int canopies = switch (d) {
                case 1, 3 -> 1;
                case 5 -> 2;
                case 7 -> 3;
                case 9 -> 4;
                default -> 6;
            };
            float radius = switch (d) {
                case 1, 3 -> 3.6F;
                case 5 -> 3.3F;
                case 7 -> 3.5F;
                case 9 -> 3.8F;
                default -> 4.1F;
            };
            float riser = switch (d) {
                case 1, 3 -> 6.2F;
                case 5 -> 7.4F;
                case 7 -> 8.6F;
                case 9 -> 9.8F;
                default -> 11.4F;
            };
            return new ResolvedParachute(
                    AVIONICS_CIRCULAR_CLUSTER,
                    d,
                    radius,
                    riser,
                    canopies
            );
        }
        if (id.contains("capsule_vostok")) {
            return new ResolvedParachute(VOSTOK_CONICAL, d, VOSTOK_CONICAL.baseCanopyRadius, VOSTOK_CONICAL.baseRiserHeight, 1);
        }
        if (id.contains("capsule_gemini")) {
            return new ResolvedParachute(GEMINI_RINGSAIL_DROGUE, d, GEMINI_RINGSAIL_DROGUE.baseCanopyRadius, GEMINI_RINGSAIL_DROGUE.baseRiserHeight, 2);
        }
        if (id.contains("capsule_orion")) {
            return new ResolvedParachute(ORION_TRIPLE_CLUSTER, d, ORION_TRIPLE_CLUSTER.baseCanopyRadius, ORION_TRIPLE_CLUSTER.baseRiserHeight, 3);
        }
        if (id.contains("cockpit_stargarrison")) {
            if (d <= 7) {
                return new ResolvedParachute(STARGARRISON_QUAD_HEAVY, d, STARGARRISON_QUAD_HEAVY.baseCanopyRadius, STARGARRISON_QUAD_HEAVY.baseRiserHeight, 5);
            }
            float scale = d >= 11 ? 1.18F : 1.0F;
            return new ResolvedParachute(
                    STARGARRISON_HEPTA_COLOSSAL,
                    d,
                    STARGARRISON_HEPTA_COLOSSAL.baseCanopyRadius * scale,
                    STARGARRISON_HEPTA_COLOSSAL.baseRiserHeight * scale,
                    7
            );
        }
        return resolveForFallbackDiameter(d);
    }

    private static ResolvedParachute resolveForFallbackDiameter(int diameter) {
        if (diameter <= 1) {
            return new ResolvedParachute(VOSTOK_CONICAL, 1, VOSTOK_CONICAL.baseCanopyRadius, VOSTOK_CONICAL.baseRiserHeight, 1);
        }
        if (diameter <= 3) {
            return new ResolvedParachute(GEMINI_RINGSAIL_DROGUE, 3, GEMINI_RINGSAIL_DROGUE.baseCanopyRadius, GEMINI_RINGSAIL_DROGUE.baseRiserHeight, 2);
        }
        if (diameter <= 5) {
            return new ResolvedParachute(ORION_TRIPLE_CLUSTER, 5, ORION_TRIPLE_CLUSTER.baseCanopyRadius, ORION_TRIPLE_CLUSTER.baseRiserHeight, 3);
        }
        if (diameter <= 7) {
            return new ResolvedParachute(STARGARRISON_QUAD_HEAVY, 7, STARGARRISON_QUAD_HEAVY.baseCanopyRadius, STARGARRISON_QUAD_HEAVY.baseRiserHeight, 5);
        }
        return new ResolvedParachute(STARGARRISON_HEPTA_COLOSSAL, diameter, STARGARRISON_HEPTA_COLOSSAL.baseCanopyRadius, STARGARRISON_HEPTA_COLOSSAL.baseRiserHeight, 7);
    }
}
