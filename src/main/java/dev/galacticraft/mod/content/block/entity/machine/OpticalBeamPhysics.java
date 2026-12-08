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

package dev.galacticraft.mod.content.block.entity.machine;

import dev.galacticraft.api.gas.GasComposition;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.content.GCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Real-physics optical transmission solver for Galacticraft 5 Wireless Laser Power:
 * Beer-Lambert atmospheric extinction scaled by Rayleigh wavelength scattering,
 * zero-allocation 3D line-of-sight raymarching, and dwell-time thermal safety.
 */
public final class OpticalBeamPhysics {
    public static final int MAX_HOPS = 12;
    public static final double MIRROR_REFLECTION_EFFICIENCY = 0.985D;
    public static final double STANDARD_GLASS_TRANSMITTANCE = 0.98D;
    public static final long THERMAL_HAZARD_THRESHOLD_GJ = 400L;
    public static final int THERMAL_GRACE_TICKS = 30; // 1.5 seconds — crossing quickly causes zero damage

    public record EnvironmentProfile(String label, float pressureAtm, double baseAlphaPerBlock, double weatherPenalty) {
    }

    public record RayResult(boolean clear, boolean unloadedBoundary, int glassCount, @Nullable Vec3 hitPoint) {
    }

    private OpticalBeamPhysics() {
    }

    public static EnvironmentProfile resolveEnvironment(Level level) {
        var bodyHolder = level.galacticraft$getCelestialBody();
        CelestialBody<?, ?> body = bodyHolder != null ? bodyHolder.value() : null;
        float pressure = 0.0F;
        if (body != null) {
            GasComposition atm = body.atmosphere();
            if (atm != null) {
                pressure = Math.max(0.0F, atm.pressure());
            }
        } else if (level.dimension() == Level.OVERWORLD) {
            pressure = 1.0F;
        }

        double weatherPenalty = 1.0D;
        if (pressure > 0.05F) {
            if (level.isThundering()) {
                weatherPenalty = 1.90D;
            } else if (level.isRaining()) {
                weatherPenalty = 1.45D;
            }
        }

        if (pressure <= 0.0005F) {
            return new EnvironmentProfile("Vacuum", 0.0F, 0.00025D, 1.0D);
        }
        if (pressure < 0.05F) {
            return new EnvironmentProfile("Thin Atmosphere", pressure, 0.00105D, weatherPenalty);
        }
        if (pressure <= 1.35F) {
            return new EnvironmentProfile("Dense Atmosphere", pressure, 0.00280D, weatherPenalty);
        }
        // Hyperdense worlds like Titan (1.45 atm) or Venus (92 atm)
        double denseAlpha = Math.min(0.0125D, 0.0038D + Math.log10(1.0D + pressure) * 0.0038D);
        return new EnvironmentProfile("Hyperdense Atmosphere", pressure, denseAlpha, weatherPenalty);
    }

    /**
     * Effective maximum single-hop range in blocks, physically reduced in dense atmospheres
     * for short wavelengths (strong Rayleigh scattering) while preserved for long red/IR wavelengths.
     */
    public static double computeMaxRange(EnvironmentProfile env, LaserWavelength wl) {
        if (env.pressureAtm() <= 0.0005F) {
            return wl.getVacuumMaxRange();
        }
        double atmAttenuationIndex = env.baseAlphaPerBlock() * env.weatherPenalty() * wl.getRayleighScatterFactor();
        // Smooth physical falloff: 780nm keeps ~84m on Earth / ~56m on Venus; 405nm drops to ~36m on Earth / ~16m on Venus
        double factor = 1.0D / (1.0D + atmAttenuationIndex * 230.0D);
        return Math.max(14.0D, Math.round(wl.getVacuumMaxRange() * factor));
    }

    /**
     * Optical efficiency for a single hop using Beer-Lambert extinction + Rayleigh scaling + glass &amp; mirror loss.
     */
    public static double computeHopEfficiency(EnvironmentProfile env, LaserWavelength wl,
                                              double distance, int glassCount, boolean isReflectorHop) {
        if (distance <= 0.001D) {
            return 1.0D;
        }
        double maxRange = computeMaxRange(env, wl);
        if (distance > maxRange) {
            return 0.0D;
        }
        double effAlpha = env.baseAlphaPerBlock() * env.weatherPenalty() * wl.getRayleighScatterFactor();
        double beerLambert = Math.exp(-effAlpha * distance);
        double glassLoss = glassCount > 0 ? Math.pow(STANDARD_GLASS_TRANSMITTANCE, glassCount) : 1.0D;
        double mirrorLoss = isReflectorHop ? MIRROR_REFLECTION_EFFICIENCY : 1.0D;
        return Math.max(0.05D, Math.min(1.0D, beerLambert * glassLoss * mirrorLoss));
    }

    /**
     * Zero-allocation step raymarch along the segment between two block centers.
     * Safely aborts on unloaded chunk boundaries without triggering chunk loads.
     */
    public static RayResult traceLineOfSight(Level level, BlockPos from, BlockPos to) {
        double sx = from.getX() + 0.5D;
        double sy = from.getY() + 0.5D;
        double sz = from.getZ() + 0.5D;
        double ex = to.getX() + 0.5D;
        double ey = to.getY() + 0.5D;
        double ez = to.getZ() + 0.5D;

        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 0.25D) {
            return new RayResult(true, false, 0, null);
        }

        int steps = Math.max(1, (int) Math.ceil(dist * 3.0D));
        double invSteps = 1.0D / steps;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int lastX = from.getX();
        int lastY = from.getY();
        int lastZ = from.getZ();
        int glassCount = 0;

        for (int i = 1; i < steps; i++) {
            double t = i * invSteps;
            double px = sx + dx * t;
            double py = sy + dy * t;
            double pz = sz + dz * t;
            int bx = (int) Math.floor(px);
            int by = (int) Math.floor(py);
            int bz = (int) Math.floor(pz);

            if (bx == lastX && by == lastY && bz == lastZ) {
                continue;
            }
            lastX = bx;
            lastY = by;
            lastZ = bz;

            if ((bx == from.getX() && by == from.getY() && bz == from.getZ())
                    || (bx == to.getX() && by == to.getY() && bz == to.getZ())) {
                continue;
            }

            cursor.set(bx, by, bz);
            if (!level.isLoaded(cursor)) {
                return new RayResult(false, true, glassCount, new Vec3(px, py, pz));
            }

            BlockState state = level.getBlockState(cursor);
            if (state.isAir() || state.getCollisionShape(level, cursor).isEmpty()) {
                continue;
            }
            Block block = state.getBlock();
            if (block == GCBlocks.VACUUM_GLASS || block == GCBlocks.CLEAR_VACUUM_GLASS
                    || block == GCBlocks.STRONG_VACUUM_GLASS || block == GCBlocks.FUSION_PLASMA_GLASS) {
                // Optical-grade space glass: 0% attenuation
                continue;
            }
            if (block instanceof TransparentBlock || block instanceof StainedGlassBlock || !state.canOcclude()) {
                glassCount++;
                continue;
            }
            return new RayResult(false, false, glassCount, new Vec3(px, py, pz));
        }

        return new RayResult(true, false, glassCount, null);
    }

    /**
     * Applies dwell-time thermal safety along an active high-power laser segment.
     * Entities that cross quickly (&lt;= 1.5s) suffer ZERO damage (only subtle warning particles).
     * Staying inside the beam beyond 1.5s causes progressive thermal damage and attenuates the beam.
     *
     * @return true if an entity is currently dwelling inside and attenuating the beam
     */
    public static boolean applyThermalDwellSafety(ServerLevel level, Vec3 start, Vec3 end,
                                                  long transmittedGj, LaserWavelength wl,
                                                  int tickStep, Map<UUID, Integer> dwellMap) {
        if (transmittedGj < THERMAL_HAZARD_THRESHOLD_GJ) {
            if (!dwellMap.isEmpty()) {
                dwellMap.clear();
            }
            return false;
        }

        AABB searchBox = new AABB(start, end).inflate(0.75D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e.isAlive() && !e.isSpectator());
        if (candidates.isEmpty()) {
            if (!dwellMap.isEmpty()) {
                dwellMap.clear();
            }
            return false;
        }

        Set<UUID> stillInside = new HashSet<>();
        boolean beamAttenuated = false;

        for (LivingEntity entity : candidates) {
            if (distancePointToSegmentSq(entity.getBoundingBox().getCenter(), start, end) <= 0.42D) {
                UUID id = entity.getUUID();
                stillInside.add(id);
                int prev = dwellMap.getOrDefault(id, 0);
                int now = prev + tickStep;
                dwellMap.put(id, now);
                beamAttenuated = true;

                Vec3 center = entity.getBoundingBox().getCenter();
                if (now <= THERMAL_GRACE_TICKS) {
                    // Grace period: subtle heat warning only, ZERO damage when walking through!
                    level.sendParticles(ParticleTypes.SMOKE, center.x, center.y, center.z, 2, 0.15, 0.2, 0.15, 0.01);
                    if (entity instanceof ServerPlayer sp && prev == 0) {
                        sp.displayClientMessage(Component.literal("Thermal laser exposure — step out of beam!"), true);
                    }
                } else {
                    // Prolonged dwell (> 1.5s): real thermal damage scaled by power and photon energy
                    float powerFactor = Math.min(2.5F, transmittedGj / 1000.0F);
                    float damage = Math.max(1.0F, powerFactor * wl.getThermalHeatRate());
                    entity.hurt(level.damageSources().onFire(), damage);
                    level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 4, 0.2, 0.25, 0.2, 0.02);
                    if (now >= THERMAL_GRACE_TICKS * 2) {
                        entity.igniteForSeconds(2);
                    }
                }
            }
        }

        dwellMap.keySet().retainAll(stillInside);
        return beamAttenuated;
    }

    public static double distancePointToSegmentSq(Vec3 p, Vec3 a, Vec3 b) {
        double abx = b.x - a.x;
        double aby = b.y - a.y;
        double abz = b.z - a.z;
        double apx = p.x - a.x;
        double apy = p.y - a.y;
        double apz = p.z - a.z;
        double abLenSq = abx * abx + aby * aby + abz * abz;
        if (abLenSq < 1.0E-6D) {
            return apx * apx + apy * apy + apz * apz;
        }
        double t = Math.max(0.0D, Math.min(1.0D, (apx * abx + apy * aby + apz * abz) / abLenSq));
        double cx = a.x + abx * t - p.x;
        double cy = a.y + aby * t - p.y;
        double cz = a.z + abz * t - p.z;
        return cx * cx + cy * cy + cz * cz;
    }
}
